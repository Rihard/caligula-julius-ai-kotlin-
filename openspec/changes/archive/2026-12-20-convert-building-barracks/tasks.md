# Tasks

## 1. Подготовка и анализ

- [x] 1.1 Прочитать скилл `convert-c-to-kotlin` (SKILL.md + references: type-mapping, module-conventions, stubs-and-markers) и C-исходники `original/src/building/barracks.c` / `barracks.h`; убедиться, что `Barracks.kt` существует и не помечен как заглушка (проверка: KDoc файла не содержит пометки «заглушка»)

## 2. Верификация существующей реализации

- [x] 2.1 Построчно сверить все функции в `src/main/kotlin/com/bsl90/exp/julius/building/Barracks.kt` с C-оригиналом: `buildingGetBarracksForWeapon` (порядок проверок: ресурс, запас, активная казарма, loads_stored < 5, легионы, дорога, сеть дорог), `buildingBarracksAddWeapon` (id > 0), `getClosestLegionNeedingSoldiers` (пропуски: in_use, is_legion, in_distant_battle, recruit_type NONE, LEGIONARY без оружия; приоритет по типу и расстоянию), `getClosestMilitaryAcademy` (state IN_USE, type MILITARY_ACADEMY, numWorkers >= laborers, строгое <), `buildingBarracksCreateSoldier` (figure_create, привязка к формации, списание оружия, маршрутизация академия/форт, formationCalculateFigures всегда, возврат 1/0), `buildingBarracksCreateTowerSentry` (запрос > 0, поиск башни, figure_create, дорога/мёртвый, закрепление башни), счётчик запросов (request = 2, decay, has), save/load; расхождения исправить в Kotlin-файле (проверка: каждый блок C имеет соответствующий блок Kotlin, странности оригинала задокументированы в KDoc)
- [x] 2.2 Проверить покрытие зависимостей: `buildingGet`/`buildingCountActive`/`buildingModelGetLaborers` (BuildingRegistry.kt), `cityBuildingsGetBarracks` (CityBuildings.kt), `cityMilitaryHasLegionaryLegions` (CityMilitary.kt), `cityResourceIsStockpiled` (CityResource.kt), `formationGet`/`formationCalculateFigures`/`figureCreate` (Formation.kt), `mapGridHasRoadAccess`/`mapGridOffset` (MapGrid.kt), `calcMaximumDistance` (Calc.kt), `Buffer` (Buffer.kt), `ResourceType.WEAPONS`, `BuildingType.BARRACKS`/`MILITARY_ACADEMY`/`TOWER`, `BuildingState.IN_USE`, `DirectionType.DIR_0_TOP`, `FigureType.FORT_LEGIONARY`/`TOWER_SENTRY`, `LegionRecruitType.NONE`/`LEGIONARY`, `MAX_FORMATIONS`, `MAX_BUILDINGS`, константы действий (`FIGURE_ACTION_81`/`85`/`174`, `FIGURE_STATE_DEAD`); для отсутствующих создать/дополнить заглушки с явной пометкой «заглушка» в KDoc (проверка: все импорты `Barracks.kt` резолвятся, каждая заглушка помечена в KDoc)

## 3. Документация и компиляция

- [x] 3.1 Проверить KDoc каждой функции, класса и переменной в `Barracks.kt` и созданных заглушках: описание, `@param`, `@return` (проверка: ни одной публичной сущности без KDoc)
- [x] 3.2 Собрать проект: `mvn compile` из корня репозитория; исправить ошибки компиляции до кода выхода 0 (проверка: `mvn compile` → BUILD SUCCESS)

## 4. Маркер обработки

- [x] 4.1 Создать пустой файл `original/src/building/barracks.done` (проверка: `ls -la original/src/building/barracks.done` — файл существует, размер 0); убедиться, что в `original/` больше ничего не изменено (`git status` показывает только новый маркер и Kotlin-файлы)

## Workflow follow-up

- После ревью: `openspec validate convert-building-barracks --strict`, затем архивация change (`openspec-archive-change`) — спека `building-barracks` уйдёт в `openspec/specs/`.