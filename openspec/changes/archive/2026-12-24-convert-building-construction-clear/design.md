# Design

## Context

Модуль `original/src/building/construction_clear.c` (230 строк) + `construction_clear.h` (1 публичная функция: `building_construction_clear_land`) — седьмой модуль конвертации C → Kotlin после `animation`, `barracks`, `building_state` (архивные changes) и `building`, `clone`, `construction_building` (changes `convert-building-building`, `convert-building-clone`, `convert-building-construction-building`, все complete, не архивированы). Методология переноса задана скиллом `convert-c-to-kotlin` (`.agents/skills/convert-c-to-kotlin/`): type-mapping, module-conventions, stubs-and-markers. Сборка — Maven (`pom.xml`), Kotlin JVM. Мотивация — см. proposal.md.

Состояние зависимостей на момент планирования (проверено по коду, не по документации):

- **Уже есть в Kotlin:** `buildingGet` (`Building.kt:652`), `buildingMain` (`Building.kt:664`), `buildingNext` (`Building.kt:683`), `mapBuildingAt` (`MapBuilding.kt:25`, заглушка), `mapGridOffset` (`Grid.kt:19`, заглушка), `cityWarningShow` (`city/Warning.kt:57`), `mapRoutingUpdateLand` (`RoutingTerrain.kt:19`), `mapRoutingUpdateWalls` (`RoutingTerrain.kt:34`), `gameUndoAddBuilding` (`game/Undo.kt:41`), `mapTilesUpdateAreaRoads` (`Tiles.kt:67`), `mapTilesUpdateAreaWalls` (`Tiles.kt:86`), `mapTilesUpdateAllPlazas` (`Tiles.kt:101`); константы `BuildingType`: `BURNING_RUIN(99)`, `NATIVE_CROPS(93)`, `NATIVE_HUT(88)`, `NATIVE_MEETING(89)`, `FORT_GROUND(54)`, `FORT(57)` (`building/Type.kt`); `BuildingState.DELETED_BY_PLAYER(6)` (`building/BuildingState.kt`); поля `Building`: `id`, `state`, `houseSize`, `x`, `y`, `gridOffset`, `type`, `housePopulation`, `prevPartBuildingId`, `isDeleted`; константы рельефа `TERRAIN_WATER(4)`, `TERRAIN_BUILDING(8)`, `TERRAIN_ROAD(0x40)`, `TERRAIN_AQUEDUCT(0x100)` (`map/Terrain.kt`).
- **Нет (23 функции):** `mapGridStartEndToArea` (`map/grid.h`), `configGet` (`core/config.h`), `mapPropertyIsDeleted`/`mapPropertyClearPlazaOrEarthquake` (`map/property.h`), `mapBuildingTilesMarkDeleting` (`map/building_tiles.h`), `mapTerrainIs`/`mapTerrainRemove` (`map/terrain.h`), `mapAqueductRemove` (`map/aqueduct.h`), `mapIsBridge`/`mapBridgeCountFigures`/`mapBridgeRemove` (`map/bridge.h`), `figureCreateHomeless` (`figuretype/migrant.h`), `gameUndoRestoreBuildingState`/`gameUndoRestoreMap`/`gameUndoDisable` (`game/undo.h`), `mapRoutingUpdateWater` (`map/routing_terrain.h`), `mapTilesUpdateRegionEmptyLand`/`mapTilesUpdateRegionMeadow`/`mapTilesUpdateRegionRubble`/`mapTilesUpdateAllGardens`/`mapTilesUpdateRegionAqueducts` (`map/tiles.h`), `windowInvalidate` (`graphics/window.h`), `windowPopupDialogShow` (`window/popup_dialog.h`).
- **Нет (константы):** `TERRAIN_ROCK(2)`, `TERRAIN_ELEVATION(0x200)`, `TERRAIN_NOT_CLEAR(0xd77f)`, `TERRAIN_CLEARABLE(0xd17f)` (`map/terrain.h`), `WARNING_PEOPLE_ON_BRIDGE(55)` (`city/warning.h`), `CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE(10)` (`core/config.h`), `POPUP_DIALOG_DELETE_FORT(14)`, `POPUP_DIALOG_DELETE_BRIDGE(18)` (`window/popup_dialog.h`).
- **Маркер:** `original/src/building/construction_clear.done` отсутствует — конвертация не прерывается (требование 8 задачи).
- **`ConstructionClear.kt`** отсутствует — ни случая «заглушка → переписать», ни «реализация → проверить» (требования 2–3 задачи сводятся к случаю «создать с нуля»).

## Goals / Non-Goals

**Goals:**
- Семантически точный перенос 1 публичной функции и 4 статических хелперов с сохранением порядка ветвей, magic number и возвращаемых значений.
- Заглушки зависимостей (23 функции в 14 файлах) и недостающие константы — ровно тем объёмом, который требует construction_clear.c.
- Компилируемый проект + маркер `construction_clear.done`.

**Non-Goals:**
- Тесты (достаточно успешной компиляции — явное требование задачи).
- Реализация 13 C-модулей-зависимостей (`map/bridge.c`, `map/aqueduct.c`, `game/undo.c`, `window/popup_dialog.c` и т.д.) — только методы-заглушки (кроме чистой арифметики `map_grid_start_end_to_area`).
- Перенос вызывающего кода инструмента очистки земли (`building/construction.c`).
- Изменения C-кода в `original/` (кроме пустого файла-маркера).
- Полное портирование enum `popup_dialog_type` / `config_key` (только 2 + 1 константа, читаемых construction_clear.c).

## Decisions

1. **Один Kotlin-файл `ConstructionClear.kt`.** Конфликта имён нет (файла не существует), `.c` и `.h` → один `ConstructionClear.kt` в пакете `com.bsl90.exp.julius.building` (требование 5 задачи): `buildingConstructionClearLand` — public top-level fun; `getDeletableBuilding`, `clearLandConfirmed`, `confirmDeleteFort`, `confirmDeleteBridge` — private top-level fun (аналог `static` в C). Порядок объявлений — как в C-файле: сначала `ConfirmState`, затем хелперы, затем публичная функция.
   - Альтернатива: object-неймспейс. Отклонена: конвенция проекта — top-level функции (прецедент `ConstructionBuilding.kt`, `Clone.kt`, `Barracks.kt`).
2. **Статическая структура `confirm` → `private object ConfirmState`.** В C: `static struct { int x_start, y_start, x_end, y_end, bridge_confirmed, fort_confirmed; } confirm;` — 6 связанных полей. Конвенция module-conventions: «несколько связанных static-полей → `private object`», прецедент `BuildingExtraState` в `Building.kt`. Поля: `xStart`, `yStart`, `xEnd`, `yEnd`, `bridgeConfirmed`, `fortConfirmed` (все `var`, default `0`).
   - Альтернатива: 6 отдельных `private var`. Отклонена: конвенция прямо предписывает `private object` для struct-группы; 6 рассинхронизируемых переменных хуже одного объекта.
3. **`map_grid_start_end_to_area` → `data class GridAreaResult` + реальная реализация.** C-функция имеет 4 выходных параметра (`int *x_min, *y_min, *x_max, *y_max`) → data class результата (правило type-mapping): `data class GridAreaResult(val xMin: Int, val yMin: Int, val xMax: Int, val yMax: Int)` в `map/Grid.kt`. Это единственная зависимость модуля без внешних зависимостей — чистая min/max-нормализация (`map/grid.c:150–165`), переносится реально по правилу stubs-and-markers («перенесена чистая арифметика; остальное — заглушка»). Остальные 22 зависимости — заглушки.
   - Альтернатива A: заглушка `GridAreaResult(0, 0, 0, 0)`. Отклонена: нормализация — тривиальная чистая функция, заглушка с произвольным значением семантически врёт; результат не меняется (низящие зависимости тоже заглушки), но реальная реализация корректна сразу.
   - Альтернатива B: `IntArray` как out-параметр. Отклонена: правило скилла — data class.
4. **Колбэк диалога → функциональный тип `(Int) -> Unit`.** C: `window_popup_dialog_show(popup_dialog_type type, void (*close_func)(int accepted), int has_ok_cancel_buttons)`. Kotlin: `windowPopupDialogShow(type: Int, closeFunc: (Int) -> Unit, hasOkCancelButtons: Int)` в `window/PopupDialog.kt`. Колбэки `confirmDeleteFort`/`confirmDeleteBridge` — private top-level функции, передаются как `::confirmDeleteFort` / `::confirmDeleteBridge` (правило type-mapping: «указатель на функцию → функциональный тип»).
5. **Enum-параметры `popup_dialog_type` / `config_key` → `const val` + `Int`.** Прецедент проекта: `city/warning.h` (typedef enum) → `const val WARNING_*` + `cityWarningShow(type: Int)` в `city/Warning.kt`. Аналогично: `POPUP_DIALOG_DELETE_FORT(14)` / `POPUP_DIALOG_DELETE_BRIDGE(18)` → `const val` в `window/PopupDialog.kt`; `CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE(10)` → `const val` в `core/Config.kt`; `configGet(key: Int): Int`.
   - Альтернатива: `enum class PopupDialogType(val value: Int)`. Отклонена: нужны 2 значения из ~12; enum-владелец (`window/popup_dialog.c`) не переносится; прецедент warning/config — `const val`.
6. **Константы — в файлы-владельцы C-модулей:**
   - `TERRAIN_ROCK(2)`, `TERRAIN_ELEVATION(0x200)`, `TERRAIN_NOT_CLEAR(0xd77f)`, `TERRAIN_CLEARABLE(0xd17f)` → `map/Terrain.kt` (уже содержит 8 констант рельефа).
   - `WARNING_PEOPLE_ON_BRIDGE(55)` → `city/Warning.kt` (уже содержит 6 `WARNING_*`).
   - `CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE(10)` → `core/Config.kt` (новый файл-заглушка модуля `core/config.c`).
   - `POPUP_DIALOG_DELETE_FORT(14)`, `POPUP_DIALOG_DELETE_BRIDGE(18)` → `window/PopupDialog.kt` (новый файл-заглушка модуля `window/popup_dialog.c`).
   - Значения сверены с `original/src/map/terrain.h:8,16,25,26`, `city/warning.h:50`, `core/config.h:17` (позиция в enum: 10-й элемент), `window/popup_dialog.h:13,14`.
7. **Заглушки зависимостей — по одному файлу на C-модуль (правило stubs-and-markers), 14 файлов:**
   - Существующие (дополняются на месте): `map/Grid.kt` (+`mapGridStartEndToArea` + `GridAreaResult`), `map/MapProperty.kt` (+2), `map/BuildingTiles.kt` (+1), `map/Terrain.kt` (+4 константы, +2), `map/RoutingTerrain.kt` (+1), `map/Tiles.kt` (+5), `game/Undo.kt` (+3), `city/Warning.kt` (+1 константа).
   - Новые файлы-заглушки: `core/Config.kt` (`configGet` + константа), `map/Aqueduct.kt` (`mapAqueductRemove`), `map/Bridge.kt` (`mapIsBridge`, `mapBridgeCountFigures`, `mapBridgeRemove`), `figuretype/Migrant.kt` (`figureCreateHomeless` — первый файл пакета `figuretype`; C-пакет `figuretype/` ≠ `figure/`, см. `Main.kt`), `graphics/Window.kt` (`windowInvalidate` — первый файл пакета `graphics`), `window/PopupDialog.kt` (`windowPopupDialogShow` + 2 константы — первый файл пакета `window`).
   - Каждая заглушка — с KDoc: слово **заглушка**, имя C-файла реальной реализации, что делает C, последствия (см. риск 1).
   - Альтернатива: положить все заглушки в `ConstructionClear.kt` рядом с потребителем. Отклонена: конвенция — заглушка живёт в файле своего C-модуля (прецеденты `ConstructionBuilding.kt`, `Clone.kt`).
8. **Возвращаемые значения заглушек — «предикаты-гейты пропускают, счётчики/ID — ноль, void — пустое тело»:**
   - Пропускают (иначе весь модуль — мёртвый код): `mapTerrainIs` → 0 («биты рельефа не выставлены», пустая земля — все ветки рельефа в `clearLandConfirmed` молча пропускаются, как и в C-случае пустой карты); `mapIsBridge` → 0 («не мост» — диалог моста не запрашивается); `mapBridgeCountFigures` → 0 («на мосту нет людей»); `mapPropertyIsDeleted` → 0 («не удалено»); `configGet` → 0 (`CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE` выключен — ветка визуальной обратной связи не активируется); `mapBuildingAt` → 0 (уже существующая заглушка — «на клетке нет здания», диалог форта не запрашивается).
   - Пустое тело (void): `mapPropertyClearPlazaOrEarthquake`, `mapBuildingTilesMarkDeleting`, `mapTerrainRemove`, `mapAqueductRemove`, `mapBridgeRemove`, `figureCreateHomeless`, `gameUndoRestoreBuildingState`, `gameUndoRestoreMap`, `gameUndoDisable`, `mapRoutingUpdateWater`, `mapTilesUpdateRegionEmptyLand`/`Meadow`/`Rubble`/`AllGardens`/`RegionAqueducts`, `windowInvalidate`, `windowPopupDialogShow`.
   - Последствия фиксируются в KDoc каждой заглушки.
9. **Сохранение странностей оригинала** (пометить в KDoc `ConstructionClear.kt`):
   - Ветка `measure_only && visual_feedback_on_delete`: вода пропускается (`continue`) с комментарием C «keep the "bridge is free" bug from C3» — при измерении мост над водой не считается занятым;
   - `game_undo_disable()` вызывается только при `fort_confirmed == 1` (принятый форт), но не при `-1` (отклонённый);
   - Обход `prevPartBuildingId`: проверка `<= 0` **до** `building_get`; обход `building_next`: проверка `id <= 0` **после** — асимметрия оригинала сохранена;
   - `figure_create_homeless` вызывается **до** `b->house_population = 0`;
   - `map_tiles_update_region_aqueducts` — расширенная область `±3` (остальные регионы — точная);
   - Радиус = `max(xMax - xMin, yMax - yMin) + 3` (по большей стороне);
   - Блок обновления регионов выполняется при `!measure_only || !visual_feedback_on_delete` — пропускается только когда BOTH «измерение» и «визуальная обратная связь»;
   - `map_property_clear_plaza_or_earthquake` — только внутри ветки `TERRAIN_NOT_CLEAR` при additionally `TERRAIN_ROAD` (бит дороги входит в маску `0xd77f`);
   - Возврат `-1` из публичной функции при показе диалога — результат не «число тайлов», а «диалог показан»; повторный вызов `clearLandConfirmed` из колбэка не возвращает значение наружу.
10. **Верификация — `mvn compile`.** Единственный критерий приёмки (требование 6 задачи). Тесты отложены до отдельного прохода.

## Risks / Trade-offs

- [Все заглушки возвращают 0/«пропуск» → очистка всегда «ничего не находит»: `mapBuildingAt` → 0, `mapTerrainIs` → 0, `mapIsBridge` → 0; диалоги не показываются] → принятый trade-off этапа: проверяется только компиляция; реальное поведение появится после переноса `map/building.c`, `map/terrain.c`, `map/bridge.c` и т.д. Фиксируется в KDoc каждой заглушки (последствия для вызывающего кода).
- [`mapGridStartEndToArea` перенесена реально, а соседние функции `Grid.kt` — заглушки → файл смешанного состояния] → допустимо правилом stubs-and-markers («перенесена чистая арифметика смещений; инициализация карты — заглушка»); KDoc файла дополняется пометкой, что нормализация области перенесена из `map/grid.c`.
- [`ConfirmState` — mutable object на уровне файла → состояние переживает вызовы] → в C `static struct` живёт так же долго, как translation unit; семантика сохранена намеренно (колбэк диалога читает координаты, записанные публичной функцией).
- [Три новых пакета (`figuretype`, `graphics`, `window`) — по одному файлу-заглушке] → допустимо правилом скилла («новые файлы — только заглушки зависимостей и маркер `.done`»); C-пакет → Kotlin-пакет один-к-одному (`figuretype/migrant.c` → `figuretype/Migrant.kt`), см. `Main.kt` (перечисляет `figuretype`, `graphics`, `window` как пакеты порта).
- [`windowPopupDialogShow` — заглушка с колбэком → диалог никогда не показывается, но код пути «диалог» компилируется] → колбэки `confirmDeleteFort`/`confirmDeleteBridge` всё равно вызываются из публичной функции (достигнуты через `::`-ссылки); при переносе `window/popup_dialog.c` колбэк заработает без изменений в `ConstructionClear.kt`.
- [Маркер `construction_clear.done` поставлен раньше времени] → ставится только после успешного `mvn compile` (последний шаг).

## Workflow follow-up

- После ревью: `openspec validate convert-building-construction-clear --strict`, затем архивация change (`openspec-archive-change`) — спека `building-construction-clear` уйдёт в `openspec/specs/`.