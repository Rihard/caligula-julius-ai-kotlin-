# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на Kotlin.
Модуль `building/house_population.c` (+ `house_population.h`) — ядро населения домов:
добавление/удаление жителей, пересчёт свободных мест, создание иммигрантов и
эмигрантов, миграция, расселение перенаселённых домов. Он зависит от уже
портируемых модулей (`building`, `city/population`, `city/message`, `figuretype/migrant`)
и является логическим продолжением перенесённых `building/house_evolution.c` и
`building/count.c`. Kotlin-файла `HousePopulation.kt` в проекте ещё нет.

## What Changes

- Новый Kotlin-файл `src/main/kotlin/com/bsl90/exp/julius/building/HousePopulation.kt` —
  полный порт `house_population.c` + `house_population.h` в одном файле (7 публичных
  функций + 2 приватных), с KDoc-документацией каждой функции, класса и переменной.
- Заглушки недостающих зависимостей (по одной на файл, каждая с явной пометкой
  «заглушка» в KDoc):
  - `city/Population.kt` — 7 функций: `cityPopulationLastUsedHouseAdd`,
    `cityPopulationSetLastUsedHouseAdd`, `cityPopulationLastUsedHouseRemove`,
    `cityPopulationSetLastUsedHouseRemove`, `cityPopulationClearCapacity`,
    `cityPopulationAddCapacity`, `cityPopulationYearlyUpdate`;
  - `building/List.kt` (новый файл) — `buildingListLargeClear`,
    `buildingListLargeAdd`, `buildingListLargeSize`, `buildingListLargeItems`;
  - `city/Labor.kt` — `cityLaborCalculateWorkers`;
  - `city/Message.kt` — `cityMessageMarkPopulationShown` + константы
    `MESSAGE_POPULATION_500..MESSAGE_POPULATION_25000` (значения 2..10 из
    C-enum `message_type`);
  - `city/Migration.kt` (новый файл) — `cityMigrationUpdate`;
  - `figuretype/Migrant.kt` — `figureCreateImmigrant`, `figureCreateEmigrant`;
  - `building/Model.kt` — поле `maxPeople` в `ModelHouse` (сейчас отсутствует;
    KDoc файла уже обещает добавить его при переносе модуля model).
- Маркер `original/src/building/house_population.done` — пустой файл-маркер
  обработки (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `building-house-population`: поведение модуля населения домов — добавление
  жителей в дома города (рождаемость), удаление (рождаемость и запросы войск),
  пересчёт свободных мест (`house_population_room`, включая перенаселение и
  отсоединённые от Рима дома), создание иммигрантов/эмигрантов, годовой
  миграционный цикл с сообщениями о населении и расчёт работников, выселение
  перенаселённых домов.

### Modified Capabilities

Нет. `building-house-evolution`, `building-count` и остальные существующие спеки
меняют только поведение своих модулей; заглушки зависимостей не меняют требований
существующих спецификаций (добавление поля `maxPeople` в `ModelHouse` —
расширение структуры данных, не меняющее требований `building-house-evolution`).

## Impact

- **Новые файлы:** `src/main/kotlin/com/bsl90/exp/julius/building/HousePopulation.kt`,
  `src/main/kotlin/com/bsl90/exp/julius/building/List.kt`,
  `src/main/kotlin/com/bsl90/exp/julius/city/Migration.kt`,
  `original/src/building/house_population.done`.
- **Изменяемые файлы:** `city/Population.kt`, `city/Labor.kt`, `city/Message.kt`,
  `figuretype/Migrant.kt`, `building/Model.kt` (только добавление заглушек/полей).
- **Зависимости, уже доступные:** `buildingGet`, `MAX_BUILDINGS`, `BuildingState`,
  поля `Building` (`houseSize`, `housePopulation`, `housePopulationRoom`,
  `houseIsMerged`, `houseHighestPopulation`, `distanceFromEntry`,
  `immigrantFigureId`, `subtypeHouseLevel`), `ModelRegistry.modelGetHouse`,
  `cityMessagePost`, `cityPopulation()`, `figureCreateHomeless`, `figureGet`,
  `FIGURE_STATE_ALIVE`, `BuildingType` (уровни домов).
- **Тесты:** не пишутся; критерий приёмки — успешная компиляция (`./gradlew build`
  или эквивалент).
- **Ограничение:** оригинальный C-код не модифицируется, кроме создания `.done`-маркера.