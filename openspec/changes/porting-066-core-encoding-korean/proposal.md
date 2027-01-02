# Proposal

## Why

Продолжается перенос игры Julius с C на Kotlin модуль за модулем (задача
`.agents/tasks/core_encoding_korean.md`). Модуль `core/encoding_korean` —
корейская кодировка CP-949 (UHC): таблица `codepage_to_utf8` на **2350
записей** (`encoding_korean.c:15–2366` — 96% объёма файла, всего 2464 строк),
обратная таблица `utf8_to_codepage` (строится в `encoding_korean_init`
сортировкой по UTF-8) и 3 публичные функции: `encoding_korean_init`,
`encoding_korean_to_utf8`, `encoding_korean_from_utf8`
(`encoding_korean.h:6–10`). Kotlin-файл
`core/EncodingKorean.kt` **отсутствует** (в `core/` есть только `Encoding.kt`
— заглушка модуля `core/encoding.c`) — срабатывает правило задачи 1 из
`.agents/tasks/core_encoding_korean.md`: полный перенос с нуля. Зависимости:
`core/encoding.h` → `encoding_get_utf8_character_bytes` (`encoding.h:78`,
используется в `encoding_korean_from_utf8:2459`) — в Kotlin **есть** (заглушка
`core/Encoding.kt`, добавлена в `porting-065-core-encoding-japanese`);
`core/log.h` → `log_error` (`encoding_korean.c:2395`) — в Kotlin **есть**
(`core/Log.kt`, `logError`); `core/image.h` → константа
`IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS` = 2350 (`image.h:11`, используется в
размере таблицы и во всех трёх функциях) — в Kotlin **нет** (нужна константа в
существующем `core/Image.kt`). Маркер `original/src/core/encoding_korean.done`
отсутствует (`.done` в `core` — `backtrace`, `buffer`, `calc`, `config`, `dir`,
`direction`, `encoding_japanese`).

## What Changes

- Создать `src/main/kotlin/com/bsl90/exp/julius/core/EncodingKorean.kt` —
  полный порт `encoding_korean.c` + `encoding_korean.h` в одном файле
  (правило задачи 5): структура `korean_entry`, таблица (большая
  `codepage_to_utf8` — конвертация скриптом, правило замечания 5 задачи),
  статическая переменная, компараторы и 3 публичные функции.
- Константа зависимости: добавить `IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS` в
  существующий `core/Image.kt` (пометить **заглушкой** со ссылкой на
  `core/image.h:11`). Единственный второй файл, который меняется в change.
- По завершении — маркер `original/src/core/encoding_korean.done` и
  переименование задачи в `.agents/tasks/core_encoding_korean_done.md`.

## Capabilities

### New Capabilities

- `porting-066-core-encoding-korean`: модуль encoding_korean — корейская
  кодировка CP-949 (UHC) Julius: таблица CP-949 ↔ UTF-8 (прямая и обратная),
  конвертация строк в обе стороны; порт `core/encoding_korean.c` +
  `core/encoding_korean.h` в `core/EncodingKorean.kt`; имя capability по
  соглашению `porting-NNN-<модуль>` (следующий номер после
  `porting-065-core-encoding-japanese`).

### Modified Capabilities

Нет — существующие требования не меняются: `core/Image.kt` только
дополняется новой константой-заглушкой `IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS`
(существующие поля/функции не трогаются); C-исходники не правятся (кроме
файла-маркера).

## Impact

- **Новый файл**: `src/main/kotlin/com/bsl90/exp/julius/core/
  EncodingKorean.kt` — основной результат change (~2464 строки C → один
  Kotlin-файл; большая таблица конвертируется скриптом).
- **Существующий файл**: `src/main/kotlin/com/bsl90/exp/julius/core/
  Image.kt` — добавление `IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS` (заглушка).
  Единственный изменённый существующий Kotlin-файл.
- **Новый маркер**: `original/src/core/encoding_korean.done` (пустой) —
  единственная допустимая правка в `original/`.
- **Задача**: `.agents/tasks/core_encoding_korean.md` →
  `.agents/tasks/core_encoding_korean_done.md`.
- **C-потребители** (справочно, 1 файл: `core/encoding.c` — `init`/`to_utf8`/
  `from_utf8` в ветках `ENCODING_KOREAN`, строки 874, 923, 973) — не
  портируются в этом change. В отличие от японского модуля, `graphics/font.c`
  корейские функции не вызывает.
- **Kotlin-потребители**: пока отсутствуют (модуль `core/encoding.c` ещё не
  перенесён — `Encoding.kt` заглушка).
- **Зависимости**: `core/encoding.h` → `encodingGetUtf8CharacterBytes` (есть,
  заглушка в `Encoding.kt`); `core/log.h` → `logError` (есть в `Log.kt`);
  `core/image.h` → `IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS` (заглушка в
  `Image.kt`).
- **Тесты**: не пишутся; вердикт — `mvn compile`.