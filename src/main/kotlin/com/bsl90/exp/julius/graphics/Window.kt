package com.bsl90.exp.julius.graphics

/**
 * Окно — файл-заглушка модуля `graphics/window.c` (+ `graphics/window.h`).
 * Первый файл пакета `graphics`.
 *
 * Один C-модуль — один Kotlin-файл: при переносе `graphics/window.c` этот
 * файл дополняется реальными функциями на месте.
 */

/**
 * Немедленно инвалидирует окно (`window_invalidate`) — **заглушка**.
 *
 * Точный перенос: `graphics/window.c` выполняет
 * `data.refresh_immediate = 1; data.refresh_on_draw = 1` — полное обновление
 * экрана перед продолжением (`graphics/window.c:52–56`;
 * `graphics/window.h:91`).
 *
 * Заглушка: реализация `graphics/window.c` ещё не перенесена. Последствие:
 * экран не перерисовывается после очистки земли (`clearLandConfirmed`).
 */
fun windowInvalidate() {
    // Заглушка: graphics/window.c инвалидирует окно.
}