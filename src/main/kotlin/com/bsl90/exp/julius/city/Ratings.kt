package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.BuildingType

/**
 * Рейтинги города — файл-заглушка модуля `city/ratings.c` (+ `city/ratings.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `city/ratings.c` этот файл
 * дополняется реальными функциями на месте (рейтинги культуры, процветания,
 * мира и милости императора).
 */

/**
 * Записает разрушенное здание в рейтинг мира (`city_ratings_peace_building_destroyed`) — **заглушка**.
 *
 * Точный перенос: `city/ratings.c:67` — switch по типу здания: палатки
 * (`HOUSE_SMALL_TENT`/`HOUSE_LARGE_TENT`), префектура, инженерный пост, колодец,
 * форт, parade ground, ворота и башня не считаются; все остальные типы
 * увеличивают `peace_destroyed_buildings` (с ограничением 12), что снижает
 * рейтинг мира при разрушении здания врагом
 * (`void city_ratings_peace_building_destroyed(building_type type)` из
 * `city/ratings.h:25`; вызывается из
 * [com.bsl90.exp.julius.building.buildingDestroyByEnemy]).
 *
 * Заглушка: реализация `city/ratings.c` ещё не перенесена.
 * Последствие: рейтинг мира не снижается — разрушенные здания не учитываются.
 *
 * @param type Тип разрушенного здания
 */
fun cityRatingsPeaceBuildingDestroyed(type: BuildingType) {
    // Заглушка: city/ratings.c снижает рейтинг мира при разрушении здания.
}