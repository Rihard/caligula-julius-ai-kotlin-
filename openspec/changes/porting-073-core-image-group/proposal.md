# Proposal

## Why

Продолжается перенос игры Julius с C на Kotlin модуль за модулем (задача
`.agents/tasks/core_image_group.md`). Модуль `core/image_group` —
**header-only** модуль (245 строк, `image_group.c` нет): anonymous enum
(без typedef) с 237 константами — идентификаторами групп изображений игры
(`GROUP_TERRAIN_BLACK` = 1 … `GROUP_SELECT_MISSION_BUTTON` = 254), которые
C-потребители передают в `image_group(...)` (`core/image.h:79`) как индексы
групп. Includes — **нет**, enum самодостаточен (члены — числовые константы,
ссылок на внешние типы нет) → зависимостей и заглушек нет. Kotlin-файл
`core/ImageGroup.kt` **отсутствует** (маркер
`original/src/core/image_group.done` отсутствует) — это новый файл, не
перепись заглушки. Особость модуля: 79 констант `GROUP_*` уже объявлены
раньше — заглушкой в `core/Image.kt` (только те, что использует
`building/construction_building.c`); полный порт всех 237 в том же пакете
даст конфликт переобъявлений → 79 дублей из `Image.kt` переезжают в
домашний файл `ImageGroup.kt`. Прецеденты header-only anonymous enum —
`porting-072-core-image-group-editor` (`ImageGroupEditor.kt`, 10 констант
того же пространства групп) и `porting-063-core-dir` (`Dir.kt`).

## What Changes

- Создать `src/main/kotlin/com/bsl90/exp/julius/core/ImageGroup.kt` —
  полный порт `core/image_group.h` (245 строк) в одном файле: KDoc
  файла-заголовка + 237 top-level `const val` (UPPER_SNAKE_CASE, C-значения
  1–254 сохранены, порядок как в C). Форма — `const val`, а не `enum class`:
  C-перечисление **без typedef** (голый `enum { ... };` — набор именованных
  int-констант, не тип: ни одна функция не возвращает его, ни одна переменная
  не объявлена этим типом), значения разреженные (17 пропусков: 18, 80, 93,
  113, 144, 167, 177–178, 180–182, 186–188, 203, 224, 249), потребители
  используют их как Int-аргументы `imageGroup(...)` (`type-mapping.md`:
  «разреженные перечисления … объяви `const val`»; прецеденты
  `core/Dir.kt`, `core/ImageGroupEditor.kt`).
- Убрать из `core/Image.kt` 79 top-level `const val GROUP_*` (строки 50–291:
  KDoc-блок «Константы групп изображений зданий» + объявления) — все 79
  существуют в `image_group.h` с теми же именами и значениями; домашний файл
  констант — `image_group.h` → `ImageGroup.kt` (`type-mapping.md`:
  «Константа, общая для многих модулей → `const val` в файле своего
  "домашнего" модуля»). `Image.kt` сохраняет `Image`, `ImageManager`,
  `imageGroup(...)` и три `IMAGE_FONT_*` константы (владелец — `image.h`).
  Потребители (7 файлов `building/`) импортируют
  `com.bsl90.exp.julius.core.GROUP_*` — пакет тот же, импорты остаются
  валидными, правок не требуют.
- Заглушки зависимостей **не создаются**: includes у `image_group.h` нет
  (единственное содержимое — include-guard + enum), категория задач
  «зависимости и заглушки» сводится к одной read-only проверке.
- По завершении — маркер `original/src/core/image_group.done` и
  переименование задачи в `.agents/tasks/core_image_group_done.md`.

## Capabilities

### New Capabilities

- `porting-073-core-image-group`: модуль image_group — идентификаторы групп
  изображений игры (237 констант anonymous enum `core/image_group.h`,
  header-only), перенос в `core/ImageGroup.kt` как top-level `const val` +
  переезд 79 дублей констант из `core/Image.kt`; имя capability по
  соглашению `porting-NNN-<модуль>` (следующий номер после
  `porting-072-core-image-group-editor`).

### Modified Capabilities

Нет — существующие требования не меняются: C-исходники не правятся (кроме
файла-маркера); `building-*` спеки упоминают константы `GROUP_*` только как
потребители (имена и значения не меняются, переезжает только файл
объявления); `core/Image.kt` теряет лишь дубли объявлений, его собственное
содержимое (`Image`, `ImageManager`, `imageGroup`, `IMAGE_FONT_*`) не
меняется.

## Impact

- **Новый файл модуля**: `src/main/kotlin/com/bsl90/exp/julius/core/ImageGroup.kt`
  — полный порт `image_group.h` (245 строк); имя — C-имя в CamelCase,
  исключений именования нет (конфликта с `Image.kt` нет: `ImageGroup` ≠
  `Image`; с `ImageGroupEditor.kt` нет: имена разные).
- **Правка существующего файла**: `core/Image.kt` — удаление блока 79
  `const val GROUP_*` (строки 50–291); единственная правка файла,
  семантика `Image.kt` не меняется.
- **Новый маркер**: `original/src/core/image_group.done` (пустой) —
  единственная допустимая правка в `original/`.
- **Задача**: `.agents/tasks/core_image_group.md` →
  `.agents/tasks/core_image_group_done.md`.
- **Зависимости**: нет — includes у `image_group.h` отсутствуют, enum
  самодостаточен; заглушки не создаются.
- **C-потребители** (справочно, 20 файлов: `graphics/rich_text.c`,
  `graphics/scrollbar.c`, `window/advisors.c`, `window/building_info.c`,
  `window/cck_selection.c`, `window/config.c`, `window/empire.c`,
  `window/file_dialog.c`, `window/hold_festival.c`, `window/hotkey_config.c`,
  `window/hotkey_editor.c`, `window/message_dialog.c`, `window/message_list.c`,
  `window/mission_briefing.c`, `window/mission_selection.c`,
  `window/new_career.c`, `window/plain_message_dialog.c`,
  `window/popup_dialog.c`, `window/resource_settings.c`,
  `window/trade_opened.c` + объявление `image_group(int group)` в
  `core/image.h:79`) — не портируются в этом change.
- **Kotlin-потребители** (справочно, 7 файлов `building/`:
  `ConstructionBuilding.kt`, `Construction.kt`, `Destruction.kt`,
  `Figure.kt`, `House.kt`, `Industry.kt`, `Warehouse.kt`) — используют
  константы через явные импорты `com.bsl90.exp.julius.core.GROUP_*`; после
  переезда объявлений импорты не меняются (тот же пакет).
- **Семантика значений** (справочно, для KDoc): значения — индексы групп
  изображений; 10 из 237 дублируются в `image_group_editor.h` под именами с
  префиксом `GROUP_EDITOR_` (47, 129, 172, 173, 183, 223, 243 — точные
  дубли; 22/23 — совпадение по значению с `GROUP_BUILDING_MARKET`/
  `GROUP_BUILDING_WELL`); 17 пропусков значений зафиксированы в KDoc
  файла-заголовка.
- **Тесты**: не пишутся; вердикт — `mvn compile` (заодно доказывает, что
  конфликт переобъявлений с `Image.kt` разрешён).