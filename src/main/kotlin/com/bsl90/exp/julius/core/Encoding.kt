package com.bsl90.exp.julius.core

/**
 * Кодировки — файл-заглушка модуля `core/encoding.c` (+ `core/encoding.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `core/encoding.c` этот файл
 * дополняется реальными функциями на месте (таблица UTF-8, корейская,
 * китайская и японская кодировки).
 */

/**
 * Конвертирует внутреннюю кодировку в UTF-8 (`encoding_to_utf8`) — **заглушка**.
 *
 * Точный перенос: `core/encoding.c:919–934` при отсутствии таблицы кодировок
 * (`data.to_utf8_table`) выбирает ветку по `data.encoding` (корейская,
 * традиционная/упрощённая китайская, японская), а в ветке «иначе» пишет
 * `*output = 0` — пустую строку
 * (`void encoding_to_utf8(const uint8_t *input, char *output, int
 * output_length, int decompose)` из `core/encoding.h:63`; вызывается из
 * `hasVideo` модуля `city/message.c` — `city/message.c:114`).
 *
 * Заглушка: реализация `core/encoding.c` ещё не перенесена; пишет нулевой
 * байт в `output[0]` — пустую строку (ветка «иначе» C без таблицы кодировок).
 * Последствие: `hasVideo` модуля `city/message.c` всегда получает пустую
 * строку имени видео-файла → ветка видео мертва (звук воспроизводится без
 * видео).
 *
 * @param input Входные данные во внутренней кодировке (`const uint8_t*`;
 *   NULL-проверка у вызывающего — `hasVideo`)
 * @param output Буфер записи UTF-8 (в C — `char*` как место записи →
 *   `ByteArray`)
 * @param outputLength Длина буфера [output]
 * @param decompose Нужна ли декомпозиция юникод-символов
 */
fun encodingToUtf8(input: ByteArray?, output: ByteArray, outputLength: Int, decompose: Int) {
    // Заглушка: core/encoding.c при отсутствии таблицы кодировок пишет *output = 0.
    output[0] = 0
}