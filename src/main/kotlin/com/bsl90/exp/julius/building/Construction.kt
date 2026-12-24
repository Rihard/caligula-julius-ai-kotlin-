package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.city.WARNING_CLEAR_LAND_NEEDED
import com.bsl90.exp.julius.city.WARNING_ENEMY_NEARBY
import com.bsl90.exp.julius.city.WARNING_HOUSE_TOO_FAR_FROM_ROAD
import com.bsl90.exp.julius.city.WARNING_MARBLE_NEEDED_LARGE_TEMPLE
import com.bsl90.exp.julius.city.WARNING_MARBLE_NEEDED_ORACLE
import com.bsl90.exp.julius.city.WARNING_MEADOW_NEEDED
import com.bsl90.exp.julius.city.WARNING_OUT_OF_MONEY
import com.bsl90.exp.julius.city.WARNING_ROCK_NEEDED
import com.bsl90.exp.julius.city.WARNING_SHORE_NEEDED
import com.bsl90.exp.julius.city.WARNING_TREE_NEEDED
import com.bsl90.exp.julius.city.WARNING_WALL_NEEDED
import com.bsl90.exp.julius.city.WARNING_WATER_NEEDED
import com.bsl90.exp.julius.city.ResourceType
import com.bsl90.exp.julius.city.cityBuildingsHasDistributionCenter
import com.bsl90.exp.julius.city.cityBuildingsHasHippodrome
import com.bsl90.exp.julius.city.cityBuildingsHasSenate
import com.bsl90.exp.julius.city.cityFinanceOutOfMoney
import com.bsl90.exp.julius.city.cityFinanceProcessConstruction
import com.bsl90.exp.julius.city.cityResourceCount
import com.bsl90.exp.julius.city.cityViewOrientation
import com.bsl90.exp.julius.city.cityWarningShow
import com.bsl90.exp.julius.core.CONFIG_UI_SHOW_CONSTRUCTION_SIZE
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_VACANT_LOT
import com.bsl90.exp.julius.core.GROUP_BUILDING_RESERVOIR
import com.bsl90.exp.julius.core.calcMaximumDistance
import com.bsl90.exp.julius.core.configGet
import com.bsl90.exp.julius.core.imageGroup
import com.bsl90.exp.julius.core.timeGetMillis
import com.bsl90.exp.julius.figure.FIGURE_STATE_ALIVE
import com.bsl90.exp.julius.figure.MAX_FIGURES
import com.bsl90.exp.julius.figure.MAX_LEGIONS
import com.bsl90.exp.julius.figure.formationGetNumLegionsCached
import com.bsl90.exp.julius.figure.formationMoveHerdsAway
import com.bsl90.exp.julius.figure.figureGet
import com.bsl90.exp.julius.figure.figureIsEnemy
import com.bsl90.exp.julius.game.gameUndoAddBuilding
import com.bsl90.exp.julius.game.gameUndoFinishBuild
import com.bsl90.exp.julius.game.gameUndoRestoreBuildingState
import com.bsl90.exp.julius.game.gameUndoRestoreMap
import com.bsl90.exp.julius.game.gameUndoStartBuild
import com.bsl90.exp.julius.graphics.windowInvalidate
import com.bsl90.exp.julius.map.MapTile
import com.bsl90.exp.julius.map.RoutedBuildingType
import com.bsl90.exp.julius.map.TERRAIN_ALL
import com.bsl90.exp.julius.map.TERRAIN_AQUEDUCT
import com.bsl90.exp.julius.map.TERRAIN_BUILDING
import com.bsl90.exp.julius.map.TERRAIN_GARDEN
import com.bsl90.exp.julius.map.TERRAIN_MEADOW
import com.bsl90.exp.julius.map.TERRAIN_NOT_CLEAR
import com.bsl90.exp.julius.map.TERRAIN_ROAD
import com.bsl90.exp.julius.map.TERRAIN_ROCK
import com.bsl90.exp.julius.map.TERRAIN_SHRUB
import com.bsl90.exp.julius.map.TERRAIN_TREE
import com.bsl90.exp.julius.map.TERRAIN_WALL
import com.bsl90.exp.julius.map.TERRAIN_WATER
import com.bsl90.exp.julius.map.mapAqueductSet
import com.bsl90.exp.julius.map.mapBridgeAdd
import com.bsl90.exp.julius.map.mapBridgeBuildingLength
import com.bsl90.exp.julius.map.mapBridgeResetBuildingLength
import com.bsl90.exp.julius.map.mapBuildingIsReservoir
import com.bsl90.exp.julius.map.mapBuildingTilesAdd
import com.bsl90.exp.julius.map.mapBuildingTilesAreClear
import com.bsl90.exp.julius.map.mapBuildingTilesMarkConstruction
import com.bsl90.exp.julius.map.mapGridOffset
import com.bsl90.exp.julius.map.mapGridStartEndToArea
import com.bsl90.exp.julius.map.mapImageSet
import com.bsl90.exp.julius.map.mapPropertyClearConstructingAndDeleted
import com.bsl90.exp.julius.map.mapPropertyIsPlazaOrEarthquake
import com.bsl90.exp.julius.map.mapPropertyMarkConstructing
import com.bsl90.exp.julius.map.mapPropertyMarkDrawTile
import com.bsl90.exp.julius.map.mapPropertyMarkPlazaOrEarthquake
import com.bsl90.exp.julius.map.mapPropertySetMultiTileSize
import com.bsl90.exp.julius.map.mapRoutingBlock
import com.bsl90.exp.julius.map.mapRoutingCalculateDistancesForBuilding
import com.bsl90.exp.julius.map.mapRoutingUpdateLand
import com.bsl90.exp.julius.map.mapTerrainAdd
import com.bsl90.exp.julius.map.mapTerrainAllTilesInRadiusAre
import com.bsl90.exp.julius.map.mapTerrainExistsTileInAreaWithType
import com.bsl90.exp.julius.map.mapTerrainExistsTileInRadiusWithType
import com.bsl90.exp.julius.map.mapTerrainIs
import com.bsl90.exp.julius.map.mapTilesAreClear
import com.bsl90.exp.julius.map.mapTilesUpdateAllAqueducts
import com.bsl90.exp.julius.map.mapTilesUpdateAllGardens
import com.bsl90.exp.julius.map.mapTilesUpdateAllPlazas
import com.bsl90.exp.julius.map.mapWaterDetermineOrientationSize2
import com.bsl90.exp.julius.map.mapWaterDetermineOrientationSize3

/**
 * Строительство (размещение зданий) — порт `building/construction.c`
 * (+ `building/construction.h`).
 *
 * Один C-модуль — один Kotlin-файл: 20 публичных функций и 6 статических
 * хелперов (`private` — аналог `static` в C) в порядке C-оригинала.
 * Статическое состояние C (`static struct { ... } data`,
 * `construction.c:50–69`) — [ConstructionData]; `static int
 * last_items_cleared` (`construction.c:71`) — [lastItemsCleared].
 *
 * Выходные параметры C-функций → data class результата:
 * [CanPlaceOnTerrainResult] (`int *warning_id`), [ConstructionSizeResult]
 * (`int *x, *y`), [ViewPositionResult] (`int *view_x, *view_y`);
 * выходная структура `struct reservoir_info *info` → мутабельный
 * [ReservoirInfo] (транслитерация C-вызова `struct reservoir_info info;
 * place_...(&info)`).
 *
 * Странности оригинала, сохранённые при переносе (подробности в KDoc
 * соответствующих функций): баг подтверждения расчистки в [buildingConstructionPlace],
 * побочное присваивание `last_items_cleared` в [buildingConstructionUpdate],
 * пропуск [gameUndoFinishBuild] для триумфальной арки, инкремент подтипа храмов
 * `sub_type++` через [BuildingType.fromValue], инлайнинг C-хелпера
 * `set_warning`, sentinal `10000` и ранний выход `distance < 3` в
 * [placeReservoirAndAqueducts], смещения фортов, цикл [hasNearbyEnemy] с
 * `i = 1`.
 */

// ---------------------------------------------------------------------------
// Константы (C enum, construction.c:43–48)
// ---------------------------------------------------------------------------

/**
 * Состояние «резервуар заблокирован» (`PLACE_RESERVOIR_BLOCKED` из анонимного
 * enum `construction.c:44`) — резервуар у конца не помещается (клетки заняты).
 */
const val PLACE_RESERVOIR_BLOCKED = -1

/**
 * Состояние «резервуар не размещается» (`PLACE_RESERVOIR_NO` из анонимного
 * enum `construction.c:45`) — дефолт: резервуар у конца не нужен.
 */
const val PLACE_RESERVOIR_NO = 0

/**
 * Состояние «резервуар размещается» (`PLACE_RESERVOIR_YES` из анонимного
 * enum `construction.c:46`) — 3 клетки у конца свободны, резервуар ставится.
 */
const val PLACE_RESERVOIR_YES = 1

/**
 * Состояние «резервуар уже существует» (`PLACE_RESERVOIR_EXISTS` из
 * анонимного enum `construction.c:47`) — резервуар у конца уже стоит.
 */
const val PLACE_RESERVOIR_EXISTS = 2

// ---------------------------------------------------------------------------
// Типы
// ---------------------------------------------------------------------------

/**
 * Информация о размещении резервуаров — порт структуры `reservoir_info` из
 * `construction.c:37–41`.
 *
 * В C передаётся по указателю (`struct reservoir_info *info`) как выходной
 * параметр [placeReservoirAndAqueducts]; здесь — мутабельный data class,
 * передаётся как есть (транслитерация C-вызова `struct reservoir_info info;
 * place_...(&info)`). Дефолты полей = состояние после сброса в начале
 * [placeReservoirAndAqueducts] (`cost = 0`, концы = [PLACE_RESERVOIR_NO]).
 *
 * @property cost Накопленная стоимость размещения (резервуары + акведук)
 * @property placeReservoirAtStart Состояние резервуара у начала
 *     (`PLACE_RESERVOIR_*`)
 * @property placeReservoirAtEnd Состояние резервуара у конца
 *     (`PLACE_RESERVOIR_*`)
 */
data class ReservoirInfo(
    var cost: Int = 0,
    var placeReservoirAtStart: Int = PLACE_RESERVOIR_NO,
    var placeReservoirAtEnd: Int = PLACE_RESERVOIR_NO,
)

/**
 * Требуемый рельеф — порт вложенной структуры `required_terrain` из
 * `construction.c:57–63` (поле [ConstructionData]).
 *
 * В C — анонимная вложенная struct внутри статического `data`; здесь —
 * отдельный мутабельный data class (сохраняет структуру и читаемость C-выражений
 * вида `data.required_terrain.meadow`). Все поля — флаги 0/1: какой рельеф
 * должен присутствовать рядом с размещаемым зданием (проверяются в
 * [buildingConstructionCanPlaceOnTerrain]).
 *
 * @property meadow Требуется луг (`TERRAIN_MEADOW`) — фермы
 * @property rock Требуется камень (`TERRAIN_ROCK`) — карьер/рудник
 * @property tree Требуется дерево (`TERRAIN_SHRUB | TERRAIN_TREE`) — лесопилка
 * @property water Требуется вода (`TERRAIN_WATER`) — глинобой
 * @property wall Требуется стена (`TERRAIN_WALL`) — башня
 */
data class RequiredTerrain(
    var meadow: Int = 0,
    var rock: Int = 0,
    var tree: Int = 0,
    var water: Int = 0,
    var wall: Int = 0,
)

/**
 * Результат размера строительства (`building_construction_size`) — C-возврат
 * `int` (виден ли размер) + выходные параметры `int *x, *y` объединены в
 * data class.
 *
 * @property canShow Виден ли размер (1 — да, 0 — нет; при 0 C не пишет
 *     [x]/[y] — здесь 0)
 * @property x Размер по X (`|end.x - start.x| + 1`)
 * @property y Размер по Y (`|end.y - start.y| + 1`)
 */
data class ConstructionSizeResult(
    val canShow: Int,
    val x: Int,
    val y: Int,
)

/**
 * Результат позиции вида (`building_construction_get_view_position`) — C
 * выходные параметры `int *view_x, *view_y` объединены в data class.
 *
 * @property x Сохранённое смещение X вида
 * @property y Сохранённое смещение Y вида
 */
data class ViewPositionResult(
    val x: Int,
    val y: Int,
)

/**
 * Результат проверки размещения на рельефе (`building_construction_can_place_on_terrain`).
 *
 * В C функция возвращает `int` (можно ли размещать), а идентификатор
 * предупреждения пишет через выходной параметр `int *warning_id`; здесь оба
 * выхода объединены в data class. C-хелпер `set_warning(int *warning_id, int
 * warning)` (`construction.c:698–703`, запись через nullable-указатель)
 * инлайнится в тело [buildingConstructionCanPlaceOnTerrain] — расхождение
 * задокументировано там.
 *
 * @property canPlace Можно ли размещать (1 — да, 0 — нет)
 * @property warningId Идентификатор предупреждения (0 — нет предупреждения)
 */
data class CanPlaceOnTerrainResult(
    val canPlace: Int,
    val warningId: Int,
)

// ---------------------------------------------------------------------------
// Состояние (C static struct data, construction.c:50–69)
// ---------------------------------------------------------------------------

/**
 * Статическое состояние строительства — порт `static struct { ... } data` из
 * `construction.c:50–69`.
 *
 * Конвенция: несколько связанных static-полей C → `private object`. Все поля
 * с дефолтами = memset-0 (C-статическая память): тип/подтип = [BuildingType.NONE]
 * (значение 0), счётчики/флаги = 0, [start]/[end] = `MapTile()` (x/y/gridOffset
 * = 0), [requiredTerrain] = [RequiredTerrain] (все поля 0).
 */
private object ConstructionData {

    /** building_type type — текущий тип строительства. */
    var type: BuildingType = BuildingType.NONE

    /** building_type sub_type — подтип (меню храмов: конкретный храм). */
    var subType: BuildingType = BuildingType.NONE

    /** int in_progress — флаг активного строительства. */
    var inProgress: Int = 0

    /** map_tile start — клетка начала размещения. */
    var start: MapTile = MapTile()

    /** map_tile end — клетка конца размещения. */
    var end: MapTile = MapTile()

    /** int cost_preview — превью стоимости размещения. */
    var costPreview: Int = 0

    /** struct required_terrain — требуемый рельеф рядом с размещаемым зданием. */
    var requiredTerrain: RequiredTerrain = RequiredTerrain()

    /** int road_orientation — ориентация дорог (ворота/арка: 1 ↔ 2). */
    var roadOrientation: Int = 0

    /**
     * time_millis road_last_update — время последнего обновления ориентации
     * дорог (C `typedef unsigned int time_millis` → `Int`; используется только
     * для разностей).
     */
    var roadLastUpdate: Int = 0

    /** int draw_as_constructing — флаг отрисовки «строящегося». */
    var drawAsConstructing: Int = 0

    /** int start_offset_x_view — сохранённое смещение X вида клетки начала. */
    var startOffsetXView: Int = 0

    /** int start_offset_y_view — сохранённое смещение Y вида клетки начала. */
    var startOffsetYView: Int = 0
}

/**
 * Число расчищенных клеток последнего предпросмотра расчистки — порт
 * `static int last_items_cleared` из `construction.c:71`.
 *
 * Одиночный скаляр → файловая `private var` (не object). Записывается в
 * [buildingConstructionUpdate] (ветка `CLEAR_LAND`, побочное присваивание в
 * C-выражении) и читается в [buildingConstructionPlace] (ветка `CLEAR_LAND`
 * при результате расчистки < 0 — показан диалог подтверждения).
 */
private var lastItemsCleared = 0
// ---------------------------------------------------------------------------
// Хелперы (C static-функции)
// ---------------------------------------------------------------------------

/**
 * Помечает тайлы как «строящееся» (`mark_construction`) — C-хелпер
 * `construction.c:73–78`.
 *
 * Точный перенос: если [mapBuildingTilesMarkConstruction] вернул 1 (хотя бы
 * один тайл помечен), выставляет флаг [ConstructionData.drawAsConstructing]
 * (`construction.c:73–78`).
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер области в клетках
 * @param terrain Биты рельефа для проверки
 * @param absoluteXY Координаты абсолютные (1) или относительные (0)
 */
private fun markConstruction(x: Int, y: Int, size: Int, terrain: Int, absoluteXY: Int) {
    if (mapBuildingTilesMarkConstruction(x, y, size, terrain, absoluteXY) != 0) {
        ConstructionData.drawAsConstructing = 1
    }
}

/**
 * Размещает пустые участки под дома (`place_houses`) — C-хелпер
 * `construction.c:80–120`.
 *
 * Точный перенос: нормализует область ([mapGridStartEndToArea]), восстанавливает
 * состояние зданий ([gameUndoRestoreBuildingState]) и проходит по клеткам
 * области: клетка с [TERRAIN_NOT_CLEAR] пропускается; в режиме измерения
 * ([measureOnly] != 0) помечается «строящееся» ([mapPropertyMarkConstructing])
 * и считается; иначе создаётся [BuildingType.HOUSE_VACANT_LOT]
 * ([buildingCreate]), добавляется в стек отмены ([gameUndoAddBuilding]) и при
 * `id > 0` считается, получает тайлы ([mapBuildingTilesAdd] с
 * [GROUP_BUILDING_HOUSE_VACANT_LOT] и [TERRAIN_BUILDING]) и проверяется дорога
 * рядом. После цикла (не только измерение): проверка продовольствия
 * ([buildingConstructionWarningCheckFoodStocks]), предупреждение о дороге
 * ([WARNING_HOUSE_TOO_FAR_FROM_ROAD]), land-маршрутизация
 * ([mapRoutingUpdateLand]) и инвалидация окна ([windowInvalidate]).
 *
 * Странность оригинала (сохранена как есть): проверка дороги —
 * `map_terrain_exists_tile_in_radius_with_type(x, y, 1, 2, TERRAIN_ROAD)` —
 * size = 1, radius = 2 (`construction.c:104`); транслитерировано без
 * исправления.
 *
 * @param measureOnly Только измерение (1 — предпросмотр, 0 — размещение)
 * @param xStart Координата X начала
 * @param yStart Координата Y начала
 * @param xEnd Координата X конца
 * @param yEnd Координата Y конца
 * @return Число размещённых (или помеченных) клеток
 */
private fun placeHouses(measureOnly: Int, xStart: Int, yStart: Int, xEnd: Int, yEnd: Int): Int {
    val area = mapGridStartEndToArea(xStart, yStart, xEnd, yEnd)

    var needsRoadWarning = 0
    var itemsPlaced = 0
    gameUndoRestoreBuildingState()
    for (y in area.yMin..area.yMax) {
        for (x in area.xMin..area.xMax) {
            val gridOffset = mapGridOffset(x, y)
            if (mapTerrainIs(gridOffset, TERRAIN_NOT_CLEAR) != 0) {
                continue
            }
            if (measureOnly != 0) {
                mapPropertyMarkConstructing(gridOffset)
                itemsPlaced++
            } else {
                val b = buildingCreate(BuildingType.HOUSE_VACANT_LOT, x, y)
                gameUndoAddBuilding(b)
                if (b.id > 0) {
                    itemsPlaced++
                    mapBuildingTilesAdd(
                        b.id, x, y, 1,
                        imageGroup(GROUP_BUILDING_HOUSE_VACANT_LOT), TERRAIN_BUILDING,
                    )
                    if (mapTerrainExistsTileInRadiusWithType(x, y, 1, 2, TERRAIN_ROAD) == 0) {
                        needsRoadWarning = 1
                    }
                }
            }
        }
    }
    if (measureOnly == 0) {
        buildingConstructionWarningCheckFoodStocks(BuildingType.HOUSE_VACANT_LOT)
        if (needsRoadWarning != 0) {
            cityWarningShow(WARNING_HOUSE_TOO_FAR_FROM_ROAD)
        }
        mapRoutingUpdateLand()
        windowInvalidate()
    }
    return itemsPlaced
}

/**
 * Размещает площади (`place_plaza`) — C-хелпер `construction.c:122–146`.
 *
 * Точный перенос: нормализует область ([mapGridStartEndToArea] — до
 * восстановления карты, в отличие от [placeGarden] где наоборот),
 * восстанавливает карту ([gameUndoRestoreMap] с 1) и проходит по клеткам
 * области: дорога ([TERRAIN_ROAD]) без воды/зданий/акведука
 * ([TERRAIN_WATER] | [TERRAIN_BUILDING] | [TERRAIN_AQUEDUCT]) — клетка
 * считается (если ещё не площадь/землетрясение), изображение сбрасывается
 * ([mapImageSet] с 0), клетка помечается площадью
 * ([mapPropertyMarkPlazaOrEarthquake]), размер multi-tile = 1
 * ([mapPropertySetMultiTileSize]) и помечается отрисовка тайла
 * ([mapPropertyMarkDrawTile]). В конце — [mapTilesUpdateAllPlazas].
 *
 * @param xStart Координата X начала
 * @param yStart Координата Y начала
 * @param xEnd Координата X конца
 * @param yEnd Координата Y конца
 * @return Число размещённых клеток
 */
private fun placePlaza(xStart: Int, yStart: Int, xEnd: Int, yEnd: Int): Int {
    val area = mapGridStartEndToArea(xStart, yStart, xEnd, yEnd)
    gameUndoRestoreMap(1)

    var itemsPlaced = 0
    for (y in area.yMin..area.yMax) {
        for (x in area.xMin..area.xMax) {
            val gridOffset = mapGridOffset(x, y)
            if (mapTerrainIs(gridOffset, TERRAIN_ROAD) != 0 &&
                mapTerrainIs(gridOffset, TERRAIN_WATER or TERRAIN_BUILDING or TERRAIN_AQUEDUCT) == 0
            ) {
                if (mapPropertyIsPlazaOrEarthquake(gridOffset) == 0) {
                    itemsPlaced++
                }
                mapImageSet(gridOffset, 0)
                mapPropertyMarkPlazaOrEarthquake(gridOffset)
                mapPropertySetMultiTileSize(gridOffset, 1)
                mapPropertyMarkDrawTile(gridOffset)
            }
        }
    }
    mapTilesUpdateAllPlazas()
    return itemsPlaced
}

/**
 * Размещает сады (`place_garden`) — C-хелпер `construction.c:148–167`.
 *
 * Точный перенос: восстанавливает карту ([gameUndoRestoreMap] с 1 — до
 * нормализации области, в отличие от [placePlaza] где наоборот), нормализует
 * область ([mapGridStartEndToArea]) и проходит по клеткам области: клетка без
 * [TERRAIN_NOT_CLEAR] считается и получает рельеф [TERRAIN_GARDEN]
 * ([mapTerrainAdd]). В конце — [mapTilesUpdateAllGardens].
 *
 * @param xStart Координата X начала
 * @param yStart Координата Y начала
 * @param xEnd Координата X конца
 * @param yEnd Координата Y конца
 * @return Число размещённых клеток
 */
private fun placeGarden(xStart: Int, yStart: Int, xEnd: Int, yEnd: Int): Int {
    gameUndoRestoreMap(1)

    val area = mapGridStartEndToArea(xStart, yStart, xEnd, yEnd)

    var itemsPlaced = 0
    for (y in area.yMin..area.yMax) {
        for (x in area.xMin..area.xMax) {
            val gridOffset = mapGridOffset(x, y)
            if (mapTerrainIs(gridOffset, TERRAIN_NOT_CLEAR) == 0) {
                itemsPlaced++
                mapTerrainAdd(gridOffset, TERRAIN_GARDEN)
            }
        }
    }
    mapTilesUpdateAllGardens()
    return itemsPlaced
}

/**
 * Размещает резервуары и акведук между ними (`place_reservoir_and_aqueducts`)
 * — C-хелпер `construction.c:169–264`.
 *
 * Точный перенос: сбрасывает [ReservoirInfo], восстанавливает карту
 * ([gameUndoRestoreMap] с 0), вычисляет расстояние
 * ([calcMaximumDistance]; в режиме измерения без активного строительства —
 * 0), определяет состояние резервуаров у концов ([mapBuildingIsReservoir] →
 * [PLACE_RESERVOIR_EXISTS]; [mapTilesAreClear] с 3 и [TERRAIN_ALL] →
 * [PLACE_RESERVOIR_YES]; иначе [PLACE_RESERVOIR_BLOCKED]; начало — только при
 * расстоянии > 0) и с ранними выходами размещает акведук между свободными
 * концами: расчёт расстояний акведука ([mapRoutingCalculateDistancesForBuilding]),
 * блокировка и разметка концов ([mapRoutingBlock] + [markConstruction] при
 * флаге != [PLACE_RESERVOIR_NO]), перебор 4 × 4 направлений начала/конца
 * (смещения `{0, 2, 0, -2}` / `{-2, 0, 2, 0}`) через
 * [buildingConstructionPlaceAqueductForReservoir] с режимом 1 (измерение) и
 * выбором минимальной ненулевой дистанции, размещение выбранного акведука
 * (режим 0), накопление стоимости (резервуары [PLACE_RESERVOIR_YES] +
 * элементы × стоимость акведука).
 *
 * Странности оригинала (сохранены): sentinal `min_dist = 10000` — «не
 * найдено» (`construction.c:225,244`); ранний выход при обоих концах
 * [PLACE_RESERVOIR_YES] и `distance < 3` (`construction.c:202–205`) — акведук
 * не нужен; состояние начала проверяется только при `distance > 0`
 * (`construction.c:182`), а конца — всегда (`construction.c:191`); возврат
 * второго вызова [buildingConstructionPlaceAqueductForReservoir] игнорируется —
 * используются только `items` (`construction.c:252–253`).
 *
 * @param measureOnly Только измерение (1 — предпросмотр, 0 — размещение)
 * @param xStart Координата X начала
 * @param yStart Координата Y начала
 * @param xEnd Координата X конца
 * @param yEnd Координата Y конца
 * @param info Выходная информация о размещении (сбрасывается внутри)
 * @return 1, если размещение возможно (или выполнено), иначе 0
 */
private fun placeReservoirAndAqueducts(
    measureOnly: Int,
    xStart: Int,
    yStart: Int,
    xEnd: Int,
    yEnd: Int,
    info: ReservoirInfo,
): Int {
    info.cost = 0
    info.placeReservoirAtStart = PLACE_RESERVOIR_NO
    info.placeReservoirAtEnd = PLACE_RESERVOIR_NO

    gameUndoRestoreMap(0)

    var distance = calcMaximumDistance(xStart, yStart, xEnd, yEnd)
    if (measureOnly != 0 && ConstructionData.inProgress == 0) {
        distance = 0
    }
    if (distance > 0) {
        if (mapBuildingIsReservoir(xStart - 1, yStart - 1) != 0) {
            info.placeReservoirAtStart = PLACE_RESERVOIR_EXISTS
        } else if (mapTilesAreClear(xStart - 1, yStart - 1, 3, TERRAIN_ALL) != 0) {
            info.placeReservoirAtStart = PLACE_RESERVOIR_YES
        } else {
            info.placeReservoirAtStart = PLACE_RESERVOIR_BLOCKED
        }
    }
    if (mapBuildingIsReservoir(xEnd - 1, yEnd - 1) != 0) {
        info.placeReservoirAtEnd = PLACE_RESERVOIR_EXISTS
    } else if (mapTilesAreClear(xEnd - 1, yEnd - 1, 3, TERRAIN_ALL) != 0) {
        info.placeReservoirAtEnd = PLACE_RESERVOIR_YES
    } else {
        info.placeReservoirAtEnd = PLACE_RESERVOIR_BLOCKED
    }
    if (info.placeReservoirAtStart == PLACE_RESERVOIR_BLOCKED ||
        info.placeReservoirAtEnd == PLACE_RESERVOIR_BLOCKED
    ) {
        return 0
    }
    if (info.placeReservoirAtStart == PLACE_RESERVOIR_YES &&
        info.placeReservoirAtEnd == PLACE_RESERVOIR_YES && distance < 3
    ) {
        return 0
    }
    if (distance == 0) {
        if (info.placeReservoirAtEnd == PLACE_RESERVOIR_YES) {
            info.cost = ModelRegistry.modelGetBuilding(BuildingType.RESERVOIR).cost
        }
        return 1
    }
    if (mapRoutingCalculateDistancesForBuilding(RoutedBuildingType.AQUEDUCT, xStart, yStart) == 0) {
        return 0
    }
    if (info.placeReservoirAtStart != PLACE_RESERVOIR_NO) {
        mapRoutingBlock(xStart - 1, yStart - 1, 3)
        markConstruction(xStart - 1, yStart - 1, 3, TERRAIN_ALL, 1)
    }
    if (info.placeReservoirAtEnd != PLACE_RESERVOIR_NO) {
        mapRoutingBlock(xEnd - 1, yEnd - 1, 3)
        markConstruction(xEnd - 1, yEnd - 1, 3, TERRAIN_ALL, 1)
    }
    val aqueductOffsetsX = intArrayOf(0, 2, 0, -2)
    val aqueductOffsetsY = intArrayOf(-2, 0, 2, 0)
    var minDist = 10000
    var minDirStart = 0
    var minDirEnd = 0
    for (dirStart in 0 until 4) {
        val dxStart = aqueductOffsetsX[dirStart]
        val dyStart = aqueductOffsetsY[dirStart]
        for (dirEnd in 0 until 4) {
            val dxEnd = aqueductOffsetsX[dirEnd]
            val dyEnd = aqueductOffsetsY[dirEnd]
            val result = buildingConstructionPlaceAqueductForReservoir(
                1,
                xStart + dxStart, yStart + dyStart, xEnd + dxEnd, yEnd + dyEnd,
            )
            if (result.success != 0) {
                val dist = result.items
                if (dist != 0 && dist < minDist) {
                    minDist = dist
                    minDirStart = dirStart
                    minDirEnd = dirEnd
                }
            }
        }
    }
    if (minDist == 10000) {
        return 0
    }
    val xAqStart = aqueductOffsetsX[minDirStart]
    val yAqStart = aqueductOffsetsY[minDirStart]
    val xAqEnd = aqueductOffsetsX[minDirEnd]
    val yAqEnd = aqueductOffsetsY[minDirEnd]
    // C игнорирует возврат второго вызова — используются только items
    val aqResult = buildingConstructionPlaceAqueductForReservoir(
        0,
        xStart + xAqStart, yStart + yAqStart, xEnd + xAqEnd, yEnd + yAqEnd,
    )
    val aqItems = aqResult.items
    if (info.placeReservoirAtStart == PLACE_RESERVOIR_YES) {
        info.cost += ModelRegistry.modelGetBuilding(BuildingType.RESERVOIR).cost
    }
    if (info.placeReservoirAtEnd == PLACE_RESERVOIR_YES) {
        info.cost += ModelRegistry.modelGetBuilding(BuildingType.RESERVOIR).cost
    }
    if (aqItems != 0) {
        info.cost += aqItems * ModelRegistry.modelGetBuilding(BuildingType.AQUEDUCT).cost
    }
    return 1
}

/**
 * Проверяет, есть ли враг рядом с зоной размещения (`has_nearby_enemy`) —
 * C-хелпер `construction.c:535–554`.
 *
 * Точный перенос: проходит фигуры `1 until MAX_FIGURES` (ячейка 0 —
 * зарезервирована, цикл с `i = 1` — странность оригинала, сохранена), пропуская
 * неживые ([FIGURE_STATE_ALIVE]) и невражеские ([figureIsEnemy]) фигуры;
 * возвращает 1, если живая вражеская фигура в пределах 12 клеток по обеим осям
 * от начала или от конца (манхэттенские разности по каждой оси отдельно).
 *
 * @param xStart Координата X начала
 * @param yStart Координата Y начала
 * @param xEnd Координата X конца
 * @param yEnd Координата Y конца
 * @return 1, если враг рядом (пока всегда 0 — заглушка [figureGet] возвращает
 *     «неживые» фигуры)
 */
private fun hasNearbyEnemy(xStart: Int, yStart: Int, xEnd: Int, yEnd: Int): Int {
    for (i in 1 until MAX_FIGURES) {
        val f = figureGet(i)
        if (f.state != FIGURE_STATE_ALIVE || figureIsEnemy(f) == 0) {
            continue
        }
        var dx = if (f.x > xStart) f.x - xStart else xStart - f.x
        var dy = if (f.y > yStart) f.y - yStart else yStart - f.y
        if (dx <= 12 && dy <= 12) {
            return 1
        }
        dx = if (f.x > xEnd) f.x - xEnd else xEnd - f.x
        dy = if (f.y > yEnd) f.y - yEnd else yEnd - f.y
        if (dx <= 12 && dy <= 12) {
            return 1
        }
    }
    return 0
}

// ---------------------------------------------------------------------------
// Публичные функции (порядок C-файла)
// ---------------------------------------------------------------------------

/**
 * Устанавливает превью стоимости (`building_construction_set_cost`) —
 * `construction.h:6`.
 *
 * Точный перенос: `construction.c:266–269` записывает [cost] в
 * [ConstructionData.costPreview].
 *
 * @param cost Превью стоимости размещения
 */
fun buildingConstructionSetCost(cost: Int) {
    ConstructionData.costPreview = cost
}

/**
 * Устанавливает тип строительства (`building_construction_set_type`) —
 * `construction.h:8`.
 *
 * Точный перенос: `construction.c:271–328` сбрасывает тип, подтип
 * ([BuildingType.NONE]), [ConstructionData.inProgress], начало/конец (x/y = 0)
 * и превью стоимости; при `type != NONE` дополнительно сбрасывает требуемый
 * рельеф (порядок полей C: wall, water, tree, rock, meadow), ориентацию дорог,
 * фиксирует время последнего обновления ориентации ([timeGetMillis]) и
 * обнуляет `gridOffset` начала, затем по типу устанавливает требуемый рельеф
 * (фермы → meadow; карьер/рудник → rock; лесопилка → tree; глинобой → water;
 * башня → wall), ориентацию дорог = 1 (ворота/арка) или подтип
 * ([BuildingType.SMALL_TEMPLE_CERES] / [BuildingType.LARGE_TEMPLE_CERES] для
 * меню храмов).
 *
 * @param type Тип строительства
 */
fun buildingConstructionSetType(type: BuildingType) {
    ConstructionData.type = type
    ConstructionData.subType = BuildingType.NONE
    ConstructionData.inProgress = 0
    ConstructionData.start.x = 0
    ConstructionData.start.y = 0
    ConstructionData.end.x = 0
    ConstructionData.end.y = 0
    ConstructionData.costPreview = 0

    if (type != BuildingType.NONE) {
        ConstructionData.requiredTerrain.wall = 0
        ConstructionData.requiredTerrain.water = 0
        ConstructionData.requiredTerrain.tree = 0
        ConstructionData.requiredTerrain.rock = 0
        ConstructionData.requiredTerrain.meadow = 0
        ConstructionData.roadOrientation = 0
        ConstructionData.roadLastUpdate = timeGetMillis()
        ConstructionData.start.gridOffset = 0

        when (type) {
            BuildingType.WHEAT_FARM,
            BuildingType.VEGETABLE_FARM,
            BuildingType.FRUIT_FARM,
            BuildingType.OLIVE_FARM,
            BuildingType.VINES_FARM,
            BuildingType.PIG_FARM,
                -> ConstructionData.requiredTerrain.meadow = 1

            BuildingType.MARBLE_QUARRY,
            BuildingType.IRON_MINE,
                -> ConstructionData.requiredTerrain.rock = 1

            BuildingType.TIMBER_YARD -> ConstructionData.requiredTerrain.tree = 1

            BuildingType.CLAY_PIT -> ConstructionData.requiredTerrain.water = 1

            BuildingType.GATEHOUSE,
            BuildingType.TRIUMPHAL_ARCH,
                -> ConstructionData.roadOrientation = 1

            BuildingType.TOWER -> ConstructionData.requiredTerrain.wall = 1

            BuildingType.MENU_SMALL_TEMPLES ->
                ConstructionData.subType = BuildingType.SMALL_TEMPLE_CERES

            BuildingType.MENU_LARGE_TEMPLES ->
                ConstructionData.subType = BuildingType.LARGE_TEMPLE_CERES

            else -> {}
        }
    }
}

/**
 * Очищает тип строительства (`building_construction_clear_type`) —
 * `construction.h:10`.
 *
 * Точный перенос: `construction.c:330–335` обнуляет превью стоимости, подтип
 * и тип (оба → [BuildingType.NONE]).
 */
fun buildingConstructionClearType() {
    ConstructionData.costPreview = 0
    ConstructionData.subType = BuildingType.NONE
    ConstructionData.type = BuildingType.NONE
}

/**
 * Возвращает тип строительства (`building_construction_type`) —
 * `construction.h:12`.
 *
 * Точный перенос: `construction.c:337–340` возвращает подтип, если он отличен
 * от [BuildingType.NONE] (C `data.sub_type ? ...`), иначе тип.
 *
 * @return Подтип (если задан) или тип строительства
 */
fun buildingConstructionType(): BuildingType {
    return if (ConstructionData.subType != BuildingType.NONE) ConstructionData.subType else ConstructionData.type
}

/**
 * Возвращает превью стоимости (`building_construction_cost`) — `construction.h:14`.
 *
 * Точный перенос: `construction.c:342–345` возвращает
 * [ConstructionData.costPreview].
 *
 * @return Превью стоимости размещения
 */
fun buildingConstructionCost(): Int {
    return ConstructionData.costPreview
}

/**
 * Возвращает размер строительства (`building_construction_size`) —
 * `construction.h:16`.
 *
 * Точный перенос: `construction.c:347–367` — gate: настройка
 * [CONFIG_UI_SHOW_CONSTRUCTION_SIZE] выключена, тип не обновляемый
 * ([buildingConstructionIsUpdatable] = 0), [ConstructionData.inProgress] = 0
 * или тип не [BuildingType.CLEAR_LAND] и превью стоимости = 0 → размер не
 * виден (C не пишет `*x`/`*y` — здесь 0). Иначе размеры
 * `|end.x - start.x| + 1` и `|end.y - start.y| + 1` (абсолютная разница плюс
 * одна клетка).
 *
 * @return Результат: виден ли размер и размеры по X/Y
 */
fun buildingConstructionSize(): ConstructionSizeResult {
    if (configGet(CONFIG_UI_SHOW_CONSTRUCTION_SIZE) == 0 ||
        buildingConstructionIsUpdatable() == 0 || ConstructionData.inProgress == 0 ||
        (ConstructionData.type != BuildingType.CLEAR_LAND && ConstructionData.costPreview == 0)
    ) {
        return ConstructionSizeResult(0, 0, 0)
    }
    var sizeX = ConstructionData.end.x - ConstructionData.start.x
    var sizeY = ConstructionData.end.y - ConstructionData.start.y
    if (sizeX < 0) {
        sizeX = -sizeX
    }
    if (sizeY < 0) {
        sizeY = -sizeY
    }
    sizeX++
    sizeY++
    return ConstructionSizeResult(1, sizeX, sizeY)
}

/**
 * Возвращает флаг активного строительства (`building_construction_in_progress`)
 * — `construction.h:18`.
 *
 * Точный перенос: `construction.c:369–372` возвращает
 * [ConstructionData.inProgress].
 *
 * @return 1, если строительство активно (иначе 0)
 */
fun buildingConstructionInProgress(): Int {
    return ConstructionData.inProgress
}

/**
 * Начинает строительство (`building_construction_start`) — `construction.h:20`.
 *
 * Точный перенос: `construction.c:374–404` записывает `gridOffset` начала,
 * устанавливает начало и конец в `(x, y)` и, если [gameUndoStartBuild] вернул
 * 1 («undo-запись создана»), устанавливает [ConstructionData.inProgress] = 1 и
 * проверяет старт по типу: [BuildingType.ROAD] → расстояния для
 * [RoutedBuildingType.ROAD]; [BuildingType.AQUEDUCT] /
 * [BuildingType.DRAGGABLE_RESERVOIR] → [RoutedBuildingType.AQUEDUCT];
 * [BuildingType.WALL] → [RoutedBuildingType.WALL]; прочие типы — старт без
 * проверки. При неудачной проверке — [buildingConstructionCancel].
 *
 * @param x Координата X клетки начала
 * @param y Координата Y клетки начала
 * @param gridOffset Смещение клетки начала на сетке карты
 */
fun buildingConstructionStart(x: Int, y: Int, gridOffset: Int) {
    ConstructionData.start.gridOffset = gridOffset
    ConstructionData.start.x = x
    ConstructionData.end.x = x
    ConstructionData.start.y = y
    ConstructionData.end.y = y

    if (gameUndoStartBuild(ConstructionData.type) != 0) {
        ConstructionData.inProgress = 1
        var canStart = 1
        when (ConstructionData.type) {
            BuildingType.ROAD -> canStart = mapRoutingCalculateDistancesForBuilding(
                RoutedBuildingType.ROAD, ConstructionData.start.x, ConstructionData.start.y,
            )

            BuildingType.AQUEDUCT,
            BuildingType.DRAGGABLE_RESERVOIR,
                -> canStart = mapRoutingCalculateDistancesForBuilding(
                    RoutedBuildingType.AQUEDUCT, ConstructionData.start.x, ConstructionData.start.y,
                )

            BuildingType.WALL -> canStart = mapRoutingCalculateDistancesForBuilding(
                RoutedBuildingType.WALL, ConstructionData.start.x, ConstructionData.start.y,
            )

            else -> {}
        }
        if (canStart == 0) {
            buildingConstructionCancel()
        }
    }
}

/**
 * Проверяет обновляемость типа (`building_construction_is_updatable`) —
 * `construction.h:22`.
 *
 * Точный перенос: `construction.c:406–421` возвращает 1 для типов
 * [BuildingType.CLEAR_LAND], [BuildingType.ROAD], [BuildingType.AQUEDUCT],
 * [BuildingType.DRAGGABLE_RESERVOIR], [BuildingType.WALL],
 * [BuildingType.PLAZA], [BuildingType.GARDENS],
 * [BuildingType.HOUSE_VACANT_LOT] и 0 для всех прочих.
 *
 * @return 1, если тип обновляемый (превью стоимости пересчитывается при
 *     движении мыши)
 */
fun buildingConstructionIsUpdatable(): Int {
    return when (ConstructionData.type) {
        BuildingType.CLEAR_LAND,
        BuildingType.ROAD,
        BuildingType.AQUEDUCT,
        BuildingType.DRAGGABLE_RESERVOIR,
        BuildingType.WALL,
        BuildingType.PLAZA,
        BuildingType.GARDENS,
        BuildingType.HOUSE_VACANT_LOT,
            -> 1

        else -> 0
    }
}

/**
 * Отменяет строительство (`building_construction_cancel`) — `construction.h:24`.
 *
 * Точный перенос: `construction.c:423–434` очищает флаги «строящееся»/«удаляется»
 * ([mapPropertyClearConstructingAndDeleted]); затем, если
 * [ConstructionData.inProgress] и тип обновляемый
 * ([buildingConstructionIsUpdatable]) — восстанавливает состояние зданий
 * ([gameUndoRestoreBuildingState]) и карту ([gameUndoRestoreMap] с 1) и
 * сбрасывает `inProgress` и превью стоимости; иначе —
 * [buildingConstructionClearType].
 */
fun buildingConstructionCancel() {
    mapPropertyClearConstructingAndDeleted()
    if (ConstructionData.inProgress != 0 && buildingConstructionIsUpdatable() != 0) {
        gameUndoRestoreBuildingState()
        gameUndoRestoreMap(1)
        ConstructionData.inProgress = 0
        ConstructionData.costPreview = 0
    } else {
        buildingConstructionClearType()
    }
}

/**
 * Обновляет предпросмотр размещения (`building_construction_update`) —
 * `construction.h:26`.
 *
 * Точный перенос: `construction.c:436–533` определяет тип (подтип, если не
 * [BuildingType.NONE]), обновляет конец (при ненулевом `gridOffset`) или
 * берёт сохранённый конец; при пустом типе или нехватке денег
 * ([cityFinanceOutOfMoney]) обнуляет превью стоимости и выходит. Иначе —
 * очищает флаги «строящееся»/«удаляется», берёт стоимость типа из модели
 * ([ModelRegistry.modelGetBuilding]) и по типу считает превью стоимости и
 * разметку «строящегося»: расчистка (с сохранением в [lastItemsCleared]),
 * стена/дорога/площадь/сады/дома (стоимость × количество), мосты (стоимость ×
 * длину), акведук (стоимость из результата размещения), резервуар (стоимость
 * из [placeReservoirAndAqueducts] + сброс флага отрисовки), ворота/арка/склад
 * (разметка), форты (легионы < [MAX_LEGIONS], смещения `{3, 4, 4, 3}` /
 * `{-1, -1, 0, 0}`, индекс `cityViewOrientation() / 2`), ипподром (3 × 5
 * клеток), верфь/причал/док (проверка воды), требуемый рельеф (никогда не
 * размечать — комментарий C `construction.c:523`), прочие (разметка по
 * размеру из свойств, кроме сената/казарм/распределительного центра при уже
 * существующих).
 *
 * Странности оригинала (сохранены): побочное присваивание
 * `last_items_cleared = clear_land(...)` в выражении (`construction.c:456`);
 * C-вызовы `map_water_determine_orientation_size2/3(x, y, 1, 0, 0)` с 5
 * параметрами (2 выходных) → Kotlin-вызов с 3 параметрами и проверкой
 * `.failed` (`construction.c:514,518`); в ветке акведука C передаёт
 * `&current_cost` как входной/выходной параметр — при неудаче `*cost` не
 * пишется и остаётся стоимость модели (здесь присваивание только при успехе);
 * в C-ветке «иначе» `grid_offset` перезаписывается сохранённым значением —
 * мёртвое присваивание (дальше по телу не читается).
 *
 * @param x Координата X клетки конца
 * @param y Координата Y клетки конца
 * @param gridOffset Смещение клетки конца на сетке карты (0 — взять сохранённый конец)
 */
fun buildingConstructionUpdate(x: Int, y: Int, gridOffset: Int) {
    val type = if (ConstructionData.subType != BuildingType.NONE) ConstructionData.subType else ConstructionData.type
    var endX = x
    var endY = y
    if (gridOffset != 0) {
        ConstructionData.end.x = x
        ConstructionData.end.y = y
        ConstructionData.end.gridOffset = gridOffset
    } else {
        endX = ConstructionData.end.x
        endY = ConstructionData.end.y
    }
    if (type == BuildingType.NONE || cityFinanceOutOfMoney() != 0) {
        ConstructionData.costPreview = 0
        return
    }
    mapPropertyClearConstructingAndDeleted()
    var currentCost = ModelRegistry.modelGetBuilding(type).cost

    if (type == BuildingType.CLEAR_LAND) {
        // C: побочное присваивание last_items_cleared = clear_land(...) в выражении
        val itemsPlaced = buildingConstructionClearLand(1, ConstructionData.start.x, ConstructionData.start.y, endX, endY)
        lastItemsCleared = itemsPlaced
        if (itemsPlaced >= 0) currentCost *= itemsPlaced
    } else if (type == BuildingType.WALL) {
        val itemsPlaced = buildingConstructionPlaceWall(1, ConstructionData.start.x, ConstructionData.start.y, endX, endY)
        if (itemsPlaced >= 0) currentCost *= itemsPlaced
    } else if (type == BuildingType.ROAD) {
        val itemsPlaced = buildingConstructionPlaceRoad(1, ConstructionData.start.x, ConstructionData.start.y, endX, endY)
        if (itemsPlaced >= 0) currentCost *= itemsPlaced
    } else if (type == BuildingType.PLAZA) {
        val itemsPlaced = placePlaza(ConstructionData.start.x, ConstructionData.start.y, endX, endY)
        if (itemsPlaced >= 0) currentCost *= itemsPlaced
    } else if (type == BuildingType.GARDENS) {
        val itemsPlaced = placeGarden(ConstructionData.start.x, ConstructionData.start.y, endX, endY)
        if (itemsPlaced >= 0) currentCost *= itemsPlaced
    } else if (type == BuildingType.LOW_BRIDGE || type == BuildingType.SHIP_BRIDGE) {
        val length = mapBridgeBuildingLength()
        if (length > 1) currentCost *= length
    } else if (type == BuildingType.AQUEDUCT) {
        // C: current_cost — входной/выходной параметр place_aqueduct; при
        // неудаче *cost не пишется (остаётся стоимость модели)
        val aqueductResult = buildingConstructionPlaceAqueduct(
            ConstructionData.start.x, ConstructionData.start.y, endX, endY,
        )
        if (aqueductResult.success != 0) {
            currentCost = aqueductResult.cost
        }
        mapTilesUpdateAllAqueducts(0)
    } else if (type == BuildingType.DRAGGABLE_RESERVOIR) {
        val info = ReservoirInfo()
        placeReservoirAndAqueducts(1, ConstructionData.start.x, ConstructionData.start.y, endX, endY, info)
        currentCost = info.cost
        mapTilesUpdateAllAqueducts(1)
        ConstructionData.drawAsConstructing = 0
    } else if (type == BuildingType.HOUSE_VACANT_LOT) {
        val itemsPlaced = placeHouses(1, ConstructionData.start.x, ConstructionData.start.y, endX, endY)
        if (itemsPlaced >= 0) currentCost *= itemsPlaced
    } else if (type == BuildingType.GATEHOUSE) {
        markConstruction(endX, endY, 2, TERRAIN_ROAD.inv(), 0)
    } else if (type == BuildingType.TRIUMPHAL_ARCH) {
        markConstruction(endX, endY, 3, TERRAIN_ROAD.inv(), 0)
    } else if (type == BuildingType.WAREHOUSE) {
        markConstruction(endX, endY, 3, TERRAIN_ALL, 0)
    } else if (buildingIsFort(type)) {
        if (formationGetNumLegionsCached() < MAX_LEGIONS) {
            val offsetXs = intArrayOf(3, 4, 4, 3)
            val offsetYs = intArrayOf(-1, -1, 0, 0)
            val orientIndex = cityViewOrientation() / 2
            val xOffset = offsetXs[orientIndex]
            val yOffset = offsetYs[orientIndex]
            if (mapBuildingTilesAreClear(endX, endY, 3, TERRAIN_ALL) != 0 &&
                mapBuildingTilesAreClear(endX + xOffset, endY + yOffset, 4, TERRAIN_ALL) != 0
            ) {
                markConstruction(endX, endY, 3, TERRAIN_ALL, 0)
                markConstruction(endX + xOffset, endY + yOffset, 4, TERRAIN_ALL, 0)
            }
        }
    } else if (type == BuildingType.HIPPODROME) {
        if (mapBuildingTilesAreClear(endX, endY, 5, TERRAIN_ALL) != 0 &&
            mapBuildingTilesAreClear(endX + 5, endY, 5, TERRAIN_ALL) != 0 &&
            mapBuildingTilesAreClear(endX + 10, endY, 5, TERRAIN_ALL) != 0 &&
            cityBuildingsHasHippodrome() == 0
        ) {
            markConstruction(endX, endY, 5, TERRAIN_ALL, 0)
            markConstruction(endX + 5, endY, 5, TERRAIN_ALL, 0)
            markConstruction(endX + 10, endY, 5, TERRAIN_ALL, 0)
        }
    } else if (type == BuildingType.SHIPYARD || type == BuildingType.WHARF) {
        if (mapWaterDetermineOrientationSize2(endX, endY, 1).failed == 0) {
            ConstructionData.drawAsConstructing = 1
        }
    } else if (type == BuildingType.DOCK) {
        if (mapWaterDetermineOrientationSize3(endX, endY, 1).failed == 0) {
            ConstructionData.drawAsConstructing = 1
        }
    } else if (ConstructionData.requiredTerrain.meadow != 0 || ConstructionData.requiredTerrain.rock != 0 ||
        ConstructionData.requiredTerrain.tree != 0 || ConstructionData.requiredTerrain.water != 0 ||
        ConstructionData.requiredTerrain.wall != 0
    ) {
        // never mark as constructing (комментарий C, construction.c:523)
    } else {
        if (!(type == BuildingType.SENATE && cityBuildingsHasSenate() != 0) &&
            !(type == BuildingType.BARRACKS && buildingCountTotal(BuildingType.BARRACKS) > 0) &&
            !(type == BuildingType.DISTRIBUTION_CENTER_UNUSED && cityBuildingsHasDistributionCenter() != 0)
        ) {
            val size = buildingPropertiesForType(type).size
            markConstruction(endX, endY, size, TERRAIN_ALL, 0)
        }
    }
    ConstructionData.costPreview = currentCost
}

/**
 * Размещает здание (`building_construction_place`) — `construction.h:28`.
 *
 * Точный перенос: `construction.c:556–696` сбрасывает превью стоимости и
 * `inProgress`, запоминает начало/конец/тип, вызывает
 * [buildingConstructionWarningReset] и при пустом типе выходит. Проверки:
 * нехватка денег ([cityFinanceOutOfMoney] → [WARNING_OUT_OF_MONEY]), мрамор
 * для больших храмов и оракула ([cityResourceCount] с
 * [ResourceType.MARBLE] < 2 → [WARNING_MARBLE_NEEDED_LARGE_TEMPLE] /
 * [WARNING_MARBLE_NEEDED_ORACLE]), враг рядом ([hasNearbyEnemy] →
 * восстановление по типу + [WARNING_ENEMY_NEARBY]). Размещение по типу:
 * расчистка, стена/дорога, площадь/сады, мосты ([mapBridgeAdd], длина <= 1 →
 * [WARNING_SHORE_NEEDED]), акведук (неудача → [WARNING_CLEAR_LAND_NEEDED]),
 * резервуар (резервуары: [buildingCreate] + [mapBuildingTilesAdd] +
 * [mapAqueductSet]; вода в области 5×5 →
 * [buildingConstructionWarningCheckReservoir]), пустой участок или
 * [buildingConstructionPlaceBuilding]. Постобработка: мрамор
 * ([buildingWarehousesRemoveResource]), цикл подтипа меню храмов,
 * [formationMoveHerdsAway], [cityFinanceProcessConstruction] и
 * [gameUndoFinishBuild] кроме [BuildingType.TRIUMPHAL_ARCH].
 *
 * Странности оригинала (сохранены): баг подтверждения расчистки
 * (`construction.c:601–604`, комментарий в C) — при расчистке с подтверждением
 * (мост/форт) стоимость вычитается из казны до подтверждения и остаётся при
 * ответе «нет»; при результате расчистки < 0 (показан диалог) берётся
 * [lastItemsCleared]; `sub_type++` — арифметика значения enum через
 * [BuildingType.fromValue] (цикл `SMALL_TEMPLE_CERES`..`SMALL_TEMPLE_VENUS`,
 * затем сброс; `LARGE_TEMPLE_CERES`..`LARGE_TEMPLE_VENUS`); для
 * [BuildingType.TRIUMPHAL_ARCH] [gameUndoFinishBuild] не вызывается (арка
 * размечена в [buildingConstructionPlaceBuilding], а не в стеке отмены).
 */
fun buildingConstructionPlace() {
    ConstructionData.costPreview = 0
    ConstructionData.inProgress = 0
    val xStart = ConstructionData.start.x
    val yStart = ConstructionData.start.y
    val xEnd = ConstructionData.end.x
    val yEnd = ConstructionData.end.y
    val type = if (ConstructionData.subType != BuildingType.NONE) ConstructionData.subType else ConstructionData.type
    buildingConstructionWarningReset()
    if (type == BuildingType.NONE) {
        return
    }
    if (cityFinanceOutOfMoney() != 0) {
        mapPropertyClearConstructingAndDeleted()
        cityWarningShow(WARNING_OUT_OF_MONEY)
        return
    }
    if (type.value >= BuildingType.LARGE_TEMPLE_CERES.value && type.value <= BuildingType.LARGE_TEMPLE_VENUS.value &&
        cityResourceCount(ResourceType.MARBLE.value) < 2
    ) {
        mapPropertyClearConstructingAndDeleted()
        cityWarningShow(WARNING_MARBLE_NEEDED_LARGE_TEMPLE)
        return
    }
    if (type == BuildingType.ORACLE && cityResourceCount(ResourceType.MARBLE.value) < 2) {
        mapPropertyClearConstructingAndDeleted()
        cityWarningShow(WARNING_MARBLE_NEEDED_ORACLE)
        return
    }
    if (type != BuildingType.CLEAR_LAND && hasNearbyEnemy(xStart, yStart, xEnd, yEnd) != 0) {
        if (type == BuildingType.WALL || type == BuildingType.ROAD || type == BuildingType.AQUEDUCT) {
            gameUndoRestoreMap(0)
        } else if (type == BuildingType.PLAZA || type == BuildingType.GARDENS) {
            gameUndoRestoreMap(1)
        } else if (type == BuildingType.LOW_BRIDGE || type == BuildingType.SHIP_BRIDGE) {
            mapBridgeResetBuildingLength()
        } else {
            mapPropertyClearConstructingAndDeleted()
        }
        cityWarningShow(WARNING_ENEMY_NEARBY)
        return
    }

    var placementCost = ModelRegistry.modelGetBuilding(type).cost
    if (type == BuildingType.CLEAR_LAND) {
        // BUG in original (keep this behaviour): if confirmation has to be asked
        // (bridge/fort), the previous cost is deducted from treasury and if user
        // chooses 'no', they still pay for removal. If we don't do it this way,
        // the user doesn't pay for the removal at all since we don't come back
        // here when the user says yes. (construction.c:601–604)
        var itemsPlaced = buildingConstructionClearLand(0, xStart, yStart, xEnd, yEnd)
        if (itemsPlaced < 0) {
            itemsPlaced = lastItemsCleared
        }
        placementCost *= itemsPlaced
        mapPropertyClearConstructingAndDeleted()
    } else if (type == BuildingType.WALL) {
        placementCost *= buildingConstructionPlaceWall(0, xStart, yStart, xEnd, yEnd)
    } else if (type == BuildingType.ROAD) {
        placementCost *= buildingConstructionPlaceRoad(0, xStart, yStart, xEnd, yEnd)
    } else if (type == BuildingType.PLAZA) {
        placementCost *= placePlaza(xStart, yStart, xEnd, yEnd)
    } else if (type == BuildingType.GARDENS) {
        placementCost *= placeGarden(xStart, yStart, xEnd, yEnd)
        mapRoutingUpdateLand()
    } else if (type == BuildingType.LOW_BRIDGE) {
        val length = mapBridgeAdd(xEnd, yEnd, 0)
        if (length <= 1) {
            cityWarningShow(WARNING_SHORE_NEEDED)
            return
        }
        placementCost *= length
    } else if (type == BuildingType.SHIP_BRIDGE) {
        val length = mapBridgeAdd(xEnd, yEnd, 1)
        if (length <= 1) {
            cityWarningShow(WARNING_SHORE_NEEDED)
            return
        }
        placementCost *= length
    } else if (type == BuildingType.AQUEDUCT) {
        val aqueductResult = buildingConstructionPlaceAqueduct(xStart, yStart, xEnd, yEnd)
        if (aqueductResult.success == 0) {
            cityWarningShow(WARNING_CLEAR_LAND_NEEDED)
            return
        }
        placementCost = aqueductResult.cost
        mapTilesUpdateAllAqueducts(0)
        mapRoutingUpdateLand()
    } else if (type == BuildingType.DRAGGABLE_RESERVOIR) {
        val info = ReservoirInfo()
        if (placeReservoirAndAqueducts(0, xStart, yStart, xEnd, yEnd, info) == 0) {
            mapPropertyClearConstructingAndDeleted()
            cityWarningShow(WARNING_CLEAR_LAND_NEEDED)
            return
        }
        if (info.placeReservoirAtStart == PLACE_RESERVOIR_YES) {
            val reservoir = buildingCreate(BuildingType.RESERVOIR, xStart - 1, yStart - 1)
            gameUndoAddBuilding(reservoir)
            mapBuildingTilesAdd(
                reservoir.id, xStart - 1, yStart - 1, 3,
                imageGroup(GROUP_BUILDING_RESERVOIR), TERRAIN_BUILDING,
            )
            mapAqueductSet(mapGridOffset(xStart - 1, yStart - 1), 0)
        }
        if (info.placeReservoirAtEnd == PLACE_RESERVOIR_YES) {
            val reservoir = buildingCreate(BuildingType.RESERVOIR, xEnd - 1, yEnd - 1)
            gameUndoAddBuilding(reservoir)
            mapBuildingTilesAdd(
                reservoir.id, xEnd - 1, yEnd - 1, 3,
                imageGroup(GROUP_BUILDING_RESERVOIR), TERRAIN_BUILDING,
            )
            mapAqueductSet(mapGridOffset(xEnd - 1, yEnd - 1), 0)
            if (mapTerrainExistsTileInAreaWithType(xStart - 2, yStart - 2, 5, TERRAIN_WATER) == 0 &&
                info.placeReservoirAtStart == PLACE_RESERVOIR_NO
            ) {
                buildingConstructionWarningCheckReservoir(BuildingType.RESERVOIR)
            }
        }
        placementCost = info.cost
        mapTilesUpdateAllAqueducts(0)
        mapRoutingUpdateLand()
    } else if (type == BuildingType.HOUSE_VACANT_LOT) {
        placementCost *= placeHouses(0, xStart, yStart, xEnd, yEnd)
    } else if (buildingConstructionPlaceBuilding(type, xEnd, yEnd) == 0) {
        return
    }
    if ((type.value >= BuildingType.LARGE_TEMPLE_CERES.value && type.value <= BuildingType.LARGE_TEMPLE_VENUS.value) ||
        type == BuildingType.ORACLE
    ) {
        buildingWarehousesRemoveResource(ResourceType.MARBLE.value, 2)
    }
    if (ConstructionData.type == BuildingType.MENU_SMALL_TEMPLES) {
        // C: data.sub_type++ — арифметика значения enum (60..64 подряд)
        ConstructionData.subType = BuildingType.fromValue(ConstructionData.subType.value + 1)
            ?: ConstructionData.subType
        if (ConstructionData.subType.value > BuildingType.SMALL_TEMPLE_VENUS.value) {
            ConstructionData.subType = BuildingType.SMALL_TEMPLE_CERES
        }
    }
    if (ConstructionData.type == BuildingType.MENU_LARGE_TEMPLES) {
        // C: data.sub_type++ — арифметика значения enum (65..69 подряд)
        ConstructionData.subType = BuildingType.fromValue(ConstructionData.subType.value + 1)
            ?: ConstructionData.subType
        if (ConstructionData.subType.value > BuildingType.LARGE_TEMPLE_VENUS.value) {
            ConstructionData.subType = BuildingType.LARGE_TEMPLE_CERES
        }
    }
    formationMoveHerdsAway(xEnd, yEnd)
    cityFinanceProcessConstruction(placementCost)
    if (type != BuildingType.TRIUMPHAL_ARCH) {
        gameUndoFinishBuild(placementCost)
    }
}

/**
 * Проверяет, можно ли разместить здание на рельефе
 * (`building_construction_can_place_on_terrain`) — `construction.h:30`.
 *
 * Точный перенос: `construction.c:705–734` проверяет требуемый рельеф
 * ([ConstructionData.requiredTerrain], первое установленное поле) и возвращает
 * [CanPlaceOnTerrainResult]: `meadow` → плитка [TERRAIN_MEADOW] в радиусе 3
 * (иначе [WARNING_MEADOW_NEEDED]); `rock` → [TERRAIN_ROCK] в радиусе 2 (иначе
 * [WARNING_ROCK_NEEDED]); `tree` → [TERRAIN_SHRUB] | [TERRAIN_TREE] в радиусе 2
 * (иначе [WARNING_TREE_NEEDED]); `water` → [TERRAIN_WATER] в радиусе 2, count 3
 * (иначе [WARNING_WATER_NEEDED]); `wall` → все плитки в радиусе 2 —
 * [TERRAIN_WALL] (иначе [WARNING_WALL_NEEDED]).
 *
 * Расхождение: C-хелпер `set_warning(int *warning_id, int warning)`
 * (`construction.c:698–703`) пишет через nullable-указатель — инлайнится в
 * [CanPlaceOnTerrainResult] (единственное расхождение).
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @return Результат проверки (можно ли размещать + предупреждение)
 */
fun buildingConstructionCanPlaceOnTerrain(x: Int, y: Int): CanPlaceOnTerrainResult {
    if (ConstructionData.requiredTerrain.meadow != 0) {
        if (mapTerrainExistsTileInRadiusWithType(x, y, 3, 1, TERRAIN_MEADOW) == 0) {
            return CanPlaceOnTerrainResult(0, WARNING_MEADOW_NEEDED)
        }
    } else if (ConstructionData.requiredTerrain.rock != 0) {
        if (mapTerrainExistsTileInRadiusWithType(x, y, 2, 1, TERRAIN_ROCK) == 0) {
            return CanPlaceOnTerrainResult(0, WARNING_ROCK_NEEDED)
        }
    } else if (ConstructionData.requiredTerrain.tree != 0) {
        if (mapTerrainExistsTileInRadiusWithType(x, y, 2, 1, TERRAIN_SHRUB or TERRAIN_TREE) == 0) {
            return CanPlaceOnTerrainResult(0, WARNING_TREE_NEEDED)
        }
    } else if (ConstructionData.requiredTerrain.water != 0) {
        if (mapTerrainExistsTileInRadiusWithType(x, y, 2, 3, TERRAIN_WATER) == 0) {
            return CanPlaceOnTerrainResult(0, WARNING_WATER_NEEDED)
        }
    } else if (ConstructionData.requiredTerrain.wall != 0) {
        if (mapTerrainAllTilesInRadiusAre(x, y, 2, 0, TERRAIN_WALL) == 0) {
            return CanPlaceOnTerrainResult(0, WARNING_WALL_NEEDED)
        }
    }
    return CanPlaceOnTerrainResult(1, 0)
}

/**
 * Обновляет ориентацию дорог (`building_construction_update_road_orientation`)
 * — `construction.h:32`.
 *
 * Точный перенос: `construction.c:736–744` при ориентации дорог > 0 и разнице
 * времени с последнего обновления > 1500 мс ([timeGetMillis] −
 * [ConstructionData.roadLastUpdate]) обновляет время и переключает ориентацию
 * (1 → 2, иначе → 1).
 */
fun buildingConstructionUpdateRoadOrientation() {
    if (ConstructionData.roadOrientation > 0) {
        if (timeGetMillis() - ConstructionData.roadLastUpdate > 1500) {
            ConstructionData.roadLastUpdate = timeGetMillis()
            ConstructionData.roadOrientation = if (ConstructionData.roadOrientation == 1) 2 else 1
        }
    }
}

/**
 * Возвращает ориентацию дорог (`building_construction_road_orientation`) —
 * `construction.h:33`.
 *
 * Точный перенос: `construction.c:746–749` возвращает
 * [ConstructionData.roadOrientation].
 *
 * @return Ориентация дорог (0 — нет, 1/2 — переключение с периодом 1500 мс)
 */
fun buildingConstructionRoadOrientation(): Int {
    return ConstructionData.roadOrientation
}

/**
 * Записывает позицию вида (`building_construction_record_view_position`) —
 * `construction.h:35`.
 *
 * Точный перенос: `construction.c:751–757` сохраняет смещения вида
 * (`viewX`/`viewY`), только если `gridOffset` совпадает с `gridOffset` клетки
 * начала ([ConstructionData.start.gridOffset]).
 *
 * @param viewX Смещение X вида
 * @param viewY Смещение Y вида
 * @param gridOffset Смещение клетки на сетке карты
 */
fun buildingConstructionRecordViewPosition(viewX: Int, viewY: Int, gridOffset: Int) {
    if (gridOffset == ConstructionData.start.gridOffset) {
        ConstructionData.startOffsetXView = viewX
        ConstructionData.startOffsetYView = viewY
    }
}

/**
 * Возвращает позицию вида (`building_construction_get_view_position`) —
 * `construction.h:36`.
 *
 * Точный перенос: `construction.c:759–763` пишет сохранённые смещения вида в
 * выходные параметры `int *view_x, *view_y` → [ViewPositionResult].
 *
 * @return Сохранённые смещения X/Y вида
 */
fun buildingConstructionGetViewPosition(): ViewPositionResult {
    return ViewPositionResult(ConstructionData.startOffsetXView, ConstructionData.startOffsetYView)
}

/**
 * Возвращает `gridOffset` клетки начала (`building_construction_get_start_grid_offset`)
 * — `construction.h:37`.
 *
 * Точный перенос: `construction.c:765–768` возвращает
 * [ConstructionData.start.gridOffset].
 *
 * @return Смещение клетки начала на сетке карты
 */
fun buildingConstructionGetStartGridOffset(): Int {
    return ConstructionData.start.gridOffset
}

/**
 * Сбрасывает флаг отрисовки «строящегося» (`building_construction_reset_draw_as_constructing`)
 * — `construction.h:39`.
 *
 * Точный перенос: `construction.c:770–773` обнуляет
 * [ConstructionData.drawAsConstructing].
 */
fun buildingConstructionResetDrawAsConstructing() {
    ConstructionData.drawAsConstructing = 0
}

/**
 * Возвращает флаг отрисовки «строящегося» (`building_construction_draw_as_constructing`)
 * — `construction.h:40`.
 *
 * Точный перенос: `construction.c:775–778` возвращает
 * [ConstructionData.drawAsConstructing].
 *
 * @return 1, если есть разметка «строящегося» (иначе 0)
 */
fun buildingConstructionDrawAsConstructing(): Int {
    return ConstructionData.drawAsConstructing
}
