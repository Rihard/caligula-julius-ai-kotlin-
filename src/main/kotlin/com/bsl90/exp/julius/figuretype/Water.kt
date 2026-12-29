package com.bsl90.exp.julius.figuretype

/**
 * Вода — файл-заглушка модуля `figuretype/water.c` (+ `figuretype/water.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `figuretype/water.c` этот
 * файл дополняется реальными функциями на месте (плавание фигур, торговые и
 * рыболовные лодки, потопление кораблей).
 */

/**
 * Топит все живые корабли города (`figure_sink_all_ships`) — **заглушка**.
 *
 * Точный перенос: `figuretype/water.c:303+` обходит фигуры `1..MAX_FIGURES − 1`
 * и у живых (`FIGURE_STATE_ALIVE`) кораблей — торговых (`FIGURE_TRADE_SHIP`,
 * сброс `dock.trade_ship_id` причала) и рыболовных (`FIGURE_FISHING_BOAT`,
 * сброс `industry.fishing_boat_id`) — обнуляет `building_id`, ставит тип
 * `FIGURE_SHIPWRECK` и `wait_ticks = 0` (`void figure_sink_all_ships(void)`
 * из `figuretype/water.h:14`; вызывается из `city/gods.c:80,117` — малая и
 * большая порча Нептуна).
 *
 * Заглушка: реализация `figuretype/water.c` ещё не перенесена; no-op.
 * Последствие: корабли Нептуна не тонут при порче — торговые и рыболовные
 * лодки не превращаются в обломки (`FIGURE_SHIPWRECK`), флаги причалов и
 * рыболовных зданий не сбрасываются.
 */
fun figureSinkAllShips() {
    // Заглушка: figuretype/water.c топит все живые корабли (торговые,
    // рыболовные, военные) — превращает их в FIGURE_SHIPWRECK.
}