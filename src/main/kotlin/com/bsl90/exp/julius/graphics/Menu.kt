package com.bsl90.exp.julius.graphics

/**
 * Верхнее меню — файл-владелец константы C-модуля `graphics/menu.c`
 * (+ `graphics/menu.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `graphics/menu.c` этот
 * файл дополняется реальными функциями на месте.
 */

/**
 * Высота верхнего меню в пикселях (`TOP_MENU_HEIGHT` из `graphics/menu.h:6`).
 *
 * Используется `setViewportWithSidebar`/`setViewportWithoutSidebar` модуля
 * вида (`city/View.kt`). Перенос константы, не заглушка — значение известно.
 */
const val TOP_MENU_HEIGHT = 24