# Design

## Context

Модуль `original/src/building/dock.c` (123 строки) + `dock.h` (5 публичных функций) — тринадцатый модуль конвертации C → Kotlin после `animation`, `barracks`, `building_state`, `building`, `clone`, `construction_building`, `construction_clear`, `construction_routed` (архивные changes), `construction_warning` (change `convert-building-construction-warning`), `construction` (change `convert-building-construction`), `count` (change `convert-building-count`) и `destruction` (change `convert-building-destruction`). Методология переноса задана скиллом `convert-c-to-kotlin` (`.agents/skills/convert-c-to-kotlin/`): type-mapping, module-conventions, stubs-and-markers. Сборка — Maven (`pom.xml`), Kotlin JVM. Мотивация — см. proposal.md.

Состояние зависимостей на момент планирования (проверено по коду, не по документации):

- **Уже есть в Kotlin (реальные порты):** `buildingGet` (`building/Building.kt:652`); enum `BuildingType` (`DOCK` — `building/Type.kt`), enum `BuildingState` (`IN_USE` — `building/BuildingState.kt`), `MAX_BUILDINGS(2000)` (`Building.kt:60`); поля `Building`: `state` (`Int`), `houseSize`, `type` (`BuildingType`), `x`, `y`, `hasWaterAccess` (`Boolean`, `Building.kt:203`), `data` (`BuildingData`); поля `DockData` (`Building.kt:327–342`): `orientation`, `dockerIds` (`IntArray(3)`), `tradeShipId`; поле `Figure`: `actionState` (`figure/Figure.kt:24`); `MapPoint` (`map/Point.kt:6`).
- **Уже есть в Kotlin (существующие заглушки, используются как есть):** `figureGet` (`figure/Figure.kt:70` — возвращает новую `Figure` с `actionState = 0`), `mapGridOffset` (`map/Grid.kt:83` — всегда 0).
- **Нет (7 функций в 6 файлах):** `scenarioMapRiverEntry` (`scenario/map.h:18`, реализация `scenario/map.c:47`), `mapRoutingCalculateDistancesWaterBoat` (`map/routing.h:14`, реализация `map/routing.c:201`), `mapTerrainIsAdjacentToOpenWater` (`map/terrain.h:74`, реализация `map/terrain.c:235`), `cityBuildingsHasWorkingDock`/`cityBuildingsGetWorkingDock` (`city/buildings.h:38/39`, реализация `city/buildings.c:173/178`), `mapPointStoreResult` (`map/point.h:25`, реализация `map/point.c:5`), `mapHasFigureAt` (`map/figure.h:19`, реализация `map/figure.c:7`).
- **Нет (константы):** `FIGURE_ACTION_132_DOCKER_IDLING(132)`, `FIGURE_ACTION_133_DOCKER_IMPORT_QUEUE(133)` (`figure/action.h:81–82` — члены enum `figure_action`).
- **Маркер:** `original/src/building/dock.done` отсутствует — конвертация не прерывается (требование 8 задачи).
- **`building/Dock.kt`** существует и является заглушкой: единственная функция `buildingDockIsConnectedToOpenWater(x, y)` возвращает 1, KDoc помечает её «заглушка» — случай требования 2 задачи (переписать). Единственный Kotlin-вызов — `buildingConstructionPlaceBuilding` (`ConstructionBuilding.kt:664`, ветка `BUILDING_DOCK`). C-потребители остальных функций — `figuretype/trader.c` (4 вызова), `game/tick.c:135`, `widget/city_without_overlay.c:310` — не перенесены.

## Goals / Non-Goals

**Goals:**

- Семантически точный перенос 5 публичных функций с сохранением порядка вызовов, границ циклов (3 слота докеров, `MAX_BUILDINGS` для перебора зданий, 10 индексов работающих доков), magic number (смещения `dx`/`dy` для четырёх ориентаций дока — два разных набора: причал и очередь) и побочных эффектов оригинала (резервирование `trade_ship_id`, запись в `tile`, установка `has_water_access`).
- Сохранение известного C-бага `building_dock_get_free_destination` (при 10 занятых доках всегда берётся последний — комментарий `dock.c:66`) — переносится как есть, баг описывается в KDoc (правило «не оптимизируй C-логику»).
- Заглушки зависимостей (7 функций в 6 файлах) и недостающие константы (2) — ровно тем объёмом, который требует dock.c.
- Компилируемый проект + маркер `dock.done`.

**Non-Goals:**

- Тесты (достаточно успешной компиляции — явное требование задачи).
- Реализация C-модулей-зависимостей (`scenario/map.c`, `map/routing.c`, `map/terrain.c`, `city/buildings.c`, `map/point.c`, `map/figure.c`) — только функции-заглушки.
- Перенос C-потребителей модуля (`figuretype/trader.c`, `game/tick.c`, `widget/city_without_overlay.c`) — 4 из 5 функций пока никем не вызываются в Kotlin.
- Изменения C-кода в `original/` (кроме пустого файла-маркера).
- Полное портирование enum `figure_action` (добавляются только два значения).
- Заполнение `DockData` (`dockerIds`, `tradeShipId`, `orientation` заполняются C-модулями `figuretype/docker.c` и `building/construction_building.c`, не портированными до конца) — модуль dock читает эти поля, но не инициализирует.

## Decisions

1. **Один Kotlin-файл `Dock.kt` — переписываемый файл-заглушка.** `.c` и `.h` → один `Dock.kt` в пакете `com.bsl90.exp.julius.building` (требование 5 задачи): 5 публичных функций — public top-level fun в порядке C-файла (`buildingDockCountIdleDockers`, `buildingDockUpdateOpenWaterAccess`, `buildingDockIsConnectedToOpenWater`, `buildingDockGetFreeDestination`, `buildingDockGetQueueDestination`). Существующий файл — заглушка (KDoc «заглушка») → переписывается целиком (требование 2 задачи); старая заглушка `buildingDockIsConnectedToOpenWater` заменяется реальным переносом.
   - Альтернатива: дополнить файл на месте, оставив старую KDoc-заготовку. Отклонена: требование 2 задачи — файл-заглушка переписывается; все 5 функций переносится заново в порядке C.
2. **Выходной параметр `map_point *tile` → мутабельный параметр `MapPoint`.** `buildingDockGetFreeDestination(shipId: Int, tile: MapPoint): Int` и `buildingDockGetQueueDestination(tile: MapPoint): Int` пишут координату в `tile` и возвращают id дока; `mapPointStoreResult(x, y, point)` мутирует `point`. Прецедент — `buildingGetBarracksForWeapon(resource, roadNetworkId, dst: MapPoint)` (`Barracks.kt:78`): тот же C-паттерн `map_point *dst` при `int`-возврате.
   - Альтернатива: возвращать `MapPoint` из `mapPointStoreResult` (type-mapping: выходной параметр → возвращаемое значение). Отклонена: у `buildingDockGet*` единственный `int`-результат — `tile` обязан быть параметром; единый мутабельный стиль для всего модуля.
3. **Доступ к union-ветке `data.dock` — через nullable-поля `BuildingData`.** Чтение (`dockerIds`, `tradeShipId`, `orientation`): `val dockData = dock.data.dock ?: DockData()` (прецедент `BuildingState.kt:150`); запись `tradeShipId` в `buildingDockGetFreeDestination`: `b.data.dock ?: DockData().also { b.data = b.data.copy(dock = it) }` (прецедент `ConstructionBuilding.kt:507`, `BuildingState.kt:337`). `DockData` — data class с `var`-полями, `dockerIds` — `IntArray(3)` (индексируется как в C).
   - Альтернатива: `!!`-оператор. Отклонена: конвенция проекта — `?: DockData()` с документированным дефолтом (нулевая ветка union = «данные ещё не заполнены»).
4. **`has_water_access` → `Boolean`.** Поле `Building.hasWaterAccess` уже `Boolean` (`Building.kt:203`): `b.hasWaterAccess = mapTerrainIsAdjacentToOpenWater(b.x, b.y, 3) != 0` (C присваивает 1/0 по результату проверки).
5. **Сравнение состояния через `BuildingState.IN_USE.value`; тип — enum-поле.** `b.state == BuildingState.IN_USE.value` (прецедент `Count.kt:156`); `b.type == BuildingType.DOCK` (поле `type` уже `BuildingType`).
6. **Заглушки зависимостей — по одному файлу на C-модуль (правило stubs-and-markers), 6 файлов:**
   - `scenario/ScenarioMap.kt` (новый файл — первый файл модуля `scenario/map.c`, второй файл пакета `scenario`) — `scenarioMapRiverEntry(): MapPoint` (C `scenario/map.c:47`: возвращает `scenario.river_entry_point` из данных сценария). Имя файла: `Map` совпадает со стандартным `kotlin.collections.Map` → свободное имя `ScenarioMap` с пометкой C-модуля в KDoc (правило module-conventions об исключении имён).
   - `map/Routing.kt` (существующий файл-заглушка `map/routing.c`, дополняется на месте) — `mapRoutingCalculateDistancesWaterBoat(x: Int, y: Int)` (C `map/routing.c:201`: `clear_distances()` или `route_queue_boat` от клетки точки входа реки).
   - `map/Terrain.kt` (существующий файл-заглушка `map/terrain.c`, дополняется на месте) — `mapTerrainIsAdjacentToOpenWater(x: Int, y: Int, size: Int): Int` (C `map/terrain.c:235`: проход по соседним тайлам `map_grid_adjacent_offsets(size)`, проверка `TERRAIN_WATER` + `map_routing_distance > 0`).
   - `city/Buildings.kt` (существующий файл-заглушка `city/buildings.c`, дополняется на месте) — `cityBuildingsHasWorkingDock(): Int` (C `city/buildings.c:173`: `working_docks > 0`) и `cityBuildingsGetWorkingDock(index: Int): Int` (C `city/buildings.c:178`: `working_dock_ids[index]`).
   - `map/Point.kt` (существующий файл модуля `map/point` — типы `MapPoint`/`MapTile` из `map/point.h`, дополняется на месте) — `mapPointStoreResult(x: Int, y: Int, point: MapPoint)` (C `map/point.c:5`: запись x/y в точку и в static-кэш `last`).
   - `map/MapFigure.kt` (новый файл — первый файл модуля `map/figure.c`) — `mapHasFigureAt(gridOffset: Int): Int` (C `map/figure.c:7`: `map_grid_is_valid_offset` + `figures.items[grid_offset] > 0`). Имя файла: прецедент `MapBuilding.kt`/`MapImage.kt`/`MapProperty.kt`/`MapSprite.kt` — модули пакета `map` с префиксом `Map`, чтобы не путать с одноимёнными модулями других пакетов (`figure/figure.c` → `figure/Figure.kt`).
   - Каждая заглушка — с KDoc: слово **заглушка**, имя C-файла реальной реализации, что делает C, последствия (см. риск 1).
   - Альтернатива: положить все заглушки в `Dock.kt` рядом с потребителем. Отклонена: конвенция — заглушка живёт в файле своего C-модуля (прецеденты destruction/count).
7. **Возвращаемые значения/тела заглушек — «нетронутое состояние»:**
   - `scenarioMapRiverEntry()` → `MapPoint()` (0, 0): данные сценария (`scenario.river_entry_point`) ещё не портированы; C в нетронутом состоянии возвращает нулевую точку. Последствие: водные расстояния для лодок считаются от (0, 0);
   - `mapRoutingCalculateDistancesWaterBoat(x, y)` → пустое тело: водные расстояния не пересчитываются;
   - `mapTerrainIsAdjacentToOpenWater(x, y, size)` → 0: «открытой воды рядом нет». Последствие: `hasWaterAccess` всех доков всегда 0; `buildingDockIsConnectedToOpenWater` всегда 0 — размещение дока всегда блокируется `WARNING_DOCK_OPEN_WATER_NEEDED`;
   - `cityBuildingsHasWorkingDock()` → 0: работающих доков нет. Последствие: `buildingDockGetFreeDestination`/`buildingDockGetQueueDestination` возвращают 0 сразу;
   - `cityBuildingsGetWorkingDock(index)` → 0: идентификатор работающего дока не возвращается;
   - `mapPointStoreResult(x, y, point)` → пишет `point.x = x`, `point.y = y` (поведение C в нетронутом состоянии); static-кэш `last` не обновляется — `map_point_get_last_result` ещё не портирована и его не читает;
   - `mapHasFigureAt(gridOffset)` → 0: «в клетке нет фигуры». Последствие: первая позиция очереди всегда свободна.
   - Последствия фиксируются в KDoc каждой заглушки. Состояние самого модуля (поля `Building`, `DockData`) при этом меняется по-настоящему — заглушки инертны только в части карты, маршрутов и городских счётчиков.
8. **Константы — по владельцу C-заголовка:** `FIGURE_ACTION_132_DOCKER_IDLING(132)` и `FIGURE_ACTION_133_DOCKER_IMPORT_QUEUE(133)` → `figure/Actions.kt` (порт `figure/action.h`, файл уже содержит частичный набор констант `FIGURE_ACTION_*`/`FIGURE_STATE_*`; вставить по значению рядом с другими `FIGURE_ACTION_*`). Значения — `const val` с KDoc по образцу существующих констант.
   - Альтернатива: константы в `Dock.kt`. Отклонена: владелец enum — `figure/action.h`, файл-владелец уже существует.
9. **Верификация — `mvn compile`.** Единственный критерий приёмки (требование 6 задачи). Тесты отложены до отдельного прохода.

## Risks / Trade-offs

- [`mapTerrainIsAdjacentToOpenWater` — заглушка (всегда 0) → поведение ветки `BUILDING_DOCK` в `buildingConstructionPlaceBuilding` меняется с «всегда 1» (старая заглушка) на «всегда 0»: размещение дока всегда блокируется `WARNING_DOCK_OPEN_WATER_NEEDED`] → это поведение C при нетронутом зависимом модуле (требование 2 задачи: заглушка переписывается реальным переносом); после переноса `map/terrain.c` (+ `map/routing.c`, `scenario/map.c`) проверка заработает. Зафиксировано в KDoc `buildingDockIsConnectedToOpenWater` и в KDoc заглушки.
- [`figureGet` — заглушка (новая `Figure` с `actionState = 0`) → `buildingDockCountIdleDockers` всегда возвращает 0] → двойная инертность: `dockerIds` заполняются `figuretype/docker.c` (не портирована) и в нетронутом состоянии все нулевые — слоты пропускаются до обращения к `figureGet`. После переноса `figure/figure.c` и `figuretype/docker.c` подсчёт заработает. Зафиксировано в KDoc функции.
- [`cityBuildingsHasWorkingDock` — заглушка (всегда 0) → `buildingDockGetFreeDestination`/`buildingDockGetQueueDestination` возвращают 0 сразу] → торговые корабли не находят док; но C-потребители (`figuretype/trader.c`) не перенесены — вызывающего кода пока нет. Счётчик `working_docks` не отслеживается: `cityBuildingsAddWorkingDock` (`city/Buildings.kt:332`) — существующая заглушка с пустым телом. После переноса `city/buildings.c` заработает. Зафиксировано в KDoc заглушек.
- [`mapHasFigureAt` — заглушка (всегда 0) → первая позиция очереди всегда свободна] → `buildingDockGetQueueDestination` вернёт первый попавшийся работающий док без проверки занятости; но до неё не доходит: `cityBuildingsHasWorkingDock` тоже заглушка. После переноса `map/figure.c` проверка заработает. Зафиксировано в KDoc заглушки.
- [`mapGridOffset` — существующая заглушка (всегда 0) → `mapHasFigureAt(mapGridOffset(...))` всегда `mapHasFigureAt(0)`] → обе функции инертны; после переноса `map/grid.c` и `map/figure.c` расхождение исчезнет. Зафиксировано в KDoc `buildingDockGetQueueDestination`.
- [`mapPointStoreResult` не обновляет static-кэш `last`] → читатель `map_point_get_last_result` пока не портирован; при её переносе кэш нужно будет добавить в `map/Point.kt`. Зафиксировано в KDoc заглушки.
- [Переписываемый/дополняемые файлы — общие (`Dock.kt`, `Terrain.kt`, `Routing.kt`, `Buildings.kt`, `Point.kt`, `Actions.kt`)] → `Dock.kt` переписывается целиком (требование 2 задачи), остальные — additive-изменения (новые функции/константы в конец файлов); существующие объявления не меняются. Риск только компиляционный, снимается `mvn compile`.
- [KDoc `DockData` в `Building.kt:324–325` («заполнение происходит при переносе модуля dock») устареет после этого change] → фактическое заполнение полей выполняет `figuretype/docker.c` и `building/construction_building.c`; правка KDoc — вне scope (требование «одна таска — один файл», Building.kt не затрагивается). Отмечено как кандидат на правку при следующем касании `Building.kt`.
- [Маркер `dock.done` поставлен раньше времени] → ставится только после успешного `mvn compile` (последний шаг).

## Workflow follow-up

- После ревью: `openspec validate convert-building-dock --strict`, затем архивация change (`openspec-archive-change`) — спека `building-dock` уйдёт в `openspec/specs/`.