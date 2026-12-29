package com.bsl90.exp.julius.scenario

/**
 * Дальняя битва — порт `scenario/distant_battle.c` (+ `scenario/distant_battle.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут геттеры месяцев пути армий
 * дальней битвы, используемые портируемым кодом. Первый файл пакета
 * `scenario` этого модуля (в пакете уже есть `Building.kt`, `Invasion.kt`,
 * `Property.kt`, `ScenarioMap.kt` — другие C-модули).
 */

/**
 * Возвращает месяцев в путь римскому войску (`scenario_distant_battle_roman_travel_months`)
 * — **заглушка**.
 *
 * Точный перенос: `scenario/distant_battle.c:17–20` возвращает поле
 * `scenario.empire.distant_battle_roman_travel_months` (`int
 * scenario_distant_battle_roman_travel_months(void)` из
 * `scenario/distant_battle.h:4`; поле заполняется
 * `scenario_distant_battle_set_roman_travel_months` из
 * `empire_object_init_*`; вызывается из
 * [com.bsl90.exp.julius.city.cityMilitaryDispatchToDistantBattle] и из
 * static-хелпера `updateTimeTraveled` модуля `city/military.c`).
 *
 * Заглушка: реализация `scenario/distant_battle.c` ещё не перенесена;
 * структура `scenario` в Kotlin не перенесена, возвращается 0 — значение
 * нетронутого состояния `scenario.empire.distant_battle_roman_travel_months`.
 * Последствие: `cityMilitaryDispatchToDistantBattle` устанавливает
 * `romanMonthsToTravelForth = 0` → `fightDistantBattle` всегда идёт в ветку
 * `MESSAGE_DISTANT_BATTLE_LOST_NO_TROOPS`; в `updateTimeTraveled` путь
 * римлян не считается до переноса `scenario/distant_battle.c`.
 *
 * @return Месяцев в путь римскому войску (пока 0)
 */
fun scenarioDistantBattleRomanTravelMonths(): Int = 0

/**
 * Возвращает месяцев в путь вражескому войску (`scenario_distant_battle_enemy_travel_months`)
 * — **заглушка**.
 *
 * Точный перенос: `scenario/distant_battle.c:22–25` возвращает поле
 * `scenario.empire.distant_battle_enemy_travel_months` (`int
 * scenario_distant_battle_enemy_travel_months(void)` из
 * `scenario/distant_battle.h:5`; поле заполняется
 * `scenario_distant_battle_set_enemy_travel_months` из
 * `empire_object_init_*`; вызывается из static-хелпера `updateTimeTraveled`
 * модуля `city/military.c`).
 *
 * Заглушка: реализация `scenario/distant_battle.c` ещё не перенесена;
 * структура `scenario` в Kotlin не перенесена, возвращается 0 — значение
 * нетронутого состояния `scenario.empire.distant_battle_enemy_travel_months`.
 * Последствие: в `updateTimeTraveled` ветка
 * `monthsUntilBattle < enemyTravelMonths` недостижима —
 * `enemyMonthsTraveled = 1` до переноса `scenario/distant_battle.c`.
 *
 * @return Месяцев в путь вражескому войску (пока 0)
 */
fun scenarioDistantBattleEnemyTravelMonths(): Int = 0