package com.bsl90.exp.julius.core

/**
 * Direction — модуль `core/direction.h` (header-only: `direction.c` нет).
 *
 * Константы направлений: anonymous-enum `direction_type` — 8 компасных
 * направлений ([DirectionType.DIR_0_TOP]…[DirectionType.DIR_7_TOP_LEFT]),
 * [DirectionType.DIR_8_NONE] и 4 состояния фигур
 * ([DirectionType.DIR_FIGURE_AT_DESTINATION],
 * [DirectionType.DIR_FIGURE_REROUTE], [DirectionType.DIR_FIGURE_LOST],
 * [DirectionType.DIR_FIGURE_ATTACK]).
 *
 * C-потребители (13 файлов, справочно): `input/scroll.c`, `figure/figure.h`,
 * `city/view.c`, `map/orientation.c`, `map/routing_terrain.c`,
 * `map/road_aqueduct.c`, `map/bridge.c`, `map/building_tiles.c`,
 * `map/tiles.c`, `core/calc.h`, `game/orientation.c`, `widget/city.c`,
 * `widget/sidebar/city.c`. Kotlin-потребители: `core/Calc.kt`
 * ([calcGeneralDirection], [calcMissileShooterDirection]),
 * `building/Figure.kt`, `city/View.kt` и др.
 *
 * Зависимостей нет: `direction.h` не содержит includes, enum самодостаточен.
 */

/**
 * Направление — порт enum `direction_type` из `core/direction.h`.
 *
 * Числовые значения совпадают с C-перечислением.
 */
enum class DirectionType(val value: Int) {
    /** DIR_0_TOP = 0 */
    DIR_0_TOP(0),

    /** DIR_1_TOP_RIGHT = 1 */
    DIR_1_TOP_RIGHT(1),

    /** DIR_2_RIGHT = 2 */
    DIR_2_RIGHT(2),

    /** DIR_3_BOTTOM_RIGHT = 3 */
    DIR_3_BOTTOM_RIGHT(3),

    /** DIR_4_BOTTOM = 4 */
    DIR_4_BOTTOM(4),

    /** DIR_5_BOTTOM_LEFT = 5 */
    DIR_5_BOTTOM_LEFT(5),

    /** DIR_6_LEFT = 6 */
    DIR_6_LEFT(6),

    /** DIR_7_TOP_LEFT = 7 */
    DIR_7_TOP_LEFT(7),

    /** DIR_8_NONE = 8 */
    DIR_8_NONE(8),

    /**
     * DIR_FIGURE_AT_DESTINATION = 8 — дублирует значение [DIR_8_NONE],
     * как в C: две разные константы одного перечисления с одним значением.
     */
    DIR_FIGURE_AT_DESTINATION(8),

    /** DIR_FIGURE_REROUTE = 9 */
    DIR_FIGURE_REROUTE(9),

    /** DIR_FIGURE_LOST = 10 */
    DIR_FIGURE_LOST(10),

    /** DIR_FIGURE_ATTACK = 11 */
    DIR_FIGURE_ATTACK(11),
}