package com.bsl90.exp.julius.city

/**
 * Здоровье города — порт `city/health.c` (+ `city/health.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции здоровья города,
 * используемые портируемым кодом. Первый файл модуля `city/health.c` —
 * перенесены только функции-заглушки, необходимые
 * [com.bsl90.exp.julius.building.buildingCountUpdate].
 */

/**
 * Сбрасывает счётчик работников госпиталя (`city_health_reset_hospital_workers`) —
 * **заглушка**.
 *
 * Точный перенос: `city/health.c:140` обнуляет счётчик работников госпиталя
 * `city_data.health.num_hospital_workers` (`void
 * city_health_reset_hospital_workers(void)` из `city/health.h:10`; вызывается
 * из [com.bsl90.exp.julius.building.buildingCountUpdate] в начале пересчёта).
 *
 * Заглушка: реализация `city/health.c` ещё не перенесена; пустое тело.
 * Последствие: счётчик работников госпиталя не обнуляется — но и не
 * накапливается, так как [cityHealthAddHospitalWorkers] тоже заглушка.
 */
fun cityHealthResetHospitalWorkers() {
    // Заглушка: city/health.c обнуляет счётчик работников госпиталя
    // city_data.health.num_hospital_workers.
}

/**
 * Накапливает работников госпиталя (`city_health_add_hospital_workers`) —
 * **заглушка**.
 *
 * Точный перенос: `city/health.c:145` увеличивает счётчик работников госпиталя
 * `city_data.health.num_hospital_workers` на [amount] (`void
 * city_health_add_hospital_workers(int amount)` из `city/health.h:12`;
 * вызывается из [com.bsl90.exp.julius.building.buildingCountUpdate] в ветке
 * `BUILDING_HOSPITAL`).
 *
 * Заглушка: реализация `city/health.c` ещё не перенесена; пустое тело.
 * Последствие: работники госпиталя не накапливаются — потребитель
 * `city_health_update` (`city/health.c`) не портирован, так что счётчик пока
 * никем не читается.
 *
 * @param amount Число работников госпиталя
 */
fun cityHealthAddHospitalWorkers(amount: Int) {
    // Заглушка: city/health.c увеличивает счётчик работников госпиталя на amount.
}