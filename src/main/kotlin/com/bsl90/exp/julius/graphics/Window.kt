package com.bsl90.exp.julius.graphics

/**
 * Окно — файл-заглушка модуля `graphics/window.c` (+ `graphics/window.h`).
 * Первый файл пакета `graphics`.
 *
 * Один C-модуль — один Kotlin-файл: при переносе `graphics/window.c` этот
 * файл дополняется реальными функциями на месте.
 */

/**
 * Немедленно инвалидирует окно (`window_invalidate`) — **заглушка**.
 *
 * Точный перенос: `graphics/window.c` выполняет
 * `data.refresh_immediate = 1; data.refresh_on_draw = 1` — полное обновление
 * экрана перед продолжением (`graphics/window.c:52–56`;
 * `graphics/window.h:91`).
 *
 * Заглушка: реализация `graphics/window.c` ещё не перенесена. Последствие:
 * экран не перерисовывается после очистки земли (`clearLandConfirmed`).
 */
fun windowInvalidate() {
    // Заглушка: graphics/window.c инвалидирует окно.
}

/**
 * WINDOW_CITY = 17 — 18-й член C-enum `window_id` (`graphics/window.h:28`) —
 * окно города.
 *
 * Полный enum `window_id` не портируется — только нужное значение (формат
 * «член C-enum» по прецеденту `SOUND_EFFECT_EXPLOSION` в пакете `sound`).
 * Используется `city_message_post` модуля `city/message.c` — ветка
 * `use_popup && window_is(WINDOW_CITY)`.
 */
const val WINDOW_CITY = 17

/**
 * Проверяет, открыто ли окно с данным идентификатором (`window_is`) —
 * **заглушка**.
 *
 * Точный перенос: `graphics/window.c:68–71` сравнивает
 * `data.current_window->id == id`
 * (`int window_is(window_id id)` из `graphics/window.h:107`; вызывается из
 * `city_message_post` модуля `city/message.c` — `city/message.c:190`).
 *
 * Заглушка: реализация `graphics/window.c` ещё не перенесена; возвращает 0 —
 * «окно не открыто» (значение нетронутого C-состояния). Последствие:
 * сообщение с `usePopup = 1` всегда уходит в очередь (ветка
 * `showMessagePopup` недостижима из `cityMessagePost`).
 *
 * @param id Идентификатор окна (`WINDOW_*`)
 * @return 1, если окно открыто (всегда 0 — заглушка)
 */
fun windowIs(id: Int): Int = 0