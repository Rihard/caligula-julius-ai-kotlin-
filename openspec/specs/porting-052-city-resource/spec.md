# porting-052-city-resource Specification

## Purpose

Модуль городских ресурсов Julius — счётчики ресурсов города (склады,
мастерские, статусы торговли, экспорт, запасание, консервация), расчёт
складских остатков и остатков мастерских по зданиям с учётом road access,
списки доступных ресурсов и продовольствия, расчёт продовольствия
(зернохранилища, потребность, месяцы снабжения, сценарная поставка пшеницы
Римом) и потребление еды домами — порт модуля `city/resource.c` (+
`city/resource.h`) на Kotlin.

## Requirements

### Requirement: Файл модуля `city/Resource.kt`

Весь модуль `city/resource.c` + `city/resource.h` SHALL жить в одном
Kotlin-файле `city/Resource.kt` (перепись файла-заглушки): KDoc
файла-заголовка → `data class ResourceList` → enum `ResourceType`
(сохраняется) → private-состояние `available` → 30 публичных top-level `fun`
в C-порядке `resource.c:19–377`, 1 static-хелпер — `private fun` на своём
месте в C-порядке. Состояние модуля — только через `cityData.resource` и
private-списки `available`.

#### Scenario: Состав файла

- **WHEN** прочитан `city/Resource.kt`
- **THEN** файл содержит `data class ResourceList`, enum `ResourceType`,
  private-состояние `available`, 30 публичных функций в C-порядке и
  `private fun calculateAvailableFood` на месте в C-порядке (между
  `cityResourceDetermineAvailable` и
  `cityResourceCalculateFoodStocksAndSupplyWheat`); других файлов модуля не
  создаётся; содержимое `.c` и `.h` — в одном файле

#### Scenario: Файл переписан, без заглушек

- **WHEN** прочитан `city/Resource.kt` после переноса
- **THEN** ни одна функция модуля не помечена **заглушкой** в KDoc; все 30
  публичных функций и хелпер имеют реальные тела (прежние 12 функций-заглушек
  заменены; enum `ResourceType` сохранён без изменений значений)

### Requirement: Структура `ResourceList`

Модуль SHALL определить `data class ResourceList` — порт `resource_list` из
`resource.h:7–10`: поле `size: Int` и `items: IntArray(RESOURCE_MAX)`.
Структура используется и для списка доступных ресурсов, и для списка
доступных продовольствий.

#### Scenario: Значения по умолчанию

- **WHEN** создан `ResourceList()`
- **THEN** `size = 0`, `items` — массив нулей длины `RESOURCE_MAX`
  (`resource.h:7–10`)

### Requirement: Состояние доступных ресурсов

Модуль SHALL определить private-состояние `available` — порт статической
структуры `resource.c:14–17`: два `ResourceList` (доступные ресурсы и
доступные продовольствия), доступные через `cityResourceGetAvailable()`
(`:24–27`) и `cityResourceGetAvailableFoods()` (`:29–32`).

#### Scenario: Доступ к спискам

- **WHEN** вызваны `cityResourceGetAvailable()` и
  `cityResourceGetAvailableFoods()`
- **THEN** возвращены ссылки на те же два private-списка `available`, что
  заполняет `cityResourceDetermineAvailable()` (`resource.c:24–32`)

### Requirement: Геттеры и сеттеры счётчиков ресурсов

Модуль SHALL определить прямые чтения/записи `cityData.resource`:
`cityResourceCount`, `cityResourceMultipleWineAvailable`,
`cityResourceFoodTypesAvailable`, `cityResourceFoodStored`,
`cityResourceFoodNeeded`, `cityResourceFoodSupplyMonths`,
`cityResourceFoodPercentageProduced`, `cityResourceOperatingGranaries`,
`cityResourceLastUsedWarehouse`, `cityResourceSetLastUsedWarehouse` и
`cityResourceHasWorkshopWithRoom` (порт `resource.c:19–77,141–144`).

#### Scenario: Чтение счётчика ресурса

- **WHEN** `cityData.resource.storedInWarehouses[RESOURCE_WHEAT] = 30` и
  вызван `cityResourceCount(ResourceType.WHEAT.value)`
- **THEN** возвращено 30 (`resource.c:19–22`)

#### Scenario: Второй сорт вина

- **WHEN** `wineTypesAvailable = 2` и вызван
  `cityResourceMultipleWineAvailable()`; затем `wineTypesAvailable = 1`
- **THEN** в первом случае возвращено 1 (true), во втором — 0 (false)
  (`resource.c:34–37`)

#### Scenario: Запись последнего склада

- **WHEN** вызван `cityResourceSetLastUsedWarehouse(5)`, затем
  `cityResourceLastUsedWarehouse()`
- **THEN** возвращено 5 (`resource.c:69–77`)

### Requirement: Статусы торговли ресурсом

Модуль SHALL определить `cityResourceTradeStatus(resource)` (порт
`:79–82` — `tradeStatus[resource]`, возвращается как `Int`),
`cityResourceCycleTradeStatus(resource)` (`:84–102` — инкремент со сбросом
после `TRADE_STATUS_EXPORT`, деградация `IMPORT`/`EXPORT` при недоступности
импорта/экспорта, сброс `stockpiled` при итоговом `EXPORT`),
`cityResourceExportOver(resource)` (`:104–107`) и
`cityResourceChangeExportOver(resource, change)` (`:109–112` —
`calcBound(..., 0, 100)`).

#### Scenario: Цикл статусов торговли

- **WHEN** вызван `cityResourceCycleTradeStatus(RESOURCE_WHEAT)` при
  `tradeStatus = TRADE_STATUS_NONE` и `empireCanImportResource = 0`
- **THEN** статус увеличен до `TRADE_STATUS_IMPORT`, затем деградировал до
  `TRADE_STATUS_EXPORT` (`resource.c:84–94`)

#### Scenario: Экспорт сбрасывает запасание

- **WHEN** цикл привёл статус к `TRADE_STATUS_EXPORT` при
  `stockpiled[resource] = 1`
- **THEN** `stockpiled[resource] = 0` (`resource.c:99–101`)

#### Scenario: Изменение экспорта сверх нормы

- **WHEN** `exportOver[resource] = 90` и вызван
  `cityResourceChangeExportOver(resource, 20)`, затем `change = −200`
- **THEN** после первого вызова 100, после второго — 0 (`calcBound`,
  `resource.c:109–112`)

### Requirement: Запасание и консервация ресурсов

Модуль SHALL определить `cityResourceIsStockpiled(resource)` (порт
`:114–117` — `stockpiled[resource] != 0`, возвращается `Boolean` —
существующая сигнатура заглушки, потребители используют её в `if`/`!`),
`cityResourceToggleStockpiled(resource)` (`:119–129` — включение
со сбросом `TRADE_STATUS_EXPORT` → `TRADE_STATUS_NONE`, выключение — в 0),
`cityResourceIsMothballed(resource)` (`:131–134`) и
`cityResourceToggleMothballed(resource)` (`:136–139` — инверсия 0/1).

#### Scenario: Включение запасания снимает экспорт

- **WHEN** `stockpiled[resource] = 0`, `tradeStatus[resource] =
  TRADE_STATUS_EXPORT` и вызван `cityResourceToggleStockpiled(resource)`
- **THEN** `stockpiled[resource] = 1`, `tradeStatus[resource] =
  TRADE_STATUS_NONE` (`resource.c:119–129`)

#### Scenario: Инверсия консервации

- **WHEN** `mothballed[resource] = 0` и вызван
  `cityResourceToggleMothballed(resource)`, затем повторный вызов
- **THEN** после первого вызова 1, после второго — 0 (`resource.c:136–139`)

### Requirement: Счётчики зернохранилищ и складов

Модуль SHALL определить `cityResourceAddProducedToGranary(amount)` (порт
`:146–149` — `foodProducedThisMonth += amount`),
`cityResourceRemoveFromGranary(food, amount)` (`:151–154` —
`granaryFoodStored[food] -= amount`), `cityResourceAddToWarehouse(resource,
amount)` (`:156–160` — `spaceInWarehouses -= amount`, `storedInWarehouses +=
amount`) и `cityResourceRemoveFromWarehouse(resource, amount)` (`:162–166` —
обратные операции).

#### Scenario: Добавление на склад

- **WHEN** `spaceInWarehouses[resource] = 10`, `storedInWarehouses[resource] =
  5` и вызван `cityResourceAddToWarehouse(resource, 4)`
- **THEN** `spaceInWarehouses = 6`, `storedInWarehouses = 9` (`resource.c:
  156–160`)

### Requirement: Расчёт складских остатков

Модуль SHALL определить `cityResourceCalculateWarehouseStocks()` (порт
`:168–203`): обнуление счётчиков; первый проход — `hasRoadAccess` занятых
складов (`BUILDING_WAREHOUSE`: 1/2/0); второй проход — учёт частей
`BUILDING_WAREHOUSE_SPACE` с road access родительского склада в
`storedInWarehouses`/`spaceInWarehouses` (при `subtypeWarehouseResourceId != 0`
— `loadsStored` и `4 − loadsStored`, иначе `spaceInWarehouses[RESOURCE_NONE]
+= 4`).

#### Scenario: Остатки склада с road access

- **WHEN** вызвана функция при занятом складе с `hasRoadAccess = 1` и части
  склада `subtypeWarehouseResourceId = RESOURCE_WHEAT`, `loadsStored = 2`
- **THEN** `storedInWarehouses[WHEAT] += 2`, `spaceInWarehouses[WHEAT] += 2`
  (`resource.c:185–202`)

#### Scenario: Пустая часть склада

- **WHEN** часть склада с `hasRoadAccess` родительского склада имеет
  `subtypeWarehouseResourceId = 0`
- **THEN** `spaceInWarehouses[RESOURCE_NONE] += 4` (`resource.c:198–200`)

#### Scenario: Склад без road access

- **WHEN** родительский склад получил `hasRoadAccess = 0`
- **THEN** его части не учитываются в остатках (`resource.c:191–201`)

### Requirement: Список доступных ресурсов

Модуль SHALL определить `cityResourceDetermineAvailable()` (порт
`:205–229`): обнуление обоих списков; первый список — ресурсы
`RESOURCE_MIN..RESOURCE_MAX − 1`, доступные при
`empireCanProduceResource || empireCanImportResource || (RESOURCE_MEAT &&
scenarioBuildingAllowed(BUILDING_WHARF))`; второй список — продовольствия
`RESOURCE_MIN_FOOD..RESOURCE_MAX_FOOD − 1` с пропуском `RESOURCE_OLIVES` и
`RESOURCE_VINES` по тем же условиям.

#### Scenario: Фильтрация продовольствия

- **WHEN** вызвана функция при `empireCanProduceResource(RESOURCE_OLIVES) = 1`
  и `empireCanProduceResource(RESOURCE_WHEAT) = 1`
- **THEN** список продовольствия содержит только пшеницу (оливки пропущены
  явно), список ресурсов содержит оба (`resource.c:214–228`)

#### Scenario: Мясо без причала

- **WHEN** `empireCanProduceResource(RESOURCE_MEAT) = 0`,
  `empireCanImportResource(RESOURCE_MEAT) = 0` и
  `scenarioBuildingAllowed(BUILDING_WHARF) = 0`
- **THEN** `RESOURCE_MEAT` не попадает ни в один список (`resource.c:216,225`)

### Requirement: Расчёт продовольствия

Модуль SHALL определить private-хелпер `calculateAvailableFood()` (порт
`:231–295` — проход по занятым `BUILDING_GRANARY` с road access: пороги
работников 100/50%, перенос еды, `tutorialOnFilledGranary()` при
`amountStored > 400`, расчёт `foodNeededPerMonth`/`foodSupplyMonths`,
сценарная ветка «Рим поставляет пшеницу») и публичную
`cityResourceCalculateFoodStocksAndSupplyWheat()` (`:297–308` — вызов
хелпера + `inventory[INVENTORY_WHEAT] = 200` у занятых `BUILDING_MARKET`
при сценарной ветке).

#### Scenario: Недогруженное зернохранилище

- **WHEN** хелпер выполнен при занятом зернохранилище с road access и
  `numWorkers`, дающим `calcPercentage = 60`
- **THEN** `granaries.understaffed++` и `granaries.operating++` (порог 50
  пройден), еда перенесена в `granaryFoodStored` (`resource.c:251–269`)

#### Scenario: Зернохранилище без работников

- **WHEN** хелпер выполнен при зернохранилище с `calcPercentage = 40` и
  сохранённой едой
- **THEN** `granaries.notOperating++`, `notOperatingWithFood++`, еда не
  перенесена (`resource.c:260–264`)

#### Scenario: Пшеница из Рима

- **WHEN** `scenarioPropertyRomeSuppliesWheat() = 1` и вызвана
  `cityResourceCalculateFoodStocksAndSupplyWheat()` при занятом рынке
- **THEN** `foodTypesAvailable = 1`, `foodSupplyMonths = 12`,
  `inventory[INVENTORY_WHEAT] = 200` у рынка (`resource.c:291–294,300–307`)

### Requirement: Расчёт остатков мастерских

Модуль SHALL определить `cityResourceCalculateWorkshopStocks()` (порт
`:310–333`): обнуление `storedInWorkshops`/`spaceInWorkshops` для 6 типов
мастерских; проход по занятым зданиям с `buildingIsWorkshop` —
`hasRoadAccess` (1 при полном доступе, иначе 0), при доступе —
`room = max(0, 2 − loadsStored)` в `spaceInWorkshops[workshopType]` и
`loadsStored` в `storedInWorkshops[workshopType]` (`workshopType` —
union-алиас `subtypeHouseLevel`).

#### Scenario: Свободное место мастерской

- **WHEN** вызвана функция при занятой мастерской с road access и
  `loadsStored = 1`
- **THEN** `spaceInWorkshops[workshopType] += 1`,
  `storedInWorkshops[workshopType] += 1` (`resource.c:316–332`)

#### Scenario: Переполненная мастерская

- **WHEN** мастерская с road access имеет `loadsStored = 3`
- **THEN** `room = 0` (не −1), в `spaceInWorkshops` добавлено 0 (`resource.c:
  324–327`)

### Requirement: Потребление еды

Модуль SHALL определить `cityResourceConsumeFood()` (порт `:335–377`):
вызов `calculateAvailableFood()`; сброс `foodTypesEaten` и
`cityData.unused.unknown00c0`; проход по занятым домам —
`amountPerType = calcAdjustWithPercentage(housePopulation, 50)`; при
`scenarioPropertyRomeSuppliesWheat()` — пшеница из инвентаря, иначе
списание по типам еды до `numTypes`; в конце — `foodConsumedLastMonth =
totalConsumed`, перенос `foodProducedThisMonth` в `foodProducedLastMonth`
и сброс.

#### Scenario: Потребление дома

- **WHEN** вызвана функция при занятом доме с `housePopulation = 20`,
  `foodTypes = 2`, едой в инвентаре и `scenarioPropertyRomeSuppliesWheat() = 0`
- **THEN** `amountPerType = 10`, по 5 единиц на каждый тип (при
  `numTypes = 2`), `numFoods` увеличен на каждый израсходованный тип
  (`resource.c:341–373`)

#### Scenario: Пшеница из Рима в доме

- **WHEN** вызвана функция при `scenarioPropertyRomeSuppliesWheat() = 1`
- **THEN** `foodTypesEaten = 1`, `foodTypesAvailable = 1`,
  `inventory[INVENTORY_WHEAT] = amountPerType`, `numFoods = 1` (`resource.c:
  350–354`)

#### Scenario: Перенос произведённого продовольствия

- **WHEN** после прохода домов `foodProducedThisMonth = 100`
- **THEN** `foodProducedLastMonth = 100`, `foodProducedThisMonth = 0`
  (`resource.c:374–376`)

### Requirement: Зависимости модуля

Модуль SHALL опираться на существующие зависимости (`cityData`/
`CityDataResource`, `buildingGet`/`buildingMain`/`MAX_BUILDINGS`, поля
`Building`, `buildingIsWorkshop`, `modelGetBuilding`/`modelGetHouse`,
`mapHasRoadAccess*`, `empireCan*Resource`, `scenarioBuildingAllowed`,
`scenarioPropertyRomeSuppliesWheat`, `calc*`, константы и enum-типы) и
2 новых заглушки (0/no-op): `empireCanExportResource()` в `empire/City.kt`
и `tutorialOnFilledGranary()` в `game/Tutorial.kt`.

#### Scenario: Состав зависимостей

- **WHEN** прочитаны владельцы зависимостей модуля
- **THEN** `cityData` — `city/DataPrivate.kt:1777`; `CityDataResource` —
  `:1212` (+ `Granaries` `:1282`); `buildingGet`/`buildingMain`/
  `MAX_BUILDINGS` — `building/Building.kt:678,690,60`; `buildingIsWorkshop` —
  `building/Industry.kt:79`; `modelGetBuilding`/`modelGetHouse` —
  `building/Model.kt:369,383`; `mapHasRoadAccess`/`mapHasRoadAccessGranary` —
  `map/RoadAccess.kt:30,72`; `empireCanImportResource`/
  `empireCanProduceResource` — `empire/City.kt:27,47`; `scenarioBuildingAllowed`
  — `scenario/Building.kt:33`; `scenarioPropertyRomeSuppliesWheat` —
  `scenario/Property.kt:76`; `calcPercentage`/`calcBound`/
  `calcAdjustWithPercentage` — `core/Calc.kt:16,134,156`; `empireCanExportResource`
  — `empire/City.kt` (новая заглушка); `tutorialOnFilledGranary` —
  `game/Tutorial.kt` (новая заглушка); список `#include` `resource.c` (11
  заголовков) сверен с фактическими зависимостями

#### Scenario: Последствие заглушек

- **WHEN** `cityResourceCycleTradeStatus` и `cityResourceDetermineAvailable`
  вызваны при заглушках (все `empire*` возвращают 0)
- **THEN** статусы торговли деградируют `IMPORT` → `EXPORT` → `NONE` за
  последовательные циклы; в список доступных попадают только производимые
  ресурсы (+ мясо при причале); `tutorialOnFilledGranary` — no-op;
  последствие зафиксировано в KDoc модуля

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления модуля: файла-заголовка
(каким C-модулям соответствует), каждой функции (C-имя, `@param`/`@return`,
нетривиальные детали — пороги 100/50/400, сценарная ветка пшеницы,
union-алиасы `subtype`), структуры `ResourceList`, private-состояния
`available` и значений enum `ResourceType`.

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Resource.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами или результатом — `@param`/`@return`; расхождения с C (если
  допущены) записаны

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/resource.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/resource.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `resource.done`
