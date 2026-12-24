package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.core.DirectionType
import com.bsl90.exp.julius.core.calcGeneralDirection
import com.bsl90.exp.julius.game.gameUndoRestoreMap
import com.bsl90.exp.julius.graphics.windowInvalidate
import com.bsl90.exp.julius.map.RoutedBuildingType
import com.bsl90.exp.julius.map.TERRAIN_ACCESS_RAMP
import com.bsl90.exp.julius.map.TERRAIN_AQUEDUCT
import com.bsl90.exp.julius.map.TERRAIN_BUILDING
import com.bsl90.exp.julius.map.TERRAIN_ELEVATION
import com.bsl90.exp.julius.map.TERRAIN_GARDEN
import com.bsl90.exp.julius.map.TERRAIN_NOT_CLEAR
import com.bsl90.exp.julius.map.TERRAIN_ROAD
import com.bsl90.exp.julius.map.TERRAIN_ROCK
import com.bsl90.exp.julius.map.TERRAIN_RUBBLE
import com.bsl90.exp.julius.map.TERRAIN_SHRUB
import com.bsl90.exp.julius.map.TERRAIN_TREE
import com.bsl90.exp.julius.map.TERRAIN_WALL
import com.bsl90.exp.julius.map.TERRAIN_WATER
import com.bsl90.exp.julius.map.mapBuildingTilesAddAqueduct
import com.bsl90.exp.julius.map.mapGridDirectionDelta
import com.bsl90.exp.julius.map.mapGridOffset
import com.bsl90.exp.julius.map.mapGridOffsetToX
import com.bsl90.exp.julius.map.mapGridOffsetToY
import com.bsl90.exp.julius.map.mapPropertyIsPlazaOrEarthquake
import com.bsl90.exp.julius.map.mapRoutingCalculateDistancesForBuilding
import com.bsl90.exp.julius.map.mapRoutingDistance
import com.bsl90.exp.julius.map.mapRoutingUpdateLand
import com.bsl90.exp.julius.map.mapRoutingUpdateWalls
import com.bsl90.exp.julius.map.mapTerrainIs
import com.bsl90.exp.julius.map.mapTilesSetRoad
import com.bsl90.exp.julius.map.mapTilesSetWall

/**
 * Размещение по маршруту — порт `building/construction_routed.c`
 * (+ `building/construction_routed.h`).
 *
 * Один C-модуль — один Kotlin-файл: кладёт дороги, стены и акведуки вдоль
 * рассчитанного маршрута — обратная маршрутизация от конца маршрута к началу
 * по убыванию расстояний маршрутизации ([placeRoutedBuilding], guard-счётчик
 * 400 итераций), по пути выставляя рельеф по типу и считая размещённые
 * элементы. Вызывается из `building/construction.c` (инструменты ROAD/WALL/
 * AQUEDUCT/DRAGGABLE_RESERVOIR) и `editor/tool.c` (редактор) — ещё не
 * портированы.
 *
 * Странности оригинала (сохранены как есть):
 * - [buildingConstructionPlaceWall] НЕ вызывает
 *   [mapRoutingCalculateDistancesForBuilding] — расстояния стен
 *   предварительно рассчитаны `building_construction_start`
 *   (`construction.c:394`); `place_road`/`place_aqueduct` пересчитывают
 *   идемпотентно;
 * - [buildingConstructionPlaceAqueduct] игнорирует возврат
 *   [placeRoutedBuilding] — `cost` считается от `numItems` даже при неудаче
 *   (`numItems` всегда инициализирован 0 в хелпере);
 * - [buildingConstructionPlaceAqueductForReservoir] — тонкая обёртка: без
 *   `gameUndoRestoreMap`, без проверок рельефа, тип выбирается по
 *   `measureOnly`;
 * - [DIRECTION_INDICES] — 8 строк, 4 уникальных (пары дублируются);
 * - C-`switch` с `default:`, падающим в `ROUTED_BUILDING_ROAD`, при 4 членах
 *   enum недостижим — заменён исчерпывающим `when`;
 * - `xEnd`/`yEnd` мутируются в цикле (обратная маршрутизация) → локальные
 *   `var`;
 * - `startOffset`/`endOffset` в [buildingConstructionPlaceRoad] /
 *   [buildingConstructionPlaceWall] используются только для проверок рельефа;
 * - обновление при применении: road — [mapRoutingUpdateLand] +
 *   [windowInvalidate]; wall — плюс [mapRoutingUpdateWalls]; aqueduct —
 *   ничего (обновляет вызывающий код).
 */

/**
 * Результат размещения по маршруту (`place_routed_building`).
 *
 * В C функция возвращает `int` (успех 0/1), а число размещённых элементов
 * пишет через выходной параметр `int *items`; здесь оба выхода объединены в
 * data class (прецедент: [CanPlaceOnTerrainResult] в `Construction.kt`).
 *
 * @property success Успех (1 — успех, 0 — неудача)
 * @property items Число размещённых элементов (при неудаче — частично
 *   накопленное)
 */
data class PlaceRoutedBuildingResult(val success: Int, val items: Int)

/**
 * Результат размещения акведука (`building_construction_place_aqueduct`).
 *
 * В C функция возвращает `int` (успех 0/1), а стоимость пишет через выходной
 * параметр `int *cost`; здесь оба выхода объединены в data class.
 *
 * @property success Успех (1 — успех, 0 — неудача)
 * @property cost Стоимость: стоимость элемента × число размещённых элементов
 */
data class PlaceAqueductResult(val success: Int, val cost: Int)

/**
 * Индексы направлений обратного шага (`direction_indices` из
 * `construction_routed.c:18–27`).
 *
 * 8 строк по 4 индекса; 4 уникальных — пары дублируются (сохранены как в C).
 * Индексация по [DirectionType.value] — диапазон 0..7 гарантирован ранним
 * возвратом при `DIR_8_NONE`.
 */
private val DIRECTION_INDICES = arrayOf(
    intArrayOf(0, 2, 6, 4),
    intArrayOf(0, 2, 6, 4),
    intArrayOf(2, 4, 0, 6),
    intArrayOf(2, 4, 0, 6),
    intArrayOf(4, 6, 2, 0),
    intArrayOf(4, 6, 2, 0),
    intArrayOf(6, 0, 4, 2),
    intArrayOf(6, 0, 4, 2),
)

/**
 * Размещает элементы типа [type] вдоль рассчитанного маршрута
 * (`place_routed_building`) — обратная маршрутизация от конца маршрута к
 * началу по убыванию расстояний маршрутизации.
 *
 * Построчный перенос `construction_routed.c:16–76`. Каждая итерация:
 * guard-счётчик (400 итераций — защита от циклов в маршрутизации), проверка
 * расстояния, размещение элемента по типу, затем шаг к первой из 4 соседних
 * клеток с меньшей дистанцией; при достижении начала — успех.
 *
 * Странности оригинала:
 * - guard: C `++guard >= 400` — инкремент до проверки;
 * - C-`switch` с `default:`, падающим в `ROUTED_BUILDING_ROAD`, при 4 членах
 *   enum недостижим — исчерпывающий `when`;
 * - `xEnd`/`yEnd` мутируются в цикле (C мутирует `x_end`/`y_end`) → локальные
 *   `var`;
 * - выходной параметр `int *items` → [PlaceRoutedBuildingResult.items].
 *
 * @param xStart Координата X начала маршрута
 * @param yStart Координата Y начала маршрута
 * @param xEnd Координата X конца маршрута
 * @param yEnd Координата Y конца маршрута
 * @param type Тип размещаемого элемента
 * @return Результат размещения (успех 0/1 + число элементов)
 */
private fun placeRoutedBuilding(
    xStart: Int,
    yStart: Int,
    xEnd: Int,
    yEnd: Int,
    type: RoutedBuildingType,
): PlaceRoutedBuildingResult {
    var items = 0
    var gridOffset = mapGridOffset(xEnd, yEnd)
    var guard = 0
    // C мутирует x_end/y_end в цикле (обратная маршрутизация) → локальные var
    var xEnd = xEnd
    var yEnd = yEnd
    // reverse routing
    while (true) {
        guard++
        if (guard >= 400) {
            return PlaceRoutedBuildingResult(0, items)
        }
        val distance = mapRoutingDistance(gridOffset)
        if (distance <= 0) {
            return PlaceRoutedBuildingResult(0, items)
        }
        when (type) {
            RoutedBuildingType.ROAD -> items += mapTilesSetRoad(xEnd, yEnd)
            RoutedBuildingType.WALL -> items += mapTilesSetWall(xEnd, yEnd)
            RoutedBuildingType.AQUEDUCT -> items += mapBuildingTilesAddAqueduct(xEnd, yEnd)
            RoutedBuildingType.AQUEDUCT_WITHOUT_GRAPHIC -> items += 1
        }
        val direction = calcGeneralDirection(xEnd, yEnd, xStart, yStart)
        if (direction == DirectionType.DIR_8_NONE) {
            return PlaceRoutedBuildingResult(1, items) // destination reached
        }
        var routed = false
        for (i in 0 until 4) {
            val index = DIRECTION_INDICES[direction.value][i]
            val newGridOffset = gridOffset + mapGridDirectionDelta(index)
            val newDist = mapRoutingDistance(newGridOffset)
            if (newDist > 0 && newDist < distance) {
                gridOffset = newGridOffset
                xEnd = mapGridOffsetToX(gridOffset)
                yEnd = mapGridOffsetToY(gridOffset)
                routed = true
                break
            }
        }
        if (!routed) {
            return PlaceRoutedBuildingResult(0, items)
        }
    }
}

/**
 * Размещает дорогу вдоль маршрута (`building_construction_place_road`).
 *
 * Построчный перенос `construction_routed.c:78–104`: восстановление undo
 * карты, проверка запрещённого рельефа на обоих концах, расчёт
 * маршрутизации дороги и размещение через [placeRoutedBuilding]. При
 * коротком замыкании `&&` (расчёт не удался) хелпер не вызывается и
 * `itemsPlaced` остаётся 0; при неудаче хелпера возвращается частично
 * накопленное значение. При применении (`measureOnly == 0`) и успехе —
 * обновление land-маршрутизации и инвалидация окна.
 *
 * @param measureOnly Только измерение (1 — предпросмотр, 0 — применение)
 * @param xStart Координата X начала маршрута
 * @param yStart Координата Y начала маршрута
 * @param xEnd Координата X конца маршрута
 * @param yEnd Координата Y конца маршрута
 * @return Число размещённых тайлов (при неудаче хелпера — частично
 *   накопленное)
 */
fun buildingConstructionPlaceRoad(measureOnly: Int, xStart: Int, yStart: Int, xEnd: Int, yEnd: Int): Int {
    gameUndoRestoreMap(0)

    val startOffset = mapGridOffset(xStart, yStart)
    val endOffset = mapGridOffset(xEnd, yEnd)
    val forbiddenTerrainMask =
        TERRAIN_TREE or TERRAIN_ROCK or TERRAIN_WATER or
        TERRAIN_SHRUB or TERRAIN_GARDEN or TERRAIN_ELEVATION or
        TERRAIN_RUBBLE or TERRAIN_BUILDING or TERRAIN_WALL
    if (mapTerrainIs(startOffset, forbiddenTerrainMask) != 0) {
        return 0
    }
    if (mapTerrainIs(endOffset, forbiddenTerrainMask) != 0) {
        return 0
    }

    var itemsPlaced = 0
    if (mapRoutingCalculateDistancesForBuilding(RoutedBuildingType.ROAD, xStart, yStart) != 0) {
        val result = placeRoutedBuilding(xStart, yStart, xEnd, yEnd, RoutedBuildingType.ROAD)
        itemsPlaced = result.items
        if (result.success != 0) {
            if (measureOnly == 0) {
                mapRoutingUpdateLand()
                windowInvalidate()
            }
        }
    }
    return itemsPlaced
}

/**
 * Размещает стену вдоль маршрута (`building_construction_place_wall`).
 *
 * Построчный перенос `construction_routed.c:106–131`: аналог
 * [buildingConstructionPlaceRoad] с маской запрещённого рельефа, включающей
 * `TERRAIN_ROAD`/`TERRAIN_AQUEDUCT`/`TERRAIN_ACCESS_RAMP`, но БЕЗ вызова
 * [mapRoutingCalculateDistancesForBuilding] — расстояния стен
 * предварительно рассчитаны `building_construction_start`
 * (`construction.c:394`). При применении (`measureOnly == 0`) и успехе —
 * обновление land/walls-маршрутизации и инвалидация окна.
 *
 * @param measureOnly Только измерение (1 — предпросмотр, 0 — применение)
 * @param xStart Координата X начала маршрута
 * @param yStart Координата Y начала маршрута
 * @param xEnd Координата X конца маршрута
 * @param yEnd Координата Y конца маршрута
 * @return Число размещённых тайлов (при неудаче хелпера — частично
 *   накопленное)
 */
fun buildingConstructionPlaceWall(measureOnly: Int, xStart: Int, yStart: Int, xEnd: Int, yEnd: Int): Int {
    gameUndoRestoreMap(0)

    val startOffset = mapGridOffset(xStart, yStart)
    val endOffset = mapGridOffset(xEnd, yEnd)
    val forbiddenTerrainMask =
        TERRAIN_TREE or TERRAIN_ROCK or TERRAIN_WATER or TERRAIN_BUILDING or
        TERRAIN_SHRUB or TERRAIN_ROAD or TERRAIN_GARDEN or TERRAIN_ELEVATION or
        TERRAIN_RUBBLE or TERRAIN_AQUEDUCT or TERRAIN_ACCESS_RAMP
    if (mapTerrainIs(startOffset, forbiddenTerrainMask) != 0) {
        return 0
    }
    if (mapTerrainIs(endOffset, forbiddenTerrainMask) != 0) {
        return 0
    }
    var itemsPlaced = 0
    val result = placeRoutedBuilding(xStart, yStart, xEnd, yEnd, RoutedBuildingType.WALL)
    itemsPlaced = result.items
    if (result.success != 0) {
        if (measureOnly == 0) {
            mapRoutingUpdateLand()
            mapRoutingUpdateWalls()
            windowInvalidate()
        }
    }
    return itemsPlaced
}

/**
 * Размещает акведук вдоль маршрута (`building_construction_place_aqueduct`).
 *
 * Построчный перенос `construction_routed.c:133–166`: стоимость элемента
 * берётся из модели ([ModelRegistry.modelGetBuilding] → [ModelBuilding.cost]);
 * блокировка конца — `TERRAIN_ROAD` с `mapPropertyIsPlazaOrEarthquake` != 0
 * ИЛИ `TERRAIN_NOT_CLEAR` (проверка `else if` — road и not_clear
 * взаимоисключающие) на обоих концах; затем расчёт маршрутизации акведука и
 * размещение через [placeRoutedBuilding].
 *
 * Странность оригинала: возврат [placeRoutedBuilding] игнорируется — `cost`
 * считается от `numItems` даже при неудаче (`numItems` всегда инициализирован
 * 0 в хелпере); выходной параметр `int *cost` → [PlaceAqueductResult.cost].
 *
 * @param xStart Координата X начала маршрута
 * @param yStart Координата Y начала маршрута
 * @param xEnd Координата X конца маршрута
 * @param yEnd Координата Y конца маршрута
 * @return Результат размещения (успех 0/1 + стоимость)
 */
fun buildingConstructionPlaceAqueduct(xStart: Int, yStart: Int, xEnd: Int, yEnd: Int): PlaceAqueductResult {
    gameUndoRestoreMap(0)

    val itemCost = ModelRegistry.modelGetBuilding(BuildingType.AQUEDUCT).cost
    var blocked = false
    var gridOffset = mapGridOffset(xStart, yStart)
    if (mapTerrainIs(gridOffset, TERRAIN_ROAD) != 0) {
        if (mapPropertyIsPlazaOrEarthquake(gridOffset) != 0) {
            blocked = true
        }
    } else if (mapTerrainIs(gridOffset, TERRAIN_NOT_CLEAR) != 0) {
        blocked = true
    }
    gridOffset = mapGridOffset(xEnd, yEnd)
    if (mapTerrainIs(gridOffset, TERRAIN_ROAD) != 0) {
        if (mapPropertyIsPlazaOrEarthquake(gridOffset) != 0) {
            blocked = true
        }
    } else if (mapTerrainIs(gridOffset, TERRAIN_NOT_CLEAR) != 0) {
        blocked = true
    }
    if (blocked) {
        return PlaceAqueductResult(0, 0)
    }
    if (mapRoutingCalculateDistancesForBuilding(RoutedBuildingType.AQUEDUCT, xStart, yStart) == 0) {
        return PlaceAqueductResult(0, 0)
    }
    val result = placeRoutedBuilding(xStart, yStart, xEnd, yEnd, RoutedBuildingType.AQUEDUCT)
    // C игнорирует возврат place_routed_building — cost считается от num_items
    // даже при неудаче (num_items всегда инициализирован 0 в хелпере)
    return PlaceAqueductResult(1, itemCost * result.items)
}

/**
 * Размещает акведук для водохранилища
 * (`building_construction_place_aqueduct_for_reservoir`).
 *
 * Построчный перенос `construction_routed.c:168–173`: тонкая обёртка над
 * [placeRoutedBuilding] — тип выбирается по [measureOnly] (1 →
 * [RoutedBuildingType.AQUEDUCT_WITHOUT_GRAPHIC], иначе
 * [RoutedBuildingType.AQUEDUCT]); без восстановления undo и без проверок
 * рельефа.
 *
 * @param measureOnly Только измерение (1 — предпросмотр без графики, 0 — применение)
 * @param xStart Координата X начала маршрута
 * @param yStart Координата Y начала маршрута
 * @param xEnd Координата X конца маршрута
 * @param yEnd Координата Y конца маршрута
 * @return Результат размещения (успех 0/1 + число элементов)
 */
fun buildingConstructionPlaceAqueductForReservoir(
    measureOnly: Int,
    xStart: Int,
    yStart: Int,
    xEnd: Int,
    yEnd: Int,
): PlaceRoutedBuildingResult {
    val type = if (measureOnly != 0) {
        RoutedBuildingType.AQUEDUCT_WITHOUT_GRAPHIC
    } else {
        RoutedBuildingType.AQUEDUCT
    }
    return placeRoutedBuilding(xStart, yStart, xEnd, yEnd, type)
}