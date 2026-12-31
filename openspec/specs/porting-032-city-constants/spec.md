# porting-032-city-constants Specification

## Purpose

Порт header-only модуля `city/constants.h` на Kotlin: шесть enum-типов
городских констант — тип советника, причина плохого настроения, причина
отсутствия иммиграции, размер фестиваля, тип бога и статус торговли ресурса
— с сохранением C-числовых значений, обратным преобразованием из значения и
совместимым алиасом `TRADE_STATUS_IMPORT` для портированного вызывающего кода.

## Requirements

### Requirement: Тип советника

Модуль SHALL определить `enum class AdvisorType(val value: Int)` — порт
enum `advisor_type` (`city/constants.h:4–18`) — с 13 членами в C-порядке:
`NONE(0)`, `LABOR(1)`, `MILITARY(2)`, `IMPERIAL(3)`, `RATINGS(4)`,
`TRADE(5)`, `POPULATION(6)`, `HEALTH(7)`, `EDUCATION(8)`, `ENTERTAINMENT(9)`,
`RELIGION(10)`, `FINANCIAL(11)`, `CHIEF(12)`.

#### Scenario: Числовые значения советников

- **WHEN** перечислены члены `AdvisorType`
- **THEN** каждый член имеет `value`, равный C-значению своего члена
  `advisor_type` (0–12 без пропусков, в C-порядке)

### Requirement: Причина плохого настроения

Модуль SHALL определить `enum class LowMoodCause(val value: Int)` — порт
enum `low_mood_cause` (`city/constants.h:20–27`) — с 6 членами в C-порядке:
`NONE(0)`, `NO_FOOD(1)`, `NO_JOBS(2)`, `HIGH_TAXES(3)`, `LOW_WAGES(4)`,
`MANY_TENTS(5)`.

#### Scenario: Числовые значения причин плохого настроения

- **WHEN** перечислены члены `LowMoodCause`
- **THEN** каждый член имеет `value`, равный C-значению своего члена
  `low_mood_cause` (0–5, в C-порядке)

### Requirement: Причина отсутствия иммиграции

Модуль SHALL определить `enum class NoImmigrationCause(val value: Int)` —
порт enum `no_immigration_cause` (`city/constants.h:29–36`) — с 6 членами
в C-порядке: `LOW_WAGES(0)`, `NO_JOBS(1)`, `NO_FOOD(2)`, `HIGH_TAXES(3)`,
`MANY_TENTS(4)`, `LOW_MOOD(5)`.

#### Scenario: Числовые значения причин отсутствия иммиграции

- **WHEN** перечислены члены `NoImmigrationCause`
- **THEN** каждый член имеет `value`, равный C-значению своего члена
  `no_immigration_cause` (0–5, в C-порядке)

### Requirement: Размер фестиваля

Модуль SHALL определить `enum class FestivalSize(val value: Int)` — порт
enum `festival_size` (`city/constants.h:38–43`) — с 4 членами в C-порядке:
`NONE(0)`, `SMALL(1)`, `LARGE(2)`, `GRAND(3)`.

#### Scenario: Числовые значения размеров фестиваля

- **WHEN** перечислены члены `FestivalSize`
- **THEN** каждый член имеет `value`, равный C-значению своего члена
  `festival_size` (0–3, в C-порядке)

### Requirement: Тип бога

Модуль SHALL определить `enum class GodType(val value: Int)` — порт
enum `god_type` (`city/constants.h:45–51`) — с 5 членами в C-порядке:
`CERES(0)`, `NEPTUNE(1)`, `MERCURY(2)`, `MARS(3)`, `VENUS(4)`.

#### Scenario: Числовые значения богов

- **WHEN** перечислены члены `GodType`
- **THEN** каждый член имеет `value`, равный C-значению своего члена
  `god_type` (0–4, в C-порядке)

### Requirement: Статус торговли ресурса

Модуль SHALL определить `enum class ResourceTradeStatus(val value: Int)` —
порт enum `resource_trade_status` (`city/constants.h:53–57`) — с 3 членами
в C-порядке: `NONE(0)`, `IMPORT(1)`, `EXPORT(2)`.

#### Scenario: Числовые значения статусов торговли

- **WHEN** перечислены члены `ResourceTradeStatus`
- **THEN** каждый член имеет `value`, равный C-значению своего члена
  `resource_trade_status` (0–2, в C-порядке)

### Requirement: Обратное преобразование из значения

Каждый из шести enum-типов SHALL иметь `companion object` с функцией
`fromValue(value: Int): T?`, возвращающей член с данным `value` или `null`,
если члена с таким значением нет (конвенция enum-портов проекта).

#### Scenario: Известное значение

- **WHEN** вызван `fromValue` любого из шести enum-типов с C-значением его
  члена
- **THEN** возвращён член с этим `value`

#### Scenario: Неизвестное значение

- **WHEN** вызван `fromValue` любого из шести enum-типов со значением вне
  диапазона членов (например, `-1` или `99`)
- **THEN** возвращено `null`

### Requirement: Совместимый алиас TRADE_STATUS_IMPORT

Модуль SHALL сохранить top-level `const val TRADE_STATUS_IMPORT = 1` —
алиас члена `IMPORT` enum `resource_trade_status`, перенесённый частичным
портом `Constants.kt` — чтобы вызывающий код `building/ConstructionWarning.kt`
(5 сравнений с результатом `cityResourceTradeStatus`) компилировался без
правок.

#### Scenario: Алиас согласован с enum

- **WHEN** сравниваются `TRADE_STATUS_IMPORT` и
  `ResourceTradeStatus.IMPORT.value`
- **THEN** значения равны (оба равны 1)

#### Scenario: Вызывающий код не изменён

- **WHEN** проект компилируется после переписывания `Constants.kt`
- **THEN** `building/ConstructionWarning.kt` не изменён: его импорт
  `com.bsl90.exp.julius.city.TRADE_STATUS_IMPORT` разрешается в алиас

### Requirement: Один файл модуля

Весь модуль `city/constants.h` SHALL жить в одном Kotlin-файле
`src/main/kotlin/com/bsl90/exp/julius/city/Constants.kt` (header-only:
`.c`-файла у модуля нет): шесть enum-типов в порядке C-источника, с KDoc на
русском у каждого enum-типа (имя C-типа, ссылка на строки `constants.h`) и
у каждого члена (C-имя члена и его значение).

#### Scenario: Состав файла

- **WHEN** прочитан `city/Constants.kt`
- **THEN** файл содержит ровно шесть `enum class`
  (`AdvisorType`, `LowMoodCause`, `NoImmigrationCause`, `FestivalSize`,
  `GodType`, `ResourceTradeStatus`) в порядке C-источника, алиас
  `TRADE_STATUS_IMPORT` и более публичных объявлений нет; других файлов
  модуля не создаётся

#### Scenario: Документация

- **WHEN** прочитан KDoc каждого enum-типа и члена
- **THEN** указан C-тип/член-источник и числовое значение; для enum
  `resource_trade_status` зафиксировано назначение алиаса
  `TRADE_STATUS_IMPORT`
