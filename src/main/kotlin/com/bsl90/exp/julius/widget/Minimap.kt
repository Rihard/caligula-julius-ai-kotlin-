package com.bsl90.exp.julius.widget

/**
 * Миникарта — файл-заглушка модуля `widget/minimap.c` (+ `widget/minimap.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `widget/minimap.c` этот
 * файл дополняется реальными функциями на месте.
 */

/**
 * Инвалидирует миникарту (`widget_minimap_invalidate`) — **заглушка**.
 *
 * Точный перенос: `widget/minimap.c:60–63` устанавливает
 * `data.refresh_requested = 1`.
 *
 * Заглушка: реализация `widget/minimap.c` ещё не перенесена; no-op.
 * Последствие: миникарта не инвалидируется при `cityViewInit`
 * (`city/View.kt`) — до переноса `widget/minimap.c`.
 */
fun widgetMinimapInvalidate() {
    // Заглушка: widget/minimap.c устанавливает флаг обновления миникарты.
}