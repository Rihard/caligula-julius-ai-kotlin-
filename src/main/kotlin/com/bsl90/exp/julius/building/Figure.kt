package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.city.MESSAGE_WORKING_COLOSSEUM
import com.bsl90.exp.julius.city.MESSAGE_WORKING_HIPPODROME
import com.bsl90.exp.julius.city.ResourceType
import com.bsl90.exp.julius.city.cityBuildingsIsMissionPostOperational
import com.bsl90.exp.julius.city.cityBuildingsSetMissionPostOperational
import com.bsl90.exp.julius.city.cityEntertainmentHippodromeHasRace
import com.bsl90.exp.julius.city.cityEntertainmentShowMessageColosseum
import com.bsl90.exp.julius.city.cityEntertainmentShowMessageHippodrome
import com.bsl90.exp.julius.city.cityMessagePost
import com.bsl90.exp.julius.city.cityPopulation
import com.bsl90.exp.julius.core.Calc
import com.bsl90.exp.julius.core.DirectionType
import com.bsl90.exp.julius.core.GROUP_BUILDING_BATHHOUSE_FANCY_NO_WATER
import com.bsl90.exp.julius.core.GROUP_BUILDING_BATHHOUSE_FANCY_WATER
import com.bsl90.exp.julius.core.GROUP_BUILDING_BATHHOUSE_NO_WATER
import com.bsl90.exp.julius.core.GROUP_BUILDING_BATHHOUSE_WATER
import com.bsl90.exp.julius.core.GROUP_BUILDING_FARM_CROPS
import com.bsl90.exp.julius.core.GROUP_BUILDING_MARKET
import com.bsl90.exp.julius.core.GROUP_BUILDING_MARKET_FANCY
import com.bsl90.exp.julius.core.GROUP_BUILDING_NATIVE
import com.bsl90.exp.julius.core.GROUP_BUILDING_SENATE
import com.bsl90.exp.julius.core.GROUP_BUILDING_SENATE_FANCY
import com.bsl90.exp.julius.core.imageGroup
import com.bsl90.exp.julius.figure.FIGURE_ACTION_125_ROAMING
import com.bsl90.exp.julius.figure.FIGURE_ACTION_132_DOCKER_IDLING
import com.bsl90.exp.julius.figure.FIGURE_ACTION_145_MARKET_BUYER_GOING_TO_STORAGE
import com.bsl90.exp.julius.figure.FIGURE_ACTION_146_MARKET_BUYER_RETURNING
import com.bsl90.exp.julius.figure.FIGURE_ACTION_158_NATIVE_CREATED
import com.bsl90.exp.julius.figure.FIGURE_ACTION_162_NATIVE_TRADER_CREATED
import com.bsl90.exp.julius.figure.FIGURE_ACTION_180_BALLISTA_CREATED
import com.bsl90.exp.julius.figure.FIGURE_ACTION_190_FISHING_BOAT_CREATED
import com.bsl90.exp.julius.figure.FIGURE_ACTION_200_HIPPODROME_HORSE_CREATED
import com.bsl90.exp.julius.figure.FIGURE_ACTION_20_CARTPUSHER_INITIAL
import com.bsl90.exp.julius.figure.FIGURE_ACTION_40_TAX_COLLECTOR_CREATED
import com.bsl90.exp.julius.figure.FIGURE_ACTION_50_WAREHOUSEMAN_CREATED
import com.bsl90.exp.julius.figure.FIGURE_ACTION_60_ENGINEER_CREATED
import com.bsl90.exp.julius.figure.FIGURE_ACTION_70_PREFECT_CREATED
import com.bsl90.exp.julius.figure.FIGURE_ACTION_90_ENTERTAINER_AT_SCHOOL_CREATED
import com.bsl90.exp.julius.figure.FIGURE_ACTION_94_ENTERTAINER_ROAMING
import com.bsl90.exp.julius.figure.FIGURE_STATE_ALIVE
import com.bsl90.exp.julius.figure.FIGURE_STATE_DEAD
import com.bsl90.exp.julius.figure.Figure
import com.bsl90.exp.julius.figure.FigureType
import com.bsl90.exp.julius.figure.formationLegionUpdateRecruitStatus
import com.bsl90.exp.julius.figure.figureCreate
import com.bsl90.exp.julius.figure.figureGet
import com.bsl90.exp.julius.figure.figureMovementInitRoaming
import com.bsl90.exp.julius.map.MapPoint
import com.bsl90.exp.julius.map.TERRAIN_BUILDING
import com.bsl90.exp.julius.map.TERRAIN_RESERVOIR_RANGE
import com.bsl90.exp.julius.map.mapBuildingTilesAdd
import com.bsl90.exp.julius.map.mapDesirabilityGet
import com.bsl90.exp.julius.map.mapHasRoadAccess
import com.bsl90.exp.julius.map.mapHasRoadAccessGranary
import com.bsl90.exp.julius.map.mapHasRoadAccessHippodrome
import com.bsl90.exp.julius.map.mapImageSet
import com.bsl90.exp.julius.map.mapRandomGet
import com.bsl90.exp.julius.map.mapTerrainExistsTileInAreaWithType
import com.bsl90.exp.julius.map.mapTerrainGetAdjacentRoadOrClearLand
import com.bsl90.exp.julius.map.mapWaterCanSpawnFishingBoat

/**
 * Генерация фигур зданий — порт `building/figure.c` (+ `building/figure.h`).
 *
 * Один C-модуль — один Kotlin-файл: 45 static-функций → `private fun`,
 * одна публичная ([buildingFigureGenerate], `building/figure.h:7`) →
 * `public fun`. Функции перенесены в порядке C-файла.
 *
 * Выходные параметры C-указателей отображены так:
 * - `map_point *road`/`map_point *tile` — мутабельный [MapPoint]
 *   (прецедент [buildingDockGetFreeDestination] в `Dock.kt`);
 * - `int *resource` (`building_warehouse_determine_worker_task`) —
 *   [WarehouseWorkerTaskResult];
 * - `int *x_tile`/`int *y_tile` (`map_terrain_get_adjacent_road_or_clear_land`)
 *   — [MapTerrainAdjacentTileResult].
 *
 * C-особенности, сохранённые при переносе:
 * - discarded-result вызовы: [hasFigureOfType] в [spawnFigureTower] (ради
 *   очистки устаревшего `figureId`) и повторный [mapHasRoadAccess] в
 *   [spawnFigureMarket]/[spawnFigureBarracks] (ради свежего `road`);
 * - флаг `spawned` патриция — не более одного на такт на весь город;
 * - C-порядок дока: подсчёт существующих докеров → убийство избыточного →
 *   создание нового;
 * - таблицы задержек создания по проценту рабочих (8 разных таблиц);
 * - 8 частей склада и 2 части ипподрома через [buildingNext]; 4 ребёнка
 *   школы; 3 слота докеров через `data.dock.dockerIds`;
 * - прогресс верфи 160; урожай туземцев 5; `wait_ticks = 30` у возчиков
 *   фабрики/причала.
 *
 * Инертность до переноса зависимостей: дороги ([mapHasRoadAccess] и
 * [mapHasRoadAccessGranary]/[mapHasRoadAccessHippodrome] — всегда 0),
 * [Calc.calcPercentage] (всегда 0), [figureCreate] (всегда новая фигура с
 * `id = 0`), [cityPopulation] (всегда 0), [mapDesirabilityGet] (всегда 0),
 * [mapRandomGet] (всегда 0) — см. KDoc соответствующих функций.
 */

/**
 * Процент занятых рабочих здания (`worker_percentage`, `building/figure.c:27`).
 *
 * Точный перенос: `calc_percentage(b->num_workers,
 * model_get_building(b->type)->laborers)`.
 *
 * Заглушка-последствие: [Calc.calcPercentage] всегда возвращает 0 — процент
 * рабочих всегда 0 до переноса `core/calc.c`; [ModelRegistry.modelGetBuilding]
 * всегда возвращает `laborers = 0` до переноса `building/model.c`.
 *
 * @param b Здание
 * @return Процент занятых рабочих (пока 0)
 */
private fun workerPercentage(b: Building): Int =
    Calc.calcPercentage(b.numWorkers, ModelRegistry.modelGetBuilding(b.type).laborers)

/**
 * Проверяет проблему нехватки рабочих (`check_labor_problem`, `building/figure.c:32`).
 *
 * Точный перенос: при `b->houses_covered <= 0` выставляет
 * `b->show_on_problem_overlay = 2` (оверлей «нужны рабочие»).
 *
 * @param b Здание
 */
private fun checkLaborProblem(b: Building) {
    if (b.housesCovered <= 0) {
        b.showOnProblemOverlay = 2
    }
}

/**
 * Порождает искателя рабочих (`generate_labor_seeker`, `building/figure.c:39`).
 *
 * Точный перенос: при `city_population() <= 0` — ранний выход; иначе если
 * `b->figure_id2` nonzero — валидация фигуры (`state`/`type`/`building_id`,
 * сброс `figure_id2` при рассогласовании); иначе создание новой фигуры
 * [FigureType.LABOR_SEEKER] с [FIGURE_ACTION_125_ROAMING] и инициализацией
 * блуждания.
 *
 * Заглушка-последствие: [cityPopulation] всегда возвращает 0 — ранний выход
 * срабатывает всегда, искатель рабочих не порождается до переноса
 * `city/population.c`.
 *
 * @param b Здание
 * @param x Координата X клетки появления
 * @param y Координата Y клетки появления
 */
private fun generateLaborSeeker(b: Building, x: Int, y: Int) {
    if (cityPopulation() <= 0) {
        return
    }
    if (b.figureId2 != 0) {
        val f = figureGet(b.figureId2)
        if (f.state == 0 || f.type != FigureType.LABOR_SEEKER || f.buildingId != b.id) {
            b.figureId2 = 0
        }
    } else {
        val f = figureCreate(FigureType.LABOR_SEEKER, x, y, DirectionType.DIR_0_TOP)
        f.actionState = FIGURE_ACTION_125_ROAMING
        f.buildingId = b.id
        b.figureId2 = f.id
        figureMovementInitRoaming(f)
    }
}

/**
 * Порождает искателя рабочих при нехватке домов (`spawn_labor_seeker`, `building/figure.c:58`).
 *
 * Точный перенос: при `b->houses_covered <= min_houses` вызывает
 * [generateLaborSeeker].
 *
 * @param b Здание
 * @param x Координата X клетки появления
 * @param y Координата Y клетки появления
 * @param minHouses Минимум покрытых домов (порог нехватки)
 */
private fun spawnLaborSeeker(b: Building, x: Int, y: Int, minHouses: Int) {
    if (b.housesCovered <= minHouses) {
        generateLaborSeeker(b, x, y)
    }
}

/**
 * Проверяет наличие фигуры здания одного из двух типов
 * (`has_figure_of_types`, `building/figure.c:65`).
 *
 * Точный перенос: при `b->figure_id <= 0` — 0; иначе валидация фигуры
 * (`state` nonzero, `building_id == b->id`, `type == type1 || type == type2`)
 * — 1/0 с сбросом устаревшего `b->figure_id = 0` при провале.
 *
 * @param b Здание
 * @param type1 Первый тип фигуры
 * @param type2 Второй тип фигуры (в C из [hasFigureOfType] передаётся 0 —
 *   [FigureType.NONE])
 * @return 1, если фигура есть (пока 0 — [figureGet] возвращает новую фигуру
 *   с `state = 0`)
 */
private fun hasFigureOfTypes(b: Building, type1: FigureType, type2: FigureType): Int {
    if (b.figureId <= 0) {
        return 0
    }
    val f = figureGet(b.figureId)
    if (f.state != 0 && f.buildingId == b.id && (f.type == type1 || f.type == type2)) {
        return 1
    } else {
        b.figureId = 0
        return 0
    }
}

/**
 * Проверяет наличие фигуры здания одного типа
 * (`has_figure_of_type`, `building/figure.c:79`).
 *
 * Точный перенос: `has_figure_of_types(b, type, 0)` — второй тип 0
 * ([FigureType.NONE]).
 *
 * @param b Здание
 * @param type Тип фигуры
 * @return 1, если фигура есть
 */
private fun hasFigureOfType(b: Building, type: FigureType): Int =
    hasFigureOfTypes(b, type, FigureType.NONE)

/**
 * Задержка создания фигуры по умолчанию (`default_spawn_delay`, `building/figure.c:84`).
 *
 * Точный перенос: таблица по проценту рабочих — `>= 100` → 3, `>= 75` → 7,
 * `>= 50` → 15, `>= 25` → 29, `>= 1` → 44, иначе 0.
 *
 * @param b Здание
 * @return Задержка создания (пока 0 — [workerPercentage] всегда 0)
 */
private fun defaultSpawnDelay(b: Building): Int {
    val pctWorkers = workerPercentage(b)
    if (pctWorkers >= 100) {
        return 3
    } else if (pctWorkers >= 75) {
        return 7
    } else if (pctWorkers >= 50) {
        return 15
    } else if (pctWorkers >= 25) {
        return 29
    } else if (pctWorkers >= 1) {
        return 44
    } else {
        return 0
    }
}

/**
 * Создаёт блуждающую фигуру здания (`create_roaming_figure`, `building/figure.c:102`).
 *
 * Точный перенос: [figureCreate] с [DirectionType.DIR_0_TOP],
 * [FIGURE_ACTION_125_ROAMING], привязка к зданию, запись `b->figure_id` и
 * инициализация блуждания.
 *
 * @param b Здание
 * @param x Координата X клетки появления
 * @param y Координата Y клетки появления
 * @param type Тип фигуры
 */
private fun createRoamingFigure(b: Building, x: Int, y: Int, type: FigureType) {
    val f = figureCreate(type, x, y, DirectionType.DIR_0_TOP)
    f.actionState = FIGURE_ACTION_125_ROAMING
    f.buildingId = b.id
    b.figureId = f.id
    figureMovementInitRoaming(f)
}

/**
 * Порождает патриция у дома (`spawn_patrician`, `building/figure.c:111`).
 *
 * Точный перенос: при доступе к дороге — инкремент `figure_spawn_delay`; при
 * `> 40` и `!spawned` — сброс задержки, создание [FigureType.PATRICIAN] с
 * [FIGURE_ACTION_125_ROAMING] в точке дороги и возврат 1 (иначе — возврат
 * [spawnPatrician] `spawned`). Флаг `spawned` — не более одного патриция на
 * такт на весь город.
 *
 * @param b Здание (дом)
 * @param spawned Флаг «патриций уже порождён на этом такте»
 * @return Обновлённый флаг `spawned` (1 — порождён)
 */
private fun spawnPatrician(b: Building, spawned: Int): Int {
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > 40 && spawned == 0) {
            b.figureSpawnDelay = 0
            val f = figureCreate(FigureType.PATRICIAN, road.x, road.y, DirectionType.DIR_4_BOTTOM)
            f.actionState = FIGURE_ACTION_125_ROAMING
            f.buildingId = b.id
            figureMovementInitRoaming(f)
            return 1
        }
    }
    return spawned
}

/**
 * Порождает фигуры склада (`spawn_figure_warehouse`, `building/figure.c:128`).
 *
 * Точный перенос: [checkLaborProblem]; копирование оверлея проблемы на 8
 * частей склада через [buildingNext]; при доступе к дороге (размера `b->size`
 * или 3) — [spawnLaborSeeker] с порогом 100, проверка кладовщика, задача
 * [buildingWarehouseDetermineWorkerTask]: при [WAREHOUSE_TASK_GETTING] —
 * `resource_id = RESOURCE_NONE` и `collecting_item_id = resource`, иначе
 * `resource_id = resource`.
 *
 * @param b Здание склада
 */
private fun spawnFigureWarehouse(b: Building) {
    checkLaborProblem(b)
    var space = b
    for (i in 0 until 8) {
        space = buildingNext(space)
        if (space.id != 0) {
            space.showOnProblemOverlay = b.showOnProblemOverlay
        }
    }
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0 ||
        mapHasRoadAccess(b.x, b.y, 3, road) != 0
    ) {
        spawnLaborSeeker(b, road.x, road.y, 100)
        if (hasFigureOfType(b, FigureType.WAREHOUSEMAN) != 0) {
            return
        }
        val taskResult = buildingWarehouseDetermineWorkerTask(b)
        if (taskResult.task != WAREHOUSE_TASK_NONE) {
            val f = figureCreate(FigureType.WAREHOUSEMAN, road.x, road.y, DirectionType.DIR_4_BOTTOM)
            f.actionState = FIGURE_ACTION_50_WAREHOUSEMAN_CREATED
            if (taskResult.task == WAREHOUSE_TASK_GETTING) {
                f.resourceId = ResourceType.NONE.value
                f.collectingItemId = taskResult.resource
            } else {
                f.resourceId = taskResult.resource
            }
            b.figureId = f.id
            f.buildingId = b.id
        }
    }
}

/**
 * Порождает фигуры зернохранилища (`spawn_figure_granary`, `building/figure.c:162`).
 *
 * Точный перенос: [checkLaborProblem]; при дороге зернохранилища
 * ([mapHasRoadAccessGranary]) — [spawnLaborSeeker] с порогом 100, проверка
 * кладовщика, задача [buildingGranaryDetermineWorkerTask] — при
 * `!= GRANARY_TASK_NONE` создание [FigureType.WAREHOUSEMAN] с
 * `resource_id = task`.
 *
 * @param b Здание зернохранилища
 */
private fun spawnFigureGranary(b: Building) {
    checkLaborProblem(b)
    val road = MapPoint()
    if (mapHasRoadAccessGranary(b.x, b.y, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 100)
        if (hasFigureOfType(b, FigureType.WAREHOUSEMAN) != 0) {
            return
        }
        val task = buildingGranaryDetermineWorkerTask(b)
        if (task != GRANARY_TASK_NONE) {
            val f = figureCreate(FigureType.WAREHOUSEMAN, road.x, road.y, DirectionType.DIR_4_BOTTOM)
            f.actionState = FIGURE_ACTION_50_WAREHOUSEMAN_CREATED
            f.resourceId = task
            b.figureId = f.id
            f.buildingId = b.id
        }
    }
}

/**
 * Порождает фигуры башни (`spawn_figure_tower`, `building/figure.c:182`).
 *
 * Точный перенос: [checkLaborProblem]; при дороге — [spawnLaborSeeker] с
 * порогом 50, при `num_workers <= 0` — выход; при `!figure_id4 && figure_id`
 * (есть стражник, нет баллисты) — создание [FigureType.BALLISTA] с
 * [FIGURE_ACTION_180_BALLISTA_CREATED]; discarded-result вызов
 * [hasFigureOfType](`FIGURE_TOWER_SENTRY`) — ради очистки устаревшего
 * `figure_id`; при `figure_id <= 0` — запрос стражника
 * ([buildingBarracksRequestTowerSentry]).
 *
 * @param b Здание башни
 */
private fun spawnFigureTower(b: Building) {
    checkLaborProblem(b)
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 50)
        if (b.numWorkers <= 0) {
            return
        }
        if (b.figureId4 == 0 && b.figureId != 0) { // has sentry but no ballista -> create
            val f = figureCreate(FigureType.BALLISTA, b.x, b.y, DirectionType.DIR_0_TOP)
            b.figureId4 = f.id
            f.buildingId = b.id
            f.actionState = FIGURE_ACTION_180_BALLISTA_CREATED
        }
        // Discarded result: вызов ради очистки устаревшего figure_id.
        hasFigureOfType(b, FigureType.TOWER_SENTRY)
        if (b.figureId <= 0) {
            buildingBarracksRequestTowerSentry()
        }
    }
}

/**
 * Порождает фигуры инженерного поста (`spawn_figure_engineers_post`, `building/figure.c:204`).
 *
 * Точный перенос: [checkLaborProblem]; при отсутствии инженера и доступе к
 * дороге — [spawnLaborSeeker] с порогом 100, таблица задержек 0/1/3/7/15
 * (при 0% — выход), инкремент `figure_spawn_delay`, при превышении — сброс и
 * создание [FigureType.ENGINEER] с [FIGURE_ACTION_60_ENGINEER_CREATED].
 *
 * @param b Здание инженерного поста
 */
private fun spawnFigureEngineersPost(b: Building) {
    checkLaborProblem(b)
    if (hasFigureOfType(b, FigureType.ENGINEER) != 0) {
        return
    }
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 100)
        val pctWorkers = workerPercentage(b)
        val spawnDelay: Int
        if (pctWorkers >= 100) {
            spawnDelay = 0
        } else if (pctWorkers >= 75) {
            spawnDelay = 1
        } else if (pctWorkers >= 50) {
            spawnDelay = 3
        } else if (pctWorkers >= 25) {
            spawnDelay = 7
        } else if (pctWorkers >= 1) {
            spawnDelay = 15
        } else {
            return
        }
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > spawnDelay) {
            b.figureSpawnDelay = 0
            val f = figureCreate(FigureType.ENGINEER, road.x, road.y, DirectionType.DIR_0_TOP)
            f.actionState = FIGURE_ACTION_60_ENGINEER_CREATED
            f.buildingId = b.id
            b.figureId = f.id
        }
    }
}

/**
 * Порождает фигуры префектуры (`spawn_figure_prefecture`, `building/figure.c:239`).
 *
 * Точный перенос: аналогично [spawnFigureEngineersPost] — таблица задержек
 * 0/1/3/7/15, создание [FigureType.PREFECT] с
 * [FIGURE_ACTION_70_PREFECT_CREATED].
 *
 * @param b Здание префектуры
 */
private fun spawnFigurePrefecture(b: Building) {
    checkLaborProblem(b)
    if (hasFigureOfType(b, FigureType.PREFECT) != 0) {
        return
    }
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 100)
        val pctWorkers = workerPercentage(b)
        val spawnDelay: Int
        if (pctWorkers >= 100) {
            spawnDelay = 0
        } else if (pctWorkers >= 75) {
            spawnDelay = 1
        } else if (pctWorkers >= 50) {
            spawnDelay = 3
        } else if (pctWorkers >= 25) {
            spawnDelay = 7
        } else if (pctWorkers >= 1) {
            spawnDelay = 15
        } else {
            return
        }
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > spawnDelay) {
            b.figureSpawnDelay = 0
            val f = figureCreate(FigureType.PREFECT, road.x, road.y, DirectionType.DIR_0_TOP)
            f.actionState = FIGURE_ACTION_70_PREFECT_CREATED
            f.buildingId = b.id
            b.figureId = f.id
        }
    }
}

/**
 * Порождает фигуры колонии артистов (`spawn_figure_actor_colony`, `building/figure.c:274`).
 *
 * Точный перенос: [checkLaborProblem]; при дороге — [spawnLaborSeeker] с
 * порогом 50, [defaultSpawnDelay] (при 0 — выход), создание [FigureType.ACTOR]
 * с [FIGURE_ACTION_90_ENTERTAINER_AT_SCHOOL_CREATED].
 *
 * @param b Здание колонии артистов
 */
private fun spawnFigureActorColony(b: Building) {
    checkLaborProblem(b)
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 50)
        val spawnDelay = defaultSpawnDelay(b)
        if (spawnDelay == 0) {
            return
        }
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > spawnDelay) {
            b.figureSpawnDelay = 0
            val f = figureCreate(FigureType.ACTOR, road.x, road.y, DirectionType.DIR_0_TOP)
            f.actionState = FIGURE_ACTION_90_ENTERTAINER_AT_SCHOOL_CREATED
            f.buildingId = b.id
            b.figureId = f.id
        }
    }
}

/**
 * Порождает фигуры школы гладиаторов (`spawn_figure_gladiator_school`, `building/figure.c:295`).
 *
 * Точный перенос: аналогично [spawnFigureActorColony] — создание
 * [FigureType.GLADIATOR] с [FIGURE_ACTION_90_ENTERTAINER_AT_SCHOOL_CREATED].
 *
 * @param b Здание школы гладиаторов
 */
private fun spawnFigureGladiatorSchool(b: Building) {
    checkLaborProblem(b)
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 50)
        val spawnDelay = defaultSpawnDelay(b)
        if (spawnDelay == 0) {
            return
        }
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > spawnDelay) {
            b.figureSpawnDelay = 0
            val f = figureCreate(FigureType.GLADIATOR, road.x, road.y, DirectionType.DIR_0_TOP)
            f.actionState = FIGURE_ACTION_90_ENTERTAINER_AT_SCHOOL_CREATED
            f.buildingId = b.id
            b.figureId = f.id
        }
    }
}

/**
 * Порождает фигуры дома львов (`spawn_figure_lion_house`, `building/figure.c:316`).
 *
 * Точный перенос: [checkLaborProblem]; при дороге — [spawnLaborSeeker] с
 * порогом 50, таблица задержек 5/10/20/35/60 (при 0% — выход), создание
 * [FigureType.LION_TAMER] с [FIGURE_ACTION_90_ENTERTAINER_AT_SCHOOL_CREATED].
 *
 * @param b Здание дома львов
 */
private fun spawnFigureLionHouse(b: Building) {
    checkLaborProblem(b)
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 50)
        val pctWorkers = workerPercentage(b)
        val spawnDelay: Int
        if (pctWorkers >= 100) {
            spawnDelay = 5
        } else if (pctWorkers >= 75) {
            spawnDelay = 10
        } else if (pctWorkers >= 50) {
            spawnDelay = 20
        } else if (pctWorkers >= 25) {
            spawnDelay = 35
        } else if (pctWorkers >= 1) {
            spawnDelay = 60
        } else {
            return
        }
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > spawnDelay) {
            b.figureSpawnDelay = 0
            val f = figureCreate(FigureType.LION_TAMER, road.x, road.y, DirectionType.DIR_0_TOP)
            f.actionState = FIGURE_ACTION_90_ENTERTAINER_AT_SCHOOL_CREATED
            f.buildingId = b.id
            b.figureId = f.id
        }
    }
}

/**
 * Порождает фигуры колесничного мастера (`spawn_figure_chariot_maker`, `building/figure.c:348`).
 *
 * Точный перенос: [checkLaborProblem]; при дороге — [spawnLaborSeeker] с
 * порогом 50, таблица задержек 7/15/30/60/90 (при 0% — выход), создание
 * [FigureType.CHARIOTEER] с [FIGURE_ACTION_90_ENTERTAINER_AT_SCHOOL_CREATED].
 *
 * @param b Здание колесничного мастера
 */
private fun spawnFigureChariotMaker(b: Building) {
    checkLaborProblem(b)
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 50)
        val pctWorkers = workerPercentage(b)
        val spawnDelay: Int
        if (pctWorkers >= 100) {
            spawnDelay = 7
        } else if (pctWorkers >= 75) {
            spawnDelay = 15
        } else if (pctWorkers >= 50) {
            spawnDelay = 30
        } else if (pctWorkers >= 25) {
            spawnDelay = 60
        } else if (pctWorkers >= 1) {
            spawnDelay = 90
        } else {
            return
        }
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > spawnDelay) {
            b.figureSpawnDelay = 0
            val f = figureCreate(FigureType.CHARIOTEER, road.x, road.y, DirectionType.DIR_0_TOP)
            f.actionState = FIGURE_ACTION_90_ENTERTAINER_AT_SCHOOL_CREATED
            f.buildingId = b.id
            b.figureId = f.id
        }
    }
}

/**
 * Порождает фигуры амфитеатра (`spawn_figure_amphitheater`, `building/figure.c:380`).
 *
 * Точный перенос: [checkLaborProblem]; при наличии артиста/гладиатора —
 * выход; при дороге — [generateLaborSeeker] при `houses_covered <= 50` или
 * обоих `days1/days2 <= 0`, таблица задержек 3/7/15/29/44 (при 0% — выход),
 * создание [FigureType.GLADIATOR] при `days1 > 0` иначе [FigureType.ACTOR] с
 * [FIGURE_ACTION_94_ENTERTAINER_ROAMING] и инициализацией блуждания.
 *
 * @param b Здание амфитеатра
 */
private fun spawnFigureAmphitheater(b: Building) {
    checkLaborProblem(b)
    if (hasFigureOfTypes(b, FigureType.ACTOR, FigureType.GLADIATOR) != 0) {
        return
    }
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        val entertainment = b.data.entertainment ?: EntertainmentData()
        if (b.housesCovered <= 50 ||
            (entertainment.days1 <= 0 && entertainment.days2 <= 0)
        ) {
            generateLaborSeeker(b, road.x, road.y)
        }
        val pctWorkers = workerPercentage(b)
        val spawnDelay: Int
        if (pctWorkers >= 100) {
            spawnDelay = 3
        } else if (pctWorkers >= 75) {
            spawnDelay = 7
        } else if (pctWorkers >= 50) {
            spawnDelay = 15
        } else if (pctWorkers >= 25) {
            spawnDelay = 29
        } else if (pctWorkers >= 1) {
            spawnDelay = 44
        } else {
            return
        }
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > spawnDelay) {
            b.figureSpawnDelay = 0
            val f: Figure
            if (entertainment.days1 > 0) {
                f = figureCreate(FigureType.GLADIATOR, road.x, road.y, DirectionType.DIR_0_TOP)
            } else {
                f = figureCreate(FigureType.ACTOR, road.x, road.y, DirectionType.DIR_0_TOP)
            }
            f.actionState = FIGURE_ACTION_94_ENTERTAINER_ROAMING
            f.buildingId = b.id
            b.figureId = f.id
            figureMovementInitRoaming(f)
        }
    }
}

/**
 * Порождает фигуры театра (`spawn_figure_theater`, `building/figure.c:424`).
 *
 * Точный перенос: [checkLaborProblem]; при наличии артиста — выход; при
 * дороге — [generateLaborSeeker] при `houses_covered <= 50` или `days1 <= 0`,
 * [defaultSpawnDelay] (при 0 — выход), создание [FigureType.ACTOR] с
 * [FIGURE_ACTION_94_ENTERTAINER_ROAMING] и инициализацией блуждания.
 *
 * @param b Здание театра
 */
private fun spawnFigureTheater(b: Building) {
    checkLaborProblem(b)
    if (hasFigureOfType(b, FigureType.ACTOR) != 0) {
        return
    }
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        val entertainment = b.data.entertainment ?: EntertainmentData()
        if (b.housesCovered <= 50 || entertainment.days1 <= 0) {
            generateLaborSeeker(b, road.x, road.y)
        }
        val spawnDelay = defaultSpawnDelay(b)
        if (spawnDelay == 0) {
            return
        }
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > spawnDelay) {
            b.figureSpawnDelay = 0
            val f = figureCreate(FigureType.ACTOR, road.x, road.y, DirectionType.DIR_0_TOP)
            f.actionState = FIGURE_ACTION_94_ENTERTAINER_ROAMING
            f.buildingId = b.id
            b.figureId = f.id
            figureMovementInitRoaming(f)
        }
    }
}
/**
 * Порождает фигуры ипподрома (`spawn_figure_hippodrome`, `building/figure.c:451`).
 *
 * Точный перенос: [checkLaborProblem]; при `prev_part_building_id` — выход
 * (часть ипподрома); копирование оверлея на 2 части через [buildingNext];
 * при наличии колесничего — выход; при дороге ипподрома
 * ([mapHasRoadAccessHippodrome]) — [generateLaborSeeker] при
 * `houses_covered <= 50` или `days1 <= 0`, таблица задержек 7/15/30/50/80
 * (при 0% — выход), создание [FigureType.CHARIOTEER] с
 * [FIGURE_ACTION_94_ENTERTAINER_ROAMING]; при отсутствии гонок
 * ([cityEntertainmentHippodromeHasRace]) — две мини-лошади
 * [FigureType.HIPPODROME_HORSES] в `(b.x + 2, b.y + 1)`/`(b.x + 2, b.y + 2)`
 * с `resource_id` 0/1, `speed_multiplier` 3/2, [DirectionType.DIR_2_RIGHT];
 * при `days1 > 0` — сообщение [MESSAGE_WORKING_HIPPODROME].
 *
 * @param b Здание ипподрома
 */
private fun spawnFigureHippodrome(b: Building) {
    checkLaborProblem(b)
    if (b.prevPartBuildingId != 0) {
        return
    }
    var part = b
    for (i in 0 until 2) {
        part = buildingNext(part)
        if (part.id != 0) {
            part.showOnProblemOverlay = b.showOnProblemOverlay
        }
    }
    if (hasFigureOfType(b, FigureType.CHARIOTEER) != 0) {
        return
    }
    val road = MapPoint()
    if (mapHasRoadAccessHippodrome(b.x, b.y, road) != 0) {
        val entertainment = b.data.entertainment ?: EntertainmentData()
        if (b.housesCovered <= 50 || entertainment.days1 <= 0) {
            generateLaborSeeker(b, road.x, road.y)
        }
        val pctWorkers = workerPercentage(b)
        val spawnDelay: Int
        if (pctWorkers >= 100) {
            spawnDelay = 7
        } else if (pctWorkers >= 75) {
            spawnDelay = 15
        } else if (pctWorkers >= 50) {
            spawnDelay = 30
        } else if (pctWorkers >= 25) {
            spawnDelay = 50
        } else if (pctWorkers >= 1) {
            spawnDelay = 80
        } else {
            return
        }
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > spawnDelay) {
            b.figureSpawnDelay = 0
            val f = figureCreate(FigureType.CHARIOTEER, road.x, road.y, DirectionType.DIR_0_TOP)
            f.actionState = FIGURE_ACTION_94_ENTERTAINER_ROAMING
            f.buildingId = b.id
            b.figureId = f.id
            figureMovementInitRoaming(f)

            if (cityEntertainmentHippodromeHasRace() == 0) {
                // create mini-horses
                val horse1 = figureCreate(FigureType.HIPPODROME_HORSES, b.x + 2, b.y + 1, DirectionType.DIR_2_RIGHT)
                horse1.actionState = FIGURE_ACTION_200_HIPPODROME_HORSE_CREATED
                horse1.buildingId = b.id
                horse1.resourceId = 0
                horse1.speedMultiplier = 3

                val horse2 = figureCreate(FigureType.HIPPODROME_HORSES, b.x + 2, b.y + 2, DirectionType.DIR_2_RIGHT)
                horse2.actionState = FIGURE_ACTION_200_HIPPODROME_HORSE_CREATED
                horse2.buildingId = b.id
                horse2.resourceId = 1
                horse2.speedMultiplier = 2

                if (entertainment.days1 > 0) {
                    if (cityEntertainmentShowMessageHippodrome() != 0) {
                        cityMessagePost(1, MESSAGE_WORKING_HIPPODROME, 0, 0)
                    }
                }
            }
        }
    }
}

/**
 * Порождает фигуры колизея (`spawn_figure_colosseum`, `building/figure.c:520`).
 *
 * Точный перенос: [checkLaborProblem]; при наличии гладиатора/льволова —
 * выход; при дороге — [generateLaborSeeker] при `houses_covered <= 50` или
 * обоих `days1/days2 <= 0`, таблица задержек 6/12/20/40/70 (при 0% — выход),
 * создание [FigureType.LION_TAMER] при `days1 > 0` иначе [FigureType.GLADIATOR]
 * с [FIGURE_ACTION_94_ENTERTAINER_ROAMING]; при любом nonzero `days1/days2` —
 * сообщение [MESSAGE_WORKING_COLOSSEUM].
 *
 * @param b Здание колизея
 */
private fun spawnFigureColosseum(b: Building) {
    checkLaborProblem(b)
    if (hasFigureOfTypes(b, FigureType.GLADIATOR, FigureType.LION_TAMER) != 0) {
        return
    }
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        val entertainment = b.data.entertainment ?: EntertainmentData()
        if (b.housesCovered <= 50 ||
            (entertainment.days1 <= 0 && entertainment.days2 <= 0)
        ) {
            generateLaborSeeker(b, road.x, road.y)
        }
        val pctWorkers = workerPercentage(b)
        val spawnDelay: Int
        if (pctWorkers >= 100) {
            spawnDelay = 6
        } else if (pctWorkers >= 75) {
            spawnDelay = 12
        } else if (pctWorkers >= 50) {
            spawnDelay = 20
        } else if (pctWorkers >= 25) {
            spawnDelay = 40
        } else if (pctWorkers >= 1) {
            spawnDelay = 70
        } else {
            return
        }
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > spawnDelay) {
            b.figureSpawnDelay = 0
            val f: Figure
            if (entertainment.days1 > 0) {
                f = figureCreate(FigureType.LION_TAMER, road.x, road.y, DirectionType.DIR_0_TOP)
            } else {
                f = figureCreate(FigureType.GLADIATOR, road.x, road.y, DirectionType.DIR_0_TOP)
            }
            f.actionState = FIGURE_ACTION_94_ENTERTAINER_ROAMING
            f.buildingId = b.id
            b.figureId = f.id
            figureMovementInitRoaming(f)
            if (entertainment.days1 > 0 || entertainment.days2 > 0) {
                if (cityEntertainmentShowMessageColosseum() != 0) {
                    cityMessagePost(1, MESSAGE_WORKING_COLOSSEUM, 0, 0)
                }
            }
        }
    }
}

/**
 * Выставляет графику рынка (`set_market_graphic`, `building/figure.c:569`).
 *
 * Точный перенос: при `state != BUILDING_STATE_IN_USE` — выход; при
 * привлекательности `<= 30` — [GROUP_BUILDING_MARKET], иначе
 * [GROUP_BUILDING_MARKET_FANCY] через [mapBuildingTilesAdd] с
 * [TERRAIN_BUILDING].
 *
 * Заглушка-последствие: [mapDesirabilityGet] всегда возвращает 0 — графика
 * всегда «неизящная» до переноса `map/desirability.c`.
 *
 * @param b Здание рынка
 */
private fun setMarketGraphic(b: Building) {
    if (b.state != BuildingState.IN_USE.value) {
        return
    }
    if (mapDesirabilityGet(b.gridOffset) <= 30) {
        mapBuildingTilesAdd(b.id, b.x, b.y, b.size,
            imageGroup(GROUP_BUILDING_MARKET), TERRAIN_BUILDING)
    } else {
        mapBuildingTilesAdd(b.id, b.x, b.y, b.size,
            imageGroup(GROUP_BUILDING_MARKET_FANCY), TERRAIN_BUILDING)
    }
}

/**
 * Порождает фигуры рынка (`spawn_figure_market`, `building/figure.c:583`).
 *
 * Точный перенос: [setMarketGraphic] + [checkLaborProblem]; при дороге —
 * [spawnLaborSeeker] с порогом 50, таблица задержек 2/5/10/20/30 (при 0% —
 * выход); торговец: при отсутствии [FigureType.MARKET_TRADER] — инкремент
 * задержки, при `<= spawn_delay` — выход из функции, иначе сброс и
 * [createRoamingFigure]; покупатель: валидация `figure_id2` (alive и
 * [FigureType.MARKET_BUYER]/[FigureType.LABOR_SEEKER]) иначе при пустом
 * `figure_id2` — повторный discarded-result [mapHasRoadAccess] (ради свежего
 * `road`), [buildingMarketGetStorageDestination], создание
 * [FigureType.MARKET_BUYER] с [FIGURE_ACTION_145_MARKET_BUYER_GOING_TO_STORAGE],
 * `collecting_item_id = fetch_inventory_id`, точка назначения — дорога склада
 * (размера `b_dst->size` или 3) иначе [FIGURE_ACTION_146_MARKET_BUYER_RETURNING]
 * с точкой на месте.
 *
 * @param b Здание рынка
 */
private fun spawnFigureMarket(b: Building) {
    setMarketGraphic(b)
    checkLaborProblem(b)
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 50)
        val pctWorkers = workerPercentage(b)
        val spawnDelay: Int
        if (pctWorkers >= 100) {
            spawnDelay = 2
        } else if (pctWorkers >= 75) {
            spawnDelay = 5
        } else if (pctWorkers >= 50) {
            spawnDelay = 10
        } else if (pctWorkers >= 25) {
            spawnDelay = 20
        } else if (pctWorkers >= 1) {
            spawnDelay = 30
        } else {
            return
        }
        // market trader
        if (hasFigureOfType(b, FigureType.MARKET_TRADER) == 0) {
            b.figureSpawnDelay++
            if (b.figureSpawnDelay <= spawnDelay) {
                return
            }
            b.figureSpawnDelay = 0
            createRoamingFigure(b, road.x, road.y, FigureType.MARKET_TRADER)
        }
        // market buyer or labor seeker
        if (b.figureId2 != 0) {
            val f = figureGet(b.figureId2)
            if (f.state != FIGURE_STATE_ALIVE || (f.type != FigureType.MARKET_BUYER && f.type != FigureType.LABOR_SEEKER)) {
                b.figureId2 = 0
            }
        } else {
            // Discarded result: повторный вызов ради свежего road.
            mapHasRoadAccess(b.x, b.y, b.size, road)
            val dstBuildingId = buildingMarketGetStorageDestination(b)
            if (dstBuildingId > 0) {
                val f = figureCreate(FigureType.MARKET_BUYER, road.x, road.y, DirectionType.DIR_0_TOP)
                f.actionState = FIGURE_ACTION_145_MARKET_BUYER_GOING_TO_STORAGE
                f.buildingId = b.id
                b.figureId2 = f.id
                f.destinationBuildingId = dstBuildingId
                f.collectingItemId = (b.data.market ?: MarketData()).fetchInventoryId
                val bDst = buildingGet(dstBuildingId)
                if (mapHasRoadAccess(bDst.x, bDst.y, bDst.size, road) != 0 ||
                    mapHasRoadAccess(bDst.x, bDst.y, 3, road) != 0
                ) {
                    f.destinationX = road.x
                    f.destinationY = road.y
                } else {
                    f.actionState = FIGURE_ACTION_146_MARKET_BUYER_RETURNING
                    f.destinationX = f.x
                    f.destinationY = f.y
                }
            }
        }
    }
}

/**
 * Выставляет графику бани (`set_bathhouse_graphic`, `building/figure.c:645`).
 *
 * Точный перенос: при `state != BUILDING_STATE_IN_USE` — выход; выставляет
 * `has_water_access` по наличию [TERRAIN_RESERVOIR_RANGE] в области
 * ([mapTerrainExistsTileInAreaWithType]); при воде и рабочих —
 * [GROUP_BUILDING_BATHHOUSE_WATER]/[GROUP_BUILDING_BATHHOUSE_FANCY_WATER]
 * (по привлекательности `<= 30`), иначе
 * [GROUP_BUILDING_BATHHOUSE_NO_WATER]/[GROUP_BUILDING_BATHHOUSE_FANCY_NO_WATER].
 *
 * Заглушка-последствие: [mapDesirabilityGet] всегда возвращает 0 — графика
 * всегда «неизящная» до переноса `map/desirability.c`;
 * [mapTerrainExistsTileInAreaWithType] всегда 0 — воды нет.
 *
 * @param b Здание бани
 */
private fun setBathhouseGraphic(b: Building) {
    if (b.state != BuildingState.IN_USE.value) {
        return
    }
    if (mapTerrainExistsTileInAreaWithType(b.x, b.y, b.size, TERRAIN_RESERVOIR_RANGE) != 0) {
        b.hasWaterAccess = true
    } else {
        b.hasWaterAccess = false
    }
    if (b.hasWaterAccess && b.numWorkers != 0) {
        if (mapDesirabilityGet(b.gridOffset) <= 30) {
            mapBuildingTilesAdd(b.id, b.x, b.y, b.size,
                imageGroup(GROUP_BUILDING_BATHHOUSE_WATER), TERRAIN_BUILDING)
        } else {
            mapBuildingTilesAdd(b.id, b.x, b.y, b.size,
                imageGroup(GROUP_BUILDING_BATHHOUSE_FANCY_WATER), TERRAIN_BUILDING)
        }
    } else {
        if (mapDesirabilityGet(b.gridOffset) <= 30) {
            mapBuildingTilesAdd(b.id, b.x, b.y, b.size,
                imageGroup(GROUP_BUILDING_BATHHOUSE_NO_WATER), TERRAIN_BUILDING)
        } else {
            mapBuildingTilesAdd(b.id, b.x, b.y, b.size,
                imageGroup(GROUP_BUILDING_BATHHOUSE_FANCY_NO_WATER), TERRAIN_BUILDING)
        }
    }
}

/**
 * Порождает фигуры бани (`spawn_figure_bathhouse`, `building/figure.c:674`).
 *
 * Точный перенос: [setBathhouseGraphic] + [checkLaborProblem]; при отсутствии
 * воды — `show_on_problem_overlay = 2`; при наличии работника — выход; при
 * дороге и воде — [spawnLaborSeeker] с порогом 50, [defaultSpawnDelay] (при 0
 * — выход), [createRoamingFigure] с [FigureType.BATHHOUSE_WORKER].
 *
 * @param b Здание бани
 */
private fun spawnFigureBathhouse(b: Building) {
    setBathhouseGraphic(b)
    checkLaborProblem(b)
    if (!b.hasWaterAccess) {
        b.showOnProblemOverlay = 2
    }
    if (hasFigureOfType(b, FigureType.BATHHOUSE_WORKER) != 0) {
        return
    }
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0 && b.hasWaterAccess) {
        spawnLaborSeeker(b, road.x, road.y, 50)
        val spawnDelay = defaultSpawnDelay(b)
        if (spawnDelay == 0) {
            return
        }
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > spawnDelay) {
            b.figureSpawnDelay = 0
            createRoamingFigure(b, road.x, road.y, FigureType.BATHHOUSE_WORKER)
        }
    }
}

/**
 * Порождает фигуры школы (`spawn_figure_school`, `building/figure.c:699`).
 *
 * Точный перенос: [checkLaborProblem]; при наличии ребёнка — выход; при
 * дороге — [spawnLaborSeeker] с порогом 50, [defaultSpawnDelay] (при 0 —
 * выход), создание 4 детей [FigureType.SCHOOL_CHILD] с
 * [FIGURE_ACTION_125_ROAMING] (только у первого — `b->figure_id`).
 *
 * @param b Здание школы
 */
private fun spawnFigureSchool(b: Building) {
    checkLaborProblem(b)
    if (hasFigureOfType(b, FigureType.SCHOOL_CHILD) != 0) {
        return
    }
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 50)
        val spawnDelay = defaultSpawnDelay(b)
        if (spawnDelay == 0) {
            return
        }
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > spawnDelay) {
            b.figureSpawnDelay = 0

            val child1 = figureCreate(FigureType.SCHOOL_CHILD, road.x, road.y, DirectionType.DIR_0_TOP)
            child1.actionState = FIGURE_ACTION_125_ROAMING
            child1.buildingId = b.id
            b.figureId = child1.id
            figureMovementInitRoaming(child1)

            val child2 = figureCreate(FigureType.SCHOOL_CHILD, road.x, road.y, DirectionType.DIR_0_TOP)
            child2.actionState = FIGURE_ACTION_125_ROAMING
            child2.buildingId = b.id
            figureMovementInitRoaming(child2)

            val child3 = figureCreate(FigureType.SCHOOL_CHILD, road.x, road.y, DirectionType.DIR_0_TOP)
            child3.actionState = FIGURE_ACTION_125_ROAMING
            child3.buildingId = b.id
            figureMovementInitRoaming(child3)

            val child4 = figureCreate(FigureType.SCHOOL_CHILD, road.x, road.y, DirectionType.DIR_0_TOP)
            child4.actionState = FIGURE_ACTION_125_ROAMING
            child4.buildingId = b.id
            figureMovementInitRoaming(child4)
        }
    }
}

/**
 * Порождает фигуры библиотеки (`spawn_figure_library`, `building/figure.c:740`).
 *
 * Точный перенос: [checkLaborProblem]; при наличии библиотекаря — выход; при
 * дороге — [spawnLaborSeeker] с порогом 50, [defaultSpawnDelay] (при 0 —
 * выход), [createRoamingFigure] с [FigureType.LIBRARIAN].
 *
 * @param b Здание библиотеки
 */
private fun spawnFigureLibrary(b: Building) {
    checkLaborProblem(b)
    if (hasFigureOfType(b, FigureType.LIBRARIAN) != 0) {
        return
    }
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 50)
        val spawnDelay = defaultSpawnDelay(b)
        if (spawnDelay == 0) {
            return
        }
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > spawnDelay) {
            b.figureSpawnDelay = 0
            createRoamingFigure(b, road.x, road.y, FigureType.LIBRARIAN)
        }
    }
}

/**
 * Порождает фигуры академии (`spawn_figure_academy`, `building/figure.c:761`).
 *
 * Точный перенос: [checkLaborProblem]; при наличии учителя — выход; при
 * дороге — [spawnLaborSeeker] с порогом 50, [defaultSpawnDelay] (при 0 —
 * выход), [createRoamingFigure] с [FigureType.TEACHER].
 *
 * @param b Здание академии
 */
private fun spawnFigureAcademy(b: Building) {
    checkLaborProblem(b)
    if (hasFigureOfType(b, FigureType.TEACHER) != 0) {
        return
    }
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 50)
        val spawnDelay = defaultSpawnDelay(b)
        if (spawnDelay == 0) {
            return
        }
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > spawnDelay) {
            b.figureSpawnDelay = 0
            createRoamingFigure(b, road.x, road.y, FigureType.TEACHER)
        }
    }
}

/**
 * Порождает фигуры парикмахерской (`spawn_figure_barber`, `building/figure.c:782`).
 *
 * Точный перенос: [checkLaborProblem]; при наличии парикмахера — выход; при
 * дороге — [spawnLaborSeeker] с порогом 50, [defaultSpawnDelay] (при 0 —
 * выход), [createRoamingFigure] с [FigureType.BARBER].
 *
 * @param b Здание парикмахерской
 */
private fun spawnFigureBarber(b: Building) {
    checkLaborProblem(b)
    if (hasFigureOfType(b, FigureType.BARBER) != 0) {
        return
    }
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 50)
        val spawnDelay = defaultSpawnDelay(b)
        if (spawnDelay == 0) {
            return
        }
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > spawnDelay) {
            b.figureSpawnDelay = 0
            createRoamingFigure(b, road.x, road.y, FigureType.BARBER)
        }
    }
}

/**
 * Порождает фигуры врача (`spawn_figure_doctor`, `building/figure.c:803`).
 *
 * Точный перенос: [checkLaborProblem]; при наличии врача — выход; при дороге
 * — [spawnLaborSeeker] с порогом 50, [defaultSpawnDelay] (при 0 — выход),
 * [createRoamingFigure] с [FigureType.DOCTOR].
 *
 * @param b Здание врача
 */
private fun spawnFigureDoctor(b: Building) {
    checkLaborProblem(b)
    if (hasFigureOfType(b, FigureType.DOCTOR) != 0) {
        return
    }
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 50)
        val spawnDelay = defaultSpawnDelay(b)
        if (spawnDelay == 0) {
            return
        }
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > spawnDelay) {
            b.figureSpawnDelay = 0
            createRoamingFigure(b, road.x, road.y, FigureType.DOCTOR)
        }
    }
}

/**
 * Порождает фигуры госпиталя (`spawn_figure_hospital`, `building/figure.c:824`).
 *
 * Точный перенос: [checkLaborProblem]; при наличии хирурга — выход; при
 * дороге — [spawnLaborSeeker] с порогом 50, [defaultSpawnDelay] (при 0 —
 * выход), [createRoamingFigure] с [FigureType.SURGEON].
 *
 * @param b Здание госпиталя
 */
private fun spawnFigureHospital(b: Building) {
    checkLaborProblem(b)
    if (hasFigureOfType(b, FigureType.SURGEON) != 0) {
        return
    }
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 50)
        val spawnDelay = defaultSpawnDelay(b)
        if (spawnDelay == 0) {
            return
        }
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > spawnDelay) {
            b.figureSpawnDelay = 0
            createRoamingFigure(b, road.x, road.y, FigureType.SURGEON)
        }
    }
}

/**
 * Порождает фигуры храма (`spawn_figure_temple`, `building/figure.c:845`).
 *
 * Точный перенос: [checkLaborProblem]; при наличии жреца — выход; при дороге
 * — [spawnLaborSeeker] с порогом 50, таблица задержек: при
 * `model_get_building(b->type)->laborers <= 0` — 7, иначе по проценту
 * рабочих 3/7/10/15/20 (при 0% — выход), [createRoamingFigure] с
 * [FigureType.PRIEST].
 *
 * @param b Здание храма
 */
private fun spawnFigureTemple(b: Building) {
    checkLaborProblem(b)
    if (hasFigureOfType(b, FigureType.PRIEST) != 0) {
        return
    }
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 50)
        val pctWorkers = workerPercentage(b)
        val spawnDelay: Int
        if (ModelRegistry.modelGetBuilding(b.type).laborers <= 0) {
            spawnDelay = 7
        } else if (pctWorkers >= 100) {
            spawnDelay = 3
        } else if (pctWorkers >= 75) {
            spawnDelay = 7
        } else if (pctWorkers >= 50) {
            spawnDelay = 10
        } else if (pctWorkers >= 25) {
            spawnDelay = 15
        } else if (pctWorkers >= 1) {
            spawnDelay = 20
        } else {
            return
        }
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > spawnDelay) {
            b.figureSpawnDelay = 0
            createRoamingFigure(b, road.x, road.y, FigureType.PRIEST)
        }
    }
}

/**
 * Выставляет графику сената (`set_senate_graphic`, `building/figure.c:879`).
 *
 * Точный перенос: при `state != BUILDING_STATE_IN_USE` — выход; при
 * привлекательности `<= 30` — [GROUP_BUILDING_SENATE], иначе
 * [GROUP_BUILDING_SENATE_FANCY] через [mapBuildingTilesAdd] с
 * [TERRAIN_BUILDING].
 *
 * Заглушка-последствие: [mapDesirabilityGet] всегда возвращает 0 — графика
 * всегда «неизящная» до переноса `map/desirability.c`.
 *
 * @param b Здание сената
 */
private fun setSenateGraphic(b: Building) {
    if (b.state != BuildingState.IN_USE.value) {
        return
    }
    if (mapDesirabilityGet(b.gridOffset) <= 30) {
        mapBuildingTilesAdd(b.id, b.x, b.y, b.size,
            imageGroup(GROUP_BUILDING_SENATE), TERRAIN_BUILDING)
    } else {
        mapBuildingTilesAdd(b.id, b.x, b.y, b.size,
            imageGroup(GROUP_BUILDING_SENATE_FANCY), TERRAIN_BUILDING)
    }
}

/**
 * Порождает фигуры сената/форума (`spawn_figure_senate_forum`, `building/figure.c:893`).
 *
 * Точный перенос: при `type == BUILDING_SENATE` — [setSenateGraphic];
 * [checkLaborProblem]; при наличии сборщика налогов — выход; при дороге —
 * [spawnLaborSeeker] с порогом 50, таблица задержек 0/1/3/7/15 (при 0% —
 * выход), создание [FigureType.TAX_COLLECTOR] с
 * [FIGURE_ACTION_40_TAX_COLLECTOR_CREATED].
 *
 * @param b Здание сената или форума
 */
private fun spawnFigureSenateForum(b: Building) {
    if (b.type == BuildingType.SENATE) {
        setSenateGraphic(b)
    }
    checkLaborProblem(b)
    if (hasFigureOfType(b, FigureType.TAX_COLLECTOR) != 0) {
        return
    }
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 50)
        val pctWorkers = workerPercentage(b)
        val spawnDelay: Int
        if (pctWorkers >= 100) {
            spawnDelay = 0
        } else if (pctWorkers >= 75) {
            spawnDelay = 1
        } else if (pctWorkers >= 50) {
            spawnDelay = 3
        } else if (pctWorkers >= 25) {
            spawnDelay = 7
        } else if (pctWorkers >= 1) {
            spawnDelay = 15
        } else {
            return
        }
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > spawnDelay) {
            b.figureSpawnDelay = 0
            val f = figureCreate(FigureType.TAX_COLLECTOR, road.x, road.y, DirectionType.DIR_0_TOP)
            f.actionState = FIGURE_ACTION_40_TAX_COLLECTOR_CREATED
            f.buildingId = b.id
            b.figureId = f.id
        }
    }
}

/**
 * Порождает фигуры миссионерского поста (`spawn_figure_mission_post`, `building/figure.c:931`).
 *
 * Точный перенос: при наличии миссионера — выход; при дороге — при
 * `city_population() > 0`: [cityBuildingsSetMissionPostOperational],
 * инкремент `figure_spawn_delay`, при `> 1` — сброс и [createRoamingFigure]
 * с [FigureType.MISSIONARY].
 *
 * Заглушка-последствие: [cityPopulation] всегда возвращает 0 — миссионер не
 * порождается до переноса `city/population.c`.
 *
 * @param b Здание миссионерского поста
 */
private fun spawnFigureMissionPost(b: Building) {
    if (hasFigureOfType(b, FigureType.MISSIONARY) != 0) {
        return
    }
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        if (cityPopulation() > 0) {
            cityBuildingsSetMissionPostOperational()
            b.figureSpawnDelay++
            if (b.figureSpawnDelay > 1) {
                b.figureSpawnDelay = 0
                createRoamingFigure(b, road.x, road.y, FigureType.MISSIONARY)
            }
        }
    }
}

/**
 * Порождает фигуры фабрики (`spawn_figure_industry`, `building/figure.c:949`).
 *
 * Точный перенос: [checkLaborProblem]; при дороге — [spawnLaborSeeker] с
 * порогом 50, при наличии возчика — выход; при произведённом ресурсе
 * ([buildingIndustryHasProducedResource]) — [buildingIndustryStartNewProduction],
 * создание [FigureType.CART_PUSHER] с [FIGURE_ACTION_20_CARTPUSHER_INITIAL],
 * `resource_id = output_resource_id` и `wait_ticks = 30`.
 *
 * @param b Здание фабрики
 */
private fun spawnFigureIndustry(b: Building) {
    checkLaborProblem(b)
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 50)
        if (hasFigureOfType(b, FigureType.CART_PUSHER) != 0) {
            return
        }
        if (buildingIndustryHasProducedResource(b) != 0) {
            buildingIndustryStartNewProduction(b)
            val f = figureCreate(FigureType.CART_PUSHER, road.x, road.y, DirectionType.DIR_4_BOTTOM)
            f.actionState = FIGURE_ACTION_20_CARTPUSHER_INITIAL
            f.resourceId = b.outputResourceId
            f.buildingId = b.id
            b.figureId = f.id
            f.waitTicks = 30
        }
    }
}

/**
 * Порождает фигуры причала (`spawn_figure_wharf`, `building/figure.c:970`).
 *
 * Точный перенос: [checkLaborProblem]; валидация рыбацкого судна
 * (`data.industry.fishing_boat_id` — alive и [FigureType.FISHING_BOAT], иначе
 * сброс); при дороге — [spawnLaborSeeker] с порогом 50, при наличии возчика —
 * выход; при nonzero `figure_spawn_delay` — сброс, `has_fish = 0`,
 * `output_resource_id = RESOURCE_MEAT`, создание [FigureType.CART_PUSHER] с
 * [FIGURE_ACTION_20_CARTPUSHER_INITIAL], `resource_id = RESOURCE_MEAT` и
 * `wait_ticks = 30`.
 *
 * @param b Здание причала
 */
private fun spawnFigureWharf(b: Building) {
    checkLaborProblem(b)
    val industryData = b.data.industry ?: IndustryData().also { b.data = b.data.copy(industry = it) }
    if (industryData.fishingBoatId != 0) {
        val f = figureGet(industryData.fishingBoatId)
        if (f.state != FIGURE_STATE_ALIVE || f.type != FigureType.FISHING_BOAT) {
            industryData.fishingBoatId = 0
        }
    }
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 50)
        if (hasFigureOfType(b, FigureType.CART_PUSHER) != 0) {
            return
        }
        if (b.figureSpawnDelay != 0) {
            b.figureSpawnDelay = 0
            industryData.hasFish = 0
            b.outputResourceId = ResourceType.MEAT.value
            val f = figureCreate(FigureType.CART_PUSHER, road.x, road.y, DirectionType.DIR_4_BOTTOM)
            f.actionState = FIGURE_ACTION_20_CARTPUSHER_INITIAL
            f.resourceId = ResourceType.MEAT.value
            f.buildingId = b.id
            b.figureId = f.id
            f.waitTicks = 30
        }
    }
}

/**
 * Порождает фигуры верфи (`spawn_figure_shipyard`, `building/figure.c:999`).
 *
 * Точный перенос: [checkLaborProblem]; при дороге — [spawnLaborSeeker] с
 * порогом 50, при наличии рыбацкого судна — выход; прогресс верфи
 * (`data.industry.progress`) по проценту рабочих: +10/+8/+6/+4/+2 (при 0% —
 * без прироста); при `progress >= 160` — сброс и поиск клетки
 * ([mapWaterCanSpawnFishingBoat]) для создания [FigureType.FISHING_BOAT] с
 * [FIGURE_ACTION_190_FISHING_BOAT_CREATED].
 *
 * @param b Здание верфи
 */
private fun spawnFigureShipyard(b: Building) {
    checkLaborProblem(b)
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 50)
        if (hasFigureOfType(b, FigureType.FISHING_BOAT) != 0) {
            return
        }
        val industryData = b.data.industry ?: IndustryData().also { b.data = b.data.copy(industry = it) }
        val pctWorkers = workerPercentage(b)
        if (pctWorkers >= 100) {
            industryData.progress += 10
        } else if (pctWorkers >= 75) {
            industryData.progress += 8
        } else if (pctWorkers >= 50) {
            industryData.progress += 6
        } else if (pctWorkers >= 25) {
            industryData.progress += 4
        } else if (pctWorkers >= 1) {
            industryData.progress += 2
        }
        if (industryData.progress >= 160) {
            industryData.progress = 0
            val boat = MapPoint()
            if (mapWaterCanSpawnFishingBoat(b.x, b.y, b.size, boat) != 0) {
                val f = figureCreate(FigureType.FISHING_BOAT, boat.x, boat.y, DirectionType.DIR_0_TOP)
                f.actionState = FIGURE_ACTION_190_FISHING_BOAT_CREATED
                f.buildingId = b.id
                b.figureId = f.id
            }
        }
    }
}

/**
 * Порождает фигуры дока (`spawn_figure_dock`, `building/figure.c:1033`).
 *
 * Точный перенос: [checkLaborProblem]; при дороге — [spawnLaborSeeker] с
 * порогом 50, максимум докеров по проценту рабочих: `>= 75` → 3, `>= 50` → 2,
 * `> 0` → 1, иначе 0; C-порядок: подсчёт существующих докеров по
 * `data.dock.dockerIds` (сброс чужих типов) → при избытке убийство первого
 * найденного с конца (`state = FIGURE_STATE_DEAD`) → при нехватке создание
 * [FigureType.DOCKER] с [FIGURE_ACTION_132_DOCKER_IDLING] в первый пустой
 * слот.
 *
 * @param b Здание дока
 */
private fun spawnFigureDock(b: Building) {
    checkLaborProblem(b)
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 50)
        val pctWorkers = workerPercentage(b)
        val maxDockers: Int
        if (pctWorkers >= 75) {
            maxDockers = 3
        } else if (pctWorkers >= 50) {
            maxDockers = 2
        } else if (pctWorkers > 0) {
            maxDockers = 1
        } else {
            maxDockers = 0
        }
        val dockData = b.data.dock ?: DockData().also { b.data = b.data.copy(dock = it) }
        // count existing dockers
        var existingDockers = 0
        for (i in 0 until 3) {
            if (dockData.dockerIds[i] != 0) {
                if (figureGet(dockData.dockerIds[i]).type == FigureType.DOCKER) {
                    existingDockers++
                } else {
                    dockData.dockerIds[i] = 0
                }
            }
        }
        if (existingDockers > maxDockers) {
            // too many dockers, kill one of them
            for (i in 2 downTo 0) {
                if (dockData.dockerIds[i] != 0) {
                    figureGet(dockData.dockerIds[i]).state = FIGURE_STATE_DEAD
                    break
                }
            }
        } else if (existingDockers < maxDockers) {
            val f = figureCreate(FigureType.DOCKER, road.x, road.y, DirectionType.DIR_4_BOTTOM)
            f.actionState = FIGURE_ACTION_132_DOCKER_IDLING
            f.buildingId = b.id
            for (i in 0 until 3) {
                if (dockData.dockerIds[i] == 0) {
                    dockData.dockerIds[i] = f.id
                    break
                }
            }
        }
    }
}

/**
 * Порождает фигуры хижин туземцев (`spawn_figure_native_hut`, `building/figure.c:1083`).
 *
 * Точный перенос: [mapImageSet] с [GROUP_BUILDING_NATIVE] + бит random
 * ([mapRandomGet] `& 1`); при наличии туземца — выход; при
 * `subtype.native_meeting_center_id > 0` и смежной дороге/открытой земле
 * ([mapTerrainGetAdjacentRoadOrClearLand]) — инкремент `figure_spawn_delay`,
 * при `> 4` — сброс и создание [FigureType.INDIGENOUS_NATIVE] с
 * [FIGURE_ACTION_158_NATIVE_CREATED] в найденной клетке.
 *
 * Заглушка-последствие: [mapRandomGet] всегда возвращает 0 — вариант графики
 * хижины всегда базовый до переноса `map/random.c`.
 *
 * @param b Здание хижины туземцев
 */
private fun spawnFigureNativeHut(b: Building) {
    mapImageSet(b.gridOffset, imageGroup(GROUP_BUILDING_NATIVE) + (mapRandomGet(b.gridOffset) and 1))
    if (hasFigureOfType(b, FigureType.INDIGENOUS_NATIVE) != 0) {
        return
    }
    if (b.subtypeNativeMeetingCenterId > 0) {
        val tile = mapTerrainGetAdjacentRoadOrClearLand(b.x, b.y, b.size)
        if (tile.success != 0) {
            b.figureSpawnDelay++
            if (b.figureSpawnDelay > 4) {
                b.figureSpawnDelay = 0
                val f = figureCreate(FigureType.INDIGENOUS_NATIVE, tile.x, tile.y, DirectionType.DIR_0_TOP)
                f.actionState = FIGURE_ACTION_158_NATIVE_CREATED
                f.buildingId = b.id
                b.figureId = f.id
            }
        }
    }
}

/**
 * Порождает фигуры собраний туземцев (`spawn_figure_native_meeting`, `building/figure.c:1103`).
 *
 * Точный перенос: [mapBuildingTilesAdd] с [GROUP_BUILDING_NATIVE] + 2; при
 * работающем миссионерском посте ([cityBuildingsIsMissionPostOperational]) и
 * отсутствии торговца туземцев — поиск смежной дороги/открытой земли
 * ([mapTerrainGetAdjacentRoadOrClearLand]), инкремент `figure_spawn_delay`,
 * при `> 8` — сброс и создание [FigureType.NATIVE_TRADER] с
 * [FIGURE_ACTION_162_NATIVE_TRADER_CREATED].
 *
 * @param b Здание собраний туземцев
 */
private fun spawnFigureNativeMeeting(b: Building) {
    mapBuildingTilesAdd(b.id, b.x, b.y, 2, imageGroup(GROUP_BUILDING_NATIVE) + 2, TERRAIN_BUILDING)
    if (cityBuildingsIsMissionPostOperational() != 0 && hasFigureOfType(b, FigureType.NATIVE_TRADER) == 0) {
        val tile = mapTerrainGetAdjacentRoadOrClearLand(b.x, b.y, b.size)
        if (tile.success != 0) {
            b.figureSpawnDelay++
            if (b.figureSpawnDelay > 8) {
                b.figureSpawnDelay = 0
                val f = figureCreate(FigureType.NATIVE_TRADER, tile.x, tile.y, DirectionType.DIR_0_TOP)
                f.actionState = FIGURE_ACTION_162_NATIVE_TRADER_CREATED
                f.buildingId = b.id
                b.figureId = f.id
            }
        }
    }
}

/**
 * Порождает фигуры казарм (`spawn_figure_barracks`, `building/figure.c:1121`).
 *
 * Точный перенос: [checkLaborProblem]; при дороге — [spawnLaborSeeker] с
 * порогом 100, таблица задержек 8/12/16/32/48 (при 0% — выход); при
 * превышении — сброс, повторный discarded-result [mapHasRoadAccess] (ради
 * свежего `road`), [buildingBarracksCreateTowerSentry] а при неудаче
 * [buildingBarracksCreateSoldier].
 *
 * @param b Здание казарм
 */
private fun spawnFigureBarracks(b: Building) {
    checkLaborProblem(b)
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 100)
        val pctWorkers = workerPercentage(b)
        val spawnDelay: Int
        if (pctWorkers >= 100) {
            spawnDelay = 8
        } else if (pctWorkers >= 75) {
            spawnDelay = 12
        } else if (pctWorkers >= 50) {
            spawnDelay = 16
        } else if (pctWorkers >= 25) {
            spawnDelay = 32
        } else if (pctWorkers >= 1) {
            spawnDelay = 48
        } else {
            return
        }
        b.figureSpawnDelay++
        if (b.figureSpawnDelay > spawnDelay) {
            b.figureSpawnDelay = 0
            // Discarded result: повторный вызов ради свежего road.
            mapHasRoadAccess(b.x, b.y, b.size, road)
            if (buildingBarracksCreateTowerSentry(b, road.x, road.y) == 0) {
                buildingBarracksCreateSoldier(b, road.x, road.y)
            }
        }
    }
}

/**
 * Порождает фигуры военной академии (`spawn_figure_military_academy`, `building/figure.c:1153`).
 *
 * Точный перенос: [checkLaborProblem]; при дороге — [spawnLaborSeeker] с
 * порогом 100.
 *
 * @param b Здание военной академии
 */
private fun spawnFigureMilitaryAcademy(b: Building) {
    checkLaborProblem(b)
    val road = MapPoint()
    if (mapHasRoadAccess(b.x, b.y, b.size, road) != 0) {
        spawnLaborSeeker(b, road.x, road.y, 100)
    }
}

/**
 * Обновляет прогресс урожая туземцев (`update_native_crop_progress`, `building/figure.c:1162`).
 *
 * Точный перенос: инкремент `data.industry.progress`, при `>= 5` — сброс;
 * [mapImageSet] с [GROUP_BUILDING_FARM_CROPS] + прогресс.
 *
 * @param b Здание урожая туземцев
 */
private fun updateNativeCropProgress(b: Building) {
    val industryData = b.data.industry ?: IndustryData().also { b.data = b.data.copy(industry = it) }
    industryData.progress++
    if (industryData.progress >= 5) {
        industryData.progress = 0
    }
    mapImageSet(b.gridOffset, imageGroup(GROUP_BUILDING_FARM_CROPS) + industryData.progress)
}

/**
 * Генерирует фигуры всех зданий (`building_figure_generate`, `building/figure.c:1171`).
 *
 * Точный перенос: [buildingBarracksDecayTowerSentryRequest]; цикл по
 * зданиям `1..buildingGetHighestId()`; пропуск не-`BUILDING_STATE_IN_USE`,
 * [BuildingType.WAREHOUSE_SPACE] и [BuildingType.HIPPODROME] с
 * `prevPartBuildingId`; сброс `show_on_problem_overlay`; диапазоны типов:
 * дома ([BuildingType.HOUSE_SMALL_VILLA]..[BuildingType.HOUSE_LUXURY_PALACE])
 * → [spawnPatrician] с флагом `spawned` (не более одного патриция на такт на
 * весь город), фабрики ([BuildingType.WHEAT_FARM]..[BuildingType.POTTERY_WORKSHOP])
 * → [spawnFigureIndustry], сенат/форум
 * ([BuildingType.SENATE_1_UNUSED]..[BuildingType.FORUM_2_UNUSED]) →
 * [spawnFigureSenateForum], храмы
 * ([BuildingType.SMALL_TEMPLE_CERES]..[BuildingType.LARGE_TEMPLE_VENUS]) →
 * [spawnFigureTemple]; иначе switch по 31 точному типу.
 *
 * Заглушка-последствие: дороги ([mapHasRoadAccess] и
 * [mapHasRoadAccessGranary]/[mapHasRoadAccessHippodrome] — всегда 0) — почти
 * все ветки не проходят проверку дороги; [Calc.calcPercentage] (всегда 0) —
 * таблицы задержек всегда в ветке 0%; [figureCreate] (всегда новая фигура с
 * `id = 0`) — идентификаторы фигур не различаются; [cityPopulation] (всегда
 * 0) — искатели рабочих и миссионеры не порождаются. Последствие: до переноса
 * зависимостей генерация фигур практически инертна.
 */
public fun buildingFigureGenerate() {
    var patricianGenerated = 0
    buildingBarracksDecayTowerSentryRequest()
    val maxId = buildingGetHighestId()
    for (i in 1..maxId) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value) {
            continue
        }
        if (b.type == BuildingType.WAREHOUSE_SPACE || (b.type == BuildingType.HIPPODROME && b.prevPartBuildingId != 0)) {
            continue
        }
        b.showOnProblemOverlay = 0
        // range of building types
        if (b.type.value >= BuildingType.HOUSE_SMALL_VILLA.value && b.type.value <= BuildingType.HOUSE_LUXURY_PALACE.value) {
            patricianGenerated = spawnPatrician(b, patricianGenerated)
        } else if (b.type.value >= BuildingType.WHEAT_FARM.value && b.type.value <= BuildingType.POTTERY_WORKSHOP.value) {
            spawnFigureIndustry(b)
        } else if (b.type.value >= BuildingType.SENATE_1_UNUSED.value && b.type.value <= BuildingType.FORUM_2_UNUSED.value) {
            spawnFigureSenateForum(b)
        } else if (b.type.value >= BuildingType.SMALL_TEMPLE_CERES.value && b.type.value <= BuildingType.LARGE_TEMPLE_VENUS.value) {
            spawnFigureTemple(b)
        } else {
            // single building type
            when (b.type) {
                BuildingType.WAREHOUSE -> spawnFigureWarehouse(b)
                BuildingType.GRANARY -> spawnFigureGranary(b)
                BuildingType.TOWER -> spawnFigureTower(b)
                BuildingType.ENGINEERS_POST -> spawnFigureEngineersPost(b)
                BuildingType.PREFECTURE -> spawnFigurePrefecture(b)
                BuildingType.ACTOR_COLONY -> spawnFigureActorColony(b)
                BuildingType.GLADIATOR_SCHOOL -> spawnFigureGladiatorSchool(b)
                BuildingType.LION_HOUSE -> spawnFigureLionHouse(b)
                BuildingType.CHARIOT_MAKER -> spawnFigureChariotMaker(b)
                BuildingType.AMPHITHEATER -> spawnFigureAmphitheater(b)
                BuildingType.THEATER -> spawnFigureTheater(b)
                BuildingType.HIPPODROME -> spawnFigureHippodrome(b)
                BuildingType.COLOSSEUM -> spawnFigureColosseum(b)
                BuildingType.MARKET -> spawnFigureMarket(b)
                BuildingType.BATHHOUSE -> spawnFigureBathhouse(b)
                BuildingType.SCHOOL -> spawnFigureSchool(b)
                BuildingType.LIBRARY -> spawnFigureLibrary(b)
                BuildingType.ACADEMY -> spawnFigureAcademy(b)
                BuildingType.BARBER -> spawnFigureBarber(b)
                BuildingType.DOCTOR -> spawnFigureDoctor(b)
                BuildingType.HOSPITAL -> spawnFigureHospital(b)
                BuildingType.MISSION_POST -> spawnFigureMissionPost(b)
                BuildingType.DOCK -> spawnFigureDock(b)
                BuildingType.WHARF -> spawnFigureWharf(b)
                BuildingType.SHIPYARD -> spawnFigureShipyard(b)
                BuildingType.NATIVE_HUT -> spawnFigureNativeHut(b)
                BuildingType.NATIVE_MEETING -> spawnFigureNativeMeeting(b)
                BuildingType.NATIVE_CROPS -> updateNativeCropProgress(b)
                BuildingType.FORT -> formationLegionUpdateRecruitStatus(b)
                BuildingType.BARRACKS -> spawnFigureBarracks(b)
                BuildingType.MILITARY_ACADEMY -> spawnFigureMilitaryAcademy(b)
                else -> {}
            }
        }
    }
}
