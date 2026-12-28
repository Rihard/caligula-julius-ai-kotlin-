# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `building/list.c` (+ `list.h`) — временные списки зданий для
обработки по тику: малый список (`building_list_small_*`, `MAX_SMALL = 500`),
большой список (`building_list_large_*`, `MAX_LARGE = 2000`) и список горящих
зданий (`building_list_burning_*`, `MAX_BURNING = 500`), плюс сериализация
состояния всех трёх списков (`building_list_save_state` /
`building_list_load_state`). Kotlin-файл `List.kt` существует, но является
заглушкой частичного переноса: перенесён только большой список (он нужен
`building/house_population.c`); малый список, список горящих и сериализация
не перенесены. Маркера `list.done` в `original/src/building/` нет.

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/building/List.kt`
  (сейчас заглушка частичного переноса): полный порт `list.c` + `list.h` в
  одном файле — 14 публичных функций (`buildingListSmallClear`,
  `buildingListSmallAdd`, `buildingListSmallSize`, `buildingListSmallItems`,
  `buildingListLargeClear`, `buildingListLargeAdd`, `buildingListLargeSize`,
  `buildingListLargeItems`, `buildingListBurningClear`, `buildingListBurningAdd`,
  `buildingListBurningSize`, `buildingListBurningItems`,
  `buildingListSaveState`, `buildingListLoadState`), константы `MAX_SMALL` /
  `MAX_LARGE` / `MAX_BURNING` и состояние трёх списков — с KDoc-документацией
  каждой функции и константы. Сигнатуры четырёх функций большого списка
  сохраняются (их зовёт `HousePopulation.kt`).
- Зависимости: сериализация использует `buffer_write_i16` / `buffer_read_i16` /
  `buffer_write_i32` / `buffer_read_i32` — все четыре метода уже существуют в
  `core/Buffer.kt` (заглушки до порта `core/buffer.c`). Новых заглушек
  изменение не требует; группа «зависимости» — проверочная.
- Маркер `original/src/building/list.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `building-list`: поведение модуля временных списков зданий для обработки по
  тику — три независимых списка id зданий (малый, большой, горящих) с
  операциями очистки, добавления (с разной политикой переполнения), чтения
  размера и записей, а также сохранение/загрузка состояния всех трёх списков
  через буферы.

### Modified Capabilities

Нет. `buildingListLarge*` меняют только реализацию (из заглушки частичного
переноса в полный порт) — публичные сигнатуры и поведение не меняются,
`HousePopulation.kt` не затрагивается. `core/Buffer.kt` не меняется (методы
уже есть).

## Impact

- **Новые файлы:** `original/src/building/list.done`.
- **Изменяемые файлы:** `src/main/kotlin/com/bsl90/exp/julius/building/List.kt`
  (переписывается с заглушки частичного переноса).
- **Зависимости, уже доступные:** `Buffer.writeI16` / `Buffer.readI16` /
  `Buffer.writeI32` / `Buffer.readI32` (`core/Buffer.kt`, заглушки до порта
  `core/buffer.c`) — новых заглушек не требуется.
- **Вызывающий код:** `HousePopulation.kt` (`buildingListLargeClear` /
  `buildingListLargeAdd` / `buildingListLargeSize` / `buildingListLargeItems`
  — сигнатуры сохраняются, файл не меняется). C-вызывающие модули малого и
  горящего списков (`game/tick.c` и др.) ещё не портированы — Kotlin-вызывающих
  кода для новых функций пока нет.
- **Тесты:** не пишутся; критерий приёмки — успешная компиляция (`mvn compile`
  или эквивалент).
- **Ограничение:** оригинальный C-код не модифицируется, кроме создания
  `.done`-маркера.