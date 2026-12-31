package com.bsl90.exp.julius.core

/**
 * Строковые функции — частичный порт `core/string.c` (объявления —
 * `core/string.h`).
 *
 * Перенесены две чистые функции без зависимостей — [stringLength] и
 * [stringToInt]; остальные функции `core/string.c` будут перенесены при
 * порте модуля.
 *
 * C-семантика указателя `const uint8_t *str` отображена в пару
 * (`ByteArray`, `offset: Int`) — позицию первого байта строки в буфере.
 */

/**
 * Длина байтовой строки до терминатора 0 (`string_length`,
 * `core/string.c:31–39`).
 *
 * @param str Буфер со строкой
 * @param offset Позиция первого байта строки в [str]
 * @return Число байтов до терминатора 0
 */
fun stringLength(str: ByteArray, offset: Int): Int {
    var length = 0
    var i = offset
    while (str[i] != 0.toByte()) {
        length++
        i++
    }
    return length
}

/**
 * Разбор целого числа из байтовой строки (`string_to_int`,
 * `core/string.c:53–78`).
 *
 * Точный перенос: необязательный знак `-`, затем цифры; если цифр больше
 * 8 — возвращается 0. Значение накапливается по таблице множителей C
 * (`multipliers`, `core/string.c:55`).
 *
 * @param str Буфер со строкой
 * @param offset Позиция первого байта строки в [str]
 * @return Разобранное целое число или 0, если цифр больше 8
 */
fun stringToInt(str: ByteArray, offset: Int): Int {
    val multipliers = intArrayOf(1, 10, 100, 1000, 10000, 100000, 1000000, 10000000)
    var ptr = offset
    var negative = 0
    var numChars = 0
    if (str[ptr] == '-'.code.toByte()) {
        negative = 1
        ptr++
    }
    while (str[ptr] >= '0'.code.toByte() && str[ptr] <= '9'.code.toByte()) {
        numChars++
        ptr++
    }
    if (numChars > 8) {
        return 0
    }
    ptr = offset
    if (str[ptr] == '-'.code.toByte()) {
        ptr++
    }
    var result = 0
    while (numChars != 0) {
        numChars--
        result += multipliers[numChars] * (str[ptr] - '0'.code.toByte())
        ptr++
    }
    if (negative != 0) {
        result = -result
    }
    return result
}

/**
 * Копирование байтовой строки с ограничением длины (`string_copy`) —
 * **заглушка**.
 *
 * Точный перенос: `core/string.c:16–29` копирует байты из [src] в [dst] до
 * терминатора 0 или [maxlength] байт; при заполнении ровно [maxlength]
 * байт терминатор 0 пишется поверх последнего байта (иначе — в конец);
 * объявление — `core/string.h:25`.
 *
 * Заглушка: реализация `core/string.c` не перенесена; no-op. Последствие:
 * текст в слот предупреждения не копируется, слот остаётся с нулевым
 * (пустым) буфером — `cityWarningShowCustom` модуля `city/warning.c`
 * помечает слот занятым, но текст пустой.
 *
 * @param src Буфер с исходной строкой
 * @param srcOffset Позиция первого байта строки в [src]
 * @param dst Буфер назначения
 * @param dstOffset Позиция первого байта в [dst]
 * @param maxlength Максимальная длина строки назначения
 */
fun stringCopy(src: ByteArray, srcOffset: Int, dst: ByteArray, dstOffset: Int, maxlength: Int) {
    // Заглушка: core/string.c копирует строку с ограничением maxlength.
}