package com.bsl90.exp.julius.scenario

/**
 * Вторжения сценария — файл-заглушка модуля `scenario/invasion.c`
 * (+ `scenario/invasion.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `scenario/invasion.c` этот
 * файл дополняется реальными функциями на месте. Сейчас перенесена только
 * [scenarioInvasionStartFromCaesar] — единственный вызов, нужный модулю
 * `city/emperor.c` (запуск вторжения Цезаря); остальные объявления
 * `scenario/invasion.h` добавятся по мере переноса их потребителей.
 */

/**
 * Запускает вторжение Цезаря заданного размера
 * (`scenario_invasion_start_from_caesar`) — **заглушка**.
 *
 * Точный перенос: `scenario/invasion.c:415–423` вызывает
 * `start_invasion(ENEMY_11_CAESAR, size, 0, FORMATION_ATTACK_BEST_BUILDINGS,
 * 24)` и при успехе (`grid_offset > 0`) публикует сообщение
 * `MESSAGE_CAESAR_ARMY_ATTACK` и возвращает 1; иначе 0 (`int
 * scenario_invasion_start_from_caesar(int size)` из
 * `scenario/invasion.h:17`; вызывается из
 * [com.bsl90.exp.julius.city.cityEmperorUpdate] — по истечении обратного
 * отсчёта `days_until_invasion`).
 *
 * Заглушка: реализация `scenario/invasion.c` ещё не перенесена (карта и
 * формации не портированы); всегда возвращается 0 — «вторжение не началось».
 * Последствие: вторжение Цезаря не стартует — обратный отсчёт обнуляется, но
 * состояние волны (`count`, `size`, `duration_day_countdown`) не выставляется.
 *
 * @param size Размер вторжения (число солдат)
 * @return 1, если вторжение началось (пока всегда 0)
 */
fun scenarioInvasionStartFromCaesar(size: Int): Int = 0

/**
 * Запускает вторжение варваров по миссии кампании Марса
 * (`scenario_invasion_start_from_mars`) — **заглушка**.
 *
 * Точный перенос: `scenario/invasion.c:398+` читает
 * `scenario_campaign_mission()`, при миссии `0..19` берёт
 * `LOCAL_UPRISING_NUM_ENEMIES[mission]` и вызывает
 * `start_invasion(ENEMY_0_BARBARIAN, amount, 8, FORMATION_ATTACK_FOOD_CHAIN,
 * 23)`; при nonzero `grid_offset` публикует `MESSAGE_LOCAL_UPRISING_MARS`
 * и возвращает 1; иначе 0 (`int scenario_invasion_start_from_mars(void)` из
 * `scenario/invasion.h:15`; вызывается из `city/gods.c:88,129` — малая и
 * большая порча Марса).
 *
 * Заглушка: реализация `scenario/invasion.c` ещё не перенесена (карта и
 * вторжения не портированы); всегда возвращается 0 — «вторжение не
 * началось». Последствие: малая/большая порча Марса всегда видит «нет
 * военных» (`MESSAGE_WRATH_OF_MARS_NO_MILITARY` / `MESSAGE_MARS_IS_UPSET`
 * не покрывается вторжением).
 *
 * @return 1, если вторжение началось (пока всегда 0)
 */
fun scenarioInvasionStartFromMars(): Int = 0