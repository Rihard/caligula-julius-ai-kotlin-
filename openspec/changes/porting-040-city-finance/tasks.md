# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/finance.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Finance.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация:
  чтение KDoc файла выполнено, состояние зафиксировано (ожидаемо: заглушка —
  тип `FinanceOverview` + 8 функций-заглушек → переписывание, D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): глобал `cityData` — `city/DataPrivate.kt:1777`; подструктуры
  `finance` (`CityDataFinance`, все 16 полей), `taxes` (`CityDataTaxes` +
  `Monthly`/`Yearly`), `labor` (`wages`, `workersEmployed`), `population`
  (`atLevel`, `population`), `emperor` (`salaryAmount`, `personalSavings`),
  `religion` (`neptuneDoubleTradeActive`) — `city/DataPrivate.kt`;
  `buildingGet`, `MAX_BUILDINGS` и поля `Building` (`state`, `houseSize`,
  `houseTaxCoverage`, `subtypeHouseLevel`, `housePopulation`,
  `taxIncomeOrStorage`) — `building/Building.kt`; `BuildingState.IN_USE`;
  `modelGetHouse` + `taxMultiplier` — `building/Model.kt`;
  `HouseLevel.SMALL_VILLA` — `building/Type.kt`; тип `FinanceOverview` —
  `city/Finance.kt`. Ожидаемо: всё перечислено присутствует; отсутствуют
  `calcAdjustWithPercentage` и `gameTimeMonth` — заглушки в тасках 2.2–2.3
  (D4). Верификация: каждая зависимость найдена в своём файле-владельце
  (имя и строка зафиксированы); поиск `calcAdjustWithPercentage|gameTimeMonth`
  по `src/main/kotlin` подтверждает отсутствие существующих объявлений.
- [x] 2.2 Добавить в `core/Calc.kt` заглушку `calcAdjustWithPercentage(value,
  percentage)` — C `calc_adjust_with_percentage` (`core/calc.c`): тождество
  (возвращает `value`), KDoc по правилу stubs-and-markers.md — слово
  **заглушка**, C-файл, что делает C (поправка значения на процент),
  последствия (оценка налогов и месячный сбор без поправки процента налога —
  collected-суммы завышены); существующие функции файла не изменяются (D4).
  Верификация: функция объявлена в `core/Calc.kt`; KDoc содержит **заглушку**
  и последствия; `mvn compile` без ошибок.
- [x] 2.3 Добавить в `game/Time.kt` заглушку `gameTimeMonth()` — C
  `game_time_month` (`game/time.c`): возвращает 0, KDoc по образцу
  `gameTimeDay` — слово **заглушка**, C-файл, что делает C (текущий месяц
  года), последствия (`(12 - gameTimeMonth())` всегда 12 — оценки жалованья
  и налогов всегда на полные 12 месяцев); существующие функции файла не
  изменяются (D4). Верификация: функция объявлена в `game/Time.kt`; KDoc
  содержит **заглушку** и последствия; `mvn compile` без ошибок.

## 3. Конвертация

- [x] 3.1 Переписать `src/main/kotlin/com/bsl90/exp/julius/city/Finance.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `city/finance.c` +
  `city/finance.h` в один файл в C-порядке (D1, D2) — KDoc файла-заголовка;
  тип `FinanceOverview` (+ `Income`/`Expenses`) сохраняется без изменений
  (D1); `private const val MAX_HOUSE_LEVELS = 20` (D3); 23 публичных
  top-level `fun` в C-порядке `finance.c:12–409` (D2):
  `cityFinanceTreasury`, `cityFinanceOutOfMoney`, `cityFinanceTaxPercentage`,
  `cityFinanceChangeTaxPercentage`, `cityFinancePercentageTaxedPeople`,
  `cityFinanceEstimatedTaxIncome`, `cityFinanceEstimatedWages`,
  `cityFinanceProcessImport`, `cityFinanceProcessExport`,
  `cityFinanceProcessCheat`, `cityFinanceProcessStolen`,
  `cityFinanceProcessDonation`, `cityFinanceProcessSundry`,
  `cityFinanceProcessConstruction`, `cityFinanceUpdateInterest`,
  `cityFinanceUpdateSalary`, `cityFinanceCalculateTotals`,
  `cityFinanceEstimateWages`, `cityFinanceEstimateTaxes`,
  `cityFinanceHandleMonthChange`, `cityFinanceHandleYearChange`,
  `cityFinanceOverviewLastYear`, `cityFinanceOverviewThisYear`; 7 static-
  хелперов → `private fun` на своих местах в C-порядке (D3):
  `collectMonthlyTaxes`, `payMonthlyWages`, `payMonthlyInterest`,
  `payMonthlySalary`, `resetTaxes`, `copyAmountsToLastYear`, `payTribute`;
  C-`int`-параметры — `Int` (D2-прецедент); геттеры обзоров возвращают
  ссылки на `cityData.finance.lastYear`/`thisYear` без копирования (D6);
  C-логика переносится дословно с пометками в KDoc (D5): целочисленное
  деление `wages * workersEmployed / 10 / 12`, проценты `(-treasury) * 10% /
  12`, три ветки дани с порогами населению и `max(25% прибыли, фиксированная)`,
  обнуление `tribute` в конце `calculateTotals`, удвоение экспорта при
  Нептуне, деление collected/uncollected на 2 с процентом налога, обход
  зданий с `i = 1`, порядок месячной обработки; KDoc на русском у каждой
  функции (C-имя, `@param`/`@return`, расхождения с C — в KDoc). Верификация:
  файл содержит тип `FinanceOverview`, все 23 публичные функции и 7
  `private`-хелперов в C-порядке; ни одной пометки **заглушка** в KDoc
  функций модуля; структура соответствует спеке `porting-040-city-finance`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка без
  ошибок (включая `city/Finance.kt`, `core/Calc.kt`, `game/Time.kt`); при
  ошибках — исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/finance.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более нигде
  не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.