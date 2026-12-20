# Design

## Context

Модуль `original/src/building/building.c` (356 строк) + `building.h` (174 строки) — четвёртый модуль конвертации C → Kotlin после `animation`, `barracks`, `building_state`. Это базовый модуль: реестр всех зданий, на который опирается весь последующий game-код. Kotlin-файл `src/main/kotlin/com/bsl90/exp/julius/building/Building.kt` уже существует (462 строки) и помечен в KDoc как **заглушка**: `data class Building` (common-часть структуры) перенесён полностью, но три функции (`buildingGet`, `buildingCountActive`, `buildingModelGetLaborers`) возвращают zero-значения, а 16 функций C-модуля не перенесены вообще. По правилу 2 задачи (`buildinng_building.md`) файл-заглушка переписывается. Методология — скилл `convert-c-to-kotlin` (`.agents/skills/convert-c-to-kotlin/`): type-mapping, module-conventions, stubs-and-markers. Сборка — Maven (`pom.xml`), Kotlin JVM.

Уже перенесено и используется как есть: `BuildingState` enum + `buildingStateSaveToBuffer`/`buildingStateLoadFromBuffer` (`BuildingState.kt`), `Buffer` с `writeI32`/`readI32`/`skip` (`core/Buffer.kt`), `ResourceType` (`city/Resource.kt`), `mapGridOffset` (заглушка, `map/Grid.kt`), `buildingIsHouse` (уже есть в `Type.kt`), `BuildingType` enum (частичный — 31 константа из 115).

## Goals / Non-Goals

**Goals:**
- Семантически точный перенос всех 16 функций (15 публичных + static `building_delete`) и модульного состояния (`all_buildings`, `extra`) — включая странности оригинала, задокументированные в KDoc.
- Переписывание `Building.kt` с сохранением готового `data class Building`/`BuildingData` (common-часть уже верна — сверена сериализацией `building_state.c`).
- Заглушки для ~15 недостающих зависимостей с явной пометкой «заглушка» в KDoc.
- Компилируемый проект + маркер `building.done`.

**Non-Goals:**
- Тесты (достаточно успешной компиляции — явное требование задачи).
- Изменения C-кода в `original/` (кроме пустого файла-маркера).
- Полное наполнение enum `BuildingType` (только константы, которые использует `building.c`).
- Рефакторинг `BuildingState.kt`, `Type.kt` сверх переноса `buildingIsHouse` и добавления констант enum.
- Перенос вызывающего кода (десятки модулей, вызывающих `building_get`/`building_create`).

## Decisions

1. **Переписывание заглушки, а не верификация.** `Building.kt` помечен как заглушка → правило 2 задачи: переписать. `data class Building` и `BuildingData`/`DockData`/`MarketData`/`GranaryData`/`IndustryData`/`EntertainmentData`/`HouseData` сохраняются как есть (common-часть перенесена полностью и уже проверена сериализацией); добавляются модульное состояние и функции. Существующие `buildingCountActive`/`buildingModelGetLaborers` остаются заглушками (их реализует другой C-модуль — `building/count.c`), а `buildingGet` получает реальную реализацию через реестр.
   - Альтернатива: оставить заглушку и дописать функции рядом. Отклонена: KDoc-пометка «заглушка» относится ко всему файлу; правило задачи требует переписывания.
2. **Модульное состояние — два `private object`** (по conventions-скилла, прямое соответствие C-`static`):
   - `static building all_buildings[MAX_BUILDINGS]` → `private object BuildingList { val items = Array(MAX_BUILDINGS) { Building() } }` — массив ссылок на мутабельные `Building`; `buildingGet(id)` возвращает `items[id]` (аналог указателя `&all_buildings[id]`).
   - `static struct { ... } extra` → `private object BuildingExtraState { var highestIdInUse = 0; var highestIdEver = 0; var createdSequence = 0; var incorrectHouses = 0; var unfixableHouses = 0 }`.
   - Инициализация массива — zero-значения (как C-static); `id = i` присваивается только в `buildingClearAll` и `buildingLoadState`. Странность оригинала: `buildingCreate` **не присваивает `id`** — полагается на то, что `id` уже проставлен `clear_all`/загрузкой. Переносится как есть, с пометкой в KDoc.
   - Альтернатива: инициализировать `id = it` сразу. Отклонена: расхождение с C-нулевой инициализацией до `clear_all`.
3. **`memset` → сброс полей.** `Building` — data class с `var`-полями; аналог `memset(b, 0, sizeof(building))` — private-хелпер `resetBuilding(b)` (или inline-присваивание), сбрасывающий все поля к дефолтам; в `buildingDelete` — с сохранением `id`. `memset(&(b->data), 0, ...)` в `buildingCreate` → `b.data = BuildingData()`.
4. **Зернхранилище при создании.** `data.granary` в `BuildingData` — nullable (`val granary: GranaryData? = null`); `buildingCreate` для `BUILDING_GRANARY` создаёт `GranaryData` с `resourceStored[RESOURCE_NONE] = 2400` (аналог `resource_stored[RESOURCE_NONE] = 2400` после memset).
5. **`buildingIsHouse` переносится из `Type.kt` в `Building.kt`.** Функция объявлена в `building.h` (строка 156), а не в `type.h` — по правилу «один C-модуль — один файл» её место в `Building.kt`; `buildingIsFort` — рядом. Пакет тот же (`com.bsl90.exp.julius.building`), импорты не затрагиваются. House-диапазоны (10..29, 10..19, 20..23, 24..27, 28..29) сравниваются числово по `value` — установленная конвенция `buildingIsHouse` (C-алиасы `BUILDING_HOUSE_SMALL_TENT = BUILDING_HOUSE_VACANT_LOT = 10` в enum не дублируются).
   - Альтернатива: оставить в `Type.kt`. Отклонена: `Type.kt` — порт `type.h`, а `building_is_house` объявлен в `building.h`.
6. **Расширение `BuildingType`** недостающими константами, которые использует `building.c`: `FORT_LEGIONARIES` (40), `FORT_JAVELIN` (44), `FORT_MOUNTED` (45), `DISTRIBUTION_CENTER_UNUSED` (50), `GATEHOUSE` (58), `SENATE` (85), `WHEAT_FARM` (100), `VEGETABLE_FARM` (101), `FRUIT_FARM` (102), `OLIVE_FARM` (103), `VINES_FARM` (104), `PIG_FARM` (105). Формат — как у существующих entries (`NAME(value)` + KDoc с C-именем).
7. **Workshop-константы — `private const val` в `Building.kt`.** `workshop_type` определён в `game/resource.h` (модуль ещё не портирован) и используется только как значения union-алиаса `subtype.workshop_type` (0..5). Шесть `private const val WORKSHOP_*` с KDoc-отсылкой к `game/resource.h`; при порте `resource.h` будут вынесены в enum.
   - Альтернатива: enum `WorkshopType` в `city/Resource.kt` рядом с `ResourceType`. Отклонена: premature — один потребитель, поле union и так `Int`.
8. **Заглушки зависимостей** (новое — только заглушки, по правилу 4 задачи): `building/Properties.kt` (`buildingPropertiesForType` → data class `BuildingProperties(size, fireProof, imageGroup, imageOffset)`), `building/Storage.kt` (`buildingStorageDelete`), `city/Buildings.kt` (дополнение: `cityBuildingsRemoveSenate/RemoveDock/RemoveBarracks/RemoveDistributionCenter/RemoveHippodrome`, `cityBuildingsUnknownValue`), `city/Population.kt` (`cityPopulationRemoveHomeRemoved`), `city/Warning.kt` (`cityWarningShow` + константа `WARNING_DATA_LIMIT_REACHED`), `figure/FormationLegion.kt` (`formationLegionDeleteForFort`), `game/Undo.kt` (`gameUndoContainsBuilding`), `map/BuildingTiles.kt` (`mapBuildingTilesRemove`), `map/Desirability.kt` (`mapDesirabilityGetMax`), `map/Elevation.kt` (`mapElevationAt`), `map/Random.kt` (`mapRandomGet`), `map/Terrain.kt` (`mapTerrainIsAdjacentToWater`), `map/Tiles.kt` (`mapTilesUpdateAllWalls/UpdateAllAqueducts/UpdateAllRoads`), `map/RoutingTerrain.kt` (`mapRoutingUpdateLand`). Все — zero-возврат по конвенции `stubs-and-markers`, KDoc с словом «заглушка» и указанием C-файла. Существующие реализации не трогаются.
9. **Сохранение странностей оригинала** (пометки в KDoc):
   - `buildingCreate` не присваивает `id` (полагается на `clear_all`/загрузку);
   - `buildingMain` — guard ровно 9 итераций, fallback `all_buildings[0]`;
   - `buildingSaveState`/`buildingLoadState` — `buffer_skip(highest_id_ever, 4)` сразу после записи/чтения `highest_id_ever` (итого 8 байт на поле);
   - `buildingUpdateState` — promotion `CREATED → IN_USE` до ветки удаления; условие входа в ветку удаления `state != IN_USE || !house_size`;
   - `buildingClearRelatedData` — семь независимых `if` (не else-if);
   - `buildingUpdateDesirability` — elevation-ветвление `default: +18` (включая значения > 4);
   - `buildingClearAll` — обнуляет слоты от 0 (включая нулевой), остальные обходы — от 1.
   - Альтернатива: «починить» логику. Отклонена: принцип конвертации — семантическая точность, а не улучшение.
10. **Верификация — `mvn compile`.** Единственный критерий приёмки (требование 6 задачи). Тесты отложены до отдельного прохода.

## Risks / Trade-offs

- **Большое число новых заглушек (~14 файлов)** → каждая минимальна (zero-возврат + KDoc); риск разрастания — ограничивается правилом «не реализовывать чужие модули».
- **Расширение `BuildingType`** может конфликтовать с будущими портами `type.h` → константы добавляются в существующем формате entries с KDoc; будущий порт `type.h` лишь дополнит enum.
- **Перенос `buildingIsHouse` из `Type.kt`** — теоретически может сломать импорт из другого пакета → пакет тот же, публичная сигнатура не меняется; проверяется компиляцией.
- **`memset`-сброс data class вручную** — риск пропустить поле → хелпер пишется по списку полей `data class Building`; пропущенное поле всплывёт только в рантайме, но единственный критерий этапа — компиляция (принятый trade-off процесса конвертации).
- **Массив из 2000 `Building` при инициализации `private object`** — аллокация при первом обращении; в C это .bss. Принято: семантика важнее ленивости, `Building` — лёгкий data class.

## Workflow follow-up

После ревью: `openspec validate convert-building-building --strict`, затем архивация change (`openspec-archive-change`) — спека `building-core` уйдёт в `openspec/specs/`.