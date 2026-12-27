package com.bsl90.exp.julius.city

/**
 * Сообщения города — файл-заглушка модуля `city/message.c` (+ `city/message.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `city/message.c` этот файл
 * дополняется реальными функциями на месте (журнал сообщений, всплывающие
 * окна, очередь сообщений, звуки).
 */

/**
 * MESSAGE_ROAD_TO_ROME_BLOCKED = 80 — член C-enum `message_type`
 * (`city/message.h:107`) — сообщение «дорога в Рим заблокирована».
 *
 * Полный enum `message_type` (122 значения) не портирован: добавлено только
 * значение, используемое `building/destruction.c`
 * ([com.bsl90.exp.julius.building.buildingDestroyLastPlaced]).
 */
const val MESSAGE_ROAD_TO_ROME_BLOCKED = 80

/**
 * MESSAGE_WORKING_HIPPODROME = 109 — член C-enum `message_type`
 * (`city/message.h:135`) — сообщение «работает ипподром».
 *
 * Полный enum `message_type` (122 значения) не портирован: добавлены только
 * значения, используемые `building/figure.c`
 * ([com.bsl90.exp.julius.building.spawnFigureHippodrome]).
 */
const val MESSAGE_WORKING_HIPPODROME = 109

/**
 * MESSAGE_WORKING_COLOSSEUM = 110 — член C-enum `message_type`
 * (`city/message.h:136`) — сообщение «работает колизей».
 *
 * Полный enum `message_type` (122 значения) не портирован: добавлены только
 * значения, используемые `building/figure.c`
 * ([com.bsl90.exp.julius.building.spawnFigureColosseum]).
 */
const val MESSAGE_WORKING_COLOSSEUM = 110

/**
 * MESSAGE_FIRE = 12 — член C-enum `message_type`
 * (`city/message.h:40`) — сообщение «пожар».
 *
 * Полный enum `message_type` (122 значения) не портирован: добавлено только
 * значение, используемое `building/granary.c`
 * ([com.bsl90.exp.julius.building.buildingGranaryWarehouseCurse]).
 */
const val MESSAGE_FIRE = 12

/**
 * Публикует сообщение в журнал города (`city_message_post`) — **заглушка**.
 *
 * Точный перенос: `city/message.c:166` выделяет новый id сообщения
 * (`new_message_id`), увеличивает `total_messages`, записывает тип, год, месяц,
 * параметры и последовательность в журнал, при типе катастрофы/вторжения
 * выставляет `problem_count`, а затем показывает всплывающее окно, ставит
 * сообщение в очередь или воспроизводит звук
 * (`void city_message_post(int use_popup, int message_type, int param1,
 * int param2)` из `city/message.h:166`; вызывается из
 * [com.bsl90.exp.julius.building.buildingDestroyLastPlaced]).
 *
 * Заглушка: реализация `city/message.c` ещё не перенесена.
 * Последствие: сообщение не публикуется — журнал города не пополняется,
 * всплывающее окно и звук не показываются.
 *
 * @param usePopup Показывать ли всплывающее окно (1) или только журнал (0)
 * @param messageType Тип сообщения (`MESSAGE_*`)
 * @param param1 Первый параметр сообщения
 * @param param2 Второй параметр сообщения
 */
fun cityMessagePost(usePopup: Int, messageType: Int, param1: Int, param2: Int) {
    // Заглушка: city/message.c публикует сообщение в журнал города.
}

/**
 * Отключает звук следующего сообщения города
 * (`city_message_disable_sound_for_next_message`) — **заглушка**.
 *
 * Точный перенос: `city/message.c:151` обнуляет static-флаг:
 * `should_play_sound = 0;` (`void
 * city_message_disable_sound_for_next_message(void)` из
 * `city/message.h:162`; вызывается из
 * [com.bsl90.exp.julius.building.buildingGranaryWarehouseCurse] перед
 * сообщением `MESSAGE_FIRE` при проклятии складов).
 *
 * Заглушка: реализация `city/message.c` ещё не перенесена; no-op.
 * Последствие: следующее сообщение — пожар от проклятия зернохранилищ —
 * воспроизводится со звуком.
 */
fun cityMessageDisableSoundForNextMessage() {
    // Заглушка: city/message.c обнуляет should_play_sound.
}