# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Уже есть (использовать как есть):**
- `building/Building.kt`: `buildingGet(id)`, `buildingCreate(type, x, y)`,
  `buildingTotalsAddCorruptedHouse(unfixable)`, поля `Building` (`houseIsMerged`,
  `subtypeHouseLevel`, `housePopulation`, `distanceFromEntry`, `size`,
  `houseSize`, `x`, `y`, `gridOffset`, `state`, `type`, `data.house: HouseData?`);
  `HouseData` — `inventory: IntArray(INVENTORY_MAX)`, `noSpaceToExpand`;
- `building/BuildingState.kt`: `BuildingState.IN_USE` / `RUBBLE` /
  `DELETED_BY_GAME`, `INVENTORY_MAX = 8`;
- `building/Type.kt`: `BuildingType.HOUSE_*` — все 20 типов домов
  (`HOUSE_VACANT_LOT(10)` … `HOUSE_LUXURY_PALACE(29)`), поле `value`;
- `map/BuildingTiles.kt`: `mapBuildingTilesAdd` / `mapBuildingTilesRemove`;
- `map/Grid.kt`: `mapGridOffset`, `mapGridOffsetToX/Y`, `GRID_SIZE = 162`,
  data class `GridAreaResult` (прецедент выходных параметров);
- `map/MapBuilding.kt`: `mapBuildingAt`; `map/MapImage.kt`: `mapImageSet`;
- `map/Random.kt`: `mapRandomGet`; `map/Terrain.kt`: `mapTerrainIs`,
  `TERRAIN_BUILDING` / `TERRAIN_NOT_CLEAR` / `TERRAIN_GARDEN`;
- `game/Undo.kt`: `gameUndoDisable`; `core/Image.kt`: `imageGroup`,
  `GROUP_BUILDING_HOUSE_*` (все 10 групп + `GROUP_BUILDING_HOUSE_VACANT_LOT`).

**Отсутствует (нужна заглушка):**
- `mapGridSize` — `map/grid.c:92` (`map/grid.h:48`): `void map_grid_size(int
  *width, int *height)` читает `map_data.width/height`. В `map/Grid.kt` такой
  функции нет (`map_data` ещё не портирован). Единственная отсутствующая
  зависимость `house.c`.

**Существующий `House.kt` — заглушка:** 10 функций с KDoc «заглушка» (перенесены
при порте `house_evolution.c`), все no-op / `0`. `buildingHouseChangeToVacantLot`
отсутствует. Файл переписывается целиком.

**Особенности C-модуля:**
- static-состояние `merge_data` (x, y, inventory[8], population) — буфер
  слияния, мутируется `prepare_for_merge` и читается expand-функциями;
- static-таблицы `HOUSE_TILE_OFFSETS[16]`, `HOUSE_IMAGE[20]`,
  `EXPAND_DIRECTION_DELTA[4]`;
- константы уровня дома `HOUSE_LARGE_INSULA = 10`, `HOUSE_LARGE_VILLA = 14`,
  `HOUSE_LARGE_PALACE = 18`, `HOUSE_MEDIUM_INSULA = 9` (enum `house_level`,
  `building/type.h:135–156`) — в `HousePopulation.kt` уже есть
  `private const val HOUSE_LARGE_INSULA = 10`, но он **приватный**;
- 8 static-хелперов: `create_vacant_lot`, `prepare_for_merge`, `merge`,
  `house_image_group`, `create_house_tile`, `split_size2`, `split_size3`, `split`.

## Goals / Non-Goals

**Goals:**
- Точный перенос семантики `house.c` в один Kotlin-файл: тот же порядок функций
  (C-порядок, public и private вперемешку), те же границы циклов, те же условия
  пропуска и побочные эффекты;
- Минимальная заглушка зависимости — `mapGridSize` в существующем `map/Grid.kt`
  (один C-модуль — один .kt-файл), каждая таска правит ровно один файл;
- Компилируемый проект и `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реальная реализация `mapGridSize` (появится с портом `map_data`);
- Перенос остальных функций `map/grid.c` (нужна только `map_grid_size`);
- Публичизация house_level-констант в `HousePopulation.kt`;
- Изменение вызывающего кода (`HouseEvolution.kt` уже зовёт эти функции).

## Decisions

### D1: `mapGridSize` — заглушка в `map/Grid.kt` с data class результата

Два выходных параметра C (`int *width, *height`) → data class `GridSizeResult(val
width: Int, val height: Int)` по правилу скилла «если выходных несколько — data
class результата»; прецедент в том же файле — `GridAreaResult` для
`map_grid_get_area`. Функция добавляется в существующий `map/Grid.kt` (модуль
`map/grid.c` уже частично портирован туда), а не в новый файл. Тело-заглушка:
`GridSizeResult(0, 0)` — то, что C вернул бы при нетронутых `map_data.width/height`
(нулевая инициализация static-структуры). KDoc: пометка **заглушка**, ссылка на
`map/grid.c:92` и последствие (обход карты в `buildingHouseCheckForCorruption`
не выполняется — см. Risks). Альтернатива — две функции `mapGridWidth()` /
`mapGridHeight()` (в C они существуют отдельно): отклонена, `house.c` зовёт
`map_grid_size`, а не их.

### D2: `merge_data` — приватный data class-holder

C-static-структура `merge_data` → приватный `data class MergeData` со всеми
полями `var` (`x`, `y`, `population`, `inventory: IntArray = IntArray(INVENTORY_MAX)`)
+ единственный экземпляр `private val mergeData = MergeData()` на уровне файла.
Один объект зеркалит одну C-структуру; поля мутируются на месте, как в C.
Альтернатива — четыре приватных top-level `var` (`mergeDataX`, `mergeDataY`, …):
отклонена как более рассыпчатая (легко потерять связь полей).

### D3: Статические таблицы — приватные `val` с data class-записями

- `HOUSE_TILE_OFFSETS` → `private val HOUSE_TILE_OFFSETS = intArrayOf(...)` —
  16 значений `OFFSET(x, y) = x + GRID_SIZE * y` (макрос раскрывается при
  переносе, `GRID_SIZE` уже есть в `map/Grid.kt`);
- `HOUSE_IMAGE[20]` → `private data class HouseImageEntry(val group: Int, val
  offset: Int, val numTypes: Int)` + `private val HOUSE_IMAGE = arrayOf(...)` —
  20 записей из C-таблицы;
- `EXPAND_DIRECTION_DELTA[4]` → `private data class ExpandDirectionDelta(val x:
  Int, val y: Int, val offset: Int)` + `private val EXPAND_DIRECTION_DELTA =
  arrayOf(...)` — 4 записи `{0,0,0}, {-1,-1,-GRID_SIZE-1}, {-1,0,-1}, {0,-1,-GRID_SIZE}`.

Имена таблиц — SCREAMING как в C (прецедент: `GRID_SIZE`, `TERRAIN_BUILDING`,
`GROUP_BUILDING_HOUSE_*`). Альтернатива — три параллельных массива на таблицу:
отклонена (рассинхронизация индексов).

### D4: house_level-константы — приватные `const val` в `House.kt`

`HOUSE_LARGE_INSULA = 10`, `HOUSE_LARGE_VILLA = 14`, `HOUSE_LARGE_PALACE = 18`,
`HOUSE_MEDIUM_INSULA = 9` объявляются как `private const val` в `House.kt`
(используются в expand-функциях: `subtype.house_level = HOUSE_LARGE_INSULA` и в
`split_size3`/devolve — `house_image_group(HOUSE_MEDIUM_INSULA)`). В
`HousePopulation.kt` уже есть `private const val HOUSE_LARGE_INSULA = 10`, но
приватный — импортировать нельзя. Альтернатива — сделать константы публичными в
`HousePopulation.kt`: отклонена, так как правилка чужого уже портированного
файла нарушает «каждая таска — один файл» и трогает модуль с маркером `.done`.
Дублирование значения (не имени-единства) записывается в KDoc.

### D5: Доступ к `data.house` — `!!`

В C `house->data.house.inventory[i]` — union-доступ без проверки. В Kotlin
`BuildingData.house: HouseData?` (nullable). Образец проекта — `HouseEvolution.kt`
и `HouseService.kt` (`house.data.house!!.inventory`): в `House.kt` после
проверки `houseSize != 0` (или для дома, который заведомо жилой по контексту
вызова) использовать `house.data.house!!.inventory`. Альтернатива — `?.let { }`:
отклонена как в HouseService.kt (многословность без выигрыша в семантике).

### D6: `subtype.house_level = type − BUILDING_HOUSE_VACANT_LOT`

→ `house.subtypeHouseLevel = house.type.value - BuildingType.HOUSE_VACANT_LOT.value`
(прецедент: `Building.kt:756` — `b.subtypeHouseLevel = type.value - 10`).
В `buildingHouseChangeToVacantLot` то же выражение даёт 0 — переносится как есть.

### D7: Порядок объявлений — C-порядок

Файл `House.kt` строится в порядке C-источника (правило скилла «в C-порядке»):
таблицы и `MergeData` → `buildingHouseChangeTo` → `createVacantLot` →
`buildingHouseChangeToVacantLot` → `prepareForMerge` → `merge` →
`buildingHouseMerge` → `buildingHouseCanExpand` → `houseImageGroup` →
`createHouseTile` → `splitSize2` → `splitSize3` → `split` → три expand → три
devolve → `buildingHouseCheckForCorruption`. Приватные хелперы — `private fun`
top-level (не члены класса): все C-функции — free functions с префиксом модуля.

### D8: `create_house_tile` — параметр `IntArray`

C-сигнатура `static void create_house_tile(building_type type, int x, int y,
int image_id, int population, const int *inventory)` →
`private fun createHouseTile(type: BuildingType, x: Int, y: Int, imageId: Int,
population: Int, inventory: IntArray)`: C-массив `const int *` → `IntArray`
(только чтение). Копирование в `house.data.house.inventory` — поэлементный цикл
`0 until INVENTORY_MAX`, как в C.

## Risks / Trade-offs

- [`mapGridSize` — заглушка `(0, 0)`] → обход карты в
  `buildingHouseCheckForCorruption` не выполнится: повреждённый дом сразу
  уйдёт в `RUBBLE` (`buildingTotalsAddCorruptedHouse(1)`). Принимается: та же
  категория ограничения, что и у других заглушек (`mapRandomGet`, `mapTerrainIs`);
  реальная реализация появится с портом `map_data`. Зафиксировать в KDoc
  заглушки и в KDoc `buildingHouseCheckForCorruption`.
- [`mapRandomGet` — заглушка `0`] → варианты изображений домов детерминированы
  (всегда первый вариант), `buildingHouseMerge` проходит проверку `& 7 >= 5`
  всегда (0 < 5). Принимается: поведение C-уровня восстановится при порте
  `map/random.c`.
- [`mergeData` — файловое мутабельное состояние] → состояние разделяется между
  вызовами, как static в C; `prepareForMerge` обязателен перед каждым чтением
  `mergeData` (в C так же). Зафиксировать в KDoc класса.
- [Дублирование house_level-констант (`House.kt` и `HousePopulation.kt`)] →
  риск расхождения при будущем рефакторинге. Принимается (D4); при публичизации
  в `HousePopulation.kt` дубликаты удаляются отдельным изменением.
- [`merge` (private) и `buildingHouseMerge` (public) — похожие имена] → не
  конфликт: private top-level виден только в файле; семантика разная (merge —
  физическое слияние после `prepareForMerge`, buildingHouseMerge — входная
  точка с проверками).

## Migration Plan

1. Предварительные проверки: маркер `house.done` отсутствует; `House.kt` —
   заглушка → стратегия «переписать».
2. Заглушка `mapGridSize` + `GridSizeResult` в `map/Grid.kt` (один файл).
3. Переписанный `House.kt` (один файл).
4. `mvn compile` до зелёной сборки; маркер `original/src/building/house.done`.
5. После выполнения — архивация change (`openspec archive`).

Откат: удалить `House.kt`-реализацию → вернуть заглушку из git, удалить
`mapGridSize` из `Grid.kt`, удалить маркер.

## Open Questions

Нет.