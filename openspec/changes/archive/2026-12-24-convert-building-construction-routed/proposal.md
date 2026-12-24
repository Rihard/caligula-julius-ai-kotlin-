# Proposal

## Why

Восьмой модуль конвертации исходного кода игры Julius (C, папка `original/`) на Kotlin. Модуль «размещение по маршруту» — `original/src/building/construction_routed.c` (173 строки) + `construction_routed.h` (4 публичные функции) — кладёт дороги, стены и акведуки вдоль рассчитанного маршрута: `building_construction_place_road`/`place_wall`/`place_aqueduct`/`place_aqueduct_for_reservoir` идут от конца маршрута к началу по убыванию расстояний маршрутизации (`place_routed_building` — reverse routing с guard-счётчиком на 400 итераций), по пути выставляя рельеф (`map_tiles_set_road`/`map_tiles_set_wall`/`map_building_tiles_add_aqueduct`) и считая размещённые элементы. Вызывается из `building/construction.c` (инструменты ROAD/WALL/AQUEDUCT/DRAGGABLE_RESERVOIR: предпросмотр при drag с `measure_only = 1` и применение с `0`; расстояния для стен предварительно считает `building_construction_start`) и из `editor/tool.c` (редактор: `place_road`). Модуль компактен (1 статический хелпер + 4 публичные функции), но потребляет 17 C-функций из 9 модулей: в Kotlin уже есть 8 (`mapGridOffset`, `mapTerrainIs`, `mapPropertyIsPlazaOrEarthquake`, `mapRoutingUpdateLand`, `mapRoutingUpdateWalls`, `gameUndoRestoreMap`, `windowInvalidate`, `modelGetBuilding`), не хватает 9 функций (2 из них — чистая арифметика, переносится реально: `calc_general_direction`, `map_grid_direction_delta`), 4 констант рельефа (`TERRAIN_TREE`, `TERRAIN_SHRUB`, `TERRAIN_RUBBLE`, `TERRAIN_ACCESS_RAMP`), константы `GRID_SIZE`, enum `routed_building_type` (4 значения) и поля `cost` у `ModelBuilding`. Три функции имеют выходные параметры (`int *items`, `int *cost`) → data class результата (прецедент `CanPlaceOnTerrainResult` в `Construction.kt`).

## What Changes

- Перенести `place_routed_building` (статический хелпер) и 4 публичные функции (`building_construction_place_road`, `building_construction_place_wall`, `building_construction_place_aqueduct`, `building_construction_place_aqueduct_for_reservoir`) из `original/src/building/construction_routed.c`/`.h` в `src/main/kotlin/com/bsl90/exp/julius/building/ConstructionRouted.kt` (содержимое `.c` и `.h` — в одном Kotlin-файле), по методологии скилла `convert-c-to-kotlin`. Файла `ConstructionRouted.kt` ещё нет — создаётся с нуля (случаев «заглушка → переписать» и «реализация → проверить» нет).
- Выходные параметры C → data class результата (прецедент `CanPlaceOnTerrainResult` в `Construction.kt`, `GridAreaResult` в `Grid.kt`):
  - `place_routed_building(..., int *items)` и `building_construction_place_aqueduct_for_reservoir(..., int *items)` (возврат `int` + выходной `items`) → `data class PlaceRoutedBuildingResult(val success: Int, val items: Int)`;
  - `building_construction_place_aqueduct(..., int *cost)` (возврат `int` + выходной `cost`) → `data class PlaceAqueductResult(val success: Int, val cost: Int)`.
- Таблица `static const int direction_indices[8][4]` из `place_routed_building` → `private val DIRECTION_INDICES` в том же файле.
- Добавить константы: `map/Terrain.kt` — `TERRAIN_TREE(1)`, `TERRAIN_SHRUB(0x10)`, `TERRAIN_RUBBLE(0x1000)`, `TERRAIN_ACCESS_RAMP(0x400)` (значения сверены с `original/src/map/terrain.h:7,11,19,17`); `map/Grid.kt` — `GRID_SIZE(162)` (`original/src/map/grid.h:9`).
- Расширить `building/Model.kt`: поле `cost: Int = 0` у `ModelBuilding` (C-поле `model_building.cost`, `original/src/building/model.h:15`) — нужно `building_construction_place_aqueduct` для стоимости акведука; KDoc-заголовок файла дополняется (сейчас «оставлено только поле `laborers`»).
- Реальные переносы чистой арифметики (правило stubs-and-markers — «перенесена чистая арифметика»):
  - `core/Calc.kt` — `calcGeneralDirection(xFrom, yFrom, xTo, yTo): DirectionType` — точный перенос `calc_general_direction` (`original/src/core/calc.c:53–78`), возвращает член существующего enum `DirectionType` (`DIR_8_NONE` при совпадении координат);
  - `map/Grid.kt` — `mapGridDirectionDelta(direction: Int): Int` — точный перенос `map_grid_direction_delta` (`original/src/map/grid.c:83–90`) по таблице `DIRECTION_DELTA` (`grid.c:11–13`, `OFFSET(x,y) = x + GRID_SIZE·y`).
- Заглушки зависимостей (7 функций; один C-модуль — один Kotlin-файл):
  - `map/Grid.kt` — `mapGridOffsetToX(gridOffset)`, `mapGridOffsetToY(gridOffset)` (зависят от `map_data.start_offset`, не перенесён);
  - `map/Routing.kt` (новый, первый файл C-модуля `map/routing.c`) — enum `RoutedBuildingType` (`ROAD(0)`, `WALL(1)`, `AQUEDUCT(2)`, `AQUEDUCT_WITHOUT_GRAPHIC(4)`; `original/src/map/routing.h:6–11`) + `mapRoutingDistance(gridOffset)` + `mapRoutingCalculateDistancesForBuilding(type, x, y)`;
  - `map/Tiles.kt` — `mapTilesSetRoad(x, y)`, `mapTilesSetWall(x, y)`;
  - `map/BuildingTiles.kt` — `mapBuildingTilesAddAqueduct(x, y)`.
- Уже есть в Kotlin и используется как есть: `mapGridOffset` (`Grid.kt`, заглушка), `mapTerrainIs` (`Terrain.kt`, заглушка), `mapPropertyIsPlazaOrEarthquake` (`MapProperty.kt`, заглушка), `mapRoutingUpdateLand`/`mapRoutingUpdateWalls` (`RoutingTerrain.kt`, заглушки), `gameUndoRestoreMap` (`game/Undo.kt`, заглушка), `windowInvalidate` (`graphics/Window.kt`, заглушка), `ModelRegistry.modelGetBuilding` (`Model.kt`, заглушка), enum `DirectionType` с `DIR_8_NONE(8)` (`core/Direction.kt`), `BuildingType.AQUEDUCT(8)` (`building/Type.kt`), константы рельефа `TERRAIN_ROCK(2)`, `TERRAIN_WATER(4)`, `TERRAIN_BUILDING(8)`, `TERRAIN_GARDEN(0x20)`, `TERRAIN_ROAD(0x40)`, `TERRAIN_AQUEDUCT(0x100)`, `TERRAIN_ELEVATION(0x200)`, `TERRAIN_WALL(0x4000)`, `TERRAIN_NOT_CLEAR(0xd77f)` (`map/Terrain.kt`).
- Хорошая KDoc-документация каждой функции, класса и переменной.
- Проверка компиляции (`mvn compile`) как единственная проверка корректности — тесты на этом этапе не пишутся.
- Маркер обработки: пустой файл `original/src/building/construction_routed.done` рядом с C-исходником. Если маркер уже существует — задача прерывается с сообщением (проверено: сейчас его нет).

## Capabilities

### New Capabilities

- `building-construction-routed`: размещение дороги/стены/акведука вдоль рассчитанного маршрута — обратная маршрутизация от конца к началу по убыванию расстояний (`place_routed_building`, guard 400 итераций), выставление рельефа по типу (`ROAD`/`WALL`/`AQUEDUCT`/`AQUEDUCT_WITHOUT_GRAPHIC`), проверки запрещённого рельефа на концах маршрута, расчёт стоимости акведука (`cost` модели × число элементов), режим предпросмотра (`measure_only`) с обновлением land/walls-маршрутизации и инвалидацией окна при применении, размещение акведука для водохранилища (выбор типа по `measure_only`).

### Modified Capabilities

<!-- Нет: в openspec/specs/ пока building-animation, building-barracks, building-state-serialization;
     ни одна из них не описывает поведение, которое меняет construction_routed.c. Спеки
     building-core (change convert-building-building), building-clone (change convert-building-clone),
     building-construction-building и building-construction-clear (одноимённые changes) не архивированы,
     но construction_routed.c только потребляет mapGridOffset/mapTerrainIs/modelGetBuilding и т.п. —
     их требования не меняются. ModelBuilding расширяется полем cost — поведение buildingAnimationOffset
     (building-animation) от этого не меняется. -->

## Impact

- Код: новый Kotlin-файл `ConstructionRouted.kt` в `src/main/kotlin/com/bsl90/exp/julius/building/`; расширение `map/Grid.kt` (+`GRID_SIZE`, +`mapGridDirectionDelta` реальная реализация, +2 заглушки), `map/Terrain.kt` (+4 константы), `map/Tiles.kt` (+2), `map/BuildingTiles.kt` (+1), `core/Calc.kt` (+1 реальная реализация), `building/Model.kt` (+поле `cost`); новый файл-заглушка `map/Routing.kt` (enum `RoutedBuildingType` + 2 заглушки — первый файл C-модуля `map/routing.c`).
- Оригинальный код: только новый пустой файл-маркер `original/src/building/construction_routed.done` (единственное изменение в `original/`).
- Зависимости: нет новых; сборка Maven (`pom.xml`), Kotlin.
- Вызывающий C-код (ещё не портирован): инструмент строительства `building/construction.c` — `building_construction_start` (предварительный расчёт расстояний для ROAD/WALL/AQUEDUCT), предпросмотр при drag (`place_wall(1, ...)`/`place_road(1, ...)`/`place_aqueduct(..., &current_cost)`), применение (`place_wall(0, ...)`/`place_road(0, ...)`/`place_aqueduct(..., &cost)`), `place_reservoir_and_aqueducts` (`place_aqueduct_for_reservoir(1/0, ..., &items)`); редактор `editor/tool.c` (`place_road(1, ...)`/`place_road(0, ...)`).
- Процесс: восьмой модуль конвертации после `animation`, `barracks`, `building_state` (архивные changes), `building`, `clone`, `construction_building`, `construction_clear` (changes `convert-building-building`, `convert-building-clone`, `convert-building-construction-building`, `convert-building-construction-clear`) — все complete, не архивированы.