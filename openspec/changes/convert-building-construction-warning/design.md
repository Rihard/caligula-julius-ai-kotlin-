# Design

## Context

Модуль `original/src/building/construction_warning.c` (296 строк) + `construction_warning.h` (4 публичные функции: `building_construction_warning_reset`, `building_construction_warning_check_food_stocks`, `building_construction_warning_check_reservoir`, `building_construction_warning_check_all`) — восьмой модуль конвертации C → Kotlin после `animation`, `barracks`, `building_state`, `building`, `clone`, `construction_building`, `construction_clear`, `construction_routed` (архивные changes). Методология переноса задана скиллом `convert-c-to-kotlin` (`.agents/skills/convert-c-to-kotlin/`): type-mapping, module-conventions, stubs-and-markers. Сборка — Maven (`pom.xml`), Kotlin JVM. Мотивация — см. proposal.md.

Состояние зависимостей на момент планирования (проверено по коду, не по документации):

- **Уже есть в Kotlin:** `cityWarningShow` (`city/Warning.kt:63`), `buildingIsFort` (`Building.kt:936`), `buildingCountActive` (`Building.kt:1072`, заглушка), `ModelRegistry.modelGetBuilding` (`Model.kt:33`, заглушка, `laborers = 0`), `mapGridOffset` (`Grid.kt:81`, заглушка), `mapTerrainIs` (`Terrain.kt:221`, заглушка); enum `BuildingType` (`building/Type.kt` — все 30 используемых типов присутствуют), `ResourceType` (`city/Resource.kt` — все используемые ресурсы: `WEAPONS(13)`, `IRON(9)`, `VINES(5)`, `WINE(7)`, `OLIVES(4)`, `OIL(8)`, `TIMBER(10)`, `FURNITURE(14)`, `CLAY(11)`, `POTTERY(15)`); `MapPoint` (`map/Point.kt`); `GRID_SIZE(162)` (`map/Grid.kt:20`).
- **Нет (13 функций):** `cityLaborWorkersNeeded` (`city/labor.h:15`), `cityPopulation` (`city/population.h:4`), `cityResourceCount` (`city/resource.h:12`), `cityResourceFoodPercentageProduced` (`city/resource.h:24`), `cityResourceTradeStatus` (`city/resource.h:31`), `mapGridDelta` (`map/grid.h:38`), `mapTerrainIsAdjacentToWall` (`map/terrain.h:70`), `mapHasRoadAccess` (`map/road_access.h:6`), `mapHasRoadAccessHippodrome` (`map/road_access.h:8`), `buildingCountIndustryActive` (`building/count.h:37`), `empireCanProduceResource` (`empire/city.h:34`), `empireCanImportResource` (`empire/city.h:28`), `scenarioPropertyRomeSuppliesWheat` (`scenario/property.h:50`).
- **Нет (константы):** 26 `WARNING_*` (`city/warning.h:11–45`: `ROAD_ACCESS_NEEDED(11)`, `WORKERS_NEEDED(17)`, `MORE_FOOD_NEEDED(18)`, `BUILD_MARKET(19)`, `IRON_NEEDED(26)`, `VINES_NEEDED(27)`, `OLIVES_NEEDED(28)`, `CLAY_NEEDED(29)`, `TIMBER_NEEDED(30)`, `OPEN_TRADE_TO_IMPORT(31)`, `TRADE_IMPORT_RESOURCE(32)`, `BUILD_IRON_MINE(33)`, `BUILD_VINES_FARM(34)`, `BUILD_OLIVE_FARM(35)`, `BUILD_CLAY_PIT(36)`, `BUILD_TIMBER_YARD(37)`, `WATER_PIPE_ACCESS_NEEDED(38)`, `PLACE_RESERVOIR_NEXT_TO_WATER(39)`, `CONNECT_TO_RESERVOIR(40)`, `SENTRIES_NEED_WALL(41)`, `BUILD_BARRACKS(42)`, `WEAPONS_NEEDED(43)`, `BUILD_ACTOR_COLONY(44)`, `BUILD_GLADIATOR_SCHOOL(45)`, `BUILD_LION_HOUSE(46)`, `BUILD_CHARIOT_MAKER(47)`), `TERRAIN_RESERVOIR_RANGE(0x80)` (`map/terrain.h:14`), `TRADE_STATUS_IMPORT(1)` (`city/constants.h:55`).
- **Маркер:** `original/src/building/construction_warning.done` отсутствует — конвертация не прерывается (требование 8 задачи).
- **`ConstructionWarning.kt`** существует как **заглушка** (единственная функция `buildingConstructionWarningCheckAll` с пустым телом, KDoc: «реализация `building/construction_warning.c` ещё не перенесена») — случай требования 2 задачи: переписать целиком. Вызывающий код: `ConstructionBuilding.kt:709` (`buildingConstructionWarningCheckAll(type, x, y, size)`) — сигнатура сохраняется, вызывающий код не меняется.

## Goals / Non-Goals

**Goals:**
- Семантически точный перенос 4 публичных функций и 17 статических хелперов с сохранением порядка ветвей, порядка вызовов в `checkAll`, magic number и семантики флага `has_warning`.
- Заглушки зависимостей (13 функций в 9 файлах) и недостающие константы (28) — ровно тем объёмом, который требует construction_warning.c.
- Компилируемый проект + маркер `construction_warning.done`.

**Non-Goals:**
- Тесты (достаточно успешной компиляции — явное требование задачи).
- Реализация 12 C-модулей-зависимостей (`city/labor.c`, `city/population.c`, `city/resource.c`, `map/terrain.c`, `map/road_access.c`, `building/count.c`, `empire/city.c`, `scenario/property.c` и т.д.) — только функции-заглушки (кроме чистой арифметики `map_grid_delta`).
- Перенос вызывающего кода `building/construction.c` (`reset`, `check_food_stocks`, `check_reservoir`).
- Изменения C-кода в `original/` (кроме пустого файла-маркера).
- Полное портирование enum `resource_trade_status` / `warning_type` (только 1 + 26 констант, читаемых construction_warning.c).

## Decisions

1. **Один Kotlin-файл `ConstructionWarning.kt` — переписывается целиком.** Файл существует как заглушка (требование 2 задачи). `.c` и `.h` → один `ConstructionWarning.kt` в пакете `com.bsl90.exp.julius.building` (требование 5 задачи): 4 публичные функции — public top-level fun; 17 хелперов (`show`, `checkRoadAccess`, `checkWater`, `checkWorkers`, `checkMarket`, `checkBarracks`, `checkWeaponsAccess`, `checkWall`, `checkActorAccess`, `checkGladiatorAccess`, `checkLionAccess`, `checkCharioteerAccess`, `checkIronAccess`, `checkVinesAccess`, `checkOlivesAccess`, `checkTimberAccess`, `checkClayAccess`) — private top-level fun (аналог `static` в C). Порядок объявлений — как в C-файле: `hasWarning`, `reset`, `show`, хелперы в порядке C, затем `checkAll`, `checkFoodStocks`, `checkReservoir`.
   - Альтернатива: object-неймспейс. Отклонена: конвенция проекта — top-level функции (прецедент `ConstructionBuilding.kt`, `Clone.kt`, `Barracks.kt`).
2. **`static int has_warning` → файловый `private var hasWarning = 0`.** Конвенция module-conventions: «один static-скаляр → файловый private var». Семантика: флаг живёт на уровне файла (как translation unit в C), сбрасывается только `reset`.
   - Альтернатива: `private object WarningState`. Отклонена: object предписан для *struct-группы* связанных полей; здесь один скаляр.
3. **`map_grid_delta` → реальная реализация.** Чистая арифметика `y * GRID_SIZE + x` (`map/grid.c:67–70`), `GRID_SIZE(162)` уже есть в `map/Grid.kt` — переносится реально по правилу stubs-and-markers («чистая арифметика» в файле-заглушке; прецедент `GridAreaResult` в change `convert-building-construction-clear`). Остальные 12 зависимостей — заглушки.
   - Альтернатива: заглушка `= 0`. Отклонена: нормализация смещений — тривиальная чистая функция; `checkWater` использует `mapGridOffset + mapGridDelta(dx, dy)` для соседей, и нулевая дельта сломала бы даже заглушечную логику (все три «соседние» клетки совпали бы с главной).
4. **Enum-параметры и возвращаемые значения → `Int` + `const val`.** Прецедент проекта: `city/warning.h` (typedef enum) → `const val WARNING_*` + `cityWarningShow(type: Int)` в `city/Warning.kt`. Аналогично: 26 `WARNING_*` → `const val` в `city/Warning.kt`; `TRADE_STATUS_IMPORT(1)` → `const val` в `city/Constants.kt`; `cityResourceTradeStatus(resource: Int): Int` (C-enum `resource_trade_status` → Int, правило «Int везде»); `mapHasRoadAccess(x, y, size, road: MapPoint?)` — C-параметр `map_point *road` вызывается с `0` (NULL) → nullable `MapPoint?` (тип уже есть в `map/Point.kt`).
   - Альтернатива A: `enum class WarningType`. Отклонена: нужны 26 значений из ~65; enum-владелец (`city/warning.c`) не переносится; прецедент warning-констант — `const val`.
   - Альтернатива B: опустить параметр `road` у `mapHasRoadAccess`. Отклонена: правило stubs-and-markers — «сигнатура совпадает с C-заголовком до последнего параметра».
5. **Константы — в файлы-владельцы C-модулей:**
   - 26 `WARNING_*` → `city/Warning.kt` (уже содержит 6 `WARNING_*` — тот же паттерн `const val` с KDoc).
   - `TERRAIN_RESERVOIR_RANGE(0x80)` → `map/Terrain.kt` (уже содержит константы рельефа).
   - `TRADE_STATUS_IMPORT(1)` → `city/Constants.kt` (новый файл — порт header-only модуля `city/constants.h`; C-владелец константы).
   - Значения сверены с `original/src/city/warning.h:11–45`, `map/terrain.h:14`, `city/constants.h:55`.
   - Альтернатива: `TRADE_STATUS_IMPORT` в `city/Resource.kt` (тематически близко к торговле ресурсами). Отклонена: конвенция — константа живёт в файле своего C-модуля-владельца; `city/constants.h` — отдельный модуль.
6. **Заглушки зависимостей — по одному файлу на C-модуль (правило stubs-and-markers), 9 файлов:**
   - Существующие (дополняются на месте): `city/Population.kt` (+`cityPopulation`), `city/Resource.kt` (+`cityResourceCount`, `cityResourceTradeStatus`, `cityResourceFoodPercentageProduced`), `map/Grid.kt` (+`mapGridDelta` — реальная реализация), `map/Terrain.kt` (+`TERRAIN_RESERVOIR_RANGE`, +`mapTerrainIsAdjacentToWall`), `building/Count.kt` (+`buildingCountIndustryActive`).
   - Новые файлы-заглушки: `city/Labor.kt` (`cityLaborWorkersNeeded`), `map/RoadAccess.kt` (`mapHasRoadAccess`, `mapHasRoadAccessHippodrome`), `city/Constants.kt` (`TRADE_STATUS_IMPORT`), `empire/City.kt` (`empireCanProduceResource`, `empireCanImportResource` — первый файл пакета `empire`), `scenario/Property.kt` (`scenarioPropertyRomeSuppliesWheat` — первый файл пакета `scenario`).
   - Каждая заглушка — с KDoc: слово **заглушка**, имя C-файла реальной реализации, что делает C, последствия (см. риск 1).
   - Альтернатива: положить все заглушки в `ConstructionWarning.kt` рядом с потребителем. Отклонена: конвенция — заглушка живёт в файле своего C-модуля (прецеденты `ConstructionBuilding.kt`, `Clone.kt`).
7. **Возвращаемые значения заглушек — «предикаты-гейты пропускают, счётчики/остатки — ноль, статус — NONE»:**
   - `cityLaborWorkersNeeded()` → 0 («работников не нужно» — `0 >= 10` ложно, `WARNING_WORKERS_NEEDED` не показывается; хотя ветка и так мертва: `ModelRegistry.modelGetBuilding` → `laborers = 0`);
   - `cityPopulation()` → 0 («населения нет» — `0 >= 200` ложно, продовольственное предупреждение не показывается);
   - `cityResourceCount(resource)` → 0 («ресурс не накоплен» — как в нетронутом городе: предупреждения о ресурсах срабатывают);
   - `cityResourceTradeStatus(resource)` → 0 (`TRADE_STATUS_NONE` — «торговли нет»; при заглушке `empireCanImportResource` → 0 ветка до сравнения статуса не доходит);
   - `cityResourceFoodPercentageProduced()` → 0 («ничего не производится» — ветка недостижима из-за `cityPopulation()` → 0);
   - `mapTerrainIsAdjacentToWall(x, y, size)` → 0 («стена не примыкает» — башня получает `WARNING_SENTRIES_NEED_WALL`);
   - `mapHasRoadAccess(x, y, size, road)` → 0 («дороги нет» — как в нетронутом городе: `WARNING_ROAD_ACCESS_NEEDED` срабатывает);
   - `mapHasRoadAccessHippodrome(x, y, road)` → 0 (аналогично для ипподрома);
   - `buildingCountIndustryActive(resource)` → 0 («добывающих зданий нет» — предупреждения о сырье срабатывают);
   - `empireCanProduceResource(resource)` → 0 («производить нельзя» — ветка импорта);
   - `empireCanImportResource(resource)` → 0 («импортировать нельзя» — `WARNING_OPEN_TRADE_TO_IMPORT`);
   - `scenarioPropertyRomeSuppliesWheat()` → 0 («Рим не поставляет пшеницу» — ветка недостижима из-за `cityPopulation()` → 0).
   - Последствия фиксируются в KDoc каждой заглушки.
8. **Сохранение странностей оригинала** (пометить в KDoc `ConstructionWarning.kt`):
   - `check_road_access`: ветка `BUILDING_WAREHOUSE` повторяет **тот же самый вызов** `map_has_road_access(x, y, size, 0)`, что и первая ветка — мёртвый код (если первый вызов вернул 0, второй идентичный тоже вернёт 0); сохранена как есть;
   - `show` не проверяет `has_warning` — гейт стоит только на входе каждой проверки; поэтому проверки ресурсов мастерских показывают **два** предупреждения подряд (основное + совет), а не одно;
   - `check_water`: термы проверяют только три соседние клетки `(1, 0)`, `(0, 1)`, `(1, 1)` — не все восемь соседей;
   - `check_reservoir`: `building_count_active(RESERVOIR) != 0` → «подключай к существующему», иначе «ставь рядом с водой» (логика инвертирована относительно названия предупреждений);
   - `check_all` вызывает `check_food_stocks` **первым**, хотя публичная функция определена в C-файле ниже — в Kotlin forward reference допустим, порядок объявления сохраняем по C-файлу;
   - `check_workers`: при заглушке `ModelRegistry.modelGetBuilding` (`laborers = 0`) проверка мертва до переноса `building/model.c` — зафиксировать в KDoc.
9. **Верификация — `mvn compile`.** Единственный критерий приёмки (требование 6 задачи). Тесты отложены до отдельного прохода.

## Risks / Trade-offs

- [Все заглушки → 0/«пропуск»: большинство проверок срабатывают на любом размещении (`cityResourceCount` → 0, `buildingCountIndustryActive` → 0, `mapHasRoadAccess` → 0)] → принятый trade-off этапа: `cityWarningShow` — существующая заглушка с пустым телом, так что предупреждения нигде не показываются; `hasWarning`-семантика и порядок проверок сохраняются и заработают по-настоящему после переноса зависимостей. Фиксируется в KDoc каждой заглушки.
- [`checkWorkers` мертва до переноса `building/model.c` (`laborers = 0` у `ModelRegistry`)] → зафиксировано в KDoc `checkWorkers`; поведение совпадает с C-заглушкой модели.
- [Два новых пакета (`empire`, `scenario`) — по одному файлу-заглушке] → допустимо правилом скилла («новые файлы — только заглушки зависимостей и маркер `.done`»); C-пакет → Kotlin-пакет один-к-одному (`empire/city.c` → `empire/City.kt`, `scenario/property.c` → `scenario/Property.kt`).
- [`city/Constants.kt` — новый файл ради одной константы `TRADE_STATUS_IMPORT`] → допустимо: конвенция «один C-модуль — один файл», владелец `city/constants.h`; остальные члены enum (`TRADE_STATUS_NONE`, `TRADE_STATUS_EXPORT`, `advisor_type` и т.д.) будут добавлены при переносе соответствующих модулей.
- [`hasWarning` — файловый mutable var → состояние переживает вызовы] → в C `static int` живёт так же долго, как translation unit; семантика сохранена намеренно (сброс — только через `reset`).
- [Переписанный `ConstructionWarning.kt` меняет поведение `ConstructionBuilding.kt:709` (заглушка → реальная логика)] → вызывающий код не меняется (сигнатура та же); побочный эффект — вызовы `cityWarningShow` (заглушка) и чтение заглушек; риск только компиляционный, снимается `mvn compile`.
- [Маркер `construction_warning.done` поставлен раньше времени] → ставится только после успешного `mvn compile` (последний шаг).

## Workflow follow-up

- После ревью: `openspec validate convert-building-construction-warning --strict`, затем архивация change (`openspec-archive-change`) — спека `building-construction-warning` уйдёт в `openspec/specs/`.