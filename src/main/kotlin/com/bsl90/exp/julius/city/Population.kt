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

/**
 * Число жителей города (`city_population`) — **заглушка**.
 *
 * Точный перенос: `city/population.c` возвращает число жителей города
 * (`int city_population(void)` из `city/population.h:4`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionWarningCheckFoodStocks]
 * для проверки продовольствия пустого участка).
 *
 * Заглушка: реализация `city/population.c` ещё не перенесена; возвращается 0 —
 * «населения нет». Последствие: в `checkFoodStocks` условие `0 >= 200` ложно —
 * продовольственное предупреждение `WARNING_MORE_FOOD_NEEDED` не показывается.
 *
 * @return Число жителей города (пока 0)
 */
fun cityPopulation(): Int = 0

/**
 * Последний использованный дом при добавлении жителей
 * (`city_population_last_used_house_add`) — **заглушка**.
 *
 * Точный перенос: `city/population.c:43` возвращает
 * `city_data.population.last_used_house_add` — id дома, в который в последний
 * раз добавляли жителя (`int city_population_last_used_house_add(void)` из
 * `city/population.h:8`; вызывается из
 * [com.bsl90.exp.julius.building.housePopulationAddToCity] для начала обхода
 * домов по кругу).
 *
 * Заглушка: реализация `city/population.c` ещё не перенесена; возвращается 0 —
 * начальное значение `city_data` (static-структура, обнулённая при старте).
 * Последствие: обход в `housePopulationAddToCity` всегда начинается с id 1.
 *
 * @return Id последнего использованного дома (пока 0)
 */
fun cityPopulationLastUsedHouseAdd(): Int = 0

/**
 * Запоминает дом при добавлении жителей
 * (`city_population_set_last_used_house_add`) — **заглушка**.
 *
 * Точный перенос: `city/population.c:48` сохраняет id:
 * `city_data.population.last_used_house_add = building_id;` (`void
 * city_population_set_last_used_house_add(int building_id)` из
 * `city/population.h:9`; вызывается из
 * [com.bsl90.exp.julius.building.housePopulationAddToCity]).
 *
 * Заглушка: реализация `city/population.c` ещё не перенесена; no-op.
 * Последствие: курсор обхода домов не сохраняется — следующий вызов
 * [cityPopulationLastUsedHouseAdd] снова вернёт 0.
 *
 * @param buildingId Id дома
 */
fun cityPopulationSetLastUsedHouseAdd(buildingId: Int) {
    // Заглушка: city/population.c сохраняет last_used_house_add.
}

/**
 * Последний использованный дом при удалении жителей
 * (`city_population_last_used_house_remove`) — **заглушка**.
 *
 * Точный перенос: `city/population.c:53` возвращает
 * `city_data.population.last_used_house_remove` — id дома, из которого в
 * последний раз удаляли жителя (`int city_population_last_used_house_remove(void)`
 * из `city/population.h:11`; вызывается из
 * [com.bsl90.exp.julius.building.housePopulationRemoveFromCity] для начала
 * обхода домов по кругу).
 *
 * Заглушка: реализация `city/population.c` ещё не перенесена; возвращается 0 —
 * начальное значение `city_data` (static-структура, обнулённая при старте).
 * Последствие: обход в `housePopulationRemoveFromCity` всегда начинается с id 1.
 *
 * @return Id последнего использованного дома (пока 0)
 */
fun cityPopulationLastUsedHouseRemove(): Int = 0

/**
 * Запоминает дом при удалении жителей
 * (`city_population_set_last_used_house_remove`) — **заглушка**.
 *
 * Точный перенос: `city/population.c:58` сохраняет id:
 * `city_data.population.last_used_house_remove = building_id;` (`void
 * city_population_set_last_used_house_remove(int building_id)` из
 * `city/population.h:12`; вызывается из
 * [com.bsl90.exp.julius.building.housePopulationRemoveFromCity]).
 *
 * Заглушка: реализация `city/population.c` ещё не перенесена; no-op.
 * Последствие: курсор обхода домов не сохраняется — следующий вызов
 * [cityPopulationLastUsedHouseRemove] снова вернёт 0.
 *
 * @param buildingId Id дома
 */
fun cityPopulationSetLastUsedHouseRemove(buildingId: Int) {
    // Заглушка: city/population.c сохраняет last_used_house_remove.
}

/**
 * Обнуляет статистику ёмкости населения города
 * (`city_population_clear_capacity`) — **заглушка**.
 *
 * Точный перенос: `city/population.c:63` обнуляет
 * `total_capacity = 0; room_in_houses = 0;` (`void
 * city_population_clear_capacity(void)` из `city/population.h:14`; вызывается
 * из [com.bsl90.exp.julius.building.housePopulationUpdateRoom] перед
 * пересчётом свободных мест).
 *
 * Заглушка: реализация `city/population.c` ещё не перенесена; no-op.
 * Последствие: накопленная ёмкость не обнуляется перед пересчётом — статистика
 * ёмкости (панель населения) будет некорректной после переноса
 * [com.bsl90.exp.julius.city.cityPopulationAddCapacity].
 *
 * @see cityPopulationAddCapacity
 */
fun cityPopulationClearCapacity() {
    // Заглушка: city/population.c обнуляет total_capacity и room_in_houses.
}

/**
 * Добавляет вклад дома в ёмкость населения города
 * (`city_population_add_capacity`) — **заглушка**.
 *
 * Точный перенос: `city/population.c:69` накапливает
 * `total_capacity += max_people; room_in_houses += max_people -
 * people_in_house;` (`void city_population_add_capacity(int people_in_house,
 * int max_people)` из `city/population.h:15`; вызывается из
 * [com.bsl90.exp.julius.building.housePopulationUpdateRoom] для каждого дома,
 * соединённого с Римом).
 *
 * Заглушка: реализация `city/population.c` ещё не перенесена; no-op.
 * Последствие: ёмкость и свободные места города не накапливаются — статистика
 * ёмкости (панель населения) не работает.
 *
 * @param peopleInHouse Число жителей в доме
 * @param maxPeople Максимальное число жителей дома
 */
fun cityPopulationAddCapacity(peopleInHouse: Int, maxPeople: Int) {
    // Заглушка: city/population.c накапливает total_capacity и room_in_houses.
}

/**
 * Годовое обновление населения (`city_population_yearly_update`) — **заглушка**.
 *
 * Точный перенос: `city/population.c:353` при
 * `yearly_update_requested` выполняет
 * `yearly_advance_ages_and_calculate_deaths(); yearly_calculate_births();
 * yearly_recalculate_population();` (`void
 * city_population_yearly_update(void)` из `city/population.h:57`; вызывается
 * из [com.bsl90.exp.julius.building.housePopulationUpdateMigration]).
 *
 * Заглушка: реализация `city/population.c` ещё не перенесена; no-op.
 * Последствие: годовой цикл не двигает возраст переписи, не начисляет смерти
 * и рождения — численность населения по возрастам не обновляется.
 */
fun cityPopulationYearlyUpdate() {
    // Заглушка: city/population.c двигает возраст, смерти и рождения.
}