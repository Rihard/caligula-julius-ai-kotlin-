# Proposal

## Why

Седьмой модуль конвертации исходного кода игры Julius (C, папка `original/`) на Kotlin. Модуль размещения здания — `original/src/building/construction_building.c` (620 строк) + `construction_building.h` (1 публичная функция) — ядро строительства: `building_construction_place_building` проверяет возможность размещения здания по типу (рельеф, вода, уникальность, лимиты легионов), создаёт здание и раскладывает его тайлы на карту по типу — от простых зданий с одним image group до мультитайловых цепочек (склад 3×3, ипподром из трёх частей, форт с parade ground). Это самый «широкий» модуль конвертации по зависимостям: 43 C-функции, из которых в Kotlin уже есть только 5 (`buildingCreate`, `buildingIsFort`, `buildingPropertiesForType`, `cityWarningShow`, `mapRoutingUpdateLand`), плюс 53 недостающие константы `BuildingType`, 69 констант `GROUP_BUILDING_*`, 5 `WARNING_*`, 2 `TERRAIN_*` и поле union `subtype.orientation`. Значит, задача в основном про заглушки зависимостей (38 функций в 19 файлах) и константы.

## What Changes

- Перенести `building_construction_place_building` (публичная) и 6 статических хелперов (`add_fort`, `add_hippodrome`, `add_warehouse_space`, `add_warehouse`, `add_building`, `add_to_map`) из `original/src/building/construction_building.c`/`.h` в `src/main/kotlin/com/bsl90/exp/julius/building/ConstructionBuilding.kt` (содержимое `.c` и `.h` — в одном Kotlin-файле), по методологии скилла `convert-c-to-kotlin`. Файла `ConstructionBuilding.kt` ещё нет — создаётся с нуля (случаев «заглушка → переписать» и «реализация → проверить» нет).
- Расширить `building/Type.kt` (enum `BuildingType`) 53 недостающими константами, которые читает construction_building.c: `HOUSE_LARGE_TENT(11)` … `HOUSE_LUXURY_PALACE(29)` (19 домов), `AMPHITHEATER(30)`, `COLOSSEUM(33)`, `LION_HOUSE(35)`, `ACTOR_COLONY(36)`, `SMALL_STATUE(41)`/`MEDIUM_STATUE(42)`/`LARGE_STATUE(43)`, `DOCTOR(46)`/`HOSPITAL(47)`/`BATHHOUSE(48)`/`BARBER(49)`, `SCHOOL(51)`, `ACADEMY(52)`, `LIBRARY(53)`, `FORT_GROUND(54)`, `TRIUMPHAL_ARCH(56)`, `SMALL_TEMPLE_CERES(60)`, `SMALL_TEMPLE_NEPTUNE(61)`, `SMALL_TEMPLE_MERCURY(62)`, `SMALL_TEMPLE_MARS(63)`, `SMALL_TEMPLE_VENUS(64)`, `LARGE_TEMPLE_CERES(65)`, `LARGE_TEMPLE_NEPTUNE(66)`, `LARGE_TEMPLE_MERCURY(67)`, `LARGE_TEMPLE_MARS(68)`, `LARGE_TEMPLE_VENUS(69)`, `GOVERNORS_HOUSE(77)`/`GOVERNORS_VILLA(78)`/`GOVERNORS_PALACE(79)`/`MISSION_POST(80)`, `FORUM(86)`, `WELL(92)`, `ORACLE(98)`, `WAREHOUSE_SPACE(73)` — значения сверены с `original/src/building/type.h`, пересечений с существующими 53 константами нет (итого 106; `PREFECTURE(55)` уже есть).
- Расширить `core/Image.kt` 69 константами `GROUP_BUILDING_*` (из `core/image_group.h`, значения сверены) и заглушкой `imageGroup(group)` (C-функция `image_group` из `core/image.h`).
- Расширить `building/Building.kt` полем `subtypeOrientation: Int = 0` — представление поля union `subtype.orientation` (пишется в ветках GATEHOUSE/TRIUMPHAL_ARCH хелпера `addToMap` и хелпера ипподрома) по уже принятой конвенции union-алиасов (`subtypeHouseLevel`, `subtypeFortFigureType`).
- Добавить константы: `city/Warning.kt` — 5 `WARNING_*` (`CLEAR_LAND_NEEDED(2)`, `ONE_BUILDING_OF_TYPE(4)`, `SHORE_NEEDED(25)`, `MAX_LEGIONS_REACHED(52)`, `DOCK_OPEN_WATER_NEEDED(56)`); `map/Terrain.kt` — `TERRAIN_GATEHOUSE(0x8000)`, `TERRAIN_ALL(0xffff)`; `figure/Formation.kt` — `MAX_LEGIONS(6)` (из `figure/formation.h`).
- Добавить map-заглушки зависимостей (все — **заглушки** до переноса соответствующих C-модулей; один C-модуль — один Kotlin-файл):
  - `core/Random.kt` (новый) — `randomByte()`;
  - `game/Undo.kt` — `gameUndoAddBuilding(b)`;
  - `figure/FormationLegion.kt` — `formationLegionCreateForFort(fort)`; `figure/Formation.kt` — `formationGetNumLegionsCached()`;
  - `city/Buildings.kt` — 8 функций (`addHippodrome`, `addDock`, `addSenate`, `addBarracks`, `addDistributionCenter`, `buildTriumphalArch`, `hasHippodrome`, `hasSenate`);
  - `city/View.kt` (новый) — `cityViewOrientation()`;
  - `building/Storage.kt` — `buildingStorageCreate()`;
  - `map/BuildingTiles.kt` — `mapBuildingTilesAdd(...)`, `mapBuildingTilesAddFarm(...)`;
  - `map/Tiles.kt` — `mapTilesUpdateAreaRoads`, `mapTilesUpdateAreaWalls`, `mapTilesUpdateAllPlazas`, `mapTilesAreClear`;
  - `map/Water.kt` (новый) — `mapWaterAddBuilding`, `mapWaterDetermineOrientationSize2/3` (выходные параметры → `data class WaterOrientationResult`);
  - `map/Orientation.kt` (новый) — `mapOrientationUpdateBuildings`, `mapOrientationForGatehouse`, `mapOrientationForTriumphalArch`;
  - `map/Terrain.kt` — `mapTerrainRemoveWithRadius`, `mapTerrainAddGatehouseRoads`, `mapTerrainAddTriumphalArchRoads`;
  - `map/RoutingTerrain.kt` — `mapRoutingUpdateWalls()`;
  - `building/Menu.kt` (новый) — `buildingMenuUpdate()`;
  - `building/Construction.kt` (новый) — `buildingConstructionClearType`, `buildingConstructionRoadOrientation`, `buildingConstructionCanPlaceOnTerrain` (выходной параметр `warning_id` → `data class CanPlaceOnTerrainResult`);
  - `building/ConstructionWarning.kt` (новый) — `buildingConstructionWarningCheckAll(type, x, y, size)`;
  - `building/Dock.kt` (новый) — `buildingDockIsConnectedToOpenWater(x, y)`;
  - `building/Count.kt` (новый) — `buildingCountTotal(type)`.
- Уже есть в Kotlin и используется как есть: `buildingCreate`, `buildingIsFort` (`Building.kt`), `buildingPropertiesForType` (`Properties.kt`, заглушка `size = 0`), `cityWarningShow` (`city/Warning.kt`), `mapRoutingUpdateLand` (`map/RoutingTerrain.kt`), `DirectionType` (`core/Direction.kt`), `FigureType.FORT_LEGIONARY/JAVELIN/MOUNTED` (`figure/Type.kt`), поля `Building` (`prevPartBuildingId`, `nextPartBuildingId`, `subtypeFortFigureType`, `formationId`, `storageId`, `data.dock.orientation`, `data.industry.orientation`), константы рельефа `TERRAIN_BUILDING/WALL/ROAD` (`map/Terrain.kt`), 41 из 94 используемых констант `BuildingType`.
- Запись в union `data` — по принятому в проекте паттерну `b.data = b.data.copy(industry = IndustryData(orientation = ...))` (ветки `dock`/`industry` остаются `val`, как в `BuildingState.kt`).
- Хорошая KDoc-документация каждой функции, класса и переменной.
- Проверка компиляции (`mvn compile`) как единственная проверка корректности — тесты на этом этапе не пишутся.
- Маркер обработки: пустой файл `original/src/building/construction_building.done` рядом с C-исходником. Если маркер уже существует — задача прерывается с сообщением (проверено: сейчас его нет).

## Capabilities

### New Capabilities

- `building-construction-building`: размещение здания на карте — проверка возможности размещения по типу (маска рельефа для ворот/триумфальной арки/башни, очистка земли, ориентация у воды для верфи/причала/дока, уникальность ипподрома/сената/казарм, лимит легионов для фортов, проверка рельефа под здание), создание здания (форт → `BUILDING_FORT`) и раскладка тайлов на карту по типу (простые здания, фермы, зернохранилище, вода, оборона, мультитайловые цепочки: склад, ипподром, форт с parade ground).

### Modified Capabilities

<!-- Нет: в openspec/specs/ пока building-animation, building-barracks, building-state-serialization;
     ни одна из них не описывает поведение, которое меняет construction_building.c. Спеки
     building-core (change convert-building-building) и building-clone (change convert-building-clone)
     не архивированы, но construction_building.c только потребляет buildingCreate/buildingIsFort —
     их требования не меняются. -->

## Impact

- Код: новый Kotlin-файл `ConstructionBuilding.kt` в `src/main/kotlin/com/bsl90/exp/julius/building/`; расширение `building/Type.kt` (+53 константы), `building/Building.kt` (+1 поле union-алиаса), `core/Image.kt` (+69 констант, +`imageGroup`), `city/Warning.kt` (+5 констант), `map/Terrain.kt` (+2 константы, +3 функции), `map/Tiles.kt` (+4 функции), `map/BuildingTiles.kt` (+2 функции), `city/Buildings.kt` (+8 функций), `game/Undo.kt` (+1), `figure/FormationLegion.kt` (+1), `figure/Formation.kt` (+1 константа, +1 функция), `map/RoutingTerrain.kt` (+1), `building/Storage.kt` (+1); новые файлы-заглушки `core/Random.kt`, `city/View.kt`, `map/Water.kt`, `map/Orientation.kt`, `building/Menu.kt`, `building/Construction.kt`, `building/ConstructionWarning.kt`, `building/Dock.kt`, `building/Count.kt`.
- Оригинальный код: только новый пустой файл-маркер `original/src/building/construction_building.done` (единственное изменение в `original/`).
- Зависимости: нет новых; сборка Maven (`pom.xml`), Kotlin.
- Вызывающий C-код (ещё не портирован): меню строительства / drag-and-drop размещения здания (`game/build.c`, `widget/city_building_ghost.c`) — потребитель `building_construction_place_building`.
- Процесс: седьмой модуль конвертации после `animation`, `barracks`, `building_state` (архивные changes), `building` (change `convert-building-building`) и `clone` (change `convert-building-clone`) — оба complete, не архивированы.