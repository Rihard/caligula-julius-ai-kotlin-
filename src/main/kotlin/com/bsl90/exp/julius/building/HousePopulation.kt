package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.city.MESSAGE_POPULATION_1000
import com.bsl90.exp.julius.city.MESSAGE_POPULATION_10000
import com.bsl90.exp.julius.city.MESSAGE_POPULATION_15000
import com.bsl90.exp.julius.city.MESSAGE_POPULATION_2000
import com.bsl90.exp.julius.city.MESSAGE_POPULATION_20000
import com.bsl90.exp.julius.city.MESSAGE_POPULATION_25000
import com.bsl90.exp.julius.city.MESSAGE_POPULATION_3000
import com.bsl90.exp.julius.city.MESSAGE_POPULATION_500
import com.bsl90.exp.julius.city.MESSAGE_POPULATION_5000
import com.bsl90.exp.julius.city.cityLaborCalculateWorkers
import com.bsl90.exp.julius.city.cityMessageMarkPopulationShown
import com.bsl90.exp.julius.city.cityMessagePost
import com.bsl90.exp.julius.city.cityMigrationUpdate
import com.bsl90.exp.julius.city.cityPopulation
import com.bsl90.exp.julius.city.cityPopulationAddCapacity
import com.bsl90.exp.julius.city.cityPopulationClearCapacity
import com.bsl90.exp.julius.city.cityPopulationLastUsedHouseAdd
import com.bsl90.exp.julius.city.cityPopulationLastUsedHouseRemove
import com.bsl90.exp.julius.city.cityPopulationSetLastUsedHouseAdd
import com.bsl90.exp.julius.city.cityPopulationSetLastUsedHouseRemove
import com.bsl90.exp.julius.city.cityPopulationYearlyUpdate
import com.bsl90.exp.julius.figure.FIGURE_STATE_ALIVE
import com.bsl90.exp.julius.figure.figureGet
import com.bsl90.exp.julius.figuretype.figureCreateEmigrant
import com.bsl90.exp.julius.figuretype.figureCreateHomeless
import com.bsl90.exp.julius.figuretype.figureCreateImmigrant

/**
 * Население домов — порт `building/house_population.c` +
 * `building/house_population.h`.
 *
 * Модуль владеет логикой населения жилых домов города: добавление жителей
 * ([housePopulationAddToCity] — рождаемость), удаление жителей
 * ([housePopulationRemoveFromCity] — рождаемость и запросы войск), пересчёт
 * свободных мест ([housePopulationUpdateRoom]), создание иммигрантов
 * ([housePopulationCreateImmigrants]) и эмигрантов
 * ([housePopulationCreateEmigrants]), годовой миграционный цикл
 * ([housePopulationUpdateMigration]) и выселение перенаселённых домов
 * ([housePopulationEvictOvercrowded]).
 *
 * Список домов для пересчёта заполняет [fillBuildingListWithHouses] в
 * [housePopulationUpdateRoom]; остальные функции читают его через
 * [buildingListLargeSize]/[buildingListLargeItems].
 *
 * Все 7 публичных функций пока никем не вызваны в Kotlin (C-потребители из
 * `game/tick.c` и UI не перенесены). Использованы заглушки:
 * `city/population.c` (last-used-house, capacity, yearly-update),
 * `building/list.c` (большой список), `city/labor.c` (calculate-workers),
 * `city/message.c` (mark-population-shown), `city/migration.c`
 * (migration-update), `figuretype/migrant.c` (immigrant/emigrant),
 * `building/model.c` (`ModelRegistry.modelGetHouse` → `maxPeople = 0`).
 */

/**
 * Мелкая палатка — минимальный уровень дома (`HOUSE_SMALL_TENT` из enum
 * `house_level`, `building/type.h:136`) — 0; нижняя граница цикла создания
 * эмигрантов в [housePopulationCreateEmigrants].
 */
private const val HOUSE_SMALL_TENT = 0

/**
 * Большая инсула (`HOUSE_LARGE_INSULA` из enum `house_level`,
 * `building/type.h:146`) — 10; исключительная верхняя граница цикла создания
 * эмигрантов: виллы и палации эмигрантов не дают.
 */
private const val HOUSE_LARGE_INSULA = 10

/**
 * Малая вилла (`HOUSE_SMALL_VILLA` из enum `house_level`,
 * `building/type.h:148`) — 12; граница патрициев и плебеев в
 * [calculateWorkingPopulation].
 */
private const val HOUSE_SMALL_VILLA = 12

/**
 * Заполняет большой список жилых домов (`fill_building_list_with_houses`,
 * `house_population.c:59`, static).
 *
 * Очищает список (`building_list_large_clear(0)` — без обнуления значений) и
 * добавляет все здания `1..MAX_BUILDINGS - 1` в состоянии `IN_USE` с
 * ненулевым `houseSize`.
 */
private fun fillBuildingListWithHouses() {
    buildingListLargeClear(0)
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.IN_USE.value && b.houseSize != 0) {
            buildingListLargeAdd(i)
        }
    }
}

/**
 * Расчёт работающего населения (`calculate_working_population`,
 * `house_population.c:166`, static).
 *
 * Распределяет население домов списка по уровням: дом с
 * `subtypeHouseLevel >= HOUSE_SMALL_VILLA` — патриции, остальные — плебеи;
 * затем вызывает [cityLaborCalculateWorkers] с полученными суммами.
 */
private fun calculateWorkingPopulation() {
    var numPlebs = 0
    var numPatricians = 0
    val totalHouses = buildingListLargeSize()
    val houses = buildingListLargeItems()
    for (i in 0 until totalHouses) {
        val b = buildingGet(houses[i])
        if (b.housePopulation > 0) {
            if (b.subtypeHouseLevel >= HOUSE_SMALL_VILLA) {
                numPatricians += b.housePopulation
            } else {
                numPlebs += b.housePopulation
            }
        }
    }
    cityLaborCalculateWorkers(numPlebs, numPatricians)
}

/**
 * Добавляет жителей в дома города (`house_population_add_to_city`).
 *
 * Используется при рождении: добавляет до [numPeople] жителей по жилым домам,
 * обходя дома по кругу от last-used-add id не более `MAX_BUILDINGS` итераций
 * (C-цикл `for (i = 1; i < MAX_BUILDINGS && added < num_people; i++)`,
 * `house_population.c:17`). У дома-кандидата `maxPeople` умножается на 4 при
 * `houseIsMerged != 0`.
 *
 * @param numPeople Число людей для добавления
 * @return Фактическое число добавленных людей
 */
fun housePopulationAddToCity(numPeople: Int): Int {
    var added = 0
    var buildingId = cityPopulationLastUsedHouseAdd()
    for (i in 1 until MAX_BUILDINGS) {
        if (added >= numPeople) break
        buildingId++
        if (buildingId >= MAX_BUILDINGS) {
            buildingId = 1
        }
        val b = buildingGet(buildingId)
        if (b.state == BuildingState.IN_USE.value && b.houseSize != 0 &&
            b.distanceFromEntry > 0 && b.housePopulation > 0
        ) {
            cityPopulationSetLastUsedHouseAdd(buildingId)
            var maxPeople = ModelRegistry.modelGetHouse(b.subtypeHouseLevel).maxPeople
            if (b.houseIsMerged != 0) {
                maxPeople *= 4
            }
            if (b.housePopulation < maxPeople) {
                added++
                b.housePopulation++
                b.housePopulationRoom = maxPeople - b.housePopulation
            }
        }
    }
    return added
}

/**
 * Удаляет жителей из домов города (`house_population_remove_from_city`).
 *
 * Используется при рождении и запросах войск: удаляет до [numPeople] жителей
 * по жилым домам, обходя дома по кругу от last-used-remove id не более
 * `4 * MAX_BUILDINGS` итераций (C-цикл `for (i = 1; i < 4 * MAX_BUILDINGS &&
 * removed < num_people; i++)`, `house_population.c:43`) — граница вчетверо
 * шире, чем в [housePopulationAddToCity].
 *
 * @param numPeople Число людей для удаления
 * @return Фактическое число удалённых людей
 */
fun housePopulationRemoveFromCity(numPeople: Int): Int {
    var removed = 0
    var buildingId = cityPopulationLastUsedHouseRemove()
    for (i in 1 until 4 * MAX_BUILDINGS) {
        if (removed >= numPeople) break
        buildingId++
        if (buildingId >= MAX_BUILDINGS) {
            buildingId = 1
        }
        val b = buildingGet(buildingId)
        if (b.state == BuildingState.IN_USE.value && b.houseSize != 0) {
            cityPopulationSetLastUsedHouseRemove(buildingId)
            if (b.housePopulation > 0) {
                removed++
                b.housePopulation--
            }
        }
    }
    return removed
}

/**
 * Пересчитывает свободные места в домах (`house_population_update_room`).
 *
 * Очищает ёмкость населения ([cityPopulationClearCapacity]), заполняет список
 * домов ([fillBuildingListWithHouses]) и пересчитывает `housePopulationRoom`
 * каждого дома списка: у дома, соединённого с Римом
 * (`distanceFromEntry > 0`), — `maxPop - housePopulation` (`maxPop` ×4 при
 * `houseIsMerged != 0`) с обновлением `houseHighestPopulation`; у населённого
 * дома без соединения с Римом — отрицательное значение (метка выселения в
 * [housePopulationEvictOvercrowded]).
 */
fun housePopulationUpdateRoom() {
    cityPopulationClearCapacity()

    fillBuildingListWithHouses()
    val totalHouses = buildingListLargeSize()
    val houses = buildingListLargeItems()
    for (i in 0 until totalHouses) {
        val b = buildingGet(houses[i])
        b.housePopulationRoom = 0
        if (b.distanceFromEntry > 0) {
            var maxPop = ModelRegistry.modelGetHouse(b.subtypeHouseLevel).maxPeople
            if (b.houseIsMerged != 0) {
                maxPop *= 4
            }
            cityPopulationAddCapacity(b.housePopulation, maxPop)
            b.housePopulationRoom = maxPop - b.housePopulation
            if (b.housePopulation > b.houseHighestPopulation) {
                b.houseHighestPopulation = b.housePopulation
            }
        } else if (b.housePopulation != 0) {
            // Не соединён с Римом — метка людей на выселение
            b.housePopulationRoom = -b.housePopulation
        }
    }
}

/**
 * Создаёт иммигрантов (`house_population_create_immigrants`).
 *
 * Проходит по списку домов за два прохода: сначала дома с запасом мест
 * `housePopulationRoom >= 8` (до 4 иммигрантов за дом), затем дома с меньшим
 * запасом (до `housePopulationRoom` за дом). Перед проходами обнуляет
 * `immigrantFigureId` домов, у которых фигура иммигранта мертва.
 *
 * @param numPeople Число иммигрантов
 * @return Фактическое число созданных иммигрантов
 */
fun housePopulationCreateImmigrants(numPeople: Int): Int {
    val totalHouses = buildingListLargeSize()
    val houses = buildingListLargeItems()
    var toImmigrate = numPeople
    // Очистка мёртвых иммигрантов
    for (i in 0 until totalHouses) {
        val b = buildingGet(houses[i])
        if (b.immigrantFigureId != 0 && figureGet(b.immigrantFigureId).state != FIGURE_STATE_ALIVE) {
            b.immigrantFigureId = 0
        }
    }
    // Дома с большим запасом мест
    for (i in 0 until totalHouses) {
        if (toImmigrate <= 0) break
        val b = buildingGet(houses[i])
        if (b.distanceFromEntry > 0 && b.housePopulationRoom >= 8 && b.immigrantFigureId == 0) {
            if (toImmigrate <= 4) {
                figureCreateImmigrant(b, toImmigrate)
                toImmigrate = 0
            } else {
                figureCreateImmigrant(b, 4)
                toImmigrate -= 4
            }
        }
    }
    // Дома с меньшим запасом мест
    for (i in 0 until totalHouses) {
        if (toImmigrate <= 0) break
        val b = buildingGet(houses[i])
        if (b.distanceFromEntry > 0 && b.housePopulationRoom > 0 && b.immigrantFigureId == 0) {
            if (toImmigrate <= b.housePopulationRoom) {
                figureCreateImmigrant(b, toImmigrate)
                toImmigrate = 0
            } else {
                figureCreateImmigrant(b, b.housePopulationRoom)
                toImmigrate -= b.housePopulationRoom
            }
        }
    }
    return numPeople - toImmigrate
}

/**
 * Создаёт эмигрантов (`house_population_create_emigrants`).
 *
 * Внешний цикл по уровням дома от [HOUSE_SMALL_TENT] (0) до [HOUSE_LARGE_INSULA]
 * (10) не включительно — виллы и палации эмигрантов не дают; за дом создаётся
 * до `min(4, housePopulation)` эмигрантов.
 *
 * @param numPeople Число эмигрантов
 * @return Фактическое число созданных эмигрантов
 */
fun housePopulationCreateEmigrants(numPeople: Int): Int {
    val totalHouses = buildingListLargeSize()
    val houses = buildingListLargeItems()
    var toEmigrate = numPeople
    for (level in HOUSE_SMALL_TENT until HOUSE_LARGE_INSULA) {
        for (i in 0 until totalHouses) {
            if (toEmigrate <= 0) break
            val b = buildingGet(houses[i])
            if (b.housePopulation > 0 && b.subtypeHouseLevel == level) {
                val currentPeople = if (b.housePopulation >= 4) 4 else b.housePopulation
                if (toEmigrate <= currentPeople) {
                    figureCreateEmigrant(b, toEmigrate)
                    toEmigrate = 0
                } else {
                    figureCreateEmigrant(b, currentPeople)
                    toEmigrate -= currentPeople
                }
            }
        }
    }
    return numPeople - toEmigrate
}

/**
 * Годовой миграционный цикл (`house_population_update_migration`).
 *
 * Выполняет [cityMigrationUpdate], [cityPopulationYearlyUpdate], расчёт
 * работников ([calculateWorkingPopulation]) и сообщения о населении по порогам
 * {500, 1000, 2000, 3000, 5000, 10000, 15000, 20000, 25000}: сообщение
 * отправляется, если [cityPopulation] превысила порог и
 * [cityMessageMarkPopulationShown] ещё не отмечала его показ.
 *
 * Последствие заглушек: [cityPopulation] возвращает 0 — ни один порог не
 * достигается, сообщения о населении не отправляются.
 */
fun housePopulationUpdateMigration() {
    cityMigrationUpdate()

    cityPopulationYearlyUpdate()
    calculateWorkingPopulation()
    // Сообщения о населении
    val population = cityPopulation()
    if (population >= 500 && cityMessageMarkPopulationShown(500) != 0) {
        cityMessagePost(1, MESSAGE_POPULATION_500, 0, 0)
    }
    if (population >= 1000 && cityMessageMarkPopulationShown(1000) != 0) {
        cityMessagePost(1, MESSAGE_POPULATION_1000, 0, 0)
    }
    if (population >= 2000 && cityMessageMarkPopulationShown(2000) != 0) {
        cityMessagePost(1, MESSAGE_POPULATION_2000, 0, 0)
    }
    if (population >= 3000 && cityMessageMarkPopulationShown(3000) != 0) {
        cityMessagePost(1, MESSAGE_POPULATION_3000, 0, 0)
    }
    if (population >= 5000 && cityMessageMarkPopulationShown(5000) != 0) {
        cityMessagePost(1, MESSAGE_POPULATION_5000, 0, 0)
    }
    if (population >= 10000 && cityMessageMarkPopulationShown(10000) != 0) {
        cityMessagePost(1, MESSAGE_POPULATION_10000, 0, 0)
    }
    if (population >= 15000 && cityMessageMarkPopulationShown(15000) != 0) {
        cityMessagePost(1, MESSAGE_POPULATION_15000, 0, 0)
    }
    if (population >= 20000 && cityMessageMarkPopulationShown(20000) != 0) {
        cityMessagePost(1, MESSAGE_POPULATION_20000, 0, 0)
    }
    if (population >= 25000 && cityMessageMarkPopulationShown(25000) != 0) {
        cityMessagePost(1, MESSAGE_POPULATION_25000, 0, 0)
    }
}

/**
 * Выселяет людей из перенаселённых домов (`house_population_evict_overcrowded`).
 *
 * Проходит по списку домов; для каждого дома с `housePopulationRoom < 0`
 * (метка, выставленная [housePopulationUpdateRoom] для дома без соединения с
 * Римом) создаёт `-housePopulationRoom` бездомных через
 * [figureCreateHomeless] и уменьшает `housePopulation` — либо, если людей
 * выселить не меньше, чем живёт в доме, переводит дом в `BUILDING_STATE_UNDO`.
 */
fun housePopulationEvictOvercrowded() {
    val size = buildingListLargeSize()
    val items = buildingListLargeItems()
    for (i in 0 until size) {
        val b = buildingGet(items[i])
        if (b.housePopulationRoom < 0) {
            val numPeopleToEvict = -b.housePopulationRoom
            figureCreateHomeless(b.x, b.y, numPeopleToEvict)
            if (numPeopleToEvict < b.housePopulation) {
                b.housePopulation -= numPeopleToEvict
            } else {
                // Дом удалён
                b.state = BuildingState.UNDO.value
            }
        }
    }
}