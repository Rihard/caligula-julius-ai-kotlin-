package com.bsl90.exp.julius.building

/**
 * Состояние здания — порт enum `building_state` из `building/type.h`.
 *
 * Числовые значения совпадают с C-перечислением.
 */
enum class BuildingState(val value: Int) {
    /** BUILDING_STATE_UNUSED = 0 */
    UNUSED(0),

    /** BUILDING_STATE_IN_USE = 1 */
    IN_USE(1),

    /** BUILDING_STATE_UNDO = 2 */
    UNDO(2),

    /** BUILDING_STATE_CREATED = 3 */
    CREATED(3),

    /** BUILDING_STATE_RUBBLE = 4 */
    RUBBLE(4),

    /** BUILDING_STATE_DELETED_BY_GAME = 5 */
    DELETED_BY_GAME(5),

    /** BUILDING_STATE_DELETED_BY_PLAYER = 6 */
    DELETED_BY_PLAYER(6),
}