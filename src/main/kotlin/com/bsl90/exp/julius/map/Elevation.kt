package com.bsl90.exp.julius.map

/**
 * Высота карты — порт `map/elevation.c` (+ `map/elevation.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции чтения высоты,
 * используемые портируемым кодом.
 */

/**
 * Высота в точке (`map_elevation_at`) — **заглушка**.
 *
 * Точный перенос: `map/elevation.c` возвращает высоту (elevation) карты
 * в клетке с [gridOffset] (вызывается из
 * [com.bsl90.exp.julius.building.buildingUpdateDesirability]).
 *
 * Заглушка: реализация `map/elevation.c` ещё не перенесена.
 *
 * @param gridOffset Смещение клетки в сетке карты
 * @return Высота карты (пока 0)
 */
fun mapElevationAt(gridOffset: Int): Int = 0