package com.bsl90.exp.julius.map

/**
 * Здания на карте — файл-заглушка модуля `map/building.c` (+ `map/building.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `map/building.c` этот файл
 * дополняется реальными функциями на месте.
 */

/**
 * Идентификатор здания в клетке (`map_building_at`) — **заглушка**.
 *
 * Точный перенос: `map/building.c` возвращает идентификатор здания, стоящего
 * в клетке с данным смещением; 0 означает «в клетке нет здания»
 * (см. `map/building.h`).
 *
 * Заглушка: реализация `map/building.c` ещё не перенесена; всегда возвращается
 * 0. Последствие: ветка `TERRAIN_BUILDING` в `building/clone.c`
 * ([com.bsl90.exp.julius.building.buildingCloneTypeFromGridOffset]) не срабатывает —
 * `map_building_at` вернёт 0 и функция дойдёт до `BUILDING_NONE`.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @return Идентификатор здания в клетке (пока всегда 0 — «нет здания»)
 */
fun mapBuildingAt(gridOffset: Int): Int = 0