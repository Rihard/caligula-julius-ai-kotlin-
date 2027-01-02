# Design

## Context

См. proposal.md — Why. Состояние на момент планирования:

- `original/src/core/encoding_simp_chinese.c` — 2244 строк:
  - `encoding_simp_chinese.c:1–8` — includes: `encoding_simp_chinese.h`,
    `core/encoding.h`, `core/image.h`, `core/log.h`, `<stdlib.h>`,
    `<string.h>`;
  - `encoding_simp_chinese.c:10–13` — структура `chinese_entry` (`uint16_t
    internal`, `uint8_t utf8[3]`);
  - `encoding_simp_chinese.c:15–2146` — `static const chinese_entry
    codepage_to_utf8[IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS]` — **2130
    записей** (95% объёма файла); таблица отсортирована по `internal`
    (проверено `sort -c`);
  - `encoding_simp_chinese.c:2148` — `static chinese_entry *utf8_to_codepage`
    (обратная таблица, заполняется в `init`);
  - `encoding_simp_chinese.c:2150–2160` — компаратор `compare_utf8`
    (посимвольное сравнение 3 байт UTF-8, без пропуска нулей);
  - `encoding_simp_chinese.c:2162–2167` — компаратор `compare_internal` (по
    `internal`);
  - `encoding_simp_chinese.c:2169–2184` — `encoding_simp_chinese_init`
    (guard `if (!utf8_to_codepage)` + malloc + memcpy + qsort по UTF-8;
    `log_error` при неудаче malloc — строка 2175);
  - `encoding_simp_chinese.c:2186–2210` — `encoding_simp_chinese_to_utf8`
    (bsearch по `internal`; ключ двухбайтового символа — `input[1] << 8 |
    input[0]`, **младший байт первым** — в отличие от корейского модуля, где
    `input[0] << 8 | input[1]`);
  - `encoding_simp_chinese.c:2212–2244` — `encoding_simp_chinese_from_utf8`
    (bsearch по UTF-8; пишет `internal & 0xff` первым, затем
    `(internal >> 8) & 0xff`; `encoding_get_utf8_character_bytes` на строке
    2239).
- `original/src/core/encoding_simp_chinese.h` — 12 строк: include-guard + 3
  прототипа (`init`, `to_utf8`, `from_utf8`).
- `src/main/kotlin/com/bsl90/exp/julius/core/EncodingSimpChinese.kt` —
  **отсутствует** (в `core/` есть `Encoding.kt` — заглушка модуля
  `core/encoding.c`, `EncodingJapanese.kt`, `EncodingKorean.kt` — но не
  упрощенно-китайский).
- Зависимости:
  - `core/encoding.h` — `encoding_get_utf8_character_bytes`; в Kotlin **есть**:
    `core/Encoding.kt:58` — `fun encodingGetUtf8CharacterBytes(input: Int):
    Int` (заглушка, добавлена в `porting-065-core-encoding-japanese`).
  - `core/log.h` — `log_error` (`encoding_simp_chinese.c:2175`); в Kotlin
    **есть**: `core/Log.kt:40` — `fun logError(msg: String, paramStr: String?,
    paramInt: Int)`.
  - `core/image.h:10` — `#define IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS
    2130`; используется в размере таблицы
    (`encoding_simp_chinese.c:15`) и в `init`/`to_utf8`/`from_utf8`. В Kotlin
    **отсутствует** (`core/Image.kt` содержит `GROUP_BUILDING_*` и
    `IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS` — добавлена в
    `porting-066-core-encoding-korean`) — нужна константа-заглушка.
- C-потребители: `core/encoding.c` (`encoding_simp_chinese_init` — строка
  870, `encoding_simp_chinese_to_utf8` — 927, `encoding_simp_chinese_from_utf8`
  — 979; все в ветке `LANGUAGE_SIMPLIFIED_CHINESE`).
- Kotlin-потребители: отсутствуют (модуль `core/encoding.c` не перенесён).
- `original/src/core/encoding_simp_chinese.done` отсутствует (`.done` в `core`
  — `backtrace`, `buffer`, `calc`, `config`, `dir`, `direction`,
  `encoding_japanese`, `encoding_korean`).
- Соглашения — скилл `convert-c-to-kotlin` (`module-conventions.md`: один
  C-модуль — один `.kt`; top-level `fun` по умолчанию; `private var`/`private
  object` для static-состояния; KDoc на русском; `mvn compile` — вердикт;
  `type-mapping.md`: `uint8_t`/`uint16_t` → `Int`; `const uint8_t*` как место
  записи → `ByteArray`; `#define` → top-level `const val` с C-именем;
  `stubs-and-markers.md`: порядок заглушки зависимости) и прецеденты
  `porting-031…066` (ближайший — `porting-066-core-encoding-korean`: тот же
  паттерн «прямая таблица + обратная + компараторы + to/from utf8»).

## Goals / Non-Goals

**Goals:**

- Полный порт `encoding_simp_chinese.c` + `encoding_simp_chinese.h` в один
  файл `core/EncodingSimpChinese.kt`: все 2130 записей таблицы, структура,
  статическая переменная, 2 компаратора, 3 публичные функции.
- Константа-заглушка `IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS` в
  существующем `core/Image.kt`.
- Маркер `encoding_simp_chinese.done` + переименование файла задачи.

**Non-Goals:**

- Не портировать C-потребителей (`core/encoding.c`) — только модуль.
- Не писать тесты — вердикт `mvn compile`.
- Не править C-исходники (кроме маркера `.done`).
- Не реализовывать `core/encoding.c` «заодно» (правило `stubs-and-markers.md`:
  заглушка зависимости, а не полный перенос) — `encodingGetUtf8CharacterBytes`
  уже заглушка и не трогается.
- Не переносить остальные константы `core/image.h` — только
  `IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS`.

## Decisions

### D1. Стратегия: полный перенос с нуля

Правило задачи 1 из `.agents/tasks/core_encoding_simp_chinese.md`:
Kotlin-файл отсутствует → перенести `encoding_simp_chinese.c` +
`encoding_simp_chinese.h` в `core/EncodingSimpChinese.kt` (правило задачи 5 —
один файл; замечание 4 — не разделять). Скилл `convert-c-to-kotlin` — для
транслитерации.

### D2. Большая таблица `codepage_to_utf8` — конвертация скриптом

2130 записей × ~40 символов = ~85 КБ C-кода — контекст не поместится.
Правило замечания 5 из `.agents/tasks/core_encoding_simp_chinese.md`: «Если
контекста не будет хватать, сконвертируй их скриптом». Скрипт (одноразовый,
вне репозитория — например, `awk`/`python` в `/tmp/opencode`) читает
`encoding_simp_chinese.c:16–2145` и генерирует Kotlin-литерал массива
`ChineseEntry(0x8080, intArrayOf(0xe6, 0xa1, 0xa3))` (или компактную форму —
см. D3). Проверка: количество записей (2130) и выборочная сверка первых/
последних/случайных записей с C-таблицей.

- **Альтернатива: переносить таблицу построчно вручную** — отклонено: 2130
  строк не поместятся в контекст; скрипт детерминирован и проверяем.

### D3. Форма таблицы: `Array<ChineseEntry>` с `IntArray` для utf8

C `chinese_entry` → `data class ChineseEntry(val internal: Int, val utf8:
IntArray)`. Таблица — top-level `private val codepageToUtf8:
Array<ChineseEntry>` (C `static const` → `private val`;
`module-conventions.md`: static-массив → `private object`/`private val`).
Имя — C-имя в camelCase (`codepageToUtf8`), как принято для статических
переменных модуля.

- **Альтернатива: два параллельных массива** (`IntArray` internal + `ByteArray`
  utf8) — отклонено: C-структура одна, `data class` ближе к C и удобнее для
  `bsearch`/компараторов; 2130 объектов — приемлемо (аналогичные таблицы уже
  переносятся в проекте: `porting-066` — 2350 записей).

### D4. Типы: `Int` везде; `utf8` — `IntArray`

`type-mapping.md`: `uint16_t`/`uint8_t` → `Int` (не `Byte`/`Short`). Поле
`utf8[3]` — `IntArray` из 3 элементов. `internal` — `Int` (C `uint16_t`,
значения 0x8080–0x90d1 — влезает). Сигнатуры функций: `input`/`output` —
`ByteArray` (C `const uint8_t*` / `char*` как место записи); `outputLength` —
`Int`.

### D5. `bsearch`/`qsort` → Kotlin-сортировка с компаратором

C `bsearch` по отсортированному массиву → `binarySearch` с `Comparator` (или
ручной бинарный поиск — форма не принципиальна, важна семантика: массив
отсортирован компаратором, поиск по ключу). C `qsort` в `init` →
`sortWith(comparator)`. Компараторы `compareUtf8`/`compareInternal` —
`private fun` (C `static` → `private`, `module-conventions.md`). Компаратор
`compareUtf8` переносится построчно: посимвольное сравнение всех 3 байт UTF-8
(`encoding_simp_chinese.c:2150–2160`; нулевые байты **не** пропускаются).
Прямая таблица отсортирована по `internal` (проверено) — `binarySearch` по
`compareInternal` корректен.

### D6. `utf8_to_codepage` — `private var` nullable

C `static chinese_entry *utf8_to_codepage` — `NULL` до `init`, `malloc` в
`init` под guard'ом `if (!utf8_to_codepage)`. Kotlin: `private var
utf8ToCodepage: Array<ChineseEntry>? = null`; `encodingSimpChineseInit`
создаёт копию `codepageToUtf8` и сортирует; `encodingSimpChineseFromUtf8`
проверяет `null` → пустая строка (ветка C `encoding_simp_chinese.c:2214–2217`).
`malloc`/`memcpy` не переносятся явно — Kotlin-массив и есть копия (правило
«транслитерация, не улучшение»: `logError` при неудаче `malloc` — в KDoc как
расхождение, C-ветка ошибки не воспроизводима).

### D7. Константа `IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS` — в существующем `Image.kt`

`stubs-and-markers.md`, порядок заглушки: «Файл заглушки — тоже один на
C-модуль». Константа объявлена в `core/image.h:10` → добавляется в
`core/Image.kt` (не в `EncodingSimpChinese.kt` — иначе дробление модуля image
и расхождение с C-именем заголовка). Форма: top-level `const val
IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS = 2130` (C-имя как есть —
`#define` → `const val` с C-именем, `type-mapping.md`; в `Image.kt` уже принят
стиль C-имён для `GROUP_BUILDING_*` и
`IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS`). KDoc: **заглушка**, ссылка на
`core/image.h:10`, что реально делает C (размер упрощенно-китайских шрифтовых
таблиц и таблицы `codepage_to_utf8`), последствие (значение 2130 — точное,
расхождений нет; пометка нужна, потому что модуль `image` ещё не перенесён).

- **Альтернатива: локальная константа в `EncodingSimpChinese.kt`** — отклонено:
  C-модуль-владелец константы — `image.h`; при переносе модуля image
  локальная копия стала бы дублем.

### D8. Верификация — `mvn compile` + сверка таблицы

Единственный вердикт — `mvn compile` (правило задачи 6; тесты не пишутся —
«Что не нужно делать» 1). Дополнительно для большой таблицы (D2): подсчёт
записей (2130) и выборочная сверка с C. Потребителей у модуля пока нет —
компиляция подтверждает только сам модуль и `Image.kt`.

## Risks / Trade-offs

- [Большая таблица — риск ошибки конвертации] 2130 записей скриптом →
  митигация: подсчёт записей + выборочная сверка (D2, D8); скрипт
  детерминирован.
- [Порядок байтов внутреннего кода] Ключ в `toUtf8` — `input[1] << 8 |
  input[0]` (младший байт первым), в `fromUtf8` пишутся `internal & 0xff`
  первым, затем `(internal >> 8) & 0xff` — зеркально корейскому модулю →
  митигация: переносить построчно (D5), зафиксировать в KDoc; ошибка в
  порядке байтов сломала бы всю конвертацию.
- [Заглушка `encodingGetUtf8CharacterBytes` искажает сдвиг входа] Неизвестный
  многобайтовый символ сдвинет вход на 1 байт → последствие ограничено веткой
  «символ не найден» в `fromUtf8`; уже зафиксировано в KDoc заглушки
  `Encoding.kt` (D7 porting-065).
- [`malloc`-ветка ошибки в `init`] C-ветка `logError` при неудаче `malloc` не
  воспроизводима → расхождение записано в KDoc `encodingSimpChineseInit` (D6).
- [Форма `data class` с `IntArray`] `IntArray` внутри `data class` — `equals`/
  `hashCode` по ссылке; для таблицы это не важно (поиск по компаратору, не по
  `equals`) → зафиксировать в KDoc класса.

## Migration Plan

Порядок тасок (последовательно, каждая сразу помечается `- [x]`): проверки
(маркер `encoding_simp_chinese.done`, состояние `EncodingSimpChinese.kt`,
зависимости) → константа
`IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS` в `Image.kt` → конвертация
`EncodingSimpChinese.kt` (структура → большая таблица скриптом → статическая
переменная → компараторы и функции) → `mvn compile` → маркер
`encoding_simp_chinese.done` → переименование задачи в
`core_encoding_simp_chinese_done.md`. Откат: `git checkout` `Image.kt`,
удалить `EncodingSimpChinese.kt` и `encoding_simp_chinese.done`, вернуть имя
файла задачи.