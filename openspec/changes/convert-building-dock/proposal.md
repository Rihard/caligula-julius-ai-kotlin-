# Proposal

## Why

Тринадцатый модуль конвертации исходного кода игры Julius (C, папка `original/`) на Kotlin. Модуль дока — `original/src/building/dock.c` (123 строки) + `dock.h` (5 публичных функций) — владеет портовой логикой дока: подсчёт простаивающих докеров (`building_dock_count_idle_dockers`), обновление доступа к открытой воде для всех дока-зданий города (`building_dock_update_open_water_access`), проверка соединения дока с открытой водой (`building_dock_is_connected_to_open_water` — используется при размещении дока) и подбор целей для торговых кораблей — свободный причал (`building_dock_get_free_destination`, с резервированием `trade_ship_id`) и место в очереди (`building_dock_get_queue_destination`, два позиционных слота по ориентации дока). C-потребители — 4 модуля: `building/construction_building.c` (перенесён — Kotlin-вызов в `ConstructionBuilding.kt:664`), `figuretype/trader.c`, `game/tick.c` и `widget/city_without_overlay.c` (не перенесены). В Kotlin файл `building/Dock.kt` существует, но является заглушкой: единственная функция `buildingDockIsConnectedToOpenWater` всегда возвращает 1 (KDoc помечает её «заглушка») — случай требования 2 задачи: файл переписывается. Зависимости: 12 сущностей уже есть в Kotlin (реальные порты и существующие заглушки), не хватает 7 функций-заглушек в 6 файлах (2 новых файла) и 2 констант.

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/building/Dock.kt` (существующий файл-заглушка): перенести 5 публичных функций (`buildingDockCountIdleDockers`, `buildingDockUpdateOpenWaterAccess`, `buildingDockIsConnectedToOpenWater`, `buildingDockGetFreeDestination`, `buildingDockGetQueueDestination`) из `original/src/building/dock.c`/`.h` в один Kotlin-файл (содержимое `.c` и `.h` — в одном файле), по методологии скилла `convert-c-to-kotlin`. Файл помечен заглушкой в KDoc → переписывается (требование 2 задачи).
- Выходные параметры `map_point *tile` → мутабельный параметр `MapPoint` (прецедент `buildingGetBarracksForWeapon` в `Barracks.kt`); доступ к union-ветке `data.dock` — через `dock.data.dock ?: DockData()` (чтение) и `DockData().also { copy }` (запись `tradeShipId`, прецедент `ConstructionBuilding.kt:507`).
- Добавить константы (2): `figure/Actions.kt` — `FIGURE_ACTION_132_DOCKER_IDLING(132)`, `FIGURE_ACTION_133_DOCKER_IMPORT_QUEUE(133)` (из `original/src/figure/action.h:81–82` — действия докеров: простой и очередь на импорт). Значения сверены с C.
- Добавить заглушки зависимостей (7 функций в 6 файлах; все — **заглушки** до переноса соответствующих C-модулей; один C-модуль — один Kotlin-файл):
  - `scenario/ScenarioMap.kt` (новый файл — первый файл модуля `scenario/map.c`; имя `Map` занято `kotlin.collections.Map`, поэтому `ScenarioMap`) — `scenarioMapRiverEntry()` (C `scenario/map.c:47`, точка входа реки для водных маршрутов);
  - `map/Routing.kt` (существующий файл-заглушка модуля `map/routing.c`, дополняется на месте) — `mapRoutingCalculateDistancesWaterBoat(x, y)` (C `map/routing.c:201`, пересчёт водных расстояний для лодок от точки);
  - `map/Terrain.kt` (существующий файл-заглушка модуля `map/terrain.c`, дополняется на месте) — `mapTerrainIsAdjacentToOpenWater(x, y, size)` (C `map/terrain.c:235`, проверка смежности с открытой водой по соседним тайлам);
  - `city/Buildings.kt` (существующий файл-заглушка модуля `city/buildings.c`, дополняется на месте) — `cityBuildingsHasWorkingDock()` (C `city/buildings.c:173`, наличие работающих доков) и `cityBuildingsGetWorkingDock(index)` (C `city/buildings.c:178`, id работающего дока по индексу);
  - `map/Point.kt` (существующий файл модуля `map/point`, дополняется на месте) — `mapPointStoreResult(x, y, point)` (C `map/point.c:5`, запись результата в точку + кэш `last`);
  - `map/MapFigure.kt` (новый файл — первый файл модуля `map/figure.c`; имя по прецеденту `MapBuilding.kt`/`MapImage.kt`) — `mapHasFigureAt(gridOffset)` (C `map/figure.c:7`, наличие фигуры в клетке).
- Уже есть в Kotlin и используется как есть: `figureGet` (`figure/Figure.kt:70` — заглушка, возвращает новую `Figure` с `actionState = 0`), `buildingGet` (`building/Building.kt:652`), `mapGridOffset` (`map/Grid.kt:83` — заглушка, всегда 0), `MAX_BUILDINGS` (`Building.kt:60`), enum `BuildingType` (`DOCK`), enum `BuildingState` (`IN_USE`), `MapPoint` (`map/Point.kt`); поля `Building`: `state`, `houseSize`, `type`, `x`, `y`, `hasWaterAccess` (`Boolean`), `data` (`BuildingData`); поля `DockData`: `orientation`, `dockerIds` (`IntArray(3)`), `tradeShipId`; поле `Figure`: `actionState`.
- Хорошая KDoc-документация каждой функции, класса и переменной.
- Проверка компиляции (`mvn compile`) как единственная проверка корректности — тесты на этом этапе не пишутся.
- Маркер обработки: пустой файл `original/src/building/dock.done` рядом с C-исходником. Если маркер уже существует — задача прерывается с сообщением (проверено: сейчас его нет).

## Capabilities

### New Capabilities

- `building-dock`: док — подсчёт простаивающих докеров по трём слотам дока; обновление флага доступа к открытой воде для всех работающих дока-зданий города; проверка соединения точки с открытой водой (требование размещения дока); подбор свободного причала для торгового корабля с резервированием `trade_ship_id` (с сохранением C-бага при 10 занятых доках) и подбор места в очереди из двух позиционных слотов по ориентации дока.

### Modified Capabilities

<!-- Нет: в openspec/specs/ пока building-animation, building-barracks, building-clone,
     building-construction-building, building-construction-clear, building-construction-routed,
     building-core, building-state-serialization. Единственное упоминание дока в существующих
     спеках — сценарий «Док» в building-construction-building (вызов
     buildingDockIsConnectedToOpenWater при размещении): сигнатура функции не меняется,
     меняется только её реализация (заглушка → перенос), требование потребителя не меняется.
     Заглушки зависимостей добавляются в файлы существующих C-модулей (scenario/map.c,
     map/routing.c, map/terrain.c, city/buildings.c, map/point.c, map/figure.c), чьи спеки
     ещё не создавались. Требование ни одной из существующих спеков не меняется. -->

## Impact

- Код: переписанный `building/Dock.kt` в `src/main/kotlin/com/bsl90/exp/julius/building/`; расширение `figure/Actions.kt` (+2 константы), `map/Routing.kt` (+1 функция), `map/Terrain.kt` (+1 функция), `city/Buildings.kt` (+2 функции), `map/Point.kt` (+1 функция); новые файлы-заглушки `scenario/ScenarioMap.kt` (+1 функция, первый файл модуля `scenario/map.c` и второй файл пакета `scenario`), `map/MapFigure.kt` (+1 функция, первый файл модуля `map/figure.c`).
- Оригинальный код: только новый пустой файл-маркер `original/src/building/dock.done` (единственное изменение в `original/`).
- Зависимости: нет новых; сборка Maven (`pom.xml`), Kotlin.
- Вызывающий код: `buildingDockIsConnectedToOpenWater` вызывается из `buildingConstructionPlaceBuilding` (`ConstructionBuilding.kt:664`) — поведение ветки `BUILDING_DOCK` меняется с «всегда 1» (заглушка) на реальную проверку смежности с открытой водой (при заглушечной зависимости `mapTerrainIsAdjacentToOpenWater` → всегда 0: размещение дока всегда блокируется предупреждением `WARNING_DOCK_OPEN_WATER_NEEDED` — это поведение C при нетронутых зависимостях); остальные 4 функции пока никем не вызываются в Kotlin (C-потребители `figuretype/trader.c`, `game/tick.c`, `widget/city_without_overlay.c` не перенесены).
- Процесс: тринадцатый модуль конвертации после `animation`, `barracks`, `building_state`, `building`, `clone`, `construction_building`, `construction_clear`, `construction_routed` (архивные changes), `construction_warning` (change `convert-building-construction-warning`), `construction` (change `convert-building-construction`), `count` (change `convert-building-count`) и `destruction` (change `convert-building-destruction`).