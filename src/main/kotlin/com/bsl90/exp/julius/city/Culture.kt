package com.bsl90.exp.julius.city

/**
 * Культурные показатели города — **заглушка** модуля `city/culture.c`
 * (+ `city/culture.h`).
 *
 * Модуль `city/culture.c` в Kotlin не портирован: перенесено только одно
 * объявление, нужное [com.bsl90.exp.julius.building.HouseService] —
 * [cityCultureCoverageAverageEntertainment]. Остальные функции модуля
 * (`city_culture_update_coverage`, `city_culture_coverage_*`,
 * `city_culture_average_*`, `city_culture_calculate`, save/load) не перенесены.
 */

/**
 * Среднее развлечение города по покрытию зрелищ
 * (`city_culture_coverage_average_entertainment`, `city/culture.h:13`,
 * реализация `city/culture.c:45`) — **заглушка**.
 *
 * В C возвращает `(coverage.hippodrome + coverage.colosseum +
 * coverage.amphitheater + coverage.theater) / 4` из static-структуры
 * `coverage`, которую заполняет `city_culture_update_coverage`. Здесь всегда
 * возвращается 0 — значение, которое C вернул бы в нетронутом состоянии
 * (static-структура `coverage` инициализируется нулями до первого вызова
 * `city_culture_update_coverage`).
 *
 * Последствие: базовое развлечение дома в
 * [com.bsl90.exp.julius.building.houseServiceCalculateCultureAggregates]
 * равно `0 / 5 = 0` — `entertainment` считается только от бонусов зрелищ
 * до переноса `city/culture.c`.
 *
 * @return Среднее покрытие развлечений (всегда 0)
 */
fun cityCultureCoverageAverageEntertainment(): Int = 0