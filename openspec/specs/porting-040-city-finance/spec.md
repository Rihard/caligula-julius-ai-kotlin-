# porting-040-city-finance Specification

## Purpose

Финансовый модуль города Julius: казна и процент налога, проводки
доходов/расходов через казну, оценка жалованья и налогов, месячная обработка
(сбор налогов, жалованье, проценты, содержание императора), годовая обработка
(перенос сумм в прошлый год, выплата дани) и обзоры финансов прошлого и
текущего года — порт модуля `city/finance.c` (+ `city/finance.h`) на Kotlin.

## Requirements

### Requirement: Файл модуля `city/Finance.kt`

Весь модуль `city/finance.c` + `city/finance.h` SHALL жить в одном
Kotlin-файле `city/Finance.kt`: KDoc файла-заголовка → тип `FinanceOverview`
→ 23 публичные функции и 7 `private`-хелперов в C-порядке `finance.c`.
Существующая заглушка файла переписывается; тип `FinanceOverview`
сохраняется как есть.

#### Scenario: Состав файла

- **WHEN** прочитан `city/Finance.kt`
- **THEN** файл содержит тип `FinanceOverview`, все 23 публичные функции
  модуля и 7 `private`-хелперов (`collectMonthlyTaxes`, `payMonthlyWages`,
  `payMonthlyInterest`, `payMonthlySalary`, `resetTaxes`,
  `copyAmountsToLastYear`, `payTribute`) в C-порядке `finance.c`; других
  файлов модуля не создаётся

#### Scenario: Заглушки заменены реализациями

- **WHEN** прочитан `city/Finance.kt` после переноса
- **THEN** ни одна функция модуля не помечена **заглушкой** в KDoc; 8
  существующих функций-заглушек (`cityFinanceTreasury`,
  `cityFinanceOutOfMoney`, `cityFinanceProcessImport`,
  `cityFinanceProcessExport`, `cityFinanceProcessDonation`,
  `cityFinanceProcessSundry`, `cityFinanceProcessConstruction`,
  `cityFinanceCalculateTotals`) имеют те же имена и реальные тела

### Requirement: Казна и процент налога

Модуль SHALL определить геттеры и изменение финансового состояния — порты
`finance.c:12–45`: `cityFinanceTreasury()` (казна), `cityFinanceOutOfMoney()`
(1, если казна <= -5000), `cityFinanceTaxPercentage()`,
`cityFinanceChangeTaxPercentage(change)` (с зажимом в `[0, 25]`),
`cityFinancePercentageTaxedPeople()`, `cityFinanceEstimatedTaxIncome()` и
`cityFinanceEstimatedWages()`.

#### Scenario: Казна и «кончились ли деньги»

- **WHEN** вызваны `cityFinanceTreasury()` и `cityFinanceOutOfMoney()`
- **THEN** возвращены `cityData.finance.treasury` и 1 при
  `treasury <= -5000`, иначе 0 (`finance.c:12–20`)

#### Scenario: Изменение процента налога

- **WHEN** вызван `cityFinanceChangeTaxPercentage(change)` при текущем
  проценте `p`
- **THEN** `cityData.finance.taxPercentage` равен `p + change`, зажатому в
  диапазон `[0, 25]` (`finance.c:27–30`)

#### Scenario: Геттеры налога и оценок

- **WHEN** вызваны `cityFinanceTaxPercentage()`,
  `cityFinancePercentageTaxedPeople()`, `cityFinanceEstimatedTaxIncome()`
  или `cityFinanceEstimatedWages()`
- **THEN** возвращено соответствующее поле (`cityData.finance.taxPercentage`,
  `cityData.taxes.percentageTaxedPeople`, `cityData.finance.
  estimatedTaxIncome`, `cityData.finance.estimatedWages`); поле не
  изменяется (`finance.c:22–45`)

### Requirement: Проводки доходов и расходов через казну

Модуль SHALL определить семь функций проводок — порты `finance.c:47–93`:
`cityFinanceProcessImport`, `cityFinanceProcessExport`,
`cityFinanceProcessCheat`, `cityFinanceProcessStolen`,
`cityFinanceProcessDonation`, `cityFinanceProcessSundry` и
`cityFinanceProcessConstruction` — каждая изменяет казну и соответствующую
статью годового обзора.

#### Scenario: Импорт и экспорт

- **WHEN** вызван `cityFinanceProcessImport(price)`
- **THEN** казна уменьшена на `price`, `thisYear.expenses.imports` увеличена
  на `price` (`finance.c:47–51`)
- **WHEN** вызван `cityFinanceProcessExport(price)` при
  `neptuneDoubleTradeActive` == 0
- **THEN** казна увеличена на `price`, `thisYear.income.exports` увеличена
  на `price` (`finance.c:53–56`)
- **WHEN** вызван `cityFinanceProcessExport(price)` при
  `neptuneDoubleTradeActive` != 0
- **THEN** обе операции выполнены дважды — казна и `exports` увеличены на
  `2 * price` (`finance.c:57–60`)

#### Scenario: Чит

- **WHEN** вызван `cityFinanceProcessCheat()` при казне < 5000
- **THEN** казна увеличена на 1000 и `cheatedMoney` увеличена на 1000; при
  казне >= 5000 — ни одно поле не изменено (`finance.c:63–69`)

#### Scenario: Кража

- **WHEN** вызван `cityFinanceProcessStolen(stolen)`
- **THEN** `stolenThisYear` увеличена на `stolen` и казна уменьшена на
  `stolen` со списанием в статью `sundries` (`finance.c:71–75`)

#### Scenario: Пожертвование, прочее, строительство

- **WHEN** вызваны `cityFinanceProcessDonation(amount)`,
  `cityFinanceProcessSundry(cost)` или `cityFinanceProcessConstruction(cost)`
- **THEN** пожертвование увеличено казну и статью `donated`; прочий расход и
  строительство уменьшили казну и статьи `sundries`/`construction`
  соответственно (`finance.c:77–93`)

### Requirement: Обновление процентов и жалованья

Модуль SHALL определить `cityFinanceUpdateInterest()` и
`cityFinanceUpdateSalary()` — порты `finance.c:95–103`: каждая копирует
накопленное значение (`interestSoFar`/`salarySoFar`) в статью расходов
текущего года.

#### Scenario: Копирование накопленного

- **WHEN** вызваны `cityFinanceUpdateInterest()` и `cityFinanceUpdateSalary()`
- **THEN** `thisYear.expenses.interest` равен `interestSoFar`, а
  `thisYear.expenses.salary` равен `salarySoFar`; накопленные значения не
  обнуляются (`finance.c:95–103`)

### Requirement: Пересчёт итогов `cityFinanceCalculateTotals`

Модуль SHALL определить `cityFinanceCalculateTotals()` — порт
`finance.c:105–127`: пересчитывает `income.total` (donated + taxes +
exports) и `expenses.total` (sundries + salary + interest + construction +
wages + imports) текущего года, `net_in_out` обоих годов и `balance`
текущего года (`lastYear.balance + thisYear.net_in_out`), обнуляет
`thisYear.expenses.tribute`.

#### Scenario: Итоги пересчитаны

- **WHEN** вызван `cityFinanceCalculateTotals()`
- **THEN** `thisYear.income.total` и `thisYear.expenses.total` равны суммам
  своих статей; `netInOut` обоих годов равен `income.total - expenses.total`;
  `thisYear.balance` равен `lastYear.balance + thisYear.netInOut`;
  `thisYear.expenses.tribute` равен 0 (`finance.c:105–127`)

### Requirement: Оценка жалованья и налогов

Модуль SHALL определить `cityFinanceEstimateWages()` и
`cityFinanceEstimateTaxes()` — порты `finance.c:129–164`: оценка жалованья
(`monthlyWages = wages * workersEmployed / 10 / 12`, оценка на год с учётом
прошедших месяцев) и оценка налогов (обход зданий 1..MAX_BUILDINGS-1,
накопление `collectedPlebs`/`collectedPatricians` по `housePopulation *
taxMultiplier` с поправкой сложности, деление на 2 и процент налога,
признак патриция — `houseLevel >= HOUSE_SMALL_VILLA`).

#### Scenario: Оценка жалованья

- **WHEN** вызван `cityFinanceEstimateWages()` при месяце `m`
- **THEN** `thisYear.expenses.wages` равен `wagesSoFar`, а
  `estimatedWages` равен `(12 - m) * monthlyWages + wagesSoFar`, где
  `monthlyWages = wages * workersEmployed / 10 / 12` (`finance.c:129–134`)

#### Scenario: Оценка налогов

- **WHEN** вызван `cityFinanceEstimateTaxes()`
- **THEN** `monthly.collectedPlebs` и `monthly.collectedPatricians`
  пересчитаны по работающим домам; `thisYear.income.taxes` равен сумме
  `yearly.collectedPlebs + yearly.collectedPatricians`; `estimatedTaxIncome`
  равен этой сумме плюс `(12 - m) * (monthlyPatricians + monthlyPlebs)`
  (`finance.c:136–164`)

### Requirement: Месячная обработка `cityFinanceHandleMonthChange`

Модуль SHALL определить `cityFinanceHandleMonthChange()` — порт
`finance.c:267–273`: вызывает в порядке `collectMonthlyTaxes()`,
`payMonthlyWages()`, `payMonthlyInterest()`, `payMonthlySalary()` — сбор
налогов, жалованье войск, проценты по долгу и содержание императора.

#### Scenario: Порядок вызовов

- **WHEN** вызван `cityFinanceHandleMonthChange()`
- **THEN** выполнены `collectMonthlyTaxes`, `payMonthlyWages`,
  `payMonthlyInterest`, `payMonthlySalary` в этом порядке (`finance.c:267–273`)

#### Scenario: Сбор налогов

- **WHEN** выполнена `collectMonthlyTaxes()`
- **THEN** 8 счётчиков `taxes` обнулены, `population.atLevel` заполнен по
  домам 1..MAX_BUILDINGS-1, collected/uncollected накоплены по
  `housePopulation * taxMultiplier` (с поправкой сложности), казна увеличена
  на collected-суммы с поправкой процента налога, проценты облагаемых
  пересчитаны (`finance.c:166–239`)

#### Scenario: Выплата жалованья войск

- **WHEN** выполнена `payMonthlyWages()`
- **THEN** казна уменьшена на `wages * workersEmployed / 10 / 12`,
  `wagesSoFar` увеличена на ту же сумму, `wageRatePaidThisYear` увеличена на
  `wages` (`finance.c:241–247`)

#### Scenario: Проценты при минусовой казне

- **WHEN** выполнена `payMonthlyInterest()` при казне < 0
- **THEN** казна уменьшена на `calc_adjust_with_percentage(-treasury, 10) /
  12`, `interestSoFar` увеличена на ту же сумму; при казне >= 0 — не
  изменяется (`finance.c:249–256`)

#### Scenario: Жалованье императора

- **WHEN** выполнена `payMonthlySalary()` при `cityFinanceOutOfMoney()` == 0
- **THEN** `salarySoFar` и `emperor.personalSavings` увеличены на
  `emperor.salaryAmount`, казна уменьшена на `emperor.salaryAmount`; при
  кончившихся деньгах — не изменяется (`finance.c:258–265`)

### Requirement: Годовая обработка `cityFinanceHandleYearChange`

Модуль SHALL определить `cityFinanceHandleYearChange()` — порт
`finance.c:394–399`: вызывает в порядке `resetTaxes()`,
`copyAmountsToLastYear()`, `payTribute()` — сброс налогов, перенос всех
статей текущего года в прошлый и выплату дани.

#### Scenario: Порядок вызовов

- **WHEN** вызван `cityFinanceHandleYearChange()`
- **THEN** выполнены `resetTaxes`, `copyAmountsToLastYear`, `payTribute` в
  этом порядке (`finance.c:394–399`)

#### Scenario: Перенос сумм в прошлый год

- **WHEN** выполнена `copyAmountsToLastYear()`
- **THEN** все статьи `lastYear` (wages, exports, imports, construction,
  interest, salary, sundries, donated) равны накопленным значениям текущего
  года, накопленные значения обнулены; `wageRatePaidLastYear` и
  `stolenLastYear` перенесены из this-year-полей (`finance.c:293–331`)

#### Scenario: Дань при долге города

- **WHEN** выполнена `payTribute()` при казне <= 0
- **THEN** `tributeNotPaidLastYear` равен 1, `tributeNotPaidTotalYears`
  увеличена на 1, `lastYear.expenses.tribute` равен 0 (`finance.c:348–353`)

#### Scenario: Дань при убытке

- **WHEN** выполнена `payTribute()` при income <= expenses и казне > 0
- **THEN** `tributeNotPaidTotalYears` обнулена; дань фиксирована по
  населению: 200 (> 2000), 100 (> 1000), иначе 0 (`finance.c:354–363`)

#### Scenario: Дань при прибыли

- **WHEN** выполнена `payTribute()` при income > expenses и казне > 0
- **THEN** дань — максимум из фиксированной по населению (500/400/300/225/
  150/50 по порогам 5000/3000/2000/1000/500) и 25% прибыли; казна уменьшена
  на дань; `lastYear.balance` равен казне, `lastYear`-итоги пересчитаны с
  данью (`finance.c:364–392`)

### Requirement: Геттеры обзоров финансов

Модуль SHALL определить `cityFinanceOverviewLastYear()` и
`cityFinanceOverviewThisYear()` — порты `finance.c:401–409`: возвращают
обзоры `cityData.finance.lastYear` и `cityData.finance.thisYear` (C-указатели
`const finance_overview *` — ссылки на те же объекты, без копирования).

#### Scenario: Обзоры возвращены

- **WHEN** вызваны `cityFinanceOverviewLastYear()` и
  `cityFinanceOverviewThisYear()`
- **THEN** возвращены ссылки на `cityData.finance.lastYear` и
  `cityData.finance.thisYear` соответственно; изменения обзора видны через
  глобал (`finance.c:401–409`)

### Requirement: Зависимости модуля

Модуль SHALL опираться на перенесённые зависимости: глобал `cityData` с
подструктурами `finance`, `taxes`, `labor`, `population`, `emperor`,
`religion`, `buildingGet` и поля `Building`, `modelGetHouse` +
`taxMultiplier`, `HouseLevel.SMALL_VILLA`, тип `FinanceOverview`.
Отсутствующие `calcAdjustWithPercentage` (`core/Calc.kt`) и `gameTimeMonth`
(`game/Time.kt`) SHALL быть добавлены как **заглушки** по правилу
stubs-and-markers.md.

#### Scenario: Состав зависимостей

- **WHEN** прочитаны файлы-владельцы зависимостей
- **THEN** `city/DataPrivate.kt` содержит `cityData` со всеми подструктурами
  модуля; `building/Building.kt` — `buildingGet`, `MAX_BUILDINGS` и поля
  `Building`; `building/Model.kt` — `modelGetHouse` с `taxMultiplier`;
  `building/Type.kt` — `HouseLevel.SMALL_VILLA`; ни один владелец не
  изменяется

#### Scenario: Заглушки зависимостей

- **WHEN** прочитаны `core/Calc.kt` и `game/Time.kt` после переноса
- **THEN** `core/Calc.kt` содержит `calcAdjustWithPercentage` с KDoc
  **заглушка** (C `calc_adjust_with_percentage`, `core/calc.c`; последствия —
  оценка налогов и проценты без поправки); `game/Time.kt` содержит
  `gameTimeMonth` с KDoc **заглушка** (C `game_time_month`, `game/time.c`;
  последствия — оценка всегда на 12 месяцев); существующие функции обоих
  файлов не изменены

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления модуля: файла-заголовка
(каким C-модулям соответствует) и каждой функции (C-имя, `@param`/`@return`,
нетривиальные детали — в частности, удвоение экспорта при Нептуне, формулы
дани и порядок месячной обработки).

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Finance.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами — `@param`/`@return`; расхождения с C (если допущены) записаны

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/finance.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/finance.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `finance.done`
