# porting-045-city-map Specification

## Purpose

Модуль карты города Julius: тайлы входа/выхода и их флаги (геттеры с
семантикой C-указателя на поля глобала, сеттеры через `map_grid_offset`),
рейтинг 10 крупнейших дорожных сетей (индекс сети с sentinel `11`, очистка,
вставка со сдвигом) — порт модуля `city/map.c` (+ `city/map.h`) на Kotlin.

## Requirements

### Requirement: Файл модуля `city/Map.kt`

Весь модуль `city/map.c` + `city/map.h` SHALL жить в одном Kotlin-файле
`city/Map.kt`: KDoc файла-заголовка → 4 геттера → static-хелпер `setTile` →
4 сеттера → 3 функции дорожных сетей (11 публичных top-level `fun` и 1
`private fun` static-хелпер в C-порядке `map.c`). Существующий заглушка-файл
переписывается; имена двух существующих функций сохраняются.

#### Scenario: Состав файла

- **WHEN** прочитан `city/Map.kt`
- **THEN** файл содержит 4 геттера (`cityMapEntryPoint`, `cityMapExitPoint`,
  `cityMapEntryFlag`, `cityMapExitFlag`), `setTile`, 4 сеттера
  (`cityMapSetEntryPoint`, `cityMapSetExitPoint`, `cityMapSetEntryFlag`,
  `cityMapSetExitFlag`) и 3 функции дорожных сетей (`cityMapRoadNetworkIndex`,
  `cityMapClearLargestRoadNetworks`, `cityMapAddToLargestRoadNetworks`) в
  C-порядке `map.c:6–87`; других файлов модуля не создаётся

#### Scenario: Заглушки заменены реализациями

- **WHEN** прочитан `city/Map.kt` после переноса
- **THEN** ни одна функция модуля не помечена **заглушкой** в KDoc;
  существующие `cityMapEntryPoint` и `cityMapExitPoint` имеют те же имена и
  реальные тела; остальные 9 публичных функций и 1 static-хелпер добавлены

### Requirement: Геттеры тайлов карты

Модуль SHALL определить 4 геттера — порты `map.c:6–24`: `cityMapEntryPoint`,
`cityMapExitPoint`, `cityMapEntryFlag`, `cityMapExitFlag` — каждый возвращает
соответствующее поле `cityData.map` (`entryPoint`, `exitPoint`, `entryFlag`,
`exitFlag`) как `MapTile`. C-функции возвращают `const map_tile *` —
указатель на поле глобала; Kotlin-порт возвращает тот же объект (семантика
ссылки): мутации результата видны через `cityData.map`.

#### Scenario: Ссылочная семантика

- **WHEN** вызван любой из 4 геттеров и результат мутирован
- **THEN** мутации видны через соответствующее поле `cityData.map` (тот же
  экземпляр `MapTile`); повторный вызов возвращает тот же экземпляр
  (`map.c:6–24`)

### Requirement: Static-хелпер `setTile`

Модуль SHALL определить `setTile(tile: MapTile, x: Int, y: Int): Int` — порт
static-хелпера `map.c:26–33`: вычисляет `mapGridOffset(x, y)`, записывает
`x`, `y` и `gridOffset` в переданный тайл (на месте, C-указатель → ссылка) и
возвращает grid offset. Хелпер `private` (C-`static`).

#### Scenario: Запись тайла

- **WHEN** вызван `setTile(tile, x, y)`
- **THEN** `tile.x = x`, `tile.y = y`, `tile.gridOffset = mapGridOffset(x, y)`
  (при существующей заглушке `mapGridOffset` — 0); возврат — то же значение
  grid offset (`map.c:26–33`)

### Requirement: Сеттеры тайлов карты

Модуль SHALL определить 4 сеттера — порты `map.c:35–53`:
`cityMapSetEntryPoint(x, y)` и `cityMapSetExitPoint(x, y)` — `Unit`, вызов
`setTile` на полях `cityData.map.entryPoint` / `exitPoint`;
`cityMapSetEntryFlag(x, y)` и `cityMapSetExitFlag(x, y)` — возврат grid
offset от `setTile` на полях `cityData.map.entryFlag` / `exitFlag`
(C-заголовки `map.h:12–13,19,25`).

#### Scenario: Сеттеры точек

- **WHEN** вызваны `cityMapSetEntryPoint(x, y)` или `cityMapSetExitPoint(x, y)`
- **THEN** соответствующее поле `cityData.map` записано через `setTile`
  (`x`, `y`, `gridOffset`), возврата нет (`map.c:35–43`)

#### Scenario: Сеттеры флагов

- **WHEN** вызваны `cityMapSetEntryFlag(x, y)` или `cityMapSetExitFlag(x, y)`
- **THEN** соответствующее поле `cityData.map` записано через `setTile`;
  возврат — grid offset (`map.c:45–53`)

### Requirement: Индекс дорожной сети `cityMapRoadNetworkIndex`

Модуль SHALL определить `cityMapRoadNetworkIndex(networkId): Int` — порт
`map.c:55–63`: поиск `networkId` среди `id` всех 10 записей
`cityData.map.largestRoadNetworks`; возврат индекса `0..9` при совпадении,
иначе **11** (C-quirk: sentinel `11`, не `10` — задокументирован в KDoc
заголовка `map.h:27–31`).

#### Scenario: Сеть найдена

- **WHEN** вызвана `cityMapRoadNetworkIndex(networkId)` и запись с таким `id`
  существует
- **THEN** возврат — индекс записи (`0..9`) (`map.c:55–63`)

#### Scenario: Сеть не найдена — sentinel 11

- **WHEN** совпадений нет
- **THEN** возврат 11 (не 10) (`map.c:62`)

### Requirement: Очистка крупнейший дорожных сетей `cityMapClearLargestRoadNetworks`

Модуль SHALL определить `cityMapClearLargestRoadNetworks()` — порт
`map.c:65–71`: сброс `id` и `size` всех 10 записей
`cityData.map.largestRoadNetworks` в 0.

#### Scenario: Сброс всех записей

- **WHEN** вызвана `cityMapClearLargestRoadNetworks()`
- **THEN** у всех 10 записей `id = 0` и `size = 0` (`map.c:65–71`)

### Requirement: Вставка крупнейшей дорожной сети `cityMapAddToLargestRoadNetworks`

Модуль SHALL определить `cityMapAddToLargestRoadNetworks(networkId, size)` —
порт `map.c:73–87`: поиск первого слота `n` (0..9) с `size >
largestRoadNetworks[n].size`; сдвиг записей `m = 9..n+1` вниз (копирование
`id`/`size` из `m-1` в `m`); запись `(networkId, size)` в слот `n`; выход из
цикла. Если `size` не больше размера всех записей — вставки нет (сеть не
попадает в топ-10).

#### Scenario: Вставка со сдвигом

- **WHEN** вызвана `cityMapAddToLargestRoadNetworks(networkId, size)` и
  существует слот `n` с `largestRoadNetworks[n].size < size` (первый такой)
- **THEN** записи `n..9` сдвинуты на одну позицию вниз, в слот `n` записана
  пара `(networkId, size)` (`map.c:76–84`)

#### Scenario: Сеть меньше всех — вставки нет

- **WHEN** `size` не больше размера ни одной из 10 записей
- **THEN** массив не изменён (`map.c:75–86`)

### Requirement: Зависимости модуля

Модуль SHALL опираться на существующие зависимости: глобал `cityData` с
подструктурой `map` (`CityDataMap`: `entryPoint`, `exitPoint`, `entryFlag`,
`exitFlag`, `largestRoadNetworks: Array<RoadNetwork>`), тип `MapTile` и
`mapGridOffset` (существующая заглушка). Новых заглушек зависимостей модуль
не требует.

#### Scenario: Состав зависимостей

- **WHEN** прочитаны файлы-владельцы зависимостей
- **THEN** `cityData.map` (`CityDataMap` с вложенным `RoadNetwork`) —
  `DataPrivate.kt:1408–1438,1758`; `MapTile` — `map/Point.kt:20`;
  `mapGridOffset` — `map/Grid.kt:111` (существующая заглушка, возврат 0);
  ни один внешний файл модуля не изменяется

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления модуля: файла-заголовка
(каким C-модулям соответствует, последствие заглушки `mapGridOffset`) и
каждой функции (C-имя, `@param`/`@return`, нетривиальные детали — в
частности sentinel `11` в `cityMapRoadNetworkIndex` и поведение «не вставил,
если не больше всех» в `cityMapAddToLargestRoadNetworks`).

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Map.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами или результатом — `@param`/`@return`; расхождения с C (если
  допущены) записаны

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/map.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/map.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `map.done`
