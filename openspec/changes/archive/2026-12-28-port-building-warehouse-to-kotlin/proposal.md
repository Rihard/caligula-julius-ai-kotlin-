# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `building/warehouse.c` (+ `warehouse.h`) — логика складов:
учёт загрузок (`loads_stored`) по 8 частям склада (`building_next`),
добавление/снятие ресурсов со складов города, изображение ячейки склада,
импорт/экспорт через торговые цены, подбор склада для хранения и получения
ресурса кладовщиком и определение задачи кладовщика (получить ресурс,
доставить оружие в казармы, сырьё в мастерские, еду в зернохранилище,
вывезти при `empty_all`). Kotlin-файл `building/Warehouse.kt`
**существует, но является заглушкой**: константы `WAREHOUSE_TASK_NONE/
GETTING`, `data class WarehouseWorkerTaskResult` и три функции
(`buildingWarehousesRemoveResource` — всегда 0,
`buildingWarehouseDetermineWorkerTask` — всегда `WAREHOUSE_TASK_NONE`,
`buildingWarehouseGetAmount` — всегда 0,
`buildingWarehouseRemoveResourceCurse` — no-op) помечены в KDoc
«**заглушка**»; остальные 10 публичных функций и 3 static-хелпера модуля не
перенесены. Маркера `warehouse.done` в `original/src/building/` нет.
Потребители уже есть: `Construction.kt` (`buildingWarehousesRemoveResource`
для мрамора — сейчас всегда 0), `Granary.kt` (`buildingWarehouseGetAmount`,
`buildingWarehouseRemoveResourceCurse` при проклятии), `Market.kt`
(`buildingWarehouseGetAmount`), `Figure.kt`
(`buildingWarehouseDetermineWorkerTask`). C-вызывающие
`figuretype/cartpusher.c`, `figuretype/trader.c`, `figuretype/docker.c`,
`figuretype/market.c`, `city/festival.c`, `window/building_info.c`,
`window/building/distribution.c`, `game/undo.c`, `scenario/request.c` ещё не
портированы. В отличие от предыдущих портов модулей `building/`, у модуля
есть **незакрытые зависимости**: 11 функций и 1 поле `Building` отсутствуют
в Kotlin-реализации (см. Impact).

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/building/Warehouse.kt`
  (заглушка → полный порт): `warehouse.c` + `warehouse.h` в одном файле —
  константы `WAREHOUSE_ROOM/FULL/SOME_ROOM` и `WAREHOUSE_TASK_NONE/GETTING/
  DELIVERING` (из `.h`), `data class WarehouseWorkerTaskResult` (остаётся как
  есть), `data class WarehouseForStoringResult` (новый — два выхода C-
  функции `building_warehouse_for_storing`), 13 публичных функций в C-порядке
  и 3 `private fun` static-хелперов (`determineGranaryAcceptFoods`,
  `determineGranaryGetFoods`, `containsNonStockpiledFood`) — с
  KDoc-документацией каждого объявления.
- Заглушки недостающих зависимостей (по одной на файл-владелец):
  - `city/Resource.kt` — `cityResourceAddToWarehouse`,
    `cityResourceRemoveFromWarehouse`, `cityResourceLastUsedWarehouse`,
    `cityResourceSetLastUsedWarehouse`, `cityResourceHasWorkshopWithRoom`;
  - `city/Finance.kt` — `cityFinanceProcessImport`,
    `cityFinanceProcessExport`;
  - `game/Tutorial.kt` — `tutorialOnAddToWarehouse`;
  - `game/Resource.kt` — константа `RESOURCE_IMAGE_STORAGE` и
    `resourceImageOffset`;
  - `core/Image.kt` — константа `GROUP_BUILDING_WAREHOUSE_STORAGE_FILLED`;
  - `empire/TradePrices.kt` — **новый файл**: `tradePriceBuy`,
    `tradePriceSell`;
  - `building/Building.kt` — поле `subtypeWarehouseResourceId` (union-алиас
    `subtype.warehouse_resource_id`, по прецеденту отдельных полей
    `subtypeHouseLevel` и т.п.).
- Маркер `original/src/building/warehouse.done` — пустой файл-маркер
  обработки (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `building-warehouse`: поведение модуля складов — информация о свободном
  месте склада (`buildingWarehouseGetSpaceInfo`), количество ресурса на
  складе (`buildingWarehouseGetAmount`), добавление ресурса в часть склада
  (`buildingWarehouseAddResource`), снятие ресурса со склада
  (`buildingWarehouseRemoveResource`, `buildingWarehouseRemoveResourceCurse`),
  изображение ячейки склада (`buildingWarehouseSpaceSetImage`), импорт/экспорт
  через торговые цены (`buildingWarehouseSpaceAddImport`,
  `buildingWarehouseSpaceRemoveExport`), массовые операции над складами города
  (`buildingWarehousesAddResource`, `buildingWarehousesRemoveResource`),
  подбор склада для хранения/получения (`buildingWarehouseForStoring`,
  `buildingWarehouseForGetting`) и определение задачи кладовщика
  (`buildingWarehouseDetermineWorkerTask` + static-хелперы зернохранилищ).

### Modified Capabilities

Нет. Потребители (`building-construction` — `buildingWarehousesRemoveResource`;
`building-granary` — `buildingWarehouseGetAmount`,
`buildingWarehouseRemoveResourceCurse`; `building-market` —
`buildingWarehouseGetAmount`; `building-figure` —
`buildingWarehouseDetermineWorkerTask`) только вызывают функции модуля;
после порта они получают реальные значения вместо заглушек — это и есть цель
порта, требования их спеков не меняются. Заглушки зависимостей
(`city/Resource.kt`, `city/Finance.kt`, `game/Tutorial.kt`, `game/Resource.kt`,
`core/Image.kt`, `empire/TradePrices.kt`, `building/Building.kt`) — файлы
других модулей; их спеки не меняются (спеки `building-core` и др. описывают
поведение своих модулей, а не набор функций-заглушек).

## Impact

- `src/main/kotlin/com/bsl90/exp/julius/building/Warehouse.kt` —
  переписывается (заглушка → полный порт, один файл).
- `src/main/kotlin/com/bsl90/exp/julius/city/Resource.kt` — 5 функций-
  заглушек (складские счётчики и last-used-warehouse).
- `src/main/kotlin/com/bsl90/exp/julius/city/Finance.kt` — 2 функции-заглушки
  (process import/export).
- `src/main/kotlin/com/bsl90/exp/julius/game/Tutorial.kt` — 1 функция-
  заглушка (`tutorialOnAddToWarehouse`).
- `src/main/kotlin/com/bsl90/exp/julius/game/Resource.kt` — константа
  `RESOURCE_IMAGE_STORAGE` + функция-заглушка `resourceImageOffset`.
- `src/main/kotlin/com/bsl90/exp/julius/core/Image.kt` — константа
  `GROUP_BUILDING_WAREHOUSE_STORAGE_FILLED = 84`.
- `src/main/kotlin/com/bsl90/exp/julius/empire/TradePrices.kt` — новый файл:
  2 функции-заглушки (`tradePriceBuy`, `tradePriceSell`).
- `src/main/kotlin/com/bsl90/exp/julius/building/Building.kt` — поле
  `subtypeWarehouseResourceId` (union-алиас `subtype`).
- `original/src/building/warehouse.done` — новый пустой маркер.
- Зависимости, используемые как есть: `buildingGet`/`buildingMain`/
  `buildingNext`/`MAX_BUILDINGS` (`building/Building.kt`), поля `Building`
  (`loadsStored`, `gridOffset`, `numWorkers`, `hasRoadAccess`,
  `distanceFromEntry`, `roadNetworkId`, `roadAccessX/Y`, `granary.
  resourceStored`, `storageId`, `state`, `type`), `BuildingState.INUSE`
  (`building/BuildingState.kt`), `BuildingType` (`GRANARY`, `WAREHOUSE`,
  `WAREHOUSE_SPACE`, `BARRACKS`; `building/Type.kt`), `buildingStorageGet` +
  `BUILDING_STORAGE_STATE_GETTING/NOT_ACCEPTING` (`building/Storage.kt`),
  `modelGetBuilding` + `laborers` (`building/Model.kt`), `buildingCountActive`
  (`building/Count.kt`), `cityResourceIsStockpiled`/`cityResourceCount`
  (`city/Resource.kt`), `ResourceType` (`city/Resource.kt`), `RESOURCE_MIN`/
  `RESOURCE_MAX_FOOD`/`WORKSHOP_NONE`/`resourceToWorkshopType`/
  `resourceIsFood` (`game/Resource.kt`), `Calc.calcPercentage`/
  `calcDistanceWithPenalty` (`core/Calc.kt`), `imageGroup` (`core/Image.kt`),
  `mapImageSet` (`map/MapImage.kt`), `MapPoint`/`mapPointStoreResult`
  (`map/Point.kt`), `mapHasRoadAccess` (`map/RoadAccess.kt`),
  `scenarioPropertyRomeSuppliesWheat` (`scenario/Property.kt`),
  `cityMilitaryHasLegionaryLegions` (`city/Military.kt`),
  `cityBuildingsGetBarracks` (`city/Buildings.kt`).
- Наблюдаемое поведение потребителей меняется:
  `buildingWarehousesRemoveResource` снимает реальный мрамор (было 0),
  `buildingWarehouseGetAmount` — реальные загрузки (было 0),
  `buildingWarehouseRemoveResourceCurse` — реально снимает ресурсы при
  проклятии (было no-op), `buildingWarehouseDetermineWorkerTask` — реальная
  задача кладовщика (было `WAREHOUSE_TASK_NONE`).
- Тесты не пишутся — критерий приёмки: успешная компиляция.