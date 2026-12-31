# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/trade.c` (110 строк) + `city/trade.h` (25 строк):**
- `trade.h:4–23` — 14 объявлений публичных функций (порядок заголовка точно
  совпадает с `.c`);
- `trade.c:1–6` — includes: `trade.h`, `building/count.h`,
  `city/constants.h`, `city/data_private.h`, `empire/city.h`;
- `trade.c:8–29` — `city_trade_update`: сброс `num_sea_routes`/`num_land_routes`;
  `wine_types_available` = 1 при заводе вина (`building_count_industry_total(RESOURCE_WINE) > 0`)
  + `empire_city_count_wine_sources()` при `trade_status[RESOURCE_WINE] == TRADE_STATUS_IMPORT`;
  декремент `land/sea_trade_problem_duration` (при `> 0`, иначе 0);
  `empire_city_generate_trader()`;
- `trade.c:31–49` — add/has путей (сухопутных/морских);
- `trade.c:51–69` — start/has проблем торговли;
- `trade.c:71–110` — `current_caravan_import_resource` (геттер) и 4 next-
  функции циклического выбора ресурса (инкремент, `>= RESOURCE_MAX` →
  `RESOURCE_MIN`).

**Kotlin-состояние — `city/Trade.kt`:** файл **существует как заглушка**
(31 строка): KDoc «файл-заглушка модуля `city/trade.c`», единственная функция
`cityTradeStartSeaTradeProblems(duration)` помечена **заглушкой** (no-op;
вызывается из `city/Gods.kt`). Остальные 13 функций отсутствуют.

**Зависимости (проверены по коду):**
- `cityData` — `city/DataPrivate.kt:1777`; `cityData.trade` — тип
  `CityDataTrade` — `:1755,1367` (все 8 полей: `numLandRoutes`, `numSeaRoutes`,
  `landTradeProblemDuration`, `seaTradeProblemDuration`, `caravanImportResource`,
  `caravanBackupImportResource`, `dockerImportResource`, `dockerExportResource`);
- `cityData.resource` — `CityDataResource`: `wineTypesAvailable` (`:1238`),
  `tradeStatus` (`:1226`);
- `buildingCountIndustryTotal` — `building/Count.kt:323`;
- `TRADE_STATUS_IMPORT` — `city/Constants.kt:262`; `RESOURCE_MAX` —
  `building/BuildingState.kt:40`; `RESOURCE_MIN` — `game/Resource.kt:22`;
  `RESOURCE_WINE` — `ResourceType.WINE.value` (`city/Resource.kt:115`);
- **отсутствуют**: `empireCityCountWineSources` (C `empire/city.c:168–179`) и
  `empireCityGenerateTrader` (C `empire/city.c:296–321`) — в `empire/City.kt`
  (157 строк) есть 6 других заглушек (`empireCanImportResource` и др.), этих
  двух нет.

**C-потребители** (`city_trade_*`): `figuretype/trader.c`,
`figuretype/docker.c`, `city/gods.c`, `empire/city.c`, `game/tick.c`,
`scenario/random_event.c` — не перенесены. Kotlin-потребитель: `city/Gods.kt`
(`cityTradeStartSeaTradeProblems`).

## Goals / Non-Goals

**Goals:**
- Переписать `city/Trade.kt` (заглушка → полный порт `trade.c` + `trade.h`):
  14 публичных функций в C-порядке, существующее имя
  `cityTradeStartSeaTradeProblems` сохранено;
- Две заглушки зависимостей в `empire/City.kt` (правило задачи 4);
- Маркер `original/src/city/trade.done`.

**Non-Goals:**
- Тесты (критерий приёмки — успешная компиляция);
- Перенос C-потребителей (`figuretype/trader.c` и другие) — имена функций
  сохраняются;
- Реализация `empire/city.c` целиком (только 2 заглушки);
- Правки `CityDataTrade`/`CityDataResource`/`DataPrivate.kt` (подструктуры
  портированы в change 034);
- Другие правки оригинальных исходников кроме маркера.

## Decisions

### D1: `Trade.kt` — существующая заглушка, переписывается

Файл существует, в KDoc файла «файл-заглушка», функция помечена **заглушкой**
→ правило задачи 2 из `.agents/tasks/city_trade.md`: переписать. Правило 3
(проверка реализации) не сработало. Стратегия: перезапись файла целиком —
KDoc файла-заголовка + 14 функций; имя `cityTradeStartSeaTradeProblems`
сохраняется (C-имя то же).

### D2: Порядок объявлений — точный C-порядок `trade.c`

KDoc файла-заголовка → 12 публичных top-level `fun` в порядке `trade.c:8–110`
(`cityTradeUpdate`, `cityTradeAddLandTradeRoute`, `cityTradeAddSeaTradeRoute`,
`cityTradeHasLandTradeRoute`, `cityTradeHasSeaTradeRoute`,
`cityTradeStartLandTradeProblems`, `cityTradeStartSeaTradeProblems`,
`cityTradeHasLandTradeProblems`, `cityTradeHasSeaTradeProblems`,
`cityTradeCurrentCaravanImportResource`, `cityTradeNextCaravanImportResource`,
`cityTradeNextCaravanBackupImportResource`, `cityTradeNextDockerImportResource`,
`cityTradeNextDockerExportResource`). Static-хелперов в модуле нет. Прецедент —
changes 050–054.

### D3: Состояние модуля — только `cityData.trade` и `cityData.resource`

Всё персистентное состояние — в `cityData.trade` (`CityDataTrade`) и
`cityData.resource.wineTypesAvailable`/`tradeStatus` (`CityDataResource`).
Новых private-переменных состояния нет.

### D4: Заглушки зависимостей — 2 функции в `empire/City.kt`

`empireCityCountWineSources` и `empireCityGenerateTrader` отсутствуют в
Kotlin → правило задачи 4: заглушки в файл-владелец (`empire/City.kt` — уже
содержит 6 заглушек того же C-модуля `empire/city.c`), с KDoc **заглушка**
(C-имя, ссылка на строки C-реализации, последствие):
- `empireCityCountWineSources(): Int = 0` — C `empire/city.c:168–179`
  (подсчёт открытых городов, продающих вино); последствие: источники вина из
  империи не учитываются в `wineTypesAvailable`;
- `empireCityGenerateTrader()` — no-op; C `empire/city.c:296–321` (запуск
  торговца: выбор города, проверка дока/речного входа, вызов `generate_trader`);
  последствие: торговец не запускается, торговые пути не пополняются.
Альтернатива — заглушки в самом `Trade.kt`: отклонена (правило задачи 4 —
заглушка в файл-владелец зависимости; прецедент — 6 заглушек в `empire/City.kt`).

### D5: Константы — существующие сущности проекта

`RESOURCE_WINE` → `ResourceType.WINE.value` (прецедент — `city/Festival.kt:155`,
`building/ConstructionWarning.kt:410`); `TRADE_STATUS_IMPORT` —
`city/Constants.kt:262`; `RESOURCE_MAX` — `building/BuildingState.kt:40`;
`RESOURCE_MIN` — `game/Resource.kt:22`. Новых констант не вводится.

### D6: Декремент проблем торговли — дословно C

`city_trade_update` (`trade.c:18–27`): `if (duration > 0) duration--; else
duration = 0` — дословно C-структура (ветка `else` с явным присваиванием 0),
без свёртки в `coerceAtLeast(0)`/`maxOf`. C-структура сохраняется, пометки
в KDoc.

### D7: Маркер `original/src/city/trade.done`

Создаётся пустым после зелёной компиляции — единственная правка в `original/`
(правило задачи 8). Проверка «маркера нет» — таска 1.1.

## Risks / Trade-offs

- [Заглушка `empireCityGenerateTrader` — no-op] → `cityTradeUpdate` не
  пополняет торговые пути; но C-потребители (`empire/city.c`, `game/tick.c`)
  не перенесены, Kotlin-вызовов `cityTradeUpdate` пока нет (grep по
  `src/main/kotlin` пуст) — риск минимален, последствие зафиксировано в KDoc
  заглушки.
- [Файл переписывается, Kotlin-потребитель `city/Gods.kt` вызывает
  `cityTradeStartSeaTradeProblems`] → имя и сигнатура сохранены (D1),
  совместимость гарантирована.
- [4 next-функции циклического выбора легко перепутать между полями] → каждая
  функция ссылается на строки `trade.c` в KDoc; проверка — ревью при верификации
  таски 3.1.

## Migration Plan

1. Таски 1.1–1.2 — проверки маркера и состояния файла (read-only).
2. Таска 2.1 — проверка зависимостей (`cityData.trade`/`CityDataResource`/
   `buildingCountIndustryTotal`/константы); обнаружены 2 отсутствующие
   сущности (`empireCityCountWineSources`, `empireCityGenerateTrader`).
3. Таска 2.2 — 2 заглушки в `empire/City.kt` (D4; одна таска — один файл).
4. Таска 3.1 — переписывание `city/Trade.kt` (110 строк < 500 — одна таска,
   правило задачи 3 из `.agents/tasks/city_trade.md` о дроблении не сработало;
   прецедент — changes 050, 052, 053, 054).
5. Таски 4.1–4.2 — компиляция и маркер.

Откат: восстановление `city/Trade.kt` из git (заглушка) и удаление 2 заглушек
из `empire/City.kt` + маркера.