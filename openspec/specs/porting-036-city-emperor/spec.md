# porting-036-city-emperor Specification

## Purpose

Модуль императора Julius: сценарная инициализация (милость, личные
сбережения, ранг, жалованье), месячный апдейт (машина состояний долга города
со спасательным займом и вторжение Цезаря с волнами, отступлениями и
предупреждениями), подарки императору трёх размеров со штрафом за
«передозировку», жалованье по рангу и пожертвования сбережений в казну —
порт модуля `city/emperor.c` (+ `city/emperor.h`) на Kotlin.

## Requirements

### Requirement: Файл модуля `city/Emperor.kt`

Весь модуль `city/emperor.c` + `city/emperor.h` SHALL жить в одном Kotlin-файле
`city/Emperor.kt`: KDoc файла-заголовка → константы (`GIFT_MODEST`,
`GIFT_GENEROUS`, `GIFT_LAVISH`, `SALARY_FOR_RANK`) → тип `EmperorGift` →
функции в C-порядке `emperor.c`. C-функции — top-level `fun` с camelCase-именем
и префиксом модуля; static-функции — `private fun`.

#### Scenario: Состав файла

- **WHEN** прочитан `city/Emperor.kt`
- **THEN** файл содержит все 24 функции модуля в C-порядке `emperor.c`
  (22 публичные + `updateDebtState`, `processCaesarInvasion`); других файлов
  модуля не создаётся (объявления зависимостей живут в файлах своих C-модулей)

#### Scenario: Видимость хелперов

- **WHEN** прочитаны объявления `updateDebtState`, `processCaesarInvasion`
- **THEN** каждая — `private fun` (в C — `static`, `emperor.c:33,88`)

#### Scenario: Сохранение существующих объявлений

- **WHEN** прочитан `city/Emperor.kt` после перезаписи
- **THEN** константы `GIFT_MODEST = 0`, `GIFT_GENEROUS = 1`, `GIFT_LAVISH = 2`
  и тип `EmperorGift(id, cost)` присутствуют (их используют `city/Data.kt` и
  `city/DataPrivate.kt`)

### Requirement: Сценарная инициализация `cityEmperorInitScenario`

Модуль SHALL определить `cityEmperorInitScenario(rank)` — порт
`city_emperor_init_scenario` (`emperor.c:16–31`): `ratings.favor =
scenarioStartingFavor()`, `emperor.personalSavings =
scenarioStartingPersonalSavings()`, `emperor.playerRank = rank`; в ветке
кастомного сценария (`scenarioIsCustom()`) — `personalSavings = 0`,
`playerRank = scenarioPropertyPlayerRank()` и тот же ранг для жалованья;
ранг жалованья ограничен сверху 10; в конце `cityEmperorSetSalaryRank`.

#### Scenario: Обычный сценарий

- **WHEN** вызван `cityEmperorInitScenario(rank)` при
  `scenarioIsCustom() == 0`
- **THEN** `cityData.ratings.favor` равен результату `scenarioStartingFavor()`,
  `cityData.emperor.personalSavings` — результату
  `scenarioStartingPersonalSavings()`, `playerRank = rank`, а вызван
  `cityEmperorSetSalaryRank(min(rank, 10))`

#### Scenario: Кастомный сценарий

- **WHEN** вызван `cityEmperorInitScenario(rank)` при
  `scenarioIsCustom() != 0`
- **THEN** `personalSavings = 0`, `playerRank` и ранг жалованья равны
  результату `scenarioPropertyPlayerRank()` (параметр `rank` не используется)

#### Scenario: Ограничение ранга жалованья

- **WHEN** вычисленный ранг жалованья больше 10
- **THEN** он равен 10 (`emperor.c:27–29`)

### Requirement: Месячный апдейт `cityEmperorUpdate`

Модуль SHALL определить `cityEmperorUpdate()` — порт `city_emperor_update`
(`emperor.c:156–160`): последовательный вызов `updateDebtState()`, затем
`processCaesarInvasion()`.

#### Scenario: Порядок вызовов

- **WHEN** вызван `cityEmperorUpdate()`
- **THEN** сначала выполнена `updateDebtState()`, затем `processCaesarInvasion()`
  (C-порядок `emperor.c:158–159`)

### Requirement: Машина состояний долга `updateDebtState`

Приватная `updateDebtState()` SHALL переносить `update_debt_state`
(`emperor.c:33–86`): при `finance.treasury >= 0` — `monthsInDebt = -1` и
выход; иначе по `debtState` (0–3) — спасательный заём, сообщения о долге,
счётчик месяцев (инкремент при `gameTimeDay() == 0`) и штрафы милости/
процветания (детали — в сценариях).

#### Scenario: Казна неположительна

- **WHEN** `cityData.finance.treasury >= 0` при вызове `updateDebtState()`
- **THEN** `monthsInDebt = -1`, остальные ветки не выполняются

#### Scenario: Первый долг — спасательный заём

- **WHEN** казна отрицательна и `debtState == 0`
- **THEN** вычислен `rescueLoan = difficultyAdjustMoney(scenarioRescueLoan())`,
  вызваны `cityFinanceProcessDonation(rescueLoan)` и
  `cityFinanceCalculateTotals()`, `debtState = 1`, `monthsInDebt = 0`,
  опубликовано `MESSAGE_CITY_IN_DEBT`, вызван
  `cityRatingsReduceProsperityAfterBailout()`

#### Scenario: Повторный долг

- **WHEN** казна отрицательна и `debtState == 1`
- **THEN** `debtState = 2`, `monthsInDebt = 0`, опубликовано
  `MESSAGE_CITY_IN_DEBT_AGAIN`, вызван `cityRatingsChangeFavor(-5)`

#### Scenario: Состояние 2 — счётчик месяцев

- **WHEN** `debtState == 2`, `monthsInDebt == -1` и `gameTimeDay() == 0`
- **THEN** опубликовано `MESSAGE_CITY_IN_DEBT_AGAIN`, `monthsInDebt` обнулён и
  инкрементирован (итого 1); при `monthsInDebt >= 12` — `debtState = 3`,
  `monthsInDebt = 0` и (при `figure.imperialSoldiers == 0`)
  `MESSAGE_CITY_STILL_IN_DEBT` + `cityRatingsChangeFavor(-10)`

#### Scenario: Состояние 3 — ограничение милости

- **WHEN** `debtState == 3` и счётчик достиг 12
- **THEN** `debtState = 4`, `monthsInDebt = 0` и (при
  `figure.imperialSoldiers == 0`) вызван `cityRatingsLimitFavor(10)`

### Requirement: Вторжение Цезаря `processCaesarInvasion`

Приватная `processCaesarInvasion()` SHALL переносить
`process_caesar_invasion` (`emperor.c:88–154`): четыре ветви — вторжение идёт
(`figure.imperialSoldiers`: пауза/отступление/продолжение по милости), армия
разгромлена (`soldiersKilled >= size`), предупреждение о гневе Цезаря
(`daysUntilInvasion <= 0` при `favor <= 10`) и запуск вторжения (отсчёт
`daysUntilInvasion` достигает 0, размер по `count`) — детали в сценариях.

#### Scenario: Вторжение идёт — высокая милость

- **WHEN** `figure.imperialSoldiers != 0`, `favor >= 35` и
  `durationDayCountdown < 176`
- **THEN** декремент счётчика выполнен и вызван `formationCaesarPause()`

#### Scenario: Вторжение идёт — отступление

- **WHEN** `figure.imperialSoldiers != 0`, `favor >= 22` (но не выполнена
  первая ветка) и `durationDayCountdown > 0`
- **THEN** вызван `formationCaesarRetreat()`; при
  `retreatMessageShown == 0` — флаг выставлен в 1 и опубликовано
  `MESSAGE_CAESAR_ARMY_RETREAT`

#### Scenario: Осада продолжается

- **WHEN** `figure.imperialSoldiers != 0`, `favor >= 22` и
  `durationDayCountdown == 0`
- **THEN** опубликовано `MESSAGE_CAESAR_ARMY_CONTINUE` (год прошёл, осада
  продолжается — `emperor.c:102–104`)

#### Scenario: Разгром армии Цезаря

- **WHEN** `figure.imperialSoldiers == 0`, `invasion.soldiersKilled != 0` и
  `invasion.soldiersKilled >= invasion.size`
- **THEN** `invasion.size = 0`, `invasion.soldiersKilled = 0`; при
  `favor < 35` — `cityRatingsChangeFavor(10)` и сообщение
  `MESSAGE_CAESAR_RESPECT_1`/`_2`/`_3` по `count` (`< 2` / `< 3` / иначе)

#### Scenario: Предупреждение о гневе Цезаря

- **WHEN** вторжения нет, разгрома нет и `invasion.daysUntilInvasion <= 0` при
  `favor <= 10`
- **THEN** `warningsGiven++`, `daysUntilInvasion = 192`; при
  `warningsGiven <= 1` — опубликовано `MESSAGE_CAESAR_WRATH`

#### Scenario: Запуск вторжения

- **WHEN** `invasion.daysUntilInvasion` после декремента стал 0
- **THEN** размер выбран по `count` (0 → 32, 1 → 64, 2 → 96, иначе 144); при
  ненулевом возврате `scenarioInvasionStartFromCaesar(size)` — `count++`,
  `durationDayCountdown = 192`, `retreatMessageShown = 0`, `size` и
  `soldiersKilled = 0`; при нулевом — состояние вторжения не меняется

### Requirement: Подарки императора

Модуль SHALL определить восемь функций подарков — порты `emperor.c:162–268`:
`cityEmperorInitSelectedGift()`, `cityEmperorSetGiftSize(size)`,
`cityEmperorSelectedGiftSize()`, `cityEmperorGetGift(size)`,
`cityEmperorCanSendGift(size)`, `cityEmperorCalculateGiftCosts()`,
`cityEmperorSendGift()` и `cityEmperorMonthsSinceGift()` — стоимость подарков
от личных сбережений, отправка со штрафом за «передозировку» (детали — в
сценариях).

#### Scenario: Стоимость подарков

- **WHEN** вызван `cityEmperorCalculateGiftCosts()` при
  `personalSavings = S`
- **THEN** `gifts[GIFT_MODEST].cost = S / 8 + 20`,
  `gifts[GIFT_GENEROUS].cost = S / 4 + 50`, `gifts[GIFT_LAVISH].cost =
  S / 2 + 100` (целочисленное деление — `emperor.c:200–202`)

#### Scenario: Инициализация выбранного подарка

- **WHEN** вызван `cityEmperorInitSelectedGift()` и
  `selectedGiftSize == GIFT_LAVISH`, а `cityEmperorCanSendGift(GIFT_LAVISH)`
  ложен
- **THEN** `selectedGiftSize` понижен до `GIFT_GENEROUS`; та же проверка
  понижает `GIFT_GENEROUS` до `GIFT_MODEST` (`emperor.c:164–169`)

#### Scenario: Выбор размера подарка

- **WHEN** вызван `cityEmperorSetGiftSize(size)`
- **THEN** при `gifts[size].cost <= personalSavings` — `selectedGiftSize =
  size` и возврат 1; иначе возврат 0 без изменения выбора

#### Scenario: Отправка подарка

- **WHEN** вызван `cityEmperorSendGift()` при валидном `selectedGiftSize`
  (`GIFT_MODEST..GIFT_LAVISH`) и `cost <= personalSavings`
- **THEN** начислена милость по ступени `giftOverdosePenalty` (0 → 1 → 2 → 3 →
  4; бонусы: ступень 0 — +3/+5/+10, ступень 1 — +1/+3/+5, ступень 2 — 0/+1/+3,
  ступень 3 — 0/0/+1 по размерам MODEST/GENEROUS/LAVISH; ступени 1–3
  повышают penalty на 1), `monthsSinceGift = 0`, `gifts[size].id++` с
  обнулением при достижении 4, `personalSavings -= cost` (`emperor.c:205–263`)

#### Scenario: Невалидный или не по карману подарок

- **WHEN** `selectedGiftSize` вне диапазона `GIFT_MODEST..GIFT_LAVISH` либо
  `cost > personalSavings`
- **THEN** `cityEmperorSendGift()` возвращает управление без побочных эффектов

#### Scenario: Получение подарка

- **WHEN** вызваны `cityEmperorGetGift(size)` и
  `cityEmperorSelectedGiftSize()` / `cityEmperorCanSendGift(size)`
- **THEN** `cityEmperorGetGift` возвращает сам элемент `gifts[size]`
  (мутируется на месте — C `const emperor_gift *`, `emperor.c:187–190`);
  геттеры возвращают соответствующие поля без побочных эффектов

### Requirement: Жалованье по рангу

Модуль SHALL определить константу `SALARY_FOR_RANK` — порт
`const int SALARY_FOR_RANK[11]` (`emperor.c:14`: `{0, 2, 5, 8, 12, 20, 30, 40,
60, 80, 100}`) — и функции `cityEmperorSalaryForRank(rank)` (элемент массива
по рангу), `cityEmperorSetSalaryRank(rank)` (устанавливает `salaryRank` и
`salaryAmount`), `cityEmperorSalaryRank()` и `cityEmperorSalaryAmount()`
(геттеры).

#### Scenario: Жалованье по рангу

- **WHEN** вызван `cityEmperorSalaryForRank(rank)`
- **THEN** возвращён `SALARY_FOR_RANK[rank]` без проверки границ (как в C —
  `emperor.c:270–273`)

#### Scenario: Установка ранга жалованья

- **WHEN** вызван `cityEmperorSetSalaryRank(rank)`
- **THEN** `emperor.salaryRank = rank` и `emperor.salaryAmount =
  SALARY_FOR_RANK[rank]` (`emperor.c:275–279`)

### Requirement: Сбережения, ранг и пожертвования

Модуль SHALL определить геттеры `cityEmperorPersonalSavings()` /
`cityEmperorRank()`, пять функций пожертвований (`cityEmperorInitDonationAmount`,
`cityEmperorSetDonationAmount`, `cityEmperorChangeDonationAmount`,
`cityEmperorDonateSavingsToCity`, `cityEmperorDonateAmount` — порты
`emperor.c:291–328`) и `cityEmperorMarkSoldierKilled()` (`emperor.c:330–333`).

#### Scenario: Инициализация суммы пожертвования

- **WHEN** вызван `cityEmperorInitDonationAmount()` при
  `donateAmount > personalSavings`
- **THEN** `donateAmount` обрезан до `personalSavings` (`emperor.c:301–306`)

#### Scenario: Установка и изменение суммы

- **WHEN** вызваны `cityEmperorSetDonationAmount(amount)` либо
  `cityEmperorChangeDonationAmount(change)`
- **THEN** `donateAmount` равен `calcBound(amount, 0, personalSavings)`
  соответственно `calcBound(donateAmount + change, 0, personalSavings)`
  (`emperor.c:308–316`)

#### Scenario: Пожертвование сбережений

- **WHEN** вызван `cityEmperorDonateSavingsToCity()`
- **THEN** вызваны `cityFinanceProcessDonation(donateAmount)`,
  `personalSavings -= donateAmount` и `cityFinanceCalculateTotals()` — в этом
  порядке (`emperor.c:318–323`)

#### Scenario: Убитый солдат

- **WHEN** вызван `cityEmperorMarkSoldierKilled()`
- **THEN** `invasion.soldiersKilled` увеличен на 1 (`emperor.c:330–333`)

### Requirement: Заглушки зависимостей

Модуль SHALL опираться на 14 зависимостей и 9 констант сообщений,
отсутствующих в Kotlin-реализации, покрытые заглушками (слово «заглушка» в
KDoc каждой, с C-файлом реальной реализации): дополнения к `city/Message.kt`,
`city/Finance.kt`, `city/Ratings.kt`, `core/Calc.kt`, `figure/Formation.kt`,
`scenario/Property.kt`; `scenario/Invasion.kt` — новый файл-владелец.
Существующие зависимости используются как есть (состав — в сценариях).

#### Scenario: Состав заглушек

- **WHEN** прочитаны файлы-владельцы зависимостей
- **THEN** `city/Message.kt` содержит константы `MESSAGE_CITY_IN_DEBT = 16`,
  `MESSAGE_CITY_IN_DEBT_AGAIN = 17`, `MESSAGE_CITY_STILL_IN_DEBT = 18`,
  `MESSAGE_CAESAR_WRATH = 19`, `MESSAGE_CAESAR_ARMY_CONTINUE = 20`,
  `MESSAGE_CAESAR_ARMY_RETREAT = 21`, `MESSAGE_CAESAR_RESPECT_1 = 106`,
  `MESSAGE_CAESAR_RESPECT_2 = 107`, `MESSAGE_CAESAR_RESPECT_3 = 108`
  (`city/message.h:44–49,132–134`); `city/Finance.kt` —
  `cityFinanceProcessDonation(amount: Int)` (`city/finance.h:26`) и
  `cityFinanceCalculateTotals()` (`city/finance.h:36`); `city/Ratings.kt` —
  `cityRatingsReduceProsperityAfterBailout()` (`city/ratings.h:23`),
  `cityRatingsChangeFavor(amount: Int)` (`city/ratings.h:31`),
  `cityRatingsLimitFavor(maxFavor: Int)` (`city/ratings.h:37`); `core/Calc.kt`
  — `calcBound(value: Int, min: Int, max: Int): Int` (`core/calc.h:79`);
  `figure/Formation.kt` — `formationCaesarPause()` (`figure/formation.h:150`)
  и `formationCaesarRetreat()` (`figure/formation.h:152`); `scenario/Property.kt`
  — `scenarioIsCustom()` (`scenario/property.h:12`),
  `scenarioStartingFavor()` (`property.h:23`),
  `scenarioStartingPersonalSavings()` (`property.h:24`),
  `scenarioPropertyPlayerRank()` (`property.h:54`),
  `scenarioRescueLoan()` (`property.h:62`); `scenario/Invasion.kt` —
  `scenarioInvasionStartFromCaesar(size: Int): Int`
  (`scenario/invasion.h:17`)

#### Scenario: Компиляция Emperor.kt

- **WHEN** проект компилируется после переноса модуля
- **THEN** все 14 зависимостей и 9 констант разрешаются в `city/Emperor.kt`
  без правок других файлов

#### Scenario: KDoc заглушек

- **WHEN** прочитан KDoc каждой заглушки
- **THEN** содержит слово «заглушка», имя C-файла реальной реализации
  (`city/finance.c`, `city/ratings.c`, `core/calc.c`, `figure/formation.c`,
  `scenario/property.c`, `scenario/invasion.c`), что делает C, и последствие
  для вызывающего кода

#### Scenario: Существующие зависимости не изменены

- **WHEN** проект компилируется после переноса модуля
- **THEN** `cityData` (подструктуры `emperor`, `finance`, `ratings`,
  `figure`), `cityMessagePost`, `gameTimeDay`, `difficultyAdjustMoney`
  используются как есть, без правок

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления модуля: файла-заголовка
(каким C-модулям соответствует), каждой функции (C-имя, `@param`/`@return`,
нетривиальные детали — в частности, что `cityEmperorGetGift` возвращает
элемент массива, а не копию, и что `SALARY_FOR_RANK` — порт C-массива).

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Emperor.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами — `@param`/`@return`; расхождения с C (если допущены) записаны

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/emperor.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/emperor.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `emperor.done`
