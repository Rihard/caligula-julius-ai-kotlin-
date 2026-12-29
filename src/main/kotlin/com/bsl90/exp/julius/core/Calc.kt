package com.bsl90.exp.julius.core

/**
 * Вычислительные функции — порт `core/calc.h`.
 */
object Calc {
    /**
     * Вычисляет процент от общего числа.
     *
     * Точный перенос `calc_percentage`.
     *
     * @param value Значение
     * @param total Общее количество
     * @return 100 * value / total
     */
    fun calcPercentage(value: Int, total: Int): Int = 0
}

/**
 * Вычисляет максимальное расстояние.
 *
 * Точный перенос `calc_maximum_distance`.
 *
 * @return max(dx, dy)
 */
fun calcMaximumDistance(x1: Int, y1: Int, x2: Int, y2: Int): Int {
    // ЗАГЛУШКА: реализация будет добавлена при переносе core/calc.c
    return 0
}

/**
 * Вычисляет максимальное расстояние со штрафом за разницу расстояний
 * до входа (`calc_distance_with_penalty`).
 *
 * Точный перенос `core/calc.c:38–52` — чистая арифметика: штраф
 * `|dist_to_entry1 − dist_to_entry2|` (0 при `dist_to_entry1 == -1`) плюс
 * [calcMaximumDistance] (`int calc_distance_with_penalty(int x1, int y1,
 * int x2, int y2, int dist_to_entry1, int dist_to_entry2)` из
 * `core/calc.h:39`).
 *
 * Последствие заглушки [calcMaximumDistance] (→ 0): расстояние = только
 * штраф, расстояние по карте не считается; при равных штрафах побеждает
 * первое найденное здание (строгое `dist < min_dist`).
 *
 * @param x1 Координата X первой точки
 * @param y1 Координата Y первой точки
 * @param x2 Координата X второй точки
 * @param y2 Координата Y второй точки
 * @param distToEntry1 Расстояние до входа первой точки (`-1` — нет входа, штраф 0)
 * @param distToEntry2 Расстояние до входа второй точки
 * @return Штраф + максимальное расстояние по карте (пока только штраф)
 */
fun calcDistanceWithPenalty(
    x1: Int,
    y1: Int,
    x2: Int,
    y2: Int,
    distToEntry1: Int,
    distToEntry2: Int,
): Int {
    var penalty: Int
    if (distToEntry1 > distToEntry2) {
        penalty = distToEntry1 - distToEntry2
    } else {
        penalty = distToEntry2 - distToEntry1
    }
    if (distToEntry1 == -1) {
        penalty = 0
    }
    return penalty + calcMaximumDistance(x1, y1, x2, y2)
}

/**
 * Вычисляет общее направление от `(xFrom, yFrom)` к `(xTo, yTo)`
 * (`calc_general_direction`).
 *
 * Точный перенос `core/calc.c:53–78`: чистые сравнения координат;
 * `DIR_8_NONE` при совпадении координат (начало == конец) или
 * неопределённости.
 *
 * @param xFrom Координата X начала
 * @param yFrom Координата Y начала
 * @param xTo Координата X конца
 * @param yTo Координата Y конца
 * @return Направление от начала к концу
 */
fun calcGeneralDirection(xFrom: Int, yFrom: Int, xTo: Int, yTo: Int): DirectionType {
    if (xFrom < xTo) {
        if (yFrom > yTo) {
            return DirectionType.DIR_1_TOP_RIGHT
        } else if (yFrom == yTo) {
            return DirectionType.DIR_2_RIGHT
        } else if (yFrom < yTo) {
            return DirectionType.DIR_3_BOTTOM_RIGHT
        }
    } else if (xFrom == xTo) {
        if (yFrom > yTo) {
            return DirectionType.DIR_0_TOP
        } else if (yFrom < yTo) {
            return DirectionType.DIR_4_BOTTOM
        }
    } else if (xFrom > xTo) {
        if (yFrom > yTo) {
            return DirectionType.DIR_7_TOP_LEFT
        } else if (yFrom == yTo) {
            return DirectionType.DIR_6_LEFT
        } else if (yFrom < yTo) {
            return DirectionType.DIR_5_BOTTOM_LEFT
        }
    }
    return DirectionType.DIR_8_NONE
}

/**
 * Зажимает значение в диапазон `[min, max]` (`calc_bound`) — **заглушка**.
 *
 * Точный перенос: `core/calc.c:219–228` возвращает `min`, если
 * `value < min`, `max`, если `value > max`, иначе `value` (`int32_t
 * calc_bound(int32_t value, int32_t min, int32_t max)` из `core/calc.h:79`;
 * вызывается из [com.bsl90.exp.julius.city.cityEmperorSetDonationAmount] и
 * [com.bsl90.exp.julius.city.cityEmperorChangeDonationAmount] для ограничения
 * суммы пожертвования сбережениями).
 *
 * Заглушка: реализация `core/calc.c` ещё не перенесена; возвращается `value`
 * как есть (прецедент — `difficultyAdjustMoney`, изменение 035: тождество
 * вместо 0). Последствие: `cityEmperorSetDonationAmount` не ограничивает сумму
 * пожертвования сбережениями до переноса `core/calc.c`.
 *
 * @param value Значение
 * @param min Нижняя граница диапазона
 * @param max Верхняя граница диапазона
 * @return Значение, зажатое в `[min, max]` (пока — как есть)
 */
fun calcBound(value: Int, min: Int, max: Int): Int = value

/**
 * Поправляет значение на процент (`calc_adjust_with_percentage`) — **заглушка**.
 *
 * Точный перенос: `core/calc.c:3–6` возвращает `percentage * value / 100` —
 * процентную долю от значения с целочисленным делением (`int
 * calc_adjust_with_percentage(int value, int percentage)` из `core/calc.h:19`;
 * используется `city/finance.c` — оценка налогов и месячный сбор налогов,
 * проценты при минусовой казне, дань при прибыли).
 *
 * Заглушка: реализация `core/calc.c` ещё не перенесена; возвращается `value`
 * как есть (прецедент — [calcBound], изменение 035: тождество вместо 0).
 * Последствие: оценка налогов (`cityFinanceEstimateTaxes`) и месячный сбор
 * (`collectMonthlyTaxes`) идут без поправки процента налога, проценты при
 * минусовой казне — без 10% годовых, дань при прибыли — без 25% прибыли:
 * collected-суммы завышены до переноса `core/calc.c`.
 *
 * @param value Значение
 * @param percentage Процент
 * @return `percentage * value / 100` (пока — `value` как есть)
 */
fun calcAdjustWithPercentage(value: Int, percentage: Int): Int = value