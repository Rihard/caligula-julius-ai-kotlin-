# Proposal

## Why

Продолжается перенос игры Julius с C на Kotlin модуль за модулем (задача
`.agents/tasks/core_encoding_japanese.md`). Модуль `core/encoding_japanese` —
японская кодировка Shift-JIS (CP-932): таблица `codepage_to_utf8` на **7253
записи** (`encoding_japanese.c:24–7278` — 97% объёма файла, всего 7496 строк),
обратная таблица `utf8_to_codepage` (строится в `encoding_japanese_init`
сортировкой по UTF-8), таблицы маппинга символов в image-id шрифта
(`image_id_block_indexes`, `image_id_punctuation_81`, `image_entries`) и 4
публичные функции: `encoding_japanese_init`, `encoding_japanese_to_utf8`,
`encoding_japanese_from_utf8`, `encoding_japanese_sjis_to_image_id`
(`encoding_japanese.h:6–12`). Kotlin-файл
`core/EncodingJapanese.kt` **отсутствует** (в `core/` есть только `Encoding.kt`
— заглушка модуля `core/encoding.c`) — срабатывает правило задачи 1 из
`.agents/tasks/core_encoding_japanese.md`: полный перенос с нуля. Зависимости:
`core/encoding.h` → `encoding_get_utf8_character_bytes` (`encoding.h:78`,
используется в `encoding_japanese_from_utf8:7443`) — в Kotlin **нет** (нужна
заглушка в существующем `core/Encoding.kt`); `core/log.h` → `log_error`
(`encoding_japanese.c:7371`) — в Kotlin **есть** (`core/Log.kt`, `logError`);
`core/image.h` — include **не используется** (единственное упоминание — include
на строке 4). Маркер `original/src/core/encoding_japanese.done` отсутствует
(`.done` в `core` — только `backtrace`, `buffer`, `calc`, `config`, `dir`,
`direction`).

## What Changes

- Создать `src/main/kotlin/com/bsl90/exp/julius/core/EncodingJapanese.kt` —
  полный порт `encoding_japanese.c` + `encoding_japanese.h` в одном файле
  (правило задачи 5): константы `HALF_WIDTH_START`/`NUM_HALF_WIDTH`/
  `FULL_WIDTH_START`, структуры `japanese_entry`/`japanese_image_entry`,
  таблицы (большая `codepage_to_utf8` — конвертация скриптом, правило замечания
  5 задачи), статические переменные, компараторы и 4 публичные функции.
- Заглушка зависимости: добавить `encodingGetUtf8CharacterBytes` в
  существующий `core/Encoding.kt` (пометить **заглушкой** со ссылкой на
  `core/encoding.c:1022–1036`; сигнатура по `encoding.h:78`). Единственный
  второй файл, который меняется в change.
- По завершении — маркер `original/src/core/encoding_japanese.done` и
  переименование задачи в `.agents/tasks/core_encoding_japanese_done.md`.

## Capabilities

### New Capabilities

- `porting-065-core-encoding-japanese`: модуль encoding_japanese — японская
  кодировка Shift-JIS (CP-932) Julius: таблица CP-932 ↔ UTF-8 (прямая и
  обратная), маппинг Shift-JIS в image-id шрифта, конвертация строк в обе
  стороны; порт `core/encoding_japanese.c` + `core/encoding_japanese.h` в
  `core/EncodingJapanese.kt`; имя capability по соглашению
  `porting-NNN-<модуль>` (следующий номер после `porting-064-core-direction`).

### Modified Capabilities

Нет — существующие требования не меняются: `core/Encoding.kt` только
дополняется новой функцией-заглушкой `encodingGetUtf8CharacterBytes`
(существующая `encodingToUtf8` не трогается); C-исходники не правятся (кроме
файла-маркера).

## Impact

- **Новый файл**: `src/main/kotlin/com/bsl90/exp/julius/core/
  EncodingJapanese.kt` — основной результат change (~7500 строк C → один
  Kotlin-файл; большая таблица конвертируется скриптом).
- **Существующий файл**: `src/main/kotlin/com/bsl90/exp/julius/core/
  Encoding.kt` — добавление `encodingGetUtf8CharacterBytes` (заглушка).
  Единственный изменённый существующий Kotlin-файл.
- **Новый маркер**: `original/src/core/encoding_japanese.done` (пустой) —
  единственная допустимая правка в `original/`.
- **Задача**: `.agents/tasks/core_encoding_japanese.md` →
  `.agents/tasks/core_encoding_japanese_done.md`.
- **C-потребители** (справочно, 2 файла: `core/encoding.c` — `init`/`to_utf8`/
  `from_utf8` в ветках `ENCODING_JAPANESE`, `graphics/font.c` —
  `sjis_to_image_id` в ветке `MULTIBYTE_JAPANESE`) — не портируются в этом
  change.
- **Kotlin-потребители**: пока отсутствуют (модуль `core/encoding.c` ещё не
  перенесён — `Encoding.kt` заглушка; `graphics/font.c` — впереди).
- **Зависимости**: `core/encoding.h` → `encoding_get_utf8_character_bytes`
  (заглушка в `Encoding.kt`); `core/log.h` → `logError` (есть в `Log.kt`);
  `core/image.h` — unused include (не переносится).
- **Тесты**: не пишутся; вердикт — `mvn compile`.