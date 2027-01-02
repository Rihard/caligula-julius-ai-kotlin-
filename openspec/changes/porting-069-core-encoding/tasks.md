# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`) (правило замечания 4 из `.agents/tasks/core_encoding.md`). Каждая
таска затрагивает не более одного файла (правило замечания 2). Тесты не
пишутся — критерий приёмки: успешная компиляция. `encoding.c` — 1078 строк
(> 500), поэтому конвертация дробится на таски по сущностям (правило задачи 3
из `.agents/tasks/core_encoding.md`): enum → структуры → пять таблиц →
статическое состояние → каждый хелпер → каждая функция. Категории — по правилу
задачи 1 из `.agents/tasks/core_encoding.md`.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/core/encoding.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан;
  правило задачи 3 из `.agents/tasks/core_encoding.md`). Верификация: команда
  выполнена, результат зафиксирован (файла нет — продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/core/Encoding.kt`: отсутствует /
  заглушка (KDoc «ЗАГЛУШКА»/«**заглушка**»/«файл-заглушка») / реализован
  (правила задач 2–3 из `.agents/tasks/core_encoding.md`). Верификация: чтение
  файла выполнено, состояние зафиксировано (ожидаемо: файл **существует,
  заглушка** — KDoc «файл-заглушка модуля `core/encoding.c`», две функции
  `encodingToUtf8` и `encodingGetUtf8CharacterBytes`; стратегия «перепись
  заглушки», D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): includes `encoding.c:1–8` — `core/encoding_japanese.h` →
  `encodingJapaneseInit`/`ToUtf8`/`FromUtf8`; `core/encoding_korean.h` →
  `encodingKoreanInit`/`ToUtf8`/`FromUtf8`; `core/encoding_simp_chinese.h` →
  `encodingSimpChineseInit`/`ToUtf8`/`FromUtf8`; `core/encoding_trad_chinese.h`
  → `encodingTradChineseInit`/`ToUtf8`/`FromUtf8`; `core/locale.h` → enum
  `language_type` (параметр `encoding_determine`, `encoding.c:844`);
  `core/string.h` → string-функции (проверить фактические вызовы). Поиск по
  `src/main/kotlin`: четыре подмодуля есть (`EncodingJapanese.kt`,
  `EncodingKorean.kt`, `EncodingSimpChinese.kt`, `EncodingTradChinese.kt`);
  `LanguageType`/`language_type` — **отсутствует** (`core/Locale.kt` нет) →
  нужна enum-заглушка (D7); `core/string.h` — ни одна string-функция в
  `encoding.c` не вызывается → заглушка не нужна. Верификация: includes сверены
  с фактическими вызовами в `encoding.c`; поиск по `src/main/kotlin`
  подтверждает: четыре подмодуля найдены, `LanguageType` не найден, string-
  функции в `encoding.c` отсутствуют.
- [x] 2.2 Создать `src/main/kotlin/com/bsl90/exp/julius/core/Locale.kt` —
  enum-заглушка `LanguageType` (D7): KDoc файла-заголовка (C-модуль
  `core/locale.c` + `core/locale.h`; **заглушка** — перенесён только enum,
  нужный `core/encoding.c`); `enum class LanguageType(val value: Int)` со всеми
  17 членами C-перечисления `language_type` (`locale.h:7–28`) в порядке C:
  `UNKNOWN(0)`, `ENGLISH(1)`, `FRENCH(2)`, `GERMAN(3)`, `ITALIAN(4)`,
  `SPANISH(5)`, `JAPANESE(6)`, `KOREAN(7)`, `POLISH(8)`, `PORTUGUESE(9)`,
  `RUSSIAN(10)`, `SWEDISH(11)`, `SIMPLIFIED_CHINESE(12)`,
  `TRADITIONAL_CHINESE(13)`, `CZECH(14)`, `GREEK(15)`, `MAX_ITEMS(16)`;
  `companion object` с `fromValue` (по `type-mapping.md`). KDoc enum: **
  заглушка**, ссылка на `core/locale.h:7–28` и `core/locale.c` (реальная
  реализация), что реально делает C (определение языка из языкового файла),
  последствие (значения точные, расхождений нет; пометка нужна, потому что
  модуль `locale` ещё не перенесён). Функции `locale_*` **не** переносятся.
  Единственный файл таски — `Locale.kt`. Верификация: файл создан; enum содержит
  17 членов с значениями, совпадающими с `locale.h:7–28`; KDoc с пометкой
  **заглушка**.

## 3. Конвертация

- [x] 3.1 Создать `src/main/kotlin/com/bsl90/exp/julius/core/Encoding.kt`
  (перепись заглушки) — заголовок файла и константа (D1): KDoc файла-заголовка
  (C-модуль `core/encoding.c` + `core/encoding.h`; C-потребители — справочно:
  `game/game.c`, `window/file_dialog.c`, `game/file.c`, `input/keyboard.c`,
  `input/keys.c`, `city/message.c` и др.); `const val HIGH_CHAR_COUNT = 128`
  (C `#define`, `encoding.c:12` — top-level `const val` с C-именем,
  `type-mapping.md`). Единственный файл таски — `Encoding.kt`. Верификация:
  файл создан (старое содержимое заглушки заменено); KDoc файла-заголовка и
  константа на месте.
- [x] 3.2 Перенести enum `encoding_type` (`encoding.h:11–21`): `enum class
  EncodingType(val value: Int)` с членами `UPPER_SNAKE_CASE` и значениями C:
  `WESTERN_EUROPE(1252)`, `EASTERN_EUROPE(1250)`, `CZECH(12502)`,
  `CYRILLIC(1251)`, `GREEK(1253)`, `TRADITIONAL_CHINESE(950)`,
  `SIMPLIFIED_CHINESE(936)`, `JAPANESE(932)`, `KOREAN(949)`; `companion object`
  с `fromValue` (D6). KDoc enum: C-имя `encoding_type`, примечание про
  `CZECH = 12502` (переносится как в C, не исправляется). Единственный файл
  таски — `Encoding.kt`. Верификация: enum на месте; 9 членов; значения сверены
  с `encoding.h:11–21`.
- [x] 3.3 Перенести структуру `letter_code` (`encoding.c:14–20`): `data class
  LetterCode(val internalValue: Int, val bytes: Int, val utf8Value: IntArray,
  val bytesDecomposed: Int = 0, val utf8Decomposed: IntArray = intArrayOf())`
  (D3; KDoc класса — C-имя структуры, примечание про `IntArray` и `equals` по
  ссылке, дефолты `bytesDecomposed`/`utf8Decomposed` — C-нулевая инициализация
  невыбранных полей). Единственный файл таски — `Encoding.kt`. Верификация:
  структура на месте с KDoc.
- [x] 3.4 Перенести структуру `from_utf8_lookup` (`encoding.c:22–25`): `data
  class FromUtf8Lookup(var utf8: Int, var code: LetterCode?)` (D4; KDoc —
  C-имя структуры, `code` nullable — C `NULL` до заполнения). Единственный
  файл таски — `Encoding.kt`. Верификация: структура на месте с KDoc.
- [x] 3.5 Перенести таблицу `HIGH_TO_UTF8_DEFAULT` скриптом (D2): одноразовый
  скрипт (вне репозитория, `/tmp/opencode`) читает `encoding.c:27–156` и
  генерирует Kotlin-литерал `private val highToUtf8Default: Array<LetterCode>`
  (128 записей `LetterCode(0x80, 3, intArrayOf(0xe2, 0x82, 0xac))`, порядок
  C-таблицы; `utf8Value`/`utf8Decomposed` выровнены по 3/4 байта); вставить в
  `Encoding.kt` после структур; KDoc — C-имя таблицы, количество записей,
  назначение (западноевропейская Windows-1252). Проверка: количество записей =
  128; выборочная сверка первых/последних/3–5 случайных записей с C-таблицей.
  Единственный файл таски — `Encoding.kt`. Верификация: записей 128;
  выборочная сверка совпала.
- [x] 3.6 Перенести таблицу `HIGH_TO_UTF8_EASTERN` скриптом (D2): скрипт читает
  `encoding.c:158–287` и генерирует `private val highToUtf8Eastern:
  Array<LetterCode>` (128 записей); KDoc — C-имя, количество, назначение
  (центральная/восточная Европа, Windows-1250, польский). Проверка: записей
  128; выборочная сверка. Единственный файл таски — `Encoding.kt`. Верификация:
  записей 128; сверка совпала.
- [x] 3.7 Перенести таблицу `HIGH_TO_UTF8_CZECH` скриптом (D2): скрипт читает
  `encoding.c:290–419` и генерирует `private val highToUtf8Czech:
  Array<LetterCode>` (128 записей); KDoc — C-имя, количество, назначение (чешский
  фан-перевод; C-комментарий «Mix of DEFAULT and EASTERN because the
  translators got creative..»). Проверка: записей 128; выборочная сверка.
  Единственный файл таски — `Encoding.kt`. Верификация: записей 128; сверка
  совпала.
- [x] 3.8 Перенести таблицу `HIGH_TO_UTF8_CYRILLIC` скриптом (D2): скрипт
  читает `encoding.c:421–550` и генерирует `private val highToUtf8Cyrillic:
  Array<LetterCode>` (128 записей); KDoc — C-имя, количество, назначение
  (кириллица, Windows-1251, русский). Проверка: записей 128; выборочная сверка.
  Единственный файл таски — `Encoding.kt`. Верификация: записей 128; сверка
  совпала.
- [x] 3.9 Перенести таблицу `HIGH_TO_UTF8_GREEK` скриптом (D2): скрипт читает
  `encoding.c:552–681` и генерирует `private val highToUtf8Greek:
  Array<LetterCode>` (128 записей); KDoc — C-имя, количество, назначение
  (грецкая, Windows-1253). Проверка: записей 128; выборочная сверка.
  Единственный файл таски — `Encoding.kt`. Верификация: записей 128; сверка
  совпала.
- [x] 3.10 Перенести статическую структуру `data` (`encoding.c:683–690`):
  `private object EncodingData` (D5) с полями `var encoding: EncodingType =
  EncodingType.WESTERN_EUROPE` (C-нулевая инициализация — расхождение в KDoc),
  `var toUtf8Table: Array<LetterCode>? = null`, `val fromUtf8Table:
  Array<FromUtf8Lookup>` и `val fromUtf8DecomposedTable: Array<FromUtf8Lookup>`
  (по 128 элементов, C-нулевая инициализация), `var utf8TableSize: Int = 0`,
  `var decomposedTableSize: Int = 0`; KDoc — C-имя структуры `data`, назначение
  (состояние модуля). Единственный файл таски — `Encoding.kt`. Верификация:
  object на месте; шесть полей с типами по D5.
- [x] 3.11 Перенести `calculate_utf8_value` (`encoding.c:692–708`): `data class
  Utf8Code(val value: Int, val numBytes: Int)` (результат-`data class` для
  выходного параметра `num_bytes`, D9) и `private fun calculateUtf8Value(bytes:
  IntArray, length: Int): Utf8Code` — сборка uint32 из байтов (посимвольный
  сдвиг по `length`). Единственный файл таски — `Encoding.kt`. Верификация:
  функция и результат-класс на месте; KDoc на русском.
- [x] 3.12 Перенести компаратор `compare_utf8_lookup` (`encoding.c:710–715`):
  `private fun compareUtf8Lookup(a: FromUtf8Lookup, b: FromUtf8Lookup): Int` —
  сравнение по `utf8` (`va == vb ? 0 : (va < vb ? -1 : 1)`). Единственный файл
  таски — `Encoding.kt`. Верификация: компаратор на месте; KDoc на русском.
- [x] 3.13 Перенести `build_reverse_lookup_table` (`encoding.c:717–730`):
  `private fun buildReverseLookupTable()` — guard `if (toUtf8Table == null)` →
  `utf8TableSize = 0`; иначе заполнение `fromUtf8Table[i]` из `toUtf8Table[i]`
  (`code` + `calculateUtf8Value`) и `sortWith(compareUtf8Lookup)`;
  `utf8TableSize = HIGH_CHAR_COUNT`. Единственный файл таски — `Encoding.kt`.
  Верификация: функция на месте; KDoc фиксирует guard и сортировку.
- [x] 3.14 Перенести `build_decomposed_lookup_table` (`encoding.c:732–750`):
  `private fun buildDecomposedLookupTable()` — guard `if (toUtf8Table == null)`;
  иначе заполнение `fromUtf8DecomposedTable` только из записей с
  `bytesDecomposed > 0` (индексный счётчик), `sortWith(compareUtf8Lookup)`;
  `decomposedTableSize` = число заполненных. Единственный файл таски —
  `Encoding.kt`. Верификация: функция на месте; KDoc фиксирует отбор по
  `bytesDecomposed > 0`.
- [x] 3.15 Перенести `get_letter_code_for_internal` (`encoding.c:752–758`):
  `private fun getLetterCodeForInternal(c: Int): LetterCode?` — `null` для
  `c < 0x80` или `toUtf8Table == null`; иначе `toUtf8Table[c - 0x80]`.
  Единственный файл таски — `Encoding.kt`. Верификация: функция на месте; KDoc
  на русском.
- [x] 3.16 Перенести `get_utf8_code` (`encoding.c:760–776`): `private fun
  getUtf8Code(c: ByteArray, offset: Int): Utf8Code` — разбор UTF-8-символа по
  старшим битам (1/2/3 байта; иначе `numBytes = 1`, `value = 0`); выходной
  параметр `num_bytes` — поле `numBytes` результата (D9). Единственный файл
  таски — `Encoding.kt`. Верификация: функция на месте; KDoc фиксирует ветки
  разбора.
- [x] 3.17 Перенести `is_combining_char` (`encoding.c:778–786`): `private fun
  isCombiningChar(b1: Int, b2: Int): Boolean` — `b1 == 0xCC && b2 >= 0x80` или
  `b1 == 0xCD && b2 <= 0xAF`. Единственный файл таски — `Encoding.kt`.
  Верификация: функция на месте; KDoc на русском.
- [x] 3.18 Перенести `search_utf8_table` (`encoding.c:788–792`): `private fun
  searchUtf8Table(key: FromUtf8Lookup, table: Array<FromUtf8Lookup>, size:
  Int): LetterCode?` — бинарный поиск по `compareUtf8Lookup` (C `bsearch`,
  D8); `null` при промахе. Единственный файл таски — `Encoding.kt`. Верификация:
  функция на месте; KDoc фиксирует бинарный поиск.
- [x] 3.19 Перенести `get_letter_code_for_utf8` (`encoding.c:794–825`):
  `data class LetterCodeForUtf8(val code: LetterCode?, val numBytes: Int, val
  isAccent: Boolean)` (результат для выходных параметров `num_bytes`/`is_accent`,
  D9), файловая `private var singleChar = LetterCode(...)` (C static
  `single_char`, `encoding.c:796`) и `private fun getLetterCodeForUtf8(c:
  ByteArray, offset: Int): LetterCodeForUtf8` — разбор символа; ветка < 0x80
  (пишет в `singleChar`); 2-байтовый (комбинирующий → `isAccent = true`,
  `code = null`); 3-байтовый; поиск в `fromUtf8Table` через `searchUtf8Table`.
  Единственный файл таски — `Encoding.kt`. Верификация: функция, результат-класс
  и `singleChar` на месте; KDoc фиксирует ветки и `isAccent`.
- [x] 3.20 Перенести `get_letter_code_for_combining_utf8` (`encoding.c:827–842`):
  `private fun getLetterCodeForCombiningUtf8(prevChar: ByteArray, combiningChar:
  ByteArray): LetterCode?` — `getUtf8Code` для обоих; сдвиг кода комбинирующего
  символа по `prevBytes` (fallthrough `case 2`/`case 1`); OR с `prevCode`;
  поиск в `fromUtf8DecomposedTable` через `searchUtf8Table`. Единственный файл
  таски — `Encoding.kt`. Верификация: функция на месте; KDoc фиксирует сдвиг и
  fallthrough.
- [x] 3.21 Перенести `is_ascii` (`encoding.c:909–912`): `private fun isAscii(
  utf8Char: ByteArray, offset: Int): Boolean` — `((utf8Char[offset]) & 0x80) ==
  0`. Единственный файл таски — `Encoding.kt`. Верификация: функция на месте;
  KDoc на русском.
- [x] 3.22 Перенести `encoding_determine` (`encoding.c:844–888`): `fun
  encodingDetermine(language: LanguageType): EncodingType` — `when` по языку:
  `POLISH` → `highToUtf8Eastern`/`EASTERN_EUROPE`, `CZECH` → `highToUtf8Czech`/
  `CZECH`, `RUSSIAN` → `highToUtf8Cyrillic`/`CYRILLIC`, `GREEK` →
  `highToUtf8Greek`/`GREEK`, `TRADITIONAL_CHINESE`/`SIMPLIFIED_CHINESE`/
  `KOREAN`/`JAPANESE` → вызов `encodingTradChineseInit()`/`encodingSimpChinese
  Init()`/`encodingKoreanInit()`/`encodingJapaneseInit()` и `toUtf8Table =
  null`, иначе → `highToUtf8Default`/`WESTERN_EUROPE`; затем
  `buildReverseLookupTable()` + `buildDecomposedLookupTable()`; возврат
  `EncodingData.encoding`. Единственный файл таски — `Encoding.kt`. Верификация:
  функция на месте; все ветки `when` сверены с `encoding.c:844–888`; KDoc на
  русском.
- [x] 3.23 Перенести `encoding_get` (`encoding.c:890–893`): `fun encodingGet():
  EncodingType` — возврат `EncodingData.encoding`. Единственный файл таски —
  `Encoding.kt`. Верификация: функция на месте; KDoc на русском.
- [x] 3.24 Перенести `encoding_is_multibyte` (`encoding.c:895–898`): `fun
  encodingIsMultibyte(): Boolean` — `EncodingData.toUtf8Table == null` (D10).
  Единственный файл таски — `Encoding.kt`. Верификация: функция на месте;
  KDoc на русском.
- [x] 3.25 Перенести `encoding_system_uses_decomposed` (`encoding.c:900–907`):
  `fun encodingSystemUsesDecomposed(): Boolean` — runtime-проверка ОС (D11):
  `System.getProperty("os.name")` содержит «Mac» → `true`, иначе `false`; KDoc
  фиксирует расхождение (C `#ifdef __APPLE__` — compile-time). Единственный
  файл таски — `Encoding.kt`. Верификация: функция на месте; KDoc фиксирует
  расхождение.
- [x] 3.26 Перенести `encoding_can_display` (`encoding.c:914–917`): `fun
  encodingCanDisplay(utf8Char: ByteArray, offset: Int): Boolean` — `isAscii`
  или `getLetterCodeForUtf8(...).code != null` (D10). Единственный файл таски —
  `Encoding.kt`. Верификация: функция на месте; KDoc на русском.
- [x] 3.27 Перенести `encoding_to_utf8` (`encoding.c:919–967`): `fun
  encodingToUtf8(input: ByteArray, output: ByteArray, outputLength: Int,
  decompose: Boolean)` (построчный перенос: при `toUtf8Table == null` ветка по
  кодировке — `encodingKoreanToUtf8`/`encodingTradChineseToUtf8`/
  `encodingSimpChineseToUtf8`/`encodingJapaneseToUtf8`, иначе `output[0] = 0`;
  иначе цикл по входу: ASCII < 0x80 построчно, иначе `getLetterCodeForInternal`
  и запись `utf8Value`/`utf8Decomposed` (декомпозиция — если `decompose` и
  `bytesDecomposed > 0`); граница `outputLength - 1`; завершение нулём).
  Единственный файл таски — `Encoding.kt`. Верификация: функция на месте;
  сигнатура сверена с `encoding.h:63`; KDoc фиксирует ветку мультибайтовых.
- [x] 3.28 Перенести `encoding_from_utf8` (`encoding.c:969–1020`): `fun
  encodingFromUtf8(input: ByteArray, output: ByteArray, outputLength: Int)`
  (построчный перенос: при `toUtf8Table == null` ветка по кодировке —
  `encodingKoreanFromUtf8`/`encodingTradChineseFromUtf8`/
  `encodingSimpChineseFromUtf8`/`encodingJapaneseFromUtf8` с `return`; иначе
  цикл: ASCII построчно, иначе `getLetterCodeForUtf8`; при `code != null` —
  `internalValue`; при `isAccent` — `getLetterCodeForCombiningUtf8` с откатом
  `--output` (или `?`); иначе `?`; сдвиг входа на `numBytes`; завершение
  нулём). Единственный файл таски — `Encoding.kt`. Верификация: функция на
  месте; сигнатура сверена с `encoding.h:71`; KDoc фиксирует ветку акцентов.
- [x] 3.29 Перенести `encoding_get_utf8_character_bytes` (`encoding.c:1022–1036`):
  `fun encodingGetUtf8CharacterBytes(input: Int): Int` — по старшим битам:
  `0xxx xxxx` → 1, `110x xxxx` → 2, `1110 xxxx` → 3, `1111 0xxx` → 4, иначе → 1.
  Единственный файл таски — `Encoding.kt`. Верификация: функция на месте;
  сигнатура сверена с `encoding.h:78`; KDoc на русском.
- [x] 3.30 Перенести `encoding_utf16_to_utf8` (`encoding.c:1038–1060`): `fun
  encodingUtf16ToUtf8(input: IntArray, output: ByteArray)` (построчный перенос:
  1-байтовый (< 0xFF80 → 0), 2-байтовый, суррогатная пара (0xD800–0xDBFF +
  0xDC00–0xDFFF → 4 байта, `i += 1`), иначе 3-байтовый; завершение нулём).
  Единственный файл таски — `Encoding.kt`. Верификация: функция на месте;
  сигнатура сверена с `encoding.h:85`; KDoc фиксирует суррогатные пары.
- [x] 3.31 Перенести `encoding_utf8_to_utf16` (`encoding.c:1062–1078`): `fun
  encodingUtf8ToUtf16(input: ByteArray, output: IntArray)` (построчный перенос:
  3-байтовый (`& 0xE0 == 0xE0`), 2-байтовый (`& 0xC0 == 0xC0`), иначе 1-байтовый;
  сдвиг входа на 1/2/3; завершение нулём). Единственный файл таски —
  `Encoding.kt`. Верификация: функция на месте; сигнатура сверена с
  `encoding.h:92`; KDoc на русском.
- [x] 3.32 Привести вызов `encodingToUtf8` в
  `src/main/kotlin/com/bsl90/exp/julius/city/Message.kt` к новому `Boolean`-
  параметру (D10): в `hasVideo` (строка 1143) четвёртый аргумент `0` → `false`;
  остальные аргументы и поведение `hasVideo` не меняются. Единственный файл
  таски — `Message.kt`. Верификация: вызов `encodingToUtf8(msg.video.text,
  videoFile, FILE_NAME_MAX, false)`; других правок `Message.kt` нет.

## 4. Финальные проверки и маркер

- [x] 4.1 Проверить компиляцию: `mvn compile` из корня проекта — зелёная
  сборка (правило задачи 6 из `.agents/tasks/core_encoding.md`; заодно
  подтверждает, что `Locale.kt` с enum-заглушкой и `Message.kt` с правкой вызова
  не сломаны). Верификация: команда выполнена, BUILD SUCCESS.
- [x] 4.2 Создать пустой маркер `original/src/core/encoding.done` (правило
  задачи 8; единственная правка в `original/`). Верификация: `git status
  original/` показывает единственное новое изменение — `encoding.done`, размер
  0 байт.
- [x] 4.3 Переименовать `.agents/tasks/core_encoding.md` в
  `.agents/tasks/core_encoding_done.md` (правило задачи 8). Верификация: файл
  `core_encoding_done.md` существует, `core_encoding.md` — нет.

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.