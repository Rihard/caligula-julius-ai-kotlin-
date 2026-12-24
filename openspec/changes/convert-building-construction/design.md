# Design

## Context

Модуль `original/src/building/construction.c` (778 строк) + `construction.h` (20 публичных функций) — десятый модуль конвертации C → Kotlin после `animation`, `barracks`, `building_state`, `building`, `clone`, `construction_building`, `construction_clear`, `construction_routed` (архивные changes) и `construction_warning` (change `convert-building-construction-warning`). Методология переноса задана скиллом `convert-c-to-kotlin` (`.agents/skills/convert-c-to-kotlin/`): type-mapping, module-conventions, stubs-and-markers. Сборка — Maven (`pom.xml`), Kotlin JVM. Мотивация — см. proposal.md.

Состояние зависимостей на момент планирования (проверено по коду, не по документации):

- **Уже есть в Kotlin (реальные порты):** `buildingCreate` (`Building.kt:704`), `buildingIsFort` (`Building.kt:936`), `buildingConstructionClearLand` (`ConstructionClear.kt:327`), `buildingConstructionPlaceRoad/PlaceWall/PlaceAqueduct/PlaceAqueductForReservoir` (`ConstructionRouted.kt:210/259/307/357`), `buildingConstructionPlaceBuilding` (`ConstructionBuilding.kt:594`), `buildingConstructionWarningReset/CheckFoodStocks/CheckReservoir` (`ConstructionWarning.kt:88/577/602`), `mapGridStartEndToArea` (`Grid.kt:52`, data class `GridAreaResult`).
- **Уже есть в Kotlin (существующие заглушки, используются как есть):** `buildingCountTotal` (`Count.kt:26`), `buildingPropertiesForType` (`Properties.kt:37`, `size = 0`), `ModelRegistry.modelGetBuilding` (`Model.kt:33`, `cost = 0`), `mapGridOffset` (`Grid.kt:83`), `mapTerrainIs` (`Terrain.kt:251`), `mapPropertyIsPlazaOrEarthquake` (`MapProperty.kt:25`), `mapBuildingTilesAdd` (`BuildingTiles.kt:48`), `mapTilesAreClear` (`Tiles.kt:125`), `mapTilesUpdateAllPlazas/Gardens/Aqueducts` (`Tiles.kt:101/200/34`), `mapRoutingCalculateDistancesForBuilding` (`Routing.kt:76`), `mapRoutingUpdateLand` (`RoutingTerrain.kt:19`), `mapWaterDetermineOrientationSize2/3` (`Water.kt:69/91`, data class `WaterOrientationResult`), `cityWarningShow` (`Warning.kt:219`), `cityResourceCount` (`Resource.kt:37`), `cityViewOrientation` (`View.kt:26`), `cityBuildingsHasSenate/HasHippodrome` (`Buildings.kt:117/187`), `calcMaximumDistance` (`Calc.kt:26`), `configGet` (`Config.kt:34`), `imageGroup` (`Image.kt:48`), `windowInvalidate` (`Window.kt:22`), `gameUndoRestoreBuildingState/RestoreMap/AddBuilding` (`Undo.kt:56/73/41`), `formationGetNumLegionsCached` (`Formation.kt:112`); enum `BuildingType` (все используемые типы, кроме трёх новых), `ResourceType.MARBLE`, `RoutedBuildingType`, `DirectionType`; `Building`, `MapPoint`, `GRID_SIZE`.
- **Нет (28 функций в 15 файлах):** `buildingWarehousesRemoveResource` (`building/warehouse.h:29`), `cityFinanceOutOfMoney`/`cityFinanceProcessConstruction` (`city/finance.h:12,33`), `timeGetMillis` (`core/time.h:19`), `mapImageSet` (`map/image.h:5`), `mapTerrainAdd`/`mapTerrainExistsTileInRadiusWithType`/`mapTerrainExistsTileInAreaWithType`/`mapTerrainAllTilesInRadiusAre` (`map/terrain.h:39,59,57,64`), `mapPropertyMarkConstructing`/`MarkPlazaOrEarthquake`/`SetMultiTileSize`/`MarkDrawTile`/`ClearConstructingAndDeleted` (`map/property.h:44,40,34,19,51`), `mapBuildingTilesMarkConstruction`/`AreClear` (`map/building_tiles.h:16,18`), `mapBuildingIsReservoir` (`map/building.h:38`), `mapRoutingBlock` (`map/routing.h:31`), `mapBridgeBuildingLength`/`Add`/`ResetBuildingLength` (`map/bridge.h:4,18,6`), `mapAqueductSet` (`map/aqueduct.h:8`), `cityBuildingsHasDistributionCenter` (`city/buildings.h:15`), `gameUndoStartBuild`/`FinishBuild` (`game/undo.h:18,20`), `formationMoveHerdsAway` (`figure/formation.h:174`), `figureGet`/`figureIsEnemy` (`figure/figure.h:119,135`).
- **Нет (константы):** `CLEAR_LAND(9)`, `MENU_SMALL_TEMPLES(96)`, `MENU_LARGE_TEMPLES(97)` (`building/type.h:21,109–110`); `TERRAIN_MEADOW(0x800)` (`map/terrain.h:18`); 10 `WARNING_*` (`city/warning.h:9–56`: `OUT_OF_MONEY(3)`, `MARBLE_NEEDED_LARGE_TEMPLE(15)`, `MARBLE_NEEDED_ORACLE(16)`, `MEADOW_NEEDED(20)`, `WATER_NEEDED(21)`, `ROCK_NEEDED(22)`, `TREE_NEEDED(23)`, `WALL_NEEDED(49)`, `ENEMY_NEARBY(50)`, `HOUSE_TOO_FAR_FROM_ROAD(62)`); `CONFIG_UI_SHOW_CONSTRUCTION_SIZE(13)` (`core/config.h:6–25`, индекс enum); `GROUP_BUILDING_RESERVOIR(25)`, `GROUP_BUILDING_HOUSE_VACANT_LOT(36)` (`core/image_group.h:28,40`); `FIGURE_STATE_ALIVE(1)` (`figure/type.h:104`); `MAX_FIGURES(1000)` (`figure/figure.h:9`).
- **Нет (типы):** `map_tile` (`map/point.h:9–13`: `x`, `y`, `grid_offset`) — Kotlin-аналога нет (`MapPoint` — только `x`/`y`); у data class `Figure` (`figure/Figure.kt`) нет полей `x`/`y` (C `figure` имеет `unsigned char x, y`; KDoc класса уже обещает добавление полей по мере переноса).
- **Маркер:** `original/src/building/construction.done` отсутствует — конвертация не прерывается (требование 8 задачи).
- **`Construction.kt`** существует как **заглушка** (3 функции — `buildingConstructionClearType`, `buildingConstructionRoadOrientation`, `buildingConstructionCanPlaceOnTerrain` — с KDoc «реализация `building/construction.c` ещё не перенесена» + data class `CanPlaceOnTerrainResult`) — случай требования 2 задачи: переписать целиком. Вызывающий код: `ConstructionBuilding.kt:543` (`clearType`), `:626/:639` (`roadOrientation`), `:673` (`canPlaceOnTerrain` → `placeResult.canPlace`/`placeResult.warningId`) — сигнатуры сохраняются, вызывающий код не меняется.

## Goals / Non-Goals

**Goals:**
- Семантически точный перенос 20 публичных функций и 6 статических хелперов с сохранением порядка ветвей, порядка вызовов, magic number (1500 мс, 12 клеток, 6 легионов, 10000, 4 × 4 направления) и семантики багов оригинала (расчистка при подтверждении, `place_aqueduct` без проверки возврата).
- Заглушки зависимостей (28 функций в 15 файлах) и недостающие константы (19) и типы (`MapTile`, поля `Figure.x`/`y`) — ровно тем объёмом, который требует construction.c.
- Компилируемый проект + маркер `construction.done`.

**Non-Goals:**
- Тесты (достаточно успешной компиляции — явное требование задачи).
- Реализация 15 C-модулей-зависимостей (`map/terrain.c`, `map/property.c`, `city/finance.c`, `core/time.c`, `figure/figure.c` и т.д.) — только функции-заглушки.
- Перенос вызывающего UI-кода размещения (`building/menu.c`, `window/*`) — публичные API модуля пока никем не вызываются, кроме `ConstructionBuilding.kt`.
- Изменения C-кода в `original/` (кроме пустого файла-маркера).
- Полное портирование enum `building_type` (добавляются только 3 недостающих значения), `config_key`, `image_group`, `warning_type` (только нужные константы).

## Decisions

1. **Один Kotlin-файл `Construction.kt` — переписывается целиком.** Файл существует как заглушка (требование 2 задачи). `.c` и `.h` → один `Construction.kt` в пакете `com.bsl90.exp.julius.building` (требование 5 задачи): 20 публичных функций — public top-level fun; 6 хелперов (`markConstruction`, `placeHouses`, `placePlaza`, `placeGarden`, `placeReservoirAndAqueducts`, `hasNearbyEnemy`) — private top-level fun (аналог `static` в C). Порядок объявлений — как в C-файле: константы, типы, состояние, хелперы в порядке C, затем публичные функции в порядке C.
   - Альтернатива: object-неймспейс. Отклонена: конвенция проекта — top-level функции (прецедент `ConstructionBuilding.kt`, `ConstructionRouted.kt`).
2. **C `static struct { ... } data` → `private object ConstructionData`.** Конвенция module-conventions: «несколько связанных static-полей → private object». 13 полей: `type`, `subType` (`BuildingType`), `inProgress`, `start`/`end` (`MapTile`), `costPreview`, `requiredTerrain` (`RequiredTerrain`), `roadOrientation`, `roadLastUpdate` (`Int`), `drawAsConstructing`, `startOffsetXView`/`startOffsetYView`. Вложенный C-struct `required_terrain` → отдельный `data class RequiredTerrain` (5 `var`-полей: `meadow`, `rock`, `tree`, `water`, `wall`). C `static int last_items_cleared` — одиночный скаляр → файловый `private var lastItemsCleared = 0`.
   - Альтернатива: плоские поля `requiredTerrainMeadow` и т.п. в `ConstructionData`. Отклонена: вложенный struct в C читается как `data.required_terrain.meadow` — data class сохраняет и структуру, и читаемость.
3. **`map_tile` → `MapTile` в `map/Point.kt`.** C-владелец типа — `map/point.h` (там же `map_point` → существующий `MapPoint`); конвенция — тип живёт в файле своего C-модуля-владельца. `data class MapTile(var x: Int = 0, var y: Int = 0, var gridOffset: Int = 0)` — дефолты = memset-0.
   - Альтернатива: три `Int`-поля внутри `ConstructionData`. Отклонена: `start`/`end` — именно `map_tile` из `map/point.h`; тип переиспользуем будущими модулями (UI размещения).
4. **Выходные параметры → data class результата (прецедент `CanPlaceOnTerrainResult`):**
   - `building_construction_can_place_on_terrain(x, y, int *warning_id)` → существующий `CanPlaceOnTerrainResult(canPlace, warningId)` — вызывающий код `ConstructionBuilding.kt:673` не меняется; C-хелпер `set_warning(int *warning_id, int warning)` (запись через nullable-указатель) инлайнится в тело функции — расхождение записать в KDoc;
   - `building_construction_size(int *x, int *y)` → `ConstructionSizeResult(canShow, x, y)` (C-возврат 0/1 → `canShow`);
   - `building_construction_get_view_position(int *view_x, int *view_y)` → `ViewPositionResult(x, y)`;
   - `struct reservoir_info *info` в `placeReservoirAndAqueducts` — выходной параметр-структура → мутабельный `data class ReservoirInfo` (var-поля), передаётся в функцию как есть (транслитерация C-вызова `struct reservoir_info info; place_...(&info)`).
   - Альтернатива: nullable-параметры/массивы. Отклонена: конвенция type-mapping — «выходной параметр → возвращаемое значение; если выходных несколько — data class результата».
5. **`building_type` → существующий enum `BuildingType` + 3 недостающих значения** (`CLEAR_LAND(9)`, `MENU_SMALL_TEMPLES(96)`, `MENU_LARGE_TEMPLES(97)` — значения сверены с `building/type.h:21,109–110`). C-инкремент подтипа `data.sub_type++` (цикл храмов: `SMALL_TEMPLE_CERES(60)`..`SMALL_TEMPLE_VENUS(64)`, затем сброс) → `BuildingType.fromValue(subType.value + 1)`; сравнения диапазонов (`>= LARGE_TEMPLE_CERES && <= LARGE_TEMPLE_VENUS`) → по `.value`. Все промежуточные члены enum (NEPTUNE/MERCURY/MARS) уже существуют в `building/Type.kt` — инкремент не «проваливается».
   - Альтернатива: `subType` как `Int`. Отклонена: C-поле — `building_type`; enum с `value` сохраняет типизацию, а `fromValue` покрывает инкремент.
6. **`time_millis` → `Int`.** C `typedef unsigned int time_millis` — используется только для разностей (`time_get_millis() - data.road_last_update > 1500`); правило «Int везде», int64 → Long — редкость.
7. **C-enum `PLACE_RESERVOIR_*` (анонимный) → 4 `const val`** в `Construction.kt`: `PLACE_RESERVOIR_BLOCKED = -1`, `PLACE_RESERVOIR_NO = 0`, `PLACE_RESERVOIR_YES = 1`, `PLACE_RESERVOIR_EXISTS = 2` (значения из `construction.c:43–48`). Анонимный enum с одним отрицательным значением → `const val` (прецедент: константы модулей).
8. **`Figure`: поля `x`/`y` + `figureGet`/`figureIsEnemy`/`MAX_FIGURES` в `figure/Figure.kt`.** KDoc класса уже объявляет «полный набор полей будет добавлен по мере переноса модулей» — добавление `x`, `y` (C `unsigned char x, y`) предсказано. `figureGet(id)` — C `figure *figure_get(int id)` возвращает `&figures[id]` из статического массива; заглушка возвращает новый `Figure()` (`state = 0 ≠ FIGURE_STATE_ALIVE` → `hasNearbyEnemy` пропускает все фигуры → 0). `figureIsEnemy(f)` → 0. `MAX_FIGURES(1000)` — константа `figure/figure.h` → файл-владелец `Figure.kt`. `FIGURE_STATE_ALIVE(1)` — рядом с существующим `FIGURE_STATE_DEAD(2)` в `figure/Actions.kt` (обе константы — одна семья `FIGURE_STATE_*`; C-владелец `figure/type.h`, но проект уже поместил `FIGURE_STATE_DEAD` в `Actions.kt`).
   - Альтернатива: `FIGURE_STATE_ALIVE` в `figure/Type.kt` (формальный C-владелец). Отклонена: соседство с `FIGURE_STATE_DEAD` важнее формального владельца; обе константы в одном месте.
9. **Заглушки зависимостей — по одному файлу на C-модуль (правило stubs-and-markers), 15 файлов:**
   - Существующие (дополняются на месте): `map/Terrain.kt` (+4), `map/MapProperty.kt` (+5), `map/BuildingTiles.kt` (+2), `map/MapBuilding.kt` (+1), `map/Routing.kt` (+1), `map/Bridge.kt` (+3), `map/Aqueduct.kt` (+1), `city/Buildings.kt` (+1), `game/Undo.kt` (+2), `figure/Formation.kt` (+1), `figure/Figure.kt` (+2), `city/Warning.kt` (+10 констант), `building/Type.kt` (+3), `core/Config.kt` (+1), `core/Image.kt` (+2).
   - Новые файлы-заглушки: `map/MapImage.kt` (`mapImageSet` — порт `map/image.h`; `MapSprite.kt` — это другой модуль, `map/sprite.h`), `city/Finance.kt` (`cityFinanceOutOfMoney`, `cityFinanceProcessConstruction`), `building/Warehouse.kt` (`buildingWarehousesRemoveResource`), `core/Time.kt` (`timeGetMillis`).
   - Каждая заглушка — с KDoc: слово **заглушка**, имя C-файла реальной реализации, что делает C, последствия (см. риск 1).
   - Альтернатива: положить все заглушки в `Construction.kt` рядом с потребителем. Отклонена: конвенция — заглушка живёт в файле своего C-модуля (прецеденты `ConstructionBuilding.kt`, `ConstructionWarning.kt`).
10. **Возвращаемые значения заглушек — «значение нетронутого состояния карты/города»:**
    - `timeGetMillis()` → 0: `roadLastUpdate` остаётся 0, `0 - 0 > 1500` ложно — ориентация дорог не переключается (ворота/арка всегда с ориентацией 1);
    - `cityFinanceOutOfMoney()` → 0 («деньги есть») — `update`/`place` проходят дальше;
    - `cityFinanceProcessConstruction(cost)` → пустое тело: стоимость не вычитается из казны;
    - `buildingWarehousesRemoveResource(resource, amount)` → 0: мрамор не снимается (храмы/оракул строятся повторно без расхода);
    - `mapImageSet(gridOffset, imageId)` → пустое тело: изображение клетки площади не сбрасывается;
    - `mapTerrainAdd(gridOffset, terrain)` → пустое тело: рельеф сада не добавляется;
    - `mapTerrainExistsTileInRadiusWithType(...)` → 0 («плитки нет»): луг/камень/дерево/вода не найдены — `canPlaceOnTerrain` возвращает 0 с предупреждением; дома — флаг `needsRoadWarning`;
    - `mapTerrainExistsTileInAreaWithType(...)` → 0: воды в области нет — предупреждение резервуара;
    - `mapTerrainAllTilesInRadiusAre(...)` → 0 («не все стена»): башня получает `WARNING_WALL_NEEDED`;
    - `mapProperty*` (mark/clear) → пустые тела: флаги «строящееся»/«площадь»/«отрисовка» не выставляются (визуальный предпросмотр не работает);
    - `mapBuildingTilesMarkConstruction(...)` → 0 («не отмечено»): флаг `drawAsConstructing` не включается;
    - `mapBuildingTilesAreClear(...)` → 1 («клетки свободны»): проверки фортов/ипподрома проходят;
    - `mapBuildingIsReservoir(x, y)` → 0 («резервуара нет»): концы резервуара → `YES` (если 3 клетки свободны) или `BLOCKED`;
    - `mapRoutingBlock(x, y, size)` → пустое тело: маршрутизация не блокируется на время предпросмотра;
    - `mapBridgeBuildingLength()` → 0: `length > 1` ложно — стоимость моста не умножается;
    - `mapBridgeAdd(x, y, isShipBridge)` → 0: `length <= 1` → `WARNING_SHORE_NEEDED` и выход (размещение моста всегда завершается предупреждением — как в C без воды под мостом);
    - `mapBridgeResetBuildingLength()` → пустое тело;
    - `mapAqueductSet(gridOffset, value)` → пустое тело: флаг акведука не выставляется;
    - `cityBuildingsHasDistributionCenter()` → 0 («нет»): распределительный центр размечается как строящийся;
    - `gameUndoStartBuild(type)` → 1 («undo-запись создана»): `inProgress` устанавливается, строительство стартует (при 0 модуль был бы полностью инертен — даже заглушечное поведение теряло бы смысл);
    - `gameUndoFinishBuild(cost)` → пустое тело: запись отмены не финализируется;
    - `formationMoveHerdsAway(x, y)` → пустое тело: стада не сдвигаются;
    - `figureGet(id)` → `Figure()` (`state = 0`): все фигуры «неживые» — `hasNearbyEnemy` → 0;
    - `figureIsEnemy(f)` → 0 («не враг»).
    - Последствия фиксируются в KDoc каждой заглушки.
11. **Сохранение странностей оригинала** (пометить в KDoc `Construction.kt`):
    - `place` / `CLEAR_LAND`: баг оригинала (комментарий в C, строки 601–604) — при расчистке с подтверждением (мост/форт) стоимость вычитается из казны до подтверждения и остаётся при ответе «нет»; сохранена как есть;
    - `place` / `CLEAR_LAND`: при результате `clear_land` < 0 (показан диалог) берётся `lastItemsCleared`;
    - `update` / `CLEAR_LAND`: побочное присваивание `last_items_cleared = clear_land(...)` в выражении;
    - `place` / `TRIUMPHAL_ARCH`: `game_undo_finish_build` не вызывается (арка размечена в `placeBuilding`, а не в стеке отмены);
    - `place` / храмы: `sub_type++` — арифметика значения enum с пропусками (60..64, 65..69 — подряд, но в общем enum есть разрывы);
    - `can_place_on_terrain`: C-хелпер `set_warning` пишет через nullable-указатель — инлайнится в result data class;
    - `place_reservoir_and_aqueducts`: `min_dist = 10000` — sentinal «не найдено»; `distance < 3` при обоих `YES` — ранний выход;
    - `update` / форты: смещения `{3, 4, 4, 3}` / `{-1, -1, 0, 0}` индексируются `city_view_orientation() / 2` (0..3);
    - `has_nearby_enemy`: цикл с `i = 1` (ячейка 0 — зарезервирована);
    - `map_water_determine_orientation_size2/3(x, y, 1, 0, 0)` — C-вызов с 5 параметрами (2 выходных); Kotlin-заглушка уже моделирует выходы через `WaterOrientationResult` — вызов с 3 параметрами, проверка `.failed`.
12. **Верификация — `mvn compile`.** Единственный критерий приёмки (требование 6 задачи). Тесты отложены до отдельного прохода.

## Risks / Trade-offs

- [Все заглушки → «нетронутое состояние»: размещение почти всегда проходит проверки (`mapBuildingTilesAreClear` → 1, `mapTerrainExistsTileInRadiusWithType` → 0 при этом блокирует фермы/карьеры/лесопилки/глинобой и дома без дороги)] → принятый trade-off этапа: реальные данные появятся после переноса `map/terrain.c`, `map/property.c` и т.д.; порядок ветвей и вызовов сохраняются и заработают по-настоящему. Фиксируется в KDoc каждой заглушки.
- [`gameUndoStartBuild` → 1 выбран «чтобы модуль не был инертен»] → альтернатива 0 делала бы `buildingConstructionStart` полностью пустой (ни один вызов не доходит до `inProgress`); выбрано 1 — поведение ближайше к реальному C (undo-запись создаётся). Зафиксировано в KDoc.
- [`mapBridgeAdd` → 0: размещение моста всегда завершается `WARNING_SHORE_NEEDED`] → в C длина моста считается от воды; на произвольной клетке без воды результат также <= 1. Зафиксировано в KDoc.
- [`figureGet` возвращает новый `Figure()` на каждый вызов, а не элемент массива] → C-массив `figures[1000]` не портирован; `hasNearbyEnemy` — единственный потребитель, и он с `state = 0` пропускает все фигуры (эквивалент «нет живых фигур»). После переноса `figure/figure.c` заглушка заменена на реальный массив. Зафиксировано в KDoc.
- [`BuildingType` дополняется на месте (3 значения) — общий enum] → additive-изменение, существующие значения не сдвигаются; `fromValue` уже есть. Риск только компиляционный, снимается `mvn compile`.
- [`Figure` дополняется полями `x`/`y` — общий data class] → additive (var с дефолтом 0); KDoc класса уже обещал добавление полей. Конфликта имён нет (проверено: полей `x`/`y` у `Figure` нет).
- [Переписанный `Construction.kt` меняет поведение `ConstructionBuilding.kt:543/626/639/673` (заглушки → реальная логика)] → вызывающий код не меняется (сигнатуры те же); побочный эффект — реальные вызовы `mapTerrainExistsTileInRadiusWithType` и др. (заглушки); риск только компиляционный, снимается `mvn compile`.
- [`mapGridOffset` и `calcMaximumDistance` — заглушки, у которых слово «заглушка» отсутствует в KDoc (только в теле/у соседних функций)] → вне scope этого change (используются как есть); пометка будет исправлена при переносе их C-модулей. Отмечено как наблюдение.
- [Маркер `construction.done` поставлен раньше времени] → ставится только после успешного `mvn compile` (последний шаг).

## Workflow follow-up

- После ревью: `openspec validate convert-building-construction --strict`, затем архивация change (`openspec-archive-change`) — спека `building-construction` уйдёт в `openspec/specs/`.