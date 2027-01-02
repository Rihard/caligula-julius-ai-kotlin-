# Proposal

## Why

Продолжается перенос игры Julius с C на Kotlin модуль за модулем (задача
`.agents/tasks/core_buffer.md`). Модуль `core/buffer` — память чтения/записи
для бинарных данных (сейвы, игровые файлы): C-структура `buffer` с курсором,
флагом переполнения и набором побайтовых read/write-функций. Kotlin-файл
`core/Buffer.kt` существует, но **является заглушкой** (KDoc: «реализованы
только методы, используемые портируемым кодом»): все 13 методов — no-op,
поэтому побайтовая совместимость сейва не достигается ни у одного
портированного модуля-сериализатора (`building/*`, `city/data`,
`city/message`, `city/culture`, `city/view`). Маркер
`original/src/core/buffer.done` отсутствует.

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/core/Buffer.kt` — полный
  порт `core/buffer.c` + `core/buffer.h` в одном файле: класс `Buffer`
  (поля `data`/`size`/`index`/`overflow`) с реальными реализациями всех
  функций C: `init`, `reset`, `set`, `writeU8/U16/U32`, `writeI8/I16/I32`,
  `writeRaw`, `readU8/U16/U32`, `readI8/I16/I32`, `readRaw`, `skip`,
  `atEnd` + приватный `checkSize` (порт статической функции `check_size`).
- Добавить отсутствующие в заглушке члены: `init`, `reset`, `set`,
  `writeU32`, `readU32`, `atEnd` (есть в C, но заглушка их не покрывала).
- Сохранить сигнатуры существующих методов (`writeRaw`/`readRaw` —
  `IntArray`), чтобы 10 Kotlin-файлов-потребителей не правились.
- Зависимости модуля — только `<stdint.h>` и `<string.h>` (`memcpy`):
  внешних Kotlin-зависимостей нет, новых заглушек не требуется.
- По завершении — маркер `original/src/core/buffer.done` и переименование
  задачи в `.agents/tasks/core_buffer_done.md`.

## Capabilities

### New Capabilities

- `porting-060-core-buffer`: модуль buffer — побайтовое чтение/запись
  бинарных данных (структура `buffer`, little-endian read/write целых,
  raw-блоки, курсор и флаг переполнения), перенос `core/buffer.c` (+
  `core/buffer.h`) в `core/Buffer.kt`; имя capability по соглашению
  `spec-naming` (следующий номер после `porting-059-core-backtrace`).

### Modified Capabilities

Нет — существующие требования не меняются: 10 Kotlin-файлов-потребителей
(`building/*`, `city/*`) используют `Buffer` как есть (сигнатуры методов
сохраняются), C-исходники не правятся (кроме файла-маркера).

## Impact

- **Переписываемый файл**: `src/main/kotlin/com/bsl90/exp/julius/core/Buffer.kt`
  (заглушка, 224 строки → полный порт ~330 строк C-пары; единственный
  файл Kotlin, который меняется).
- **Новый маркер**: `original/src/core/buffer.done` (пустой) — единственная
  допустимая правка в `original/`.
- **Задача**: `.agents/tasks/core_buffer.md` →
  `.agents/tasks/core_buffer_done.md`.
- **Kotlin-потребители** (справочно, не меняются): `building/BuildingState.kt`,
  `building/Building.kt`, `building/Count.kt`, `building/List.kt`,
  `building/Storage.kt`, `building/Barracks.kt`, `city/Data.kt`,
  `city/Message.kt`, `city/Culture.kt`, `city/View.kt` — после переноса их
  записи/чтения становятся реально работающими (дефект «Buffer — заглушка»,
  зафиксированный в их KDoc, устраняется).
- **C-потребители** (справочно, 13 файлов: `game/file_io.c`, `city/data.c`,
  `core/random.c`, `core/image.c`, `core/lang.c` и др.) — не портируются в
  этом change.
- **Известный дефект** (`type-mapping.md`: затенение `size` в `checkSize`) —
  устраняется реальной реализацией; правило «не исправляй мимоходом»
  выполняется, потому что исправление и есть этот перенос.
- **Тесты**: не пишутся; вердикт — `mvn compile`.