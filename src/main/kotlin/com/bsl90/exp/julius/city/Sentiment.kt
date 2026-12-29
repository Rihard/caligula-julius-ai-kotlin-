package com.bsl90.exp.julius.city

/**
 * Настроение города (протестующие, преступники, счастье) — часть
 * `city/sentiment.c` (+ `city/sentiment.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `city/sentiment.c` этот файл
 * дополняется реальными функциями на месте. Сейчас перенесён только сброс
 * счётчиков протестующих/преступников — **заглушка**.
 */

/**
 * Сбрасывает счётчики протестующих и преступников
 * (`city_sentiment_reset_protesters_criminals`) — **заглушка**.
 *
 * Точный перенос: `city/sentiment.c:53–57` обнуляет счётчики
 * `city_data.sentiment.protesters` и `city_data.sentiment.criminals`
 * (`void city_sentiment_reset_protesters_criminals(void)` из
 * `city/sentiment.h:12`; вызывается из
 * [com.bsl90.exp.julius.building.buildingMaintenanceCheckFireCollapse] перед
 * суточной проверой пожара/обрушения).
 *
 * Заглушка: реализация `city/sentiment.c` ещё не перенесена; пустое тело.
 * Последствие: счётчики не сбрасываются перед суточной проверой — но и не
 * накапливаются, так как функции добавления протестующих/преступников ещё не
 * портированы (инертно всё настроение города).
 */
fun citySentimentResetProtestersCriminals() {
    // Заглушка: city/sentiment.c обнуляет счётчики протестующих/преступников.
}

/**
 * Изменяет настроение домов города на величину (`city_sentiment_change_happiness`)
 * — **заглушка**.
 *
 * Точный перенос: `city/sentiment.c:30–38` обходит здания `1..MAX_BUILDINGS − 1`
 * и у жилых в состоянии `BUILDING_STATE_IN_USE` (ненулевой `house_size`)
 * пересчитывает настроение дома с ограничением:
 * `house_happiness = calc_bound(house_happiness + amount, 0, 100)` (`void
 * city_sentiment_change_happiness(int amount)` из `city/sentiment.h:8`;
 * вызывается из `throwParty` — эффекты проведения фестиваля).
 *
 * Заглушка: реализация `city/sentiment.c` ещё не перенесена; no-op.
 * Последствие: настроение домов не меняется после фестиваля до переноса
 * `city/sentiment.c`.
 *
 * @param amount Изменение настроения домов (положительное или отрицательное)
 */
fun citySentimentChangeHappiness(amount: Int) {
    // Заглушка: city/sentiment.c меняет настроение домов на amount (0..100).
}

/**
 * Устанавливает потолок настроения домов города
 * (`city_sentiment_set_max_happiness`) — **заглушка**.
 *
 * Точный перенос: `city/sentiment.c:40–52` обходит здания `1..MAX_BUILDINGS − 1`
 * и у жилых в состоянии `BUILDING_STATE_IN_USE` (ненулевой `house_size`)
 * зажимает настроение дома сверху: если `house_happiness > max`, оно
 * становится равным `max`, затем `house_happiness = calc_bound(house_happiness,
 * 0, 100)` (`void city_sentiment_set_max_happiness(int max)` из
 * `city/sentiment.h:10`; вызывается из `city/gods.c:96,136` — малая порча
 * Венеры ставит потолок 50, большая — 40).
 *
 * Заглушка: реализация `city/sentiment.c` ещё не перенесена; no-op.
 * Последствие: порча Венеры не опускает потолок настроения домов —
 * [citySentimentChangeHappiness] с отрицательным `amount` не на что
 * действовать (настроение домов не меняется).
 *
 * @param max Новый потолок настроения домов
 */
fun citySentimentSetMaxHappiness(max: Int) {
    // Заглушка: city/sentiment.c зажимает house_happiness всех домов до max.
}

/**
 * Пересчитывает настроение всех домов города (`city_sentiment_update`) —
 * **заглушка**.
 *
 * Точный перенос: `city/sentiment.c:166+` вызывает
 * `city_population_check_consistency`, считает вклады настроения (налоги,
 * жалованье, занятость, палатки, еда) и проходит по всем зданиям
 * `1..MAX_BUILDINGS − 1`, пересчитывая `house_happiness` каждого дома
 * (`void city_sentiment_update(void)` из `city/sentiment.h:20`; вызывается
 * из `city/gods.c:99,146` — после малой и большой порчи Венеры).
 *
 * Заглушка: реализация `city/sentiment.c` ещё не перенесена; no-op.
 * Последствие: настроение домов не пересчитывается после порчи Венеры —
 * потолок настроения и [citySentimentChangeHappiness] не применяются.
 */
fun citySentimentUpdate() {
    // Заглушка: city/sentiment.c пересчитывает настроение всех домов города.
}