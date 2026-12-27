package com.bsl90.exp.julius.building

/**
 * Проверки типа здания — порт функций из `building/industry.c` / `building/industry.h`.
 *
 * ЗАГЛУШКА: реализован только `buildingIsWorkshop`, используемый
 * `buildingAnimationOffset`; остальные проверки (farm и др.) будут
 * добавлены при переносе модуля industry.
 */
object Industry {

    /**
     * int building_is_workshop(building_type type)
     *
     * Точный перенос: `type >= BUILDING_WINE_WORKSHOP && type <= BUILDING_POTTERY_WORKSHOP`.
     */
    fun buildingIsWorkshop(type: BuildingType): Boolean =
        type.value >= BuildingType.WINE_WORKSHOP.value && type.value <= BuildingType.POTTERY_WORKSHOP.value
}

/**
 * Проверяет, произвёл ли здание ресурс
 * (`building_industry_has_produced_resource`) — **заглушка**.
 *
 * Точный перенос: `building/industry.c:102` возвращает
 * `b->data.industry.progress >= max_progress(b)`
 * (`int building_industry_has_produced_resource(building *b)` из
 * `building/industry.h:13`; вызывается из
 * [com.bsl90.exp.julius.building.spawnFigureIndustry]).
 *
 * Заглушка: реализация `building/industry.c` ещё не перенесена; возвращается 0 —
 * «ресурс не произведён». Последствие: возчик фабрики не порождается до
 * переноса `building/industry.c`.
 *
 * @param b Здание промышленного типа
 * @return 1, если ресурс произведён (пока 0)
 */
fun buildingIndustryHasProducedResource(b: Building): Int = 0

/**
 * Запускает новое производство
 * (`building_industry_start_new_production`) — **заглушка**.
 *
 * Точный перенос: `building/industry.c:107` сбрасывает прогресс, расходует raw
 * materials (при `subtype.workshop_type` и `loads_stored > 1` выставляет
 * `has_raw_materials = 1`, декремент `loads_stored`), обновляет графику фермы
 * (`void building_industry_start_new_production(building *b)` из
 * `building/industry.h:14`; вызывается из
 * [com.bsl90.exp.julius.building.spawnFigureIndustry]).
 *
 * Заглушка: реализация `building/industry.c` ещё не перенесена; прогресс не
 * сброшен. Последствие: не достигается — вызов только после
 * [buildingIndustryHasProducedResource] (которая тоже заглушка).
 *
 * @param b Здание промышленного типа
 */
fun buildingIndustryStartNewProduction(b: Building) {
    // Заглушка: building/industry.c запускает новое производство.
}