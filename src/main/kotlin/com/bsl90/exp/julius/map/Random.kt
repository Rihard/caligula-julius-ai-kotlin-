package com.bsl90.exp.julius.map

/**
 * Случайные числа карты — порт `map/random.c` (+ `map/random.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции псевдослучайных
 * чисел, используемые портируемым кодом.
 */

/**
 * Псевдослучайное число в точке (`map_random_get`) — **заглушка**.
 *
 * Точный перенос: `map/random.c` возвращает детерминированное
 * псевдослучайное число для клетки с [gridOffset] (вызывается из
 * [com.bsl90.exp.julius.building.buildingCreate] для поля
 * `house_figure_generation_delay`).
 *
 * Заглушка: реализация `map/random.c` ещё не перенесена.
 *
 * @param gridOffset Смещение клетки в сетке карты
 * @return Псевдослучайное число (пока 0)
 */
fun mapRandomGet(gridOffset: Int): Int = 0