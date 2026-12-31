# porting-034-city-data-private Specification

## Purpose

Приватные данные города Julius: extern-глобал `city_data` и полная структура
`city_data_t` (typedef `god_status` + 24 подструктуры в C-порядке) — порт
модуля `city/data_private.c` (+ `city/data_private.h`) на Kotlin.

## Requirements

### Requirement: Глобальная переменная `city_data`

Модуль SHALL определить top-level `val cityData = CityData()` — порт
`struct city_data_t city_data;` (`city/data_private.c:3`). В C глобал extern
(не static), поэтому объявление публичное; содержимое мутируется потребителями
на месте (все поля подструктур — `var`).

#### Scenario: Публичность глобала

- **WHEN** `cityData` прочитан из другого файла пакета `city`
  (например `city/Buildings.kt`)
- **THEN** разрешение без импорта (тот же пакет) и без модификатора
  видимости

#### Scenario: Мутация на месте

- **WHEN** потребитель присваивает `cityData.building.senatePlaced = 1`
- **THEN** новое значение видно всем потребителям глобала (семантика ссылки,
  не копия)

### Requirement: Тип `god_status`

Модуль SHALL определить `GodStatus` — порт typedef `god_status`
(`data_private.h:13–23`): 9 полей в C-порядке (`happiness`,
`targetHappiness`, `wrathBolts`, `blessingDone`, `smallCurseDone`,
`monthsSinceFestival`, `unused1`, `unused2`, `unused3`), все `Int = 0`.
Используется подструктурой `religion` (`gods[5]`).

#### Scenario: Дефолты

- **WHEN** создан `GodStatus()`
- **THEN** все 9 полей равны 0 (аналог memset-0 `city_data_init`)

### Requirement: Подструктуры `city_data_t`

`CityData` SHALL содержать 24 подструктуры `city_data_t`
(`data_private.h:25–426`) в C-порядке. Каждая — `data class` `CityData<Name>`
со всеми полями подструктуры в C-порядке (`var`, дефолты 0); исключение —
`houses`: существующий тип `HouseDemands` (`city/Houses.kt`).

#### Scenario: C-порядок подструктур

- **WHEN** прочитан класс `CityData`
- **THEN** порядок полей совпадает с C-порядком `city_data_t`: `building`,
  `figure`, `houses`, `emperor`, `military`, `distant_battle`, `finance`,
  `taxes`, `population`, `labor`, `migration`, `sentiment`, `health`,
  `ratings`, `culture`, `religion`, `entertainment`, `festival`, `resource`,
  `sound`, `trade`, `map`, `mission`, `unused`

#### Scenario: Существующие подструктуры сохранены

- **WHEN** проект компилируется после переписывания `DataPrivate.kt`
- **THEN** `CityDataBuilding` (26 полей) и `CityDataCulture` (5 полей)
  сохранены с прежними именами полей; потребители `city/Buildings.kt`
  (`cityData.building.*`) и `city/Culture.kt` (`cityData.culture.*`) не
  изменены

#### Scenario: Поле houses

- **WHEN** прочитано поле `houses` класса `CityData`
- **THEN** его тип — существующий `HouseDemands` (порт `house_demands`,
  `data_private.h:63`), а не новый класс

### Requirement: Скалярные поля — Int везде

Все целочисленные поля C (`int8_t`/`uint8_t`/`int16_t`/`int32_t`) SHALL быть
типа `Int` — правило «Int везде», сужение не эмулируется.

#### Scenario: Узкие типы

- **WHEN** перенесено поле `int8_t happiness` (`god_status`) или
  `uint8_t total_legions` (`military`)
- **THEN** тип поля — `Int`, не `Byte`/`Short`

### Requirement: Поля-массивы

Массивы C SHALL переноситься с точными размерами: массивы скаляров —
`IntArray(N)`, массивы структур — `Array<T>(N) { T() }`.

#### Scenario: Массивы population

- **WHEN** прочитана подструктура `population`
- **THEN** `monthly.values` — `IntArray(2400)`, `at_age` — `IntArray(100)`,
  `at_level` — `IntArray(20)` (`data_private.h:153–159`)

#### Scenario: Массивы структур

- **WHEN** прочитаны подструктуры `religion`, `emperor`, `labor`, `map`
- **THEN** `gods` — `Array<GodStatus>(5)`, `gifts` — `Array<EmperorGift>(3)`,
  `categories` — `Array<LaborCategoryData>(10)`, `largest_road_networks` —
  `Array` из 10 элементов

#### Scenario: Массивы ресурсов

- **WHEN** прочитана подструктура `resource`
- **THEN** массивы `space_in_warehouses`/`stored_in_warehouses`/
  `trade_status`/`export_over`/`stockpiled`/`mothballed` —
  `IntArray(RESOURCE_MAX)`, `granary_food_stored` — `IntArray(RESOURCE_MAX_FOOD)`

#### Scenario: Блоб unused

- **WHEN** прочитана подструктура `unused`
- **THEN** `other_player` — `IntArray(18068)` (`data_private.h:383`)

### Requirement: Вложенные структуры

Вложенные C-структуры SHALL переноситься вложенными `data class`-ами
родителя: `emperor.invasion` (7 полей), `taxes.yearly`/`taxes.monthly` (по 4),
`ratings.culture_points` (5), `festival.planned` (3)/`festival.selected` (2),
`resource.granaries` (4), `population.monthly` (3), `income`/`expenses`
внутри `FinanceOverview`.

#### Scenario: Подструктура invasion

- **WHEN** прочитан класс подструктуры `emperor`
- **THEN** содержит вложенную структуру `invasion` с 7 полями
  (`count`, `size`, `soldiersKilled`, `warningsGiven`, `daysUntilInvasion`,
  `durationDayCountdown`, `retreatMessageShown` — `data_private.h:78–86`)

### Requirement: Полный порт подструктуры `population`

`CityDataPopulation` SHALL быть расширен с минимального порта (1 поле) до
полного (`data_private.h:147–184`): 28 полей, включая `monthly`, `at_age`,
`at_level`; поле `population` сохраняется с прежним именем и типом.

#### Scenario: Потребитель culture.c

- **WHEN** `city/Culture.kt` обращается к `cityData.population.population`
- **THEN** поле разрешается (имя и тип `Int` не изменились)

#### Scenario: Полный состав

- **WHEN** прочитан класс `CityDataPopulation`
- **THEN** содержит все 28 полей C-подструктуры в C-порядке
  (`population`, `populationLastYear`, `schoolAge`, `academyAge`,
  `workingAge`, `monthly`, `atAge`, `atLevel`, …, `graphOrder`)

### Requirement: Подструктура `unused`

Подструктура `unused` SHALL быть перенесена полностью (`data_private.h:382–425`):
все поля unknown-блоба, включая `other_player[18068]`, массивы
`unknown_*`/`unused_*`, `houses_requiring_unknown_to_evolve[8]`,
`unknown_order`, `faction_id`, `faction_bytes[2]`.

#### Scenario: Полный перенос блоба

- **WHEN** прочитан класс подструктуры `unused`
- **THEN** содержит все поля C-подструктуры в C-порядке с теми же размерами
  массивов; KDoc фиксирует, что это unknown-блок (имена полей — как в C)

### Requirement: Заглушки зависимостей

Модуль SHALL опираться на три типа, отсутствующие в Kotlin-реализации,
покрытые заглушками (слово «заглушка» в KDoc каждого): `EmperorGift`,
`FinanceOverview`, `LaborCategoryData`. Существующие зависимости
(`MapPoint`/`MapTile`, `HouseDemands`, `RESOURCE_MAX`, `RESOURCE_MAX_FOOD`)
используются как есть.

#### Scenario: Состав заглушек

- **WHEN** прочитаны файлы-владельцы трёх типов
- **THEN** `EmperorGift` (`id`, `cost` — `city/emperor.h:10–13`) живёт в
  новом файле `city/Emperor.kt`; `FinanceOverview` (вложенные `income`/
  `expenses`, `netInOut`, `balance` — `city/finance.h:46–65`) — в
  существующем `city/Finance.kt`; `LaborCategoryData` (5 полей —
  `city/labor.h:4–10`) — в существующем `city/Labor.kt`

#### Scenario: Компиляция DataPrivate.kt

- **WHEN** проект компилируется после переноса модуля
- **THEN** типы `EmperorGift`, `FinanceOverview`, `LaborCategoryData`
  разрешаются в подструктурах `emperor`, `finance`, `labor`

#### Scenario: KDoc заглушек

- **WHEN** прочитан KDoc каждого из трёх типов
- **THEN** содержит слово «заглушка», имя C-файла реальной реализации
  (`city/emperor.c`, `city/finance.c`, `city/labor.c`) и последствие
  (нулевые дефолты полей до порта модуля)

#### Scenario: Существующие зависимости не изменены

- **WHEN** проект компилируется после переноса модуля
- **THEN** `MapPoint`, `MapTile`, `HouseDemands`, `RESOURCE_MAX`,
  `RESOURCE_MAX_FOOD` используются как есть, без правок

### Requirement: Один файл модуля

Весь модуль `city/data_private.c` + `city/data_private.h` SHALL жить в одном
Kotlin-файле `city/DataPrivate.kt`: KDoc файла-заголовка → `GodStatus` → 24
класса подструктур → `CityData` → глобал `cityData`; KDoc на русском у каждого
объявления (C-имя, ссылки на строки `data_private.h`, `@property` у полей).

#### Scenario: Состав файла

- **WHEN** прочитан `city/DataPrivate.kt`
- **THEN** файл содержит все объявления модуля в C-порядке; других файлов
  модуля не создаётся (типы-заглушки зависимостей живут в файлах своих
  C-модулей)

#### Scenario: Документация полей

- **WHEN** прочитан KDoc любого класса подструктуры
- **THEN** каждое поле описано (`@property` с C-именем и типом), у класса —
  ссылка на строки C-источника

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/data_private.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/data_private.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `data_private.done`
