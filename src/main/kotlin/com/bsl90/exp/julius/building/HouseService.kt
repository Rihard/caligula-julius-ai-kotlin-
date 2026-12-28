package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.city.cityCultureCoverageAverageEntertainment

/**
 * Сервисный слой домов — порт `building/house_service.c` +
 * `building/house_service.h`.
 *
 * Модуль владеет сервисной обработкой домов: постепенный распад (decay)
 * счётчиков услуг дома ([houseServiceDecayCulture]), распад покрытия
 * сборщиков налогов ([houseServiceDecayTaxCollector]), распад числа
 * охваченных домов ([houseServiceDecayHousesCovered]) и пересчёт культурных
 * агрегатов дома ([houseServiceCalculateCultureAggregates]).
 *
 * C-потребители (`game/tick.c` и др.) не перенесены — в Kotlin функции пока
 * никем не вызываются.
 */

/**
 * Уменьшает счётчик услуги дома на 1, но не ниже 0 (`decay`).
 *
 * Точный перенос `house_service.c:6–13`: C-хелпер принимает `unsigned char *`
 * и мутирует поле на месте; в Kotlin поля [HouseData] — `var Int`, поэтому
 * хелпер выражен как «значение → значение» (D1), вызовы вида
 * `house.theater = decay(house.theater)`.
 *
 * @param value Текущее значение счётчика
 * @return Значение, уменьшенное на 1, или 0 (отрицательных значений нет)
 */
private fun decay(value: Int): Int = if (value > 0) value - 1 else 0

/**
 * Распад услуг дома (`house_service_decay_culture`).
 *
 * Точный перенос `house_service.c:15–41`: обход зданий `i = 1 until
 * MAX_BUILDINGS`; пропуск зданий не в состоянии `IN_USE` и без `houseSize`;
 * для каждого жилого дома — уменьшение на 1 каждого из 18 счётчиков услуг
 * ([decay]), не ниже 0.
 */
fun houseServiceDecayCulture() {
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.houseSize == 0) {
            continue
        }
        val house = b.data.house!!
        house.theater = decay(house.theater)
        house.amphitheaterActor = decay(house.amphitheaterActor)
        house.amphitheaterGladiator = decay(house.amphitheaterGladiator)
        house.colosseumGladiator = decay(house.colosseumGladiator)
        house.colosseumLion = decay(house.colosseumLion)
        house.hippodrome = decay(house.hippodrome)
        house.school = decay(house.school)
        house.library = decay(house.library)
        house.academy = decay(house.academy)
        house.barber = decay(house.barber)
        house.clinic = decay(house.clinic)
        house.bathhouse = decay(house.bathhouse)
        house.hospital = decay(house.hospital)
        house.templeCeres = decay(house.templeCeres)
        house.templeNeptune = decay(house.templeNeptune)
        house.templeMercury = decay(house.templeMercury)
        house.templeMars = decay(house.templeMars)
        house.templeVenus = decay(house.templeVenus)
    }
}

/**
 * Распад покрытия сборщиков налогов (`house_service_decay_tax_collector`).
 *
 * Точный перенос `house_service.c:43–51`: обход зданий `i = 1 until
 * MAX_BUILDINGS`; для каждого здания в состоянии `IN_USE` с
 * `houseTaxCoverage > 0` — уменьшение `houseTaxCoverage` на 1.
 */
fun houseServiceDecayTaxCollector() {
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.IN_USE.value && b.houseTaxCoverage != 0) {
            b.houseTaxCoverage--
        }
    }
}

/**
 * Распад охваченных домов (`house_service_decay_houses_covered`).
 *
 * Точный перенос `house_service.c:53–65`: обход зданий `i = 1 until
 * MAX_BUILDINGS`; пропуск зданий в состоянии `UNUSED` и типа `TOWER`;
 * у оставшихся при `housesCovered <= 1` — обнуление, иначе уменьшение на 1.
 *
 * C-особенность as-is: `houses_covered` — `short` в C, `Int` в Kotlin;
 * правило проекта «Int везде», сужение не эмулируется.
 */
fun houseServiceDecayHousesCovered() {
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.UNUSED.value && b.type != BuildingType.TOWER) {
            if (b.housesCovered <= 1) {
                b.housesCovered = 0
            } else {
                b.housesCovered--
            }
        }
    }
}

/**
 * Расчёт культурных агрегатов дома (`house_service_calculate_culture_aggregates`).
 *
 * Точный перенос `house_service.c:67–138`: базовое развлечение —
 * [cityCultureCoverageAverageEntertainment] / 5; обход зданий `i = 1 until
 * MAX_BUILDINGS`; пропуск зданий не в состоянии `IN_USE` и без `houseSize`;
 * пересчёт полей `entertainment` (база + бонусы зрелищ: театр +10,
 * амфитеатр-актёр +10 или +15 с амфитеатром-гладиатором, колизей-гладиатор
 * +15 или +25 с колизеем-львом, ипподром +30), `education` (0/1/2/3 по
 * школе, библиотеке и академии), `numGods` (число храмов пяти богов, 0..5)
 * и `health` (клиника + госпиталь, 0..2).
 *
 * Последствие заглушки: [cityCultureCoverageAverageEntertainment] всегда 0 →
 * `baseEntertainment = 0`, `entertainment` считается только от бонусов
 * зрелищ до переноса `city/culture.c`.
 */
fun houseServiceCalculateCultureAggregates() {
    val baseEntertainment = cityCultureCoverageAverageEntertainment() / 5
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.houseSize == 0) {
            continue
        }
        val house = b.data.house!!

        // entertainment
        house.entertainment = baseEntertainment
        if (house.theater != 0) {
            house.entertainment += 10
        }
        if (house.amphitheaterActor != 0) {
            if (house.amphitheaterGladiator != 0) {
                house.entertainment += 15
            } else {
                house.entertainment += 10
            }
        }
        if (house.colosseumGladiator != 0) {
            if (house.colosseumLion != 0) {
                house.entertainment += 25
            } else {
                house.entertainment += 15
            }
        }
        if (house.hippodrome != 0) {
            house.entertainment += 30
        }

        // education
        house.education = 0
        if (house.school != 0 || house.library != 0) {
            house.education = 1
            if (house.school != 0 && house.library != 0) {
                house.education = 2
                if (house.academy != 0) {
                    house.education = 3
                }
            }
        }

        // religion
        house.numGods = 0
        if (house.templeCeres != 0) {
            house.numGods++
        }
        if (house.templeNeptune != 0) {
            house.numGods++
        }
        if (house.templeMercury != 0) {
            house.numGods++
        }
        if (house.templeMars != 0) {
            house.numGods++
        }
        if (house.templeVenus != 0) {
            house.numGods++
        }

        // health
        house.health = 0
        if (house.clinic != 0) {
            house.health++
        }
        if (house.hospital != 0) {
            house.health++
        }
    }
}