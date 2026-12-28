package com.bsl90.exp.julius.scenario

/**
 * Свойства сценария — порт `scenario/property.c` (+ `scenario/property.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут свойства сценария,
 * используемые портируемым кодом. Первый файл пакета `scenario`.
 */

/**
 * Климат — умеренный (`CLIMATE_CENTRAL` из `scenario/property.h:7`):
 * значение по умолчанию (нулевая инициализация `scenario.climate`).
 */
const val CLIMATE_CENTRAL = 0

/**
 * Климат — северный (`CLIMATE_NORTHERN` из `scenario/property.h:8`).
 */
const val CLIMATE_NORTHERN = 1

/**
 * Климат — пустыня (`CLIMATE_DESERT` из `scenario/property.h:9`).
 */
const val CLIMATE_DESERT = 2

/**
 * Климат сценария (`scenario_property_climate`) — **заглушка**.
 *
 * Точный перенос: `scenario/property.c:101` возвращает `scenario.climate`
 * (`scenario_climate scenario_property_climate(void)` из
 * `scenario/property.h:46`; enum `scenario_climate` — `scenario/property.h:7–9`).
 *
 * Заглушка: сценарные данные (`scenario/data.h`) ещё не портированы;
 * возвращается [CLIMATE_CENTRAL] — значение `scenario.climate` в нетронутом
 * static-сценарии (нулевая инициализация). Последствие: ветка северного
 * климата в
 * [com.bsl90.exp.julius.building.buildingIndustryUpdateWheatProduction]
 * мертва — пшеница растёт везде.
 *
 * @return Климат сценария (пока всегда [CLIMATE_CENTRAL])
 */
fun scenarioPropertyClimate(): Int = CLIMATE_CENTRAL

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