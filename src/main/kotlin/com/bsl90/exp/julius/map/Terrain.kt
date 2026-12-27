package com.bsl90.exp.julius.map

/**
 * Рельеф карты — порт `map/terrain.c` (+ `map/terrain.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции проверки рельефа,
 * используемые портируемым кодом.
 */

/**
 * Рельеф граничит с водой (`map_terrain_is_adjacent_to_water`) — **заглушка**.
 *
 * Точный перенос: `map/terrain.c` проверяет, граничит ли участок размером
 * [size] клеток в точке `(x, y)` с водой (вызывается из
 * [com.bsl90.exp.julius.building.buildingCreate] для поля
 * `is_adjacent_to_water`).
 *
 * Заглушка: реализация `map/terrain.c` ещё не перенесена.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер здания в клетках
 * @return 1, если участок граничит с водой (пока 0)
 */
fun mapTerrainIsAdjacentToWater(x: Int, y: Int, size: Int): Int = 0

/**
 * Проверяет примыкание клетки к стене (`map_terrain_is_adjacent_to_wall`) — **заглушка**.
 *
 * Точный перенос: `map/terrain.c` проверяет, примыкает ли участок размером
 * [size] клеток в точке `(x, y)` к стене (`int
 * map_terrain_is_adjacent_to_wall(int x, int y, int size)` из
 * `map/terrain.h:70`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionWarningCheckWall] для
 * башни).
 *
 * Заглушка: реализация `map/terrain.c` ещё не перенесена; возвращается 0 —
 * «стена не примыкает». Последствие: в `checkWall` башня всегда получает
 * `WARNING_SENTRIES_NEED_WALL`.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер здания в клетках
 * @return 1, если участок примыкает к стене (пока 0)
 */
fun mapTerrainIsAdjacentToWall(x: Int, y: Int, size: Int): Int = 0

/**
 * Бит рельефа «вода» (`TERRAIN_WATER` из `map/terrain.h`) — **заглушка**.
 *
 * В C это член анонимного enum битовых флагов рельефа; значение 4.
 * Реальная реализация — `map/terrain.c` (ещё не перенесён).
 */
const val TERRAIN_WATER = 4

/**
 * Бит рельефа «здание» (`TERRAIN_BUILDING` из `map/terrain.h`) — **заглушка**.
 *
 * В C это член анонимного enum битовых флагов рельефа; значение 8.
 * Реальная реализация — `map/terrain.c` (ещё не перенесён).
 */
const val TERRAIN_BUILDING = 8

/**
 * Бит рельефа «сад» (`TERRAIN_GARDEN` из `map/terrain.h`) — **заглушка**.
 *
 * В C это член анонимного enum битовых флагов рельефа; значение 0x20.
 * Реальная реализация — `map/terrain.c` (ещё не перенесён).
 */
const val TERRAIN_GARDEN = 0x20

/**
 * Бит рельефа «дорога» (`TERRAIN_ROAD` из `map/terrain.h`) — **заглушка**.
 *
 * В C это член анонимного enum битовых флагов рельефа; значение 0x40.
 * Реальная реализация — `map/terrain.c` (ещё не перенесён).
 */
const val TERRAIN_ROAD = 0x40

/**
 * Бит рельефа «радиус резервуара» (`TERRAIN_RESERVOIR_RANGE` из
 * `map/terrain.h:14`) — **заглушка**.
 *
 * В C это член анонимного enum битовых флагов рельефа; значение 0x80.
 * Реальная реализация — `map/terrain.c` (ещё не перенесён).
 */
const val TERRAIN_RESERVOIR_RANGE = 0x80

/**
 * Бит рельефа «акведук» (`TERRAIN_AQUEDUCT` из `map/terrain.h`) — **заглушка**.
 *
 * В C это член анонимного enum битовых флагов рельефа; значение 0x100.
 * Реальная реализация — `map/terrain.c` (ещё не перенесён).
 */
const val TERRAIN_AQUEDUCT = 0x100

/**
 * Бит рельефа «стена» (`TERRAIN_WALL` из `map/terrain.h`) — **заглушка**.
 *
 * В C это член анонимного enum битовых флагов рельефа; значение 0x4000.
 * Реальная реализация — `map/terrain.c` (ещё не перенесён).
 */
const val TERRAIN_WALL = 0x4000

/**
 * Биты рельефа клетки (`map_terrain_get`) — **заглушка**.
 *
 * Точный перенос: `map/terrain.c` возвращает битовую маску рельефа клетки
 * (вода, здание, дорога, сад, акведук, стена и комбинации — см. enum в
 * `map/terrain.h`).
 *
 * Заглушка: реализация `map/terrain.c` ещё не перенесена; возвращается 0 —
 * «у неочищенной сетки нет выставленных битов рельефа». Последствие: все
 * проверки рельефа в `building/clone.c`
 * ([buildingCloneTypeFromGridOffset]) дают false → `BUILDING_NONE`.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @return Биты рельефа клетки (пока всегда 0)
 */
fun mapTerrainGet(gridOffset: Int): Int = 0

/**
 * Бит рельефа «ворота» (`TERRAIN_GATEHOUSE` из `map/terrain.h`) — **заглушка**.
 *
 * В C это член анонимного enum битовых флагов рельефа; значение 0x8000.
 * Реальная реализация — `map/terrain.c` (ещё не перенесён).
 */
const val TERRAIN_GATEHOUSE = 0x8000

/**
 * Маска «весь рельеф» (`TERRAIN_ALL` из `map/terrain.h`) — **заглушка**.
 *
 * В C это член анонимного enum битовых флагов рельефа; значение 0xffff.
 * Реальная реализация — `map/terrain.c` (ещё не перенесён).
 */
const val TERRAIN_ALL = 0xffff

/**
 * Удаляет рельеф с радиусом (`map_terrain_remove_with_radius`) — **заглушка**.
 *
 * Точный перенос: `map/terrain.c` удаляет биты рельефа [terrain] в области
 * `(x, y)` размером [size] с радиусом [radius] (`void
 * map_terrain_remove_with_radius(int x, int y, int size, int radius, int
 * terrain)` из `map/terrain.h:45`; вызывается из
 * [com.bsl90.exp.julius.building.addToMap] в ветке башни).
 *
 * Заглушка: реализация `map/terrain.c` ещё не перенесена. Последствие:
 * рельеф под башней не обновляется до переноса `map/terrain.c`.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер области в клетках
 * @param radius Радиус удаления
 * @param terrain Биты рельефа
 */
fun mapTerrainRemoveWithRadius(x: Int, y: Int, size: Int, radius: Int, terrain: Int) {
    // Заглушка: map/terrain.c удаляет рельеф с радиусом.
}

/**
 * Добавляет дороги воротни (`map_terrain_add_gatehouse_roads`) — **заглушка**.
 *
 * Точный перенос: `map/terrain.c` добавляет дороги вокруг воротни в точке
 * `(x, y)` с ориентацией [orientation] (`void
 * map_terrain_add_gatehouse_roads(int x, int y, int orientation)` из
 * `map/terrain.h:78`; вызывается из
 * [com.bsl90.exp.julius.building.addToMap] в ветке `BUILDING_GATEHOUSE`).
 *
 * Заглушка: реализация `map/terrain.c` ещё не перенесена. Последствие:
 * дороги ворот не обновляются до переноса `map/terrain.c`.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param orientation Ориентация воротни
 */
fun mapTerrainAddGatehouseRoads(x: Int, y: Int, orientation: Int) {
    // Заглушка: map/terrain.c добавляет дороги воротни.
}

/**
 * Добавляет дороги триумфальной арки (`map_terrain_add_triumphal_arch_roads`) — **заглушка**.
 *
 * Точный перенос: `map/terrain.c` добавляет дороги вокруг триумфальной
 * арки в точке `(x, y)` с ориентацией [orientation] (`void
 * map_terrain_add_triumphal_arch_roads(int x, int y, int orientation)` из
 * `map/terrain.h:79`; вызывается из
 * [com.bsl90.exp.julius.building.addToMap] в ветке `BUILDING_TRIUMPHAL_ARCH`).
 *
 * Заглушка: реализация `map/terrain.c` ещё не перенесена. Последствие:
 * дороги арки не обновляются до переноса `map/terrain.c`.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param orientation Ориентация арки
 */
fun mapTerrainAddTriumphalArchRoads(x: Int, y: Int, orientation: Int) {
    // Заглушка: map/terrain.c добавляет дороги триумфальной арки.
}

/**
 * Бит рельефа «камень» (`TERRAIN_ROCK` из `map/terrain.h`) — **заглушка**.
 *
 * В C это член анонимного enum битовых флагов рельефа; значение 2
 * (`map/terrain.h:8`). Реальная реализация — `map/terrain.c` (ещё не перенесён).
 */
const val TERRAIN_ROCK = 2

/**
 * Бит рельефа «высота» (`TERRAIN_ELEVATION` из `map/terrain.h`) — **заглушка**.
 *
 * В C это член анонимного enum битовых флагов рельефа; значение 0x200
 * (`map/terrain.h:16`). Реальная реализация — `map/terrain.c` (ещё не перенесён).
 */
const val TERRAIN_ELEVATION = 0x200

/**
 * Маска «неочищенная земля» (`TERRAIN_NOT_CLEAR` из `map/terrain.h`) — **заглушка**.
 *
 * В C это член анонимного enum комбинированных масок рельефа; значение 0xd77f
 * (`map/terrain.h:25`) — все биты рельефа, препятствующие очистке земли.
 * Реальная реализация — `map/terrain.c` (ещё не перенесён).
 */
const val TERRAIN_NOT_CLEAR = 0xd77f

/**
 * Маска «очищаемая земля» (`TERRAIN_CLEARABLE` из `map/terrain.h`) — **заглушка**.
 *
 * В C это член анонимного enum комбинированных масок рельефа; значение 0xd17f
 * (`map/terrain.h:26`) — биты рельефа, снимаемые при очистке земли.
 * Реальная реализация — `map/terrain.c` (ещё не перенесён).
 */
const val TERRAIN_CLEARABLE = 0xd17f

/**
 * Проверяет биты рельефа клетки (`map_terrain_is`) — **заглушка**.
 *
 * Точный перенос: `map/terrain.c` возвращает
 * `map_grid_is_valid_offset(grid_offset) && terrain_grid.items[grid_offset] &
 * terrain` — побитовая проверка [terrain] в маске рельефа клетки с валидацией
 * смещения (`map/terrain.c:10–13`).
 *
 * Заглушка: реализация `map/terrain.c` ещё не перенесена; всегда возвращается
 * 0 — «биты рельефа не выставлены» (пустая земля). Последствие: все проверки
 * рельефа в `clearLandConfirmed` (`building/ConstructionClear.kt`) молча
 * пропускаются — как в C-случае пустой карты.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @param terrain Биты рельефа для проверки
 * @return 1, если все биты [terrain] выставлены (пока всегда 0)
 */
fun mapTerrainIs(gridOffset: Int, terrain: Int): Int = 0

/**
 * Снимает биты рельефа с клетки (`map_terrain_remove`) — **заглушка**.
 *
 * Точный перенос: `map/terrain.c` выполняет
 * `terrain_grid.items[grid_offset] &= ~terrain` — сброс бит [terrain] в маске
 * рельефа клетки (`map/terrain.c:30–33`).
 *
 * Заглушка: реализация `map/terrain.c` ещё не перенесена. Последствие:
 * рельеф не снимается при очистке земли (акведуки, uncleared-рельеф) до
 * переноса `map/terrain.c`.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @param terrain Биты рельефа для снятия
 */
fun mapTerrainRemove(gridOffset: Int, terrain: Int) {
    // Заглушка: map/terrain.c снимает биты рельефа с клетки.
}

/**
 * Бит рельефа «дерево» (`TERRAIN_TREE` из `map/terrain.h`) — **заглушка**.
 *
 * В C это член анонимного enum битовых флагов рельефа; значение 1
 * (`map/terrain.h:7`). Реальная реализация — `map/terrain.c` (ещё не перенесён).
 */
const val TERRAIN_TREE = 1

/**
 * Бит рельефа «куст» (`TERRAIN_SHRUB` из `map/terrain.h`) — **заглушка**.
 *
 * В C это член анонимного enum битовых флагов рельефа; значение 0x10
 * (`map/terrain.h:11`). Реальная реализация — `map/terrain.c` (ещё не перенесён).
 */
const val TERRAIN_SHRUB = 0x10

/**
 * Бит рельефа «доступная рампа» (`TERRAIN_ACCESS_RAMP` из `map/terrain.h`) — **заглушка**.
 *
 * В C это член анонимного enum битовых флагов рельефа; значение 0x400
 * (`map/terrain.h:17`). Реальная реализация — `map/terrain.c` (ещё не перенесён).
 */
const val TERRAIN_ACCESS_RAMP = 0x400

/**
 * Бит рельефа «луг» (`TERRAIN_MEADOW` из `map/terrain.h`) — **заглушка**.
 *
 * В C это член анонимного enum битовых флагов рельефа; значение 0x800
 * (`map/terrain.h:18`). Реальная реализация — `map/terrain.c` (ещё не перенесён).
 */
const val TERRAIN_MEADOW = 0x800

/**
 * Добавляет биты рельефа клетке (`map_terrain_add`) — **заглушка**.
 *
 * Точный перенос: `map/terrain.c` выполняет
 * `terrain_grid.items[grid_offset] |= terrain` — добавляет биты [terrain] в
 * маску рельефа клетки (`void map_terrain_add(int grid_offset, int terrain)`
 * из `map/terrain.h:39`; вызывается из
 * [com.bsl90.exp.julius.building.placeGarden] для рельефа сада).
 *
 * Заглушка: реализация `map/terrain.c` ещё не перенесена. Последствие:
 * рельеф сада не добавляется на клетки до переноса `map/terrain.c`.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @param terrain Биты рельефа для добавления
 */
fun mapTerrainAdd(gridOffset: Int, terrain: Int) {
    // Заглушка: map/terrain.c добавляет биты рельефа клетке.
}

/**
 * Проверяет наличие плитки заданного рельефа в радиусе
 * (`map_terrain_exists_tile_in_radius_with_type`) — **заглушка**.
 *
 * Точный перенос: `map/terrain.c` ищет плитку с битами рельефа [terrain] в
 * области `(x, y)` размером [size] с радиусом [radius] (`int
 * map_terrain_exists_tile_in_radius_with_type(int x, int y, int size, int
 * radius, int terrain)` из `map/terrain.h:59`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionCanPlaceOnTerrain] для
 * требуемого рельефа и из [com.bsl90.exp.julius.building.placeHouses] для
 * проверки дороги рядом с домом).
 *
 * Заглушка: реализация `map/terrain.c` ещё не перенесена; всегда возвращается
 * 0 — «плитка не найдена». Последствие: `canPlaceOnTerrain` возвращает 0 с
 * предупреждением (луг/камень/дерево/вода не найдены); дома — флаг
 * `needsRoadWarning` (дорога в радиусе 1 не найдена).
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер области в клетках
 * @param radius Радиус поиска
 * @param terrain Биты рельефа для поиска
 * @return 1, если плитка найдена (пока всегда 0)
 */
fun mapTerrainExistsTileInRadiusWithType(x: Int, y: Int, size: Int, radius: Int, terrain: Int): Int = 0

/**
 * Проверяет наличие плитки заданного рельефа в области
 * (`map_terrain_exists_tile_in_area_with_type`) — **заглушка**.
 *
 * Точный перенос: `map/terrain.c` ищет плитку с битами рельефа [terrain] в
 * области `(x, y)` размером [size] (`int
 * map_terrain_exists_tile_in_area_with_type(int x, int y, int size, int
 * terrain)` из `map/terrain.h:57`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionPlace] для проверки
 * воды вокруг резервуара).
 *
 * Заглушка: реализация `map/terrain.c` ещё не перенесена; всегда возвращается
 * 0 — «плитка не найдена». Последствие: воды в области 5×5 нет — резервуар
 * получает предупреждение (`buildingConstructionWarningCheckReservoir`).
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер области в клетках
 * @param terrain Биты рельефа для поиска
 * @return 1, если плитка найдена (пока всегда 0)
 */
fun mapTerrainExistsTileInAreaWithType(x: Int, y: Int, size: Int, terrain: Int): Int = 0

/**
 * Проверяет, все ли плитки в радиусе имеют данный рельеф
 * (`map_terrain_all_tiles_in_radius_are`) — **заглушка**.
 *
 * Точный перенос: `map/terrain.c` проверяет, что все плитки в области
 * `(x, y)` размером [size] с радиусом [radius] содержат биты рельефа
 * [terrain] (`int map_terrain_all_tiles_in_radius_are(int x, int y, int
 * size, int radius, int terrain)` из `map/terrain.h:64`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionCanPlaceOnTerrain] для
 * требуемой стены башни).
 *
 * Заглушка: реализация `map/terrain.c` ещё не перенесена; всегда возвращается
 * 0 — «не все плитки — стена». Последствие: башня получает
 * `WARNING_WALL_NEEDED`.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер области в клетках
 * @param radius Радиус проверки
 * @param terrain Биты рельефа для проверки
 * @return 1, если все плитки имеют [terrain] (пока всегда 0)
 */
fun mapTerrainAllTilesInRadiusAre(x: Int, y: Int, size: Int, radius: Int, terrain: Int): Int = 0

/**
 * Бит рельефа «обломки» (`TERRAIN_RUBBLE` из `map/terrain.h`) — **заглушка**.
 *
 * В C это член анонимного enum битовых флагов рельефа; значение 0x1000
 * (`map/terrain.h:19`). Реальная реализация — `map/terrain.c` (ещё не перенесён).
 */
const val TERRAIN_RUBBLE = 0x1000

/**
 * Проверяет примыкание участка к открытой воде
 * (`map_terrain_is_adjacent_to_open_water`) — **заглушка**.
 *
 * Точный перенос: `map/terrain.c:235–245` проходит по соседним тайлам
 * `map_grid_adjacent_offsets(size)` и возвращает 1, если у соседней клетки
 * выставлен бит [TERRAIN_WATER] и её [mapRoutingDistance] > 0 (открытая вода
 * с рассчитанным водным расстоянием); иначе 0 (`int
 * map_terrain_is_adjacent_to_open_water(int x, int y, int size)` из
 * `map/terrain.h:74`; вызывается из
 * [com.bsl90.exp.julius.building.buildingDockUpdateOpenWaterAccess] и
 * [com.bsl90.exp.julius.building.buildingDockIsConnectedToOpenWater]).
 *
 * Заглушка: реализация `map/terrain.c` ещё не перенесена; всегда
 * возвращается 0 — «открытой воды рядом нет». Последствие: `hasWaterAccess`
 * всех доков всегда 0, а размещение дока всегда блокируется предупреждением
 * `WARNING_DOCK_OPEN_WATER_NEEDED` (ветка `BUILDING_DOCK` в
 * [com.bsl90.exp.julius.building.buildingConstructionPlaceBuilding]).
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер здания в клетках
 * @return 1, если участок примыкает к открытой воде (пока всегда 0)
 */
fun mapTerrainIsAdjacentToOpenWater(x: Int, y: Int, size: Int): Int = 0

/**
 * Результат поиска смежной дороги или открытой земли
 * (`map_terrain_get_adjacent_road_or_clear_land`).
 *
 * В C функция возвращает `int` (удалось ли найти), а точку пишет через
 * выходные параметры `int *x_tile`/`int *y_tile`; здесь все три выхода
 * объединены в data class (прецедент
 * [com.bsl90.exp.julius.map.WaterOrientationResult]).
 *
 * @property success Удалось ли найти (0 — нет, 1 — да)
 * @property x Координата X найденной клетки
 * @property y Координата Y найденной клетки
 */
data class MapTerrainAdjacentTileResult(
    val success: Int,
    val x: Int,
    val y: Int,
)

/**
 * Ищет смежную дорогу или открытую землю
 * (`map_terrain_get_adjacent_road_or_clear_land`) — **заглушка**.
 *
 * Точный перенос: `map/terrain.c:247` проходит по `map_grid_adjacent_offsets(size)`,
 * ищет `TERRAIN_ROAD` или не-`TERRAIN_NOT_CLEAR` и записывает точку
 * (`int map_terrain_get_adjacent_road_or_clear_land(int x, int y, int size,
 * int *x_tile, int *y_tile)` из `map/terrain.h:76`; вызывается из
 * [com.bsl90.exp.julius.building.spawnFigureNativeHut] и
 * [com.bsl90.exp.julius.building.spawnFigureNativeMeeting]).
 *
 * Заглушка: реализация `map/terrain.c` ещё не перенесена; возвращается
 * [MapTerrainAdjacentTileResult]`(0, 0, 0)` — смежная клетка не найдена.
 * Последствие: туземец/торговец туземцев не порождается до переноса
 * `map/terrain.c`.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер здания в клетках
 * @return Результат поиска (пока `MapTerrainAdjacentTileResult(0, 0, 0)`)
 */
fun mapTerrainGetAdjacentRoadOrClearLand(x: Int, y: Int, size: Int): MapTerrainAdjacentTileResult =
    MapTerrainAdjacentTileResult(0, 0, 0)