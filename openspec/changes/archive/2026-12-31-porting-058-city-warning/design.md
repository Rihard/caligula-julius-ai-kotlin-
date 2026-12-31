# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/warning.c` (88 строк) + `city/warning.h` (72 строки):**
- `warning.h:6–60` — enum `warning_type`: 53 значения с пропусками (1–4, 11,
  13–23, 25–47, 49–52, 55, 56, 58–65); `:62–70` — 6 объявлений публичных
  функций;
- `warning.c:9–11` — `#define MAX_WARNINGS 5`, `MAX_TEXT 100`,
  `TIMEOUT_MS 15000`;
- `warning.c:13–17` — `struct warning { int in_use; time_millis time;
  uint8_t text[MAX_TEXT]; }`;
- `warning.c:19` — `static struct warning warnings[MAX_WARNINGS]`;
- `warning.c:21–29` — `static struct warning *new_warning(void)`: первый
  свободный слот или 0;
- `warning.c:31–40` — `city_warning_show(type)`: ветка `WARNING_ORIENTATION`
  → `lang_get_string(17, city_view_orientation())`, иначе
  `lang_get_string(19, type - 2)`; затем `city_warning_show_custom(text)`;
- `warning.c:42–54` — `city_warning_show_custom(text)`: ранний возврат при
  `!setting_warnings()`; `new_warning()` или возврат; `in_use = 1`, `time =
  time_get_millis()`, `string_copy(text, w->text, MAX_TEXT)`;
- `warning.c:56–64` — `city_has_warnings()`: 1 при первом занятом слоте;
- `warning.c:66–72` — `city_warning_get(id)`: текст занятого слота или 0;
- `warning.c:74–79` — `city_warning_clear_all()`: `in_use = 0` у всех;
- `warning.c:81–88` — `city_warning_clear_outdated()`: сброс занятого слота
  при `time_get_millis() - time > TIMEOUT_MS`.

**Kotlin-состояние — `city/Warning.kt` (293 строки): частичный порт.**
Файл существует: 45 `const val WARNING_*` (в произвольном порядке, не все 53)
и одна функция `cityWarningShow(type: Int)` — **заглушка** (no-op, KDoc
**заглушка**). KDoc файла-заголовка пометки заглушки не содержит — срабатывает
правило задачи 3 из `.agents/tasks/city_warning.md` (проверить, что
реализовано, и дополнить), а не правило 2 (полная перезапись). Маркер
`original/src/city/warning.done` отсутствует. Kotlin-потребители
`cityWarningShow`: 6 файлов пакета `building` (~30 вызовов с константами
`WARNING_*`); потребителей остальных 5 функций нет.

**Зависимости (проверены по коду):**
- `cityViewOrientation` — `city/View.kt:472` (реальная реализация, change
  057);
- `timeGetMillis` — `core/Time.kt:26` (заглушка, всегда 0);
- **отсутствуют** (3 функции):
  - `langGetString` (C `core/lang.c:168–189`, объявление `core/lang.h:91`) —
    `core/Lang.kt` содержит `langGetMessage` и типы `LangMessageType`/
    `LangMessage`/`LangMessageString`, этой функции нет;
  - `stringCopy` (C `core/string.c:16–29`, объявление `core/string.h:25`) —
    `core/StringTools.kt` содержит только `stringLength`/`stringToInt`;
  - `settingWarnings` (C `game/settings.c:312–315`, объявление
    `game/settings.h:60`) — `game/Settings.kt` содержит только
    `settingGodsEnabled`.

**C-потребители** (`city_warning_*`, `city_has_warnings`): `building/*` (5
файлов), `editor/tool.c`, `figure/formation_legion.c`, `game/orientation.c`,
`game/state.c`, `graphics/screen.c`, `graphics/screenshot.c`,
`graphics/warning.c`, `widget/city.c`, `window/advisors.c`, `window/city.c`,
`window/empire.c` — не перенесены.

## Goals / Non-Goals

**Goals:**
- Дополнить `city/Warning.kt` до полного порта: +8 констант WARNING_*,
  константы модуля, `data class Warning`, `private object WarningData`,
  `private fun newWarning` и 6 публичных функций (заглушку `cityWarningShow`
  заменить реализацией);
- 3 заглушки зависимостей в существующих файлах-владельцах: `core/Lang.kt`,
  `core/StringTools.kt`, `game/Settings.kt` (правило задачи 4);
- Маркер `original/src/city/warning.done`.

**Non-Goals:**
- Тесты (критерий приёмки — успешная компиляция);
- Перенос C-потребителей (`graphics/warning.c`, `window/*` и другие) — имена
  функций сохраняются;
- Реализация `core/lang.c`, `core/string.c`, `game/settings.c`, `core/time.c`
  целиком (только 3 заглушки; `timeGetMillis` уже заглушка);
- Правки файлов `building/*` (сигнатура `cityWarningShow(type: Int)` и все
  используемые константы сохраняются);
- Другие правки оригинальных исходников кроме маркера.

## Decisions

### D1: `Warning.kt` — частичный порт, дополняется на месте

Файл существует, KDoc файла-заголовка не помечен заглушкой, но реализована 1
функция из 7 → правило задачи 3 из `.agents/tasks/city_warning.md`: проверить,
что реализовано, и дополнить. Стратегия: сохранить существующие 45 констант
(импортируются потребителями `building/*`) и сигнатуру `cityWarningShow(type:
Int)`, добавить 8 недостающих констант, константы модуля, тип, состояние и
остальные 6 функций; заглушку `cityWarningShow` заменить реальной реализацией.
Порядок объявлений при перезаписи файла — C-порядок (D2). Альтернатива —
полная перезапись файла с нуля (правило 2): даёт тот же результат, но
дополнение на месте безопаснее для существующих KDoc констант.

### D2: Порядок объявлений — C-порядок

KDoc файла-заголовка → константы модуля (`MAX_WARNINGS`, `MAX_TEXT`,
`TIMEOUT_MS`) → 53 `const val WARNING_*` в порядке `warning.h:7–59` →
`data class Warning` → `private object WarningData` → `private fun
newWarning` → 6 публичных функций в порядке `warning.c:31–88` (`cityWarningShow`,
`cityWarningShowCustom`, `cityHasWarnings`, `cityWarningGet`,
`cityWarningClearAll`, `cityWarningClearOutdated`). Существующие константы
переставляются в C-порядок (их KDoc сохраняются). Прецедент — changes 050–057.

### D3: `warning_type` — 53 `const val`, не `enum class`

Enum разреженный (53 значения с пропусками: 1–4, 11, 13–23, 25–47, 49–52,
55–56, 58–65) — правило `type-mapping.md` § «Разреженные перечисления»:
«либо переноси всё, либо не заводи enum вовсе: объяви `const val` для реально
нужных значений и запиши в KDoc общее количество». Существующий файл уже
использует `const val` (45 штук), и ~30 вызовов в `building/*` передают эти
константы в `cityWarningShow(type: Int)` — `enum class` потребовал бы правок
6 файлов, что нарушает правило «одна таска — один файл». Добавляются 9
недостающих значений (включая `WARNING_ORIENTATION = 1`, нужное для ветки в
`cityWarningShow`); общее количество (53) фиксируется в KDoc. Альтернатива —
`enum class WarningType(val value: Int)`: отклонена (ломает потребителей,
пропуски в значениях).

### D4: Состояние модуля — `data class Warning` + `private object WarningData`

C-`struct warning` → `data class Warning(var inUse: Int = 0, var time: Int =
0, var text: ByteArray = ByteArray(MAX_TEXT))` — нулевые дефолты (C-статическая
память нулевая; `text` — фиксированный буфер `uint8_t text[MAX_TEXT]`, не
указатель). C-`static struct warning warnings[MAX_WARNINGS]` — массив
однородных static-элементов → `private object WarningData { val warnings:
Array<Warning> = Array(MAX_WARNINGS) { Warning() } }` (правило скилла:
`static T array[N]` → `private object` с `val items`; прецеденты —
`building/Construction.kt` `ConstructionData`, `city/Message.kt`
`MessageData`). `newWarning()` возвращает `Warning?` (C-возврат 0 → `null`).

### D5: Указатели на текст — `ByteArray?`

C-`const uint8_t *` возвращают `city_warning_get` (текст слота или 0) и
`lang_get_string` (указатель в загруженных строках) → `ByteArray?`: `null`
отображает C-`0`/NULL (правило `type-mapping.md` § «Указатели»: NULL-проверка
→ nullable). `cityWarningShowCustom(text: ByteArray?)` — параметр nullable,
потому что заглушка `langGetString` возвращает `null`. Альтернатива —
пары (`ByteArray`, `offset`) как в `StringTools.kt`: отклонена для возвращаемых
значений (C-возврат — один указатель, не буфер+позиция; `null` — естественный
аналог C-`0`).

### D6: Заглушки зависимостей — 3 функции в 3 существующих файлах-владельцах

Правило задачи 4 + `stubs-and-markers.md` § «Порядок, если зависимость нужна,
а её нет»: заглушка — в файл-владелец C-модуля зависимости, один файл на
C-модуль:
- `core/Lang.kt` (существующий, файл-заглушка `core/lang.c`) —
  `langGetString(group: Int, index: Int): ByteArray? = null`: C обходит
  `data.text_entries[group]` по загруженным строкам (locale-фикс корейского,
  пропуск непечатных); заглушка возвращает `null` — строки не загружены.
  Последствие: `cityWarningShow` получает `null`-текст;
- `core/StringTools.kt` (существующий, частичный порт `core/string.c`) —
  `stringCopy(src: ByteArray, srcOffset: Int, dst: ByteArray, dstOffset: Int,
  maxlength: Int)` no-op: C копирует с ограничением `maxlength` и терминатором
  0. Последствие: текст в слот не копируется, слот остаётся с нулевым (пустым)
  буфером. Сигнатура — пары (`ByteArray`, `offset`) по конвенции файла
  (C-семантика указателей);
- `game/Settings.kt` (существующий, файл-заглушка `game/settings.c`) —
  `settingWarnings(): Int = 0`: C возвращает `data.warnings`; нулевая
  инициализация — 0. Последствие: `cityWarningShowCustom` всегда делает
  ранний возврат — предупреждения не показываются (мастер-переключатель).
Альтернатива — перенести `stringCopy` реально (чистая функция): отклонена —
правило задачи 4 требует заглушку для отсутствующей функции; полный перенос
`core/string.c` — отдельный change.

### D7: Маркер `original/src/city/warning.done`

Создаётся пустым после зелёной компиляции — единственная правка в `original/`
(правило задачи 8). Проверка «маркера нет» — таска 1.1 (правило задачи 9:
если маркер уже есть — прервать и сообщить).

## Risks / Trade-offs

- [`settingWarnings()` — заглушка, всегда 0] → `cityWarningShowCustom` всегда
  делает ранний возврат: предупреждения не показываются ни через
  `cityWarningShow`, ни напрямую. Это честное состояние C в нетронутом виде
  (`data.warnings = 0`); ~30 Kotlin-вызовов в `building/*` компилируются и
  работают как no-op до переноса `game/settings.c`. Последствия зафиксированы
  в KDoc заглушки.
- [`timeGetMillis()` — заглушка, всегда 0] → `cityWarningClearOutdated` не
  сбрасывает ни один слот (`0 - 0 > 15000` ложно); слоты occupied до
  `cityWarningClearAll`. Последствия зафиксированы в KDoc.
- [`langGetString`/`stringCopy` — заглушки] → даже при включённых
  предупреждениях текст слотов пустой (`null` → no-op-копия). До переноса
  `core/lang.c` и `core/string.c` — норма проекта.
- [Перестановка существующих 45 констант в C-порядок] → только перестановка
  top-level `const val` в том же файле; именованные импорты потребителей не
  зависят от порядка. Риск минимален, проверяется компиляцией.

## Migration Plan

1. Таски 1.1–1.2 — проверки маркера и состояния файла (read-only).
2. Таска 2.1 — проверка зависимостей (2 существующие + поиск недостающих 3).
3. Таска 2.2 — `langGetString` в `core/Lang.kt` (D6; одна таска — один файл).
4. Таска 2.3 — `stringCopy` в `core/StringTools.kt` (D6).
5. Таска 2.4 — `settingWarnings` в `game/Settings.kt` (D6).
6. Таска 3.1 — дополнение `city/Warning.kt` до полного порта (88 строк < 500
   — одна таска, правило задачи 3 из `.agents/tasks/city_warning.md` о
   дроблении не сработало; прецедент — changes 050, 052–056).
7. Таски 4.1–4.2 — компиляция и маркер.

Откат: удаление `city/Warning.kt` (git-история: частичный порт), 3 заглушек
из `core/Lang.kt`, `core/StringTools.kt`, `game/Settings.kt` (git) и маркера.