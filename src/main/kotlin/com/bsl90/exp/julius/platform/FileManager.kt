package com.bsl90.exp.julius.platform

import java.io.RandomAccessFile

/**
 * Файловый менеджер — файл-заглушка модуля `platform/file_manager.c`
 * (+ `platform/file_manager.h`). Новый пакет `com.bsl90.exp.julius.platform`.
 *
 * Состав — минимальный набор объявлений, нужный портированным модулям
 * (`stubs-and-markers.md`: «выпиши только те объявления, которые нужны
 * твоему модулю»): константы `TYPE_DIR`/`TYPE_FILE` и
 * `LIST_CONTINUE`/`LIST_MATCH`/`LIST_NO_MATCH` (C-enum
 * `file_manager.h:6–18`) — для `core/dir.c` (porting-063); функции
 * [platformFileManagerOpenFile]/[platformFileManagerCloseFile]/
 * [platformFileManagerRemoveFile] — для `core/file.c` (porting-070).
 * Остальные члены `file_manager.h` (`platform_file_manager_set_base_path`,
 * `platform_file_manager_compare_filename_prefix`, константы
 * `TYPE_NONE`/`TYPE_ANY`/`LIST_ERROR`) не добавлены — их не зовёт ни один
 * портированный модуль.
 *
 * Файл — домашний для будущего полного порта `platform/file_manager.c` и
 * дополнится на месте (прецедент `core/FileObj.kt`).
 */

/**
 * Тип «каталог» (`TYPE_DIR`) — член C-enum `file_manager.h:8`: значение 1.
 */
const val TYPE_DIR = 1

/**
 * Тип «файл» (`TYPE_FILE`) — член C-enum `file_manager.h:9`: значение 2.
 */
const val TYPE_FILE = 2

/**
 * Результат callback «продолжить перечисление» (`LIST_CONTINUE`) — член
 * C-enum `file_manager.h:16`: значение 1 (одно значение с
 * [LIST_NO_MATCH], как в C).
 */
const val LIST_CONTINUE = 1

/**
 * Результат callback «совпадение найдено» (`LIST_MATCH`) — член C-enum
 * `file_manager.h:17`: значение 2.
 */
const val LIST_MATCH = 2

/**
 * Результат «совпадение не найдено» (`LIST_NO_MATCH`) — член C-enum
 * `file_manager.h:15`: значение 1 (одно значение с [LIST_CONTINUE], как в C).
 */
const val LIST_NO_MATCH = 1

/**
 * Перечисляет содержимое каталога
 * (`platform_file_manager_list_directory_contents`,
 * `file_manager.h:35–36`) — **заглушка**.
 *
 * В C (`platform/file_manager.c:105–176`) открывает каталог
 * (`opendir`/readdir или file cache), фильтрует записи по типу и расширению
 * и зовёт callback на каждое совпадение; возвращает `LIST_ERROR` при
 * ошибке, `LIST_MATCH` если callback вернул `LIST_MATCH`, иначе
 * `LIST_NO_MATCH`.
 *
 * Последствие заглушки: каталог не перечисляется, callback не вызывается —
 * [com.bsl90.exp.julius.core.dirFindFilesWithExtension] и
 * [com.bsl90.exp.julius.core.dirFindAllSubdirectories] получают пустой
 * listing (`numFiles = 0`), а [com.bsl90.exp.julius.core.dirGetFile]
 * всегда возвращает null (коррекция регистра через
 * [platformFileManagerShouldCaseCorrectFile] = 0 не достигается).
 *
 * @param dir Каталог для поиска, или null — базовый каталог (C передаёт 0)
 * @param type Тип файлов для фильтрации ([TYPE_DIR]/[TYPE_FILE])
 * @param extension Расширение для фильтрации, или null — без фильтра
 * @param callback Вызывается на каждое совпадение; результат —
 *   [LIST_CONTINUE] или [LIST_MATCH]
 * @return [LIST_NO_MATCH] (всегда — заглушка)
 */
fun platformFileManagerListDirectoryContents(
    dir: String?,
    type: Int,
    extension: String?,
    callback: (String) -> Int,
): Int = LIST_NO_MATCH

/**
 * Включена ли коррекция регистра имени файла
 * (`platform_file_manager_should_case_correct_file`, `file_manager.h:42`) —
 * **заглушка**.
 *
 * В C (`platform/file_manager.c:179–185`) это платформенная константа: 0 на
 * Windows/Android (регистронезависимая ФС), 1 иначе (Linux). Выбран 0 —
 * значение нетронутого состояния (платформенный слой не перенесён); при 1
 * результат для [com.bsl90.exp.julius.core.dirGetFile] тот же (null),
 * просто длиннее путь через [LIST_NO_MATCH]-заглушку
 * [platformFileManagerListDirectoryContents].
 *
 * @return 0 — «коррекция регистра выключена» (всегда 0 — заглушка)
 */
fun platformFileManagerShouldCaseCorrectFile(): Int = 0

/**
 * Регистронезависимое сравнение двух имён файлов
 * (`platform_file_manager_compare_filename`, `file_manager.h:50`) —
 * **заглушка**.
 *
 * В C (`platform/file_manager.c:188–194`) сравнивает имена через
 * `strcasecmp`: отрицательное, если A < B, положительное, если A > B, 0 если
 * A == B. Выбрано 0 — «имена равны» (значение нетронутого состояния).
 * Последствие: сортировка listing в
 * [com.bsl90.exp.julius.core.dirFindFilesWithExtension]/
 * [com.bsl90.exp.julius.core.dirFindAllSubdirectories] — no-op (компаратор
 * `compareLower` всегда возвращает 0, порядок — порядок добавления).
 *
 * @param a Имя файла A
 * @param b Имя файла B
 * @return 0 — «имена равны» (всегда 0 — заглушка)
 */
fun platformFileManagerCompareFilename(a: String, b: String): Int = 0

/**
 * Открывает файл (`platform_file_manager_open_file`, `file_manager.h:67`) —
 * **заглушка**.
 *
 * В C платформенно-зависимый `fopen`-вариант (`platform/file_manager.c`):
 * `:230` Windows — `_wfopen` + wchar-конверсия имени и режима; `:253`
 * Android — `fdopen` над дескриптором из `android_get_file_descriptor`;
 * `:269` Emscripten — `fopen` + file cache; `:288` Linux — `fopen` +
 * опциональный file cache. Возвращает `FILE *` или null.
 *
 * Последствие заглушки: всегда возвращается null — «файл не найден»
 * (значение нетронутого C-состояния: `fopen` не открыл файл), поэтому
 * [com.bsl90.exp.julius.core.fileOpen] всегда возвращает null —
 * [com.bsl90.exp.julius.core.configLoad] всегда завершается на одних
 * дефолтах, [com.bsl90.exp.julius.core.configSave] всегда логирует ошибку
 * записи, а
 * [com.bsl90.exp.julius.core.dirGetFile] всегда возвращает null.
 *
 * @param filename Имя файла
 * @param mode Режим открытия (см. `fopen`)
 * @return Открытый файл (всегда null — заглушка)
 */
fun platformFileManagerOpenFile(filename: String, mode: String): RandomAccessFile? = null

/**
 * Закрывает файловый поток (`platform_file_manager_close_file`,
 * `file_manager.h:75`) — **заглушка**.
 *
 * В C (`platform/file_manager.c:312`) вызывает `fclose` (на Emscripten —
 * плюс `syncFS` при записи) и возвращает его результат: 0 при успехе,
 * `EOF` при ошибке.
 *
 * Последствие заглушки: возвращает 0 — «закрыт успешно» (значение нетронутого
 * C-состояния: закрывать нечего, так как [platformFileManagerOpenFile] не
 * открыл файл).
 *
 * @param stream Открытый файл (может быть null)
 * @return 0 (всегда 0 — заглушка)
 */
fun platformFileManagerCloseFile(stream: RandomAccessFile?): Int = 0

/**
 * Удаляет файл (`platform_file_manager_remove_file`, `file_manager.h:82`) —
 * **заглушка**.
 *
 * В C платформенно-зависим (`platform/file_manager.c`): `:243` Windows —
 * `_wremove` + wchar-конверсия; `:262` Android — `android_remove_file`;
 * `:275` Emscripten — `remove` + `syncFS`; `:302` Linux — `remove` +
 * опциональный file cache. Возвращает 1 при успехе, 0 иначе.
 *
 * Последствие заглушки: всегда возвращается 0 — «удаление не удалось»
 * (значение нетронутого C-состояния: файла нет), поэтому
 * [com.bsl90.exp.julius.core.fileRemove] всегда возвращает 0.
 *
 * @param filename Имя файла
 * @return 0 — «удаление не удалось» (всегда 0 — заглушка)
 */
fun platformFileManagerRemoveFile(filename: String): Int = 0