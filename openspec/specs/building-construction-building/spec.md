# building-construction-building Specification

## Purpose
Определяет поведение размещения здания на карте (`building/construction_building.c`): вычисление маски рельефа, размера и ориентации по типу, проверки возможности размещения с предупреждениями города (воротня, триумфальная арка, верфь/причал/док, форт, ипподром, сенат, казармы), создание здания с регистрацией в undo и разложение на тайлы по типу (`addToMap`), включая мультитайловые цепочки — форт с parade ground, ипподром из трёх частей и склад 3×3.

## Requirements

### Requirement: Проверка возможности размещения здания

Публичная функция `buildingConstructionPlaceBuilding(type, x, y)` SHALL вычислить маску рельефа, размер и ориентацию по типу, скорректировать `x`/`y` по направлению вида города, затем выполнить проверки размещения по типу: при провале — `cityWarningShow` и возврат 0.

#### Scenario: Вычисление маски, размера и ориентации

- **WHEN** функция вычисляет параметры размещения
- **THEN** маска рельефа — `TERRAIN_ALL`; для `GATEHOUSE`/`TRIUMPHAL_ARCH` — `TERRAIN_ALL and ~TERRAIN_ROAD`; для `TOWER` — `TERRAIN_ALL and ~TERRAIN_WALL`
- **AND** размер — `buildingPropertiesForType(type).size`, для `WAREHOUSE` — 3
- **AND** ориентация — `GATEHOUSE` → `mapOrientationForGatehouse(x, y)`, `TRIUMPHAL_ARCH` → `mapOrientationForTriumphalArch(x, y)`, иначе 0
- **AND** корректировка `x`/`y` по `cityViewOrientation()`: `DIR_2_RIGHT`/`DIR_4_BOTTOM` — `x - size + 1`; `DIR_4_BOTTOM`/`DIR_6_LEFT` — `y - size + 1`

#### Scenario: Воротня

- **WHEN** тип `GATEHOUSE`
- **THEN** если `mapTilesAreClear(x, y, size, mask)` == 0 — `WARNING_CLEAR_LAND_NEEDED` и возврат 0
- **AND** если ориентация равна 0: `buildingConstructionRoadOrientation()` == 1 → ориентация 1, иначе 2

#### Scenario: Триумфальная арка

- **WHEN** тип `TRIUMPHAL_ARCH`
- **THEN** если `mapTilesAreClear(x, y, size, mask)` == 0 — `WARNING_CLEAR_LAND_NEEDED` и возврат 0
- **AND** если ориентация равна 0: `buildingConstructionRoadOrientation()` == 1 → ориентация 1, иначе 3

#### Scenario: Верфь и причал

- **WHEN** тип `SHIPYARD` или `WHARF`
- **THEN** `mapWaterDetermineOrientationSize2(x, y, 0)`; при `failed` != 0 — `WARNING_SHORE_NEEDED` и возврат 0
- **AND** `watersideOrientationAbs`/`watersideOrientationRel` — из результата

#### Scenario: Док

- **WHEN** тип `DOCK`
- **THEN** `mapWaterDetermineOrientationSize3(x, y, 0)`; при `failed` != 0 — `WARNING_SHORE_NEEDED` и возврат 0
- **AND** если `buildingDockIsConnectedToOpenWater(x, y)` == 0 — `WARNING_DOCK_OPEN_WATER_NEEDED` и возврат 0

#### Scenario: Общий путь — земля и рельеф

- **WHEN** тип не входит в ветки ворот/триумфальной арки/верфи/причала/дока
- **THEN** если `mapTilesAreClear(x, y, size, mask)` == 0 — `WARNING_CLEAR_LAND_NEEDED` и возврат 0
- **AND** `buildingConstructionCanPlaceOnTerrain(x, y)`; при `canPlace` == 0 — `cityWarningShow(warningId)` и возврат 0

#### Scenario: Форт — parade ground и легионы

- **WHEN** `buildingIsFort(type)`
- **THEN** если `mapTilesAreClear(x + 3, y - 1, 4, mask)` == 0 — `WARNING_CLEAR_LAND_NEEDED` и возврат 0
- **AND** если `formationGetNumLegionsCached() >= MAX_LEGIONS` — `WARNING_MAX_LEGIONS_REACHED` и возврат 0

#### Scenario: Ипподром — уникальность и свободные полосы

- **WHEN** тип `HIPPODROME`
- **THEN** если `cityBuildingsHasHippodrome()` != 0 — `WARNING_ONE_BUILDING_OF_TYPE` и возврат 0
- **AND** если `mapTilesAreClear(x + 5, y, 5, mask)` == 0 или `mapTilesAreClear(x + 10, y, 5, mask)` == 0 — `WARNING_CLEAR_LAND_NEEDED` и возврат 0

#### Scenario: Сенат и казармы — уникальность

- **WHEN** тип `SENATE` и `cityBuildingsHasSenate()` != 0, либо тип `BARRACKS` и `buildingCountTotal(BARRACKS)` > 0
- **THEN** `WARNING_ONE_BUILDING_OF_TYPE` и возврат 0

#### Scenario: Общая проверка предупреждений

- **WHEN** все ветки выше пройдены
- **THEN** вызывается `buildingConstructionWarningCheckAll(type, x, y, size)` перед созданием здания

### Requirement: Создание здания и регистрация на карте

После проверок функция SHALL создать здание (`buildingIsFort(type)` → `buildingCreate(BUILDING_FORT, x, y)`, иначе `buildingCreate(type, x, y)`), зарегистрировать его в undo (`gameUndoAddBuilding`), при `b.id <= 0` — вернуть 0, иначе вызвать `addToMap(type, b, size, buildingOrientation, watersideOrientationAbs, watersideOrientationRel)` и вернуть 1.

#### Scenario: Успешное размещение

- **WHEN** проверки пройдены и `b.id > 0`
- **THEN** `addToMap` вызван с исходным типом (не `BUILDING_FORT` для фортов), размер и ориентация — вычисленные до проверок
- **AND** возврат 1

#### Scenario: Отказ создания

- **WHEN** `b.id <= 0` после `buildingCreate` и `gameUndoAddBuilding`
- **THEN** возврат 0 без `addToMap`

### Requirement: Добавление здания на карту по типу

Хелпер `addToMap(type, b, size, orientation, watersideOrientationAbs, watersideOrientationRel)` SHALL разложить здание на тайлы по типу: выбрать image group (`imageGroup(GROUP_BUILDING_*)`), вызвать `addBuilding`/`mapBuildingTilesAdd`/`mapBuildingTilesAddFarm`, выполнить специфичные для типа действия и в конце всегда вызвать `mapRoutingUpdateLand()` и `mapRoutingUpdateWalls()`. Веток `default` в переключении C нет — неизвестный тип не кладёт тайлы.

#### Scenario: Простое здание с одним image group

- **WHEN** тип — дом (19 вариантов, image group с оффсетом +1/+2), здание развлечения (7), статуя (3, оффсет +0/+1/+2), здоровье (4), образование (3), безопасность (`PREFECTURE`), промышленность (4), мастерская (5), правительство (6), вода (`FOUNTAIN`, `WELL`), военная академия, религия (11: 5 малых храмов, 5 больших с оффсетом +1, оракул), рынок
- **THEN** `addBuilding(b, imageGroup(GROUP_BUILDING_*))` — тайлы `mapBuildingTilesAdd(b.id, b.x, b.y, b.size, imageId, TERRAIN_BUILDING)`

#### Scenario: Фермы

- **WHEN** тип `WHEAT_FARM`, `VEGETABLE_FARM`, `FRUIT_FARM`, `OLIVE_FARM`, `VINES_FARM` или `PIG_FARM`
- **THEN** `mapBuildingTilesAddFarm(b.id, b.x, b.y, imageGroup(GROUP_BUILDING_FARM_CROPS) + оффсет, 0)` — оффсеты 0, +5, +10, +15, +20, +25 по порядку типов

#### Scenario: Зернохранилище

- **WHEN** тип `GRANARY`
- **THEN** `b.storageId = buildingStorageCreate()`; `addBuilding(b, imageGroup(GROUP_BUILDING_GRANARY))`; `mapTilesUpdateAreaRoads(b.x, b.y, 5)`

#### Scenario: Вода — верфь, причал, док

- **WHEN** тип `SHIPYARD` или `WHARF`
- **THEN** `b.data.industry.orientation = watersideOrientationAbs` (через `b.data.copy(industry = ...)`); `mapWaterAddBuilding(b.id, b.x, b.y, 2, imageGroup(GROUP_BUILDING_SHIPYARD/WHARF) + watersideOrientationRel)` — размер жёстко 2
- **WHEN** тип `DOCK`
- **THEN** `cityBuildingsAddDock()`; `b.data.dock.orientation = watersideOrientationAbs` (через `b.data.copy(dock = ...)`); image по `watersideOrientationRel` (0→`DOCK_1`, 1→`DOCK_2`, 2→`DOCK_3`, иначе `DOCK_4`); `mapWaterAddBuilding(b.id, b.x, b.y, size, imageId)`

#### Scenario: Башня

- **WHEN** тип `TOWER`
- **THEN** `mapTerrainRemoveWithRadius(b.x, b.y, 2, 0, TERRAIN_WALL)`; `mapBuildingTilesAdd(b.id, b.x, b.y, size, imageGroup(GROUP_BUILDING_TOWER), TERRAIN_BUILDING or TERRAIN_GATEHOUSE)`; `mapTilesUpdateAreaWalls(b.x, b.y, 5)`

#### Scenario: Воротня

- **WHEN** тип `GATEHOUSE`
- **THEN** `mapBuildingTilesAdd(b.id, b.x, b.y, size, imageGroup(GROUP_BUILDING_TOWER) + orientation, TERRAIN_BUILDING or TERRAIN_GATEHOUSE)`; `b.subtypeOrientation = orientation`; `mapOrientationUpdateBuildings()`; `mapTerrainAddGatehouseRoads(b.x, b.y, orientation)`; `mapTilesUpdateAreaRoads(b.x, b.y, 5)`; `mapTilesUpdateAllPlazas()`; `mapTilesUpdateAreaWalls(b.x, b.y, 5)`

#### Scenario: Триумфальная арка

- **WHEN** тип `TRIUMPHAL_ARCH`
- **THEN** `addBuilding(b, imageGroup(GROUP_BUILDING_TRIUMPHAL_ARCH) + orientation - 1)`; `b.subtypeOrientation = orientation`; `mapOrientationUpdateBuildings()`; `mapTerrainAddTriumphalArchRoads(b.x, b.y, orientation)`; `mapTilesUpdateAreaRoads(b.x, b.y, 5)`; `mapTilesUpdateAllPlazas()`; `cityBuildingsBuildTriumphalArch()`; `buildingMenuUpdate()`; `buildingConstructionClearType()`

#### Scenario: Сенат и казармы

- **WHEN** тип `SENATE` или `BARRACKS`
- **THEN** `addBuilding(b, imageGroup(GROUP_BUILDING_SENATE/BARRACKS))`; `cityBuildingsAddSenate(b)` / `cityBuildingsAddBarracks(b)`

#### Scenario: Распределительный центр

- **WHEN** тип `DISTRIBUTION_CENTER_UNUSED`
- **THEN** только `cityBuildingsAddDistributionCenter(b)` — без тайлов

#### Scenario: Дикие hut'ы

- **WHEN** тип `NATIVE_HUT`, `NATIVE_MEETING` или `NATIVE_CROPS`
- **THEN** `addBuilding(b, imageGroup(GROUP_BUILDING_NATIVE) + (randomByte() and 1))` / `+ 2` / `imageGroup(GROUP_BUILDING_FARM_CROPS)`

#### Scenario: Мультитайловые цепочки

- **WHEN** тип `WAREHOUSE`, `HIPPODROME` или форт (`FORT_LEGIONARIES`/`FORT_JAVELIN`/`FORT_MOUNTED`)
- **THEN** `addWarehouse(b)` / `addHippodrome(b)` / `addFort(type, b)` соответственно

### Requirement: Мультитайловые здания

Хелперы цепочек SHALL связать части здания через `prevPartBuildingId`/`nextPartBuildingId` и зарегистрировать каждую созданную часть в undo (`gameUndoAddBuilding`).

#### Scenario: Форт с parade ground

- **WHEN** `addFort(type, fort)`
- **THEN** `fort.prevPartBuildingId = 0`; тайлы `mapBuildingTilesAdd(fort.id, fort.x, fort.y, fort.size, imageGroup(GROUP_BUILDING_FORT), TERRAIN_BUILDING)`
- **AND** `subtypeFortFigureType` — `FigureType.FORT_LEGIONARY`/`FORT_JAVELIN`/`FORT_MOUNTED` по типу; `fort.formationId = formationLegionCreateForFort(fort)`
- **AND** parade ground: `buildingCreate(BUILDING_FORT_GROUND, fort.x + 3, fort.y - 1)`, `gameUndoAddBuilding`, `ground.formationId = fort.formationId`, `ground.prevPartBuildingId = fort.id`, `fort.nextPartBuildingId = ground.id`, `ground.nextPartBuildingId = 0`, тайлы `mapBuildingTilesAdd(ground.id, fort.x + 3, fort.y - 1, 4, imageGroup(GROUP_BUILDING_FORT) + 1, TERRAIN_BUILDING)`

#### Scenario: Ипподром из трёх частей

- **WHEN** `addHippodrome(b)`
- **THEN** `cityBuildingsAddHippodrome()`; `orientation = cityViewOrientation()`; часть 1 (= `b`): `subtypeOrientation` 0 (`DIR_0_TOP`/`DIR_4_BOTTOM`) или 3; image — `DIR_0_TOP`→`image2`, `DIR_2_RIGHT`→`image1 + 4`, `DIR_4_BOTTOM`→`image2 + 4`, `DIR_6_LEFT`→`image1`, иначе возврат без тайлов; `image1`/`image2` — `imageGroup(GROUP_BUILDING_HIPPODROME_1/2)`
- **AND** часть 2: `buildingCreate(BUILDING_HIPPODROME, b.x + 5, b.y)`, `gameUndoAddBuilding`, `subtypeOrientation` 1/4, связка `prev`/`next`, image `image2 + 2` (top/bottom) или `image1 + 2` (right/left), тайлы `mapBuildingTilesAdd(part2.id, b.x + 5, b.y, b.size, imageId, TERRAIN_BUILDING)`
- **AND** часть 3: `buildingCreate(BUILDING_HIPPODROME, b.x + 10, b.y)`, `gameUndoAddBuilding`, `subtypeOrientation` 2 (`DIR_0_TOP`/`DIR_4_BOTTOM`) или 5, связка `prev`/`next`, image — `DIR_0_TOP`→`image2 + 4`, `DIR_2_RIGHT`→`image1`, `DIR_4_BOTTOM`→`image2`, `DIR_6_LEFT`→`image1 + 4`, тайлы `mapBuildingTilesAdd(part3.id, b.x + 10, b.y, b.size, imageId, TERRAIN_BUILDING)`

#### Scenario: Склад 3×3 из девяти тайлов

- **WHEN** `addWarehouse(b)`
- **THEN** `b.storageId = buildingStorageCreate()`; `b.prevPartBuildingId = 0`; главный тайл `mapBuildingTilesAdd(b.id, b.x, b.y, 1, imageGroup(GROUP_BUILDING_WAREHOUSE), TERRAIN_BUILDING)`
- **AND** 8 ячеек хранения через `addWarehouseSpace(x, y, prev)`: `buildingCreate(BUILDING_WAREHOUSE_SPACE, x, y)`, `gameUndoAddBuilding`, `prevPartBuildingId = prev.id`, `prev.nextPartBuildingId = space.id`, тайл `mapBuildingTilesAdd(space.id, x, y, 1, imageGroup(GROUP_BUILDING_WAREHOUSE_STORAGE_EMPTY), TERRAIN_BUILDING)` — позиции `(x+1, y)`, `(x+2, y)`, `(x, y+1)`, `(x+1, y+1)`, `(x+2, y+1)`, `(x, y+2)`, `(x+1, y+2)`, `(x+2, y+2)`
- **AND** у последней ячейки `nextPartBuildingId = 0`

### Requirement: Один Kotlin-файл и документация

Содержимое `construction_building.c` и `construction_building.h` SHALL быть перенесено в один Kotlin-файл `src/main/kotlin/com/bsl90/exp/julius/building/ConstructionBuilding.kt` (пакет `com.bsl90.exp.julius.building`): публичная функция и 6 статических хелперов в порядке C-оригинала (хелперы — `private`), хорошая KDoc-документация каждой функции, класса и переменной.

#### Scenario: Структура файла

- **WHEN** файл создан
- **THEN** порядок объявлений: `addFort`, `addHippodrome`, `addWarehouseSpace`, `addWarehouse`, `addBuilding`, `addToMap`, `buildingConstructionPlaceBuilding`
- **AND** каждая функция и переменная имеет KDoc; `private` у хелперов

### Requirement: Компиляция как критерий приёмки

Конвертация SHALL считаться завершённой, когда `mvn compile` завершается с кодом 0. Тесты на данном этапе не пишутся.

#### Scenario: Успешная компиляция

- **WHEN** `mvn compile` выполнен в корне проекта
- **THEN** exit code 0, `ConstructionBuilding.kt` скомпилирован без ошибок

### Requirement: Маркер обработанного файла

После успешной конвертации SHALL быть создан пустой файл-маркер `original/src/building/construction_building.done` рядом с C-исходником. Оригинальный C-код MAY оставаться неизменённым, кроме добавления маркера. Если маркер уже существует до начала работы, задача SHALL прерваться с сообщением.

#### Scenario: Маркер создан

- **WHEN** конвертация завершена и компиляция успешна
- **THEN** `original/src/building/construction_building.done` существует и пуст

#### Scenario: Маркер уже существует

- **WHEN** перед началом работы `original/src/building/construction_building.done` уже существует
- **THEN** задача прерывается с сообщением, файлы не изменяются