package com.bsl90.exp.julius.building

/**
 * Доки — порт `building/dock.c` (+ `building/dock.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции дока, используемые
 * портируемым кодом.
 */

/**
 * Проверяет, соединён ли док с открытой водой
 * (`building_dock_is_connected_to_open_water`) — **заглушка**.
 *
 * Точный перенос: `building/dock.c` проверяет, соединён ли док в точке
 * `(x, y)` с открытой водой (`int
 * building_dock_is_connected_to_open_water(int x, int y)` из
 * `building/dock.h:11`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionPlaceBuilding] в ветке
 * `BUILDING_DOCK`).
 *
 * Заглушка: реализация `building/dock.c` ещё не перенесена. Последствие:
 * док всегда считается соединённым с открытой водой (возвращается 1) до
 * переноса `building/dock.c`.
 *
 * @param x Координата X
 * @param y Координата Y
 * @return 1, если док соединён с открытой водой (пока всегда 1)
 */
fun buildingDockIsConnectedToOpenWater(x: Int, y: Int): Int = 1