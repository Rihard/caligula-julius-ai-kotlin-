# Proposal

## Why

Начинается конвертация исходного кода игры Julius (C, папка `original/`) на Kotlin. Центральный модуль зданий — `original/src/building/building.c` (356 строк) + `building.h` (174 строки, структура `building` + 15 публичных функций) — должен жить в Kotlin-пакете `com.bsl90.exp.julius.building` как единый файл `Building.kt`. Kotlin-файл `Building.kt` уже существует, но помечен в KDoc как **заглушка** (перенесена common-часть структуры `building`, а функции модуля — `buildingGet`, `buildingCountActive`, `buildingModelGetLaborers` — возвращают zero-значения), поэтому характер задачи — «переписать заглушку полной реализацией» (правило 2 задачи). Маркер `original/src/building/building.done` отсутствует — модуль ещё не обработан (проверка правила 3 задачи пройдена).

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/building/Building.kt` (помечен как заглушка): сохранить существующий `data class Building` (common-часть уже перенесена полностью) и добавить модульное состояние (`all_buildings`, `extra`) и полную реализацию всех 16 функций C-модуля: `building_get`, `building_main`, `building_next`, `building_create`, `building_delete` (static), `building_clear_related_data`, `building_update_state`, `building_update_desirability`, `building_is_house`, `building_is_fort`, `building_get_highest_id`, `building_update_highest_id`, `building_totals_add_corrupted_house`, `building_clear_all`, `building_save_state`, `building_load_state`.
- Расширить enum `BuildingType` (`Type.kt`) недостающими константами, которые использует `building.c`: `SENATE` (85), `DISTRIBUTION_CENTER_UNUSED` (50), `FORT_LEGIONARIES` (40), `FORT_JAVELIN` (44), `FORT_MOUNTED` (45), `GATEHOUSE` (58), `WHEAT_FARM`…`PIG_FARM` (100–105). House-диапазон (10..29) сравнивается числово — по уже установленной конвенции `buildingIsHouse`.
- Перенести `buildingIsHouse` из `Type.kt` в `Building.kt` (функция объявлена в `building.h`, а не в `type.h` — место по правилу «один C-модуль — один файл»); `building_is_fort` — рядом.
- Создать заглушки недостающих зависимостей с явной пометкой «заглушка» в KDoc: `building_properties_for_type` (Properties.kt), `building_storage_delete` (Storage.kt), `city_buildings_remove_senate/remove_dock/remove_barracks/remove_distribution_center/remove_hippodrome` + `city_buildings_unknown_value` (дополнение существующего `city/Buildings.kt`), `city_population_remove_home_removed` (Population.kt), `city_warning_show` (Warning.kt), `formation_legion_delete_for_fort` (FormationLegion.kt), `game_undo_contains_building` (Undo.kt), `map_building_tiles_remove` (BuildingTiles.kt), `map_desirability_get_max` (Desirability.kt), `map_elevation_at` (Elevation.kt), `map_random_get` (Random.kt), `map_terrain_is_adjacent_to_water` (Terrain.kt), `map_tiles_update_all_walls/aqueducts/roads` (Tiles.kt), `map_routing_update_land` (RoutingTerrain.kt).
- Хорошая KDoc-документация каждой функции, класса и переменной.
- Проверка компиляции (`mvn compile`) как единственная проверка корректности — тесты на этом этапе не пишутся.
- Маркер обработки: пустой файл `original/src/building/building.done` рядом с C-исходником.

## Capabilities

### New Capabilities

- `building-core`: поведение центрального модуля зданий — реестр `all_buildings` и счётчики `extra`, получение здания по id и обход частей здания (`main`/`next`), создание здания (поиск свободного слота, инициализация полей, house_size/subtype/output-ресурс), удаление с очисткой связанных данных, поштучное обновление состояний (CREATED→IN_USE, удаление UNDO/RUBBLE/DELETED_BY_*) с пересчётами карты, желательность (desirability), предикаты типов, highest-id, счётчики повреждённых домов, полная очистка реестра и сохранение/загрузка состояния реестра.

### Modified Capabilities

<!-- Нет: `building-state-serialization` не меняется — building.c только вызывает
     buildingStateSaveToBuffer/buildingStateLoadFromBuffer, требования те же.
     `building-animation` и `building-barracks` не затрагиваются. -->

## Impact

- Код: `src/main/kotlin/com/bsl90/exp/julius/building/Building.kt` (переписывание заглушки), `Type.kt` (расширение enum + перенос `buildingIsHouse`), `city/Buildings.kt` (дополнение заглушками), ~13 новых файлов-заглушек в `building/`, `city/`, `figure/`, `game/`, `map/`.
- Оригинальный код: только новый пустой файл-маркер `original/src/building/building.done` (единственное изменение в `original/`).
- Зависимости: нет новых; сборка Maven (`pom.xml`), Kotlin. Уже перенесены: `BuildingState` enum + `buildingStateSaveToBuffer`/`buildingStateLoadFromBuffer` (`BuildingState.kt`), `Buffer` (`core/Buffer.kt`), `ResourceType` (`city/Resource.kt`), `mapGridOffset` (заглушка, `map/Grid.kt`).
- Вызывающий C-код (ещё не портирован): практически весь game-код — `building_get`/`building_create`/`building_update_state` вызываются из десятков модулей; это базовый модуль, на который опираются все последующие.
- Процесс: четвёртый модуль конвертации после `animation`, `barracks`, `building_state` (эталонные примеры — archived changes `convert-building-animation`, `convert-building-barracks`, `convert-building-building-state`).