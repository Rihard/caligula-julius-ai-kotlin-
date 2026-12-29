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

/**
 * Возвращает альтернативный псевдослучайный байт (`random_byte_alt`) — **заглушка**.
 *
 * Точный перенос: `core/random.c:62–65` возвращает `data.random2_7bit` —
 * второй (альтернативный) 7-битный генератор (`int8_t random_byte_alt(void)`
 * из `core/random.h:38`).
 *
 * Заглушка: реализация `core/random.c` ещё не перенесена; возвращается 0.
 * Последствие: `randomByteAlt() & 3` = 0 — ставка Rome меняется на 1, не 1–4,
 * за вызов (`cityLaborRaiseWagesRome`/`cityLaborLowerWagesRome`) до переноса
 * `core/random.c`.
 *
 * @return Альтернативный псевдослучайный байт (пока всегда 0)
 */
fun randomByteAlt(): Int = 0

/**
 * Возвращает целое из пула случайных чисел по индексу (`random_from_pool`) —
 * **заглушка**.
 *
 * Точный перенос: `core/random.c:72–75` возвращает
 * `data.pool[(data.pool_index + index) % MAX_RANDOM]` (`MAX_RANDOM = 100`)
 * (`int32_t random_from_pool(int index)` из `core/random.h:51`).
 *
 * Заглушка: реализация `core/random.c` ещё не перенесена; всегда возвращается
 * 0. Последствие: послойная перепись в `city/Population.kt` «вырождена» до
 * переноса `core/random.c` — `addToCensus` всегда получает возраст 0 (чётные
 * итерации — 0, нечётные — 20 после `+20`), `removeFromCensus` всегда выбирает
 * возраст 0.
 *
 * @param index Индекс в пуле
 * @return Случайное целое из пула (пока всегда 0)
 */
fun randomFromPool(index: Int): Int = 0