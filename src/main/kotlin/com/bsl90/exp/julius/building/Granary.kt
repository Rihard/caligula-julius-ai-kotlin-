package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.city.MESSAGE_FIRE
import com.bsl90.exp.julius.city.ResourceType
import com.bsl90.exp.julius.city.cityMessageDisableSoundForNextMessage
import com.bsl90.exp.julius.city.cityMessagePost
import com.bsl90.exp.julius.city.cityResourceAddProducedToGranary
import com.bsl90.exp.julius.city.cityResourceIsStockpiled
import com.bsl90.exp.julius.city.cityResourceRemoveFromGranary
import com.bsl90.exp.julius.core.Calc
import com.bsl90.exp.julius.core.calcDistanceWithPenalty
import com.bsl90.exp.julius.game.RESOURCE_MAX_FOOD
import com.bsl90.exp.julius.game.RESOURCE_MIN
import com.bsl90.exp.julius.game.RESOURCE_MIN_FOOD
import com.bsl90.exp.julius.game.resourceIsFood
import com.bsl90.exp.julius.map.MapPoint
import com.bsl90.exp.julius.map.mapPointStoreResult
import com.bsl90.exp.julius.map.mapRoutingUpdateLand
import com.bsl90.exp.julius.scenario.scenarioPropertyRomeSuppliesWheat
import com.bsl90.exp.julius.sound.SOUND_EFFECT_EXPLOSION
import com.bsl90.exp.julius.sound.soundEffectPlay

/**
 * Зернохранилища — порт `building/granary.c` (+ `building/granary.h`).
 *
 * Один C-модуль — один Kotlin-файл: хранение продовольствия по
 * 100-единичных загрузок (`ONE_LOAD`) с общим счётчиком свободного места
 * (`resource_stored[RESOURCE_NONE]`), добавление/снятие ресурсов, задачи
 * кладовщиков, пересчёт запасов «неполучающих» зернохранилищ, подбор
 * зернохранилища для складирования и получения еды, снятие ресурсов для
 * getting-доставки и события богов — благословение и проклятие складов.
 *
 * Kotlin-особенности переноса:
 * - выходной параметр `int *resource` → [GranaryGettingDeliverymanResult];
 * - аккумулятор `int *understaffed` → [GranaryForStoringResult];
 * - `map_point *dst` → параметр [MapPoint] (мутируется на месте через
 *   [mapPointStoreResult]);
 * - C-union `data.granary` → nullable-поле [BuildingData.granary]; доступ —
 *   через private-хелпер [granaryData] (ленивое создание, прецедент
 *   `building/BuildingState.kt:330`).
 *
 * C-потребители: `building/figure.c` (перенесён — `spawnFigureGranary`
 * вызывает [buildingGranaryDetermineWorkerTask]); `figuretype/cartpusher.c`,
 * `figuretype/market.c`, `city/gods.c`, `game/tick.c`, `game/file.c` (не
 * перенесены — остальные 9 функций пока никем не вызваны).
 */

// ---------------------------------------------------------------------------
// Константы (granary.c:14–18, granary.h:8–9)
// ---------------------------------------------------------------------------

/** Максимальное число «неполучающих» зернохранилищ (`MAX_GRANARIES`, `granary.c:14`). */
const val MAX_GRANARIES = 100

/** Размер одной загрузки продовольствия (`ONE_LOAD`, `granary.c:15`). */
const val ONE_LOAD = 100

/** Количество единиц в одной загрузке (`UNITS_PER_LOAD`, `granary.c:16`). */
const val UNITS_PER_LOAD = 100

/** Число загрузок, снимаемых проклятием (`CURSE_LOADS`, `granary.c:17`). */
const val CURSE_LOADS = 16

/**
 * Бесконечность для поиска минимума (`INFINITE`, `granary.c:18`).
 *
 * `private` — как C-`#define` (file-local): в пакете уже есть такой же
 * `private const val INFINITE` в `building/Barracks.kt` (`barracks.c:15`);
 * два публичных top-level с одинаковым именем конфликтуют.
 */
private const val INFINITE = 10000

/**
 * Задача кладовщика не определена (`GRANARY_TASK_NONE` из
 * `building/granary.h:8`) — зернохранилищу не нужен кладовщик.
 */
const val GRANARY_TASK_NONE = -1

/**
 * Задача кладовщика «получить еду» (`GRANARY_TASK_GETTING` из
 * `building/granary.h:9`) — кладовщик идёт за продуктом у другого
 * зернохранилища.
 */
const val GRANARY_TASK_GETTING = 0

// ---------------------------------------------------------------------------
// Static-состояние модуля (granary.c:20–27)
// ---------------------------------------------------------------------------

/**
 * Статические запасы «неполучающих» зернохранилищ
 * (`non_getting_granaries`, C-структура `granary.c:20–27`).
 *
 * Заполняется только [buildingGranariesCalculateStocks]; видимость
 * `private` — как C-`static` (недоступен из других translation unit).
 */
private object NonGettingGranaries {
    /** Идентификаторы зданий (`int building_ids[MAX_GRANARIES]`). */
    val buildingIds: IntArray = IntArray(MAX_GRANARIES)

    /** Число записанных зданий (`int num_items`). */
    var numItems: Int = 0

    /** Суммарный запас пшеницы (`int total_storage_wheat`). */
    var totalStorageWheat: Int = 0

    /** Суммарный запас овощей (`int total_storage_vegetables`). */
    var totalStorageVegetables: Int = 0

    /** Суммарный запас фруктов (`int total_storage_fruit`). */
    var totalStorageFruit: Int = 0

    /** Суммарный запас мяса (`int total_storage_meat`). */
    var totalStorageMeat: Int = 0
}

// ---------------------------------------------------------------------------
// Типы результатов (выходные параметры C)
// ---------------------------------------------------------------------------

/**
 * Результат снятия ресурсов для кладовщика getting-доставки
 * (`building_granary_remove_for_getting_deliveryman`).
 *
 * В C функция возвращает число загрузок (`max_amount / UNITS_PER_LOAD`), а
 * выбранный ресурс пишет через выходной параметр `int *resource`; здесь оба
 * выхода объединены в data class (прецедент [WarehouseWorkerTaskResult]).
 *
 * @property loads Число загрузок (`max_amount / UNITS_PER_LOAD`)
 * @property resource Выбранный продукт (значение enum [ResourceType])
 */
data class GranaryGettingDeliverymanResult(
    val loads: Int,
    val resource: Int,
)

/**
 * Результат подбора зернохранилища для складирования
 * (`building_granary_for_storing`).
 *
 * В C функция возвращает id здания, а `int *understaffed` — входной
 * аккумулятор недоукомплектованных кандидатов (C-потребитель
 * `figuretype/cartpusher.c` инициализирует 0 и суммирует по нескольким
 * вызовам); здесь начальное значение — параметр функции, обновлённое —
 * поле результата (прецедент `PlaceRoutedBuildingResult`).
 *
 * @property buildingId Id выбранного зернохранилища (0 — не найдено)
 * @property understaffed Обновлённый аккумулятор недоукомплектованных
 *     кандидатов (вход + 1 на каждого кандидата `< 100`% рабочих)
 */
data class GranaryForStoringResult(
    val buildingId: Int,
    val understaffed: Int,
)

// ---------------------------------------------------------------------------
// Private-хелперы (granary.c:29–38)
// ---------------------------------------------------------------------------

/**
 * Возвращает данные зернохранилища здания (`data.granary`).
 *
 * Kotlin-хелпер (не C-функция): C-union `building.data` в Kotlin
 * представлен nullable-полем [BuildingData.granary]; для здания типа
 * [BuildingType.GRANARY] он заполнен при создании (`buildingCreate`,
 * `building/Building.kt:796`), но для подстраховки создаётся лениво —
 * прецедент записи `building/BuildingState.kt:330`.
 *
 * @param b Здание
 * @return Данные зернохранилища
 */
private fun granaryData(b: Building): GranaryData =
    b.data.granary ?: GranaryData().also { b.data = b.data.copy(granary = it) }

/**
 * Количество единиц ресурса в зернохранилище (`get_amount`,
 * `granary.c:29–38`).
 *
 * Точный перенос: 0, если ресурс не еда ([resourceIsFood]) или тип здания
 * не [BuildingType.GRANARY]; иначе `data.granary.resource_stored[resource]`.
 *
 * @param granary Здание зернохранилища
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @return Количество единиц ресурса (0 — не еда или не зернохранилище)
 */
private fun getAmount(granary: Building, resource: Int): Int {
    if (!resourceIsFood(resource)) {
        return 0
    }
    if (granary.type != BuildingType.GRANARY) {
        return 0
    }
    return granaryData(granary).resourceStored[resource]
}

// ---------------------------------------------------------------------------
// Публичные функции (granary.c:40–453, в порядке C-файла)
// ---------------------------------------------------------------------------

/**
 * Добавляет ресурс в зернохранилище (`building_granary_add_resource`).
 *
 * Точный перенос `granary.c:40–65`: проверки `granary->id <= 0` (возврат 1 —
 * as-is с C), не-еда, не [BuildingType.GRANARY] и
 * `resource_stored[RESOURCE_NONE] <= 0` (нет места) → ранний возврат; при
 * `is_produced` — [cityResourceAddProducedToGranary](`ONE_LOAD`) до
 * перемещения; затем: при свободном месте `<= ONE_LOAD` — весь остаток
 * (свободное место обнуляется), иначе — ровно `ONE_LOAD`; возврат 1.
 *
 * @param granary Здание зернохранилища
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @param isProduced Пометка «произведено» (счётчик города растёт на `ONE_LOAD`)
 * @return 1 — добавлено (или `id <= 0`), 0 — не добавлено
 */
fun buildingGranaryAddResource(granary: Building, resource: Int, isProduced: Int): Int {
    if (granary.id <= 0) {
        return 1
    }
    if (!resourceIsFood(resource)) {
        return 0
    }
    if (granary.type != BuildingType.GRANARY) {
        return 0
    }
    val data = granaryData(granary)
    if (data.resourceStored[ResourceType.NONE.value] <= 0) {
        return 0 // no space
    }
    if (isProduced != 0) {
        cityResourceAddProducedToGranary(ONE_LOAD)
    }
    if (data.resourceStored[ResourceType.NONE.value] <= ONE_LOAD) {
        data.resourceStored[resource] += data.resourceStored[ResourceType.NONE.value]
        data.resourceStored[ResourceType.NONE.value] = 0
    } else {
        data.resourceStored[resource] += ONE_LOAD
        data.resourceStored[ResourceType.NONE.value] -= ONE_LOAD
    }
    return 1
}

/**
 * Снимает ресурс из зернохранилища (`building_granary_remove_resource`).
 *
 * Точный перенос `granary.c:67–82`: при `amount <= 0` — 0; иначе
 * `removed = min(resource_stored[resource], amount)`,
 * [cityResourceRemoveFromGranary](`resource`, `removed`), уменьшение
 * `resource_stored[resource]` на `removed`, увеличение
 * `resource_stored[RESOURCE_NONE]` на `removed` и возврат остатка
 * `amount − removed` (сколько не удалось снять — вход для следующего ресурса
 * в цепочке проклятия).
 *
 * @param granary Здание зернохранилища
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @param amount Количество единиц ресурса
 * @return Остаток — сколько не удалось снять (0 — снято полностью)
 */
fun buildingGranaryRemoveResource(granary: Building, resource: Int, amount: Int): Int {
    if (amount <= 0) {
        return 0
    }
    val data = granaryData(granary)
    val removed: Int
    if (data.resourceStored[resource] >= amount) {
        removed = amount
    } else {
        removed = data.resourceStored[resource]
    }
    cityResourceRemoveFromGranary(resource, removed)
    data.resourceStored[resource] -= removed
    data.resourceStored[ResourceType.NONE.value] += removed
    return amount - removed
}

/**
 * Снимает ресурсы для кладовщика getting-доставки
 * (`building_granary_remove_for_getting_deliveryman`).
 *
 * Точный перенос `granary.c:84–129`: среди четырёх продуктов выбирается тот,
 * у которого хранилище `dst` в состоянии [BUILDING_STORAGE_STATE_GETTING],
 * а `src` — нет, и который больше всего хранится в `src` (строгое
 * `> max_amount`); лимиты `max_amount` сверху 800 и свободным местом `dst`
 * (`resource_stored[RESOURCE_NONE]`); снятие через
 * [buildingGranaryRemoveResource]; возврат — число загрузок
 * `max_amount / UNITS_PER_LOAD` и выбранный ресурс (выходной параметр
 * `int *resource` → [GranaryGettingDeliverymanResult]).
 *
 * Последствие заглушки [buildingStorageGet] (все состояния
 * [BUILDING_STORAGE_STATE_ACCEPTING]): условие `GETTING` у `dst` никогда не
 * выполняется — `max_resource = 0`, снято 0, возвращено 0 загрузок до
 * переноса `building/storage.c`.
 *
 * @param src Здание-источник (откуда снимаются ресурсы)
 * @param dst Здание-получатель (у которого `dst` в состоянии `GETTING`)
 * @return Число загрузок и выбранный ресурс
 */
fun buildingGranaryRemoveForGettingDeliveryman(
    src: Building,
    dst: Building,
): GranaryGettingDeliverymanResult {
    val sSrc = buildingStorageGet(src.storageId)
    val sDst = buildingStorageGet(dst.storageId)

    var maxAmount = 0
    var maxResource = 0
    if (sDst.resourceState[ResourceType.WHEAT.value] == BUILDING_STORAGE_STATE_GETTING &&
        sSrc.resourceState[ResourceType.WHEAT.value] != BUILDING_STORAGE_STATE_GETTING
    ) {
        if (granaryData(src).resourceStored[ResourceType.WHEAT.value] > maxAmount) {
            maxAmount = granaryData(src).resourceStored[ResourceType.WHEAT.value]
            maxResource = ResourceType.WHEAT.value
        }
    }
    if (sDst.resourceState[ResourceType.VEGETABLES.value] == BUILDING_STORAGE_STATE_GETTING &&
        sSrc.resourceState[ResourceType.VEGETABLES.value] != BUILDING_STORAGE_STATE_GETTING
    ) {
        if (granaryData(src).resourceStored[ResourceType.VEGETABLES.value] > maxAmount) {
            maxAmount = granaryData(src).resourceStored[ResourceType.VEGETABLES.value]
            maxResource = ResourceType.VEGETABLES.value
        }
    }
    if (sDst.resourceState[ResourceType.FRUIT.value] == BUILDING_STORAGE_STATE_GETTING &&
        sSrc.resourceState[ResourceType.FRUIT.value] != BUILDING_STORAGE_STATE_GETTING
    ) {
        if (granaryData(src).resourceStored[ResourceType.FRUIT.value] > maxAmount) {
            maxAmount = granaryData(src).resourceStored[ResourceType.FRUIT.value]
            maxResource = ResourceType.FRUIT.value
        }
    }
    if (sDst.resourceState[ResourceType.MEAT.value] == BUILDING_STORAGE_STATE_GETTING &&
        sSrc.resourceState[ResourceType.MEAT.value] != BUILDING_STORAGE_STATE_GETTING
    ) {
        if (granaryData(src).resourceStored[ResourceType.MEAT.value] > maxAmount) {
            maxAmount = granaryData(src).resourceStored[ResourceType.MEAT.value]
            maxResource = ResourceType.MEAT.value
        }
    }

    if (maxAmount > 800) {
        maxAmount = 800
    }
    if (maxAmount > granaryData(dst).resourceStored[ResourceType.NONE.value]) {
        maxAmount = granaryData(dst).resourceStored[ResourceType.NONE.value]
    }
    buildingGranaryRemoveResource(src, maxResource, maxAmount)
    return GranaryGettingDeliverymanResult(maxAmount / UNITS_PER_LOAD, maxResource)
}

/**
 * Определяет задачу кладовщика зернохранилища
 * (`building_granary_determine_worker_task`).
 *
 * Точный перенос `granary.c:131–167`: процент рабочих
 * ([Calc.calcPercentage] от `num_workers` и `laborers` модели) `< 50` →
 * [GRANARY_TASK_NONE]; при `empty_all` — индекс первого продукта с ненулевым
 * запасом (`RESOURCE_MIN_FOOD..RESOURCE_MAX_FOOD − 1`, кладовщик выносит еду
 * в другое зернохранилище), иначе [GRANARY_TASK_NONE]; при
 * `resource_stored[RESOURCE_NONE] <= 0` — [GRANARY_TASK_NONE] (зернохранилище
 * полно, принимать нечего); при состоянии продукта
 * [BUILDING_STORAGE_STATE_GETTING] и сумме `non_getting_granaries` >
 * `ONE_LOAD` — [GRANARY_TASK_GETTING]
 * (`int building_granary_determine_worker_task(building *granary)` из
 * `building/granary.h:18`; вызывается из
 * [com.bsl90.exp.julius.building.spawnFigureGranary], который пишет результат
 * в `f->resourceId`).
 *
 * Последствие заглушки [Calc.calcPercentage] (всегда 0): процент рабочих
 * 0 < 50 → всегда [GRANARY_TASK_NONE] — кладовщик зернохранилища не
 * порождается до переноса `core/calc.c` и `building/model.c`.
 *
 * Последствие заглушки [buildingStorageGet] (все состояния
 * [BUILDING_STORAGE_STATE_ACCEPTING]): getting-ветки неактивны до переноса
 * `building/storage.c`.
 *
 * @param granary Здание зернохранилища
 * @return Задача кладовщика или индекс продукта еды
 */
fun buildingGranaryDetermineWorkerTask(granary: Building): Int {
    val pctWorkers =
        Calc.calcPercentage(granary.numWorkers, ModelRegistry.modelGetBuilding(granary.type).laborers)
    if (pctWorkers < 50) {
        return GRANARY_TASK_NONE
    }
    val s = buildingStorageGet(granary.storageId)
    if (s.emptyAll != 0) {
        // bring food to another granary
        for (i in RESOURCE_MIN_FOOD until RESOURCE_MAX_FOOD) {
            if (granaryData(granary).resourceStored[i] != 0) {
                return i
            }
        }
        return GRANARY_TASK_NONE
    }
    if (granaryData(granary).resourceStored[ResourceType.NONE.value] <= 0) {
        return GRANARY_TASK_NONE // granary full, nothing to get
    }
    if (s.resourceState[ResourceType.WHEAT.value] == BUILDING_STORAGE_STATE_GETTING &&
        NonGettingGranaries.totalStorageWheat > ONE_LOAD
    ) {
        return GRANARY_TASK_GETTING
    }
    if (s.resourceState[ResourceType.VEGETABLES.value] == BUILDING_STORAGE_STATE_GETTING &&
        NonGettingGranaries.totalStorageVegetables > ONE_LOAD
    ) {
        return GRANARY_TASK_GETTING
    }
    if (s.resourceState[ResourceType.FRUIT.value] == BUILDING_STORAGE_STATE_GETTING &&
        NonGettingGranaries.totalStorageFruit > ONE_LOAD
    ) {
        return GRANARY_TASK_GETTING
    }
    if (s.resourceState[ResourceType.MEAT.value] == BUILDING_STORAGE_STATE_GETTING &&
        NonGettingGranaries.totalStorageMeat > ONE_LOAD
    ) {
        return GRANARY_TASK_GETTING
    }
    return GRANARY_TASK_NONE
}

/**
 * Пересчитывает запасы «неполучающих» зернохранилищ
 * (`building_granaries_calculate_stocks`).
 *
 * Точный перенос `granary.c:169–213`: сброс [NonGettingGranaries]; обход
 * зданий `i = 1..MAX_BUILDINGS − 1`: пропуск не-[BuildingState.IN_USE]/не
 * [BuildingType.GRANARY] и зданий без доступа к дороге (`has_road_access`
 * или `distance_from_entry <= 0`); для остальных — суммы запасов продуктов,
 * чьё состояние хранилища не [BUILDING_STORAGE_STATE_GETTING], по продуктам
 * в `total_storage_*`; если сумма `> ONE_LOAD` — запись `i` в
 * `building_ids[num_items]` и увеличение `num_items` только при
 * `num_items < MAX_GRANARIES − 2` (запись — до проверки границы, as-is с C).
 *
 * Вызывается из `game/tick.c:129` (case 8) и `game/file.c:224` — не
 * перенесены.
 *
 * Последствие заглушки [buildingStorageGet] (все состояния
 * [BUILDING_STORAGE_STATE_ACCEPTING]): все продукты «неполучающие» — в
 * суммы попадает весь запас каждого здания до переноса `building/storage.c`.
 */
fun buildingGranariesCalculateStocks() {
    NonGettingGranaries.numItems = 0
    for (i in 0 until MAX_GRANARIES) {
        NonGettingGranaries.buildingIds[i] = 0
    }
    NonGettingGranaries.totalStorageWheat = 0
    NonGettingGranaries.totalStorageVegetables = 0
    NonGettingGranaries.totalStorageFruit = 0
    NonGettingGranaries.totalStorageMeat = 0

    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.type != BuildingType.GRANARY) {
            continue
        }
        if (b.hasRoadAccess == 0 || b.distanceFromEntry <= 0) {
            continue
        }
        val s = buildingStorageGet(b.storageId)
        var totalNonGetting = 0
        if (s.resourceState[ResourceType.WHEAT.value] != BUILDING_STORAGE_STATE_GETTING) {
            totalNonGetting += granaryData(b).resourceStored[ResourceType.WHEAT.value]
            NonGettingGranaries.totalStorageWheat += granaryData(b).resourceStored[ResourceType.WHEAT.value]
        }
        if (s.resourceState[ResourceType.VEGETABLES.value] != BUILDING_STORAGE_STATE_GETTING) {
            totalNonGetting += granaryData(b).resourceStored[ResourceType.VEGETABLES.value]
            NonGettingGranaries.totalStorageVegetables += granaryData(b).resourceStored[ResourceType.VEGETABLES.value]
        }
        if (s.resourceState[ResourceType.FRUIT.value] != BUILDING_STORAGE_STATE_GETTING) {
            totalNonGetting += granaryData(b).resourceStored[ResourceType.FRUIT.value]
            NonGettingGranaries.totalStorageFruit += granaryData(b).resourceStored[ResourceType.FRUIT.value]
        }
        if (s.resourceState[ResourceType.MEAT.value] != BUILDING_STORAGE_STATE_GETTING) {
            totalNonGetting += granaryData(b).resourceStored[ResourceType.MEAT.value]
            NonGettingGranaries.totalStorageMeat += granaryData(b).resourceStored[ResourceType.MEAT.value]
        }
        if (totalNonGetting > ONE_LOAD) {
            NonGettingGranaries.buildingIds[NonGettingGranaries.numItems] = i
            if (NonGettingGranaries.numItems < MAX_GRANARIES - 2) {
                NonGettingGranaries.numItems++
            }
        }
    }
}

/**
 * Подбирает зернохранилище для складирования еды
 * (`building_granary_for_storing`).
 *
 * Точный перенос `granary.c:215–262`: проверки — Рим поставляет пшеницу
 * ([scenarioPropertyRomeSuppliesWheat]), ресурс не еда или ресурс накоплен в
 * запасе ([cityResourceIsStockpiled]) без `force_on_stockpile` → 0; обход
 * зданий `i = 1..MAX_BUILDINGS − 1`: пропуск не-[BuildingState.IN_USE]/не
 * [BuildingType.GRANARY], без дороги, с чужой сетью дорог; при рабочих
 * `< 100`% — `understaffed + 1`, пропуск; при хранилище
 * [BUILDING_STORAGE_STATE_NOT_ACCEPTING]/`empty_all` — пропуск; при месте
 * `>= ONE_LOAD` — запоминание здания с минимумом
 * [calcDistanceWithPenalty](`b.x + 1, b.y + 1, x, y, distance_from_entry,
 * b.distance_from_entry`); запись `dst` — центр минимума
 * (`min->x + 1, min->y + 1`); возврат id минимума. При 0 кандидатах
 * `min_building_id = 0` → [buildingGet](`0`) → `dst = (1, 1)` (поле 0-го
 * здания), возврат 0.
 *
 * C-проверка `if (understaffed)` (nullable-указатель) в Kotlin не нужна —
 * аккумулятор передаётся значением всегда; начальное значение — параметр,
 * обновлённое — поле результата [GranaryForStoringResult].
 *
 * Последствие заглушки [Calc.calcPercentage] (всегда 0): все кандидаты
 * `< 100`% рабочих → `understaffed` растёт, `minBuildingId = 0` →
 * `dst = (1, 1)`, возврат 0 — до переноса `core/calc.c` и `building/model.c`.
 *
 * Последствие заглушки [buildingStorageGet] (все состояния
 * [BUILDING_STORAGE_STATE_ACCEPTING]): `NOT_ACCEPTING`/`empty_all`-кандидаты
 * не отсеиваются до переноса `building/storage.c`.
 *
 * Последствие [cityResourceIsStockpiled] (false): stockpile-ресурсы не
 * отсеиваются.
 *
 * @param x Координата X точки доставки
 * @param y Координата Y точки доставки
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @param distanceFromEntry Расстояние до входа точки доставки
 * @param roadNetworkId Идентификатор сети дорог
 * @param forceOnStockpile Пометка «складировать на stockpile несмотря на накопленность»
 * @param understaffed Начальное значение аккумулятора недоукомплектованных кандидатов
 * @param dst Точка для записи центра выбранного зернохранилища
 * @return Id выбранного зернохранилища и обновлённый аккумулятор
 */
fun buildingGranaryForStoring(
    x: Int,
    y: Int,
    resource: Int,
    distanceFromEntry: Int,
    roadNetworkId: Int,
    forceOnStockpile: Int,
    understaffed: Int,
    dst: MapPoint,
): GranaryForStoringResult {
    if (scenarioPropertyRomeSuppliesWheat() != 0) {
        return GranaryForStoringResult(0, understaffed)
    }
    if (!resourceIsFood(resource)) {
        return GranaryForStoringResult(0, understaffed)
    }
    if (cityResourceIsStockpiled(resource) && forceOnStockpile == 0) {
        return GranaryForStoringResult(0, understaffed)
    }
    var minDist = INFINITE
    var minBuildingId = 0
    var currentUnderstaffed = understaffed
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.type != BuildingType.GRANARY) {
            continue
        }
        if (b.hasRoadAccess == 0 || b.distanceFromEntry <= 0 || b.roadNetworkId != roadNetworkId) {
            continue
        }
        val pctWorkers =
            Calc.calcPercentage(b.numWorkers, ModelRegistry.modelGetBuilding(b.type).laborers)
        if (pctWorkers < 100) {
            // C: if (understaffed) *understaffed += 1; — указатель всегда передан
            currentUnderstaffed += 1
            continue
        }
        val s = buildingStorageGet(b.storageId)
        if (s.resourceState[resource] == BUILDING_STORAGE_STATE_NOT_ACCEPTING || s.emptyAll != 0) {
            continue
        }
        if (granaryData(b).resourceStored[ResourceType.NONE.value] >= ONE_LOAD) {
            // there is room
            val dist = calcDistanceWithPenalty(
                b.x + 1,
                b.y + 1,
                x,
                y,
                distanceFromEntry,
                b.distanceFromEntry,
            )
            if (dist < minDist) {
                minDist = dist
                minBuildingId = i
            }
        }
    }
    // deliver to center of granary
    val min = buildingGet(minBuildingId)
    mapPointStoreResult(min.x + 1, min.y + 1, dst)
    return GranaryForStoringResult(minBuildingId, currentUnderstaffed)
}

/**
 * Подбирает getting-зернохранилище для складирования еды
 * (`building_getting_granary_for_storing`).
 *
 * Точный перенос `granary.c:264–307` — как [buildingGranaryForStoring], но:
 * проверка stockpile ([cityResourceIsStockpiled]) без `force_on_stockpile`;
 * недоукомплектованные здания (`< 100`% рабочих) просто пропускаются (без
 * аккумулятора `understaffed`); кандидат должен иметь состояние хранилища
 * продукта ровно [BUILDING_STORAGE_STATE_GETTING] (и не `empty_all`);
 * свободное место — строго больше `ONE_LOAD` (`> ONE_LOAD`).
 *
 * Последствие заглушки [Calc.calcPercentage] (всегда 0): все кандидаты
 * `< 100`% рабочих → пропуск, `minBuildingId = 0` → `dst = (1, 1)`,
 * возврат 0 — до переноса `core/calc.c` и `building/model.c`.
 *
 * Последствие заглушки [buildingStorageGet] (все состояния
 * [BUILDING_STORAGE_STATE_ACCEPTING]): ни один кандидат не в состоянии
 * `GETTING` — кандидатов нет до переноса `building/storage.c`.
 *
 * Последствие [cityResourceIsStockpiled] (false): stockpile-ресурсы не
 * отсеиваются.
 *
 * @param x Координата X точки доставки
 * @param y Координата Y точки доставки
 * @param resource Тип ресурса (значение enum [ResourceType])
 * @param distanceFromEntry Расстояние до входа точки доставки
 * @param roadNetworkId Идентификатор сети дорог
 * @param dst Точка для записи центра выбранного зернохранилища
 * @return Id выбранного зернохранилища (0 — не найдено)
 */
fun buildingGettingGranaryForStoring(
    x: Int,
    y: Int,
    resource: Int,
    distanceFromEntry: Int,
    roadNetworkId: Int,
    dst: MapPoint,
): Int {
    if (scenarioPropertyRomeSuppliesWheat() != 0) {
        return 0
    }
    if (!resourceIsFood(resource)) {
        return 0
    }
    if (cityResourceIsStockpiled(resource)) {
        return 0
    }
    var minDist = INFINITE
    var minBuildingId = 0
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.type != BuildingType.GRANARY) {
            continue
        }
        if (b.hasRoadAccess == 0 || b.distanceFromEntry <= 0 || b.roadNetworkId != roadNetworkId) {
            continue
        }
        val pctWorkers =
            Calc.calcPercentage(b.numWorkers, ModelRegistry.modelGetBuilding(b.type).laborers)
        if (pctWorkers < 100) {
            continue
        }
        val s = buildingStorageGet(b.storageId)
        if (s.resourceState[resource] != BUILDING_STORAGE_STATE_GETTING || s.emptyAll != 0) {
            continue
        }
        if (granaryData(b).resourceStored[ResourceType.NONE.value] > ONE_LOAD) {
            // there is room
            val dist = calcDistanceWithPenalty(
                b.x + 1,
                b.y + 1,
                x,
                y,
                distanceFromEntry,
                b.distanceFromEntry,
            )
            if (dist < minDist) {
                minDist = dist
                minBuildingId = i
            }
        }
    }
    val min = buildingGet(minBuildingId)
    mapPointStoreResult(min.x + 1, min.y + 1, dst)
    return minBuildingId
}

/**
 * Подбирает зернохранилище для получения еды
 * (`building_granary_for_getting`).
 *
 * Точный перенос `granary.c:309–371`: проверки — `src` в состоянии
 * `empty_all`, Рим поставляет пшеницу или ни один продукт `src` не в
 * состоянии [BUILDING_STORAGE_STATE_GETTING] → 0; обход
 * [NonGettingGranaries].`buildingIds` до `numItems`: пропуск с чужой
 * `road_network_id`; подсчёт `amount_gettable` — запас кандидата по
 * продуктам `GETTING` у `src`, не-`GETTING` у кандидата; при `> 0` —
 * расстояние [calcDistanceWithPenalty], удвоенное при `amount_gettable <=
 * 400` (штраф за малый запас); выбор минимума; запись `dst` — центр
 * минимума; возврат id.
 *
 * C-баг as-is (`granary.c:357`): в `calc_distance_with_penalty` передаётся
 * `src->x + 1` дважды (вместо `src->y + 1` во втором аргументе) — расстояние
 * считается от неверной точки; сохранён с комментарием.
 *
 * @param src Здание-источник (у которого продукты в состоянии `GETTING`)
 * @param dst Точка для записи центра выбранного зернохранилища
 * @return Id выбранного зернохранилища (0 — не найдено)
 */
fun buildingGranaryForGetting(src: Building, dst: MapPoint): Int {
    val sSrc = buildingStorageGet(src.storageId)
    if (sSrc.emptyAll != 0) {
        return 0
    }
    if (scenarioPropertyRomeSuppliesWheat() != 0) {
        return 0
    }
    var isGetting = 0
    if (sSrc.resourceState[ResourceType.WHEAT.value] == BUILDING_STORAGE_STATE_GETTING ||
        sSrc.resourceState[ResourceType.VEGETABLES.value] == BUILDING_STORAGE_STATE_GETTING ||
        sSrc.resourceState[ResourceType.FRUIT.value] == BUILDING_STORAGE_STATE_GETTING ||
        sSrc.resourceState[ResourceType.MEAT.value] == BUILDING_STORAGE_STATE_GETTING
    ) {
        isGetting = 1
    }
    if (isGetting <= 0) {
        return 0
    }

    var minDist = INFINITE
    var minBuildingId = 0
    for (i in 0 until NonGettingGranaries.numItems) {
        val b = buildingGet(NonGettingGranaries.buildingIds[i])
        if (b.roadNetworkId != src.roadNetworkId) {
            continue
        }
        val s = buildingStorageGet(b.storageId)
        var amountGettable = 0
        if (sSrc.resourceState[ResourceType.WHEAT.value] == BUILDING_STORAGE_STATE_GETTING &&
            s.resourceState[ResourceType.WHEAT.value] != BUILDING_STORAGE_STATE_GETTING
        ) {
            amountGettable += granaryData(b).resourceStored[ResourceType.WHEAT.value]
        }
        if (sSrc.resourceState[ResourceType.VEGETABLES.value] == BUILDING_STORAGE_STATE_GETTING &&
            s.resourceState[ResourceType.VEGETABLES.value] != BUILDING_STORAGE_STATE_GETTING
        ) {
            amountGettable += granaryData(b).resourceStored[ResourceType.VEGETABLES.value]
        }
        if (sSrc.resourceState[ResourceType.FRUIT.value] == BUILDING_STORAGE_STATE_GETTING &&
            s.resourceState[ResourceType.FRUIT.value] != BUILDING_STORAGE_STATE_GETTING
        ) {
            amountGettable += granaryData(b).resourceStored[ResourceType.FRUIT.value]
        }
        if (sSrc.resourceState[ResourceType.MEAT.value] == BUILDING_STORAGE_STATE_GETTING &&
            s.resourceState[ResourceType.MEAT.value] != BUILDING_STORAGE_STATE_GETTING
        ) {
            amountGettable += granaryData(b).resourceStored[ResourceType.MEAT.value]
        }
        if (amountGettable > 0) {
            var dist = calcDistanceWithPenalty(
                b.x + 1,
                b.y + 1,
                src.x + 1,
                src.x + 1, // BUG: C передаёт src->x дважды (granary.c:357) — as-is
                src.distanceFromEntry,
                b.distanceFromEntry,
            )
            if (amountGettable <= 400) {
                dist *= 2 // penalty for less food
            }
            if (dist < minDist) {
                minDist = dist
                minBuildingId = b.id
            }
        }
    }
    val min = buildingGet(minBuildingId)
    mapPointStoreResult(min.x + 1, min.y + 1, dst)
    return minBuildingId
}

/**
 * Благословение зернохранилищ (`building_granary_bless`).
 *
 * Точный перенос `granary.c:373–405`: обход зданий
 * `i = 1..MAX_BUILDINGS − 1`, поиск в состоянии [BuildingState.IN_USE] типа
 * [BuildingType.GRANARY] здания с минимальной суммой еды ([getAmount] по
 * `RESOURCE_MIN_FOOD..RESOURCE_MAX_FOOD − 1`); затем самому пустому — по 6
 * загрузок каждой еды через [buildingGranaryAddResource] (без пометки
 * «произведено»): пшеница, овощи, фрукты, мясо — в этом порядке.
 *
 * Вызывается из `city/gods.c` — не перенесён.
 */
fun buildingGranaryBless() {
    var minStored = INFINITE
    var minBuilding: Building? = null
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.type != BuildingType.GRANARY) {
            continue
        }
        var totalStored = 0
        for (r in RESOURCE_MIN_FOOD until RESOURCE_MAX_FOOD) {
            totalStored += getAmount(b, r)
        }
        if (totalStored < minStored) {
            minStored = totalStored
            minBuilding = b
        }
    }
    val min = minBuilding ?: return
    for (n in 0 until 6) {
        buildingGranaryAddResource(min, ResourceType.WHEAT.value, 0)
    }
    for (n in 0 until 6) {
        buildingGranaryAddResource(min, ResourceType.VEGETABLES.value, 0)
    }
    for (n in 0 until 6) {
        buildingGranaryAddResource(min, ResourceType.FRUIT.value, 0)
    }
    for (n in 0 until 6) {
        buildingGranaryAddResource(min, ResourceType.MEAT.value, 0)
    }
}

/**
 * Проклятие складов и зернохранилищ (`building_granary_warehouse_curse`).
 *
 * Точный перенос `granary.c:407–453`: поиск среди зданий
 * [BuildingState.IN_USE] (`i = 1..MAX_BUILDINGS − 1`) с максимумом
 * `total_stored`: склад — сумма [buildingWarehouseGetAmount] по ресурсам
 * `RESOURCE_MIN..RESOURCE_MAX − 1`; зернохранилище — сумма еды
 * (`RESOURCE_MIN_FOOD..RESOURCE_MAX_FOOD − 1`) / [UNITS_PER_LOAD]; прочие —
 * пропуск. Не найден — выход. При `big`: [cityMessageDisableSoundForNextMessage],
 * [cityMessagePost](`0`, [MESSAGE_FIRE], `type`, `grid_offset`),
 * [buildingDestroyByFire], [soundEffectPlay]([SOUND_EFFECT_EXPLOSION]),
 * [mapRoutingUpdateLand]. Иначе: склад —
 * [buildingWarehouseRemoveResourceCurse](`CURSE_LOADS`); зернохранилище —
 * цепочка [buildingGranaryRemoveResource] по 4 продуктам: остаток
 * (`amount − removed`) передаётся следующему ресурсу (as-is с C).
 *
 * Вызывается из `city/gods.c:58,85,124` — не перенесён.
 *
 * Последствие заглушки [buildingWarehouseGetAmount] (всегда 0): склад всегда
 * «пустой» (`total_stored = 0`) — проклятие выбирает зернохранилище с
 * максимумом еды до переноса `building/warehouse.c`.
 *
 * @param big Пометка «большое проклятие» (пожар вместо снятия ресурсов)
 */
fun buildingGranaryWarehouseCurse(big: Int) {
    var maxStored = 0
    var maxBuilding: Building? = null
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value) {
            continue
        }
        var totalStored = 0
        if (b.type == BuildingType.WAREHOUSE) {
            for (r in RESOURCE_MIN until RESOURCE_MAX) {
                totalStored += buildingWarehouseGetAmount(b, r)
            }
        } else if (b.type == BuildingType.GRANARY) {
            for (r in RESOURCE_MIN_FOOD until RESOURCE_MAX_FOOD) {
                totalStored += getAmount(b, r)
            }
            totalStored /= UNITS_PER_LOAD
        } else {
            continue
        }
        if (totalStored > maxStored) {
            maxStored = totalStored
            maxBuilding = b
        }
    }
    val max = maxBuilding ?: return
    if (big != 0) {
        cityMessageDisableSoundForNextMessage()
        cityMessagePost(0, MESSAGE_FIRE, max.type.value, max.gridOffset)
        buildingDestroyByFire(max)
        soundEffectPlay(SOUND_EFFECT_EXPLOSION)
        mapRoutingUpdateLand()
    } else {
        if (max.type == BuildingType.WAREHOUSE) {
            buildingWarehouseRemoveResourceCurse(max, CURSE_LOADS)
        } else if (max.type == BuildingType.GRANARY) {
            var amount =
                buildingGranaryRemoveResource(max, ResourceType.WHEAT.value, CURSE_LOADS * UNITS_PER_LOAD)
            amount = buildingGranaryRemoveResource(max, ResourceType.VEGETABLES.value, amount)
            amount = buildingGranaryRemoveResource(max, ResourceType.FRUIT.value, amount)
            buildingGranaryRemoveResource(max, ResourceType.MEAT.value, amount)
        }
    }
}