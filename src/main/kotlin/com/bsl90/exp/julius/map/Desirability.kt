package com.bsl90.exp.julius.map

/**
 * Привлекательность карты — порт `map/desirability.c` (+ `map/desirability.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции расчёта
 * привлекательности, используемые портируемым кодом.
 */

/**
 * Максимальная привлекательность в точке (`map_desirability_get_max`) — **заглушка**.
 *
 * Точный перенос: `map/desirability.c` возвращает максимальную
 * привлекательность (desirability) в клетке `(x, y)` размером [size]
 * (вызывается из [com.bsl90.exp.julius.building.buildingUpdateDesirability]).
 *
 * Заглушка: реализация `map/desirability.c` ещё не перенесена.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер здания в клетках
 * @return Максимальная привлекательность (пока 0)
 */
fun mapDesirabilityGetMax(x: Int, y: Int, size: Int): Int = 0