package com.bsl90.exp.julius.city

/**
 * Константы города — порт header-only модуля `city/constants.h`.
 *
 * Один C-модуль — один Kotlin-файл: здесь живут константы города,
 * используемые портируемым кодом. Остальные члены enum (`TRADE_STATUS_NONE`,
 * `TRADE_STATUS_EXPORT`, `festival_size`, `god_type` и т.д.) будут добавлены
 * при переносе соответствующих модулей.
 */

/**
 * Статус торговли «импорт» (`TRADE_STATUS_IMPORT = 1` — позиция в enum
 * `resource_trade_status` из `city/constants.h:55`).
 *
 * В C это член enum `resource_trade_status`; остальные члены
 * (`TRADE_STATUS_NONE = 0`, `TRADE_STATUS_EXPORT = 2`) будут добавлены при
 * переносе модулей-потребителей.
 */
const val TRADE_STATUS_IMPORT = 1