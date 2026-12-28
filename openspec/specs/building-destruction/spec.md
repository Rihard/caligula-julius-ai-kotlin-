# building-destruction Specification

## Purpose

Разрушение зданий — уничтожение здания обвалом, пожаром, чумой и бунтовщиками; превращение здания в горящую руину (снятие населения дома, ветка водных зданий, многоклеточные руины 2×2–5×5); уничтожение связанных частей составного здания; разрушение первого здания заданного типа и последнего размещённого здания; эскалация урона врагом и разрушение здания врагом (часовые башни, стены, акведуки, маршруты).

## Requirements

### Requirement: Разрушение обвалом

`buildingDestroyByCollapse(b)` SHALL пометить здание как обломки (`state = RUBBLE`), перекрить его тайлы руиной (`mapBuildingTilesSetRubble(b.id, b.x, b.y, b.size)`), создать облако взрыва (`figureCreateExplosionCloud(b.x, b.y, b.size)`) и уничтожить связанные части в режиме обломков (`destroyLinkedParts(b, onFire = 0)`).

#### Scenario: Одно клеточное здание

- **WHEN** вызван `buildingDestroyByCollapse` для здания размером 1×1 без связанных частей
- **THEN** `state` здания равен `RUBBLE`, тайлы перекрыты руиной, создано облако взрыва, связанных частей нет

#### Scenario: Связанные части в режиме обломков

- **WHEN** у здания есть связанные части (цепочка `prevPartBuildingId`/`buildingNext`)
- **THEN** каждая часть получает тайлы руины (`mapBuildingTilesSetRubble`) и `state = RUBBLE` — без превращения в горящую руину

### Requirement: Разрушение пожаром

`buildingDestroyByFire(b)` SHALL превратить здание в горящую руину (`destroyOnFire(b, plagued = 0)`) и уничтожить связанные части в режиме огня (`destroyLinkedParts(b, onFire = 1)`).

#### Scenario: Основное здание и его части

- **WHEN** вызван `buildingDestroyByFire` для составного здания
- **THEN** сначала основное здание превращено в горящую руину (`destroyOnFire(b, 0)`), затем каждая связанная часть уничтожена через `destroyOnFire(part, 0)`

### Requirement: Разрушение чумой

`buildingDestroyByPlague(b)` SHALL превратить здание в горящую руину с флагом чумы: `destroyOnFire(b, plagued = 1)`. Связанные части НЕ уничтожаются (`destroyLinkedParts` не вызывается).

#### Scenario: Флаг чумы

- **WHEN** вызван `buildingDestroyByPlague` для здания
- **THEN** здание превращено в горящую руину с `ruinHasPlague = 1`

#### Scenario: Связанные части не затрагиваются

- **WHEN** у здания есть связанные части
- **THEN** части не уничтожены: вызван только `destroyOnFire(b, 1)`, без `destroyLinkedParts`

### Requirement: Разрушение бунтовщиками

`buildingDestroyByRioter(b)` SHALL превратить здание в горящую руину без флага чумы: `destroyOnFire(b, plagued = 0)`. Связанные части НЕ уничтожаются.

#### Scenario: Бунтовщики

- **WHEN** вызван `buildingDestroyByRioter` для здания
- **THEN** здание превращено в горящую руину с `ruinHasPlague = 0`

### Requirement: Подготовка здания к уничтожению

Хелпер `destroyOnFire(b, plagued)` SHALL: отключить undo (`gameUndoDisable`); обнулить `fireRisk` и `damageRisk`; снять население дома (`cityPopulationRemoveHomeRemoved(housePopulation)`, если `houseSize != 0 && housePopulation != 0`); запомнить флаг палатки (`wasTent = houseSize != 0 && subtypeHouseLevel <= HOUSE_LARGE_TENT`); обнулить `housePopulation`, `houseSize`, `outputResourceId`, `distanceFromEntry`; очистить связанные данные (`buildingClearRelatedData(b)`).

#### Scenario: Заселённый дом

- **WHEN** у здания `houseSize != 0` и `housePopulation != 0`
- **THEN** вызван `cityPopulationRemoveHomeRemoved(housePopulation)` — жители дома становятся бездомными

#### Scenario: Дом без населения

- **WHEN** `houseSize == 0` или `housePopulation == 0`
- **THEN** снятие населения не выполняется

#### Scenario: Палатка

- **WHEN** `houseSize != 0` и `subtypeHouseLevel <= HOUSE_LARGE_TENT`
- **THEN** флаг `wasTent` истиннен — руина будет использовать группу изображений руин палаток

### Requirement: Водное здание и горящая руина

После подготовки `destroyOnFire` SHALL снять тайлы здания (`mapBuildingTilesRemove`) и ветвиться по рельефу клетки `gridOffset`: вода (`mapTerrainIs(gridOffset, TERRAIN_WATER)`) — `state = DELETED_BY_GAME` (здание просто удалено, руиной не становится); иначе здание становится горящей руиной с одним тайлом руины (`mapBuildingTilesAdd`).

#### Scenario: Здание на воде

- **WHEN** рельеф клетки `gridOffset` — вода
- **THEN** `state = DELETED_BY_GAME`; превращение в руину (тип, руина-тайл) не выполняется

#### Scenario: Здание на суше

- **WHEN** рельеф клетки `gridOffset` — не вода
- **THEN** здание стало `BURNING_RUIN` размером 1×1 с `fireProof = 1`, `fireDuration = (houseFigureGenerationDelay & 7) + 1`, `ruinHasPlague = plagued`, сброшенными `figureId4`, `taxIncomeOrStorage` и `data`, и одним тайлом руины (`mapBuildingTilesAdd(b.id, b.x, b.y, 1, imageId, TERRAIN_BUILDING)`)

#### Scenario: Руина палатки

- **WHEN** `wasTent` истиннен
- **THEN** `imageId = GROUP_TERRAIN_RUBBLE_TENT` (без случайного смещения)

#### Scenario: Обычная руина

- **WHEN** `wasTent` ложен
- **THEN** `imageId = GROUP_TERRAIN_RUBBLE_GENERAL + 9 × (mapRandomGet(gridOffset) & 3)` — один из четырёх вариантов руины

### Requirement: Руины многоклеточных зданий

`destroyOnFire` SHALL вычислить `numTiles = size × size` при `2 <= size <= 5`, иначе 0, и для каждого индекса тайла от 1 до `numTiles - 1` (смещения — таблицы `x_tiles`/`y_tiles`) создать отдельное здание-руину (`buildingCreate(BURNING_RUIN, x, y)`), пропуская водные клетки.

#### Scenario: Здание 2×2

- **WHEN** у здания `size = 2`
- **THEN** `numTiles = 4`: основной тайл обработан основной веткой, для 3 оставшихся тайлов созданы отдельные здания-руины — каждый с тайлом руины (`mapBuildingTilesAdd`), `fireDuration = (houseFigureGenerationDelay & 7) + 1`, `figureId4 = 0`, `fireProof = 1`, `ruinHasPlague = plagued` и `imageId` по той же логике (по `gridOffset` созданной руины)

#### Scenario: Водный тайл пропускается

- **WHEN** клетка смещения тайла — вода (`mapTerrainIs(mapGridOffset(x, y), TERRAIN_WATER)`)
- **THEN** руина для этого тайла не создаётся

#### Scenario: Размер вне диапазона

- **WHEN** `size < 2` или `size > 5`
- **THEN** `numTiles = 0` — дополнительных руин нет

### Requirement: Обновление водного маршрута

`destroyOnFire` SHALL вызвать `mapRoutingUpdateWater()`, если тип уничтоженного здания — `DOCK`, `WHARF` или `SHIPYARD` (причал, причальная набережная, верфь).

#### Scenario: Приписное здание

- **WHEN** тип здания — `DOCK`, `WHARF` или `SHIPYARD`
- **THEN** вызван `mapRoutingUpdateWater()` — водные маршруты пересчитаны

#### Scenario: Обычное здание

- **WHEN** тип здания — любой другой
- **THEN** `mapRoutingUpdateWater()` не вызывается

### Requirement: Уничтожение связанных частей

Хелпер `destroyLinkedParts(b, onFire)` SHALL уничтожить связанные части составного здания в три прохода: цепочка назад (до 9 шагов, пока `prevPartBuildingId > 0`, переход через `buildingGet`), цепочка вперёд (до 9 шагов через `buildingNext`, пока `id > 0`) — каждая часть уничтожается через `destroyOnFire(part, 0)` при `onFire`, иначе тайлы руины + `state = RUBBLE`; затем unlink всех частей основной цепочки.

#### Scenario: Режим огня

- **WHEN** `onFire` истиннен и у здания есть части
- **THEN** каждая часть (обеих цепочек) уничтожена через `destroyOnFire(part, 0)`

#### Scenario: Режим обломков

- **WHEN** `onFire` ложен и у здания есть части
- **THEN** каждая часть получила тайлы руины (`mapBuildingTilesSetRubble`) и `state = RUBBLE`

#### Scenario: Unlink после уничтожения

- **WHEN** части были уничтожены
- **THEN** от `buildingMain(b)` до 9 шагов, пока `id > 0`, у каждой части `nextPartBuildingId = 0` и `prevPartBuildingId = 0` (защита таблицы зданий от повреждения)

#### Scenario: Здание без частей

- **WHEN** `prevPartBuildingId <= 0` и следующая часть отсутствует (`id <= 0`)
- **THEN** ни одна часть не уничтожена; unlink проходит по одной части

### Requirement: Разрушение первого здания типа

`buildingDestroyFirstOfType(type)` SHALL пройти по зданиям `i = 1` до `MAX_BUILDINGS - 1` и найти первое с `state == IN_USE` и `type == type`; затем запомнить `gridOffset`, отключить undo (`gameUndoDisable`), перевести в `RUBBLE`, перекрить тайлы руиной, воспроизвести звук взрыва (`soundEffectPlay(SOUND_EFFECT_EXPLOSION)`), обновить наземный маршрут (`mapRoutingUpdateLand()`) и вернуть `gridOffset`; если здание не найдено — вернуть 0.

#### Scenario: Здание найдено

- **WHEN** существует хотя бы одно здание `IN_USE` заданного типа
- **THEN** первое такое здание (по возрастанию id) уничтожено в обломки, со звуком взрыва и обновлением маршрута; возвращён его `gridOffset`

#### Scenario: Здание не найдено

- **WHEN** зданий заданного типа в состоянии `IN_USE` нет
- **THEN** возвращено 0; ни одно здание не уничтожено, звук и маршрут не затронуты

### Requirement: Разрушение последнего размещённого здания

`buildingDestroyLastPlaced()` SHALL пройти по зданиям `i = 1` до `MAX_BUILDINGS - 1`, найти здание с максимальным `createdSequence` среди зданий в состоянии `CREATED` или `IN_USE`; если найдено — опубликовать сообщение `cityMessagePost(1, MESSAGE_ROAD_TO_ROME_BLOCKED, 0, gridOffset)`, отключить undo (`gameUndoDisable`), уничтожить здание обвалом (`buildingDestroyByCollapse`) и обновить наземный маршрут (`mapRoutingUpdateLand()`).

#### Scenario: Есть размещённые здания

- **WHEN** существует хотя бы одно здание в состоянии `CREATED` или `IN_USE`
- **THEN** уничтожено здание с максимальным `createdSequence`; опубликовано сообщение «дорога в Рим заблокирована» с его `gridOffset`

#### Scenario: Нет размещённых зданий

- **WHEN** зданий в состояниях `CREATED`/`IN_USE` нет
- **THEN** ничего не выполнено: ни сообщения, ни уничтожения

### Requirement: Эскалация урона врагом

`buildingDestroyIncreaseEnemyDamage(gridOffset, maxDamage)` SHALL увеличить счётчик урона клетки (`mapBuildingDamageIncrease(gridOffset)`) и, если результат строго больше `maxDamage`, вызвать `buildingDestroyByEnemy(mapGridOffsetToX(gridOffset), mapGridOffsetToY(gridOffset), gridOffset)`.

#### Scenario: Порог превышен

- **WHEN** `mapBuildingDamageIncrease(gridOffset) > maxDamage`
- **THEN** вызвано `buildingDestroyByEnemy` для клетки `gridOffset`

#### Scenario: Порог не превышен

- **WHEN** `mapBuildingDamageIncrease(gridOffset) <= maxDamage`
- **THEN** разрушение не выполняется (только накопление урона)

### Requirement: Разрушение врагом

`buildingDestroyByEnemy(x, y, gridOffset)` SHALL: если в клетке есть здание (`mapBuildingAt(gridOffset) > 0`) в состоянии `IN_USE` — снизить рейтинг мира и уничтожить здание обвалом; иначе если рельеф — стена (`TERRAIN_WALL`) — убить часовых башни, и в обоих случаях «без здания» перекрить тайл руиной; затем всегда выполнить постобработку (часовые, стены, акведуки, маршруты).

#### Scenario: Здание врага

- **WHEN** в клетке `gridOffset` стоит здание в состоянии `IN_USE`
- **THEN** вызваны `cityRatingsPeaceBuildingDestroyed(b.type)` и `buildingDestroyByCollapse(b)`; ветка руины тайла не выполняется

#### Scenario: Здание не в состоянии IN_USE

- **WHEN** в клетке есть здание, но `state != IN_USE`
- **THEN** здание не уничтожено и рейтинг мира не снижен; постобработка выполнена

#### Scenario: Стена без здания

- **WHEN** в клетке нет здания и рельеф — `TERRAIN_WALL`
- **THEN** вызван `figureKillTowerSentriesAt(x, y)` и тайл перекрыт руиной (`mapBuildingTilesSetRubble(0, x, y, 1)`)

#### Scenario: Пустая клетка

- **WHEN** в клетке нет здания и рельеф — не стена
- **THEN** тайл перекрыт руиной; часовые не убиты

#### Scenario: Постобработка

- **WHEN** `buildingDestroyByEnemy` выполнена (любая ветка)
- **THEN** вызваны `figureTowerSentryReroute()`, `mapTilesUpdateAreaWalls(x, y, 3)`, `mapTilesUpdateRegionAqueducts(x - 3, y - 3, x + 3, y + 3)`, `mapRoutingUpdateLand()` и `mapRoutingUpdateWalls()`