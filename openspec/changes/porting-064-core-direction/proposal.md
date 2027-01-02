# Proposal

## Why

Продолжается перенос игры Julius с C на Kotlin модуль за модулем (задача
`.agents/tasks/core_direction.md`). Модуль `core/direction` — константы
направлений: anonymous-enum `direction_type` (`core/direction.h`, 28 строк,
**header-only** — `direction.c` у модуля нет): 8 компасных направлений
(`DIR_0_TOP`…`DIR_7_TOP_LEFT`), `DIR_8_NONE` и 4 состояния фигур
(`DIR_FIGURE_AT_DESTINATION` = 8 — дублирует значение `DIR_8_NONE`,
`DIR_FIGURE_REROUTE` = 9, `DIR_FIGURE_LOST` = 10, `DIR_FIGURE_ATTACK` = 11).
Kotlin-файл `core/Direction.kt` **уже существует и реализован** (создан в
коммите `8060138b` при конвертации building-модулей; KDoc — «порт enum
`direction_type` из `core/direction.h`», пометки **заглушка** нет) — срабатывает
правило задачи 3 из `.agents/tasks/core_direction.md`: «проверь что все
реализовано». Все 13 членов на месте с верными значениями; Kotlin-потребители
уже есть (`core/Calc.kt`, `building/Figure.kt`, `city/View.kt` и др.).
Зависимостей у модуля нет — `direction.h` не содержит includes. Маркер
`original/src/core/direction.done` отсутствует (`.done` в `core` — только
`backtrace.done`, `buffer.done`, `calc.done`, `config.done`, `dir.done`).

## What Changes

- Проверить/завершить `src/main/kotlin/com/bsl90/exp/julius/core/Direction.kt`
  (правило задачи 3 — существующий не-заглушка файл): все 13 членов
  `direction_type` с C-значениями (включая дубль значения 8 у
  `DIR_8_NONE`/`DIR_FIGURE_AT_DESTINATION`), KDoc на русском у класса и
  каждого члена; при отсутствии — добавить KDoc файла-заголовка
  (`module-conventions.md`, порядок объявлений, пункт 1: какой C-модуль
  заменяет файл).
- Заглушки не нужны: `direction.h` не имеет includes, enum самодостаточен
  (категория 2 задач сводится к одной проверке).
- По завершении — маркер `original/src/core/direction.done` и переименование
  задачи в `.agents/tasks/core_direction_done.md`.

## Capabilities

### New Capabilities

- `porting-064-core-direction`: модуль direction — константы направлений
  Julius (enum `direction_type`: компасные направления, `DIR_8_NONE`,
  состояния фигур), верификация/завершение порта `core/direction.h` в
  `core/Direction.kt`; имя capability по соглашению `porting-NNN-<модуль>`
  (следующий номер после `porting-063-core-dir`).

### Modified Capabilities

Нет — существующие требования не меняются: `DirectionType` уже используется
потребителями (`core/Calc.kt`, `building/*`, `city/View.kt`,
`figure/Formation.kt`) без правок; C-исходники не правятся (кроме файла-
маркера).

## Impact

- **Существующий файл**: `src/main/kotlin/com/bsl90/exp/julius/core/
  Direction.kt` — верификация состава (13 членов, значения 0–11) и, при
  необходимости, добавление KDoc файла-заголовка. Единственный Kotlin-файл,
  который может быть изменён.
- **Новый маркер**: `original/src/core/direction.done` (пустой) —
  единственная допустимая правка в `original/`.
- **Задача**: `.agents/tasks/core_direction.md` →
  `.agents/tasks/core_direction_done.md`.
- **Kotlin-потребители** (справочно, не меняются): `core/Calc.kt`
  (`calcGeneralDirection`, `calcMissileShooterDirection`),
  `building/Figure.kt`, `building/ConstructionRouted.kt`,
  `building/ConstructionBuilding.kt`, `building/Barracks.kt`,
  `figure/Formation.kt`, `city/View.kt` и др. — импорт
  `com.bsl90.exp.julius.core.DirectionType` разрешается в существующий файл.
- **C-потребители** (справочно, 13 файлов: `input/scroll.c`,
  `figure/figure.h`, `city/view.c`, `map/orientation.c`,
  `map/routing_terrain.c`, `map/road_aqueduct.c`, `map/bridge.c`,
  `map/building_tiles.c`, `map/tiles.c`, `core/calc.h`, `game/orientation.c`,
  `widget/city.c`, `widget/sidebar/city.c`) — не портируются в этом change.
- **Зависимости**: нет — `direction.h` не содержит includes; enum
  самодостаточен.
- **Тесты**: не пишутся; вердикт — `mvn compile`.