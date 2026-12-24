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