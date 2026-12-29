package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.core.calcBound
import com.bsl90.exp.julius.figure.formationCaesarPause
import com.bsl90.exp.julius.figure.formationCaesarRetreat
import com.bsl90.exp.julius.game.difficultyAdjustMoney
import com.bsl90.exp.julius.game.gameTimeDay
import com.bsl90.exp.julius.scenario.scenarioInvasionStartFromCaesar
import com.bsl90.exp.julius.scenario.scenarioIsCustom
import com.bsl90.exp.julius.scenario.scenarioPropertyPlayerRank
import com.bsl90.exp.julius.scenario.scenarioRescueLoan
import com.bsl90.exp.julius.scenario.scenarioStartingFavor
import com.bsl90.exp.julius.scenario.scenarioStartingPersonalSavings

/**
 * Император — порт модуля `city/emperor.c` (+ `city/emperor.h`).
 *
 * Подарки императора трёх размеров (стоимость от личных сбережений, штраф за
 * «передозировку» подарками), машина состояний долга города (спасательный
 * заём, состояния 0–4 по 12 месяцев), вторжение Цезаря (предупреждения, волны
 * 32/64/96/144 солдат, отступление), жалованье по рангу
 * ([SALARY_FOR_RANK]) и личные сбережения с пожертвованиями в казну.
 *
 * Функции — в C-порядке `emperor.c` (порядок `.h` не используется: в нём
 * `calculate_gift_costs` стоит перед `set_gift_size`, а в `.c` — наоборот);
 * static-хелперы [updateDebtState] и [processCaesarInvasion] стоят между
 * публичными функциями, как в C (`emperor.c:33,88`).
 */

/**
 * Размер подарка — малый (`GIFT_MODEST` из анонимного enum
 * `city/emperor.h:4–8`).
 *
 * Используется как индекс `cityData.emperor.gifts[GIFT_MODEST]`
 * (`city/data.c:31,409,412`).
 */
const val GIFT_MODEST = 0

/**
 * Размер подарка — щедрый (`GIFT_GENEROUS` из анонимного enum
 * `city/emperor.h:4–8`).
 *
 * Используется как индекс `cityData.emperor.gifts[GIFT_GENEROUS]`
 * (`city/data.c:32,410,413`).
 */
const val GIFT_GENEROUS = 1

/**
 * Размер подарка — роскошный (`GIFT_LAVISH` из анонимного enum
 * `city/emperor.h:4–8`).
 *
 * Используется как индекс `cityData.emperor.gifts[GIFT_LAVISH]`
 * (`city/data.c:33,411,414`).
 */
const val GIFT_LAVISH = 2

/**
 * Жалованье по рангу (`SALARY_FOR_RANK` из `city/emperor.c:14`) — порт
 * C-массива `const int SALARY_FOR_RANK[11] = {0, 2, 5, 8, 12, 20, 30, 40, 60,
 * 80, 100}`.
 *
 * В C объявление не `static` (внешнее linkage) → public top-level, хотя
 * используется только внутри модуля. `const val` для массива не бывает
 * (только примитивы) — `val` на `IntArray`; имя сохранено в C-написании.
 */
val SALARY_FOR_RANK = intArrayOf(0, 2, 5, 8, 12, 20, 30, 40, 60, 80, 100)

/**
 * Подарок императора — порт typedef-структуры `emperor_gift` из
 * `city/emperor.h:10–13`.
 *
 * В C это пара полей `{int id; int cost;}`, описывающая один подарок
 * (малый/щедрый/роскошный — [GIFT_MODEST]/[GIFT_GENEROUS]/[GIFT_LAVISH]).
 *
 * Ловушка `copy()`: элементы живут в массиве `cityData.emperor.gifts` и
 * мутируются на месте ([cityEmperorGetGift] возвращает сам элемент, а не
 * копию); копия класса отвязывается от ячеек массива (правило
 * type-mapping.md).
 *
 * @property id C `int id` — идентификатор подарка
 * @property cost C `int cost` — стоимость подарка
 */
data class EmperorGift(
    /** C `int id` — идентификатор подарка. */
    var id: Int = 0,

    /** C `int cost` — стоимость подарка. */
    var cost: Int = 0,
)

/**
 * Сценарная инициализация императора (`city_emperor_init_scenario`).
 *
 * Ставит милость и личные сбережения из сценария, ранг игрока и жалованье;
 * в ветке кастомного сценария ([scenarioIsCustom]) сбережения обнуляются, а
 * ранг игрока и жалованья берутся из сценария (параметр [rank] не
 * используется; C не кэширует вызовы — `scenario_property_player_rank()`
 * вызывается дважды, перенесено дословно). Ранг жалованья ограничен сверху
 * 10 (`emperor.c:27–29`).
 *
 * @param rank Ранг игрока (жалованье — не выше 10)
 */
fun cityEmperorInitScenario(rank: Int) {
    cityData.ratings.favor = scenarioStartingFavor()
    cityData.emperor.personalSavings = scenarioStartingPersonalSavings()
    cityData.emperor.playerRank = rank
    var salaryRank = rank
    if (scenarioIsCustom() != 0) {
        cityData.emperor.personalSavings = 0
        cityData.emperor.playerRank = scenarioPropertyPlayerRank()
        salaryRank = scenarioPropertyPlayerRank()
    }
    if (salaryRank > 10) {
        salaryRank = 10
    }
    cityEmperorSetSalaryRank(salaryRank)
}

/**
 * Обновляет состояние долга города (`update_debt_state`, static).
 *
 * При `treasury >= 0` — счётчик `months_in_debt = -1` и выход (ранний
 * return, как в C). Иначе машина состояний долга: 0 — спасательный заём
 * ([cityFinanceProcessDonation] + [cityFinanceCalculateTotals], сообщение
 * [MESSAGE_CITY_IN_DEBT], штраф процветания); 1 — повторный долг
 * ([MESSAGE_CITY_IN_DEBT_AGAIN], милость −5); 2 — счётчик месяцев, при
 * 12+ — состояние 3 ([MESSAGE_CITY_STILL_IN_DEBT], милость −10, если армия
 * Цезаря не на имперских землях); 3 — счётчик месяцев, при 12+ — состояние 4
 * (потолок милости 10, если армия Цезаря не на имперских землях).
 *
 * Инкремент `months_in_debt` — под условием `game_time_day() == 0`, как в C
 * (при существующей заглушке [gameTimeDay] условие всегда истино — апдейт
 * вызывается раз в месяц, поведение совпадает).
 */
private fun updateDebtState() {
    if (cityData.finance.treasury >= 0) {
        cityData.emperor.monthsInDebt = -1
        return
    }
    if (cityData.emperor.debtState == 0) {
        // Спасательный заём
        val rescueLoan = difficultyAdjustMoney(scenarioRescueLoan())
        cityFinanceProcessDonation(rescueLoan)
        cityFinanceCalculateTotals()

        cityData.emperor.debtState = 1
        cityData.emperor.monthsInDebt = 0
        cityMessagePost(1, MESSAGE_CITY_IN_DEBT, 0, 0)
        cityRatingsReduceProsperityAfterBailout()
    } else if (cityData.emperor.debtState == 1) {
        cityData.emperor.debtState = 2
        cityData.emperor.monthsInDebt = 0
        cityMessagePost(1, MESSAGE_CITY_IN_DEBT_AGAIN, 0, 0)
        cityRatingsChangeFavor(-5)
    } else if (cityData.emperor.debtState == 2) {
        if (cityData.emperor.monthsInDebt == -1) {
            cityMessagePost(1, MESSAGE_CITY_IN_DEBT_AGAIN, 0, 0)
            cityData.emperor.monthsInDebt = 0
        }
        if (gameTimeDay() == 0) {
            cityData.emperor.monthsInDebt++
        }
        if (cityData.emperor.monthsInDebt >= 12) {
            cityData.emperor.debtState = 3
            cityData.emperor.monthsInDebt = 0
            if (cityData.figure.imperialSoldiers == 0) {
                cityMessagePost(1, MESSAGE_CITY_STILL_IN_DEBT, 0, 0)
                cityRatingsChangeFavor(-10)
            }
        }
    } else if (cityData.emperor.debtState == 3) {
        if (cityData.emperor.monthsInDebt == -1) {
            cityMessagePost(1, MESSAGE_CITY_STILL_IN_DEBT, 0, 0)
            cityData.emperor.monthsInDebt = 0
        }
        if (gameTimeDay() == 0) {
            cityData.emperor.monthsInDebt++
        }
        if (cityData.emperor.monthsInDebt >= 12) {
            cityData.emperor.debtState = 4
            cityData.emperor.monthsInDebt = 0
            if (cityData.figure.imperialSoldiers == 0) {
                cityRatingsLimitFavor(10)
            }
        }
    }
}

/**
 * Обрабатывает вторжение Цезаря (`process_caesar_invasion`, static).
 *
 * Четыре ветви:
 * - вторжение идёт (`imperial_soldiers != 0`) — декремент
 *   `duration_day_countdown`; при милости ≥ 35 и остатке < 176 — пауза
 *   ([formationCaesarPause]), иначе при милости ≥ 22 — отступление
 *   ([formationCaesarRetreat] + сообщение [MESSAGE_CAESAR_ARMY_RETREAT] один
 *   раз) либо, при нулевом отсчёте, сообщение [MESSAGE_CAESAR_ARMY_CONTINUE]
 *   (год прошёл, осада продолжается);
 * - армия разгромлена (`soldiers_killed >= size`, стража от `size == 0`:
 *   `0 >= 0` — истина, поэтому `soldiersKilled != 0 &&` — `emperor.c:107–108`)
 *   — сброс `size`/`soldiers_killed`, при милости < 35 — милость +10 и
 *   сообщение [MESSAGE_CAESAR_RESPECT_1]/`_2`/`_3` по числу волн;
 * - предупреждение — `days_until_invasion <= 0` при милости ≤ 10: счётчик
 *   предупреждений, отсчёт 192 дней, сообщение [MESSAGE_CAESAR_WRATH] при
 *   первых двух предупреждениях;
 * - запуск — декремент `days_until_invasion`; при достижении 0 размер волны
 *   по `count` (0 → 32, 1 → 64, 2 → 96, иначе 144) и
 *   [scenarioInvasionStartFromCaesar]; при успехе — `count++`, отсчёт 192,
 *   сброс флага отступления, `size` и `soldiers_killed = 0`.
 */
private fun processCaesarInvasion() {
    if (cityData.figure.imperialSoldiers != 0) {
        // Вторжение Цезаря идёт
        cityData.emperor.invasion.durationDayCountdown--
        if (cityData.ratings.favor >= 35 && cityData.emperor.invasion.durationDayCountdown < 176) {
            formationCaesarPause()
        } else if (cityData.ratings.favor >= 22) {
            if (cityData.emperor.invasion.durationDayCountdown > 0) {
                formationCaesarRetreat()
                if (cityData.emperor.invasion.retreatMessageShown == 0) {
                    cityData.emperor.invasion.retreatMessageShown = 1
                    cityMessagePost(1, MESSAGE_CAESAR_ARMY_RETREAT, 0, 0)
                }
            } else if (cityData.emperor.invasion.durationDayCountdown == 0) {
                // Год прошёл (11 месяцев), осада продолжается
                cityMessagePost(1, MESSAGE_CAESAR_ARMY_CONTINUE, 0, 0)
            }
        }
    } else if (cityData.emperor.invasion.soldiersKilled != 0 &&
        cityData.emperor.invasion.soldiersKilled >= cityData.emperor.invasion.size
    ) {
        // Игрок разгромил армию Цезаря
        cityData.emperor.invasion.size = 0
        cityData.emperor.invasion.soldiersKilled = 0
        if (cityData.ratings.favor < 35) {
            cityRatingsChangeFavor(10)
            if (cityData.emperor.invasion.count < 2) {
                cityMessagePost(1, MESSAGE_CAESAR_RESPECT_1, 0, 0)
            } else if (cityData.emperor.invasion.count < 3) {
                cityMessagePost(1, MESSAGE_CAESAR_RESPECT_2, 0, 0)
            } else {
                cityMessagePost(1, MESSAGE_CAESAR_RESPECT_3, 0, 0)
            }
        }
    } else if (cityData.emperor.invasion.daysUntilInvasion <= 0) {
        if (cityData.ratings.favor <= 10) {
            // Предупредить игрока: Цезарь в гневе и вторгнется через год
            cityData.emperor.invasion.warningsGiven++
            cityData.emperor.invasion.daysUntilInvasion = 192
            if (cityData.emperor.invasion.warningsGiven <= 1) {
                cityMessagePost(1, MESSAGE_CAESAR_WRATH, 0, 0)
            }
        }
    } else {
        cityData.emperor.invasion.daysUntilInvasion--
        if (cityData.emperor.invasion.daysUntilInvasion == 0) {
            // Вторжение!
            val size: Int
            if (cityData.emperor.invasion.count == 0) {
                size = 32
            } else if (cityData.emperor.invasion.count == 1) {
                size = 64
            } else if (cityData.emperor.invasion.count == 2) {
                size = 96
            } else {
                size = 144
            }
            if (scenarioInvasionStartFromCaesar(size) != 0) {
                cityData.emperor.invasion.count++
                cityData.emperor.invasion.durationDayCountdown = 192
                cityData.emperor.invasion.retreatMessageShown = 0
                cityData.emperor.invasion.size = size
                cityData.emperor.invasion.soldiersKilled = 0
            }
        }
    }
}

/**
 * Месячный апдейт императора (`city_emperor_update`).
 *
 * Последовательный вызов [updateDebtState], затем [processCaesarInvasion]
 * (C-порядок `emperor.c:158–159`).
 */
fun cityEmperorUpdate() {
    updateDebtState()
    processCaesarInvasion()
}

/**
 * Инициализирует выбранный подарок (`city_emperor_init_selected_gift`).
 *
 * Понижает выбранный размер, если подарок этого размера не по карману:
 * [GIFT_LAVISH] → [GIFT_GENEROUS] → [GIFT_MODEST] (две последовательные
 * проверки, `emperor.c:164–169`).
 */
fun cityEmperorInitSelectedGift() {
    if (cityData.emperor.selectedGiftSize == GIFT_LAVISH && cityEmperorCanSendGift(GIFT_LAVISH) == 0) {
        cityData.emperor.selectedGiftSize = GIFT_GENEROUS
    }
    if (cityData.emperor.selectedGiftSize == GIFT_GENEROUS && cityEmperorCanSendGift(GIFT_GENEROUS) == 0) {
        cityData.emperor.selectedGiftSize = GIFT_MODEST
    }
}

/**
 * Выбирает размер подарка (`city_emperor_set_gift_size`).
 *
 * @param size Размер подарка ([GIFT_MODEST]..[GIFT_LAVISH])
 * @return 1, если подарок по карману (выбор установлен), иначе 0
 */
fun cityEmperorSetGiftSize(size: Int): Int {
    if (cityData.emperor.gifts[size].cost <= cityData.emperor.personalSavings) {
        cityData.emperor.selectedGiftSize = size
        return 1
    } else {
        return 0
    }
}

/**
 * Возвращает размер выбранного подарка (`city_emperor_selected_gift_size`).
 *
 * @return Размер выбранного подарка
 */
fun cityEmperorSelectedGiftSize(): Int = cityData.emperor.selectedGiftSize

/**
 * Возвращает подарок заданного размера (`city_emperor_get_gift`).
 *
 * C-сигнатура `const emperor_gift *city_emperor_get_gift(int size)`
 * возвращает указатель на элемент `city_data.emperor.gifts[size]`
 * (`emperor.c:187–190`) — переносится как сам элемент массива, не копия:
 * C-потребители (`window/gift_to_emperor.c`) мутируют подарок на месте.
 * Проверки границ нет (в C её нет) — вне диапазона Kotlin выбросит
 * исключение.
 *
 * @param size Размер подарка ([GIFT_MODEST]..[GIFT_LAVISH])
 * @return Сам элемент `gifts[size]` (мутируется на месте)
 */
fun cityEmperorGetGift(size: Int): EmperorGift = cityData.emperor.gifts[size]

/**
 * Проверяет, по карману ли подарок заданного размера
 * (`city_emperor_can_send_gift`).
 *
 * @param size Размер подарка ([GIFT_MODEST]..[GIFT_LAVISH])
 * @return 1, если стоимость подарка не превышает личные сбережения
 */
fun cityEmperorCanSendGift(size: Int): Int {
    return if (cityData.emperor.gifts[size].cost <= cityData.emperor.personalSavings) 1 else 0
}

/**
 * Вычисляет стоимость подарков от личных сбережений
 * (`city_emperor_calculate_gift_costs`).
 *
 * Целочисленное деление — как в C (`/` у `Int`, `emperor.c:200–202`):
 * [GIFT_MODEST] = `savings / 8 + 20`, [GIFT_GENEROUS] = `savings / 4 + 50`,
 * [GIFT_LAVISH] = `savings / 2 + 100`.
 */
fun cityEmperorCalculateGiftCosts() {
    val savings = cityData.emperor.personalSavings
    cityData.emperor.gifts[GIFT_MODEST].cost = savings / 8 + 20
    cityData.emperor.gifts[GIFT_GENEROUS].cost = savings / 4 + 50
    cityData.emperor.gifts[GIFT_LAVISH].cost = savings / 2 + 100
}

/**
 * Отправляет выбранный подарок императору (`city_emperor_send_gift`).
 *
 * Выходит без побочных эффектов при невалидном размере
 * (< [GIFT_MODEST] или > [GIFT_LAVISH]) или когда подарок не по карману.
 * Иначе начисляет милость по ступени штрафа за «передозировку»
 * (`gift_overdose_penalty` 0–3; при ≥ 4 — без бонуса): ступень 0 — +3/+5/+10,
 * ступень 1 — +1/+3/+5, ступень 2 — 0/+1/+3, ступень 3 — 0/0/+1 по размерам
 * [GIFT_MODEST]/[GIFT_GENEROUS]/[GIFT_LAVISH]; ступени 1–3 повышают штраф на
 * 1. Затем обнуляет `months_since_gift`, вращает тип подарка (`id++` с
 * обнулением при достижении 4) и вычитает стоимость из сбережений.
 */
fun cityEmperorSendGift() {
    val size = cityData.emperor.selectedGiftSize
    if (size < GIFT_MODEST || size > GIFT_LAVISH) {
        return
    }
    val cost = cityData.emperor.gifts[size].cost

    if (cost > cityData.emperor.personalSavings) {
        return
    }

    if (cityData.emperor.giftOverdosePenalty <= 0) {
        cityData.emperor.giftOverdosePenalty = 1
        if (size == GIFT_MODEST) {
            cityRatingsChangeFavor(3)
        } else if (size == GIFT_GENEROUS) {
            cityRatingsChangeFavor(5)
        } else if (size == GIFT_LAVISH) {
            cityRatingsChangeFavor(10)
        }
    } else if (cityData.emperor.giftOverdosePenalty == 1) {
        cityData.emperor.giftOverdosePenalty = 2
        if (size == GIFT_MODEST) {
            cityRatingsChangeFavor(1)
        } else if (size == GIFT_GENEROUS) {
            cityRatingsChangeFavor(3)
        } else if (size == GIFT_LAVISH) {
            cityRatingsChangeFavor(5)
        }
    } else if (cityData.emperor.giftOverdosePenalty == 2) {
        cityData.emperor.giftOverdosePenalty = 3
        if (size == GIFT_MODEST) {
            cityRatingsChangeFavor(0)
        } else if (size == GIFT_GENEROUS) {
            cityRatingsChangeFavor(1)
        } else if (size == GIFT_LAVISH) {
            cityRatingsChangeFavor(3)
        }
    } else if (cityData.emperor.giftOverdosePenalty == 3) {
        cityData.emperor.giftOverdosePenalty = 4
        if (size == GIFT_MODEST) {
            cityRatingsChangeFavor(0)
        } else if (size == GIFT_GENEROUS) {
            cityRatingsChangeFavor(0)
        } else if (size == GIFT_LAVISH) {
            cityRatingsChangeFavor(1)
        }
    }

    cityData.emperor.monthsSinceGift = 0
    // Вращение типа подарка
    cityData.emperor.gifts[size].id++
    if (cityData.emperor.gifts[size].id >= 4) {
        cityData.emperor.gifts[size].id = 0
    }

    cityData.emperor.personalSavings -= cost
}

/**
 * Возвращает месяцев с последнего подарка (`city_emperor_months_since_gift`).
 *
 * @return Число месяцев с последнего подарка
 */
fun cityEmperorMonthsSinceGift(): Int = cityData.emperor.monthsSinceGift

/**
 * Возвращает жалованье по рангу (`city_emperor_salary_for_rank`).
 *
 * Элемент массива [SALARY_FOR_RANK] по рангу, без проверки границ (C-индексация
 * массива, `emperor.c:270–273`) — вне диапазона Kotlin выбросит исключение.
 *
 * @param rank Ранг (0..10)
 * @return Сумма жалованья по рангу
 */
fun cityEmperorSalaryForRank(rank: Int): Int = SALARY_FOR_RANK[rank]

/**
 * Устанавливает ранг жалованья (`city_emperor_set_salary_rank`).
 *
 * @param rank Ранг жалованья
 */
fun cityEmperorSetSalaryRank(rank: Int) {
    cityData.emperor.salaryRank = rank
    cityData.emperor.salaryAmount = SALARY_FOR_RANK[rank]
}

/**
 * Возвращает ранг жалованья (`city_emperor_salary_rank`).
 *
 * @return Ранг жалованья
 */
fun cityEmperorSalaryRank(): Int = cityData.emperor.salaryRank

/**
 * Возвращает сумму жалованья (`city_emperor_salary_amount`).
 *
 * @return Сумма жалованья
 */
fun cityEmperorSalaryAmount(): Int = cityData.emperor.salaryAmount

/**
 * Возвращает личные сбережения (`city_emperor_personal_savings`).
 *
 * @return Личные сбережения
 */
fun cityEmperorPersonalSavings(): Int = cityData.emperor.personalSavings

/**
 * Возвращает ранг игрока (`city_emperor_rank`).
 *
 * @return Ранг игрока
 */
fun cityEmperorRank(): Int = cityData.emperor.playerRank

/**
 * Инициализирует сумму пожертвования (`city_emperor_init_donation_amount`).
 *
 * Обрезает `donate_amount` до личных сбережений, если тот больше
 * (`emperor.c:301–306`).
 */
fun cityEmperorInitDonationAmount() {
    if (cityData.emperor.donateAmount > cityData.emperor.personalSavings) {
        cityData.emperor.donateAmount = cityData.emperor.personalSavings
    }
}

/**
 * Устанавливает сумму пожертвования (`city_emperor_set_donation_amount`).
 *
 * @param amount Сумма пожертвования (зажимается в `[0, personalSavings]`
 *   через [calcBound])
 */
fun cityEmperorSetDonationAmount(amount: Int) {
    cityData.emperor.donateAmount = calcBound(amount, 0, cityData.emperor.personalSavings)
}

/**
 * Изменяет сумму пожертвования на величину (`city_emperor_change_donation_amount`).
 *
 * @param change Изменение суммы (результат зажимается в `[0, personalSavings]`
 *   через [cityEmperorSetDonationAmount])
 */
fun cityEmperorChangeDonationAmount(change: Int) {
    cityEmperorSetDonationAmount(cityData.emperor.donateAmount + change)
}

/**
 * Жертвует личные сбережения городу (`city_emperor_donate_savings_to_city`).
 *
 * Порядок — как в C (`emperor.c:318–323`): [cityFinanceProcessDonation],
 * вычитание из сбережений, [cityFinanceCalculateTotals].
 */
fun cityEmperorDonateSavingsToCity() {
    cityFinanceProcessDonation(cityData.emperor.donateAmount)
    cityData.emperor.personalSavings -= cityData.emperor.donateAmount
    cityFinanceCalculateTotals()
}

/**
 * Возвращает сумму пожертвования (`city_emperor_donate_amount`).
 *
 * @return Сумма пожертвования
 */
fun cityEmperorDonateAmount(): Int = cityData.emperor.donateAmount

/**
 * Отмечает убитого солдата (`city_emperor_mark_soldier_killed`).
 *
 * Увеличивает `invasion.soldiers_killed` на 1 (`emperor.c:330–333`) —
 * счётчик для проверки разгрома армии Цезаря в [processCaesarInvasion].
 */
fun cityEmperorMarkSoldierKilled() {
    cityData.emperor.invasion.soldiersKilled++
}