# porting-031-city-buildings Specification

## Purpose

Порт модуля `city/buildings.c` (+ `city/buildings.h`) на Kotlin: реестр
уникальных городских зданий — регистрация и снятие сената, казарм,
распределительного центра, ипподрома и дока, идентификаторы казарм и
торгового центра, счётчики триумфальных арок, работающих причалов и доков,
флаг работающего миссионерского поста и координаты центра туземного собрания
— всё поверх состояния `city_data.building`.

## Requirements

### Requirement: Регистрация сената

Модуль SHALL вести состояние сената города в `city_data.building`:
`cityBuildingsHasSenate()` возвращает `senatePlaced`;
`cityBuildingsAddSenate(senate)` выставляет `senatePlaced = 1` и, если
`senateGridOffset` ещё не заполнен (равен 0), записывает `id`, `x`, `y` и
`gridOffset` сената; `cityBuildingsRemoveSenate(senate)` очищает
`senateGridOffset`, `senateX`, `senateY` и `senatePlaced`, только если
`senate.gridOffset` совпадает с сохранённым `senateGridOffset`.

#### Scenario: Добавление сената

- **WHEN** вызван `cityBuildingsAddSenate(senate)` при
  `senateGridOffset == 0`
- **THEN** `senatePlaced = 1`, а `senateBuildingId`, `senateX`, `senateY`,
  `senateGridOffset` записаны из полей здания `senate`

#### Scenario: Повторное добавление при заполненном offset

- **WHEN** вызван `cityBuildingsAddSenate(senate)` при ненулевом
  `senateGridOffset`
- **THEN** `senatePlaced` выставлен в 1, но координаты и id сената не
  перезаписаны

#### Scenario: Снятие совпадающего сената

- **WHEN** вызван `cityBuildingsRemoveSenate(senate)` и
  `senate.gridOffset == senateGridOffset`
- **THEN** `senateGridOffset`, `senateX`, `senateY` обнулены, `senatePlaced = 0`

#### Scenario: Снятие чужого сената

- **WHEN** вызван `cityBuildingsRemoveSenate(senate)` и
  `senate.gridOffset != senateGridOffset`
- **THEN** состояние сената не изменено

### Requirement: Регистрация казарм и идентификатор казарм

Модуль SHALL вести состояние казарм города в `city_data.building`:
`cityBuildingsAddBarracks(barracks)` записывает `id`, `x`, `y` и `gridOffset`
казармы под guard по `barracksGridOffset`; `cityBuildingsRemoveBarracks(barracks)`
очищает состояние при совпадении `gridOffset`; `cityBuildingsGetBarracks()` /
`cityBuildingsSetBarracks(buildingId)` читают и пишут `barracksBuildingId`.

#### Scenario: Добавление казарм

- **WHEN** вызван `cityBuildingsAddBarracks(barracks)` при
  `barracksGridOffset == 0`
- **THEN** `barracksBuildingId`, `barracksX`, `barracksY`, `barracksGridOffset`
  записаны из полей здания `barracks`; `barracksPlaced` не изменён
  (особенность оригинала: флаг выставляет внешний код)

#### Scenario: Снятие казарм

- **WHEN** вызван `cityBuildingsRemoveBarracks(barracks)` и
  `barracks.gridOffset == barracksGridOffset`
- **THEN** `barracksGridOffset`, `barracksX`, `barracksY` обнулены,
  `barracksPlaced = 0`

#### Scenario: Чтение и запись идентификатора

- **WHEN** вызван `cityBuildingsSetBarracks(id)`, затем
  `cityBuildingsGetBarracks()`
- **THEN** возвращено значение `id` (записанное в `barracksBuildingId`)

### Requirement: Регистрация распределительного центра

Модуль SHALL вести состояние распределительного центра в
`city_data.building`: `cityBuildingsHasDistributionCenter()` возвращает
`distributionCenterPlaced`; `cityBuildingsAddDistributionCenter(center)`
выставляет флаг и координаты центра под guard по
`distributionCenterGridOffset`; `cityBuildingsRemoveDistributionCenter(center)`
очищает состояние при совпадении `gridOffset`.

#### Scenario: Добавление центра

- **WHEN** вызван `cityBuildingsAddDistributionCenter(center)` при
  `distributionCenterGridOffset == 0`
- **THEN** `distributionCenterPlaced = 1`, координаты и id центра записаны

#### Scenario: Снятие центра

- **WHEN** вызван `cityBuildingsRemoveDistributionCenter(center)` и
  `center.gridOffset == distributionCenterGridOffset`
- **THEN** `distributionCenterGridOffset`, `distributionCenterX`,
  `distributionCenterY` обнулены, `distributionCenterPlaced = 0`

### Requirement: Идентификатор торгового центра

Модуль SHALL хранить идентификатор торгового центра города:
`cityBuildingsGetTradeCenter()` возвращает `tradeCenterBuildingId`;
`cityBuildingsSetTradeCenter(buildingId)` записывает `tradeCenterBuildingId`.

#### Scenario: Запись и чтение торгового центра

- **WHEN** вызван `cityBuildingsSetTradeCenter(id)`, затем
  `cityBuildingsGetTradeCenter()`
- **THEN** возвращено значение `id`

### Requirement: Регистрация ипподрома

Модуль SHALL вести флаг ипподрома: `cityBuildingsHasHippodrome()` возвращает
`hippodromePlaced`; `cityBuildingsAddHippodrome()` выставляет
`hippodromePlaced = 1`; `cityBuildingsRemoveHippodrome()` обнуляет
`hippodromePlaced`.

#### Scenario: Добавление и снятие ипподрома

- **WHEN** вызван `cityBuildingsAddHippodrome()`, затем
  `cityBuildingsHasHippodrome()`, затем `cityBuildingsRemoveHippodrome()`
- **THEN** после добавления флаг истиннен (ненулевой), после снятия — нулевой

### Requirement: Счётчики триумфальных арок

Модуль SHALL вести счётчики триумфальных арок:
`cityBuildingsTriumphalArchAvailable()` возвращает 1, если
`triumphalArchesAvailable > triumphalArchesPlaced`, иначе 0;
`cityBuildingsEarnTriumphalArch()` увеличивает `triumphalArchesAvailable` на 1;
`cityBuildingsBuildTriumphalArch()` увеличивает `triumphalArchesPlaced` на 1.

#### Scenario: Арка заработана, но не построена

- **WHEN** `triumphalArchesAvailable = 1`, `triumphalArchesPlaced = 0`
- **THEN** `cityBuildingsTriumphalArchAvailable()` возвращает 1

#### Scenario: Все арки построены

- **WHEN** `triumphalArchesAvailable = 1`, `triumphalArchesPlaced = 1`
- **THEN** `cityBuildingsTriumphalArchAvailable()` возвращает 0

#### Scenario: Заработок и постройка

- **WHEN** вызваны `cityBuildingsEarnTriumphalArch()`, затем
  `cityBuildingsBuildTriumphalArch()`
- **THEN** `triumphalArchesAvailable` увеличен на 1, `triumphalArchesPlaced`
  увеличен на 1

### Requirement: Счётчик работающих доков

Модуль SHALL вести счётчик работающих доков `workingDocks`:
`cityBuildingsAddDock()` увеличивает `workingDocks` на 1;
`cityBuildingsRemoveDock()` уменьшает `workingDocks` на 1.

#### Scenario: Добавление и удаление дока

- **WHEN** вызван `cityBuildingsAddDock()`, затем
  `cityBuildingsRemoveDock()`
- **THEN** `workingDocks` увеличен на 1, затем уменьшен на 1 (возврат к
  исходному значению)

### Requirement: Счётчики работающих причалов и доков

Модуль SHALL вести счётчики причалов и доков в `city_data.building`:
`cityBuildingsResetDockWharfCounters()` обнуляет `workingWharfs`,
`shipyardBoatsRequested`, `workingDocks` и ячейки `workingDockIds`;
`cityBuildingsAddWorkingWharf(needsFishingBoat)` /
`cityBuildingsAddWorkingDock(buildingId)` учитывают работающие причал и док;
`cityBuildingsWorkingWharfs()` / `cityBuildingsShipyardBoatsRequested()` /
`cityBuildingsHasWorkingDock()` / `cityBuildingsGetWorkingDock(index)` читают
счётчики.

#### Scenario: Сброс счётчиков

- **WHEN** вызван `cityBuildingsResetDockWharfCounters()`
- **THEN** `workingWharfs = 0`, `shipyardBoatsRequested = 0`,
  `workingDocks = 0`, `workingDockIds[0..7] = 0` (особенность оригинала:
  обнуляются 8 ячеек из 10 — сохраняется)

#### Scenario: Работающий причал с лодкой верфи

- **WHEN** вызван `cityBuildingsAddWorkingWharf(1)`
- **THEN** `workingWharfs` увеличен на 1 и `shipyardBoatsRequested` увеличен
  на 1

#### Scenario: Работающий причал без лодки верфи

- **WHEN** вызван `cityBuildingsAddWorkingWharf(0)`
- **THEN** увеличен только `workingWharfs`

#### Scenario: Запись id дока в пределах массива

- **WHEN** вызван `cityBuildingsAddWorkingDock(id)` при `workingDocks < 10`
- **THEN** `workingDockIds[workingDocks] = id`, `workingDocks` увеличен на 1

#### Scenario: Переполнение массива доков

- **WHEN** вызван `cityBuildingsAddWorkingDock(id)` при `workingDocks >= 10`
- **THEN** запись в массив пропущена, но `workingDocks` увеличен на 1

#### Scenario: Наличие работающего дока

- **WHEN** `workingDocks > 0`
- **THEN** `cityBuildingsHasWorkingDock()` возвращает 1, иначе 0

### Requirement: Координаты центра туземного собрания

Модуль SHALL хранить координаты центра туземного собрания
`mainNativeMeeting`: `cityBuildingsMainNativeMeetingCenter(dst)` записывает
`mainNativeMeeting.x` и `mainNativeMeeting.y` в переданную точку `dst`
(C-прототип — два выходных параметра `int *x, int *y`);
`cityBuildingsSetMainNativeMeetingCenter(x, y)` записывает координаты в
`mainNativeMeeting`.

#### Scenario: Чтение центра собрания

- **WHEN** задан центр через `cityBuildingsSetMainNativeMeetingCenter(x, y)`,
  затем вызван `cityBuildingsMainNativeMeetingCenter(dst)`
- **THEN** `dst.x == x` и `dst.y == y`

### Requirement: Флаг работающего миссионерского поста

Модуль SHALL вести флаг миссионерского поста:
`cityBuildingsIsMissionPostOperational()` возвращает 1, если
`missionPostOperational > 0`, иначе 0;
`cityBuildingsSetMissionPostOperational()` выставляет
`missionPostOperational = 1`.

#### Scenario: Пост выставлен и прочитан

- **WHEN** вызван `cityBuildingsSetMissionPostOperational()`, затем
  `cityBuildingsIsMissionPostOperational()`
- **THEN** возвращено 1

#### Scenario: Нетронутый пост

- **WHEN** `missionPostOperational == 0`
- **THEN** `cityBuildingsIsMissionPostOperational()` возвращает 0

### Requirement: Неизвестное значение

Модуль SHALL возвращать значение `unknownValue` из `city_data.building`:
`cityBuildingsUnknownValue()` возвращает `unknownValue` (читается
`buildingCreate` при создании здания).

#### Scenario: Чтение неизвестного значения

- **WHEN** вызван `cityBuildingsUnknownValue()`
- **THEN** возвращено текущее значение `city_data.building.unknownValue`
