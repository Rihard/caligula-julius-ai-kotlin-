package com.bsl90.exp.julius.window

/**
 * Диалог победы — файл-заглушка модуля `window/victory_dialog.c`
 * (+ `window/victory_dialog.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `window/victory_dialog.c`
 * этот файл дополняется реальными функциями на месте (отрисовка и обработка
 * ввода окна победы).
 */

/**
 * Показывает окно победы (`window_victory_dialog_show`) — **заглушка**.
 *
 * Точный перенос: `window/victory_dialog.c:113–123` — собирает
 * [window_type] с типом `WINDOW_VICTORY_DIALOG` и обработчиками
 * `draw_background`/`draw_foreground`/`handle_input` и вызывает
 * `window_show`
 * (`void window_victory_dialog_show(void)` из `window/victory_dialog.h:4`;
 * вызывается из `city/victory.c:136` — при первой победе в
 * `city_victory_check`).
 *
 * Заглушка: окно победы не перенесено; no-op. Последствие: диалог победы
 * не показывается до переноса `window/victory_dialog.c`.
 */
fun windowVictoryDialogShow() {
    // Заглушка: window/victory_dialog.c показывает окно WINDOW_VICTORY_DIALOG.
}