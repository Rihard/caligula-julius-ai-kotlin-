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
 * Тип предупреждения «нужно расчистить землю» (`WARNING_CLEAR_LAND_NEEDED = 2`
 * из `city/warning.h`).
 */
const val WARNING_CLEAR_LAND_NEEDED = 2

/**
 * Тип предупреждения «одна постройка этого типа» (`WARNING_ONE_BUILDING_OF_TYPE = 4`
 * из `city/warning.h`).
 */
const val WARNING_ONE_BUILDING_OF_TYPE = 4

/**
 * Тип предупреждения «нужен берег» (`WARNING_SHORE_NEEDED = 25`
 * из `city/warning.h`).
 */
const val WARNING_SHORE_NEEDED = 25

/**
 * Тип предупреждения «достигнут лимит легионов» (`WARNING_MAX_LEGIONS_REACHED = 52`
 * из `city/warning.h`).
 */
const val WARNING_MAX_LEGIONS_REACHED = 52

/**
 * Тип предупреждения «нужна открытая вода для дока» (`WARNING_DOCK_OPEN_WATER_NEEDED = 56`
 * из `city/warning.h`).
 */
const val WARNING_DOCK_OPEN_WATER_NEEDED = 56

/**
 * Тип предупреждения «люди на мосту» (`WARNING_PEOPLE_ON_BRIDGE = 55`
 * из `city/warning.h:50`).
 */
const val WARNING_PEOPLE_ON_BRIDGE = 55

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