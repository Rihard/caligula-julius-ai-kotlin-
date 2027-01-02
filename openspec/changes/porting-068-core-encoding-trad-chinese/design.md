# Design

## Context

См. proposal.md — Why. Состояние на момент планирования:

- `original/src/core/encoding_trad_chinese.c` — 2344 строк:
  - `encoding_trad_chinese.c:1–8` — includes: `encoding_trad_chinese.h`,
    `core/encoding.h`, `core/image.h`, `core/log.h`, `<stdlib.h>`,
    `<string.h>`;
  - `encoding_trad_chinese.c:10–13` — структура `chinese_entry` (`uint16_t
    internal`, `uint8_t utf8[3]`);
  - `encoding_trad_chinese.c:15–2204` — `static const chinese_entry
    codepage_to_utf8[IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS]` — **2188
    записей** (95% объёма файла); таблица отсортирована по `internal`;
  - `encoding_trad_chinese.c:2206` — `static chinese_entry *utf8_to_codepage`
    (обратная таблица, заполняется в `init`);
  - `encoding_trad_chinese.c:2208–2211` — структура `image_entry` (`uint16_t
    image_id`, `uint16_t codepage`);
  - `encoding_trad_chinese.c:2213–2236` — `static image_entry image_entries[]`
    — 21 запись + терминатор `{0, 0}` (C-комментарий: «only define the
    characters that are actually used in the language files»);
  - `encoding_trad_chinese.c:2238–2249` — компаратор `compare_utf8`
    (посимвольное сравнение 3 байт UTF-8 **с пропуском нулевых байтов** —
    `va[i] == vb[i] || (va[i] == 0 || vb[i] == 0)` → continue; в отличие от
    `encoding_simp_chinese`, где нули не пропускаются);
  - `encoding_trad_chinese.c:2251–2256` — компаратор `compare_internal` (по
    `internal`);
  - `encoding_trad_chinese.c:2258–2273` — `encoding_trad_chinese_init`
    (guard `if (!utf8_to_codepage)` + malloc + memcpy + qsort по UTF-8;
    `log_error` при неудаче malloc — строка 2264);
  - `encoding_trad_chinese.c:2275–2300` — `encoding_trad_chinese_to_utf8`
    (bsearch по `internal`; ключ двухбайтового символа — `input[1] << 8 |
    input[0]`, **младший байт первым**; длина UTF-8-последовательности
    **переменная**: `entry->utf8[2] ? 3 : 2` — в отличие от
    `encoding_simp_chinese`, где всегда 3 байта);
  - `encoding_trad_chinese.c:2302–2334` — `encoding_trad_chinese_from_utf8`
    (bsearch по UTF-8; пишет `internal & 0xff` первым, затем
    `(internal >> 8) & 0xff`; вход сдвигается на `entry->utf8[2] ? 3 : 2` —
    переменная длина; `encoding_get_utf8_character_bytes` на строке 2329);
  - `encoding_trad_chinese.c:2336–2344` — `encoding_trad_chinese_big5_to_image_id`
    (линейный поиск по `image_entries` до терминатора; `-1` при отсутствии).
- `original/src/core/encoding_trad_chinese.h` — 14 строк: include-guard + 4
  прототипа (`init`, `to_utf8`, `from_utf8`, `big5_to_image_id`).
- `src/main/kotlin/com/bsl90/exp/julius/core/EncodingTradChinese.kt` —
  **отсутствует** (в `core/` есть `Encoding.kt` — заглушка модуля
  `core/encoding.c`, `EncodingJapanese.kt`, `EncodingKorean.kt`,
  `EncodingSimpChinese.kt` — но не традиционно-китайский).
- Зависимости:
  - `core/encoding.h` — `encoding_get_utf8_character_bytes`; в Kotlin **есть**:
    `core/Encoding.kt:58` — `fun encodingGetUtf8CharacterBytes(input: Int):
    Int` (заглушка, добавлена в `porting-065-core-encoding-japanese`).
  - `core/log.h` — `log_error` (`encoding_trad_chinese.c:2264`); в Kotlin
    **есть**: `core/Log.kt:40` — `fun logError(msg: String, paramStr: String?,
    paramInt: Int)`.
  - `core/image.h:9` — `#define IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS
    2188`; используется в размере таблицы
    (`encoding_trad_chinese.c:15`) и во всех четырёх функциях. В Kotlin
    **отсутствует** (`core/Image.kt` содержит `GROUP_BUILDING_*`,
    `IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS` и
    `IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS`) — нужна константа-заглушка.
- C-потребители: `core/encoding.c` (`encoding_trad_chinese_init` — строка
  866, `encoding_trad_chinese_to_utf8` — 925, `encoding_trad_chinese_from_utf8`
  — 976; все в ветке `LANGUAGE_TRADITIONAL_CHINESE`) и `graphics/font.c`
  (`encoding_trad_chinese_big5_to_image_id` — строка 561).
- Kotlin-потребители: отсутствуют (модуль `core/encoding.c` не перенесён).
- `original/src/core/encoding_trad_chinese.done` отсутствует (`.done` в `core`
  — `backtrace`, `buffer`, `calc`, `config`, `dir`, `direction`,
  `encoding_japanese`, `encoding_korean`, `encoding_simp_chinese`).
- Соглашения — скилл `convert-c-to-kotlin` (`module-conventions.md`: один
  C-модуль — один `.kt`; top-level `fun` по умолчанию; `private var`/`private
  object` для static-состояния; KDoc на русском; `mvn compile` — вердикт;
  `type-mapping.md`: `uint8_t`/`uint16_t` → `Int`; `const uint8_t*` как место
  записи → `ByteArray`; `#define` → top-level `const val` с C-именем;
  `stubs-and-markers.md`: порядок заглушки зависимости) и прецеденты
  `porting-031…067` (ближайший — `porting-067-core-encoding-simp-chinese`:
  тот же паттерн «прямая таблица + обратная + компараторы + to/from utf8»,
  плюс у trad-модуля есть `image_entry`/`image_entries`/`big5_to_image_id`).

## Goals / Non-Goals

**Goals:**

- Полный порт `encoding_trad_chinese.c` + `encoding_trad_chinese.h` в один
  файл `core/EncodingTradChinese.kt`: все 2188 записей таблицы, обе структуры,
  статическая переменная, таблица `image_entries`, 2 компаратора, 4 публичные
  функции.
- Константа-заглушка `IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS` в
  существующем `core/Image.kt`.
- Маркер `encoding_trad_chinese.done` + переименование файла задачи.

**Non-Goals:**

- Не портировать C-потребителей (`core/encoding.c`, `graphics/font.c`) —
  только модуль.
- Не писать тесты — вердикт `mvn compile`.
- Не править C-исходники (кроме маркера `.done`).
- Не реализовывать `core/encoding.c` «заодно» (правило `stubs-and-markers.md`:
  заглушка зависимости, а не полный перенос) — `encodingGetUtf8CharacterBytes`
  уже заглушка и не трогается.
- Не переносить остальные константы `core/image.h` — только
  `IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS`.

## Decisions

### D1. Стратегия: полный перенос с нуля

Правило задачи 1 из `.agents/tasks/core_encoding_trad_chinese.md`:
Kotlin-файл отсутствует → перенести `encoding_trad_chinese.c` +
`encoding_trad_chinese.h` в `core/EncodingTradChinese.kt` (правило задачи 5 —
один файл; замечание 4 — не разделять). Скилл `convert-c-to-kotlin` — для
транслитерации.

### D2. Большая таблица `codepage_to_utf8` — конвертация скриптом

2188 записей × ~40 символов = ~87 КБ C-кода — контекст не поместится.
Правило замечания 5 из `.agents/tasks/core_encoding_trad_chinese.md`: «Если
контекста не будет хватать, сконвертируй их скриптом». Скрипт (одноразовый,
вне репозитория — например, `awk`/`python` в `/tmp/opencode`) читает
`encoding_trad_chinese.c:16–2203` и генерирует Kotlin-литерал массива
`TradChineseEntry(0x8080, intArrayOf(0xef, 0xbc, 0x81))` (или компактную
форму — см. D3). Проверка: количество записей (2188) и выборочная сверка
первых/последних/случайных записей с C-таблицей.

- **Альтернатива: переносить таблицу построчно вручную** — отклонено: 2188
  строк не поместятся в контекст; скрипт детерминирован и проверяем.

### D3. Форма таблицы: `Array<TradChineseEntry>` с `IntArray` для utf8

C `chinese_entry` → `data class TradChineseEntry(val internal: Int, val
utf8: IntArray)`. **Имя — не C-имя в CamelCase**: в пакете `core` уже есть
top-level `ChineseEntry` модуля `core/encoding_simp_chinese` (там C-структура
тоже называется `chinese_entry` — в C конфликту нет, в Kotlin был бы
redeclaration); префикс модуля — по образцу `JapaneseEntry`/`KoreanEntry`.
Таблица — top-level `private val codepageToUtf8:
Array<ChineseEntry>` (C `static const` → `private val`;
`module-conventions.md`: static-массив → `private object`/`private val`).
Имя — C-имя в camelCase (`codepageToUtf8`), как принято для статических
переменных модуля.

- **Альтернатива: два параллельных массива** (`IntArray` internal + `ByteArray`
  utf8) — отклонено: C-структура одна, `data class` ближе к C и удобнее для
  `bsearch`/компараторов; 2188 объектов — приемлемо (аналогичные таблицы уже
  переносятся в проекте: `porting-067` — 2130 записей).

### D4. Типы: `Int` везде; `utf8` — `IntArray`

`type-mapping.md`: `uint16_t`/`uint8_t` → `Int` (не `Byte`/`Short`). Поле
`utf8[3]` — `IntArray` из 3 элементов. `internal` — `Int` (C `uint16_t`,
значения 0x8080–0x91b9 — влезает). Сигнатуры функций: `input`/`output` —
`ByteArray` (C `const uint8_t*` / `char*` как место записи); `outputLength` —
`Int`; `big5` — `Int` (C `int`); возвращаемый тип `big5ToImageId` — `Int`
(C `int`, `-1` при отсутствии).

### D5. `bsearch`/`qsort` → Kotlin-сортировка с компаратором

C `bsearch` по отсортированному массиву → `binarySearch` с `Comparator` (или
ручной бинарный поиск — форма не принципиальна, важна семантика: массив
отсортирован компаратором, поиск по ключу). C `qsort` в `init` →
`sortWith(comparator)`. Компараторы `compareUtf8`/`compareInternal` —
`private fun` (C `static` → `private`, `module-conventions.md`). Компаратор
`compareUtf8` переносится построчно: посимвольное сравнение всех 3 байт UTF-8
**с пропуском нулевых байтов** (`encoding_trad_chinese.c:2238–2249`; нулевой
байт равен любому другому — `continue`; в отличие от `encoding_simp_chinese`,
где нули не пропускаются). Прямая таблица отсортирована по `internal` —
`binarySearch` по `compareInternal` корректен.

### D6. `utf8_to_codepage` — `private var` nullable

C `static chinese_entry *utf8_to_codepage` — `NULL` до `init`, `malloc` в
`init` под guard'ом `if (!utf8_to_codepage)`. Kotlin: `private var
utf8ToCodepage: Array<TradChineseEntry>? = null`; `encodingTradChineseInit`
создаёт копию `codepageToUtf8` и сортирует; `encodingTradChineseFromUtf8`
проверяет `null` → пустая строка (ветка C `encoding_trad_chinese.c:2304–2307`).
`malloc`/`memcpy` не переносятся явно — Kotlin-массив и есть копия (правило
«транслитерация, не улучшение»: `logError` при неудаче `malloc` — в KDoc как
расхождение, C-ветка ошибки не воспроизводима).

### D7. Константа `IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS` — в существующем `Image.kt`

`stubs-and-markers.md`, порядок заглушки: «Файл заглушки — тоже один на
C-модуль». Константа объявлена в `core/image.h:9` → добавляется в
`core/Image.kt` (не в `EncodingTradChinese.kt` — иначе дробление модуля image
и расхождение с C-именем заголовка). Форма: top-level `const val
IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS = 2188` (C-имя как есть —
`#define` → `const val` с C-именем, `type-mapping.md`; в `Image.kt` уже принят
стиль C-имён для `GROUP_BUILDING_*`, `IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS`
и `IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS`). KDoc: **заглушка**, ссылка
на `core/image.h:9`, что реально делает C (размер традиционно-китайских
шрифтовых таблиц и таблицы `codepage_to_utf8`), последствие (значение 2188 —
точное, расхождений нет; пометка нужна, потому что модуль `image` ещё не
перенесён).

- **Альтернатива: локальная константа в `EncodingTradChinese.kt`** — отклонено:
  C-модуль-владелец константы — `image.h`; при переносе модуля image
  локальная копия стала бы дублем.

### D8. `image_entry`/`image_entries`/`big5_to_image_id` — перенос как есть

Традиционно-китайская специфика (нет у simp-модуля): структура `image_entry`
→ `data class ImageEntry(val imageId: Int, val codepage: Int)`; таблица
`image_entries` → `private val imageEntries: Array<ImageEntry>` — 22 записи
(21 пара + терминатор `{0, 0}`) в порядке C-таблицы; терминатор сохраняется
(линейный поиск `big5ToImageId` идёт до первой записи с `imageId == 0`).
`encoding_trad_chinese_big5_to_image_id` → `fun
encodingTradChineseBig5ToImageId(big5: Int): Int` — линейный поиск, `-1` при
отсутствии. Таблица маленькая (22 записи) — переносится вручную, скрипт не
нужен.

### D9. Переменная длина UTF-8 (2 или 3 байта) — перенос построчно

В отличие от `encoding_simp_chinese` (всегда 3 байта), trad-модуль ветвится по
`utf8[2]`: в `toUtf8` длина записи — `entry->utf8[2] ? 3 : 2`
(`encoding_trad_chinese.c:2289`), в `fromUtf8` вход сдвигается на
`entry->utf8[2] ? 3 : 2` (`encoding_trad_chinese.c:2325`). Переносить
построчно, зафиксировать в KDoc обеих функций; ошибка в ветке сломала бы
конвертацию символов с 2-байтовым UTF-8.

### D10. Верификация — `mvn compile` + сверка таблицы

Единственный вердикт — `mvn compile` (правило задачи 6; тесты не пишутся —
«Что не нужно делать» 1). Дополнительно для большой таблицы (D2): подсчёт
записей (2188) и выборочная сверка с C. Потребителей у модуля пока нет —
компиляция подтверждает только сам модуль и `Image.kt`.

## Risks / Trade-offs

- [Большая таблица — риск ошибки конвертации] 2188 записей скриптом →
  митигация: подсчёт записей + выборочная сверка (D2, D10); скрипт
  детерминирован.
- [Порядок байтов внутреннего кода] Ключ в `toUtf8` — `input[1] << 8 |
  input[0]` (младший байт первым), в `fromUtf8` пишутся `internal & 0xff`
  первым, затем `(internal >> 8) & 0xff` — зеркально корейскому модулю →
  митигация: переносить построчно (D5), зафиксировать в KDoc; ошибка в
  порядке байтов сломала бы всю конвертацию.
- [Переменная длина UTF-8] Ветвление `utf8[2] ? 3 : 2` в `toUtf8` (длина
  записи) и `fromUtf8` (сдвиг входа) — легко спутать с константой 3 (как в
  simp-модуле) → митигация: перенос построчно (D9), KDoc обеих функций.
- [Компаратор `compareUtf8` с пропуском нулей] Отличие от simp-модуля — легко
  скопировать «строгий» вариант → митигация: перенос построчно (D5), KDoc
  компаратора.
- [Заглушка `encodingGetUtf8CharacterBytes` искажает сдвиг входа] Неизвестный
  многобайтовый символ сдвинет вход на 1 байт → последствие ограничено веткой
  «символ не найден» в `fromUtf8`; уже зафиксировано в KDoc заглушки
  `Encoding.kt` (D7 porting-065).
- [`malloc`-ветка ошибки в `init`] C-ветка `logError` при неудаче `malloc` не
  воспроизводима → расхождение записано в KDoc `encodingTradChineseInit` (D6).
- [Форма `data class` с `IntArray`] `IntArray` внутри `data class` — `equals`/
  `hashCode` по ссылке; для таблицы это не важно (поиск по компаратору, не по
  `equals`) → зафиксировать в KDoc класса.

## Migration Plan

Порядок тасок (последовательно, каждая сразу помечается `- [x]`): проверки
(маркер `encoding_trad_chinese.done`, состояние `EncodingTradChinese.kt`,
зависимости) → константа
`IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS` в `Image.kt` → конвертация
`EncodingTradChinese.kt` (структура → большая таблица скриптом → статическая
переменная → `image_entry`/`image_entries` → компараторы и функции) →
`mvn compile` → маркер `encoding_trad_chinese.done` → переименование задачи в
`core_encoding_trad_chinese_done.md`. Откат: `git checkout` `Image.kt`,
удалить `EncodingTradChinese.kt` и `encoding_trad_chinese.done`, вернуть имя
файла задачи.