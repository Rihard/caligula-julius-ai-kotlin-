package com.bsl90.exp.julius.core

/**
 * Случайные числа — порт `core/random.c` (+ `core/random.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции псевдослучайных
 * чисел, используемые портируемым кодом.
 */

/**
 * Возвращает следующий псевдослучайный байт (`random_byte`) — **заглушка**.
 *
 * Точный перенос: `core/random.c` возвращает следующий псевдослучайный байт
 * (`int8_t random_byte(void)` из `core/random.h:32`; вызывается из
 * [com.bsl90.exp.julius.building.addToMap] в ветке `BUILDING_NATIVE_HUT`
 * для выбора варианта хижин: `random_byte() & 1`).
 *
 * Заглушка: реализация `core/random.c` ещё не перенесена. Последствие:
 * `BUILDING_NATIVE_HUT` всегда получает оффсет 0 (всегда первый вариант
 * хижины) до переноса `core/random.c`.
 *
 * @return Псевдослучайный байт (пока всегда 0)
 */
fun randomByte(): Int = 0