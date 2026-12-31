# porting-038-city-festival Specification

## Purpose

Модуль фестивалей города Julius: стоимость фестивалей и вина от населения,
выбор бога и размера фестиваля, планирование с списанием стоимости и вина,
месячный обратный отсчёт и проведение праздника (эффекты настроения домов,
сообщение) — порт модуля `city/festival.c` (+ `city/festival.h`) на Kotlin.

## Requirements

### Requirement: Файл модуля `city/Festival.kt`

Весь модуль `city/festival.c` + `city/festival.h` SHALL жить в одном
Kotlin-файле `city/Festival.kt`: KDoc файла-заголовка → 14 публичных функций
и `private fun throwParty` в C-порядке `festival.c`. C-функции — top-level
`fun` с camelCase-именем и префиксом модуля `cityFestival`; static-хелпер
`throw_party` — `private fun throwParty` на своём месте в C-порядке (между
`schedule` и `update`). Типов и констант в модуле нет (`FESTIVAL_*` — в
`city/Constants.kt`).

#### Scenario: Состав файла

- **WHEN** прочитан `city/Festival.kt`
- **THEN** файл содержит все 14 публичных функций модуля в C-порядке
  `festival.c` (`isPlanned`, `monthsSinceLast`, `smallCost`, `largeCost`,
  `grandCost`, `grandWine`, `outOfWine`, `selectedGod`, `selectGod`,
  `selectedSize`, `selectSize`, `schedule`, `update`, `calculateCosts`) и
  `private fun throwParty` между `schedule` и `update` (`festival.c:92–118`);
  других файлов модуля не создаётся

#### Scenario: Потребитель заглушки сохранён

- **WHEN** проект компилируется после перезаписи
- **THEN** функция `cityFestivalCalculateCosts()` объявлена с тем же именем и
  сигнатурой, что и в заглушке (её вызывает `city/Culture.kt:354`)

### Requirement: Геттеры состояния фестиваля

Модуль SHALL определить семь геттеров — порты `festival.c:10–43`:
`cityFestivalIsPlanned()` (размер запланированного != `FESTIVAL_NONE`),
`cityFestivalMonthsSinceLast()`, `cityFestivalSmallCost()`,
`cityFestivalLargeCost()`, `cityFestivalGrandCost()`,
`cityFestivalGrandWine()` и `cityFestivalOutOfWine()` — каждый возвращает
соответствующее поле `cityData.festival` без побочных эффектов.

#### Scenario: Геттеры полей

- **WHEN** вызван любой из семи геттеров
- **THEN** возвращено значение поля `cityData.festival` с тем же именем
  (`monthsSinceFestival`, `smallCost`, `largeCost`, `grandCost`, `grandWine`,
  `notEnoughWine`); поле не изменяется

#### Scenario: Флаг запланированности

- **WHEN** вызван `cityFestivalIsPlanned()`
- **THEN** возвращено 1, если `cityData.festival.planned.size != FESTIVAL_NONE`,
  иначе 0 (`festival.c:10–13`)

### Requirement: Выбор бога фестиваля

Модуль SHALL определить пару функций — порты `festival.c:45–53`:
`cityFestivalSelectedGod()` (возвращает `selected.god`) и
`cityFestivalSelectGod(godId)` (устанавливает `selected.god`).

#### Scenario: Установка бога

- **WHEN** вызван `cityFestivalSelectGod(godId)`
- **THEN** `cityData.festival.selected.god` равен `godId` (`festival.c:50–53`)

#### Scenario: Чтение бога

- **WHEN** вызван `cityFestivalSelectedGod()`
- **THEN** возвращено `cityData.festival.selected.god` без побочных эффектов
  (`festival.c:45–48`)

### Requirement: Выбор размера фестиваля

Модуль SHALL определить пару функций — порты `festival.c:55–67`:
`cityFestivalSelectedSize()` (возвращает `selected.size`) и
`cityFestivalSelectSize(size): Int` — при `size == FESTIVAL_GRAND` и
ненулевом `notEnoughWine` возвращает 0, не изменяя выбор; иначе устанавливает
`selected.size` и возвращает 1.

#### Scenario: Выбор малого или большого фестиваля

- **WHEN** вызван `cityFestivalSelectSize(size)` при `size` != `FESTIVAL_GRAND`
- **THEN** `cityData.festival.selected.size` равен `size`, возвращено 1
  (`festival.c:60–67`)

#### Scenario: Великий фестиваль при нехватке вина

- **WHEN** вызван `cityFestivalSelectSize(FESTIVAL_GRAND)` при ненулевом
  `cityData.festival.notEnoughWine`
- **THEN** `selected.size` не изменяется, возвращено 0 (`festival.c:62–64`)

#### Scenario: Великий фестиваль при наличии вина

- **WHEN** вызван `cityFestivalSelectSize(FESTIVAL_GRAND)` при нулевом
  `notEnoughWine`
- **THEN** `selected.size` равен `FESTIVAL_GRAND`, возвращено 1
  (`festival.c:65–66`)

### Requirement: Планирование фестиваля `cityFestivalSchedule`

Модуль SHALL определить `cityFestivalSchedule()` — порт
`city_festival_schedule` (`festival.c:69–90`): копирует `selected` в
`planned` (бог и размер), выставляет `monthsToGo` по размеру (2/3/4),
списывает стоимость через `cityFinanceProcessSundry(cost)` и, для великого
фестиваля, удаляет вино со складов через
`buildingWarehousesRemoveResource(RESOURCE_WINE, grandWine)`.

#### Scenario: Копирование выбора и срок

- **WHEN** вызван `cityFestivalSchedule()`
- **THEN** `planned.god` и `planned.size` равны `selected.god` и
  `selected.size`; `planned.monthsToGo` равен 2 для `FESTIVAL_SMALL`, 3 для
  `FESTIVAL_LARGE`, 4 для `FESTIVAL_GRAND` (`festival.c:71–83`)

#### Scenario: Списание стоимости

- **WHEN** планирование завершает расчёт стоимости
- **THEN** вызван `cityFinanceProcessSundry(cost)` с `smallCost`/`largeCost`/
  `grandCost` по размеру фестиваля (`festival.c:74–85`)

#### Scenario: Вино великого фестиваля

- **WHEN** запланирован `FESTIVAL_GRAND`
- **THEN** вызван `buildingWarehousesRemoveResource(RESOURCE_WINE, grandWine)`;
  при других размерах склады не трогаются (`festival.c:87–89`)

### Requirement: Проведение фестиваля `throwParty`

Модуль SHALL определить `private fun throwParty()` — порт static-хелпера
`throw_party` (`festival.c:92–118`): при нулевом `firstFestivalEffectMonths`
выставляет его в 12 и меняет настроение домов на 7/9/12 (по размеру); иначе
при нулевом `secondFestivalEffectMonths` — то же на 2/3/5; затем
`monthsSinceFestival = 1`, обнуляет `monthsSinceFestival` выбранного бога,
публикует сообщение `MESSAGE_SMALL/LARGE/GRAND_FESTIVAL` и сбрасывает
`planned` (`size = FESTIVAL_NONE`, `monthsToGo = 0`).

#### Scenario: Первый фестиваль города

- **WHEN** вызван `throwParty` при `firstFestivalEffectMonths <= 0`
- **THEN** `firstFestivalEffectMonths` равен 12; настроение домов изменено на
  7/9/12 по размеру (`citySentimentChangeHappiness`); ветка второго эффекта не
  выполняется (`festival.c:94–100`)

#### Scenario: Второй и последующие фестивали

- **WHEN** вызван `throwParty` при ненулевом `firstFestivalEffectMonths` и
  `secondFestivalEffectMonths <= 0`
- **THEN** `secondFestivalEffectMonths` равен 12; настроение домов изменено на
  2/3/5 по размеру (`festival.c:101–108`)

#### Scenario: Фестивали с активными обоими эффектами

- **WHEN** вызван `throwParty` при ненулевых обоих счётчиках эффектов
- **THEN** настроение домов не изменяется, но счётчики, сообщение и сброс
  `planned` выполняются (`festival.c:94–117`)

#### Scenario: Состояние после проведения

- **WHEN** `throwParty` завершён
- **THEN** `monthsSinceFestival` равен 1; `gods[planned.god].monthsSinceFestival`
  равен 0; опубликовано сообщение `cityMessagePost(1, MESSAGE_*_FESTIVAL, 0, 0)`
  по размеру; `planned.size` равен `FESTIVAL_NONE`, `planned.monthsToGo` равен 0
  (`festival.c:109–117`)

### Requirement: Месячный update `cityFestivalUpdate`

Модуль SHALL определить `cityFestivalUpdate()` — порт
`city_festival_update` (`festival.c:120–135`): увеличивает
`monthsSinceFestival`, уменьшает счётчики эффектов первого и второго фестиваля
(при ненулевых), а при запланированном фестивале уменьшает `monthsToGo` и при
достижении нуля проводит праздник через `throwParty`.

#### Scenario: Ежемесячный тик

- **WHEN** вызван `cityFestivalUpdate()`
- **THEN** `monthsSinceFestival` увеличен на 1; каждый из
  `firstFestivalEffectMonths` и `secondFestivalEffectMonths` уменьшен на 1 при
  ненулевом значении (`festival.c:122–128`)

#### Scenario: Обратный отсчёт запланированного фестиваля

- **WHEN** вызван `cityFestivalUpdate()` при запланированном фестивале
  (`planned.size != FESTIVAL_NONE`)
- **THEN** `planned.monthsToGo` уменьшен на 1; при значении <= 0 вызван
  `throwParty` (`festival.c:129–134`)

#### Scenario: Без запланированного фестиваля

- **WHEN** вызван `cityFestivalUpdate()` при `planned.size == FESTIVAL_NONE`
- **THEN** только счётчики увеличены/уменьшены; `throwParty` не вызывается
  (`festival.c:129`)

### Requirement: Расчёт стоимости `cityFestivalCalculateCosts`

Модуль SHALL определить `cityFestivalCalculateCosts()` — порт
`city_festival_calculate_costs` (`festival.c:137–150`): вычисляет стоимости от
населения (`population / 20 + 10`, `population / 10 + 20`,
`population / 5 + 40`) и вино (`population / 500 + 1`); при нехватке вина на
складах выставляет `notEnoughWine = 1` и понижает выбранный размер с
`FESTIVAL_GRAND` до `FESTIVAL_LARGE`.

#### Scenario: Формулы от населения

- **WHEN** вызван `cityFestivalCalculateCosts()`
- **THEN** `smallCost = population / 20 + 10`, `largeCost = population / 10 +
  20`, `grandCost = population / 5 + 40`, `grandWine = population / 500 + 1`
  (целочисленное деление — `festival.c:139–142`)

#### Scenario: Нехватка вина

- **WHEN** `storedInWarehouses[RESOURCE_WINE] < grandWine`
- **THEN** `notEnoughWine` равен 1; если `selected.size == FESTIVAL_GRAND` —
  понижен до `FESTIVAL_LARGE` (`festival.c:143–149`)

#### Scenario: Вина достаточно

- **WHEN** вина на складах не меньше `grandWine`
- **THEN** `notEnoughWine` равен 0; выбранный размер не изменяется
  (`festival.c:143–149`)

### Requirement: Зависимости модуля

Модуль SHALL опираться на уже перенесённые зависимости: глобал `cityData` с
подструктурой `festival` — `city/DataPrivate.kt`; `FESTIVAL_*` —
`city/Constants.kt`; `cityMessagePost` — `city/Message.kt`;
`buildingWarehousesRemoveResource` — `building/Warehouse.kt`; `RESOURCE_WINE`
— `city/Resource.kt`. Три отсутствующие зависимости (`cityFinanceProcessSundry`,
`citySentimentChangeHappiness`, `MESSAGE_*_FESTIVAL`) SHALL быть добавлены
заглушками в файлы их C-владельцев.

#### Scenario: Состав зависимостей

- **WHEN** прочитаны файлы-владельцы зависимостей
- **THEN** `city/DataPrivate.kt` содержит `CityDataFestival` со всеми полями
  модуля (вложенные `Planned`/`Selected`), `GodStatus.monthsSinceFestival`,
  `CityDataPopulation.population` и `CityDataResource.storedInWarehouses`;
  `city/Constants.kt` — все четыре `FESTIVAL_*`; `city/Message.kt` —
  `cityMessagePost` и три константы `MESSAGE_SMALL_FESTIVAL = 38` /
  `MESSAGE_LARGE_FESTIVAL = 39` / `MESSAGE_GRAND_FESTIVAL = 40` (C-владелец
  `city/message.h:66–68`); `building/Warehouse.kt` —
  `buildingWarehousesRemoveResource`; `city/Resource.kt` — `RESOURCE_WINE`;
  `city/Finance.kt` — `cityFinanceProcessSundry` (C-владелец
  `city/finance.c:83–87`); `city/Sentiment.kt` — `citySentimentChangeHappiness`
  (C-владелец `city/sentiment.c:30–38`)

#### Scenario: KDoc заглушек зависимостей

- **WHEN** прочитаны добавленные заглушки `cityFinanceProcessSundry` и
  `citySentimentChangeHappiness`
- **THEN** KDoc каждой содержит слово **заглушка**, имя C-файла с реальной
  реализацией, краткое описание C-поведения и последствие для вызывающего кода
  (правило stubs-and-markers.md)

#### Scenario: Компиляция Festival.kt

- **WHEN** проект компилируется после переноса модуля
- **THEN** все зависимости разрешаются в `city/Festival.kt`; существующие
  функции и константы `Message.kt`, `Finance.kt` и `Sentiment.kt` не изменены

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления модуля: файла-заголовка
(каким C-модулям соответствует) и каждой функции (C-имя, `@param`/`@return`,
нетривиальные детали — в частности, что `selectSize` отклоняет великий
фестиваль при нехватке вина и что `throwParty` — static-хелпер C).

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Festival.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами — `@param`/`@return`; расхождения с C (если допущены) записаны

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/festival.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/festival.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `festival.done`
