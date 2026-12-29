package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.buildingWarehousesRemoveResource

/**
 * Фестивали города — полный перенос модуля `city/festival.c` (+ `city/festival.h`).
 *
 * Планирование фестиваля (бог, размер, стоимость), месячный счётчик обратного
 * отсчёта и проведение праздника с эффектом настроения домов, расчёт стоимости
 * фестивалей и вина от населения, геттеры/сеттеры выбранного фестиваля.
 *
 * Типов и констант в модуле нет: размеры фестиваля — [FestivalSize]
 * (`city/Constants.kt`), ресурсы — [ResourceType] (`city/Resource.kt`),
 * состояние — подструктура `festival` глобала [cityData]
 * ([CityDataFestival], `city/DataPrivate.kt`).
 */

/**
 * Проверяет, запланирован ли фестиваль (`city_festival_is_planned`).
 *
 * @return 1, если размер запланированного фестиваля != `FESTIVAL_NONE`, иначе 0
 */
fun cityFestivalIsPlanned(): Int {
    return if (cityData.festival.planned.size != FestivalSize.NONE.value) 1 else 0
}

/**
 * Возвращает число месяцев с последнего фестиваля
 * (`city_festival_months_since_last`).
 *
 * @return `city_data.festival.months_since_festival`
 */
fun cityFestivalMonthsSinceLast(): Int {
    return cityData.festival.monthsSinceFestival
}

/**
 * Возвращает стоимость малого фестиваля (`city_festival_small_cost`).
 *
 * @return `city_data.festival.small_cost`
 */
fun cityFestivalSmallCost(): Int {
    return cityData.festival.smallCost
}

/**
 * Возвращает стоимость большого фестиваля (`city_festival_large_cost`).
 *
 * @return `city_data.festival.large_cost`
 */
fun cityFestivalLargeCost(): Int {
    return cityData.festival.largeCost
}

/**
 * Возвращает стоимость великого фестиваля (`city_festival_grand_cost`).
 *
 * @return `city_data.festival.grand_cost`
 */
fun cityFestivalGrandCost(): Int {
    return cityData.festival.grandCost
}

/**
 * Возвращает количество вина великого фестиваля (`city_festival_grand_wine`).
 *
 * @return `city_data.festival.grand_wine`
 */
fun cityFestivalGrandWine(): Int {
    return cityData.festival.grandWine
}

/**
 * Проверяет, хватает ли вина на великий фестиваль
 * (`city_festival_out_of_wine`).
 *
 * @return `city_data.festival.not_enough_wine` (1 — вина не хватает)
 */
fun cityFestivalOutOfWine(): Int {
    return cityData.festival.notEnoughWine
}

/**
 * Возвращает выбранного бога фестиваля (`city_festival_selected_god`).
 *
 * @return `city_data.festival.selected.god`
 */
fun cityFestivalSelectedGod(): Int {
    return cityData.festival.selected.god
}

/**
 * Устанавливает выбранного бога фестиваля (`city_festival_select_god`).
 *
 * @param godId Идентификатор бога фестиваля
 */
fun cityFestivalSelectGod(godId: Int) {
    cityData.festival.selected.god = godId
}

/**
 * Возвращает выбранный размер фестиваля (`city_festival_selected_size`).
 *
 * @return `city_data.festival.selected.size`
 */
fun cityFestivalSelectedSize(): Int {
    return cityData.festival.selected.size
}

/**
 * Устанавливает выбранный размер фестиваля (`city_festival_select_size`).
 *
 * Великий фестиваль отклоняется при нехватке вина: если `size` ==
 * `FESTIVAL_GRAND` и `not_enough_wine` ненулевой, выбор не изменяется и
 * возвращается 0 (в C — `int` 0/1, не `Boolean`).
 *
 * @param size Размер фестиваля (`FESTIVAL_*`)
 * @return 1 — размер установлен, 0 — великий фестиваль отклонён из-за нехватки вина
 */
fun cityFestivalSelectSize(size: Int): Int {
    if (size == FestivalSize.GRAND.value && cityData.festival.notEnoughWine != 0) {
        return 0
    }
    cityData.festival.selected.size = size
    return 1
}

/**
 * Планирует выбранный фестиваль (`city_festival_schedule`).
 *
 * Копирует `selected` в `planned` (бог и размер), выставляет `months_to_go`
 * по размеру (2/3/4), списывает стоимость через
 * [com.bsl90.exp.julius.city.cityFinanceProcessSundry] и, для великого
 * фестиваля, удаляет вино со складов. Ветвление `if / else if / else` —
 * дословно как в C: `else` — это `FESTIVAL_GRAND` без отдельной проверки.
 */
fun cityFestivalSchedule() {
    cityData.festival.planned.god = cityData.festival.selected.god
    cityData.festival.planned.size = cityData.festival.selected.size
    val cost: Int
    if (cityData.festival.selected.size == FestivalSize.SMALL.value) {
        cityData.festival.planned.monthsToGo = 2
        cost = cityData.festival.smallCost
    } else if (cityData.festival.selected.size == FestivalSize.LARGE.value) {
        cityData.festival.planned.monthsToGo = 3
        cost = cityData.festival.largeCost
    } else {
        cityData.festival.planned.monthsToGo = 4
        cost = cityData.festival.grandCost
    }

    cityFinanceProcessSundry(cost)

    if (cityData.festival.selected.size == FestivalSize.GRAND.value) {
        buildingWarehousesRemoveResource(ResourceType.WINE.value, cityData.festival.grandWine)
    }
}

/**
 * Проводит запланированный фестиваль (`throw_party`) — static-хелпер C.
 *
 * При нулевом `first_festival_effect_months` выставляет его в 12 и меняет
 * настроение домов на 7/9/12 (по размеру); иначе при нулевом
 * `second_festival_effect_months` — то же на 2/3/5; затем ставит
 * `months_since_festival` в 1, обнуляет `months_since_festival` выбранного
 * бога, публикует сообщение `MESSAGE_*_FESTIVAL` и сбрасывает `planned`.
 *
 * Расхождение с C: индексация `gods[planned.god]` — дословно, без проверки
 * границ; при мусорном `god` Kotlin бросит исключение вместо неопределённого
 * поведения C (идентификаторы богов 0–4 выставляет UI
 * `window/hold_festival.c`).
 */
private fun throwParty() {
    if (cityData.festival.firstFestivalEffectMonths <= 0) {
        cityData.festival.firstFestivalEffectMonths = 12
        when (cityData.festival.planned.size) {
            FestivalSize.SMALL.value -> citySentimentChangeHappiness(7)
            FestivalSize.LARGE.value -> citySentimentChangeHappiness(9)
            FestivalSize.GRAND.value -> citySentimentChangeHappiness(12)
        }
    } else if (cityData.festival.secondFestivalEffectMonths <= 0) {
        cityData.festival.secondFestivalEffectMonths = 12
        when (cityData.festival.planned.size) {
            FestivalSize.SMALL.value -> citySentimentChangeHappiness(2)
            FestivalSize.LARGE.value -> citySentimentChangeHappiness(3)
            FestivalSize.GRAND.value -> citySentimentChangeHappiness(5)
        }
    }
    cityData.festival.monthsSinceFestival = 1
    cityData.religion.gods[cityData.festival.planned.god].monthsSinceFestival = 0
    when (cityData.festival.planned.size) {
        FestivalSize.SMALL.value -> cityMessagePost(1, MESSAGE_SMALL_FESTIVAL, 0, 0)
        FestivalSize.LARGE.value -> cityMessagePost(1, MESSAGE_LARGE_FESTIVAL, 0, 0)
        FestivalSize.GRAND.value -> cityMessagePost(1, MESSAGE_GRAND_FESTIVAL, 0, 0)
    }
    cityData.festival.planned.size = FestivalSize.NONE.value
    cityData.festival.planned.monthsToGo = 0
}

/**
 * Месячный update фестивалей (`city_festival_update`).
 *
 * Увеличивает `months_since_festival`, уменьшает счётчики эффектов первого и
 * второго фестиваля (при ненулевых), а при запланированном фестивале
 * уменьшает `months_to_go` и при достижении нуля проводит праздник через
 * [throwParty]. Проверка `city_festival_is_planned()` — `!= 0` (C-truthy
 * `int`).
 */
fun cityFestivalUpdate() {
    cityData.festival.monthsSinceFestival++
    if (cityData.festival.firstFestivalEffectMonths != 0) {
        cityData.festival.firstFestivalEffectMonths--
    }
    if (cityData.festival.secondFestivalEffectMonths != 0) {
        cityData.festival.secondFestivalEffectMonths--
    }
    if (cityFestivalIsPlanned() != 0) {
        cityData.festival.planned.monthsToGo--
        if (cityData.festival.planned.monthsToGo <= 0) {
            throwParty()
        }
    }
}

/**
 * Рассчитывает стоимость фестивалей и вино от населения
 * (`city_festival_calculate_costs`).
 *
 * Формулы от населения: `small_cost = population / 20 + 10`, `large_cost =
 * population / 10 + 20`, `grand_cost = population / 5 + 40`, `grand_wine =
 * population / 500 + 1` (целочисленное деление, как в C; население
 * неотрицательно, поэтому усечение совпадает). При нехватке вина на складах
 * выставляет `not_enough_wine = 1` и понижает выбранный размер с
 * `FESTIVAL_GRAND` до `FESTIVAL_LARGE`. Вызывается из
 * [com.bsl90.exp.julius.city.cityCultureCalculate].
 */
fun cityFestivalCalculateCosts() {
    cityData.festival.smallCost = cityData.population.population / 20 + 10
    cityData.festival.largeCost = cityData.population.population / 10 + 20
    cityData.festival.grandCost = cityData.population.population / 5 + 40
    cityData.festival.grandWine = cityData.population.population / 500 + 1
    cityData.festival.notEnoughWine = 0
    if (cityData.resource.storedInWarehouses[ResourceType.WINE.value] < cityData.festival.grandWine) {
        cityData.festival.notEnoughWine = 1
        if (cityData.festival.selected.size == FestivalSize.GRAND.value) {
            cityData.festival.selected.size = FestivalSize.LARGE.value
        }
    }
}