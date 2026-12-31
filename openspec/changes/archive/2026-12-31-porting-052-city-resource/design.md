# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/resource.c` (377 строк) + `city/resource.h` (60 строк):**
- `resource.h:7–10` — структура `resource_list` (`int size` +
  `int items[RESOURCE_MAX]`);
- `resource.h:12–59` — 30 объявлений публичных функций (порядок заголовка
  совпадает с `.c`);
- `resource.c:1–12` — `#include`: `resource.h`, `building/building.h`,
  `building/industry.h`, `building/model.h`, `city/data_private.h`,
  `core/calc.h`, `empire/city.h`, `game/tutorial.h`, `map/road_access.h`,
  `scenario/building.h`, `scenario/property.h`;
- `resource.c:14–17` — static-состояние `available`: две структуры
  `resource_list` (`resource_list` — доступные ресурсы, `food_list` —
  доступные продовольствия);
- `resource.c:19–77` — 11 простых геттеров/сеттеров (`city_resource_count`,
  `get_available`, `get_available_foods`, `multiple_wine_available`,
  `food_types_available`, `food_stored`, `food_needed`, `food_supply_months`,
  `food_percentage_produced`, `operating_granaries`, `last_used_warehouse`,
  `set_last_used_warehouse`) — прямые чтения/записи `city_data.resource`;
- `resource.c:79–112` — статусы торговли: `trade_status` (чтение),
  `cycle_trade_status` (инкремент со сбросом после `TRADE_STATUS_EXPORT`;
  деградация `IMPORT` → `EXPORT` при `!empire_can_import_resource` и
  `EXPORT` → `NONE` при `!empire_can_export_resource`; сброс `stockpiled` при
  итоговом `EXPORT`), `export_over` (чтение), `change_export_over`
  (`calc_bound(..., 0, 100)`);
- `resource.c:114–144` — запасание/консервация/мастерские: `is_stockpiled`,
  `toggle_stockpiled` (включение сбрасывает `TRADE_STATUS_EXPORT` →
  `TRADE_STATUS_NONE`), `is_mothballed`, `toggle_mothballed` (инверсия 0/1),
  `has_workshop_with_room` (`space_in_workshops[type] > 0`);
- `resource.c:146–166` — счётчики: `add_produced_to_granary`
  (`food_produced_this_month += amount`), `remove_from_granary`
  (`granary_food_stored[food] -= amount`), `add_to_warehouse`/
  `remove_from_warehouse` (зеркальные пары `space_in_warehouses`/
  `stored_in_warehouses`);
- `resource.c:168–203` — `city_resource_calculate_warehouse_stocks`: обнуление
  счётчиков; первый проход — `has_road_access` занятых складов
  (`BUILDING_WAREHOUSE`: 1 при полном road access, 2 при 3×3, иначе 0);
  второй проход — учёт частей `BUILDING_WAREHOUSE_SPACE` с road access
  родительского склада (`stored += loads_stored`, `space += 4 − loads` при
  заданном `subtype.warehouse_resource_id`, иначе `space[RESOURCE_NONE] += 4`);
- `resource.c:205–229` — `city_resource_determine_available`: обнуление
  списков; ресурсы `RESOURCE_MIN..RESOURCE_MAX − 1` и продовольствия
  `RESOURCE_MIN_FOOD..RESOURCE_MAX_FOOD − 1` (с пропуском `RESOURCE_OLIVES`/
  `RESOURCE_VINES`) при `empire_can_produce_resource ||
  empire_can_import_resource || (RESOURCE_MEAT &&
  scenario_building_allowed(BUILDING_WHARF))`;
- `resource.c:231–295` — `calculate_available_food` (static): обнуление
  продовольционных счётчиков и `granaries.*`; проход по занятым
  `BUILDING_GRANARY` с `map_has_road_access_granary` — `understaffed` при
  `calc_percentage(num_workers, model.laborers) < 100`; `not_operating`
  (< 50, с `not_operating_with_food` при наличии еды), иначе `operating` +
  перенос еды в `granary_food_stored` + `tutorial_on_filled_granary()` при
  `amount_stored > 400`; подсчёт `granary_total_stored`/`food_types_available`;
  `food_needed_per_month = calc_adjust_with_percentage(population, 50)`;
  `food_supply_months` (деление; при нулевой потребности — 1/0 по наличию
  еды); сценарная ветка `scenario_property_rome_supplies_wheat()` —
  `food_types_available = 1`, `food_supply_months = 12`;
- `resource.c:297–308` — `city_resource_calculate_food_stocks_and_supply_wheat`:
  вызов хелпера + при «Рим поставляет пшеницу» — `inventory[INVENTORY_WHEAT] =
  200` у всех занятых `BUILDING_MARKET`;
- `resource.c:310–333` — `city_resource_calculate_workshop_stocks`: обнуление
  6 слотов мастерских; проход по занятым `building_is_workshop` —
  `has_road_access` (1/0), при доступе `room = max(0, 2 − loads_stored)` в
  `space_in_workshops[subtype.workshop_type]` и `loads_stored` в
  `stored_in_workshops`;
- `resource.c:335–377` — `city_resource_consume_food`: вызов хелпера; сброс
  `food_types_eaten` и `city_data.unused.unknown_00c0`; проход по занятым
  домам (`house_size != 0`) — `amount_per_type =
  calc_adjust_with_percentage(house_population, 50)` с делением на
  `model_get_house(house_level)->food_types`; ветка Рима (пшеница,
  `food_types_eaten = 1`) или списание по типам еды `INVENTORY_MIN_FOOD..
  INVENTORY_MAX_FOOD − 1` до `num_types` (недостаток — списывает остаток);
  в конце перенос `food_produced_this_month` → `food_produced_last_month` и
  сброс.

**Kotlin-состояние — `city/Resource.kt` (существующий файл-заглушка, 312 строк):**
- 12 функций помечены **заглушка** в KDoc: `cityResourceIsStockpiled`,
  `cityResourceCount`, `cityResourceTradeStatus`,
  `cityResourceFoodPercentageProduced`, `cityResourceAddProducedToGranary`,
  `cityResourceRemoveFromGranary`, `cityResourceMultipleWineAvailable`,
  `cityResourceLastUsedWarehouse`, `cityResourceSetLastUsedWarehouse`,
  `cityResourceHasWorkshopWithRoom`, `cityResourceAddToWarehouse`,
  `cityResourceRemoveFromWarehouse` (создан по мере появления потребителей);
- enum `ResourceType(val value: Int)` — 18 значений, порт `resource_type` из
  `game/resource.h` (используется потребителями из `building/`);
- структура `resource_list` и состояние `available` отсутствуют —
  вводимые сущности этого change-а.

**Зависимости (проверены по коду):**
- `cityData` — `city/DataPrivate.kt:1777`; `CityDataResource` — `:1212`
  (все поля модуля: `spaceInWarehouses`, `storedInWarehouses`,
  `spaceInWorkshops`, `storedInWorkshops`, `tradeStatus`, `exportOver`,
  `stockpiled`, `mothballed`, `wineTypesAvailable`, `foodTypesAvailable`,
  `foodTypesEaten`, `granaryFoodStored`, `granaryTotalStored`,
  `foodSupplyMonths`, `foodNeededPerMonth`, `foodConsumedLastMonth`,
  `foodProducedLastMonth`, `foodProducedThisMonth`, вложенная `Granaries`
  (`operating`/`notOperating`/`notOperatingWithFood`/`understaffed`) —
  `:1282`, `lastUsedWarehouse`); `CityDataUnused.unknown00c0` — `:1559`;
  `CityDataPopulation.population`;
- `buildingGet`/`buildingMain`/`MAX_BUILDINGS` — `building/Building.kt:678,
  690,60`; поля `Building.state` (Int)/`type`/`x`/`y`/`size`/`hasRoadAccess`/
  `numWorkers`/`loadsStored`/`subtypeWarehouseResourceId`/`subtypeHouseLevel`
  (union-алиасы `subtype.house_level` и `subtype.workshop_type` — одно поле)/
  `houseSize`/`housePopulation`/`data.granary.resourceStored`
  (`GranaryData?`)/`data.house.numFoods`/`data.house.inventory`/
  `data.market.inventory`;
- `buildingIsWorkshop` — `building/Industry.kt:79`; `modelGetBuilding`/
  `ModelBuilding.laborers`/`modelGetHouse`/`ModelHouse.foodTypes` —
  `building/Model.kt:369,67,383,108`;
- `mapHasRoadAccess`/`mapHasRoadAccessGranary` — `map/RoadAccess.kt:30,72`
  (заглушки — вызываются как есть);
- `empireCanImportResource`/`empireCanProduceResource` — `empire/City.kt:27,47`
  (заглушки); `empireCanExportResource` — **отсутствует** (D6);
- `scenarioBuildingAllowed` — `scenario/Building.kt:33` (заглушка);
  `scenarioPropertyRomeSuppliesWheat` — `scenario/Property.kt:76` (заглушка);
- `calcPercentage`/`calcBound`/`calcAdjustWithPercentage` — `core/Calc.kt:16,
  134,156` (заглушки);
- константы `RESOURCE_MIN`/`RESOURCE_MIN_FOOD`/`RESOURCE_MAX_FOOD`/
  `INVENTORY_WHEAT`/`INVENTORY_MIN_FOOD`/`INVENTORY_MAX_FOOD`/`WORKSHOP_*` —
  `game/Resource.kt`; `RESOURCE_MAX` — `building/BuildingState.kt`;
  enum `ResourceTradeStatus` + `TRADE_STATUS_IMPORT` — `city/Constants.kt:
  230,262`; enum `BuildingType` (`MARKET` 70, `GRANARY` 71, `WAREHOUSE` 72,
  `WAREHOUSE_SPACE` 73) — `building/Type.kt:253–263`; `BuildingState.IN_USE` —
  `building/BuildingState.kt:51`;
- `tutorialOnFilledGranary` — **отсутствует** (D7).

## Goals / Non-Goals

**Goals:**
- Полный дословный перенос `city/resource.c` + `city/resource.h` в один
  Kotlin-файл `city/Resource.kt` (перепись заглушки);
- Сохранение имён и сигнатур существующих 13 функций-заглушек (потребители
  из `building/` не правятся);
- Две заглушки недостающих зависимостей (`empireCanExportResource`,
  `tutorialOnFilledGranary`) с KDoc-последствиями;
- Маркер `original/src/city/resource.done`.

**Non-Goals:**
- Тесты (критерий приёмки — успешная компиляция);
- Перенос `empire/city.c` и `game/tutorial.c` (только заглушки);
- Правки C-потребителей и Kotlin-потребителей (имена сохраняются);
- Другие правки оригинальных исходников кроме маркера.

## Decisions

### D1: `Resource.kt` — перепись файла-заглушки

Файл существует, все 12 функций помечены **заглушка** в KDoc → правило
задачи 2: переписать целиком. Enum `ResourceType` сохраняется на месте
(существующий порт `resource_type` из `game/resource.h`, потребители
импортируют его из `city`-пакета; переносить его в `game/Resource.kt` —
альтернатива — не нужно: это правка потребителей). Альтернатива «дописать
рядом» отклонена: 17 из 30 функций модуля в файле отсутствуют, а 13
присутствуют только как заглушки — это полный перенос, а не дополнение.

### D2: Порядок объявлений — точный C-порядок `resource.c`

KDoc файла-заголовка → `data class ResourceList` → enum `ResourceType`
(сохраняется на прежнем месте между геттерами в текущем файле — при переписи
поднимается к началу файла рядом со `ResourceList`, чтобы C-порядок функций
не разрывался типами) → private-состояние `available` → 30 публичных `fun` в
порядке `resource.c:19–377` → `private fun calculateAvailableFood` на своём
месте (`:231–295`, между `cityResourceDetermineAvailable` и
`cityResourceCalculateFoodStocksAndSupplyWheat`). Прецедент — change 051.

### D3: Состояние модуля — `cityData.resource` + private top-level `available`

Всё персистентное состояние — в `cityData.resource` (`CityDataResource`,
change 034). Статическая структура `available` (`resource.c:14–17`) —
private top-level `var available = AvailableState()` (или две private
переменные `availableResources`/`availableFoods` — конкретное имя
фиксируется при переписи; главное — private top-level, без `private object`,
прецедент — change 050). Геттеры `cityResourceGetAvailable()`/`cityResourceGetAvailableFoods()`
возвращают те же ссылки.

### D4: `resource_list` → `data class ResourceList`

Порт `resource.h:7–10`: `data class ResourceList(var size: Int = 0, val
items: IntArray = IntArray(RESOURCE_MAX))`. Альтернатива — `class` с
переопределённым `equals` отклонена: `data class` даёт `copy`/`toString`
бесплатно, идентичность не используется (C-структура возвращается по
указателю, но потребители читают поля).

### D5: `cityResourceTradeStatus` возвращает `Int`, не enum

C-сигнатура — `resource_trade_status` (enum), но: (1) поле хранения
`cityData.resource.tradeStatus` — `IntArray`; (2) существующие потребители
(`building/ConstructionWarning.kt` ×4) сравнивают с `Int`-константой
`TRADE_STATUS_IMPORT`; (3) `cycle_trade_status` мутирует значение арифметикой
(`++`, сравнение с `TRADE_STATUS_EXPORT`). Возврат `Int` сохраняет
сигнатуру существующей заглушки и не требует правок потребителей.
Альтернатива — возврат `ResourceTradeStatus` с `fromValue` отклонена:
требовала бы правок `ConstructionWarning.kt` и не меняла бы поведения.
Пометка в KDoc.

Симметричное решение для `cityResourceIsStockpiled`: существующая заглушка
возвращает `Boolean` (потребители `building/Granary.kt`, `Warehouse.kt`,
`Market.kt`, `Industry.kt` используют её в `if`/`!`), поэтому перенос
сохраняет `Boolean` (C `int` → `stockpiled[resource] != 0`), а не `Int`.
Альтернатива — `Int` с правками 4 файлов-потребителей отклонена.

### D6: `empireCanExportResource` — заглушка в `empire/City.kt`

`empire/city.h` (реализация `empire/city.c:64–75` — обход `cities[]`:
открытый торговый город, покупающий ресурс). Добавляется в существующий
`empire/City.kt` рядом с `empireCanImportResource`/`empireCanProduceResource`
(те же соседи по C-заголовку). Возвращает 0. Последствие: в
`cityResourceCycleTradeStatus` статус `EXPORT` деградирует до `NONE` при
цикле (аналогично существующей заглушке `IMPORT` → `EXPORT`); в
`cityResourceDetermineAvailable` экспортируемые-only ресурсы не попадают в
список доступных.

### D7: `tutorialOnFilledGranary` — заглушка в `game/Tutorial.kt`

`game/tutorial.h` (реализация `game/tutorial.c:202–208` — флаг
`granary_built`, обновление меню зданий и сообщение tutorial). Добавляется в
существующий `game/Tutorial.kt` рядом с `tutorialOnAddToWarehouse`. No-op.
Последствие: уведомление tutorial о заполненном зернохранилище (> 400 еды)
не показывается до переноса `game/tutorial.c`.

### D8: C-логика — дословно с пометками в KDoc

- `b.data.granary` в Kotlin — `GranaryData?` (nullable): обращение через
  `b.data.granary?.resourceStored` с `?: continue`/`?: return`-эквивалентом
  по месту (в C указник никогда не null для занятого зернохранилища);
- `subtype.workshop_type` читается из `Building.subtypeHouseLevel`
  (union-алиас — зафиксирован в KDoc `building/Building.kt:721–724`);
- `map_has_road_access(x, y, size, 0)` — четвёртый параметр `road: MapPoint?`
  передаётся как `null` (C — `NULL`);
- пороги зернохранилищ: `calc_percentage < 100` → understaffed, `< 50` →
  not_operating, `amount_stored > 400` → tutorial;
- деление `food_supply_months` при нулевой потребности — ветка 1/0 (C-quirk:
  при `granary_total_stored = 0` и нулевой потребности — 0);
- `cityResourceConsumeFood`: деление `amount_per_type /= num_types` при
  `num_types > 1`; ветка «еда есть, но не хватает» списывает остаток и
  считает полную `amount_per_type` в `total_consumed` (C-quirk — дословно);
- `cityResourceCalculateWarehouseStocks`: два отдельных прохода по зданиям
  (сначала road access складов, потом учёт частей) — порядок важен.

### D9: `Int` везде

Соглашение проекта: `Int` для всех C-целочисленных типов; состояние зданий —
`b.state == BuildingState.IN_USE.value` (Int-сравнение, прецедент — change
050); индексы массивов ресурсов — `resource: Int` (значение enum
`ResourceType`), как в существующих заглушках.

### D10: Маркер `original/src/city/resource.done`

Создаётся пустым после зелёной компиляции — единственная правка в
`original/` (правило задачи 8). Проверка «маркера нет» — таска 1.1.

## Risks / Trade-offs

- [Nullable `data.granary` при переносе `calculate_available_food`] →
  `GranaryData?` обрабатывается через safe-call; занятое зернохранилище
  всегда инициализирует `GranaryData` (`building/Building.kt:810`) —
  поведение совпадает с C.
- [Заглушка `empireCanExportResource` искажает цикл статусов торговли] →
  последствие детерминировано (EXPORT → NONE) и зафиксировано в KDoc;
  снимается переносом `empire/city.c`.
- [Заглушки `calcPercentage`/`calcBound`/`calcAdjustWithPercentage`/
  `mapHasRoadAccess*` возвращают 0/identity] → расчётные ветки
  (`understaffed`, `food_needed_per_month`, road access) «вырождены» до
  переноса соответствующих модулей — принятое ограничение всех porting-
  change-ов, фиксируется в KDoc.
- [Перепись `Resource.kt` ломает потребителей] → имена и сигнатуры 13
  существующих функций сохраняются (D5 — в том числе `Int`-возврат
  `cityResourceTradeStatus`); компиляция проверяет всех 8 файлов-потребителей.
- [Enum `ResourceType` поднимается к началу файла (D2)] → это
  перемещение в пределах одного файла; импорты потребителей
  (`com.bsl90.exp.julius.city.ResourceType`) не меняются.

## Migration Plan

1. Таски 1.1–1.2 — проверки маркера и состояния файла (read-only).
2. Таски 2.1–2.3 — проверка зависимостей и две заглушки
   (`empire/City.kt`, `game/Tutorial.kt`).
3. Таска 3.1 — перепись `city/Resource.kt` (один файл, 377 строк C < 500 —
   дробление на таски по сущностям не требуется, правило задачи 3).
4. Таски 4.1–4.2 — `mvn compile` и маркер `resource.done`.

Откат: `git checkout` трёх Kotlin-файлов + удаление маркера (маркер —
единственный новый файл в `original/`).

## Open Questions

Нет — все зависимости проверены по коду, недостающие две функции
заглушаются (D6, D7).