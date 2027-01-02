package com.bsl90.exp.julius.core

import com.bsl90.exp.julius.platform.platformFileManagerCloseFile
import com.bsl90.exp.julius.platform.platformFileManagerCompareFilename
import com.bsl90.exp.julius.platform.platformFileManagerOpenFile
import com.bsl90.exp.julius.platform.platformFileManagerRemoveFile
import java.io.RandomAccessFile

/**
 * Файлы — модуль `core/file.c` (+ `core/file.h`).
 *
 * Утилиты файлового слоя: открытие/закрытие/удаление файла
 * ([fileOpen]/[fileClose]/[fileRemove] — делегирование платформенному
 * файловому менеджеру), операции с расширением ([fileHasExtension],
 * [fileChangeExtension], [fileAppendExtension], [fileRemoveExtension]) и
 * проверка существования через dir-слой ([fileExists]).
 *
 * Имя `FileObj` — правило исключений именования (`module-conventions.md`):
 * `file.c` в PascalCase даёт `File`, который конфликтует с `java.io.File` /
 * `kotlin.io.File`.
 *
 * Контракт расширений (`file.h:10–17`): расширение начинается с первой
 * точки, двойные расширения не поддерживаются; параметры расширений —
 * 3 символа без ведущей точки.
 *
 * C-потребители (18 файлов, справочно): `graphics/screenshot.c`,
 * `graphics/video.c`, `platform/julius.c`, `platform/sound_device.c`,
 * `platform/file_manager.c`, `core/config.c`, `core/io.c`, `core/dir.c`,
 * `core/hotkey_config.c`, `core/smacker.c`, `core/image.c`, `core/lang.c`,
 * `window/file_dialog.c`, `window/cck_selection.c`, `editor/editor.c`,
 * `city/message.c`, `game/file.c`, `game/file_io.c`. Kotlin-потребители:
 * `core/Config.kt` ([configLoad]/[configSave]), `core/Dir.kt`
 * ([dirGetFile]), `city/Message.kt` (`hasVideo`).
 *
 * Зависимости: `core/Dir.kt` ([dirGetFile] — перенесён, porting-063) и
 * `platform/FileManager.kt` ([platformFileManagerOpenFile]/
 * [platformFileManagerCloseFile]/[platformFileManagerRemoveFile]/
 * [platformFileManagerCompareFilename] — заглушки до переноса
 * `platform/file_manager.c`). `core/string.h` — неиспользуемый include
 * `file.c` (вызовов `string_*` нет), зависимости не создаёт.
 */

/**
 * FILE_NAME_MAX = 300 — `#define` из `core/file.h:19` — максимальная длина
 * имени файла (в C — буфер `char video_file[FILE_NAME_MAX]` в `hasVideo`
 * модуля `city/message.c`).
 */
const val FILE_NAME_MAX = 300

/**
 * Открывает файл (`file_open`, `file.c:9–12`, `file.h:27`) — делегирует
 * [platformFileManagerOpenFile] (C-делегат возвращает платформенный
 * `FILE *`).
 *
 * Расхождение: C-`FILE *` → `RandomAccessFile?` — один C-вызов покрывает и
 * чтение, и запись (mode `"rt"`/`"wt"`); `RandomAccessFile` — единственный
 * тип JDK с обоими режимами (type-mapping: `FILE*` → потоковый тип JDK).
 *
 * Последствие заглушки платформенного менеджера: всегда null — «файл не
 * найден», поэтому [configLoad] всегда завершается на одних дефолтах, а
 * [configSave] всегда логирует ошибку записи.
 *
 * @param filename Имя файла
 * @param mode Режим открытия (`"rt"` — чтение, `"wt"` — запись)
 * @return Открытый файл (всегда null — заглушка платформенного менеджера)
 */
fun fileOpen(filename: String, mode: String): RandomAccessFile? =
    platformFileManagerOpenFile(filename, mode)

/**
 * Закрывает файл (`file_close`, `file.c:14–17`, `file.h:34`) — делегирует
 * [platformFileManagerCloseFile] (C-делегат возвращает результат `fclose`).
 *
 * @param stream Открытый файл (может быть null)
 * @return 0 — «закрыт успешно» (всегда 0 — заглушка платформенного менеджера)
 */
fun fileClose(stream: RandomAccessFile?): Int = platformFileManagerCloseFile(stream)

/**
 * Проверяет расширение файла (`file_has_extension`, `file.c:19–33`,
 * `file.h:42`).
 *
 * Точный перенос: пустое/null-расширение → 1 (ветка C `!extension ||
 * !*extension`); иначе do-while-скан до первой точки или конца строки —
 * [String.indexOf] точный аналог (первое вхождение); точка найдена —
 * сравнить часть после точки, не найдена — `filename--` (указатель на
 * последний символ) → [String.takeLast] (для пустого имени — `""`, как в C:
 * NUL на позиции 0). Сравнение — через [platformFileManagerCompareFilename]
 * (результат 0 → 1).
 *
 * Последствие заглушки компаратора (всегда 0 — «имена равны»): функция
 * возвращает 1 для любого непустого расширения.
 *
 * @param filename Имя файла
 * @param extension Расширение (C-проверка `!extension` → nullable)
 * @return 1, если расширение совпадает (или расширение пустое)
 */
fun fileHasExtension(filename: String, extension: String?): Int {
    if (extension.isNullOrEmpty()) return 1
    val dotIndex = filename.indexOf('.')
    val part = if (dotIndex >= 0) filename.substring(dotIndex + 1)
    else filename.takeLast(1)
    return if (platformFileManagerCompareFilename(part, extension) == 0) 1 else 0
}

/**
 * Заменяет расширение файла (`file_change_extension`, `file.c:35–48`,
 * `file.h:50`).
 *
 * Расхождение: C мутирует `char`-буфер на месте (`void`-возврат, пишет
 * `e[0..2]` + NUL после первой точки); Kotlin-`String` неизменяема —
 * возвращает изменённую строку (`type-mapping.md`: выходной параметр →
 * возвращаемое значение); вызывающий код присваивает
 * `filename = fileChangeExtension(filename, ...)`. Точки нет — строка без
 * изменений (ветка C `if (c == '.')` не выполнена). C пишет ровно 4 байта —
 * расширение ожидается из 3 символов (`file.h:16`); [String.take]
 * воспроизводит и 3-символьное, и короткое (`"md"`), и длинное (`"abcd"` →
 * `"abc"`) расширение.
 *
 * @param filename Имя файла
 * @param newExtension Новое расширение (без ведущей точки)
 * @return Имя файла с заменённым расширением
 */
fun fileChangeExtension(filename: String, newExtension: String): String {
    val dotIndex = filename.indexOf('.')
    return if (dotIndex >= 0) filename.substring(0, dotIndex) + newExtension.take(3)
    else filename
}

/**
 * Дописывает расширение к файлу (`file_append_extension`, `file.c:50–63`,
 * `file.h:57`).
 *
 * Расхождение: C мутирует буфер на месте (`void`-возврат, дописывает '.' +
 * `e[0..2]` + NUL в конец); Kotlin возвращает новую строку (см.
 * [fileChangeExtension]).
 *
 * @param filename Имя файла
 * @param extension Расширение (без ведущей точки)
 * @return Имя файла с дописанным расширением
 */
fun fileAppendExtension(filename: String, extension: String): String =
    filename + "." + extension.take(3)

/**
 * Удаляет расширение файла (`file_remove_extension`, `file.c:65–76`,
 * `file.h:63`).
 *
 * Расхождение: C мутирует буфер на месте (`void`-возврат, пишет NUL на
 * позиции первой точки); Kotlin возвращает новую строку (см.
 * [fileChangeExtension]). Точки нет — строка без изменений. C-параметр
 * `uint8_t *filename` — NUL-терминированная строка (скан по '.'), не
 * байтовый буфер → `String` (type-mapping: `const char*` во внутренней
 * логике → `String`).
 *
 * @param filename Имя файла
 * @return Имя файла без расширения
 */
fun fileRemoveExtension(filename: String): String {
    val dotIndex = filename.indexOf('.')
    return if (dotIndex >= 0) filename.substring(0, dotIndex) else filename
}

/**
 * Проверяет существование файла (`file_exists`, `file.c:78–81`, `file.h:71`)
 * — ищет файл через dir-слой с учётом локализации:
 * [dirGetFile] отличен от null → 1. Вызывается из `hasVideo` модуля
 * `city/message.c` (`city/message.c:115`).
 *
 * Параметр — `ByteArray`, не `String`: единственный вызов передаёт буфер
 * `video_file[FILE_NAME_MAX]` (результат [encodingToUtf8]) — «порт следует
 * вызывающему коду» (решение заглушки, сохранено при переписи). Порт
 * конвертирует буфер в `String` до первого NUL (NUL-терминированная UTF-8
 * строка).
 *
 * Последствие заглушек платформенного слоя: [dirGetFile] всегда null →
 * функция всегда 0 — «файл не найден» (значение нетронутого C-состояния:
 * dir-слой пуст); ветка видео в `hasVideo` модуля `city/message.c` мертва —
 * видео-сообщения всегда воспроизводятся только звуком.
 *
 * @param filename Имя файла (буфер строки)
 * @param localizable Может ли файл быть локализованным (см. [MAY_BE_LOCALIZED])
 * @return 1, если файл существует (всегда 0 — заглушки платформенного слоя)
 */
fun fileExists(filename: ByteArray, localizable: Int): Int {
    var len = 0
    while (len < filename.size && filename[len] != 0.toByte()) len++
    val name = String(filename, 0, len, Charsets.UTF_8)
    return if (dirGetFile(name, localizable) != null) 1 else 0
}

/**
 * Удаляет файл (`file_remove`, `file.c:83–86`, `file.h:78`) — делегирует
 * [platformFileManagerRemoveFile] (C возвращает `remove(filename) == 0` →
 * 1 при успехе).
 *
 * Последствие заглушки платформенного менеджера: всегда 0 — «удаление не
 * удалось» (значение нетронутого C-состояния: файла нет).
 *
 * @param filename Имя файла
 * @return 1, если удаление успешно (всегда 0 — заглушка платформенного менеджера)
 */
fun fileRemove(filename: String): Int = platformFileManagerRemoveFile(filename)