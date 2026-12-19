package com.bsl90.exp.julius.building

/**
 * Реестр моделей зданий — порт `model_get_building` из `building/model.h`.
 *
 * ЗАГЛУШКА: возвращает модель с нулевым `laborers` для любого типа;
 * настоящие данные (из model.txt) будут загружены при переносе модуля model.
 */
object ModelRegistry {

    /** const model_building *model_get_building(building_type type) */
    fun modelGetBuilding(type: BuildingType): ModelBuilding = ModelBuilding(laborers = 0)
}