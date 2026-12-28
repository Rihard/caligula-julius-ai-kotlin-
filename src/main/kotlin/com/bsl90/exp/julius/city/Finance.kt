package com.bsl90.exp.julius.city

/**
 * Финансы города — файл-заглушка модуля `city/finance.c` (+ `city/finance.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `city/finance.c` этот файл
 * дополняется реальными функциями на месте.
 */

/**
 * Проверяет, кончились ли деньги (`city_finance_out_of_money`) — **заглушка**.
 *
 * Точный перенос: `city/finance.c` возвращает 1, если в казне не хватает
 * денег на строительство (`int city_finance_out_of_money(void)` из
 * `city/finance.h:12`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionUpdate] и
 * [com.bsl90.exp.julius.building.buildingConstructionPlace] для проверки
 * стоимости размещения).
 *
 * Заглушка: реализация `city/finance.c` ещё не перенесена; всегда
 * возвращается 0 — «деньги есть» (значение нетронутой казны). Последствие:
 * проверка стоимости в `update`/`place` проходит — `WARNING_OUT_OF_MONEY` не
 * показывается.
 *
 * @return 1, если деньги кончились (пока всегда 0)
 */
fun cityFinanceOutOfMoney(): Int = 0

/**
 * Списывает стоимость строительства из казны
 * (`city_finance_process_construction`) — **заглушка**.
 *
 * Точный перенос: `city/finance.c` вычитает [cost] из баланса города и
 * записывает в статью расходов «construction» (`void
 * city_finance_process_construction(int cost)` из `city/finance.h:33`;
 * вызывается из [com.bsl90.exp.julius.building.buildingConstructionPlace]
 * после успешного размещения).
 *
 * Заглушка: реализация `city/finance.c` ещё не перенесена. Последствие:
 * стоимость строительства не вычитается из казны — размещение бесплатное до
 * переноса `city/finance.c`.
 *
 * @param cost Стоимость строительства
 */
fun cityFinanceProcessConstruction(cost: Int) {
    // Заглушка: city/finance.c списывает стоимость строительства из казны.
}

/**
 * Возвращает баланс казны города (`city_finance_treasury`) — **заглушка**.
 *
 * Точный перенос: `city/finance.c:12` возвращает `city_data.finance.treasury`
 * (`int city_finance_treasury(void)` из `city/finance.h:4`; вызывается из
 * [com.bsl90.exp.julius.building.buildingGovernmentDistributeTreasury] для
 * распределения казны между правительственными зданиями).
 *
 * Заглушка: реализация `city/finance.c` ещё не перенесена; всегда
 * возвращается 0 — казна нетронута (static-структура, zero-init). Последствие:
 * в `buildingGovernmentDistributeTreasury` условие `treasury > 0` ложно →
 * `amountPerUnit = 0`, `remainder = 0` → `taxIncomeOrStorage` всех работающих
 * правительственных зданий без домов обнуляется — то же поведение C при
 * нетронутой казне.
 *
 * @return Баланс казны города (пока всегда 0)
 */
fun cityFinanceTreasury(): Int = 0

/**
 * Проводит импорт через казну города (`city_finance_process_import`) —
 * **заглушка**.
 *
 * Точный перенос: `city/finance.c:47` вычитает цену покупки из казны и
 * добавляет в годовую статью расходов «imports»:
 * `city_data.finance.treasury -= price;
 * city_data.finance.this_year.expenses.imports += price;` (`void
 * city_finance_process_import(int price)` из `city/finance.h:18`; вызывается
 * из [com.bsl90.exp.julius.building.buildingWarehouseSpaceAddImport]).
 *
 * Заглушка: реализация `city/finance.c` ещё не перенесена; no-op.
 * Последствие: казна не уменьшается и годовая статистика импорта не растёт до
 * переноса `city/finance.c`; в связке с [com.bsl90.exp.julius.empire.
 * tradePriceBuy] → 0 эффект нейтрален.
 *
 * @param price Цена покупки ресурса
 */
fun cityFinanceProcessImport(price: Int) {
    // Заглушка: city/finance.c списывает price из казны и пишет в расходы импорта.
}

/**
 * Проводит экспорт через казну города (`city_finance_process_export`) —
 * **заглушка**.
 *
 * Точный перенос: `city/finance.c:53` добавляет цену продажи в казну и в
 * годовую статью доходов «exports», удваивая обе операции при активном
 * Нептуне (`city_data.religion.neptune_double_trade_active`): `void
 * city_finance_process_export(int price)` из `city/finance.h:20`; вызывается
 * из [com.bsl90.exp.julius.building.buildingWarehouseSpaceRemoveExport]).
 *
 * Заглушка: реализация `city/finance.c` ещё не перенесена; no-op.
 * Последствие: казна не увеличивается и годовая статистика экспорта не растёт
 * до переноса `city/finance.c`; в связке с
 * [com.bsl90.exp.julius.empire.tradePriceSell] → 0 эффект нейтрален.
 *
 * @param price Цена продажи ресурса
 */
fun cityFinanceProcessExport(price: Int) {
    // Заглушка: city/finance.c добавляет price в казну и доходы экспорта
    // (удвоение при neptune_double_trade_active).
}