package com.bsl90.exp.julius.game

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