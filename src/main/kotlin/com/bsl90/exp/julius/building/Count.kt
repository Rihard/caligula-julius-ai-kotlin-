package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.city.ResourceType
import com.bsl90.exp.julius.city.cityBuildingsAddWorkingDock
import com.bsl90.exp.julius.city.cityBuildingsAddWorkingWharf
import com.bsl90.exp.julius.city.cityBuildingsResetDockWharfCounters
import com.bsl90.exp.julius.city.cityBuildingsSetBarracks
import com.bsl90.exp.julius.city.cityHealthAddHospitalWorkers
import com.bsl90.exp.julius.city.cityHealthResetHospitalWorkers
import com.bsl90.exp.julius.core.Buffer
import com.bsl90.exp.julius.figure.FIGURE_STATE_ALIVE
import com.bsl90.exp.julius.figure.figureGet

/**
 * Подсчёт зданий — порт `building/count.c` (+ `building/count.h`).
 *
 * Один C-модуль — один Kotlin-файл: файловые счётчики зданий по типам
 * (`BUILDING_TYPE_MAX` записей) и добывающих зданий по ресурсам
 * (`RESOURCE_MAX` записей), пересчёт по городу (`buildingCountUpdate`)
 * с особой обработкой типов, очистка immigrant-фигур, подсчёт шоу
 * развлечений, ограничение ипподрома, геттеры счётчиков и сериализация
 * в 6 буферов (`buildingCountSaveState`/`buildingCountLoadState`).
 *
 * Счётчики — источник данных для проверок уникальности (казармы, ипподром,
 * сенат) и предупреждений о сырье (`ConstructionBuilding.kt`,
 * `ConstructionWarning.kt`). Сериализация пока никем не вызывается —
 * C-потребитель `game/file_io.c` не портирован.
 */

/**
 * Запись счётчика — порт C `struct record` из `building/count.c:10`.
 *
 * Дефолты 0 соответствуют `memset`-нулевому сбросу в [clearCounters].
 *
 * @property active Число активных зданий (или добывающих зданий ресурса)
 * @property total Общее число зданий (или добывающих зданий ресурса)
 */
private data class CountRecord(
    /** int active — число активных. */
    var active: Int = 0,

    /** int total — общее число. */
    var total: Int = 0,
)

/**
 * Состояние модуля — порт C `static struct { ... } data` из `building/count.c:15`.
 *
 * Два массива записей: по всем типам зданий (индекс — числовое значение
 * [BuildingType]) и по всем ресурсам (индекс — числовое значение
 * [ResourceType]). В C — `static`, поэтому `private object`.
 */
private object CountData {

    /** struct record buildings[BUILDING_TYPE_MAX] — счётчики по типам зданий. */
    val buildings: Array<CountRecord> = Array(BUILDING_TYPE_MAX) { CountRecord() }

    /** struct record industry[RESOURCE_MAX] — счётчики добывающих зданий по ресурсам. */
    val industry: Array<CountRecord> = Array(RESOURCE_MAX) { CountRecord() }
}

/**
 * Сбрасывает все счётчики в 0 (`clear_counters`) — C `memset(&data, 0, sizeof(data))`.
 */
private fun clearCounters() {
    for (record in CountData.buildings) {
        record.active = 0
        record.total = 0
    }
    for (record in CountData.industry) {
        record.active = 0
        record.total = 0
    }
}

/**
 * Увеличивает счётчик зданий типа [type] (`increase_count`).
 *
 * @param type Тип здания
 * @param active Истинно — здание активно (счётчик `active` тоже растёт)
 */
private fun increaseCount(type: BuildingType, active: Boolean) {
    ++CountData.buildings[type.value].total
    if (active) {
        ++CountData.buildings[type.value].active
    }
}

/**
 * Увеличивает счётчик добывающих зданий ресурса [resource]
 * (`increase_industry_count`).
 *
 * @param resource Числовое значение типа ресурса ([ResourceType.value])
 * @param active Истинно — здание активно (счётчик `active` тоже растёт)
 */
private fun increaseIndustryCount(resource: Int, active: Boolean) {
    ++CountData.industry[resource].total
    if (active) {
        ++CountData.industry[resource].active
    }
}

/**
 * Ограничивает счётчики ипподрома единицей (`limit_hippodrome`).
 *
 * Ипподром в городе строится один, поэтому `total` и `active` не могут
 * превысить 1.
 */
private fun limitHippodrome() {
    val hippodrome = CountData.buildings[BuildingType.HIPPODROME.value]
    if (hippodrome.total > 1) {
        hippodrome.total = 1
    }
    if (hippodrome.active > 1) {
        hippodrome.active = 1
    }
}

/**
 * Обновляет счётчики зданий и выполняет побочную работу (`building_count_update`).
 *
 * Сбрасывает все счётчики, счётчики причалов/доков и работников госпиталя,
 * затем проходит по всем зданиям с `i = 1` до `MAX_BUILDINGS - 1`, пропуская
 * здания не в состоянии `IN_USE` и дома (`houseSize != 0`), и накопляет
 * счётчики по типу здания:
 *
 * - развлекательные площадки (`THEATER`, `AMPHITHEATER`, `COLOSSEUM`,
 *   `HIPPODROME`) — помечаются для обновления шоу;
 * - `BARRACKS` — записывается id казармы города;
 * - `HOSPITAL` — накапливаются работники госпиталя;
 * - вода (`RESERVOIR`, `FOUNTAIN`) — активность по водному доступу;
 * - обработка по умолчанию (образование, здоровье, правительство, школы
 *   развлечений, распределение, армия, религия) — активность по работникам;
 * - 15 индустриальных типов (фермы, мастерские) — счётчик индустрии ресурса;
 * - `WHARF` — учитывается работающий причал;
 * - `DOCK` — учитывается работающий док;
 * - неизвестный тип — пропускается.
 *
 * После обработки здания (любая ветка, не default) проверяется immigrant-фигура:
 * если фигура не жива или назначена в другое здание, `immigrantFigureId`
 * сбрасывается в 0. Для развлекательных площадок пересчитывается число шоу
 * (`days1`/`days2` уменьшаются на 1, `numShows` — сумма). В конце счётчики
 * ипподрома ограничиваются единицей.
 *
 * Расхождение с C: ветка `data.entertainment` в Kotlin nullable — при
 * отсутствии создаётся пустая [EntertainmentData] (в C union-ветка у
 * развлекательных площадок всегда присутствует).
 */
fun buildingCountUpdate() {
    clearCounters()
    cityBuildingsResetDockWharfCounters()
    cityHealthResetHospitalWorkers()

    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.houseSize != 0) {
            continue
        }
        var isEntertainmentVenue = false
        val type = b.type
        when (type) {
            // SPECIAL TREATMENT
            // entertainment venues
            BuildingType.THEATER,
            BuildingType.AMPHITHEATER,
            BuildingType.COLOSSEUM,
            BuildingType.HIPPODROME,
                ->
                {
                    isEntertainmentVenue = true
                    increaseCount(type, b.numWorkers > 0)
                }

            BuildingType.BARRACKS -> {
                cityBuildingsSetBarracks(i)
                increaseCount(type, b.numWorkers > 0)
            }

            BuildingType.HOSPITAL -> {
                increaseCount(type, b.numWorkers > 0)
                cityHealthAddHospitalWorkers(b.numWorkers)
            }

            // water
            BuildingType.RESERVOIR,
            BuildingType.FOUNTAIN,
                ->
                {
                    increaseCount(type, b.hasWaterAccess)
                }

            // DEFAULT TREATMENT
            // education
            BuildingType.SCHOOL,
            BuildingType.LIBRARY,
            BuildingType.ACADEMY,
            // health
            BuildingType.BARBER,
            BuildingType.BATHHOUSE,
            BuildingType.DOCTOR,
            // government
            BuildingType.FORUM,
            BuildingType.FORUM_2_UNUSED,
            BuildingType.SENATE_1_UNUSED,
            BuildingType.SENATE,
            // entertainment schools
            BuildingType.ACTOR_COLONY,
            BuildingType.GLADIATOR_SCHOOL,
            BuildingType.LION_HOUSE,
            BuildingType.CHARIOT_MAKER,
            // distribution
            BuildingType.MARKET,
            // military
            BuildingType.MILITARY_ACADEMY,
            // religion
            BuildingType.SMALL_TEMPLE_CERES,
            BuildingType.SMALL_TEMPLE_NEPTUNE,
            BuildingType.SMALL_TEMPLE_MERCURY,
            BuildingType.SMALL_TEMPLE_MARS,
            BuildingType.SMALL_TEMPLE_VENUS,
            BuildingType.LARGE_TEMPLE_CERES,
            BuildingType.LARGE_TEMPLE_NEPTUNE,
            BuildingType.LARGE_TEMPLE_MERCURY,
            BuildingType.LARGE_TEMPLE_MARS,
            BuildingType.LARGE_TEMPLE_VENUS,
            BuildingType.ORACLE,
                ->
                {
                    increaseCount(type, b.numWorkers > 0)
                }

            // industry
            BuildingType.WHEAT_FARM -> increaseIndustryCount(ResourceType.WHEAT.value, b.numWorkers > 0)
            BuildingType.VEGETABLE_FARM -> increaseIndustryCount(ResourceType.VEGETABLES.value, b.numWorkers > 0)
            BuildingType.FRUIT_FARM -> increaseIndustryCount(ResourceType.FRUIT.value, b.numWorkers > 0)
            BuildingType.OLIVE_FARM -> increaseIndustryCount(ResourceType.OLIVES.value, b.numWorkers > 0)
            BuildingType.VINES_FARM -> increaseIndustryCount(ResourceType.VINES.value, b.numWorkers > 0)
            BuildingType.PIG_FARM -> increaseIndustryCount(ResourceType.MEAT.value, b.numWorkers > 0)
            BuildingType.MARBLE_QUARRY -> increaseIndustryCount(ResourceType.MARBLE.value, b.numWorkers > 0)
            BuildingType.IRON_MINE -> increaseIndustryCount(ResourceType.IRON.value, b.numWorkers > 0)
            BuildingType.TIMBER_YARD -> increaseIndustryCount(ResourceType.TIMBER.value, b.numWorkers > 0)
            BuildingType.CLAY_PIT -> increaseIndustryCount(ResourceType.CLAY.value, b.numWorkers > 0)
            BuildingType.WINE_WORKSHOP -> increaseIndustryCount(ResourceType.WINE.value, b.numWorkers > 0)
            BuildingType.OIL_WORKSHOP -> increaseIndustryCount(ResourceType.OIL.value, b.numWorkers > 0)
            BuildingType.WEAPONS_WORKSHOP -> increaseIndustryCount(ResourceType.WEAPONS.value, b.numWorkers > 0)
            BuildingType.FURNITURE_WORKSHOP -> increaseIndustryCount(ResourceType.FURNITURE.value, b.numWorkers > 0)
            BuildingType.POTTERY_WORKSHOP -> increaseIndustryCount(ResourceType.POTTERY.value, b.numWorkers > 0)

            // water-side
            BuildingType.WHARF -> {
                if (b.numWorkers > 0) {
                    // !b->data.industry.fishing_boat_id: нужна лодка, если своей нет
                    val fishingBoatId = b.data.industry?.fishingBoatId ?: 0
                    cityBuildingsAddWorkingWharf(if (fishingBoatId != 0) 0 else 1)
                }
            }

            BuildingType.DOCK -> {
                if (b.numWorkers > 0 && b.hasWaterAccess) {
                    cityBuildingsAddWorkingDock(i)
                }
            }

            else -> continue
        }
        if (b.immigrantFigureId != 0) {
            val f = figureGet(b.immigrantFigureId)
            if (f.state != FIGURE_STATE_ALIVE || f.destinationBuildingId != i) {
                b.immigrantFigureId = 0
            }
        }
        if (isEntertainmentVenue) {
            // update number of shows
            var shows = 0
            val entertainment =
                b.data.entertainment ?: EntertainmentData().also { b.data = b.data.copy(entertainment = it) }
            if (entertainment.days1 > 0) {
                --entertainment.days1
                ++shows
            }
            if (entertainment.days2 > 0) {
                --entertainment.days2
                ++shows
            }
            entertainment.numShows = shows
        }
    }
    limitHippodrome()
}

/**
 * Возвращает число активных зданий данного типа (`building_count_active`).
 *
 * @param type Тип здания
 * @return Число активных зданий этого типа
 */
fun buildingCountActive(type: BuildingType): Int = CountData.buildings[type.value].active

/**
 * Возвращает общее число зданий данного типа (`building_count_total`).
 *
 * @param type Тип здания
 * @return Число зданий этого типа
 */
fun buildingCountTotal(type: BuildingType): Int = CountData.buildings[type.value].total

/**
 * Возвращает число активных добывающих зданий ресурса
 * (`building_count_industry_active`).
 *
 * @param resource Числовое значение типа ресурса ([ResourceType.value])
 * @return Число активных добывающих зданий ресурса
 */
fun buildingCountIndustryActive(resource: Int): Int = CountData.industry[resource].active

/**
 * Возвращает общее число добывающих зданий ресурса
 * (`building_count_industry_total`).
 *
 * @param resource Числовое значение типа ресурса ([ResourceType.value])
 * @return Число добывающих зданий ресурса
 */
fun buildingCountIndustryTotal(resource: Int): Int = CountData.industry[resource].total

/**
 * Сохраняет счётчики в 6 буферов (`building_count_save_state`).
 *
 * Побайтовая транслитерация раскладки C (`building/count.c:233`):
 *
 * - `industry` — `total` всех [RESOURCE_MAX] ресурсов, затем `active` всех
 *   ресурсов;
 * - `culture1` — `total`+`active` театра, амфитеатра, колизея, ипподрома,
 *   школы, библиотеки, академии, парикмахерской, терм, врача, госпиталя,
 *   затем только `total` 5 малых храмов, 5 больших храмов и оракула;
 * - `culture2` — `total`+`active` колонии актёров, школы гладиаторов, дома
 *   львов, колесницы;
 * - `culture3` — только `active` 5 малых и 5 больших храмов;
 * - `military` — `total`+`active` военной академии и казарм;
 * - `support` — `total`+`active` рынка, резервуара и фонтана.
 *
 * Каждый вызов пишет одно 32-битное значение ([Buffer.writeI32]). Функция
 * пишет в буферы больше одного значения — побайтовая совместимость сейва
 * заработает после переноса `core/buffer.c` (см. дефект `checkSize` в
 * `core/Buffer.kt`). C-потребитель `game/file_io.c` не портирован — функция
 * пока никем не вызывается.
 *
 * @param industry Буфер индустрии
 * @param culture1 Буфер культуры, часть 1
 * @param culture2 Буфер культуры, часть 2 (школы)
 * @param culture3 Буфер культуры, часть 3 (храмы)
 * @param military Буфер армии
 * @param support Буфер поддержки (рынок и вода)
 */
fun buildingCountSaveState(
    industry: Buffer,
    culture1: Buffer,
    culture2: Buffer,
    culture3: Buffer,
    military: Buffer,
    support: Buffer,
) {
    // industry
    for (i in 0 until RESOURCE_MAX) {
        industry.writeI32(CountData.industry[i].total)
    }
    for (i in 0 until RESOURCE_MAX) {
        industry.writeI32(CountData.industry[i].active)
    }

    // culture 1
    culture1.writeI32(CountData.buildings[BuildingType.THEATER.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.THEATER.value].active)
    culture1.writeI32(CountData.buildings[BuildingType.AMPHITHEATER.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.AMPHITHEATER.value].active)
    culture1.writeI32(CountData.buildings[BuildingType.COLOSSEUM.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.COLOSSEUM.value].active)
    culture1.writeI32(CountData.buildings[BuildingType.HIPPODROME.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.HIPPODROME.value].active)
    culture1.writeI32(CountData.buildings[BuildingType.SCHOOL.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.SCHOOL.value].active)
    culture1.writeI32(CountData.buildings[BuildingType.LIBRARY.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.LIBRARY.value].active)
    culture1.writeI32(CountData.buildings[BuildingType.ACADEMY.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.ACADEMY.value].active)
    culture1.writeI32(CountData.buildings[BuildingType.BARBER.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.BARBER.value].active)
    culture1.writeI32(CountData.buildings[BuildingType.BATHHOUSE.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.BATHHOUSE.value].active)
    culture1.writeI32(CountData.buildings[BuildingType.DOCTOR.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.DOCTOR.value].active)
    culture1.writeI32(CountData.buildings[BuildingType.HOSPITAL.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.HOSPITAL.value].active)
    culture1.writeI32(CountData.buildings[BuildingType.SMALL_TEMPLE_CERES.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.SMALL_TEMPLE_NEPTUNE.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.SMALL_TEMPLE_MERCURY.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.SMALL_TEMPLE_MARS.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.SMALL_TEMPLE_VENUS.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.LARGE_TEMPLE_CERES.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.LARGE_TEMPLE_NEPTUNE.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.LARGE_TEMPLE_MERCURY.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.LARGE_TEMPLE_MARS.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.LARGE_TEMPLE_VENUS.value].total)
    culture1.writeI32(CountData.buildings[BuildingType.ORACLE.value].total)

    // culture 2
    culture2.writeI32(CountData.buildings[BuildingType.ACTOR_COLONY.value].total)
    culture2.writeI32(CountData.buildings[BuildingType.ACTOR_COLONY.value].active)
    culture2.writeI32(CountData.buildings[BuildingType.GLADIATOR_SCHOOL.value].total)
    culture2.writeI32(CountData.buildings[BuildingType.GLADIATOR_SCHOOL.value].active)
    culture2.writeI32(CountData.buildings[BuildingType.LION_HOUSE.value].total)
    culture2.writeI32(CountData.buildings[BuildingType.LION_HOUSE.value].active)
    culture2.writeI32(CountData.buildings[BuildingType.CHARIOT_MAKER.value].total)
    culture2.writeI32(CountData.buildings[BuildingType.CHARIOT_MAKER.value].active)

    // culture 3
    culture3.writeI32(CountData.buildings[BuildingType.SMALL_TEMPLE_CERES.value].active)
    culture3.writeI32(CountData.buildings[BuildingType.SMALL_TEMPLE_NEPTUNE.value].active)
    culture3.writeI32(CountData.buildings[BuildingType.SMALL_TEMPLE_MERCURY.value].active)
    culture3.writeI32(CountData.buildings[BuildingType.SMALL_TEMPLE_MARS.value].active)
    culture3.writeI32(CountData.buildings[BuildingType.SMALL_TEMPLE_VENUS.value].active)
    culture3.writeI32(CountData.buildings[BuildingType.LARGE_TEMPLE_CERES.value].active)
    culture3.writeI32(CountData.buildings[BuildingType.LARGE_TEMPLE_NEPTUNE.value].active)
    culture3.writeI32(CountData.buildings[BuildingType.LARGE_TEMPLE_MERCURY.value].active)
    culture3.writeI32(CountData.buildings[BuildingType.LARGE_TEMPLE_MARS.value].active)
    culture3.writeI32(CountData.buildings[BuildingType.LARGE_TEMPLE_VENUS.value].active)

    // military
    military.writeI32(CountData.buildings[BuildingType.MILITARY_ACADEMY.value].total)
    military.writeI32(CountData.buildings[BuildingType.MILITARY_ACADEMY.value].active)
    military.writeI32(CountData.buildings[BuildingType.BARRACKS.value].total)
    military.writeI32(CountData.buildings[BuildingType.BARRACKS.value].active)

    // support
    support.writeI32(CountData.buildings[BuildingType.MARKET.value].total)
    support.writeI32(CountData.buildings[BuildingType.MARKET.value].active)
    support.writeI32(CountData.buildings[BuildingType.RESERVOIR.value].total)
    support.writeI32(CountData.buildings[BuildingType.RESERVOIR.value].active)
    support.writeI32(CountData.buildings[BuildingType.FOUNTAIN.value].total)
    support.writeI32(CountData.buildings[BuildingType.FOUNTAIN.value].active)
}

/**
 * Загружает счётчики из 6 буферов (`building_count_load_state`).
 *
 * Зеркальная раскладка [buildingCountSaveState] (`building/count.c:316`):
 * каждый [Buffer.readI32] читает одно 32-битное значение в том же порядке,
 * в котором [buildingCountSaveState] их записывает. Тот же дефект `Buffer`
 * (см. KDoc [buildingCountSaveState]) — побайтовая совместимость заработает
 * после переноса `core/buffer.c`. C-потребитель `game/file_io.c` не
 * портирован — функция пока никем не вызывается.
 *
 * @param industry Буфер индустрии
 * @param culture1 Буфер культуры, часть 1
 * @param culture2 Буфер культуры, часть 2 (школы)
 * @param culture3 Буфер культуры, часть 3 (храмы)
 * @param military Буфер армии
 * @param support Буфер поддержки (рынок и вода)
 */
fun buildingCountLoadState(
    industry: Buffer,
    culture1: Buffer,
    culture2: Buffer,
    culture3: Buffer,
    military: Buffer,
    support: Buffer,
) {
    // industry
    for (i in 0 until RESOURCE_MAX) {
        CountData.industry[i].total = industry.readI32()
    }
    for (i in 0 until RESOURCE_MAX) {
        CountData.industry[i].active = industry.readI32()
    }

    // culture 1
    CountData.buildings[BuildingType.THEATER.value].total = culture1.readI32()
    CountData.buildings[BuildingType.THEATER.value].active = culture1.readI32()
    CountData.buildings[BuildingType.AMPHITHEATER.value].total = culture1.readI32()
    CountData.buildings[BuildingType.AMPHITHEATER.value].active = culture1.readI32()
    CountData.buildings[BuildingType.COLOSSEUM.value].total = culture1.readI32()
    CountData.buildings[BuildingType.COLOSSEUM.value].active = culture1.readI32()
    CountData.buildings[BuildingType.HIPPODROME.value].total = culture1.readI32()
    CountData.buildings[BuildingType.HIPPODROME.value].active = culture1.readI32()
    CountData.buildings[BuildingType.SCHOOL.value].total = culture1.readI32()
    CountData.buildings[BuildingType.SCHOOL.value].active = culture1.readI32()
    CountData.buildings[BuildingType.LIBRARY.value].total = culture1.readI32()
    CountData.buildings[BuildingType.LIBRARY.value].active = culture1.readI32()
    CountData.buildings[BuildingType.ACADEMY.value].total = culture1.readI32()
    CountData.buildings[BuildingType.ACADEMY.value].active = culture1.readI32()
    CountData.buildings[BuildingType.BARBER.value].total = culture1.readI32()
    CountData.buildings[BuildingType.BARBER.value].active = culture1.readI32()
    CountData.buildings[BuildingType.BATHHOUSE.value].total = culture1.readI32()
    CountData.buildings[BuildingType.BATHHOUSE.value].active = culture1.readI32()
    CountData.buildings[BuildingType.DOCTOR.value].total = culture1.readI32()
    CountData.buildings[BuildingType.DOCTOR.value].active = culture1.readI32()
    CountData.buildings[BuildingType.HOSPITAL.value].total = culture1.readI32()
    CountData.buildings[BuildingType.HOSPITAL.value].active = culture1.readI32()
    CountData.buildings[BuildingType.SMALL_TEMPLE_CERES.value].total = culture1.readI32()
    CountData.buildings[BuildingType.SMALL_TEMPLE_NEPTUNE.value].total = culture1.readI32()
    CountData.buildings[BuildingType.SMALL_TEMPLE_MERCURY.value].total = culture1.readI32()
    CountData.buildings[BuildingType.SMALL_TEMPLE_MARS.value].total = culture1.readI32()
    CountData.buildings[BuildingType.SMALL_TEMPLE_VENUS.value].total = culture1.readI32()
    CountData.buildings[BuildingType.LARGE_TEMPLE_CERES.value].total = culture1.readI32()
    CountData.buildings[BuildingType.LARGE_TEMPLE_NEPTUNE.value].total = culture1.readI32()
    CountData.buildings[BuildingType.LARGE_TEMPLE_MERCURY.value].total = culture1.readI32()
    CountData.buildings[BuildingType.LARGE_TEMPLE_MARS.value].total = culture1.readI32()
    CountData.buildings[BuildingType.LARGE_TEMPLE_VENUS.value].total = culture1.readI32()
    CountData.buildings[BuildingType.ORACLE.value].total = culture1.readI32()

    // culture 2
    CountData.buildings[BuildingType.ACTOR_COLONY.value].total = culture2.readI32()
    CountData.buildings[BuildingType.ACTOR_COLONY.value].active = culture2.readI32()
    CountData.buildings[BuildingType.GLADIATOR_SCHOOL.value].total = culture2.readI32()
    CountData.buildings[BuildingType.GLADIATOR_SCHOOL.value].active = culture2.readI32()
    CountData.buildings[BuildingType.LION_HOUSE.value].total = culture2.readI32()
    CountData.buildings[BuildingType.LION_HOUSE.value].active = culture2.readI32()
    CountData.buildings[BuildingType.CHARIOT_MAKER.value].total = culture2.readI32()
    CountData.buildings[BuildingType.CHARIOT_MAKER.value].active = culture2.readI32()

    // culture 3
    CountData.buildings[BuildingType.SMALL_TEMPLE_CERES.value].active = culture3.readI32()
    CountData.buildings[BuildingType.SMALL_TEMPLE_NEPTUNE.value].active = culture3.readI32()
    CountData.buildings[BuildingType.SMALL_TEMPLE_MERCURY.value].active = culture3.readI32()
    CountData.buildings[BuildingType.SMALL_TEMPLE_MARS.value].active = culture3.readI32()
    CountData.buildings[BuildingType.SMALL_TEMPLE_VENUS.value].active = culture3.readI32()
    CountData.buildings[BuildingType.LARGE_TEMPLE_CERES.value].active = culture3.readI32()
    CountData.buildings[BuildingType.LARGE_TEMPLE_NEPTUNE.value].active = culture3.readI32()
    CountData.buildings[BuildingType.LARGE_TEMPLE_MERCURY.value].active = culture3.readI32()
    CountData.buildings[BuildingType.LARGE_TEMPLE_MARS.value].active = culture3.readI32()
    CountData.buildings[BuildingType.LARGE_TEMPLE_VENUS.value].active = culture3.readI32()

    // military
    CountData.buildings[BuildingType.MILITARY_ACADEMY.value].total = military.readI32()
    CountData.buildings[BuildingType.MILITARY_ACADEMY.value].active = military.readI32()
    CountData.buildings[BuildingType.BARRACKS.value].total = military.readI32()
    CountData.buildings[BuildingType.BARRACKS.value].active = military.readI32()

    // support
    CountData.buildings[BuildingType.MARKET.value].total = support.readI32()
    CountData.buildings[BuildingType.MARKET.value].active = support.readI32()
    CountData.buildings[BuildingType.RESERVOIR.value].total = support.readI32()
    CountData.buildings[BuildingType.RESERVOIR.value].active = support.readI32()
    CountData.buildings[BuildingType.FOUNTAIN.value].total = support.readI32()
    CountData.buildings[BuildingType.FOUNTAIN.value].active = support.readI32()
}