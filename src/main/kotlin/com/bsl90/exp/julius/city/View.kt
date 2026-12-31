package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.core.Buffer
import com.bsl90.exp.julius.core.DirectionType
import com.bsl90.exp.julius.graphics.TOP_MENU_HEIGHT
import com.bsl90.exp.julius.map.GRID_SIZE
import com.bsl90.exp.julius.map.mapGridAddDelta
import com.bsl90.exp.julius.map.mapGridDelta
import com.bsl90.exp.julius.map.mapGridHeight
import com.bsl90.exp.julius.map.mapGridWidth
import com.bsl90.exp.julius.map.mapImageAt
import com.bsl90.exp.julius.widget.widgetMinimapInvalidate

/**
 * Вид города — порт `city/view.c` (+ `city/view.h`).
 *
 * Один C-модуль — один Kotlin-файл: камера (позиция тайла + пиксельный
 * оффсет), ориентация (4 поворота с таблицей `view → grid_offset`),
 * viewport с учётом сайдбара, перевод пикселей в тайлы, переходы камеры
 * и обходы тайлов.
 *
 * C-потребители (`city_view_*`): 55 файлов — `widget/` (8), `window/` (11),
 * `graphics/screen.c`, `graphics/screenshot.c`, `input/scroll.c`, `game/` (6),
 * `map/` (8), `figuretype/` (3), `city/warning.c`,
 * `building/construction_building.c`, `building/construction.c`,
 * `building/maintenance.c` — не перенесены. Kotlin-потребители:
 * `building/ConstructionBuilding.kt`, `building/Construction.kt`
 * (`cityViewOrientation`), `building/Maintenance.kt` (`cityViewGoToGridOffset`).
 */

// ---------------------------------------------------------------------------
// Константы
// ---------------------------------------------------------------------------

/**
 * Максимум X вида (`VIEW_X_MAX` из `view.h:7`) — C-пометка «TODO get rid of
 * these».
 */
const val VIEW_X_MAX = 165

/**
 * Максимум Y вида (`VIEW_Y_MAX` из `view.h:8`) — C-пометка «TODO get rid of
 * these».
 */
const val VIEW_Y_MAX = 325

/**
 * Ширина тайла в пикселях (`TILE_WIDTH_PIXELS` из `view.c:9`).
 */
const val TILE_WIDTH_PIXELS = 60

/**
 * Высота тайла в пикселях (`TILE_HEIGHT_PIXELS` из `view.c:10`).
 */
const val TILE_HEIGHT_PIXELS = 30

/**
 * Половина ширины тайла в пикселях (`HALF_TILE_WIDTH_PIXELS` из `view.c:11`).
 */
const val HALF_TILE_WIDTH_PIXELS = 30

/**
 * Половина высоты тайла в пикселях (`HALF_TILE_HEIGHT_PIXELS` из `view.c:12`).
 */
const val HALF_TILE_HEIGHT_PIXELS = 15

// ---------------------------------------------------------------------------
// Типы (view.h:10–15)
// ---------------------------------------------------------------------------

/**
 * Тайл вида — порт typedef `view_tile` (`view.h:10–13`: один анонимный
 * struct, два typedef — [ViewTile] и [PixelOffset]).
 *
 * @property x Координата X тайла
 * @property y Координата Y тайла
 */
data class ViewTile(var x: Int = 0, var y: Int = 0)

/**
 * Пиксельный оффсет внутри тайла — порт typedef `pixel_offset`
 * (`view.h:10–13`).
 *
 * @property x Пиксельный оффсет X
 * @property y Пиксельный оффсет Y
 */
data class PixelOffset(var x: Int = 0, var y: Int = 0)

/**
 * Результат `city_view_get_camera` (`view.c:175–179`) — выходные параметры
 * C (`int *x, *y`) как data class (прецедент — `GridSizeResult`).
 *
 * @property x Координата X тайла камеры
 * @property y Координата Y тайла камеры
 */
data class CityViewGetCameraResult(val x: Int, val y: Int)

/**
 * Результат `city_view_get_pixel_offset` (`view.c:181–185`) — выходные
 * параметры C (`int *x, *y`) как data class.
 *
 * @property x Пиксельный оффсет X
 * @property y Пиксельный оффсет Y
 */
data class CityViewGetPixelOffsetResult(val x: Int, val y: Int)

/**
 * Результат `city_view_get_camera_in_pixels` (`view.c:187–191`) — выходные
 * параметры C (`int *x, *y`) как data class.
 *
 * @property x Координата X камеры в пикселях
 * @property y Координата Y камеры в пикселях
 */
data class CityViewGetCameraInPixelsResult(val x: Int, val y: Int)

/**
 * Результат `city_view_get_camera_absolute` (`view.c:216–227`) — выходные
 * параметры C (`int *x_abs, *y_abs`) как data class.
 *
 * @property xAbs Абсолютная координата X камеры
 * @property yAbs Абсолютная координата Y камеры
 */
data class CityViewGetCameraAbsoluteResult(val xAbs: Int, val yAbs: Int)

/**
 * Результат `city_view_get_selected_tile_pixels` (`view.c:281–285`) —
 * выходные параметры C (`int *x_pixels, *y_pixels`) как data class.
 *
 * @property xPixels Пиксельный X выбранного тайла
 * @property yPixels Пиксельный Y выбранного тайла
 */
data class CityViewGetSelectedTilePixelsResult(val xPixels: Int, val yPixels: Int)

/**
 * Результат `city_view_get_viewport` (`view.c:428–434`) — 4 выходных
 * параметра C (`int *x, *y, *width, *height`) как data class.
 *
 * @property x X viewport в пикселях
 * @property y Y viewport в пикселях
 * @property width Ширина viewport в пикселях
 * @property height Высота viewport в пикселях
 */
data class CityViewGetViewportResult(val x: Int, val y: Int, val width: Int, val height: Int)

/**
 * Результат `city_view_get_viewport_size_tiles` (`view.c:436–440`) —
 * выходные параметры C (`int *width, *height`) как data class.
 *
 * @property width Ширина viewport в тайлах
 * @property height Высота viewport в тайлах
 */
data class CityViewGetViewportSizeTilesResult(val width: Int, val height: Int)

/**
 * Результат `city_view_grid_offset_to_xy_view` (`view.c:267–279`) — выходные
 * параметры C (`int *x_view, *y_view`) как data class.
 *
 * @property xView Координата X в системе вида
 * @property yView Координата Y в системе вида
 */
data class CityViewGridOffsetToXYViewResult(val xView: Int, val yView: Int)

/**
 * Результат `city_view_pixels_to_view_tile` (`view.c:287–323`) — C-возврат
 * (признак попадания) + выходной параметр `view_tile *tile` как data class
 * (прецедент — `CanPlaceOnTerrainResult`).
 *
 * @property hit Признак попадания: 1 — пиксель внутри viewport, 0 — вне
 * @property tile Тайл вида (валиден при `hit == 1`)
 */
data class CityViewPixelsToViewTileResult(val hit: Int, val tile: ViewTile)

// ---------------------------------------------------------------------------
// Статическое состояние (static struct data, view.c:17–38)
// ---------------------------------------------------------------------------

/**
 * Статическое состояние модуля — порт static-struct `data` (`view.c:17–38`):
 * размеры экрана, флаг свёрнутого сайдбара, ориентация, камера, viewport и
 * выбранный тайл.
 *
 * C-`static` → `private object`: доступ к состоянию только через API модуля.
 * Вложенные anonymous-структуры C (`camera`, `viewport`, `selected_tile`) —
 * вложенные классы (прецедент — `MessageData.PopulationShown`).
 */
private object ViewModuleData {
    /**
     * Ширина экрана в пикселях (`view.c:18`).
     */
    var screenWidth: Int = 0

    /**
     * Высота экрана в пикселях (`view.c:19`).
     */
    var screenHeight: Int = 0

    /**
     * Флаг свёрнутого сайдбара (`view.c:20`): 0 — развёрнут, 1 — свёрнут.
     */
    var sidebarCollapsed: Int = 0

    /**
     * Ориентация вида (`view.c:21`) — `Int`, не `DirectionType` (D5): C
     * оперирует числом (`orientation += 2`, `> 6 → DIR_0_TOP`, индекс
     * `orientation / 2` в массивах направлений). Значения совпадают с
     * [DirectionType]: `DIR_0_TOP` (0), `DIR_2_RIGHT` (2), `DIR_4_BOTTOM` (4),
     * `DIR_6_LEFT` (6).
     */
    var orientation: Int = 0

    /**
     * Камера (`view.c:22–25`) — порт вложенной struct `camera`.
     */
    class Camera {
        /** Тайл камеры (`view.c:23`). */
        val tile: ViewTile = ViewTile()

        /** Пиксельный оффсет камеры (`view.c:24`). */
        val pixel: PixelOffset = PixelOffset()
    }

    /**
     * Камера (`view.c:22–25`).
     */
    val camera: Camera = Camera()

    /**
     * Viewport (`view.c:26–33`) — порт вложенной struct `viewport`.
     */
    class Viewport {
        /** X viewport в пикселях (`view.c:27`). */
        var x: Int = 0

        /** Y viewport в пикселях (`view.c:28`). */
        var y: Int = 0

        /** Ширина viewport в пикселях (`view.c:29`). */
        var widthPixels: Int = 0

        /** Высота viewport в пикселях (`view.c:30`). */
        var heightPixels: Int = 0

        /** Ширина viewport в тайлах (`view.c:31`). */
        var widthTiles: Int = 0

        /** Высота viewport в тайлах (`view.c:32`). */
        var heightTiles: Int = 0
    }

    /**
     * Viewport (`view.c:26–33`).
     */
    val viewport: Viewport = Viewport()

    /**
     * Выбранный тайл (`view.c:34–37`) — порт вложенной struct
     * `selected_tile`.
     */
    class SelectedTile {
        /** Пиксельный X выбранного тайла (`view.c:35`). */
        var xPixels: Int = 0

        /** Пиксельный Y выбранного тайла (`view.c:36`). */
        var yPixels: Int = 0
    }

    /**
     * Выбранный тайл (`view.c:34–37`).
     */
    val selectedTile: SelectedTile = SelectedTile()
}

/**
 * Таблица соответствия «координаты вида → смещение сетки»
 * (`view_to_grid_offset_lookup`, `view.c:40`) — C-`static int
 * [VIEW_X_MAX][VIEW_Y_MAX]`: нулевая инициализация = C-статическая память;
 * -1 появляется только после [resetLookup]. Пересчитывается
 * [calculateLookup] при смене ориентации.
 */
private val viewToGridOffsetLookup = Array(VIEW_X_MAX) { IntArray(VIEW_Y_MAX) }

/**
 * Направление X по индексу ориентации (`X_DIRECTION_FOR_ORIENTATION`,
 * `view.c:14`) — C-`static const int` таблица, индекс `orientation / 2`.
 */
private val X_DIRECTION_FOR_ORIENTATION = intArrayOf(1, 1, -1, -1)

/**
 * Направление Y по индексу ориентации (`Y_DIRECTION_FOR_ORIENTATION`,
 * `view.c:15`) — C-`static const int` таблица, индекс `orientation / 2`.
 */
private val Y_DIRECTION_FOR_ORIENTATION = intArrayOf(1, -1, -1, 1)

// ---------------------------------------------------------------------------
// Функции (порядок view.c:42–738)
// ---------------------------------------------------------------------------

/**
 * Зажимает камеру в границах вида (`check_camera_boundaries`, `view.c:42–63`).
 *
 * Границы: `x_min = (VIEW_X_MAX - mapGridWidth()) / 2`,
 * `y_min = (VIEW_Y_MAX - 2 * mapGridHeight()) / 2`. C-особенности, сохранённые
 * дословно:
 * - нижняя граница Y — условие `< y_min - 2`, присваивание `y_min - 1`
 *   (асимметрия, `view.c:54–57`);
 * - верхняя граница Y — `& ~1` в условии, но без маски в присваивании
 *   (`view.c:58–61`);
 * - финальная маскировка `y &= ~1` (`view.c:62`).
 *
 * Последствие заглушек зависимостей: `mapGridWidth()`/`mapGridHeight()` = 0 →
 * границы считаются для карты 0×0 (`x_min = 82`, `y_min = 162`).
 */
private fun checkCameraBoundaries() {
    val xMin = (VIEW_X_MAX - mapGridWidth()) / 2
    val yMin = (VIEW_Y_MAX - 2 * mapGridHeight()) / 2
    if (ViewModuleData.camera.tile.x < xMin - 1) {
        ViewModuleData.camera.tile.x = xMin - 1
        ViewModuleData.camera.pixel.x = 0
    }
    if (ViewModuleData.camera.tile.x >= VIEW_X_MAX - xMin - ViewModuleData.viewport.widthTiles) {
        ViewModuleData.camera.tile.x = VIEW_X_MAX - xMin - ViewModuleData.viewport.widthTiles
        ViewModuleData.camera.pixel.x = 0
    }
    if (ViewModuleData.camera.tile.y < yMin - 2) {
        ViewModuleData.camera.tile.y = yMin - 1
        ViewModuleData.camera.pixel.y = 0
    }
    if (ViewModuleData.camera.tile.y >= ((VIEW_Y_MAX - yMin - ViewModuleData.viewport.heightTiles) and 1.inv())) {
        ViewModuleData.camera.tile.y = VIEW_Y_MAX - yMin - ViewModuleData.viewport.heightTiles
        ViewModuleData.camera.pixel.y = 0
    }
    ViewModuleData.camera.tile.y = ViewModuleData.camera.tile.y and 1.inv()
}

/**
 * Сбрасывает все ячейки таблицы [viewToGridOffsetLookup] в -1
 * (`reset_lookup`, `view.c:65–72`).
 */
private fun resetLookup() {
    for (y in 0 until VIEW_Y_MAX) {
        for (x in 0 until VIEW_X_MAX) {
            viewToGridOffsetLookup[x][y] = -1
        }
    }
}

/**
 * Пересчитывает таблицу [viewToGridOffsetLookup] по текущей ориентации
 * (`calculate_lookup`, `view.c:74–135`).
 *
 * Вызывает [resetLookup], выбирает стартовые точки и шаги x/y по
 * [ViewModuleData.orientation], затем для каждой клетки сетки
 * `GRID_SIZE × GRID_SIZE`: `mapImageAt(grid_offset) < 6` → -1, иначе
 * grid_offset; запись в `viewToGridOffsetLookup[x_view / 2][y_view]`.
 *
 * C-особенность, сохранённая дословно: в ветке `DIR_6_LEFT`
 * `x_view_start = VIEW_Y_MAX` — Y-константа в X-старте (`view.c:110`).
 *
 * Последствие заглушки: `mapImageAt` = 0 → все клетки невалидны (`0 < 6`) —
 * таблица полностью из -1 до переноса `map/image.c`.
 */
private fun calculateLookup() {
    resetLookup()
    var yViewStart: Int
    var yViewSkip: Int
    var yViewStep: Int
    var xViewStart: Int
    var xViewSkip: Int
    var xViewStep: Int
    when (ViewModuleData.orientation) {
        DirectionType.DIR_2_RIGHT.value -> {
            xViewStart = 3
            xViewSkip = 1
            xViewStep = 1
            yViewStart = VIEW_X_MAX - 3
            yViewSkip = 1
            yViewStep = -1
        }
        DirectionType.DIR_4_BOTTOM.value -> {
            xViewStart = VIEW_X_MAX - 1
            xViewSkip = 1
            xViewStep = -1
            yViewStart = VIEW_Y_MAX - 2
            yViewSkip = -1
            yViewStep = -1
        }
        DirectionType.DIR_6_LEFT.value -> {
            // C-особенность: Y-константа в X-старте (view.c:110)
            xViewStart = VIEW_Y_MAX
            xViewSkip = -1
            xViewStep = -1
            yViewStart = VIEW_X_MAX - 3
            yViewSkip = -1
            yViewStep = 1
        }
        // default: совпадает с DIR_0_TOP (view.c:84–85)
        else -> {
            xViewStart = VIEW_X_MAX - 1
            xViewSkip = -1
            xViewStep = 1
            yViewStart = 1
            yViewSkip = 1
            yViewStep = 1
        }
    }

    for (y in 0 until GRID_SIZE) {
        var xView = xViewStart
        var yView = yViewStart
        for (x in 0 until GRID_SIZE) {
            val gridOffset = x + GRID_SIZE * y
            if (mapImageAt(gridOffset) < 6) {
                viewToGridOffsetLookup[xView / 2][yView] = -1
            } else {
                viewToGridOffsetLookup[xView / 2][yView] = gridOffset
            }
            xView += xViewStep
            yView += yViewStep
        }
        xViewStart += xViewSkip
        yViewStart += yViewSkip
    }
}

/**
 * Нормализует пиксельный оффсет камеры переносом в [ViewModuleData.camera.tile]
 * (`adjust_camera_position_for_pixels`, `view.c:137–155`).
 *
 * 4 цикла: `pixel.x < 0` → `tile.x--`, `pixel.x += TILE_WIDTH_PIXELS`;
 * `pixel.y < 0` → `tile.y -= 2`, `pixel.y += TILE_HEIGHT_PIXELS`; и симметрично
 * для `>=` (шаг тайла по Y — 2, как в C).
 */
private fun adjustCameraPositionForPixels() {
    while (ViewModuleData.camera.pixel.x < 0) {
        ViewModuleData.camera.tile.x--
        ViewModuleData.camera.pixel.x += TILE_WIDTH_PIXELS
    }
    while (ViewModuleData.camera.pixel.y < 0) {
        ViewModuleData.camera.tile.y -= 2
        ViewModuleData.camera.pixel.y += TILE_HEIGHT_PIXELS
    }
    while (ViewModuleData.camera.pixel.x >= TILE_WIDTH_PIXELS) {
        ViewModuleData.camera.tile.x++
        ViewModuleData.camera.pixel.x -= TILE_WIDTH_PIXELS
    }
    while (ViewModuleData.camera.pixel.y >= TILE_HEIGHT_PIXELS) {
        ViewModuleData.camera.tile.y += 2
        ViewModuleData.camera.pixel.y -= TILE_HEIGHT_PIXELS
    }
}

/**
 * Инициализирует вид города (`city_view_init`, `view.c:157–162`):
 * [calculateLookup], [checkCameraBoundaries], `widgetMinimapInvalidate`.
 *
 * Последствие заглушки: `widgetMinimapInvalidate` — no-op, миникарта не
 * инвалидируется до переноса `widget/minimap.c`.
 */
fun cityViewInit() {
    calculateLookup()
    checkCameraBoundaries()
    widgetMinimapInvalidate()
}

/**
 * Возвращает текущее направление вида города (`city_view_orientation`,
 * `view.c:164–167`).
 *
 * @return Направление вида: `DIR_0_TOP` (0), `DIR_2_RIGHT` (2),
 *   `DIR_4_BOTTOM` (4) или `DIR_6_LEFT` (6) — значения [DirectionType]
 */
fun cityViewOrientation(): Int = ViewModuleData.orientation

/**
 * Сбрасывает ориентацию вида в `DIR_0_TOP` (`city_view_reset_orientation`,
 * `view.c:169–173`): `orientation = 0` + [calculateLookup].
 */
fun cityViewResetOrientation() {
    ViewModuleData.orientation = 0
    calculateLookup()
}

/**
 * Возвращает тайл камеры (`city_view_get_camera`, `view.c:175–179`) —
 * выходные параметры C (`int *x, *y`) → [CityViewGetCameraResult].
 *
 * @return Координаты тайла камеры
 */
fun cityViewGetCamera(): CityViewGetCameraResult =
    CityViewGetCameraResult(ViewModuleData.camera.tile.x, ViewModuleData.camera.tile.y)

/**
 * Возвращает пиксельный оффсет камеры (`city_view_get_pixel_offset`,
 * `view.c:181–185`) — выходные параметры C (`int *x, *y`) →
 * [CityViewGetPixelOffsetResult].
 *
 * @return Пиксельный оффсет камеры
 */
fun cityViewGetPixelOffset(): CityViewGetPixelOffsetResult =
    CityViewGetPixelOffsetResult(ViewModuleData.camera.pixel.x, ViewModuleData.camera.pixel.y)

/**
 * Возвращает камеру в пикселях (`city_view_get_camera_in_pixels`,
 * `view.c:187–191`) — выходные параметры C (`int *x, *y`) →
 * [CityViewGetCameraInPixelsResult].
 *
 * C-особенность, сохранённая дословно: асимметрия x/y — `x` через
 * `TILE_WIDTH_PIXELS`, `y` через `HALF_TILE_HEIGHT_PIXELS` (`view.c:189–190`).
 *
 * @return Координаты камеры в пикселях
 */
fun cityViewGetCameraInPixels(): CityViewGetCameraInPixelsResult =
    CityViewGetCameraInPixelsResult(
        ViewModuleData.camera.tile.x * TILE_WIDTH_PIXELS + ViewModuleData.camera.pixel.x,
        ViewModuleData.camera.tile.y * HALF_TILE_HEIGHT_PIXELS + ViewModuleData.camera.pixel.y,
    )

/**
 * Поворачивает координаты вида под заданную ориентацию
 * (`adjust_for_orientation`, `view.c:193–214`) — C-выходные `*x_out`, `*y_out`
 * → [Pair].
 *
 * 4 ветки: `DIR_0_TOP` — без изменений; `DIR_2_RIGHT` — `(y / 2,
 * (VIEW_X_MAX - x) * 2)`; `DIR_4_BOTTOM` — `(VIEW_X_MAX - x, VIEW_Y_MAX - y)`;
 * `DIR_6_LEFT` — `((VIEW_Y_MAX - y) / 2, x * 2)`. C-`default` совпадает с
 * `DIR_0_TOP`.
 *
 * @param x Координата X вида
 * @param y Координата Y вида
 * @param orientation Ориентация
 * @return Повёрнутая пара `(x, y)`
 */
private fun adjustForOrientation(x: Int, y: Int, orientation: Int): Pair<Int, Int> {
    return when (orientation) {
        DirectionType.DIR_0_TOP.value -> Pair(x, y)
        DirectionType.DIR_2_RIGHT.value -> Pair(y / 2, (VIEW_X_MAX - x) * 2)
        DirectionType.DIR_4_BOTTOM.value -> Pair(VIEW_X_MAX - x, VIEW_Y_MAX - y)
        DirectionType.DIR_6_LEFT.value -> Pair((VIEW_Y_MAX - y) / 2, x * 2)
        // default: совпадает с DIR_0_TOP (view.c:196–197)
        else -> Pair(x, y)
    }
}

/**
 * Возвращает абсолютную камеру — центр viewport в абсолютных координатах
 * (`city_view_get_camera_absolute`, `view.c:216–227`) — выходные параметры C
 * (`int *x_abs, *y_abs`) → [CityViewGetCameraAbsoluteResult].
 *
 * Центр камеры + поворот через [adjustForOrientation] с
 * `to_rotate = (DIR_8_NONE - orientation) % DIR_8_NONE` + коррекция на оффсеты
 * половины viewport.
 *
 * @return Абсолютные координаты камеры
 */
fun cityViewGetCameraAbsolute(): CityViewGetCameraAbsoluteResult {
    val xOffset = ViewModuleData.viewport.widthTiles / 2
    val yOffset = ViewModuleData.viewport.heightTiles / 2
    val xCenter = ViewModuleData.camera.tile.x + xOffset
    val yCenter = ViewModuleData.camera.tile.y + yOffset
    val toRotate = (DirectionType.DIR_8_NONE.value - ViewModuleData.orientation) % DirectionType.DIR_8_NONE.value
    val (xCenterAbs, yCenterAbs) = adjustForOrientation(xCenter, yCenter, toRotate)
    return CityViewGetCameraAbsoluteResult(xCenterAbs - xOffset, yCenterAbs - yOffset)
}

/**
 * Устанавливает тайл камеры (`city_view_set_camera`, `view.c:229–234`):
 * запись [ViewModuleData.camera.tile] + [checkCameraBoundaries].
 *
 * @param x Координата X тайла камеры
 * @param y Координата Y тайла камеры
 */
fun cityViewSetCamera(x: Int, y: Int) {
    ViewModuleData.camera.tile.x = x
    ViewModuleData.camera.tile.y = y
    checkCameraBoundaries()
}

/**
 * Устанавливает абсолютную камеру (`city_view_set_camera_absolute`,
 * `view.c:236–245`): обратный поворот центра через [adjustForOrientation] +
 * [cityViewSetCamera].
 *
 * @param xAbs Абсолютная координата X камеры
 * @param yAbs Абсолютная координата Y камеры
 */
fun cityViewSetCameraAbsolute(xAbs: Int, yAbs: Int) {
    val xOffset = ViewModuleData.viewport.widthTiles / 2
    val yOffset = ViewModuleData.viewport.heightTiles / 2
    val xCenterAbs = xAbs + xOffset
    val yCenterAbs = yAbs + yOffset
    val (xCenter, yCenter) = adjustForOrientation(xCenterAbs, yCenterAbs, ViewModuleData.orientation)
    cityViewSetCamera(xCenter - xOffset, yCenter - yOffset)
}

/**
 * Устанавливает камеру из пиксельной позиции (`city_view_set_camera_from_pixel_position`,
 * `view.c:247–257`): клиппинг отрицательных координат в 0,
 * `tile = pixel / размер`, `pixel = pixel % размер` + [checkCameraBoundaries].
 *
 * C-особенность, сохранённая дословно: смешение делителей — `tile.y` через
 * `HALF_TILE_HEIGHT_PIXELS`, `pixel.y` через `TILE_HEIGHT_PIXELS`
 * (`view.c:253,255`).
 *
 * @param x Пиксельная координата X
 * @param y Пиксельная координата Y
 */
fun cityViewSetCameraFromPixelPosition(x: Int, y: Int) {
    val xClipped = if (x < 0) 0 else x
    val yClipped = if (y < 0) 0 else y

    ViewModuleData.camera.tile.x = xClipped / TILE_WIDTH_PIXELS
    ViewModuleData.camera.tile.y = yClipped / HALF_TILE_HEIGHT_PIXELS
    ViewModuleData.camera.pixel.x = xClipped % TILE_WIDTH_PIXELS
    ViewModuleData.camera.pixel.y = yClipped % TILE_HEIGHT_PIXELS
    checkCameraBoundaries()
}

/**
 * Прокручивает камеру (`city_view_scroll`, `view.c:259–265`): прибавление к
 * [ViewModuleData.camera.pixel] + [adjustCameraPositionForPixels] +
 * [checkCameraBoundaries].
 *
 * @param x Прокрутка X в пикселях
 * @param y Прокрутка Y в пикселях
 */
fun cityViewScroll(x: Int, y: Int) {
    ViewModuleData.camera.pixel.x += x
    ViewModuleData.camera.pixel.y += y
    adjustCameraPositionForPixels()
    checkCameraBoundaries()
}

/**
 * Переводит смещение сетки в координаты вида (`city_view_grid_offset_to_xy_view`,
 * `view.c:267–279`) — выходные параметры C (`int *x_view, *y_view`) →
 * [CityViewGridOffsetToXYViewResult].
 *
 * C-особенность, сохранённая дословно: линейный поиск по таблице
 * `VIEW_Y_MAX × VIEW_X_MAX` ячеек (не HashMap); не найден → (0, 0).
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @return Координаты в системе вида (0, 0 если не найдено)
 */
fun cityViewGridOffsetToXYView(gridOffset: Int): CityViewGridOffsetToXYViewResult {
    for (y in 0 until VIEW_Y_MAX) {
        for (x in 0 until VIEW_X_MAX) {
            if (viewToGridOffsetLookup[x][y] == gridOffset) {
                return CityViewGridOffsetToXYViewResult(x, y)
            }
        }
    }
    return CityViewGridOffsetToXYViewResult(0, 0)
}

/**
 * Возвращает пиксели выбранного тайла (`city_view_get_selected_tile_pixels`,
 * `view.c:281–285`) — выходные параметры C (`int *x_pixels, *y_pixels`) →
 * [CityViewGetSelectedTilePixelsResult].
 *
 * @return Пиксельные координаты выбранного тайла
 */
fun cityViewGetSelectedTilePixels(): CityViewGetSelectedTilePixelsResult =
    CityViewGetSelectedTilePixelsResult(
        ViewModuleData.selectedTile.xPixels,
        ViewModuleData.selectedTile.yPixels,
    )

/**
 * Переводит пиксельные координаты в тайл вида (`city_view_pixels_to_view_tile`,
 * `view.c:287–323`) — C-возврат (признак попадания) + выходной параметр
 * `view_tile *tile` → [CityViewPixelsToViewTileResult].
 *
 * Проверка viewport → hit 0; ромбовая арифметика: `odd`, `x_is_odd`,
 * `y_is_odd`, `x_mod`, `y_mod`, `x_view_offset`, `y_view_offset`; ветки
 * `odd`/`else` дословно; `tile = camera.tile + offset`; hit 1.
 *
 * @param xPixels Пиксельная координата X
 * @param yPixels Пиксельная координата Y
 * @return Результат с признаком попадания и тайлом вида
 */
fun cityViewPixelsToViewTile(xPixels: Int, yPixels: Int): CityViewPixelsToViewTileResult {
    if (xPixels < ViewModuleData.viewport.x ||
        xPixels >= ViewModuleData.viewport.x + ViewModuleData.viewport.widthPixels ||
        yPixels < ViewModuleData.viewport.y ||
        yPixels >= ViewModuleData.viewport.y + ViewModuleData.viewport.heightPixels
    ) {
        return CityViewPixelsToViewTileResult(0, ViewTile())
    }

    var x = xPixels + ViewModuleData.camera.pixel.x
    var y = yPixels + ViewModuleData.camera.pixel.y
    val odd = ((x - ViewModuleData.viewport.x) / HALF_TILE_WIDTH_PIXELS +
        (y - ViewModuleData.viewport.y) / HALF_TILE_HEIGHT_PIXELS) and 1
    val xIsOdd = ((x - ViewModuleData.viewport.x) / HALF_TILE_WIDTH_PIXELS) and 1
    val yIsOdd = ((y - ViewModuleData.viewport.y) / HALF_TILE_HEIGHT_PIXELS) and 1
    val xMod = ((x - ViewModuleData.viewport.x) % HALF_TILE_WIDTH_PIXELS) / 2
    val yMod = (y - ViewModuleData.viewport.y) % HALF_TILE_HEIGHT_PIXELS
    var xViewOffset = (x - ViewModuleData.viewport.x) / TILE_WIDTH_PIXELS
    var yViewOffset = (y - ViewModuleData.viewport.y) / HALF_TILE_HEIGHT_PIXELS
    if (odd != 0) {
        if (xMod + yMod >= HALF_TILE_HEIGHT_PIXELS - 1) {
            yViewOffset++
            if (xIsOdd != 0 && yIsOdd == 0) {
                xViewOffset++
            }
        }
    } else {
        if (yMod > xMod) {
            yViewOffset++
        } else if (xIsOdd != 0 && yIsOdd != 0) {
            xViewOffset++
        }
    }
    val tile = ViewTile(
        ViewModuleData.camera.tile.x + xViewOffset,
        ViewModuleData.camera.tile.y + yViewOffset,
    )
    return CityViewPixelsToViewTileResult(1, tile)
}

/**
 * Вычисляет пиксели выбранного тайла вида (`city_view_set_selected_view_tile`,
 * `view.c:325–335`).
 *
 * Поправка `x_pixels -= HALF_TILE_WIDTH_PIXELS` при нечётном
 * `y_view_offset` (ромбовая сетка).
 *
 * @param tile Выбранный тайл вида
 */
fun cityViewSetSelectedViewTile(tile: ViewTile) {
    val xViewOffset = tile.x - ViewModuleData.camera.tile.x
    val yViewOffset = tile.y - ViewModuleData.camera.tile.y
    ViewModuleData.selectedTile.xPixels = ViewModuleData.viewport.x + TILE_WIDTH_PIXELS * xViewOffset -
        ViewModuleData.camera.pixel.x
    if (yViewOffset and 1 != 0) {
        ViewModuleData.selectedTile.xPixels -= HALF_TILE_WIDTH_PIXELS
    }
    ViewModuleData.selectedTile.yPixels = ViewModuleData.viewport.y + HALF_TILE_HEIGHT_PIXELS * yViewOffset -
        HALF_TILE_HEIGHT_PIXELS - ViewModuleData.camera.pixel.y
}

/**
 * Переводит тайл вида в смещение сетки (`city_view_tile_to_grid_offset`,
 * `view.c:337–341`): значение таблицы [viewToGridOffsetLookup]; < 0 → 0.
 *
 * @param tile Тайл вида
 * @return Смещение клетки на сетке карты (0 для невалидного тайла)
 */
fun cityViewTileToGridOffset(tile: ViewTile): Int {
    val gridOffset = viewToGridOffsetLookup[tile.x][tile.y]
    return if (gridOffset < 0) 0 else gridOffset
}

/**
 * Переводит камеру города на точку (`city_view_go_to_grid_offset`,
 * `view.c:343–351`): [cityViewGridOffsetToXYView] → центрирование камеры
 * (`x - viewport.widthTiles / 2`, `y - viewport.heightTiles / 2`),
 * `y &= ~1` + [checkCameraBoundaries].
 *
 * @param gridOffset Смещение клетки на сетке карты
 */
fun cityViewGoToGridOffset(gridOffset: Int) {
    val (x, y) = cityViewGridOffsetToXYView(gridOffset)
    ViewModuleData.camera.tile.x = x - ViewModuleData.viewport.widthTiles / 2
    ViewModuleData.camera.tile.y = y - ViewModuleData.viewport.heightTiles / 2
    ViewModuleData.camera.tile.y = ViewModuleData.camera.tile.y and 1.inv()
    checkCameraBoundaries()
}

/**
 * Возвращает смещение сетки в центре viewport (`get_center_grid_offset`,
 * `view.c:353–358`): значение таблицы [viewToGridOffsetLookup] в центре
 * viewport.
 *
 * @return Смещение клетки в центре viewport
 */
private fun getCenterGridOffset(): Int {
    val xCenter = ViewModuleData.camera.tile.x + ViewModuleData.viewport.widthTiles / 2
    val yCenter = ViewModuleData.camera.tile.y + ViewModuleData.viewport.heightTiles / 2
    return viewToGridOffsetLookup[xCenter][yCenter]
}

/**
 * Поворачивает вид влево (`city_view_rotate_left`, `view.c:360–376`):
 * запомнить центр; `orientation += 2`, `> 6` → `DIR_0_TOP`; [calculateLookup];
 * при `centerGridOffset >= 0` — перецентрирование камеры на прежний
 * grid_offset; [checkCameraBoundaries].
 */
fun cityViewRotateLeft() {
    val centerGridOffset = getCenterGridOffset()

    ViewModuleData.orientation += 2
    if (ViewModuleData.orientation > 6) {
        ViewModuleData.orientation = DirectionType.DIR_0_TOP.value
    }
    calculateLookup()
    if (centerGridOffset >= 0) {
        val (x, y) = cityViewGridOffsetToXYView(centerGridOffset)
        ViewModuleData.camera.tile.x = x - ViewModuleData.viewport.widthTiles / 2
        ViewModuleData.camera.tile.y = y - ViewModuleData.viewport.heightTiles / 2
    }
    checkCameraBoundaries()
}

/**
 * Поворачивает вид вправо (`city_view_rotate_right`, `view.c:378–394`) —
 * зеркально [cityViewRotateLeft]: `orientation -= 2`, `< 0` → `DIR_6_LEFT`;
 * [calculateLookup]; при `centerGridOffset >= 0` — перецентрирование камеры;
 * [checkCameraBoundaries].
 */
fun cityViewRotateRight() {
    val centerGridOffset = getCenterGridOffset()

    ViewModuleData.orientation -= 2
    if (ViewModuleData.orientation < 0) {
        ViewModuleData.orientation = DirectionType.DIR_6_LEFT.value
    }
    calculateLookup()
    if (centerGridOffset >= 0) {
        val (x, y) = cityViewGridOffsetToXYView(centerGridOffset)
        ViewModuleData.camera.tile.x = x - ViewModuleData.viewport.widthTiles / 2
        ViewModuleData.camera.tile.y = y - ViewModuleData.viewport.heightTiles / 2
    }
    checkCameraBoundaries()
}

/**
 * Устанавливает viewport (`set_viewport`, `view.c:396–404`):
 * `widthPixels = width - 2`; `heightPixels = height`;
 * `widthTiles = width / TILE_WIDTH_PIXELS`;
 * `heightTiles = height / HALF_TILE_HEIGHT_PIXELS`.
 *
 * @param xOffset X viewport
 * @param yOffset Y viewport
 * @param width Ширина в пикселях
 * @param height Высота в пикселях
 */
private fun setViewport(xOffset: Int, yOffset: Int, width: Int, height: Int) {
    ViewModuleData.viewport.x = xOffset
    ViewModuleData.viewport.y = yOffset
    ViewModuleData.viewport.widthPixels = width - 2
    ViewModuleData.viewport.heightPixels = height
    ViewModuleData.viewport.widthTiles = width / TILE_WIDTH_PIXELS
    ViewModuleData.viewport.heightTiles = height / HALF_TILE_HEIGHT_PIXELS
}

/**
 * Устанавливает viewport с развёрнутым сайдбаром (`set_viewport_with_sidebar`,
 * `view.c:406–409`): [setViewport]`(0, TOP_MENU_HEIGHT, screenWidth - 160,
 * screenHeight - TOP_MENU_HEIGHT)`.
 */
private fun setViewportWithSidebar() {
    setViewport(0, TOP_MENU_HEIGHT, ViewModuleData.screenWidth - 160, ViewModuleData.screenHeight - TOP_MENU_HEIGHT)
}

/**
 * Устанавливает viewport без сайдбара (`set_viewport_without_sidebar`,
 * `view.c:411–414`): [setViewport]`(0, TOP_MENU_HEIGHT, screenWidth - 40,
 * screenHeight - TOP_MENU_HEIGHT)`.
 */
private fun setViewportWithoutSidebar() {
    setViewport(0, TOP_MENU_HEIGHT, ViewModuleData.screenWidth - 40, ViewModuleData.screenHeight - TOP_MENU_HEIGHT)
}

/**
 * Устанавливает viewport по размерам экрана (`city_view_set_viewport`,
 * `view.c:416–426`): запись размеров экрана; viewport с сайдбаром или без
 * (по [ViewModuleData.sidebarCollapsed]); [checkCameraBoundaries].
 *
 * @param screenWidth Ширина экрана в пикселях
 * @param screenHeight Высота экрана в пикселях
 */
fun cityViewSetViewport(screenWidth: Int, screenHeight: Int) {
    ViewModuleData.screenWidth = screenWidth
    ViewModuleData.screenHeight = screenHeight
    if (ViewModuleData.sidebarCollapsed != 0) {
        setViewportWithoutSidebar()
    } else {
        setViewportWithSidebar()
    }
    checkCameraBoundaries()
}

/**
 * Возвращает viewport (`city_view_get_viewport`, `view.c:428–434`) — 4
 * выходных параметра C (`int *x, *y, *width, *height`) →
 * [CityViewGetViewportResult].
 *
 * @return Viewport в пикселях
 */
fun cityViewGetViewport(): CityViewGetViewportResult =
    CityViewGetViewportResult(
        ViewModuleData.viewport.x,
        ViewModuleData.viewport.y,
        ViewModuleData.viewport.widthPixels,
        ViewModuleData.viewport.heightPixels,
    )

/**
 * Возвращает размер viewport в тайлах (`city_view_get_viewport_size_tiles`,
 * `view.c:436–440`) — выходные параметры C (`int *width, *height`) →
 * [CityViewGetViewportSizeTilesResult].
 *
 * @return Размер viewport в тайлах
 */
fun cityViewGetViewportSizeTiles(): CityViewGetViewportSizeTilesResult =
    CityViewGetViewportSizeTilesResult(
        ViewModuleData.viewport.widthTiles,
        ViewModuleData.viewport.heightTiles,
    )

/**
 * Возвращает флаг свёрнутого сайдбара (`city_view_is_sidebar_collapsed`,
 * `view.c:442–445`).
 *
 * @return 1 — свёрнут, 0 — развёрнут
 */
fun cityViewIsSidebarCollapsed(): Int = ViewModuleData.sidebarCollapsed

/**
 * Начинает анимацию сворачивания сайдбара (`city_view_start_sidebar_toggle`,
 * `view.c:447–451`): [setViewportWithoutSidebar] + [checkCameraBoundaries].
 */
fun cityViewStartSidebarToggle() {
    setViewportWithoutSidebar()
    checkCameraBoundaries()
}

/**
 * Переключает сайдбар (`city_view_toggle_sidebar`, `view.c:453–463`):
 * переключение флага + viewport с сайдбаром/без + [checkCameraBoundaries].
 */
fun cityViewToggleSidebar() {
    if (ViewModuleData.sidebarCollapsed != 0) {
        ViewModuleData.sidebarCollapsed = 0
        setViewportWithSidebar()
    } else {
        ViewModuleData.sidebarCollapsed = 1
        setViewportWithoutSidebar()
    }
    checkCameraBoundaries()
}

/**
 * Сохраняет состояние вида (`city_view_save_state`, `view.c:465–471`).
 *
 * Раскладка: orientation — 1 × i32, camera — 2 × i32 (тайл камеры).
 * [Buffer.writeI32] — заглушка до переноса `core/buffer.c` (известный дефект
 * проекта: многострочная запись в буфер не работает).
 *
 * @param orientation Буфер ориентации
 * @param camera Буфер камеры
 */
fun cityViewSaveState(orientation: Buffer, camera: Buffer) {
    orientation.writeI32(ViewModuleData.orientation)

    camera.writeI32(ViewModuleData.camera.tile.x)
    camera.writeI32(ViewModuleData.camera.tile.y)
}

/**
 * Загружает состояние вида (`city_view_load_state`, `view.c:473–484`):
 * чтение ориентации; [cityViewLoadScenarioState]; валидация `0..6` →
 * `2 * (orientation / 2)` (округление до чётного), иначе 0.
 *
 * @param orientation Буфер ориентации
 * @param camera Буфер камеры
 */
fun cityViewLoadState(orientation: Buffer, camera: Buffer) {
    ViewModuleData.orientation = orientation.readI32()
    cityViewLoadScenarioState(camera)

    if (ViewModuleData.orientation >= 0 && ViewModuleData.orientation <= 6) {
        // ensure even number
        ViewModuleData.orientation = 2 * (ViewModuleData.orientation / 2)
    } else {
        ViewModuleData.orientation = 0
    }
}

/**
 * Сохраняет состояние сценария вида — только тайл камеры
 * (`city_view_save_scenario_state`, `view.c:486–490`): 2 × [Buffer.writeI32].
 *
 * @param camera Буфер камеры
 */
fun cityViewSaveScenarioState(camera: Buffer) {
    camera.writeI32(ViewModuleData.camera.tile.x)
    camera.writeI32(ViewModuleData.camera.tile.y)
}

/**
 * Загружает состояние сценария вида — только тайл камеры
 * (`city_view_load_scenario_state`, `view.c:492–496`): 2 × [Buffer.readI32]
 * в тайл камеры.
 *
 * @param camera Буфер камеры
 */
fun cityViewLoadScenarioState(camera: Buffer) {
    ViewModuleData.camera.tile.x = camera.readI32()
    ViewModuleData.camera.tile.y = camera.readI32()
}

/**
 * Обходит все тайлы диапазона вокруг камеры (`city_view_foreach_map_tile`,
 * `view.c:498–525`).
 *
 * Строки `viewport.heightTiles + 21`; чётные/нечётные строки со сдвигом
 * `x_graphic`; колбэк для каждого тайла в диапазоне, в том числе с
 * grid_offset -1.
 *
 * @param callback Колбэк `(x_graphic, y_graphic, grid_offset)`
 */
fun cityViewForeachMapTile(callback: (Int, Int, Int) -> Unit) {
    var odd = 0
    var yView = ViewModuleData.camera.tile.y - 8
    var yGraphic = ViewModuleData.viewport.y - 9 * HALF_TILE_HEIGHT_PIXELS - ViewModuleData.camera.pixel.y
    for (y in 0 until ViewModuleData.viewport.heightTiles + 21) {
        if (yView >= 0 && yView < VIEW_Y_MAX) {
            var xGraphic = -(4 * TILE_WIDTH_PIXELS) - ViewModuleData.camera.pixel.x
            if (odd != 0) {
                xGraphic += ViewModuleData.viewport.x - HALF_TILE_WIDTH_PIXELS
            } else {
                xGraphic += ViewModuleData.viewport.x
            }
            var xView = ViewModuleData.camera.tile.x - 4
            for (x in 0 until ViewModuleData.viewport.widthTiles + 7) {
                if (xView >= 0 && xView < VIEW_X_MAX) {
                    val gridOffset = viewToGridOffsetLookup[xView][yView]
                    callback(xGraphic, yGraphic, gridOffset)
                }
                xGraphic += TILE_WIDTH_PIXELS
                xView++
            }
        }
        odd = 1 - odd
        yGraphic += HALF_TILE_HEIGHT_PIXELS
        yView++
    }
}

/**
 * Обходит валидные тайлы диапазона вокруг камеры
 * (`city_view_foreach_valid_map_tile`, `view.c:527–556`): то же, что
 * [cityViewForeachMapTile], + условие `grid_offset >= 0`.
 *
 * @param callback Колбэк `(x_graphic, y_graphic, grid_offset)`
 */
fun cityViewForeachValidMapTile(callback: (Int, Int, Int) -> Unit) {
    var odd = 0
    var yView = ViewModuleData.camera.tile.y - 8
    var yGraphic = ViewModuleData.viewport.y - 9 * HALF_TILE_HEIGHT_PIXELS - ViewModuleData.camera.pixel.y
    for (y in 0 until ViewModuleData.viewport.heightTiles + 21) {
        if (yView >= 0 && yView < VIEW_Y_MAX) {
            var xGraphic = -(4 * TILE_WIDTH_PIXELS) - ViewModuleData.camera.pixel.x
            if (odd != 0) {
                xGraphic += ViewModuleData.viewport.x - HALF_TILE_WIDTH_PIXELS
            } else {
                xGraphic += ViewModuleData.viewport.x
            }
            var xView = ViewModuleData.camera.tile.x - 4
            for (x in 0 until ViewModuleData.viewport.widthTiles + 7) {
                if (xView >= 0 && xView < VIEW_X_MAX) {
                    val gridOffset = viewToGridOffsetLookup[xView][yView]
                    if (gridOffset >= 0) {
                        callback(xGraphic, yGraphic, gridOffset)
                    }
                }
                xGraphic += TILE_WIDTH_PIXELS
                xView++
            }
        }
        odd = 1 - odd
        yGraphic += HALF_TILE_HEIGHT_PIXELS
        yView++
    }
}

/**
 * Обходит валидные тайлы ряда с тремя колбэками
 * (`city_view_foreach_valid_map_tile_row`, `view.c:558–628`).
 *
 * C-особенность, сохранённая дословно: три независимых блока (один на каждый
 * колбэк) без свёртки в цикл по списку колбэков; nullable-проверка каждого
 * колбэка (`if (callback1/2/3)`); только валидные тайлы (`grid_offset >= 0`).
 *
 * @param callback1 Первый колбэк (nullable)
 * @param callback2 Второй колбэк (nullable)
 * @param callback3 Третий колбэк (nullable)
 */
fun cityViewForeachValidMapTileRow(
    callback1: ((Int, Int, Int) -> Unit)?,
    callback2: ((Int, Int, Int) -> Unit)?,
    callback3: ((Int, Int, Int) -> Unit)?,
) {
    var odd = 0
    var yView = ViewModuleData.camera.tile.y - 8
    var yGraphic = ViewModuleData.viewport.y - 9 * HALF_TILE_HEIGHT_PIXELS - ViewModuleData.camera.pixel.y
    for (y in 0 until ViewModuleData.viewport.heightTiles + 21) {
        if (yView >= 0 && yView < VIEW_Y_MAX) {
            if (callback1 != null) {
                var xGraphic = -(4 * TILE_WIDTH_PIXELS) - ViewModuleData.camera.pixel.x
                if (odd != 0) {
                    xGraphic += ViewModuleData.viewport.x - HALF_TILE_WIDTH_PIXELS
                } else {
                    xGraphic += ViewModuleData.viewport.x
                }
                var xView = ViewModuleData.camera.tile.x - 4
                for (x in 0 until ViewModuleData.viewport.widthTiles + 7) {
                    if (xView >= 0 && xView < VIEW_X_MAX) {
                        val gridOffset = viewToGridOffsetLookup[xView][yView]
                        if (gridOffset >= 0) {
                            callback1(xGraphic, yGraphic, gridOffset)
                        }
                    }
                    xGraphic += TILE_WIDTH_PIXELS
                    xView++
                }
            }
            if (callback2 != null) {
                var xGraphic = -(4 * TILE_WIDTH_PIXELS) - ViewModuleData.camera.pixel.x
                if (odd != 0) {
                    xGraphic += ViewModuleData.viewport.x - HALF_TILE_WIDTH_PIXELS
                } else {
                    xGraphic += ViewModuleData.viewport.x
                }
                var xView = ViewModuleData.camera.tile.x - 4
                for (x in 0 until ViewModuleData.viewport.widthTiles + 7) {
                    if (xView >= 0 && xView < VIEW_X_MAX) {
                        val gridOffset = viewToGridOffsetLookup[xView][yView]
                        if (gridOffset >= 0) {
                            callback2(xGraphic, yGraphic, gridOffset)
                        }
                    }
                    xGraphic += TILE_WIDTH_PIXELS
                    xView++
                }
            }
            if (callback3 != null) {
                var xGraphic = -(4 * TILE_WIDTH_PIXELS) - ViewModuleData.camera.pixel.x
                if (odd != 0) {
                    xGraphic += ViewModuleData.viewport.x - HALF_TILE_WIDTH_PIXELS
                } else {
                    xGraphic += ViewModuleData.viewport.x
                }
                var xView = ViewModuleData.camera.tile.x - 4
                for (x in 0 until ViewModuleData.viewport.widthTiles + 7) {
                    if (xView >= 0 && xView < VIEW_X_MAX) {
                        val gridOffset = viewToGridOffsetLookup[xView][yView]
                        if (gridOffset >= 0) {
                            callback3(xGraphic, yGraphic, gridOffset)
                        }
                    }
                    xGraphic += TILE_WIDTH_PIXELS
                    xView++
                }
            }
        }
        odd = 1 - odd
        yGraphic += HALF_TILE_HEIGHT_PIXELS
        yView++
    }
}

/**
 * Вызывает колбэк для валидного тайла (`do_valid_callback`, `view.c:630–635`):
 * `gridOffset >= 0 && mapImageAt(gridOffset) >= 6` → `callback(viewX, viewY,
 * gridOffset)`.
 *
 * @param viewX Координата X вида
 * @param viewY Координата Y вида
 * @param gridOffset Смещение клетки на сетке карты
 * @param callback Колбэк `(x, y, grid_offset)`
 */
private fun doValidCallback(viewX: Int, viewY: Int, gridOffset: Int, callback: (Int, Int, Int) -> Unit) {
    if (gridOffset >= 0 && mapImageAt(gridOffset) >= 6) {
        callback(viewX, viewY, gridOffset)
    }
}

/**
 * Обходит тайлы в диапазоне вокруг точки (`city_view_foreach_tile_in_range`,
 * `view.c:637–711`) — пиксельная позиция тайла + кольцевой алгоритм.
 *
 * Пиксельная позиция тайла через [cityViewGridOffsetToXYView];
 * `orientationX`/`orientationY` из массивов [X_DIRECTION_FOR_ORIENTATION] /
 * [Y_DIRECTION_FOR_ORIENTATION] по индексу `orientation / 2`.
 *
 * C-особенность, сохранённая дословно: `pixel_rotation = orientation_x *
 * orientation_y` — при повороте на восток/западно ровно одно из направлений
 * отрицательно, произведение -1 и используется для зеркального смещения
 * пиксельных позиций (`rotation_delta = pixel_rotation == -1 ? (2 - size) : 1`);
 * смещения сетки через [mapGridAddDelta]; кольцевой алгоритм `ring` с 4 углами
 * и `tile = 1 until ring * 2 + size + 2`; ветка `size == 0` — центральный тайл.
 *
 * @param gridOffset Смещение клетки центра на сетке карты
 * @param size Размер диапазона (0 — только центральный тайл)
 * @param radius Количество колец
 * @param callback Колбэк `(x, y, grid_offset)`
 */
fun cityViewForeachTileInRange(gridOffset: Int, size: Int, radius: Int, callback: (Int, Int, Int) -> Unit) {
    val (xView, yView) = cityViewGridOffsetToXYView(gridOffset)
    var x = (xView - ViewModuleData.camera.tile.x) * TILE_WIDTH_PIXELS -
        (yView and 1) * HALF_TILE_WIDTH_PIXELS - ViewModuleData.camera.pixel.x + ViewModuleData.viewport.x
    var y = (yView - ViewModuleData.camera.tile.y - 1) * HALF_TILE_HEIGHT_PIXELS -
        ViewModuleData.camera.pixel.y + ViewModuleData.viewport.y
    val orientationX = X_DIRECTION_FOR_ORIENTATION[ViewModuleData.orientation / 2]
    val orientationY = Y_DIRECTION_FOR_ORIENTATION[ViewModuleData.orientation / 2]

    // If we are rotated east or west, the pixel location needs to be rotated
    // to match its corresponding grid_offset. Since for east and west
    // only one of the orientations is negative, we can get a negative value
    // which can then be used to properly offset the pixel positions
    val pixelRotation = orientationX * orientationY

    val rotationDelta = if (pixelRotation == -1) 2 - size else 1
    var gridOffsetShifted = gridOffset + mapGridDelta(rotationDelta * orientationX, rotationDelta * orientationY)
    val xDelta = HALF_TILE_WIDTH_PIXELS
    val yDelta = HALF_TILE_HEIGHT_PIXELS
    var xOffset = HALF_TILE_WIDTH_PIXELS
    var yOffset = TILE_HEIGHT_PIXELS
    var sizeInner = size
    if (sizeInner != 0) {
        sizeInner--
        y += HALF_TILE_HEIGHT_PIXELS * sizeInner
        xOffset += HALF_TILE_WIDTH_PIXELS * sizeInner
        yOffset += HALF_TILE_HEIGHT_PIXELS * sizeInner
    } else {
        doValidCallback(x, y, gridOffsetShifted, callback)
    }
    // Basic algorithm: we cycle the radius as successive rings
    // Starting at the innermost ring (determined by size), we first cycle
    // the top, left, right and bottom corners of the ring.
    // Then we stretch from each corner of the ring to reach the next one, closing the ring
    for (ring in 0 until radius) {
        val offsetNorth = -ring - 2
        val offsetSouth = ring + sizeInner
        doValidCallback(
            x, y + yOffset * pixelRotation,
            mapGridAddDelta(gridOffsetShifted, offsetSouth * orientationX, offsetSouth * orientationY),
            callback,
        )
        doValidCallback(
            x, y - yOffset * pixelRotation,
            mapGridAddDelta(gridOffsetShifted, offsetNorth * orientationX, offsetNorth * orientationY),
            callback,
        )
        doValidCallback(
            x - xOffset - xDelta, y,
            mapGridAddDelta(gridOffsetShifted, offsetNorth * orientationX, offsetSouth * orientationY),
            callback,
        )
        doValidCallback(
            x + xOffset + xDelta, y,
            mapGridAddDelta(gridOffsetShifted, offsetSouth * orientationX, offsetNorth * orientationY),
            callback,
        )
        for (tile in 1 until ring * 2 + sizeInner + 2) {
            doValidCallback(
                x + xDelta * tile, y - yOffset * pixelRotation + yDelta * pixelRotation * tile,
                mapGridAddDelta(gridOffsetShifted, (tile + offsetNorth) * orientationX, offsetNorth * orientationY),
                callback,
            )
            doValidCallback(
                x - xDelta * tile, y - yOffset * pixelRotation + yDelta * pixelRotation * tile,
                mapGridAddDelta(gridOffsetShifted, offsetNorth * orientationX, (tile + offsetNorth) * orientationY),
                callback,
            )
            doValidCallback(
                x + xDelta * tile, y + yOffset * pixelRotation - yDelta * pixelRotation * tile,
                mapGridAddDelta(gridOffsetShifted, offsetSouth * orientationX, (offsetSouth - tile) * orientationY),
                callback,
            )
            doValidCallback(
                x - xDelta * tile, y + yOffset * pixelRotation - yDelta * pixelRotation * tile,
                mapGridAddDelta(gridOffsetShifted, (offsetSouth - tile) * orientationX, offsetSouth * orientationY),
                callback,
            )
        }
        xOffset += TILE_WIDTH_PIXELS
        yOffset += TILE_HEIGHT_PIXELS
    }
}

/**
 * Обходит тайлы миникарты (`city_view_foreach_minimap_tile`, `view.c:713–738`).
 *
 * Строки `y_rel = -4 until heightTiles + 4`; чередование `odd` для `x_view`
 * (старт `x_offset - 9` при `odd`, иначе `x_offset - 8`); проверка границ
 * `x_abs`/`y_abs` против `VIEW_X_MAX`/`VIEW_Y_MAX`; колбэк с
 * [viewToGridOffsetLookup]`[x_abs][y_abs]` (может быть -1).
 *
 * @param xOffset X-оффсет миникарты в координатах вида
 * @param yOffset Y-оффсет миникарты в координатах вида
 * @param absoluteX Абсолютный X миникарты
 * @param absoluteY Абсолютный Y миникарты
 * @param widthTiles Ширина миникарты в тайлах
 * @param heightTiles Высота миникарты в тайлах
 * @param callback Колбэк `(x_view, y_view, grid_offset)`
 */
fun cityViewForeachMinimapTile(
    xOffset: Int,
    yOffset: Int,
    absoluteX: Int,
    absoluteY: Int,
    widthTiles: Int,
    heightTiles: Int,
    callback: (Int, Int, Int) -> Unit,
) {
    var odd = 0
    var yAbs = absoluteY - 4
    var yView = yOffset - 4
    for (yRel in -4 until heightTiles + 4) {
        var xView: Int
        if (odd != 0) {
            xView = xOffset - 9
            odd = 0
        } else {
            xView = xOffset - 8
            odd = 1
        }
        var xAbs = absoluteX - 4
        for (xRel in -4 until widthTiles) {
            if (xAbs >= 0 && xAbs < VIEW_X_MAX && yAbs >= 0 && yAbs < VIEW_Y_MAX) {
                callback(xView, yView, viewToGridOffsetLookup[xAbs][yAbs])
            }
            xAbs++
            xView += 2
        }
        yAbs++
        yView++
    }
}