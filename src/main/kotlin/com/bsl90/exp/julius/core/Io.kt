package com.bsl90.exp.julius.core

/**
 * Читает файл целиком в буфер (`io_read_file_into_buffer`, `core/io.h:19`) —
 * **заглушка**.
 *
 * В C (`core/io.c`) читает файл через dir/file-слой и возвращает число
 * прочитанных байтов. Последствие заглушки: всегда возвращается 0 —
 * «файл не найден», поэтому [com.bsl90.exp.julius.building.ModelRegistry.modelLoad]
 * всегда завершается на ветке «файл не найден» и возвращает 0 (массивы
 * моделей остаются нулевыми).
 *
 * @param filepath Файл для чтения
 * @param localizable Может ли файл быть локализованным (см. [NOT_LOCALIZED]
 *   в `core/Dir.kt`)
 * @param buffer Буфер для чтения
 * @param maxSize Максимальное число байтов для чтения
 * @return Число прочитанных байтов (всегда 0 — заглушка)
 */
fun ioReadFileIntoBuffer(filepath: String, localizable: Int, buffer: ByteArray, maxSize: Int): Int = 0