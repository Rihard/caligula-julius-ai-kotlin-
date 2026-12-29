package com.bsl90.exp.julius.window

/**
 * Диалог сообщений — файл-заглушка модуля `window/message_dialog.c`
 * (+ `window/message_dialog.h`).
 *
 * Имя — по прецеденту [com.bsl90.exp.julius.window.windowPopupDialogShow]
 * (`window/popup_dialog.c` → `window/PopupDialog.kt`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `window/message_dialog.c`
 * этот файл дополняется реальными функциями на месте. Полный enum
 * `MESSAGE_DIALOG_*` (`window/message_dialog.h:5–31`) не портируется —
 * только нужные объявления.
 */

/**
 * Показывает диалог сообщения города (`window_message_dialog_show_city_message`)
 * — **заглушка**.
 *
 * Точный перенос: `window/message_dialog.c:647–652` вызывает
 * `set_city_message(year, month, param1, param2, message_advisor, use_popup)`
 * и затем `window_message_dialog_show(text_id, window_city_draw_all)`
 * (`void window_message_dialog_show_city_message(int text_id, int year, int
 * month, int param1, int param2, int message_advisor, int use_popup)` из
 * `window/message_dialog.h:33–34`; вызывается из `show_message_popup` модуля
 * `city/message.c` — `city/message.c:146–148`).
 *
 * Заглушка: реализация `window/message_dialog.c` ещё не перенесена; пустое
 * тело. Последствие: всплывающее окно сообщения города не показывается —
 * сообщение остаётся только в журнале (звук проигрывается).
 *
 * @param textId Идентификатор текста сообщения
 * @param year Год сообщения
 * @param month Месяц сообщения
 * @param param1 Первый параметр сообщения
 * @param param2 Второй параметр сообщения
 * @param messageAdvisor Советник сообщения (`MESSAGE_ADVISOR_*`)
 * @param usePopup Показывать ли всплывающее окно
 */
fun windowMessageDialogShowCityMessage(textId: Int, year: Int, month: Int, param1: Int, param2: Int, messageAdvisor: Int, usePopup: Int) {
    // Заглушка: window/message_dialog.c показывает диалог сообщения города.
}