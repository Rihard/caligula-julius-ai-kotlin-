# Spec Delta

## Purpose

Модуль direction — константы направлений Julius: anonymous-enum
`direction_type` из `core/direction.h` (header-only модуль): 8 компасных
направлений, `DIR_8_NONE` и 4 состояния фигур. Верификация/завершение порта
`core/direction.h` в `core/Direction.kt` (файл уже существует и реализован —
правило задачи 3 из `.agents/tasks/core_direction.md`).

## ADDED Requirements

### Requirement: Файл модуля `core/Direction.kt` — полный порт

Весь модуль `core/direction.h` (anonymous-enum `direction_type`) SHALL жить
в одном Kotlin-файле `core/Direction.kt`: KDoc файла-заголовка → `enum class
DirectionType(val value: Int)` со всеми 13 членами. Файл уже существует и
реализован (KDoc без пометки **заглушка**) — стратегия: верификация
существующего файла, а не создание нового (правило задачи 3 из
`.agents/tasks/core_direction.md`). Других файлов модуля не создаётся.

#### Scenario: Состав файла

- **WHEN** прочитан `core/Direction.kt` после обработки модуля
- **THEN** файл содержит KDoc файла-заголовка и `enum class DirectionType`
  со всеми 13 членами C-перечисления; других файлов модуля не создано

#### Scenario: Файл без заглушек

- **WHEN** прочитан `core/Direction.kt` после обработки модуля
- **THEN** ни одно объявление модуля не помечено **заглушкой** в KDoc — у
  всех реальное содержимое (полный порт, а не заглушка)

### Requirement: Константы и типы `direction.h`

13 членов anonymous-enum `core/direction.h:12–26` SHALL быть перенесены как
члены `enum class DirectionType(val value: Int)` с C-именами и C-значениями:
`DIR_0_TOP` = 0, `DIR_1_TOP_RIGHT` = 1, `DIR_2_RIGHT` = 2,
`DIR_3_BOTTOM_RIGHT` = 3, `DIR_4_BOTTOM` = 4, `DIR_5_BOTTOM_LEFT` = 5,
`DIR_6_LEFT` = 6, `DIR_7_TOP_LEFT` = 7, `DIR_8_NONE` = 8,
`DIR_FIGURE_AT_DESTINATION` = 8, `DIR_FIGURE_REROUTE` = 9,
`DIR_FIGURE_LOST` = 10, `DIR_FIGURE_ATTACK` = 11.

#### Scenario: Полный набор членов

- **WHEN** прочитаны члены `enum class DirectionType` в `core/Direction.kt`
- **THEN** присутствуют все 13 членов C-перечисления в порядке `direction.h`
  с верными значениями `value` (0–11)

#### Scenario: Дублирующее значение 8

- **WHEN** прочитаны члены `DIR_8_NONE` и `DIR_FIGURE_AT_DESTINATION`
- **THEN** это два разных члена перечисления с одинаковым значением `value` =
  8 — как в C, где `DIR_8_NONE = 8` и `DIR_FIGURE_AT_DESTINATION = 8` — два
  разных константы одного enum

### Requirement: Зависимости модуля

Модуль SHALL быть самодостаточным: `core/direction.h` не содержит includes,
enum не ссылается на внешние типы — зависимостей нет, заглушки не создаются.
Kotlin-потребители (`core/Calc.kt`, `building/Figure.kt`, `city/View.kt` и
др.) компилируются без правок — тот же пакет `com.bsl90.exp.julius.core`.

#### Scenario: Проверка зависимостей

- **WHEN** сверены includes `core/direction.h` с фактическими зависимостями
  модуля
- **THEN** includes отсутствуют (единственное содержимое — guard + enum),
  заглушки не создавались; поиск по `src/main/kotlin` подтверждает, что
  `DirectionType` объявлен только в `core/Direction.kt`

### Requirement: Документация модуля

KDoc SHALL быть на русском: файла-заголовка (какому C-модулю соответствует —
`core/direction.h`, header-only, `direction.c` нет; C-потребители —
справочно), KDoc класса с именем C-перечисления (`direction_type`) и KDoc
каждого члена.

#### Scenario: KDoc членов модуля

- **WHEN** прочитан KDoc `core/Direction.kt`
- **THEN** есть KDoc файла-заголовка со ссылкой на `core/direction.h`; KDoc
  класса содержит имя C-перечисления `direction_type`; у каждого из 13
  членов есть KDoc с C-именем и значением

### Requirement: Маркер готовности `.done`

По завершении обработки модуля SHALL быть создан пустой файл
`original/src/core/direction.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках. Если маркер существует до начала
обработки — работа прерывается с сообщением (правило задачи 3 из
`.agents/tasks/core_direction.md`).

#### Scenario: Маркер создан

- **WHEN** все задачи обработки выполнены и сборка зелёная
- **THEN** `original/src/core/direction.done` существует, размер 0 байт

#### Scenario: Маркер отсутствует до начала

- **WHEN** выполнена предварительная проверка и
  `original/src/core/direction.done` уже существует
- **THEN** работа прервана, о модуле сообщено пользователю (модуль уже
  обработан)

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное новое изменение — файл `direction.done`