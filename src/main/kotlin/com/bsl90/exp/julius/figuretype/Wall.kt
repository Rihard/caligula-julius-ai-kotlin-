package com.bsl90.exp.julius.figuretype

/**
 * Стены — файл-заглушка модуля `figuretype/wall.c` (+ `figuretype/wall.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `figuretype/wall.c` этот
 * файл дополняется реальными функциями на месте (действия баллисты и часовых
 * стен, перестроение маршрутов).
 */

/**
 * Убивает живых часовых башни (`figure_kill_tower_sentries_at`) — **заглушка**.
 *
 * Точный перенос: `figuretype/wall.c:317` проходит по всем фигурам и для живых
 * (`!figure_is_dead`) часовых стен (`FIGURE_TOWER_SENTRY`) в радиусе 1 от
 * `(x, y)` (`calc_maximum_distance(f->x, f->y, x, y) <= 1`) переводит их в
 * состояние `FIGURE_STATE_DEAD`
 * (`void figure_kill_tower_sentries_at(int x, int y)` из `figuretype/wall.h:12`;
 * вызывается из [com.bsl90.exp.julius.building.buildingDestroyByEnemy] при
 * разрушении стены врагом).
 *
 * Заглушка: реализация `figuretype/wall.c` ещё не перенесена.
 * Последствие: часовые не убиваются — при разрушении стены часовые продолжают
 * стоять на обломках.
 *
 * @param x Координата X клетки взрыва
 * @param y Координата Y клетки взрыва
 */
fun figureKillTowerSentriesAt(x: Int, y: Int) {
    // Заглушка: figuretype/wall.c убивает живых часовых башни в радиусе 1.
}

/**
 * Перестраивает маршруты часовых стен (`figure_tower_sentry_reroute`) — **заглушка**.
 *
 * Точный перенос: `figuretype/wall.c:281` проходит по всем фигурам; для
 * часового стен (`FIGURE_TOWER_SENTRY`), у которого тайл стены стал непроходимым
 * (`!map_routing_is_wall_passable`) — часовой сошёл со стены из-за вращения —
 * либо перестраивает маршрут к тайлу в радиусе 2
 * (`map_routing_wall_tile_in_radius`, состояние
 * `FIGURE_ACTION_173_TOWER_SENTRY_RETURNING`), либо телепортирует обратно к
 * башне (`FIGURE_ACTION_170_TOWER_SENTRY_AT_REST`)
 * (`void figure_tower_sentry_reroute(void)` из `figuretype/wall.h:10`;
 * вызывается из [com.bsl90.exp.julius.building.buildingDestroyByEnemy]).
 *
 * Заглушка: реализация `figuretype/wall.c` ещё не перенесена.
 * Последствие: маршруты часовых не перестраиваются — часовой, запертый
 * вращением стены, остаётся заблокированным.
 */
fun figureTowerSentryReroute() {
    // Заглушка: figuretype/wall.c перестраивает маршруты часовых стен.
}