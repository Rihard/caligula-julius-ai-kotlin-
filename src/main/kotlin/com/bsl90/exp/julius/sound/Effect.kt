package com.bsl90.exp.julius.sound

/**
 * Звуковые эффекты — файл-заглушка модуля `sound/effect.c` (+ `sound/effect.h`),
 * первый файл пакета `sound`.
 *
 * Один C-модуль — один Kotlin-файл: при переносе `sound/effect.c` этот файл
 * дополняется реальными функциями на месте (громкость эффектов, воспроизведение).
 */

/**
 * SOUND_EFFECT_EXPLOSION = 5 — член анонимного C-enum `sound_effect`
 * (`sound/effect.h:9`) — звук взрыва.
 *
 * Полный enum (44 значения) не портирован: добавлено только значение,
 * используемое `building/destruction.c`
 * ([com.bsl90.exp.julius.building.buildingDestroyFirstOfType]).
 */
const val SOUND_EFFECT_EXPLOSION = 5

/**
 * SOUND_EFFECT_FANFARE = 6 — член анонимного C-enum `sound_effect`
 * (`sound/effect.h:10`) — фанфары сообщения города.
 *
 * Полный enum (44 значения) не портирован: добавлено только значение,
 * используемое `city/message.c` (`play_sound`).
 */
const val SOUND_EFFECT_FANFARE = 6

/**
 * SOUND_EFFECT_FANFARE_URGENT = 7 — член анонимного C-enum `sound_effect`
 * (`sound/effect.h:11`) — срочные фанфары сообщения города.
 *
 * Полный enum (44 значения) не портирован: добавлено только значение,
 * используемое `city/message.c` (`play_sound` — при `urgent == 1`).
 */
const val SOUND_EFFECT_FANFARE_URGENT = 7

/**
 * Воспроизводит звуковой эффект (`sound_effect_play`) — **заглушка**.
 *
 * Точный перенос: `sound/effect.c:14` проверяет, включены ли звуковые эффекты
 * в настройках (`setting_sound(SOUND_EFFECTS)->enabled`), проверяет, не занят
 * ли канал (`sound_device_is_channel_playing(effect)`), и воспроизводит канал
 * с настроенной громкостью
 * (`void sound_effect_play(int effect)` из `sound/effect.h:48`; вызывается из
 * [com.bsl90.exp.julius.building.buildingDestroyFirstOfType]).
 *
 * Заглушка: реализация `sound/effect.c` ещё не перенесена.
 * Последствие: звук не воспроизводится — разрушение здания проходит молча.
 *
 * @param effect Идентификатор звукового эффекта (`SOUND_EFFECT_*`)
 */
fun soundEffectPlay(effect: Int) {
    // Заглушка: sound/effect.c воспроизводит звуковой эффект.
}