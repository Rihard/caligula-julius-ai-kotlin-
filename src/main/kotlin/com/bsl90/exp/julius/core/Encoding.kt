package com.bsl90.exp.julius.core

/**
 * Encoding — модуль `core/encoding.c` + `core/encoding.h`: центральная
 * кодировка Julius (внутренняя кодировка ↔ UTF-8 ↔ UTF-16).
 *
 * Определяет кодировку по языку игры ([encodingDetermine]), строит прямые и
 * обратные таблицы «внутренний код ↔ UTF-8» (включая декомпозицию для macOS),
 * конвертирует строки ([encodingToUtf8], [encodingFromUtf8],
 * [encodingUtf16ToUtf8], [encodingUtf8ToUtf16]), проверяет отображаемость
 * символа ([encodingCanDisplay]) и размер UTF-8-символа
 * ([encodingGetUtf8CharacterBytes]). Состав: enum [EncodingType] (9 значений),
 * структуры [LetterCode] и [FromUtf8Lookup], пять таблиц [highToUtf8Default] /
 * [highToUtf8Eastern] / [highToUtf8Czech] / [highToUtf8Cyrillic] /
 * [highToUtf8Greek] (по 128 записей), статическое состояние [EncodingData],
 * 11 приватных хелперов и 10 публичных функций.
 *
 * C-потребители (12 файлов, справочно): `game/game.c` ([encodingDetermine] /
 * [encodingGet]), `window/file_dialog.c`, `game/file.c` ([encodingToUtf8] /
 * [encodingSystemUsesDecomposed]), `input/keyboard.c` ([encodingIsMultibyte]),
 * `input/keys.c` ([encodingCanDisplay]), `city/message.c`,
 * `translation/translation.c`, `platform/julius.c`, `platform/vita/vita_keyboard.c`,
 * `platform/switch/switch.c`, `window/config.c`, `window/cck_selection.c` —
 * прочие вызовы. Kotlin-потребители: `city/Message.kt` ([encodingToUtf8] в
 * `hasVideo`) и четыре подмодуля кодировок ([encodingGetUtf8CharacterBytes] в
 * `fromUtf8`).
 *
 * Зависимости: `core/encoding_japanese.h` → [encodingJapaneseInit] /
 * [encodingJapaneseToUtf8] / [encodingJapaneseFromUtf8] (есть в
 * `core/EncodingJapanese.kt`); `core/encoding_korean.h` → [encodingKoreanInit]
 * / [encodingKoreanToUtf8] / [encodingKoreanFromUtf8] (есть в
 * `core/EncodingKorean.kt`); `core/encoding_simp_chinese.h` →
 * [encodingSimpChineseInit] / [encodingSimpChineseToUtf8] /
 * [encodingSimpChineseFromUtf8] (есть в `core/EncodingSimpChinese.kt`);
 * `core/encoding_trad_chinese.h` → [encodingTradChineseInit] /
 * [encodingTradChineseToUtf8] / [encodingTradChineseFromUtf8] (есть в
 * `core/EncodingTradChinese.kt`); `core/locale.h` → [LanguageType] (заглушка в
 * `core/Locale.kt`); `core/string.h` → не используется (include есть в C, но
 * ни одна string-функция не вызывается).
 */

/**
 * Количество записей в таблицах «внутренний код ↔ UTF-8» (C `#define
 * HIGH_CHAR_COUNT 128`, `encoding.c:12`): байты 0x80–0xFF внутренней
 * кодировки — 128 значений.
 */
const val HIGH_CHAR_COUNT = 128

/**
 * Кодировка — порт enum `encoding_type` из `core/encoding.h:11–21`.
 *
 * Числовые значения совпадают с C-перечислением (коды Windows-125x / Big5 /
 * GB2312 / Shift-JIS / Korean). Значение [CZECH] = 12502 — «странный» C-значение
 * (вероятно, опечатка вместо 1250), перенесено как есть: транслитерация, не
 * исправление (`type-mapping.md`: числа обязательно сохраняются).
 */
enum class EncodingType(val value: Int) {
    /** ENCODING_WESTERN_EUROPE = 1252 — Windows-1252 (западная Европа) */
    WESTERN_EUROPE(1252),

    /** ENCODING_EASTERN_EUROPE = 1250 — Windows-1250 (центральная/восточная Европа) */
    EASTERN_EUROPE(1250),

    /** ENCODING_CZECH = 12502 — чешский фан-перевод (смесь 1250/1252; значение как в C) */
    CZECH(12502),

    /** ENCODING_CYRILLIC = 1251 — Windows-1251 (кириллица) */
    CYRILLIC(1251),

    /** ENCODING_GREEK = 1253 — Windows-1253 (грецкая) */
    GREEK(1253),

    /** ENCODING_TRADITIONAL_CHINESE = 950 — Big5 (традиционная китайская) */
    TRADITIONAL_CHINESE(950),

    /** ENCODING_SIMPLIFIED_CHINESE = 936 — GB2312 (упрощённая китайская) */
    SIMPLIFIED_CHINESE(936),

    /** ENCODING_JAPANESE = 932 — Shift-JIS (японская) */
    JAPANESE(932),

    /** ENCODING_KOREAN = 949 — Korean (корейская) */
    KOREAN(949);

    companion object {
        /**
         * Возвращает кодировку по её числовому значению или `null`.
         */
        fun fromValue(value: Int): EncodingType? = entries.firstOrNull { it.value == value }
    }
}

/**
 * Код внутреннего символа — порт структуры `letter_code`
 * (`encoding.c:14–20`).
 *
 * @property internalValue Внутренний код (C `uint8_t internal_value` → `Int`;
 *   0x80–0xFF в таблицах)
 * @property bytes Количество значимых байт в [utf8Value] (C `int bytes`)
 * @property utf8Value Байты UTF-8 (C `uint8_t utf8_value[3]` → `IntArray` из 3
 *   элементов, дополненного нулями — C-нулевая инициализация)
 * @property bytesDecomposed Количество значимых байт в [utf8Decomposed]
 *   (C `int bytes_decomposed`; 0 — декомпозиция отсутствует)
 * @property utf8Decomposed Байты UTF-8 в декомпозированной форме (C
 *   `uint8_t utf8_decomposed[4]` → `IntArray` из 4 элементов, дополненного
 *   нулями; пустой массив — декомпозиция отсутствует)
 *
 * `IntArray` внутри `data class` — `equals`/`hashCode` по ссылке; для таблиц
 * это не важно (поиск идёт по компаратору, не по `equals`). Поля
 * [bytesDecomposed]/[utf8Decomposed] со значениями по умолчанию: C-записи вида
 * `{0x80, 3, {0xe2, 0x82, 0xac}}` задают только три первых поля, остальные
 * нулевые (позиционная инициализация C).
 */
data class LetterCode(
    val internalValue: Int,
    val bytes: Int,
    val utf8Value: IntArray,
    val bytesDecomposed: Int = 0,
    val utf8Decomposed: IntArray = intArrayOf(),
)

/**
 * Запись обратной таблицы «UTF-8 → внутренний код» — порт структуры
 * `from_utf8_lookup` (`encoding.c:22–25`).
 *
 * @property utf8 Код UTF-8 (C `uint32_t utf8` → `Int`; собирается из байтов
 *   [calculateUtf8Value])
 * @property code Указатель на код внутреннего символа (C `const letter_code
 *   *code` → nullable-ссылка; `null` — C `NULL` до заполнения в
 *   [buildReverseLookupTable]/[buildDecomposedLookupTable])
 *
 * Поля — `var`: C их присваивает при построении обратных таблиц.
 */
data class FromUtf8Lookup(var utf8: Int, var code: LetterCode?)
/**
 * Прямая таблица «внутренний код → UTF-8» для западноевропейской кодировки —
 * C `HIGH_TO_UTF8_DEFAULT[HIGH_CHAR_COUNT]` (`encoding.c:27–156`): 128 записей,
 * индекс = внутренний код − 0x80 (Windows-1252, язык по умолчанию).
 */
private val highToUtf8Default: Array<LetterCode> = arrayOf(
    LetterCode(0x80, 3, intArrayOf(0xe2, 0x82, 0xac)),
    LetterCode(0x81, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x82, 3, intArrayOf(0xe2, 0x80, 0x9a)),
    LetterCode(0x83, 2, intArrayOf(0xc6, 0x92, 0x0)),
    LetterCode(0x84, 3, intArrayOf(0xe2, 0x80, 0x9e)),
    LetterCode(0x85, 3, intArrayOf(0xe2, 0x80, 0xa6)),
    LetterCode(0x86, 3, intArrayOf(0xe2, 0x80, 0xa0)),
    LetterCode(0x87, 3, intArrayOf(0xe2, 0x80, 0xa1)),
    LetterCode(0x88, 2, intArrayOf(0xcb, 0x86, 0x0)),
    LetterCode(0x89, 3, intArrayOf(0xe2, 0x80, 0xb0)),
    LetterCode(0x8a, 2, intArrayOf(0xc5, 0xa0, 0x0)),
    LetterCode(0x8b, 3, intArrayOf(0xe2, 0x80, 0xb9)),
    LetterCode(0x8c, 2, intArrayOf(0xc5, 0x92, 0x0)),
    LetterCode(0x8d, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x8e, 2, intArrayOf(0xc5, 0xbd, 0x0)),
    LetterCode(0x8f, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x90, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x91, 3, intArrayOf(0xe2, 0x80, 0x98)),
    LetterCode(0x92, 3, intArrayOf(0xe2, 0x80, 0x99)),
    LetterCode(0x93, 3, intArrayOf(0xe2, 0x80, 0x9c)),
    LetterCode(0x94, 3, intArrayOf(0xe2, 0x80, 0x9d)),
    LetterCode(0x95, 3, intArrayOf(0xe2, 0x80, 0xa2)),
    LetterCode(0x96, 3, intArrayOf(0xe2, 0x80, 0x93)),
    LetterCode(0x97, 3, intArrayOf(0xe2, 0x80, 0x94)),
    LetterCode(0x98, 2, intArrayOf(0xcb, 0x9c, 0x0)),
    LetterCode(0x99, 3, intArrayOf(0xe2, 0x84, 0xa2)),
    LetterCode(0x9a, 2, intArrayOf(0xc5, 0xa1, 0x0)),
    LetterCode(0x9b, 3, intArrayOf(0xe2, 0x80, 0xba)),
    LetterCode(0x9c, 2, intArrayOf(0xc5, 0x93, 0x0)),
    LetterCode(0x9d, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x9e, 2, intArrayOf(0xc5, 0xbe, 0x0)),
    LetterCode(0x9f, 2, intArrayOf(0xc5, 0xb8, 0x0)),
    LetterCode(0xa0, 2, intArrayOf(0xc2, 0xa0, 0x0)),
    LetterCode(0xa1, 2, intArrayOf(0xc2, 0xa1, 0x0)),
    LetterCode(0xa2, 2, intArrayOf(0xc2, 0xa2, 0x0)),
    LetterCode(0xa3, 2, intArrayOf(0xc2, 0xa3, 0x0)),
    LetterCode(0xa4, 2, intArrayOf(0xc2, 0xa4, 0x0)),
    LetterCode(0xa5, 2, intArrayOf(0xc2, 0xa5, 0x0)),
    LetterCode(0xa6, 2, intArrayOf(0xc2, 0xa6, 0x0)),
    LetterCode(0xa7, 2, intArrayOf(0xc2, 0xa7, 0x0)),
    LetterCode(0xa8, 2, intArrayOf(0xc2, 0xa8, 0x0)),
    LetterCode(0xa9, 2, intArrayOf(0xc2, 0xa9, 0x0)),
    LetterCode(0xaa, 2, intArrayOf(0xc2, 0xaa, 0x0)),
    LetterCode(0xab, 2, intArrayOf(0xc2, 0xab, 0x0)),
    LetterCode(0xac, 2, intArrayOf(0xc2, 0xac, 0x0)),
    LetterCode(0xad, 2, intArrayOf(0xc2, 0xad, 0x0)),
    LetterCode(0xae, 2, intArrayOf(0xc2, 0xae, 0x0)),
    LetterCode(0xaf, 2, intArrayOf(0xc2, 0xaf, 0x0)),
    LetterCode(0xb0, 2, intArrayOf(0xc2, 0xb0, 0x0)),
    LetterCode(0xb1, 2, intArrayOf(0xc2, 0xb1, 0x0)),
    LetterCode(0xb2, 2, intArrayOf(0xc2, 0xb2, 0x0)),
    LetterCode(0xb3, 2, intArrayOf(0xc2, 0xb3, 0x0)),
    LetterCode(0xb4, 2, intArrayOf(0xc2, 0xb4, 0x0)),
    LetterCode(0xb5, 2, intArrayOf(0xc2, 0xb5, 0x0)),
    LetterCode(0xb6, 2, intArrayOf(0xc2, 0xb6, 0x0)),
    LetterCode(0xb7, 2, intArrayOf(0xc2, 0xb7, 0x0)),
    LetterCode(0xb8, 2, intArrayOf(0xc2, 0xb8, 0x0)),
    LetterCode(0xb9, 2, intArrayOf(0xc2, 0xb9, 0x0)),
    LetterCode(0xba, 2, intArrayOf(0xc2, 0xba, 0x0)),
    LetterCode(0xbb, 2, intArrayOf(0xc2, 0xbb, 0x0)),
    LetterCode(0xbc, 2, intArrayOf(0xc2, 0xbc, 0x0)),
    LetterCode(0xbd, 2, intArrayOf(0xc2, 0xbd, 0x0)),
    LetterCode(0xbe, 2, intArrayOf(0xc2, 0xbe, 0x0)),
    LetterCode(0xbf, 2, intArrayOf(0xc2, 0xbf, 0x0)),
    LetterCode(0xc0, 2, intArrayOf(0xc3, 0x80, 0x0), 3, intArrayOf(0x41, 0xcc, 0x80, 0x0)),
    LetterCode(0xc1, 2, intArrayOf(0xc3, 0x81, 0x0), 3, intArrayOf(0x41, 0xcc, 0x81, 0x0)),
    LetterCode(0xc2, 2, intArrayOf(0xc3, 0x82, 0x0), 3, intArrayOf(0x41, 0xcc, 0x82, 0x0)),
    LetterCode(0xc3, 2, intArrayOf(0xc3, 0x83, 0x0), 3, intArrayOf(0x41, 0xcc, 0x83, 0x0)),
    LetterCode(0xc4, 2, intArrayOf(0xc3, 0x84, 0x0), 3, intArrayOf(0x41, 0xcc, 0x88, 0x0)),
    LetterCode(0xc5, 2, intArrayOf(0xc3, 0x85, 0x0), 3, intArrayOf(0x41, 0xcc, 0x8a, 0x0)),
    LetterCode(0xc6, 2, intArrayOf(0xc3, 0x86, 0x0)),  // AE
    LetterCode(0xc7, 2, intArrayOf(0xc3, 0x87, 0x0), 3, intArrayOf(0x43, 0xcc, 0xa7, 0x0)),
    LetterCode(0xc8, 2, intArrayOf(0xc3, 0x88, 0x0), 3, intArrayOf(0x45, 0xcc, 0x80, 0x0)),
    LetterCode(0xc9, 2, intArrayOf(0xc3, 0x89, 0x0), 3, intArrayOf(0x45, 0xcc, 0x81, 0x0)),
    LetterCode(0xca, 2, intArrayOf(0xc3, 0x8a, 0x0), 3, intArrayOf(0x45, 0xcc, 0x82, 0x0)),
    LetterCode(0xcb, 2, intArrayOf(0xc3, 0x8b, 0x0), 3, intArrayOf(0x45, 0xcc, 0x88, 0x0)),
    LetterCode(0xcc, 2, intArrayOf(0xc3, 0x8c, 0x0), 3, intArrayOf(0x49, 0xcc, 0x80, 0x0)),
    LetterCode(0xcd, 2, intArrayOf(0xc3, 0x8d, 0x0), 3, intArrayOf(0x49, 0xcc, 0x81, 0x0)),
    LetterCode(0xce, 2, intArrayOf(0xc3, 0x8e, 0x0), 3, intArrayOf(0x49, 0xcc, 0x82, 0x0)),
    LetterCode(0xcf, 2, intArrayOf(0xc3, 0x8f, 0x0), 3, intArrayOf(0x49, 0xcc, 0x88, 0x0)),
    LetterCode(0xd0, 1, intArrayOf(0xc3, 0x90, 0x0)),  // ETH
    LetterCode(0xd1, 2, intArrayOf(0xc3, 0x91, 0x0), 3, intArrayOf(0x4e, 0xcc, 0x83, 0x0)),
    LetterCode(0xd2, 2, intArrayOf(0xc3, 0x92, 0x0), 3, intArrayOf(0x4f, 0xcc, 0x80, 0x0)),
    LetterCode(0xd3, 2, intArrayOf(0xc3, 0x93, 0x0), 3, intArrayOf(0x4f, 0xcc, 0x81, 0x0)),
    LetterCode(0xd4, 2, intArrayOf(0xc3, 0x94, 0x0), 3, intArrayOf(0x4f, 0xcc, 0x82, 0x0)),
    LetterCode(0xd5, 2, intArrayOf(0xc3, 0x95, 0x0), 3, intArrayOf(0x4f, 0xcc, 0x83, 0x0)),
    LetterCode(0xd6, 2, intArrayOf(0xc3, 0x96, 0x0), 3, intArrayOf(0x4f, 0xcc, 0x88, 0x0)),
    LetterCode(0xd7, 1, intArrayOf(0x3f, 0x0, 0x0)),  // multiplication
    LetterCode(0xd8, 2, intArrayOf(0xc3, 0x98, 0x0)),
    LetterCode(0xd9, 2, intArrayOf(0xc3, 0x99, 0x0), 3, intArrayOf(0x55, 0xcc, 0x80, 0x0)),
    LetterCode(0xda, 2, intArrayOf(0xc3, 0x9a, 0x0), 3, intArrayOf(0x55, 0xcc, 0x81, 0x0)),
    LetterCode(0xdb, 2, intArrayOf(0xc3, 0x9b, 0x0), 3, intArrayOf(0x55, 0xcc, 0x82, 0x0)),
    LetterCode(0xdc, 2, intArrayOf(0xc3, 0x9c, 0x0), 3, intArrayOf(0x55, 0xcc, 0x88, 0x0)),
    LetterCode(0xdd, 2, intArrayOf(0xc3, 0x9d, 0x0), 3, intArrayOf(0x59, 0xcc, 0x81, 0x0)),
    LetterCode(0xde, 2, intArrayOf(0xc3, 0x90, 0x0)),  // THORN
    LetterCode(0xdf, 2, intArrayOf(0xc3, 0x9f, 0x0)),  // ss
    LetterCode(0xe0, 2, intArrayOf(0xc3, 0xa0, 0x0), 3, intArrayOf(0x61, 0xcc, 0x80, 0x0)),
    LetterCode(0xe1, 2, intArrayOf(0xc3, 0xa1, 0x0), 3, intArrayOf(0x61, 0xcc, 0x81, 0x0)),
    LetterCode(0xe2, 2, intArrayOf(0xc3, 0xa2, 0x0), 3, intArrayOf(0x61, 0xcc, 0x82, 0x0)),
    LetterCode(0xe3, 2, intArrayOf(0xc3, 0xa3, 0x0), 3, intArrayOf(0x61, 0xcc, 0x83, 0x0)),
    LetterCode(0xe4, 2, intArrayOf(0xc3, 0xa4, 0x0), 3, intArrayOf(0x61, 0xcc, 0x88, 0x0)),
    LetterCode(0xe5, 2, intArrayOf(0xc3, 0xa5, 0x0), 3, intArrayOf(0x61, 0xcc, 0x8a, 0x0)),
    LetterCode(0xe6, 2, intArrayOf(0xc3, 0xa6, 0x0)),  // ae
    LetterCode(0xe7, 2, intArrayOf(0xc3, 0xa7, 0x0), 3, intArrayOf(0x63, 0xcc, 0xa7, 0x0)),
    LetterCode(0xe8, 2, intArrayOf(0xc3, 0xa8, 0x0), 3, intArrayOf(0x65, 0xcc, 0x80, 0x0)),
    LetterCode(0xe9, 2, intArrayOf(0xc3, 0xa9, 0x0), 3, intArrayOf(0x65, 0xcc, 0x81, 0x0)),
    LetterCode(0xea, 2, intArrayOf(0xc3, 0xaa, 0x0), 3, intArrayOf(0x65, 0xcc, 0x82, 0x0)),
    LetterCode(0xeb, 2, intArrayOf(0xc3, 0xab, 0x0), 3, intArrayOf(0x65, 0xcc, 0x88, 0x0)),
    LetterCode(0xec, 2, intArrayOf(0xc3, 0xac, 0x0), 3, intArrayOf(0x69, 0xcc, 0x80, 0x0)),
    LetterCode(0xed, 2, intArrayOf(0xc3, 0xad, 0x0), 3, intArrayOf(0x69, 0xcc, 0x81, 0x0)),
    LetterCode(0xee, 2, intArrayOf(0xc3, 0xae, 0x0), 3, intArrayOf(0x69, 0xcc, 0x82, 0x0)),
    LetterCode(0xef, 2, intArrayOf(0xc3, 0xaf, 0x0), 3, intArrayOf(0x69, 0xcc, 0x88, 0x0)),
    LetterCode(0xf0, 2, intArrayOf(0xc3, 0xb0, 0x0)),  // eth
    LetterCode(0xf1, 2, intArrayOf(0xc3, 0xb1, 0x0), 3, intArrayOf(0x6e, 0xcc, 0x83, 0x0)),
    LetterCode(0xf2, 2, intArrayOf(0xc3, 0xb2, 0x0), 3, intArrayOf(0x6f, 0xcc, 0x80, 0x0)),
    LetterCode(0xf3, 2, intArrayOf(0xc3, 0xb3, 0x0), 3, intArrayOf(0x6f, 0xcc, 0x81, 0x0)),
    LetterCode(0xf4, 2, intArrayOf(0xc3, 0xb4, 0x0), 3, intArrayOf(0x6f, 0xcc, 0x82, 0x0)),
    LetterCode(0xf5, 2, intArrayOf(0xc3, 0xb5, 0x0), 3, intArrayOf(0x6f, 0xcc, 0x83, 0x0)),
    LetterCode(0xf6, 2, intArrayOf(0xc3, 0xb6, 0x0), 3, intArrayOf(0x6f, 0xcc, 0x88, 0x0)),
    LetterCode(0xf7, 2, intArrayOf(0xc3, 0xb7, 0x0)),  // division
    LetterCode(0xf8, 2, intArrayOf(0xc3, 0xb8, 0x0)),  // o/
    LetterCode(0xf9, 2, intArrayOf(0xc3, 0xb9, 0x0), 3, intArrayOf(0x75, 0xcc, 0x80, 0x0)),
    LetterCode(0xfa, 2, intArrayOf(0xc3, 0xba, 0x0), 3, intArrayOf(0x75, 0xcc, 0x81, 0x0)),
    LetterCode(0xfb, 2, intArrayOf(0xc3, 0xbb, 0x0), 3, intArrayOf(0x75, 0xcc, 0x82, 0x0)),
    LetterCode(0xfc, 2, intArrayOf(0xc3, 0xbc, 0x0), 3, intArrayOf(0x75, 0xcc, 0x88, 0x0)),
    LetterCode(0xfd, 2, intArrayOf(0xc3, 0xbd, 0x0), 3, intArrayOf(0x79, 0xcc, 0x81, 0x0)),
    LetterCode(0xfe, 2, intArrayOf(0xc3, 0xbe, 0x0)),  // thorn
    LetterCode(0xff, 2, intArrayOf(0xc3, 0xbf, 0x0), 3, intArrayOf(0x79, 0xcc, 0x88, 0x0)),
)

/**
 * Прямая таблица «внутренний код → UTF-8» для центральной/восточной Европы —
 * C `HIGH_TO_UTF8_EASTERN[HIGH_CHAR_COUNT]` (`encoding.c:158–287`): 128
 * записей, индекс = внутренний код − 0x80 (Windows-1250; используется только
 * для польского языка — [encodingDetermine]).
 */
private val highToUtf8Eastern: Array<LetterCode> = arrayOf(
    LetterCode(0x80, 3, intArrayOf(0xe2, 0x82, 0xac)),
    LetterCode(0x81, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x82, 3, intArrayOf(0xe2, 0x80, 0x9a)),
    LetterCode(0x83, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x84, 3, intArrayOf(0xe2, 0x80, 0x9e)),
    LetterCode(0x85, 3, intArrayOf(0xe2, 0x80, 0xa6)),
    LetterCode(0x86, 3, intArrayOf(0xe2, 0x80, 0xa0)),
    LetterCode(0x87, 3, intArrayOf(0xe2, 0x80, 0xa1)),
    LetterCode(0x88, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x89, 3, intArrayOf(0xe2, 0x80, 0xb0)),
    LetterCode(0x8a, 2, intArrayOf(0xc5, 0xa0, 0x0), 3, intArrayOf(0x53, 0xcc, 0x8c, 0x0)),
    LetterCode(0x8b, 3, intArrayOf(0xe2, 0x80, 0xb9)),
    LetterCode(0x8c, 2, intArrayOf(0xc5, 0x9a, 0x0), 3, intArrayOf(0x53, 0xcc, 0x81, 0x0)),
    LetterCode(0x8d, 2, intArrayOf(0xc5, 0xa4, 0x0), 3, intArrayOf(0x54, 0xcc, 0x8c, 0x0)),
    LetterCode(0x8e, 2, intArrayOf(0xc5, 0xbd, 0x0), 3, intArrayOf(0x5a, 0xcc, 0x8c, 0x0)),
    LetterCode(0x8f, 2, intArrayOf(0xc5, 0xb9, 0x0), 3, intArrayOf(0x5a, 0xcc, 0x81, 0x0)),
    LetterCode(0x90, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x91, 3, intArrayOf(0xe2, 0x80, 0x98)),
    LetterCode(0x92, 3, intArrayOf(0xe2, 0x80, 0x99)),
    LetterCode(0x93, 3, intArrayOf(0xe2, 0x80, 0x9c)),
    LetterCode(0x94, 3, intArrayOf(0xe2, 0x80, 0x9d)),
    LetterCode(0x95, 3, intArrayOf(0xe2, 0x80, 0xa2)),
    LetterCode(0x96, 3, intArrayOf(0xe2, 0x80, 0x93)),
    LetterCode(0x97, 3, intArrayOf(0xe2, 0x80, 0x94)),
    LetterCode(0x98, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x99, 3, intArrayOf(0xe2, 0x84, 0xa2)),
    LetterCode(0x9a, 2, intArrayOf(0xc5, 0xa1, 0x0), 3, intArrayOf(0x73, 0xcc, 0x8c, 0x0)),
    LetterCode(0x9b, 3, intArrayOf(0xe2, 0x80, 0xba)),
    LetterCode(0x9c, 2, intArrayOf(0xc5, 0x9b, 0x0), 3, intArrayOf(0x73, 0xcc, 0x81, 0x0)),
    LetterCode(0x9d, 2, intArrayOf(0xc5, 0xa5, 0x0), 3, intArrayOf(0x74, 0xcc, 0x8c, 0x0)),
    LetterCode(0x9e, 2, intArrayOf(0xc5, 0xbe, 0x0), 3, intArrayOf(0x7a, 0xcc, 0x8c, 0x0)),
    LetterCode(0x9f, 2, intArrayOf(0xc5, 0xba, 0x0), 3, intArrayOf(0x7a, 0xcc, 0x81, 0x0)),
    LetterCode(0xa0, 2, intArrayOf(0xc2, 0xa0, 0x0)),
    LetterCode(0xa1, 2, intArrayOf(0xcb, 0x87, 0x0)),
    LetterCode(0xa2, 2, intArrayOf(0xcb, 0x98, 0x0)),
    LetterCode(0xa3, 2, intArrayOf(0xc5, 0x81, 0x0)),
    LetterCode(0xa4, 2, intArrayOf(0xc2, 0xa4, 0x0)),
    LetterCode(0xa5, 2, intArrayOf(0xc4, 0x84, 0x0), 3, intArrayOf(0x41, 0xcc, 0xa8, 0x0)),
    LetterCode(0xa6, 2, intArrayOf(0xc2, 0xa6, 0x0)),
    LetterCode(0xa7, 2, intArrayOf(0xc2, 0xa7, 0x0)),
    LetterCode(0xa8, 2, intArrayOf(0xc2, 0xa8, 0x0)),
    LetterCode(0xa9, 2, intArrayOf(0xc2, 0xa9, 0x0)),
    LetterCode(0xaa, 2, intArrayOf(0xc5, 0x9e, 0x0), 3, intArrayOf(0x53, 0xcc, 0xa7, 0x0)),
    LetterCode(0xab, 2, intArrayOf(0xc2, 0xab, 0x0)),
    LetterCode(0xac, 2, intArrayOf(0xc2, 0xac, 0x0)),
    LetterCode(0xad, 2, intArrayOf(0xc2, 0xad, 0x0)),
    LetterCode(0xae, 2, intArrayOf(0xc2, 0xae, 0x0)),
    LetterCode(0xaf, 2, intArrayOf(0xc5, 0xbb, 0x0), 3, intArrayOf(0x5a, 0xcc, 0x87, 0x0)),
    LetterCode(0xb0, 2, intArrayOf(0xc2, 0xb0, 0x0)),
    LetterCode(0xb1, 2, intArrayOf(0xc2, 0xb1, 0x0)),
    LetterCode(0xb2, 2, intArrayOf(0xcb, 0x9b, 0x0)),
    LetterCode(0xb3, 2, intArrayOf(0xc5, 0x82, 0x0)),
    LetterCode(0xb4, 2, intArrayOf(0xc2, 0xb4, 0x0)),
    LetterCode(0xb5, 2, intArrayOf(0xc2, 0xb5, 0x0)),
    LetterCode(0xb6, 2, intArrayOf(0xc2, 0xb6, 0x0)),
    LetterCode(0xb7, 2, intArrayOf(0xc2, 0xb7, 0x0)),
    LetterCode(0xb8, 2, intArrayOf(0xc2, 0xb8, 0x0)),
    LetterCode(0xb9, 2, intArrayOf(0xc4, 0x85, 0x0), 3, intArrayOf(0x61, 0xcc, 0xa8, 0x0)),
    LetterCode(0xba, 2, intArrayOf(0xc5, 0x9f, 0x0), 3, intArrayOf(0x73, 0xcc, 0xa7, 0x0)),
    LetterCode(0xbb, 2, intArrayOf(0xc2, 0xbb, 0x0)),
    LetterCode(0xbc, 2, intArrayOf(0xc4, 0xbd, 0x0), 3, intArrayOf(0x4c, 0xcc, 0x8c, 0x0)),
    LetterCode(0xbd, 2, intArrayOf(0xcb, 0x9d, 0x0)),
    LetterCode(0xbe, 2, intArrayOf(0xc4, 0xbe, 0x0), 3, intArrayOf(0x6c, 0xcc, 0x8c, 0x0)),
    LetterCode(0xbf, 2, intArrayOf(0xc5, 0xbc, 0x0), 3, intArrayOf(0x7a, 0xcc, 0x87, 0x0)),
    LetterCode(0xc0, 2, intArrayOf(0xc5, 0x94, 0x0), 3, intArrayOf(0x52, 0xcc, 0x81, 0x0)),
    LetterCode(0xc1, 2, intArrayOf(0xc3, 0x81, 0x0), 3, intArrayOf(0x41, 0xcc, 0x81, 0x0)),
    LetterCode(0xc2, 2, intArrayOf(0xc3, 0x82, 0x0), 3, intArrayOf(0x41, 0xcc, 0x82, 0x0)),
    LetterCode(0xc3, 2, intArrayOf(0xc4, 0x82, 0x0), 3, intArrayOf(0x41, 0xcc, 0x86, 0x0)),
    LetterCode(0xc4, 2, intArrayOf(0xc3, 0x84, 0x0), 3, intArrayOf(0x41, 0xcc, 0x88, 0x0)),
    LetterCode(0xc5, 2, intArrayOf(0xc4, 0xb9, 0x0), 3, intArrayOf(0x4c, 0xcc, 0x81, 0x0)),
    LetterCode(0xc6, 2, intArrayOf(0xc4, 0x86, 0x0), 3, intArrayOf(0x43, 0xcc, 0x81, 0x0)),
    LetterCode(0xc7, 2, intArrayOf(0xc3, 0x87, 0x0), 3, intArrayOf(0x43, 0xcc, 0xa7, 0x0)),
    LetterCode(0xc8, 2, intArrayOf(0xc4, 0x8c, 0x0), 3, intArrayOf(0x43, 0xcc, 0x8c, 0x0)),
    LetterCode(0xc9, 2, intArrayOf(0xc3, 0x89, 0x0), 3, intArrayOf(0x45, 0xcc, 0x81, 0x0)),
    LetterCode(0xca, 2, intArrayOf(0xc4, 0x98, 0x0), 3, intArrayOf(0x45, 0xcc, 0xa8, 0x0)),
    LetterCode(0xcb, 2, intArrayOf(0xc3, 0x8b, 0x0), 3, intArrayOf(0x45, 0xcc, 0x88, 0x0)),
    LetterCode(0xcc, 2, intArrayOf(0xc4, 0x9a, 0x0), 3, intArrayOf(0x45, 0xcc, 0x8c, 0x0)),
    LetterCode(0xcd, 2, intArrayOf(0xc3, 0x8d, 0x0), 3, intArrayOf(0x49, 0xcc, 0x81, 0x0)),
    LetterCode(0xce, 2, intArrayOf(0xc3, 0x8e, 0x0), 3, intArrayOf(0x49, 0xcc, 0x82, 0x0)),
    LetterCode(0xcf, 2, intArrayOf(0xc4, 0x8e, 0x0), 3, intArrayOf(0x44, 0xcc, 0x8c, 0x0)),
    LetterCode(0xd0, 2, intArrayOf(0xc4, 0x90, 0x0)),
    LetterCode(0xd1, 2, intArrayOf(0xc5, 0x83, 0x0), 3, intArrayOf(0x4e, 0xcc, 0x81, 0x0)),
    LetterCode(0xd2, 2, intArrayOf(0xc5, 0x87, 0x0), 3, intArrayOf(0x4e, 0xcc, 0x8c, 0x0)),
    LetterCode(0xd3, 2, intArrayOf(0xc3, 0x93, 0x0), 3, intArrayOf(0x4f, 0xcc, 0x81, 0x0)),
    LetterCode(0xd4, 2, intArrayOf(0xc3, 0x94, 0x0), 3, intArrayOf(0x4f, 0xcc, 0x82, 0x0)),
    LetterCode(0xd5, 2, intArrayOf(0xc5, 0x90, 0x0), 3, intArrayOf(0x4f, 0xcc, 0x8b, 0x0)),
    LetterCode(0xd6, 2, intArrayOf(0xc3, 0x96, 0x0), 3, intArrayOf(0x4f, 0xcc, 0x88, 0x0)),
    LetterCode(0xd7, 2, intArrayOf(0xc3, 0x97, 0x0)),
    LetterCode(0xd8, 2, intArrayOf(0xc5, 0x98, 0x0), 3, intArrayOf(0x52, 0xcc, 0x8c, 0x0)),
    LetterCode(0xd9, 2, intArrayOf(0xc5, 0xae, 0x0), 3, intArrayOf(0x55, 0xcc, 0x8a, 0x0)),
    LetterCode(0xda, 2, intArrayOf(0xc3, 0x9a, 0x0), 3, intArrayOf(0x55, 0xcc, 0x81, 0x0)),
    LetterCode(0xdb, 2, intArrayOf(0xc5, 0xb0, 0x0), 3, intArrayOf(0x55, 0xcc, 0x8b, 0x0)),
    LetterCode(0xdc, 2, intArrayOf(0xc3, 0x9c, 0x0), 3, intArrayOf(0x55, 0xcc, 0x88, 0x0)),
    LetterCode(0xdd, 2, intArrayOf(0xc3, 0x9d, 0x0), 3, intArrayOf(0x59, 0xcc, 0x81, 0x0)),
    LetterCode(0xde, 2, intArrayOf(0xc5, 0xa2, 0x0), 3, intArrayOf(0x54, 0xcc, 0xa7, 0x0)),
    LetterCode(0xdf, 2, intArrayOf(0xc3, 0x9f, 0x0)),
    LetterCode(0xe0, 2, intArrayOf(0xc5, 0x95, 0x0), 3, intArrayOf(0x72, 0xcc, 0x81, 0x0)),
    LetterCode(0xe1, 2, intArrayOf(0xc3, 0xa1, 0x0), 3, intArrayOf(0x61, 0xcc, 0x81, 0x0)),
    LetterCode(0xe2, 2, intArrayOf(0xc3, 0xa2, 0x0), 3, intArrayOf(0x61, 0xcc, 0x82, 0x0)),
    LetterCode(0xe3, 2, intArrayOf(0xc4, 0x83, 0x0), 3, intArrayOf(0x61, 0xcc, 0x86, 0x0)),
    LetterCode(0xe4, 2, intArrayOf(0xc3, 0xa4, 0x0), 3, intArrayOf(0x61, 0xcc, 0x88, 0x0)),
    LetterCode(0xe5, 2, intArrayOf(0xc4, 0xba, 0x0), 3, intArrayOf(0x6c, 0xcc, 0x81, 0x0)),
    LetterCode(0xe6, 2, intArrayOf(0xc4, 0x87, 0x0), 3, intArrayOf(0x63, 0xcc, 0x81, 0x0)),
    LetterCode(0xe7, 2, intArrayOf(0xc3, 0xa7, 0x0), 3, intArrayOf(0x63, 0xcc, 0xa7, 0x0)),
    LetterCode(0xe8, 2, intArrayOf(0xc4, 0x8d, 0x0), 3, intArrayOf(0x63, 0xcc, 0x8c, 0x0)),
    LetterCode(0xe9, 2, intArrayOf(0xc3, 0xa9, 0x0), 3, intArrayOf(0x65, 0xcc, 0x81, 0x0)),
    LetterCode(0xea, 2, intArrayOf(0xc4, 0x99, 0x0), 3, intArrayOf(0x65, 0xcc, 0xa8, 0x0)),
    LetterCode(0xeb, 2, intArrayOf(0xc3, 0xab, 0x0), 3, intArrayOf(0x65, 0xcc, 0x88, 0x0)),
    LetterCode(0xec, 2, intArrayOf(0xc4, 0x9b, 0x0), 3, intArrayOf(0x65, 0xcc, 0x8c, 0x0)),
    LetterCode(0xed, 2, intArrayOf(0xc3, 0xad, 0x0), 3, intArrayOf(0x69, 0xcc, 0x81, 0x0)),
    LetterCode(0xee, 2, intArrayOf(0xc3, 0xae, 0x0), 3, intArrayOf(0x69, 0xcc, 0x82, 0x0)),
    LetterCode(0xef, 2, intArrayOf(0xc4, 0x8f, 0x0), 3, intArrayOf(0x64, 0xcc, 0x8c, 0x0)),
    LetterCode(0xf0, 2, intArrayOf(0xc4, 0x91, 0x0)),
    LetterCode(0xf1, 2, intArrayOf(0xc5, 0x84, 0x0), 3, intArrayOf(0x6e, 0xcc, 0x81, 0x0)),
    LetterCode(0xf2, 2, intArrayOf(0xc5, 0x88, 0x0), 3, intArrayOf(0x6e, 0xcc, 0x8c, 0x0)),
    LetterCode(0xf3, 2, intArrayOf(0xc3, 0xb3, 0x0), 3, intArrayOf(0x6f, 0xcc, 0x81, 0x0)),
    LetterCode(0xf4, 2, intArrayOf(0xc3, 0xb4, 0x0), 3, intArrayOf(0x6f, 0xcc, 0x82, 0x0)),
    LetterCode(0xf5, 2, intArrayOf(0xc5, 0x91, 0x0), 3, intArrayOf(0x6f, 0xcc, 0x8b, 0x0)),
    LetterCode(0xf6, 2, intArrayOf(0xc3, 0xb6, 0x0), 3, intArrayOf(0x6f, 0xcc, 0x88, 0x0)),
    LetterCode(0xf7, 2, intArrayOf(0xc3, 0xb7, 0x0)),
    LetterCode(0xf8, 2, intArrayOf(0xc5, 0x99, 0x0), 3, intArrayOf(0x72, 0xcc, 0x8c, 0x0)),
    LetterCode(0xf9, 2, intArrayOf(0xc5, 0xaf, 0x0), 3, intArrayOf(0x75, 0xcc, 0x8a, 0x0)),
    LetterCode(0xfa, 2, intArrayOf(0xc3, 0xba, 0x0), 3, intArrayOf(0x75, 0xcc, 0x81, 0x0)),
    LetterCode(0xfb, 2, intArrayOf(0xc5, 0xb1, 0x0), 3, intArrayOf(0x75, 0xcc, 0x8b, 0x0)),
    LetterCode(0xfc, 2, intArrayOf(0xc3, 0xbc, 0x0), 3, intArrayOf(0x75, 0xcc, 0x88, 0x0)),
    LetterCode(0xfd, 2, intArrayOf(0xc3, 0xbd, 0x0), 3, intArrayOf(0x79, 0xcc, 0x81, 0x0)),
    LetterCode(0xfe, 2, intArrayOf(0xc5, 0xa3, 0x0), 3, intArrayOf(0x74, 0xcc, 0xa7, 0x0)),
    LetterCode(0xff, 2, intArrayOf(0xcb, 0x99, 0x0)),
)

/**
 * Прямая таблица «внутренний код → UTF-8» для чешского фан-перевода —
 * C `HIGH_TO_UTF8_CZECH[HIGH_CHAR_COUNT]` (`encoding.c:290–419`): 128 записей,
 * индекс = внутренний код − 0x80. C-комментарий: «Mix of DEFAULT and EASTERN
 * because the translators got creative..» — смесь Windows-1250/1252.
 */
private val highToUtf8Czech: Array<LetterCode> = arrayOf(
    LetterCode(0x80, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x81, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x82, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x83, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x84, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x85, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x86, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x87, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x88, 2, intArrayOf(0xcb, 0x86, 0x0)),
    LetterCode(0x89, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x8a, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x8b, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x8c, 2, intArrayOf(0xc4, 0x8e, 0x0), 3, intArrayOf(0x44, 0xcc, 0x8c, 0x0)),
    LetterCode(0x8d, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x8e, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x8f, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x90, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x91, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x92, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x93, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x94, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x95, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x96, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x97, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x98, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x99, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x9a, 2, intArrayOf(0xc5, 0xa1, 0x0), 3, intArrayOf(0x73, 0xcc, 0x8c, 0x0)),
    LetterCode(0x9b, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x9c, 2, intArrayOf(0xc5, 0x93, 0x0)),
    LetterCode(0x9d, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x9e, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x9f, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xa0, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xa1, 2, intArrayOf(0xcb, 0x87, 0x0)),
    LetterCode(0xa2, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xa3, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xa4, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xa5, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xa6, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xa7, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xa8, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xa9, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xaa, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xab, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xac, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xad, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xae, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xaf, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xb0, 2, intArrayOf(0xc2, 0xb0, 0x0)),
    LetterCode(0xb1, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xb2, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xb3, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xb4, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xb5, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xb6, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xb7, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xb8, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xb9, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xba, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xbb, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xbc, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xbd, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xbe, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xbf, 2, intArrayOf(0xc2, 0xbf, 0x0)),
    LetterCode(0xc0, 2, intArrayOf(0xc5, 0xa0, 0x0), 3, intArrayOf(0x53, 0xcc, 0x8c, 0x0)),
    LetterCode(0xc1, 2, intArrayOf(0xc3, 0x81, 0x0), 3, intArrayOf(0x41, 0xcc, 0x81, 0x0)),
    LetterCode(0xc2, 2, intArrayOf(0xc3, 0x82, 0x0), 3, intArrayOf(0x41, 0xcc, 0x82, 0x0)),
    LetterCode(0xc3, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xc4, 2, intArrayOf(0xc5, 0xbd, 0x0), 3, intArrayOf(0x5a, 0xcc, 0x8c, 0x0)),
    LetterCode(0xc5, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xc6, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xc7, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xc8, 2, intArrayOf(0xc4, 0x8c, 0x0), 3, intArrayOf(0x43, 0xcc, 0x8c, 0x0)),
    LetterCode(0xc9, 2, intArrayOf(0xc3, 0x89, 0x0), 3, intArrayOf(0x45, 0xcc, 0x81, 0x0)),
    LetterCode(0xca, 2, intArrayOf(0xc4, 0x9a, 0x0), 3, intArrayOf(0x45, 0xcc, 0x8c, 0x0)),
    LetterCode(0xcb, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xcc, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xcd, 2, intArrayOf(0xc3, 0x8d, 0x0), 3, intArrayOf(0x49, 0xcc, 0x81, 0x0)),
    LetterCode(0xce, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xcf, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xd0, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xd1, 2, intArrayOf(0xc5, 0x87, 0x0), 3, intArrayOf(0x4e, 0xcc, 0x8c, 0x0)),
    LetterCode(0xd2, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xd3, 2, intArrayOf(0xc3, 0x93, 0x0), 3, intArrayOf(0x4f, 0xcc, 0x81, 0x0)),
    LetterCode(0xd4, 2, intArrayOf(0xc3, 0x9d, 0x0), 3, intArrayOf(0x59, 0xcc, 0x81, 0x0)),
    LetterCode(0xd5, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xd6, 2, intArrayOf(0xc5, 0xa4, 0x0), 3, intArrayOf(0x54, 0xcc, 0x8c, 0x0)),
    LetterCode(0xd7, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xd8, 2, intArrayOf(0xc5, 0x98, 0x0), 3, intArrayOf(0x52, 0xcc, 0x8c, 0x0)),
    LetterCode(0xd9, 2, intArrayOf(0xc5, 0xae, 0x0), 3, intArrayOf(0x55, 0xcc, 0x8a, 0x0)),
    LetterCode(0xda, 2, intArrayOf(0xc3, 0x9a, 0x0), 3, intArrayOf(0x55, 0xcc, 0x81, 0x0)),
    LetterCode(0xdb, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xdc, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xdd, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xde, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xdf, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xe0, 2, intArrayOf(0xc3, 0xa0, 0x0), 3, intArrayOf(0x61, 0xcc, 0x80, 0x0)),
    LetterCode(0xe1, 2, intArrayOf(0xc3, 0xa1, 0x0), 3, intArrayOf(0x61, 0xcc, 0x81, 0x0)),
    LetterCode(0xe2, 2, intArrayOf(0xc3, 0xa2, 0x0), 3, intArrayOf(0x61, 0xcc, 0x82, 0x0)),
    LetterCode(0xe3, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xe4, 2, intArrayOf(0xc3, 0xa4, 0x0), 3, intArrayOf(0x61, 0xcc, 0x88, 0x0)),
    LetterCode(0xe5, 2, intArrayOf(0xc5, 0xa5, 0x0), 3, intArrayOf(0x74, 0xcc, 0x8c, 0x0)),
    LetterCode(0xe6, 2, intArrayOf(0xc3, 0xa6, 0x0)),
    LetterCode(0xe7, 2, intArrayOf(0xc3, 0xbd, 0x0), 3, intArrayOf(0x79, 0xcc, 0x81, 0x0)),
    LetterCode(0xe8, 2, intArrayOf(0xc4, 0x8d, 0x0), 3, intArrayOf(0x63, 0xcc, 0x8c, 0x0)),
    LetterCode(0xe9, 2, intArrayOf(0xc3, 0xa9, 0x0), 3, intArrayOf(0x65, 0xcc, 0x81, 0x0)),
    LetterCode(0xea, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xeb, 2, intArrayOf(0xc3, 0xab, 0x0), 3, intArrayOf(0x65, 0xcc, 0x88, 0x0)),
    LetterCode(0xec, 2, intArrayOf(0xc4, 0x9b, 0x0), 3, intArrayOf(0x65, 0xcc, 0x8c, 0x0)),
    LetterCode(0xed, 2, intArrayOf(0xc3, 0xad, 0x0), 3, intArrayOf(0x69, 0xcc, 0x81, 0x0)),
    LetterCode(0xee, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xef, 2, intArrayOf(0xc4, 0x8f, 0x0), 3, intArrayOf(0x64, 0xcc, 0x8c, 0x0)),
    LetterCode(0xf0, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xf1, 2, intArrayOf(0xc5, 0xbe, 0x0), 3, intArrayOf(0x7a, 0xcc, 0x8c, 0x0)),
    LetterCode(0xf2, 2, intArrayOf(0xc5, 0x88, 0x0), 3, intArrayOf(0x6e, 0xcc, 0x8c, 0x0)),
    LetterCode(0xf3, 2, intArrayOf(0xc3, 0xb3, 0x0), 3, intArrayOf(0x6f, 0xcc, 0x81, 0x0)),
    LetterCode(0xf4, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xf5, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xf6, 2, intArrayOf(0xc3, 0xb6, 0x0), 3, intArrayOf(0x6f, 0xcc, 0x88, 0x0)),
    LetterCode(0xf7, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xf8, 2, intArrayOf(0xc5, 0x99, 0x0), 3, intArrayOf(0x72, 0xcc, 0x8c, 0x0)),
    LetterCode(0xf9, 2, intArrayOf(0xc5, 0xaf, 0x0), 3, intArrayOf(0x75, 0xcc, 0x8a, 0x0)),
    LetterCode(0xfa, 2, intArrayOf(0xc3, 0xba, 0x0), 3, intArrayOf(0x75, 0xcc, 0x81, 0x0)),
    LetterCode(0xfb, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xfc, 2, intArrayOf(0xc3, 0xbc, 0x0), 3, intArrayOf(0x75, 0xcc, 0x88, 0x0)),
    LetterCode(0xfd, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xfe, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xff, 1, intArrayOf(0x3f, 0x0, 0x0)),
)

/**
 * Прямая таблица «внутренний код → UTF-8» для кириллицы —
 * C `HIGH_TO_UTF8_CYRILLIC[HIGH_CHAR_COUNT]` (`encoding.c:421–550`): 128
 * записей, индекс = внутренний код − 0x80 (Windows-1251; используется только
 * для русского языка — [encodingDetermine]).
 */
private val highToUtf8Cyrillic: Array<LetterCode> = arrayOf(
    LetterCode(0x80, 2, intArrayOf(0xd0, 0x82, 0x0)),
    LetterCode(0x81, 2, intArrayOf(0xd0, 0x83, 0x0)),
    LetterCode(0x82, 3, intArrayOf(0xe2, 0x80, 0x9a)),
    LetterCode(0x83, 2, intArrayOf(0xd1, 0x93, 0x0)),
    LetterCode(0x84, 3, intArrayOf(0xe2, 0x80, 0x9e)),
    LetterCode(0x85, 3, intArrayOf(0xe2, 0x80, 0xa6)),
    LetterCode(0x86, 3, intArrayOf(0xe2, 0x80, 0xa0)),
    LetterCode(0x87, 3, intArrayOf(0xe2, 0x80, 0xa1)),
    LetterCode(0x88, 3, intArrayOf(0xe2, 0x82, 0xac)),
    LetterCode(0x89, 3, intArrayOf(0xe2, 0x80, 0xb0)),
    LetterCode(0x8a, 2, intArrayOf(0xd0, 0x89, 0x0)),
    LetterCode(0x8b, 3, intArrayOf(0xe2, 0x80, 0xb9)),
    LetterCode(0x8c, 2, intArrayOf(0xd0, 0x8a, 0x0)),
    LetterCode(0x8d, 2, intArrayOf(0xd0, 0x8c, 0x0)),
    LetterCode(0x8e, 2, intArrayOf(0xd0, 0x8b, 0x0)),
    LetterCode(0x8f, 2, intArrayOf(0xd0, 0x8f, 0x0)),
    LetterCode(0x90, 2, intArrayOf(0xd1, 0x92, 0x0)),
    LetterCode(0x91, 3, intArrayOf(0xe2, 0x80, 0x98)),
    LetterCode(0x92, 3, intArrayOf(0xe2, 0x80, 0x99)),
    LetterCode(0x93, 3, intArrayOf(0xe2, 0x80, 0x9c)),
    LetterCode(0x94, 3, intArrayOf(0xe2, 0x80, 0x9d)),
    LetterCode(0x95, 3, intArrayOf(0xe2, 0x80, 0xa2)),
    LetterCode(0x96, 3, intArrayOf(0xe2, 0x80, 0x93)),
    LetterCode(0x97, 3, intArrayOf(0xe2, 0x80, 0x94)),
    LetterCode(0x98, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x99, 3, intArrayOf(0xe2, 0x84, 0xa2)),
    LetterCode(0x9a, 2, intArrayOf(0xd1, 0x99, 0x0)),
    LetterCode(0x9b, 3, intArrayOf(0xe2, 0x80, 0xba)),
    LetterCode(0x9c, 2, intArrayOf(0xd1, 0x9a, 0x0)),
    LetterCode(0x9d, 2, intArrayOf(0xd1, 0x9c, 0x0)),
    LetterCode(0x9e, 2, intArrayOf(0xd1, 0x9b, 0x0)),
    LetterCode(0x9f, 2, intArrayOf(0xd1, 0x9f, 0x0)),
    LetterCode(0xa0, 2, intArrayOf(0xc2, 0xa0, 0x0)),
    LetterCode(0xa1, 2, intArrayOf(0xd0, 0x8e, 0x0)),
    LetterCode(0xa2, 2, intArrayOf(0xd1, 0x9e, 0x0)),
    LetterCode(0xa3, 2, intArrayOf(0xd0, 0x88, 0x0)),
    LetterCode(0xa4, 2, intArrayOf(0xc2, 0xa4, 0x0)),
    LetterCode(0xa5, 2, intArrayOf(0xd2, 0x90, 0x0)),
    LetterCode(0xa6, 2, intArrayOf(0xc2, 0xa6, 0x0)),
    LetterCode(0xa7, 2, intArrayOf(0xc2, 0xa7, 0x0)),
    LetterCode(0xa8, 2, intArrayOf(0xd0, 0x81, 0x0)),
    LetterCode(0xa9, 2, intArrayOf(0xc2, 0xa9, 0x0)),
    LetterCode(0xaa, 2, intArrayOf(0xd0, 0x84, 0x0)),
    LetterCode(0xab, 2, intArrayOf(0xc2, 0xab, 0x0)),
    LetterCode(0xac, 2, intArrayOf(0xc2, 0xac, 0x0)),
    LetterCode(0xad, 2, intArrayOf(0xc2, 0xad, 0x0)),
    LetterCode(0xae, 2, intArrayOf(0xc2, 0xae, 0x0)),
    LetterCode(0xaf, 2, intArrayOf(0xd0, 0x87, 0x0)),
    LetterCode(0xb0, 2, intArrayOf(0xc2, 0xb0, 0x0)),
    LetterCode(0xb1, 2, intArrayOf(0xc2, 0xb1, 0x0)),
    LetterCode(0xb2, 2, intArrayOf(0xd0, 0x86, 0x0)),
    LetterCode(0xb3, 2, intArrayOf(0xd1, 0x96, 0x0)),
    LetterCode(0xb4, 2, intArrayOf(0xd2, 0x91, 0x0)),
    LetterCode(0xb5, 2, intArrayOf(0xc2, 0xb5, 0x0)),
    LetterCode(0xb6, 2, intArrayOf(0xc2, 0xb6, 0x0)),
    LetterCode(0xb7, 2, intArrayOf(0xc2, 0xb7, 0x0)),
    LetterCode(0xb8, 2, intArrayOf(0xd1, 0x91, 0x0)),
    LetterCode(0xb9, 3, intArrayOf(0xe2, 0x84, 0x96)),
    LetterCode(0xba, 2, intArrayOf(0xd1, 0x94, 0x0)),
    LetterCode(0xbb, 2, intArrayOf(0xc2, 0xbb, 0x0)),
    LetterCode(0xbc, 2, intArrayOf(0xd1, 0x98, 0x0)),
    LetterCode(0xbd, 2, intArrayOf(0xd0, 0x85, 0x0)),
    LetterCode(0xbe, 2, intArrayOf(0xd1, 0x95, 0x0)),
    LetterCode(0xbf, 2, intArrayOf(0xd1, 0x97, 0x0)),
    LetterCode(0xc0, 2, intArrayOf(0xd0, 0x90, 0x0)),
    LetterCode(0xc1, 2, intArrayOf(0xd0, 0x91, 0x0)),
    LetterCode(0xc2, 2, intArrayOf(0xd0, 0x92, 0x0)),
    LetterCode(0xc3, 2, intArrayOf(0xd0, 0x93, 0x0)),
    LetterCode(0xc4, 2, intArrayOf(0xd0, 0x94, 0x0)),
    LetterCode(0xc5, 2, intArrayOf(0xd0, 0x95, 0x0)),
    LetterCode(0xc6, 2, intArrayOf(0xd0, 0x96, 0x0)),
    LetterCode(0xc7, 2, intArrayOf(0xd0, 0x97, 0x0)),
    LetterCode(0xc8, 2, intArrayOf(0xd0, 0x98, 0x0)),
    LetterCode(0xc9, 2, intArrayOf(0xd0, 0x99, 0x0), 4, intArrayOf(0xd0, 0x98, 0xcc, 0x86)),
    LetterCode(0xca, 2, intArrayOf(0xd0, 0x9a, 0x0)),
    LetterCode(0xcb, 2, intArrayOf(0xd0, 0x9b, 0x0)),
    LetterCode(0xcc, 2, intArrayOf(0xd0, 0x9c, 0x0)),
    LetterCode(0xcd, 2, intArrayOf(0xd0, 0x9d, 0x0)),
    LetterCode(0xce, 2, intArrayOf(0xd0, 0x9e, 0x0)),
    LetterCode(0xcf, 2, intArrayOf(0xd0, 0x9f, 0x0)),
    LetterCode(0xd0, 2, intArrayOf(0xd0, 0xa0, 0x0)),
    LetterCode(0xd1, 2, intArrayOf(0xd0, 0xa1, 0x0)),
    LetterCode(0xd2, 2, intArrayOf(0xd0, 0xa2, 0x0)),
    LetterCode(0xd3, 2, intArrayOf(0xd0, 0xa3, 0x0)),
    LetterCode(0xd4, 2, intArrayOf(0xd0, 0xa4, 0x0)),
    LetterCode(0xd5, 2, intArrayOf(0xd0, 0xa5, 0x0)),
    LetterCode(0xd6, 2, intArrayOf(0xd0, 0xa6, 0x0)),
    LetterCode(0xd7, 2, intArrayOf(0xd0, 0xa7, 0x0)),
    LetterCode(0xd8, 2, intArrayOf(0xd0, 0xa8, 0x0)),
    LetterCode(0xd9, 2, intArrayOf(0xd0, 0xa9, 0x0)),
    LetterCode(0xda, 2, intArrayOf(0xd0, 0xaa, 0x0)),
    LetterCode(0xdb, 2, intArrayOf(0xd0, 0xab, 0x0)),
    LetterCode(0xdc, 2, intArrayOf(0xd0, 0xac, 0x0)),
    LetterCode(0xdd, 2, intArrayOf(0xd0, 0xad, 0x0)),
    LetterCode(0xde, 2, intArrayOf(0xd0, 0xae, 0x0)),
    LetterCode(0xdf, 2, intArrayOf(0xd0, 0xaf, 0x0)),
    LetterCode(0xe0, 2, intArrayOf(0xd0, 0xb0, 0x0)),
    LetterCode(0xe1, 2, intArrayOf(0xd0, 0xb1, 0x0)),
    LetterCode(0xe2, 2, intArrayOf(0xd0, 0xb2, 0x0)),
    LetterCode(0xe3, 2, intArrayOf(0xd0, 0xb3, 0x0)),
    LetterCode(0xe4, 2, intArrayOf(0xd0, 0xb4, 0x0)),
    LetterCode(0xe5, 2, intArrayOf(0xd0, 0xb5, 0x0)),
    LetterCode(0xe6, 2, intArrayOf(0xd0, 0xb6, 0x0)),
    LetterCode(0xe7, 2, intArrayOf(0xd0, 0xb7, 0x0)),
    LetterCode(0xe8, 2, intArrayOf(0xd0, 0xb8, 0x0)),
    LetterCode(0xe9, 2, intArrayOf(0xd0, 0xb9, 0x0), 4, intArrayOf(0xd0, 0xb8, 0xcc, 0x86)),
    LetterCode(0xea, 2, intArrayOf(0xd0, 0xba, 0x0)),
    LetterCode(0xeb, 2, intArrayOf(0xd0, 0xbb, 0x0)),
    LetterCode(0xec, 2, intArrayOf(0xd0, 0xbc, 0x0)),
    LetterCode(0xed, 2, intArrayOf(0xd0, 0xbd, 0x0)),
    LetterCode(0xee, 2, intArrayOf(0xd0, 0xbe, 0x0)),
    LetterCode(0xef, 2, intArrayOf(0xd0, 0xbf, 0x0)),
    LetterCode(0xf0, 2, intArrayOf(0xd1, 0x80, 0x0)),
    LetterCode(0xf1, 2, intArrayOf(0xd1, 0x81, 0x0)),
    LetterCode(0xf2, 2, intArrayOf(0xd1, 0x82, 0x0)),
    LetterCode(0xf3, 2, intArrayOf(0xd1, 0x83, 0x0)),
    LetterCode(0xf4, 2, intArrayOf(0xd1, 0x84, 0x0)),
    LetterCode(0xf5, 2, intArrayOf(0xd1, 0x85, 0x0)),
    LetterCode(0xf6, 2, intArrayOf(0xd1, 0x86, 0x0)),
    LetterCode(0xf7, 2, intArrayOf(0xd1, 0x87, 0x0)),
    LetterCode(0xf8, 2, intArrayOf(0xd1, 0x88, 0x0)),
    LetterCode(0xf9, 2, intArrayOf(0xd1, 0x89, 0x0)),
    LetterCode(0xfa, 2, intArrayOf(0xd1, 0x8a, 0x0)),
    LetterCode(0xfb, 2, intArrayOf(0xd1, 0x8b, 0x0)),
    LetterCode(0xfc, 2, intArrayOf(0xd1, 0x8c, 0x0)),
    LetterCode(0xfd, 2, intArrayOf(0xd1, 0x8d, 0x0)),
    LetterCode(0xfe, 2, intArrayOf(0xd1, 0x8e, 0x0)),
    LetterCode(0xff, 2, intArrayOf(0xd1, 0x8f, 0x0)),
)

/**
 * Прямая таблица «внутренний код → UTF-8» для грецкой —
 * C `HIGH_TO_UTF8_GREEK[HIGH_CHAR_COUNT]` (`encoding.c:552–681`): 128 записей,
 * индекс = внутренний код − 0x80 (Windows-1253; используется только для
 * грецкого языка — [encodingDetermine]).
 */
private val highToUtf8Greek: Array<LetterCode> = arrayOf(
    LetterCode(0x80, 3, intArrayOf(0xe2, 0x82, 0xac)),
    LetterCode(0x81, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x82, 3, intArrayOf(0xe2, 0x80, 0x9a)),
    LetterCode(0x83, 2, intArrayOf(0xc6, 0x92, 0x0)),
    LetterCode(0x84, 3, intArrayOf(0xe2, 0x80, 0x9e)),
    LetterCode(0x85, 3, intArrayOf(0xe2, 0x80, 0xa6)),
    LetterCode(0x86, 3, intArrayOf(0xe2, 0x80, 0xa0)),
    LetterCode(0x87, 3, intArrayOf(0xe2, 0x80, 0xa1)),
    LetterCode(0x88, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x89, 3, intArrayOf(0xe2, 0x80, 0xb0)),
    LetterCode(0x8a, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x8b, 3, intArrayOf(0xe2, 0x80, 0xb9)),
    LetterCode(0x8c, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x8d, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x8e, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x8f, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x90, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x91, 3, intArrayOf(0xe2, 0x80, 0x98)),
    LetterCode(0x92, 3, intArrayOf(0xe2, 0x80, 0x99)),
    LetterCode(0x93, 3, intArrayOf(0xe2, 0x80, 0x9c)),
    LetterCode(0x94, 3, intArrayOf(0xe2, 0x80, 0x9d)),
    LetterCode(0x95, 3, intArrayOf(0xe2, 0x80, 0xa2)),
    LetterCode(0x96, 3, intArrayOf(0xe2, 0x80, 0x93)),
    LetterCode(0x97, 3, intArrayOf(0xe2, 0x80, 0x94)),
    LetterCode(0x98, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x99, 3, intArrayOf(0xe2, 0x84, 0xa2)),
    LetterCode(0x9a, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x9b, 3, intArrayOf(0xe2, 0x80, 0xba)),
    LetterCode(0x9c, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x9d, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x9e, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0x9f, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xa0, 2, intArrayOf(0xc2, 0xa0, 0x0)),
    LetterCode(0xa1, 2, intArrayOf(0xce, 0x85, 0x0)),
    LetterCode(0xa2, 2, intArrayOf(0xce, 0x86, 0x0)),
    LetterCode(0xa3, 2, intArrayOf(0xc2, 0xa3, 0x0)),
    LetterCode(0xa4, 2, intArrayOf(0xc2, 0xa4, 0x0)),
    LetterCode(0xa5, 2, intArrayOf(0xc2, 0xa5, 0x0)),
    LetterCode(0xa6, 2, intArrayOf(0xc2, 0xa6, 0x0)),
    LetterCode(0xa7, 2, intArrayOf(0xc2, 0xa7, 0x0)),
    LetterCode(0xa8, 2, intArrayOf(0xc2, 0xa8, 0x0)),
    LetterCode(0xa9, 2, intArrayOf(0xc2, 0xa9, 0x0)),
    LetterCode(0xaa, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xab, 2, intArrayOf(0xc2, 0xab, 0x0)),
    LetterCode(0xac, 2, intArrayOf(0xc2, 0xac, 0x0)),
    LetterCode(0xad, 2, intArrayOf(0xc2, 0xad, 0x0)),
    LetterCode(0xae, 2, intArrayOf(0xc2, 0xae, 0x0)),
    LetterCode(0xaf, 3, intArrayOf(0xe2, 0x80, 0x95)),
    LetterCode(0xb0, 2, intArrayOf(0xc2, 0xb0, 0x0)),
    LetterCode(0xb1, 2, intArrayOf(0xc2, 0xb1, 0x0)),
    LetterCode(0xb2, 2, intArrayOf(0xc2, 0xb2, 0x0)),
    LetterCode(0xb3, 2, intArrayOf(0xc2, 0xb3, 0x0)),
    LetterCode(0xb4, 2, intArrayOf(0xce, 0x84, 0x0)),
    LetterCode(0xb5, 2, intArrayOf(0xc2, 0xb5, 0x0)),
    LetterCode(0xb6, 2, intArrayOf(0xc2, 0xb6, 0x0)),
    LetterCode(0xb7, 2, intArrayOf(0xc2, 0xb7, 0x0)),
    LetterCode(0xb8, 2, intArrayOf(0xce, 0x88, 0x0)),
    LetterCode(0xb9, 3, intArrayOf(0xce, 0x89, 0x0)),
    LetterCode(0xba, 2, intArrayOf(0xce, 0x8a, 0x0)),
    LetterCode(0xbb, 2, intArrayOf(0xc2, 0xbb, 0x0)),
    LetterCode(0xbc, 2, intArrayOf(0xce, 0x8c, 0x0)),
    LetterCode(0xbd, 2, intArrayOf(0xc2, 0xbd, 0x0)),
    LetterCode(0xbe, 2, intArrayOf(0xce, 0x8e, 0x0)),
    LetterCode(0xbf, 2, intArrayOf(0xce, 0x8f, 0x0)),
    LetterCode(0xc0, 2, intArrayOf(0xce, 0x90, 0x0)),
    LetterCode(0xc1, 2, intArrayOf(0xce, 0x91, 0x0)),
    LetterCode(0xc2, 2, intArrayOf(0xce, 0x92, 0x0)),
    LetterCode(0xc3, 2, intArrayOf(0xce, 0x93, 0x0)),
    LetterCode(0xc4, 2, intArrayOf(0xce, 0x94, 0x0)),
    LetterCode(0xc5, 2, intArrayOf(0xce, 0x95, 0x0)),
    LetterCode(0xc6, 2, intArrayOf(0xce, 0x96, 0x0)),
    LetterCode(0xc7, 2, intArrayOf(0xce, 0x97, 0x0)),
    LetterCode(0xc8, 2, intArrayOf(0xce, 0x98, 0x0)),
    LetterCode(0xc9, 2, intArrayOf(0xce, 0x99, 0x0)),
    LetterCode(0xca, 2, intArrayOf(0xce, 0x9a, 0x0)),
    LetterCode(0xcb, 2, intArrayOf(0xce, 0x9b, 0x0)),
    LetterCode(0xcc, 2, intArrayOf(0xce, 0x9c, 0x0)),
    LetterCode(0xcd, 2, intArrayOf(0xce, 0x9d, 0x0)),
    LetterCode(0xce, 2, intArrayOf(0xce, 0x9e, 0x0)),
    LetterCode(0xcf, 2, intArrayOf(0xce, 0x9f, 0x0)),
    LetterCode(0xd0, 2, intArrayOf(0xce, 0xa0, 0x0)),
    LetterCode(0xd1, 2, intArrayOf(0xce, 0xa1, 0x0)),
    LetterCode(0xd2, 1, intArrayOf(0x3f, 0x0, 0x0)),
    LetterCode(0xd3, 2, intArrayOf(0xce, 0xa3, 0x0)),
    LetterCode(0xd4, 2, intArrayOf(0xce, 0xa4, 0x0)),
    LetterCode(0xd5, 2, intArrayOf(0xce, 0xa5, 0x0)),
    LetterCode(0xd6, 2, intArrayOf(0xce, 0xa6, 0x0)),
    LetterCode(0xd7, 2, intArrayOf(0xce, 0xa7, 0x0)),
    LetterCode(0xd8, 2, intArrayOf(0xce, 0xa8, 0x0)),
    LetterCode(0xd9, 2, intArrayOf(0xce, 0xa9, 0x0)),
    LetterCode(0xda, 2, intArrayOf(0xce, 0xaa, 0x0)),
    LetterCode(0xdb, 2, intArrayOf(0xce, 0xab, 0x0)),
    LetterCode(0xdc, 2, intArrayOf(0xce, 0xac, 0x0)),
    LetterCode(0xdd, 2, intArrayOf(0xce, 0xad, 0x0)),
    LetterCode(0xde, 2, intArrayOf(0xce, 0xae, 0x0)),
    LetterCode(0xdf, 2, intArrayOf(0xce, 0xaf, 0x0)),
    LetterCode(0xe0, 2, intArrayOf(0xce, 0xb0, 0x0)),
    LetterCode(0xe1, 2, intArrayOf(0xce, 0xb1, 0x0)),
    LetterCode(0xe2, 2, intArrayOf(0xce, 0xb2, 0x0)),
    LetterCode(0xe3, 2, intArrayOf(0xce, 0xb3, 0x0)),
    LetterCode(0xe4, 2, intArrayOf(0xce, 0xb4, 0x0)),
    LetterCode(0xe5, 2, intArrayOf(0xce, 0xb5, 0x0)),
    LetterCode(0xe6, 2, intArrayOf(0xce, 0xb6, 0x0)),
    LetterCode(0xe7, 2, intArrayOf(0xce, 0xb7, 0x0)),
    LetterCode(0xe8, 2, intArrayOf(0xce, 0xb8, 0x0)),
    LetterCode(0xe9, 2, intArrayOf(0xce, 0xb9, 0x0)),
    LetterCode(0xea, 2, intArrayOf(0xce, 0xba, 0x0)),
    LetterCode(0xeb, 2, intArrayOf(0xce, 0xbb, 0x0)),
    LetterCode(0xec, 2, intArrayOf(0xce, 0xbc, 0x0)),
    LetterCode(0xed, 2, intArrayOf(0xce, 0xbd, 0x0)),
    LetterCode(0xee, 2, intArrayOf(0xce, 0xbe, 0x0)),
    LetterCode(0xef, 2, intArrayOf(0xce, 0xbf, 0x0)),
    LetterCode(0xf0, 2, intArrayOf(0xcf, 0x80, 0x0)),
    LetterCode(0xf1, 2, intArrayOf(0xcf, 0x81, 0x0)),
    LetterCode(0xf2, 2, intArrayOf(0xcf, 0x82, 0x0)),
    LetterCode(0xf3, 2, intArrayOf(0xcf, 0x83, 0x0)),
    LetterCode(0xf4, 2, intArrayOf(0xcf, 0x84, 0x0)),
    LetterCode(0xf5, 2, intArrayOf(0xcf, 0x85, 0x0)),
    LetterCode(0xf6, 2, intArrayOf(0xcf, 0x86, 0x0)),
    LetterCode(0xf7, 2, intArrayOf(0xcf, 0x87, 0x0)),
    LetterCode(0xf8, 2, intArrayOf(0xcf, 0x88, 0x0)),
    LetterCode(0xf9, 2, intArrayOf(0xcf, 0x89, 0x0)),
    LetterCode(0xfa, 2, intArrayOf(0xcf, 0x8a, 0x0)),
    LetterCode(0xfb, 2, intArrayOf(0xcf, 0x8b, 0x0)),
    LetterCode(0xfc, 2, intArrayOf(0xcf, 0x8c, 0x0)),
    LetterCode(0xfd, 2, intArrayOf(0xcf, 0x8d, 0x0)),
    LetterCode(0xfe, 2, intArrayOf(0xcf, 0x8e, 0x0)),
    LetterCode(0xff, 1, intArrayOf(0x3f, 0x0, 0x0)),
)

/**
 * Состояние модуля — порт C `static struct { ... } data` (`encoding.c:683–690`):
 * выбранная кодировка, прямая таблица и две обратные таблицы.
 *
 * Kotlin-имя — `EncodingData`, а не C-имя `data` (слишком общее имя; C-имя
 * зафиксировано здесь). Несколько связанных static-полей → `private object`
 * (`module-conventions.md`).
 */
private object EncodingData {
    /**
     * Выбранная кодировка (C `encoding_type encoding`).
     *
     * C-нулевая инициализация — 0 (невалидное значение [EncodingType]);
     * [encodingDetermine] выставляет кодировку до первого использования —
     * расхождение с C (в Kotlin дефолт [EncodingType.WESTERN_EUROPE]).
     */
    var encoding: EncodingType = EncodingType.WESTERN_EUROPE

    /**
     * Прямая таблица «внутренний код → UTF-8» (C `const letter_code
     * *to_utf8_table`): одна из пяти таблиц или `null` — C `NULL` до
     * [encodingDetermine] и для мультибайтовых кодировок (японская, корейская,
     * китайская — у них свои таблицы в подмодулях).
     */
    var toUtf8Table: Array<LetterCode>? = null

    /**
     * Обратная таблица «UTF-8 → внутренний код» (C
     * `from_utf8_table[HIGH_CHAR_COUNT]`): строится в
     * [buildReverseLookupTable], отсортирована по [compareUtf8Lookup].
     */
    val fromUtf8Table: Array<FromUtf8Lookup> = Array(HIGH_CHAR_COUNT) { FromUtf8Lookup(0, null) }

    /**
     * Обратная таблица декомпозиции «UTF-8 → внутренний код» (C
     * `from_utf8_decomposed_table[HIGH_CHAR_COUNT]`): строится в
     * [buildDecomposedLookupTable] из записей с декомпозицией, отсортирована
     * по [compareUtf8Lookup].
     */
    val fromUtf8DecomposedTable: Array<FromUtf8Lookup> = Array(HIGH_CHAR_COUNT) { FromUtf8Lookup(0, null) }

    /**
     * Количество записей [fromUtf8Table] (C `int utf8_table_size`).
     */
    var utf8TableSize: Int = 0

    /**
     * Количество записей [fromUtf8DecomposedTable] (C `int
     * decomposed_table_size`).
     */
    var decomposedTableSize: Int = 0
}

/**
 * Результат разбора UTF-8-символа — результат-`data class` для выходного
 * параметра `num_bytes` (D9).
 *
 * @property value Код UTF-8-символа (C `uint32_t` → `Int`)
 * @property numBytes Количество байт символа (C выходной параметр `num_bytes`)
 */
data class Utf8Code(val value: Int, val numBytes: Int)

/**
 * Собирает uint32 из байтов (`calculate_utf8_value`, `encoding.c:692–708`).
 *
 * Посимвольный сдвиг по [length]: байт 0 — младшие 8 бит, байт 1 — следующие 8
 * и т.д. (C `value |= bytes[i] << (i * 8)`). Используется для сборки ключей
 * обратных таблиц из байтов UTF-8.
 *
 * @param bytes Байты UTF-8 (C `const uint8_t *bytes` → `IntArray`)
 * @param length Количество значимых байт (C `int length`)
 * @return [Utf8Code] — собранное значение и [length] как `numBytes`
 */
private fun calculateUtf8Value(bytes: IntArray, length: Int): Utf8Code {
    var value = 0
    if (length >= 1) value = value or bytes[0]
    if (length >= 2) value = value or (bytes[1] shl 8)
    if (length >= 3) value = value or (bytes[2] shl 16)
    if (length >= 4) value = value or (bytes[3] shl 24)
    return Utf8Code(value, length)
}

/**
 * Компаратор [FromUtf8Lookup] по полю `utf8` (`compare_utf8_lookup`,
 * `encoding.c:710–715`) — компаратор C `qsort`/`bsearch` (D8).
 *
 * C `uint32_t` → `Int`: сравнение знаковое. Значение с битом 31 встречается
 * только у двух 4-байтовых декомпозиционных ключей CYRILLIC (0x86CC98D0,
 * 0x86CCB8D0 — 4-й байт 0x86); сортировка и поиск используют один и тот же
 * компаратор, поэтому поиск согласован.
 *
 * @param a Первый элемент
 * @param b Второй элемент
 * @return 0, 1 или −1 (как C `va == vb ? 0 : (va < vb ? -1 : 1)`)
 */
private fun compareUtf8Lookup(a: FromUtf8Lookup, b: FromUtf8Lookup): Int {
    val va = a.utf8
    val vb = b.utf8
    return if (va == vb) 0 else if (va < vb) -1 else 1
}

/**
 * Строит обратную таблицу «UTF-8 → внутренний код» (`build_reverse_lookup_table`,
 * `encoding.c:717–730`).
 *
 * Guard: если [EncodingData.toUtf8Table] — `null` (C `NULL`: мультибайтовая
 * кодировка), [EncodingData.utf8TableSize] = 0. Иначе заполняет
 * [EncodingData.fromUtf8Table] из прямой таблицы (каждая запись: `code` —
 * ссылка на ту же [LetterCode] прямой таблицы, `utf8` — через
 * [calculateUtf8Value]) и сортирует по [compareUtf8Lookup] (C `qsort`).
 */
private fun buildReverseLookupTable() {
    val table = EncodingData.toUtf8Table
    if (table == null) {
        EncodingData.utf8TableSize = 0
        return
    }
    for (i in 0 until HIGH_CHAR_COUNT) {
        val code = table[i]
        EncodingData.fromUtf8Table[i].code = code
        EncodingData.fromUtf8Table[i].utf8 = calculateUtf8Value(code.utf8Value, code.bytes).value
    }
    EncodingData.utf8TableSize = HIGH_CHAR_COUNT
    EncodingData.fromUtf8Table.sortWith { a, b -> compareUtf8Lookup(a, b) }
}

/**
 * Строит обратную таблицу декомпозиции (`build_decomposed_lookup_table`,
 * `encoding.c:732–750`).
 *
 * Guard: если [EncodingData.toUtf8Table] — `null`, [EncodingData.decomposedTableSize]
 * = 0. Иначе заполняет [EncodingData.fromUtf8DecomposedTable] только из записей
 * с `bytesDecomposed > 0` (индексный счётчик) и сортирует по
 * [compareUtf8Lookup].
 *
 * Сортировка — по диапазону `[0, index)` (C `qsort` по `decomposed_table_size`
 * элементам): хвост таблицы (заполнители `{0, null}`) остаётся нетронутым и не
 * попадает в диапазон поиска [searchUtf8Table] — иначе нули встали бы в начало
 * отсортированного массива и поиск по первым `index` элементам промахнулся бы.
 */
private fun buildDecomposedLookupTable() {
    val table = EncodingData.toUtf8Table
    if (table == null) {
        EncodingData.decomposedTableSize = 0
        return
    }
    var index = 0
    for (i in 0 until HIGH_CHAR_COUNT) {
        val code = table[i]
        if (code.bytesDecomposed > 0) {
            EncodingData.fromUtf8DecomposedTable[index].code = code
            EncodingData.fromUtf8DecomposedTable[index].utf8 =
                calculateUtf8Value(code.utf8Decomposed, code.bytesDecomposed).value
            index++
        }
    }
    EncodingData.decomposedTableSize = index
    java.util.Arrays.sort(
        EncodingData.fromUtf8DecomposedTable, 0, index,
        Comparator { a, b -> compareUtf8Lookup(a, b) },
    )
}

/**
 * Возвращает код внутреннего символа (`get_letter_code_for_internal`,
 * `encoding.c:752–758`).
 *
 * @param c Внутренний символ (C `uint8_t` → `Int`)
 * @return Код из прямой таблицы [EncodingData.toUtf8Table] (индекс
 *   `c - 0x80`); `null` для `c < 0x80` (ASCII) или при `null`-таблице
 *   (мультибайтовая кодировка)
 */
private fun getLetterCodeForInternal(c: Int): LetterCode? {
    val table = EncodingData.toUtf8Table
    if (c < 0x80 || table == null) {
        return null
    }
    return table[c - 0x80]
}

/**
 * Разбирает UTF-8-символ (`get_utf8_code`, `encoding.c:760–776`).
 *
 * Ветки по старшим битам первого байта: `0xxx xxxx` → 1 байт, `110x xxxx` →
 * 2 байта (второй — continuation), `1110 xxxx` → 3 байта (два continuation),
 * иначе (continuation-байт или неизвестный) → `numBytes = 1`, `value = 0`.
 * Выходной параметр C `num_bytes` — поле [Utf8Code.numBytes] результата (D9).
 *
 * @param c Буфер входа (C `const char *c` → `ByteArray`)
 * @param offset Смещение первого байта символа
 * @return [Utf8Code] — код символа и количество байт
 */
private fun getUtf8Code(c: ByteArray, offset: Int): Utf8Code {
    val b0 = c[offset].toInt() and 0xff
    if (b0 < 0x80) {
        return Utf8Code(b0, 1)
    }
    if ((b0 and 0xe0) == 0xc0 && (c[offset + 1].toInt() and 0xc0) == 0x80) {
        val b1 = c[offset + 1].toInt() and 0xff
        return Utf8Code(b0 or (b1 shl 8), 2)
    }
    if ((b0 and 0xf0) == 0xe0 && (c[offset + 1].toInt() and 0xc0) == 0x80 &&
        (c[offset + 2].toInt() and 0xc0) == 0x80
    ) {
        val b1 = c[offset + 1].toInt() and 0xff
        val b2 = c[offset + 2].toInt() and 0xff
        return Utf8Code(b0 or (b1 shl 8) or (b2 shl 16), 3)
    }
    return Utf8Code(0, 1)
}

/**
 * Проверяет комбинирующий (акцентный) символ (`is_combining_char`,
 * `encoding.c:778–786`): U+0300–U+036F в UTF-8 — байты 0xCC 0x80–0xBF или
 * 0xCD 0x80–0xAF.
 *
 * @param b1 Первый байт (C `uint8_t b1` → `Int`)
 * @param b2 Второй байт (C `uint8_t b2` → `Int`)
 * @return `true`, если символ комбинирующий
 */
private fun isCombiningChar(b1: Int, b2: Int): Boolean {
    if (b1 == 0xcc && b2 >= 0x80) {
        return true
    } else if (b1 == 0xcd && b2 <= 0xaf) {
        return true
    }
    return false
}

/**
 * Ищет UTF-8-ключ в отсортированной таблице (`search_utf8_table`,
 * `encoding.c:788–792`) — компаратор C `bsearch` (D8).
 *
 * @param key Ключ поиска (C `const from_utf8_lookup *key`; используется поле
 *   [FromUtf8Lookup.utf8])
 * @param table Таблица (C `const from_utf8_lookup *table`)
 * @param size Количество значимых записей в начале [table] (C `int size`;
 *   хвост таблицы — заполнители `{0, null}` — в диапазон не входит)
 * @return Код внутреннего символа из найденной записи или `null` (C `NULL`)
 */
private fun searchUtf8Table(key: FromUtf8Lookup, table: Array<FromUtf8Lookup>, size: Int): LetterCode? {
    val index = java.util.Arrays.binarySearch(
        table, 0, size, key,
        Comparator { a, b -> compareUtf8Lookup(a, b) },
    )
    return if (index >= 0) table[index].code else null
}

/**
 * Одиночный символ для ASCII-ветки ([getLetterCodeForUtf8]) — порт static
 * переменной `single_char` (`encoding.c:796`): C-нулевая инициализация
 * `{0, 1}` → `internalValue = 0`, `bytes = 1`, остальные поля нулевые.
 *
 * File-level `private var` (D9): C static-переменная функции.
 */
private var singleChar = LetterCode(0, 1, intArrayOf(0, 0, 0))

/**
 * Результат поиска внутреннего кода по UTF-8 — результат-`data class` для
 * выходных параметров `num_bytes`/`is_accent` (D9).
 *
 * @property code Найденный код внутреннего символа (C `const letter_code *` →
 *   nullable-ссылка; `null` — не найден, ASCII-символ или акцент)
 * @property numBytes Количество байт UTF-8-символа (C выходной параметр
 *   `num_bytes`)
 * @property isAccent Комбинирующий (акцентный) символ (C выходной параметр
 *   `is_accent`)
 */
data class LetterCodeForUtf8(val code: LetterCode?, val numBytes: Int, val isAccent: Boolean)

/**
 * Возвращает код внутреннего символа по UTF-8 (`get_letter_code_for_utf8`,
 * `encoding.c:794–825`).
 *
 * Ветки по старшим битам первого байта: ASCII (< 0x80) → [singleChar] с
 * `numBytes = 1`; 2-байтовый → ключ из двух байтов, при
 * [isCombiningChar] — `null`-код с `isAccent = true`; 3-байтовый → ключ из
 * трёх байтов; иначе (continuation/неизвестный) → `numBytes = 1`, ключ 0 →
 * `null`. Затем поиск в [EncodingData.fromUtf8Table] через
 * [searchUtf8Table].
 *
 * @param c Буфер входа (C `const char *c` → `ByteArray`)
 * @param offset Смещение первого байта символа
 * @return [LetterCodeForUtf8] — код, количество байт и признак акцента
 */
private fun getLetterCodeForUtf8(c: ByteArray, offset: Int): LetterCodeForUtf8 {
    var isAccent = false
    val uc0 = c[offset].toInt() and 0xff
    var keyUtf8 = 0
    var numBytes = 1

    if (uc0 < 0x80) {
        singleChar = LetterCode(uc0, 1, intArrayOf(uc0, 0, 0))
        return LetterCodeForUtf8(singleChar, 1, false)
    } else if ((uc0 and 0xe0) == 0xc0 && (c[offset + 1].toInt() and 0xc0) == 0x80) {
        // 2-byte character
        numBytes = 2
        val uc1 = c[offset + 1].toInt() and 0xff
        keyUtf8 = uc0 or (uc1 shl 8)
        if (isCombiningChar(uc0, uc1)) {
            return LetterCodeForUtf8(null, 2, true)
        }
    } else if ((uc0 and 0xf0) == 0xe0 && (c[offset + 1].toInt() and 0xc0) == 0x80 &&
        (c[offset + 2].toInt() and 0xc0) == 0x80
    ) {
        // 3-byte character
        numBytes = 3
        val uc1 = c[offset + 1].toInt() and 0xff
        val uc2 = c[offset + 2].toInt() and 0xff
        keyUtf8 = uc0 or (uc1 shl 8) or (uc2 shl 16)
    }
    if (keyUtf8 == 0) {
        return LetterCodeForUtf8(null, numBytes, isAccent)
    }
    val key = FromUtf8Lookup(keyUtf8, null)
    return LetterCodeForUtf8(
        searchUtf8Table(key, EncodingData.fromUtf8Table, EncodingData.utf8TableSize),
        numBytes,
        isAccent,
    )
}

/**
 * Возвращает код внутреннего символа для пары «символ + комбинирующий акцент»
 * (`get_letter_code_for_combining_utf8`, `encoding.c:827–842`).
 *
 * Собирает ключ декомпозиции: код акцента сдвигается на 8 бит на каждый байт
 * [prevBytes] (C `switch` с fallthrough: 2 → `<<= 16`, 1 → `<<= 8`, иначе
 * `null`), затем при bitwise-OR с кодом предыдущего символа; поиск в
 * [EncodingData.fromUtf8DecomposedTable] через [searchUtf8Table].
 *
 * @param prevChar Буфер предыдущего символа (C `const char *prev_char` →
 *   `ByteArray`)
 * @param combiningChar Буфер комбинирующего символа (C `const char
 *   *combining_char` → `ByteArray`)
 * @return Код внутреннего символа или `null` (C `NULL`)
 */
private fun getLetterCodeForCombiningUtf8(prevChar: ByteArray, combiningChar: ByteArray): LetterCode? {
    val prevCode = getUtf8Code(prevChar, 0)
    val code = getUtf8Code(combiningChar, 0)
    var combined = code.value
    when (prevCode.numBytes) {
        2 -> combined = combined shl 16 // fallthrough
        1 -> combined = combined shl 8
        else -> return null
    }
    combined = combined or prevCode.value

    val key = FromUtf8Lookup(combined, null)
    return searchUtf8Table(key, EncodingData.fromUtf8DecomposedTable, EncodingData.decomposedTableSize)
}

/**
 * Проверяет ASCII-символ (`is_ascii`, `encoding.c:909–912`).
 *
 * @param utf8Char Буфер UTF-8 (C `const char *utf8_char` → `ByteArray`)
 * @param offset Смещение первого байта символа
 * @return `true`, если старший бит байта сброшен (C `((uint8_t) *utf8_char &
 *   0x80) == 0`)
 */
private fun isAscii(utf8Char: ByteArray, offset: Int): Boolean {
    return (utf8Char[offset].toInt() and 0x80) == 0
}

/**
 * Определяет кодировку по языку игры (`encoding_determine`,
 * `encoding.c:844–888`).
 *
 * C-комментарий: Windows-1250 (центральная/восточная Европа) — только
 * польский; Windows-1251 (кириллица) — только русский; Windows-1253 (грецкая)
 * — только грецкий; Windows-950 (Big5) — только традиционная китайская; смесь
 * Windows-1250/1252 — чешский фан-перевод; Windows-1252 (западная Европа) —
 * все остальные языки. Мультибайтовые кодировки (японская, корейская,
 * китайская) инициализируют свои подмодули и оставляют `toUtf8Table = null`.
 * Затем строит обе обратные таблицы и возвращает выбранную кодировку.
 *
 * @param language Язык игры (C `language_type language` → [LanguageType])
 * @return Выбранная кодировка (C `data.encoding`)
 */
fun encodingDetermine(language: LanguageType): EncodingType {
    when (language) {
        LanguageType.POLISH -> {
            EncodingData.toUtf8Table = highToUtf8Eastern
            EncodingData.encoding = EncodingType.EASTERN_EUROPE
        }
        LanguageType.CZECH -> {
            EncodingData.toUtf8Table = highToUtf8Czech
            EncodingData.encoding = EncodingType.CZECH
        }
        LanguageType.RUSSIAN -> {
            EncodingData.toUtf8Table = highToUtf8Cyrillic
            EncodingData.encoding = EncodingType.CYRILLIC
        }
        LanguageType.GREEK -> {
            EncodingData.toUtf8Table = highToUtf8Greek
            EncodingData.encoding = EncodingType.GREEK
        }
        LanguageType.TRADITIONAL_CHINESE -> {
            encodingTradChineseInit()
            EncodingData.toUtf8Table = null
            EncodingData.encoding = EncodingType.TRADITIONAL_CHINESE
        }
        LanguageType.SIMPLIFIED_CHINESE -> {
            encodingSimpChineseInit()
            EncodingData.toUtf8Table = null
            EncodingData.encoding = EncodingType.SIMPLIFIED_CHINESE
        }
        LanguageType.KOREAN -> {
            encodingKoreanInit()
            EncodingData.toUtf8Table = null
            EncodingData.encoding = EncodingType.KOREAN
        }
        LanguageType.JAPANESE -> {
            encodingJapaneseInit()
            EncodingData.toUtf8Table = null
            EncodingData.encoding = EncodingType.JAPANESE
        }
        else -> { // assume Western encoding
            EncodingData.toUtf8Table = highToUtf8Default
            EncodingData.encoding = EncodingType.WESTERN_EUROPE
        }
    }
    buildReverseLookupTable()
    buildDecomposedLookupTable()
    return EncodingData.encoding
}

/**
 * Возвращает текущую кодировку (`encoding_get`, `encoding.c:890–893`).
 *
 * @return Выбранная кодировка (C `data.encoding`)
 */
fun encodingGet(): EncodingType {
    return EncodingData.encoding
}

/**
 * Проверяет, мультибайтовая ли текущая кодировка (`encoding_is_multibyte`,
 * `encoding.c:895–898`): у мультибайтовых кодировок (японская, корейская,
 * китайская) прямая таблица — `null` (D10: C `!data.to_utf8_table` → `Boolean`).
 *
 * @return `true`, если прямая таблица — `null`
 */
fun encodingIsMultibyte(): Boolean {
    return EncodingData.toUtf8Table == null
}

/**
 * Проверяет, использует ли система декомпозированную форму (`encoding_system_uses_decomposed`,
 * `encoding.c:900–907`).
 *
 * Расхождение с C (D11): C `#ifdef __APPLE__` — compile-time проверка; Kotlin —
 * runtime-проверка `System.getProperty("os.name")` на «Mac».
 *
 * @return `true` на macOS
 */
fun encodingSystemUsesDecomposed(): Boolean {
    val osName = System.getProperty("os.name")
    return osName != null && osName.contains("Mac")
}

/**
 * Проверяет, может ли система отобразить UTF-8-символ (`encoding_can_display`,
 * `encoding.c:914–917`): ASCII или символ найден в обратной таблице (D10: C
 * `int` → `Boolean`).
 *
 * @param utf8Char Буфер UTF-8 (C `const char *utf8_char` → `ByteArray`)
 * @param offset Смещение первого байта символа
 * @return `true`, если символ отображаем
 */
fun encodingCanDisplay(utf8Char: ByteArray, offset: Int): Boolean {
    return isAscii(utf8Char, offset) || getLetterCodeForUtf8(utf8Char, offset).code != null
}

/**
 * Конвертирует строку из внутренней кодировки в UTF-8 (`encoding_to_utf8`,
 * `encoding.c:919–967`).
 *
 * Ветка мультибайтовых кодировок (`toUtf8Table == null`): делегирование
 * подмодулю по кодировке ([encodingKoreanToUtf8] /
 * [encodingTradChineseToUtf8] / [encodingSimpChineseToUtf8] /
 * [encodingJapaneseToUtf8]); неизвестная кодировка — пустая строка. Иначе
 * цикл по входу (NUL-терминированному): ASCII (< 0x80) копируется построчно,
 * иначе [getLetterCodeForInternal] и запись `utf8Value` либо
 * `utf8Decomposed` (при `decompose` и `bytesDecomposed > 0`); граница записи —
 * `outputLength - 1`; завершение нулём.
 *
 * @param input Входная строка внутренней кодировки (C `const uint8_t *input`
 *   → `ByteArray`, NUL-терминированная)
 * @param output Выходной буфер UTF-8 (C `char *output` → `ByteArray`)
 * @param outputLength Длина буфера [output] (C `int output_length`)
 * @param decompose Использовать декомпозированную форму (C `int decomposed`
 *   → `Boolean`, D10; сигнатура — `encoding.h:63`)
 */
fun encodingToUtf8(input: ByteArray, output: ByteArray, outputLength: Int, decompose: Boolean) {
    if (EncodingData.toUtf8Table == null) {
        when (EncodingData.encoding) {
            EncodingType.KOREAN -> encodingKoreanToUtf8(input, output, outputLength)
            EncodingType.TRADITIONAL_CHINESE -> encodingTradChineseToUtf8(input, output, outputLength)
            EncodingType.SIMPLIFIED_CHINESE -> encodingSimpChineseToUtf8(input, output, outputLength)
            EncodingType.JAPANESE -> encodingJapaneseToUtf8(input, output, outputLength)
            else -> output[0] = 0
        }
        return
    }
    val maxOutput = outputLength - 1
    var ii = 0
    var oi = 0
    while (input[ii].toInt() != 0 && oi < maxOutput) {
        val c = input[ii].toInt() and 0xff
        if (c < 0x80) {
            output[oi] = input[ii]
            oi++
        } else {
            // multi-byte char
            val code = getLetterCodeForInternal(c)!!
            val numBytes: Int
            val bytes: IntArray
            if (decompose && code.bytesDecomposed > 0) {
                numBytes = code.bytesDecomposed
                bytes = code.utf8Decomposed
            } else {
                numBytes = code.bytes
                bytes = code.utf8Value
            }
            if (numBytes != 0) {
                if (oi + numBytes >= maxOutput) {
                    break
                }
                for (i in 0 until numBytes) {
                    output[oi] = bytes[i].toByte()
                    oi++
                }
            }
        }
        ii++
    }
    output[oi] = 0
}

/**
 * Конвертирует UTF-8-строку во внутреннюю кодировку (`encoding_from_utf8`,
 * `encoding.c:969–1020`).
 *
 * Ветка мультибайтовых кодировок (`toUtf8Table == null`): делегирование
 * подмодулю по кодировке ([encodingKoreanFromUtf8] /
 * [encodingTradChineseFromUtf8] / [encodingSimpChineseFromUtf8] /
 * [encodingJapaneseFromUtf8]) с `return`. Иначе цикл: ASCII копируется
 * построчно; иначе [getLetterCodeForUtf8] — при `code != null` пишется
 * `internalValue`; при `isAccent` — [getLetterCodeForCombiningUtf8] по
 * предыдущему символу с откатом `--output` (перезапись внутреннего кода
 * основы акцентом) или `?` при промахе; иначе `?`; сдвиг входа на `numBytes`;
 * завершение нулём.
 *
 * @param input Входная UTF-8-строка (C `const char *input` → `ByteArray`,
 *   NUL-терминированная)
 * @param output Выходной буфер внутренней кодировки (C `uint8_t *output` →
 *   `ByteArray`)
 * @param outputLength Длина буфера [output] (C `int output_length`)
 */
fun encodingFromUtf8(input: ByteArray, output: ByteArray, outputLength: Int) {
    if (EncodingData.toUtf8Table == null) {
        when (EncodingData.encoding) {
            EncodingType.KOREAN -> {
                encodingKoreanFromUtf8(input, output, outputLength)
                return
            }
            EncodingType.TRADITIONAL_CHINESE -> {
                encodingTradChineseFromUtf8(input, output, outputLength)
                return
            }
            EncodingType.SIMPLIFIED_CHINESE -> {
                encodingSimpChineseFromUtf8(input, output, outputLength)
                return
            }
            EncodingType.JAPANESE -> {
                encodingJapaneseFromUtf8(input, output, outputLength)
                return
            }
            else -> {}
        }
    }
    val maxOutput = outputLength - 1
    var ii = 0
    var oi = 0
    var prevInput = 0
    while (input[ii].toInt() != 0 && oi < maxOutput) {
        if (isAscii(input, ii)) {
            output[oi] = input[ii]
            prevInput = ii
            oi++
            ii++
        } else {
            // multi-byte char
            val result = getLetterCodeForUtf8(input, ii)
            val code = result.code
            if (code != null) {
                output[oi] = code.internalValue.toByte()
            } else if (result.isAccent) {
                val combined = getLetterCodeForCombiningUtf8(
                    input.copyOfRange(prevInput, prevInput + 3),
                    input.copyOfRange(ii, ii + 3),
                )
                if (combined != null) {
                    oi--
                    output[oi] = combined.internalValue.toByte()
                } else {
                    output[oi] = '?'.code.toByte()
                }
            } else {
                output[oi] = '?'.code.toByte()
            }
            oi++
            prevInput = ii
            ii += result.numBytes
        }
    }
    output[oi] = 0
}

/**
 * Возвращает количество байт UTF-8-символа (`encoding_get_utf8_character_bytes`,
 * `encoding.c:1022–1036`).
 *
 * Ветки по старшим битам: `0xxx xxxx` → 1, `110x xxxx` → 2, `1110 xxxx` → 3,
 * `1111 0xxx` → 4; continuation-байт или неизвестный → 1 (fallback).
 *
 * @param input Первый байт символа (C `const char input` → `Int`; знаковое
 *   значение байта работает — маски применяются к младшим битам)
 * @return Количество байт символа
 */
fun encodingGetUtf8CharacterBytes(input: Int): Int {
    if ((input and 0x80) == 0) { // 0xxx xxxx
        return 1
    } else if ((input and 0xe0) == 0xc0) { // 110x xxxx
        return 2
    } else if ((input and 0xf0) == 0xe0) { // 1110 xxxx
        return 3
    } else if ((input and 0xf8) == 0xf0) { // 1111 0xxx
        return 4
    }
    // continuation byte or unknown: fall back to 1
    return 1
}

/**
 * Конвертирует UTF-16-строку в UTF-8 (`encoding_utf16_to_utf8`,
 * `encoding.c:1038–1060`).
 *
 * Ветки по значению UTF-16-единицы: `< 0xFF80` → 1 байт; `< 0xF800` → 2
 * байта; суррогатная пара (0xD800–0xDBFF + 0xDC00–0xDFFF) → 4 байта со
 * сдвигом `i += 1`; иначе → 3 байта. Завершение нулём.
 *
 * @param input Входная UTF-16-строка (C `const uint16_t *input` → `IntArray`,
 *   NUL-терминированная)
 * @param output Выходной буфер UTF-8 (C `char *output` → `ByteArray`)
 */
fun encodingUtf16ToUtf8(input: IntArray, output: ByteArray) {
    var oi = 0
    var i = 0
    while (input[i] != 0) {
        val c = input[i]
        if ((c and 0xff80) == 0) {
            output[oi] = (c and 0xff).toByte()
            oi++
        } else if ((c and 0xf800) == 0) {
            output[oi] = (((c shr 6) and 0xff) or 0xc0).toByte()
            oi++
            output[oi] = ((c and 0x3f) or 0x80).toByte()
            oi++
        } else if ((c and 0xfc00) == 0xd800 && (input[i + 1] and 0xfc00) == 0xdc00) {
            output[oi] = (((c + 64) shr 8) and 0x3 or 0xf0).toByte()
            oi++
            output[oi] = (((c shr 2) + 16) and 0x3f or 0x80).toByte()
            oi++
            output[oi] = (((c shr 4) and 0x30) or 0x80 or ((input[i + 1] shl 2) and 0xf)).toByte()
            oi++
            output[oi] = ((input[i + 1] and 0x3f) or 0x80).toByte()
            oi++
            i += 1
        } else {
            output[oi] = (((c shr 12) and 0xf) or 0xe0).toByte()
            oi++
            output[oi] = (((c shr 6) and 0x3f) or 0x80).toByte()
            oi++
            output[oi] = ((c and 0x3f) or 0x80).toByte()
            oi++
        }
        i++
    }
    output[oi] = 0
}

/**
 * Конвертирует UTF-8-строку в UTF-16 (`encoding_utf8_to_utf16`,
 * `encoding.c:1062–1078`).
 *
 * Ветки по старшим битам первого байта: `& 0xE0 == 0xE0` → 3 байта;
 * `& 0xC0 == 0xC0` → 2 байта; иначе → 1 байт. Сдвиг входа на 1/2/3;
 * завершение нулём.
 *
 * @param input Входная UTF-8-строка (C `const char *input` → `ByteArray`,
 *   NUL-терминированная)
 * @param output Выходной буфер UTF-16 (C `uint16_t *output` → `IntArray`)
 */
fun encodingUtf8ToUtf16(input: ByteArray, output: IntArray) {
    var oi = 0
    var i = 0
    while (input[i].toInt() != 0) {
        val b0 = input[i].toInt()
        if ((b0 and 0xe0) == 0xe0) {
            output[oi] = ((b0 and 0x0f) shl 12) or ((input[i + 1].toInt() and 0x3f) shl 6) or
                (input[i + 2].toInt() and 0x3f)
            i += 3
        } else if ((b0 and 0xc0) == 0xc0) {
            output[oi] = ((b0 and 0x1f) shl 6) or (input[i + 1].toInt() and 0x3f)
            i += 2
        } else {
            output[oi] = b0 and 0xffff // C: char → uint16_t (знаковое расширение + усечение)
            i += 1
        }
        oi++
    }
    output[oi] = 0
}
