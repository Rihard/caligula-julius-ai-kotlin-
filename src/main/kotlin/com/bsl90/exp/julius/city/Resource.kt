package com.bsl90.exp.julius.city

/**
 * Городские ресурсы — порт `city/resource.h`.
 *
 * ЗАГЛУШКА: реализованы только функции, используемые портируемым кодом;
 * полный набор будет добавлен по мере переноса модулей.
 */

/**
 * Проверяет, накоплен ли ресурс в запасе.
 *
 * Точный перенос `city_resource_is_stockpiled`.
 *
 * @param resource Тип ресурса
 * @return `1`, если ресурс накоплен, иначе `0`
 */
fun cityResourceIsStockpiled(resource: Int): Boolean = false

/**
 * Тип ресурса — порт enum `resource_type` из `game/resource.h`.
 *
 * ЗАГЛУШКА: перечислены только константы, используемые портируемым кодом;
 * полный набор будет добавлен по мере переноса модулей.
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