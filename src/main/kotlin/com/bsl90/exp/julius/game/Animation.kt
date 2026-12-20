package com.bsl90.exp.julius.game

/**
 * Скорость анимации игры — порт `game_animation_should_advance`
 * из `game/animation.h`.
 *
 * ЗАГЛУШКА: всегда возвращает true (кадр продвигается); настоящий таймер
 * анимации будет добавлен при переносе модуля game/animation.
 */
object GameAnimation {

    /** int game_animation_should_advance(int speed) */
    fun gameAnimationShouldAdvance(speed: Int): Boolean = true
}