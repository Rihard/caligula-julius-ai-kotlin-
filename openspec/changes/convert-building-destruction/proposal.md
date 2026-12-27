# Proposal

## Why

Двенадцатый модуль конвертации исходного кода игры Julius (C, папка `original/`) на Kotlin. Модуль разрушения зданий — `original/src/building/destruction.c` (229 строк) + `destruction.h` (8 публичных функций) — владеет всей логикой уничтожения зданий: обвал (`building_destroy_by_collapse`), пожар (`building_destroy_by_fire`), чума (`building_destroy_by_plague`), бунтовщики (`building_destroy_by_rioter`), первый здание-тип (`building_destroy_first_of_type`), последнее размещённое здание (`building_destroy_last_placed`), эскалация урона врагом (`building_destroy_increase_enemy_damage`) и разрушение врагом (`building_destroy_by_enemy`). Ядро модуля — два статических хелпера: `destroy_on_fire` (превращение здания в горящую руину: сброс рисков, снятие населения дома, ветка «водное здание → DELETED_BY_GAME» против ветки «руина», цикл по тайлам многоклеточных зданий 2×2–5×5, обновление водного маршрута для причалов/доков/верфей) и `destroy_linked_parts` (уничтожение связанных частей составного здания по цепочкам `prev_part_building_id`/`building_next` с последующим unlink). C-потребители — 8 ещё не портированных модулей (`figuretype/crime.c`, `figure/movement.c`, `city/health.c`, `building/granary.c`, `building/maintenance.c`, `scenario/random_event.c`, `scenario/earthquake.c`, `scenario/invasion.c`), поэтому публичный API пока никем не вызывается. В Kotlin файл `building/Destruction.kt` отсутствует — случай «нового файла»: создаётся с нуля. Зависимости: 21 функция уже есть в Kotlin (реальные порты и существующие заглушки), не хватает 8 функций-заглушек в 7 файлах и 4 констант.

## What Changes

- Создать `src/main/kotlin/com/bsl90/exp/julius/building/Destruction.kt` (новый файл): перенести 8 публичных функций (`buildingDestroyByCollapse`, `buildingDestroyByFire`, `buildingDestroyByPlague`, `buildingDestroyByRioter`, `buildingDestroyFirstOfType`, `buildingDestroyLastPlaced`, `buildingDestroyIncreaseEnemyDamage`, `buildingDestroyByEnemy`) и 2 статических хелпера (`destroyOnFire`, `destroyLinkedParts` — private, аналог `static` в C) из `original/src/building/destruction.c`/`.h` в один Kotlin-файл (содержимое `.c` и `.h` — в одном файле), по методологии скилла `convert-c-to-kotlin`. Файла нет → создаётся с нуля (требование 1 задачи).
- Таблицы тайлов `x_tiles`/`y_tiles` (36 пар смещений для многоклеточных зданий) из `destroy_on_fire` → private-константы файла (порядок и значения — посимвольно как в C).
- Добавить константы (4): `core/Image.kt` — `GROUP_TERRAIN_RUBBLE_TENT(119)`, `GROUP_TERRAIN_RUBBLE_GENERAL(120)` (из `original/src/core/image_group.h:120–121` — группы изображений руин палаток и обычных руин); `city/Message.kt` — `MESSAGE_ROAD_TO_ROME_BLOCKED(80)` (из `original/src/city/message.h:107` — сообщение «дорога в Рим заблокирована»); `sound/Effect.kt` — `SOUND_EFFECT_EXPLOSION(5)` (из `original/src/sound/effect.h:9` — звук взрыва). Значения сверены с C.
- Добавить заглушки зависимостей (8 функций в 7 файлах; все — **заглушки** до переноса соответствующих C-модулей; один C-модуль — один Kotlin-файл):
  - `map/BuildingTiles.kt` (существующий, дополняется на месте) — `mapBuildingTilesSetRubble(buildingId, x, y, size)` (C `map/building_tiles.c:213`, перекрывает тайлы здания руиной с сохранением типа руины);
  - `map/MapBuilding.kt` (существующий файл-заглушка модуля `map/building.c`, дополняется на месте) — `mapBuildingDamageIncrease(gridOffset)` (C `map/building.c:25`, ++счётчик урона клетки и возврат нового значения);
  - `city/Message.kt` (новый файл — первый файл модуля `city/message.c`) — `cityMessagePost(usePopup, messageType, param1, param2)` (C `city/message.c:166`, публикация сообщения в журнал города);
  - `city/Ratings.kt` (новый файл — первый файл модуля `city/ratings.c`) — `cityRatingsPeaceBuildingDestroyed(type)` (C `city/ratings.c:67`, снижение рейтинга мира при разрушении здания);
  - `figuretype/Missile.kt` (новый файл — первый файл модуля `figuretype/missile.c`) — `figureCreateExplosionCloud(x, y, size)` (C `figuretype/missile.c:31`, создание 16 фигур облака взрыва);
  - `figuretype/Wall.kt` (новый файл — первый файл модуля `figuretype/wall.c`) — `figureKillTowerSentriesAt(x, y)` (C `figuretype/wall.c:317`, убийство часовых башни в радиусе 1) и `figureTowerSentryReroute()` (C `figuretype/wall.c:281`, перестроение маршрутов часовых стен);
  - `sound/Effect.kt` (новый файл — первый файл модуля `sound/effect.c`, первый файл пакета `sound`) — `soundEffectPlay(effect)` (C `sound/effect.c:14`, воспроизведение звукового эффекта).
- Уже есть в Kotlin и используется как есть: `gameUndoDisable` (`game/Undo.kt:87`), `cityPopulationRemoveHomeRemoved` (`city/Population.kt:22`), `buildingClearRelatedData` (`building/Building.kt:807`), `buildingGet`/`buildingMain`/`buildingNext`/`buildingCreate` (`building/Building.kt:652/664/683/704`), `mapBuildingTilesRemove`/`mapBuildingTilesAdd` (`map/BuildingTiles.kt:23/48`), `mapTerrainIs` (`map/Terrain.kt:251`), `mapRandomGet` (`map/Random.kt:23`), `imageGroup` (`core/Image.kt:48`), `mapGridOffset`/`mapGridOffsetToX`/`mapGridOffsetToY` (`map/Grid.kt:83/101/119`), `mapRoutingUpdateLand`/`mapRoutingUpdateWalls`/`mapRoutingUpdateWater` (`map/RoutingTerrain.kt:19/34/49`), `mapBuildingAt` (`map/MapBuilding.kt:25`), `mapTilesUpdateAreaWalls`/`mapTilesUpdateRegionAqueducts` (`map/Tiles.kt:86/221`); enum `BuildingType` (`DOCK`, `WHARF`, `SHIPYARD`, `BURNING_RUIN`, `HOUSE_LARGE_TENT`), enum `BuildingState` (`IN_USE`, `CREATED`, `RUBBLE`, `DELETED_BY_GAME`), `MAX_BUILDINGS` (`Building.kt:60`), `TERRAIN_WATER`/`TERRAIN_BUILDING`/`TERRAIN_WALL` (`map/Terrain.kt`); поля `Building`: `fireRisk`, `damageRisk`, `houseSize`, `housePopulation`, `subtypeHouseLevel`, `outputResourceId`, `distanceFromEntry`, `figureId4`, `taxIncomeOrStorage`, `fireDuration`, `fireProof`, `ruinHasPlague`, `data` (`BuildingData`), `houseFigureGenerationDelay`, `prevPartBuildingId`, `nextPartBuildingId`, `createdSequence`, `gridOffset`, `state`, `size`, `type`, `id`, `x`, `y`.
- Хорошая KDoc-документация каждой функции, класса и переменной.
- Проверка компиляции (`mvn compile`) как единственная проверка корректности — тесты на этом этапе не пишутся.
- Маркер обработки: пустой файл `original/src/building/destruction.done` рядом с C-исходником. Если маркер уже существует — задача прерывается с сообщением (проверено: сейчас его нет).

## Capabilities

### New Capabilities

- `building-destruction`: разрушение зданий — уничтожение здания обвалом, пожаром, чумой и бунтовщиками; превращение здания в горящую руину (с снятием населения, обработкой водных зданий и многоклеточных тайлов); уничтожение связанных частей составного здания; разрушение первого здания заданного типа и последнего размещённого здания; эскалация урона врагом и разрушение здания врагом (с часами башни, стенами, акведуками и маршрутами).

### Modified Capabilities

<!-- Нет: в openspec/specs/ пока building-animation, building-barracks, building-clone,
     building-construction-building, building-construction-clear, building-construction-routed,
     building-core, building-state-serialization. grep по «destroy»/«разруш» — ни одного
     упоминания функций разрушения в существующих спеках; вызывающий Kotlin-код отсутствует
     (C-потребители — 8 не портированных модулей). Заглушки зависимостей добавляются в файлы
     существующих C-модулей (map/building_tiles.c, map/building.c, city/message.c,
     city/ratings.c, figuretype/missile.c, figuretype/wall.c, sound/effect.c), чьи спеки
     ещё не создавались. Требование ни одной из существующих спеков не меняется. -->

## Impact

- Код: новый `building/Destruction.kt` в `src/main/kotlin/com/bsl90/exp/julius/building/`; расширение `core/Image.kt` (+2 константы), `map/BuildingTiles.kt` (+1 функция), `map/MapBuilding.kt` (+1 функция); новые файлы-заглушки `city/Message.kt` (+1 функция +1 константа), `city/Ratings.kt` (+1 функция), `figuretype/Missile.kt` (+1 функция), `figuretype/Wall.kt` (+2 функции), `sound/Effect.kt` (+1 функция +1 константа).
- Оригинальный код: только новый пустой файл-маркер `original/src/building/destruction.done` (единственное изменение в `original/`).
- Зависимости: нет новых; сборка Maven (`pom.xml`), Kotlin.
- Вызывающий код: публичные функции `buildingDestroy*` пока никем не вызываются в Kotlin (C-потребители — `figuretype/crime.c`, `figure/movement.c`, `city/health.c`, `building/granary.c`, `building/maintenance.c`, `scenario/random_event.c`, `scenario/earthquake.c`, `scenario/invasion.c` — не портированы); поведение изменится с «нет функции» на реальную логику разрушения после переноса этих модулей.
- Процесс: двенадцатый модуль конвертации после `animation`, `barracks`, `building_state`, `building`, `clone`, `construction_building`, `construction_clear`, `construction_routed` (архивные changes), `construction_warning` (change `convert-building-construction-warning`), `construction` (change `convert-building-construction`) и `count` (change `convert-building-count`).