package com.bsl90.exp.julius.map

/**
 * Фигуры на карте — первый файл C-модуля `map/figure.c` (+ `map/figure.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции сетки фигур,
 * используемые портируемым кодом. Имя файла — по прецеденту
 * [com.bsl90.exp.julius.map.MapBuilding]/`MapImage`: модули пакета `map` с
 * префиксом `Map`, чтобы не путать с одноимёнными модулями других пакетов
 * (`figure/figure.c` → `figure/Figure.kt`).
 */

/**
 * Проверяет наличие фигуры в клетке (`map_has_figure_at`) — **заглушка**.
 *
 * Точный перенос: `map/figure.c:7–10` возвращает
 * `map_grid_is_valid_offset(grid_offset) && figures.items[grid_offset] > 0`
 * — проверка статической сетки фигур `grid_u16 figures` (`int
 * map_has_figure_at(int grid_offset)` из `map/figure.h:19`; вызывается из
 * [com.bsl90.exp.julius.building.buildingDockGetQueueDestination] для
 * проверки занятости позиций очереди дока).
 *
 * Заглушка: реализация `map/figure.c` ещё не перенесена; всегда
 * возвращается 0 — «в клетке нет фигуры» (сетка `figures` в нетронутом
 * состоянии zeroes). Последствие: первая позиция очереди всегда свободна —
 * [com.bsl90.exp.julius.building.buildingDockGetQueueDestination] вернёт
 * первый попавшийся работающий док без проверки занятости.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @return 1, если в клетке есть фигура (пока всегда 0)
 */
fun mapHasFigureAt(gridOffset: Int): Int = 0