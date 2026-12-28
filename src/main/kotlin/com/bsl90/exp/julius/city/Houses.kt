package com.bsl90.exp.julius.city

/**
 * Городские дома — первый файл модуля `city/houses.c` (+ `city/houses.h`).
 *
 * Частичный порт: перенесены только объявления, используемые
 * `building/house_evolution.c` (структура `house_demands` и 2 функции);
 * `city_houses_calculate_culture_demands` и остальные функции модуля будут
 * добавлены при переносе модуля houses.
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
 * `city_houses_calculate_culture_demands` (не перенесён).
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
 * Сбрасывает городские требования домов (`city_houses_reset_demands`) — **заглушка**.
 *
 * Точный перенос: `city/houses.c:5` обнуляет все поля `city_data.houses`
 * (`missing.*` и `requiring.*`; NB: `missing.second_wine` намеренно не
 * очищается — C-комментарий).
 *
 * Заглушка: реализация `city/houses.c` ещё не перенесена; no-op.
 * Последствие: статическая структура не сбрасывается — на логику эволюции не
 * влияет: счётчики пишет только `has_required_goods_and_services`
 * (`building/house_evolution.c`), читает —
 * `city_houses_calculate_culture_demands` (не перенесён).
 */
fun cityHousesResetDemands() {
    // Заглушка: city/houses.c обнуляет city_data.houses.
}

/**
 * Возвращает требования городских домов (`city_houses_demands`) — **заглушка**.
 *
 * Точный перенос: `city/houses.c:31` возвращает `&city_data.houses;` —
 * указатель на статическую структуру в `city_data`.
 *
 * Заглушка: реализация `city/houses.c` ещё не перенесена; возвращается новый
 * [HouseDemands] по умолчанию — zero-init, то же значение, что у нетронутого
 * static. Последствие: накопленные требования не переживают вызов (каждый
 * вызов — новый экземпляр); на логику эволюции не влияет (см.
 * [cityHousesResetDemands]).
 *
 * @return Требования городских домов (всегда новый экземпляр со значениями по умолчанию)
 */
fun cityHousesDemands(): HouseDemands = HouseDemands()