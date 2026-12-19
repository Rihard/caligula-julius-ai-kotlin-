package com.bsl90.exp.julius.building

/**
 * Проверки типа здания — порт функций из `building/industry.c` / `building/industry.h`.
 *
 * ЗАГЛУШКА: реализован только `buildingIsWorkshop`, используемый
 * `buildingAnimationOffset`; остальные проверки (farm и др.) будут
 * добавлены при переносе модуля industry.
 */
object BuildingIndustry {

    /**
     * int building_is_workshop(building_type type)
     *
     * Точный перенос: `type >= BUILDING_WINE_WORKSHOP && type <= BUILDING_POTTERY_WORKSHOP`.
     */
    fun buildingIsWorkshop(type: BuildingType): Boolean =
        type.value >= BuildingType.WINE_WORKSHOP.value && type.value <= BuildingType.POTTERY_WORKSHOP.value
}