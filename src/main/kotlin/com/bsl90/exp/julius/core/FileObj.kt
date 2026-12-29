package com.bsl90.exp.julius.core

/**
 * Файлы — файл-заглушка модуля `core/file.c` (+ `core/file.h`).
 *
 * Имя `FileObj` — правило исключений именования: `file.c` в PascalCase даёт
 * `File`, который конфликтует с `java.io.File` / `kotlin.io.File`.
 *
 * Один C-модуль — один Kotlin-файл: при переносе `core/file.c` этот файл
 * дополняется реальными функциями на месте (чтение/запись/удаление файлов).
 */

/**
 * FILE_NAME_MAX = 300 — `#define` из `core/file.h:19` — максимальная длина
 * имени файла (в C — буфер `char video_file[FILE_NAME_MAX]` в `hasVideo`
 * модуля `city/message.c`).
 */
const val FILE_NAME_MAX = 300

/**
 * Проверяет существование файла (`file_exists`) — **заглушка**.
 *
 * Точный перенос: `core/file.c:78–81` возвращает
 * `NULL != dir_get_file(filename, localizable)` — ищет файл через
 * dir-слой с учётом локализации
 * (`int file_exists(const char *filename, int localizable)` из
 * `core/file.h:71`; вызывается из `hasVideo` модуля `city/message.c` —
 * `city/message.c:115`).
 *
 * Заглушка: реализация `core/file.c` ещё не перенесена; возвращает 0 —
 * «файл не найден» (значение нетронутого C-состояния: dir-слой пуст).
 * Последствие: ветка видео в `hasVideo` модуля `city/message.c` мертва —
 * видео-сообщения всегда воспроизводятся только звуком.
 *
 * Параметр — `ByteArray`, не `String`: единственный вызов передаёт буфер
 * `video_file[FILE_NAME_MAX]` (результат [encodingToUtf8]) — «буфер строки →
 * ByteArray» (type-mapping). Расхождение с [ioReadFileIntoBuffer]
 * (`core/Io.kt:28`, параметр `filepath: String`) зафиксировано здесь: C-
 * заголовки разные (`const char *filename` у `file_exists` против
 * `const char *filepath` у `io_read_file_into_buffer`), порт следует
 * вызывающему коду.
 *
 * @param filename Имя файла (буфер строки)
 * @param localizable Может ли файл быть локализованным (см. [MAY_BE_LOCALIZED])
 * @return 1, если файл существует (всегда 0 — заглушка)
 */
fun fileExists(filename: ByteArray, localizable: Int): Int = 0