# Spec Delta

## Purpose

Модуль encoding — центральная кодировка Julius: определение кодировки по языку
игры, таблицы соответствия внутренних кодов и UTF-8 (прямые для пяти
письменностей и обратные, включая декомпозицию), конвертация строк между
внутренней кодировкой и UTF-8/UTF-16, проверка отображаемости символа и размер
UTF-8-символа. Порт `core/encoding.c` + `core/encoding.h` в один Kotlin-файл
`core/Encoding.kt` (правило задачи 2 из `.agents/tasks/core_encoding.md` —
существующий файл-заглушка переписывается реальной реализацией).

## ADDED Requirements

### Requirement: Файл модуля `core/Encoding.kt` — полный порт (перепись заглушки)

Весь модуль `core/encoding.c` + `core/encoding.h` SHALL жить в одном
Kotlin-файле `src/main/kotlin/com/bsl90/exp/julius/core/Encoding.kt` (правило
задачи 5 из `.agents/tasks/core_encoding.md`): KDoc файла-заголовка →
константа → enum → структуры → таблицы → статическое состояние → приватные
хелперы → публичные функции. Существующий `Encoding.kt` — заглушка (правило
задачи 2) — переписывается; других Kotlin-файлов модуля не создаётся (замечание
4).

#### Scenario: Состав файла

- **WHEN** прочитан `core/Encoding.kt` после обработки модуля
- **THEN** файл содержит KDoc файла-заголовка, `const val HIGH_CHAR_COUNT`,
  enum `EncodingType`, структуры `LetterCode` и `FromUtf8Lookup`, пять таблиц
  `HIGH_TO_UTF8_*`, статическое состояние `data`, все 11 приватных хелперов и
  все 10 публичных функций C-модуля; других файлов модуля не создано

#### Scenario: Файл без заглушек

- **WHEN** прочитан `core/Encoding.kt` после обработки модуля
- **THEN** ни одно объявление модуля не помечено **заглушкой** в KDoc — у всех
  реальное содержимое (полный порт); пометка **заглушка** осталась только у
  зависимости `LanguageType` в `core/Locale.kt`

### Requirement: Enum `EncodingType` — перенос `encoding_type`

Enum `encoding_type` (`encoding.h:11–21` — 9 значений) SHALL быть перенесён как
`enum class EncodingType(val value: Int)` с сохранением числовых значений C:
`WESTERN_EUROPE(1252)`, `EASTERN_EUROPE(1250)`, `CZECH(12502)`,
`CYRILLIC(1251)`, `GREEK(1253)`, `TRADITIONAL_CHINESE(950)`,
`SIMPLIFIED_CHINESE(936)`, `JAPANESE(932)`, `KOREAN(949)`. Значение
`CZECH = 12502` сохраняется как в C (транслитерация, не исправление).

#### Scenario: Значения enum

- **WHEN** прочитан enum `EncodingType` в `core/Encoding.kt`
- **THEN** присутствуют все 9 членов с числовыми значениями, совпадающими с
  `encoding.h:11–21` (включая `CZECH` = 12502); KDoc класса содержит C-имя
  перечисления `encoding_type`

### Requirement: Структуры модуля

Структура `letter_code` (`encoding.c:14–20`) SHALL быть перенесена как `data
class LetterCode` с полями-`Int` (массивы `utf8Value`/`utf8Decomposed` —
`IntArray`); структура `from_utf8_lookup` (`encoding.c:22–25`) SHALL быть
перенесена как `data class FromUtf8Lookup` с полями `utf8: Int` и `code:
LetterCode?`.

#### Scenario: Структуры перенесены

- **WHEN** прочитаны структуры `core/Encoding.kt`
- **THEN** присутствуют `LetterCode` с полями `internalValue`, `bytes`,
  `utf8Value`, `bytesDecomposed`, `utf8Decomposed` (последние два — со
  значениями по умолчанию, C-нулевая инициализация) и `FromUtf8Lookup` с полями
  `utf8` и `code` — в соответствие с C-структурами `letter_code` и
  `from_utf8_lookup`; KDoc каждого класса содержит C-имя структуры

### Requirement: Пять таблиц `HIGH_TO_UTF8_*` — полный перенос по 128 записей

Пять таблиц `HIGH_TO_UTF8_DEFAULT`, `HIGH_TO_UTF8_EASTERN`,
`HIGH_TO_UTF8_CZECH`, `HIGH_TO_UTF8_CYRILLIC`, `HIGH_TO_UTF8_GREEK`
(`encoding.c:27–681`) SHALL быть перенесены полностью: все 128 записей каждой
таблицы в порядке C-таблицы, без потерь и без перестановок. Допускается
конвертация скриптом (правило замечания 5 задачи); результат MUST быть проверен
на количество записей и совпадение с C-таблицами.

#### Scenario: Количество записей

- **WHEN** посчитаны записи каждой таблицы в `core/Encoding.kt`
- **THEN** в каждой из пяти таблиц ровно 128 записей — столько же, сколько в
  C-таблицах `HIGH_CHAR_COUNT`

#### Scenario: Совпадение с C-таблицами

- **WHEN** записи таблиц сверены с `encoding.c:27–681`
- **THEN** каждая запись совпадает по `internalValue`, `bytes`, байтам
  `utf8Value`, а также по `bytesDecomposed` и байтам `utf8Decomposed` (где они
  заданы); порядок записей сохранён

### Requirement: Статическая структура `data` — состояние модуля

Статическая структура `data` (`encoding.c:683–690` — поля `encoding`,
`to_utf8_table`, `from_utf8_table[128]`, `from_utf8_decomposed_table[128]`,
`utf8_table_size`, `decomposed_table_size`) SHALL быть перенесена как файловый
`private object` (несколько связанных static-полей); `toUtf8Table` — nullable
(`Array<LetterCode>?`, C `NULL` до `encodingDetermine` и для мультибайтовых
кодировок).

#### Scenario: Статическое состояние перенесено

- **WHEN** прочитано статическое состояние `core/Encoding.kt`
- **THEN** `private object` содержит все шесть полей C-структуры `data` с
  соответствующими типами; `toUtf8Table` — nullable

### Requirement: Приватные функции-хелперы

11 static-функций `encoding.c` (`calculate_utf8_value`, `compare_utf8_lookup`,
`build_reverse_lookup_table`, `build_decomposed_lookup_table`,
`get_letter_code_for_internal`, `get_utf8_code`, `is_combining_char`,
`search_utf8_table`, `get_letter_code_for_utf8`,
`get_letter_code_for_combining_utf8`, `is_ascii`) SHALL быть перенесены как
`private fun` в том же файле; выходные параметры C — как результат-`data class`.

#### Scenario: Полный набор хелперов

- **WHEN** прочитаны приватные функции `core/Encoding.kt`
- **THEN** присутствуют все 11 static-функций C-модуля как `private fun`;
  выходной параметр `getUtf8Code`/`getLetterCodeForUtf8` оформлен как
  результат-`data class`; static-переменная `singleChar` — файловая `private
  var`

### Requirement: Публичные функции модуля

10 публичных функций `encoding.h:29–92` SHALL быть перенесены как top-level
`fun` с C-именами в camelCase: `encodingDetermine`, `encodingGet`,
`encodingIsMultibyte`, `encodingSystemUsesDecomposed`, `encodingCanDisplay`,
`encodingToUtf8`, `encodingFromUtf8`, `encodingGetUtf8CharacterBytes`,
`encodingUtf16ToUtf8`, `encodingUtf8ToUtf16`. Функции, возвращающие C `int`
только как условие, SHALL возвращать `Boolean`.

#### Scenario: Полный набор функций

- **WHEN** прочитаны публичные функции `core/Encoding.kt`
- **THEN** присутствуют все 10 функций C-модуля с сигнатурами, совпадающими с
  `encoding.h:29–92` (параметры и возвращаемые типы по `type-mapping.md`);
  `encodingIsMultibyte`, `encodingSystemUsesDecomposed`, `encodingCanDisplay`
  и параметр `decompose` `encodingToUtf8` — `Boolean`

#### Scenario: Определение кодировки по языку

- **WHEN** вызвана `encodingDetermine(language)`
- **THEN** по языку выбирается таблица и кодировка: `POLISH` →
  `HIGH_TO_UTF8_EASTERN`/`EASTERN_EUROPE`, `CZECH` → `HIGH_TO_UTF8_CZECH`/
  `CZECH`, `RUSSIAN` → `HIGH_TO_UTF8_CYRILLIC`/`CYRILLIC`, `GREEK` →
  `HIGH_TO_UTF8_GREEK`/`GREEK`, `TRADITIONAL_CHINESE`/`SIMPLIFIED_CHINESE`/
  `KOREAN`/`JAPANESE` → вызов соответствующего `*Init()` и `toUtf8Table =
  null`, иначе → `HIGH_TO_UTF8_DEFAULT`/`WESTERN_EUROPE`; затем строятся обе
  обратные таблицы и возвращается кодировка (как в C `encoding.c:844–888`)

#### Scenario: Конвертация до UTF-8

- **WHEN** вызвана `encodingToUtf8` на входе во внутренней кодировке
- **THEN** при `toUtf8Table == null` выбирается ветка по кодировке
  (корейская/традиционная/упрощённая китайская/японская — вызов соответствующей
  `*ToUtf8`; иначе пустая строка); иначе байты < 0x80 копируются построчно,
  остальные берутся из таблицы (декомпозиция — если `decompose` и
  `bytesDecomposed > 0`); результат завершается нулём (как в C
  `encoding.c:919–967`)

#### Scenario: Конвертация из UTF-8

- **WHEN** вызвана `encodingFromUtf8` на входе UTF-8
- **THEN** при `toUtf8Table == null` выбирается ветка по кодировке (вызов
  соответствующей `*FromUtf8`); иначе ASCII копируется построчно,
  многобайтовые ищутся в обратной таблице; акцент-символ (комбинирующий) —
  поиск в декомпозиционной таблице с откатом на предыдущий символ; при
  отсутствии — `?`; результат завершается нулём (как в C `encoding.c:969–1020`)

#### Scenario: Размер UTF-8-символа

- **WHEN** вызвана `encodingGetUtf8CharacterBytes(input)`
- **THEN** по старшим битам байта: `0xxx xxxx` → 1, `110x xxxx` → 2,
  `1110 xxxx` → 3, `1111 0xxx` → 4, иначе (continuation-байт или неизвестный)
  → 1 (как в C `encoding.c:1022–1036`)

#### Scenario: Конвертация UTF-16 ↔ UTF-8

- **WHEN** вызваны `encodingUtf16ToUtf8` или `encodingUtf8ToUtf16`
- **THEN** посимвольная конвертация UTF-16 ↔ UTF-8 (включая суррогатные пары в
  `encodingUtf16ToUtf8`); обе функции завершают результат нулём (как в C
  `encoding.c:1038–1078`)

### Requirement: Зависимость `language_type` — enum-заглушка в `core/Locale.kt`

`encodingDetermine` принимает параметр `language_type` (`core/locale.h:7–28`) —
в Kotlin-реализации отсутствует (`core/Locale.kt` нет). SHALL быть создан файл
`core/Locale.kt` с enum `LanguageType(val value: Int)`, содержащим все 17
членов C-перечисления (`UNKNOWN(0)` … `MAX_ITEMS(16)`), с KDoc-пометкой
**заглушка**, ссылкой на `core/locale.h` и `core/locale.c` (реальная
реализация) и описанием последствий.

#### Scenario: Enum-заглушка создан

- **WHEN** прочитан `core/Locale.kt` после обработки модуля
- **THEN** содержит `enum class LanguageType(val value: Int)` со всеми 17
  членами C-перечисления `language_type` и KDoc-пометкой **заглушка** со
  ссылкой на `core/locale.h`/`core/locale.c`

#### Scenario: Остальные зависимости уже удовлетворены

- **WHEN** проверены остальные includes `encoding.c:1–8`
- **THEN** `core/encoding_japanese.h`, `core/encoding_korean.h`,
  `core/encoding_simp_chinese.h`, `core/encoding_trad_chinese.h` → функции
  `*Init`/`*ToUtf8`/`*FromUtf8` есть в соответствующих файлах, а `core/string.h`
  → ни одна string-функция в `encoding.c` не вызывается — новых заглушек для
  них не требуется

### Requirement: Вызов `encodingToUtf8` в `city/Message.kt`

Параметр `decompose` функции `encodingToUtf8` становится `Boolean`;
существующий вызов `city/Message.kt:1143` (литерал `0`) SHALL быть приведён к
`false`. Единственная правка существующего файла-потребителя.

#### Scenario: Вызов приведён к Boolean

- **WHEN** прочитан вызов `encodingToUtf8` в `hasVideo` модуля `city/Message.kt`
- **THEN** четвёртый аргумент — `false` (а не `0`); остальные аргументы и
  поведение `hasVideo` не изменены

### Requirement: Документация модуля

KDoc SHALL быть на русском (правило задачи 7 из
`.agents/tasks/core_encoding.md`): файла-заголовка (какому C-модулю
соответствует — `core/encoding.c` + `core/encoding.h`; C-потребители —
справочно), каждой функции, структуры, enum, таблицы и статического состояния.

#### Scenario: KDoc модуля

- **WHEN** прочитан KDoc `core/Encoding.kt`
- **THEN** есть KDoc файла-заголовка со ссылкой на C-модуль; KDoc есть у всех
  10 публичных функций, 11 приватных хелперов, обеих структур, enum и
  статического состояния

### Requirement: Маркер готовности `.done`

По завершении обработки модуля SHALL быть создан пустой файл
`original/src/core/encoding.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках. Если маркер существует до начала
обработки — работа прерывается с сообщением (правило задачи 3 из
`.agents/tasks/core_encoding.md`).

#### Scenario: Маркер создан

- **WHEN** все задачи обработки выполнены и сборка зелёная
- **THEN** `original/src/core/encoding.done` существует, размер 0 байт

#### Scenario: Маркер отсутствует до начала

- **WHEN** выполнена предварительная проверка и
  `original/src/core/encoding.done` уже существует
- **THEN** работа прервана, о модуле сообщено пользователю (модуль уже
  обработан)

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное новое изменение — файл `encoding.done`