package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.city.MESSAGE_CAT_COLLAPSE
import com.bsl90.exp.julius.city.MESSAGE_CAT_FIRE
import com.bsl90.exp.julius.city.MESSAGE_COLLAPSED_BUILDING
import com.bsl90.exp.julius.city.MESSAGE_FIRE
import com.bsl90.exp.julius.city.MESSAGE_ROAD_TO_ROME_OBSTRUCTED
import com.bsl90.exp.julius.city.WARNING_CITY_BOXED_IN
import com.bsl90.exp.julius.city.WARNING_CITY_BOXED_IN_PEOPLE_WILL_PERISH
import com.bsl90.exp.julius.city.cityBuildingsGetTradeCenter
import com.bsl90.exp.julius.city.cityBuildingsSetTradeCenter
import com.bsl90.exp.julius.city.cityMapEntryPoint
import com.bsl90.exp.julius.city.cityMapExitPoint
import com.bsl90.exp.julius.city.cityMessageApplySoundInterval
import com.bsl90.exp.julius.city.cityMessagePost
import com.bsl90.exp.julius.city.cityMessagePostWithPopupDelay
import com.bsl90.exp.julius.city.cityPopulation
import com.bsl90.exp.julius.city.citySentimentResetProtestersCriminals
import com.bsl90.exp.julius.city.cityViewGoToGridOffset
import com.bsl90.exp.julius.city.cityWarningShow
import com.bsl90.exp.julius.core.calcMaximumDistance
import com.bsl90.exp.julius.core.randomByte
import com.bsl90.exp.julius.figuretype.figureCreateHomeless
import com.bsl90.exp.julius.game.gameUndoDisable
import com.bsl90.exp.julius.game.tutorialExtraDamageRisk
import com.bsl90.exp.julius.game.tutorialExtraFireRisk
import com.bsl90.exp.julius.game.tutorialHandleCollapse
import com.bsl90.exp.julius.game.tutorialHandleFire
import com.bsl90.exp.julius.map.MapPoint
import com.bsl90.exp.julius.map.mapBuildingAt
import com.bsl90.exp.julius.map.mapBuildingTilesSetRubble
import com.bsl90.exp.julius.map.mapClosestReachableRoadWithinRadius
import com.bsl90.exp.julius.map.mapClosestRoadWithinRadius
import com.bsl90.exp.julius.map.mapGridDirectionDelta
import com.bsl90.exp.julius.map.mapGridOffset
import com.bsl90.exp.julius.map.mapRandomGet
import com.bsl90.exp.julius.map.mapRoadNetworkGet
import com.bsl90.exp.julius.map.mapRoadToLargestNetwork
import com.bsl90.exp.julius.map.mapRoadToLargestNetworkHippodrome
import com.bsl90.exp.julius.map.mapRoutingCalculateDistances
import com.bsl90.exp.julius.map.mapRoutingDeleteFirstWallOrAqueduct
import com.bsl90.exp.julius.map.mapRoutingDistance
import com.bsl90.exp.julius.map.mapRoutingUpdateLand
import com.bsl90.exp.julius.map.mapRoutingUpdateWalls
import com.bsl90.exp.julius.map.mapTilesUpdateAllAqueducts
import com.bsl90.exp.julius.map.mapTilesUpdateAllEmptyLand
import com.bsl90.exp.julius.map.mapTilesUpdateAllMeadow
import com.bsl90.exp.julius.map.mapTilesUpdateAllWalls
import com.bsl90.exp.julius.scenario.CLIMATE_DESERT
import com.bsl90.exp.julius.scenario.CLIMATE_NORTHERN
import com.bsl90.exp.julius.scenario.scenarioPropertyClimate
import com.bsl90.exp.julius.sound.SOUND_EFFECT_EXPLOSION
import com.bsl90.exp.julius.sound.soundEffectPlay

/**
 * Содержание зданий — порт `building/maintenance.c` (+ `building/maintenance.h`).
 *
 * Один C-модуль — один Kotlin-файл: направление распространения огня, суточный
 * проход горящих руин с распространением огня на соседей, поиск ближайшей
 * горящей руины, суточная проверка риска пожара и обрушения зданий и суточная
 * проверка доступности Рима по дорогам с выселением жителей и предупреждением
 * «город в ловушке».
 *
 * Вызывающий C-код (`game/tick.c` и др.) ещё не портирован — функции пока
 * никем не вызываются. Зависимости-заглушки (`randomByte`, `mapBuildingAt`,
 * `mapGridOffset`, `mapRandomGet`, `calcMaximumDistance`, `mapRoutingDistance`,
 * `cityPopulation`, `scenarioPropertyClimate` и др.) вызываются как есть;
 * их последствия зафиксированы в design.md порта.
 */

/**
 * Направление распространения огня (C-static `fire_spread_direction`,
 * `building/maintenance.c:30`) — 0–7; записывается
 * [buildingMaintenanceUpdateFireDirection], читается
 * [buildingMaintenanceUpdateBurningRuins] при распространении огня.
 */
private var fireSpreadDirection = 0

/**
 * Обновляет направление распространения огня
 * (`building_maintenance_update_fire_direction`).
 *
 * Записывает в модульное состояние [fireSpreadDirection] значение
 * `randomByte() & 7` (0–7) (`building/maintenance.c:32–35`).
 */
fun buildingMaintenanceUpdateFireDirection() {
    fireSpreadDirection = randomByte() and 7
}

/**
 * Суточный проход горящих руин (`building_maintenance_update_burning_ruins`).
 *
 * Очищает список горящих, обходит все здания `1..MAX_BUILDINGS − 1` и для
 * каждой руины в состоянии `IN_USE`: старит (`fireDuration`), при превышении
 * 32 тиков переводит в `RUBBLE` (иначе руина остывает в обломки), иначе
 * добавляет в список горящих и с заданной периодичностью (каждый 4-й тик в
 * пустыне, каждый 8-й — в ином климате) и случайным фильтром
 * `(houseFigureGenerationDelay & 3) == (randomByte() & 3)` пытается
 * поджечь соседнее здание в трёх направлениях: `fireSpreadDirection`,
 * `− 1` (со сворачиванием 0 → 7), `+ 1` (со сворачиванием 7 → 0) — цепочка
 * else-if, срабатывает первое направление с не защищённым от огня соседом.
 * Руина с чумой (`ruinHasPlague != 0`) пропускается. При любом изменении
 * ландшафта вызывает [mapRoutingUpdateLand]
 * (`building/maintenance.c:37–104`).
 *
 * Расхождение с C: перенос не эмулирует переполнение `int` (принято во всём
 * проекте).
 */
fun buildingMaintenanceUpdateBurningRuins() {
    val climate = scenarioPropertyClimate()
    var recalculateTerrain = 0
    buildingListBurningClear()
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.type != BuildingType.BURNING_RUIN) {
            continue
        }
        if (b.fireDuration < 0) {
            b.fireDuration = 0
        }
        b.fireDuration++
        if (b.fireDuration > 32) {
            gameUndoDisable()
            b.state = BuildingState.RUBBLE.value
            mapBuildingTilesSetRubble(i, b.x, b.y, b.size)
            recalculateTerrain = 1
            continue
        }
        if (b.ruinHasPlague != 0) {
            continue
        }
        buildingListBurningAdd(i)
        if (climate == CLIMATE_DESERT) {
            if (b.fireDuration and 3 != 0) { // проверка распространения каждый 4-й тик
                continue
            }
        } else {
            if (b.fireDuration and 7 != 0) { // проверка распространения каждый 8-й тик
                continue
            }
        }
        if ((b.houseFigureGenerationDelay and 3) != (randomByte() and 3)) {
            continue
        }
        var dir1 = fireSpreadDirection - 1
        if (dir1 < 0) dir1 = 7
        var dir2 = fireSpreadDirection + 1
        if (dir2 > 7) dir2 = 0

        val gridOffset = b.gridOffset
        var nextBuildingId = mapBuildingAt(gridOffset + mapGridDirectionDelta(fireSpreadDirection))
        if (nextBuildingId != 0 && buildingGet(nextBuildingId).fireProof == 0) {
            buildingDestroyByFire(buildingGet(nextBuildingId))
            soundEffectPlay(SOUND_EFFECT_EXPLOSION)
            recalculateTerrain = 1
        } else {
            nextBuildingId = mapBuildingAt(gridOffset + mapGridDirectionDelta(dir1))
            if (nextBuildingId != 0 && buildingGet(nextBuildingId).fireProof == 0) {
                buildingDestroyByFire(buildingGet(nextBuildingId))
                soundEffectPlay(SOUND_EFFECT_EXPLOSION)
                recalculateTerrain = 1
            } else {
                nextBuildingId = mapBuildingAt(gridOffset + mapGridDirectionDelta(dir2))
                if (nextBuildingId != 0 && buildingGet(nextBuildingId).fireProof == 0) {
                    buildingDestroyByFire(buildingGet(nextBuildingId))
                    soundEffectPlay(SOUND_EFFECT_EXPLOSION)
                    recalculateTerrain = 1
                }
            }
        }
    }
    if (recalculateTerrain != 0) {
        mapRoutingUpdateLand()
    }
}

/**
 * Результат поиска ближайшей горящей руины
 * (`building_maintenance_get_closest_burning_ruin`, C-выходной параметр
 * `int *distance` → data class результата, D1).
 *
 * @property buildingId Идентификатор ближайшей свободной горящей руины
 *   (или занятой в радиусе 2); 0 — руина не найдена
 * @property distance Расстояние до руины (`calcMaximumDistance`); 10000 —
 *   руина не найдена; 2 — найдена занятая руина в радиусе 2
 */
data class BuildingMaintenanceClosestBurningRuinResult(
    /** Идентификатор ближайшей свободной горящей руины; 0 — не найдена. */
    val buildingId: Int,

    /** Расстояние до руины; 10000 — не найдена, 2 — занятая в радиусе 2. */
    val distance: Int,
)

/**
 * Ищет ближайшую горящую рунину (`building_maintenance_get_closest_burning_ruin`).
 *
 * Обходит список горящих зданий и находит ближайшую **свободную** рунину
 * (кандидат: `IN_USE`, `BURNING_RUIN`, `ruinHasPlague == 0`,
 * `distanceFromEntry != 0`) по [calcMaximumDistance]; если свободных нет, но
 * есть **занятая** (`figureId4 != 0`) на расстоянии ≤ 2 — возвращает её с
 * `distance = 2`; иначе `buildingId = 0`, `distance = 10000`
 * (`building/maintenance.c:106–136`).
 *
 * C-выходной параметр `int *distance` заменён data class результата (D1).
 * Обход списка горящих — `0 until buildingListBurningSize()` (D9):
 * [buildingListBurningItems] возвращает полный `IntArray`.
 *
 * @param x Координата X точки поиска
 * @param y Координата Y точки поиска
 * @return Результат поиска: id ближайшей свободной (или занятой в радиусе 2)
 *   руины и расстояние
 */
fun buildingMaintenanceGetClosestBurningRuin(x: Int, y: Int): BuildingMaintenanceClosestBurningRuinResult {
    var minFreeBuildingId = 0
    var minOccupiedBuildingId = 0
    var distance = 10000
    var minOccupiedDist = distance

    val burning = buildingListBurningItems()
    val burningSize = buildingListBurningSize()
    for (i in 0 until burningSize) {
        val buildingId = burning[i]
        val b = buildingGet(buildingId)
        if (b.state == BuildingState.IN_USE.value && b.type == BuildingType.BURNING_RUIN &&
            b.ruinHasPlague == 0 && b.distanceFromEntry != 0
        ) {
            val dist = calcMaximumDistance(x, y, b.x, b.y)
            if (b.figureId4 != 0) {
                if (dist < minOccupiedDist) {
                    minOccupiedDist = dist
                    minOccupiedBuildingId = buildingId
                }
            } else if (dist < distance) {
                distance = dist
                minFreeBuildingId = buildingId
            }
        }
    }
    if (minFreeBuildingId == 0 && minOccupiedDist <= 2) {
        minFreeBuildingId = minOccupiedBuildingId
        distance = 2
    }
    return BuildingMaintenanceClosestBurningRuinResult(minFreeBuildingId, distance)
}

/**
 * Обрушает здание (`collapse_building`, C-static хелпер).
 *
 * Применяет звуковой интервал категории «обрушение», публикует сообщение
 * `MESSAGE_COLLAPSED_BUILDING` (если туториал обрушения не вмешался —
 * [tutorialHandleCollapse] == 0), отключает undo и разрушает здание
 * ([buildingDestroyByCollapse]) (`building/maintenance.c:138–147`).
 *
 * @param b Здание
 */
private fun collapseBuilding(b: Building) {
    cityMessageApplySoundInterval(MESSAGE_CAT_COLLAPSE)
    if (tutorialHandleCollapse() == 0) {
        cityMessagePostWithPopupDelay(MESSAGE_CAT_COLLAPSE, MESSAGE_COLLAPSED_BUILDING, b.type.value, b.gridOffset)
    }

    gameUndoDisable()
    buildingDestroyByCollapse(b)
}

/**
 * Поджигает здание (`fire_building`, C-static хелпер).
 *
 * Применяет звуковой интервал категории «пожар», публикует сообщение
 * `MESSAGE_FIRE` (если туториал пожара не вмешался — [tutorialHandleFire] == 0),
 * разрушает здание ([buildingDestroyByFire]) и воспроизводит звук взрыва
 * (`building/maintenance.c:149–158`).
 *
 * @param b Здание
 */
private fun fireBuilding(b: Building) {
    cityMessageApplySoundInterval(MESSAGE_CAT_FIRE)
    if (tutorialHandleFire() == 0) {
        cityMessagePostWithPopupDelay(MESSAGE_CAT_FIRE, MESSAGE_FIRE, b.type.value, b.gridOffset)
    }

    buildingDestroyByFire(b)
    soundEffectPlay(SOUND_EFFECT_EXPLOSION)
}

/**
 * Суточная проверка риска пожара и обрушения
 * (`building_maintenance_check_fire_collapse`).
 *
 * Сбрасывает счётчики протестующих/преступников, обходит все здания
 * `1..buildingGetHighestId()` (пропуская не в `IN_USE`, защищённые от огня и
 * части ипподрома с `prevPartBuildingId != 0`), накопляет для каждого
 * `damageRisk` (+3 при `randomBuilding == randomGlobal`, иначе +1; +5 от
 * туториала; палатки и меньшие — сброс в 0) и `fireRisk` (по категориям домов
 * и климату) и при превышении порогов 200 / 100 вызывает [collapseBuilding] /
 * [fireBuilding]. При любом изменении ландшафта вызывает
 * [mapRoutingUpdateLand] (`building/maintenance.c:160–221`).
 *
 * `randomGlobal` вычисляется один раз до обхода (`randomByte() & 7`);
 * house level — через `subtypeHouseLevel` и `BuildingType.HOUSE_*.value` (D7).
 */
fun buildingMaintenanceCheckFireCollapse() {
    citySentimentResetProtestersCriminals()

    val climate = scenarioPropertyClimate()
    var recalculateTerrain = 0
    val randomGlobal = randomByte() and 7
    val maxId = buildingGetHighestId()
    for (i in 1..maxId) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.fireProof != 0) {
            continue
        }
        if (b.type == BuildingType.HIPPODROME && b.prevPartBuildingId != 0) {
            continue
        }
        val randomBuilding = (i + mapRandomGet(b.gridOffset)) and 7
        // damage
        b.damageRisk += if (randomBuilding == randomGlobal) 3 else 1
        if (tutorialExtraDamageRisk() != 0) {
            b.damageRisk += 5
        }
        if (b.houseSize != 0 && b.subtypeHouseLevel <= BuildingType.HOUSE_LARGE_TENT.value) {
            b.damageRisk = 0
        }
        if (b.damageRisk > 200) {
            collapseBuilding(b)
            recalculateTerrain = 1
            continue
        }
        // fire
        if (randomBuilding == randomGlobal) {
            if (b.houseSize == 0) {
                b.fireRisk += 5
            } else if (b.housePopulation <= 0) {
                b.fireRisk = 0
            } else if (b.subtypeHouseLevel <= BuildingType.HOUSE_LARGE_SHACK.value) {
                b.fireRisk += 10
            } else if (b.subtypeHouseLevel <= BuildingType.HOUSE_GRAND_INSULA.value) {
                b.fireRisk += 5
            } else {
                b.fireRisk += 2
            }
            if (tutorialExtraFireRisk() != 0) {
                b.fireRisk += 5
            }
            if (climate == CLIMATE_NORTHERN) {
                b.fireRisk = 0
            } else if (climate == CLIMATE_DESERT) {
                b.fireRisk += 3
            }
        }
        if (b.fireRisk > 100) {
            fireBuilding(b)
            recalculateTerrain = 1
        }
    }

    if (recalculateTerrain != 0) {
        mapRoutingUpdateLand()
    }
}

/**
 * Суточная проверка доступности Рима (`building_maintenance_check_rome_access`).
 *
 * Пересчитывает расстояния от точки входа ([cityMapEntryPoint]), обходит все
 * здания `1..MAX_BUILDINGS − 1` в состоянии `IN_USE` и назначает каждому поля
 * дорожного доступа (`distanceFromEntry`, `roadNetworkId`, `roadAccessX/Y`) по
 * категории: дом (дорога в радиусе 2, иначе выселение жителей и `UNDO` через
 * 5 тиков; недостижимая дорога — `UNDO` через 8 тиков с запоминанием
 * `problemGridOffset`), склад (торговый центр, дорога к крупнейшей сети),
 * пространство склада (копия полей главного здания), ипподром (дорога к
 * крупнейшей сети для ипподрома), прочее (дорога к крупнейшей сети). Затем
 * проверяет точку выхода ([cityMapExitPoint]): при недостижимости и
 * населённом городе — до 15 итераций удаления стен/акведуков у входа и выхода
 * (при восстановлении маршрута — сообщение `MESSAGE_ROAD_TO_ROME_OBSTRUCTED`;
 * иначе [buildingDestroyLastPlaced]); при достижимом выходе с запомненной
 * `problemGridOffset` — предупреждения «город в ловушке» и перевод камеры
 * (`building/maintenance.c:223–340`).
 *
 * C-выходные параметры `int *x_road, *y_road` дорожных функций заменены
 * мутируемым [MapPoint] на каждую ветку (D2).
 */
fun buildingMaintenanceCheckRomeAccess() {
    val entryPoint = cityMapEntryPoint()
    mapRoutingCalculateDistances(entryPoint.x, entryPoint.y)
    var problemGridOffset = 0
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value) {
            continue
        }
        if (b.houseSize != 0) {
            val road = MapPoint()
            if (mapClosestRoadWithinRadius(b.x, b.y, b.size, 2, road) == 0) {
                // no road: eject people
                b.distanceFromEntry = 0
                b.houseUnreachableTicks++
                if (b.houseUnreachableTicks > 4) {
                    if (b.housePopulation != 0) {
                        figureCreateHomeless(b.x, b.y, b.housePopulation)
                        b.housePopulation = 0
                        b.houseUnreachableTicks = 0
                    }
                    b.state = BuildingState.UNDO.value
                }
            } else if (mapRoutingDistance(mapGridOffset(road.x, road.y)) != 0) {
                // reachable from rome
                b.distanceFromEntry = mapRoutingDistance(mapGridOffset(road.x, road.y))
                b.houseUnreachableTicks = 0
            } else if (mapClosestReachableRoadWithinRadius(b.x, b.y, b.size, 2, road) != 0) {
                b.distanceFromEntry = mapRoutingDistance(mapGridOffset(road.x, road.y))
                b.houseUnreachableTicks = 0
            } else {
                // no reachable road in radius
                if (b.houseUnreachableTicks == 0) {
                    problemGridOffset = b.gridOffset
                }
                b.houseUnreachableTicks++
                if (b.houseUnreachableTicks > 8) {
                    b.distanceFromEntry = 0
                    b.houseUnreachableTicks = 0
                    b.state = BuildingState.UNDO.value
                }
            }
        } else if (b.type == BuildingType.WAREHOUSE) {
            if (cityBuildingsGetTradeCenter() == 0) {
                cityBuildingsSetTradeCenter(i)
            }
            b.distanceFromEntry = 0
            val road = MapPoint()
            val roadGridOffset = mapRoadToLargestNetwork(b.x, b.y, 3, road)
            if (roadGridOffset >= 0) {
                b.roadNetworkId = mapRoadNetworkGet(roadGridOffset)
                b.distanceFromEntry = mapRoutingDistance(roadGridOffset)
                b.roadAccessX = road.x
                b.roadAccessY = road.y
            }
        } else if (b.type == BuildingType.WAREHOUSE_SPACE) {
            b.distanceFromEntry = 0
            val mainBuilding = buildingMain(b)
            b.roadNetworkId = mainBuilding.roadNetworkId
            b.distanceFromEntry = mainBuilding.distanceFromEntry
            b.roadAccessX = mainBuilding.roadAccessX
            b.roadAccessY = mainBuilding.roadAccessY
        } else if (b.type == BuildingType.HIPPODROME) {
            b.distanceFromEntry = 0
            val road = MapPoint()
            val roadGridOffset = mapRoadToLargestNetworkHippodrome(b.x, b.y, road)
            if (roadGridOffset >= 0) {
                b.roadNetworkId = mapRoadNetworkGet(roadGridOffset)
                b.distanceFromEntry = mapRoutingDistance(roadGridOffset)
                b.roadAccessX = road.x
                b.roadAccessY = road.y
            }
        } else { // other building
            b.distanceFromEntry = 0
            val road = MapPoint()
            val roadGridOffset = mapRoadToLargestNetwork(b.x, b.y, b.size, road)
            if (roadGridOffset >= 0) {
                b.roadNetworkId = mapRoadNetworkGet(roadGridOffset)
                b.distanceFromEntry = mapRoutingDistance(roadGridOffset)
                b.roadAccessX = road.x
                b.roadAccessY = road.y
            }
        }
    }
    val exitPoint = cityMapExitPoint()
    if (mapRoutingDistance(exitPoint.gridOffset) == 0) {
        // no route through city
        if (cityPopulation() <= 0) {
            return
        }
        for (i in 0 until 15) {
            mapRoutingDeleteFirstWallOrAqueduct(entryPoint.x, entryPoint.y)
            mapRoutingDeleteFirstWallOrAqueduct(exitPoint.x, exitPoint.y)
            mapRoutingCalculateDistances(entryPoint.x, entryPoint.y)

            mapTilesUpdateAllWalls()
            mapTilesUpdateAllAqueducts(0)
            mapTilesUpdateAllEmptyLand()
            mapTilesUpdateAllMeadow()

            mapRoutingUpdateLand()
            mapRoutingUpdateWalls()

            if (mapRoutingDistance(exitPoint.gridOffset) != 0) {
                cityMessagePost(1, MESSAGE_ROAD_TO_ROME_OBSTRUCTED, 0, 0)
                gameUndoDisable()
                return
            }
        }
        buildingDestroyLastPlaced()
    } else if (problemGridOffset != 0) {
        // parts of city disconnected
        cityWarningShow(WARNING_CITY_BOXED_IN)
        cityWarningShow(WARNING_CITY_BOXED_IN_PEOPLE_WILL_PERISH)
        cityViewGoToGridOffset(problemGridOffset)
    }
}