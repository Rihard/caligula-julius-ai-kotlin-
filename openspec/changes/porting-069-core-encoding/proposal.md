# Proposal

## Why

Продолжается перенос игры Julius с C на Kotlin модуль за модулем (задача
`.agents/tasks/core_encoding.md`). Модуль `core/encoding` — центральный модуль
кодировок: определяет кодировку по языку игры (`encoding_determine`), строит
прямые и обратные таблицы «внутренний код ↔ UTF-8» (включая декомпозицию для
macOS), конвертирует строки между внутренней кодировкой и UTF-8/UTF-16 и
возвращает размер UTF-8-символа. Состав: enum `encoding_type` (9 значений),
структуры `letter_code` и `from_utf8_lookup`, **пять** таблиц по 128 записей
(`HIGH_TO_UTF8_DEFAULT`, `_EASTERN`, `_CZECH`, `_CYRILLIC`, `_GREEK` —
`encoding.c:27–681`, ~60% объёма файла), статическая структура `data`
(состояние модуля), 11 static-хелперов и 10 публичных функций
(`encoding.h:29–92`). Kotlin-файл `core/Encoding.kt` **существует, но является
заглушкой** — KDoc файла прямо говорит «файл-заглушка модуля
`core/encoding.c`», внутри только две функции-заглушки (`encodingToUtf8`,
`encodingGetUtf8CharacterBytes`) — срабатывает правило задачи 2 из
`.agents/tasks/core_encoding.md`: заглушку переписать реальной реализацией.
Зависимости: `core/encoding_japanese.h`, `core/encoding_korean.h`,
`core/encoding_simp_chinese.h`, `core/encoding_trad_chinese.h` → в Kotlin
**есть** (все четыре подмодуля перенесены: `porting-065…068`);
`core/locale.h` → enum `language_type` (параметр `encoding_determine`) — в
Kotlin **нет** (`core/Locale.kt` отсутствует, задача `core_locale.md` ещё не
обработана) — нужна заглушка; `core/string.h` → include есть в C, но ни одна
string-функция в `encoding.c` не вызывается — заглушка не нужна. Маркер
`original/src/core/encoding.done` отсутствует (`.done` в `core` — `backtrace`,
`buffer`, `calc`, `config`, `dir`, `direction`, `encoding_japanese`,
`encoding_korean`, `encoding_simp_chinese`, `encoding_trad_chinese`).

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/core/Encoding.kt` — полный
  порт `encoding.c` + `encoding.h` в одном файле (правило задачи 5): KDoc
  файла-заголовка, `const val HIGH_CHAR_COUNT`, enum `EncodingType`, структуры
  `LetterCode` и `FromUtf8Lookup`, пять таблиц `HIGH_TO_UTF8_*` (большой
  массив — конвертация скриптом, правило замечания 5 задачи), статическая
  структура `data` → `private object`, 11 `private fun` хелперов и 10 публичных
  `fun`.
- Заглушка зависимости: создать `src/main/kotlin/com/bsl90/exp/julius/core/
  Locale.kt` с enum `LanguageType` (C `language_type` из `core/locale.h`) —
  пометить **заглушкой** (реальная реализация — `core/locale.c`, модуль ещё не
  перенесён). Единственный новый файл-зависимость.
- Правка вызова: `src/main/kotlin/com/bsl90/exp/julius/city/Message.kt:1143` —
  параметр `decompose` функции `encodingToUtf8` становится `Boolean` (C `int`
  только как условие), литерал `0` → `false`. Единственный изменённый
  существующий Kotlin-файл-потребитель.
- По завершении — маркер `original/src/core/encoding.done` и переименование
  задачи в `.agents/tasks/core_encoding_done.md`.

## Capabilities

### New Capabilities

- `porting-069-core-encoding`: модуль encoding — центральная кодировка Julius:
  определение кодировки по языку, таблицы «внутренний код ↔ UTF-8» (прямые для
  пяти письменностей + обратные, в том числе декомпозиция), конвертация строк
  внутренней кодировка ↔ UTF-8 ↔ UTF-16, проверка отображаемости символа и
  размер UTF-8-символа; порт `core/encoding.c` + `core/encoding.h` в
  `core/Encoding.kt` (перепись заглушки); имя capability по соглашению
  `porting-NNN-<модуль>` (следующий номер после
  `porting-068-core-encoding-trad-chinese`).

### Modified Capabilities

Нет — существующие требования не меняются: `core/Locale.kt` — новый файл
(заглушка enum), `core/Message.kt` — только правка литерала вызова
`encodingToUtf8` (`0` → `false`, реализационная деталь, не требование),
`core/Encoding.kt` — перепись заглушки; C-исходники не правятся (кроме
файла-маркера).

## Impact

- **Переписываемый файл**: `src/main/kotlin/com/bsl90/exp/julius/core/
  Encoding.kt` — основной результат change (1078 строк C + 94 строки `.h` →
  один Kotlin-файл; пять таблиц по 128 записей конвертируются скриптом).
- **Новый файл**: `src/main/kotlin/com/bsl90/exp/julius/core/Locale.kt` —
  enum `LanguageType` (заглушка зависимости).
- **Существующий файл**: `src/main/kotlin/com/bsl90/exp/julius/city/
  Message.kt` — правка вызова `encodingToUtf8` (параметр `decompose`: `0` →
  `false`). Единственный изменённый существующий Kotlin-файл-потребитель.
- **Новый маркер**: `original/src/core/encoding.done` (пустой) — единственная
  допустимая правка в `original/`.
- **Задача**: `.agents/tasks/core_encoding.md` →
  `.agents/tasks/core_encoding_done.md`.
- **C-потребители** (справочно, 12 файлов: `game/game.c` — `encoding_determine`
  / `encoding_get`; `window/file_dialog.c`, `game/file.c` — `encoding_to_utf8`
  / `encoding_system_uses_decomposed`; `input/keyboard.c` —
  `encoding_is_multibyte`; `input/keys.c` — `encoding_can_display`;
  `city/message.c`, `translation/translation.c`, `platform/julius.c`,
  `platform/vita/vita_keyboard.c`, `platform/switch/switch.c`,
  `window/config.c`, `window/cck_selection.c` — прочие вызовы) — не портируются
  в этом change.
- **Kotlin-потребители**: `city/Message.kt` (`encodingToUtf8` в `hasVideo`) и
  четыре подмодуля кодировок (`encodingGetUtf8CharacterBytes` в `fromUtf8`) —
  правки только в `Message.kt` (см. выше).
- **Зависимости**: `core/encoding_japanese.h` → `encodingJapaneseInit` /
  `ToUtf8` / `FromUtf8` (есть); `core/encoding_korean.h` → `encodingKoreanInit`
  / `ToUtf8` / `FromUtf8` (есть); `core/encoding_simp_chinese.h` →
  `encodingSimpChineseInit` / `ToUtf8` / `FromUtf8` (есть);
  `core/encoding_trad_chinese.h` → `encodingTradChineseInit` / `ToUtf8` /
  `FromUtf8` (есть); `core/locale.h` → `language_type` (заглушка в новом
  `Locale.kt`); `core/string.h` → не используется.
- **Тесты**: не пишутся; вердикт — `mvn compile`.