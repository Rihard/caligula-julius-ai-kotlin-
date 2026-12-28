# building-maintenance Specification

## Purpose

Порт модуля `building/maintenance.c` (+ `maintenance.h`) на Kotlin:
содержание зданий — направление распространения огня, суточный проход
горящих руин с распространением огня на соседей, поиск ближайшей горящей
руины, суточная проверка риска пожара и обрушения зданий и суточная
проверка доступности Рима по дорогам с выселением жителей и
предупреждением «город в ловушке».

## Requirements

### Requirement: Направление распространения огня

`buildingMaintenanceUpdateFireDirection()` SHALL записать в модульное
состояние `fireSpreadDirection` (C-static `fire_spread_direction`) значение
`randomByte() & 7` (0–7). Значение читается
`buildingMaintenanceUpdateBurningRuins` при распространении огня.

#### Scenario: Обновление направления

- **WHEN** вызвана `buildingMaintenanceUpdateFireDirection`
- **THEN** `fireSpreadDirection` равен `randomByte() & 7`

### Requirement: Суточный проход горящих руин

`buildingMaintenanceUpdateBurningRuins()` SHALL очистить список горящих
зданий (`buildingListBurningClear`), обойти все здания
`1..MAX_BUILDINGS − 1` и для каждого в состоянии `IN_USE` типа
`BURNING_RUIN`: постарить (`fireDuration`), при превышении 32 тиков
перевести в `RUBBLE`, добавить в список горящих и попытаться распространить
огонь на соседнее здание по трём направлениям. При изменении ландшафта
вызвать `mapRoutingUpdateLand`.

#### Scenario: Старение руины

- **WHEN** руина в состоянии `IN_USE` типа `BURNING_RUIN` с
  `fireDuration < 0`
- **THEN** `fireDuration` поднят к 0 и увеличен на 1

#### Scenario: Остывание в обломки

- **WHEN** `fireDuration` руины превысил 32
- **THEN** состояние здания — `RUBBLE`, вызван
  `mapBuildingTilesSetRubble(id, x, y, size)`, флаг пересчёта ландшафта
  установлен, здание не добавлено в список горящих

#### Scenario: Руина с чумой

- **WHEN** у руины `ruinHasPlague != 0`
- **THEN** здание пропущено: в список горящих не добавлено, распространение
  огня не проверяется

#### Scenario: Периодичность проверки распространения

- **WHEN** климат сценария — `CLIMATE_DESERT`
- **THEN** распространение проверяется каждый 4-й тик (`fireDuration & 3 == 0`)
- **WHEN** климат любой другой
- **THEN** распространение проверяется каждый 8-й тик (`fireDuration & 7 == 0`)

#### Scenario: Случайный фильтр распространения

- **WHEN** периодичность прошла
- **THEN** распространение проверяется только если
  `(houseFigureGenerationDelay & 3) == (randomByte() & 3)`, иначе руина
  пропускается

#### Scenario: Поджог соседа

- **WHEN** фильтр пройден
- **THEN** проверяются три направления в порядке: `fireSpreadDirection`,
  `fireSpreadDirection − 1` (со сворачиванием 0 → 7),
  `fireSpreadDirection + 1` (со сворачиванием 7 → 0); для первого
  направления, где соседнее здание существует (`mapBuildingAt(gridOffset +
  mapGridDirectionDelta(dir)) != 0`) и не защищено от огня
  (`fireProof == 0`), вызваны `buildingDestroyByFire` и
  `soundEffectPlay(SOUND_EFFECT_EXPLOSION)`, флаг пересчёта ландшафта
  установлен; остальные направления не проверяются (цепочка else-if)

#### Scenario: Все соседи защищены или пусты

- **WHEN** во всех трёх направлениях соседских зданий нет или у них
  `fireProof != 0`
- **THEN** ни одно здание не подожжено, флаг пересчёта ландшафта не
  установлен этой руиной

### Requirement: Поиск ближайшей горящей руины

`buildingMaintenanceGetClosestBurningRuin(x, y)` SHALL обойти список
горящих зданий и вернуть data class результат (`buildingId`, `distance`):
ближайшую **свободную** горящую рунину (кандидат: `IN_USE`, `BURNING_RUIN`,
`ruinHasPlague == 0`, `distanceFromEntry != 0`, `figureId4 == 0`) по
`calcMaximumDistance`; если свободных нет, но есть **занятая**
(`figureId4 != 0`) на расстоянии ≤ 2 — вернуть её с `distance = 2`; иначе
`buildingId = 0`, `distance = 10000`.

#### Scenario: Свободная руина найдена

- **WHEN** в списке горящих есть свободная руина, прошедшая фильтры
- **THEN** результат содержит её `id` и `calcMaximumDistance(x, y, b.x, b.y)`;
  при нескольких кандидатах побеждает ближайший

#### Scenario: Занятая руина в радиусе 2

- **WHEN** свободных рунин нет, а занятая (`figureId4 != 0`) находится на
  расстоянии ≤ 2
- **THEN** результат содержит `id` занятой руины и `distance = 2`

#### Scenario: Занятая руина дальше 2

- **WHEN** свободных рунин нет, а ближайшая занятая на расстоянии > 2
- **THEN** результат — `buildingId = 0`, `distance = 10000`

#### Scenario: Кандидатов нет

- **WHEN** список горящих пуст или все записи не прошли фильтры
- **THEN** результат — `buildingId = 0`, `distance = 10000`

### Requirement: Суточная проверка пожара и обрушения

`buildingMaintenanceCheckFireCollapse()` SHALL сбросить счётчики
протестующих/преступников (`citySentimentResetProtestersCriminals`), обойти
все здания `1..buildingGetHighestId()`, накопить для каждого `damageRisk`
и `fireRisk` (пороги обрушения 200 и пожара 100) и при превышении
вызвать хелперы `collapseBuilding` / `fireBuilding`. При изменении
ландшафта вызвать `mapRoutingUpdateLand`.

#### Scenario: Фильтры обхода

- **WHEN** обходятся здания `1..buildingGetHighestId()`
- **THEN** здание пропускается, если состояние не `IN_USE`, или
  `fireProof != 0`, или оно — `HIPPODROME` с `prevPartBuildingId != 0`;
  иначе `randomBuilding = (i + mapRandomGet(gridOffset)) & 7` и
  `randomGlobal = randomByte() & 7` (вычисляется один раз до обхода)

#### Scenario: Накопление урона

- **WHEN** здание прошло фильтры
- **THEN** `damageRisk` увеличен на 3 (при `randomBuilding == randomGlobal`)
  или 1; при `tutorialExtraDamageRisk() != 0` — ещё +5

#### Scenario: Палатки не обрушаются

- **WHEN** у здания `houseSize != 0` и `subtypeHouseLevel <= HOUSE_LARGE_TENT`
- **THEN** `damageRisk` сброшен в 0

#### Scenario: Обрушение

- **WHEN** `damageRisk > 200`
- **THEN** вызван хелпер `collapseBuilding`: сообщение
  `MESSAGE_CAT_COLLAPSE` / `MESSAGE_COLLAPSED_BUILDING` (через
  `cityMessagePostWithPopupDelay`, если `tutorialHandleCollapse() == 0`),
  `gameUndoDisable`, `buildingDestroyByCollapse`; флаг пересчёта
  ландшафта установлен, обход здания продолжен

#### Scenario: Категории пожарного риска

- **WHEN** `randomBuilding == randomGlobal`
- **THEN** `fireRisk` увеличен: на 5 (здание без домов, `houseSize == 0`);
  сброшен в 0 (`housePopulation <= 0`); +10 (`subtypeHouseLevel <=
  HOUSE_LARGE_SHACK`); +5 (`subtypeHouseLevel <= HOUSE_GRAND_INSULA`);
  +2 (иначе); при `tutorialExtraFireRisk() != 0` — ещё +5

#### Scenario: Климат и пожар

- **WHEN** климат сценария — `CLIMATE_NORTHERN`
- **THEN** `fireRisk` сброшен в 0; при `CLIMATE_DESERT` — увеличен на 3

#### Scenario: Пожар

- **WHEN** `fireRisk > 100`
- **THEN** вызван хелпер `fireBuilding`: сообщение `MESSAGE_CAT_FIRE` /
  `MESSAGE_FIRE` (через `cityMessagePostWithPopupDelay`, если
  `tutorialHandleFire() == 0`), `buildingDestroyByFire`,
  `soundEffectPlay(SOUND_EFFECT_EXPLOSION)`; флаг пересчёта ландшафта
  установлен

#### Scenario: Часть ипподрома

- **WHEN** здание — `HIPPODROME` с `prevPartBuildingId != 0`
- **THEN** пропущено (урон и пожар не начисляются)

### Requirement: Суточная проверка доступности Рима

`buildingMaintenanceCheckRomeAccess()` SHALL пересчитать расстояния от
точки входа (`cityMapEntryPoint`), обойти все здания
`1..MAX_BUILDINGS − 1` в состоянии `IN_USE` и назначить каждому поля
дорожного доступа (`distanceFromEntry`, `roadNetworkId`, `roadAccessX/Y`)
по категории (дом, склад, пространство склада, ипподром, прочее), выселяя
недоступные дома; затем проверить точку выхода: при недостижимости — до 15
итераций удаления стен/акведуков, иначе — предупреждение «город в ловушке».

#### Scenario: Дом с дорогой

- **WHEN** у дома (`houseSize != 0`) `mapClosestRoadWithinRadius(x, y,
  size, 2, ...)` нашёл дорогу и `mapRoutingDistance` этой дороги > 0
- **THEN** `distanceFromEntry` равен расстоянию маршрута,
  `houseUnreachableTicks` сброшен в 0

#### Scenario: Дом без дороги

- **WHEN** дорога в радиусе 2 не найдена
- **THEN** `distanceFromEntry = 0`, `houseUnreachableTicks` увеличен; при
  `> 4`: если `housePopulation > 0` — `figureCreateHomeless(x, y,
  housePopulation)`, `housePopulation = 0`, `houseUnreachableTicks = 0`;
  состояние здания — `UNDO`

#### Scenario: Недостижимая дорога

- **WHEN** дорога в радиусе 2 есть, но недостижима из Рима, и
  `mapClosestReachableRoadWithinRadius` тоже не нашла
- **THEN** при первом тике проблемы запомнена `problemGridOffset`;
  `houseUnreachableTicks` увеличен; при `> 8` — `distanceFromEntry = 0`,
  `houseUnreachableTicks = 0`, состояние — `UNDO`

#### Scenario: Склад и торговый центр

- **WHEN** здание — `WAREHOUSE`
- **THEN** при отсутствии торгового центра (`cityBuildingsGetTradeCenter()
  == 0`) вызван `cityBuildingsSetTradeCenter(id)`; `distanceFromEntry = 0`;
  при найденной дороге к крупнейшей сети (`mapRoadToLargestNetwork(x, y, 3,
  ...) >= 0`) — `roadNetworkId = mapRoadNetworkGet(offset)`,
  `distanceFromEntry` = расстояние маршрута, `roadAccessX/Y` — координаты
  дороги

#### Scenario: Пространство склада

- **WHEN** здание — `WAREHOUSE_SPACE`
- **THEN** `roadNetworkId`, `distanceFromEntry`, `roadAccessX/Y` скопированы
  из `buildingMain(b)`

#### Scenario: Ипподром и прочие здания

- **WHEN** здание — `HIPPODROME`
- **THEN** дорога ищется через `mapRoadToLargestNetworkHippodrome(x, y, ...)`
  с той же записью полей; для прочих зданий —
  `mapRoadToLargestNetwork(x, y, size, ...)`

#### Scenario: Выход заблокирован, город населён

- **WHEN** `mapRoutingDistance` точки выхода равна 0 и `cityPopulation()
  > 0`
- **THEN** до 15 итераций: `mapRoutingDeleteFirstWallOrAqueduct` у входа и
  выхода, пересчёт расстояний, обновление тайлов (стены, акведуки, голая
  земля, луг), обновление маршрутизации (суша, стены); при восстановлении
  маршрута — `cityMessagePost(1, MESSAGE_ROAD_TO_ROME_OBSTRUCTED, 0, 0)`,
  `gameUndoDisable`, выход; если ни одна итерация не помогла —
  `buildingDestroyLastPlaced()`

#### Scenario: Выход заблокирован, город пуст

- **WHEN** `mapRoutingDistance` точки выхода равна 0 и `cityPopulation()
  <= 0`
- **THEN** функция выходит без итераций удаления стен

#### Scenario: Город в ловушке

- **WHEN** выход достижим, но осталась запомненная `problemGridOffset`
- **THEN** показаны предупреждения `WARNING_CITY_BOXED_IN` и
  `WARNING_CITY_BOXED_IN_PEOPLE_WILL_PERISH`, камера переведена на точку
  (`cityViewGoToGridOffset(problemGridOffset)`)