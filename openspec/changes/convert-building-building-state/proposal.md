# Proposal

## Why

Третий модуль конвертации исходного кода игры Julius (C, папка `original/`) на Kotlin. Модуль состояния здания — `original/src/building/building_state.c` (325 строк) + `building_state.h` (2 публичные функции) — отвечает за побайтовую сериализацию/десериализацию структуры `building` в буфер (сохранение/загрузка игры) и должен жить в Kotlin-пакете `com.bsl90.exp.julius.building` как единый файл `BuildingState.kt`. Это самый «широкий» модуль конвертации: одна структура `building` содержит ~70 полей и union из 6 веток, и почти все они ещё не портированы в Kotlin — значит, задача в основном про заглушки данных, а не про логику.

## What Changes

- Перенести `building_state_save_to_buffer`, `building_state_load_from_buffer` и 4 статических хелпера (`is_industry_type`, `write_type_data`, `read_type_data`) из `original/src/building/building_state.c`/`.h` в `src/main/kotlin/com/bsl90/exp/julius/building/BuildingState.kt` (содержимое `.c` и `.h` — в одном Kotlin-файле), по методологии скилла `convert-c-to-kotlin`.
- Существующий `BuildingState.kt` (28 строк) — это **enum `building_state`** из `building/type.h` (UNUSED/IN_USE/…), а не сериализация. Новому модулю нужно новое имя файла (например, `BuildingStateSerialization.kt` или перенос логики в существующий файл рядом с enum — решение за design.md); enum остаётся нетронутым.
- Расширить `Building.kt` полями C-структуры `building`, используемые сериализацией (~70 полей: `factionId`, `unknownValue`, `houseIsMerged`, `houseSize`, `gridOffset`, `subtype.houseLevel`, `createdSequence`, `housesCovered`, …, `sentiment.houseHappiness`, `showOnProblemOverlay`), и расширить union `BuildingData` ветками `house`, `market`, `granary`, `entertainment` (ветки `dock`/`industry` уже есть) — с пометкой «заглушка» в KDoc там, где данные пока не заполняются.
- Расширить `Buffer.kt` (core) методами `writeU8/writeU16/writeI8/writeI16/writeI32/readU8/readU16/readI8/readI16/readI32/skip` — сейчас там только `writeI32`/`readI32`-заглушки; остальные методы — **заглушки** с zero-возвратом до переноса `core/buffer.c`.
- Добавить в `BuildingType.kt` константы `NATIVE_CROPS` (93), `SHIPYARD` (74), `WHARF` (76) и хелпер `buildingIsHouse(type)` (диапазон `HOUSE_VACANT_LOT..HOUSE_LUXURY_PALACE` = 10..29) — заглушки/дополнения по конвенции скилла.
- Хорошая KDoc-документация каждой функции, класса и переменной.
- Проверка компиляции (`mvn compile`) как единственная проверка корректности — тесты на этом этапе не пишутся.
- Маркер обработки: пустой файл `original/src/building/building_state.done` рядом с C-исходником.

## Capabilities

### New Capabilities

- `building-state-serialization`: побайтовая сериализация и десериализация состояния здания в буфер — фиксированный порядок полей common-части, ветвление union-данных по типу здания (house / market / granary / dock / industry / entertainment), padding-байты и skip-окна при чтении, сохранение странностей оригинала (union-алиасы `subtype.house_level` и `sentiment.house_happiness`).

### Modified Capabilities

<!-- Нет: в openspec/specs/ пока ни одной спеки (openspec list --specs пуст). -->

## Impact

- Код: новый Kotlin-файл сериализации в `src/main/kotlin/com/bsl90/exp/julius/building/` (существующий `BuildingState.kt` — enum — не трогается или расширяется по решению design), расширение `Building.kt`, `BuildingData.kt`, `BuildingType.kt`, `core/Buffer.kt` (заглушки полей/методов).
- Оригинальный код: только новый пустой файл-маркер `original/src/building/building_state.done` (единственное изменение в `original/`).
- Зависимости: нет новых; сборка Maven (`pom.xml`), Kotlin.
- Вызывающий C-код (ещё не портирован): `building/building.c` (`building_save_state` / `building_load_state` — цикл по `MAX_BUILDINGS = 2000`).
- Процесс: третий модуль конвертации после `animation` и `barracks` (эталонные примеры — changes `convert-building-animation`, `convert-building-barracks`).