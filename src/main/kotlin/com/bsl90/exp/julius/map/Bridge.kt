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

/**
 * Длина текущего моста (`map_bridge_building_length`) — **заглушка**.
 *
 * Точный перенос: `map/bridge.c` возвращает длину моста, добавляемого в
 * режиме предпросмотра (`int map_bridge_building_length(void)` из
 * `map/bridge.h:4`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionUpdate] для ветки
 * мостов).
 *
 * Заглушка: реализация `map/bridge.c` ещё не перенесена; всегда возвращается
 * 0 — «мост не строится». Последствие: `length > 1` ложно — стоимость моста
 * не умножается на длину.
 *
 * @return Длина текущего моста (пока 0)
 */
fun mapBridgeBuildingLength(): Int = 0

/**
 * Добавляет мост (`map_bridge_add`) — **заглушка**.
 *
 * Точный перенос: `map/bridge.c` добавляет мост от клетки `(x, y)` и
 * возвращает его длину (`int map_bridge_add(int x, int y, int is_ship_bridge)`
 * из `map/bridge.h:18`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionPlace] для веток
 * `BUILDING_LOW_BRIDGE`/`BUILDING_SHIP_BRIDGE`).
 *
 * Заглушка: реализация `map/bridge.c` ещё не перенесена; всегда возвращается
 * 0 — «длина <= 1». Последствие: `WARNING_SHORE_NEEDED` и выход — как в C
 * без воды под мостом (размещение моста всегда завершается предупреждением).
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param isShipBridge Мост над корабельным фарватером (1) или обычный (0)
 * @return Длина моста (пока 0)
 */
fun mapBridgeAdd(x: Int, y: Int, isShipBridge: Int): Int = 0

/**
 * Сбрасывает длину строящегося моста (`map_bridge_reset_building_length`) — **заглушка**.
 *
 * Точный перенос: `map/bridge.c` сбрасывает длину моста, добавляемого в
 * режиме предпросмотра (`void map_bridge_reset_building_length(void)` из
 * `map/bridge.h:6`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionPlace] при враге рядом
 * с мостом).
 *
 * Заглушка: реализация `map/bridge.c` ещё не перенесена. Последствие: длина
 * моста не сбрасывается при отмене размещения.
 */
fun mapBridgeResetBuildingLength() {
    // Заглушка: map/bridge.c сбрасывает длину строящегося моста.
}