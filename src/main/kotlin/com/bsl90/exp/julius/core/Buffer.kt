package com.bsl90.exp.julius.core

/**
 * Буфер чтения/записи — полный порт `core/buffer.c` + `core/buffer.h`.
 *
 * Побайтовая память чтения/записи для бинарных данных (сейвы, игровые
 * файлы): курсор [index], флаг переполнения [overflow] и набор
 * little-endian функций чтения/записи целых (8/16/32 бита), raw-блоков,
 * пропуск и проверка конца.
 *
 * C-потребители (13 файлов, справочно — не портируются в этом change):
 * `game/file_io.c`, `city/data.c`, `core/random.c`, `core/image.c`,
 * `core/lang.c`, `map/grid.c`, `figure/route.c`, `empire/empire.c`,
 * `sound/city.c`, `game/file.c`, `game/settings.c`, `scenario/scenario.c`.
 *
 * Этот файл был заглушкой (все методы no-op) — переписан при переносе
 * `core/buffer.c`; вместе с ним устранён известный дефект затенения
 * `size` в `checkSize` (`type-mapping.md`).
 */
class Buffer {
    /**
     * Данные (`buffer.h:15`).
     *
     * C `uint8_t *data` — указатель на чужую память без копирования;
     * [ByteArray] — ссылка, семантика «не копируем» сохранена (D1).
     */
    private var data: ByteArray = ByteArray(0)

    /**
     * Размер данных (`buffer.h:16`).
     *
     * C `int size` — только для чтения.
     */
    private var size: Int = 0

    /**
     * Байты, прочитанные/записанные до текущего момента (`buffer.h:17`).
     *
     * C `int index` — курсор чтения/записи.
     */
    private var index: Int = 0

    /**
     * Флаг переполнения (`buffer.h:18`).
     *
     * C `int overflow` — 1 после попытки прочитать/записать за конец
     * буфера. Остался `Int` (0/1) как в C: C-код [overflow] только
     * пишет, не читая (D4).
     */
    private var overflow: Int = 0

    /**
     * Инициализирует буфер данными и размером (`buffer_init`,
     * `buffer.c:5–11`).
     *
     * C `void buffer_init(buffer *buffer, void *data, int size)` —
     * `void*` переосмыслен по вызывающему коду (`game/file_io.c`: чтение
     * файла в буфер) как [ByteArray]; данные не копируются — как C-указатель
     * (D1).
     *
     * @param data Данные для использования
     * @param size Размер данных
     */
    fun init(data: ByteArray, size: Int) {
        this.data = data
        this.size = size
        this.index = 0
        this.overflow = 0
    }

    /**
     * Сбрасывает буфер так, чтобы чтение/запись снова шли с начала
     * (`buffer_reset`, `buffer.c:13–17`).
     *
     * Данные и размер сохраняются; сбрасываются только курсор и флаг
     * переполнения.
     */
    fun reset() {
        index = 0
        overflow = 0
    }

    /**
     * Устанавливает курсор чтения/записи на указанный офсет (`buffer_set`,
     * `buffer.c:19–22`).
     *
     * Без проверки границ и без сброса [overflow] — как в C.
     *
     * @param offset Офсет, на который установить курсор
     */
    fun set(offset: Int) {
        index = offset
    }

    /**
     * Проверяет, что [size] байт помещаются до конца буфера
     * (`check_size`, `buffer.c:24–31`) — **приватный** порт static-функции.
     *
     * При нехватке места устанавливает [overflow] = 1 и отклоняет операцию.
     * Проверка честная: параметр [size] и поле [size] различимы через
     * `this.size` (дефект затенения заглушки устранён, D3).
     *
     * @param size Количество байт, которое должно поместиться
     * @return `true` — есть место, `false` — переполнение
     */
    private fun checkSize(size: Int): Boolean {
        if (index + size > this.size) {
            overflow = 1
            return false
        }
        return true
    }

    /**
     * Записывает 8-битное беззнаковое целое (`buffer_write_u8`,
     * `buffer.c:33–38`).
     *
     * При переполнении — no-op (C: без ветки else).
     *
     * @param value Значение для записи
     */
    fun writeU8(value: Int) {
        if (checkSize(1)) {
            data[index++] = value.toByte()
        }
    }

    /**
     * Записывает 16-битное беззнаковое целое (`buffer_write_u16`,
     * `buffer.c:40–46`).
     *
     * Little-endian: младший байт первым. При переполнении — no-op.
     *
     * @param value Значение для записи
     */
    fun writeU16(value: Int) {
        if (checkSize(2)) {
            data[index++] = (value and 0xff).toByte()
            data[index++] = ((value shr 8) and 0xff).toByte()
        }
    }

    /**
     * Записывает 32-битное беззнаковое целое (`buffer_write_u32`,
     * `buffer.c:48–56`).
     *
     * Little-endian: младший байт первым. При переполнении — no-op.
     *
     * @param value Значение для записи
     */
    fun writeU32(value: Int) {
        if (checkSize(4)) {
            data[index++] = (value and 0xff).toByte()
            data[index++] = ((value shr 8) and 0xff).toByte()
            data[index++] = ((value shr 16) and 0xff).toByte()
            data[index++] = ((value shr 24) and 0xff).toByte()
        }
    }

    /**
     * Записывает 8-битное знаковое целое (`buffer_write_i8`,
     * `buffer.c:58–63`).
     *
     * Побайтовая маска `& 0xff` — та же раскладка, что у [writeU8]
     * (различие `int8_t`/`uint8_t` в C — только на уровне типа, D5).
     * При переполнении — no-op.
     *
     * @param value Значение для записи
     */
    fun writeI8(value: Int) {
        if (checkSize(1)) {
            data[index++] = (value and 0xff).toByte()
        }
    }

    /**
     * Записывает 16-битное знаковое целое (`buffer_write_i16`,
     * `buffer.c:65–71`).
     *
     * Little-endian, та же раскладка, что у [writeU16] (D5). При
     * переполнении — no-op.
     *
     * @param value Значение для записи
     */
    fun writeI16(value: Int) {
        if (checkSize(2)) {
            data[index++] = (value and 0xff).toByte()
            data[index++] = ((value shr 8) and 0xff).toByte()
        }
    }

    /**
     * Записывает 32-битное знаковое целое (`buffer_write_i32`,
     * `buffer.c:73–81`).
     *
     * Little-endian, та же раскладка, что у [writeU32] (D5). При
     * переполнении — no-op.
     *
     * @param value Значение для записи
     */
    fun writeI32(value: Int) {
        if (checkSize(4)) {
            data[index++] = (value and 0xff).toByte()
            data[index++] = ((value shr 8) and 0xff).toByte()
            data[index++] = ((value shr 16) and 0xff).toByte()
            data[index++] = ((value shr 24) and 0xff).toByte()
        }
    }

    /**
     * Записывает raw-данные из массива (`buffer_write_raw`,
     * `buffer.c:83–89`).
     *
     * Точный перенос: `core/buffer.h:90` объявляет
     * `void buffer_write_raw(buffer *buffer, const void *value, int size)` —
     * C копирует `size` байт из `void*` в буфер (`memcpy`). `void*`
     * переосмыслен по вызывающему коду: единственный вызов — `other_player`
     * (`int8_t[18068]`, `city/data.c:54`), поэтому параметр — [IntArray];
     * записывается по одному байту на элемент (`value & 0xff`, D2).
     * При переполнении — no-op.
     *
     * @param values Массив значений для записи
     * @param size Количество значений для записи
     */
    fun writeRaw(values: IntArray, size: Int) {
        if (checkSize(size)) {
            for (i in 0 until size) {
                data[index++] = (values[i] and 0xff).toByte()
            }
        }
    }

    /**
     * Читает 8-битное беззнаковое целое (`buffer_read_u8`,
     * `buffer.c:91–98`).
     *
     * При переполнении возвращает 0 (C: ветка else).
     *
     * @return Прочитанное значение
     */
    fun readU8(): Int {
        return if (checkSize(1)) {
            data[index++].toInt() and 0xff
        } else {
            0
        }
    }

    /**
     * Читает 16-битное беззнаковое целое (`buffer_read_u16`,
     * `buffer.c:100–109`).
     *
     * Little-endian: `b0 | (b1 << 8)`. При переполнении возвращает 0.
     *
     * @return Прочитанное значение
     */
    fun readU16(): Int {
        return if (checkSize(2)) {
            val b0 = data[index++].toInt() and 0xff
            val b1 = data[index++].toInt() and 0xff
            b0 or (b1 shl 8)
        } else {
            0
        }
    }

    /**
     * Читает 32-битное беззнаковое целое (`buffer_read_u32`,
     * `buffer.c:111–122`).
     *
     * Little-endian: `b0 | (b1 << 8) | (b2 << 16) | (b3 << 24)`. При
     * переполнении возвращает 0.
     *
     * @return Прочитанное значение
     */
    fun readU32(): Int {
        return if (checkSize(4)) {
            val b0 = data[index++].toInt() and 0xff
            val b1 = data[index++].toInt() and 0xff
            val b2 = data[index++].toInt() and 0xff
            val b3 = data[index++].toInt() and 0xff
            b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
        } else {
            0
        }
    }

    /**
     * Читает 8-битное знаковое целое (`buffer_read_i8`,
     * `buffer.c:124–131`).
     *
     * C возвращает `(int8_t) buf->data[...]` с промоушеном до `int` —
     * знаковое расширение байта (`Byte.toInt()`, -128..127, D5). При
     * переполнении возвращает 0.
     *
     * @return Прочитанное значение
     */
    fun readI8(): Int {
        return if (checkSize(1)) {
            data[index++].toInt()
        } else {
            0
        }
    }

    /**
     * Читает 16-битное знаковое целое (`buffer_read_i16`,
     * `buffer.c:133–142`).
     *
     * C возвращает `(int16_t) (b0 | (b1 << 8))` — сборка little-endian со
     * знаковым расширением 16-бит результата (`toShort().toInt()`, D5).
     * При переполнении возвращает 0.
     *
     * @return Прочитанное значение
     */
    fun readI16(): Int {
        return if (checkSize(2)) {
            val b0 = data[index++].toInt() and 0xff
            val b1 = data[index++].toInt() and 0xff
            (b0 or (b1 shl 8)).toShort().toInt()
        } else {
            0
        }
    }

    /**
     * Читает 32-битное знаковое целое (`buffer_read_i32`,
     * `buffer.c:144–155`).
     *
     * C возвращает `(int32_t) (b0 | (b1 << 8) | (b2 << 16) | (b3 << 24))` —
     * сборка little-endian; у Kotlin `Int` 32-битный, знаковое расширение
     * не нужно (D5). При переполнении возвращает 0.
     *
     * @return Прочитанное значение
     */
    fun readI32(): Int {
        return if (checkSize(4)) {
            val b0 = data[index++].toInt() and 0xff
            val b1 = data[index++].toInt() and 0xff
            val b2 = data[index++].toInt() and 0xff
            val b3 = data[index++].toInt() and 0xff
            b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
        } else {
            0
        }
    }

    /**
     * Читает raw-данные в массив (`buffer_read_raw`, `buffer.c:157–166`).
     *
     * Точный перенос: `core/buffer.h:141` объявляет
     * `int buffer_read_raw(buffer *buffer, void *value, int max_size)` — C
     * читает до `max_size` байт в `void*` (`memcpy`) и возвращает количество
     * прочитанных байт. `void*` переосмыслен по вызывающему коду:
     * единственный вызов — `other_player` (`int8_t[18068]`,
     * `city/data.c:531`), поэтому параметр — [IntArray]; читается по одному
     * байту на элемент (D2).
     *
     * Расхождение с C: элемент `int8_t` знаковый, а в [IntArray] пишется
     * байт `0..255` без знакового расширения — правило «`Int` везде, без
     * эмуляции сужения» (`type-mapping.md`); данные raw-блока непрозрачные
     * (`unused.otherPlayer`, D2).
     *
     * В отличие от целочисленных чтений, [checkSize] не вызывается и
     * [overflow] не устанавливается — C читает «сколько влезло»
     * (`buffer.c:159–161`).
     *
     * @param values Массив значений для чтения
     * @param size Максимальное количество значений для чтения
     * @return Количество прочитанных значений
     */
    fun readRaw(values: IntArray, size: Int): Int {
        var remaining = this.size - index
        if (remaining > size) {
            remaining = size
        }
        for (i in 0 until remaining) {
            values[i] = data[index++].toInt() and 0xff
        }
        return remaining
    }

    /**
     * Пропускает указанное количество байт (`buffer_skip`,
     * `buffer.c:168–171`).
     *
     * Без проверки границ и без [overflow] — как в C.
     *
     * @param count Количество байт для пропуска
     */
    fun skip(count: Int) {
        index += count
    }

    /**
     * Возвращает, находится ли курсор в конце буфера (`buffer_at_end`,
     * `buffer.c:173–176`).
     *
     * C `return buf->index >= buf->size` — `Int`-возврат переосмыслен как
     * `Boolean` (условие используется только как условие).
     *
     * @return `true`, если курсор в конце буфера
     */
    fun atEnd(): Boolean {
        return index >= size
    }
}