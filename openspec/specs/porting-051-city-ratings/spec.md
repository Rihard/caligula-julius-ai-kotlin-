# porting-051-city-ratings Specification

## Purpose

Модуль рейтингов города Julius — культура, процветание, мир и милость
императора: геттеры/сеттеры четырёх рейтингов и выбранного рейтинга, коды
объяснений (причины), учёт преступников/бунтовщиков/разрушенных зданий,
изменение и ограничение милости, годовые пересчёты всех четырёх рейтингов с
учётом дани, жалованья, вех и сценарных критериев — порт модуля
`city/ratings.c` (+ `city/ratings.h`) на Kotlin.

## Requirements

### Requirement: Файл модуля `city/Ratings.kt`

Весь модуль `city/ratings.c` + `city/ratings.h` SHALL жить в одном
Kotlin-файле `city/Ratings.kt` (перепись файла-заглушки): KDoc
файла-заголовка → enum `SelectedRating` → 18 публичных top-level `fun` в
C-порядке `ratings.c:12–598`, 9 static-хелперов — `private fun` на своих
местах в C-порядке. Собственное состояние модуля — только через
`cityData.ratings`.

#### Scenario: Состав файла

- **WHEN** прочитан `city/Ratings.kt`
- **THEN** файл содержит enum `SelectedRating`, 18 публичных функций в
  C-порядке и 9 `private`-хелперов на местах в C-порядке; других файлов
  модуля не создаётся; содержимое `.c` и `.h` — в одном файле

#### Scenario: Файл переписан, без заглушек

- **WHEN** прочитан `city/Ratings.kt` после переноса
- **THEN** ни одна функция модуля не помечена **заглушкой** в KDoc; все 18
  публичных функций и 9 хелперов имеют реальные тела (прежние 4 функции-
  заглушки заменены)

### Requirement: Enum `SelectedRating`

Модуль SHALL определить `enum class SelectedRating(val value: Int)` +
`fromValue` — порт enum `selected_rating` из `ratings.h:6–12`: `NONE(0)`,
`CULTURE(1)`, `PROSPERITY(2)`, `PEACE(3)`, `FAVOR(4)`. Числовые значения
совпадают с C-перечислением (прецедент — `BuildingState`).

#### Scenario: Значения enum

- **WHEN** прочитан `SelectedRating`
- **THEN** `NONE.value = 0`, `CULTURE.value = 1`, `PROSPERITY.value = 2`,
  `PEACE.value = 3`, `FAVOR.value = 4`; `fromValue(3)` возвращает `PEACE`
  (`ratings.h:6–12`)

### Requirement: Геттеры и сеттеры рейтингов

Модуль SHALL определить `cityRatingCulture()`, `cityRatingProsperity()`,
`cityRatingPeace()`, `cityRatingFavor()` (порт `ratings.c:12–30` — прямые
чтения полей `cityData.ratings`), `cityRatingSelected()` (`:32–35` —
`SelectedRating.fromValue(selected)`), `cityRatingSelect(rating)` (`:37–40`
— запись `selected = rating.value`) и `cityRatingSelectedExplanation()`
(`:42–56` — switch по выбранному рейтингу: код объяснения культуры/
процветания/мира/милости, по умолчанию 0).

#### Scenario: Геттеры рейтингов

- **WHEN** вызваны `cityRatingCulture()`, `cityRatingProsperity()`,
  `cityRatingPeace()`, `cityRatingFavor()` при
  `cityData.ratings.culture = 40`, `prosperity = 55`, `peace = 70`,
  `favor = 50`
- **THEN** возвращены 40, 55, 70, 50 соответственно (`ratings.c:12–30`)

#### Scenario: Выбор рейтинга и его объяснение

- **WHEN** вызван `cityRatingSelect(SelectedRating.PEACE)` при
  `peaceExplanation = 3`, затем вызван `cityRatingSelectedExplanation()`
- **THEN** `cityData.ratings.selected = 3`; возвращено 3 (`ratings.c:37–56`)

### Requirement: Процветание после спасательного займа

Модуль SHALL определить `cityRatingsReduceProsperityAfterBailout()` (порт
`ratings.c:58–65` — `prosperity -= 3` с ограничением снизу 0 и
`prosperityExplanation = 8`).

#### Scenario: Снижение процветания после займа

- **WHEN** вызван `cityRatingsReduceProsperityAfterBailout()` при
  `prosperity = 2`
- **THEN** `prosperity = 0` (не −1), `prosperityExplanation = 8`
  (`ratings.c:58–65`)

### Requirement: Учёт событий рейтинга мира

Модуль SHALL определить `cityRatingsPeaceBuildingDestroyed(type)` (порт
`ratings.c:67–87` — switch по `BuildingType`: палатки, префектура, инженерный
пост, колодец, форт, parade ground, ворота и башня не считаются; остальные
увеличивают `peaceDestroyedBuildings` с ограничением 12),
`cityRatingsPeaceRecordCriminal()` (`:89–92` — `peaceNumCriminals++`) и
`cityRatingsPeaceRecordRioter()` (`:94–98` — `peaceNumRioters++` и
`peaceRiotCause = cityData.sentiment.lowMoodCause`).

#### Scenario: Разрушение здания

- **WHEN** вызван `cityRatingsPeaceBuildingDestroyed(BuildingType.TOWER)`
  при `peaceDestroyedBuildings = 0`, затем
  `cityRatingsPeaceBuildingDestroyed(BuildingType.WAREHOUSE)`
- **THEN** после башни счётчик не изменился (исключаемый тип); после
  склада — `peaceDestroyedBuildings = 1` (`ratings.c:67–87`)

#### Scenario: Ограничение счётчика разрушений

- **WHEN** `peaceDestroyedBuildings` доведено до 12 и вызвана ещё одна
  фиксация разрушения нетривиального типа
- **THEN** `peaceDestroyedBuildings = 12` (лимит) (`ratings.c:84–86`)

#### Scenario: Запись бунтовщика

- **WHEN** вызван `cityRatingsPeaceRecordRioter()` при
  `cityData.sentiment.lowMoodCause = 4`
- **THEN** `peaceNumRioters++` и `peaceRiotCause = 4` (`ratings.c:94–98`)

### Requirement: Изменение милости императора

Модуль SHALL определить `cityRatingsChangeFavor(amount)` (порт
`ratings.c:100–103` — `favor = calcBound(favor + amount, 0, 100)`),
`cityRatingsResetFavorEmperorChange()` (`:105–108` — `favor = 50`),
`cityRatingsReduceFavorMissedRequest(penalty)` (`:110–114` —
`cityRatingsChangeFavor(-penalty)` + `favorIgnoredRequestPenalty = penalty`)
и `cityRatingsLimitFavor(maxFavor)` (`:116–121` — ограничение `favor`
сверху).

#### Scenario: Изменение милости с ограничением

- **WHEN** вызван `cityRatingsChangeFavor(-60)` при `favor = 50`, затем
  `cityRatingsChangeFavor(10)`
- **THEN** после первого вызова `favor = 0` (clamp), после второго — 10
  (`ratings.c:100–103`)

#### Scenario: Штраф за проигнорированный запрос

- **WHEN** вызван `cityRatingsReduceFavorMissedRequest(4)` при
  `favor = 50`
- **THEN** `favor = 46`, `favorIgnoredRequestPenalty = 4` (`ratings.c:110–114`)

### Requirement: Объяснения рейтингов

Модуль SHALL определить private-хелперы `updateCultureExplanation()`,
`hasMadeMoney()`, `updateProsperityExplanation()`, `updatePeaceExplanation()`
и публичные `cityRatingsUpdateFavorExplanation()` (порт `ratings.c:255–296` —
штраф жалованья + 13 веток кода объяснения) и `cityRatingsUpdateExplanations()`
(`:298–304` — последовательный вызов четырёх обновлений).

#### Scenario: Объяснение культуры

- **WHEN** вызван `updateCultureExplanation()` при `religionCoverage = 90`,
  покрытии театра 95, библиотеки 95, школы 95, академии 95
- **THEN** `cultureExplanation = 4` (минимум — религия) (`ratings.c:123–151`)

#### Scenario: Деньги заработаны

- **WHEN** вызван `hasMadeMoney()` при
  `lastYear.expenses.construction + treasury = 1000` и
  `prosperityTreasuryLastYear = 800`
- **THEN** возвращено true; при `prosperityTreasuryLastYear = 1200` — false
  (`ratings.c:153–157`)

#### Scenario: C-quirk академии в объяснении культуры

- **WHEN** покрытие академии меньше текущего минимума, а все остальные
  покрытия выше
- **THEN** `cultureExplanation = 3`, но `minPercentage` не обновляется —
  последующие сравнения идут со старым минимумом (дословный перенос C)
  (`ratings.c:146–149`)

#### Scenario: Объяснение процветания

- **WHEN** вызван `updateProsperityExplanation()` при `prosperity = 50`,
  прибыли (+5), остальное нейтрально
- **THEN** `prosperityExplanation = 2` (change > 0); при `prosperity = 0` и
  годе старта сценария — 0 (`ratings.c:159–226`)

#### Scenario: Объяснение мира по порогу

- **WHEN** вызван `updatePeaceExplanation()` при `peace = 45`,
  `imperialSoldiers = 0`, `enemies = 0`, `rioters = 0`
- **THEN** `peaceExplanation = 2` (порог `< 60`) (`ratings.c:238–250`)

#### Scenario: Объяснение милости

- **WHEN** вызван `cityRatingsUpdateFavorExplanation()` при
  `favorSalaryPenalty = 0`, `tributeNotPaidTotalYears = 0`,
  `favorIgnoredRequestPenalty = 0`, `favorChange = 2`
- **THEN** `favorExplanation = 12` (растёт) (`ratings.c:255–296`)

### Requirement: Рейтинг культуры

Модуль SHALL определить private-хелпер `updateCultureRating()` (порт
`ratings.c:306–396` — сброс `culture`/`cultureExplanation`, ранний выход при
населении ≤ 0, пять блоков покрытия (театр 25/18/12/8/3, религия
30/22/14/9/3, школа 15/10/6/4/1, академия 10/7/4/2/1, библиотека
20/14/8/4/2 — очки в `culturePoints` по порогам 100/85/70/50/30), сумма в
`culture` с `calcBound(0, 100)` и вызов `updateCultureExplanation()`).

#### Scenario: Очки культуры

- **WHEN** вызван `updateCultureRating()` при населении > 0 и покрытии
  театра 100%, религии 90%, школы 75%, академии 40%, библиотеки 100%
- **THEN** `culturePoints.theater = 25`, `religion = 22`, `school = 6`,
  `academy = 1`, `library = 20`; `culture = 54` (`ratings.c:306–396`)

#### Scenario: Нулевое население

- **WHEN** вызван `updateCultureRating()` при `population = 0`
- **THEN** `culture = 0`, `cultureExplanation = 0`, ранний выход — блоки
  покрытия не выполняются (`ratings.c:308–312`)

### Requirement: Рейтинг процветания

Модуль SHALL определить private-хелперы `updateProsperityRating()` (порт
`ratings.c:398–447` — накопление `change`, сохранение
`prosperityTreasuryLastYear`, ограничение `prosperityMax` и `calcBound(0,
100)`, вызов `updateProsperityExplanation()`) и `calculateMaxProsperity()`
(`:449–465` — средний вклад `ModelHouse.prosperity` по занятым домам).

#### Scenario: Пересчёт процветания

- **WHEN** вызван `updateProsperityRating()` при `prosperity = 50`,
  `unemploymentPercentage = 3` (+1), прибыли (+5), одной еде (0), зарплате
  ниже Rome (−1), `%` шалашей ≤ 30 (0), `%` вилл ≤ 10 (0), дани уплачена
  (0), иподром пуст (0)
- **THEN** `change = 5`, `prosperity = 55`, `prosperityTreasuryLastYear`
  равен текущей казне (`ratings.c:398–447`)

#### Scenario: Максимум процветания по домам

- **WHEN** вызван `calculateMaxProsperity()` при двух занятых домах с
  вкладом 10 и 20
- **THEN** `prosperityMax = 15` (среднее); при отсутствии занятых домов — 0
  (`ratings.c:449–465`)

### Requirement: Рейтинг мира

Модуль SHALL определить private-хелпер `updatePeaceRating()` (порт
`ratings.c:467–495` — `change`: +2 при `peaceYearsOfPeace < 2`, иначе +5;
−1 за преступника, −5 за бунтовщика, −`peaceDestroyedBuildings`; сброс
`peaceYearsOfPeace` в 0 при бунтовщиках/разрушениях, иначе +1; обнуление
счётчиков; `peace = calcBound(peace + change, 0, 100)`; вызов
`updatePeaceExplanation()`).

#### Scenario: Годовой пересчёт мира

- **WHEN** вызван `updatePeaceRating()` при `peaceYearsOfPeace = 5`,
  `peace = 80`, 1 преступнике, 0 бунтовщиках, 0 разрушений
- **THEN** `change = 5 − 1 = 4`, `peace = 84`, `peaceYearsOfPeace = 6`,
  `peaceNumCriminals = 0` (`ratings.c:467–495`)

#### Scenario: Сброс лет мира

- **WHEN** вызван `updatePeaceRating()` при `peaceNumRioters = 2`
- **THEN** `peaceYearsOfPeace = 0`, `change` включает −5 за бунтовщиков
  (`ratings.c:478–488`)

### Requirement: Рейтинг милости

Модуль SHALL определить private-хелпер `updateFavorRating(isYearlyUpdate)`
(порт `ratings.c:497–596` — open-play-ветка, учёт месяцев с подарка,
годовая ветка: штрафы, дань, жалованье, milestone, `favorChange`,
`favorLastYear`; в конце `calcBound(0, 100)` и
`cityRatingsUpdateFavorExplanation()`).

#### Scenario: Open play

- **WHEN** вызван `updateFavorRating(false)` при `scenarioIsOpenPlay() != 0`
- **THEN** `favor = 50`, ранний возврат — остальная логика не выполняется
  (`ratings.c:499–502`)

#### Scenario: Ежегодный штраф дани

- **WHEN** вызван `updateFavorRating(true)` при `tributeNotPaidLastYear != 0`
  и `tributeNotPaidTotalYears = 2`
- **THEN** `favor -= 5` (промежуточная ступень ≤ 2 лет) (`ratings.c:515–523`)

#### Scenario: Веха без критериев

- **WHEN** сработала веха (`scenarioCriteriaMilestoneYear(25) ==
  gameTimeYear()`) и все `scenarioCriteria*Enabled()` возвращают 0
- **THEN** `bonus = 1`, `favor += 5` (`ratings.c:550–583`)

#### Scenario: Изменение милости за год

- **WHEN** после годового обновления `favor = 60` при `favorLastYear = 50`
- **THEN** `favorChange = 2` (растёт), `favorLastYear = 60` (`ratings.c:585–592`)

### Requirement: Оркестрация обновления рейтингов

Модуль SHALL определить `cityRatingsUpdate(isYearlyUpdate)` (порт
`ratings.c:598–607` — последовательность: `updateCultureRating()`,
`updateFavorRating(isYearlyUpdate)`, `calculateMaxProsperity()`, а при
годовом обновлении — `updateProsperityRating()` и `updatePeaceRating()`).

#### Scenario: Ежегодное обновление

- **WHEN** вызван `cityRatingsUpdate(true)`
- **THEN** выполнены все пять шагов в C-порядке (`ratings.c:598–607`)

#### Scenario: Помесячное обновление

- **WHEN** вызван `cityRatingsUpdate(false)`
- **THEN** выполнены только `updateCultureRating()`, `updateFavorRating(false)`
  и `calculateMaxProsperity()` — процветание и мир не пересчитываются
  (`ratings.c:598–607`)

### Requirement: Зависимости модуля

Модуль SHALL опираться на существующие зависимости (`cityData`/
`CityDataRatings`, `cityCultureCoverage*`, `CityDataFinance`, остальные
подструктуры `cityData`, `buildingGet`/`MAX_BUILDINGS`, `modelGetHouse`,
enum `BuildingType`, существующие заглушки `core/Calc.kt`/`game/Time.kt`/
`scenario/Property.kt`) и 12 новых сценарных заглушек (все возвращают 0):
`scenarioIsOpenPlay()` в `scenario/Property.kt` и 11 `scenarioCriteria*`
в новом `scenario/Criteria.kt`.

#### Scenario: Состав зависимостей

- **WHEN** прочитаны владельцы зависимостей модуля
- **THEN** `cityData` — `city/DataPrivate.kt:1777`; `CityDataRatings` —
  `:888` (22 поля + `CulturePoints`); `cityCultureCoverage*` —
  `city/Culture.kt:84,144,152,160`; `buildingGet`/`MAX_BUILDINGS` —
  `building/Building.kt:678,60`; `modelGetHouse` — `building/Model.kt:383`;
  `calcBound`/`calcPercentage`/`calcAdjustWithPercentage` — `core/Calc.kt:
  134,16,156`; `gameTimeYear` — `game/Time.kt:66`; `scenarioIsOpenPlay` —
  `scenario/Property.kt` (новая заглушка); `scenarioCriteria*` —
  `scenario/Criteria.kt` (новый файл, 11 заглушек); список `#include`
  `ratings.c` (7 заголовков) сверен с фактическими зависимостями

#### Scenario: Последствие заглушек

- **WHEN** `updateFavorRating` вызван при заглушках (все возвращают 0)
- **THEN** open-play-ветка не берётся; `scenarioCriteriaMilestoneYear(25) ==
  gameTimeYear()` (0 == 0) — ветка milestone срабатывает, все критерии
  «выключены» → `bonus = 1`, `favor += 5`; последствие зафиксировано в KDoc
  модуля

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления модуля: файла-заголовка
(каким C-модулям соответствует), каждой функции (C-имя, `@param`/`@return`,
нетривиальные детали — C-quirk академии, комментарий «FIXED: 7+8
interchanged», лимит 12 разрушений, ветка milestone), enum и его значений.

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Ratings.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами или результатом — `@param`/`@return`; расхождения с C (если
  допущены) записаны

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/ratings.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/ratings.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `ratings.done`
