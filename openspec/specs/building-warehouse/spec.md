# building-warehouse Specification

## Purpose

Порт модуля `building/warehouse.c` (+ `building/warehouse.h`) на Kotlin:
логика складов города — учёт загрузок (`loads_stored`) по 8 частям склада,
добавление и снятие ресурсов со складов (в том числе при проклятии и при
размении храмов/оракула), изображение ячейки склада, импорт/экспорт через
торговые цены, подбор склада для хранения и получения ресурса кладовщиком и
определение задачи кладовщика склада.

## Requirements

### Requirement: Константы информации о месте склада

Модуль SHALL определить три константы информации о свободном месте склада
(порт enum `warehouse.h:7–11`): `WAREHOUSE_ROOM = 0` (есть пустые части),
`WAREHOUSE_FULL = 1` (заполнен) и `WAREHOUSE_SOME_ROOM = 2` (есть место, но
загружено мало).

#### Scenario: Значения совпадают с C

- **WHEN** перечислены константы информации о месте
- **THEN** `WAREHOUSE_ROOM = 0`, `WAREHOUSE_FULL = 1`,
  `WAREHOUSE_SOME_ROOM = 2`

### Requirement: Константы задач кладовщика

Модуль SHALL определить три константы задач кладовщика склада (порт enum
`warehouse.h:13–17`): `WAREHOUSE_TASK_NONE = -1` (задача не определена),
`WAREHOUSE_TASK_GETTING = 0` (кладовщик идёт за ресурсом) и
`WAREHOUSE_TASK_DELIVERING = 1` (кладовщик доставляет ресурс). Существующие
в заглушке `WAREHOUSE_TASK_NONE`/`WAREHOUSE_TASK_GETTING` сохраняют значения;
добавляется `WAREHOUSE_TASK_DELIVERING`.

#### Scenario: Значения совпадают с C

- **WHEN** перечислены константы задач кладовщика
- **THEN** `WAREHOUSE_TASK_NONE = -1`, `WAREHOUSE_TASK_GETTING = 0`,
  `WAREHOUSE_TASK_DELIVERING = 1`

### Requirement: Информация о свободном месте склада

`buildingWarehouseGetSpaceInfo(warehouse)` (порт
`building_warehouse_get_space_info`, `warehouse.c:18–41`) SHALL пройти по 8
частям склада (`buildingNext`, начиная с самого склада): если у части
`id <= 0` — вернуть 0; если у части задан ресурс (`subtypeWarehouseResourceId
!= 0`) — прибавить `loadsStored` к `totalLoads`, иначе увеличить
`emptySpaces`. По окончании: если `emptySpaces > 0` — `WAREHOUSE_ROOM`; иначе
если `totalLoads < 32` — `WAREHOUSE_SOME_ROOM`; иначе `WAREHOUSE_FULL`.

#### Scenario: Есть пустая часть

- **WHEN** среди 8 частей есть часть без ресурса
- **THEN** возвращено `WAREHOUSE_ROOM`

#### Scenario: Все части заняты, загрузок мало

- **WHEN** пустых частей нет и сумма `loadsStored` частей с ресурсом < 32
- **THEN** возвращено `WAREHOUSE_SOME_ROOM`

#### Scenario: Склад заполнен

- **WHEN** пустых частей нет и сумма загрузок ≥ 32
- **THEN** возвращено `WAREHOUSE_FULL`

#### Scenario: Часть склада отсутствует

- **WHEN** у какой-то из 8 частей `id <= 0`
- **THEN** возвращено 0 (ранний выход)

### Requirement: Количество ресурса на складе

`buildingWarehouseGetAmount(warehouse, resource)` (порт
`building_warehouse_get_amount`, `warehouse.c:43–57`) SHALL пройти по 8
частям склада: если у части `id <= 0` — вернуть 0; иначе если ресурс части
совпадает с `resource` — прибавить `loadsStored` к сумме. Вернуть сумму.

#### Scenario: Сумма по частям

- **WHEN** ресурс встречается в нескольких частях склада
- **THEN** возвращена сумма `loadsStored` совпадающих частей

#### Scenario: Часть отсутствует

- **WHEN** у какой-то из 8 частей `id <= 0`
- **THEN** возвращено 0 (ранний выход)

### Requirement: Добавление ресурса в часть склада

`buildingWarehouseAddResource(b, resource)` (порт
`building_warehouse_add_resource`, `warehouse.c:59–99`) SHALL: если
`b.id <= 0` — вернуть 0; определить `findSpace` (ресурс части задан и не
совпадает с `resource`, либо `loadsStored >= 4`, либо тип `WAREHOUSE`); если
`findSpace` — пройти по 8 частям от `buildingMain(b)`: часть без `id` —
вернуть 0; подходящая часть (ресурс не задан или совпадает) с
`loadsStored < 4` — цель, иначе вернуть 0. Затем:
`cityResourceAddToWarehouse(resource, 1)`, установить
`subtypeWarehouseResourceId = resource`, `loadsStored++`,
`tutorialOnAddToWarehouse()`, `buildingWarehouseSpaceSetImage(b, resource)`,
вернуть 1.

#### Scenario: Ресурс добавлен в подходящую часть

- **WHEN** найдена часть с `loadsStored < 4`, принимающая ресурс
- **THEN** счётчик города увеличен, у части установлены ресурс и
  `loadsStored + 1`, обновлено изображение, возвращено 1

#### Scenario: Подходящих частей нет

- **WHEN** `findSpace` и ни одна из 8 частей не принимает ресурс
- **THEN** возвращено 0, состояние не изменено

#### Scenario: Неверифицируемое здание

- **WHEN** `b.id <= 0`
- **THEN** возвращено 0

### Requirement: Снятие ресурса со склада

`buildingWarehouseRemoveResource(warehouse, resource, amount)` (порт
`building_warehouse_remove_resource`, `warehouse.c:101–132`) SHALL: если тип
`warehouse` не `WAREHOUSE` — вернуть `amount`; иначе пройти по 8 частям:
`amount <= 0` — вернуть 0; часть без `id` или без нужного ресурса или с
`loadsStored <= 0` — пропустить; если `loadsStored > amount` — снять `amount`
(`cityResourceRemoveFromWarehouse`), уменьшить `loadsStored`, `amount = 0`;
иначе снять все `loadsStored`, уменьшить `amount`, обнулить `loadsStored` и
сбросить ресурс части в `ResourceType.NONE`; после снятия —
`buildingWarehouseSpaceSetImage(space, resource)`. Вернуть остаток `amount`
(сколько ещё нужно снять).

#### Scenario: Частичное снятие

- **WHEN** у части `loadsStored > amount`
- **THEN** со снятой части вычтено `amount`, остаток 0, возвращено 0

#### Scenario: Полное опустошение части

- **WHEN** у части `loadsStored <= amount`
- **THEN** часть обнулена (`loadsStored = 0`, ресурс `NONE`), `amount`
  уменьшен на `loadsStored`

#### Scenario: Не склад

- **WHEN** тип здания не `WAREHOUSE`
- **THEN** возвращено исходное `amount` без изменений

### Requirement: Снятие ресурса со склада при проклятии

`buildingWarehouseRemoveResourceCurse(warehouse, amount)` (порт
`building_warehouse_remove_resource_curse`, `warehouse.c:134–158`) SHALL:
если тип `warehouse` не `WAREHOUSE` — ничего не делать; иначе пройти по 8
частям, пока `amount > 0`: часть без `id` или с `loadsStored <= 0` —
пропустить; иначе снять ресурс части по правилу `removeResource` (частично
или полностью, как в «Снятие ресурса со склада») и обновить изображение.
Ресурс для снятия берётся из самой части (`subtypeWarehouseResourceId`).

#### Scenario: Проклятие снимает загрузки

- **WHEN** вызвана для склада с загруженными частями и `amount > 0`
- **THEN** загрузки частей уменьшены на `amount` (или полностью, если
  загрузок меньше), счётчики города скорректированы, изображения обновлены

### Requirement: Изображение ячейки склада

`buildingWarehouseSpaceSetImage(space, resource)` (порт
`building_warehouse_space_set_image`, `warehouse.c:160–171`) SHALL
установить изображение клетки `space.gridOffset` через `mapImageSet`: если
`loadsStored <= 0` — `imageGroup(GROUP_BUILDING_WAREHOUSE_STORAGE_EMPTY)`;
иначе `imageGroup(GROUP_BUILDING_WAREHOUSE_STORAGE_FILLED) + 4 * (resource −
1) + resourceImageOffset(resource, RESOURCE_IMAGE_STORAGE) + loadsStored −
1`.

#### Scenario: Пустая часть

- **WHEN** `loadsStored <= 0`
- **THEN** установлено изображение группы пустого хранилища

#### Scenario: Заполненная часть

- **WHEN** `loadsStored > 0`
- **THEN** установлено изображение группы заполненного хранилища со смещением
  по ресурсу и загрузке

### Requirement: Импорт ресурса в часть склада

`buildingWarehouseSpaceAddImport(space, resource)` (порт
`building_warehouse_space_add_import`, `warehouse.c:173–183`) SHALL:
`cityResourceAddToWarehouse(resource, 1)`, `loadsStored++`, установить
`subtypeWarehouseResourceId = resource`; затем `price = tradePriceBuy(resource)`,
`cityFinanceProcessImport(price)`; затем обновить изображение ячейки.

#### Scenario: Импорт

- **WHEN** вызвана для части склада
- **THEN** ресурс добавлен в счётчики города и в часть, казна уменьшена на
  цену покупки, изображение обновлено

### Requirement: Экспорт ресурса из части склада

`buildingWarehouseSpaceRemoveExport(space, resource)` (порт
`building_warehouse_space_remove_export`, `warehouse.c:185–197`) SHALL:
`cityResourceRemoveFromWarehouse(resource, 1)`, `loadsStored--`; если
`loadsStored <= 0` — сбросить `subtypeWarehouseResourceId` в
`ResourceType.NONE`; затем `price = tradePriceSell(resource)`,
`cityFinanceProcessExport(price)`; затем обновить изображение ячейки.

#### Scenario: Экспорт

- **WHEN** вызвана для загруженной части склада
- **THEN** ресурс снят из счётчиков города и из части, казна увеличена на
  цену продажи, изображение обновлено

### Requirement: Массовое добавление ресурса на склады города

`buildingWarehousesAddResource(resource, amount)` (порт
`building_warehouses_add_resource`, `warehouse.c:199–215`) SHALL начать с
`buildingId = cityResourceLastUsedWarehouse()` и пройти по зданиям
`buildingId + 1..MAX_BUILDINGS − 1` (с переходом на 1 при достижении
`MAX_BUILDINGS`), пока `amount > 0`: для здания в состоянии `INUSE` типа
`WAREHOUSE` — сохранить `buildingId` как last-used и вызывать
`buildingWarehouseAddResource(b, resource)` в цикле, пока возвращает 1 и
`amount > 0` (уменьшая `amount`).

#### Scenario: Ресурс распределён по складам

- **WHEN** вызвана с `amount` больше ёмкости одного склада
- **THEN** ресурсы добавлены по складам в порядке обхода с last-used,
  last-used-warehouse обновлён

### Requirement: Массовое снятие ресурса со складов города

`buildingWarehousesRemoveResource(resource, amount)` (порт
`building_warehouses_remove_resource`, `warehouse.c:217–248`) SHALL выполнить
два прохода по складам города (здания `INUSE` типа `WAREHOUSE`, обход с
`cityResourceLastUsedWarehouse()` и переходом на 1 при достижении
`MAX_BUILDINGS`), пока остаток > 0: **первый проход** — только склады, у
которых состояние ресурса в хранилище (`buildingStorageGet(storageId).
resourceState[resource]`) не `BUILDING_STORAGE_STATE_GETTING`; **второй
проход** — все склады без этого фильтра. Для каждого выбранного склада —
сохранить last-used и вызвать `buildingWarehouseRemoveResource(b, resource,
amountLeft)`. Вернуть `amount − amountLeft` (сколько снято).

#### Scenario: Ресурс снят со склада без состояния GETTING

- **WHEN** на первом проходе найден склад с ресурсом и состоянием хранилища,
  не `GETTING`
- **THEN** ресурс снят с этого склада, второй проход не выполнялся (остаток
  0), возвращено снятое количество

#### Scenario: Все склады в состоянии GETTING

- **WHEN** первый проход ничего не снял
- **THEN** второй проход снимает ресурс со всех складов подряд

### Requirement: Подбор склада для хранения ресурса

`buildingWarehouseForStoring(srcBuildingId, x, y, resource,
distanceFromEntry, roadNetworkId, dst)` (порт `building_warehouse_for_storing`,
`warehouse.c:250–299`) SHALL пройти по всем зданиям `1..MAX_BUILDINGS − 1`:
пропустить не `INUSE`/не `WAREHOUSE_SPACE`; пропустить без дорожного доступа
(`hasRoadAccess == 0` или `distanceFromEntry <= 0`) или с чужой дорожной сетью
(`roadNetworkId`); пропустить главный склад (`buildingMain`) с
`id == srcBuildingId`; пропустить, если состояние ресурса в хранилище
главного склада `NOT_ACCEPTING` или `emptyAll`; вычислить
`calcPercentage(numWorkers, laborers)` главного склада — если < 100,
увеличить счётчик недоукомплектованных (`understaffed`) и пропустить. Для
остальных: если часть пуста (`subtypeWarehouseResourceId == NONE`) или
совпадает с ресурсом и `loadsStored < 4` — расстояние
`calcDistanceWithPenalty(...)`, иначе 0. Запомнить здание с минимальным
расстоянием (`dist > 0 && dist < minDist`). По окончании: если у лучшего
здания `hasRoadAccess == 1` — записать его координаты в `dst`
(`mapPointStoreResult`); иначе `mapHasRoadAccess(x, y, 3, dst)` — при отсутствии
дороги вернуть 0. Результат — `data class WarehouseForStoringResult` с
полями `buildingId` (id лучшего склада, 0 если не найден) и `understaffed`
(число недоукомплектованных складов; C-выходной параметр `int *understaffed`,
который C-вызывающий код может не передавать — 0).

#### Scenario: Найден пустой склад

- **WHEN** есть склад `WAREHOUSE_SPACE` с дорожным доступом, принимающим
  ресурс, и у главной части нет ресурса
- **THEN** возвращён его id и координаты в `dst`

#### Scenario: Все склады недоукомплектованы

- **WHEN** у всех кандидатов `pctWorkers < 100`
- **THEN** `buildingId = 0`, `understaffed` равен числу таких складов

#### Scenario: Свой склад исключён

- **WHEN** главный склад кандидата совпадает с `srcBuildingId`
- **THEN** кандидат пропущен

### Requirement: Подбор склада для получения ресурса

`buildingWarehouseForGetting(src, resource, dst)` (порт
`building_warehouse_for_getting`, `warehouse.c:301–340`) SHALL пройти по всем
зданиям `1..MAX_BUILDINGS − 1`: пропустить не `INUSE`/не `WAREHOUSE` и
совпадающие с `src.id`; просуммировать `loadsStored` частей с нужным ресурсом;
если сумма > 0 и состояние ресурса в хранилище склада не `GETTING` —
вычислить `calcDistanceWithPenalty(b.x, b.y, src.x, src.y,
src.distanceFromEntry, b.distanceFromEntry) − 4 * loadsStored` и запомнить
склад с минимумом. Если склад найден — записать в `dst` его
`roadAccessX`/`roadAccessY` и вернуть его id; иначе 0.

#### Scenario: Найден склад с ресурсом

- **WHEN** есть склад `WAREHOUSE` с ресурсом и состоянием хранилища не
  `GETTING`
- **THEN** возвращён id склада с минимальным штрафом расстояния, `dst` —
  точка дорожного доступа склада

#### Scenario: Все склады в состоянии GETTING

- **WHEN** у всех складов с ресурсом состояние `GETTING`
- **THEN** возвращено 0

### Requirement: Определение задачи кладовщика склада

`buildingWarehouseDetermineWorkerTask(warehouse)` (порт
`building_warehouse_determine_worker_task`, `warehouse.c:423–530`) SHALL
вычислить `pctWorkers = calcPercentage(numWorkers, laborers)`; если < 50 —
вернуть `WarehouseWorkerTaskResult(WAREHOUSE_TASK_NONE, 0)`. Далее по
порядку приоритетов:

1. **Получить ресурс**: для `r` в `RESOURCE_MIN..RESOURCE_MAX − 1`, если
   состояние `r` в хранилище склада `GETTING` и `r` не stockpile — посчитать
   `loadsStored` частей с ресурсом `r` и ёмкость `room` (пустые части +4,
   части с ресурсом `r` + `4 − loadsStored`); если `room >= 8`,
   `loadsStored <= 4` и `cityResourceCount(r) − loadsStored > 4` — вернуть
   `(WAREHOUSE_TASK_GETTING, r)`.
2. **Оружие в казармы**: если `buildingCountActive(BARRACKS) > 0`,
   `cityMilitaryHasLegionaryLegions()` и оружие не stockpile — для казарм
   `buildingGet(cityBuildingsGetBarracks())` с `loadsStored < 4` и той же
   дорожной сетью: если есть часть с оружием — вернуть
   `(WAREHOUSE_TASK_DELIVERING, RESOURCE_WEAPONS)`.
3. **Сырьё в мастерские**: для первой загруженной части без stockpile-ресурса
   с `resourceToWorkshopType != WORKSHOP_NONE` и
   `cityResourceHasWorkshopWithRoom(workshopType)` — вернуть
   `(WAREHOUSE_TASK_DELIVERING, ресурс части)`.
4. **Еда в зернохранилище на получении**: если
   `determineGranaryGetFoods(...)` — для первой части, содержащей
   не-stockpile еду из списка — вернуть `(WAREHOUSE_TASK_DELIVERING, ресурс
   части)`.
5. **Еда в зернохранилище на приёме**: если
   `determineGranaryAcceptFoods(...)` и не `scenarioPropertyRomeSuppliesWheat()`
   — аналогично.
6. **Вывоз при `emptyAll`**: если хранилище склада `emptyAll` — для первой
   загруженной части вернуть `(WAREHOUSE_TASK_DELIVERING, ресурс части)`.

Иначе — `(WAREHOUSE_TASK_NONE, 0)`.

#### Scenario: Недостаточно рабочих

- **WHEN** `pctWorkers < 50`
- **THEN** возвращена задача `WAREHOUSE_TASK_NONE`

#### Scenario: Кладовщик идёт за ресурсом

- **WHEN** состояние ресурса `GETTING`, есть ёмкость и городский запас
  превышает загрузки склада
- **THEN** возвращена задача `WAREHOUSE_TASK_GETTING` с этим ресурсом

#### Scenario: Склад опустошается

- **WHEN** хранилище склада `emptyAll` и есть загруженная часть
- **THEN** возвращена задача `WAREHOUSE_TASK_DELIVERING` с ресурсом части

#### Scenario: Задач нет

- **WHEN** ни одно из условий не выполнено
- **THEN** возвращена задача `WAREHOUSE_TASK_NONE`

### Requirement: Хелперы зернохранилищ (static)

Модуль SHALL содержать три `private fun` static-хелперов C-файла:

- `determineGranaryAcceptFoods(resources)` (порт
  `determine_granary_accept_foods`, `warehouse.c:342–370`): если
  `scenarioPropertyRomeSuppliesWheat()` — 0; обнулить массив; для каждого
  зернахранилища `GRANARY` в состоянии `INUSE` с дорожным доступом,
  укомплектованного на 100% и с `resourceStored[NONE] >= 1200`: если
  хранилище не `emptyAll` — для каждого продукта `0..RESOURCE_MAX_FOOD − 1` с
  состоянием не `NOT_ACCEPTING` увеличить `resources[r]` и отметить приём;
  вернуть флаг приёма.
- `determineGranaryGetFoods(resources)` (порт
  `determine_granary_get_foods`, `warehouse.c:372–400`): аналогично, но
  `resourceStored[NONE] > 100` и состояние `GETTING`; вернуть флаг получения.
- `containsNonStockpiledFood(space, resources)` (порт
  `contains_non_stockpiled_food`, `warehouse.c:402–421`): 0, если часть без
  `id` или без загрузок; 0, если ресурс части stockpile; 1, если ресурс —
  еда (`resourceIsFood`) и `resources[resource] > 0`; иначе 0.

#### Scenario: Римское снабжение пшеницей

- **WHEN** `scenarioPropertyRomeSuppliesWheat()` возвращает истину
- **THEN** оба хелпера зернохранилищ возвращают 0 без обхода зданий

#### Scenario: Зернохранилище с запасом

- **WHEN** зернохранилище укомплектовано на 100%, `resourceStored[NONE] >=
  1200`, не `emptyAll`, состояние продукта не `NOT_ACCEPTING`
- **THEN** `resources[r]` увеличен для каждого такого продукта (accept-
  хелпер)

### Requirement: Поле union-алиаса subtype.warehouse_resource_id

`Building` SHALL содержать поле `subtypeWarehouseResourceId: Int = 0` —
порт C-поля union `subtype.warehouse_resource_id` (`building/building.h:24`)
по прецеденту отдельных полей `subtypeHouseLevel`/`subtypeFortFigureType`/
`subtypeOrientation`/`subtypeNativeMeetingCenterId` (расхождение байтового
наложения union зафиксировано в KDoc файла `Building.kt`). Модуль склада
читает и пишет это поле для частей склада (`subtypeWarehouseResourceId`).

#### Scenario: Значение по умолчанию

- **WHEN** здание создано (нулевое состояние, C `memset`)
- **THEN** `subtypeWarehouseResourceId = 0` (`ResourceType.NONE`)

### Requirement: Заглушки зависимостей модуля

Следующие зависимости `warehouse.c`, отсутствующие в Kotlin-реализации,
SHALL быть добавлены как **заглушки** (пометка «**заглушка**» в первой строке
KDoc, ссылка на C-файл, последствия):

- `city/Resource.kt`: `cityResourceAddToWarehouse(resource, amount)` и
  `cityResourceRemoveFromWarehouse(resource, amount)` (C `city/resource.c:156`,
  `162` — мутация счётчиков `space_in_warehouses`/`stored_in_warehouses`) —
  no-op; `cityResourceLastUsedWarehouse()` (C `city/resource.c:69`) — 0;
  `cityResourceSetLastUsedWarehouse(warehouseId)` (C `city/resource.c:74`) —
  no-op; `cityResourceHasWorkshopWithRoom(workshopType)` (C
  `city/resource.c:141`) — 0.
- `city/Finance.kt`: `cityFinanceProcessImport(price)` и
  `cityFinanceProcessExport(price)` (C `city/finance.c:47`, `53` — мутация
  казны и годовой статистики) — no-op.
- `game/Tutorial.kt`: `tutorialOnAddToWarehouse()` (C `game/tutorial.c:211` —
  туториал гончарного дела) — no-op.
- `game/Resource.kt`: константа `RESOURCE_IMAGE_STORAGE = 0` (C
  `game/resource.h:65`) и `resourceImageOffset(resource, type)` (C
  `game/resource.c:6–19` — 40/648/8/11 для мяса при разрешённом причале,
  иначе 0) — заглушка, возвращающая 0.
- `core/Image.kt`: константа `GROUP_BUILDING_WAREHOUSE_STORAGE_FILLED = 84`
  (C `core/image_group.h:87`).
- `empire/TradePrices.kt` (новый файл): `tradePriceBuy(resource)` и
  `tradePriceSell(resource)` (C `empire/trade_prices.c:24`, `29` — таблица
  `prices`, инициализируемая `trade_prices_reset` из `DEFAULT_PRICES`) —
  заглушки, возвращающие 0.

#### Scenario: Last-used warehouse

- **WHEN** вызвана `cityResourceLastUsedWarehouse()` до переноса
  `city/resource.c`
- **THEN** возвращено 0 (значение нетронутого состояния)

#### Scenario: Счётчики склада

- **WHEN** вызваны `cityResourceAddToWarehouse`/`cityResourceRemoveFromWarehouse`
- **THEN** no-op: счётчики города не ведутся до переноса `city/resource.c`
  (последствие зафиксировано в KDoc каждой заглушки)

#### Scenario: Цены торговли

- **WHEN** вызваны `tradePriceBuy`/`tradePriceSell`
- **THEN** возвращено 0 (до переноса `empire/trade_prices.c`)