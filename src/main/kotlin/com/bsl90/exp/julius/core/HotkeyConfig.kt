package com.bsl90.exp.julius.core

import com.bsl90.exp.julius.game.systemKeyboardKeyForSymbol
import com.bsl90.exp.julius.input.KeyModifierType
import com.bsl90.exp.julius.input.KeyType
import com.bsl90.exp.julius.input.hotkeyInstallMapping
import com.bsl90.exp.julius.input.keyCombinationFromName
import com.bsl90.exp.julius.input.keyCombinationName

/**
 * Конфигурация горячих клавиш — модуль `core/hotkey_config.c` (+
 * `core/hotkey_config.h`).
 *
 * Конфигурация горячих клавиш: enum действий [HotkeyAction] (63 действия +
 * `MAX_ITEMS`), маппинг «клавиша + модификаторы + действие»
 * ([HotkeyMapping]), статическое состояние (дефолтные раскладки — до 2
 * маппингов на действие с учётом текущей раскладки клавиатуры — и
 * загруженные маппинги), загрузка/сохранение INI-файла `julius-hotkeys.ini`
 * (с миграцией переименованных ключей `build_clear_land` ↔
 * `build_vacant_house`) и установка маппингов через [hotkeyInstallMapping].
 *
 * C-потребители (4 файла, справочно): `game/game.c` (`hotkey_config_load` в
 * `game_init`), `window/hotkey_config.c` (`hotkey_for_action`,
 * `hotkey_default_for_action`, `hotkey_config_clear`,
 * `hotkey_config_add_mapping`, `hotkey_config_save`),
 * `window/hotkey_editor.c` / `.h` (include), `input/hotkey.h` (include
 * `core/hotkey_config.h` ради типов). Kotlin-потребителей пока нет.
 *
 * Зависимости: `core/FileObj.kt` ([fileOpen]/[fileClose] — перенесены,
 * porting-070; [fileOpen] — заглушка платформенного менеджера, всегда null),
 * `core/Log.kt` ([logInfo]/[logError] — перенесены), `input/Keys.kt`
 * ([KeyType]/[KeyModifierType]/[keyCombinationFromName]/[keyCombinationName]
 * — заглушки), `input/Hotkey.kt` ([hotkeyInstallMapping] — заглушка),
 * `game/System.kt` ([systemKeyboardKeyForSymbol] — заглушка).
 */

/**
 * MAX_LINE = 100 — `#define` из `hotkey_config.c:11` — размер C-буфера
 * `fgets` в [loadFile].
 *
 * Расхождение (D5): в порту не ограничивает длину строки — `readLine()`
 * читает строку любой длины; константа сохранена как константа модуля.
 */
const val MAX_LINE = 100

/**
 * MAX_MAPPINGS = 126 — `#define` из `hotkey_config.c:12`
 * (`HOTKEY_MAX_ITEMS * 2` = 63 × 2) — вместимость массива загруженных
 * маппингов.
 */
const val MAX_MAPPINGS = 126

/**
 * INI_FILENAME = «julius-hotkeys.ini» — `hotkey_config.c:14` — имя файла
 * конфигурации горячих клавиш.
 */
const val INI_FILENAME = "julius-hotkeys.ini"

/**
 * Ключи INI — `ini_keys[]` (`hotkey_config.c:17–81`) — 63 имени ключей в
 * том же порядке, что и действия [HotkeyAction] (`INI_KEYS[i]` — имя ключа
 * действия [HotkeyAction.entries[i]]). C-`static` → `private`.
 */
private val INI_KEYS: Array<String> = arrayOf(
    "arrow_up",
    "arrow_down",
    "arrow_left",
    "arrow_right",
    "toggle_pause",
    "toggle_overlay",
    "cycle_legion",
    "increase_game_speed",
    "decrease_game_speed",
    "rotate_map_left",
    "rotate_map_right",
    "build_clear",
    "build_house",
    "build_road",
    "build_plaza",
    "build_gardens",
    "build_prefecture",
    "build_engineers_post",
    "build_doctor",
    "build_granary",
    "build_warehouse",
    "build_market",
    "build_wall",
    "build_gatehouse",
    "build_reservoir",
    "build_aqueduct",
    "build_fountain",
    "show_advisor_labor",
    "show_advisor_military",
    "show_advisor_imperial",
    "show_advisor_ratings",
    "show_advisor_trade",
    "show_advisor_population",
    "show_advisor_health",
    "show_advisor_education",
    "show_advisor_entertainment",
    "show_advisor_religion",
    "show_advisor_financial",
    "show_advisor_chief",
    "show_overlay_water",
    "show_overlay_fire",
    "show_overlay_damage",
    "show_overlay_crime",
    "show_overlay_problems",
    "editor_toggle_battle_info",
    "load_file",
    "save_file",
    "go_to_bookmark_1",
    "go_to_bookmark_2",
    "go_to_bookmark_3",
    "go_to_bookmark_4",
    "set_bookmark_1",
    "set_bookmark_2",
    "set_bookmark_3",
    "set_bookmark_4",
    "center_screen",
    "toggle_fullscreen",
    "resize_to_640",
    "resize_to_800",
    "resize_to_1024",
    "save_screenshot",
    "save_city_screenshot",
    "clone_building",
)

/**
 * Действия горячих клавиш (`hotkey_action`, `hotkey_config.h:6–71`) —
 * плотный enum 0–63: 63 действия + [MAX_ITEMS] = 63 (граница диапазона,
 * в C используется как счётчик членов).
 *
 * Числовые значения сохранены как в C. Порядок членов совпадает с порядком
 * [INI_KEYS].
 */
enum class HotkeyAction(val value: Int) {
    /** HOTKEY_ARROW_UP = 0 (`hotkey_config.h:7`) */
    ARROW_UP(0),

    /** HOTKEY_ARROW_DOWN = 1 (`hotkey_config.h:8`) */
    ARROW_DOWN(1),

    /** HOTKEY_ARROW_LEFT = 2 (`hotkey_config.h:9`) */
    ARROW_LEFT(2),

    /** HOTKEY_ARROW_RIGHT = 3 (`hotkey_config.h:10`) */
    ARROW_RIGHT(3),

    /** HOTKEY_TOGGLE_PAUSE = 4 (`hotkey_config.h:11`) */
    TOGGLE_PAUSE(4),

    /** HOTKEY_TOGGLE_OVERLAY = 5 (`hotkey_config.h:12`) */
    TOGGLE_OVERLAY(5),

    /** HOTKEY_CYCLE_LEGION = 6 (`hotkey_config.h:13`) */
    CYCLE_LEGION(6),

    /** HOTKEY_INCREASE_GAME_SPEED = 7 (`hotkey_config.h:14`) */
    INCREASE_GAME_SPEED(7),

    /** HOTKEY_DECREASE_GAME_SPEED = 8 (`hotkey_config.h:15`) */
    DECREASE_GAME_SPEED(8),

    /** HOTKEY_ROTATE_MAP_LEFT = 9 (`hotkey_config.h:16`) */
    ROTATE_MAP_LEFT(9),

    /** HOTKEY_ROTATE_MAP_RIGHT = 10 (`hotkey_config.h:17`) */
    ROTATE_MAP_RIGHT(10),

    /** HOTKEY_BUILD_CLEAR_LAND = 11 (`hotkey_config.h:18`) */
    BUILD_CLEAR_LAND(11),

    /** HOTKEY_BUILD_VACANT_HOUSE = 12 (`hotkey_config.h:19`) */
    BUILD_VACANT_HOUSE(12),

    /** HOTKEY_BUILD_ROAD = 13 (`hotkey_config.h:20`) */
    BUILD_ROAD(13),

    /** HOTKEY_BUILD_PLAZA = 14 (`hotkey_config.h:21`) */
    BUILD_PLAZA(14),

    /** HOTKEY_BUILD_GARDENS = 15 (`hotkey_config.h:22`) */
    BUILD_GARDENS(15),

    /** HOTKEY_BUILD_PREFECTURE = 16 (`hotkey_config.h:23`) */
    BUILD_PREFECTURE(16),

    /** HOTKEY_BUILD_ENGINEERS_POST = 17 (`hotkey_config.h:24`) */
    BUILD_ENGINEERS_POST(17),

    /** HOTKEY_BUILD_DOCTOR = 18 (`hotkey_config.h:25`) */
    BUILD_DOCTOR(18),

    /** HOTKEY_BUILD_GRANARY = 19 (`hotkey_config.h:26`) */
    BUILD_GRANARY(19),

    /** HOTKEY_BUILD_WAREHOUSE = 20 (`hotkey_config.h:27`) */
    BUILD_WAREHOUSE(20),

    /** HOTKEY_BUILD_MARKET = 21 (`hotkey_config.h:28`) */
    BUILD_MARKET(21),

    /** HOTKEY_BUILD_WALL = 22 (`hotkey_config.h:29`) */
    BUILD_WALL(22),

    /** HOTKEY_BUILD_GATEHOUSE = 23 (`hotkey_config.h:30`) */
    BUILD_GATEHOUSE(23),

    /** HOTKEY_BUILD_RESERVOIR = 24 (`hotkey_config.h:31`) */
    BUILD_RESERVOIR(24),

    /** HOTKEY_BUILD_AQUEDUCT = 25 (`hotkey_config.h:32`) */
    BUILD_AQUEDUCT(25),

    /** HOTKEY_BUILD_FOUNTAIN = 26 (`hotkey_config.h:33`) */
    BUILD_FOUNTAIN(26),

    /** HOTKEY_SHOW_ADVISOR_LABOR = 27 (`hotkey_config.h:34`) */
    SHOW_ADVISOR_LABOR(27),

    /** HOTKEY_SHOW_ADVISOR_MILITARY = 28 (`hotkey_config.h:35`) */
    SHOW_ADVISOR_MILITARY(28),

    /** HOTKEY_SHOW_ADVISOR_IMPERIAL = 29 (`hotkey_config.h:36`) */
    SHOW_ADVISOR_IMPERIAL(29),

    /** HOTKEY_SHOW_ADVISOR_RATINGS = 30 (`hotkey_config.h:37`) */
    SHOW_ADVISOR_RATINGS(30),

    /** HOTKEY_SHOW_ADVISOR_TRADE = 31 (`hotkey_config.h:38`) */
    SHOW_ADVISOR_TRADE(31),

    /** HOTKEY_SHOW_ADVISOR_POPULATION = 32 (`hotkey_config.h:39`) */
    SHOW_ADVISOR_POPULATION(32),

    /** HOTKEY_SHOW_ADVISOR_HEALTH = 33 (`hotkey_config.h:40`) */
    SHOW_ADVISOR_HEALTH(33),

    /** HOTKEY_SHOW_ADVISOR_EDUCATION = 34 (`hotkey_config.h:41`) */
    SHOW_ADVISOR_EDUCATION(34),

    /** HOTKEY_SHOW_ADVISOR_ENTERTAINMENT = 35 (`hotkey_config.h:42`) */
    SHOW_ADVISOR_ENTERTAINMENT(35),

    /** HOTKEY_SHOW_ADVISOR_RELIGION = 36 (`hotkey_config.h:43`) */
    SHOW_ADVISOR_RELIGION(36),

    /** HOTKEY_SHOW_ADVISOR_FINANCIAL = 37 (`hotkey_config.h:44`) */
    SHOW_ADVISOR_FINANCIAL(37),

    /** HOTKEY_SHOW_ADVISOR_CHIEF = 38 (`hotkey_config.h:45`) */
    SHOW_ADVISOR_CHIEF(38),

    /** HOTKEY_SHOW_OVERLAY_WATER = 39 (`hotkey_config.h:46`) */
    SHOW_OVERLAY_WATER(39),

    /** HOTKEY_SHOW_OVERLAY_FIRE = 40 (`hotkey_config.h:47`) */
    SHOW_OVERLAY_FIRE(40),

    /** HOTKEY_SHOW_OVERLAY_DAMAGE = 41 (`hotkey_config.h:48`) */
    SHOW_OVERLAY_DAMAGE(41),

    /** HOTKEY_SHOW_OVERLAY_CRIME = 42 (`hotkey_config.h:49`) */
    SHOW_OVERLAY_CRIME(42),

    /** HOTKEY_SHOW_OVERLAY_PROBLEMS = 43 (`hotkey_config.h:50`) */
    SHOW_OVERLAY_PROBLEMS(43),

    /** HOTKEY_EDITOR_TOGGLE_BATTLE_INFO = 44 (`hotkey_config.h:51`) */
    EDITOR_TOGGLE_BATTLE_INFO(44),

    /** HOTKEY_LOAD_FILE = 45 (`hotkey_config.h:52`) */
    LOAD_FILE(45),

    /** HOTKEY_SAVE_FILE = 46 (`hotkey_config.h:53`) */
    SAVE_FILE(46),

    /** HOTKEY_GO_TO_BOOKMARK_1 = 47 (`hotkey_config.h:54`) */
    GO_TO_BOOKMARK_1(47),

    /** HOTKEY_GO_TO_BOOKMARK_2 = 48 (`hotkey_config.h:55`) */
    GO_TO_BOOKMARK_2(48),

    /** HOTKEY_GO_TO_BOOKMARK_3 = 49 (`hotkey_config.h:56`) */
    GO_TO_BOOKMARK_3(49),

    /** HOTKEY_GO_TO_BOOKMARK_4 = 50 (`hotkey_config.h:57`) */
    GO_TO_BOOKMARK_4(50),

    /** HOTKEY_SET_BOOKMARK_1 = 51 (`hotkey_config.h:58`) */
    SET_BOOKMARK_1(51),

    /** HOTKEY_SET_BOOKMARK_2 = 52 (`hotkey_config.h:59`) */
    SET_BOOKMARK_2(52),

    /** HOTKEY_SET_BOOKMARK_3 = 53 (`hotkey_config.h:60`) */
    SET_BOOKMARK_3(53),

    /** HOTKEY_SET_BOOKMARK_4 = 54 (`hotkey_config.h:61`) */
    SET_BOOKMARK_4(54),

    /** HOTKEY_CENTER_WINDOW = 55 (`hotkey_config.h:62`) */
    CENTER_WINDOW(55),

    /** HOTKEY_TOGGLE_FULLSCREEN = 56 (`hotkey_config.h:63`) */
    TOGGLE_FULLSCREEN(56),

    /** HOTKEY_RESIZE_TO_640 = 57 (`hotkey_config.h:64`) */
    RESIZE_TO_640(57),

    /** HOTKEY_RESIZE_TO_800 = 58 (`hotkey_config.h:65`) */
    RESIZE_TO_800(58),

    /** HOTKEY_RESIZE_TO_1024 = 59 (`hotkey_config.h:66`) */
    RESIZE_TO_1024(59),

    /** HOTKEY_SAVE_SCREENSHOT = 60 (`hotkey_config.h:67`) */
    SAVE_SCREENSHOT(60),

    /** HOTKEY_SAVE_CITY_SCREENSHOT = 61 (`hotkey_config.h:68`) */
    SAVE_CITY_SCREENSHOT(61),

    /** HOTKEY_BUILD_CLONE = 62 (`hotkey_config.h:69`) */
    BUILD_CLONE(62),

    /** HOTKEY_MAX_ITEMS = 63 (`hotkey_config.h:70`) — граница диапазона (счётчик членов) */
    MAX_ITEMS(63);

    companion object {
        /**
         * Находит действие по числовому значению.
         *
         * @param value Числовое значение действия
         * @return Действие или `null`, если не найдено
         */
        fun fromValue(value: Int): HotkeyAction? = entries.firstOrNull { it.value == value }
    }
}

/**
 * Маппинг горячей клавиши (`hotkey_mapping`, `hotkey_config.h:73–77`):
 * клавиша + модификаторы + действие.
 *
 * Значения по умолчанию — результат C-`memset(data, 0, ...)`: [KeyType.NONE]
 * / [KeyModifierType.NONE] / [HotkeyAction.ARROW_UP] (значение 0). C
 * проверяет «пустоту» маппинга по истинности `mapping->key`
 * (`KEY_TYPE_NONE` = 0) — в Kotlin: `key == KeyType.NONE`.
 *
 * `copy()` для маппинга, лежащего в массиве состояния, — ловушка: копия
 * отвязывается от массива; [HotkeyConfigData] присваивает `mapping.copy()`
 * только при добавлении ([hotkeyConfigAddMapping]).
 *
 * @property key Клавиша
 * @property modifiers Модификаторы
 * @property action Действие
 */
data class HotkeyMapping(
    var key: KeyType = KeyType.NONE,
    var modifiers: KeyModifierType = KeyModifierType.NONE,
    var action: HotkeyAction = HotkeyAction.ARROW_UP,
)

/**
 * Статическое состояние модуля — `static struct { ... } data`
 * (`hotkey_config.c:83–87`).
 *
 * C-`static` недоступен из других translation unit → `private`: к состоянию
 * ведёт только API модуля.
 */
private object HotkeyConfigData {
    /**
     * Дефолтные маппинги — `default_mappings[HOTKEY_MAX_ITEMS][2]`
     * (`hotkey_config.c:84`): 63 × 2 слота на действие (второй слот —
     * альтернативная клавиша, например Ctrl+F1 и Alt+F1). Инициализация —
     * пустыми [HotkeyMapping] (C-`memset` 0); [initDefaults] обнуляет через
     * пересоздание массива.
     */
    var defaultMappings: Array<Array<HotkeyMapping>> =
        Array(HotkeyAction.MAX_ITEMS.value) { Array(2) { HotkeyMapping() } }

    /**
     * Загруженные маппинги — `mappings[MAX_MAPPINGS]`
     * (`hotkey_config.c:85`): вместимость [MAX_MAPPINGS] = 126.
     */
    val mappings: Array<HotkeyMapping> = Array(MAX_MAPPINGS) { HotkeyMapping() }

    /**
     * Число валидных маппингов в [mappings] — `num_mappings`
     * (`hotkey_config.c:86`).
     */
    var numMappings: Int = 0
}

/**
 * Записывает маппинг в первый свободный слот дефолтных маппингов
 * (`set_mapping`, `hotkey_config.c:89–101`).
 *
 * Слот свободен, если `key == KeyType.NONE`; оба слота действия заняты —
 * возврат без записи (C: `if (mapping->key) return`).
 *
 * @param key Клавиша
 * @param modifiers Модификаторы
 * @param action Действие
 */
private fun setMapping(key: KeyType, modifiers: KeyModifierType, action: HotkeyAction) {
    var mapping = HotkeyConfigData.defaultMappings[action.value][0]
    if (mapping.key != KeyType.NONE) {
        mapping = HotkeyConfigData.defaultMappings[action.value][1]
    }
    if (mapping.key != KeyType.NONE) {
        return
    }
    mapping.key = key
    mapping.modifiers = modifiers
    mapping.action = action
}

/**
 * Дефолтный маппинг с клавишей из текущей раскладки клавиатуры
 * (`set_layout_mapping`, `hotkey_config.c:103–112`).
 *
 * Символ ищется через [systemKeyboardKeyForSymbol]; результат
 * [KeyType.NONE] (символа нет на раскладке) → [logInfo] «No key found on
 * layout for» и [defaultKey].
 *
 * @param name Имя символа (например, «P», «[», «-»)
 * @param defaultKey Клавиша по умолчанию (используется, если нет на раскладке)
 * @param modifiers Модификаторы
 * @param action Действие
 */
private fun setLayoutMapping(
    name: String,
    defaultKey: KeyType,
    modifiers: KeyModifierType,
    action: HotkeyAction,
) {
    var key = systemKeyboardKeyForSymbol(name)
    if (key == KeyType.NONE) {
        logInfo("No key found on layout for", name, 0)
        key = defaultKey
    }
    setMapping(key, modifiers, action)
}

/**
 * Инициализирует дефолтные маппинги (`init_defaults`,
 * `hotkey_config.c:114–181`).
 *
 * Обнуляет [HotkeyConfigData.defaultMappings] (C-`memset` → пересоздание
 * массива пустыми [HotkeyMapping]) и выставляет все пары в порядке C.
 * Действия с двумя маппингами получают слот 0 и слот 1:
 * `DECREASE_GAME_SPEED` («[» и PageDown), `INCREASE_GAME_SPEED` («]» и
 * PageUp), `SET_BOOKMARK_1..4` (Ctrl+F1..F4 и Alt+F1..F4),
 * `TOGGLE_FULLSCREEN` (F6 и Alt+Enter), `SAVE_SCREENSHOT` (F12 и Alt+F12).
 */
private fun initDefaults() {
    HotkeyConfigData.defaultMappings =
        Array(HotkeyAction.MAX_ITEMS.value) { Array(2) { HotkeyMapping() } }
    setMapping(KeyType.UP, KeyModifierType.NONE, HotkeyAction.ARROW_UP)
    setMapping(KeyType.DOWN, KeyModifierType.NONE, HotkeyAction.ARROW_DOWN)
    setMapping(KeyType.LEFT, KeyModifierType.NONE, HotkeyAction.ARROW_LEFT)
    setMapping(KeyType.RIGHT, KeyModifierType.NONE, HotkeyAction.ARROW_RIGHT)
    setLayoutMapping("P", KeyType.P, KeyModifierType.NONE, HotkeyAction.TOGGLE_PAUSE)
    setMapping(KeyType.SPACE, KeyModifierType.NONE, HotkeyAction.TOGGLE_OVERLAY)
    setLayoutMapping("L", KeyType.L, KeyModifierType.NONE, HotkeyAction.CYCLE_LEGION)
    setLayoutMapping("[", KeyType.LEFTBRACKET, KeyModifierType.NONE, HotkeyAction.DECREASE_GAME_SPEED)
    setLayoutMapping("]", KeyType.RIGHTBRACKET, KeyModifierType.NONE, HotkeyAction.INCREASE_GAME_SPEED)
    setMapping(KeyType.PAGEDOWN, KeyModifierType.NONE, HotkeyAction.DECREASE_GAME_SPEED)
    setMapping(KeyType.PAGEUP, KeyModifierType.NONE, HotkeyAction.INCREASE_GAME_SPEED)
    setMapping(KeyType.HOME, KeyModifierType.NONE, HotkeyAction.ROTATE_MAP_LEFT)
    setMapping(KeyType.END, KeyModifierType.NONE, HotkeyAction.ROTATE_MAP_RIGHT)
    setMapping(KeyType.`1`, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_LABOR)
    setMapping(KeyType.`2`, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_MILITARY)
    setMapping(KeyType.`3`, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_IMPERIAL)
    setMapping(KeyType.`4`, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_RATINGS)
    setMapping(KeyType.`5`, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_TRADE)
    setMapping(KeyType.`6`, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_POPULATION)
    setMapping(KeyType.`7`, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_HEALTH)
    setMapping(KeyType.`8`, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_EDUCATION)
    setMapping(KeyType.`9`, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_ENTERTAINMENT)
    setMapping(KeyType.`0`, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_RELIGION)
    setMapping(KeyType.KP_1, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_LABOR)
    setMapping(KeyType.KP_2, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_MILITARY)
    setMapping(KeyType.KP_3, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_IMPERIAL)
    setMapping(KeyType.KP_4, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_RATINGS)
    setMapping(KeyType.KP_5, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_TRADE)
    setMapping(KeyType.KP_6, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_POPULATION)
    setMapping(KeyType.KP_7, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_HEALTH)
    setMapping(KeyType.KP_8, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_EDUCATION)
    setMapping(KeyType.KP_9, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_ENTERTAINMENT)
    setMapping(KeyType.KP_0, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_RELIGION)
    setLayoutMapping("-", KeyType.MINUS, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_FINANCIAL)
    setLayoutMapping("=", KeyType.EQUALS, KeyModifierType.NONE, HotkeyAction.SHOW_ADVISOR_CHIEF)
    setLayoutMapping("W", KeyType.W, KeyModifierType.NONE, HotkeyAction.SHOW_OVERLAY_WATER)
    setLayoutMapping("F", KeyType.F, KeyModifierType.NONE, HotkeyAction.SHOW_OVERLAY_FIRE)
    setLayoutMapping("D", KeyType.D, KeyModifierType.NONE, HotkeyAction.SHOW_OVERLAY_DAMAGE)
    setLayoutMapping("C", KeyType.C, KeyModifierType.NONE, HotkeyAction.SHOW_OVERLAY_CRIME)
    setLayoutMapping("T", KeyType.T, KeyModifierType.NONE, HotkeyAction.SHOW_OVERLAY_PROBLEMS)
    setLayoutMapping("A", KeyType.A, KeyModifierType.CTRL, HotkeyAction.EDITOR_TOGGLE_BATTLE_INFO)
    setLayoutMapping("O", KeyType.O, KeyModifierType.CTRL, HotkeyAction.LOAD_FILE)
    setLayoutMapping("S", KeyType.S, KeyModifierType.CTRL, HotkeyAction.SAVE_FILE)
    setMapping(KeyType.F1, KeyModifierType.NONE, HotkeyAction.GO_TO_BOOKMARK_1)
    setMapping(KeyType.F2, KeyModifierType.NONE, HotkeyAction.GO_TO_BOOKMARK_2)
    setMapping(KeyType.F3, KeyModifierType.NONE, HotkeyAction.GO_TO_BOOKMARK_3)
    setMapping(KeyType.F4, KeyModifierType.NONE, HotkeyAction.GO_TO_BOOKMARK_4)
    setMapping(KeyType.F1, KeyModifierType.CTRL, HotkeyAction.SET_BOOKMARK_1)
    setMapping(KeyType.F2, KeyModifierType.CTRL, HotkeyAction.SET_BOOKMARK_2)
    setMapping(KeyType.F3, KeyModifierType.CTRL, HotkeyAction.SET_BOOKMARK_3)
    setMapping(KeyType.F4, KeyModifierType.CTRL, HotkeyAction.SET_BOOKMARK_4)
    // mac specific: Ctrl+F1 key does not work
    setMapping(KeyType.F1, KeyModifierType.ALT, HotkeyAction.SET_BOOKMARK_1)
    setMapping(KeyType.F2, KeyModifierType.ALT, HotkeyAction.SET_BOOKMARK_2)
    setMapping(KeyType.F3, KeyModifierType.ALT, HotkeyAction.SET_BOOKMARK_3)
    setMapping(KeyType.F4, KeyModifierType.ALT, HotkeyAction.SET_BOOKMARK_4)
    setMapping(KeyType.F5, KeyModifierType.NONE, HotkeyAction.CENTER_WINDOW)
    setMapping(KeyType.F6, KeyModifierType.NONE, HotkeyAction.TOGGLE_FULLSCREEN)
    setMapping(KeyType.ENTER, KeyModifierType.ALT, HotkeyAction.TOGGLE_FULLSCREEN)
    setMapping(KeyType.F7, KeyModifierType.NONE, HotkeyAction.RESIZE_TO_640)
    setMapping(KeyType.F8, KeyModifierType.NONE, HotkeyAction.RESIZE_TO_800)
    setMapping(KeyType.F9, KeyModifierType.NONE, HotkeyAction.RESIZE_TO_1024)
    setMapping(KeyType.F12, KeyModifierType.NONE, HotkeyAction.SAVE_SCREENSHOT)
    // mac specific
    setMapping(KeyType.F12, KeyModifierType.ALT, HotkeyAction.SAVE_SCREENSHOT)
    setMapping(KeyType.F12, KeyModifierType.CTRL, HotkeyAction.SAVE_CITY_SCREENSHOT)
}

/**
 * Загружает дефолтные маппинги в накопленные маппинги (`load_defaults`,
 * `hotkey_config.c:218–228`).
 *
 * Очищает накопленные маппинги ([hotkeyConfigClear]) и добавляет все
 * непустые дефолтные (`key != KeyType.NONE`) в порядке действий, слот 0
 * затем слот 1.
 */
private fun loadDefaults() {
    hotkeyConfigClear()
    for (action in 0 until HotkeyAction.MAX_ITEMS.value) {
        for (index in 0 until 2) {
            if (HotkeyConfigData.defaultMappings[action][index].key != KeyType.NONE) {
                hotkeyConfigAddMapping(HotkeyConfigData.defaultMappings[action][index])
            }
        }
    }
}

/**
 * Разбирает имя комбинации клавиш и добавляет маппинг (`add_mapping`,
 * `hotkey_config.c:230–237`).
 *
 * Расхождение (D4): C-выходные параметры `key_type *`, `key_modifier_type *`
 * функции `key_combination_from_name` → [keyCombinationFromName] возвращает
 * [KeyCombination]?; null — разбор не удался (C: `if
 * (key_combination_from_name(...))`). C-параметр `int hotkey_id` → тип
 * [HotkeyAction] (присваивается `mapping.action`).
 *
 * @param action Действие (C: `hotkey_id`)
 * @param value Имя комбинации клавиш (значение из INI)
 */
private fun addMapping(action: HotkeyAction, value: String) {
    val combo = keyCombinationFromName(value) ?: return
    hotkeyConfigAddMapping(HotkeyMapping(combo.key, combo.modifiers, action))
}

/**
 * Загружает маппинги из INI-файла (`load_file`, `hotkey_config.c:239–274`).
 *
 * Открывает [INI_FILENAME] через [fileOpen] (режим `"rt"`; null — ранний
 * выход) и читает построчно: срезка хвостовых `\n`/`\r`, поиск первого
 * `'='`, разделение на ключ и значение; ключ, совпадающий с [INI_KEYS], —
 * [addMapping] с индексом действия; неизвестные строки пропускаются.
 * Миграция переименованных ключей: «build_clear_land» →
 * [HotkeyAction.BUILD_VACANT_HOUSE] (старое имя, записанное новой версией
 * в файл), «build_vacant_house» → [HotkeyAction.BUILD_CLEAR_LAND].
 *
 * Расхождения (D5): C-`FILE *` → [fileOpen] возвращает `RandomAccessFile?`;
 * цикл `fgets` с буфером `MAX_LINE` → `readLine()` ([MAX_LINE] не
 * ограничивает длину строки); in-place разделение на `'='` (`*equals = 0`)
 * → [indexOf] + [substring] (Kotlin-`String` неизменяем); C-`continue` при
 * отсутствии `'='` → обёртка `if (equals >= 0)`.
 *
 * Последствие заглушки [fileOpen]: файл всегда «не найден» — загрузка
 * всегда завершается на дефолтах (реальная загрузка — при переносе
 * `platform/file_manager.c`).
 */
private fun loadFile() {
    hotkeyConfigClear()
    val fp = fileOpen(INI_FILENAME, "rt") ?: return
    while (true) {
        val line = fp.readLine() ?: break
        // Remove newline from string
        var size = line.length
        while (size > 0 && (line[size - 1] == '\n' || line[size - 1] == '\r')) {
            size--
        }
        val trimmedLine = line.substring(0, size)
        val equals = trimmedLine.indexOf('=')
        if (equals >= 0) {
            val key = trimmedLine.substring(0, equals)
            val value = trimmedLine.substring(equals + 1)
            for (i in 0 until HotkeyAction.MAX_ITEMS.value) {
                if (INI_KEYS[i] == key) {
                    addMapping(HotkeyAction.entries[i], value)
                    break
                }
            }
            // Migrate changed keys
            if (key == "build_clear_land") {
                addMapping(HotkeyAction.BUILD_VACANT_HOUSE, value)
            } else if (key == "build_vacant_house") {
                addMapping(HotkeyAction.BUILD_CLEAR_LAND, value)
            }
        }
    }
    fileClose(fp)
}

/**
 * Возвращает маппинг для действия по указанному индексу
 * (`hotkey_for_action`, `hotkey_config.c:183–195`).
 *
 * Обходит загруженные маппинги, считая совпадения по действию, и возвращает
 * `index`-е совпадение.
 *
 * Расхождение (D8): C возвращает `const hotkey_mapping *` (0 = не найден) →
 * [HotkeyMapping]? (null = не найден). C возвращает ссылку на элемент
 * массива; Kotlin возвращает сам объект `data class` (по ссылке, но
 * `copy()` отвязывает) — единственный C-потребитель
 * (`window/hotkey_config.c`) присваивает маппинг целиком, не мутирует поля.
 *
 * @param action Действие
 * @param index Индекс (счёт совпадений по действию)
 * @return Маппинг или null, если не найден
 */
fun hotkeyForAction(action: HotkeyAction, index: Int): HotkeyMapping? {
    var num = 0
    for (i in 0 until HotkeyConfigData.numMappings) {
        if (HotkeyConfigData.mappings[i].action == action) {
            if (num == index) {
                return HotkeyConfigData.mappings[i]
            }
            num++
        }
    }
    return null
}

/**
 * Возвращает дефолтный маппинг для действия (`hotkey_default_for_action`,
 * `hotkey_config.c:197–203`).
 *
 * Расхождение (D8): C возвращает `const hotkey_mapping *` (0 = невалидный
 * вход) → [HotkeyMapping]?; null только при невалидном входе (`index` вне
 * 0..1 или `action` вне 0..[HotkeyAction.MAX_ITEMS]-1), иначе — маппинг,
 * возможно пустой (`key == KeyType.NONE`; C возвращает указатель на ячейку
 * массива, не проверяя её заполненность).
 *
 * @param action Действие
 * @param index Индекс, 0 или 1
 * @return Маппинг (возможно пустой) или null при невалидном входе
 */
fun hotkeyDefaultForAction(action: HotkeyAction, index: Int): HotkeyMapping? {
    if (index < 0 || index >= 2 || action.value < 0 || action.value >= HotkeyAction.MAX_ITEMS.value) {
        return null
    }
    return HotkeyConfigData.defaultMappings[action.value][index]
}

/**
 * Очищает все маппинги горячих клавиш (`hotkey_config_clear`,
 * `hotkey_config.c:205–208`).
 *
 * Обнуляет только счётчик [HotkeyConfigData.numMappings] — содержимое
 * массива [HotkeyConfigData.mappings] не обнуляется (как в C).
 */
fun hotkeyConfigClear() {
    HotkeyConfigData.numMappings = 0
}

/**
 * Добавляет маппинг (`hotkey_config_add_mapping`,
 * `hotkey_config.c:210–216`).
 *
 * Добавляет копию маппинга, если есть место ([MAX_MAPPINGS]); иначе —
 * пропускает. C-присваивание `data.mappings[n] = *mapping` (копия структуры)
 * → присваивание [HotkeyMapping.copy] (data class в массиве мутируется
 * только через присваивание элемента).
 *
 * @param mapping Добавляемый маппинг
 */
fun hotkeyConfigAddMapping(mapping: HotkeyMapping) {
    if (HotkeyConfigData.numMappings < MAX_MAPPINGS) {
        HotkeyConfigData.mappings[HotkeyConfigData.numMappings] = mapping.copy()
        HotkeyConfigData.numMappings++
    }
}

/**
 * Загружает конфигурацию горячих клавиш из файла и устанавливает горячие
 * клавиши (`hotkey_config_load`, `hotkey_config.c:276–284`).
 *
 * [initDefaults] → [loadFile] → при `numMappings == 0` — [loadDefaults] →
 * [hotkeyInstallMapping].
 *
 * Последствие заглушки [fileOpen] (всегда null): [loadFile] выходит на
 * открытии → [loadDefaults] устанавливает дефолтные маппинги →
 * [hotkeyInstallMapping] (no-op) вызван с дефолтами.
 */
fun hotkeyConfigLoad() {
    initDefaults()
    loadFile()
    if (HotkeyConfigData.numMappings == 0) {
        loadDefaults()
    }
    hotkeyInstallMapping(HotkeyConfigData.mappings, HotkeyConfigData.numMappings)
}

/**
 * Сохраняет конфигурацию горячих клавиш в файл и устанавливает горячие
 * клавиши (`hotkey_config_save`, `hotkey_config.c:286–299`).
 *
 * [hotkeyInstallMapping] → открывает [INI_FILENAME] через [fileOpen]
 * (режим `"wt"`); при null — [logError] «Unable to write hotkey
 * configuration file» и выход; иначе для каждого маппинга записывает строку
 * «`${INI_KEYS[action]}=${keyCombinationName(key, modifiers)}`\n» (C
 * `fprintf(fp, "%s=%s\n", ...)` → интерполяция) → [fileClose]. Установка
 * маппингов предшествует записи файла — как в C.
 *
 * Последствие заглушки [fileOpen] (всегда null): ошибка записи
 * логируется, файл не создаётся.
 */
fun hotkeyConfigSave() {
    hotkeyInstallMapping(HotkeyConfigData.mappings, HotkeyConfigData.numMappings)
    val fp = fileOpen(INI_FILENAME, "wt")
    if (fp == null) {
        logError("Unable to write hotkey configuration file", INI_FILENAME, 0)
        return
    }
    for (i in 0 until HotkeyConfigData.numMappings) {
        val mapping = HotkeyConfigData.mappings[i]
        val keyName = keyCombinationName(mapping.key, mapping.modifiers)
        fp.write("${INI_KEYS[mapping.action.value]}=$keyName\n".toByteArray())
    }
    fileClose(fp)
}