# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/finance.c` (409 строк) + `city/finance.h` (71 строка):**
- `finance.h:4–44` — 21 объявление публичных функций; `finance.h:46–65` —
  typedef `finance_overview` (вложенные `income`/`expenses` + `net_in_out` +
  `balance`); `finance.h:67–69` — 2 геттера обзоров;
- `finance.c` — 23 публичные функции и 7 static-хелперов: проводки
  (`finance.c:47–93`), обновление процентов/жалованья (95–103), итоги
  (105–127), оценки (129–164), месячная обработка с `collect_monthly_taxes`
  (166–239), `pay_monthly_wages` (241–247), `pay_monthly_interest`
  (249–256), `pay_monthly_salary` (258–265) и `handle_month_change`
  (267–273), годовая обработка с `reset_taxes` (275–291),
  `copy_amounts_to_last_year` (293–331), `pay_tribute` (333–392) и
  `handle_year_change` (394–399), геттеры обзоров (401–409);
- константа `MAX_HOUSE_LEVELS 20` (`finance.c:10`);
- `#include`: `city/data_private.h`, `building/building.h`,
  `building/model.h`, `core/calc.h`, `game/difficulty.h`, `game/time.h`.

**Зависимости — что уже есть (проверено поиском по `src/main/kotlin`):**
- глобал `cityData` — `city/DataPrivate.kt:1777`; подструктуры `finance`
  (`CityDataFinance`, все 16 полей, `DataPrivate.kt:403`), `taxes`
  (`CityDataTaxes` + вложенные `Monthly`/`Yearly`, `DataPrivate.kt:468`),
  `labor` (`wages`, `workersEmployed`, `DataPrivate.kt:707`), `population`
  (`atLevel: IntArray(20)`, `population`, `DataPrivate.kt:579`), `emperor`
  (`salaryAmount`, `personalSavings`, `DataPrivate.kt:226`), `religion`
  (`neptuneDoubleTradeActive`, `DataPrivate.kt:1025`) — полный порт,
  change 034;
- `buildingGet` — `building/Building.kt:678`; поля `Building` (`state`,
  `houseSize`, `houseTaxCoverage`, `subtypeHouseLevel`, `housePopulation`,
  `taxIncomeOrStorage`); `BuildingState.IN_USE`; `MAX_BUILDINGS` —
  `building/Building.kt:60`;
- `modelGetHouse` + `taxMultiplier` — `building/Model.kt:383,129`;
  `HouseLevel.SMALL_VILLA` (12) — `building/Type.kt:412`;
- тип `FinanceOverview` (+ `Income`/`Expenses`) — `city/Finance.kt` (полный
  порт typedef, change 034);
- существующие заглушки, которые модуль использует и **не трогает**:
  `calcBound` (тождество, `core/Calc.kt:134`), `Calc.calcPercentage` (→ 0,
  `core/Calc.kt:16`), `difficultyAdjustMoney` (тождество,
  `game/Difficulty.kt:39`).

**Зависимости — чего нет:**
- `calcAdjustWithPercentage` (C `calc_adjust_with_percentage`, `core/calc.h`)
  — используется в `finance.c:153,156,213,216,223,226,380` (7 мест);
  в Kotlin отсутствует (поиск — 0 совпадений, кроме упоминаний в KDoc);
- `gameTimeMonth` (C `game_time_month`, `game/time.h:29`) — используется в
  `finance.c:133,159`; в `game/Time.kt` перенесена только `gameTimeDay`.

**Существующее состояние `city/Finance.kt`:** файл — заглушка (KDoc:
«файл-заглушка модуля `city/finance.c` (+ `city/finance.h`)»): тип
`FinanceOverview` (полный порт) + 8 функций-заглушек (`cityFinanceTreasury`,
`cityFinanceOutOfMoney`, `cityFinanceProcessImport`,
`cityFinanceProcessExport`, `cityFinanceProcessDonation`,
`cityFinanceProcessSundry`, `cityFinanceProcessConstruction`,
`cityFinanceCalculateTotals`). Маркер `original/src/city/finance.done`
отсутствует.

**Потребители:** Kotlin-потребители существующих заглушек — `city/Emperor.kt`,
`city/Festival.kt`, `building/Warehouse.kt`, `building/Government.kt`,
`building/Construction.kt`, `empire/TradePrices.kt` (имена функций
сохраняются — правок не требуют). C-потребители (не портированы) — 26 файлов
(перечень в proposal.md).

## Goals / Non-Goals

**Goals:**
- Точный перенос `city/finance.c` + `city/finance.h` в один файл
  `city/Finance.kt`: 23 публичных top-level `fun` + 7 `private fun` в
  C-порядке; тип `FinanceOverview` сохраняется;
- две заглушки зависимостей (`calcAdjustWithPercentage`, `gameTimeMonth`) по
  правилу stubs-and-markers.md;
- дословное сохранение C-логики (целочисленное деление, порядок месячной
  обработки, формулы дани) с пометками в KDoc;
- `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реализация `core/calc.c` и `game/time.c` целиком — только две заглушки;
- Реализация C-потребителей (26 файлов) — не портированы;
- Перенос остальных функций `game/Time.kt` (`gameTimeYear`, `gameTimeTick`
  и т.д.) — только `gameTimeMonth`.

## Decisions

### D1: `Finance.kt` — переписываемый файл, тип `FinanceOverview` сохраняется

`city/Finance.kt` существует и помечен заглушкой (правило задачи 2:
«перепиши»). Файл переписывается по скиллу `convert-c-to-kotlin`: KDoc
файла-заголовка → тип `FinanceOverview` → функции в C-порядке. Тип
`FinanceOverview` (+ `Income`/`Expenses`) уже является полным портом
typedef-структуры (`finance.h:46–65`) — сохраняется без изменений; 8
существующих функций-заглушек заменяются реальными реализациями под теми же
именами (Kotlin-потребители не трогаются), 15 функций добавляются.
Альтернатива — удалить файл и создать заново: отклонена — лишний diff без
выгоды, тип в любом случае остаётся.

### D2: Порядок объявлений — точный C-порядок `finance.c`

KDoc файла-заголовка → `FinanceOverview` → `cityFinanceTreasury` →
`cityFinanceOutOfMoney` → `cityFinanceTaxPercentage` →
`cityFinanceChangeTaxPercentage` → `cityFinancePercentageTaxedPeople` →
`cityFinanceEstimatedTaxIncome` → `cityFinanceEstimatedWages` →
`cityFinanceProcessImport` → `cityFinanceProcessExport` →
`cityFinanceProcessCheat` → `cityFinanceProcessStolen` →
`cityFinanceProcessDonation` → `cityFinanceProcessSundry` →
`cityFinanceProcessConstruction` → `cityFinanceUpdateInterest` →
`cityFinanceUpdateSalary` → `cityFinanceCalculateTotals` →
`cityFinanceEstimateWages` → `cityFinanceEstimateTaxes` →
`cityFinanceHandleMonthChange` → `cityFinanceHandleYearChange` →
`cityFinanceOverviewLastYear` → `cityFinanceOverviewThisYear` (порядок
`finance.c:12–409`; static-хелперы — на своих местах в C-порядке:
`collectMonthlyTaxes` перед `handleMonthChange`, `resetTaxes`/
`copyAmountsToLastYear`/`payTribute` перед `handleYearChange`; правило
«повторяй порядок C-файла», прецедент D2 change 039).

### D3: Static-хелперы → `private fun`, `MAX_HOUSE_LEVELS` → `private const val`

7 static-функций `finance.c` (`collect_monthly_taxes`, `pay_monthly_wages`,
`pay_monthly_interest`, `pay_monthly_salary`, `reset_taxes`,
`copy_amounts_to_last_year`, `pay_tribute`) — file-scope в C, то есть
`private fun` в Kotlin (не публичный API модуля). `#define MAX_HOUSE_LEVELS
20` (`finance.c:10`) — `private const val MAX_HOUSE_LEVELS = 20` в файле
модуля (не переиспользуется `CityDataPopulation.atLevel.size` — дословность
C). `finance_overview` уже перенесён как `FinanceOverview` (D1) — нового
типа нет.

### D4: Заглушки `calcAdjustWithPercentage` и `gameTimeMonth`

Две отсутствующие зависимости пишутся заглушками по правилу
stubs-and-markers.md («отсутствие зависимости — норма»; зависимый модуль
«заодно» не реализуется):
- `core/Calc.kt`: `fun calcAdjustWithPercentage(value: Int, percentage:
  Int): Int` — тождественная заглушка (возвращает `value`), прецедент —
  `calcBound` (change 035: тождество вместо 0). Последствие: оценка налогов
  и месячный сбор без поправки процента налога/сложности — collected-суммы
  завышены (в C деление на 2 и процент налога уменьшают их);
- `game/Time.kt`: `fun gameTimeMonth(): Int = 0` — заглушка по образцу
  `gameTimeDay` (0 — значение неочищенной static-структуры). Последствие:
  `(12 - gameTimeMonth())` всегда 12 — оценки жалованья и налогов всегда
  считаются на полные 12 месяцев.
Альтернатива — реализовать `core/calc.c`/`game/time.c` целиком: отклонена —
правило stubs-and-markers.md запрещает реализовывать зависимый модуль
«заодно». Каждая заглушка — в своём файле (правило «одна таска — один
файл»).

### D5: Дословный перенос C-логики с пометками в KDoc

Места, где C-код нетривиален и легко «улучшается» молча:
1. целочисленное деление `wages * workersEmployed / 10 / 12`
   (`finance.c:131,243`) — порядок делений сохраняется дословно;
2. `pay_monthly_interest` (`finance.c:252`) — `calc_adjust_with_percentage
   (-treasury, 10) / 12`: 10% годовых от минуса казны, делённые на 12;
3. `pay_tribute` (`finance.c:333–392`) — три ветки (долг / убыток /
   прибыль) с фиксированными порогами населению и `max(25% прибыли,
   фиксированная)`; `last_year->balance = treasury` присваивается **после**
   вычета дани;
4. `calculate_totals` (`finance.c:126`) — `tribute` обнуляется **в конце**,
   после расчёта `expenses.total` (tribute в сумму расходов не входит);
5. `process_export` (`finance.c:57–60`) — удвоение при
   `neptune_double_trade_active` (обе операции повторяются, не умножение на
   2);
6. `collect_monthly_taxes` (`finance.c:213–228`) — collected/uncollected
   делятся на 2 и умножаются на процент налога; в казну идёт только
   collected;
7. обход зданий — `i = 1` в обоих циклах (`finance.c:140,180,285`): здание 0
   пропускается; `collect_monthly_taxes` дополнительно обнуляет
   `population.at_level` по `MAX_HOUSE_LEVELS` перед обходом
   (`finance.c:177–179`);
8. `handle_month_change` (`finance.c:267–273`) — фиксированный порядок:
   налоги → жалованье войск → проценты → жалованье императора.
Все переносятся дословно; нетривиальные — пометка в KDoc («заметил баг C —
сохрани поведение и опиши его в KDoc»).

### D6: Геттеры обзоров — возврат ссылки, не копии

`city_finance_overview_last_year/this_year` возвращают `const
finance_overview *` — в Kotlin `FinanceOverview` уже reference-тип, поэтому
функции возвращают `cityData.finance.lastYear`/`thisYear` напрямую (без
`copy()`): изменения через глобал видны через геттер — поведение C
сохраняется. Альтернатива — копия: отклонена — меняет семантику (C-вызывающий
код читает актуальное состояние).

## Risks / Trade-offs

- [`pay_tribute` — три ветки с порогами (D5.3)] → риск перепутать пороги
  населению (200/100 против 500/400/300/225/150/50); снимается построчной
  сверкой с `finance.c:348–384`.
- [`calculate_totals` — обнуление tribute в конце (D5.4)] → риск «починить»
  порядок; снимается построчной сверкой с `finance.c:105–127`.
- [Заглушка `calcAdjustWithPercentage` — тождество (D4)] → collected-суммы
  налогов завышены (без деления на 2 и процента налога); принимается:
  честная заглушка с последствиями в KDoc, реализация — при переносе
  `core/calc.c`.
- [Заглушка `gameTimeMonth` → 0 (D4)] → оценки всегда на 12 месяцев;
  принимается — тот же прецедент, что `gameTimeDay`.
- [Переписывание `Finance.kt` (D1)] → риск потерять тип `FinanceOverview`
  или имена существующих функций; снимается сохранением типа и имён 8
  функций (потребители не трогаются) и проверкой компиляции.
- [Откат] → тривиален: `git checkout` `city/Finance.kt`, `core/Calc.kt`,
  `game/Time.kt` + удаление маркера `original/src/city/finance.done`.

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/finance.done`
   отсутствует; состояние `city/Finance.kt` зафиксировано (заглушка —
   стратегия «переписать», D1).
2. Проверка зависимостей (read-only): `cityData` с 6 подструктурами,
   `buildingGet`, `Building`-поля, `BuildingState.IN_USE`, `MAX_BUILDINGS`,
   `modelGetHouse` + `taxMultiplier`, `HouseLevel.SMALL_VILLA`,
   `FinanceOverview` — присутствуют; отсутствуют `calcAdjustWithPercentage`
   и `gameTimeMonth` (D4).
3. Заглушки: `calcAdjustWithPercentage` в `core/Calc.kt`; `gameTimeMonth` в
   `game/Time.kt` (D4).
4. `city/Finance.kt`: полный перенос `finance.c` + `finance.h` (D1–D3,
   D5–D6).
5. `mvn compile` до зелёной сборки.
6. Маркер `original/src/city/finance.done`.
7. После выполнения — архивация change (`openspec archive`).

Откат: `git checkout` трёх Kotlin-файлов + удаление маркера.

## Open Questions

Нет.