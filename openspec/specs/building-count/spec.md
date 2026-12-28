# building-count Specification

## Purpose

Подсчёт зданий — файловые счётчики зданий по типам и добывающих зданий по ресурсам: пересчёт по городу с особой обработкой типов (развлекательные площадки, казармы, госпиталь, вода, индустрия, причалы/доки), очистка immigrant-фигур, подсчёт шоу, ограничение ипподрома, геттеры счётчиков и сериализация в 6 буферов.

## Requirements

### Requirement: Состояние счётчиков

Модуль SHALL владеть файловым состоянием счётчиков: массив записей `{active, total}` по всем типам зданий (`BUILDING_TYPE_MAX` = 115 записей) и массив записей `{active, total}` по всем ресурсам (`RESOURCE_MAX` = 16 записей). Каждая запись хранит число активных (`active`) и общее (`total`) количество.

#### Scenario: Состояние после инициализации

- **WHEN** модуль загружен и `buildingCountUpdate` ещё не вызывалась
- **THEN** все записи массива зданий и массива индустрии равны `{active = 0, total = 0}`

### Requirement: Пересчёт счётчиков по городу

`buildingCountUpdate()` SHALL сбросить все счётчики, сбросить счётчики причалов/доков (`cityBuildingsResetDockWharfCounters`) и работников госпиталя (`cityBuildingsResetHospitalWorkers`), затем пройти по всем зданиям с `i = 1` до `MAX_BUILDINGS - 1`, пропуская здания не в состоянии `IN_USE` и дома (`houseSize != 0`), и накопить счётчики по типу здания согласно таблице обработки.

#### Scenario: Пропуск неактивных и жилых зданий

- **WHEN** здание `i` имеет `state != IN_USE` или `houseSize != 0`
- **THEN** здание пропускается целиком: ни один счётчик не увеличивается, побочные эффекты не выполняются

#### Scenario: Развлекательные площадки

- **WHEN** тип здания — `THEATER`, `AMPHITHEATER`, `COLOSSEUM` или `HIPPODROME`
- **THEN** счётчик типа увеличивается на 1 (`total`), и на 1 (`active`), если `numWorkers > 0`; здание помечено как развлекательная площадка (для последующего обновления шоу)

#### Scenario: Казармы

- **WHEN** тип здания — `BARRACKS`
- **THEN** вызван `cityBuildingsSetBarracks(i)` (запись id казармы города), счётчик типа увеличен на 1 (`total`), и на 1 (`active`), если `numWorkers > 0`

#### Scenario: Госпиталь

- **WHEN** тип здания — `HOSPITAL`
- **THEN** счётчик типа увеличен на 1 (`total`), и на 1 (`active`), если `numWorkers > 0`; затем вызван `cityHealthAddHospitalWorkers(numWorkers)` (накопление работников госпиталя)

#### Scenario: Вода

- **WHEN** тип здания — `RESERVOIR` или `FOUNTAIN`
- **THEN** счётчик типа увеличен на 1 (`total`), и на 1 (`active`), если `hasWaterAccess` (водный доступ, а не работники)

#### Scenario: Обработка по умолчанию

- **WHEN** тип здания — из групп: образование (`SCHOOL`, `LIBRARY`, `ACADEMY`), здоровье (`BARBER`, `BATHHOUSE`, `DOCTOR`), правительство (`FORUM`, `FORUM_2_UNUSED`, `SENATE_1_UNUSED`, `SENATE`), школы развлечений (`ACTOR_COLONY`, `GLADIATOR_SCHOOL`, `LION_HOUSE`, `CHARIOT_MAKER`), распределение (`MARKET`), армия (`MILITARY_ACADEMY`), религия (5 малых храмов, 5 больших храмов, `ORACLE`)
- **THEN** счётчик типа увеличен на 1 (`total`), и на 1 (`active`), если `numWorkers > 0`

#### Scenario: Индустрия

- **WHEN** тип здания — ферма (`WHEAT_FARM`, `VEGETABLE_FARM`, `FRUIT_FARM`, `OLIVE_FARM`, `VINES_FARM`, `PIG_FARM`) или мастерская (`MARBLE_QUARRY`, `IRON_MINE`, `TIMBER_YARD`, `CLAY_PIT`, `WINE_WORKSHOP`, `OIL_WORKSHOP`, `WEAPONS_WORKSHOP`, `FURNITURE_WORKSHOP`, `POTTERY_WORKSHOP`)
- **THEN** счётчик индустрии соответствующего ресурса (`WHEAT`, `VEGETABLES`, `FRUIT`, `OLIVES`, `VINES`, `MEAT`, `MARBLE`, `IRON`, `TIMBER`, `CLAY`, `WINE`, `OIL`, `WEAPONS`, `FURNITURE`, `POTTERY`) увеличен на 1 (`total`), и на 1 (`active`), если `numWorkers > 0`; счётчик зданий-типов НЕ увеличивается

#### Scenario: Причал

- **WHEN** тип здания — `WHARF` и `numWorkers > 0`
- **THEN** вызван `cityBuildingsAddWorkingWharf(!fishingBoatId)` (счётчик работающих причалов; флаг «нужна лодка» — истинен, если у причала нет своей рыболовной лодки)

#### Scenario: Док

- **WHEN** тип здания — `DOCK` и `numWorkers > 0` и `hasWaterAccess`
- **THEN** вызван `cityBuildingsAddWorkingDock(i)` (счётчик работающих доков)

#### Scenario: Неизвестный тип

- **WHEN** тип здания не входит ни в одну ветку таблицы
- **THEN** здание пропускается (ветка default): ни один счётчик не увеличивается, побочные эффекты не выполняются

### Requirement: Очистка immigrant-фигур

После успешной обработки здания (любая ветка таблицы, не default) `buildingCountUpdate()` SHALL проверить immigrant-фигуру здания: если `immigrantFigureId != 0` и полученная фигура не в состоянии `ALIVE` или её `destinationBuildingId != i` — `immigrantFigureId` здания сбрасывается в 0.

#### Scenario: Живая фигура с чужим назначением

- **WHEN** у обработанного здания `immigrantFigureId != 0`, фигура жива (`state == FIGURE_STATE_ALIVE`), но `destinationBuildingId != i`
- **THEN** `immigrantFigureId` здания сброшен в 0

#### Scenario: Мёртвая фигура

- **WHEN** у обработанного здания `immigrantFigureId != 0` и фигура не в состоянии `ALIVE`
- **THEN** `immigrantFigureId` здания сброшен в 0

#### Scenario: Фигура назначена этому зданию

- **WHEN** у обработанного здания `immigrantFigureId != 0`, фигура жива и `destinationBuildingId == i`
- **THEN** `immigrantFigureId` не изменён

#### Scenario: Нет immigrant-фигуры

- **WHEN** у обработанного здания `immigrantFigureId == 0`
- **THEN** проверка не выполняется

### Requirement: Обновление шоу развлечений

Для здания, помеченного как развлекательная площадка, `buildingCountUpdate()` SHALL пересчитать число шоу: если `days1 > 0` — уменьшить `days1` на 1 и прибавить 1 к числу шоу; если `days2 > 0` — уменьшить `days2` на 1 и прибавить 1 к числу шоу; итоговое `numShows` — сумма.

#### Scenario: Обе программы активны

- **WHEN** у развлекательной площадки `days1 > 0` и `days2 > 0`
- **THEN** `days1` и `days2` уменьшены на 1, `numShows` = 2

#### Scenario: Программа одна

- **WHEN** у развлекательной площадки `days1 > 0`, `days2 == 0`
- **THEN** `days1` уменьшен на 1, `days2` не изменён, `numShows` = 1

#### Scenario: Программ нет

- **WHEN** у развлекательной площадки `days1 == 0` и `days2 == 0`
- **THEN** `days1`/`days2` не изменены, `numShows` = 0

### Requirement: Ограничение ипподрома

После цикла по зданиям `buildingCountUpdate()` SHALL ограничить счётчики ипподрома (`HIPPODROME`): `total` и `active` — максимум 1 (ипподром в городе строится один).

#### Scenario: Счётчики ипподрома превышены

- **WHEN** после пересчёта `total > 1` или `active > 1` для `HIPPODROME`
- **THEN** соответствующее значение установлено в 1

#### Scenario: Счётчики ипподрома в норме

- **WHEN** после пересчёта `total <= 1` и `active <= 1` для `HIPPODROME`
- **THEN** значения не изменены

### Requirement: Геттеры счётчиков

`buildingCountActive(type)` SHALL возвращать число активных зданий типа `type`; `buildingCountTotal(type)` — общее число зданий типа `type`; `buildingCountIndustryActive(resource)` — число активных добывающих зданий ресурса `resource`; `buildingCountIndustryTotal(resource)` — общее число добывающих зданий ресурса `resource`.

#### Scenario: Геттер после пересчёта

- **WHEN** в городе размещены 3 фермы пшеницы, 2 из них с работниками, и вызван `buildingCountUpdate`
- **THEN** `buildingCountIndustryTotal(WHEAT)` = 3, `buildingCountIndustryActive(WHEAT)` = 2, `buildingCountTotal(WHEAT_FARM)` = 0 (фермы считаются только в индустрии)

#### Scenario: Геттер здания-типа

- **WHEN** в городе размещены 2 театра, 1 с работниками, и вызван `buildingCountUpdate`
- **THEN** `buildingCountTotal(THEATER)` = 2, `buildingCountActive(THEATER)` = 1

### Requirement: Сохранение счётчиков

`buildingCountSaveState(industry, culture1, culture2, culture3, military, support)` SHALL записать счётчики в 6 буферов в фиксированном порядке (таблица — в сценариях), каждое значение — 32-битное целое (`writeI32`).

#### Scenario: Буфер industry

- **WHEN** `buildingCountSaveState` вызвана
- **THEN** в буфере `industry` сначала записаны `total` всех 16 ресурсов по возрастанию индекса, затем `active` всех 16 ресурсов

#### Scenario: Буферы культуры

- **WHEN** `buildingCountSaveState` вызвана
- **THEN** `culture1` содержит `total`+`active` театра, амфитеатра, колизея, ипподрома, школы, библиотеки, академии, парикмахерской, терм, врача, госпиталя, затем только `total` 5 малых храмов, 5 больших храмов и оракула; `culture2` — `total`+`active` колонии актёров, школы гладиаторов, дома львов, колесницы; `culture3` — только `active` 5 малых и 5 больших храмов

#### Scenario: Буферы армии и поддержки

- **WHEN** `buildingCountSaveState` вызвана
- **THEN** `military` содержит `total`+`active` военной академии и казарм; `support` — `total`+`active` рынка, резервуара и фонтана

#### Scenario: Совпадение с загрузкой

- **WHEN** счётчики сохранены в буферы и затем загружены из них (`buildingCountLoadState`)
- **THEN** все счётчики равны сохранённым значениям (раскладка буферов симметрична)

### Requirement: Загрузка счётчиков

`buildingCountLoadState(industry, culture1, culture2, culture3, military, support)` SHALL прочитать счётчики из тех же 6 буферов в том же порядке (зеркально сохранению), каждое значение — 32-битное целое (`readI32`).

#### Scenario: Загрузка после сохранения

- **WHEN** `buildingCountLoadState` вызвана с буферами, записанными `buildingCountSaveState`
- **THEN** массивы счётчиков зданий и индустрии восстановлены побайтово (каждый `readI32` в тот же порядок, что и `writeI32` при сохранении)

#### Scenario: Порядок чтения

- **WHEN** `buildingCountLoadState` вызвана
- **THEN** прочитаны: `industry` — `total` ресурсов, затем `active`; `culture1` — `total`+`active` 11 «городских» типов, затем `total` 10 храмов и оракула; `culture2` — `total`+`active` 4 школ развлечений; `culture3` — `active` 10 храмов; `military` — `total`+`active` академии и казарм; `support` — `total`+`active` рынка, резервуара, фонтана