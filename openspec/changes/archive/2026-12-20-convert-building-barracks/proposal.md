# Proposal

## Why

Начинается конвертация исходного кода игры Julius (C, папка `original/`) на Kotlin. Модуль казарм — `original/src/building/barracks.c` (181 строка) + `barracks.h` (9 функций) — должен жить в Kotlin-пакете `com.bsl90.exp.julius.building` как единый файл `Barracks.kt`. Kotlin-реализация уже существует и содержит полную реализацию (не заглушку), поэтому характер задачи — «сверить и верифицировать», а не «переписать с нуля».

## What Changes

- Верифицировать `src/main/kotlin/com/bsl90/exp/julius/building/Barracks.kt` против C-оригинала `original/src/building/barracks.c` + `barracks.h`: все 9 публичных функций и 2 статических хелпера должны быть перенесены семантически точно (порядок проверок, операнды сравнений, побочные эффекты, возвращаемые значения).
- Если `Barracks.kt` уже существует и помечен в KDoc как заглушка — переписать полной реализацией; если не помечен — сверить с C-оригиналом, что всё реализовано (текущее состояние: файл содержит полную реализацию — требуется верификация).
- Для ещё не портированных зависимостей (`buildingGet`, `buildingCountActive`, `buildingModelGetLaborers`, `cityBuildingsGetBarracks`, `cityMilitaryHasLegionaryLegions`, `cityResourceIsStockpiled`, `formationGet`, `formationCalculateFigures`, `figureCreate`, `mapGridHasRoadAccess`, `mapGridOffset`) — при необходимости создать/дополнить заглушки с явной пометкой «заглушка» в KDoc.
- Хорошая KDoc-документация каждой функции, класса и переменной.
- Проверка компиляции (`mvn compile`) как единственная проверка корректности — тесты на этом этапе не пишутся.
- Маркер обработки: пустой файл `original/src/building/barracks.done` рядом с C-исходником.

## Capabilities

### New Capabilities

- `building-barracks`: поведение казарм — выборка казармы для доставки оружия, добавление оружия в казарму, создание солдата для легиона (с маршрутизацией в военную академию или форт), создание наблюдателя для башни, управление счётчиком запросов наблюдателей, сохранение/загрузка состояния счётчика.

### Modified Capabilities

<!-- Нет: в openspec/specs/ пока ни одной спеки (openspec list --specs пуст). -->

## Impact

- Код: `src/main/kotlin/com/bsl90/exp/julius/building/Barracks.kt` (существующий — верификация/дополнение), возможно заглушки в `building/`, `city/`, `figure/`, `map/`, `core/`.
- Оригинальный код: только новый пустой файл-маркер `original/src/building/barracks.done` (единственное изменение в `original/`).
- Зависимости: нет новых; сборка Maven (`pom.xml`), Kotlin.
- Вызывающий C-код (ещё не портирован): `figuretype/cartpusher.c`, `window/building_info.c`, `building/figure.c`, `game/file_io.c`.
- Процесс: второй модуль конвертации после `animation` (эталонный пример — change `convert-building-animation`).