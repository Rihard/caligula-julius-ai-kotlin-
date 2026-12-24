# Tasks

## 1. Подготовка и анализ

- [x] 1.1 Прочитать скилл `convert-c-to-kotlin` (SKILL.md + references: type-mapping, module-conventions, stubs-and-markers) и C-исходники `original/src/building/building.c` / `building.h` целиком; убедиться, что `original/src/building/building.done` **не существует** (правило 3 задачи — иначе прервать и сообщить) и что `Building.kt` помечен в KDoc как заглушка (проверка: `ls original/src/building/building.done` → no such file; KDoc `Building.kt` содержит «ЗАГЛУШКА»)

## 2. Типы и константы

- [x] 2.1 Расширить enum `BuildingType` в `Type.kt` константами, используемыми `building.c`: `FORT_LEGIONARIES` (40), `FORT_JAVELIN` (44), `FORT_MOUNTED` (45), `DISTRIBUTION_CENTER_UNUSED` (50), `GATEHOUSE` (58), `SENATE` (85), `WHEAT_FARM` (100), `VEGETABLE_FARM` (101), `FRUIT_FARM` (102), `OLIVE_FARM` (103), `VINES_FARM` (104), `PIG_FARM` (105) — в существующем формате entries с KDoc и C-именем (проверка: `grep` каждой константы в `Type.kt`; значения сверены с `original/src/building/type.h`)
- [x] 2.2 Перенести `buildingIsHouse` из `Type.kt` в `Building.kt` (объявлена в `building.h`); добавить рядом `buildingIsFort` (три форта: LEGIONARIES/JAVELIN/MOUNTED); house-диапазоны сравнивать числово по `value` (проверка: `buildingIsHouse` объявлена ровно один раз — в `Building.kt`; обе функции с KDoc и именем C-функции)

## 3. Заглушки зависимостей

- [x] 3.1 Создать заглушки в пакете `building/`: `Properties.kt` (`buildingPropertiesForType` → data class `BuildingProperties(size, fireProof, imageGroup, imageOffset)`, zero-возврат), `Storage.kt` (`buildingStorageDelete`) (проверка: файлы существуют, каждая функция с KDoc-пометкой «заглушка» и указанием C-файла)
- [x] 3.2 Дополнить `city/Buildings.kt` заглушками: `cityBuildingsRemoveSenate`, `cityBuildingsRemoveDock`, `cityBuildingsRemoveBarracks`, `cityBuildingsRemoveDistributionCenter`, `cityBuildingsRemoveHippodrome`, `cityBuildingsUnknownValue`; создать `city/Population.kt` (`cityPopulationRemoveHomeRemoved`), `city/Warning.kt` (`cityWarningShow` + константа `WARNING_DATA_LIMIT_REACHED`) (проверка: все шесть функций в `Buildings.kt` + два файла с KDoc-пометками «заглушка»)
- [x] 3.3 Создать заглушки `figure/FormationLegion.kt` (`formationLegionDeleteForFort`), `game/Undo.kt` (`gameUndoContainsBuilding`), `map/BuildingTiles.kt` (`mapBuildingTilesRemove`), `map/Desirability.kt` (`mapDesirabilityGetMax`), `map/Elevation.kt` (`mapElevationAt`), `map/Random.kt` (`mapRandomGet`), `map/Terrain.kt` (`mapTerrainIsAdjacentToWater`), `map/Tiles.kt` (`mapTilesUpdateAllWalls`, `mapTilesUpdateAllAqueducts`, `mapTilesUpdateAllRoads`), `map/RoutingTerrain.kt` (`mapRoutingUpdateLand`) (проверка: девять файлов существуют, каждая функция zero-возврат с KDoc-пометкой «заглушка» и C-файлом)

## 4. Перенос модуля building.c → Building.kt

- [x] 4.1 Переписать `Building.kt`: сохранить существующие `data class Building`/`BuildingData`/ветки union-данных; добавить модульное состояние — `private object BuildingList` (массив `MAX_BUILDINGS = 2000` зданий, zero-инициализация) и `private object BuildingExtraState` (пять счётчиков); константы `MAX_BUILDINGS` и шесть `private const val WORKSHOP_*` (из `game/resource.h`, с KDoc-отсылкой) (проверка: состояние — `private object` в том же файле; `data class Building` не изменён по полям)
- [x] 4.2 Перенести функции доступа и создания: `buildingGet` (реестр по индексу, без проверок), `buildingMain` (guard 9, fallback `items[0]`), `buildingNext`, `buildingCreate` (поиск слота от 1: UNUSED + не в undo; warning при лимите; memset data; инициализация полей; house_size по числовым диапазонам; subtype.house_level; switch output_resource_id + workshop_type; гранари 2400; grid_offset; random-задержки `& 0x7f` / `& 6`; fire_proof; вода); private-хелпер `buildingDelete` (clear_related_data + сброс полей с сохранением id) и `buildingClearRelatedData` (семь независимых if) (проверка: каждый блок C имеет соответствующий блок Kotlin; странности — «id не присваивается», «guard 9» — задокументированы в KDoc)
- [x] 4.3 Перенести обновления: `buildingUpdateState` (promotion CREATED→IN_USE; ветка удаления UNDO/DELETED_BY_PLAYER с флагами wall/road/aqueduct/land + `mapBuildingTilesRemove`; RUBBLE с удалением дома из населения; DELETED_BY_GAME; отработка флагов после цикла), `buildingUpdateDesirability` (только IN_USE; max + вода +10 + elevation-ветвление с default +18) (проверка: порядок проверок и операнды сверены с C построчно; ветки задокументированы)
- [x] 4.4 Перенести счётчики и очистку: `buildingGetHighestId`, `buildingUpdateHighestId` (максимальный занятый слот; highest_id_ever только при превышении), `buildingTotalsAddCorruptedHouse` (unfixable-ветка), `buildingClearAll` (слоты от 0, id = i, сброс пяти счётчиков) (проверка: блоки сверены с C; границы циклов 0/1 совпадают)
- [x] 4.5 Перенести сериализацию реестра: `buildingSaveState` (2000 × `buildingStateSaveToBuffer`; затем highest_id, highest_id_ever + `skip(4)`, sequence, incorrect_houses, unfixable_houses) и `buildingLoadState` (зеркально; `id = i` после загрузки каждого здания) (проверка: порядок буферных операций сверен с C, включая skip-4 странность, задокументированную в KDoc)

## 5. Документация и компиляция

- [x] 5.1 Проверить KDoc каждой функции, класса и переменной в `Building.kt` и созданных заглушках: описание, `@param`/`@return`, имя C-функции; пометка «заглушка» у всех заглушек (проверка: ни одной публичной сущности без KDoc)
- [x] 5.2 Собрать проект: `mvn compile` из корня репозитория; исправить ошибки компиляции до кода выхода 0 (проверка: `mvn compile` → BUILD SUCCESS)

## 6. Маркер обработки

- [x] 6.1 Создать пустой файл `original/src/building/building.done` (проверка: `ls -la original/src/building/building.done` — файл существует, размер 0); убедиться, что в `original/` больше ничего не изменено (`git status` показывает только новый маркер и Kotlin-файлы)

## Workflow follow-up

- После ревью: `openspec validate convert-building-building --strict`, затем архивация change (`openspec-archive-change`) — спека `building-core` уйдёт в `openspec/specs/`.