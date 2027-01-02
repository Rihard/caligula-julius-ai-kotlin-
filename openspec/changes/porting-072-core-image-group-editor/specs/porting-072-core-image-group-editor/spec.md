# Spec Delta

## Purpose

Модуль image_group_editor — идентификаторы групп изображений редактора
Julius: anonymous enum (без typedef) из `core/image_group_editor.h`
(header-only модуль) с 10 константами (`GROUP_EDITOR_SCENARIO_IMAGE` = 22 …
`GROUP_EDITOR_TRADE_AMOUNT` = 243), которые C-потребители передают в
`image_group(...)` как индексы групп. Порт `core/image_group_editor.h` в
новый `core/ImageGroupEditor.kt` как top-level `const val`.

## ADDED Requirements

### Requirement: Файл модуля `core/ImageGroupEditor.kt` — полный порт

Весь модуль `core/image_group_editor.h` (anonymous enum с 10 константами)
SHALL жить в одном Kotlin-файле `core/ImageGroupEditor.kt`: KDoc
файла-заголовка → 10 top-level `const val` в порядке C. Файл новый (в
`core/` отсутствовал) — создаётся с нуля (правило задачи 1 из
`.agents/tasks/core_image_group_editor.md`). Других файлов модуля не
создаётся.

#### Scenario: Состав файла

- **WHEN** прочитан `core/ImageGroupEditor.kt` после переноса
- **THEN** файл содержит KDoc файла-заголовка и все 10 констант C-перечисления
  в порядке `image_group_editor.h`; других файлов модуля не создано

#### Scenario: Файл без заглушек

- **WHEN** прочитан `core/ImageGroupEditor.kt` после переноса
- **THEN** ни одно объявление модуля не помечено **заглушкой** в KDoc — у
  всех реальное содержимое (полный порт, а не заглушка)

### Requirement: Константы `image_group_editor.h`

10 членов anonymous enum `core/image_group_editor.h:4–15` SHALL быть
перенесены как top-level `const val` (UPPER_SNAKE_CASE, как в C) с C-именами
и C-значениями. Тип — `Int` (C-значения — индексы групп изображений,
потребители используют их как аргументы `image_group(...)`).

#### Scenario: Полный набор констант

- **WHEN** прочитаны константы `core/ImageGroupEditor.kt` после переноса
- **THEN** присутствуют все 10 членов C-перечисления в порядке
  `image_group_editor.h` с верными значениями: `GROUP_EDITOR_SCENARIO_IMAGE`
  = 22, `GROUP_EDITOR_BUILDING_CROPS` = 23, `GROUP_EDITOR_EMPIRE_MAP` = 47,
  `GROUP_EDITOR_SIDE_PANEL` = 80, `GROUP_EDITOR_RESOURCE_ICONS` = 129,
  `GROUP_EDITOR_EMPIRE_PANELS` = 172, `GROUP_EDITOR_EMPIRE_RESOURCES` = 173,
  `GROUP_EDITOR_BUILDING_NATIVE` = 183, `GROUP_EDITOR_EMPIRE_FOREIGN_CITY` =
  223, `GROUP_EDITOR_TRADE_AMOUNT` = 243

#### Scenario: Форма объявлений — `const val`, не enum

- **WHEN** сверена форма переноса с C-исходником
- **THEN** C-перечисление — голое `enum { ... };` без typedef (набор
  именованных int-констант, не тип), значения разреженные (22–243) → каждая
  константа перенесена как top-level `const val`, а не как член `enum class`

### Requirement: Зависимости модуля

Модуль SHALL быть самодостаточным: `core/image_group_editor.h` не содержит
includes, enum не ссылается на внешние типы — зависимостей нет, заглушки не
создаются. Kotlin-потребителей у модуля пока нет (C-потребители — 10 файлов
редактора, не портированы).

#### Scenario: Проверка зависимостей

- **WHEN** сверены includes `core/image_group_editor.h` с фактическими
  зависимостями модуля
- **THEN** includes отсутствуют (единственное содержимое — guard + enum),
  заглушки не создавались; поиск по `src/main/kotlin` подтверждает, что
  каждая константа `GROUP_EDITOR_*` объявлена только в
  `core/ImageGroupEditor.kt`

### Requirement: Документация модуля

KDoc SHALL быть на русском: файла-заголовка (какому C-модулю соответствует —
`core/image_group_editor.h`, header-only, `image_group_editor.c` нет;
C-потребители — справочно) и каждой константы (C-имя, значение, ссылка на
строки `image_group_editor.h`; у констант, дублирующих значения
`image_group.h`, — пометка о дубле).

#### Scenario: KDoc членов модуля

- **WHEN** прочитан KDoc `core/ImageGroupEditor.kt`
- **THEN** у файла-заголовка — ссылки на `core/image_group_editor.h`
  (header-only) и C-потребители; у каждой из 10 констант — суть с C-именем и
  значением; у констант с дублем в `image_group.h` (например,
  `GROUP_EDITOR_EMPIRE_MAP` = 47 ↔ `GROUP_EMPIRE_MAP` = 47) — пометка о
  совпадении значения

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/core/image_group_editor.done` — маркер обработки модуля;
единственная допустимая правка в оригинальных исходниках. Если маркер
существует до начала переноса — работа прерывается с сообщением (правило
задачи 3 из `.agents/tasks/core_image_group_editor.md`).

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/core/image_group_editor.done` существует, размер
  0 байт

#### Scenario: Маркер отсутствует до начала

- **WHEN** выполнена предварительная проверка и
  `original/src/core/image_group_editor.done` уже существует
- **THEN** работа прервана, о модуле сообщено пользователю (модуль уже
  обработан)

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное новое изменение — файл `image_group_editor.done`