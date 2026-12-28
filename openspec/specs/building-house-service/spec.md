# building-house-service Specification

## Purpose

Порт модуля `building/house_service.c` (+ `house_service.h`) на Kotlin:
сервисный слой домов — постепенный распад (decay) услуг дома и покрытия
налоговых сборщиков, распад охваченных домов и расчёт культурных агрегатов
дома (entertainment, education, religion, health) по работающим услугам.

## Requirements

### Requirement: Распад услуг дома

`houseServiceDecayCulture()` SHALL пройти по зданиям `1..MAX_BUILDINGS - 1`,
пропустить здания не в состоянии `IN_USE` и без `houseSize`, и для каждого
жилого дома уменьшить на 1 каждый из 18 счётчиков услуг
(`theater`, `amphitheaterActor`, `amphitheaterGladiator`, `colosseumGladiator`,
`colosseumLion`, `hippodrome`, `school`, `library`, `academy`, `barber`,
`clinic`, `bathhouse`, `hospital`, `templeCeres`, `templeNeptune`,
`templeMercury`, `templeMars`, `templeVenus`), не опуская ниже 0.

#### Scenario: Услуга активна

- **WHEN** у жилого дома в состоянии `IN_USE` счётчик услуги больше 0
- **THEN** счётчик уменьшен на 1

#### Scenario: Услуга уже обнулена

- **WHEN** счётчик услуги равен 0
- **THEN** счётчик остаётся 0 (отрицательных значений нет)

#### Scenario: Дом не участвует

- **WHEN** здание не в состоянии `IN_USE` или `houseSize == 0`
- **THEN** ни один счётчик услуг этого здания не изменён

### Requirement: Распад покрытия налоговых сборщиков

`houseServiceDecayTaxCollector()` SHALL пройти по зданиям `1..MAX_BUILDINGS - 1`
и для каждого здания в состоянии `IN_USE` с `houseTaxCoverage > 0` уменьшить
`houseTaxCoverage` на 1.

#### Scenario: Покрытие активно

- **WHEN** здание в состоянии `IN_USE` имеет `houseTaxCoverage > 0`
- **THEN** `houseTaxCoverage` уменьшен на 1

#### Scenario: Покрытие отсутствует

- **WHEN** здание не в состоянии `IN_USE` или `houseTaxCoverage == 0`
- **THEN** `houseTaxCoverage` не изменён

### Requirement: Распад охваченных домов

`houseServiceDecayHousesCovered()` SHALL пройти по зданиям `1..MAX_BUILDINGS - 1`
и для каждого здания не в состоянии `UNUSED` и не типа `TOWER` уменьшить
`housesCovered` на 1, а при значении ≤ 1 обнулить его.

#### Scenario: Домов больше одного

- **WHEN** здание не `UNUSED`, не `TOWER` и `housesCovered > 1`
- **THEN** `housesCovered` уменьшен на 1

#### Scenario: Дом или меньше

- **WHEN** здание не `UNUSED`, не `TOWER` и `housesCovered <= 1`
- **THEN** `housesCovered` установлен в 0

#### Scenario: Башня или пустое здание

- **WHEN** здание в состоянии `UNUSED` или типа `TOWER`
- **THEN** `housesCovered` не изменён

### Requirement: Расчёт культурных агрегатов дома

`houseServiceCalculateCultureAggregates()` SHALL вычислить базовое значение
развлечений как `cityCultureCoverageAverageEntertainment() / 5` и для каждого
жилого дома в состоянии `IN_USE` пересчитать поля `entertainment`, `education`,
`numGods` и `health` по работающим услугам дома.

#### Scenario: Развлечения

- **WHEN** дом обработан
- **THEN** `entertainment` равен базе, плюс 10 за `theater`, плюс 10 за
  `amphitheaterActor` (или 15, если также есть `amphitheaterGladiator`), плюс
  15 за `colosseumGladiator` (или 25, если также есть `colosseumLion`), плюс 30
  за `hippodrome`

#### Scenario: Образование

- **WHEN** дом обработан
- **THEN** `education` равен 0 без услуг, 1 при наличии `school` или `library`,
  2 при наличии обоих, 3 при наличии обоих и `academy`

#### Scenario: Число богов

- **WHEN** дом обработан
- **THEN** `numGods` равен числу храмов среди `templeCeres`, `templeNeptune`,
  `templeMercury`, `templeMars`, `templeVenus` (0..5)

#### Scenario: Здоровье

- **WHEN** дом обработан
- **THEN** `health` равен 1 за `clinic` плюс 1 за `hospital` (0..2)

#### Scenario: Дом не участвует

- **WHEN** здание не в состоянии `IN_USE` или `houseSize == 0`
- **THEN** агрегаты этого здания не пересчитаны

### Requirement: Однофайловый порт модуля

Содержимое `house_service.c` и `house_service.h` SHALL быть перенесено в один
Kotlin-файл `src/main/kotlin/com/bsl90/exp/julius/building/HouseService.kt`
(CamelCase, без разделения на несколько файлов), с KDoc-документацией каждой
функции, класса и переменной и сохранением семантики C-оригинала.

#### Scenario: Структура файла

- **WHEN** порт завершён
- **THEN** все 4 публичные функции (`houseServiceDecayCulture`,
  `houseServiceDecayTaxCollector`, `houseServiceDecayHousesCovered`,
  `houseServiceCalculateCultureAggregates`) и приватный хелпер `decay`
  находятся в `HouseService.kt`

#### Scenario: Документация

- **WHEN** код ревьюится
- **THEN** каждая функция и переменная имеют KDoc с описанием и ссылкой на
  C-оригинал

### Requirement: Заглушки зависимостей

Для каждой зависимости, отсутствующей в Kotlin-реализации, SHALL быть написана
заглушка в её собственном файле (по одному файлу на C-модуль), с явной пометкой
«заглушка» в KDoc и описанием настоящего поведения C-оригинала.

#### Scenario: Зависимость отсутствует

- **WHEN** функция/поле, нужные `HouseService.kt`, отсутствуют в
  Kotlin-реализации
- **THEN** в файле соответствующего C-модуля написана заглушка с KDoc-пометкой
  «заглушка», описывающим настоящее поведение C-функции и последствие заглушки

#### Scenario: Зависимость уже реализована

- **WHEN** зависимость уже присутствует в Kotlin-реализации
- **THEN** новая заглушка не создаётся, используется существующая

#### Scenario: Перечень недостающих зависимостей на момент планирования

- **WHEN** сверяются зависимости `house_service.c` с Kotlin-реализацией
- **THEN** заглушка нужна только в `city/Culture.kt` (новый файл:
  `cityCultureCoverageAverageEntertainment`, `city/culture.h:13`); все
  остальные зависимости (`buildingGet`, `MAX_BUILDINGS`, `BuildingState`,
  `BuildingType.TOWER`, поля `Building` и `HouseData`) уже реализованы

### Requirement: Проверка маркера и маркер обработки

Перед началом работ SHALL проверено наличие `original/src/building/house_service.done`
(существует — прерывание с сообщением); после успешного завершения SHALL создан
пустой файл-маркер. Оригинальный C-код не модифицируется иначе.

#### Scenario: Маркер уже существует

- **WHEN** `original/src/building/house_service.done` присутствует до начала работ
- **THEN** работа прервана, о факте сообщено пользователю

#### Scenario: Успешное завершение

- **WHEN** все этапы (проверки, заглушки, конвертация, компиляция) выполнены успешно
- **THEN** создан пустой `original/src/building/house_service.done`

### Requirement: Критерий приёмки — компиляция

Порт SHALL считаться завершённым при успешной компиляции проекта
(`mvn compile` или эквивалент). Тесты на этом этапе не пишутся.

#### Scenario: Компиляция успешна

- **WHEN** сборка Maven завершена после всех изменений
- **THEN** ошибок компиляции нет

#### Scenario: Компиляция упала

- **WHEN** сборка завершается ошибкой
- **THEN** ошибка исправляется до создания `.done`-маркера