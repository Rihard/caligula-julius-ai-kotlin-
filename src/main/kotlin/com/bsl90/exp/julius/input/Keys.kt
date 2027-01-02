package com.bsl90.exp.julius.input

/**
 * Клавиши и модификаторы — заглушка заголовочного модуля `input/keys.h`.
 *
 * Файл — домашний для будущего полного порта `input/keys.c` (дополняется на
 * месте). Сейчас содержит только объявления, нужные модулю
 * `core/hotkey_config.c` ([com.bsl90.exp.julius.core.HotkeyConfig]):
 *
 * - enum `key_type` (`keys.h:6–102`) — 92 члена плотного диапазона
 *   (`KEY_TYPE_NONE` = 0 … `KEY_TYPE_NON_US` = 90, `KEY_TYPE_MAX_ITEMS` = 91)
 *   → [KeyType];
 * - enum `key_modifier_type` (`keys.h:104–110`) — 5 членов с битовыми
 *   значениями (0/1/2/4/8) → [KeyModifierType];
 * - `key_combination_name` (`keys.h:112`) → [keyCombinationName] — **заглушка**;
 * - `key_combination_from_name` (`keys.h:114`) → [keyCombinationFromName] —
 *   **заглушка** (два выходных параметра C → [KeyCombination]);
 * - `key_combination_display_name` (`keys.h:116`) — **не переносится**
 *   (модулю `hotkey_config` не нужна).
 *
 * Реальная реализация — `input/keys.c` (таблицы имён клавиш и разбора строки
 * комбинации); не перенесён.
 */

/**
 * Клавиши клавиатуры (`key_type`, `keys.h:6–102`) — плотный enum 0–91.
 *
 * Числовые значения сохранены как в C. `MAX_ITEMS` = 91 — граница диапазона,
 * в C используется как счётчик членов (`KEY_TYPE_MAX_ITEMS`).
 */
enum class KeyType(val value: Int) {
    /** KEY_TYPE_NONE = 0 (`keys.h:7`) — клавиша отсутствует */
    NONE(0),

    /** KEY_TYPE_A = 1 (`keys.h:8`) */
    A(1),

    /** KEY_TYPE_B = 2 (`keys.h:9`) */
    B(2),

    /** KEY_TYPE_C = 3 (`keys.h:10`) */
    C(3),

    /** KEY_TYPE_D = 4 (`keys.h:11`) */
    D(4),

    /** KEY_TYPE_E = 5 (`keys.h:12`) */
    E(5),

    /** KEY_TYPE_F = 6 (`keys.h:13`) */
    F(6),

    /** KEY_TYPE_G = 7 (`keys.h:14`) */
    G(7),

    /** KEY_TYPE_H = 8 (`keys.h:15`) */
    H(8),

    /** KEY_TYPE_I = 9 (`keys.h:16`) */
    I(9),

    /** KEY_TYPE_J = 10 (`keys.h:17`) */
    J(10),

    /** KEY_TYPE_K = 11 (`keys.h:18`) */
    K(11),

    /** KEY_TYPE_L = 12 (`keys.h:19`) */
    L(12),

    /** KEY_TYPE_M = 13 (`keys.h:20`) */
    M(13),

    /** KEY_TYPE_N = 14 (`keys.h:21`) */
    N(14),

    /** KEY_TYPE_O = 15 (`keys.h:22`) */
    O(15),

    /** KEY_TYPE_P = 16 (`keys.h:23`) */
    P(16),

    /** KEY_TYPE_Q = 17 (`keys.h:24`) */
    Q(17),

    /** KEY_TYPE_R = 18 (`keys.h:25`) */
    R(18),

    /** KEY_TYPE_S = 19 (`keys.h:26`) */
    S(19),

    /** KEY_TYPE_T = 20 (`keys.h:27`) */
    T(20),

    /** KEY_TYPE_U = 21 (`keys.h:28`) */
    U(21),

    /** KEY_TYPE_V = 22 (`keys.h:29`) */
    V(22),

    /** KEY_TYPE_W = 23 (`keys.h:30`) */
    W(23),

    /** KEY_TYPE_X = 24 (`keys.h:31`) */
    X(24),

    /** KEY_TYPE_Y = 25 (`keys.h:32`) */
    Y(25),

    /** KEY_TYPE_Z = 26 (`keys.h:33`) */
    Z(26),

    /** KEY_TYPE_1 = 27 (`keys.h:34`) */
    `1`(27),

    /** KEY_TYPE_2 = 28 (`keys.h:35`) */
    `2`(28),

    /** KEY_TYPE_3 = 29 (`keys.h:36`) */
    `3`(29),

    /** KEY_TYPE_4 = 30 (`keys.h:37`) */
    `4`(30),

    /** KEY_TYPE_5 = 31 (`keys.h:38`) */
    `5`(31),

    /** KEY_TYPE_6 = 32 (`keys.h:39`) */
    `6`(32),

    /** KEY_TYPE_7 = 33 (`keys.h:40`) */
    `7`(33),

    /** KEY_TYPE_8 = 34 (`keys.h:41`) */
    `8`(34),

    /** KEY_TYPE_9 = 35 (`keys.h:42`) */
    `9`(35),

    /** KEY_TYPE_0 = 36 (`keys.h:43`) */
    `0`(36),

    /** KEY_TYPE_MINUS = 37 (`keys.h:44`) — дефис/минус */
    MINUS(37),

    /** KEY_TYPE_EQUALS = 38 (`keys.h:45`) — равно/плюс */
    EQUALS(38),

    /** KEY_TYPE_ENTER = 39 (`keys.h:46`) */
    ENTER(39),

    /** KEY_TYPE_ESCAPE = 40 (`keys.h:47`) */
    ESCAPE(40),

    /** KEY_TYPE_BACKSPACE = 41 (`keys.h:48`) */
    BACKSPACE(41),

    /** KEY_TYPE_TAB = 42 (`keys.h:49`) */
    TAB(42),

    /** KEY_TYPE_SPACE = 43 (`keys.h:50`) — пробел */
    SPACE(43),

    /** KEY_TYPE_LEFTBRACKET = 44 (`keys.h:51`) — `[` */
    LEFTBRACKET(44),

    /** KEY_TYPE_RIGHTBRACKET = 45 (`keys.h:52`) — `]` */
    RIGHTBRACKET(45),

    /** KEY_TYPE_BACKSLASH = 46 (`keys.h:53`) */
    BACKSLASH(46),

    /** KEY_TYPE_SEMICOLON = 47 (`keys.h:54`) */
    SEMICOLON(47),

    /** KEY_TYPE_APOSTROPHE = 48 (`keys.h:55`) */
    APOSTROPHE(48),

    /** KEY_TYPE_GRAVE = 49 (`keys.h:56`) — grave/tilde */
    GRAVE(49),

    /** KEY_TYPE_COMMA = 50 (`keys.h:57`) */
    COMMA(50),

    /** KEY_TYPE_PERIOD = 51 (`keys.h:58`) */
    PERIOD(51),

    /** KEY_TYPE_SLASH = 52 (`keys.h:59`) */
    SLASH(52),

    /** KEY_TYPE_F1 = 53 (`keys.h:60`) */
    F1(53),

    /** KEY_TYPE_F2 = 54 (`keys.h:61`) */
    F2(54),

    /** KEY_TYPE_F3 = 55 (`keys.h:62`) */
    F3(55),

    /** KEY_TYPE_F4 = 56 (`keys.h:63`) */
    F4(56),

    /** KEY_TYPE_F5 = 57 (`keys.h:64`) */
    F5(57),

    /** KEY_TYPE_F6 = 58 (`keys.h:65`) */
    F6(58),

    /** KEY_TYPE_F7 = 59 (`keys.h:66`) */
    F7(59),

    /** KEY_TYPE_F8 = 60 (`keys.h:67`) */
    F8(60),

    /** KEY_TYPE_F9 = 61 (`keys.h:68`) */
    F9(61),

    /** KEY_TYPE_F10 = 62 (`keys.h:69`) */
    F10(62),

    /** KEY_TYPE_F11 = 63 (`keys.h:70`) */
    F11(63),

    /** KEY_TYPE_F12 = 64 (`keys.h:71`) */
    F12(64),

    /** KEY_TYPE_INSERT = 65 (`keys.h:72`) */
    INSERT(65),

    /** KEY_TYPE_DELETE = 66 (`keys.h:73`) */
    DELETE(66),

    /** KEY_TYPE_HOME = 67 (`keys.h:74`) */
    HOME(67),

    /** KEY_TYPE_END = 68 (`keys.h:75`) */
    END(68),

    /** KEY_TYPE_PAGEUP = 69 (`keys.h:76`) */
    PAGEUP(69),

    /** KEY_TYPE_PAGEDOWN = 70 (`keys.h:77`) */
    PAGEDOWN(70),

    /** KEY_TYPE_RIGHT = 71 (`keys.h:79`) — стрелка вправо */
    RIGHT(71),

    /** KEY_TYPE_LEFT = 72 (`keys.h:80`) — стрелка влево */
    LEFT(72),

    /** KEY_TYPE_DOWN = 73 (`keys.h:81`) — стрелка вниз */
    DOWN(73),

    /** KEY_TYPE_UP = 74 (`keys.h:82`) — стрелка вверх */
    UP(74),

    /** KEY_TYPE_KP_1 = 75 (`keys.h:84`) — цифровая клавиатура */
    KP_1(75),

    /** KEY_TYPE_KP_2 = 76 (`keys.h:85`) */
    KP_2(76),

    /** KEY_TYPE_KP_3 = 77 (`keys.h:86`) */
    KP_3(77),

    /** KEY_TYPE_KP_4 = 78 (`keys.h:87`) */
    KP_4(78),

    /** KEY_TYPE_KP_5 = 79 (`keys.h:88`) */
    KP_5(79),

    /** KEY_TYPE_KP_6 = 80 (`keys.h:89`) */
    KP_6(80),

    /** KEY_TYPE_KP_7 = 81 (`keys.h:90`) */
    KP_7(81),

    /** KEY_TYPE_KP_8 = 82 (`keys.h:91`) */
    KP_8(82),

    /** KEY_TYPE_KP_9 = 83 (`keys.h:92`) */
    KP_9(83),

    /** KEY_TYPE_KP_0 = 84 (`keys.h:93`) */
    KP_0(84),

    /** KEY_TYPE_KP_PERIOD = 85 (`keys.h:94`) */
    KP_PERIOD(85),

    /** KEY_TYPE_KP_PLUS = 86 (`keys.h:95`) */
    KP_PLUS(86),

    /** KEY_TYPE_KP_MINUS = 87 (`keys.h:96`) */
    KP_MINUS(87),

    /** KEY_TYPE_KP_MULTIPLY = 88 (`keys.h:97`) */
    KP_MULTIPLY(88),

    /** KEY_TYPE_KP_DIVIDE = 89 (`keys.h:98`) */
    KP_DIVIDE(89),

    /**
     * KEY_TYPE_NON_US = 90 (`keys.h:100`) — клавиша слева от левого Shift
     * на ISO (Non-US) клавиатурах, обычно `\` или `<`.
     */
    NON_US(90),

    /** KEY_TYPE_MAX_ITEMS = 91 (`keys.h:101`) — граница диапазона (счётчик членов) */
    MAX_ITEMS(91);

    companion object {
        /**
         * Находит клавишу по числовому значению.
         *
         * @param value Числовое значение клавиши
         * @return Клавиша или `null`, если не найдена
         */
        fun fromValue(value: Int): KeyType? = entries.firstOrNull { it.value == value }
    }
}

/**
 * Модификаторы клавиатуры (`key_modifier_type`, `keys.h:104–110`) — битовые
 * значения: в C комбинируются побитовым `|` (модуль `hotkey_config`
 * использует `KEY_MOD_NONE`/`KEY_MOD_CTRL`/`KEY_MOD_ALT`).
 */
enum class KeyModifierType(val value: Int) {
    /** KEY_MOD_NONE = 0 (`keys.h:105`) — без модификаторов */
    NONE(0),

    /** KEY_MOD_SHIFT = 1 (`keys.h:106`) */
    SHIFT(1),

    /** KEY_MOD_CTRL = 2 (`keys.h:107`) */
    CTRL(2),

    /** KEY_MOD_ALT = 4 (`keys.h:108`) */
    ALT(4),

    /** KEY_MOD_GUI = 8 (`keys.h:109`) — Cmd/Win */
    GUI(8);

    companion object {
        /**
         * Находит модификатор по числовому значению.
         *
         * @param value Числовое значение модификатора
         * @return Модификатор или `null`, если не найден
         */
        fun fromValue(value: Int): KeyModifierType? = entries.firstOrNull { it.value == value }
    }
}

/**
 * Разобранная комбинация «клавица + модификаторы» — результат выходных
 * параметров C `key_combination_from_name(const char *name, key_type *key,
 * key_modifier_type *modifiers)` (`keys.h:114`): два выходных параметра →
 * `data class` результата (type-mapping).
 *
 * @property key Клавица
 * @property modifiers Модификаторы
 */
data class KeyCombination(val key: KeyType, val modifiers: KeyModifierType)

/**
 * Имя комбинации клавиш (`key_combination_name`, `keys.h:112`) — **заглушка**.
 *
 * В C (`input/keys.c`) функция возвращает строковое имя комбинации по
 * таблицам имён клавиш и модификаторов. Здесь всегда возвращается пустая
 * строка — значение нетронутой таблицы C.
 *
 * Последствие: сохранённый INI-файл (`hotkeyConfigSave`) содержит пустые
 * значения — строки вида «arrow_up=\n».
 *
 * @param key Клавица
 * @param modifiers Модификаторы
 * @return Имя комбинации (всегда `""` — заглушка)
 */
fun keyCombinationName(key: KeyType, modifiers: KeyModifierType): String = ""

/**
 * Разбор имени комбинации клавиш (`key_combination_from_name`, `keys.h:114`)
 * — **заглушка**.
 *
 * В C (`input/keys.c`) функция разбирает строку вида «Ctrl+Alt+Delete» в
 * клавицу и модификаторы (выходные параметры `key_type *`,
 * `key_modifier_type *`) и возвращает 1 при успехе. Здесь всегда
 * возвращается null — разбор не удался (значение нетронутой таблицы C).
 *
 * Последствие: строки INI-файла при загрузке не разбираются —
 * `addMapping` (`core/HotkeyConfig.kt`) ничего не добавляет.
 *
 * @param name Имя комбинации (разбираемая строка)
 * @return Разобранная комбинация или null (всегда null — заглушка)
 */
fun keyCombinationFromName(name: String): KeyCombination? = null