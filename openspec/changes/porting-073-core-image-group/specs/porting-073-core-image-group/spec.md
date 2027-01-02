# Spec Delta

## Purpose

Модуль image_group — идентификаторы групп изображений Julius: anonymous enum
(без typedef) из `core/image_group.h` (header-only модуль) с 237 константами
(`GROUP_TERRAIN_BLACK` = 1 … `GROUP_SELECT_MISSION_BUTTON` = 254), которые
C-потребители передают в `image_group(...)` как индексы групп. Порт
`core/image_group.h` в новый `core/ImageGroup.kt` как top-level `const val`
и переезд 79 дублирующих констант из `core/Image.kt` в домашний файл.

## ADDED Requirements

### Requirement: Файл модуля `core/ImageGroup.kt` — полный порт

Весь модуль `core/image_group.h` (anonymous enum с 237 константами) SHALL
жить в одном Kotlin-файле `core/ImageGroup.kt`: KDoc файла-заголовка → 237
top-level `const val` в порядке C. Файл новый (в `core/` отсутствовал) —
создаётся с нуля (правило задачи 1 из `.agents/tasks/core_image_group.md`).
Других файлов модуля не создаётся (правило задачи 5 и замечание 4 —
содержимое `.h` не разделяется).

#### Scenario: Состав файла

- **WHEN** прочитан `core/ImageGroup.kt` после переноса
- **THEN** файл содержит KDoc файла-заголовка и все 237 констант
  C-перечисления в порядке `image_group.h`; других файлов модуля не создано

#### Scenario: Файл без заглушек

- **WHEN** прочитан `core/ImageGroup.kt` после переноса
- **THEN** ни одно объявление модуля не помечено **заглушкой** в KDoc — у
  всех реальное содержимое (полный порт, а не заглушка)

### Requirement: Константы `image_group.h`

237 членов anonymous enum `core/image_group.h:4–243` SHALL быть перенесены
как top-level `const val` (UPPER_SNAKE_CASE, как в C) с C-именами и
C-значениями. Тип — `Int` (C-значения — индексы групп изображений,
потребители используют их как аргументы `imageGroup(...)`).

#### Scenario: Полный набор констант

- **WHEN** прочитаны константы `core/ImageGroup.kt` после переноса
- **THEN** присутствуют все 237 членов C-перечисления в порядке
  `image_group.h` с верными значениями: от `GROUP_TERRAIN_BLACK` = 1 до
  `GROUP_SELECT_MISSION_BUTTON` = 254; значение каждой сверено с C-исходником

#### Scenario: Форма объявлений — `const val`, не enum

- **WHEN** сверена форма переноса с C-исходником
- **THEN** C-перечисление — голое `enum { ... };` без typedef (набор
  именованных int-констант, не тип), значения разреженные (1–254, 17
  пропусков) → каждая константа перенесена как top-level `const val`, а не
  как член `enum class`

### Requirement: Зависимости модуля

Модуль SHALL быть самодостаточным: `core/image_group.h` не содержит
includes, enum не ссылается на внешние типы — зависимостей нет, заглушки не
создаются.

#### Scenario: Проверка зависимостей

- **WHEN** сверены includes `core/image_group.h` с фактическими
  зависимостями модуля
- **THEN** includes отсутствуют (единственное содержимое — guard + enum),
  заглушки не создавались; поиск по `src/main/kotlin` подтверждает, что
  каждая константа `GROUP_*` объявлена только в `core/ImageGroup.kt`

### Requirement: Документация модуля

KDoc SHALL быть на русском: файла-заголовка (какому C-модулю соответствует —
`core/image_group.h`, header-only, `image_group.c` нет; C-потребители —
справочно) и каждой константы (C-имя, значение, ссылка на строки
`image_group.h`).

#### Scenario: KDoc членов модуля

- **WHEN** прочитан KDoc `core/ImageGroup.kt`
- **THEN** у файла-заголовка — ссылки на `core/image_group.h` (header-only)
  и C-потребители; у каждой из 237 констант — суть с C-именем и значением

### Requirement: Дубли констант в `core/Image.kt` переезжают в `ImageGroup.kt`

79 top-level `const val GROUP_*` в `core/Image.kt` (объявлены заглушкой для
`building/construction_building.c`) SHALL быть удалены из `Image.kt`: все 79
имеют точных двойников в `image_group.h` (те же имена и значения), а домашний
файл констант — `ImageGroup.kt` (`type-mapping.md`: константа живёт в файле
своего «домашнего» модуля).

#### Scenario: Дубли удалены из `Image.kt`

- **WHEN** прочитан `core/Image.kt` после переноса
- **THEN** в файле нет ни одного `const val GROUP_*`

#### Scenario: `Image.kt` сохраняет собственное содержимое

- **WHEN** прочитан `core/Image.kt` после переезда констант
- **THEN** сохранены `Image`, `ImageManager`, `imageGroup(...)` и три
  `IMAGE_FONT_*` константы без изменений

#### Scenario: Потребители не изменены

- **WHEN** выполнена сборка после переезда констант
- **THEN** 7 файлов `building/` (`ConstructionBuilding.kt`,
  `Construction.kt`, `Destruction.kt`, `Figure.kt`, `House.kt`, `Industry.kt`,
  `Warehouse.kt`) не правились и компилируются с прежними импортами
  `com.bsl90.exp.julius.core.GROUP_*` (пакет тот же)

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/core/image_group.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках. Если маркер существует до
начала переноса — работа прерывается с сообщением (правило задачи 8 и
замечание 3 из `.agents/tasks/core_image_group.md`).

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/core/image_group.done` существует, размер 0 байт

#### Scenario: Маркер отсутствует до начала

- **WHEN** выполнена предварительная проверка и
  `original/src/core/image_group.done` уже существует
- **THEN** работа прервана, о модуле сообщено пользователю (модуль уже
  обработан)

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное новое изменение — файл `image_group.done`