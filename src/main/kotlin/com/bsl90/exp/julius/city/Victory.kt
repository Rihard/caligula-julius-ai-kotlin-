package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.buildingConstructionClearType
import com.bsl90.exp.julius.game.gameTimeYear
import com.bsl90.exp.julius.scenario.scenarioCriteriaCulture
import com.bsl90.exp.julius.scenario.scenarioCriteriaCultureEnabled
import com.bsl90.exp.julius.scenario.scenarioCriteriaFavor
import com.bsl90.exp.julius.scenario.scenarioCriteriaFavorEnabled
import com.bsl90.exp.julius.scenario.scenarioCriteriaMaxYear
import com.bsl90.exp.julius.scenario.scenarioCriteriaPeace
import com.bsl90.exp.julius.scenario.scenarioCriteriaPeaceEnabled
import com.bsl90.exp.julius.scenario.scenarioCriteriaPopulation
import com.bsl90.exp.julius.scenario.scenarioCriteriaPopulationEnabled
import com.bsl90.exp.julius.scenario.scenarioCriteriaProsperity
import com.bsl90.exp.julius.scenario.scenarioCriteriaProsperityEnabled
import com.bsl90.exp.julius.scenario.scenarioCriteriaSurvivalEnabled
import com.bsl90.exp.julius.scenario.scenarioCriteriaTimeLimitEnabled
import com.bsl90.exp.julius.scenario.scenarioIsOpenPlay
import com.bsl90.exp.julius.sound.soundMusicStop
import com.bsl90.exp.julius.window.windowMissionEndShowFired
import com.bsl90.exp.julius.window.windowMissionEndShowWon
import com.bsl90.exp.julius.window.windowVictoryDialogShow

/**
 * Условия победы — полный перенос модуля `city/victory.c`
 * (+ `city/victory.h`).
 *
 * Состояние победы/поражения города ([VictoryState]), проверка критериев
 * сценария (культура, процветание, мир, милость, население, лимит времени,
 * выживание), проверка вторжения и депопуляции, показ сообщений и диалогов
 * победы/увольнения, режим «продолжить править» (continue governing).
 *
 * C-потребители (`city_victory_*`): `window/mission_end.c`, `window/city.c`,
 * `window/set_salary.c`, `window/victory_dialog.c`, `game/tick.c`,
 * `game/file.c`, `game/cheats.c`, `game/state.c`, `game/file_editor.c` —
 * не перенесены.
 */

/**
 * Состояние победы — порт анонимного C-enum из `city/victory.h:4–8`.
 *
 * Хранится в поле [VictoryData.state] статического struct `data`
 * (`victory.c:16–19`); в C сравнивается и возвращается как `int`.
 */
enum class VictoryState(val value: Int) {
    /** VICTORY_STATE_LOST = -1 */
    LOST(-1),

    /** VICTORY_STATE_NONE = 0 */
    NONE(0),

    /** VICTORY_STATE_WON = 1 */
    WON(1);

    companion object {
        /**
         * Находит состояние победы по числовому значению.
         *
         * @param value Числовое значение состояния
         * @return Состояние или `null`, если не найдено
         */
        fun fromValue(value: Int): VictoryState? = entries.find { it.value == value }
    }
}

// ---------------------------------------------------------------------------
// Состояние (C static struct data, victory.c:16–19)
// ---------------------------------------------------------------------------

/**
 * Статическое состояние модуля — порт static-struct `data`
 * (`victory.c:16–19`).
 *
 * Конвенция: несколько связанных static-полей C → `private object`.
 * Начальные значения = memset-0 (C-статическая память): [state] =
 * [VictoryState.NONE] (значение 0), [forceWin] = 0.
 */
private object VictoryData {

    /** int state — текущее состояние победы. */
    var state: VictoryState = VictoryState.NONE

    /** int force_win — флаг принудительной победы (чит-код `game/cheats.c:37`). */
    var forceWin: Int = 0
}

// ---------------------------------------------------------------------------
// Функции (порядок victory.c:21–169)
// ---------------------------------------------------------------------------

/**
 * Сбрасывает состояние победы (`city_victory_reset`).
 *
 * Обнуляет [VictoryData.state] (в [VictoryState.NONE]) и [VictoryData.forceWin]
 * (`victory.c:21–25`). Вызывается при загрузке игры и смене миссии
 * (`game/file.c:96`, `game/state.c:17`, `window/victory_dialog.c:109`).
 */
fun cityVictoryReset() {
    VictoryData.state = VictoryState.NONE
    VictoryData.forceWin = 0
}

/**
 * Принудительно выставляет победу (`city_victory_force_win`).
 *
 * Ставит флаг [VictoryData.forceWin]; следующая [cityVictoryCheck] перекрывает
 * состояние в [VictoryState.WON] (`victory.c:116–118`). Вызывается из
 * чит-кода `game/cheats.c:37`.
 */
fun cityVictoryForceWin() {
    VictoryData.forceWin = 1
}

/**
 * Возвращает текущее состояние победы (`city_victory_state`).
 *
 * В C возвращает `int`; в Kotlin — типизированный [VictoryState] (расхождение
 * зафиксировано: C-потребители не перенесены, совместимость не нарушается).
 *
 * @return Текущее состояние победы
 */
fun cityVictoryState(): VictoryState = VictoryData.state

/**
 * Определяет состояние победы (`determine_victory_state`) — private-хелпер
 * [cityVictoryCheck].
 *
 * Порт `victory.c:37–104` дословно, включая ветки-баги C:
 * - `victory.c:73–81` — два последовательных блока `if (!has_criteria)`:
 *   второй проверяет time limit/survival (C-баг: время работает только если
 *   другие критерии не заданы — пометка в C);
 * - `victory.c:100–102` — финальный `if (!has_criteria) state = NONE`
 *   перекрывает результаты проверок времени и вторжения;
 * - `victory.c:90–94` — вторжение: врагов больше `2 + soldiers` и население
 *   упало ниже `highest_ever / 4` → [VictoryState.LOST]; `victory.c:95–99` —
 *   враги есть и население <= 0 → [VictoryState.LOST].
 *
 * @return Состояние победы: [VictoryState.WON] (начальное), [VictoryState.NONE]
 *   (критерии не достигнуты/не заданы) или [VictoryState.LOST]
 */
private fun determineVictoryState(): VictoryState {
    var state = VictoryState.WON
    var hasCriteria = 0

    if (scenarioCriteriaCultureEnabled() != 0) {
        hasCriteria = 1
        if (cityData.ratings.culture < scenarioCriteriaCulture()) {
            state = VictoryState.NONE
        }
    }
    if (scenarioCriteriaProsperityEnabled() != 0) {
        hasCriteria = 1
        if (cityData.ratings.prosperity < scenarioCriteriaProsperity()) {
            state = VictoryState.NONE
        }
    }
    if (scenarioCriteriaPeaceEnabled() != 0) {
        hasCriteria = 1
        if (cityData.ratings.peace < scenarioCriteriaPeace()) {
            state = VictoryState.NONE
        }
    }
    if (scenarioCriteriaFavorEnabled() != 0) {
        hasCriteria = 1
        if (cityData.ratings.favor < scenarioCriteriaFavor()) {
            state = VictoryState.NONE
        }
    }
    if (scenarioCriteriaPopulationEnabled() != 0) {
        hasCriteria = 1
        if (cityData.population.population < scenarioCriteriaPopulation()) {
            state = VictoryState.NONE
        }
    }

    if (hasCriteria == 0) {
        state = VictoryState.NONE
    }
    // C-баг: время работает только если другие критерии не заданы (victory.c:76)
    if (hasCriteria == 0) {
        if (scenarioCriteriaTimeLimitEnabled() != 0 || scenarioCriteriaSurvivalEnabled() != 0) {
            hasCriteria = 1
        }
    }
    if (gameTimeYear() >= scenarioCriteriaMaxYear()) {
        if (scenarioCriteriaTimeLimitEnabled() != 0) {
            state = VictoryState.LOST
        } else if (scenarioCriteriaSurvivalEnabled() != 0) {
            state = VictoryState.WON
        }
    }

    if (cityFiguresTotalInvadingEnemies() > 2 + cityData.figure.soldiers) {
        if (cityData.population.population < cityData.population.highestEver / 4) {
            state = VictoryState.LOST
        }
    }
    if (cityFiguresTotalInvadingEnemies() > 0) {
        if (cityData.population.population <= 0) {
            state = VictoryState.LOST
        }
    }
    if (hasCriteria == 0) {
        state = VictoryState.NONE
    }
    return state
}

/**
 * Ежедневная проверка победы (`city_victory_check`).
 *
 * Порт `victory.c:106–140` дословно: в открытой игре (`scenarioIsOpenPlay`) —
 * ранний возврат; иначе состояние пересчитывается [determineVictoryState],
 * затем перекрывается `mission.hasWon` (продолжение правления истекло →
 * [VictoryState.WON]) и [VictoryData.forceWin] (принудительная победа).
 * При состоянии != [VictoryState.NONE] — очистка типа строительства и показ:
 * для [VictoryState.LOST] — сообщения/экрана увольнения (флаг
 * `mission.firedMessageShown`), для [VictoryState.WON] — остановки музыки и
 * диалога/экрана победы (флаг `mission.victoryMessageShown`).
 *
 * C-баг (`victory.c:131–137`): в ветке WON [VictoryData.forceWin] сбрасывается
 * только при уже показанном сообщении (`victoryMessageShown`); при первом
 * показе диалога победы — нет.
 */
fun cityVictoryCheck() {
    if (scenarioIsOpenPlay() != 0) {
        return
    }
    VictoryData.state = determineVictoryState()

    if (cityData.mission.hasWon != 0) {
        VictoryData.state =
            if (cityData.mission.continueMonthsLeft <= 0) VictoryState.WON else VictoryState.NONE
    }
    if (VictoryData.forceWin != 0) {
        VictoryData.state = VictoryState.WON
    }
    if (VictoryData.state != VictoryState.NONE) {
        buildingConstructionClearType()
        if (VictoryData.state == VictoryState.LOST) {
            if (cityData.mission.firedMessageShown != 0) {
                windowMissionEndShowFired()
            } else {
                cityData.mission.firedMessageShown = 1
                cityMessagePost(1, MESSAGE_FIRED, 0, 0)
            }
            VictoryData.forceWin = 0
        } else if (VictoryData.state == VictoryState.WON) {
            soundMusicStop()
            if (cityData.mission.victoryMessageShown != 0) {
                windowMissionEndShowWon()
                VictoryData.forceWin = 0
            } else {
                cityData.mission.victoryMessageShown = 1
                windowVictoryDialogShow()
            }
        }
    }
}

/**
 * Уменьшает счётчик месяцев режима «продолжить править»
 * (`city_victory_update_months_to_govern`).
 *
 * При `mission.hasWon` декрементирует `mission.continueMonthsLeft`
 * (`victory.c:142–147`); вызывается ежемесячно из `game/tick.c`.
 */
fun cityVictoryUpdateMonthsToGovern() {
    if (cityData.mission.hasWon != 0) {
        cityData.mission.continueMonthsLeft--
    }
}

/**
 * Включает режим «продолжить править» (`city_victory_continue_governing`).
 *
 * Ставит `mission.hasWon`, добавляет [months] к
 * `mission.continueMonthsLeft`, запоминает выбор в
 * `mission.continueMonthsChosen`, обнуляет жалованье императора
 * (`salaryRank`/`salaryAmount`) и пересчитывает его
 * [com.bsl90.exp.julius.city.cityFinanceUpdateSalary] (`victory.c:149–157`).
 *
 * @param months Число месяцев режима «продолжить править»
 */
fun cityVictoryContinueGoverning(months: Int) {
    cityData.mission.hasWon = 1
    cityData.mission.continueMonthsLeft += months
    cityData.mission.continueMonthsChosen = months
    cityData.emperor.salaryRank = 0
    cityData.emperor.salaryAmount = 0
    cityFinanceUpdateSalary()
}

/**
 * Выключает режим «продолжить править» (`city_victory_stop_governing`).
 *
 * Сбрасывает `mission.hasWon`, `mission.continueMonthsLeft` и
 * `mission.continueMonthsChosen` в 0 (`victory.c:159–164`).
 */
fun cityVictoryStopGoverning() {
    cityData.mission.hasWon = 0
    cityData.mission.continueMonthsLeft = 0
    cityData.mission.continueMonthsChosen = 0
}

/**
 * Возвращает флаг режима «продолжить править» (`city_victory_has_won`).
 *
 * @return `mission.hasWon` — 1, если игрок продолжил править после победы
 */
fun cityVictoryHasWon(): Int = cityData.mission.hasWon