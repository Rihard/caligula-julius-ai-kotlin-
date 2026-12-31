# porting-055-city-trade Specification

## Purpose

Модуль торговли города Julius — суточный пересчёт торговых путей и сортов
вина ([cityTradeUpdate]), счётчики сухопутных/морских путей (add/has),
длительности проблем торговли (start/has), циклический выбор ресурсов
импорта/экспорта караваном и докером (next/current) — переписывание файла-
заглушки `city/Trade.kt` полным портом `city/trade.c` (+ `city/trade.h`) и
две заглушки зависимостей в `empire/City.kt`.

## Requirements

### Requirement: Файл модуля `city/Trade.kt` — переписанный порт

Весь модуль `city/trade.c` + `city/trade.h` SHALL жить в одном Kotlin-файле
`city/Trade.kt` (переписанный с заглушки): KDoc файла-заголовка → 14 публичных
top-level `fun` в C-порядке `trade.c:8–110`. Состояние модуля — только через
`cityData.trade` (`CityDataTrade`) и `cityData.resource` (`CityDataResource`).
Существующее имя `cityTradeStartSeaTradeProblems` (заглушка) SHALL сохраниться.

#### Scenario: Состав файла

- **WHEN** прочитан `city/Trade.kt` после переписывания
- **THEN** файл содержит KDoc файла-заголовка (каким C-модулям соответствует)
  и 14 публичных функций в C-порядке (`cityTradeUpdate`,
  `cityTradeAddLandTradeRoute`, `cityTradeAddSeaTradeRoute`,
  `cityTradeHasLandTradeRoute`, `cityTradeHasSeaTradeRoute`,
  `cityTradeStartLandTradeProblems`, `cityTradeStartSeaTradeProblems`,
  `cityTradeHasLandTradeProblems`, `cityTradeHasSeaTradeProblems`,
  `cityTradeCurrentCaravanImportResource`,
  `cityTradeNextCaravanImportResource`,
  `cityTradeNextCaravanBackupImportResource`,
  `cityTradeNextDockerImportResource`, `cityTradeNextDockerExportResource`);
  других файлов модуля не создаётся

#### Scenario: Файл без заглушек

- **WHEN** прочитан `city/Trade.kt` после переписывания
- **THEN** ни одна функция модуля не помечена **заглушкой** в KDoc; все 14
  функций имеют реальные тела (заглушки зависимостей живут в `empire/City.kt`,
  не в этом файле)

### Requirement: Суточный пересчёт `cityTradeUpdate`

Модуль SHALL определить `cityTradeUpdate()` (порт `trade.c:8–29`): сброс
`numSeaRoutes` и `numLandRoutes` в 0; пересчёт `wineTypesAvailable` —
`buildingCountIndustryTotal(ResourceType.WINE.value) > 0 ? 1 : 0`, плюс
`empireCityCountWineSources()` при `tradeStatus[RESOURCE_WINE] ==
TRADE_STATUS_IMPORT`; декремент `landTradeProblemDuration` и
`seaTradeProblemDuration` (при `> 0`, иначе 0); вызов
`empireCityGenerateTrader()`.

#### Scenario: Сброс путей и счётчик вина

- **WHEN** `numSeaRoutes = 3`, `numLandRoutes = 2`, заводов вина нет,
  `tradeStatus[WINE] != TRADE_STATUS_IMPORT` и вызван `cityTradeUpdate()`
- **THEN** `numSeaRoutes = 0`, `numLandRoutes = 0`, `wineTypesAvailable = 0`
  (`trade.c:10–16`)

#### Scenario: Вино из империи

- **WHEN** `tradeStatus[WINE] == TRADE_STATUS_IMPORT` и
  `empireCityCountWineSources()` возвращает 2 (при `wineTypesAvailable = 1`
  от завода вина)
- **THEN** `wineTypesAvailable = 3` (`trade.c:14–16`)

#### Scenario: Декремент проблем торговли

- **WHEN** `landTradeProblemDuration = 5`, `seaTradeProblemDuration = 0` и
  вызван `cityTradeUpdate()`
- **THEN** `landTradeProblemDuration = 4`, `seaTradeProblemDuration = 0`
  (ветка `else` — дословно C, `trade.c:18–27`)

### Requirement: Счётчики торговых путей

Модуль SHALL определить 4 функции путей: `cityTradeAddLandTradeRoute()`
(инкремент `numLandRoutes`, `trade.c:31–34`), `cityTradeAddSeaTradeRoute()`
(инкремент `numSeaRoutes`, `:36–39`), `cityTradeHasLandTradeRoute()`
(`numLandRoutes > 0`, `:41–44`), `cityTradeHasSeaTradeRoute()`
(`numSeaRoutes > 0`, `:46–49`).

#### Scenario: Инкремент и проверка морского пути

- **WHEN** `numSeaRoutes = 0`, вызван `cityTradeAddSeaTradeRoute()`, затем
  `cityTradeHasSeaTradeRoute()`
- **THEN** первый вызов установил `numSeaRoutes = 1`; второй вернул 1
  (`trade.c:36–49`)

### Requirement: Длительности проблем торговли

Модуль SHALL определить 4 функции проблем: `cityTradeStartLandTradeProblems(duration)`
(запись `landTradeProblemDuration`, `trade.c:51–54`),
`cityTradeStartSeaTradeProblems(duration)` (`seaTradeProblemDuration`,
`:56–59`), `cityTradeHasLandTradeProblems()` (`landTradeProblemDuration > 0`,
`:61–64`), `cityTradeHasSeaTradeProblems()` (`seaTradeProblemDuration > 0`,
`:66–69`).

#### Scenario: Запуск проблем морской торговли

- **WHEN** вызван `cityTradeStartSeaTradeProblems(80)` (большая порча
  Нептуна, `city/gods.c:119`), затем `cityTradeHasSeaTradeProblems()`
- **THEN** `seaTradeProblemDuration = 80`; проверка вернула 1 (`trade.c:56–69`)

### Requirement: Циклический выбор ресурсов

Модуль SHALL определить 5 функций циклического выбора:
`cityTradeCurrentCaravanImportResource()` (возврат
`caravanImportResource`, `trade.c:71–74`) и 4 «next»-функции
(`cityTradeNextCaravanImportResource`, `cityTradeNextCaravanBackupImportResource`,
`cityTradeNextDockerImportResource`, `cityTradeNextDockerExportResource` —
порядок полей: `caravanImportResource`, `caravanBackupImportResource`,
`dockerImportResource`, `dockerExportResource`): инкремент поля; при
`>= RESOURCE_MAX` — сброс в `RESOURCE_MIN`; возврат нового значения
(`trade.c:76–110`).

#### Scenario: Цикл выбора ресурса

- **WHEN** `dockerImportResource = RESOURCE_MAX - 1` и вызвана
  `cityTradeNextDockerImportResource()` дважды подряд
- **THEN** первый вызов: инкремент до `RESOURCE_MAX` → сброс в `RESOURCE_MIN`,
  возвращено `RESOURCE_MIN`; второй: `RESOURCE_MIN + 1` (`trade.c:94–101`)

### Requirement: Зависимости модуля

Модуль SHALL опираться на существующие зависимости: `cityData` и подструктуры
`cityData.trade` (`CityDataTrade`, `city/DataPrivate.kt:1755,1367` — все 8
полей) и `cityData.resource` (`CityDataResource` — `wineTypesAvailable`,
`tradeStatus`); `buildingCountIndustryTotal` (`building/Count.kt:323`);
константы `TRADE_STATUS_IMPORT` (`city/Constants.kt:262`), `RESOURCE_MAX`
(`building/BuildingState.kt:40`), `RESOURCE_MIN` (`game/Resource.kt:22`),
`ResourceType.WINE.value` (`city/Resource.kt:115`).

#### Scenario: Состав зависимостей

- **WHEN** прочитаны владельцы зависимостей модуля
- **THEN** каждая зависимость найдена в своём файле-владельце (имя и строка
  зафиксированы); единственные отсутствующие сущности —
  `empireCityCountWineSources` и `empireCityGenerateTrader` (требуют заглушек)

### Requirement: Заглушки зависимостей в `empire/City.kt`

`empire/City.kt` SHALL содержать 2 новые функции-заглушки с KDoc **заглушка**
(правило задачи 4): `empireCityCountWineSources()` — C `empire/city.c:168–179`
(подсчёт открытых городов, продающих вино; заглушка возвращает 0),
`empireCityGenerateTrader()` — C `empire/city.c:296–321` (запуск торговца
империей; заглушка no-op). Существующие 6 заглушек файла не меняются.

#### Scenario: Заглушка подсчёта источников вина

- **WHEN** прочитан `empire/City.kt`
- **THEN** `empireCityCountWineSources` присутствует с KDoc **заглушка**
  (C-имя, ссылка на `empire/city.c:168`, последствие: источники вина из
  империи не учитываются в `wineTypesAvailable`); возвращает 0

#### Scenario: Заглушка запуска торговца

- **WHEN** прочитан `empire/City.kt`
- **THEN** `empireCityGenerateTrader` присутствует с KDoc **заглушка**
  (C-имя, ссылка на `empire/city.c:296`, последствие: торговец не запускается,
  торговые пути не пополняются); no-op

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления: файла-заголовка (каким
C-модулям соответствует), каждой функции (C-имя, `@param`/`@return`, ссылка на
строки `trade.c`), каждой заглушки (C-имя, C-реализация, последствие).

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Trade.kt` или новые заглушки
  `empire/City.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами/результатом — `@param`/`@return`; у заглушек — слово
  **заглушка** и последствие

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/trade.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/trade.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное новое изменение — файл `trade.done`
