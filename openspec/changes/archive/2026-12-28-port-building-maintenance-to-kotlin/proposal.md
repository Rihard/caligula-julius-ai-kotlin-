# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `building/maintenance.c` (+ `maintenance.h`) — содержание
зданий: направление распространения огня
(`building_maintenance_update_fire_direction`), горение и остывание горящих
руин с распространением огня по соседям
(`building_maintenance_update_burning_ruins`), поиск ближайшей горящей руины
(`building_maintenance_get_closest_burning_ruin`), риск пожара и обрушения
зданий (`building_maintenance_check_fire_collapse`) и проверка доступности
Рима по дорогам с выселением жителей и предупреждением «город в ловушке»
(`building_maintenance_check_rome_access`). Kotlin-файл
`building/Maintenance.kt` **отсутствует** (создаётся с нуля), маркера
`maintenance.done` в `original/src/building/` нет, Kotlin-вызывающих кода
нет (C-вызывающие модули — `game/tick.c` и др. — ещё не портированы).
Ядро зависимостей (реестр зданий, список горящих, деструкция, поля
`Building`) уже портировано; недостающие ~20 объявлений — побочные эффекты на
границе карты/города, закрываются заглушками по одному файлу на C-модуль.

## What Changes

- Создать `src/main/kotlin/com/bsl90/exp/julius/building/Maintenance.kt`:
  полный порт `maintenance.c` + `maintenance.h` в одном файле — 5 публичных
  функций (`buildingMaintenanceUpdateFireDirection`,
  `buildingMaintenanceUpdateBurningRuins`,
  `buildingMaintenanceGetClosestBurningRuin`,
  `buildingMaintenanceCheckFireCollapse`,
  `buildingMaintenanceCheckRomeAccess`), 2 приватных хелпера
  (`collapseBuilding`, `fireBuilding`), файловый `private var
  fireSpreadDirection` (C-static) и data class результата
  `BuildingMaintenanceClosestBurningRuinResult` (C-выходной параметр
  `int *distance`) — с KDoc-документацией каждого объявления.
- Заглушки недостающих зависимостей (по одному файлу на C-модуль, с явной
  пометкой «заглушка» в KDoc):
  - `city/Message.kt` (существующий файл) — константы `MESSAGE_CAT_FIRE = 1`,
    `MESSAGE_CAT_COLLAPSE = 2`, `MESSAGE_COLLAPSED_BUILDING = 13`,
    `MESSAGE_ROAD_TO_ROME_OBSTRUCTED = 116` (`city/message.h`) и функции
    `cityMessageApplySoundInterval(category)` (`city/message.h:164`),
    `cityMessagePostWithPopupDelay(category, messageType, param1, param2)`
    (`city/message.h:168`).
  - `city/Warning.kt` (существующий файл) — константы
    `WARNING_CITY_BOXED_IN = 63`,
    `WARNING_CITY_BOXED_IN_PEOPLE_WILL_PERISH = 64` (`city/warning.h:57–58`).
  - `city/Map.kt` (**новый файл**) — `cityMapEntryPoint(): MapTile` и
    `cityMapExitPoint(): MapTile` (`city/map.c:6–13`, объявление
    `city/map.h:6–7`): в C возвращают указатели на тайлы входа/выхода из
    `city_data.map`; заглушка возвращает обнулённый `MapTile` (тип уже есть в
    `map/Point.kt:20`).
  - `city/Sentiment.kt` (**новый файл**) —
    `citySentimentResetProtestersCriminals()` (`city/sentiment.c:53–57`,
    объявление `city/sentiment.h:12`): в C обнуляет счётчики
    протестующих/преступников; no-op заглушка.
  - `game/Tutorial.kt` (**новый файл**) — `tutorialExtraFireRisk()`,
    `tutorialExtraDamageRisk()`, `tutorialHandleFire()`,
    `tutorialHandleCollapse()` (`game/tutorial.c:152–187`, объявление
    `game/tutorial.h`): обучение первого пожара/обрушения; заглушки
    возвращают 0 («туториал не вмешивается»).
  - `city/Buildings.kt` (существующий файл) —
    `cityBuildingsGetTradeCenter(): Int` (заглушка 0) и
    `cityBuildingsSetTradeCenter(buildingId)` (no-op)
    (`city/buildings.h:19–20`).
  - `city/View.kt` (существующий файл) — `cityViewGoToGridOffset(gridOffset)`
    (no-op, `city/view.h:45`).
  - `map/Routing.kt` (существующий файл) — `mapRoutingCalculateDistances(x, y)`
    (no-op, `map/routing.h:13`) и
    `mapRoutingDeleteFirstWallOrAqueduct(x, y)` (no-op, `map/routing.h:19`).
  - `map/RoadAccess.kt` (существующий файл) —
    `mapClosestRoadWithinRadius`, `mapClosestReachableRoadWithinRadius`,
    `mapRoadToLargestNetwork`, `mapRoadToLargestNetworkHippodrome`
    (`map/road_access.h:14–18`); C-выходные параметры `int *x_road, *y_road`
    — мутируемый `MapPoint` (прецедент `mapPointStoreResult`).
  - `map/RoadNetwork.kt` (**новый файл**) — `mapRoadNetworkGet(gridOffset): Int`
    (`map/road_network.h:6`): id дорожной сети клетки; заглушка 0.
  - `map/Tiles.kt` (существующий файл) — `mapTilesUpdateAllEmptyLand()` и
    `mapTilesUpdateAllMeadow()` (no-op, `map/tiles.h:23,26`; в файле есть
    только region-варианты).
- Маркер `original/src/building/maintenance.done` — пустой файл-маркер
  обработки (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `building-maintenance`: поведение модуля содержания зданий — направление
  распространения огня; суточный проход горящих руин (остывание в rubble,
  распространение огня на соседние здания, список горящих); поиск ближайшей
  горящей руины (свободной или занятой в радиусе 2); суточная проверка риска
  пожара и обрушения каждого здания (урон, пожар по категориям домов,
  климат, туториал); суточная проверка доступности Рима (дорожный доступ
  домов, торговый центр, ипподром, выселение жителей, разрушение стен/
  акведуков при заблокированном выходе, предупреждение «город в ловушке»).

### Modified Capabilities

Нет. `building-destruction` описывает поведение `buildingDestroyByFire` /
`buildingDestroyByCollapse` / `buildingDestroyLastPlaced` — maintenance
только вызывает их; `building-core` — реестр зданий и список горящих —
тоже только вызывается. Дополнения `city/Message.kt`, `city/Warning.kt`,
`city/Buildings.kt`, `city/View.kt`, `map/Routing.kt`, `map/RoadAccess.kt`,
`map/Tiles.kt` — новые объявления (заглушки), существующие требования не
меняются.

## Impact

- **Новые файлы:** `src/main/kotlin/com/bsl90/exp/julius/building/Maintenance.kt`,
  `city/Map.kt`, `city/Sentiment.kt`, `game/Tutorial.kt`,
  `map/RoadNetwork.kt`, `original/src/building/maintenance.done`.
- **Изменяемые файлы:** `src/main/kotlin/com/bsl90/exp/julius/city/Message.kt`
  (4 константы + 2 функции), `city/Warning.kt` (2 константы),
  `city/Buildings.kt` (2 функции), `city/View.kt` (1 функция),
  `map/Routing.kt` (2 функции), `map/RoadAccess.kt` (4 функции),
  `map/Tiles.kt` (2 функции).
- **Зависимости, уже доступные:** `buildingGet`, `buildingGetHighestId`,
  `buildingMain`, `MAX_BUILDINGS` (`building/Building.kt`);
  `buildingListBurningClear/Add/Size/Items` (`building/List.kt`);
  `buildingDestroyByFire/ByCollapse/LastPlaced` (`building/Destruction.kt`);
  `BuildingState.IN_USE/UNDO/RUBBLE` (`building/BuildingState.kt`);
  `BuildingType.BURNING_RUIN/HIPPODROME/WAREHOUSE/WAREHOUSE_SPACE` и
  `HOUSE_LARGE_TENT/HOUSE_LARGE_SHACK/HOUSE_GRAND_INSULA` (`building/Type.kt`);
  все поля `Building` (`fireDuration`, `ruinHasPlague`, `fireProof`,
  `damageRisk`, `fireRisk`, `houseFigureGenerationDelay`, `houseSize`,
  `housePopulation`, `houseUnreachableTicks`, `distanceFromEntry`,
  `roadNetworkId`, `roadAccessX/Y`, `prevPartBuildingId`, `figureId4`,
  `subtypeHouseLevel`); `randomByte` (`core/Random.kt`);
  `calcMaximumDistance` (`core/Calc.kt`); `mapGridOffset`,
  `mapGridDirectionDelta` (`map/Grid.kt`); `mapBuildingAt`
  (`map/MapBuilding.kt`); `mapBuildingTilesSetRubble`
  (`map/BuildingTiles.kt`); `mapRandomGet` (`map/Random.kt`);
  `mapRoutingDistance`, `mapRoutingUpdateLand`, `mapRoutingUpdateWalls`
  (`map/Routing.kt`, `map/RoutingTerrain.kt`); `mapTilesUpdateAllWalls`,
  `mapTilesUpdateAllAqueducts` (`map/Tiles.kt`); `soundEffectPlay`,
  `SOUND_EFFECT_EXPLOSION` (`sound/Effect.kt`); `gameUndoDisable`
  (`game/Undo.kt`); `cityMessagePost` (`city/Message.kt`);
  `cityPopulation` (`city/Population.kt`); `cityWarningShow`
  (`city/Warning.kt`); `figureCreateHomeless` (`figuretype/Migrant.kt`);
  `scenarioPropertyClimate`, `CLIMATE_NORTHERN/DESERT`
  (`scenario/Property.kt`); `MapTile` (`map/Point.kt`).
- **Вызывающий код:** Kotlin-вызывающих кода нет — C-потребители
  (`game/tick.c`, `city/view.c` и др.) ещё не портированы; все новые
  функции пока никем не вызываются.
- **Тесты:** не пишутся; критерий приёмки — успешная компиляция (`mvn compile`).
- **Ограничение:** оригинальный C-код не модифицируется, кроме создания
  `.done`-маркера.