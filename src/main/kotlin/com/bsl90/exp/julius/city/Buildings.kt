package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.Building

/**
 * Городские здания — порт `city/buildings.c` (+ `city/buildings.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции создания и удаления
 * городских зданий, используемые портируемым кодом.
 */

/**
 * Возвращает здание казарм города (`city_buildings_get_barracks`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` ищет в реестре зданий
 * ([com.bsl90.exp.julius.building.buildingGet]) здание с типом
 * `BUILDING_BARRACKS` и возвращает его идентификатор.
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена.
 *
 * @return Идентификатор здания казарм (пока 0)
 */
fun cityBuildingsGetBarracks(): Int = 0

/**
 * Удаляет сенат из городских зданий (`city_buildings_remove_senate`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` удаляет здание сената [Building]
 * из городских зданий.
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена.
 *
 * @param senate Здание сената
 */
fun cityBuildingsRemoveSenate(senate: Building) {
    // Заглушка: city/buildings.c удаляет сенат из городских зданий.
}

/**
 * Удаляет док из городских зданий (`city_buildings_remove_dock`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` удаляет здание дока из городских зданий.
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена.
 */
fun cityBuildingsRemoveDock() {
    // Заглушка: city/buildings.c удаляет док из городских зданий.
}

/**
 * Удаляет казарму из городских зданий (`city_buildings_remove_barracks`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` удаляет здание казарм [Building]
 * из городских зданий.
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена.
 *
 * @param barracks Здание казарм
 */
fun cityBuildingsRemoveBarracks(barracks: Building) {
    // Заглушка: city/buildings.c удаляет казарму из городских зданий.
}

/**
 * Удаляет распределительный центр из городских зданий
 * (`city_buildings_remove_distribution_center`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` удаляет здание распределительного центра
 * [Building] из городских зданий.
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена.
 *
 * @param center Здание распределительного центра
 */
fun cityBuildingsRemoveDistributionCenter(center: Building) {
    // Заглушка: city/buildings.c удаляет распределительный центр из городских зданий.
}

/**
 * Удаляет ипподром из городских зданий (`city_buildings_remove_hippodrome`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` удаляет здание ипподрома из городских зданий.
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена.
 */
fun cityBuildingsRemoveHippodrome() {
    // Заглушка: city/buildings.c удаляет ипподром из городских зданий.
}

/**
 * Неизвестное значение городских зданий (`city_buildings_unknown_value`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` возвращает неизвестное значение
 * (используется [com.bsl90.exp.julius.building.buildingCreate] для поля
 * `unknown_value` нового здания).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена.
 *
 * @return Неизвестное значение (пока 0)
 */
fun cityBuildingsUnknownValue(): Int = 0