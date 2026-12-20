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


/**
 * Менеджер изображений — порт `image_get` из `core/image.h`.
 *
 * ЗАГЛУШКА: возвращает изображение с нулевыми параметрами анимации для
 * любого идентификатора; настоящий загрузчик изображений будет добавлен
 * при переносе модуля image.
 */
object ImageManager {

    /** const image *image_get(int id) */
    fun imageGet(id: Int): Image = Image()
}