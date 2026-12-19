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
}