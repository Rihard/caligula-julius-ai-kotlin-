# porting-044-city-labor Specification

## Purpose

Модуль работников города Julius: статистика работников (нужные, занятые,
безработные, процент безработицы), ставка содержания и ставка в Rome,
категории работников (таблица «тип здания → категория», приоритеты,
round-robin распределение), расчёт доступных работников, распределение по
категориям и по зданиям (вода с ротацией) и полный цикл обновления
`city_labor_update` — порт модуля `city/labor.c` (+ `city/labor.h`) на Kotlin.

## Requirements

### Requirement: Файл модуля `city/Labor.kt`

Весь модуль `city/labor.c` + `city/labor.h` SHALL жить в одном Kotlin-файле
`city/Labor.kt`: KDoc файла-заголовка → `MAX_CATS` → тип `LaborCategoryData`
→ enum `LaborCategory` → таблицы `CATEGORY_FOR_BUILDING_TYPE` и
`DEFAULT_PRIORITY` → `startBuildingId` → функции в C-порядке `labor.c`
(16 публичных top-level `fun` и 9 `private fun` static-хелперов, чередующиеся
как в C). Существующий заглушка-файл переписывается; имена двух существующих
функций сохраняются.

#### Scenario: Состав файла

- **WHEN** прочитан `city/Labor.kt`
- **THEN** файл содержит `MAX_CATS`, тип `LaborCategoryData`, enum
  `LaborCategory`, таблицы `CATEGORY_FOR_BUILDING_TYPE` и `DEFAULT_PRIORITY`,
  переменную `startBuildingId`, все 16 публичных функций и все 9 static-хелперов
  в C-порядке `labor.c:58–513`; других файлов модуля не создаётся

#### Scenario: Заглушки заменены реализациями

- **WHEN** прочитан `city/Labor.kt` после переноса
- **THEN** ни одна функция модуля не помечена **заглушкой** в KDoc;
  существующие `cityLaborWorkersNeeded` и `cityLaborCalculateWorkers` имеют
  те же имена и реальные тела; остальные 14 публичных функций и 9 хелперов
  добавлены

### Requirement: Тип `LaborCategoryData`

Модуль SHALL определить `LaborCategoryData` — порт typedef-структуры
`labor_category_data` (`labor.h:4–10`): 5 полей (`workersNeeded`,
`workersAllocated`, `buildings`, `priority`, `totalHousesCovered`), все `var`
со значением по умолчанию 0. Тип уже перенесён в заглушке и SHALL сохраниться
без изменений структуры (сверка построчно при переписывании).

#### Scenario: Состав полей

- **WHEN** прочитан `LaborCategoryData` в `city/Labor.kt`
- **THEN** структура содержит ровно 5 полей C-структуры `labor_category_data`
  в C-порядке (`workersNeeded`, `workersAllocated`, `buildings`, `priority`,
  `totalHousesCovered`); все поля — `var` с начальным значением 0; тип
  используется подмодулем `cityData.labor.categories` (`DataPrivate.kt:733`)

### Requirement: Enum `LaborCategory` и таблицы модуля

Модуль SHALL определить file-local объявления `labor.c`: константу `MAX_CATS`,
enum `labor_category` (9 категорий, значения 0–8), таблицы
`CATEGORY_FOR_BUILDING_TYPE` (тип здания → категория или `-1`) и
`DEFAULT_PRIORITY` (категория + число работников) и function-local static
`start_building_id` (`labor.c:312`).

#### Scenario: Состав объявлений

- **WHEN** прочитаны объявления модуля в `city/Labor.kt`
- **THEN** `MAX_CATS` равен 10 (`const val`); `LaborCategory` — `private
  enum class` с `value: Int` и 9 членами со значениями 0–8 (промышленность/
  торговля, продовольствие, инженерное дело, вода, префектуры, армия,
  развлечения, здоровье/образование, управление/религия);
  `CATEGORY_FOR_BUILDING_TYPE` — `private val IntArray` из 130 записей,
  сверенных с `labor.c:27–41`; `DEFAULT_PRIORITY` — `private val` массив из 9
  записей (`labor.c:46–55`); `startBuildingId` — `private var`,
  инициализирован 1

### Requirement: Геттеры статистики работников

Модуль SHALL определить 7 геттеров — порты `labor.c:58–97`:
`cityLaborUnemploymentPercentage`, `cityLaborUnemploymentPercentageForSenate`,
`cityLaborWorkersNeeded`, `cityLaborWorkersEmployed`,
`cityLaborWorkersUnemployed`, `cityLaborWages`, `cityLaborWagesRome` — каждый
возвращает одноимённое поле `cityData.labor` (C-функции возвращают поля
структуры `city_data.labor`).

#### Scenario: Значения геттеров

- **WHEN** вызван любой из 7 геттеров
- **THEN** возвращается соответствующее поле `cityData.labor`
  (`unemploymentPercentage`, `unemploymentPercentageForSenate`,
  `workersNeeded`, `workersEmployed`, `workersUnemployed`, `wages`,
  `wagesRome`) без побочных эффектов (`labor.c:58–97`)

### Requirement: Ставка содержания `cityLaborChangeWages`

Модуль SHALL определить `cityLaborChangeWages(amount)` — порт `labor.c:88–92`:
прибавление `amount` к `cityData.labor.wages` с ограничением
`calcBound(wages, 0, 100)`.

#### Scenario: Изменение ставки с границами

- **WHEN** вызвана `cityLaborChangeWages(amount)`
- **THEN** `cityData.labor.wages` увеличено на `amount` и зажато в диапазон
  0..100 (`labor.c:88–92`)

### Requirement: Ставка в Rome `cityLaborRaiseWagesRome` и `cityLaborLowerWagesRome`

Модуль SHALL определить `cityLaborRaiseWagesRome()` — порт `labor.c:99–109`:
возврат 0 при `wagesRome >= 45`, иначе `wagesRome += 1 + (randomByteAlt() & 3)`
с потолком 45 и возврат 1; и `cityLaborLowerWagesRome()` — порт
`labor.c:111–118`: возврат 0 при `wagesRome <= 5`, иначе
`wagesRome -= 1 + (randomByteAlt() & 3)` (без нижнего зажима) и возврат 1.

#### Scenario: Повышение ставки

- **WHEN** вызвана `cityLaborRaiseWagesRome()` при `wagesRome >= 45`
- **THEN** возврат 0, ставка не изменена; иначе ставка увеличена на 1–4
  (`randomByteAlt() & 3`), зажата сверху 45, возврат 1 (`labor.c:99–109`)

#### Scenario: Понижение ставки

- **WHEN** вызвана `cityLaborLowerWagesRome()` при `wagesRome <= 5`
- **THEN** возврат 0, ставка не изменена; иначе ставка уменьшена на 1–4,
  возврат 1 (`labor.c:111–118`)

### Requirement: Геттер категории `cityLaborCategory`

Модуль SHALL определить `cityLaborCategory(category): LaborCategoryData` —
порт `labor.c:120–123`: возврат элемента `cityData.labor.categories[category]`
(C-функция возвращает указатель `const labor_category_data *` на элемент
массива), а не копию — мутации результата видны через `cityData.labor`.

#### Scenario: Ссылочная семантика

- **WHEN** вызвана `cityLaborCategory(category)` и результат мутирован
- **THEN** мутации видны через `cityData.labor.categories[category]` (тот же
  экземпляр); повторный вызов возвращает тот же экземпляр (`labor.c:120–123`)

### Requirement: Расчёт работников `cityLaborCalculateWorkers`

Модуль SHALL определить `cityLaborCalculateWorkers(numPlebs, numPatricians)`
— порт `labor.c:125–131`: `cityData.population.percentagePlebs` =
`calcPercentage(numPlebs, numPlebs + numPatricians)`;
`cityData.population.workingAge` = `calcAdjustWithPercentage(
cityPopulationPeopleOfWorkingAge(), 60)`;
`cityData.labor.workersAvailable` = `calcAdjustWithPercentage(workingAge,
percentagePlebs)`.

#### Scenario: Три поля пересчитаны

- **WHEN** вызвана `cityLaborCalculateWorkers(numPlebs, numPatricians)`
- **THEN** `percentagePlebs`, `workingAge` и `workersAvailable` пересчитаны
  по формулам C в указанном порядке (`labor.c:125–131`)

### Requirement: Распределение работников `cityLaborAllocateWorkers`

Модуль SHALL определить `cityLaborAllocateWorkers()` — порт `labor.c:444–448`:
`allocateWorkersToCategories()` (static-хелпер `labor.c:193–262`) затем
`allocateWorkersToBuildings()` (static-хелпер `labor.c:437–442`).

#### Scenario: Хватает работников

- **WHEN** сумма `workersNeeded` всех категорий ≤ `workersAvailable`
- **THEN** каждой категории назначено `workersAllocated = workersNeeded`,
  `workersEmployed` = сумме нужных (`labor.c:200–205`)

#### Scenario: Не хватает работников — приоритеты и round-robin

- **WHEN** сумма `workersNeeded` > `workersAvailable`
- **THEN** категории с приоритетом 1–9 получают работников в порядке
  приоритета (цикл `p = 1..9`, категории `c = 0..8` — C-quirk: категория 9 не
  сканируется), затем round-robin по `DEFAULT_PRIORITY` для категорий без
  приоритета с guard-счётчиком; `workersEmployed` = `workersAvailable`;
  `workersNeeded` — сумма неудовлетворённой потребности категорий 0–8;
  `workersUnemployed` и `unemploymentPercentage` рассчитаны
  (`labor.c:206–261`)

#### Scenario: Вода — распределение с ротацией

- **WHEN** `allocateWorkersToWater()` (`labor.c:310–355`) проходит по
  зданиям категории «вода» в состоянии IN_USE
- **THEN** число работников на здание = `workersAllocated / (buildings -
  buildingsToSkip)` (или 1 при полном пропуске); здания с
  `percentageHousesCovered > 0` получают работников по очереди, начиная с
  `startBuildingId` (ротация между вызовами); при полном покрытии
  (`percentageNotFilled == 0`) каждому зданию назначено
  `modelGetBuilding(type).laborers`

#### Scenario: Остальные категории — два прохода

- **WHEN** `allocateWorkersToNonWaterBuildings()` (`labor.c:357–435`)
  проходит по зданиям не категории «вода» и не `-1`
- **THEN** первый проход назначает работников по `percentageHousesCovered`
  для категорий в дефиците (`categoryWorkersNeeded`), второй проход
  добирает недостающих из остатка дефицита (кроме категории «военные»);
  вода и `-1` пропускаются в обоих проходах

### Requirement: Полный цикл обновления `cityLaborUpdate`

Модуль SHALL определить `cityLaborUpdate()` — порт `labor.c:450–455`:
`calculateWorkersNeededPerCategory()` (static-хелпер `labor.c:169–191`) →
`checkEmployment()` (static-хелпер `labor.c:264–286`) →
`allocateWorkersToBuildings()`.

#### Scenario: Расчёт нужных по категориям

- **WHEN** вызвана `calculateWorkersNeededPerCategory()`
- **THEN** все 10 категорий сброшены (`buildings`, `totalHousesCovered`,
  `workersAllocated`, `workersNeeded` = 0); по зданиям 1..MAX_BUILDINGS-1 в
  состоянии IN_USE: `laborCategory` здания = категория из таблицы, при
  `shouldHaveWorkers(b, category, 1)` добавлено
  `modelGetBuilding(type).laborers` к `workersNeeded`, `housesCovered` к
  `totalHousesCovered` и `buildings++` (`labor.c:169–191`)

#### Scenario: Занятость и задержка сенаторского процента

- **WHEN** вызвана `checkEmployment()`
- **THEN** сохранено прежнее `workersNeeded`, вызван
  `allocateWorkersToCategories()`; `unemploymentPercentageForSenate`: при
  `percentage < forSenate` или `percentage < forSenate + 5` — равен
  `percentage` (C-quirk: обе ветки присваивают одно и то же), иначе
  `forSenate += 5`, потолок 100 (`labor.c:264–278`)

#### Scenario: Сообщение о нехватке работников

- **WHEN** прежнее `workersNeeded` было 0, новое > 0 и
  `gameTimeYear() >= scenarioPropertyStartYear()`
- **THEN** опубликовано сообщение
  `cityMessagePostWithMessageDelay(MESSAGE_CAT_WORKERS_NEEDED, 0,
  MESSAGE_WORKERS_NEEDED, 6)` (`labor.c:280–285`)

### Requirement: Приоритет категории `cityLaborSetPriority`

Модуль SHALL определить `cityLaborSetPriority(category, newPriority)` — порт
`labor.c:457–498`: ранний возврат при равенстве приоритета; иначе сдвиг
приоритетов других категорий по четырём ветвям C (установка приоритета
безприоритетной категории — сдвиг +1 от `newPriority` до 9; снятие
приоритета — сдвиг −1 от `oldPriority` до 9; понижение — сдвиг +1 от
`newPriority` до `oldPriority`; повышение — сдвиг −1 от `oldPriority` до
`newPriority`); затем `cityLaborAllocateWorkers()`.

#### Scenario: Сдвиг приоритетов

- **WHEN** вызвана `cityLaborSetPriority(category, newPriority)` при
  отличном от прежнего приоритете
- **THEN** приоритет категории установлен; приоритеты других категорий в
  диапазоне сдвига изменены на ±1 (цикл `i = 0..8` — C-quirk: категория 9 не
  сканируется); вызван `cityLaborAllocateWorkers()` (`labor.c:457–498`)

### Requirement: Максимальный выбираемый приоритет `cityLaborMaxSelectablePriority`

Модуль SHALL определить `cityLaborMaxSelectablePriority(category)` — порт
`labor.c:500–513`: счётчик категорий (цикл `i = 0..8`) с приоритетом > 0;
если счётчик < 9 и у категории `category` нет приоритета — incremented на 1
(место под новый приоритет).

#### Scenario: Значение возврата

- **WHEN** вызвана `cityLaborMaxSelectablePriority(category)`
- **THEN** возврат — число категорий с приоритетом > 0, плюс 1 при
  `max < 9` и нулевом приоритете категории `category` (`labor.c:500–513`)

### Requirement: Static-хелперы проверки работников

Модуль SHALL определить static-хелперы `labor.c` как `private fun`:
`isIndustryDisabled`, `shouldHaveWorkers`, `setBuildingWorkerWeight` и
`allocateWorkersToBuildings` (последовательность: вес → вода → остальные).
Ветвления каждого хелпера описаны в сценариях.

#### Scenario: isIndustryDisabled

- **WHEN** вызвана `isIndustryDisabled(b)`
- **THEN** 0 при типе вне диапазона `WHEAT_FARM..POTTERY_WORKSHOP` (100–114);
  иначе 1 при `cityData.resource.mothballed[outputResourceId]`, иначе 0
  (`labor.c:133–142`)

#### Scenario: shouldHaveWorkers

- **WHEN** вызвана `shouldHaveWorkers(b, category, checkAccess)`
- **THEN** результат соответствует ветвям C: `-1` → 0; ипподром с
  `prevPartBuildingId` → 0; продовольствие/промышленность с законсервированным
  ресурсом → 0; инженерное дело/вода → 1; при `checkAccess` —
  `housesCovered > 0 ? 1 : 0`; иначе 1 (`labor.c:144–167`)

#### Scenario: setBuildingWorkerWeight

- **WHEN** вызвана `setBuildingWorkerWeight()`
- **THEN** зданиям категории «вода» в состоянии IN_USE присвоен
  `calcPercentage(100, buildings)` категории (0 при отсутствии водных
  зданий); остальным с `housesCovered > 0` — `calcPercentage(100 *
  housesCovered, totalHousesCovered)`, иначе 0 (`labor.c:288–308`)

#### Scenario: allocateWorkersToBuildings

- **WHEN** вызвана `allocateWorkersToBuildings()`
- **THEN** последовательность: `setBuildingWorkerWeight()` →
  `allocateWorkersToWater()` → `allocateWorkersToNonWaterBuildings()`
  (`labor.c:437–442`)

### Requirement: Зависимости модуля

Модуль SHALL опираться на существующие зависимости (`cityData` с
подструктурами `labor`/`population`/`resource`, `buildingGet`, `MAX_BUILDINGS`,
поля `Building`, `BuildingState.IN_USE`, `BuildingType`,
`ModelRegistry.modelGetBuilding` с `ModelBuilding.laborers`, `Calc`) и пять
отсутствующих зависимостей SHALL добавить заглушками в файлы-владельцы:
`randomByteAlt`, `gameTimeYear`, `scenarioPropertyStartYear`,
`cityPopulationPeopleOfWorkingAge`, `cityMessagePostWithMessageDelay` +
2 константы.

#### Scenario: Состав зависимостей

- **WHEN** прочитаны файлы-владельцы зависимостей
- **THEN** существующие зависимости найдены: `cityData.labor`
  (`CityDataLabor` с `categories: Array<LaborCategoryData>`) —
  `DataPrivate.kt:707–733,1722`; `cityData.population` (`percentagePlebs`,
  `workingAge`) — `DataPrivate.kt:656,593,1719`; `cityData.resource`
  (`mothballed`) — `DataPrivate.kt:1235,1749`; `buildingGet`, `MAX_BUILDINGS`,
  поля `Building` — `building/Building.kt`; `BuildingState.IN_USE` —
  `building/BuildingState.kt`; `BuildingType.HIPPODROME/WHEAT_FARM/
  POTTERY_WORKSHOP` — `building/Type.kt`; `ModelRegistry.modelGetBuilding` —
  `building/Model.kt:369`; `Calc.calcPercentage`, `calcBound`,
  `calcAdjustWithPercentage` — `core/Calc.kt:16,134,156`

#### Scenario: Заглушки зависимостей

- **WHEN** прочитаны файлы-владельцы пяти заглушек
- **THEN** `randomByteAlt` объявлена в `core/Random.kt`, `gameTimeYear` — в
  `game/Time.kt`, `scenarioPropertyStartYear` — в `scenario/Property.kt`,
  `cityPopulationPeopleOfWorkingAge` — в `city/Population.kt`,
  `cityMessagePostWithMessageDelay` + константы `MESSAGE_CAT_WORKERS_NEEDED`
  (8) и `MESSAGE_WORKERS_NEEDED` (37) — в `city/Message.kt`; каждая с KDoc
  (**заглушка**, C-файл, что делает C, последствия); ни один внешний файл
  модуля не изменяется

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления модуля: файла-заголовка
(каким C-модулям соответствует), типа, enum, таблиц, переменной `startBuildingId`
и каждой функции (C-имя, `@param`/`@return`, нетривиальные детали — в
частности C-quirk'и циклов по 9 категорий, ротация водных зданий и redundant-
ветви сенаторского задержки).

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Labor.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами или результатом — `@param`/`@return`; расхождения с C (если
  допущены) записаны

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/labor.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/labor.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `labor.done`
