# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/population.c` (378 строк) + `city/population.h` (64 строки):**
- `population.h:4–62` — 27 объявлений публичных функций (порядок заголовка
  совпадает с `.c`);
- `population.c:1–8` — `#include`: `population.h`, `building/building.h`,
  `building/house_population.h`, `city/data_private.h`, `core/calc.h`,
  `core/config.h`, `core/random.h`;
- `population.c:10–12` — `BIRTHS_PER_AGE_DECENNIUM[10]` — static const
  `{0, 3, 16, 9, 2, 0, 0, 0, 0, 0}` (рождения по децениевам);
- `population.c:14–26` — `DEATHS_PER_HEALTH_PER_AGE_DECENNIUM[11][10]` —
  static const (смерти по здоровью × децению);
- `population.c:28–73` — 9 простых геттеров/сеттеров (`city_population`,
  `school_age`, `academy_age`, last-used-house ×4, graph-order — graph-order
  в хвосте файла) + capacity (`clear_capacity`, `add_capacity`);
- `population.c:75–84` — `recalculate_population` (static): сумма `at_age[0..99]`
  в `population`, обновление `highest_ever`;
- `population.c:86–99` — `add_to_census` (static): `random_from_pool(index++)
  & 0x3f`, чередование `odd = 1 - odd`; возраст > 50 → −30, возраст < 10 и
  `odd` → +20;
- `population.c:101–132` — `remove_from_census` (static): два прохода —
  случайный до возраста 63 (лимит 100 пустых корзин), затем детерминированный
  от возраста 10 с заворотом на 100;
- `population.c:134–151` — `remove_from_census_in_age_decennium` (static):
  удаление внутри децения (лимит 10 пустых корзин);
- `population.c:153–160` — `get_people_in_age_decennium` (static): сумма
  децения;
- `population.c:162–203` — `city_population_add`/`remove`/`add_homeless`/
  `remove_homeless`/`remove_home_removed`/`remove_for_troop_request`:
  `last_change`/`lost_homeless`/`lost_removal`/`lost_troop_request` +
  перепись + пересчёт; troop-request удаляет через
  `house_population_remove_from_city` и в `lost_troop_request` пишет
  **запрошенное** число;
- `population.c:205–211` — `city_population_people_of_working_age`: сумма
  децениев 2–4;
- `population.c:213–220` — `get_people_aged_between` (static): сумма
  `[min, max)`;
- `population.c:222–226` — `city_population_calculate_educational_age`:
  `school_age = [0, 14)`, `academy_age = [14, 21)`;
- `population.c:228–260` — `record_monthly` (постинкремент
  `values[next_index++]`, заворот на 2400, `++count`), `monthly_count`,
  `at_month` (смещение `count + 2400 - max_months` при `count > max_months`,
  индекс `(start_offset + month) % 2400`), `at_age`, `at_level`;
- `population.c:262–286` — `yearly_advance_ages_and_calculate_deaths`
  (static): сдвиг возрастов 99→0 (`at_age[99]` — в `aged100`, `at_age[0] = 0`),
  цикл децениев 9→0: `death_percentage =
  DEATHS_PER_HEALTH_PER_AGE_DECENNIUM[health.value / 10][decennium]`,
  `deaths = calc_adjust_with_percentage(people, death_percentage)`,
  `removed = house_population_remove_from_city(deaths + aged100)`, ветка
  `config_get(CONFIG_GP_FIX_100_YEAR_GHOSTS)` (0 — «ghosts»: удалять `removed`;
  1 — удалять `deaths`), `yearly_deaths += removed`, `aged100 = 0` после
  первой итерации;
- `population.c:288–298` — `yearly_calculate_births` (static): цикл децениев
  9→0: `births = calc_adjust_with_percentage(people,
  BIRTHS_PER_AGE_DECENNIUM[decennium])`, `added =
  house_population_add_to_city(births)`, `at_age[0] += added`;
- `population.c:300–310` — `yearly_recalculate_population` (static): сброс
  флага, `population_last_year`, пересчёт, `lost_removal = 0`,
  `total_all_years += population`, `total_years++`, `average_per_year =
  total_all_years / total_years`;
- `population.c:312–345` — `calculate_people_per_house_type` (static): цикл
  `1..MAX_BUILDINGS - 1`, пропуск состояний `UNUSED`/`UNDO`/
  `DELETED_BY_GAME`/`DELETED_BY_PLAYER`, при `house_size != 0` — 4 порога
  `house_level` (tents, tents+shacks, large-insula+, villas+);
- `population.c:347–378` — `request_yearly_update` (флаг +
  `calculate_people_per_house_type`), `yearly_update` (при флаге: старение →
  рождения → пересчёт), `check_consistency` (при `people_in_houses <
  population` — удалить разницу), `graph_order`/`set_graph_order`.

Собственных static-полей и типов у модуля нет — всё состояние в
`city_data.population` (подструктура `city_data_t.population`,
`city/data_private.h`; 26 полей в Kotlin-порте).

**Зависимости — что уже есть (проверено поиском по `src/main/kotlin`):**
- `cityData` — `city/DataPrivate.kt:1777` (публичный top-level `val`);
  подструктура `cityData.population` — тип `CityDataPopulation` — `:579`
  (26 полей, полный перенос change 034): `population`, `populationLastYear`,
  `schoolAge`, `academyAge`, `workingAge`, `monthly` (вложенная `Monthly` —
  `values[2400]`, `nextIndex`, `count`), `atAge[100]`, `atLevel[20]`,
  `yearlyUpdateRequested`, `yearlyBirths`, `yearlyDeaths`, `lostRemoval`,
  `lostHomeless`, `lostTroopRequest`, `lastChange`, `totalAllYears`,
  `totalYears`, `averagePerYear`, `highestEver`, `totalCapacity`,
  `roomInHouses`, `peopleInTents`, `peopleInTentsShacks`,
  `peopleInLargeInsulaAndAbove`, `peopleInVillasPalaces`,
  `lastUsedHouseAdd`, `lastUsedHouseRemove`, `graphOrder` — все поля,
  используемые модулем, на месте;
- `cityData.health.value` — `CityDataHealth` — `city/DataPrivate.kt:849,857`;
- `buildingGet(id)` — `building/Building.kt:678`; `MAX_BUILDINGS = 2000` —
  `:60`; поля `Building`: `state` (Int), `houseSize`, `housePopulation`,
  `subtypeHouseLevel` (Int) — `:92,107,189,128`;
- enum `BuildingState` — `building/BuildingState.kt:47` (`UNUSED(0)`,
  `UNDO(2)`, `DELETED_BY_GAME(5)`, `DELETED_BY_PLAYER(6)`); сравнение состояний
  — `b.state == BuildingState.UNUSED.value` (прецедент —
  `HousePopulation.kt:89`);
- `housePopulationAddToCity(numPeople): Int` — `building/HousePopulation.kt:133`;
  `housePopulationRemoveFromCity(numPeople): Int` — `:173`;
- `calcAdjustWithPercentage(value, percentage): Int` — `core/Calc.kt:156` —
  **заглушка** (возвращает `value` как есть до переноса `core/calc.c`);
  вызывается как есть;
- `configGet(key): Int` — `core/Config.kt:48` — **заглушка** (всегда 0 до
  переноса `core/config.c`); вызывается как есть.

**Зависимости, которых нет:**
- `random_from_pool(index)` — `core/random.h:51`, реализация
  `core/random.c:72–75` (`data.pool[(pool_index + index) % MAX_RANDOM]`,
  `MAX_RANDOM = 100`); в `core/Random.kt` есть только `randomByte`/
  `randomByteAlt` (обе — заглушки, возврат 0) → нужна **заглушка**
  `randomFromPool`;
- `CONFIG_GP_FIX_100_YEAR_GHOSTS` — `core/config.h:8`, позиция 1 в enum
  `config_key` (`CONFIG_GP_FIX_IMMIGRATION_BUG = 0`) → нужна **константа**
  в `core/Config.kt` (прецедент — 3 UI-константы там же).

**Существующее состояние `city/Population.kt`:** файл существует, 253 строки,
**13 функций — все заглушки** (KDoc «**заглушка**» у каждой):
`cityPopulationRemoveHomeRemoved`, `cityPopulation`,
`cityPopulationLastUsedHouseAdd`, `cityPopulationSetLastUsedHouseAdd`,
`cityPopulationLastUsedHouseRemove`, `cityPopulationSetLastUsedHouseRemove`,
`cityPopulationClearCapacity`, `cityPopulationAddCapacity`,
`cityPopulationYearlyUpdate`, `cityPopulationSchoolAge`,
`cityPopulationAcademyAge`, `cityPopulationPeopleOfWorkingAge`,
`cityPopulationCalculateEducationalAge` — порядок объявлений не C-порядок
(исторически: по мере появления потребителей). Правило задачи 2: файл
**переписывается**. Маркер `original/src/city/population.done` отсутствует.

**Потребители:** Kotlin-потребители существующих заглушек — 8 файлов:
`building/HousePopulation.kt` (last-used-house ×4, capacity ×2,
yearly-update, `cityPopulation`), `building/Building.kt:890` и
`building/Destruction.kt:109` (`cityPopulationRemoveHomeRemoved`),
`building/Figure.kt:147,1389`, `building/Maintenance.kt:473`,
`building/ConstructionWarning.kt:579` (`cityPopulation`), `city/Culture.kt:289,293,303`
(educational/school/academy-age), `city/Labor.kt:318`
(people-of-working-age); KDoc-ссылки — `city/Resource.kt:70`,
`scenario/Property.kt:72`. Имена и сигнатуры сохраняются — правок не требуют.
C-потребители (не портированы) — 12 файлов (см. proposal — Impact).

## Goals / Non-Goals

**Goals:**
- Точный перенос `city/population.c` + `city/population.h` в один файл
  `city/Population.kt` (перепись заглушки): 2 таблицы констант, 27 публичных
  функций и 10 static-хелперов — в C-порядке;
- дословное сохранение C-логики (маска `& 0x3f` и чередование `odd` в
  переписи, двухпроходное удаление, ветка ghosts, постинкремент кольцевого
  буфера, `lost_troop_request` по запрошенному числу) с пометками в KDoc;
- две недостающие зависимости-заглушки: `randomFromPool` (`core/Random.kt`)
  и `CONFIG_GP_FIX_100_YEAR_GHOSTS` (`core/Config.kt`);
- `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реализация `core/random.c`, `core/calc.c`, `core/config.c` — не
  портированы; `randomFromPool`/`calcAdjustWithPercentage`/`configGet`
  остаются заглушками (последствия — в KDoc);
- Реализация C-потребителей (`game/tick.c`, `game/tutorial.c`,
  `window/mission_end.c`, `city/sentiment.c` и др.) — не портированы;
- Правки Kotlin-потребителей существующих заглушек — имена и сигнатуры
  сохраняются;
- Перенос неиспользуемых модулем полей `CityDataPopulation` (`workingAge`,
  `percentagePlebs`) — потребители — будущие порты `city/labor.c` и UI.

## Decisions

### D1: `Population.kt` — перепись файла-заглушки

`city/Population.kt` существует, но все 13 функций помечены **заглушка** в
KDoc (правило задачи 2: «если у kotlin-файла в KDoc написано что это
заглушка — перепиши его»). Файл заменяется целиком: KDoc файла-заголовка →
таблицы → функции в C-порядке. Альтернатива — дописать недостающие 14
публичных функций к существующим 13: отклонена — C-порядок должен
соблюдаться по всему файлу, а существующий порядок объявлений (исторический,
по потребителям) C-порядку не соответствует; перепись чище и соответствует
скиллу `convert-c-to-kotlin` (один C-модуль — один `.kt`-файл).

### D2: Порядок объявлений — точный C-порядок `population.c`

KDoc файла-заголовка → 2 таблицы (`population.c:10–26`) → объявления в
C-порядке `population.c:28–378`: публичные функции и static-хелперы
перемешаны в C-порядке — `recalculatePopulation` после `addCapacity`,
`addToCensus`/`removeFromCensus`/`removeFromCensusInAgeDecennium`/
`getPeopleInAgeDecennium` после `recalculatePopulation`,
`getPeopleAgedBetween` после `peopleOfWorkingAge`, `yearly*`-хелперы после
`atLevel`, `calculatePeoplePerHouseType` перед `requestYearlyUpdate`.
Порядок `.h` совпадает с порядком публичных функций `.c` — расхождений нет.
Static-хелперы — `private fun` (прецедент — change 041: `performBlessing`
и др. в `Gods.kt`).

### D3: Состояние модуля — только `cityData.population`, без `private object`

C-модуль не объявляет ни static-полей, ни static-struct: все чтения/записи
идут через глобальный `city_data.population` (подструктура —
`city/DataPrivate.kt:579`). Порт обращается к тем же полям
`cityData.population.*` напрямую; `private object` не создаётся (правило
module-conventions: `private object` — только для C-`static`-состояния
модуля). Единственные static-сущности модуля — 2 таблицы констант (D4).

### D4: Таблицы констант — `private val`

`BIRTHS_PER_AGE_DECENNIUM` → `private val BIRTHS_PER_AGE_DECENNIUM =
intArrayOf(0, 3, 16, 9, 2, 0, 0, 0, 0, 0)`; `DEATHS_PER_HEALTH_PER_AGE_DECENNIUM`
→ `private val DEATHS_PER_HEALTH_PER_AGE_DECENNIUM = arrayOf(intArrayOf(...),
...)` (11×10, значения дословно `population.c:14–26`). Значения — только
`const val`-совместимые скаляры, массивы — `private val` (прецедент —
`MESSAGE_*`-константы и таблицы в предыдущих портах). Индексация
`DEATHS_PER_HEALTH_PER_AGE_DECENNIUM[health / 10][decennium]` — C-порядок
[health-корзина][децение] сохраняется.

### D5: Константы уровней домов — `private const val`

`calculatePeoplePerHouseType` сравнивает `subtypeHouseLevel` с
`HOUSE_LARGE_TENT`(1), `HOUSE_LARGE_SHACK`(3), `HOUSE_LARGE_INSULA`(10),
`HOUSE_SMALL_VILLA`(12) — enum `house_level` (`building/type.h:136–148`).
`BuildingType.HOUSE_LARGE_TENT.value = 11` — значение `building_type`, а не
`house_level`, — переиспользовать нельзя. Прецедент — private-константы в
`building/HousePopulation.kt:61–75` (`HOUSE_SMALL_TENT = 0`,
`HOUSE_LARGE_INSULA = 10`, `HOUSE_SMALL_VILLA = 12`). → 4 `private const val`
в `Population.kt` с KDoc (C-имя, файл-владелец, значение).

### D6: `randomFromPool` — заглушка в `core/Random.kt`

`random_from_pool(index)` — `core/random.h:51`; реализация
`core/random.c:72–75` читает пул `data.pool[(pool_index + index) %
MAX_RANDOM]` (`MAX_RANDOM = 100`). `core/random.c` не перенесён → заглушка
`fun randomFromPool(index: Int): Int = 0` в `core/Random.kt` рядом с
`randomByte`/`randomByteAlt` (прецедент — обе возвращают 0). KDoc: точный
перенос + слово **заглушка** + последствия: `addToCensus` всегда получает
возраст 0 (чётные итерации — 0, нечётные — 20 после `+20`),
`removeFromCensus` всегда выбирает возраст 0 — послойная перепись
«вырождена» до переноса `core/random.c`.

### D7: `CONFIG_GP_FIX_100_YEAR_GHOSTS` — константа в `core/Config.kt`

Позиция 1 в enum `config_key` (`original/src/core/config.h:8`;
`CONFIG_GP_FIX_IMMIGRATION_BUG = 0`) → `const val CONFIG_GP_FIX_100_YEAR_GHOSTS
= 1` рядом с существующими 3 UI-константами (прецедент — change 046:
`MAY_BE_LOCALIZED` в `core/Io.kt`). `configGet` — заглушка (всегда 0) →
ветка `config_get(CONFIG_GP_FIX_100_YEAR_GHOSTS)` в
`yearlyAdvanceAgesAndCalculateDeaths` всегда берёт else-ветку («ghosts»:
`removeFromCensusInAgeDecennium(decennium, removed)`) — последствие
зафиксировано в KDoc модуля.

### D8: C-логика — дословно с пометками в KDoc

1. **`addToCensus`** (`population.c:86–99`): `randomFromPool(index++) and
   0x3f` (маска 63); чередование `odd = 1 - odd` — в Kotlin через
   `var odd = 0` и тот же инкремент в теле цикла; возраст > 50 → −30;
   возраст < 10 и `odd != 0` → +20;
2. **`removeFromCensus`** (`:101–132`): два цикла `while` с
   `emptyBuckets < 100`; первый — случайный возраст (`randomFromPool(index++)
   and 0x3f`), второй — детерминированный от 10 с заворотом `age >= 100 → 0`;
3. **`removeFromCensusInAgeDecennium`** (`:134–151`): цикл по 10 возрастам
   децения с заворотом, лимит 10 пустых корзин;
4. **`yearlyAdvanceAgesAndCalculateDeaths`** (`:262–286`): сдвиг возрастов
   `for (age in 99 downTo 1) atAge[age] = atAge[age - 1]`, `atAge[0] = 0`;
   `aged100` — до цикла, обнуляется в конце каждой итерации; deaths через
   `calcAdjustWithPercentage`; `removed = housePopulationRemoveFromCity(deaths
   + aged100)`; ветка config (D7); `yearlyDeaths += removed`;
5. **`yearlyCalculateBirths`** (`:288–298`): цикл децениев 9→0;
   `atAge[0] += added` — рождения всегда в возраст 0;
6. **`recordMonthly`** (`:228–235`): постинкремент `values[nextIndex++]` —
   в Kotlin через промежуточную переменную `idx` (прочитать, записать,
   `nextIndex = idx + 1`), заворот `>= 2400 → 0`, `count++`;
7. **`atMonth`** (`:242–250`): `startOffset = count + 2400 - maxMonths` при
   `count > maxMonths`; `index = (startOffset + month) % 2400`;
8. **`removeForTroopRequest`** (`:197–203`): `lostTroopRequest += numPeople`
   — **запрошенное** число, не фактическое `removed`;
9. **`calculatePeoplePerHouseType`** (`:312–345`): цикл `1 until
   MAX_BUILDINGS`; пропуск 4 состояний через `BuildingState.*.value`;
   4 порога `houseLevel` (D5) — независимые `if` (не `else if`);
10. **`yearlyRecalculatePopulation`** (`:300–310`): порядок — сброс флага,
    `populationLastYear`, `recalculatePopulation`, `lostRemoval = 0`,
    накопление `totalAllYears`/`totalYears`, деление `averagePerYear`
    (C-деление на `totalYears` — при 0 лет possible деление на 0; C-quirk
    сохраняется дословно, пометка в KDoc).

### D9: `Int` везде

Все C `int` → `Int` (правило «`Int` везде», type-mapping): параметры,
возвраты, счётчики. Исключение `Boolean` (как `cityMilitaryHasLegionaryLegions`
в change 048) не применяется: Kotlin-потребители вызывают те же сигнатуры,
что и заглушки (`cityPopulation(): Int` и др.) — правок чужих файлов не
требуется. Состояния зданий — сравнение `b.state == BuildingState.UNUSED.value`
(прецедент — `HousePopulation.kt:89`).

### D10: Маркер `original/src/city/population.done`

Создаётся пустой файл после зелёной компиляции (правило задачи 8) —
единственная правка в оригинальных исходниках (правило «что не нужно делать»
2). Предварительная проверка (правило 3): если маркер уже существует —
прервать работу и сообщить (проверяется в таске 1.1 до начала работ).

## Risks / Trade-offs

- [Дословность логики (D8)] → риск «причесать» циклы `addToCensus`/
  `removeFromCensus` или ветку ghosts до «красивого» Kotlin; переносится
  дословно (те же границы, тот же порядок ветвей), quirk — в KDoc.
- [Заглушка `randomFromPool` (D6)] → послойная перепись вырождена (возраст
  0/20) до переноса `core/random.c`; последствие зафиксировано в KDoc
  (прецедент — `randomByte`/`randomByteAlt`).
- [Заглушка `calcAdjustWithPercentage`] → рождения и смерти считаются без
  процентной поправки (тождество) до переноса `core/calc.c`; последствие —
  в KDoc модуля (прецедент — change 035).
- [Постинкремент в `recordMonthly` (D8.6)] → риск рассинхрона индекса при
  «оптимизации»; расщепление на `idx` сверяется с C построчно.
- [Деление на ноль в `yearlyRecalculatePopulation` (D8.10)] → C-quirk
  сохраняется дословно (деление `totalAllYears / totalYears`); пометка в
  KDoc, не исправляется.
- [Откат] → тривиален: `git checkout` переписанного `city/Population.kt` +
  удаление маркера `original/src/city/population.done` + удаление
  `randomFromPool` из `core/Random.kt` и константы из `core/Config.kt`.

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/population.done`
   отсутствует; состояние `city/Population.kt` зафиксировано (13 функций-
   заглушек — стратегия «переписать», D1).
2. Проверка зависимостей (read-only): `cityData`/`CityDataPopulation` —
   `city/DataPrivate.kt:579,1777`; `CityDataHealth.value` — `:857`;
   `buildingGet`/`MAX_BUILDINGS` — `building/Building.kt:678,60`;
   `BuildingState` — `building/BuildingState.kt:47`;
   `housePopulationAddToCity`/`housePopulationRemoveFromCity` —
   `building/HousePopulation.kt:133,173`; `calcAdjustWithPercentage` —
   `core/Calc.kt:156`; `configGet` — `core/Config.kt:48`. Недостающие:
   `randomFromPool`, `CONFIG_GP_FIX_100_YEAR_GHOSTS` (D6, D7). Список
   `#include` `population.c` (6 заголовков) сверен с фактическими
   зависимостями.
3. `core/Random.kt`: заглушка `randomFromPool(index)` (D6).
4. `core/Config.kt`: константа `CONFIG_GP_FIX_100_YEAR_GHOSTS = 1` (D7).
5. `city/Population.kt`: полная перепись `population.c` + `population.h`
   (D1–D9).
6. `mvn compile` до зелёной сборки.
7. Маркер `original/src/city/population.done` (D10).
8. После выполнения — архивация change (`openspec archive`).

Откат: `git checkout city/Population.kt` + удаление маркера
`original/src/city/population.done` + удаление `randomFromPool`/
`CONFIG_GP_FIX_100_YEAR_GHOSTS`.

## Open Questions

Нет.