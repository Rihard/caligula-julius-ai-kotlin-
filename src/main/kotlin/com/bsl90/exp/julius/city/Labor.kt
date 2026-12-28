package com.bsl90.exp.julius.city

/**
 * Работники города — порт `city/labor.c` (+ `city/labor.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции работников города,
 * используемые портируемым кодом.
 */

/**
 * Число работников, нужных городу (`city_labor_workers_needed`) — **заглушка**.
 *
 * Точный перенос: `city/labor.c` возвращает число работников, нужных городу
 * (`int city_labor_workers_needed(void)` из `city/labor.h:15`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionWarningCheckWorkers] для
 * предупреждения о нехватке работников).
 *
 * Заглушка: реализация `city/labor.c` ещё не перенесена; возвращается 0 —
 * «работников не нужно». Последствие: в `checkWorkers` условие `0 >= 10` ложно
 * — `WARNING_WORKERS_NEEDED` не показывается; ветка и так мертва до переноса
 * `building/model.c` (`ModelRegistry.modelGetBuilding` → `laborers = 0`).
 *
 * @return Число нужных городу работников (пока 0)
 */
fun cityLaborWorkersNeeded(): Int = 0

/**
 * Расчёт работников города (`city_labor_calculate_workers`) — **заглушка**.
 *
 * Точный перенос: `city/labor.c:125` вычисляет
 * `percentage_plebs = calc_percentage(num_plebs, num_plebs + num_patricians)`,
 * `working_age = calc_adjust_with_percentage(city_population_people_of_working_age(), 60)`
 * и `workers_available = calc_adjust_with_percentage(working_age,
 * percentage_plebs)` (`void city_labor_calculate_workers(int num_plebs,
 * int num_patricians)` из `city/labor.h:28`; вызывается из
 * [com.bsl90.exp.julius.building.housePopulationUpdateMigration]).
 *
 * Заглушка: реализация `city/labor.c` ещё не перенесена; no-op.
 * Последствие: процент плебеев, работоспособное население и доступные
 * работники не пересчитываются — распределение работников
 * ([cityLaborWorkersNeeded] и последующие функции `city/labor.c`) работает по
 * нетронутым данным.
 *
 * @param numPlebs Число жителей плебеев (дома ниже виллы)
 * @param numPatricians Число жителей патрициев (дома от виллы и выше)
 */
fun cityLaborCalculateWorkers(numPlebs: Int, numPatricians: Int) {
    // Заглушка: city/labor.c пересчитывает percentage_plebs, working_age и workers_available.
}