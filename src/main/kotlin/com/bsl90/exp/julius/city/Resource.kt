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

/**
 * Доступен ли второй сорт вина (`city_resource_multiple_wine_available`) —
 * **заглушка**.
 *
 * Точный перенос: `city/resource.c:34` возвращает
 * `city_data.resource.wine_types_available >= 2;` — есть ли в городе доступным
 * второй сорт вина (`int city_resource_multiple_wine_available(void)` из
 * `city/resource.h:18`; вызывается из `building/house_evolution.c` —
 * `has_required_goods_and_services` и `building_house_determine_evolve_text`).
 *
 * Заглушка: реализация `city/resource.c` ещё не перенесена; возвращается 0 —
 * «второй сорт недоступен». Последствие: при `model.wine > 1` всегда считается,
 * что второй сорт вина недоступен (`missing.second_wine`, тексты 65/66) —
 * ветка недостижима при заглушке
 * [com.bsl90.exp.julius.building.ModelRegistry.modelGetHouse] с `wine = 0`.
 *
 * @return 1, если доступен второй сорт вина (пока 0)
 */
fun cityResourceMultipleWineAvailable(): Int = 0

/**
 * Последний использованный склад города (`city_resource_last_used_warehouse`) —
 * **заглушка**.
 *
 * Точный перенос: `city/resource.c:69` возвращает
 * `city_data.resource.last_used_warehouse;` — идентификатор склада, с которого
 * начинаются массовые операции round-robin (`int
 * city_resource_last_used_warehouse(void)` из `city/resource.h:28`; вызывается
 * из [com.bsl90.exp.julius.building.buildingWarehousesAddResource] и
 * [com.bsl90.exp.julius.building.buildingWarehousesRemoveResource]).
 *
 * Заглушка: реализация `city/resource.c` ещё не перенесена; возвращается 0 —
 * значение нетронутого состояния `city_data.resource.last_used_warehouse`.
 * Последствие: round-robin обход складов всегда начинается с здания 1 —
 * поведение C при нетронутом состоянии.
 *
 * @return Идентификатор последнего использованного склада (пока 0)
 */
fun cityResourceLastUsedWarehouse(): Int = 0

/**
 * Запоминает последний использованный склад города
 * (`city_resource_set_last_used_warehouse`) — **заглушка**.
 *
 * Точный перенос: `city/resource.c:74` пишет
 * `city_data.resource.last_used_warehouse = warehouse_id;` (`void
 * city_resource_set_last_used_warehouse(int warehouse_id)` из
 * `city/resource.h:29`; вызывается из
 * [com.bsl90.exp.julius.building.buildingWarehousesAddResource] и
 * [com.bsl90.exp.julius.building.buildingWarehousesRemoveResource] при обходе
 * складов).
 *
 * Заглушка: реализация `city/resource.c` ещё не перенесена; no-op.
 * Последствие: last-used-warehouse не запоминается — обход всегда начинается с
 * здания 1 (совпадает с [cityResourceLastUsedWarehouse] → 0).
 *
 * @param warehouseId Идентификатор склада
 */
fun cityResourceSetLastUsedWarehouse(warehouseId: Int) {
    // Заглушка: city/resource.c пишет city_data.resource.last_used_warehouse.
}

/**
 * Есть ли свободное место в мастерской данного типа
 * (`city_resource_has_workshop_with_room`) — **заглушка**.
 *
 * Точный перенос: `city/resource.c:141` возвращает
 * `city_data.resource.space_in_workshops[workshop_type] > 0;` — есть ли у
 * мастерской типа [workshopType] свободный вход сырья (`int
 * city_resource_has_workshop_with_room(int workshop_type)` из
 * `city/resource.h:43`; вызывается из
 * [com.bsl90.exp.julius.building.buildingWarehouseDetermineWorkerTask] для
 * задачи «сырьё в мастерские»).
 *
 * Заглушка: реализация `city/resource.c` ещё не перенесена; возвращается 0 —
 * «свободного места нет» (нетронутое состояние `space_in_workshops`).
 * Последствие: задача кладовщика «сырьё в мастерские» не выбирается до переноса
 * `city/resource.c`.
 *
 * @param workshopType Тип мастерской (значение enum `workshop_type`,
 *   [com.bsl90.exp.julius.game.WORKSHOP_OLIVES_TO_OIL] и т.п.)
 * @return 1, если есть свободное место (пока 0)
 */
fun cityResourceHasWorkshopWithRoom(workshopType: Int): Int = 0

/**
 * Добавляет ресурс в счётчики складов города
 * (`city_resource_add_to_warehouse`) — **заглушка**.
 *
 * Точный перенос: `city/resource.c:156` мутит счётчики города:
 * `city_data.resource.space_in_warehouses[resource] -= amount;
 * city_data.resource.stored_in_warehouses[resource] += amount;` (`void
 * city_resource_add_to_warehouse(resource_type resource, int amount)` из
 * `city/resource.h:48`; вызывается из
 * [com.bsl90.exp.julius.building.buildingWarehouseAddResource] и
 * [com.bsl90.exp.julius.building.buildingWarehouseSpaceAddImport]).
 *
 * Заглушка: реализация `city/resource.c` ещё не перенесена; no-op.
 * Последствие: счётчики `space_in_warehouses`/`stored_in_warehouses` не
 * ведутся до переноса `city/resource.c` — на поведение склада не влияют
 * (склад считает `loads_stored` сам).
 *
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @param amount Количество единиц ресурса
 */
fun cityResourceAddToWarehouse(resource: Int, amount: Int) {
    // Заглушка: city/resource.c мутит space_in_warehouses/stored_in_warehouses.
}

/**
 * Снимает ресурс из счётчиков складов города
 * (`city_resource_remove_from_warehouse`) — **заглушка**.
 *
 * Точный перенос: `city/resource.c:162` мутит счётчики города:
 * `city_data.resource.space_in_warehouses[resource] += amount;
 * city_data.resource.stored_in_warehouses[resource] -= amount;` (`void
 * city_resource_remove_from_warehouse(resource_type resource, int amount)` из
 * `city/resource.h:49`; вызывается из
 * [com.bsl90.exp.julius.building.buildingWarehouseRemoveResource],
 * [com.bsl90.exp.julius.building.buildingWarehouseRemoveResourceCurse] и
 * [com.bsl90.exp.julius.building.buildingWarehouseSpaceRemoveExport]).
 *
 * Заглушка: реализация `city/resource.c` ещё не перенесена; no-op.
 * Последствие: счётчики `space_in_warehouses`/`stored_in_warehouses` не
 * ведутся до переноса `city/resource.c` — на поведение склада не влияют
 * (склад считает `loads_stored` сам).
 *
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @param amount Количество единиц ресурса
 */
fun cityResourceRemoveFromWarehouse(resource: Int, amount: Int) {
    // Заглушка: city/resource.c мутит space_in_warehouses/stored_in_warehouses.
}