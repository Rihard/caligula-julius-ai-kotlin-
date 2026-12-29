package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.BuildingType
import com.bsl90.exp.julius.building.buildingBlessFarms
import com.bsl90.exp.julius.building.buildingCountTotal
import com.bsl90.exp.julius.building.buildingCurseFarms
import com.bsl90.exp.julius.building.buildingGranaryBless
import com.bsl90.exp.julius.building.buildingGranaryWarehouseCurse
import com.bsl90.exp.julius.core.calcBound
import com.bsl90.exp.julius.core.randomByte
import com.bsl90.exp.julius.figure.formationLegionCurse
import com.bsl90.exp.julius.figuretype.figureSinkAllShips
import com.bsl90.exp.julius.game.gameTimeDay
import com.bsl90.exp.julius.game.settingGodsEnabled
import com.bsl90.exp.julius.scenario.scenarioCampaignRank
import com.bsl90.exp.julius.scenario.scenarioInvasionStartFromMars
import com.bsl90.exp.julius.scenario.scenarioIsCustom
import com.bsl90.exp.julius.scenario.scenarioIsTutorial1

/**
 * Боги города — порт модуля `city/gods.c` (+ `city/gods.h`).
 *
 * Религиозный модуль города: сброс богов, благословения и порчи пяти богов
 * (Церера, Нептун, Меркурий, Марс, Венера), ежемесячное обновление настроений
 * с гневными ударами, благословениями, порчами и гневными сообщениями, расчёт
 * целевого настроения богов по покрытию религии, храмам и населению, поиск
 * наименьшего счастливого бога и геттеры состояния богов.
 *
 * Один C-модуль — один Kotlin-файл: весь модуль `city/gods.c` (404 строки:
 * 11 публичных функций и 4 static-хелпера) и `city/gods.h` (`MAX_GODS`,
 * объявления публичных функций) живут здесь, в C-порядке `gods.c`.
 */

/**
 * Максимальное число богов города (`MAX_GODS` из `city/gods.h:3`).
 */
const val MAX_GODS = 5

/**
 * Sentinel ничьих при поиске бога с наибольшим/наименьшим числом храмов
 * (`TIE` из `gods.c:21`): сбрасывается в [TIE], когда число храмов бога
 * совпадает с текущим максимумом/минимумом, и «отменяет» предыдущего лидера.
 */
private const val TIE = 10

/**
 * Сбрасывает настроение и флаги всех богов города (`city_gods_reset`).
 *
 * Точный перенос `gods.c:23–38`: у каждого из [MAX_GODS] богов
 * `city_data.religion.gods[i]` выставляется `target_happiness = 50`,
 * `happiness = 50`, обнуляются `wrath_bolts`, `blessing_done`,
 * `small_curse_done`, `unused1..3` и `months_since_festival`; затем
 * обнуляется `city_data.religion.angry_message_delay`. Вызывается из
 * `city_data_init` (`city/data.c:35`).
 */
fun cityGodsReset() {
    for (i in 0 until MAX_GODS) {
        val god = cityData.religion.gods[i]
        god.targetHappiness = 50
        god.happiness = 50
        god.wrathBolts = 0
        god.blessingDone = 0
        god.smallCurseDone = 0
        god.unused1 = 0
        god.unused2 = 0
        god.unused3 = 0
        god.monthsSinceFestival = 0
    }
    cityData.religion.angryMessageDelay = 0
}

/**
 * Сбрасывает флаг двойной торговли Нептуна (`city_gods_reset_neptune_blessing`).
 *
 * Точный перенос `gods.c:40–43`: `city_data.religion.neptune_double_trade_active = 0`.
 */
fun cityGodsResetNeptuneBlessing() {
    cityData.religion.neptuneDoubleTradeActive = 0
}

/**
 * Выполняет благословение бога (`perform_blessing`) — сообщение и эффект бога.
 *
 * Точный перенос `gods.c:45–69`: сообщение `MESSAGE_BLESSING_FROM_<бог>` и
 * эффект — благословение ферм (Церера), флаг двойной торговли (Нептун),
 * благословение амбаров (Меркурий), дух Марса силой 10 (Марс), +25 настроения
 * (Венера).
 *
 * @param god Бог
 */
private fun performBlessing(god: GodType) {
    when (god) {
        GodType.CERES -> {
            cityMessagePost(1, MESSAGE_BLESSING_FROM_CERES, 0, 0)
            buildingBlessFarms()
        }
        GodType.NEPTUNE -> {
            cityMessagePost(1, MESSAGE_BLESSING_FROM_NEPTUNE, 0, 0)
            cityData.religion.neptuneDoubleTradeActive = 1
        }
        GodType.MERCURY -> {
            cityMessagePost(1, MESSAGE_BLESSING_FROM_MERCURY, 0, 0)
            buildingGranaryBless()
        }
        GodType.MARS -> {
            cityMessagePost(1, MESSAGE_BLESSING_FROM_MARS, 0, 0)
            cityData.religion.marsSpiritPower = 10
        }
        GodType.VENUS -> {
            cityMessagePost(1, MESSAGE_BLESSING_FROM_VENUS, 0, 0)
            citySentimentChangeHappiness(25)
        }
    }
}

/**
 * Выполняет малую порчу бога (`perform_small_curse`) — сообщение и малая порча.
 *
 * Точный перенос `gods.c:71–102`: сообщение `MESSAGE_<бог>_IS_UPSET` и малая
 * порча — порча ферм (Церера), потопление кораблей (Нептун), порча складов
 * (Меркурий), вторжение с Марса или сообщение «нет военных» (Марс), потолок
 * настроения 50, −5 настроения и −10 здоровья (Венера).
 *
 * @param god Бог
 */
private fun performSmallCurse(god: GodType) {
    when (god) {
        GodType.CERES -> {
            cityMessagePost(1, MESSAGE_CERES_IS_UPSET, 0, 0)
            buildingCurseFarms(0)
        }
        GodType.NEPTUNE -> {
            cityMessagePost(1, MESSAGE_NEPTUNE_IS_UPSET, 0, 0)
            figureSinkAllShips()
            cityData.religion.neptuneSankShips = 1
        }
        GodType.MERCURY -> {
            cityMessagePost(1, MESSAGE_MERCURY_IS_UPSET, 0, 0)
            buildingGranaryWarehouseCurse(0)
        }
        GodType.MARS -> {
            if (scenarioInvasionStartFromMars() != 0) {
                cityMessagePost(1, MESSAGE_MARS_IS_UPSET, 0, 0)
            } else {
                cityMessagePost(1, MESSAGE_WRATH_OF_MARS_NO_MILITARY, 0, 0)
            }
        }
        GodType.VENUS -> {
            cityMessagePost(1, MESSAGE_VENUS_IS_UPSET, 0, 0)
            citySentimentSetMaxHappiness(50)
            citySentimentChangeHappiness(-5)
            cityHealthChange(-10)
            citySentimentUpdate()
        }
    }
}

/**
 * Выполняет большую порчу бога (`perform_large_curse`) — сообщение и большая
 * порча.
 *
 * Точный перенос `gods.c:104–150`: сообщение `MESSAGE_WRATH_OF_<бог>` и
 * большая порча — порча ферм (Церера), потопление кораблей + проблемы морской
 * торговли (Нептун), порча складов (Меркурий), порча легионной формации +
 * вторжение или сообщение «нет военных» (Марс), потолок настроения 40, −10
 * настроения и здоровье −50/−40/−20 по порогам `health.value` 80/60 + флаг
 * `venus_curse_active` (Венера).
 *
 * Единственная ветка с ранним `return 0` — Нептун без морских путей
 * (`gods.c:112–115`): сообщение `MESSAGE_WRATH_OF_NEPTUNE_NO_SEA_TRADE`,
 * корабли не тонут; иначе `return 1` в конце.
 *
 * @param god Бог
 * @return 0 — нептунская порча без морских путей (порча не наслана), иначе 1
 */
private fun performLargeCurse(god: GodType): Int {
    when (god) {
        GodType.CERES -> {
            cityMessagePost(1, MESSAGE_WRATH_OF_CERES, 0, 0)
            buildingCurseFarms(1)
        }
        GodType.NEPTUNE -> {
            if (cityData.trade.numSeaRoutes <= 0) {
                cityMessagePost(1, MESSAGE_WRATH_OF_NEPTUNE_NO_SEA_TRADE, 0, 0)
                return 0
            } else {
                cityMessagePost(1, MESSAGE_WRATH_OF_NEPTUNE, 0, 0)
                figureSinkAllShips()
                cityData.religion.neptuneSankShips = 1
                cityTradeStartSeaTradeProblems(80)
            }
        }
        GodType.MERCURY -> {
            cityMessagePost(1, MESSAGE_WRATH_OF_MERCURY, 0, 0)
            buildingGranaryWarehouseCurse(1)
        }
        GodType.MARS -> {
            if (formationLegionCurse() != 0) {
                cityMessagePost(1, MESSAGE_WRATH_OF_MARS, 0, 0)
                scenarioInvasionStartFromMars()
            } else {
                cityMessagePost(1, MESSAGE_WRATH_OF_MARS_NO_MILITARY, 0, 0)
            }
        }
        GodType.VENUS -> {
            cityMessagePost(1, MESSAGE_WRATH_OF_VENUS, 0, 0)
            citySentimentSetMaxHappiness(40)
            citySentimentChangeHappiness(-10)
            if (cityData.health.value >= 80) {
                cityHealthChange(-50)
            } else if (cityData.health.value >= 60) {
                cityHealthChange(-40)
            } else {
                cityHealthChange(-20)
            }
            cityData.religion.venusCurseActive = 1
            citySentimentUpdate()
        }
    }
    return 1
}

/**
 * Обновляет настроения богов (`update_god_moods`) — движение настроения к
 * целевому, накопление гневных ударов и месячная обработка blessing/curse.
 *
 * Точный перенос `gods.c:152–248`:
 * - `gods.c:154–172` — настроение каждого бога движется к целевому на ±1;
 *   в обучении (`scenario_is_tutorial_1`) пол настроения 50; при
 *   `happiness > 50` сброшен `small_curse_done`, при `happiness < 50` —
 *   `blessing_done`;
 * - `gods.c:174–191` — выбран бог `random_byte() & 7`: маска 7 даёт 0..7, а
 *   богов 5, поэтому `god_id` может быть `>= MAX_GODS` (не `mod MAX_GODS` —
 *   сохранено дословно); при `happiness >= 50` его `wrath_bolts` обнулён,
 *   иначе при `happiness < 40` увеличен на 1 (`happiness >= 20`), 2
 *   (`happiness >= 10`) или 5 (иначе), с зажимом сверху 50;
 * - `gods.c:192–207` — при `game_time_day() != 0` выход; иначе
 *   `months_since_festival++` у всех богов; при `god_id >= MAX_GODS` он
 *   заменяется на `city_gods_calculate_least_happy() - 1` (если функция
 *   вернула 1); при `!setting_gods_enabled()` — выход;
 * - `gods.c:208–230` — `else if`-цепочка blessing → small curse → large
 *   curse (один бог — одно событие в месяц): благословение при
 *   `happiness >= 100` и `!blessing_done`; малая порча при `wrath_bolts >= 20`,
 *   `!small_curse_done` и `months_since_festival > 3` (`happiness += 12`);
 *   большая порча при `wrath_bolts >= 50` и `months_since_festival > 3`
 *   (`happiness += 30`), при `scenario_campaign_rank() < 4 &&
 *   !scenario_is_custom()` сбрасывает `small_curse_done` и выходит **без**
 *   обнуления `wrath_bolts` («no large curses in early scenarios»);
 * - `gods.c:232–247` — гневные сообщения: при `angry_message_delay > 0` оно
 *   уменьшено на 1, иначе при минимальном настроении < 30 —
 *   `angry_message_delay = 20` и сообщение `MESSAGE_GODS_WRATHFUL` (минимум
 *   < 10) или `MESSAGE_GODS_UNHAPPY`.
 *
 * Расхождение с C: C-`int` `god_id` передаётся в `perform_blessing`/
 * `perform_small_curse`/`perform_large_curse` как `god_type` — здесь явная
 * конвертация [GodType.entries] по индексу (значения 0..4 совпадают).
 */
private fun updateGodMoods() {
    for (i in 0 until MAX_GODS) {
        val god = cityData.religion.gods[i]
        if (god.happiness < god.targetHappiness) {
            god.happiness += 1
        } else if (god.happiness > god.targetHappiness) {
            god.happiness -= 1
        }
        if (scenarioIsTutorial1() != 0) {
            if (god.happiness < 50) {
                god.happiness = 50
            }
        }
        if (god.happiness > 50) {
            god.smallCurseDone = 0
        }
        if (god.happiness < 50) {
            god.blessingDone = 0
        }
    }

    var godId = randomByte() and 7
    if (godId < MAX_GODS) {
        val god = cityData.religion.gods[godId]
        if (god.happiness >= 50) {
            god.wrathBolts = 0
        } else if (god.happiness < 40) {
            if (god.happiness >= 20) {
                god.wrathBolts += 1
            } else if (god.happiness >= 10) {
                god.wrathBolts += 2
            } else {
                god.wrathBolts += 5
            }
        }
        if (god.wrathBolts > 50) {
            god.wrathBolts = 50
        }
    }
    if (gameTimeDay() != 0) {
        return
    }

    // handle blessings, curses, etc every month
    for (i in 0 until MAX_GODS) {
        cityData.religion.gods[i].monthsSinceFestival += 1
    }
    if (godId >= MAX_GODS) {
        if (cityGodsCalculateLeastHappy() != 0) {
            godId = cityData.religion.leastHappyGod - 1
        }
    }
    if (settingGodsEnabled() == 0) {
        return
    }
    if (godId < MAX_GODS) {
        val god = cityData.religion.gods[godId]
        if (god.happiness >= 100 && god.blessingDone == 0) {
            god.blessingDone = 1
            performBlessing(GodType.entries[godId])
        } else if (god.wrathBolts >= 20 && god.smallCurseDone == 0 && god.monthsSinceFestival > 3) {
            god.smallCurseDone = 1
            god.wrathBolts = 0
            god.happiness += 12
            performSmallCurse(GodType.entries[godId])
        } else if (god.wrathBolts >= 50 && god.monthsSinceFestival > 3) {
            if (scenarioCampaignRank() < 4 && scenarioIsCustom() == 0) {
                // no large curses in early scenarios
                god.smallCurseDone = 0
                return
            }
            god.wrathBolts = 0
            god.happiness += 30
            if (performLargeCurse(GodType.entries[godId]) == 0) {
                return
            }
        }
    }

    var minHappiness = 100
    for (i in 0 until MAX_GODS) {
        if (cityData.religion.gods[i].happiness < minHappiness) {
            minHappiness = cityData.religion.gods[i].happiness
        }
    }
    if (cityData.religion.angryMessageDelay != 0) {
        cityData.religion.angryMessageDelay -= 1
    } else if (minHappiness < 30) {
        cityData.religion.angryMessageDelay = 20
        if (minHappiness < 10) {
            cityMessagePost(0, MESSAGE_GODS_WRATHFUL, 0, 0)
        } else {
            cityMessagePost(0, MESSAGE_GODS_UNHAPPY, 0, 0)
        }
    }
}

/**
 * Рассчитывает целевое настроение богов города (`city_gods_calculate_moods`).
 *
 * Точный перенос `gods.c:250–339`:
 * - `gods.c:253–255` — базовое настроение: покрытие религии
 *   `city_culture_coverage_religion(god)`;
 * - `gods.c:257–297` — подсчёт храмов (малый + большой) по богам; бог с
 *   наибольшим числом храмов — `max_god`, с наименьшим — `min_god`; ничьи
 *   фиксируются sentinel-ом [TIE] (`num_temples == max_temples` →
 *   `max_god = TIE`);
 * - `gods.c:299–305` — штраф за месяцы без фестиваля:
 *   `target_happiness += 12 - min(months_since_festival, 40)`;
 * - `gods.c:307–317` — бонус/штраф: бог с наибольшим числом храмов получает
 *   `target_happiness = 100` при значении >= 50, иначе `+= 50`; бог с
 *   наименьшим — `-= 25`. **Баг C** («BUG poor Venus never gets points
 *   here!», `gods.c:307`): проверка `max_god < 4` / `min_god < 4` исключает
 *   индекс 4 — Венера никогда не получает бонус/штраф; поведение сохранено;
 * - `gods.c:318–331` — нижний порог настроения по населению: 50/40/30/20/10/0
 *   при населении < 100/200/300/400/500/иначе;
 * - `gods.c:332–335` — зажим `calc_bound(target_happiness, min_happiness, 100)`;
 * - `gods.c:336–338` — при `update_moods != 0` вызывается [updateGodMoods].
 *
 * @param updateMoods Обновлять ли настроения богов (ненулевой → [updateGodMoods])
 */
fun cityGodsCalculateMoods(updateMoods: Int) {
    // base happiness: percentage of houses covered
    for (i in 0 until MAX_GODS) {
        cityData.religion.gods[i].targetHappiness = cityCultureCoverageReligion(GodType.entries[i])
    }

    var maxTemples = 0
    var maxGod = TIE
    var minTemples = 100000
    var minGod = TIE
    for (i in 0 until MAX_GODS) {
        var numTemples = 0
        when (i) {
            GodType.CERES.value -> {
                numTemples = buildingCountTotal(BuildingType.SMALL_TEMPLE_CERES) +
                    buildingCountTotal(BuildingType.LARGE_TEMPLE_CERES)
            }
            GodType.NEPTUNE.value -> {
                numTemples = buildingCountTotal(BuildingType.SMALL_TEMPLE_NEPTUNE) +
                    buildingCountTotal(BuildingType.LARGE_TEMPLE_NEPTUNE)
            }
            GodType.MERCURY.value -> {
                numTemples = buildingCountTotal(BuildingType.SMALL_TEMPLE_MERCURY) +
                    buildingCountTotal(BuildingType.LARGE_TEMPLE_MERCURY)
            }
            GodType.MARS.value -> {
                numTemples = buildingCountTotal(BuildingType.SMALL_TEMPLE_MARS) +
                    buildingCountTotal(BuildingType.LARGE_TEMPLE_MARS)
            }
            GodType.VENUS.value -> {
                numTemples = buildingCountTotal(BuildingType.SMALL_TEMPLE_VENUS) +
                    buildingCountTotal(BuildingType.LARGE_TEMPLE_VENUS)
            }
        }
        if (numTemples == maxTemples) {
            maxGod = TIE
        } else if (numTemples > maxTemples) {
            maxTemples = numTemples
            maxGod = i
        }
        if (numTemples == minTemples) {
            minGod = TIE
        } else if (numTemples < minTemples) {
            minTemples = numTemples
            minGod = i
        }
    }
    // happiness factor based on months since festival (max 40)
    for (i in 0 until MAX_GODS) {
        var festivalPenalty = cityData.religion.gods[i].monthsSinceFestival
        if (festivalPenalty > 40) {
            festivalPenalty = 40
        }
        cityData.religion.gods[i].targetHappiness += 12 - festivalPenalty
    }

    // BUG poor Venus never gets points here!
    if (maxGod < 4) {
        if (cityData.religion.gods[maxGod].targetHappiness >= 50) {
            cityData.religion.gods[maxGod].targetHappiness = 100
        } else {
            cityData.religion.gods[maxGod].targetHappiness += 50
        }
    }
    if (minGod < 4) {
        cityData.religion.gods[minGod].targetHappiness -= 25
    }
    var minHappiness: Int
    if (cityData.population.population < 100) {
        minHappiness = 50
    } else if (cityData.population.population < 200) {
        minHappiness = 40
    } else if (cityData.population.population < 300) {
        minHappiness = 30
    } else if (cityData.population.population < 400) {
        minHappiness = 20
    } else if (cityData.population.population < 500) {
        minHappiness = 10
    } else {
        minHappiness = 0
    }
    for (i in 0 until MAX_GODS) {
        cityData.religion.gods[i].targetHappiness =
            calcBound(cityData.religion.gods[i].targetHappiness, minHappiness, 100)
    }
    if (updateMoods != 0) {
        updateGodMoods()
    }
}

/**
 * Находит наименьшего счастливого бога (`city_gods_calculate_least_happy`).
 *
 * Точный перенос `gods.c:341–364`: двухступенчатый поиск. Сначала бог с
 * максимальным `wrath_bolts` (приоритет; `gods.c:343–354`) — результат
 * (1-based индекс) записывается в `city_data.religion.least_happy_god`,
 * возвращается 1. Иначе (все `wrath_bolts == 0`) — бог с минимальным
 * настроением < 40 (`gods.c:355–363`); возвращается `max_god > 0` (1 при
 * найденном боге, 0 иначе).
 *
 * @return 1, если найден наименьший счастливый бог (иначе 0)
 */
fun cityGodsCalculateLeastHappy(): Int {
    var maxGod = 0
    var maxWrath = 0
    for (i in 0 until MAX_GODS) {
        if (cityData.religion.gods[i].wrathBolts > maxWrath) {
            maxGod = i + 1
            maxWrath = cityData.religion.gods[i].wrathBolts
        }
    }
    if (maxGod > 0) {
        cityData.religion.leastHappyGod = maxGod
        return 1
    }
    var minHappiness = 40
    for (i in 0 until MAX_GODS) {
        if (cityData.religion.gods[i].happiness < minHappiness) {
            maxGod = i + 1
            minHappiness = cityData.religion.gods[i].happiness
        }
    }
    cityData.religion.leastHappyGod = maxGod
    return if (maxGod > 0) 1 else 0
}

/**
 * Возвращает настроение бога (`city_god_happiness`).
 *
 * @param godId Идентификатор бога (0..[MAX_GODS] − 1)
 * @return Текущее настроение бога
 */
fun cityGodHappiness(godId: Int): Int {
    return cityData.religion.gods[godId].happiness
}

/**
 * Возвращает счётчик гневных ударов бога (`city_god_wrath_bolts`).
 *
 * @param godId Идентификатор бога (0..[MAX_GODS] − 1)
 * @return Счётчик гневных ударов бога
 */
fun cityGodWrathBolts(godId: Int): Int {
    return cityData.religion.gods[godId].wrathBolts
}

/**
 * Возвращает число месяцев с фестиваля бога (`city_god_months_since_festival`).
 *
 * @param godId Идентификатор бога (0..[MAX_GODS] − 1)
 * @return Число месяцев с фестиваля бога
 */
fun cityGodMonthsSinceFestival(godId: Int): Int {
    return cityData.religion.gods[godId].monthsSinceFestival
}

/**
 * Возвращает наименьшего счастливого бога (`city_god_least_happy`).
 *
 * Точный перенос `gods.c:381–384`: `city_data.religion.least_happy_god - 1`
 * (1-based индекс из [cityGodsCalculateLeastHappy] переводится в 0-based).
 *
 * @return Индекс наименьшего счастливого бога или −1, если ни один бог не
 *   наименьший счастливый
 */
fun cityGodLeastHappy(): Int {
    return cityData.religion.leastHappyGod - 1
}

/**
 * Возвращает силу духа Марса (`city_god_spirit_of_mars_power`).
 *
 * Точный перенос `gods.c:386–389`: `city_data.religion.mars_spirit_power`.
 *
 * @return Сила духа Марса
 */
fun cityGodSpiritOfMarsPower(): Int {
    return cityData.religion.marsSpiritPower
}

/**
 * Отмечает использование духа Марса (`city_god_spirit_of_mars_mark_used`).
 *
 * Точный перенос `gods.c:391–394`: обнуляет `city_data.religion.mars_spirit_power`.
 */
fun cityGodSpiritOfMarsMarkUsed() {
    cityData.religion.marsSpiritPower = 0
}

/**
 * Создаёт обломки кораблекрушений Нептуна (`city_god_neptune_create_shipwreck_flotsam`).
 *
 * Точный перенос `gods.c:396–404`: одноразовый флаг — при
 * `city_data.religion.neptune_sank_ships != 0` обнуляет его и возвращает 1,
 * иначе 0 (повторный вызов без нового потопления — 0).
 *
 * @return 1, если Нептун потопил корабли (и флаг сброшен), иначе 0
 */
fun cityGodNeptuneCreateShipwreckFlotsam(): Int {
    if (cityData.religion.neptuneSankShips != 0) {
        cityData.religion.neptuneSankShips = 0
        return 1
    } else {
        return 0
    }
}