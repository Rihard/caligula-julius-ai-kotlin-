package com.bsl90.exp.julius.scenario

/**
 * Критерии победы сценария — заглушки модуля `scenario/criteria.c`
 * (+ `scenario/criteria.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут 14 функций, которые используют
 * `city/ratings.c` (ветка milestone в `updateFavorRating`) и `city/victory.c`
 * (критерии победы). Остальные функции `scenario/criteria.h`
 * (`time_limit_years`, `survival_years`, `init_max_year`, сериализация)
 * добавятся при переносе модуля целиком.
 *
 * Общее последствие заглушек (все возвращают 0):
 * `scenarioCriteriaMilestoneYear(25) == 0 == gameTimeYear()` — ветка milestone
 * в [com.bsl90.exp.julius.city.updateFavorRating] срабатывает ежегодно; все
 * 5 `*Enabled()` = 0 → `bonus = 1` → `favor += 5` ежегодно до переноса
 * `scenario/criteria.c`.
 */

/**
 * Включён ли критерий населения (`scenario_criteria_population_enabled`) —
 * **заглушка**.
 *
 * Точный перенос: `scenario/criteria.c` возвращает
 * `scenario.win_criteria.population.enabled`
 * (`int scenario_criteria_population_enabled(void)` из
 * `scenario/criteria.h:6`; вызывается из `city/ratings.c:572` — в ветке
 * milestone рейтинга милости).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация, заполняется
 * `scenario/scenario.c` (не перенесён); возвращается 0 — «критерий
 * выключен». Последствие: в ветке milestone критерий населения не понижает
 * `bonus` до переноса `scenario/criteria.c`.
 *
 * @return 1, если критерий населения включён (пока всегда 0)
 */
fun scenarioCriteriaPopulationEnabled(): Int = 0

/**
 * Цель критерия населения (`scenario_criteria_population`) — **заглушка**.
 *
 * Точный перенос: `scenario/criteria.c` возвращает
 * `scenario.win_criteria.population.value`
 * (`int scenario_criteria_population(void)` из `scenario/criteria.h:7`;
 * вызывается из `city/ratings.c:574` — цель в ветке milestone рейтинга
 * милости).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация; возвращается 0.
 * Последствие: цель критерия не используется, пока `*Enabled()` = 0 и до
 * переноса `scenario/criteria.c`.
 *
 * @return Цель критерия населения (пока всегда 0)
 */
fun scenarioCriteriaPopulation(): Int = 0

/**
 * Включён ли критерий культуры (`scenario_criteria_culture_enabled`) —
 * **заглушка**.
 *
 * Точный перенос: `scenario/criteria.c` возвращает
 * `scenario.win_criteria.culture.enabled`
 * (`int scenario_criteria_culture_enabled(void)` из
 * `scenario/criteria.h:9`; вызывается из `city/ratings.c:552` — в ветке
 * milestone рейтинга милости).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация; возвращается 0 —
 * «критерий выключен». Последствие: в ветке milestone критерий культуры не
 * понижает `bonus` до переноса `scenario/criteria.c`.
 *
 * @return 1, если критерий культуры включён (пока всегда 0)
 */
fun scenarioCriteriaCultureEnabled(): Int = 0

/**
 * Цель критерия культуры (`scenario_criteria_culture`) — **заглушка**.
 *
 * Точный перенос: `scenario/criteria.c` возвращает
 * `scenario.win_criteria.culture.value`
 * (`int scenario_criteria_culture(void)` из `scenario/criteria.h:10`;
 * вызывается из `city/ratings.c:554` — цель в ветке milestone рейтинга
 * милости).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация; возвращается 0.
 * Последствие: цель не используется, пока `*Enabled()` = 0 и до переноса
 * `scenario/criteria.c`.
 *
 * @return Цель критерия культуры (пока всегда 0)
 */
fun scenarioCriteriaCulture(): Int = 0

/**
 * Включён ли критерий процветания (`scenario_criteria_prosperity_enabled`) —
 * **заглушка**.
 *
 * Точный перенос: `scenario/criteria.c` возвращает
 * `scenario.win_criteria.prosperity.enabled`
 * (`int scenario_criteria_prosperity_enabled(void)` из
 * `scenario/criteria.h:12`; вызывается из `city/ratings.c:557` — в ветке
 * milestone рейтинга милости).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация; возвращается 0 —
 * «критерий выключен». Последствие: в ветке milestone критерий процветания
 * не понижает `bonus` до переноса `scenario/criteria.c`.
 *
 * @return 1, если критерий процветания включён (пока всегда 0)
 */
fun scenarioCriteriaProsperityEnabled(): Int = 0

/**
 * Цель критерия процветания (`scenario_criteria_prosperity`) — **заглушка**.
 *
 * Точный перенос: `scenario/criteria.c` возвращает
 * `scenario.win_criteria.prosperity.value`
 * (`int scenario_criteria_prosperity(void)` из `scenario/criteria.h:13`;
 * вызывается из `city/ratings.c:559` — цель в ветке milestone рейтинга
 * милости).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация; возвращается 0.
 * Последствие: цель не используется, пока `*Enabled()` = 0 и до переноса
 * `scenario/criteria.c`.
 *
 * @return Цель критерия процветания (пока всегда 0)
 */
fun scenarioCriteriaProsperity(): Int = 0

/**
 * Включён ли критерий мира (`scenario_criteria_peace_enabled`) — **заглушка**.
 *
 * Точный перенос: `scenario/criteria.c` возвращает
 * `scenario.win_criteria.peace.enabled`
 * (`int scenario_criteria_peace_enabled(void)` из `scenario/criteria.h:15`;
 * вызывается из `city/ratings.c:562` — в ветке milestone рейтинга милости).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация; возвращается 0 —
 * «критерий выключен». Последствие: в ветке milestone критерий мира не
 * понижает `bonus` до переноса `scenario/criteria.c`.
 *
 * @return 1, если критерий мира включён (пока всегда 0)
 */
fun scenarioCriteriaPeaceEnabled(): Int = 0

/**
 * Цель критерия мира (`scenario_criteria_peace`) — **заглушка**.
 *
 * Точный перенос: `scenario/criteria.c` возвращает
 * `scenario.win_criteria.peace.value`
 * (`int scenario_criteria_peace(void)` из `scenario/criteria.h:16`;
 * вызывается из `city/ratings.c:564` — цель в ветке milestone рейтинга
 * милости).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация; возвращается 0.
 * Последствие: цель не используется, пока `*Enabled()` = 0 и до переноса
 * `scenario/criteria.c`.
 *
 * @return Цель критерия мира (пока всегда 0)
 */
fun scenarioCriteriaPeace(): Int = 0

/**
 * Включён ли критерий милости (`scenario_criteria_favor_enabled`) —
 * **заглушка**.
 *
 * Точный перенос: `scenario/criteria.c` возвращает
 * `scenario.win_criteria.favor.enabled`
 * (`int scenario_criteria_favor_enabled(void)` из `scenario/criteria.h:18`;
 * вызывается из `city/ratings.c:567` — в ветке milestone рейтинга милости).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация; возвращается 0 —
 * «критерий выключен». Последствие: в ветке milestone критерий милости не
 * понижает `bonus` до переноса `scenario/criteria.c`.
 *
 * @return 1, если критерий милости включён (пока всегда 0)
 */
fun scenarioCriteriaFavorEnabled(): Int = 0

/**
 * Цель критерия милости (`scenario_criteria_favor`) — **заглушка**.
 *
 * Точный перенос: `scenario/criteria.c` возвращает
 * `scenario.win_criteria.favor.value`
 * (`int scenario_criteria_favor(void)` из `scenario/criteria.h:19`;
 * вызывается из `city/ratings.c:569` — цель в ветке milestone рейтинга
 * милости).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация; возвращается 0.
 * Последствие: цель не используется, пока `*Enabled()` = 0 и до переноса
 * `scenario/criteria.c`.
 *
 * @return Цель критерия милости (пока всегда 0)
 */
fun scenarioCriteriaFavor(): Int = 0

/**
 * Год вехи сценария (`scenario_criteria_milestone_year`) — **заглушка**.
 *
 * Точный перенос: `scenario/criteria.c:77–85` — switch по [percentage]
 * (25/50/75) возвращает `scenario.start_year +
 * scenario.win_criteria.milestoneNN_year`, иначе 0
 * (`int scenario_criteria_milestone_year(int percentage)` из
 * `scenario/criteria.h:27`; вызывается из `city/ratings.c:541,543,545` —
 * определение года вехи в ветке milestone рейтинга милости).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация; возвращается 0 для
 * любого [percentage]. Последствие: вместе с `gameTimeYear()` (тоже 0) ветка
 * milestone в [com.bsl90.exp.julius.city.updateFavorRating] срабатывает
 * ежегодно до переноса `scenario/criteria.c`.
 *
 * @param percentage Процент вехи (25, 50 или 75)
 * @return Год вехи (пока всегда 0)
 */
fun scenarioCriteriaMilestoneYear(percentage: Int): Int = 0

/**
 * Включён ли критерий лимита времени (`scenario_criteria_time_limit_enabled`) —
 * **заглушка**.
 *
 * Точный перенос: `scenario/criteria.c:57–60` возвращает
 * `scenario.win_criteria.time_limit.enabled`
 * (`int scenario_criteria_time_limit_enabled(void)` из
 * `scenario/criteria.h:21`; вызывается из `city/victory.c:78,83` — ветка
 * лимита времени в `determine_victory_state`).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация, заполняется
 * `scenario/scenario.c` (не перенесён); возвращается 0 — «критерий
 * выключен». Последствие: ветка лимита времени в
 * [com.bsl90.exp.julius.city.determineVictoryState] не срабатывает.
 *
 * @return 1, если критерий лимита времени включён (пока всегда 0)
 */
fun scenarioCriteriaTimeLimitEnabled(): Int = 0

/**
 * Включён ли критерий выживания (`scenario_criteria_survival_enabled`) —
 * **заглушка**.
 *
 * Точный перенос: `scenario/criteria.c:67–70` возвращает
 * `scenario.win_criteria.survival_time.enabled`
 * (`int scenario_criteria_survival_enabled(void)` из
 * `scenario/criteria.h:24`; вызывается из `city/victory.c:78,85` — ветка
 * выживания в `determine_victory_state`).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация; возвращается 0 —
 * «критерий выключен». Последствие: ветка выживания в
 * [com.bsl90.exp.julius.city.determineVictoryState] не срабатывает.
 *
 * @return 1, если критерий выживания включён (пока всегда 0)
 */
fun scenarioCriteriaSurvivalEnabled(): Int = 0

/**
 * Максимальный год игры (`scenario_criteria_max_year`) — **заглушка**.
 *
 * Точный перенос: `scenario/criteria.c:102–105` возвращает статический глобал
 * `max_game_year` (`scenario/criteria.c:5`; заполняется
 * `scenario_criteria_init_max_year` из `scenario/criteria.h:29`;
 * `int scenario_criteria_max_year(void)` из `scenario/criteria.h:30`;
 * вызывается из `city/victory.c:82` — проверка лимита времени/выживания в
 * `determine_victory_state`).
 *
 * Заглушка: глобал `max_game_year` — нулевая инициализация; возвращается 0.
 * Последствие: `gameTimeYear() >= 0` всегда истина, но оба
 * `*Enabled()` = 0 — состояние победы не меняется.
 *
 * @return Максимальный год игры (пока всегда 0)
 */
fun scenarioCriteriaMaxYear(): Int = 0