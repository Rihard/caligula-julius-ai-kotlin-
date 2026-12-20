package com.bsl90.exp.julius.map

/**
 * Рельеф карты — порт `map/terrain.c` (+ `map/terrain.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции проверки рельефа,
 * используемые портируемым кодом.
 */

/**
 * Рельеф граничит с водой (`map_terrain_is_adjacent_to_water`) — **заглушка**.
 *
 * Точный перенос: `map/terrain.c` проверяет, граничит ли участок размером
 * [size] клеток в точке `(x, y)` с водой (вызывается из
 * [com.bsl90.exp.julius.building.buildingCreate] для поля
 * `is_adjacent_to_water`).
 *
 * Заглушка: реализация `map/terrain.c` ещё не перенесена.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер здания в клетках
 * @return 1, если участок граничит с водой (пока 0)
 */
fun mapTerrainIsAdjacentToWater(x: Int, y: Int, size: Int): Int = 0