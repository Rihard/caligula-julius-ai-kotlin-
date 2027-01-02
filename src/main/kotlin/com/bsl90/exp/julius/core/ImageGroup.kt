package com.bsl90.exp.julius.core

/**
 * Image group — модуль `core/image_group.h` (header-only:
 * `image_group.c` у модуля нет).
 *
 * Идентификаторы групп изображений игры: anonymous enum **без typedef**
 * (`image_group.h:4–243`) с 237 константами. Значения — индексы групп
 * изображений; C-потребители передают их в `image_group(...)`
 * (`core/image.h:79`) как Int-аргументы. C-перечисление — набор именованных
 * int-констант, а не тип (ни одна функция не возвращает его), значения
 * разреженные (1–254, 17 пропусков: 18, 80, 93, 113, 144, 167, 177, 178,
 * 180, 181, 182, 186, 187, 188, 203, 224, 249) → каждая константа
 * перенесена как top-level `const val`, а не как член `enum class`.
 *
 * В C между `GROUP_BUILDING_HOUSE_PALACE_2` = 35 и
 * `GROUP_BUILDING_HOUSE_VACANT_LOT` = 36 — комментарий `// 26-35: houses`
 * (`image_group.h:29`): слоты 26–35 заняты домами.
 *
 * C-потребители (20 файлов, справочно): `graphics/rich_text.c`,
 * `graphics/scrollbar.c`, `window/advisors.c`, `window/building_info.c`,
 * `window/cck_selection.c`, `window/config.c`, `window/empire.c`,
 * `window/file_dialog.c`, `window/hold_festival.c`, `window/hotkey_config.c`,
 * `window/hotkey_editor.c`, `window/message_dialog.c`,
 * `window/message_list.c`, `window/mission_briefing.c`,
 * `window/mission_selection.c`, `window/new_career.c`,
 * `window/plain_message_dialog.c`, `window/popup_dialog.c`,
 * `window/resource_settings.c`, `window/trade_opened.c`. Kotlin-потребители:
 * 7 файлов `building/` (импортируют `GROUP_*` из этого пакета).
 *
 * Зависимости: нет — includes у `image_group.h` отсутствуют, enum
 * самодостаточен (члены — числовые константы).
 */

/**
 * Группа изображений местности «чёрная местность» (`GROUP_TERRAIN_BLACK` = 1,
 * `image_group.h:5`).
 */
const val GROUP_TERRAIN_BLACK = 1

/**
 * Группа изображений местности «кустарники» (`GROUP_TERRAIN_SHRUB` = 2,
 * `image_group.h:6`).
 */
const val GROUP_TERRAIN_SHRUB = 2

/**
 * Группа изображений местности «неопрятная трава» (`GROUP_TERRAIN_UGLY_GRASS` = 3,
 * `image_group.h:7`).
 */
const val GROUP_TERRAIN_UGLY_GRASS = 3

/**
 * Группа изображений местности «деревья» (`GROUP_TERRAIN_TREE` = 4, `image_group.h:8`).
 */
const val GROUP_TERRAIN_TREE = 4

/**
 * Группа изображений местности «вода» (`GROUP_TERRAIN_WATER` = 5, `image_group.h:9`).
 */
const val GROUP_TERRAIN_WATER = 5

/**
 * Группа изображений местности «землетрясение» (`GROUP_TERRAIN_EARTHQUAKE` = 6,
 * `image_group.h:10`).
 */
const val GROUP_TERRAIN_EARTHQUAKE = 6

/**
 * Группа изображений местности «трава 2» (`GROUP_TERRAIN_GRASS_2` = 7,
 * `image_group.h:11`).
 */
const val GROUP_TERRAIN_GRASS_2 = 7

/**
 * Группа изображений местности «скалы на возвышенности» (`GROUP_TERRAIN_ELEVATION_ROCK`
 * = 8, `image_group.h:12`).
 */
const val GROUP_TERRAIN_ELEVATION_ROCK = 8

/**
 * Группа изображений местности «возвышенность» (`GROUP_TERRAIN_ELEVATION` = 9,
 * `image_group.h:13`).
 */
const val GROUP_TERRAIN_ELEVATION = 9

/**
 * Группа изображений местности «трава 1» (`GROUP_TERRAIN_GRASS_1` = 10,
 * `image_group.h:14`).
 */
const val GROUP_TERRAIN_GRASS_1 = 10

/**
 * Группа изображений «верхнее меню» (`GROUP_TOP_MENU` = 11, `image_group.h:15`).
 */
const val GROUP_TOP_MENU = 11

/**
 * Группа изображений «боковая панель» (`GROUP_SIDE_PANEL` = 12, `image_group.h:16`).
 */
const val GROUP_SIDE_PANEL = 12

/**
 * Группа изображений «сайдбар советников и империи» (`GROUP_SIDEBAR_ADVISORS_EMPIRE` =
 * 13, `image_group.h:17`).
 */
const val GROUP_SIDEBAR_ADVISORS_EMPIRE = 13

/**
 * Группа изображений «фон главного меню» (`GROUP_MAIN_MENU_BACKGROUND` = 14,
 * `image_group.h:18`).
 */
const val GROUP_MAIN_MENU_BACKGROUND = 14

/**
 * Группа изображений «кнопки панели» (`GROUP_PANEL_BUTTON` = 15, `image_group.h:19`).
 */
const val GROUP_PANEL_BUTTON = 15

/**
 * Группа изображений «шрифт» (`GROUP_FONT` = 16, `image_group.h:20`).
 */
const val GROUP_FONT = 16

/**
 * Группа изображений здания «башня» (`GROUP_BUILDING_TOWER` = 17, `image_group.h:21`).
 */
const val GROUP_BUILDING_TOWER = 17

/**
 * Группа изображений здания «акведук» (`GROUP_BUILDING_AQUEDUCT` = 19,
 * `image_group.h:22`).
 */
const val GROUP_BUILDING_AQUEDUCT = 19

/**
 * Группа изображений местности «наложение на местность» (`GROUP_TERRAIN_OVERLAY` = 20,
 * `image_group.h:23`).
 */
const val GROUP_TERRAIN_OVERLAY = 20

/**
 * Группа изображений местности «плоский тайл» (`GROUP_TERRAIN_FLAT_TILE` = 21,
 * `image_group.h:24`).
 */
const val GROUP_TERRAIN_FLAT_TILE = 21

/**
 * Группа изображений здания «рынок» (`GROUP_BUILDING_MARKET` = 22, `image_group.h:25`).
 */
const val GROUP_BUILDING_MARKET = 22

/**
 * Группа изображений здания «колодец» (`GROUP_BUILDING_WELL` = 23, `image_group.h:26`).
 */
const val GROUP_BUILDING_WELL = 23

/**
 * Группа изображений здания «стена» (`GROUP_BUILDING_WALL` = 24, `image_group.h:27`).
 */
const val GROUP_BUILDING_WALL = 24

/**
 * Группа изображений здания «резервуар» (`GROUP_BUILDING_RESERVOIR` = 25,
 * `image_group.h:28`).
 */
const val GROUP_BUILDING_RESERVOIR = 25

/**
 * Группа изображений здания «дом-палатка» (`GROUP_BUILDING_HOUSE_TENT` = 26,
 * `image_group.h:30`). Варианты small/large tent.
 */
const val GROUP_BUILDING_HOUSE_TENT = 26

/**
 * Группа изображений здания «дом-хижина» (`GROUP_BUILDING_HOUSE_SHACK` = 27,
 * `image_group.h:31`). Варианты small/large shack.
 */
const val GROUP_BUILDING_HOUSE_SHACK = 27

/**
 * Группа изображений здания «дом-избушка» (`GROUP_BUILDING_HOUSE_HOVEL` = 28,
 * `image_group.h:32`). Варианты small/large hovel.
 */
const val GROUP_BUILDING_HOUSE_HOVEL = 28

/**
 * Группа изображений здания «дом-casa» (`GROUP_BUILDING_HOUSE_CASA` = 29,
 * `image_group.h:33`). Варианты small/large casa.
 */
const val GROUP_BUILDING_HOUSE_CASA = 29

/**
 * Группа изображений здания «инсула 1» (`GROUP_BUILDING_HOUSE_INSULA_1` = 30,
 * `image_group.h:34`). Варианты small/medium insula.
 */
const val GROUP_BUILDING_HOUSE_INSULA_1 = 30

/**
 * Группа изображений здания «инсула 2» (`GROUP_BUILDING_HOUSE_INSULA_2` = 31,
 * `image_group.h:35`). Варианты large/grand insula.
 */
const val GROUP_BUILDING_HOUSE_INSULA_2 = 31

/**
 * Группа изображений здания «вилла 1» (`GROUP_BUILDING_HOUSE_VILLA_1` = 32,
 * `image_group.h:36`). Варианты small/medium villa.
 */
const val GROUP_BUILDING_HOUSE_VILLA_1 = 32

/**
 * Группа изображений здания «вилла 2» (`GROUP_BUILDING_HOUSE_VILLA_2` = 33,
 * `image_group.h:37`). Варианты large/grand villa.
 */
const val GROUP_BUILDING_HOUSE_VILLA_2 = 33

/**
 * Группа изображений здания «дворец 1» (`GROUP_BUILDING_HOUSE_PALACE_1` = 34,
 * `image_group.h:38`). Варианты small/medium palace.
 */
const val GROUP_BUILDING_HOUSE_PALACE_1 = 34

/**
 * Группа изображений здания «дворец 2» (`GROUP_BUILDING_HOUSE_PALACE_2` = 35,
 * `image_group.h:39`). Варианты large/luxury palace.
 */
const val GROUP_BUILDING_HOUSE_PALACE_2 = 35

/**
 * Группа изображений здания «пустой участок под дом» (`GROUP_BUILDING_HOUSE_VACANT_LOT`
 * = 36, `image_group.h:40`).
 */
const val GROUP_BUILDING_HOUSE_VACANT_LOT = 36

/**
 * Группа изображений здания «фермерский дом» (`GROUP_BUILDING_FARM_HOUSE` = 37,
 * `image_group.h:41`).
 */
const val GROUP_BUILDING_FARM_HOUSE = 37

/**
 * Группа изображений здания «мраморный карьер» (`GROUP_BUILDING_MARBLE_QUARRY` = 38,
 * `image_group.h:42`).
 */
const val GROUP_BUILDING_MARBLE_QUARRY = 38

/**
 * Группа изображений здания «железная шахта» (`GROUP_BUILDING_IRON_MINE` = 39,
 * `image_group.h:43`).
 */
const val GROUP_BUILDING_IRON_MINE = 39

/**
 * Группа изображений здания «глиняный карьер» (`GROUP_BUILDING_CLAY_PIT` = 40,
 * `image_group.h:44`).
 */
const val GROUP_BUILDING_CLAY_PIT = 40

/**
 * Группа изображений здания «школа» (`GROUP_BUILDING_SCHOOL` = 41, `image_group.h:45`).
 */
const val GROUP_BUILDING_SCHOOL = 41

/**
 * Группа изображений здания «библиотека» (`GROUP_BUILDING_LIBRARY` = 42,
 * `image_group.h:46`).
 */
const val GROUP_BUILDING_LIBRARY = 42

/**
 * Группа изображений здания «академия» (`GROUP_BUILDING_ACADEMY` = 43,
 * `image_group.h:47`).
 */
const val GROUP_BUILDING_ACADEMY = 43

/**
 * Группа изображений здания «винокуренная мастерская» (`GROUP_BUILDING_WINE_WORKSHOP` =
 * 44, `image_group.h:48`).
 */
const val GROUP_BUILDING_WINE_WORKSHOP = 44

/**
 * Группа изображений здания «амфитеатр» (`GROUP_BUILDING_AMPHITHEATER` = 45,
 * `image_group.h:49`).
 */
const val GROUP_BUILDING_AMPHITHEATER = 45

/**
 * Группа изображений здания «театр» (`GROUP_BUILDING_THEATER` = 46,
 * `image_group.h:50`).
 */
const val GROUP_BUILDING_THEATER = 46

/**
 * Группа изображений «карта империи» (`GROUP_EMPIRE_MAP` = 47, `image_group.h:51`).
 */
const val GROUP_EMPIRE_MAP = 47

/**
 * Группа изображений здания «колизей» (`GROUP_BUILDING_COLOSSEUM` = 48,
 * `image_group.h:52`).
 */
const val GROUP_BUILDING_COLOSSEUM = 48

/**
 * Группа изображений здания «школа гладиаторов» (`GROUP_BUILDING_GLADIATOR_SCHOOL` =
 * 49, `image_group.h:53`).
 */
const val GROUP_BUILDING_GLADIATOR_SCHOOL = 49

/**
 * Группа изображений здания «львовник» (`GROUP_BUILDING_LION_HOUSE` = 50,
 * `image_group.h:54`).
 */
const val GROUP_BUILDING_LION_HOUSE = 50

/**
 * Группа изображений здания «колония актёров» (`GROUP_BUILDING_ACTOR_COLONY` = 51,
 * `image_group.h:55`).
 */
const val GROUP_BUILDING_ACTOR_COLONY = 51

/**
 * Группа изображений здания «мастерская колесниц» (`GROUP_BUILDING_CHARIOT_MAKER` = 52,
 * `image_group.h:56`).
 */
const val GROUP_BUILDING_CHARIOT_MAKER = 52

/**
 * Группа изображений здания «фонтан 4» (`GROUP_BUILDING_FOUNTAIN_4` = 53,
 * `image_group.h:57`).
 */
const val GROUP_BUILDING_FOUNTAIN_4 = 53

/**
 * Группа изображений здания «фонтан 1» (`GROUP_BUILDING_FOUNTAIN_1` = 54,
 * `image_group.h:58`).
 */
const val GROUP_BUILDING_FOUNTAIN_1 = 54

/**
 * Группа изображений здания «фонтан 2» (`GROUP_BUILDING_FOUNTAIN_2` = 55,
 * `image_group.h:59`).
 */
const val GROUP_BUILDING_FOUNTAIN_2 = 55

/**
 * Группа изображений здания «фонтан 3» (`GROUP_BUILDING_FOUNTAIN_3` = 56,
 * `image_group.h:60`).
 */
const val GROUP_BUILDING_FOUNTAIN_3 = 56

/**
 * Группа изображений фигуры «ищущий работу» (`GROUP_FIGURE_LABOR_SEEKER` = 57,
 * `image_group.h:61`).
 */
const val GROUP_FIGURE_LABOR_SEEKER = 57

/**
 * Группа изображений местности «площадь» (`GROUP_TERRAIN_PLAZA` = 58,
 * `image_group.h:62`).
 */
const val GROUP_TERRAIN_PLAZA = 58

/**
 * Группа изображений местности «сад» (`GROUP_TERRAIN_GARDEN` = 59, `image_group.h:63`).
 */
const val GROUP_TERRAIN_GARDEN = 59

/**
 * Группа изображений здания «мастерская сырья» (`GROUP_BUILDING_WORKSHOP_RAW_MATERIAL`
 * = 60, `image_group.h:64`).
 */
const val GROUP_BUILDING_WORKSHOP_RAW_MATERIAL = 60

/**
 * Группа изображений здания «статуя» (`GROUP_BUILDING_STATUE` = 61,
 * `image_group.h:65`). Варианты small/medium/large.
 */
const val GROUP_BUILDING_STATUE = 61

/**
 * Группа изображений здания «сенат» (`GROUP_BUILDING_SENATE` = 62, `image_group.h:66`).
 */
const val GROUP_BUILDING_SENATE = 62

/**
 * Группа изображений здания «форум» (`GROUP_BUILDING_FORUM` = 63, `image_group.h:67`).
 */
const val GROUP_BUILDING_FORUM = 63

/**
 * Группа изображений здания «префектура» (`GROUP_BUILDING_PREFECTURE` = 64,
 * `image_group.h:68`).
 */
const val GROUP_BUILDING_PREFECTURE = 64

/**
 * Группа изображений здания «лесопильня» (`GROUP_BUILDING_TIMBER_YARD` = 65,
 * `image_group.h:69`).
 */
const val GROUP_BUILDING_TIMBER_YARD = 65

/**
 * Группа изображений здания «форт» (`GROUP_BUILDING_FORT` = 66, `image_group.h:70`). +1
 * — parade ground.
 */
const val GROUP_BUILDING_FORT = 66

/**
 * Группа изображений здания «парикмахерская» (`GROUP_BUILDING_BARBER` = 67,
 * `image_group.h:71`).
 */
const val GROUP_BUILDING_BARBER = 67

/**
 * Группа изображений здания «врач» (`GROUP_BUILDING_DOCTOR` = 68, `image_group.h:72`).
 */
const val GROUP_BUILDING_DOCTOR = 68

/**
 * Группа изображений здания «баня с водой» (`GROUP_BUILDING_BATHHOUSE_WATER` = 69,
 * `image_group.h:73`).
 */
const val GROUP_BUILDING_BATHHOUSE_WATER = 69

/**
 * Группа изображений здания «госпиталь» (`GROUP_BUILDING_HOSPITAL` = 70,
 * `image_group.h:74`).
 */
const val GROUP_BUILDING_HOSPITAL = 70

/**
 * Группа изображений здания «храм Цереры» (`GROUP_BUILDING_TEMPLE_CERES` = 71,
 * `image_group.h:75`). +1 — large.
 */
const val GROUP_BUILDING_TEMPLE_CERES = 71

/**
 * Группа изображений здания «храм Нептуна» (`GROUP_BUILDING_TEMPLE_NEPTUNE` = 72,
 * `image_group.h:76`). +1 — large.
 */
const val GROUP_BUILDING_TEMPLE_NEPTUNE = 72

/**
 * Группа изображений здания «храм Меркурия» (`GROUP_BUILDING_TEMPLE_MERCURY` = 73,
 * `image_group.h:77`). +1 — large.
 */
const val GROUP_BUILDING_TEMPLE_MERCURY = 73

/**
 * Группа изображений здания «храм Марса» (`GROUP_BUILDING_TEMPLE_MARS` = 74,
 * `image_group.h:78`). +1 — large.
 */
const val GROUP_BUILDING_TEMPLE_MARS = 74

/**
 * Группа изображений здания «храм Венеры» (`GROUP_BUILDING_TEMPLE_VENUS` = 75,
 * `image_group.h:79`). +1 — large.
 */
const val GROUP_BUILDING_TEMPLE_VENUS = 75

/**
 * Группа изображений здания «оракул» (`GROUP_BUILDING_ORACLE` = 76,
 * `image_group.h:80`).
 */
const val GROUP_BUILDING_ORACLE = 76

/**
 * Группа изображений здания «верфь» (`GROUP_BUILDING_SHIPYARD` = 77,
 * `image_group.h:81`).
 */
const val GROUP_BUILDING_SHIPYARD = 77

/**
 * Группа изображений здания «док 1» (`GROUP_BUILDING_DOCK_1` = 78, `image_group.h:82`).
 */
const val GROUP_BUILDING_DOCK_1 = 78

/**
 * Группа изображений здания «причал» (`GROUP_BUILDING_WHARF` = 79, `image_group.h:83`).
 */
const val GROUP_BUILDING_WHARF = 79

/**
 * Группа изображений здания «пост инженеров» (`GROUP_BUILDING_ENGINEERS_POST` = 81,
 * `image_group.h:84`).
 */
const val GROUP_BUILDING_ENGINEERS_POST = 81

/**
 * Группа изображений здания «склад» (`GROUP_BUILDING_WAREHOUSE` = 82,
 * `image_group.h:85`). Главный тайл.
 */
const val GROUP_BUILDING_WAREHOUSE = 82

/**
 * Группа изображений здания «пустая ячейка склада»
 * (`GROUP_BUILDING_WAREHOUSE_STORAGE_EMPTY` = 83, `image_group.h:86`).
 */
const val GROUP_BUILDING_WAREHOUSE_STORAGE_EMPTY = 83

/**
 * Группа изображений здания «заполненная ячейка склада»
 * (`GROUP_BUILDING_WAREHOUSE_STORAGE_FILLED` = 84, `image_group.h:87`).
 */
const val GROUP_BUILDING_WAREHOUSE_STORAGE_FILLED = 84

/**
 * Группа изображений здания «дом наместника» (`GROUP_BUILDING_GOVERNORS_HOUSE` = 85,
 * `image_group.h:88`).
 */
const val GROUP_BUILDING_GOVERNORS_HOUSE = 85

/**
 * Группа изображений здания «вилла наместника» (`GROUP_BUILDING_GOVERNORS_VILLA` = 86,
 * `image_group.h:89`).
 */
const val GROUP_BUILDING_GOVERNORS_VILLA = 86

/**
 * Группа изображений здания «дворец наместника» (`GROUP_BUILDING_GOVERNORS_PALACE` =
 * 87, `image_group.h:90`).
 */
const val GROUP_BUILDING_GOVERNORS_PALACE = 87

/**
 * Группа изображений фигуры «работник бани» (`GROUP_FIGURE_BATHHOUSE_WORKER` = 88,
 * `image_group.h:91`).
 */
const val GROUP_FIGURE_BATHHOUSE_WORKER = 88

/**
 * Группа изображений «кнопки поворота брифинга сайдбара»
 * (`GROUP_SIDEBAR_BRIEFING_ROTATE_BUTTONS` = 89, `image_group.h:92`).
 */
const val GROUP_SIDEBAR_BRIEFING_ROTATE_BUTTONS = 89

/**
 * Группа изображений «стрелки сообщений о проблемах» (`GROUP_ARROW_MESSAGE_PROBLEMS` =
 * 90, `image_group.h:93`).
 */
const val GROUP_ARROW_MESSAGE_PROBLEMS = 90

/**
 * Группа изображений фигуры «жрец» (`GROUP_FIGURE_PRIEST` = 91, `image_group.h:94`).
 */
const val GROUP_FIGURE_PRIEST = 91

/**
 * Группа изображений «кнопки сайдбара» (`GROUP_SIDEBAR_BUTTONS` = 92,
 * `image_group.h:95`).
 */
const val GROUP_SIDEBAR_BUTTONS = 92

/**
 * Группа изображений «замок приоритета работы» (`GROUP_LABOR_PRIORITY_LOCK` = 94,
 * `image_group.h:96`).
 */
const val GROUP_LABOR_PRIORITY_LOCK = 94

/**
 * Группа изображений «оконные панели» (`GROUP_PANEL_WINDOWS` = 95, `image_group.h:97`).
 */
const val GROUP_PANEL_WINDOWS = 95

/**
 * Группа изображений «кнопки OK/отмена/прокрутка» (`GROUP_OK_CANCEL_SCROLL_BUTTONS` =
 * 96, `image_group.h:98`).
 */
const val GROUP_OK_CANCEL_SCROLL_BUTTONS = 96

/**
 * Группа изображений фигуры «телега толкача» (`GROUP_FIGURE_CARTPUSHER_CART` = 97,
 * `image_group.h:99`).
 */
const val GROUP_FIGURE_CARTPUSHER_CART = 97

/**
 * Группа изображений фигуры «актёр» (`GROUP_FIGURE_ACTOR` = 98, `image_group.h:100`).
 */
const val GROUP_FIGURE_ACTOR = 98

/**
 * Группа изображений здания «зернохранилище» (`GROUP_BUILDING_GRANARY` = 99,
 * `image_group.h:101`).
 */
const val GROUP_BUILDING_GRANARY = 99

/**
 * Группа изображений здания «фермерские угодья» (`GROUP_BUILDING_FARM_CROPS` = 100,
 * `image_group.h:102`). +5 на культуру.
 */
const val GROUP_BUILDING_FARM_CROPS = 100

/**
 * Группа изображений фигуры «укротитель львов» (`GROUP_FIGURE_LION_TAMER` = 101,
 * `image_group.h:103`).
 */
const val GROUP_FIGURE_LION_TAMER = 101

/**
 * Группа изображений фигуры «взрыв» (`GROUP_FIGURE_EXPLOSION` = 102,
 * `image_group.h:104`).
 */
const val GROUP_FIGURE_EXPLOSION = 102

/**
 * Группа изображений «колонка наложения» (`GROUP_OVERLAY_COLUMN` = 103,
 * `image_group.h:105`).
 */
const val GROUP_OVERLAY_COLUMN = 103

/**
 * Группа изображений фигуры «сборщик налогов» (`GROUP_FIGURE_TAX_COLLECTOR` = 104,
 * `image_group.h:106`).
 */
const val GROUP_FIGURE_TAX_COLLECTOR = 104

/**
 * Группа изображений фигуры «ребёнок (школа)» (`GROUP_FIGURE_SCHOOL_CHILD` = 105,
 * `image_group.h:107`).
 */
const val GROUP_FIGURE_SCHOOL_CHILD = 105

/**
 * Группа изображений фигуры «купчиха» (`GROUP_FIGURE_MARKET_LADY` = 106,
 * `image_group.h:108`).
 */
const val GROUP_FIGURE_MARKET_LADY = 106

/**
 * Группа изображений фигуры «толкач телеги» (`GROUP_FIGURE_CARTPUSHER` = 107,
 * `image_group.h:109`).
 */
const val GROUP_FIGURE_CARTPUSHER = 107

/**
 * Группа изображений фигуры «переселенец» (`GROUP_FIGURE_MIGRANT` = 108,
 * `image_group.h:110`).
 */
const val GROUP_FIGURE_MIGRANT = 108

/**
 * Группа изображений фигуры «укротитель львов (кнут)» (`GROUP_FIGURE_LION_TAMER_WHIP` =
 * 109, `image_group.h:111`).
 */
const val GROUP_FIGURE_LION_TAMER_WHIP = 109

/**
 * Группа изображений фигуры «инженер» (`GROUP_FIGURE_ENGINEER` = 110,
 * `image_group.h:112`).
 */
const val GROUP_FIGURE_ENGINEER = 110

/**
 * Группа изображений фигуры «гладиатор» (`GROUP_FIGURE_GLADIATOR` = 111,
 * `image_group.h:113`).
 */
const val GROUP_FIGURE_GLADIATOR = 111

/**
 * Группа изображений местности «дорога» (`GROUP_TERRAIN_ROAD` = 112,
 * `image_group.h:114`).
 */
const val GROUP_TERRAIN_ROAD = 112

/**
 * Группа изображений местности «обломки» (`GROUP_TERRAIN_RUBBLE` = 114,
 * `image_group.h:115`).
 */
const val GROUP_TERRAIN_RUBBLE = 114

/**
 * Группа изображений фигуры «преступник» (`GROUP_FIGURE_CRIMINAL` = 115,
 * `image_group.h:116`).
 */
const val GROUP_FIGURE_CRIMINAL = 115

/**
 * Группа изображений фигуры «парикмахер» (`GROUP_FIGURE_BARBER` = 116,
 * `image_group.h:117`).
 */
const val GROUP_FIGURE_BARBER = 116

/**
 * Группа изображений фигуры «префект» (`GROUP_FIGURE_PREFECT` = 117,
 * `image_group.h:118`).
 */
const val GROUP_FIGURE_PREFECT = 117

/**
 * Группа изображений фигуры «бездомный» (`GROUP_FIGURE_HOMELESS` = 118,
 * `image_group.h:119`).
 */
const val GROUP_FIGURE_HOMELESS = 118

/**
 * Группа изображений местности «руины палаток» (`GROUP_TERRAIN_RUBBLE_TENT` = 119,
 * `image_group.h:120`). Разрушенный дом-палатка.
 */
const val GROUP_TERRAIN_RUBBLE_TENT = 119

/**
 * Группа изображений местности «общие руины» (`GROUP_TERRAIN_RUBBLE_GENERAL` = 120,
 * `image_group.h:121`). +9 × вариант 0..3.
 */
const val GROUP_TERRAIN_RUBBLE_GENERAL = 120

/**
 * Группа изображений фигуры «префект с ведром» (`GROUP_FIGURE_PREFECT_WITH_BUCKET` =
 * 121, `image_group.h:122`).
 */
const val GROUP_FIGURE_PREFECT_WITH_BUCKET = 121

/**
 * Группа изображений здания «маслобойня» (`GROUP_BUILDING_OIL_WORKSHOP` = 122,
 * `image_group.h:123`).
 */
const val GROUP_BUILDING_OIL_WORKSHOP = 122

/**
 * Группа изображений здания «оружейная мастерская» (`GROUP_BUILDING_WEAPONS_WORKSHOP` =
 * 123, `image_group.h:124`).
 */
const val GROUP_BUILDING_WEAPONS_WORKSHOP = 123

/**
 * Группа изображений здания «мебельная мастерская» (`GROUP_BUILDING_FURNITURE_WORKSHOP`
 * = 124, `image_group.h:125`).
 */
const val GROUP_BUILDING_FURNITURE_WORKSHOP = 124

/**
 * Группа изображений здания «гончарная мастерская» (`GROUP_BUILDING_POTTERY_WORKSHOP` =
 * 125, `image_group.h:126`).
 */
const val GROUP_BUILDING_POTTERY_WORKSHOP = 125

/**
 * Группа изображений фигуры «флаги форта» (`GROUP_FIGURE_FORT_FLAGS` = 126,
 * `image_group.h:127`).
 */
const val GROUP_FIGURE_FORT_FLAGS = 126

/**
 * Группа изображений фигуры «иконки стандартных форта»
 * (`GROUP_FIGURE_FORT_STANDARD_ICONS` = 127, `image_group.h:128`).
 */
const val GROUP_FIGURE_FORT_STANDARD_ICONS = 127

/**
 * Группа изображений «иконки советников» (`GROUP_ADVISOR_ICONS` = 128,
 * `image_group.h:129`).
 */
const val GROUP_ADVISOR_ICONS = 128

/**
 * Группа изображений «иконки ресурсов» (`GROUP_RESOURCE_ICONS` = 129,
 * `image_group.h:130`).
 */
const val GROUP_RESOURCE_ICONS = 129

/**
 * Группа изображений фигуры «торговый караван» (`GROUP_FIGURE_TRADE_CARAVAN` = 130,
 * `image_group.h:131`).
 */
const val GROUP_FIGURE_TRADE_CARAVAN = 130

/**
 * Группа изображений фигуры «телега переселенца» (`GROUP_FIGURE_MIGRANT_CART` = 131,
 * `image_group.h:132`).
 */
const val GROUP_FIGURE_MIGRANT_CART = 131

/**
 * Группа изображений «фон диалога» (`GROUP_DIALOG_BACKGROUND` = 132,
 * `image_group.h:133`).
 */
const val GROUP_DIALOG_BACKGROUND = 132

/**
 * Группа изображений «фон утопленного текстового поля»
 * (`GROUP_SUNKEN_TEXTBOX_BACKGROUND` = 133, `image_group.h:134`).
 */
const val GROUP_SUNKEN_TEXTBOX_BACKGROUND = 133

/**
 * Группа изображений «контекстные иконки» (`GROUP_CONTEXT_ICONS` = 134,
 * `image_group.h:135`).
 */
const val GROUP_CONTEXT_ICONS = 134

/**
 * Группа изображений местности «привлекательность местности»
 * (`GROUP_TERRAIN_DESIRABILITY` = 135, `image_group.h:136`).
 */
const val GROUP_TERRAIN_DESIRABILITY = 135

/**
 * Группа изображений «фон советника» (`GROUP_ADVISOR_BACKGROUND` = 136,
 * `image_group.h:137`).
 */
const val GROUP_ADVISOR_BACKGROUND = 136

/**
 * Группа изображений «кнопки сайдбара редактора» (`GROUP_EDITOR_SIDEBAR_BUTTONS` = 137,
 * `image_group.h:138`).
 */
const val GROUP_EDITOR_SIDEBAR_BUTTONS = 137

/**
 * Группа изображений местности «луг» (`GROUP_TERRAIN_MEADOW` = 138,
 * `image_group.h:139`).
 */
const val GROUP_TERRAIN_MEADOW = 138

/**
 * Группа изображений фигуры «флаги карты» (`GROUP_FIGURE_MAP_FLAG_FLAGS` = 139,
 * `image_group.h:140`).
 */
const val GROUP_FIGURE_MAP_FLAG_FLAGS = 139

/**
 * Группа изображений фигуры «иконки карты» (`GROUP_FIGURE_MAP_FLAG_ICONS` = 140,
 * `image_group.h:141`).
 */
const val GROUP_FIGURE_MAP_FLAG_ICONS = 140

/**
 * Группа изображений миникарты «пустая земля» (`GROUP_MINIMAP_EMPTY_LAND` = 141,
 * `image_group.h:142`).
 */
const val GROUP_MINIMAP_EMPTY_LAND = 141

/**
 * Группа изображений миникарты «вода» (`GROUP_MINIMAP_WATER` = 142,
 * `image_group.h:143`).
 */
const val GROUP_MINIMAP_WATER = 142

/**
 * Группа изображений миникарты «деревья» (`GROUP_MINIMAP_TREE` = 143,
 * `image_group.h:144`).
 */
const val GROUP_MINIMAP_TREE = 143

/**
 * Группа изображений миникарты «скалы» (`GROUP_MINIMAP_ROCK` = 145,
 * `image_group.h:145`).
 */
const val GROUP_MINIMAP_ROCK = 145

/**
 * Группа изображений миникарты «луг» (`GROUP_MINIMAP_MEADOW` = 146,
 * `image_group.h:146`).
 */
const val GROUP_MINIMAP_MEADOW = 146

/**
 * Группа изображений миникарты «дорога» (`GROUP_MINIMAP_ROAD` = 147,
 * `image_group.h:147`).
 */
const val GROUP_MINIMAP_ROAD = 147

/**
 * Группа изображений миникарты «дома» (`GROUP_MINIMAP_HOUSE` = 148,
 * `image_group.h:148`).
 */
const val GROUP_MINIMAP_HOUSE = 148

/**
 * Группа изображений миникарты «здания» (`GROUP_MINIMAP_BUILDING` = 149,
 * `image_group.h:149`).
 */
const val GROUP_MINIMAP_BUILDING = 149

/**
 * Группа изображений миникарты «стена» (`GROUP_MINIMAP_WALL` = 150,
 * `image_group.h:150`).
 */
const val GROUP_MINIMAP_WALL = 150

/**
 * Группа изображений миникарты «акведук» (`GROUP_MINIMAP_AQUEDUCT` = 151,
 * `image_group.h:151`).
 */
const val GROUP_MINIMAP_AQUEDUCT = 151

/**
 * Группа изображений миникарты «чёрный» (`GROUP_MINIMAP_BLACK` = 152,
 * `image_group.h:152`).
 */
const val GROUP_MINIMAP_BLACK = 152

/**
 * Группа изображений фигуры «плавающие обломки 0» (`GROUP_FIGURE_FLOTSAM_0` = 153,
 * `image_group.h:153`).
 */
const val GROUP_FIGURE_FLOTSAM_0 = 153

/**
 * Группа изображений фигуры «плавающие обломки 1» (`GROUP_FIGURE_FLOTSAM_1` = 154,
 * `image_group.h:154`).
 */
const val GROUP_FIGURE_FLOTSAM_1 = 154

/**
 * Группа изображений фигуры «плавающие обломки 2» (`GROUP_FIGURE_FLOTSAM_2` = 155,
 * `image_group.h:155`).
 */
const val GROUP_FIGURE_FLOTSAM_2 = 155

/**
 * Группа изображений фигуры «плавающие обломки 3» (`GROUP_FIGURE_FLOTSAM_3` = 156,
 * `image_group.h:156`).
 */
const val GROUP_FIGURE_FLOTSAM_3 = 156

/**
 * Группа изображений «столбец графика населения» (`GROUP_POPULATION_GRAPH_BAR` = 157,
 * `image_group.h:157`).
 */
const val GROUP_POPULATION_GRAPH_BAR = 157

/**
 * Группа изображений «маркер списка» (`GROUP_BULLET` = 158, `image_group.h:158`).
 */
const val GROUP_BULLET = 158

/**
 * Группа изображений «изображения сообщений» (`GROUP_MESSAGE_IMAGES` = 159,
 * `image_group.h:159`).
 */
const val GROUP_MESSAGE_IMAGES = 159

/**
 * Группа изображений «фон победы» (`GROUP_WIN_GAME_BACKGROUND` = 160,
 * `image_group.h:160`).
 */
const val GROUP_WIN_GAME_BACKGROUND = 160

/**
 * Группа изображений «конфигурация» (`GROUP_CONFIG` = 161, `image_group.h:161`).
 */
const val GROUP_CONFIG = 161

/**
 * Группа изображений «логотип» (`GROUP_LOGO` = 162, `image_group.h:162`).
 */
const val GROUP_LOGO = 162

/**
 * Группа изображений фигуры «лев» (`GROUP_FIGURE_LION` = 163, `image_group.h:163`).
 */
const val GROUP_FIGURE_LION = 163

/**
 * Группа изображений здания «мост» (`GROUP_BUILDING_BRIDGE` = 164,
 * `image_group.h:164`).
 */
const val GROUP_BUILDING_BRIDGE = 164

/**
 * Группа изображений фигуры «корабль» (`GROUP_FIGURE_SHIP` = 165, `image_group.h:165`).
 */
const val GROUP_FIGURE_SHIP = 165

/**
 * Группа изображений здания «казармы» (`GROUP_BUILDING_BARRACKS` = 166,
 * `image_group.h:166`).
 */
const val GROUP_BUILDING_BARRACKS = 166

/**
 * Группа изображений здания «док 2» (`GROUP_BUILDING_DOCK_2` = 168,
 * `image_group.h:167`).
 */
const val GROUP_BUILDING_DOCK_2 = 168

/**
 * Группа изображений здания «док 3» (`GROUP_BUILDING_DOCK_3` = 169,
 * `image_group.h:168`).
 */
const val GROUP_BUILDING_DOCK_3 = 169

/**
 * Группа изображений здания «док 4» (`GROUP_BUILDING_DOCK_4` = 170,
 * `image_group.h:169`).
 */
const val GROUP_BUILDING_DOCK_4 = 170

/**
 * Группа изображений здания «докеры» (`GROUP_BUILDING_DOCK_DOCKERS` = 171,
 * `image_group.h:170`).
 */
const val GROUP_BUILDING_DOCK_DOCKERS = 171

/**
 * Группа изображений «панели империи» (`GROUP_EMPIRE_PANELS` = 172,
 * `image_group.h:171`).
 */
const val GROUP_EMPIRE_PANELS = 172

/**
 * Группа изображений «ресурсы империи» (`GROUP_EMPIRE_RESOURCES` = 173,
 * `image_group.h:172`).
 */
const val GROUP_EMPIRE_RESOURCES = 173

/**
 * Группа изображений «город империи» (`GROUP_EMPIRE_CITY` = 174, `image_group.h:173`).
 */
const val GROUP_EMPIRE_CITY = 174

/**
 * Группа изображений «торговля города империи» (`GROUP_EMPIRE_CITY_TRADE` = 175,
 * `image_group.h:174`).
 */
const val GROUP_EMPIRE_CITY_TRADE = 175

/**
 * Группа изображений «далёкий Рим (город империи)» (`GROUP_EMPIRE_CITY_DISTANT_ROMAN` =
 * 176, `image_group.h:175`).
 */
const val GROUP_EMPIRE_CITY_DISTANT_ROMAN = 176

/**
 * Группа изображений «тип торгового маршрута» (`GROUP_EMPIRE_TRADE_ROUTE_TYPE` = 179,
 * `image_group.h:176`).
 */
const val GROUP_EMPIRE_TRADE_ROUTE_TYPE = 179

/**
 * Группа изображений здания «дикое здание» (`GROUP_BUILDING_NATIVE` = 183,
 * `image_group.h:177`). +1 — случайный вариант hut'а.
 */
const val GROUP_BUILDING_NATIVE = 183

/**
 * Группа изображений здания «миссионерский пост» (`GROUP_BUILDING_MISSION_POST` = 184,
 * `image_group.h:178`).
 */
const val GROUP_BUILDING_MISSION_POST = 184

/**
 * Группа изображений здания «баня без воды» (`GROUP_BUILDING_BATHHOUSE_NO_WATER` = 185,
 * `image_group.h:179`).
 */
const val GROUP_BUILDING_BATHHOUSE_NO_WATER = 185

/**
 * Группа изображений «колонка рейтингов» (`GROUP_RATINGS_COLUMN` = 189,
 * `image_group.h:180`).
 */
const val GROUP_RATINGS_COLUMN = 189

/**
 * Группа изображений «крупные фигуры людей» (`GROUP_BIG_PEOPLE` = 190,
 * `image_group.h:181`).
 */
const val GROUP_BIG_PEOPLE = 190

/**
 * Группа изображений здания «театр (представление)» (`GROUP_BUILDING_THEATER_SHOW` =
 * 191, `image_group.h:182`).
 */
const val GROUP_BUILDING_THEATER_SHOW = 191

/**
 * Группа изображений здания «амфитеатр (представление)»
 * (`GROUP_BUILDING_AMPHITHEATER_SHOW` = 192, `image_group.h:183`).
 */
const val GROUP_BUILDING_AMPHITHEATER_SHOW = 192

/**
 * Группа изображений здания «колизей (представление)» (`GROUP_BUILDING_COLOSSEUM_SHOW`
 * = 193, `image_group.h:184`).
 */
const val GROUP_BUILDING_COLOSSEUM_SHOW = 193

/**
 * Группа изображений фигуры «часовой башни» (`GROUP_FIGURE_TOWER_SENTRY` = 194,
 * `image_group.h:185`).
 */
const val GROUP_FIGURE_TOWER_SENTRY = 194

/**
 * Группа изображений «фон рейтингов» (`GROUP_RATINGS_BACKGROUND` = 195,
 * `image_group.h:186`).
 */
const val GROUP_RATINGS_BACKGROUND = 195

/**
 * Группа изображений здания «акведук без воды» (`GROUP_BUILDING_AQUEDUCT_NO_WATER` =
 * 196, `image_group.h:187`).
 */
const val GROUP_BUILDING_AQUEDUCT_NO_WATER = 196

/**
 * Группа изображений «формации форта» (`GROUP_FORT_FORMATIONS` = 197,
 * `image_group.h:188`).
 */
const val GROUP_FORT_FORMATIONS = 197

/**
 * Группа изображений фигуры «летящий снаряд» (`GROUP_FIGURE_MISSILE` = 198,
 * `image_group.h:189`).
 */
const val GROUP_FIGURE_MISSILE = 198

/**
 * Группа изображений «кнопки советника сообщений» (`GROUP_MESSAGE_ADVISOR_BUTTONS` =
 * 199, `image_group.h:190`).
 */
const val GROUP_MESSAGE_ADVISOR_BUTTONS = 199

/**
 * Группа изображений фигуры «баллиста» (`GROUP_FIGURE_BALLISTA` = 200,
 * `image_group.h:191`).
 */
const val GROUP_FIGURE_BALLISTA = 200

/**
 * Группа изображений здания «военная академия» (`GROUP_BUILDING_MILITARY_ACADEMY` =
 * 201, `image_group.h:192`).
 */
const val GROUP_BUILDING_MILITARY_ACADEMY = 201

/**
 * Группа изображений здания «форт (дротчики)» (`GROUP_BUILDING_FORT_JAVELIN` = 202,
 * `image_group.h:193`).
 */
const val GROUP_BUILDING_FORT_JAVELIN = 202

/**
 * Группа изображений здания «форт (легионеры)» (`GROUP_BUILDING_FORT_LEGIONARY` = 204,
 * `image_group.h:194`).
 */
const val GROUP_BUILDING_FORT_LEGIONARY = 204

/**
 * Группа изображений здания «триумфальная арка» (`GROUP_BUILDING_TRIUMPHAL_ARCH` = 205,
 * `image_group.h:195`).
 */
const val GROUP_BUILDING_TRIUMPHAL_ARCH = 205

/**
 * Группа изображений фигуры «чайки» (`GROUP_FIGURE_SEAGULLS` = 206,
 * `image_group.h:196`).
 */
const val GROUP_FIGURE_SEAGULLS = 206

/**
 * Группа изображений местности «берег» (`GROUP_TERRAIN_WATER_SHORE` = 207,
 * `image_group.h:197`).
 */
const val GROUP_TERRAIN_WATER_SHORE = 207

/**
 * Группа изображений «кнопка с рамкой» (`GROUP_BORDERED_BUTTON` = 208,
 * `image_group.h:198`).
 */
const val GROUP_BORDERED_BUTTON = 208

/**
 * Группа изображений фигуры «посыльный» (`GROUP_FIGURE_DELIVERY_BOY` = 209,
 * `image_group.h:199`).
 */
const val GROUP_FIGURE_DELIVERY_BOY = 209

/**
 * Группа изображений здания «изящный рынок» (`GROUP_BUILDING_MARKET_FANCY` = 210,
 * `image_group.h:200`).
 */
const val GROUP_BUILDING_MARKET_FANCY = 210

/**
 * Группа изображений здания «изящная баня с водой»
 * (`GROUP_BUILDING_BATHHOUSE_FANCY_WATER` = 211, `image_group.h:201`).
 */
const val GROUP_BUILDING_BATHHOUSE_FANCY_WATER = 211

/**
 * Группа изображений здания «изящная баня без воды»
 * (`GROUP_BUILDING_BATHHOUSE_FANCY_NO_WATER` = 212, `image_group.h:202`).
 */
const val GROUP_BUILDING_BATHHOUSE_FANCY_NO_WATER = 212

/**
 * Группа изображений здания «ипподром (часть 1)» (`GROUP_BUILDING_HIPPODROME_1` = 213,
 * `image_group.h:203`).
 */
const val GROUP_BUILDING_HIPPODROME_1 = 213

/**
 * Группа изображений здания «ипподром (часть 2)» (`GROUP_BUILDING_HIPPODROME_2` = 214,
 * `image_group.h:204`).
 */
const val GROUP_BUILDING_HIPPODROME_2 = 214

/**
 * Группа изображений фигуры «колесничий» (`GROUP_FIGURE_CHARIOTEER` = 215,
 * `image_group.h:205`).
 */
const val GROUP_FIGURE_CHARIOTEER = 215

/**
 * Группа изображений местности «пандус доступа» (`GROUP_TERRAIN_ACCESS_RAMP` = 216,
 * `image_group.h:206`).
 */
const val GROUP_TERRAIN_ACCESS_RAMP = 216

/**
 * Группа изображений фигуры «лошадь ипподрома 1» (`GROUP_FIGURE_HIPPODROME_HORSE_1` =
 * 217, `image_group.h:207`).
 */
const val GROUP_FIGURE_HIPPODROME_HORSE_1 = 217

/**
 * Группа изображений фигуры «лошадь ипподрома 2» (`GROUP_FIGURE_HIPPODROME_HORSE_2` =
 * 218, `image_group.h:208`).
 */
const val GROUP_FIGURE_HIPPODROME_HORSE_2 = 218

/**
 * Группа изображений фигуры «колесница ипподрома 1» (`GROUP_FIGURE_HIPPODROME_CART_1` =
 * 219, `image_group.h:209`).
 */
const val GROUP_FIGURE_HIPPODROME_CART_1 = 219

/**
 * Группа изображений фигуры «колесница ипподрома 2» (`GROUP_FIGURE_HIPPODROME_CART_2` =
 * 220, `image_group.h:210`).
 */
const val GROUP_FIGURE_HIPPODROME_CART_2 = 220

/**
 * Группа изображений здания «изящный сенат» (`GROUP_BUILDING_SENATE_FANCY` = 221,
 * `image_group.h:211`).
 */
const val GROUP_BUILDING_SENATE_FANCY = 221

/**
 * Группа изображений «иконки форта» (`GROUP_FORT_ICONS` = 222, `image_group.h:212`).
 */
const val GROUP_FORT_ICONS = 222

/**
 * Группа изображений «чужой город» (`GROUP_EMPIRE_FOREIGN_CITY` = 223,
 * `image_group.h:213`).
 */
const val GROUP_EMPIRE_FOREIGN_CITY = 223

/**
 * Группа изображений «молния бога» (`GROUP_GOD_BOLT` = 225, `image_group.h:214`).
 */
const val GROUP_GOD_BOLT = 225

/**
 * Группа изображений фигуры «кораблекрушение» (`GROUP_FIGURE_SHIPWRECK` = 226,
 * `image_group.h:215`).
 */
const val GROUP_FIGURE_SHIPWRECK = 226

/**
 * Группа изображений «череп чумы» (`GROUP_PLAGUE_SKULL` = 227, `image_group.h:216`).
 */
const val GROUP_PLAGUE_SKULL = 227

/**
 * Группа изображений фигуры «врач-хирург» (`GROUP_FIGURE_DOCTOR_SURGEON` = 228,
 * `image_group.h:217`).
 */
const val GROUP_FIGURE_DOCTOR_SURGEON = 228

/**
 * Группа изображений фигуры «патриций» (`GROUP_FIGURE_PATRICIAN` = 229,
 * `image_group.h:218`).
 */
const val GROUP_FIGURE_PATRICIAN = 229

/**
 * Группа изображений фигуры «миссионер» (`GROUP_FIGURE_MISSIONARY` = 230,
 * `image_group.h:219`).
 */
const val GROUP_FIGURE_MISSIONARY = 230

/**
 * Группа изображений фигуры «учитель-библиотекарь» (`GROUP_FIGURE_TEACHER_LIBRARIAN` =
 * 231, `image_group.h:220`).
 */
const val GROUP_FIGURE_TEACHER_LIBRARIAN = 231

/**
 * Группа изображений фигуры «всадник форта» (`GROUP_FIGURE_FORT_MOUNTED` = 232,
 * `image_group.h:221`).
 */
const val GROUP_FIGURE_FORT_MOUNTED = 232

/**
 * Группа изображений фигуры «овца» (`GROUP_FIGURE_SHEEP` = 233, `image_group.h:222`).
 */
const val GROUP_FIGURE_SHEEP = 233

/**
 * Группа изображений фигуры «волк» (`GROUP_FIGURE_WOLF` = 234, `image_group.h:223`).
 */
const val GROUP_FIGURE_WOLF = 234

/**
 * Группа изображений фигуры «зебра» (`GROUP_FIGURE_ZEBRA` = 235, `image_group.h:224`).
 */
const val GROUP_FIGURE_ZEBRA = 235

/**
 * Группа изображений фигуры «легионер Цезаря» (`GROUP_FIGURE_CAESAR_LEGIONARY` = 236,
 * `image_group.h:225`).
 */
const val GROUP_FIGURE_CAESAR_LEGIONARY = 236

/**
 * Группа изображений фигуры «телега толкача (несколько еды)»
 * (`GROUP_FIGURE_CARTPUSHER_CART_MULTIPLE_FOOD` = 237, `image_group.h:226`).
 */
const val GROUP_FIGURE_CARTPUSHER_CART_MULTIPLE_FOOD = 237

/**
 * Группа изображений здания «флаг торгового центра» (`GROUP_BUILDING_TRADE_CENTER_FLAG`
 * = 238, `image_group.h:227`).
 */
const val GROUP_BUILDING_TRADE_CENTER_FLAG = 238

/**
 * Группа изображений местности «скалы» (`GROUP_TERRAIN_ROCK` = 239,
 * `image_group.h:228`).
 */
const val GROUP_TERRAIN_ROCK = 239

/**
 * Группа изображений местности «флаги входа/выхода» (`GROUP_TERRAIN_ENTRY_EXIT_FLAGS` =
 * 240, `image_group.h:229`).
 */
const val GROUP_TERRAIN_ENTRY_EXIT_FLAGS = 240

/**
 * Группа изображений фигуры «жердь стандарта форта» (`GROUP_FIGURE_FORT_STANDARD_POLE`
 * = 241, `image_group.h:230`).
 */
const val GROUP_FIGURE_FORT_STANDARD_POLE = 241

/**
 * Группа изображений фигуры «овца на обломках» (`GROUP_FIGURE_FLOTSAM_SHEEP` = 242,
 * `image_group.h:231`).
 */
const val GROUP_FIGURE_FLOTSAM_SHEEP = 242

/**
 * Группа изображений «количество товара (торговля)» (`GROUP_TRADE_AMOUNT` = 243,
 * `image_group.h:232`).
 */
const val GROUP_TRADE_AMOUNT = 243

/**
 * Группа изображений «фон выбора миссии» (`GROUP_SELECT_MISSION_BACKGROUND` = 244,
 * `image_group.h:233`).
 */
const val GROUP_SELECT_MISSION_BACKGROUND = 244

/**
 * Группа изображений «выбор миссии» (`GROUP_SELECT_MISSION` = 245,
 * `image_group.h:234`).
 */
const val GROUP_SELECT_MISSION = 245

/**
 * Группа изображений «фон CCK (сценарии)» (`GROUP_CCK_BACKGROUND` = 246,
 * `image_group.h:235`).
 */
const val GROUP_CCK_BACKGROUND = 246

/**
 * Группа изображений «изображение сценария» (`GROUP_SCENARIO_IMAGE` = 247,
 * `image_group.h:236`).
 */
const val GROUP_SCENARIO_IMAGE = 247

/**
 * Группа изображений здания «ворота» (`GROUP_BUILDING_GATEHOUSE` = 248,
 * `image_group.h:237`).
 */
const val GROUP_BUILDING_GATEHOUSE = 248

/**
 * Группа изображений фигуры «телега толкача (несколько ресурсов)»
 * (`GROUP_FIGURE_CARTPUSHER_CART_MULTIPLE_RESOURCE` = 250, `image_group.h:238`).
 */
const val GROUP_FIGURE_CARTPUSHER_CART_MULTIPLE_RESOURCE = 250

/**
 * Группа изображений «экран загрузки» (`GROUP_LOADING_SCREEN` = 251,
 * `image_group.h:239`).
 */
const val GROUP_LOADING_SCREEN = 251

/**
 * Группа изображений «фон интермеццо» (`GROUP_INTERMEZZO_BACKGROUND` = 252,
 * `image_group.h:240`).
 */
const val GROUP_INTERMEZZO_BACKGROUND = 252

/**
 * Группа изображений «оконные панели (пустыня)» (`GROUP_PANEL_WINDOWS_DESERT` = 253,
 * `image_group.h:241`).
 */
const val GROUP_PANEL_WINDOWS_DESERT = 253

/**
 * Группа изображений «кнопка выбора миссии» (`GROUP_SELECT_MISSION_BUTTON` = 254,
 * `image_group.h:242`).
 */
const val GROUP_SELECT_MISSION_BUTTON = 254
