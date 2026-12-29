package com.bsl90.exp.julius.core

/**
 * Значение параметра `localizable` — «без локализации» (`core/dir.h:10`).
 *
 * Часть сигнатурного API io-слоя (параметр `localizable` у
 * [ioReadFileIntoBuffer]); домашнего `core/Dir.kt` в проекте нет, поэтому
 * константа живёт рядом с io-заглушкой.
 */
const val NOT_LOCALIZED = 0

/**
 * Значение параметра `localizable` — «может быть локализован» (`core/dir.h:11`).
 *
 * Член анонимного C-enum `core/dir.h:9–13` (`NOT_LOCALIZED`,
 * `MAY_BE_LOCALIZED`, `MUST_BE_LOCALIZED`); домашний `core/Dir.kt` в проекте
 * нет, поэтому константа живёт рядом с io-заглушкой (прецедент
 * [NOT_LOCALIZED]). Используется `fileExists` модуля `core/file.c` из
 * `hasVideo` модуля `city/message.c`.
 */
const val MAY_BE_LOCALIZED = 1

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
 * @param localizable Может ли файл быть локализованным (см. [NOT_LOCALIZED])
 * @param buffer Буфер для чтения
 * @param maxSize Максимальное число байтов для чтения
 * @return Число прочитанных байтов (всегда 0 — заглушка)
 */
fun ioReadFileIntoBuffer(filepath: String, localizable: Int, buffer: ByteArray, maxSize: Int): Int = 0