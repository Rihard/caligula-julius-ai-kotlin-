package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.BuildingState
import com.bsl90.exp.julius.building.MAX_BUILDINGS
import com.bsl90.exp.julius.building.buildingGet
import com.bsl90.exp.julius.building.housePopulationAddToCity
import com.bsl90.exp.julius.building.housePopulationRemoveFromCity
import com.bsl90.exp.julius.core.CONFIG_GP_FIX_100_YEAR_GHOSTS
import com.bsl90.exp.julius.core.calcAdjustWithPercentage
import com.bsl90.exp.julius.core.configGet
import com.bsl90.exp.julius.core.randomFromPool

/**
 * Перепись населения города — порт `city/population.c` (+ `city/population.h`).
 *
 * Один C-модуль — один Kotlin-файл: послойная возрастная перепись
 * `at_age[100]` с добавлением и удалением людей (обычным, бездомных, после
 * сноса дома, по запросу войск), помесячная история населения (кольцевой
 * буфер 2400 значений), годовой цикл (старение возрастов, смерти по здоровью,
 * рождения по децениевам), статистика ёмкости домов и населения по типам
 * домов, проверка согласованности переписи.
 *
 * Собственного static-состояния модуль не имеет — все чтения/записи идут
 * через [cityData.population] ([CityDataPopulation], `city/data_private.h`).
 *
 * Зависимости-заглушки (вызываются как есть):
 * - [com.bsl90.exp.julius.core.randomFromPool] — всегда 0 до переноса
 *   `core/random.c`: послойная перепись «вырождена» (возраст 0/20);
 * - [com.bsl90.exp.julius.core.calcAdjustWithPercentage] — тождество до
 *   переноса `core/calc.c`: рождения и смерти считаются без процентной
 *   поправки;
 * - [com.bsl90.exp.julius.core.configGet] — всегда 0 до переноса
 *   `core/config.c`: ветка `configGet(CONFIG_GP_FIX_100_YEAR_GHOSTS)` в
 *   [yearlyAdvanceAgesAndCalculateDeaths] всегда берёт else-ветку («ghosts» —
 *   удаляет `removed`).
 */

/**
 * Рождения по децениевам возраста (`BIRTHS_PER_AGE_DECENNIUM`) —
 * `population.c:10–12`: static const `int[10]`, индекс — децение возраста
 * (0 — 0–9 лет, …, 9 — 90–99 лет). Значения дословно из C.
 */
private val BIRTHS_PER_AGE_DECENNIUM = intArrayOf(0, 3, 16, 9, 2, 0, 0, 0, 0, 0)

/**
 * Смерти по здоровью и децению возраста
 * (`DEATHS_PER_HEALTH_PER_AGE_DECENNIUM`) — `population.c:14–26`: static
 * const `int[11][10]`, индексация `[health / 10][decennium]` — C-порядок
 * [health-корзина][децение] сохранён. Значения дословно из C.
 */
private val DEATHS_PER_HEALTH_PER_AGE_DECENNIUM = arrayOf(
    intArrayOf(20, 10, 5, 10, 20, 30, 50, 85, 100, 100),
    intArrayOf(15, 8, 4, 8, 16, 25, 45, 70, 90, 100),
    intArrayOf(10, 6, 2, 6, 12, 20, 30, 55, 80, 90),
    intArrayOf(5, 4, 0, 4, 8, 15, 25, 40, 65, 80),
    intArrayOf(3, 2, 0, 2, 6, 12, 20, 30, 50, 70),
    intArrayOf(2, 0, 0, 0, 4, 8, 15, 25, 40, 60),
    intArrayOf(1, 0, 0, 0, 2, 6, 12, 20, 30, 50),
    intArrayOf(0, 0, 0, 0, 0, 4, 8, 15, 20, 40),
    intArrayOf(0, 0, 0, 0, 0, 2, 6, 10, 15, 30),
    intArrayOf(0, 0, 0, 0, 0, 0, 4, 5, 10, 20),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 2, 5, 10),
)

/**
 * Уровень дома «большая палатка» (`HOUSE_LARGE_TENT`) — enum `house_level`,
 * `building/type.h:137`: значение 1. Это значение `house_level`, а не
 * `building_type` (`BuildingType.HOUSE_LARGE_TENT.value = 11`) —
 * переиспользовать enum нельзя (прецедент — private-константы в
 * `building/HousePopulation.kt`).
 */
private const val HOUSE_LARGE_TENT = 1

/**
 * Уровень дома «большая хижина» (`HOUSE_LARGE_SHACK`) — enum `house_level`,
 * `building/type.h:139`: значение 3.
 */
private const val HOUSE_LARGE_SHACK = 3

/**
 * Уровень дома «большой инсула» (`HOUSE_LARGE_INSULA`) — enum `house_level`,
 * `building/type.h:146`: значение 10.
 */
private const val HOUSE_LARGE_INSULA = 10

/**
 * Уровень дома «маленькая вилла» (`HOUSE_SMALL_VILLA`) — enum `house_level`,
 * `building/type.h:148`: значение 12.
 */
private const val HOUSE_SMALL_VILLA = 12

/**
 * Число жителей города (`city_population`).
 *
 * @return Число жителей города (`cityData.population.population`)
 */
fun cityPopulation(): Int = cityData.population.population

/**
 * Число жителей школьного возраста (`city_population_school_age`).
 *
 * @return Число жителей школьного возраста (`cityData.population.schoolAge`)
 */
fun cityPopulationSchoolAge(): Int = cityData.population.schoolAge

/**
 * Число жителей академического возраста (`city_population_academy_age`).
 *
 * @return Число жителей академического возраста
 *   (`cityData.population.academyAge`)
 */
fun cityPopulationAcademyAge(): Int = cityData.population.academyAge

/**
 * Последний использованный дом при добавлении жителей
 * (`city_population_last_used_house_add`).
 *
 * @return Id последнего использованного дома
 *   (`cityData.population.lastUsedHouseAdd`)
 */
fun cityPopulationLastUsedHouseAdd(): Int = cityData.population.lastUsedHouseAdd

/**
 * Запоминает дом при добавлении жителей
 * (`city_population_set_last_used_house_add`).
 *
 * @param buildingId Id дома
 */
fun cityPopulationSetLastUsedHouseAdd(buildingId: Int) {
    cityData.population.lastUsedHouseAdd = buildingId
}

/**
 * Последний использованный дом при удалении жителей
 * (`city_population_last_used_house_remove`).
 *
 * @return Id последнего использованного дома
 *   (`cityData.population.lastUsedHouseRemove`)
 */
fun cityPopulationLastUsedHouseRemove(): Int = cityData.population.lastUsedHouseRemove

/**
 * Запоминает дом при удалении жителей
 * (`city_population_set_last_used_house_remove`).
 *
 * @param buildingId Id дома
 */
fun cityPopulationSetLastUsedHouseRemove(buildingId: Int) {
    cityData.population.lastUsedHouseRemove = buildingId
}

/**
 * Обнуляет статистику ёмкости населения города
 * (`city_population_clear_capacity`).
 */
fun cityPopulationClearCapacity() {
    cityData.population.totalCapacity = 0
    cityData.population.roomInHouses = 0
}

/**
 * Добавляет вклад дома в ёмкость населения города
 * (`city_population_add_capacity`).
 *
 * @param peopleInHouse Число жителей в доме
 * @param maxPeople Максимальное число жителей дома
 */
fun cityPopulationAddCapacity(peopleInHouse: Int, maxPeople: Int) {
    cityData.population.totalCapacity += maxPeople
    cityData.population.roomInHouses += maxPeople - peopleInHouse
}

/**
 * Пересчитывает население города по переписи (`recalculate_population`).
 *
 * Сумма `at_age[0..99]` записывается в `population`; при превышении
 * обновляется `highest_ever`.
 */
private fun recalculatePopulation() {
    cityData.population.population = 0
    for (i in 0 until 100) {
        cityData.population.population += cityData.population.atAge[i]
    }
    if (cityData.population.population > cityData.population.highestEver) {
        cityData.population.highestEver = cityData.population.population
    }
}

/**
 * Добавляет людей в послойную перепись (`add_to_census`).
 *
 * Возраст каждого человека — `randomFromPool(index++) and 0x3f` (маска 63);
 * чередование `odd = 1 - odd` на каждой итерации (в C — инкремент-выражение
 * `for`-цикла, здесь — та же операция в конце тела): возраст > 50 → −30,
 * возраст < 10 и `odd` → +20. До переноса `core/random.c`
 * [com.bsl90.exp.julius.core.randomFromPool] всегда возвращает 0 — добавляются
 * только возраста 0 (чётные итерации) и 20 (нечётные).
 *
 * @param numPeople Количество добавляемых людей
 */
private fun addToCensus(numPeople: Int) {
    var odd = 0
    var index = 0
    for (i in 0 until numPeople) {
        var age = randomFromPool(index++) and 0x3f // 63
        if (age > 50) {
            age -= 30
        } else if (age < 10 && odd != 0) {
            age += 20
        }
        cityData.population.atAge[age]++
        odd = 1 - odd
    }
}

/**
 * Удаляет людей из послойной переписи (`remove_from_census`).
 *
 * Два прохода: первый — случайные возраста (`randomFromPool(index++) and
 * 0x3f`, до 63) с лимитом 100 пустых корзин; если случайный проход не сработал
 * — второй, детерминированный: от возраста 10 с заворотом `age >= 100 → 0` и
 * тем же лимитом 100 пустых корзин. В C параметр `num_people` мутируется
 * локально; здесь — локальная копия [remaining].
 *
 * @param numPeople Количество удаляемых людей
 */
private fun removeFromCensus(numPeople: Int) {
    var index = 0
    var emptyBuckets = 0
    var remaining = numPeople
    // remove people randomly up to age 63
    while (remaining > 0 && emptyBuckets < 100) {
        val age = randomFromPool(index++) and 0x3f
        if (cityData.population.atAge[age] <= 0) {
            emptyBuckets++
        } else {
            cityData.population.atAge[age]--
            remaining--
            emptyBuckets = 0
        }
    }
    // if random didn't work: remove from age 10 and up
    emptyBuckets = 0
    var age = 10
    while (remaining > 0 && emptyBuckets < 100) {
        if (cityData.population.atAge[age] <= 0) {
            emptyBuckets++
        } else {
            cityData.population.atAge[age]--
            remaining--
            emptyBuckets = 0
        }
        age++
        if (age >= 100) {
            age = 0
        }
    }
}

/**
 * Удаляет людей из переписи внутри децения (`remove_from_census_in_age_decennium`).
 *
 * Цикл по 10 возрастам децения (`10 * decennium + age`) с заворотом
 * `age >= 10 → 0` и лимитом 10 пустых корзин. В C параметр `num_people`
 * мутируется локально; здесь — локальная копия [remaining].
 *
 * @param decennium Децение возраста (0–9)
 * @param numPeople Количество удаляемых людей
 */
private fun removeFromCensusInAgeDecennium(decennium: Int, numPeople: Int) {
    var emptyBuckets = 0
    var age = 0
    var remaining = numPeople
    while (remaining > 0 && emptyBuckets < 10) {
        if (cityData.population.atAge[10 * decennium + age] <= 0) {
            emptyBuckets++
        } else {
            cityData.population.atAge[10 * decennium + age]--
            remaining--
            emptyBuckets = 0
        }
        age++
        if (age >= 10) {
            age = 0
        }
    }
}

/**
 * Сумма людей децения возраста (`get_people_in_age_decennium`).
 *
 * @param decennium Децение возраста (0–9)
 * @return Число людей в децении (сумма `at_age[10 * decennium .. +9]`)
 */
private fun getPeopleInAgeDecennium(decennium: Int): Int {
    var pop = 0
    for (i in 0 until 10) {
        pop += cityData.population.atAge[10 * decennium + i]
    }
    return pop
}

/**
 * Добавляет людей в город (`city_population_add`).
 *
 * @param numPeople Количество добавляемых людей
 */
fun cityPopulationAdd(numPeople: Int) {
    cityData.population.lastChange = numPeople
    addToCensus(numPeople)
    recalculatePopulation()
}

/**
 * Удаляет людей из города (`city_population_remove`).
 *
 * @param numPeople Количество удаляемых людей
 */
fun cityPopulationRemove(numPeople: Int) {
    cityData.population.lastChange = -numPeople
    removeFromCensus(numPeople)
    recalculatePopulation()
}

/**
 * Добавляет людей, возвращающихся из бездомных (`city_population_add_homeless`).
 *
 * @param numPeople Количество добавляемых людей
 */
fun cityPopulationAddHomeless(numPeople: Int) {
    cityData.population.lostHomeless -= numPeople
    addToCensus(numPeople)
    recalculatePopulation()
}

/**
 * Удаляет людей, ставших бездомными (`city_population_remove_homeless`).
 *
 * @param numPeople Количество удаляемых людей
 */
fun cityPopulationRemoveHomeless(numPeople: Int) {
    cityData.population.lostHomeless += numPeople
    removeFromCensus(numPeople)
    recalculatePopulation()
}

/**
 * Удаляет людей, потерявших дом после сноса
 * (`city_population_remove_home_removed`).
 *
 * @param numPeople Количество удалённых людей
 */
fun cityPopulationRemoveHomeRemoved(numPeople: Int) {
    cityData.population.lostRemoval += numPeople
    removeFromCensus(numPeople)
    recalculatePopulation()
}

/**
 * Удаляет людей по запросу войск (`city_population_remove_for_troop_request`).
 *
 * Удаление из домов выполняет [housePopulationRemoveFromCity] (фактическое
 * число — [removed]), из переписи удаляется [removed], но в накопитель
 * `lostTroopRequest` пишется **запрошенное** число [numPeople] (C-quirk —
 * `population.c:201`).
 *
 * @param numPeople Количество запрошенных людей
 */
fun cityPopulationRemoveForTroopRequest(numPeople: Int) {
    val removed = housePopulationRemoveFromCity(numPeople)
    removeFromCensus(removed)
    cityData.population.lostTroopRequest += numPeople
    recalculatePopulation()
}

/**
 * Число жителей работоспособного возраста
 * (`city_population_people_of_working_age`).
 *
 * @return Сумма децениев 2–4 (жители 20–49 лет)
 */
fun cityPopulationPeopleOfWorkingAge(): Int =
    getPeopleInAgeDecennium(2) +
        getPeopleInAgeDecennium(3) +
        getPeopleInAgeDecennium(4)

/**
 * Сумма людей в диапазоне возрастов (`get_people_aged_between`).
 *
 * @param min Начальный возраст (включительно)
 * @param max Конечный возраст (исключительно)
 * @return Число людей в диапазоне `[min, max)`
 */
private fun getPeopleAgedBetween(min: Int, max: Int): Int {
    var pop = 0
    for (i in min until max) {
        pop += cityData.population.atAge[i]
    }
    return pop
}

/**
 * Пересчитывает возрасты школьного и академического населения
 * (`city_population_calculate_educational_age`).
 *
 * `schoolAge` — возрасты 0–13, `academyAge` — возрасты 14–20.
 */
fun cityPopulationCalculateEducationalAge() {
    cityData.population.schoolAge = getPeopleAgedBetween(0, 14)
    cityData.population.academyAge = getPeopleAgedBetween(14, 21)
}

/**
 * Записывает текущее население в помесячную историю
 * (`city_population_record_monthly`).
 *
 * Кольцевой буфер 2400 значений: C-постинкремент
 * `values[next_index++]` расщеплён на промежуточную [idx] (прочитать,
 * записать, `nextIndex = idx + 1`), заворот `>= 2400 → 0`, затем `count++`.
 */
fun cityPopulationRecordMonthly() {
    val monthly = cityData.population.monthly
    val idx = monthly.nextIndex
    monthly.values[idx] = cityData.population.population
    monthly.nextIndex = idx + 1
    if (monthly.nextIndex >= 2400) {
        monthly.nextIndex = 0
    }
    monthly.count++
}

/**
 * Число записей помесячной истории (`city_population_monthly_count`).
 *
 * @return Число записей (`cityData.population.monthly.count`)
 */
fun cityPopulationMonthlyCount(): Int = cityData.population.monthly.count

/**
 * Население за месяц истории (`city_population_at_month`).
 *
 * При `count > maxMonths` начало смещается на `count + 2400 - maxMonths`
 * (самый старый из запрошенных месяцев), индекс — `(startOffset + month) % 2400`.
 *
 * @param maxMonths Максимальное число месяцев в окне истории
 * @param month Индекс месяца в окне (0 — самый старый)
 * @return Население за месяц
 */
fun cityPopulationAtMonth(maxMonths: Int, month: Int): Int {
    var startOffset = 0
    if (cityData.population.monthly.count > maxMonths) {
        startOffset = cityData.population.monthly.count + 2400 - maxMonths
    }
    val index = (startOffset + month) % 2400
    return cityData.population.monthly.values[index]
}

/**
 * Число людей указанного возраста (`city_population_at_age`).
 *
 * @param age Возраст (0–99)
 * @return Число людей этого возраста (`cityData.population.atAge[age]`)
 */
fun cityPopulationAtAge(age: Int): Int = cityData.population.atAge[age]

/**
 * Число людей указанного уровня дома (`city_population_at_level`).
 *
 * @param houseLevel Уровень дома (0–19)
 * @return Число людей этого уровня (`cityData.population.atLevel[houseLevel]`)
 */
fun cityPopulationAtLevel(houseLevel: Int): Int = cityData.population.atLevel[houseLevel]

/**
 * Годовое старение возрастов и расчёт смертей
 * (`yearly_advance_ages_and_calculate_deaths`).
 *
 * Сдвиг возрастов: `at_age[99]` — в [aged100], `at_age[age] = at_age[age-1]`
 * для 99→1, `at_age[0] = 0`. Цикл децениев 9→0: смерти по таблице
 * [DEATHS_PER_HEALTH_PER_AGE_DECENNIUM] (`health.value / 10` — корзина
 * здоровья) через [calcAdjustWithPercentage] (заглушка — тождество до
 * переноса `core/calc.c`); `removed = housePopulationRemoveFromCity(deaths +
 * aged100)`; ветка `configGet(CONFIG_GP_FIX_100_YEAR_GHOSTS)` (заглушка —
 * всегда 0 до переноса `core/config.c`): 1 — удалять `deaths`, 0 — «ghosts» —
 * удалять `removed` (оригинальный C3 удаляет и смерти, и aged100 — «призраки»);
 * `yearlyDeaths += removed`; [aged100] обнуляется после первой итерации.
 */
private fun yearlyAdvanceAgesAndCalculateDeaths() {
    var aged100 = cityData.population.atAge[99]
    for (age in 99 downTo 1) {
        cityData.population.atAge[age] = cityData.population.atAge[age - 1]
    }
    cityData.population.atAge[0] = 0
    cityData.population.yearlyDeaths = 0
    for (decennium in 9 downTo 0) {
        val people = getPeopleInAgeDecennium(decennium)
        val deathPercentage = DEATHS_PER_HEALTH_PER_AGE_DECENNIUM[cityData.health.value / 10][decennium]
        val deaths = calcAdjustWithPercentage(people, deathPercentage)
        val removed = housePopulationRemoveFromCity(deaths + aged100)
        if (configGet(CONFIG_GP_FIX_100_YEAR_GHOSTS) != 0) {
            removeFromCensusInAgeDecennium(decennium, deaths)
        } else {
            // Original C3 removes both deaths and aged100, which creates "ghosts".
            // It should be deaths only; now aged100 are removed from census while
            // they weren't *in* the census anymore
            removeFromCensusInAgeDecennium(decennium, removed)
        }
        cityData.population.yearlyDeaths += removed
        aged100 = 0
    }
}

/**
 * Годовой расчёт рождений (`yearly_calculate_births`).
 *
 * Цикл децениев 9→0: рождения по таблице [BIRTHS_PER_AGE_DECENNIUM] через
 * [calcAdjustWithPercentage] (заглушка — тождество), фактическое добавление —
 * [housePopulationAddToCity]; рождения всегда в возраст 0 (`atAge[0] += added`).
 */
private fun yearlyCalculateBirths() {
    cityData.population.yearlyBirths = 0
    for (decennium in 9 downTo 0) {
        val people = getPeopleInAgeDecennium(decennium)
        val births = calcAdjustWithPercentage(people, BIRTHS_PER_AGE_DECENNIUM[decennium])
        val added = housePopulationAddToCity(births)
        cityData.population.atAge[0] += added
        cityData.population.yearlyBirths += added
    }
}

/**
 * Годовой пересчёт населения (`yearly_recalculate_population`).
 *
 * Порядок: сброс флага, `populationLastYear`, пересчёт, `lostRemoval = 0`,
 * накопление `totalAllYears`/`totalYears`, `averagePerYear`. C-quirk: деление
 * `totalAllYears / totalYears` перенесено дословно (деление на ноль при 0 лет
 * — счётчик инкрементируется выше по телу, как в C).
 */
private fun yearlyRecalculatePopulation() {
    cityData.population.yearlyUpdateRequested = 0
    cityData.population.populationLastYear = cityData.population.population
    recalculatePopulation()

    cityData.population.lostRemoval = 0
    cityData.population.totalAllYears += cityData.population.population
    cityData.population.totalYears++
    cityData.population.averagePerYear = cityData.population.totalAllYears / cityData.population.totalYears
}

/**
 * Считает население по типам домов (`calculate_people_per_house_type`).
 *
 * Цикл `1 until MAX_BUILDINGS`; пропуск состояний `UNUSED`/`UNDO`/
 * `DELETED_BY_GAME`/`DELETED_BY_PLAYER`; при `houseSize != 0` — 4
 * **независимых** порога `houseLevel` (не `else if`): палатки
 * (`<= HOUSE_LARGE_TENT`), палатки+хижины (`<= HOUSE_LARGE_SHACK`), большие
 * инсулы и выше (`>= HOUSE_LARGE_INSULA`), виллы и дворцы
 * (`>= HOUSE_SMALL_VILLA`).
 *
 * @return Суммарное население всех домов
 */
private fun calculatePeoplePerHouseType(): Int {
    cityData.population.peopleInTentsShacks = 0
    cityData.population.peopleInVillasPalaces = 0
    cityData.population.peopleInTents = 0
    cityData.population.peopleInLargeInsulaAndAbove = 0
    var total = 0
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.UNUSED.value ||
            b.state == BuildingState.UNDO.value ||
            b.state == BuildingState.DELETED_BY_GAME.value ||
            b.state == BuildingState.DELETED_BY_PLAYER.value
        ) {
            continue
        }
        if (b.houseSize != 0) {
            val pop = b.housePopulation
            total += pop
            if (b.subtypeHouseLevel <= HOUSE_LARGE_TENT) {
                cityData.population.peopleInTents += pop
            }
            if (b.subtypeHouseLevel <= HOUSE_LARGE_SHACK) {
                cityData.population.peopleInTentsShacks += pop
            }
            if (b.subtypeHouseLevel >= HOUSE_LARGE_INSULA) {
                cityData.population.peopleInLargeInsulaAndAbove += pop
            }
            if (b.subtypeHouseLevel >= HOUSE_SMALL_VILLA) {
                cityData.population.peopleInVillasPalaces += pop
            }
        }
    }
    return total
}

/**
 * Запрашивает годовое обновление населения
 * (`city_population_request_yearly_update`).
 *
 * Выставляет флаг `yearlyUpdateRequested` и сразу считает статистику по типам
 * домов ([calculatePeoplePerHouseType]).
 */
fun cityPopulationRequestYearlyUpdate() {
    cityData.population.yearlyUpdateRequested = 1
    calculatePeoplePerHouseType()
}

/**
 * Годовое обновление населения (`city_population_yearly_update`).
 *
 * При флаге `yearlyUpdateRequested`: старение и смерти → рождения → пересчёт
 * ([yearlyAdvanceAgesAndCalculateDeaths], [yearlyCalculateBirths],
 * [yearlyRecalculatePopulation]).
 */
fun cityPopulationYearlyUpdate() {
    if (cityData.population.yearlyUpdateRequested != 0) {
        yearlyAdvanceAgesAndCalculateDeaths()
        yearlyCalculateBirths()
        yearlyRecalculatePopulation()
    }
}

/**
 * Проверяет согласованность переписи с домами
 * (`city_population_check_consistency`).
 *
 * Если людей в домах меньше `population`, разница удаляется из переписи.
 */
fun cityPopulationCheckConsistency() {
    val peopleInHouses = calculatePeoplePerHouseType()
    if (peopleInHouses < cityData.population.population) {
        removeFromCensus(cityData.population.population - peopleInHouses)
    }
}

/**
 * Порядок графика населения (`city_population_graph_order`).
 *
 * @return Порядок графика (`cityData.population.graphOrder`)
 */
fun cityPopulationGraphOrder(): Int = cityData.population.graphOrder

/**
 * Задаёт порядок графика населения (`city_population_set_graph_order`).
 *
 * @param order Порядок графика
 */
fun cityPopulationSetGraphOrder(order: Int) {
    cityData.population.graphOrder = order
}