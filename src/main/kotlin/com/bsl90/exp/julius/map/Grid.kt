package com.bsl90.exp.julius.map

/**
 * Сетка карты — порт `map/grid.h` (+ `map/grid.c`).
 *
 * Нормализация области ([mapGridStartEndToArea]) перенесена реально из
 * `map/grid.c` (чистая min/max-арифметика без внешних зависимостей);
 * смещения направления ([mapGridDirectionDelta]) — тоже чистая арифметика
 * по `static const`-таблице, перенесена реально из `map/grid.c`;
 * дельта смещений ([mapGridDelta]) — чистая арифметика, перенесена реально
 * из `map/grid.c`;
 * остальной модуль — **заглушка**: реализованы только функции, используемые
 * портируемым кодом, полный набор будет добавлен по мере переноса модулей.
 */

/**
 * Размер стороны сетки карты (`GRID_SIZE` из `map/grid.h:9`) — **заглушка**.
 *
 * В C это член анонимного enum; значение 162. Реальная реализация —
 * `map/grid.c` (ещё не перенесён).
 */
const val GRID_SIZE = 162

/**
 * Результат нормализации области (`map_grid_start_end_to_area`) — 4 выходных
 * параметра C-функции (`int *x_min, *y_min, *x_max, *y_max`) как data class.
 *
 * @property xMin Граница X области (включительно)
 * @property yMin Граница Y области (включительно)
 * @property xMax Граница X области (включительно)
 * @property yMax Граница Y области (включительно)
 */
data class GridAreaResult(val xMin: Int, val yMin: Int, val xMax: Int, val yMax: Int)

/**
 * Область вокруг точки с учётом размера и радиуса (`map_grid_get_area`).
 *
 * Точный перенос чистой арифметики `map/grid.c:140–148`:
 * `x_min = x − radius`, `y_min = y − radius`,
 * `x_max = x + size + radius − 1`, `y_max = y + size + radius − 1`.
 * 4 выходных параметра C (`x_min`, `y_min`, `x_max`, `y_max`) →
 * [GridAreaResult].
 *
 * Расхождение: C в конце вызывает `map_grid_bound_area` (обрезка по
 * `map_data.width`/`map_data.height`); `map_data` ещё не перенесён, поэтому
 * обрезка не выполняется — то же расхождение, что зафиксировано в
 * [mapGridStartEndToArea].
 *
 * @param x Координата X
 * @param y Координата Y
 * @param size Размер здания
 * @param radius Радиус области
 * @return Область вокруг точки
 */
fun mapGridGetArea(x: Int, y: Int, size: Int, radius: Int): GridAreaResult {
    val xMin = x - radius
    val yMin = y - radius
    val xMax = x + size + radius - 1
    val yMax = y + size + radius - 1
    return GridAreaResult(xMin, yMin, xMax, yMax)
}

/**
 * Нормализует координаты начала и конца в область (`map_grid_start_end_to_area`).
 *
 * Точный перенос min/max-части `map/grid.c:150–165`: если начало меньше конца —
 * порядок сохраняется, иначе границы меняются местами. 4 выходных параметра C
 * (`x_min`, `y_min`, `x_max`, `y_max`) → [GridAreaResult].
 *
 * Расхождение: C в конце вызывает `map_grid_bound_area` (обрезка по
 * `map_data.width`/`map_data.height`); `map_data` ещё не перенесён, поэтому
 * обрезка не выполняется — записано здесь как единственное расхождение.
 *
 * @param xStart Координата X начала
 * @param yStart Координата Y начала
 * @param xEnd Координата X конца
 * @param yEnd Координата Y конца
 * @return Нормализованная область
 */
fun mapGridStartEndToArea(xStart: Int, yStart: Int, xEnd: Int, yEnd: Int): GridAreaResult {
    var xMin: Int
    var xMax: Int
    if (xStart < xEnd) {
        xMin = xStart
        xMax = xEnd
    } else {
        xMin = xEnd
        xMax = xStart
    }
    var yMin: Int
    var yMax: Int
    if (yStart < yEnd) {
        yMin = yStart
        yMax = yEnd
    } else {
        yMin = yEnd
        yMax = yStart
    }
    return GridAreaResult(xMin, yMin, xMax, yMax)
}

/**
 * Возвращает смещение клетки по координатам.
 *
 * Точный перенос `map_grid_offset`.
 *
 * @param x Координата X
 * @param y Координата Y
 * @return Смещение клетки
 */
fun mapGridOffset(x: Int, y: Int): Int = 0

/**
 * Координата X по смещению сетки (`map_grid_offset_to_x`) — **заглушка**.
 *
 * Точный перенос: `map/grid.c:57–60` возвращает
 * `(grid_offset - map_data.start_offset) % GRID_SIZE`.
 *
 * Заглушка: зависит от `map_data.start_offset` (глобалл `map/data.h`,
 * инициализируется `map_grid_init`; модуль `map/data.c` не перенесён).
 * Возврат 0 согласован с заглушкой [mapGridOffset] («весь мир нулевых
 * смещений»). Путь вызова при заглушках недостижим:
 * `placeRoutedBuilding` (`building/ConstructionRouted.kt`) вызывает её
 * только при `newDist > 0`, а [mapRoutingDistance] → 0.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @return Координата X (пока 0)
 */
fun mapGridOffsetToX(gridOffset: Int): Int = 0

/**
 * Координата Y по смещению сетки (`map_grid_offset_to_y`) — **заглушка**.
 *
 * Точный перенос: `map/grid.c:62–65` возвращает
 * `(grid_offset - map_data.start_offset) / GRID_SIZE`.
 *
 * Заглушка: зависит от `map_data.start_offset` (глобалл `map/data.h`,
 * инициализируется `map_grid_init`; модуль `map/data.c` не перенесён).
 * Возврат 0 согласован с заглушкой [mapGridOffset] («весь мир нулевых
 * смещений»). Путь вызова при заглушках недостижим:
 * `placeRoutedBuilding` (`building/ConstructionRouted.kt`) вызывает её
 * только при `newDist > 0`, а [mapRoutingDistance] → 0.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @return Координата Y (пока 0)
 */
fun mapGridOffsetToY(gridOffset: Int): Int = 0

/**
 * Дельта смещения сетки по координатам (`map_grid_delta`).
 *
 * Точный перенос чистой арифметики `map/grid.c:67–70`:
 * `y * GRID_SIZE + x`.
 *
 * @param x Смещение X
 * @param y Смещение Y
 * @return Дельта смещения сетки
 */
fun mapGridDelta(x: Int, y: Int): Int = y * GRID_SIZE + x

/**
 * Прибавляет дельту к смещению сетки с проверкой границ (`map_grid_add_delta`).
 *
 * Точный перенос чистой арифметики `map/grid.c:72–81`:
 * `raw_x = grid_offset % GRID_SIZE`, `raw_y = grid_offset / GRID_SIZE`;
 * если `raw_x + x` или `raw_y + y` выходит за `[0, GRID_SIZE)` → -1, иначе
 * `grid_offset + mapGridDelta(x, y)`.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @param x Дельта X
 * @param y Дельта Y
 * @return Новое смещение или -1 при выходе за границы сетки
 */
fun mapGridAddDelta(gridOffset: Int, x: Int, y: Int): Int {
    val rawX = gridOffset % GRID_SIZE
    val rawY = gridOffset / GRID_SIZE
    if (rawX + x < 0 || rawX + x >= GRID_SIZE ||
        rawY + y < 0 || rawY + y >= GRID_SIZE
    ) {
        return -1
    }
    return gridOffset + mapGridDelta(x, y)
}

/**
 * Смещения сетки по 8 направлениям (`DIRECTION_DELTA` из `map/grid.c:11–13`).
 *
 * C-таблица в форме `OFFSET(x, y) = x + GRID_SIZE·y`:
 * `{-OFFSET(0,1), OFFSET(1,-1), 1, OFFSET(1,1), OFFSET(0,1), OFFSET(-1,1),
 * -1, -OFFSET(1,1)}` → `[-162, -161, 1, 163, 162, 161, -1, -163]`.
 */
private val DIRECTION_DELTA = intArrayOf(-162, -161, 1, 163, 162, 161, -1, -163)

/**
 * Смещение сетки по направлению (`map_grid_direction_delta`).
 *
 * Точный перенос `map/grid.c:83–90`: для `direction` в диапазоне 0..7
 * возвращает смещение из таблицы [DIRECTION_DELTA], иначе 0.
 *
 * @param direction Направление (индекс 0..7)
 * @return Смещение сетки по направлению (0 при `direction` вне 0..7)
 */
fun mapGridDirectionDelta(direction: Int): Int {
    if (direction >= 0 && direction < 8) {
        return DIRECTION_DELTA[direction]
    } else {
        return 0
    }
}

/**
 * Размер карты (`map_grid_size`) — 2 выходных параметра C-функции
 * (`int *width, *height`) как data class; прецедент — [GridAreaResult].
 *
 * @property width Ширина карты
 * @property height Высота карты
 */
data class GridSizeResult(val width: Int, val height: Int)

/**
 * Размер карты в клетках (`map_grid_size`) — **заглушка**.
 *
 * Точный перенос: `map/grid.c:92–96` записывает `map_data.width` в `*width`
 * и `map_data.height` в `*height`.
 *
 * Заглушка: читает `map_data.width/height` (глобалл `map/data.h`, модуль
 * `map/data.c` не перенесён); возвращает `GridSizeResult(0, 0)` — то, что C
 * вернул бы при нетронутых (нулевых) `map_data.width/height`. Последствие:
 * обход карты в `buildingHouseCheckForCorruption`
 * (`building/House.kt`) не выполняется — повреждённый дом сразу уходит в
 * `RUBBLE`.
 *
 * @return Размер карты (пока 0×0)
 */
fun mapGridSize(): GridSizeResult = GridSizeResult(0, 0)

/**
 * Ширина карты в клетках (`map_grid_width`) — **заглушка**.
 *
 * Точный перенос: `map/grid.c:98–101` возвращает `map_data.width`.
 *
 * Заглушка: читает `map_data.width` (глобалл `map/data.h`, модуль
 * `map/data.c` не перенесён); возвращает 0 — то, что C вернул бы при
 * нетронутых (нулевых) `map_data.width` (прецедент — [mapGridSize]).
 * Последствие: `checkCameraBoundaries` модуля вида (`city/View.kt`)
 * считает границы для карты 0×0.
 *
 * @return Ширина карты (пока 0)
 */
fun mapGridWidth(): Int = 0

/**
 * Высота карты в клетках (`map_grid_height`) — **заглушка**.
 *
 * Точный перенос: `map/grid.c:103–106` возвращает `map_data.height`.
 *
 * Заглушка: читает `map_data.height` (глобалл `map/data.h`, модуль
 * `map/data.c` не перенесён); возвращает 0 — то, что C вернул бы при
 * нетронутых (нулевых) `map_data.height` (прецедент — [mapGridSize]).
 * Последствие: `checkCameraBoundaries` модуля вида (`city/View.kt`)
 * считает границы для карты 0×0.
 *
 * @return Высота карты (пока 0)
 */
fun mapGridHeight(): Int = 0

/**
 * Проверяет доступ по дороге.
 *
 * Точный перенос `map_has_road_access` из `map/road_access.h`.
 *
 * @param x Координата X
 * @param y Координата Y
 * @param size Размер здания
 * @param road Точка назначения: при успехе записывается клетка дороги
 * @return `1`, если доступ есть, иначе `0`
 */
fun mapGridHasRoadAccess(x: Int, y: Int, size: Int, road: MapPoint): Boolean = false