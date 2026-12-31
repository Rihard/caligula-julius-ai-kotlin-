package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.core.langGetString
import com.bsl90.exp.julius.core.stringCopy
import com.bsl90.exp.julius.core.timeGetMillis
import com.bsl90.exp.julius.game.settingWarnings

/**
 * Предупреждения города — порт `city/warning.c` (+ `city/warning.h`).
 *
 * Пул из 5 слотов предупреждений ([MAX_WARNINGS]): показ текста по типу
 * (C-enum `warning_type` — разреженный, 53 значения с пропусками: 1–4, 11,
 * 13–23, 25–47, 49–52, 55, 56, 58–65; перенесён как `const val`, не
 * `enum class`) или произвольного текста, проверка наличия, чтение текста
 * по индексу слота и очистка (все / устаревшие по таймауту [TIMEOUT_MS]).
 *
 * C-потребители (`city_warning_*`, `city_has_warnings`): 5 файлов пакета
 * `building` (порт — `building/Building.kt`, `building/Maintenance.kt`,
 * `building/Construction*.kt`), `editor/tool.c`, `figure/formation_legion.c`,
 * `game/orientation.c`, `game/state.c`, `graphics/screen.c`,
 * `graphics/screenshot.c`, `graphics/warning.c`, `widget/city.c`,
 * `window/advisors.c`, `window/city.c`, `window/empire.c` — не перенесены.
 */

/** Максимальное число слотов предупреждений (`MAX_WARNINGS`, `warning.c:9`). */
const val MAX_WARNINGS = 5

/** Максимальная длина текста предупреждения в байтах (`MAX_TEXT`, `warning.c:10`). */
const val MAX_TEXT = 100

/** Таймаут устаревания предупреждения в миллисекундах (`TIMEOUT_MS`, `warning.c:11`). */
const val TIMEOUT_MS = 15000

/**
 * Тип предупреждения «ориентация» (`WARNING_ORIENTATION = 1`
 * из `city/warning.h:7`).
 */
const val WARNING_ORIENTATION = 1

/**
 * Тип предупреждения «нужно расчистить землю» (`WARNING_CLEAR_LAND_NEEDED = 2`
 * из `city/warning.h`).
 */
const val WARNING_CLEAR_LAND_NEEDED = 2

/**
 * Тип предупреждения «кончились деньги» (`WARNING_OUT_OF_MONEY = 3`
 * из `city/warning.h:9`).
 */
const val WARNING_OUT_OF_MONEY = 3

/**
 * Тип предупреждения «одна постройка этого типа» (`WARNING_ONE_BUILDING_OF_TYPE = 4`
 * из `city/warning.h`).
 */
const val WARNING_ONE_BUILDING_OF_TYPE = 4

/**
 * Тип предупреждения «нужен доступ к дороге» (`WARNING_ROAD_ACCESS_NEEDED = 11`
 * из `city/warning.h:11`).
 */
const val WARNING_ROAD_ACCESS_NEEDED = 11

/**
 * Тип предупреждения «недоступно» (`WARNING_NOT_AVAILABLE = 13`
 * из `city/warning.h:12`).
 */
const val WARNING_NOT_AVAILABLE = 13

/**
 * Тип предупреждения «пока недоступно» (`WARNING_NOT_AVAILABLE_YET = 14`
 * из `city/warning.h:13`).
 */
const val WARNING_NOT_AVAILABLE_YET = 14

/**
 * Тип предупреждения «нужен мрамор для большого храма»
 * (`WARNING_MARBLE_NEEDED_LARGE_TEMPLE = 15` из `city/warning.h:15`).
 */
const val WARNING_MARBLE_NEEDED_LARGE_TEMPLE = 15

/**
 * Тип предупреждения «нужен мрамор для оракула»
 * (`WARNING_MARBLE_NEEDED_ORACLE = 16` из `city/warning.h:16`).
 */
const val WARNING_MARBLE_NEEDED_ORACLE = 16

/**
 * Тип предупреждения «нужны работники» (`WARNING_WORKERS_NEEDED = 17`
 * из `city/warning.h:17`).
 */
const val WARNING_WORKERS_NEEDED = 17

/**
 * Тип предупреждения «нужно больше продовольствия» (`WARNING_MORE_FOOD_NEEDED = 18`
 * из `city/warning.h:18`).
 */
const val WARNING_MORE_FOOD_NEEDED = 18

/**
 * Тип предупреждения «построй рынок» (`WARNING_BUILD_MARKET = 19`
 * из `city/warning.h:19`).
 */
const val WARNING_BUILD_MARKET = 19

/**
 * Тип предупреждения «нужен луг» (`WARNING_MEADOW_NEEDED = 20`
 * из `city/warning.h:20`).
 */
const val WARNING_MEADOW_NEEDED = 20

/**
 * Тип предупреждения «нужна вода» (`WARNING_WATER_NEEDED = 21`
 * из `city/warning.h:21`).
 */
const val WARNING_WATER_NEEDED = 21

/**
 * Тип предупреждения «нужен камень» (`WARNING_ROCK_NEEDED = 22`
 * из `city/warning.h:22`).
 */
const val WARNING_ROCK_NEEDED = 22

/**
 * Тип предупреждения «нужно дерево» (`WARNING_TREE_NEEDED = 23`
 * из `city/warning.h:23`).
 */
const val WARNING_TREE_NEEDED = 23

/**
 * Тип предупреждения «нужен берег» (`WARNING_SHORE_NEEDED = 25`
 * из `city/warning.h`).
 */
const val WARNING_SHORE_NEEDED = 25

/**
 * Тип предупреждения «нужно железо» (`WARNING_IRON_NEEDED = 26`
 * из `city/warning.h:26`).
 */
const val WARNING_IRON_NEEDED = 26

/**
 * Тип предупреждения «нужен виноград» (`WARNING_VINES_NEEDED = 27`
 * из `city/warning.h:27`).
 */
const val WARNING_VINES_NEEDED = 27

/**
 * Тип предупреждения «нужны оливы» (`WARNING_OLIVES_NEEDED = 28`
 * из `city/warning.h:28`).
 */
const val WARNING_OLIVES_NEEDED = 28

/**
 * Тип предупреждения «нужна глина» (`WARNING_CLAY_NEEDED = 29`
 * из `city/warning.h:29`).
 */
const val WARNING_CLAY_NEEDED = 29

/**
 * Тип предупреждения «нужна древесина» (`WARNING_TIMBER_NEEDED = 30`
 * из `city/warning.h:30`).
 */
const val WARNING_TIMBER_NEEDED = 30

/**
 * Тип предупреждения «открой торговлю на импорт» (`WARNING_OPEN_TRADE_TO_IMPORT = 31`
 * из `city/warning.h:31`).
 */
const val WARNING_OPEN_TRADE_TO_IMPORT = 31

/**
 * Тип предупреждения «настрой торговлю на импорт ресурса» (`WARNING_TRADE_IMPORT_RESOURCE = 32`
 * из `city/warning.h:32`).
 */
const val WARNING_TRADE_IMPORT_RESOURCE = 32

/**
 * Тип предупреждения «построй железную шахту» (`WARNING_BUILD_IRON_MINE = 33`
 * из `city/warning.h:33`).
 */
const val WARNING_BUILD_IRON_MINE = 33

/**
 * Тип предупреждения «построй виноградник» (`WARNING_BUILD_VINES_FARM = 34`
 * из `city/warning.h:34`).
 */
const val WARNING_BUILD_VINES_FARM = 34

/**
 * Тип предупреждения «построй оливковую плантацию» (`WARNING_BUILD_OLIVE_FARM = 35`
 * из `city/warning.h:35`).
 */
const val WARNING_BUILD_OLIVE_FARM = 35

/**
 * Тип предупреждения «построй глиняный карьер» (`WARNING_BUILD_CLAY_PIT = 36`
 * из `city/warning.h:36`).
 */
const val WARNING_BUILD_CLAY_PIT = 36

/**
 * Тип предупреждения «построй лесопилку» (`WARNING_BUILD_TIMBER_YARD = 37`
 * из `city/warning.h:37`).
 */
const val WARNING_BUILD_TIMBER_YARD = 37

/**
 * Тип предупреждения «нужен доступ воды» (`WARNING_WATER_PIPE_ACCESS_NEEDED = 38`
 * из `city/warning.h:38`).
 */
const val WARNING_WATER_PIPE_ACCESS_NEEDED = 38

/**
 * Тип предупреждения «поставь резервуар рядом с водой»
 * (`WARNING_PLACE_RESERVOIR_NEXT_TO_WATER = 39` из `city/warning.h:39`).
 */
const val WARNING_PLACE_RESERVOIR_NEXT_TO_WATER = 39

/**
 * Тип предупреждения «подключи к резервуару» (`WARNING_CONNECT_TO_RESERVOIR = 40`
 * из `city/warning.h:40`).
 */
const val WARNING_CONNECT_TO_RESERVOIR = 40

/**
 * Тип предупреждения «страже нужна стена» (`WARNING_SENTRIES_NEED_WALL = 41`
 * из `city/warning.h:41`).
 */
const val WARNING_SENTRIES_NEED_WALL = 41

/**
 * Тип предупреждения «построй казармы» (`WARNING_BUILD_BARRACKS = 42`
 * из `city/warning.h:42`).
 */
const val WARNING_BUILD_BARRACKS = 42

/**
 * Тип предупреждения «нужно оружие» (`WARNING_WEAPONS_NEEDED = 43`
 * из `city/warning.h:43`).
 */
const val WARNING_WEAPONS_NEEDED = 43

/**
 * Тип предупреждения «построй колонию актёров» (`WARNING_BUILD_ACTOR_COLONY = 44`
 * из `city/warning.h:44`).
 */
const val WARNING_BUILD_ACTOR_COLONY = 44

/**
 * Тип предупреждения «построй школу гладиаторов» (`WARNING_BUILD_GLADIATOR_SCHOOL = 45`
 * из `city/warning.h:45`).
 */
const val WARNING_BUILD_GLADIATOR_SCHOOL = 45

/**
 * Тип предупреждения «построй дом львов» (`WARNING_BUILD_LION_HOUSE = 46`
 * из `city/warning.h:46`).
 */
const val WARNING_BUILD_LION_HOUSE = 46

/**
 * Тип предупреждения «построй мастерскую колесниц» (`WARNING_BUILD_CHARIOT_MAKER = 47`
 * из `city/warning.h:47`).
 */
const val WARNING_BUILD_CHARIOT_MAKER = 47

/**
 * Тип предупреждения «нужна стена» (`WARNING_WALL_NEEDED = 49`
 * из `city/warning.h:49`).
 */
const val WARNING_WALL_NEEDED = 49

/**
 * Тип предупреждения «враг рядом» (`WARNING_ENEMY_NEARBY = 50`
 * из `city/warning.h:50`).
 */
const val WARNING_ENEMY_NEARBY = 50

/**
 * Тип предупреждения «мораль легиона слишком низкая»
 * (`WARNING_LEGION_MORALE_TOO_LOW = 51` из `city/warning.h:48`).
 */
const val WARNING_LEGION_MORALE_TOO_LOW = 51

/**
 * Тип предупреждения «достигнут лимит легионов» (`WARNING_MAX_LEGIONS_REACHED = 52`
 * из `city/warning.h`).
 */
const val WARNING_MAX_LEGIONS_REACHED = 52

/**
 * Тип предупреждения «люди на мосту» (`WARNING_PEOPLE_ON_BRIDGE = 55`
 * из `city/warning.h:50`).
 */
const val WARNING_PEOPLE_ON_BRIDGE = 55

/**
 * Тип предупреждения «нужна открытая вода для дока» (`WARNING_DOCK_OPEN_WATER_NEEDED = 56`
 * из `city/warning.h`).
 */
const val WARNING_DOCK_OPEN_WATER_NEEDED = 56

/**
 * Тип предупреждения редактора «нужен край карты»
 * (`WARNING_EDITOR_NEED_MAP_EDGE = 58` из `city/warning.h:52`).
 */
const val WARNING_EDITOR_NEED_MAP_EDGE = 58

/**
 * Тип предупреждения редактора «нужна открытая вода»
 * (`WARNING_EDITOR_NEED_OPEN_WATER = 59` из `city/warning.h:53`).
 */
const val WARNING_EDITOR_NEED_OPEN_WATER = 59

/**
 * Тип предупреждения редактора «нельзя разместить»
 * (`WARNING_EDITOR_CANNOT_PLACE = 60` из `city/warning.h:54`).
 */
const val WARNING_EDITOR_CANNOT_PLACE = 60

/**
 * Тип предупреждения редактора «землетрясение не запланировано»
 * (`WARNING_EDITOR_NO_EARTHQUAKE_SCHEDULED = 61` из `city/warning.h:55`).
 */
const val WARNING_EDITOR_NO_EARTHQUAKE_SCHEDULED = 61

/**
 * Тип предупреждения «дом слишком далеко от дороги»
 * (`WARNING_HOUSE_TOO_FAR_FROM_ROAD = 62` из `city/warning.h:56`).
 */
const val WARNING_HOUSE_TOO_FAR_FROM_ROAD = 62

/**
 * Тип предупреждения «город в ловушке» (`WARNING_CITY_BOXED_IN = 63`
 * из `city/warning.h:57`).
 */
const val WARNING_CITY_BOXED_IN = 63

/**
 * Тип предупреждения «люди в ловушке погибнут»
 * (`WARNING_CITY_BOXED_IN_PEOPLE_WILL_PERISH = 64` из `city/warning.h:58`).
 */
const val WARNING_CITY_BOXED_IN_PEOPLE_WILL_PERISH = 64

/**
 * Тип предупреждения «достигнут лимит данных» (`WARNING_DATA_LIMIT_REACHED = 65`
 * из `city/warning.h`).
 */
const val WARNING_DATA_LIMIT_REACHED = 65

/**
 * Слот предупреждения — порт C-struct `warning` (`warning.c:13–17`).
 *
 * Нулевые дефолты соответствуют C-статической памяти (нулевая инициализация).
 * [text] — фиксированный буфер `uint8_t text[MAX_TEXT]`, не указатель.
 *
 * @property inUse 1 — слот занят
 * @property time Метка времени показа (`time_get_millis`)
 * @property text Буфер текста предупреждения
 */
data class Warning(
    var inUse: Int = 0,
    var time: Int = 0,
    var text: ByteArray = ByteArray(MAX_TEXT),
)

/**
 * Состояние модуля — C-`static struct warning warnings[MAX_WARNINGS]`
 * (`warning.c:19`).
 */
private object WarningData {
    val warnings: Array<Warning> = Array(MAX_WARNINGS) { Warning() }
}

/**
 * Первый свободный слот пула (`new_warning`, `warning.c:21–29`).
 *
 * @return Слот с `inUse == 0` или `null` (C-возврат 0 — все слоты заняты)
 */
private fun newWarning(): Warning? {
    for (i in 0 until MAX_WARNINGS) {
        if (WarningData.warnings[i].inUse == 0) {
            return WarningData.warnings[i]
        }
    }
    return null
}

/**
 * Показывает предупреждение игроку по типу (`city_warning_show`,
 * `warning.c:31–40`).
 *
 * Ветка [WARNING_ORIENTATION]: текст из `langGetString(17,
 * cityViewOrientation())` — отдельная ветка, иначе `type - 2` дал бы -1.
 *
 * @param type Тип предупреждения (например, [WARNING_DATA_LIMIT_REACHED])
 */
fun cityWarningShow(type: Int) {
    val text: ByteArray?
    if (type == WARNING_ORIENTATION) {
        text = langGetString(17, cityViewOrientation())
    } else {
        text = langGetString(19, type - 2)
    }
    cityWarningShowCustom(text)
}

/**
 * Показывает предупреждение с произвольным текстом
 * (`city_warning_show_custom`, `warning.c:42–54`).
 *
 * Ранний возврат при выключенных настройках ([settingWarnings] == 0) или
 * переполненном пуле ([newWarning] == `null`). Расхождение: C передаёт
 * указатель в `string_copy` как есть (NULL-проверки нет); Kotlin-пара
 * (`ByteArray`, offset) требует ненулевого буфера, поэтому при `null`-тексте
 * копия пропускается — слот помечается занятым с пустым буфером.
 *
 * @param text Текст предупреждения (или `null` — строки не загружены)
 */
fun cityWarningShowCustom(text: ByteArray?) {
    if (settingWarnings() == 0) {
        return
    }
    val w = newWarning() ?: return
    w.inUse = 1
    w.time = timeGetMillis()
    if (text != null) {
        stringCopy(text, 0, w.text, 0, MAX_TEXT)
    }
}

/**
 * Есть ли активные предупреждения (`city_has_warnings`, `warning.c:56–64`).
 *
 * @return 1 при первом занятом слоте, иначе 0
 */
fun cityHasWarnings(): Int {
    for (i in 0 until MAX_WARNINGS) {
        if (WarningData.warnings[i].inUse != 0) {
            return 1
        }
    }
    return 0
}

/**
 * Текст предупреждения слота (`city_warning_get`, `warning.c:66–72`).
 *
 * @param id Индекс слота
 * @return Буфер текста занятого слота или `null` (C-возврат 0 — слот свободен)
 */
fun cityWarningGet(id: Int): ByteArray? {
    if (WarningData.warnings[id].inUse != 0) {
        return WarningData.warnings[id].text
    }
    return null
}

/**
 * Освобождает все слоты пула (`city_warning_clear_all`, `warning.c:74–79`).
 */
fun cityWarningClearAll() {
    for (i in 0 until MAX_WARNINGS) {
        WarningData.warnings[i].inUse = 0
    }
}

/**
 * Освобождает устаревшие слоты (`city_warning_clear_outdated`,
 * `warning.c:81–88`).
 *
 * Слот сбрасывается при `timeGetMillis() - time > TIMEOUT_MS`. Последствие
 * заглушки времени (`core/Time.kt`, всегда 0): `0 - 0 > 15000` ложно для
 * любого слота — ни один не сбрасывается до переноса `core/time.c`.
 */
fun cityWarningClearOutdated() {
    for (i in 0 until MAX_WARNINGS) {
        if (WarningData.warnings[i].inUse != 0 && timeGetMillis() - WarningData.warnings[i].time > TIMEOUT_MS) {
            WarningData.warnings[i].inUse = 0
        }
    }
}