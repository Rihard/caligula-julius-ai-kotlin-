package com.bsl90.exp.julius.building

/**
 * Модель здания — порт структуры `model_building` из `building/model.h`.
 *
 * ЗАГЛУШКА: оставлено только поле `laborers`, используемое
 * `buildingAnimationOffset`; остальные поля C-структуры (cost,
 * desirability*, и т.д.) будут добавлены при переносе модуля model.
 */
data class ModelBuilding(
    /** int laborers — число работников здания. */
    val laborers: Int = 0,
)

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