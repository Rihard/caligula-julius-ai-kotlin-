package com.bsl90.exp.julius.map

/**
 * Свойства карты — файл-заглушка модуля `map/property.c` (+ `map/property.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `map/property.c` этот файл
 * дополняется реальными функциями на месте.
 */

/**
 * Флаг «площадь или земля после землетрясения» (`map_property_is_plaza_or_earthquake`) — **заглушка**.
 *
 * Точный перенос: `map/property.c` возвращает флаг клетки: выставлен, если клетка
 * помечена как площадь (`map_property_mark_plaza_or_earthquake`) или как земля,
 * оставшаяся после землетрясения (см. `map/property.h`).
 *
 * Заглушка: реализация `map/property.c` ещё не перенесена; всегда возвращается
 * 0 — «флаг не выставлен». Последствие: дорога без воды в `building/clone.c`
 * ([com.bsl90.exp.julius.building.buildingCloneTypeFromGridOffset]) всегда даёт
 * `BUILDING_ROAD`, ветка `BUILDING_PLAZA` недостижима.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @return Флаг «площадь или земля после землетрясения» (пока всегда 0)
 */
fun mapPropertyIsPlazaOrEarthquake(gridOffset: Int): Int = 0

/**
 * Проверяет флаг «удалено» клетки (`map_property_is_deleted`) — **заглушка**.
 *
 * Точный перенос: `map/property.c` возвращает бит `BIT_DELETED` в
 * `bitfields_grid.items[grid_offset]` (`map/property.c:178–181`) — флаг
 * визуальной обратной связи удаления (выставляется при drag-очистке земли).
 *
 * Заглушка: реализация `map/property.c` ещё не перенесена; всегда возвращается
 * 0 — «клетка не удалена». Последствие: в ветке `measure_only &&
 * visual_feedback` [com.bsl90.exp.julius.building.clearLandConfirmed] клетка
 * никогда не пропускается как удалённая.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @return 1, если клетка помечена удалённой (пока всегда 0)
 */
fun mapPropertyIsDeleted(gridOffset: Int): Int = 0

/**
 * Сбрасывает флаг «площадь или земля после землетрясения» (`map_property_clear_plaza_or_earthquake`) — **заглушка**.
 *
 * Точный перенос: `map/property.c` выполняет
 * `bitfields_grid.items[grid_offset] &= BIT_NO_PLAZA` — сброс битов площади/
 * земля после землетрясения (`map/property.c:158–161`).
 *
 * Заглушка: реализация `map/property.c` ещё не перенесена. Последствие: флаг
 * площади не сбрасывается при очистке земли (ветка `TERRAIN_NOT_CLEAR` +
 * `TERRAIN_ROAD` в `clearLandConfirmed`).
 *
 * @param gridOffset Смещение клетки на сетке карты
 */
fun mapPropertyClearPlazaOrEarthquake(gridOffset: Int) {
    // Заглушка: map/property.c сбрасывает бит площади/землетрясения.
}

/**
 * Помечает клетку «строящейся» (`map_property_mark_constructing`) — **заглушка**.
 *
 * Точный перенос: `map/property.c` выставляет бит constructing в
 * `bitfields_grid.items[grid_offset]` (`void
 * map_property_mark_constructing(int grid_offset)` из `map/property.h:44`;
 * вызывается из [com.bsl90.exp.julius.building.placeHouses] в режиме
 * измерения).
 *
 * Заглушка: реализация `map/property.c` ещё не перенесена. Последствие:
 * флаг «строящееся» не выставляется — визуальный предпросмотр размещения
 * не работает.
 *
 * @param gridOffset Смещение клетки на сетке карты
 */
fun mapPropertyMarkConstructing(gridOffset: Int) {
    // Заглушка: map/property.c помечает клетку «строящейся».
}

/**
 * Помечает клетку площадью или землёй после землетрясения
 * (`map_property_mark_plaza_or_earthquake`) — **заглушка**.
 *
 * Точный перенос: `map/property.c` выставляет бит площади/землетрясения в
 * `bitfields_grid.items[grid_offset]` (`void
 * map_property_mark_plaza_or_earthquake(int grid_offset)` из
 * `map/property.h:40`; вызывается из
 * [com.bsl90.exp.julius.building.placePlaza]).
 *
 * Заглушка: реализация `map/property.c` ещё не перенесена. Последствие:
 * флаг «площадь» не выставляется — клетка не помечается площадью.
 *
 * @param gridOffset Смещение клетки на сетке карты
 */
fun mapPropertyMarkPlazaOrEarthquake(gridOffset: Int) {
    // Заглушка: map/property.c помечает клетку площадью/землёй после землетрясения.
}

/**
 * Устанавливает размер multi-tile клетки (`map_property_set_multi_tile_size`) — **заглушка**.
 *
 * Точный перенос: `map/property.c` записывает размер multi-tile структуры в
 * `bitfields_grid.items[grid_offset]` (`void
 * map_property_set_multi_tile_size(int grid_offset, int size)` из
 * `map/property.h:34`; вызывается из
 * [com.bsl90.exp.julius.building.placePlaza] со значением 1).
 *
 * Заглушка: реализация `map/property.c` ещё не перенесена. Последствие:
 * размер multi-tile не выставляется — отрисовка тайла площади не работает.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @param size Размер multi-tile
 */
fun mapPropertySetMultiTileSize(gridOffset: Int, size: Int) {
    // Заглушка: map/property.c устанавливает размер multi-tile клетки.
}

/**
 * Помечает клетку «отрисовывать тайл» (`map_property_mark_draw_tile`) — **заглушка**.
 *
 * Точный перенос: `map/property.c` выставляет бит draw_tile в
 * `bitfields_grid.items[grid_offset]` (`void
 * map_property_mark_draw_tile(int grid_offset)` из `map/property.h:19`;
 * вызывается из [com.bsl90.exp.julius.building.placePlaza]).
 *
 * Заглушка: реализация `map/property.c` ещё не перенесена. Последствие:
 * флаг «отрисовка» не выставляется — тайл клетки не отрисовывается.
 *
 * @param gridOffset Смещение клетки на сетке карты
 */
fun mapPropertyMarkDrawTile(gridOffset: Int) {
    // Заглушка: map/property.c помечает клетку «отрисовывать тайл».
}

/**
 * Сбрасывает флаги «строящееся» и «удаляется» на всех клетках
 * (`map_property_clear_constructing_and_deleted`) — **заглушка**.
 *
 * Точный перенос: `map/property.c` проходит по всем клеткам и сбрасывает
 * биты constructing/deleted (`void
 * map_property_clear_constructing_and_deleted(void)` из `map/property.h:51`;
 * вызывается из [com.bsl90.exp.julius.building.buildingConstructionUpdate],
 * [com.bsl90.exp.julius.building.buildingConstructionCancel] и
 * [com.bsl90.exp.julius.building.buildingConstructionPlace]).
 *
 * Заглушка: реализация `map/property.c` ещё не перенесена. Последствие:
 * флаги «строящееся»/«удаляется» не сбрасываются — визуальный предпросмотр
 * размещения не очищается между обновлениями.
 */
fun mapPropertyClearConstructingAndDeleted() {
    // Заглушка: map/property.c сбрасывает флаги «строящееся»/«удаляется».
}