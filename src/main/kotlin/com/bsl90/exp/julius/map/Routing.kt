package com.bsl90.exp.julius.map

/**
 * Маршрутизация — первый файл C-модуля `map/routing.c` (+ `map/routing.h`).
 *
 * Один C-модуль — один Kotlin-файл; не путать с [mapRoutingUpdateLand] /
 * [mapRoutingUpdateWalls] из `map/RoutingTerrain.kt` — отдельный C-модуль
 * `map/routing_terrain.c`. Файл-заглушка: перенесены enum
 * [RoutedBuildingType] и функции, используемые портируемым кодом
 * (`building/construction_routed.c`); полный набор будет добавлен по мере
 * переноса модуля.
 */

/**
 * Тип размещаемого по маршруту здания — порт enum `routed_building_type`
 * из `map/routing.h:6–11`.
 *
 * Значения разреженные (3 пропущен) — перенесены все 4 члена C-перечисления.
 * `fromValue` не добавлен: сериализации/парсинга из буфера у модуля нет
 * (в отличие от `BuildingType`).
 */
enum class RoutedBuildingType(val value: Int) {
    /** ROUTED_BUILDING_ROAD = 0 — дорога */
    ROAD(0),

    /** ROUTED_BUILDING_WALL = 1 — стена */
    WALL(1),

    /** ROUTED_BUILDING_AQUEDUCT = 2 — акведук */
    AQUEDUCT(2),

    /** ROUTED_BUILDING_AQUEDUCT_WITHOUT_GRAPHIC = 4 — акведук без графики (предпросмотр) */
    AQUEDUCT_WITHOUT_GRAPHIC(4),
}

/**
 * Маршрутное расстояние клетки (`map_routing_distance`) — **заглушка**.
 *
 * Точный перенос: `map/routing.c:499–502` возвращает
 * `routing_distance.items[grid_offset]` — расстояние маршрутизации клетки.
 *
 * Заглушка: реализация `map/routing.c` ещё не перенесена; всегда
 * возвращается 0 — «расстояния не рассчитаны» (`routing_distance.items` в
 * нетронутом состоянии zeroes). Последствие: главный гейт модуля —
 * `placeRoutedBuilding` (`building/ConstructionRouted.kt`) падает на первой
 * итерации (`distance <= 0`), все размещения возвращают 0 элементов.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @return Маршрутное расстояние клетки (пока 0)
 */
fun mapRoutingDistance(gridOffset: Int): Int = 0

/**
 * Рассчитывает расстояния маршрутизации для здания
 * (`map_routing_calculate_distances_for_building`) — **заглушка**.
 *
 * Точный перенос: `map/routing.c:320–342` для стен запускает `route_queue`
 * с `callback_calc_distance_build_wall` и возвращает 1; иначе очищает
 * расстояния, проверяет возможность размещения начальной дороги/акведука
 * (`map_can_place_initial_road_or_aqueduct`) и акведук на дороге, запускает
 * `route_queue` с road/aqueduct-колбэком и возвращает 1; 0 — при невозможности
 * размещения.
 *
 * Заглушка: реализация `map/routing.c` ещё не перенесена; всегда
 * возвращается 1 — в нетронутом состоянии C возвращает 1
 * (`terrain_land_citizen` zeroes = `CITIZEN_0_ROAD` → ветка `else` → 1 в
 * `map_can_place_initial_road_or_aqueduct`; `map_terrain_is` → 0). Фактический
 * стоп размещения — гейт расстояний в `placeRoutedBuilding`
 * ([mapRoutingDistance] → 0).
 *
 * @param type Тип размещаемого здания
 * @param x Координата X клетки начала
 * @param y Координата Y клетки начала
 * @return 1, если расчёт запущен (пока всегда 1)
 */
fun mapRoutingCalculateDistancesForBuilding(type: RoutedBuildingType, x: Int, y: Int): Int = 1

/**
 * Блокирует клетку в маршрутизации (`map_routing_block`) — **заглушка**.
 *
 * Точный перенос: `map/routing.c` блокирует клетку `(x, y)` размером [size]
 * в маршрутизации на время предпросмотра размещения (`void
 * map_routing_block(int x, int y, int size)` из `map/routing.h:31`;
 * вызывается из
 * [com.bsl90.exp.julius.building.placeReservoirAndAqueducts] для концов
 * резервуара).
 *
 * Заглушка: реализация `map/routing.c` ещё не перенесена. Последствие:
 * блокировка не выставляется — маршрутизация не обходит концы резервуара
 * на время предпросмотра.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер области в клетках
 */
fun mapRoutingBlock(x: Int, y: Int, size: Int) {
    // Заглушка: map/routing.c блокирует клетку в маршрутизации.
}

/**
 * Пересчитывает водные расстояния для лодок
 * (`map_routing_calculate_distances_water_boat`) — **заглушка**.
 *
 * Точный перенос: `map/routing.c:201–209` вычисляет `map_grid_offset` точки
 * `(x, y)`; если `terrain_water.items[grid_offset] == WATER_N1_BLOCKED` —
 * `clear_distances()`, иначе `route_queue_boat(grid_offset,
 * callback_calc_distance_water_boat)` от клетки (`void
 * map_routing_calculate_distances_water_boat(int x, int y)` из
 * `map/routing.h:14`; вызывается из
 * [com.bsl90.exp.julius.building.buildingDockUpdateOpenWaterAccess] и
 * [com.bsl90.exp.julius.building.buildingDockIsConnectedToOpenWater] от точки
 * входа реки).
 *
 * Заглушка: реализация `map/routing.c` ещё не перенесена; пустое тело.
 * Последствие: водные расстояния для лодок не пересчитываются —
 * [mapRoutingDistance] всегда 0, поэтому
 * [mapTerrainIsAdjacentToOpenWater] не найдёт открытой воды.
 *
 * @param x Координата X клетки начала
 * @param y Координата Y клетки начала
 */
fun mapRoutingCalculateDistancesWaterBoat(x: Int, y: Int) {
    // Заглушка: map/routing.c пересчитывает водные расстояния для лодок
    // (clear_distances или route_queue_boat от клетки).
}

/**
 * Рассчитывает расстояния маршрутизации от точки (`map_routing_calculate_distances`) —
 * **заглушка**.
 *
 * Точный перенос: `map/routing.c` очищает расстояния и запускает `route_queue`
 * от клетки `(x, y)` — расчёт расстояний маршрутизации от точки входа в город
 * (`void map_routing_calculate_distances(int x, int y)` из `map/routing.h:13`;
 * вызывается из
 * [com.bsl90.exp.julius.building.buildingMaintenanceCheckRomeAccess] от точки
 * входа и в цикле удаления стен/акведуков).
 *
 * Заглушка: реализация `map/routing.c` ещё не перенесена; пустое тело.
 * Последствие: расстояния не пересчитываются — [mapRoutingDistance] всегда 0,
 * выход города всегда «недостижим».
 *
 * @param x Координата X клетки начала
 * @param y Координата Y клетки начала
 */
fun mapRoutingCalculateDistances(x: Int, y: Int) {
    // Заглушка: map/routing.c пересчитывает расстояния маршрутизации от точки.
}

/**
 * Удаляет первый найденный стена или акведук (`map_routing_delete_first_wall_or_aqueduct`) —
 * **заглушка**.
 *
 * Точный перенос: `map/routing.c` ищет в области клетки `(x, y)` первую стену
 * или акведук и удаляет её — разблокировка маршрута «города в ловушке»
 * (`void map_routing_delete_first_wall_or_aqueduct(int x, int y)` из
 * `map/routing.h:19`; вызывается из
 * [com.bsl90.exp.julius.building.buildingMaintenanceCheckRomeAccess] у входа
 * и выхода в цикле до 15 итераций).
 *
 * Заглушка: реализация `map/routing.c` ещё не перенесена; пустое тело.
 * Последствие: стены/акведуки не удаляются — заблокированный маршрут не
 * восстанавливается.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 */
fun mapRoutingDeleteFirstWallOrAqueduct(x: Int, y: Int) {
    // Заглушка: map/routing.c удаляет первый найденный стена или акведук.
}