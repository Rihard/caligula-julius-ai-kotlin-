package com.bsl90.exp.julius.map

/**
 * Спрайты карты — порт `map_sprite_animation_at` / `map_sprite_animation_set`
 * из `map/sprite.h`.
 *
 * ЗАГЛУШКА: хранит значения спрайтов в памяти (по умолчанию 0); настоящая
 * карта с сеткой спрайтов будет добавлена при переносе модуля map/sprite.
 */
object MapSprite {

    private val animations = mutableMapOf<Int, Int>()

    /** int map_sprite_animation_at(int grid_offset) */
    fun mapSpriteAnimationAt(gridOffset: Int): Int = animations[gridOffset] ?: 0

    /** void map_sprite_animation_set(int grid_offset, int value) */
    fun mapSpriteAnimationSet(gridOffset: Int, value: Int) {
        animations[gridOffset] = value
    }

    /**
     * Тип моста в клетке (`map_sprite_bridge_at`) — **заглушка**.
     *
     * Точный перенос: `map/sprite.c` возвращает номер части моста, стоящей в
     * клетке (см. `map/sprite.h`: сетка спрайтов хранит, какая часть моста где).
     *
     * Заглушка: реализация `map/sprite.c` ещё не перенесена; всегда
     * возвращается 0 — «моста нет». Последствие: ветка моста в `building/clone.c`
     * ([com.bsl90.exp.julius.building.buildingCloneTypeFromGridOffset]) при
     * `map_sprite_bridge_at > 6` не срабатывает и вернёт `BUILDING_LOW_BRIDGE`.
     *
     * @param gridOffset Смещение клетки на сетке карты
     * @return Тип (часть) моста в клетке (пока всегда 0)
     */
    fun mapSpriteBridgeAt(gridOffset: Int): Int = 0
}