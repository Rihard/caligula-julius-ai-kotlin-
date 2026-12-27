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

/**
 * Привлекательность в клетке (`map_desirability_get`) — **заглушка**.
 *
 * Точный перенос: `map/desirability.c:131` возвращает
 * `desirability_grid.items[grid_offset]`
 * (`int map_desirability_get(int grid_offset)` из `map/desirability.h:14`;
 * вызывается из [com.bsl90.exp.julius.building.setMarketGraphic],
 * [com.bsl90.exp.julius.building.setBathhouseGraphic] и
 * [com.bsl90.exp.julius.building.setSenateGraphic]).
 *
 * Заглушка: реализация `map/desirability.c` ещё не перенесена; возвращается 0 —
 * привлекательность 0. Последствие: графика рынка/бани/сената всегда
 * «неизящная» (`<= 30`) до переноса `map/desirability.c`.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @return Привлекательность клетки (пока 0)
 */
fun mapDesirabilityGet(gridOffset: Int): Int = 0