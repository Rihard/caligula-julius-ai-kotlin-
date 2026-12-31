package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.BuildingState
import com.bsl90.exp.julius.building.MAX_BUILDINGS
import com.bsl90.exp.julius.building.ModelRegistry
import com.bsl90.exp.julius.building.buildingGet
import com.bsl90.exp.julius.core.Calc
import com.bsl90.exp.julius.core.CONFIG_GP_FIX_IMMIGRATION_BUG
import com.bsl90.exp.julius.core.calcBound
import com.bsl90.exp.julius.core.configGet
import com.bsl90.exp.julius.game.difficultySentiment

/**
 * Настроение города — порт `city/sentiment.c` (+ `city/sentiment.h`).
 *
 * Модуль владеет состоянием настроения в подструктуре `city_data.sentiment`
 * ([CityDataSentiment]): значение, предыдущее значение, задержка сообщения,
 * флаг чередования палаток, безработица, ставки, причина низкого настроения,
 * протестующие, преступники. Три группы функций: (1) геттеры/сеттеры состояния
 * настроения; (2) изменение и потолок настроения домов ([citySentimentChangeHappiness],
 * [citySentimentSetMaxHappiness] — фестивали и порча Венеры); (3) суточный
 * пересчёт ([citySentimentUpdate] — вклады налогов, жалованья, занятости, еды
 * и палаток по каждому дому, среднее настроение города, сообщение о низком
 * настроении, определение [LowMoodCause]).
 *
 * C-`#include "game/tutorial.h"` неиспользуемый (вызовов tutorial в модуле
 * нет) — не перенесён.
 *
 * Последствия заглушек зависимостей:
 * - [difficultySentiment] → 50: базовое настроение всех домов 50 (пустые дома
 *   — `10 + 50`, малый город — 50); ветка `defaultSentiment < 50` (фикс
 *   иммиграции) недостижима — до переноса `game/difficulty.c`;
 * - [configGet] → 0: ветка фикса иммиграции
 *   [CONFIG_GP_FIX_IMMIGRATION_BUG] недостижима — до переноса `core/config.c`;
 * - [calcBound] — тождество: ограничение настроения 0..100 не действует;
 * - [Calc.calcPercentage] → 0: `pctTents` всегда 0 → штраф палаток всегда
 *   худшая ветка порога каждой из трёх веток класса жилья.
 */

/**
 * Вклад настроения дома по проценту налога (`SENTIMENT_PER_TAX_RATE`) — порт
 * static-таблицы `sentiment.c:14–18`: индекс — процент налога
 * (`city_data.finance.tax_percentage`, 0..25), значение — вклад в настроение
 * дома (от +3 при 0% до −6 при 25% и выше). Выход за границу не проверяется —
 * как в C.
 */
private val SENTIMENT_PER_TAX_RATE = intArrayOf(
    3, 2, 2, 2, 1, 1, 1, 0, 0, -1,
    -2, -2, -3, -3, -3, -5, -5, -5, -5, -6,
    -6, -6, -6, -6, -6, -6
)

/**
 * Возвращает настроение города (`city_sentiment`).
 *
 * @return Значение настроения (`city_data.sentiment.value`)
 */
fun citySentiment(): Int = cityData.sentiment.value

/**
 * Возвращает причину низкого настроения города (`city_sentiment_low_mood_cause`).
 *
 * @return Причина низкого настроения (`city_data.sentiment.low_mood_cause`,
 *   значение enum [LowMoodCause]; устанавливается в [citySentimentUpdate])
 */
fun citySentimentLowMoodCause(): Int = cityData.sentiment.lowMoodCause

/**
 * Изменяет настроение всех жилых домов города на величину
 * (`city_sentiment_change_happiness`).
 *
 * Обход зданий `1..MAX_BUILDINGS − 1`; у жилых в состоянии `IN_USE`
 * (`houseSize != 0`) настроение пересчитывается с ограничением
 * `calcBound(houseHappiness + amount, 0, 100)`. Вызывается из `throwParty`
 * (`city/festival.c` — эффекты проведения фестиваля) и `performSmallCurse`/
 * `performLargeCurse` (`city/gods.c` — порча Венеры).
 *
 * @param amount Изменение настроения домов (положительное или отрицательное)
 */
fun citySentimentChangeHappiness(amount: Int) {
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.IN_USE.value && b.houseSize != 0) {
            b.sentimentHouseHappiness = calcBound(b.sentimentHouseHappiness + amount, 0, 100)
        }
    }
}

/**
 * Устанавливает потолок настроения всех жилых домов города
 * (`city_sentiment_set_max_happiness`).
 *
 * Обход зданий `1..MAX_BUILDINGS − 1`; у жилых в состоянии `IN_USE`
 * (`houseSize != 0`) — зажим сверху: если `houseHappiness > max`, оно
 * становится равным `max`, затем `calcBound(houseHappiness, 0, 100)`.
 * Вызывается из `performSmallCurse`/`performLargeCurse` (`city/gods.c` —
 * малая порча Венеры ставит потолок 50, большая — 40).
 *
 * @param max Новый потолок настроения домов
 */
fun citySentimentSetMaxHappiness(max: Int) {
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.IN_USE.value && b.houseSize != 0) {
            if (b.sentimentHouseHappiness > max) {
                b.sentimentHouseHappiness = max
            }
            b.sentimentHouseHappiness = calcBound(b.sentimentHouseHappiness, 0, 100)
        }
    }
}

/**
 * Сбрасывает счётчики протестующих и преступников
 * (`city_sentiment_reset_protesters_criminals`).
 *
 * Вызывается из [com.bsl90.exp.julius.building.buildingMaintenanceCheckFireCollapse]
 * перед суточной проверой пожара/обрушения.
 */
fun citySentimentResetProtestersCriminals() {
    cityData.sentiment.protesters = 0
    cityData.sentiment.criminals = 0
}

/**
 * Добавляет одного протестующего (`city_sentiment_add_protester`).
 *
 * Инкремент `city_data.sentiment.protesters`; C-потребители —
 * `figuretype/crime.c`.
 */
fun citySentimentAddProtester() {
    cityData.sentiment.protesters++
}

/**
 * Добавляет одного преступника (`city_sentiment_add_criminal`).
 *
 * Инкремент `city_data.sentiment.criminals`; C-потребители —
 * `figuretype/crime.c`.
 */
fun citySentimentAddCriminal() {
    cityData.sentiment.criminals++
}

/**
 * Возвращает число протестующих (`city_sentiment_protesters`).
 *
 * @return Счётчик протестующих (`city_data.sentiment.protesters`)
 */
fun citySentimentProtesters(): Int = cityData.sentiment.protesters

/**
 * Возвращает число преступников (`city_sentiment_criminals`).
 *
 * @return Счётчик преступников (`city_data.sentiment.criminals`)
 */
fun citySentimentCriminals(): Int = cityData.sentiment.criminals

/**
 * Штраф настроения за палаточников (`get_sentiment_penalty_for_tent_dwellers`,
 * static) — `sentiment.c:79–126`.
 *
 * Чередование через `city_data.sentiment.include_tents`: первый вызов за
 * обновление ставит флаг 1 и возвращает 0, следующий — сбрасывает флаг и
 * возвращает вычисленный штраф (штраф применяется через раз).
 *
 * Штраф по `pctTents = calcPercentage(peopleInTents, population)` в одной из
 * трёх веток класса жилья:
 * - есть виллы/палатки (`peopleInVillasPalaces > 0`): пороги 57/40/26/10 →
 *   0/−3/−4/−5/−6;
 * - есть большие инсулы (`peopleInLargeInsulaAndAbove > 0`): 57/40/26/10 →
 *   0/−2/−3/−4/−5;
 * - прочие: 40/26/10 → 0/−1/−2/−3.
 *
 * @return Штраф настроения (0 при чередовании или 0..−6 по порогам)
 */
private fun getSentimentPenaltyForTentDwellers(): Int {
    // Чередование штрафа за каждое обновление.
    if (cityData.sentiment.includeTents == 0) {
        cityData.sentiment.includeTents = 1
        return 0
    }
    cityData.sentiment.includeTents = 0

    val pctTents = Calc.calcPercentage(cityData.population.peopleInTents, cityData.population.population)
    val penalty: Int
    if (cityData.population.peopleInVillasPalaces > 0) {
        if (pctTents >= 57) {
            penalty = 0
        } else if (pctTents >= 40) {
            penalty = -3
        } else if (pctTents >= 26) {
            penalty = -4
        } else if (pctTents >= 10) {
            penalty = -5
        } else {
            penalty = -6
        }
    } else if (cityData.population.peopleInLargeInsulaAndAbove > 0) {
        if (pctTents >= 57) {
            penalty = 0
        } else if (pctTents >= 40) {
            penalty = -2
        } else if (pctTents >= 26) {
            penalty = -3
        } else if (pctTents >= 10) {
            penalty = -4
        } else {
            penalty = -5
        }
    } else {
        if (pctTents >= 40) {
            penalty = 0
        } else if (pctTents >= 26) {
            penalty = -1
        } else if (pctTents >= 10) {
            penalty = -2
        } else {
            penalty = -3
        }
    }
    return penalty
}

/**
 * Вклад жалованья в настроение (`get_sentiment_contribution_wages`, static) —
 * `sentiment.c:128–148`.
 *
 * Записывает `city_data.sentiment.wages = city_data.labor.wages` и возвращает
 * вклад по разнице `wageDiff = wages − wagesRome`: `< 0` → `wageDiff / 2`
 * (при нуле — −1), `> 7` → 4, `> 4` → 3, `> 1` → 2, `> 0` → 1, иначе 0.
 *
 * C-quirk: при `wageDiff = −1` целочисленное деление `−1 / 2 = 0`, затем
 * `!contribution` → −1 (перенесено дословно).
 *
 * @return Вклад жалованья в настроение дома (−1..4)
 */
private fun getSentimentContributionWages(): Int {
    cityData.sentiment.wages = cityData.labor.wages
    var contribution = 0
    val wageDiff = cityData.labor.wages - cityData.labor.wagesRome
    if (wageDiff < 0) {
        contribution = wageDiff / 2
        if (contribution == 0) {
            contribution = -1
        }
    } else if (wageDiff > 7) {
        contribution = 4
    } else if (wageDiff > 4) {
        contribution = 3
    } else if (wageDiff > 1) {
        contribution = 2
    } else if (wageDiff > 0) {
        contribution = 1
    }
    return contribution
}

/**
 * Вклад занятости в настроение (`get_sentiment_contribution_employment`,
 * static) — `sentiment.c:150–164`.
 *
 * Записывает `city_data.sentiment.unemployment =
 * city_data.labor.unemploymentPercentage` и возвращает вклад по порогам
 * безработицы: `> 25` → −3, `> 17` → −2, `> 10` → −1, `> 4` → 0, иначе 1.
 *
 * @return Вклад занятости в настроение дома (−3..1)
 */
private fun getSentimentContributionEmployment(): Int {
    val unemployment = cityData.labor.unemploymentPercentage
    cityData.sentiment.unemployment = unemployment
    if (unemployment > 25) {
        return -3
    } else if (unemployment > 17) {
        return -2
    } else if (unemployment > 10) {
        return -1
    } else if (unemployment > 4) {
        return 0
    } else {
        return 1
    }
}

/**
 * Суточный пересчёт настроения города (`city_sentiment_update`) —
 * `sentiment.c:166–303`.
 *
 * Порядок: проверка согласованности населения; вклады налогов (таблица
 * [SENTIMENT_PER_TAX_RATE] по `taxPercentage`), жалованья, занятости и палаток;
 * `defaultSentiment = difficultySentiment()`; первый проход по зданиям
 * `1..MAX_BUILDINGS − 1` (пропуск нежилых; пустые дома — `10 +
 * defaultSentiment`; малый город < 300 — обнуление вкладов и настроение
 * `defaultSentiment` (+10 при < 200, либо фикс иммиграции при
 * `defaultSentiment < 50` и [configGet]([CONFIG_GP_FIX_IMMIGRATION_BUG]));
 * иначе — еда: палатки (`foodTypes == 0`) сбрасывают дни без еды и берут
 * штраф палаток, шалаш+ — `numFoods` (≥ 2 → +2, ≥ 1 → +1 со сбросом дней,
 * иначе рост `houseDaysWithoutFood` до 3 и вклад `−days`), сумма вкладов +
 * `calcBound(0, 100)`); средние по еде и палаткам; второй проход — среднее
 * настроение заселённых домов (60 при отсутствии); `messageDelay--`;
 * сообщение при `value < 48 && value < previousValue` и задержке ≤ 0
 * (задержка 3; пороги < 35 → [MESSAGE_PEOPLE_ANGRY], < 40 →
 * [MESSAGE_PEOPLE_UNHAPPY], иначе [MESSAGE_PEOPLE_DISGRUNTLED]);
 * [LowMoodCause] по худшему вкладу; перенос `value` → `previousValue`.
 *
 * C-quirk малого города: ветка `population < 300` обнуляет внешние переменные
 * вкладов (`sentimentContributionEmployment`/`Taxes`/`Wages`) **внутри цикла**
 * — влияет на последующие итерации и на итоговый расчёт `lowMoodCause`
 * (перенесено дословно).
 *
 * C-quirk `lowMoodCause` для палаток: проверка `sentimentContributionTents <
 * worstSentiment` **без** обновления `worstSentiment` (перенесено дословно).
 *
 * Последствия заглушек: [difficultySentiment] → 50 (базовое настроение домов
 * 50, ветка фикса иммиграции недостижима), [configGet] → 0 (ветка фикса
 * иммиграции недостижима), [calcBound] — тождество (ограничение 0..100 не
 * действует), [Calc.calcPercentage] → 0 (штраф палаток — худшая ветка порога).
 */
fun citySentimentUpdate() {
    cityPopulationCheckConsistency()

    var sentimentContributionTaxes = SENTIMENT_PER_TAX_RATE[cityData.finance.taxPercentage]
    var sentimentContributionWages = getSentimentContributionWages()
    var sentimentContributionEmployment = getSentimentContributionEmployment()
    val sentimentPenaltyTents = getSentimentPenaltyForTentDwellers()

    var housesCalculated = 0
    var housesNeedingFood = 0
    var totalSentimentContributionFood = 0
    var totalSentimentPenaltyTents = 0
    val defaultSentiment = difficultySentiment()
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.houseSize == 0) {
            continue
        }
        if (b.housePopulation == 0) {
            b.sentimentHouseHappiness = 10 + defaultSentiment
            continue
        }
        if (cityData.population.population < 300) {
            // Малый город — жалоб нет.
            // C-quirk: обнуление внешних переменных внутри цикла.
            sentimentContributionEmployment = 0
            sentimentContributionTaxes = 0
            sentimentContributionWages = 0

            b.sentimentHouseHappiness = defaultSentiment
            if (cityData.population.population < 200) {
                b.sentimentHouseHappiness += 10
            } else if (defaultSentiment < 50 && configGet(CONFIG_GP_FIX_IMMIGRATION_BUG) != 0) {
                // Фикс бага иммиграции на очень сложной: бонус, чтобы
                // иммиграция не останавливалась между населённостью 200 и 300.
                b.sentimentHouseHappiness += 50 - defaultSentiment
            }
            continue
        }
        // population >= 300
        housesCalculated++
        var sentimentContributionFood = 0
        var sentimentContributionTents = 0
        if (ModelRegistry.modelGetHouse(b.subtypeHouseLevel).foodTypes == 0) {
            // Палатки.
            b.houseDaysWithoutFood = 0
            sentimentContributionTents = sentimentPenaltyTents
            totalSentimentPenaltyTents += sentimentPenaltyTents
        } else {
            // Шалаш+.
            housesNeedingFood++
            if (b.data.house!!.numFoods >= 2) {
                sentimentContributionFood = 2
                totalSentimentContributionFood += 2
                b.houseDaysWithoutFood = 0
            } else if (b.data.house!!.numFoods >= 1) {
                sentimentContributionFood = 1
                totalSentimentContributionFood += 1
                b.houseDaysWithoutFood = 0
            } else {
                // Нужна еда, но еды нет.
                if (b.houseDaysWithoutFood < 3) {
                    b.houseDaysWithoutFood++
                }
                sentimentContributionFood = -b.houseDaysWithoutFood
                totalSentimentContributionFood -= b.houseDaysWithoutFood
            }
        }
        b.sentimentHouseHappiness += sentimentContributionTaxes
        b.sentimentHouseHappiness += sentimentContributionWages
        b.sentimentHouseHappiness += sentimentContributionEmployment
        b.sentimentHouseHappiness += sentimentContributionFood
        b.sentimentHouseHappiness += sentimentContributionTents
        b.sentimentHouseHappiness = calcBound(b.sentimentHouseHappiness, 0, 100)
    }

    var sentimentContributionFood = 0
    var sentimentContributionTents = 0
    if (housesNeedingFood != 0) {
        sentimentContributionFood = totalSentimentContributionFood / housesNeedingFood
    }
    if (housesCalculated != 0) {
        sentimentContributionTents = totalSentimentPenaltyTents / housesCalculated
    }

    var totalSentiment = 0
    var totalHouses = 0
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.IN_USE.value && b.houseSize != 0 && b.housePopulation != 0) {
            totalHouses++
            totalSentiment += b.sentimentHouseHappiness
        }
    }
    if (totalHouses != 0) {
        cityData.sentiment.value = totalSentiment / totalHouses
    } else {
        cityData.sentiment.value = 60
    }
    if (cityData.sentiment.messageDelay != 0) {
        cityData.sentiment.messageDelay--
    }
    if (cityData.sentiment.value < 48 && cityData.sentiment.value < cityData.sentiment.previousValue) {
        if (cityData.sentiment.messageDelay <= 0) {
            cityData.sentiment.messageDelay = 3
            if (cityData.sentiment.value < 35) {
                cityMessagePost(0, MESSAGE_PEOPLE_ANGRY, 0, 0)
            } else if (cityData.sentiment.value < 40) {
                cityMessagePost(0, MESSAGE_PEOPLE_UNHAPPY, 0, 0)
            } else {
                cityMessagePost(0, MESSAGE_PEOPLE_DISGRUNTLED, 0, 0)
            }
        }
    }

    var worstSentiment = 0
    cityData.sentiment.lowMoodCause = LowMoodCause.NONE.value
    if (sentimentContributionFood < worstSentiment) {
        worstSentiment = sentimentContributionFood
        cityData.sentiment.lowMoodCause = LowMoodCause.NO_FOOD.value
    }
    if (sentimentContributionEmployment < worstSentiment) {
        worstSentiment = sentimentContributionEmployment
        cityData.sentiment.lowMoodCause = LowMoodCause.NO_JOBS.value
    }
    if (sentimentContributionTaxes < worstSentiment) {
        worstSentiment = sentimentContributionTaxes
        cityData.sentiment.lowMoodCause = LowMoodCause.HIGH_TAXES.value
    }
    if (sentimentContributionWages < worstSentiment) {
        worstSentiment = sentimentContributionWages
        cityData.sentiment.lowMoodCause = LowMoodCause.LOW_WAGES.value
    }
    if (sentimentContributionTents < worstSentiment) {
        // C-quirk: worstSentiment не обновляется.
        cityData.sentiment.lowMoodCause = LowMoodCause.MANY_TENTS.value
    }
    cityData.sentiment.previousValue = cityData.sentiment.value
}