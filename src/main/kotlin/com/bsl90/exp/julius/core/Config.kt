package com.bsl90.exp.julius.core

/**
 * Конфигурация — файл-заглушка модуля `core/config.c` (+ `core/config.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `core/config.c` этот файл
 * дополняется реальными функциями на месте. Полный enum `config_key`
 * (`core/config.h:6–26`, `CONFIG_MAX_ENTRIES` записей) не портируется —
 * только константы, читаемые портируемым кодом.
 */

/**
 * Ключ настройки «фикс бага иммиграции»
 * (`CONFIG_GP_FIX_IMMIGRATION_BUG`) — позиция в enum `config_key`
 * (`original/src/core/config.h:7`): 1-й элемент, значение 0.
 */
const val CONFIG_GP_FIX_IMMIGRATION_BUG = 0

/**
 * Ключ настройки «фикс призраков 100 лет»
 * (`CONFIG_GP_FIX_100_YEAR_GHOSTS`) — позиция в enum `config_key`
 * (`original/src/core/config.h:8`): 2-й элемент, значение 1
 * (`CONFIG_GP_FIX_IMMIGRATION_BUG = 0`).
 */
const val CONFIG_GP_FIX_100_YEAR_GHOSTS = 1

/**
 * Ключ настройки «визуальная обратная связь при удалении»
 * (`CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE`) — позиция в enum `config_key`
 * (`original/src/core/config.h:17`): 11-й элемент, значение 10.
 */
const val CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE = 10

/**
 * Ключ настройки «разрешить циклические храмы»
 * (`CONFIG_UI_ALLOW_CYCLING_TEMPLES`) — позиция в enum `config_key`
 * (`original/src/core/config.h:18`): 12-й элемент, значение 11.
 */
const val CONFIG_UI_ALLOW_CYCLING_TEMPLES = 11

/**
 * Ключ настройки «показывать размер строительства»
 * (`CONFIG_UI_SHOW_CONSTRUCTION_SIZE`) — позиция в enum `config_key`
 * (`original/src/core/config.h:6–25`): 14-й элемент, значение 13.
 */
const val CONFIG_UI_SHOW_CONSTRUCTION_SIZE = 13

/**
 * Возвращает целочисленное значение настройки (`config_get`) — **заглушка**.
 *
 * Точный перенос: `core/config.c` возвращает значение integer-настройки по
 * ключу [key] из хранилища конфигурации (`int config_get(config_key key)`
 * из `core/config.h:47`).
 *
 * Заглушка: реализация `core/config.c` ещё не перенесена; всегда возвращается
 * 0 — «настройка выключена». Последствие: визуальная обратная связь удаления
 * всегда выключена — ветка `measure_only && visual_feedback` в
 * [com.bsl90.exp.julius.building.clearLandConfirmed] недостижима.
 *
 * @param key Ключ настройки (например, [CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE])
 * @return Значение настройки (пока всегда 0)
 */
fun configGet(key: Int): Int = 0