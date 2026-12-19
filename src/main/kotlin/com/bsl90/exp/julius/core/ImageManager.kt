package com.bsl90.exp.julius.core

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