package com.bsl90.exp.julius.game

import com.bsl90.exp.julius.city.ResourceType

/**
 * Игровые ресурсы — частичный порт `game/resource.c` (+ `game/resource.h`).
 *
 * Первый файл модуля `game/resource.c`. Перенесены объявления, используемые
 * `building/granary.c` и `building/industry.c`: константы границ ресурсов,
 * чистая функция [resourceIsFood], константы `WORKSHOP_*` (enum
 * `workshop_type`) и чистая функция [resourceToWorkshopType]; остальная часть
 * модуля будет дополняться при переносе соответствующих модулей.
 *
 * `RESOURCE_MAX = 16` здесь не дублируется: он уже перенесён в
 * [com.bsl90.exp.julius.building.RESOURCE_MAX] (`building/BuildingState.kt`).
 */

/**
 * Минимальный ресурс (`RESOURCE_MIN` из `game/resource.h:32`) — нижняя
 * граница диапазона ресурсов склада (`RESOURCE_MIN..RESOURCE_MAX − 1`).
 */
const val RESOURCE_MIN = 1

/**
 * Минимальный продукт — еда (`RESOURCE_MIN_FOOD` из `game/resource.h:34`):
 * [ResourceType.WHEAT]; нижняя граница цикла по продуктам
 * (`RESOURCE_MIN_FOOD..RESOURCE_MAX_FOOD − 1`).
 */
const val RESOURCE_MIN_FOOD = 1

/**
 * Максимальный продукт — еда (`RESOURCE_MAX_FOOD` из `game/resource.h:35`):
 * верхняя граница (не включительно) цикла по продуктам
 * (`RESOURCE_MIN_FOOD..RESOURCE_MAX_FOOD − 1`); [ResourceType.WINE] —
 * первый не-продукт.
 */
const val RESOURCE_MAX_FOOD = 7

/**
 * Пшеница в инвентаре (`INVENTORY_WHEAT` из `game/resource.h:39`) — индекс
 * слота пшеницы (нулевой слот еды) в `building.data.market.inventory` и
 * `building.data.house.inventory`; нижняя граница цикла по видам еды
 * ([INVENTORY_MIN_FOOD]). Полный размер инвентаря `INVENTORY_MAX = 8` уже
 * перенесён в [com.bsl90.exp.julius.building.INVENTORY_MAX]
 * (`building/BuildingState.kt:37`).
 */
const val INVENTORY_WHEAT = 0

/**
 * Овощи в инвентаре (`INVENTORY_VEGETABLES` из `game/resource.h:40`) — индекс
 * слота овощей в `building.data.market.inventory` и
 * `building.data.house.inventory`. Полный размер инвентаря `INVENTORY_MAX = 8`
 * уже перенесён в [com.bsl90.exp.julius.building.INVENTORY_MAX]
 * (`building/BuildingState.kt:37`).
 */
const val INVENTORY_VEGETABLES = 1

/**
 * Фрукты в инвентаре (`INVENTORY_FRUIT` из `game/resource.h:41`) — индекс
 * слота фруктов в `building.data.market.inventory` и
 * `building.data.house.inventory`. Полный размер инвентаря `INVENTORY_MAX = 8`
 * уже перенесён в [com.bsl90.exp.julius.building.INVENTORY_MAX]
 * (`building/BuildingState.kt:37`).
 */
const val INVENTORY_FRUIT = 2

/**
 * Мясо в инвентаре (`INVENTORY_MEAT` из `game/resource.h:42`) — индекс слота
 * мяса в `building.data.market.inventory` и
 * `building.data.house.inventory`. Полный размер инвентаря `INVENTORY_MAX = 8`
 * уже перенесён в [com.bsl90.exp.julius.building.INVENTORY_MAX]
 * (`building/BuildingState.kt:37`).
 */
const val INVENTORY_MEAT = 3

/**
 * Вино в инвентаре дома (`INVENTORY_WINE` из `game/resource.h:43`) — индекс
 * слот вина в `building.data.house.inventory`. Полный размер инвентаря
 * `INVENTORY_MAX = 8` уже перенесён в
 * [com.bsl90.exp.julius.building.INVENTORY_MAX] (`building/BuildingState.kt:37`).
 */
const val INVENTORY_WINE = 4

/**
 * Масло в инвентаре дома (`INVENTORY_OIL` из `game/resource.h:44`) — индекс
 * слота масла в `building.data.house.inventory`. Полный размер инвентаря
 * `INVENTORY_MAX = 8` уже перенесён в
 * [com.bsl90.exp.julius.building.INVENTORY_MAX] (`building/BuildingState.kt:37`).
 */
const val INVENTORY_OIL = 5

/**
 * Мебель в инвентаре дома (`INVENTORY_FURNITURE` из `game/resource.h:45`) —
 * индекс слота мебели в `building.data.house.inventory`. Полный размер
 * инвентаря `INVENTORY_MAX = 8` уже перенесён в
 * [com.bsl90.exp.julius.building.INVENTORY_MAX] (`building/BuildingState.kt:37`).
 */
const val INVENTORY_FURNITURE = 6

/**
 * Керамика в инвентаре дома (`INVENTORY_POTTERY` из `game/resource.h:46`) —
 * индекс слота керамики в `building.data.house.inventory`. Полный размер
 * инвентаря `INVENTORY_MAX = 8` уже перенесён в
 * [com.bsl90.exp.julius.building.INVENTORY_MAX] (`building/BuildingState.kt:37`).
 */
const val INVENTORY_POTTERY = 7

/**
 * Минимальный слот еды в инвентаре дома (`INVENTORY_MIN_FOOD` из
 * `game/resource.h:48`): [INVENTORY_WHEAT]; нижняя граница цикла по видам
 * еды (`INVENTORY_MIN_FOOD until INVENTORY_MAX_FOOD`). Полный размер
 * инвентаря `INVENTORY_MAX = 8` уже перенесён в
 * [com.bsl90.exp.julius.building.INVENTORY_MAX] (`building/BuildingState.kt:37`).
 */
const val INVENTORY_MIN_FOOD = 0

/**
 * Максимальный слот еды в инвентаре дома (`INVENTORY_MAX_FOOD` из
 * `game/resource.h:49`): верхняя граница (не включительно) цикла по видам
 * еды (`INVENTORY_MIN_FOOD until INVENTORY_MAX_FOOD`); [INVENTORY_WINE] —
 * первый не-продукт. Полный размер инвентаря `INVENTORY_MAX = 8` уже
 * перенесён в [com.bsl90.exp.julius.building.INVENTORY_MAX]
 * (`building/BuildingState.kt:37`).
 */
const val INVENTORY_MAX_FOOD = 4

/**
 * Минимальный слот товара в инвентаре (`INVENTORY_MIN_GOOD` из
 * `game/resource.h:50`): [INVENTORY_WINE]; нижняя граница цикла по видам
 * товаров (`INVENTORY_MIN_GOOD until INVENTORY_MAX_GOOD`). Полный размер
 * инвентаря `INVENTORY_MAX = 8` уже перенесён в
 * [com.bsl90.exp.julius.building.INVENTORY_MAX] (`building/BuildingState.kt:37`).
 */
const val INVENTORY_MIN_GOOD = 4

/**
 * Максимальный слот товара в инвентаре (`INVENTORY_MAX_GOOD` из
 * `game/resource.h:51`): верхняя граница (не включительно) цикла по видам
 * товаров (`INVENTORY_MIN_GOOD until INVENTORY_MAX_GOOD`); совпадает с
 * полным размером инвентаря `INVENTORY_MAX = 8`
 * ([com.bsl90.exp.julius.building.INVENTORY_MAX], `building/BuildingState.kt:37`).
 */
const val INVENTORY_MAX_GOOD = 8

/**
 * Мастерская не перерабатывает сырьё (`WORKSHOP_NONE` из `game/resource.h:56`)
 * — значение по умолчанию [resourceToWorkshopType] для ресурсов без переработки.
 */
const val WORKSHOP_NONE = 0

/**
 * Мастерская «оливки → масло» (`WORKSHOP_OLIVES_TO_OIL` из `game/resource.h:57`).
 */
const val WORKSHOP_OLIVES_TO_OIL = 1

/**
 * Мастерская «виноград → вино» (`WORKSHOP_VINES_TO_WINE` из `game/resource.h:58`).
 */
const val WORKSHOP_VINES_TO_WINE = 2

/**
 * Мастерская «железо → оружие» (`WORKSHOP_IRON_TO_WEAPONS` из `game/resource.h:59`).
 */
const val WORKSHOP_IRON_TO_WEAPONS = 3

/**
 * Мастерская «лес → мебель» (`WORKSHOP_TIMBER_TO_FURNITURE` из `game/resource.h:60`).
 */
const val WORKSHOP_TIMBER_TO_FURNITURE = 4

/**
 * Мастерская «глина → керамика» (`WORKSHOP_CLAY_TO_POTTERY` из `game/resource.h:61`).
 */
const val WORKSHOP_CLAY_TO_POTTERY = 5

/**
 * Изображение хранилища (`RESOURCE_IMAGE_STORAGE` из `game/resource.h:65`) —
 * тип изображения в [resourceImageOffset] для ячейки склада.
 *
 * Частичный порт enum `resource_image_type` (`game/resource.h:64–69`):
 * перенесено только значение, используемое `building/warehouse.c`
 * ([com.bsl90.exp.julius.building.buildingWarehouseSpaceSetImage]); остальные
 * члены (`RESOURCE_IMAGE_CART = 1`, `RESOURCE_IMAGE_FOOD_CART = 2`,
 * `RESOURCE_IMAGE_ICON = 3`) будут добавлены при переносе соответствующих
 * модулей.
 */
const val RESOURCE_IMAGE_STORAGE = 0

/**
 * Проверяет, является ли ресурс продуктом — едой (`resource_is_food`).
 *
 * Точный перенос `game/resource.c:21–25` — чистая функция сравнения:
 * `resource == RESOURCE_WHEAT || RESOURCE_VEGETABLES || RESOURCE_FRUIT ||
 * RESOURCE_MEAT` (прецедент полного переноса чистой функции из незавершённого
 * C-модуля — [com.bsl90.exp.julius.core.calcGeneralDirection]).
 *
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @return `true`, если ресурс — пшеница, овощи, фрукты или мясо
 */
fun resourceIsFood(resource: Int): Boolean {
    return resource == ResourceType.WHEAT.value || resource == ResourceType.VEGETABLES.value ||
        resource == ResourceType.FRUIT.value || resource == ResourceType.MEAT.value
}

/**
 * Возвращает тип переработки для ресурса (`resource_to_workshop_type`).
 *
 * Точный перенос `game/resource.c:27–43` — чистый switch без зависимостей
 * (`workshop_type resource_to_workshop_type(resource_type resource)` из
 * `game/resource.h:75`; прецедент полного переноса чистой функции из
 * незавершённого C-модуля — [resourceIsFood]).
 *
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @return Тип мастерской-переработчика: [WORKSHOP_OLIVES_TO_OIL],
 *   [WORKSHOP_VINES_TO_WINE], [WORKSHOP_IRON_TO_WEAPONS],
 *   [WORKSHOP_TIMBER_TO_FURNITURE] или [WORKSHOP_CLAY_TO_POTTERY];
 *   [WORKSHOP_NONE] — ресурс не перерабатывается
 */
fun resourceToWorkshopType(resource: Int): Int = when (resource) {
    ResourceType.OLIVES.value -> WORKSHOP_OLIVES_TO_OIL
    ResourceType.VINES.value -> WORKSHOP_VINES_TO_WINE
    ResourceType.IRON.value -> WORKSHOP_IRON_TO_WEAPONS
    ResourceType.TIMBER.value -> WORKSHOP_TIMBER_TO_FURNITURE
    ResourceType.CLAY.value -> WORKSHOP_CLAY_TO_POTTERY
    else -> WORKSHOP_NONE
}

/**
 * Смещение изображения ресурса по типу (`resource_image_offset`) —
 * **заглушка**.
 *
 * Точный перенос: `game/resource.c:6–19` возвращает смещение для мяса при
 * разрешённом причале (`scenario_building_allowed(BUILDING_WHARF)`):
 * [RESOURCE_IMAGE_STORAGE] → 40, `RESOURCE_IMAGE_CART` → 648,
 * `RESOURCE_IMAGE_FOOD_CART` → 8, `RESOURCE_IMAGE_ICON` → 11; для всех
 * остальных ресурсов и типов — 0 (`int resource_image_offset(resource_type
 * resource, resource_image_type type)` из `game/resource.h:71`; вызывается из
 * [com.bsl90.exp.julius.building.buildingWarehouseSpaceSetImage]).
 *
 * Заглушка: реализация `game/resource.c` ещё не перенесена; всегда
 * возвращается 0. Последствие: смещение мяса (40 для хранилища) не
 * применяется — изображение ячейки склада для мяса базовое; декоративно до
 * портов `core/image.c`/`map/image.c` (там [com.bsl90.exp.julius.core.
 * imageGroup] — тоже заглушка).
 *
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @param type Тип изображения ([RESOURCE_IMAGE_STORAGE] и др.)
 * @return Смещение изображения (пока 0)
 */
fun resourceImageOffset(resource: Int, type: Int): Int = 0