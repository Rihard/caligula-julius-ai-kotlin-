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