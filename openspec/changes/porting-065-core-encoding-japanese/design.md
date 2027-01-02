# Design

## Context

См. proposal.md — Why. Состояние на момент планирования:

- `original/src/core/encoding_japanese.c` — 7496 строк:
  - `encoding_japanese.c:1–8` — includes: `encoding_japanese.h`,
    `core/encoding.h`, `core/image.h`, `core/log.h`, `<stdlib.h>`,
    `<string.h>`;
  - `encoding_japanese.c:10–12` — `#define HALF_WIDTH_START 0`,
    `NUM_HALF_WIDTH 63`, `FULL_WIDTH_START NUM_HALF_WIDTH`;
  - `encoding_japanese.c:14–22` — структуры `japanese_entry` (`uint16_t cp932`,
    `uint8_t utf8[3]`) и `japanese_image_entry` (`uint16_t cp932`,
    `int image_id`);
  - `encoding_japanese.c:24–7278` — `static const japanese_entry
    codepage_to_utf8[]` — **7253 записи** (97% объёма файла);
  - `encoding_japanese.c:7280` — `static japanese_entry *utf8_to_codepage`
    (обратная таблица, заполняется в `init`);
  - `encoding_japanese.c:7282` — `static const int num_entries` (7253);
  - `encoding_japanese.c:7284–7289` — `image_id_block_indexes[128]`;
  - `encoding_japanese.c:7291–7299` — `image_id_punctuation_81[96]`;
  - `encoding_japanese.c:7301–7344` — `image_entries[]` — 43 записи;
  - `encoding_japanese.c:7346–7364` — компараторы `compare_utf8`,
    `compare_codepage`;
  - `encoding_japanese.c:7366–7379` — `encoding_japanese_init` (malloc +
    memcpy + qsort по UTF-8);
  - `encoding_japanese.c:7381–7406` — `encoding_japanese_to_utf8` (bsearch по
    `cp932`);
  - `encoding_japanese.c:7408–7448` — `encoding_japanese_from_utf8` (bsearch
    по UTF-8; `encoding_get_utf8_character_bytes` на строке 7443);
  - `encoding_japanese.c:7450–7455` — компаратор `compare_image`;
  - `encoding_japanese.c:7457–7496` — `encoding_japanese_sjis_to_image_id`
    (KDoc-блок 7457–7469 — описание Shift-JIS и маппинга в image-id).
- `original/src/core/encoding_japanese.h` — 14 строк: include-guard + 4
  прототипа (`init`, `to_utf8`, `from_utf8`, `sjis_to_image_id`).
- `src/main/kotlin/com/bsl90/exp/julius/core/EncodingJapanese.kt` —
  **отсутствует** (в `core/` есть только `Encoding.kt` — заглушка модуля
  `core/encoding.c` с одной функцией `encodingToUtf8`).
- Зависимости:
  - `core/encoding.h:78` — `int encoding_get_utf8_character_bytes(const char
    input)`; реализация `core/encoding.c:1022–1036` (по старшим битам: 1/2/3/4
    байта, иначе 1). В Kotlin **отсутствует** — нужна заглушка.
  - `core/log.h` — `log_error` (`encoding_japanese.c:7371`); в Kotlin **есть**:
    `core/Log.kt:40` — `fun logError(msg: String, paramStr: String?, paramInt:
    Int)`.
  - `core/image.h` — include на строке 4; jedственное упоминание `image` в
    файле — сам include (остальное — `image_id`/`image_entries` — собственные
    имена модуля). **Unused include** — не переносится.
- C-потребители: `core/encoding.c` (`encoding_japanese_init` — строка 878,
  `encoding_japanese_to_utf8` — 929, `encoding_japanese_from_utf8` — 982; все
  в ветках `ENCODING_JAPANESE`) и `graphics/font.c`
  (`encoding_japanese_sjis_to_image_id` — 585, 587; ветка `MULTIBYTE_JAPANESE`).
- Kotlin-потребители: отсутствуют (модуль `core/encoding.c` не перенесён).
- `original/src/core/encoding_japanese.done` отсутствует (`.done` в `core` —
  `backtrace`, `buffer`, `calc`, `config`, `dir`, `direction`).
- Соглашения — скилл `convert-c-to-kotlin` (`module-conventions.md`: один
  C-модуль — один `.kt`; top-level `fun` по умолчанию; `private var`/`private
  object` для static-состояния; KDoc на русском; `mvn compile` — вердикт;
  `type-mapping.md`: `uint8_t`/`uint16_t` → `Int`; `const uint8_t*` как место
  записи → `ByteArray`; `#define` → top-level `const val` с C-именем;
  `stubs-and-markers.md`: порядок заглушки зависимости) и прецеденты
  `porting-031…064`.

## Goals / Non-Goals

**Goals:**

- Полный порт `encoding_japanese.c` + `encoding_japanese.h` в один файл
  `core/EncodingJapanese.kt`: все 7253 записи таблицы, все таблицы image-id,
  обе структуры, 3 константы, 5 статических переменных, 3 компаратора, 4
  публичные функции.
- Заглушка `encodingGetUtf8CharacterBytes` в существующем `core/Encoding.kt`.
- Маркер `encoding_japanese.done` + переименование файла задачи.

**Non-Goals:**

- Не портировать C-потребителей (`core/encoding.c`, `graphics/font.c`) — только
  модуль.
- Не писать тесты — вердикт `mvn compile`.
- Не править C-исходники (кроме маркера `.done`).
- Не реализовывать `core/encoding.c` «заодно» (правило `stubs-and-markers.md`:
  заглушка зависимости, а не полный перенос).

## Decisions

### D1. Стратегия: полный перенос с нуля

Правило задачи 1 из `.agents/tasks/core_encoding_japanese.md`: Kotlin-файл
отсутствует → перенести `encoding_japanese.c` + `encoding_japanese.h` в
`core/EncodingJapanese.kt` (правило задачи 5 — один файл; замечание 4 — не
разделять). Скилл `convert-c-to-kotlin` — для транслитерации.

### D2. Большая таблица `codepage_to_utf8` — конвертация скриптом

7253 записи × ~90 символов = ~650 КБ C-кода — контекст не поместится.
Правило замечания 5 из `.agents/tasks/core_encoding_japanese.md`: «Если
контекста не будет хватать, сконвертируй их скриптом». Скрипт (одноразовый,
вне репозитория — например, `awk`/`python` в `/tmp/opencode`) читает
`encoding_japanese.c:25–7277` и генерирует Kotlin-литерал массива
`JapaneseEntry(0x8140, intArrayOf(0xe3, 0x80, 0x80))` (или компактную форму —
см. D3). Проверка: количество записей (7253) и выборочная сверка первых/
последних/случайных записей с C-таблицей.

- **Альтернатива: переносить таблицу построчно вручную** — отклонено: 7253
  строки не поместятся в контекст; скрипт детерминирован и проверяем.

### D3. Форма таблицы: `Array<JapaneseEntry>` с `IntArray` для utf8

C `japanese_entry` → `data class JapaneseEntry(val cp932: Int, val utf8:
IntArray)` (или `ByteArray` — см. D4). Таблица — top-level `private val
codepageToUtf8: Array<JapaneseEntry>` (C `static const` → `private val`;
`module-conventions.md`: static-массив → `private object`/`private val`).
Имя — C-имя в camelCase (`codepageToUtf8`), как принято для статических
переменных модуля.

- **Альтернатива: два параллельных массива** (`IntArray` cp932 + `ByteArray`
  utf8) — отклонено: C-структура одна, `data class` ближе к C и удобнее для
  `bsearch`/компараторов; 7253 объектов — приемлемо (аналогичные таблицы уже
  переносятся в проекте).

### D4. Типы: `Int` везде; `utf8` — `IntArray`

`type-mapping.md`: `uint16_t`/`uint8_t` → `Int` (не `Byte`/`Short`). Поле
`utf8[3]` — `IntArray` из 3 элементов (нулевые байты-терминаторы сохраняются —
компаратор `compareUtf8` и цикл записи в `toUtf8` зависят от нуля как
сентинела). `cp932` — `Int` (C `uint16_t`, значения 0x8140–0xeefc — влезает).
Сигнатуры функций: `input`/`output` — `ByteArray` (C `const uint8_t*` / `char*`
как место записи); `outputLength` — `Int`.

### D5. `bsearch`/`qsort` → Kotlin-сортировка с компаратором

C `bsearch` по отсортированному массиву → `binarySearch` с `Comparator` (или
ручной бинарный поиск — форма не принципиальна, важна семантика: массив
отсортирован компаратором, поиск по ключу). C `qsort` в `init` →
`sortWith(comparator)`. Компараторы `compareUtf8`/`compareCodepage`/
`compareImage` — `private fun` (C `static` → `private`, `module-conventions.md`).
Компаратор `compareUtf8` сохраняет семантику C: нулевые байты пропускаются при
посимвольном сравнении (`encoding_japanese.c:7350–7355`).

### D6. `utf8_to_codepage` — `private var` nullable

C `static japanese_entry *utf8_to_codepage` — `NULL` до `init`, `malloc` в
`init`. Kotlin: `private var utf8ToCodepage: Array<JapaneseEntry>? = null`;
`encodingJapaneseInit` создаёт копию `codepageToUtf8` и сортирует;
`encodingJapaneseFromUtf8` проверяет `null` → пустая строка (ветка C
`encoding_japanese.c:7410–7413`). `malloc`/`memcpy` не переносятся явно —
Kotlin-массив и есть копия (правило «транслитерация, не улучшение»:
`logError` при неудаче `malloc` — в KDoc как расхождение, C-ветка ошибки не
воспроизводима).

### D7. Заглушка `encodingGetUtf8CharacterBytes` — в существующем `Encoding.kt`

`stubs-and-markers.md`, порядок заглушки: «Файл заглушки — тоже один на
C-модуль». `core/Encoding.kt` уже существует как заглушка `core/encoding.c` →
функция добавляется туда (не в `EncodingJapanese.kt` — иначе дробление модуля).
Сигнатура: `fun encodingGetUtf8CharacterBytes(input: Int): Int` (C `const char
input` — байт как `Int`, `type-mapping.md`). Tело заглушки: возвращает 1
(значение C в нетронутом состоянии для ASCII-байта; последствие — неизвестный
многобайтовый символ сдвинет вход на 1 байт вместо 2–4 → побайтовый обход
остатка; зафиксировать в KDoc). KDoc: **заглушка**, ссылка на
`core/encoding.c:1022–1036`, что реально делает C, последствия.

- **Альтернатива: перенести реальную реализацию** (функция тривиальна, 14
  строк) — отклонено: правило `stubs-and-markers.md` «никогда не реализуй
  зависимый модуль заодно»; `encoding.c` — отдельный модуль со своим маркером
  (`core_encoding.md` в очереди задач).

### D8. `image.h` — unused include, не переносится

Единственное упоминание `image` в `.c` — include на строке 4 (все остальные
`image_*` — собственные имена модуля: `image_id`, `image_entries`,
`compare_image`). KDoc файла-заголовка фиксирует: `core/image.h` — unused
include в C, не переносится.

### D9. Верификация — `mvn compile` + сверка таблицы

Единственный вердикт — `mvn compile` (правило задачи 6; тесты не пишутся —
«Что не нужно делать» 1). Дополнительно для большой таблицы (D2): подсчёт
записей (7253) и выборочная сверка с C. Потребителей у модуля пока нет —
компиляция подтверждает только сам модуль и `Encoding.kt`.

## Risks / Trade-offs

- [Большая таблица — риск ошибки конвертации] 7253 записи скриптом → митигация:
  подсчёт записей + выборочная сверка (D2, D9); скрипт детерминирован.
- [Компаратор `compareUtf8` с нулевыми байтами] Нулевые байты-терминаторы
  пропускаются при сравнении — если потерять эту семантику, обратный поиск
  сломается на 2-байтовых символах → митигация: переносить компаратор построчно
  (D5), зафиксировать в KDoc.
- [Заглушка `encodingGetUtf8CharacterBytes` искажает сдвиг входа] Неизвестный
  многобайтовый символ сдвинет вход на 1 байт → последствие ограничено веткой
  «символ не найден» в `fromUtf8`; зафиксировано в KDoc заглушки (D7).
- [`malloc`-ветка ошибки в `init`] C-ветка `logError` при неудаче `malloc` не
  воспроизводима → расхождение записано в KDoc `encodingJapaneseInit` (D6).
- [Форма `data class` с `IntArray`] `IntArray` внутри `data class` — `equals`/
  `hashCode` по ссылке; для таблицы это не важно (поиск по компаратору, не по
  `equals`) → зафиксировать в KDoc класса.

## Migration Plan

Порядок тасок (последовательно, каждая сразу помечается `- [x]`): проверки
(маркер `encoding_japanese.done`, состояние `EncodingJapanese.kt`, зависимости)
→ заглушка `encodingGetUtf8CharacterBytes` в `Encoding.kt` → конвертация
`EncodingJapanese.kt` (константы/структуры → большая таблица скриптом →
таблицы image-id и статические переменные → компараторы и функции) →
`mvn compile` → маркер `encoding_japanese.done` → переименование задачи в
`core_encoding_japanese_done.md`. Откат: `git checkout` `Encoding.kt`, удалить
`EncodingJapanese.kt` и `encoding_japanese.done`, вернуть имя файла задачи.