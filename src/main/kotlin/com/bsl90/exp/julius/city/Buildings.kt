package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.Building
import com.bsl90.exp.julius.map.MapPoint

/**
 * Городские здания — порт `city/buildings.c` (+ `city/buildings.h`).
 *
 * Реестр уникальных городских зданий: регистрация/снятие сената, казарм,
 * распределительного центра, ипподрома, дока, идентификаторы казарм и торгового
 * центра, счётчики триумфальных арок, работающих причалов и доков, флаг
 * работающего миссионерского поста и центр туземного собрания. Собственного
 * состояния модуль не имеет — всё чтение/запись идёт через глобальный
 * [cityData] (`city/data_private.c`), подструктура [CityDataBuilding].
 *
 * C-особенности, сохранённые при переносе:
 * - [cityBuildingsResetDockWharfCounters] обнуляет 8 ячеек из 10 массива
 *   `workingDockIds` (C-цикл `i < 8`);
 * - [cityBuildingsAddWorkingDock] пишет в массив под guard `workingDocks < 10`,
 *   но увеличивает `workingDocks` и при переполнении;
 * - [cityBuildingsAddBarracks] не выставляет `barracksPlaced` (асимметрия с
 *   [cityBuildingsRemoveBarracks], который его обнуляет) — флаг пишет внешний
 *   код;
 * - [cityBuildingsAddDock]/[cityBuildingsRemoveDock] инкрементят/декрементят
 *   тот же счётчик `workingDocks`, что и [cityBuildingsAddWorkingDock];
 * - [cityBuildingsTriumphalArchAvailable] возвращает результат C-сравнения
 *   `>` (0/1);
 * - [cityBuildingsHasSenate]/[cityBuildingsHasDistributionCenter]/
 *   [cityBuildingsHasHippodrome] возвращают `*_placed` как есть (в C int16/
 *   int32, в Kotlin Int — без нормализации в 0/1).
 */

/**
 * Возвращает, есть ли в городе сенат (`city_buildings_has_senate`).
 *
 * `city/buildings.c:5–8` — возвращает `city_data.building.senate_placed` как
 * есть (C `int16_t`, без нормализации в 0/1); вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionPlaceBuilding] в ветке
 * `BUILDING_SENATE` для проверки уникальности.
 *
 * @return Значение `senatePlaced`
 */
fun cityBuildingsHasSenate(): Int = cityData.building.senatePlaced

/**
 * Добавляет сенат в городские здания (`city_buildings_add_senate`).
 *
 * `city/buildings.c:10–19` — выставляет `senatePlaced = 1` и, если
 * `senateGridOffset` ещё не заполнен (равен 0), записывает id, координаты и
 * grid offset сената; вызывается из
 * [com.bsl90.exp.julius.building.addToMap] в ветке `BUILDING_SENATE`.
 *
 * @param senate Здание сената
 */
fun cityBuildingsAddSenate(senate: Building) {
    cityData.building.senatePlaced = 1
    if (cityData.building.senateGridOffset == 0) {
        cityData.building.senateBuildingId = senate.id
        cityData.building.senateX = senate.x
        cityData.building.senateY = senate.y
        cityData.building.senateGridOffset = senate.gridOffset
    }
}

/**
 * Удаляет сенат из городских зданий (`city_buildings_remove_senate`).
 *
 * `city/buildings.c:21–29` — очищает `senateGridOffset`, `senateX`, `senateY`
 * и `senatePlaced`, только если `senate.gridOffset` совпадает с сохранённым
 * `senateGridOffset`; вызывается из
 * [com.bsl90.exp.julius.building.buildingClearRelatedData] в ветке
 * `BUILDING_SENATE`.
 *
 * @param senate Здание сената
 */
fun cityBuildingsRemoveSenate(senate: Building) {
    if (senate.gridOffset == cityData.building.senateGridOffset) {
        cityData.building.senateGridOffset = 0
        cityData.building.senateX = 0
        cityData.building.senateY = 0
        cityData.building.senatePlaced = 0
    }
}

/**
 * Добавляет казарму в городские здания (`city_buildings_add_barracks`).
 *
 * `city/buildings.c:31–39` — записывает id, координаты и grid offset казарм
 * под guard по `barracksGridOffset`; вызывается из
 * [com.bsl90.exp.julius.building.addToMap] в ветке `BUILDING_BARRACKS`.
 *
 * C-особенность: не выставляет `barracksPlaced` (асимметрия с
 * [cityBuildingsRemoveBarracks], который его обнуляет) — флаг `barracks_placed`
 * пишет внешний код.
 *
 * @param barracks Здание казарм
 */
fun cityBuildingsAddBarracks(barracks: Building) {
    if (cityData.building.barracksGridOffset == 0) {
        cityData.building.barracksBuildingId = barracks.id
        cityData.building.barracksX = barracks.x
        cityData.building.barracksY = barracks.y
        cityData.building.barracksGridOffset = barracks.gridOffset
    }
}

/**
 * Удаляет казарму из городских зданий (`city_buildings_remove_barracks`).
 *
 * `city/buildings.c:41–49` — очищает `barracksGridOffset`, `barracksX`,
 * `barracksY` и `barracksPlaced` при совпадении `barracks.gridOffset` с
 * сохранённым; вызывается из
 * [com.bsl90.exp.julius.building.buildingClearRelatedData] в ветке
 * `BUILDING_BARRACKS`.
 *
 * @param barracks Здание казарм
 */
fun cityBuildingsRemoveBarracks(barracks: Building) {
    if (barracks.gridOffset == cityData.building.barracksGridOffset) {
        cityData.building.barracksGridOffset = 0
        cityData.building.barracksX = 0
        cityData.building.barracksY = 0
        cityData.building.barracksPlaced = 0
    }
}

/**
 * Возвращает идентификатор казарм города (`city_buildings_get_barracks`).
 *
 * `city/buildings.c:51–54` — возвращает
 * `city_data.building.barracks_building_id`.
 *
 * @return Идентификатор здания казарм
 */
fun cityBuildingsGetBarracks(): Int = cityData.building.barracksBuildingId

/**
 * Записывает идентификатор казармы города (`city_buildings_set_barracks`).
 *
 * `city/buildings.c:56–59` — пишет [buildingId] в
 * `city_data.building.barracks_building_id`; вызывается из
 * [com.bsl90.exp.julius.building.buildingCountUpdate] в ветке
 * `BUILDING_BARRACKS`.
 *
 * @param buildingId Идентификатор здания казарм
 */
fun cityBuildingsSetBarracks(buildingId: Int) {
    cityData.building.barracksBuildingId = buildingId
}

/**
 * Проверяет наличие распределительного центра
 * (`city_buildings_has_distribution_center`).
 *
 * `city/buildings.c:61–64` — возвращает
 * `city_data.building.distribution_center_placed` как есть (C `int32_t`, без
 * нормализации в 0/1); вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionUpdate] в ветке
 * `BUILDING_DISTRIBUTION_CENTER` для проверки уникальности.
 *
 * @return Значение `distributionCenterPlaced`
 */
fun cityBuildingsHasDistributionCenter(): Int = cityData.building.distributionCenterPlaced

/**
 * Добавляет распределительный центр в городские здания
 * (`city_buildings_add_distribution_center`).
 *
 * `city/buildings.c:66–75` — выставляет `distributionCenterPlaced = 1` и, если
 * `distributionCenterGridOffset` ещё не заполнен (равен 0), записывает id,
 * координаты и grid offset центра; вызывается из
 * [com.bsl90.exp.julius.building.addToMap] в ветке
 * `BUILDING_DISTRIBUTION_CENTER`.
 *
 * @param center Здание распределительного центра
 */
fun cityBuildingsAddDistributionCenter(center: Building) {
    cityData.building.distributionCenterPlaced = 1
    if (cityData.building.distributionCenterGridOffset == 0) {
        cityData.building.distributionCenterBuildingId = center.id
        cityData.building.distributionCenterX = center.x
        cityData.building.distributionCenterY = center.y
        cityData.building.distributionCenterGridOffset = center.gridOffset
    }
}

/**
 * Удаляет распределительный центр из городских зданий
 * (`city_buildings_remove_distribution_center`).
 *
 * `city/buildings.c:77–85` — очищает `distributionCenterGridOffset`,
 * `distributionCenterX`, `distributionCenterY` и `distributionCenterPlaced`
 * при совпадении `center.gridOffset` с сохранённым; вызывается из
 * [com.bsl90.exp.julius.building.buildingClearRelatedData] в ветке
 * `BUILDING_DISTRIBUTION_CENTER`.
 *
 * @param center Здание распределительного центра
 */
fun cityBuildingsRemoveDistributionCenter(center: Building) {
    if (center.gridOffset == cityData.building.distributionCenterGridOffset) {
        cityData.building.distributionCenterGridOffset = 0
        cityData.building.distributionCenterX = 0
        cityData.building.distributionCenterY = 0
        cityData.building.distributionCenterPlaced = 0
    }
}

/**
 * Возвращает идентификатор торгового центра города
 * (`city_buildings_get_trade_center`).
 *
 * `city/buildings.c:87–90` — возвращает
 * `city_data.building.trade_center_building_id`; вызывается из
 * [com.bsl90.exp.julius.building.buildingMaintenanceCheckRomeAccess] в ветке
 * `BUILDING_WAREHOUSE`.
 *
 * @return Идентификатор торгового центра
 */
fun cityBuildingsGetTradeCenter(): Int = cityData.building.tradeCenterBuildingId

/**
 * Записывает идентификатор торгового центра города
 * (`city_buildings_set_trade_center`).
 *
 * `city/buildings.c:92–95` — пишет [buildingId] в
 * `city_data.building.trade_center_building_id`; вызывается из
 * [com.bsl90.exp.julius.building.buildingMaintenanceCheckRomeAccess] в ветке
 * `BUILDING_WAREHOUSE` при отсутствии торгового центра.
 *
 * @param buildingId Идентификатор здания торгового центра
 */
fun cityBuildingsSetTradeCenter(buildingId: Int) {
    cityData.building.tradeCenterBuildingId = buildingId
}

/**
 * Возвращает, есть ли в городе ипподром (`city_buildings_has_hippodrome`).
 *
 * `city/buildings.c:97–100` — возвращает `city_data.building.hippodrome_placed`
 * как есть; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionPlaceBuilding] в ветке
 * `BUILDING_HIPPODROME` для проверки уникальности.
 *
 * @return Значение `hippodromePlaced`
 */
fun cityBuildingsHasHippodrome(): Int = cityData.building.hippodromePlaced

/**
 * Добавляет ипподром в городские здания (`city_buildings_add_hippodrome`).
 *
 * `city/buildings.c:102–105` — выставляет `hippodromePlaced = 1`; вызывается
 * из [com.bsl90.exp.julius.building.addToMap] в ветке `BUILDING_HIPPODROME`.
 */
fun cityBuildingsAddHippodrome() {
    cityData.building.hippodromePlaced = 1
}

/**
 * Удаляет ипподром из городских зданий (`city_buildings_remove_hippodrome`).
 *
 * `city/buildings.c:107–110` — обнуляет `hippodromePlaced`; вызывается из
 * [com.bsl90.exp.julius.building.buildingClearRelatedData] в ветке
 * `BUILDING_HIPPODROME`.
 */
fun cityBuildingsRemoveHippodrome() {
    cityData.building.hippodromePlaced = 0
}

/**
 * Доступна ли постройка триумфальной арки
 * (`city_buildings_triumphal_arch_available`).
 *
 * `city/buildings.c:112–115` — возвращает результат C-сравнения
 * `triumphalArchesAvailable > triumphalArchesPlaced` (0/1): есть ли незастроенная
 * заработанная арка; вызывается из
 * [com.bsl90.exp.julius.building.buildingMenuUpdate] в правиле `enableNormal`.
 *
 * @return 1, если арка доступна, иначе 0
 */
fun cityBuildingsTriumphalArchAvailable(): Int =
    if (cityData.building.triumphalArchesAvailable > cityData.building.triumphalArchesPlaced) 1 else 0

/**
 * Строит триумфальную арку (`city_buildings_build_triumphal_arch`).
 *
 * `city/buildings.c:117–120` — увеличивает `triumphalArchesPlaced` на 1;
 * вызывается из [com.bsl90.exp.julius.building.addToMap] в ветке
 * `BUILDING_TRIUMPHAL_ARCH`.
 */
fun cityBuildingsBuildTriumphalArch() {
    cityData.building.triumphalArchesPlaced++
}

/**
 * Зарабатывает триумфальную арку (`city_buildings_earn_triumphal_arch`).
 *
 * `city/buildings.c:122–125` — увеличивает `triumphalArchesAvailable` на 1;
 * вызывается из `city/military.c` (C-модуль ещё не портирован).
 */
fun cityBuildingsEarnTriumphalArch() {
    cityData.building.triumphalArchesAvailable++
}

/**
 * Добавляет док в городские здания (`city_buildings_add_dock`).
 *
 * `city/buildings.c:127–130` — увеличивает счётчик `workingDocks` на 1;
 * вызывается из [com.bsl90.exp.julius.building.addToMap] в ветке
 * `BUILDING_DOCK`.
 *
 * C-особенность: работает со счётчиком `workingDocks`, общим с
 * [cityBuildingsAddWorkingDock] (не с массивом `workingDockIds`).
 */
fun cityBuildingsAddDock() {
    cityData.building.workingDocks++
}

/**
 * Удаляет док из городских зданий (`city_buildings_remove_dock`).
 *
 * `city/buildings.c:132–135` — уменьшает счётчик `workingDocks` на 1;
 * вызывается из [com.bsl90.exp.julius.building.buildingClearRelatedData] в
 * ветке `BUILDING_DOCK`.
 *
 * C-особенность: работает со счётчиком `workingDocks`, общим с
 * [cityBuildingsAddWorkingDock] (не с массивом `workingDockIds`).
 */
fun cityBuildingsRemoveDock() {
    cityData.building.workingDocks--
}

/**
 * Сбрасывает счётчики работающих причалов и доков
 * (`city_buildings_reset_dock_wharf_counters`).
 *
 * `city/buildings.c:137–145` — обнуляет `workingWharfs`,
 * `shipyardBoatsRequested`, ячейки `workingDockIds` и `workingDocks`;
 * вызывается из [com.bsl90.exp.julius.building.buildingCountUpdate] в начале
 * пересчёта.
 *
 * C-особенность: цикл `for (int i = 0; i < 8; i++)` обнуляет 8 ячеек из 10
 * массива `workingDockIds` — ячейки 8–9 сохраняют значения (сохранено как есть).
 */
fun cityBuildingsResetDockWharfCounters() {
    cityData.building.workingWharfs = 0
    cityData.building.shipyardBoatsRequested = 0
    for (i in 0 until 8) {
        cityData.building.workingDockIds[i] = 0
    }
    cityData.building.workingDocks = 0
}

/**
 * Учитывает работающий причал (`city_buildings_add_working_wharf`).
 *
 * `city/buildings.c:147–153` — увеличивает `workingWharfs` на 1 и, если
 * [needsFishingBoat] истинен, увеличивает `shipyardBoatsRequested` на 1;
 * вызывается из [com.bsl90.exp.julius.building.buildingCountUpdate] в ветке
 * `BUILDING_WHARF`.
 *
 * @param needsFishingBoat 1, если у причала нет своей рыболовной лодки
 *   (нужна лодка с верфи)
 */
fun cityBuildingsAddWorkingWharf(needsFishingBoat: Int) {
    cityData.building.workingWharfs++
    if (needsFishingBoat != 0) {
        cityData.building.shipyardBoatsRequested++
    }
}

/**
 * Учитывает работающий док (`city_buildings_add_working_dock`).
 *
 * `city/buildings.c:155–161` — пишет [buildingId] в массив id работающих доков
 * `workingDockIds` (если `workingDocks < 10`) и увеличивает `workingDocks` на 1;
 * вызывается из [com.bsl90.exp.julius.building.buildingCountUpdate] в ветке
 * `BUILDING_DOCK`.
 *
 * C-особенность: `workingDocks++` вне guard — счётчик растёт и при переполнении
 * массива (запись при этом пропускается).
 *
 * @param buildingId Идентификатор работающего дока
 */
fun cityBuildingsAddWorkingDock(buildingId: Int) {
    if (cityData.building.workingDocks < 10) {
        cityData.building.workingDockIds[cityData.building.workingDocks] = buildingId
    }
    cityData.building.workingDocks++
}

/**
 * Возвращает число работающих причалов (`city_buildings_working_wharfs`).
 *
 * `city/buildings.c:163–166` — возвращает `city_data.building.working_wharfs`;
 * вызывается из `window/resource_settings.c` (C-модуль ещё не портирован).
 *
 * @return Число работающих причалов
 */
fun cityBuildingsWorkingWharfs(): Int = cityData.building.workingWharfs

/**
 * Возвращает число запрошенных лодок верфей (`city_buildings_shipyard_boats_requested`).
 *
 * `city/buildings.c:168–171` — возвращает
 * `city_data.building.shipyard_boats_requested`; вызывается из
 * `window/building/industry.c` (C-модуль ещё не портирован).
 *
 * @return Число запрошенных лодок верфей
 */
fun cityBuildingsShipyardBoatsRequested(): Int = cityData.building.shipyardBoatsRequested

/**
 * Возвращает, есть ли в городе работающий док
 * (`city_buildings_has_working_dock`).
 *
 * `city/buildings.c:173–176` — возвращает результат C-сравнения
 * `workingDocks > 0` (0/1); вызывается из
 * [com.bsl90.exp.julius.building.buildingDockGetFreeDestination] и
 * [com.bsl90.exp.julius.building.buildingDockGetQueueDestination].
 *
 * @return 1, если работающий док есть, иначе 0
 */
fun cityBuildingsHasWorkingDock(): Int = if (cityData.building.workingDocks > 0) 1 else 0

/**
 * Возвращает идентификатор работающего дока по индексу
 * (`city_buildings_get_working_dock`).
 *
 * `city/buildings.c:178–181` — возвращает `city_data.building.working_dock_ids[index]`
 * (в C — без проверки границ); вызывается из
 * [com.bsl90.exp.julius.building.buildingDockGetFreeDestination] и
 * [com.bsl90.exp.julius.building.buildingDockGetQueueDestination].
 *
 * @param index Индекс работающего дока (0–9)
 * @return Идентификатор работающего дока
 */
fun cityBuildingsGetWorkingDock(index: Int): Int = cityData.building.workingDockIds[index]

/**
 * Возвращает координаты центра туземного собрания
 * (`city_buildings_main_native_meeting_center`).
 *
 * `city/buildings.c:183–187` — C-прототип `void
 * city_buildings_main_native_meeting_center(int *x, int *y)` — два выходных
 * параметра; Kotlin-форма — мутируемый параметр [dst] (запись `dst.x`/`dst.y`,
 * по прецеденту [com.bsl90.exp.julius.map.mapPointStoreResult]); вызывается из
 * `figure/formation_enemy.c` (C-модуль ещё не портирован).
 *
 * @param dst Точка для записи координат центра собрания
 */
fun cityBuildingsMainNativeMeetingCenter(dst: MapPoint) {
    dst.x = cityData.building.mainNativeMeeting.x
    dst.y = cityData.building.mainNativeMeeting.y
}

/**
 * Записывает координаты центра туземного собрания
 * (`city_buildings_set_main_native_meeting_center`).
 *
 * `city/buildings.c:189–193` — пишет [x]/[y] в
 * `city_data.building.main_native_meeting`; вызывается из `map/natives.c`
 * (C-модуль ещё не портирован).
 *
 * @param x Координата X центра собрания
 * @param y Координата Y центра собрания
 */
fun cityBuildingsSetMainNativeMeetingCenter(x: Int, y: Int) {
    cityData.building.mainNativeMeeting.x = x
    cityData.building.mainNativeMeeting.y = y
}

/**
 * Проверяет, работает ли миссионерский пост
 * (`city_buildings_is_mission_post_operational`).
 *
 * `city/buildings.c:195–198` — возвращает результат C-сравнения
 * `missionPostOperational > 0` (0/1); вызывается из
 * [com.bsl90.exp.julius.building.spawnFigureNativeMeeting].
 *
 * @return 1, если пост работает, иначе 0
 */
fun cityBuildingsIsMissionPostOperational(): Int =
    if (cityData.building.missionPostOperational > 0) 1 else 0

/**
 * Выставляет флаг работающего миссионерского поста
 * (`city_buildings_set_mission_post_operational`).
 *
 * `city/buildings.c:200–203` — выставляет `missionPostOperational = 1`;
 * вызывается из [com.bsl90.exp.julius.building.spawnFigureMissionPost].
 */
fun cityBuildingsSetMissionPostOperational() {
    cityData.building.missionPostOperational = 1
}

/**
 * Возвращает неизвестное значение городских зданий
 * (`city_buildings_unknown_value`).
 *
 * `city/buildings.c:205–208` — возвращает `city_data.building.unknown_value`;
 * читается [com.bsl90.exp.julius.building.buildingCreate] при создании здания.
 *
 * @return Значение `unknownValue`
 */
fun cityBuildingsUnknownValue(): Int = cityData.building.unknownValue