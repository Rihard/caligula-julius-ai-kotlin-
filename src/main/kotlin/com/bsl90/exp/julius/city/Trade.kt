package com.bsl90.exp.julius.city

/**
 * Морская и сухопутная торговля города — файл-заглушка модуля `city/trade.c`
 * (+ `city/trade.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `city/trade.c` этот файл
 * дополняется реальными функциями на месте (морские пути, проблемы торговли,
 * торговые корабли).
 */

/**
 * Запускает проблемы морской торговли на заданную продолжительность
 * (`city_trade_start_sea_trade_problems`) — **заглушка**.
 *
 * Точный перенос: `city/trade.c:56–59` записывает
 * `city_data.trade.sea_trade_problem_duration = duration` (`void
 * city_trade_start_sea_trade_problems(int duration)` из `city/trade.h:13`;
 * вызывается из `city/gods.c:119` — большая порча Нептуна ставит 80).
 *
 * Заглушка: реализация `city/trade.c` ещё не перенесена; no-op.
 * Последствие: морская торговля не получает проблем после большой порчи
 * Нептуна — `sea_trade_problem_duration` не выставляется, потребители
 * длительности проблем (торговые корабли, доход) не срабатывают.
 *
 * @param duration Продолжительность проблем морской торговли (в днях)
 */
fun cityTradeStartSeaTradeProblems(duration: Int) {
    // Заглушка: city/trade.c записывает
    // city_data.trade.sea_trade_problem_duration = duration.
}