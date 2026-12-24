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

/**
 * Обновляет маршрутизацию у стен (`map_routing_update_walls`) — **заглушка**.
 *
 * Точный перенос: `map/routing_terrain.c` обновляет данные маршрутизации
 * у стен (`void map_routing_update_walls(void)` из
 * `map/routing_terrain.h:8`; вызывается из
 * [com.bsl90.exp.julius.building.addToMap] в конце, после размещения здания).
 *
 * Заглушка: реализация `map/routing_terrain.c` ещё не перенесена.
 * Последствие: маршруты не обновляются до переноса `map/routing_terrain.c`.
 */
fun mapRoutingUpdateWalls() {
    // Заглушка: map/routing_terrain.c обновляет маршрутизацию у стен.
}

/**
 * Обновляет маршрутизацию по воде (`map_routing_update_water`) — **заглушка**.
 *
 * Точный перенос: `map/routing_terrain.c` пересчитывает маршрутизацию по воде
 * — инициализирует `terrain_water` и проходит по всей карте, помечая клетки
 * воды, окружённые водой (`map/routing_terrain.c:210+`).
 *
 * Заглушка: реализация `map/routing_terrain.c` ещё не перенесена.
 * Последствие: маршруты воды не обновляются после очистки земли
 * (`clearLandConfirmed`) до переноса `map/routing_terrain.c`.
 */
fun mapRoutingUpdateWater() {
    // Заглушка: map/routing_terrain.c пересчитывает маршрутизацию по воде.
}