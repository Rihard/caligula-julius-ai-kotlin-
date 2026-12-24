package com.bsl90.exp.julius.building

/**
 * Предупреждения строительства — порт `building/construction_warning.c`
 * (+ `building/construction_warning.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции проверки
 * предупреждений размещения, используемые портируемым кодом.
 */

/**
 * Проверяет все предупреждения размещения (`building_construction_warning_check_all`) — **заглушка**.
 *
 * Точный перенос: `building/construction_warning.c` проверяет все
 * предупреждения размещения здания типа [type] в точке `(x, y)` размером
 * [size] (`void building_construction_warning_check_all(building_type type,
 * int x, int y, int size)` из `building/construction_warning.h:9`;
 * вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionPlaceBuilding] перед
 * созданием здания).
 *
 * Заглушка: реализация `building/construction_warning.c` ещё не перенесена.
 * Последствие: предупреждения не показываются до переноса
 * `building/construction_warning.c`.
 *
 * @param type Тип здания
 * @param x Координата X
 * @param y Координата Y
 * @param size Размер здания в клетках
 */
fun buildingConstructionWarningCheckAll(type: BuildingType, x: Int, y: Int, size: Int) {
    // Заглушка: building/construction_warning.c проверяет все предупреждения размещения.
}