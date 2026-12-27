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

/**
 * Обновляет статус рекрута легиона форта
 * (`formation_legion_update_recruit_status`) — **заглушка**.
 *
 * Точный перенос: `figure/formation_legion.c:57` сбрасывает
 * `legion_recruit_type`, проверяет `is_at_fort`/`cursed_by_mars`/полноту
 * формации и выбирает тип рекрута по `subtype.fort_figure_type`
 * (`void formation_legion_update_recruit_status(building *fort)` из
 * `figure/formation_legion.h:11`; вызывается из
 * [com.bsl90.exp.julius.building.buildingFigureGenerate] в ветке
 * `BUILDING_FORT`).
 *
 * Заглушка: реализация `figure/formation_legion.c` ещё не перенесена; статус
 * рекрута легиона не обновляется. Последствие: форт не обновляет тип рекрута
 * до переноса `figure/formation_legion.c`.
 *
 * @param fort Здание форта
 */
fun formationLegionUpdateRecruitStatus(fort: Building) {
    // Заглушка: figure/formation_legion.c обновляет статус рекрута легиона.
}