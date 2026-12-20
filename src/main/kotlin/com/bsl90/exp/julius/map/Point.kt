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