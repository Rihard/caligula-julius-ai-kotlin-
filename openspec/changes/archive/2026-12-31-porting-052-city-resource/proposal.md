# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/resource.c` (+ `city/resource.h`) — городские ресурсы:
377 строк C-кода + 60 строк заголовка: структура `resource_list`, статическое
состояние `available` (списки доступных ресурсов и продовольствия), 30
публичных функций и 1 static-хелпер (`calculate_available_food`). Функции
покрывают три группы: (1) геттеры/сеттеры счётчиков ресурсов города
(`city_data.resource` — подструктура `CityDataResource` портирована целиком
в change 034: склады, мастерские, статусы торговли, экспорт, запасание,
консервация, зернохранилища, продовольствие); (2) расчёт складских остатков и
остатков мастерских по зданиям города (`calculate_warehouse_stocks`,
`calculate_workshop_stocks`); (3) расчёт доступных ресурсов/продовольствия и
потребление еды домами (`determine_available`,
`calculate_food_stocks_and_supply_wheat`, `consume_food`).

Kotlin-файл `city/Resource.kt` **существует, но целиком состоит из заглушек** —
12 функций помечены **заглушка** в KDoc (создан по мере появления
потребителей: `building/warehouse.c`, `building/granary.c`,
`building/construction_warning.c`, `building/house_evolution.c` и др.) плюс
enum `ResourceType` (порт `resource_type` из `game/resource.h`). По правилу
задачи 2 — файл **переписывается** полным переносом. Маркера
`original/src/city/resource.done` нет.

Из зависимостей модуля во Kotlin не хватает 2 функций:
`empire_can_export_resource` (`empire/city.h` — проверка доступности импорта/
экспорта ресурса для cycle_trade_status и determine_available) и
`tutorial_on_filled_granary` (`game/tutorial.h` — уведомление tutorial при
заполнении зернохранилища > 400 в `calculate_available_food`). Обе добавляются
как заглушки (правило задачи 4): `empireCanExportResource` — в существующий
`empire/City.kt` (рядом с `empireCanImportResource`/`empireCanProduceResource`),
`tutorialOnFilledGranary` — в существующий `game/Tutorial.kt` (рядом с
`tutorialOnAddToWarehouse`).

## What Changes

- `src/main/kotlin/com/bsl90/exp/julius/city/Resource.kt` — **перепись**
  (файл-заглушка → полный перенос) `city/resource.c` + `city/resource.h`
  по скиллу `convert-c-to-kotlin`:
  - структура `resource_list` (`resource.h:7–10`) → `data class ResourceList`
    (`size` + `items: IntArray(RESOURCE_MAX)`);
  - статическое состояние `available` (`resource.c:14–17`) → private
    top-level переменная модуля (два `ResourceList`: ресурсы и продовольствие);
  - enum `ResourceType` сохраняется на месте (существующий порт
    `resource_type` из `game/resource.h`, используется потребителями);
    сигнатуры существующих 12 функций-заглушек сохраняются (включая
    `Boolean` у `cityResourceIsStockpiled` и `Int` у
    `cityResourceTradeStatus` — D5 design.md);
  - 30 публичных top-level `fun` в C-порядке `resource.c:19–377`
    (`cityResourceCount`, `cityResourceGetAvailable`,
    `cityResourceGetAvailableFoods`, `cityResourceMultipleWineAvailable`,
    `cityResourceFoodTypesAvailable`, `cityResourceFoodStored`,
    `cityResourceFoodNeeded`, `cityResourceFoodSupplyMonths`,
    `cityResourceFoodPercentageProduced`, `cityResourceOperatingGranaries`,
    `cityResourceLastUsedWarehouse`, `cityResourceSetLastUsedWarehouse`,
    `cityResourceTradeStatus`, `cityResourceCycleTradeStatus`,
    `cityResourceExportOver`, `cityResourceChangeExportOver`,
    `cityResourceIsStockpiled`, `cityResourceToggleStockpiled`,
    `cityResourceIsMothballed`, `cityResourceToggleMothballed`,
    `cityResourceHasWorkshopWithRoom`, `cityResourceAddProducedToGranary`,
    `cityResourceRemoveFromGranary`, `cityResourceAddToWarehouse`,
    `cityResourceRemoveFromWarehouse`, `cityResourceCalculateWarehouseStocks`,
    `cityResourceDetermineAvailable`,
    `cityResourceCalculateFoodStocksAndSupplyWheat`,
    `cityResourceCalculateWorkshopStocks`, `cityResourceConsumeFood`);
  - 1 static-хелпер → `private fun` на своём месте в C-порядке
    (`calculateAvailableFood` — `resource.c:231–295`, между
    `cityResourceDetermineAvailable` и
    `cityResourceCalculateFoodStocksAndSupplyWheat`);
  - C-логика переносится дословно с пометками в KDoc: цикл trade-status в
    `cityResourceCycleTradeStatus` (сброс stockpiled при экспорте), два прохода
    по зданиям в `cityResourceCalculateWarehouseStocks` (road access складов →
    затем места warehouse-space), фильтрация `RESOURCE_OLIVES`/`RESOURCE_VINES`
    в `cityResourceDetermineAvailable`, пороги работников зернохранилищ
    (100/50%) и еды (400) в `calculateAvailableFood`, сценарная ветка
    «Рим поставляет пшеницу» (`food_types_available = 1`,
    `food_supply_months = 12`, `inventory[INVENTORY_WHEAT] = 200` у рынков),
    деление еды на типы в `cityResourceConsumeFood`;
  - KDoc на русском у каждой функции, структуры и переменной.
- `src/main/kotlin/com/bsl90/exp/julius/empire/City.kt` — добавление
  **заглушки** `empireCanExportResource(resource: Int): Int` (возвращает 0;
  C-реализация `empire/city.c` читает торговые данные империи).
- `src/main/kotlin/com/bsl90/exp/julius/game/Tutorial.kt` — добавление
  **заглушки** `tutorialOnFilledGranary()` (no-op; C-реализация
  `game/tutorial.c` показывает уведомление tutorial).
- Маркер `original/src/city/resource.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-052-city-resource`: модуль городских ресурсов — геттеры/сеттеры
  счётчиков ресурсов города (склады, мастерские, статусы торговли, экспорт,
  запасание, консервация), расчёт складских остатков и остатков мастерских по
  зданиям с учётом road access, списки доступных ресурсов и продовольствия,
  расчёт продовольствия (зернохранилища, потребность, месяцы снабжения,
  сценарная поставка пшеницы Римом) и потребление еды домами.

### Modified Capabilities

Нет — зависимости модуля уже существуют и не меняются: `cityData`/
`CityDataResource` (`city/DataPrivate.kt:1777,1212`) со всеми полями +
вложенная `Granaries` (`:1282`), `CityDataUnused.unknown00c0` (`:1559`),
`CityDataPopulation.population`, `buildingGet`/`buildingMain`/`MAX_BUILDINGS`
(`building/Building.kt:678,690,60`), поля `Building.state`/`type`/`x`/`y`/
`size`/`hasRoadAccess`/`numWorkers`/`loadsStored`/`subtypeWarehouseResourceId`/
`subtypeHouseLevel` (union-алиас `subtype.workshop_type`)/`houseSize`/
`housePopulation`/`data.granary.resourceStored`/`data.house.numFoods`/
`data.house.inventory`/`data.market.inventory`, `building/Building.kt`),
`buildingIsWorkshop` (`building/Industry.kt:79`), `modelGetBuilding`/
`ModelBuilding.laborers`/`modelGetHouse`/`ModelHouse.foodTypes`
(`building/Model.kt:369,67,383,108`), `mapHasRoadAccess`/
`mapHasRoadAccessGranary` (`map/RoadAccess.kt:30,72`),
`empireCanImportResource`/`empireCanProduceResource` (`empire/City.kt:27,47`),
`scenarioBuildingAllowed` (`scenario/Building.kt:33`),
`scenarioPropertyRomeSuppliesWheat` (`scenario/Property.kt:76`),
`calcPercentage`/`calcBound`/`calcAdjustWithPercentage` (`core/Calc.kt:16,
134,156`), константы `RESOURCE_MIN`/`RESOURCE_MIN_FOOD`/`RESOURCE_MAX_FOOD`/
`INVENTORY_WHEAT`/`INVENTORY_MIN_FOOD`/`INVENTORY_MAX_FOOD`/`WORKSHOP_*`
(`game/Resource.kt`), `RESOURCE_MAX` (`building/BuildingState.kt`), enum
`ResourceTradeStatus` + `TRADE_STATUS_IMPORT` (`city/Constants.kt:230,262`),
enum `BuildingType` (`building/Type.kt:253–263`) и `BuildingState`
(`building/BuildingState.kt:51`) — вызываются как есть. Две недостающие
функции — вводимые сущности этого change-а, а не правки требований
существующих спек.

## Impact

- **Новый код:** перепись `city/Resource.kt` (1 `data class ResourceList` +
  private-состояние `available` + 30 публичных функций + 1 `private`-хелпер;
  enum `ResourceType` сохраняется).
- **Заглушки зависимостей:** `empireCanExportResource` в `empire/City.kt`
  (возвращает 0) и `tutorialOnFilledGranary` в `game/Tutorial.kt` (no-op).
  Последствие: в `cityResourceCycleTradeStatus` статус `TRADE_STATUS_EXPORT`
  сразу деградирует до `TRADE_STATUS_NONE` (как и `IMPORT` — существующая
  заглушка `empireCanImportResource`); в `cityResourceDetermineAvailable` в
  список доступных попадают только производимые ресурсы + мясо при доступном
  причале; уведомление tutorial о заполненном зернохранилище не показывается —
  всё до переноса `empire/city.c` и `game/tutorial.c`.
- **Kotlin-потребители:** существующие вызовы заглушек из 8 файлов —
  `building/ConstructionWarning.kt` (`cityResourceCount` ×5,
  `cityResourceTradeStatus` ×4, `cityResourceFoodPercentageProduced`),
  `building/Granary.kt` (`cityResourceIsStockpiled` ×7 и др.),
  `building/Warehouse.kt` (`cityResourceLastUsedWarehouse`,
  `cityResourceSetLastUsedWarehouse`, `cityResourceHasWorkshopWithRoom`,
  `cityResourceAddToWarehouse`, `cityResourceRemoveFromWarehouse`),
  `building/Market.kt`, `building/Industry.kt`, `building/Barracks.kt`,
  `building/Construction.kt`, `building/HouseEvolution.kt`
  (`cityResourceMultipleWineAvailable`). Имена и сигнатуры сохраняются —
  правок не требуют.
- **Оригинальные исходники:** только маркер `original/src/city/resource.done`.
- **C-потребители (не портированы):** 24 файла — `building/warehouse.c`,
  `building/granary.c`, `building/market.c`, `building/industry.c`,
  `building/barracks.c`, `building/construction.c`,
  `building/construction_warning.c`, `building/house_evolution.c`,
  `empire/empire.c`, `game/tick.c`, `game/tutorial.c`, `scenario/request.c`,
  `figuretype/cartpusher.c`, `figuretype/trader.c`, `figure/phrase.c`,
  `window/building_info.c`, `window/resource_settings.c`,
  `window/advisors.c`, `window/advisor/trade.c`, `window/advisor/population.c`,
  `window/advisor/chief.c`, `window/advisor/imperial.c`,
  `window/building/industry.c`, `window/building/distribution.c` — имена
  функций сохраняются, правок не требуют.