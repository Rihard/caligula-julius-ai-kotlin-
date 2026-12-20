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

    /** BUILDING_FORT_LEGIONARIES = 40 */
    FORT_LEGIONARIES(40),

    /** BUILDING_FORT_JAVELIN = 44 */
    FORT_JAVELIN(44),

    /** BUILDING_FORT_MOUNTED = 45 */
    FORT_MOUNTED(45),

    /** BUILDING_DISTRIBUTION_CENTER_UNUSED = 50 */
    DISTRIBUTION_CENTER_UNUSED(50),

    /** BUILDING_GATEHOUSE = 58 */
    GATEHOUSE(58),

    /** BUILDING_SENATE = 85 */
    SENATE(85),

    /** BUILDING_WHEAT_FARM = 100 */
    WHEAT_FARM(100),

    /** BUILDING_VEGETABLE_FARM = 101 */
    VEGETABLE_FARM(101),

    /** BUILDING_FRUIT_FARM = 102 */
    FRUIT_FARM(102),

    /** BUILDING_OLIVE_FARM = 103 */
    OLIVE_FARM(103),

    /** BUILDING_VINES_FARM = 104 */
    VINES_FARM(104),

    /** BUILDING_PIG_FARM = 105 */
    PIG_FARM(105),
    ;

    companion object {
        /**
         * Находит константу по числовому значению.
         *
         * @param value Числовое значение типа здания
         * @return Константа или `null`, если не найдена
         */
        fun fromValue(value: Int): BuildingType? = entries.find { it.value == value }
    }
}