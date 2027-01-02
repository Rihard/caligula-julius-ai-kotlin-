# Spec Delta

## Purpose

Модуль buffer — побайтовая память чтения/записи для бинарных данных
(сейвы, игровые файлы): C-структура `buffer` с курсором `index`, флагом
переполнения `overflow` и набором little-endian read/write-функций
(целые 8/16/32 бита, raw-блоки, `skip`/`atEnd`). Перенос `core/buffer.c`
(+ `core/buffer.h`) в `core/Buffer.kt` как реальная реализация вместо
существующей заглушки.

## ADDED Requirements

### Requirement: Файл модуля `core/Buffer.kt` — полный порт

Весь модуль `core/buffer.c` + `core/buffer.h` SHALL жить в одном
Kotlin-файле `core/Buffer.kt`: KDoc файла-заголовка → класс `Buffer`
(поля `data`, `size`, `index`, `overflow`) со всеми членами C-модуля в
порядке `.c`: `init`, `reset`, `set`, приватный `checkSize`,
`writeU8/U16/U32`, `writeI8/I16/I32`, `writeRaw`, `readU8/U16/U32`,
`readI8/I16/I32`, `readRaw`, `skip`, `atEnd`. Файл существующий —
перепишивается (был заглушкой). Других файлов модуля не создаётся.

#### Scenario: Состав файла

- **WHEN** прочитан `core/Buffer.kt` после переноса
- **THEN** файл содержит KDoc файла-заголовка и класс `Buffer` с членами
  `init`, `reset`, `set`, `checkSize` (приватный), `writeU8`, `writeU16`,
  `writeU32`, `writeI8`, `writeI16`, `writeI32`, `writeRaw`, `readU8`,
  `readU16`, `readU32`, `readI8`, `readI16`, `readI32`, `readRaw`,
  `skip`, `atEnd`; других объявлений нет (C-модуль: структура `buffer` +
  20 функций, из них `check_size` — static); других файлов модуля не
  создаётся

#### Scenario: Файл без заглушек

- **WHEN** прочитан `core/Buffer.kt` после переноса
- **THEN** ни один член класса не помечен **заглушкой** в KDoc — у всех
  реальное тело (внешних зависимостей у модуля нет, новых заглушек change
  не добавляет); пометка «ЗАГЛУШКА» в KDoc файла-заголовка удалена

### Requirement: Состояние буфера и инициализация

Класс `Buffer` SHALL хранить состояние C-структуры `buffer`
(`buffer.h:14–19`): `data` — массив байт, `size` — размер данных,
`index` — число прочитанных/записанных байт, `overflow` — флаг попытки
выхода за конец. `init(data, size)` SHALL установить данные и размер,
`index = 0`, `overflow = 0` (`buffer.c:5–11`); `reset()` SHALL сбросить
`index = 0`, `overflow = 0` (`buffer.c:13–17`); `set(offset)` SHALL
установить `index = offset` без проверки границ (`buffer.c:19–22`).

#### Scenario: Инициализация

- **WHEN** вызван `init(data, size)` на новом буфере
- **THEN** `data` и `size` установлены, `index = 0`, `overflow = 0`

#### Scenario: Сброс и установка курсора

- **WHEN** вызван `reset()` после записи
- **THEN** `index = 0`, `overflow = 0`, данные сохранены
- **WHEN** вызван `set(offset)` при любом `offset`
- **THEN** `index = offset` — без проверки границ и без сброса `overflow`
  (как в C)

### Requirement: Проверка границ и флаг переполнения

Каждая операция чтения/записи фиксированной ширины (кроме `readRaw`)
SHALL проходить проверку `checkSize(size)` (`buffer.c:24–31`): если
`index + size > size`, SHALL установиться `overflow = 1` и операция
отклонена (запись — no-op, чтение — возвращает 0); иначе операция
выполняется. Приватный `checkSize` SHALL проверять именно поле `size`
буфера (дефект затенения из `type-mapping.md` устраняется этим портом).

#### Scenario: Запись впритык и с переполнением

- **WHEN** записаны `writeU16` при `index = size - 2`
- **THEN** оба байта записаны, `index = size`, `overflow = 0`
- **WHEN** повторена запись `writeU16` при том же состоянии
- **THEN** `index + 2 > size` — байты не записаны, `index` не сдвинут,
  `overflow = 1`

#### Scenario: Чтение при переполнении

- **WHEN** вызван `readU32` при остатке менее 4 байт
- **THEN** возвращено 0, `index` не сдвинут, `overflow = 1`
  (`buffer.c:111–122`)

### Requirement: Little-endian запись целых

Методы записи SHALL писать байты в little-endian порядке (младший байт
первым), как в C (`buffer.c:33–89`): `writeU8` — 1 байт; `writeU16`/
`writeI16` — 2 байта (`value & 0xff`, `(value >> 8) & 0xff`);
`writeU32`/`writeI32` — 4 байта (сдвиги 0/8/16/24). `writeI8/I16/I32`
SHALL писать те же байты, что и беззнаковые варианты (побайтовая
маска `& 0xff` — знаковое/беззнаковое различие в C существует только на
уровне типа, не в раскладке).

#### Scenario: Раскладка u16/i32

- **WHEN** записаны `writeU16(0x1234)` и `writeI32(-1)` в пустой буфер
- **THEN** байты: `0x34, 0x12` и `0xff, 0xff, 0xff, 0xff` соответственно
  (`buffer.c:40–46,73–81`)

### Requirement: Little-endian чтение целых

Методы чтения SHALL собирать значение из байтов в little-endian порядке
(`buffer.c:91–155`): `readU8`/`readI8` — 1 байт; `readU16`/`readI16` —
`b0 | (b1 << 8)`; `readU32`/`readI32` — `b0 | (b1 << 8) | (b2 << 16) |
(b3 << 24)`. При отклонённой `checkSize` — возвращают 0. Чтение
знаковых (`readI8/I16/I32`) SHALL возвращать значение как `Int` без
эмуляции сужения (правило проекта «`Int` везде», `type-mapping.md`).

#### Scenario: Чтение u32

- **WHEN** в буфере байты `0x01, 0x02, 0x03, 0x04` и вызван `readU32()`
- **THEN** возвращено `0x04030201`, `index` сдвинут на 4

#### Scenario: Чтение i8

- **WHEN** в буфере байт `0x80` и вызван `readI8()`
- **THEN** возвращено `Int`-значение байта (порт `(int8_t)`-промоушена C;
  расхождение со знаковым `Int` зафиксировано в KDoc по правилу
  «`Int` везде»)

### Requirement: Raw-блоки `writeRaw` и `readRaw`

`writeRaw(values, size)` SHALL записать `size` байт — по одному байту на
элемент `values` (`value & 0xff`) — через проверку `checkSize(size)`
(`buffer.c:83–89`). `readRaw(values, max)` SHALL прочитать
`min(остаток, max)` байт в `values` (по одному байту на элемент) и
вернуть количество прочитанного (`buffer.c:157–166`): без `checkSize` и
без установки `overflow` — как в C. Сигнатуры `IntArray` SHALL быть
сохранены (переосмысление C `void*` по вызывающему коду
`city/data.c:54,531`).

#### Scenario: Запись raw-блока

- **WHEN** вызван `writeRaw(values, size)` при остатке ≥ `size`
- **THEN** записаны `size` байт (младший байт каждого элемента),
  `index` сдвинут на `size`

#### Scenario: Чтение raw-блока у конца

- **WHEN** вызван `readRaw(values, max)` при остатке `r < max`
- **THEN** прочитаны `r` байт, возвращено `r`, `index` достиг конца;
  `overflow` не установлен (C `buffer_read_raw` не проверяет границы)

### Requirement: Пропуск и конец буфера

`skip(count)` SHALL увеличить `index` на `count` без проверки границ
(`buffer.c:168–171`). `atEnd()` SHALL вернуть `true` при
`index >= size` (`buffer.c:173–176`).

#### Scenario: Пропуск за конец

- **WHEN** вызван `skip(n)` при `index + n > size`
- **THEN** `index` увеличен на `n` без ошибки и без `overflow` (как в C)

#### Scenario: Конец буфера

- **WHEN** `index == size` или `index > size`
- **THEN** `atEnd()` возвращает `true`; иначе — `false`

### Requirement: Зависимости модуля

Модуль SHALL не иметь внешних Kotlin-зависимостей: includes `buffer.c` —
только `core/buffer.h`, `<string.h>` (`memcpy`) и `<stdint.h>`
(типы). `memcpy` переосмыслен побайтовой записью/чтением `ByteArray`.
Новых заглушек change не добавляет.

#### Scenario: Состав зависимостей

- **WHEN** сверены includes `buffer.c` с фактическими зависимостями
- **THEN** внешних Kotlin-сущностей нет; поиск по `src/main/kotlin` не
  даёт недостающих сущностей для раздела «Зависимости»

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления: файла-заголовка (каким
C-модулям соответствует, C-потребители) и каждого члена класса (C-имя,
ссылка на строки `buffer.c`/`buffer.h`, расхождения — переосмысление
`void*`, побайтовая маска знаковых значений, правило «`Int` везде»).

#### Scenario: KDoc членов класса

- **WHEN** прочитан KDoc `core/Buffer.kt`
- **THEN** первая строка KDoc каждого члена — суть с C-именем в скобках;
  у файла-заголовка — ссылки на `core/buffer.c` и `core/buffer.h`;
  у `writeRaw`/`readRaw` — переосмысление `void*` по вызывающему коду;
  у полей — KDoc как в C-структуре (`buffer.h:15–18`)

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/core/buffer.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках. Если маркер существует до
начала переноса — работа прерывается с сообщением (правило задачи 3 из
`.agents/tasks/core_buffer.md`).

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/core/buffer.done` существует, размер 0 байт

#### Scenario: Маркер отсутствует до начала

- **WHEN** выполнена предварительная проверка и `original/src/core/buffer.done`
  уже существует
- **THEN** работа прервана, о модуле сообщено пользователю (модуль уже
  обработан)

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное новое изменение — файл `buffer.done`