package com.bsl90.exp.julius.map

/**
 * Доступ по дороге — порт `map/road_access.c` (+ `map/road_access.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции поиска дороги,
 * используемые портируемым кодом.
 */

/**
 * Ищет дорогу к участку (`map_has_road_access`) — **заглушка**.
 *
 * Точный перенос: `map/road_access.c` ищет дорогу к участку размером [size]
 * клеток в точке `(x, y)`; при успехе записывает точку входа на дорогу в
 * [road] (`int map_has_road_access(int x, int y, int size, map_point *road)`
 * из `map/road_access.h:6`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionWarningCheckRoadAccess]).
 *
 * Заглушка: реализация `map/road_access.c` ещё не перенесена; возвращается 0 —
 * «дорога не найдена» (как в нетронутом городе). Последствие:
 * `WARNING_ROAD_ACCESS_NEEDED` срабатывает на любом размещении. Параметр
 * [road] — C-указатель `map_point *`, вызывается с `0`/`null`.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер здания в клетках
 * @param road Точка входа на дорогу (C-указатель `map_point *`; пока не пишется)
 * @return 1, если дорога найдена (пока 0)
 */
fun mapHasRoadAccess(x: Int, y: Int, size: Int, road: MapPoint?): Int = 0

/**
 * Ищет дорогу к ипподрому (`map_has_road_access_hippodrome`) — **заглушка**.
 *
 * Точный перенос: `map/road_access.c` то же, что [mapHasRoadAccess], но для
 * ипподрома (`int map_has_road_access_hippodrome(int x, int y, map_point
 * *road)` из `map/road_access.h:8`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionWarningCheckRoadAccess]
 * в ветке `BUILDING_HIPPODROME`).
 *
 * Заглушка: реализация `map/road_access.c` ещё не перенесена; возвращается 0 —
 * «дорога не найдена». Последствие: `WARNING_ROAD_ACCESS_NEEDED` срабатывает
 * для ипподрома на любом размещении. Параметр [road] — C-указатель
 * `map_point *`, вызывается с `0`/`null`.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param road Точка входа на дорогу (C-указатель `map_point *`; пока не пишется)
 * @return 1, если дорога найдена (пока 0)
 */
fun mapHasRoadAccessHippodrome(x: Int, y: Int, road: MapPoint?): Int = 0