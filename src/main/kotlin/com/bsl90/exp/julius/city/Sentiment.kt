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