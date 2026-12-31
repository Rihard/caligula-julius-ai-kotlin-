# porting-050-city-population Specification

## Purpose

Модуль переписи населения города Julius: послойная возрастная перепись
`at_age[100]` с добавлением и удалением людей (обычным, бездомных, после
сноса дома, по запросу войск), помесячная история населения (кольцевой буфер
2400 значений), годовой цикл (старение возрастов, смерти по здоровью,
рождения по децениевам), статистика ёмкости и населения по типам домов и
проверка согласованности переписи — порт модуля `city/population.c`
(+ `city/population.h`) на Kotlin.

## Requirements

### Requirement: Файл модуля `city/Population.kt`

Весь модуль `city/population.c` + `city/population.h` SHALL жить в одном
Kotlin-файле `city/Population.kt` (перепись файла-заглушки): KDoc
файла-заголовка → 2 таблицы констант → 27 публичных top-level `fun` в
C-порядке `population.c:28–378`, 10 static-хелперов — `private fun` на
своих местах в C-порядке. Собственное состояние модуля — только через
`cityData.population`.

#### Scenario: Состав файла

- **WHEN** прочитан `city/Population.kt`
- **THEN** файл содержит 2 таблицы (`BIRTHS_PER_AGE_DECENNIUM`,
  `DEATHS_PER_HEALTH_PER_AGE_DECENNIUM`), 27 публичных функций в C-порядке,
  10 `private`-хелперов на местах в C-порядке и 4 private-константы уровней
  домов; других файлов модуля не создаётся; содержимое `.c` и `.h` — в одном
  файле

#### Scenario: Файл переписан, без заглушек

- **WHEN** прочитан `city/Population.kt` после переноса
- **THEN** ни одна функция модуля не помечена **заглушкой** в KDoc; все 27
  публичных функций и 10 хелперов имеют реальные тела (прежние 13 функций-
  заглушек заменены)

### Requirement: Геттеры и сеттеры населения

Модуль SHALL определить `cityPopulation()`, `cityPopulationSchoolAge()`,
`cityPopulationAcademyAge()` (порт `population.c:28–41`),
`cityPopulationLastUsedHouseAdd()`/`cityPopulationSetLastUsedHouseAdd(buildingId)`
(`:43–51`), `cityPopulationLastUsedHouseRemove()`/
`cityPopulationSetLastUsedHouseRemove(buildingId)` (`:53–61`) и
`cityPopulationGraphOrder()`/`cityPopulationSetGraphOrder(order)`
(`:370–378`) — прямые чтения/записи соответствующих полей
`cityData.population`.

#### Scenario: Геттер населения

- **WHEN** вызван `cityPopulation()` при `cityData.population.population = 1234`
- **THEN** возвращено 1234 (`population.c:28–31`)

#### Scenario: Сеттер курсора дома

- **WHEN** вызван `cityPopulationSetLastUsedHouseAdd(42)`, затем
  `cityPopulationLastUsedHouseAdd()`
- **THEN** `cityData.population.lastUsedHouseAdd = 42`; геттер вернул 42
  (`population.c:43–51`)

### Requirement: Статистика ёмкости

Модуль SHALL определить `cityPopulationClearCapacity()` (порт
`population.c:63–67` — обнуление `totalCapacity` и `roomInHouses`) и
`cityPopulationAddCapacity(peopleInHouse, maxPeople)` (`:69–73` — накопление
`totalCapacity += maxPeople` и `roomInHouses += maxPeople - peopleInHouse`).

#### Scenario: Накопление ёмкости

- **WHEN** вызваны `cityPopulationClearCapacity()`, затем
  `cityPopulationAddCapacity(3, 5)` и `cityPopulationAddCapacity(0, 4)`
- **THEN** `totalCapacity = 9`, `roomInHouses = 6` (`population.c:63–73`)

### Requirement: Добавление людей в перепись

Модуль SHALL определить `cityPopulationAdd(numPeople)` (порт
`population.c:162–167` — `lastChange = numPeople`, добавление в перепись,
пересчёт), `cityPopulationAddHomeless(numPeople)` (`:176–181` —
`lostHomeless -= numPeople`) и private-хелпер `addToCensus(numPeople)`
(`:86–99` — случайный возраст `randomFromPool(index) & 0x3f`, чередование
`odd`: возраст > 50 → −30, возраст < 10 и чётная итерация → +20).

#### Scenario: Добавление людей

- **WHEN** вызван `cityPopulationAdd(10)` при пустой переписи
- **THEN** `lastChange = 10`, сумма `atAge` равна 10, `population`
  пересчитана в 10, `highestEver` обновлён при превышении (`population.c:162–167`,
  `:75–84`)

#### Scenario: Добавление бездомных

- **WHEN** вызван `cityPopulationAddHomeless(5)` при `lostHomeless = 7`
- **THEN** `lostHomeless = 2`, в перепись добавлено 5 человек
  (`population.c:176–181`)

### Requirement: Удаление людей из переписи

Модуль SHALL определить `cityPopulationRemove(numPeople)` (порт
`population.c:169–174`), `cityPopulationRemoveHomeless(numPeople)` (`:183–188`),
`cityPopulationRemoveHomeRemoved(numPeople)` (`:190–195`),
`cityPopulationRemoveForTroopRequest(numPeople)` (`:197–203`) и private-хелпер
`removeFromCensus(numPeople)` (`:101–132`) — удаление людей из послойной
переписи с пересчётом населения и накоплением потерь по причинам.

#### Scenario: Удаление с lastChange

- **WHEN** вызван `cityPopulationRemove(3)` при непустой переписи
- **THEN** `lastChange = -3`, из переписи удалено 3 человека, население
  пересчитано (`population.c:169–174`)

#### Scenario: Накопители потерь

- **WHEN** вызваны `cityPopulationRemoveHomeless(4)` при `lostHomeless = 1`
  и `cityPopulationRemoveHomeRemoved(6)` при `lostRemoval = 0`
- **THEN** `lostHomeless = 5` и `lostRemoval = 6` — накопители увеличиваются
  на число удалённых (`population.c:183–195`)

#### Scenario: Двухпроходное удаление из переписи

- **WHEN** `removeFromCensus(5)` не может выбрать возраста случайно (пустые
  корзины)
- **THEN** первый проход — случайные возраста до 63 (лимит 100 пустых корзин),
  второй — детерминированный от возраста 10 с заворотом на 100
  (`population.c:101–132`)

#### Scenario: Удаление по запросу войск

- **WHEN** вызван `cityPopulationRemoveForTroopRequest(10)`, а
  `housePopulationRemoveFromCity(10)` удалил фактически 7
- **THEN** из переписи удалено 7, `lostTroopRequest += 10` (запрошенное
  число, не фактическое) (`population.c:197–203`)

### Requirement: Возрастная статистика

Модуль SHALL определить `cityPopulationPeopleOfWorkingAge()` (порт
`population.c:205–211` — сумма децениев 2–4),
`cityPopulationCalculateEducationalAge()` (`:222–226` — `schoolAge` =
возрасты 0–13, `academyAge` = возраста 14–20), `cityPopulationAtAge(age)`
(`:252–255`) и `cityPopulationAtLevel(houseLevel)` (`:257–260`), а также
private-хелперы `getPeopleInAgeDecennium(decennium)` (`:153–160`) и
`getPeopleAgedBetween(min, max)` (`:213–220`).

#### Scenario: Работоспособное население

- **WHEN** вызван `cityPopulationPeopleOfWorkingAge()` при 5 жителях
  децения 2, 7 — децения 3 и 3 — децения 4
- **THEN** возвращено 15 (`population.c:205–211`)

#### Scenario: Образовательный возраст

- **WHEN** вызван `cityPopulationCalculateEducationalAge()` при 4 жителях
  возрастов 0–13 и 6 жителях возрастов 14–20
- **THEN** `schoolAge = 4`, `academyAge = 6` (`population.c:222–226`)

### Requirement: Помесячная история населения

Модуль SHALL определить `cityPopulationRecordMonthly()` (порт
`population.c:228–235` — запись `population` в
`monthly.values[monthly.nextIndex++]` с заворотом индекса на 2400 и
инкрементом `count`), `cityPopulationMonthlyCount()` (`:237–240`) и
`cityPopulationAtMonth(maxMonths, month)` (`:242–250` — смещение начала при
`count > maxMonths`).

#### Scenario: Запись и чтение истории

- **WHEN** вызван `cityPopulationRecordMonthly()` трижды при населении 10,
  20, 30, затем вызван `cityPopulationAtMonth(2, 0)`
- **THEN** `cityPopulationMonthlyCount() = 3`; `atMonth(2, 0)` вернул 20 —
  смещение `3 + 2400 - 2 = 2401`, индекс `2401 % 2400 = 1` → `values[1] = 20`
  (`population.c:228–250`)

### Requirement: Годовое обновление

Модуль SHALL определить `cityPopulationRequestYearlyUpdate()` (порт
`population.c:347–351` — флаг + `calculatePeoplePerHouseType()`) и
`cityPopulationYearlyUpdate()` (`:353–360` — при флаге: старение и смерти,
рождения, пересчёт), а также private-хелперы
`yearlyAdvanceAgesAndCalculateDeaths()` (`:262–286`),
`yearlyCalculateBirths()` (`:288–298`), `yearlyRecalculatePopulation()`
(`:300–310`), `calculatePeoplePerHouseType()` (`:312–345`) и 2 таблицы
констант.

#### Scenario: Запрос и выполнение обновления

- **WHEN** вызван `cityPopulationRequestYearlyUpdate()`, затем
  `cityPopulationYearlyUpdate()`
- **THEN** флаг выставлен, статистика по типам домов посчитана; при
  обновлении: возрасты сдвинуты на 1 (возраст 99 — в `aged100`), смерти по
  децениевам через `DEATHS_PER_HEALTH_PER_AGE_DECENNIUM[health / 10][decennium]`
  и `calcAdjustWithPercentage`, рождения через `BIRTHS_PER_AGE_DECENNIUM`,
  `populationLastYear` сохранён, `averagePerYear` пересчитан
  (`population.c:262–360`)

#### Scenario: Ветка ghosts

- **WHEN** `configGet(CONFIG_GP_FIX_100_YEAR_GHOSTS)` возвращает 0
- **THEN** вызван `removeFromCensusInAgeDecennium(decennium, removed)` —
  ветка «ghosts» (оригинальный C3 удаляет и смерти, и aged100); при 1 —
  `removeFromCensusInAgeDecennium(decennium, deaths)` (`population.c:275–282`)

### Requirement: Проверка согласованности

Модуль SHALL определить `cityPopulationCheckConsistency()` (порт
`population.c:362–368` — если людей в домах меньше `population`, разница
удаляется из переписи).

#### Scenario: Несогласованность переписи

- **WHEN** вызван `cityPopulationCheckConsistency()` при `population = 100`
  и 90 людях в домах
- **THEN** из переписи удалено 10 человек (`population.c:362–368`)

### Requirement: Зависимости модуля

Модуль SHALL опираться на существующие зависимости (`cityData`/
`CityDataPopulation`, `CityDataHealth.value`, `buildingGet`/`MAX_BUILDINGS`,
enum `BuildingState`, `housePopulationAddToCity`/`housePopulationRemoveFromCity`,
`calcAdjustWithPercentage`, `configGet`) и две новые сущности: заглушку
`randomFromPool(index)` в `core/Random.kt` (возвращает 0) и константу
`CONFIG_GP_FIX_100_YEAR_GHOSTS = 1` в `core/Config.kt`.

#### Scenario: Состав зависимостей

- **WHEN** прочитаны владельцы зависимостей модуля
- **THEN** `cityData` — `city/DataPrivate.kt:1777`; `CityDataPopulation` —
  `:579` (26 полей); `CityDataHealth.value` — `:857`; `buildingGet` —
  `building/Building.kt:678`; `MAX_BUILDINGS` — `:60`; `BuildingState` —
  `building/BuildingState.kt:47`; `housePopulationAddToCity`/
  `housePopulationRemoveFromCity` — `building/HousePopulation.kt:133,173`;
  `calcAdjustWithPercentage` — `core/Calc.kt:156`; `configGet` —
  `core/Config.kt:48`; `randomFromPool` — `core/Random.kt` (новая заглушка);
  `CONFIG_GP_FIX_100_YEAR_GHOSTS` — `core/Config.kt` (новая константа);
  список `#include` `population.c` (6 заголовков) сверен с фактическими
  зависимостями

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления модуля: файла-заголовка
(каким C-модулям соответствует), каждой функции (C-имя, `@param`/`@return`,
нетривиальные детали — маска `& 0x3f`, чередование `odd`, двухпроходное
удаление, ветка ghosts, кольцевой буфер 2400), каждой таблицы и константы.

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Population.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами или результатом — `@param`/`@return`; расхождения с C (если
  допущены) записаны

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/population.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/population.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `population.done`
