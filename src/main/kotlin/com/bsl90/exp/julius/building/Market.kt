package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.city.ResourceType
import com.bsl90.exp.julius.city.cityResourceIsStockpiled
import com.bsl90.exp.julius.core.calcMaximumDistance
import com.bsl90.exp.julius.game.INVENTORY_FRUIT
import com.bsl90.exp.julius.game.INVENTORY_FURNITURE
import com.bsl90.exp.julius.game.INVENTORY_MAX_FOOD
import com.bsl90.exp.julius.game.INVENTORY_MEAT
import com.bsl90.exp.julius.game.INVENTORY_MIN_FOOD
import com.bsl90.exp.julius.game.INVENTORY_MIN_GOOD
import com.bsl90.exp.julius.game.INVENTORY_MAX_GOOD
import com.bsl90.exp.julius.game.INVENTORY_OIL
import com.bsl90.exp.julius.game.INVENTORY_POTTERY
import com.bsl90.exp.julius.game.INVENTORY_VEGETABLES
import com.bsl90.exp.julius.game.INVENTORY_WHEAT
import com.bsl90.exp.julius.game.INVENTORY_WINE
import com.bsl90.exp.julius.scenario.scenarioPropertyRomeSuppliesWheat

/**
 * Рынки — полный порт `building/market.c` (+ `building/market.h`).
 *
 * Логика рынка: максимум запаса еды ([buildingMarketGetMaxFoodStock]) и
 * товаров ([buildingMarketGetMaxGoodsStock]) в инвентаре рынка и выбор
 * здания-склада назначения для покупателя рынка
 * ([buildingMarketGetStorageDestination]) — обход зернохранилищ и складов с
 * дорожным доступом, учёт спроса на товары, приоритеты довоза.
 *
 * Порядок объявлений повторяет C-файл (структура, затем функции вперемешку
 * public/private); Kotlin-хелпер [marketData] — рядом с [ResourceData] до
 * первого использования.
 *
 * Заглушки зависимостей (вызываются как есть, `building/market.c:3–7`):
 * - [calcMaximumDistance] (`core/Calc.kt`, **заглушка** 0) — все кандидаты на
 *   расстоянии 0: первый прошедший фильтр в порядке реестра выигрывает
 *   (`0 < 40` — да, далее `0 < 0` — нет); выбор по близости вырождается в
 *   порядок реестра;
 * - [scenarioPropertyRomeSuppliesWheat] (`scenario/Property.kt`, **заглушка**
 *   0) — зернохранилища не пропускаются («Рим не снабжает пшеницей»);
 * - [buildingWarehouseGetAmount] (`building/Warehouse.kt`, **заглушка** 0) —
 *   товары складов никогда не накапливаются (`> 0` — всегда false);
 *   кандидаты — только еда зернохранилищ;
 * - [cityResourceIsStockpiled] (`city/Resource.kt`, **заглушка** `false`) —
 *   проверка складского остатка всегда «не складской» (но с
 *   `buildingWarehouseGetAmount = 0` не достигает влияния).
 */

/**
 * Аккумулятор ближайшего здания-поставщика ресурса — порт file-local
 * структуры `struct resource_data` (`building/market.c:9–13`).
 *
 * Используется как массив `resources[INVENTORY_MAX]` в
 * [buildingMarketGetStorageDestination] и как мутируемый параметр
 * [updateFoodResource] / [updateGoodResource] (C-указатель
 * `struct resource_data *data` → тот же объект по ссылке, мутация видна
 * вызывающему).
 *
 * Все поля `var` — C их присваивает (`data->num_buildings++`,
 * `data->distance =`, `data->building_id =`). Дефолт `distance = 40`
 * воспроизводит C-цикл инициализации (`market.c:68–72` явно ставит
 * `distance = 40` — это не `memset`-ноль); вне этого цикла дефолт отличается
 * от нуля C.
 */
private data class ResourceData(
    /** int building_id — идентификатор ближайшего здания-поставщика. */
    var buildingId: Int = 0,

    /** int distance — расстояние до ближайшего поставщика (сентинел 40). */
    var distance: Int = 40,

    /** int num_buildings — число зданий-поставщиков ресурса. */
    var numBuildings: Int = 0,
)

/**
 * Возвращает данные рынка здания (`data.market`).
 *
 * Kotlin-хелпер (не C-функция): C-union `building.data` в Kotlin
 * представлен nullable-полем [BuildingData.market]; для здания типа
 * [BuildingType.MARKET] он заполнен при создании, но для подстраховки
 * создаётся лениво и записывается в здание — мутации `fetchInventoryId` и
 * demand должны сохраняться в здании, а не во временной копии (прецедент —
 * `granaryData`, `building/Granary.kt:172`).
 *
 * @param b Здание рынка
 * @return Данные рынка
 */
private fun marketData(b: Building): MarketData =
    b.data.market ?: MarketData().also { b.data = b.data.copy(market = it) }

/**
 * Максимальный запас еды в инвентаре рынка
 * (`building_market_get_max_food_stock`, `building/market.c:15–27`;
 * `building/market.h:6`).
 *
 * Точный перенос: guard `market->id > 0 && market->type == BUILDING_MARKET`
 * (`market.c:18`); иначе 0 — инвентарь не читается. C-потребителей пока нет
 * (модуль ещё не портирован).
 *
 * @param market Здание рынка
 * @return Максимум инвентаря по слотам еды
 *   ([INVENTORY_MIN_FOOD] until [INVENTORY_MAX_FOOD]); 0 — не рынок или
 *   пустой id
 */
fun buildingMarketGetMaxFoodStock(market: Building): Int {
    var maxStock = 0
    if (market.id > 0 && market.type == BuildingType.MARKET) {
        val data = marketData(market)
        for (i in INVENTORY_MIN_FOOD until INVENTORY_MAX_FOOD) {
            val stock = data.inventory[i]
            if (stock > maxStock) {
                maxStock = stock
            }
        }
    }
    return maxStock
}

/**
 * Максимальный запас товаров в инвентаре рынка
 * (`building_market_get_max_goods_stock`, `building/market.c:29–41`;
 * `building/market.h:7`).
 *
 * Точный перенос: guard `market->id > 0 && market->type == BUILDING_MARKET`
 * (`market.c:32`); иначе 0 — инвентарь не читается. C-потребителей пока нет
 * (модуль ещё не портирован).
 *
 * @param market Здание рынка
 * @return Максимум инвентаря по слотам товаров
 *   ([INVENTORY_MIN_GOOD] until [INVENTORY_MAX_GOOD]); 0 — не рынок или
 *   пустой id
 */
fun buildingMarketGetMaxGoodsStock(market: Building): Int {
    var maxStock = 0
    if (market.id > 0 && market.type == BuildingType.MARKET) {
        val data = marketData(market)
        for (i in INVENTORY_MIN_GOOD until INVENTORY_MAX_GOOD) {
            val stock = data.inventory[i]
            if (stock > maxStock) {
                maxStock = stock
            }
        }
    }
    return maxStock
}

/**
 * Учитывает еду зернохранилища `b` в аккумуляторе ресурса
 * (`update_food_resource`, `building/market.c:43–52`; static-хелпер).
 *
 * Точный перенос: если в `resource_stored` есть ненулевой остаток ресурса —
 * число зданий-поставщиков увеличивается; при **строгом**
 * `distance < data.distance` (`market.c:47`) обновляются расстояние и
 * идентификатор ближайшего здания (при равенстве побеждает первое здание в
 * порядке реестра).
 *
 * Чтение `b.data.granary.resource_stored[resource]` — null-safe через
 * `?: 0` до сравнения: `b.data.granary?.resourceStored?.get(resource) != 0`
 * дало бы `true` при `granary == null` (`null != 0`). `granaryData` из
 * `building/Granary.kt` — private (file-local), поэтому локальный хелпер не
 * заводится.
 *
 * @param data Аккумулятор ресурса (мутируется на месте)
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @param b Здание-кандидат (только чтение)
 * @param distance Расстояние от рынка до здания
 */
private fun updateFoodResource(data: ResourceData, resource: Int, b: Building, distance: Int) {
    if ((b.data.granary?.resourceStored?.get(resource) ?: 0) != 0) {
        data.numBuildings++
        if (distance < data.distance) {
            data.distance = distance
            data.buildingId = b.id
        }
    }
}

/**
 * Учитывает товар склада `b` в аккумуляторе ресурса
 * (`update_good_resource`, `building/market.c:54–63`; static-хелпер).
 *
 * Точный перенос: если ресурс не складской
 * ([cityResourceIsStockpiled] — **заглушка** `false`) и на складе есть
 * остаток (`buildingWarehouseGetAmount` — **заглушка** 0, поэтому условие
 * всегда false и товары складов никогда не накапливаются), число зданий-
 * поставщиков увеличивается; при **строгом** `distance < data.distance`
 * (`market.c:58`) обновляются расстояние и идентификатор ближайшего здания.
 *
 * @param data Аккумулятор ресурса (мутируется на месте)
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @param b Здание-кандидат (только чтение)
 * @param distance Расстояние от рынка до здания
 */
private fun updateGoodResource(data: ResourceData, resource: Int, b: Building, distance: Int) {
    if (!cityResourceIsStockpiled(resource) && buildingWarehouseGetAmount(b, resource) > 0) {
        data.numBuildings++
        if (distance < data.distance) {
            data.distance = distance
            data.buildingId = b.id
        }
    }
}

/**
 * Возвращает здание-склад назначения для покупателя рынка
 * (`building_market_get_storage_destination`, `building/market.c:65–233`;
 * `building/market.h:8`; вызывается из
 * [com.bsl90.exp.julius.building.spawnFigureMarket]).
 *
 * Точный перенос:
 * 1. Массив аккумуляторов `resources[INVENTORY_MAX]` с C-инициализацией
 *    (`market.c:68–72` — дефолт [ResourceData.distance] = 40 воспроизводит
 *    `distance = 40`);
 * 2. Обход реестра `1 until MAX_BUILDINGS` (`market.c:73–104`): кандидаты —
 *    состояние [BuildingState.IN_USE], тип [BuildingType.GRANARY] /
 *    [BuildingType.WAREHOUSE], дорожный доступ, `distanceFromEntry > 0`, та
 *    же дорожная сеть, расстояние < 40; зернохранилище пропускается, если
 *    Рим снабжает пшеницей ([scenarioPropertyRomeSuppliesWheat] —
 *    **заглушка** 0, не пропускается);
 * 3. Суточный сброс спроса (`market.c:106–126`): каждый demand
 *    (`potteryDemand`, `furnitureDemand`, `oilDemand`, `wineDemand`)
 *    уменьшается на 1, если положителен; иначе число поставщиков товара
 *    обнуляется. Выполняется **до** проверки `can_go` и до всех приоритетов;
 * 4. Приоритеты (`market.c:138–227`): пустая своя еда (пшеница → овощи →
 *    фрукты → мясо) → пустой свой товар (керамика → мебель → масло → вино) →
 *    наименьший запас ниже 50 → резервный блок порогов еды. При срабатывании
 *    слот записывается в `fetchInventoryId` (C `unsigned char` → `Int`),
 *    возвращается id ближайшего поставщика.
 *
 * C-особенности, сохранённые как есть:
 * - ветка вина в блоке «наименьший запас < 50» (`market.c:204–207`) не
 *   обновляет `minStock` — выглядит как дефект C, перенесён дословно;
 * - резервный блок порогов (`market.c:209–227`) — последовательные `if` без
 *   `else`: последний подошедший вид побеждает;
 * - строгое `distance <` в [updateFoodResource] / [updateGoodResource]: при
 *   равенстве расстояний побеждает первое здание в порядке реестра.
 *
 * Последствия заглушек зависимостей (см. KDoc файла): с
 * [calcMaximumDistance] = 0 выбор по близости вырождается в первое здание-
 * кандидат в порядке реестра; с [buildingWarehouseGetAmount] = 0 товары
 * никогда не становятся причиной довоза — работают только приоритеты еды.
 *
 * @param market Здание рынка
 * @return Идентификатор здания-склада назначения; 0 — поставщиков нет или
 *   ничего не подошло (`fetchInventoryId` при этом не изменён)
 */
fun buildingMarketGetStorageDestination(market: Building): Int {
    val resources = Array(INVENTORY_MAX) { ResourceData() }
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value) {
            continue
        }
        if (b.type != BuildingType.GRANARY && b.type != BuildingType.WAREHOUSE) {
            continue
        }
        if (b.hasRoadAccess == 0 || b.distanceFromEntry <= 0 ||
            b.roadNetworkId != market.roadNetworkId
        ) {
            continue
        }
        val distance = calcMaximumDistance(market.x, market.y, b.x, b.y)
        if (distance >= 40) {
            continue
        }
        if (b.type == BuildingType.GRANARY) {
            if (scenarioPropertyRomeSuppliesWheat() != 0) {
                continue
            }
            updateFoodResource(resources[INVENTORY_WHEAT], ResourceType.WHEAT.value, b, distance)
            updateFoodResource(resources[INVENTORY_VEGETABLES], ResourceType.VEGETABLES.value, b, distance)
            updateFoodResource(resources[INVENTORY_FRUIT], ResourceType.FRUIT.value, b, distance)
            updateFoodResource(resources[INVENTORY_MEAT], ResourceType.MEAT.value, b, distance)
        } else if (b.type == BuildingType.WAREHOUSE) {
            // goods
            updateGoodResource(resources[INVENTORY_WINE], ResourceType.WINE.value, b, distance)
            updateGoodResource(resources[INVENTORY_OIL], ResourceType.OIL.value, b, distance)
            updateGoodResource(resources[INVENTORY_POTTERY], ResourceType.POTTERY.value, b, distance)
            updateGoodResource(resources[INVENTORY_FURNITURE], ResourceType.FURNITURE.value, b, distance)
        }
    }

    val md = marketData(market)

    // update demands
    if (md.potteryDemand != 0) {
        md.potteryDemand--
    } else {
        resources[INVENTORY_POTTERY].numBuildings = 0
    }
    if (md.furnitureDemand != 0) {
        md.furnitureDemand--
    } else {
        resources[INVENTORY_FURNITURE].numBuildings = 0
    }
    if (md.oilDemand != 0) {
        md.oilDemand--
    } else {
        resources[INVENTORY_OIL].numBuildings = 0
    }
    if (md.wineDemand != 0) {
        md.wineDemand--
    } else {
        resources[INVENTORY_WINE].numBuildings = 0
    }

    var canGo = 0
    for (i in 0 until INVENTORY_MAX) {
        if (resources[i].numBuildings != 0) {
            canGo = 1
            break
        }
    }
    if (canGo == 0) {
        return 0
    }
    // prefer food if we don't have it
    if (md.inventory[INVENTORY_WHEAT] == 0 && resources[INVENTORY_WHEAT].numBuildings != 0) {
        md.fetchInventoryId = INVENTORY_WHEAT
        return resources[INVENTORY_WHEAT].buildingId
    } else if (md.inventory[INVENTORY_VEGETABLES] == 0 && resources[INVENTORY_VEGETABLES].numBuildings != 0) {
        md.fetchInventoryId = INVENTORY_VEGETABLES
        return resources[INVENTORY_VEGETABLES].buildingId
    } else if (md.inventory[INVENTORY_FRUIT] == 0 && resources[INVENTORY_FRUIT].numBuildings != 0) {
        md.fetchInventoryId = INVENTORY_FRUIT
        return resources[INVENTORY_FRUIT].buildingId
    } else if (md.inventory[INVENTORY_MEAT] == 0 && resources[INVENTORY_MEAT].numBuildings != 0) {
        md.fetchInventoryId = INVENTORY_MEAT
        return resources[INVENTORY_MEAT].buildingId
    }
    // then prefer resource if we don't have it
    if (md.inventory[INVENTORY_POTTERY] == 0 && resources[INVENTORY_POTTERY].numBuildings != 0) {
        md.fetchInventoryId = INVENTORY_POTTERY
        return resources[INVENTORY_POTTERY].buildingId
    } else if (md.inventory[INVENTORY_FURNITURE] == 0 && resources[INVENTORY_FURNITURE].numBuildings != 0) {
        md.fetchInventoryId = INVENTORY_FURNITURE
        return resources[INVENTORY_FURNITURE].buildingId
    } else if (md.inventory[INVENTORY_OIL] == 0 && resources[INVENTORY_OIL].numBuildings != 0) {
        md.fetchInventoryId = INVENTORY_OIL
        return resources[INVENTORY_OIL].buildingId
    } else if (md.inventory[INVENTORY_WINE] == 0 && resources[INVENTORY_WINE].numBuildings != 0) {
        md.fetchInventoryId = INVENTORY_WINE
        return resources[INVENTORY_WINE].buildingId
    }
    // then prefer smallest stock below 50
    var minStock = 50
    var fetchInventory = -1
    if (resources[INVENTORY_WHEAT].numBuildings != 0 &&
        md.inventory[INVENTORY_WHEAT] < minStock
    ) {
        minStock = md.inventory[INVENTORY_WHEAT]
        fetchInventory = INVENTORY_WHEAT
    }
    if (resources[INVENTORY_VEGETABLES].numBuildings != 0 &&
        md.inventory[INVENTORY_VEGETABLES] < minStock
    ) {
        minStock = md.inventory[INVENTORY_VEGETABLES]
        fetchInventory = INVENTORY_VEGETABLES
    }
    if (resources[INVENTORY_FRUIT].numBuildings != 0 &&
        md.inventory[INVENTORY_FRUIT] < minStock
    ) {
        minStock = md.inventory[INVENTORY_FRUIT]
        fetchInventory = INVENTORY_FRUIT
    }
    if (resources[INVENTORY_MEAT].numBuildings != 0 &&
        md.inventory[INVENTORY_MEAT] < minStock
    ) {
        minStock = md.inventory[INVENTORY_MEAT]
        fetchInventory = INVENTORY_MEAT
    }
    if (resources[INVENTORY_POTTERY].numBuildings != 0 &&
        md.inventory[INVENTORY_POTTERY] < minStock
    ) {
        minStock = md.inventory[INVENTORY_POTTERY]
        fetchInventory = INVENTORY_POTTERY
    }
    if (resources[INVENTORY_FURNITURE].numBuildings != 0 &&
        md.inventory[INVENTORY_FURNITURE] < minStock
    ) {
        minStock = md.inventory[INVENTORY_FURNITURE]
        fetchInventory = INVENTORY_FURNITURE
    }
    if (resources[INVENTORY_OIL].numBuildings != 0 &&
        md.inventory[INVENTORY_OIL] < minStock
    ) {
        minStock = md.inventory[INVENTORY_OIL]
        fetchInventory = INVENTORY_OIL
    }
    // C-особенность (market.c:204–207): ветка вина НЕ обновляет minStock.
    if (resources[INVENTORY_WINE].numBuildings != 0 &&
        md.inventory[INVENTORY_WINE] < minStock
    ) {
        fetchInventory = INVENTORY_WINE
    }

    if (fetchInventory == -1) {
        // all items well stocked: pick food below threshold
        // C-особенность (market.c:209–227): последовательные if без else —
        // последний подошедший вид побеждает.
        if (resources[INVENTORY_WHEAT].numBuildings != 0 &&
            md.inventory[INVENTORY_WHEAT] < 600
        ) {
            fetchInventory = INVENTORY_WHEAT
        }
        if (resources[INVENTORY_VEGETABLES].numBuildings != 0 &&
            md.inventory[INVENTORY_VEGETABLES] < 400
        ) {
            fetchInventory = INVENTORY_VEGETABLES
        }
        if (resources[INVENTORY_FRUIT].numBuildings != 0 &&
            md.inventory[INVENTORY_FRUIT] < 400
        ) {
            fetchInventory = INVENTORY_FRUIT
        }
        if (resources[INVENTORY_MEAT].numBuildings != 0 &&
            md.inventory[INVENTORY_MEAT] < 400
        ) {
            fetchInventory = INVENTORY_MEAT
        }
    }
    if (fetchInventory < 0) {
        return 0
    }
    md.fetchInventoryId = fetchInventory
    return resources[fetchInventory].buildingId
}