# Design

## Context

См. proposal.md — Why. Состояние на момент планирования:

- `original/src/core/encoding.c` — 1078 строк:
  - `encoding.c:1–10` — includes: `core/encoding.h`, `core/encoding_japanese.h`,
    `core/encoding_korean.h`, `core/encoding_simp_chinese.h`,
    `core/encoding_trad_chinese.h`, `core/locale.h`, `core/string.h`,
    `<stdlib.h>`;
  - `encoding.c:12` — `#define HIGH_CHAR_COUNT 128`;
  - `encoding.c:14–20` — структура `letter_code` (`internal_value: uint8_t`,
    `bytes: int`, `utf8_value: uint8_t[3]`, `bytes_decomposed: int`,
    `utf8_decomposed: uint8_t[4]`);
  - `encoding.c:22–25` — структура `from_utf8_lookup` (`utf8: uint32_t`,
    `code: const letter_code*`);
  - `encoding.c:27–156` — `HIGH_TO_UTF8_DEFAULT[128]`;
  - `encoding.c:158–287` — `HIGH_TO_UTF8_EASTERN[128]`;
  - `encoding.c:290–419` — `HIGH_TO_UTF8_CZECH[128]` (C-комментарий: «Mix of
    DEFAULT and EASTERN because the translators got creative..»);
  - `encoding.c:421–550` — `HIGH_TO_UTF8_CYRILLIC[128]`;
  - `encoding.c:552–681` — `HIGH_TO_UTF8_GREEK[128]`;
  - `encoding.c:683–690` — `static struct { ... } data` (состояние модуля:
    `encoding`, `to_utf8_table`, `from_utf8_table[128]`,
    `from_utf8_decomposed_table[128]`, `utf8_table_size`,
    `decomposed_table_size`);
  - `encoding.c:692–708` — `calculate_utf8_value` (сборка uint32 из байтов);
  - `encoding.c:710–715` — `compare_utf8_lookup` (компаратор по `utf8`);
  - `encoding.c:717–730` — `build_reverse_lookup_table` (заполняет
    `from_utf8_table`, `qsort`);
  - `encoding.c:732–750` — `build_decomposed_lookup_table` (заполняет
    `from_utf8_decomposed_table` из полей `*_decomposed`, `qsort`);
  - `encoding.c:752–758` — `get_letter_code_for_internal` (индекс в прямой
    таблице, `NULL` для < 0x80);
  - `encoding.c:760–776` — `get_utf8_code` (разбор UTF-8-символа, выходной
    параметр `num_bytes`);
  - `encoding.c:778–786` — `is_combining_char` (комбинирующий символ 0xCC/0xCD);
  - `encoding.c:788–792` — `search_utf8_table` (`bsearch` по отсортированной
    таблице);
  - `encoding.c:794–825` — `get_letter_code_for_utf8` (поиск в обратной
    таблице; static-переменная `single_char`; выходные параметры `num_bytes`,
    `is_accent`);
  - `encoding.c:827–842` — `get_letter_code_for_combining_utf8` (поиск
    декомпозиции по предыдущему символу + комбинирующему);
  - `encoding.c:844–888` — `encoding_determine` (выбор таблицы и кодировки по
    языку; вызов `*Init()` для мультибайтовых; построение обратных таблиц);
  - `encoding.c:890–893` — `encoding_get`;
  - `encoding.c:895–898` — `encoding_is_multibyte` (`!data.to_utf8_table`);
  - `encoding.c:900–907` — `encoding_system_uses_decomposed` (`#ifdef
    __APPLE__`);
  - `encoding.c:909–912` — `is_ascii` (static-хелпер);
  - `encoding.c:914–917` — `encoding_can_display`;
  - `encoding.c:919–967` — `encoding_to_utf8` (внутренняя → UTF-8; ветка
    мультибайтовых через `*ToUtf8`);
  - `encoding.c:969–1020` — `encoding_from_utf8` (UTF-8 → внутренняя; ветка
    мультибайтовых через `*FromUtf8`; обработка акцентов);
  - `encoding.c:1022–1036` — `encoding_get_utf8_character_bytes`;
  - `encoding.c:1038–1060` — `encoding_utf16_to_utf8` (суррогатные пары);
  - `encoding.c:1062–1078` — `encoding_utf8_to_utf16`.
- `original/src/core/encoding.h` — 94 строки: include-guard + enum
  `encoding_type` (9 значений) + 10 прототипов.
- `src/main/kotlin/com/bsl90/exp/julius/core/Encoding.kt` — **существует,
  57 строк, заглушка**: KDoc файла «файл-заглушка модуля `core/encoding.c`»,
  две функции-заглушки `encodingToUtf8` (пишет `output[0] = 0`) и
  `encodingGetUtf8CharacterBytes` (всегда 1).
- Зависимости:
  - `core/encoding_japanese.h` → `encodingJapaneseInit`/`ToUtf8`/`FromUtf8` —
    **есть** (`core/EncodingJapanese.kt`, `porting-065`).
  - `core/encoding_korean.h` → `encodingKoreanInit`/`ToUtf8`/`FromUtf8` —
    **есть** (`core/EncodingKorean.kt`, `porting-066`).
  - `core/encoding_simp_chinese.h` → `encodingSimpChineseInit`/`ToUtf8`/
    `FromUtf8` — **есть** (`core/EncodingSimpChinese.kt`, `porting-067`).
  - `core/encoding_trad_chinese.h` → `encodingTradChineseInit`/`ToUtf8`/
    `FromUtf8` — **есть** (`core/EncodingTradChinese.kt`, `porting-068`).
  - `core/locale.h:7–28` — enum `language_type` (параметр
    `encoding_determine`); в Kotlin **отсутствует** (`core/Locale.kt` нет,
    задача `core_locale.md` не обработана) — нужна заглушка.
  - `core/string.h` — include есть, но ни одна string-функция в `encoding.c` не
    вызывается (проверено grep) — заглушка не нужна.
- Kotlin-потребители: `city/Message.kt:1143` (`encodingToUtf8` в `hasVideo`,
  четвёртый аргумент `0`) и четыре подмодуля кодировок
  (`encodingGetUtf8CharacterBytes` в `fromUtf8`).
- `original/src/core/encoding.done` отсутствует.
- Соглашения — скилл `convert-c-to-kotlin` (`module-conventions.md`: один
  C-модуль — один `.kt`; top-level `fun` по умолчанию; `private object`/
  `private var` для static-состояния; KDoc на русском; `mvn compile` — вердикт;
  `type-mapping.md`: `uint8_t`/`uint16_t`/`uint32_t` → `Int`; `const uint8_t*`/
  `char*` как место записи → `ByteArray`; `#define` → top-level `const val` с
  C-именем; `enum` → `enum class` с `value`; выходной параметр → результат-
  `data class`; `stubs-and-markers.md`: порядок заглушки зависимости) и
  прецеденты `porting-031…068` (ближайшие — `porting-065…068`: те же таблицы
  «внутренний код ↔ UTF-8», но там один подмодуль на файл; здесь — центральный
  модуль с пятью таблицами и диспетчером по кодировке).

## Goals / Non-Goals

**Goals:**

- Полный порт `encoding.c` + `encoding.h` в один файл `core/Encoding.kt`
  (перепись заглушки): enum `EncodingType`, структуры `LetterCode` и
  `FromUtf8Lookup`, пять таблиц по 128 записей, статическое состояние `data`,
  11 приватных хелперов, 10 публичных функций.
- Enum-заглушка `LanguageType` в новом `core/Locale.kt` (зависимость
  `encoding_determine`).
- Правка вызова `encodingToUtf8` в `city/Message.kt` (`decompose`: `0` →
  `false`).
- Маркер `encoding.done` + переименование файла задачи.

**Non-Goals:**

- Не портировать C-потребителей (`game.c`, `file_dialog.c`, `keyboard.c`,
  `keys.c`, `message.c` и др.) — только модуль.
- Не писать тесты — вердикт `mvn compile`.
- Не править C-исходники (кроме маркера `.done`).
- Не реализовывать `core/locale.c` «заодно» (правило `stubs-and-markers.md`:
  заглушка зависимости, а не полный перенос) — в `Locale.kt` только enum
  `LanguageType`, без функций `locale_*`.
- Не переносить остальные объявления `core/locale.h` (функции `locale_*`) —
  только enum, нужный `encoding.c`.
- Не исправлять «странный» C-значение `ENCODING_CZECH = 12502` (транслитерация,
  не улучшение).

## Decisions

### D1. Стратегия: перепись существующей заглушки

Правило задачи 2 из `.agents/tasks/core_encoding.md`: Kotlin-файл существует,
но в KDoc написано «файл-заглушка» → переписать. `Encoding.kt` (57 строк)
заменяется полным портом; обе функции-заглушки (`encodingToUtf8`,
`encodingGetUtf8CharacterBytes`) получают реальные реализации. Скилл
`convert-c-to-kotlin` — для транслитерации.

### D2. Пять таблиц `HIGH_TO_UTF8_*` — конвертация скриптом

5 × 128 = 640 записей × ~40 символов = ~655 строк C-кода (~60% файла) —
контекст не поместится. Правило замечания 5 из
`.agents/tasks/core_encoding.md`: «Если контекста не будет хватать, сконвертируй
их скриптом». Скрипт (одноразовый, вне репозитория — `awk`/`python` в
`/tmp/opencode`) читает `encoding.c:27–681` и генерирует Kotlin-литералы пяти
массивов `private val highToUtf8Default/Eastern/Czech/Cyrillic/Greek:
Array<LetterCode>` (запись `LetterCode(0x80, 3, intArrayOf(0xe2, 0x82, 0xac))`,
порядок C-таблицы). Проверка: количество записей (128 в каждой) и выборочная
сверка первых/последних/3–5 случайных записей каждой таблицы с C.

- **Альтернатива: переносить таблицы построчно вручную** — отклонено: 640
  записей не поместятся в контекст; скрипт детерминирован и проверяем.

### D3. Форма `LetterCode`: `data class` с `IntArray` и дефолтами

C `letter_code` → `data class LetterCode(val internalValue: Int, val bytes:
Int, val utf8Value: IntArray, val bytesDecomposed: Int = 0, val utf8Decomposed:
IntArray = intArrayOf())`. Поля `utf8Value`/`utf8Decomposed` — `IntArray`,
выровненный по размеру C-массива (3 и 4 байта, дополненного нулями — C-нулевая
инициализация). `bytesDecomposed`/`utf8Decomposed` — со значениями по
умолчанию: C-записи вида `{0x80, 3, {0xe2, 0x82, 0xac}}` задают только три
первых поля, остальные нулевые (позиционная инициализация C). Скрипт (D2)
генерирует и 3-польную, и 5-польную форму.

- **Альтернатива: фиксированные `IntArray(3)`/`IntArray(4)` без дефолтов** —
  отклонено: дефолты ближе к позиционной инициализации C и короче в литералах.

### D4. Форма `FromUtf8Lookup`: `data class` с nullable `code`

C `from_utf8_lookup` → `data class FromUtf8Lookup(var utf8: Int, var code:
LetterCode?)`. Поля `var` (C их присваивает в `build_*_lookup_table`). `code` —
nullable (C `NULL` до заполнения). Используется в двух таблицах
`EncodingData`.

### D5. Статическая структура `data` → `private object EncodingData`

C `static struct { ... } data` (шесть связанных полей) → `private object
EncodingData` (`module-conventions.md`: несколько связанных static-полей →
`private object`). Имя — не C-имя `data` (слишком общее, зарезервированное
модификатор `data`), а `EncodingData`; C-имя фиксируется в KDoc. Поля:
`var encoding: EncodingType = EncodingType.WESTERN_EUROPE` (C-нулевая
инициализация — 0, невалидное значение; `encodingDetermine` выставляет до
использования — расхождение в KDoc), `var toUtf8Table: Array<LetterCode>? =
null` (C `NULL` до `encodingDetermine` и для мультибайтовых), `val
fromUtf8Table: Array<FromUtf8Lookup>` и `val fromUtf8DecomposedTable:
Array<FromUtf8Lookup>` (по 128 элементов, C-нулевая инициализация), `var
utf8TableSize: Int = 0`, `var decomposedTableSize: Int = 0`.

### D6. Enum `EncodingType` — значения как в C

C `encoding_type` → `enum class EncodingType(val value: Int)` с членами
`UPPER_SNAKE_CASE` и числовыми значениями C: `WESTERN_EUROPE(1252)`,
`EASTERN_EUROPE(1250)`, `CZECH(12502)`, `CYRILLIC(1251)`, `GREEK(1253)`,
`TRADITIONAL_CHINESE(950)`, `SIMPLIFIED_CHINESE(936)`, `JAPANESE(932)`,
`KOREAN(949)`. `CZECH = 12502` — «странный» C-значение (вероятно, опечатка
вместо 1250), но переносится как есть (транслитерация, не улучшение;
`type-mapping.md`: числа обязательно сохраняются). `fromValue` — по образцу
`type-mapping.md`.

### D7. Зависимость `language_type` — enum-заглушка в новом `core/Locale.kt`

`stubs-and-markers.md`, порядок заглушки: «Файл заглушки — тоже один на
C-модуль». Enum объявлен в `core/locale.h:7–28` → создаётся `core/Locale.kt`
(не в `Encoding.kt` — иначе дробление модуля locale и расхождение с C-именем
заголовка). Форма: `enum class LanguageType(val value: Int)` со всеми 17
членами C-перечисления (`UNKNOWN(0)`, `ENGLISH(1)`, …, `GREEK(15)`,
`MAX_ITEMS(16)`), члены `UPPER_SNAKE_CASE`. KDoc: **заглушка**, ссылка на
`core/locale.h`/`core/locale.c` (реальная реализация), что реально делает C
(определение языка из языкового файла), последствие (значение точное, расхождений
нет; пометка нужна, потому что модуль `locale` ещё не перенесён). Функции
`locale_*` из `locale.h` **не** переносятся (encoding.c их не вызывает).

- **Альтернатива: локальный enum в `Encoding.kt`** — отклонено: C-модуль-владелец
  — `locale.h`; при переносе модуля locale локальная копия стала бы дублем.

### D8. `qsort`/`bsearch` → Kotlin-сортировка и бинарный поиск

C `qsort` в `build_reverse_lookup_table`/`build_decomposed_lookup_table` →
`sortWith(comparator)`. C `bsearch` в `search_utf8_table` → `binarySearch` с
компаратором (или ручной бинарный поиск — форма не принципиальна, важна
семантика: массив отсортирован компаратором, поиск по ключу). Компаратор
`compare_utf8_lookup` → `private fun compareUtf8Lookup(a: FromUtf8Lookup, b:
FromUtf8Lookup): Int` (сравнение по `utf8`). Таблицы `fromUtf8Table`/
`fromUtf8DecomposedTable` отсортированы этим компаратором.

### D9. Выходные параметры → результат-`data class`; static `single_char` → `private var`

`type-mapping.md`: «`T*` — выходной параметр; если выходных несколько —
`data class` результата». `get_utf8_code` (возвращает код + `num_bytes`) →
`private fun getUtf8Code(...): Utf8Code` с `data class Utf8Code(val value:
Int, val numBytes: Int)`. `get_letter_code_for_utf8` (возвращает `letter_code*`
+ `num_bytes` + `is_accent`) → `private fun getLetterCodeForUtf8(...):
LetterCodeForUtf8` с `data class LetterCodeForUtf8(val code: LetterCode?, val
numBytes: Int, val isAccent: Boolean)`. C-проверки `if (num_bytes)`/`if
(is_accent)` (опциональные выходные параметры) в Kotlin не нужны — результат
всегда полный, вызывающий использует нужные поля. Static-переменная
`single_char` внутри `get_letter_code_for_utf8` (`encoding.c:796`) → файловая
`private var singleChar` (C `static` → файловая видимость).

### D10. `Boolean` для C `int`-условий; правка вызова в `Message.kt`

`type-mapping.md` (поля-флаги `int` → `Boolean`, если только условие) и
прецедент `buffer_at_end` → `Buffer.atEnd(): Boolean`: функции, возвращающие C
`int` только как условие, → `Boolean`: `encodingIsMultibyte`,
`encodingSystemUsesDecomposed`, `encodingCanDisplay`. Параметр `decompose`
`encodingToUtf8` (C `int`, используется только в `if (decomposed && ...)`) →
`Boolean`. Следствие: существующий вызов `city/Message.kt:1143`
(`encodingToUtf8(msg.video.text, videoFile, FILE_NAME_MAX, 0)`) → литерал `0`
→ `false`. Единственная правка существующего файла-потребителя (отдельная таска,
один файл). `encodingGetUtf8CharacterBytes` остаётся `Int` (возвращает число
байтов, не условие).

- **Альтернатива: оставить `decompose: Int`** (как в заглушке) — отклонено:
  `encodingSystemUsesDecomposed` возвращает `Boolean`, и будущий портированный
  вызов `encoding_to_utf8(..., encoding_system_uses_decomposed())` потребовал бы
  приведения; `Boolean` согласован.

### D11. `encoding_system_uses_decomposed`: `#ifdef __APPLE__` → runtime-проверка OS

C-условная компиляция `#ifdef __APPLE__ return 1; #else return 0;` — на JVM
эквивалент — runtime-проверка ОС: `System.getProperty("os.name")` содержит
«Mac» → `true`, иначе `false` (сохраняет семантику C «декомпозиция на Apple» на
любой платформе). KDoc фиксирует расхождение (C — compile-time, Kotlin —
runtime).

- **Альтернатива: константа `false`** (проект таргетирует не-Apple JVM) —
  отклонено: меняет поведение на macOS; runtime-проверка верна везде. Альтернатива
  допустима, если реализующий сочтёт её достаточной — зафиксировать в KDoc.

### D12. Сигнатуры функций по `type-mapping.md`

`input`/`output` — `ByteArray` (C `const uint8_t*`/`char*` как место записи;
`encodingToUtf8.input` — non-null, C разыменовывает без NULL-проверки, проверка
у вызывающего); `outputLength` — `Int`; `encodingCanDisplay.utf8Char` —
`ByteArray` (C `const char*`, байтовый разбор); `encodingUtf16ToUtf8.input` —
`IntArray` (C `const uint16_t*` → `Int`), `output` — `ByteArray`;
`encodingUtf8ToUtf16.input` — `ByteArray`, `output` — `IntArray`;
`encodingDetermine.language` — `LanguageType`; возвращаемые типы:
`EncodingType`/`Boolean`/`Int` по D6/D10.

### D13. Верификация — `mvn compile` + сверка таблиц

Единственный вердикт — `mvn compile` (правило задачи 6; тесты не пишутся —
«Что не нужно делать» 1). Дополнительно для пяти таблиц (D2): подсчёт записей
(128 в каждой) и выборочная сверка с C. Потребителей у модуля пока нет (кроме
`Message.kt`) — компиляция подтверждает модуль, `Locale.kt` и `Message.kt`.

## Risks / Trade-offs

- [Большие таблицы — риск ошибки конвертации] 640 записей скриптом → митигация:
  подсчёт записей (128 в каждой) + выборочная сверка (D2, D13); скрипт
  детерминирован.
- [Выходные параметры `getUtf8Code`/`getLetterCodeForUtf8`] Несколько выходных
  значений легко потерять при переходе к результату-`data class` → митигация:
  перенос построчно (D9), зафиксировать поля в KDoc.
- [Static `single_char`] Файловая `private var` мутируется на каждом вызове
  `getLetterCodeForUtf8` (ветка < 0x80) → митигация: перенос построчно (D9);
  состояние файловое, как в C.
- [Порядок байтов и арифметика указателей в `toUtf8`/`fromUtf8`] C-цикл с
  `output < max_output` и сдвигом входа → митигация: перенос построчно с
  индексом, зафиксировать в KDoc; ошибка сломала бы конвертацию.
- [`CZECH = 12502`] «Странное» значение легко «исправить» на 1250 → митигация:
  переносить как в C (D6), пометка в KDoc.
- [`#ifdef __APPLE__`] Compile-time → runtime-проверка OS (D11) → митигация:
  KDoc фиксирует расхождение; альтернатива — константа.
- [Правка `Message.kt`] Смена `decompose` на `Boolean` требует правки вызова
  (D10) → митигация: отдельная таска (один файл), верификация `mvn compile`.
- [Форма `data class` с `IntArray`] `IntArray` внутри `data class` — `equals`/
  `hashCode` по ссылке; для таблиц не важно (поиск по компаратору) → зафиксировать
  в KDoc класса.

## Migration Plan

Порядок тасок (последовательно, каждая сразу помечается `- [x]`): проверки
(маркер `encoding.done`, состояние `Encoding.kt`, зависимости) → enum-заглушка
`LanguageType` в `Locale.kt` → конвертация `Encoding.kt` (заголовок и
константа → enum → структуры → пять таблиц скриптом → статическое состояние →
приватные хелперы → публичные функции) → правка вызова в `Message.kt` →
`mvn compile` → маркер `encoding.done` → переименование задачи в
`core_encoding_done.md`. Откат: `git checkout` `Message.kt`, вернуть `Encoding.kt`
к заглушке, удалить `Locale.kt` и `encoding.done`, вернуть имя файла задачи.