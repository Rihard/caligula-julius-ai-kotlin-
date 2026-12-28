package com.bsl90.exp.julius.core

/**
 * Изображение — порт структуры `image` из `core/image.h`.
 *
 * ЗАГЛУШКА: оставлены только поля, используемые `buildingAnimationOffset`
 * (`animationSpeedId`, `animationCanReverse`, `numAnimationSprites`);
 * полный набор полей C-структуры будет добавлен при переносе модуля image.
 */
data class Image(
    /** int animation_speed_id — идентификатор скорости анимации. */
    val animationSpeedId: Int = 0,

    /** int animation_can_reverse — может ли анимация идти в обратную сторону. */
    val animationCanReverse: Int = 0,

    /** int num_animation_sprites — число кадров анимации. */
    val numAnimationSprites: Int = 0,
)


/**
 * Менеджер изображений — порт `image_get` из `core/image.h`.
 *
 * ЗАГЛУШКА: возвращает изображение с нулевыми параметрами анимации для
 * любого идентификатора; настоящий загрузчик изображений будет добавлен
 * при переносе модуля image.
 */
object ImageManager {

    /** const image *image_get(int id) */
    fun imageGet(id: Int): Image = Image()
}

/**
 * Базовый image id группы (`image_group`) — **заглушка**.
 *
 * Точный перенос: `core/image.c` возвращает базовый image id группы по
 * константе `GROUP_BUILDING_*` (функция `image_group` из `core/image.h:79`).
 *
 * Заглушка: реализация `core/image.c` ещё не перенесена. Последствие: все
 * image id в `building/construction_building.c` равны 0, а арифметика
 * `+1`/`+2`/`+4` по image id бессмысленна до переноса `core/image.c`.
 *
 * @param group Константа группы (`GROUP_BUILDING_*`)
 * @return Базовый image id группы (пока 0)
 */
fun imageGroup(group: Int): Int = 0

/**
 * Константы групп изображений зданий (`GROUP_BUILDING_*` из
 * `core/image_group.h`) — только те, что использует
 * `building/construction_building.c`.
 */

/** GROUP_BUILDING_TOWER = 17 — группа изображений башни. */
const val GROUP_BUILDING_TOWER = 17

/** GROUP_BUILDING_MARKET = 22 — группа изображений рынка. */
const val GROUP_BUILDING_MARKET = 22

/** GROUP_BUILDING_WELL = 23 — группа изображений колодца. */
const val GROUP_BUILDING_WELL = 23

/** GROUP_BUILDING_RESERVOIR = 25 — группа изображений резервуара. */
const val GROUP_BUILDING_RESERVOIR = 25

/** GROUP_BUILDING_HOUSE_TENT = 26 — группа изображений дома-палатки (small/large tent). */
const val GROUP_BUILDING_HOUSE_TENT = 26

/** GROUP_BUILDING_HOUSE_SHACK = 27 — группа изображений дома-хижины (small/large shack). */
const val GROUP_BUILDING_HOUSE_SHACK = 27

/** GROUP_BUILDING_HOUSE_HOVEL = 28 — группа изображений дома-избушки (small/large hovel). */
const val GROUP_BUILDING_HOUSE_HOVEL = 28

/** GROUP_BUILDING_HOUSE_CASA = 29 — группа изображений дома-casa (small/large casa). */
const val GROUP_BUILDING_HOUSE_CASA = 29

/** GROUP_BUILDING_HOUSE_INSULA_1 = 30 — группа изображений инсулы 1 (small/medium insula). */
const val GROUP_BUILDING_HOUSE_INSULA_1 = 30

/** GROUP_BUILDING_HOUSE_INSULA_2 = 31 — группа изображений инсулы 2 (large/grand insula). */
const val GROUP_BUILDING_HOUSE_INSULA_2 = 31

/** GROUP_BUILDING_HOUSE_VILLA_1 = 32 — группа изображений виллы 1 (small/medium villa). */
const val GROUP_BUILDING_HOUSE_VILLA_1 = 32

/** GROUP_BUILDING_HOUSE_VILLA_2 = 33 — группа изображений виллы 2 (large/grand villa). */
const val GROUP_BUILDING_HOUSE_VILLA_2 = 33

/** GROUP_BUILDING_HOUSE_PALACE_1 = 34 — группа изображений дворца 1 (small/medium palace). */
const val GROUP_BUILDING_HOUSE_PALACE_1 = 34

/** GROUP_BUILDING_HOUSE_PALACE_2 = 35 — группа изображений дворца 2 (large/luxury palace). */
const val GROUP_BUILDING_HOUSE_PALACE_2 = 35

/** GROUP_BUILDING_HOUSE_VACANT_LOT = 36 — группа изображений пустого участка под дом. */
const val GROUP_BUILDING_HOUSE_VACANT_LOT = 36

/** GROUP_BUILDING_MARBLE_QUARRY = 38 — группа изображений мраморного карьера. */
const val GROUP_BUILDING_MARBLE_QUARRY = 38

/** GROUP_BUILDING_IRON_MINE = 39 — группа изображений железной шахты. */
const val GROUP_BUILDING_IRON_MINE = 39

/** GROUP_BUILDING_CLAY_PIT = 40 — группа изображений глиняного карьера. */
const val GROUP_BUILDING_CLAY_PIT = 40

/** GROUP_BUILDING_SCHOOL = 41 — группа изображений школы. */
const val GROUP_BUILDING_SCHOOL = 41

/** GROUP_BUILDING_LIBRARY = 42 — группа изображений библиотеки. */
const val GROUP_BUILDING_LIBRARY = 42

/** GROUP_BUILDING_ACADEMY = 43 — группа изображений академии. */
const val GROUP_BUILDING_ACADEMY = 43

/** GROUP_BUILDING_WINE_WORKSHOP = 44 — группа изображений винокуренной мастерской. */
const val GROUP_BUILDING_WINE_WORKSHOP = 44

/** GROUP_BUILDING_AMPHITHEATER = 45 — группа изображений амфитеатра. */
const val GROUP_BUILDING_AMPHITHEATER = 45

/** GROUP_BUILDING_THEATER = 46 — группа изображений театра. */
const val GROUP_BUILDING_THEATER = 46

/** GROUP_BUILDING_COLOSSEUM = 48 — группа изображений колизея. */
const val GROUP_BUILDING_COLOSSEUM = 48

/** GROUP_BUILDING_GLADIATOR_SCHOOL = 49 — группа изображений школы гладиаторов. */
const val GROUP_BUILDING_GLADIATOR_SCHOOL = 49

/** GROUP_BUILDING_LION_HOUSE = 50 — группа изображений львовника. */
const val GROUP_BUILDING_LION_HOUSE = 50

/** GROUP_BUILDING_ACTOR_COLONY = 51 — группа изображений колонии актёров. */
const val GROUP_BUILDING_ACTOR_COLONY = 51

/** GROUP_BUILDING_CHARIOT_MAKER = 52 — группа изображений мастерской колесниц. */
const val GROUP_BUILDING_CHARIOT_MAKER = 52

/** GROUP_BUILDING_FOUNTAIN_1 = 54 — группа изображений фонтана. */
const val GROUP_BUILDING_FOUNTAIN_1 = 54

/** GROUP_BUILDING_STATUE = 61 — группа изображений статуи (small/medium/large). */
const val GROUP_BUILDING_STATUE = 61

/** GROUP_BUILDING_SENATE = 62 — группа изображений сената. */
const val GROUP_BUILDING_SENATE = 62

/** GROUP_BUILDING_FORUM = 63 — группа изображений форума. */
const val GROUP_BUILDING_FORUM = 63

/** GROUP_BUILDING_PREFECTURE = 64 — группа изображений префектуры. */
const val GROUP_BUILDING_PREFECTURE = 64

/** GROUP_BUILDING_TIMBER_YARD = 65 — группа изображений лесопильни. */
const val GROUP_BUILDING_TIMBER_YARD = 65

/** GROUP_BUILDING_FORT = 66 — группа изображений форта (+1 — parade ground). */
const val GROUP_BUILDING_FORT = 66

/** GROUP_BUILDING_BARBER = 67 — группа изображений парикмахерской. */
const val GROUP_BUILDING_BARBER = 67

/** GROUP_BUILDING_DOCTOR = 68 — группа изображений врача. */
const val GROUP_BUILDING_DOCTOR = 68

/** GROUP_BUILDING_BATHHOUSE_WATER = 69 (`core/image_group.h:73`) — группа изображений бани с водой. */
const val GROUP_BUILDING_BATHHOUSE_WATER = 69

/** GROUP_BUILDING_HOSPITAL = 70 — группа изображений госпиталя. */
const val GROUP_BUILDING_HOSPITAL = 70

/** GROUP_BUILDING_TEMPLE_CERES = 71 — группа изображений храма Цереры (+1 — large). */
const val GROUP_BUILDING_TEMPLE_CERES = 71

/** GROUP_BUILDING_TEMPLE_NEPTUNE = 72 — группа изображений храма Нептуна (+1 — large). */
const val GROUP_BUILDING_TEMPLE_NEPTUNE = 72

/** GROUP_BUILDING_TEMPLE_MERCURY = 73 — группа изображений храма Меркурия (+1 — large). */
const val GROUP_BUILDING_TEMPLE_MERCURY = 73

/** GROUP_BUILDING_TEMPLE_MARS = 74 — группа изображений храма Марса (+1 — large). */
const val GROUP_BUILDING_TEMPLE_MARS = 74

/** GROUP_BUILDING_TEMPLE_VENUS = 75 — группа изображений храма Венеры (+1 — large). */
const val GROUP_BUILDING_TEMPLE_VENUS = 75

/** GROUP_BUILDING_ORACLE = 76 — группа изображений оракула. */
const val GROUP_BUILDING_ORACLE = 76

/** GROUP_BUILDING_SHIPYARD = 77 — группа изображений верфи. */
const val GROUP_BUILDING_SHIPYARD = 77

/** GROUP_BUILDING_DOCK_1 = 78 — группа изображений дока (вариант 1). */
const val GROUP_BUILDING_DOCK_1 = 78

/** GROUP_BUILDING_WHARF = 79 — группа изображений причала. */
const val GROUP_BUILDING_WHARF = 79

/** GROUP_BUILDING_ENGINEERS_POST = 81 — группа изображений инженеров. */
const val GROUP_BUILDING_ENGINEERS_POST = 81

/** GROUP_BUILDING_WAREHOUSE = 82 — группа изображений склада (главный тайл). */
const val GROUP_BUILDING_WAREHOUSE = 82

/** GROUP_BUILDING_WAREHOUSE_STORAGE_EMPTY = 83 — группа изображений пустой ячейки склада. */
const val GROUP_BUILDING_WAREHOUSE_STORAGE_EMPTY = 83

/** GROUP_BUILDING_WAREHOUSE_STORAGE_FILLED = 84 — группа изображений заполненной ячейки склада. */
const val GROUP_BUILDING_WAREHOUSE_STORAGE_FILLED = 84

/** GROUP_BUILDING_GOVERNORS_HOUSE = 85 — группа изображений дома наместника. */
const val GROUP_BUILDING_GOVERNORS_HOUSE = 85

/** GROUP_BUILDING_GOVERNORS_VILLA = 86 — группа изображений виллы наместника. */
const val GROUP_BUILDING_GOVERNORS_VILLA = 86

/** GROUP_BUILDING_GOVERNORS_PALACE = 87 — группа изображений дворца наместника. */
const val GROUP_BUILDING_GOVERNORS_PALACE = 87

/** GROUP_BUILDING_GRANARY = 99 — группа изображений зернохранилища. */
const val GROUP_BUILDING_GRANARY = 99

/** GROUP_BUILDING_FARM_CROPS = 100 — группа изображений фермерских угодий (+5 на культуру). */
const val GROUP_BUILDING_FARM_CROPS = 100

/** GROUP_TERRAIN_RUBBLE_TENT = 119 — группа изображений руин палаток (разрушенный дом-палатка). */
const val GROUP_TERRAIN_RUBBLE_TENT = 119

/** GROUP_TERRAIN_RUBBLE_GENERAL = 120 — группа изображений обычных руин (+9 × вариант 0..3). */
const val GROUP_TERRAIN_RUBBLE_GENERAL = 120

/** GROUP_BUILDING_OIL_WORKSHOP = 122 — группа изображений маслобойни. */
const val GROUP_BUILDING_OIL_WORKSHOP = 122

/** GROUP_BUILDING_WEAPONS_WORKSHOP = 123 — группа изображений оружейной мастерской. */
const val GROUP_BUILDING_WEAPONS_WORKSHOP = 123

/** GROUP_BUILDING_FURNITURE_WORKSHOP = 124 — группа изображений мебельной мастерской. */
const val GROUP_BUILDING_FURNITURE_WORKSHOP = 124

/** GROUP_BUILDING_POTTERY_WORKSHOP = 125 — группа изображений гончарной мастерской. */
const val GROUP_BUILDING_POTTERY_WORKSHOP = 125

/** GROUP_BUILDING_BARRACKS = 166 — группа изображений казарм. */
const val GROUP_BUILDING_BARRACKS = 166

/** GROUP_BUILDING_DOCK_2 = 168 — группа изображений дока (вариант 2). */
const val GROUP_BUILDING_DOCK_2 = 168

/** GROUP_BUILDING_DOCK_3 = 169 — группа изображений дока (вариант 3). */
const val GROUP_BUILDING_DOCK_3 = 169

/** GROUP_BUILDING_DOCK_4 = 170 — группа изображений дока (вариант 4). */
const val GROUP_BUILDING_DOCK_4 = 170

/** GROUP_BUILDING_NATIVE = 183 — группа изображений дикого здания (+1 — случайный вариант hut'а). */
const val GROUP_BUILDING_NATIVE = 183

/** GROUP_BUILDING_MISSION_POST = 184 — группа изображений миссионерского поста. */
const val GROUP_BUILDING_MISSION_POST = 184

/** GROUP_BUILDING_BATHHOUSE_NO_WATER = 185 — группа изображений бани без воды. */
const val GROUP_BUILDING_BATHHOUSE_NO_WATER = 185

/** GROUP_BUILDING_MILITARY_ACADEMY = 201 — группа изображений военной академии. */
const val GROUP_BUILDING_MILITARY_ACADEMY = 201

/** GROUP_BUILDING_TRIUMPHAL_ARCH = 205 — группа изображений триумфальной арки. */
const val GROUP_BUILDING_TRIUMPHAL_ARCH = 205

/** GROUP_BUILDING_MARKET_FANCY = 210 (`core/image_group.h:200`) — группа изображений изящного рынка. */
const val GROUP_BUILDING_MARKET_FANCY = 210

/** GROUP_BUILDING_BATHHOUSE_FANCY_WATER = 211 (`core/image_group.h:201`) — группа изображений изящной бани с водой. */
const val GROUP_BUILDING_BATHHOUSE_FANCY_WATER = 211

/** GROUP_BUILDING_BATHHOUSE_FANCY_NO_WATER = 212 (`core/image_group.h:202`) — группа изображений изящной бани без воды. */
const val GROUP_BUILDING_BATHHOUSE_FANCY_NO_WATER = 212

/** GROUP_BUILDING_HIPPODROME_1 = 213 — группа изображений ипподрома (часть 1). */
const val GROUP_BUILDING_HIPPODROME_1 = 213

/** GROUP_BUILDING_HIPPODROME_2 = 214 — группа изображений ипподрома (часть 2). */
const val GROUP_BUILDING_HIPPODROME_2 = 214

/** GROUP_BUILDING_SENATE_FANCY = 221 (`core/image_group.h:211`) — группа изображений изящного сената. */
const val GROUP_BUILDING_SENATE_FANCY = 221