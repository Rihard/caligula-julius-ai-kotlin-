package com.bsl90.exp.julius.map

/**
 * Рельеф для маршрутизации — порт `map/routing_terrain.c` (+ `map/routing_terrain.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции обновления рельефа
 * маршрутизации, используемые портируемым кодом.
 */

/**
 * Обновляет сушу для маршрутизации (`map_routing_update_land`) — **заглушка**.
 *
 * Точный перенос: `map/routing_terrain.c` обновляет данные рельефа суши
 * для маршрутизации (вызывается из
 * [com.bsl90.exp.julius.building.buildingUpdateState] при удалении здания).
 *
 * Заглушка: реализация `map/routing_terrain.c` ещё не перенесена.
 */
fun mapRoutingUpdateLand() {
    // Заглушка: map/routing_terrain.c обновляет сушу для маршрутизации.
}