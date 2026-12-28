# building-type Specification

## Purpose

Определения типов здания из `building/type.h`: полный набор констант
типов зданий `building_type` (числовые значения совпадают с C, алиасы —
отдельные записи), уровни домов `house_level`, helper-константа
`BUILDING_TYPE_MAX` и поиск констант по числовому значению; enum состояний
здания — ссылка на уже портированный `BuildingState`.

## Requirements

### Requirement: Типы зданий — полный набор констант

Модуль SHALL определить enum `BuildingType` — полный порт C-перечисления
`building_type` (`building/type.h:12–130`): все 115 значений (0..114) в
C-порядке объявления, каждая запись с явным числовым значением `value`,
совпадающим с C (часть логики сравнивает типы числом, например диапазоны
`THEATER..CHARIOT_MAKER`). Заглушечный набор «только используемые
константы» больше не допускается — набор полный.

#### Scenario: Полный набор значений

- **WHEN** перечислены записи enum `BuildingType`
- **THEN** присутствуют все константы C-перечисления `building_type` от
  `NONE(0)` до `POTTERY_WORKSHOP(114)`, значения совпадают с C

#### Scenario: Значения совпадают с C

- **WHEN** сверены числовые значения записей с `building/type.h`
- **THEN** для каждой записи `value` равен соответствующему C-значению
  (например `THEATER = 31`, `MARKET = 70`, `POTTERY_WORKSHOP = 114`)

### Requirement: Алиас HOUSE_SMALL_TENT

Enum `BuildingType` SHALL содержать отдельную запись `HOUSE_SMALL_TENT(10)`
— C-алиас `BUILDING_HOUSE_SMALL_TENT = 10` (`building/type.h:23`, одно
значение с `BUILDING_HOUSE_VACANT_LOT = 10`). Kotlin допускает несколько
записей с одинаковым `value` (правило алиасов `type-mapping.md`); обе
записи (`HOUSE_VACANT_LOT` и `HOUSE_SMALL_TENT`) присутствуют.

#### Scenario: Алиас присутствует

- **WHEN** перечислены записи enum `BuildingType`
- **THEN** присутствуют обе записи `HOUSE_VACANT_LOT(10)` и
  `HOUSE_SMALL_TENT(10)`

#### Scenario: Поиск по значению алиаса

- **WHEN** `fromValue(10)` вызвана для значения 10
- **THEN** возвращена первая запись с этим значением в C-порядке —
  `HOUSE_VACANT_LOT` (алиас `HOUSE_SMALL_TENT` остаётся доступной по имени)

### Requirement: Уровни домов — enum HouseLevel

Модуль SHALL определить enum `HouseLevel` — полный порт C-перечисления
`house_level` (`building/type.h:135–156`): 20 уровней домов
`SMALL_TENT(0)..LUXURY_PALACE(19)` в C-порядке, каждая запись с явным
числовым значением `value`, совпадающим с C.

#### Scenario: Полный набор уровней

- **WHEN** перечислены записи enum `HouseLevel`
- **THEN** присутствуют все 20 уровней от `SMALL_TENT(0)` до
  `LUXURY_PALACE(19)`, значения совпадают с C

#### Scenario: Поиск уровня по значению

- **WHEN** `HouseLevel.fromValue(value)` вызвана для допустимого значения
  0..19
- **THEN** возвращена запись с этим значением; для значения вне диапазона —
  `null`

### Requirement: Helper-константа BUILDING_TYPE_MAX

Модуль SHALL определить top-level константу `BUILDING_TYPE_MAX = 115` —
helper-константу C-перечисления `building_type` (`building/type.h:129`),
граничное значение для массивов счётчиков зданий. Размер фиксируется
явной константой, а не `entries.size` (в C это отдельное значение 115, а
не число констант).

#### Scenario: Значение константы

- **WHEN** прочитано значение `BUILDING_TYPE_MAX`
- **THEN** равно 115

### Requirement: Поиск типа здания по значению

Модуль SHALL предоставить поиск константы `BuildingType` по числовому
значению: `BuildingType.fromValue(value)` возвращает запись с этим
значением или `null`, если значение не представлено (C на неизвестное
число не реагирует — оформление решения на вызывающей стороне).

#### Scenario: Известное значение

- **WHEN** `fromValue` вызвана для значения, присутствующего в enum (например 70)
- **THEN** возвращена запись `MARKET`

#### Scenario: Неизвестное значение

- **WHEN** `fromValue` вызвана для значения, отсутствующего в enum
  (например 1)
- **THEN** возвращено `null`

### Requirement: Состояния здания — BuildingState

Enum состояний здания (`BUILDING_STATE_*`, `building/type.h:158–166`)
SHALL быть доступен в Kotlin как уже портированный `BuildingState`
(`building/BuildingState.kt`, модуль `building_state`): в `Type.kt` он
**не дублируется** — правило «один C-модуль — один `.kt`-файл» зафиксировано
в KDoc `BuildingState.kt`; KDoc-шапка `Type.kt` содержит ссылку-указание на
местоположение enum состояний.

#### Scenario: Отсутствие дублирования

- **WHEN** сверено содержимое `Type.kt` с `building/type.h`
- **THEN** `Type.kt` содержит enum `BuildingType`, enum `HouseLevel` и
  `BUILDING_TYPE_MAX`; enum состояний здания объявлен один раз — в
  `BuildingState.kt`, а в KDoc `Type.kt` есть ссылка на него

### Requirement: Один файл — весь модуль type.h

Весь порт `building/type.h` SHALL храниться в одном Kotlin-файле
`src/main/kotlin/com/bsl90/exp/julius/building/Type.kt` (имя C-файла в
CamelCase); `type.c` не существует — модуль header-only, функций не
содержит. KDoc-шапка файла: что портировано, примечание про header-only
модуль, про алиас `HOUSE_VACANT_LOT = HOUSE_SMALL_TENT = 10` и про
местоположение enum состояний; KDoc на русском у каждого публичного
объявления.

#### Scenario: Структура файла

- **WHEN** прочитан `Type.kt`
- **THEN** файл содержит KDoc-шапку, enum `BuildingType` (с `fromValue`),
  enum `HouseLevel` (с `fromValue`) и `const val BUILDING_TYPE_MAX`;
  других Kotlin-файлов порта `type.h` нет