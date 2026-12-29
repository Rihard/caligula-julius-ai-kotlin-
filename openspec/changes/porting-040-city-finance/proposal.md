# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/finance.c` (+ `city/finance.h`) — финансовый модуль
города: казна и процент налога (геттеры и изменение, `finance.c:12–30`),
проводки доходов/расходов через казну — импорт, экспорт (с удвоением при
Нептуне), чит, кража, пожертвование, прочее, строительство
(`finance.c:47–93`), обновление процентов и жалованья (`finance.c:95–103`),
пересчёт итогов года (`finance.c:105–127`), оценка жалованья и налогов
(`finance.c:129–164`), месячная обработка — сбор налогов, выплата жалованья,
проценты и содержание императора (`finance.c:166–273`), годовая обработка —
сброс налогов, перенос сумм в прошлый год и выплата дани (`finance.c:275–399`)
и два геттера обзоров финансов (`finance.c:401–409`). 409 строк: 23 публичные
функции, 7 static-хелперов, константа `MAX_HOUSE_LEVELS` и typedef
`finance_overview`.

Kotlin-файл `city/Finance.kt` **существует, но является заглушкой** (KDoc:
«файл-заглушка модуля `city/finance.c`»): перенесён только тип
`FinanceOverview` (полный порт typedef-структуры) и 8 функций-заглушек
(`cityFinanceTreasury`, `cityFinanceOutOfMoney`, `cityFinanceProcessImport`,
`cityFinanceProcessExport`, `cityFinanceProcessDonation`,
`cityFinanceProcessSundry`, `cityFinanceProcessConstruction`,
`cityFinanceCalculateTotals`). Маркера `original/src/city/finance.done` нет.
По правилу задачи 2 (KDoc — заглушка) файл **переписывается** реальной
реализацией.

## What Changes

- `src/main/kotlin/com/bsl90/exp/julius/city/Finance.kt` — **переписываемый
  файл** (сейчас заглушка): полный перенос `city/finance.c` + `city/finance.h`
  по скиллу `convert-c-to-kotlin`:
  - тип `FinanceOverview` (+ вложенные `Income`/`Expenses`) сохраняется как
    есть — он уже перенесён полностью;
  - 23 публичных top-level `fun` в C-порядке `finance.c` (8 существующих
    заглушек заменяются реальными реализациями, 15 добавляются новыми);
  - 7 static-хелперов → `private fun` в C-порядке (`collectMonthlyTaxes`,
    `payMonthlyWages`, `payMonthlyInterest`, `payMonthlySalary`,
    `resetTaxes`, `copyAmountsToLastYear`, `payTribute`);
  - константа `MAX_HOUSE_LEVELS = 20` (`finance.c:10`) → `private const val`;
  - KDoc на русском у каждой функции (C-имя, `@param`/`@return`, нетривиальные
    детали — в частности, формулы дани, удвоение экспорта при Нептуне и
    порядок месячной обработки).
- `src/main/kotlin/com/bsl90/exp/julius/core/Calc.kt` — **заглушка**
  `calcAdjustWithPercentage` (C `calc_adjust_with_percentage`,
  `core/calc.h`): зависимости модуля нет, но используется `finance.c`
  (4 места) — пишется по правилу stubs-and-markers.md.
- `src/main/kotlin/com/bsl90/exp/julius/game/Time.kt` — **заглушка**
  `gameTimeMonth` (C `game_time_month`, `game/time.h:29`): используется
  `finance.c` (2 места) — пишется по правилу stubs-and-markers.md.
- Маркер `original/src/city/finance.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-040-city-finance`: финансовый модуль города — казна и процент
  налога, проводки доходов/расходов через казну, оценка жалованья и налогов,
  месячная обработка (сбор налогов, жалованье, проценты, содержание
  императора), годовая обработка (перенос сумм, дань), обзоры финансов
  прошлого и текущего года.

### Modified Capabilities

Нет. `city/Finance.kt` существует только как заглушка — спека модуля
отсутствует; существующие 31 спека (модули `building/*`, `city/*` и
`spec-naming`) не покрывают финансы города. Заглушки зависимостей
(`core/Calc.kt`, `game/Time.kt`) — новые функции в уже существующих файлах,
спеки-владельцы этих файлов не меняют требований.

## Impact

- **Новые файлы:** `original/src/city/finance.done` (маркер).
- **Переписываемый файл:** `city/Finance.kt` (заглушка → реализация).
- **Изменяемые файлы:** `core/Calc.kt` (+ заглушка `calcAdjustWithPercentage`),
  `game/Time.kt` (+ заглушка `gameTimeMonth`).
- **Зависимости модуля** (проверено по коду):
  - глобал `cityData` — `city/DataPrivate.kt:1777`; подструктуры
    `finance` (`CityDataFinance`, все 16 полей, `DataPrivate.kt:403`),
    `taxes` (`CityDataTaxes` со всеми полями и вложенными `Monthly`/`Yearly`,
    `DataPrivate.kt:468`), `labor` (`wages`, `workersEmployed`,
    `DataPrivate.kt:707`), `population` (`atLevel`, `population`,
    `DataPrivate.kt:579`), `emperor` (`salaryAmount`, `personalSavings`,
    `DataPrivate.kt:226`), `religion` (`neptuneDoubleTradeActive`,
    `DataPrivate.kt:1025`) — перенесены полностью (change 034);
  - `buildingGet` — `building/Building.kt:678`; поля `Building` (`state`,
    `houseSize`, `houseTaxCoverage`, `subtypeHouseLevel`, `housePopulation`,
    `taxIncomeOrStorage`); `BuildingState.IN_USE`; `MAX_BUILDINGS` —
    `building/Building.kt:60`;
  - `modelGetHouse` + `taxMultiplier` — `building/Model.kt:383,129`;
    `HouseLevel.SMALL_VILLA` — `building/Type.kt:412`;
  - тип `FinanceOverview` — `city/Finance.kt` (уже перенесён полностью);
  - **отсутствуют** (пишутся заглушками): `calcAdjustWithPercentage`
    (`core/Calc.kt`), `gameTimeMonth` (`game/Time.kt`);
  - существующие заглушки, остаются заглушками (не трогаются): `calcBound`
    (тождество, `core/Calc.kt:134`), `Calc.calcPercentage` (→ 0,
    `core/Calc.kt:16`), `difficultyAdjustMoney` (тождество,
    `game/Difficulty.kt:39`).
- **Вызывающий код:** Kotlin-потребители существующих заглушек —
  `city/Emperor.kt`, `city/Festival.kt`, `building/Warehouse.kt`,
  `building/Government.kt`, `building/Construction.kt`,
  `empire/TradePrices.kt` — имена функций сохраняются, реальные реализации
  подхватываются без правок вызывающих. C-потребители (не портированы) —
  `building/construction.c`, `building/government.c`, `building/warehouse.c`,
  `city/emperor.c`, `city/festival.c`, `city/victory.c`, `empire/city.c`,
  `figuretype/crime.c`, `figuretype/trader.c`, `game/cheats.c`, `game/tick.c`,
  `game/undo.c`, `scenario/request.c`, `widget/city_building_ghost.c`,
  `widget/city.c`, `widget/city_overlay_other.c`, `widget/top_menu.c`,
  `window/advisor/chief.c`, `window/advisor/financial.c`,
  `window/advisor/imperial.c`, `window/advisor/labor.c`, `window/advisors.c`,
  `window/building/house.c`, `window/hold_festival.c`, `window/mission_end.c`,
  `window/set_salary.c`.
- **Тесты:** не пишутся; критерий приёмки — успешная компиляция
  (`mvn compile` или эквивалент).
- **Ограничение:** оригинальный C-код не модифицируется, кроме создания
  `.done`-маркера.