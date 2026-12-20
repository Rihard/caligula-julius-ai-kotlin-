package com.bsl90.exp.julius.map

/**
 * Клетки зданий — порт `map/building_tiles.c` (+ `map/building_tiles.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции удаления клеток
 * зданий, используемые портируемым кодом.
 */

/**
 * Удаляет клетки здания (`map_building_tiles_remove`) — **заглушка**.
 *
 * Точный перенос: `map/building_tiles.c` удаляет клетки карты, занятые
 * зданием с идентификатором [buildingId] в клетке `(x, y)` (вызывается из
 * [com.bsl90.exp.julius.building.buildingUpdateState] при удалении здания).
 *
 * Заглушка: реализация `map/building_tiles.c` ещё не перенесена.
 *
 * @param buildingId Идентификатор здания
 * @param x Координата X клетки
 * @param y Координата Y клетки
 */
fun mapBuildingTilesRemove(buildingId: Int, x: Int, y: Int) {
    // Заглушка: map/building_tiles.c удаляет клетки здания.
}