package com.bsl90.exp.julius.city

/**
 * Население города — порт `city/population.c` (+ `city/population.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции удаления людей,
 * используемые портируемым кодом.
 */

/**
 * Удаляет людей, потерявших дом (`city_population_remove_home_removed`) — **заглушка**.
 *
 * Точный перенос: `city/population.c` удаляет [numPeople] человек, ставших
 * бездомными после сноса дома (вызывается из
 * [com.bsl90.exp.julius.building.buildingUpdateState] при состоянии
 * `BUILDING_STATE_RUBBLE`).
 *
 * Заглушка: реализация `city/population.c` ещё не перенесена.
 *
 * @param numPeople Количество удалённых людей
 */
fun cityPopulationRemoveHomeRemoved(numPeople: Int) {
    // Заглушка: city/population.c удаляет бездомных после сноса дома.
}