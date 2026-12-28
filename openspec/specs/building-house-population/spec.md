# building-house-population Specification

## Purpose

Порт модуля `building/house_population.c` (+ `house_population.h`) на Kotlin:
население домов города — добавление и удаление жителей, пересчёт свободных мест
(`house_population_room`), создание иммигрантов и эмигрантов, годовой миграционный
цикл с сообщениями о населении и расчётом работников, выселение перенаселённых домов.

## Requirements

### Requirement: Добавление жителей в дома города

`housePopulationAddToCity(numPeople)` SHALL добавить до `numPeople` жителей по
жилым домам города (используется при рождении) и вернуть фактическое число
добавленных, обходя дома по кругу от last-used-add id не более `MAX_BUILDINGS`
итераций.

#### Scenario: Добавление в дом с местом

- **WHEN** найден дом с `state == IN_USE`, `houseSize != 0`, `distanceFromEntry > 0`,
  `housePopulation > 0` и `housePopulation < maxPeople`
- **THEN** `added` и `housePopulation` увеличены на 1, `housePopulationRoom = maxPeople - housePopulation`, id дома сохранён через `cityPopulationSetLastUsedHouseAdd`

#### Scenario: Объединённый дом

- **WHEN** дом-кандидат имеет `houseIsMerged != 0`
- **THEN** `maxPeople` (из `ModelRegistry.modelGetHouse(subtypeHouseLevel).maxPeople`) умножён на 4 перед сравнением с `housePopulation`

#### Scenario: Дом заполнен

- **WHEN** дом-кандидат имеет `housePopulation >= maxPeople`
- **THEN** `added` и `housePopulation` не меняются (last-used-add при этом уже сохранён)

#### Scenario: Немаксимальное число итераций

- **WHEN** пройдены все `MAX_BUILDINGS` id (с переходом `id >= MAX_BUILDINGS → id = 1`), а `added < numPeople`
- **THEN** функция возвращает фактическое число добавленных

### Requirement: Удаление жителей из домов города

`housePopulationRemoveFromCity(numPeople)` SHALL удалить до `numPeople` жителей по
жилым домам (рождаемость и запросы войск) и вернуть фактическое число удалённых,
обходя дома по кругу от last-used-remove id не более `4 * MAX_BUILDINGS` итераций.

#### Scenario: Удаление из населённого дома

- **WHEN** найден дом с `state == IN_USE`, `houseSize != 0` и `housePopulation > 0`
- **THEN** `removed` увеличен, `housePopulation` уменьшен на 1, id сохранён через `cityPopulationSetLastUsedHouseRemove`

#### Scenario: Пустой дом-кандидат

- **WHEN** дом-кандидат имеет `housePopulation == 0`
- **THEN** `removed` не увеличивается (last-used-remove при этом сохранён)

### Requirement: Пересчёт свободных мест домов

`housePopulationUpdateRoom()` SHALL очистить ёмкость населения
(`cityPopulationClearCapacity()`), заполнить список домов (здания `1..MAX_BUILDINGS - 1`
с `state == IN_USE` и `houseSize != 0`) и пересчитать `housePopulationRoom` каждого
дома списка по его соединению с Римом.

#### Scenario: Дом соединён с Римом

- **WHEN** у дома `distanceFromEntry > 0`
- **THEN** `maxPop = modelGetHouse(subtypeHouseLevel).maxPeople` (×4 при `houseIsMerged`),
  вызван `cityPopulationAddCapacity(housePopulation, maxPop)`,
  `housePopulationRoom = maxPop - housePopulation`, `houseHighestPopulation` обновлён при превышении

#### Scenario: Дом не соединён с Римом и населён

- **WHEN** у дома `distanceFromEntry == 0` и `housePopulation > 0`
- **THEN** `housePopulationRoom = -housePopulation` (отрицательное значение — метка выселения)

#### Scenario: Пустой дом

- **WHEN** у дома `distanceFromEntry == 0` и `housePopulation == 0`
- **THEN** `housePopulationRoom` остаётся 0

### Requirement: Создание иммигрантов

`housePopulationCreateImmigrants(numPeople)` SHALL создать иммигрантов по домам из
списка домов за два прохода — сначала дома с запасом мест ≥ 8 (до 4 иммигрантов
за дом), затем дома с меньшим запасом (до `housePopulationRoom` за дом) — и вернуть
число фактически созданных.

#### Scenario: Подготовка — мёртвая иммигрант-фигура

- **WHEN** у дома `immigrantFigureId != 0` и `figureGet(id).state != FIGURE_STATE_ALIVE`
- **THEN** `immigrantFigureId` обнулён до проходов создания, дом доступен для новых иммигрантов

#### Scenario: Дом с запасом мест ≥ 8

- **WHEN** дом имеет `distanceFromEntry > 0`, `housePopulationRoom >= 8`, `immigrantFigureId == 0`
- **THEN** через `figureCreateImmigrant(b, n)` создано до 4 иммигрантов (или остаток `toImmigrate`, если он меньше)

#### Scenario: Дом с запасом мест < 8

- **WHEN** первый проход не заполнил всех иммигрантов и дом имеет `0 < housePopulationRoom < 8`, `immigrantFigureId == 0`
- **THEN** во втором проходе создано до `housePopulationRoom` иммигрантов

#### Scenario: Мест не хватило

- **WHEN** пройдены все дома, а `toImmigrate > 0`
- **THEN** возвращено `numPeople - toImmigrate` — число фактически созданных

### Requirement: Создание эмигрантов

`housePopulationCreateEmigrants(numPeople)` SHALL создать эмигрантов по домам
списка: внешний цикл по уровням дома от `HOUSE_SMALL_TENT` (0) до `HOUSE_LARGE_INSULA`
(10) не включительно, за дом — до `min(4, housePopulation)` эмигрантов; вернуть
число фактически созданных.

#### Scenario: Дом с 4+ жителями

- **WHEN** дом уровня из диапазона имеет `housePopulation >= 4`
- **THEN** через `figureCreateEmigrant(b, n)` создано до 4 эмигрантов (или остаток `toEmigrate`)

#### Scenario: Дом с 1–3 жителями

- **WHEN** дом уровня из диапазона имеет `housePopulation` в диапазоне 1..3
- **THEN** создано до `housePopulation` эмигрантов (или остаток `toEmigrate`)

#### Scenario: Виллы и палации не участвуют

- **WHEN** дом имеет `subtypeHouseLevel >= HOUSE_LARGE_INSULA` (10)
- **THEN** эмигранты из него не создаются (внешний цикл по уровням их не охватывает)

### Requirement: Годовой миграционный цикл

`housePopulationUpdateMigration()` SHALL выполнить `cityMigrationUpdate()`,
`cityPopulationYearlyUpdate()`, расчёт работников (`cityLaborCalculateWorkers`) и
сообщения о населении по порогам {500, 1000, 2000, 3000, 5000, 10000, 15000, 20000, 25000}.

#### Scenario: Расчёт работников

- **WHEN** в городе есть населённые дома
- **THEN** `cityLaborCalculateWorkers` вызван с `numPlebs` (сумма `housePopulation`
  домов с `subtypeHouseLevel < HOUSE_SMALL_VILLA` (12)) и `numPatricians`
  (с `subtypeHouseLevel >= HOUSE_SMALL_VILLA`)

#### Scenario: Население превысило порог

- **WHEN** `cityPopulation() >= P` и `cityMessageMarkPopulationShown(P)` истинно
- **THEN** вызван `cityMessagePost(1, MESSAGE_POPULATION_P, 0, 0)` (константы 2..10 из C-enum `message_type`)

#### Scenario: Порог уже показан

- **WHEN** `cityMessageMarkPopulationShown(P)` вернуло ложь
- **THEN** сообщение для порога `P` не отправлено

### Requirement: Выселение перенаселённых домов

`housePopulationEvictOvercrowded()` SHALL пройти по списку домов и для каждого дома
с `housePopulationRoom < 0` выселить `-housePopulationRoom` человек через
`figureCreateHomeless(b.x, b.y, n)`, уменьшив `housePopulation` или переведя дом
в `BUILDING_STATE_UNDO`.

#### Scenario: Частичное выселение

- **WHEN** `-housePopulationRoom < housePopulation`
- **THEN** создано `-housePopulationRoom` бездомных, `housePopulation` уменьшено на это число

#### Scenario: Полное выселение

- **WHEN** `-housePopulationRoom >= housePopulation`
- **THEN** создано `-housePopulationRoom` бездомных, `state` дома установлен в `BUILDING_STATE_UNDO`

### Requirement: Однофайловый порт модуля

Содержимое `house_population.c` и `house_population.h` SHALL быть перенесено в один
Kotlin-файл `src/main/kotlin/com/bsl90/exp/julius/building/HousePopulation.kt`
(CamelCase, без разделения на несколько файлов), с KDoc-документацией каждой
функции, класса и переменной и сохранением семантики C-оригинала.

#### Scenario: Структура файла

- **WHEN** порт завершён
- **THEN** все 7 публичных функций (`housePopulationAddToCity`, `housePopulationRemoveFromCity`,
  `housePopulationUpdateRoom`, `housePopulationCreateImmigrants`, `housePopulationCreateEmigrants`,
  `housePopulationUpdateMigration`, `housePopulationEvictOvercrowded`) и приватные
  хелперы (`fillBuildingListWithHouses`, `calculateWorkingPopulation`) находятся в `HousePopulation.kt`

#### Scenario: Документация

- **WHEN** код ревьюится
- **THEN** каждая функция, класс и переменная имеют KDoc с описанием и ссылкой на C-оригинал

### Requirement: Заглушки зависимостей

Для каждой зависимости, отсутствующей в Kotlin-реализации, SHALL быть написана
заглушка в её собственном файле (по одному файлу на C-модуль), с явной пометкой
«заглушка» в KDoc и описанием настоящего поведения C-оригинала.

#### Scenario: Зависимость отсутствует

- **WHEN** функция/поле, нужные `HousePopulation.kt`, отсутствуют в Kotlin-реализации
- **THEN** в файле соответствующего C-модуля написана заглушка с KDoc-пометкой «заглушка», описывающим настоящее поведение C-функции и последствие заглушки

#### Scenario: Зависимость уже реализована

- **WHEN** зависимость уже присутствует в Kotlin-реализации
- **THEN** новая заглушка не создаётся, используется существующая

#### Scenario: Перечень недостающих зависимостей на момент планирования

- **WHEN** сверяются зависимости `house_population.c` с Kotlin-реализацией
- **THEN** заглушки нужны в: `city/Population.kt` (7 функций last-used-house /
  capacity / yearly-update), `building/List.kt` (новый файл: `buildingListLargeClear`,
  `buildingListLargeAdd`, `buildingListLargeSize`, `buildingListLargeItems`),
  `city/Labor.kt` (`cityLaborCalculateWorkers`), `city/Message.kt`
  (`cityMessageMarkPopulationShown` + `MESSAGE_POPULATION_*`), `city/Migration.kt`
  (новый файл: `cityMigrationUpdate`), `figuretype/Migrant.kt`
  (`figureCreateImmigrant`, `figureCreateEmigrant`), `building/Model.kt` (поле
  `maxPeople` в `ModelHouse`)

### Requirement: Проверка маркера и маркер обработки

Перед началом работ SHALL проверено наличие `original/src/building/house_population.done`
(существует — прерывание с сообщением); после успешного завершения SHALL создан
пустой файл-маркер. Оригинальный C-код не модифицируется иначе.

#### Scenario: Маркер уже существует

- **WHEN** `original/src/building/house_population.done` присутствует до начала работ
- **THEN** работа прервана, о факте сообщено пользователю

#### Scenario: Успешное завершение

- **WHEN** все этапы (проверки, заглушки, конвертация, компиляция) выполнены успешно
- **THEN** создан пустой `original/src/building/house_population.done`

### Requirement: Критерий приёмки — компиляция

Порт SHALL считаться завершённым при успешной компиляции проекта
(`./gradlew build` или эквивалент). Тесты на этом этапе не пишутся.

#### Scenario: Компиляция успешна

- **WHEN** сборка Gradle завершена после всех изменений
- **THEN** ошибок компиляции нет

#### Scenario: Компиляция упала

- **WHEN** сборка завершается ошибкой
- **THEN** ошибка исправляется до создания `.done`-маркера