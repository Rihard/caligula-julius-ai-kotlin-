# Proposal

## Why

Продолжается перенос игры Julius с C на Kotlin модуль за модулем (задача
`.agents/tasks/core_image_group_editor.md`). Модуль `core/image_group_editor`
— **header-only** модуль (17 строк, `image_group_editor.c` нет): anonymous
enum (без typedef) с 10 константами — идентификаторами групп изображений
редактора (`GROUP_EDITOR_SCENARIO_IMAGE` = 22 … `GROUP_EDITOR_TRADE_AMOUNT`
= 243), которые C-потребители передают в `image_group(...)` как индексы
групп. Includes — **нет**, enum самодостаточен (члены — числовые константы,
ссылок на внешние типы нет) → зависимостей и заглушек нет. Kotlin-файл
`core/ImageGroupEditor.kt` **отсутствует** (в `core/` есть только `Image.kt`,
маркер `original/src/core/image_group_editor.done` отсутствует) — это новый
файл, не перепись заглушки. Kotlin-потребителей у модуля пока нет (C-потребители
— 10 файлов редактора: `window/editor/*`, `editor/tool.c`, `map/natives.c`,
`game/file_editor.c`, `widget/sidebar/editor.c`, `widget/map_editor_tool.c` —
не портированы). Прецедент header-only модуля — `porting-064-core-direction`
(`direction.h` — тоже header-only anonymous enum).

## What Changes

- Создать `src/main/kotlin/com/bsl90/exp/julius/core/ImageGroupEditor.kt` —
  полный порт `core/image_group_editor.h` (17 строк) в одном файле: KDoc
  файла-заголовка + 10 top-level `const val` (UPPER_SNAKE_CASE, C-значения
  22–243 сохранены, порядок как в C). Форма — `const val`, а не `enum class`:
  C-перечисление **без typedef** (голый `enum { ... };` — набор именованных
  int-констант, не тип: ни одна функция не возвращает его, ни одна переменная
  не объявлена этим типом), значения разреженные (22, 23, 47, 80, 129, 172,
  173, 183, 223, 243), потребители используют их как Int-аргументы
  `image_group(...)` (`type-mapping.md`: «разреженные перечисления … объяви
  `const val`»; прецедент `NOT_LOCALIZED`/`MAY_BE_LOCALIZED` в `core/Dir.kt`).
- Заглушки зависимостей **не создаются**: includes у `image_group_editor.h`
  нет (единственное содержимое — include-guard + enum), категория задач
  «зависимости и заглушки» сводится к одной read-only проверке.
- По завершении — маркер `original/src/core/image_group_editor.done` и
  переименование задачи в `.agents/tasks/core_image_group_editor_done.md`.

## Capabilities

### New Capabilities

- `porting-072-core-image-group-editor`: модуль image_group_editor —
  идентификаторы групп изображений редактора (10 констант anonymous enum
  `core/image_group_editor.h`, header-only), перенос в
  `core/ImageGroupEditor.kt` как top-level `const val`; имя capability по
  соглашению `porting-NNN-<модуль>` (следующий номер после
  `porting-071-core-hotkey-config`).

### Modified Capabilities

Нет — существующие требования не меняются: C-исходники не правятся (кроме
файла-маркера); Kotlin-потребителей у модуля пока нет; `core/Image.kt`
(`image_group` — будущий потребитель констант) не меняется.

## Impact

- **Новый файл модуля**: `src/main/kotlin/com/bsl90/exp/julius/core/ImageGroupEditor.kt`
  — полный порт `image_group_editor.h` (17 строк); имя — C-имя в CamelCase,
  исключений именования нет (конфликта с `Image.kt` нет: `ImageGroupEditor`
  ≠ `Image`).
- **Новый маркер**: `original/src/core/image_group_editor.done` (пустой) —
  единственная допустимая правка в `original/`.
- **Задача**: `.agents/tasks/core_image_group_editor.md` →
  `.agents/tasks/core_image_group_editor_done.md`.
- **Зависимости**: нет — includes у `image_group_editor.h` отсутствуют, enum
  самодостаточен; заглушки не создаются.
- **C-потребители** (справочно, 10 файлов: `window/editor/attributes.c`,
  `window/editor/empire.c`, `window/editor/requests.c`,
  `window/editor/demand_changes.c`, `window/editor/price_changes.c`,
  `editor/tool.c`, `map/natives.c`, `game/file_editor.c`,
  `widget/sidebar/editor.c`, `widget/map_editor_tool.c` — все используют
  константы как аргументы `image_group(...)`) — не портируются в этом change.
- **Семантика значений** (справочно, для KDoc): значения — индексы групп
  изображений в общем пространстве `image_group.h`; 7 из 10 дублируют
  константы `image_group.h` с теми же значениями (`GROUP_EMPIRE_MAP` = 47,
  `GROUP_RESOURCE_ICONS` = 129, `GROUP_EMPIRE_PANELS` = 172,
  `GROUP_EMPIRE_RESOURCES` = 173, `GROUP_BUILDING_NATIVE` = 183,
  `GROUP_EMPIRE_FOREIGN_CITY` = 223, `GROUP_TRADE_AMOUNT` = 243), 22/23
  совпадают по значению с `GROUP_BUILDING_MARKET`/`GROUP_BUILDING_WELL`
  (контекст редактора — другие изображения тех же слотов), 80 — пропуск в
  `image_group.h` (между `GROUP_BUILDING_WHARF` = 79 и
  `GROUP_BUILDING_ENGINEERS_POST` = 81).
- **Тесты**: не пишутся; вердикт — `mvn compile`.