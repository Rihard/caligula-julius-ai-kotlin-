# Proposal: porting-058-city-warning

## Why

Модуль `city/warning.c` (+ `city/warning.h`) — предупреждения города: пул из 5
слотов (`MAX_WARNINGS`), показ текста предупреждения по типу (`warning_type`,
53 значения с пропусками) или произвольного текста, проверка наличия
предупреждений, чтение текста по индексу слота и очистка (все / устаревшие по
таймауту 15 с). Модуль — источник предупреждений для уже перенесённого
`building/*`: Kotlin-потребители `cityWarningShow` есть в 6 файлах пакета
`building` (~30 вызовов), но в Kotlin сейчас только заглушка.

Kotlin-состояние: `city/Warning.kt` **существует, но порт частичный** — 45
`const val WARNING_*` и одна функция-заглушка `cityWarningShow(type)` (KDoc
**заглушка**); файла-заголовка с пометкой заглушки нет, остальные 5 публичных
функций и 8 значений enum из `warning.h` отсутствуют; маркер
`original/src/city/warning.done` не создан (правило задачи 3 из
`.agents/tasks/city_warning.md` — частичный порт: проверить, что реализовано,
и дополнить).

Зависимости модуля (проверены по коду):

- `cityViewOrientation` — `city/View.kt:472` (реализация, change 057);
- `timeGetMillis` — `core/Time.kt:26` (заглушка, всегда 0);
- **отсутствуют** (3 функции в 3 файлах-владельцах):
  - `langGetString` (C `core/lang.c:168–189`) — в `core/Lang.kt` есть только
    `langGetMessage` → заглушка в существующий файл;
  - `stringCopy` (C `core/string.c:16–29`) — в `core/StringTools.kt` есть
    только `stringLength`/`stringToInt` → заглушка в существующий файл;
  - `settingWarnings` (C `game/settings.c:312–315`) — в `game/Settings.kt`
    есть только `settingGodsEnabled` → заглушка в существующий файл.

## What Changes

- **Дополнить `city/Warning.kt` до полного порта**: KDoc файла-заголовка +
  константы модуля (`MAX_WARNINGS`, `MAX_TEXT`, `TIMEOUT_MS`) + все 53
  `const val WARNING_*` в C-порядке (существующие 45 сохранены, добавлены 8:
  `WARNING_ORIENTATION`, `WARNING_NOT_AVAILABLE`, `WARNING_NOT_AVAILABLE_YET`,
  `WARNING_LEGION_MORALE_TOO_LOW`, 4 editor-констант) + `data class Warning`
  (C-`struct warning`) + `private object WarningData` (C-`static` массив
  слотов) + `private fun newWarning` и 6 публичных функций в C-порядке
  `warning.c:21–88`; заглушка `cityWarningShow` заменена реальной реализацией.
- **Добавить 3 заглушки зависимостей** (правило задачи 4): `langGetString` в
  `core/Lang.kt`, `stringCopy` в `core/StringTools.kt`, `settingWarnings` в
  `game/Settings.kt` — KDoc **заглушка** с C-именем и последствиями.
- **Маркер `original/src/city/warning.done`** — пустой файл после зелёной
  компиляции.

## Capabilities

### New Capabilities

- `porting-058-city-warning`: перенос модуля `city/warning.c` +
  `city/warning.h` в `city/Warning.kt` (пул предупреждений города: показ,
  проверка, чтение, очистка) и 3 заглушки зависимостей в файлах-владельцах.

### Modified Capabilities

Нет — capability новый (прецедент — changes 031–057, по одному capability на
порт; в `openspec/specs/` пока только building-* спеки).

## Impact

- Affected specs: `porting-058-city-warning` (новый capability).
- Affected code:
  - `src/main/kotlin/com/bsl90/exp/julius/city/Warning.kt` — дополнение до
    полного порта (существующие 45 констант сохранены, +8 констант, +тип,
    +состояние, +7 функций; заглушка `cityWarningShow` → реализация);
  - `src/main/kotlin/com/bsl90/exp/julius/core/Lang.kt` — +1 заглушка
    `langGetString`;
  - `src/main/kotlin/com/bsl90/exp/julius/core/StringTools.kt` — +1 заглушка
    `stringCopy`;
  - `src/main/kotlin/com/bsl90/exp/julius/game/Settings.kt` — +1 заглушка
    `settingWarnings`;
  - `original/src/city/warning.done` — новый маркер.
- Kotlin-потребители `cityWarningShow` (сигнатура `cityWarningShow(type: Int)`
  не меняется — правок не требуют): `building/Building.kt:739`,
  `building/Maintenance.kt:498–499`, `building/ConstructionBuilding.kt`
  (13 вызовов), `building/ConstructionClear.kt:235`,
  `building/ConstructionWarning.kt:103`, `building/Construction.kt` (9
  вызовов). Потребителей остальных 5 функций в Kotlin нет.
- C-потребители (`city_warning_*`, `city_has_warnings`): `building/building.c`,
  `building/construction*.c`, `building/maintenance.c`, `editor/tool.c`,
  `figure/formation_legion.c`, `game/orientation.c`, `game/state.c`,
  `graphics/screen.c`, `graphics/screenshot.c`, `graphics/warning.c`,
  `widget/city.c`, `window/advisors.c`, `window/city.c`, `window/empire.c` —
  не перенесены.