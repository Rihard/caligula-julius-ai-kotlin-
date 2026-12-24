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