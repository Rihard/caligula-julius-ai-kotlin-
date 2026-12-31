package com.bsl90.exp.julius.window

/**
 * Конец миссии — файл-заглушка модуля `window/mission_end.c`
 * (+ `window/mission_end.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `window/mission_end.c`
 * этот файл дополняется реальными функциями на месте (intermezzo победы и
 * увольнения, экран конца миссии).
 */

/**
 * Показывает экран победы (`window_mission_end_show_won`) — **заглушка**.
 *
 * Точный перенос: `window/mission_end.c:189–206` — сбрасывает состояние
 * кнопки мыши, затем в зависимости от сценария показывает intermezzo
 * (туториалы), видео победы кампании (`smk/win_game.smk` при ранге >= 10)
 * или видео `smk/victory_balcony.smk`/`smk/victory_senate.smk`
 * (`void window_mission_end_show_won(void)` из `window/mission_end.h:4`;
 * вызывается из `city/victory.c:132` — при победе с уже показанным
 * сообщением в `city_victory_check`).
 *
 * Заглушка: intermezzo и видео не перенесены; no-op. Последствие: экран
 * победы не показывается до переноса `window/mission_end.c`.
 */
fun windowMissionEndShowWon() {
    // Заглушка: window/mission_end.c показывает intermezzo/видео победы.
}

/**
 * Показывает экран увольнения (`window_mission_end_show_fired`) — **заглушка**.
 *
 * Точный перенос: `window/mission_end.c:207–210` — показывает intermezzo
 * `INTERMEZZO_FIRED`
 * (`void window_mission_end_show_fired(void)` из `window/mission_end.h:6`;
 * вызывается из `city/victory.c:123` — при увольнении с уже показанным
 * сообщением в `city_victory_check`).
 *
 * Заглушка: intermezzo не перенесён; no-op. Последствие: экран увольнения
 * не показывается до переноса `window/mission_end.c`.
 */
fun windowMissionEndShowFired() {
    // Заглушка: window/mission_end.c показывает intermezzo увольнения.
}