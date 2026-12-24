# Proposal

## Why

Седьмой модуль конвертации исходного кода игры Julius (C, папка `original/`) на Kotlin. Модуль очистки земли — `original/src/building/construction_clear.c` (230 строк) + `construction_clear.h` (1 публичная функция) — инструмент «расчистить местность»: `building_construction_clear_land` удаляет на прямоугольном участке buildings (с подтверждением для фортов), акведуки, мосты (с подтверждением, если на мосту есть люди) и uncleared-рельеф, после чего обновляет тайловые регионы и маршрутизацию. Вызывается из `building/construction.c` (инструмент очистки земли при строительстве — drag-and-drop, `measure_only` для предпросмотра и `0` для применения). Модуль компактен (5 функций: 1 публичная + 4 статических хелпера), но широко потребляет зависимости: 23 C-функции из 13 модулей, из которых в Kotlin уже есть 12 (`buildingGet`, `buildingMain`, `buildingNext`, `mapBuildingAt`, `mapGridOffset`, `cityWarningShow`, `mapRoutingUpdateLand`, `mapRoutingUpdateWalls`, `gameUndoAddBuilding`, `mapTilesUpdateAreaRoads`, `mapTilesUpdateAreaWalls`, `mapTilesUpdateAllPlazas`), плюс 8 недостающих констант (`TERRAIN_ROCK`, `TERRAIN_ELEVATION`, `TERRAIN_NOT_CLEAR`, `TERRAIN_CLEARABLE`, `WARNING_PEOPLE_ON_BRIDGE`, `CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE`, `POPUP_DIALOG_DELETE_FORT`, `POPUP_DIALOG_DELETE_BRIDGE`) и 1 data class результата для 4 выходных параметров. Значит, задача в основном про заглушки зависимостей (23 функции в 14 файлах) и константы.

## What Changes

- Перенести `building_construction_clear_land` (публичная) и 4 статических хелпера (`get_deletable_building`, `clear_land_confirmed`, `confirm_delete_fort`, `confirm_delete_bridge`) из `original/src/building/construction_clear.c`/`.h` в `src/main/kotlin/com/bsl90/exp/julius/building/ConstructionClear.kt` (содержимое `.c` и `.h` — в одном Kotlin-файле), по методологии скилла `convert-c-to-kotlin`. Файла `ConstructionClear.kt` ещё нет — создаётся с нуля (случаев «заглушка → переписать» и «реализация → проверить» нет).
- Статическая структура `confirm` (6 полей: `x_start`, `y_start`, `x_end`, `y_end`, `bridge_confirmed`, `fort_confirmed`) → `private object ConfirmState` в том же файле (конвенция «несколько связанных static-полей → private object», прецедент `BuildingExtraState` в `Building.kt`).
- Колбэки диалогов подтверждения `confirm_delete_fort`/`confirm_delete_bridge` (`void (*)(int accepted)`) → private top-level функции, передаваемые в `windowPopupDialogShow` как `(Int) -> Unit`.
- Добавить константы: `map/Terrain.kt` — `TERRAIN_ROCK(2)`, `TERRAIN_ELEVATION(0x200)`, `TERRAIN_NOT_CLEAR(0xd77f)`, `TERRAIN_CLEARABLE(0xd17f)`; `city/Warning.kt` — `WARNING_PEOPLE_ON_BRIDGE(55)`; `core/Config.kt` (новый) — `CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE(10)`; `window/PopupDialog.kt` (новый) — `POPUP_DIALOG_DELETE_FORT(14)`, `POPUP_DIALOG_DELETE_BRIDGE(18)` (значения сверены с `original/src/map/terrain.h`, `city/warning.h`, `core/config.h`, `window/popup_dialog.h`).
- Добавить map-заглушки зависимостей (все — **заглушки** до переноса соответствующих C-модулей; один C-модуль — один Kotlin-файл):
  - `map/Grid.kt` — `mapGridStartEndToArea(xStart, yStart, xEnd, yEnd): GridAreaResult` + `data class GridAreaResult(xMin, yMin, xMax, yMax)` (4 выходных параметра C-функции → data class результата); единственная зависимость без внешних — чистая min/max-нормализация, переносится реально (правило stubs-and-markers: «чистая арифметика» в файле-заглушке);
  - `map/MapProperty.kt` — `mapPropertyIsDeleted(gridOffset)`, `mapPropertyClearPlazaOrEarthquake(gridOffset)`;
  - `map/BuildingTiles.kt` — `mapBuildingTilesMarkDeleting(gridOffset)`;
  - `map/Terrain.kt` — `mapTerrainIs(gridOffset, terrain)`, `mapTerrainRemove(gridOffset, terrain)`;
  - `map/Aqueduct.kt` (новый) — `mapAqueductRemove(gridOffset)`;
  - `map/Bridge.kt` (новый) — `mapIsBridge(gridOffset)`, `mapBridgeCountFigures(gridOffset)`, `mapBridgeRemove(gridOffset, markDeleted)`;
  - `map/RoutingTerrain.kt` — `mapRoutingUpdateWater()`;
  - `map/Tiles.kt` — `mapTilesUpdateRegionEmptyLand`, `mapTilesUpdateRegionMeadow`, `mapTilesUpdateRegionRubble`, `mapTilesUpdateAllGardens`, `mapTilesUpdateRegionAqueducts` (все — `(xMin, yMin, xMax, yMax)`, кроме `mapTilesUpdateAllGardens()`);
  - `game/Undo.kt` — `gameUndoRestoreBuildingState()`, `gameUndoRestoreMap(includeProperties)`, `gameUndoDisable()`;
  - `figuretype/Migrant.kt` (новый, первый файл пакета `figuretype`) — `figureCreateHomeless(x, y, numPeople)`;
  - `graphics/Window.kt` (новый, первый файл пакета `graphics`) — `windowInvalidate()`;
  - `window/PopupDialog.kt` (новый, первый файл пакета `window`) — `windowPopupDialogShow(type, closeFunc, hasOkCancelButtons)`.
- Уже есть в Kotlin и используется как есть: `buildingGet`/`buildingMain`/`buildingNext` (`Building.kt`), `mapBuildingAt` (`MapBuilding.kt`, заглушка), `mapGridOffset` (`Grid.kt`, заглушка), `cityWarningShow` (`city/Warning.kt`), `mapRoutingUpdateLand`/`mapRoutingUpdateWalls` (`map/RoutingTerrain.kt`), `gameUndoAddBuilding` (`game/Undo.kt`), `mapTilesUpdateAreaRoads`/`mapTilesUpdateAreaWalls`/`mapTilesUpdateAllPlazas` (`map/Tiles.kt`), константы `BuildingType` (`BURNING_RUIN(99)`, `NATIVE_CROPS(93)`, `NATIVE_HUT(88)`, `NATIVE_MEETING(89)`, `FORT_GROUND(54)`, `FORT(57)`), `BuildingState.DELETED_BY_PLAYER(6)`, поля `Building` (`id`, `state`, `houseSize`, `x`, `y`, `gridOffset`, `type`, `housePopulation`, `prevPartBuildingId`, `isDeleted`), константы рельефа `TERRAIN_WATER(4)`/`TERRAIN_BUILDING(8)`/`TERRAIN_ROAD(0x40)`/`TERRAIN_AQUEDUCT(0x100)` (`map/Terrain.kt`).
- Хорошая KDoc-документация каждой функции, класса и переменной.
- Проверка компиляции (`mvn compile`) как единственная проверка корректности — тесты на этом этапе не пишутся.
- Маркер обработки: пустой файл `original/src/building/construction_clear.done` рядом с C-исходником. Если маркер уже существует — задача прерывается с сообщением (проверено: сейчас его нет).

## Capabilities

### New Capabilities

- `building-construction-clear`: очистка земли на прямоугольном участке — удаление зданий (с проверкой удаляемости, подтверждением для фортов, расселением бездомных и обходом мультитайловых цепочек), акведуков, мостов (с предупреждением о людях на мосту и подтверждением) и uncleared-рельефа; режим предпросмотра (`measure_only`) с визуальной обратной связью; обновление тайловых регионов и маршрутизации после очистки; диалоги подтверждения fort/bridge.

### Modified Capabilities

<!-- Нет: в openspec/specs/ пока building-animation, building-barracks, building-state-serialization;
     ни одна из них не описывает поведение, которое меняет construction_clear.c. Спеки
     building-core (change convert-building-building), building-clone (change convert-building-clone)
     и building-construction-building (change convert-building-construction-building) не архивированы,
     но construction_clear.c только потребляет buildingGet/buildingMain/buildingNext/gameUndoAddBuilding —
     их требования не меняются. -->

## Impact

- Код: новый Kotlin-файл `ConstructionClear.kt` в `src/main/kotlin/com/bsl90/exp/julius/building/`; расширение `map/Terrain.kt` (+4 константы, +2 функции), `map/Grid.kt` (+1 функция, +1 data class), `map/MapProperty.kt` (+2 функции), `map/BuildingTiles.kt` (+1), `map/RoutingTerrain.kt` (+1), `map/Tiles.kt` (+5), `game/Undo.kt` (+3), `city/Warning.kt` (+1 константа); новые файлы-заглушки `core/Config.kt`, `map/Aqueduct.kt`, `map/Bridge.kt`, `figuretype/Migrant.kt`, `graphics/Window.kt`, `window/PopupDialog.kt`.
- Оригинальный код: только новый пустой файл-маркер `original/src/building/construction_clear.done` (единственное изменение в `original/`).
- Зависимости: нет новых; сборка Maven (`pom.xml`), Kotlin.
- Вызывающий C-код (ещё не портирован): инструмент очистки земли `building/construction.c` (`building_construction_clear_land(1, ...)` для предпросмотра при drag, `building_construction_clear_land(0, ...)` для применения) — потребитель `building_construction_clear_land`.
- Процесс: седьмой модуль конвертации после `animation`, `barracks`, `building_state` (архивные changes), `building` (change `convert-building-building`), `clone` (change `convert-building-clone`) и `construction_building` (change `convert-building-construction-building`) — все complete, не архивированы.