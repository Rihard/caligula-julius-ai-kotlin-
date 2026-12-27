package com.bsl90.exp.julius.city

/**
 * Городские ресурсы — порт `city/resource.h`.
 *
 * ЗАГЛУШКА: реализованы только функции, используемые портируемым кодом;
 * полный набор будет добавлен по мере переноса модулей.
 */

/**
 * Проверяет, накоплен ли ресурс в запасе.
 *
 * Точный перенос `city_resource_is_stockpiled`.
 *
 * @param resource Тип ресурса
 * @return `1`, если ресурс накоплен, иначе `0`
 */
fun cityResourceIsStockpiled(resource: Int): Boolean = false

/**
 * Количество единиц ресурса в городе (`city_resource_count`) — **заглушка**.
 *
 * Точный перенос: `city/resource.c` возвращает количество единиц ресурса
 * [resource] в городе (`int city_resource_count(resource_type resource)` из
 * `city/resource.h:12`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionWarningCheckAll] для
 * проверки оружия казарм и сырья мастерских).
 *
 * Заглушка: реализация `city/resource.c` ещё не перенесена; возвращается 0 —
 * «ресурс не накоплен» (как в нетронутом городе). Последствие: предупреждения
 * о ресурсах (`WARNING_WEAPONS_NEEDED`, ресурсные предупреждения мастерских)
 * срабатывают на любом размещении.
 *
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @return Количество единиц ресурса (пока 0)
 */
fun cityResourceCount(resource: Int): Int = 0

/**
 * Статус торговли ресурсом (`city_resource_trade_status`) — **заглушка**.
 *
 * Точный перенос: `city/resource.c` возвращает статус торговли ресурсом
 * [resource] — enum `resource_trade_status` из `city/constants.h`
 * (`resource_trade_status city_resource_trade_status(resource_type resource)`
 * из `city/resource.h:31`; вызывается из ресурсных проверок мастерских
 * [com.bsl90.exp.julius.building.buildingConstructionWarningCheckAll]).
 *
 * Заглушка: реализация `city/resource.c` ещё не перенесена; возвращается 0 —
 * `TRADE_STATUS_NONE` («торговли нет»). Последствие: при заглушке
 * [com.bsl90.exp.julius.empire.empireCanImportResource] → 0 ветка до сравнения
 * статуса не доходит (`WARNING_OPEN_TRADE_TO_IMPORT` вместо
 * `WARNING_TRADE_IMPORT_RESOURCE`).
 *
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @return Статус торговли ресурса (пока 0 — `TRADE_STATUS_NONE`)
 */
fun cityResourceTradeStatus(resource: Int): Int = 0

/**
 * Процент продовольствия, производимого в городе
 * (`city_resource_food_percentage_produced`) — **заглушка**.
 *
 * Точный перенос: `city/resource.c` возвращает процент продовольствия,
 * производимого в городе (`int city_resource_food_percentage_produced(void)`
 * из `city/resource.h:24`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionWarningCheckFoodStocks]).
 *
 * Заглушка: реализация `city/resource.c` ещё не перенесена; возвращается 0 —
 * «ничего не производится». Последствие: ветка `<= 95` в `checkFoodStocks`
 * прошла бы, но она недостижима из-за [cityPopulation] → 0.
 *
 * @return Процент производимого продовольствия (пока 0)
 */
fun cityResourceFoodPercentageProduced(): Int = 0

/**
 * Тип ресурса — порт enum `resource_type` из `game/resource.h`.
 *
 * ЗАГЛУШКА: перечислены только константы, используемые портируемым кодом;
 * полный набор будет добавлен по мере переноса модулей.
 */
enum class ResourceType(val value: Int) {
    /** RESOURCE_NONE = 0 */
    NONE(0),

    /** RESOURCE_WHEAT = 1 */
    WHEAT(1),

    /** RESOURCE_VEGETABLES = 2 */
    VEGETABLES(2),

    /** RESOURCE_FRUIT = 3 */
    FRUIT(3),

    /** RESOURCE_OLIVES = 4 */
    OLIVES(4),

    /** RESOURCE_VINES = 5 */
    VINES(5),

    /** RESOURCE_MEAT = 6 */
    MEAT(6),

    /** RESOURCE_WINE = 7 */
    WINE(7),

    /** RESOURCE_OIL = 8 */
    OIL(8),

    /** RESOURCE_IRON = 9 */
    IRON(9),

    /** RESOURCE_TIMBER = 10 */
    TIMBER(10),

    /** RESOURCE_CLAY = 11 */
    CLAY(11),

    /** RESOURCE_MARBLE = 12 */
    MARBLE(12),

    /** RESOURCE_WEAPONS = 13 */
    WEAPONS(13),

    /** RESOURCE_FURNITURE = 14 */
    FURNITURE(14),

    /** RESOURCE_POTTERY = 15 */
    POTTERY(15),

    /** RESOURCE_DENARII = 16 */
    DENARII(16),

    /** RESOURCE_TROOPS = 17 */
    TROOPS(17),
}

/**
 * Добавляет произведённое продовольствие в зернохранилища города
 * (`city_resource_add_produced_to_granary`) — **заглушка**.
 *
 * Точный перенос: `city/resource.c:146` увеличивает счётчик произведённого
 * продовольствия города: `city_data.resource.food_produced_this_month +=
 * amount;` (`void city_resource_add_produced_to_granary(int amount)` из
 * `city/resource.h:45`; вызывается из
 * [com.bsl90.exp.julius.building.buildingGranaryAddResource] при
 * `is_produced`).
 *
 * Заглушка: реализация `city/resource.c` ещё не перенесена; no-op.
 * Последствие: счётчик произведённого продовольствия города не растёт —
 * статистика города, на запасы зернохранилища не влияет.
 *
 * @param amount Количество единиц продовольствия
 */
fun cityResourceAddProducedToGranary(amount: Int) {
    // Заглушка: city/resource.c увеличивает food_produced_this_month.
}

/**
 * Убирает еду из счётчика зернохранилищ города
 * (`city_resource_remove_from_granary`) — **заглушка**.
 *
 * Точный перенос: `city/resource.c:151` уменьшает счётчик еды в
 * зернохранилищах города: `city_data.resource.granary_food_stored[food] -=
 * amount;` (`void city_resource_remove_from_granary(resource_type food, int
 * amount)` из `city/resource.h:46`; вызывается из
 * [com.bsl90.exp.julius.building.buildingGranaryRemoveResource]).
 *
 * Заглушка: реализация `city/resource.c` ещё не перенесена; no-op.
 * Последствие: счётчик еды в зернохранилищах города не уменьшается —
 * используется UI/торговлей, не `building/granary.c`.
 *
 * @param food Тип продукта (значение enum [ResourceType])
 * @param amount Количество единиц еды
 */
fun cityResourceRemoveFromGranary(food: Int, amount: Int) {
    // Заглушка: city/resource.c уменьшает granary_food_stored[food].
}