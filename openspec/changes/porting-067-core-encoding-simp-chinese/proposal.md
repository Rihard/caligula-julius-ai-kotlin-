# Proposal

## Why

Продолжается перенос игры Julius с C на Kotlin модуль за модулем (задача
`.agents/tasks/core_encoding_simp_chinese.md`). Модуль
`core/encoding_simp_chinese` — упрощенная китайская кодировка (таблица GB
внутренних кодов ↔ UTF-8): таблица `codepage_to_utf8` на **2130 записей**
(`encoding_simp_chinese.c:15–2146` — 95% объёма файла, всего 2244 строк),
обратная таблица `utf8_to_codepage` (строится в `encoding_simp_chinese_init`
копией прямой таблицы, отсортированной по UTF-8) и 3 публичные функции:
`encoding_simp_chinese_init`, `encoding_simp_chinese_to_utf8`,
`encoding_simp_chinese_from_utf8` (`encoding_simp_chinese.h:6–10`).
Kotlin-файл `core/EncodingSimpChinese.kt` **отсутствует** (в `core/` есть
`Encoding.kt`, `EncodingJapanese.kt`, `EncodingKorean.kt` — но не
упрощенно-китайский) — срабатывает правило задачи 1 из
`.agents/tasks/core_encoding_simp_chinese.md`: полный перенос с нуля.
Зависимости: `core/encoding.h` → `encoding_get_utf8_character_bytes`
(используется в `encoding_simp_chinese_from_utf8:2239`) — в Kotlin **есть**
(заглушка `core/Encoding.kt:58`); `core/log.h` → `log_error`
(`encoding_simp_chinese.c:2175`) — в Kotlin **есть** (`core/Log.kt:40`,
`logError`); `core/image.h` → константа
`IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS` = 2130 (`image.h:10`,
используется в размере таблицы и во всех трёх функциях) — в Kotlin **нет**
(нужна константа-заглушка в существующем `core/Image.kt`). Маркер
`original/src/core/encoding_simp_chinese.done` отсутствует (`.done` в `core`
— `backtrace`, `buffer`, `calc`, `config`, `dir`, `direction`,
`encoding_japanese`, `encoding_korean`).

## What Changes

- Создать `src/main/kotlin/com/bsl90/exp/julius/core/EncodingSimpChinese.kt`
  — полный порт `encoding_simp_chinese.c` + `encoding_simp_chinese.h` в одном
  файле (правило задачи 5): структура `chinese_entry`, таблица (большая
  `codepage_to_utf8` — конвертация скриптом, правило замечания 5 задачи),
  статическая переменная, 2 компаратора и 3 публичные функции.
- Константа зависимости: добавить
  `IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS` в существующий `core/Image.kt`
  (пометить **заглушкой** со ссылкой на `core/image.h:10`). Единственный
  второй файл, который меняется в change.
- По завершении — маркер `original/src/core/encoding_simp_chinese.done` и
  переименование задачи в
  `.agents/tasks/core_encoding_simp_chinese_done.md`.

## Capabilities

### New Capabilities

- `porting-067-core-encoding-simp-chinese`: модуль encoding_simp_chinese —
  упрощенная китайская кодировка Julius: таблица внутренних кодов ↔ UTF-8
  (прямая и обратная), конвертация строк в обе стороны; порт
  `core/encoding_simp_chinese.c` + `core/encoding_simp_chinese.h` в
  `core/EncodingSimpChinese.kt`; имя capability по соглашению
  `porting-NNN-<модуль>` (следующий номер после
  `porting-066-core-encoding-korean`).

### Modified Capabilities

Нет — существующие требования не меняются: `core/Image.kt` только
дополняется новой константой-заглушкой
`IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS` (существующие поля/функции не
трогаются); C-исходники не правятся (кроме файла-маркера).

## Impact

- **Новый файл**: `src/main/kotlin/com/bsl90/exp/julius/core/
  EncodingSimpChinese.kt` — основной результат change (~2244 строки C → один
  Kotlin-файл; большая таблица конвертируется скриптом).
- **Существующий файл**: `src/main/kotlin/com/bsl90/exp/julius/core/
  Image.kt` — добавление
  `IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS` (заглушка). Единственный
  изменённый существующий Kotlin-файл.
- **Новый маркер**: `original/src/core/encoding_simp_chinese.done` (пустой) —
  единственная допустимая правка в `original/`.
- **Задача**: `.agents/tasks/core_encoding_simp_chinese.md` →
  `.agents/tasks/core_encoding_simp_chinese_done.md`.
- **C-потребители** (справочно, 1 файл: `core/encoding.c` — `init`/`to_utf8`/
  `from_utf8` в ветке `LANGUAGE_SIMPLIFIED_CHINESE`, строки 870, 927, 979) —
  не портируются в этом change.
- **Kotlin-потребители**: пока отсутствуют (модуль `core/encoding.c` ещё не
  перенесён — `Encoding.kt` заглушка).
- **Зависимости**: `core/encoding.h` → `encodingGetUtf8CharacterBytes` (есть,
  заглушка в `Encoding.kt`); `core/log.h` → `logError` (есть в `Log.kt`);
  `core/image.h` → `IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS` (заглушка в
  `Image.kt`).
- **Тесты**: не пишутся; вердикт — `mvn compile`.