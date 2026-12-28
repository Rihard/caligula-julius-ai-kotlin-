package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.city.cityBuildingsGetBarracks
import com.bsl90.exp.julius.city.cityFinanceProcessExport
import com.bsl90.exp.julius.city.cityFinanceProcessImport
import com.bsl90.exp.julius.city.cityMilitaryHasLegionaryLegions
import com.bsl90.exp.julius.city.cityResourceAddToWarehouse
import com.bsl90.exp.julius.city.cityResourceCount
import com.bsl90.exp.julius.city.cityResourceHasWorkshopWithRoom
import com.bsl90.exp.julius.city.cityResourceIsStockpiled
import com.bsl90.exp.julius.city.cityResourceLastUsedWarehouse
import com.bsl90.exp.julius.city.cityResourceRemoveFromWarehouse
import com.bsl90.exp.julius.city.cityResourceSetLastUsedWarehouse
import com.bsl90.exp.julius.city.ResourceType
import com.bsl90.exp.julius.core.Calc
import com.bsl90.exp.julius.core.calcDistanceWithPenalty
import com.bsl90.exp.julius.core.GROUP_BUILDING_WAREHOUSE_STORAGE_EMPTY
import com.bsl90.exp.julius.core.GROUP_BUILDING_WAREHOUSE_STORAGE_FILLED
import com.bsl90.exp.julius.core.imageGroup
import com.bsl90.exp.julius.empire.tradePriceBuy
import com.bsl90.exp.julius.empire.tradePriceSell
import com.bsl90.exp.julius.game.RESOURCE_IMAGE_STORAGE
import com.bsl90.exp.julius.game.RESOURCE_MAX_FOOD
import com.bsl90.exp.julius.game.RESOURCE_MIN
import com.bsl90.exp.julius.game.resourceImageOffset
import com.bsl90.exp.julius.game.resourceIsFood
import com.bsl90.exp.julius.game.resourceToWorkshopType
import com.bsl90.exp.julius.game.tutorialOnAddToWarehouse
import com.bsl90.exp.julius.game.WORKSHOP_NONE
import com.bsl90.exp.julius.map.mapHasRoadAccess
import com.bsl90.exp.julius.map.mapImageSet
import com.bsl90.exp.julius.map.mapPointStoreResult
import com.bsl90.exp.julius.map.MapPoint
import com.bsl90.exp.julius.scenario.scenarioPropertyRomeSuppliesWheat

/**
 * Склады — порт `building/warehouse.c` (+ `building/warehouse.h`).
 *
 * Логика складов города: учёт загрузок (`loads_stored`) по 8 частям склада
 * (`building_next`, цепочка из 9 зданий: главный + 8 частей), добавление и
 * снятие ресурсов со складов (в том числе при проклятии и при размещении
 * храмов/оракула), изображение ячейки склада, импорт/экспорт через торговые
 * цены, подбор склада для хранения и получения ресурса кладовщиком и
 * определение задачи кладовщика склада.
 *
 * C-особенности модуля:
 * - обход частей склада всегда `for (i = 0; i < 8; i++) space =
 *   building_next(space)`;
 * - `building_warehouse_for_storing` имеет два выхода (`int *understaffed` и
 *   `map_point *dst`) — объединены в [WarehouseForStoringResult] + параметр
 *   [MapPoint];
 * - `building_warehouse_determine_worker_task` пишет ресурс через выходной
 *   параметр `int *resource` — объединён с задачей в
 *   [WarehouseWorkerTaskResult];
 * - три static-хелперов зернохранилищ — `private fun` в этом файле.
 *
 * Union-поле `subtype.warehouse_resource_id` представлено отдельным полем
 * [Building.subtypeWarehouseResourceId] (`building/Building.kt`, D3).
 */

/**
 * Есть пустые части склада (`WAREHOUSE_ROOM` из `building/warehouse.h:8`) —
 * результат [buildingWarehouseGetSpaceInfo]: у склада есть пустые части.
 */
const val WAREHOUSE_ROOM = 0

/**
 * Склад заполнен (`WAREHOUSE_FULL` из `building/warehouse.h:9`) — результат
 * [buildingWarehouseGetSpaceInfo]: пустых частей нет и сумма загрузок ≥ 32.
 */
const val WAREHOUSE_FULL = 1

/**
 * Есть место, но загружено мало (`WAREHOUSE_SOME_ROOM` из
 * `building/warehouse.h:10`) — результат [buildingWarehouseGetSpaceInfo]:
 * пустых частей нет, но сумма загрузок < 32.
 */
const val WAREHOUSE_SOME_ROOM = 2

/**
 * Задача кладовщика не определена (`WAREHOUSE_TASK_NONE` из
 * `building/warehouse.h:14`) — складу не нужен кладовщик.
 */
const val WAREHOUSE_TASK_NONE = -1

/**
 * Задача кладовщика «получить ресурс» (`WAREHOUSE_TASK_GETTING` из
 * `building/warehouse.h:15`) — кладовщик идёт за ресурсом.
 */
const val WAREHOUSE_TASK_GETTING = 0

/**
 * Задача кладовщика «доставить ресурс» (`WAREHOUSE_TASK_DELIVERING` из
 * `building/warehouse.h:16`) — кладовщик доставляет ресурс (оружие в казармы,
 * сырьё в мастерские, еду в зернохранилище, вывоз при `empty_all`).
 */
const val WAREHOUSE_TASK_DELIVERING = 1

/**
 * Результат определения задачи кладовщика склада
 * (`building_warehouse_determine_worker_task`).
 *
 * В C функция возвращает `int` (задачу), а ресурс пишет через выходной
 * параметр `int *resource`; здесь оба выхода объединены в data class
 * (прецедент [com.bsl90.exp.julius.map.WaterOrientationResult]).
 *
 * @property task Задача кладовщика ([WAREHOUSE_TASK_NONE]/[WAREHOUSE_TASK_GETTING]/
 *   [WAREHOUSE_TASK_DELIVERING])
 * @property resource Идентификатор ресурса (значение enum [ResourceType])
 */
data class WarehouseWorkerTaskResult(
    val task: Int,
    val resource: Int,
)

/**
 * Результат подбора склада для хранения ресурса
 * (`building_warehouse_for_storing`).
 *
 * В C функция возвращает `min_building_id`, а число недоукомплектованных
 * складов пишет через выходной параметр `int *understaffed` (может быть NULL —
 * C-вызывающий `figuretype/cartpusher.c:385` не передаёт его; NULL-случай
 * эквивалентен игнорированию поля, т.е. 0). `dst` остаётся параметром
 * [MapPoint] (мутируется на месте — прецеденты [mapPointStoreResult],
 * [mapHasRoadAccess]).
 *
 * @property buildingId Идентификатор лучшего склада (0, если не найден)
 * @property understaffed Число недоукомплектованных складов-кандидатов
 */
data class WarehouseForStoringResult(
    val buildingId: Int,
    val understaffed: Int,
)

/**
 * Считает продукты, которые зернохранилища города готовы принять
 * (`determine_granary_accept_foods`, `warehouse.c:342–370`) — static-хелпер.
 *
 * При `scenario_property_rome_supplies_wheat()` — ранний выход 0 (Рим
 * снабжает город пшеницей, зернохранилища ничего не решают). Иначе обнуляет
 * [resources] и для каждого зернохранилища `GRANARY` в состоянии `IN_USE` с
 * дорожным доступом, укомплектованного на 100% и с
 * `resource_stored[RESOURCE_NONE] >= 1200`: если хранилище не `empty_all`,
 * для каждого продукта `0..RESOURCE_MAX_FOOD − 1` с состоянием не
 * `NOT_ACCEPTING` увеличивает `resources[r]` и отмечает приём.
 *
 * @param resources Выходной массив-аккумулятор продуктов (размер
 *   [RESOURCE_MAX_FOOD]); обнуляется внутри
 * @return 1, если хотя бы одно зернохранилище принимает продукты
 */
private fun determineGranaryAcceptFoods(resources: IntArray): Int {
    if (scenarioPropertyRomeSuppliesWheat() != 0) {
        return 0
    }
    for (i in 0 until RESOURCE_MAX_FOOD) {
        resources[i] = 0
    }
    var canAccept = 0
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.type != BuildingType.GRANARY || b.hasRoadAccess == 0) {
            continue
        }
        val pctWorkers = Calc.calcPercentage(b.numWorkers, ModelRegistry.modelGetBuilding(b.type).laborers)
        if (pctWorkers >= 100 && (b.data.granary?.resourceStored?.get(ResourceType.NONE.value) ?: 0) >= 1200) {
            val s = buildingStorageGet(b.storageId)
            if (s.emptyAll == 0) {
                for (r in 0 until RESOURCE_MAX_FOOD) {
                    if (s.resourceState[r] != BUILDING_STORAGE_STATE_NOT_ACCEPTING) {
                        resources[r]++
                        canAccept = 1
                    }
                }
            }
        }
    }
    return canAccept
}

/**
 * Считает продукты, которые зернохранилища города готовы получить
 * (`determine_granary_get_foods`, `warehouse.c:372–400`) — static-хелпер.
 *
 * Аналог [determineGranaryAcceptFoods], но порог `resource_stored[RESOURCE_NONE]
 * > 100` и состояние продукта `GETTING` (вместо «не `NOT_ACCEPTING`»).
 *
 * @param resources Выходной массив-аккумулятор продуктов (размер
 *   [RESOURCE_MAX_FOOD]); обнуляется внутри
 * @return 1, если хотя бы одно зернохранилище получает продукты
 */
private fun determineGranaryGetFoods(resources: IntArray): Int {
    if (scenarioPropertyRomeSuppliesWheat() != 0) {
        return 0
    }
    for (i in 0 until RESOURCE_MAX_FOOD) {
        resources[i] = 0
    }
    var canGet = 0
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.type != BuildingType.GRANARY || b.hasRoadAccess == 0) {
            continue
        }
        val pctWorkers = Calc.calcPercentage(b.numWorkers, ModelRegistry.modelGetBuilding(b.type).laborers)
        if (pctWorkers >= 100 && (b.data.granary?.resourceStored?.get(ResourceType.NONE.value) ?: 0) > 100) {
            val s = buildingStorageGet(b.storageId)
            if (s.emptyAll == 0) {
                for (r in 0 until RESOURCE_MAX_FOOD) {
                    if (s.resourceState[r] == BUILDING_STORAGE_STATE_GETTING) {
                        resources[r]++
                        canGet = 1
                    }
                }
            }
        }
    }
    return canGet
}

/**
 * Содержит ли часть склада не-stockpile еду из списка
 * (`contains_non_stockpiled_food`, `warehouse.c:402–421`) — static-хелпер.
 *
 * 0, если часть без `id` или без загрузок; 0, если ресурс части stockpile;
 * 1, если ресурс — еда ([resourceIsFood]) и `resources[resource] > 0`;
 * иначе 0. Индексация `resources[resource]` как в C: ресурсы еды 1..6 <
 * [RESOURCE_MAX_FOOD] = 7, граница не нарушается.
 *
 * @param space Часть склада
 * @param resources Массив продуктов из [determineGranaryAcceptFoods]/
 *   [determineGranaryGetFoods]
 * @return 1, если часть содержит не-stockpile еду из списка
 */
private fun containsNonStockpiledFood(space: Building, resources: IntArray): Int {
    if (space.id <= 0) {
        return 0
    }
    if (space.loadsStored <= 0) {
        return 0
    }
    val resource = space.subtypeWarehouseResourceId
    if (cityResourceIsStockpiled(resource)) {
        return 0
    }
    if (resourceIsFood(resource)) {
        if (resources[resource] > 0) {
            return 1
        }
    }
    return 0
}

/**
 * Информация о свободном месте склада (`building_warehouse_get_space_info`,
 * `warehouse.c:18–41`).
 *
 * Проходит по 8 частям склада (`building_next`, начиная с самого склада):
 * если у части `id <= 0` — ранний выход 0; если у части задан ресурс
 * (`subtypeWarehouseResourceId != 0`) — прибавляет `loadsStored` к
 * `totalLoads`, иначе увеличивает `emptySpaces`. По окончании: если
 * `emptySpaces > 0` — [WAREHOUSE_ROOM]; иначе если `totalLoads < 32` —
 * [WAREHOUSE_SOME_ROOM]; иначе [WAREHOUSE_FULL].
 *
 * @param warehouse Здание склада
 * @return [WAREHOUSE_ROOM]/[WAREHOUSE_SOME_ROOM]/[WAREHOUSE_FULL] или 0 при
 *   отсутствующей части
 */
fun buildingWarehouseGetSpaceInfo(warehouse: Building): Int {
    var totalLoads = 0
    var emptySpaces = 0
    var space = warehouse
    for (i in 0 until 8) {
        space = buildingNext(space)
        if (space.id <= 0) {
            return 0
        }
        if (space.subtypeWarehouseResourceId != 0) {
            totalLoads += space.loadsStored
        } else {
            emptySpaces++
        }
    }
    if (emptySpaces > 0) {
        return WAREHOUSE_ROOM
    } else if (totalLoads < 32) {
        return WAREHOUSE_SOME_ROOM
    } else {
        return WAREHOUSE_FULL
    }
}

/**
 * Количество единиц ресурса на складе (`building_warehouse_get_amount`,
 * `warehouse.c:43–57`).
 *
 * Проходит по 8 частям склада: если у части `id <= 0` — ранний выход 0;
 * иначе если ресурс части совпадает с [resource] — прибавляет `loadsStored`
 * к сумме.
 *
 * @param warehouse Здание склада
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @return Сумма `loadsStored` частей с ресурсом [resource] или 0 при
 *   отсутствующей части
 */
fun buildingWarehouseGetAmount(warehouse: Building, resource: Int): Int {
    var loads = 0
    var space = warehouse
    for (i in 0 until 8) {
        space = buildingNext(space)
        if (space.id <= 0) {
            return 0
        }
        if (space.subtypeWarehouseResourceId != 0 && space.subtypeWarehouseResourceId == resource) {
            loads += space.loadsStored
        }
    }
    return loads
}

/**
 * Добавляет ресурс в часть склада (`building_warehouse_add_resource`,
 * `warehouse.c:59–99`).
 *
 * Если `b.id <= 0` — 0. Определяет `findSpace` (ресурс части задан и не
 * совпадает с [resource], либо `loadsStored >= 4`, либо тип [BuildingType.WAREHOUSE]);
 * если `findSpace` — ищет часть от [buildingMain]: часть без `id` — ранний
 * выход 0; подходящая часть (ресурс не задан или совпадает) с
 * `loadsStored < 4` — цель, иначе 0. Затем: [cityResourceAddToWarehouse],
 * `subtypeWarehouseResourceId = resource`, `loadsStored++`,
 * [tutorialOnAddToWarehouse], [buildingWarehouseSpaceSetImage].
 *
 * Расхождение с C (механическое): C переприсваивает указатель `b = space`;
 * здесь локальная переменная `space` (инициализирована [b]) — семантика та же.
 *
 * @param b Здание склада (или его часть)
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @return 1, если ресурс добавлен; 0 — неверифицируемое здание или нет места
 */
fun buildingWarehouseAddResource(b: Building, resource: Int): Int {
    if (b.id <= 0) {
        return 0
    }
    // check building itself
    var findSpace = 0
    if (b.subtypeWarehouseResourceId != 0 && b.subtypeWarehouseResourceId != resource) {
        findSpace = 1
    } else if (b.loadsStored >= 4) {
        findSpace = 1
    } else if (b.type == BuildingType.WAREHOUSE) {
        findSpace = 1
    }
    var space = b
    if (findSpace != 0) {
        var spaceFound = 0
        var current = buildingMain(b)
        for (i in 0 until 8) {
            current = buildingNext(current)
            if (current.id == 0) {
                return 0
            }
            if (current.subtypeWarehouseResourceId == 0 || current.subtypeWarehouseResourceId == resource) {
                if (current.loadsStored < 4) {
                    spaceFound = 1
                    space = current
                    break
                }
            }
        }
        if (spaceFound == 0) {
            return 0
        }
    }
    cityResourceAddToWarehouse(resource, 1)
    space.subtypeWarehouseResourceId = resource
    space.loadsStored++
    tutorialOnAddToWarehouse()
    buildingWarehouseSpaceSetImage(space, resource)
    return 1
}

/**
 * Снимает ресурс со склада (`building_warehouse_remove_resource`,
 * `warehouse.c:101–132`).
 *
 * Возвращает остаток `amount` (сколько ещё нужно снять). Если тип
 * [warehouse] не [BuildingType.WAREHOUSE] — возвращает [amount] без изменений.
 * Иначе проходит по 8 частям: `amount <= 0` — вернуть 0; часть без `id` или
 * без нужного ресурса или с `loadsStored <= 0` — пропустить; если
 * `loadsStored > amount` — снять `amount` ([cityResourceRemoveFromWarehouse]),
 * уменьшить `loadsStored`, `amount = 0`; иначе снять все `loadsStored`,
 * уменьшить `amount`, обнулить `loadsStored` и сбросить ресурс части в
 * [ResourceType.NONE]; после снятия — [buildingWarehouseSpaceSetImage].
 *
 * @param warehouse Здание склада
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @param amount Количество единиц ресурса
 * @return Остаток `amount` (сколько ещё нужно снять) или 0 при `amount <= 0`
 */
fun buildingWarehouseRemoveResource(warehouse: Building, resource: Int, amount: Int): Int {
    // returns amount still needing removal
    if (warehouse.type != BuildingType.WAREHOUSE) {
        return amount
    }
    var amount = amount
    var space = warehouse
    for (i in 0 until 8) {
        if (amount <= 0) {
            return 0
        }
        space = buildingNext(space)
        if (space.id <= 0) {
            continue
        }
        if (space.subtypeWarehouseResourceId != resource || space.loadsStored <= 0) {
            continue
        }
        if (space.loadsStored > amount) {
            cityResourceRemoveFromWarehouse(resource, amount)
            space.loadsStored -= amount
            amount = 0
        } else {
            cityResourceRemoveFromWarehouse(resource, space.loadsStored)
            amount -= space.loadsStored
            space.loadsStored = 0
            space.subtypeWarehouseResourceId = ResourceType.NONE.value
        }
        buildingWarehouseSpaceSetImage(space, resource)
    }
    return amount
}

/**
 * Снимает ресурс со склада при проклятии (`building_warehouse_remove_resource_curse`,
 * `warehouse.c:134–158`).
 *
 * Если тип [warehouse] не [BuildingType.WAREHOUSE] — ничего не делает. Иначе
 * проходит по 8 частям, пока `amount > 0`: часть без `id` или с
 * `loadsStored <= 0` — пропустить; иначе снимает ресурс части по правилу
 * [buildingWarehouseRemoveResource] (частично или полностью) и обновляет
 * изображение. Ресурс для снятия берётся из самой части
 * (`subtypeWarehouseResourceId`).
 *
 * @param warehouse Здание склада
 * @param amount Количество единиц ресурса (в C — `CURSE_LOADS = 16`)
 */
fun buildingWarehouseRemoveResourceCurse(warehouse: Building, amount: Int) {
    if (warehouse.type != BuildingType.WAREHOUSE) {
        return
    }
    var amount = amount
    var space = warehouse
    for (i in 0 until 8) {
        if (amount <= 0) {
            break
        }
        space = buildingNext(space)
        if (space.id <= 0 || space.loadsStored <= 0) {
            continue
        }
        val resource = space.subtypeWarehouseResourceId
        if (space.loadsStored > amount) {
            cityResourceRemoveFromWarehouse(resource, amount)
            space.loadsStored -= amount
            amount = 0
        } else {
            cityResourceRemoveFromWarehouse(resource, space.loadsStored)
            amount -= space.loadsStored
            space.loadsStored = 0
            space.subtypeWarehouseResourceId = ResourceType.NONE.value
        }
        buildingWarehouseSpaceSetImage(space, resource)
    }
}

/**
 * Устанавливает изображение ячейки склада (`building_warehouse_space_set_image`,
 * `warehouse.c:160–171`).
 *
 * Если `loadsStored <= 0` — изображение группы
 * [GROUP_BUILDING_WAREHOUSE_STORAGE_EMPTY]; иначе группа
 * [GROUP_BUILDING_WAREHOUSE_STORAGE_FILLED] + `4 * (resource − 1)` +
 * [resourceImageOffset](`resource`, [RESOURCE_IMAGE_STORAGE]) +
 * `loadsStored − 1`. Записывает через [mapImageSet] в клетку
 * `space.gridOffset`.
 *
 * @param space Часть склада
 * @param resource Тип ресурса (значение enum [ResourceType])
 */
fun buildingWarehouseSpaceSetImage(space: Building, resource: Int) {
    val imageId: Int
    if (space.loadsStored <= 0) {
        imageId = imageGroup(GROUP_BUILDING_WAREHOUSE_STORAGE_EMPTY)
    } else {
        imageId = imageGroup(GROUP_BUILDING_WAREHOUSE_STORAGE_FILLED) +
            4 * (resource - 1) + resourceImageOffset(resource, RESOURCE_IMAGE_STORAGE) +
            space.loadsStored - 1
    }
    mapImageSet(space.gridOffset, imageId)
}

/**
 * Импортирует ресурс в часть склада (`building_warehouse_space_add_import`,
 * `warehouse.c:173–183`).
 *
 * [cityResourceAddToWarehouse](`resource`, 1), `loadsStored++`,
 * `subtypeWarehouseResourceId = resource`; затем `price = tradePriceBuy(resource)`,
 * [cityFinanceProcessImport](`price`); затем обновляет изображение ячейки.
 *
 * @param space Часть склада
 * @param resource Тип ресурса (значение enum [ResourceType])
 */
fun buildingWarehouseSpaceAddImport(space: Building, resource: Int) {
    cityResourceAddToWarehouse(resource, 1)
    space.loadsStored++
    space.subtypeWarehouseResourceId = resource

    val price = tradePriceBuy(resource)
    cityFinanceProcessImport(price)

    buildingWarehouseSpaceSetImage(space, resource)
}

/**
 * Экспортирует ресурс из части склада (`building_warehouse_space_remove_export`,
 * `warehouse.c:185–197`).
 *
 * [cityResourceRemoveFromWarehouse](`resource`, 1), `loadsStored--`; если
 * `loadsStored <= 0` — сбрасывает `subtypeWarehouseResourceId` в
 * [ResourceType.NONE]; затем `price = tradePriceSell(resource)`,
 * [cityFinanceProcessExport](`price`); затем обновляет изображение ячейки.
 *
 * @param space Часть склада
 * @param resource Тип ресурса (значение enum [ResourceType])
 */
fun buildingWarehouseSpaceRemoveExport(space: Building, resource: Int) {
    cityResourceRemoveFromWarehouse(resource, 1)
    space.loadsStored--
    if (space.loadsStored <= 0) {
        space.subtypeWarehouseResourceId = ResourceType.NONE.value
    }

    val price = tradePriceSell(resource)
    cityFinanceProcessExport(price)

    buildingWarehouseSpaceSetImage(space, resource)
}

/**
 * Массово добавляет ресурс на склады города (`building_warehouses_add_resource`,
 * `warehouse.c:199–215`).
 *
 * Round-robin обход: начинает с [cityResourceLastUsedWarehouse] и проходит
 * здания `buildingId + 1..MAX_BUILDINGS − 1` (с переходом на 1 при достижении
 * [MAX_BUILDINGS]), пока `amount > 0`: для здания в состоянии [BuildingState.IN_USE]
 * типа [BuildingType.WAREHOUSE] — сохраняет `buildingId` как last-used и
 * вызывает [buildingWarehouseAddResource] в цикле, пока возвращает 1 и
 * `amount > 0` (уменьшая `amount`).
 *
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @param amount Количество единиц ресурса
 */
fun buildingWarehousesAddResource(resource: Int, amount: Int) {
    var amount = amount
    var buildingId = cityResourceLastUsedWarehouse()
    for (i in 1 until MAX_BUILDINGS) {
        if (amount <= 0) {
            break
        }
        buildingId++
        if (buildingId >= MAX_BUILDINGS) {
            buildingId = 1
        }
        val b = buildingGet(buildingId)
        if (b.state == BuildingState.IN_USE.value && b.type == BuildingType.WAREHOUSE) {
            cityResourceSetLastUsedWarehouse(buildingId)
            while (amount > 0 && buildingWarehouseAddResource(b, resource) != 0) {
                amount--
            }
        }
    }
}

/**
 * Массово снимает ресурс со складов города (`building_warehouses_remove_resource`,
 * `warehouse.c:217–248`).
 *
 * Два прохода по складам города (здания [BuildingState.IN_USE] типа
 * [BuildingType.WAREHOUSE], обход с [cityResourceLastUsedWarehouse] и
 * переходом на 1 при достижении [MAX_BUILDINGS]), пока остаток > 0:
 * **первый проход** — только склады, у которых состояние ресурса в хранилище
 * (`buildingStorageGet(storageId).resourceState[resource]`) не
 * [BUILDING_STORAGE_STATE_GETTING]; **второй проход** — все склады без этого
 * фильтра. Для каждого выбранного склада — сохранить last-used и вызвать
 * [buildingWarehouseRemoveResource](`b`, `resource`, `amountLeft`).
 *
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @param amount Количество единиц ресурса
 * @return Сколько снято (`amount − amountLeft`)
 */
fun buildingWarehousesRemoveResource(resource: Int, amount: Int): Int {
    var amountLeft = amount
    var buildingId = cityResourceLastUsedWarehouse()
    // first go for non-getting warehouses
    for (i in 1 until MAX_BUILDINGS) {
        if (amountLeft <= 0) {
            break
        }
        buildingId++
        if (buildingId >= MAX_BUILDINGS) {
            buildingId = 1
        }
        val b = buildingGet(buildingId)
        if (b.state == BuildingState.IN_USE.value && b.type == BuildingType.WAREHOUSE) {
            if (buildingStorageGet(b.storageId).resourceState[resource] != BUILDING_STORAGE_STATE_GETTING) {
                cityResourceSetLastUsedWarehouse(buildingId)
                amountLeft = buildingWarehouseRemoveResource(b, resource, amountLeft)
            }
        }
    }
    // if that doesn't work, take it anyway
    for (i in 1 until MAX_BUILDINGS) {
        if (amountLeft <= 0) {
            break
        }
        buildingId++
        if (buildingId >= MAX_BUILDINGS) {
            buildingId = 1
        }
        val b = buildingGet(buildingId)
        if (b.state == BuildingState.IN_USE.value && b.type == BuildingType.WAREHOUSE) {
            cityResourceSetLastUsedWarehouse(buildingId)
            amountLeft = buildingWarehouseRemoveResource(b, resource, amountLeft)
        }
    }
    return amount - amountLeft
}

/**
 * Подбирает склад для хранения ресурса (`building_warehouse_for_storing`,
 * `warehouse.c:250–299`).
 *
 * Проходит по всем зданиям `1..MAX_BUILDINGS − 1`: пропустить не
 * [BuildingState.IN_USE]/не [BuildingType.WAREHOUSE_SPACE]; пропустить без
 * дорожного доступа (`hasRoadAccess == 0` или `distanceFromEntry <= 0`) или с
 * чужой дорожной сетью (`roadNetworkId`); пропустить главный склад
 * ([buildingMain]) с `id == srcBuildingId`; пропустить, если состояние
 * ресурса в хранилище главного склада [BUILDING_STORAGE_STATE_NOT_ACCEPTING]
 * или `emptyAll`; вычислить [Calc.calcPercentage](`numWorkers`, `laborers`)
 * главного склада — если < 100, увеличить счётчик недоукомплектованных
 * (`understaffed`) и пропустить. Для остальных: если часть пуста
 * (`subtypeWarehouseResourceId == NONE`) или совпадает с ресурсом и
 * `loadsStored < 4` — расстояние [calcDistanceWithPenalty],
 * иначе 0. Запомнить здание с минимальным расстоянием (`dist > 0 && dist <
 * minDist`). По окончании: если у лучшего здания `hasRoadAccess == 1` —
 * записать его координаты в [dst] ([mapPointStoreResult]); иначе
 * [mapHasRoadAccess](`x`, `y`, 3, `dst`) — при отсутствии дороги вернуть 0.
 *
 * C-особенность: при `minBuildingId = 0` вычисляет
 * `buildingMain(buildingGet(0))` — sentinel-здание 0 (C `warehouse.c:292`);
 * сохранено как есть.
 *
 * @param srcBuildingId Идентификатор исходного здания (исключается из кандидатов)
 * @param x Координата X исходной точки
 * @param y Координата Y исходной точки
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @param distanceFromEntry Расстояние до входа исходной точки
 * @param roadNetworkId Идентификатор дорожной сети
 * @param dst Точка для записи координат лучшего склада
 * @return [WarehouseForStoringResult]: id лучшего склада (0, если не найден)
 *   и число недоукомплектованных складов
 */
fun buildingWarehouseForStoring(
    srcBuildingId: Int,
    x: Int,
    y: Int,
    resource: Int,
    distanceFromEntry: Int,
    roadNetworkId: Int,
    dst: MapPoint,
): WarehouseForStoringResult {
    var minDist = 10000
    var minBuildingId = 0
    var understaffed = 0
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.type != BuildingType.WAREHOUSE_SPACE) {
            continue
        }
        if (b.hasRoadAccess == 0 || b.distanceFromEntry <= 0 || b.roadNetworkId != roadNetworkId) {
            continue
        }
        val buildingDst = buildingMain(b)
        if (srcBuildingId == buildingDst.id) {
            continue
        }
        val s = buildingStorageGet(buildingDst.storageId)
        if (s.resourceState[resource] == BUILDING_STORAGE_STATE_NOT_ACCEPTING || s.emptyAll != 0) {
            continue
        }
        val pctWorkers = Calc.calcPercentage(buildingDst.numWorkers, ModelRegistry.modelGetBuilding(buildingDst.type).laborers)
        if (pctWorkers < 100) {
            understaffed++
            continue
        }
        val dist: Int
        if (b.subtypeWarehouseResourceId == ResourceType.NONE.value) { // empty warehouse space
            dist = calcDistanceWithPenalty(b.x, b.y, x, y, distanceFromEntry, b.distanceFromEntry)
        } else if (b.subtypeWarehouseResourceId == resource && b.loadsStored < 4) {
            dist = calcDistanceWithPenalty(b.x, b.y, x, y, distanceFromEntry, b.distanceFromEntry)
        } else {
            dist = 0
        }
        if (dist > 0 && dist < minDist) {
            minDist = dist
            minBuildingId = i
        }
    }
    val b = buildingMain(buildingGet(minBuildingId))
    if (b.hasRoadAccess == 1) {
        mapPointStoreResult(b.x, b.y, dst)
    } else if (mapHasRoadAccess(b.x, b.y, 3, dst) == 0) {
        return WarehouseForStoringResult(0, understaffed)
    }
    return WarehouseForStoringResult(minBuildingId, understaffed)
}

/**
 * Подбирает склад для получения ресурса (`building_warehouse_for_getting`,
 * `warehouse.c:301–340`).
 *
 * Проходит по всем зданиям `1..MAX_BUILDINGS − 1`: пропустить не
 * [BuildingState.IN_USE]/не [BuildingType.WAREHOUSE] и совпадающие с
 * `src.id`; суммирует `loadsStored` частей с нужным ресурсом; если сумма > 0
 * и состояние ресурса в хранилище склада не [BUILDING_STORAGE_STATE_GETTING]
 * — вычисляет [calcDistanceWithPenalty](`b.x`, `b.y`, `src.x`, `src.y`,
 * `b.y`, `src.x`, `src.y`, `src.distanceFromEntry`, `b.distanceFromEntry`)
 * − `4 * loadsStored` и запоминает склад с минимумом. Если склад найден —
 * записывает в [dst] его `roadAccessX`/`roadAccessY` и возвращает его id;
 * иначе 0.
 *
 * @param src Исходное здание (кладовщик)
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @param dst Точка для записи координат дорожного доступа склада
 * @return Идентификатор лучшего склада или 0, если не найден
 */
fun buildingWarehouseForGetting(src: Building, resource: Int, dst: MapPoint): Int {
    var minDist = 10000
    var minBuilding: Building? = null
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.type != BuildingType.WAREHOUSE) {
            continue
        }
        if (i == src.id) {
            continue
        }
        var loadsStored = 0
        var space = b
        val s = buildingStorageGet(b.storageId)
        for (t in 0 until 8) {
            space = buildingNext(space)
            if (space.id > 0 && space.loadsStored > 0) {
                if (space.subtypeWarehouseResourceId == resource) {
                    loadsStored += space.loadsStored
                }
            }
        }
        if (loadsStored > 0 && s.resourceState[resource] != BUILDING_STORAGE_STATE_GETTING) {
            var dist = calcDistanceWithPenalty(
                b.x, b.y, src.x, src.y,
                src.distanceFromEntry, b.distanceFromEntry,
            )
            dist -= 4 * loadsStored
            if (dist < minDist) {
                minDist = dist
                minBuilding = b
            }
        }
    }
    val found = minBuilding
    return if (found != null) {
        mapPointStoreResult(found.roadAccessX, found.roadAccessY, dst)
        found.id
    } else {
        0
    }
}

/**
 * Определяет задачу кладовщика склада (`building_warehouse_determine_worker_task`,
 * `warehouse.c:423–530`).
 *
 * Вычисляет `pctWorkers = Calc.calcPercentage(numWorkers, laborers)`; если
 * < 50 — [WAREHOUSE_TASK_NONE]. Далее по порядку приоритетов:
 *
 * 1. **Получить ресурс**: для `r` в `RESOURCE_MIN..RESOURCE_MAX − 1`, если
 *    состояние `r` в хранилище склада [BUILDING_STORAGE_STATE_GETTING] и `r`
 *    не stockpile — считает `loadsStored` частей с ресурсом `r` и ёмкость
 *    `room` (пустые части +4, части с ресурсом `r` + `4 − loadsStored`); если
 *    `room >= 8`, `loadsStored <= 4` и `cityResourceCount(r) − loadsStored > 4`
 *    — [WAREHOUSE_TASK_GETTING] с ресурсом `r`.
 * 2. **Оружие в казармы**: если [buildingCountActive]([BuildingType.BARRACKS])
 *    > 0, [cityMilitaryHasLegionaryLegions] и оружие не stockpile — для
 *    казарм [buildingGet]([cityBuildingsGetBarracks]) с `loadsStored < 4` и
 *    той же дорожной сетью: если есть часть с оружием —
 *    [WAREHOUSE_TASK_DELIVERING] с [ResourceType.WEAPONS].
 * 3. **Сырьё в мастерские**: для первой загруженной части без stockpile-ресурса
 *    с [resourceToWorkshopType] != [WORKSHOP_NONE] и
 *    [cityResourceHasWorkshopWithRoom] — [WAREHOUSE_TASK_DELIVERING] с ресурсом
 *    части.
 * 4. **Еда в зернохранилище на получении**: если [determineGranaryGetFoods] —
 *    для первой части, содержащей не-stockpile еду из списка —
 *    [WAREHOUSE_TASK_DELIVERING] с ресурсом части.
 * 5. **Еда в зернохранилище на приёме**: если [determineGranaryAcceptFoods] и
 *    не [scenarioPropertyRomeSuppliesWheat] — аналогично.
 * 6. **Вывоз при `emptyAll`**: если хранилище склада `emptyAll` — для первой
 *    загруженной части [WAREHOUSE_TASK_DELIVERING] с ресурсом части.
 *
 * Иначе — [WAREHOUSE_TASK_NONE].
 *
 * Последствие заглушки [cityResourceCount] (→ 0): условие задачи GETTING
 * `cityResourceCount(r) − loadsStored > 4` при заглушке даёт
 * `0 − loadsStored > 4` = false — задача GETTING не выбирается до переноса
 * `city/resource.c` (Risks design.md).
 *
 * @param warehouse Здание склада
 * @return Задача кладовщика и ресурс (C-выходной параметр `int *resource`)
 */
fun buildingWarehouseDetermineWorkerTask(warehouse: Building): WarehouseWorkerTaskResult {
    val pctWorkers = Calc.calcPercentage(warehouse.numWorkers, ModelRegistry.modelGetBuilding(warehouse.type).laborers)
    if (pctWorkers < 50) {
        return WarehouseWorkerTaskResult(WAREHOUSE_TASK_NONE, 0)
    }
    val s = buildingStorageGet(warehouse.storageId)
    var space: Building
    // get resources
    for (r in RESOURCE_MIN until RESOURCE_MAX) {
        if (s.resourceState[r] != BUILDING_STORAGE_STATE_GETTING || cityResourceIsStockpiled(r)) {
            continue
        }
        var loadsStored = 0
        space = warehouse
        for (i in 0 until 8) {
            space = buildingNext(space)
            if (space.id > 0 && space.loadsStored > 0) {
                if (space.subtypeWarehouseResourceId == r) {
                    loadsStored += space.loadsStored
                }
            }
        }
        var room = 0
        space = warehouse
        for (i in 0 until 8) {
            space = buildingNext(space)
            if (space.id > 0) {
                if (space.loadsStored <= 0) {
                    room += 4
                }
                if (space.subtypeWarehouseResourceId == r) {
                    room += 4 - space.loadsStored
                }
            }
        }
        if (room >= 8 && loadsStored <= 4 && cityResourceCount(r) - loadsStored > 4) {
            return WarehouseWorkerTaskResult(WAREHOUSE_TASK_GETTING, r)
        }
    }
    // deliver weapons to barracks
    if (buildingCountActive(BuildingType.BARRACKS) > 0 && cityMilitaryHasLegionaryLegions() &&
        !cityResourceIsStockpiled(ResourceType.WEAPONS.value)
    ) {
        val barracks = buildingGet(cityBuildingsGetBarracks())
        if (barracks.loadsStored < 4 &&
            warehouse.roadNetworkId == barracks.roadNetworkId
        ) {
            space = warehouse
            for (i in 0 until 8) {
                space = buildingNext(space)
                if (space.id > 0 && space.loadsStored > 0 &&
                    space.subtypeWarehouseResourceId == ResourceType.WEAPONS.value
                ) {
                    return WarehouseWorkerTaskResult(WAREHOUSE_TASK_DELIVERING, ResourceType.WEAPONS.value)
                }
            }
        }
    }
    // deliver raw materials to workshops
    space = warehouse
    for (i in 0 until 8) {
        space = buildingNext(space)
        if (space.id > 0 && space.loadsStored > 0) {
            if (!cityResourceIsStockpiled(space.subtypeWarehouseResourceId)) {
                val workshopType = resourceToWorkshopType(space.subtypeWarehouseResourceId)
                if (workshopType != WORKSHOP_NONE && cityResourceHasWorkshopWithRoom(workshopType) != 0) {
                    return WarehouseWorkerTaskResult(WAREHOUSE_TASK_DELIVERING, space.subtypeWarehouseResourceId)
                }
            }
        }
    }
    // deliver food to getting granary
    val granaryResources = IntArray(RESOURCE_MAX_FOOD)
    if (determineGranaryGetFoods(granaryResources) != 0) {
        space = warehouse
        for (i in 0 until 8) {
            space = buildingNext(space)
            if (containsNonStockpiledFood(space, granaryResources) != 0) {
                return WarehouseWorkerTaskResult(WAREHOUSE_TASK_DELIVERING, space.subtypeWarehouseResourceId)
            }
        }
    }
    // deliver food to accepting granary
    if (determineGranaryAcceptFoods(granaryResources) != 0 && scenarioPropertyRomeSuppliesWheat() == 0) {
        space = warehouse
        for (i in 0 until 8) {
            space = buildingNext(space)
            if (containsNonStockpiledFood(space, granaryResources) != 0) {
                return WarehouseWorkerTaskResult(WAREHOUSE_TASK_DELIVERING, space.subtypeWarehouseResourceId)
            }
        }
    }
    // move goods to other warehouses
    if (s.emptyAll != 0) {
        space = warehouse
        for (i in 0 until 8) {
            space = buildingNext(space)
            if (space.id > 0 && space.loadsStored > 0) {
                return WarehouseWorkerTaskResult(WAREHOUSE_TASK_DELIVERING, space.subtypeWarehouseResourceId)
            }
        }
    }
    return WarehouseWorkerTaskResult(WAREHOUSE_TASK_NONE, 0)
}