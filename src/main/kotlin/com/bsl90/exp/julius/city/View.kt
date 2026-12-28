package com.bsl90.exp.julius.city

/**
 * Вид города (камера, ориентация) — порт `city/view.c` (+ `city/view.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции вида города,
 * используемые портируемым кодом.
 */

/**
 * Возвращает текущее направление вида города (`city_view_orientation`) — **заглушка**.
 *
 * Точный перенос: `city/view.c` возвращает текущее направление вида города
 * (`int city_view_orientation(void)` из `city/view.h:22`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionPlaceBuilding] для
 * корректировки `x`/`y` при повороте вида и из
 * [com.bsl90.exp.julius.building.addHippodrome] для выбора изображения
 * ипподрома).
 *
 * Заглушка: реализация `city/view.c` ещё не перенесена. Последствие:
 * корректировка `x`/`y` и выбор изображения ипподрома всегда выполняются
 * как для `DIR_0_TOP` (направление 0) до переноса `city/view.c`.
 *
 * @return Направление вида города (пока 0 — `DIR_0_TOP`)
 */
fun cityViewOrientation(): Int = 0

/**
 * Переводит камеру города на точку (`city_view_go_to_grid_offset`) —
 * **заглушка**.
 *
 * Точный перенос: `city/view.c` переводит вид города на клетку с смещением
 * [gridOffset] (`void city_view_go_to_grid_offset(int grid_offset)` из
 * `city/view.h:45`; вызывается из
 * [com.bsl90.exp.julius.building.buildingMaintenanceCheckRomeAccess] при
 * предупреждении «город в ловушке»).
 *
 * Заглушка: реализация `city/view.c` ещё не перенесена; пустое тело.
 * Последствие: камера не переводится на проблемную точку «города в ловушке».
 *
 * @param gridOffset Смещение клетки на сетке карты
 */
fun cityViewGoToGridOffset(gridOffset: Int) {
    // Заглушка: city/view.c переводит камеру на точку.
}