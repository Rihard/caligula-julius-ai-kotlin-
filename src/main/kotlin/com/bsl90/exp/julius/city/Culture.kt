package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.BuildingState
import com.bsl90.exp.julius.building.BuildingType
import com.bsl90.exp.julius.building.MAX_BUILDINGS
import com.bsl90.exp.julius.building.buildingCountActive
import com.bsl90.exp.julius.building.buildingCountTotal
import com.bsl90.exp.julius.building.buildingGet
import com.bsl90.exp.julius.core.Buffer
import com.bsl90.exp.julius.core.Calc

/**
 * Культурные показатели города — порт `city/culture.c` (+ `city/culture.h`).
 *
 * Модуль владеет static-структурой [CultureCoverage] — покрытием развлечений,
 * религии, образования и здоровья зданиями: геттеры покрытия, средние
 * показатели города (`city_data.culture.*`), пересчёт покрытия
 * ([cityCultureUpdateCoverage]), расчёт средних по домам
 * ([cityCultureCalculate]) и сериализация coverage в буфер (save/load).
 *
 * C-потребители (`city/data.c`, `city/gods.c`, `window/culture_dialog.c` и
 * др.) не перенесены; Kotlin-потребитель —
 * [com.bsl90.exp.julius.building.HouseService]
 * ([com.bsl90.exp.julius.building.houseServiceCalculateCultureAggregates]).
 */

/**
 * Состояние покрытия — порт static-структуры `coverage` из
 * `city/culture.c:12–23` (8 полей-покрытий, массив `religion[5]` по
 * [GodType], поле `oracle`).
 *
 * В C — static-структура одного translation unit: наружу отдаётся только
 * через геттеры модуля и save/load. Нулевые дефолты = C-static
 * zero-инициализация.
 */
private object CultureCoverage {
    /** Покрытие театров. */
    var theater: Int = 0

    /** Покрытие амфитеатров. */
    var amphitheater: Int = 0

    /** Покрытие колизеев. */
    var colosseum: Int = 0

    /** Покрытие ипподромов (бинарное: 0 или 100). */
    var hippodrome: Int = 0

    /** Покрытие больниц. */
    var hospital: Int = 0

    /** Покрытие школ. */
    var school: Int = 0

    /** Покрытие академий. */
    var academy: Int = 0

    /** Покрытие библиотек. */
    var library: Int = 0

    /** Покрытие религии по богам, индекс — [GodType.value] (`CERES`…`VENUS`). */
    val religion: IntArray = IntArray(5)

    /** Покрытие оракулов. */
    var oracle: Int = 0
}

/**
 * Ограничивает значение покрытия сверху 100 (`top`, `city/culture.c:90–93`).
 *
 * Точный перенос static-хелпера C: `return input > 100 ? 100 : input;`.
 *
 * @param input Входное значение
 * @return Значение, не превышающее 100
 */
private fun top(input: Int): Int = if (input > 100) 100 else input

/**
 * Покрытие театров (`city_culture_coverage_theater`, `city/culture.h:9`,
 * реализация `city/culture.c:25–28`).
 *
 * @return Покрытие театров
 */
fun cityCultureCoverageTheater(): Int = CultureCoverage.theater

/**
 * Покрытие амфитеатров (`city_culture_coverage_amphitheater`,
 * `city/culture.h:10`, реализация `city/culture.c:30–33`).
 *
 * @return Покрытие амфитеатров
 */
fun cityCultureCoverageAmphitheater(): Int = CultureCoverage.amphitheater

/**
 * Покрытие колизеев (`city_culture_coverage_colosseum`, `city/culture.h:11`,
 * реализация `city/culture.c:35–38`).
 *
 * @return Покрытие колизеев
 */
fun cityCultureCoverageColosseum(): Int = CultureCoverage.colosseum

/**
 * Покрытие ипподромов (`city_culture_coverage_hippodrome`, `city/culture.h:12`,
 * реализация `city/culture.c:40–43`).
 *
 * @return Покрытие ипподромов (бинарное: 0 или 100)
 */
fun cityCultureCoverageHippodrome(): Int = CultureCoverage.hippodrome

/**
 * Среднее развлечение города по покрытию зрелищ
 * (`city_culture_coverage_average_entertainment`, `city/culture.h:13`,
 * реализация `city/culture.c:45–48`).
 *
 * Точный перенос: `(coverage.hippodrome + coverage.colosseum +
 * coverage.amphitheater + coverage.theater) / 4` — целочисленное деление.
 * Потребитель —
 * [com.bsl90.exp.julius.building.houseServiceCalculateCultureAggregates].
 *
 * @return Среднее покрытие развлечений
 */
fun cityCultureCoverageAverageEntertainment(): Int =
    (CultureCoverage.hippodrome + CultureCoverage.colosseum +
            CultureCoverage.amphitheater + CultureCoverage.theater) / 4

/**
 * Покрытие религии бога (`city_culture_coverage_religion`, `city/culture.h:15`,
 * реализация `city/culture.c:50–53`).
 *
 * Точный перенос: `coverage.religion[god]` — C-enum `god_type` индексирует
 * массив напрямую; в Kotlin индекс — [GodType.value] (`CERES`→0 … `VENUS`→4).
 *
 * @param god Бог
 * @return Покрытие религии бога
 */
fun cityCultureCoverageReligion(god: GodType): Int = CultureCoverage.religion[god.value]

/**
 * Покрытие школ (`city_culture_coverage_school`, `city/culture.h:17`,
 * реализация `city/culture.c:55–58`).
 *
 * @return Покрытие школ
 */
fun cityCultureCoverageSchool(): Int = CultureCoverage.school

/**
 * Покрытие библиотек (`city_culture_coverage_library`, `city/culture.h:18`,
 * реализация `city/culture.c:60–63`).
 *
 * @return Покрытие библиотек
 */
fun cityCultureCoverageLibrary(): Int = CultureCoverage.library

/**
 * Покрытие академий (`city_culture_coverage_academy`, `city/culture.h:19`,
 * реализация `city/culture.c:65–68`).
 *
 * @return Покрытие академий
 */
fun cityCultureCoverageAcademy(): Int = CultureCoverage.academy

/**
 * Покрытие больниц (`city_culture_coverage_hospital`, `city/culture.h:21`,
 * реализация `city/culture.c:70–73`).
 *
 * @return Покрытие больниц
 */
fun cityCultureCoverageHospital(): Int = CultureCoverage.hospital

/**
 * Среднее образование города (`city_culture_average_education`,
 * `city/culture.h:23`, реализация `city/culture.c:75–78`).
 *
 * @return Среднее образование по домам (`cityData.culture.averageEducation`)
 */
fun cityCultureAverageEducation(): Int = cityData.culture.averageEducation

/**
 * Среднее развлечение города (`city_culture_average_entertainment`,
 * `city/culture.h:24`, реализация `city/culture.c:80–83`).
 *
 * @return Среднее развлечение по домам
 *   (`cityData.culture.averageEntertainment`)
 */
fun cityCultureAverageEntertainment(): Int = cityData.culture.averageEntertainment

/**
 * Среднее здоровье города (`city_culture_average_health`, `city/culture.h:25`,
 * реализация `city/culture.c:85–88`).
 *
 * @return Среднее здоровье по домам (`cityData.culture.averageHealth`)
 */
fun cityCultureAverageHealth(): Int = cityData.culture.averageHealth

/**
 * Пересчёт покрытия развлечений, религии, образования и здоровья
 * (`city_culture_update_coverage`, `city/culture.h:7`, реализация
 * `city/culture.c:95–159`).
 *
 * Точный перенос, блоки в C-порядке:
 * - entertainment (`culture.c:99–107`): театр — 500 на здание, амфитеатр —
 *   800, колизей — 1500, каждый — `top(calcPercentage(..., population))`;
 *   ипподром бинарен: 0 при нуле активных, иначе 100;
 * - religion (`culture.c:109–144`): для каждого бога `CERES`…`VENUS` —
 *   `top(calcPercentage(500 × оракулы + 750 × малый храм + 1500 × большой
 *   храм, population))`, где оракулы — [buildingCountTotal]([BuildingType.ORACLE]);
 *   затем `cityData.culture.religionCoverage` = сумма пяти покрытий / 5;
 * - education (`culture.c:146–154`): перед расчётом —
 *   [cityPopulationCalculateEducationalAge]; школа — 75 на школу от
 *   [cityPopulationSchoolAge], библиотека — 800 на население, академия —
 *   100 на академию от [cityPopulationAcademyAge];
 * - health (`culture.c:156–158`): больница — 1000 на население.
 *
 * Последствие заглушки [Calc.calcPercentage] (→ 0): всё покрытие = 0 до
 * порта `core/calc.c`.
 */
fun cityCultureUpdateCoverage() {
    val population = cityData.population.population

    // entertainment
    CultureCoverage.theater = top(
        Calc.calcPercentage(500 * buildingCountActive(BuildingType.THEATER), population)
    )
    CultureCoverage.amphitheater = top(
        Calc.calcPercentage(800 * buildingCountActive(BuildingType.AMPHITHEATER), population)
    )
    CultureCoverage.colosseum = top(
        Calc.calcPercentage(1500 * buildingCountActive(BuildingType.COLOSSEUM), population)
    )
    if (buildingCountActive(BuildingType.HIPPODROME) <= 0) {
        CultureCoverage.hippodrome = 0
    } else {
        CultureCoverage.hippodrome = 100
    }

    // religion
    val oracles = buildingCountTotal(BuildingType.ORACLE)
    CultureCoverage.religion[GodType.CERES.value] = top(
        Calc.calcPercentage(
            500 * oracles +
                    750 * buildingCountActive(BuildingType.SMALL_TEMPLE_CERES) +
                    1500 * buildingCountActive(BuildingType.LARGE_TEMPLE_CERES),
            population
        )
    )
    CultureCoverage.religion[GodType.NEPTUNE.value] = top(
        Calc.calcPercentage(
            500 * oracles +
                    750 * buildingCountActive(BuildingType.SMALL_TEMPLE_NEPTUNE) +
                    1500 * buildingCountActive(BuildingType.LARGE_TEMPLE_NEPTUNE),
            population
        )
    )
    CultureCoverage.religion[GodType.MERCURY.value] = top(
        Calc.calcPercentage(
            500 * oracles +
                    750 * buildingCountActive(BuildingType.SMALL_TEMPLE_MERCURY) +
                    1500 * buildingCountActive(BuildingType.LARGE_TEMPLE_MERCURY),
            population
        )
    )
    CultureCoverage.religion[GodType.MARS.value] = top(
        Calc.calcPercentage(
            500 * oracles +
                    750 * buildingCountActive(BuildingType.SMALL_TEMPLE_MARS) +
                    1500 * buildingCountActive(BuildingType.LARGE_TEMPLE_MARS),
            population
        )
    )
    CultureCoverage.religion[GodType.VENUS.value] = top(
        Calc.calcPercentage(
            500 * oracles +
                    750 * buildingCountActive(BuildingType.SMALL_TEMPLE_VENUS) +
                    1500 * buildingCountActive(BuildingType.LARGE_TEMPLE_VENUS),
            population
        )
    )
    CultureCoverage.oracle = top(Calc.calcPercentage(500 * oracles, population))

    cityData.culture.religionCoverage =
        CultureCoverage.religion[GodType.CERES.value] +
                CultureCoverage.religion[GodType.NEPTUNE.value] +
                CultureCoverage.religion[GodType.MERCURY.value] +
                CultureCoverage.religion[GodType.MARS.value] +
                CultureCoverage.religion[GodType.VENUS.value]
    cityData.culture.religionCoverage /= 5

    // education
    cityPopulationCalculateEducationalAge()

    CultureCoverage.school = top(
        Calc.calcPercentage(
            75 * buildingCountActive(BuildingType.SCHOOL), cityPopulationSchoolAge()
        )
    )
    CultureCoverage.library = top(
        Calc.calcPercentage(
            800 * buildingCountActive(BuildingType.LIBRARY), population
        )
    )
    CultureCoverage.academy = top(
        Calc.calcPercentage(
            100 * buildingCountActive(BuildingType.ACADEMY), cityPopulationAcademyAge()
        )
    )

    // health
    CultureCoverage.hospital = top(
        Calc.calcPercentage(
            1000 * buildingCountActive(BuildingType.HOSPITAL), population
        )
    )
}

/**
 * Расчёт средних культурных показателей города по домам
 * (`city_culture_calculate`, `city/culture.h:27`, реализация
 * `city/culture.c:161–188`).
 *
 * Точный перенос: сбрасывает в 0 четыре средних `cityData.culture`, обходит
 * здания `i = 1 until MAX_BUILDINGS`; для здания в состоянии
 * [BuildingState.IN_USE] с ненулевым `houseSize` — накапливает
 * `data.house.entertainment`/`numGods`/`education`/`health`; при
 * `numHouses > 0` делит каждую сумму на `numHouses` (целочисленно). В конце
 * вызывает [cityEntertainmentCalculateShows] и [cityFestivalCalculateCosts]
 * (`culture.c:186–187`).
 */
fun cityCultureCalculate() {
    cityData.culture.averageEntertainment = 0
    cityData.culture.averageReligion = 0
    cityData.culture.averageEducation = 0
    cityData.culture.averageHealth = 0

    var numHouses = 0
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.IN_USE.value && b.houseSize != 0) {
            numHouses++
            val house = b.data.house!!
            cityData.culture.averageEntertainment += house.entertainment
            cityData.culture.averageReligion += house.numGods
            cityData.culture.averageEducation += house.education
            cityData.culture.averageHealth += house.health
        }
    }
    if (numHouses != 0) {
        cityData.culture.averageEntertainment /= numHouses
        cityData.culture.averageReligion /= numHouses
        cityData.culture.averageEducation /= numHouses
        cityData.culture.averageHealth /= numHouses
    }

    cityEntertainmentCalculateShows()
    cityFestivalCalculateCosts()
}

/**
 * Сохраняет состояние покрытия в буфер (`city_culture_save_state`,
 * `city/culture.h:29`, реализация `city/culture.c:190–206`).
 *
 * Точная байтовая раскладка C — 12 значений `writeI32` в порядке:
 * `theater`, `amphitheater`, `colosseum`, `hospital`, `hippodrome`,
 * `religion[0..4]`, `oracle`, `school`, `library`, `academy`, `hospital` —
 * **`hospital` записывается дважды** (C-комментарий «Yes, hospital is saved
 * twice»; вероятно, ошибка оригинала — поле читается повторно после
 * `academy`; поведение сохранено).
 *
 * Дефект [Buffer]: `writeI32` — заглушка (ничего не пишет), раскладка
 * заработает при порте `core/buffer.c`.
 *
 * @param buf Буфер записи
 */
fun cityCultureSaveState(buf: Buffer) {
    // Yes, hospital is saved twice
    buf.writeI32(CultureCoverage.theater)
    buf.writeI32(CultureCoverage.amphitheater)
    buf.writeI32(CultureCoverage.colosseum)
    buf.writeI32(CultureCoverage.hospital)
    buf.writeI32(CultureCoverage.hippodrome)
    for (i in GodType.CERES.value..GodType.VENUS.value) {
        buf.writeI32(CultureCoverage.religion[i])
    }
    buf.writeI32(CultureCoverage.oracle)
    buf.writeI32(CultureCoverage.school)
    buf.writeI32(CultureCoverage.library)
    buf.writeI32(CultureCoverage.academy)
    buf.writeI32(CultureCoverage.hospital)
}

/**
 * Загружает состояние покрытия из буфера (`city_culture_load_state`,
 * `city/culture.h:31`, реализация `city/culture.c:208–224`).
 *
 * Зеркало [cityCultureSaveState] — та же раскладка 12 значений
 * `readI32`, **`hospital` читается дважды** (на 4-й позиции и последней;
 * итоговое значение `hospital` — из последнего чтения).
 *
 * Дефект [Buffer]: `readI32` — заглушка (всегда 0), раскладка заработает при
 * порте `core/buffer.c`.
 *
 * @param buf Буфер чтения
 */
fun cityCultureLoadState(buf: Buffer) {
    // Yes, hospital is saved twice
    CultureCoverage.theater = buf.readI32()
    CultureCoverage.amphitheater = buf.readI32()
    CultureCoverage.colosseum = buf.readI32()
    CultureCoverage.hospital = buf.readI32()
    CultureCoverage.hippodrome = buf.readI32()
    for (i in GodType.CERES.value..GodType.VENUS.value) {
        CultureCoverage.religion[i] = buf.readI32()
    }
    CultureCoverage.oracle = buf.readI32()
    CultureCoverage.school = buf.readI32()
    CultureCoverage.library = buf.readI32()
    CultureCoverage.academy = buf.readI32()
    CultureCoverage.hospital = buf.readI32()
}