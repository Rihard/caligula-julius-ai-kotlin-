package com.bsl90.exp.julius.core

/**
 * Журналирование — заглушки `core/log.h` (объявления — `core/log.h:15,23`).
 *
 * Реальная реализация — `core/log.c` (ещё не перенесён): C пишет сообщения
 * в игровой журнал. Последствие заглушек: сообщения журнала не пишутся
 * нигде (например, «No c3_model.txt file» и «Model loaded» в
 * [com.bsl90.exp.julius.building.ModelRegistry.modelLoad]).
 */

/**
 * Записывает информационное сообщение (`log_info`, `core/log.h:15`) —
 * **заглушка**.
 *
 * В C (`core/log.c`) пишет сообщение в игровой журнал. Последствие:
 * информационные сообщения не пишутся.
 *
 * @param msg Сообщение
 * @param paramStr Доп. информация (строка); в C — `const char *`, вызывается
 *   с `0` (NULL)
 * @param paramInt Доп. информация (целое)
 */
fun logInfo(msg: String, paramStr: String?, paramInt: Int) {
    // Заглушка: core/log.c пишет сообщение в игровой журнал.
}

/**
 * Записывает сообщение об ошибке (`log_error`, `core/log.h:23`) —
 * **заглушка**.
 *
 * В C (`core/log.c`) пишет сообщение в игровой журнал. Последствие:
 * сообщения об ошибках не пишутся (диагностика загрузки моделей отсутствует).
 *
 * @param msg Сообщение
 * @param paramStr Доп. информация (строка); в C — `const char *`, вызывается
 *   с `0` (NULL)
 * @param paramInt Доп. информация (целое)
 */
fun logError(msg: String, paramStr: String?, paramInt: Int) {
    // Заглушка: core/log.c пишет сообщение в игровой журнал.
}