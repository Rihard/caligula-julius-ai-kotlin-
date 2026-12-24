# Proposal

## Why

Восьмой модуль конвертации исходного кода игры Julius (C, папка `original/`) на Kotlin. Модуль предупреждений размещения — `original/src/building/construction_warning.c` (296 строк) + `construction_warning.h` (4 публичные функции) — «мягкие» подсказки игроку при размещении здания: в отличие от жёстких проверок `building/construction_building.c` (которые блокируют размещение и возвращают 0), этот модуль только показывает предупреждения через `city_warning_show` (дорога, вода, работники, рынок, казармы, оружие, стена, ресурсы для мастерских, еда, резервуар). Вызывается из `building/construction_building.c:605` (`check_all` — уже портирован, `ConstructionBuilding.kt:709`) и из `building/construction.c` (`reset`, `check_food_stocks`, `check_reservoir` — не портированы). Логика модуля — 17 статических хелперов вида «проверь условие → покажи warning», каждый потребляет по 1–3 внешние функции; ключевая особенность — файловое состояние `static int has_warning`: показывается не более одного предупреждения за вызов (первое сработавшее «съедает» остальные). В Kotlin файл `ConstructionWarning.kt` уже есть, но это **заглушка** (KDoc: «реализация `building/construction_warning.c` ещё не перенесена», единственная функция `buildingConstructionWarningCheckAll` с пустым телом) — случай требования 2 задачи: переписать. Из 19 внешних зависимостей модуля в Kotlin уже есть 6 функций (`cityWarningShow`, `buildingIsFort`, `buildingCountActive`, `ModelRegistry.modelGetBuilding`, `mapGridOffset`, `mapTerrainIs`) и оба enum (`BuildingType` — все 30 используемых типов, `ResourceType` — все 9 используемых ресурсов); недостающие 13 функций в 9 файлах и 28 констант (26 `WARNING_*` из `city/warning.h`, `TERRAIN_RESERVOIR_RANGE` из `map/terrain.h`, `TRADE_STATUS_IMPORT` из `city/constants.h`). Значит, задача в основном про заглушки зависимостей и константы.

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/building/ConstructionWarning.kt` (сейчас заглушка): перенести 4 публичные функции (`buildingConstructionWarningReset`, `buildingConstructionWarningCheckFoodStocks`, `buildingConstructionWarningCheckReservoir`, `buildingConstructionWarningCheckAll`) и 17 статических хелперов (`show`, `checkRoadAccess`, `checkWater`, `checkWorkers`, `checkMarket`, `checkBarracks`, `checkWeaponsAccess`, `checkWall`, `checkActorAccess`, `checkGladiatorAccess`, `checkLionAccess`, `checkCharioteerAccess`, `checkIronAccess`, `checkVinesAccess`, `checkOlivesAccess`, `checkTimberAccess`, `checkClayAccess`) из `original/src/building/construction_warning.c`/`.h` в один Kotlin-файл (содержимое `.c` и `.h` — в одном файле), по методологии скилла `convert-c-to-kotlin`. Файл существует как заглушка → переписывается целиком (требование 2 задачи).
- Файловое состояние `static int has_warning` → файловый `private var hasWarning = 0` (конвенция module-conventions: «один static-скаляр → файловый private var»).
- Добавить константы: `city/Warning.kt` — 26 `WARNING_*` (`WARNING_ROAD_ACCESS_NEEDED(11)`, `WARNING_WORKERS_NEEDED(17)`, `WARNING_MORE_FOOD_NEEDED(18)`, `WARNING_BUILD_MARKET(19)`, `WARNING_IRON_NEEDED(26)`, `WARNING_VINES_NEEDED(27)`, `WARNING_OLIVES_NEEDED(28)`, `WARNING_CLAY_NEEDED(29)`, `WARNING_TIMBER_NEEDED(30)`, `WARNING_OPEN_TRADE_TO_IMPORT(31)`, `WARNING_TRADE_IMPORT_RESOURCE(32)`, `WARNING_BUILD_IRON_MINE(33)`, `WARNING_BUILD_VINES_FARM(34)`, `WARNING_BUILD_OLIVE_FARM(35)`, `WARNING_BUILD_CLAY_PIT(36)`, `WARNING_BUILD_TIMBER_YARD(37)`, `WARNING_WATER_PIPE_ACCESS_NEEDED(38)`, `WARNING_PLACE_RESERVOIR_NEXT_TO_WATER(39)`, `WARNING_CONNECT_TO_RESERVOIR(40)`, `WARNING_SENTRIES_NEED_WALL(41)`, `WARNING_BUILD_BARRACKS(42)`, `WARNING_WEAPONS_NEEDED(43)`, `WARNING_BUILD_ACTOR_COLONY(44)`, `WARNING_BUILD_GLADIATOR_SCHOOL(45)`, `WARNING_BUILD_LION_HOUSE(46)`, `WARNING_BUILD_CHARIOT_MAKER(47)`); `map/Terrain.kt` — `TERRAIN_RESERVOIR_RANGE(0x80)`; `city/Constants.kt` (новый) — `TRADE_STATUS_IMPORT(1)` (значения сверены с `original/src/city/warning.h:11–45`, `map/terrain.h:14`, `city/constants.h:55`).
- Добавить map/city/empire/scenario-заглушки зависимостей (все — **заглушки** до переноса соответствующих C-модулей; один C-модуль — один Kotlin-файл):
  - `city/Labor.kt` (новый) — `cityLaborWorkersNeeded()`;
  - `city/Population.kt` — `cityPopulation()`;
  - `city/Resource.kt` — `cityResourceCount(resource)`, `cityResourceTradeStatus(resource)`, `cityResourceFoodPercentageProduced()`;
  - `map/Grid.kt` — `mapGridDelta(x, y)` — чистая арифметика `y * GRID_SIZE + x` (`map/grid.c:67–70`), переносится реально (прецедент `GridAreaResult` в change `convert-building-construction-clear`);
  - `map/Terrain.kt` — `mapTerrainIsAdjacentToWall(x, y, size)`;
  - `map/RoadAccess.kt` (новый) — `mapHasRoadAccess(x, y, size, road)`, `mapHasRoadAccessHippodrome(x, y, road)` (параметр `map_point *road` → `MapPoint?`, вызывается с `0`/`null`);
  - `building/Count.kt` — `buildingCountIndustryActive(resource)`;
  - `empire/City.kt` (новый, первый файл пакета `empire`) — `empireCanProduceResource(resource)`, `empireCanImportResource(resource)`;
  - `scenario/Property.kt` (новый, первый файл пакета `scenario`) — `scenarioPropertyRomeSuppliesWheat()`.
- Уже есть в Kotlin и используется как есть: `cityWarningShow` (`city/Warning.kt:63`), `buildingIsFort` (`Building.kt:936`), `buildingCountActive` (`Building.kt:1072`, заглушка), `ModelRegistry.modelGetBuilding` (`Model.kt`, заглушка, `laborers = 0`), `mapGridOffset` (`Grid.kt`, заглушка), `mapTerrainIs` (`Terrain.kt`, заглушка); enum `BuildingType` (`building/Type.kt` — все используемые типы: `SMALL_STATUE`…`LARGE_STATUE`, `FOUNTAIN`, `WELL`, `RESERVOIR`, `GATEHOUSE`, `TRIUMPHAL_ARCH`, `HOUSE_VACANT_LOT`, `FORT`, `FORT_LEGIONARIES`, `FORT_JAVELIN`, `FORT_MOUNTED`, `WAREHOUSE`, `HIPPODROME`, `BATHHOUSE`, `GRANARY`, `MARKET`, `BARRACKS`, `TOWER`, `THEATER`, `AMPHITHEATER`, `COLOSSEUM`, `CHARIOT_MAKER`, `ACTOR_COLONY`, `GLADIATOR_SCHOOL`, `LION_HOUSE`, `WEAPONS_WORKSHOP`, `WINE_WORKSHOP`, `OIL_WORKSHOP`, `FURNITURE_WORKSHOP`, `POTTERY_WORKSHOP`), `ResourceType` (`city/Resource.kt` — `WEAPONS`, `IRON`, `VINES`, `WINE`, `OLIVES`, `OIL`, `TIMBER`, `FURNITURE`, `CLAY`, `POTTERY`), `MapPoint` (`map/Point.kt`), `GRID_SIZE(162)` (`map/Grid.kt`).
- Хорошая KDoc-документация каждой функции, класса и переменной.
- Проверка компиляции (`mvn compile`) как единственная проверка корректности — тесты на этом этапе не пишутся.
- Маркер обработки: пустой файл `original/src/building/construction_warning.done` рядом с C-исходником. Если маркер уже существует — задача прерывается с сообщением (проверено: сейчас его нет).

## Capabilities

### New Capabilities

- `building-construction-warning`: предупреждения размещения здания — набор «мягких» проверок (дорога, вода/резервуар, работники, рынок, казармы, оружие, стена, доступность ресурсов для пяти мастерских, продовольствие, резервуар), из которых показывается не более одного предупреждения за вызов (флаг `hasWarning`); сброс флага; отдельные проверки продовольствия и резервуара для кода размещения.

### Modified Capabilities

<!-- Нет: в openspec/specs/ пока building-animation, building-barracks, building-clone,
     building-construction-building, building-construction-clear, building-construction-routed,
     building-core, building-state-serialization. Единственное упоминание — сценарий
     «Вызов предупреждений» в building-construction-building («вызывается buildingConstructionWarningCheckAll
     перед созданием здания»): сигнатура и место вызова не меняются, меняется только тело
     заглушки внутри модуля. Требование building-construction-building не меняется. -->

## Impact

- Код: переписанный `building/ConstructionWarning.kt` в `src/main/kotlin/com/bsl90/exp/julius/building/`; расширение `city/Warning.kt` (+26 констант), `city/Population.kt` (+1 функция), `city/Resource.kt` (+3), `map/Grid.kt` (+1 функция, реальная реализация), `map/Terrain.kt` (+1 константа, +1 функция), `building/Count.kt` (+1); новые файлы-заглушки `city/Labor.kt`, `city/Constants.kt`, `map/RoadAccess.kt`, `empire/City.kt` (первый файл пакета `empire`), `scenario/Property.kt` (первый файл пакета `scenario`).
- Оригинальный код: только новый пустой файл-маркер `original/src/building/construction_warning.done` (единственное изменение в `original/`).
- Зависимости: нет новых; сборка Maven (`pom.xml`), Kotlin.
- Вызывающий C-код: `building/construction_building.c:605` (`check_all` — уже портирован в `ConstructionBuilding.kt:709`, заработает по-настоящему после переписывания) и `building/construction.c` (`reset` — строка 565, `check_food_stocks` — строка 112, `check_reservoir` — строка 665; модуль `construction.c` ещё не портирован).
- Процесс: восьмой модуль конвертации после `animation`, `barracks`, `building_state`, `building`, `clone`, `construction_building`, `construction_clear` и `construction_routed` (все — архивные changes `convert-building-*`).