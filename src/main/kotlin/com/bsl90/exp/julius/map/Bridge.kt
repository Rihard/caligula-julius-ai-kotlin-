package com.bsl90.exp.julius.map

/**
 * Мосты — файл-заглушка модуля `map/bridge.c` (+ `map/bridge.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `map/bridge.c` этот файл
 * дополняется реальными функциями на месте.
 */

/**
 * Проверяет, является ли клетка мостом (`map_is_bridge`) — **заглушка**.
 *
 * Точный перенос: `map/bridge.c` возвращает
 * `map_terrain_is(grid_offset, TERRAIN_WATER) && map_sprite_bridge_at(grid_offset)`
 * — вода в клетке плюс мостовой спрайт (`map/bridge.c:220–223`).
 *
 * Заглушка: реализация `map/bridge.c` ещё не перенесена; всегда возвращается
 * 0 — «клетка не мост». Последствие: диалог подтверждения удаления моста в
 * `buildingConstructionClearLand` не запрашивается, люди на мосту не
 * находятся.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @return 1, если клетка — мост (пока всегда 0)
 */
fun mapIsBridge(gridOffset: Int): Int = 0

/**
 * Считает фигуры на мосту (`map_bridge_count_figures`) — **заглушка**.
 *
 * Точный перенос: `map/bridge.c` находит нижний конец моста и считает фигуры
 * на всех клетках моста (`map/bridge.c:293+`); 0, если клетка не мост.
 *
 * Заглушка: реализация `map/bridge.c` ещё не перенесена; всегда возвращается
 * 0 — «на мосту нет людей». Последствие: предупреждение
 * `WARNING_PEOPLE_ON_BRIDGE` в `clearLandConfirmed` не показывается.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @return Число фигур на мосту (пока всегда 0)
 */
fun mapBridgeCountFigures(gridOffset: Int): Int = 0

/**
 * Удаляет мост целиком (`map_bridge_remove`) — **заглушка**.
 *
 * Точный перенос: `map/bridge.c` находит нижний конец моста и проходит по
 * всем клеткам моста (`map/bridge.c:261+`): при [markDeleted] != 0 помечает
 * каждую клетку удалённой (`map_property_mark_deleted`), иначе очищает тайл
 * и снимает бит дороги (`map_sprite_clear_tile` +
 * `map_terrain_remove(TERRAIN_ROAD)`).
 *
 * Заглушка: реализация `map/bridge.c` ещё не перенесена. Последствие: мост
 * не удаляется с карты при подтверждённой очистке земли (ветка `TERRAIN_WATER`
 * в `clearLandConfirmed`).
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @param markDeleted Пометить клетки удалёнными вместо очистки тайлов
 */
fun mapBridgeRemove(gridOffset: Int, markDeleted: Int) {
    // Заглушка: map/bridge.c удаляет мост целиком.
}