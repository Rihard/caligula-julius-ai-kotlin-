package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.BuildingState
import com.bsl90.exp.julius.building.BuildingType
import com.bsl90.exp.julius.building.EntertainmentData
import com.bsl90.exp.julius.building.MAX_BUILDINGS
import com.bsl90.exp.julius.building.buildingGet

/**
 * Развлечения города — порт `city/entertainment.c` (+ `city/entertainment.h`).
 *
 * Модуль владеет счётчиками представлений четырёх зрелищ (театр, амфитеатр,
 * колизей, ипподром) в подструктуре `city_data.entertainment`: геттеры
 * счётчиков ([cityEntertainmentTheaterShows] и др.), пара геттер/сеттер флага
 * гонок на ипподроме ([cityEntertainmentSetHippodromeHasRace] /
 * [cityEntertainmentHippodromeHasRace]), суточный расчёт представлений по
 * активным зданиям ([cityEntertainmentCalculateShows]) и два одноразовых
 * сообщения «работает колизей/ипподром»
 * ([cityEntertainmentShowMessageColosseum] /
 * [cityEntertainmentShowMessageHippodrome]).
 *
 * C-потребители (`window/advisor/entertainment.c`, `figuretype/animal.c`,
 * `figure/action.c`, `widget/city_without_overlay.c`) не перенесены;
 * Kotlin-потребители — [com.bsl90.exp.julius.city.cityCultureCalculate]
 * ([cityEntertainmentCalculateShows]) и
 * [com.bsl90.exp.julius.building.spawnFigureHippodrome] /
 * [com.bsl90.exp.julius.building.spawnFigureColosseum].
 */

/**
 * Счётчик представлений театра (`city_entertainment_theater_shows`).
 *
 * @return `cityData.entertainment.theaterShows` — число представлений театра
 */
fun cityEntertainmentTheaterShows(): Int = cityData.entertainment.theaterShows

/**
 * Счётчик представлений амфитеатра (`city_entertainment_amphitheater_shows`).
 *
 * @return `cityData.entertainment.amphitheaterShows` — число представлений
 *   амфитеатра
 */
fun cityEntertainmentAmphitheaterShows(): Int = cityData.entertainment.amphitheaterShows

/**
 * Счётчик представлений колизея (`city_entertainment_colosseum_shows`).
 *
 * @return `cityData.entertainment.colosseumShows` — число представлений
 *   колизея
 */
fun cityEntertainmentColosseumShows(): Int = cityData.entertainment.colosseumShows

/**
 * Счётчик представлений ипподрома (`city_entertainment_hippodrome_shows`).
 *
 * @return `cityData.entertainment.hippodromeShows` — число представлений
 *   ипподрома
 */
fun cityEntertainmentHippodromeShows(): Int = cityData.entertainment.hippodromeShows

/**
 * Устанавливает флаг гонок на ипподроме (`city_entertainment_set_hippodrome_has_race`).
 *
 * @param hasRace Значение флага гонок
 */
fun cityEntertainmentSetHippodromeHasRace(hasRace: Int) {
    cityData.entertainment.hippodromeHasRace = hasRace
}

/**
 * Есть ли гонки на ипподроме (`city_entertainment_hippodrome_has_race`).
 *
 * @return `cityData.entertainment.hippodromeHasRace` — 1, если гонки идут
 */
fun cityEntertainmentHippodromeHasRace(): Int = cityData.entertainment.hippodromeHasRace

/**
 * Код заведения, нуждающегося в зрелищах (`city_entertainment_venue_needing_shows`).
 *
 * @return `cityData.entertainment.venueNeedingShows` — 1 — театр, 2 —
 *   амфитеатр, 3 — колизей, 4 — ипподром (выбирается в
 *   [cityEntertainmentCalculateShows])
 */
fun cityEntertainmentVenueNeedingShows(): Int = cityData.entertainment.venueNeedingShows

/**
 * Начисляет представления зрелищ по активным зданиям
 * (`city_entertainment_calculate_shows`).
 *
 * Обнуляет 9 счётчиков `cityData.entertainment.*` и обходит здания
 * `1..MAX_BUILDINGS − 1`: для каждого здания в состоянии `IN_USE` типа
 * театр/амфитеатр/колизей/ипподром увеличивает счётчик представлений или
 * взвешенный счётчик «без представлений» по `days1`/`days2` здания. В конце
 * выбирает заведение, нуждающееся в зрелищах (`venueNeedingShows` = 1–4), по
 * максимальному взвешенному счётчику.
 *
 * Расхождения с C: чтение `b->data.entertainment` — nullable-ветка union
 * (`BuildingData.entertainment: EntertainmentData?`) с нулевым дефолтом
 * `?: EntertainmentData()`: в C union всегда валидная память с нулевой
 * инициализацией, у свежепоставленного здания ветка может быть `null` —
 * нулевой дефолт эквивалентен C-нулевой инициализации (`days1 = days2 = 0` →
 * ветка «без представлений»). Особённость C, перенесённая дословно: в выборе
 * заведения три первых сравнения обновляют `worstShows` при срабатывании, а
 * ветка ипподрома выставляет код 4, **не обновляя** `worstShows`
 * (`entertainment.c:112–114`; на результат не влияет — проверка последняя).
 */
fun cityEntertainmentCalculateShows() {
    cityData.entertainment.theaterShows = 0
    cityData.entertainment.theaterNoShowsWeighted = 0
    cityData.entertainment.amphitheaterShows = 0
    cityData.entertainment.amphitheaterNoShowsWeighted = 0
    cityData.entertainment.colosseumShows = 0
    cityData.entertainment.colosseumNoShowsWeighted = 0
    cityData.entertainment.hippodromeShows = 0
    cityData.entertainment.hippodromeNoShowsWeighted = 0
    cityData.entertainment.venueNeedingShows = 0

    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value) {
            continue
        }
        val entertainment = b.data.entertainment ?: EntertainmentData()
        when (b.type) {
            BuildingType.THEATER -> {
                if (entertainment.days1 != 0) {
                    cityData.entertainment.theaterShows++
                } else {
                    cityData.entertainment.theaterNoShowsWeighted++
                }
            }
            BuildingType.AMPHITHEATER -> {
                if (entertainment.days1 != 0) {
                    cityData.entertainment.amphitheaterShows++
                } else {
                    cityData.entertainment.amphitheaterNoShowsWeighted += 2
                }
                if (entertainment.days2 != 0) {
                    cityData.entertainment.amphitheaterShows++
                } else {
                    cityData.entertainment.amphitheaterNoShowsWeighted += 2
                }
            }
            BuildingType.COLOSSEUM -> {
                if (entertainment.days1 != 0) {
                    cityData.entertainment.colosseumShows++
                } else {
                    cityData.entertainment.colosseumNoShowsWeighted += 3
                }
                if (entertainment.days2 != 0) {
                    cityData.entertainment.colosseumShows++
                } else {
                    cityData.entertainment.colosseumNoShowsWeighted += 3
                }
            }
            BuildingType.HIPPODROME -> {
                if (entertainment.days1 != 0) {
                    cityData.entertainment.hippodromeShows++
                } else {
                    cityData.entertainment.hippodromeNoShowsWeighted += 100
                }
            }
            else -> {}
        }
    }
    var worstShows = 0
    if (cityData.entertainment.theaterNoShowsWeighted > worstShows) {
        worstShows = cityData.entertainment.theaterNoShowsWeighted
        cityData.entertainment.venueNeedingShows = 1
    }
    if (cityData.entertainment.amphitheaterNoShowsWeighted > worstShows) {
        worstShows = cityData.entertainment.amphitheaterNoShowsWeighted
        cityData.entertainment.venueNeedingShows = 2
    }
    if (cityData.entertainment.colosseumNoShowsWeighted > worstShows) {
        worstShows = cityData.entertainment.colosseumNoShowsWeighted
        cityData.entertainment.venueNeedingShows = 3
    }
    if (cityData.entertainment.hippodromeNoShowsWeighted > worstShows) {
        // Особённость C (entertainment.c:112–114): worstShows не обновляется.
        cityData.entertainment.venueNeedingShows = 4
    }
}

/**
 * Показывает сообщение «работает колизей» один раз за игру
 * (`city_entertainment_show_message_colosseum`).
 *
 * @return 1, если флаг сообщения не был выставлен (флаг выставляется), иначе 0
 */
fun cityEntertainmentShowMessageColosseum(): Int {
    if (cityData.entertainment.colosseumMessageShown == 0) {
        cityData.entertainment.colosseumMessageShown = 1
        return 1
    } else {
        return 0
    }
}

/**
 * Показывает сообщение «работает ипподром» один раз за игру
 * (`city_entertainment_show_message_hippodrome`).
 *
 * @return 1, если флаг сообщения не был выставлен (флаг выставляется), иначе 0
 */
fun cityEntertainmentShowMessageHippodrome(): Int {
    if (cityData.entertainment.hippodromeMessageShown == 0) {
        cityData.entertainment.hippodromeMessageShown = 1
        return 1
    } else {
        return 0
    }
}