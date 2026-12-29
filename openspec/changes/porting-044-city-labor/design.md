# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/labor.c` (513 строк) + `city/labor.h` (38 строк):**
- `labor.h:4–10` — typedef-структура `labor_category_data` (5 полей:
  `workers_needed`, `workers_allocated`, `buildings`, `priority`,
  `total_houses_covered`);
- `labor.h:12–36` — 16 объявлений публичных функций;
- `labor.c:13` — `#define MAX_CATS 10`;
- `labor.c:15–25` — file-local enum `labor_category` (9 значений 0–8);
- `labor.c:27–41` — `static const int CATEGORY_FOR_BUILDING_TYPE[130]`
  (тип здания → категория или `-1`);
- `labor.c:43–56` — `static struct { labor_category category; int workers; }
  DEFAULT_PRIORITY[MAX_CATS]` (9 инициализированных записей);
- `labor.c:58–131` — 12 публичных функций (геттеры, ставка, ставка Rome,
  геттер категории, расчёт работников);
- `labor.c:133–442` — 9 static-хелперов (`is_industry_disabled`,
  `should_have_workers`, `calculate_workers_needed_per_category`,
  `allocate_workers_to_categories`, `check_employment`,
  `set_building_worker_weight`, `allocate_workers_to_water`,
  `allocate_workers_to_non_water_buildings`, `allocate_workers_to_buildings`);
- `labor.c:312` — function-local static `start_building_id` внутри
  `allocate_workers_to_water`;
- `labor.c:444–513` — 4 публичные функции (`allocate_workers`, `update`,
  `set_priority`, `max_selectable_priority`);
- `#include`: `city/labor.h` (собственный заголовок), `building/building.h`,
  `building/model.h`, `city/data_private.h`, `city/message.h`,
  `city/population.h`, `core/calc.h`, `core/random.h`, `game/time.h`,
  `scenario/property.h`.

**Зависимости — что уже есть (проверено поиском по `src/main/kotlin`):**
- глобал `cityData` — `city/DataPrivate.kt:1777`; подструктура `labor`
  (`CityDataLabor`, `DataPrivate.kt:707–733`, поле `labor` — `1722`): все 8
  полей + `categories: Array<LaborCategoryData>` (10 ячеек) — полный порт,
  change 034; подструктура `population` (`DataPrivate.kt:1719`) с полями
  `percentagePlebs` (`656`) и `workingAge` (`593`); подструктура `resource`
  (`DataPrivate.kt:1749`) с `mothballed: IntArray` (`1235`);
- тип `LaborCategoryData` — в переносимом файле `city/Labor.kt` (добавлен при
  заглушке; `DataPrivate.kt:733` ссылается на него в типе поля `categories`);
- `buildingGet(id)` — `building/Building.kt:678`; `MAX_BUILDINGS` —
  `Building.kt:60`; поля `Building`: `type` (`BuildingType`), `state` (`Int`),
  `outputResourceId`, `housesCovered`, `laborCategory`,
  `percentageHousesCovered`, `numWorkers`, `prevPartBuildingId` —
  `Building.kt:92–249`;
- `BuildingState.IN_USE` — `building/BuildingState.kt` (enum, `value = 1`);
- `BuildingType.HIPPODROME(32)`, `WHEAT_FARM(100)`, `POTTERY_WORKSHOP(114)` —
  `building/Type.kt:140,344,386`;
- `ModelRegistry.modelGetBuilding(type)` — `building/Model.kt:369`;
  `ModelBuilding.laborers` — `Model.kt:67` (реестр — заглушка с `laborers = 0`
  до переноса `building/model.c`, существующее состояние);
- `Calc.calcPercentage` — `core/Calc.kt:16` (object `Calc`, заглушка → 0);
  `calcBound` — `Calc.kt:134` (top-level, заглушка → value);
  `calcAdjustWithPercentage` — `Calc.kt:156` (top-level, заглушка → value).

**Зависимостей, которых нет (5 функций в 5 файлах-владельцах):**
- `random_byte_alt` — `core/random.h:38` (`int8_t`, C `core/random.c:62–65` —
  `data.random2_7bit`); в `core/Random.kt` есть только `randomByte`;
- `game_time_year` — `game/time.h:24` (C `game/time.c:35–38` — `data.year`);
  в `game/Time.kt` только `gameTimeDay`/`gameTimeMonth`;
- `scenario_property_start_year` — `scenario/property.h:48` (C
  `scenario/property.c:106–109` — `scenario.start_year`); в
  `scenario/Property.kt` — 10 других функций, этой нет;
- `city_population_people_of_working_age` — `city/population.h:41` (C
  `city/population.c:205–211` — сумма децениев 2–4 из `at_age`); в
  `city/Population.kt` — 12 других функций, этой нет;
- `city_message_post_with_message_delay` — `city/message.h:170` (C
  `city/message.c:212–229` — задержка по категории через `data.message_delay`,
  спецслучай fishing/no-working-dock через `message_count` (баг оригинала),
  публикация через `city_message_post`); в `city/Message.kt` есть
  `cityMessagePostWithPopupDelay` (другая сигнатура — `message.h:168`) и
  ~60 констант `MESSAGE_*`, но не `MESSAGE_CAT_WORKERS_NEEDED` (8,
  `message.h:12`, член enum `message_category`) и не `MESSAGE_WORKERS_NEEDED`
  (37, `message.h:65`, член enum `message_type`).

**Существующее состояние `city/Labor.kt`:** файл — заглушка (KDoc файла:
«Работники города — порт `city/labor.c` (+ `city/labor.h`)»):
`LaborCategoryData` перенесён полностью (сверено построчно с `labor.h:4–10` —
5 полей, все `var: Int = 0`), `cityLaborWorkersNeeded` (возврат 0) и
`cityLaborCalculateWorkers` (no-op) помечены **заглушкой**. Остальные 14
публичных функций и 9 static-хелперов отсутствуют. Маркер
`original/src/city/labor.done` отсутствует.

**Потребители:** Kotlin-потребители существующих заглушек —
`building/ConstructionWarning.kt:212` (`cityLaborWorkersNeeded` в условии
`>= 10` для `WARNING_WORKERS_NEEDED`) и `building/HousePopulation.kt:118`
(`cityLaborCalculateWorkers` в `housePopulationUpdateMigration`); имена
функций сохраняются, правок не требуют. C-потребители (не портированы) —
13 файлов: `graphics/tooltip.c`, `figure/phrase.c`, `window/advisor/labor.c`,
`window/advisor/chief.c`, `window/labor_priority.c`,
`window/building/common.c`, `window/advisors.c`,
`building/construction_warning.c`, `building/house_population.c`,
`game/tick.c`, `widget/sidebar/extra.c`, `widget/city_without_overlay.c`,
`scenario/random_event.c`.

**Устаревший KDoc (не правится):** `city/DataPrivate.kt:692` — «Заполняется
модулем `city/labor.c` (не перенесён)» у `CityDataLabor`; файл не называется
в запросе и не является заглушкой (правило «меняй только названные файлы»,
stubs-and-markers.md п.4).

## Goals / Non-Goals

**Goals:**
- Точный перенос `city/labor.c` + `city/labor.h` в один файл `city/Labor.kt`:
  `MAX_CATS`, тип `LaborCategoryData`, enum `LaborCategory`, таблицы
  `CATEGORY_FOR_BUILDING_TYPE` и `DEFAULT_PRIORITY`, `startBuildingId`,
  16 публичных top-level `fun` + 9 `private fun` в C-порядке;
- дословное сохранение C-логики (циклы по 9 категорий при `MAX_CATS = 10`,
  redundant-ветви сенаторского задержки, ротация водных зданий через
  `start_building_id`, двупроходное распределение не-водных зданий) с
  пометками в KDoc;
- 5 заглушек зависимостей в файлах-владельцах + 2 константы в `city/Message.kt`;
- `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реализация C-потребителей (13 файлов `window/`, `widget/`, `game/tick.c`
  и др.) — не портированы;
- Перенос `city/data_private.h` целиком — подструктуры `labor`, `population`,
  `resource` уже есть;
- Правка устаревшего KDoc `city/DataPrivate.kt:692` — файл не называется в
  запросе;
- Правки `building/ConstructionWarning.kt` и `building/HousePopulation.kt` —
  имена функций сохраняются.

## Decisions

### D1: `Labor.kt` — переписываемый файл, имена функций сохраняются

`city/Labor.kt` существует и помечен заглушкой (правило задачи 2:
«перепиши»). Файл переписывается по скиллу `convert-c-to-kotlin`: KDoc
файла-заголовка → константы → типы → static-состояние → функции в C-порядке.
Существующие `cityLaborWorkersNeeded` и `cityLaborCalculateWorkers` заменяются
реальными реализациями под теми же именами — их вызывают
`building/ConstructionWarning.kt:212` и `building/HousePopulation.kt:118`,
поэтому переименование потребовало бы правок чужих файлов. Альтернатива —
удалить файл и создать заново: отклонена — лишний diff без выгоды.

### D2: Порядок объявлений — точный C-порядок `labor.c`

KDoc файла-заголовка → `MAX_CATS` → `LaborCategoryData` (тип из `.h`) →
`LaborCategory` (enum из `.c`) → `CATEGORY_FOR_BUILDING_TYPE` →
`DEFAULT_PRIORITY` (+ приватный тип записи) → `startBuildingId` → 12 публичных
функций `labor.c:58–131` → 9 static-хелперов `labor.c:133–442` → 4 публичные
функции `labor.c:444–513` (правило «повторяй порядок C-файла»; static-хелперы
на своём месте в C-порядке — прецедент D2 change 042). Тип
`LaborCategoryData` сохраняется как есть (D7); KDoc файла и функций
переписываются — из KDoc уходят пометки «заглушка» и «не перенесены».

### D3: enum `labor_category` → `private enum class LaborCategory(val value: Int)`

Enum объявлен в `labor.c` (не в `.h`) — file-local, то есть `private`
(видимость как у C-`static`). Числовые значения 0–8 сохраняются (часть логики
сравнивает категории числом: `b.laborCategory = category`, таблицы). Члены —
без префикса `LABOR_CATEGORY_` (прецеденты: `BuildingState.IN_USE` для
`BUILDING_STATE_IN_USE`, `BuildingType.HIPPODROME` для `BUILDING_HIPPODROME`):
`INDUSTRY_COMMERCE`, `FOOD_PRODUCTION`, `ENGINEERING`, `WATER`, `PREFECTURES`,
`MILITARY`, `ENTERTAINMENT`, `HEALTH_EDUCATION`, `GOVERNANCE_RELIGION`.
Сравнения — через `.value` (прецедент D3 change 042:
`HouseLevel.LARGE_TENT.value`): C-код передаёт категорию как `int`
(`should_have_workers(building *b, int category, ...)`), поэтому параметры и
переменные остаются `Int`, а сравнение — `category == LaborCategory.WATER.value`.
Таблица `DEFAULT_PRIORITY` — `private val` массив записей
`private data class DefaultPriority(val category: LaborCategory, val workers:
Int)` (C-структура `{ labor_category category; int workers; }`,
`labor.c:44–47`); 9 инициализированных записей (10-й слот C-массива
`DEFAULT_PRIORITY[MAX_CATS]` не инициализирован и не читается — цикл
`p < 9`). `CATEGORY_FOR_BUILDING_TYPE` — `private val IntArray` (130 записей,
прецедент `building/Destruction.kt:69` `private val X_TILES = intArrayOf`).
Альтернатива — 9 `private const val` вместо enum: отклонена — правило
type-mapping.md «enum → enum class с value»; константы теряют связь с C-именами
членов.

### D4: `city_labor_category` возвращает ссылку (семантика C-указателя)

`city_labor_category` (`labor.c:120–123`) возвращает
`const labor_category_data *` — указатель на элемент `categories[10]`.
Kotlin-порт: `cityLaborCategory(category: Int): LaborCategoryData` возвращает
`cityData.labor.categories[category]` — элемент массива `data class`-ов
(ссылочный тип, копия не создаётся; type-mapping.md: «`struct*` на элемент
глобального массива — тот же `var`-объект `data class`»). Тот же паттерн —
`water_cat` внутри `allocate_workers_to_water` (`labor.c:313`). Альтернатива —
копия: отклонена — нарушает семантику C-указателя.

### D5: `start_building_id` — файловый `private var startBuildingId = 1`

Function-local static `allocate_workers_to_water` (`labor.c:312`) —
`private var startBuildingId = 1` на уровне файла (видимость как у C-`static`;
прецедент `building/Menu.kt:338` `private var changed = 1`). Ротация: скан
водных зданий начинается с `startBuildingId` (первое назначенное здание
предыдущего вызова), `buildings_to_skip` покрытых зданий пропускаются в
порядке скана; переносится дословно вместе с ветвью `else if (start_building_id)`
и сбросом в 0 перед циклом (`labor.c:325–326,336–345,351–354`).

### D6: Заглушки зависимостей — 5 функций в 5 файлах + 2 константы

Отсутствующие зависимости пишутся заглушками по правилу stubs-and-markers.md
(«отсутствие зависимости — норма»; зависимый модуль «заодно» не реализуется).
Каждая заглушка — в файле-владельце C-модуля, KDoc: слово **заглушка**, C-файл,
что делает C, последствия:
- `core/Random.kt`: `randomByteAlt(): Int` (C `core/random.c:62–65` —
  `data.random2_7bit`). Последствие: `randomByteAlt() & 3` = 0 — ставка Rome
  меняется на 1 (не 1–4) за вызов;
- `game/Time.kt`: `gameTimeYear(): Int` (C `game/time.c:35–38` — `data.year`).
  Последствие: 0 — условие сообщения `gameTimeYear() >=
  scenarioPropertyStartYear()` превращается в `0 >= 0` (истина при обоих
  заглушках);
- `scenario/Property.kt`: `scenarioPropertyStartYear(): Int` (C
  `scenario/property.c:106–109` — `scenario.start_year`). Последствие: 0 —
  сообщение о нехватке работников публикуется независимо от стартового года
  сценария;
- `city/Population.kt`: `cityPopulationPeopleOfWorkingAge(): Int` (C
  `city/population.c:205–211` — сумма децениев 2–4). Последствие: 0 →
  `workingAge = 0` → `workersAvailable = 0` — работники не распределяются до
  переноса `city/population.c`;
- `city/Message.kt`: `cityMessagePostWithMessageDelay(category: Int,
  usePopup: Int, messageType: Int, delay: Int)` (C `city/message.c:212–229`) +
  константы `MESSAGE_CAT_WORKERS_NEEDED = 8` (член enum `message_category`,
  `city/message.h:12`) и `MESSAGE_WORKERS_NEEDED = 37` (член enum
  `message_type`, `city/message.h:65`) — формат «`MESSAGE_X = N` — член
  C-enum» по прецеденту существующих констант файла (прецедент D5 change 042).
  Последствие: сообщение `MESSAGE_WORKERS_NEEDED` не публикуется.
Альтернатива — реализовать C-модули целиком: отклонена — правило
stubs-and-markers.md запрещает реализовывать зависимый модуль «заодно».
Каждая заглушка — в своём файле (правило «одна таска — один файл»).

### D7: Тип `LaborCategoryData` сохраняется как есть

`LaborCategoryData` — уже полный порт `labor.h:4–10` (сверено построчно:
5 полей, все `var: Int = 0`, C-порядок). При переписывании файл тип
сохраняется без изменений структуры; обновляется только KDoc (ссылки на
«не перенесённые» функции заменяются на актуальные). Альтернатива —
переписать тип заново: отклонена — идентичный результат при большем diff и
риске опечатки в 5 полях.

### D8: Дословный перенос C-логики с пометками в KDoc

Места, где C-код нетривиален и легко «улучшается» молча:
1. `allocate_workers_to_categories` (`labor.c:210–222`) — цикл приоритетов
   `p = 1..9` сканирует категории `c < 9`: категория 9 (существование —
   `MAX_CATS = 10`) не сканируется; round-robin — `p < 9` (9 записей
   `DEFAULT_PRIORITY`); накопление `workers_needed` — `i < 9`
   (`labor.c:254–257`). Переносится дословно (границы 9, не `MAX_CATS`);
2. `allocate_workers_to_categories` (`labor.c:224–251`) — round-robin с
   guard-счётчиком: `guard >= workers_available` — выход; внутренний `break`
   при `available <= 0`;
3. `check_employment` (`labor.c:269–275`) — redundant-ветви: обе ветки
   (`percentage < forSenate` и `percentage < forSenate + 5`) присваивают
   `forSenate = percentage`; иначе `forSenate += 5`, потолок 100. Переносится
   дословно (три ветки, не две), C-quirk — в KDoc;
4. `check_employment` (`labor.c:281–285`) — сообщение только при переходе
   `workers_needed` из 0 в >0 и `game_time_year() >=
   scenario_property_start_year()`;
5. `set_building_worker_weight` (`labor.c:290`) — `calc_percentage(100,
   buildings)` категории «вода»: при 0 водных зданий `calc_percentage`
   возвращает 0 (защита `total == 0`, `core/calc.c:8–16`);
6. `allocate_workers_to_water` (`labor.c:310–355`) — ротация через
   `startBuildingId` (D5): сброс в 0 перед циклом, ветка `else if` /
   `else` с назначением `workers_per_building`, сброс в 1 при 0 после цикла;
   `workers_per_building = 1` при `buildings_to_skip == buildings`;
7. `allocate_workers_to_non_water_buildings` (`labor.c:357–435`) — два
   прохода по зданиям; массив `category_workers_needed` после первого прохода
   переиспользуется как «остаток нераспределённых работников» (C-комментарий
   «watch out», `labor.c:399`); второй проход пропускает воду и
   категорию «военные» (`labor.c:415`);
8. `city_labor_set_priority` (`labor.c:463–486`) — четыре ветви сдвига
   (установка/снятие/понижение/повышение) с диапазонами `from_prio..to_prio`;
   цикл сдвига `i < 9` (категория 9 не сканируется);
9. `city_labor_max_selectable_priority` (`labor.c:503`) — счётчик
   приоритетов `i < 9`;
10. `city_labor_raise_wages_rome` (`labor.c:104`) — `random_byte_alt() & 3`
    → 1–4 (C `int8_t` → `Int`, правило «Int везде»);
11. `is_industry_disabled` (`labor.c:134`) — диапазон типа
    `BUILDING_WHEAT_FARM..BUILDING_POTTERY_WORKSHOP` (100–114) +
    `mothballed[outputResourceId]`;
12. `should_have_workers` (`labor.c:150–153`) — ипподром с
    `prevPartBuildingId` (часть большого ипподрома) → 0; инженерное дело и
    вода → всегда 1 (комментарий C «always covered»).
Все переносятся дословно; нетривиальные — пометка в KDoc.

## Risks / Trade-offs

- [Переписывание `Labor.kt` (D1)] → риск потерять имена двух существующих
  функций (потребители `ConstructionWarning.kt`, `HousePopulation.kt`);
  снимается сохранением имён и проверкой компиляции.
- [C-quirk «9 вместо MAX_CATS» (D8.1, D8.9)] → риск «починить» границы
  циклов до 10; переносится дословно, quirk — в KDoc.
- [Redundant-ветви сенаторской задержки (D8.3)] → риск схлопнуть в одну
  ветвь; переносится дословно (три ветки), quirk — в KDoc.
- [Ротация водных зданий (D5, D8.6)] → риск перепутать сбросы
  `startBuildingId` (0 перед циклом, 1 после); снимается построчной сверкой
  с `labor.c:325–354`.
- [Заглушка `cityPopulationPeopleOfWorkingAge` → 0 (D6)] → риск «починить»
  реальным расчётом; последствие принято: `workersAvailable = 0` до переноса
  `city/population.c` — зафиксировано в KDoc заглушки и модуля.
- [Устаревший KDoc `DataPrivate.kt:692`] → риск правки «мимоходом»; принято
  как известное ограничение (правило «меняй только названные файлы»).
- [Откат] → тривиален: `git checkout` `city/Labor.kt` и 5 файлов-заглушек +
  удаление маркера `original/src/city/labor.done`.

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/labor.done`
   отсутствует; состояние `city/Labor.kt` зафиксировано (заглушка —
   стратегия «переписать», D1).
2. Проверка зависимостей (read-only): `cityData.labor`/`population`/`resource`
   — `DataPrivate.kt`; `buildingGet`, `MAX_BUILDINGS`, поля `Building`,
   `BuildingState.IN_USE`, `BuildingType.*` — `building/`;
   `ModelRegistry.modelGetBuilding` — `Model.kt`; `Calc.calcPercentage`,
   `calcBound`, `calcAdjustWithPercentage` — `Calc.kt`; отсутствуют
   `randomByteAlt`, `gameTimeYear`, `scenarioPropertyStartYear`,
   `cityPopulationPeopleOfWorkingAge`, `cityMessagePostWithMessageDelay` +
   2 константы — заглушки в тасках 2.2–2.6 (D6).
3. Заглушки: `core/Random.kt`, `game/Time.kt`, `scenario/Property.kt`,
   `city/Population.kt`, `city/Message.kt` (каждая таска — один файл,
   компиляция после каждой).
4. `city/Labor.kt`: полный перенос `labor.c` + `labor.h` (D1–D5, D7–D8).
5. `mvn compile` до зелёной сборки.
6. Маркер `original/src/city/labor.done`.
7. После выполнения — архивация change (`openspec archive`).

Откат: `git checkout` `city/Labor.kt` + 5 файлов-заглушек + удаление маркера.

## Open Questions

Нет.