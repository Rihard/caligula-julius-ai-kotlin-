package com.bsl90.exp.julius.map

/**
 * Ориентация зданий — порт `map/orientation.c` (+ `map/orientation.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции ориентации зданий
 * у дороги, используемые портируемым кодом.
 */

/**
 * Обновляет ориентацию зданий (`map_orientation_update_buildings`) — **заглушка**.
 *
 * Точный перенос: `map/orientation.c` обновляет ориентацию всех зданий у
 * дорог (`void map_orientation_update_buildings(void)` из
 * `map/orientation.h:10`; вызывается из
 * [com.bsl90.exp.julius.building.addToMap] в ветке `BUILDING_GATEHOUSE`).
 *
 * Заглушка: реализация `map/orientation.c` ещё не перенесена. Последствие:
 * ориентация зданий у дорог не обновляется до переноса `map/orientation.c`.
 */
fun mapOrientationUpdateBuildings() {
    // Заглушка: map/orientation.c обновляет ориентацию зданий.
}

/**
 * Возвращает ориентацию воротня (`map_orientation_for_gatehouse`) — **заглушка**.
 *
 * Точный перенос: `map/orientation.c` возвращает ориентацию воротни в точке
 * `(x, y)` по дорогам (`int map_orientation_for_gatehouse(int x, int y)` из
 * `map/orientation.h:6`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionPlaceBuilding] в ветке
 * `BUILDING_GATEHOUSE`).
 *
 * Заглушка: реализация `map/orientation.c` ещё не перенесена. Последствие:
 * воротня всегда получает ориентацию 0 → fallback 1/2/3 до переноса
 * `map/orientation.c`.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @return Ориентация воротни (пока 0)
 */
fun mapOrientationForGatehouse(x: Int, y: Int): Int = 0

/**
 * Возвращает ориентацию триумфальной арки (`map_orientation_for_triumphal_arch`) — **заглушка**.
 *
 * Точный перенос: `map/orientation.c` возвращает ориентацию триумфальной
 * арки в точке `(x, y)` по дорогам (`int
 * map_orientation_for_triumphal_arch(int x, int y)` из
 * `map/orientation.h:8`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionPlaceBuilding] в ветке
 * `BUILDING_TRIUMPHAL_ARCH`).
 *
 * Заглушка: реализация `map/orientation.c` ещё не перенесена. Последствие:
 * арка всегда получает ориентацию 0 → fallback 1/2/3 до переноса
 * `map/orientation.c`.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @return Ориентация арки (пока 0)
 */
fun mapOrientationForTriumphalArch(x: Int, y: Int): Int = 0