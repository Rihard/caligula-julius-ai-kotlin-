package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.city.WARNING_PEOPLE_ON_BRIDGE
import com.bsl90.exp.julius.city.cityWarningShow
import com.bsl90.exp.julius.core.CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE
import com.bsl90.exp.julius.core.configGet
import com.bsl90.exp.julius.figuretype.figureCreateHomeless
import com.bsl90.exp.julius.game.gameUndoAddBuilding
import com.bsl90.exp.julius.game.gameUndoDisable
import com.bsl90.exp.julius.game.gameUndoRestoreBuildingState
import com.bsl90.exp.julius.game.gameUndoRestoreMap
import com.bsl90.exp.julius.graphics.windowInvalidate
import com.bsl90.exp.julius.map.TERRAIN_AQUEDUCT
import com.bsl90.exp.julius.map.TERRAIN_BUILDING
import com.bsl90.exp.julius.map.TERRAIN_CLEARABLE
import com.bsl90.exp.julius.map.TERRAIN_ELEVATION
import com.bsl90.exp.julius.map.TERRAIN_NOT_CLEAR
import com.bsl90.exp.julius.map.TERRAIN_ROAD
import com.bsl90.exp.julius.map.TERRAIN_ROCK
import com.bsl90.exp.julius.map.TERRAIN_WATER
import com.bsl90.exp.julius.map.mapAqueductRemove
import com.bsl90.exp.julius.map.mapBridgeCountFigures
import com.bsl90.exp.julius.map.mapBridgeRemove
import com.bsl90.exp.julius.map.mapBuildingAt
import com.bsl90.exp.julius.map.mapBuildingTilesMarkDeleting
import com.bsl90.exp.julius.map.mapGridOffset
import com.bsl90.exp.julius.map.mapGridStartEndToArea
import com.bsl90.exp.julius.map.mapIsBridge
import com.bsl90.exp.julius.map.mapPropertyClearPlazaOrEarthquake
import com.bsl90.exp.julius.map.mapPropertyIsDeleted
import com.bsl90.exp.julius.map.mapRoutingUpdateLand
import com.bsl90.exp.julius.map.mapRoutingUpdateWalls
import com.bsl90.exp.julius.map.mapRoutingUpdateWater
import com.bsl90.exp.julius.map.mapTerrainIs
import com.bsl90.exp.julius.map.mapTerrainRemove
import com.bsl90.exp.julius.map.mapTilesUpdateAllGardens
import com.bsl90.exp.julius.map.mapTilesUpdateAllPlazas
import com.bsl90.exp.julius.map.mapTilesUpdateAreaRoads
import com.bsl90.exp.julius.map.mapTilesUpdateAreaWalls
import com.bsl90.exp.julius.map.mapTilesUpdateRegionAqueducts
import com.bsl90.exp.julius.map.mapTilesUpdateRegionEmptyLand
import com.bsl90.exp.julius.map.mapTilesUpdateRegionMeadow
import com.bsl90.exp.julius.map.mapTilesUpdateRegionRubble
import com.bsl90.exp.julius.window.POPUP_DIALOG_DELETE_BRIDGE
import com.bsl90.exp.julius.window.POPUP_DIALOG_DELETE_FORT
import com.bsl90.exp.julius.window.windowPopupDialogShow

/**
 * Очистка земли — порт `building/construction_clear.c` (+ `construction_clear.h`).
 *
 * Инструмент «расчистить местность»: удаляет на прямоугольном участке
 * здания (с подтверждением для фортов), акведуки, мосты (с подтверждением,
 * если на мосту есть люди) и uncleared-рельеф, после чего обновляет тайловые
 * регионы и маршрутизацию. Вызывается из инструмента очистки земли
 * `building/construction.c` (`measure_only` для предпросмотра при drag,
 * 0 для применения).
 *
 * Порядок объявлений — как в C-файле: статическая структура `confirm` →
 * [ConfirmState], хелперы (`static` → `private`), публичная функция.
 */

/**
 * Состояние подтверждений удаления — C-структура `confirm`
 * (`construction_clear.c:20–27`): координаты области и флаги подтверждений
 * фортов и мостов.
 *
 * Mutable-состояние уровня файла, как C-`static struct`: живёт между вызовами,
 * колбэки диалогов читают координаты, записанные публичной функцией.
 */
private object ConfirmState {
    /** int x_start — координата X начала области. */
    var xStart = 0

    /** int y_start — координата Y начала области. */
    var yStart = 0

    /** int x_end — координата X конца области. */
    var xEnd = 0

    /** int y_end — координата Y конца области. */
    var yEnd = 0

    /** int bridge_confirmed — подтверждение удаления моста: 0 не спрашивали, 1 подтверждено, -1 отклонено. */
    var bridgeConfirmed = 0

    /** int fort_confirmed — подтверждение удаления форта: 0 не спрашивали, 1 подтверждено, -1 отклонено. */
    var fortConfirmed = 0
}

/**
 * Возвращает главное удаляемое здание клетки (`get_deletable_building`).
 *
 * Точный перенос: `map_building_at` → 0 → `null`; иначе главное здание
 * (`building_main(building_get(id))`); неразрешаемые типы (`BURNING_RUIN`,
 * `NATIVE_CROPS`, `NATIVE_HUT`, `NATIVE_MEETING`) → `null`; уже удалённое
 * (`state == DELETED_BY_PLAYER` или `is_deleted`) → `null`.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @return Главное удаляемое здание или `null`
 */
private fun getDeletableBuilding(gridOffset: Int): Building? {
    val buildingId = mapBuildingAt(gridOffset)
    if (buildingId == 0) {
        return null
    }
    val b = buildingMain(buildingGet(buildingId))
    if (b.type == BuildingType.BURNING_RUIN || b.type == BuildingType.NATIVE_CROPS ||
        b.type == BuildingType.NATIVE_HUT || b.type == BuildingType.NATIVE_MEETING) {
        return null
    }
    if (b.state == BuildingState.DELETED_BY_PLAYER.value || b.isDeleted != 0) {
        return null
    }
    return b
}

/**
 * Внутренняя очистка с подтверждением (`clear_land_confirmed`).
 *
 * Точный перенос: восстанавливает состояние undo, нормализует область
 * ([mapGridStartEndToArea]), проходит по всем клеткам области и удаляет
 * здания, акведуки, мосты и uncleared-рельеф, затем обновляет тайловые
 * регионы и маршрутизацию.
 *
 * Странности оригинала, сохранённые при переносе:
 * - ветка `measure_only && visual_feedback_on_delete`: вода пропускается
 *   (`continue`) с комментарием C «keep the "bridge is free" bug from C3» —
 *   при измерении мост над водой не считается занятым;
 * - [gameUndoDisable] вызывается только при `fort_confirmed == 1`
 *   (принятый форт), но не при `-1` (отклонённый);
 * - обход `prevPartBuildingId`: проверка `<= 0` **до** `building_get`;
 *   обход `buildingNext`: проверка `id <= 0` **после** — асимметрия
 *   оригинала сохранена;
 * - [figureCreateHomeless] вызывается **до** `housePopulation = 0`;
 * - [mapTilesUpdateRegionAqueducts] — расширенная область ±3 (остальные
 *   регионы — точная);
 * - радиус = `max(xMax - xMin, yMax - yMin) + 3` (по большей стороне);
 * - блок обновления регионов выполняется при `!measure_only ||
 *   !visual_feedback_on_delete` — пропускается только когда BOTH «измерение»
 *   и «визуальная обратная связь».
 *
 * @param measureOnly Только измерение (без удаления)
 * @param xStart Координата X начала области
 * @param yStart Координата Y начала области
 * @param xEnd Координата X конца области
 * @param yEnd Координата Y конца области
 * @return Число очищенных элементов (`items_placed`)
 */
private fun clearLandConfirmed(measureOnly: Int, xStart: Int, yStart: Int, xEnd: Int, yEnd: Int): Int {
    var itemsPlaced = 0
    gameUndoRestoreBuildingState()
    gameUndoRestoreMap(0)

    val area = mapGridStartEndToArea(xStart, yStart, xEnd, yEnd)
    val xMin = area.xMin
    val yMin = area.yMin
    val xMax = area.xMax
    val yMax = area.yMax

    val visualFeedbackOnDelete = configGet(CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE)

    for (y in yMin..yMax) {
        for (x in xMin..xMax) {
            val gridOffset = mapGridOffset(x, y)
            if (measureOnly != 0 && visualFeedbackOnDelete != 0) {
                val b = getDeletableBuilding(gridOffset)
                if (mapPropertyIsDeleted(gridOffset) != 0 || (b != null && mapPropertyIsDeleted(b.gridOffset) != 0)) {
                    continue
                }
                mapBuildingTilesMarkDeleting(gridOffset)
                if (mapTerrainIs(gridOffset, TERRAIN_BUILDING) != 0) {
                    if (b != null) {
                        itemsPlaced++
                    }
                } else if (mapTerrainIs(gridOffset, TERRAIN_ROCK or TERRAIN_ELEVATION) != 0) {
                    continue
                } else if (mapTerrainIs(gridOffset, TERRAIN_WATER) != 0) { // keep the "bridge is free" bug from C3
                    continue
                } else if (mapTerrainIs(gridOffset, TERRAIN_AQUEDUCT) != 0 ||
                    mapTerrainIs(gridOffset, TERRAIN_NOT_CLEAR) != 0) {
                    itemsPlaced++
                }
                continue
            }
            if (mapTerrainIs(gridOffset, TERRAIN_ROCK or TERRAIN_ELEVATION) != 0) {
                continue
            }
            if (mapTerrainIs(gridOffset, TERRAIN_BUILDING) != 0) {
                val b = getDeletableBuilding(gridOffset)
                if (b == null) {
                    continue
                }
                if (b.type == BuildingType.FORT_GROUND || b.type == BuildingType.FORT) {
                    if (measureOnly == 0 && ConfirmState.fortConfirmed != 1) {
                        continue
                    }
                    if (measureOnly == 0 && ConfirmState.fortConfirmed == 1) {
                        gameUndoDisable()
                    }
                }
                if (b.houseSize != 0 && b.housePopulation != 0 && measureOnly == 0) {
                    figureCreateHomeless(b.x, b.y, b.housePopulation)
                    b.housePopulation = 0
                }
                if (b.state != BuildingState.DELETED_BY_PLAYER.value) {
                    itemsPlaced++
                    gameUndoAddBuilding(b)
                }
                b.state = BuildingState.DELETED_BY_PLAYER.value
                b.isDeleted = 1
                var space: Building = b
                for (i in 0 until 9) {
                    if (space.prevPartBuildingId <= 0) {
                        break
                    }
                    space = buildingGet(space.prevPartBuildingId)
                    gameUndoAddBuilding(space)
                    space.state = BuildingState.DELETED_BY_PLAYER.value
                }
                space = b
                for (i in 0 until 9) {
                    space = buildingNext(space)
                    if (space.id <= 0) {
                        break
                    }
                    gameUndoAddBuilding(space)
                    space.state = BuildingState.DELETED_BY_PLAYER.value
                }
            } else if (mapTerrainIs(gridOffset, TERRAIN_AQUEDUCT) != 0) {
                mapTerrainRemove(gridOffset, TERRAIN_CLEARABLE)
                itemsPlaced++
                mapAqueductRemove(gridOffset)
            } else if (mapTerrainIs(gridOffset, TERRAIN_WATER) != 0) {
                if (measureOnly == 0 && mapBridgeCountFigures(gridOffset) > 0) {
                    cityWarningShow(WARNING_PEOPLE_ON_BRIDGE)
                } else if (ConfirmState.bridgeConfirmed == 1) {
                    mapBridgeRemove(gridOffset, measureOnly)
                    itemsPlaced++
                }
            } else if (mapTerrainIs(gridOffset, TERRAIN_NOT_CLEAR) != 0) {
                if (mapTerrainIs(gridOffset, TERRAIN_ROAD) != 0) {
                    mapPropertyClearPlazaOrEarthquake(gridOffset)
                }
                mapTerrainRemove(gridOffset, TERRAIN_CLEARABLE)
                itemsPlaced++
            }
        }
    }
    if (measureOnly == 0 || visualFeedbackOnDelete == 0) {
        val radius: Int
        if (xMax - xMin <= yMax - yMin) {
            radius = yMax - yMin + 3
        } else {
            radius = xMax - xMin + 3
        }
        mapTilesUpdateRegionEmptyLand(xMin, yMin, xMax, yMax)
        mapTilesUpdateRegionMeadow(xMin, yMin, xMax, yMax)
        mapTilesUpdateRegionRubble(xMin, yMin, xMax, yMax)
        mapTilesUpdateAllGardens()
        mapTilesUpdateAreaRoads(xMin, yMin, radius)
        mapTilesUpdateAllPlazas()
        mapTilesUpdateAreaWalls(xMin, yMin, radius)
        mapTilesUpdateRegionAqueducts(xMin - 3, yMin - 3, xMax + 3, yMax + 3)
    }
    if (measureOnly == 0) {
        mapRoutingUpdateLand()
        mapRoutingUpdateWalls()
        mapRoutingUpdateWater()
        windowInvalidate()
    }
    return itemsPlaced
}

/**
 * Колбэк диалога «удалить форт» (`confirm_delete_fort`).
 *
 * Точный перенос: `fort_confirmed = 1` при `accepted == 1`, иначе `-1`;
 * повторная очистка с координатами из [ConfirmState]. Результат
 * [clearLandConfirmed] наружу не возвращается (как в C).
 *
 * @param accepted 1 — OK, иначе отмена
 */
private fun confirmDeleteFort(accepted: Int) {
    if (accepted == 1) {
        ConfirmState.fortConfirmed = 1
    } else {
        ConfirmState.fortConfirmed = -1
    }
    clearLandConfirmed(0, ConfirmState.xStart, ConfirmState.yStart, ConfirmState.xEnd, ConfirmState.yEnd)
}

/**
 * Колбэк диалога «удалить мост» (`confirm_delete_bridge`).
 *
 * Точный перенос: `bridge_confirmed = 1` при `accepted == 1`, иначе `-1`;
 * повторная очистка с координатами из [ConfirmState]. Результат
 * [clearLandConfirmed] наружу не возвращается (как в C).
 *
 * @param accepted 1 — OK, иначе отмена
 */
private fun confirmDeleteBridge(accepted: Int) {
    if (accepted == 1) {
        ConfirmState.bridgeConfirmed = 1
    } else {
        ConfirmState.bridgeConfirmed = -1
    }
    clearLandConfirmed(0, ConfirmState.xStart, ConfirmState.yStart, ConfirmState.xEnd, ConfirmState.yEnd)
}

/**
 * Очищает землю на прямоугольном участке (`building_construction_clear_land`).
 *
 * Точный перенос: сбрасывает флаги подтверждений; при [measureOnly] — прямой
 * вызов [clearLandConfirmed]; иначе сканирует область (форт приоритетнее
 * моста), сохраняет координаты в [ConfirmState] и показывает диалог
 * подтверждения (возврат `-1` — «диалог показан», а не «число тайлов»;
 * повторный вызов [clearLandConfirmed] из колбэка значения не возвращает)
 * либо очищает сразу.
 *
 * @param measureOnly Только измерение (без удаления)
 * @param xStart Координата X начала
 * @param yStart Координата Y начала
 * @param xEnd Координата X конца
 * @param yEnd Координата Y конца
 * @return Число очищенных тайлов либо `-1`, если показан диалог
 */
fun buildingConstructionClearLand(measureOnly: Int, xStart: Int, yStart: Int, xEnd: Int, yEnd: Int): Int {
    ConfirmState.fortConfirmed = 0
    ConfirmState.bridgeConfirmed = 0
    if (measureOnly != 0) {
        return clearLandConfirmed(measureOnly, xStart, yStart, xEnd, yEnd)
    }

    val area = mapGridStartEndToArea(xStart, yStart, xEnd, yEnd)

    var askConfirmBridge = 0
    var askConfirmFort = 0
    for (y in area.yMin..area.yMax) {
        for (x in area.xMin..area.xMax) {
            val gridOffset = mapGridOffset(x, y)
            val buildingId = mapBuildingAt(gridOffset)
            if (buildingId != 0) {
                val b = buildingGet(buildingId)
                if (b.type == BuildingType.FORT || b.type == BuildingType.FORT_GROUND) {
                    askConfirmFort = 1
                }
            }
            if (mapIsBridge(gridOffset) != 0) {
                askConfirmBridge = 1
            }
        }
    }
    ConfirmState.xStart = xStart
    ConfirmState.yStart = yStart
    ConfirmState.xEnd = xEnd
    ConfirmState.yEnd = yEnd
    if (askConfirmFort != 0) {
        windowPopupDialogShow(POPUP_DIALOG_DELETE_FORT, ::confirmDeleteFort, 2)
        return -1
    } else if (askConfirmBridge != 0) {
        windowPopupDialogShow(POPUP_DIALOG_DELETE_BRIDGE, ::confirmDeleteBridge, 2)
        return -1
    } else {
        return clearLandConfirmed(measureOnly, xStart, yStart, xEnd, yEnd)
    }
}