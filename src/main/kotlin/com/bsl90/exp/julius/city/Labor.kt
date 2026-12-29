package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.Building
import com.bsl90.exp.julius.building.BuildingState
import com.bsl90.exp.julius.building.BuildingType
import com.bsl90.exp.julius.building.MAX_BUILDINGS
import com.bsl90.exp.julius.building.ModelRegistry
import com.bsl90.exp.julius.building.buildingGet
import com.bsl90.exp.julius.core.Calc
import com.bsl90.exp.julius.core.calcAdjustWithPercentage
import com.bsl90.exp.julius.core.calcBound
import com.bsl90.exp.julius.core.randomByteAlt
import com.bsl90.exp.julius.game.gameTimeYear
import com.bsl90.exp.julius.scenario.scenarioPropertyStartYear

/**
 * Работники города — порт `city/labor.c` (+ `city/labor.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут статистика работников города
 * (нужные/занятые/безработные, безработица), ставка содержания и ставка в
 * Rome, категории работников, расчёт доступных работников, распределение по
 * категориям (приоритеты + round-robin) и по зданиям (вода с ротацией) и
 * полный цикл обновления [cityLaborUpdate].
 *
 * Известное ограничение до переноса соседних модулей:
 * [cityPopulationPeopleOfWorkingAge] — заглушка (возврат 0), поэтому
 * `workingAge = 0` → `workersAvailable = 0` — работники не распределяются до
 * переноса `city/population.c`; `randomByteAlt` — заглушка (ставка Rome
 * меняется на 1, не 1–4, за вызов); `gameTimeYear`/`scenarioPropertyStartYear`
 * — заглушки (условие сообщения `0 >= 0` — истина);
 * [cityMessagePostWithMessageDelay] — заглушка (сообщение
 * `MESSAGE_WORKERS_NEEDED` не публикуется); `Calc.calcPercentage`/
 * [calcBound]/[calcAdjustWithPercentage] — существующие заглушки.
 */

/**
 * Максимальное число категорий работников (`MAX_CATS`, `labor.c:13`) —
 * `#define MAX_CATS 10` → `const val`.
 *
 * Массив `categories[10]` подструктуры `labor` больше 9 категорий enum
 * `labor_category`, но часть циклов сканирует только 9 (C-quirk — см.
 * [allocateWorkersToCategories], [cityLaborSetPriority],
 * [cityLaborMaxSelectablePriority]).
 */
const val MAX_CATS = 10

/**
 * Данные категории работников — порт typedef-структуры `labor_category_data`
 * из `city/labor.h:4–10`.
 *
 * В C это описание одной категории работников города (нужно/назначено,
 * здания категории, приоритет, покрытие домов); заполняется
 * [calculateWorkersNeededPerCategory], распределяется
 * [allocateWorkersToCategories], приоритет меняет [cityLaborSetPriority];
 * доступ — [cityLaborCategory].
 *
 * Лежит в глобальном массиве `cityData.labor.categories[10]`
 * (`city/data_private.h:194`): [copy] отвязывает элемент от массива —
 * мутации копии не видны через `cityData.labor`.
 *
 * @property workersNeeded C `int workers_needed` — нужное число работников
 * @property workersAllocated C `int workers_allocated` — назначено работников
 * @property buildings C `int buildings` — число зданий категории
 * @property priority C `int priority` — приоритет категории
 * @property totalHousesCovered C `int total_houses_covered` — всего покрыто домов
 */
data class LaborCategoryData(
    /** C `int workers_needed` — нужное число работников. */
    var workersNeeded: Int = 0,

    /** C `int workers_allocated` — назначено работников. */
    var workersAllocated: Int = 0,

    /** C `int buildings` — число зданий категории. */
    var buildings: Int = 0,

    /** C `int priority` — приоритет категории. */
    var priority: Int = 0,

    /** C `int total_houses_covered` — всего покрыто домов. */
    var totalHousesCovered: Int = 0,
)

/**
 * Категория работников — порт file-local enum `labor_category` (`labor.c:15–25`).
 *
 * Enum объявлен в `.c` (не в `.h`) — file-local, то есть `private` (видимость
 * как у C-`static`). Числовые значения 0–8 сохранены: часть логики сравнивает
 * категории числом (`b.laborCategory = category`, таблицы); сравнения — через
 * [value]. Члены — без префикса `LABOR_CATEGORY_` (прецедент —
 * [BuildingState.IN_USE]).
 */
private enum class LaborCategory(val value: Int) {
    /** Промышленность и торговля (`LABOR_CATEGORY_INDUSTRY_COMMERCE = 0`) */
    INDUSTRY_COMMERCE(0),

    /** Продовольствие (`LABOR_CATEGORY_FOOD_PRODUCTION = 1`) */
    FOOD_PRODUCTION(1),

    /** Инженерное дело (`LABOR_CATEGORY_ENGINEERING = 2`) */
    ENGINEERING(2),

    /** Вода (`LABOR_CATEGORY_WATER = 3`) */
    WATER(3),

    /** Префектуры (`LABOR_CATEGORY_PREFECTURES = 4`) */
    PREFECTURES(4),

    /** Армия (`LABOR_CATEGORY_MILITARY = 5`) */
    MILITARY(5),

    /** Развлечения (`LABOR_CATEGORY_ENTERTAINMENT = 6`) */
    ENTERTAINMENT(6),

    /** Здоровье и образование (`LABOR_CATEGORY_HEALTH_EDUCATION = 7`) */
    HEALTH_EDUCATION(7),

    /** Управление и религия (`LABOR_CATEGORY_GOVERNANCE_RELIGION = 8`) */
    GOVERNANCE_RELIGION(8),
    ;

    companion object {
        /** Возвращает категорию по её числовому значению или `null`. */
        fun fromValue(value: Int): LaborCategory? = entries.firstOrNull { it.value == value }
    }
}

/**
 * Категория работников для типа здания (`CATEGORY_FOR_BUILDING_TYPE`,
 * `labor.c:27–41`) — `static const int[130]`: тип здания → категория
 * ([LaborCategory.value]) или `-1` (здание без работников).
 *
 * Индекс — `BuildingType.value` (0..129); 130 записей сверены с C-таблицей
 * построчно.
 */
private val CATEGORY_FOR_BUILDING_TYPE = intArrayOf(
    -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, // 0
    -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, // 10
    -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, // 20
    6, 6, 6, 6, 6, 6, 6, 6, -1, -1, // 30
    -1, -1, -1, -1, -1, -1, 7, 7, 7, 7, // 40
    0, 7, 7, 7, -1, 4, -1, 5, 5, 5, // 50
    8, 8, 8, 8, 8, 8, 8, 8, 8, 8, // 60
    0, 1, 0, -1, 0, 0, 0, -1, -1, -1, // 70
    7, 2, -1, -1, 8, 8, 8, 8, -1, -1, // 80
    -1, 3, -1, -1, 5, 5, -1, -1, 8, -1, // 90
    1, 1, 1, 0, 0, 1, 0, 0, 0, 0, // 100
    0, 0, 0, 0, 0, -1, -1, -1, -1, -1, // 110
    -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, // 120
)

/**
 * Запись таблицы приоритетов round-robin — порт C-структуры
 * `{ labor_category category; int workers; }` (`labor.c:44–47`).
 *
 * @property category Категория работников
 * @property workers Число работников, выдаваемых категории за шаг round-robin
 */
private data class DefaultPriority(val category: LaborCategory, val workers: Int)

/**
 * Приоритеты round-robin по умолчанию (`DEFAULT_PRIORITY`, `labor.c:43–56`) —
 * C-структурный массив `DEFAULT_PRIORITY[MAX_CATS]` с 9 инициализированными
 * записями «категория + число работников».
 *
 * 10-й слот C-массива не инициализирован и не читается — цикл round-robin
 * идёт `p < 9` ([allocateWorkersToCategories]).
 */
private val DEFAULT_PRIORITY = arrayOf(
    DefaultPriority(LaborCategory.ENGINEERING, 3),
    DefaultPriority(LaborCategory.WATER, 1),
    DefaultPriority(LaborCategory.PREFECTURES, 3),
    DefaultPriority(LaborCategory.MILITARY, 2),
    DefaultPriority(LaborCategory.FOOD_PRODUCTION, 4),
    DefaultPriority(LaborCategory.INDUSTRY_COMMERCE, 2),
    DefaultPriority(LaborCategory.ENTERTAINMENT, 1),
    DefaultPriority(LaborCategory.HEALTH_EDUCATION, 1),
    DefaultPriority(LaborCategory.GOVERNANCE_RELIGION, 1),
)

/**
 * Стартовый идентификатор здания для ротации водных зданий (`start_building_id`,
 * `labor.c:312`) — function-local static `allocate_workers_to_water` →
 * файловый `private var` (видимость как у C-`static`).
 *
 * Ротация: скан водных зданий начинается с этого идентификатора (первое
 * назначенное здание предыдущего вызова); сбрасывается в 0 перед циклом и в 1
 * после (см. [allocateWorkersToWater]).
 */
private var startBuildingId = 1

/**
 * Процент безработицы (`city_labor_unemployment_percentage`, `labor.c:58–61`).
 *
 * @return Процент безработицы города
 */
fun cityLaborUnemploymentPercentage(): Int = cityData.labor.unemploymentPercentage

/**
 * Процент безработицы для сената (`city_labor_unemployment_percentage_for_senate`,
 * `labor.c:63–66`).
 *
 * @return Отложенный процент безработицы (задержка при росте —
 * [checkEmployment])
 */
fun cityLaborUnemploymentPercentageForSenate(): Int = cityData.labor.unemploymentPercentageForSenate

/**
 * Число работников, нужных городу (`city_labor_workers_needed`, `labor.c:68–71`).
 *
 * @return Число нужных городу работников
 */
fun cityLaborWorkersNeeded(): Int = cityData.labor.workersNeeded

/**
 * Число занятых работников (`city_labor_workers_employed`, `labor.c:73–76`).
 *
 * @return Число занятых работников
 */
fun cityLaborWorkersEmployed(): Int = cityData.labor.workersEmployed

/**
 * Число безработных работников (`city_labor_workers_unemployed`, `labor.c:78–81`).
 *
 * @return Число безработных работников
 */
fun cityLaborWorkersUnemployed(): Int = cityData.labor.workersUnemployed

/**
 * Ставка содержания работников (`city_labor_wages`, `labor.c:83–86`).
 *
 * @return Ставка содержания (0..100)
 */
fun cityLaborWages(): Int = cityData.labor.wages

/**
 * Изменяет ставку содержания работников (`city_labor_change_wages`,
 * `labor.c:88–92`).
 *
 * @param amount Прибавка к ставке (может быть отрицательной)
 */
fun cityLaborChangeWages(amount: Int) {
    cityData.labor.wages += amount
    cityData.labor.wages = calcBound(cityData.labor.wages, 0, 100)
}

/**
 * Ставка содержания работников в Rome (`city_labor_wages_rome`, `labor.c:94–97`).
 *
 * @return Ставка содержания в Rome
 */
fun cityLaborWagesRome(): Int = cityData.labor.wagesRome

/**
 * Повышает ставку содержания в Rome (`city_labor_raise_wages_rome`,
 * `labor.c:99–109`).
 *
 * C-quirk: `random_byte_alt()` — `int8_t` в C, здесь `Int` (правило
 * «Int везде»); `randomByteAlt` — заглушка (возврат 0), поэтому ставка
 * растёт на 1, не на 1–4, за вызов.
 *
 * @return 1, если ставка изменена; 0 — уже на потолке 45
 */
fun cityLaborRaiseWagesRome(): Int {
    if (cityData.labor.wagesRome >= 45) {
        return 0
    }
    cityData.labor.wagesRome += 1 + (randomByteAlt() and 3)
    if (cityData.labor.wagesRome > 45) {
        cityData.labor.wagesRome = 45
    }
    return 1
}

/**
 * Понижает ставку содержания в Rome (`city_labor_lower_wages_rome`,
 * `labor.c:111–118`).
 *
 * C-quirk: без нижнего зажима (C `int8_t` → `Int`, правило «Int везде»);
 * `randomByteAlt` — заглушка (возврат 0), поэтому ставка падает на 1, не на
 * 1–4, за вызов.
 *
 * @return 1, если ставка изменена; 0 — уже на полу 5
 */
fun cityLaborLowerWagesRome(): Int {
    if (cityData.labor.wagesRome <= 5) {
        return 0
    }
    cityData.labor.wagesRome -= 1 + (randomByteAlt() and 3)
    return 1
}

/**
 * Данные категории работников (`city_labor_category`, `labor.c:120–123`).
 *
 * C-функция возвращает `const labor_category_data *` — указатель на элемент
 * `categories[10]`; Kotlin-порт возвращает сам элемент массива
 * [LaborCategoryData] (ссылочный тип, копия не создаётся) — мутации результата
 * видны через `cityData.labor`.
 *
 * @param category Индекс категории (0..9)
 * @return Данные категории (тот же экземпляр, что и в `cityData.labor`)
 */
fun cityLaborCategory(category: Int): LaborCategoryData = cityData.labor.categories[category]

/**
 * Расчёт работников города (`city_labor_calculate_workers`, `labor.c:125–131`).
 *
 * C-quirk: [cityPopulationPeopleOfWorkingAge] — заглушка (возврат 0), поэтому
 * `workingAge = 0` → `workersAvailable = 0` — работники не распределяются до
 * переноса `city/population.c`.
 *
 * @param numPlebs Число жителей плебеев (дома ниже виллы)
 * @param numPatricians Число жителей патрициев (дома от виллы и выше)
 */
fun cityLaborCalculateWorkers(numPlebs: Int, numPatricians: Int) {
    cityData.population.percentagePlebs = Calc.calcPercentage(numPlebs, numPlebs + numPatricians)
    cityData.population.workingAge = calcAdjustWithPercentage(cityPopulationPeopleOfWorkingAge(), 60)
    cityData.labor.workersAvailable = calcAdjustWithPercentage(
        cityData.population.workingAge, cityData.population.percentagePlebs)
}

/**
 * Законсервирована ли промышленность здания (`is_industry_disabled`,
 * `labor.c:133–142`).
 *
 * C-quirk: диапазон типа `BUILDING_WHEAT_FARM..BUILDING_POTTERY_WORKSHOP`
 * (100–114) — сравнение через [BuildingType.value].
 *
 * @param b Здание
 * @return 1, если тип в диапазоне и ресурс законсервирован (`mothballed`)
 */
private fun isIndustryDisabled(b: Building): Int {
    if (b.type.value < BuildingType.WHEAT_FARM.value || b.type.value > BuildingType.POTTERY_WORKSHOP.value) {
        return 0
    }
    val resource = b.outputResourceId
    if (cityData.resource.mothballed[resource] != 0) {
        return 1
    }
    return 0
}

/**
 * Должны ли у здания быть работники (`should_have_workers`, `labor.c:144–167`).
 *
 * Ветви C: категория `-1` → 0; ипподром с `prevPartBuildingId` (часть большого
 * ипподрома) → 0; продовольствие/промышленность с законсервированным ресурсом
 * → 0; инженерное дело и вода → всегда 1 (комментарий C «always covered»);
 * при `checkAccess` — `housesCovered > 0 ? 1 : 0`; иначе 1.
 *
 * @param b Здание
 * @param category Категория работников (`LaborCategory.value` или `-1`)
 * @param checkAccess Проверять ли покрытие домов
 * @return 1, если работники нужны
 */
private fun shouldHaveWorkers(b: Building, category: Int, checkAccess: Int): Int {
    if (category < 0) {
        return 0
    }

    if (category == LaborCategory.ENTERTAINMENT.value) {
        if (b.type == BuildingType.HIPPODROME && b.prevPartBuildingId != 0) {
            return 0
        }
    } else if (category == LaborCategory.FOOD_PRODUCTION.value || category == LaborCategory.INDUSTRY_COMMERCE.value) {
        if (isIndustryDisabled(b) != 0) {
            return 0
        }
    }
    // engineering and water are always covered
    if (category == LaborCategory.ENGINEERING.value || category == LaborCategory.WATER.value) {
        return 1
    }
    if (checkAccess != 0) {
        return if (b.housesCovered > 0) 1 else 0
    }
    return 1
}

/**
 * Считает нужных работников по категориям (`calculate_workers_needed_per_category`,
 * `labor.c:169–191`).
 *
 * Сбрасывает все 10 категорий (`MAX_CATS`), затем по зданиям 1..MAX_BUILDINGS-1
 * в состоянии `IN_USE`: присваивает `laborCategory` здания из таблицы, при
 * [shouldHaveWorkers] добавляет работников/дома/здания категории.
 */
private fun calculateWorkersNeededPerCategory() {
    for (cat in 0 until MAX_CATS) {
        cityData.labor.categories[cat].buildings = 0
        cityData.labor.categories[cat].totalHousesCovered = 0
        cityData.labor.categories[cat].workersAllocated = 0
        cityData.labor.categories[cat].workersNeeded = 0
    }
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value) {
            continue
        }
        val category = CATEGORY_FOR_BUILDING_TYPE[b.type.value]
        b.laborCategory = category
        if (shouldHaveWorkers(b, category, 1) == 0) {
            continue
        }
        cityData.labor.categories[category].workersNeeded += ModelRegistry.modelGetBuilding(b.type).laborers
        cityData.labor.categories[category].totalHousesCovered += b.housesCovered
        cityData.labor.categories[category].buildings++
    }
}

/**
 * Распределяет работников по категориям (`allocate_workers_to_categories`,
 * `labor.c:193–262`).
 *
 * C-quirk'и (перенесены дословно):
 * - накопление `workers_needed` и сброс `workers_allocated` — по `MAX_CATS`
 *   (10 категорий);
 * - цикл приоритетов `p = 1..9` сканирует категории `c < 9`: категория 9
 *   (существование — `MAX_CATS = 10`) не сканируется;
 * - round-robin — `p < 9` (9 записей [DEFAULT_PRIORITY]) с guard-счётчиком
 *   (`guard >= workers_available` — выход) и внутренним `break` при
 *   `available <= 0`;
 * - накопление неудовлетворённой потребности — `i < 9`.
 */
private fun allocateWorkersToCategories() {
    var workersNeeded = 0
    for (i in 0 until MAX_CATS) {
        cityData.labor.categories[i].workersAllocated = 0
        workersNeeded += cityData.labor.categories[i].workersNeeded
    }
    cityData.labor.workersNeeded = 0
    if (workersNeeded <= cityData.labor.workersAvailable) {
        for (i in 0 until MAX_CATS) {
            cityData.labor.categories[i].workersAllocated = cityData.labor.categories[i].workersNeeded
        }
        cityData.labor.workersEmployed = workersNeeded
    } else {
        // not enough workers
        var available = cityData.labor.workersAvailable
        // distribute by user-defined priority
        for (p in 1..9) {
            if (available <= 0) break
            for (c in 0 until 9) {
                if (p == cityData.labor.categories[c].priority) {
                    var toAllocate = cityData.labor.categories[c].workersNeeded
                    if (toAllocate > available) {
                        toAllocate = available
                    }
                    cityData.labor.categories[c].workersAllocated = toAllocate
                    available -= toAllocate
                    break
                }
            }
        }
        // (sort of) round-robin distribution over unprioritized categories:
        var guard = 0
        do {
            guard++
            if (guard >= cityData.labor.workersAvailable) {
                break
            }
            for (p in 0 until 9) {
                val cat = DEFAULT_PRIORITY[p].category.value
                if (cityData.labor.categories[cat].priority == 0) {
                    val needed = cityData.labor.categories[cat].workersNeeded
                        - cityData.labor.categories[cat].workersAllocated
                    if (needed > 0) {
                        var toAllocate = DEFAULT_PRIORITY[p].workers
                        if (toAllocate > available) {
                            toAllocate = available
                        }
                        if (toAllocate > needed) {
                            toAllocate = needed
                        }
                        cityData.labor.categories[cat].workersAllocated += toAllocate
                        available -= toAllocate
                        if (available <= 0) {
                            break
                        }
                    }
                }
            }
        } while (available > 0)

        cityData.labor.workersEmployed = cityData.labor.workersAvailable
        for (i in 0 until 9) {
            cityData.labor.workersNeeded +=
                cityData.labor.categories[i].workersNeeded - cityData.labor.categories[i].workersAllocated
        }
    }
    cityData.labor.workersUnemployed = cityData.labor.workersAvailable - cityData.labor.workersEmployed
    cityData.labor.unemploymentPercentage =
        Calc.calcPercentage(cityData.labor.workersUnemployed, cityData.labor.workersAvailable)
}

/**
 * Проверяет занятость с задержкой сенаторского процента (`check_employment`,
 * `labor.c:264–286`).
 *
 * C-quirk'и (перенесены дословно):
 * - redundant-ветви сенаторского задержки: обе ветки (`percentage < forSenate`
 *   и `percentage < forSenate + 5`) присваивают `forSenate = percentage`;
 *   иначе `forSenate += 5`, потолок 100 (три ветки, не две);
 * - сообщение публикуется только при переходе `workers_needed` из 0 в >0 и
 *   `gameTimeYear() >= scenarioPropertyStartYear()` (обе — заглушки, `0 >= 0`
 *   — истина).
 */
private fun checkEmployment() {
    val origNeeded = cityData.labor.workersNeeded
    allocateWorkersToCategories()
    // senate unemployment display is delayed when unemployment is rising
    if (cityData.labor.unemploymentPercentage < cityData.labor.unemploymentPercentageForSenate) {
        cityData.labor.unemploymentPercentageForSenate = cityData.labor.unemploymentPercentage
    } else if (cityData.labor.unemploymentPercentage < cityData.labor.unemploymentPercentageForSenate + 5) {
        cityData.labor.unemploymentPercentageForSenate = cityData.labor.unemploymentPercentage
    } else {
        cityData.labor.unemploymentPercentageForSenate += 5
    }
    if (cityData.labor.unemploymentPercentageForSenate > 100) {
        cityData.labor.unemploymentPercentageForSenate = 100
    }

    // workers needed message
    if (origNeeded == 0 && cityData.labor.workersNeeded > 0) {
        if (gameTimeYear() >= scenarioPropertyStartYear()) {
            cityMessagePostWithMessageDelay(MESSAGE_CAT_WORKERS_NEEDED, 0, MESSAGE_WORKERS_NEEDED, 6)
        }
    }
}

/**
 * Присваивает зданиям вес покрытия домов (`set_building_worker_weight`,
 * `labor.c:288–308`).
 *
 * Водным зданиям в состоянии `IN_USE` — `calcPercentage(100, buildings)`
 * категории «вода» (C-quirk: при 0 водных зданий `calcPercentage` возвращает 0
 * — защита `total == 0`, `core/calc.c:8–16`); остальным с `housesCovered > 0`
 * — `calcPercentage(100 * housesCovered, totalHousesCovered)`, иначе 0.
 */
private fun setBuildingWorkerWeight() {
    val waterPer10kPerBuilding =
        Calc.calcPercentage(100, cityData.labor.categories[LaborCategory.WATER.value].buildings)
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value) {
            continue
        }
        val cat = CATEGORY_FOR_BUILDING_TYPE[b.type.value]
        if (cat == LaborCategory.WATER.value) {
            b.percentageHousesCovered = waterPer10kPerBuilding
        } else if (cat >= 0) {
            b.percentageHousesCovered = 0
            if (b.housesCovered != 0) {
                b.percentageHousesCovered =
                    Calc.calcPercentage(100 * b.housesCovered,
                        cityData.labor.categories[cat].totalHousesCovered)
            }
        }
    }
}

/**
 * Распределяет работников по водным зданиям (`allocate_workers_to_water`,
 * `labor.c:310–355`).
 *
 * Ротация через [startBuildingId] (C-quirk'и, перенесены дословно): сброс в 0
 * перед циклом; здания с `percentageHousesCovered > 0` получают работников по
 * очереди — покрытые пропускаются (`buildingsToSkip--`), первое непокрытое
 * получает работников и становится точкой старта следующего вызова
 * (`startBuildingId = buildingId`); при полном покрытии
 * (`percentageNotFilled == 0`) каждому зданию — `modelGetBuilding(type).laborers`;
 * после цикла при 0 — сброс в 1. `workersPerBuilding = 1` при полном пропуске
 * (`buildingsToSkip == buildings`).
 *
 * C-цикл `for (guard = 1; guard < MAX_BUILDINGS; guard++, building_id++)` с
 * `continue` — инкременты выполняются и при `continue`, поэтому перенесён
 * `while`-циклом с явными инкрементами.
 */
private fun allocateWorkersToWater() {
    val waterCat = cityData.labor.categories[LaborCategory.WATER.value]

    val percentageNotFilled = 100 - Calc.calcPercentage(waterCat.workersAllocated, waterCat.workersNeeded)

    var buildingsToSkip = calcAdjustWithPercentage(waterCat.buildings, percentageNotFilled)

    val workersPerBuilding: Int
    if (buildingsToSkip == waterCat.buildings) {
        workersPerBuilding = 1
    } else {
        workersPerBuilding = waterCat.workersAllocated / (waterCat.buildings - buildingsToSkip)
    }
    var buildingId = startBuildingId
    startBuildingId = 0
    var guard = 1
    while (guard < MAX_BUILDINGS) {
        guard++
        if (buildingId >= MAX_BUILDINGS) {
            buildingId = 1
        }
        val b = buildingGet(buildingId)
        if (b.state != BuildingState.IN_USE.value ||
            CATEGORY_FOR_BUILDING_TYPE[b.type.value] != LaborCategory.WATER.value
        ) {
            buildingId++
            continue
        }
        b.numWorkers = 0
        if (b.percentageHousesCovered > 0) {
            if (percentageNotFilled > 0) {
                if (buildingsToSkip != 0) {
                    buildingsToSkip--
                } else if (startBuildingId != 0) {
                    b.numWorkers = workersPerBuilding
                } else {
                    startBuildingId = buildingId
                    b.numWorkers = workersPerBuilding
                }
            } else {
                b.numWorkers = ModelRegistry.modelGetBuilding(b.type).laborers
            }
        }
        buildingId++
    }
    if (startBuildingId == 0) {
        // no buildings assigned or full employment
        startBuildingId = 1
    }
}

/**
 * Распределяет работников по не-водным зданиям
 * (`allocate_workers_to_non_water_buildings`, `labor.c:357–435`).
 *
 * Два прохода по зданиям. C-quirk'и (перенесены дословно):
 * - массив `categoryWorkersNeeded` после первого прохода переиспользуется как
 *   «остаток нераспределённых работников» (C-комментарий «watch out»,
 *   `labor.c:399`);
 * - второй проход пропускает воду и категорию «военные» (`labor.c:415`);
 * - вода и `-1` пропускаются в обоих проходах.
 */
private fun allocateWorkersToNonWaterBuildings() {
    val categoryWorkersNeeded = IntArray(MAX_CATS)
    val categoryWorkersAllocated = IntArray(MAX_CATS)
    for (i in 0 until MAX_CATS) {
        categoryWorkersAllocated[i] = 0
        categoryWorkersNeeded[i] =
            if (cityData.labor.categories[i].workersAllocated < cityData.labor.categories[i].workersNeeded) 1 else 0
    }
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value) {
            continue
        }
        val cat = CATEGORY_FOR_BUILDING_TYPE[b.type.value]
        if (cat == LaborCategory.WATER.value || cat < 0) {
            // water is handled by allocate_workers_to_water(void)
            continue
        }
        b.numWorkers = 0
        if (shouldHaveWorkers(b, cat, 0) == 0) {
            continue
        }
        if (b.percentageHousesCovered > 0) {
            val requiredWorkers = ModelRegistry.modelGetBuilding(b.type).laborers
            if (categoryWorkersNeeded[cat] != 0) {
                var numWorkers = calcAdjustWithPercentage(
                    cityData.labor.categories[cat].workersAllocated,
                    b.percentageHousesCovered) / 100
                if (numWorkers > requiredWorkers) {
                    numWorkers = requiredWorkers
                }
                b.numWorkers = numWorkers
                categoryWorkersAllocated[cat] += numWorkers
            } else {
                b.numWorkers = requiredWorkers
            }
        }
    }
    for (i in 0 until MAX_CATS) {
        if (categoryWorkersNeeded[i] != 0) {
            // watch out: category_workers_needed is now reset to 'unallocated workers available'
            if (categoryWorkersAllocated[i] >= cityData.labor.categories[i].workersAllocated) {
                categoryWorkersNeeded[i] = 0
                categoryWorkersAllocated[i] = 0
            } else {
                categoryWorkersNeeded[i] =
                    cityData.labor.categories[i].workersAllocated - categoryWorkersAllocated[i]
            }
        }
    }
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value) {
            continue
        }
        val cat = CATEGORY_FOR_BUILDING_TYPE[b.type.value]
        if (cat < 0 || cat == LaborCategory.WATER.value || cat == LaborCategory.MILITARY.value) {
            continue
        }
        if (shouldHaveWorkers(b, cat, 0) == 0) {
            continue
        }
        if (b.percentageHousesCovered > 0 && categoryWorkersNeeded[cat] != 0) {
            val requiredWorkers = ModelRegistry.modelGetBuilding(b.type).laborers
            if (b.numWorkers < requiredWorkers) {
                val needed = requiredWorkers - b.numWorkers
                if (needed > categoryWorkersNeeded[cat]) {
                    b.numWorkers += categoryWorkersNeeded[cat]
                    categoryWorkersNeeded[cat] = 0
                } else {
                    b.numWorkers += needed
                    categoryWorkersNeeded[cat] -= needed
                }
            }
        }
    }
}

/**
 * Распределяет работников по зданиям (`allocate_workers_to_buildings`,
 * `labor.c:437–442`) — последовательность: вес → вода → остальные.
 */
private fun allocateWorkersToBuildings() {
    setBuildingWorkerWeight()
    allocateWorkersToWater()
    allocateWorkersToNonWaterBuildings()
}

/**
 * Распределяет работников по категориям и зданиям (`city_labor_allocate_workers`,
 * `labor.c:444–448`).
 */
fun cityLaborAllocateWorkers() {
    allocateWorkersToCategories()
    allocateWorkersToBuildings()
}

/**
 * Полный цикл обновления работников (`city_labor_update`, `labor.c:450–455`):
 * нужные по категориям → занятость с задержкой сенаторского процента →
 * распределение по зданиям.
 */
fun cityLaborUpdate() {
    calculateWorkersNeededPerCategory()
    checkEmployment()
    allocateWorkersToBuildings()
}

/**
 * Устанавливает приоритет категории работников (`city_labor_set_priority`,
 * `labor.c:457–498`).
 *
 * Ранний возврат при равенстве приоритета; иначе сдвиг приоритетов других
 * категорий по четырём ветвям C (установка/снятие/понижение/повышение) с
 * диапазонами `fromPrio..toPrio`; C-quirk: цикл сдвига `i < 9` — категория 9
 * не сканируется; затем [cityLaborAllocateWorkers].
 *
 * @param category Индекс категории (0..9)
 * @param newPriority Новый приоритет (0 — без приоритета)
 */
fun cityLaborSetPriority(category: Int, newPriority: Int) {
    val oldPriority = cityData.labor.categories[category].priority
    if (oldPriority == newPriority) {
        return
    }
    val shift: Int
    val fromPrio: Int
    val toPrio: Int
    if (oldPriority == 0 && newPriority != 0) {
        // shift all bigger than 'new_priority' by one down (+1)
        shift = 1
        fromPrio = newPriority
        toPrio = 9
    } else if (oldPriority != 0 && newPriority == 0) {
        // shift all bigger than 'old_priority' by one up (-1)
        shift = -1
        fromPrio = oldPriority
        toPrio = 9
    } else if (newPriority < oldPriority) {
        // shift all between new and old by one down (+1)
        shift = 1
        fromPrio = newPriority
        toPrio = oldPriority
    } else {
        // shift all between old and new by one up (-1)
        shift = -1
        fromPrio = oldPriority
        toPrio = newPriority
    }
    cityData.labor.categories[category].priority = newPriority
    for (i in 0 until 9) {
        if (i == category) {
            continue
        }
        val currentPriority = cityData.labor.categories[i].priority
        if (fromPrio <= currentPriority && currentPriority <= toPrio) {
            cityData.labor.categories[i].priority += shift
        }
    }
    cityLaborAllocateWorkers()
}

/**
 * Максимальный выбираемый приоритет категории (`city_labor_max_selectable_priority`,
 * `labor.c:500–513`).
 *
 * C-quirk: счётчик категорий — `i < 9` (категория 9 не сканируется).
 *
 * @param category Индекс категории (0..9)
 * @return Число категорий с приоритетом > 0, плюс 1 при `max < 9` и нулевом
 *   приоритете категории `category` (место под новый приоритет)
 */
fun cityLaborMaxSelectablePriority(category: Int): Int {
    var max = 0
    for (i in 0 until 9) {
        if (cityData.labor.categories[i].priority > 0) {
            max++
        }
    }
    if (max < 9 && cityData.labor.categories[category].priority == 0) {
        // allow space for new priority
        max++
    }
    return max
}