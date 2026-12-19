package com.bsl90.exp.julius.core

/**
 * Буфер чтения/записи — порт структуры `buffer` из `core/buffer.h`.
 *
 * ЗАГЛУШКА: реализованы только методы, используемые портируемым кодом;
 * полный набор будет добавлен по мере переноса модулей.
 */
class Buffer {
    /** Массив данных. */
    private var data: ByteArray = ByteArray(0)

    /** Размер данных. */
    private var size: Int = 0

    /** Индекс чтения/записи. */
    private var index: Int = 0

    /** Признак переполнения. */
    private var overflow: Int = 0

    /**
     * Записывает 32-битное целое число.
     *
     * Точный перенос `buffer_write_i32`.
     *
     * @param value Значение для записи
     */
    fun writeI32(value: Int) {
        // ЗАГЛУШКА: реализация будет добавлена при переносе core/buffer.c
    }

    /**
     * Читает 32-битное целое число.
     *
     * Точный перенос `buffer_read_i32`.
     *
     * @return Прочитанное значение
     */
    fun readI32(): Int {
        // ЗАГЛУШКА: реализация будет добавлена при переносе core/buffer.c
        return 0
    }
}