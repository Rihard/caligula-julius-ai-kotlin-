package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.BuildingState
import com.bsl90.exp.julius.building.HouseLevel
import com.bsl90.exp.julius.building.MAX_BUILDINGS
import com.bsl90.exp.julius.building.buildingDestroyByPlague
import com.bsl90.exp.julius.building.buildingGet
import com.bsl90.exp.julius.core.Calc
import com.bsl90.exp.julius.core.calcAdjustWithPercentage
import com.bsl90.exp.julius.core.calcBound
import com.bsl90.exp.julius.core.randomByte
import com.bsl90.exp.julius.game.tutorialOnDisease
import com.bsl90.exp.julius.scenario.scenarioIsTutorial1
import com.bsl90.exp.julius.scenario.scenarioIsTutorial2

/**
 * Здоровье города — порт `city/health.c` (+ `city/health.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции здоровья города —
 * геттер и изменение здоровья с зажимом 0..100, эпидемия (шанс болезни по
 * низкому здоровью, принудительная порча при активной порче Венеры,
 * уничтожение жителей) и ежедневное обновление здоровья по доле здорового
 * населения.
 */

/**
 * Возвращает текущее здоровье города (`city_health`).
 *
 * @return Текущее значение здоровья города `city_data.health.value`
 */
fun cityHealth(): Int = cityData.health.value

/**
 * Изменяет здоровье города на величину с зажимом 0..100 (`city_health_change`).
 *
 * @param amount Изменение здоровья города (положительное или отрицательное)
 */
fun cityHealthChange(amount: Int) {
    cityData.health.value = calcBound(cityData.health.value + amount, 0, 100)
}

/**
 * Вызывает эпидемию (`cause_disease`) — static-хелпер `health.c:22–90`.
 *
 * Эпидемия только при здоровье ниже 40 (`health.value >= 40` — ранний выход).
 * Шанс болезни: `randomByte() and 0x3f` — маска 63 даёт 0..63 (не процент,
 * перенесено дословно); при активной порче Венеры (`venusCurseActive != 0`)
 * шанс принудительно равен 0 (эпидемия гарантирована) и флаг порчи сбрасывается
 * — одноразовый эффект. Ранний выход, если `chanceValue > 40 - health.value`:
 * чем ниже здоровье, тем выше шанс эпидемии. Больные — 7–10% населения
 * (`calcAdjustWithPercentage(totalPeople, 7 + (randomByte() and 3))`); при
 * `sickPeople <= 0` — ранний выход. В момент эпидемии здоровье растёт на 10
 * (`cityHealthChange(10)` — перенесено дословно). Число умирающих
 * `peopleToKill = sickPeople - numHospitalWorkers`; сообщение:
 * `peopleToKill <= 0` → `MESSAGE_HEALTH_ILLNESS` (и выход), иначе при
 * `numHospitalWorkers > 0` → `MESSAGE_HEALTH_DISEASE`, иначе →
 * `MESSAGE_HEALTH_PESTILENCE`; затем `tutorialOnDisease()`. Далее три
 * последовательных цикла уничтожения (без клиники → палатки → все дома):
 * каждый обходит здания `1 until MAX_BUILDINGS` в состоянии `IN_USE` с
 * `houseSize` и `housePopulation`, вычитает `housePopulation` из
 * `peopleToKill`, вызывает [buildingDestroyByPlague] и выходит при
 * `peopleToKill <= 0`.
 *
 * Сравнение уровня дома «палатка» перенесено дословно по C:
 * `subtypeHouseLevel <= HouseLevel.LARGE_TENT.value` (C:
 * `b->subtype.house_level <= HOUSE_LARGE_TENT`, член enum `house_level`,
 * `type.h:137`, значение 1); Kotlin-прецеденты `Destruction.kt:111` и
 * `Maintenance.kt:324` используют `BuildingType.HOUSE_LARGE_TENT.value` (11) —
 * расхождение прецедентов с C зафиксировано здесь, в модуле перенесено по C
 * (решение при apply change 042).
 *
 * @param totalPeople Общее население города — знаменатель для расчёта
 *   числа больных
 */
private fun causeDisease(totalPeople: Int) {
    if (cityData.health.value >= 40) {
        return
    }
    var chanceValue = randomByte() and 0x3f
    if (cityData.religion.venusCurseActive != 0) {
        // Принудительная эпидемия при порче Венеры: шанс 0 и сброс флага.
        chanceValue = 0
        cityData.religion.venusCurseActive = 0
    }
    if (chanceValue > 40 - cityData.health.value) {
        return
    }

    val sickPeople = calcAdjustWithPercentage(totalPeople, 7 + (randomByte() and 3))
    if (sickPeople <= 0) {
        return
    }
    cityHealthChange(10)
    var peopleToKill = sickPeople - cityData.health.numHospitalWorkers
    if (peopleToKill <= 0) {
        cityMessagePost(1, MESSAGE_HEALTH_ILLNESS, 0, 0)
        return
    }
    if (cityData.health.numHospitalWorkers > 0) {
        cityMessagePost(1, MESSAGE_HEALTH_DISEASE, 0, 0)
    } else {
        cityMessagePost(1, MESSAGE_HEALTH_PESTILENCE, 0, 0)
    }
    tutorialOnDisease()
    // Убиваем тех, у кого нет доступа к врачу: дома без клиники.
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.IN_USE.value && b.houseSize != 0 && b.housePopulation != 0) {
            if (b.data.house!!.clinic == 0) {
                peopleToKill -= b.housePopulation
                buildingDestroyByPlague(b)
                if (peopleToKill <= 0) {
                    return
                }
            }
        }
    }
    // Убиваем людей в палатках.
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.IN_USE.value && b.houseSize != 0 && b.housePopulation != 0) {
            if (b.subtypeHouseLevel <= HouseLevel.LARGE_TENT.value) {
                peopleToKill -= b.housePopulation
                buildingDestroyByPlague(b)
                if (peopleToKill <= 0) {
                    return
                }
            }
        }
    }
    // Убиваем всех подряд.
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.IN_USE.value && b.houseSize != 0 && b.housePopulation != 0) {
            peopleToKill -= b.housePopulation
            buildingDestroyByPlague(b)
            if (peopleToKill <= 0) {
                return
            }
        }
    }
}

/**
 * Ежедневное обновление здоровья города (`city_health_update`).
 *
 * При населении < 200 или запущенном обучении 1/2 здоровье фиксируется на 50
 * (`value` и `targetValue`) — ранний выход. Иначе считается целевое значение
 * по здоровому населению: по зданиям `1 until MAX_BUILDINGS` в состоянии
 * `IN_USE` с `houseSize` и `housePopulation` накапливается `totalPopulation`;
 * в `healthyPopulation` добавляется — палатка с клиникой → всё население;
 * палатка без клиники → 1/4; дом выше палатки с клиникой:
 * `houseDaysWithoutFood == 0` (продовольствие есть) → всё, иначе → 1/4; дом
 * выше палатки без клиники: `houseDaysWithoutFood == 0` → 1/4, иначе → 0.
 * Затем `value` движется к цели на ±2 (с перескоком
 * ровно в цель), зажимается `calcBound(value, 0, 100)` и вызывается
 * [causeDisease] с посчитанным населением.
 */
fun cityHealthUpdate() {
    if (cityData.population.population < 200 || scenarioIsTutorial1() != 0 || scenarioIsTutorial2() != 0) {
        cityData.health.value = 50
        cityData.health.targetValue = 50
        return
    }
    var totalPopulation = 0
    var healthyPopulation = 0
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.houseSize == 0 || b.housePopulation == 0) {
            continue
        }
        totalPopulation += b.housePopulation
        if (b.subtypeHouseLevel <= HouseLevel.LARGE_TENT.value) {
            if (b.data.house!!.clinic != 0) {
                healthyPopulation += b.housePopulation
            } else {
                healthyPopulation += b.housePopulation / 4
            }
        } else if (b.data.house!!.clinic != 0) {
            if (b.houseDaysWithoutFood == 0) {
                healthyPopulation += b.housePopulation
            } else {
                healthyPopulation += b.housePopulation / 4
            }
        } else if (b.houseDaysWithoutFood == 0) {
            healthyPopulation += b.housePopulation / 4
        }
    }
    cityData.health.targetValue = Calc.calcPercentage(healthyPopulation, totalPopulation)
    if (cityData.health.value < cityData.health.targetValue) {
        cityData.health.value += 2
        if (cityData.health.value > cityData.health.targetValue) {
            cityData.health.value = cityData.health.targetValue
        }
    } else if (cityData.health.value > cityData.health.targetValue) {
        cityData.health.value -= 2
        if (cityData.health.value < cityData.health.targetValue) {
            cityData.health.value = cityData.health.targetValue
        }
    }
    cityData.health.value = calcBound(cityData.health.value, 0, 100)

    causeDisease(totalPopulation)
}

/**
 * Сбрасывает счётчик работников госпиталя (`city_health_reset_hospital_workers`).
 *
 * Вызывается из [com.bsl90.exp.julius.building.buildingCountUpdate] в начале
 * пересчёта.
 */
fun cityHealthResetHospitalWorkers() {
    cityData.health.numHospitalWorkers = 0
}

/**
 * Накапливает работников госпиталя (`city_health_add_hospital_workers`).
 *
 * Вызывается из [com.bsl90.exp.julius.building.buildingCountUpdate] в ветке
 * `BUILDING_HOSPITAL`.
 *
 * @param amount Число работников госпиталя
 */
fun cityHealthAddHospitalWorkers(amount: Int) {
    cityData.health.numHospitalWorkers += amount
}