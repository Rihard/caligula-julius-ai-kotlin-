package com.bsl90.exp.julius.game

import com.bsl90.exp.julius.city.ResourceType

/**
 * Игровые ресурсы — частичный порт `game/resource.c` (+ `game/resource.h`).
 *
 * Первый файл модуля `game/resource.c`. Перенесены только объявления,
 * используемые `building/granary.c`: константы границ ресурсов и чистая
 * функция [resourceIsFood]; остальная часть модуля будет дополняться при
 * переносе соответствующих модулей.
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