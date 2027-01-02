package com.bsl90.exp.julius.core

/**
 * Locale — модуль `core/locale.c` + `core/locale.h`: язык игры (локализация).
 *
 * **Заглушка**: перенесён только enum [LanguageType] (C `language_type` из
 * `core/locale.h:7–28`) — зависимость модуля `core/encoding.c`
 * ([encodingDetermine] выбирает кодировку по языку). Функции `locale_*` из
 * `core/locale.h` (`locale_determine_language`,
 * `locale_last_determined_language`, `locale_year_before_ad`,
 * `locale_translate_money_dn`, `locale_paragraph_indent`,
 * `locale_translate_rank_autosaves`) **не** переносятся — `encoding.c` их не
 * вызывает; реальная реализация появится при переносе модуля `core/locale.c`.
 *
 * C-потребители (справочно): `core/encoding.c` ([encodingDetermine] —
 * параметр `language_type`), `core/encoding.h` (include `core/locale.h`),
 * `game/game.c`, `translation/translation.c`, `city/message.c` и др.
 * Kotlin-потребители: [encodingDetermine] (`core/Encoding.kt`).
 */

/**
 * Язык игры — порт enum `language_type` из `core/locale.h:7–28` —
 * **заглушка**.
 *
 * Числовые значения совпадают с C-перечислением (порядок объявления, C
 * присваивает 0…16 последовательно). Реальная реализация модуля —
 * `core/locale.c` (`locale_determine_language` определяет язык из языкового
 * файла); перенесена только часть, нужная `core/encoding.c`: [encodingDetermine]
 * выбирает таблицу кодировок по значению языка. Расхождений нет — значения
 * точные; пометка **заглушка** нужна, потому что модуль `core/locale` ещё не
 * перенесён (функции `locale_*` появятся при его переносе в этот файл).
 */
enum class LanguageType(val value: Int) {
    /** LANGUAGE_UNKNOWN = 0 */
    UNKNOWN(0),

    // Official Sierra versions
    /** LANGUAGE_ENGLISH = 1 */
    ENGLISH(1),

    /** LANGUAGE_FRENCH = 2 */
    FRENCH(2),

    /** LANGUAGE_GERMAN = 3 */
    GERMAN(3),

    /** LANGUAGE_ITALIAN = 4 */
    ITALIAN(4),

    /** LANGUAGE_SPANISH = 5 */
    SPANISH(5),

    // Translations done by other publishers
    /** LANGUAGE_JAPANESE = 6 */
    JAPANESE(6),

    /** LANGUAGE_KOREAN = 7 */
    KOREAN(7),

    /** LANGUAGE_POLISH = 8 */
    POLISH(8),

    /** LANGUAGE_PORTUGUESE = 9 */
    PORTUGUESE(9),

    /** LANGUAGE_RUSSIAN = 10 */
    RUSSIAN(10),

    /** LANGUAGE_SWEDISH = 11 */
    SWEDISH(11),

    /** LANGUAGE_SIMPLIFIED_CHINESE = 12 */
    SIMPLIFIED_CHINESE(12),

    /** LANGUAGE_TRADITIONAL_CHINESE = 13 */
    TRADITIONAL_CHINESE(13),

    // Fan translations
    /** LANGUAGE_CZECH = 14 */
    CZECH(14),

    /** LANGUAGE_GREEK = 15 */
    GREEK(15),

    /** LANGUAGE_MAX_ITEMS = 16 — граница диапазона языков (C использует как sentinel) */
    MAX_ITEMS(16);

    companion object {
        /**
         * Возвращает язык по его числовому значению или `null`.
         */
        fun fromValue(value: Int): LanguageType? = entries.firstOrNull { it.value == value }
    }
}