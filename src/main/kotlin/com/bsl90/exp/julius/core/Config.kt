package com.bsl90.exp.julius.core

/**
 * Конфигурация — модуль `core/config.c` (+ `core/config.h`).
 *
 * Хранилище игровых настроек (`julius.ini`): integer-ключи (геймплей-фиксы,
 * масштабы экрана, UI-флаги — enum `config_key`, 17 записей) и строковые
 * ключи (enum `config_string_key` — каталог языка). Загрузка/сохранение —
 * построчный разбор INI-файла вида `ключ=значение`.
 *
 * C-потребители (20 файлов, справочно): `input/scroll.c`,
 * `city/population.c`, `city/sentiment.c`, `platform/julius.c`,
 * `platform/switch/switch.c`, `window/config.c`, `window/city.c`,
 * `window/logo.c`, `window/hotkey_config.c`, `building/construction.c`,
 * `building/construction_clear.c`, `building/menu.c`, `core/dir.c`,
 * `core/hotkey_config.c`, `game/game.c`, `widget/` (5 файлов).
 *
 * Форма API — `const val`-ключи + `configGet(key: Int)`, не `enum class`:
 * 5 Kotlin-файлов-потребителей импортируют константы и зовут функцию как
 * есть (D1; прецедент `porting-060`/`porting-061` — сигнатуры существующих
 * членов сохраняются, потребители не правятся).
 *
 * Зависимости: `core/Log.kt` (`logInfo`/`logError`) и `core/FileObj.kt`
 * (`fileOpen`/`fileClose` — делегируют `platformFileManagerOpenFile`/
 * `platformFileManagerCloseFile` — заглушкам до переноса
 * `platform/file_manager.c`: загрузка всегда даёт дефолты, сохранение
 * всегда логирует ошибку).
 */

/**
 * Максимальная длина строкового значения настройки (`CONFIG_STRING_VALUE_MAX`)
 * — `#define` из `core/config.h:4`: размер C-буфера `char[64]` с учётом
 * NUL-терминатора; полезная длина — 63 символа.
 */
const val CONFIG_STRING_VALUE_MAX = 64

/**
 * Ключ настройки «фикс бага иммиграции»
 * (`CONFIG_GP_FIX_IMMIGRATION_BUG`) — позиция в enum `config_key`
 * (`original/src/core/config.h:7`): 1-й элемент, значение 0.
 */
const val CONFIG_GP_FIX_IMMIGRATION_BUG = 0

/**
 * Ключ настройки «фикс призраков 100 лет»
 * (`CONFIG_GP_FIX_100_YEAR_GHOSTS`) — позиция в enum `config_key`
 * (`original/src/core/config.h:8`): 2-й элемент, значение 1
 * (`CONFIG_GP_FIX_IMMIGRATION_BUG = 0`).
 */
const val CONFIG_GP_FIX_100_YEAR_GHOSTS = 1

/**
 * Ключ настройки «масштаб отображения»
 * (`CONFIG_SCREEN_DISPLAY_SCALE`) — позиция в enum `config_key`
 * (`original/src/core/config.h:9`): 3-й элемент, значение 2; дефолт 100
 * (`config.c:42`).
 */
const val CONFIG_SCREEN_DISPLAY_SCALE = 2

/**
 * Ключ настройки «масштаб курсора»
 * (`CONFIG_SCREEN_CURSOR_SCALE`) — позиция в enum `config_key`
 * (`original/src/core/config.h:10`): 4-й элемент, значение 3; дефолт 100
 * (`config.c:43`).
 */
const val CONFIG_SCREEN_CURSOR_SCALE = 3

/**
 * Ключ настройки «информация в боковой панели»
 * (`CONFIG_UI_SIDEBAR_INFO`) — позиция в enum `config_key`
 * (`original/src/core/config.h:11`): 5-й элемент, значение 4.
 */
const val CONFIG_UI_SIDEBAR_INFO = 4

/**
 * Ключ настройки «показывать интро-видео»
 * (`CONFIG_UI_SHOW_INTRO_VIDEO`) — позиция в enum `config_key`
 * (`original/src/core/config.h:12`): 6-й элемент, значение 5.
 */
const val CONFIG_UI_SHOW_INTRO_VIDEO = 5

/**
 * Ключ настройки «плавная прокрутка»
 * (`CONFIG_UI_SMOOTH_SCROLLING`) — позиция в enum `config_key`
 * (`original/src/core/config.h:13`): 7-й элемент, значение 6.
 */
const val CONFIG_UI_SMOOTH_SCROLLING = 6

/**
 * Ключ настройки «отключить прокрутку мышью у края экрана»
 * (`CONFIG_UI_DISABLE_MOUSE_EDGE_SCROLLING`) — позиция в enum `config_key`
 * (`original/src/core/config.h:14`): 8-й элемент, значение 7.
 */
const val CONFIG_UI_DISABLE_MOUSE_EDGE_SCROLLING = 7

/**
 * Ключ настройки «отключить перетаскивание карты правой кнопкой»
 * (`CONFIG_UI_DISABLE_RIGHT_CLICK_MAP_DRAG`) — позиция в enum `config_key`
 * (`original/src/core/config.h:15`): 9-й элемент, значение 8.
 */
const val CONFIG_UI_DISABLE_RIGHT_CLICK_MAP_DRAG = 8

/**
 * Ключ настройки «инвертировать перетаскивание карты правой кнопкой»
 * (`CONFIG_UI_INVERSE_RIGHT_CLICK_MAP_DRAG`) — позиция в enum `config_key`
 * (`original/src/core/config.h:16`): 10-й элемент, значение 9.
 */
const val CONFIG_UI_INVERSE_RIGHT_CLICK_MAP_DRAG = 9

/**
 * Ключ настройки «визуальная обратная связь при удалении»
 * (`CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE`) — позиция в enum `config_key`
 * (`original/src/core/config.h:17`): 11-й элемент, значение 10.
 */
const val CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE = 10

/**
 * Ключ настройки «разрешить циклические храмы»
 * (`CONFIG_UI_ALLOW_CYCLING_TEMPLES`) — позиция в enum `config_key`
 * (`original/src/core/config.h:18`): 12-й элемент, значение 11.
 */
const val CONFIG_UI_ALLOW_CYCLING_TEMPLES = 11

/**
 * Ключ настройки «показывать радиус водных построек»
 * (`CONFIG_UI_SHOW_WATER_STRUCTURE_RANGE`) — позиция в enum `config_key`
 * (`original/src/core/config.h:19`): 13-й элемент, значение 12.
 */
const val CONFIG_UI_SHOW_WATER_STRUCTURE_RANGE = 12

/**
 * Ключ настройки «показывать размер строительства»
 * (`CONFIG_UI_SHOW_CONSTRUCTION_SIZE`) — позиция в enum `config_key`
 * (`original/src/core/config.h:6–25`): 14-й элемент, значение 13.
 */
const val CONFIG_UI_SHOW_CONSTRUCTION_SIZE = 13

/**
 * Ключ настройки «подсвечивать легионы»
 * (`CONFIG_UI_HIGHLIGHT_LEGIONS`) — позиция в enum `config_key`
 * (`original/src/core/config.h:20`): 15-й элемент, значение 14.
 */
const val CONFIG_UI_HIGHLIGHT_LEGIONS = 14

/**
 * Ключ настройки «показывать военную боковую панель»
 * (`CONFIG_UI_SHOW_MILITARY_SIDEBAR`) — позиция в enum `config_key`
 * (`original/src/core/config.h:21`): 16-й элемент, значение 15.
 */
const val CONFIG_UI_SHOW_MILITARY_SIDEBAR = 15

/**
 * Ключ настройки «показывать speedrun-информацию»
 * (`CONFIG_UI_SHOW_SPEEDRUN_INFO`) — позиция в enum `config_key`
 * (`original/src/core/config.h:22`): 17-й элемент, значение 16.
 */
const val CONFIG_UI_SHOW_SPEEDRUN_INFO = 16

/**
 * Число integer-ключей (`CONFIG_MAX_ENTRIES`) — последний член enum
 * `config_key` (`original/src/core/config.h:24`): граница массивов
 * [ConfigState.values] и [ConfigState.defaultValues].
 */
const val CONFIG_MAX_ENTRIES = 17

/**
 * Ключ строковой настройки «каталог языка»
 * (`CONFIG_STRING_UI_LANGUAGE_DIR`) — позиция в enum `config_string_key`
 * (`original/src/core/config.h:28`): 1-й элемент, значение 0; INI-имя
 * `ui_language_dir` (`config.c:35`).
 */
const val CONFIG_STRING_UI_LANGUAGE_DIR = 0

/**
 * Число строковых ключей (`CONFIG_STRING_MAX_ENTRIES`) — последний член enum
 * `config_string_key` (`original/src/core/config.h:29`): граница массивов
 * [ConfigState.stringValues] и [ConfigState.defaultStringValues].
 */
const val CONFIG_STRING_MAX_ENTRIES = 1

/**
 * Static-состояние модуля — C-статические переменные `config.c:11–45`
 * (`INI_FILENAME`, `ini_keys`, `ini_string_keys`, `values`,
 * `string_values`, `default_values`, `default_string_values`).
 *
 * Порядок [iniKeys]/[iniStringKeys] значим: парсинг ([configLoad]) и
 * сохранение ([configSave]) идут по индексу, и индекс — позиция ключа в
 * C-enum (комментарий C: «Keep this in the same order as the config_keys
 * in config.h», `config.c:13`).
 *
 * [defaultValues] — C designated initializers (`config.c:41–44`): 100 для
 * `CONFIG_SCREEN_DISPLAY_SCALE` и `CONFIG_SCREEN_CURSOR_SCALE`, остальные —
 * 0 (нулевая инициализация C-статики). [defaultStringValues] — C-статика
 * `const char[...][...]` без инициализатора (`config.c:45`): все пустые
 * строки.
 */
private object ConfigState {

    /** Имя INI-файла (`INI_FILENAME`, `config.c:11`). */
    val iniFilename = "julius.ini"

    /**
     * INI-имена integer-ключей в порядке enum `config_key`
     * (`ini_keys`, `config.c:14–32`).
     */
    val iniKeys = listOf(
        "gameplay_fix_immigration",
        "gameplay_fix_100y_ghosts",
        "screen_display_scale",
        "screen_cursor_scale",
        "ui_sidebar_info",
        "ui_show_intro_video",
        "ui_smooth_scrolling",
        "ui_disable_mouse_edge_scrolling",
        "ui_disable_map_drag",
        "ui_inverse_map_drag",
        "ui_visual_feedback_on_delete",
        "ui_allow_cycling_temples",
        "ui_show_water_structure_range",
        "ui_show_construction_size",
        "ui_highlight_legions",
        "ui_show_military_sidebar",
        "ui_show_speedrun_info",
    )

    /**
     * INI-имена строковых ключей в порядке enum `config_string_key`
     * (`ini_string_keys`, `config.c:34–36`).
     */
    val iniStringKeys = listOf(
        "ui_language_dir",
    )

    /**
     * Активные integer-значения (`values`, `config.c:38`): C-статика без
     * инициализатора — нули до первого [configSet]/[configLoad].
     */
    val values = IntArray(CONFIG_MAX_ENTRIES)

    /**
     * Активные строковые значения (`string_values`, `config.c:39`): C-буферы
     * `char[CONFIG_STRING_MAX_ENTRIES][CONFIG_STRING_VALUE_MAX]` — пустые
     * строки (нулевая инициализация C-статики).
     */
    val stringValues = Array(CONFIG_STRING_MAX_ENTRIES) { "" }

    /**
     * Дефолты integer-значений (`default_values`, `config.c:41–44`).
     */
    val defaultValues = IntArray(CONFIG_MAX_ENTRIES) {
        if (it == CONFIG_SCREEN_DISPLAY_SCALE || it == CONFIG_SCREEN_CURSOR_SCALE) 100 else 0
    }

    /**
     * Дефолты строковых значений (`default_string_values`, `config.c:45`):
     * C-статика без инициализатора — все пустые строки.
     */
    val defaultStringValues = Array(CONFIG_STRING_MAX_ENTRIES) { "" }
}

/**
 * Копирует дефолты в активное хранилище (`set_defaults`, `config.c:81–88`) —
 * private: static-хелпер модуля, вызывается только из [configLoad].
 *
 * C-quirk (`config.c:86–87`): `strncpy` копирует `CONFIG_STRING_VALUE_MAX`
 * (64) байт вместо `CONFIG_STRING_VALUE_MAX - 1` (63) — безвредно, дефолты
 * пустые; переносится как присваивание дефолта.
 */
private fun setDefaults() {
    for (i in 0 until CONFIG_MAX_ENTRIES) {
        ConfigState.values[i] = ConfigState.defaultValues[i]
    }
    ConfigState.stringValues[CONFIG_STRING_UI_LANGUAGE_DIR] =
        ConfigState.defaultStringValues[CONFIG_STRING_UI_LANGUAGE_DIR]
}

/**
 * Возвращает целочисленное значение настройки (`config_get`, `config.c:47–50`).
 *
 * Сигнатура `configGet(key: Int): Int` сохранена с заглушки — 5
 * Kotlin-файлов-потребителей зовут её как есть (D1).
 *
 * @param key Ключ настройки (например, [CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE])
 * @return Значение настройки
 */
fun configGet(key: Int): Int = ConfigState.values[key]

/**
 * Записывает целочисленное значение настройки (`config_set`, `config.c:52–55`).
 *
 * @param key Ключ настройки
 * @param value Значение
 */
fun configSet(key: Int, value: Int) {
    ConfigState.values[key] = value
}

/**
 * Возвращает строковое значение настройки (`config_get_string`,
 * `config.c:57–60`).
 *
 * Контракт `config.h:49`: результат всегда не-null, возможно пустая строка
 * (C-буферы `string_values` заполнены нулями).
 *
 * @param key Строковый ключ настройки (например,
 *   [CONFIG_STRING_UI_LANGUAGE_DIR])
 * @return Значение настройки (всегда не-null)
 */
fun configGetString(key: Int): String = ConfigState.stringValues[key]

/**
 * Записывает строковое значение настройки (`config_set_string`,
 * `config.c:62–69`).
 *
 * Расхождения с C (D2, D5): обрезка — `take(CONFIG_STRING_VALUE_MAX - 1)` =
 * 63 **символа**, а не байта (C-буфер — 64 байта с NUL); в кодировках с
 * multi-byte символами длина может отличаться (единственное строковое
 * значение — путь к каталогу языка, ASCII).
 *
 * @param key Строковый ключ настройки
 * @param value Значение; null — пустая строка (C-ветка `!value`,
 *   `config.c:64–65`)
 */
fun configSetString(key: Int, value: String?) {
    if (value == null) {
        ConfigState.stringValues[key] = ""
    } else {
        ConfigState.stringValues[key] = value.take(CONFIG_STRING_VALUE_MAX - 1)
    }
}

/**
 * Возвращает дефолт integer-настройки (`config_get_default_value`,
 * `config.c:71–74`).
 *
 * @param key Ключ настройки
 * @return Дефолтное значение (100 для масштабов экрана, иначе 0)
 */
fun configGetDefaultValue(key: Int): Int = ConfigState.defaultValues[key]

/**
 * Возвращает дефолт строковой настройки
 * (`config_get_default_string_value`, `config.c:76–79`).
 *
 * Контракт `config.h:72`: результат всегда не-null, возможно пустая строка.
 *
 * @param key Строковый ключ настройки
 * @return Дефолтное значение (все дефолты — пустые строки, `config.c:45`)
 */
fun configGetDefaultStringValue(key: Int): String = ConfigState.defaultStringValues[key]

/**
 * Загружает конфигурацию из файла (`config_load`, `config.c:90–128`).
 *
 * Сначала применяет дефолты ([setDefaults]), затем открывает
 * [ConfigState.iniFilename] через [fileOpen] и читает построчно: строка без
 * `=` пропускается; ключ, совпадающий с [ConfigState.iniKeys], —
 * integer-значение с логом `logInfo`; ключ, совпадающий с
 * [ConfigState.iniStringKeys], — строковое значение с обрезкой до 63
 * символов и двумя записями в журнал. Если файл не открылся — ранний
 * возврат, остаются дефолты.
 *
 * Расхождения с C (D5): `readLine()` вместо `fgets` с буфером `MAX_LINE =
 * 100` — C обрезает строку длиннее 99 символов, Kotlin читает целиком
 * (практически: строки INI короче); `toIntOrNull() ?: 0` вместо `atoi` —
 * C-`atoi` от «150abc» вернул бы 150, Kotlin — 0 (реальные значения INI —
 * целые числа).
 *
 * Последствие заглушки [fileOpen] (делегирование
 * `platformFileManagerOpenFile` — заглушка до переноса
 * `platform/file_manager.c`): файл всегда «не найден» — загрузка всегда
 * завершается на дефолтах.
 */
fun configLoad() {
    setDefaults()
    val fp = fileOpen(ConfigState.iniFilename, "rt") ?: return
    while (true) {
        val line = fp.readLine() ?: break
        val equals = line.indexOf('=')
        if (equals >= 0) {
            val key = line.substring(0, equals)
            val value = line.substring(equals + 1)
            for (i in 0 until CONFIG_MAX_ENTRIES) {
                if (ConfigState.iniKeys[i] == key) {
                    val intValue = value.toIntOrNull() ?: 0
                    logInfo("Config key", ConfigState.iniKeys[i], intValue)
                    ConfigState.values[i] = intValue
                    break
                }
            }
            for (i in 0 until CONFIG_STRING_MAX_ENTRIES) {
                if (ConfigState.iniStringKeys[i] == key) {
                    logInfo("Config key", ConfigState.iniStringKeys[i], 0)
                    logInfo("Config value", value, 0)
                    ConfigState.stringValues[i] = value.take(CONFIG_STRING_VALUE_MAX - 1)
                    break
                }
            }
        }
    }
    fileClose(fp)
}

/**
 * Сохраняет конфигурацию в файл (`config_save`, `config.c:130–144`).
 *
 * Открывает [ConfigState.iniFilename] через [fileOpen] в режиме записи и
 * записывает все integer-ключи, затем все строковые — по строке на ключ,
 * формат `ключ=значение\n` (C `fprintf` → интерполяция, `type-mapping.md`),
 * затем закрывает файл. Если файл не открылся — `logError` и ранний
 * возврат.
 *
 * Последствие заглушки [fileOpen] (делегирование
 * `platformFileManagerOpenFile` — заглушка до переноса
 * `platform/file_manager.c`): сохранение всегда логирует ошибку «Unable to
 * write configuration file».
 */
fun configSave() {
    val fp = fileOpen(ConfigState.iniFilename, "wt")
    if (fp == null) {
        logError("Unable to write configuration file", ConfigState.iniFilename, 0)
        return
    }
    for (i in 0 until CONFIG_MAX_ENTRIES) {
        fp.write("${ConfigState.iniKeys[i]}=${ConfigState.values[i]}\n".toByteArray())
    }
    for (i in 0 until CONFIG_STRING_MAX_ENTRIES) {
        fp.write("${ConfigState.iniStringKeys[i]}=${ConfigState.stringValues[i]}\n".toByteArray())
    }
    fileClose(fp)
}