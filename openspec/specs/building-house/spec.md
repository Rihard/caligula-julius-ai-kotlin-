# building-house Specification

## Purpose

Порт модуля `building/house.c` (+ `house.h`) на Kotlin: ядро жизни домов —
смена типа дома с пересчётом изображения и тайлов карты, перевод дома в пустой
участок, слияние 4 одинаковых домов в один, проверка места для расширения по
4 направлениям, расширение medium-уровней до large-уровней (insula/villa/palace),
деградация large-уровней с разбиением на части и восстановление повреждённого
`grid_offset` дома по всей карте.

## Requirements

### Requirement: Смена типа дома

`buildingHouseChangeTo(house, type)` SHALL установить `house.type = type`,
пересчитать `subtypeHouseLevel = type − HOUSE_VACANT_LOT`, вычислить `image_id`
по таблице `HOUSE_IMAGE` уровня и перерисовать тайлы дома через
`mapBuildingTilesAdd(house.id, house.x, house.y, house.size, imageId, TERRAIN_BUILDING)`.

#### Scenario: Неслитый дом

- **WHEN** `house.houseIsMerged == 0`
- **THEN** `imageId = imageGroup(HOUSE_IMAGE[level].group) + HOUSE_IMAGE[level].offset + (mapRandomGet(house.gridOffset) & (HOUSE_IMAGE[level].numTypes − 1))`

#### Scenario: Слитый дом

- **WHEN** `house.houseIsMerged != 0`
- **THEN** `imageId = imageGroup(HOUSE_IMAGE[level].group) + 4`, плюс 1 если `HOUSE_IMAGE[level].offset != 0`

### Requirement: Перевод дома в пустой участок

`buildingHouseChangeToVacantLot(house)` SHALL установить `type = HOUSE_VACANT_LOT`,
`subtypeHouseLevel = 0` и `imageId = imageGroup(GROUP_BUILDING_HOUSE_VACANT_LOT)`,
после чего перерисовать тайлы в зависимости от признака слияния.

#### Scenario: Слитый дом

- **WHEN** `house.houseIsMerged != 0`
- **THEN** тайлы удалены (`mapBuildingTilesRemove`), `houseIsMerged = 0`,
  `size = houseSize = 1`, добавлен один тайл 1×1, и созданы три новых пустых
  участка (`createVacantLot`) в точках `(x+1, y)`, `(x, y+1)`, `(x+1, y+1)`

#### Scenario: Неслитый дом

- **WHEN** `house.houseIsMerged == 0`
- **THEN** изображение ячейки заменено через `mapImageSet(house.gridOffset, imageId)`

### Requirement: Слияние 4 одинаковых домов

`buildingHouseMerge(house)` SHALL выполнить слияние, если дом не слит, случайная
проверка пройдена и все 4 тайла вокруг дома пригодны; иначе — ничего не менять.

#### Scenario: Дом уже слит

- **WHEN** `house.houseIsMerged != 0`
- **THEN** функция возвращает управление без изменений

#### Scenario: Случайная проверка не пройдена

- **WHEN** `(mapRandomGet(house.gridOffset) & 7) >= 5`
- **THEN** функция возвращает управление без изменений

#### Scenario: Недостаточно пригодных тайлов

- **WHEN** среди 4 тайлов `HOUSE_TILE_OFFSETS[0..3]` меньше 4 пригодных
  (свой дом либо чужой дом в состоянии `IN_USE` с `houseSize != 0`, тем же
  `subtypeHouseLevel` и без слияния)
- **THEN** функция возвращает управление без изменений

#### Scenario: Слияние выполнено

- **WHEN** пригодных тайлов ровно 4
- **THEN** вызван `gameUndoDisable()`, `mergeData` установлен в `(house.x, house.y)`
  (дельта `EXPAND_DIRECTION_DELTA[0]` = 0,0), и выполнен `merge(house)`:
  `prepareForMerge(house.id, 4)`, `size = houseSize = 2`, накопление населения и
  инвентаря из `mergeData`, `imageId = imageGroup(HOUSE_IMAGE[level].group) + 4`
  (+1 если offset != 0), удаление старых тайлов, перемещение дома в
  `mergeData.x/y`, `houseIsMerged = 1`, добавление тайлов 2×2

### Requirement: Накопление данных слияния

Приватный `prepareForMerge(buildingId, numTiles)` SHALL обнулить `mergeData.inventory`
и `mergeData.population`, затем для каждого тайла `HOUSE_TILE_OFFSETS[0..numTiles−1]`
вокруг `mergeData.x/y` накопить население и инвентарь чужих домов
(`id != buildingId`, `houseSize != 0`, тайл в состоянии `TERRAIN_BUILDING`),
обнулить их `housePopulation` и перевести в состояние `DELETED_BY_GAME`.

#### Scenario: Соседский дом поглощён

- **WHEN** тайл занят чужим домом с `houseSize != 0`
- **THEN** его `housePopulation` и `data.house.inventory` добавлены к `mergeData`,
  `housePopulation` дома обнулён, `state = DELETED_BY_GAME`

#### Scenario: Тайл пуст или это свой дом

- **WHEN** тайл не `TERRAIN_BUILDING` либо принадлежит дому `buildingId`
- **THEN** тайл пропущен без накопления

### Requirement: Проверка места для расширения

`buildingHouseCanExpand(house, numTiles)` SHALL проверить 4 направления
(`EXPAND_DIRECTION_DELTA`) в три прохода по возрастанию допустимости тайлов и
вернуть 1 при первом направлении, где все `numTiles` тайлов пригодны; иначе
установить `noSpaceToExpand = 1` и вернуть 0.

#### Scenario: Первый проход — только дома

- **WHEN** в каком-то направлении все `numTiles` тайлов — свой дом либо чужой дом
  в `IN_USE` с `houseSize != 0` и `subtypeHouseLevel <= house.subtypeHouseLevel`
- **THEN** `mergeData.x/y` установлены для этого направления, возвращено 1

#### Scenario: Второй проход — дома и пустая местность

- **WHEN** первый проход не дал результата и в каком-то направлении Suitable
  тайлами считаются также все тайлы не `TERRAIN_NOT_CLEAR`
- **THEN** `mergeData.x/y` установлены для этого направления, возвращено 1

#### Scenario: Третий проход — дома, пустая местность и сады

- **WHEN** первые два прохода не дали результата и Suitable тайлами считаются
  также тайлы `TERRAIN_GARDEN`
- **THEN** `mergeData.x/y` установлены для этого направления, возвращено 1

#### Scenario: Места нет ни в одном направлении

- **WHEN** все 4 направления во всех трёх проходах дают меньше `numTiles` Suitable тайлов
- **THEN** `house.data.house.noSpaceToExpand = 1`, возвращено 0

### Requirement: Расширение до large-insula

`buildingHouseExpandToLargeInsula(house)` SHALL вызвать `split(house, 4)` и
`prepareForMerge(house.id, 4)`, установить `type = HOUSE_LARGE_INSULA`,
`subtypeHouseLevel = HOUSE_LARGE_INSULA` (10), `size = houseSize = 2`, накопить
население и инвентарь из `mergeData`, переместить дом в `mergeData.x/y` и
перерисовать тайлы 2×2 с `imageId = houseImageGroup(level) + (mapRandomGet(gridOffset) & 1)`.

#### Scenario: Соседние дома разбиты перед слиянием

- **WHEN** вокруг `mergeData.x/y` есть чужие дома (`houseSize != 0`)
- **THEN** `split` разбил их: слитый или `houseSize == 2` → `splitSize2`,
  `houseSize == 3` → `splitSize3`

### Requirement: Расширение до large-villa

`buildingHouseExpandToLargeVilla(house)` SHALL вызвать `split(house, 9)` и
`prepareForMerge(house.id, 9)`, установить `type = HOUSE_LARGE_VILLA`,
`subtypeHouseLevel = HOUSE_LARGE_VILLA` (14), `size = houseSize = 3`, накопить
население и инвентарь из `mergeData`, переместить дом в `mergeData.x/y` и
перерисовать тайлы 3×3 с `imageId = houseImageGroup(level)` (без случайной добавки).

#### Scenario: Расширение выполнено

- **WHEN** функция вызвана после успешного `buildingHouseCanExpand(house, 9)`
- **THEN** тип, уровень, размер и тайлы дома соответствуют large-villa, а
  население и инвентарь соседей поглощены через `prepareForMerge`

### Requirement: Расширение до large-palace

`buildingHouseExpandToLargePalace(house)` SHALL вызвать `split(house, 16)` и
`prepareForMerge(house.id, 16)`, установить `type = HOUSE_LARGE_PALACE`,
`subtypeHouseLevel = HOUSE_LARGE_PALACE` (18), `size = houseSize = 4`, накопить
население и инвентарь из `mergeData`, переместить дом в `mergeData.x/y` и
перерисовать тайлы 4×4 с `imageId = houseImageGroup(level)` (без случайной добавки).

#### Scenario: Расширение выполнено

- **WHEN** функция вызвана после успешного `buildingHouseCanExpand(house, 16)`
- **THEN** тип, уровень, размер и тайлы дома соответствуют large-palace, а
  население и инвентарь соседей поглощены через `prepareForMerge`

### Requirement: Деградация large-insula

`buildingHouseDevolveFromLargeInsula(house)` SHALL вызвать
`splitSize2(house, HOUSE_MEDIUM_INSULA)`: разделить инвентарь и население на 4
(остаток — основному дому), удалить тайлы 2×2, сделать основной дом
medium-insula (`size = houseSize = 1`, `houseIsMerged = 0`) и создать три новых
дома medium-insula в точках `(x+1, y)`, `(x, y+1)`, `(x+1, y+1)`.

#### Scenario: Разбиение выполнено

- **WHEN** функция вызвана при деградации large-insula
- **THEN** основной дом и 3 новых дома medium-insula созданы, население и
  инвентарь распределены по 4 частям с остатком основному дому

### Requirement: Деградация large-villa

`buildingHouseDevolveFromLargeVilla(house)` SHALL разделить инвентарь и население
на 6 (остаток — основному дому), удалить тайлы 3×3, сделать основной дом
medium-villa (`size = houseSize = 2`, `houseIsMerged = 0`) и создать пять новых
домов medium-insula в точках `(x+2, y)`, `(x+2, y+1)`, `(x, y+2)`, `(x+1, y+2)`,
`(x+2, y+2)`.

#### Scenario: Разбиение выполнено

- **WHEN** функция вызвана при деградации large-villa
- **THEN** основной дом medium-villa и 5 новых домов medium-insula созданы,
  население и инвентарь распределены по 6 частям с остатком основному дому

### Requirement: Деградация large-palace

`buildingHouseDevolveFromLargePalace(house)` SHALL разделить инвентарь и население
на 8 (остаток — основному дому), удалить тайлы 4×4, сделать основной дом
medium-palace (`size = houseSize = 3`, `houseIsMerged = 0`) и создать семь новых
домов medium-insula в точках `(x+3, y)`, `(x+3, y+1)`, `(x+3, y+2)`, `(x, y+3)`,
`(x+1, y+3)`, `(x+2, y+3)`, `(x+3, y+3)`.

#### Scenario: Разбиение выполнено

- **WHEN** функция вызвана при деградации large-palace
- **THEN** основной дом medium-palace и 7 новых домов medium-insula созданы,
  население и инвентарь распределены по 8 частям с остатком основному дому

### Requirement: Проверка повреждённого дома

`buildingHouseCheckForCorruption(house)` SHALL сбросить `noSpaceToExpand = 0` и,
если `gridOffset != mapGridOffset(house.x, house.y)` или
`mapBuildingAt(house.gridOffset) != house.id`, найти дом по всей карте
(`mapGridSize`) и восстановить координаты либо обнулить его.

#### Scenario: Дом согласован

- **WHEN** `gridOffset` совпадает с вычисленным и `mapBuildingAt(gridOffset) == house.id`
- **THEN** функция возвращает управление (изменён только `noSpaceToExpand = 0`)

#### Scenario: Дом найден на карте

- **WHEN** обход всей карты нашёл ячейку с `mapBuildingAt(gridOffset) == house.id`
- **THEN** `house.gridOffset/x/y` восстановлены по найденной ячейке,
  `buildingTotalsAddCorruptedHouse(0)` вызван

#### Scenario: Дом не найден

- **WHEN** обход всей карты не нашёл ячейку с домом
- **THEN** `buildingTotalsAddCorruptedHouse(1)` вызван, `house.state = RUBBLE`