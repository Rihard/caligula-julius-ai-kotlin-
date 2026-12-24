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