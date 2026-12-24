# building-construction-routed Specification

## Purpose
Размещение дороги, стены и акведука вдоль рассчитанного маршрута: обратная маршрутизация от конца к началу по убыванию расстояний, выставление рельефа по типу размещаемого элемента, проверки запрещённого рельефа на концах, расчёт стоимости акведука, режим предпросмотра (`measure_only`) и размещение акведука для водохранилища.

## Requirements

### Requirement: Размещение дороги (публичная функция)

Публичная функция `buildingConstructionPlaceRoad(measureOnly, xStart, yStart, xEnd, yEnd)` SHALL восстановить состояние undo карты (`gameUndoRestoreMap(0)`), проверить запрещённый рельеф на обоих концах маршрута, рассчитать маршрутизацию дороги (`mapRoutingCalculateDistancesForBuilding(ROAD, xStart, yStart)`) и разместить дорогу через `placeRoutedBuilding`. Возврат: число размещённых тайлов; при неудаче хелпера — частично накопленное значение.

#### Scenario: Запрещённый рельеф на конце маршрута

- **WHEN** `mapTerrainIs` для `mapGridOffset(xStart, yStart)` или `mapGridOffset(xEnd, yEnd)` возвращает ненулевое значение по маске `TERRAIN_TREE | TERRAIN_ROCK | TERRAIN_WATER | TERRAIN_SHRUB | TERRAIN_GARDEN | TERRAIN_ELEVATION | TERRAIN_RUBBLE | TERRAIN_BUILDING | TERRAIN_WALL`
- **THEN** возврат `0` без расчёта маршрутизации и размещения

#### Scenario: Расчёт маршрутизации не удался

- **WHEN** рельеф концов допустим и `mapRoutingCalculateDistancesForBuilding(ROAD, xStart, yStart)` возвращает 0
- **THEN** возврат `0` (хелпер не вызывается — короткое замыкание `&&`)

#### Scenario: Размещение успешно, только измерение

- **WHEN** расчёт удался, `placeRoutedBuilding` вернул успех и `measureOnly` != 0
- **THEN** возврат числа размещённых тайлов без обновления маршрутизации и инвалидации окна

#### Scenario: Размещение успешно, применение

- **WHEN** расчёт удался, `placeRoutedBuilding` вернул успех и `measureOnly` == 0
- **THEN** `mapRoutingUpdateLand()` и `windowInvalidate()`
- **AND** возврат числа размещённых тайлов

#### Scenario: Размещение не удалось

- **WHEN** расчёт удался, но `placeRoutedBuilding` вернул неудачу
- **THEN** обновление маршрутизации пропускается
- **AND** возврат частично накопленного `itemsPlaced` (значение, накопленное хелпером до неудачи)

### Requirement: Размещение стены (публичная функция)

Публичная функция `buildingConstructionPlaceWall(measureOnly, xStart, yStart, xEnd, yEnd)` SHALL восстановить состояние undo карты (`gameUndoRestoreMap(0)`), проверить запрещённый рельеф на обоих концах маршрута и разместить стену через `placeRoutedBuilding(WALL)` — без расчёта маршрутизации (расстояния стен предварительно рассчитаны `building_construction_start`). При успехе и `!measureOnly` — обновление land/walls-маршрутизации и инвалидация окна.

#### Scenario: Запрещённый рельеф на конце маршрута

- **WHEN** `mapTerrainIs` для `mapGridOffset(xStart, yStart)` или `mapGridOffset(xEnd, yEnd)` возвращает ненулевое значение по маске `TERRAIN_TREE | TERRAIN_ROCK | TERRAIN_WATER | TERRAIN_BUILDING | TERRAIN_SHRUB | TERRAIN_ROAD | TERRAIN_GARDEN | TERRAIN_ELEVATION | TERRAIN_RUBBLE | TERRAIN_AQUEDUCT | TERRAIN_ACCESS_RAMP`
- **THEN** возврат `0` без размещения

#### Scenario: Размещение успешно, только измерение

- **WHEN** рельеф концов допустим, `placeRoutedBuilding(WALL)` вернул успех и `measureOnly` != 0
- **THEN** возврат числа размещённых тайлов без обновления маршрутизации и инвалидации окна

#### Scenario: Размещение успешно, применение

- **WHEN** рельеф концов допустим, `placeRoutedBuilding(WALL)` вернул успех и `measureOnly` == 0
- **THEN** `mapRoutingUpdateLand()`, `mapRoutingUpdateWalls()` и `windowInvalidate()`
- **AND** возврат числа размещённых тайлов

#### Scenario: Размещение не удалось

- **WHEN** рельеф концов допустим, но `placeRoutedBuilding(WALL)` вернул неудачу
- **THEN** обновление маршрутизации пропускается
- **AND** возврат частично накопленного `itemsPlaced`

### Requirement: Размещение акведука (публичная функция)

Публичная функция `buildingConstructionPlaceAqueduct(xStart, yStart, xEnd, yEnd)` SHALL взять стоимость элемента из модели (`ModelRegistry.modelGetBuilding(BuildingType.AQUEDUCT).cost`), проверить оба конца маршрута на блокировку (площадь/землетрясение на дороге либо `TERRAIN_NOT_CLEAR`), рассчитать маршрутизацию акведука и разместить его через `placeRoutedBuilding(AQUEDUCT)`. Возврат: `PlaceAqueductResult(success, cost)`, где `cost` = стоимость элемента × число размещённых элементов.

#### Scenario: Конец заблокирован

- **WHEN** на `mapGridOffset(xStart, yStart)` или `mapGridOffset(xEnd, yEnd)` рельеф `TERRAIN_ROAD` с `mapPropertyIsPlazaOrEarthquake` != 0, либо рельеф `TERRAIN_NOT_CLEAR`
- **THEN** `PlaceAqueductResult(0, 0)` без расчёта маршрутизации и размещения

#### Scenario: Расчёт маршрутизации не удался

- **WHEN** оба конца не заблокированы и `mapRoutingCalculateDistancesForBuilding(AQUEDUCT, xStart, yStart)` возвращает 0
- **THEN** `PlaceAqueductResult(0, 0)`

#### Scenario: Размещение выполнено

- **WHEN** концы не заблокированы и расчёт удался
- **THEN** `placeRoutedBuilding(AQUEDUCT, ...)` вызван (его возврат игнорируется — как в C)
- **AND** `PlaceAqueductResult(1, itemCost * numItems)`, где `itemCost` — стоимость акведука из модели, `numItems` — число размещённых элементов

### Requirement: Размещение акведука для водохранилища (публичная функция)

Публичная функция `buildingConstructionPlaceAqueductForReservoir(measureOnly, xStart, yStart, xEnd, yEnd)` SHALL выбрать тип размещения (`measureOnly` != 0 → `AQUEDUCT_WITHOUT_GRAPHIC`, иначе → `AQUEDUCT`), делегировать в `placeRoutedBuilding` и вернуть `PlaceRoutedBuildingResult`. Без восстановления undo и без проверок рельефа — тонкая обёртка над хелпером.

#### Scenario: Только измерение

- **WHEN** `measureOnly` != 0
- **THEN** `placeRoutedBuilding` вызван с типом `AQUEDUCT_WITHOUT_GRAPHIC` (элементы считаются, графика не выставляется)

#### Scenario: Применение

- **WHEN** `measureOnly` == 0
- **THEN** `placeRoutedBuilding` вызван с типом `AQUEDUCT`

### Requirement: Обратная маршрутизация (внутренний хелпер)

Хелпер `placeRoutedBuilding(xStart, yStart, xEnd, yEnd, type)` SHALL разместить элементы типа `type`, идя от конца маршрута к началу по убыванию расстояний маршрутизации: цикл с guard-счётчиком (не более 400 итераций), размещение элемента по типу на каждой итерации, движение к первой из 4 соседних клеток с меньшей дистанцией; при достижении начала — успех. Возврат: `PlaceRoutedBuildingResult(success, items)`.

#### Scenario: Превышен guard-счётчик

- **WHEN** итераций цикла стало 400
- **THEN** `PlaceRoutedBuildingResult(0, items)` — неудача с частично накопленным числом элементов

#### Scenario: Расстояние не рассчитано

- **WHEN** `mapRoutingDistance(gridOffset)` возвращает значение <= 0
- **THEN** `PlaceRoutedBuildingResult(0, items)` — неудача без размещения элемента на этой итерации

#### Scenario: Пункт назначения достигнут

- **WHEN** `calcGeneralDirection(xEnd, yEnd, xStart, yStart)` вернул `DIR_8_NONE`
- **THEN** `PlaceRoutedBuildingResult(1, items)` — успех

#### Scenario: Шаг на более близкую клетку

- **WHEN** направление вычислено и среди 4 индексов `DIRECTION_INDICES[direction]` есть индекс с `0 < newDist < distance`
- **THEN** выбран первый такой индекс; `gridOffset` сдвинут на `mapGridDirectionDelta(index)`; `xEnd`/`yEnd` пересчитаны через `mapGridOffsetToX`/`mapGridOffsetToY`; цикл продолжен

#### Scenario: Более близкой клетки нет

- **WHEN** направление вычислено и ни один из 4 индексов не дал `0 < newDist < distance`
- **THEN** `PlaceRoutedBuildingResult(0, items)` — неудача

#### Scenario: Размещение элемента по типу

- **WHEN** тело цикла выполнило размещение
- **THEN** `ROAD` — `items += mapTilesSetRoad(xEnd, yEnd)`; `WALL` — `items += mapTilesSetWall(xEnd, yEnd)`; `AQUEDUCT` — `items += mapBuildingTilesAddAqueduct(xEnd, yEnd)`; `AQUEDUCT_WITHOUT_GRAPHIC` — `items += 1`

### Requirement: Один Kotlin-файл и документация

Содержимое `construction_routed.c` и `construction_routed.h` SHALL быть перенесено в один Kotlin-файл `src/main/kotlin/com/bsl90/exp/julius/building/ConstructionRouted.kt`: 4 публичные функции и статический хелпер `placeRoutedBuilding` (`private`) в порядке C-оригинала, таблица `direction_indices` — `private val DIRECTION_INDICES`, результаты с выходными параметрами — data classes, хорошая KDoc-документация каждой функции, класса и переменной.

#### Scenario: Структура файла

- **WHEN** файл создан
- **THEN** порядок объявлений: `PlaceRoutedBuildingResult`, `PlaceAqueductResult`, `DIRECTION_INDICES`, `placeRoutedBuilding`, `buildingConstructionPlaceRoad`, `buildingConstructionPlaceWall`, `buildingConstructionPlaceAqueduct`, `buildingConstructionPlaceAqueductForReservoir`
- **AND** каждая функция и переменная имеет KDoc; `private` у хелпера и `DIRECTION_INDICES`

### Requirement: Компиляция как критерий приёмки

Конвертация SHALL считаться завершённой, когда `mvn compile` завершается с кодом 0. Тесты на данном этапе не пишутся.

#### Scenario: Успешная компиляция

- **WHEN** `mvn compile` выполнен в корне проекта
- **THEN** exit code 0, `ConstructionRouted.kt` скомпилирован без ошибок

### Requirement: Маркер обработанного файла

После успешной конвертации SHALL быть создан пустой файл-маркер `original/src/building/construction_routed.done` рядом с C-исходником. Оригинальный C-код MAY оставаться неизменённым, кроме добавления маркера. Если маркер уже существует до начала работы, задача SHALL прерваться с сообщением.

#### Scenario: Маркер создан

- **WHEN** конвертация завершена и компиляция успешна
- **THEN** `original/src/building/construction_routed.done` существует и пуст

#### Scenario: Маркер уже существует

- **WHEN** перед началом работы `original/src/building/construction_routed.done` уже существует
- **THEN** задача прерывается с сообщением, файлы не изменяются