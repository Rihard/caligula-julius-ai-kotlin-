package com.bsl90.exp.julius.city

/**
 * Предупреждения города — порт `city/warning.c` (+ `city/warning.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции показа предупреждений,
 * используемые портируемым кодом.
 */

/**
 * Тип предупреждения «достигнут лимит данных» (`WARNING_DATA_LIMIT_REACHED = 65`
 * из `city/warning.h`).
 */
const val WARNING_DATA_LIMIT_REACHED = 65

/**
 * Показывает предупреждение игроку (`city_warning_show`) — **заглушка**.
 *
 * Точный перенос: `city/warning.c` показывает текст предупреждения по типу
 * [type] (вызывается из [com.bsl90.exp.julius.building.buildingCreate] при
 * переполнении реестра зданий).
 *
 * Заглушка: реализация `city/warning.c` ещё не перенесена.
 *
 * @param type Тип предупреждения (например, [WARNING_DATA_LIMIT_REACHED])
 */
fun cityWarningShow(type: Int) {
    // Заглушка: city/warning.c показывает предупреждение по типу.
}