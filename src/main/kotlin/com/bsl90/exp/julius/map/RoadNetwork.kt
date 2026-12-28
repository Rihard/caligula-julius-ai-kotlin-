package com.bsl90.exp.julius.map

/**
 * Дорожные сети — часть `map/road_network.c` (+ `map/road_network.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `map/road_network.c` этот
 * файл дополняется реальными функциями на месте. Сейчас перенесён только
 * доступ к сети клетки — **заглушка**.
 */

/**
 * Возвращает id дорожной сети клетки (`map_road_network_get`) — **заглушка**.
 *
 * Точный перенос: `map/road_network.c` возвращает id дорожной сети клетки с
 * смещением [gridOffset] из реестра сетей (`int map_road_network_get(int
 * grid_offset)` из `map/road_network.h:6`; вызывается из
 * [com.bsl90.exp.julius.building.buildingMaintenanceCheckRomeAccess] для
 * складов, ипподромов и прочих зданий).
 *
 * Заглушка: реализация `map/road_network.c` ещё не перенесена; всегда
 * возвращается 0 — «сеть не найдена» (реестр сетей не заполняется).
 * Последствие: `roadNetworkId` зданий всегда 0.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @return Id дорожной сети клетки (пока 0)
 */
fun mapRoadNetworkGet(gridOffset: Int): Int = 0