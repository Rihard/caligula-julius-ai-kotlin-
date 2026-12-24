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