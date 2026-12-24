package com.bsl90.exp.julius.building

/**
 * Подсчёт зданий — порт `building/count.c` (+ `building/count.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции подсчёта зданий,
 * используемые портируемым кодом.
 */

/**
 * Возвращает число зданий данного типа в городе (`building_count_total`) — **заглушка**.
 *
 * Точный перенос: `building/count.c` возвращает число зданий типа [type]
 * в городе (`int building_count_total(building_type type)` из
 * `building/count.h:30`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionPlaceBuilding] в ветке
 * `BUILDING_BARRACKS` для проверки уникальности казарм).
 *
 * Заглушка: реализация `building/count.c` ещё не перенесена. Последствие:
 * проверка уникальности казарм всегда проходит (0 зданий) до переноса
 * `building/count.c`.
 *
 * @param type Тип здания
 * @return Число зданий данного типа (пока 0)
 */
fun buildingCountTotal(type: BuildingType): Int = 0

/**
 * Число активных добывающих зданий ресурса (`building_count_industry_active`) — **заглушка**.
 *
 * Точный перенос: `building/count.c` возвращает число активных добывающих
 * зданий ресурса [resource] (`int
 * building_count_industry_active(resource_type resource)` из
 * `building/count.h:37`; вызывается из ресурсных проверок мастерских
 * [com.bsl90.exp.julius.building.buildingConstructionWarningCheckAll]).
 *
 * Заглушка: реализация `building/count.c` ещё не перенесена; возвращается 0 —
 * «добывающих зданий нет». Последствие: предупреждения о сырье для мастерских
 * (`WARNING_IRON_NEEDED` и аналогичные) срабатывают на любом размещении.
 *
 * @param resource Тип ресурса (значение enum
 *   [com.bsl90.exp.julius.city.ResourceType])
 * @return Число активных добывающих зданий ресурса (пока 0)
 */
fun buildingCountIndustryActive(resource: Int): Int = 0