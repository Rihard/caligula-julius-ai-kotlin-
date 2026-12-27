package com.bsl90.exp.julius.map

/**
 * Клетки зданий — порт `map/building_tiles.c` (+ `map/building_tiles.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции удаления клеток
 * зданий, используемые портируемым кодом.
 */

/**
 * Удаляет клетки здания (`map_building_tiles_remove`) — **заглушка**.
 *
 * Точный перенос: `map/building_tiles.c` удаляет клетки карты, занятые
 * зданием с идентификатором [buildingId] в клетке `(x, y)` (вызывается из
 * [com.bsl90.exp.julius.building.buildingUpdateState] при удалении здания).
 *
 * Заглушка: реализация `map/building_tiles.c` ещё не перенесена.
 *
 * @param buildingId Идентификатор здания
 * @param x Координата X клетки
 * @param y Координата Y клетки
 */
fun mapBuildingTilesRemove(buildingId: Int, x: Int, y: Int) {
    // Заглушка: map/building_tiles.c удаляет клетки здания.
}

/**
 * Разлагает тайлы здания на карте (`map_building_tiles_add`) — **заглушка**.
 *
 * Точный перенос: `map/building_tiles.c` раскладывает тайлы здания с
 * идентификатором [buildingId] в клетке `(x, y)` размером [size] с
 * изображением [imageId] и рельефом [terrain] (`void
 * map_building_tiles_add(int building_id, int x, int y, int size, int
 * image_id, int terrain)` из `map/building_tiles.h:4`; вызывается из
 * [com.bsl90.exp.julius.building.addBuilding] и
 * [com.bsl90.exp.julius.building.addWarehouseSpace]).
 *
 * Заглушка: реализация `map/building_tiles.c` ещё не перенесена.
 * Последствие: тайлы не раскладываются до переноса `map/building_tiles.c`.
 *
 * @param buildingId Идентификатор здания
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер здания в клетках
 * @param imageId Идентификатор изображения
 * @param terrain Биты рельефа клетки
 */
fun mapBuildingTilesAdd(buildingId: Int, x: Int, y: Int, size: Int, imageId: Int, terrain: Int) {
    // Заглушка: map/building_tiles.c разлагает тайлы здания на карте.
}

/**
 * Разлагает тайлы фермы на карте (`map_building_tiles_add_farm`) — **заглушка**.
 *
 * Точный перенос: `map/building_tiles.c` раскладывает тайлы фермерских
 * угодий с идентификатором [buildingId] в клетке `(x, y)` с изображением
 * урожая [cropImageId] и прогрессом роста [progress] (`void
 * map_building_tiles_add_farm(int building_id, int x, int y, int
 * crop_image_id, int progress)` из `map/building_tiles.h:6`; вызывается из
 * [com.bsl90.exp.julius.building.addToMap] в ветке `BUILDING_FARM`).
 *
 * Заглушка: реализация `map/building_tiles.c` ещё не перенесена.
 * Последствие: тайлы фермы не раскладываются до переноса
 * `map/building_tiles.c`.
 *
 * @param buildingId Идентификатор здания
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param cropImageId Идентификатор изображения урожая
 * @param progress Прогресс роста урожая
 */
fun mapBuildingTilesAddFarm(buildingId: Int, x: Int, y: Int, cropImageId: Int, progress: Int) {
    // Заглушка: map/building_tiles.c разлагает тайлы фермы на карте.
}

/**
 * Помечает клетку удаляемой (`map_building_tiles_mark_deleting`) — **заглушка**.
 *
 * Точный перенос: `map/building_tiles.c` помечает клетку/мост удаляемым для
 * визуальной обратной связи при drag-очистке земли
 * (`map/building_tiles.c:290–299`): если в клетке нет здания —
 * `map_bridge_remove(grid_offset, 1)` (мост помечается удалённым), иначе
 * смещение заменяется на главное здание клетки; затем
 * `map_property_mark_deleted(grid_offset)`.
 *
 * Заглушка: реализация `map/building_tiles.c` ещё не перенесена.
 * Последствие: визуальная обратная связь удаления не работает — клетки не
 * подсвечиваются удаляемыми при измерении (`measure_only` + visual feedback
 * в `clearLandConfirmed`).
 *
 * @param gridOffset Смещение клетки на сетке карты
 */
fun mapBuildingTilesMarkDeleting(gridOffset: Int) {
    // Заглушка: map/building_tiles.c помечает клетку/мост удаляемым.
}

/**
 * Добавляет акведук на клетку (`map_building_tiles_add_aqueduct`) — **заглушка**.
 *
 * Точный перенос: `map/building_tiles.c:143–149` добавляет бит
 * `TERRAIN_AQUEDUCT` (`map_terrain_add`), снимает флаг constructing
 * (`map_property_clear_constructing`) и безусловно возвращает 1.
 *
 * Заглушка: реализация `map/building_tiles.c` ещё не перенесена; всегда
 * возвращается 1 (как C). Последствие: акведук не выставляется на клетке.
 * Путь вызова при заглушках недостижим — гейт [mapRoutingDistance] → 0 в
 * `placeRoutedBuilding` (`building/ConstructionRouted.kt`).
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @return 1 (пока всегда 1)
 */
fun mapBuildingTilesAddAqueduct(x: Int, y: Int): Int = 1

/**
 * Помечает тайлы как «строящееся» (`map_building_tiles_mark_construction`) — **заглушка**.
 *
 * Точный перенос: `map/building_tiles.c` помечает тайлы области `(x, y)`
 * размером [size] с рельефом [terrain] как строящиеся (при [absoluteXY] != 0
 * координаты абсолютные, иначе относительные) и возвращает 1, если хотя бы
 * один тайл помечен (`int map_building_tiles_mark_construction(int x, int y,
 * int size, int terrain, int absolute_xy)` из `map/building_tiles.h:16`;
 * вызывается из [com.bsl90.exp.julius.building.markConstruction]).
 *
 * Заглушка: реализация `map/building_tiles.c` ещё не перенесена; всегда
 * возвращается 0 — «тайлы не отмечены». Последствие: флаг
 * `drawAsConstructing` не включается — предпросмотр «строящегося» не
 * отрисовывается.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер области в клетках
 * @param terrain Биты рельефа для проверки
 * @param absoluteXY Координаты абсолютные (1) или относительные (0)
 * @return 1, если тайлы помечены (пока всегда 0)
 */
fun mapBuildingTilesMarkConstruction(x: Int, y: Int, size: Int, terrain: Int, absoluteXY: Int): Int = 0

/**
 * Проверяет, свободны ли тайлы (`map_building_tiles_are_clear`) — **заглушка**.
 *
 * Точный перенос: `map/building_tiles.c` проверяет, свободны ли тайлы области
 * `(x, y)` размером [size] (без запрещённого рельефа [terrain]) (`int
 * map_building_tiles_are_clear(int x, int y, int size, int terrain)` из
 * `map/building_tiles.h:18`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionUpdate] для фортов и
 * ипподрома).
 *
 * Заглушка: реализация `map/building_tiles.c` ещё не перенесена; всегда
 * возвращается 1 — «клетки свободны» (значение нетронутой карты).
 * Последствие: проверки фортов/ипподрома проходят.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер области в клетках
 * @param terrain Запрещённые биты рельефа
 * @return 1, если тайлы свободны (пока всегда 1)
 */
fun mapBuildingTilesAreClear(x: Int, y: Int, size: Int, terrain: Int): Int = 1

/**
 * Перекрыывает тайлы здания руиной (`map_building_tiles_set_rubble`) — **заглушка**.
 *
 * Точный перенос: `map/building_tiles.c:213` проверяет `map_grid_is_inside(x, y, size)`,
 * проходит по тайлам size×size (пропуская тайлы, не принадлежащие зданию), сохраняет
 * тип руины через `map_set_rubble_building_type` (тип здания, а для стены без здания —
 * `BUILDING_WALL`), сбрасывает constructing/multi-tile-size/aqueduct/building/damage/
 * sprite и кладёт руинный рельеф (или воду) на тайл
 * (`void map_building_tiles_set_rubble(int building_id, int x, int y, int size)` из
 * `map/building_tiles.h:12`; вызывается из `buildingDestroyByCollapse`,
 * `destroyLinkedParts`, `buildingDestroyFirstOfType` и `buildingDestroyByEnemy`).
 *
 * Заглушка: реализация `map/building_tiles.c` ещё не перенесена.
 * Последствие: тайлы не перекрываются руиной — все вызовы инертны до переноса
 * `map/building_tiles.c`.
 *
 * @param buildingId Идентификатор здания (0 — стена/здания нет)
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер области в клетках
 */
fun mapBuildingTilesSetRubble(buildingId: Int, x: Int, y: Int, size: Int) {
    // Заглушка: map/building_tiles.c перекрывает тайлы здания руиной.
}