# Design

## Context

Модуль `original/src/building/construction_building.c` (620 строк) + `construction_building.h` (1 публичная функция: `building_construction_place_building`) — седьмой модуль конвертации C → Kotlin после `animation`, `barracks`, `building_state` (архивные changes) и `building`, `clone` (changes `convert-building-building`, `convert-building-clone`, оба complete, не архивированы). Методология переноса задана скиллом `convert-c-to-kotlin` (`.agents/skills/convert-c-to-kotlin/`): type-mapping, module-conventions, stubs-and-markers. Сборка — Maven (`pom.xml`), Kotlin JVM.

Состояние зависимостей на момент планирования (проверено по коду, не по документации):

- **Уже есть в Kotlin:** `buildingCreate` (`Building.kt:693`), `buildingIsFort` (`Building.kt:925`), `buildingPropertiesForType` (`Properties.kt:37`, заглушка `size = 0`), `cityWarningShow` (`city/Warning.kt:27`), `mapRoutingUpdateLand` (`map/RoutingTerrain.kt:19`); `DirectionType.DIR_0_TOP…DIR_8_NONE` (`core/Direction.kt`); `FigureType.FORT_LEGIONARY(13)/FORT_JAVELIN(11)/FORT_MOUNTED(12)` (`figure/Type.kt`); поля `Building`: `prevPartBuildingId`, `nextPartBuildingId`, `subtypeFortFigureType`, `formationId`, `storageId`, `data.dock.orientation` (`DockData`), `data.industry.orientation` (`IndustryData`); константы `TERRAIN_WATER/BUILDING/GARDEN/ROAD/AQUEDUCT/WALL` (`map/Terrain.kt`); 41 из 94 используемых констант `BuildingType` (`building/Type.kt`).
- **Нет (38 функций):** `imageGroup` (`core/image.h`), `randomByte` (`core/random.h`), `gameUndoAddBuilding` (`game/undo.h`), `formationLegionCreateForFort` (`figure/formation_legion.h`), `formationGetNumLegionsCached` (`figure/formation.h`), 8 функций `cityBuildings*` (`city/buildings.h`), `cityViewOrientation` (`city/view.h`), `buildingStorageCreate` (`building/storage.h`), `mapBuildingTilesAdd`/`mapBuildingTilesAddFarm` (`map/building_tiles.h`), `mapTilesUpdateAreaRoads`/`mapTilesUpdateAreaWalls`/`mapTilesUpdateAllPlazas`/`mapTilesAreClear` (`map/tiles.h`), `mapWaterAddBuilding`/`mapWaterDetermineOrientationSize2`/`mapWaterDetermineOrientationSize3` (`map/water.h`), `mapOrientationUpdateBuildings`/`mapOrientationForGatehouse`/`mapOrientationForTriumphalArch` (`map/orientation.h`), `mapTerrainRemoveWithRadius`/`mapTerrainAddGatehouseRoads`/`mapTerrainAddTriumphalArchRoads` (`map/terrain.h`), `mapRoutingUpdateWalls` (`map/routing_terrain.h`), `buildingMenuUpdate` (`building/menu.h`), `buildingConstructionClearType`/`buildingConstructionRoadOrientation`/`buildingConstructionCanPlaceOnTerrain` (`building/construction.h`), `buildingConstructionWarningCheckAll` (`building/construction_warning.h`), `buildingDockIsConnectedToOpenWater` (`building/dock.h`), `buildingCountTotal` (`building/count.h`).
- **Нет (константы):** 53 `BuildingType` (из 94 используемых), 69 `GROUP_BUILDING_*` (`core/image_group.h`), 5 `WARNING_*` (`city/warning.h`), `TERRAIN_GATEHOUSE(0x8000)`/`TERRAIN_ALL(0xffff)` (`map/terrain.h`), `MAX_LEGIONS(6)` (`figure/formation.h`); поле union `subtype.orientation` в `Building.kt` (представлены только алиасы `subtypeHouseLevel` и `subtypeFortFigureType`).
- **Маркер:** `original/src/building/construction_building.done` отсутствует — конвертация не прерывается (требование 6 задачи).
- **`ConstructionBuilding.kt`** отсутствует — ни случая «заглушка → переписать», ни «реализация → проверить» (требования 2–3 задачи сводятся к случаю «создать с нуля»).

## Goals / Non-Goals

**Goals:**
- Семантически точный перенос 1 публичной функции и 6 статических хелперов с сохранением порядка ветвей, magic number и возвращаемых значений.
- Заглушки зависимостей (38 функций в 19 файлах) и недостающие константы/поле — ровно тем объёмом, который требует construction_building.c.
- Компилируемый проект + маркер `construction_building.done`.

**Non-Goals:**
- Тесты (достаточно успешной компиляции — явное требование задачи).
- Реализация 19 C-модулей-зависимостей (`map/water.c`, `map/orientation.c`, `city/view.c`, `building/construction.c` и т.д.) — только методы-заглушки.
- Перенос вызывающего кода размещения здания из меню строительства (`game/build.c`, `widget/city_building_ghost.c`).
- Изменения C-кода в `original/` (кроме пустого файла-маркера).
- Полное портирование enum `building_type` (только 53 недостающих константы, читаемых construction_building.c).

## Decisions

1. **Один Kotlin-файл `ConstructionBuilding.kt`.** Конфликта имён нет (файла не существует), `.c` и `.h` → один `ConstructionBuilding.kt` в пакете `com.bsl90.exp.julius.building` (требование 5 задачи): `buildingConstructionPlaceBuilding` — public top-level fun; `addFort`, `addHippodrome`, `addWarehouseSpace`, `addWarehouse`, `addBuilding`, `addToMap` — private top-level fun (аналог `static` в C). Порядок объявлений — как в C-файле: сначала хелперы, затем публичная функция.
   - Альтернатива: object-неймспейс. Отклонена: конвенция проекта — top-level функции (см. `Animation.kt`, `Barracks.kt`, `BuildingState.kt`, `Clone.kt`).
2. **`BuildingType`: +53 константы в существующий enum `building/Type.kt`.** Значения сверены с `original/src/building/type.h` (19 домов `HOUSE_LARGE_TENT(11)`…`HOUSE_LUXURY_PALACE(29)`, `AMPHITHEATER(30)`, `COLOSSEUM(33)`, `LION_HOUSE(35)`, `ACTOR_COLONY(36)`, статуи (41–43), здоровье (46–49), образование (51–53), `FORT_GROUND(54)`, `TRIUMPHAL_ARCH(56)`, храмы (60–69), правительство (77–80), `FORUM(86)`, `WELL(92)`, `ORACLE(98)`, `WAREHOUSE_SPACE(73)`); пересечений имён и значений с существующими 53 константами нет (итого 106; `PREFECTURE(55)` уже есть в enum).
   - Альтернатива: добавить все ~121 констант enum-а сразу. Отклонена: правило скилла — «выпиши только те объявления, которые нужны твоему модулю»; прецедент clone добавил 13, а не весь enum.
3. **`subtype.orientation` → отдельное поле `subtypeOrientation: Int = 0` в `Building.kt`.** Конвенция union-алиасов уже принята проектом: `subtypeHouseLevel` и `subtypeFortFigureType` represent-ятся отдельными полями с комментарием в KDoc. Новому полю — default `0`, KDoc со ссылкой на C-union (`building.h:22–29`) и пометкой, что это тот же union. Пишется в ветках `GATEHOUSE`/`TRIUMPHAL_ARCH` хелпера `addToMap` и хелпера ипподрома (части 1–3).
   - Альтернатива A: переиспользовать `subtypeFortFigureType`. Отклонена: имя вводит в заблуждение; KDoc привязывает поле к fort_figure_type.
   - Альтернатива B: вложенный data-класс `Subtype`. Отклонена: тот же аргумент, что и в building-state/clone — усложнение заглушки допустимо при переносе `building.c`.
4. **Запись в union `data` — через `b.data.copy(...)`.** В C: `b->data.industry.orientation = waterside_orientation_abs` (верфь/причал) и `b->data.dock.orientation = ...` (док). В Kotlin ветки `BuildingData.dock`/`industry` — `val ... = null`; принятый проектом паттерн записи (уже используется в `BuildingState.kt:337/349`): `b.data = b.data.copy(industry = IndustryData(orientation = watersideOrientationAbs))`. Поля остаются `val` — изменения `BuildingData` не требуются.
   - Альтернатива: сделать ветки `var` и присваивать `b.data.industry = ...`. Отклонена: `copy` — существующий паттерн, минимальное изменение `Building.kt`.
5. **Выходные параметры C → `data class` результата** (правило type-mapping: «если выходов несколько — data class результата»):
   - `map_water_determine_orientation_size2/3(x, y, adjust_xy, int *orientation_absolute, int *orientation_relative)` → `mapWaterDetermineOrientationSize2/3(x, y, adjustXY): WaterOrientationResult`, где `data class WaterOrientationResult(val failed: Int, val orientationAbsolute: Int, val orientationRelative: Int)` — в `map/Water.kt`. В C возврат != 0 — «берег не найден»; в Kotlin поле `failed`.
   - `building_construction_can_place_on_terrain(x, y, int *warning_id)` → `buildingConstructionCanPlaceOnTerrain(x, y): CanPlaceOnTerrainResult`, где `data class CanPlaceOnTerrainResult(val canPlace: Int, val warningId: Int)` — в `building/Construction.kt`.
   - Альтернатива: `IntArray` как out-параметр. Отклонена: правило скилла — data class; `IntArray` требует мутации и комментариев «что где лежит».
6. **Константы — в файлы-владельцы C-модулей:**
   - 69 `GROUP_BUILDING_*` → `core/Image.kt` (модуль `core/image.c`; `image.h` включает `image_group.h` — один модуль) + заглушка `imageGroup(group): Int = 0` (C-функция `image_group` из `core/image.h`).
   - 5 `WARNING_*` → `city/Warning.kt` (уже содержит `WARNING_DATA_LIMIT_REACHED`).
   - `TERRAIN_GATEHOUSE(0x8000)`, `TERRAIN_ALL(0xffff)` → `map/Terrain.kt` (уже содержит 6 констант рельефа).
   - `MAX_LEGIONS(6)` → `figure/Formation.kt` (владелец `figure/formation.h`).
   - Альтернатива: новый файл `core/ImageGroup.kt` под 69 констант. Отклонена: правило «новые файлы — только заглушки зависимостей и маркер»; `image_group.h` — часть модуля image.
7. **Заглушки зависимостей — по одному файлу на C-модуль (правило stubs-and-markers), 19 файлов:**
   - Существующие (дополняются на месте): `core/Image.kt` (+`imageGroup`), `game/Undo.kt` (+`gameUndoAddBuilding`), `figure/FormationLegion.kt` (+`formationLegionCreateForFort`), `figure/Formation.kt` (+`formationGetNumLegionsCached`), `city/Buildings.kt` (+8 функций), `building/Storage.kt` (+`buildingStorageCreate`), `map/BuildingTiles.kt` (+2), `map/Tiles.kt` (+4), `map/Terrain.kt` (+3), `map/RoutingTerrain.kt` (+`mapRoutingUpdateWalls`).
   - Новые файлы-заглушки: `core/Random.kt` (`randomByte`), `city/View.kt` (`cityViewOrientation`), `map/Water.kt` (+`WaterOrientationResult`), `map/Orientation.kt`, `building/Menu.kt`, `building/Construction.kt` (+`CanPlaceOnTerrainResult`), `building/ConstructionWarning.kt`, `building/Dock.kt`, `building/Count.kt`.
   - Каждая заглушка — с KDoc: слово **заглушка**, имя C-файла реальной реализации, что делает C, последствия (см. риск 1).
   - Альтернатива: положить все заглушки в `ConstructionBuilding.kt` рядом с потребителем. Отклонена: конвенция — заглушка живёт в файле своего C-модуля (прецедент clone: `MapBuilding.kt`, `MapProperty.kt`).
8. **Возвращаемые значения заглушек — «предикаты-гейты пропускают, счётчики/ID — ноль:**
   - Пропускают (иначе весь модуль — мёртвый код, placement всегда падает на первой проверке): `mapTilesAreClear` → 1 («земля чистая»), `buildingConstructionCanPlaceOnTerrain` → `CanPlaceOnTerrainResult(1, 0)`, `buildingDockIsConnectedToOpenWater` → 1 («соединён»), `mapWaterDetermineOrientationSize2/3` → `WaterOrientationResult(0, 0, 0)` («успех, ориентация 0»), `cityBuildingsHasHippodrome`/`cityBuildingsHasSenate` → 0 («нет»), `buildingCountTotal` → 0.
   - Ноль/пустота (ID и счётчики): `imageGroup` → 0, `randomByte` → 0, `formationLegionCreateForFort` → 0, `formationGetNumLegionsCached` → 0, `buildingStorageCreate` → 0, `cityViewOrientation` → 0 (`DIR_0_TOP`), `buildingConstructionRoadOrientation` → 0, `mapOrientationForGatehouse`/`mapOrientationForTriumphalArch` → 0; void-заглушки — пустые тела.
   - Последствия фиксируются в KDoc каждой заглушки.
9. **Сохранение странностей оригинала** (пометить в KDoc `ConstructionBuilding.kt`):
   - В переключении `addToMap` **нет ветки `default`** — неизвестный тип не кладёт тайлы, но `mapRoutingUpdateLand()`/`mapRoutingUpdateWalls()` в конце вызываются всегда;
   - Ипподром: часть 1 при неизвестном направлении вида — `return` **до** укладки тайлов (части 2–3 не создаются);
   - Склад: размер 3 вычисляется в публичной функции, но главный тайл и все 8 ячеек кладутся размером **1** (`GROUP_BUILDING_WAREHOUSE` / `GROUP_BUILDING_WAREHOUSE_STORAGE_EMPTY`);
   - Верфь/причал: `map_water_add_building` вызывается с жёстко заданным размером **2** (не `size`);
   - Зернохранилище: `map_tiles_update_area_roads(b->x, b->y, 5)` — размер 5; башня/воротня: маска тайлов `TERRAIN_BUILDING | TERRAIN_GATEHOUSE`;
   - Форт: parade ground — размер **4** по `(x + 3, y - 1)`, image `GROUP_BUILDING_FORT + 1`;
   - `NATIVE_HUT`: `image_group(GROUP_BUILDING_NATIVE) + (random_byte() & 1)` — случайный оффсет;
   - Ориентация ворот/триумфальной арки при `building_orientation == 0`: `road_orientation() == 1` → 1, иначе 2 (ворота) / 3 (арка);
   - `building_construction_clear_type()` вызывается **внутри** ветки `TRIUMPHAL_ARCH` хелпера `addToMap` (не в публичной функции); в публичной функции — `building_construction_warning_check_all`.
10. **Верификация — `mvn compile`.** Единственный критерий приёмки (требование 6 задачи). Тесты отложены до отдельного прохода.

## Risks / Trade-offs

- [Все заглушки возвращают 0/«пропуск» → размещение всегда «успешно», но image id 0, storage id 0, formation id 0, ориентация 0] → принятый trade-off этапа: проверяется только компиляция; реальное поведение появится после переноса соответствующих C-модулей. Фиксируется в KDoc каждой заглушки (последствия для вызывающего кода).
- [Три поля (`subtypeHouseLevel`, `subtypeFortFigureType`, `subtypeOrientation`) represent-ят один C-union — при переносе порождающего кода можно записать не в то поле] → KDoc всех трёх полей ссылается друг на друга («тот же union, что …»); при переносе `building.c`/fort-модулей конвенцию union-алиасов пересмотреть централизованно.
- [Enum `BuildingType` остаётся частичным (106 из ~121)] → construction_building.c использует только собственные константы; `fromValue` для непокрытых значений вернёт null — это уже поведение существующего enum, не регрессия.
- [Девять новых файлов — только заглушки] → допустимо правилом скилла («новые файлы — только заглушки зависимостей и маркер `.done`»); при переносе соответствующих C-модулей файлы дополняются реальными функциями на месте.
- [Запись в union `data` через `copy` создаёт новый `IndustryData`/`DockData` с нулями в остальных полях] → в C union — та же память, но на момент размещения остальные поля ещё не инициализированы; при переносе `building.c`/industry-модуля проверить, что дефолты `IndustryData()`/`DockData()` совпадают с C-нулями.
- [Маркер `construction_building.done` поставлен раньше времени] → ставится только после успешного `mvn compile` (последний шаг).

## Workflow follow-up

- После ревью: `openspec validate convert-building-construction-building --strict`, затем архивация change (`openspec-archive-change`) — спека `building-construction-building` уйдёт в `openspec/specs/`.