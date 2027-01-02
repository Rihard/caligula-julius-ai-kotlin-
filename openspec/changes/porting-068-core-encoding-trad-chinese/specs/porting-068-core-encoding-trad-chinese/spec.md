# Spec Delta

## Purpose

Модуль encoding_trad_chinese — традиционная китайская кодировка Julius:
таблица соответствия внутренних кодов Big5 ↔ UTF-8 (прямая и обратная),
таблица image_id ↔ codepage и конвертация строк в обе стороны. Порт
`core/encoding_trad_chinese.c` + `core/encoding_trad_chinese.h` в один
Kotlin-файл `core/EncodingTradChinese.kt` (правило задачи 1 из
`.agents/tasks/core_encoding_trad_chinese.md` — файл отсутствует, перенос с
нуля).

## ADDED Requirements

### Requirement: Файл модуля `core/EncodingTradChinese.kt` — полный порт

Весь модуль `core/encoding_trad_chinese.c` + `core/encoding_trad_chinese.h`
SHALL жить в одном Kotlin-файле
`src/main/kotlin/com/bsl90/exp/julius/core/EncodingTradChinese.kt` (правило
задачи 5 из `.agents/tasks/core_encoding_trad_chinese.md`): KDoc
файла-заголовка → структура → таблица → статическая переменная → структура →
таблица → компараторы → публичные функции. Других Kotlin-файлов модуля не
создаётся (замечание 4).

#### Scenario: Состав файла

- **WHEN** прочитан `core/EncodingTradChinese.kt` после обработки модуля
- **THEN** файл содержит KDoc файла-заголовка, структуры `TradChineseEntry` и
  `ImageEntry`, таблицу `codepageToUtf8`, статическую переменную
  `utf8ToCodepage`, таблицу `imageEntries`, компараторы и все 4 публичные
  функции C-модуля; других файлов модуля не создано

#### Scenario: Файл без заглушек

- **WHEN** прочитан `core/EncodingTradChinese.kt` после обработки модуля
- **THEN** ни одно объявление модуля не помечено **заглушкой** в KDoc — у всех
  реальное содержимое (полный порт)

### Requirement: Структуры модуля

Структура `chinese_entry` (`encoding_trad_chinese.c:10–13`: `internal:
uint16_t`, `utf8: uint8_t[3]`) SHALL быть перенесена как `data class
TradChineseEntry` с полями-`Int` (правило «`Int` везде», `type-mapping.md`);
поле `utf8` — `IntArray` из 3 элементов. Имя — с префиксом модуля, а не C-имя
в CamelCase: в пакете `core` уже есть top-level `ChineseEntry` модуля
`core/encoding_simp_chinese` (там C-структура тоже называется `chinese_entry`
— в Kotlin был бы redeclaration); C-имя структуры фиксируется в KDoc класса.
Структура `image_entry` (`encoding_trad_chinese.c:2208–2211`: `image_id:
uint16_t`, `codepage: uint16_t`) SHALL быть перенесена как `data class
ImageEntry` с полями-`Int`.

#### Scenario: Структуры перенесены

- **WHEN** прочитаны структуры `core/EncodingTradChinese.kt`
- **THEN** присутствуют `TradChineseEntry` с полями `internal` и `utf8` и
  `ImageEntry` с полями `imageId` и `codepage` — в соответствие с C-структурами
  `chinese_entry` и `image_entry`; KDoc каждого класса содержит C-имя
  структуры

### Requirement: Таблица `codepage_to_utf8` — полный перенос 2188 записей

Таблица `codepage_to_utf8` (`encoding_trad_chinese.c:15–2204`, 2188 записей
`{internal, utf8[3]}`, размер —
`IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS`) SHALL быть перенесена
полностью: все 2188 записей в порядке C-таблицы, без потерь и без
перестановок. Так как таблица занимает ~2189 строк C-кода (правило замечания
5 из `.agents/tasks/core_encoding_trad_chinese.md`), допускается конвертация
скриптом; результат MUST быть проверен на количество записей и совпадение с
C-таблицей.

#### Scenario: Количество записей

- **WHEN** посчитаны записи таблицы в `core/EncodingTradChinese.kt`
- **THEN** записей ровно 2188 — столько же, сколько в C-таблице
  `codepage_to_utf8`

#### Scenario: Совпадение с C-таблицей

- **WHEN** записи таблицы сверены с `encoding_trad_chinese.c:16–2203`
- **THEN** каждая запись совпадает по `internal` и всем трём байтам `utf8`,
  порядок записей сохранён

### Requirement: Статическая переменная `utf8_to_codepage`

Статическая переменная `utf8_to_codepage` (`encoding_trad_chinese.c:2206` —
массив, заполняется в `init`) SHALL быть перенесена как файловая `private
var` nullable (`Array<TradChineseEntry>? = null`); `encodingTradChineseInit`
заполняет её копией прямой таблицы, отсортированной по байтам UTF-8.

#### Scenario: Статическая переменная перенесена

- **WHEN** прочитана статическая переменная `core/EncodingTradChinese.kt`
- **THEN** `utf8ToCodepage` — `private var` nullable, заполняется в
  `encodingTradChineseInit()`

### Requirement: Таблица `image_entries` — полный перенос

Таблица `image_entries` (`encoding_trad_chinese.c:2214–2236` — 21 запись
`{image_id, codepage}` + терминатор `{0, 0}`; только символы, реально
используемые в языковых файлах) SHALL быть перенесена полностью: все 22
записи в порядке C-таблицы, включая терминатор.

#### Scenario: Таблица перенесена

- **WHEN** прочитана таблица `imageEntries` в `core/EncodingTradChinese.kt`
- **THEN** содержит 22 записи (21 пару `image_id`/`codepage` + терминатор
  `{0, 0}`) в порядке C-таблицы; KDoc содержит C-имя таблицы и примечание из
  C-комментария (только символы, используемые в языковых файлах)

### Requirement: Публичные функции модуля

4 публичные функции `encoding_trad_chinese.h:6–12` SHALL быть перенесены как
top-level `fun` с C-именами в camelCase: `encodingTradChineseInit`,
`encodingTradChineseToUtf8`, `encodingTradChineseFromUtf8`,
`encodingTradChineseBig5ToImageId`. Статические компараторы `compare_utf8`,
`compare_internal` SHALL быть перенесены как `private fun`.

#### Scenario: Полный набор функций

- **WHEN** прочитаны публичные функции `core/EncodingTradChinese.kt`
- **THEN** присутствуют все 4 функции C-модуля с сигнатурами, совпадающими с
  `encoding_trad_chinese.h:6–12` (параметры и возвращаемые типы по
  `type-mapping.md`)

#### Scenario: Инициализация обратной таблицы

- **WHEN** вызвана `encodingTradChineseInit()`
- **THEN** обратная таблица `utf8ToCodepage` заполнена копией прямой таблицы
  и отсортирована по байтам UTF-8 (компаратор `compareUtf8`) — как в C
  (`encoding_trad_chinese.c:2258–2273`)

#### Scenario: Компаратор `compareUtf8` пропускает нулевые байты

- **WHEN** прочитан компаратор `compareUtf8`
- **THEN** при сравнении байтов UTF-8 байты, равные нулю, пропускаются
  (`va[i] == vb[i] || va[i] == 0 || vb[i] == 0` → следующий байт) — как в C
  (`encoding_trad_chinese.c:2238–2249`); в отличие от модуля
  `encoding_simp_chinese`, где нули не пропускаются

#### Scenario: Конвертация до UTF-8

- **WHEN** вызвана `encodingTradChineseToUtf8` на входе с внутренними кодами
  Big5
- **THEN** байты < 0x80 копируются построчно; остальные — двухбайтные (ключ
  `input[1] << 8 | input[0]` — младший байт кода первым); bsearch по
  `internal` в прямой таблице; длина UTF-8-последовательности — переменная:
  3 байта, если `utf8[2] != 0`, иначе 2 байта (запись до нуля, если влезает);
  не найдена — символ пропускается; вход сдвигается на 2 байта; результат
  завершается нулём (как в C `encoding_trad_chinese.c:2275–2300`)

#### Scenario: Конвертация из UTF-8

- **WHEN** вызвана `encodingTradChineseFromUtf8` на входе UTF-8
- **THEN** байты < 0x80 копируются построчно; многобайтовые (китайские
  символы из таблицы могут быть 2 или 3 байта в UTF-8) ищутся в обратной
  таблице по 3 байтам UTF-8; при нахождении пишутся 2 байта внутреннего кода
  (младший байт `internal & 0xff` первым, затем старший `(internal >> 8) &
  0xff`), вход сдвигается на 3, если `utf8[2] != 0`, иначе на 2; при
  отсутствии — `?` и сдвиг на длину символа через
  `encodingGetUtf8CharacterBytes`; если обратная таблица не инициализирована
  — пустая строка (как в C `encoding_trad_chinese.c:2302–2334`)

#### Scenario: Поиск image_id по Big5-коду

- **WHEN** вызвана `encodingTradChineseBig5ToImageId(big5)`
- **THEN** выполняется линейный поиск по таблице `imageEntries` до
  терминатора; при совпадении `codepage` возвращается `imageId`; при
  отсутствии — `-1` (как в C `encoding_trad_chinese.c:2336–2344`)

### Requirement: Зависимость `IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS` — константа-заглушка

Таблица и все четыре функции обращаются к константе
`IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS` (`core/image.h:9` = 2188) — в
Kotlin-реализации отсутствует. SHALL быть добавлена константа
`IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS = 2188` в существующий
`core/Image.kt` (один C-модуль — один файл), с KDoc-пометкой **заглушка**,
ссылкой на `core/image.h:9` и описанием последствий.

#### Scenario: Константа добавлена

- **WHEN** прочитан `core/Image.kt` после обработки модуля
- **THEN** содержит
  `const val IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS = 2188` с
  KDoc-пометкой **заглушка** и ссылкой на `core/image.h:9`; существующие
  объявления `Image.kt` не изменены

#### Scenario: Последствия константы

- **WHEN** `encodingTradChineseInit`/`encodingTradChineseToUtf8`/
  `encodingTradChineseFromUtf8` используют размер таблицы
- **THEN** размер берётся из константы (2188 — значение C); поведение
  зафиксировано в KDoc константы

#### Scenario: Остальные зависимости уже удовлетворены

- **WHEN** проверены остальные includes `encoding_trad_chinese.c`
- **THEN** `encoding_get_utf8_character_bytes` → `encodingGetUtf8CharacterBytes`
  есть в `core/Encoding.kt` (заглушка) и `log_error` → `logError` есть в
  `core/Log.kt` — новых заглушек для них не требуется

### Requirement: Документация модуля

KDoc SHALL быть на русском (правило задачи 7 из
`.agents/tasks/core_encoding_trad_chinese.md`): файла-заголовка (какому
C-модулю соответствует — `core/encoding_trad_chinese.c` +
`core/encoding_trad_chinese.h`; C-потребители — справочно), каждой функции,
структуры, таблицы и статической переменной.

#### Scenario: KDoc модуля

- **WHEN** прочитан KDoc `core/EncodingTradChinese.kt`
- **THEN** есть KDoc файла-заголовка со ссылкой на C-модуль; KDoc есть у всех
  4 публичных функций, обеих структур, обеих таблиц и статической переменной

### Requirement: Маркер готовности `.done`

По завершении обработки модуля SHALL быть создан пустой файл
`original/src/core/encoding_trad_chinese.done` — маркер обработки модуля;
единственная допустимая правка в оригинальных исходниках. Если маркер
существует до начала обработки — работа прерывается с сообщением (правило
задачи 3 из `.agents/tasks/core_encoding_trad_chinese.md`).

#### Scenario: Маркер создан

- **WHEN** все задачи обработки выполнены и сборка зелёная
- **THEN** `original/src/core/encoding_trad_chinese.done` существует, размер
  0 байт

#### Scenario: Маркер отсутствует до начала

- **WHEN** выполнена предварительная проверка и
  `original/src/core/encoding_trad_chinese.done` уже существует
- **THEN** работа прервана, о модуле сообщено пользователю (модуль уже
  обработан)

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное новое изменение — файл `encoding_trad_chinese.done`