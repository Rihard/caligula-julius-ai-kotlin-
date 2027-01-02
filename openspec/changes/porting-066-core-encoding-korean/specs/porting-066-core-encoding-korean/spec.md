# Spec Delta

## Purpose

Модуль encoding_korean — корейская кодировка CP-949 (UHC) Julius: таблица
соответствия CP-949 ↔ UTF-8 (прямая и обратная) и конвертация строк в обе
стороны. Порт `core/encoding_korean.c` + `core/encoding_korean.h` в один
Kotlin-файл `core/EncodingKorean.kt` (правило задачи 1 из
`.agents/tasks/core_encoding_korean.md` — файл отсутствует, перенос с нуля).

## ADDED Requirements

### Requirement: Файл модуля `core/EncodingKorean.kt` — полный порт

Весь модуль `core/encoding_korean.c` + `core/encoding_korean.h` SHALL жить
в одном Kotlin-файле `src/main/kotlin/com/bsl90/exp/julius/core/
EncodingKorean.kt` (правило задачи 5 из
`.agents/tasks/core_encoding_korean.md`): KDoc файла-заголовка → структура →
таблица → статическая переменная → компараторы → публичные функции. Других
Kotlin-файлов модуля не создаётся (замечание 4).

#### Scenario: Состав файла

- **WHEN** прочитан `core/EncodingKorean.kt` после обработки модуля
- **THEN** файл содержит KDoc файла-заголовка, структуру `KoreanEntry`,
  таблицу `codepageToUtf8`, статическую переменную `utf8ToCodepage`,
  компараторы и все 3 публичные функции C-модуля; других файлов модуля не
  создано

#### Scenario: Файл без заглушек

- **WHEN** прочитан `core/EncodingKorean.kt` после обработки модуля
- **THEN** ни одно объявление модуля не помечено **заглушкой** в KDoc — у всех
  реальное содержимое (полный порт)

### Requirement: Структура модуля

Структура `korean_entry` (`encoding_korean.c:10–13`: `cp949: uint16_t`,
`utf8: uint8_t[3]`) SHALL быть перенесена как `data class KoreanEntry` с
C-именем в CamelCase и полями-`Int` (правило «`Int` везде»,
`type-mapping.md`); поле `utf8` — `IntArray` из 3 элементов.

#### Scenario: Структура перенесена

- **WHEN** прочитана структура `core/EncodingKorean.kt`
- **THEN** присутствует `KoreanEntry` с полями `cp949` и `utf8` — в
  соответствие с C-структурой `korean_entry`; KDoc класса содержит C-имя
  структуры

### Requirement: Таблица `codepage_to_utf8` — полный перенос 2350 записей

Таблица `codepage_to_utf8` (`encoding_korean.c:15–2366`, 2350 записей
`{cp949, utf8[3]}`, размер — `IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS`) SHALL
быть перенесена полностью: все 2350 записей в порядке C-таблицы, без потерь и
без перестановок. Так как таблица занимает ~2352 строки C-кода (правило
замечания 5 из `.agents/tasks/core_encoding_korean.md`), допускается
конвертация скриптом; результат MUST быть проверен на количество записей и
совпадение с C-таблицей.

#### Scenario: Количество записей

- **WHEN** посчитаны записи таблицы в `core/EncodingKorean.kt`
- **THEN** записей ровно 2350 — столько же, сколько в C-таблице
  `codepage_to_utf8`

#### Scenario: Совпадение с C-таблицей

- **WHEN** записи таблицы сверены с `encoding_korean.c:16–2365`
- **THEN** каждая запись совпадает по `cp949` и всем трём байтам `utf8`,
  порядок записей сохранён

### Requirement: Статическая переменная `utf8_to_codepage`

Статическая переменная `utf8_to_codepage` (`encoding_korean.c:2368` — массив,
заполняется в `init`) SHALL быть перенесена как файловая `private var`
nullable (`Array<KoreanEntry>? = null`); `encodingKoreanInit` заполняет её
копией прямой таблицы, отсортированной по байтам UTF-8.

#### Scenario: Статическая переменная перенесена

- **WHEN** прочитана статическая переменная `core/EncodingKorean.kt`
- **THEN** `utf8ToCodepage` — `private var` nullable, заполняется в
  `encodingKoreanInit()`

### Requirement: Публичные функции модуля

3 публичные функции `encoding_korean.h:6–10` SHALL быть перенесены как
top-level `fun` с C-именами в camelCase: `encodingKoreanInit`,
`encodingKoreanToUtf8`, `encodingKoreanFromUtf8`. Статические компараторы
`compare_utf8`, `compare_codepage` SHALL быть перенесены как `private fun`.

#### Scenario: Полный набор функций

- **WHEN** прочитаны публичные функции `core/EncodingKorean.kt`
- **THEN** присутствуют все 3 функции C-модуля с сигнатурами, совпадающими с
  `encoding_korean.h:6–10` (параметры и возвращаемые типы по
  `type-mapping.md`)

#### Scenario: Инициализация обратной таблицы

- **WHEN** вызвана `encodingKoreanInit()`
- **THEN** обратная таблица `utf8ToCodepage` заполнена копией прямой таблицы
  и отсортирована по байтам UTF-8 (компаратор `compareUtf8`) — как в C
  (`encoding_korean.c:2390–2404`)

#### Scenario: Конвертация до UTF-8

- **WHEN** вызвана `encodingKoreanToUtf8` на входе CP-949
- **THEN** байты < 0x80 копируются построчно; остальные — двухбайтные (ключ
  `input[0] << 8 | input[1]`); bsearch по `cp949` в прямой таблице; найденная
  запись дописывает 3 байта UTF-8 (если влезает до нуля); не найдена — символ
  пропускается; вход сдвигается на 2 байта; результат завершается нулём (как в
  C `encoding_korean.c:2406–2430`)

#### Scenario: Конвертация из UTF-8

- **WHEN** вызвана `encodingKoreanFromUtf8` на входе UTF-8
- **THEN** байты < 0x80 копируются построчно; многобайтовые (корейские символы
  всегда 3 байта в UTF-8) ищутся в обратной таблице по 3 байтам UTF-8; при
  нахождении пишутся 2 байта CP-949 (старший и младший байты `cp949`), вход
  сдвигается на 3; при отсутствии — `?` и сдвиг на длину символа через
  `encodingGetUtf8CharacterBytes`; если обратная таблица не инициализирована —
  пустая строка (как в C `encoding_korean.c:2432–2464`)

### Requirement: Зависимость `IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS` — константа-заглушка

Таблица и все три функции обращаются к константе
`IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS` (`core/image.h:11` = 2350) — в
Kotlin-реализации отсутствует. SHALL быть добавлена константа
`IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS = 2350` в существующий `core/Image.kt`
(один C-модуль — один файл), с KDoc-пометкой **заглушка**, ссылкой на
`core/image.h:11` и описанием последствий.

#### Scenario: Константа добавлена

- **WHEN** прочитан `core/Image.kt` после обработки модуля
- **THEN** содержит `const val IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS = 2350`
  с KDoc-пометкой **заглушка** и ссылкой на `core/image.h:11`; существующие
  объявления `Image.kt` не изменены

#### Scenario: Последствия константы

- **WHEN** `encodingKoreanInit`/`encodingKoreanToUtf8`/
  `encodingKoreanFromUtf8` используют размер таблицы
- **THEN** размер берётся из константы (2350 — значение C); поведение
  зафиксировано в KDoc константы

#### Scenario: Остальные зависимости уже удовлетворены

- **WHEN** проверены остальные includes `encoding_korean.c`
- **THEN** `encoding_get_utf8_character_bytes` → `encodingGetUtf8CharacterBytes`
  есть в `core/Encoding.kt` (заглушка) и `log_error` → `logError` есть в
  `core/Log.kt` — новых заглушек для них не требуется

### Requirement: Документация модуля

KDoc SHALL быть на русском (правило задачи 7 из
`.agents/tasks/core_encoding_korean.md`): файла-заголовка (какому C-модулю
соответствует — `core/encoding_korean.c` + `core/encoding_korean.h`;
C-потребители — справочно), каждой функции, структуры, таблицы и статической
переменной.

#### Scenario: KDoc модуля

- **WHEN** прочитан KDoc `core/EncodingKorean.kt`
- **THEN** есть KDoc файла-заголовка со ссылкой на C-модуль; KDoc есть у всех
  3 публичных функций, структуры, таблицы и статической переменной

### Requirement: Маркер готовности `.done`

По завершении обработки модуля SHALL быть создан пустой файл
`original/src/core/encoding_korean.done` — маркер обработки модуля;
единственная допустимая правка в оригинальных исходниках. Если маркер
существует до начала обработки — работа прерывается с сообщением (правило
задачи 3 из `.agents/tasks/core_encoding_korean.md`).

#### Scenario: Маркер создан

- **WHEN** все задачи обработки выполнены и сборка зелёная
- **THEN** `original/src/core/encoding_korean.done` существует, размер 0
  байт

#### Scenario: Маркер отсутствует до начала

- **WHEN** выполнена предварительная проверка и
  `original/src/core/encoding_korean.done` уже существует
- **THEN** работа прервана, о модуле сообщено пользователю (модуль уже
  обработан)

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное новое изменение — файл `encoding_korean.done`