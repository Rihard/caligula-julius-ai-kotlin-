# building-government Specification

## Purpose

Распределение казны между правительственными зданиями (`building/government.c`): подсчёт «единиц» по активным сенатам/форумам, деление казны города на единицы с остатком и распределение `tax_income_or_storage` между всеми работающими зданиями без домов по весам важности (сенат 8, сенат-1 5, форум-2 2, форум 1) с отдачей остатка самому важному зданию.

## Requirements

### Requirement: Подсчёт единиц и деление казны

`buildingGovernmentDistributeTreasury()` SHALL вычислить число «единиц» правительственных зданий по активным счётчикам (`buildingCountActive`): `5 × SENATE_1_UNUSED + 1 × FORUM + 8 × SENATE + 2 × FORUM_2_UNUSED`; прочитать казну (`cityFinanceTreasury()`); при `treasury > 0` и `units > 0` — вычислить `amountPerUnit = treasury / units` и `remainder = treasury − units × amountPerUnit`, иначе `amountPerUnit = 0` и `remainder = 0`.

#### Scenario: Единицы по активным зданиям

- **WHEN** функция вызвана
- **THEN** единицы подсчитаны по активным счётчикам: `SENATE` ×8, `SENATE_1_UNUSED` ×5, `FORUM_2_UNUSED` ×2, `FORUM` ×1

#### Scenario: Казна нулевая или единиц нет

- **WHEN** `cityFinanceTreasury()` возвращает 0 или `units == 0`
- **THEN** `amountPerUnit = 0` и `remainder = 0` (деление не выполняется)

#### Scenario: Деление с остатком

- **WHEN** `treasury > 0` и `units > 0`
- **THEN** `amountPerUnit = treasury / units`, `remainder = treasury − units × amountPerUnit`

### Requirement: Обход зданий и обнуление налоговых поступлений

Цикл распределения SHALL пройти по зданиям `i = 1` до `MAX_BUILDINGS − 1`: пропустить здания не в состоянии `IN_USE` и с `houseSize != 0`; обнулить `taxIncomeOrStorage`; пропустить здания с `numWorkers <= 0`; распределить по типу в порядке важности (`when`): `SENATE` → `SENATE_1_UNUSED` → `FORUM_2_UNUSED` → `FORUM`; каждое здание получает свой вес (`8/5/2/1` × `amountPerUnit`), остаток `remainder` отдаётся самому важному зданию, для которого он разрешён.

#### Scenario: Здание не в состоянии IN_USE

- **WHEN** здание `i` имеет `state != BuildingState.IN_USE.value`
- **THEN** здание пропущено (`taxIncomeOrStorage` не тронут)

#### Scenario: Здание с домами

- **WHEN** здание `i` имеет `houseSize != 0`
- **THEN** здание пропущено

#### Scenario: Сброс налоговых поступлений

- **WHEN** здание `i` в состоянии `IN_USE` и `houseSize == 0`
- **THEN** `taxIncomeOrStorage` обнулён (до проверки `numWorkers` и до `when` по типу)

#### Scenario: Рабочих нет

- **WHEN** `numWorkers <= 0`
- **THEN** выход после сброса (`taxIncomeOrStorage` остаётся 0)

#### Scenario: Здание другого типа

- **WHEN** здание `i` в состоянии `IN_USE`, `houseSize == 0`, `numWorkers > 0`, но тип не `SENATE`/`SENATE_1_UNUSED`/`FORUM`/`FORUM_2_UNUSED`
- **THEN** `taxIncomeOrStorage` остаётся 0 (ни одна ветвь `when` не сработала)

### Requirement: Распределение по важности с остатком

Ветви `when` SHALL распределять `taxIncomeOrStorage` по весам важности (`8/5/2/1` × `amountPerUnit`): каждое здание получает свой вес, а остаток `remainder` — первому встреченному зданию с наибольшим разрешённым весом (условие проверяет активные счётчики `buildingCountActive`, а не факт раздачи). Порядок ветвей сохранён с C-файла — от него зависит, какое здание получает остаток.

#### Scenario: Сенат получает остаток

- **WHEN** тип здания — `SENATE`
- **THEN** `taxIncomeOrStorage = 8 × amountPerUnit + remainder`, `remainder = 0`

#### Scenario: Сенат-1 получает остаток при отсутствии сената

- **WHEN** тип — `SENATE_1_UNUSED`, `remainder != 0` и `buildingCountActive(SENATE) == 0`
- **THEN** `taxIncomeOrStorage = 5 × amountPerUnit + remainder`, `remainder = 0`

#### Scenario: Сенат-1 без остатка

- **WHEN** тип — `SENATE_1_UNUSED` и (`remainder == 0` или есть активный `SENATE`)
- **THEN** `taxIncomeOrStorage = 5 × amountPerUnit`

#### Scenario: Форум-2 получает остаток при отсутствии сената и сената-1

- **WHEN** тип — `FORUM_2_UNUSED`, `remainder != 0` и `buildingCountActive(SENATE) == 0` и `buildingCountActive(SENATE_1_UNUSED) == 0`
- **THEN** `taxIncomeOrStorage = 2 × amountPerUnit + remainder`, `remainder = 0`

#### Scenario: Форум-2 без остатка

- **WHEN** тип — `FORUM_2_UNUSED` и (`remainder == 0` или есть активный `SENATE` или `SENATE_1_UNUSED`)
- **THEN** `taxIncomeOrStorage = 2 × amountPerUnit`

#### Scenario: Форум получает остаток при отсутствии более важных

- **WHEN** тип — `FORUM`, `remainder != 0` и `buildingCountActive(SENATE) == 0`, `buildingCountActive(SENATE_1_UNUSED) == 0` и `buildingCountActive(FORUM_2_UNUSED) == 0`
- **THEN** `taxIncomeOrStorage = amountPerUnit + remainder`, `remainder = 0`

#### Scenario: Форум без остатка

- **WHEN** тип — `FORUM` и (`remainder == 0` или есть активный `SENATE`, `SENATE_1_UNUSED` или `FORUM_2_UNUSED`)
- **THEN** `taxIncomeOrStorage = amountPerUnit`

### Requirement: Заглушка зависимости казны

`cityFinanceTreasury()` в `city/Finance.kt` SHALL быть **заглушкой** `city_finance_treasury` (C `city/finance.c:12`: `return city_data.finance.treasury`) до переноса `city/finance.c`: возвращает 0 — казна нетронута. Последствие: `treasury > 0` ложно → `amountPerUnit = 0`, `remainder = 0` → `taxIncomeOrStorage` всех работающих правительственных зданий обнуляется — то же поведение C при нетронутой казне.

#### Scenario: Заглушка возвращает ноль

- **WHEN** вызвана `cityFinanceTreasury()`
- **THEN** возвращено 0 (казна нетронута)

#### Scenario: Последствие для распределения

- **WHEN** `buildingGovernmentDistributeTreasury()` вызвана с заглушкой
- **THEN** `amountPerUnit = 0`, `remainder = 0`; `taxIncomeOrStorage` работающих правительственных зданий обнулён

### Requirement: Единственный Kotlin-файл и документация

Всё содержимое `building/government.c` и `building/government.h` SHALL быть в одном Kotlin-файле `building/Government.kt` (package `com.bsl90.exp.julius.building`): 1 публичная функция — `public fun buildingGovernmentDistributeTreasury()`. KDoc на русском у каждой функции, класса и переменной: описание, `@param`/`@return`, C-имя функции в первой строке; у заглушек — слово **заглушка**, C-файл и последствия.

#### Scenario: Порядок объявлений

- **WHEN** файл `building/Government.kt` прочитан
- **THEN** порядок функций совпадает с порядком объявлений в `building/government.c`

#### Scenario: Документация

- **WHEN** любая функция/переменная модуля проверена
- **THEN** у неё есть KDoc с C-именем; у заглушки — пометка **заглушка** с C-файлом и последствиями

### Requirement: Компиляция как критерий приёмки

Единственная проверка корректности переноса SHALL быть успешная компиляция проекта (`mvn compile` из корня репозитория). Тесты на этом этапе не пишутся.

#### Scenario: Успешная компиляция

- **WHEN** выполнен `mvn compile`
- **THEN** сборка завершена с `BUILD SUCCESS`

### Requirement: Маркер обработанного файла

После успешной компиляции SHALL быть создан пустой файл `original/src/building/government.done` — флаг переноса модуля. Если маркер уже существует до начала работ — задача прерывается с сообщением.

#### Scenario: Маркер создан

- **WHEN** все этапы переноса выполнены и компиляция успешна
- **THEN** файл `original/src/building/government.done` существует и пуст

#### Scenario: Маркер уже существует

- **WHEN** проверка перед началом работ обнаружила `original/src/building/government.done`
- **THEN** работы прерваны с сообщением пользователю