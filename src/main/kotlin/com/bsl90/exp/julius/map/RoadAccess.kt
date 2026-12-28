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

/**
 * Ищет дорогу к зернохранилищу (`map_has_road_access_granary`) — **заглушка**.
 *
 * Точный перенос: `map/road_access.c:60` проверяет 4 позиционных тайла вокруг
 * зернохранилища — `(x+1, y−1)`, `(x+3, y+1)`, `(x+1, y+3)`, `(x−1, y+1)` — на
 * `TERRAIN_ROAD` и при успехе записывает найденную точку в [road]
 * (`int map_has_road_access_granary(int x, int y, map_point *road)` из
 * `map/road_access.h:10`; вызывается из
 * [com.bsl90.exp.julius.building.spawnFigureGranary]).
 *
 * Заглушка: реализация `map/road_access.c` ещё не перенесена; возвращается 0 —
 * «дорога к зернохранилищу не найдена». Последствие: кладовщик зернохранилища
 * не порождается. Параметр [road] — C-указатель `map_point *`.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param road Точка входа на дорогу (C-указатель `map_point *`; пока не пишется)
 * @return 1, если дорога найдена (пока 0)
 */
fun mapHasRoadAccessGranary(x: Int, y: Int, road: MapPoint?): Int = 0

/**
 * Ищет ближайшую дорогу в радиусе (`map_closest_road_within_radius`) —
 * **заглушка**.
 *
 * Точный перенос: `map/road_access.c:104` ищет ближайшую дорогу к участку
 * размером [size] клеток в точке `(x, y)` в радиусе [radius]; при успехе
 * записывает координаты дороги в C-выходные параметры `int *x_road, *y_road`
 * (→ мутируемый [road], D2) и возвращает 1 (`int
 * map_closest_road_within_radius(int x, int y, int size, int radius, int
 * *x_road, int *y_road)` из `map/road_access.h:14`; вызывается из
 * [com.bsl90.exp.julius.building.buildingMaintenanceCheckRomeAccess] для домов).
 *
 * Заглушка: реализация `map/road_access.c` ещё не перенесена; возвращается 0 —
 * «дорога не найдена» (как в городе без дорог). Последствие: все дома в
 * `checkRomeAccess` проходят ветку «дороги нет» → выселение жителей и
 * состояние `UNDO` через 5 тиков.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер здания в клетках
 * @param radius Радиус поиска дороги
 * @param road Точка для записи координат дороги (C-выходные `*x_road, *y_road`;
 *   пока не пишется)
 * @return 1, если дорога найдена (пока 0)
 */
fun mapClosestRoadWithinRadius(x: Int, y: Int, size: Int, radius: Int, road: MapPoint): Int = 0

/**
 * Ищет ближайшую достижимую дорогу в радиусе
 * (`map_closest_reachable_road_within_radius`) — **заглушка**.
 *
 * Точный перенос: `map/road_access.c:136` то же, что
 * [mapClosestRoadWithinRadius], но только для дорог, достижимых из Рима;
 * координаты пишет в C-выходные параметры `int *x_road, *y_road` (→ [road],
 * D2) и возвращает 1 (`int map_closest_reachable_road_within_radius(int x,
 * int y, int size, int radius, int *x_road, int *y_road)` из
 * `map/road_access.h:15`; вызывается из
 * [com.bsl90.exp.julius.building.buildingMaintenanceCheckRomeAccess] для домов
 * с недостижимой дорогой).
 *
 * Заглушка: реализация `map/road_access.c` ещё не перенесена; возвращается 0 —
 * «достижимая дорога не найдена». Последствие: дом с недостижимой дорогой
 * проходит ветку «нет достижимой дороги» → `UNDO` через 8 тиков.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер здания в клетках
 * @param radius Радиус поиска дороги
 * @param road Точка для записи координат дороги (C-выходные `*x_road, *y_road`;
 *   пока не пишется)
 * @return 1, если достижимая дорога найдена (пока 0)
 */
fun mapClosestReachableRoadWithinRadius(x: Int, y: Int, size: Int, radius: Int, road: MapPoint): Int = 0

/**
 * Ищет дорогу к крупнейшей дорожной сети (`map_road_to_largest_network`) —
 * **заглушка**.
 *
 * Точный перенос: `map/road_access.c:146` ищет дорогу к участку размером
 * [size] клеток в точке `(x, y)` крупнейшей дорожной сети; при успехе
 * записывает координаты дороги в C-выходные параметры `int *x_road, *y_road`
 * (→ [road], D2) и возвращает grid offset дороги, иначе −1 (`int
 * map_road_to_largest_network(int x, int y, int size, int *x_road, int
 * *y_road)` из `map/road_access.h:16`; вызывается из
 * [com.bsl90.exp.julius.building.buildingMaintenanceCheckRomeAccess] для
 * складов и прочих зданий).
 *
 * Заглушка: реализация `map/road_access.c` ещё не перенесена; возвращается 0 —
 * «дорога не найдена» (D10). Расхождение: C-возврат — grid offset или −1, и
 * вызывающий код проверяет `>= 0`, поэтому ветка «дорога найдена» при заглушке
 * формально проходит — но с нулевыми координатами дороги ([road] не пишется) и
 * нулевыми полями доступа ([mapRoadNetworkGet] → 0, [mapRoutingDistance] → 0).
 * Последствие: поля дорожного доступа зданий (`roadNetworkId`,
 * `distanceFromEntry`, `roadAccessX/Y`) заполняются нулями.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер здания в клетках
 * @param road Точка для записи координат дороги (C-выходные `*x_road, *y_road`;
 *   пока не пишется)
 * @return Grid offset дороги или −1 (пока 0)
 */
fun mapRoadToLargestNetwork(x: Int, y: Int, size: Int, road: MapPoint): Int = 0

/**
 * Ищет дорогу к крупнейшей дорожной сети для ипподрома
 * (`map_road_to_largest_network_hippodrome`) — **заглушка**.
 *
 * Точный перенос: `map/road_access.c:213` то же, что [mapRoadToLargestNetwork],
 * но для ипподрома (позиционные тайлы); координаты пишет в C-выходные параметры
 * `int *x_road, *y_road` (→ [road], D2) и возвращает grid offset дороги, иначе
 * −1 (`int map_road_to_largest_network_hippodrome(int x, int y, int *x_road,
 * int *y_road)` из `map/road_access.h:18`; вызывается из
 * [com.bsl90.exp.julius.building.buildingMaintenanceCheckRomeAccess] в ветке
 * `BUILDING_HIPPODROME`).
 *
 * Заглушка: реализация `map/road_access.c` ещё не перенесена; возвращается 0 —
 * «дорога не найдена» (D10). Расхождение то же, что у [mapRoadToLargestNetwork]:
 * ветка «дорога найдена» формально проходит с нулевыми координатами и нулевыми
 * полями доступа. Последствие: поля дорожного доступа ипподрома заполняются
 * нулями.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param road Точка для записи координат дороги (C-выходные `*x_road, *y_road`;
 *   пока не пишется)
 * @return Grid offset дороги или −1 (пока 0)
 */
fun mapRoadToLargestNetworkHippodrome(x: Int, y: Int, road: MapPoint): Int = 0