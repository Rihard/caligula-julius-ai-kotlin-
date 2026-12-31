package com.bsl90.exp.julius.map

/**
 * Изображения карты — файл-заглушка модуля `map/image.c` (+ `map/image.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `map/image.c` этот файл
 * дополняется реальными функциями на месте. Не путать с `MapSprite.kt`
 * (`map/sprite.h`) — это другой C-модуль.
 */

/**
 * Устанавливает изображение клетки (`map_image_set`) — **заглушка**.
 *
 * Точный перенос: `map/image.c` записывает идентификатор изображения клетки
 * (`map_image.items[grid_offset] = image_id`) (`void map_image_set(int
 * grid_offset, int image_id)` из `map/image.h:7`; вызывается из
 * [com.bsl90.exp.julius.building.placePlaza] для сброса изображения клетки
 * площади).
 *
 * Заглушка: реализация `map/image.c` ещё не перенесена. Последствие:
 * изображение клетки не сбрасывается — при размещении площади старое
 * изображение клетки остаётся до переноса `map/image.c`.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @param imageId Идентификатор изображения клетки
 */
fun mapImageSet(gridOffset: Int, imageId: Int) {
    // Заглушка: map/image.c устанавливает изображение клетки.
}

/**
 * Изображение клетки (`map_image_at`) — **заглушка**.
 *
 * Точный перенос: `map/image.c:8–11` возвращает `images.items[grid_offset]`
 * (статическая память `grid_u16 images` — нулевая).
 *
 * Заглушка: реализация `map/image.c` ещё не перенесена; возвращает 0 —
 * значение нулевой статической памяти. Последствие: `calculateLookup`
 * модуля вида (`city/View.kt`) считает все клетки невалидными (`0 < 6`) —
 * таблица `viewToGridOffsetLookup` полностью из -1, `doValidCallback`
 * не срабатывает — до переноса `map/image.c`.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @return Изображение клетки (пока 0)
 */
fun mapImageAt(gridOffset: Int): Int = 0