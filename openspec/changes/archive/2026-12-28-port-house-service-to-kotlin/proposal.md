# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на Kotlin.
Модуль `building/house_service.c` (+ `house_service.h`) — сервисный слой домов:
постепенный распад (decay) услуг дома (театр, амфитеатры, колизей, ипподром,
школа, библиотека, академия, парикмахерская, клиника, баня, госпиталь, храмы пяти
богов), распад покрытия сборщиков налогов и охваченных домов, а также расчёт
культурных агрегатов дома (entertainment, education, religion, health). Он
логическое продолжение перенесённых `building/house_evolution.c` и
`building/house_population.c`. Kotlin-файла `HouseService.kt` в проекте ещё нет,
маркера `house_service.done` тоже нет.

## What Changes

- Новый Kotlin-файл `src/main/kotlin/com/bsl90/exp/julius/building/HouseService.kt` —
  полный порт `house_service.c` + `house_service.h` в одном файле (4 публичные
  функции + 1 приватный хелпер `decay`), с KDoc-документацией каждой функции и
  переменной.
- Заглушка недостающей зависимости (по одному файлу на C-модуль, с явной пометкой
  «заглушка» в KDoc):
  - `city/Culture.kt` (новый файл) — `cityCultureCoverageAverageEntertainment()`;
    модуль `city/culture.c` в Kotlin не портирован вообще (файла `city/Culture.kt`
    нет). Заглушка возвращает 0 — значение coverage-структуры в нетронутом
    состоянии.
- Маркер `original/src/building/house_service.done` — пустой файл-маркер
  обработки (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `building-house-service`: поведение сервисного слоя домов — распад услуг дома
  (`house_service_decay_culture`), распад покрытия налоговых сборщиков
  (`house_service_decay_tax_collector`), распад охваченных домов
  (`house_service_decay_houses_covered`), расчёт культурных агрегатов дома
  (`house_service_calculate_culture_aggregates`: entertainment с бонусами
  зрелищ, education по школам/библиотекам/академии, число богов по храмам,
  здоровье по клиникам/госпиталю).

### Modified Capabilities

Нет. `building-house-evolution`, `building-house-population` и остальные
существующие спеки меняют только поведение своих модулей; заглушка
`city/Culture.kt` — новый файл-заглушка, не меняющий требований существующих
спецификаций.

## Impact

- **Новые файлы:** `src/main/kotlin/com/bsl90/exp/julius/building/HouseService.kt`,
  `src/main/kotlin/com/bsl90/exp/julius/city/Culture.kt`,
  `original/src/building/house_service.done`.
- **Изменяемые файлы:** нет (все зависимости уже реализованы, кроме
  `city/culture.c`).
- **Зависимости, уже доступные:** `buildingGet`, `MAX_BUILDINGS`,
  `BuildingState.IN_USE` / `UNUSED`, `BuildingType.TOWER`, поля `Building`
  (`houseSize`, `houseTaxCoverage`, `housesCovered`, `state`, `type`,
  `data.house`), поля `HouseData` (`theater`, `amphitheaterActor`,
  `amphitheaterGladiator`, `colosseumGladiator`, `colosseumLion`, `hippodrome`,
  `school`, `library`, `academy`, `barber`, `clinic`, `bathhouse`, `hospital`,
  `templeCeres`, `templeNeptune`, `templeMercury`, `templeMars`, `templeVenus`,
  `entertainment`, `education`, `numGods`, `health`).
- **Тесты:** не пишутся; критерий приёмки — успешная компиляция (`mvn compile`
  или эквивалент).
- **Ограничение:** оригинальный C-код не модифицируется, кроме создания `.done`-маркера.