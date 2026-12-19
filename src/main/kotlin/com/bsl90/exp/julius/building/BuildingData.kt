package com.bsl90.exp.julius.building

/**
 * Разunion-данные здания — порт анонимного union `building.data`
 * из `building/building.h`.
 *
 * ЗАГЛУШКА: в Kotlin вместо union используются nullable-поля; заполнено
 * только то, что нужно `buildingAnimationOffset` (`dock` и `industry`).
 * Остальные ветки union (market, granary, temple и др.) будут добавлены
 * при переносе соответствующих модулей.
 */
data class BuildingData(
    /** Ветка union `dock` — данные дока. */
    val dock: DockData? = null,

    /** Ветка union `industry` — данные промышленного здания. */
    val industry: IndustryData? = null,
)