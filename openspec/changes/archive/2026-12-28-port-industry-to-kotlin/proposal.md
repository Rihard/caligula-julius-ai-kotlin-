# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `building/industry.c` (+ `industry.h`) — производство ферм и
мастерских: суточный прирост прогресса (`building_industry_update_production`,
`building_industry_update_wheat_production`), благословение/проклятие ферм
(`building_bless_farms`, `building_curse_farms`), старт нового производства и
расход сырья мастерской (`building_industry_start_new_production`), приём сырья
(`building_workshop_add_raw_material`) и подбор ближайшей мастерской под
сырьё (`building_get_workshop_for_raw_material[_with_room]`). Kotlin-файл
`Industry.kt` существует, но является заглушкой: перенесена только
`buildingIsWorkshop` (используется `buildingAnimationOffset`) и две no-op
функции (`buildingIndustryHasProducedResource`,
`buildingIndustryStartNewProduction`), которые уже зовёт
`spawnFigureIndustry` (`Figure.kt`). Маркера `industry.done` в
`original/src/building/` нет.

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/building/Industry.kt`
  (сейчас заглушка): полный порт `industry.c` + `industry.h` в одном файле —
  11 публичных функций (`buildingIsFarm`, `buildingIsWorkshop`,
  `buildingIndustryUpdateProduction`, `buildingIndustryUpdateWheatProduction`,
  `buildingIndustryHasProducedResource`, `buildingIndustryStartNewProduction`,
  `buildingBlessFarms`, `buildingCurseFarms`, `buildingWorkshopAddRawMaterial`,
  `buildingGetWorkshopForRawMaterialWithRoom`,
  `buildingGetWorkshopForRawMaterial`), 2 приватных хелпера (`maxProgress`,
  `updateFarmImage`) и константы `MAX_PROGRESS_RAW` / `MAX_PROGRESS_WORKSHOP` /
  `INFINITE` — с KDoc-документацией каждой функции и константы.
- Заглушки недостающих зависимостей (по одному файлу на C-модуль, с явной
  пометкой «заглушка» в KDoc):
  - `scenario/Property.kt` (существующий файл) — добавить константы
    `CLIMATE_CENTRAL` / `CLIMATE_NORTHERN` / `CLIMATE_DESERT` и заглушку
    `scenarioPropertyClimate(): Int` (`scenario/property.c:101`, объявление
    `scenario/property.h:46`): читает `scenario.climate`, который ещё не
    портирован. Заглушка возвращает `CLIMATE_CENTRAL` — значение нетронутого
    static-сценария.
  - `game/Resource.kt` (существующий файл) — добавить публичные константы
    `WORKSHOP_NONE` … `WORKSHOP_CLAY_TO_POTTERY` (enum `workshop_type`,
    `game/resource.h:55–62`) и функцию `resourceToWorkshopType(resource)`
    (`game/resource.c:27`, объявление `game/resource.h:75`) — чистый switch
    без зависимостей, переносится полностью по прецеденту `resourceIsFood`
    в том же файле.
- Правка вызывающего кода (один файл): `building/Animation.kt` — вызов
  `Industry.buildingIsWorkshop(b.type)` → `buildingIsWorkshop(b.type)`:
  `buildingIsWorkshop` переезжает из `object Industry` (артефакт заглушки) в
  top-level-функцию по соглашению скилла `convert-c-to-kotlin`.
- Маркер `original/src/building/industry.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `building-industry`: поведение модуля производства — проверки типа здания
  (ферма/мастерская), суточный прирост прогресса производства с благословением
  и проклятием (`building_industry_update_production`,
  `building_industry_update_wheat_production`), проверка и запуск нового
  производства с расходом сырья (`building_industry_has_produced_resource`,
  `building_industry_start_new_production`), благословение/проклятие всех ферм
  (`building_bless_farms`, `building_curse_farms`), приём сырья мастерской
  (`building_workshop_add_raw_material`) и подбор ближайшей доступной
  мастерской под сырьё по дорожной сети (`building_get_workshop_for_raw_material`,
  `building_get_workshop_for_raw_material_with_room`).

### Modified Capabilities

Нет. `building-animation` описывает поведение `buildingAnimationOffset`;
правка в `Animation.kt` — смена формы вызова (`Industry.buildingIsWorkshop` →
`buildingIsWorkshop`), требования спеки не меняются. `scenario/Property.kt` и
`game/Resource.kt` дополняются новыми объявлениями (заглушка + чистая
функция), существующие требования не меняются.

## Impact

- **Новые файлы:** `original/src/building/industry.done`.
- **Изменяемые файлы:** `src/main/kotlin/com/bsl90/exp/julius/building/Industry.kt`
  (переписывается с заглушки), `src/main/kotlin/com/bsl90/exp/julius/scenario/Property.kt`
  (добавляются `CLIMATE_*` + `scenarioPropertyClimate`),
  `src/main/kotlin/com/bsl90/exp/julius/game/Resource.kt` (добавляются
  `WORKSHOP_*` + `resourceToWorkshopType`),
  `src/main/kotlin/com/bsl90/exp/julius/building/Animation.kt` (правка вызова
  `buildingIsWorkshop`).
- **Зависимости, уже доступные:** `buildingGet`, `MAX_BUILDINGS`
  (`building/Building.kt`); `BuildingState.IN_USE` (`building/BuildingState.kt`);
  поля `Building` (`state`, `outputResourceId`, `housesCovered`, `numWorkers`,
  `loadsStored`, `hasRoadAccess`, `distanceFromEntry`, `roadNetworkId`,
  `roadAccessX`, `roadAccessY`, `x`, `y`, `id`, `subtypeHouseLevel` —
  union-алиас `subtype.workshop_type`) и `IndustryData` (`progress`,
  `blessingDaysLeft`, `curseDaysLeft`, `hasRawMaterials`)
  (`building/Building.kt`); `BuildingType.WHEAT_FARM` / `PIG_FARM` /
  `WINE_WORKSHOP` / `POTTERY_WORKSHOP` / `MARBLE_QUARRY` (`building/Type.kt`);
  `mapBuildingTilesAddFarm` (`map/BuildingTiles.kt`); `imageGroup`,
  `GROUP_BUILDING_FARM_CROPS` (`core/Image.kt`); `cityResourceIsStockpiled`
  (`city/Resource.kt`, заглушка); `calcDistanceWithPenalty` (`core/Calc.kt`);
  `mapPointStoreResult`, `MapPoint` (`map/Point.kt`, заглушка).
- **Вызывающий код:** `Figure.kt` (`spawnFigureIndustry` зовёт
  `buildingIndustryHasProducedResource` / `buildingIndustryStartNewProduction`
  — сигнатуры заглушек сохраняются); `Animation.kt` (правка формы вызова).
  C-вызывающие модули (`game/tick.c`, `city/gods.c`, `figuretype/cartpusher.c`,
  `city/resource.c`) ещё не портированы — Kotlin-вызывающих кода для новых
  функций пока нет.
- **Тесты:** не пишутся; критерий приёмки — успешная компиляция (`mvn compile`
  или эквивалент).
- **Ограничение:** оригинальный C-код не модифицируется, кроме создания
  `.done`-маркера.