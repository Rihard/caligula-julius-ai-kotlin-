package com.bsl90.exp.julius.figure

/**
 * Движение фигур — файл-заглушка модуля `figure/movement.c` (+ `figure/movement.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `figure/movement.c` этот файл
 * дополняется реальными функциями на месте (перемещение по дороге, блуждание,
 * преследование, cross-country движение, атака).
 */

/**
 * Инициализирует блуждание фигуры (`figure_movement_init_roaming`) — **заглушка**.
 *
 * Точный перенос: `figure/movement.c:241` выставляет `progress_on_tile = 15`,
 * `roam_choose_destination = 0`, `roam_ticks_until_next_turn = -1`,
 * `roam_turn_direction = 2`; берёт `figure_roam_direction` здания с инкрементом
 * на 2 (сброс при `> 6`), выбирает точку на расстоянии 8 клеток в этом
 * направлении (с `map_grid_bound`) и ищет ближайшую дорогу в радиусе 6
 * (`map_closest_road_within_radius`); при неудаче выставляет
 * `roam_choose_destination = 1`
 * (`void figure_movement_init_roaming(figure *f)` из `figure/movement.h:6`;
 * вызывается из [com.bsl90.exp.julius.building.createRoamingFigure],
 * [com.bsl90.exp.julius.building.generateLaborSeeker] и
 * [com.bsl90.exp.julius.building.spawnPatrician]).
 *
 * Заглушка: реализация `figure/movement.c` ещё не перенесена; тело пустое —
 * roam-поля фигуры (`progress_on_tile`, `roam_choose_destination`,
 * `roam_ticks_until_next_turn`, `roam_turn_direction`) не инициализируются,
 * точка блуждания не выбирается. Последствие: блужающие фигуры не получают
 * цель движения до переноса `figure/movement.c`.
 *
 * @param f Фигура
 */
fun figureMovementInitRoaming(f: Figure) {
    // Заглушка: figure/movement.c инициализирует блуждание фигуры.
}