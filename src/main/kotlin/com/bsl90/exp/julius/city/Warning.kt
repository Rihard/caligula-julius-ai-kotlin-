package com.bsl90.exp.julius.city

/**
 * Предупреждения города — порт `city/warning.c` (+ `city/warning.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции показа предупреждений,
 * используемые портируемым кодом.
 */

/**
 * Тип предупреждения «достигнут лимит данных» (`WARNING_DATA_LIMIT_REACHED = 65`
 * из `city/warning.h`).
 */
const val WARNING_DATA_LIMIT_REACHED = 65

/**
 * Тип предупреждения «нужно расчистить землю» (`WARNING_CLEAR_LAND_NEEDED = 2`
 * из `city/warning.h`).
 */
const val WARNING_CLEAR_LAND_NEEDED = 2

/**
 * Тип предупреждения «одна постройка этого типа» (`WARNING_ONE_BUILDING_OF_TYPE = 4`
 * из `city/warning.h`).
 */
const val WARNING_ONE_BUILDING_OF_TYPE = 4

/**
 * Тип предупреждения «нужен берег» (`WARNING_SHORE_NEEDED = 25`
 * из `city/warning.h`).
 */
const val WARNING_SHORE_NEEDED = 25

/**
 * Тип предупреждения «достигнут лимит легионов» (`WARNING_MAX_LEGIONS_REACHED = 52`
 * из `city/warning.h`).
 */
const val WARNING_MAX_LEGIONS_REACHED = 52

/**
 * Тип предупреждения «нужна открытая вода для дока» (`WARNING_DOCK_OPEN_WATER_NEEDED = 56`
 * из `city/warning.h`).
 */
const val WARNING_DOCK_OPEN_WATER_NEEDED = 56

/**
 * Тип предупреждения «люди на мосту» (`WARNING_PEOPLE_ON_BRIDGE = 55`
 * из `city/warning.h:50`).
 */
const val WARNING_PEOPLE_ON_BRIDGE = 55

/**
 * Тип предупреждения «нужен доступ к дороге» (`WARNING_ROAD_ACCESS_NEEDED = 11`
 * из `city/warning.h:11`).
 */
const val WARNING_ROAD_ACCESS_NEEDED = 11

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
 * Тип предупреждения «кончились деньги» (`WARNING_OUT_OF_MONEY = 3`
 * из `city/warning.h:9`).
 */
const val WARNING_OUT_OF_MONEY = 3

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
 * Показывает предупреждение игроку (`city_warning_show`) — **заглушка**.
 *
 * Точный перенос: `city/warning.c` показывает текст предупреждения по типу
 * [type] (вызывается из [com.bsl90.exp.julius.building.buildingCreate] при
 * переполнении реестра зданий).
 *
 * Заглушка: реализация `city/warning.c` ещё не перенесена.
 *
 * @param type Тип предупреждения (например, [WARNING_DATA_LIMIT_REACHED])
 */
fun cityWarningShow(type: Int) {
    // Заглушка: city/warning.c показывает предупреждение по типу.
}