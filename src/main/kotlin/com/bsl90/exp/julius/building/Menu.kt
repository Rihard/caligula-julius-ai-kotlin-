package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.city.ResourceType
import com.bsl90.exp.julius.city.cityBuildingsTriumphalArchAvailable
import com.bsl90.exp.julius.core.CONFIG_UI_ALLOW_CYCLING_TEMPLES
import com.bsl90.exp.julius.core.configGet
import com.bsl90.exp.julius.empire.empireCanProduceResource
import com.bsl90.exp.julius.empire.empireCanProduceResourcePotentially
import com.bsl90.exp.julius.game.TutorialBuildButtons
import com.bsl90.exp.julius.game.tutorialGetBuildButtons
import com.bsl90.exp.julius.scenario.scenarioBuildingAllowed

/**
 * Меню строительства — порт `building/menu.c` (+ `building/menu.h`).
 *
 * Один C-модуль — один Kotlin-файл: enum [BuildMenuGroup] (номера подменю),
 * статическая таблица пунктов [MENU_BUILDING_TYPE], состояние включённости
 * [menuEnabled], флаг изменения [changed] и функции меню.
 *
 * Последствия заглушек зависимостей (D11, фиксируются здесь один раз):
 * - [tutorialGetBuildButtons] = `TUT_BUILD_NORMAL` → всегда ветка
 *   [enableNormal], tutorial-наборы правил недостижимы;
 * - [scenarioBuildingAllowed] = 1 → все типы из списков включаются;
 * - [cityBuildingsTriumphalArchAvailable] = 0 → `TRIUMPHAL_ARCH` выключен;
 * - [empireCanProduceResource] = 0 → все десять ферм сырья выключены;
 * - [empireCanProduceResourcePotentially] = 0 → все пять мастерских
 *   выключены;
 * - [configGet](`CONFIG_UI_ALLOW_CYCLING_TEMPLES`) = 0 → слот 0 подменю 15/16
 *   (первый малый/большой храм) выключен.
 */

/**
 * Группа (номер подменю) меню строительства — порт enum `build_menu_group`
 * из `building/menu.h:6–26`.
 *
 * Значения 0–17 — номера подменю; `BUILD_MENU_MAX = 18` — граница обхода,
 * вынесена в отдельную константу [BUILD_MENU_MAX] (C-последний член enum).
 * Внутренние таблицы и функции работают с `Int`-индексами подменю (D1):
 * C сам передаёт enum как int.
 */
enum class BuildMenuGroup(val value: Int) {
    /** BUILD_MENU_VACANT_HOUSE = 0 — подменю пустого участка */
    VACANT_HOUSE(0),

    /** BUILD_MENU_CLEAR_LAND = 1 — подменю расчистки */
    CLEAR_LAND(1),

    /** BUILD_MENU_ROAD = 2 — подменю дороги */
    ROAD(2),

    /** BUILD_MENU_WATER = 3 — подменю воды (резервуар, акведук, фонтан, колодец) */
    WATER(3),

    /** BUILD_MENU_HEALTH = 4 — подменю здоровья */
    HEALTH(4),

    /** BUILD_MENU_TEMPLES = 5 — подменю храмы */
    TEMPLES(5),

    /** BUILD_MENU_EDUCATION = 6 — подменю образование */
    EDUCATION(6),

    /** BUILD_MENU_ENTERTAINMENT = 7 — подменю развлечения */
    ENTERTAINMENT(7),

    /** BUILD_MENU_ADMINISTRATION = 8 — подменю администрация */
    ADMINISTRATION(8),

    /** BUILD_MENU_ENGINEERING = 9 — подменю инженерия */
    ENGINEERING(9),

    /** BUILD_MENU_SECURITY = 10 — подменю безопасность */
    SECURITY(10),

    /** BUILD_MENU_INDUSTRY = 11 — подменю экономика */
    INDUSTRY(11),

    /** BUILD_MENU_FARMS = 12 — вложенное подменю «фермы» */
    FARMS(12),

    /** BUILD_MENU_RAW_MATERIALS = 13 — вложенное подменю «сырьё» */
    RAW_MATERIALS(13),

    /** BUILD_MENU_WORKSHOPS = 14 — вложенное подменю «мастерские» */
    WORKSHOPS(14),

    /** BUILD_MENU_SMALL_TEMPLES = 15 — вложенное подменю «малые храмы» */
    SMALL_TEMPLES(15),

    /** BUILD_MENU_LARGE_TEMPLES = 16 — вложенное подменю «большие храмы» */
    LARGE_TEMPLES(16),

    /** BUILD_MENU_FORTS = 17 — вложенное подменю «форты» */
    FORTS(17);

    companion object {
        /**
         * Возвращает группу по числовому значению или `null`.
         *
         * @param value Числовое значение группы
         * @return Группа или `null`, если не найдена
         */
        fun fromValue(value: Int): BuildMenuGroup? = entries.find { it.value == value }
    }
}

/**
 * Максимальное число слотов в подменю (`BUILD_MENU_ITEM_MAX`, `menu.c:9`).
 */
const val BUILD_MENU_ITEM_MAX = 30

/**
 * Число подменю (`BUILD_MENU_MAX`, `menu.h:25`) — граница обхода таблиц
 * [MENU_BUILDING_TYPE] и [menuEnabled].
 */
const val BUILD_MENU_MAX = 18

/**
 * Таблица пунктов меню `MENU_BUILDING_TYPE[BUILD_MENU_MAX][BUILD_MENU_ITEM_MAX]`
 * (`menu.c:11–40`) — типы зданий подменю в C-порядке с терминатором 0 в конце
 * каждой строки; остальные слоты — 0 (C-инициализация частичными списками
 * дополняет нулями, здесь нули дописаны явно, D2).
 *
 * Строки 0–11 — главные подменю, строки 12–17 — вложенные (фермы, сырьё,
 * мастерские, малые храмы, большие храмы, форты).
 */
private val MENU_BUILDING_TYPE: Array<IntArray> = arrayOf(
    // 0: BUILD_MENU_VACANT_HOUSE
    intArrayOf(
        BuildingType.HOUSE_VACANT_LOT.value, 0,
        0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0,
        0, 0
    ),
    // 1: BUILD_MENU_CLEAR_LAND
    intArrayOf(
        BuildingType.CLEAR_LAND.value, 0,
        0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0,
        0, 0
    ),
    // 2: BUILD_MENU_ROAD
    intArrayOf(
        BuildingType.ROAD.value, 0,
        0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0,
        0, 0
    ),
    // 3: BUILD_MENU_WATER
    intArrayOf(
        BuildingType.DRAGGABLE_RESERVOIR.value, BuildingType.AQUEDUCT.value,
        BuildingType.FOUNTAIN.value, BuildingType.WELL.value, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0
    ),
    // 4: BUILD_MENU_HEALTH
    intArrayOf(
        BuildingType.BARBER.value, BuildingType.BATHHOUSE.value,
        BuildingType.DOCTOR.value, BuildingType.HOSPITAL.value, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0
    ),
    // 5: BUILD_MENU_TEMPLES
    intArrayOf(
        BuildingType.MENU_SMALL_TEMPLES.value, BuildingType.MENU_LARGE_TEMPLES.value,
        BuildingType.ORACLE.value, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0
    ),
    // 6: BUILD_MENU_EDUCATION
    intArrayOf(
        BuildingType.SCHOOL.value, BuildingType.ACADEMY.value,
        BuildingType.LIBRARY.value, BuildingType.MISSION_POST.value, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0
    ),
    // 7: BUILD_MENU_ENTERTAINMENT
    intArrayOf(
        BuildingType.THEATER.value, BuildingType.AMPHITHEATER.value,
        BuildingType.COLOSSEUM.value, BuildingType.HIPPODROME.value,
        BuildingType.GLADIATOR_SCHOOL.value, BuildingType.LION_HOUSE.value,
        BuildingType.ACTOR_COLONY.value, BuildingType.CHARIOT_MAKER.value, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0
    ),
    // 8: BUILD_MENU_ADMINISTRATION
    intArrayOf(
        BuildingType.FORUM.value, BuildingType.SENATE.value,
        BuildingType.GOVERNORS_HOUSE.value, BuildingType.GOVERNORS_VILLA.value,
        BuildingType.GOVERNORS_PALACE.value, BuildingType.SMALL_STATUE.value,
        BuildingType.MEDIUM_STATUE.value, BuildingType.LARGE_STATUE.value,
        BuildingType.TRIUMPHAL_ARCH.value, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0
    ),
    // 9: BUILD_MENU_ENGINEERING
    intArrayOf(
        BuildingType.GARDENS.value, BuildingType.PLAZA.value,
        BuildingType.ENGINEERS_POST.value, BuildingType.LOW_BRIDGE.value,
        BuildingType.SHIP_BRIDGE.value, BuildingType.SHIPYARD.value,
        BuildingType.DOCK.value, BuildingType.WHARF.value, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0
    ),
    // 10: BUILD_MENU_SECURITY
    intArrayOf(
        BuildingType.WALL.value, BuildingType.TOWER.value,
        BuildingType.GATEHOUSE.value, BuildingType.PREFECTURE.value,
        BuildingType.FORT.value, BuildingType.MILITARY_ACADEMY.value,
        BuildingType.BARRACKS.value, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0
    ),
    // 11: BUILD_MENU_INDUSTRY
    intArrayOf(
        BuildingType.MENU_FARMS.value, BuildingType.MENU_RAW_MATERIALS.value,
        BuildingType.MENU_WORKSHOPS.value, BuildingType.MARKET.value,
        BuildingType.GRANARY.value, BuildingType.WAREHOUSE.value, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0
    ),
    // 12: BUILD_MENU_FARMS (вложенное)
    intArrayOf(
        BuildingType.WHEAT_FARM.value, BuildingType.VEGETABLE_FARM.value,
        BuildingType.FRUIT_FARM.value, BuildingType.OLIVE_FARM.value,
        BuildingType.VINES_FARM.value, BuildingType.PIG_FARM.value, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0
    ),
    // 13: BUILD_MENU_RAW_MATERIALS (вложенное)
    intArrayOf(
        BuildingType.CLAY_PIT.value, BuildingType.MARBLE_QUARRY.value,
        BuildingType.IRON_MINE.value, BuildingType.TIMBER_YARD.value, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0
    ),
    // 14: BUILD_MENU_WORKSHOPS (вложенное)
    intArrayOf(
        BuildingType.WINE_WORKSHOP.value, BuildingType.OIL_WORKSHOP.value,
        BuildingType.WEAPONS_WORKSHOP.value, BuildingType.FURNITURE_WORKSHOP.value,
        BuildingType.POTTERY_WORKSHOP.value, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0
    ),
    // 15: BUILD_MENU_SMALL_TEMPLES (вложенное)
    intArrayOf(
        BuildingType.MENU_SMALL_TEMPLES.value, BuildingType.SMALL_TEMPLE_CERES.value,
        BuildingType.SMALL_TEMPLE_NEPTUNE.value, BuildingType.SMALL_TEMPLE_MERCURY.value,
        BuildingType.SMALL_TEMPLE_MARS.value, BuildingType.SMALL_TEMPLE_VENUS.value, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0
    ),
    // 16: BUILD_MENU_LARGE_TEMPLES (вложенное)
    intArrayOf(
        BuildingType.MENU_LARGE_TEMPLES.value, BuildingType.LARGE_TEMPLE_CERES.value,
        BuildingType.LARGE_TEMPLE_NEPTUNE.value, BuildingType.LARGE_TEMPLE_MERCURY.value,
        BuildingType.LARGE_TEMPLE_MARS.value, BuildingType.LARGE_TEMPLE_VENUS.value, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0
    ),
    // 17: BUILD_MENU_FORTS (вложенное)
    intArrayOf(
        BuildingType.FORT_LEGIONARIES.value, BuildingType.FORT_JAVELIN.value,
        BuildingType.FORT_MOUNTED.value, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0
    )
)

/**
 * Включённость слотов меню `menu_enabled[BUILD_MENU_MAX][BUILD_MENU_ITEM_MAX]`
 * (`menu.c:41`) — C-статик с нулевой инициализацией (D2).
 */
private val menuEnabled: Array<IntArray> = Array(BUILD_MENU_MAX) { IntArray(BUILD_MENU_ITEM_MAX) }

/**
 * Флаг изменения меню `changed` (`menu.c:43`) — C-статик, начально 1
 * («меню изменено» до первого чтения, D2). Сбрасывается [buildingMenuHasChanged].
 */
private var changed = 1

/**
 * Включает все пункты всех подменю (`building_menu_enable_all`) — используется
 * при загрузке/создании игры до первого обновления (`building/menu.h:28`).
 */
fun buildingMenuEnableAll() {
    for (sub in 0 until BUILD_MENU_MAX) {
        for (item in 0 until BUILD_MENU_ITEM_MAX) {
            menuEnabled[sub][item] = 1
        }
    }
}

/**
 * Включает слот, если тип — диапазон домов (`enable_house`, `menu.c:54–59`).
 *
 * @param enabled Строка [menuEnabled] слота
 * @param item Индекс слота в строке
 * @param menuBuildingType Тип здания слота (значение enum [BuildingType])
 */
private fun enableHouse(enabled: IntArray, item: Int, menuBuildingType: Int) {
    if (menuBuildingType >= BuildingType.HOUSE_VACANT_LOT.value && menuBuildingType <= BuildingType.HOUSE_LUXURY_PALACE.value) {
        enabled[item] = 1
    }
}

/**
 * Включает слот, если тип — расчистка (`enable_clear`, `menu.c:61–66`).
 *
 * @param enabled Строка [menuEnabled] слота
 * @param item Индекс слота в строке
 * @param menuBuildingType Тип здания слота (значение enum [BuildingType])
 */
private fun enableClear(enabled: IntArray, item: Int, menuBuildingType: Int) {
    if (menuBuildingType == BuildingType.CLEAR_LAND.value) {
        enabled[item] = 1
    }
}

/**
 * Записывает в слот 0 вложенного подменю храмов настройку циклических храмов
 * (`enable_cycling_temples_if_allowed`, `menu.c:68–72`).
 *
 * C-особенность: пишет в слот 0 подменю 15 или 16 (первый малый/большой храм)
 * при каждом совпадении типа. Зависимость: [configGet] — **заглушка** (0),
 * поэтому слот всегда выключен до переноса `core/config.c` (D9/D11).
 *
 * @param type Тип здания слота (`MENU_SMALL_TEMPLES` или `MENU_LARGE_TEMPLES`)
 */
private fun enableCyclingTemplesIfAllowed(type: Int) {
    val sub = if (type == BuildingType.MENU_SMALL_TEMPLES.value) {
        BuildMenuGroup.SMALL_TEMPLES.value
    } else {
        BuildMenuGroup.LARGE_TEMPLES.value
    }
    menuEnabled[sub][0] = configGet(CONFIG_UI_ALLOW_CYCLING_TEMPLES)
}

/**
 * Включает слот, если тип слота совпадает с [type] и тип разрешён сценарием
 * (`enable_if_allowed`, `menu.c:74–82`).
 *
 * Для типов `MENU_SMALL_TEMPLES`/`MENU_LARGE_TEMPLES` дополнительно вызывает
 * [enableCyclingTemplesIfAllowed]. Зависимость: [scenarioBuildingAllowed] —
 * **заглушка** (1, всё разрешено, D6/D11).
 *
 * @param enabled Строка [menuEnabled] слота
 * @param item Индекс слота в строке
 * @param menuBuildingType Тип здания слота (значение enum [BuildingType])
 * @param type Сравниваемый тип из списка правил
 */
private fun enableIfAllowed(enabled: IntArray, item: Int, menuBuildingType: Int, type: Int) {
    if (menuBuildingType == type && scenarioBuildingAllowed(type) != 0) {
        enabled[item] = 1
        if (type == BuildingType.MENU_SMALL_TEMPLES.value || type == BuildingType.MENU_LARGE_TEMPLES.value) {
            enableCyclingTemplesIfAllowed(type)
        }
    }
}

/**
 * Выключает слот «сырьевого» пункта при недоступности сырья (`disable_raw`,
 * `menu.c:84–89`).
 *
 * Зависимость: [empireCanProduceResource] — **заглушка** (0), поэтому все
 * десять ферм сырья выключены до переноса `empire/city.c` (D11).
 *
 * @param enabled Строка [menuEnabled] слота
 * @param item Индекс слота в строке
 * @param menuBuildingType Тип здания слота (значение enum [BuildingType])
 * @param type Тип «сырьевого» пункта (ферма/карьер/руды)
 * @param resource Тип ресурса (значение enum [ResourceType])
 */
private fun disableRaw(enabled: IntArray, item: Int, menuBuildingType: Int, type: Int, resource: Int) {
    if (type == menuBuildingType && empireCanProduceResource(resource) == 0) {
        enabled[item] = 0
    }
}

/**
 * Выключает слот «готовой продукции» при недоступности производства
 * (`disable_finished`, `menu.c:91–96`).
 *
 * Зависимость: [empireCanProduceResourcePotentially] — **заглушка** (0),
 * поэтому все пять мастерских выключены до переноса `empire/city.c` (D8/D11).
 *
 * @param enabled Строка [menuEnabled] слота
 * @param item Индекс слота в строке
 * @param menuBuildingType Тип здания слота (значение enum [BuildingType])
 * @param type Тип «готовой продукции» пункта (мастерская)
 * @param resource Тип ресурса (значение enum [ResourceType])
 */
private fun disableFinished(enabled: IntArray, item: Int, menuBuildingType: Int, type: Int, resource: Int) {
    if (type == menuBuildingType && empireCanProduceResourcePotentially(resource) == 0) {
        enabled[item] = 0
    }
}
/**
 * Правила обычного режима меню (`enable_normal`, `menu.c:98–161`).
 *
 * Включает дом/расчистку и сценарно-разрешённые типы из фиксированного
 * списка; для `TRIUMPHAL_ARCH` — проверка [cityBuildingsTriumphalArchAvailable]
 * (**заглушка** 0 → пункт выключен, D7/D11).
 *
 * @param enabled Строка [menuEnabled] слота
 * @param item Индекс слота в строке
 * @param type Тип здания слота (значение enum [BuildingType])
 */
private fun enableNormal(enabled: IntArray, item: Int, type: Int) {
    enableHouse(enabled, item, type)
    enableClear(enabled, item, type)
    enableIfAllowed(enabled, item, type, BuildingType.ROAD.value)
    enableIfAllowed(enabled, item, type, BuildingType.DRAGGABLE_RESERVOIR.value)
    enableIfAllowed(enabled, item, type, BuildingType.AQUEDUCT.value)
    enableIfAllowed(enabled, item, type, BuildingType.FOUNTAIN.value)
    enableIfAllowed(enabled, item, type, BuildingType.WELL.value)
    enableIfAllowed(enabled, item, type, BuildingType.BARBER.value)
    enableIfAllowed(enabled, item, type, BuildingType.BATHHOUSE.value)
    enableIfAllowed(enabled, item, type, BuildingType.DOCTOR.value)
    enableIfAllowed(enabled, item, type, BuildingType.HOSPITAL.value)
    enableIfAllowed(enabled, item, type, BuildingType.MENU_SMALL_TEMPLES.value)
    enableIfAllowed(enabled, item, type, BuildingType.MENU_LARGE_TEMPLES.value)
    enableIfAllowed(enabled, item, type, BuildingType.ORACLE.value)
    enableIfAllowed(enabled, item, type, BuildingType.SCHOOL.value)
    enableIfAllowed(enabled, item, type, BuildingType.ACADEMY.value)
    enableIfAllowed(enabled, item, type, BuildingType.LIBRARY.value)
    enableIfAllowed(enabled, item, type, BuildingType.THEATER.value)
    enableIfAllowed(enabled, item, type, BuildingType.AMPHITHEATER.value)
    enableIfAllowed(enabled, item, type, BuildingType.COLOSSEUM.value)
    enableIfAllowed(enabled, item, type, BuildingType.HIPPODROME.value)
    enableIfAllowed(enabled, item, type, BuildingType.GLADIATOR_SCHOOL.value)
    enableIfAllowed(enabled, item, type, BuildingType.LION_HOUSE.value)
    enableIfAllowed(enabled, item, type, BuildingType.ACTOR_COLONY.value)
    enableIfAllowed(enabled, item, type, BuildingType.CHARIOT_MAKER.value)
    enableIfAllowed(enabled, item, type, BuildingType.FORUM.value)
    enableIfAllowed(enabled, item, type, BuildingType.SENATE.value)
    enableIfAllowed(enabled, item, type, BuildingType.GOVERNORS_HOUSE.value)
    enableIfAllowed(enabled, item, type, BuildingType.GOVERNORS_VILLA.value)
    enableIfAllowed(enabled, item, type, BuildingType.GOVERNORS_PALACE.value)
    enableIfAllowed(enabled, item, type, BuildingType.SMALL_STATUE.value)
    enableIfAllowed(enabled, item, type, BuildingType.MEDIUM_STATUE.value)
    enableIfAllowed(enabled, item, type, BuildingType.LARGE_STATUE.value)
    enableIfAllowed(enabled, item, type, BuildingType.GARDENS.value)
    enableIfAllowed(enabled, item, type, BuildingType.PLAZA.value)
    enableIfAllowed(enabled, item, type, BuildingType.ENGINEERS_POST.value)
    enableIfAllowed(enabled, item, type, BuildingType.MISSION_POST.value)
    enableIfAllowed(enabled, item, type, BuildingType.SHIPYARD.value)
    enableIfAllowed(enabled, item, type, BuildingType.WHARF.value)
    enableIfAllowed(enabled, item, type, BuildingType.DOCK.value)
    enableIfAllowed(enabled, item, type, BuildingType.WALL.value)
    enableIfAllowed(enabled, item, type, BuildingType.TOWER.value)
    enableIfAllowed(enabled, item, type, BuildingType.GATEHOUSE.value)
    enableIfAllowed(enabled, item, type, BuildingType.PREFECTURE.value)
    enableIfAllowed(enabled, item, type, BuildingType.FORT.value)
    enableIfAllowed(enabled, item, type, BuildingType.MILITARY_ACADEMY.value)
    enableIfAllowed(enabled, item, type, BuildingType.BARRACKS.value)
    enableIfAllowed(enabled, item, type, BuildingType.DISTRIBUTION_CENTER_UNUSED.value)
    enableIfAllowed(enabled, item, type, BuildingType.MENU_FARMS.value)
    enableIfAllowed(enabled, item, type, BuildingType.MENU_RAW_MATERIALS.value)
    enableIfAllowed(enabled, item, type, BuildingType.MENU_WORKSHOPS.value)
    enableIfAllowed(enabled, item, type, BuildingType.MARKET.value)
    enableIfAllowed(enabled, item, type, BuildingType.GRANARY.value)
    enableIfAllowed(enabled, item, type, BuildingType.WAREHOUSE.value)
    enableIfAllowed(enabled, item, type, BuildingType.LOW_BRIDGE.value)
    enableIfAllowed(enabled, item, type, BuildingType.SHIP_BRIDGE.value)
    if (type == BuildingType.TRIUMPHAL_ARCH.value) {
        if (cityBuildingsTriumphalArchAvailable() != 0) {
            enabled[item] = 1
        }
    }
}

/**
 * Tutorial-набор «начало обучения первого пожара» (`enable_tutorial1_start`,
 * `menu.c:163–169`): дома, расчистка, колодец, дорога.
 *
 * @param enabled Строка [menuEnabled] слота
 * @param item Индекс слота в строке
 * @param type Тип здания слота (значение enum [BuildingType])
 */
private fun enableTutorial1Start(enabled: IntArray, item: Int, type: Int) {
    enableHouse(enabled, item, type)
    enableClear(enabled, item, type)
    enableIfAllowed(enabled, item, type, BuildingType.WELL.value)
    enableIfAllowed(enabled, item, type, BuildingType.ROAD.value)
}

/**
 * Tutorial-набор «после первого пожара» (`enable_tutorial1_after_fire`,
 * `menu.c:171–176`): наследует [enableTutorial1Start] плюс префектура и рынок.
 *
 * @param enabled Строка [menuEnabled] слота
 * @param item Индекс слота в строке
 * @param type Тип здания слота (значение enum [BuildingType])
 */
private fun enableTutorial1AfterFire(enabled: IntArray, item: Int, type: Int) {
    enableTutorial1Start(enabled, item, type)
    enableIfAllowed(enabled, item, type, BuildingType.PREFECTURE.value)
    enableIfAllowed(enabled, item, type, BuildingType.MARKET.value)
}

/**
 * Tutorial-набор «после первого обрушения» (`enable_tutorial1_after_collapse`,
 * `menu.c:178–183`): наследует [enableTutorial1AfterFire] плюс инженерный пост
 * и сенат.
 *
 * @param enabled Строка [menuEnabled] слота
 * @param item Индекс слота в строке
 * @param type Тип здания слота (значение enum [BuildingType])
 */
private fun enableTutorial1AfterCollapse(enabled: IntArray, item: Int, type: Int) {
    enableTutorial1AfterFire(enabled, item, type)
    enableIfAllowed(enabled, item, type, BuildingType.ENGINEERS_POST.value)
    enableIfAllowed(enabled, item, type, BuildingType.SENATE.value)
}

/**
 * Tutorial-набор «начало обучения второго этапа» (`enable_tutorial2_start`,
 * `menu.c:185–198`): дома, расчистка, колодец, дорога, префектура, инженерный
 * пост, сенат, рынок, зернохранилище, фермы, малые храмы.
 *
 * @param enabled Строка [menuEnabled] слота
 * @param item Индекс слота в строке
 * @param type Тип здания слота (значение enum [BuildingType])
 */
private fun enableTutorial2Start(enabled: IntArray, item: Int, type: Int) {
    enableHouse(enabled, item, type)
    enableClear(enabled, item, type)
    enableIfAllowed(enabled, item, type, BuildingType.WELL.value)
    enableIfAllowed(enabled, item, type, BuildingType.ROAD.value)
    enableIfAllowed(enabled, item, type, BuildingType.PREFECTURE.value)
    enableIfAllowed(enabled, item, type, BuildingType.ENGINEERS_POST.value)
    enableIfAllowed(enabled, item, type, BuildingType.SENATE.value)
    enableIfAllowed(enabled, item, type, BuildingType.MARKET.value)
    enableIfAllowed(enabled, item, type, BuildingType.GRANARY.value)
    enableIfAllowed(enabled, item, type, BuildingType.MENU_FARMS.value)
    enableIfAllowed(enabled, item, type, BuildingType.MENU_SMALL_TEMPLES.value)
}

/**
 * Tutorial-набор «до населения 250» (`enable_tutorial2_up_to_250`,
 * `menu.c:200–206`): наследует [enableTutorial2Start] плюс резервуар, акведук,
 * фонтан.
 *
 * @param enabled Строка [menuEnabled] слота
 * @param item Индекс слота в строке
 * @param type Тип здания слота (значение enum [BuildingType])
 */
private fun enableTutorial2UpTo250(enabled: IntArray, item: Int, type: Int) {
    enableTutorial2Start(enabled, item, type)
    enableIfAllowed(enabled, item, type, BuildingType.DRAGGABLE_RESERVOIR.value)
    enableIfAllowed(enabled, item, type, BuildingType.AQUEDUCT.value)
    enableIfAllowed(enabled, item, type, BuildingType.FOUNTAIN.value)
}

/**
 * Tutorial-набор «до населения 450» (`enable_tutorial2_up_to_450`,
 * `menu.c:208–216`): наследует [enableTutorial2UpTo250] плюс сады, колонию
 * актёров, театр, бани, школу.
 *
 * @param enabled Строка [menuEnabled] слота
 * @param item Индекс слота в строке
 * @param type Тип здания слота (значение enum [BuildingType])
 */
private fun enableTutorial2UpTo450(enabled: IntArray, item: Int, type: Int) {
    enableTutorial2UpTo250(enabled, item, type)
    enableIfAllowed(enabled, item, type, BuildingType.GARDENS.value)
    enableIfAllowed(enabled, item, type, BuildingType.ACTOR_COLONY.value)
    enableIfAllowed(enabled, item, type, BuildingType.THEATER.value)
    enableIfAllowed(enabled, item, type, BuildingType.BATHHOUSE.value)
    enableIfAllowed(enabled, item, type, BuildingType.SCHOOL.value)
}

/**
 * Tutorial-набор «после населения 450» (`enable_tutorial2_after_450`,
 * `menu.c:218–227`): наследует [enableTutorial2UpTo450] плюс сырьё,
 * мастерские, склад, форум, амфитеатр, школу гладиаторов.
 *
 * @param enabled Строка [menuEnabled] слота
 * @param item Индекс слота в строке
 * @param type Тип здания слота (значение enum [BuildingType])
 */
private fun enableTutorial2After450(enabled: IntArray, item: Int, type: Int) {
    enableTutorial2UpTo450(enabled, item, type)
    enableIfAllowed(enabled, item, type, BuildingType.MENU_RAW_MATERIALS.value)
    enableIfAllowed(enabled, item, type, BuildingType.MENU_WORKSHOPS.value)
    enableIfAllowed(enabled, item, type, BuildingType.WAREHOUSE.value)
    enableIfAllowed(enabled, item, type, BuildingType.FORUM.value)
    enableIfAllowed(enabled, item, type, BuildingType.AMPHITHEATER.value)
    enableIfAllowed(enabled, item, type, BuildingType.GLADIATOR_SCHOOL.value)
}

/**
 * Ресурсные отключения слота (`disable_resources`, `menu.c:229–246`) —
 * выключает фермы сырья при недоступном сырье ([disableRaw]) и мастерские при
 * недоступной готовой продукции ([disableFinished]).
 *
 * Обе зависимости — **заглушки** (0): все десять ферм и пять мастерских
 * выключены до переноса `empire/city.c` (D11).
 *
 * @param enabled Строка [menuEnabled] слота
 * @param item Индекс слота в строке
 * @param type Тип здания слота (значение enum [BuildingType])
 */
private fun disableResources(enabled: IntArray, item: Int, type: Int) {
    disableRaw(enabled, item, type, BuildingType.WHEAT_FARM.value, ResourceType.WHEAT.value)
    disableRaw(enabled, item, type, BuildingType.VEGETABLE_FARM.value, ResourceType.VEGETABLES.value)
    disableRaw(enabled, item, type, BuildingType.FRUIT_FARM.value, ResourceType.FRUIT.value)
    disableRaw(enabled, item, type, BuildingType.PIG_FARM.value, ResourceType.MEAT.value)
    disableRaw(enabled, item, type, BuildingType.OLIVE_FARM.value, ResourceType.OLIVES.value)
    disableRaw(enabled, item, type, BuildingType.VINES_FARM.value, ResourceType.VINES.value)
    disableRaw(enabled, item, type, BuildingType.CLAY_PIT.value, ResourceType.CLAY.value)
    disableRaw(enabled, item, type, BuildingType.TIMBER_YARD.value, ResourceType.TIMBER.value)
    disableRaw(enabled, item, type, BuildingType.IRON_MINE.value, ResourceType.IRON.value)
    disableRaw(enabled, item, type, BuildingType.MARBLE_QUARRY.value, ResourceType.MARBLE.value)
    disableFinished(enabled, item, type, BuildingType.POTTERY_WORKSHOP.value, ResourceType.POTTERY.value)
    disableFinished(enabled, item, type, BuildingType.FURNITURE_WORKSHOP.value, ResourceType.FURNITURE.value)
    disableFinished(enabled, item, type, BuildingType.OIL_WORKSHOP.value, ResourceType.OIL.value)
    disableFinished(enabled, item, type, BuildingType.WINE_WORKSHOP.value, ResourceType.WINE.value)
    disableFinished(enabled, item, type, BuildingType.WEAPONS_WORKSHOP.value, ResourceType.WEAPONS.value)
}

/**
 * Пересчитывает меню строительства (`building_menu_update`, `menu.c:248–292`;
 * объявление `building/menu.h:30`).
 *
 * Для каждого слота: подменю 0–11 выставляется в 0 («с нуля»), 12–17 — в 1;
 * затем по режиму [tutorialGetBuildButtons] (**заглушка**
 * `TUT_BUILD_NORMAL` → всегда [enableNormal], D5/D11) применяется набор
 * правил; затем ресурсные отключения [disableResources]; в конце флаг
 * [changed] = 1. Вызывается из
 * [com.bsl90.exp.julius.building.addToMap] в ветке `BUILDING_TRIUMPHAL_ARCH`.
 */
fun buildingMenuUpdate() {
    val tutorialButtons = tutorialGetBuildButtons()
    for (sub in 0 until BUILD_MENU_MAX) {
        for (item in 0 until BUILD_MENU_ITEM_MAX) {
            val buildingType = MENU_BUILDING_TYPE[sub][item]
            // first 12 items always disabled (C-комментарий menu.c:255)
            if (sub < 12) {
                menuEnabled[sub][item] = 0
            } else {
                menuEnabled[sub][item] = 1
            }
            when (tutorialButtons) {
                TutorialBuildButtons.TUT1_BUILD_START.value ->
                    enableTutorial1Start(menuEnabled[sub], item, buildingType)

                TutorialBuildButtons.TUT1_BUILD_AFTER_FIRE.value ->
                    enableTutorial1AfterFire(menuEnabled[sub], item, buildingType)

                TutorialBuildButtons.TUT1_BUILD_AFTER_COLLAPSE.value ->
                    enableTutorial1AfterCollapse(menuEnabled[sub], item, buildingType)

                TutorialBuildButtons.TUT2_BUILD_START.value ->
                    enableTutorial2Start(menuEnabled[sub], item, buildingType)

                TutorialBuildButtons.TUT2_BUILD_UP_TO_250.value ->
                    enableTutorial2UpTo250(menuEnabled[sub], item, buildingType)

                TutorialBuildButtons.TUT2_BUILD_UP_TO_450.value ->
                    enableTutorial2UpTo450(menuEnabled[sub], item, buildingType)

                TutorialBuildButtons.TUT2_BUILD_AFTER_450.value ->
                    enableTutorial2After450(menuEnabled[sub], item, buildingType)

                else -> enableNormal(menuEnabled[sub], item, buildingType)
            }

            disableResources(menuEnabled[sub], item, buildingType)
        }
    }
    changed = 1
}

/**
 * Количество включённых пунктов подменю (`building_menu_count_items`,
 * `menu.c:294–303`).
 *
 * @param submenu Номер подменю (значение enum [BuildMenuGroup])
 * @return Число слотов с включённостью 1 и типом больше 0
 */
fun buildingMenuCountItems(submenu: Int): Int {
    var count = 0
    for (item in 0 until BUILD_MENU_ITEM_MAX) {
        if (menuEnabled[submenu][item] != 0 && MENU_BUILDING_TYPE[submenu][item] > 0) {
            count++
        }
    }
    return count
}

/**
 * Индекс следующего включённого пункта (`building_menu_next_index`,
 * `menu.c:305–316`).
 *
 * C-особенность: обход останавливается на первом слоте с типом ≤ 0
 * (терминатор) и возвращает 0 — даже если дальше есть включённые слоты.
 *
 * @param submenu Номер подменю (значение enum [BuildMenuGroup])
 * @param currentIndex Текущий индекс
 * @return Индекс следующего включённого пункта или 0 (терминатор/конец)
 */
fun buildingMenuNextIndex(submenu: Int, currentIndex: Int): Int {
    for (i in (currentIndex + 1) until BUILD_MENU_ITEM_MAX) {
        if (MENU_BUILDING_TYPE[submenu][i] <= 0) {
            return 0
        }
        if (menuEnabled[submenu][i] != 0) {
            return i
        }
    }
    return 0
}

/**
 * Тип здания пункта меню (`building_menu_type`, `menu.c:318–321`).
 *
 * @param submenu Номер подменю (значение enum [BuildMenuGroup])
 * @param item Индекс слота
 * @return Тип здания из [MENU_BUILDING_TYPE] (0 для пустого слота)
 */
fun buildingMenuType(submenu: Int, item: Int): Int = MENU_BUILDING_TYPE[submenu][item]

/**
 * Номер первого подменю, содержащего тип (`building_menu_for_type`,
 * `menu.c:323–333`).
 *
 * C-особенность: возвращает −1 (sentinel для enum `build_menu_group`), если
 * тип не найден; вызывающий код `window/build_menu.c:101` сравнивает результат
 * в switch (D1).
 *
 * @param type Тип здания (значение enum [BuildingType])
 * @return Номер подменю (значение enum [BuildMenuGroup]) или −1
 */
fun buildingMenuForType(type: Int): Int {
    for (sub in 0 until BUILD_MENU_MAX) {
        for (item in 0 until BUILD_MENU_ITEM_MAX) {
            if (MENU_BUILDING_TYPE[sub][item] == 0) {
                break
            }
            if (MENU_BUILDING_TYPE[sub][item] == type) {
                return sub
            }
        }
    }
    return -1
}

/**
 * Включённость пункта меню по типу (`building_menu_is_enabled`,
 * `menu.c:335–345`).
 *
 * @param type Тип здания (значение enum [BuildingType])
 * @return Включённость первого совпадения или 0, если тип не найден
 */
fun buildingMenuIsEnabled(type: Int): Int {
    for (sub in 0 until BUILD_MENU_MAX) {
        for (item in 0 until BUILD_MENU_ITEM_MAX) {
            if (MENU_BUILDING_TYPE[sub][item] == 0) {
                break
            }
            if (MENU_BUILDING_TYPE[sub][item] == type) {
                return menuEnabled[sub][item]
            }
        }
    }
    return 0
}

/**
 * Флаг изменения меню (`building_menu_has_changed`, `menu.c:347–354`;
 * объявление `building/menu.h:42–47`).
 *
 * Read-and-clear: возвращает 1 и сбрасывает [changed] в 0, иначе 0. Начально
 * [changed] = 1 (C-статик), поэтому первый вызов до обновления вернёт 1.
 *
 * @return 1, если меню изменилось с прошлого вызова
 */
fun buildingMenuHasChanged(): Int {
    if (changed != 0) {
        changed = 0
        return 1
    }
    return 0
}
