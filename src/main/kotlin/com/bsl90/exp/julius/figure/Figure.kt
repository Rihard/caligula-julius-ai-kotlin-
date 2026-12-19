package com.bsl90.exp.julius.figure

/**
 * Фигура — порт структуры `figure` из `figure/figure.h`.
 *
 * ЗАГЛУШКА: оставлены только поля, используемые портируемым кодом;
 * полный набор полей C-структуры будет добавлен по мере переноса модулей.
 */
data class Figure(
    /** int id — идентификатор фигуры. */
    var id: Int = 0,

    /** unsigned char state — состояние фигуры (FIGURE_STATE_*). */
    var state: Int = 0,

    /** unsigned char action_state — текущее действие. */
    var actionState: Int = 0,

    /** short building_id — идентификатор здания. */
    var buildingId: Int = 0,

    /** short formation_id — идентификатор формации. */
    var formationId: Int = 0,

    /** unsigned char destination_x — координата X назначения. */
    var destinationX: Int = 0,

    /** unsigned char destination_y — координата Y назначения. */
    var destinationY: Int = 0,

    /** short destination_grid_offset — смещение клетки назначения. */
    var destinationGridOffset: Int = 0,

    /** unsigned char formation_at_rest — флаг покоя формации. */
    var formationAtRest: Int = 0,
)