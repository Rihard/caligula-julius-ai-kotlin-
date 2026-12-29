# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/labor.c` (+ `city/labor.h`) — работники города:
typedef-структура `labor_category_data` (5 полей: нужное/назначенное число
работников, здания категории, приоритет, покрытые дома) (`labor.h:4–10`),
file-local enum `labor_category` (9 категорий: промышленность/торговля,
продовольствие, инженерное дело, вода, префектуры, армия, развлечения,
здоровье/образование, управление/религия) (`labor.c:15–25`), таблица
`CATEGORY_FOR_BUILDING_TYPE[130]` (тип здания → категория, `-1` — без
работников) (`labor.c:27–41`), таблица `DEFAULT_PRIORITY` (9 записей
«категория + число работников» для round-robin распределения)
(`labor.c:43–56`) и 16 публичных функций: 7 геттеров статистики работников
(безработица, безработица для сената, нужные/занятые/безработные, ставка,
ставка в Rome), `city_labor_change_wages` (ставка с границей 0..100),
`city_labor_raise_wages_rome`/`city_labor_lower_wages_rome` (случайное
изменение ставки Rome с потолком 45 и полом 5), геттер категории
`city_labor_category` (указатель на элемент `categories[10]`),
`city_labor_calculate_workers` (процент плебеев, работоспособное население,
доступные работники), `city_labor_allocate_workers` (распределение по
категориям с приоритетами и round-robin, затем по зданиям: вода с ротацией
стартового здания и остальные категории), `city_labor_update` (полный цикл:
нужные по категориям → занятость с задержкой сенаторского процента и
сообщением `MESSAGE_WORKERS_NEEDED` → распределение), `city_labor_set_priority`
(сдвиг приоритетов категорий) и `city_labor_max_selectable_priority`
(максимальный выбираемый приоритет) плюс 9 static-хелперов
(`labor.c:58–513`). 513 строк C-кода.

Kotlin-файл `city/Labor.kt` **существует, но является заглушкой** (KDoc:
«Работники города — порт `city/labor.c` (+ `city/labor.h`)»): тип
`LaborCategoryData` перенесён полностью (полный порт typedef
`labor.h:4–10`), но `cityLaborWorkersNeeded` — **заглушка** (возврат 0) и
`cityLaborCalculateWorkers` — **заглушка** (no-op); остальные 14 публичных
функций и 9 static-хелперов отсутствуют. Маркера
`original/src/city/labor.done` нет. По правилу задачи 2 (KDoc — заглушка)
файл **переписывается** реальной реализацией.

## What Changes

- `src/main/kotlin/com/bsl90/exp/julius/city/Labor.kt` — **переписываемый
  файл** (сейчас заглушка): полный перенос `city/labor.c` + `city/labor.h`
  по скиллу `convert-c-to-kotlin`:
  - `LaborCategoryData` — сохраняется как есть (уже полный порт `labor.h`,
    сверяется построчно при переписывании);
  - `MAX_CATS` (`#define` → `const val`), enum `labor_category` →
    `private enum class LaborCategory`, таблицы `CATEGORY_FOR_BUILDING_TYPE`
    и `DEFAULT_PRIORITY` → `private val`, function-local static
    `start_building_id` → файловый `private var`;
  - 16 публичных top-level `fun` + 9 `private fun` static-хелперов в
    C-порядке `labor.c` (первые две заглушки `cityLaborWorkersNeeded` и
    `cityLaborCalculateWorkers` заменяются реальными реализациями под теми
    же именами — их вызывают `building/ConstructionWarning.kt` и
    `building/HousePopulation.kt`);
  - KDoc на русском у каждой функции, класса и таблицы (C-имя,
    `@param`/`@return`, нетривиальные детали — C-quirk'и циклов по 9
    категорий, ротация водозаборных зданий, задержка сенаторского процента).
- Заглушки зависимостей — 5 функций в 5 файлах-владельцах (отсутствующие
  зависимости по правилу stubs-and-markers.md):
  - `core/Random.kt`: `randomByteAlt()` (C `core/random.c:62–65` —
    `data.random2_7bit`);
  - `game/Time.kt`: `gameTimeYear()` (C `game/time.c:35–38` — `data.year`);
  - `scenario/Property.kt`: `scenarioPropertyStartYear()` (C
    `scenario/property.c:106–109` — `scenario.start_year`);
  - `city/Population.kt`: `cityPopulationPeopleOfWorkingAge()` (C
    `city/population.c:205–211` — сумма децениев 2–4);
  - `city/Message.kt`: `cityMessagePostWithMessageDelay()` (C
    `city/message.c:212–229`) + константы `MESSAGE_CAT_WORKERS_NEEDED = 8`
    (`city/message.h:12`) и `MESSAGE_WORKERS_NEEDED = 37`
    (`city/message.h:65`).
- Маркер `original/src/city/labor.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-044-city-labor`: модуль работников города — статистика
  работников (нужные/занятые/безработные, безработица), ставка содержания и
  ставка в Rome, категории работников (`labor_category_data`,
  `CATEGORY_FOR_BUILDING_TYPE`, `DEFAULT_PRIORITY`), расчёт доступных
  работников, распределение по категориям (приоритеты + round-robin) и по
  зданиям (вода с ротацией, остальные категории), приоритеты категорий и
  полный цикл обновления `city_labor_update`.

### Modified Capabilities

Нет — зависимости модуля (`cityData.labor`, `cityData.population`,
`cityData.resource.mothballed`, `buildingGet`, `ModelRegistry`, `Calc`) уже
существуют и не меняются; правок существующих спек не требует (прецедент
change 043: зависимости описаны внутри спеки модуля).

## Impact

- **Переписываемый код:** `city/Labor.kt` (заглушка → полный перенос).
- **Заглушки зависимостей (по одной на файл-владелец):** `core/Random.kt`
  (`randomByteAlt`), `game/Time.kt` (`gameTimeYear`), `scenario/Property.kt`
  (`scenarioPropertyStartYear`), `city/Population.kt`
  (`cityPopulationPeopleOfWorkingAge`), `city/Message.kt`
  (`cityMessagePostWithMessageDelay` + 2 константы).
- **Зависимости, которые уже есть (не трогаются):** глобал `cityData` с
  подструктурами `labor: CityDataLabor` (`city/DataPrivate.kt:1722`,
  включая `categories: Array<LaborCategoryData>` — change 034), `population`
  (`DataPrivate.kt:1719`, поля `percentagePlebs`, `workingAge`), `resource`
  (`DataPrivate.kt:1749`, поле `mothballed`); `buildingGet`
  (`building/Building.kt:678`), `MAX_BUILDINGS` (`Building.kt:60`), поля
  `Building` (`type`, `state`, `outputResourceId`, `housesCovered`,
  `laborCategory`, `percentageHousesCovered`, `numWorkers`,
  `prevPartBuildingId`), `BuildingState.IN_USE` (`building/BuildingState.kt`),
  `BuildingType.HIPPODROME/WHEAT_FARM/POTTERY_WORKSHOP`
  (`building/Type.kt`); `ModelRegistry.modelGetBuilding`
  (`building/Model.kt:369`) с `ModelBuilding.laborers` (`Model.kt:67`);
  `Calc.calcPercentage` (`core/Calc.kt:16`), `calcBound` (`Calc.kt:134`),
  `calcAdjustWithPercentage` (`Calc.kt:156`) — все три заглушки, но
  существующие.
- **Kotlin-потребители существующих заглушек (не требуют правок):**
  `building/ConstructionWarning.kt:212` (`cityLaborWorkersNeeded` — условие
  `>= 10` для `WARNING_WORKERS_NEEDED`) и `building/HousePopulation.kt:118`
  (`cityLaborCalculateWorkers` в `housePopulationUpdateMigration`) — имена
  функций сохраняются. Семантика меняется с «всегда 0 / no-op» на реальную:
  предупреждение о нехватке работников становится достижимым (но ветка
  `checkWorkers` всё ещё ограничена `ModelRegistry` с `laborers = 0` —
  `model/model.c` не перенесён).
- **Устаревший KDoc (не правится):** `city/DataPrivate.kt:692` — «Заполняется
  модулем `city/labor.c` (не перенесён)» у `CityDataLabor`; файл не называется
  в запросе и не является заглушкой, правка мимоходом запрещена правилом
  «меняй только названные файлы» (прецедент: KDoc-устаревание принято как
  известное ограничение).
- **Оригинальные исходники:** только маркер `original/src/city/labor.done`.
- **C-потребители (не портированы):** `graphics/tooltip.c`,
  `figure/phrase.c`, `window/advisor/labor.c`, `window/advisor/chief.c`,
  `window/labor_priority.c`, `window/building/common.c`, `window/advisors.c`,
  `building/construction_warning.c`, `building/house_population.c`,
  `game/tick.c`, `widget/sidebar/extra.c`,
  `widget/city_without_overlay.c`, `scenario/random_event.c` — имена
  функций сохраняются, правок не требуют.