# porting-042-city-health Specification

## Purpose

Модуль здоровья города Julius: геттер и изменение здоровья с зажимом 0..100,
ежедневное обновление здоровья по доле здорового населения с движением к цели
на ±2, эпидемия (шанс болезни по низкому здоровью, принудительная порча при
активной порче Венеры, уничтожение жителей без клиник / в палатках / всех
подряд) и счётчик работников госпиталя — порт модуля `city/health.c`
(+ `city/health.h`) на Kotlin.

## Requirements

### Requirement: Файл модуля `city/Health.kt`

Весь модуль `city/health.c` + `city/health.h` SHALL жить в одном Kotlin-файле
`city/Health.kt`: KDoc файла-заголовка → 5 публичных функций и 1
`private`-хелпер в C-порядке `health.c`. Существующая заглушка файла
переписывается; имена трёх существующих функций сохраняются.

#### Scenario: Состав файла

- **WHEN** прочитан `city/Health.kt`
- **THEN** файл содержит все 5 публичных функций модуля (`cityHealth`,
  `cityHealthChange`, `cityHealthUpdate`, `cityHealthResetHospitalWorkers`,
  `cityHealthAddHospitalWorkers`) и `private`-хелпер `causeDisease` в C-порядке
  `health.c` (`cityHealth` → `cityHealthChange` → `causeDisease` →
  `cityHealthUpdate` → `cityHealthResetHospitalWorkers` →
  `cityHealthAddHospitalWorkers`); других файлов модуля не создаётся

#### Scenario: Заглушка заменена реализацией

- **WHEN** прочитан `city/Health.kt` после переноса
- **THEN** ни одна функция модуля не помечена **заглушкой** в KDoc;
  существующие `cityHealthChange`, `cityHealthResetHospitalWorkers` и
  `cityHealthAddHospitalWorkers` имеют те же имена и реальные тела

### Requirement: Геттер и изменение здоровья

Модуль SHALL определить `cityHealth()` и `cityHealthChange(amount)` — порты
`health.c:12–20`: геттер текущего здоровья города и изменение здоровья на
величину с зажимом в `[0, 100]`.

#### Scenario: Геттер

- **WHEN** вызван `cityHealth()`
- **THEN** возвращено `cityData.health.value`; поле не изменяется
  (`health.c:12–15`)

#### Scenario: Изменение с зажимом

- **WHEN** вызван `cityHealthChange(amount)`
- **THEN** `cityData.health.value` равен `calcBound(value + amount, 0, 100)`
  (`health.c:17–20`)

### Requirement: Эпидемия `causeDisease`

Модуль SHALL определить `private fun causeDisease(totalPeople)` — порт
`health.c:22–90`: шанс болезни по низкому здоровью (принудительно при порче
Венеры), расчёт числа больных 7–10% населения, сообщение по типу эпидемии и
трёхпроходное уничтожение жителей до покрытия числа больных с вычетом
работников госпиталя.

#### Scenario: Порог здоровья и шанс болезни

- **WHEN** вызвана `causeDisease(totalPeople)` при `health.value >= 40`
- **THEN** выполнен ранний выход (`health.c:24–26`)

#### Scenario: Шанс и порча Венеры

- **WHEN** вызвана `causeDisease(totalPeople)` при `health.value < 40`
- **THEN** `chanceValue` равен `randomByte() and 0x3f`; при
  `religion.venusCurseActive != 0` он принудительно равен 0 и флаг
  `venusCurseActive` сброшен; при `chanceValue > 40 - health.value` — ранний
  выход (`health.c:27–35`)

#### Scenario: Число больных

- **WHEN** пройден порог шанса
- **THEN** `sickPeople` равен `calcAdjustWithPercentage(totalPeople, 7 +
  (randomByte() and 3))`; при `sickPeople <= 0` — ранний выход; иначе
  `cityHealthChange(10)` и `peopleToKill = sickPeople -
  health.numHospitalWorkers` (`health.c:37–42`)

#### Scenario: Сообщение по типу эпидемии

- **WHEN** рассчитаны больные и `peopleToKill <= 0`
- **THEN** posted сообщение `MESSAGE_HEALTH_ILLNESS` и выход; иначе при
  `numHospitalWorkers > 0` — `MESSAGE_HEALTH_DISEASE`, иначе
  `MESSAGE_HEALTH_PESTILENCE`; затем вызван `tutorialOnDisease()`
  (`health.c:43–52`)

#### Scenario: Три цикла уничтожения

- **WHEN** `peopleToKill > 0`
- **THEN** последовательно обходятся здания `1 until MAX_BUILDINGS` в
  состоянии `BUILDING_STATE_IN_USE` с `houseSize` и `housePopulation`:
  сначала дома без клиники (`data.house.clinic == 0`), затем дома
  `subtypeHouseLevel <= HOUSE_LARGE_TENT`, затем все дома; в каждом цикле
  `peopleToKill` уменьшается на `housePopulation`, вызывается
  `buildingDestroyByPlague(b)` и при `peopleToKill <= 0` — выход
  (`health.c:54–89`)

### Requirement: Ежедневное обновление `cityHealthUpdate`

Модуль SHALL определить `cityHealthUpdate()` — порт `health.c:92–138`: при
населении < 200 или обучении здоровье фиксируется на 50; иначе считается
целевое значение по здоровому населению, `value` движется к цели на ±2 с
зажимом 0..100 и вызывается `causeDisease(totalPopulation)`.

#### Scenario: Малое население и обучение

- **WHEN** вызван `cityHealthUpdate()` при `cityData.population.population <
  200` или `scenarioIsTutorial1() != 0` или `scenarioIsTutorial2() != 0`
- **THEN** `health.value` и `health.targetValue` равны 50; выполнен ранний
  выход (`health.c:94–98`)

#### Scenario: Расчёт здорового населения

- **WHEN** выполнено обновление при населении >= 200 вне обучения
- **THEN** по зданиям `1 until MAX_BUILDINGS` в состоянии
  `BUILDING_STATE_IN_USE` с `houseSize` и `housePopulation`: `totalPopulation`
  накапливает `housePopulation`; в `healthyPopulation` добавляется
  `housePopulation` для палаточного дома с клиникой, для дома выше палатки с
  клиникой и `houseDaysWithoutFood == 0`, иначе `housePopulation / 4` для
  палаточного дома без клиники, дома выше палатки с клиникой и
  `houseDaysWithoutFood != 0` и дома выше палатки без клиники с
  `houseDaysWithoutFood == 0`; дом выше палатки без клиники без продовольствия
  не добавляет ничего (`health.c:99–122`)

#### Scenario: Движение к цели и эпидемия

- **WHEN** рассчитано `targetValue = calcPercentage(healthyPopulation,
  totalPopulation)`
- **THEN** `health.value` увеличено на 2 при `value < targetValue` и уменьшено
  на 2 при `value > targetValue` (с перескоком ровно в цель); затем
  `health.value` зажат `calcBound(value, 0, 100)` и вызвана
  `causeDisease(totalPopulation)` (`health.c:123–137`)

### Requirement: Работники госпиталя

Модуль SHALL определить `cityHealthResetHospitalWorkers()` и
`cityHealthAddHospitalWorkers(amount)` — порты `health.c:140–148`: обнуление и
накопление счётчика `health.numHospitalWorkers`.

#### Scenario: Сброс и накопление

- **WHEN** вызваны `cityHealthResetHospitalWorkers()` и
  `cityHealthAddHospitalWorkers(amount)`
- **THEN** первый обнуляет `health.numHospitalWorkers`, второй увеличивает его
  на `amount` (`health.c:140–148`)

### Requirement: Зависимости модуля

Модуль SHALL опираться на перенесённые зависимости: глобал `cityData` с
подструктурами `health`, `religion`, `population`, функции расчётов, рандома,
сообщений, сценария и зданий с константами состояний и типов домов.
Отсутствующие функции-зависимости и константы `MESSAGE_HEALTH_*` SHALL быть
добавлены как **заглушки**/константы по правилу stubs-and-markers.md.

#### Scenario: Состав зависимостей

- **WHEN** прочитаны файлы-владельцы зависимостей
- **THEN** `city/DataPrivate.kt` содержит `cityData` со всеми подструктурами
  модуля (`health` — `CityDataHealth`, `religion` — `venusCurseActive`,
  `population` — `population`); `core/Calc.kt` — `calcBound`,
  `calcAdjustWithPercentage`, `calcPercentage`; `core/Random.kt` —
  `randomByte`; `city/Message.kt` — `cityMessagePost`;
  `scenario/Property.kt` — `scenarioIsTutorial1`; `building/Building.kt` —
  `buildingGet`, `MAX_BUILDINGS`, `HouseData.clinic`, `subtypeHouseLevel`,
  `houseDaysWithoutFood`; `building/Destruction.kt` —
  `buildingDestroyByPlague`; `building/BuildingState.kt` —
  `BUILDING_STATE_IN_USE`; `building/Type.kt` — `BuildingType.HOUSE_LARGE_TENT`;
  ни один владелец не изменяется (кроме добавлений из следующего сценария)

#### Scenario: Заглушки зависимостей

- **WHEN** прочитаны `game/Tutorial.kt`, `scenario/Property.kt` и
  `city/Message.kt` после переноса
- **THEN** `game/Tutorial.kt` содержит `tutorialOnDisease`;
  `scenario/Property.kt` — `scenarioIsTutorial2`; каждая с KDoc (слово
  **заглушка**, C-файл, что делает C, последствия); `city/Message.kt` содержит
  константы `MESSAGE_HEALTH_ILLNESS = 102`, `MESSAGE_HEALTH_DISEASE = 103`,
  `MESSAGE_HEALTH_PESTILENCE = 104` с точными C-значениями; существующие
  функции всех трёх файлов не изменены

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления модуля: файла-заголовка
(каким C-модулям соответствует) и каждой функции (C-имя, `@param`/`@return`,
нетривиальные детали — в частности, маска `random_byte() & 0x3f`, принудительная
эпидемия при порче Венеры, три цикла уничтожения и ветки здорового населения).

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Health.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами — `@param`/`@return`; расхождения с C (если допущены) записаны

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/health.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/health.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `health.done`
