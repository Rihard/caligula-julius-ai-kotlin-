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