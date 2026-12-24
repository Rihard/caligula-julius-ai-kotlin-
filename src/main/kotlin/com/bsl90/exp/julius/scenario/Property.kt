package com.bsl90.exp.julius.scenario

/**
 * Свойства сценария — порт `scenario/property.c` (+ `scenario/property.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут свойства сценария,
 * используемые портируемым кодом. Первый файл пакета `scenario`.
 */

/**
 * Поставляет ли Рим пшеницу (`scenario_property_rome_supplies_wheat`) — **заглушка**.
 *
 * Точный перенос: `scenario/property.c` возвращает свойство сценария —
 * поставляет ли Рим пшеницу (`int scenario_property_rome_supplies_wheat(void)`
 * из `scenario/property.h:50`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionWarningCheckFoodStocks]).
 *
 * Заглушка: реализация `scenario/property.c` ещё не перенесена; возвращается 0
 * — «Рим не поставляет пшеницу». Последствие: ветка `checkFoodStocks`
 * недостижима из-за [com.bsl90.exp.julius.city.cityPopulation] → 0.
 *
 * @return 1, если Рим поставляет пшеницу (пока 0)
 */
fun scenarioPropertyRomeSuppliesWheat(): Int = 0