# Spec Delta

## Purpose

Модуль encoding_japanese — японская кодировка Shift-JIS (CP-932) Julius:
таблица соответствия CP-932 ↔ UTF-8 (прямая и обратная), маппинг Shift-JIS в
image-id шрифта и конвертация строк в обе стороны. Порт
`core/encoding_japanese.c` + `core/encoding_japanese.h` в один Kotlin-файл
`core/EncodingJapanese.kt` (правило задачи 1 из
`.agents/tasks/core_encoding_japanese.md` — файл отсутствует, перенос с нуля).

## ADDED Requirements

### Requirement: Файл модуля `core/EncodingJapanese.kt` — полный порт

Весь модуль `core/encoding_japanese.c` + `core/encoding_japanese.h` SHALL жить
в одном Kotlin-файле `src/main/kotlin/com/bsl90/exp/julius/core/
EncodingJapanese.kt` (правило задачи 5 из
`.agents/tasks/core_encoding_japanese.md`): KDoc файла-заголовка → константы →
структуры → таблицы → статические переменные → компараторы → публичные
функции. Других Kotlin-файлов модуля не создаётся (замечание 4).

#### Scenario: Состав файла

- **WHEN** прочитан `core/EncodingJapanese.kt` после обработки модуля
- **THEN** файл содержит KDoc файла-заголовка, константы, обе структуры, все
  таблицы, статические переменные, компараторы и все 4 публичные функции C-
  модуля; других файлов модуля не создано

#### Scenario: Файл без заглушек

- **WHEN** прочитан `core/EncodingJapanese.kt` после обработки модуля
- **THEN** ни одно объявление модуля не помечено **заглушкой** в KDoc — у всех
  реальное содержимое (полный порт)

### Requirement: Константы и структуры модуля

Константы `#define` (`encoding_japanese.c:10–12`) SHALL быть перенесены как
top-level `const val` с C-именами: `HALF_WIDTH_START = 0`, `NUM_HALF_WIDTH =
63`, `FULL_WIDTH_START = NUM_HALF_WIDTH` (63). Структуры `japanese_entry`
(`cp932: uint16_t`, `utf8: uint8_t[3]`) и `japanese_image_entry` (`cp932:
uint16_t`, `image_id: int`) SHALL быть перенесены как `data class` с C-именами
в CamelCase и полями-`Int` (правило «`Int` везде», `type-mapping.md`).

#### Scenario: Константы перенесены

- **WHEN** прочитаны константы `core/EncodingJapanese.kt`
- **THEN** присутствуют `HALF_WIDTH_START` = 0, `NUM_HALF_WIDTH` = 63,
  `FULL_WIDTH_START` = 63 (= `NUM_HALF_WIDTH`) с C-именами

#### Scenario: Структуры перенесены

- **WHEN** прочитаны структуры `core/EncodingJapanese.kt`
- **THEN** присутствуют `JapaneseEntry` (поля `cp932`, `utf8`) и
  `JapaneseImageEntry` (поля `cp932`, `imageId`) — по одному полю в
  соответствие с C-структурами `japanese_entry` и `japanese_image_entry`

### Requirement: Таблица `codepage_to_utf8` — полный перенос 7253 записей

Таблица `codepage_to_utf8` (`encoding_japanese.c:24–7278`, 7253 записи
`{cp932, utf8[3]}`) SHALL быть перенесена полностью: все 7253 записи в порядке
C-таблицы, без потерь и без перестановок. Так как таблица занимает ~7255 строк
C-кода (правило замечания 5 из `.agents/tasks/core_encoding_japanese.md`),
допускается конвертация скриптом; результат MUST быть проверен на количество
записей и совпадение с C-таблицей.

#### Scenario: Количество записей

- **WHEN** посчитаны записи таблицы в `core/EncodingJapanese.kt`
- **THEN** записей ровно 7253 — столько же, сколько в C-таблице
  `codepage_to_utf8`

#### Scenario: Совпадение с C-таблицей

- **WHEN** записи таблицы сверены с `encoding_japanese.c:25–7277`
- **THEN** каждая запись совпадает по `cp932` и всем трём байтам `utf8`
  (включая нулевые байты-терминаторы), порядок записей сохранён

### Requirement: Таблицы image-id и статические переменные

Таблицы `image_id_block_indexes` (128 элементов, `encoding_japanese.c:7284–
7289`), `image_id_punctuation_81` (96 элементов, `7291–7299`), `image_entries`
(43 записи, `7301–7344`) SHALL быть перенесены полностью с C-именами.
Статические переменные SHALL быть перенесены: `utf8_to_codepage` (массив,
заполняется в `init`) — файловая `private var` (nullable до инициализации);
`num_entries` — `private val` (количество записей таблицы).

#### Scenario: Таблицы image-id перенесены

- **WHEN** прочитаны таблицы `image_id_block_indexes`,
  `image_id_punctuation_81`, `image_entries` в `core/EncodingJapanese.kt`
- **THEN** каждая содержит те же элементы в том же порядке и количестве, что
  и C-таблица (128 / 96 / 43)

#### Scenario: Статические переменные перенесены

- **WHEN** прочитаны статические переменные `core/EncodingJapanese.kt`
- **THEN** `utf8ToCodepage` — `private var` (nullable, заполняется в
  `encodingJapaneseInit`), `numEntries` — `private val` = 7253

### Requirement: Публичные функции модуля

4 публичные функции `encoding_japanese.h:6–12` SHALL быть перенесены как
top-level `fun` с C-именами в camelCase: `encodingJapaneseInit`,
`encodingJapaneseToUtf8`, `encodingJapaneseFromUtf8`,
`encodingJapaneseSjisToImageId`. Статические компараторы `compare_utf8`,
`compare_codepage`, `compare_image` SHALL быть перенесены как `private fun`.

#### Scenario: Полный набор функций

- **WHEN** прочитаны публичные функции `core/EncodingJapanese.kt`
- **THEN** присутствуют все 4 функции C-модуля с сигнатурами, совпадающими с
  `encoding_japanese.h:6–12` (параметры и возвращаемые типы по
  `type-mapping.md`)

#### Scenario: Инициализация обратной таблицы

- **WHEN** вызвана `encodingJapaneseInit()`
- **THEN** обратная таблица `utf8ToCodepage` заполнена копией прямой таблицы и
  отсортирована по байтам UTF-8 (компаратор `compareUtf8`: нулевые байты
  пропускаются при сравнении) — как в C (`encoding_japanese.c:7366–7379`)

#### Scenario: Конвертация до UTF-8

- **WHEN** вызвана `encodingJapaneseToUtf8` на входе Shift-JIS
- **THEN** байты < 0x80 копируются построчно; байты 0xa0–0xdf — однобайтные
  катаканы (ключ `input[0] << 8`); остальные — двухбайтные (ключ
  `input[0] << 8 | input[1]`); найденная запись дописывает до 3 байт UTF-8 до
  нулевого; запись не найдена — символ пропускается; результат завершается
  нулём (как в C `encoding_japanese.c:7381–7406`)

#### Scenario: Конвертация из UTF-8

- **WHEN** вызвана `encodingJapaneseFromUtf8` на входе UTF-8
- **THEN** байты < 0x80 копируются построчно; многобайтовые ищутся в обратной
  таблице по 3 байтам UTF-8; при нахождении пишутся 1–2 байта CP-932 (вход
  сдвигается на 2 или 3 байта по `utf8[2]`); при отсутствии — `?` и сдвиг на
  длину символа через `encodingGetUtf8CharacterBytes`; если обратная таблица
  не инициализирована — пустая строка (как в C `encoding_japanese.c:7408–
  7448`)

#### Scenario: Маппинг в image-id

- **WHEN** вызвана `encodingJapaneseSjisToImageId(first, second)`
- **THEN** `first < 0x80` → -1; катаканы 0xa0–0xdf → `HALF_WIDTH_START +
  first - 0xa1`; блок 0x81 (second 0x40–0x9f) → таблица
  `image_id_punctuation_81`; частые блоки (first ≤ 0x98, индекс блока ≥ 0) →
  `FULL_WIDTH_START + blockIndex * 188 + charIndex`; иначе — бинарный поиск в
  `image_entries`; не найдено → -1 (как в C `encoding_japanese.c:7470–7496`)

### Requirement: Зависимость `encodingGetUtf8CharacterBytes` — заглушка

`encoding_japanese_from_utf8` обращается к `encoding_get_utf8_character_bytes`
(`encoding.h:78`, реализация `encoding.c:1022–1036`) — в Kotlin-реализации
отсутствует. SHALL быть добавлена заглушка `encodingGetUtf8CharacterBytes` в
существующий `core/Encoding.kt` (один C-модуль — один файл), с KDoc-пометкой
**заглушка**, ссылкой на `core/encoding.c` и описанием последствий.
`log_error` → `logError` уже есть в `core/Log.kt`; `core/image.h` — unused
include, не переносится.

#### Scenario: Заглушка добавлена

- **WHEN** прочитан `core/Encoding.kt` после обработки модуля
- **THEN** содержит `encodingGetUtf8CharacterBytes(input: Int): Int` с KDoc-
  пометкой **заглушка** и ссылкой на `core/encoding.c:1022–1036`;
  существующая `encodingToUtf8` не изменена

#### Scenario: Последствия заглушки

- **WHEN** `encodingJapaneseFromUtf8` встречает неизвестный многобайтовый
  символ и вызывает `encodingGetUtf8CharacterBytes`
- **THEN** сдвиг входа определяется заглушкой (значение, возвращаемое C в
  нетронутом состоянии); поведение зафиксировано в KDoc заглушки

### Requirement: Документация модуля

KDoc SHALL быть на русском (правило задачи 7 из
`.agents/tasks/core_encoding_japanese.md`): файла-заголовка (какому C-модулю
соответствует — `core/encoding_japanese.c` + `core/encoding_japanese.h`;
C-потребители — справочно), каждой функции, каждой структуры, каждой таблицы и
каждой статической переменной.

#### Scenario: KDoc модуля

- **WHEN** прочитан KDoc `core/EncodingJapanese.kt`
- **THEN** есть KDoc файла-заголовка со ссылкой на C-модуль; KDoc есть у всех
  4 публичных функций, обеих структур, всех таблиц и статических переменных

### Requirement: Маркер готовности `.done`

По завершении обработки модуля SHALL быть создан пустой файл
`original/src/core/encoding_japanese.done` — маркер обработки модуля;
единственная допустимая правка в оригинальных исходниках. Если маркер
существует до начала обработки — работа прерывается с сообщением (правило
задачи 3 из `.agents/tasks/core_encoding_japanese.md`).

#### Scenario: Маркер создан

- **WHEN** все задачи обработки выполнены и сборка зелёная
- **THEN** `original/src/core/encoding_japanese.done` существует, размер 0
  байт

#### Scenario: Маркер отсутствует до начала

- **WHEN** выполнена предварительная проверка и
  `original/src/core/encoding_japanese.done` уже существует
- **THEN** работа прервана, о модуле сообщено пользователю (модуль уже
  обработан)

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное новое изменение — файл `encoding_japanese.done`