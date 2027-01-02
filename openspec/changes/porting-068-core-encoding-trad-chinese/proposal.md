# Proposal

## Why

Продолжается перенос игры Julius с C на Kotlin модуль за модулем (задача
`.agents/tasks/core_encoding_trad_chinese.md`). Модуль
`core/encoding_trad_chinese` — традиционная китайская кодировка (таблица Big5
внутренних кодов ↔ UTF-8): таблица `codepage_to_utf8` на **2188 записей**
(`encoding_trad_chinese.c:15–2204` — 95% объёма файла, всего 2344 строки),
обратная таблица `utf8_to_codepage` (строится в `encoding_trad_chinese_init`
копией прямой таблицы, отсортированной по UTF-8), таблица `image_entries`
(сопоставление image_id ↔ codepage для символов, реально используемых в
языковых файлах) и 4 публичные функции: `encoding_trad_chinese_init`,
`encoding_trad_chinese_to_utf8`, `encoding_trad_chinese_from_utf8`,
`encoding_trad_chinese_big5_to_image_id`
(`encoding_trad_chinese.h:6–12`). Kotlin-файл
`core/EncodingTradChinese.kt` **отсутствует** (в `core/` есть `Encoding.kt`,
`EncodingJapanese.kt`, `EncodingKorean.kt`, `EncodingSimpChinese.kt` — но не
традиционно-китайский) — срабатывает правило задачи 1 из
`.agents/tasks/core_encoding_trad_chinese.md`: полный перенос с нуля.
Зависимости: `core/encoding.h` → `encoding_get_utf8_character_bytes`
(используется в `encoding_trad_chinese_from_utf8:2329`) — в Kotlin **есть**
(заглушка `core/Encoding.kt:58`); `core/log.h` → `log_error`
(`encoding_trad_chinese.c:2264`) — в Kotlin **есть** (`core/Log.kt:40`,
`logError`); `core/image.h` → константа
`IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS` = 2188 (`image.h:9`,
используется в размере таблицы и во всех четырёх функциях) — в Kotlin **нет**
(нужна константа-заглушка в существующем `core/Image.kt`). Маркер
`original/src/core/encoding_trad_chinese.done` отсутствует (`.done` в `core`
— `backtrace`, `buffer`, `calc`, `config`, `dir`, `direction`,
`encoding_japanese`, `encoding_korean`, `encoding_simp_chinese`).

## What Changes

- Создать `src/main/kotlin/com/bsl90/exp/julius/core/EncodingTradChinese.kt`
  — полный порт `encoding_trad_chinese.c` + `encoding_trad_chinese.h` в одном
  файле (правило задачи 5): структура `chinese_entry`, таблица (большая
  `codepage_to_utf8` — конвертация скриптом, правило замечания 5 задачи),
  статическая переменная, структура `image_entry`, таблица `image_entries`,
  2 компаратора и 4 публичные функции.
- Константа зависимости: добавить
  `IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS` в существующий `core/Image.kt`
  (пометить **заглушкой** со ссылкой на `core/image.h:9`). Единственный
  второй файл, который меняется в change.
- По завершении — маркер `original/src/core/encoding_trad_chinese.done` и
  переименование задачи в
  `.agents/tasks/core_encoding_trad_chinese_done.md`.

## Capabilities

### New Capabilities

- `porting-068-core-encoding-trad-chinese`: модуль encoding_trad_chinese —
  традиционная китайская кодировка Julius: таблица внутренних кодов Big5 ↔
  UTF-8 (прямая и обратная), таблица image_id ↔ codepage, конвертация строк в
  обе стороны и поиск image_id по Big5-коду; порт
  `core/encoding_trad_chinese.c` + `core/encoding_trad_chinese.h` в
  `core/EncodingTradChinese.kt`; имя capability по соглашению
  `porting-NNN-<модуль>` (следующий номер после
  `porting-067-core-encoding-simp-chinese`).

### Modified Capabilities

Нет — существующие требования не меняются: `core/Image.kt` только
дополняется новой константой-заглушкой
`IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS` (существующие поля/функции не
трогаются); C-исходники не правятся (кроме файла-маркера).

## Impact

- **Новый файл**: `src/main/kotlin/com/bsl90/exp/julius/core/
  EncodingTradChinese.kt` — основной результат change (~2344 строки C → один
  Kotlin-файл; большая таблица конвертируется скриптом).
- **Существующий файл**: `src/main/kotlin/com/bsl90/exp/julius/core/
  Image.kt` — добавление
  `IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS` (заглушка). Единственный
  изменённый существующий Kotlin-файл.
- **Новый маркер**: `original/src/core/encoding_trad_chinese.done` (пустой) —
  единственная допустимая правка в `original/`.
- **Задача**: `.agents/tasks/core_encoding_trad_chinese.md` →
  `.agents/tasks/core_encoding_trad_chinese_done.md`.
- **C-потребители** (справочно, 2 файла: `core/encoding.c` — `init`/`to_utf8`/
  `from_utf8` в ветке `LANGUAGE_TRADITIONAL_CHINESE`, строки 866, 925, 976;
  `graphics/font.c` — `big5_to_image_id` в ветке традиционно-китайского
  шрифта, строка 561) — не портируются в этом change.
- **Kotlin-потребители**: пока отсутствуют (модуль `core/encoding.c` ещё не
  перенесён — `Encoding.kt` заглушка).
- **Зависимости**: `core/encoding.h` → `encodingGetUtf8CharacterBytes` (есть,
  заглушка в `Encoding.kt`); `core/log.h` → `logError` (есть в `Log.kt`);
  `core/image.h` → `IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS` (заглушка в
  `Image.kt`).
- **Тесты**: не пишутся; вердикт — `mvn compile`.