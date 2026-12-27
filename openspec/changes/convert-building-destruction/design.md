# Design

## Context

Модуль `original/src/building/destruction.c` (229 строк) + `destruction.h` (8 публичных функций) — двенадцатый модуль конвертации C → Kotlin после `animation`, `barracks`, `building_state`, `building`, `clone`, `construction_building`, `construction_clear`, `construction_routed` (архивные changes), `construction_warning` (change `convert-building-construction-warning`), `construction` (change `convert-building-construction`) и `count` (change `convert-building-count`). Методология переноса задана скиллом `convert-c-to-kotlin` (`.agents/skills/convert-c-to-kotlin/`): type-mapping, module-conventions, stubs-and-markers. Сборка — Maven (`pom.xml`), Kotlin JVM. Мотивация — см. proposal.md.

Состояние зависимостей на момент планирования (проверено по коду, не по документации):

- **Уже есть в Kotlin (реальные порты):** `gameUndoDisable` (`game/Undo.kt:87`), `cityPopulationRemoveHomeRemoved` (`city/Population.kt:22`), `buildingClearRelatedData` (`building/Building.kt:807`), `buildingGet` (`Building.kt:652`), `buildingMain` (`Building.kt:664`), `buildingNext` (`Building.kt:683`), `buildingCreate` (`Building.kt:704`), `mapRoutingUpdateLand`/`mapRoutingUpdateWalls`/`mapRoutingUpdateWater` (`map/RoutingTerrain.kt:19/34/49`), `mapGridOffset`/`mapGridOffsetToX`/`mapGridOffsetToY` (`map/Grid.kt:83/101/119`), `mapTilesUpdateAreaWalls`/`mapTilesUpdateRegionAqueducts` (`map/Tiles.kt:86/221`); enum `BuildingType` (`DOCK(75)`, `WHARF(76)`, `SHIPYARD(74)`, `BURNING_RUIN(99)`, `HOUSE_LARGE_TENT(11)` — `building/Type.kt`), enum `BuildingState` (`IN_USE(1)`, `CREATED(3)`, `RUBBLE(4)`, `DELETED_BY_GAME(5)` — `building/BuildingState.kt`), `MAX_BUILDINGS(2000)` (`Building.kt:60`), `TERRAIN_WATER(4)`/`TERRAIN_BUILDING(8)`/`TERRAIN_WALL(0x4000)` (`map/Terrain.kt`); поля `Building`: `fireRisk`, `damageRisk`, `houseSize`, `housePopulation`, `subtypeHouseLevel` (union-алиас `subtype.house_level`), `outputResourceId`, `distanceFromEntry`, `figureId4`, `taxIncomeOrStorage`, `fireDuration`, `fireProof`, `ruinHasPlague`, `data` (`BuildingData`), `houseFigureGenerationDelay`, `prevPartBuildingId`, `nextPartBuildingId`, `createdSequence`, `gridOffset`, `state` (`Int`), `size`, `type`, `id`, `x`, `y`.
- **Уже есть в Kotlin (существующие заглушки, используются как есть):** `mapBuildingTilesRemove`/`mapBuildingTilesAdd` (`map/BuildingTiles.kt:23/48` — заглушки модуля `map/building_tiles.c`), `mapBuildingAt` (`map/MapBuilding.kt:25` — заглушка модуля `map/building.c`, всегда 0), `mapTerrainIs` (`map/Terrain.kt:251`), `mapRandomGet` (`map/Random.kt:23`, всегда 0), `imageGroup` (`core/Image.kt:48`, всегда 0).
- **Нет (8 функций в 7 файлах):** `mapBuildingTilesSetRubble` (`map/building_tiles.h:12`, реализация `map/building_tiles.c:213`), `mapBuildingDamageIncrease` (`map/building.h:21`, реализация `map/building.c:25`), `cityMessagePost` (`city/message.h:166`, реализация `city/message.c:166`), `cityRatingsPeaceBuildingDestroyed` (`city/ratings.h:25`, реализация `city/ratings.c:67`), `figureCreateExplosionCloud` (`figuretype/missile.h:6`, реализация `figuretype/missile.c:31`), `figureKillTowerSentriesAt`/`figureTowerSentryReroute` (`figuretype/wall.h:12/10`, реализация `figuretype/wall.c:317/281`), `soundEffectPlay` (`sound/effect.h:48`, реализация `sound/effect.c:14`).
- **Нет (константы):** `GROUP_TERRAIN_RUBBLE_TENT(119)`, `GROUP_TERRAIN_RUBBLE_GENERAL(120)` (`core/image_group.h:120–121`), `MESSAGE_ROAD_TO_ROME_BLOCKED(80)` (`city/message.h:107` — член enum `message_type`), `SOUND_EFFECT_EXPLOSION(5)` (`sound/effect.h:9` — член enum `sound_effect`).
- **Маркер:** `original/src/building/destruction.done` отсутствует — конвертация не прерывается (требование 8 задачи).
- **`building/Destruction.kt`** отсутствует — новый файл (не заглушка): случай требования 1 задачи. Вызывающий Kotlin-код отсутствует (C-потребители — 8 не портированных модулей: `figuretype/crime.c`, `figure/movement.c`, `city/health.c`, `building/granary.c`, `building/maintenance.c`, `scenario/random_event.c`, `scenario/earthquake.c`, `scenario/invasion.c`).

## Goals / Non-Goals

**Goals:**

- Семантически точный перенос 8 публичных функций и 2 статических хелперов с сохранением порядка вызовов, границ циклов (9 шагов для цепочек частей, `MAX_BUILDINGS` для перебора), magic number (`& 7` для `fireDuration`, `& 3` для варианта руины, `9 ×` для смещения группы руин, таблицы `x_tiles`/`y_tiles` из 36 пар) и побочных эффектов оригинала (снятие населения, unlink частей, обновление маршрутов).
- Заглушки зависимостей (8 функций в 7 файлах) и недостающие константы (4) — ровно тем объёмом, который требует destruction.c.
- Компилируемый проект + маркер `destruction.done`.

**Non-Goals:**

- Тесты (достаточно успешной компиляции — явное требование задачи).
- Реализация C-модулей-зависимостей (`map/building_tiles.c`, `map/building.c`, `city/message.c`, `city/ratings.c`, `figuretype/missile.c`, `figuretype/wall.c`, `sound/effect.c`) — только функции-заглушки.
- Перенос C-потребителей модуля (8 не портированных модулей) — публичные API пока никем не вызываются.
- Изменения C-кода в `original/` (кроме пустого файла-маркера).
- Полное портирование enum `message_type` и `sound_effect` (добавляются только по одному значению).

## Decisions

1. **Один Kotlin-файл `Destruction.kt` — новый файл.** `.c` и `.h` → один `Destruction.kt` в пакете `com.bsl90.exp.julius.building` (требование 5 задачи): 8 публичных функций — public top-level fun; 2 хелпера (`destroyOnFire`, `destroyLinkedParts`) — private top-level fun (аналог `static` в C). Порядок объявлений — как в C-файле: хелперы в порядке C (`destroyOnFire`, затем `destroyLinkedParts`), затем публичные функции в порядке C (`buildingDestroyByCollapse`, `buildingDestroyByFire`, `buildingDestroyByPlague`, `buildingDestroyByRioter`, `buildingDestroyFirstOfType`, `buildingDestroyLastPlaced`, `buildingDestroyIncreaseEnemyDamage`, `buildingDestroyByEnemy`).
   - Альтернатива: object-неймспейс. Отклонена: конвенция проекта — top-level функции (прецедент `Count.kt`, `ConstructionBuilding.kt`).
2. **Таблицы `x_tiles`/`y_tiles` → private top-level `IntArray`** (`X_TILES`, `Y_TILES` — 36 значений каждая, посимвольно как в C). В C они объявлены `static const int[]` внутри `destroy_on_fire`; в Kotlin — private-константы файла перед `destroyOnFire` с KDoc (значение тайла 0 — основной тайл здания, цикл идёт с 1).
   - Альтернатива: локальные `intArrayOf` внутри функции. Отклонена: `static const` в C — это время жизни модуля, а не вызова; private top-level ближе к оригиналу и не пересоздаёт массив на каждый вызов.
3. **`memset(&b->data, 0, 42)` → `b.data = BuildingData()`.** `BuildingData` — data class с nullable-ветками union (по умолчанию все `null` = обнулённое хранилище); прецедент — `Building.kt:615/718` (`b.data = BuildingData()` при создании/сбросе здания).
4. **`b->subtype.house_level` → `b.subtypeHouseLevel`.** Union-алиас represent-ится отдельным полем (KDoc `Building.kt:48–49,122–128`); сравнение `subtypeHouseLevel <= HOUSE_LARGE_TENT` — как в C (`HOUSE_LARGE_TENT` = 11, `BuildingType.HOUSE_LARGE_TENT`).
5. **Сравнение состояний через `BuildingState.X.value`.** `Building.state` — `Int`; конвенция проекта — `b.state == BuildingState.IN_USE.value` (прецедент `Count.kt:156`, `Barracks.kt:166`). Присвоение — `b.state = BuildingState.RUBBLE.value` и т.д.
6. **Заглушки зависимостей — по одному файлу на C-модуль (правило stubs-and-markers), 7 файлов:**
   - `map/BuildingTiles.kt` (существующий файл-заглушка `map/building_tiles.c`, дополняется на месте) — `mapBuildingTilesSetRubble(buildingId: Int, x: Int, y: Int, size: Int)` (C `map/building_tiles.c:213`: проверка `map_grid_is_inside`, прохождение по тайлам size×size, сохранение типа руины через `map_set_rubble_building_type`, сброс constructing/multi-tile/aqueduct/building).
   - `map/MapBuilding.kt` (существующий файл-заглушка `map/building.c`, дополняется на месте) — `mapBuildingDamageIncrease(gridOffset: Int): Int` (C `map/building.c:25`: `return ++damage_grid.items[grid_offset]`).
   - `city/Message.kt` (новый файл — первый файл модуля `city/message.c`) — `cityMessagePost(usePopup: Int, messageType: Int, param1: Int, param2: Int)` (C `city/message.c:166`: новый id сообщения, `total_messages++`, запись типа/года/параметров) + константа `MESSAGE_ROAD_TO_ROME_BLOCKED = 80` (C `city/message.h:107` — член enum `message_type`; файл-владелец — первый файл модуля-владельца enum).
   - `city/Ratings.kt` (новый файл — первый файл модуля `city/ratings.c`) — `cityRatingsPeaceBuildingDestroyed(type: BuildingType)` (C `city/ratings.c:67`: switch по типу — палатки, префектура, инженеры, колодец, форт, ворота и т.д. — снижение рейтинга мира).
   - `figuretype/Missile.kt` (новый файл — первый файл модуля `figuretype/missile.c`) — `figureCreateExplosionCloud(x: Int, y: Int, size: Int)` (C `figuretype/missile.c:31`: 16 фигур `FIGURE_EXPLOSION` с разлётом по `CLOUD_DIRECTION`).
   - `figuretype/Wall.kt` (новый файл — первый файл модуля `figuretype/wall.c`) — `figureKillTowerSentriesAt(x: Int, y: Int)` (C `figuretype/wall.c:317`: убийство живых часовых башни в радиусе 1) и `figureTowerSentryReroute()` (C `figuretype/wall.c:281`: перестроение маршрутов часовых стен).
   - `sound/Effect.kt` (новый файл — первый файл модуля `sound/effect.c`, первый файл пакета `sound`) — `soundEffectPlay(effect: Int)` (C `sound/effect.c:14`: проверка настройки звука и канала, воспроизведение) + константа `SOUND_EFFECT_EXPLOSION = 5` (C `sound/effect.h:9` — член enum `sound_effect`).
   - Каждая заглушка — с KDoc: слово **заглушка**, имя C-файла реальной реализации, что делает C, последствия (см. риск 1).
   - Альтернатива: положить все заглушки в `Destruction.kt` рядом с потребителем. Отклонена: конвенция — заглушка живёт в файле своего C-модуля (прецеденты `ConstructionBuilding.kt`, `Count.kt` → `city/Health.kt`).
7. **Возвращаемые значения/тела заглушек — «нетронутое состояние»:**
   - `mapBuildingTilesSetRubble(...)` → пустое тело: тайлы не перекрываются руиной (но и не перекрываются иначе — все вызовы инертны);
   - `mapBuildingDamageIncrease(gridOffset)` → `0`: счётчик урона не накапливается; последствие — `buildingDestroyIncreaseEnemyDamage` никогда не превысит порог (`0 > maxDamage` ложно при `maxDamage >= 0`);
   - `cityMessagePost(...)` → пустое тело: сообщение не публикуется;
   - `cityRatingsPeaceBuildingDestroyed(type)` → пустое тело: рейтинг мира не снижается;
   - `figureCreateExplosionCloud(x, y, size)` → пустое тело: облако взрыва не создаётся;
   - `figureKillTowerSentriesAt(x, y)` → пустое тело: часовые не убиваются;
   - `figureTowerSentryReroute()` → пустое тело: маршруты часовых не перестраиваются;
   - `soundEffectPlay(effect)` → пустое тело: звук не воспроизводится.
   - Последствия фиксируются в KDoc каждой заглушки. Состояние самого модуля (реестр зданий `BuildingList`, поля `Building`) при этом меняется по-настоящему — заглушки инертны только в части тайлов карты, сообщений, рейтинга, фигур и звука.
8. **Константы — по владельцу C-заголовка:** `GROUP_TERRAIN_RUBBLE_TENT(119)`/`GROUP_TERRAIN_RUBBLE_GENERAL(120)` → `core/Image.kt` (файл-владелец групп изображений; C-владелец — `core/image_group.h:120–121`); `MESSAGE_ROAD_TO_ROME_BLOCKED(80)` → `city/Message.kt` (C-владелец — `city/message.h:107`); `SOUND_EFFECT_EXPLOSION(5)` → `sound/Effect.kt` (C-владелец — `sound/effect.h:9`). Значения — `const val` с KDoc по образцу существующих констант.
   - Альтернатива: `MESSAGE_ROAD_TO_ROME_BLOCKED` в `city/Constants.kt`. Отклонена: `city/Constants.kt` — порт `city/constants.h`; C-владелец значения — `city/message.h`, а файл-владелец enum по конвенции — первый файл модуля (`city/Message.kt`).
9. **Верификация — `mvn compile`.** Единственный критерий приёмки (требование 6 задачи). Тесты отложены до отдельного прохода.

## Risks / Trade-offs

- [Все 8 заглушек инертны → побочные эффекты разрушения на карте/журнале/рейтинге/фигурах/звуке не выполняются] → принятый trade-off этапа: ядро модуля (превращение `Building` в горящую руину, снятие населения, unlink частей, создание руин многоклеточных зданий в реестре `BuildingList`) работает по-настоящему; тайлы карты, сообщение, рейтинг мира, облако взрыва, часовые и звук заработают после переноса `map/building_tiles.c`, `city/message.c`, `city/ratings.c`, `figuretype/missile.c`, `figuretype/wall.c`, `sound/effect.c`. Фиксируется в KDoc каждой заглушки.
- [`mapBuildingAt` — существующая заглушка (всегда 0) → ветка «здание» в `buildingDestroyByEnemy` недостижима] → враг всегда идёт по ветке «стена/руина тайла»; после переноса `map/building.c` ветка заработает. Зафиксировано в KDoc `mapBuildingAt` (уже есть) и в KDoc `buildingDestroyByEnemy`.
- [`mapBuildingDamageIncrease` возвращает 0 → `buildingDestroyIncreaseEnemyDamage` никогда не разрушает] → только накопление урона (которое тоже инертно); после переноса `map/building.c` разрушение по порогу заработает. Зафиксировано в KDoc заглушки.
- [`mapRandomGet` (всегда 0) и `imageGroup` (всегда 0) → вариант руины всегда `GROUP_TERRAIN_RUBBLE_GENERAL + 0 = 0`] → поведение эквивалентно C без реальных изображений/рендoma; после переноса `map/random.c` и `core/image.c` варианты руин станут случайными. Риск только визуальный, компиляция не затронута.
- [`buildingCreate` (реальный порт) создаёт руины в реестре `BuildingList` → многоклеточное разрушение занимает до 25 слотов (5×5)] → ровно как в C (`building_create(BUILDING_BURNING_RUIN, ...)` на каждый тайл); поведение сохранено намеренно.
- [`destroyLinkedParts` ходит по цепочкам `buildingGet`/`buildingNext` → при повреждённых id возможен выход за пределы реестра] → в C защита та же (9 шагов + проверка `id <= 0`); `BuildingList.items` — массив на `MAX_BUILDINGS`, `buildingGet`/`buildingNext` индексируют напрямую (прецедент C). Переносится как есть, без «улучшений».
- [Переписываемые/дополняемые файлы — общие (`BuildingTiles.kt`, `MapBuilding.kt`, `Image.kt`)] → additive-изменения (новые функции/константы в конец файлов); существующие объявления не меняются. Риск только компиляционный, снимается `mvn compile`.
- [Маркер `destruction.done` поставлен раньше времени] → ставится только после успешного `mvn compile` (последний шаг).

## Workflow follow-up

- После ревью: `openspec validate convert-building-destruction --strict`, затем архивация change (`openspec-archive-change`) — спека `building-destruction` уйдёт в `openspec/specs/`.