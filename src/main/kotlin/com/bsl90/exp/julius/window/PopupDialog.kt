package com.bsl90.exp.julius.window

/**
 * Всплывающий диалог — файл-заглушка модуля `window/popup_dialog.c`
 * (+ `window/popup_dialog.h`). Первый файл пакета `window`.
 *
 * Один C-модуль — один Kotlin-файл: при переносе `window/popup_dialog.c`
 * этот файл дополняется реальными функциями на месте. Полный enum
 * `popup_dialog_type` (`window/popup_dialog.h:5–17`) не портируется — только
 * константы, читаемые портируемым кодом.
 */

/**
 * Тип диалога «удалить форт» (`POPUP_DIALOG_DELETE_FORT = 14`
 * из `window/popup_dialog.h:13`).
 */
const val POPUP_DIALOG_DELETE_FORT = 14

/**
 * Тип диалога «удалить мост» (`POPUP_DIALOG_DELETE_BRIDGE = 18`
 * из `window/popup_dialog.h:14`).
 */
const val POPUP_DIALOG_DELETE_BRIDGE = 18

/**
 * Показывает всплывающий диалог (`window_popup_dialog_show`) — **заглушка**.
 *
 * Точный перенос: `window/popup_dialog.c` инициализирует диалог типа [type]
 * с колбэком закрытия [closeFunc] и кнопками OK/Cancel при
 * [hasOkCancelButtons] != 0, затем показывает окно `WINDOW_POPUP_DIALOG`
 * (`window/popup_dialog.c:111–121`;
 * `void window_popup_dialog_show(popup_dialog_type type, void
 * (*close_func)(int accepted), int has_ok_cancel_buttons)` из
 * `window/popup_dialog.h:18–19`).
 *
 * Заглушка: реализация `window/popup_dialog.c` ещё не перенесена; диалог не
 * показывается и колбэк не вызывается. Последствие: диалоги подтверждения
 * форта/моста не показываются — но путь недостижим и без этого, т.к.
 * `mapBuildingAt` → 0 и `mapIsBridge` → 0.
 *
 * @param type Тип диалога (например, [POPUP_DIALOG_DELETE_FORT])
 * @param closeFunc Колбэк закрытия: `accepted` — 1 при OK, иначе отмена
 * @param hasOkCancelButtons Показывать ли кнопки OK/Cancel
 */
fun windowPopupDialogShow(type: Int, closeFunc: (Int) -> Unit, hasOkCancelButtons: Int) {
    // Заглушка: window/popup_dialog.c показывает модальный диалог.
}