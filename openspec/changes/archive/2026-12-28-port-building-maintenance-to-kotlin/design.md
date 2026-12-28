# Design

## Context

См. proposal.md — Why. Аудит Kotlin-реализации (проверен по коду):

**Уже есть — реальная реализация (использовать как есть):**
- `building/Building.kt`: `buildingGet(id)`, `buildingGetHighestId()`,
  `buildingMain(b)`, `MAX_BUILDINGS = 2000` и все поля `Building`, которые
  читает maintenance (`state`, `type`, `x`, `y`, `size`, `gridOffset`,
  `fireDuration`, `ruinHasPlague`, `fireProof`, `damageRisk`, `fireRisk`,
  `houseFigureGenerationDelay`, `houseSize`, `housePopulation`,
  `houseUnreachableTicks`, `distanceFromEntry`, `roadNetworkId`,
  `roadAccessX/Y`, `prevPartBuildingId`, `figureId4`, `subtypeHouseLevel`);
- `building/List.kt`: `buildingListBurningClear/Add/Size/Items` — реальный
  порт `building/list.c` (`items` возвращает полный `IntArray`, валидный
  диапазон `0 until size()`);
- `building/Destruction.kt`: `buildingDestroyByFire`,
  `buildingDestroyByCollapse`, `buildingDestroyLastPlaced` — реальный порт;
- `building/BuildingState.kt`: `IN_USE(1)`, `UNDO(2)`, `RUBBLE(4)`;
- `building/Type.kt`: `BURNING_RUIN(99)`, `HIPPODROME(32)`,
  `WAREHOUSE(72)`, `WAREHOUSE_SPACE(73)`, `HOUSE_LARGE_TENT(11)`,
  `HOUSE_LARGE_SHACK(13)`, `HOUSE_GRAND_INSULA(21)`;
- `map/Grid.kt`: `mapGridDirectionDelta` (реальная арифметика),
  `mapGridOffset` (заглушка 0).

**Уже есть — заглушки (вызывать как есть):** `randomByte` (0),
`scenarioPropertyClimate` (`CLIMATE_CENTRAL`), `gameUndoDisable`,
`mapBuildingTilesSetRubble`, `mapBuildingAt` (0), `soundEffectPlay`,
`calcMaximumDistance` (0 — KDoc говорит «точный перенос», но тело
`return 0` с inline-пометкой), `cityMessagePost`, `mapRandomGet` (0),
`figureCreateHomeless`, `mapRoutingDistance` (0), `mapRoutingUpdateLand`,
`mapRoutingUpdateWalls`, `cityPopulation` (0), `cityWarningShow`,
`mapTilesUpdateAllWalls`, `mapTilesUpdateAllAqueducts`.

**Отсутствует (нужны заглушки/дополнения):**
- `city/message.h`: `MESSAGE_CAT_FIRE = 1`, `MESSAGE_CAT_COLLAPSE = 2`,
  `MESSAGE_COLLAPSED_BUILDING = 13`, `MESSAGE_ROAD_TO_ROME_OBSTRUCTED = 116`
  (в `city/Message.kt` есть только `MESSAGE_ROAD_TO_ROME_BLOCKED = 80` —
  другой член enum), `cityMessageApplySoundInterval` (`message.h:164`),
  `cityMessagePostWithPopupDelay` (`message.h:168`, C-параметр `short
  param2`);
- `city/warning.h:57–58`: `WARNING_CITY_BOXED_IN = 63`,
  `WARNING_CITY_BOXED_IN_PEOPLE_WILL_PERISH = 64`;
- `city/map.c:6–13`: `cityMapEntryPoint()` / `cityMapExitPoint()` — в C
  возвращают `const map_tile *` из `city_data.map`; тип `MapTile` уже есть
  (`map/Point.kt:20`);
- `city/sentiment.c:53–57`: `citySentimentResetProtestersCriminals()`;
- `game/tutorial.c:152–187`: `tutorialExtraFireRisk`,
  `tutorialExtraDamageRisk`, `tutorialHandleFire`, `tutorialHandleCollapse`;
- `city/buildings.h:19–20`: `cityBuildingsGetTradeCenter` /
  `cityBuildingsSetTradeCenter`;
- `city/view.h:45`: `cityViewGoToGridOffset`;
- `map/routing.h:13,19`: `mapRoutingCalculateDistances(x, y)`,
  `mapRoutingDeleteFirstWallOrAqueduct(x, y)`;
- `map/road_access.h:14–18`: `mapClosestRoadWithinRadius`,
  `mapClosestReachableRoadWithinRadius`, `mapRoadToLargestNetwork`,
  `mapRoadToLargestNetworkHippodrome` (C-выходные `int *x_road, *y_road`);
- `map/road_network.h:6`: `mapRoadNetworkGet(gridOffset)`;
- `map/tiles.h:23,26`: `mapTilesUpdateAllEmptyLand`,
  `mapTilesUpdateAllMeadow` (в `map/Tiles.kt` есть только region-варианты).

**Особенности C-модуля:**
- 1 static-переменная: `fire_spread_direction` (int, 0–7);
- 2 static-хелпера: `collapse_building`, `fire_building` (сообщение +
  деструкция);
- 5 публичных функций; обходы реестра `1..MAX_BUILDINGS − 1` и
  `1..building_get_highest_id()`;
- 2 C-выходных параметра: `int *distance`
  (`get_closest_burning_ruin`) и `int *x_road, *y_road` (дорожный доступ);
- `b->subtype.house_level` — поле union `subtype` (`building/building.h`);
  в Kotlin union represent-ится отдельными полями, `subtypeHouseLevel`
  уже используется для house_level (прецедент `Destruction.kt:111`).

## Goals / Non-Goals

**Goals:**
- Точный перенос семантики `maintenance.c` в один Kotlin-файл: тот же
  порядок функций (C-порядок, public и private вперемешку), те же границы
  циклов, те же условия пропуска и побочные эффекты;
- Минимальные дополнения семи существующих файлов зависимостей и четыре
  новых файла-заглушки — по одному C-модулю на файл;
- Компилируемый проект и `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реальные реализации заглушек (появятся при портах `city/map.c`,
  `city/sentiment.c`, `game/tutorial.c`, `map/road_access.c`,
  `map/road_network.c`, `map/routing.c`, `map/tiles.c`, `city/message.c`);
- Портирование C-вызывающих модулей (`game/tick.c` и др.) — Kotlin-
  вызывающих кода для новых функций пока нет;
- Исправление дефекта KDoc `calcMaximumDistance` («точный перенос» при
  теле `return 0`) — отдельная задача;
- Публичизация house-level констант из `BuildingType` — сравнение идёт
  через `.value` по прецеденту.

## Decisions

### D1: `int *distance` — data class результата

`building_maintenance_get_closest_burning_ruin(x, y, int *distance)`
возвращает id здания и пишет расстояние через выходной параметр — два
выхода. По type-mapping («несколько выходов → data class результата») и
прецеденту `GranaryGettingDeliverymanResult` / `WarehouseWorkerTaskResult`:
`data class BuildingMaintenanceClosestBurningRuinResult(val buildingId:
Int, val distance: Int)`, функция
`buildingMaintenanceGetClosestBurningRuin(x: Int, y: Int):
BuildingMaintenanceClosestBurningRuinResult`. Альтернатива — мутируемый
`IntArray`-параметр: отклонена (невыразительно, в проекте не используется
для scalar-выходов).

### D2: `int *x_road, *y_road` — мутируемый `MapPoint`

Дорожные функции (`mapClosestRoadWithinRadius`,
`mapClosestReachableRoadWithinRadius`, `mapRoadToLargestNetwork`,
`mapRoadToLargestNetworkHippodrome`) пишут две координаты и возвращают
0/1 (или grid offset). Прецедент проекта для пары координат — `MapPoint`
(`mapPointStoreResult(x, y, point)`, `dst: MapPoint` в `Barracks.kt`):
параметр `road: MapPoint` (мутируемый, не nullable — maintenance всегда
передаёт реальную точку), возвращаемое значение — как в C. Альтернатива —
data class результата: отклонена, потому что C-возврат уже занят
(0/1 или grid offset), а `MapPoint` — устоявшаяся форма для пары
координат. Функции добавляются в существующий `map/RoadAccess.kt` (там же
живут `mapHasRoadAccess*` — тот же C-модуль `map/road_access.c`).

### D3: `fire_spread_direction` — файловый `private var`

Единственный C-static модуля → `private var fireSpreadDirection = 0` на
уровне файла (module-conventions: «один static-скаляр → файловый private
var»). Не `private object` — объект нужен для нескольких связанных полей.

### D4: `cityMapEntryPoint/ExitPoint` — новый `city/Map.kt`, возврат `MapTile`

В C — `const map_tile *` из `city_data.map` (указатель на поле структуры,
никогда не NULL). Kotlin: `fun cityMapEntryPoint(): MapTile` — тип
`MapTile` уже портирован (`map/Point.kt:20`). Файл-заглушка новый
(`city/map.c` целиком не портирован; по правилу «один C-модуль — один
файл» сюда позже попадут и остальные функции `city/map.c`). Тело-заглушка:
`MapTile(0, 0, 0)` — значение нетронутого `city_data.map` (нулевая
инициализация). Последствие: вход/выход в (0, 0); для `checkRomeAccess`
это несущественно, т.к. `mapRoutingDistance` — заглушка 0 и функция всё
равно уходит в ветку «выход недостижим» → `cityPopulation() == 0` →
ранний выход (см. Risks).

### D5: Туториал-заглушки возвращают 0

`game/tutorial.c` читает `data.tutorial1` (tutorial-данные не портированы).
В нетронутом состоянии C: `tutorialExtraFireRisk() = !fire = 1`,
`tutorialExtraDamageRisk() = 0`, `tutorialHandleFire/Collapse() = 1` при
первом вызове (stateful). Заглушки **бессостоятельны**, поэтому возвращают
0 uniformly: «туториал не вмешивается» — `extraFireRisk/extraDamageRisk =
0` (нет надбавки к риску), `handleFire/handleCollapse = 0` (вызывающий код
публикует обычное сообщение `MESSAGE_FIRE` / `MESSAGE_COLLAPSED_BUILDING`,
а не tutorial-сообщение). Альтернатива — 1/0/1/1 «как в нетронутом C»:
отклонена, т.к. stateless-заглушка, возвращающая 1 из `handleFire`,
навсегда отключала бы обычные сообщения о пожаре/обрушении. Расхождение с
нетронутым состоянием зафиксировать в KDoc каждой функции.

### D6: `cityMessagePostWithPopupDelay` — `param2: Int`

C-сигнатура `(..., short param2)`; правило «Int везде» → `param2: Int`.
`cityMessageApplySoundInterval(category: Int)` — категория как Int
(`message_category` — enum из `city/message.h`, но в Kotlin-проекте
`cityMessagePost` уже принимает `messageType: Int`; отдельный enum не
заводится). Tело-заглушки — no-op; KDoc: сообщение о пожаре/обрушении не
показывается, звук не настраивается.

### D7: House level — `subtypeHouseLevel` и `BuildingType.HOUSE_*.value`

`b->subtype.house_level <= HOUSE_LARGE_TENT` →
`b.subtypeHouseLevel <= BuildingType.HOUSE_LARGE_TENT.value` — точный
прецедент `Destruction.kt:111`. Union `subtype` в Kotlin represent-ится
полем `subtypeHouseLevel` (см. Context); новые поля не заводятся.

### D8: Порядок объявлений — C-порядок

Файл `Maintenance.kt` строится в порядке C-источника: KDoc файла →
`private var fireSpreadDirection` → `buildingMaintenanceUpdateFireDirection`
→ `buildingMaintenanceUpdateBurningRuins` → data class
`BuildingMaintenanceClosestBurningRuinResult` →
`buildingMaintenanceGetClosestBurningRuin` → `collapseBuilding` (private)
→ `fireBuilding` (private) → `buildingMaintenanceCheckFireCollapse` →
`buildingMaintenanceCheckRomeAccess`.

### D9: Обход списка горящих — `0 until buildingListBurningSize()`

`buildingListBurningItems()` возвращает полный `IntArray` (не срез);
валидные элементы — `0 until buildingListBurningSize()` (реализация
`List.kt`). C-цикл `for (i = 0; i < burning_size; i++)` →
`for (i in 0 until buildingListBurningSize())`.

### D10: Тела заглушек — «значение нетронутого C»

По stubs-and-markers: `mapRoadNetworkGet` → 0 (нет сетей),
`cityBuildingsGetTradeCenter` → 0 (центра нет), `cityBuildingsSetTradeCenter`
/ `citySentimentResetProtestersCriminals` / `cityViewGoToGridOffset` /
`mapRoutingCalculateDistances` / `mapRoutingDeleteFirstWallOrAqueduct` /
`mapTilesUpdateAllEmptyLand` / `mapTilesUpdateAllMeadow` → no-op,
дорожные функции → 0 («дорога не найдена» — как в городе без дорог).
Каждая заглушка помечена **заглушкой** в KDoc со ссылкой на C-файл и
последствием.

## Risks / Trade-offs

- [`mapClosestRoadWithinRadius` — заглушка 0] → все дома проходят ветку
  «дороги нет»: через 5 тиков `houseUnreachableTicks > 4` — выселение
  (`figureCreateHomeless` — тоже no-op) и состояние `UNDO`. Принимается:
  та же категория, что у других заглушек (`Destruction.kt` пошёл этим путём);
  реальное поведение вернётся с портом `map/road_access.c`. Зафиксировать
  в KDoc заглушки.
- [`calcMaximumDistance` — заглушка 0] → все расстояния до горящих рунин
  равны 0: `buildingMaintenanceGetClosestBurningRuin` всегда возвращает
  первого прошедшего фильтр кандидата; ветка «занятая ≤ 2» вырождена.
  Принимается; дефект KDoc (`calc/Calc.kt:26`) — отдельная задача.
- [`mapGridOffset` / `mapBuildingAt` / `mapRandomGet` — заглушки 0] →
  распространение огня не находит соседей (`mapBuildingAt(0 + delta) = 0`);
  `randomBuilding = i & 7`, `randomGlobal = 0` — урон +3 и проверка
  пожара у зданий с `i % 8 == 0`. Принимается (побочные эффекты без
  данных карты).
- [`randomByte` — заглушка 0] → `fireSpreadDirection` всегда 0; все
  направления распространения фиксированы. Принимается.
- [`mapRoutingDistance` — заглушка 0 + `cityPopulation` — заглушка 0] →
  в `checkRomeAccess` выход всегда «недостижим», но ранний выход по
  населению пропускает 15-итерационный цикл удаления стен. Принимается.
- [`cityMapEntryPoint/ExitPoint` — заглушка `MapTile(0,0,0)`] → вход/выход
  в (0, 0); `mapRoutingCalculateDistances(0, 0)` — no-op. Принимается
  (D4).
- [`scenarioPropertyClimate` — заглушка `CLIMATE_CENTRAL`] → ветки
  северного/пустынного климата в проходе руин и в пожарном риске мертвы.
  Принимается (заглушка уже существует).
- [No-op заглушки побочных эффектов (`gameUndoDisable`,
  `soundEffectPlay`, `mapBuildingTilesSetRubble`, `mapRoutingUpdateLand/
  Walls`, `mapTilesUpdateAll*`)] → звуковые/визуальные/ландшафтные
  последствия пожара и обрушения не воспроизводятся. Принимается —
  логика состояния зданий при этом перенесена полностью.
- [11 файлов зависимостей в одном change] → изменение затрагивает много
  портированных модулей, но только **добавляет** объявления (никаких
  правок существующих функций). Принимается: требование «одна таска — один
  файл» соблюдается поштучно.

## Migration Plan

1. Предварительные проверки: маркер `maintenance.done` отсутствует (иначе
   стоп); `Maintenance.kt` отсутствует → стратегия «создать с нуля».
2. Заглушки существующих файлов (по одному файлу на таску):
   `city/Message.kt`, `city/Warning.kt`, `city/Buildings.kt`,
   `city/View.kt`, `map/Routing.kt`, `map/RoadAccess.kt`, `map/Tiles.kt`.
3. Новые файлы-заглушки: `city/Map.kt`, `city/Sentiment.kt`,
   `game/Tutorial.kt`, `map/RoadNetwork.kt`.
4. `building/Maintenance.kt` — полный порт (один файл).
5. `mvn compile` до зелёной сборки; маркер
   `original/src/building/maintenance.done`.
6. После выполнения — архивация change (`openspec archive`).

Откат: удалить `Maintenance.kt` и четыре новых файла-заглушки, откатить
добавления в семи существующих файлах (git), удалить маркер.

## Open Questions

Нет.