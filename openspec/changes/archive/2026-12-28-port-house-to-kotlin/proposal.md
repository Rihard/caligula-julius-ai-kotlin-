# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `building/house.c` (+ `house.h`) — ядро жизни домов: смена типа
дома, слияние 4 одинаковых домов в один, проверка места для расширения,
расширение medium-уровней до large-уровней (insula/villa/palace), деградация
large-уровней с разбиением на части и поиск повреждённого `grid_offset` дома по
карте. Это логическое продолжение перенесённых `building/house_evolution.c` и
`building/house_population.c`: `HouseEvolution.kt` уже вызывает все функции
модуля, но пока с no-op-заглушками. Kotlin-файл `House.kt` существует, но целиком
состояет из заглушек (10 функций, перенесённых при порте `house_evolution.c`;
`building_house_change_to_vacant_lot` отсутствует вовсе). Маркера
`house.done` в `original/src/building/` нет.

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/building/House.kt` (сейчас
  заглушка): полный порт `house.c` + `house.h` в одном файле — 11 публичных
  функций (`buildingHouseChangeTo`, `buildingHouseChangeToVacantLot`,
  `buildingHouseMerge`, `buildingHouseCanExpand`,
  `buildingHouseExpandToLargeInsula/Villa/Palace`,
  `buildingHouseDevolveFromLargeInsula/Villa/Palace`,
  `buildingHouseCheckForCorruption`), 8 приватных хелперов
  (`createVacantLot`, `prepareForMerge`, `merge`, `houseImageGroup`,
  `createHouseTile`, `splitSize2`, `splitSize3`, `split`), статические таблицы
  (`HOUSE_TILE_OFFSETS`, `HOUSE_IMAGE`, `EXPAND_DIRECTION_DELTA`) и
  файловое состояние `merge_data` — с KDoc-документацией каждой функции,
  таблицы и переменной.
- Заглушка недостающей зависимости (по одному файлу на C-модуль, с явной пометкой
  «заглушка» в KDoc):
  - `map/Grid.kt` (существующий файл) — добавить `mapGridSize(): GridSizeResult`
    (`map/grid.c:92`, объявление `map/grid.h:48`) и data class `GridSizeResult`
    для двух выходных параметров (`int *width, *height`). Единственная зависимость
    `house.c`, которой нет в Kotlin-реализации. Заглушка возвращает
    `GridSizeResult(0, 0)` — значения `map_data.width/height` в нетронуттом
    состоянии (`map_data` ещё не портирован).
- Маркер `original/src/building/house.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `building-house`: поведение модуля домов — смена типа дома с пересчётом
  изображения и тайлов карты (`building_house_change_to`), перевод в пустой
  участок (`building_house_change_to_vacant_lot`), слияние 4 одинаковых домов
  (`building_house_merge`), проверка места для расширения по 4 направлениям
  (`building_house_can_expand`), расширение medium-уровней до large
  (`building_house_expand_to_large_*`), деградация large-уровней с разбиением
  на части (`building_house_devolve_from_large_*`) и восстановление/обнуление
  повреждённого `grid_offset` дома (`building_house_check_for_corruption`).

### Modified Capabilities

Нет. `building-house-evolution`, `building-house-population` и остальные
существующие спеки описывают поведение своих модулей; `House.kt` и `Grid.kt`
меняются на уровне реализации (заглушки → реализация / новая функция-заглушка),
требования существующих спецификаций не меняются.

## Impact

- **Новые файлы:** `original/src/building/house.done`.
- **Изменяемые файлы:** `src/main/kotlin/com/bsl90/exp/julius/building/House.kt`
  (переписывается с заглушки), `src/main/kotlin/com/bsl90/exp/julius/map/Grid.kt`
  (добавляется `mapGridSize` + `GridSizeResult`).
- **Зависимости, уже доступные:** `buildingGet`, `buildingCreate`,
  `buildingTotalsAddCorruptedHouse` (`building/Building.kt`);
  `mapBuildingTilesAdd`/`mapBuildingTilesRemove` (`map/BuildingTiles.kt`);
  `mapGridOffset`, `mapGridOffsetToX/Y`, `GRID_SIZE` (`map/Grid.kt`);
  `mapBuildingAt` (`map/MapBuilding.kt`); `mapImageSet` (`map/MapImage.kt`);
  `mapRandomGet` (`map/Random.kt`); `mapTerrainIs`, `TERRAIN_BUILDING`,
  `TERRAIN_NOT_CLEAR`, `TERRAIN_GARDEN` (`map/Terrain.kt`); `gameUndoDisable`
  (`game/Undo.kt`); `imageGroup`, `GROUP_BUILDING_HOUSE_*` (10 групп,
  `core/Image.kt`); `BuildingType.HOUSE_*` (20 типов, `building/Type.kt`);
  `BuildingState.IN_USE`/`RUBBLE`/`DELETED_BY_GAME`, `INVENTORY_MAX`
  (`building/BuildingState.kt`); поля `Building` (`houseIsMerged`,
  `subtypeHouseLevel`, `housePopulation`, `distanceFromEntry`, `size`,
  `houseSize`, `x`, `y`, `gridOffset`, `state`, `type`) и `HouseData`
  (`inventory`, `noSpaceToExpand`).
- **Тесты:** не пишутся; критерий приёмки — успешная компиляция (`mvn compile`
  или эквивалент).
- **Ограничение:** оригинальный C-код не модифицируется, кроме создания
  `.done`-маркера.