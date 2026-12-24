# building-construction-clear Specification

## Purpose
Очистка земли на прямоугольном участке: удаление зданий, акведуков, мостов и uncleared-рельефа с подтверждением фортов и мостов, режимом предпросмотра (`measure_only`) и обновлением тайловых регионов и маршрутизации после очистки.

## Requirements

### Requirement: Очистка земли (публичная функция)

Публичная функция `buildingConstructionClearLand(measureOnly, xStart, yStart, xEnd, yEnd)` SHALL сбросить состояние подтверждений (`fortConfirmed = 0`, `bridgeConfirmed = 0`) и делегировать во внутреннюю очистку `clearLandConfirmed` — напрямую (при `measureOnly` или когда в области нет фортов и мостов) либо через диалог подтверждения (форт приоритетнее моста), сохранив координаты области в `ConfirmState`. Возврат: число очищенных тайлов либо `-1`, если показан диалог.

#### Scenario: Только измерение

- **WHEN** `measureOnly` != 0
- **THEN** возврат `clearLandConfirmed(measureOnly, xStart, yStart, xEnd, yEnd)` без сканирования области и без диалогов

#### Scenario: Форт в области

- **WHEN** в области есть здание типа `FORT` или `FORT_GROUND`
- **THEN** координаты `(xStart, yStart, xEnd, yEnd)` сохранены в `ConfirmState`
- **AND** показан диалог `POPUP_DIALOG_DELETE_FORT` с колбэком `confirmDeleteFort` и 2 кнопками
- **AND** возврат `-1`

#### Scenario: Мост в области

- **WHEN** в области есть мост (`mapIsBridge` != 0) и фортов нет
- **THEN** координаты области сохранены в `ConfirmState`
- **AND** показан диалог `POPUP_DIALOG_DELETE_BRIDGE` с колбэком `confirmDeleteBridge` и 2 кнопками
- **AND** возврат `-1`

#### Scenario: Подтверждение не требуется

- **WHEN** в области нет ни фортов, ни мостов
- **THEN** возврат `clearLandConfirmed(measureOnly, xStart, yStart, xEnd, yEnd)`

### Requirement: Удаляемое здание

Хелпер `getDeletableBuilding(gridOffset)` SHALL вернуть главное здание клетки (`buildingMain(buildingGet(id))`), если оно удаляемо, иначе `null`.

#### Scenario: Нет здания

- **WHEN** `mapBuildingAt(gridOffset)` == 0
- **THEN** `null`

#### Scenario: неразрешаемый тип

- **WHEN** тип главного здания — `BURNING_RUIN`, `NATIVE_CROPS`, `NATIVE_HUT` или `NATIVE_MEETING`
- **THEN** `null`

#### Scenario: Уже удалено

- **WHEN** `state == DELETED_BY_PLAYER` или `isDeleted` != 0
- **THEN** `null`

#### Scenario: Удаляемое здание

- **WHEN** здание есть, тип разрешаемый и не удалено
- **THEN** главное здание (`buildingMain`)

### Requirement: Внутренняя очистка с подтверждением

Хелпер `clearLandConfirmed(measureOnly, xStart, yStart, xEnd, yEnd)` SHALL восстановить состояние undo, нормализовать область (`mapGridStartEndToArea`), пройти по всем клеткам области и удалить здания, акведуки, мосты и uncleared-рельеф, затем обновить тайловые регионы и маршрутизацию. Возврат: число очищенных элементов (`itemsPlaced`).

#### Scenario: Восстановление undo в начале

- **WHEN** функция вызвана
- **THEN** `gameUndoRestoreBuildingState()` и `gameUndoRestoreMap(0)`

#### Scenario: Измерение с визуальной обратной связью

- **WHEN** `measureOnly` != 0 и `configGet(CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE)` != 0
- **THEN** для каждой клетки: пропуск, если флаг «удалено» выставлен на клетке или на здании клетки (`mapPropertyIsDeleted`)
- **AND** `mapBuildingTilesMarkDeleting(gridOffset)`
- **AND** подсчёт: `TERRAIN_BUILDING` с удаляемым зданием → `itemsPlaced++`; `TERRAIN_ROCK | TERRAIN_ELEVATION` → пропуск; `TERRAIN_WATER` → пропуск (сохраняется баг C3 «мост свободен»); `TERRAIN_AQUEDUCT` или `TERRAIN_NOT_CLEAR` → `itemsPlaced++`

#### Scenario: Удаление здания

- **WHEN** рельеф `TERRAIN_BUILDING` и `getDeletableBuilding` вернул здание
- **THEN** если `houseSize` != 0 и `housePopulation` != 0 и `!measureOnly` — `figureCreateHomeless(b.x, b.y, b.housePopulation)` и `housePopulation = 0`
- **AND** если `state != DELETED_BY_PLAYER` — `itemsPlaced++` и `gameUndoAddBuilding(b)`
- **AND** `state = DELETED_BY_PLAYER`, `isDeleted = 1`
- **AND** обход цепочки `prevPartBuildingId` (до 9 частей: пока `prevPartBuildingId > 0` — `gameUndoAddBuilding` + пометка удалённым)
- **AND** обход цепочки `buildingNext` (до 9 частей: пока `id > 0` — `gameUndoAddBuilding` + пометка удалённым)

#### Scenario: Подтверждение удаления форта

- **WHEN** удаляемое здание — тип `FORT` или `FORT_GROUND` и `!measureOnly`
- **THEN** если `fortConfirmed != 1` — пропуск клетки
- **AND** если `fortConfirmed == 1` — `gameUndoDisable()`

#### Scenario: Акведук

- **WHEN** рельеф `TERRAIN_AQUEDUCT`
- **THEN** `mapTerrainRemove(gridOffset, TERRAIN_CLEARABLE)`, `itemsPlaced++`, `mapAqueductRemove(gridOffset)`

#### Scenario: Мост

- **WHEN** рельеф `TERRAIN_WATER`
- **THEN** если `!measureOnly` и `mapBridgeCountFigures(gridOffset) > 0` — `cityWarningShow(WARNING_PEOPLE_ON_BRIDGE)`
- **AND** иначе если `bridgeConfirmed == 1` — `mapBridgeRemove(gridOffset, measureOnly)` и `itemsPlaced++`

#### Scenario: Uncleared-рельеф

- **WHEN** рельеф `TERRAIN_NOT_CLEAR`
- **THEN** если также `TERRAIN_ROAD` — `mapPropertyClearPlazaOrEarthquake(gridOffset)`
- **AND** `mapTerrainRemove(gridOffset, TERRAIN_CLEARABLE)`, `itemsPlaced++`

#### Scenario: Обновление тайловых регионов

- **WHEN** `!measureOnly` или `!visualFeedbackOnDelete`
- **THEN** радиус = `max(xMax - xMin, yMax - yMin) + 3`
- **AND** обновление регионов: `emptyLand`, `meadow`, `rubble` (`xMin..xMax`, `yMin..yMax`), все сады, дороги (радиус), все площади, стены (радиус), акведуки (расширенная область `±3`)

#### Scenario: Обновление маршрутизации

- **WHEN** `!measureOnly`
- **THEN** `mapRoutingUpdateLand()`, `mapRoutingUpdateWalls()`, `mapRoutingUpdateWater()`, `windowInvalidate()`

### Requirement: Диалоги подтверждения

Колбэки `confirmDeleteFort(accepted)` и `confirmDeleteBridge(accepted)` SHALL установить соответствующий флаг подтверждения (`1` при принятии, `-1` иначе) и повторить внутреннюю очистку `clearLandConfirmed(0, ...)` с координатами из `ConfirmState`.

#### Scenario: Форт — принят или отклонён

- **WHEN** `confirmDeleteFort(accepted)` вызван
- **THEN** `fortConfirmed = 1` при `accepted == 1`, иначе `fortConfirmed = -1`
- **AND** `clearLandConfirmed(0, ConfirmState.xStart, ConfirmState.yStart, ConfirmState.xEnd, ConfirmState.yEnd)`

#### Scenario: Мост — принят или отклонён

- **WHEN** `confirmDeleteBridge(accepted)` вызван
- **THEN** `bridgeConfirmed = 1` при `accepted == 1`, иначе `bridgeConfirmed = -1`
- **AND** `clearLandConfirmed(0, ConfirmState.xStart, ConfirmState.yStart, ConfirmState.xEnd, ConfirmState.yEnd)`

### Requirement: Один Kotlin-файл и документация

Содержимое `construction_clear.c` и `construction_clear.h` SHALL быть перенесено в один Kotlin-файл `src/main/kotlin/com/bsl90/exp/julius/building/ConstructionClear.kt` (пакет `com.bsl90.exp.julius.building`): публичная функция и 4 статических хелпера в порядке C-оригинала (хелперы — `private`), статическая структура `confirm` — `private object ConfirmState`, хорошая KDoc-документация каждой функции, класса и переменной.

#### Scenario: Структура файла

- **WHEN** файл создан
- **THEN** порядок объявлений: `ConfirmState`, `getDeletableBuilding`, `clearLandConfirmed`, `confirmDeleteFort`, `confirmDeleteBridge`, `buildingConstructionClearLand`
- **AND** каждая функция и переменная имеет KDoc; `private` у хелперов и `ConfirmState`

### Requirement: Компиляция как критерий приёмки

Конвертация SHALL считаться завершённой, когда `mvn compile` завершается с кодом 0. Тесты на данном этапе не пишутся.

#### Scenario: Успешная компиляция

- **WHEN** `mvn compile` выполнен в корне проекта
- **THEN** exit code 0, `ConstructionClear.kt` скомпилирован без ошибок

### Requirement: Маркер обработанного файла

После успешной конвертации SHALL быть создан пустой файл-маркер `original/src/building/construction_clear.done` рядом с C-исходником. Оригинальный C-код MAY оставаться неизменённым, кроме добавления маркера. Если маркер уже существует до начала работы, задача SHALL прерваться с сообщением.

#### Scenario: Маркер создан

- **WHEN** конвертация завершена и компиляция успешна
- **THEN** `original/src/building/construction_clear.done` существует и пуст

#### Scenario: Маркер уже существует

- **WHEN** перед началом работы `original/src/building/construction_clear.done` уже существует
- **THEN** задача прерывается с сообщением, файлы не изменяются