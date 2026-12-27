package com.bsl90.exp.julius.figure

/**
 * Максимальное количество фигур (`MAX_FIGURES` из `figure/figure.h:9`).
 *
 * В C это `#define MAX_FIGURES 1000` — размер статического массива фигур.
 */
const val MAX_FIGURES = 1000

/**
 * Фигура — порт структуры `figure` из `figure/figure.h`.
 *
 * ЗАГЛУШКА: оставлены только поля, используемые портируемым кодом;
 * полный набор полей C-структуры будет добавлен по мере переноса модулей.
 */
data class Figure(
    /** int id — идентификатор фигуры. */
    var id: Int = 0,

    /** unsigned char state — состояние фигуры (FIGURE_STATE_*). */
    var state: Int = 0,

    /** unsigned char action_state — текущее действие. */
    var actionState: Int = 0,

    /** short building_id — идентификатор здания. */
    var buildingId: Int = 0,

    /** short formation_id — идентификатор формации. */
    var formationId: Int = 0,

    /** unsigned char x — координата X (`figure/figure.h`). */
    var x: Int = 0,

    /** unsigned char y — координата Y (`figure/figure.h`). */
    var y: Int = 0,

    /** unsigned char destination_x — координата X назначения. */
    var destinationX: Int = 0,

    /** unsigned char destination_y — координата Y назначения. */
    var destinationY: Int = 0,

    /** short destination_grid_offset — смещение клетки назначения. */
    var destinationGridOffset: Int = 0,

    /** short destination_building_id — идентификатор здания назначения (`figure/figure.h:78`). */
    var destinationBuildingId: Int = 0,

    /** unsigned char formation_at_rest — флаг покоя формации. */
    var formationAtRest: Int = 0,

    /**
     * unsigned char type — тип фигуры (`figure/figure.h:22`).
     *
     * В C это `unsigned char` со значением enum `figure_type`; в Kotlin —
     * enum [FigureType] (типы сравнений `f->type != FIGURE_X` в
     * `building/figure.c`).
     */
    var type: FigureType = FigureType.NONE,

    /** unsigned char resource_id — идентификатор ресурса (`figure/figure.h:23`). */
    var resourceId: Int = 0,

    /** short wait_ticks — тики ожидания (`figure/figure.h:53`). */
    var waitTicks: Int = 0,

    /** unsigned char speed_multiplier — множитель скорости (`figure/figure.h:75`). */
    var speedMultiplier: Int = 0,

    /**
     * unsigned char collecting_item_id — собираемый предмет (`figure/figure.h:100`).
     *
     * Для возчиков — НЕ id ресурса; для кладовщиков — id ресурса
     * (комментарий C-оригинала).
     */
    var collectingItemId: Int = 0,
)

/**
 * Возвращает фигуру по идентификатору (`figure_get`) — **заглушка**.
 *
 * Точный перенос: `figure/figure.c` возвращает `&figures[id]` из
 * статического массива `figures[MAX_FIGURES]` (`figure *figure_get(int id)`
 * из `figure/figure.h:119`; вызывается из
 * [com.bsl90.exp.julius.building.hasNearbyEnemy] для проверки врага рядом).
 *
 * Заглушка: статический массив `figures[1000]` ещё не портирован; каждый
 * вызов возвращает новый [Figure] со `state = 0` (≠ [FIGURE_STATE_ALIVE]).
 * Последствие: все фигуры «неживые» — [hasNearbyEnemy] пропускает их все и
 * возвращает 0 («врага рядом нет»).
 *
 * @param id Идентификатор фигуры
 * @return Фигура (пока новый [Figure] с нулевым `state`)
 */
fun figureGet(id: Int): Figure = Figure()

/**
 * Проверяет, является ли фигура вражеской (`figure_is_enemy`) — **заглушка**.
 *
 * Точный перенос: `figure/figure.c` возвращает 1, если фигура враг
 * (`int figure_is_enemy(const figure *f)` из `figure/figure.h:135`;
 * вызывается из [com.bsl90.exp.julius.building.hasNearbyEnemy]).
 *
 * Заглушка: реализация `figure/figure.c` ещё не перенесена; всегда
 * возвращается 0 — «фигура не враг». Последствие: [hasNearbyEnemy] не
 * находит вражеских фигур.
 *
 * @param f Фигура
 * @return 1, если фигура вражеская (пока всегда 0)
 */
fun figureIsEnemy(f: Figure): Int = 0