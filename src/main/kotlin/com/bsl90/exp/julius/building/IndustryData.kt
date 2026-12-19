package com.bsl90.exp.julius.building

/**
 * Данные промышленного здания — порт вложенной структуры `building.data.industry`
 * из `building/building.h`.
 *
 * ЗАГЛУШКА: оставлено только поле `progress`, используемое
 * `buildingAnimationOffset` (ветка виноделия); остальные поля C-структуры
 * (`blessingDaysLeft`, `curseDaysLeft`, `hasRawMaterials`, `hasFish`,
 * `orientation`, `fishingBoatId`) будут добавлены при переносе модуля industry.
 */
data class IndustryData(
    /** short progress — прогресс производства. */
    val progress: Int = 0,
)