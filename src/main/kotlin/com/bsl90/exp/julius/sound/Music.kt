package com.bsl90.exp.julius.sound

/**
 * Музыка — файл-заглушка модуля `sound/music.c` (+ `sound/music.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `sound/music.c` этот файл
 * дополняется реальными функциями на месте (выбор и смена трека,
 * воспроизведение, остановка).
 */

/**
 * Останавливает музыку (`sound_music_stop`) — **заглушка**.
 *
 * Точный перенос: `sound/music.c:121–126` — вызывает
 * `sound_device_stop_music()` и сбрасывает состояние: `data.current_track`
 * в `TRACK_NONE`, `data.next_check` в 0
 * (`void sound_music_stop(void)` из `sound/music.h:12`; вызывается из
 * `city/victory.c:130` — при победе в `city_victory_check`).
 *
 * Заглушка: состояние музыки (`data`) не перенесено; no-op. Последствие:
 * музыка не останавливается при победе до переноса `sound/music.c`.
 */
fun soundMusicStop() {
    // Заглушка: sound/music.c вызывает sound_device_stop_music() и сбрасывает
    // current_track/next_check.
}