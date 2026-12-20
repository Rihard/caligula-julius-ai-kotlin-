package com.bsl90.exp.julius.building

/**
 * Тип здания — порт enum `building_type` из `building/type.h`.
 *
 * Числовые значения совпадают с C-перечислением (важно для сравнений
 * диапазонов `THEATER..CHARIOT_MAKER` в `buildingAnimationOffset`).
 *
 * ЗАГЛУШКА: перечислены только константы, используемые портируемым кодом;
 * полный набор (BUILDING_TYPE_MAX = 115 значений) будет добавлен по мере
 * переноса модулей.
 */
enum class BuildingType(val value: Int) {
    /** BUILDING_THEATER = 31 */
    THEATER(31),

    /** BUILDING_HIPPODROME = 32 */
    HIPPODROME(32),

    /** BUILDING_CHARIOT_MAKER = 37 */
    CHARIOT_MAKER(37),

    /** BUILDING_PREFECTURE = 55 */
    PREFECTURE(55),

    /** BUILDING_FORT = 57 */
    FORT(57),

    /** BUILDING_TOWER = 59 */
    TOWER(59),

    /** BUILDING_MARKET = 70 */
    MARKET(70),

    /** BUILDING_GRANARY = 71 */
    GRANARY(71),

    /** BUILDING_WAREHOUSE = 72 */
    WAREHOUSE(72),

    /** BUILDING_DOCK = 75 */
    DOCK(75),

    /** BUILDING_ENGINEERS_POST = 81 */
    ENGINEERS_POST(81),

    /** BUILDING_GLADIATOR_SCHOOL = 34 */
    GLADIATOR_SCHOOL(34),

    /** BUILDING_SHIPYARD = 74 */
    SHIPYARD(74),

    /** BUILDING_WHARF = 76 */
    WHARF(76),

    /** BUILDING_NATIVE_CROPS = 93 */
    NATIVE_CROPS(93),

    /** BUILDING_RESERVOIR = 90 */
    RESERVOIR(90),

    /** BUILDING_FOUNTAIN = 91 */
    FOUNTAIN(91),

    /** BUILDING_MILITARY_ACADEMY = 94 */
    MILITARY_ACADEMY(94),

    /** BUILDING_BARRACKS = 95 */
    BARRACKS(95),

    /** BUILDING_MARBLE_QUARRY = 106 */
    MARBLE_QUARRY(106),

    /** BUILDING_IRON_MINE = 107 */
    IRON_MINE(107),

    /** BUILDING_TIMBER_YARD = 108 */
    TIMBER_YARD(108),

    /** BUILDING_CLAY_PIT = 109 */
    CLAY_PIT(109),

    /** BUILDING_WINE_WORKSHOP = 110 */
    WINE_WORKSHOP(110),

    /** BUILDING_OIL_WORKSHOP = 111 */
    OIL_WORKSHOP(111),

    /** BUILDING_WEAPONS_WORKSHOP = 112 */
    WEAPONS_WORKSHOP(112),

    /** BUILDING_FURNITURE_WORKSHOP = 113 */
    FURNITURE_WORKSHOP(113),

    /** BUILDING_POTTERY_WORKSHOP = 114 */
    POTTERY_WORKSHOP(114),
    ;

    companion object {
        /**
         * Возвращает тип здания по числовому значению.
         *
         * @param value Числовое значение
         * @return Тип здания или `null`, если не найден
         */
        fun fromValue(value: Int): BuildingType? = entries.find { it.value == value }
    }
}

/**
 * Проверка, является ли тип здания домом (`building_is_house`).
 *
 * Точный перенос: `type >= BUILDING_HOUSE_VACANT_LOT && type <= BUILDING_HOUSE_LUXURY_PALACE`
 * (диапазон 10..29). House-константы диапазона в enum [BuildingType] не добавлены —
 * сравнение по числовому `value` достаточно, как в C.
 *
 * @param type Тип здания
 * @return `true`, если тип попадает в диапазон домов
 */
fun buildingIsHouse(type: BuildingType): Boolean =
    type.value in 10..29