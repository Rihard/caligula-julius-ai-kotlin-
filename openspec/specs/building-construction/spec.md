# building-construction Specification

## Purpose

Размещение зданий — состояние и жизненный цикл инструмента строительства: выбор типа (и подтипа для меню храмов), расчёт превью стоимости и разметка «строящегося» по каждому типу здания, размещение домов/площадей/садов/резервуаров с акведуками, проверки (близость врагов, требуемый рельеф, деньги, мрамор) и финальное размещение с проведением по казне и стеку отмены.

## Requirements

### Requirement: Состояние строительства

Модуль SHALL владеть файловым состоянием текущего строительства: тип, подтип, флаг `inProgress`, начало и конец (`MapTile`: `x`, `y`, `gridOffset`), превью стоимости, требуемый рельеф (`meadow`, `rock`, `tree`, `water`, `wall`), ориентация дорог, время последнего обновления ориентации, флаг отрисовки «строящегося», сохранённые смещения вида, а также отдельную файловую переменную `lastItemsCleared` (число расчищенных клеток последнего предпросмотра расчистки).

#### Scenario: Состояние после инициализации

- **WHEN** модуль загружен и `buildingConstructionSetType` ещё не вызывалась
- **THEN** тип и подтип равны `NONE`, `inProgress` = 0, начало и конец — `(0, 0, 0)`, превью стоимости = 0, все поля требуемого рельефа = 0, ориентация дорог = 0, флаг отрисовки «строящегося» = 0

### Requirement: Установка типа

Публичная функция `buildingConstructionSetType(type)` SHALL сбросить подтип (`NONE`), `inProgress`, начало/конец и превью стоимости; при `type != NONE` — дополнительно сбросить требуемый рельеф и ориентацию дорог, зафиксировать время последнего обновления ориентации и обнулить `gridOffset` начала, затем по типу установить требуемый рельеф, ориентацию дорог или подтип (таблица — в сценариях).

#### Scenario: Таблица типов

- **WHEN** `buildingConstructionSetType` вызвана для типа из таблицы
- **THEN** требуемый рельеф: фермы (`WHEAT_FARM`, `VEGETABLE_FARM`, `FRUIT_FARM`, `OLIVE_FARM`, `VINES_FARM`, `PIG_FARM`) → `meadow`; `MARBLE_QUARRY`, `IRON_MINE` → `rock`; `TIMBER_YARD` → `tree`; `CLAY_PIT` → `water`; `TOWER` → `wall`
- **AND** ориентация дорог = 1 для `GATEHOUSE`, `TRIUMPHAL_ARCH`; подтип `SMALL_TEMPLE_CERES` для `MENU_SMALL_TEMPLES`, `LARGE_TEMPLE_CERES` для `MENU_LARGE_TEMPLES`

#### Scenario: Ферма требует луг

- **WHEN** `buildingConstructionSetType(WHEAT_FARM)` вызвана
- **THEN** требуемый рельеф сброшен и `meadow` = 1, остальные поля = 0, подтип = `NONE`, `inProgress` = 0

#### Scenario: Ворота включают ориентацию дорог

- **WHEN** `buildingConstructionSetType(GATEHOUSE)` вызвана
- **THEN** ориентация дорог = 1 и зафиксировано время последнего обновления

#### Scenario: Меню малых храмов задаёт подтип

- **WHEN** `buildingConstructionSetType(MENU_SMALL_TEMPLES)` вызвана
- **THEN** подтип = `SMALL_TEMPLE_CERES`

#### Scenario: NONE не настраивает рельеф

- **WHEN** `buildingConstructionSetType(NONE)` вызвана
- **THEN** сброшены подтип, `inProgress`, начало/конец и превью стоимости, но блок настройки требуемого рельефа/ориентации пропущен

### Requirement: Очистка типа

Публичная функция `buildingConstructionClearType()` SHALL обнулить превью стоимости, подтип и тип (оба → `NONE`).

#### Scenario: Очистка

- **WHEN** `buildingConstructionClearType()` вызвана после установки типа
- **THEN** тип = `NONE`, подтип = `NONE`, превью стоимости = 0

### Requirement: Геттеры типа и стоимости

`buildingConstructionType()` SHALL возвращать подтип, если он отличен от `NONE`, иначе тип. `buildingConstructionCost()` SHALL возвращать превью стоимости.

#### Scenario: Подтип перекрывает тип

- **WHEN** тип = `MENU_SMALL_TEMPLES`, подтип = `SMALL_TEMPLE_CERES` и вызван `buildingConstructionType()`
- **THEN** возвращён `SMALL_TEMPLE_CERES`

#### Scenario: Без подтипа

- **WHEN** подтип = `NONE` и вызван `buildingConstructionType()`
- **THEN** возвращён тип

### Requirement: Размер строительства

Публичная функция `buildingConstructionSize()` SHALL вернуть 0 (без размеров), если не выполнен хотя бы один gate: настройка `CONFIG_UI_SHOW_CONSTRUCTION_SIZE` выключена, тип не обновляемый (`isUpdatable` = 0), `inProgress` = 0, либо тип не `CLEAR_LAND` и превью стоимости = 0. Иначе SHALL вернуть размеры `|end.x - start.x| + 1` и `|end.y - start.y| + 1` (абсолютная разница плюс одна клетка).

#### Scenario: Размер виден

- **WHEN** все gate пройдены, начало `(2, 3)`, конец `(5, 6)`
- **THEN** возвращён размер 4 × 4

#### Scenario: Gate по конфигу

- **WHEN** `configGet(CONFIG_UI_SHOW_CONSTRUCTION_SIZE)` = 0
- **THEN** размер не возвращается (0), даже если строительство в процессе

### Requirement: Начало строительства

Публичная функция `buildingConstructionStart(x, y, gridOffset)` SHALL записать `gridOffset` начала, установить начало и конец в `(x, y)` и, если `gameUndoStartBuild(type)` вернул 1, установить `inProgress` = 1 и проверить старт по типу: `ROAD` → расстояния для `ROUTED_BUILDING_ROAD`; `AQUEDUCT`/`DRAGGABLE_RESERVOIR` → `ROUTED_BUILDING_AQUEDUCT`; `WALL` → `ROUTED_BUILDING_WALL`; прочие типы — старт без проверки. При неудачной проверке SHALL вызваться `buildingConstructionCancel()`.

#### Scenario: Дорога без маршрута отменяет старт

- **WHEN** тип = `ROAD`, `gameUndoStartBuild` вернул 1 и `mapRoutingCalculateDistancesForBuilding(ROAD, x, y)` вернул 0
- **THEN** вызван `buildingConstructionCancel()`

#### Scenario: Старт без проверки

- **WHEN** тип = `PLAZA` и `gameUndoStartBuild` вернул 1
- **THEN** `inProgress` = 1, проверка маршрутизации не выполняется

### Requirement: Обновляемость типа

Публичная функция `buildingConstructionIsUpdatable()` SHALL вернуть 1 для типов `CLEAR_LAND`, `ROAD`, `AQUEDUCT`, `DRAGGABLE_RESERVOIR`, `WALL`, `PLAZA`, `GARDENS`, `HOUSE_VACANT_LOT` и 0 для всех прочих.

#### Scenario: Обновляемые и обновляемые только частично

- **WHEN** вызвана для `ROAD` и для `WAREHOUSE`
- **THEN** `ROAD` → 1, `WAREHOUSE` → 0

### Requirement: Отмена строительства

Публичная функция `buildingConstructionCancel()` SHALL очистить флаги «строящееся»/«удаляется» (`mapPropertyClearConstructingAndDeleted`); затем, если `inProgress` и тип обновляемый — восстановить состояние зданий и карту (`gameUndoRestoreBuildingState`, `gameUndoRestoreMap(1)`) и сбросить `inProgress` и превью стоимости; иначе — вызвать `buildingConstructionClearType()`.

#### Scenario: Отмена активного строительства

- **WHEN** `inProgress` = 1, тип обновляемый и вызвана отмена
- **THEN** состояние зданий и карта восстановлены, `inProgress` = 0, превью стоимости = 0, тип сохранён

#### Scenario: Отмена без активного строительства

- **WHEN** `inProgress` = 0 и вызвана отмена
- **THEN** вызван `buildingConstructionClearType()` (тип и подтип → `NONE`)

### Requirement: Обновление — превью стоимости и разметка

Публичная функция `buildingConstructionUpdate(x, y, gridOffset)` SHALL определить тип (подтип, если не `NONE`), обновить конец (при ненулевом `gridOffset`) или взять сохранённый конец, и при пустом типе или нехватке денег (`cityFinanceOutOfMoney`) обнулить превью стоимости и выйти. Иначе — очистить флаги «строящееся»/«удаляется», взять стоимость типа из модели и по типу посчитать превью стоимости и разметку «строящегося» (ветки по типу — в сценариях).

#### Scenario: Ветки расчёта по типу

- **WHEN** обновление прошло gate и тип определён
- **THEN** расчистка — количество с сохранением в `lastItemsCleared`; стена, дорога, площадь, сады, дома — стоимость × количество; мосты — стоимость × длину моста; акведук — стоимость из результата размещения + обновление акведуков; резервуар — стоимость из `placeReservoirAndAqueducts` + обновление акведуков + сброс флага отрисовки; ворота/арка/склад/форты/ипподром — разметка «строящегося»; верфь/причал/док — проверка воды; требуемый рельеф — никогда не размечать; прочие — разметка по размеру из свойств, кроме сената/казарм/распределительного центра при уже существующих

#### Scenario: Расчистка считает клетки

- **WHEN** тип = `CLEAR_LAND` и вызвано обновление
- **THEN** `buildingConstructionClearLand(1, start, x, y)` вызвана, результат сохранён в `lastItemsCleared` и (>= 0) умножен на стоимость

#### Scenario: Нехватка денег

- **WHEN** `cityFinanceOutOfMoney()` вернул 1
- **THEN** превью стоимости = 0, обновление завершено без разметки

#### Scenario: Ворота размечают 2 клетки

- **WHEN** тип = `GATEHOUSE`
- **THEN** `markConstruction(x, y, 2, ~TERRAIN_ROAD, 0)` вызвана

#### Scenario: Форт при 6+ легионах

- **WHEN** тип — форт и `formationGetNumLegionsCached()` >= 6
- **THEN** разметка «строящегося» не выполняется

#### Scenario: Требуемый рельеф не размечается

- **WHEN** тип = `WHEAT_FARM` (требуется `meadow`)
- **THEN** разметка «строящегося» не выполняется (ветка «never mark as constructing»)

### Requirement: Размещение — проверки перед размещением

Публичная функция `buildingConstructionPlace()` SHALL сбросить превью стоимости и `inProgress`, запомнить начало/конец/тип, вызвать `buildingConstructionWarningReset()` и при пустом типе выйти. Далее проверки перед размещением: нехватка денег, мрамор для больших храмов и оракула, враг рядом (`hasNearbyEnemy`) — при срабатывании флаги очищаются (или восстанавливаются по типу) и показывается предупреждение (детали — в сценариях).

#### Scenario: Нехватка денег

- **WHEN** `cityFinanceOutOfMoney()` вернул 1
- **THEN** флаги очищены, показано `WARNING_OUT_OF_MONEY`, размещение прервано

#### Scenario: Большой храм без мрамора

- **WHEN** тип в диапазоне `LARGE_TEMPLE_CERES`..`LARGE_TEMPLE_VENUS` и `cityResourceCount(MARBLE)` < 2
- **THEN** показано `WARNING_MARBLE_NEEDED_LARGE_TEMPLE`, размещение прервано

#### Scenario: Восстановление по типу при враге рядом

- **WHEN** `hasNearbyEnemy` вернул 1 и тип не `CLEAR_LAND`
- **THEN** стена/дорога/акведук → `gameUndoRestoreMap(0)`; площадь/сады → `gameUndoRestoreMap(1)`; мосты → `mapBridgeResetBuildingLength()`; прочие → очистка флагов

#### Scenario: Враг рядом с дорогой

- **WHEN** тип = `ROAD` и `hasNearbyEnemy` вернул 1
- **THEN** `gameUndoRestoreMap(0)`, показано `WARNING_ENEMY_NEARBY`, размещение прервано

### Requirement: Размещение — по типу

Публичная функция `buildingConstructionPlace()` SHALL разместить здание по типу: расчистка, стена/дорога, площадь/сады, мосты, акведук, резервуар, пустой участок или размещение через `buildingConstructionPlaceBuilding` — с умножением стоимости на количество/длину и выходом при неудаче (ветки по типу — в сценариях).

#### Scenario: Ветки размещения по типу

- **WHEN** размещение прошло проверки
- **THEN** `CLEAR_LAND` → расчистка (при результате < 0 — `lastItemsCleared`; стоимость × количество; очистить флаги); `WALL`/`ROAD` → стоимость × количество размещённых; `PLAZA`/`GARDENS` → стоимость × количество (сады — плюс land-маршрутизация); `LOW_BRIDGE`/`SHIP_BRIDGE` → `mapBridgeAdd(xEnd, yEnd, 0/1)`, длина <= 1 → `WARNING_SHORE_NEEDED` и выход, иначе стоимость × длина; `AQUEDUCT` → размещение (при неудаче `WARNING_CLEAR_LAND_NEEDED` и выход), стоимость из результата, обновление акведуков и land-маршрутизации; `DRAGGABLE_RESERVOIR` → `placeReservoirAndAqueducts(0, ...)` (при неудаче — флаги + `WARNING_CLEAR_LAND_NEEDED` и выход), резервуары по флагам начала/конца (здание + тайлы + `mapAqueductSet`), проверка воды, стоимость из `info`, обновление акведуков и land-маршрутизации; `HOUSE_VACANT_LOT` → стоимость × количество домов; прочие → `buildingConstructionPlaceBuilding(type, xEnd, yEnd)`, при 0 — выход

#### Scenario: Расчистка с диалогом подтверждения

- **WHEN** тип = `CLEAR_LAND` и `buildingConstructionClearLand(0, ...)` вернул < 0
- **THEN** использовано `lastItemsCleared` (баг оригинала: стоимость вычитается даже при ответе «нет» — задокументировать в KDoc)

#### Scenario: Мост без берега

- **WHEN** тип = `LOW_BRIDGE` и `mapBridgeAdd` вернул длину <= 1
- **THEN** показано `WARNING_SHORE_NEEDED`, размещение прервано

#### Scenario: Резервуар в конце без воды вокруг начала

- **WHEN** тип = `DRAGGABLE_RESERVOIR`, резервуар у конца размещён и воды в области 5×5 вокруг `(xStart - 2, yStart - 2)` нет, а флаг начала = `NO`
- **THEN** вызван `buildingConstructionWarningCheckReservoir(RESERVOIR)`

### Requirement: Размещение — постобработка

Публичная функция `buildingConstructionPlace()` SHALL после размещения: снять 2 мрамора при больших храмах и `ORACLE` (`buildingWarehousesRemoveResource(MARBLE, 2)`); продвинуть подтип меню храмов (со сбросом после последнего); вызвать `formationMoveHerdsAway(xEnd, yEnd)` и `cityFinanceProcessConstruction(placementCost)`; при типе не `TRIUMPHAL_ARCH` — `gameUndoFinishBuild(placementCost)`.

#### Scenario: Цикл подтипа малых храмов

- **WHEN** тип = `MENU_SMALL_TEMPLES`, подтип = `SMALL_TEMPLE_VENUS` и размещение завершено
- **THEN** подтип сброшен на `SMALL_TEMPLE_CERES`

#### Scenario: Триумфальная арка без записи отмены

- **WHEN** тип = `TRIUMPHAL_ARCH` и размещение завершено
- **THEN** `gameUndoFinishBuild` не вызвана (арка размечена в `placeBuilding`, а не в стеке отмены)

### Requirement: Проверка требуемого рельефа

Публичная функция `buildingConstructionCanPlaceOnTerrain(x, y)` SHALL проверить требуемый рельеф (первое установленное поле) и вернуть `CanPlaceOnTerrainResult`: при успехе `canPlace` = 1, при провале — 0 и идентификатор предупреждения (таблица проверок — в сценариях).

#### Scenario: Таблица проверок рельефа

- **WHEN** установлено поле требуемого рельефа
- **THEN** `meadow` → плитка `TERRAIN_MEADOW` в радиусе 3 (иначе `WARNING_MEADOW_NEEDED`); `rock` → `TERRAIN_ROCK` в радиусе 2 (иначе `WARNING_ROCK_NEEDED`); `tree` → `TERRAIN_SHRUB | TERRAIN_TREE` в радиусе 2 (иначе `WARNING_TREE_NEEDED`); `water` → `TERRAIN_WATER` в радиусе 2, count 3 (иначе `WARNING_WATER_NEEDED`); `wall` → все плитки в радиусе 2 — `TERRAIN_WALL` (иначе `WARNING_WALL_NEEDED`)

#### Scenario: Ферма без луга

- **WHEN** `meadow` = 1 и `mapTerrainExistsTileInRadiusWithType(x, y, 3, 1, TERRAIN_MEADOW)` вернул 0
- **THEN** результат `CanPlaceOnTerrainResult(0, WARNING_MEADOW_NEEDED)`

#### Scenario: Башня без стены

- **WHEN** `wall` = 1 и `mapTerrainAllTilesInRadiusAre(x, y, 2, 0, TERRAIN_WALL)` вернул 0
- **THEN** результат `CanPlaceOnTerrainResult(0, WARNING_WALL_NEEDED)`

#### Scenario: Рельеф не требуется

- **WHEN** все поля требуемого рельефа = 0
- **THEN** результат `CanPlaceOnTerrainResult(1, 0)`

### Requirement: Ориентация дорог

Публичная функция `buildingConstructionUpdateRoadOrientation()` SHALL при ориентации дорог > 0 и разнице времени с последнего обновления > 1500 мс обновить время и переключить ориентацию (1 → 2, иначе → 1). `buildingConstructionRoadOrientation()` SHALL возвращать текущую ориентацию.

#### Scenario: Переключение через 1500 мс

- **WHEN** ориентация = 1, прошло > 1500 мс и вызвано обновление
- **THEN** ориентация = 2, время обновлено

#### Scenario: Раньше порога

- **WHEN** прошло <= 1500 мс
- **THEN** ориентация не изменена

### Requirement: Позиция вида и смещение начала

`buildingConstructionRecordViewPosition(viewX, viewY, gridOffset)` SHALL сохранить `viewX`/`viewY` только если `gridOffset` совпадает с `gridOffset` начала. `buildingConstructionGetViewPosition()` SHALL вернуть сохранённые смещения. `buildingConstructionGetStartGridOffset()` SHALL вернуть `gridOffset` начала.

#### Scenario: Запись только для клетки начала

- **WHEN** запись вызвана с `gridOffset`, отличным от `gridOffset` начала
- **THEN** сохранённые смещения не изменены

### Requirement: Отрисовка «строящегося»

Хелпер `markConstruction(x, y, size, terrain, absoluteXY)` SHALL установить флаг отрисовки «строящегося», если `mapBuildingTilesMarkConstruction` вернул 1. `buildingConstructionResetDrawAsConstructing()` SHALL сбросить флаг; `buildingConstructionDrawAsConstructing()` SHALL возвращать его.

#### Scenario: Разметка включает флаг

- **WHEN** `markConstruction` вызвана и `mapBuildingTilesMarkConstruction` вернул 1
- **THEN** флаг отрисовки «строящегося» = 1

### Requirement: Размещение домов

Хелпер `placeHouses(measureOnly, xStart, yStart, xEnd, yEnd)` SHALL восстановить состояние зданий (`gameUndoRestoreBuildingState`) и пройти по области: для каждой клетки без `TERRAIN_NOT_CLEAR` — в режиме измерения пометить «строящееся» и посчитать, иначе создать `HOUSE_VACANT_LOT`, добавить в стек отмены, при `id > 0` посчитать, добавить тайлы и проверить дорогу в радиусе 1. После цикла — проверка продовольствия и предупреждение о дороге (детали — в сценариях).

#### Scenario: Дом без дороги рядом

- **WHEN** размещение (не измерение) и в радиусе 1 от клетки нет `TERRAIN_ROAD`
- **THEN** после цикла показано `WARNING_HOUSE_TOO_FAR_FROM_ROAD`

#### Scenario: Режим измерения

- **WHEN** `measureOnly` = 1
- **THEN** клетки помечены «строящееся» через `mapPropertyMarkConstructing`, здания не создаются, предупреждения не показываются

#### Scenario: Постобработка размещения домов

- **WHEN** цикл по клеткам завершён (не только измерение)
- **THEN** `buildingConstructionWarningCheckFoodStocks(HOUSE_VACANT_LOT)`, при флаге — `WARNING_HOUSE_TOO_FAR_FROM_ROAD`, обновление land-маршрутизации (`mapRoutingUpdateLand`) и инвалидация окна (`windowInvalidate`)

### Requirement: Размещение площади

Хелпер `placePlaza(xStart, yStart, xEnd, yEnd)` SHALL восстановить карту (`gameUndoRestoreMap(1)`) и для каждой клетки области с `TERRAIN_ROAD` и без `TERRAIN_WATER | TERRAIN_BUILDING | TERRAIN_AQUEDUCT`: посчитать (если клетка ещё не площадь/землетрясение), сбросить изображение, пометить площадь, установить размер multi-tile = 1 и пометить отрисовку тайла. В конце — `mapTilesUpdateAllPlazas()`.

#### Scenario: Дорога становится площадью

- **WHEN** клетка области — дорога без воды/зданий/акведука
- **THEN** клетка помечена как площадь и посчитана

### Requirement: Размещение садов

Хелпер `placeGarden(xStart, yStart, xEnd, yEnd)` SHALL восстановить карту (`gameUndoRestoreMap(1)`) и для каждой клетки области без `TERRAIN_NOT_CLEAR` посчитать и добавить `TERRAIN_GARDEN`. В конце — `mapTilesUpdateAllGardens()`.

#### Scenario: Сад на расчищенной клетке

- **WHEN** клетка области не `TERRAIN_NOT_CLEAR`
- **THEN** добавлен рельеф `TERRAIN_GARDEN` и клетка посчитана

### Requirement: Размещение резервуаров и акведуков

Хелпер `placeReservoirAndAqueducts(measureOnly, xStart, yStart, xEnd, yEnd, info)` SHALL сбросить `info`, восстановить карту (`gameUndoRestoreMap(0)`), вычислить расстояние (`calcMaximumDistance`; в режиме измерения без активного строительства — 0), определить состояние резервуаров у концов (`EXISTS`/`YES`/`BLOCKED`) и с ранними выходами разместить акведук между свободными концами, накопив стоимость (полная логика — в сценариях).

#### Scenario: Состояния концов и ранние выходы

- **WHEN** хелпер выполнена
- **THEN** состояние резервуаров у начала (только при расстоянии > 0) и у конца: `EXISTS` (резервуар есть), `YES` (3 клетки свободны), `BLOCKED` (иначе); при `BLOCKED` на любом конце — 0; при обоих `YES` и расстоянии < 3 — 0; при нулевом расстоянии — стоимость резервуара у конца (если `YES`) и 1

#### Scenario: Размещение акведука между концами

- **WHEN** ранние выходы не сработали
- **THEN** расчёт расстояний акведука (при неудаче — 0), блокировка и разметка концов (флаги != `NO`), перебор 4 × 4 направлений начала/конца через `buildingConstructionPlaceAqueductForReservoir(1, ...)` с выбором минимальной ненулевой дистанции (нет — 0), размещение выбранного акведука (`0, ...`), накопление стоимости (резервуары `YES` + элементы × стоимость акведука) и 1

#### Scenario: Оба конца заблокированы

- **WHEN** состояние резервуара у начала или конца = `BLOCKED`
- **THEN** хелпер вернул 0

#### Scenario: Короткое расстояние между свободными концами

- **WHEN** оба конца = `YES` и расстояние < 3
- **THEN** хелпер вернул 0 (акведук не нужен)

#### Scenario: Стоимость с резервуарами и акведуком

- **WHEN** выбранное размещение прошло и оба флага = `YES`, элементов акведука `aq`
- **THEN** стоимость = 2 × стоимость резервуара + `aq` × стоимость акведука

### Requirement: Враг рядом

Хелпер `hasNearbyEnemy(xStart, yStart, xEnd, yEnd)` SHALL пройти фигуры `1 until MAX_FIGURES`, пропуская неживые (`state != FIGURE_STATE_ALIVE`) и невражеские (`figureIsEnemy` = 0), и вернуть 1, если живая вражеская фигура в пределах 12 клеток по обеим осям от начала или от конца; иначе 0.

#### Scenario: Враг у конца маршрута

- **WHEN** живая вражеская фигура в пределах 12 клеток от `(xEnd, yEnd)`, но не от начала
- **THEN** хелпер вернул 1

#### Scenario: Только свои фигуры

- **WHEN** все живые фигуры в пределах 12 клеток не вражеские
- **THEN** хелпер вернул 0

### Requirement: Один Kotlin-файл и документация

Содержимое `construction.c` и `construction.h` SHALL быть перенесено в один Kotlin-файл `src/main/kotlin/com/bsl90/exp/julius/building/Construction.kt` (пакет `com.bsl90.exp.julius.building`): 20 публичных функций и 6 статических хелперов (`private`) в порядке C-оригинала, `private object ConstructionData` для статического состояния, `private var lastItemsCleared`, локальные типы и константы `PLACE_RESERVOIR_*`, KDoc каждой функции, класса и переменной.

#### Scenario: Структура файла

- **WHEN** файл переписан
- **THEN** порядок объявлений повторяет C-файл: константы, типы, `ConstructionData`, `lastItemsCleared`, хелперы (`markConstruction`, `placeHouses`, `placePlaza`, `placeGarden`, `placeReservoirAndAqueducts`, `hasNearbyEnemy`), публичные функции в порядке `setCost`, `setType`, `clearType`, `type`, `cost`, `size`, `inProgress`, `start`, `isUpdatable`, `cancel`, `update`, `place`, `canPlaceOnTerrain`, `updateRoadOrientation`, `roadOrientation`, `recordViewPosition`, `getViewPosition`, `getStartGridOffset`, `resetDrawAsConstructing`, `drawAsConstructing`
- **AND** каждая функция и переменная имеет KDoc; `private` у хелперов и состояния

### Requirement: Компиляция как критерий приёмки

Конвертация SHALL считаться завершённой, когда `mvn compile` завершается с кодом 0. Тесты на данном этапе не пишутся.

#### Scenario: Успешная компиляция

- **WHEN** `mvn compile` выполнен в корне проекта
- **THEN** exit code 0, `Construction.kt` и все расширенные/новые файлы-заглушки скомпилированы без ошибок

### Requirement: Маркер обработанного файла

После успешной конвертации SHALL быть создан пустой файл-маркер `original/src/building/construction.done` рядом с C-исходником. Оригинальный C-код MAY оставаться неизменённым, кроме добавления маркера. Если маркер уже существует до начала работы, задача SHALL прерваться с сообщением.

#### Scenario: Маркер создан

- **WHEN** конвертация завершена и компиляция успешна
- **THEN** `original/src/building/construction.done` существует и пуст

#### Scenario: Маркер уже существует

- **WHEN** перед началом работы `original/src/building/construction.done` уже существует
- **THEN** задача прерывается с сообщением, файлы не изменяются