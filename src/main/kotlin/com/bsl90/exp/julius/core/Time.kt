package com.bsl90.exp.julius.core

/**
 * Время — файл-заглушка модуля `core/time.c` (+ `core/time.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `core/time.c` этот файл
 * дополняется реальными функциями на месте.
 */

/**
 * Возвращает текущее время в миллисекундах (`time_get_millis`) — **заглушка**.
 *
 * Точный перенос: `core/time.c` возвращает сохранённое значение
 * `time_millis` (`typedef unsigned int time_millis` — используется только
 * для разностей; `time_millis time_get_millis(void)` из `core/time.h:19`;
 * вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionUpdateRoadOrientation]
 * для порога 1500 мс).
 *
 * Заглушка: реализация `core/time.c` ещё не перенесена; всегда возвращается
 * 0. Последствие: `roadLastUpdate` остаётся 0, `0 - 0 > 1500` ложно —
 * ориентация дорог не переключается (ворота/арка всегда с ориентацией 1).
 *
 * @return Текущее время в миллисекундах (пока 0)
 */
fun timeGetMillis(): Int = 0