# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/building/warehouse.done` — если
  файл существует, прервать работу и сообщить пользователю (модуль уже
  обработан). Верификация: команда выполнена, результат зафиксирован (файла
  нет — продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/building/Warehouse.kt`: отсутствует /
  заглушка (KDoc «заглушка») / реализован. Верификация: файл прочитан,
  стратегия для группы 3 выбрана (ожидаемо: заглушка — константы
  `WAREHOUSE_TASK_NONE/GETTING`, `WarehouseWorkerTaskResult` и четыре функции
  `buildingWarehousesRemoveResource`/`buildingWarehouseDetermineWorkerTask`/
  `buildingWarehouseGetAmount`/`buildingWarehouseRemoveResourceCurse` помечены
  «**заглушка**» → переписать, D1).

## 2. Зависимости и заглушки

Порядок — по файлам-владельцам; каждая таска проверяет наличие функции в
Kotlin-реализации и при отсутствии добавляет заглушку по правилам
`stubs-and-markers.md` (пометка «**заглушка**» в первой строке KDoc, имя
C-файла, что делает C, последствия).

- [x] 2.1 `city/Resource.kt` — проверить и при отсутствии добавить 5
  заглушек: `cityResourceLastUsedWarehouse()` → 0 (C `city/resource.c:69`);
  `cityResourceSetLastUsedWarehouse(warehouseId)` → no-op (C `resource.c:74`);
  `cityResourceHasWorkshopWithRoom(workshopType)` → 0 (C `resource.c:141`);
  `cityResourceAddToWarehouse(resource, amount)` → no-op (C `resource.c:156`);
  `cityResourceRemoveFromWarehouse(resource, amount)` → no-op (C
  `resource.c:162`). Ожидание: все пять отсутствуют (аудит design.md).
  Верификация: `grep` — каждая функция найдена в `city/Resource.kt` с KDoc-
  заглушкой; других файлов не затронуто.
- [x] 2.2 `city/Finance.kt` — проверить и при отсутствии добавить 2 заглушки:
  `cityFinanceProcessImport(price)` → no-op (C `city/finance.c:47` — казна −
  price, годовая статистика импорта); `cityFinanceProcessExport(price)` →
  no-op (C `finance.c:53` — казна + price, годовая статистика экспорта,
  удвоение при Нептуне). Верификация: `grep` — обе функции найдены в
  `city/Finance.kt` с KDoc-заглушкой.
- [x] 2.3 `game/Tutorial.kt` — проверить и при отсутствии добавить заглушку
  `tutorialOnAddToWarehouse()` → no-op (C `game/tutorial.c:211` — туториал
  гончарного дела: `pottery_made`, сообщение, обновление меню). Верификация:
  `grep` — функция найдена в `game/Tutorial.kt` с KDoc-заглушкой.
- [x] 2.4 `game/Resource.kt` — проверить и при отсутствии добавить константу
  `RESOURCE_IMAGE_STORAGE = 0` (C `game/resource.h:65`, enum
  `resource_image_type`) и заглушку `resourceImageOffset(resource, type)` → 0
  (C `game/resource.c:6–19` — 40/648/8/11 для мяса при
  `scenarioBuildingAllowed(BUILDING_WHARF)`, иначе 0; в KDoc — полная таблица
  C и последствие: смещение мяса не применяется). Верификация: `grep` —
  константа и функция найдены в `game/Resource.kt`.
- [x] 2.5 `core/Image.kt` — проверить и при отсутствии добавить константу
  `GROUP_BUILDING_WAREHOUSE_STORAGE_FILLED = 84` (C `core/image_group.h:87`)
  рядом с `GROUP_BUILDING_WAREHOUSE_STORAGE_EMPTY = 83`, с KDoc в стиле
  соседних констант. Верификация: `grep` — константа найдена в `core/Image.kt`.
- [x] 2.6 `empire/TradePrices.kt` — проверить наличие файла (отсутствует);
  создать новый файл-заглушку модуля `empire/trade_prices.c`: KDoc-шапка
  файла + `tradePriceBuy(resource)` → 0 (C `empire/trade_prices.c:24` —
  `prices[resource].buy`, таблица инициализируется `trade_prices_reset` из
  `DEFAULT_PRICES`) + `tradePriceSell(resource)` → 0 (C `trade_prices.c:29`);
  в KDoc каждой — ссылка на C-файл, дефолтная таблица и последствие (цена 0
  при no-op-финансах нейтральна, D4). Верификация: файл создан, обе функции
  в нём; других файлов не затронуто.
- [x] 2.7 `building/Building.kt` — проверить наличие поля
  `subtypeWarehouseResourceId` (отсутствует); добавить `var
  subtypeWarehouseResourceId: Int = 0` рядом с остальными union-алиасами
  `subtype` (`subtypeHouseLevel` и т.п., строки ~122–161) с KDoc-пометкой
  «short subtype.warehouse_resource_id — ресурс, хранимый в части склада» и
  ссылкой на `building/building.h:24` (D3). Верификация: `grep` — поле
  найдено в `building/Building.kt`; других файлов не затронуто.

## 3. Конвертация

- [x] 3.1 Переписать
  `src/main/kotlin/com/bsl90/exp/julius/building/Warehouse.kt` по скиллу
  `convert-c-to-kotlin`: полный перенос `warehouse.c` + `warehouse.h` в один
  файл (D5) — KDoc-шапка файла → константы `WAREHOUSE_ROOM = 0`,
  `WAREHOUSE_FULL = 1`, `WAREHOUSE_SOME_ROOM = 2`, `WAREHOUSE_TASK_NONE = -1`,
  `WAREHOUSE_TASK_GETTING = 0`, `WAREHOUSE_TASK_DELIVERING = 1` (D1) →
  `data class WarehouseWorkerTaskResult` (оставить как есть, D1) → `data
  class WarehouseForStoringResult(buildingId, understaffed)` (новый, D2) →
  `private fun` хелперы `determineGranaryAcceptFoods(resources: IntArray)`,
  `determineGranaryGetFoods(resources: IntArray)`,
  `containsNonStockpiledFood(space, resources)` (C `warehouse.c:342–421`,
  D5/D6) → публичные функции в порядке `.c`:
  `buildingWarehouseGetSpaceInfo` (8 частей, `WAREHOUSE_ROOM`/`SOME_ROOM`/
  `FULL`, порог 32, C `warehouse.c:18–41`), `buildingWarehouseGetAmount`
  (сумма загрузок по ресурсу, C `43–57`), `buildingWarehouseAddResource`
  (`findSpace`, поиск части от `buildingMain`, счётчик города, tutorial,
  изображение, C `59–99`), `buildingWarehouseRemoveResource` (частичное/
  полное снятие, сброс ресурса в `ResourceType.NONE`, остаток, C `101–132`),
  `buildingWarehouseRemoveResourceCurse` (C `134–158`),
  `buildingWarehouseSpaceSetImage` (EMPTY/FILLED-группы, смещение, C
  `160–171`), `buildingWarehouseSpaceAddImport` (цена покупки, импорт, C
  `173–183`), `buildingWarehouseSpaceRemoveExport` (цена продажи, экспорт, C
  `185–197`), `buildingWarehousesAddResource` (round-robin от last-used, C
  `199–215`), `buildingWarehousesRemoveResource` (два прохода: не `GETTING`,
  затем все; возврат снятого, C `217–248`), `buildingWarehouseForStoring`
  (фильтры, `understaffed` в результате, `dst: MapPoint`, C-особенность
  `building_main(building_get(0))`, C `250–299`),
  `buildingWarehouseForGetting` (штраф `− 4 * loadsStored`, `roadAccessX/Y`,
  C `301–340`), `buildingWarehouseDetermineWorkerTask` (6 приоритетов, C
  `423–530`; в KDoc — последствие заглушки `cityResourceCount` для задачи
  GETTING, Risks) — с KDoc каждого объявления: C-имя, ссылка на строки C,
  `@param`/`@return`. Верификация: файл содержит все объявления (6 констант,
  2 data class, 3 `private fun`, 13 публичных функций), последовательность
  обходов 8 частей и оба прохода `warehouses_remove_resource` построчно
  сверены с `warehouse.c`, структура соответствует спеке `building-warehouse`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок; при ошибках — исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/building/warehouse.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.