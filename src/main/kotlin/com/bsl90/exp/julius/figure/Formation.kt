package com.bsl90.exp.julius.figure

import com.bsl90.exp.julius.core.DirectionType

/** Максимальное количество формаций (`MAX_FORMATIONS` из `figure/formation.h`). */
const val MAX_FORMATIONS = 50

/**
 * Формация — порт структуры `formation` из `figure/formation.h`.
 *
 * ЗАГЛУШКА: оставлены только поля, используемые портируемым кодом;
 * полный набор полей C-структуры будет добавлен по мере переноса модулей.
 */
data class Formation(
    /** int id — идентификатор формации. */
    var id: Int = 0,

    /** int in_use — флаг использования. */
    var inUse: Int = 0,

    /** int is_legion — флаг легиона. */
    var isLegion: Int = 0,

    /** int in_distant_battle — флаг далёкого боя. */
    var inDistantBattle: Int = 0,

    /** int legion_recruit_type — тип рекрута легиона. */
    var legionRecruitType: Int = 0,

    /** int building_id — идентификатор здания. */
    var buildingId: Int = 0,

    /** int figure_type — тип фигуры в формации. */
    var figureType: Int = 0,
)

/**
 * Возвращает формацию по идентификатору.
 *
 * Точный перенос `formation_get`.
 *
 * @param id Идентификатор формации
 * @return Формация
 */
fun formationGet(id: Int): Formation = Formation(id = id)

/**
 * Вычисляет количество фигур в формациях.
 *
 * Точный перенос `formation_calculate_figures`.
 */
fun formationCalculateFigures() {
    // ЗАГЛУШКА: реализация будет добавлена при переносе figure/formation.c
}

/**
 * Создаёт фигуру.
 *
 * Точный перенос `figure_create`.
 *
 * @param type Тип фигуры
 * @param x Координата X
 * @param y Координата Y
 * @param dir Направление
 * @return Фигура
 */
fun figureCreate(type: FigureType, x: Int, y: Int, dir: DirectionType): Figure = Figure()

/**
 * Тип рекрута легиона — порт enum из `figure/formation.h`.
 *
 * Числовые значения совпадают с C-перечислением.
 */
enum class LegionRecruitType(val value: Int) {
    /** LEGION_RECRUIT_NONE = 0 */
    NONE(0),

    /** LEGION_RECRUIT_MOUNTED = 1 */
    MOUNTED(1),

    /** LEGION_RECRUIT_JAVELIN = 2 */
    JAVELIN(2),

    /** LEGION_RECRUIT_LEGIONARY = 3 */
    LEGIONARY(3),
}

/**
 * Максимальное количество легионов в форте (`MAX_LEGIONS` из
 * `figure/formation.h`) — **заглушка**.
 *
 * В C это `#define MAX_LEGIONS 6`. Реальная реализация — `figure/formation.c`
 * (ещё не перенесён).
 */
const val MAX_LEGIONS = 6

/**
 * Возвращает число легионов в кэше (`formation_get_num_legions_cached`) — **заглушка**.
 *
 * Точный перенос: `figure/formation.c` возвращает число легионов, закэшированное
 * при последнем обновлении (`int formation_get_num_legions_cached(void)` из
 * `figure/formation.h:154`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionPlaceBuilding] в ветке
 * `BUILDING_FORT` для проверки лимита [MAX_LEGIONS]).
 *
 * Заглушка: реализация `figure/formation.c` ещё не перенесена. Последствие:
 * проверка `MAX_LEGIONS` всегда проходит (кэш пуст, 0 легионов) до переноса
 * `figure/formation.c`.
 *
 * @return Число легионов в кэше (пока 0)
 */
fun formationGetNumLegionsCached(): Int = 0

/**
 * Сдвигает стада с клетки размещения (`formation_move_herds_away`) —
 * **заглушка**.
 *
 * Точный перенос: `figure/formation.c` сдвигает стада (формации пастухов) с
 * клетки `(x, y)`, освобождая место под новое здание (`void
 * formation_move_herds_away(int x, int y)` из `figure/formation.h:174`;
 * вызывается из [com.bsl90.exp.julius.building.buildingConstructionPlace]
 * после размещения здания).
 *
 * Заглушка: реализация `figure/formation.c` ещё не перенесена. Последствие:
 * стада не сдвигаются с клетки размещения до переноса `figure/formation.c`.
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 */
fun formationMoveHerdsAway(x: Int, y: Int) {
    // Заглушка: figure/formation.c сдвигает стада с клетки размещения.
}