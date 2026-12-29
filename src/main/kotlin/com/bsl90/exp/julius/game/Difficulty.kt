package com.bsl90.exp.julius.game

/**
 * Сложность игры — файл-заглушка модуля `game/difficulty.c`
 * (+ `game/difficulty.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `game/difficulty.c` этот
 * файл дополняется реальными функциями (`difficulty_*`) на месте.
 *
 * Сейчас перенесена только [difficultyAdjustMoney] — она нужна модулю
 * `city/data.c` (`city_data_init_scenario` и `city_data_init_campaign_mission`
 * пересчитывают казну, `city/data.c:43,49`). Остальные 4 функции
 * `game/difficulty.h:4–12` (`difficulty_starting_favor`,
 * `difficulty_sentiment`, `difficulty_adjust_enemies`,
 * `difficulty_adjust_wolf_attack`) добавятся при порте `game/difficulty.c`.
 */

/**
 * Корректирует сумму денег под выбранную сложность
 * (`difficulty_adjust_money`) — **заглушка**.
 *
 * Точный перенос: `game/difficulty.c:29–32` возвращает
 * `calc_adjust_with_percentage(money, data[setting_difficulty()].money)` —
 * умножает [money] на процент сложности (300/200/150/100/75 для пяти уровней
 * сложности) (`int difficulty_adjust_money(int money)` из
 * `game/difficulty.h:8`; вызывается из `city_data_init_scenario` и
 * `city_data_init_campaign_mission`, `city/data.c:43,49`).
 *
 * Заглушка: реализация `game/difficulty.c` ещё не перенесена; возвращает
 * [money] как есть — сложность по умолчанию `DIFFICULTY_HARD`
 * (`game/settings.c:60`), её процент денег 100 (`difficulty.c:17`), т.е.
 * `calc_adjust_with_percentage` — тождество. Последствие: до порта модуля
 * казна ([com.bsl90.exp.julius.city.cityDataInitScenario]) без поправки на
 * сложность.
 *
 * @param money Сумма денег до корректировки
 * @return Сумма денег, умноженная на процент сложности (пока без изменения)
 */
fun difficultyAdjustMoney(money: Int): Int = money