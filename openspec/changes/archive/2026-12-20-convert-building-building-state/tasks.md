# Tasks

## 1. Подготовка и анализ

- [x] 1.1 Прочитать скилл `convert-c-to-kotlin` (SKILL.md + references: type-mapping, module-conventions, stubs-and-markers) и C-исходники `original/src/building/building_state.c` / `building_state.h`; проверить, что маркера `original/src/building/building_state.done` ещё нет (если есть — прервать и сообщить); убедиться, что существующий `BuildingState.kt` — это enum `building_state` из `type.h`, а не сериализация (проверка: KDoc файла ссылается на `building/type.h`, содержит enum UNUSED..DELETED_BY_PLAYER)

## 2. Заглушки зависимостей

- [x] 2.1 Расширить `core/Buffer.kt` методами `writeU8`, `writeU16`, `writeI8`, `writeI16`, `readU8`, `readU16`, `readI8`, `readI16`, `skip` — все как заглушки (write/skip — no-op с тело-комментарием, read — return 0) с KDoc-пометкой «Заглушка: реализация будет добавлена при переносе `core/buffer.c`»; существующие `writeI32`/`readI32` не трогать (проверка: каждый новый метод имеет KDoc со словом «заглушка» и именем C-файла)
- [x] 2.2 Расширить `BuildingType.kt` константами `SHIPYARD(74)`, `NATIVE_CROPS(93)`, `WHARF(76)` и добавить хелпер `buildingIsHouse(type)` (диапазон `value in 10..29` — HOUSE_VACANT_LOT..HOUSE_LUXURY_PALACE) с KDoc-пояснением, что house-константы диапазона в enum не добавлены (проверка: `buildingIsHouse(BuildingType.THEATER)` → false, хелпер компилируется)
- [x] 2.3 Расширить `Building.kt` всеми remaining-полями common-части C-структуры `building` (~50 полей: `factionId`, `unknownValue`, `houseIsMerged`, `houseSize`, `gridOffset`, `subtypeHouseLevel`, `createdSequence`, `housesCovered`, `percentageHousesCovered`, `housePopulation`, `housePopulationRoom`, `distanceFromEntry`, `houseHighestPopulation`, `houseUnreachableTicks`, `roadAccessX`, `roadAccessY`, `figureId2`, `immigrantFigureId`, `figureId4`, `figureSpawnDelay`, `figureRoamDirection`, `prevPartBuildingId`, `nextPartBuildingId`, `hasWellAccess`, `laborCategory`, `outputResourceId`, `hasRoadAccess`, `houseCriminalActive`, `damageRisk`, `fireRisk`, `fireDuration`, `fireProof`, `houseFigureGenerationDelay`, `houseTaxCoverage`, `formationId`, `taxIncomeOrStorage`, `houseDaysWithoutFood`, `ruinHasPlague`, `desirability`, `isDeleted`, `isAdjacentToWater`, `storageId`, `sentimentHouseHappiness`, `showOnProblemOverlay`) — все с default-значениями и KDoc-пометкой «заглушка» (порт полей `building.h`); union-алиасы `subtype.house_level` / `sentiment.house_happiness` — отдельные поля с комментарием в KDoc (проверка: каждое поле имеет KDoc с типом из C-структуры)
- [x] 2.4 Расширить `BuildingData.kt` ветками `house`, `market`, `granary`, `entertainment` (nullable-поля по конвенции `dock`/`industry`) и дополнить `DockData.kt` (`queuedDockerId`, `orientation`, `dockerIds`, `tradeShipId`) и `IndustryData.kt` (`blessingDaysLeft`, `curseDaysLeft`, `hasRawMaterials`, `hasFish`, `orientation`, `fishingBoatId`) полями, которые читает сериализация; новые поля — `var` с defaults и KDoc «заглушка» (проверка: все поля, читаемые/пишемые в read/writeTypeData, существуют в Kotlin-моделях)

## 3. Перенос сериализации

- [x] 3.1 Создать `src/main/kotlin/com/bsl90/exp/julius/building/BuildingStateSerialization.kt` (package `com.bsl90.exp.julius.building`): top-level `buildingStateSaveToBuffer(buf, b)` и `buildingStateLoadFromBuffer(buf, b)` + private `isIndustryType(b)`, `writeTypeData(buf, b)`, `readTypeData(buf, b)` — построчный перенос C-оригинала: порядок полей, ширины (u8/i8/u16/i16/i32), padding-нули при записи и skip-окна при чтении, ветвление type-данных (house → market → granary → dock → industry → entertainment-fallback) (проверка: каждый блок C имеет соответствующий блок Kotlin; странности оригинала задокументированы в KDoc — union-алиасы, leading/trailing нули market/granary, offsets industry)
- [x] 3.2 Проверить KDoc каждой функции, класса и переменной в `BuildingStateSerialization.kt` и расширенных заглушках (`Buffer`, `Building`, `BuildingData`, `DockData`, `IndustryData`, `BuildingType`): описание, `@param`, `@return` (проверка: ни одной публичной сущности без KDoc)

## 4. Компиляция и маркер

- [x] 4.1 Собрать проект: `mvn compile` из корня репозитория; исправить ошибки компиляции до кода выхода 0 (проверка: `mvn compile` → BUILD SUCCESS)
- [x] 4.2 Создать пустой файл `original/src/building/building_state.done` (проверка: `ls -la original/src/building/building_state.done` — файл существует, размер 0); убедиться, что в `original/` больше ничего не изменено (`git status` показывает только новый маркер и Kotlin-файлы)

## Workflow follow-up

- После ревью: `openspec validate convert-building-building-state --strict`, затем архивация change (`openspec-archive-change`) — спека `building-state-serialization` уйдёт в `openspec/specs/`.