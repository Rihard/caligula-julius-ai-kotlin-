# building-dock Specification

## Purpose

Док — портовая логика здания дока (`building/dock.c`): подсчёт простаивающих докеров по трём слотам дока; обновление флага доступа к открытой воде для всех работающих дока-зданий города; проверка соединения точки с открытой водой (требование размещения дока при строительстве); подбор целей для торговых кораблей — свободный причал с резервированием `trade_ship_id` и место в очереди из двух позиционных слотов по ориентации дока.

## Requirements

### Requirement: Подсчёт простаивающих докеров

`buildingDockCountIdleDockers(dock)` SHALL пройти по трём слотам докеров дока (`data.dock.dockerIds`, индексы 0–2) и для каждого ненулевого идентификатора получить фигуру (`figureGet`) и увеличить счётчик, если её `actionState` равен `FIGURE_ACTION_132_DOCKER_IDLING` или `FIGURE_ACTION_133_DOCKER_IMPORT_QUEUE`; вернуть счётчик.

#### Scenario: Докер простой

- **WHEN** в слоте дока ненулевой идентификатор и `actionState` фигуры равен `FIGURE_ACTION_132_DOCKER_IDLING`
- **THEN** счётчик увеличен на 1

#### Scenario: Докер в очереди на импорт

- **WHEN** в слоте дока ненулевой идентификатор и `actionState` фигуры равен `FIGURE_ACTION_133_DOCKER_IMPORT_QUEUE`
- **THEN** счётчик увеличен на 1

#### Scenario: Докер занят

- **WHEN** в слоте дока ненулевой идентификатор, но `actionState` фигуры — другое действие
- **THEN** счётчик не увеличен

#### Scenario: Пустой слот

- **WHEN** идентификатор в слоте дока равен 0
- **THEN** фигура не запрашивается, слот пропущен

### Requirement: Обновление доступа к открытой воде

`buildingDockUpdateOpenWaterAccess()` SHALL вычислить точку входа реки (`scenarioMapRiverEntry`), пересчитать водные расстояния для лодок от неё (`mapRoutingCalculateDistancesWaterBoat(riverEntry.x, riverEntry.y)`), пройти по зданиям `i = 1` до `MAX_BUILDINGS - 1` и для каждого здания в состоянии `IN_USE` с `houseSize == 0` и типом `DOCK` установить `hasWaterAccess` в 1, если `mapTerrainIsAdjacentToOpenWater(x, y, 3)` истинно, иначе в 0.

#### Scenario: Док у открытой воды

- **WHEN** здание — `IN_USE`, `houseSize == 0`, тип `DOCK` и клетка `(x, y)` смежна с открытой водой (`mapTerrainIsAdjacentToOpenWater(x, y, 3)`)
- **THEN** `hasWaterAccess` здания равен 1

#### Scenario: Док без открытой воды

- **WHEN** здание — `IN_USE`, `houseSize == 0`, тип `DOCK`, но смежной открытой воды нет
- **THEN** `hasWaterAccess` здания равен 0

#### Scenario: Не док

- **WHEN** здание не удовлетворяет условию (не `IN_USE`, или `houseSize != 0`, или тип не `DOCK`)
- **THEN** `hasWaterAccess` здания не изменяется

#### Scenario: Пересчёт водных расстояний

- **WHEN** вызвана `buildingDockUpdateOpenWaterAccess()`
- **THEN** сначала вызваны `scenarioMapRiverEntry()` и `mapRoutingCalculateDistancesWaterBoat` с его координатами — до перебора зданий

### Requirement: Соединение с открытой водой

`buildingDockIsConnectedToOpenWater(x, y)` SHALL вычислить точку входа реки (`scenarioMapRiverEntry`), пересчитать водные расстояния для лодок от неё (`mapRoutingCalculateDistancesWaterBoat(riverEntry.x, riverEntry.y)`) и вернуть 1, если `mapTerrainIsAdjacentToOpenWater(x, y, 3)` истинно, иначе 0. Функция используется веткой `BUILDING_DOCK` размещения здания (`buildingConstructionPlaceBuilding`).

#### Scenario: Точка у открытой воды

- **WHEN** клетка `(x, y)` смежна с открытой водой
- **THEN** возвращено 1; водные расстояния пересчитаны от точки входа реки

#### Scenario: Точка без открытой воды

- **WHEN** смежной открытой воды нет
- **THEN** возвращено 0

### Requirement: Свободный причал для торгового корабля

`buildingDockGetFreeDestination(shipId, tile)` SHALL: если `cityBuildingsHasWorkingDock()` ложно — вернуть 0; иначе выбрать первый работающий док (индексы 0–9, `cityBuildingsGetWorkingDock`) с `data.dock.tradeShipId` == 0 или `shipId` (нулевые id пропускаются); при идентификаторе ≤ 0 — 0; иначе вычислить смещение по `data.dock.orientation`, записать клетку `dock.x + dx`, `dock.y + dy` в `tile` (`mapPointStoreResult`), зарезервировать док (`tradeShipId = shipId`) и вернуть идентификатор дока.

#### Scenario: Нет работающих доков

- **WHEN** `cityBuildingsHasWorkingDock()` возвращает 0
- **THEN** возвращено 0; ни один док не просмотрен

#### Scenario: Свободный док найден

- **WHEN** у работающего дока `tradeShipId` равен 0
- **THEN** смещение вычислено по `data.dock.orientation` (0 → (1, −1), 1 → (3, 1), 2 → (1, 3), иначе → (−1, 1)); в `tile` записана клетка `dock.x + dx`, `dock.y + dy`; `tradeShipId` дока равен `shipId`; возвращён идентификатор дока

#### Scenario: Док зарезервирован тем же кораблём

- **WHEN** у работающего дока `tradeShipId` равен `shipId`
- **THEN** док выбран (повторное использование резерва тем же кораблём)

#### Scenario: Все десять доков заняты другими кораблями

- **WHEN** все 10 работающих доков имеют `tradeShipId`, отличный от `shipId`
- **THEN** сохранено поведение C: цикл завершается на последнем индексе, и возвращается идентификатор последнего дока независимо от его занятости (известный C-баг из комментария `dock.c:66`)

### Requirement: Место в очереди для торгового корабля

`buildingDockGetQueueDestination(tile)` SHALL: если `cityBuildingsHasWorkingDock()` ложно — вернуть 0; иначе два прохода по работающим докам (индексы 0–9, `cityBuildingsGetWorkingDock`, пропуская нулевые идентификаторы) — первая и вторая позиция очереди (смещения зависят от `data.dock.orientation`). В каждом проходе клетка записывается в `tile` (`mapPointStoreResult`), и если в ней нет фигуры (`mapHasFigureAt(mapGridOffset(...))` ложно) — возвращается идентификатор дока; иначе 0.

#### Scenario: Нет работающих доков

- **WHEN** `cityBuildingsHasWorkingDock()` возвращает 0
- **THEN** возвращено 0; ни один док не просмотрен

#### Scenario: Первая позиция свободна

- **WHEN** у работающего дока первая позиция очереди пуста (в клетке нет фигуры)
- **THEN** смещение первой позиции вычислено по `data.dock.orientation` (0 → (2, −2), 1 → (4, 2), 2 → (2, 4), иначе → (−2, 2)); в `tile` записана клетка первой позиции; возвращён идентификатор дока

#### Scenario: Первая позиция занята, вторая свободна

- **WHEN** у первого попавшегося дока в первой позиции стоит фигура, а во второй позиции фигуры нет
- **THEN** смещение второй позиции вычислено по `data.dock.orientation` (0 → (2, −3), 1 → (5, 2), 2 → (2, 5), иначе → (−3, 2)); в `tile` записана клетка второй позиции; возвращён идентификатор дока

#### Scenario: Обе позиции заняты у всех доков

- **WHEN** у каждого работающего дока обе позиции очереди заняты фигурами
- **THEN** возвращено 0; `tile` содержит координаты последней просчитанной клетки