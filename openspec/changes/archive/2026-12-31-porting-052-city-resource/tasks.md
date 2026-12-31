# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция. `resource.c` — 377 строк (< 500),
поэтому конвертация — одна таска 3.1 (прецедент — change 050; правило задачи 3
из `.agents/tasks/city_resource.md` о дроблении не сработало).

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/resource.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Resource.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация:
  чтение KDoc файла выполнено, состояние зафиксировано (ожидаемо: файл
  существует, 12 функций помечены **заглушка** + enum `ResourceType` —
  стратегия «переписать», D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): `cityData` — `city/DataPrivate.kt:1777`; подструктура
  `cityData.resource` — тип `CityDataResource` — `:1212` (поля модуля:
  `spaceInWarehouses`, `storedInWarehouses`, `spaceInWorkshops`,
  `storedInWorkshops`, `tradeStatus`, `exportOver`, `stockpiled`, `mothballed`,
  `wineTypesAvailable`, `foodTypesAvailable`, `foodTypesEaten`,
  `granaryFoodStored`, `granaryTotalStored`, `foodSupplyMonths`,
  `foodNeededPerMonth`, `foodConsumedLastMonth`, `foodProducedLastMonth`,
  `foodProducedThisMonth`, вложенная `Granaries` (`operating`/`notOperating`/
  `notOperatingWithFood`/`understaffed`) — `:1282`, `lastUsedWarehouse`);
  `cityData.unused.unknown00c0` — `:1559`; `cityData.population.population`;
  `buildingGet`/`buildingMain`/`MAX_BUILDINGS` — `building/Building.kt:678,
  690,60`; поля `Building.state`/`type`/`x`/`y`/`size`/`hasRoadAccess`/
  `numWorkers`/`loadsStored`/`subtypeWarehouseResourceId`/`subtypeHouseLevel`
  (union-алиас `subtype.workshop_type`)/`houseSize`/`housePopulation`/
  `data.granary.resourceStored` (`GranaryData?`)/`data.house.numFoods`/
  `data.house.inventory`/`data.market.inventory` — `building/Building.kt`;
  `buildingIsWorkshop` — `building/Industry.kt:79`; `modelGetBuilding`/
  `ModelBuilding.laborers`/`modelGetHouse`/`ModelHouse.foodTypes` —
  `building/Model.kt:369,67,383,108`; `mapHasRoadAccess`/
  `mapHasRoadAccessGranary` — `map/RoadAccess.kt:30,72` (заглушки —
  вызываются как есть); `empireCanImportResource`/`empireCanProduceResource` —
  `empire/City.kt:27,47` (заглушки); `scenarioBuildingAllowed` —
  `scenario/Building.kt:33` (заглушка); `scenarioPropertyRomeSuppliesWheat` —
  `scenario/Property.kt:76` (заглушка); `calcPercentage`/`calcBound`/
  `calcAdjustWithPercentage` — `core/Calc.kt:16,134,156` (заглушки);
  константы `RESOURCE_MIN`/`RESOURCE_MIN_FOOD`/`RESOURCE_MAX_FOOD`/
  `INVENTORY_WHEAT`/`INVENTORY_MIN_FOOD`/`INVENTORY_MAX_FOOD`/`WORKSHOP_*` —
  `game/Resource.kt`; `RESOURCE_MAX` — `building/BuildingState.kt`; enum
  `ResourceTradeStatus` + `TRADE_STATUS_IMPORT` — `city/Constants.kt:230,262`;
  enum `BuildingType` (`MARKET`/`GRANARY`/`WAREHOUSE`/`WAREHOUSE_SPACE`) —
  `building/Type.kt:253–263`; `BuildingState.IN_USE` —
  `building/BuildingState.kt:51`. Недостающие: `empireCanExportResource` (D6)
  и `tutorialOnFilledGranary` (D7). Список `#include` `resource.c` (11
  заголовков: `resource.h`, `building/building.h`, `building/industry.h`,
  `building/model.h`, `city/data_private.h`, `core/calc.h`, `empire/city.h`,
  `game/tutorial.h`, `map/road_access.h`, `scenario/building.h`,
  `scenario/property.h`) сверен с фактическими зависимостями. Верификация:
  каждая зависимость найдена в своём файле-владельце (имя и строка
  зафиксированы); поиск по `src/main/kotlin` подтверждает отсутствие
  дополнительных внешних обращений у `resource.c`.
- [x] 2.2 Добавить в `empire/City.kt` **заглушку**
  `empireCanExportResource(resource: Int): Int` (возвращает 0) рядом с
  `empireCanImportResource`/`empireCanProduceResource` (D6): KDoc — точный
  перенос (`empire/city.c:64–75` — обход `cities[]`: открытый торговый город
  (`EMPIRE_CITY_TRADE`, `is_open`), покупающий ресурс (`buys_resource[resource]
  == 1`) → 1; `empire/city.h`), слово **заглушка**, последствие (в
  `cityResourceCycleTradeStatus` статус `TRADE_STATUS_EXPORT` деградирует до
  `TRADE_STATUS_NONE` при цикле; в `cityResourceDetermineAvailable`
  экспортируемые-only ресурсы не попадают в список доступных — до переноса
  `empire/city.c`). Верификация: функция объявлена в `empire/City.kt`, KDoc
  содержит **заглушка** и C-имя; других правок файла нет.
- [x] 2.3 Добавить в `game/Tutorial.kt` **заглушку**
  `tutorialOnFilledGranary()` (no-op) рядом с `tutorialOnAddToWarehouse`
  (D7): KDoc — точный перенос (`game/tutorial.c:202–208` — флаг
  `data.tutorial2.granary_built`, `building_menu_update()` +
  `post_message(MESSAGE_TUTORIAL_WATER)`; `game/tutorial.h`), слово
  **заглушка**, последствие (уведомление tutorial о заполненном
  зернохранилище (> 400 еды) не показывается — до переноса `game/tutorial.c`).
  Верификация: функция объявлена в `game/Tutorial.kt`, KDoc содержит
  **заглушка** и C-имя; других правок файла нет.

## 3. Конвертация

- [x] 3.1 Переписать `src/main/kotlin/com/bsl90/exp/julius/city/Resource.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `city/resource.c` +
  `city/resource.h` в один файл в C-порядке (D1, D2) — KDoc файла-заголовка
  (каким C-модулям соответствует); `data class ResourceList` (`size` +
  `items: IntArray(RESOURCE_MAX)`) — порт `resource_list` (`resource.h:7–10`,
  D4); enum `ResourceType` сохраняется (18 значений, D1); private-состояние
  `available` — две структуры `ResourceList` (порт `resource.c:14–17`, D3);
  30 публичных top-level `fun` в C-порядке `resource.c:19–377`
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
  1 static-хелпер → `private fun calculateAvailableFood` на своём месте в
  C-порядке (`resource.c:231–295`, D2); состояние — только через
  `cityData.resource` и private `available` (D3); `cityResourceTradeStatus`
  возвращает `Int`, `cityResourceIsStockpiled` — `Boolean` (существующие
  сигнатуры заглушек, D5); C-логика переносится дословно с пометками в KDoc
  (D8): цикл trade-status с деградацией `IMPORT`/`EXPORT` и сбросом
  `stockpiled` при `EXPORT`, два прохода по зданиям в
  `cityResourceCalculateWarehouseStocks` (road access складов → учёт частей
  `WAREHOUSE_SPACE`, `space += 4 − loads`), фильтрация `RESOURCE_OLIVES`/
  `RESOURCE_VINES` в `cityResourceDetermineAvailable`, пороги зернохранилищ
  (`calc_percentage` 100/50, `amount_stored > 400` → `tutorialOnFilledGranary`),
  ветка «Рим поставляет пшеницу» (`food_types_available = 1`,
  `food_supply_months = 12`, `inventory[INVENTORY_WHEAT] = 200` у рынков),
  `room = max(0, 2 − loads_stored)` в `cityResourceCalculateWorkshopStocks`,
  деление `amount_per_type /= num_types` и C-quirk «еда есть, но не хватает»
  (списывает остаток, считает полную сумму) в `cityResourceConsumeFood`;
  nullable `data.granary` — через safe-call; `subtype.workshop_type` — из
  `subtypeHouseLevel`; `mapHasRoadAccess(x, y, size, null)`; `Int` везде,
  состояния — `b.state == BuildingState.IN_USE.value` (D9); KDoc на русском у
  каждой функции, `ResourceList`, `available` и значений `ResourceType`
  (C-имя, `@param`/`@return`, расхождения с C — в KDoc). Верификация: файл
  содержит `ResourceList`, enum `ResourceType`, private `available`, все 30
  публичных функций и `private fun calculateAvailableFood` в C-порядке; ни
  одной пометки **заглушка** в KDoc функций модуля; структура соответствует
  спеке `porting-052-city-resource`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `city/Resource.kt`, `empire/City.kt`,
  `game/Tutorial.kt` и 8 файлов-потребителей `cityResource*`); при ошибках —
  исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/resource.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.