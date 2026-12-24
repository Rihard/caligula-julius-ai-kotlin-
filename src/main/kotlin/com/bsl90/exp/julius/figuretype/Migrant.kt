package com.bsl90.exp.julius.figuretype

/**
 * Бездомные (мигранты) — файл-заглушка модуля `figuretype/migrant.c`
 * (+ `figuretype/migrant.h`). Первый файл пакета `figuretype`.
 *
 * Один C-модуль — один Kotlin-файл: при переносе `figuretype/migrant.c` этот
 * файл дополняется реальными функциями на месте.
 */

/**
 * Создаёт бездомную фигуру (`figure_create_homeless`) — **заглушка**.
 *
 * Точный перенос: `figuretype/migrant.c` создаёт фигуру `FIGURE_HOMELESS` в
 * точке `(x, y)` с `FIGURE_ACTION_7_HOMELESS_CREATED`, выставляет
 * `wait_ticks = 0` и `migrant_num_people = num_people`, затем вычитает
 * [numPeople] из homeless-популяции города
 * (`city_population_remove_homeless`) (`figuretype/migrant.c:41–48`).
 *
 * Заглушка: реализация `figuretype/migrant.c` ещё не перенесена.
 * Последствие: жители удалённого дома не становятся бездомными при очистке
 * земли (`clearLandConfirmed`).
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param numPeople Число людей
 */
fun figureCreateHomeless(x: Int, y: Int, numPeople: Int) {
    // Заглушка: figuretype/migrant.c создаёт бездомную фигуру.
}