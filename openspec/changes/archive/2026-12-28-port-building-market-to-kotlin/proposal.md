# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `building/market.c` (+ `market.h`) — логика рынка: максимум
запаса еды (`building_market_get_max_food_stock`) и товаров
(`building_market_get_max_goods_stock`) в инвентаре рынка и выбор здания-склада
назначения для покупателя рынка (`building_market_get_storage_destination`) —
обход зернохранилищ и складов с дорожным доступом, учёт спроса на товары,
приоритеты довоза (своя еда → свои товары → наименьший запас). Kotlin-файл
`building/Market.kt` **существует, но является заглушкой** (единственная
функция `buildingMarketGetStorageDestination` возвращает 0 — KDoc помечен
«заглушка»), маркера `market.done` в `original/src/building/` нет. Вызывающий
код уже есть: `spawnFigureMarket` (`building/Figure.kt:955`) вызывает
`buildingMarketGetStorageDestination` при порождении покупателя рынка. Все
зависимости модуля портированы (реестр зданий, `MarketData`/`GranaryData`,
`ResourceType`, складские и сценарные функции — последние три — заглушки);
не хватает только шести констант `INVENTORY_*` из `game/resource.h`.

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/building/Market.kt`
  (заглушка → полный порт): `market.c` + `market.h` в одном файле — 3 публичные
  функции (`buildingMarketGetMaxFoodStock`, `buildingMarketGetMaxGoodsStock`,
  `buildingMarketGetStorageDestination`), 2 приватных хелпера
  (`updateFoodResource`, `updateGoodResource`), приватный data class
  `ResourceData` (C-структура `resource_data` — аккумулятор ближайшего
  здания-поставщика) и приватный хелпер `marketData` (ленивый доступ к
  nullable-ветке union `data.market`, прецедент `granaryData` в
  `building/Granary.kt`) — с KDoc-документацией каждого объявления.
- `game/Resource.kt` (существующий файл): добавить 6 недостающих констант
  `INVENTORY_WHEAT = 0`, `INVENTORY_VEGETABLES = 1`, `INVENTORY_FRUIT = 2`,
  `INVENTORY_MEAT = 3`, `INVENTORY_MIN_GOOD = 4`, `INVENTORY_MAX_GOOD = 8`
  (`game/resource.h:39–42,50–51`) рядом с существующими `INVENTORY_WINE`…
  `INVENTORY_MAX_FOOD`.
- Маркер `original/src/building/market.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `building-market`: поведение модуля рынка — максимум запаса еды и товаров в
  инвентаре рынка (по диапазонам слотов `INVENTORY_MIN_FOOD..MAX_FOOD` и
  `INVENTORY_MIN_GOOD..MAX_GOOD`, только для здания типа `MARKET`); выбор
  здания-склада назначения для покупателя рынка: обход зданий
  `1..MAX_BUILDINGS − 1` в состоянии `IN_USE` типа `GRANARY`/`WAREHOUSE` с
  дорожным доступом в той же дорожной сети, расстояние < 40, учёт
  хранимых ресурсов (зернохранилище — только если Рим не снабжает пшеницей;
  склад — только не-складские ресурсы), суточный сброс спроса на керамику/
  мебель/масло/вино, приоритеты выбора: пустая своя еда → пустой свой товар →
  наименьший запас ниже 50 → еда ниже порогов 600/400; запись выбранного
  слота в `fetch_inventory_id`.

### Modified Capabilities

Нет. `building-core` (реестр зданий `buildingGet`, `MAX_BUILDINGS`) и
`building-figure` (`spawnFigureMarket` — вызывающий код) только вызывают
функции рынка; `building-granary` — только его `resource_stored` читается
напрямую через union-поле. Добавление шести констант в `game/Resource.kt` —
новые объявления, существующие требования не меняются.

## Impact

- **Новые файлы:** `original/src/building/market.done`.
- **Изменяемые файлы:** `src/main/kotlin/com/bsl90/exp/julius/building/Market.kt`
  (заглушка → полный порт), `game/Resource.kt` (6 констант).
- **Зависимости, уже доступные:** `buildingGet`, `MAX_BUILDINGS`
  (`building/Building.kt`); `BuildingType.MARKET(70)`, `GRANARY(71)`,
  `WAREHOUSE(72)` (`building/Type.kt`); `BuildingState.IN_USE(1)`,
  `INVENTORY_MAX = 8` (`building/BuildingState.kt`); `MarketData`
  (`inventory`, `potteryDemand`, `furnitureDemand`, `oilDemand`,
  `wineDemand`, `fetchInventoryId`), `GranaryData.resourceStored`,
  `BuildingData` (`building/Building.kt`); поля `Building` (`id`, `type`,
  `state`, `x`, `y`, `size`, `hasRoadAccess`, `distanceFromEntry`,
  `roadNetworkId`); `INVENTORY_WINE/OIL/FURNITURE/POTTERY`,
  `INVENTORY_MIN_FOOD/MAX_FOOD` (`game/Resource.kt`); `ResourceType`
  (`city/Resource.kt`); `cityResourceIsStockpiled` (`city/Resource.kt`,
  заглушка `false`); `buildingWarehouseGetAmount` (`building/Warehouse.kt`,
  заглушка 0); `calcMaximumDistance` (`core/Calc.kt`, заглушка 0);
  `scenarioPropertyRomeSuppliesWheat` (`scenario/Property.kt`, заглушка 0).
- **Вызывающий код:** `spawnFigureMarket` (`building/Figure.kt:955`) — уже
  вызывает `buildingMarketGetStorageDestination`; после переноса получает
  реальный id склада назначения вместо 0. `buildingMarketGetMaxFoodStock` /
  `buildingMarketGetMaxGoodsStock` — Kotlin-вызывающих кода нет (C-потребители
  ещё не портированы).
- **Тесты:** не пишутся; критерий приёмки — успешная компиляция (`mvn compile`).
- **Ограничение:** оригинальный C-код не модифицируется, кроме создания
  `.done`-маркера; если `market.done` уже существует — прервать и сообщить.