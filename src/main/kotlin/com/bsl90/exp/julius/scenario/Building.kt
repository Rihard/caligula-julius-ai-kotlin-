package com.bsl90.exp.julius.scenario

/**
 * Здания сценария — файл-заглушка модуля `scenario/building.c`
 * (+ `scenario/building.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `scenario/building.c` этот
 * файл дополняется реальными функциями на месте. Сейчас перенесена только
 * проверка сценарного разрешения типа здания — **заглушка** (D6).
 */

/**
 * Разрешено ли строительство здания сценарием (`scenario_building_allowed`) —
 * **заглушка**.
 *
 * Точный перенос: `scenario/building.c` проверяет, разрешён ли тип здания
 * [buildingType] в текущем сценарии (массив `allowed_buildings` из
 * `scenario/building.h:4`; вызывается из
 * [com.bsl90.exp.julius.building.buildingMenuUpdate] в правилах
 * `enableIfAllowed`/`enableNormal`).
 *
 * Заглушка: реализация `scenario/building.c` ещё не перенесена; всегда
 * возвращается 1 — «разрешено». Обоснование: C-дефолт сценария заполняет
 * `allowed_buildings[i] = 1` (`scenario/editor.c:50`), т.е. в нетронутом
 * сценарии разрешено всё. Последствие: сценарные ограничения меню
 * строительства не действуют — все типы из списков включаются (кроме
 * ресурсных отключений) до переноса `scenario/building.c`.
 *
 * @param buildingType Тип здания (значение enum
 *   [com.bsl90.exp.julius.building.BuildingType])
 * @return 1, если строительство разрешено (пока всегда 1)
 */
fun scenarioBuildingAllowed(buildingType: Int): Int = 1