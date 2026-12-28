package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.map.MapTile

/**
 * Карта города (вход/выход, флаги, крупнейшие дорожные сети) — часть
 * `city/map.c` (+ `city/map.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `city/map.c` этот файл
 * дополняется реальными функциями на месте. Сейчас перенесены только точки
 * входа/выхода — **заглушки** (D4): в C
 * ([cityMapEntryPoint]/[cityMapExitPoint]) возвращают указатели на тайлы
 * `city_data.map.entry_point` / `city_data.map.exit_point` (`city/map.c:6–13`,
 * объявление `city/map.h:6–7`); заглушка возвращает `MapTile(0, 0, 0)` —
 * значение нетронутого `city_data.map` (нулевая инициализация).
 * Последствие: вход/выход города в (0, 0).
 */

/**
 * Возвращает точку входа в город (`city_map_entry_point`) — **заглушка**.
 *
 * Точный перенос: `city/map.c:6–9` возвращает `&city_data.map.entry_point` —
 * тайл входа в город (`const map_tile *city_map_entry_point(void)` из
 * `city/map.h:6`; вызывается из
 * [com.bsl90.exp.julius.building.buildingMaintenanceCheckRomeAccess]).
 *
 * Заглушка: реализация `city/map.c` ещё не перенесена; возвращается
 * `MapTile(0, 0, 0)` — значение нетронутого `city_data.map`. Последствие:
 * точка входа в (0, 0).
 *
 * @return Тайл входа в город (пока (0, 0))
 */
fun cityMapEntryPoint(): MapTile = MapTile(0, 0, 0)

/**
 * Возвращает точку выхода из города (`city_map_exit_point`) — **заглушка**.
 *
 * Точный перенос: `city/map.c:11–14` возвращает `&city_data.map.exit_point` —
 * тайл выхода из города (`const map_tile *city_map_exit_point(void)` из
 * `city/map.h:7`; вызывается из
 * [com.bsl90.exp.julius.building.buildingMaintenanceCheckRomeAccess]).
 *
 * Заглушка: реализация `city/map.c` ещё не перенесена; возвращается
 * `MapTile(0, 0, 0)` — значение нетронутого `city_data.map`. Последствие:
 * точка выхода в (0, 0).
 *
 * @return Тайл выхода из города (пока (0, 0))
 */
fun cityMapExitPoint(): MapTile = MapTile(0, 0, 0)