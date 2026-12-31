package com.bsl90.exp.julius.game

/**
 * Сложность игры — файл-заглушка модуля `game/difficulty.c`
 * (+ `game/difficulty.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `game/difficulty.c` этот
 * файл дополняется реальными функциями (`difficulty_*`) на месте.
 *
 * Сейчас перенесены [difficultyAdjustMoney] и [difficultySentiment] — они
 * нужны модулю `city/data.c` (`city_data_init_scenario` и
 * `city_data_init_campaign_mission` пересчитывают казну, `city/data.c:43,49`)
 * и модулю `city/sentiment.c` (`city_sentiment_update`, `city/sentiment.c:179`).
 * Остальные 3 функции `game/difficulty.h:4–12` (`difficulty_starting_favor`,
 * `difficulty_adjust_enemies`, `difficulty_adjust_wolf_attack`) добавятся при
 * порте `game/difficulty.c`.
 */

/**
 * Базовое настроение города по выбранной сложности (`difficulty_sentiment`) —
 * **заглушка**.
 *
 * Точный перенос: `game/difficulty.c:24–27` возвращает
 * `data[setting_difficulty()].sentiment` — таблицу 80/70/60/50/40 для пяти
 * уровней сложности (`game/difficulty.c:11–17`;
 * `int difficulty_sentiment(void)` из `game/difficulty.h:6`; вызывается из
 * `city_sentiment_update`, `city/sentiment.c:179`).
 *
 * Заглушка: реализация `game/difficulty.c` ещё не перенесена; возвращает 50 —
 * настроение сложности по умолчанию `DIFFICULTY_HARD` (`game/settings.c:60`,
 * её значение sentiment 50, `difficulty.c:15`). Последствие: базовое
 * настроение всех домов 50 (`city_sentiment_update` — пустые дома получают
 * `10 + 50`, малый город — `50`) до переноса `game/difficulty.c`; ветка
 * `default_sentiment < 50` (фикс иммиграции) недостижима.
 *
 * @return Настроение сложности (пока всегда 50)
 */
fun difficultySentiment(): Int = 50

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