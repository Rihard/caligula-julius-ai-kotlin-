package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.city.cityBuildingsGetWorkingDock
import com.bsl90.exp.julius.city.cityBuildingsHasWorkingDock
import com.bsl90.exp.julius.figure.FIGURE_ACTION_132_DOCKER_IDLING
import com.bsl90.exp.julius.figure.FIGURE_ACTION_133_DOCKER_IMPORT_QUEUE
import com.bsl90.exp.julius.figure.figureGet
import com.bsl90.exp.julius.map.MapPoint
import com.bsl90.exp.julius.map.mapGridOffset
import com.bsl90.exp.julius.map.mapHasFigureAt
import com.bsl90.exp.julius.map.mapPointStoreResult
import com.bsl90.exp.julius.map.mapRoutingCalculateDistancesWaterBoat
import com.bsl90.exp.julius.map.mapTerrainIsAdjacentToOpenWater
import com.bsl90.exp.julius.scenario.scenarioMapRiverEntry

/**
 * Доки — порт `building/dock.c` (+ `building/dock.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции дока, используемые
 * портируемым кодом. Функции перенесены в порядке C-файла; сигнатуры —
 * `building/dock.h:7–15`. Выходной параметр `map_point *tile` — мутабельный
 * [MapPoint] (прецедент [buildingGetBarracksForWeapon]).
 */

/**
 * Считает простаивающих докеров дока (`building_dock_count_idle_dockers`).
 *
 * Точный перенос `building/dock.c:10–23`: цикл по трём слотам докеров
 * `data.dock.dockerIds` (индексы 0–2); для каждого ненулевого идентификатора
 * запрашивается фигура ([figureGet]) и счётчик увеличивается, если её
 * `actionState` равен [FIGURE_ACTION_132_DOCKER_IDLING] или
 * [FIGURE_ACTION_133_DOCKER_IMPORT_QUEUE].
 *
 * Двойная инертность зависимостей: `dockerIds` заполняются
 * `figuretype/docker.c` (не портирована) — в нетронутом состоянии все нулевые
 * и слоты пропускаются; [figureGet] — заглушка (новая `Figure` с
 * `actionState = 0`). Последствие: функция всегда возвращает 0 до переноса
 * `figure/figure.c` и `figuretype/docker.c`.
 *
 * @param dock Здание дока
 * @return Число простаивающих докеров (пока всегда 0)
 */
fun buildingDockCountIdleDockers(dock: Building): Int {
    var numIdle = 0
    val dockData = dock.data.dock ?: DockData()
    for (i in 0..2) {
        val dockerId = dockData.dockerIds[i]
        if (dockerId != 0) {
            val f = figureGet(dockerId)
            if (f.actionState == FIGURE_ACTION_132_DOCKER_IDLING ||
                f.actionState == FIGURE_ACTION_133_DOCKER_IMPORT_QUEUE
            ) {
                numIdle++
            }
        }
    }
    return numIdle
}

/**
 * Обновляет доступ к открытой воде у всех дока-зданий города
 * (`building_dock_update_open_water_access`).
 *
 * Точный перенос `building/dock.c:25–39`: вычисляет точку входа реки
 * ([scenarioMapRiverEntry]), пересчитывает водные расстояния для лодок от
 * неё ([mapRoutingCalculateDistancesWaterBoat]), затем проходит по зданиям
 * `i = 1` до `MAX_BUILDINGS - 1` и для каждого здания в состоянии
 * [BuildingState.IN_USE] с `houseSize == 0` и типом [BuildingType.DOCK]
 * устанавливает `hasWaterAccess` по результату
 * [mapTerrainIsAdjacentToOpenWater] `(x, y, 3)`.
 *
 * Последствие заглушки [mapTerrainIsAdjacentToOpenWater] (всегда 0):
 * `hasWaterAccess` всех доков всегда false до переноса `map/terrain.c`
 * (+ `map/routing.c`, `scenario/map.c`).
 */
fun buildingDockUpdateOpenWaterAccess() {
    val riverEntry = scenarioMapRiverEntry()
    mapRoutingCalculateDistancesWaterBoat(riverEntry.x, riverEntry.y)
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.IN_USE.value && b.houseSize == 0 && b.type == BuildingType.DOCK) {
            if (mapTerrainIsAdjacentToOpenWater(b.x, b.y, 3) != 0) {
                b.hasWaterAccess = true
            } else {
                b.hasWaterAccess = false
            }
        }
    }
}

/**
 * Проверяет, соединена ли точка с открытой водой
 * (`building_dock_is_connected_to_open_water`).
 *
 * Точный перенос `building/dock.c:41–50`: вычисляет точку входа реки
 * ([scenarioMapRiverEntry]), пересчитывает водные расстояния для лодок от
 * неё ([mapRoutingCalculateDistancesWaterBoat]) и возвращает 1, если
 * [mapTerrainIsAdjacentToOpenWater] `(x, y, 3)` истинно, иначе 0.
 * Используется веткой `BUILDING_DOCK` размещения здания
 * ([buildingConstructionPlaceBuilding]).
 *
 * Последствие заглушки [mapTerrainIsAdjacentToOpenWater] (всегда 0): функция
 * всегда возвращает 0 — размещение дока всегда блокируется предупреждением
 * `WARNING_DOCK_OPEN_WATER_NEEDED` (это поведение C при нетронутых
 * зависимостях; раньше здесь была заглушка «всегда 1»). Проверка заработает
 * после переноса `map/terrain.c` (+ `map/routing.c`, `scenario/map.c`).
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @return 1, если точка соединена с открытой водой (пока всегда 0)
 */
fun buildingDockIsConnectedToOpenWater(x: Int, y: Int): Int {
    val riverEntry = scenarioMapRiverEntry()
    mapRoutingCalculateDistancesWaterBoat(riverEntry.x, riverEntry.y)
    if (mapTerrainIsAdjacentToOpenWater(x, y, 3) != 0) {
        return 1
    } else {
        return 0
    }
}

/**
 * Подбирает свободный причал для торгового корабля
 * (`building_dock_get_free_destination`).
 *
 * Точный перенос `building/dock.c:52–81`: если
 * [cityBuildingsHasWorkingDock] ложно — 0; иначе цикл по 10 индексам
 * работающих доков ([cityBuildingsGetWorkingDock], нулевые id пропускаются)
 * выбирает первый док с `tradeShipId == 0` или `tradeShipId == shipId`;
 * смещение вычисляется по `data.dock.orientation`; клетка `dock.x + dx`,
 * `dock.y + dy` записывается в [tile] ([mapPointStoreResult]); док
 * резервируется (`tradeShipId = shipId`); возвращается идентификатор дока.
 *
 * Сохранённый C-баг (`dock.c:66`): когда в городе 10 работающих доков и все
 * заняты другими кораблями, цикл завершается на последнем индексе, и
 * возвращается идентификатор последнего дока независимо от его занятости.
 *
 * @param shipId Идентификатор торгового корабля
 * @param tile Точка назначения: при успехе в неё записывается клетка причала
 * @return Идентификатор дока либо 0 (пока всегда 0 — заглушка
 *   [cityBuildingsHasWorkingDock])
 */
fun buildingDockGetFreeDestination(shipId: Int, tile: MapPoint): Int {
    if (cityBuildingsHasWorkingDock() == 0) {
        return 0
    }
    var dockId = 0
    for (i in 0..9) {
        dockId = cityBuildingsGetWorkingDock(i)
        if (dockId == 0) continue
        val dock = buildingGet(dockId)
        val dockData = dock.data.dock ?: DockData()
        if (dockData.tradeShipId == 0 || dockData.tradeShipId == shipId) {
            break
        }
    }
    // BUG: when 10 docks in city, always takes last one... regardless of whether it is free
    if (dockId <= 0) {
        return 0
    }
    val dock = buildingGet(dockId)
    val dockData = dock.data.dock ?: DockData()
    val dx: Int
    val dy: Int
    when (dockData.orientation) {
        0 -> { dx = 1; dy = -1 }
        1 -> { dx = 3; dy = 1 }
        2 -> { dx = 1; dy = 3 }
        else -> { dx = -1; dy = 1 }
    }
    mapPointStoreResult(dock.x + dx, dock.y + dy, tile)
    // Резерв дока: запись в ветку union `data.dock` (создание при null —
    // прецедент buildingConstructionPlaceBuilding, ветка BUILDING_DOCK).
    val reserved = dock.data.dock ?: DockData().also { dock.data = dock.data.copy(dock = it) }
    reserved.tradeShipId = shipId
    return dockId
}

/**
 * Подбирает место в очереди для торгового корабля
 * (`building_dock_get_queue_destination`).
 *
 * Точный перенос `building/dock.c:83–123`: если
 * [cityBuildingsHasWorkingDock] ложно — 0; иначе два прохода по 10 индексам
 * работающих доков ([cityBuildingsGetWorkingDock], нулевые id пропускаются) —
 * первая и вторая позиция очереди; смещения зависят от `data.dock.orientation`
 * (первая: 0 → (2, −2), 1 → (4, 2), 2 → (2, 4), иначе → (−2, 2); вторая:
 * 0 → (2, −3), 1 → (5, 2), 2 → (2, 5), иначе → (−3, 2)). В каждом проходе
 * клетка записывается в [tile] ([mapPointStoreResult]) и, если в ней нет
 * фигуры ([mapHasFigureAt] + [mapGridOffset]), возвращается идентификатор
 * дока; иначе 0.
 *
 * Обе проверки инертны: [cityBuildingsHasWorkingDock] — заглушка (всегда 0,
 * до неё не доходит), [mapHasFigureAt] — заглушка (всегда 0),
 * [mapGridOffset] — существующая заглушка (всегда 0).
 *
 * @param tile Точка назначения: в неё записывается клетка позиции очереди
 * @return Идентификатор дока либо 0 (пока всегда 0 — заглушка
 *   [cityBuildingsHasWorkingDock])
 */
fun buildingDockGetQueueDestination(tile: MapPoint): Int {
    if (cityBuildingsHasWorkingDock() == 0) {
        return 0
    }
    // first queue position
    for (i in 0..9) {
        val dockId = cityBuildingsGetWorkingDock(i)
        if (dockId == 0) continue
        val dock = buildingGet(dockId)
        val dx: Int
        val dy: Int
        when ((dock.data.dock ?: DockData()).orientation) {
            0 -> { dx = 2; dy = -2 }
            1 -> { dx = 4; dy = 2 }
            2 -> { dx = 2; dy = 4 }
            else -> { dx = -2; dy = 2 }
        }
        mapPointStoreResult(dock.x + dx, dock.y + dy, tile)
        if (mapHasFigureAt(mapGridOffset(tile.x, tile.y)) == 0) {
            return dockId
        }
    }
    // second queue position
    for (i in 0..9) {
        val dockId = cityBuildingsGetWorkingDock(i)
        if (dockId == 0) continue
        val dock = buildingGet(dockId)
        val dx: Int
        val dy: Int
        when ((dock.data.dock ?: DockData()).orientation) {
            0 -> { dx = 2; dy = -3 }
            1 -> { dx = 5; dy = 2 }
            2 -> { dx = 2; dy = 5 }
            else -> { dx = -3; dy = 2 }
        }
        mapPointStoreResult(dock.x + dx, dock.y + dy, tile)
        if (mapHasFigureAt(mapGridOffset(tile.x, tile.y)) == 0) {
            return dockId
        }
    }
    return 0
}