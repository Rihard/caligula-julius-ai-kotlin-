package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.BuildingType
import com.bsl90.exp.julius.building.MAX_BUILDINGS
import com.bsl90.exp.julius.building.ModelRegistry
import com.bsl90.exp.julius.building.buildingGet
import com.bsl90.exp.julius.core.Calc
import com.bsl90.exp.julius.core.calcAdjustWithPercentage
import com.bsl90.exp.julius.core.calcBound
import com.bsl90.exp.julius.game.gameTimeYear
import com.bsl90.exp.julius.scenario.scenarioCriteriaCulture
import com.bsl90.exp.julius.scenario.scenarioCriteriaCultureEnabled
import com.bsl90.exp.julius.scenario.scenarioCriteriaFavor
import com.bsl90.exp.julius.scenario.scenarioCriteriaFavorEnabled
import com.bsl90.exp.julius.scenario.scenarioCriteriaMilestoneYear
import com.bsl90.exp.julius.scenario.scenarioCriteriaPeace
import com.bsl90.exp.julius.scenario.scenarioCriteriaPeaceEnabled
import com.bsl90.exp.julius.scenario.scenarioCriteriaPopulation
import com.bsl90.exp.julius.scenario.scenarioCriteriaPopulationEnabled
import com.bsl90.exp.julius.scenario.scenarioCriteriaProsperity
import com.bsl90.exp.julius.scenario.scenarioCriteriaProsperityEnabled
import com.bsl90.exp.julius.scenario.scenarioIsOpenPlay
import com.bsl90.exp.julius.scenario.scenarioIsTutorial1
import com.bsl90.exp.julius.scenario.scenarioIsTutorial2
import com.bsl90.exp.julius.scenario.scenarioPropertyStartYear

/**
 * Рейтинги города — порт модуля `city/ratings.c` (+ `city/ratings.h`).
 *
 * Культура, процветание, мир и милость императора: геттеры/сеттеры четырёх
 * рейтингов и выбранного рейтинга, коды объяснений (причины), учёт
 * преступников/бунтовщиков/разрушенных зданий, изменение и ограничение
 * милости, годовые пересчёты всех четырёх рейтингов.
 *
 * Собственного состояния модуль не имеет (в C нет static-полей) — всё
 * живёт в подструктуре [cityData.ratings] ([CityDataRatings],
 * `city/data_private.h:229–259`); `private object` не создаётся.
 *
 * Последствия незавершённых зависимостей (вызываются как есть):
 * - [calcBound] — **заглушка** (возвращает `value` без ограничения):
 *   clamp `[0, 100]` в [cityRatingsChangeFavor], [updateCultureRating],
 *   [updateProsperityRating], [updatePeaceRating], [updateFavorRating]
 *   вырождается в тождество до переноса `core/calc.c`;
 * - [Calc.calcPercentage] — **заглушка** (возвращает 0): `pctTents`/`pctVillas`
 *   всегда 0 — ветки имущества в процветании не срабатывают;
 * - [calcAdjustWithPercentage] — **заглушка** (возвращает `value`): цель
 *   вехи не масштабируется процентом;
 * - [gameTimeYear] — **заглушка** (0) + [scenarioCriteriaMilestoneYear] —
 *   **заглушка** (0): `0 == 0` — ветка milestone в [updateFavorRating]
 *   срабатывает ежегодно; все 5 `scenarioCriteria*Enabled()` = 0 →
 *   `bonus = 1` → `favor += 5` ежегодно до переноса `scenario/criteria.c`;
 * - [scenarioIsOpenPlay] — **заглушка** (0): open-play-ветка
 *   [updateFavorRating] не берётся — всегда штатный сценарий;
 * - [scenarioIsTutorial1]/[scenarioIsTutorial2] — **заглушки** (0):
 *   годовое `favor -= 2` применяется всегда.
 */

/**
 * Выбранный рейтинг города (`selected_rating` из `city/ratings.h:6–12`).
 *
 * Числовые значения совпадают с C-перечислением; поле
 * [CityDataRatings.selected] хранит `Int` — enum используется как
 * типизированное представление ([cityRatingSelected]/[cityRatingSelect]).
 */
enum class SelectedRating(val value: Int) {
    /** Нет выбранного рейтинга (`SELECTED_RATING_NONE = 0`). */
    NONE(0),

    /** Культура (`SELECTED_RATING_CULTURE = 1`). */
    CULTURE(1),

    /** Процветание (`SELECTED_RATING_PROSPERITY = 2`). */
    PROSPERITY(2),

    /** Мир (`SELECTED_RATING_PEACE = 3`). */
    PEACE(3),

    /** Милость императора (`SELECTED_RATING_FAVOR = 4`). */
    FAVOR(4);

    companion object {
        /**
         * Возвращает рейтинг по его числовому значению; для неизвестного
         * значения — [NONE] (в C поле `selected` — `int`, неизвестное число
         * просто проходило бы как есть; расхождение с прецедентом `T?` у
         * `fromValue` записано здесь: [cityRatingSelected] возвращает
         * [SelectedRating] без nullable).
         */
        fun fromValue(value: Int): SelectedRating = entries.firstOrNull { it.value == value } ?: NONE
    }
}

/**
 * Возвращает рейтинг культуры (`city_rating_culture`).
 *
 * @return Рейтинг культуры (`cityData.ratings.culture`)
 */
fun cityRatingCulture(): Int = cityData.ratings.culture

/**
 * Возвращает рейтинг процветания (`city_rating_prosperity`).
 *
 * @return Рейтинг процветания (`cityData.ratings.prosperity`)
 */
fun cityRatingProsperity(): Int = cityData.ratings.prosperity

/**
 * Возвращает рейтинг мира (`city_rating_peace`).
 *
 * @return Рейтинг мира (`cityData.ratings.peace`)
 */
fun cityRatingPeace(): Int = cityData.ratings.peace

/**
 * Возвращает милость императора (`city_rating_favor`).
 *
 * @return Милость императора (`cityData.ratings.favor`)
 */
fun cityRatingFavor(): Int = cityData.ratings.favor

/**
 * Возвращает выбранный рейтинг (`city_rating_selected`).
 *
 * @return Выбранный рейтинг — [SelectedRating.fromValue] по полю
 *   [CityDataRatings.selected]
 */
fun cityRatingSelected(): SelectedRating = SelectedRating.fromValue(cityData.ratings.selected)

/**
 * Выбирает рейтинг (`city_rating_select`).
 *
 * @param rating Выбранный рейтинг (записывается как [SelectedRating.value]
 *   в поле [CityDataRatings.selected])
 */
fun cityRatingSelect(rating: SelectedRating) {
    cityData.ratings.selected = rating.value
}

/**
 * Возвращает код объяснения выбранного рейтинга
 * (`city_rating_selected_explanation`).
 *
 * Switch по [CityDataRatings.selected]: код объяснения культуры/
 * процветания/мира/милости; для [SelectedRating.NONE] и неизвестных
 * значений — 0 (C-ветка `default`).
 *
 * @return Код объяснения выбранного рейтинга (по умолчанию 0)
 */
fun cityRatingSelectedExplanation(): Int =
    when (cityData.ratings.selected) {
        SelectedRating.CULTURE.value -> cityData.ratings.cultureExplanation
        SelectedRating.PROSPERITY.value -> cityData.ratings.prosperityExplanation
        SelectedRating.PEACE.value -> cityData.ratings.peaceExplanation
        SelectedRating.FAVOR.value -> cityData.ratings.favorExplanation
        else -> 0
    }

/**
 * Снижает процветание после спасательного займа
 * (`city_ratings_reduce_prosperity_after_bailout`).
 *
 * `prosperity -= 3` с ограничением снизу 0 (C-проверка `if < 0`),
 * `prosperity_explanation = 8` (код «займ»).
 */
fun cityRatingsReduceProsperityAfterBailout() {
    cityData.ratings.prosperity -= 3
    if (cityData.ratings.prosperity < 0) {
        cityData.ratings.prosperity = 0
    }
    cityData.ratings.prosperityExplanation = 8
}

/**
 * Записывает разрушенное здание в рейтинг мира
 * (`city_ratings_peace_building_destroyed`).
 *
 * Switch по типу здания: 9 исключаемых типов (палатки ×2, префектура,
 * инженерный пост, колодец, форт, parade ground, ворота, башня) не
 * считаются; остальные увеличивают `peaceDestroyedBuildings` с ограничением
 * 12 (C-проверка `>= 12` после инкремента — лимит применяется и к
 * исключаемым типам, но они счётчик не растят).
 *
 * @param type Тип разрушенного здания
 */
fun cityRatingsPeaceBuildingDestroyed(type: BuildingType) {
    when (type) {
        BuildingType.HOUSE_SMALL_TENT,
        BuildingType.HOUSE_LARGE_TENT,
        BuildingType.PREFECTURE,
        BuildingType.ENGINEERS_POST,
        BuildingType.WELL,
        BuildingType.FORT,
        BuildingType.FORT_GROUND,
        BuildingType.GATEHOUSE,
        BuildingType.TOWER,
        -> Unit

        else -> cityData.ratings.peaceDestroyedBuildings++
    }
    if (cityData.ratings.peaceDestroyedBuildings >= 12) {
        cityData.ratings.peaceDestroyedBuildings = 12
    }
}

/**
 * Записывает преступника в рейтинг мира
 * (`city_ratings_peace_record_criminal`).
 *
 * `peaceNumCriminals++` (счётчик обнуляется в [updatePeaceRating]).
 */
fun cityRatingsPeaceRecordCriminal() {
    cityData.ratings.peaceNumCriminals++
}

/**
 * Записывает бунтовщика в рейтинг мира (`city_ratings_peace_record_rioter`).
 *
 * `peaceNumRioters++` и `peaceRiotCause = cityData.sentiment.lowMoodCause`
 * (причина последнего плохого настроения; счётчик обнуляется в
 * [updatePeaceRating]).
 */
fun cityRatingsPeaceRecordRioter() {
    cityData.ratings.peaceNumRioters++
    cityData.ratings.peaceRiotCause = cityData.sentiment.lowMoodCause
}

/**
 * Изменяет милость императора (`city_ratings_change_favor`).
 *
 * `favor = calcBound(favor + amount, 0, 100)` ([calcBound] — пока
 * **заглушка**, возвращает значение без ограничения).
 *
 * @param amount Изменение милости (отрицательное — снижение)
 */
fun cityRatingsChangeFavor(amount: Int) {
    cityData.ratings.favor = calcBound(cityData.ratings.favor + amount, 0, 100)
}

/**
 * Сбрасывает милость при смене императора
 * (`city_ratings_reset_favor_emperor_change`).
 *
 * `favor = 50`.
 */
fun cityRatingsResetFavorEmperorChange() {
    cityData.ratings.favor = 50
}

/**
 * Снижает милость за проигнорированный запрос (`city_ratings_reduce_favor_missed_request`).
 *
 * [cityRatingsChangeFavor](`-penalty`) + `favorIgnoredRequestPenalty = penalty`.
 *
 * @param penalty Штраф милости (и записываемый штраф проигнорированного запроса)
 */
fun cityRatingsReduceFavorMissedRequest(penalty: Int) {
    cityRatingsChangeFavor(-penalty)
    cityData.ratings.favorIgnoredRequestPenalty = penalty
}

/**
 * Ограничивает милость императора сверху (`city_ratings_limit_favor`).
 *
 * @param maxFavor Максимальное значение милости
 */
fun cityRatingsLimitFavor(maxFavor: Int) {
    if (cityData.ratings.favor > maxFavor) {
        cityData.ratings.favor = maxFavor
    }
}

/**
 * Обновляет код объяснения культуры (`update_culture_explanation`, static).
 *
 * Минимальное покрытие среди религии/театра/библиотеки/школы/академии →
 * `cultureExplanation` (код причины 4/5/2/1/3 соответственно; старт — 1).
 *
 * C-quirk (`ratings.c:146–149`): ветка академии проверяет
 * `pctAcademy < minPercentage`, но НЕ присваивает `minPercentage` (в
 * отличие от остальных четырёх) — перенесена дословно.
 */
private fun updateCultureExplanation() {
    var minPercentage = 100
    var reason = 1
    if (cityData.culture.religionCoverage < minPercentage) {
        minPercentage = cityData.culture.religionCoverage
        reason = 4
    }
    val pctTheater = cityCultureCoverageTheater()
    if (pctTheater < minPercentage) {
        minPercentage = pctTheater
        reason = 5
    }
    val pctLibrary = cityCultureCoverageLibrary()
    if (pctLibrary < minPercentage) {
        minPercentage = pctLibrary
        reason = 2
    }
    val pctSchool = cityCultureCoverageSchool()
    if (pctSchool < minPercentage) {
        minPercentage = pctSchool
        reason = 1
    }
    val pctAcademy = cityCultureCoverageAcademy()
    if (pctAcademy < minPercentage) {
        // C-quirk: reason = 3, но minPercentage не обновляется (ratings.c:146–149).
        reason = 3
    }
    cityData.ratings.cultureExplanation = reason
}

/**
 * Деньги заработаны? (`has_made_money`, static).
 *
 * @return true, если расходы на строительство прошлого года плюс текущая
 *   казна больше казны прошлого года ([CityDataRatings.prosperityTreasuryLastYear])
 */
private fun hasMadeMoney(): Boolean =
    cityData.finance.lastYear.expenses.construction + cityData.finance.treasury >
        cityData.ratings.prosperityTreasuryLastYear

/**
 * Обновляет код объяснения процветания (`update_prosperity_explanation`, static).
 *
 * Накопление `change` (C-порядок): безработица < 5 → +1, ≥ 15 → −1;
 * прибыль +5 / убыток −1; еда ≥ 2 видов → +1; зарплата: `avgWage =
 * wageRatePaidLastYear / 12` (C-деление), ≥ Rome + 2 → +1, < Rome → −1;
 * `%` шалашей > 30 → −1, `%` вилл > 10 → +1 (обе через [Calc.calcPercentage]
 * — **заглушка**, всегда 0); дань не уплачена → −1; иподром работает → +1.
 * Выбор кода причины 0–9 — в C-порядке ветвей (0 — старт года при
 * `prosperity <= 0`; 8 — reserved для займа, выставляется
 * [cityRatingsReduceProsperityAfterBailout]).
 */
private fun updateProsperityExplanation() {
    var change = 0
    var profit = 0
    // unemployment: -1 for too high, +1 for low
    if (cityData.labor.unemploymentPercentage < 5) {
        change += 1
    } else if (cityData.labor.unemploymentPercentage >= 15) {
        change -= 1
    }
    // losing/earning money: -1 for losing, +5 for profit
    if (hasMadeMoney()) {
        change += 5
        profit = 1
    } else {
        change -= 1
    }
    // food types: +1 for multiple foods
    if (cityData.resource.foodTypesEaten >= 2) {
        change += 1
    }
    // wages: +1 for wages 2+ above Rome, -1 for wages below Rome
    val avgWage = cityData.finance.wageRatePaidLastYear / 12
    if (avgWage >= cityData.labor.wagesRome + 2) {
        change += 1
    } else if (avgWage < cityData.labor.wagesRome) {
        change -= 1
    }
    // high percentage poor: -1, high percentage rich: +1
    val pctTents = Calc.calcPercentage(cityData.population.peopleInTentsShacks, cityData.population.population)
    if (pctTents > 30) {
        change -= 1
    }
    if (Calc.calcPercentage(cityData.population.peopleInVillasPalaces, cityData.population.population) > 10) {
        change += 1
    }
    // tribute not paid: -1
    if (cityData.finance.tributeNotPaidLastYear != 0) {
        change -= 1
    }
    // working hippodrome: +1
    if (cityData.entertainment.hippodromeShows > 0) {
        change += 1
    }

    val reason: Int
    if (cityData.ratings.prosperity <= 0 && gameTimeYear() == scenarioPropertyStartYear()) {
        reason = 0
    } else if (cityData.ratings.prosperity >= cityData.ratings.prosperityMax) {
        reason = 1
    } else if (change > 0) {
        reason = 2
    } else if (profit == 0) {
        reason = 3
    } else if (cityData.labor.unemploymentPercentage >= 15) {
        reason = 4
    } else if (avgWage < cityData.labor.wagesRome) {
        reason = 5
    } else if (pctTents > 30) {
        reason = 6
    } else if (cityData.finance.tributeNotPaidLastYear != 0) {
        reason = 7
    } else {
        reason = 9
    }
    // 8 = for bailout
    cityData.ratings.prosperityExplanation = reason
}

/**
 * Обновляет код объяснения мира (`update_peace_explanation`, static).
 *
 * Имперские солдаты → 8, враги → 7, бунтовщики → 6; иначе пороги мира
 * 10/30/60/90/100 → 0–5.
 *
 * C-комментарий (`ratings.c:232`): «FIXED: 7+8 interchanged» — коды 7 и 8
 * в оригинале были перепутаны и исправлены на месте; перенесены как есть
 * (имперские солдаты → 8, враги → 7).
 */
private fun updatePeaceExplanation() {
    val reason: Int
    if (cityData.figure.imperialSoldiers != 0) {
        reason = 8 // FIXED: 7+8 interchanged
    } else if (cityData.figure.enemies != 0) {
        reason = 7
    } else if (cityData.figure.rioters != 0) {
        reason = 6
    } else {
        if (cityData.ratings.peace < 10) {
            reason = 0
        } else if (cityData.ratings.peace < 30) {
            reason = 1
        } else if (cityData.ratings.peace < 60) {
            reason = 2
        } else if (cityData.ratings.peace < 90) {
            reason = 3
        } else if (cityData.ratings.peace < 100) {
            reason = 4
        } else { // >= 100
            reason = 5
        }
    }
    cityData.ratings.peaceExplanation = reason
}

/**
 * Обновляет код объяснения милости (`city_ratings_update_favor_explanation`).
 *
 * Сбрасывает `favorSalaryPenalty` и вычисляет его заново: `salaryDelta =
 * salaryRank − playerRank`; при `playerRank != 0` штраф — `salaryDelta + 1`
 * (при `salaryDelta > 0`), иначе — `salaryDelta` (при `salaryDelta > 0`).
 * Затем 13 веток кода объяснения (1–13) в C-порядке, по умолчанию 0.
 */
fun cityRatingsUpdateFavorExplanation() {
    cityData.ratings.favorSalaryPenalty = 0
    val salaryDelta = cityData.emperor.salaryRank - cityData.emperor.playerRank
    if (cityData.emperor.playerRank != 0) {
        if (salaryDelta > 0) {
            cityData.ratings.favorSalaryPenalty = salaryDelta + 1
        }
    } else if (salaryDelta > 0) {
        cityData.ratings.favorSalaryPenalty = salaryDelta
    }

    if (cityData.ratings.favorSalaryPenalty >= 8) {
        cityData.ratings.favorExplanation = 1
    } else if (cityData.finance.tributeNotPaidTotalYears >= 3) {
        cityData.ratings.favorExplanation = 2
    } else if (cityData.ratings.favorIgnoredRequestPenalty >= 5) {
        cityData.ratings.favorExplanation = 3
    } else if (cityData.ratings.favorSalaryPenalty >= 5) {
        cityData.ratings.favorExplanation = 4
    } else if (cityData.finance.tributeNotPaidTotalYears >= 2) {
        cityData.ratings.favorExplanation = 5
    } else if (cityData.ratings.favorIgnoredRequestPenalty >= 3) {
        cityData.ratings.favorExplanation = 6
    } else if (cityData.ratings.favorSalaryPenalty >= 3) {
        cityData.ratings.favorExplanation = 7
    } else if (cityData.finance.tributeNotPaidLastYear != 0) {
        cityData.ratings.favorExplanation = 8
    } else if (cityData.ratings.favorSalaryPenalty >= 2) {
        cityData.ratings.favorExplanation = 9
    } else if (cityData.ratings.favorMilestonePenalty != 0) {
        cityData.ratings.favorExplanation = 10
    } else if (cityData.ratings.favorSalaryPenalty != 0) {
        cityData.ratings.favorExplanation = 11
    } else if (cityData.ratings.favorChange == 2) { // rising
        cityData.ratings.favorExplanation = 12
    } else if (cityData.ratings.favorChange == 1) { // the same
        cityData.ratings.favorExplanation = 13
    } else {
        cityData.ratings.favorExplanation = 0
    }
}

/**
 * Обновляет все четыре объяснения рейтингов
 * (`city_ratings_update_explanations`).
 *
 * Последовательный вызов: культура → процветание → мир → милость.
 */
fun cityRatingsUpdateExplanations() {
    updateCultureExplanation()
    updateProsperityExplanation()
    updatePeaceExplanation()
    cityRatingsUpdateFavorExplanation()
}

/**
 * Пересчитывает рейтинг культуры (`update_culture_rating`, static).
 *
 * Сброс `culture`/`cultureExplanation`, ранний выход при населении ≤ 0,
 * пять блоков покрытия (C-порядок: театр, религия, школа, академия,
 * библиотека) с порогами `>= 100` / `> 85` / `> 70` / `> 50` / `> 30` /
 * else — очки в [CityDataRatings.CulturePoints]; сумма в `culture` +
 * [calcBound] (0, 100) + [updateCultureExplanation].
 */
private fun updateCultureRating() {
    cityData.ratings.culture = 0
    cityData.ratings.cultureExplanation = 0
    if (cityData.population.population <= 0) {
        return
    }

    val pctTheater = cityCultureCoverageTheater()
    if (pctTheater >= 100) {
        cityData.ratings.culturePoints.theater = 25
    } else if (pctTheater > 85) {
        cityData.ratings.culturePoints.theater = 18
    } else if (pctTheater > 70) {
        cityData.ratings.culturePoints.theater = 12
    } else if (pctTheater > 50) {
        cityData.ratings.culturePoints.theater = 8
    } else if (pctTheater > 30) {
        cityData.ratings.culturePoints.theater = 3
    } else {
        cityData.ratings.culturePoints.theater = 0
    }
    cityData.ratings.culture += cityData.ratings.culturePoints.theater

    val pctReligion = cityData.culture.religionCoverage
    if (pctReligion >= 100) {
        cityData.ratings.culturePoints.religion = 30
    } else if (pctReligion > 85) {
        cityData.ratings.culturePoints.religion = 22
    } else if (pctReligion > 70) {
        cityData.ratings.culturePoints.religion = 14
    } else if (pctReligion > 50) {
        cityData.ratings.culturePoints.religion = 9
    } else if (pctReligion > 30) {
        cityData.ratings.culturePoints.religion = 3
    } else {
        cityData.ratings.culturePoints.religion = 0
    }
    cityData.ratings.culture += cityData.ratings.culturePoints.religion

    val pctSchool = cityCultureCoverageSchool()
    if (pctSchool >= 100) {
        cityData.ratings.culturePoints.school = 15
    } else if (pctSchool > 85) {
        cityData.ratings.culturePoints.school = 10
    } else if (pctSchool > 70) {
        cityData.ratings.culturePoints.school = 6
    } else if (pctSchool > 50) {
        cityData.ratings.culturePoints.school = 4
    } else if (pctSchool > 30) {
        cityData.ratings.culturePoints.school = 1
    } else {
        cityData.ratings.culturePoints.school = 0
    }
    cityData.ratings.culture += cityData.ratings.culturePoints.school

    val pctAcademy = cityCultureCoverageAcademy()
    if (pctAcademy >= 100) {
        cityData.ratings.culturePoints.academy = 10
    } else if (pctAcademy > 85) {
        cityData.ratings.culturePoints.academy = 7
    } else if (pctAcademy > 70) {
        cityData.ratings.culturePoints.academy = 4
    } else if (pctAcademy > 50) {
        cityData.ratings.culturePoints.academy = 2
    } else if (pctAcademy > 30) {
        cityData.ratings.culturePoints.academy = 1
    } else {
        cityData.ratings.culturePoints.academy = 0
    }
    cityData.ratings.culture += cityData.ratings.culturePoints.academy

    val pctLibrary = cityCultureCoverageLibrary()
    if (pctLibrary >= 100) {
        cityData.ratings.culturePoints.library = 20
    } else if (pctLibrary > 85) {
        cityData.ratings.culturePoints.library = 14
    } else if (pctLibrary > 70) {
        cityData.ratings.culturePoints.library = 8
    } else if (pctLibrary > 50) {
        cityData.ratings.culturePoints.library = 4
    } else if (pctLibrary > 30) {
        cityData.ratings.culturePoints.library = 2
    } else {
        cityData.ratings.culturePoints.library = 0
    }
    cityData.ratings.culture += cityData.ratings.culturePoints.library

    cityData.ratings.culture = calcBound(cityData.ratings.culture, 0, 100)
    updateCultureExplanation()
}

/**
 * Пересчитывает рейтинг процветания (`update_prosperity_rating`, static).
 *
 * Тот же набор `change`, что и в [updateProsperityExplanation] (но без
 * `profit`), + сохранение `prosperityTreasuryLastYear = treasury` (C-порядок:
 * после проверки прибыли, до проверки еды), ограничение `prosperityMax` и
 * [calcBound] (0, 100), вызов [updateProsperityExplanation].
 */
private fun updateProsperityRating() {
    var change = 0
    // unemployment: -1 for too high, +1 for low
    if (cityData.labor.unemploymentPercentage < 5) {
        change += 1
    } else if (cityData.labor.unemploymentPercentage >= 15) {
        change -= 1
    }
    // losing/earning money: -1 for losing, +5 for profit
    if (hasMadeMoney()) {
        change += 5
    } else {
        change -= 1
    }
    cityData.ratings.prosperityTreasuryLastYear = cityData.finance.treasury
    // food types: +1 for multiple foods
    if (cityData.resource.foodTypesEaten >= 2) {
        change += 1
    }
    // wages: +1 for wages 2+ above Rome, -1 for wages below Rome
    val avgWage = cityData.finance.wageRatePaidLastYear / 12
    if (avgWage >= cityData.labor.wagesRome + 2) {
        change += 1
    } else if (avgWage < cityData.labor.wagesRome) {
        change -= 1
    }
    // high percentage poor: -1, high percentage rich: +1
    if (Calc.calcPercentage(cityData.population.peopleInTentsShacks, cityData.population.population) > 30) {
        change -= 1
    }
    if (Calc.calcPercentage(cityData.population.peopleInVillasPalaces, cityData.population.population) > 10) {
        change += 1
    }
    // tribute not paid: -1
    if (cityData.finance.tributeNotPaidLastYear != 0) {
        change -= 1
    }
    // working hippodrome: +1
    if (cityData.entertainment.hippodromeShows > 0) {
        change += 1
    }
    cityData.ratings.prosperity += change
    if (cityData.ratings.prosperity > cityData.ratings.prosperityMax) {
        cityData.ratings.prosperity = cityData.ratings.prosperityMax
    }
    cityData.ratings.prosperity = calcBound(cityData.ratings.prosperity, 0, 100)

    updateProsperityExplanation()
}

/**
 * Вычисляет максимум процветания (`calculate_max_prosperity`, static).
 *
 * Цикл `1 until MAX_BUILDINGS` (C `i = 1; i < MAX_BUILDINGS`): занятые дома
 * (`state != 0 && houseSize != 0`) — средний вклад
 * [ModelRegistry.modelGetHouse](`subtypeHouseLevel`).prosperity (C-деление);
 * 0 при отсутствии занятых домов.
 */
private fun calculateMaxProsperity() {
    var points = 0
    var houses = 0
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != 0 && b.houseSize != 0) {
            points += ModelRegistry.modelGetHouse(b.subtypeHouseLevel).prosperity
            houses++
        }
    }
    if (houses > 0) {
        cityData.ratings.prosperityMax = points / houses
    } else {
        cityData.ratings.prosperityMax = 0
    }
}

/**
 * Пересчитывает рейтинг мира (`update_peace_rating`, static).
 *
 * `change`: +2 при `peaceYearsOfPeace < 2`, иначе +5; −1 за преступника,
 * −5 за бунтовщика, −`peaceDestroyedBuildings`; сброс `peaceYearsOfPeace` в 0
 * при бунтовщиках/разрушениях, иначе +1; обнуление счётчиков;
 * `peace = calcBound(peace + change, 0, 100)`; [updatePeaceExplanation].
 */
private fun updatePeaceRating() {
    var change = 0
    if (cityData.ratings.peaceYearsOfPeace < 2) {
        change += 2
    } else {
        change += 5
    }
    if (cityData.ratings.peaceNumCriminals != 0) {
        change -= 1
    }
    if (cityData.ratings.peaceNumRioters != 0) {
        change -= 5
    }
    if (cityData.ratings.peaceDestroyedBuildings != 0) {
        change -= cityData.ratings.peaceDestroyedBuildings
    }
    if (cityData.ratings.peaceNumRioters != 0 || cityData.ratings.peaceDestroyedBuildings != 0) {
        cityData.ratings.peaceYearsOfPeace = 0
    } else {
        cityData.ratings.peaceYearsOfPeace += 1
    }
    cityData.ratings.peaceNumCriminals = 0
    cityData.ratings.peaceNumRioters = 0
    cityData.ratings.peaceDestroyedBuildings = 0

    cityData.ratings.peace = calcBound(cityData.ratings.peace + change, 0, 100)
    updatePeaceExplanation()
}

/**
 * Пересчитывает рейтинг милости (`update_favor_rating`, static).
 *
 * Open-play-ветка ([scenarioIsOpenPlay] — **заглушка**, 0): `favor = 50`,
 * ранний возврат — не берётся. `monthsSinceGift++` с сбросом
 * `giftOverdosePenalty` при ≥ 12. Годовая ветка (`isYearlyUpdate != 0`):
 * сброс трёх штрафов, −2 (кроме `scenarioIsTutorial1`/`scenarioIsTutorial2`
 * — **заглушки**, 0), штраф дани −3/−5/−8 по ступеням
 * `tributeNotPaidTotalYears` ≤ 1/≤ 2/иначе, жалованье по `salaryDelta`
 * (> 0 → −delta и штраф `salaryDelta + 1`/`salaryDelta`; < 0 → +1),
 * milestone (`scenarioCriteriaMilestoneYear(25/50/75) == gameTimeYear()` —
 * обе **заглушки**, 0 → ветка срабатывает ежегодно; 5 критериев через
 * [calcAdjustWithPercentage] — **заглушка**, тождество; все `*Enabled()` = 0
 * → `bonus = 1` → `favor += 5`, иначе −2 и `favorMilestonePenalty = 2`),
 * `favorChange` 0/1/2 (сравнение с `favorLastYear` до его сохранения).
 * В конце [calcBound] (0, 100) + [cityRatingsUpdateFavorExplanation].
 *
 * @param isYearlyUpdate Годовое ли обновление (C `int is_yearly_update`)
 */
private fun updateFavorRating(isYearlyUpdate: Int) {
    if (scenarioIsOpenPlay() != 0) {
        cityData.ratings.favor = 50
        return
    }
    cityData.emperor.monthsSinceGift++
    if (cityData.emperor.monthsSinceGift >= 12) {
        cityData.emperor.giftOverdosePenalty = 0
    }
    if (isYearlyUpdate != 0) {
        cityData.ratings.favorSalaryPenalty = 0
        cityData.ratings.favorMilestonePenalty = 0
        cityData.ratings.favorIgnoredRequestPenalty = 0
        if (scenarioIsTutorial1() == 0 && scenarioIsTutorial2() == 0) {
            cityData.ratings.favor -= 2
        }
        // tribute penalty
        if (cityData.finance.tributeNotPaidLastYear != 0) {
            if (cityData.finance.tributeNotPaidTotalYears <= 1) {
                cityData.ratings.favor -= 3
            } else if (cityData.finance.tributeNotPaidTotalYears <= 2) {
                cityData.ratings.favor -= 5
            } else {
                cityData.ratings.favor -= 8
            }
        }
        // salary
        val salaryDelta = cityData.emperor.salaryRank - cityData.emperor.playerRank
        if (cityData.emperor.playerRank != 0) {
            if (salaryDelta > 0) {
                // salary too high
                cityData.ratings.favor -= salaryDelta
                cityData.ratings.favorSalaryPenalty = salaryDelta + 1
            } else if (salaryDelta < 0) {
                // salary lower than rank
                cityData.ratings.favor += 1
            }
        } else if (salaryDelta > 0) {
            cityData.ratings.favor -= salaryDelta
            cityData.ratings.favorSalaryPenalty = salaryDelta
        }
        // milestone
        var milestonePct = 0
        if (scenarioCriteriaMilestoneYear(25) == gameTimeYear()) {
            milestonePct = 25
        } else if (scenarioCriteriaMilestoneYear(50) == gameTimeYear()) {
            milestonePct = 50
        } else if (scenarioCriteriaMilestoneYear(75) == gameTimeYear()) {
            milestonePct = 75
        }
        if (milestonePct != 0) {
            var bonus = 1
            if (scenarioCriteriaCultureEnabled() != 0 &&
                cityData.ratings.culture < calcAdjustWithPercentage(
                    scenarioCriteriaCulture(), milestonePct)
            ) {
                bonus = 0
            }
            if (scenarioCriteriaProsperityEnabled() != 0 &&
                cityData.ratings.prosperity < calcAdjustWithPercentage(
                    scenarioCriteriaProsperity(), milestonePct)
            ) {
                bonus = 0
            }
            if (scenarioCriteriaPeaceEnabled() != 0 &&
                cityData.ratings.peace < calcAdjustWithPercentage(
                    scenarioCriteriaPeace(), milestonePct)
            ) {
                bonus = 0
            }
            if (scenarioCriteriaFavorEnabled() != 0 &&
                cityData.ratings.favor < calcAdjustWithPercentage(
                    scenarioCriteriaFavor(), milestonePct)
            ) {
                bonus = 0
            }
            if (scenarioCriteriaPopulationEnabled() != 0 &&
                cityData.population.population < calcAdjustWithPercentage(
                    scenarioCriteriaPopulation(), milestonePct)
            ) {
                bonus = 0
            }
            if (bonus != 0) {
                cityData.ratings.favor += 5
            } else {
                cityData.ratings.favor -= 2
                cityData.ratings.favorMilestonePenalty = 2
            }
        }

        if (cityData.ratings.favor < cityData.ratings.favorLastYear) {
            cityData.ratings.favorChange = 0
        } else if (cityData.ratings.favor == cityData.ratings.favorLastYear) {
            cityData.ratings.favorChange = 1
        } else {
            cityData.ratings.favorChange = 2
        }
        cityData.ratings.favorLastYear = cityData.ratings.favor
    }
    cityData.ratings.favor = calcBound(cityData.ratings.favor, 0, 100)
    cityRatingsUpdateFavorExplanation()
}

/**
 * Обновляет рейтинги города (`city_ratings_update`).
 *
 * C-порядок: [updateCultureRating] → [updateFavorRating] →
 * [calculateMaxProsperity]; при годовом обновлении — [updateProsperityRating]
 * и [updatePeaceRating].
 *
 * @param isYearlyUpdate Годовое ли обновление (C `int is_yearly_update`)
 */
fun cityRatingsUpdate(isYearlyUpdate: Int) {
    updateCultureRating()
    updateFavorRating(isYearlyUpdate)
    calculateMaxProsperity()
    if (isYearlyUpdate != 0) {
        updateProsperityRating()
        updatePeaceRating()
    }
}