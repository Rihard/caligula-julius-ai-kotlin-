# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция. `trade.c` — 110 строк (< 500), поэтому
конвертация — одна таска 3.1 (прецедент — changes 050, 052–054; правило задачи
3 из `.agents/tasks/city_trade.md` о дроблении не сработало).

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/trade.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Trade.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация:
  чтение KDoc файла выполнено, состояние зафиксировано (ожидаемо: файл —
  заглушка, единственная функция `cityTradeStartSeaTradeProblems` помечена
  **заглушкой** — стратегия «переписать», D1, правило задачи 2).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): `cityData` — `city/DataPrivate.kt:1777`; `cityData.trade` — тип
  `CityDataTrade` — `:1755,1367` (поля модуля: `numLandRoutes`, `numSeaRoutes`,
  `landTradeProblemDuration`, `seaTradeProblemDuration`,
  `caravanImportResource`, `caravanBackupImportResource`, `dockerImportResource`,
  `dockerExportResource` — все 8); `cityData.resource` — `wineTypesAvailable`
  (`:1238`), `tradeStatus` (`:1226`); `buildingCountIndustryTotal` —
  `building/Count.kt:323`; `TRADE_STATUS_IMPORT` — `city/Constants.kt:262`;
  `RESOURCE_MAX` — `building/BuildingState.kt:40`; `RESOURCE_MIN` —
  `game/Resource.kt:22`; `RESOURCE_WINE` — `ResourceType.WINE.value` —
  `city/Resource.kt:115`. Единственные includes `trade.c` — `trade.h`,
  `building/count.h`, `city/constants.h`, `city/data_private.h`,
  `empire/city.h` — сверены с фактическими зависимостями. Недостающие:
  ожидаемо `empireCityCountWineSources` (C `empire/city.c:168`) и
  `empireCityGenerateTrader` (C `empire/city.c:296`) — если поиск по
  `src/main/kotlin` подтвердит отсутствие, заглушки добавляются таской 2.2
  (правило задачи 4). Верификация: каждая зависимость найдена в своём
  файле-владельце (имя и строка зафиксированы); поиск по `src/main/kotlin`
  подтверждает список недостающих сущностей.
- [x] 2.2 Добавить 2 заглушки в `src/main/kotlin/com/bsl90/exp/julius/empire/City.kt`
  (D4; существующие 6 заглушек файла не меняются):
  `empireCityCountWineSources(): Int` — KDoc **заглушка** (C-имя
  `empire_city_count_wine_sources`, C `empire/city.c:168–179` — подсчёт
  открытых городов, продающих вино; последствие: источники вина из империи не
  учитываются в `wineTypesAvailable`); тело — возврат 0.
  `empireCityGenerateTrader()` — KDoc **заглушка** (C-имя
  `empire_city_generate_trader`, C `empire/city.c:296–321` — запуск торговца
  империи: выбор города, проверка дока/речного входа, `generate_trader`;
  последствие: торговец не запускается, торговые пути не пополняются); тело —
  no-op. Стиль KDoc — по образцу существующих заглушек файла.
  Верификация: обе функции присутствуют с KDoc **заглушка** (C-имя, ссылка на
  строки C-реализации, последствие); файл компилируется (проверка — таска 4.1).

## 3. Конвертация

- [x] 3.1 Переписать `src/main/kotlin/com/bsl90/exp/julius/city/Trade.kt` по
  скиллу `convert-c-to-kotlin`: полный перенос `city/trade.c` + `city/trade.h`
  в один файл в C-порядке (D1, D2) — KDoc файла-заголовка (каким C-модулям
  соответствует, C-потребители); 14 публичных top-level `fun` в порядке
  `trade.c:8–110`: `cityTradeUpdate` (`:8–29` — сброс `numSeaRoutes`/
  `numLandRoutes`; `wineTypesAvailable` = `buildingCountIndustryTotal(ResourceType.WINE.value) > 0`
  ? 1 : 0, плюс `empireCityCountWineSources()` при `tradeStatus[ResourceType.WINE.value] ==
  TRADE_STATUS_IMPORT`; дословный декремент `landTradeProblemDuration`/
  `seaTradeProblemDuration` — `if > 0` иначе 0, D6; вызов
  `empireCityGenerateTrader()`); `cityTradeAddLandTradeRoute`/
  `cityTradeAddSeaTradeRoute` (инкременты, `:31–39`);
  `cityTradeHasLandTradeRoute`/`cityTradeHasSeaTradeRoute` (`> 0`, `:41–49`);
  `cityTradeStartLandTradeProblems(duration)`/`cityTradeStartSeaTradeProblems(duration)`
  (запись длительности, `:51–59`; имя существующей заглушки сохранено);
  `cityTradeHasLandTradeProblems`/`cityTradeHasSeaTradeProblems` (`> 0`,
  `:61–69`); `cityTradeCurrentCaravanImportResource` (геттер, `:71–74`);
  4 next-функции циклического выбора (`:76–110` — инкремент поля, `>=
  RESOURCE_MAX` → `RESOURCE_MIN`, возврат нового значения:
  `cityTradeNextCaravanImportResource`, `cityTradeNextCaravanBackupImportResource`,
  `cityTradeNextDockerImportResource`, `cityTradeNextDockerExportResource`);
  состояние — только через `cityData.trade` и `cityData.resource` (D3);
  константы — существующие сущности (D5); KDoc на русском у каждой функции
  (C-имя, `@param`/`@return`, ссылка на строки `trade.c`).
  Верификация: файл содержит все 14 публичных функций в C-порядке; ни одной
  пометки **заглушка** в KDoc; структура соответствует спеке
  `porting-055-city-trade`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `city/Trade.kt` и `empire/City.kt`); при ошибках —
  исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/trade.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.