# porting-053-city-sentiment Specification

## Purpose

Модуль настроения города Julius — состояние настроения (`city_data.sentiment`:
значение, причина низкого настроения, протестующие, преступники), изменение и
потолок настроения домов (фестивали, порча Венеры) и суточный пересчёт
настроения (вклады налогов, жалованья, занятости, еды и палаток по каждому
дому, среднее настроение города, сообщение о низком настроении с задержкой,
определение причины низкого настроения) — порт модуля `city/sentiment.c` (+
`city/sentiment.h`) на Kotlin.

## Requirements

### Requirement: Файл модуля `city/Sentiment.kt`

Весь модуль `city/sentiment.c` + `city/sentiment.h` SHALL жить в одном
Kotlin-файле `city/Sentiment.kt` (перепись файла-заглушки): KDoc
файла-заголовка → private-таблица `SENTIMENT_PER_TAX_RATE` → 10 публичных
top-level `fun` в C-порядке `sentiment.c:20–303`, 3 static-хелпера —
`private fun` на своём месте в C-порядке. Состояние модуля — только через
`cityData.sentiment` (и поля `cityData.population`/`cityData.labor`/
`cityData.finance`, читаемые пересчётом).

#### Scenario: Состав файла

- **WHEN** прочитан `city/Sentiment.kt`
- **THEN** файл содержит private-таблицу `SENTIMENT_PER_TAX_RATE`, 10
  публичных функций в C-порядке (`citySentiment`,
  `citySentimentLowMoodCause`, `citySentimentChangeHappiness`,
  `citySentimentSetMaxHappiness`, `citySentimentResetProtestersCriminals`,
  `citySentimentAddProtester`, `citySentimentAddCriminal`,
  `citySentimentProtesters`, `citySentimentCriminals`, `citySentimentUpdate`)
  и 3 `private fun`-хелпера на местах в C-порядке (между
  `citySentimentCriminals` и `citySentimentUpdate`); других файлов модуля не
  создаётся; содержимое `.c` и `.h` — в одном файле

#### Scenario: Файл переписан, без заглушек

- **WHEN** прочитан `city/Sentiment.kt` после переноса
- **THEN** ни одна функция модуля не помечена **заглушкой** в KDoc; все 10
  публичных функций и 3 хелпера имеют реальные тела (прежние 4 функции-
  заглушки заменены; 6 функций — новые)

### Requirement: Таблица вклада настроения по проценту налога

Модуль SHALL определить private-таблицу `SENTIMENT_PER_TAX_RATE` — порт
статической таблицы `sentiment.c:14–18`: 26 значений `Int`, индекс — процент
налога (`cityData.finance.taxPercentage`), значение — вклад в настроение дома
(от +3 при 0% до −6 при 25% и выше).

#### Scenario: Значения таблицы

- **WHEN** прочитана таблица `SENTIMENT_PER_TAX_RATE`
- **THEN** содержит 26 элементов: `3, 2, 2, 2, 1, 1, 1, 0, 0, −1, −2, −2,
  −3, −3, −3, −5, −5, −5, −5, −6, −6, −6, −6, −6, −6, −6` (`sentiment.c:14–18`)

### Requirement: Геттеры и сеттеры состояния настроения

Модуль SHALL определить прямые чтения/записи `cityData.sentiment`:
`citySentiment()` (порт `:20–23` — `value`), `citySentimentLowMoodCause()`
(`:25–28` — `lowMoodCause`), `citySentimentResetProtestersCriminals()`
(`:53–57` — обнуление `protesters` и `criminals`),
`citySentimentAddProtester()` (`:59–62` — `protesters++`),
`citySentimentAddCriminal()` (`:64–67` — `criminals++`),
`citySentimentProtesters()` (`:69–72`) и `citySentimentCriminals()`
(`:74–77`).

#### Scenario: Чтение настроения города

- **WHEN** `cityData.sentiment.value = 42` и вызван `citySentiment()`
- **THEN** возвращено 42 (`sentiment.c:20–23`)

#### Scenario: Сброс протестующих и преступников

- **WHEN** `protesters = 3`, `criminals = 5` и вызван
  `citySentimentResetProtestersCriminals()`
- **THEN** `protesters = 0`, `criminals = 0` (`sentiment.c:53–57`)

#### Scenario: Инкремент счётчиков

- **WHEN** вызваны `citySentimentAddProtester()` и дважды
  `citySentimentAddCriminal()`
- **THEN** `protesters = 1`, `criminals = 2`; геттеры
  `citySentimentProtesters()`/`citySentimentCriminals()` возвращают те же
  значения (`sentiment.c:59–77`)

### Requirement: Изменение и потолок настроения домов

Модуль SHALL определить `citySentimentChangeHappiness(amount)` (порт
`:30–38` — обход зданий `1..MAX_BUILDINGS − 1`, у жилых в состоянии `IN_USE`
(`houseSize != 0`) — `houseHappiness = calcBound(houseHappiness + amount, 0,
100)`) и `citySentimentSetMaxHappiness(max)` (`:40–52` — зажим сверху: при
`houseHappiness > max` — `houseHappiness = max`, затем `calcBound(..., 0,
100)`).

#### Scenario: Изменение настроения дома

- **WHEN** дом в состоянии `IN_USE` с `houseSize != 0` имеет
  `sentimentHouseHappiness = 50` и вызван `citySentimentChangeHappiness(20)`,
  затем `−70`
- **THEN** после первого вызова 70, после второго — 0 (`calcBound`,
  `sentiment.c:30–38`)

#### Scenario: Потолок настроения

- **WHEN** дом имеет `sentimentHouseHappiness = 80` и вызван
  `citySentimentSetMaxHappiness(50)`
- **THEN** `sentimentHouseHappiness = 50` (`sentiment.c:40–52`)

#### Scenario: Нежилые здания пропускаются

- **WHEN** вызвана функция при здании в состоянии `IN_USE` с `houseSize = 0`
  (или не в состоянии `IN_USE`)
- **THEN** его `sentimentHouseHappiness` не изменён (`sentiment.c:32–37,42–47`)

### Requirement: Штраф настроения за палаточников

Модуль SHALL определить private-хелпер `getSentimentPenaltyForTentDwellers()`
(порт `:79–126`): чередование через `cityData.sentiment.includeTents` (первый
вызов — 0) и штраф по `pctTents = calcPercentage(peopleInTents, population)`
в одной из трёх веток класса жилья (виллы / большие инсулы / прочие).

#### Scenario: Чередование штрафа

- **WHEN** хелпер вызван дважды подряд при `includeTents = 0`
- **THEN** первый вызов ставит `includeTents = 1` и возвращает 0; второй
  сбрасывает `includeTents = 0` и возвращает вычисленный штраф
  (`sentiment.c:82–87`)

#### Scenario: Штраф при наличии вилл

- **WHEN** `peopleInVillasPalaces > 0`, `pctTents = 30` и хелпер вызван при
  `includeTents = 1`
- **THEN** возвращено −4 (порог 26 пройден, 40 — нет) (`sentiment.c:90–101`)

#### Scenario: Штраф без вилл и больших инсул

- **WHEN** `peopleInVillasPalaces = 0`, `peopleInLargeInsulaAndAbove = 0`,
  `pctTents = 5` и хелпер вызван при `includeTents = 1`
- **THEN** возвращено −3 (ветка без вилл, порог 10 не пройден)
  (`sentiment.c:114–123`)

### Requirement: Вклад жалованья в настроение

Модуль SHALL определить private-хелпер `getSentimentContributionWages()`
(порт `:128–148`): записывает `cityData.sentiment.wages = cityData.labor.wages`
и возвращает вклад по разнице `wageDiff = wages − wagesRome`: `< 0` →
`wageDiff / 2` (при нуле — −1), `> 7` → 4, `> 4` → 3, `> 1` → 2, `> 0` → 1,
иначе 0.

#### Scenario: Жалованье ниже Рима

- **WHEN** `labor.wages = 8`, `labor.wagesRome = 10` и хелпер вызван
- **THEN** `sentiment.wages = 8`, возвращено −1 (`wageDiff = −2`, `−2 / 2 =
  −1`) (`sentiment.c:132–137`)

#### Scenario: Нулевая разница при отрицательной

- **WHEN** `wageDiff = −1` и хелпер вызван
- **THEN** возвращено −1 (C-quirk: `−1 / 2 = 0` в C, но `!contribution` →
  −1) (`sentiment.c:134–137`)

#### Scenario: Значительное превосходство Рима

- **WHEN** `wageDiff = 8` и хелпер вызван
- **THEN** возвращено 4 (`sentiment.c:138–139`)

### Requirement: Вклад занятости в настроение

Модуль SHALL определить private-хелпер `getSentimentContributionEmployment()`
(порт `:150–164`): записывает `cityData.sentiment.unemployment =
cityData.labor.unemploymentPercentage` и возвращает вклад по порогам
безработицы: `> 25` → −3, `> 17` → −2, `> 10` → −1, `> 4` → 0, иначе 1.

#### Scenario: Высокая безработица

- **WHEN** `labor.unemploymentPercentage = 30` и хелпер вызван
- **THEN** `sentiment.unemployment = 30`, возвращено −3 (`sentiment.c:152–154`)

#### Scenario: Низкая безработица

- **WHEN** `labor.unemploymentPercentage = 2` и хелпер вызван
- **THEN** возвращено 1 (`sentiment.c:161–162`)

### Requirement: Суточный пересчёт настроения города

Модуль SHALL определить `citySentimentUpdate()` (порт `:166–303`) — суточный
пересчёт: вклады налогов, жалованья, занятости и палаток; первый проход по
зданиям (пустые дома, малый город, еда и палатки домов); среднее настроение
города; сообщение о низком настроении с задержкой; определение `lowMoodCause`
по худшему вкладу; перенос `value` в `previousValue`.

#### Scenario: Проверка согласованности населения

- **WHEN** вызван `citySentimentUpdate()`
- **THEN** первым действием вызван `cityPopulationCheckConsistency()`, а
  базовое настроение — `difficultySentiment()` (`sentiment.c:168,179`)

#### Scenario: Пустой дом

- **WHEN** пересчёт выполнен при занятом доме с `housePopulation = 0` и
  `defaultSentiment = 50`
- **THEN** `sentimentHouseHappiness = 60` (`10 + defaultSentiment`,
  `sentiment.c:185–188`)

#### Scenario: Малый город

- **WHEN** пересчёт выполнен при `population = 250` и `defaultSentiment = 50`
- **THEN** вклады налогов/жалованья/занятости обнулены, у домов
  `sentimentHouseHappiness = 50` (без +10 — порог 200 не пройден)
  (`sentiment.c:189–204`)

#### Scenario: Малый город с фиксом иммиграции

- **WHEN** пересчёт выполнен при `population = 250`, `defaultSentiment = 40`
  и `configGet(CONFIG_GP_FIX_IMMIGRATION_BUG) = 1`
- **THEN** `sentimentHouseHappiness = 40 + (50 − 40) = 50` (`sentiment.c:
  196–202`)

#### Scenario: Дом без еды

- **WHEN** пересчёт выполнен при `population ≥ 300`, доме шалаш+
  (`foodTypes != 0`) с `numFoods = 0` и `houseDaysWithoutFood = 1`
- **THEN** `houseDaysWithoutFood = 2`, вклад еды дома −2 (`sentiment.c:
  225–232`)

#### Scenario: Дом с двумя видами еды

- **WHEN** пересчёт выполнен при доме шалаш+ с `numFoods = 2`
- **THEN** `houseDaysWithoutFood = 0`, вклад еды +2 (`sentiment.c:217–220`)

#### Scenario: Палаточный дом

- **WHEN** пересчёт выполнен при доме с `foodTypes = 0` (палатки)
- **THEN** `houseDaysWithoutFood = 0`, вклад палаток равен штрафу
  `getSentimentPenaltyForTentDwellers()`, накоплен в общий штраф палаток
  (`sentiment.c:209–213`)

#### Scenario: Среднее настроение города

- **WHEN** пересчёт выполнен при двух заселённых домах с
  `sentimentHouseHappiness` 40 и 60
- **THEN** `cityData.sentiment.value = 50` (`sentiment.c:251–261`)

#### Scenario: Настроение без домов

- **WHEN** пересчёт выполнен при отсутствии заселённых домов
- **THEN** `cityData.sentiment.value = 60` (`sentiment.c:262–264`)

#### Scenario: Сообщение о низком настроении

- **WHEN** пересчёт дал `value = 30` при `previousValue = 50` и
  `messageDelay = 0`
- **THEN** `messageDelay = 3`, отправлено сообщение `MESSAGE_PEOPLE_ANGRY`
  (порог < 35) (`sentiment.c:265–279`)

#### Scenario: Задержка сообщения

- **WHEN** `value = 30 < previousValue = 50` при `messageDelay = 2`
- **THEN** сообщение не отправлено, `messageDelay` уменьшен до 1
  (`sentiment.c:265–269`)

#### Scenario: Причина низкого настроения

- **WHEN** пересчёт выполнен при вкладах: еда −3, занятость −2, налоги −1,
  жалованье 0, палатки 0
- **THEN** `lowMoodCause = LOW_MOOD_CAUSE_NO_FOOD` (худший вклад −3)
  (`sentiment.c:281–298`)

#### Scenario: Причина — палатки (C-quirk)

- **WHEN** пересчёт выполнен при вкладах: еда 0, занятость 0, налоги 0,
  жалованье 0, палатки −5
- **THEN** `lowMoodCause = LOW_MOOD_CAUSE_MANY_TENTS` (C-quirk: проверка
  `sentiment_contribution_tents < worst_sentiment` не обновляет
  `worst_sentiment`) (`sentiment.c:299–301`)

#### Scenario: Перенос предыдущего значения

- **WHEN** пересчёт выполнен при итоговом `value = 45`
- **THEN** `previousValue = 45` (`sentiment.c:302`)

### Requirement: Зависимости модуля

Модуль SHALL опираться на существующие зависимости (`cityData`/
`CityDataSentiment`, `buildingGet`/`MAX_BUILDINGS`, поля `Building`,
`Model.modelGetHouse`, `cityMessagePost`/`MESSAGE_PEOPLE_*`,
`cityPopulationCheckConsistency`, enum `LowMoodCause`, `calcBound`,
`Calc.calcPercentage`, `configGet`) и 2 новых сущности: константу
`CONFIG_GP_FIX_IMMIGRATION_BUG = 0` в `core/Config.kt` и заглушку
`difficultySentiment()` (возврат 50) в `game/Difficulty.kt`.

#### Scenario: Состав зависимостей

- **WHEN** прочитаны владельцы зависимостей модуля
- **THEN** `cityData` — `city/DataPrivate.kt:1728`; `CityDataSentiment` —
  `:811` (все 9 полей); `CityDataPopulation`/`CityDataLabor`/
  `CityDataFinance.taxPercentage` (`:408`) — тот же файл; `buildingGet`/
  `MAX_BUILDINGS` — `building/Building.kt:678` и пакет `building`;
  `BuildingState.IN_USE` — `building/BuildingState.kt`; `Model.modelGetHouse`/`ModelHouse.foodTypes` — `building/Model.kt:383,108`;
  `cityMessagePost`/`MESSAGE_PEOPLE_DISGRUNTLED`/`MESSAGE_PEOPLE_UNHAPPY`/
  `MESSAGE_PEOPLE_ANGRY` — `city/Message.kt:1255,465,471,477`;
  `cityPopulationCheckConsistency` — `city/Population.kt:630`; enum
  `LowMoodCause` — `city/Constants.kt:88`; `calcBound` — `core/Calc.kt:134`;
  `Calc.calcPercentage` — `core/Calc.kt:16`; `configGet` — `core/Config.kt:56`;
  `CONFIG_GP_FIX_IMMIGRATION_BUG` — `core/Config.kt` (новая константа);
  `difficultySentiment` — `game/Difficulty.kt` (новая заглушка); список
  `#include` `sentiment.c` (11 заголовков: `sentiment.h`,
  `building/building.h`, `building/model.h`, `city/constants.h`,
  `city/data_private.h`, `city/message.h`, `city/population.h`,
  `core/calc.h`, `core/config.h`, `game/difficulty.h`, `game/tutorial.h`)
  сверен с фактическими зависимостями (`game/tutorial.h` — неиспользуемый)

#### Scenario: Последствие заглушек

- **WHEN** `citySentimentUpdate` вызван при заглушках (`difficultySentiment`
  → 50, `configGet` → 0, `calcBound` — тождество, `calcPercentage` → 0)
- **THEN** базовое настроение домов 50; ветка фикса иммиграции недостижима;
  ограничение 0..100 — тождество; `pctTents = 0` → штраф палаток всегда
  худшая ветка порога; последствие зафиксировано в KDoc модуля

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления модуля: файла-заголовка
(каким C-модулям соответствует), каждой функции (C-имя, `@param`/`@return`,
нетривиальные детали — пороги вкладов, чередование палаток, C-quirk
`low_mood_cause` для палаток, ветка малого города), private-таблицы
`SENTIMENT_PER_TAX_RATE` и новых зависимостей (`CONFIG_GP_FIX_IMMIGRATION_BUG`,
`difficultySentiment`).

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Sentiment.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами или результатом — `@param`/`@return`; расхождения с C (если
  допущены) записаны

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/sentiment.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/sentiment.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `sentiment.done`
