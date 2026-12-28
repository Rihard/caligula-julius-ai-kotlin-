# building-list Specification

## Purpose

Порт модуля `building/list.c` (+ `list.h`) на Kotlin: временные списки зданий
для обработки по тику — малый, большой и список горящих с операциями очистки,
добавления (с разной политикой переполнения), чтения размера и записей, а
также сохранение и загрузка состояния всех трёх списков через буферы.

## Requirements

### Requirement: Малый список зданий

Модуль SHALL предоставлять малый список id зданий с ёмкостью `MAX_SMALL`
(500): `buildingListSmallClear()` сбрасывает размер в 0;
`buildingListSmallAdd(buildingId)` добавляет id и при переполнении
(`size >= MAX_SMALL`) удерживает размер равным `MAX_SMALL − 1` (последняя
запись перезаписывается следующим добавлением); `buildingListSmallSize()`
возвращает текущий размер; `buildingListSmallItems()` возвращает массив id
(значимы элементы `0 until buildingListSmallSize()`).

#### Scenario: Добавление в непустой список

- **WHEN** вызван `buildingListSmallAdd(id)` при размере списка меньше
  `MAX_SMALL`
- **THEN** id записан в позицию `size`, размер увеличен на 1

#### Scenario: Переполнение малого списка

- **WHEN** вызван `buildingListSmallAdd(id)` при размере, достигшем `MAX_SMALL`
- **THEN** id записан в последнюю позицию, размер удержан равным
  `MAX_SMALL − 1` (499); следующий вызов перезаписывает последнюю запись

#### Scenario: Очистка

- **WHEN** вызван `buildingListSmallClear()`
- **THEN** размер равен 0; массив записей не обнуляется (значимы только
  элементы до размера)

### Requirement: Большой список зданий

Модуль SHALL предоставлять большой список id зданий с ёмкостью `MAX_LARGE`
(2000): очистка (`buildingListLargeClear`), добавление
(`buildingListLargeAdd`), размер (`buildingListLargeSize`) и записи
(`buildingListLargeItems`). Сигнатуры четырёх функций MUST совпадать с
существующими — их зовёт `HousePopulation.kt`.

#### Scenario: Добавление в непустой список

- **WHEN** вызван `buildingListLargeAdd(id)` при размере меньше `MAX_LARGE`
- **THEN** id записан в позицию `size`, размер увеличен на 1

#### Scenario: Переполнение большого списка

- **WHEN** вызван `buildingListLargeAdd(id)` при размере, достигшем `MAX_LARGE`
- **THEN** id молча отброшен, размер не изменён

#### Scenario: Очистка только размера

- **WHEN** вызван `buildingListLargeClear(0)`
- **THEN** размер равен 0, значения записей в массиве сохранены

#### Scenario: Очистка с обнулением записей

- **WHEN** вызван `buildingListLargeClear(clearEntries)` при `clearEntries != 0`
- **THEN** размер равен 0 и весь массив записей обнулён

### Requirement: Список горящих зданий

Модуль SHALL предоставлять список горящих зданий с ёмкостью `MAX_BURNING`
(500) и счётчиком `total`: очистка (`buildingListBurningClear`), добавление
(`buildingListBurningAdd`), размер (`buildingListBurningSize`) и записи
(`buildingListBurningItems`).

#### Scenario: Добавление в непустой список

- **WHEN** вызван `buildingListBurningAdd(id)` при размере меньше
  `MAX_BURNING`
- **THEN** id записан в позицию `size`, размер увеличен на 1, `total`
  увеличен на 1

#### Scenario: Переполнение списка горящих

- **WHEN** вызван `buildingListBurningAdd(id)` при размере, достигшем `MAX_BURNING`
- **THEN** id записан в последнюю позицию, размер удержан равным
  `MAX_BURNING − 1` (499), `total` увеличен на 1 (счётчик всех добавлений,
  не записей в массиве)

#### Scenario: Очистка

- **WHEN** вызван `buildingListBurningClear()`
- **THEN** размер и `total` равны 0

### Requirement: Сохранение состояния списков

`buildingListSaveState(small, large, burning, burningTotals)` SHALL записать
в буферы полное состояние трёх списков: все ячейки массивов как i16 (малый,
большой, горящие) и затем `total` и `size` списка горящих как i32 в буфер
`burningTotals`.

#### Scenario: Запись полного состояния

- **WHEN** вызван `buildingListSaveState` с четырьмя буферами
- **THEN** записано 500 i16 (малый), 2000 i16 (большой), 500 i16 (горящие) и
  2 i32 (`total`, затем `size`) — в том порядке, в котором значения читаются
  при загрузке

#### Scenario: Списки меньше ёмкости

- **WHEN** размер списка меньше его ёмкости
- **THEN** записаны все ячейки массива (хвост — значения, оставшиеся от
  предыдущих добавлений или нули), а не только значимые элементы

### Requirement: Загрузка состояния списков

`buildingListLoadState(small, large, burning, burningTotals)` SHALL
восстановить состояние трёх списков из буферов в порядке, обратном
сохранению: `MAX_SMALL` значений малого списка из `small` (i16),
`MAX_LARGE` значений большого списка из `large` (i16), `MAX_BURNING` значений
списка горящих из `burning` (i16), затем `total` и `size` списка горящих из
`burningTotals` (i32, сначала `total`, потом `size`).

#### Scenario: Восстановление полного состояния

- **WHEN** вызван `buildingListLoadState` с буферами, заполненными
  `buildingListSaveState`
- **THEN** массивы всех трёх списков, `total` и `size` списка горящих
  восстановлены побайтово идентично сохранённым значениям

#### Scenario: Загрузка до записи

- **WHEN** вызван `buildingListLoadState` с буферами-заглушками (методы
  `Buffer` возвращают 0 до порта `core/buffer.c`)
- **THEN** все массивы заполнены нулями, `total` и `size` равны 0 — без
  ошибок выполнения