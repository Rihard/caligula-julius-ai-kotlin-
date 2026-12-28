package com.bsl90.exp.julius.figuretype

import com.bsl90.exp.julius.building.Building

/**
 * Бездомные (мигранты) — файл-заглушка модуля `figuretype/migrant.c`
 * (+ `figuretype/migrant.h`). Первый файл пакета `figuretype`.
 *
 * Один C-модуль — один Kotlin-файл: при переносе `figuretype/migrant.c` этот
 * файл дополняется реальными функциями на месте.
 */

/**
 * Создаёт иммигранта (`figure_create_immigrant`) — **заглушка**.
 *
 * Точный перенос: `figuretype/migrant.c:15` создаёт фигуру `FIGURE_IMMIGRANT`
 * в точке входа города (`city_map_entry_point`), выставляет
 * `FIGURE_ACTION_1_IMMIGRANT_CREATED`, `immigrant_building_id = house->id`,
 * записывает id фигуры в `house->immigrant_figure_id`, ставит
 * `wait_ticks = 10 + (house->house_figure_generation_delay & 0x7f)` и
 * `migrant_num_people = num_people` (`void
 * figure_create_immigrant(building *house, int num_people)` из
 * `figuretype/migrant.h:7`; вызывается из
 * [com.bsl90.exp.julius.building.housePopulationCreateImmigrants]).
 *
 * Заглушка: реализация `figuretype/migrant.c` ещё не перенесена; no-op.
 * Последствие: иммигранты не создаются, `immigrantFigureId` дома не выставляется.
 *
 * @param house Дом-получатель иммигрантов
 * @param numPeople Число людей
 */
fun figureCreateImmigrant(house: Building, numPeople: Int) {
    // Заглушка: figuretype/migrant.c создаёт фигуру иммигранта.
}

/**
 * Создаёт эмигранта (`figure_create_emigrant`) — **заглушка**.
 *
 * Точный перенос: `figuretype/migrant.c:26` вызывает
 * `city_population_remove(num_people)`, уменьшает `house->house_population`
 * на [numPeople] (или обнуляет его и переводит дом на пустой участок через
 * `building_house_change_to_vacant_lot`), затем создаёт фигуру `FIGURE_EMIGRANT`
 * в точке дома с `FIGURE_ACTION_4_EMIGRANT_CREATED`, `wait_ticks = 0` и
 * `migrant_num_people = num_people` (`void
 * figure_create_emigrant(building *house, int num_people)` из
 * `figuretype/migrant.h:9`; вызывается из
 * [com.bsl90.exp.julius.building.housePopulationCreateEmigrants]).
 *
 * Заглушка: реализация `figuretype/migrant.c` ещё не перенесена; no-op.
 * Последствие: эмигранты не создаются, население дома не уменьшается.
 *
 * @param house Дом-отправитель эмигрантов
 * @param numPeople Число людей
 */
fun figureCreateEmigrant(house: Building, numPeople: Int) {
    // Заглушка: figuretype/migrant.c создаёт фигуру эмигранта.
}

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