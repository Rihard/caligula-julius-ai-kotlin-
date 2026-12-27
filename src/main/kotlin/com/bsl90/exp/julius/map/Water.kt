package com.bsl90.exp.julius.map

/**
 * Вода на карте — порт `map/water.c` (+ `map/water.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции воды, используемые
 * портируемым кодом.
 */

/**
 * Результат определения ориентации у воды (`map_water_determine_orientation_size2`
 * / `map_water_determine_orientation_size3`).
 *
 * В C функции возвращают `int` (удалось ли определить), а ориентации пишут
 * через выходные параметры `int *orientation_absolute` и
 * `int *orientation_relative`; здесь все три выхода объединены в data class.
 *
 * @property failed Удалось ли определить (0 — не удалось, 1 — удалось)
 * @property orientationAbsolute Абсолютная ориентация у воды
 * @property orientationRelative Относительная ориентация у воды
 */
data class WaterOrientationResult(
    val failed: Int,
    val orientationAbsolute: Int,
    val orientationRelative: Int,
)

/**
 * Добавляет здание у воды (`map_water_add_building`) — **заглушка**.
 *
 * Точный перенос: `map/water.c` добавляет здание с идентификатором
 * [buildingId] в клетке `(x, y)` размером [size] с изображением [imageId]
 * (`void map_water_add_building(int building_id, int x, int y, int size,
 * int image_id)` из `map/water.h:7`; вызывается из
 * [com.bsl90.exp.julius.building.addToMap] в ветках верфи/причала/дока).
 *
 * Заглушка: реализация `map/water.c` ещё не перенесена. Последствие:
 * здания у воды не добавляются до переноса `map/water.c`.
 *
 * @param buildingId Идентификатор здания
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер здания в клетках
 * @param imageId Идентификатор изображения
 */
fun mapWaterAddBuilding(buildingId: Int, x: Int, y: Int, size: Int, imageId: Int) {
    // Заглушка: map/water.c добавляет здание у воды.
}

/**
 * Определяет ориентацию у воды для здания 2×2 (`map_water_determine_orientation_size2`) — **заглушка**.
 *
 * Точный перенос: `map/water.c` определяет абсолютную и относительную
 * ориентацию у воды для здания 2×2 в точке `(x, y)` с корректировкой
 * `(adjust_xy != 0)` (`int map_water_determine_orientation_size2(int x, int y,
 * int adjust_xy, int *orientation_absolute, int *orientation_relative)` из
 * `map/water.h:9–10`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionPlaceBuilding] в ветках
 * верфи/причала).
 *
 * Заглушка: реализация `map/water.c` ещё не перенесена. Последствие:
 * верфь/причал всегда получают ориентацию 0 до переноса `map/water.c`.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param adjustXY Корректировать ли `x`/`y` (0/1)
 * @return Результат определения ориентации (пока `WaterOrientationResult(0, 0, 0)`)
 */
fun mapWaterDetermineOrientationSize2(x: Int, y: Int, adjustXY: Int): WaterOrientationResult =
    WaterOrientationResult(0, 0, 0)

/**
 * Определяет ориентацию у воды для здания 3×3 (`map_water_determine_orientation_size3`) — **заглушка**.
 *
 * Точный перенос: `map/water.c` определяет абсолютную и относительную
 * ориентацию у воды для здания 3×3 в точке `(x, y)` с корректировкой
 * `(adjust_xy != 0)` (`int map_water_determine_orientation_size3(int x, int y,
 * int adjust_xy, int *orientation_absolute, int *orientation_relative)` из
 * `map/water.h:12–13`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionPlaceBuilding] в ветке
 * дока).
 *
 * Заглушка: реализация `map/water.c` ещё не перенесена. Последствие:
 * док всегда получает ориентацию 0 до переноса `map/water.c`.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param adjustXY Корректировать ли `x`/`y` (0/1)
 * @return Результат определения ориентации (пока `WaterOrientationResult(0, 0, 0)`)
 */
fun mapWaterDetermineOrientationSize3(x: Int, y: Int, adjustXY: Int): WaterOrientationResult =
    WaterOrientationResult(0, 0, 0)

/**
 * Ищет клетку для появления рыбацкого судна
 * (`map_water_can_spawn_fishing_boat`) — **заглушка**.
 *
 * Точный перенос: `map/water.c:296` проходит по соседним тайлам
 * (`map_grid_adjacent_offsets(size)`), ищет `TERRAIN_WATER` без `TERRAIN_BUILDING`
 * с `num_surrounding_water_tiles >= 8` и записывает точку через
 * `map_point_store_result`
 * (`int map_water_can_spawn_fishing_boat(int x, int y, int size, map_point
 * *tile)` из `map/water.h:21`; вызывается из
 * [com.bsl90.exp.julius.building.spawnFigureShipyard]).
 *
 * Заглушка: реализация `map/water.c` ещё не перенесена; возвращается 0 — клетка
 * не найдена. Последствие: рыбацкое судно верфи не порождается до переноса
 * `map/water.c`. Параметр [tile] — C-указатель `map_point *`, мутабельный
 * [MapPoint] (прецедент
 * [com.bsl90.exp.julius.building.buildingDockGetFreeDestination]).
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param size Размер здания в клетках
 * @param tile Клетка для появления судна (C-указатель `map_point *`; пока не пишется)
 * @return 1, если клетка найдена (пока 0)
 */
fun mapWaterCanSpawnFishingBoat(x: Int, y: Int, size: Int, tile: MapPoint): Int = 0