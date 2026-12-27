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

/**
 * Проверяет, есть ли резервуар в клетке (`map_building_is_reservoir`) — **заглушка**.
 *
 * Точный перенос: `map/building.c` возвращает 1, если в клетке `(x, y)` стоит
 * резервуар (`int map_building_is_reservoir(int x, int y)` из
 * `map/building.h:38`; вызывается из
 * [com.bsl90.exp.julius.building.placeReservoirAndAqueducts] для определения
 * состояния концов резервуара).
 *
 * Заглушка: реализация `map/building.c` ещё не перенесена; всегда
 * возвращается 0 — «резервуара нет». Последствие: концы резервуара получают
 * `PLACE_RESERVOIR_YES` (если 3 клетки свободны) или `PLACE_RESERVOIR_BLOCKED`.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @return 1, если резервуар есть (пока всегда 0)
 */
fun mapBuildingIsReservoir(x: Int, y: Int): Int = 0

/**
 * Увеличивает счётчик урона клетки на 1 (`map_building_damage_increase`) — **заглушка**.
 *
 * Точный перенос: `map/building.c:25` — `return ++damage_grid.items[grid_offset]`:
 * увеличивает счётчик урона клетки и возвращает новое значение
 * (`int map_building_damage_increase(int grid_offset)` из `map/building.h:21`;
 * вызывается из [com.bsl90.exp.julius.building.buildingDestroyIncreaseEnemyDamage]).
 *
 * Заглушка: реализация `map/building.c` ещё не перенесена; всегда возвращается
 * 0 — счётчик не накапливается. Последствие:
 * [com.bsl90.exp.julius.building.buildingDestroyIncreaseEnemyDamage] никогда не
 * превысит порог (`0 > maxDamage` ложно при `maxDamage >= 0`) — урон врагом не
 * разрушит здание до переноса `map/building.c`.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @return Новое значение урона (пока всегда 0)
 */
fun mapBuildingDamageIncrease(gridOffset: Int): Int = 0