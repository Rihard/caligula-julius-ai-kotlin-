package com.bsl90.exp.julius.map

/**
 * Точка карты — порт структуры `map_point` из `map/point.h`.
 */
data class MapPoint(
    /** int x — координата X. */
    var x: Int = 0,

    /** int y — координата Y. */
    var y: Int = 0,
)

/**
 * Тайл карты — порт структуры `map_tile` из `map/point.h:9–13`.
 *
 * В отличие от [MapPoint] хранит смещение клетки на сетке (`grid_offset`).
 * Дефолты полей = memset-0.
 */
data class MapTile(
    /** int x — координата X. */
    var x: Int = 0,

    /** int y — координата Y. */
    var y: Int = 0,

    /** int grid_offset — смещение клетки на сетке карты. */
    var gridOffset: Int = 0,
)

/**
 * Записывает координаты в точку (`map_point_store_result`) — **заглушка**.
 *
 * Точный перенос: `map/point.c:5–9` пишет [x]/[y] в точку [point] и в
 * static-кэш `last` (`point->x = last.x = x; point->y = last.y = y;`), чтобы
 * `map_point_get_last_result` мог вернуть предыдущий результат — оригинальная
 * игра передавала координаты через глобальные переменные (`void
 * map_point_store_result(int x, int y, map_point *point)` из
 * `map/point.h:25`; вызывается из
 * [com.bsl90.exp.julius.building.buildingDockGetFreeDestination] и
 * [com.bsl90.exp.julius.building.buildingDockGetQueueDestination]).
 *
 * Заглушка: реализация `map/point.c` ещё не перенесена; пишет `point.x = x`,
 * `point.y = y` — поведение C в нетронутом состоянии. Static-кэш `last` не
 * обновляется: `map_point_get_last_result` ещё не портирована и его не
 * читает. Последствие: при переносе `map/point.c` кэш нужно будет добавить в
 * этот файл.
 *
 * @param x Координата X
 * @param y Координата Y
 * @param point Точка для записи координат
 */
fun mapPointStoreResult(x: Int, y: Int, point: MapPoint) {
    point.x = x
    point.y = y
}