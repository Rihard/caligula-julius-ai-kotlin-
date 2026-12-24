package com.bsl90.exp.julius.figure

import com.bsl90.exp.julius.building.Building

/**
 * Легионы фортов — порт `figure/formation_legion.c` (+ `figure/formation_legion.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции удаления легионов
 * фортов, используемые портируемым кодом.
 */

/**
 * Удаляет легион, сформированный в форте (`formation_legion_delete_for_fort`) — **заглушка**.
 *
 * Точный перенос: `figure/formation_legion.c` удаляет легион, сформированный
 * в форте [Building] (вызывается из
 * [com.bsl90.exp.julius.building.buildingClearRelatedData] при удалении
 * здания типа `BUILDING_FORT`).
 *
 * Заглушка: реализация `figure/formation_legion.c` ещё не перенесена.
 *
 * @param fort Здание форта
 */
fun formationLegionDeleteForFort(fort: Building) {
    // Заглушка: figure/formation_legion.c удаляет легион форта.
}

/**
 * Создаёт легион для форта (`formation_legion_create_for_fort`) — **заглушка**.
 *
 * Точный перенос: `figure/formation_legion.c` создаёт легион для форта
 * [Building] и возвращает идентификатор формации (`int
 * formation_legion_create_for_fort(building *fort)` из
 * `figure/formation_legion.h:7`; вызывается из
 * [com.bsl90.exp.julius.building.addFort] при размещении форта).
 *
 * Заглушка: реализация `figure/formation_legion.c` ещё не перенесена.
 * Последствие: у фортов `formationId = 0` до переноса `figure/formation_legion.c`.
 *
 * @param fort Здание форта
 * @return Идентификатор формации легиона (пока 0)
 */
fun formationLegionCreateForFort(fort: Building): Int = 0