package com.bsl90.exp.julius.city

/**
 * Константы города — полный порт header-only модуля `city/constants.h`.
 *
 * Один C-модуль — один Kotlin-файл: у модуля нет `.c`-файла, только
 * заголовок с шестью enum-типами городских констант (37 членов суммарно),
 * разделяемыми модулями города, окна советников и диалогов. Enum-типы
 * перенесены в порядке C-источника; имена членов — C-имена без префикса
 * типа (прецедент [com.bsl90.exp.julius.city.ResourceType]), C-имя и
 * значение каждого члена зафиксированы в его KDoc.
 *
 * C-потребители (`city/ratings.c`, `city/sentiment.c`, `city/migration.c`,
 * `city/culture.c`, `city/gods.c`, `city/resource.c`, `city/festival.c`,
 * `city/data.c`, `window/advisors.c`, файлы `window/advisor/`,
 * `window/message_dialog.c`, `window/resource_settings.c`,
 * `figure/phrase.c`, `empire/empire.c`) ещё не портированы; единственный
 * портированный потребитель — [com.bsl90.exp.julius.building.ConstructionWarning]
 * (алиас [TRADE_STATUS_IMPORT]).
 */

/**
 * Тип советника — порт enum `advisor_type` из `city/constants.h:4–18`.
 *
 * Идентификатор вкладки/советника окна советников (`window/advisors.c`,
 * файлы `window/advisor/`); в C хранится и сравнивается как целое число.
 */
enum class AdvisorType(val value: Int) {
    /** ADVISOR_NONE = 0 */
    NONE(0),

    /** ADVISOR_LABOR = 1 */
    LABOR(1),

    /** ADVISOR_MILITARY = 2 */
    MILITARY(2),

    /** ADVISOR_IMPERIAL = 3 */
    IMPERIAL(3),

    /** ADVISOR_RATINGS = 4 */
    RATINGS(4),

    /** ADVISOR_TRADE = 5 */
    TRADE(5),

    /** ADVISOR_POPULATION = 6 */
    POPULATION(6),

    /** ADVISOR_HEALTH = 7 */
    HEALTH(7),

    /** ADVISOR_EDUCATION = 8 */
    EDUCATION(8),

    /** ADVISOR_ENTERTAINMENT = 9 */
    ENTERTAINMENT(9),

    /** ADVISOR_RELIGION = 10 */
    RELIGION(10),

    /** ADVISOR_FINANCIAL = 11 */
    FINANCIAL(11),

    /** ADVISOR_CHIEF = 12 */
    CHIEF(12);

    companion object {
        /**
         * Находит советника по числовому значению.
         *
         * @param value Числовое значение советника
         * @return Советник или `null`, если не найден
         */
        fun fromValue(value: Int): AdvisorType? = entries.find { it.value == value }
    }
}

/**
 * Причина плохого настроения города — порт enum `low_mood_cause` из
 * `city/constants.h:20–27`.
 *
 * Причина низкого настроения (недовольства) жителей; в C хранится в
 * `city_data` как `int32_t` (`city/data_private.h:219`), потребители —
 * `city/sentiment.c`, `city/ratings.c`, `city/migration.c`,
 * `window/message_dialog.c`.
 */
enum class LowMoodCause(val value: Int) {
    /** LOW_MOOD_CAUSE_NONE = 0 */
    NONE(0),

    /** LOW_MOOD_CAUSE_NO_FOOD = 1 */
    NO_FOOD(1),

    /** LOW_MOOD_CAUSE_NO_JOBS = 2 */
    NO_JOBS(2),

    /** LOW_MOOD_CAUSE_HIGH_TAXES = 3 */
    HIGH_TAXES(3),

    /** LOW_MOOD_CAUSE_LOW_WAGES = 4 */
    LOW_WAGES(4),

    /** LOW_MOOD_CAUSE_MANY_TENTS = 5 */
    MANY_TENTS(5);

    companion object {
        /**
         * Находит причину по числовому значению.
         *
         * @param value Числовое значение причины
         * @return Причина или `null`, если не найдена
         */
        fun fromValue(value: Int): LowMoodCause? = entries.find { it.value == value }
    }
}

/**
 * Причина отсутствия иммиграции — порт enum `no_immigration_cause` из
 * `city/constants.h:29–36`.
 *
 * Причина, по которой в город не прибывает иммигрантов; в C хранится в
 * `city_data` как `int32_t` (`city/data_private.h:206`), потребитель —
 * `city/migration.c`.
 */
enum class NoImmigrationCause(val value: Int) {
    /** NO_IMMIGRATION_LOW_WAGES = 0 */
    LOW_WAGES(0),

    /** NO_IMMIGRATION_NO_JOBS = 1 */
    NO_JOBS(1),

    /** NO_IMMIGRATION_NO_FOOD = 2 */
    NO_FOOD(2),

    /** NO_IMMIGRATION_HIGH_TAXES = 3 */
    HIGH_TAXES(3),

    /** NO_IMMIGRATION_MANY_TENTS = 4 */
    MANY_TENTS(4),

    /** NO_IMMIGRATION_LOW_MOOD = 5 */
    LOW_MOOD(5);

    companion object {
        /**
         * Находит причину по числовому значению.
         *
         * @param value Числовое значение причины
         * @return Причина или `null`, если не найдена
         */
        fun fromValue(value: Int): NoImmigrationCause? = entries.find { it.value == value }
    }
}

/**
 * Размер фестиваля — порт enum `festival_size` из `city/constants.h:38–43`.
 *
 * Размер празднества; потребители — `city/festival.c`, `city/data.c`.
 * Kotlin-потребителей пока нет: модуль `city/festival.c` не перенесён.
 */
enum class FestivalSize(val value: Int) {
    /** FESTIVAL_NONE = 0 */
    NONE(0),

    /** FESTIVAL_SMALL = 1 */
    SMALL(1),

    /** FESTIVAL_LARGE = 2 */
    LARGE(2),

    /** FESTIVAL_GRAND = 3 */
    GRAND(3);

    companion object {
        /**
         * Находит размер по числовому значению.
         *
         * @param value Числовое значение размера
         * @return Размер или `null`, если не найден
         */
        fun fromValue(value: Int): FestivalSize? = entries.find { it.value == value }
    }
}

/**
 * Тип бога — порт enum `god_type` из `city/constants.h:45–51`.
 *
 * Пять богов города (культы/храмы); потребители — `city/culture.c`
 * (`city_culture_coverage_religion(god_type god)`, `city/culture.h:15`),
 * `city/gods.c`, `window/advisor/religion.c`.
 */
enum class GodType(val value: Int) {
    /** GOD_CERES = 0 */
    CERES(0),

    /** GOD_NEPTUNE = 1 */
    NEPTUNE(1),

    /** GOD_MERCURY = 2 */
    MERCURY(2),

    /** GOD_MARS = 3 */
    MARS(3),

    /** GOD_VENUS = 4 */
    VENUS(4);

    companion object {
        /**
         * Находит бога по числовому значению.
         *
         * @param value Числовое значение бога
         * @return Бог или `null`, если не найден
         */
        fun fromValue(value: Int): GodType? = entries.find { it.value == value }
    }
}

/**
 * Статус торговли ресурсом — порт enum `resource_trade_status` из
 * `city/constants.h:53–57`.
 *
 * Направление торговли ресурсом; C-прототип потребителя —
 * `resource_trade_status city_resource_trade_status(resource_type resource)`
 * (`city/resource.h:31`), также `window/advisor/trade.c`. Kotlin-заглушка
 * [com.bsl90.exp.julius.city.cityResourceTradeStatus] пока возвращает `Int`
 * 0 (`city/Resource.kt`); типизация появится при порте `city/resource.c`.
 */
enum class ResourceTradeStatus(val value: Int) {
    /** TRADE_STATUS_NONE = 0 */
    NONE(0),

    /** TRADE_STATUS_IMPORT = 1 */
    IMPORT(1),

    /** TRADE_STATUS_EXPORT = 2 */
    EXPORT(2);

    companion object {
        /**
         * Находит статус по числовому значению.
         *
         * @param value Числовое значение статуса
         * @return Статус или `null`, если не найден
         */
        fun fromValue(value: Int): ResourceTradeStatus? = entries.find { it.value == value }
    }
}

/**
 * Статус торговли «импорт» (`TRADE_STATUS_IMPORT = 1` — член [IMPORT] enum
 * [ResourceTradeStatus] из `city/constants.h:55`).
 *
 * Совместимый top-level алиас, перенесённый частичным портом `Constants.kt`
 * до появления enum-типов: вызывающий код
 * [com.bsl90.exp.julius.building.ConstructionWarning] (5 сравнений с
 * результатом [com.bsl90.exp.julius.city.cityResourceTradeStatus])
 * импортирует именно его. Удаление алиаса — при переводе
 * `ConstructionWarning.kt` на [ResourceTradeStatus].
 */
const val TRADE_STATUS_IMPORT = 1