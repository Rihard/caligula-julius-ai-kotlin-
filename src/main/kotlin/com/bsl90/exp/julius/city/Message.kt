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
 * MESSAGE_CAT_FIRE = 1 — член C-enum `message_category`
 * (`city/message.h:8`) — категория сообщений «пожар».
 *
 * Полный enum `message_category` (11 значений) не портирован: добавлены только
 * значения, используемые `building/maintenance.c`
 * ([com.bsl90.exp.julius.building.buildingMaintenanceCheckFireCollapse]).
 */
const val MESSAGE_CAT_FIRE = 1

/**
 * MESSAGE_CAT_COLLAPSE = 2 — член C-enum `message_category`
 * (`city/message.h:9`) — категория сообщений «обрушение».
 *
 * Полный enum `message_category` (11 значений) не портирован: добавлены только
 * значения, используемые `building/maintenance.c`
 * ([com.bsl90.exp.julius.building.buildingMaintenanceCheckFireCollapse]).
 */
const val MESSAGE_CAT_COLLAPSE = 2

/**
 * MESSAGE_COLLAPSED_BUILDING = 13 — член C-enum `message_type`
 * (`city/message.h:41`) — сообщение «обрушено здание».
 *
 * Полный enum `message_type` (122 значения) не портирован: добавлено только
 * значение, используемое `building/maintenance.c`
 * ([com.bsl90.exp.julius.building.buildingMaintenanceCheckFireCollapse]).
 */
const val MESSAGE_COLLAPSED_BUILDING = 13

/**
 * MESSAGE_ROAD_TO_ROME_OBSTRUCTED = 116 — член C-enum `message_type`
 * (`city/message.h:141`) — сообщение «дорога в Рим восстановлена после
 * блокировки».
 *
 * Полный enum `message_type` (122 значения) не портирован: добавлено только
 * значение, используемое `building/maintenance.c`
 * ([com.bsl90.exp.julius.building.buildingMaintenanceCheckRomeAccess]).
 */
const val MESSAGE_ROAD_TO_ROME_OBSTRUCTED = 116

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
 * MESSAGE_POPULATION_500 = 2 — член C-enum `message_type`
 * (`city/message.h:30`) — сообщение «население достигло 500».
 *
 * Полный enum `message_type` (122 значения) не портирован: добавлены только
 * значения, используемые `building/house_population.c`
 * ([com.bsl90.exp.julius.building.housePopulationUpdateMigration]).
 */
const val MESSAGE_POPULATION_500 = 2

/**
 * MESSAGE_POPULATION_1000 = 3 — член C-enum `message_type`
 * (`city/message.h:31`) — сообщение «население достигло 1000».
 *
 * Полный enum `message_type` (122 значения) не портирован: добавлены только
 * значения, используемые `building/house_population.c`
 * ([com.bsl90.exp.julius.building.housePopulationUpdateMigration]).
 */
const val MESSAGE_POPULATION_1000 = 3

/**
 * MESSAGE_POPULATION_2000 = 4 — член C-enum `message_type`
 * (`city/message.h:32`) — сообщение «население достигло 2000».
 *
 * Полный enum `message_type` (122 значения) не портирован: добавлены только
 * значения, используемые `building/house_population.c`
 * ([com.bsl90.exp.julius.building.housePopulationUpdateMigration]).
 */
const val MESSAGE_POPULATION_2000 = 4

/**
 * MESSAGE_POPULATION_3000 = 5 — член C-enum `message_type`
 * (`city/message.h:33`) — сообщение «население достигло 3000».
 *
 * Полный enum `message_type` (122 значения) не портирован: добавлены только
 * значения, используемые `building/house_population.c`
 * ([com.bsl90.exp.julius.building.housePopulationUpdateMigration]).
 */
const val MESSAGE_POPULATION_3000 = 5

/**
 * MESSAGE_POPULATION_5000 = 6 — член C-enum `message_type`
 * (`city/message.h:34`) — сообщение «население достигло 5000».
 *
 * Полный enum `message_type` (122 значения) не портирован: добавлены только
 * значения, используемые `building/house_population.c`
 * ([com.bsl90.exp.julius.building.housePopulationUpdateMigration]).
 */
const val MESSAGE_POPULATION_5000 = 6

/**
 * MESSAGE_POPULATION_10000 = 7 — член C-enum `message_type`
 * (`city/message.h:35`) — сообщение «население достигло 10000».
 *
 * Полный enum `message_type` (122 значения) не портирован: добавлены только
 * значения, используемые `building/house_population.c`
 * ([com.bsl90.exp.julius.building.housePopulationUpdateMigration]).
 */
const val MESSAGE_POPULATION_10000 = 7

/**
 * MESSAGE_POPULATION_15000 = 8 — член C-enum `message_type`
 * (`city/message.h:36`) — сообщение «население достигло 15000».
 *
 * Полный enum `message_type` (122 значения) не портирован: добавлены только
 * значения, используемые `building/house_population.c`
 * ([com.bsl90.exp.julius.building.housePopulationUpdateMigration]).
 */
const val MESSAGE_POPULATION_15000 = 8

/**
 * MESSAGE_POPULATION_20000 = 9 — член C-enum `message_type`
 * (`city/message.h:37`) — сообщение «население достигло 20000».
 *
 * Полный enum `message_type` (122 значения) не портирован: добавлены только
 * значения, используемые `building/house_population.c`
 * ([com.bsl90.exp.julius.building.housePopulationUpdateMigration]).
 */
const val MESSAGE_POPULATION_20000 = 9

/**
 * MESSAGE_POPULATION_25000 = 10 — член C-enum `message_type`
 * (`city/message.h:38`) — сообщение «население достигло 25000».
 *
 * Полный enum `message_type` (122 значения) не портирован: добавлены только
 * значения, используемые `building/house_population.c`
 * ([com.bsl90.exp.julius.building.housePopulationUpdateMigration]).
 */
const val MESSAGE_POPULATION_25000 = 10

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

/**
 * Отмечает показ сообщения о населении (`city_message_mark_population_shown`)
 * — **заглушка**.
 *
 * Точный перенос: `city/message.c:372` выбирает поле флага порога
 * (`data.population_shown.pop500` … `pop25000`) по значению [population]
 * (500, 1000, 2000, 3000, 5000, 10000, 15000, 20000, 25000; иначе возвращает
 * 0) и, если флаг ещё не выставлен, выставляет его и возвращает 1; иначе 0
 * (`int city_message_mark_population_shown(int population)` из
 * `city/message.h:188`; вызывается из
 * [com.bsl90.exp.julius.building.housePopulationUpdateMigration]).
 *
 * Заглушка: реализация `city/message.c` ещё не перенесена; всегда возвращает 1
 * («ещё не показывали» — значение нетронутого static-состояния).
 * Последствие: флаг порога не сохраняется, сообщение о пороге может
 * отправляться повторно; сейчас ветка мертва — [cityPopulation] возвращает 0.
 *
 * @param population Порог населения (500..25000)
 * @return 1, если сообщение ещё не показывалось (пока всегда 1)
 */
fun cityMessageMarkPopulationShown(population: Int): Int = 1

/**
 * Применяет звуковой интервал категории сообщений
 * (`city_message_apply_sound_interval`) — **заглушка**.
 *
 * Точный перенос: `city/message.c:156–164` сравнивает текущее время с
 * `data.last_sound_time[category]`: если с последнего звука категории прошло
 * ≤ 15000 мс — отключает звук следующего сообщения
 * ([cityMessageDisableSoundForNextMessage]), иначе запоминает время
 * (`void city_message_apply_sound_interval(message_category category)` из
 * `city/message.h:164`; вызывается из
 * [com.bsl90.exp.julius.building.collapseBuilding] и
 * [com.bsl90.exp.julius.building.fireBuilding] перед сообщением о
 * пожаре/обрушении).
 *
 * Заглушка: реализация `city/message.c` ещё не перенесена; пустое тело.
 * Последствие: звуковой интервал категории не настраивается — при частых
 * пожарах/обрушениях звук воспроизводится каждый раз.
 *
 * @param category Категория сообщения (`MESSAGE_CAT_*`)
 */
fun cityMessageApplySoundInterval(category: Int) {
    // Заглушка: city/message.c настраивает звуковой интервал категории.
}

/**
 * Публикует сообщение с задержкой всплывающего окна
 * (`city_message_post_with_popup_delay`) — **заглушка**.
 *
 * Точный перенос: `city/message.c:201–211` при `data.message_delay[category]
 * <= 0` выставляет `use_popup = 1` и задержку категории в 12 тиков, иначе
 * публикует без всплывающего окна; вызывает [cityMessagePost] и увеличивает
 * счётчик сообщений категории (`void
 * city_message_post_with_popup_delay(message_category category, int
 * message_type, int param1, short param2)` из `city/message.h:168`; C-параметр
 * `short param2` → `Int`; вызывается из
 * [com.bsl90.exp.julius.building.collapseBuilding] и
 * [com.bsl90.exp.julius.building.fireBuilding]).
 *
 * Заглушка: реализация `city/message.c` ещё не перенесена; пустое тело.
 * Последствие: сообщение о пожаре/обрушении не публикуется — журнал города не
 * пополняется, всплывающее окно не показывается.
 *
 * @param category Категория сообщения (`MESSAGE_CAT_*`)
 * @param messageType Тип сообщения (`MESSAGE_*`)
 * @param param1 Первый параметр сообщения (тип здания)
 * @param param2 Второй параметр сообщения (grid offset здания)
 */
fun cityMessagePostWithPopupDelay(category: Int, messageType: Int, param1: Int, param2: Int) {
    // Заглушка: city/message.c публикует сообщение с задержкой всплывающего окна.
}