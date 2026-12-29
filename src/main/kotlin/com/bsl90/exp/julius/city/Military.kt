package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.buildingMenuUpdate
import com.bsl90.exp.julius.core.Calc
import com.bsl90.exp.julius.empire.empireCityGetVulnerableRoman
import com.bsl90.exp.julius.empire.empireCitySetForeign
import com.bsl90.exp.julius.empire.empireCitySetVulnerable
import com.bsl90.exp.julius.figure.formationGet
import com.bsl90.exp.julius.figure.formationLegionsKillInDistantBattle
import com.bsl90.exp.julius.figure.formationLegionsReturnFromDistantBattle
import com.bsl90.exp.julius.figure.MAX_FORMATIONS
import com.bsl90.exp.julius.scenario.scenarioDistantBattleEnemyTravelMonths
import com.bsl90.exp.julius.scenario.scenarioDistantBattleRomanTravelMonths

/**
 * Городские военные — порт `city/military.c` (+ `city/military.h`).
 *
 * Один C-модуль — один Kotlin-файл: счётчики легионов легионеров и легионов
 * имперской службы, пересчёт итогов по формациям, атака туземцев и полный
 * цикл дальней битвы. Собственных типов, констант и static-состояния у модуля
 * нет — всё состояние живёт в `cityData.military` и `cityData.distantBattle`.
 *
 * Порядок объявлений — C-порядок `military.c:14–305` (в `.h` порядок слегка
 * расходится: `init_distant_battle` объявлена до `has_distant_battle`/
 * `months_until_distant_battle`; порт следует `.c`).
 *
 * Последствия заглушек зависимостей (до переноса `core/calc.c`,
 * `empire/city.c`, `scenario/distant_battle.c`, `figure/formation_legion.c`):
 * - [Calc.calcPercentage] → 0: при победе `pctAdvantage = 0` → `pctLoss = 70`
 *   (ветка `< 10`) вместо реальной лестницы 70/50/25/15/10/5/0;
 * - [scenarioDistantBattleRomanTravelMonths] → 0:
 *   [cityMilitaryDispatchToDistantBattle] устанавливает
 *   `romanMonthsToTravelForth = 0` → [fightDistantBattle] всегда идёт в ветку
 *   `MESSAGE_DISTANT_BATTLE_LOST_NO_TROOPS`;
 * - [scenarioDistantBattleEnemyTravelMonths] → 0: в [updateTimeTraveled]
 *   `enemyMonthsTraveled = 1` (ветка `< enemyTravelMonths` недостижима);
 * - [empireCityGetVulnerableRoman] → 0: [cityMilitaryDetermineDistantBattleCity]
 *   устанавливает `cityData.distantBattle.city = 0`;
 * - [empireCitySetVulnerable]/[empireCitySetForeign] → no-op: тип города не
 *   меняется;
 * - [formationLegionsKillInDistantBattle]/[formationLegionsReturnFromDistantBattle]
 *   → no-op: потери и возврат солдат не выполняются;
 * - `Formation.numFigures`/`empireService` = 0: [cityMilitaryUpdateTotals]
 *   считает легионы с 0 солдат.
 */

/**
 * Обнуляет счётчик легионов легионеров (`city_military_clear_legionary_legions`).
 */
fun cityMilitaryClearLegionaryLegions() {
    cityData.military.legionaryLegions = 0
}

/**
 * Увеличивает счётчик легионов легионеров на 1 (`city_military_add_legionary_legion`).
 */
fun cityMilitaryAddLegionaryLegion() {
    cityData.military.legionaryLegions++
}

/**
 * Проверяет наличие легиона с легионерами (`city_military_has_legionary_legions`).
 *
 * C-предикат `int` 0/1; порт возвращает `Boolean` — существующая сигнатура
 * сохранена (её вызывают `building/Warehouse.kt` и `building/Barracks.kt`
 * в булевых контекстах).
 *
 * @return `true`, если есть легион с легионерами
 */
fun cityMilitaryHasLegionaryLegions(): Boolean = cityData.military.legionaryLegions > 0

/**
 * Возвращает всего легионов (`city_military_total_legions`).
 *
 * @return `cityData.military.totalLegions`
 */
fun cityMilitaryTotalLegions(): Int = cityData.military.totalLegions

/**
 * Возвращает всего солдат (`city_military_total_soldiers`).
 *
 * @return `cityData.military.totalSoldiers`
 */
fun cityMilitaryTotalSoldiers(): Int = cityData.military.totalSoldiers

/**
 * Возвращает легионов на службе империи (`city_military_empire_service_legions`).
 *
 * @return `cityData.military.empireServiceLegions`
 */
fun cityMilitaryEmpireServiceLegions(): Int = cityData.military.empireServiceLegions

/**
 * Обнуляет счётчик легионов на службе империи
 * (`city_military_clear_empire_service_legions`).
 */
fun cityMilitaryClearEmpireServiceLegions() {
    cityData.military.empireServiceLegions = 0
}

/**
 * Пересчитывает итоги по формациям (`city_military_update_totals`).
 *
 * Обнуляет три счётчика и проходит формации с индекса 1 (формат 0
 * пропускается — C-quirk: `for (i = 1; i < MAX_FORMATIONS; i++)`): при
 * `inUse && isLegion` — `totalLegions++`, `totalSoldiers += numFigures`;
 * дополнительно при `empireService && numFigures > 0` —
 * `empireServiceLegions++`.
 */
fun cityMilitaryUpdateTotals() {
    cityData.military.empireServiceLegions = 0
    cityData.military.totalSoldiers = 0
    cityData.military.totalLegions = 0
    for (i in 1 until MAX_FORMATIONS) {
        val m = formationGet(i)
        if (m.inUse != 0 && m.isLegion != 0) {
            cityData.military.totalLegions++
            cityData.military.totalSoldiers += m.numFigures
            if (m.empireService != 0 && m.numFigures > 0) {
                cityData.military.empireServiceLegions++
            }
        }
    }
}

/**
 * Проверяет, активна ли атака туземцев (`city_military_is_native_attack_active`).
 *
 * @return 1, если `nativeAttackDuration > 0`, иначе 0
 */
fun cityMilitaryIsNativeAttackActive(): Int {
    return if (cityData.military.nativeAttackDuration > 0) 1 else 0
}

/**
 * Начинает атаку туземцев длительностью 2 месяца
 * (`city_military_start_native_attack`).
 */
fun cityMilitaryStartNativeAttack() {
    cityData.military.nativeAttackDuration = 2
}

/**
 * Уменьшает длительность атаки туземцев на 1 под защитой от отрицательных
 * значений (`city_military_decrease_native_attack_duration`).
 */
fun cityMilitaryDecreaseNativeAttackDuration() {
    if (cityData.military.nativeAttackDuration != 0) {
        cityData.military.nativeAttackDuration--
    }
}

/**
 * Выбирает город дальней битвы — последний уязвимый римский город
 * (`city_military_determine_distant_battle_city`).
 *
 * Последствие заглушки [empireCityGetVulnerableRoman] (→ 0): город всегда 0.
 */
fun cityMilitaryDetermineDistantBattleCity() {
    cityData.distantBattle.city = empireCityGetVulnerableRoman()
}

/**
 * Возвращает город дальней битвы (`city_military_distant_battle_city`).
 *
 * @return `cityData.distantBattle.city`
 */
fun cityMilitaryDistantBattleCity(): Int = cityData.distantBattle.city

/**
 * Проверяет, что город дальней битвы римский
 * (`city_military_distant_battle_city_is_roman`).
 *
 * C-quirk: проверка идёт по полю `cityForeignMonthsLeft <= 0`, а не по полю
 * `city` — дословно.
 *
 * @return 1, если `cityForeignMonthsLeft <= 0`, иначе 0
 */
fun cityMilitaryDistantBattleCityIsRoman(): Int {
    return if (cityData.distantBattle.cityForeignMonthsLeft <= 0) 1 else 0
}

/**
 * Возвращает силу врага в дальней битве (`city_military_distant_battle_enemy_strength`).
 *
 * @return `cityData.distantBattle.enemyStrength`
 */
fun cityMilitaryDistantBattleEnemyStrength(): Int = cityData.distantBattle.enemyStrength

/**
 * Отправляет римское войско в дальнюю битву
 * (`city_military_dispatch_to_distant_battle`).
 *
 * @param romanStrength Сила римского войска
 */
fun cityMilitaryDispatchToDistantBattle(romanStrength: Int) {
    cityData.distantBattle.romanMonthsToTravelForth = scenarioDistantBattleRomanTravelMonths()
    cityData.distantBattle.romanStrength = romanStrength
}

/**
 * Проверяет, движется ли римское войско (в путь или обратно)
 * (`city_military_distant_battle_roman_army_is_traveling`).
 *
 * @return 1, если `romanMonthsToTravelForth > 0` или
 *   `romanMonthsToTravelBack > 0`, иначе 0
 */
fun cityMilitaryDistantBattleRomanArmyIsTraveling(): Int {
    return if (cityData.distantBattle.romanMonthsToTravelForth > 0 ||
        cityData.distantBattle.romanMonthsToTravelBack > 0
    ) 1 else 0
}

/**
 * Проверяет, движется ли римское войско в путь
 * (`city_military_distant_battle_roman_army_is_traveling_forth`).
 *
 * @return 1, если `romanMonthsToTravelForth > 0`, иначе 0
 */
fun cityMilitaryDistantBattleRomanArmyIsTravelingForth(): Int {
    return if (cityData.distantBattle.romanMonthsToTravelForth > 0) 1 else 0
}

/**
 * Проверяет, движется ли римское войско обратно
 * (`city_military_distant_battle_roman_army_is_traveling_back`).
 *
 * @return 1, если `romanMonthsToTravelBack > 0`, иначе 0
 */
fun cityMilitaryDistantBattleRomanArmyIsTravelingBack(): Int {
    return if (cityData.distantBattle.romanMonthsToTravelBack > 0) 1 else 0
}

/**
 * Возвращает месяцев в пути у врага (`city_military_distant_battle_enemy_months_traveled`).
 *
 * @return `cityData.distantBattle.enemyMonthsTraveled`
 */
fun cityMilitaryDistantBattleEnemyMonthsTraveled(): Int = cityData.distantBattle.enemyMonthsTraveled

/**
 * Возвращает месяцев в пути у римлян (`city_military_distant_battle_roman_months_traveled`).
 *
 * @return `cityData.distantBattle.romanMonthsTraveled`
 */
fun cityMilitaryDistantBattleRomanMonthsTraveled(): Int = cityData.distantBattle.romanMonthsTraveled

/**
 * Проверяет наличие дальней битвы (`city_military_has_distant_battle`).
 *
 * @return 1, если ненулевая любая из партий `monthsUntilBattle`,
 *   `romanMonthsToTravelBack`, `romanMonthsToTravelForth`,
 *   `cityForeignMonthsLeft`, иначе 0
 */
fun cityMilitaryHasDistantBattle(): Int {
    return if (cityData.distantBattle.monthsUntilBattle > 0 ||
        cityData.distantBattle.romanMonthsToTravelBack > 0 ||
        cityData.distantBattle.romanMonthsToTravelForth > 0 ||
        cityData.distantBattle.cityForeignMonthsLeft > 0
    ) 1 else 0
}

/**
 * Возвращает месяцев до битвы (`city_military_months_until_distant_battle`).
 *
 * @return `cityData.distantBattle.monthsUntilBattle`
 */
fun cityMilitaryMonthsUntilDistantBattle(): Int = cityData.distantBattle.monthsUntilBattle

/**
 * Инициализирует дальнюю битву (`city_military_init_distant_battle`).
 *
 * @param enemyStrength Сила врага
 */
fun cityMilitaryInitDistantBattle(enemyStrength: Int) {
    cityData.distantBattle.enemyMonthsTraveled = 1
    cityData.distantBattle.romanMonthsTraveled = 1
    cityData.distantBattle.monthsUntilBattle = 24
    cityData.distantBattle.enemyStrength = enemyStrength
    cityData.distantBattle.totalCount++
    cityData.distantBattle.romanMonthsToTravelBack = 0
    cityData.distantBattle.romanMonthsToTravelForth = 0
}

/**
 * Обновляет месяцы, пройденные армиями (`update_time_traveled`, static).
 *
 * Путь врага: при `monthsUntilBattle < enemyTravelMonths` —
 * `enemyMonthsTraveled = enemyTravelMonths - monthsUntilBattle + 1`, иначе 1.
 * Путь римлян под флагом отправки (`romanMonthsToTravelForth >= 1`): вычитание
 * 2, если остаток римлян больше остатка врага, иначе 1; кламп `>= 1`;
 * `romanMonthsTraveled` пересчитан как
 * `romanTravelMonths - romanMonthsToTravelForth + 1` с клампом в диапазон
 * `[1, romanTravelMonths]`.
 *
 * Последствие заглушки [scenarioDistantBattleEnemyTravelMonths] (→ 0):
 * `enemyMonthsTraveled = 1` (ветка `< enemyTravelMonths` недостижима).
 */
private fun updateTimeTraveled() {
    val romanTravelMonths = scenarioDistantBattleRomanTravelMonths()
    val enemyTravelMonths = scenarioDistantBattleEnemyTravelMonths()
    if (cityData.distantBattle.monthsUntilBattle < enemyTravelMonths) {
        cityData.distantBattle.enemyMonthsTraveled =
            enemyTravelMonths - cityData.distantBattle.monthsUntilBattle + 1
    } else {
        cityData.distantBattle.enemyMonthsTraveled = 1
    }
    if (cityData.distantBattle.romanMonthsToTravelForth >= 1) {
        if (romanTravelMonths - cityData.distantBattle.romanMonthsTraveled >
            enemyTravelMonths - cityData.distantBattle.enemyMonthsTraveled
        ) {
            cityData.distantBattle.romanMonthsToTravelForth -= 2
        } else {
            cityData.distantBattle.romanMonthsToTravelForth--
        }
        if (cityData.distantBattle.romanMonthsToTravelForth <= 1) {
            cityData.distantBattle.romanMonthsToTravelForth = 1
        }
        cityData.distantBattle.romanMonthsTraveled =
            romanTravelMonths - cityData.distantBattle.romanMonthsToTravelForth + 1
        if (cityData.distantBattle.romanMonthsTraveled < 1) {
            cityData.distantBattle.romanMonthsTraveled = 1
        }
        if (cityData.distantBattle.romanMonthsTraveled > romanTravelMonths) {
            cityData.distantBattle.romanMonthsTraveled = romanTravelMonths
        }
    }
}

/**
 * Помечает город дальней битвы уязвимым римским (`set_city_vulnerable`, static).
 *
 * Под защитой `city != 0` вызывает [empireCitySetVulnerable] (no-op —
 * заглушка до переноса `empire/city.c`).
 */
private fun setCityVulnerable() {
    if (cityData.distantBattle.city != 0) {
        empireCitySetVulnerable(cityData.distantBattle.city)
    }
}

/**
 * Помечает город дальней битвы чужим (`set_city_foreign`, static).
 *
 * C-quirk: защита `city != 0` охватывает только [empireCitySetForeign]
 * (no-op — заглушка до переноса `empire/city.c`);
 * `cityForeignMonthsLeft = 24` пишется **безусловно**.
 */
private fun setCityForeign() {
    if (cityData.distantBattle.city != 0) {
        empireCitySetForeign(cityData.distantBattle.city)
    }
    cityData.distantBattle.cityForeignMonthsLeft = 24
}

/**
 * Определяет исход битвы и начисляет потери (`player_has_won`, static).
 *
 * При `romanStrength < enemyStrength` — поражение с потерями 100%; иначе
 * [Calc.calcPercentage] от разницы сил и лестница `pctLoss` (`< 10` → 70,
 * `< 25` → 50, `< 50` → 25, `< 75` → 15, `< 100` → 10, `< 150` → 5, иначе 0).
 * C-quirk: [formationLegionsKillInDistantBattle] вызывается **всегда** внутри
 * `playerHasWon` — и при победе (потери по лестнице), и при поражении (100%) —
 * не выносится в [fightDistantBattle].
 *
 * Последствие заглушки [Calc.calcPercentage] (→ 0): при победе
 * `pctAdvantage = 0` → `pctLoss = 70` (ветка `< 10`).
 *
 * @return 1, если игрок победил, иначе 0
 */
private fun playerHasWon(): Int {
    var won: Int
    var pctLoss: Int
    if (cityData.distantBattle.romanStrength < cityData.distantBattle.enemyStrength) {
        won = 0
        pctLoss = 100
    } else {
        won = 1
        val pctAdvantage = Calc.calcPercentage(
            cityData.distantBattle.romanStrength - cityData.distantBattle.enemyStrength,
            cityData.distantBattle.romanStrength,
        )
        if (pctAdvantage < 10) {
            pctLoss = 70
        } else if (pctAdvantage < 25) {
            pctLoss = 50
        } else if (pctAdvantage < 50) {
            pctLoss = 25
        } else if (pctAdvantage < 75) {
            pctLoss = 15
        } else if (pctAdvantage < 100) {
            pctLoss = 10
        } else if (pctAdvantage < 150) {
            pctLoss = 5
        } else {
            pctLoss = 0
        }
    }
    formationLegionsKillInDistantBattle(pctLoss)
    return won
}

/**
 * Разыгрывает дальнюю битву (`fight_distant_battle`, static).
 *
 * 4 ветки: нет войск (`romanMonthsToTravelForth <= 0` →
 * `MESSAGE_DISTANT_BATTLE_LOST_NO_TROOPS`, favor −50); поздно (`> 2` →
 * `MESSAGE_DISTANT_BATTLE_LOST_TOO_LATE`, favor −25, возврат);
 * `!playerHasWon()` → `MESSAGE_DISTANT_BATTLE_LOST_TOO_WEAK`, favor −10,
 * `romanMonthsTraveled = 0` без возврата (все солдаты убиты); иначе победа →
 * `MESSAGE_DISTANT_BATTLE_WON`, favor +25, триумфальная арка,
 * `buildingMenuUpdate`, `wonCount++`, `cityForeignMonthsLeft = 0`, возврат.
 * В конце — общий сброс `monthsUntilBattle`/`enemyMonthsTraveled`/
 * `romanMonthsToTravelForth` в 0.
 */
private fun fightDistantBattle() {
    if (cityData.distantBattle.romanMonthsToTravelForth <= 0) {
        cityMessagePost(1, MESSAGE_DISTANT_BATTLE_LOST_NO_TROOPS, 0, 0)
        cityRatingsChangeFavor(-50)
        setCityForeign()
    } else if (cityData.distantBattle.romanMonthsToTravelForth > 2) {
        cityMessagePost(1, MESSAGE_DISTANT_BATTLE_LOST_TOO_LATE, 0, 0)
        cityRatingsChangeFavor(-25)
        setCityForeign()
        cityData.distantBattle.romanMonthsToTravelBack = cityData.distantBattle.romanMonthsTraveled
    } else if (playerHasWon() == 0) {
        cityMessagePost(1, MESSAGE_DISTANT_BATTLE_LOST_TOO_WEAK, 0, 0)
        cityRatingsChangeFavor(-10)
        setCityForeign()
        cityData.distantBattle.romanMonthsTraveled = 0
        // No return: all soldiers killed
    } else {
        cityMessagePost(1, MESSAGE_DISTANT_BATTLE_WON, 0, 0)
        cityRatingsChangeFavor(25)
        cityBuildingsEarnTriumphalArch()
        buildingMenuUpdate()
        cityData.distantBattle.wonCount++
        cityData.distantBattle.cityForeignMonthsLeft = 0
        cityData.distantBattle.romanMonthsToTravelBack = cityData.distantBattle.romanMonthsTraveled
    }
    cityData.distantBattle.monthsUntilBattle = 0
    cityData.distantBattle.enemyMonthsTraveled = 0
    cityData.distantBattle.romanMonthsToTravelForth = 0
}

/**
 * Обновляет последствия дальней битвы (`update_aftermath`, static).
 *
 * Обратный отсчёт `romanMonthsToTravelBack` с синхронизацией
 * `romanMonthsTraveled` на каждом шаге; при достижении 0 — сообщение
 * `MESSAGE_TROOPS_RETURN_FAILED` (при ненулевом `cityForeignMonthsLeft`) или
 * `MESSAGE_TROOPS_RETURN_VICTORIOUS` (иначе) с параметром
 * `cityData.map.exitPoint.gridOffset`, `romanMonthsTraveled = 0` и
 * [formationLegionsReturnFromDistantBattle] (no-op — заглушка). Иначе —
 * отсчёт `cityForeignMonthsLeft` с сообщением `MESSAGE_DISTANT_BATTLE_CITY_RETAKEN`
 * и [setCityVulnerable] при достижении 0.
 */
private fun updateAftermath() {
    if (cityData.distantBattle.romanMonthsToTravelBack > 0) {
        cityData.distantBattle.romanMonthsToTravelBack--
        cityData.distantBattle.romanMonthsTraveled = cityData.distantBattle.romanMonthsToTravelBack
        if (cityData.distantBattle.romanMonthsToTravelBack <= 0) {
            if (cityData.distantBattle.cityForeignMonthsLeft != 0) {
                // Soldiers return - not in time
                cityMessagePost(1, MESSAGE_TROOPS_RETURN_FAILED, 0, cityData.map.exitPoint.gridOffset)
            } else {
                // Victorious
                cityMessagePost(1, MESSAGE_TROOPS_RETURN_VICTORIOUS, 0, cityData.map.exitPoint.gridOffset)
            }
            cityData.distantBattle.romanMonthsTraveled = 0
            formationLegionsReturnFromDistantBattle()
        }
    } else if (cityData.distantBattle.cityForeignMonthsLeft > 0) {
        cityData.distantBattle.cityForeignMonthsLeft--
        if (cityData.distantBattle.cityForeignMonthsLeft <= 0) {
            cityMessagePost(1, MESSAGE_DISTANT_BATTLE_CITY_RETAKEN, 0, 0)
            setCityVulnerable()
        }
    }
}

/**
 * Обрабатывает месяц дальней битвы (`city_military_process_distant_battle`).
 *
 * C-quirk: преддекремент `--monthsUntilBattle` **до** проверки: результат
 * `> 0` → [updateTimeTraveled], иначе → [fightDistantBattle]; при входе
 * `<= 0` → [updateAftermath].
 */
fun cityMilitaryProcessDistantBattle() {
    if (cityData.distantBattle.monthsUntilBattle > 0) {
        cityData.distantBattle.monthsUntilBattle--
        if (cityData.distantBattle.monthsUntilBattle > 0) {
            updateTimeTraveled()
        } else {
            fightDistantBattle()
        }
    } else {
        updateAftermath()
    }
}