package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.RESOURCE_MAX
import com.bsl90.exp.julius.game.RESOURCE_MAX_FOOD
import com.bsl90.exp.julius.map.MapPoint
import com.bsl90.exp.julius.map.MapTile

/**
 * Приватные данные города — порт C-модуля `city/data_private.c`
 * (+ описание структуры в `city/data_private.h`).
 *
 * В C здесь единственное определение глобальной переменной
 * `struct city_data_t city_data;` (`city/data_private.c:3`) — extern-глобал,
 * общий для всех модулей `city`. Структура `city_data_t` описана в
 * `city/data_private.h:25–426` и содержит 24 подструктуры (`building`,
 * `figure`, `houses`, `emperor`, `finance`, `population`, …) плюс typedef
 * [GodStatus] (`data_private.h:13–23`).
 *
 * Порядок объявлений — C-порядок: [GodStatus] → 24 класса подструктур
 * ([CityDataBuilding] → … → [CityDataUnused]) → [CityData] → глобал
 * [cityData]. Вложенные анонимные C-структуры — вложенные `data class`-ы
 * родителя (прецедент [HouseDemands.Missing]); исключение — `houses`: тип
 * `house_demands` имеет typedef и перенесён как [HouseDemands].
 *
 * Правило «Int везде»: `int8_t`/`uint8_t`/`int16_t`/`int32_t` не эмулируются.
 * Массивы скаляров — `IntArray(N)`, массивы структур — `Array<T>(N) { T() }`
 * с точными размерами C. Нулевые дефолты полей = memset-0 `city_data_init`
 * (`city/data.c`, не перенесён); реальная инициализация и save/load
 * (`core/buffer.c`) не перенесены.
 *
 * Зависимости: [MapPoint]/[MapTile] (`map/point.h`), [HouseDemands]
 * (`city/houses.h`), [EmperorGift] (`city/emperor.h`), [FinanceOverview]
 * (`city/finance.h`), [LaborCategoryData] (`city/labor.h`), `RESOURCE_MAX`
 * (`game/resource.h`), `RESOURCE_MAX_FOOD` (`game/resource.h`).
 */

/**
 * Статус бога — порт typedef-структуры `god_status` из
 * `city/data_private.h:13–23` (9 полей в C-порядке).
 *
 * Используется подструктурой [CityDataReligion] (`gods[5]`). Поля
 * `unused1..3` сохраняют C-имена — это поля памяти (остатки байтов сейва),
 * а не пометки «не реализовано».
 *
 * @property happiness C `int8_t happiness` — текущее настроение бога
 * @property targetHappiness C `int8_t target_happiness` — целевое настроение
 * @property wrathBolts C `int8_t wrath_bolts` — счётчик гневных ударов
 * @property blessingDone C `int8_t blessing_done` — флаг «благословение выслано»
 * @property smallCurseDone C `int8_t small_curse_done` — флаг «малая порча наслана»
 * @property monthsSinceFestival C `int32_t months_since_festival` — месяцев с фестиваля
 * @property unused1 C `int8_t unused1` — поле памяти (unused1)
 * @property unused2 C `int8_t unused2` — поле памяти (unused2)
 * @property unused3 C `int8_t unused3` — поле памяти (unused3)
 */
data class GodStatus(
    /** C `int8_t happiness` — текущее настроение бога. */
    var happiness: Int = 0,

    /** C `int8_t target_happiness` — целевое настроение бога. */
    var targetHappiness: Int = 0,

    /** C `int8_t wrath_bolts` — счётчик гневных ударов. */
    var wrathBolts: Int = 0,

    /** C `int8_t blessing_done` — флаг «благословение выслано». */
    var blessingDone: Int = 0,

    /** C `int8_t small_curse_done` — флаг «малая порча наслана». */
    var smallCurseDone: Int = 0,

    /** C `int32_t months_since_festival` — месяцев с фестиваля. */
    var monthsSinceFestival: Int = 0,

    /** C `int8_t unused1` — поле памяти (unused1). */
    var unused1: Int = 0,

    /** C `int8_t unused2` — поле памяти (unused2). */
    var unused2: Int = 0,

    /** C `int8_t unused3` — поле памяти (unused3). */
    var unused3: Int = 0,
)

/**
 * Подструктура `building` глобальной [CityData] — порт анонимной структуры
 * `city_data_t.building` из `city/data_private.h:26–53` (26 полей в C-порядке).
 *
 * Заполняется модулем `city/buildings.c` (change 031): сенат, казармы,
 * распределительный и торговый центры, причалы, доки, триумфальные арки.
 * Нулевые дефолты = memset-0 `city_data_init`.
 *
 * @property senatePlaced C `int16_t senate_placed` — флаг «сенат построен»
 * @property senateX C `uint8_t senate_x` — координата X сената
 * @property senateY C `uint8_t senate_y` — координата Y сената
 * @property senateGridOffset C `int16_t senate_grid_offset` — grid offset сената
 * @property senateBuildingId C `int32_t senate_building_id` — id здания сената
 * @property hippodromePlaced C `int32_t hippodrome_placed` — флаг «ипподром построен»
 * @property barracksX C `int8_t barracks_x` — координата X казарм
 * @property barracksY C `int8_t barracks_y` — координата Y казарм
 * @property barracksGridOffset C `int16_t barracks_grid_offset` — grid offset казарм
 * @property barracksBuildingId C `int32_t barracks_building_id` — id здания казарм
 * @property barracksPlaced C `int32_t barracks_placed` — флаг «казармы построены»
 *   (выставляет внешний код, не `city_buildings_add_barracks`)
 * @property distributionCenterX C `int8_t distribution_center_x` — координата X центра
 * @property distributionCenterY C `int8_t distribution_center_y` — координата Y центра
 * @property distributionCenterGridOffset C `int16_t distribution_center_grid_offset` —
 *   grid offset распределительного центра
 * @property distributionCenterBuildingId C `int32_t distribution_center_building_id` —
 *   id здания распределительного центра
 * @property distributionCenterPlaced C `int32_t distribution_center_placed` — флаг
 *   «распределительный центр построен»
 * @property tradeCenterBuildingId C `int32_t trade_center_building_id` — id здания
 *   торгового центра
 * @property triumphalArchesAvailable C `int8_t triumphal_arches_available` — счётчик
 *   заработанных триумфальных арок
 * @property triumphalArchesPlaced C `int8_t triumphal_arches_placed` — счётчик
 *   построенных триумфальных арок
 * @property workingWharfs C `int16_t working_wharfs` — счётчик работающих причалов
 * @property shipyardBoatsRequested C `int32_t shipyard_boats_requested` — счётчик
 *   запрошенных лодок верфей
 * @property workingDocks C `int16_t working_docks` — счётчик работающих доков
 * @property workingDockIds C `int16_t working_dock_ids[10]` — id работающих доков
 * @property missionPostOperational C `int32_t mission_post_operational` — флаг
 *   работающего миссионерского поста
 * @property mainNativeMeeting C `map_point main_native_meeting` — центр туземного
 *   собрания
 * @property unknownValue C `int8_t unknown_value` — неизвестное значение (читается
 *   `buildingCreate` при создании здания)
 */
data class CityDataBuilding(
    var senatePlaced: Int = 0,
    var senateX: Int = 0,
    var senateY: Int = 0,
    var senateGridOffset: Int = 0,
    var senateBuildingId: Int = 0,
    var hippodromePlaced: Int = 0,
    var barracksX: Int = 0,
    var barracksY: Int = 0,
    var barracksGridOffset: Int = 0,
    var barracksBuildingId: Int = 0,
    var barracksPlaced: Int = 0,
    var distributionCenterX: Int = 0,
    var distributionCenterY: Int = 0,
    var distributionCenterGridOffset: Int = 0,
    var distributionCenterBuildingId: Int = 0,
    var distributionCenterPlaced: Int = 0,
    var tradeCenterBuildingId: Int = 0,
    var triumphalArchesAvailable: Int = 0,
    var triumphalArchesPlaced: Int = 0,
    var workingWharfs: Int = 0,
    var shipyardBoatsRequested: Int = 0,
    var workingDocks: Int = 0,
    var workingDockIds: IntArray = IntArray(10),
    var missionPostOperational: Int = 0,
    var mainNativeMeeting: MapPoint = MapPoint(),
    var unknownValue: Int = 0,
)

/**
 * Подструктура `figure` глобальной [CityData] — порт анонимной структуры
 * `city_data_t.figure` из `city/data_private.h:54–62` (7 полей в C-порядке).
 *
 * Счётчики фигур города (животные, атакующие туземцы, враги, солдаты,
 * бунтовщики). Нулевые дефолты = memset-0 `city_data_init`.
 *
 * @property animals C `int16_t animals` — число животных
 * @property attackingNatives C `int32_t attacking_natives` — атакующие туземцы
 * @property enemies C `int32_t enemies` — враги
 * @property imperialSoldiers C `int32_t imperial_soldiers` — имперские солдаты
 * @property rioters C `int32_t rioters` — бунтовщики
 * @property soldiers C `int32_t soldiers` — солдаты
 * @property securityBreachDuration C `int32_t security_breach_duration` —
 *   длительность нарушения порядка
 */
data class CityDataFigure(
    /** C `int16_t animals` — число животных. */
    var animals: Int = 0,

    /** C `int32_t attacking_natives` — атакующие туземцы. */
    var attackingNatives: Int = 0,

    /** C `int32_t enemies` — враги. */
    var enemies: Int = 0,

    /** C `int32_t imperial_soldiers` — имперские солдаты. */
    var imperialSoldiers: Int = 0,

    /** C `int32_t rioters` — бунтовщики. */
    var rioters: Int = 0,

    /** C `int32_t soldiers` — солдаты. */
    var soldiers: Int = 0,

    /** C `int32_t security_breach_duration` — длительность нарушения порядка. */
    var securityBreachDuration: Int = 0,
)

// Подструктура `houses` (`city/data_private.h:63`) — тип `house_demands`
// имеет typedef и перенесён как [HouseDemands] (`city/Houses.kt`); поле
// [CityData.houses] использует его как есть.

/**
 * Подструктура `emperor` глобальной [CityData] — порт анонимной структуры
 * `city_data_t.emperor` из `city/data_private.h:64–87` (11 полей + `gifts[3]`
 * + вложенная [Invasion] в C-порядке).
 *
 * Подарки императора, долги, ранг и жалованье. Заполняется модулем
 * `city/emperor.c` (не перенесён).
 *
 * Ловушка `copy()`: [gifts] — массив `data class`-ов; копия класса
 * отвязывается от ячеек массива (правило type-mapping.md).
 *
 * @property gifts C `emperor_gift gifts[3]` — подарки (малый/щедрый/роскошный)
 * @property selectedGiftSize C `int32_t selected_gift_size` — размер выбранного подарка
 * @property monthsSinceGift C `int32_t months_since_gift` — месяцев с последнего подарка
 * @property giftOverdosePenalty C `int32_t gift_overdose_penalty` — штраф за передозировку подарками
 * @property debtState C `int32_t debt_state` — состояние долга
 * @property monthsInDebt C `int32_t months_in_debt` — месяцев в долгу
 * @property playerRank C `int32_t player_rank` — ранг игрока
 * @property salaryRank C `int32_t salary_rank` — ранг жалованья
 * @property salaryAmount C `int32_t salary_amount` — сумма жалованья
 * @property donateAmount C `int32_t donate_amount` — сумма пожертвования
 * @property personalSavings C `int32_t personal_savings` — личные сбережения
 * @property invasion C `struct { ... } invasion` — вложенная структура вторжения
 */
data class CityDataEmperor(
    /** C `emperor_gift gifts[3]` — подарки. */
    var gifts: Array<EmperorGift> = Array(3) { EmperorGift() },

    /** C `int32_t selected_gift_size` — размер выбранного подарка. */
    var selectedGiftSize: Int = 0,

    /** C `int32_t months_since_gift` — месяцев с последнего подарка. */
    var monthsSinceGift: Int = 0,

    /** C `int32_t gift_overdose_penalty` — штраф за передозировку подарками. */
    var giftOverdosePenalty: Int = 0,

    /** C `int32_t debt_state` — состояние долга. */
    var debtState: Int = 0,

    /** C `int32_t months_in_debt` — месяцев в долгу. */
    var monthsInDebt: Int = 0,

    /** C `int32_t player_rank` — ранг игрока. */
    var playerRank: Int = 0,

    /** C `int32_t salary_rank` — ранг жалованья. */
    var salaryRank: Int = 0,

    /** C `int32_t salary_amount` — сумма жалованья. */
    var salaryAmount: Int = 0,

    /** C `int32_t donate_amount` — сумма пожертвования. */
    var donateAmount: Int = 0,

    /** C `int32_t personal_savings` — личные сбережения. */
    var personalSavings: Int = 0,

    /** C `struct { ... } invasion` — вложенная структура вторжения. */
    var invasion: Invasion = Invasion(),
) {
    /**
     * Вторжение (`invasion` из `city/data_private.h:78–86`) — состояние
     * туземного вторжения.
     *
     * @property count C `int32_t count` — число волн вторжения
     * @property size C `int32_t size` — размер вторжения
     * @property soldiersKilled C `int32_t soldiers_killed` — убито солдат
     * @property warningsGiven C `int32_t warnings_given` — дано предупреждений
     * @property daysUntilInvasion C `int32_t days_until_invasion` — дней до вторжения
     * @property durationDayCountdown C `int32_t duration_day_countdown` — обратный отсчёт дней длительности
     * @property retreatMessageShown C `int32_t retreat_message_shown` — флаг «показано сообщение об отступлении»
     */
    data class Invasion(
        /** C `int32_t count` — число волн вторжения. */
        var count: Int = 0,

        /** C `int32_t size` — размер вторжения. */
        var size: Int = 0,

        /** C `int32_t soldiers_killed` — убито солдат. */
        var soldiersKilled: Int = 0,

        /** C `int32_t warnings_given` — дано предупреждений. */
        var warningsGiven: Int = 0,

        /** C `int32_t days_until_invasion` — дней до вторжения. */
        var daysUntilInvasion: Int = 0,

        /** C `int32_t duration_day_countdown` — обратный отсчёт дней длительности. */
        var durationDayCountdown: Int = 0,

        /** C `int32_t retreat_message_shown` — флаг «показано сообщение об отступлении». */
        var retreatMessageShown: Int = 0,
    )
}

/**
 * Подструктура `military` глобальной [CityData] — порт анонимной структуры
 * `city_data_t.military` из `city/data_private.h:88–94` (5 полей в C-порядке).
 *
 * @property totalLegions C `uint8_t total_legions` — всего легионов
 * @property totalSoldiers C `uint8_t total_soldiers` — всего солдат
 * @property empireServiceLegions C `uint8_t empire_service_legions` — легионов на службе империи
 * @property legionaryLegions C `int32_t legionary_legions` — легионов легионеров
 * @property nativeAttackDuration C `int32_t native_attack_duration` — длительность атаки туземцев
 */
data class CityDataMilitary(
    /** C `uint8_t total_legions` — всего легионов. */
    var totalLegions: Int = 0,

    /** C `uint8_t total_soldiers` — всего солдат. */
    var totalSoldiers: Int = 0,

    /** C `uint8_t empire_service_legions` — легионов на службе империи. */
    var empireServiceLegions: Int = 0,

    /** C `int32_t legionary_legions` — легионов легионеров. */
    var legionaryLegions: Int = 0,

    /** C `int32_t native_attack_duration` — длительность атаки туземцев. */
    var nativeAttackDuration: Int = 0,
)

/**
 * Подструктура `distant_battle` глобальной [CityData] — порт анонимной
 * структуры `city_data_t.distant_battle` из `city/data_private.h:95–107`
 * (11 полей в C-порядке). Дальняя битва за пределами города.
 *
 * @property city C `uint8_t city` — город, защищаемый в дальней битве
 * @property cityForeignMonthsLeft C `int8_t city_foreign_months_left` — месяцев до смены врага
 * @property totalCount C `int8_t total_count` — всего боёв
 * @property wonCount C `int8_t won_count` — выиграно боёв
 * @property enemyStrength C `uint8_t enemy_strength` — сила врага
 * @property romanStrength C `uint8_t roman_strength` — сила римлян
 * @property monthsUntilBattle C `int8_t months_until_battle` — месяцев до битвы
 * @property romanMonthsToTravelForth C `int8_t roman_months_to_travel_forth` — месяцев в путь римлянам
 * @property romanMonthsToTravelBack C `int8_t roman_months_to_travel_back` — месяцев обратно римлянам
 * @property enemyMonthsTraveled C `int8_t enemy_months_traveled` — месяцев в пути у врага
 * @property romanMonthsTraveled C `int8_t roman_months_traveled` — месяцев в пути у римлян
 */
data class CityDataDistantBattle(
    /** C `uint8_t city` — город, защищаемый в дальней битве. */
    var city: Int = 0,

    /** C `int8_t city_foreign_months_left` — месяцев до смены врага. */
    var cityForeignMonthsLeft: Int = 0,

    /** C `int8_t total_count` — всего боёв. */
    var totalCount: Int = 0,

    /** C `int8_t won_count` — выиграно боёв. */
    var wonCount: Int = 0,

    /** C `uint8_t enemy_strength` — сила врага. */
    var enemyStrength: Int = 0,

    /** C `uint8_t roman_strength` — сила римлян. */
    var romanStrength: Int = 0,

    /** C `int8_t months_until_battle` — месяцев до битвы. */
    var monthsUntilBattle: Int = 0,

    /** C `int8_t roman_months_to_travel_forth` — месяцев в путь римлянам. */
    var romanMonthsToTravelForth: Int = 0,

    /** C `int8_t roman_months_to_travel_back` — месяцев обратно римлянам. */
    var romanMonthsToTravelBack: Int = 0,

    /** C `int8_t enemy_months_traveled` — месяцев в пути у врага. */
    var enemyMonthsTraveled: Int = 0,

    /** C `int8_t roman_months_traveled` — месяцев в пути у римлян. */
    var romanMonthsTraveled: Int = 0,
)

/**
 * Подструктура `finance` глобальной [CityData] — порт анонимной структуры
 * `city_data_t.finance` из `city/data_private.h:108–125` (16 полей
 * в C-порядке, включая два [FinanceOverview]).
 *
 * Казна, налоги и годовая статистика. Заполняется модулем `city/finance.c`
 * (не перенесён).
 *
 * @property treasury C `int32_t treasury` — казна города
 * @property taxPercentage C `int32_t tax_percentage` — процент налога
 * @property estimatedTaxIncome C `int32_t estimated_tax_income` — ожидаемый доход с налогов
 * @property estimatedWages C `int32_t estimated_wages` — ожидаемое жалованье
 * @property lastYear C `finance_overview last_year` — обзор финансов прошлого года
 * @property thisYear C `finance_overview this_year` — обзор финансов текущего года
 * @property interestSoFar C `int32_t interest_so_far` — проценты с начала года
 * @property salarySoFar C `int32_t salary_so_far` — жалованье с начала года
 * @property wagesSoFar C `int32_t wages_so_far` — содержание войск с начала года
 * @property stolenThisYear C `int16_t stolen_this_year` — украдено в этом году
 * @property stolenLastYear C `int16_t stolen_last_year` — украдено в прошлом году
 * @property cheatedMoney C `int32_t cheated_money` — обманутые деньги
 * @property tributeNotPaidLastYear C `int32_t tribute_not_paid_last_year` — неуплачена дани в прошлом году
 * @property tributeNotPaidTotalYears C `int32_t tribute_not_paid_total_years` — неуплачена дани за все годы
 * @property wageRatePaidThisYear C `int32_t wage_rate_paid_this_year` — ставка жалованья в этом году
 * @property wageRatePaidLastYear C `int32_t wage_rate_paid_last_year` — ставка жалованья в прошлом году
 */
data class CityDataFinance(
    /** C `int32_t treasury` — казна города. */
    var treasury: Int = 0,

    /** C `int32_t tax_percentage` — процент налога. */
    var taxPercentage: Int = 0,

    /** C `int32_t estimated_tax_income` — ожидаемый доход с налогов. */
    var estimatedTaxIncome: Int = 0,

    /** C `int32_t estimated_wages` — ожидаемое жалованье. */
    var estimatedWages: Int = 0,

    /** C `finance_overview last_year` — обзор финансов прошлого года. */
    var lastYear: FinanceOverview = FinanceOverview(),

    /** C `finance_overview this_year` — обзор финансов текущего года. */
    var thisYear: FinanceOverview = FinanceOverview(),

    /** C `int32_t interest_so_far` — проценты с начала года. */
    var interestSoFar: Int = 0,

    /** C `int32_t salary_so_far` — жалованье с начала года. */
    var salarySoFar: Int = 0,

    /** C `int32_t wages_so_far` — содержание войск с начала года. */
    var wagesSoFar: Int = 0,

    /** C `int16_t stolen_this_year` — украдено в этом году. */
    var stolenThisYear: Int = 0,

    /** C `int16_t stolen_last_year` — украдено в прошлом году. */
    var stolenLastYear: Int = 0,

    /** C `int32_t cheated_money` — обманутые деньги. */
    var cheatedMoney: Int = 0,

    /** C `int32_t tribute_not_paid_last_year` — неуплачена дани в прошлом году. */
    var tributeNotPaidLastYear: Int = 0,

    /** C `int32_t tribute_not_paid_total_years` — неуплачена дани за все годы. */
    var tributeNotPaidTotalYears: Int = 0,

    /** C `int32_t wage_rate_paid_this_year` — ставка жалованья в этом году. */
    var wageRatePaidThisYear: Int = 0,

    /** C `int32_t wage_rate_paid_last_year` — ставка жалованья в прошлом году. */
    var wageRatePaidLastYear: Int = 0,
)

/**
 * Подструктура `taxes` глобальной [CityData] — порт анонимной структуры
 * `city_data_t.taxes` из `city/data_private.h:126–146` (7 полей + вложенные
 * [Yearly]/[Monthly] по 4 поля в C-порядке). Налоги по плебеям и патрициям.
 *
 * @property taxedPlebs C `int32_t taxed_plebs` — облагаемые налогом плебеи
 * @property taxedPatricians C `int32_t taxed_patricians` — облагаемые налогом патриции
 * @property untaxedPlebs C `int32_t untaxed_plebs` — не облагаемые налогом плебеи
 * @property untaxedPatricians C `int32_t untaxed_patricians` — не облагаемые налогом патриции
 * @property percentageTaxedPlebs C `int32_t percentage_taxed_plebs` — процент облагаемых плебеев
 * @property percentageTaxedPatricians C `int32_t percentage_taxed_patricians` — процент облагаемых патрициев
 * @property percentageTaxedPeople C `int32_t percentage_taxed_people` — процент облагаемых жителей
 * @property yearly C `struct { ... } yearly` — вложенная структура: сбор за год
 * @property monthly C `struct { ... } monthly` — вложенная структура: сбор за месяц
 */
data class CityDataTaxes(
    /** C `int32_t taxed_plebs` — облагаемые налогом плебеи. */
    var taxedPlebs: Int = 0,

    /** C `int32_t taxed_patricians` — облагаемые налогом патриции. */
    var taxedPatricians: Int = 0,

    /** C `int32_t untaxed_plebs` — не облагаемые налогом плебеи. */
    var untaxedPlebs: Int = 0,

    /** C `int32_t untaxed_patricians` — не облагаемые налогом патриции. */
    var untaxedPatricians: Int = 0,

    /** C `int32_t percentage_taxed_plebs` — процент облагаемых плебеев. */
    var percentageTaxedPlebs: Int = 0,

    /** C `int32_t percentage_taxed_patricians` — процент облагаемых патрициев. */
    var percentageTaxedPatricians: Int = 0,

    /** C `int32_t percentage_taxed_people` — процент облагаемых жителей. */
    var percentageTaxedPeople: Int = 0,

    /** C `struct { ... } yearly` — сбор за год. */
    var yearly: Yearly = Yearly(),

    /** C `struct { ... } monthly` — сбор за месяц. */
    var monthly: Monthly = Monthly(),
) {
    /**
     * Сбор налогов за год (`yearly` из `city/data_private.h:134–139`).
     *
     * @property collectedPlebs C `int32_t collected_plebs` — собрано с плебеев
     * @property collectedPatricians C `int32_t collected_patricians` — собрано с патрициев
     * @property uncollectedPlebs C `int32_t uncollected_plebs` — не собрано с плебеев
     * @property uncollectedPatricians C `int32_t uncollected_patricians` — не собрано с патрициев
     */
    data class Yearly(
        /** C `int32_t collected_plebs` — собрано с плебеев. */
        var collectedPlebs: Int = 0,

        /** C `int32_t collected_patricians` — собрано с патрициев. */
        var collectedPatricians: Int = 0,

        /** C `int32_t uncollected_plebs` — не собрано с плебеев. */
        var uncollectedPlebs: Int = 0,

        /** C `int32_t uncollected_patricians` — не собрано с патрициев. */
        var uncollectedPatricians: Int = 0,
    )

    /**
     * Сбор налогов за месяц (`monthly` из `city/data_private.h:140–145`).
     *
     * @property collectedPlebs C `int32_t collected_plebs` — собрано с плебеев
     * @property collectedPatricians C `int32_t collected_patricians` — собрано с патрициев
     * @property uncollectedPlebs C `int32_t uncollected_plebs` — не собрано с плебеев
     * @property uncollectedPatricians C `int32_t uncollected_patricians` — не собрано с патрициев
     */
    data class Monthly(
        /** C `int32_t collected_plebs` — собрано с плебеев. */
        var collectedPlebs: Int = 0,

        /** C `int32_t collected_patricians` — собрано с патрициев. */
        var collectedPatricians: Int = 0,

        /** C `int32_t uncollected_plebs` — не собрано с плебеев. */
        var uncollectedPlebs: Int = 0,

        /** C `int32_t uncollected_patricians` — не собрано с патрициев. */
        var uncollectedPatricians: Int = 0,
    )
}

/**
 * Подструктура `population` глобальной [CityData] — полный порт анонимной
 * структуры `city_data_t.population` из `city/data_private.h:147–184`
 * (все поля в C-порядке, включая [Monthly], `atAge`, `atLevel`).
 *
 * Заполняется модулем `city/population.c` (не перенесён); поле [population]
 * читает `city/culture.c` (`cityData.population.population`).
 *
 * @property population C `int32_t population` — население города
 * @property populationLastYear C `int32_t population_last_year` — население в прошлом году
 * @property schoolAge C `int32_t school_age` — возраст школы
 * @property academyAge C `int32_t academy_age` — возраст академии
 * @property workingAge C `int32_t working_age` — работоспособный возраст
 * @property monthly C `struct { ... } monthly` — вложенная структура: помесячная история
 * @property atAge C `int16_t at_age[100]` — жителей по возрасту
 * @property atLevel C `int32_t at_level[20]` — жителей по уровню домов
 * @property yearlyUpdateRequested C `int32_t yearly_update_requested` — запрошено годовое обновление
 * @property yearlyBirths C `int32_t yearly_births` — рождения за год
 * @property yearlyDeaths C `int32_t yearly_deaths` — смерти за год
 * @property lostRemoval C `int32_t lost_removal` — потеряно при удалении
 * @property lostHomeless C `int32_t lost_homeless` — потеряно бездомных
 * @property lostTroopRequest C `int32_t lost_troop_request` — потеряно при запросе войск
 * @property lastChange C `int32_t last_change` — последнее изменение
 * @property totalAllYears C `int32_t total_all_years` — всего за все годы
 * @property totalYears C `int32_t total_years` — всего за годы
 * @property averagePerYear C `int32_t average_per_year` — среднее за год
 * @property highestEver C `int32_t highest_ever` — максимум за всё время
 * @property totalCapacity C `int32_t total_capacity` — общая вместимость
 * @property roomInHouses C `int32_t room_in_houses` — свободных мест в домах
 * @property peopleInTents C `int32_t people_in_tents` — людей в палатках
 * @property peopleInTentsShacks C `int32_t people_in_tents_shacks` — людей в палатках и хижинах
 * @property peopleInLargeInsulaAndAbove C `int32_t people_in_large_insula_and_above` — людей в больших инсулах и выше
 * @property peopleInVillasPalaces C `int32_t people_in_villas_palaces` — людей в виллах и дворцах
 * @property percentagePlebs C `int32_t percentage_plebs` — процент плебеев
 * @property lastUsedHouseAdd C `int32_t last_used_house_add` — последний добавленный дом
 * @property lastUsedHouseRemove C `int32_t last_used_house_remove` — последний удалённый дом
 * @property graphOrder C `int32_t graph_order` — порядок графика
 */
data class CityDataPopulation(
    /** C `int32_t population` — население города. */
    var population: Int = 0,

    /** C `int32_t population_last_year` — население в прошлом году. */
    var populationLastYear: Int = 0,

    /** C `int32_t school_age` — возраст школы. */
    var schoolAge: Int = 0,

    /** C `int32_t academy_age` — возраст академии. */
    var academyAge: Int = 0,

    /** C `int32_t working_age` — работоспособный возраст. */
    var workingAge: Int = 0,

    /** C `struct { ... } monthly` — помесячная история населения. */
    var monthly: Monthly = Monthly(),

    /** C `int16_t at_age[100]` — жителей по возрасту. */
    var atAge: IntArray = IntArray(100),

    /** C `int32_t at_level[20]` — жителей по уровню домов. */
    var atLevel: IntArray = IntArray(20),

    /** C `int32_t yearly_update_requested` — запрошено годовое обновление. */
    var yearlyUpdateRequested: Int = 0,

    /** C `int32_t yearly_births` — рождения за год. */
    var yearlyBirths: Int = 0,

    /** C `int32_t yearly_deaths` — смерти за год. */
    var yearlyDeaths: Int = 0,

    /** C `int32_t lost_removal` — потеряно при удалении. */
    var lostRemoval: Int = 0,

    /** C `int32_t lost_homeless` — потеряно бездомных. */
    var lostHomeless: Int = 0,

    /** C `int32_t lost_troop_request` — потеряно при запросе войск. */
    var lostTroopRequest: Int = 0,

    /** C `int32_t last_change` — последнее изменение. */
    var lastChange: Int = 0,

    /** C `int32_t total_all_years` — всего за все годы. */
    var totalAllYears: Int = 0,

    /** C `int32_t total_years` — всего за годы. */
    var totalYears: Int = 0,

    /** C `int32_t average_per_year` — среднее за год. */
    var averagePerYear: Int = 0,

    /** C `int32_t highest_ever` — максимум за всё время. */
    var highestEver: Int = 0,

    /** C `int32_t total_capacity` — общая вместимость. */
    var totalCapacity: Int = 0,

    /** C `int32_t room_in_houses` — свободных мест в домах. */
    var roomInHouses: Int = 0,

    /** C `int32_t people_in_tents` — людей в палатках. */
    var peopleInTents: Int = 0,

    /** C `int32_t people_in_tents_shacks` — людей в палатках и хижинах. */
    var peopleInTentsShacks: Int = 0,

    /** C `int32_t people_in_large_insula_and_above` — людей в больших инсулах и выше. */
    var peopleInLargeInsulaAndAbove: Int = 0,

    /** C `int32_t people_in_villas_palaces` — людей в виллах и дворцах. */
    var peopleInVillasPalaces: Int = 0,

    /** C `int32_t percentage_plebs` — процент плебеев. */
    var percentagePlebs: Int = 0,

    /** C `int32_t last_used_house_add` — последний добавленный дом. */
    var lastUsedHouseAdd: Int = 0,

    /** C `int32_t last_used_house_remove` — последний удалённый дом. */
    var lastUsedHouseRemove: Int = 0,

    /** C `int32_t graph_order` — порядок графика. */
    var graphOrder: Int = 0,
) {
    /**
     * Помесячная история населения (`monthly` из
     * `city/data_private.h:153–157`) — кольцевой буфер значений.
     *
     * @property values C `int32_t values[2400]` — значения по месяцам
     * @property nextIndex C `int32_t next_index` — следующий индекс записи
     * @property count C `int32_t count` — число записей
     */
    data class Monthly(
        /** C `int32_t values[2400]` — значения по месяцам. */
        var values: IntArray = IntArray(2400),

        /** C `int32_t next_index` — следующий индекс записи. */
        var nextIndex: Int = 0,

        /** C `int32_t count` — число записей. */
        var count: Int = 0,
    )
}

/**
 * Подструктура `labor` глобальной [CityData] — порт анонимной структуры
 * `city_data_t.labor` из `city/data_private.h:185–195` (8 полей +
 * `categories[10]` в C-порядке). Работники города.
 *
 * Заполняется модулем `city/labor.c` (не перенесён).
 *
 * Ловушка `copy()`: [categories] — массив `data class`-ов; копия класса
 * отвязывается от ячеек массива (правило type-mapping.md).
 *
 * @property wages C `int32_t wages` — ставка содержания работников
 * @property wagesRome C `int32_t wages_rome` — ставка содержания в Rome
 * @property workersAvailable C `int32_t workers_available` — доступные работники
 * @property workersEmployed C `int32_t workers_employed` — занятые работники
 * @property workersUnemployed C `int32_t workers_unemployed` — безработные
 * @property workersNeeded C `int32_t workers_needed` — нужные работники
 * @property unemploymentPercentage C `int32_t unemployment_percentage` — процент безработицы
 * @property unemploymentPercentageForSenate C `int32_t unemployment_percentage_for_senate` — процент безработицы для сената
 * @property categories C `labor_category_data categories[10]` — категории работников
 */
data class CityDataLabor(
    /** C `int32_t wages` — ставка содержания работников. */
    var wages: Int = 0,

    /** C `int32_t wages_rome` — ставка содержания в Rome. */
    var wagesRome: Int = 0,

    /** C `int32_t workers_available` — доступные работники. */
    var workersAvailable: Int = 0,

    /** C `int32_t workers_employed` — занятые работники. */
    var workersEmployed: Int = 0,

    /** C `int32_t workers_unemployed` — безработные. */
    var workersUnemployed: Int = 0,

    /** C `int32_t workers_needed` — нужные работники. */
    var workersNeeded: Int = 0,

    /** C `int32_t unemployment_percentage` — процент безработицы. */
    var unemploymentPercentage: Int = 0,

    /** C `int32_t unemployment_percentage_for_senate` — процент безработицы для сената. */
    var unemploymentPercentageForSenate: Int = 0,

    /** C `labor_category_data categories[10]` — категории работников. */
    var categories: Array<LaborCategoryData> = Array(10) { LaborCategoryData() },
)

/**
 * Подструктура `migration` глобальной [CityData] — порт анонимной структуры
 * `city_data_t.migration` из `city/data_private.h:196–210` (13 полей
 * в C-порядке). Миграция населения.
 *
 * @property immigrationDuration C `int32_t immigration_duration` — длительность иммиграции
 * @property emigrationDuration C `int32_t emigration_duration` — длительность эмиграции
 * @property immigrationAmountPerBatch C `int32_t immigration_amount_per_batch` — иммиграция за партию
 * @property emigrationAmountPerBatch C `int32_t emigration_amount_per_batch` — эмиграция за партию
 * @property immigrationQueueSize C `int32_t immigration_queue_size` — размер очереди иммиграции
 * @property emigrationQueueSize C `int32_t emigration_queue_size` — размер очереди эмиграции
 * @property immigratedToday C `int32_t immigrated_today` — приехало сегодня
 * @property emigratedToday C `int32_t emigrated_today` — уехало сегодня
 * @property refusedImmigrantsToday C `int32_t refused_immigrants_today` — отказано сегодня
 * @property noImmigrationCause C `int32_t no_immigration_cause` — причина отсутствия иммиграции
 * @property percentage C `int32_t percentage` — процент
 * @property newcomers C `int32_t newcomers` — новоприбывшие
 * @property emigrationMessageShown C `int32_t emigration_message_shown` — флаг «показано сообщение об эмиграции»
 */
data class CityDataMigration(
    /** C `int32_t immigration_duration` — длительность иммиграции. */
    var immigrationDuration: Int = 0,

    /** C `int32_t emigration_duration` — длительность эмиграции. */
    var emigrationDuration: Int = 0,

    /** C `int32_t immigration_amount_per_batch` — иммиграция за партию. */
    var immigrationAmountPerBatch: Int = 0,

    /** C `int32_t emigration_amount_per_batch` — эмиграция за партию. */
    var emigrationAmountPerBatch: Int = 0,

    /** C `int32_t immigration_queue_size` — размер очереди иммиграции. */
    var immigrationQueueSize: Int = 0,

    /** C `int32_t emigration_queue_size` — размер очереди эмиграции. */
    var emigrationQueueSize: Int = 0,

    /** C `int32_t immigrated_today` — приехало сегодня. */
    var immigratedToday: Int = 0,

    /** C `int32_t emigrated_today` — уехало сегодня. */
    var emigratedToday: Int = 0,

    /** C `int32_t refused_immigrants_today` — отказано сегодня. */
    var refusedImmigrantsToday: Int = 0,

    /** C `int32_t no_immigration_cause` — причина отсутствия иммиграции. */
    var noImmigrationCause: Int = 0,

    /** C `int32_t percentage` — процент. */
    var percentage: Int = 0,

    /** C `int32_t newcomers` — новоприбывшие. */
    var newcomers: Int = 0,

    /** C `int32_t emigration_message_shown` — флаг «показано сообщение об эмиграции». */
    var emigrationMessageShown: Int = 0,
)

/**
 * Подструктура `sentiment` глобальной [CityData] — порт анонимной структуры
 * `city_data_t.sentiment` из `city/data_private.h:211–223` (9 полей
 * в C-порядке). Настроение города.
 *
 * @property value C `int32_t value` — текущее значение настроения
 * @property previousValue C `int32_t previous_value` — предыдущее значение
 * @property messageDelay C `int32_t message_delay` — задержка сообщения
 * @property includeTents C `int8_t include_tents` — флаг «включать палатки»
 * @property unemployment C `int32_t unemployment` — безработица
 * @property wages C `int32_t wages` — ставки содержания
 * @property lowMoodCause C `int32_t low_mood_cause` — причина низкого настроения
 * @property protesters C `int32_t protesters` — протестующие
 * @property criminals C `int32_t criminals` — преступники (muggers+rioters, C-комментарий)
 */
data class CityDataSentiment(
    /** C `int32_t value` — текущее значение настроения. */
    var value: Int = 0,

    /** C `int32_t previous_value` — предыдущее значение. */
    var previousValue: Int = 0,

    /** C `int32_t message_delay` — задержка сообщения. */
    var messageDelay: Int = 0,

    /** C `int8_t include_tents` — флаг «включать палатки». */
    var includeTents: Int = 0,

    /** C `int32_t unemployment` — безработица. */
    var unemployment: Int = 0,

    /** C `int32_t wages` — ставки содержания. */
    var wages: Int = 0,

    /** C `int32_t low_mood_cause` — причина низкого настроения. */
    var lowMoodCause: Int = 0,

    /** C `int32_t protesters` — протестующие. */
    var protesters: Int = 0,

    /** C `int32_t criminals` — преступники (muggers+rioters). */
    var criminals: Int = 0,
)

/**
 * Подструктура `health` глобальной [CityData] — порт анонимной структуры
 * `city_data_t.health` из `city/data_private.h:224–228` (3 поля
 * в C-порядке). Здоровье города.
 *
 * @property numHospitalWorkers C `int32_t num_hospital_workers` — число работников госпиталя
 * @property targetValue C `int32_t target_value` — целевое значение
 * @property value C `int32_t value` — текущее значение
 */
data class CityDataHealth(
    /** C `int32_t num_hospital_workers` — число работников госпиталя. */
    var numHospitalWorkers: Int = 0,

    /** C `int32_t target_value` — целевое значение. */
    var targetValue: Int = 0,

    /** C `int32_t value` — текущее значение. */
    var value: Int = 0,
)

/**
 * Подструктура `ratings` глобальной [CityData] — порт анонимной структуры
 * `city_data_t.ratings` из `city/data_private.h:229–259` (22 поля +
 * вложенная [CulturePoints] в C-порядке). Рейтинги города.
 *
 * @property culture C `int32_t culture` — рейтинг культуры
 * @property prosperity C `int32_t prosperity` — рейтинг процветания
 * @property peace C `int32_t peace` — рейтинг мира
 * @property favor C `int32_t favor` — рейтинг милости
 * @property culturePoints C `struct { ... } culture_points` — вложенная структура: очки культуры
 * @property prosperityTreasuryLastYear C `int32_t prosperity_treasury_last_year` — казна прошлого года (процветание)
 * @property prosperityMax C `int32_t prosperity_max` — максимум процветания
 * @property peaceDestroyedBuildings C `int32_t peace_destroyed_buildings` — разрушено зданий (мир)
 * @property peaceYearsOfPeace C `int32_t peace_years_of_peace` — лет мира
 * @property peaceNumCriminals C `int32_t peace_num_criminals` — число преступников (мир)
 * @property peaceNumRioters C `int32_t peace_num_rioters` — число бунтовщиков (мир)
 * @property peaceRiotCause C `int32_t peace_riot_cause` — причина бунта (мир)
 * @property favorSalaryPenalty C `int32_t favor_salary_penalty` — штраф милости за жалованье
 * @property favorMilestonePenalty C `int32_t favor_milestone_penalty` — штраф милости за веху
 * @property favorIgnoredRequestPenalty C `int32_t favor_ignored_request_penalty` — штраф милости за проигнорированный запрос
 * @property favorLastYear C `int32_t favor_last_year` — милость прошлого года
 * @property favorChange C `int32_t favor_change` — изменение милости (0 = падает, 1 = стагнация, 2 = растёт, C-комментарий)
 * @property selected C `int32_t selected` — выбранный рейтинг
 * @property cultureExplanation C `int32_t culture_explanation` — объяснение культуры
 * @property prosperityExplanation C `int32_t prosperity_explanation` — объяснение процветания
 * @property peaceExplanation C `int32_t peace_explanation` — объяснение мира
 * @property favorExplanation C `int32_t favor_explanation` — объяснение милости
 */
data class CityDataRatings(
    /** C `int32_t culture` — рейтинг культуры. */
    var culture: Int = 0,

    /** C `int32_t prosperity` — рейтинг процветания. */
    var prosperity: Int = 0,

    /** C `int32_t peace` — рейтинг мира. */
    var peace: Int = 0,

    /** C `int32_t favor` — рейтинг милости. */
    var favor: Int = 0,

    /** C `struct { ... } culture_points` — очки культуры. */
    var culturePoints: CulturePoints = CulturePoints(),

    /** C `int32_t prosperity_treasury_last_year` — казна прошлого года (процветание). */
    var prosperityTreasuryLastYear: Int = 0,

    /** C `int32_t prosperity_max` — максимум процветания. */
    var prosperityMax: Int = 0,

    /** C `int32_t peace_destroyed_buildings` — разрушено зданий (мир). */
    var peaceDestroyedBuildings: Int = 0,

    /** C `int32_t peace_years_of_peace` — лет мира. */
    var peaceYearsOfPeace: Int = 0,

    /** C `int32_t peace_num_criminals` — число преступников (мир). */
    var peaceNumCriminals: Int = 0,

    /** C `int32_t peace_num_rioters` — число бунтовщиков (мир). */
    var peaceNumRioters: Int = 0,

    /** C `int32_t peace_riot_cause` — причина бунта (мир). */
    var peaceRiotCause: Int = 0,

    /** C `int32_t favor_salary_penalty` — штраф милости за жалованье. */
    var favorSalaryPenalty: Int = 0,

    /** C `int32_t favor_milestone_penalty` — штраф милости за веху. */
    var favorMilestonePenalty: Int = 0,

    /** C `int32_t favor_ignored_request_penalty` — штраф милости за проигнорированный запрос. */
    var favorIgnoredRequestPenalty: Int = 0,

    /** C `int32_t favor_last_year` — милость прошлого года. */
    var favorLastYear: Int = 0,

    /** C `int32_t favor_change` — изменение милости (0 = падает, 1 = стагнация, 2 = растёт). */
    var favorChange: Int = 0,

    /** C `int32_t selected` — выбранный рейтинг. */
    var selected: Int = 0,

    /** C `int32_t culture_explanation` — объяснение культуры. */
    var cultureExplanation: Int = 0,

    /** C `int32_t prosperity_explanation` — объяснение процветания. */
    var prosperityExplanation: Int = 0,

    /** C `int32_t peace_explanation` — объяснение мира. */
    var peaceExplanation: Int = 0,

    /** C `int32_t favor_explanation` — объяснение милости. */
    var favorExplanation: Int = 0,
) {
    /**
     * Очки культуры (`culture_points` из `city/data_private.h:234–240`).
     *
     * @property theater C `int32_t theater` — очки театра
     * @property religion C `int32_t religion` — очки религии
     * @property school C `int32_t school` — очки школы
     * @property library C `int32_t library` — очки библиотеки
     * @property academy C `int32_t academy` — очки академии
     */
    data class CulturePoints(
        /** C `int32_t theater` — очки театра. */
        var theater: Int = 0,

        /** C `int32_t religion` — очки религии. */
        var religion: Int = 0,

        /** C `int32_t school` — очки школы. */
        var school: Int = 0,

        /** C `int32_t library` — очки библиотеки. */
        var library: Int = 0,

        /** C `int32_t academy` — очки академии. */
        var academy: Int = 0,
    )
}

/**
 * Подструктура `culture` глобальной [CityData] — порт анонимной структуры
 * `city_data_t.culture` из `city/data_private.h:260–266` (5 полей
 * в C-порядке, полный перенос).
 *
 * Заполняется модулем `city/culture.c`: [com.bsl90.exp.julius.city.cityCultureCalculate]
 * (средние показатели) и [com.bsl90.exp.julius.city.cityCultureUpdateCoverage]
 * (`religionCoverage`). Нулевые дефолты = memset-0 `city_data_init`.
 *
 * @property averageEntertainment C `int32_t average_entertainment` — среднее
 *   развлечение по домам
 * @property averageReligion C `int32_t average_religion` — среднее число богов
 *   дома
 * @property averageEducation C `int32_t average_education` — среднее
 *   образование по домам
 * @property averageHealth C `int32_t average_health` — среднее здоровье по домам
 * @property religionCoverage C `int32_t religion_coverage` — среднее покрытие
 *   религии (сумма пяти покрытий богов / 5)
 */
data class CityDataCulture(
    var averageEntertainment: Int = 0,
    var averageReligion: Int = 0,
    var averageEducation: Int = 0,
    var averageHealth: Int = 0,
    var religionCoverage: Int = 0,
)

/**
 * Подструктура `religion` глобальной [CityData] — порт анонимной структуры
 * `city_data_t.religion` из `city/data_private.h:267–275` (`gods[5]` +
 * 6 полей в C-порядке). Религия города.
 *
 * Ловушка `copy()`: [gods] — массив `data class`-ов; копия класса
 * отвязывается от ячеек массива (правило type-mapping.md).
 *
 * @property gods C `god_status gods[5]` — статусы пяти богов
 * @property leastHappyGod C `int32_t least_happy_god` — бог с наименьшим настроением
 * @property angryMessageDelay C `int32_t angry_message_delay` — задержка сообщения гневного бога
 * @property venusCurseActive C `int32_t venus_curse_active` — флаг «порча Венеры активна»
 * @property neptuneDoubleTradeActive C `int32_t neptune_double_trade_active` — флаг «двойная торговля Нептуна»
 * @property neptuneSankShips C `int32_t neptune_sank_ships` — кораблей потоплено Нептуном
 * @property marsSpiritPower C `int32_t mars_spirit_power` — сила духа Марса
 */
data class CityDataReligion(
    /** C `god_status gods[5]` — статусы пяти богов. */
    var gods: Array<GodStatus> = Array(5) { GodStatus() },

    /** C `int32_t least_happy_god` — бог с наименьшим настроением. */
    var leastHappyGod: Int = 0,

    /** C `int32_t angry_message_delay` — задержка сообщения гневного бога. */
    var angryMessageDelay: Int = 0,

    /** C `int32_t venus_curse_active` — флаг «порча Венеры активна». */
    var venusCurseActive: Int = 0,

    /** C `int32_t neptune_double_trade_active` — флаг «двойная торговля Нептуна». */
    var neptuneDoubleTradeActive: Int = 0,

    /** C `int32_t neptune_sank_ships` — кораблей потоплено Нептуном. */
    var neptuneSankShips: Int = 0,

    /** C `int32_t mars_spirit_power` — сила духа Марса. */
    var marsSpiritPower: Int = 0,
)

/**
 * Подструктура `entertainment` глобальной [CityData] — порт анонимной
 * структуры `city_data_t.entertainment` из `city/data_private.h:276–289`
 * (12 полей в C-порядке). Зрелища города.
 *
 * @property theaterShows C `int32_t theater_shows` — показов в театре
 * @property theaterNoShowsWeighted C `int32_t theater_no_shows_weighted` — взвешенное число показов без зрелищ (театр)
 * @property amphitheaterShows C `int32_t amphitheater_shows` — показов в амфитеатре
 * @property amphitheaterNoShowsWeighted C `int32_t amphitheater_no_shows_weighted` — взвешенное число показов без зрелищ (амфитеатр)
 * @property colosseumShows C `int32_t colosseum_shows` — показов в колизее
 * @property colosseumNoShowsWeighted C `int32_t colosseum_no_shows_weighted` — взвешенное число показов без зрелищ (колизей)
 * @property hippodromeShows C `int32_t hippodrome_shows` — показов в иподроме
 * @property hippodromeNoShowsWeighted C `int32_t hippodrome_no_shows_weighted` — взвешенное число показов без зрелищ (ипподром)
 * @property venueNeedingShows C `int32_t venue_needing_shows` — заведение, нуждающееся в зрелищах
 * @property hippodromeHasRace C `int32_t hippodrome_has_race` — флаг «в иподроме скачки»
 * @property hippodromeMessageShown C `int32_t hippodrome_message_shown` — флаг «показано сообщение иподрома»
 * @property colosseumMessageShown C `int32_t colosseum_message_shown` — флаг «показано сообщение колизея»
 */
data class CityDataEntertainment(
    /** C `int32_t theater_shows` — показов в театре. */
    var theaterShows: Int = 0,

    /** C `int32_t theater_no_shows_weighted` — взвешенное число показов без зрелищ (театр). */
    var theaterNoShowsWeighted: Int = 0,

    /** C `int32_t amphitheater_shows` — показов в амфитеатре. */
    var amphitheaterShows: Int = 0,

    /** C `int32_t amphitheater_no_shows_weighted` — взвешенное число показов без зрелищ (амфитеатр). */
    var amphitheaterNoShowsWeighted: Int = 0,

    /** C `int32_t colosseum_shows` — показов в колизее. */
    var colosseumShows: Int = 0,

    /** C `int32_t colosseum_no_shows_weighted` — взвешенное число показов без зрелищ (колизей). */
    var colosseumNoShowsWeighted: Int = 0,

    /** C `int32_t hippodrome_shows` — показов в иподроме. */
    var hippodromeShows: Int = 0,

    /** C `int32_t hippodrome_no_shows_weighted` — взвешенное число показов без зрелищ (ипподром). */
    var hippodromeNoShowsWeighted: Int = 0,

    /** C `int32_t venue_needing_shows` — заведение, нуждающееся в зрелищах. */
    var venueNeedingShows: Int = 0,

    /** C `int32_t hippodrome_has_race` — флаг «в иподроме скачки». */
    var hippodromeHasRace: Int = 0,

    /** C `int32_t hippodrome_message_shown` — флаг «показано сообщение иподрома». */
    var hippodromeMessageShown: Int = 0,

    /** C `int32_t colosseum_message_shown` — флаг «показано сообщение колизея». */
    var colosseumMessageShown: Int = 0,
)

/**
 * Подструктура `festival` глобальной [CityData] — порт анонимной структуры
 * `city_data_t.festival` из `city/data_private.h:290–309` (7 полей +
 * вложенные [Planned]/[Selected] в C-порядке). Фестивали.
 *
 * @property planned C `struct { ... } planned` — вложенная структура: запланированный фестиваль
 * @property selected C `struct { ... } selected` — вложенная структура: выбранный фестиваль
 * @property smallCost C `int32_t small_cost` — стоимость малого фестиваля
 * @property largeCost C `int32_t large_cost` — стоимость большого фестиваля
 * @property grandCost C `int32_t grand_cost` — стоимость великого фестиваля
 * @property grandWine C `int32_t grand_wine` — великое вино
 * @property notEnoughWine C `int32_t not_enough_wine` — флаг «недостаточно вина»
 * @property monthsSinceFestival C `int32_t months_since_festival` — месяцев с фестиваля
 * @property firstFestivalEffectMonths C `int32_t first_festival_effect_months` — месяцев эффекта первого фестиваля
 * @property secondFestivalEffectMonths C `int32_t second_festival_effect_months` — месяцев эффекта второго фестиваля
 */
data class CityDataFestival(
    /** C `struct { ... } planned` — запланированный фестиваль. */
    var planned: Planned = Planned(),

    /** C `struct { ... } selected` — выбранный фестиваль. */
    var selected: Selected = Selected(),

    /** C `int32_t small_cost` — стоимость малого фестиваля. */
    var smallCost: Int = 0,

    /** C `int32_t large_cost` — стоимость большого фестиваля. */
    var largeCost: Int = 0,

    /** C `int32_t grand_cost` — стоимость великого фестиваля. */
    var grandCost: Int = 0,

    /** C `int32_t grand_wine` — великое вино. */
    var grandWine: Int = 0,

    /** C `int32_t not_enough_wine` — флаг «недостаточно вина». */
    var notEnoughWine: Int = 0,

    /** C `int32_t months_since_festival` — месяцев с фестиваля. */
    var monthsSinceFestival: Int = 0,

    /** C `int32_t first_festival_effect_months` — месяцев эффекта первого фестиваля. */
    var firstFestivalEffectMonths: Int = 0,

    /** C `int32_t second_festival_effect_months` — месяцев эффекта второго фестиваля. */
    var secondFestivalEffectMonths: Int = 0,
) {
    /**
     * Запланированный фестиваль (`planned` из
     * `city/data_private.h:291–295`).
     *
     * @property monthsToGo C `int32_t months_to_go` — месяцев до фестиваля
     * @property god C `int32_t god` — бог фестиваля
     * @property size C `int32_t size` — размер фестиваля
     */
    data class Planned(
        /** C `int32_t months_to_go` — месяцев до фестиваля. */
        var monthsToGo: Int = 0,

        /** C `int32_t god` — бог фестиваля. */
        var god: Int = 0,

        /** C `int32_t size` — размер фестиваля. */
        var size: Int = 0,
    )

    /**
     * Выбранный фестиваль (`selected` из `city/data_private.h:296–299`).
     *
     * @property god C `int32_t god` — бог фестиваля
     * @property size C `int32_t size` — размер фестиваля
     */
    data class Selected(
        /** C `int32_t god` — бог фестиваля. */
        var god: Int = 0,

        /** C `int32_t size` — размер фестиваля. */
        var size: Int = 0,
    )
}

/**
 * Подструктура `resource` глобальной [CityData] — порт анонимной структуры
 * `city_data_t.resource` из `city/data_private.h:310–336` (массивы
 * `RESOURCE_MAX`/`RESOURCE_MAX_FOOD` + вложенная [Granaries] в C-порядке).
 * Ресурсы города: склады, производство, еда.
 *
 * @property spaceInWarehouses C `int16_t space_in_warehouses[RESOURCE_MAX]` — свободное место на складах
 * @property storedInWarehouses C `int16_t stored_in_warehouses[RESOURCE_MAX]` — храниится на складах
 * @property spaceInWorkshops C `int32_t space_in_workshops[6]` — свободное место в мастерских
 * @property storedInWorkshops C `int32_t stored_in_workshops[6]` — хранится в мастерских
 * @property tradeStatus C `int16_t trade_status[RESOURCE_MAX]` — статус торговли
 * @property exportOver C `int16_t export_over[RESOURCE_MAX]` — экспорт сверх нормы
 * @property stockpiled C `int32_t stockpiled[RESOURCE_MAX]` — запасено
 * @property mothballed C `int16_t mothballed[RESOURCE_MAX]` — законсервировано
 * @property wineTypesAvailable C `int32_t wine_types_available` — доступных сортов вина
 * @property foodTypesAvailable C `int32_t food_types_available` — доступных видов еды
 * @property foodTypesEaten C `int32_t food_types_eaten` — съеденных видов еды
 * @property granaryFoodStored C `int32_t granary_food_stored[RESOURCE_MAX_FOOD]` — еда в зернохранилищах
 * @property granaryTotalStored C `int32_t granary_total_stored` — всего хранится в зернохранилищах
 * @property foodSupplyMonths C `int32_t food_supply_months` — месяцев продовольствия
 * @property foodNeededPerMonth C `int32_t food_needed_per_month` — нужно еды в месяц
 * @property foodConsumedLastMonth C `int32_t food_consumed_last_month` — съедено в прошлом месяце
 * @property foodProducedLastMonth C `int32_t food_produced_last_month` — произведено в прошлом месяце
 * @property foodProducedThisMonth C `int32_t food_produced_this_month` — произведено в этом месяце
 * @property granaries C `struct { ... } granaries` — вложенная структура: зернохранилища
 * @property lastUsedWarehouse C `int16_t last_used_warehouse` — последний использованный склад
 */
data class CityDataResource(
    /** C `int16_t space_in_warehouses[RESOURCE_MAX]` — свободное место на складах. */
    var spaceInWarehouses: IntArray = IntArray(RESOURCE_MAX),

    /** C `int16_t stored_in_warehouses[RESOURCE_MAX]` — храниится на складах. */
    var storedInWarehouses: IntArray = IntArray(RESOURCE_MAX),

    /** C `int32_t space_in_workshops[6]` — свободное место в мастерских. */
    var spaceInWorkshops: IntArray = IntArray(6),

    /** C `int32_t stored_in_workshops[6]` — хранится в мастерских. */
    var storedInWorkshops: IntArray = IntArray(6),

    /** C `int16_t trade_status[RESOURCE_MAX]` — статус торговли. */
    var tradeStatus: IntArray = IntArray(RESOURCE_MAX),

    /** C `int16_t export_over[RESOURCE_MAX]` — экспорт сверх нормы. */
    var exportOver: IntArray = IntArray(RESOURCE_MAX),

    /** C `int32_t stockpiled[RESOURCE_MAX]` — запасено. */
    var stockpiled: IntArray = IntArray(RESOURCE_MAX),

    /** C `int16_t mothballed[RESOURCE_MAX]` — законсервировано. */
    var mothballed: IntArray = IntArray(RESOURCE_MAX),

    /** C `int32_t wine_types_available` — доступных сортов вина. */
    var wineTypesAvailable: Int = 0,

    /** C `int32_t food_types_available` — доступных видов еды. */
    var foodTypesAvailable: Int = 0,

    /** C `int32_t food_types_eaten` — съеденных видов еды. */
    var foodTypesEaten: Int = 0,

    /** C `int32_t granary_food_stored[RESOURCE_MAX_FOOD]` — еда в зернохранилищах. */
    var granaryFoodStored: IntArray = IntArray(RESOURCE_MAX_FOOD),

    /** C `int32_t granary_total_stored` — всего хранится в зернохранилищах. */
    var granaryTotalStored: Int = 0,

    /** C `int32_t food_supply_months` — месяцев продовольствия. */
    var foodSupplyMonths: Int = 0,

    /** C `int32_t food_needed_per_month` — нужно еды в месяц. */
    var foodNeededPerMonth: Int = 0,

    /** C `int32_t food_consumed_last_month` — съедено в прошлом месяце. */
    var foodConsumedLastMonth: Int = 0,

    /** C `int32_t food_produced_last_month` — произведено в прошлом месяце. */
    var foodProducedLastMonth: Int = 0,

    /** C `int32_t food_produced_this_month` — произведено в этом месяце. */
    var foodProducedThisMonth: Int = 0,

    /** C `struct { ... } granaries` — зернохранилища. */
    var granaries: Granaries = Granaries(),

    /** C `int16_t last_used_warehouse` — последний использованный склад. */
    var lastUsedWarehouse: Int = 0,
) {
    /**
     * Состояние зернохранилищ (`granaries` из
     * `city/data_private.h:329–334`).
     *
     * @property operating C `int operating` — работает
     * @property notOperating C `int not_operating` — не работает
     * @property notOperatingWithFood C `int not_operating_with_food` — не работает, но есть еда
     * @property understaffed C `int understaffed` — не хватает работников
     */
    data class Granaries(
        /** C `int operating` — работает. */
        var operating: Int = 0,

        /** C `int not_operating` — не работает. */
        var notOperating: Int = 0,

        /** C `int not_operating_with_food` — не работает, но есть еда. */
        var notOperatingWithFood: Int = 0,

        /** C `int understaffed` — не хватает работников. */
        var understaffed: Int = 0,
    )
}

/**
 * Подструктура `sound` глобальной [CityData] — порт анонимной структуры
 * `city_data_t.sound` из `city/data_private.h:337–350` (12 полей
 * в C-порядке, все `int8_t`). Счётчики звуков.
 *
 * @property marchEnemy C `int8_t march_enemy` — марш врага
 * @property marchHorse C `int8_t march_horse` — марш лошади
 * @property marchWolf C `int8_t march_wolf` — марш волка
 * @property shootArrow C `int8_t shoot_arrow` — выстрел стрелы
 * @property hitSoldier C `int8_t hit_soldier` — попадание в солдата
 * @property hitSpear C `int8_t hit_spear` — попадание копья
 * @property hitClub C `int8_t hit_club` — попадание дубинки
 * @property hitElephant C `int8_t hit_elephant` — попадание слона
 * @property hitAxe C `int8_t hit_axe` — попадание топора
 * @property hitWolf C `int8_t hit_wolf` — попадание волка
 * @property dieCitizen C `int8_t die_citizen` — смерть жителя
 * @property dieSoldier C `int8_t die_soldier` — смерть солдата
 */
data class CityDataSound(
    /** C `int8_t march_enemy` — марш врага. */
    var marchEnemy: Int = 0,

    /** C `int8_t march_horse` — марш лошади. */
    var marchHorse: Int = 0,

    /** C `int8_t march_wolf` — марш волка. */
    var marchWolf: Int = 0,

    /** C `int8_t shoot_arrow` — выстрел стрелы. */
    var shootArrow: Int = 0,

    /** C `int8_t hit_soldier` — попадание в солдата. */
    var hitSoldier: Int = 0,

    /** C `int8_t hit_spear` — попадание копья. */
    var hitSpear: Int = 0,

    /** C `int8_t hit_club` — попадание дубинки. */
    var hitClub: Int = 0,

    /** C `int8_t hit_elephant` — попадание слона. */
    var hitElephant: Int = 0,

    /** C `int8_t hit_axe` — попадание топора. */
    var hitAxe: Int = 0,

    /** C `int8_t hit_wolf` — попадание волка. */
    var hitWolf: Int = 0,

    /** C `int8_t die_citizen` — смерть жителя. */
    var dieCitizen: Int = 0,

    /** C `int8_t die_soldier` — смерть солдата. */
    var dieSoldier: Int = 0,
)

/**
 * Подструктура `trade` глобальной [CityData] — порт анонимной структуры
 * `city_data_t.trade` из `city/data_private.h:351–360` (8 полей
 * в C-порядке). Торговые пути.
 *
 * @property numLandRoutes C `int16_t num_land_routes` — число сухопутных путей
 * @property numSeaRoutes C `int16_t num_sea_routes` — число морских путей
 * @property landTradeProblemDuration C `int16_t land_trade_problem_duration` — длительность проблемы сухопутной торговли
 * @property seaTradeProblemDuration C `int16_t sea_trade_problem_duration` — длительность проблемы морской торговли
 * @property caravanImportResource C `int32_t caravan_import_resource` — ресурс импорта караваном
 * @property caravanBackupImportResource C `int32_t caravan_backup_import_resource` — резервный ресурс импорта караваном
 * @property dockerImportResource C `int32_t docker_import_resource` — ресурс импорта докером
 * @property dockerExportResource C `int32_t docker_export_resource` — ресурс экспорта докером
 */
data class CityDataTrade(
    /** C `int16_t num_land_routes` — число сухопутных путей. */
    var numLandRoutes: Int = 0,

    /** C `int16_t num_sea_routes` — число морских путей. */
    var numSeaRoutes: Int = 0,

    /** C `int16_t land_trade_problem_duration` — длительность проблемы сухопутной торговли. */
    var landTradeProblemDuration: Int = 0,

    /** C `int16_t sea_trade_problem_duration` — длительность проблемы морской торговли. */
    var seaTradeProblemDuration: Int = 0,

    /** C `int32_t caravan_import_resource` — ресурс импорта караваном. */
    var caravanImportResource: Int = 0,

    /** C `int32_t caravan_backup_import_resource` — резервный ресурс импорта караваном. */
    var caravanBackupImportResource: Int = 0,

    /** C `int32_t docker_import_resource` — ресурс импорта докером. */
    var dockerImportResource: Int = 0,

    /** C `int32_t docker_export_resource` — ресурс экспорта докером. */
    var dockerExportResource: Int = 0,
)

/**
 * Подструктура `map` глобальной [CityData] — порт анонимной структуры
 * `city_data_t.map` из `city/data_private.h:361–370` (4 [MapTile] +
 * `largestRoadNetworks[10]` в C-порядке). Точки входа/выхода города и
 * крупнейшие дорожные сети.
 *
 * Ловушка `copy()`: [largestRoadNetworks] — массив `data class`-ов; копия
 * класса отвязывается от ячеек массива (правило type-mapping.md).
 *
 * @property entryPoint C `map_tile entry_point` — точка входа
 * @property exitPoint C `map_tile exit_point` — точка выхода
 * @property entryFlag C `map_tile entry_flag` — флаг входа
 * @property exitFlag C `map_tile exit_flag` — флаг выхода
 * @property largestRoadNetworks C `struct { int32_t id; int32_t size; } largest_road_networks[10]` — крупнейшие дорожные сети
 */
data class CityDataMap(
    /** C `map_tile entry_point` — точка входа. */
    var entryPoint: MapTile = MapTile(),

    /** C `map_tile exit_point` — точка выхода. */
    var exitPoint: MapTile = MapTile(),

    /** C `map_tile entry_flag` — флаг входа. */
    var entryFlag: MapTile = MapTile(),

    /** C `map_tile exit_flag` — флаг выхода. */
    var exitFlag: MapTile = MapTile(),

    /** C `struct { int32_t id; int32_t size; } largest_road_networks[10]` — крупнейшие дорожные сети. */
    var largestRoadNetworks: Array<RoadNetwork> = Array(10) { RoadNetwork() },
) {
    /**
     * Крупнейшая дорожная сеть (`largest_road_networks` из
     * `city/data_private.h:366–369`) — анонимная структура `{id, size}`.
     *
     * @property id C `int32_t id` — идентификатор сети
     * @property size C `int32_t size` — размер сети
     */
    data class RoadNetwork(
        /** C `int32_t id` — идентификатор сети. */
        var id: Int = 0,

        /** C `int32_t size` — размер сети. */
        var size: Int = 0,
    )
}

/**
 * Подструктура `mission` глобальной [CityData] — порт анонимной структуры
 * `city_data_t.mission` из `city/data_private.h:371–381` (9 полей
 * в C-порядке). Миссия и сообщения игры.
 *
 * @property hasWon C `int32_t has_won` — флаг «миссия выиграна»
 * @property continueMonthsLeft C `int32_t continue_months_left` — месяцев осталось играть
 * @property continueMonthsChosen C `int32_t continue_months_chosen` — месяцев выбрано продолжить
 * @property firedMessageShown C `int32_t fired_message_shown` — флаг «показано сообщение об увольнении»
 * @property victoryMessageShown C `int32_t victory_message_shown` — флаг «показано сообщение о победе»
 * @property startSavedGameWritten C `int32_t start_saved_game_written` — флаг «начальный сейв записан»
 * @property tutorialFireMessageShown C `int32_t tutorial_fire_message_shown` — флаг «показано сообщение туториала о пожаре»
 * @property tutorialDiseaseMessageShown C `int32_t tutorial_disease_message_shown` — флаг «показано сообщение туториала о болезни»
 * @property tutorialSenateBuilt C `int32_t tutorial_senate_built` — флаг «сенат построен (туториал)»
 */
data class CityDataMission(
    /** C `int32_t has_won` — флаг «миссия выиграна». */
    var hasWon: Int = 0,

    /** C `int32_t continue_months_left` — месяцев осталось играть. */
    var continueMonthsLeft: Int = 0,

    /** C `int32_t continue_months_chosen` — месяцев выбрано продолжить. */
    var continueMonthsChosen: Int = 0,

    /** C `int32_t fired_message_shown` — флаг «показано сообщение об увольнении». */
    var firedMessageShown: Int = 0,

    /** C `int32_t victory_message_shown` — флаг «показано сообщение о победе». */
    var victoryMessageShown: Int = 0,

    /** C `int32_t start_saved_game_written` — флаг «начальный сейв записан». */
    var startSavedGameWritten: Int = 0,

    /** C `int32_t tutorial_fire_message_shown` — флаг «показано сообщение туториала о пожаре». */
    var tutorialFireMessageShown: Int = 0,

    /** C `int32_t tutorial_disease_message_shown` — флаг «показано сообщение туториала о болезни». */
    var tutorialDiseaseMessageShown: Int = 0,

    /** C `int32_t tutorial_senate_built` — флаг «сенат построен (туториал)». */
    var tutorialSenateBuilt: Int = 0,
)

/**
 * Подструктура `unused` глобальной [CityData] — полный перенос unknown-блоба
 * `city_data_t.unused` из `city/data_private.h:382–425` (все поля в C-порядке,
 * имена полей — как в C). Остатки полей оригинальной структуры сейва: байтовая
 * совместимость блоба важна при порте save/load (`city/data.c`).
 *
 * @property otherPlayer C `int8_t other_player[18068]` — данные другого игрока
 * @property unknown00a0 C `int8_t unknown_00a0` — неизвестное поле (00a0)
 * @property unknown00a1 C `int8_t unknown_00a1` — неизвестное поле (00a1)
 * @property unknown00a2 C `int8_t unknown_00a2` — неизвестное поле (00a2)
 * @property unknown00a3 C `int8_t unknown_00a3` — неизвестное поле (00a3)
 * @property unknown00a4 C `int8_t unknown_00a4` — неизвестное поле (00a4)
 * @property unknown00a6 C `int8_t unknown_00a6` — неизвестное поле (00a6; 00a5 в C отсутствует)
 * @property unknown00a7 C `int8_t unknown_00a7` — неизвестное поле (00a7)
 * @property unknown00c0 C `int32_t unknown_00c0` — неизвестное поле (00c0)
 * @property unused27d0 C `int32_t unused_27d0` — неиспользуемое поле (27d0)
 * @property unknown27e0 C `int32_t unknown_27e0[4]` — неизвестный массив (27e0)
 * @property unknown27f0 C `int16_t unknown_27f0` — неизвестное поле (27f0)
 * @property unknown27f4 C `int16_t unknown_27f4[18]` — неизвестный массив (27f4)
 * @property unknown2828 C `int16_t unknown_2828` — неизвестное поле (2828)
 * @property unused28ca C `int16_t unused_28ca` — неиспользуемое поле (28ca)
 * @property unknown2924 C `int8_t unknown_2924[272]` — неизвестный массив (2924)
 * @property unknown2b6c C `int32_t unknown_2b6c` — неизвестное поле (2b6c)
 * @property unknown2c20 C `int32_t unknown_2c20[1400]` — неизвестный массив (2c20)
 * @property housesRequiringUnknownToEvolve C `int32_t houses_requiring_unknown_to_evolve[8]` — дома,requiring неизвестное для эволюции
 * @property unknown4238 C `int32_t unknown_4238[4]` — неизвестный массив (4238)
 * @property unknown4284 C `int32_t unknown_4284` — неизвестное поле (4284)
 * @property unknown4294 C `int32_t unknown_4294[2]` — неизвестный массив (4294)
 * @property unknown4334 C `int32_t unknown_4334` — неизвестное поле (4334)
 * @property unknown4374 C `int32_t unknown_4374[2]` — неизвестный массив (4374)
 * @property unknown439c C `int16_t unknown_439c[3]` — неизвестный массив (439c)
 * @property padding43b2 C `int8_t padding_43b2[2]` — выравнивание (43b2)
 * @property unknown43d8 C `int32_t unknown_43d8[5]` — неизвестный массив (43d8)
 * @property unknown43f0 C `int32_t unknown_43f0` — неизвестное поле (43f0)
 * @property unused4454 C `int32_t unused_4454` — неиспользуемое поле (4454)
 * @property unknown446c C `int32_t unknown_446c[4]` — неизвестный массив (446c)
 * @property unused4488 C `int32_t unused_4488` — неиспользуемое поле (4488)
 * @property unusedNativeForceAttack C `int32_t unused_native_force_attack` — неиспользуемая атака туземцев
 * @property unused44e0 C `int32_t unused_44e0[2]` — неиспользуемый массив (44e0)
 * @property unused44ec C `int32_t unused_44ec` — неиспользуемое поле (44ec)
 * @property unused44f8 C `int32_t unused_44f8` — неиспользуемое поле (44f8)
 * @property unused4524 C `int32_t unused_4524[11]` — неиспользуемый массив (4524)
 * @property unknown458e C `uint8_t unknown_458e` — неизвестное поле (458e)
 * @property unused45a5 C `int8_t unused_45a5[6]` — неиспользуемый массив (45a5)
 * @property unknown464c C `int8_t unknown_464c[232]` — неизвестный массив (464c)
 * @property unknownOrder C `int32_t unknown_order` — неизвестный порядок
 * @property factionId C `int32_t faction_id` — идентификатор фракции
 * @property factionBytes C `uint8_t faction_bytes[2]` — байты фракции
 */
data class CityDataUnused(
    /** C `int8_t other_player[18068]` — данные другого игрока. */
    var otherPlayer: IntArray = IntArray(18068),

    /** C `int8_t unknown_00a0` — неизвестное поле (00a0). */
    var unknown00a0: Int = 0,

    /** C `int8_t unknown_00a1` — неизвестное поле (00a1). */
    var unknown00a1: Int = 0,

    /** C `int8_t unknown_00a2` — неизвестное поле (00a2). */
    var unknown00a2: Int = 0,

    /** C `int8_t unknown_00a3` — неизвестное поле (00a3). */
    var unknown00a3: Int = 0,

    /** C `int8_t unknown_00a4` — неизвестное поле (00a4). */
    var unknown00a4: Int = 0,

    /** C `int8_t unknown_00a6` — неизвестное поле (00a6; 00a5 в C отсутствует). */
    var unknown00a6: Int = 0,

    /** C `int8_t unknown_00a7` — неизвестное поле (00a7). */
    var unknown00a7: Int = 0,

    /** C `int32_t unknown_00c0` — неизвестное поле (00c0). */
    var unknown00c0: Int = 0,

    /** C `int32_t unused_27d0` — неиспользуемое поле (27d0). */
    var unused27d0: Int = 0,

    /** C `int32_t unknown_27e0[4]` — неизвестный массив (27e0). */
    var unknown27e0: IntArray = IntArray(4),

    /** C `int16_t unknown_27f0` — неизвестное поле (27f0). */
    var unknown27f0: Int = 0,

    /** C `int16_t unknown_27f4[18]` — неизвестный массив (27f4). */
    var unknown27f4: IntArray = IntArray(18),

    /** C `int16_t unknown_2828` — неизвестное поле (2828). */
    var unknown2828: Int = 0,

    /** C `int16_t unused_28ca` — неиспользуемое поле (28ca). */
    var unused28ca: Int = 0,

    /** C `int8_t unknown_2924[272]` — неизвестный массив (2924). */
    var unknown2924: IntArray = IntArray(272),

    /** C `int32_t unknown_2b6c` — неизвестное поле (2b6c). */
    var unknown2b6c: Int = 0,

    /** C `int32_t unknown_2c20[1400]` — неизвестный массив (2c20). */
    var unknown2c20: IntArray = IntArray(1400),

    /** C `int32_t houses_requiring_unknown_to_evolve[8]` — дома,requiring неизвестное для эволюции. */
    var housesRequiringUnknownToEvolve: IntArray = IntArray(8),

    /** C `int32_t unknown_4238[4]` — неизвестный массив (4238). */
    var unknown4238: IntArray = IntArray(4),

    /** C `int32_t unknown_4284` — неизвестное поле (4284). */
    var unknown4284: Int = 0,

    /** C `int32_t unknown_4294[2]` — неизвестный массив (4294). */
    var unknown4294: IntArray = IntArray(2),

    /** C `int32_t unknown_4334` — неизвестное поле (4334). */
    var unknown4334: Int = 0,

    /** C `int32_t unknown_4374[2]` — неизвестный массив (4374). */
    var unknown4374: IntArray = IntArray(2),

    /** C `int16_t unknown_439c[3]` — неизвестный массив (439c). */
    var unknown439c: IntArray = IntArray(3),

    /** C `int8_t padding_43b2[2]` — выравнивание (43b2). */
    var padding43b2: IntArray = IntArray(2),

    /** C `int32_t unknown_43d8[5]` — неизвестный массив (43d8). */
    var unknown43d8: IntArray = IntArray(5),

    /** C `int32_t unknown_43f0` — неизвестное поле (43f0). */
    var unknown43f0: Int = 0,

    /** C `int32_t unused_4454` — неиспользуемое поле (4454). */
    var unused4454: Int = 0,

    /** C `int32_t unknown_446c[4]` — неизвестный массив (446c). */
    var unknown446c: IntArray = IntArray(4),

    /** C `int32_t unused_4488` — неиспользуемое поле (4488). */
    var unused4488: Int = 0,

    /** C `int32_t unused_native_force_attack` — неиспользуемая атака туземцев. */
    var unusedNativeForceAttack: Int = 0,

    /** C `int32_t unused_44e0[2]` — неиспользуемый массив (44e0). */
    var unused44e0: IntArray = IntArray(2),

    /** C `int32_t unused_44ec` — неиспользуемое поле (44ec). */
    var unused44ec: Int = 0,

    /** C `int32_t unused_44f8` — неиспользуемое поле (44f8). */
    var unused44f8: Int = 0,

    /** C `int32_t unused_4524[11]` — неиспользуемый массив (4524). */
    var unused4524: IntArray = IntArray(11),

    /** C `uint8_t unknown_458e` — неизвестное поле (458e). */
    var unknown458e: Int = 0,

    /** C `int8_t unused_45a5[6]` — неиспользуемый массив (45a5). */
    var unused45a5: IntArray = IntArray(6),

    /** C `int8_t unknown_464c[232]` — неизвестный массив (464c). */
    var unknown464c: IntArray = IntArray(232),

    /** C `int32_t unknown_order` — неизвестный порядок. */
    var unknownOrder: Int = 0,

    /** C `int32_t faction_id` — идентификатор фракции. */
    var factionId: Int = 0,

    /** C `uint8_t faction_bytes[2]` — байты фракции. */
    var factionBytes: IntArray = IntArray(2),
)

/**
 * Глобальные данные города — полный порт `struct city_data_t` из
 * `city/data_private.h:25–426`: 24 подструктуры в C-порядке.
 *
 * Реальная инициализация — `city_data_init` (`city/data.c`, не перенесён);
 * нулевые дефолты полей подструктур = memset-0.
 *
 * @property building Подструктура `building` (`data_private.h:26–53`)
 * @property figure Подструктура `figure` (`data_private.h:54–62`)
 * @property houses Подструктура `houses` (`data_private.h:63`, тип [HouseDemands])
 * @property emperor Подструктура `emperor` (`data_private.h:64–87`)
 * @property military Подструктура `military` (`data_private.h:88–94`)
 * @property distantBattle Подструктура `distant_battle` (`data_private.h:95–107`)
 * @property finance Подструктура `finance` (`data_private.h:108–125`)
 * @property taxes Подструктура `taxes` (`data_private.h:126–146`)
 * @property population Подструктура `population` (`data_private.h:147–184`)
 * @property labor Подструктура `labor` (`data_private.h:185–195`)
 * @property migration Подструктура `migration` (`data_private.h:196–210`)
 * @property sentiment Подструктура `sentiment` (`data_private.h:211–223`)
 * @property health Подструктура `health` (`data_private.h:224–228`)
 * @property ratings Подструктура `ratings` (`data_private.h:229–259`)
 * @property culture Подструктура `culture` (`data_private.h:260–266`)
 * @property religion Подструктура `religion` (`data_private.h:267–275`)
 * @property entertainment Подструктура `entertainment` (`data_private.h:276–289`)
 * @property festival Подструктура `festival` (`data_private.h:290–309`)
 * @property resource Подструктура `resource` (`data_private.h:310–336`)
 * @property sound Подструктура `sound` (`data_private.h:337–350`)
 * @property trade Подструктура `trade` (`data_private.h:351–360`)
 * @property map Подструктура `map` (`data_private.h:361–370`)
 * @property mission Подструктура `mission` (`data_private.h:371–381`)
 * @property unused Подструктура `unused` (`data_private.h:382–425`)
 */
data class CityData(
    /** Подструктура `building` (`city/data_private.h:26–53`). */
    var building: CityDataBuilding = CityDataBuilding(),

    /** Подструктура `figure` (`city/data_private.h:54–62`). */
    var figure: CityDataFigure = CityDataFigure(),

    /** Подструктура `houses` (`city/data_private.h:63`, тип `house_demands`). */
    var houses: HouseDemands = HouseDemands(),

    /** Подструктура `emperor` (`city/data_private.h:64–87`). */
    var emperor: CityDataEmperor = CityDataEmperor(),

    /** Подструктура `military` (`city/data_private.h:88–94`). */
    var military: CityDataMilitary = CityDataMilitary(),

    /** Подструктура `distant_battle` (`city/data_private.h:95–107`). */
    var distantBattle: CityDataDistantBattle = CityDataDistantBattle(),

    /** Подструктура `finance` (`city/data_private.h:108–125`). */
    var finance: CityDataFinance = CityDataFinance(),

    /** Подструктура `taxes` (`city/data_private.h:126–146`). */
    var taxes: CityDataTaxes = CityDataTaxes(),

    /** Подструктура `population` (`city/data_private.h:147–184`). */
    var population: CityDataPopulation = CityDataPopulation(),

    /** Подструктура `labor` (`city/data_private.h:185–195`). */
    var labor: CityDataLabor = CityDataLabor(),

    /** Подструктура `migration` (`city/data_private.h:196–210`). */
    var migration: CityDataMigration = CityDataMigration(),

    /** Подструктура `sentiment` (`city/data_private.h:211–223`). */
    var sentiment: CityDataSentiment = CityDataSentiment(),

    /** Подструктура `health` (`city/data_private.h:224–228`). */
    var health: CityDataHealth = CityDataHealth(),

    /** Подструктура `ratings` (`city/data_private.h:229–259`). */
    var ratings: CityDataRatings = CityDataRatings(),

    /** Подструктура `culture` (`city/data_private.h:260–266`). */
    var culture: CityDataCulture = CityDataCulture(),

    /** Подструктура `religion` (`city/data_private.h:267–275`). */
    var religion: CityDataReligion = CityDataReligion(),

    /** Подструктура `entertainment` (`city/data_private.h:276–289`). */
    var entertainment: CityDataEntertainment = CityDataEntertainment(),

    /** Подструктура `festival` (`city/data_private.h:290–309`). */
    var festival: CityDataFestival = CityDataFestival(),

    /** Подструктура `resource` (`city/data_private.h:310–336`). */
    var resource: CityDataResource = CityDataResource(),

    /** Подструктура `sound` (`city/data_private.h:337–350`). */
    var sound: CityDataSound = CityDataSound(),

    /** Подструктура `trade` (`city/data_private.h:351–360`). */
    var trade: CityDataTrade = CityDataTrade(),

    /** Подструктура `map` (`city/data_private.h:361–370`). */
    var map: CityDataMap = CityDataMap(),

    /** Подструктура `mission` (`city/data_private.h:371–381`). */
    var mission: CityDataMission = CityDataMission(),

    /** Подструктура `unused` (`city/data_private.h:382–425`). */
    var unused: CityDataUnused = CityDataUnused(),
)

/**
 * Глобальная переменная `city_data` — порт `struct city_data_t city_data;`
 * из `city/data_private.c:3`.
 *
 * В C — extern-глобал (не static), поэтому публичный top-level `val`, а не
 * `private object`: содержимое мутируется потребителями на месте (все поля
 * подструктур — `var`), сам глобал не переприсваивается. Потребители —
 * модули `city` (текущие: `Buildings.kt`, `Culture.kt`; будущие: все
 * портируемые модули `city`).
 */
val cityData = CityData()
