package com.bsl90.exp.julius.city

/**
 * Состояние миссии и туториала — порт `city/mission.c` (+ `city/mission.h`).
 *
 * Один C-модуль — один Kotlin-файл: флаг записи начального сейва (ленивая
 * установка), флаги показанных туториальных сообщений о пожаре и болезни
 * (ленивый одноразовый показ сообщения о болезни) и счётчик построенного
 * сената. Собственных типов, констант и static-состояния у модуля нет — всё
 * состояние живёт в `cityData.mission` (подструктура `city_data_t.mission`,
 * `city/data_private.h:371–381`; модуль использует 4 поля из 9).
 *
 * Порядок объявлений — C-порядок `mission.c:5–48` (порядок в `.h` совпадает
 * с `.c`).
 *
 * Зависимости: `city/data_private.h` → [cityData]/`CityDataMission`
 * (`city/DataPrivate.kt:1455,1761,1777`) — существуют целиком, заглушки
 * зависимостей не требуются.
 */

/**
 * Сбрасывает флаг записи начального сейва (`city_mission_reset_save_start`).
 *
 * C-потребитель: `window/mission_briefing.c:180` (при старте миссии).
 */
fun cityMissionResetSaveStart() {
    cityData.mission.startSavedGameWritten = 0
}

/**
 * Проверяет, нужно ли записать начальный сейв, с ленивой установкой флага
 * (`city_mission_should_save_start`).
 *
 * Ленивая установка: если флаг `startSavedGameWritten` равен 0 — выставить 1
 * и вернуть 1 (начальный сейв записывается один раз); иначе вернуть 0.
 *
 * @return 1, если флаг был 0 (и выставлен в 1), иначе 0
 */
fun cityMissionShouldSaveStart(): Int {
    if (cityData.mission.startSavedGameWritten == 0) {
        cityData.mission.startSavedGameWritten = 1
        return 1
    } else {
        return 0
    }
}

/**
 * Устанавливает флаг «туториальное сообщение о пожаре показано»
 * (`city_mission_tutorial_set_fire_message_shown`).
 *
 * Параметр записывается в поле дословно, без нормализации до 0/1 (C не
 * нормализует).
 *
 * @param shown Значение флага
 */
fun cityMissionTutorialSetFireMessageShown(shown: Int) {
    cityData.mission.tutorialFireMessageShown = shown
}

/**
 * Устанавливает флаг «туториальное сообщение о болезни показано»
 * (`city_mission_tutorial_set_disease_message_shown`).
 *
 * Параметр записывается в поле дословно, без нормализации до 0/1 (C не
 * нормализует).
 *
 * @param shown Значение флага
 */
fun cityMissionTutorialSetDiseaseMessageShown(shown: Int) {
    cityData.mission.tutorialDiseaseMessageShown = shown
}

/**
 * Проверяет, нужно ли показать туториальное сообщение о болезни, с ленивой
 * установкой флага (`city_mission_tutorial_show_disease_message`).
 *
 * Ленивая установка: если флаг `tutorialDiseaseMessageShown` равен 0 —
 * выставить 1 и вернуть 1 (сообщение показывается один раз); иначе вернуть 0.
 *
 * @return 1, если флаг был 0 (и выставлен в 1), иначе 0
 */
fun cityMissionTutorialShowDiseaseMessage(): Int {
    if (cityData.mission.tutorialDiseaseMessageShown == 0) {
        cityData.mission.tutorialDiseaseMessageShown = 1
        return 1
    } else {
        return 0
    }
}

/**
 * Увеличивает счётчик построенного сената на 1
 * (`city_mission_tutorial_add_senate`).
 *
 * Инкремент без клампов (C `int32_t`).
 */
fun cityMissionTutorialAddSenate() {
    cityData.mission.tutorialSenateBuilt++
}

/**
 * Проверяет, построен ли сенат (`city_mission_tutorial_has_senate`).
 *
 * C-предикат `int` 0/1; порт возвращает `Int` (правило «`Int` везде»).
 *
 * @return 1, если `tutorialSenateBuilt > 0`, иначе 0
 */
fun cityMissionTutorialHasSenate(): Int {
    if (cityData.mission.tutorialSenateBuilt > 0) {
        return 1
    } else {
        return 0
    }
}