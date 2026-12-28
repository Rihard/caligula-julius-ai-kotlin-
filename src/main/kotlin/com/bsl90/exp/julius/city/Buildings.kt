package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.Building

/**
 * Городские здания — порт `city/buildings.c` (+ `city/buildings.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции создания и удаления
 * городских зданий, используемые портируемым кодом.
 */

/**
 * Возвращает здание казарм города (`city_buildings_get_barracks`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` ищет в реестре зданий
 * ([com.bsl90.exp.julius.building.buildingGet]) здание с типом
 * `BUILDING_BARRACKS` и возвращает его идентификатор.
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена.
 *
 * @return Идентификатор здания казарм (пока 0)
 */
fun cityBuildingsGetBarracks(): Int = 0

/**
 * Удаляет сенат из городских зданий (`city_buildings_remove_senate`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` удаляет здание сената [Building]
 * из городских зданий.
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена.
 *
 * @param senate Здание сената
 */
fun cityBuildingsRemoveSenate(senate: Building) {
    // Заглушка: city/buildings.c удаляет сенат из городских зданий.
}

/**
 * Удаляет док из городских зданий (`city_buildings_remove_dock`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` удаляет здание дока из городских зданий.
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена.
 */
fun cityBuildingsRemoveDock() {
    // Заглушка: city/buildings.c удаляет док из городских зданий.
}

/**
 * Удаляет казарму из городских зданий (`city_buildings_remove_barracks`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` удаляет здание казарм [Building]
 * из городских зданий.
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена.
 *
 * @param barracks Здание казарм
 */
fun cityBuildingsRemoveBarracks(barracks: Building) {
    // Заглушка: city/buildings.c удаляет казарму из городских зданий.
}

/**
 * Удаляет распределительный центр из городских зданий
 * (`city_buildings_remove_distribution_center`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` удаляет здание распределительного центра
 * [Building] из городских зданий.
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена.
 *
 * @param center Здание распределительного центра
 */
fun cityBuildingsRemoveDistributionCenter(center: Building) {
    // Заглушка: city/buildings.c удаляет распределительный центр из городских зданий.
}

/**
 * Удаляет ипподром из городских зданий (`city_buildings_remove_hippodrome`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` удаляет здание ипподрома из городских зданий.
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена.
 */
fun cityBuildingsRemoveHippodrome() {
    // Заглушка: city/buildings.c удаляет ипподром из городских зданий.
}

/**
 * Неизвестное значение городских зданий (`city_buildings_unknown_value`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` возвращает неизвестное значение
 * (используется [com.bsl90.exp.julius.building.buildingCreate] для поля
 * `unknown_value` нового здания).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена.
 *
 * @return Неизвестное значение (пока 0)
 */
fun cityBuildingsUnknownValue(): Int = 0

/**
 * Возвращает, есть ли в городе сенат (`city_buildings_has_senate`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` возвращает 1, если в городе уже есть
 * сенат (`int city_buildings_has_senate(void)` из `city/buildings.h:6`;
 * вызывается из [com.bsl90.exp.julius.building.buildingConstructionPlaceBuilding]
 * в ветке `BUILDING_SENATE` для проверки уникальности).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена. Последствие:
 * проверка уникальности сената всегда проходит (0 — сената нет) до переноса
 * `city/buildings.c`.
 *
 * @return 1, если сенат есть (пока всегда 0)
 */
fun cityBuildingsHasSenate(): Int = 0

/**
 * Добавляет сенат в городские здания (`city_buildings_add_senate`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` добавляет здание сената [Building]
 * в городские здания (`void city_buildings_add_senate(building *senate)`
 * из `city/buildings.h:7`; вызывается из
 * [com.bsl90.exp.julius.building.addToMap] в ветке `BUILDING_SENATE`).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена. Последствие:
 * регистрация уникальных зданий не работает до переноса `city/buildings.c`.
 *
 * @param senate Здание сената
 */
fun cityBuildingsAddSenate(senate: Building) {
    // Заглушка: city/buildings.c добавляет сенат в городские здания.
}

/**
 * Добавляет казарму в городские здания (`city_buildings_add_barracks`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` добавляет здание казарм [Building]
 * в городские здания (`void city_buildings_add_barracks(building *barracks)`
 * из `city/buildings.h:10`; вызывается из
 * [com.bsl90.exp.julius.building.addToMap] в ветке `BUILDING_BARRACKS`).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена. Последствие:
 * регистрация уникальных зданий не работает до переноса `city/buildings.c`.
 *
 * @param barracks Здание казарм
 */
fun cityBuildingsAddBarracks(barracks: Building) {
    // Заглушка: city/buildings.c добавляет казарму в городские здания.
}

/**
 * Добавляет распределительный центр в городские здания
 * (`city_buildings_add_distribution_center`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` добавляет здание распределительного
 * центра [Building] в городские здания (`void
 * city_buildings_add_distribution_center(building *center)` из
 * `city/buildings.h:16`; вызывается из
 * [com.bsl90.exp.julius.building.addToMap] в ветке
 * `BUILDING_DISTRIBUTION_CENTER`).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена. Последствие:
 * регистрация уникальных зданий не работает до переноса `city/buildings.c`.
 *
 * @param center Здание распределительного центра
 */
fun cityBuildingsAddDistributionCenter(center: Building) {
    // Заглушка: city/buildings.c добавляет распределительный центр в городские здания.
}

/**
 * Возвращает, есть ли в городе ипподром (`city_buildings_has_hippodrome`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` возвращает 1, если в городе уже есть
 * ипподром (`int city_buildings_has_hippodrome(void)` из `city/buildings.h:22`;
 * вызывается из [com.bsl90.exp.julius.building.buildingConstructionPlaceBuilding]
 * в ветке `BUILDING_HIPPODROME` для проверки уникальности).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена. Последствие:
 * проверка уникальности ипподрома всегда проходит (0 — ипподрома нет) до
 * переноса `city/buildings.c`.
 *
 * @return 1, если ипподром есть (пока всегда 0)
 */
fun cityBuildingsHasHippodrome(): Int = 0

/**
 * Добавляет ипподром в городские здания (`city_buildings_add_hippodrome`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` добавляет здание ипподрома в городские
 * здания (`void city_buildings_add_hippodrome(void)` из `city/buildings.h:23`;
 * вызывается из [com.bsl90.exp.julius.building.addToMap] в ветке
 * `BUILDING_HIPPODROME`).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена. Последствие:
 * регистрация уникальных зданий не работает до переноса `city/buildings.c`.
 */
fun cityBuildingsAddHippodrome() {
    // Заглушка: city/buildings.c добавляет ипподром в городские здания.
}

/**
 * Доступна ли постройка триумфальной арки (`city_buildings_triumphal_arch_available`) —
 * **заглушка**.
 *
 * Точный перенос: `city/buildings.c:112–115` сравнивает
 * `city_data.building.triumphal_arches_available >
 * triumphal_arches_placed` — есть ли незастроенная заработанная арка
 * (`int city_buildings_triumphal_arch_available(void)` из
 * `city/buildings.h:26`; вызывается из
 * [com.bsl90.exp.julius.building.buildingMenuUpdate] в правиле `enableNormal`).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена; возвращается 0 —
 * «арок нет» (конвенция «заглушка = нейтральный ноль», как
 * [cityBuildingsHasSenate]). Последствие: пункт `TRIUMPHAL_ARCH` выключен в
 * меню строительства до переноса `city/buildings.c`.
 *
 * @return 1, если арка доступна (пока всегда 0)
 */
fun cityBuildingsTriumphalArchAvailable(): Int = 0

/**
 * Строит триумфальную арку (`city_buildings_build_triumphal_arch`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` строит триумфальную арку (`void
 * city_buildings_build_triumphal_arch(void)` из `city/buildings.h:28`;
 * вызывается из [com.bsl90.exp.julius.building.addToMap] в ветке
 * `BUILDING_TRIUMPHAL_ARCH`).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена. Последствие:
 * триумфальная арка не строится до переноса `city/buildings.c`.
 */
fun cityBuildingsBuildTriumphalArch() {
    // Заглушка: city/buildings.c строит триумфальную арку.
}

/**
 * Добавляет док в городские здания (`city_buildings_add_dock`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` добавляет здание дока в городские
 * здания (`void city_buildings_add_dock(void)` из `city/buildings.h:30`;
 * вызывается из [com.bsl90.exp.julius.building.addToMap] в ветке
 * `BUILDING_DOCK`).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена. Последствие:
 * регистрация уникальных зданий не работает до переноса `city/buildings.c`.
 */
fun cityBuildingsAddDock() {
    // Заглушка: city/buildings.c добавляет док в городские здания.
}

/**
 * Проверяет наличие распределительного центра (`city_buildings_has_distribution_center`) —
 * **заглушка**.
 *
 * Точный перенос: `city/buildings.c` возвращает 1, если в городе есть
 * распределительный центр (`int city_buildings_has_distribution_center(void)`
 * из `city/buildings.h:15`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionUpdate] в ветке
 * `BUILDING_DISTRIBUTION_CENTER` для проверки уникальности).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена; всегда
 * возвращается 0 — «центра нет» (значение нетронутого города). Последствие:
 * распределительный центр размечается как строящийся даже при уже
 * существующем.
 *
 * @return 1, если распределительный центр есть (пока всегда 0)
 */
fun cityBuildingsHasDistributionCenter(): Int = 0

/**
 * Записывает идентификатор казармы города (`city_buildings_set_barracks`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c:56` пишет [buildingId] в
 * `city_data.building.barracks_building_id` (`void
 * city_buildings_set_barracks(int building_id)` из `city/buildings.h:13`;
 * вызывается из [com.bsl90.exp.julius.building.buildingCountUpdate] в ветке
 * `BUILDING_BARRACKS`).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена; пустое тело.
 * Последствие: id казармы города не записывается — потребитель
 * [cityBuildingsGetBarracks] (тоже заглушка) вернёт 0 до переноса
 * `city/buildings.c`.
 *
 * @param buildingId Идентификатор здания казарм
 */
fun cityBuildingsSetBarracks(buildingId: Int) {
    // Заглушка: city/buildings.c пишет id казармы в city_data.building.barracks_building_id.
}

/**
 * Сбрасывает счётчики работающих причалов и доков
 * (`city_buildings_reset_dock_wharf_counters`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c:137` обнуляет счётчик работающих причалов
 * `working_wharfs`, счётчик запрошенных лодок верфей `shipyard_boats_requested`,
 * массив id работающих доков `working_dock_ids` (8 ячеек) и счётчик работающих
 * доков `working_docks` (`void
 * city_buildings_reset_dock_wharf_counters(void)` из `city/buildings.h:33`;
 * вызывается из [com.bsl90.exp.julius.building.buildingCountUpdate] в начале
 * пересчёта).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена; пустое тело.
 * Последствие: счётчики не обнуляются — но и не накапливаются, так как
 * [cityBuildingsAddWorkingWharf] и [cityBuildingsAddWorkingDock] тоже
 * заглушки (инертны все четыре счётчика `city_data.building`).
 */
fun cityBuildingsResetDockWharfCounters() {
    // Заглушка: city/buildings.c обнуляет счётчики работающих причалов/доков и запрошенных лодок.
}

/**
 * Учитывает работающий причал (`city_buildings_add_working_wharf`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c:147` увеличивает счётчик работающих причалов
 * `working_wharfs` и, если [needsFishingBoat] истинен, счётчик запрошенных лодок
 * верфей `shipyard_boats_requested` (`void
 * city_buildings_add_working_wharf(int needs_fishing_boat)` из
 * `city/buildings.h:34`; вызывается из
 * [com.bsl90.exp.julius.building.buildingCountUpdate] в ветке `BUILDING_WHARF`).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена; пустое тело.
 * Последствие: счётчик работающих причалов не растёт до переноса
 * `city/buildings.c`.
 *
 * @param needsFishingBoat 1, если у причала нет своей рыболовной лодки
 *   (нужна лодка с верфи)
 */
fun cityBuildingsAddWorkingWharf(needsFishingBoat: Int) {
    // Заглушка: city/buildings.c увеличивает счётчик работающих причалов,
    // при флаге — счётчик запрошенных лодок верфей.
}

/**
 * Учитывает работающий док (`city_buildings_add_working_dock`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c:155` пишет [buildingId] в массив id
 * работающих доков `working_dock_ids` (если счётчик `working_docks` < 10) и
 * увеличивает счётчик работающих доков (`void
 * city_buildings_add_working_dock(int building_id)` из `city/buildings.h:35`;
 * вызывается из [com.bsl90.exp.julius.building.buildingCountUpdate] в ветке
 * `BUILDING_DOCK`).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена; пустое тело.
 * Последствие: счётчик работающих доков не растёт до переноса
 * `city/buildings.c`.
 *
 * @param buildingId Идентификатор работающего дока
 */
fun cityBuildingsAddWorkingDock(buildingId: Int) {
    // Заглушка: city/buildings.c пишет id работающего дока в массив (лимит 10)
    // и увеличивает счётчик работающих доков.
}

/**
 * Возвращает, есть ли в городе работающий док
 * (`city_buildings_has_working_dock`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c:173–176` возвращает
 * `city_data.building.working_docks > 0` (`int
 * city_buildings_has_working_dock(void)` из `city/buildings.h:38`;
 * вызывается из [com.bsl90.exp.julius.building.buildingDockGetFreeDestination]
 * и [com.bsl90.exp.julius.building.buildingDockGetQueueDestination]).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена; всегда
 * возвращается 0 — работающих доков нет (счётчик `working_docks` не
 * отслеживается: [cityBuildingsAddWorkingDock] — существующая заглушка с
 * пустым телом). Последствие: подбор причала/очереди возвращает 0 сразу до
 * переноса `city/buildings.c`.
 *
 * @return 1, если работающий док есть (пока всегда 0)
 */
fun cityBuildingsHasWorkingDock(): Int = 0

/**
 * Возвращает идентификатор работающего дока по индексу
 * (`city_buildings_get_working_dock`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c:178–181` возвращает
 * `city_data.building.working_dock_ids[index]` (`int
 * city_buildings_get_working_dock(int index)` из `city/buildings.h:39`;
 * вызывается из [com.bsl90.exp.julius.building.buildingDockGetFreeDestination]
 * и [com.bsl90.exp.julius.building.buildingDockGetQueueDestination]).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена; всегда
 * возвращается 0 — идентификатор работающего дока не найден (массив
 * `working_dock_ids` не заполняется). Последствие: цикл подбора дока по
 * индексам 0–9 пропускает все слоты.
 *
 * @param index Индекс работающего дока (0–9)
 * @return Идентификатор работающего дока (пока всегда 0)
 */
fun cityBuildingsGetWorkingDock(index: Int): Int = 0

/**
 * Выставляет флаг работающего миссионерского поста
 * (`city_buildings_set_mission_post_operational`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c:200` выставляет
 * `city_data.building.mission_post_operational = 1`
 * (`void city_buildings_set_mission_post_operational(void)` из
 * `city/buildings.h:45`; вызывается из
 * [com.bsl90.exp.julius.building.spawnFigureMissionPost]).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена; флаг не выставлен.
 * Последствие: [cityBuildingsIsMissionPostOperational] всегда 0 — торговец
 * туземцев не порождается.
 */
fun cityBuildingsSetMissionPostOperational() {
    // Заглушка: city/buildings.c выставляет флаг работающего поста.
}

/**
 * Проверяет, работает ли миссионерский пост
 * (`city_buildings_is_mission_post_operational`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c:195` возвращает
 * `city_data.building.mission_post_operational > 0`
 * (`int city_buildings_is_mission_post_operational(void)` из
 * `city/buildings.h:44`; вызывается из
 * [com.bsl90.exp.julius.building.spawnFigureNativeMeeting]).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена; возвращается 0 —
 * пост не работает. Последствие: торговец туземцев не порождается до переноса
 * `city/buildings.c`.
 *
 * @return 1, если пост работает (пока 0)
 */
fun cityBuildingsIsMissionPostOperational(): Int = 0

/**
 * Возвращает идентификатор торгового центра города
 * (`city_buildings_get_trade_center`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` возвращает
 * `city_data.building.trade_center_building_id` — идентификатор торгового
 * центра (`int city_buildings_get_trade_center(void)` из
 * `city/buildings.h:19`; вызывается из
 * [com.bsl90.exp.julius.building.buildingMaintenanceCheckRomeAccess] в ветке
 * `BUILDING_WAREHOUSE`).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена; всегда
 * возвращается 0 — «торгового центра нет» (значение нетронутого
 * `city_data.building`). Последствие: [cityBuildingsSetTradeCenter] (тоже
 * заглушка) не запоминает центр — `checkRomeAccess` каждый раз назначает
 * текущий склад центром.
 *
 * @return Идентификатор торгового центра (пока 0)
 */
fun cityBuildingsGetTradeCenter(): Int = 0

/**
 * Записывает идентификатор торгового центра города
 * (`city_buildings_set_trade_center`) — **заглушка**.
 *
 * Точный перенос: `city/buildings.c` пишет [buildingId] в
 * `city_data.building.trade_center_building_id` (`void
 * city_buildings_set_trade_center(int building_id)` из
 * `city/buildings.h:20`; вызывается из
 * [com.bsl90.exp.julius.building.buildingMaintenanceCheckRomeAccess] в ветке
 * `BUILDING_WAREHOUSE` при отсутствии торгового центра).
 *
 * Заглушка: реализация `city/buildings.c` ещё не перенесена; пустое тело.
 * Последствие: торговый центр не запоминается —
 * [cityBuildingsGetTradeCenter] (тоже заглушка) всегда возвращает 0,
 * `checkRomeAccess` каждый раз назначает текущий склад центром.
 *
 * @param buildingId Идентификатор здания торгового центра
 */
fun cityBuildingsSetTradeCenter(buildingId: Int) {
    // Заглушка: city/buildings.c пишет id торгового центра в city_data.building.
}