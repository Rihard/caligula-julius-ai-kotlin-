# Proposal: porting-055-city-trade

## Why

Модуль `city/trade.c` (+ `city/trade.h`) — торговые пути города: счётчики
морских и сухопутных путей, длительности проблем сухопутной/морской торговли,
циклический выбор ресурсов импорта/экспорта караваном и докером, суточный
пересчёт доступных сортов вина и запуск торговца империей.

Kotlin-состояние: `city/Trade.kt` **существует как заглушка** — единственный
функция `cityTradeStartSeaTradeProblems` помечена **заглушкой** в KDoc (no-op,
вызывается из `city/Gods.kt`). Остальные 13 функций модуля отсутствуют.
Правило задачи 2 из `.agents/tasks/city_trade.md`: файл-заглушка — переписать.

Зависимости модуля (проверены по коду):

- `cityData.trade` — `CityDataTrade` (`city/DataPrivate.kt:1755,1367`) — все 8
  полей портированы (change 034);
- `cityData.resource.wineTypesAvailable` / `tradeStatus` — `CityDataResource`
  (`city/DataPrivate.kt:1226,1238`);
- `buildingCountIndustryTotal` — `building/Count.kt:323`;
- `TRADE_STATUS_IMPORT` — `city/Constants.kt:262`; `RESOURCE_MAX` —
  `building/BuildingState.kt:40`; `RESOURCE_MIN` — `game/Resource.kt:22`;
  `RESOURCE_WINE` — `ResourceType.WINE.value` (`city/Resource.kt:115`);
- **отсутствуют**: `empireCityCountWineSources` (C `empire/city.c:168`) и
  `empireCityGenerateTrader` (C `empire/city.c:296`) — в `empire/City.kt`
  есть 6 других заглушек, этих двух нет → две заглушки в файл-владелец.

## What Changes

- **Переписать `city/Trade.kt`** (заглушка → полный порт): KDoc файла-заголовка
  + 14 публичных top-level `fun` в C-порядке `trade.c:8–110`; существующее имя
  `cityTradeStartSeaTradeProblems` сохраняется.
- **Добавить 2 заглушки в `empire/City.kt`**: `empireCityCountWineSources`
  (возврат 0) и `empireCityGenerateTrader` (no-op) с KDoc **заглушка** —
  правило задачи 4.
- **Маркер `original/src/city/trade.done`** — пустой файл после зелёной
  компиляции.

## Impact

- Affected specs: `porting-055-city-trade` (новый capability).
- Affected code:
  - `src/main/kotlin/com/bsl90/exp/julius/city/Trade.kt` — переписывается;
  - `src/main/kotlin/com/bsl90/exp/julius/empire/City.kt` — +2 заглушки;
  - `original/src/city/trade.done` — новый маркер.
- C-потребители (`figuretype/trader.c`, `figuretype/docker.c`, `city/gods.c`,
  `empire/city.c`, `game/tick.c`, `scenario/random_event.c`) не перенесены;
  Kotlin-потребитель — `city/Gods.kt` (`cityTradeStartSeaTradeProblems`).