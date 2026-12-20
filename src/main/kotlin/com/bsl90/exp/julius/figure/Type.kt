package com.bsl90.exp.julius.figure

/**
 * Тип фигуры — порт enum `figure_type` из `figure/type.h`.
 *
 * Числовые значения совпадают с C-перечислением.
 *
 * ЗАГЛУШКА: перечислены только константы, используемые портируемым кодом;
 * полный набор (73 значения) будет добавлен по мере переноса модулей.
 */
enum class FigureType(val value: Int) {
    /** FIGURE_NONE = 0 */
    NONE(0),

    /** FIGURE_IMMIGRANT = 1 */
    IMMIGRANT(1),

    /** FIGURE_EMIGRANT = 2 */
    EMIGRANT(2),

    /** FIGURE_HOMELESS = 3 */
    HOMELESS(3),

    /** FIGURE_CART_PUSHER = 4 */
    CART_PUSHER(4),

    /** FIGURE_LABOR_SEEKER = 5 */
    LABOR_SEEKER(5),

    /** FIGURE_EXPLOSION = 6 */
    EXPLOSION(6),

    /** FIGURE_TAX_COLLECTOR = 7 */
    TAX_COLLECTOR(7),

    /** FIGURE_ENGINEER = 8 */
    ENGINEER(8),

    /** FIGURE_WAREHOUSEMAN = 9 */
    WAREHOUSEMAN(9),

    /** FIGURE_PREFECT = 10 */
    PREFECT(10),

    /** FIGURE_FORT_JAVELIN = 11 */
    FORT_JAVELIN(11),

    /** FIGURE_FORT_MOUNTED = 12 */
    FORT_MOUNTED(12),

    /** FIGURE_FORT_LEGIONARY = 13 */
    FORT_LEGIONARY(13),

    /** FIGURE_FORT_STANDARD = 14 */
    FORT_STANDARD(14),

    /** FIGURE_ACTOR = 15 */
    ACTOR(15),

    /** FIGURE_GLADIATOR = 16 */
    GLADIATOR(16),

    /** FIGURE_LION_TAMER = 17 */
    LION_TAMER(17),

    /** FIGURE_CHARIOTEER = 18 */
    CHARIOTEER(18),

    /** FIGURE_TRADE_CARAVAN = 19 */
    TRADE_CARAVAN(19),

    /** FIGURE_TRADE_SHIP = 20 */
    TRADE_SHIP(20),

    /** FIGURE_TRADE_CARAVAN_DONKEY = 21 */
    TRADE_CARAVAN_DONKEY(21),

    /** FIGURE_PROTESTER = 22 */
    PROTESTER(22),

    /** FIGURE_CRIMINAL = 23 */
    CRIMINAL(23),

    /** FIGURE_RIOTER = 24 */
    RIOTER(24),

    /** FIGURE_FISHING_BOAT = 25 */
    FISHING_BOAT(25),

    /** FIGURE_MARKET_TRADER = 26 */
    MARKET_TRADER(26),

    /** FIGURE_PRIEST = 27 */
    PRIEST(27),

    /** FIGURE_SCHOOL_CHILD = 28 */
    SCHOOL_CHILD(28),

    /** FIGURE_TEACHER = 29 */
    TEACHER(29),

    /** FIGURE_LIBRARIAN = 30 */
    LIBRARIAN(30),

    /** FIGURE_BARBER = 31 */
    BARBER(31),

    /** FIGURE_BATHHOUSE_WORKER = 32 */
    BATHHOUSE_WORKER(32),

    /** FIGURE_DOCTOR = 33 */
    DOCTOR(33),

    /** FIGURE_SURGEON = 34 */
    SURGEON(34),

    /** FIGURE_WORKER = 35 */
    WORKER(35),

    /** FIGURE_MAP_FLAG = 36 */
    MAP_FLAG(36),

    /** FIGURE_FLOTSAM = 37 */
    FLOTSAM(37),

    /** FIGURE_DOCKER = 38 */
    DOCKER(38),

    /** FIGURE_MARKET_BUYER = 39 */
    MARKET_BUYER(39),

    /** FIGURE_PATRICIAN = 40 */
    PATRICIAN(40),

    /** FIGURE_INDIGENOUS_NATIVE = 41 */
    INDIGENOUS_NATIVE(41),

    /** FIGURE_TOWER_SENTRY = 42 */
    TOWER_SENTRY(42),

    /** FIGURE_ENEMY43_SPEAR = 43 */
    ENEMY43_SPEAR(43),

    /** FIGURE_ENEMY44_SWORD = 44 */
    ENEMY44_SWORD(44),

    /** FIGURE_ENEMY45_SWORD = 45 */
    ENEMY45_SWORD(45),

    /** FIGURE_ENEMY46_CAMEL = 46 */
    ENEMY46_CAMEL(46),

    /** FIGURE_ENEMY47_ELEPHANT = 47 */
    ENEMY47_ELEPHANT(47),

    /** FIGURE_ENEMY48_CHARIOT = 48 */
    ENEMY48_CHARIOT(48),

    /** FIGURE_ENEMY49_FAST_SWORD = 49 */
    ENEMY49_FAST_SWORD(49),

    /** FIGURE_ENEMY50_SWORD = 50 */
    ENEMY50_SWORD(50),

    /** FIGURE_ENEMY51_SPEAR = 51 */
    ENEMY51_SPEAR(51),

    /** FIGURE_ENEMY52_MOUNTED_ARCHER = 52 */
    ENEMY52_MOUNTED_ARCHER(52),

    /** FIGURE_ENEMY53_AXE = 53 */
    ENEMY53_AXE(53),

    /** FIGURE_ENEMY54_GLADIATOR = 54 */
    ENEMY54_GLADIATOR(54),

    /** FIGURE_ENEMY_CAESAR_JAVELIN = 55 */
    ENEMY_CAESAR_JAVELIN(55),

    /** FIGURE_ENEMY_CAESAR_MOUNTED = 56 */
    ENEMY_CAESAR_MOUNTED(56),

    /** FIGURE_ENEMY_CAESAR_LEGIONARY = 57 */
    ENEMY_CAESAR_LEGIONARY(57),

    /** FIGURE_NATIVE_TRADER = 58 */
    NATIVE_TRADER(58),

    /** FIGURE_ARROW = 59 */
    ARROW(59),

    /** FIGURE_JAVELIN = 60 */
    JAVELIN(60),

    /** FIGURE_BOLT = 61 */
    BOLT(61),

    /** FIGURE_BALLISTA = 62 */
    BALLISTA(62),

    /** FIGURE_CREATURE = 63 */
    CREATURE(63),

    /** FIGURE_MISSIONARY = 64 */
    MISSIONARY(64),

    /** FIGURE_FISH_GULLS = 65 */
    FISH_GULLS(65),

    /** FIGURE_DELIVERY_BOY = 66 */
    DELIVERY_BOY(66),

    /** FIGURE_SHIPWRECK = 67 */
    SHIPWRECK(67),

    /** FIGURE_SHEEP = 68 */
    SHEEP(68),

    /** FIGURE_WOLF = 69 */
    WOLF(69),

    /** FIGURE_ZEBRA = 70 */
    ZEBRA(70),

    /** FIGURE_SPEAR = 71 */
    SPEAR(71),

    /** FIGURE_HIPPODROME_HORSES = 72 */
    HIPPODROME_HORSES(72),
    ;

    companion object {
        /**
         * Возвращает тип фигуры по числовому значению.
         *
         * @param value Числовое значение
         * @return Тип фигуры или `null`, если не найден
         */
        fun fromValue(value: Int): FigureType? = entries.find { it.value == value }
    }
}