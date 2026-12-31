package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.BuildingState
import com.bsl90.exp.julius.building.BuildingType
import com.bsl90.exp.julius.building.MAX_BUILDINGS
import com.bsl90.exp.julius.building.RESOURCE_MAX
import com.bsl90.exp.julius.building.ModelRegistry
import com.bsl90.exp.julius.building.buildingGet
import com.bsl90.exp.julius.building.buildingIsWorkshop
import com.bsl90.exp.julius.building.buildingMain
import com.bsl90.exp.julius.core.Calc
import com.bsl90.exp.julius.core.calcAdjustWithPercentage
import com.bsl90.exp.julius.core.calcBound
import com.bsl90.exp.julius.empire.empireCanExportResource
import com.bsl90.exp.julius.empire.empireCanImportResource
import com.bsl90.exp.julius.empire.empireCanProduceResource
import com.bsl90.exp.julius.game.INVENTORY_MAX_FOOD
import com.bsl90.exp.julius.game.INVENTORY_MIN_FOOD
import com.bsl90.exp.julius.game.INVENTORY_WHEAT
import com.bsl90.exp.julius.game.RESOURCE_MAX_FOOD
import com.bsl90.exp.julius.game.RESOURCE_MIN
import com.bsl90.exp.julius.game.RESOURCE_MIN_FOOD
import com.bsl90.exp.julius.game.tutorialOnFilledGranary
import com.bsl90.exp.julius.map.mapHasRoadAccess
import com.bsl90.exp.julius.map.mapHasRoadAccessGranary
import com.bsl90.exp.julius.scenario.scenarioBuildingAllowed
import com.bsl90.exp.julius.scenario.scenarioPropertyRomeSuppliesWheat

/**
 * Городские ресурсы — порт `city/resource.c` + `city/resource.h`.
 *
 * Модуль городских ресурсов: геттеры/сеттеры счётчиков ресурсов города
 * (`city_data.resource` — подструктура [CityDataResource]), расчёт складских
 * остатков и остатков мастерских по зданиям с учётом road access, списки
 * доступных ресурсов и продовольствия (private-состояние [available]),
 * расчёт продовольствия (зернохранилища, потребность, месяцы снабжения,
 * сценарная поставка пшеницы Римом) и потребление еды домами.
 *
 * Состояние модуля — только через `cityData.resource` и private-списки
 * [available] (порт static-структуры `resource.c:14–17`).
 *
 * **Заглушки зависимостей** (вызываются как есть, до переноса их модулей):
 * - [com.bsl90.exp.julius.empire.empireCanImportResource] /
 *   [com.bsl90.exp.julius.empire.empireCanExportResource] /
 *   [com.bsl90.exp.julius.empire.empireCanProduceResource] → 0: в
 *   [cityResourceCycleTradeStatus] статусы деградируют `IMPORT` → `EXPORT` →
 *   `NONE` за последовательные циклы; в [cityResourceDetermineAvailable] в
 *   список доступных попадают только производимые ресурсы (+ мясо при
 *   доступном причале) — до переноса `empire/city.c`;
 * - [com.bsl90.exp.julius.game.tutorialOnFilledGranary] — no-op: уведомление
 *   tutorial о заполненном зернохранилище (> 400 еды) не показывается — до
 *   переноса `game/tutorial.c`;
 * - [Calc.calcPercentage] / [calcBound] / [calcAdjustWithPercentage] → 0 /
 *   identity: расчётные ветки (`understaffed`, `food_needed_per_month`,
 *   `export_over`) «вырождены» — до переноса `core/calc.c`;
 * - [mapHasRoadAccess] / [mapHasRoadAccessGranary] → 0: road access складов,
 *   мастерских и зернохранилищ не определяется — до переноса
 *   `map/road_access.c`;
 * - [scenarioBuildingAllowed] / [scenarioPropertyRomeSuppliesWheat] —
 *   сценарные проверки — до переноса `scenario/`.
 *
 * Состояния зданий — `b.state == BuildingState.IN_USE.value` (Int-сравнение,
 * D9); `Int` для всех C-целочисленных типов (D9).
 */

/**
 * Список ресурсов — порт структуры `resource_list` (`resource.h:7–10`).
 *
 * Используется и для списка доступных ресурсов, и для списка доступных
 * продовольствий (private-состояние [available]).
 *
 * @property size Количество элементов в списке (в C — `int size`)
 * @property items Массив значений длины [RESOURCE_MAX] (в C —
 *   `int items[RESOURCE_MAX]`); нули по умолчанию, как в C при нулевой
 *   инициализации static-состояния
 */
data class ResourceList(
    /** C `int size` — количество элементов списка. */
    var size: Int = 0,

    /** C `int items[RESOURCE_MAX]` — элементы списка. */
    val items: IntArray = IntArray(RESOURCE_MAX),
)

/**
 * Тип ресурса — порт enum `resource_type` из `game/resource.h`.
 *
 * Существующий порт, сохранён при переписи `city/Resource.kt` (D1): потребители
 * из `building/` импортируют его из `city`-пакета. Числовые значения совпадают
 * с C-перечислением; индексы массивов ресурсов — значения членов enum.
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
 * Состояние доступных списков — порт holder-а static-структуры
 * `resource.c:14–17` (`static struct { resource_list resource_list;
 * resource_list food_list; } available;`).
 *
 * @property resourceList C `resource_list resource_list` — доступные ресурсы
 * @property foodList C `resource_list food_list` — доступные продовольствия
 */
private data class AvailableState(
    /** C `resource_list resource_list` — доступные ресурсы. */
    var resourceList: ResourceList = ResourceList(),

    /** C `resource_list food_list` — доступные продовольствия. */
    var foodList: ResourceList = ResourceList(),
)

/**
 * Private-состояние модуля — порт static-структуры `available`
 * (`resource.c:14–17`): два списка [ResourceList] — доступные ресурсы и
 * доступные продовольствия. Заполняется [cityResourceDetermineAvailable],
 * читается [cityResourceGetAvailable] / [cityResourceGetAvailableFoods].
 */
private var available = AvailableState()

/**
 * Количество единиц ресурса в городе (`city_resource_count`).
 *
 * Точный перенос `resource.c:19–22` — прямое чтение
 * `city_data.resource.stored_in_warehouses[resource]`.
 *
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @return Количество единиц ресурса на складах города
 */
fun cityResourceCount(resource: Int): Int =
    cityData.resource.storedInWarehouses[resource]

/**
 * Список доступных ресурсов города (`city_resource_get_available`).
 *
 * Точный перенос `resource.c:24–27` — C возвращает указатель на static-структуру
 * `available.resource_list`; здесь — та же ссылка (не копия), заполняется
 * [cityResourceDetermineAvailable].
 *
 * @return Список доступных ресурсов (та же ссылка, что и в C)
 */
fun cityResourceGetAvailable(): ResourceList = available.resourceList

/**
 * Список доступных продовольствий города (`city_resource_get_available_foods`).
 *
 * Точный перенос `resource.c:29–32` — C возвращает указатель на static-структуру
 * `available.food_list`; здесь — та же ссылка (не копия), заполняется
 * [cityResourceDetermineAvailable].
 *
 * @return Список доступных продовольствий (та же ссылка, что и в C)
 */
fun cityResourceGetAvailableFoods(): ResourceList = available.foodList

/**
 * Доступен ли второй сорт вина (`city_resource_multiple_wine_available`).
 *
 * Точный перенос `resource.c:34–37` —
 * `city_data.resource.wine_types_available >= 2`.
 *
 * @return 1, если доступен второй сорт вина, иначе 0
 */
fun cityResourceMultipleWineAvailable(): Int =
    if (cityData.resource.wineTypesAvailable >= 2) 1 else 0

/**
 * Количество доступных видов еды (`city_resource_food_types_available`).
 *
 * Точный перенос `resource.c:39–42` — прямое чтение
 * `city_data.resource.food_types_available`.
 *
 * @return Количество доступных видов еды
 */
fun cityResourceFoodTypesAvailable(): Int = cityData.resource.foodTypesAvailable

/**
 * Всего еды хранится в зернохранилищах (`city_resource_food_stored`).
 *
 * Точный перенос `resource.c:44–47` — прямое чтение
 * `city_data.resource.granary_total_stored`.
 *
 * @return Всего единиц еды в зернохранилищах города
 */
fun cityResourceFoodStored(): Int = cityData.resource.granaryTotalStored

/**
 * Нужно еды в месяц (`city_resource_food_needed`).
 *
 * Точный перенос `resource.c:49–52` — прямое чтение
 * `city_data.resource.food_needed_per_month` (считается в
 * [calculateAvailableFood]).
 *
 * @return Потребность города в еде (единиц в месяц)
 */
fun cityResourceFoodNeeded(): Int = cityData.resource.foodNeededPerMonth

/**
 * Месяцев снабжения едой осталось (`city_resource_food_supply_months`).
 *
 * Точный перенос `resource.c:54–57` — прямое чтение
 * `city_data.resource.food_supply_months` (считается в
 * [calculateAvailableFood]).
 *
 * @return Количество месяцев снабжения города едой
 */
fun cityResourceFoodSupplyMonths(): Int = cityData.resource.foodSupplyMonths

/**
 * Процент продовольствия, производимого в городе
 * (`city_resource_food_percentage_produced`).
 *
 * Точный перенос `resource.c:59–62` —
 * `calc_percentage(food_produced_last_month, food_consumed_last_month)`.
 *
 * @return Процент (0..100) произведённого продовольствия от съеденного; при
 *   заглушке [Calc.calcPercentage] → 0
 */
fun cityResourceFoodPercentageProduced(): Int = Calc.calcPercentage(
    cityData.resource.foodProducedLastMonth,
    cityData.resource.foodConsumedLastMonth,
)

/**
 * Количество работающих зернохранилищ (`city_resource_operating_granaries`).
 *
 * Точный перенос `resource.c:64–67` — прямое чтение
 * `city_data.resource.granaries.operating` (считается в
 * [calculateAvailableFood]).
 *
 * @return Количество работающих зернохранилищ
 */
fun cityResourceOperatingGranaries(): Int = cityData.resource.granaries.operating

/**
 * Последний использованный склад города (`city_resource_last_used_warehouse`).
 *
 * Точный перенос `resource.c:69–72` — прямое чтение
 * `city_data.resource.last_used_warehouse`; идентификатор склада, с которого
 * начинаются массовые операции round-robin.
 *
 * @return Идентификатор последнего использованного склада
 */
fun cityResourceLastUsedWarehouse(): Int = cityData.resource.lastUsedWarehouse

/**
 * Запоминает последний использованный склад города
 * (`city_resource_set_last_used_warehouse`).
 *
 * Точный перенос `resource.c:74–77` — пишет
 * `city_data.resource.last_used_warehouse = warehouse_id`.
 *
 * @param warehouseId Идентификатор склада
 */
fun cityResourceSetLastUsedWarehouse(warehouseId: Int) {
    cityData.resource.lastUsedWarehouse = warehouseId
}

/**
 * Статус торговли ресурсом (`city_resource_trade_status`).
 *
 * Точный перенос `resource.c:79–82` — чтение
 * `city_data.resource.trade_status[resource]`.
 *
 * Расхождение с C (D5): C возвращает enum `resource_trade_status`, здесь —
 * `Int`: поле хранения [CityDataResource.tradeStatus] — `IntArray`, потребители
 * (`building/ConstructionWarning.kt`) сравнивают с `Int`-константой
 * [TRADE_STATUS_IMPORT], а [cityResourceCycleTradeStatus] мутирует значение
 * арифметикой.
 *
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @return Статус торговли (значение enum [ResourceTradeStatus])
 */
fun cityResourceTradeStatus(resource: Int): Int = cityData.resource.tradeStatus[resource]

/**
 * Циклически переключает статус торговли ресурса
 * (`city_resource_cycle_trade_status`).
 *
 * Точный перенос `resource.c:84–102`: инкремент статуса со сбросом после
 * [ResourceTradeStatus.EXPORT] на [ResourceTradeStatus.NONE]; деградация
 * `IMPORT` → `EXPORT` при `!empire_can_import_resource` и `EXPORT` → `NONE`
 * при `!empire_can_export_resource`; сброс `stockpiled` при итоговом
 * [ResourceTradeStatus.EXPORT].
 *
 * Последствие заглушки [com.bsl90.exp.julius.empire.empireCanExportResource]
 * (→ 0): статус `EXPORT` сразу деградирует до `NONE` (аналогично существующей
 * заглушке [com.bsl90.exp.julius.empire.empireCanImportResource] для
 * `IMPORT`) — до переноса `empire/city.c`.
 *
 * @param resource Тип ресурса (значение enum [ResourceType])
 */
fun cityResourceCycleTradeStatus(resource: Int) {
    cityData.resource.tradeStatus[resource]++
    if (cityData.resource.tradeStatus[resource] > ResourceTradeStatus.EXPORT.value) {
        cityData.resource.tradeStatus[resource] = ResourceTradeStatus.NONE.value
    }

    if (cityData.resource.tradeStatus[resource] == ResourceTradeStatus.IMPORT.value &&
        empireCanImportResource(resource) == 0
    ) {
        cityData.resource.tradeStatus[resource] = ResourceTradeStatus.EXPORT.value
    }
    if (cityData.resource.tradeStatus[resource] == ResourceTradeStatus.EXPORT.value &&
        empireCanExportResource(resource) == 0
    ) {
        cityData.resource.tradeStatus[resource] = ResourceTradeStatus.NONE.value
    }
    if (cityData.resource.tradeStatus[resource] == ResourceTradeStatus.EXPORT.value) {
        cityData.resource.stockpiled[resource] = 0
    }
}

/**
 * Экспорт ресурса сверх нормы (`city_resource_export_over`).
 *
 * Точный перенос `resource.c:104–107` — прямое чтение
 * `city_data.resource.export_over[resource]`.
 *
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @return Процент экспорта сверх нормы (0..100)
 */
fun cityResourceExportOver(resource: Int): Int = cityData.resource.exportOver[resource]

/**
 * Изменяет процент экспорта ресурса сверх нормы
 * (`city_resource_change_export_over`).
 *
 * Точный перенос `resource.c:109–112` —
 * `calc_bound(export_over[resource] + change, 0, 100)`.
 *
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @param change Изменение процента (знаковое)
 */
fun cityResourceChangeExportOver(resource: Int, change: Int) {
    cityData.resource.exportOver[resource] =
        calcBound(cityData.resource.exportOver[resource] + change, 0, 100)
}

/**
 * Накоплен ли ресурс в запасе (`city_resource_is_stockpiled`).
 *
 * Точный перенос `resource.c:114–117` — `stockpiled[resource] != 0`.
 *
 * Расхождение с C (D5): C возвращает `int`, здесь — `Boolean`: существующая
 * сигнатура заглушки, потребители (`building/Granary.kt`, `Warehouse.kt`,
 * `Market.kt`, `Industry.kt`, `Barracks.kt`) используют её в `if`/`!`.
 *
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @return `true`, если ресурс накоплен в запасе
 */
fun cityResourceIsStockpiled(resource: Int): Boolean =
    cityData.resource.stockpiled[resource] != 0

/**
 * Переключает запасание ресурса (`city_resource_toggle_stockpiled`).
 *
 * Точный перенос `resource.c:119–129`: включение запасания со сбросом
 * [ResourceTradeStatus.EXPORT] → [ResourceTradeStatus.NONE] (запас отменяет
 * экспорт); выключение — в 0.
 *
 * @param resource Тип ресурса (значение enum [ResourceType])
 */
fun cityResourceToggleStockpiled(resource: Int) {
    if (cityData.resource.stockpiled[resource] != 0) {
        cityData.resource.stockpiled[resource] = 0
    } else {
        cityData.resource.stockpiled[resource] = 1
        if (cityData.resource.tradeStatus[resource] == ResourceTradeStatus.EXPORT.value) {
            cityData.resource.tradeStatus[resource] = ResourceTradeStatus.NONE.value
        }
    }
}

/**
 * Законсервирован ли ресурс (`city_resource_is_mothballed`).
 *
 * Точный перенос `resource.c:131–134` — прямое чтение
 * `city_data.resource.mothballed[resource]`.
 *
 * Расхождение с C: возвращается `Int` (D9 — «`Int` везде»): существующей
 * сигнатуры-заглушки нет (в отличие от [cityResourceIsStockpiled], D5),
 * Kotlin-потребителей у функция не имеет.
 *
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @return 1, если ресурс законсервирован, иначе 0
 */
fun cityResourceIsMothballed(resource: Int): Int = cityData.resource.mothballed[resource]

/**
 * Переключает консервацию ресурса (`city_resource_toggle_mothballed`).
 *
 * Точный перенос `resource.c:136–139` — инверсия 0/1:
 * `mothballed[resource] = mothballed[resource] ? 0 : 1`.
 *
 * @param resource Тип ресурса (значение enum [ResourceType])
 */
fun cityResourceToggleMothballed(resource: Int) {
    cityData.resource.mothballed[resource] =
        if (cityData.resource.mothballed[resource] != 0) 0 else 1
}

/**
 * Есть ли свободное место в мастерской данного типа
 * (`city_resource_has_workshop_with_room`).
 *
 * Точный перенос `resource.c:141–144` —
 * `space_in_workshops[workshop_type] > 0`.
 *
 * @param workshopType Тип мастерской (значение enum `workshop_type`,
 *   [com.bsl90.exp.julius.game.WORKSHOP_OLIVES_TO_OIL] и т.п.)
 * @return 1, если есть свободное место для входа сырья, иначе 0
 */
fun cityResourceHasWorkshopWithRoom(workshopType: Int): Int =
    if (cityData.resource.spaceInWorkshops[workshopType] > 0) 1 else 0

/**
 * Добавляет произведённое продовольствие в счётчик города
 * (`city_resource_add_produced_to_granary`).
 *
 * Точный перенос `resource.c:146–149` —
 * `food_produced_this_month += amount`.
 *
 * @param amount Количество единиц продовольствия
 */
fun cityResourceAddProducedToGranary(amount: Int) {
    cityData.resource.foodProducedThisMonth += amount
}

/**
 * Убирает еду из счётчика зернохранилищ города
 * (`city_resource_remove_from_granary`).
 *
 * Точный перенос `resource.c:151–154` —
 * `granary_food_stored[food] -= amount`.
 *
 * @param food Тип продукта (значение enum [ResourceType])
 * @param amount Количество единиц еды
 */
fun cityResourceRemoveFromGranary(food: Int, amount: Int) {
    cityData.resource.granaryFoodStored[food] -= amount
}

/**
 * Добавляет ресурс в счётчики складов города
 * (`city_resource_add_to_warehouse`).
 *
 * Точный перенос `resource.c:156–160` — зеркальная пара:
 * `space_in_warehouses[resource] -= amount`,
 * `stored_in_warehouses[resource] += amount`.
 *
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @param amount Количество единиц ресурса
 */
fun cityResourceAddToWarehouse(resource: Int, amount: Int) {
    cityData.resource.spaceInWarehouses[resource] -= amount
    cityData.resource.storedInWarehouses[resource] += amount
}

/**
 * Снимает ресурс из счётчиков складов города
 * (`city_resource_remove_from_warehouse`).
 *
 * Точный перенос `resource.c:162–166` — обратные операции к
 * [cityResourceAddToWarehouse]: `space_in_warehouses[resource] += amount`,
 * `stored_in_warehouses[resource] -= amount`.
 *
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @param amount Количество единиц ресурса
 */
fun cityResourceRemoveFromWarehouse(resource: Int, amount: Int) {
    cityData.resource.spaceInWarehouses[resource] += amount
    cityData.resource.storedInWarehouses[resource] -= amount
}

/**
 * Пересчитывает складские остатки города по зданиям
 * (`city_resource_calculate_warehouse_stocks`).
 *
 * Точный перенос `resource.c:168–203`: обнуление счётчиков
 * `space_in_warehouses`/`stored_in_warehouses`; **первый проход** — road
 * access занятых складов [BuildingType.WAREHOUSE] (1 при полном доступе, 2 при
 * 3×3, иначе 0); **второй проход** — учёт частей [BuildingType.WAREHOUSE_SPACE]
 * с road access родительского склада: при заданном
 * `subtype.warehouse_resource_id` — `loads_stored` в
 * `stored_in_warehouses` и `4 − loads_stored` в `space_in_warehouses`, иначе
 * `space_in_warehouses[RESOURCE_NONE] += 4`. Порядок проходов важен: road
 * access склада вычисляется до учёта его частей.
 *
 * Последствие заглушки [mapHasRoadAccess] (→ 0): road access складов не
 * определяется — части складов не учитываются в остатках до переноса
 * `map/road_access.c`.
 */
fun cityResourceCalculateWarehouseStocks() {
    for (i in 0 until RESOURCE_MAX) {
        cityData.resource.spaceInWarehouses[i] = 0
        cityData.resource.storedInWarehouses[i] = 0
    }
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.IN_USE.value && b.type == BuildingType.WAREHOUSE) {
            b.hasRoadAccess = 0
            if (mapHasRoadAccess(b.x, b.y, b.size, null) != 0) {
                b.hasRoadAccess = 1
            } else if (mapHasRoadAccess(b.x, b.y, 3, null) != 0) {
                b.hasRoadAccess = 2
            }
        }
    }
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.type != BuildingType.WAREHOUSE_SPACE) {
            continue
        }
        val warehouse = buildingMain(b)
        if (warehouse.hasRoadAccess != 0) {
            b.hasRoadAccess = warehouse.hasRoadAccess
            if (b.subtypeWarehouseResourceId != 0) {
                val loads = b.loadsStored
                val resource = b.subtypeWarehouseResourceId
                cityData.resource.storedInWarehouses[resource] += loads
                cityData.resource.spaceInWarehouses[resource] += 4 - loads
            } else {
                cityData.resource.spaceInWarehouses[ResourceType.NONE.value] += 4
            }
        }
    }
}

/**
 * Определяет доступные ресурсы и продовольствия города
 * (`city_resource_determine_available`).
 *
 * Точный перенос `resource.c:205–229`: обнуление обоих списков [available];
 * первый список — ресурсы `RESOURCE_MIN..RESOURCE_MAX − 1`, доступные при
 * `empire_can_produce_resource || empire_can_import_resource || (RESOURCE_MEAT
 * && scenario_building_allowed(BUILDING_WHARF))`; второй список —
 * продовольствия `RESOURCE_MIN_FOOD..RESOURCE_MAX_FOOD − 1` с явным пропуском
 * [ResourceType.OLIVES] и [ResourceType.VINES] по тем же условиям.
 *
 * Последствие заглушек [com.bsl90.exp.julius.empire.empireCanProduceResource]
 * / [com.bsl90.exp.julius.empire.empireCanImportResource] (→ 0): в список
 * доступных попадают только производимые ресурсы + мясо при доступном причале
 * — до переноса `empire/city.c`.
 */
fun cityResourceDetermineAvailable() {
    for (i in 0 until RESOURCE_MAX) {
        available.resourceList.items[i] = 0
        available.foodList.items[i] = 0
    }
    available.resourceList.size = 0
    available.foodList.size = 0

    for (i in RESOURCE_MIN until RESOURCE_MAX) {
        if (empireCanProduceResource(i) != 0 || empireCanImportResource(i) != 0 ||
            (i == ResourceType.MEAT.value &&
                scenarioBuildingAllowed(BuildingType.WHARF.value) != 0)
        ) {
            available.resourceList.items[available.resourceList.size++] = i
        }
    }
    for (i in RESOURCE_MIN_FOOD until RESOURCE_MAX_FOOD) {
        if (i == ResourceType.OLIVES.value || i == ResourceType.VINES.value) {
            continue
        }
        if (empireCanProduceResource(i) != 0 || empireCanImportResource(i) != 0 ||
            (i == ResourceType.MEAT.value &&
                scenarioBuildingAllowed(BuildingType.WHARF.value) != 0)
        ) {
            available.foodList.items[available.foodList.size++] = i
        }
    }
}

/**
 * Расчёт доступных продовольствий и снабжения пшеницей (static-хелпер
 * `calculate_available_food`).
 *
 * Точный перенос `resource.c:231–295`: обнуление продовольционных счётчиков и
 * `granaries.*`; проход по занятым [BuildingType.GRANARY] с
 * [mapHasRoadAccessGranary] — `understaffed` при
 * `calc_percentage(num_workers, model.laborers) < 100`; `not_operating`
 * (< 50, с `not_operating_with_food` при наличии еды), иначе `operating` +
 * перенос еды в `granary_food_stored` + [tutorialOnFilledGranary] при
 * `amount_stored > 400`; подсчёт `granary_total_stored`/`food_types_available`;
 * `food_needed_per_month = calc_adjust_with_percentage(population, 50)`;
 * `food_supply_months` (деление; при нулевой потребности — 1/0 по наличию
 * еды); сценарная ветка [scenarioPropertyRomeSuppliesWheat] —
 * `food_types_available = 1`, `food_supply_months = 12`.
 *
 * Расхождение с C: `b.data.granary` — nullable ([com.bsl90.exp.julius.building.
 * GranaryData]?), обращение через safe-call с `?: 0` (в C указник никогда не
 * null для занятого зернохранилища — `building/Building.kt:810` инициализирует
 * [com.bsl90.exp.julius.building.GranaryData]).
 *
 * Последствие заглушки [Calc.calcPercentage] (→ 0): `pct_workers = 0` — каждое
 * зернохранилище с road access считается `understaffed` + `operating` (порог
 * 50 пройден) — до переноса `core/calc.c`.
 */
private fun calculateAvailableFood() {
    for (i in 0 until RESOURCE_MAX_FOOD) {
        cityData.resource.granaryFoodStored[i] = 0
    }
    cityData.resource.granaryTotalStored = 0
    cityData.resource.foodTypesAvailable = 0
    cityData.resource.foodSupplyMonths = 0
    cityData.resource.granaries.operating = 0
    cityData.resource.granaries.understaffed = 0
    cityData.resource.granaries.notOperating = 0
    cityData.resource.granaries.notOperatingWithFood = 0
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.type != BuildingType.GRANARY) {
            continue
        }
        b.hasRoadAccess = 0
        if (mapHasRoadAccessGranary(b.x, b.y, null) != 0) {
            b.hasRoadAccess = 1
            val pctWorkers = Calc.calcPercentage(
                b.numWorkers,
                ModelRegistry.modelGetBuilding(b.type).laborers,
            )
            if (pctWorkers < 100) {
                cityData.resource.granaries.understaffed++
            }
            val resourceStored = b.data.granary?.resourceStored
            var amountStored = 0
            for (r in RESOURCE_MIN_FOOD until RESOURCE_MAX_FOOD) {
                amountStored += resourceStored?.get(r) ?: 0
            }
            if (pctWorkers < 50) {
                cityData.resource.granaries.notOperating++
                if (amountStored > 0) {
                    cityData.resource.granaries.notOperatingWithFood++
                }
            } else {
                cityData.resource.granaries.operating++
                for (r in 0 until RESOURCE_MAX_FOOD) {
                    cityData.resource.granaryFoodStored[r] += resourceStored?.get(r) ?: 0
                }
                if (amountStored > 400) {
                    tutorialOnFilledGranary()
                }
            }
        }
    }
    for (i in RESOURCE_MIN_FOOD until RESOURCE_MAX_FOOD) {
        if (cityData.resource.granaryFoodStored[i] != 0) {
            cityData.resource.granaryTotalStored += cityData.resource.granaryFoodStored[i]
            cityData.resource.foodTypesAvailable++
        }
    }
    cityData.resource.foodNeededPerMonth =
        calcAdjustWithPercentage(cityData.population.population, 50)
    if (cityData.resource.foodNeededPerMonth > 0) {
        cityData.resource.foodSupplyMonths =
            cityData.resource.granaryTotalStored / cityData.resource.foodNeededPerMonth
    } else {
        // C-quirk: при нулевой потребности — 1 при наличии еды, иначе 0.
        cityData.resource.foodSupplyMonths =
            if (cityData.resource.granaryTotalStored > 0) 1 else 0
    }
    if (scenarioPropertyRomeSuppliesWheat() != 0) {
        cityData.resource.foodTypesAvailable = 1
        cityData.resource.foodSupplyMonths = 12
    }
}

/**
 * Расчёт складов продовольствия и сценарной поставки пшеницы
 * (`city_resource_calculate_food_stocks_and_supply_wheat`).
 *
 * Точный перенос `resource.c:297–308` — вызов [calculateAvailableFood] + при
 * [scenarioPropertyRomeSuppliesWheat] — `inventory[INVENTORY_WHEAT] = 200` у
 * всех занятых [BuildingType.MARKET].
 *
 * Расхождение с C: `b.data.market` — nullable, обращение через `!!` (в C
 * указник никогда не null для занятого рынка; прецедент — `building/House.kt`
 * с `data.house!!`).
 */
fun cityResourceCalculateFoodStocksAndSupplyWheat() {
    calculateAvailableFood()
    if (scenarioPropertyRomeSuppliesWheat() != 0) {
        for (i in 1 until MAX_BUILDINGS) {
            val b = buildingGet(i)
            if (b.state == BuildingState.IN_USE.value && b.type == BuildingType.MARKET) {
                b.data.market!!.inventory[INVENTORY_WHEAT] = 200
            }
        }
    }
}

/**
 * Пересчитывает остатки мастерских города по зданиям
 * (`city_resource_calculate_workshop_stocks`).
 *
 * Точный перенос `resource.c:310–333`: обнуление `stored_in_workshops`/
 * `space_in_workshops` для 6 типов мастерских; проход по занятым зданиям с
 * [buildingIsWorkshop] — road access (1 при полном доступе, иначе 0), при
 * доступе — `room = max(0, 2 − loads_stored)` в
 * `space_in_workshops[workshop_type]` и `loads_stored` в
 * `stored_in_workshops[workshop_type]`.
 *
 * Расхождение с C: `subtype.workshop_type` читается из
 * [com.bsl90.exp.julius.building.Building.subtypeHouseLevel] (union-алиас —
 * одно поле, зафиксировано в KDoc `building/Building.kt`).
 *
 * Последствие заглушки [mapHasRoadAccess] (→ 0): остатки мастерских не
 * начисляются до переноса `map/road_access.c`.
 */
fun cityResourceCalculateWorkshopStocks() {
    for (i in 0 until 6) {
        cityData.resource.storedInWorkshops[i] = 0
        cityData.resource.spaceInWorkshops[i] = 0
    }
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || !buildingIsWorkshop(b.type)) {
            continue
        }
        b.hasRoadAccess = 0
        if (mapHasRoadAccess(b.x, b.y, b.size, null) != 0) {
            b.hasRoadAccess = 1
            var room = 2 - b.loadsStored
            if (room < 0) {
                room = 0
            }
            // Union-алиас: subtype.workshop_type == subtype.house_level.
            val workshopResource = b.subtypeHouseLevel
            cityData.resource.spaceInWorkshops[workshopResource] += room
            cityData.resource.storedInWorkshops[workshopResource] += b.loadsStored
        }
    }
}

/**
 * Потребление еды домами города (`city_resource_consume_food`).
 *
 * Точный перенос `resource.c:335–377`: вызов [calculateAvailableFood]; сброс
 * `food_types_eaten` и `city_data.unused.unknown_00c0`; проход по занятым
 * домам (`house_size != 0`) — `amount_per_type =
 * calc_adjust_with_percentage(house_population, 50)` с делением на
 * `model_get_house(house_level)->food_types` при `num_types > 1`; ветка Рима
 * (пшеница, `food_types_eaten = 1`) или списание по типам еды
 * `INVENTORY_MIN_FOOD..INVENTORY_MAX_FOOD − 1` до `num_types`; в конце
 * `food_consumed_last_month = total_consumed`, перенос
 * `food_produced_this_month` в `food_produced_last_month` и сброс.
 *
 * C-quirk (дословно, `resource.c:361–365`): ветка «еда есть, но не хватает»
 * списывает остаток (`inventory[t] = 0`), но в `total_consumed` добавляет
 * полную `amount_per_type`.
 *
 * Расхождение с C: `b.data.house` — nullable, обращение через `!!` (в C
 * указник никогда не null для дома; прецедент — `building/House.kt`).
 *
 * Последствие заглушки [calcAdjustWithPercentage] (identity):
 * `amount_per_type = house_population` — до переноса `core/calc.c`.
 */
fun cityResourceConsumeFood() {
    calculateAvailableFood()
    cityData.resource.foodTypesEaten = 0
    cityData.unused.unknown00c0 = 0
    var totalConsumed = 0
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.IN_USE.value && b.houseSize != 0) {
            val numTypes = ModelRegistry.modelGetHouse(b.subtypeHouseLevel).foodTypes
            var amountPerType = calcAdjustWithPercentage(b.housePopulation, 50)
            if (numTypes > 1) {
                amountPerType /= numTypes
            }
            b.data.house!!.numFoods = 0
            if (scenarioPropertyRomeSuppliesWheat() != 0) {
                cityData.resource.foodTypesEaten = 1
                cityData.resource.foodTypesAvailable = 1
                b.data.house!!.inventory[INVENTORY_WHEAT] = amountPerType
                b.data.house!!.numFoods = 1
            } else if (numTypes > 0) {
                var t = INVENTORY_MIN_FOOD
                while (t < INVENTORY_MAX_FOOD && b.data.house!!.numFoods < numTypes) {
                    if (b.data.house!!.inventory[t] >= amountPerType) {
                        b.data.house!!.inventory[t] -= amountPerType
                        b.data.house!!.numFoods++
                        totalConsumed += amountPerType
                    } else if (b.data.house!!.inventory[t] != 0) {
                        // C-quirk: has food but not enough — списывает остаток,
                        // но считает полную amount_per_type.
                        b.data.house!!.inventory[t] = 0
                        b.data.house!!.numFoods++
                        totalConsumed += amountPerType
                    }
                    if (b.data.house!!.numFoods > cityData.resource.foodTypesEaten) {
                        cityData.resource.foodTypesEaten = b.data.house!!.numFoods
                    }
                    t++
                }
            }
        }
    }
    cityData.resource.foodConsumedLastMonth = totalConsumed
    cityData.resource.foodProducedLastMonth = cityData.resource.foodProducedThisMonth
    cityData.resource.foodProducedThisMonth = 0
}