package com.bsl90.exp.julius.building

/**
 * Строительство (размещение зданий) — порт `building/construction.c`
 * (+ `building/construction.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции размещения зданий,
 * используемые портируемым кодом.
 */

/**
 * Результат проверки размещения на рельефе (`building_construction_can_place_on_terrain`).
 *
 * В C функция возвращает `int` (можно ли размещать), а идентификатор
 * предупреждения пишет через выходной параметр `int *warning_id`; здесь оба
 * выхода объединены в data class.
 *
 * @property canPlace Можно ли размещать (1 — да, 0 — нет)
 * @property warningId Идентификатор предупреждения (0 — нет предупреждения)
 */
data class CanPlaceOnTerrainResult(
    val canPlace: Int,
    val warningId: Int,
)

/**
 * Очищает тип строительства (`building_construction_clear_type`) — **заглушка**.
 *
 * Точный перенос: `building/construction.c` очищает текущий тип строительства
 * (`void building_construction_clear_type(void)` из
 * `building/construction.h:10`; вызывается из
 * [com.bsl90.exp.julius.building.addToMap] в ветке `BUILDING_TRIUMPHAL_ARCH`).
 *
 * Заглушка: реализация `building/construction.c` ещё не перенесена.
 * Последствие: очистка типа не работает до переноса `building/construction.c`.
 */
fun buildingConstructionClearType() {
    // Заглушка: building/construction.c очищает тип строительства.
}

/**
 * Возвращает ориентацию дорог (`building_construction_road_orientation`) — **заглушка**.
 *
 * Точный перенос: `building/construction.c` возвращает ориентацию дорог в
 * точке строительства (`int building_construction_road_orientation(void)`
 * из `building/construction.h:33`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionPlaceBuilding] в ветках
 * `BUILDING_GATEHOUSE`/`BUILDING_TRIUMPHAL_ARCH` для выбора ориентации).
 *
 * Заглушка: реализация `building/construction.c` ещё не перенесена.
 * Последствие: ориентация дорог всегда 0 до переноса `building/construction.c`.
 *
 * @return Ориентация дорог (пока 0)
 */
fun buildingConstructionRoadOrientation(): Int = 0

/**
 * Проверяет, можно ли разместить здание на рельефе
 * (`building_construction_can_place_on_terrain`) — **заглушка**.
 *
 * Точный перенос: `building/construction.c` проверяет рельеф в точке
 * `(x, y)` и пишет идентификатор предупреждения через выходной параметр
 * (`int building_construction_can_place_on_terrain(int x, int y, int
 * *warning_id)` из `building/construction.h:30`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionPlaceBuilding] на
 * общем пути размещения).
 *
 * Заглушка: реализация `building/construction.c` ещё не перенесена.
 * Последствие: размещение всегда возможно (`canPlace = 1`,
 * `warningId = 0`) до переноса `building/construction.c`.
 *
 * @param x Координата X
 * @param y Координата Y
 * @return Результат проверки (пока `CanPlaceOnTerrainResult(1, 0)`)
 */
fun buildingConstructionCanPlaceOnTerrain(x: Int, y: Int): CanPlaceOnTerrainResult =
    CanPlaceOnTerrainResult(1, 0)