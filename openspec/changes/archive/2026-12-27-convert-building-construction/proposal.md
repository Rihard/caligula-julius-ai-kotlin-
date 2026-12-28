# Proposal

## Why

Десятый модуль конвертации исходного кода игры Julius (C, папка `original/`) на Kotlin. Модуль размещения зданий — `original/src/building/construction.c` (778 строк) + `construction.h` (20 публичных функций) — «оркестратор» строительства: владеет состоянием текущего строительства (тип, подтип, начало/конец, превью стоимости, требуемый рельеф, ориентация дорог), управляет жизненным циклом инструмента размещения (`set_type` → `start` → `update` → `place`/`cancel`), считает превью стоимости по каждому типу здания, размещает дома/площади/сады/резервуары с акведуками, проверяет близость врагов и требуемый рельеф. Вызывается из UI-кода размещения (`building/menu.c`, `window/` — ещё не портированы) и из `building/construction_building.c` (`place_building` — портирован). В Kotlin файл `building/Construction.kt` уже есть, но это **заглушка** (3 функции — `buildingConstructionClearType`, `buildingConstructionRoadOrientation`, `buildingConstructionCanPlaceOnTerrain` — с KDoc «реализация `building/construction.c` ещё не перенесена») — случай требования 2 задачи: переписать. Из внешних зависимостей модуля в Kotlin уже есть 40 функций (14 полных портов: `buildingCreate`, `buildingIsFort`, `buildingConstructionClearLand`, `buildingConstructionPlaceWall/Road/Aqueduct/AqueductForReservoir`, `buildingConstructionPlaceBuilding`, `buildingConstructionWarningReset/CheckFoodStocks/CheckReservoir`, `mapGridStartEndToArea` и др.; 26 заглушек: `mapGridOffset`, `mapTerrainIs`, `cityWarningShow`, `ModelRegistry.modelGetBuilding`, `gameUndo*` и т.д.); недостающие 28 функций в 15 файлах (4 новых файла: `building/Warehouse.kt`, `city/Finance.kt`, `core/Time.kt`, `map/MapImage.kt`), 19 констант (3 `BUILDING_*`, `TERRAIN_MEADOW`, 10 `WARNING_*`, `CONFIG_UI_SHOW_CONSTRUCTION_SIZE`, 2 `GROUP_BUILDING_*`, `FIGURE_STATE_ALIVE`, `MAX_FIGURES`) и 2 типа (`MapTile` из `map/point.h`, поля `x`/`y` у `Figure`). Значит, задача — снова в основном про заглушки зависимостей и константы, плюс крупный сам перенос.

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/building/Construction.kt` (сейчас заглушка): перенести 20 публичных функций (`buildingConstructionSetCost`, `SetType`, `ClearType`, `Type`, `Cost`, `Size`, `InProgress`, `Start`, `IsUpdatable`, `Cancel`, `Update`, `Place`, `CanPlaceOnTerrain`, `UpdateRoadOrientation`, `RoadOrientation`, `RecordViewPosition`, `GetViewPosition`, `GetStartGridOffset`, `ResetDrawAsConstructing`, `DrawAsConstructing`) и 6 статических хелперов (`markConstruction`, `placeHouses`, `placePlaza`, `placeGarden`, `placeReservoirAndAqueducts`, `hasNearbyEnemy`) из `original/src/building/construction.c`/`.h` в один Kotlin-файл (содержимое `.c` и `.h` — в одном файле), по методологии скилла `convert-c-to-kotlin`. Файл существует как заглушка → переписывается целиком (требование 2 задачи).
- Статическое состояние: C `static struct { ... } data` (13 полей, включая вложенный `required_terrain`) → `private object ConstructionData` (конвенция module-conventions: «несколько связанных static-полей → private object»); C `static int last_items_cleared` → файловый `private var lastItemsCleared = 0`.
- Типы: `map_tile` (`map/point.h:9–13`) → `MapTile` data class в `map/Point.kt` (файл C-владельца; поля `x`, `y`, `gridOffset`); `struct reservoir_info` → `data class ReservoirInfo` в `Construction.kt`; вложенный `required_terrain` → `data class RequiredTerrain`; C-enum `PLACE_RESERVOIR_*` (анонимный) → 4 `const val` (`BLOCKED = -1`, `NO = 0`, `YES = 1`, `EXISTS = 2`); выходные параметры: `building_construction_size(int *x, int *y)` → `ConstructionSizeResult(canShow, x, y)`, `building_construction_get_view_position(int *view_x, int *view_y)` → `ViewPositionResult(x, y)`, `building_construction_can_place_on_terrain(int x, int y, int *warning_id)` → существующий `CanPlaceOnTerrainResult(canPlace, warningId)` (вызывающий код `ConstructionBuilding.kt:673` не меняется); `time_millis` → `Int`.
- Добавить константы: `building/Type.kt` — `CLEAR_LAND(9)`, `MENU_SMALL_TEMPLES(96)`, `MENU_LARGE_TEMPLES(97)`; `map/Terrain.kt` — `TERRAIN_MEADOW(0x800)`; `city/Warning.kt` — 10 `WARNING_*` (`OUT_OF_MONEY(3)`, `MARBLE_NEEDED_LARGE_TEMPLE(15)`, `MARBLE_NEEDED_ORACLE(16)`, `MEADOW_NEEDED(20)`, `WATER_NEEDED(21)`, `ROCK_NEEDED(22)`, `TREE_NEEDED(23)`, `WALL_NEEDED(49)`, `ENEMY_NEARBY(50)`, `HOUSE_TOO_FAR_FROM_ROAD(62)`); `core/Config.kt` — `CONFIG_UI_SHOW_CONSTRUCTION_SIZE(13)`; `core/Image.kt` — `GROUP_BUILDING_RESERVOIR(25)`, `GROUP_BUILDING_HOUSE_VACANT_LOT(36)`; `figure/Actions.kt` — `FIGURE_STATE_ALIVE(1)` (рядом с существующим `FIGURE_STATE_DEAD`); `figure/Figure.kt` — `MAX_FIGURES(1000)`. Значения сверены с `original/src/building/type.h:21,109–110`, `map/terrain.h:18`, `city/warning.h:9–56`, `core/config.h:6–25`, `core/image_group.h:28,40`, `figure/type.h:104`, `figure/figure.h:9`.
- Расширить `figure/Figure.kt`: поля `x`, `y` у data class `Figure` (C `figure` имеет `unsigned char x, y`; нужны `hasNearbyEnemy`; KDoc класса уже обещает добавление полей по мере переноса) + 2 заглушки: `figureGet(id)` (C `figure/figure.c`, возвращает `&figures[id]`; заглушка — новый `Figure()` со `state = 0 ≠ FIGURE_STATE_ALIVE`) и `figureIsEnemy(f)` (C `figure/figure.c`; заглушка → 0).
- Добавить map/city/building/core/game/figure-заглушки зависимостей (28 функций в 15 файлах; все — **заглушки** до переноса соответствующих C-модулей; один C-модуль — один Kotlin-файл):
  - `map/Terrain.kt` — `mapTerrainAdd`, `mapTerrainExistsTileInRadiusWithType`, `mapTerrainExistsTileInAreaWithType`, `mapTerrainAllTilesInRadiusAre`;
  - `map/MapProperty.kt` — `mapPropertyMarkConstructing`, `mapPropertyMarkPlazaOrEarthquake`, `mapPropertySetMultiTileSize`, `mapPropertyMarkDrawTile`, `mapPropertyClearConstructingAndDeleted`;
  - `map/BuildingTiles.kt` — `mapBuildingTilesMarkConstruction`, `mapBuildingTilesAreClear`;
  - `map/MapBuilding.kt` — `mapBuildingIsReservoir`;
  - `map/Routing.kt` — `mapRoutingBlock`;
  - `map/Bridge.kt` — `mapBridgeBuildingLength`, `mapBridgeAdd`, `mapBridgeResetBuildingLength`;
  - `map/Aqueduct.kt` — `mapAqueductSet`;
  - `map/MapImage.kt` (новый) — `mapImageSet` (порт `map/image.h`; `MapSprite.kt` — это другой модуль, `map/sprite.h`);
  - `city/Finance.kt` (новый) — `cityFinanceOutOfMoney`, `cityFinanceProcessConstruction`;
  - `city/Buildings.kt` — `cityBuildingsHasDistributionCenter`;
  - `building/Warehouse.kt` (новый) — `buildingWarehousesRemoveResource`;
  - `core/Time.kt` (новый) — `timeGetMillis`;
  - `game/Undo.kt` — `gameUndoStartBuild`, `gameUndoFinishBuild`;
  - `figure/Formation.kt` — `formationMoveHerdsAway`.
- Уже есть в Kotlin и используется как есть (реальные порты и существующие заглушки): `buildingCreate`, `buildingIsFort`, `buildingCountTotal`, `buildingPropertiesForType`, `ModelRegistry.modelGetBuilding`, `buildingConstructionClearLand`, `buildingConstructionPlaceWall/Road/Aqueduct/AqueductForReservoir`, `buildingConstructionPlaceBuilding`, `buildingConstructionWarningReset/CheckFoodStocks/CheckReservoir`, `mapGridStartEndToArea`, `mapGridOffset`, `mapTerrainIs`, `mapPropertyIsPlazaOrEarthquake`, `mapBuildingTilesAdd`, `mapTilesAreClear`, `mapTilesUpdateAllPlazas/Gardens/Aqueducts`, `mapRoutingCalculateDistancesForBuilding`, `mapRoutingUpdateLand`, `mapWaterDetermineOrientationSize2/3`, `cityWarningShow`, `cityResourceCount`, `cityViewOrientation`, `cityBuildingsHasSenate/HasHippodrome`, `calcMaximumDistance`, `configGet`, `imageGroup`, `windowInvalidate`, `gameUndoRestoreBuildingState/RestoreMap/AddBuilding`, `formationGetNumLegionsCached`; enum `BuildingType` (все используемые типы, кроме трёх новых), `ResourceType.MARBLE`, `RoutedBuildingType`, `DirectionType`; `Building`, `MapPoint`, `GRID_SIZE`.
- Хорошая KDoc-документация каждой функции, класса и переменной.
- Проверка компиляции (`mvn compile`) как единственная проверка корректности — тесты на этом этапе не пишутся.
- Маркер обработки: пустой файл `original/src/building/construction.done` рядом с C-исходником. Если маркер уже существует — задача прерывается с сообщением (проверено: сейчас его нет).

## Capabilities

### New Capabilities

- `building-construction`: размещение зданий — состояние текущего строительства (тип/подтип, начало/конец, превью стоимости, требуемый рельеф, ориентация дорог), жизненный цикл инструмента (`set_type` → `start` → `update` → `place`/`cancel`), превью стоимости и разметка «строящегося» по каждому типу здания, размещение домов/площадей/садов/резервуаров с акведуками, проверка близости врагов, проверка требуемого рельефа (`can_place_on_terrain`), позиция вида и отрисовка «строящегося».

### Modified Capabilities

<!-- Нет: в openspec/specs/ пока building-animation, building-barracks, building-clone,
     building-construction-building, building-construction-clear, building-construction-routed,
     building-core, building-state-serialization. Единственное пересечение — building-construction-building:
     его сценарии упоминают buildingConstructionCanPlaceOnTerrain / buildingConstructionRoadOrientation /
     buildingConstructionClearType как зависимости placeBuilding, но сигнатуры и места вызова не меняются
     (CanPlaceOnTerrainResult сохраняется), меняется только тело заглушек внутри модуля construction.
     Требование building-construction-building не меняется. -->

## Impact

- Код: переписанный `building/Construction.kt` в `src/main/kotlin/com/bsl90/exp/julius/building/`; расширение `building/Type.kt` (+3 константы), `map/Terrain.kt` (+1 константа, +4 функции), `map/Point.kt` (+`MapTile`), `map/MapProperty.kt` (+5), `map/BuildingTiles.kt` (+2), `map/MapBuilding.kt` (+1), `map/Routing.kt` (+1), `map/Bridge.kt` (+3), `map/Aqueduct.kt` (+1), `city/Warning.kt` (+10 констант), `city/Buildings.kt` (+1), `core/Config.kt` (+1), `core/Image.kt` (+2), `figure/Actions.kt` (+1), `figure/Figure.kt` (+2 поля, +`MAX_FIGURES`, +2 функции), `figure/Formation.kt` (+1), `game/Undo.kt` (+2); новые файлы-заглушки `map/MapImage.kt`, `city/Finance.kt`, `building/Warehouse.kt`, `core/Time.kt`.
- Оригинальный код: только новый пустой файл-маркер `original/src/building/construction.done` (единственное изменение в `original/`).
- Зависимости: нет новых; сборка Maven (`pom.xml`), Kotlin.
- Вызывающий код: `building/ConstructionBuilding.kt` (`buildingConstructionClearType` — строка 543, `buildingConstructionRoadOrientation` — строки 626/639, `buildingConstructionCanPlaceOnTerrain` — строка 673) — сигнатуры сохраняются, вызывающий код не меняется; UI-код размещения (`building/menu.c` и др.) заработает после его переноса.
- Процесс: десятый модуль конвертации после `animation`, `barracks`, `building_state`, `building`, `clone`, `construction_building`, `construction_clear`, `construction_routed` (архивные changes) и `construction_warning` (change `convert-building-construction-warning`, готов к архивации).