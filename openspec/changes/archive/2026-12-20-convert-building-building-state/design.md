# Design

## Context

Модуль `original/src/building/building_state.c` (325 строк) + `building_state.h` (2 публичные функции: `building_state_save_to_buffer`, `building_state_load_from_buffer`) — третий модуль конвертации C → Kotlin после `animation` и `barracks` (эталонные changes: `convert-building-animation`, `convert-building-barracks`). Методология переноса задана скиллом `convert-c-to-kotlin` (`.agents/skills/convert-c-to-kotlin/`): type-mapping, module-conventions, stubs-and-markers. Сборка — Maven (`pom.xml`), Kotlin JVM.

Ключевая особенность модуля — он «широкий», а не «глубокий»: почти вся логика это последовательность `buffer_write_*` / `buffer_read_*` полей структуры `building` (~70 полей common-части + union из 6 веток: house, market, granary, dock, industry, entertainment). Текущее состояние Kotlin-реализации:

- `BuildingState.kt` (28 строк) — **enum `building_state`** из `building/type.h` (UNUSED/IN_USE/UNDO/CREATED/RUBBLE/DELETED_BY_GAME/DELETED_BY_PLAYER). Это НЕ сериализация — конфликт имён с новым модулем.
- `Building.kt` — data-класс-заглушка с ~12 полями из ~70; union `BuildingData` покрывает только `dock` (1 поле) и `industry` (1 поле).
- `Buffer.kt` (core) — заглушка только с `writeI32`/`readI32`; нужны ещё `writeU8/U16/I8/I16`, `readU8/U16/I8/I16`, `skip`.
- `BuildingType.kt` — нет констант `NATIVE_CROPS` (93), `SHIPYARD` (74), `WHARF` (76) и хелпера `buildingIsHouse` (диапазон 10..29).

Вызывающий C-код (ещё не портирован): `building/building.c` — `building_save_state` / `building_load_state` в цикле по `MAX_BUILDINGS = 2000`.

## Goals / Non-Goals

**Goals:**
- Семантически точный перенос 2 публичных функций и 4 статических хелперов (`is_industry_type`, `write_type_data`, `read_type_data`) с побайтовой идентичностью порядка полей, ширин и padding/skip-окон.
- Расширение `Building`/`BuildingData`/`BuildingType`/`Buffer` заглушками ровно тем объёмом, который требует сериализация.
- Компилируемый проект + маркер `building_state.done`.

**Non-Goals:**
- Тесты (достаточно успешной компиляции — явное требование задачи).
- Реализация `core/buffer.c` (только методы-заглушки).
- Перенос вызывающего кода `building.c` (`building_save_state`/`building_load_state`).
- Изменения C-кода в `original/` (кроме пустого файла-маркера).
- Полное портирование enum `building_type` (только 3 недостающие константы + house-диапазон).

## Decisions

1. **Имя нового файла — `BuildingStateSerialization.kt`.** Существующий `BuildingState.kt` занят enum-ом `building_state` из `type.h` и трогается минимально (enum не переименовываем — он используется `Barracks.kt` и другими). Сериализация — отдельная ответственность, отдельный файл.
   - Альтернатива A: переименовать enum в `BuildingStateType.kt` и назвать новый файл `BuildingState.kt`. Отклонена: переименование enum-а затрагивает импорты в уже портированных модулях (animation, barracks) — лишний churn без выигрыша.
   - Альтернатива B: положить функции сериализации в существующий `BuildingState.kt` рядом с enum. Отклонена: смешение двух сущностей (enum + сериализация) в одном файле нарушает конвенцию «один C-модуль → один Kotlin-файл».
2. **Один Kotlin-файл.** `.c` и `.h` → один `BuildingStateSerialization.kt` (требование 5 задачи): `buildingStateSaveToBuffer` / `buildingStateLoadFromBuffer` — top-level fun в package `com.bsl90.exp.julius.building`; `isIndustryType`, `writeTypeData`, `readTypeData` — private top-level fun (аналог `static` в C).
   - Альтернатива: object-неймспейс. Отклонена: конвенция проекта — top-level функции (см. `Animation.kt`, `Barracks.kt`).
3. **Расширение `Building` полями-заглушками.** К `Building.kt` добавляются все remaining-поля common-части (`factionId`, `unknownValue`, `houseIsMerged`, `houseSize`, `gridOffset`, `subtypeHouseLevel` (или вложенный `Subtype`), `createdSequence`, `housesCovered`, `percentageHousesCovered`, `housePopulation`, `housePopulationRoom`, `distanceFromEntry`, `houseHighestPopulation`, `houseUnreachableTicks`, `roadAccessX/Y`, `figureId2`, `immigrantFigureId`, `figureId4`, `figureSpawnDelay`, `figureRoamDirection`, `prevPartBuildingId`, `nextPartBuildingId`, `hasWellAccess`, `laborCategory`, `outputResourceId`, `hasRoadAccess`, `houseCriminalActive`, `damageRisk`, `fireRisk`, `fireDuration`, `fireProof`, `houseFigureGenerationDelay`, `houseTaxCoverage`, `formationId`, `taxIncomeOrStorage`, `houseDaysWithoutFood`, `ruinHasPlague`, `desirability`, `isDeleted`, `isAdjacentToWater`, `storageId`, `sentimentHouseHappiness`, `showOnProblemOverlay`) с KDoc-пометкой «заглушка» (порт полей `building.h`, заполнение — при переносе соответствующих модулей). Union-алиасы (`subtype.house_level`, `sentiment.house_happiness`) Represent- как отдельные поля с комментарием в KDoc — в Kotlin нет union, а «какое поле union используем — неважно».
   - Альтернатива: вложенные data-классы `Subtype`/`Sentiment`. Отклонена на этом этапе: усложняет заглушку; допустимо при переносе `building.c`.
4. **Расширение `BuildingData` ветками house/market/granary/entertainment.** Nullable-поля по уже существующей конвенции (`dock`, `industry`). Поля — с defaults, KDoc «заглушка». `DockData`/`IndustryData` дополняются полями, которые читает сериализация (`queuedDockerId`, `orientation`, `dockerIds`, `tradeShipId`; `blessingDaysLeft`, `curseDaysLeft`, `hasRawMaterials`, `hasFish`, `orientation`, `fishingBoatId`) — иначе read-ветки не выразимы.
5. **`Buffer` — методы-заглушки.** Добавляются `writeU8/writeU16/writeI8/writeI16`, `readU8/readU16/readI8/readI16`, `skip` (все — заглушки: write — no-op с комментарием, read — return 0, skip — no-op) с KDoc-пометкой «Заглушка: реализация будет добавлена при переносе `core/buffer.c`». Существующие `writeI32`/`readI32` не трогаем.
   - Альтернатива: сразу реализовать буфер. Отклонена: это перенос модуля `core/buffer.c` — отдельная задача по правилу «не реализуй зависимый модуль заодно» (stubs-and-markers).
6. **`BuildingType`: +3 константы и `buildingIsHouse`.** `NATIVE_CROPS(93)`, `SHIPYARD(74)`, `WHARF(76)` + top-level `buildingIsHouse(type: BuildingType): Boolean` (или companion-fun) с диапазоном `value in 10..29` (HOUSE_VACANT_LOT..HOUSE_LUXURY_PALACE). house-константы диапазона в enum не добавляются — сравнение по числовому `value` достаточно (комментарий в KDoc).
7. **Сохранение странностей оригинала.** Переносятся как есть, с пометкой в KDoc:
   - `subtype.house_level` и `sentiment.house_happiness` — запись/чтение через union-алиас («which union field we use does not matter» — комментарий уже в C);
   - market-ветка: leading i16-нуль и 3×i16-нулей после demand-полей (padding/резерв формата сохранения);
   - granary-ветка: два i32-нуля в хвосте;
   - industry: `has_fish` читается/пишется после 12 нулевых байт, `blessing_days_left` — после 14;
   - entertainment-fallback: 26 нулевых байт в начале и 12 в хвосте;
   - `is_industry_type` проверяет `output_resource_id` как «не ноль», а не конкретный ресурс.
   - Альтернатива: «нормализовать» формат. Отклонена: побайтовая совместимость с сохранениями игры — sacred; формат фиксируется C-оригиналом.
8. **Верификация — `mvn compile`.** Единственный критерий приёмки (требование 6 задачи). Тесты отложены до отдельного прохода.

## Risks / Trade-offs

- [`Building.kt` — data-класс; добавление ~50 полей раздует конструктор] → все новые поля с default-значениями, порядок — по порядку в C-структуре; при переносе `building.c` возможно перехождение на обычный класс.
- [Заглушки `Buffer` (write — no-op, read — 0) делают save/load «пустыми»] → принятый trade-off этапа: проверяется только компиляция; реальная побайтовая корректность станет проверяемой после переноса `core/buffer.c`. Фиксируется в KDoc каждой заглушки.
- [Конфликт имён `BuildingState.kt` (enum) vs новый модуль] → новый файл `BuildingStateSerialization.kt`, enum не трогается.
- [Read-вети требуют мутабельности полей `BuildingData`] → существующие `DockData`/`IndustryData` уже `val`-поля; новым полям дать `var` (или пересмотреть существующие — минимально necessary).
- [Маркер `building_state.done` поставлен раньше времени] → ставится только после успешного `mvn compile` (последний шаг).

## Workflow follow-up

- После ревью: `openspec validate convert-building-building-state --strict`, затем архивация change (`openspec-archive-change`) — спека `building-state-serialization` уйдёт в `openspec/specs/`.