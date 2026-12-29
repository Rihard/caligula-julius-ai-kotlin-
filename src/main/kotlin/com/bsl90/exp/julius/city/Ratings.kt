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

/**
 * Снижает процветание после спасательного займа
 * (`city_ratings_reduce_prosperity_after_bailout`) — **заглушка**.
 *
 * Точный перенос: `city/ratings.c:58–65` снижает `prosperity` на 3 (не ниже
 * 0) и выставляет `prosperity_explanation = 8` (`void
 * city_ratings_reduce_prosperity_after_bailout(void)` из
 * `city/ratings.h:23`; вызывается из
 * [com.bsl90.exp.julius.city.cityEmperorUpdate] — в ветке первого спасательного
 * займа при долге города).
 *
 * Заглушка: реализация `city/ratings.c` ещё не перенесена; no-op.
 * Последствие: процветание не снижается после спасательного займа до переноса
 * `city/ratings.c`.
 */
fun cityRatingsReduceProsperityAfterBailout() {
    // Заглушка: city/ratings.c снижает prosperity на 3 после займа.
}

/**
 * Изменяет милость императора (`city_ratings_change_favor`) — **заглушка**.
 *
 * Точный перенос: `city/ratings.c:100–103` ставит
 * `favor = calc_bound(favor + amount, 0, 100)` (`void
 * city_ratings_change_favor(int amount)` из `city/ratings.h:31`; вызывается из
 * [com.bsl90.exp.julius.city.cityEmperorUpdate] — повторный долг (−5), долг
 * 12+ месяцев (−10), разгром армии Цезаря (+10) — и
 * [com.bsl90.exp.julius.city.cityEmperorSendGift] — бонус за подарок).
 *
 * Заглушка: реализация `city/ratings.c` ещё не перенесена; no-op.
 * Последствие: милость не меняется (подарки, долги, разгром Цезаря) до
 * переноса `city/ratings.c`.
 *
 * @param amount Изменение милости (отрицательное — снижение)
 */
fun cityRatingsChangeFavor(amount: Int) {
    // Заглушка: city/ratings.c ставит favor = calc_bound(favor + amount, 0, 100).
}

/**
 * Ограничивает милость императора сверху (`city_ratings_limit_favor`) —
 * **заглушка**.
 *
 * Точный перенос: `city/ratings.c:116–121` ограничивает `favor` сверху
 * значением [maxFavor] (`void city_ratings_limit_favor(int max_favor)` из
 * `city/ratings.h:37`; вызывается из
 * [com.bsl90.exp.julius.city.cityEmperorUpdate] — в состоянии долга 3 после
 * 12 месяцев, когда армия Цезаря не на имперских землях).
 *
 * Заглушка: реализация `city/ratings.c` ещё не перенесена; no-op.
 * Последствие: потолок милости не применяется до переноса `city/ratings.c`.
 *
 * @param maxFavor Максимальное значение милости
 */
fun cityRatingsLimitFavor(maxFavor: Int) {
    // Заглушка: city/ratings.c ограничивает favor сверху значением maxFavor.
}