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

/**
 * Напускает порчу Марса на самую сильную легионную формацию
 * (`formation_legion_curse`) — **заглушка**.
 *
 * Точный перенос: `figure/formation_legion.c:269+` выбирает среди формаций
 * `1..6` (C-комментарий: «BUG assumes no legions beyond index 6») самую
 * тяжёлую легионную (`num_figures`, ×2 для `FIGURE_FORT_LEGIONARY`); если
 * найдена — отправляет figure-ов формации в
 * `FIGURE_ACTION_82_SOLDIER_RETURNING_TO_BARRACKS`
 * (C-комментарий: «BUG: last figure not cursed»), ставит
 * `cursed_by_mars = 96`, вызывает `formation_calculate_figures()` и
 * возвращает 1; иначе 0 (`int formation_legion_curse(void)` из
 * `figure/formation_legion.h:29`; вызывается из `city/gods.c:127` — большая
 * порча Марса).
 *
 * Заглушка: реализация `figure/formation_legion.c` ещё не перенесена;
 * возвращается 0 — «легионной формации нет». Последствие: большая порча
 * Марса всегда видит «нет военных» (`MESSAGE_WRATH_OF_MARS_NO_MILITARY`
 * вместо `MESSAGE_WRATH_OF_MARS` + вторжения).
 *
 * @return 1, если порча нашла легионную формацию (пока всегда 0)
 */
fun formationLegionCurse(): Int = 0

/**
 * Убивает солдат легионов в дальнем бою (`formation_legions_kill_in_distant_battle`)
 * — **заглушка**.
 *
 * Точный перенос: `figure/formation_legion.c:235–243` перебирает формации
 * `1..MAX_FORMATIONS - 1` и для каждой используемой легионной формации с
 * флагом `in_distant_battle` вызывает static `kill_soldiers(m,
 * kill_percentage)` — убивает указанную процентную долю солдат (`void
 * formation_legions_kill_in_distant_battle(int kill_percentage)` из
 * `figure/formation_legion.h:25`; вызывается из static-хелпера
 * `player_has_won` модуля `city/military.c` при каждом исходе дальней битвы).
 *
 * Заглушка: реализация `figure/formation_legion.c` ещё не перенесена; no-op.
 * Последствие: потери в дальней битве не начисляются до переноса
 * `figure/formation_legion.c`.
 *
 * @param killPercentage Процент убитых солдат
 */
fun formationLegionsKillInDistantBattle(killPercentage: Int) {
    // Заглушка: figure/formation_legion.c убивает солдат легионов в дальнем бою.
}

/**
 * Возвращает солдат легионов из дальнего боя
 * (`formation_legions_return_from_distant_battle`) — **заглушка**.
 *
 * Точный перенос: `figure/formation_legion.c:259–267` перебирает формации
 * `1..MAX_FORMATIONS - 1` и для каждой используемой легионной формации с
 * флагом `in_distant_battle` вызывает static `return_soldiers(m)`: сбрасывает
 * `in_distant_battle` и переводит живых figure-ов в action state
 * `FIGURE_ACTION_88_SOLDIER_RETURNING_FROM_DISTANT_BATTLE` (`void
 * formation_legions_return_from_distant_battle(void)` из
 * `figure/formation_legion.h:27`; вызывается из static-хелпера
 * `update_aftermath` модуля `city/military.c` при завершении возврата войск).
 *
 * Заглушка: реализация `figure/formation_legion.c` ещё не перенесена; no-op.
 * Последствие: солдаты визуально не возвращаются из дальнего боя до переноса
 * `figure/formation_legion.c`.
 */
fun formationLegionsReturnFromDistantBattle() {
    // Заглушка: figure/formation_legion.c возвращает солдат из дальнего боя.
}