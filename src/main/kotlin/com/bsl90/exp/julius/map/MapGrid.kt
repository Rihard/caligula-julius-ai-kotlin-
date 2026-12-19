package com.bsl90.exp.julius.map

/**
 * Сетка карты — порт `map/grid.h`.
 *
 * ЗАГЛУШКА: реализованы только функции, используемые портируемым кодом;
 * полный набор будет добавлен по мере переноса модулей.
 */

/**
 * Возвращает смещение клетки по координатам.
 *
 * Точный перенос `map_grid_offset`.
 *
 * @param x Координата X
 * @param y Координата Y
 * @return Смещение клетки
 */
fun mapGridOffset(x: Int, y: Int): Int = 0

/**
 * Проверяет доступ по дороге.
 *
 * Точный перенос `map_has_road_access` из `map/road_access.h`.
 *
 * @param x Координата X
 * @param y Координата Y
 * @param size Размер здания
 * @param road Точка назначения: при успехе записывается клетка дороги
 * @return `1`, если доступ есть, иначе `0`
 */
fun mapGridHasRoadAccess(x: Int, y: Int, size: Int, road: MapPoint): Boolean = false