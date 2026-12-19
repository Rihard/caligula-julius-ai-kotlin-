package com.bsl90.exp.julius.core

/**
 * Изображение — порт структуры `image` из `core/image.h`.
 *
 * ЗАГЛУШКА: оставлены только поля, используемые `buildingAnimationOffset`
 * (`animationSpeedId`, `animationCanReverse`, `numAnimationSprites`);
 * полный набор полей C-структуры будет добавлен при переносе модуля image.
 */
data class Image(
    /** int animation_speed_id — идентификатор скорости анимации. */
    val animationSpeedId: Int = 0,

    /** int animation_can_reverse — может ли анимация идти в обратную сторону. */
    val animationCanReverse: Int = 0,

    /** int num_animation_sprites — число кадров анимации. */
    val numAnimationSprites: Int = 0,
)