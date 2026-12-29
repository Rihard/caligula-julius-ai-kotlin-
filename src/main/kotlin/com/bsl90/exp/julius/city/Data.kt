package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.RESOURCE_MAX
import com.bsl90.exp.julius.core.Buffer
import com.bsl90.exp.julius.game.RESOURCE_MAX_FOOD
import com.bsl90.exp.julius.game.RESOURCE_MIN
import com.bsl90.exp.julius.game.difficultyAdjustMoney
import com.bsl90.exp.julius.scenario.scenarioInitialFunds

/**
 * Данные города — порт C-модуля `city/data.c` (+ `city/data.h`).
 *
 * Модуль данных города: инициализация глобала [cityData] (`city_data_init` —
 * memset-0 + дефолты полей + сброс богов), сценарная и кампанийная
 * инициализация казны и save/load-сериализация всех 24 подструктур
 * `city_data_t` в шесть буферов (`city_data_save_state` /
 * `city_data_load_state`, `data.c:1028–1054`).
 *
 * Порядок объявлений — точный C-порядок `data.c` (D8): публичные функции
 * чередуются со static-хелперами (`save_main_data` / `load_main_data` —
 * посрочная сериализация всех полей, `data.c:52–1004`; `save_entry_exit` /
 * `load_entry_exit` — entry/exit-флаги, `data.c:1006–1026`), static-хелперы —
 * `private fun`.
 *
 * Дефект буфера (D9): [Buffer] — заглушка, все методы no-op, поэтому
 * сериализаторы пока ничего не пишут и не читают; побайтовая совместимость
 * сейва и многострочный обмен с буфером заработают при переносе
 * `core/buffer.c` (и после исправления дефекта `checkSize`).
 *
 * Зависимости: [cityData] и 24 подструктуры (`city/DataPrivate.kt`),
 * [FestivalSize] (`city/Constants.kt`), `RESOURCE_MIN` / `RESOURCE_MAX_FOOD`
 * (`game/Resource.kt`), `RESOURCE_MAX` (`building/BuildingState.kt`),
 * [Buffer] (`core/Buffer.kt`), [MAX_GODS] / [cityGodsReset] (`city/Gods.kt`,
 * заглушка), [difficultyAdjustMoney] (`game/Difficulty.kt`, заглушка),
 * [scenarioInitialFunds] (`scenario/Property.kt`, заглушка),
 * [GIFT_MODEST] / [GIFT_GENEROUS] / [GIFT_LAVISH] (`city/Emperor.kt`).
 */

/**
 * Инициализирует глобальные данные города (`city_data_init`).
 *
 * C-функция начинается с `memset(&city_data, 0, sizeof(struct city_data_t))`
 * (`data.c:13`), но [cityData] — top-level `val`, сам глобал не
 * переприсваивается: memset-0 заменён переприсваиванием всех 24 подструктур
 * дефолтными конструкторами (все поля подструктур — `var` с дефолтами 0,
 * `DataPrivate.kt`), что даёт побайтовый аналог memset-0 для каждой
 * подструктуры (D2). Затем — дефолты полей C (включая избыточные после
 * memset-0: `factionBytes[0..1]`, `monthly.nextIndex`, `monthly.count`,
 * `gifts[*].cost` — перенесены как есть) и вызов [cityGodsReset]
 * (`city/gods.c`, не перенесён — **заглушка**, no-op: до порта модуля богам
 * не выставляется настроение 50).
 */
fun cityDataInit() {
    cityData.building = CityDataBuilding()
    cityData.figure = CityDataFigure()
    cityData.houses = HouseDemands()
    cityData.emperor = CityDataEmperor()
    cityData.military = CityDataMilitary()
    cityData.distantBattle = CityDataDistantBattle()
    cityData.finance = CityDataFinance()
    cityData.taxes = CityDataTaxes()
    cityData.population = CityDataPopulation()
    cityData.labor = CityDataLabor()
    cityData.migration = CityDataMigration()
    cityData.sentiment = CityDataSentiment()
    cityData.health = CityDataHealth()
    cityData.ratings = CityDataRatings()
    cityData.culture = CityDataCulture()
    cityData.religion = CityDataReligion()
    cityData.entertainment = CityDataEntertainment()
    cityData.festival = CityDataFestival()
    cityData.resource = CityDataResource()
    cityData.sound = CityDataSound()
    cityData.trade = CityDataTrade()
    cityData.map = CityDataMap()
    cityData.mission = CityDataMission()
    cityData.unused = CityDataUnused()

    cityData.unused.factionBytes[0] = 0
    cityData.unused.factionBytes[1] = 0

    cityData.sentiment.value = 60
    cityData.health.targetValue = 50
    cityData.health.value = 50
    cityData.unused.unknown00c0 = 3
    cityData.labor.wagesRome = 30
    cityData.labor.wages = 30
    cityData.finance.taxPercentage = 7
    cityData.trade.caravanImportResource = RESOURCE_MIN
    cityData.trade.caravanBackupImportResource = RESOURCE_MIN
    cityData.population.monthly.nextIndex = 0
    cityData.population.monthly.count = 0
    cityData.festival.monthsSinceFestival = 1
    cityData.festival.selected.size = FestivalSize.SMALL.value
    cityData.emperor.gifts[GIFT_MODEST].cost = 0
    cityData.emperor.gifts[GIFT_GENEROUS].cost = 0
    cityData.emperor.gifts[GIFT_LAVISH].cost = 0

    cityGodsReset()
}

/**
 * Инициализирует данные города по сценарию (`city_data_init_scenario`).
 *
 * Порт `data.c:38–45`: идентификатор фракции и два неизвестных поля — 1,
 * казна — [difficultyAdjustMoney] от [scenarioInitialFunds] (обе —
 * **заглушки**: до порта `game/difficulty.c` и `scenario/property.c` казна
 * сценария кладётся без поправки на сложность и равна 0), баланс прошлого
 * года — тому же значению.
 */
fun cityDataInitScenario() {
    cityData.unused.factionId = 1
    cityData.unused.unknown00a2 = 1
    cityData.unused.unknown00a3 = 1
    cityData.finance.treasury = difficultyAdjustMoney(scenarioInitialFunds())
    cityData.finance.lastYear.balance = cityData.finance.treasury
}

/**
 * Инициализирует данные города при старте кампанийной миссии
 * (`city_data_init_campaign_mission`).
 *
 * Порт `data.c:47–50`: пересчёт накопленной казны под сложность
 * ([difficultyAdjustMoney] — **заглушка**, тождество до порта
 * `game/difficulty.c`).
 */
fun cityDataInitCampaignMission() {
    cityData.finance.treasury = difficultyAdjustMoney(cityData.finance.treasury)
}

/**
 * Посрочно сериализует все поля [cityData] в буфер `main` (`save_main_data`,
 * `data.c:52–527`).
 *
 * Static-хелпер C (`data.c:52`) — `private fun`. Перенос построчный: каждое
 * поле всех 24 подструктур в C-порядке, с теми же типами записи
 * (`writeI8`/`writeI16`/`writeI32`/`writeU8`/`writeRaw`) и теми же границами
 * циклов. Raw-блок — `unused.otherPlayer` (`int8_t[18068]`, `data.c:54`).
 *
 * Дефект буфера (D9): [Buffer] — заглушка (все методы no-op), поэтому
 * побайтовая совместимость сейва заработает только при переносе
 * `core/buffer.c`.
 *
 * @param main Буфер для записи main-данных
 */
private fun saveMainData(main: Buffer) {
    main.writeRaw(cityData.unused.otherPlayer, 18068)
    main.writeI8(cityData.unused.unknown00a0)
    main.writeI8(cityData.unused.unknown00a1)
    main.writeI8(cityData.unused.unknown00a2)
    main.writeI8(cityData.unused.unknown00a3)
    main.writeI8(cityData.unused.unknown00a4)
    main.writeI8(cityData.building.unknownValue)
    main.writeI8(cityData.unused.unknown00a6)
    main.writeI8(cityData.unused.unknown00a7)
    main.writeI32(cityData.finance.taxPercentage)
    main.writeI32(cityData.finance.treasury)
    main.writeI32(cityData.sentiment.value)
    main.writeI32(cityData.health.targetValue)
    main.writeI32(cityData.health.value)
    main.writeI32(cityData.health.numHospitalWorkers)
    main.writeI32(cityData.unused.unknown00c0)
    main.writeI32(cityData.population.population)
    main.writeI32(cityData.population.populationLastYear)
    main.writeI32(cityData.population.schoolAge)
    main.writeI32(cityData.population.academyAge)
    main.writeI32(cityData.population.totalCapacity)
    main.writeI32(cityData.population.roomInHouses)
    for (i in 0 until 2400) {
        main.writeI32(cityData.population.monthly.values[i])
    }
    main.writeI32(cityData.population.monthly.nextIndex)
    main.writeI32(cityData.population.monthly.count)
    for (i in 0 until 100) {
        main.writeI16(cityData.population.atAge[i])
    }
    for (i in 0 until 20) {
        main.writeI32(cityData.population.atLevel[i])
    }
    main.writeI32(cityData.population.yearlyBirths)
    main.writeI32(cityData.population.yearlyDeaths)
    main.writeI32(cityData.population.lostRemoval)
    main.writeI32(cityData.migration.immigrationAmountPerBatch)
    main.writeI32(cityData.migration.emigrationAmountPerBatch)
    main.writeI32(cityData.migration.emigrationQueueSize)
    main.writeI32(cityData.migration.immigrationQueueSize)
    main.writeI32(cityData.population.lostHomeless)
    main.writeI32(cityData.population.lastChange)
    main.writeI32(cityData.population.averagePerYear)
    main.writeI32(cityData.population.totalAllYears)
    main.writeI32(cityData.population.peopleInTentsShacks)
    main.writeI32(cityData.population.peopleInVillasPalaces)
    main.writeI32(cityData.population.totalYears)
    main.writeI32(cityData.population.yearlyUpdateRequested)
    main.writeI32(cityData.population.lastUsedHouseAdd)
    main.writeI32(cityData.population.lastUsedHouseRemove)
    main.writeI32(cityData.migration.immigratedToday)
    main.writeI32(cityData.migration.emigratedToday)
    main.writeI32(cityData.migration.refusedImmigrantsToday)
    main.writeI32(cityData.migration.percentage)
    main.writeI32(cityData.unused.unused27d0)
    main.writeI32(cityData.migration.immigrationDuration)
    main.writeI32(cityData.migration.emigrationDuration)
    main.writeI32(cityData.migration.newcomers)
    for (i in 0 until 4) {
        main.writeI32(cityData.unused.unknown27e0[i])
    }
    main.writeI16(cityData.unused.unknown27f0)
    main.writeI16(cityData.resource.lastUsedWarehouse)
    for (i in 0 until 18) {
        main.writeI16(cityData.unused.unknown27f4[i])
    }
    main.writeU8(cityData.map.entryPoint.x)
    main.writeU8(cityData.map.entryPoint.y)
    main.writeI16(cityData.map.entryPoint.gridOffset)
    main.writeU8(cityData.map.exitPoint.x)
    main.writeU8(cityData.map.exitPoint.y)
    main.writeI16(cityData.map.exitPoint.gridOffset)
    main.writeU8(cityData.building.senateX)
    main.writeU8(cityData.building.senateY)
    main.writeI16(cityData.building.senateGridOffset)
    main.writeI32(cityData.building.senateBuildingId)
    main.writeI16(cityData.unused.unknown2828)
    for (i in 0 until RESOURCE_MAX) {
        main.writeI16(cityData.resource.spaceInWarehouses[i])
    }
    for (i in 0 until RESOURCE_MAX) {
        main.writeI16(cityData.resource.storedInWarehouses[i])
    }
    for (i in 0 until RESOURCE_MAX) {
        main.writeI16(cityData.resource.tradeStatus[i])
    }
    for (i in 0 until RESOURCE_MAX) {
        main.writeI16(cityData.resource.exportOver[i])
    }
    for (i in 0 until RESOURCE_MAX) {
        main.writeI16(cityData.resource.mothballed[i])
    }
    main.writeI16(cityData.unused.unused28ca)
    for (i in 0 until RESOURCE_MAX_FOOD) {
        main.writeI32(cityData.resource.granaryFoodStored[i])
    }
    for (i in 0 until 6) {
        main.writeI32(cityData.resource.storedInWorkshops[i])
    }
    for (i in 0 until 6) {
        main.writeI32(cityData.resource.spaceInWorkshops[i])
    }
    main.writeI32(cityData.resource.granaryTotalStored)
    main.writeI32(cityData.resource.foodTypesAvailable)
    main.writeI32(cityData.resource.foodTypesEaten)
    for (i in 0 until 272) {
        main.writeI8(cityData.unused.unknown2924[i])
    }
    for (i in 0 until RESOURCE_MAX) {
        main.writeI32(cityData.resource.stockpiled[i])
    }
    main.writeI32(cityData.resource.foodSupplyMonths)
    main.writeI32(cityData.resource.granaries.operating)
    main.writeI32(cityData.population.percentagePlebs)
    main.writeI32(cityData.population.workingAge)
    main.writeI32(cityData.labor.workersAvailable)
    for (i in 0 until 10) {
        main.writeI32(cityData.labor.categories[i].workersNeeded)
        main.writeI32(cityData.labor.categories[i].workersAllocated)
        main.writeI32(cityData.labor.categories[i].totalHousesCovered)
        main.writeI32(cityData.labor.categories[i].buildings)
        main.writeI32(cityData.labor.categories[i].priority)
    }
    main.writeI32(cityData.labor.workersEmployed)
    main.writeI32(cityData.labor.workersUnemployed)
    main.writeI32(cityData.labor.unemploymentPercentage)
    main.writeI32(cityData.labor.unemploymentPercentageForSenate)
    main.writeI32(cityData.labor.workersNeeded)
    main.writeI32(cityData.labor.wages)
    main.writeI32(cityData.labor.wagesRome)
    main.writeI32(cityData.unused.unknown2b6c)
    main.writeI32(cityData.finance.wagesSoFar)
    main.writeI32(cityData.finance.thisYear.expenses.wages)
    main.writeI32(cityData.finance.lastYear.expenses.wages)
    main.writeI32(cityData.taxes.taxedPlebs)
    main.writeI32(cityData.taxes.taxedPatricians)
    main.writeI32(cityData.taxes.untaxedPlebs)
    main.writeI32(cityData.taxes.untaxedPatricians)
    main.writeI32(cityData.taxes.percentageTaxedPlebs)
    main.writeI32(cityData.taxes.percentageTaxedPatricians)
    main.writeI32(cityData.taxes.percentageTaxedPeople)
    main.writeI32(cityData.taxes.yearly.collectedPlebs)
    main.writeI32(cityData.taxes.yearly.collectedPatricians)
    main.writeI32(cityData.taxes.yearly.uncollectedPlebs)
    main.writeI32(cityData.taxes.yearly.uncollectedPatricians)
    main.writeI32(cityData.finance.thisYear.income.taxes)
    main.writeI32(cityData.finance.lastYear.income.taxes)
    main.writeI32(cityData.taxes.monthly.collectedPlebs)
    main.writeI32(cityData.taxes.monthly.uncollectedPlebs)
    main.writeI32(cityData.taxes.monthly.collectedPatricians)
    main.writeI32(cityData.taxes.monthly.uncollectedPatricians)
    main.writeI32(cityData.finance.thisYear.income.exports)
    main.writeI32(cityData.finance.lastYear.income.exports)
    main.writeI32(cityData.finance.thisYear.expenses.imports)
    main.writeI32(cityData.finance.lastYear.expenses.imports)
    main.writeI32(cityData.finance.interestSoFar)
    main.writeI32(cityData.finance.lastYear.expenses.interest)
    main.writeI32(cityData.finance.thisYear.expenses.interest)
    main.writeI32(cityData.finance.lastYear.expenses.sundries)
    main.writeI32(cityData.finance.thisYear.expenses.sundries)
    main.writeI32(cityData.finance.lastYear.expenses.construction)
    main.writeI32(cityData.finance.thisYear.expenses.construction)
    main.writeI32(cityData.finance.lastYear.expenses.salary)
    main.writeI32(cityData.finance.thisYear.expenses.salary)
    main.writeI32(cityData.emperor.salaryAmount)
    main.writeI32(cityData.emperor.salaryRank)
    main.writeI32(cityData.finance.salarySoFar)
    main.writeI32(cityData.finance.lastYear.income.total)
    main.writeI32(cityData.finance.thisYear.income.total)
    main.writeI32(cityData.finance.lastYear.expenses.total)
    main.writeI32(cityData.finance.thisYear.expenses.total)
    main.writeI32(cityData.finance.lastYear.netInOut)
    main.writeI32(cityData.finance.thisYear.netInOut)
    main.writeI32(cityData.finance.lastYear.balance)
    main.writeI32(cityData.finance.thisYear.balance)
    for (i in 0 until 1400) {
        main.writeI32(cityData.unused.unknown2c20[i])
    }
    for (i in 0 until 8) {
        main.writeI32(cityData.unused.housesRequiringUnknownToEvolve[i])
    }
    main.writeI32(cityData.trade.caravanImportResource)
    main.writeI32(cityData.trade.caravanBackupImportResource)
    main.writeI32(cityData.ratings.culture)
    main.writeI32(cityData.ratings.prosperity)
    main.writeI32(cityData.ratings.peace)
    main.writeI32(cityData.ratings.favor)
    for (i in 0 until 4) {
        main.writeI32(cityData.unused.unknown4238[i])
    }
    main.writeI32(cityData.ratings.prosperityTreasuryLastYear)
    main.writeI32(cityData.ratings.culturePoints.theater)
    main.writeI32(cityData.ratings.culturePoints.religion)
    main.writeI32(cityData.ratings.culturePoints.school)
    main.writeI32(cityData.ratings.culturePoints.library)
    main.writeI32(cityData.ratings.culturePoints.academy)
    main.writeI32(cityData.ratings.peaceNumCriminals)
    main.writeI32(cityData.ratings.peaceNumRioters)
    main.writeI32(cityData.houses.missing.fountain)
    main.writeI32(cityData.houses.missing.well)
    main.writeI32(cityData.houses.missing.moreEntertainment)
    main.writeI32(cityData.houses.missing.moreEducation)
    main.writeI32(cityData.houses.missing.education)
    main.writeI32(cityData.houses.requiring.school)
    main.writeI32(cityData.houses.requiring.library)
    main.writeI32(cityData.unused.unknown4284)
    main.writeI32(cityData.houses.missing.barber)
    main.writeI32(cityData.houses.missing.bathhouse)
    main.writeI32(cityData.houses.missing.food)
    for (i in 0 until 2) {
        main.writeI32(cityData.unused.unknown4294[i])
    }
    main.writeI32(cityData.building.hippodromePlaced)
    main.writeI32(cityData.houses.missing.clinic)
    main.writeI32(cityData.houses.missing.hospital)
    main.writeI32(cityData.houses.requiring.barber)
    main.writeI32(cityData.houses.requiring.bathhouse)
    main.writeI32(cityData.houses.requiring.clinic)
    main.writeI32(cityData.houses.missing.religion)
    main.writeI32(cityData.houses.missing.secondReligion)
    main.writeI32(cityData.houses.missing.thirdReligion)
    main.writeI32(cityData.houses.requiring.religion)
    main.writeI32(cityData.entertainment.theaterShows)
    main.writeI32(cityData.entertainment.theaterNoShowsWeighted)
    main.writeI32(cityData.entertainment.amphitheaterShows)
    main.writeI32(cityData.entertainment.amphitheaterNoShowsWeighted)
    main.writeI32(cityData.entertainment.colosseumShows)
    main.writeI32(cityData.entertainment.colosseumNoShowsWeighted)
    main.writeI32(cityData.entertainment.hippodromeShows)
    main.writeI32(cityData.entertainment.hippodromeNoShowsWeighted)
    main.writeI32(cityData.entertainment.venueNeedingShows)
    main.writeI32(cityData.culture.averageEntertainment)
    main.writeI32(cityData.houses.missing.entertainment)
    main.writeI32(cityData.festival.monthsSinceFestival)
    for (i in 0 until MAX_GODS) {
        main.writeI8(cityData.religion.gods[i].targetHappiness)
    }
    for (i in 0 until MAX_GODS) {
        main.writeI8(cityData.religion.gods[i].happiness)
    }
    for (i in 0 until MAX_GODS) {
        main.writeI8(cityData.religion.gods[i].wrathBolts)
    }
    for (i in 0 until MAX_GODS) {
        main.writeI8(cityData.religion.gods[i].blessingDone)
    }
    for (i in 0 until MAX_GODS) {
        main.writeI8(cityData.religion.gods[i].smallCurseDone)
    }
    for (i in 0 until MAX_GODS) {
        main.writeI8(cityData.religion.gods[i].unused1)
    }
    for (i in 0 until MAX_GODS) {
        main.writeI8(cityData.religion.gods[i].unused2)
    }
    for (i in 0 until MAX_GODS) {
        main.writeI8(cityData.religion.gods[i].unused3)
    }
    for (i in 0 until MAX_GODS) {
        main.writeI32(cityData.religion.gods[i].monthsSinceFestival)
    }
    main.writeI32(cityData.religion.leastHappyGod)
    main.writeI32(cityData.unused.unknown4334)
    main.writeI32(cityData.migration.noImmigrationCause)
    main.writeI32(cityData.sentiment.protesters)
    main.writeI32(cityData.sentiment.criminals)
    main.writeI32(cityData.houses.health)
    main.writeI32(cityData.houses.religion)
    main.writeI32(cityData.houses.education)
    main.writeI32(cityData.houses.entertainment)
    main.writeI32(cityData.figure.rioters)
    main.writeI32(cityData.ratings.selected)
    main.writeI32(cityData.ratings.cultureExplanation)
    main.writeI32(cityData.ratings.prosperityExplanation)
    main.writeI32(cityData.ratings.peaceExplanation)
    main.writeI32(cityData.ratings.favorExplanation)
    main.writeI32(cityData.emperor.playerRank)
    main.writeI32(cityData.emperor.personalSavings)
    for (i in 0 until 2) {
        main.writeI32(cityData.unused.unknown4374[i])
    }
    main.writeI32(cityData.finance.lastYear.income.donated)
    main.writeI32(cityData.finance.thisYear.income.donated)
    main.writeI32(cityData.emperor.donateAmount)
    for (i in 0 until 10) {
        main.writeI16(cityData.building.workingDockIds[i])
    }
    for (i in 0 until 3) {
        main.writeI16(cityData.unused.unknown439c[i])
    }
    main.writeI16(cityData.figure.animals)
    main.writeI16(cityData.trade.numSeaRoutes)
    main.writeI16(cityData.trade.numLandRoutes)
    main.writeI16(cityData.trade.seaTradeProblemDuration)
    main.writeI16(cityData.trade.landTradeProblemDuration)
    main.writeI16(cityData.building.workingDocks)
    main.writeI16(cityData.building.senatePlaced)
    main.writeI16(cityData.building.workingWharfs)
    for (i in 0 until 2) {
        main.writeI8(cityData.unused.padding43b2[i])
    }
    main.writeI16(cityData.finance.stolenThisYear)
    main.writeI16(cityData.finance.stolenLastYear)
    main.writeI32(cityData.trade.dockerImportResource)
    main.writeI32(cityData.trade.dockerExportResource)
    main.writeI32(cityData.emperor.debtState)
    main.writeI32(cityData.emperor.monthsInDebt)
    main.writeI32(cityData.finance.cheatedMoney)
    main.writeI8(cityData.building.barracksX)
    main.writeI8(cityData.building.barracksY)
    main.writeI16(cityData.building.barracksGridOffset)
    main.writeI32(cityData.building.barracksBuildingId)
    main.writeI32(cityData.building.barracksPlaced)
    for (i in 0 until 5) {
        main.writeI32(cityData.unused.unknown43d8[i])
    }
    main.writeI32(cityData.population.lostTroopRequest)
    main.writeI32(cityData.unused.unknown43f0)
    main.writeI32(cityData.mission.hasWon)
    main.writeI32(cityData.mission.continueMonthsLeft)
    main.writeI32(cityData.mission.continueMonthsChosen)
    main.writeI32(cityData.finance.wageRatePaidThisYear)
    main.writeI32(cityData.finance.thisYear.expenses.tribute)
    main.writeI32(cityData.finance.lastYear.expenses.tribute)
    main.writeI32(cityData.finance.tributeNotPaidLastYear)
    main.writeI32(cityData.finance.tributeNotPaidTotalYears)
    main.writeI32(cityData.festival.selected.god)
    main.writeI32(cityData.festival.selected.size)
    main.writeI32(cityData.festival.planned.size)
    main.writeI32(cityData.festival.planned.monthsToGo)
    main.writeI32(cityData.festival.planned.god)
    main.writeI32(cityData.festival.smallCost)
    main.writeI32(cityData.festival.largeCost)
    main.writeI32(cityData.festival.grandCost)
    main.writeI32(cityData.festival.grandWine)
    main.writeI32(cityData.festival.notEnoughWine)
    main.writeI32(cityData.culture.averageReligion)
    main.writeI32(cityData.culture.averageEducation)
    main.writeI32(cityData.culture.averageHealth)
    main.writeI32(cityData.culture.religionCoverage)
    main.writeI32(cityData.festival.firstFestivalEffectMonths)
    main.writeI32(cityData.festival.secondFestivalEffectMonths)
    main.writeI32(cityData.unused.unused4454)
    main.writeI32(cityData.sentiment.unemployment)
    main.writeI32(cityData.sentiment.previousValue)
    main.writeI32(cityData.sentiment.messageDelay)
    main.writeI32(cityData.sentiment.lowMoodCause)
    main.writeI32(cityData.figure.securityBreachDuration)
    for (i in 0 until 4) {
        main.writeI32(cityData.unused.unknown446c[i])
    }
    main.writeI32(cityData.emperor.selectedGiftSize)
    main.writeI32(cityData.emperor.monthsSinceGift)
    main.writeI32(cityData.emperor.giftOverdosePenalty)
    main.writeI32(cityData.unused.unused4488)
    main.writeI32(cityData.emperor.gifts[GIFT_MODEST].id)
    main.writeI32(cityData.emperor.gifts[GIFT_GENEROUS].id)
    main.writeI32(cityData.emperor.gifts[GIFT_LAVISH].id)
    main.writeI32(cityData.emperor.gifts[GIFT_MODEST].cost)
    main.writeI32(cityData.emperor.gifts[GIFT_GENEROUS].cost)
    main.writeI32(cityData.emperor.gifts[GIFT_LAVISH].cost)
    main.writeI32(cityData.ratings.favorSalaryPenalty)
    main.writeI32(cityData.ratings.favorMilestonePenalty)
    main.writeI32(cityData.ratings.favorIgnoredRequestPenalty)
    main.writeI32(cityData.ratings.favorLastYear)
    main.writeI32(cityData.ratings.favorChange)
    main.writeI32(cityData.military.nativeAttackDuration)
    main.writeI32(cityData.unused.unusedNativeForceAttack)
    main.writeI32(cityData.building.missionPostOperational)
    main.writeI32(cityData.building.mainNativeMeeting.x)
    main.writeI32(cityData.building.mainNativeMeeting.y)
    main.writeI32(cityData.finance.wageRatePaidLastYear)
    main.writeI32(cityData.resource.foodNeededPerMonth)
    main.writeI32(cityData.resource.granaries.understaffed)
    main.writeI32(cityData.resource.granaries.notOperating)
    main.writeI32(cityData.resource.granaries.notOperatingWithFood)
    for (i in 0 until 2) {
        main.writeI32(cityData.unused.unused44e0[i])
    }
    main.writeI32(cityData.religion.venusCurseActive)
    main.writeI32(cityData.unused.unused44ec)
    main.writeI32(cityData.religion.neptuneDoubleTradeActive)
    main.writeI32(cityData.religion.marsSpiritPower)
    main.writeI32(cityData.unused.unused44f8)
    main.writeI32(cityData.religion.angryMessageDelay)
    main.writeI32(cityData.resource.foodConsumedLastMonth)
    main.writeI32(cityData.resource.foodProducedLastMonth)
    main.writeI32(cityData.resource.foodProducedThisMonth)
    main.writeI32(cityData.ratings.peaceRiotCause)
    main.writeI32(cityData.finance.estimatedTaxIncome)
    main.writeI32(cityData.mission.tutorialSenateBuilt)
    main.writeI8(cityData.building.distributionCenterX)
    main.writeI8(cityData.building.distributionCenterY)
    main.writeI16(cityData.building.distributionCenterGridOffset)
    main.writeI32(cityData.building.distributionCenterBuildingId)
    main.writeI32(cityData.building.distributionCenterPlaced)
    for (i in 0 until 11) {
        main.writeI32(cityData.unused.unused4524[i])
    }
    main.writeI32(cityData.building.shipyardBoatsRequested)
    main.writeI32(cityData.figure.enemies)
    main.writeI32(cityData.sentiment.wages)
    main.writeI32(cityData.population.peopleInTents)
    main.writeI32(cityData.population.peopleInLargeInsulaAndAbove)
    main.writeI32(cityData.figure.imperialSoldiers)
    main.writeI32(cityData.emperor.invasion.durationDayCountdown)
    main.writeI32(cityData.emperor.invasion.warningsGiven)
    main.writeI32(cityData.emperor.invasion.daysUntilInvasion)
    main.writeI32(cityData.emperor.invasion.retreatMessageShown)
    main.writeI32(cityData.ratings.peaceDestroyedBuildings)
    main.writeI32(cityData.ratings.peaceYearsOfPeace)
    main.writeU8(cityData.distantBattle.city)
    main.writeU8(cityData.distantBattle.enemyStrength)
    main.writeU8(cityData.distantBattle.romanStrength)
    main.writeI8(cityData.distantBattle.monthsUntilBattle)
    main.writeI8(cityData.distantBattle.romanMonthsToTravelBack)
    main.writeI8(cityData.distantBattle.romanMonthsToTravelForth)
    main.writeI8(cityData.distantBattle.cityForeignMonthsLeft)
    main.writeI8(cityData.building.triumphalArchesAvailable)
    main.writeI8(cityData.distantBattle.totalCount)
    main.writeI8(cityData.distantBattle.wonCount)
    main.writeI8(cityData.distantBattle.enemyMonthsTraveled)
    main.writeI8(cityData.distantBattle.romanMonthsTraveled)
    main.writeU8(cityData.military.totalLegions)
    main.writeU8(cityData.military.empireServiceLegions)
    main.writeU8(cityData.unused.unknown458e)
    main.writeU8(cityData.military.totalSoldiers)
    main.writeI8(cityData.building.triumphalArchesPlaced)
    main.writeI8(cityData.sound.dieCitizen)
    main.writeI8(cityData.sound.dieSoldier)
    main.writeI8(cityData.sound.shootArrow)
    main.writeI32(cityData.building.tradeCenterBuildingId)
    main.writeI32(cityData.figure.soldiers)
    main.writeI8(cityData.sound.hitSoldier)
    main.writeI8(cityData.sound.hitSpear)
    main.writeI8(cityData.sound.hitClub)
    main.writeI8(cityData.sound.marchEnemy)
    main.writeI8(cityData.sound.marchHorse)
    main.writeI8(cityData.sound.hitElephant)
    main.writeI8(cityData.sound.hitAxe)
    main.writeI8(cityData.sound.hitWolf)
    main.writeI8(cityData.sound.marchWolf)
    for (i in 0 until 6) {
        main.writeI8(cityData.unused.unused45a5[i])
    }
    main.writeI8(cityData.sentiment.includeTents)
    main.writeI32(cityData.emperor.invasion.count)
    main.writeI32(cityData.emperor.invasion.size)
    main.writeI32(cityData.emperor.invasion.soldiersKilled)
    main.writeI32(cityData.military.legionaryLegions)
    main.writeI32(cityData.population.highestEver)
    main.writeI32(cityData.finance.estimatedWages)
    main.writeI32(cityData.resource.wineTypesAvailable)
    main.writeI32(cityData.ratings.prosperityMax)
    for (i in 0 until 10) {
        main.writeI32(cityData.map.largestRoadNetworks[i].id)
        main.writeI32(cityData.map.largestRoadNetworks[i].size)
    }
    main.writeI32(cityData.houses.missing.secondWine)
    main.writeI32(cityData.religion.neptuneSankShips)
    main.writeI32(cityData.entertainment.hippodromeHasRace)
    main.writeI32(cityData.entertainment.hippodromeMessageShown)
    main.writeI32(cityData.entertainment.colosseumMessageShown)
    main.writeI32(cityData.migration.emigrationMessageShown)
    main.writeI32(cityData.mission.firedMessageShown)
    main.writeI32(cityData.mission.victoryMessageShown)
    main.writeI32(cityData.mission.startSavedGameWritten)
    main.writeI32(cityData.mission.tutorialFireMessageShown)
    main.writeI32(cityData.mission.tutorialDiseaseMessageShown)
    main.writeI32(cityData.figure.attackingNatives)
    for (i in 0 until 232) {
        main.writeI8(cityData.unused.unknown464c[i])
    }
}

/**
 * Посрочно десериализует все поля [cityData] из буфера `main`
 * (`load_main_data`, `data.c:529–1004`).
 *
 * Static-хелпер C (`data.c:529`) — `private fun`. Зеркальный
 * [saveMainData]: те же буферы, те же поля, тот же порядок. Единственное
 * отличие C, сохранённое в порте: `unknown_00a7` читается раньше
 * `unknown_00a6` (`data.c:538–539` — порядок чтений load-функции, в отличие
 * от порядка записей save-функции `data.c:61–62`).
 *
 * Дефект буфера (D9): [Buffer] — заглушка (все методы no-op / 0), поэтому
 * загрузка пока ничего не читает; побайтовая совместимость сейва заработает
 * только при переносе `core/buffer.c`.
 *
 * @param main Буфер для чтения main-данных
 */
private fun loadMainData(main: Buffer) {
    main.readRaw(cityData.unused.otherPlayer, 18068)
    cityData.unused.unknown00a0 = main.readI8()
    cityData.unused.unknown00a1 = main.readI8()
    cityData.unused.unknown00a2 = main.readI8()
    cityData.unused.unknown00a3 = main.readI8()
    cityData.unused.unknown00a4 = main.readI8()
    cityData.building.unknownValue = main.readI8()
    cityData.unused.unknown00a7 = main.readI8()
    cityData.unused.unknown00a6 = main.readI8()
    cityData.finance.taxPercentage = main.readI32()
    cityData.finance.treasury = main.readI32()
    cityData.sentiment.value = main.readI32()
    cityData.health.targetValue = main.readI32()
    cityData.health.value = main.readI32()
    cityData.health.numHospitalWorkers = main.readI32()
    cityData.unused.unknown00c0 = main.readI32()
    cityData.population.population = main.readI32()
    cityData.population.populationLastYear = main.readI32()
    cityData.population.schoolAge = main.readI32()
    cityData.population.academyAge = main.readI32()
    cityData.population.totalCapacity = main.readI32()
    cityData.population.roomInHouses = main.readI32()
    for (i in 0 until 2400) {
        cityData.population.monthly.values[i] = main.readI32()
    }
    cityData.population.monthly.nextIndex = main.readI32()
    cityData.population.monthly.count = main.readI32()
    for (i in 0 until 100) {
        cityData.population.atAge[i] = main.readI16()
    }
    for (i in 0 until 20) {
        cityData.population.atLevel[i] = main.readI32()
    }
    cityData.population.yearlyBirths = main.readI32()
    cityData.population.yearlyDeaths = main.readI32()
    cityData.population.lostRemoval = main.readI32()
    cityData.migration.immigrationAmountPerBatch = main.readI32()
    cityData.migration.emigrationAmountPerBatch = main.readI32()
    cityData.migration.emigrationQueueSize = main.readI32()
    cityData.migration.immigrationQueueSize = main.readI32()
    cityData.population.lostHomeless = main.readI32()
    cityData.population.lastChange = main.readI32()
    cityData.population.averagePerYear = main.readI32()
    cityData.population.totalAllYears = main.readI32()
    cityData.population.peopleInTentsShacks = main.readI32()
    cityData.population.peopleInVillasPalaces = main.readI32()
    cityData.population.totalYears = main.readI32()
    cityData.population.yearlyUpdateRequested = main.readI32()
    cityData.population.lastUsedHouseAdd = main.readI32()
    cityData.population.lastUsedHouseRemove = main.readI32()
    cityData.migration.immigratedToday = main.readI32()
    cityData.migration.emigratedToday = main.readI32()
    cityData.migration.refusedImmigrantsToday = main.readI32()
    cityData.migration.percentage = main.readI32()
    cityData.unused.unused27d0 = main.readI32()
    cityData.migration.immigrationDuration = main.readI32()
    cityData.migration.emigrationDuration = main.readI32()
    cityData.migration.newcomers = main.readI32()
    for (i in 0 until 4) {
        cityData.unused.unknown27e0[i] = main.readI32()
    }
    cityData.unused.unknown27f0 = main.readI16()
    cityData.resource.lastUsedWarehouse = main.readI16()
    for (i in 0 until 18) {
        cityData.unused.unknown27f4[i] = main.readI16()
    }
    cityData.map.entryPoint.x = main.readU8()
    cityData.map.entryPoint.y = main.readU8()
    cityData.map.entryPoint.gridOffset = main.readI16()
    cityData.map.exitPoint.x = main.readU8()
    cityData.map.exitPoint.y = main.readU8()
    cityData.map.exitPoint.gridOffset = main.readI16()
    cityData.building.senateX = main.readU8()
    cityData.building.senateY = main.readU8()
    cityData.building.senateGridOffset = main.readI16()
    cityData.building.senateBuildingId = main.readI32()
    cityData.unused.unknown2828 = main.readI16()
    for (i in 0 until RESOURCE_MAX) {
        cityData.resource.spaceInWarehouses[i] = main.readI16()
    }
    for (i in 0 until RESOURCE_MAX) {
        cityData.resource.storedInWarehouses[i] = main.readI16()
    }
    for (i in 0 until RESOURCE_MAX) {
        cityData.resource.tradeStatus[i] = main.readI16()
    }
    for (i in 0 until RESOURCE_MAX) {
        cityData.resource.exportOver[i] = main.readI16()
    }
    for (i in 0 until RESOURCE_MAX) {
        cityData.resource.mothballed[i] = main.readI16()
    }
    cityData.unused.unused28ca = main.readI16()
    for (i in 0 until RESOURCE_MAX_FOOD) {
        cityData.resource.granaryFoodStored[i] = main.readI32()
    }
    for (i in 0 until 6) {
        cityData.resource.storedInWorkshops[i] = main.readI32()
    }
    for (i in 0 until 6) {
        cityData.resource.spaceInWorkshops[i] = main.readI32()
    }
    cityData.resource.granaryTotalStored = main.readI32()
    cityData.resource.foodTypesAvailable = main.readI32()
    cityData.resource.foodTypesEaten = main.readI32()
    for (i in 0 until 272) {
        cityData.unused.unknown2924[i] = main.readI8()
    }
    for (i in 0 until RESOURCE_MAX) {
        cityData.resource.stockpiled[i] = main.readI32()
    }
    cityData.resource.foodSupplyMonths = main.readI32()
    cityData.resource.granaries.operating = main.readI32()
    cityData.population.percentagePlebs = main.readI32()
    cityData.population.workingAge = main.readI32()
    cityData.labor.workersAvailable = main.readI32()
    for (i in 0 until 10) {
        cityData.labor.categories[i].workersNeeded = main.readI32()
        cityData.labor.categories[i].workersAllocated = main.readI32()
        cityData.labor.categories[i].totalHousesCovered = main.readI32()
        cityData.labor.categories[i].buildings = main.readI32()
        cityData.labor.categories[i].priority = main.readI32()
    }
    cityData.labor.workersEmployed = main.readI32()
    cityData.labor.workersUnemployed = main.readI32()
    cityData.labor.unemploymentPercentage = main.readI32()
    cityData.labor.unemploymentPercentageForSenate = main.readI32()
    cityData.labor.workersNeeded = main.readI32()
    cityData.labor.wages = main.readI32()
    cityData.labor.wagesRome = main.readI32()
    cityData.unused.unknown2b6c = main.readI32()
    cityData.finance.wagesSoFar = main.readI32()
    cityData.finance.thisYear.expenses.wages = main.readI32()
    cityData.finance.lastYear.expenses.wages = main.readI32()
    cityData.taxes.taxedPlebs = main.readI32()
    cityData.taxes.taxedPatricians = main.readI32()
    cityData.taxes.untaxedPlebs = main.readI32()
    cityData.taxes.untaxedPatricians = main.readI32()
    cityData.taxes.percentageTaxedPlebs = main.readI32()
    cityData.taxes.percentageTaxedPatricians = main.readI32()
    cityData.taxes.percentageTaxedPeople = main.readI32()
    cityData.taxes.yearly.collectedPlebs = main.readI32()
    cityData.taxes.yearly.collectedPatricians = main.readI32()
    cityData.taxes.yearly.uncollectedPlebs = main.readI32()
    cityData.taxes.yearly.uncollectedPatricians = main.readI32()
    cityData.finance.thisYear.income.taxes = main.readI32()
    cityData.finance.lastYear.income.taxes = main.readI32()
    cityData.taxes.monthly.collectedPlebs = main.readI32()
    cityData.taxes.monthly.uncollectedPlebs = main.readI32()
    cityData.taxes.monthly.collectedPatricians = main.readI32()
    cityData.taxes.monthly.uncollectedPatricians = main.readI32()
    cityData.finance.thisYear.income.exports = main.readI32()
    cityData.finance.lastYear.income.exports = main.readI32()
    cityData.finance.thisYear.expenses.imports = main.readI32()
    cityData.finance.lastYear.expenses.imports = main.readI32()
    cityData.finance.interestSoFar = main.readI32()
    cityData.finance.lastYear.expenses.interest = main.readI32()
    cityData.finance.thisYear.expenses.interest = main.readI32()
    cityData.finance.lastYear.expenses.sundries = main.readI32()
    cityData.finance.thisYear.expenses.sundries = main.readI32()
    cityData.finance.lastYear.expenses.construction = main.readI32()
    cityData.finance.thisYear.expenses.construction = main.readI32()
    cityData.finance.lastYear.expenses.salary = main.readI32()
    cityData.finance.thisYear.expenses.salary = main.readI32()
    cityData.emperor.salaryAmount = main.readI32()
    cityData.emperor.salaryRank = main.readI32()
    cityData.finance.salarySoFar = main.readI32()
    cityData.finance.lastYear.income.total = main.readI32()
    cityData.finance.thisYear.income.total = main.readI32()
    cityData.finance.lastYear.expenses.total = main.readI32()
    cityData.finance.thisYear.expenses.total = main.readI32()
    cityData.finance.lastYear.netInOut = main.readI32()
    cityData.finance.thisYear.netInOut = main.readI32()
    cityData.finance.lastYear.balance = main.readI32()
    cityData.finance.thisYear.balance = main.readI32()
    for (i in 0 until 1400) {
        cityData.unused.unknown2c20[i] = main.readI32()
    }
    for (i in 0 until 8) {
        cityData.unused.housesRequiringUnknownToEvolve[i] = main.readI32()
    }
    cityData.trade.caravanImportResource = main.readI32()
    cityData.trade.caravanBackupImportResource = main.readI32()
    cityData.ratings.culture = main.readI32()
    cityData.ratings.prosperity = main.readI32()
    cityData.ratings.peace = main.readI32()
    cityData.ratings.favor = main.readI32()
    for (i in 0 until 4) {
        cityData.unused.unknown4238[i] = main.readI32()
    }
    cityData.ratings.prosperityTreasuryLastYear = main.readI32()
    cityData.ratings.culturePoints.theater = main.readI32()
    cityData.ratings.culturePoints.religion = main.readI32()
    cityData.ratings.culturePoints.school = main.readI32()
    cityData.ratings.culturePoints.library = main.readI32()
    cityData.ratings.culturePoints.academy = main.readI32()
    cityData.ratings.peaceNumCriminals = main.readI32()
    cityData.ratings.peaceNumRioters = main.readI32()
    cityData.houses.missing.fountain = main.readI32()
    cityData.houses.missing.well = main.readI32()
    cityData.houses.missing.moreEntertainment = main.readI32()
    cityData.houses.missing.moreEducation = main.readI32()
    cityData.houses.missing.education = main.readI32()
    cityData.houses.requiring.school = main.readI32()
    cityData.houses.requiring.library = main.readI32()
    cityData.unused.unknown4284 = main.readI32()
    cityData.houses.missing.barber = main.readI32()
    cityData.houses.missing.bathhouse = main.readI32()
    cityData.houses.missing.food = main.readI32()
    for (i in 0 until 2) {
        cityData.unused.unknown4294[i] = main.readI32()
    }
    cityData.building.hippodromePlaced = main.readI32()
    cityData.houses.missing.clinic = main.readI32()
    cityData.houses.missing.hospital = main.readI32()
    cityData.houses.requiring.barber = main.readI32()
    cityData.houses.requiring.bathhouse = main.readI32()
    cityData.houses.requiring.clinic = main.readI32()
    cityData.houses.missing.religion = main.readI32()
    cityData.houses.missing.secondReligion = main.readI32()
    cityData.houses.missing.thirdReligion = main.readI32()
    cityData.houses.requiring.religion = main.readI32()
    cityData.entertainment.theaterShows = main.readI32()
    cityData.entertainment.theaterNoShowsWeighted = main.readI32()
    cityData.entertainment.amphitheaterShows = main.readI32()
    cityData.entertainment.amphitheaterNoShowsWeighted = main.readI32()
    cityData.entertainment.colosseumShows = main.readI32()
    cityData.entertainment.colosseumNoShowsWeighted = main.readI32()
    cityData.entertainment.hippodromeShows = main.readI32()
    cityData.entertainment.hippodromeNoShowsWeighted = main.readI32()
    cityData.entertainment.venueNeedingShows = main.readI32()
    cityData.culture.averageEntertainment = main.readI32()
    cityData.houses.missing.entertainment = main.readI32()
    cityData.festival.monthsSinceFestival = main.readI32()
    for (i in 0 until MAX_GODS) {
        cityData.religion.gods[i].targetHappiness = main.readI8()
    }
    for (i in 0 until MAX_GODS) {
        cityData.religion.gods[i].happiness = main.readI8()
    }
    for (i in 0 until MAX_GODS) {
        cityData.religion.gods[i].wrathBolts = main.readI8()
    }
    for (i in 0 until MAX_GODS) {
        cityData.religion.gods[i].blessingDone = main.readI8()
    }
    for (i in 0 until MAX_GODS) {
        cityData.religion.gods[i].smallCurseDone = main.readI8()
    }
    for (i in 0 until MAX_GODS) {
        cityData.religion.gods[i].unused1 = main.readI8()
    }
    for (i in 0 until MAX_GODS) {
        cityData.religion.gods[i].unused2 = main.readI8()
    }
    for (i in 0 until MAX_GODS) {
        cityData.religion.gods[i].unused3 = main.readI8()
    }
    for (i in 0 until MAX_GODS) {
        cityData.religion.gods[i].monthsSinceFestival = main.readI32()
    }
    cityData.religion.leastHappyGod = main.readI32()
    cityData.unused.unknown4334 = main.readI32()
    cityData.migration.noImmigrationCause = main.readI32()
    cityData.sentiment.protesters = main.readI32()
    cityData.sentiment.criminals = main.readI32()
    cityData.houses.health = main.readI32()
    cityData.houses.religion = main.readI32()
    cityData.houses.education = main.readI32()
    cityData.houses.entertainment = main.readI32()
    cityData.figure.rioters = main.readI32()
    cityData.ratings.selected = main.readI32()
    cityData.ratings.cultureExplanation = main.readI32()
    cityData.ratings.prosperityExplanation = main.readI32()
    cityData.ratings.peaceExplanation = main.readI32()
    cityData.ratings.favorExplanation = main.readI32()
    cityData.emperor.playerRank = main.readI32()
    cityData.emperor.personalSavings = main.readI32()
    for (i in 0 until 2) {
        cityData.unused.unknown4374[i] = main.readI32()
    }
    cityData.finance.lastYear.income.donated = main.readI32()
    cityData.finance.thisYear.income.donated = main.readI32()
    cityData.emperor.donateAmount = main.readI32()
    for (i in 0 until 10) {
        cityData.building.workingDockIds[i] = main.readI16()
    }
    for (i in 0 until 3) {
        cityData.unused.unknown439c[i] = main.readI16()
    }
    cityData.figure.animals = main.readI16()
    cityData.trade.numSeaRoutes = main.readI16()
    cityData.trade.numLandRoutes = main.readI16()
    cityData.trade.seaTradeProblemDuration = main.readI16()
    cityData.trade.landTradeProblemDuration = main.readI16()
    cityData.building.workingDocks = main.readI16()
    cityData.building.senatePlaced = main.readI16()
    cityData.building.workingWharfs = main.readI16()
    for (i in 0 until 2) {
        cityData.unused.padding43b2[i] = main.readI8()
    }
    cityData.finance.stolenThisYear = main.readI16()
    cityData.finance.stolenLastYear = main.readI16()
    cityData.trade.dockerImportResource = main.readI32()
    cityData.trade.dockerExportResource = main.readI32()
    cityData.emperor.debtState = main.readI32()
    cityData.emperor.monthsInDebt = main.readI32()
    cityData.finance.cheatedMoney = main.readI32()
    cityData.building.barracksX = main.readI8()
    cityData.building.barracksY = main.readI8()
    cityData.building.barracksGridOffset = main.readI16()
    cityData.building.barracksBuildingId = main.readI32()
    cityData.building.barracksPlaced = main.readI32()
    for (i in 0 until 5) {
        cityData.unused.unknown43d8[i] = main.readI32()
    }
    cityData.population.lostTroopRequest = main.readI32()
    cityData.unused.unknown43f0 = main.readI32()
    cityData.mission.hasWon = main.readI32()
    cityData.mission.continueMonthsLeft = main.readI32()
    cityData.mission.continueMonthsChosen = main.readI32()
    cityData.finance.wageRatePaidThisYear = main.readI32()
    cityData.finance.thisYear.expenses.tribute = main.readI32()
    cityData.finance.lastYear.expenses.tribute = main.readI32()
    cityData.finance.tributeNotPaidLastYear = main.readI32()
    cityData.finance.tributeNotPaidTotalYears = main.readI32()
    cityData.festival.selected.god = main.readI32()
    cityData.festival.selected.size = main.readI32()
    cityData.festival.planned.size = main.readI32()
    cityData.festival.planned.monthsToGo = main.readI32()
    cityData.festival.planned.god = main.readI32()
    cityData.festival.smallCost = main.readI32()
    cityData.festival.largeCost = main.readI32()
    cityData.festival.grandCost = main.readI32()
    cityData.festival.grandWine = main.readI32()
    cityData.festival.notEnoughWine = main.readI32()
    cityData.culture.averageReligion = main.readI32()
    cityData.culture.averageEducation = main.readI32()
    cityData.culture.averageHealth = main.readI32()
    cityData.culture.religionCoverage = main.readI32()
    cityData.festival.firstFestivalEffectMonths = main.readI32()
    cityData.festival.secondFestivalEffectMonths = main.readI32()
    cityData.unused.unused4454 = main.readI32()
    cityData.sentiment.unemployment = main.readI32()
    cityData.sentiment.previousValue = main.readI32()
    cityData.sentiment.messageDelay = main.readI32()
    cityData.sentiment.lowMoodCause = main.readI32()
    cityData.figure.securityBreachDuration = main.readI32()
    for (i in 0 until 4) {
        cityData.unused.unknown446c[i] = main.readI32()
    }
    cityData.emperor.selectedGiftSize = main.readI32()
    cityData.emperor.monthsSinceGift = main.readI32()
    cityData.emperor.giftOverdosePenalty = main.readI32()
    cityData.unused.unused4488 = main.readI32()
    cityData.emperor.gifts[GIFT_MODEST].id = main.readI32()
    cityData.emperor.gifts[GIFT_GENEROUS].id = main.readI32()
    cityData.emperor.gifts[GIFT_LAVISH].id = main.readI32()
    cityData.emperor.gifts[GIFT_MODEST].cost = main.readI32()
    cityData.emperor.gifts[GIFT_GENEROUS].cost = main.readI32()
    cityData.emperor.gifts[GIFT_LAVISH].cost = main.readI32()
    cityData.ratings.favorSalaryPenalty = main.readI32()
    cityData.ratings.favorMilestonePenalty = main.readI32()
    cityData.ratings.favorIgnoredRequestPenalty = main.readI32()
    cityData.ratings.favorLastYear = main.readI32()
    cityData.ratings.favorChange = main.readI32()
    cityData.military.nativeAttackDuration = main.readI32()
    cityData.unused.unusedNativeForceAttack = main.readI32()
    cityData.building.missionPostOperational = main.readI32()
    cityData.building.mainNativeMeeting.x = main.readI32()
    cityData.building.mainNativeMeeting.y = main.readI32()
    cityData.finance.wageRatePaidLastYear = main.readI32()
    cityData.resource.foodNeededPerMonth = main.readI32()
    cityData.resource.granaries.understaffed = main.readI32()
    cityData.resource.granaries.notOperating = main.readI32()
    cityData.resource.granaries.notOperatingWithFood = main.readI32()
    for (i in 0 until 2) {
        cityData.unused.unused44e0[i] = main.readI32()
    }
    cityData.religion.venusCurseActive = main.readI32()
    cityData.unused.unused44ec = main.readI32()
    cityData.religion.neptuneDoubleTradeActive = main.readI32()
    cityData.religion.marsSpiritPower = main.readI32()
    cityData.unused.unused44f8 = main.readI32()
    cityData.religion.angryMessageDelay = main.readI32()
    cityData.resource.foodConsumedLastMonth = main.readI32()
    cityData.resource.foodProducedLastMonth = main.readI32()
    cityData.resource.foodProducedThisMonth = main.readI32()
    cityData.ratings.peaceRiotCause = main.readI32()
    cityData.finance.estimatedTaxIncome = main.readI32()
    cityData.mission.tutorialSenateBuilt = main.readI32()
    cityData.building.distributionCenterX = main.readI8()
    cityData.building.distributionCenterY = main.readI8()
    cityData.building.distributionCenterGridOffset = main.readI16()
    cityData.building.distributionCenterBuildingId = main.readI32()
    cityData.building.distributionCenterPlaced = main.readI32()
    for (i in 0 until 11) {
        cityData.unused.unused4524[i] = main.readI32()
    }
    cityData.building.shipyardBoatsRequested = main.readI32()
    cityData.figure.enemies = main.readI32()
    cityData.sentiment.wages = main.readI32()
    cityData.population.peopleInTents = main.readI32()
    cityData.population.peopleInLargeInsulaAndAbove = main.readI32()
    cityData.figure.imperialSoldiers = main.readI32()
    cityData.emperor.invasion.durationDayCountdown = main.readI32()
    cityData.emperor.invasion.warningsGiven = main.readI32()
    cityData.emperor.invasion.daysUntilInvasion = main.readI32()
    cityData.emperor.invasion.retreatMessageShown = main.readI32()
    cityData.ratings.peaceDestroyedBuildings = main.readI32()
    cityData.ratings.peaceYearsOfPeace = main.readI32()
    cityData.distantBattle.city = main.readU8()
    cityData.distantBattle.enemyStrength = main.readU8()
    cityData.distantBattle.romanStrength = main.readU8()
    cityData.distantBattle.monthsUntilBattle = main.readI8()
    cityData.distantBattle.romanMonthsToTravelBack = main.readI8()
    cityData.distantBattle.romanMonthsToTravelForth = main.readI8()
    cityData.distantBattle.cityForeignMonthsLeft = main.readI8()
    cityData.building.triumphalArchesAvailable = main.readI8()
    cityData.distantBattle.totalCount = main.readI8()
    cityData.distantBattle.wonCount = main.readI8()
    cityData.distantBattle.enemyMonthsTraveled = main.readI8()
    cityData.distantBattle.romanMonthsTraveled = main.readI8()
    cityData.military.totalLegions = main.readU8()
    cityData.military.empireServiceLegions = main.readU8()
    cityData.unused.unknown458e = main.readU8()
    cityData.military.totalSoldiers = main.readU8()
    cityData.building.triumphalArchesPlaced = main.readI8()
    cityData.sound.dieCitizen = main.readI8()
    cityData.sound.dieSoldier = main.readI8()
    cityData.sound.shootArrow = main.readI8()
    cityData.building.tradeCenterBuildingId = main.readI32()
    cityData.figure.soldiers = main.readI32()
    cityData.sound.hitSoldier = main.readI8()
    cityData.sound.hitSpear = main.readI8()
    cityData.sound.hitClub = main.readI8()
    cityData.sound.marchEnemy = main.readI8()
    cityData.sound.marchHorse = main.readI8()
    cityData.sound.hitElephant = main.readI8()
    cityData.sound.hitAxe = main.readI8()
    cityData.sound.hitWolf = main.readI8()
    cityData.sound.marchWolf = main.readI8()
    for (i in 0 until 6) {
        cityData.unused.unused45a5[i] = main.readI8()
    }
    cityData.sentiment.includeTents = main.readI8()
    cityData.emperor.invasion.count = main.readI32()
    cityData.emperor.invasion.size = main.readI32()
    cityData.emperor.invasion.soldiersKilled = main.readI32()
    cityData.military.legionaryLegions = main.readI32()
    cityData.population.highestEver = main.readI32()
    cityData.finance.estimatedWages = main.readI32()
    cityData.resource.wineTypesAvailable = main.readI32()
    cityData.ratings.prosperityMax = main.readI32()
    for (i in 0 until 10) {
        cityData.map.largestRoadNetworks[i].id = main.readI32()
        cityData.map.largestRoadNetworks[i].size = main.readI32()
    }
    cityData.houses.missing.secondWine = main.readI32()
    cityData.religion.neptuneSankShips = main.readI32()
    cityData.entertainment.hippodromeHasRace = main.readI32()
    cityData.entertainment.hippodromeMessageShown = main.readI32()
    cityData.entertainment.colosseumMessageShown = main.readI32()
    cityData.migration.emigrationMessageShown = main.readI32()
    cityData.mission.firedMessageShown = main.readI32()
    cityData.mission.victoryMessageShown = main.readI32()
    cityData.mission.startSavedGameWritten = main.readI32()
    cityData.mission.tutorialFireMessageShown = main.readI32()
    cityData.mission.tutorialDiseaseMessageShown = main.readI32()
    cityData.figure.attackingNatives = main.readI32()
    for (i in 0 until 232) {
        cityData.unused.unknown464c[i] = main.readI8()
    }
}

/**
 * Сериализует entry/exit-флаги города (`save_entry_exit`, `data.c:1006–1015`).
 *
 * Static-хелпер C (`data.c:1006`) — `private fun`. В буфер `entryExitXy`
 * пишутся координаты `map.entryFlag.x/y` и `map.exitFlag.x/y` (каждое —
 * `writeI32`); в буфер `entryExitGridOffset` — `gridOffset` обоих флагов.
 *
 * Дефект буфера (D9): [Buffer] — заглушка (все методы no-op); побайтовая
 * совместимость сейва заработает при переносе `core/buffer.c`.
 *
 * @param entryExitXy Буфер для записи координат X/Y
 * @param entryExitGridOffset Буфер для записи grid offset
 */
private fun saveEntryExit(entryExitXy: Buffer, entryExitGridOffset: Buffer) {
    entryExitXy.writeI32(cityData.map.entryFlag.x)
    entryExitXy.writeI32(cityData.map.entryFlag.y)
    entryExitXy.writeI32(cityData.map.exitFlag.x)
    entryExitXy.writeI32(cityData.map.exitFlag.y)

    entryExitGridOffset.writeI32(cityData.map.entryFlag.gridOffset)
    entryExitGridOffset.writeI32(cityData.map.exitFlag.gridOffset)
}

/**
 * Десериализует entry/exit-флаги города (`load_entry_exit`,
 * `data.c:1017–1026`).
 *
 * Static-хелпер C (`data.c:1017`) — `private fun`. Зеркальный
 * [saveEntryExit]: те же буферы, те же поля, тот же порядок.
 *
 * Дефект буфера (D9): [Buffer] — заглушка (все методы no-op / 0); побайтовая
 * совместимость сейва заработает при переносе `core/buffer.c`.
 *
 * @param entryExitXy Буфер для чтения координат X/Y
 * @param entryExitGridOffset Буфер для чтения grid offset
 */
private fun loadEntryExit(entryExitXy: Buffer, entryExitGridOffset: Buffer) {
    cityData.map.entryFlag.x = entryExitXy.readI32()
    cityData.map.entryFlag.y = entryExitXy.readI32()
    cityData.map.exitFlag.x = entryExitXy.readI32()
    cityData.map.exitFlag.y = entryExitXy.readI32()

    cityData.map.entryFlag.gridOffset = entryExitGridOffset.readI32()
    cityData.map.exitFlag.gridOffset = entryExitGridOffset.readI32()
}

/**
 * Сохраняет состояние города в шесть буферов (`city_data_save_state`,
 * `data.c:1028–1040`).
 *
 * Порт публичного сериализатора: сначала main-данные ([saveMainData]), затем
 * по одному значению в буферы `faction` (`unused.factionId`),
 * `factionUnknown` (`unused.factionBytes[0..1]`) и `graphOrder`
 * (`population.graphOrder`, `unused.unknownOrder`), затем entry/exit-флаги
 * ([saveEntryExit]) — в C-порядке `data.c:1031–1039`.
 *
 * Дефект буфера (D9): [Buffer] — заглушка (все методы no-op); побайтовая
 * совместимость сейва заработает при переносе `core/buffer.c`.
 *
 * @param main Буфер main-данных
 * @param faction Буфер идентификатора фракции
 * @param factionUnknown Буфер двух неизвестных байтов фракции
 * @param graphOrder Буфер порядков графа
 * @param entryExitXy Буфер координат entry/exit-флагов
 * @param entryExitGridOffset Буфер grid offset entry/exit-флагов
 */
fun cityDataSaveState(
    main: Buffer,
    faction: Buffer,
    factionUnknown: Buffer,
    graphOrder: Buffer,
    entryExitXy: Buffer,
    entryExitGridOffset: Buffer,
) {
    saveMainData(main)

    faction.writeI32(cityData.unused.factionId)
    factionUnknown.writeI8(cityData.unused.factionBytes[0])
    factionUnknown.writeI8(cityData.unused.factionBytes[1])
    graphOrder.writeI32(cityData.population.graphOrder)
    graphOrder.writeI32(cityData.unused.unknownOrder)

    saveEntryExit(entryExitXy, entryExitGridOffset)
}

/**
 * Загружает состояние города из шести буферов (`city_data_load_state`,
 * `data.c:1042–1054`).
 *
 * Зеркальный [cityDataSaveState]: сначала main-данные ([loadMainData]), затем
 * те же пять значений из буферов `faction`, `factionUnknown` и `graphOrder`,
 * затем entry/exit-флаги ([loadEntryExit]) — в C-порядке `data.c:1045–1053`.
 *
 * Дефект буфера (D9): [Buffer] — заглушка (все методы no-op / 0); побайтовая
 * совместимость сейва заработает при переносе `core/buffer.c`.
 *
 * @param main Буфер main-данных
 * @param faction Буфер идентификатора фракции
 * @param factionUnknown Буфер двух неизвестных байтов фракции
 * @param graphOrder Буфер порядков графа
 * @param entryExitXy Буфер координат entry/exit-флагов
 * @param entryExitGridOffset Буфер grid offset entry/exit-флагов
 */
fun cityDataLoadState(
    main: Buffer,
    faction: Buffer,
    factionUnknown: Buffer,
    graphOrder: Buffer,
    entryExitXy: Buffer,
    entryExitGridOffset: Buffer,
) {
    loadMainData(main)

    cityData.unused.factionId = faction.readI32()
    cityData.unused.factionBytes[0] = factionUnknown.readI8()
    cityData.unused.factionBytes[1] = factionUnknown.readI8()
    cityData.population.graphOrder = graphOrder.readI32()
    cityData.unused.unknownOrder = graphOrder.readI32()

    loadEntryExit(entryExitXy, entryExitGridOffset)
}