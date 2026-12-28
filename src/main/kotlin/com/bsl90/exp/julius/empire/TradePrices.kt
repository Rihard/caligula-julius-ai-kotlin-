package com.bsl90.exp.julius.empire

/**
 * Торговые цены — файл-заглушка модуля `empire/trade_prices.c` (+
 * `empire/trade_prices.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `empire/trade_prices.c` этот
 * файл дополняется реальными функциями на месте. C-модуль хранит таблицу
 * `prices[RESOURCE_MAX]` пар `{buy, sell}`, инициализируемую
 * `trade_prices_reset` из статической таблицы `DEFAULT_PRICES`
 * (`empire/trade_prices.c:8–13`):
 * `{0,0}, {28,22}, {38,30}, {38,30}, {42,34}, {44,36}, {44,36}, {215,160},
 * {180,140}, {60,40}, {50,35}, {40,30}, {200,140}, {250,180}, {200,150},
 * {180,140}` (пшеница … керамика).
 */

/**
 * Цена покупки ресурса (`trade_price_buy`) — **заглушка**.
 *
 * Точный перенос: `empire/trade_prices.c:24` возвращает `prices[resource].buy`
 * — текущую цену покупки ресурса из таблицы, инициализируемой
 * `trade_prices_reset` из `DEFAULT_PRICES` (`int trade_price_buy(resource_type
 * resource)` из `empire/trade_prices.h:21`; вызывается из
 * [com.bsl90.exp.julius.building.buildingWarehouseSpaceAddImport]).
 *
 * Заглушка: реализация `empire/trade_prices.c` ещё не перенесена; всегда
 * возвращается 0. Последствие: импорт через склад идёт по нулевой цене; в
 * связке с [com.bsl90.exp.julius.city.cityFinanceProcessImport] (тоже no-op)
 * эффект нейтрален — казна не мутируется в обе стороны.
 *
 * @param resource Тип ресурса (значение enum
 *   [com.bsl90.exp.julius.city.ResourceType])
 * @return Цена покупки ресурса (пока 0)
 */
fun tradePriceBuy(resource: Int): Int = 0

/**
 * Цена продажи ресурса (`trade_price_sell`) — **заглушка**.
 *
 * Точный перенос: `empire/trade_prices.c:29` возвращает `prices[resource].sell`
 * — текущую цену продажи ресурса из таблицы, инициализируемой
 * `trade_prices_reset` из `DEFAULT_PRICES` (`int trade_price_sell(resource_type
 * resource)` из `empire/trade_prices.h:27`; вызывается из
 * [com.bsl90.exp.julius.building.buildingWarehouseSpaceRemoveExport]).
 *
 * Заглушка: реализация `empire/trade_prices.c` ещё не перенесена; всегда
 * возвращается 0. Последствие: экспорт через склад идёт по нулевой цене; в
 * связке с [com.bsl90.exp.julius.city.cityFinanceProcessExport] (тоже no-op)
 * эффект нейтрален — казна не мутируется в обе стороны.
 *
 * @param resource Тип ресурса (значение enum
 *   [com.bsl90.exp.julius.city.ResourceType])
 * @return Цена продажи ресурса (пока 0)
 */
fun tradePriceSell(resource: Int): Int = 0