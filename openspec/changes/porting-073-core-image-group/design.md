# Design

## Context

См. proposal.md — Why. Состояние на момент планирования:

- `original/src/core/image_group.h` — 245 строк, **header-only**
  (`image_group.c` у модуля нет): include-guard + anonymous enum **без
  typedef** (`image_group.h:4–243`) с 237 членами: `GROUP_TERRAIN_BLACK` = 1
  … `GROUP_SELECT_MISSION_BUTTON` = 254. Значения разреженные: 17 пропусков
  (18, 80, 93, 113, 144, 167, 177, 178, 180, 181, 182, 186, 187, 188, 203,
  224, 249), дублей значений нет. Includes — **нет**; enum самодостаточен
  (члены — числовые константы, ссылок на внешние типы нет).
- `src/main/kotlin/com/bsl90/exp/julius/core/ImageGroup.kt` —
  **отсутствует** (в `core/` — `ImageGroupEditor.kt`, `Image.kt` и др.;
  Kotlin-потребителей у модуля нет).
- `original/src/core/image_group.done` отсутствует (`.done` в `core` —
  backtrace, buffer, calc, config, dir, direction, encoding*, file,
  hotkey_config, image_group_editor).
- `src/main/kotlin/com/bsl90/exp/julius/core/Image.kt` — 340 строк:
  `Image` (data class, заглушка), `ImageManager` (заглушка), `imageGroup(...)`
  (заглушка `core/image.c`), блок **79 top-level `const val GROUP_*`**
  (строки 50–291, KDoc «Константы групп изображений зданий … только те, что
  использует `building/construction_building.c`») и три `IMAGE_FONT_*`
  константы (владелец — `image.h`). Все 79 `GROUP_*` имеют точных двойников
  в `image_group.h` (те же имена и значения — сверено поимённо). Потребители:
  7 файлов `building/` (`ConstructionBuilding.kt`, `Construction.kt`,
  `Destruction.kt`, `Figure.kt`, `House.kt`, `Industry.kt`,
  `Warehouse.kt`) с явными импортами `com.bsl90.exp.julius.core.GROUP_*`.
- C-потребители модуля (справочно, 20 файлов): `graphics/rich_text.c`,
  `graphics/scrollbar.c`, `window/advisors.c`, `window/building_info.c`,
  `window/cck_selection.c`, `window/config.c`, `window/empire.c`,
  `window/file_dialog.c`, `window/hold_festival.c`, `window/hotkey_config.c`,
  `window/hotkey_editor.c`, `window/message_dialog.c`, `window/message_list.c`,
  `window/mission_briefing.c`, `window/mission_selection.c`,
  `window/new_career.c`, `window/plain_message_dialog.c`,
  `window/popup_dialog.c`, `window/resource_settings.c`,
  `window/trade_opened.c`; объявление `image_group(int group)` —
  `core/image.h:79`.
- Соглашения — скилл `convert-c-to-kotlin` (`module-conventions.md`: один
  C-модуль — один `.kt`; порядок объявлений — пункт 1: KDoc файла-заголовка;
  константы — `UPPER_SNAKE_CASE`; KDoc на русском; `mvn compile` — вердикт;
  `type-mapping.md`: «разреженные перечисления … объяви `const val`» и
  «константа, общая для многих модулей → `const val` в файле своего
  "домашнего" модуля»; `stubs-and-markers.md`: порядок заглушки зависимости)
  и прецеденты `porting-072-core-image-group-editor` (`ImageGroupEditor.kt` —
  10 констант того же пространства групп), `porting-063-core-dir`
  (`core/Dir.kt` — top-level `const val` из anonymous enum `dir.h`).

## Goals / Non-Goals

**Goals:**

- Перенести все 237 членов anonymous enum `image_group.h` в один
  Kotlin-файл `core/ImageGroup.kt`: имена, значения (1–254) и порядок как в C.
- Форма объявлений — top-level `const val` (D2): C-перечисление без typedef —
  набор именованных int-констант, не тип.
- Разрешить конфликт переобъявлений: 79 дублей `GROUP_*` переезжают из
  `core/Image.kt` в домашний файл `ImageGroup.kt` (D3), потребители
  `building/` не меняются.
- KDoc файла-заголовка и каждой константы — точка входа для будущих
  Kotlin-потребителей (порт `window/*`, `graphics/*` и др.).
- Маркер `image_group.done` + переименование файла задачи.

**Non-Goals:**

- Не портировать C-потребителей (20 файлов) и `core/image.c`/`image.h` —
  только модуль; `imageGroup(...)` в `Image.kt` остаётся заглушкой.
- Не создавать заглушки зависимостей — includes у `image_group.h` нет (D4).
- Не писать тесты — вердикт `mvn compile`.
- Не править C-исходники (кроме маркера `.done`).
- Не менять семантику `Image.kt`: удаляются только 79 дублей объявлений;
  `Image`, `ImageManager`, `imageGroup(...)`, `IMAGE_FONT_*` и их KDoc —
  без изменений.
- Не enrichить KDoc перенесённых констант справкой о C-потребителях по
  образцу `ImageGroupEditor.kt` (там это было возможно — 10 констант; здесь
  237): KDoc константы — суть + C-имя + значение + ссылка на строки
  `image_group.h`.

## Decisions

### D1. Домашний файл — `core/ImageGroup.kt`, новый файл

`image_group.h` в PascalCase даёт `ImageGroup` — конфликта со стандартными
именами Kotlin и с соседями нет (`ImageGroup` ≠ `Image`, ≠
`ImageGroupEditor`), исключение именования не нужно. Файл новый:
`ImageGroup.kt` в `core/` отсутствует, переписывать нечего (правила задач
1–3 из `.agents/tasks/core_image_group.md` — случай «файла нет» → правило
задачи 1: перенести код).

### D2. Форма переноса — top-level `const val`, не `enum class`

C-перечисление — голое `enum { ... };` **без typedef** (`image_group.h:4`):
в C это 237 именованных int-констант в области видимости includer'ов, а не
тип — ни одна функция не возвращает его, ни одна переменная не объявлена
этим типом; потребители используют их как аргументы `image_group(...)`
(Int-контекст). Значения разреженные (1–254, 17 пропусков).
`type-mapping.md`: «разреженные перечисления … либо переноси всё, либо не
заводи `enum` вовсе: объяви `const val` … и запиши в KDoc общее
количество». Прецеденты: `core/ImageGroupEditor.kt` (D2 того change —
identical reasoning для 10 констант того же пространства); `core/Dir.kt` —
top-level `const val NOT_LOCALIZED`/`MAY_BE_LOCALIZED` из anonymous enum
`dir.h`; `porting-064-core-direction` D2 — там `enum class DirectionType`
выбран именно потому, что `direction.h` имеет **typedef**; здесь typedef нет.

Имена — как в C, `UPPER_SNAKE_CASE` (`module-conventions.md`: «константы —
`UPPER_SNAKE_CASE`»): `const val GROUP_TERRAIN_BLACK = 1` и т.д. Тип —
`Int` (инференция из литерала; C-значения — индексы групп).

- **Альтернатива: `enum class ImageGroup(val value: Int)`** — отклонена:
  C-перечисление без typedef не тип; потребителям нужен Int-аргумент
  `imageGroup(...)` (с enum — `.value` на каждом вызове); 79 существующих
  объявлений в `Image.kt` — уже `const val` (переход на enum class потребовал
  бы правок 7 файлов `building/`); разреженные значения 1–254 — ровно тот
  случай, для которого `type-mapping.md` предписывает `const val`;
  консистентность с `ImageGroupEditor.kt` и `Dir.kt`.
- **Альтернатива: перенести только востребованные значения** (буквальное
  чтение «объяви `const val` для реально нужных значений») — отклонена:
  правила задачи 5 и замечание 4 `.agents/tasks/core_image_group.md`
  требуют всё содержимое `.h` в одном файле; 79 из 237 уже востребованы
  Kotlin-кодом; остальные — справочный словарь групп для будущих портов
  `window/*`, `graphics/*`.

### D3. Конфликт с `Image.kt` — 79 дублей переезжают в `ImageGroup.kt`

`Image.kt` объявляет 79 `const val GROUP_*` в том же пакете
`com.bsl90.exp.julius.core`. Два top-level `const val` с одинаковым именем в
одном пакете — ошибка переобъявления при компиляции, поэтому полный порт в
`ImageGroup.kt` требует, чтобы дубли исчезли из `Image.kt`.

Разрешение — переезд в домашний файл: `type-mapping.md`: «Константа, общая
для многих модулей → `const val` в файле своего "домашнего" модуля, оттуда
импортируется». Домашний модуль всех 79 констант — `image_group.h` (KDoc
`Image.kt` сам так говорит: «`GROUP_BUILDING_*` из `core/image_group.h`»).
Значения и имена во всех 79 совпадают с C (сверено поимённо) — переезд не
меняет ни одного значения, KDoc-строки `Image.kt` не теряют информации
(одна строка сути на константу → fuller KDoc в `ImageGroup.kt`).

- **Альтернатива: оставить 79 в `Image.kt`, в `ImageGroup.kt` добавить
  только остальные 158** — отклонена: нарушает правила задачи 5 и замечание 4
  (содержимое `.h` — в одном файле); константы остаются размазаны по двум
  файлам одного пространства групп.
- **Альтернатива: `@file:JvmName` / вложенный object** — отклонены: object
  `ImageGroup.GROUP_*` сломал бы 79 существующих импортов и форму
  `const val` (D2); переименование — потеря C-имён.
- Потребители не страдают: 7 файлов `building/` импортируют
  `com.bsl90.exp.julius.core.GROUP_*` — пакет объявлений не меняется
  (переезд между файлами того же пакета), импорты остаются валидными без
  правок.

### D4. Зависимостей нет — заглушки не создаются

`image_group.h` не содержит includes; enum самодостаточен (члены — числовые
константы, ссылок на внешние типы нет). Категория 2 задач
«зависимости и заглушки» сводится к одной read-only проверке (таска 2.1);
таска создания заглушек не нужна (прецедент `porting-072-core-image-group-editor`,
D4).

### D5. Верификация состава — построчная сверка с `image_group.h`

Порядок проверки (таски 3.1–3.2): 237 членов построчно против
`image_group.h:5–242` (имя, значение, порядок); KDoc файла-заголовка (D3
proposal); KDoc каждой константы. Финальный вердикт — `mvn compile`
(таска 4.1): подтверждает, что файл компилируется и что конфликт
переобъявлений с `Image.kt` разрешён (Kotlin-потребителей у модуля нет —
иная проверка невозможна; 79 перенесённых констант компилируются в составе
`ImageGroup.kt` и импортируются `building/`-файлами без правок).

## Risks / Trade-offs

- [237 констант без Kotlin-потребителей у модуля] Компиляция подтверждает
  только отсутствие конфликтов имён, но не семантику → приемлемо:
  верификация — построчная сверка с C (D5); семантика значений (индексы
  групп) фиксируется в KDoc для будущих потребителей.
- [Объём KDoc] 237 KDoc-блоков — риск формальных/одинаковых описаний →
  приемлемо: KDoc константы компактен (суть + C-имя + значение + строка
  `image_group.h`), образцы — `ImageGroupEditor.kt`; enrichment по
  C-потребителям — non-goal (см. Goals).
- [Переезд из `Image.kt` может быть пропущен] Если таска 3.2 не выполнена,
  `mvn compile` падает на переобъявлениях → приемлемо: конфликт детерминирован
  и обнаруживается компиляцией (таска 4.1); порядок тасок фиксирован
  (3.1 создание → 3.2 переезд → 4.1 компиляция).
- [Пропуски значений могут быть опечатками C] 17 пропусков (18, 80, 93, …) —
  часть значений может соответствовать удалённому контенту → приемлемо:
  переносим как есть (замечание 2 задачи: C-исходники не правятся);
  пропуски фиксируются в KDoc файла-заголовка.

## Migration Plan

Порядок тасок (последовательно, каждая сразу помечается `- [x]`): проверки
(маркер `image_group.done`, состояние `ImageGroup.kt`, зависимости) →
создание `core/ImageGroup.kt` (237 констант) → переезд 79 дублей из
`core/Image.kt` → `mvn compile` → маркер `image_group.done` → переименование
задачи в `core_image_group_done.md`. Откат: удалить `ImageGroup.kt`, вернуть
блок 79 констант в `Image.kt` (строки 50–291), удалить `image_group.done`,
вернуть имя файла задачи — других правок нет.