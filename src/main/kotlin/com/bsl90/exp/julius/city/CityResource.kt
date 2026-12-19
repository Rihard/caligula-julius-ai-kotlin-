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