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