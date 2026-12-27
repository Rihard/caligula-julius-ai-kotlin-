package com.bsl90.exp.julius.city

/**
 * Развлечения города — файл-заглушка модуля `city/entertainment.c` (+ `city/entertainment.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `city/entertainment.c` этот
 * файл дополняется реальными функциями на месте (расчёт представлений, зрелища,
 * сообщения о работающих venues).
 */

/**
 * Есть ли гонки на ипподроме (`city_entertainment_hippodrome_has_race`) — **заглушка**.
 *
 * Точный перенос: `city/entertainment.c:31` возвращает
 * `city_data.entertainment.hippodrome_has_race`
 * (`int city_entertainment_hippodrome_has_race(void)` из
 * `city/entertainment.h:10`; вызывается из
 * [com.bsl90.exp.julius.building.spawnFigureHippodrome]).
 *
 * Заглушка: реализация `city/entertainment.c` ещё не перенесена; возвращается
 * 0 — гонок нет. Последствие: ипподром всегда порождает мини-лошадей до
 * переноса `city/entertainment.c`.
 *
 * @return 1, если гонки идут (пока 0)
 */
fun cityEntertainmentHippodromeHasRace(): Int = 0

/**
 * Показывает сообщение «работает колизей» один раз за игру
 * (`city_entertainment_show_message_colosseum`) — **заглушка**.
 *
 * Точный перенос: `city/entertainment.c:117` проверяет флаг
 * `city_data.entertainment.colosseum_message_shown`: если не выставлен —
 * выставляет его и возвращает 1, иначе 0
 * (`int city_entertainment_show_message_colosseum(void)` из
 * `city/entertainment.h:16`; вызывается из
 * [com.bsl90.exp.julius.building.spawnFigureColosseum]).
 *
 * Заглушка: реализация `city/entertainment.c` ещё не перенесена; C в нетронутом
 * состоянии возвращает 1 и выставляет флаг; заглушка всегда возвращает 1, но
 * флаг не выставляет. Последствие: сообщение публикуется каждый такт, но
 * [cityMessagePost] — no-op до переноса `city/message.c`.
 *
 * @return 1, если сообщение нужно показать (пока всегда 1)
 */
fun cityEntertainmentShowMessageColosseum(): Int = 1

/**
 * Показывает сообщение «работает ипподром» один раз за игру
 * (`city_entertainment_show_message_hippodrome`) — **заглушка**.
 *
 * Точный перенос: `city/entertainment.c:127` — то же, что
 * [cityEntertainmentShowMessageColosseum], но для флага
 * `hippodrome_message_shown`
 * (`int city_entertainment_show_message_hippodrome(void)` из
 * `city/entertainment.h:18`; вызывается из
 * [com.bsl90.exp.julius.building.spawnFigureHippodrome]).
 *
 * Заглушка: аналогично [cityEntertainmentShowMessageColosseum]; возвращается 1,
 * флаг не выставляет. Последствие: сообщение публикуется каждый такт, но
 * [cityMessagePost] — no-op.
 *
 * @return 1, если сообщение нужно показать (пока всегда 1)
 */
fun cityEntertainmentShowMessageHippodrome(): Int = 1