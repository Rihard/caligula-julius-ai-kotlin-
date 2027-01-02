# Spec Delta

## Purpose

Модуль encoding_simp_chinese — упрощенная китайская кодировка Julius:
таблица соответствия внутренних кодов ↔ UTF-8 (прямая и обратная) и
конвертация строк в обе стороны. Порт `core/encoding_simp_chinese.c` +
`core/encoding_simp_chinese.h` в один Kotlin-файл `core/EncodingSimpChinese.kt`
(правило задачи 1 из `.agents/tasks/core_encoding_simp_chinese.md` — файл
отсутствует, перенос с нуля).

## ADDED Requirements

### Requirement: Файл модуля `core/EncodingSimpChinese.kt` — полный порт

Весь модуль `core/encoding_simp_chinese.c` + `core/encoding_simp_chinese.h`
SHALL жить в одном Kotlin-файле
`src/main/kotlin/com/bsl90/exp/julius/core/EncodingSimpChinese.kt` (правило
задачи 5 из `.agents/tasks/core_encoding_simp_chinese.md`): KDoc
файла-заголовка → структура → таблица → статическая переменная → компараторы
→ публичные функции. Других Kotlin-файлов модуля не создаётся (замечание 4).

#### Scenario: Состав файла

- **WHEN** прочитан `core/EncodingSimpChinese.kt` после обработки модуля
- **THEN** файл содержит KDoc файла-заголовка, структуру `ChineseEntry`,
  таблицу `codepageToUtf8`, статическую переменную `utf8ToCodepage`,
  компараторы и все 3 публичные функции C-модуля; других файлов модуля не
  создано

#### Scenario: Файл без заглушек

- **WHEN** прочитан `core/EncodingSimpChinese.kt` после обработки модуля
- **THEN** ни одно объявление модуля не помечено **заглушкой** в KDoc — у всех
  реальное содержимое (полный порт)

### Requirement: Структура модуля

Структура `chinese_entry` (`encoding_simp_chinese.c:10–13`: `internal:
uint16_t`, `utf8: uint8_t[3]`) SHALL быть перенесена как `data class
ChineseEntry` с C-именем в CamelCase и полями-`Int` (правило «`Int` везде»,
`type-mapping.md`); поле `utf8` — `IntArray` из 3 элементов.

#### Scenario: Структура перенесена

- **WHEN** прочитана структура `core/EncodingSimpChinese.kt`
- **THEN** присутствует `ChineseEntry` с полями `internal` и `utf8` — в
  соответствие с C-структурой `chinese_entry`; KDoc класса содержит C-имя
  структуры

### Requirement: Таблица `codepage_to_utf8` — полный перенос 2130 записей

Таблица `codepage_to_utf8` (`encoding_simp_chinese.c:15–2146`, 2130 записей
`{internal, utf8[3]}`, размер —
`IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS`) SHALL быть перенесена
полностью: все 2130 записей в порядке C-таблицы, без потерь и без
перестановок. Так как таблица занимает ~2132 строки C-кода (правило
замечания 5 из `.agents/tasks/core_encoding_simp_chinese.md`), допускается
конвертация скриптом; результат MUST быть проверен на количество записей и
совпадение с C-таблицей.

#### Scenario: Количество записей

- **WHEN** посчитаны записи таблицы в `core/EncodingSimpChinese.kt`
- **THEN** записей ровно 2130 — столько же, сколько в C-таблице
  `codepage_to_utf8`

#### Scenario: Совпадение с C-таблицей

- **WHEN** записи таблицы сверены с `encoding_simp_chinese.c:16–2145`
- **THEN** каждая запись совпадает по `internal` и всем трём байтам `utf8`,
  порядок записей сохранён

### Requirement: Статическая переменная `utf8_to_codepage`

Статическая переменная `utf8_to_codepage` (`encoding_simp_chinese.c:2148` —
массив, заполняется в `init`) SHALL быть перенесена как файловая `private
var` nullable (`Array<ChineseEntry>? = null`); `encodingSimpChineseInit`
заполняет её копией прямой таблицы, отсортированной по байтам UTF-8.

#### Scenario: Статическая переменная перенесена

- **WHEN** прочитана статическая переменная `core/EncodingSimpChinese.kt`
- **THEN** `utf8ToCodepage` — `private var` nullable, заполняется в
  `encodingSimpChineseInit()`

### Requirement: Публичные функции модуля

3 публичные функции `encoding_simp_chinese.h:6–10` SHALL быть перенесены как
top-level `fun` с C-именами в camelCase: `encodingSimpChineseInit`,
`encodingSimpChineseToUtf8`, `encodingSimpChineseFromUtf8`. Статические
компараторы `compare_utf8`, `compare_internal` SHALL быть перенесены как
`private fun`.

#### Scenario: Полный набор функций

- **WHEN** прочитаны публичные функции `core/EncodingSimpChinese.kt`
- **THEN** присутствуют все 3 функции C-модуля с сигнатурами, совпадающими с
  `encoding_simp_chinese.h:6–10` (параметры и возвращаемые типы по
  `type-mapping.md`)

#### Scenario: Инициализация обратной таблицы

- **WHEN** вызвана `encodingSimpChineseInit()`
- **THEN** обратная таблица `utf8ToCodepage` заполнена копией прямой таблицы
  и отсортирована по байтам UTF-8 (компаратор `compareUtf8`) — как в C
  (`encoding_simp_chinese.c:2169–2184`)

#### Scenario: Конвертация до UTF-8

- **WHEN** вызвана `encodingSimpChineseToUtf8` на входе с внутренними кодами
- **THEN** байты < 0x80 копируются построчно; остальные — двухбайтные (ключ
  `input[1] << 8 | input[0]` — младший байт кода первым, в отличие от
  корейского модуля); bsearch по `internal` в прямой таблице; найденная
  запись дописывает 3 байта UTF-8 (если влезает до нуля); не найдена —
  символ пропускается; вход сдвигается на 2 байта; результат завершается
  нулём (как в C `encoding_simp_chinese.c:2186–2210`)

#### Scenario: Конвертация из UTF-8

- **WHEN** вызвана `encodingSimpChineseFromUtf8` на входе UTF-8
- **THEN** байты < 0x80 копируются построчно; многобайтовые (китайские
  символы из таблицы всегда 3 байта в UTF-8) ищутся в обратной таблице по 3
  байтам UTF-8; при нахождении пишутся 2 байта внутреннего кода (младший
  байт `internal & 0xff` первым, затем старший `(internal >> 8) & 0xff`),
  вход сдвигается на 3; при отсутствии — `?` и сдвиг на длину символа через
  `encodingGetUtf8CharacterBytes`; если обратная таблица не инициализирована
  — пустая строка (как в C `encoding_simp_chinese.c:2212–2244`)

### Requirement: Зависимость `IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS` — константа-заглушка

Таблица и все три функции обращаются к константе
`IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS` (`core/image.h:10` = 2130) — в
Kotlin-реализации отсутствует. SHALL быть добавлена константа
`IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS = 2130` в существующий
`core/Image.kt` (один C-модуль — один файл), с KDoc-пометкой **заглушка**,
ссылкой на `core/image.h:10` и описанием последствий.

#### Scenario: Константа добавлена

- **WHEN** прочитан `core/Image.kt` после обработки модуля
- **THEN** содержит
  `const val IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS = 2130` с
  KDoc-пометкой **заглушка** и ссылкой на `core/image.h:10`; существующие
  объявления `Image.kt` не изменены

#### Scenario: Последствия константы

- **WHEN** `encodingSimpChineseInit`/`encodingSimpChineseToUtf8`/
  `encodingSimpChineseFromUtf8` используют размер таблицы
- **THEN** размер берётся из константы (2130 — значение C); поведение
  зафиксировано в KDoc константы

#### Scenario: Остальные зависимости уже удовлетворены

- **WHEN** проверены остальные includes `encoding_simp_chinese.c`
- **THEN** `encoding_get_utf8_character_bytes` → `encodingGetUtf8CharacterBytes`
  есть в `core/Encoding.kt` (заглушка) и `log_error` → `logError` есть в
  `core/Log.kt` — новых заглушек для них не требуется

### Requirement: Документация модуля

KDoc SHALL быть на русском (правило задачи 7 из
`.agents/tasks/core_encoding_simp_chinese.md`): файла-заголовка (какому
C-модулю соответствует — `core/encoding_simp_chinese.c` +
`core/encoding_simp_chinese.h`; C-потребители — справочно), каждой функции,
структуры, таблицы и статической переменной.

#### Scenario: KDoc модуля

- **WHEN** прочитан KDoc `core/EncodingSimpChinese.kt`
- **THEN** есть KDoc файла-заголовка со ссылкой на C-модуль; KDoc есть у всех
  3 публичных функций, структуры, таблицы и статической переменной

### Requirement: Маркер готовности `.done`

По завершении обработки модуля SHALL быть создан пустой файл
`original/src/core/encoding_simp_chinese.done` — маркер обработки модуля;
единственная допустимая правка в оригинальных исходниках. Если маркер
существует до начала обработки — работа прерывается с сообщением (правило
задачи 3 из `.agents/tasks/core_encoding_simp_chinese.md`).

#### Scenario: Маркер создан

- **WHEN** все задачи обработки выполнены и сборка зелёная
- **THEN** `original/src/core/encoding_simp_chinese.done` существует, размер
  0 байт

#### Scenario: Маркер отсутствует до начала

- **WHEN** выполнена предварительная проверка и
  `original/src/core/encoding_simp_chinese.done` уже существует
- **THEN** работа прервана, о модуле сообщено пользователю (модуль уже
  обработан)

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное новое изменение — файл `encoding_simp_chinese.done`