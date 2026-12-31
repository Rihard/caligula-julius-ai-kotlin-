# porting-035-city-data Specification

## Purpose

Модуль данных города Julius: инициализация глобала `cityData` (memset-0 +
дефолты + сброс богов), сценарная и кампанийная инициализация казны и
save/load-сериализация всех 24 подструктур `city_data_t` в шесть буферов —
порт модуля `city/data.c` (+ `city/data.h`) на Kotlin.

## Requirements

### Requirement: Файл модуля `city/Data.kt`

Весь модуль `city/data.c` + `city/data.h` SHALL жить в одном Kotlin-файле
`city/Data.kt`: KDoc файла-заголовка → публичные функции и static-хелперы в
C-порядке `data.c` (`cityDataInit`, `cityDataInitScenario`,
`cityDataInitCampaignMission`, `saveMainData`, `loadMainData`,
`saveEntryExit`, `loadEntryExit`, `cityDataSaveState`,
`cityDataLoadState`). C-функции — top-level `fun` с camelCase-именем и
префиксом модуля; static-функции — `private fun`.

#### Scenario: Состав файла

- **WHEN** прочитан `city/Data.kt`
- **THEN** файл содержит все 9 функций модуля в C-порядке `data.c`; других
  файлов модуля не создаётся (объявления зависимостей живут в файлах своих
  C-модулей)

#### Scenario: Видимость хелперов

- **WHEN** прочитаны объявления `saveMainData`, `loadMainData`,
  `saveEntryExit`, `loadEntryExit`
- **THEN** каждая — `private fun` (в C — `static`, `data.c:52,529,1006,1017`)

### Requirement: Инициализация `cityDataInit`

Модуль SHALL определить `cityDataInit()` — порт `city_data_init`
(`data.c:11–36`): полное обнуление глобала `cityData` (аналог
`memset(&city_data, 0, sizeof(...))`) переприсваиванием всех 24 подструктур
дефолтными конструкторами, затем дефолты полей C и вызов `cityGodsReset()`.

#### Scenario: Обнуление глобала

- **WHEN** вызван `cityDataInit()` после мутаций `cityData`
- **THEN** все поля всех 24 подструктур равны 0 (аналог memset-0; все
  дефолты `DataPrivate.kt` — нули)

#### Scenario: Дефолты полей

- **WHEN** вызван `cityDataInit()`
- **THEN** установлены дефолты C: `sentiment.value = 60`,
  `health.targetValue = 50`, `health.value = 50`, `unused.unknown00c0 = 3`,
  `labor.wagesRome = 30`, `labor.wages = 30`, `finance.taxPercentage = 7`,
  `trade.caravanImportResource = RESOURCE_MIN`,
  `trade.caravanBackupImportResource = RESOURCE_MIN`,
  `festival.monthsSinceFestival = 1`,
  `festival.selected.size = FestivalSize.SMALL.value` (C `FESTIVAL_SMALL`)

#### Scenario: Избыточные присваивания C сохранены

- **WHEN** прочитано тело `cityDataInit()`
- **THEN** присутствуют также присваивания C, избыточные после memset-0
  (`unused.factionBytes[0..1] = 0`, `population.monthly.nextIndex = 0`,
  `population.monthly.count = 0`, `emperor.gifts[*].cost = 0`) — перенос не
  «оптимизирует» C-логику

#### Scenario: Сброс богов

- **WHEN** вызван `cityDataInit()`
- **THEN** в конце вызван `cityGodsReset()` (C `city_gods_reset()`,
  `data.c:35`)

### Requirement: Сценарная инициализация `cityDataInitScenario`

Модуль SHALL определить `cityDataInitScenario()` — порт
`city_data_init_scenario` (`data.c:38–45`): `unused.factionId = 1`,
`unused.unknown00a2 = 1`, `unused.unknown00a3 = 1`,
`finance.treasury = difficultyAdjustMoney(scenarioInitialFunds())`,
`finance.lastYear.balance = finance.treasury`.

#### Scenario: Казна сценария

- **WHEN** вызван `cityDataInitScenario()`
- **THEN** `cityData.finance.treasury` равен результату
  `difficultyAdjustMoney(scenarioInitialFunds())`, а
  `cityData.finance.lastYear.balance` — тому же значению

### Requirement: Кампанийная инициализация `cityDataInitCampaignMission`

Модуль SHALL определить `cityDataInitCampaignMission()` — порт
`city_data_init_campaign_mission` (`data.c:47–50`):
`finance.treasury = difficultyAdjustMoney(finance.treasury)` — пересчёт
накопленной казны под сложность при старте кампании.

#### Scenario: Пересчёт казны

- **WHEN** вызван `cityDataInitCampaignMission()`
- **THEN** `cityData.finance.treasury` присваивается результат
  `difficultyAdjustMoney` от текущего значения казны

### Requirement: Публичные save/load `cityDataSaveState` / `cityDataLoadState`

Модуль SHALL определить `cityDataSaveState(main, faction, factionUnknown,
graphOrder, entryExitXy, entryExitGridOffset)` и зеркальный
`cityDataLoadState(...)` — порты `city_data_save_state` /
`city_data_load_state` (`data.c:1028–1054`): шесть буферов C; порядок
записи — main-данные, затем `faction` (`unused.factionId`), `factionUnknown`
(`unused.factionBytes[0..1]`), `graphOrder` (`population.graphOrder`,
`unused.unknownOrder`), затем entry/exit-флаги.

#### Scenario: Порядок буферов

- **WHEN** вызван `cityDataSaveState(...)`
- **THEN** сначала сериализованы main-данные (`saveMainData(main)`), затем
  по одному значению в буферы `faction`, `factionUnknown`, `graphOrder`,
  затем `saveEntryExit(entryExitXy, entryExitGridOffset)` — в C-порядке
  `data.c:1031–1039`

#### Scenario: Зеркальность load

- **WHEN** `cityDataLoadState(...)` вызван с буферами, записанными
  `cityDataSaveState(...)`
- **THEN** последовательность чтений совпадает с последовательностью записей
  (те же буферы, те же поля, тот же порядок — `data.c:1045–1053`)

### Requirement: Сериализация main-данных

Приватные `saveMainData` / `loadMainData` SHALL посрочно переносить
`data.c:52–527` / `data.c:529–1004`: все поля всех 24 подструктур
`city_data` в C-порядке, с теми же типами записи (`writeI8`/`writeI16`/
`writeI32`/`writeU8` и парные им чтения) и теми же границами циклов
(`2400`, `100`, `20`, `18`, `RESOURCE_MAX`, `RESOURCE_MAX_FOOD`, `6`, `272`,
`10`, `1400`, `8`, `4`, `2`, `MAX_GODS`, `3`, `5`, `11`, `232`), включая
raw-запись `unused.otherPlayer` (`writeRaw`/`readRaw`, 18068).

#### Scenario: Полнота сериализации

- **WHEN** прочитаны `saveMainData` и `loadMainData`
- **THEN** каждое поле, которое C читает/пишет в `save_main_data` /
  `load_main_data`, присутствует в Kotlin-аналоге с тем же типом записи и
  позицией в последовательности

#### Scenario: Raw-блок other_player

- **WHEN** выполнена сериализация поля `unused.otherPlayer`
- **THEN** вызван `main.writeRaw(cityData.unused.otherPlayer, 18068)`
  (C `buffer_write_raw(main, city_data.unused.other_player, 18068)`,
  `data.c:54`) и парный `readRaw` при загрузке (`data.c:531`)

### Requirement: Сериализация entry/exit-флагов

Приватные `saveEntryExit` / `loadEntryExit` SHALL посрочно переносить
`data.c:1006–1026`: в буфер `entryExitXy` — `map.entryFlag.x`,
`map.entryFlag.y`, `map.exitFlag.x`, `map.exitFlag.y` (каждое — `writeI32`/
`readI32`); в буфер `entryExitGridOffset` — `map.entryFlag.gridOffset`,
`map.exitFlag.gridOffset`.

#### Scenario: Состав entry/exit

- **WHEN** прочитаны `saveEntryExit` и `loadEntryExit`
- **THEN** последовательность полей и типов записи совпадает с C
  (`data.c:1008–1014`, `data.c:1019–1025`)

### Requirement: Заглушки зависимостей

Модуль SHALL опираться на пять зависимостей, отсутствующих в
Kotlin-реализации, покрытые заглушками (слово «заглушка» в KDoc каждой, с
C-файлом реальной реализации): `city/Gods.kt` и `game/Difficulty.kt` — новые
файлы-владельцы; `scenario/Property.kt`, `core/Buffer.kt`, `city/Emperor.kt`
— дополнения к существующим файлам. Существующие зависимости (`cityData` и
24 подструктуры, `FestivalSize`, `RESOURCE_MIN`, `RESOURCE_MAX`,
`RESOURCE_MAX_FOOD`, `Buffer`) используются как есть.

#### Scenario: Состав заглушек

- **WHEN** прочитаны файлы-владельцы пяти зависимостей
- **THEN** `city/Gods.kt` содержит `MAX_GODS = 5` (`city/gods.h:3`) и
  `cityGodsReset()` (`city/gods.h:6`); `game/Difficulty.kt` содержит
  `difficultyAdjustMoney(money: Int): Int` (`game/difficulty.h:8`);
  `scenario/Property.kt` содержит `scenarioInitialFunds(): Int`
  (`scenario/property.h:60`); `core/Buffer.kt` содержит `writeRaw`/`readRaw`
  (`core/buffer.h:90,141`); `city/Emperor.kt` содержит константы
  `GIFT_MODEST = 0`, `GIFT_GENEROUS = 1`, `GIFT_LAVISH = 2`
  (`city/emperor.h:4–8`)

#### Scenario: Компиляция Data.kt

- **WHEN** проект компилируется после переноса модуля
- **THEN** все пять зависимостей разрешаются в `city/Data.kt` без правок
  других файлов

#### Scenario: KDoc заглушек

- **WHEN** прочитан KDoc каждой заглушки
- **THEN** содержит слово «заглушка», имя C-файла реальной реализации
  (`city/gods.c`, `game/difficulty.c`, `scenario/property.c`,
  `core/buffer.c`, `city/emperor.c`) и последствие для вызывающего кода

#### Scenario: Существующие зависимости не изменены

- **WHEN** проект компилируется после переноса модуля
- **THEN** `cityData`, `FestivalSize`, `RESOURCE_MIN`, `RESOURCE_MAX`,
  `RESOURCE_MAX_FOOD`, `Buffer` используются как есть, без правок

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления модуля: файла-заголовка
(каким C-модулям соответствует), каждой функции (C-имя, `@param`/`@return`,
нетривиальные детали — в частности, что `Buffer` — заглушка и многострочный
обмен с буфером не заработает до переноса `core/buffer.c`).

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Data.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами — `@param`/`@return`; сериализаторы упоминают дефект буфера

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/data.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/data.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `data.done`
