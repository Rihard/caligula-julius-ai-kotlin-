# porting-047-city-migration Specification

## Purpose

Модуль годовой миграции города Julius: статус миграции по настроению города
(пороги sentiment, потолок населения, «война пугает иммигрантов»), партии
иммигрантов/эмигрантов с очередями по 4, создание фигур через
`house_population`, одноразовое сообщение об эмиграции, причина отсутствия
иммиграции и геттеры advisor-окон — порт модуля `city/migration.c` (+
`city/migration.h`) на Kotlin.

## Requirements

### Requirement: Файл модуля `city/Migration.kt`

Весь модуль `city/migration.c` + `city/migration.h` SHALL жить в одном
Kotlin-файле `city/Migration.kt`: KDoc файла-заголовка → 7 публичных
top-level `fun` и 4 `private fun` static-хелпера в C-порядке
`migration.c:10–170`. Существующий заглушка-файл переписывается; имя
существующей функции `cityMigrationUpdate` сохраняется. Собственных типов,
констант и static-состояния у модуля нет — всё состояние читается и пишется
через `cityData.migration`.

#### Scenario: Состав файла

- **WHEN** прочитан `city/Migration.kt`
- **THEN** файл содержит 7 публичных функций (`cityMigrationUpdate`,
  `cityMigrationDetermineNoImmigrationCause`, `cityMigrationNoImmigrationCause`,
  `cityMigrationNoRoomForImmigrants`, `cityMigrationPercentage`,
  `cityMigrationNewcomers`, `cityMigrationResetNewcomers`) и 4 static-хелпера
  (`updateStatus`, `createImmigrants`, `createEmigrants`, `createMigrants`)
  в C-порядке `migration.c:10–170`; других файлов модуля не создаётся

#### Scenario: Заглушка заменена реализацией

- **WHEN** прочитан `city/Migration.kt` после переноса
- **THEN** ни одна функция модуля не помечена **заглушкой** в KDoc;
  существующая `cityMigrationUpdate` имеет то же имя и реальное тело
  (`updateStatus()` + `createMigrants()`); остальные 6 публичных функций и
  4 хелпера добавлены

### Requirement: Статус миграции по настроению

Модуль SHALL определить static-хелпер `updateStatus()` — порт
`migration.c:10–61`: процент миграции по порогам sentiment (> 70 → 100,
> 60 → 75, >= 50 → 50, > 40 → 0, > 30 → −10, > 20 → −25, иначе −50),
обнуление партий за цикл, потолок населения
(`tutorialGetPopulationCap(200000)`), войну (`cityFiguresTotalInvadingEnemies()
> 3`) и расчёт партий иммиграции/эмиграции с длительностями.

#### Scenario: Процент по настроению

- **WHEN** вызван `updateStatus()` при значении `cityData.sentiment.value`
  из каждой ветки порогов
- **THEN** `cityData.migration.percentage` установлен по таблице порогов:
  > 70 → 100, > 60 → 75, >= 50 → 50, > 40 → 0, > 30 → −10, > 20 → −25,
  иначе −50; строгость сравнений дословно как в C (нестрогий только порог
  50) (`migration.c:12–26`)

#### Scenario: Партии обнулены в начале цикла

- **WHEN** `updateStatus()` вычислил процент
- **THEN** `immigrationAmountPerBatch = 0` и `emigrationAmountPerBatch = 0`
  до проверок потолка и войны (`migration.c:28–29`)

#### Scenario: Потолок населения

- **WHEN** `cityData.population.population >= tutorialGetPopulationCap(200000)`
- **THEN** `percentage = 0` и ранний возврат — партии не начисляются
  (`migration.c:31–35`)

#### Scenario: Война пугает иммигрантов

- **WHEN** `cityFiguresTotalInvadingEnemies() > 3` и `percentage > 0`
- **THEN** `percentage = 0` и ранний возврат (`migration.c:36–41`)

#### Scenario: Партия иммиграции

- **WHEN** `percentage > 0` и `emigrationDuration = 0`
- **THEN** `immigrationAmountPerBatch = calcAdjustWithPercentage(12,
  percentage)`, `immigrationDuration = 2`; при ненулевой `emigrationDuration`
  — только decrement длительности (`migration.c:42–50`)

#### Scenario: Партия эмиграции

- **WHEN** `percentage < 0`, `immigrationDuration = 0` и
  `cityData.population.population > 100`
- **THEN** `emigrationAmountPerBatch = calcAdjustWithPercentage(12,
  -percentage)`, `emigrationDuration = 2`; при ненулевой `immigrationDuration`
  — только decrement; при населении ≤ 100 партия не начисляется
  (`migration.c:51–60`)

### Requirement: Создание иммигрантов и эмигрантов

Модуль SHALL определить static-хелперы `createImmigrants(numPeople)` и
`createEmigrants(numPeople)` (порты `migration.c:63–76` — создание фигур
через `housePopulationCreateImmigrants`/`housePopulationCreateEmigrants` с
учётом дневных счётчиков) и `createMigrants()` (порт `migration.c:78–115` —
обнуление дневных счётчиков, очереди партий по 4, одноразовое сообщение
об эмиграции).

#### Scenario: Учёт иммигрантов

- **WHEN** вызван `createImmigrants(numPeople)`
- **THEN** `immigratedToday` увеличен на фактическое число созданных;
  `newcomers` увеличен на `immigratedToday` (поле, не локальная сумма);
  при `immigrated == 0` — `refusedImmigrantsToday += numPeople`
  (`migration.c:63–71`)

#### Scenario: Партия меньше 4 — в очередь

- **WHEN** `immigrationAmountPerBatch` (аналогично
  `emigrationAmountPerBatch`) > 0 и < 4, а сумма с очередью < 4
- **THEN** партия добавлена в очередь (`immigrationQueueSize += batch`),
  создание не выполнено (`migration.c:84–96,97–112`)

#### Scenario: Очередь достигла 4

- **WHEN** `immigrationAmountPerBatch + immigrationQueueSize >= 4` (при
  партии < 4)
- **THEN** создана партия `batch + queueSize`, очередь обнулена
  (`migration.c:87–91,100–103`)

#### Scenario: Партия 4 и более

- **WHEN** `immigrationAmountPerBatch >= 4` (аналогично
  `emigrationAmountPerBatch`)
- **THEN** создана партия размером `batch` без обращения к очереди
  (`migration.c:85–86,98–99`)

#### Scenario: Сообщение об эмиграции одноразовое

- **WHEN** эмиграция выполнена через очередь (ветка `batch + queueSize >= 4`)
  и `emigrationMessageShown = 0`
- **THEN** `emigrationMessageShown = 1` и `cityMessagePost(1,
  MESSAGE_EMIGRATION, 0, 0)`; повторно сообщение не публикуется
  (`migration.c:104–107`)

#### Scenario: Сброс дневных счётчиков

- **WHEN** вызван `createMigrants()`
- **THEN** `immigratedToday`, `emigratedToday`,
  `refusedImmigrantsToday` обнулены до создания фигур, а по завершении
  `immigrationAmountPerBatch` и `emigrationAmountPerBatch` обнулены
  (`migration.c:80–82,113–114`)

### Requirement: Годовое обновление миграции

Модуль SHALL определить `cityMigrationUpdate()` — порт `migration.c:117–121`:
последовательный вызов `updateStatus()` и `createMigrants()`.

#### Scenario: Порядок вызовов

- **WHEN** вызван `cityMigrationUpdate()`
- **THEN** сначала выполнен `updateStatus()` (статус и партии), затем
  `createMigrants()` (создание фигур по партиям и очередям)
  (`migration.c:117–121`)

### Requirement: Причина отсутствия иммиграции

Модуль SHALL определить `cityMigrationDetermineNoImmigrationCause()` — порт
`migration.c:123–145`: remapping `cityData.sentiment.lowMoodCause` →
`cityData.migration.noImmigrationCause` (NO_FOOD → 2, NO_JOBS → 1,
HIGH_TAXES → 3, LOW_WAGES → 0, MANY_TENTS → 4, иначе 5) и
`cityMigrationNoImmigrationCause()` — порт `migration.c:147–150` (геттер
поля).

#### Scenario: Remapping причин

- **WHEN** вызван `cityMigrationDetermineNoImmigrationCause()` при каждом
  значении `lowMoodCause` из enum `low_mood_cause`
- **THEN** `noImmigrationCause` установлен по таблице: NO_FOOD → 2,
  NO_JOBS → 1, HIGH_TAXES → 3, LOW_WAGES → 0, MANY_TENTS → 4
  (`migration.c:125–140`)

#### Scenario: Причина по умолчанию

- **WHEN** `lowMoodCause` не совпал ни с одной веткой switch
- **THEN** `noImmigrationCause = 5` (NO_IMMIGRATION_LOW_MOOD)
  (`migration.c:141–143`)

#### Scenario: Геттер причины

- **WHEN** вызван `cityMigrationNoImmigrationCause()`
- **THEN** возвращено значение `cityData.migration.noImmigrationCause`
  (`migration.c:147–150`)

### Requirement: Геттеры и сброс новоприбывших

Модуль SHALL определить `cityMigrationNoRoomForImmigrants()` — порт
`migration.c:152–155` (1, если `refusedImmigrantsToday` ненулевой или
`roomInHouses <= 0`, иначе 0), `cityMigrationPercentage()` (`migration.c:157–160`),
`cityMigrationNewcomers()` (`migration.c:162–165`) и
`cityMigrationResetNewcomers()` (`migration.c:167–170` — обнуление
`newcomers`).

#### Scenario: Нет места для иммигрантов

- **WHEN** вызван `cityMigrationNoRoomForImmigrants()` при
  `refusedImmigrantsToday > 0` или `cityData.population.roomInHouses <= 0`
- **THEN** возвращено 1; иначе 0 (`migration.c:152–155`)

#### Scenario: Геттеры статуса и новоприбывших

- **WHEN** вызваны `cityMigrationPercentage()` и `cityMigrationNewcomers()`
- **THEN** возвращены `cityData.migration.percentage` и
  `cityData.migration.newcomers` соответственно (`migration.c:157–165`)

#### Scenario: Сброс новоприбывших

- **WHEN** вызван `cityMigrationResetNewcomers()`
- **THEN** `cityData.migration.newcomers = 0` (`migration.c:167–170`)

### Requirement: Зависимости модуля

Модуль SHALL опираться на существующие зависимости (`cityData`/
`CityDataMigration`, `LowMoodCause`/`NoImmigrationCause`,
`cityFiguresTotalInvadingEnemies`, `cityMessagePost` + `MESSAGE_EMIGRATION`,
`housePopulationCreateImmigrants`/`housePopulationCreateEmigrants`,
`calcAdjustWithPercentage`) и одну отсутствующую зависимость SHALL добавить
заглушкой в файл-владельца: `tutorialGetPopulationCap` (`game/Tutorial.kt`).

#### Scenario: Состав существующих зависимостей

- **WHEN** прочитаны файлы-владельцы существующих зависимостей
- **THEN** `cityData`/`CityDataMigration` (13 полей, включая `percentage`) —
  `city/DataPrivate.kt:755`; `LowMoodCause`/`NoImmigrationCause` —
  `city/Constants.kt`; `cityFiguresTotalInvadingEnemies` — `city/Figures.kt:171`;
  `cityMessagePost` + `MESSAGE_EMIGRATION = 111` — `city/Message.kt:1255,848`;
  `housePopulationCreateImmigrants`/`housePopulationCreateEmigrants` —
  `building/HousePopulation.kt:242,294`; `calcAdjustWithPercentage` —
  `core/Calc.kt:156` (существующая заглушка, тождество)

#### Scenario: Заглушка зависимости

- **WHEN** прочитан `game/Tutorial.kt` после переноса
- **THEN** `tutorialGetPopulationCap(currentCap: Int): Int` объявлена с
  сигнатурой C-заголовка `game/tutorial.h:29`, возвращает `currentCap` как
  есть; KDoc содержит **заглушку**, C-файл (`game/tutorial.c:95–111`), что
  делает C, и последствия (в tutorial-сценариях 1/2 потолок не понижается до
  80/150/520); существующие объявления файла не изменены

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления модуля: файла-заголовка
(каким C-модулям соответствует, последствия заглушек зависимостей) и каждой
функции (C-имя, `@param`/`@return`, нетривиальные детали — в частности
C-quirk'и: смешанные строгие/нестрогие пороги sentiment, ранние `return`
при потолке и войне, накопление `newcomers` через поле `immigratedToday`,
очереди партий по 4, remapping причин отсутствия иммиграции).

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Migration.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами или результатом — `@param`/`@return`; расхождения с C (если
  допущены) записаны

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/migration.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/migration.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `migration.done`
