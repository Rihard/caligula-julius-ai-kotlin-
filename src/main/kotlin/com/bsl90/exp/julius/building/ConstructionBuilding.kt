package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.city.WARNING_CLEAR_LAND_NEEDED
import com.bsl90.exp.julius.city.WARNING_DOCK_OPEN_WATER_NEEDED
import com.bsl90.exp.julius.city.WARNING_MAX_LEGIONS_REACHED
import com.bsl90.exp.julius.city.WARNING_ONE_BUILDING_OF_TYPE
import com.bsl90.exp.julius.city.WARNING_SHORE_NEEDED
import com.bsl90.exp.julius.city.cityBuildingsAddBarracks
import com.bsl90.exp.julius.city.cityBuildingsAddDock
import com.bsl90.exp.julius.city.cityBuildingsAddDistributionCenter
import com.bsl90.exp.julius.city.cityBuildingsAddHippodrome
import com.bsl90.exp.julius.city.cityBuildingsAddSenate
import com.bsl90.exp.julius.city.cityBuildingsBuildTriumphalArch
import com.bsl90.exp.julius.city.cityBuildingsHasHippodrome
import com.bsl90.exp.julius.city.cityBuildingsHasSenate
import com.bsl90.exp.julius.city.cityViewOrientation
import com.bsl90.exp.julius.city.cityWarningShow
import com.bsl90.exp.julius.core.DirectionType
import com.bsl90.exp.julius.core.GROUP_BUILDING_ACADEMY
import com.bsl90.exp.julius.core.GROUP_BUILDING_ACTOR_COLONY
import com.bsl90.exp.julius.core.GROUP_BUILDING_AMPHITHEATER
import com.bsl90.exp.julius.core.GROUP_BUILDING_BARBER
import com.bsl90.exp.julius.core.GROUP_BUILDING_BARRACKS
import com.bsl90.exp.julius.core.GROUP_BUILDING_BATHHOUSE_NO_WATER
import com.bsl90.exp.julius.core.GROUP_BUILDING_CHARIOT_MAKER
import com.bsl90.exp.julius.core.GROUP_BUILDING_CLAY_PIT
import com.bsl90.exp.julius.core.GROUP_BUILDING_COLOSSEUM
import com.bsl90.exp.julius.core.GROUP_BUILDING_DOCK_1
import com.bsl90.exp.julius.core.GROUP_BUILDING_DOCK_2
import com.bsl90.exp.julius.core.GROUP_BUILDING_DOCK_3
import com.bsl90.exp.julius.core.GROUP_BUILDING_DOCK_4
import com.bsl90.exp.julius.core.GROUP_BUILDING_DOCTOR
import com.bsl90.exp.julius.core.GROUP_BUILDING_ENGINEERS_POST
import com.bsl90.exp.julius.core.GROUP_BUILDING_FARM_CROPS
import com.bsl90.exp.julius.core.GROUP_BUILDING_FORT
import com.bsl90.exp.julius.core.GROUP_BUILDING_FORUM
import com.bsl90.exp.julius.core.GROUP_BUILDING_FOUNTAIN_1
import com.bsl90.exp.julius.core.GROUP_BUILDING_FURNITURE_WORKSHOP
import com.bsl90.exp.julius.core.GROUP_BUILDING_GLADIATOR_SCHOOL
import com.bsl90.exp.julius.core.GROUP_BUILDING_GOVERNORS_HOUSE
import com.bsl90.exp.julius.core.GROUP_BUILDING_GOVERNORS_PALACE
import com.bsl90.exp.julius.core.GROUP_BUILDING_GOVERNORS_VILLA
import com.bsl90.exp.julius.core.GROUP_BUILDING_GRANARY
import com.bsl90.exp.julius.core.GROUP_BUILDING_HIPPODROME_1
import com.bsl90.exp.julius.core.GROUP_BUILDING_HIPPODROME_2
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOSPITAL
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_CASA
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_HOVEL
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_INSULA_1
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_INSULA_2
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_PALACE_1
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_PALACE_2
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_SHACK
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_TENT
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_VILLA_1
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_VILLA_2
import com.bsl90.exp.julius.core.GROUP_BUILDING_IRON_MINE
import com.bsl90.exp.julius.core.GROUP_BUILDING_LIBRARY
import com.bsl90.exp.julius.core.GROUP_BUILDING_LION_HOUSE
import com.bsl90.exp.julius.core.GROUP_BUILDING_MARBLE_QUARRY
import com.bsl90.exp.julius.core.GROUP_BUILDING_MARKET
import com.bsl90.exp.julius.core.GROUP_BUILDING_MILITARY_ACADEMY
import com.bsl90.exp.julius.core.GROUP_BUILDING_MISSION_POST
import com.bsl90.exp.julius.core.GROUP_BUILDING_NATIVE
import com.bsl90.exp.julius.core.GROUP_BUILDING_OIL_WORKSHOP
import com.bsl90.exp.julius.core.GROUP_BUILDING_ORACLE
import com.bsl90.exp.julius.core.GROUP_BUILDING_POTTERY_WORKSHOP
import com.bsl90.exp.julius.core.GROUP_BUILDING_PREFECTURE
import com.bsl90.exp.julius.core.GROUP_BUILDING_SCHOOL
import com.bsl90.exp.julius.core.GROUP_BUILDING_SENATE
import com.bsl90.exp.julius.core.GROUP_BUILDING_SHIPYARD
import com.bsl90.exp.julius.core.GROUP_BUILDING_STATUE
import com.bsl90.exp.julius.core.GROUP_BUILDING_TEMPLE_CERES
import com.bsl90.exp.julius.core.GROUP_BUILDING_TEMPLE_MARS
import com.bsl90.exp.julius.core.GROUP_BUILDING_TEMPLE_MERCURY
import com.bsl90.exp.julius.core.GROUP_BUILDING_TEMPLE_NEPTUNE
import com.bsl90.exp.julius.core.GROUP_BUILDING_TEMPLE_VENUS
import com.bsl90.exp.julius.core.GROUP_BUILDING_THEATER
import com.bsl90.exp.julius.core.GROUP_BUILDING_TIMBER_YARD
import com.bsl90.exp.julius.core.GROUP_BUILDING_TOWER
import com.bsl90.exp.julius.core.GROUP_BUILDING_TRIUMPHAL_ARCH
import com.bsl90.exp.julius.core.GROUP_BUILDING_WAREHOUSE
import com.bsl90.exp.julius.core.GROUP_BUILDING_WAREHOUSE_STORAGE_EMPTY
import com.bsl90.exp.julius.core.GROUP_BUILDING_WEAPONS_WORKSHOP
import com.bsl90.exp.julius.core.GROUP_BUILDING_WELL
import com.bsl90.exp.julius.core.GROUP_BUILDING_WHARF
import com.bsl90.exp.julius.core.GROUP_BUILDING_WINE_WORKSHOP
import com.bsl90.exp.julius.core.imageGroup
import com.bsl90.exp.julius.core.randomByte
import com.bsl90.exp.julius.figure.FigureType
import com.bsl90.exp.julius.figure.MAX_LEGIONS
import com.bsl90.exp.julius.figure.formationGetNumLegionsCached
import com.bsl90.exp.julius.figure.formationLegionCreateForFort
import com.bsl90.exp.julius.game.gameUndoAddBuilding
import com.bsl90.exp.julius.map.TERRAIN_ALL
import com.bsl90.exp.julius.map.TERRAIN_BUILDING
import com.bsl90.exp.julius.map.TERRAIN_GATEHOUSE
import com.bsl90.exp.julius.map.TERRAIN_ROAD
import com.bsl90.exp.julius.map.TERRAIN_WALL
import com.bsl90.exp.julius.map.mapBuildingTilesAdd
import com.bsl90.exp.julius.map.mapBuildingTilesAddFarm
import com.bsl90.exp.julius.map.mapOrientationForGatehouse
import com.bsl90.exp.julius.map.mapOrientationForTriumphalArch
import com.bsl90.exp.julius.map.mapOrientationUpdateBuildings
import com.bsl90.exp.julius.map.mapRoutingUpdateLand
import com.bsl90.exp.julius.map.mapRoutingUpdateWalls
import com.bsl90.exp.julius.map.mapTerrainAddGatehouseRoads
import com.bsl90.exp.julius.map.mapTerrainAddTriumphalArchRoads
import com.bsl90.exp.julius.map.mapTerrainRemoveWithRadius
import com.bsl90.exp.julius.map.mapTilesAreClear
import com.bsl90.exp.julius.map.mapTilesUpdateAllPlazas
import com.bsl90.exp.julius.map.mapTilesUpdateAreaRoads
import com.bsl90.exp.julius.map.mapTilesUpdateAreaWalls
import com.bsl90.exp.julius.map.mapWaterAddBuilding
import com.bsl90.exp.julius.map.mapWaterDetermineOrientationSize2
import com.bsl90.exp.julius.map.mapWaterDetermineOrientationSize3

/**
 * Размещение здания на карте — порт `building/construction_building.c`
 * (+ `building/construction_building.h`).
 *
 * Модуль размещает здание: [buildingConstructionPlaceBuilding] — единственная
 * публичная функция (C: `building_construction_place_building`) — вычисляет
 * маску рельефа, размер и ориентацию, корректирует координаты под поворот
 * вида города, выполняет все проверки размещения (чистая земля, берег,
 * открытая вода, лимит легионов, уникальность), создаёт здание
 * ([buildingCreate]) и раскладывает тайлы через [addToMap] — диспетчер по
 * типу здания (дома, развлечения, статуи, здоровье, образование,
 * безопасность, фермы, промышленность, мастерские, распределение,
 * правительство, вода, военная академия, религия, корабли, оборона, сенат,
 * казармы, склад, ипподром, форты, дикие здания, распределительный центр).
 *
 * Странности оригинала, сохранённые при переносе:
 * - [addToMap]: switch по типу **без ветки `default`** — неизвестный тип не
 *   получает тайлов, но `mapRoutingUpdateLand`/`mapRoutingUpdateWalls` в
 *   конце выполняются всегда;
 * - [addHippodrome]: при неизвестном направлении вида (не DIR_0/2/4/6)
 *   part1 делает `return` **до** раскладки тайлов; switch part2 и part3
 *   **без default** — `imageId` сохраняет предыдущее значение;
 * - [addWarehouse]: главный тайл склада и 8 ячеек кладутся размером **1**
 *   (размер 3 вычисляется только в публичной функции);
 * - верфь/причал: [mapWaterAddBuilding] с жёстко заданным размером **2**;
 * - зернохранилище: [mapTilesUpdateAreaRoads] с размером 5;
 * - башня/воротня: маска тайлов `TERRAIN_BUILDING or TERRAIN_GATEHOUSE`;
 * - parade ground форта: размер 4 в `(x + 3, y - 1)` с
 *   `imageGroup(GROUP_BUILDING_FORT) + 1`;
 * - `BUILDING_NATIVE_HUT`: оффсет `randomByte() and 1`;
 * - ворота/арка: fallback ориентации (`buildingConstructionRoadOrientation()
 *   == 1` → 1, иначе 2 для ворот / 3 для арки);
 * - `BUILDING_HOUSE_GRAND_VILLA` и `BUILDING_HOUSE_MEDIUM_PALACE`: оффсет
 *   `+ 1` (а не `+ 2`, как у остальных «large/medium» вариантов);
 * - [buildingConstructionClearType] вызывается внутри ветки
 *   `BUILDING_TRIUMPHAL_ARCH` [addToMap].
 *
 * **Заглушки зависимостей:** [imageGroup] и константы `GROUP_BUILDING_*`
 * (`core/image.c`), [randomByte] (`core/random.c`), [gameUndoAddBuilding]
 * (`game/undo.c`), [formationLegionCreateForFort] /
 * [formationGetNumLegionsCached] / [MAX_LEGIONS] (`figure/formation_legion.c`,
 * `figure/formation.c`), city-модуль (`cityBuildings*`, [cityViewOrientation],
 * [cityWarningShow] — `city/buildings.c`, `city/view.c`, `city/warning.c`),
 * [buildingStorageCreate] (`building/storage.c`), [buildingMenuUpdate]
 * (`building/menu.c`), [buildingConstructionClearType] /
 * [buildingConstructionRoadOrientation] / [buildingConstructionCanPlaceOnTerrain]
 * (`building/construction.c`), [buildingConstructionWarningCheckAll]
 * (`building/construction_warning.c`), [buildingDockIsConnectedToOpenWater]
 * (`building/dock.c`), [buildingCountTotal] (`building/count.c`), map-модуль
 * (`mapBuildingTiles*`, `mapTiles*`, `mapWater*`, `mapOrientation*`,
 * `mapTerrain*`, `mapRouting*` — `map/building_tiles.c`, `map/tiles.c`,
 * `map/water.c`, `map/orientation.c`, `map/terrain.c`,
 * `map/routing_terrain.c`) — до переноса соответствующих C-модулей.
 */

/**
 * Добавляет форт на карту (`add_fort`) — private-хелпер.
 *
 * Точный перенос: `building/construction_building.c:25–47` обнуляет
 * `prev_part_building_id` форта, раскладывает тайлы форта
 * (`imageGroup(GROUP_BUILDING_FORT)`, [TERRAIN_BUILDING]), выставляет
 * `subtype.fort_figure_type` по типу ([FigureType.FORT_LEGIONARY] /
 * [FigureType.FORT_JAVELIN] / [FigureType.FORT_MOUNTED]), создаёт легион
 * ([formationLegionCreateForFort]) и parade ground — здание
 * [BuildingType.FORT_GROUND] в `(fort.x + 3, fort.y - 1)` размером 4 с
 * `imageGroup(GROUP_BUILDING_FORT) + 1`, связывая форт и площадку через
 * `prev_part_building_id`/`next_part_building_id`.
 *
 * @param type Тип форта (`BUILDING_FORT_LEGIONARIES` / `BUILDING_FORT_JAVELIN`
 *   / `BUILDING_FORT_MOUNTED`)
 * @param fort Здание форта
 */
private fun addFort(type: BuildingType, fort: Building) {
    fort.prevPartBuildingId = 0
    mapBuildingTilesAdd(fort.id, fort.x, fort.y, fort.size, imageGroup(GROUP_BUILDING_FORT), TERRAIN_BUILDING)
    if (type == BuildingType.FORT_LEGIONARIES) {
        fort.subtypeFortFigureType = FigureType.FORT_LEGIONARY.value
    } else if (type == BuildingType.FORT_JAVELIN) {
        fort.subtypeFortFigureType = FigureType.FORT_JAVELIN.value
    } else if (type == BuildingType.FORT_MOUNTED) {
        fort.subtypeFortFigureType = FigureType.FORT_MOUNTED.value
    }

    fort.formationId = formationLegionCreateForFort(fort)
    // create parade ground
    val ground = buildingCreate(BuildingType.FORT_GROUND, fort.x + 3, fort.y - 1)
    gameUndoAddBuilding(ground)
    ground.formationId = fort.formationId
    ground.prevPartBuildingId = fort.id
    fort.nextPartBuildingId = ground.id
    ground.nextPartBuildingId = 0
    mapBuildingTilesAdd(ground.id, fort.x + 3, fort.y - 1, 4,
        imageGroup(GROUP_BUILDING_FORT) + 1, TERRAIN_BUILDING)
}

/**
 * Добавляет ипподром на карту (`add_hippodrome`) — private-хелпер.
 *
 * Точный перенос: `building/construction_building.c:49–129` регистрирует
 * ипподром в городских зданиях ([cityBuildingsAddHippodrome]) и раскладывает
 * три части на `(b.x, b.y)`, `(b.x + 5, b.y)`, `(b.x + 10, b.y)`, связывая
 * их через `prev_part_building_id`/`next_part_building_id`. `subtype.orientation`
 * каждой части: 0/1/2 при виде DIR_0_TOP/DIR_4_BOTTOM и 3/4/5 иначе.
 * Изображения выбираются по направлению вида города
 * ([cityViewOrientation]) из `image1`/`image2` с оффсетами 0/+2/+4.
 *
 * Странности оригинала: при неизвестном направлении вида part1 делает
 * `return` **до** раскладки тайлов part1; switch части 2 и части 3 **без
 * default** — `imageId` сохраняет предыдущее значение.
 *
 * @param b Здание ипподрома (часть 1)
 */
private fun addHippodrome(b: Building) {
    val image1 = imageGroup(GROUP_BUILDING_HIPPODROME_1)
    val image2 = imageGroup(GROUP_BUILDING_HIPPODROME_2)
    cityBuildingsAddHippodrome()

    val orientation = cityViewOrientation()
    val part1 = b
    if (orientation == DirectionType.DIR_0_TOP.value || orientation == DirectionType.DIR_4_BOTTOM.value) {
        part1.subtypeOrientation = 0
    } else {
        part1.subtypeOrientation = 3
    }
    part1.prevPartBuildingId = 0
    var imageId: Int
    when (orientation) {
        DirectionType.DIR_0_TOP.value -> imageId = image2
        DirectionType.DIR_2_RIGHT.value -> imageId = image1 + 4
        DirectionType.DIR_4_BOTTOM.value -> imageId = image2 + 4
        DirectionType.DIR_6_LEFT.value -> imageId = image1
        else -> return
    }
    mapBuildingTilesAdd(b.id, b.x, b.y, b.size, imageId, TERRAIN_BUILDING)

    val part2 = buildingCreate(BuildingType.HIPPODROME, b.x + 5, b.y)
    gameUndoAddBuilding(part2)
    if (orientation == DirectionType.DIR_0_TOP.value || orientation == DirectionType.DIR_4_BOTTOM.value) {
        part2.subtypeOrientation = 1
    } else {
        part2.subtypeOrientation = 4
    }
    part2.prevPartBuildingId = part1.id
    part1.nextPartBuildingId = part2.id
    part2.nextPartBuildingId = 0
    when (orientation) {
        DirectionType.DIR_0_TOP.value, DirectionType.DIR_4_BOTTOM.value -> imageId = image2 + 2
        DirectionType.DIR_2_RIGHT.value, DirectionType.DIR_6_LEFT.value -> imageId = image1 + 2
    }
    mapBuildingTilesAdd(part2.id, b.x + 5, b.y, b.size, imageId, TERRAIN_BUILDING)

    val part3 = buildingCreate(BuildingType.HIPPODROME, b.x + 10, b.y)
    gameUndoAddBuilding(part3)
    if (orientation == DirectionType.DIR_0_TOP.value || orientation == DirectionType.DIR_4_BOTTOM.value) {
        part3.subtypeOrientation = 2
    } else {
        part3.subtypeOrientation = 5
    }
    part3.prevPartBuildingId = part2.id
    part2.nextPartBuildingId = part3.id
    part3.nextPartBuildingId = 0
    when (orientation) {
        DirectionType.DIR_0_TOP.value -> imageId = image2 + 4
        DirectionType.DIR_2_RIGHT.value -> imageId = image1
        DirectionType.DIR_4_BOTTOM.value -> imageId = image2
        DirectionType.DIR_6_LEFT.value -> imageId = image1 + 4
    }
    mapBuildingTilesAdd(part3.id, b.x + 10, b.y, b.size, imageId, TERRAIN_BUILDING)
}

/**
 * Добавляет ячейку склада (`add_warehouse_space`) — private-хелпер.
 *
 * Точный перенос: `building/construction_building.c:131–140` создаёт здание
 * [BuildingType.WAREHOUSE_SPACE] в `(x, y)`, регистрирует его в стеке отмены
 * ([gameUndoAddBuilding]), связывает с предыдущей ячейкой через
 * `prev_part_building_id`/`next_part_building_id` и раскладывает тайл
 * размером **1** с `imageGroup(GROUP_BUILDING_WAREHOUSE_STORAGE_EMPTY)`.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param prev Предыдущая ячейка (или главный тайл склада)
 * @return Созданная ячейка склада
 */
private fun addWarehouseSpace(x: Int, y: Int, prev: Building): Building {
    val b = buildingCreate(BuildingType.WAREHOUSE_SPACE, x, y)
    gameUndoAddBuilding(b)
    b.prevPartBuildingId = prev.id
    prev.nextPartBuildingId = b.id
    mapBuildingTilesAdd(b.id, x, y, 1,
        imageGroup(GROUP_BUILDING_WAREHOUSE_STORAGE_EMPTY), TERRAIN_BUILDING)
    return b
}

/**
 * Добавляет склад на карту (`add_warehouse`) — private-хелпер.
 *
 * Точный перенос: `building/construction_building.c:142–158` создаёт
 * хранилище ([buildingStorageCreate]), раскладывает главный тайл размером
 * **1** с `imageGroup(GROUP_BUILDING_WAREHOUSE)` и 8 ячеек
 * ([addWarehouseSpace]) на `(x+1/+2, y/+1/+2)`, связывая их в цепочку;
 * у последней ячейки `next_part_building_id = 0`.
 *
 * Странность оригинала: главный тайл и все ячейки кладутся размером **1**
 * (размер 3 вычисляется только в публичной функции).
 *
 * @param b Здание склада
 */
private fun addWarehouse(b: Building) {
    b.storageId = buildingStorageCreate()
    b.prevPartBuildingId = 0
    mapBuildingTilesAdd(b.id, b.x, b.y, 1, imageGroup(GROUP_BUILDING_WAREHOUSE), TERRAIN_BUILDING)

    var prev = b
    prev = addWarehouseSpace(b.x + 1, b.y, prev)
    prev = addWarehouseSpace(b.x + 2, b.y, prev)
    prev = addWarehouseSpace(b.x, b.y + 1, prev)
    prev = addWarehouseSpace(b.x + 1, b.y + 1, prev)
    prev = addWarehouseSpace(b.x + 2, b.y + 1, prev)
    prev = addWarehouseSpace(b.x, b.y + 2, prev)
    prev = addWarehouseSpace(b.x + 1, b.y + 2, prev)
    prev = addWarehouseSpace(b.x + 2, b.y + 2, prev)
    prev.nextPartBuildingId = 0
}

/**
 * Раскладывает тайлы здания (`add_building`) — private-хелпер.
 *
 * Точный перенос: `building/construction_building.c:160–163` раскладывает
 * тайлы здания [Building] размером [Building.size] в `(b.x, b.y)` с
 * изображением [imageId] и рельефом [TERRAIN_BUILDING].
 *
 * @param b Здание
 * @param imageId Идентификатор изображения
 */
private fun addBuilding(b: Building, imageId: Int) {
    mapBuildingTilesAdd(b.id, b.x, b.y, b.size, imageId, TERRAIN_BUILDING)
}

/**
 * Раскладывает тайлы здания на карте по типу (`add_to_map`) — private-хелпер.
 *
 * Точный перенос: `building/construction_building.c:165–496` — большой
 * switch по типу здания [type]: дома (19 типов), развлечения, статуи,
 * здоровье, образование, безопасность (префектура), фермы (6 типов, оффсеты
 * 0…+25), промышленность, мастерские, распределение (зернохранилище с
 * [mapTilesUpdateAreaRoads] размером 5, рынок), правительство, вода
 * (фонтан, колодец), военная академия, религия (храмы, оракул), корабли
 * (верфь/причал — [mapWaterAddBuilding] с размером 2 и записью
 * `data.industry.orientation`; док — изображение по
 * `watersideOrientationRel` и записью `data.dock.orientation`), оборона
 * (башня — маска `TERRAIN_BUILDING or TERRAIN_GATEHOUSE`, ворота, арка),
 * сенат, казармы, склад ([addWarehouse]), ипподром ([addHippodrome]),
 * форты ([addFort]), дикие hut'ы (`randomByte() and 1`) и распределительный
 * центр. В конце — [mapRoutingUpdateLand] и [mapRoutingUpdateWalls].
 *
 * Странности оригинала: switch **без ветки `default`** (в Kotlin — пустая
 * ветка `else`); верфь/причал — жёстко заданный размер 2; `BUILDING_HOUSE_GRAND_VILLA` и
 * `BUILDING_HOUSE_MEDIUM_PALACE` — оффсет `+ 1`; [buildingConstructionClearType]
 * вызывается внутри ветки `BUILDING_TRIUMPHAL_ARCH`.
 *
 * @param type Тип здания
 * @param b Здание
 * @param size Размер здания в клетках
 * @param orientation Ориентация здания (ворота/арка)
 * @param watersideOrientationAbs Абсолютная ориентация у воды
 * @param watersideOrientationRel Относительная ориентация у воды
 */
private fun addToMap(
    type: BuildingType,
    b: Building,
    size: Int,
    orientation: Int,
    watersideOrientationAbs: Int,
    watersideOrientationRel: Int,
) {
    when (type) {
        // houses
        BuildingType.HOUSE_LARGE_TENT -> addBuilding(b, imageGroup(GROUP_BUILDING_HOUSE_TENT) + 2)
        BuildingType.HOUSE_SMALL_SHACK -> addBuilding(b, imageGroup(GROUP_BUILDING_HOUSE_SHACK))
        BuildingType.HOUSE_LARGE_SHACK -> addBuilding(b, imageGroup(GROUP_BUILDING_HOUSE_SHACK) + 2)
        BuildingType.HOUSE_SMALL_HOVEL -> addBuilding(b, imageGroup(GROUP_BUILDING_HOUSE_HOVEL))
        BuildingType.HOUSE_LARGE_HOVEL -> addBuilding(b, imageGroup(GROUP_BUILDING_HOUSE_HOVEL) + 2)
        BuildingType.HOUSE_SMALL_CASA -> addBuilding(b, imageGroup(GROUP_BUILDING_HOUSE_CASA))
        BuildingType.HOUSE_LARGE_CASA -> addBuilding(b, imageGroup(GROUP_BUILDING_HOUSE_CASA) + 2)
        BuildingType.HOUSE_SMALL_INSULA -> addBuilding(b, imageGroup(GROUP_BUILDING_HOUSE_INSULA_1))
        BuildingType.HOUSE_MEDIUM_INSULA -> addBuilding(b, imageGroup(GROUP_BUILDING_HOUSE_INSULA_1) + 2)
        BuildingType.HOUSE_LARGE_INSULA -> addBuilding(b, imageGroup(GROUP_BUILDING_HOUSE_INSULA_2))
        BuildingType.HOUSE_GRAND_INSULA -> addBuilding(b, imageGroup(GROUP_BUILDING_HOUSE_INSULA_2) + 2)
        BuildingType.HOUSE_SMALL_VILLA -> addBuilding(b, imageGroup(GROUP_BUILDING_HOUSE_VILLA_1))
        BuildingType.HOUSE_MEDIUM_VILLA -> addBuilding(b, imageGroup(GROUP_BUILDING_HOUSE_VILLA_1) + 2)
        BuildingType.HOUSE_LARGE_VILLA -> addBuilding(b, imageGroup(GROUP_BUILDING_HOUSE_VILLA_2))
        BuildingType.HOUSE_GRAND_VILLA -> addBuilding(b, imageGroup(GROUP_BUILDING_HOUSE_VILLA_2) + 1)
        BuildingType.HOUSE_SMALL_PALACE -> addBuilding(b, imageGroup(GROUP_BUILDING_HOUSE_PALACE_1))
        BuildingType.HOUSE_MEDIUM_PALACE -> addBuilding(b, imageGroup(GROUP_BUILDING_HOUSE_PALACE_1) + 1)
        BuildingType.HOUSE_LARGE_PALACE -> addBuilding(b, imageGroup(GROUP_BUILDING_HOUSE_PALACE_2))
        BuildingType.HOUSE_LUXURY_PALACE -> addBuilding(b, imageGroup(GROUP_BUILDING_HOUSE_PALACE_2) + 1)
        // entertainment
        BuildingType.AMPHITHEATER -> addBuilding(b, imageGroup(GROUP_BUILDING_AMPHITHEATER))
        BuildingType.THEATER -> addBuilding(b, imageGroup(GROUP_BUILDING_THEATER))
        BuildingType.COLOSSEUM -> addBuilding(b, imageGroup(GROUP_BUILDING_COLOSSEUM))
        BuildingType.GLADIATOR_SCHOOL -> addBuilding(b, imageGroup(GROUP_BUILDING_GLADIATOR_SCHOOL))
        BuildingType.LION_HOUSE -> addBuilding(b, imageGroup(GROUP_BUILDING_LION_HOUSE))
        BuildingType.ACTOR_COLONY -> addBuilding(b, imageGroup(GROUP_BUILDING_ACTOR_COLONY))
        BuildingType.CHARIOT_MAKER -> addBuilding(b, imageGroup(GROUP_BUILDING_CHARIOT_MAKER))
        // statues
        BuildingType.SMALL_STATUE -> addBuilding(b, imageGroup(GROUP_BUILDING_STATUE))
        BuildingType.MEDIUM_STATUE -> addBuilding(b, imageGroup(GROUP_BUILDING_STATUE) + 1)
        BuildingType.LARGE_STATUE -> addBuilding(b, imageGroup(GROUP_BUILDING_STATUE) + 2)
        // health
        BuildingType.DOCTOR -> addBuilding(b, imageGroup(GROUP_BUILDING_DOCTOR))
        BuildingType.HOSPITAL -> addBuilding(b, imageGroup(GROUP_BUILDING_HOSPITAL))
        BuildingType.BATHHOUSE -> addBuilding(b, imageGroup(GROUP_BUILDING_BATHHOUSE_NO_WATER))
        BuildingType.BARBER -> addBuilding(b, imageGroup(GROUP_BUILDING_BARBER))
        // education
        BuildingType.SCHOOL -> addBuilding(b, imageGroup(GROUP_BUILDING_SCHOOL))
        BuildingType.ACADEMY -> addBuilding(b, imageGroup(GROUP_BUILDING_ACADEMY))
        BuildingType.LIBRARY -> addBuilding(b, imageGroup(GROUP_BUILDING_LIBRARY))
        // security
        BuildingType.PREFECTURE -> addBuilding(b, imageGroup(GROUP_BUILDING_PREFECTURE))
        // farms
        BuildingType.WHEAT_FARM -> mapBuildingTilesAddFarm(b.id, b.x, b.y, imageGroup(GROUP_BUILDING_FARM_CROPS), 0)
        BuildingType.VEGETABLE_FARM ->
            mapBuildingTilesAddFarm(b.id, b.x, b.y, imageGroup(GROUP_BUILDING_FARM_CROPS) + 5, 0)
        BuildingType.FRUIT_FARM ->
            mapBuildingTilesAddFarm(b.id, b.x, b.y, imageGroup(GROUP_BUILDING_FARM_CROPS) + 10, 0)
        BuildingType.OLIVE_FARM ->
            mapBuildingTilesAddFarm(b.id, b.x, b.y, imageGroup(GROUP_BUILDING_FARM_CROPS) + 15, 0)
        BuildingType.VINES_FARM ->
            mapBuildingTilesAddFarm(b.id, b.x, b.y, imageGroup(GROUP_BUILDING_FARM_CROPS) + 20, 0)
        BuildingType.PIG_FARM ->
            mapBuildingTilesAddFarm(b.id, b.x, b.y, imageGroup(GROUP_BUILDING_FARM_CROPS) + 25, 0)
        // industry
        BuildingType.MARBLE_QUARRY -> addBuilding(b, imageGroup(GROUP_BUILDING_MARBLE_QUARRY))
        BuildingType.IRON_MINE -> addBuilding(b, imageGroup(GROUP_BUILDING_IRON_MINE))
        BuildingType.TIMBER_YARD -> addBuilding(b, imageGroup(GROUP_BUILDING_TIMBER_YARD))
        BuildingType.CLAY_PIT -> addBuilding(b, imageGroup(GROUP_BUILDING_CLAY_PIT))
        // workshops
        BuildingType.WINE_WORKSHOP -> addBuilding(b, imageGroup(GROUP_BUILDING_WINE_WORKSHOP))
        BuildingType.OIL_WORKSHOP -> addBuilding(b, imageGroup(GROUP_BUILDING_OIL_WORKSHOP))
        BuildingType.WEAPONS_WORKSHOP -> addBuilding(b, imageGroup(GROUP_BUILDING_WEAPONS_WORKSHOP))
        BuildingType.FURNITURE_WORKSHOP -> addBuilding(b, imageGroup(GROUP_BUILDING_FURNITURE_WORKSHOP))
        BuildingType.POTTERY_WORKSHOP -> addBuilding(b, imageGroup(GROUP_BUILDING_POTTERY_WORKSHOP))
        // distribution
        BuildingType.GRANARY -> {
            b.storageId = buildingStorageCreate()
            addBuilding(b, imageGroup(GROUP_BUILDING_GRANARY))
            mapTilesUpdateAreaRoads(b.x, b.y, 5)
        }
        BuildingType.MARKET -> addBuilding(b, imageGroup(GROUP_BUILDING_MARKET))
        // government
        BuildingType.GOVERNORS_HOUSE -> addBuilding(b, imageGroup(GROUP_BUILDING_GOVERNORS_HOUSE))
        BuildingType.GOVERNORS_VILLA -> addBuilding(b, imageGroup(GROUP_BUILDING_GOVERNORS_VILLA))
        BuildingType.GOVERNORS_PALACE -> addBuilding(b, imageGroup(GROUP_BUILDING_GOVERNORS_PALACE))
        BuildingType.MISSION_POST -> addBuilding(b, imageGroup(GROUP_BUILDING_MISSION_POST))
        BuildingType.ENGINEERS_POST -> addBuilding(b, imageGroup(GROUP_BUILDING_ENGINEERS_POST))
        BuildingType.FORUM -> addBuilding(b, imageGroup(GROUP_BUILDING_FORUM))
        // water
        BuildingType.FOUNTAIN -> addBuilding(b, imageGroup(GROUP_BUILDING_FOUNTAIN_1))
        BuildingType.WELL -> addBuilding(b, imageGroup(GROUP_BUILDING_WELL))
        // military
        BuildingType.MILITARY_ACADEMY -> addBuilding(b, imageGroup(GROUP_BUILDING_MILITARY_ACADEMY))
        // religion
        BuildingType.SMALL_TEMPLE_CERES -> addBuilding(b, imageGroup(GROUP_BUILDING_TEMPLE_CERES))
        BuildingType.SMALL_TEMPLE_NEPTUNE -> addBuilding(b, imageGroup(GROUP_BUILDING_TEMPLE_NEPTUNE))
        BuildingType.SMALL_TEMPLE_MERCURY -> addBuilding(b, imageGroup(GROUP_BUILDING_TEMPLE_MERCURY))
        BuildingType.SMALL_TEMPLE_MARS -> addBuilding(b, imageGroup(GROUP_BUILDING_TEMPLE_MARS))
        BuildingType.SMALL_TEMPLE_VENUS -> addBuilding(b, imageGroup(GROUP_BUILDING_TEMPLE_VENUS))
        BuildingType.LARGE_TEMPLE_CERES -> addBuilding(b, imageGroup(GROUP_BUILDING_TEMPLE_CERES) + 1)
        BuildingType.LARGE_TEMPLE_NEPTUNE -> addBuilding(b, imageGroup(GROUP_BUILDING_TEMPLE_NEPTUNE) + 1)
        BuildingType.LARGE_TEMPLE_MERCURY -> addBuilding(b, imageGroup(GROUP_BUILDING_TEMPLE_MERCURY) + 1)
        BuildingType.LARGE_TEMPLE_MARS -> addBuilding(b, imageGroup(GROUP_BUILDING_TEMPLE_MARS) + 1)
        BuildingType.LARGE_TEMPLE_VENUS -> addBuilding(b, imageGroup(GROUP_BUILDING_TEMPLE_VENUS) + 1)
        BuildingType.ORACLE -> addBuilding(b, imageGroup(GROUP_BUILDING_ORACLE))
        // ships
        BuildingType.SHIPYARD -> {
            val industry = b.data.industry ?: IndustryData().also { b.data = b.data.copy(industry = it) }
            industry.orientation = watersideOrientationAbs
            mapWaterAddBuilding(b.id, b.x, b.y, 2,
                imageGroup(GROUP_BUILDING_SHIPYARD) + watersideOrientationRel)
        }
        BuildingType.WHARF -> {
            val industry = b.data.industry ?: IndustryData().also { b.data = b.data.copy(industry = it) }
            industry.orientation = watersideOrientationAbs
            mapWaterAddBuilding(b.id, b.x, b.y, 2,
                imageGroup(GROUP_BUILDING_WHARF) + watersideOrientationRel)
        }
        BuildingType.DOCK -> {
            cityBuildingsAddDock()
            val dock = b.data.dock ?: DockData().also { b.data = b.data.copy(dock = it) }
            dock.orientation = watersideOrientationAbs
            val imageId: Int = when (watersideOrientationRel) {
                0 -> imageGroup(GROUP_BUILDING_DOCK_1)
                1 -> imageGroup(GROUP_BUILDING_DOCK_2)
                2 -> imageGroup(GROUP_BUILDING_DOCK_3)
                else -> imageGroup(GROUP_BUILDING_DOCK_4)
            }
            mapWaterAddBuilding(b.id, b.x, b.y, size, imageId)
        }
        // defense
        BuildingType.TOWER -> {
            mapTerrainRemoveWithRadius(b.x, b.y, 2, 0, TERRAIN_WALL)
            mapBuildingTilesAdd(b.id, b.x, b.y, size, imageGroup(GROUP_BUILDING_TOWER),
                TERRAIN_BUILDING or TERRAIN_GATEHOUSE)
            mapTilesUpdateAreaWalls(b.x, b.y, 5)
        }
        BuildingType.GATEHOUSE -> {
            mapBuildingTilesAdd(b.id, b.x, b.y, size,
                imageGroup(GROUP_BUILDING_TOWER) + orientation, TERRAIN_BUILDING or TERRAIN_GATEHOUSE)
            b.subtypeOrientation = orientation
            mapOrientationUpdateBuildings()
            mapTerrainAddGatehouseRoads(b.x, b.y, orientation)
            mapTilesUpdateAreaRoads(b.x, b.y, 5)
            mapTilesUpdateAllPlazas()
            mapTilesUpdateAreaWalls(b.x, b.y, 5)
        }
        BuildingType.TRIUMPHAL_ARCH -> {
            addBuilding(b, imageGroup(GROUP_BUILDING_TRIUMPHAL_ARCH) + orientation - 1)
            b.subtypeOrientation = orientation
            mapOrientationUpdateBuildings()
            mapTerrainAddTriumphalArchRoads(b.x, b.y, orientation)
            mapTilesUpdateAreaRoads(b.x, b.y, 5)
            mapTilesUpdateAllPlazas()
            cityBuildingsBuildTriumphalArch()
            buildingMenuUpdate()
            buildingConstructionClearType()
        }
        BuildingType.SENATE -> {
            addBuilding(b, imageGroup(GROUP_BUILDING_SENATE))
            cityBuildingsAddSenate(b)
        }
        BuildingType.BARRACKS -> {
            addBuilding(b, imageGroup(GROUP_BUILDING_BARRACKS))
            cityBuildingsAddBarracks(b)
        }
        BuildingType.WAREHOUSE -> addWarehouse(b)
        BuildingType.HIPPODROME -> addHippodrome(b)
        BuildingType.FORT_LEGIONARIES, BuildingType.FORT_JAVELIN, BuildingType.FORT_MOUNTED -> addFort(type, b)
        // native buildings (unused, I think)
        BuildingType.NATIVE_HUT -> addBuilding(b, imageGroup(GROUP_BUILDING_NATIVE) + (randomByte() and 1))
        BuildingType.NATIVE_MEETING -> addBuilding(b, imageGroup(GROUP_BUILDING_NATIVE) + 2)
        BuildingType.NATIVE_CROPS -> addBuilding(b, imageGroup(GROUP_BUILDING_FARM_CROPS))
        // distribution center (also unused)
        BuildingType.DISTRIBUTION_CENTER_UNUSED -> cityBuildingsAddDistributionCenter(b)
        // В C switch без default: неизвестный тип не получает тайлов.
        else -> {}
    }
    mapRoutingUpdateLand()
    mapRoutingUpdateWalls()
}

/**
 * Размещает здание на карте (`building_construction_place_building`) —
 * публичная функция модуля.
 *
 * Точный перенос: `building/construction_building.c:498–620` вычисляет маску
 * рельефа ([TERRAIN_ALL]; ворота/арка — `~TERRAIN_ROAD`, башня —
 * `~TERRAIN_WALL`), размер ([buildingPropertiesForType]; склад — 3) и
 * ориентацию (ворота/арка — с карты), корректирует `x`/`y` под поворот вида
 * города ([cityViewOrientation]), выполняет проверки по типу (ворота/арка —
 * [mapTilesAreClear] + fallback ориентации 1/2/3; верфь/причал —
 * [mapWaterDetermineOrientationSize2]; док — [mapWaterDetermineOrientationSize3]
 * + [buildingDockIsConnectedToOpenWater]; общий путь — [mapTilesAreClear] +
 * [buildingConstructionCanPlaceOnTerrain]; форт — clear `(x + 3, y - 1, 4)` +
 * [formationGetNumLegionsCached] >= [MAX_LEGIONS]; ипподром — уникальность +
 * clear `(x + 5, y, 5)` и `(x + 10, y, 5)`; сенат — уникальность; казармы —
 * [buildingCountTotal]), вызывает [buildingConstructionWarningCheckAll],
 * создаёт здание ([buildingIsFort] → [BuildingType.FORT]), регистрирует в
 * стеке отмены ([gameUndoAddBuilding]), проверяет `b.id <= 0`, раскладывает
 * тайлы ([addToMap]) и возвращает 1.
 *
 * @param type Тип здания
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @return 1, если здание размещено; 0 — одна из проверок не прошла
 */
fun buildingConstructionPlaceBuilding(type: BuildingType, x: Int, y: Int): Int {
    // В C параметры x/y переприсваиваются под поворот вида города.
    var x = x
    var y = y
    var terrainMask = TERRAIN_ALL
    if (type == BuildingType.GATEHOUSE || type == BuildingType.TRIUMPHAL_ARCH) {
        terrainMask = TERRAIN_ROAD.inv()
    } else if (type == BuildingType.TOWER) {
        terrainMask = TERRAIN_WALL.inv()
    }
    var size = buildingPropertiesForType(type).size
    if (type == BuildingType.WAREHOUSE) {
        size = 3
    }
    var buildingOrientation = 0
    if (type == BuildingType.GATEHOUSE) {
        buildingOrientation = mapOrientationForGatehouse(x, y)
    } else if (type == BuildingType.TRIUMPHAL_ARCH) {
        buildingOrientation = mapOrientationForTriumphalArch(x, y)
    }
    when (cityViewOrientation()) {
        DirectionType.DIR_2_RIGHT.value -> { x = x - size + 1 }
        DirectionType.DIR_4_BOTTOM.value -> { x = x - size + 1; y = y - size + 1 }
        DirectionType.DIR_6_LEFT.value -> { y = y - size + 1 }
    }
    // extra checks
    if (type == BuildingType.GATEHOUSE) {
        if (mapTilesAreClear(x, y, size, terrainMask) == 0) {
            cityWarningShow(WARNING_CLEAR_LAND_NEEDED)
            return 0
        }
        if (buildingOrientation == 0) {
            if (buildingConstructionRoadOrientation() == 1) {
                buildingOrientation = 1
            } else {
                buildingOrientation = 2
            }
        }
    }
    if (type == BuildingType.TRIUMPHAL_ARCH) {
        if (mapTilesAreClear(x, y, size, terrainMask) == 0) {
            cityWarningShow(WARNING_CLEAR_LAND_NEEDED)
            return 0
        }
        if (buildingOrientation == 0) {
            if (buildingConstructionRoadOrientation() == 1) {
                buildingOrientation = 1
            } else {
                buildingOrientation = 3
            }
        }
    }
    var watersideOrientationAbs = 0
    var watersideOrientationRel = 0
    if (type == BuildingType.SHIPYARD || type == BuildingType.WHARF) {
        val orientationResult = mapWaterDetermineOrientationSize2(x, y, 0)
        if (orientationResult.failed != 0) {
            cityWarningShow(WARNING_SHORE_NEEDED)
            return 0
        }
        watersideOrientationAbs = orientationResult.orientationAbsolute
        watersideOrientationRel = orientationResult.orientationRelative
    } else if (type == BuildingType.DOCK) {
        val orientationResult = mapWaterDetermineOrientationSize3(x, y, 0)
        if (orientationResult.failed != 0) {
            cityWarningShow(WARNING_SHORE_NEEDED)
            return 0
        }
        watersideOrientationAbs = orientationResult.orientationAbsolute
        watersideOrientationRel = orientationResult.orientationRelative
        if (buildingDockIsConnectedToOpenWater(x, y) == 0) {
            cityWarningShow(WARNING_DOCK_OPEN_WATER_NEEDED)
            return 0
        }
    } else {
        if (mapTilesAreClear(x, y, size, terrainMask) == 0) {
            cityWarningShow(WARNING_CLEAR_LAND_NEEDED)
            return 0
        }
        val placeResult = buildingConstructionCanPlaceOnTerrain(x, y)
        if (placeResult.canPlace == 0) {
            cityWarningShow(placeResult.warningId)
            return 0
        }
    }
    if (buildingIsFort(type)) {
        if (mapTilesAreClear(x + 3, y - 1, 4, terrainMask) == 0) {
            cityWarningShow(WARNING_CLEAR_LAND_NEEDED)
            return 0
        }
        if (formationGetNumLegionsCached() >= MAX_LEGIONS) {
            cityWarningShow(WARNING_MAX_LEGIONS_REACHED)
            return 0
        }
    }
    if (type == BuildingType.HIPPODROME) {
        if (cityBuildingsHasHippodrome() != 0) {
            cityWarningShow(WARNING_ONE_BUILDING_OF_TYPE)
            return 0
        }
        if (mapTilesAreClear(x + 5, y, 5, terrainMask) == 0 ||
            mapTilesAreClear(x + 10, y, 5, terrainMask) == 0
        ) {
            cityWarningShow(WARNING_CLEAR_LAND_NEEDED)
            return 0
        }
    }
    if (type == BuildingType.SENATE && cityBuildingsHasSenate() != 0) {
        cityWarningShow(WARNING_ONE_BUILDING_OF_TYPE)
        return 0
    }
    if (type == BuildingType.BARRACKS && buildingCountTotal(BuildingType.BARRACKS) > 0) {
        cityWarningShow(WARNING_ONE_BUILDING_OF_TYPE)
        return 0
    }
    buildingConstructionWarningCheckAll(type, x, y, size)

    // phew, checks done!
    val b: Building
    if (buildingIsFort(type)) {
        b = buildingCreate(BuildingType.FORT, x, y)
    } else {
        b = buildingCreate(type, x, y)
    }
    gameUndoAddBuilding(b)
    if (b.id <= 0) {
        return 0
    }
    addToMap(type, b, size, buildingOrientation, watersideOrientationAbs, watersideOrientationRel)
    return 1
}