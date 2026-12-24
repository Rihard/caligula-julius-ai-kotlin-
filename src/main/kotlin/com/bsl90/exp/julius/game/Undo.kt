package com.bsl90.exp.julius.game

import com.bsl90.exp.julius.building.Building

/**
 * Отмена действий (undo) — порт `game/undo.c` (+ `game/undo.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции проверки истории
 * отмены, используемые портируемым кодом.
 */

/**
 * Проверяет, содержит ли история отмены здание (`game_undo_contains_building`) — **заглушка**.
 *
 * Точный перенос: `game/undo.c` проверяет, есть ли в истории отмены
 * (undo) запись, ссылающаяся на здание с идентификатором [buildingId]
 * (вызывается из [com.bsl90.exp.julius.building.buildingCreate] при поиске
 * свободного слота).
 *
 * Заглушка: реализация `game/undo.c` ещё не перенесена; в нетронутом
 * состоянии история пуста, поэтому возвращается `false`.
 *
 * @param buildingId Идентификатор здания
 * @return `true`, если история отмены содержит это здание (пока всегда `false`)
 */
fun gameUndoContainsBuilding(buildingId: Int): Boolean = false

/**
 * Регистрирует здание в стеке отмены (`game_undo_add_building`) — **заглушка**.
 *
 * Точный перенос: `game/undo.c` регистрирует здание [Building] в стеке отмены
 * (undo), чтобы размещение здания можно было отменить (вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionPlaceBuilding] после
 * создания здания).
 *
 * Заглушка: реализация `game/undo.c` ещё не перенесена. Последствие: отмена
 * размещения здания не работает до переноса `game/undo.c`.
 *
 * @param b Здание
 */
fun gameUndoAddBuilding(b: Building) {
    // Заглушка: game/undo.c регистрирует здание в стеке отмены.
}

/**
 * Восстанавливает состояние зданий из истории отмены (`game_undo_restore_building_state`) — **заглушка**.
 *
 * Точный перенос: `game/undo.c` проходит по записям истории отмены и для
 * каждого здания возвращает состояние `DELETED_BY_PLAYER` в `IN_USE` и
 * сбрасывает `is_deleted` (`game/undo.c:123–131`).
 *
 * Заглушка: реализация `game/undo.c` ещё не перенесена. Последствие: отмена
 * очистки земли не работает — здания не восстанавливаются до переноса
 * `game/undo.c`.
 */
fun gameUndoRestoreBuildingState() {
    // Заглушка: game/undo.c восстанавливает состояние зданий.
}

/**
 * Восстанавливает карту из истории отмены (`game_undo_restore_map`) — **заглушка**.
 *
 * Точный перенос: `game/undo.c` восстанавливает рельеф (`map_terrain_restore`),
 * акведуки (`map_aqueduct_restore`), опционально свойства карты
 * (`map_property_restore` при [includeProperties] != 0) и изображения карты
 * (`restore_map_images`) (`game/undo.c:151–159`).
 *
 * Заглушка: реализация `game/undo.c` ещё не перенесена. Последствие: карта не
 * восстанавливается при отмене очистки земли.
 *
 * @param includeProperties Включать ли восстановление свойств карты
 */
fun gameUndoRestoreMap(includeProperties: Int) {
    // Заглушка: game/undo.c восстанавливает карту.
}

/**
 * Отключает историю отмены (`game_undo_disable`) — **заглушка**.
 *
 * Точный перенос: `game/undo.c` выполняет `data.available = 0` — отмена
 * становится недоступной (`game/undo.c:41–44`).
 *
 * Заглушка: реализация `game/undo.c` ещё не перенесена. Последствие: undo не
 * отключается при подтверждении удаления форта (`clearLandConfirmed`).
 */
fun gameUndoDisable() {
    // Заглушка: game/undo.c отключает историю отмены.
}