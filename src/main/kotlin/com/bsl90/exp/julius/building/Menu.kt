package com.bsl90.exp.julius.building

/**
 * Меню строительства — порт `building/menu.c` (+ `building/menu.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции меню строительства,
 * используемые портируемым кодом.
 */

/**
 * Обновляет меню строительства (`building_menu_update`) — **заглушка**.
 *
 * Точный перенос: `building/menu.c` обновляет меню строительства (`void
 * building_menu_update(void)` из `building/menu.h:30`; вызывается из
 * [com.bsl90.exp.julius.building.addToMap] в ветке `BUILDING_TRIUMPHAL_ARCH`
 * после постройки триумфальной арки).
 *
 * Заглушка: реализация `building/menu.c` ещё не перенесена. Последствие:
 * меню не обновляется после триумфальной арки до переноса `building/menu.c`.
 */
fun buildingMenuUpdate() {
    // Заглушка: building/menu.c обновляет меню строительства.
}