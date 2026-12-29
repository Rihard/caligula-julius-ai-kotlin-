package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.BuildingState
import com.bsl90.exp.julius.building.HouseLevel
import com.bsl90.exp.julius.building.MAX_BUILDINGS
import com.bsl90.exp.julius.building.ModelRegistry
import com.bsl90.exp.julius.building.buildingGet
import com.bsl90.exp.julius.core.Calc
import com.bsl90.exp.julius.core.calcAdjustWithPercentage
import com.bsl90.exp.julius.core.calcBound
import com.bsl90.exp.julius.game.difficultyAdjustMoney
import com.bsl90.exp.julius.game.gameTimeMonth

/**
 * Финансы города — порт `city/finance.c` + `city/finance.h`.
 *
 * Финансовый модуль города: казна и процент налога (геттеры и изменение),
 * проводки доходов/расходов через казну (импорт, экспорт с удвоением при
 * Нептуне, чит, кража, пожертвование, прочее, строительство), обновление
 * процентов и жалованья, пересчёт итогов года, оценка жалованья и налогов,
 * месячная обработка (сбор налогов, жалованье войск, проценты, содержание
 * императора) и годовая обработка (сброс налогов, перенос сумм в прошлый
 * год, выплата дани), геттеры обзоров финансов.
 *
 * Typedef `finance_overview` (`city/finance.h:46–65`) перенесён как
 * [FinanceOverview]; `#define MAX_HOUSE_LEVELS 20` (`city/finance.c:10`) —
 * как [MAX_HOUSE_LEVELS]. Использованные заглушки: [calcAdjustWithPercentage]
 * (`core/calc.c`), [gameTimeMonth] (`game/time.c`), [calcBound]
 * (`core/calc.c`), [Calc.calcPercentage] (`core/calc.c`),
 * [difficultyAdjustMoney] (`game/difficulty.c`).
 */

/**
 * Максимальное число уровней домов (`MAX_HOUSE_LEVELS` из `city/finance.c:10`)
 * — размер массива `population.at_level`, обнуляемого перед обходом зданий в
 * [collectMonthlyTaxes].
 */
private const val MAX_HOUSE_LEVELS = 20

/**
 * Обзор финансов города — порт typedef-структуры `finance_overview` из
 * `city/finance.h:46–65`.
 *
 * В C это сводка доходов/расходов города за год: вложенные структуры
 * `income` (налоги, экспорт, пожертвования, итого) и `expenses` (импорт,
 * содержание войск, строительство, проценты, жалованье, прочее, дань,
 * итого) плюс итоговые `net_in_out` и `balance`. Итоги пересчитывает
 * [cityFinanceCalculateTotals], статьи пишут `city_finance_process_*`;
 * доступ — [cityFinanceOverviewLastYear]/[cityFinanceOverviewThisYear]
 * (`city/finance.h:67–69`).
 *
 * @property income C `struct { ... } income` — годовые доходы
 * @property expenses C `struct { ... } expenses` — годовые расходы
 * @property netInOut C `int net_in_out` — чистый итог (доходы минус расходы)
 * @property balance C `int balance` — баланс города
 */
data class FinanceOverview(
    /** C `struct { ... } income` — годовые доходы. */
    var income: Income = Income(),

    /** C `struct { ... } expenses` — годовые расходы. */
    var expenses: Expenses = Expenses(),

    /** C `int net_in_out` — чистый итог (доходы минус расходы). */
    var netInOut: Int = 0,

    /** C `int balance` — баланс города. */
    var balance: Int = 0,
) {
    /**
     * Годовые доходы (`income` из `city/finance.h:47–52`).
     *
     * @property taxes C `int taxes` — налоги
     * @property exports C `int exports` — экспорт
     * @property donated C `int donated` — пожертвования
     * @property total C `int total` — итого доходов
     */
    data class Income(
        /** C `int taxes` — налоги. */
        var taxes: Int = 0,

        /** C `int exports` — экспорт. */
        var exports: Int = 0,

        /** C `int donated` — пожертвования. */
        var donated: Int = 0,

        /** C `int total` — итого доходов. */
        var total: Int = 0,
    )

    /**
     * Годовые расходы (`expenses` из `city/finance.h:53–62`).
     *
     * @property imports C `int imports` — импорт
     * @property wages C `int wages` — содержание войск
     * @property construction C `int construction` — строительство
     * @property interest C `int interest` — проценты
     * @property salary C `int salary` — жалованье
     * @property sundries C `int sundries` — прочее
     * @property tribute C `int tribute` — дань
     * @property total C `int total` — итого расходов
     */
    data class Expenses(
        /** C `int imports` — импорт. */
        var imports: Int = 0,

        /** C `int wages` — содержание войск. */
        var wages: Int = 0,

        /** C `int construction` — строительство. */
        var construction: Int = 0,

        /** C `int interest` — проценты. */
        var interest: Int = 0,

        /** C `int salary` — жалованье. */
        var salary: Int = 0,

        /** C `int sundries` — прочее. */
        var sundries: Int = 0,

        /** C `int tribute` — дань. */
        var tribute: Int = 0,

        /** C `int total` — итого расходов. */
        var total: Int = 0,
    )
}

/**
 * Возвращает баланс казны города (`city_finance_treasury`).
 *
 * @return Баланс казны (`cityData.finance.treasury`)
 */
fun cityFinanceTreasury(): Int = cityData.finance.treasury

/**
 * Проверяет, кончились ли деньги (`city_finance_out_of_money`).
 *
 * В C возвращает 1, если казна уходит в достаточный минус (порог −5000);
 * используется [cityFinanceProcessStolen]-соседями по модулю и
 * [payMonthlySalary] — при кончившихся деньгах император не получает
 * жалованье.
 *
 * @return 1, если казна <= −5000, иначе 0
 */
fun cityFinanceOutOfMoney(): Int {
    return if (cityData.finance.treasury <= -5000) 1 else 0
}

/**
 * Возвращает процент налога города (`city_finance_tax_percentage`).
 *
 * @return Процент налога (`cityData.finance.taxPercentage`)
 */
fun cityFinanceTaxPercentage(): Int = cityData.finance.taxPercentage

/**
 * Изменяет процент налога на величину [change] (`city_finance_change_tax_percentage`).
 *
 * Новый процент зажимается в диапазон `[0, 25]` через [calcBound] (заглушка —
 * тождество: до переноса `core/calc.c` зажим не действует, процент может выйти
 * за границы).
 *
 * @param change Изменение процента налога (может быть отрицательным)
 */
fun cityFinanceChangeTaxPercentage(change: Int) {
    cityData.finance.taxPercentage = calcBound(cityData.finance.taxPercentage + change, 0, 25)
}

/**
 * Возвращает процент облагаемых налогом жителей
 * (`city_finance_percentage_taxed_people`).
 *
 * @return Процент облагаемых жителей (`cityData.taxes.percentageTaxedPeople`;
 *   пересчитывается в [collectMonthlyTaxes] через [Calc.calcPercentage] —
 *   заглушку → 0)
 */
fun cityFinancePercentageTaxedPeople(): Int = cityData.taxes.percentageTaxedPeople

/**
 * Возвращает ожидаемый доход с налогов (`city_finance_estimated_tax_income`).
 *
 * @return Ожидаемый доход с налогов (`cityData.finance.estimatedTaxIncome`;
 *   вычисляется в [cityFinanceEstimateTaxes])
 */
fun cityFinanceEstimatedTaxIncome(): Int = cityData.finance.estimatedTaxIncome

/**
 * Возвращает ожидаемое жалованье (`city_finance_estimated_wages`).
 *
 * @return Ожидаемое жалованье (`cityData.finance.estimatedWages`;
 *   вычисляется в [cityFinanceEstimateWages])
 */
fun cityFinanceEstimatedWages(): Int = cityData.finance.estimatedWages

/**
 * Проводит импорт через казну города (`city_finance_process_import`).
 *
 * @param price Цена покупки ресурса
 */
fun cityFinanceProcessImport(price: Int) {
    cityData.finance.treasury -= price
    cityData.finance.thisYear.expenses.imports += price
}

/**
 * Проводит экспорт через казну города (`city_finance_process_export`).
 *
 * При активном Нептуне (`cityData.religion.neptuneDoubleTradeActive != 0`)
 * обе операции повторяются дважды — не умножение на 2, а повторение проводок
 * (`finance.c:57–60`).
 *
 * @param price Цена продажи ресурса
 */
fun cityFinanceProcessExport(price: Int) {
    cityData.finance.treasury += price
    cityData.finance.thisYear.income.exports += price
    if (cityData.religion.neptuneDoubleTradeActive != 0) {
        cityData.finance.treasury += price
        cityData.finance.thisYear.income.exports += price
    }
}

/**
 * Чит: добавляет деньги в казну (`city_finance_process_cheat`).
 *
 * Срабатывает только при казне < 5000: казна и `cheatedMoney` увеличиваются
 * на 1000; при казне >= 5000 ни одно поле не изменяется.
 */
fun cityFinanceProcessCheat() {
    if (cityData.finance.treasury < 5000) {
        cityData.finance.treasury += 1000
        cityData.finance.cheatedMoney += 1000
    }
}

/**
 * Проводит кражу через казну города (`city_finance_process_stolen`).
 *
 * Сумма кражи накапливается в `stolenThisYear` и списывается из казны через
 * [cityFinanceProcessSundry] — в статью расходов `sundries`.
 *
 * @param stolen Сумма кражи
 */
fun cityFinanceProcessStolen(stolen: Int) {
    cityData.finance.stolenThisYear += stolen
    cityFinanceProcessSundry(stolen)
}

/**
 * Проводит пожертвование через казну города (`city_finance_process_donation`).
 *
 * @param amount Сумма пожертвования
 */
fun cityFinanceProcessDonation(amount: Int) {
    cityData.finance.treasury += amount
    cityData.finance.thisYear.income.donated += amount
}

/**
 * Проводит прочий расход через казну города (`city_finance_process_sundry`).
 *
 * @param cost Стоимость прочих расходов
 */
fun cityFinanceProcessSundry(cost: Int) {
    cityData.finance.treasury -= cost
    cityData.finance.thisYear.expenses.sundries += cost
}

/**
 * Списывает стоимость строительства из казны
 * (`city_finance_process_construction`).
 *
 * @param cost Стоимость строительства
 */
fun cityFinanceProcessConstruction(cost: Int) {
    cityData.finance.treasury -= cost
    cityData.finance.thisYear.expenses.construction += cost
}

/**
 * Копирует накопленные проценты в статью расходов текущего года
 * (`city_finance_update_interest`).
 *
 * Накопленное значение `interestSoFar` не обнуляется — обнуление происходит
 * в [copyAmountsToLastYear].
 */
fun cityFinanceUpdateInterest() {
    cityData.finance.thisYear.expenses.interest = cityData.finance.interestSoFar
}

/**
 * Копирует накопленное жалованье в статью расходов текущего года
 * (`city_finance_update_salary`).
 *
 * Накопленное значение `salarySoFar` не обнуляется — обнуление происходит
 * в [copyAmountsToLastYear].
 */
fun cityFinanceUpdateSalary() {
    cityData.finance.thisYear.expenses.salary = cityData.finance.salarySoFar
}

/**
 * Пересчитывает итоги финансов города (`city_finance_calculate_totals`).
 *
 * `income.total` = donated + taxes + exports; `expenses.total` = sundries +
 * salary + interest + construction + wages + imports; `net_in_out` обоих
 * годов; `balance` текущего года = `lastYear.balance + thisYear.net_in_out`.
 * `tribute` обнуляется **в конце**, после расчёта `expenses.total` — дань в
 * сумму расходов текущего года не входит (`finance.c:126`).
 */
fun cityFinanceCalculateTotals() {
    val thisYear = cityData.finance.thisYear
    thisYear.income.total =
        thisYear.income.donated +
        thisYear.income.taxes +
        thisYear.income.exports

    thisYear.expenses.total =
        thisYear.expenses.sundries +
        thisYear.expenses.salary +
        thisYear.expenses.interest +
        thisYear.expenses.construction +
        thisYear.expenses.wages +
        thisYear.expenses.imports

    val lastYear = cityData.finance.lastYear
    lastYear.netInOut = lastYear.income.total - lastYear.expenses.total
    thisYear.netInOut = thisYear.income.total - thisYear.expenses.total
    thisYear.balance = lastYear.balance + thisYear.netInOut

    thisYear.expenses.tribute = 0
}

/**
 * Оценивает жалованье на оставшуюся часть года
 * (`city_finance_estimate_wages`).
 *
 * Месячное жалованье — целочисленное деление `wages * workersEmployed / 10 /
 * 12` (порядок делений сохраняется дословно, `finance.c:131`). Оценка =
 * `(12 - gameTimeMonth()) * monthlyWages + wagesSoFar`; заглушка
 * [gameTimeMonth] (→ 0) означает, что оценка всегда идёт на полные 12
 * месяцев.
 */
fun cityFinanceEstimateWages() {
    val monthlyWages = cityData.labor.wages * cityData.labor.workersEmployed / 10 / 12
    cityData.finance.thisYear.expenses.wages = cityData.finance.wagesSoFar
    cityData.finance.estimatedWages = (12 - gameTimeMonth()) * monthlyWages + cityData.finance.wagesSoFar
}

/**
 * Оценивает налоговые доходы на оставшуюся часть года
 * (`city_finance_estimate_taxes`).
 *
 * Обход зданий с `i = 1` (здание 0 пропускается); в накопление попадают дома
 * в состоянии `IN_USE` с ненулевыми `houseSize` и `houseTaxCoverage`;
 * патриций — `subtypeHouseLevel >= HouseLevel.SMALL_VILLA`. Месячные суммы
 * делятся на 2 и поправляются на процент налога через
 * [calcAdjustWithPercentage] (заглушка — тождество: до переноса `core/calc.c`
 * поправки нет). `income.taxes` — сумма yearly-накопленного; оценка =
 * `income.taxes + (12 - gameTimeMonth()) * (monthlyPatricians + monthlyPlebs)`.
 */
fun cityFinanceEstimateTaxes() {
    cityData.taxes.monthly.collectedPlebs = 0
    cityData.taxes.monthly.collectedPatricians = 0
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.IN_USE.value && b.houseSize != 0 && b.houseTaxCoverage != 0) {
            val isPatrician = b.subtypeHouseLevel >= HouseLevel.SMALL_VILLA.value
            val trm = difficultyAdjustMoney(ModelRegistry.modelGetHouse(b.subtypeHouseLevel).taxMultiplier)
            if (isPatrician) {
                cityData.taxes.monthly.collectedPatricians += b.housePopulation * trm
            } else {
                cityData.taxes.monthly.collectedPlebs += b.housePopulation * trm
            }
        }
    }
    val monthlyPatricians = calcAdjustWithPercentage(
        cityData.taxes.monthly.collectedPatricians / 2,
        cityData.finance.taxPercentage,
    )
    val monthlyPlebs = calcAdjustWithPercentage(
        cityData.taxes.monthly.collectedPlebs / 2,
        cityData.finance.taxPercentage,
    )
    val estimatedRestOfYear = (12 - gameTimeMonth()) * (monthlyPatricians + monthlyPlebs)

    cityData.finance.thisYear.income.taxes =
        cityData.taxes.yearly.collectedPlebs + cityData.taxes.yearly.collectedPatricians
    cityData.finance.estimatedTaxIncome = cityData.finance.thisYear.income.taxes + estimatedRestOfYear
}

/**
 * Собирает месячные налоги (`collect_monthly_taxes`, `finance.c:166–239`,
 * static).
 *
 * Обнуляет 8 счётчиков налогов и массив `population.atLevel` по
 * [MAX_HOUSE_LEVELS], затем обходит здания с `i = 1`: у домов в `IN_USE` с
 * ненулевым `houseSize` население накапливается в `atLevel` по уровню дома,
 * а налог `housePopulation * trm` — в collected/uncollected-счётчики по
 * признаку патриция (`houseTaxCoverage != 0` — облагаемые, иначе —
 * не облагаемые); `taxIncomeOrStorage` дома растёт только у облагаемых.
 * Collected/uncollected делятся на 2 и поправляются на процент налога через
 * [calcAdjustWithPercentage] (заглушка — тождество); в казну идёт только
 * collected-сумма. Проценты облагаемых пересчитываются через
 * [Calc.calcPercentage] (заглушка → 0).
 */
private fun collectMonthlyTaxes() {
    cityData.taxes.taxedPlebs = 0
    cityData.taxes.taxedPatricians = 0
    cityData.taxes.untaxedPlebs = 0
    cityData.taxes.untaxedPatricians = 0
    cityData.taxes.monthly.uncollectedPlebs = 0
    cityData.taxes.monthly.collectedPlebs = 0
    cityData.taxes.monthly.uncollectedPatricians = 0
    cityData.taxes.monthly.collectedPatricians = 0

    for (i in 0 until MAX_HOUSE_LEVELS) {
        cityData.population.atLevel[i] = 0
    }
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.houseSize == 0) {
            continue
        }

        val isPatrician = b.subtypeHouseLevel >= HouseLevel.SMALL_VILLA.value
        val population = b.housePopulation
        val trm = difficultyAdjustMoney(ModelRegistry.modelGetHouse(b.subtypeHouseLevel).taxMultiplier)
        cityData.population.atLevel[b.subtypeHouseLevel] += population

        val tax = population * trm
        if (b.houseTaxCoverage != 0) {
            if (isPatrician) {
                cityData.taxes.taxedPatricians += population
                cityData.taxes.monthly.collectedPatricians += tax
            } else {
                cityData.taxes.taxedPlebs += population
                cityData.taxes.monthly.collectedPlebs += tax
            }
            b.taxIncomeOrStorage += tax
        } else {
            if (isPatrician) {
                cityData.taxes.untaxedPatricians += population
                cityData.taxes.monthly.uncollectedPatricians += tax
            } else {
                cityData.taxes.untaxedPlebs += population
                cityData.taxes.monthly.uncollectedPlebs += tax
            }
        }
    }

    val collectedPatricians = calcAdjustWithPercentage(
        cityData.taxes.monthly.collectedPatricians / 2,
        cityData.finance.taxPercentage,
    )
    val collectedPlebs = calcAdjustWithPercentage(
        cityData.taxes.monthly.collectedPlebs / 2,
        cityData.finance.taxPercentage,
    )
    val collectedTotal = collectedPatricians + collectedPlebs

    cityData.taxes.yearly.collectedPatricians += collectedPatricians
    cityData.taxes.yearly.collectedPlebs += collectedPlebs
    cityData.taxes.yearly.uncollectedPatricians += calcAdjustWithPercentage(
        cityData.taxes.monthly.uncollectedPatricians / 2,
        cityData.finance.taxPercentage,
    )
    cityData.taxes.yearly.uncollectedPlebs += calcAdjustWithPercentage(
        cityData.taxes.monthly.uncollectedPlebs / 2,
        cityData.finance.taxPercentage,
    )

    cityData.finance.treasury += collectedTotal

    val totalPatricians = cityData.taxes.taxedPatricians + cityData.taxes.untaxedPatricians
    val totalPlebs = cityData.taxes.taxedPlebs + cityData.taxes.untaxedPlebs
    cityData.taxes.percentageTaxedPatricians = Calc.calcPercentage(cityData.taxes.taxedPatricians, totalPatricians)
    cityData.taxes.percentageTaxedPlebs = Calc.calcPercentage(cityData.taxes.taxedPlebs, totalPlebs)
    cityData.taxes.percentageTaxedPeople = Calc.calcPercentage(
        cityData.taxes.taxedPatricians + cityData.taxes.taxedPlebs,
        totalPatricians + totalPlebs,
    )
}

/**
 * Платит месячное жалованье войску (`pay_monthly_wages`, `finance.c:241–247`,
 * static).
 *
 * Сумма — целочисленное деление `wages * workersEmployed / 10 / 12` (порядок
 * делений сохраняется дословно); `wageRatePaidThisYear` растёт на ставку
 * `labor.wages`, а не на выплаченную сумму.
 */
private fun payMonthlyWages() {
    val wages = cityData.labor.wages * cityData.labor.workersEmployed / 10 / 12
    cityData.finance.treasury -= wages
    cityData.finance.wagesSoFar += wages
    cityData.finance.wageRatePaidThisYear += cityData.labor.wages
}

/**
 * Платит проценты при минусовой казне (`pay_monthly_interest`,
 * `finance.c:249–256`, static).
 *
 * 10% годовых от минуса казны, делённые на 12:
 * `calcAdjustWithPercentage(-treasury, 10) / 12` (заглушка
 * [calcAdjustWithPercentage] — тождество: до переноса `core/calc.c` проценты
 * равны `(-treasury) / 12`, без 10%). При казне >= 0 не выполняется.
 */
private fun payMonthlyInterest() {
    if (cityData.finance.treasury < 0) {
        val interest = calcAdjustWithPercentage(-cityData.finance.treasury, 10) / 12
        cityData.finance.treasury -= interest
        cityData.finance.interestSoFar += interest
    }
}

/**
 * Платит месячное жалованье императора (`pay_monthly_salary`,
 * `finance.c:258–265`, static).
 *
 * Пропускается при кончившихся деньгах ([cityFinanceOutOfMoney] != 0);
 * иначе `salarySoFar` и `emperor.personalSavings` увеличиваются на
 * `emperor.salaryAmount`, казна уменьшается на ту же сумму.
 */
private fun payMonthlySalary() {
    if (cityFinanceOutOfMoney() == 0) {
        cityData.finance.salarySoFar += cityData.emperor.salaryAmount
        cityData.emperor.personalSavings += cityData.emperor.salaryAmount
        cityData.finance.treasury -= cityData.emperor.salaryAmount
    }
}

/**
 * Месячная обработка финансов (`city_finance_handle_month_change`).
 *
 * Фиксированный порядок: налоги → жалованье войск → проценты → жалованье
 * императора ([collectMonthlyTaxes], [payMonthlyWages], [payMonthlyInterest],
 * [payMonthlySalary]; `finance.c:267–273`).
 */
fun cityFinanceHandleMonthChange() {
    collectMonthlyTaxes()
    payMonthlyWages()
    payMonthlyInterest()
    payMonthlySalary()
}

/**
 * Сбрасывает налоги после года (`reset_taxes`, `finance.c:275–291`, static).
 *
 * Сумма yearly-collected переносится в `lastYear.income.taxes`, все 4
 * yearly-счётчика обнуляются; `taxIncomeOrStorage` работающих домов с
 * `houseSize != 0` обнуляется (обход с `i = 1`).
 */
private fun resetTaxes() {
    cityData.finance.lastYear.income.taxes =
        cityData.taxes.yearly.collectedPlebs + cityData.taxes.yearly.collectedPatricians
    cityData.taxes.yearly.collectedPlebs = 0
    cityData.taxes.yearly.collectedPatricians = 0
    cityData.taxes.yearly.uncollectedPlebs = 0
    cityData.taxes.yearly.uncollectedPatricians = 0

    // Сброс налогового дохода в списке зданий
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.IN_USE.value && b.houseSize != 0) {
            b.taxIncomeOrStorage = 0
        }
    }
}

/**
 * Переносит статьи текущего года в прошлый (`copy_amounts_to_last_year`,
 * `finance.c:293–331`, static).
 *
 * Все статьи `lastYear` (wages, exports, imports, construction, interest,
 * salary, sundries, donated) равны накопленным значениям текущего года,
 * накопленные значения обнулены; `wageRatePaidLastYear` и `stolenLastYear`
 * перенесены из this-year-полей.
 */
private fun copyAmountsToLastYear() {
    val lastYear = cityData.finance.lastYear
    val thisYear = cityData.finance.thisYear

    // Жалованье войск
    lastYear.expenses.wages = cityData.finance.wagesSoFar
    cityData.finance.wagesSoFar = 0
    cityData.finance.wageRatePaidLastYear = cityData.finance.wageRatePaidThisYear
    cityData.finance.wageRatePaidThisYear = 0

    // Импорт/экспорт
    lastYear.income.exports = thisYear.income.exports
    thisYear.income.exports = 0
    lastYear.expenses.imports = thisYear.expenses.imports
    thisYear.expenses.imports = 0

    // Строительство
    lastYear.expenses.construction = thisYear.expenses.construction
    thisYear.expenses.construction = 0

    // Проценты
    lastYear.expenses.interest = cityData.finance.interestSoFar
    cityData.finance.interestSoFar = 0

    // Жалованье императора
    lastYear.expenses.salary = cityData.finance.salarySoFar
    cityData.finance.salarySoFar = 0

    // Прочее
    lastYear.expenses.sundries = thisYear.expenses.sundries
    thisYear.expenses.sundries = 0
    cityData.finance.stolenLastYear = cityData.finance.stolenThisYear
    cityData.finance.stolenThisYear = 0

    // Пожертвования
    lastYear.income.donated = thisYear.income.donated
    thisYear.income.donated = 0
}

/**
 * Платит дань по итогам года (`pay_tribute`, `finance.c:333–392`, static).
 *
 * Три ветки:
 * 1. Казна <= 0 — город в долгу: `tributeNotPaidLastYear = 1`,
 *    `tributeNotPaidTotalYears++`, дань 0;
 * 2. Убыток (`income <= expenses`) — фиксированная дань по населению:
 *    200 (> 2000), 100 (> 1000), иначе 0;
 * 3. Прибыль — максимум из фиксированной по населению (500/400/300/225/150/50
 *    по порогам 5000/3000/2000/1000/500) и 25% прибыли
 *    ([calcAdjustWithPercentage] — заглушка → тождество: до переноса
 *    `core/calc.c` 25% прибыли не считаются).
 *
 * В ветках 2–3 `tributeNotPaidTotalYears` обнуляется. Дань вычитается из
 * казны, `thisYear.expenses.tribute` обнуляется, `lastYear.balance` равен
 * казне **после** вычета дани; итоги `lastYear` пересчитываются с данью
 * (`expenses.total = tribute + expenses`).
 */
private fun payTribute() {
    val lastYear = cityData.finance.lastYear
    val income =
        lastYear.income.donated +
        lastYear.income.taxes +
        lastYear.income.exports
    val expenses =
        lastYear.expenses.sundries +
        lastYear.expenses.salary +
        lastYear.expenses.interest +
        lastYear.expenses.construction +
        lastYear.expenses.wages +
        lastYear.expenses.imports

    cityData.finance.tributeNotPaidLastYear = 0
    if (cityData.finance.treasury <= 0) {
        // Город в долгу
        cityData.finance.tributeNotPaidLastYear = 1
        cityData.finance.tributeNotPaidTotalYears++
        lastYear.expenses.tribute = 0
    } else if (income <= expenses) {
        // Город в убытке: фиксированная дань по населению
        cityData.finance.tributeNotPaidTotalYears = 0
        if (cityData.population.population > 2000) {
            lastYear.expenses.tribute = 200
        } else if (cityData.population.population > 1000) {
            lastYear.expenses.tribute = 100
        } else {
            lastYear.expenses.tribute = 0
        }
    } else {
        // Город в прибыли: максимум из 25% прибыли и фиксированной дани
        cityData.finance.tributeNotPaidTotalYears = 0
        if (cityData.population.population > 5000) {
            lastYear.expenses.tribute = 500
        } else if (cityData.population.population > 3000) {
            lastYear.expenses.tribute = 400
        } else if (cityData.population.population > 2000) {
            lastYear.expenses.tribute = 300
        } else if (cityData.population.population > 1000) {
            lastYear.expenses.tribute = 225
        } else if (cityData.population.population > 500) {
            lastYear.expenses.tribute = 150
        } else {
            lastYear.expenses.tribute = 50
        }
        val pctProfit = calcAdjustWithPercentage(income - expenses, 25)
        if (pctProfit > lastYear.expenses.tribute) {
            lastYear.expenses.tribute = pctProfit
        }
    }

    cityData.finance.treasury -= lastYear.expenses.tribute
    cityData.finance.thisYear.expenses.tribute = 0

    lastYear.balance = cityData.finance.treasury
    lastYear.income.total = income
    lastYear.expenses.total = lastYear.expenses.tribute + expenses
}

/**
 * Годовая обработка финансов (`city_finance_handle_year_change`).
 *
 * Фиксированный порядок: сброс налогов → перенос сумм в прошлый год →
 * выплата дани ([resetTaxes], [copyAmountsToLastYear], [payTribute];
 * `finance.c:394–399`).
 */
fun cityFinanceHandleYearChange() {
    resetTaxes()
    copyAmountsToLastYear()
    payTribute()
}

/**
 * Возвращает обзор финансов прошлого года
 * (`city_finance_overview_last_year`).
 *
 * В C возвращается `const finance_overview *` — ссылка на объект глобала;
 * в Kotlin [FinanceOverview] уже reference-тип, копия не создаётся:
 * изменения обзора видны через глобал.
 *
 * @return Обзор прошлого года (`cityData.finance.lastYear`, та же ссылка)
 */
fun cityFinanceOverviewLastYear(): FinanceOverview = cityData.finance.lastYear

/**
 * Возвращает обзор финансов текущего года
 * (`city_finance_overview_this_year`).
 *
 * В C возвращается `const finance_overview *` — ссылка на объект глобала;
 * в Kotlin [FinanceOverview] уже reference-тип, копия не создаётся:
 * изменения обзора видны через глобал.
 *
 * @return Обзор текущего года (`cityData.finance.thisYear`, та же ссылка)
 */
fun cityFinanceOverviewThisYear(): FinanceOverview = cityData.finance.thisYear