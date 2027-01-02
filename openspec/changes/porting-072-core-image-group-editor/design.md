# Design

## Context

См. proposal.md — Why. Состояние на момент планирования:

- `original/src/core/image_group_editor.h` — 17 строк, **header-only**
  (`image_group_editor.c` у модуля нет): include-guard + anonymous enum
  **без typedef** (`image_group_editor.h:4–15`) с 10 членами:
  `GROUP_EDITOR_SCENARIO_IMAGE` = 22, `GROUP_EDITOR_BUILDING_CROPS` = 23,
  `GROUP_EDITOR_EMPIRE_MAP` = 47, `GROUP_EDITOR_SIDE_PANEL` = 80,
  `GROUP_EDITOR_RESOURCE_ICONS` = 129, `GROUP_EDITOR_EMPIRE_PANELS` = 172,
  `GROUP_EDITOR_EMPIRE_RESOURCES` = 173, `GROUP_EDITOR_BUILDING_NATIVE` =
  183, `GROUP_EDITOR_EMPIRE_FOREIGN_CITY` = 223, `GROUP_EDITOR_TRADE_AMOUNT`
  = 243. Includes — **нет**; enum самодостаточен (члены — числовые
  константы, ссылок на внешние типы нет).
- `src/main/kotlin/com/bsl90/exp/julius/core/ImageGroupEditor.kt` —
  **отсутствует** (в `core/` — `Image.kt` и др.; `ImageGroupEditor.kt` нет,
  Kotlin-потребителей у модуля нет).
- `original/src/core/image_group_editor.done` отсутствует (`.done` в `core` —
  backtrace, buffer, calc, config, dir, direction, encoding*, file,
  hotkey_config).
- C-потребители модуля (справочно, 10 файлов, все — код редактора;
  используют константы как аргументы `image_group(...)`):
  `window/editor/attributes.c`, `window/editor/empire.c`,
  `window/editor/requests.c`, `window/editor/demand_changes.c`,
  `window/editor/price_changes.c`, `editor/tool.c`, `map/natives.c`,
  `game/file_editor.c`, `widget/sidebar/editor.c`,
  `widget/map_editor_tool.c`.
- Семантика значений: индексы групп изображений в общем пространстве
  `core/image_group.h` (237 членов, header-only, ещё не портирован). 7 из 10
  констант дублируют члены `image_group.h` с теми же значениями
  (`GROUP_EMPIRE_MAP` = 47, `GROUP_RESOURCE_ICONS` = 129,
  `GROUP_EMPIRE_PANELS` = 172, `GROUP_EMPIRE_RESOURCES` = 173,
  `GROUP_BUILDING_NATIVE` = 183, `GROUP_EMPIRE_FOREIGN_CITY` = 223,
  `GROUP_TRADE_AMOUNT` = 243); 22/23 совпадают по значению с
  `GROUP_BUILDING_MARKET`/`GROUP_BUILDING_WELL` (в контексте редактора —
  другие изображения тех же слотов); 80 — пропуск в `image_group.h` (между
  `GROUP_BUILDING_WHARF` = 79 и `GROUP_BUILDING_ENGINEERS_POST` = 81).
- Соглашения — скилл `convert-c-to-kotlin` (`module-conventions.md`: один
  C-модуль — один `.kt`; порядок объявлений — пункт 1: KDoc файла-заголовка;
  константы — `UPPER_SNAKE_CASE`; KDoc на русском; `mvn compile` — вердикт;
  `type-mapping.md`: «разреженные перечисления … объяви `const val` для
  реально нужных значений и запиши в KDoc общее количество»;
  `stubs-and-markers.md`: порядок заглушки зависимости) и прецеденты
  `porting-064-core-direction` (header-only anonymous enum), `porting-063`
  (`core/Dir.kt` — top-level `const val NOT_LOCALIZED`/`MAY_BE_LOCALIZED`
  из anonymous enum `dir.h`).

## Goals / Non-Goals

**Goals:**

- Перенести все 10 членов anonymous enum `image_group_editor.h` в один
  Kotlin-файл `core/ImageGroupEditor.kt`: имена, значения (22–243) и порядок
  как в C.
- Форма объявлений — top-level `const val` (D2): C-перечисление без typedef —
  набор именованных int-констант, не тип.
- KDoc файла-заголовка и каждой константы (включая пометки о дублях
  `image_group.h`) — точка входа для будущих Kotlin-потребителей (порт
  `window/editor/*`, `editor/tool.c` и др.).
- Маркер `image_group_editor.done` + переименование файла задачи.

**Non-Goals:**

- Не портировать C-потребителей (10 файлов редактора) — только модуль.
- Не портировать `core/image_group.h` (237 членов, header-only) — отдельный
  модуль в очереди; дубли значений фиксируются только в KDoc.
- Не создавать заглушки зависимостей — includes у `image_group_editor.h`
  нет (D4).
- Не писать тесты — вердикт `mvn compile`.
- Не править C-исходники (кроме маркера `.done`).
- Не править KDoc существующих файлов: Kotlin-потребителей у модуля нет,
  `Image.kt` не меняется.

## Decisions

### D1. Домашний файл — `core/ImageGroupEditor.kt`, новый файл

`image_group_editor.h` в PascalCase даёт `ImageGroupEditor` — конфликта со
стандартными именами Kotlin и с соседним `core/Image.kt` нет (`ImageGroupEditor`
≠ `Image`), исключение именования не нужно. Файл новый: `ImageGroupEditor.kt`
в `core/` отсутствует, переписывать нечего (правила задач 1–3 из
`.agents/tasks/core_image_group_editor.md` — случай «файла нет» → правило
задачи 1: перенести код).

### D2. Форма переноса — top-level `const val`, не `enum class`

C-перечисление — голое `enum { ... };` **без typedef** (`image_group_editor.h:4`):
в C это 10 именованных int-констант в области видимости includer'ов, а не
тип — ни одна функция не возвращает его, ни одна переменная не объявлена
этим типом; потребители используют их как аргументы `image_group(...)`
(Int-контекст). Значения разреженные (22, 23, 47, 80, 129, 172, 173, 183,
223, 243). `type-mapping.md`: «разреженные перечисления … либо переноси всё,
либо не заводи `enum` вовсе: объяви `const val` … и запиши в KDoc общее
количество». Прецеденты: `core/Dir.kt` — top-level `const val
NOT_LOCALIZED`/`MAY_BE_LOCALIZED` из anonymous enum `dir.h`;
`porting-064-core-direction` D2 — там `enum class DirectionType(val value:
Int)` выбран именно потому, что `direction.h` имеет **typedef**
(`typedef enum { ... } direction_type;`) и C-функции возвращают его как
значение; здесь typedef нет.

Имена — как в C, `UPPER_SNAKE_CASE` (`module-conventions.md`: «константы —
`UPPER_SNAKE_CASE`»): `const val GROUP_EDITOR_SCENARIO_IMAGE = 22` и т.д.
Тип — `Int` (инференция из литерала; C-значения — индексы групп).

- **Альтернатива: `enum class ImageGroupEditor(val value: Int)`** — отклонена:
  C-перечисление без typedef не тип; потребителям нужен Int-аргумент
  `imageGroup(...)` (с enum — `.value` на каждом вызове); разреженные
  значения 22–243 — ровно тот случай, для которого `type-mapping.md`
  предписывает `const val`; будущий порт соседнего `core/image_group.h`
  (237 членов, тоже голое anonymous enum) пойдёт той же формой —
  консистентность двух заголовков одного пространства групп.

### D3. KDoc файла-заголовка и каждой константы

`module-conventions.md`, порядок объявлений, пункт 1: KDoc файла-заголовка
(что это за модуль, какие `.h`/`.c` он заменяет). Состав:

- **Файл-заголовок**: C-модуль `core/image_group_editor.h` (header-only,
  `image_group_editor.c` нет); что модуль — идентификаторы групп изображений
  редактора; C-потребители — 10 файлов (справочно); стиль — по образцу KDoc
  файла-заголовка `core/Dir.kt`/`core/Direction.kt`.
- **Каждая константа**: суть с C-именем и значением, ссылка на строки
  `image_group_editor.h:5–14`; у констант с дублем в `image_group.h` —
  пометка о совпадении значения (7 точных дублей имён без префикса + 22/23
  + пропуск 80 — см. Context).

### D4. Зависимостей нет — заглушки не создаются

`image_group_editor.h` не содержит includes; enum самодостаточен (члены —
числовые константы, ссылок на внешние типы нет). Категория 2 задач
(«зависимости и заглушки») сводится к одной read-only проверке (таска 2.1);
таска создания заглушек не нужна (прецедент `porting-064-core-direction`,
D4).

### D5. Верификация состава — построчная сверка с `image_group_editor.h`

Порядок проверки (таска 3.1): 10 членов построчно против
`image_group_editor.h:5–14` (имя, значение, порядок); KDoc файла-заголовка
(D3); KDoc каждой константы (D3). Финальный вердикт — `mvn compile`
(таска 4.1): подтверждает, что файл компилируется и не конфликтует с
существующими объявлениями пакета `core` (Kotlin-потребителей у модуля нет —
иная проверка невозможна).

## Risks / Trade-offs

- [Константы без потребителей] Kotlin-потребителей у модуля нет — компиляция
  подтверждает только отсутствие конфликтов имён, но не семантику →
  приемлемо: верификация — построчная сверка с C (D5); семантика значений
  (индексы групп) фиксируется в KDoc для будущих потребителей.
- [Дубли значений с `image_group.h`] 7 констант дублируют значения
  `image_group.h` под другими именами; при порте `image_group.h` возможны
  коллизии имён в пакете `core` (например, будущий `GROUP_EMPIRE_MAP` vs
  `GROUP_EDITOR_EMPIRE_MAP` — имена разные, коллизии нет) → приемлемо:
  имена всех 10 констант несут префикс `GROUP_EDITOR_`, пересечений с
  `GROUP_*`-именами `image_group.h` нет; пометки о дублях — в KDoc.
- [Форма `const val` может не совпасть с будущим решением для
  `image_group.h`] Если будущий порт `image_group.h` выберет `enum class`,
  два соседних заголовка одного пространства групп будут иметь разные формы
  → приемлемо: `type-mapping.md` прямо предписывает `const val` для
  разреженных перечислений; решение для `image_group.h` (237 членов)
  принимается в своём change.

## Migration Plan

Порядок тасок (последовательно, каждая сразу помечается `- [x]`): проверки
(маркер `image_group_editor.done`, состояние `ImageGroupEditor.kt`,
зависимости) → создание `core/ImageGroupEditor.kt` → `mvn compile` → маркер
`image_group_editor.done` → переименование задачи в
`core_image_group_editor_done.md`. Откат: удалить `ImageGroupEditor.kt`,
удалить `image_group_editor.done`, вернуть имя файла задачи — других правок
нет.