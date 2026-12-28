# Design

## Context

См. proposal.md — Why. Аудит Kotlin-реализации (проверен по коду):

**Уже есть — использовать как есть:**
- `building/Warehouse.kt` — **заглушка**: константы `WAREHOUSE_TASK_NONE =
  -1`/`WAREHOUSE_TASK_GETTING = 0`, `data class WarehouseWorkerTaskResult
  (task, resource)` (прецедент `map/WaterOrientationResult` — два выхода C
  объединены в data class) и три функции-заглушки:
  `buildingWarehousesRemoveResource` (всегда 0),
  `buildingWarehouseDetermineWorkerTask` (всегда `WAREHOUSE_TASK_NONE`),
  `buildingWarehouseGetAmount` (всегда 0),
  `buildingWarehouseRemoveResourceCurse` (no-op);
- `building/Building.kt`: `buildingGet` (665), `buildingMain` (677),
  `buildingNext` (696), `MAX_BUILDINGS = 2000`; поля `Building`: `loadsStored`
  (224), `gridOffset` (116), `numWorkers` (230), `hasRoadAccess` (239),
  `distanceFromEntry` (182), `roadNetworkId` (164), `roadAccessX/Y` (191/194),
  `granary.resourceStored` (`GranaryData`, 392), `storageId`, `state`, `type`,
  `id`, `x`, `y`; union-алиасы `subtype` — отдельные поля
  `subtypeHouseLevel`/`subtypeFortFigureType`/`subtypeOrientation`/
  `subtypeNativeMeetingCenterId` (расхождение наложения задокументировано в
  KDoc файла);
- `building/BuildingState.kt`: `BuildingState.INUSE`; `RESOURCE_MAX = 16`;
- `building/Type.kt`: `BuildingType.GRANARY(71)`, `WAREHOUSE(72)`,
  `WAREHOUSE_SPACE(73)`, `BARRACKS(95)`, `WHARF(76)`;
- `building/Storage.kt`: `buildingStorageGet`, `BUILDING_STORAGE_STATE_
  ACCEPTING/NOT_ACCEPTING/GETTING`, `BuildingStorage.resourceState/emptyAll`;
- `building/Model.kt`: `modelGetBuilding(type).laborers`;
- `building/Count.kt`: `buildingCountActive(type)`;
- `city/Resource.kt`: `cityResourceIsStockpiled`, `cityResourceCount`
  (заглушки, но перенесённые), `enum class ResourceType` (NONE/WHEAT/
  VEGETABLES/FRUIT/MEAT/WEAPONS и др.);
- `game/Resource.kt`: `RESOURCE_MIN = 1`, `RESOURCE_MAX_FOOD = 7`,
  `WORKSHOP_NONE`, `resourceToWorkshopType`, `resourceIsFood` (полный перенос
  чистой функции — прецедент для `resourceImageOffset`);
- `core/Calc.kt`: `Calc.calcPercentage` (в `object Calc`),
  `calcDistanceWithPenalty`;
- `core/Image.kt`: `imageGroup` (заглушка), `GROUP_BUILDING_WAREHOUSE = 82`,
  `GROUP_BUILDING_WAREHOUSE_STORAGE_EMPTY = 83`;
- `map/MapImage.kt`: `mapImageSet` (заглушка); `map/Point.kt`: `MapPoint`,
  `mapPointStoreResult`; `map/RoadAccess.kt`: `mapHasRoadAccess(x, y, size,
  road: MapPoint?)` (заглушка);
- `scenario/Property.kt`: `scenarioPropertyRomeSuppliesWheat`;
  `scenario/Building.kt`: `scenarioBuildingAllowed` (заглушка, всегда 1);
- `city/Military.kt`: `cityMilitaryHasLegionaryLegions`;
  `city/Buildings.kt`: `cityBuildingsGetBarracks`;
- потребители: `Construction.kt:1247` (`buildingWarehousesRemoveResource(
  MARBLE, 2)`), `Granary.kt:851,875` (`buildingWarehouseGetAmount`,
  `buildingWarehouseRemoveResourceCurse`), `Market.kt:195`
  (`buildingWarehouseGetAmount`), `Figure.kt:304`
  (`buildingWarehouseDetermineWorkerTask`).

**Состояние порта:**
- `building/Warehouse.kt` — заглушка → переписывается;
- `original/src/building/warehouse.done` — отсутствует → продолжаем.

**Недостающие зависимости (аудит по `grep` — отсутствуют во всём `src/`):**
- `city/resource.c`: `city_resource_last_used_warehouse` (69),
  `city_resource_set_last_used_warehouse` (74),
  `city_resource_has_workshop_with_room` (141),
  `city_resource_add_to_warehouse` (156),
  `city_resource_remove_from_warehouse` (162) → `city/Resource.kt`;
- `city/finance.c`: `city_finance_process_import` (47),
  `city_finance_process_export` (53) → `city/Finance.kt`;
- `game/tutorial.c`: `tutorial_on_add_to_warehouse` (211) → `game/Tutorial.kt`;
- `game/resource.c`: `resource_image_offset` (6–19) + enum
  `resource_image_type` (`RESOURCE_IMAGE_STORAGE = 0`, `game/resource.h:65`)
  → `game/Resource.kt`;
- `core/image_group.h:87`: `GROUP_BUILDING_WAREHOUSE_STORAGE_FILLED = 84`
  → `core/Image.kt`;
- `empire/trade_prices.c`: `trade_price_buy` (24), `trade_price_sell` (29) →
  **новый файл** `empire/TradePrices.kt`;
- `building/building.h:24`: union-поле `subtype.warehouse_resource_id` →
  поле `subtypeWarehouseResourceId` в `building/Building.kt`.

**Особенности C-модуля:**
- склад — цепочка из 9 зданий: главный + 8 частей (`buildingNext`); обход
  всегда `for (i = 0; i < 8; i++) space = building_next(space)`;
- `building_warehouse_for_storing` — два выходных параметра: `int
  *understaffed` (может быть NULL — C-вызывающий `cartpusher.c:385` передаёт 0)
  и `map_point *dst`;
- `building_warehouse_determine_worker_task` — выходной параметр `int
  *resource` (уже покрыт `WarehouseWorkerTaskResult` в заглушке);
- три static-хелпера: `determine_granary_accept_foods`,
  `determine_granary_get_foods`, `contains_non_stockpiled_food`;
- `building_warehouse_for_storing:292`: `building_main(building_get(0))` при
  `min_building_id = 0` — C-особенность (sentinel-здание 0), сохраняется;
- `building_warehouses_add/remove_resource` — round-robin обход зданий с
  last-used-warehouse и переходом на 1 при достижении `MAX_BUILDINGS`;
- `building_warehouse_remove_resource` возвращает остаток `amount` (сколько
  ещё нужно снять), а `building_warehouses_remove_resource` — снятое
  (`amount − amount_left`).

## Goals / Non-Goals

**Goals:**
- Точный перенос `warehouse.c` + `warehouse.h` в один Kotlin-файл: 13
  публичных функций в C-порядке, 3 `private fun` static-хелперов, константы
  из `.h`;
- Недостающие зависимости — заглушки по правилам `stubs-and-markers.md`
  (пометка «**заглушка**», C-файл, последствия), по одной на файл-владелец;
- Компилируемый проект и `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Полный перенос модулей-зависимостей (`city/resource.c`, `city/finance.c`,
  `game/tutorial.c`, `game/resource.c`, `empire/trade_prices.c`) — они
  получат реальные реализации при своих портах;
- Порт C-вызывающих `figuretype/cartpusher.c`, `figuretype/trader.c`,
  `figuretype/docker.c`, `figuretype/market.c`, `city/festival.c`,
  `window/building_info.c`, `window/building/distribution.c`, `game/undo.c`,
  `scenario/request.c`;
- Обновление KDoc-«Последствие заглушки» в `Granary.kt`/`Market.kt`/
  `Construction.kt`/`Figure.kt` — файлы других модулей (правило «одна таска —
  один файл»); чистка — при их портах/ревью;
- Байтовое наложение union `subtype` (отдельные поля — существующий
  прецедент `Building.kt`).

## Decisions

### D1: `WarehouseWorkerTaskResult` и существующие константы — остаются как есть

`data class WarehouseWorkerTaskResult(task, resource)` уже покрывает C-выход
`int *resource` функции `building_warehouse_determine_worker_task` (прецедент
`WaterOrientationResult`; `type-mapping.md`: «если выходных несколько — data
class результата»). `buildingWarehouseDetermineWorkerTask(warehouse)`
сохраняет сигнатуру (потребитель `Figure.kt` не меняется). Константы
`WAREHOUSE_TASK_NONE/GETTING` сохраняют значения; добавляются
`WAREHOUSE_TASK_DELIVERING = 1`, `WAREHOUSE_ROOM = 0`, `WAREHOUSE_FULL = 1`,
`WAREHOUSE_SOME_ROOM = 2` (из `.h`). Альтернатива — `enum class` задач:
отклонена, C-значения сравнением и `const val`-прецедент заглушки уже
зафиксированы.

### D2: `building_warehouse_for_storing` — `WarehouseForStoringResult` + `dst: MapPoint`

Два выхода C: возврат `min_building_id`, `int *understaffed` (аккумулятор,
может быть NULL) и `map_point *dst`. По `type-mapping.md` («T* — выходной
параметр → возвращаемое значение; если выходных несколько — data class
результата»): `data class WarehouseForStoringResult(val buildingId: Int, val
understaffed: Int)` — `understaffed` возвращается в результате (C-вызывающий
читает его после вызова; NULL-случай C-потребителя — это 0, что эквивалентно
игнорированию поля). `dst` остаётся параметром `MapPoint` (mutable data
class, мутируется на месте — прецеденты `mapPointStoreResult`,
`mapHasRoadAccess(x, y, size, road: MapPoint?)`). Альтернатива — параметр
`understaffed: IntArray?` (holder): отклонена, data class — документированная
конвенция проекта.

### D3: `subtype.warehouse_resource_id` → поле `subtypeWarehouseResourceId` в `Building.kt`

`Building.kt` уже represent-ит union `subtype` отдельными полями
(`subtypeHouseLevel`, `subtypeFortFigureType`, `subtypeOrientation`,
`subtypeNativeMeetingCenterId`) с документированным расхождением байтового
наложения (`type-mapping.md`: «Если ветви union используются по одной за раз
… допустимы отдельные поля. Это расхождение обязательно записывается в
KDoc»). `warehouse_resource_id` — пятое поле того же union; добавляется по
тому же прецеденту: `var subtypeWarehouseResourceId: Int = 0` рядом с
остальными алиасами, с KDoc-пометкой union. Альтернатива — holder-класс
`BuildingSubtype` с делегатами (пример `type-mapping.md`): отклонена —
переделка четырёх существующих полей и всех потребителей вышла бы далеко за
пределы одного порта.

### D4: Заглушки зависимостей — минимальные, по правилам stubs-and-markers

Каждая заглушка — в файле своего C-владельца, с пометкой «**заглушка**»,
ссылкой на C-файл и последствиями:
- `cityResourceLastUsedWarehouse()` → 0 (нетронутое состояние
  `city_data.resource.last_used_warehouse`); `cityResourceSetLastUsedWarehouse`
  → no-op;
- `cityResourceAddToWarehouse`/`cityResourceRemoveFromWarehouse` → no-op
  (счётчики `space_in_warehouses`/`stored_in_warehouses` ведутся
  `city/resource.c`); последствие: `cityResourceCount` (уже заглушка 0) не
  связан, но условие `cityResourceCount(r) − loadsStored > 4` в
  `determineWorkerTask` при заглушке даёт `0 − loadsStored > 4` = false —
  задача GETTING не выбирается; зафиксировать в KDoc;
- `cityResourceHasWorkshopWithRoom` → 0 (нет свободных мастерских —
  нетронутое состояние);
- `cityFinanceProcessImport`/`cityFinanceProcessExport` → no-op (казна
  ведётся `city/finance.c`);
- `tutorialOnAddToWarehouse` → no-op (туториал гончарного дела);
- `resourceImageOffset` → 0 (C возвращает 0, кроме мяса при разрешённом
  причале); константа `RESOURCE_IMAGE_STORAGE = 0` добавляется в
  `game/Resource.kt` (enum `resource_image_type` из `game/resource.h:64–69`
  переносится частично: только нужное значение — правило «открыть C-заголовок
  и выписать нужные объявления»);
- `GROUP_BUILDING_WAREHOUSE_STORAGE_FILLED = 84` — константа в `core/Image.kt`
  рядом с `GROUP_BUILDING_WAREHOUSE_STORAGE_EMPTY = 83`;
- `empire/TradePrices.kt` — новый файл-заглушка модуля `trade_prices.c`:
  `tradePriceBuy`/`tradePriceSell` → 0. Альтернатива — перенести таблицу
  `DEFAULT_PRICES` (16 пар) и возвращать дефолтные цены: отклонена — это
  реализация зависимого модуля «заодно» (`stubs-and-markers.md`: «Никогда не
  реализуй зависимый модуль заодно»); дефолтная таблица упомянута в KDoc.
  Последствие: импорт/экспорт по цене 0 при no-op-финансах — нейтрально.

### D5: Функции — top-level `fun`, порядок C-файла; static-хелперы — `private fun`

Все 13 публичных функций — форма 1 (top-level `fun`; состояние модуля —
в других модулях, собственного static-состояния у `warehouse.c` нет).
Имена — camelCase с сохранением префикса: `building_warehouse_get_space_info`
→ `buildingWarehouseGetSpaceInfo`. Три static-хелпера — `private fun` в том
же файле (`module-conventions.md`: «внутренние хелперы C (static) — private
fun»). Порядок объявлений (канонический): KDoc-шапка → константы `WAREHOUSE_*`
(из `.h`) → `data class WarehouseWorkerTaskResult` (как есть) → `data class
WarehouseForStoringResult` (новый) → `private fun` хелперы (`determineGranary
AcceptFoods`, `determineGranaryGetFoods`, `containsNonStockpiledFood`) →
публичные функции в порядке `.c`: `buildingWarehouseGetSpaceInfo`,
`buildingWarehouseGetAmount`, `buildingWarehouseAddResource`,
`buildingWarehouseRemoveResource`, `buildingWarehouseRemoveResourceCurse`,
`buildingWarehouseSpaceSetImage`, `buildingWarehouseSpaceAddImport`,
`buildingWarehouseSpaceRemoveExport`, `buildingWarehousesAddResource`,
`buildingWarehousesRemoveResource`, `buildingWarehouseForStoring`,
`buildingWarehouseForGetting`, `buildingWarehouseDetermineWorkerTask`.
Хелперы объявлены до первого использования в C-порядке — в C
`determine_granary_*` стоят перед `determine_worker_task` (строки 342–421),
`contains_non_stockpiled_food` — 402; в Kotlin private-функции объявляются
до публичных для читаемости (C-порядок внутри группы сохраняется).

### D6: Массив `resources[RESOURCE_MAX_FOOD]` — `IntArray`

C-параметр `int resources[RESOURCE_MAX_FOOD]` хелперов зернохранилищ —
выходной массив-аккумулятор. В Kotlin: `IntArray(RESOURCE_MAX_FOOD)` внутри
`buildingWarehouseDetermineWorkerTask`, передаётся в `private fun` (тип
`type-mapping.md`: «T* — массив + длина → IntArray»). Индексация
`resources[resource]` в `containsNonStockpiledFood` — как в C (ресурс еды
1..6 < RESOURCE_MAX_FOOD = 7, граница не нарушается).

## Risks / Trade-offs

- [Заглушка `cityResourceCount` = 0 блокирует задачу GETTING] → условие
  `cityResourceCount(r) − loadsStored > 4` всегда false до переноса
  `city/resource.c`; кладовщик не пойдёт за ресурсом. Принимается: это
  последствие уже существующей заглушки `cityResourceCount`, не нового кода;
  зафиксировать в KDoc `buildingWarehouseDetermineWorkerTask`.
- [Заглушки складских счётчиков (`add/removeToWarehouse` no-op)] → счётчики
  города не ведутся; при портах `city/resource.c` заработают сами.
  Принимается: `stubs-and-markers.md` — отсутствие зависимости норма.
- [`tradePriceBuy/Sell` = 0] → импорт/экспорт по нулевой цене. Принимается:
  `cityFinanceProcessImport/Export` — тоже no-op, эффект нейтрален;
  дефолтная таблица `DEFAULT_PRICES` — в KDoc заглушки.
- [`resourceImageOffset` = 0] → смещение мяса (40) не применяется до переноса
  `game/resource.c`; изображение ячейки для мяса — базовое. Принимается:
  `imageGroup` — тоже заглушка (всегда 0), расчёт изображения в любом случае
  декоративен до портов `core/image.c`/`map/image.c`.
- [Поле `subtypeWarehouseResourceId` не наложено байтово на остальные
  алиасы union] → расхождение с C при сериализации union-байтов. Принимается:
  существующий прецедент `Building.kt` (D3); байтовое наложение вернётся при
  переносе сериализации, читающей эти байты.
- [Изменение поведения потребителей] → `buildingWarehousesRemoveResource`
  снимает реальный мрамор (было 0), `buildingWarehouseGetAmount` — реальные
  загрузки (было 0), проклятие реально снимает ресурсы, кладовщик получает
  реальную задачу. Принимается: это цель порта.
- [Устаревшие KDoc-ссылки на заглушки в `Granary.kt`/`Market.kt`/
  `Construction.kt`/`Figure.kt`] → «Последствие заглушки» станет неточной.
  Принимается: правило «одна таска — один файл»; чистка — при портах этих
  модулей (Non-Goals).

## Migration Plan

1. Предварительные проверки: маркер `warehouse.done` отсутствует (иначе
   стоп); `Warehouse.kt` — заглушка → стратегия «переписать».
2. Зависимости и заглушки (по одному файлу на таску): `city/Resource.kt`
   (5 функций), `city/Finance.kt` (2), `game/Tutorial.kt` (1),
   `game/Resource.kt` (константа + `resourceImageOffset`), `core/Image.kt`
   (константа), `empire/TradePrices.kt` (новый файл, 2), `building/Building.kt`
   (поле `subtypeWarehouseResourceId`).
3. `building/Warehouse.kt` — полный порт (один файл, C-порядок, D1–D6).
4. `mvn compile` до зелёной сборки; маркер
   `original/src/building/warehouse.done`.
5. После выполнения — архивация change (`openspec archive`).

Откат: вернуть `Warehouse.kt` к заглушке, удалить заглушки зависимостей и
маркер (git).

## Open Questions

Нет.