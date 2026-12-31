# porting-033-city-culture Specification

## Purpose

Культурные показатели города Julius: покрытие развлечений, религии,
образования и здоровья зданиями (static-структура `coverage`), средние
показатели города, пересчёт покрытия по активным зданиям, расчёт средних
значений по домам и сериализация coverage в буфер (save/load) — порт
модуля `city/culture.c` (+ `city/culture.h`) на Kotlin.

## Requirements

### Requirement: Состояние покрытия

Модуль SHALL хранить состояние покрытия в приватном static-состоянии —
порт static-структуры `coverage` (`city/culture.c:12–23`): 8 полей
покрытия (`theater`, `amphitheater`, `colosseum`, `hippodrome`, `hospital`,
`school`, `academy`, `library`), массив `religion` из 5 элементов,
индексируемый `GodType.value`, и `oracle`. Все поля по умолчанию 0.
Состояние privately модулю: наружу отдаётся только через геттеры и
save/load.

#### Scenario: Начальное состояние

- **WHEN** модуль загружен и `cityCultureUpdateCoverage` ещё не вызывалась
- **THEN** все поля покрытия равны 0 (аналог C-static zero-инициализации)

#### Scenario: Индексация религий

- **WHEN** состояние религии прочитано для бога `god`
- **THEN** использован элемент массива с индексом `god.value`
  (`CERES`→0 … `VENUS`→4)

### Requirement: Геттеры покрытия

Модуль SHALL определить 10 публичных функций-геттеров в C-порядке
`culture.h:7–22` (`cityCultureCoverageTheater`…`cityCultureCoverageHospital`):
каждая возвращает соответствующее поле состояния покрытия;
`cityCultureCoverageReligion(god: GodType)` возвращает `religion[god.value]`;
`cityCultureCoverageAverageEntertainment()` возвращает
`(hippodrome + colosseum + amphitheater + theater) / 4` (целочисленное
деление, `culture.c:45–48`).

#### Scenario: Геттер отдельного покрытия

- **WHEN** вызван любой из геттеров `cityCultureCoverageTheater`…
  `cityCultureCoverageHospital`
- **THEN** возвращено значение соответствующего поля состояния покрытия

#### Scenario: Среднее развлечение

- **WHEN** вызван `cityCultureCoverageAverageEntertainment` при
  `theater=40`, `amphitheater=50`, `colosseum=60`, `hippodrome=100`
- **THEN** возвращено `(100 + 60 + 50 + 40) / 4 = 62`

#### Scenario: Покрытие религии бога

- **WHEN** вызван `cityCultureCoverageReligion(GodType.MARS)`
- **THEN** возвращено `religion[3]` — покрытие МАРСа (`GodType`:
  `CERES(0)`, `NEPTUNE(1)`, `MERCURY(2)`, `MARS(3)`, `VENUS(4)`)

### Requirement: Геттеры средних показателей города

Модуль SHALL определить 3 публичные функции — порт
`city_culture_average_education`/`city_culture_average_entertainment`/
`city_culture_average_health` (`culture.c:75–88`): `cityCultureAverageEducation()`,
`cityCultureAverageEntertainment()`, `cityCultureAverageHealth()` — каждая
возвращает соответствующее поле подструктуры `cityData.culture`
(`averageEducation`, `averageEntertainment`, `averageHealth`).

#### Scenario: Чтение из city_data

- **WHEN** `cityData.culture.averageEducation` равно 37 и вызван
  `cityCultureAverageEducation()`
- **THEN** возвращено 37

### Requirement: Ограничение покрытия сверху

Модуль SHALL определить приватную функцию `top(input: Int): Int` — порт
`top` (`culture.c:90–93`): возвращает `input`, если `input ≤ 100`, иначе
100. Используется всеми вычислениями покрытия в
`cityCultureUpdateCoverage`.

#### Scenario: Значение выше 100

- **WHEN** `top` вызвана с аргументом 250
- **THEN** возвращено 100

#### Scenario: Значение не выше 100

- **WHEN** `top` вызвана с аргументом 100
- **THEN** возвращено 100 (граница включительно; `input > 100 ? 100 : input`)

### Requirement: Пересчёт покрытия развлечений

`cityCultureUpdateCoverage()` SHALL пересчитывать покрытие развлечений
(`culture.c:99–107`) от населения `cityData.population.population`:
`theater = top(calcPercentage(500 × buildingCountActive(THEATER),
population))`, `amphitheater` — коэффициент 800, `colosseum` — 1500;
`hippodrome` — бинарный: 0, если `buildingCountActive(HIPPODROME) ≤ 0`,
иначе 100.

#### Scenario: Театр по активным зданиям

- **WHEN** активный театр один, население 1000
- **THEN** `theater = top(calcPercentage(500, 1000)) = 50`

#### Scenario: Ипподром бинарен

- **WHEN** активен хотя бы один ипподром при любом населении
- **THEN** `hippodrome = 100`; при нуле активных ипподромов `hippodrome = 0`

### Requirement: Пересчёт покрытия религии

`cityCultureUpdateCoverage()` SHALL пересчитывать покрытие религии
(`culture.c:109–144`): для каждого бога `CERES`…`VENUS` — `religion[god] =
top(calcPercentage(500 × oracles + 750 × малый храм + 1500 × большой храм,
population))`, где `oracles = buildingCountTotal(ORACLE)`; `oracle =
top(calcPercentage(500 × oracles, population))`; затем
`cityData.culture.religionCoverage` = сумма пяти покрытий / 5
(целочисленное деление).

#### Scenario: Оракул без храмов

- **WHEN** активен один оракул, храмов обоих размеров нет, население 1000
- **THEN** покрытие каждого бога и `oracle` равно `top(calcPercentage(500,
  1000)) = 50`, `religionCoverage = 50`

#### Scenario: Среднее покрытие религии

- **WHEN** покрытия пяти богов равны 50, 60, 70, 80, 90
- **THEN** `cityData.culture.religionCoverage = 350 / 5 = 70`

### Requirement: Пересчёт покрытия образования и здоровья

`cityCultureUpdateCoverage()` SHALL перед расчётом образования вызывать
`cityPopulationCalculateEducationalAge()` (`culture.c:147`), затем
рассчитывать (`culture.c:149–158`): `school` — 75 на школу от
`cityPopulationSchoolAge()`, `library` — 800 на население, `academy` — 100
на академию от `cityPopulationAcademyAge()`, `hospital` — 1000 на население;
каждое — `top(calcPercentage(...))` от числа активных зданий соответствующего
типа.

#### Scenario: Школа от школьного населения

- **WHEN** активна одна школа, `cityPopulationSchoolAge()` возвращает 500
- **THEN** `school = top(calcPercentage(75, 500)) = 15`

#### Scenario: Больница от населения

- **WHEN** активна одна больница, население 2000
- **THEN** `hospital = top(calcPercentage(1000, 2000)) = 50`

### Requirement: Расчёт средних показателей города

`cityCultureCalculate()` SHALL сбрасывать в 0 четыре средних
`cityData.culture`, затем обходить здания `i = 1 until MAX_BUILDINGS`
(`culture.c:169`): для здания в состоянии `BuildingState.IN_USE` с ненулевым
`houseSize` считать дом и накапливать `data.house.entertainment`/`numGods`/
`education`/`health`; при `numHouses > 0` делить каждую сумму на `numHouses`
(целочисленно); в конце вызвать `cityEntertainmentCalculateShows()` и
`cityFestivalCalculateCosts()` (`culture.c:186–187`).

#### Scenario: Среднее по домам

- **WHEN** два дома в состоянии IN_USE с `entertainment` 10 и 20
- **THEN** `cityData.culture.averageEntertainment = 30 / 2 = 15`

#### Scenario: Нет домов

- **WHEN** ни одно здание не прошло условие отбора
- **THEN** все четыре средних равны 0 (деление не выполняется)

#### Scenario: Порядок вызовов в конце

- **WHEN** `cityCultureCalculate()` завершает обход зданий
- **THEN** вызваны `cityEntertainmentCalculateShows()`, затем
  `cityFestivalCalculateCosts()`

### Requirement: Сериализация покрытия

`cityCultureSaveState(buf: Buffer)` и `cityCultureLoadState(buf: Buffer)`
SHALL переносить состояние покрытия в буфер и обратно с точной байтовой
раскладкой C (`culture.c:190–224`): 12 значений через `writeI32`/`readI32`
в порядке `theater`, `amphitheater`, `colosseum`, `hospital`, `hippodrome`,
`religion[0..4]`, `oracle`, `school`, `library`, `academy`, `hospital` —
`hospital` записывается и читается **дважды** (C-комментарий «Yes, hospital
is saved twice» сохраняется в KDoc).

#### Scenario: Round-trip

- **WHEN** состояние сохранено в буфер и загружено обратно
- **THEN** все поля покрытия равны исходным (включая `hospital`, прочитанный
  из второго значения)

#### Scenario: Раскладка hospital

- **WHEN** прочитан буфер, записанный `cityCultureSaveState`
- **THEN** `hospital` прочитан дважды: на 4-й позиции и на последней;
  порядок полей совпадает с C-порядком

### Requirement: Заглушки зависимостей

Модуль SHALL опираться на зависимости, отсутствующие в Kotlin-реализации,
покрытые заглушками (слово «заглушка» в KDoc каждой): `city/DataPrivate.kt`
— подструктуры `CityDataCulture` (5 полей) и `CityDataPopulation`
(`population`); `city/Population.kt` — три функции population;
`city/Entertainment.kt` — `cityEntertainmentCalculateShows()`;
`city/Festival.kt` — новый файл-заглушка с `cityFestivalCalculateCosts()`.
Существующие зависимости используются как есть (см. сценарий).

#### Scenario: Компиляция Culture.kt

- **WHEN** проект компилируется после переноса модуля
- **THEN** все вызовы зависимостей `Culture.kt` разрешаются: подструктура
  `cityData.culture` и `cityData.population.population` существуют, три
  функции population и `cityEntertainmentCalculateShows`/
  `cityFestivalCalculateCosts` объявлены (заглушками)

#### Scenario: Существующие зависимости не изменены

- **WHEN** проект компилируется после переноса модуля
- **THEN** `buildingCountActive`/`buildingCountTotal`, `BuildingType`,
  `GodType`, `calcPercentage`, `Buffer`, `buildingGet`,
  `Building`/`HouseData`/`MAX_BUILDINGS`, `BuildingState.IN_USE`
  используются как есть, без правок

#### Scenario: KDoc заглушек

- **WHEN** прочитан KDoc каждой заглушки зависимостей
- **THEN** содержит слово «заглушка», имя C-функции/структуры-источника и
  последствие (что возвращает заглушка и когда будет реализована)

### Requirement: Один файл модуля

Весь модуль `city/culture.c` + `city/culture.h` SHALL жить в одном
Kotlin-файле `city/Culture.kt`: приватное состояние покрытия, приватная
`top`, 17 публичных функций в C-порядке; KDoc на русском у каждого публичного
объявления (имя C-функции, ссылки на строки, `@param`/`@return`).
Существующая заглушка переписывается целиком; сигнатура
`cityCultureCoverageAverageEntertainment(): Int` сохраняется (потребитель —
`building/HouseService.kt`).

#### Scenario: Состав файла

- **WHEN** прочитан `city/Culture.kt`
- **THEN** файл содержит приватное состояние покрытия, приватную `top` и
  17 публичных функций в C-порядке; других файлов модуля не создаётся

#### Scenario: Потребитель не изменён

- **WHEN** проект компилируется после переписывания `Culture.kt`
- **THEN** `building/HouseService.kt` не изменён: его импорт
  `cityCultureCoverageAverageEntertainment` разрешается в новую реализацию
