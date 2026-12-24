# Design

## Context

Модуль `original/src/building/construction_routed.c` (173 строки) + `construction_routed.h` (4 публичные функции) — восьмой модуль конвертации C → Kotlin после `animation`, `barracks`, `building_state` (архивные changes) и `building`, `clone`, `construction_building`, `construction_clear` (changes `convert-building-building`, `convert-building-clone`, `convert-building-construction-building`, `convert-building-construction-clear`, все complete, не архивированы). Методология переноса задана скиллом `convert-c-to-kotlin` (`.agents/skills/convert-c-to-kotlin/`): type-mapping, module-conventions, stubs-and-markers. Сборка — Maven (`pom.xml`), Kotlin JVM. Мотивация — см. proposal.md.

Состояние зависимостей на момент планирования (проверено по коду, не по документации):

- **Уже есть в Kotlin:** `mapGridOffset` (`Grid.kt:71`, заглушка), `mapTerrainIs` (`Terrain.kt:221`, заглушка), `mapPropertyIsPlazaOrEarthquake` (`MapProperty.kt:25`, заглушка), `mapRoutingUpdateLand` (`RoutingTerrain.kt:19`), `mapRoutingUpdateWalls` (`RoutingTerrain.kt:34`), `gameUndoRestoreMap` (`game/Undo.kt:73`), `windowInvalidate` (`graphics/Window.kt:22`), `ModelRegistry.modelGetBuilding` (`Model.kt:24`, заглушка); enum `DirectionType` с `DIR_8_NONE(8)` (`core/Direction.kt:34`); `BuildingType.AQUEDUCT(8)` (`building/Type.kt:146`); константы рельефа `TERRAIN_ROCK(2)`, `TERRAIN_WATER(4)`, `TERRAIN_BUILDING(8)`, `TERRAIN_GARDEN(0x20)`, `TERRAIN_ROAD(0x40)`, `TERRAIN_AQUEDUCT(0x100)`, `TERRAIN_ELEVATION(0x200)`, `TERRAIN_WALL(0x4000)`, `TERRAIN_NOT_CLEAR(0xd77f)` (`map/Terrain.kt`).
- **Нет (9 функций):** `calcGeneralDirection` (`core/calc.h:50`), `mapGridDirectionDelta`/`mapGridOffsetToX`/`mapGridOffsetToY` (`map/grid.h:46,34,36`), `mapRoutingDistance`/`mapRoutingCalculateDistancesForBuilding` (`map/routing.h:26,17`), `mapTilesSetRoad`/`mapTilesSetWall` (`map/tiles.h:21,16`), `mapBuildingTilesAddAqueduct` (`map/building_tiles.h:8`).
- **Нет (константы и типы):** `GRID_SIZE(162)` (`map/grid.h:9`), `TERRAIN_TREE(1)`, `TERRAIN_SHRUB(0x10)`, `TERRAIN_RUBBLE(0x1000)`, `TERRAIN_ACCESS_RAMP(0x400)` (`map/terrain.h:7,11,19,17`), enum `routed_building_type` — `ROUTED_BUILDING_ROAD(0)`, `ROUTED_BUILDING_WALL(1)`, `ROUTED_BUILDING_AQUEDUCT(2)`, `ROUTED_BUILDING_AQUEDUCT_WITHOUT_GRAPHIC(4)` (`map/routing.h:6–11`); поле `cost` у `ModelBuilding` (`building/model.h:15`).
- **Маркер:** `original/src/building/construction_routed.done` отсутствует — конвертация не прерывается (требование 8 задачи).
- **`ConstructionRouted.kt`** отсутствует — ни случая «заглушка → переписать», ни «реализация → проверить» (требования 2–3 задачи сводятся к случаю «создать с нуля»).

## Goals / Non-Goals

**Goals:**
- Семантически точный перенос 4 публичных функций и 1 статического хелпера с сохранением порядка ветвей, guard-счётчика 400, magic number и возвращаемых значений.
- Заглушки зависимостей (7 функций в 5 файлах) и недостающие константы/enum — ровно тем объёмом, который требует construction_routed.c; 2 чистые арифметики (`calc_general_direction`, `map_grid_direction_delta`) перенесены реально.
- Компилируемый проект + маркер `construction_routed.done`.

**Non-Goals:**
- Тесты (достаточно успешной компиляции — явное требование задачи).
- Реализация C-модулей-зависимостей (`map/routing.c`, `map/tiles.c`, `map/grid.c`, `map/terrain.c`, `building/model.c` и т.д.) — только методы-заглушки (кроме чистой арифметики).
- Перенос вызывающего кода (`building/construction.c`, `editor/tool.c`).
- Изменения C-кода в `original/` (кроме пустого файла-маркера).
- Полное портирование enum `terrain_type` / `building_type` (только 4 константы рельефа; `BuildingType.AQUEDUCT` уже есть).

## Decisions

1. **Один Kotlin-файл `ConstructionRouted.kt`.** Конфликта имён нет (файла не существует), `.c` и `.h` → один `ConstructionRouted.kt` в пакете `com.bsl90.exp.julius.building` (требование 5 задачи): 4 публичные функции — public top-level fun; `place_routed_building` — private top-level fun (аналог `static` в C). Порядок объявлений — как в C-файле: сначала data classes и таблица, затем хелпер, затем публичные функции.
   - Альтернатива: object-неймспейс. Отклонена: конвенция проекта — top-level функции (прецедент `ConstructionClear.kt`, `ConstructionBuilding.kt`, `Clone.kt`).
2. **Выходные параметры → data class результата.** Три C-функции имеют выходной параметр при `int`-возврате:
   - `place_routed_building(..., int *items)` (возврат 0/1 + счётчик) и `building_construction_place_aqueduct_for_reservoir(..., int *items)` (возврат 0/1 + счётчик — тонкая обёртка, форма выхода та же) → `data class PlaceRoutedBuildingResult(val success: Int, val items: Int)`;
   - `building_construction_place_aqueduct(..., int *cost)` (возврат 0/1 + стоимость) → `data class PlaceAqueductResult(val success: Int, val cost: Int)`.
   Прецедент: `CanPlaceOnTerrainResult(canPlace, warningId)` в `Construction.kt` (возврат + out-параметр → data class, поля `Int` 1/0), `GridAreaResult` в `Grid.kt`. Поле `success: Int` (1 — успех, 0 — неудача) сохраняет C-форму возврата; `items`/`cost` — C-выходные параметры.
   - Альтернатива A: `IntArray` как out-параметр. Отклонена: правило type-mapping — data class.
   - Альтернатива B: отдельный data class для `place_aqueduct_for_reservoir`. Отклонена: C-функция буквально возвращает результат `place_routed_building` — тот же тип `PlaceRoutedBuildingResult` честнее и не плодит типы.
   - Нюанс переноса: в C `items_placed` — локаль вызывающей функции, передаваемая в хелпер по указателю; при коротком замыкании `&&` (расчёт маршрута не удался) хелпер не вызывается и `items_placed` остаётся 0; при неудаче хелпера возвращается частично накопленное значение. В Kotlin: `var itemsPlaced = 0`; при успехе расчёта — `val result = placeRoutedBuilding(...); itemsPlaced = result.items; if (result.success != 0) {...}` — семантика сохранена.
3. **Таблица `direction_indices[8][4]` → `private val DIRECTION_INDICES`.** `static const int`-массив внутри C-функции → файловый `private val` из `arrayOf(intArrayOf(...), ...)` в том же файле (8 строк, 4 уникальных — пары дублируются; дубликаты сохранены как в C). Индексация `direction_indices[direction]` → `DIRECTION_INDICES[direction.value]` (значение в диапазоне 0..7 гарантировано ранним возвратом при `DIR_8_NONE`).
4. **Enum `routed_building_type` → `enum class RoutedBuildingType(val value: Int)` в `map/Routing.kt`.** Членов ровно 4 (все нужны модулю): `ROAD(0)`, `WALL(1)`, `AQUEDUCT(2)`, `AQUEDUCT_WITHOUT_GRAPHIC(4)` — короткие имена + C-имя в KDoc (конвенция `BuildingState`/`BuildingType`; `DirectionType` — исключение с полными C-именами). Значения разреженные (3 пропущен) — перенесены все 4 члена C-enum целиком (правило type-mapping: «разреженные — либо переноси всё, либо не заводи enum»). `fromValue` не добавлен: сериализации/парсинга из буфера у модуля нет (в отличие от `BuildingType`). C-`switch (type)` с `default:`, падающим в `ROUTED_BUILDING_ROAD`, → исчерпывающий `when` по enum (все 4 значения покрыты, `default` недостижим — зафиксировать в KDoc).
   - Альтернатива: `const val` + `Int` (как `WARNING_*`/`POPUP_DIALOG_*`). Отклонена: нужны все 4 значения enum, `when` по enum исчерпывающий; enum-владелец (`map/routing.c`) переносится этим же файлом-заглушкой.
5. **`calc_general_direction` → реальная реализация в `core/Calc.kt`.** Чистая арифметика сравнений координат (`calc.c:53–78`), внешних зависимостей нет → точный перенос по правилу stubs-and-markers («перенесена чистая арифметика»). Возврат — существующий enum `DirectionType` (`core/Direction.kt`), `DIR_8_NONE` при совпадении/неопределённости. Функция — top-level (рядом с `calcMaximumDistance`; `object Calc` не трогаем — антипаттерн, зафиксированный в module-conventions).
6. **`map_grid_direction_delta` → реальная реализация в `map/Grid.kt` + `GRID_SIZE`.** Чистая арифметика по `static const`-таблице `DIRECTION_DELTA` (`grid.c:11–13`, `OFFSET(x,y) = x + GRID_SIZE·y`, `GRID_SIZE = 162`): `[-162, -161, 1, 163, 162, 161, -1, -163]`; при `direction` вне 0..7 — 0. Точный перенос `grid.c:83–90`. `GRID_SIZE(162)` — `const val` в `map/Grid.kt` (константа из `grid.h:9`, понадобится при переносе `map_grid_offset`). Таблица — `private val DIRECTION_DELTA` в том же файле (в форме `OFFSET`-выражений или явных чисел с комментарием — на усмотрение реализатора).
   - Альтернатива: заглушка `= 0`. Отклонена: чистая арифметика без внешних зависимостей — переносится реально (прецедент `mapGridStartEndToArea` в том же файле).
7. **`map_grid_offset_to_x`/`map_grid_offset_to_y` → заглушки `= 0`.** Зависят от `map_data.start_offset` (глобалл `map/data.h`, инициализируется `map_grid_init`; модуль `map/data.c` не перенесён) → заглушка. Возврат 0 — согласован с существующей заглушкой `mapGridOffset = 0` («весь мир нулевых смещений»). Путь вызова недостижим при заглушках: `mapGridOffsetToX/Y` вызываются только при `newDist > 0`, а `mapRoutingDistance` → 0.
   - Альтернатива: формула `(gridOffset - 0) % GRID_SIZE` при нетронутом `start_offset = 0`. Отклонена: `mapGridOffset` (прямая формула) тоже возвращает 0 — согласованность важнее; путь недостижим.
8. **Заглушки зависимостей — по одному файлу на C-модуль (правило stubs-and-markers), 5 файлов:**
   - Существующие (дополняются на месте): `map/Grid.kt` (+`GRID_SIZE`, +`mapGridDirectionDelta` реальная, +2 заглушки), `map/Terrain.kt` (+4 константы), `map/Tiles.kt` (+2), `map/BuildingTiles.kt` (+1), `core/Calc.kt` (+1 реальная), `building/Model.kt` (+поле `cost`).
   - Новый файл-заглушка: `map/Routing.kt` — первый файл C-модуля `map/routing.c` (enum `RoutedBuildingType` + `mapRoutingDistance` + `mapRoutingCalculateDistancesForBuilding`). Не путать с `map/RoutingTerrain.kt` — отдельный C-модуль `map/routing_terrain.c`.
   - Каждая заглушка — с KDoc: слово **заглушка**, имя C-файла реальной реализации, что делает C, последствия (см. риск 1).
   - Альтернатива: положить все заглушки в `ConstructionRouted.kt` рядом с потребителем. Отклонена: конвенция — заглушка живёт в файле своего C-модуля (прецеденты `ConstructionClear.kt`, `ConstructionBuilding.kt`).
9. **Возвращаемые значения заглушек — «гейты пропускают, счётчики — значение нетронутого состояния»:**
   - `mapRoutingDistance` → 0 («расстояния не рассчитаны» — `routing_distance.items` в нетронутом состоянии zeroes): главный гейт модуля — `placeRoutedBuilding` падает на первой итерации (`distance <= 0`), все размещения возвращают 0 элементов.
   - `mapRoutingCalculateDistancesForBuilding` → 1: в нетронутом состоянии C возвращает 1 (`terrain_land_citizen` zeroes = `CITIZEN_0_ROAD` → ветка `else` → 1 в `map_can_place_initial_road_or_aqueduct`; `map_terrain_is` → 0); фактический стоп — гейт расстояний в `placeRoutedBuilding`. Возврат 0 дал бы тот же наблюдаемый результат (0 элементов), но 1 честнее отражает «расчёт запущен, расстояния пусты».
   - `mapTilesSetRoad`/`mapTilesSetWall` → 1: C на пустой земле возвращает `tile_set = 1` (бит дороги/стены не выставлен); путь недостижим (гейт расстояний), но если `map/routing.c` будет перенесён раньше `map/tiles.c`, счётчик `items` поведёт себя как C на пустой карте.
   - `mapBuildingTilesAddAqueduct` → 1: C возвращает 1 безусловно (`building_tiles.c:143–149`).
   - `mapGridOffsetToX`/`mapGridOffsetToY` → 0 (см. решение 7).
   - Последствия фиксируются в KDoc каждой заглушки.
10. **`ModelBuilding.cost` — поле `val cost: Int = 0` в `building/Model.kt`.** C-поле `model_building.cost` (`model.h:15` — «стоимость структуры или одного тайла структуры (для стен)»). `modelGetBuilding` — заглушка, возвращает `ModelBuilding(laborers = 0)` → `cost = 0` по умолчанию; последствие: стоимость акведука всегда 0 до переноса `building/model.c` (модельные данные из `model.txt`). KDoc-заголовок файла дополняется (сейчас: «оставлено только поле `laborers`»).
    - Альтернатива: отдельная заглушка `modelGetBuildingCost(type)`. Отклонена: `modelGetBuilding` уже есть и используется (`Animation.kt`); поле — минимальное расширение существующего data class.
11. **Константы — в файлы-владельцы C-модулей:**
    - `TERRAIN_TREE(1)`, `TERRAIN_SHRUB(0x10)`, `TERRAIN_RUBBLE(0x1000)`, `TERRAIN_ACCESS_RAMP(0x400)` → `map/Terrain.kt` (уже содержит 12 констант рельефа); KDoc по образцу существующих (`TERRAIN_ROCK` и т.д.).
    - `GRID_SIZE(162)` → `map/Grid.kt` (см. решение 6).
    - Значения сверены с `original/src/map/terrain.h:7,11,19,17`, `original/src/map/grid.h:9`.
12. **Сохранение странностей оригинала** (пометить в KDoc `ConstructionRouted.kt`):
    - `building_construction_place_wall` НЕ вызывает `map_routing_calculate_distances_for_building` — расстояния стен предварительно рассчитаны `building_construction_start` (`construction.c:394`); `place_road`/`place_aqueduct` пересчитывают идемпотентно;
    - `building_construction_place_aqueduct` игнорирует возврат `place_routed_building` — `cost` считается от `num_items` даже при неудаче (`num_items` всегда инициализирован 0 в хелпере);
    - `building_construction_place_aqueduct_for_reservoir` — тонкая обёртка: без `game_undo_restore_map`, без проверок рельефа, тип выбирается тернарным оператором по `measure_only`;
    - guard 400 итераций в `place_routed_building` (защита от циклов в маршрутизации);
    - `direction_indices` — 8 строк, 4 уникальных (пары дублируются);
    - C-`switch` с `default:`, падающим в `ROUTED_BUILDING_ROAD` — при 4 членах enum `default` недостижим;
    - `x_end`/`y_end` мутируются в цикле (обратная маршрутизация) → локальные `var` в Kotlin;
    - `start_offset`/`end_offset` в `place_road`/`place_wall` используются только для проверок рельефа;
    - обновление при применении: road — `map_routing_update_land()` + `window_invalidate()`; wall — плюс `map_routing_update_walls()`; aqueduct — ничего (обновляет вызывающий код);
    - `place_aqueduct`: блокировка конца — `TERRAIN_ROAD` + plaza/earthquake ИЛИ `TERRAIN_NOT_CLEAR` (проверка `else if` — road и not_clear взаимоисключающие).
13. **Верификация — `mvn compile`.** Единственный критерий приёмки (требование 6 задачи). Тесты отложены до отдельного прохода.

## Risks / Trade-offs

- [Все заглушки → модуль «ничего не размещает»: `mapRoutingDistance` → 0 роняет `placeRoutedBuilding` на первой итерации; `mapTerrainIs` → 0 пропускает проверки рельефа] → принятый trade-off этапа: проверяется только компиляция; реальное поведение появится после переноса `map/routing.c`, `map/terrain.c`, `map/tiles.c` и т.д. Фиксируется в KDoc каждой заглушки (последствия для вызывающего кода).
- [`mapGridDirectionDelta` перенесена реально, а соседние функции `Grid.kt` — заглушки → файл смешанного состояния] → допустимо правилом stubs-and-markers (прецедент: `mapGridStartEndToArea` в том же файле); KDoc файла дополняется пометкой.
- [`calcGeneralDirection` — первая реальная функция в `core/Calc.kt` рядом с `object Calc` (антипаттерн-неймспейс)] → top-level fun по конвенции module-conventions; `object Calc` не трогаем (вне scope).
- [`ModelBuilding.cost = 0` → стоимость акведука всегда 0: `place_aqueduct` вернёт `cost = 0 * num_items`] → последствие заглушки `modelGetBuilding`; фиксируется в KDoc поля; исправится при переносе `building/model.c` (данные из `model.txt`).
- [`PlaceRoutedBuildingResult` — публичный data class, возвращаемый и приватным хелпером, и публичной функцией] → допустимо: форма выхода у них одна (C-обёртка буквально делегирует хелперу); альтернатива — третий data class отклонена (решение 2).
- [Маркер `construction_routed.done` поставлен раньше времени] → ставится только после успешного `mvn compile` (последний шаг).

## Workflow follow-up

- После ревью: `openspec validate convert-building-construction-routed --strict`, затем архивация change (`openspec-archive-change`) — спека `building-construction-routed` уйдёт в `openspec/specs/`.