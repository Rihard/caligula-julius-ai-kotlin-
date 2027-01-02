package com.bsl90.exp.julius.core

import com.bsl90.exp.julius.platform.LIST_CONTINUE
import com.bsl90.exp.julius.platform.LIST_MATCH
import com.bsl90.exp.julius.platform.LIST_NO_MATCH
import com.bsl90.exp.julius.platform.TYPE_DIR
import com.bsl90.exp.julius.platform.TYPE_FILE
import com.bsl90.exp.julius.platform.platformFileManagerCompareFilename
import com.bsl90.exp.julius.platform.platformFileManagerListDirectoryContents
import com.bsl90.exp.julius.platform.platformFileManagerShouldCaseCorrectFile

/**
 * Dir-слой — модуль `core/dir.c` (+ `core/dir.h`).
 *
 * Поиск файлов по расширению ([dirFindFilesWithExtension]), поиск
 * подкаталогов ([dirFindAllSubdirectories]) и разрешение файла с учётом
 * регистра и локализации ([dirGetFile]) — точка входа файлового слоя.
 *
 * C-потребители (10 файлов, справочно): `graphics/video.c`,
 * `window/config.c`, `window/file_dialog.c`, `window/cck_selection.c`,
 * `core/file.c`, `core/io.c`, `sound/speech.c`, `sound/system.c`,
 * `sound/music.c`, `game/file_io.c`. Kotlin-вызывающих пока нет;
 * потребители констант `NOT_LOCALIZED`/`MAY_BE_LOCALIZED` —
 * `building/Model.kt` и `city/Message.kt`.
 *
 * Статическое состояние модуля (C-структура `data`, `dir.c:13–17`) —
 * [DirState]: общий listing, ёмкость ячеек и буфер скорректированного
 * имени файла.
 *
 * Зависимости: `core/Config.kt` ([configGetString],
 * [CONFIG_STRING_UI_LANGUAGE_DIR]) и `core/FileObj.kt` ([fileOpen]/
 * [fileClose] — реализованы, делегируют заглушкам `platformFileManager*`,
 * [FILE_NAME_MAX]) — перенесены;
 * `platform/FileManager.kt` ([platformFileManagerListDirectoryContents],
 * [platformFileManagerShouldCaseCorrectFile],
 * [platformFileManagerCompareFilename] + константы `TYPE_*`/`LIST_*` —
 * заглушки до переноса `platform/file_manager.c`). `core/string.h` —
 * неиспользуемый include `dir.c` (вызовов `string_*` нет), зависимости не
 * создаёт.
 */

/**
 * Базовое число ячеек listing (`BASE_MAX_FILES`) — `#define` из `dir.c:11`:
 * ёмкость, выделяемая при первом [clearDirListing].
 */
const val BASE_MAX_FILES = 100

/**
 * Значение параметра `localizable` — «без локализации» (`NOT_LOCALIZED`,
 * `dir.h:10`): пользовательский каталог языка не используется, файл ищется
 * только через [getCaseCorrectedFile] без каталога.
 */
const val NOT_LOCALIZED = 0

/**
 * Значение параметра `localizable` — «может быть локализован»
 * (`MAY_BE_LOCALIZED`, `dir.h:11`): при непустом пользовательском каталоге
 * файл сначала ищется там, при ненахождении — fall-through к обычному поиску.
 * Используется `fileExists` модуля `core/file.c` из `hasVideo` модуля
 * `city/message.c`.
 */
const val MAY_BE_LOCALIZED = 1

/**
 * Значение параметра `localizable` — «обязательно локализован»
 * (`MUST_BE_LOCALIZED`, `dir.h:12`): при непустом пользовательском каталоге
 * и ненахождении там — null, без fall-through к обычному поиску
 * (`dir.c:166`).
 */
const val MUST_BE_LOCALIZED = 2

/**
 * Список файлов каталога (`dir_listing`, `dir.h:18–21`).
 *
 * C-поле `char **files` — массив буферов `FILE_NAME_MAX` байт;
 * `num_files` — число занятых ячеек. Имена файлов — UTF-8 `char*` во
 * внутренней логике → `String` (type-mapping); очистка буфера
 * (`files[i][0] = 0`) → замена элемента на `""` (D1).
 *
 * @property files Имена файлов в UTF-8 (ячейки `[0, maxFiles)`; занятых —
 *   [numFiles])
 * @property numFiles Число файлов в списке
 */
data class DirListing(var files: MutableList<String>, var numFiles: Int)

/**
 * Static-состояние модуля — C-структура `data` (`dir.c:13–17`):
 * [listing], [maxFiles] (`max_files`) и [casedFilename] (`cased_filename`).
 *
 * Ключевое соответствие (D2): C-указатель `cased_filename` — указатель в
 * статический буфер, куда [compareCase] пишет `strcpy` при совпадении; в
 * Kotlin — `var`-строка, которую [compareCase] **переприсваивает**
 * (in-place запись → присваивание значения). [getCaseCorrectedFile] читает
 * скорректированное имя из [casedFilename] после успешного [correctCase].
 *
 * [listing] — общий статический listing: оба метода перечисления
 * ([dirFindFilesWithExtension]/[dirFindAllSubdirectories]) возвращают один
 * и тот же объект; последующий вызов перезаписывает его содержимое.
 */
private object DirState {

    /** Список файлов (`listing`, `dir.c:14`): C-статика — пустой listing. */
    val listing = DirListing(mutableListOf(), 0)

    /** Ёмкость listing в ячейках (`max_files`, `dir.c:15`): C-статика — 0. */
    var maxFiles = 0

    /**
     * Скорректированное имя файла (`cased_filename`, `dir.c:16`): C-статика
     * — NULL-указатель; Kotlin — null до первого [correctCase].
     */
    var casedFilename: String? = null
}

/**
 * Выделяет пустые ячейки listing (`allocate_listing_files`, `dir.c:19–25`) —
 * private: static-хелпер модуля.
 *
 * C: `files[i] = malloc(FILE_NAME_MAX); files[i][0] = 0` для ячеек
 * `[min, max)`. Kotlin: добавление пустых строк `""` в [DirListing.files]
 * (D3) — ёмкость и так живёт в [DirState.maxFiles].
 *
 * @param min Начальная ячейка (включительно)
 * @param max Конечная ячейка (исключая)
 */
private fun allocateListingFiles(min: Int, max: Int) {
    for (i in min until max) {
        DirState.listing.files.add("")
    }
}

/**
 * Очищает listing (`clear_dir_listing`, `dir.c:27–39`) — private:
 * static-хелпер модуля.
 *
 * C: `num_files = 0`; при `max_files <= 0` — выделение `BASE_MAX_FILES`
 * ячеек ([allocateListingFiles]), иначе обнуление строк ячеек
 * `[0, max_files)`. Kotlin: сброс [DirListing.numFiles] и замена элементов
 * на `""` (D3).
 */
private fun clearDirListing() {
    DirState.listing.numFiles = 0
    if (DirState.maxFiles <= 0) {
        allocateListingFiles(0, BASE_MAX_FILES)
        DirState.maxFiles = BASE_MAX_FILES
    } else {
        for (i in 0 until DirState.maxFiles) {
            DirState.listing.files[i] = ""
        }
    }
}

/**
 * Удваивает ёмкость listing (`expand_dir_listing`, `dir.c:41–48`) —
 * private: static-хелпер модуля.
 *
 * C: `max_files = 2 * old_max_files`, `realloc` массива и выделение новых
 * ячеек ([allocateListingFiles] для `[old_max_files, max_files)`). Kotlin:
 * удвоение [DirState.maxFiles] и добор ячеек (D3).
 */
private fun expandDirListing() {
    val oldMaxFiles = DirState.maxFiles
    DirState.maxFiles = 2 * oldMaxFiles
    allocateListingFiles(oldMaxFiles, DirState.maxFiles)
}

/**
 * Компаратор для сортировки listing (`compare_lower`, `dir.c:50–54`) —
 * private: static-хелпер модуля.
 *
 * C-форма — функция сравнения для `qsort` (аргументы — указатели на
 * `char*`); делегирует платформенному
 * [platformFileManagerCompareFilename] (регистронезависимое сравнение).
 * Kotlin: компаратор для [MutableList.sortWith] (D5). Заглушка
 * [platformFileManagerCompareFilename] возвращает 0 → сортировка no-op
 * (стабильный порядок добавления).
 *
 * @param a Имя файла A
 * @param b Имя файла B
 * @return Отрицательное, если A < B; положительное, если A > B; 0 если равны
 */
private fun compareLower(a: String, b: String): Int =
    platformFileManagerCompareFilename(a, b)

/**
 * Callback перечисления — добавляет имя в listing (`add_to_listing`,
 * `dir.c:56–65`) — private: static-хелпер модуля.
 *
 * C: расширение listing при `num_files >= max_files` ([expandDirListing]),
 * `strncpy` имени в ячейку с NUL-терминатором на `[FILE_NAME_MAX - 1]`,
 * инкремент `num_files`, возврат `LIST_CONTINUE`. Kotlin: усечение имени —
 * `take(FILE_NAME_MAX - 1)` (299 символов, D1).
 *
 * @param filename Имя файла из перечисления каталога
 * @return [LIST_CONTINUE] — «продолжить перечисление» (всегда)
 */
private fun addToListing(filename: String): Int {
    if (DirState.listing.numFiles >= DirState.maxFiles) {
        expandDirListing()
    }
    DirState.listing.files[DirState.listing.numFiles] = filename.take(FILE_NAME_MAX - 1)
    DirState.listing.numFiles++
    return LIST_CONTINUE
}

/**
 * Callback коррекции регистра — сравнивает имя каталога со скорректированным
 * (`compare_case`, `dir.c:83–90`) — private: static-хелпер модуля.
 *
 * C: при совпадении [platformFileManagerCompareFilename] с
 * `cased_filename` — `strcpy(cased_filename, filename)` (запись в буфер по
 * указателю) и `LIST_MATCH`, иначе `LIST_NO_MATCH`. Kotlin: переприсваивание
 * [DirState.casedFilename] — порт in-place `strcpy` (D2/D6).
 *
 * @param filename Имя записи каталога из перечисления
 * @return [LIST_MATCH] при совпадении, иначе [LIST_NO_MATCH]
 */
private fun compareCase(filename: String): Int {
    if (platformFileManagerCompareFilename(filename, DirState.casedFilename!!) == 0) {
        DirState.casedFilename = filename
        return LIST_MATCH
    }
    return LIST_NO_MATCH
}

/**
 * Корректирует регистр имени файла (`correct_case`, `dir.c:92–96`) —
 * private: static-хелпер модуля.
 *
 * C: `cased_filename = filename` (указатель в буфер) и перечисление
 * каталога `dir` с callback [compareCase]; результат — `LIST_MATCH` (имя
 * найдено и записано в буфер). Kotlin: [DirState.casedFilename] получает
 * исходное имя, после успешного вызова содержит скорректированное (D2/D6).
 *
 * @param dir Каталог для перечисления (или null — базовый каталог)
 * @param filename Имя файла для коррекции регистра
 * @param type Тип записей ([TYPE_DIR]/[TYPE_FILE])
 * @return true, если имя найдено (скорректировано)
 */
private fun correctCase(dir: String?, filename: String, type: Int): Boolean {
    DirState.casedFilename = filename
    return platformFileManagerListDirectoryContents(dir, type, null, ::compareCase) == LIST_MATCH
}

/**
 * Сдвигает строку влево на 1 символ (`move_left`, `dir.c:98–105`) —
 * private: static-хелпер модуля.
 *
 * C: in-place сдвиг (`str[0] = str[1]` до NUL) — отбрасывает первый символ
 * (двойной обратный слэш в хвостовой части пути, `dir.c:141–144`). Kotlin:
 * `String` неизменяема — возврат новой строки без первого символа (D6).
 *
 * @param str Строка для сдвига
 * @return Строка без первого символа
 */
private fun moveLeft(str: String): String = str.drop(1)

/**
 * Возвращает case-чувствительное имя файла с скорректированным регистром
 * (`get_case_corrected_file`, `dir.c:107–156`) — private: static-хелпер
 * модуля.
 *
 * C строит путь в статическом буфере `corrected_filename[2 * FILE_NAME_MAX]`
 * и мутирует его на месте через указатель `cased_filename`. Kotlin
 * (D6): буфер → локальная `String` `corrected` (при `dir != null` —
 * `dir.take(2 * FILE_NAME_MAX - 1)` + `'/'` +
 * `filepath.take(2 * FILE_NAME_MAX - dirLen - 1)`; при `dir == null` —
 * `filepath`, локальный каталог становится `"."`, `dirLen = 0`); путь
 * пересобирается из частей и [DirState.casedFilename] — результат тот же,
 * механизм другой.
 *
 * Логика: сборка пути → проверка существования через [fileOpen] (открылся —
 * [fileClose] и возврат пути) → при
 * [platformFileManagerShouldCaseCorrectFile] != 0 коррекция регистра:
 * поиск первого `'/'` (иначе `'\\'`) в хвостовой части пути; со слэшем —
 * сначала [correctCase] каталога (часть до слэша, [TYPE_DIR]), затем
 * [correctCase] файла (хвост после слэша, [TYPE_FILE]; ведущий `'\\'`
 * отбрасывается — [moveLeft]), возврат — склейка каталога и файла из
 * [DirState.casedFilename]; без слэша — [correctCase] файла в каталоге.
 * Иначе — null (C `return 0`).
 *
 * @param dir Каталог (или null — базовый каталог `"."`)
 * @param filepath Путь файла относительно каталога
 * @return Скорректированный путь или null (файл не найден)
 */
private fun getCaseCorrectedFile(dir: String?, filepath: String): String? {
    var dirLen = 0
    val corrected: String
    val searchDir: String
    if (dir != null) {
        dirLen = dir.length + 1
        corrected = dir.take(2 * FILE_NAME_MAX - 1) + "/" +
            filepath.take(2 * FILE_NAME_MAX - dirLen - 1)
        searchDir = dir
    } else {
        searchDir = "."
        corrected = filepath
    }
    val dirPrefix = if (dir != null) dir + "/" else ""

    val fp = fileOpen(corrected, "rb")
    if (fp != null) {
        fileClose(fp)
        return corrected
    }

    if (platformFileManagerShouldCaseCorrectFile() == 0) {
        return null
    }

    var slash = corrected.indexOf('/', dirLen)
    if (slash < 0) {
        slash = corrected.indexOf('\\', dirLen)
    }
    if (slash >= 0) {
        val relDir = corrected.substring(dirLen, slash)
        var path = corrected.substring(slash + 1)
        if (correctCase(searchDir, relDir, TYPE_DIR)) {
            if (path.startsWith('\\')) {
                // double backslash: move everything to the left
                path = moveLeft(path)
            }
            val dirSoFar = dirPrefix + DirState.casedFilename!!
            if (correctCase(dirSoFar, path, TYPE_FILE)) {
                return dirSoFar + "/" + DirState.casedFilename!!
            }
        }
    } else {
        if (correctCase(searchDir, filepath, TYPE_FILE)) {
            return dirPrefix + DirState.casedFilename!!
        }
    }
    return null
}

/**
 * Находит файлы с данным расширением (`dir_find_files_with_extension`,
 * `dir.c:67–73`; `dir.h:28`).
 *
 * Очищает listing ([clearDirListing]), перечисляет содержимое базового
 * каталога через [platformFileManagerListDirectoryContents] (тип
 * [TYPE_FILE], фильтр по расширению, callback [addToListing]), сортирует
 * найденные имена компаратором [compareLower] (порт `qsort` +
 * `compare_lower`, D5) и возвращает listing.
 *
 * Возвращаемый listing — статический [DirState.listing]: последующий вызов
 * любого из двух методов перечисления перезаписывает его содержимое.
 *
 * @param extension Расширение искомых файлов
 * @return Список файлов (статический — перезаписывается следующим вызовом)
 */
fun dirFindFilesWithExtension(extension: String): DirListing {
    clearDirListing()
    platformFileManagerListDirectoryContents(null, TYPE_FILE, extension, ::addToListing)
    DirState.listing.files.sortWith(::compareLower)
    return DirState.listing
}

/**
 * Находит все подкаталоги (`dir_find_all_subdirectories`, `dir.c:75–81`;
 * `dir.h:34`).
 *
 * Очищает listing ([clearDirListing]), перечисляет содержимое базового
 * каталога через [platformFileManagerListDirectoryContents] (тип
 * [TYPE_DIR], без фильтра по расширению, callback [addToListing]), сортирует
 * и возвращает listing.
 *
 * Возвращаемый listing — статический [DirState.listing]: последующий вызов
 * любого из двух методов перечисления перезаписывает его содержимое.
 *
 * @return Список подкаталогов (статический — перезаписывается следующим
 *   вызовом)
 */
fun dirFindAllSubdirectories(): DirListing {
    clearDirListing()
    platformFileManagerListDirectoryContents(null, TYPE_DIR, null, ::addToListing)
    DirState.listing.files.sortWith(::compareLower)
    return DirState.listing
}

/**
 * Возвращает case-чувствительное и локализованное имя файла
 * (`dir_get_file`, `dir.c:158–173`; `dir.h:42`).
 *
 * При `localizable != [NOT_LOCALIZED]` и непустом пользовательском каталоге
 * ([configGetString]([CONFIG_STRING_UI_LANGUAGE_DIR]) — C-проверка
 * `*custom_dir`, D9) — поиск через [getCaseCorrectedFile] с этим каталогом;
 * при [MUST_BE_LOCALIZED] и ненахождении — null (без fall-through). Иначе —
 * [getCaseCorrectedFile] с базовым каталогом.
 *
 * При пустом пользовательском каталоге (дефолт — [configLoad] no-op)
 * пользовательская ветка пропускается; при заглушках [fileOpen] (null) и
 * [platformFileManagerShouldCaseCorrectFile] (0) результат всегда null —
 * «файл не найден» (dir-слой пуст).
 *
 * @param filepath Путь файла для сопоставления с case-чувствительным файлом
 *   ФС
 * @param localizable Может ли файл быть локализован ([NOT_LOCALIZED]/
 *   [MAY_BE_LOCALIZED]/[MUST_BE_LOCALIZED])
 * @return Скорректированный файл или null (не найден)
 */
fun dirGetFile(filepath: String, localizable: Int): String? {
    if (localizable != NOT_LOCALIZED) {
        val customDir = configGetString(CONFIG_STRING_UI_LANGUAGE_DIR)
        if (customDir.isNotEmpty()) {
            val path = getCaseCorrectedFile(customDir, filepath)
            if (path != null) {
                return path
            } else if (localizable == MUST_BE_LOCALIZED) {
                return null
            }
        }
    }
    return getCaseCorrectedFile(null, filepath)
}