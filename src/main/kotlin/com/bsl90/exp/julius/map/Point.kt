package com.bsl90.exp.julius.map

/**
 * Точка карты — порт структуры `map_point` из `map/point.h`.
 */
data class MapPoint(
    /** int x — координата X. */
    var x: Int = 0,

    /** int y — координата Y. */
    var y: Int = 0,
)

/**
 * Тайл карты — порт структуры `map_tile` из `map/point.h:9–13`.
 *
 * В отличие от [MapPoint] хранит смещение клетки на сетке (`grid_offset`).
 * Дефолты полей = memset-0.
 */
data class MapTile(
    /** int x — координата X. */
    var x: Int = 0,

    /** int y — координата Y. */
    var y: Int = 0,

    /** int grid_offset — смещение клетки на сетке карты. */
    var gridOffset: Int = 0,
)