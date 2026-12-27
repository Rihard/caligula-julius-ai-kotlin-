package com.bsl90.exp.julius.building

/**
 * Рынки — файл-заглушка модуля `building/market.c` (+ `building/market.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `building/market.c` этот
 * файл дополняется реальными функциями на месте (инвентарь рынка, спрос,
 * задачи кладовщиков, поиск склада назначения).
 */

/**
 * Возвращает здание-склад назначения для покупателя рынка
 * (`building_market_get_storage_destination`) — **заглушка**.
 *
 * Точный перенос: `building/market.c:65` перебирает здания `1..MAX_BUILDINGS`
 * на типы `GRANARY`/`WAREHOUSE` с дорогой и `distance_from_entry > 0` в той же
 * дорожной сети и выбирает ближайший по `calc_maximum_distance`
 * (`int building_market_get_storage_destination(building *market)` из
 * `building/market.h:8`; вызывается из
 * [com.bsl90.exp.julius.building.spawnFigureMarket]).
 *
 * Заглушка: реализация `building/market.c` ещё не перенесена; возвращается 0 —
 * склад назначения не найден. Последствие: покупатель рынка не порождается
 * до переноса `building/market.c`.
 *
 * @param market Здание рынка
 * @return Идентификатор здания-склада назначения (пока 0)
 */
fun buildingMarketGetStorageDestination(market: Building): Int = 0