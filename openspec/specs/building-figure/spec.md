# building-figure Specification

## Purpose

Генерация фигур зданий (`building/figure.c`): поштучный обход всех работающих зданий города с порождением и обслуживанием фигур по типу здания — labor seeker и рабочие склада/зернохранилища, наблюдатель и баллиста башни, инженер/префект, зрелища (амфитеатр/театр/ипподром/коллеум), рынок, баня, гражданские здания (школа/библиотека/академия/цирюльник/врач/больница/храм/сенат-форум/миссионерский пост), промышленность (фабрика/причал/верфь/док), туземцы, казармы/военная академия/форт; графика рынка/бани/сената по привлекательности; оверлей проблемы нехватки рабочих.

## Requirements

### Requirement: Генерация фигур по всем зданиям города

`buildingFigureGenerate()` SHALL: убавить счётчик запросов наблюдателей башни (`buildingBarracksDecayTowerSentryRequest`), пройти по зданиям `i = 1` до `buildingGetHighestId()`, пропустить здания не в состоянии `IN_USE`, `WAREHOUSE_SPACE` и часть ипподрома (`prevPartBuildingId != 0`), обнулить `showOnProblemOverlay` и распределить здание по обработчику: диапазоны домов/ферм/сената-форума/храмов или ветвление по точному типу (`switch`).

#### Scenario: Здание не в состоянии IN_USE

- **WHEN** здание `i` имеет `state != IN_USE`
- **THEN** здание пропущено (продолжение цикла)

#### Scenario: Служебное здание склада или часть ипподрома

- **WHEN** тип здания — `WAREHOUSE_SPACE`, либо тип `HIPPODROME` и `prevPartBuildingId != 0`
- **THEN** здание пропущено

#### Scenario: Дом — патриции

- **WHEN** тип здания в диапазоне `HOUSE_SMALL_VILLA`..`HOUSE_LUXURY_PALACE`
- **THEN** вызвана генерация патриция с флагом «уже порождён в этом такте»

#### Scenario: Ферма — промышленность

- **WHEN** тип здания в диапазоне `BUILDING_WHEAT_FARM`..`BUILDING_POTTERY_WORKSHOP`
- **THEN** вызвана генерация фигур промышленности (возчик)

#### Scenario: Сенат/форум и храм — диапазоны

- **WHEN** тип здания в диапазоне `BUILDING_SENATE_1_UNUSED`..`BUILDING_FORUM_2_UNUSED` (или `BUILDING_SMALL_TEMPLE_CERES`..`BUILDING_LARGE_TEMPLE_VENUS`)
- **THEN** вызвана генерация фигур сената/форума (или храма)

#### Scenario: Остальные типы — ветвление по типу

- **WHEN** тип здания не входит ни в один диапазон
- **THEN** выбран обработчик по точному типу (`switch`): склад, зернохранилище, башня, инженерный пост, префектура, колония актёров, школа гладиаторов, дом львов, колесница, амфитеатр, театр, ипподром, коллеум, рынок, баня, школа, библиотека, академия, цирюльник, врач, больница, миссионерский пост, док, причал, верфь, хижина туземцев, собрание туземцев, урожай туземцев, форт, казармы, военная академия

### Requirement: Оверлей проблемы нехватки рабочих

`checkLaborProblem(b)` SHALL установить `showOnProblemOverlay = 2`, если `housesCovered <= 0` здания. Вызывается в начале каждого обработчика типа (кроме миссионерского поста и патриция).

#### Scenario: Рабочих не хватает

- **WHEN** у здания `housesCovered <= 0`
- **THEN** `showOnProblemOverlay` равен 2

#### Scenario: Рабочие есть

- **WHEN** у здания `housesCovered > 0`
- **THEN** `showOnProblemOverlay` не изменён (обнулён в общем цикле)

### Requirement: Искатели работы

`generateLaborSeeker(b, x, y)` SHALL: выйти при `cityPopulation() <= 0`; иначе при `figureId2 != 0` проверить фигуру (не живая, или тип не `LABOR_SEEKER`, или `buildingId != b.id` — обнулить `figureId2`); иначе создать фигуру `LABOR_SEEKER` в `(x, y)` (действие `FIGURE_ACTION_125_ROAMING`, `buildingId = b.id`), записать id в `figureId2`, инициализировать блуждание. `spawnLaborSeeker` SHALL вызывать её только при `housesCovered <= minHouses`.

#### Scenario: Населения нет

- **WHEN** `cityPopulation()` возвращает 0
- **THEN** искатель работы не создан

#### Scenario: Слот figureId2 пуст

- **WHEN** `figureId2 == 0` и население есть
- **THEN** создана фигура `LABOR_SEEKER` с блужданием, `figureId2` записан

#### Scenario: Слот figureId2 устарел

- **WHEN** `figureId2 != 0`, но фигура не живая, или тип не `LABOR_SEEKER`, или `buildingId` не равен `b.id`
- **THEN** `figureId2` обнулён (новая фигура не создана в этом вызове)

#### Scenario: Порог домов

- **WHEN** `spawnLaborSeeker` вызван с `minHouses` и `housesCovered > minHouses`
- **THEN** искатель работы не создан (проверка порога не пройдена)

### Requirement: Патриции

`spawnPatrician(b, spawned)` SHALL: при наличии доступа к дороге (`mapHasRoadAccess(b.x, b.y, b.size, road)`) увеличить `figureSpawnDelay`; если задержка > 40 и `spawned == 0` — обнулить задержку, создать фигуру `PATRICIAN` в точке дороги с направлением `DIR_4_BOTTOM`, действием `FIGURE_ACTION_125_ROAMING`, `buildingId = b.id`, инициализировать блуждание и вернуть 1 (иначе вернуть `spawned`). Флаг `spawned` гарантирует не более одного патриция на такт на весь город.

#### Scenario: Дорога есть, задержка прошла, патриций ещё не порождён

- **WHEN** доступ к дороге есть, `figureSpawnDelay > 40` и `spawned == 0`
- **THEN** создан патриций на точке дороги, задержка обнулена, возвращено 1

#### Scenario: Патриций уже порождён в этом такте

- **WHEN** доступ к дороге есть, задержка прошла, но `spawned == 1`
- **THEN** патриций не создан, возвращён `spawned`

#### Scenario: Задержка не прошла

- **WHEN** доступ к дороге есть и `figureSpawnDelay <= 40`
- **THEN** патриций не создан, задержка увеличена на 1

### Requirement: Фигуры склада

`spawnFigureWarehouse(b)` SHALL: проверить проблему рабочих; скопировать `showOnProblemOverlay` на 8 следующих зданий склада (`buildingNext`); при доступе к дороге — искатель работы (порог 100), проверку кладовщика (`WAREHOUSEMAN`), задачу (`buildingWarehouseDetermineWorkerTask`): при `task != WAREHOUSE_TASK_NONE` создать фигуру `WAREHOUSEMAN` на точке дороги с действием `FIGURE_ACTION_50_WAREHOUSEMAN_CREATED` (`resourceId`/`collectingItemId` — по типу задачи), id записать в `figureId`.

#### Scenario: Кладовщик уже есть

- **WHEN** у здания есть живая фигура типа `WAREHOUSEMAN` с `buildingId == b.id`
- **THEN** выход до создания новой фигуры

#### Scenario: Задача getting

- **WHEN** задача кладовщика — `WAREHOUSE_TASK_GETTING` с ресурсом `resource`
- **THEN** у фигуры `resourceId = RESOURCE_NONE` и `collectingItemId = resource`

#### Scenario: Задача delivering

- **WHEN** задача кладовщика — `WAREHOUSE_TASK_DELIVERING` с ресурсом `resource`
- **THEN** у фигуры `resourceId = resource`

#### Scenario: Оверлей проблемы скопирован на части склада

- **WHEN** вызвана `spawnFigureWarehouse`
- **THEN** `showOnProblemOverlay` скопирован на 8 следующих зданий через `buildingNext` (при `id != 0`)

### Requirement: Фигуры зернохранилища

`spawnFigureGranary(b)` SHALL: проверить проблему рабочих; при доступе к дороге зернохранилища (`mapHasRoadAccessGranary`) — искатель работы (порог 100), проверку кладовщика (`WAREHOUSEMAN` — при наличии выход), задачу (`buildingGranaryDetermineWorkerTask`): при `task != GRANARY_TASK_NONE` создать фигуру `WAREHOUSEMAN` на точке дороги с направлением `DIR_4_BOTTOM`, действием `FIGURE_ACTION_50_WAREHOUSEMAN_CREATED`, `resourceId = task`; записать id в `figureId` и `buildingId` фигуры.

#### Scenario: Задача есть

- **WHEN** доступ к дороге есть, кладовщика нет и задача != `GRANARY_TASK_NONE`
- **THEN** создан кладовщик с `resourceId = task`

#### Scenario: Задачи нет

- **WHEN** задача == `GRANARY_TASK_NONE`
- **THEN** фигура не создана

### Requirement: Фигуры башни

`spawnFigureTower(b)` SHALL: проверить проблему рабочих; при доступе к дороге — искатель работы (порог 50); при `numWorkers <= 0` — выход; если `figureId4 == 0` и `figureId != 0` — создать баллисту (`BALLISTA`) в `(b.x, b.y)`, записать id в `figureId4` и действие `FIGURE_ACTION_180_BALLISTA_CREATED`; затем проверить наблюдателя (`TOWER_SENTRY`, с обнулением устаревшего `figureId`); если `figureId <= 0` — запросить наблюдателя (`buildingBarracksRequestTowerSentry`).

#### Scenario: Есть наблюдатель, нет баллисты

- **WHEN** `figureId4 == 0` и `figureId != 0`
- **THEN** создана баллиста, записана в `figureId4`

#### Scenario: Наблюдателя нет

- **WHEN** после проверки `figureId <= 0`
- **THEN** вызван `buildingBarracksRequestTowerSentry()`

#### Scenario: Рабочих нет

- **WHEN** `numWorkers <= 0`
- **THEN** выход до создания баллисты и запроса наблюдателя

### Requirement: Фигуры инженерного поста и префектуры

`spawnFigureEngineersPost(b)` / `spawnFigurePrefecture(b)` SHALL: проверить проблему рабочих; при наличии фигуры `ENGINEER` (или `PREFECT`) — выход; при доступе к дороге — искатель работы (порог 100), задержку создания по проценту рабочих (0 — выход); при превышении порога — обнулить задержку, создать фигуру на точке дороги (направление `DIR_0_TOP`, действие `FIGURE_ACTION_60_ENGINEER_CREATED` или `FIGURE_ACTION_70_PREFECT_CREATED`), id записать в `figureId`.

#### Scenario: Фигура уже есть

- **WHEN** у здания есть живая фигура `ENGINEER` (или `PREFECT`) с `buildingId == b.id`
- **THEN** выход до создания новой

#### Scenario: Задержка прошла

- **WHEN** процент рабочих ≥ 1 и `figureSpawnDelay` превысил порог
- **THEN** создана фигура инженера/префекта, задержка обнулена

#### Scenario: Рабочих нет

- **WHEN** процент рабочих == 0
- **THEN** выход (фигура не создаётся)

### Requirement: Фигуры зрелищ

Обработчики зрелищ SHALL порождать фигуры entertainers с задержкой по проценту рабочих: колония актёров (`ACTOR`), школа гладиаторов (`GLADIATOR`), дом львов (`LION_TAMER`), колесница (`CHARIOTEER`) — с искателем работы и действием `FIGURE_ACTION_90_ENTERTAINER_AT_SCHOOL_CREATED`; амфитеатр/театр/коллеум — блужающая фигура с действием `FIGURE_ACTION_94_ENTERTAINER_ROAMING`; ипподром — колесничий и мини-лошади (`FIGURE_ACTION_200_HIPPODROME_HORSE_CREATED`) при отсутствии гонки.

#### Scenario: Ипподром без гонки

- **WHEN** ипподром — полная часть (`prevPartBuildingId == 0`), колесничий не создан, гонки нет (`cityEntertainmentHippodromeHasRace` == 0)
- **THEN** созданы две мини-лошади (`resourceId` 0 и 1, `speedMultiplier` 3 и 2)

#### Scenario: Коллеум с гладиаторской ветвью

- **WHEN** у коллеума `days1 > 0`
- **THEN** создан лев-укротитель (`FIGURE_LION_TAMER`), а не гладиатор

#### Scenario: Актёр уже есть в театре

- **WHEN** у театра есть живая фигура `ACTOR` с `buildingId == b.id`
- **THEN** выход до создания новой

#### Scenario: Часть ипподрома

- **WHEN** тип `HIPPODROME` и `prevPartBuildingId != 0`
- **THEN** выход (обработчик зрелищ не вызывается — пропуск в общем цикле)

### Requirement: Графика рынка

`setMarketGraphic(b)` SHALL при `state == IN_USE` выбрать группу изображений по привлекательности (`mapDesirabilityGet(b.gridOffset) <= 30` → `GROUP_BUILDING_MARKET`, иначе `GROUP_BUILDING_MARKET_FANCY`) и вызвать `mapBuildingTilesAdd(b.id, b.x, b.y, b.size, imageGroup(...), TERRAIN_BUILDING)`.

#### Scenario: Привлекательность низкая

- **WHEN** `mapDesirabilityGet(b.gridOffset) <= 30`
- **THEN** графика рынка — `GROUP_BUILDING_MARKET`

#### Scenario: Привлекательность высокая

- **WHEN** `mapDesirabilityGet(b.gridOffset) > 30`
- **THEN** графика рынка — `GROUP_BUILDING_MARKET_FANCY`

### Requirement: Фигуры рынка

`spawnFigureMarket(b)` SHALL: вызвать графику рынка, проверить проблему рабочих; при доступе к дороге — искатель работы (порог 50), задержку по проценту рабочих (0 — выход), блужающего торговца (`MARKET_TRADER`) и покупателя (`MARKET_BUYER`): при наличии склада назначения (`buildingMarketGetStorageDestination(b) > 0`) — действие `FIGURE_ACTION_145_MARKET_BUYER_GOING_TO_STORAGE` с точкой дороги склада, иначе `FIGURE_ACTION_146_MARKET_BUYER_RETURNING`.

#### Scenario: Покупатель создан к складу с дорогой

- **WHEN** склад назначения имеет доступ к дороге (размером или 3)
- **THEN** у покупателя `destinationX/Y` — точка дороги склада, действие `FIGURE_ACTION_145_MARKET_BUYER_GOING_TO_STORAGE`, `collectingItemId` = `data.market.fetchInventoryId`

#### Scenario: Покупатель создан к складу без дороги

- **WHEN** у склада назначения нет доступа к дороге
- **THEN** действие `FIGURE_ACTION_146_MARKET_BUYER_RETURNING`, `destinationX/Y` — текущая позиция фигуры

#### Scenario: Склада назначения нет

- **WHEN** `buildingMarketGetStorageDestination(b)` возвращает 0
- **THEN** покупатель не создан

### Requirement: Графика бани

`setBathhouseGraphic(b)` SHALL при `state == IN_USE` вычислить `hasWaterAccess` (`mapTerrainExistsTileInAreaWithType(b.x, b.y, b.size, TERRAIN_RESERVOIR_RANGE) != 0`), выбрать группу изображений бани (вода/суша × обычная/изящная по привлекательности > 30) и вызвать `mapBuildingTilesAdd(b.id, b.x, b.y, b.size, imageGroup(...), TERRAIN_BUILDING)`.

#### Scenario: Вода есть

- **WHEN** в области здания есть тайл `TERRAIN_RESERVOIR_RANGE`
- **THEN** `hasWaterAccess` истинно, графика — с водой

#### Scenario: Воды нет

- **WHEN** `hasWaterAccess` ложно
- **THEN** графика без воды

### Requirement: Фигуры бани

`spawnFigureBathhouse(b)` SHALL: вызвать графику бани, проверить проблему рабочих; при `hasWaterAccess == 0` — `showOnProblemOverlay = 2`; при наличии фигуры `BATHHOUSE_WORKER` — выход; при доступе к дороге и воде — искатель работы (порог 50), задержку по `defaultSpawnDelay` (0 — выход); при превышении порога — блужающий работник бани (`createRoamingFigure`).

#### Scenario: Воды нет

- **WHEN** `hasWaterAccess == 0`
- **THEN** `showOnProblemOverlay = 2`, работник не создан

#### Scenario: Работник уже есть

- **WHEN** у бани есть живая фигура `BATHHOUSE_WORKER` с `buildingId == b.id`
- **THEN** выход до создания новой

### Requirement: Фигуры гражданских зданий

Обработчики гражданских зданий SHALL порождать фигуры с искателем работы (порог 50) и задержкой по `defaultSpawnDelay` (0 — выход): школа — 4 блужающих `SCHOOL_CHILD`; библиотека — `LIBRARIAN`; академия — `TEACHER`; цирюльник — `BARBER`; врач — `DOCTOR`; больница — `SURGEON`; храм — `PRIEST`; сенат/форум — графика сената и `TAX_COLLECTOR` (`FIGURE_ACTION_40_TAX_COLLECTOR_CREATED`); миссионерский пост — `MISSIONARY` при работающем населении.

#### Scenario: Школа — четыре ребёнка

- **WHEN** задержка школы прошла и ребёнка `SCHOOL_CHILD` нет
- **THEN** созданы 4 фигуры `SCHOOL_CHILD` с блужданием; id первого записан в `figureId`

#### Scenario: Храм без рабочих

- **WHEN** `modelGetBuilding(b.type).laborers <= 0`
- **THEN** задержка храма равна 7 (не зависит от процента рабочих)

#### Scenario: Сенат — графика

- **WHEN** тип здания — `SENATE` и привлекательность > 30
- **THEN** графика сената — `GROUP_BUILDING_SENATE_FANCY` (иначе `GROUP_BUILDING_SENATE`)

#### Scenario: Миссионерский пост с населением

- **WHEN** тип `MISSION_POST`, дорога есть, `cityPopulation() > 0` и задержка > 1
- **THEN** вызван `cityBuildingsSetMissionPostOperational()`, задержка обнулена, создан блужающий миссионер

### Requirement: Фигуры фабрики и причала

Фабрика (`spawnFigureIndustry`) SHALL: при доступе к дороге — искатель работы, проверка возчика (`CART_PUSHER`); при `buildingIndustryHasProducedResource(b)` — `buildingIndustryStartNewProduction(b)` и возчик с `resourceId = b.outputResourceId`, `waitTicks = 30`, действием `FIGURE_ACTION_20_CARTPUSHER_INITIAL`. Причал (`spawnFigureWharf`) SHALL: валидация рыбацкого судна; при задержке — обнуление, `hasFish = 0`, `outputResourceId = RESOURCE_MEAT`, возчик с мясом.

#### Scenario: Фабрика произвела ресурс

- **WHEN** `buildingIndustryHasProducedResource(b)` истинно
- **THEN** вызван `buildingIndustryStartNewProduction(b)`, создан возчик с `resourceId = b.outputResourceId` и `waitTicks = 30`

#### Scenario: Причал с задержкой

- **WHEN** `figureSpawnDelay != 0` у причала
- **THEN** задержка обнулена, `hasFish = 0`, `outputResourceId = RESOURCE_MEAT`, создан возчик с мясом

### Requirement: Фигуры верфи и дока

Верфь (`spawnFigureShipyard`) SHALL: при доступе к дороге — искатель работы, проверка `FISHING_BOAT`; прогресс по проценту рабочих; при `progress >= 160` — обнулить прогресс, при `mapWaterCanSpawnFishingBoat` создать `FISHING_BOAT` в точке воды. Док (`spawnFigureDock`) SHALL: максимум докеров по проценту рабочих; подсчёт существующих по `data.dock.dockerIds`; при избытке — убийство одного (`FIGURE_STATE_DEAD`, с конца); при недоборе — создание `DOCKER` в первый пустой слот.

#### Scenario: Верфь накопила прогресс

- **WHEN** `data.industry.progress >= 160` и вода может породить судно
- **THEN** прогресс обнулён, создано `FISHING_BOAT` в точке воды (действие `FIGURE_ACTION_190_FISHING_BOAT_CREATED`)

#### Scenario: Док с избытком докеров

- **WHEN** существующих докеров больше максимума по проценту рабочих
- **THEN** один докер (с конца массива слотов) помечен `FIGURE_STATE_DEAD`

### Requirement: Фигуры туземцев

Хижина (`spawnFigureNativeHut`) SHALL: графика `GROUP_BUILDING_NATIVE` + случайный вариант; при `subtype.nativeMeetingCenterId > 0` и смежной дороге/открытой земле — задержка > 4 → обнулить, создать `INDIGENOUS_NATIVE` в точке выхода. Собрание (`spawnFigureNativeMeeting`) SHALL: графика; при `cityBuildingsIsMissionPostOperational()` и отсутствии `NATIVE_TRADER` — смежная клетка, задержка > 8 → обнулить, создать `NATIVE_TRADER`.

#### Scenario: Хижина с центром собраний

- **WHEN** `subtype.nativeMeetingCenterId > 0` и смежная дорога/открытая земля есть, задержка > 4
- **THEN** создан туземец в точке выхода (действие `FIGURE_ACTION_158_NATIVE_CREATED`)

#### Scenario: Собрание с работающим миссионерским постом

- **WHEN** `cityBuildingsIsMissionPostOperational()` истинно, торговца нет, задержка > 8
- **THEN** создан торговый пост-туземец (`NATIVE_TRADER`, действие `FIGURE_ACTION_162_NATIVE_TRADER_CREATED`)

### Requirement: Прогресс урожая туземцев

`updateNativeCropProgress(b)` SHALL: увеличить `data.industry.progress`; при `progress >= 5` — обнулить; установить графику `mapImageSet(b.gridOffset, imageGroup(GROUP_BUILDING_FARM_CROPS) + progress)`.

#### Scenario: Урожай достиг предела

- **WHEN** `data.industry.progress >= 5`
- **THEN** прогресс обнулён, графика — первая стадия урожая

### Requirement: Фигуры военных зданий

Казармы (`spawnFigureBarracks`) SHALL: при доступе к дороге — искатель работы (порог 100), задержка по проценту рабочих (0 — выход); при превышении — обнулить задержку, повторить поиск дороги, при неудаче `buildingBarracksCreateTowerSentry(b, road.x, road.y)` — `buildingBarracksCreateSoldier(b, road.x, road.y)`. Военная академия (`spawnFigureMilitaryAcademy`) SHALL: при доступе к дороге — искатель работы (порог 100). Форт (`FORT`) SHALL: `formationLegionUpdateRecruitStatus(b)`.

#### Scenario: Казармы — задержка прошла

- **WHEN** задержка казарм превышена и дорога найдена
- **THEN** создан наблюдатель башни (если вернулось 0 — солдат)

#### Scenario: Форт

- **WHEN** тип здания — `FORT`
- **THEN** вызван `formationLegionUpdateRecruitStatus(b)`

### Requirement: Задержки создания фигур по проценту рабочих

`defaultSpawnDelay(b)` SHALL вернуть задержку по проценту рабочих (`workerPercentage`): 100 → 3, 75 → 7, 50 → 15, 25 → 29, 1 → 44, иначе 0. `createRoamingFigure(b, x, y, type)` SHALL создать блужающую фигуру типа `type` в `(x, y)`, записать id в `figureId`, инициализировать блуждание. `hasFigureOfType`/`hasFigureOfTypes` SHALL: при `figureId <= 0` — 0; иначе живая фигура с `buildingId == b.id` и совпадающим типом — 1; иначе обнулить `figureId` и вернуть 0.

#### Scenario: Процент рабочих 100

- **WHEN** `workerPercentage(b) >= 100`
- **THEN** `defaultSpawnDelay` возвращает 3

#### Scenario: Рабочих нет

- **WHEN** `workerPercentage(b) == 0`
- **THEN** `defaultSpawnDelay` возвращает 0

#### Scenario: Ссылка на фигуру устарела

- **WHEN** `figureId != 0`, но фигура не живая, или `buildingId` не совпадает, или тип не совпадает
- **THEN** `figureId` обнулён, возвращено 0

### Requirement: Единственный Kotlin-файл и документация

Всё содержимое `building/figure.c` и `building/figure.h` SHALL быть в одном Kotlin-файле `building/Figure.kt` (package `com.bsl90.exp.julius.building`): 45 static-функций — `private fun`, 1 публичная функция — `public fun` в порядке C-файла. KDoc на русском у каждой функции, класса и переменной: описание, `@param`/`@return`, C-имя функции в первой строке; у заглушек зависимостей — слово **заглушка**, C-файл и последствия.

#### Scenario: Порядок объявлений

- **WHEN** файл `building/Figure.kt` прочитан
- **THEN** порядок функций совпадает с порядком объявлений в `building/figure.c`

#### Scenario: Документация

- **WHEN** любая функция/класс/переменная модуля проверена
- **THEN** у неё есть KDoc с C-именем; у заглушек — пометка **заглушка** с C-файлом и последствиями

### Requirement: Компиляция как критерий приёмки

Единственная проверка корректности переноса SHALL быть успешная компиляция проекта (`mvn compile` из корня репозитория). Тесты на этом этапе не пишутся.

#### Scenario: Успешная компиляция

- **WHEN** выполнен `mvn compile`
- **THEN** сборка завершена с `BUILD SUCCESS`

### Requirement: Маркер обработанного файла

После успешной компиляции SHALL быть создан пустой файл `original/src/building/figure.done` — флаг переноса модуля. Если маркер уже существует до начала работ — задача прерывается с сообщением.

#### Scenario: Маркер создан

- **WHEN** все этапы переноса выполнены и компиляция успешна
- **THEN** файл `original/src/building/figure.done` существует и пуст

#### Scenario: Маркер уже существует

- **WHEN** проверка перед началом работ обнаружила `original/src/building/figure.done`
- **THEN** работы прерваны с сообщением пользователю