package com.bsl90.exp.julius.map

/**
 * Клетки карты — порт `map/tiles.c` (+ `map/tiles.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции обновления клеток,
 * используемые портируемым кодом.
 */

/**
 * Обновляет все стены (`map_tiles_update_all_walls`) — **заглушка**.
 *
 * Точный перенос: `map/tiles.c` пересчитывает все стены на карте
 * (вызывается из [com.bsl90.exp.julius.building.buildingUpdateState] при
 * удалении башни или ворот).
 *
 * Заглушка: реализация `map/tiles.c` ещё не перенесена.
 */
fun mapTilesUpdateAllWalls() {
    // Заглушка: map/tiles.c обновляет все стены.
}

/**
 * Обновляет все акведуки (`map_tiles_update_all_aqueducts`) — **заглушка**.
 *
 * Точный перенос: `map/tiles.c` пересчитывает все акведуки на карте
 * (вызывается из [com.bsl90.exp.julius.building.buildingUpdateState] при
 * удалении резервуара).
 *
 * Заглушка: реализация `map/tiles.c` ещё не перенесена.
 *
 * @param includeConstruction Включать ли строящиеся акведуки
 */
fun mapTilesUpdateAllAqueducts(includeConstruction: Int) {
    // Заглушка: map/tiles.c обновляет все акведуки.
}

/**
 * Обновляет все дороги (`map_tiles_update_all_roads`) — **заглушка**.
 *
 * Точный перенос: `map/tiles.c` пересчитывает все дороги на карте
 * (вызывается из [com.bsl90.exp.julius.building.buildingUpdateState] при
 * удалении здания с дорогой).
 *
 * Заглушка: реализация `map/tiles.c` ещё не перенесена.
 */
fun mapTilesUpdateAllRoads() {
    // Заглушка: map/tiles.c обновляет все дороги.
}