package com.bsl90.exp.julius.city

/**
 * Городские дома — требования городских домов: порт модуля `city/houses.c`
 * (+ `city/houses.h`).
 *
 * Тип [HouseDemands] (порт `house_demands` из `city/houses.h:4–34`) со
 * счётчиками нехватки товаров/услуг (`missing`), требуемых зданий
 * (`requiring`) и 4 верхними счётчиками культуры; сброс требований
 * ([cityHousesResetDemands]), геттер статической структуры
 * ([cityHousesDemands]) и расчёт счётчиков культуры из счётчиков нехватки
 * ([cityHousesCalculateCultureDemands]).
 */

/**
 * Требования городских домов — порт структуры `house_demands`
 * из `city/houses.h:4–34`.
 *
 * C-структура мутируется через указатель (`house_demands *`), поэтому все
 * поля — `var`. Счётчики `missing.*` увеличиваются
 * `has_required_goods_and_services` (`building/house_evolution.c`) при
 * нехватке товара/услуги; `requiring.*` — при наличии требования; 4 верхних
 * счётчика (`health`, `religion`, `education`, `entertainment`) заполняет
 * [cityHousesCalculateCultureDemands].
 */
data class HouseDemands(
    /** Вложенная структура `missing` — недостающие товары и услуги. */
    val missing: Missing = Missing(),

    /** Вложенная структура `requiring` — требуемые здания. */
    val requiring: Requiring = Requiring(),

    /** int health — требование здоровья (счётчик культуры). */
    var health: Int = 0,

    /** int religion — требование религии (счётчик культуры). */
    var religion: Int = 0,

    /** int education — требование образования (счётчик культуры). */
    var education: Int = 0,

    /** int entertainment — требование развлечений (счётчик культуры). */
    var entertainment: Int = 0,
) {
    /**
     * Недостающие товары и услуги (`missing` из `city/houses.h:5–21`) —
     * счётчики нехватки, увеличиваемые
     * `has_required_goods_and_services` (`building/house_evolution.c`).
     */
    data class Missing(
        /** int well — не хватает колодца. */
        var well: Int = 0,

        /** int fountain — не хватает фонтана. */
        var fountain: Int = 0,

        /** int entertainment — не хватает развлечений (нет ни одного). */
        var entertainment: Int = 0,

        /** int more_entertainment — не хватает развлечений (нужно больше). */
        var moreEntertainment: Int = 0,

        /** int education — не хватает образования (нет ни одного). */
        var education: Int = 0,

        /** int more_education — не хватает образования (нужно больше). */
        var moreEducation: Int = 0,

        /** int religion — не хватает религии (первый бог). */
        var religion: Int = 0,

        /** int second_religion — не хватает второго бога. */
        var secondReligion: Int = 0,

        /** int third_religion — не хватает третьего бога. */
        var thirdReligion: Int = 0,

        /** int barber — не хватает парикмахерской. */
        var barber: Int = 0,

        /** int bathhouse — не хватает бани. */
        var bathhouse: Int = 0,

        /** int clinic — не хватает клиники. */
        var clinic: Int = 0,

        /** int hospital — не хватает госпиталя. */
        var hospital: Int = 0,

        /** int food — не хватает видов еды. */
        var food: Int = 0,

        /** int second_wine — не хватает второго сорта вина. */
        var secondWine: Int = 0,
    )

    /**
     * Требуемые здания (`requiring` из `city/houses.h:22–29`) — счётчики
     * выполненных требований, увеличиваемые
     * `has_required_goods_and_services` (`building/house_evolution.c`).
     */
    data class Requiring(
        /** int school — требуется школа. */
        var school: Int = 0,

        /** int library — требуется библиотека. */
        var library: Int = 0,

        /** int barber — требуется парикмахерская. */
        var barber: Int = 0,

        /** int bathhouse — требуется баня. */
        var bathhouse: Int = 0,

        /** int clinic — требуется клиника. */
        var clinic: Int = 0,

        /** int religion — требуется религия (храм). */
        var religion: Int = 0,
    )
}

/**
 * Сбрасывает городские требования домов (`city_houses_reset_demands`,
 * `city/houses.c:5–29`).
 *
 * Обнуляет все поля `cityData.houses.missing.*` **кроме** `secondWine`
 * (C-комментарий «NB: second_wine purposely not cleared», `houses.c:21`) и
 * все поля `cityData.houses.requiring.*`. Верхние счётчики культуры
 * (`health`, `religion`, `education`, `entertainment`) не сбрасываются.
 */
fun cityHousesResetDemands() {
    cityData.houses.missing.fountain = 0
    cityData.houses.missing.well = 0
    cityData.houses.missing.entertainment = 0
    cityData.houses.missing.moreEntertainment = 0
    cityData.houses.missing.education = 0
    cityData.houses.missing.moreEducation = 0
    cityData.houses.missing.religion = 0
    cityData.houses.missing.secondReligion = 0
    cityData.houses.missing.thirdReligion = 0
    cityData.houses.missing.barber = 0
    cityData.houses.missing.bathhouse = 0
    cityData.houses.missing.clinic = 0
    cityData.houses.missing.hospital = 0
    cityData.houses.missing.food = 0
    // NB: secondWine purposely not cleared

    cityData.houses.requiring.school = 0
    cityData.houses.requiring.library = 0
    cityData.houses.requiring.barber = 0
    cityData.houses.requiring.bathhouse = 0
    cityData.houses.requiring.clinic = 0
    cityData.houses.requiring.religion = 0
}

/**
 * Возвращает требования городских домов (`city_houses_demands`,
 * `city/houses.c:31–34`).
 *
 * C-функция возвращает указатель `&city_data.houses` — на статическую
 * структуру в `city_data`; Kotlin-порт возвращает ссылку на тот же экземпляр
 * [cityData].houses, а не копию: мутации результата накапливаются в
 * `cityData.houses`, как в C (советники читают ту же структуру позже).
 *
 * @return Требования городских домов — ссылка на `cityData.houses`
 */
fun cityHousesDemands(): HouseDemands = cityData.houses

/**
 * Рассчитывает счётчики культуры из счётчиков нехватки
 * (`city_houses_calculate_culture_demands`, `city/houses.c:36–86`).
 *
 * Заполняет 4 верхних счётчика `cityData.houses` из `missing.*`:
 * - **здоровье** — цепочка максимумов `bathhouse → barber → clinic →
 *   hospital` (значения 1–4); C-quirk: `max` обновляется после первых
 *   трёх, но **не** после `hospital` (`houses.c:53–55`) — сохраняется
 *   дословно;
 * - **образование** — трёхветвевое сравнение `moreEducation` и `education`
 *   (1 — школы/академии, 2 — библиотеки, 3 — «нужно больше образования» при
 *   равенстве и хотя бы одном ненулевом);
 * - **развлечения** — двухветвевое сравнение `entertainment` и
 *   `moreEntertainment` (1 или 2);
 * - **религия** — цепочка максимумов `religion → secondReligion →
 *   thirdReligion` (значения 1–3); `max` переиспользуется из секции
 *   здоровья и сбрасывается в 0 перед секцией (`houses.c:74`); C-quirk:
 *   `max` обновляется после первых двух, но **не** после `thirdReligion`
 *   (`houses.c:83–85`) — сохраняется дословно.
 */
fun cityHousesCalculateCultureDemands() {
    // health
    cityData.houses.health = 0
    var max = 0
    if (cityData.houses.missing.bathhouse > max) {
        cityData.houses.health = 1
        max = cityData.houses.missing.bathhouse
    }
    if (cityData.houses.missing.barber > max) {
        cityData.houses.health = 2
        max = cityData.houses.missing.barber
    }
    if (cityData.houses.missing.clinic > max) {
        cityData.houses.health = 3
        max = cityData.houses.missing.clinic
    }
    if (cityData.houses.missing.hospital > max) {
        cityData.houses.health = 4
    }
    // education
    cityData.houses.education = 0
    if (cityData.houses.missing.moreEducation > cityData.houses.missing.education) {
        cityData.houses.education = 1 // schools(academies?)
    } else if (cityData.houses.missing.moreEducation < cityData.houses.missing.education) {
        cityData.houses.education = 2 // libraries
    } else if (cityData.houses.missing.moreEducation != 0 || cityData.houses.missing.education != 0) {
        cityData.houses.education = 3 // more education
    }
    // entertainment
    cityData.houses.entertainment = 0
    if (cityData.houses.missing.entertainment > cityData.houses.missing.moreEntertainment) {
        cityData.houses.entertainment = 1
    } else if (cityData.houses.missing.moreEntertainment != 0) {
        cityData.houses.entertainment = 2
    }
    // religion
    cityData.houses.religion = 0
    max = 0
    if (cityData.houses.missing.religion > max) {
        cityData.houses.religion = 1
        max = cityData.houses.missing.religion
    }
    if (cityData.houses.missing.secondReligion > max) {
        cityData.houses.religion = 2
        max = cityData.houses.missing.secondReligion
    }
    if (cityData.houses.missing.thirdReligion > max) {
        cityData.houses.religion = 3
    }
}