package com.bsl90.exp.julius.scenario

import com.bsl90.exp.julius.map.MapPoint

/**
 * Карта сценария — порт `scenario/map.c` (+ `scenario/map.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут точки сценария (вход/выход,
 * река, стада, рыба), используемые портируемым кодом. Имя файла —
 * `ScenarioMap`, а не `Map`: `Map` совпадает со стандартным
 * `kotlin.collections.Map`. Первый файл модуля `scenario/map.c`, второй файл
 * пакета `scenario` (первый — `scenario/Property.kt`).
 */

/**
 * Точка входа реки (`scenario_map_river_entry`) — **заглушка**.
 *
 * Точный перенос: `scenario/map.c:47–50` возвращает точку
 * `scenario.river_entry_point` из данных сценария (`map_point
 * scenario_map_river_entry(void)` из `scenario/map.h:18`; вызывается из
 * [com.bsl90.exp.julius.building.buildingDockUpdateOpenWaterAccess] и
 * [com.bsl90.exp.julius.building.buildingDockIsConnectedToOpenWater] для
 * пересчёта водных расстояний лодок).
 *
 * Заглушка: реализация `scenario/map.c` ещё не перенесена; данные сценария
 * (`scenario.river_entry_point`) не портированы — возвращается `MapPoint()`
 * (0, 0), нулевая точка нетронутого сценария. Последствие: водные расстояния
 * для лодок считаются от (0, 0) до переноса `scenario/map.c`.
 *
 * @return Точка входа реки (пока (0, 0))
 */
fun scenarioMapRiverEntry(): MapPoint = MapPoint()