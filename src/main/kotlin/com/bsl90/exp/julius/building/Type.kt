package com.bsl90.exp.julius.building

/**
 * Типы зданий — полный порт заголовочного модуля `building/type.h`.
 *
 * Модуль header-only: соответствующего `type.c` не существует, `type.h`
 * только объявляет типы — функций порт не содержит. Содержимое заголовка:
 *
 * - enum `building_type` (`type.h:12–130`) — 115 значений (0..114, пропуск
 *   у значения 1) + helper-константа `BUILDING_TYPE_MAX = 115`
 *   (`type.h:129`) → [BuildingType] и [BUILDING_TYPE_MAX];
 * - enum `house_level` (`type.h:135–156`) — 20 уровней домов (0..19)
 *   → [HouseLevel];
 * - enum состояний здания `BUILDING_STATE_*` (`type.h:158–166`) —
 *   **не дублируется здесь**: портирован как [BuildingState] в
 *   `building/BuildingState.kt` по правилу «один C-модуль — один
 *   `.kt`-файл» (модуль `building_state`).
 *
 * Числовые значения совпадают с C-перечислением (важно для сравнений
 * диапазонов `THEATER..CHARIOT_MAKER` в `buildingAnimationOffset`).
 *
 * C-алиас: `BUILDING_HOUSE_VACANT_LOT = 10` и `BUILDING_HOUSE_SMALL_TENT
 * = 10` (`type.h:22–23`) — одно значение, два имени; перенесены двумя
 * записями [BuildingType] с одинаковым `value` (Kotlin это допускает).
 * [BuildingType.fromValue] для 10 возвращает первую запись в C-порядке —
 * [BuildingType.HOUSE_VACANT_LOT].
 */
enum class BuildingType(val value: Int) {
    /** BUILDING_NONE = 0 (`type.h:13`) — здание отсутствует */
    NONE(0),

    /**
     * BUILDING_MENU_FARMS = 2 (`type.h:14`) — пункт-заголовок
     * подменю «фермы» в меню строительства (`building/menu.c:28`).
     */
    MENU_FARMS(2),

    /**
     * BUILDING_MENU_RAW_MATERIALS = 3 (`type.h:15`) — пункт-заголовок
     * подменю «сырьё» в меню строительства (`building/menu.c:28`).
     */
    MENU_RAW_MATERIALS(3),

    /**
     * BUILDING_MENU_WORKSHOPS = 4 (`type.h:16`) — пункт-заголовок
     * подменю «мастерские» в меню строительства (`building/menu.c:28`).
     */
    MENU_WORKSHOPS(4),

    /** BUILDING_ROAD = 5 (`type.h:17`) — дорога */
    ROAD(5),

    /** BUILDING_WALL = 6 (`type.h:18`) — стена */
    WALL(6),

    /** BUILDING_DRAGGABLE_RESERVOIR = 7 (`type.h:19`) — перетаскиваемый резервуар (инструмент размещения воды) */
    DRAGGABLE_RESERVOIR(7),

    /** BUILDING_AQUEDUCT = 8 (`type.h:20`) — акведук */
    AQUEDUCT(8),

    /** BUILDING_CLEAR_LAND = 9 (`type.h:21`) — расчистка местности (инструмент) */
    CLEAR_LAND(9),

    /** BUILDING_HOUSE_VACANT_LOT = 10 (`type.h:22`) — пустой участок под дом */
    HOUSE_VACANT_LOT(10),

    /**
     * BUILDING_HOUSE_SMALL_TENT = 10 (`type.h:23`) — C-алиас
     * [HOUSE_VACANT_LOT]: то же значение 10, второе имя. Отдельная запись
     * (правило алиасов `type-mapping.md`); [fromValue] для 10 возвращает
     * [HOUSE_VACANT_LOT] — первую запись в C-порядке.
     */
    HOUSE_SMALL_TENT(10),

    /** BUILDING_HOUSE_LARGE_TENT = 11 (`type.h:24`) — большой шалаш-палатка */
    HOUSE_LARGE_TENT(11),

    /** BUILDING_HOUSE_SMALL_SHACK = 12 (`type.h:25`) — малый сарай */
    HOUSE_SMALL_SHACK(12),

    /** BUILDING_HOUSE_LARGE_SHACK = 13 (`type.h:26`) — большой сарай */
    HOUSE_LARGE_SHACK(13),

    /** BUILDING_HOUSE_SMALL_HOVEL = 14 (`type.h:27`) — малый дом бедняков */
    HOUSE_SMALL_HOVEL(14),

    /** BUILDING_HOUSE_LARGE_HOVEL = 15 (`type.h:28`) — большой дом бедняков */
    HOUSE_LARGE_HOVEL(15),

    /** BUILDING_HOUSE_SMALL_CASA = 16 (`type.h:29`) — малый дом (casa) */
    HOUSE_SMALL_CASA(16),

    /** BUILDING_HOUSE_LARGE_CASA = 17 (`type.h:30`) — большой дом (casa) */
    HOUSE_LARGE_CASA(17),

    /** BUILDING_HOUSE_SMALL_INSULA = 18 (`type.h:31`) — малый дом всадников (insula) */
    HOUSE_SMALL_INSULA(18),

    /** BUILDING_HOUSE_MEDIUM_INSULA = 19 (`type.h:32`) — средний дом всадников (insula) */
    HOUSE_MEDIUM_INSULA(19),

    /** BUILDING_HOUSE_LARGE_INSULA = 20 (`type.h:33`) — большой дом всадников (insula) */
    HOUSE_LARGE_INSULA(20),

    /** BUILDING_HOUSE_GRAND_INSULA = 21 (`type.h:34`) — большой дом всадников (grand insula) */
    HOUSE_GRAND_INSULA(21),

    /** BUILDING_HOUSE_SMALL_VILLA = 22 (`type.h:35`) — малая вилла патриция */
    HOUSE_SMALL_VILLA(22),

    /** BUILDING_HOUSE_MEDIUM_VILLA = 23 (`type.h:36`) — средняя вилла патриция */
    HOUSE_MEDIUM_VILLA(23),

    /** BUILDING_HOUSE_LARGE_VILLA = 24 (`type.h:37`) — большая вилла патриция */
    HOUSE_LARGE_VILLA(24),

    /** BUILDING_HOUSE_GRAND_VILLA = 25 (`type.h:38`) — grand вилла патриция */
    HOUSE_GRAND_VILLA(25),

    /** BUILDING_HOUSE_SMALL_PALACE = 26 (`type.h:39`) — малый дворец */
    HOUSE_SMALL_PALACE(26),

    /** BUILDING_HOUSE_MEDIUM_PALACE = 27 (`type.h:40`) — средний дворец */
    HOUSE_MEDIUM_PALACE(27),

    /** BUILDING_HOUSE_LARGE_PALACE = 28 (`type.h:41`) — большой дворец */
    HOUSE_LARGE_PALACE(28),

    /** BUILDING_HOUSE_LUXURY_PALACE = 29 (`type.h:42`) — роскошный дворец */
    HOUSE_LUXURY_PALACE(29),

    /** BUILDING_AMPHITHEATER = 30 (`type.h:43`) — амфитеатр */
    AMPHITHEATER(30),

    /** BUILDING_THEATER = 31 (`type.h:44`) — театр */
    THEATER(31),

    /** BUILDING_HIPPODROME = 32 (`type.h:45`) — ипподром */
    HIPPODROME(32),

    /** BUILDING_COLOSSEUM = 33 (`type.h:46`) — колизей */
    COLOSSEUM(33),

    /** BUILDING_GLADIATOR_SCHOOL = 34 (`type.h:47`) — школа гладиаторов */
    GLADIATOR_SCHOOL(34),

    /** BUILDING_LION_HOUSE = 35 (`type.h:48`) — львовник (животные для арен) */
    LION_HOUSE(35),

    /** BUILDING_ACTOR_COLONY = 36 (`type.h:49`) — колония актёров (труппа) */
    ACTOR_COLONY(36),

    /** BUILDING_CHARIOT_MAKER = 37 (`type.h:50`) — мастерская по производству колесниц */
    CHARIOT_MAKER(37),

    /** BUILDING_PLAZA = 38 (`type.h:51`) — площадь */
    PLAZA(38),

    /** BUILDING_GARDENS = 39 (`type.h:52`) — сады */
    GARDENS(39),

    /** BUILDING_FORT_LEGIONARIES = 40 (`type.h:53`) — форт легионеров */
    FORT_LEGIONARIES(40),

    /** BUILDING_SMALL_STATUE = 41 (`type.h:54`) — малая статуя */
    SMALL_STATUE(41),

    /** BUILDING_MEDIUM_STATUE = 42 (`type.h:55`) — средняя статуя */
    MEDIUM_STATUE(42),

    /** BUILDING_LARGE_STATUE = 43 (`type.h:56`) — большая статуя */
    LARGE_STATUE(43),

    /** BUILDING_FORT_JAVELIN = 44 (`type.h:57`) — форт метателей (dartarii) */
    FORT_JAVELIN(44),

    /** BUILDING_FORT_MOUNTED = 45 (`type.h:58`) — кавалерийский форт */
    FORT_MOUNTED(45),

    /** BUILDING_DOCTOR = 46 (`type.h:59`) — врач */
    DOCTOR(46),

    /** BUILDING_HOSPITAL = 47 (`type.h:60`) — больница (valetudinarium) */
    HOSPITAL(47),

    /** BUILDING_BATHHOUSE = 48 (`type.h:61`) — термы (общественная баня) */
    BATHHOUSE(48),

    /** BUILDING_BARBER = 49 (`type.h:62`) — парикмахерская */
    BARBER(49),

    /** BUILDING_DISTRIBUTION_CENTER_UNUSED = 50 (`type.h:63`) — распределительный центр (не используется) */
    DISTRIBUTION_CENTER_UNUSED(50),

    /** BUILDING_SCHOOL = 51 (`type.h:64`) — школа (ludus) */
    SCHOOL(51),

    /** BUILDING_ACADEMY = 52 (`type.h:65`) — академия */
    ACADEMY(52),

    /** BUILDING_LIBRARY = 53 (`type.h:66`) — библиотека */
    LIBRARY(53),

    /** BUILDING_FORT_GROUND = 54 (`type.h:67`) — наземный форт (учебный лагерь) */
    FORT_GROUND(54),

    /** BUILDING_PREFECTURE = 55 (`type.h:68`) — префектура (управление наместника) */
    PREFECTURE(55),

    /** BUILDING_TRIUMPHAL_ARCH = 56 (`type.h:69`) — триумфальная арка */
    TRIUMPHAL_ARCH(56),

    /** BUILDING_FORT = 57 (`type.h:70`) — форт */
    FORT(57),

    /** BUILDING_GATEHOUSE = 58 (`type.h:71`) — воротная башня */
    GATEHOUSE(58),

    /** BUILDING_TOWER = 59 (`type.h:72`) — сторожевая башня */
    TOWER(59),

    /** BUILDING_SMALL_TEMPLE_CERES = 60 (`type.h:73`) — малый храм Цереры */
    SMALL_TEMPLE_CERES(60),

    /** BUILDING_SMALL_TEMPLE_NEPTUNE = 61 (`type.h:74`) — малый храм Нептуна */
    SMALL_TEMPLE_NEPTUNE(61),

    /** BUILDING_SMALL_TEMPLE_MERCURY = 62 (`type.h:75`) — малый храм Меркурия */
    SMALL_TEMPLE_MERCURY(62),

    /** BUILDING_SMALL_TEMPLE_MARS = 63 (`type.h:76`) — малый храм Марса */
    SMALL_TEMPLE_MARS(63),

    /** BUILDING_SMALL_TEMPLE_VENUS = 64 (`type.h:77`) — малый храм Венеры */
    SMALL_TEMPLE_VENUS(64),

    /** BUILDING_LARGE_TEMPLE_CERES = 65 (`type.h:78`) — большой храм Цереры */
    LARGE_TEMPLE_CERES(65),

    /** BUILDING_LARGE_TEMPLE_NEPTUNE = 66 (`type.h:79`) — большой храм Нептуна */
    LARGE_TEMPLE_NEPTUNE(66),

    /** BUILDING_LARGE_TEMPLE_MERCURY = 67 (`type.h:80`) — большой храм Меркурия */
    LARGE_TEMPLE_MERCURY(67),

    /** BUILDING_LARGE_TEMPLE_MARS = 68 (`type.h:81`) — большой храм Марса */
    LARGE_TEMPLE_MARS(68),

    /** BUILDING_LARGE_TEMPLE_VENUS = 69 (`type.h:82`) — большой храм Венеры */
    LARGE_TEMPLE_VENUS(69),

    /** BUILDING_MARKET = 70 (`type.h:83`) — рынок (агора) */
    MARKET(70),

    /** BUILDING_GRANARY = 71 (`type.h:84`) — зернохранилище */
    GRANARY(71),

    /** BUILDING_WAREHOUSE = 72 (`type.h:85`) — склад */
    WAREHOUSE(72),

    /** BUILDING_WAREHOUSE_SPACE = 73 (`type.h:86`) — свободное место склада (внутренний тип) */
    WAREHOUSE_SPACE(73),

    /** BUILDING_SHIPYARD = 74 (`type.h:87`) — верфь */
    SHIPYARD(74),

    /** BUILDING_DOCK = 75 (`type.h:88`) — док */
    DOCK(75),

    /** BUILDING_WHARF = 76 (`type.h:89`) — причал */
    WHARF(76),

    /** BUILDING_GOVERNORS_HOUSE = 77 (`type.h:90`) — дом наместника (малый) */
    GOVERNORS_HOUSE(77),

    /** BUILDING_GOVERNORS_VILLA = 78 (`type.h:91`) — вилла наместника (средняя) */
    GOVERNORS_VILLA(78),

    /** BUILDING_GOVERNORS_PALACE = 79 (`type.h:92`) — дворец наместника (большой) */
    GOVERNORS_PALACE(79),

    /** BUILDING_MISSION_POST = 80 (`type.h:93`) — конный пост (missio) */
    MISSION_POST(80),

    /** BUILDING_ENGINEERS_POST = 81 (`type.h:94`) — пост инженеров (officina) */
    ENGINEERS_POST(81),

    /** BUILDING_LOW_BRIDGE = 82 (`type.h:95`) — низкий мост */
    LOW_BRIDGE(82),

    /** BUILDING_SHIP_BRIDGE = 83 (`type.h:96`) — мост-перекидной мост (для кораблей) */
    SHIP_BRIDGE(83),

    /** BUILDING_SENATE_1_UNUSED = 84 (`type.h:97`) — «Senate 1» в model.txt (не используется) */
    SENATE_1_UNUSED(84),

    /** BUILDING_SENATE = 85 (`type.h:98`) — сенат */
    SENATE(85),

    /** BUILDING_FORUM = 86 (`type.h:99`) — форум */
    FORUM(86),

    /** BUILDING_FORUM_2_UNUSED = 87 (`type.h:100`) — «Forum 2» в model.txt (не используется) */
    FORUM_2_UNUSED(87),

    /** BUILDING_NATIVE_HUT = 88 (`type.h:101`) — племенное жилище (хижина) */
    NATIVE_HUT(88),

    /** BUILDING_NATIVE_MEETING = 89 (`type.h:102`) — племенное собрание (meeting house) */
    NATIVE_MEETING(89),

    /** BUILDING_RESERVOIR = 90 (`type.h:103`) — резервуар (водохранилище) */
    RESERVOIR(90),

    /** BUILDING_FOUNTAIN = 91 (`type.h:104`) — фонтан */
    FOUNTAIN(91),

    /** BUILDING_WELL = 92 (`type.h:105`) — колодец */
    WELL(92),

    /** BUILDING_NATIVE_CROPS = 93 (`type.h:106`) — племенные посевы */
    NATIVE_CROPS(93),

    /** BUILDING_MILITARY_ACADEMY = 94 (`type.h:107`) — военная академия (campus) */
    MILITARY_ACADEMY(94),

    /** BUILDING_BARRACKS = 95 (`type.h:108`) — казармы */
    BARRACKS(95),

    /** BUILDING_MENU_SMALL_TEMPLES = 96 (`type.h:109`) — пункт меню «малые храмы» */
    MENU_SMALL_TEMPLES(96),

    /** BUILDING_MENU_LARGE_TEMPLES = 97 (`type.h:110`) — пункт меню «большие храмы» */
    MENU_LARGE_TEMPLES(97),

    /** BUILDING_ORACLE = 98 (`type.h:111`) — оракул */
    ORACLE(98),

    /** BUILDING_BURNING_RUIN = 99 (`type.h:112`) — горящая руина (эффект пожара) */
    BURNING_RUIN(99),

    /** BUILDING_WHEAT_FARM = 100 (`type.h:113`) — пшеничная ферма */
    WHEAT_FARM(100),

    /** BUILDING_VEGETABLE_FARM = 101 (`type.h:114`) — овощная ферма */
    VEGETABLE_FARM(101),

    /** BUILDING_FRUIT_FARM = 102 (`type.h:115`) — фруктовая ферма (сад) */
    FRUIT_FARM(102),

    /** BUILDING_OLIVE_FARM = 103 (`type.h:116`) — оливковая ферма (роща) */
    OLIVE_FARM(103),

    /** BUILDING_VINES_FARM = 104 (`type.h:117`) — виноградная ферма (виноградник) */
    VINES_FARM(104),

    /** BUILDING_PIG_FARM = 105 (`type.h:118`) — свиноферма (загон) */
    PIG_FARM(105),

    /** BUILDING_MARBLE_QUARRY = 106 (`type.h:119`) — мраморный карьер */
    MARBLE_QUARRY(106),

    /** BUILDING_IRON_MINE = 107 (`type.h:120`) — железная шахта */
    IRON_MINE(107),

    /** BUILDING_TIMBER_YARD = 108 (`type.h:121`) — лесопильня (склад леса) */
    TIMBER_YARD(108),

    /** BUILDING_CLAY_PIT = 109 (`type.h:122`) — глиняный карьер */
    CLAY_PIT(109),

    /** BUILDING_WINE_WORKSHOP = 110 (`type.h:123`) — винная мастерская (vinarium) */
    WINE_WORKSHOP(110),

    /** BUILDING_OIL_WORKSHOP = 111 (`type.h:124`) — масляная мастерская (oleum) */
    OIL_WORKSHOP(111),

    /** BUILDING_WEAPONS_WORKSHOP = 112 (`type.h:125`) — оружейная мастерская */
    WEAPONS_WORKSHOP(112),

    /** BUILDING_FURNITURE_WORKSHOP = 113 (`type.h:126`) — мебельная мастерская */
    FURNITURE_WORKSHOP(113),

    /** BUILDING_POTTERY_WORKSHOP = 114 (`type.h:127`) — гончарная мастерская */
    POTTERY_WORKSHOP(114),
    ;

    companion object {
        /**
         * Находит константу по числовому значению.
         *
         * Для значения алиаса 10 возвращает первую запись в C-порядке —
         * [BuildingType.HOUSE_VACANT_LOT] (алиас [BuildingType.HOUSE_SMALL_TENT]
         * доступна по имени).
         *
         * @param value Числовое значение типа здания
         * @return Константа или `null`, если не найдена
         */
        fun fromValue(value: Int): BuildingType? = entries.find { it.value == value }
    }
}

/**
 * Уровень дома — порт enum `house_level` из `building/type.h:135–156`.
 *
 * Числовые значения совпадают с C-перечислением (0..19). В C уровни
 * домов хранятся в union-поле `subtype.house_level` структуры `building`;
 * в Kotlin [Building.subtypeHouseLevel] хранит уровень как `Int` — enum
 * является полным портом типа заголовка.
 */
enum class HouseLevel(val value: Int) {
    /** HOUSE_SMALL_TENT = 0 (`type.h:136`) — малая палатка */
    SMALL_TENT(0),

    /** HOUSE_LARGE_TENT = 1 (`type.h:137`) — большая палатка */
    LARGE_TENT(1),

    /** HOUSE_SMALL_SHACK = 2 (`type.h:138`) — малый сарай */
    SMALL_SHACK(2),

    /** HOUSE_LARGE_SHACK = 3 (`type.h:139`) — большой сарай */
    LARGE_SHACK(3),

    /** HOUSE_SMALL_HOVEL = 4 (`type.h:140`) — малый дом бедняков */
    SMALL_HOVEL(4),

    /** HOUSE_LARGE_HOVEL = 5 (`type.h:141`) — большой дом бедняков */
    LARGE_HOVEL(5),

    /** HOUSE_SMALL_CASA = 6 (`type.h:142`) — малый дом (casa) */
    SMALL_CASA(6),

    /** HOUSE_LARGE_CASA = 7 (`type.h:143`) — большой дом (casa) */
    LARGE_CASA(7),

    /** HOUSE_SMALL_INSULA = 8 (`type.h:144`) — малый дом всадников (insula) */
    SMALL_INSULA(8),

    /** HOUSE_MEDIUM_INSULA = 9 (`type.h:145`) — средний дом всадников (insula) */
    MEDIUM_INSULA(9),

    /** HOUSE_LARGE_INSULA = 10 (`type.h:146`) — большой дом всадников (insula) */
    LARGE_INSULA(10),

    /** HOUSE_GRAND_INSULA = 11 (`type.h:147`) — grand дом всадников (insula) */
    GRAND_INSULA(11),

    /** HOUSE_SMALL_VILLA = 12 (`type.h:148`) — малая вилла патриция */
    SMALL_VILLA(12),

    /** HOUSE_MEDIUM_VILLA = 13 (`type.h:149`) — средняя вилла патриция */
    MEDIUM_VILLA(13),

    /** HOUSE_LARGE_VILLA = 14 (`type.h:150`) — большая вилла патриция */
    LARGE_VILLA(14),

    /** HOUSE_GRAND_VILLA = 15 (`type.h:151`) — grand вилла патриция */
    GRAND_VILLA(15),

    /** HOUSE_SMALL_PALACE = 16 (`type.h:152`) — малый дворец */
    SMALL_PALACE(16),

    /** HOUSE_MEDIUM_PALACE = 17 (`type.h:153`) — средний дворец */
    MEDIUM_PALACE(17),

    /** HOUSE_LARGE_PALACE = 18 (`type.h:154`) — большой дворец */
    LARGE_PALACE(18),

    /** HOUSE_LUXURY_PALACE = 19 (`type.h:155`) — роскошный дворец */
    LUXURY_PALACE(19),
    ;

    companion object {
        /**
         * Находит уровень дома по числовому значению.
         *
         * @param value Числовое значение уровня дома (0..19)
         * @return Уровень или `null`, если значение вне диапазона
         */
        fun fromValue(value: Int): HouseLevel? = entries.find { it.value == value }
    }
}

/**
 * Максимальное число типов зданий (`BUILDING_TYPE_MAX` из `building/type.h:129`).
 *
 * В C это последняя («helper») константа enum `building_type` — размер массива
 * счётчиков зданий в `building/count.c`. Размер фиксируется явной константой,
 * а не `entries.size`: в C это отдельное значение 115 (пропуск значения 1 в
 * нумерации), а не число констант перечисления.
 */
const val BUILDING_TYPE_MAX = 115