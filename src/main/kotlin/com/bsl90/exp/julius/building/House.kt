package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_CASA
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_HOVEL
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_INSULA_1
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_INSULA_2
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_PALACE_1
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_PALACE_2
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_SHACK
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_TENT
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_VACANT_LOT
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_VILLA_1
import com.bsl90.exp.julius.core.GROUP_BUILDING_HOUSE_VILLA_2
import com.bsl90.exp.julius.core.imageGroup
import com.bsl90.exp.julius.game.gameUndoDisable
import com.bsl90.exp.julius.map.GRID_SIZE
import com.bsl90.exp.julius.map.TERRAIN_BUILDING
import com.bsl90.exp.julius.map.TERRAIN_GARDEN
import com.bsl90.exp.julius.map.TERRAIN_NOT_CLEAR
import com.bsl90.exp.julius.map.mapBuildingAt
import com.bsl90.exp.julius.map.mapBuildingTilesAdd
import com.bsl90.exp.julius.map.mapBuildingTilesRemove
import com.bsl90.exp.julius.map.mapGridOffset
import com.bsl90.exp.julius.map.mapGridOffsetToX
import com.bsl90.exp.julius.map.mapGridOffsetToY
import com.bsl90.exp.julius.map.mapGridSize
import com.bsl90.exp.julius.map.mapImageSet
import com.bsl90.exp.julius.map.mapRandomGet
import com.bsl90.exp.julius.map.mapTerrainIs

/**
 * Дома — полный порт `building/house.c` (+ `building/house.h`).
 *
 * Ядро жизни домов: смена типа дома с пересчётом изображения и тайлов карты
 * ([buildingHouseChangeTo]), перевод в пустой участок
 * ([buildingHouseChangeToVacantLot]), слияние 4 одинаковых домов в один
 * ([buildingHouseMerge]), проверка места для расширения по 4 направлениям
 * ([buildingHouseCanExpand]), расширение medium-уровней до large-уровней
 * ([buildingHouseExpandToLargeInsula]/[buildingHouseExpandToLargeVilla]/
 * [buildingHouseExpandToLargePalace]), деградация large-уровней с разбиением
 * на части ([buildingHouseDevolveFromLargeInsula]/
 * [buildingHouseDevolveFromLargeVilla]/[buildingHouseDevolveFromLargePalace])
 * и восстановление повреждённого `grid_offset` дома по карте
 * ([buildingHouseCheckForCorruption]).
 *
 * Файл построен в порядке C-источника: таблицы и [MergeData] → публичные и
 * приватные функции вперемешку, как в `house.c`.
 */

/**
 * Число направлений расширения (`MAX_DIR` из `building/house.c:13`).
 *
 * В C это `#define MAX_DIR 4` — граница циклов по направлениям
 * [EXPAND_DIRECTION_DELTA] в [buildingHouseCanExpand].
 */
private const val MAX_DIR = 4

/**
 * Уровень дома large-insula (`HOUSE_LARGE_INSULA` из enum `house_level`,
 * `building/type.h:135–156`).
 *
 * Значение 10; дублирует приватную константу того же имени в
 * `HousePopulation.kt` (там она приватная — импортировать нельзя).
 */
private const val HOUSE_LARGE_INSULA = 10

/**
 * Уровень дома large-villa (`HOUSE_LARGE_VILLA` из enum `house_level`,
 * `building/type.h:135–156`).
 *
 * Значение 14.
 */
private const val HOUSE_LARGE_VILLA = 14

/**
 * Уровень дома large-palace (`HOUSE_LARGE_PALACE` из enum `house_level`,
 * `building/type.h:135–156`).
 *
 * Значение 18.
 */
private const val HOUSE_LARGE_PALACE = 18

/**
 * Уровень дома medium-insula (`HOUSE_MEDIUM_INSULA` из enum `house_level`,
 * `building/type.h:135–156`).
 *
 * Значение 9 — уровень, а не тип здания: используется как аргумент
 * [houseImageGroup] при создании новых частей в
 * [buildingHouseDevolveFromLargeVilla]/[buildingHouseDevolveFromLargePalace].
 * Не путать с типом [BuildingType.HOUSE_MEDIUM_INSULA] (значение 19).
 */
private const val HOUSE_MEDIUM_INSULA = 9

/**
 * Смещения тайлов дома вокруг базовой клетки (`HOUSE_TILE_OFFSETS` из
 * `building/house.c:17–21`).
 *
 * C-таблица в форме макроса `OFFSET(x, y) = x + GRID_SIZE·y`
 * (`building/house.c:15`), раскрытого при переносе:
 * 4 смещения 2×2, затем 5 свободных клеток 3×3 (базовая уже занята) и
 * 7 свободных клеток 4×4.
 */
private val HOUSE_TILE_OFFSETS = intArrayOf(
    0, 1, 162, 163, // 2x2: OFFSET(0,0), OFFSET(1,0), OFFSET(0,1), OFFSET(1,1)
    2, 164, 326, 325, 324, // 3x3: OFFSET(2,0), OFFSET(2,1), OFFSET(2,2), OFFSET(1,2), OFFSET(0,2)
    3, 165, 327, 489, 488, 487, 486 // 4x4: OFFSET(3,0), OFFSET(3,1), OFFSET(3,2), OFFSET(3,3), OFFSET(2,3), OFFSET(1,3), OFFSET(0,3)
)

/**
 * Запись таблицы [HOUSE_IMAGE] (`building/house.c:23–26`) — группа, смещение
 * и число вариантов изображения дома данного уровня.
 *
 * @property group Группа изображений (`GROUP_BUILDING_HOUSE_*`)
 * @property offset Смещение внутри группы (0 или 2 для small/large-вариантов, 0 или 1 для villa/palace)
 * @property numTypes Число вариантов изображения (2 или 1)
 */
private data class HouseImageEntry(val group: Int, val offset: Int, val numTypes: Int)

/**
 * Изображения домов по уровням (`HOUSE_IMAGE[20]` из `building/house.c:27–38`).
 *
 * Индекс — уровень дома (`subtype.house_level` = `type − HOUSE_VACANT_LOT`,
 * 0..19): пары small/large для каждого уровня от палатки до дворца.
 */
private val HOUSE_IMAGE = arrayOf(
    HouseImageEntry(GROUP_BUILDING_HOUSE_TENT, 0, 2), HouseImageEntry(GROUP_BUILDING_HOUSE_TENT, 2, 2),
    HouseImageEntry(GROUP_BUILDING_HOUSE_SHACK, 0, 2), HouseImageEntry(GROUP_BUILDING_HOUSE_SHACK, 2, 2),
    HouseImageEntry(GROUP_BUILDING_HOUSE_HOVEL, 0, 2), HouseImageEntry(GROUP_BUILDING_HOUSE_HOVEL, 2, 2),
    HouseImageEntry(GROUP_BUILDING_HOUSE_CASA, 0, 2), HouseImageEntry(GROUP_BUILDING_HOUSE_CASA, 2, 2),
    HouseImageEntry(GROUP_BUILDING_HOUSE_INSULA_1, 0, 2), HouseImageEntry(GROUP_BUILDING_HOUSE_INSULA_1, 2, 2),
    HouseImageEntry(GROUP_BUILDING_HOUSE_INSULA_2, 0, 2), HouseImageEntry(GROUP_BUILDING_HOUSE_INSULA_2, 2, 2),
    HouseImageEntry(GROUP_BUILDING_HOUSE_VILLA_1, 0, 2), HouseImageEntry(GROUP_BUILDING_HOUSE_VILLA_1, 2, 2),
    HouseImageEntry(GROUP_BUILDING_HOUSE_VILLA_2, 0, 1), HouseImageEntry(GROUP_BUILDING_HOUSE_VILLA_2, 1, 1),
    HouseImageEntry(GROUP_BUILDING_HOUSE_PALACE_1, 0, 1), HouseImageEntry(GROUP_BUILDING_HOUSE_PALACE_1, 1, 1),
    HouseImageEntry(GROUP_BUILDING_HOUSE_PALACE_2, 0, 1), HouseImageEntry(GROUP_BUILDING_HOUSE_PALACE_2, 1, 1)
)

/**
 * Запись таблицы [EXPAND_DIRECTION_DELTA] (`building/house.c:40–43`) —
 * смещение базовой клетки направления и его стартовое сеточное смещение.
 *
 * @property x Смещение X базовой клетки направления
 * @property y Смещение Y базовой клетки направления
 * @property offset Сеточное смещение направления (для базовой клетки 0,0 — 0)
 */
private data class ExpandDirectionDelta(val x: Int, val y: Int, val offset: Int)

/**
 * Дельты 4 направлений расширения (`EXPAND_DIRECTION_DELTA[MAX_DIR]` из
 * `building/house.c:44`): `{0, 0, 0}, {-1, -1, -GRID_SIZE - 1},
 * {-1, 0, -1}, {0, -1, -GRID_SIZE}`.
 */
private val EXPAND_DIRECTION_DELTA = arrayOf(
    ExpandDirectionDelta(0, 0, 0),
    ExpandDirectionDelta(-1, -1, -GRID_SIZE - 1),
    ExpandDirectionDelta(-1, 0, -1),
    ExpandDirectionDelta(0, -1, -GRID_SIZE)
)

/**
 * Буфер слияния (`merge_data` из `building/house.c:46–51`) — C-static-структура.
 *
 * Мутируется [prepareForMerge] (накопление населения и инвентаря поглощённых
 * домов) и читается [merge] и expand-функциями; [split] использует
 * `x`/`y` как базовую клетку. Файловое мутабельное состояние: один объект
 * зеркалит одну C-структуру, поля мутируются на месте. `prepareForMerge`
 * обязателен перед каждым чтением `inventory`/`population`.
 *
 * @property x Базовая клетка X (устанавливается перед слиянием/расширением)
 * @property y Базовая клетка Y
 * @property inventory Накопленный инвентарь поглощённых домов
 * @property population Накопленное население поглощённых домов
 */
private data class MergeData(
    var x: Int = 0,
    var y: Int = 0,
    val inventory: IntArray = IntArray(INVENTORY_MAX),
    var population: Int = 0
)

/** Единственный экземпляр буфера слияния — C-static `merge_data`. */
private val mergeData = MergeData()

/**
 * Меняет тип дома и пересчитывает его изображение и тайлы карты
 * (`building_house_change_to`, `building/house.c:53–68`).
 *
 * `subtype.house_level = type − BUILDING_HOUSE_VACANT_LOT`; `image_id` —
 * группа + смещение/вариант по таблице [HOUSE_IMAGE] уровня: для неслитого
 * дома — `offset + (map_random_get(grid_offset) & (num_types − 1))`, для
 * слитого — `+4` и ещё `+1`, если `offset != 0`.
 *
 * @param house Дом
 * @param type Новый тип дома
 */
fun buildingHouseChangeTo(house: Building, type: BuildingType) {
    house.type = type
    house.subtypeHouseLevel = house.type.value - BuildingType.HOUSE_VACANT_LOT.value
    var imageId = imageGroup(HOUSE_IMAGE[house.subtypeHouseLevel].group)
    if (house.houseIsMerged != 0) {
        imageId += 4
        if (HOUSE_IMAGE[house.subtypeHouseLevel].offset != 0) {
            imageId += 1
        }
    } else {
        imageId += HOUSE_IMAGE[house.subtypeHouseLevel].offset
        imageId += mapRandomGet(house.gridOffset) and (HOUSE_IMAGE[house.subtypeHouseLevel].numTypes - 1)
    }
    mapBuildingTilesAdd(house.id, house.x, house.y, house.size, imageId, TERRAIN_BUILDING)
}

/**
 * Создаёт пустой участок в точке `(x, y)` (`create_vacant_lot`,
 * `building/house.c:70–76`).
 *
 * @param x Координата X
 * @param y Координата Y
 * @param imageId Изображение участка
 */
private fun createVacantLot(x: Int, y: Int, imageId: Int) {
    val b = buildingCreate(BuildingType.HOUSE_VACANT_LOT, x, y)
    b.housePopulation = 0
    b.distanceFromEntry = 0
    mapBuildingTilesAdd(b.id, b.x, b.y, 1, imageId, TERRAIN_BUILDING)
}

/**
 * Переводит дом в пустой участок (`building_house_change_to_vacant_lot`,
 * `building/house.c:78–95`).
 *
 * `type = HOUSE_VACANT_LOT`, `subtype.house_level = 0`,
 * `image_id = imageGroup(GROUP_BUILDING_HOUSE_VACANT_LOT)`. Для слитого дома
 * (2×2): тайлы удалены, дом сжат до 1×1 в своей клетке и созданы три новых
 * пустых участка в точках `(x+1, y)`, `(x, y+1)`, `(x+1, y+1)`. Для неслитого
 * — изображение ячейки заменено через [mapImageSet].
 *
 * @param house Дом
 */
fun buildingHouseChangeToVacantLot(house: Building) {
    house.type = BuildingType.HOUSE_VACANT_LOT
    house.subtypeHouseLevel = house.type.value - BuildingType.HOUSE_VACANT_LOT.value
    val imageId = imageGroup(GROUP_BUILDING_HOUSE_VACANT_LOT)
    if (house.houseIsMerged != 0) {
        mapBuildingTilesRemove(house.id, house.x, house.y)
        house.houseIsMerged = 0
        house.size = 1
        house.houseSize = 1
        mapBuildingTilesAdd(house.id, house.x, house.y, 1, imageId, TERRAIN_BUILDING)

        createVacantLot(house.x + 1, house.y, imageId)
        createVacantLot(house.x, house.y + 1, imageId)
        createVacantLot(house.x + 1, house.y + 1, imageId)
    } else {
        mapImageSet(house.gridOffset, imageId)
    }
}

/**
 * Готовит буфер слияния: обнуляет его и поглощает чужие дома вокруг
 * (`prepare_for_merge`, `building/house.c:97–118`).
 *
 * Для каждого тайла [HOUSE_TILE_OFFSETS] вокруг `mergeData.x/y` в состоянии
 * [TERRAIN_BUILDING]: если тайл занят чужим домом (`id != buildingId`) с
 * `houseSize != 0` — его население и инвентарь добавлены к [mergeData],
 * `housePopulation` обнулён, дом переведён в `DELETED_BY_GAME`.
 *
 * Расхождение с C: нет — в C обнуление `house_population` и перевод в
 * `DELETED_BY_GAME` стоят *внутри* цикла по инвентарю (выполняются
 * [INVENTORY_MAX] раз); сохранено как есть.
 *
 * @param buildingId Идентификатор дома-основы (его тайлы не поглощаются)
 * @param numTiles Число тайлов вокруг базовой клетки (4 / 9 / 16)
 */
private fun prepareForMerge(buildingId: Int, numTiles: Int) {
    for (i in 0 until INVENTORY_MAX) {
        mergeData.inventory[i] = 0
    }
    mergeData.population = 0
    val gridOffset = mapGridOffset(mergeData.x, mergeData.y)
    for (i in 0 until numTiles) {
        val houseOffset = gridOffset + HOUSE_TILE_OFFSETS[i]
        if (mapTerrainIs(houseOffset, TERRAIN_BUILDING) != 0) {
            val house = buildingGet(mapBuildingAt(houseOffset))
            if (house.id != buildingId && house.houseSize != 0) {
                mergeData.population += house.housePopulation
                for (inv in 0 until INVENTORY_MAX) {
                    mergeData.inventory[inv] += house.data.house!!.inventory[inv]
                    house.housePopulation = 0
                    house.state = BuildingState.DELETED_BY_GAME.value
                }
            }
        }
    }
}

/**
 * Физически сливает 4 дома в один 2×2 (`merge`, `building/house.c:120–140`).
 *
 * Вызывается из [buildingHouseMerge] после [prepareForMerge]: размер 2×2,
 * накопленное население и инвентарь из [mergeData] добавлены к дому, старые
 * тайлы удалены, дом перемещён в `mergeData.x/y`, `houseIsMerged = 1`,
 * добавлены тайлы 2×2 с изображением слитого дома
 * (`imageGroup(HOUSE_IMAGE[level].group) + 4`, +1 если `offset != 0`).
 *
 * @param b Дом-основа слияния
 */
private fun merge(b: Building) {
    prepareForMerge(b.id, 4)

    b.size = 2
    b.houseSize = 2
    b.housePopulation += mergeData.population
    for (i in 0 until INVENTORY_MAX) {
        b.data.house!!.inventory[i] += mergeData.inventory[i]
    }
    var imageId = imageGroup(HOUSE_IMAGE[b.subtypeHouseLevel].group) + 4
    if (HOUSE_IMAGE[b.subtypeHouseLevel].offset != 0) {
        imageId += 1
    }

    mapBuildingTilesRemove(b.id, b.x, b.y)
    b.x = mergeData.x
    b.y = mergeData.y
    b.gridOffset = mapGridOffset(b.x, b.y)
    b.houseIsMerged = 1
    mapBuildingTilesAdd(b.id, b.x, b.y, 2, imageId, TERRAIN_BUILDING)
}

/**
 * Сливает 4 одинаковых дома в один большой (`building_house_merge`,
 * `building/house.c:142–170`).
 *
 * Выход без изменений, если дом уже слит или случайная проверка
 * `(map_random_get(grid_offset) & 7) >= 5` не пройдена. Затем среди 4 тайлов
 * [HOUSE_TILE_OFFSETS] считаются пригодными: свой дом либо чужой дом в
 * состоянии `IN_USE` с `houseSize != 0`, того же `subtype.house_level` и без
 * слияния. Если пригодных ровно 4 — `gameUndoDisable()`, базовая клетка
 * слияния — `house.x/y` (дельта [EXPAND_DIRECTION_DELTA][0] = 0, 0) и
 * [merge].
 *
 * @param house Дом
 */
fun buildingHouseMerge(house: Building) {
    if (house.houseIsMerged != 0) {
        return
    }
    if ((mapRandomGet(house.gridOffset) and 7) >= 5) {
        return
    }
    var numHouseTiles = 0
    for (i in 0 until 4) {
        val tileOffset = house.gridOffset + HOUSE_TILE_OFFSETS[i]
        if (mapTerrainIs(tileOffset, TERRAIN_BUILDING) != 0) {
            val otherHouse = buildingGet(mapBuildingAt(tileOffset))
            if (otherHouse.id == house.id) {
                numHouseTiles++
            } else if (otherHouse.state == BuildingState.IN_USE.value && otherHouse.houseSize != 0 &&
                otherHouse.subtypeHouseLevel == house.subtypeHouseLevel &&
                otherHouse.houseIsMerged == 0
            ) {
                numHouseTiles++
            }
        }
    }
    if (numHouseTiles == 4) {
        gameUndoDisable()
        mergeData.x = house.x + EXPAND_DIRECTION_DELTA[0].x
        mergeData.y = house.y + EXPAND_DIRECTION_DELTA[0].y
        merge(house)
    }
}

/**
 * Проверяет место для расширения дома по 4 направлениям
 * (`building_house_can_expand`, `building/house.c:172–251`).
 *
 * Три прохода по возрастанию допустимости тайлов; в каждом — 4 направления
 * ([EXPAND_DIRECTION_DELTA]), в направлении проверяются `numTiles` тайлов
 * [HOUSE_TILE_OFFSETS]:
 * 1. только дома: свой дом либо чужой дом в `IN_USE` с `houseSize != 0` и
 *    `subtype.house_level <= house.subtype.house_level`;
 * 2. дома и пустая местность: плюс все тайлы не [TERRAIN_NOT_CLEAR];
 * 3. дома, пустая местность и сады: плюс тайлы [TERRAIN_GARDEN].
 *
 * При первом направлении, где все `numTiles` тайлов пригодны, `mergeData.x/y`
 * установлены для него и возвращено 1. Иначе
 * `house.data.house.noSpaceToExpand = 1` и 0.
 *
 * @param house Дом
 * @param numTiles Число тайлов расширения (4 / 9 / 16)
 * @return 1, если место есть, иначе 0
 */
fun buildingHouseCanExpand(house: Building, numTiles: Int): Int {
    // merge with other houses
    for (dir in 0 until MAX_DIR) {
        val baseOffset = EXPAND_DIRECTION_DELTA[dir].offset + house.gridOffset
        var okTiles = 0
        for (i in 0 until numTiles) {
            val tileOffset = baseOffset + HOUSE_TILE_OFFSETS[i]
            if (mapTerrainIs(tileOffset, TERRAIN_BUILDING) != 0) {
                val otherHouse = buildingGet(mapBuildingAt(tileOffset))
                if (otherHouse.id == house.id) {
                    okTiles++
                } else if (otherHouse.state == BuildingState.IN_USE.value && otherHouse.houseSize != 0) {
                    if (otherHouse.subtypeHouseLevel <= house.subtypeHouseLevel) {
                        okTiles++
                    }
                }
            }
        }
        if (okTiles == numTiles) {
            mergeData.x = house.x + EXPAND_DIRECTION_DELTA[dir].x
            mergeData.y = house.y + EXPAND_DIRECTION_DELTA[dir].y
            return 1
        }
    }
    // merge with houses and empty terrain
    for (dir in 0 until MAX_DIR) {
        val baseOffset = EXPAND_DIRECTION_DELTA[dir].offset + house.gridOffset
        var okTiles = 0
        for (i in 0 until numTiles) {
            val tileOffset = baseOffset + HOUSE_TILE_OFFSETS[i]
            if (mapTerrainIs(tileOffset, TERRAIN_NOT_CLEAR) == 0) {
                okTiles++
            } else if (mapTerrainIs(tileOffset, TERRAIN_BUILDING) != 0) {
                val otherHouse = buildingGet(mapBuildingAt(tileOffset))
                if (otherHouse.id == house.id) {
                    okTiles++
                } else if (otherHouse.state == BuildingState.IN_USE.value && otherHouse.houseSize != 0) {
                    if (otherHouse.subtypeHouseLevel <= house.subtypeHouseLevel) {
                        okTiles++
                    }
                }
            }
        }
        if (okTiles == numTiles) {
            mergeData.x = house.x + EXPAND_DIRECTION_DELTA[dir].x
            mergeData.y = house.y + EXPAND_DIRECTION_DELTA[dir].y
            return 1
        }
    }
    // merge with houses, empty terrain and gardens
    for (dir in 0 until MAX_DIR) {
        val baseOffset = EXPAND_DIRECTION_DELTA[dir].offset + house.gridOffset
        var okTiles = 0
        for (i in 0 until numTiles) {
            val tileOffset = baseOffset + HOUSE_TILE_OFFSETS[i]
            if (mapTerrainIs(tileOffset, TERRAIN_NOT_CLEAR) == 0) {
                okTiles++
            } else if (mapTerrainIs(tileOffset, TERRAIN_BUILDING) != 0) {
                val otherHouse = buildingGet(mapBuildingAt(tileOffset))
                if (otherHouse.id == house.id) {
                    okTiles++
                } else if (otherHouse.state == BuildingState.IN_USE.value && otherHouse.houseSize != 0) {
                    if (otherHouse.subtypeHouseLevel <= house.subtypeHouseLevel) {
                        okTiles++
                    }
                }
            } else if (mapTerrainIs(tileOffset, TERRAIN_GARDEN) != 0) {
                okTiles++
            }
        }
        if (okTiles == numTiles) {
            mergeData.x = house.x + EXPAND_DIRECTION_DELTA[dir].x
            mergeData.y = house.y + EXPAND_DIRECTION_DELTA[dir].y
            return 1
        }
    }
    house.data.house!!.noSpaceToExpand = 1
    return 0
}

/**
 * Базовое изображение дома данного уровня (`house_image_group`,
 * `building/house.c:253–256`): `imageGroup(HOUSE_IMAGE[level].group) +
 * HOUSE_IMAGE[level].offset`.
 *
 * @param level Уровень дома (индекс в [HOUSE_IMAGE])
 * @return Базовое изображение уровня
 */
private fun houseImageGroup(level: Int): Int {
    return imageGroup(HOUSE_IMAGE[level].group) + HOUSE_IMAGE[level].offset
}

/**
 * Создаёт новый дом-часть в точке `(x, y)` (`create_house_tile`,
 * `building/house.c:258–268`).
 *
 * Население и инвентарь скопированы из параметров; изображение —
 * `imageId + (map_random_get(grid_offset) & 1)`.
 *
 * @param type Тип нового дома
 * @param x Координата X
 * @param y Координата Y
 * @param imageId Базовое изображение
 * @param population Население новой части
 * @param inventory Инвентарь новой части (только чтение)
 */
private fun createHouseTile(
    type: BuildingType,
    x: Int,
    y: Int,
    imageId: Int,
    population: Int,
    inventory: IntArray
) {
    val house = buildingCreate(type, x, y)
    house.housePopulation = population
    for (i in 0 until INVENTORY_MAX) {
        house.data.house!!.inventory[i] = inventory[i]
    }
    house.distanceFromEntry = 0
    mapBuildingTilesAdd(
        house.id, house.x, house.y, 1,
        imageId + (mapRandomGet(house.gridOffset) and 1), TERRAIN_BUILDING
    )
}

/**
 * Разбивает дом 2×2 на 4 части типа `newType` (`split_size2`,
 * `building/house.c:270–302`).
 *
 * Инвентарь и население делятся на 4 (остаток — основному дому); тайлы
 * удалены; основной дом — `newType` 1×1 в своей клетке; три новых дома
 * `newType` созданы в точках `(x+1, y)`, `(x, y+1)`, `(x+1, y+1)`.
 *
 * @param house Дом 2×2 (или слитый любой степени)
 * @param newType Тип новых частей и основного дома
 */
private fun splitSize2(house: Building, newType: BuildingType) {
    val inventoryPerTile = IntArray(INVENTORY_MAX)
    val inventoryRemainder = IntArray(INVENTORY_MAX)
    for (i in 0 until INVENTORY_MAX) {
        inventoryPerTile[i] = house.data.house!!.inventory[i] / 4
        inventoryRemainder[i] = house.data.house!!.inventory[i] % 4
    }
    val populationPerTile = house.housePopulation / 4
    val populationRemainder = house.housePopulation % 4

    mapBuildingTilesRemove(house.id, house.x, house.y)

    // main tile
    house.type = newType
    house.subtypeHouseLevel = house.type.value - BuildingType.HOUSE_VACANT_LOT.value
    house.size = 1
    house.houseSize = 1
    house.houseIsMerged = 0
    house.housePopulation = populationPerTile + populationRemainder
    for (i in 0 until INVENTORY_MAX) {
        house.data.house!!.inventory[i] = inventoryPerTile[i] + inventoryRemainder[i]
    }
    house.distanceFromEntry = 0

    val imageId = houseImageGroup(house.subtypeHouseLevel)
    mapBuildingTilesAdd(
        house.id, house.x, house.y, house.size,
        imageId + (mapRandomGet(house.gridOffset) and 1), TERRAIN_BUILDING
    )

    // the other tiles (new buildings)
    createHouseTile(house.type, house.x + 1, house.y, imageId, populationPerTile, inventoryPerTile)
    createHouseTile(house.type, house.x, house.y + 1, imageId, populationPerTile, inventoryPerTile)
    createHouseTile(house.type, house.x + 1, house.y + 1, imageId, populationPerTile, inventoryPerTile)
}

/**
 * Разбивает дом 3×3 на 7 частей medium-insula (`split_size3`,
 * `building/house.c:304–339`).
 *
 * Инвентарь и население делятся на 9 (остаток — основному дому); тайлы
 * удалены; основной дом — medium-insula 1×1 в своей клетке; шесть новых домов
 * medium-insula созданы в точках `(x, y+1)`, `(x+1, y+1)`, `(x+2, y+1)`,
 * `(x, y+2)`, `(x+1, y+2)`, `(x+2, y+2)`.
 *
 * @param house Дом 3×3
 */
private fun splitSize3(house: Building) {
    val inventoryPerTile = IntArray(INVENTORY_MAX)
    val inventoryRemainder = IntArray(INVENTORY_MAX)
    for (i in 0 until INVENTORY_MAX) {
        inventoryPerTile[i] = house.data.house!!.inventory[i] / 9
        inventoryRemainder[i] = house.data.house!!.inventory[i] % 9
    }
    val populationPerTile = house.housePopulation / 9
    val populationRemainder = house.housePopulation % 9

    mapBuildingTilesRemove(house.id, house.x, house.y)

    // main tile
    house.type = BuildingType.HOUSE_MEDIUM_INSULA
    house.subtypeHouseLevel = house.type.value - BuildingType.HOUSE_VACANT_LOT.value
    house.size = 1
    house.houseSize = 1
    house.houseIsMerged = 0
    house.housePopulation = populationPerTile + populationRemainder
    for (i in 0 until INVENTORY_MAX) {
        house.data.house!!.inventory[i] = inventoryPerTile[i] + inventoryRemainder[i]
    }
    house.distanceFromEntry = 0

    val imageId = houseImageGroup(house.subtypeHouseLevel)
    mapBuildingTilesAdd(
        house.id, house.x, house.y, house.size,
        imageId + (mapRandomGet(house.gridOffset) and 1), TERRAIN_BUILDING
    )

    // the other tiles (new buildings)
    createHouseTile(house.type, house.x, house.y + 1, imageId, populationPerTile, inventoryPerTile)
    createHouseTile(house.type, house.x + 1, house.y + 1, imageId, populationPerTile, inventoryPerTile)
    createHouseTile(house.type, house.x + 2, house.y + 1, imageId, populationPerTile, inventoryPerTile)
    createHouseTile(house.type, house.x, house.y + 2, imageId, populationPerTile, inventoryPerTile)
    createHouseTile(house.type, house.x + 1, house.y + 2, imageId, populationPerTile, inventoryPerTile)
    createHouseTile(house.type, house.x + 2, house.y + 2, imageId, populationPerTile, inventoryPerTile)
}

/**
 * Разбивает чужие дома вокруг `mergeData.x/y` перед слиянием (`split`,
 * `building/house.c:341–359`).
 *
 * Для каждого тайла [HOUSE_TILE_OFFSETS] вокруг `mergeData.x/y` в состоянии
 * [TERRAIN_BUILDING]: чужой дом с `houseSize != 0` разбит — слитый или
 * `houseSize == 2` → [splitSize2] (слитый — в свой же тип, 2×2 — в
 * medium-insula), `houseSize == 3` → [splitSize3].
 *
 * @param house Дом-основа, чей тип не меняется (его тайлы пропускаются)
 * @param numTiles Число тайлов вокруг базовой клетки (4 / 9 / 16)
 */
private fun split(house: Building, numTiles: Int) {
    val gridOffset = mapGridOffset(mergeData.x, mergeData.y)
    for (i in 0 until numTiles) {
        val tileOffset = gridOffset + HOUSE_TILE_OFFSETS[i]
        if (mapTerrainIs(tileOffset, TERRAIN_BUILDING) != 0) {
            val otherHouse = buildingGet(mapBuildingAt(tileOffset))
            if (otherHouse.id != house.id && otherHouse.houseSize != 0) {
                if (otherHouse.houseIsMerged == 1) {
                    splitSize2(otherHouse, otherHouse.type)
                } else if (otherHouse.houseSize == 2) {
                    splitSize2(otherHouse, BuildingType.HOUSE_MEDIUM_INSULA)
                } else if (otherHouse.houseSize == 3) {
                    splitSize3(otherHouse)
                }
            }
        }
    }
}

/**
 * Расширяет medium-insula до large-insula (`building_house_expand_to_large_insula`,
 * `building/house.c:363–381`).
 *
 * [split] (4 тайла) + [prepareForMerge]; тип — `HOUSE_LARGE_INSULA`, уровень
 * — [HOUSE_LARGE_INSULA] (10), размер 2×2; население и инвентарь из
 * [mergeData] добавлены; дом перемещён в `mergeData.x/y`; тайлы 2×2
 * перерисованы с `imageId = houseImageGroup(level) + (map_random_get & 1)`.
 *
 * @param house Дом
 */
fun buildingHouseExpandToLargeInsula(house: Building) {
    split(house, 4)
    prepareForMerge(house.id, 4)

    house.type = BuildingType.HOUSE_LARGE_INSULA
    house.subtypeHouseLevel = HOUSE_LARGE_INSULA
    house.size = 2
    house.houseSize = 2
    house.housePopulation += mergeData.population
    for (i in 0 until INVENTORY_MAX) {
        house.data.house!!.inventory[i] += mergeData.inventory[i]
    }
    val imageId = houseImageGroup(house.subtypeHouseLevel) + (mapRandomGet(house.gridOffset) and 1)
    mapBuildingTilesRemove(house.id, house.x, house.y)
    house.x = mergeData.x
    house.y = mergeData.y
    house.gridOffset = mapGridOffset(house.x, house.y)
    mapBuildingTilesAdd(house.id, house.x, house.y, house.size, imageId, TERRAIN_BUILDING)
}

/**
 * Расширяет medium-villa до large-villa (`building_house_expand_to_large_villa`,
 * `building/house.c:383–401`).
 *
 * [split] (9 тайлов) + [prepareForMerge]; тип — `HOUSE_LARGE_VILLA`, уровень
 * — [HOUSE_LARGE_VILLA] (14), размер 3×3; население и инвентарь из
 * [mergeData] добавлены; дом перемещён в `mergeData.x/y`; тайлы 3×3
 * перерисованы с `imageId = houseImageGroup(level)` (без случайной добавки).
 *
 * @param house Дом
 */
fun buildingHouseExpandToLargeVilla(house: Building) {
    split(house, 9)
    prepareForMerge(house.id, 9)

    house.type = BuildingType.HOUSE_LARGE_VILLA
    house.subtypeHouseLevel = HOUSE_LARGE_VILLA
    house.size = 3
    house.houseSize = 3
    house.housePopulation += mergeData.population
    for (i in 0 until INVENTORY_MAX) {
        house.data.house!!.inventory[i] += mergeData.inventory[i]
    }
    val imageId = houseImageGroup(house.subtypeHouseLevel)
    mapBuildingTilesRemove(house.id, house.x, house.y)
    house.x = mergeData.x
    house.y = mergeData.y
    house.gridOffset = mapGridOffset(house.x, house.y)
    mapBuildingTilesAdd(house.id, house.x, house.y, house.size, imageId, TERRAIN_BUILDING)
}

/**
 * Расширяет medium-palace до large-palace (`building_house_expand_to_large_palace`,
 * `building/house.c:403–421`).
 *
 * [split] (16 тайлов) + [prepareForMerge]; тип — `HOUSE_LARGE_PALACE`,
 * уровень — [HOUSE_LARGE_PALACE] (18), размер 4×4; население и инвентарь из
 * [mergeData] добавлены; дом перемещён в `mergeData.x/y`; тайлы 4×4
 * перерисованы с `imageId = houseImageGroup(level)` (без случайной добавки).
 *
 * @param house Дом
 */
fun buildingHouseExpandToLargePalace(house: Building) {
    split(house, 16)
    prepareForMerge(house.id, 16)

    house.type = BuildingType.HOUSE_LARGE_PALACE
    house.subtypeHouseLevel = HOUSE_LARGE_PALACE
    house.size = 4
    house.houseSize = 4
    house.housePopulation += mergeData.population
    for (i in 0 until INVENTORY_MAX) {
        house.data.house!!.inventory[i] += mergeData.inventory[i]
    }
    val imageId = houseImageGroup(house.subtypeHouseLevel)
    mapBuildingTilesRemove(house.id, house.x, house.y)
    house.x = mergeData.x
    house.y = mergeData.y
    house.gridOffset = mapGridOffset(house.x, house.y)
    mapBuildingTilesAdd(house.id, house.x, house.y, house.size, imageId, TERRAIN_BUILDING)
}

/**
 * Деградирует large-insula до medium-insula (`building_house_devolve_from_large_insula`,
 * `building/house.c:423–426`): [splitSize2] с типом `HOUSE_MEDIUM_INSULA` —
 * дом 2×2 разбивается на 4 части (основной дом и три новых).
 *
 * @param house Дом
 */
fun buildingHouseDevolveFromLargeInsula(house: Building) {
    splitSize2(house, BuildingType.HOUSE_MEDIUM_INSULA)
}

/**
 * Деградирует large-villa до medium-villa (`building_house_devolve_from_large_villa`,
 * `building/house.c:428–468`).
 *
 * Инвентарь и население делятся на 6 (остаток — основному дому); тайлы 3×3
 * удалены; основной дом — medium-villa 2×2 в своей клетке; пять новых домов
 * medium-insula созданы в точках `(x+2, y)`, `(x+2, y+1)`, `(x, y+2)`,
 * `(x+1, y+2)`, `(x+2, y+2)`.
 *
 * @param house Дом
 */
fun buildingHouseDevolveFromLargeVilla(house: Building) {
    val inventoryPerTile = IntArray(INVENTORY_MAX)
    val inventoryRemainder = IntArray(INVENTORY_MAX)
    for (i in 0 until INVENTORY_MAX) {
        inventoryPerTile[i] = house.data.house!!.inventory[i] / 6
        inventoryRemainder[i] = house.data.house!!.inventory[i] % 6
    }
    val populationPerTile = house.housePopulation / 6
    val populationRemainder = house.housePopulation % 6

    mapBuildingTilesRemove(house.id, house.x, house.y)

    // main tile
    house.type = BuildingType.HOUSE_MEDIUM_VILLA
    house.subtypeHouseLevel = house.type.value - BuildingType.HOUSE_VACANT_LOT.value
    house.size = 2
    house.houseSize = 2
    house.houseIsMerged = 0
    house.housePopulation = populationPerTile + populationRemainder
    for (i in 0 until INVENTORY_MAX) {
        house.data.house!!.inventory[i] = inventoryPerTile[i] + inventoryRemainder[i]
    }
    house.distanceFromEntry = 0

    var imageId = houseImageGroup(house.subtypeHouseLevel)
    mapBuildingTilesAdd(
        house.id, house.x, house.y, house.size,
        imageId + (mapRandomGet(house.gridOffset) and 1), TERRAIN_BUILDING
    )

    // the other tiles (new buildings)
    imageId = houseImageGroup(HOUSE_MEDIUM_INSULA)
    createHouseTile(
        BuildingType.HOUSE_MEDIUM_INSULA,
        house.x + 2, house.y, imageId, populationPerTile, inventoryPerTile
    )
    createHouseTile(
        BuildingType.HOUSE_MEDIUM_INSULA,
        house.x + 2, house.y + 1, imageId, populationPerTile, inventoryPerTile
    )
    createHouseTile(
        BuildingType.HOUSE_MEDIUM_INSULA,
        house.x, house.y + 2, imageId, populationPerTile, inventoryPerTile
    )
    createHouseTile(
        BuildingType.HOUSE_MEDIUM_INSULA,
        house.x + 1, house.y + 2, imageId, populationPerTile, inventoryPerTile
    )
    createHouseTile(
        BuildingType.HOUSE_MEDIUM_INSULA,
        house.x + 2, house.y + 2, imageId, populationPerTile, inventoryPerTile
    )
}

/**
 * Деградирует large-palace до medium-palace (`building_house_devolve_from_large_palace`,
 * `building/house.c:470–513`).
 *
 * Инвентарь и население делятся на 8 (остаток — основному дому); тайлы 4×4
 * удалены; основной дом — medium-palace 3×3 в своей клетке (тайлы перерисованы
 * без случайной добавки — как в C, в отличие от large-villa); семь новых домов
 * medium-insula созданы в точках `(x+3, y)`, `(x+3, y+1)`, `(x+3, y+2)`,
 * `(x, y+3)`, `(x+1, y+3)`, `(x+2, y+3)`, `(x+3, y+3)`.
 *
 * @param house Дом
 */
fun buildingHouseDevolveFromLargePalace(house: Building) {
    val inventoryPerTile = IntArray(INVENTORY_MAX)
    val inventoryRemainder = IntArray(INVENTORY_MAX)
    for (i in 0 until INVENTORY_MAX) {
        inventoryPerTile[i] = house.data.house!!.inventory[i] / 8
        inventoryRemainder[i] = house.data.house!!.inventory[i] % 8
    }
    val populationPerTile = house.housePopulation / 8
    val populationRemainder = house.housePopulation % 8

    mapBuildingTilesRemove(house.id, house.x, house.y)

    // main tile
    house.type = BuildingType.HOUSE_MEDIUM_PALACE
    house.subtypeHouseLevel = house.type.value - BuildingType.HOUSE_VACANT_LOT.value
    house.size = 3
    house.houseSize = 3
    house.houseIsMerged = 0
    house.housePopulation = populationPerTile + populationRemainder
    for (i in 0 until INVENTORY_MAX) {
        house.data.house!!.inventory[i] = inventoryPerTile[i] + inventoryRemainder[i]
    }
    house.distanceFromEntry = 0

    var imageId = houseImageGroup(house.subtypeHouseLevel)
    mapBuildingTilesAdd(house.id, house.x, house.y, house.size, imageId, TERRAIN_BUILDING)

    // the other tiles (new buildings)
    imageId = houseImageGroup(HOUSE_MEDIUM_INSULA)
    createHouseTile(
        BuildingType.HOUSE_MEDIUM_INSULA,
        house.x + 3, house.y, imageId, populationPerTile, inventoryPerTile
    )
    createHouseTile(
        BuildingType.HOUSE_MEDIUM_INSULA,
        house.x + 3, house.y + 1, imageId, populationPerTile, inventoryPerTile
    )
    createHouseTile(
        BuildingType.HOUSE_MEDIUM_INSULA,
        house.x + 3, house.y + 2, imageId, populationPerTile, inventoryPerTile
    )
    createHouseTile(
        BuildingType.HOUSE_MEDIUM_INSULA,
        house.x, house.y + 3, imageId, populationPerTile, inventoryPerTile
    )
    createHouseTile(
        BuildingType.HOUSE_MEDIUM_INSULA,
        house.x + 1, house.y + 3, imageId, populationPerTile, inventoryPerTile
    )
    createHouseTile(
        BuildingType.HOUSE_MEDIUM_INSULA,
        house.x + 2, house.y + 3, imageId, populationPerTile, inventoryPerTile
    )
    createHouseTile(
        BuildingType.HOUSE_MEDIUM_INSULA,
        house.x + 3, house.y + 3, imageId, populationPerTile, inventoryPerTile
    )
}

/**
 * Ищет повреждённый `grid_offset` дома по всей карте
 * (`building_house_check_for_corruption`, `building/house.c:515–537`).
 *
 * Сбрасывает `noSpaceToExpand = 0`; если `gridOffset != mapGridOffset(x, y)`
 * или `mapBuildingAt(gridOffset) != house.id` — обходит всю карту
 * ([mapGridSize]) и восстанавливает координаты дома по найденной ячейке
 * (`buildingTotalsAddCorruptedHouse(0)`); если дом не найден —
 * `buildingTotalsAddCorruptedHouse(1)` и `state = RUBBLE`.
 *
 * Ограничение: [mapGridSize] — **заглушка** `(0, 0)` (`map_data` не
 * портирован), поэтому обход карты пока не выполняется — повреждённый дом
 * сразу уходит в `RUBBLE`.
 *
 * @param house Дом
 */
fun buildingHouseCheckForCorruption(house: Building) {
    val calcGridOffset = mapGridOffset(house.x, house.y)
    house.data.house!!.noSpaceToExpand = 0
    if (house.gridOffset != calcGridOffset || mapBuildingAt(house.gridOffset) != house.id) {
        val mapSize = mapGridSize()
        for (y in 0 until mapSize.height) {
            for (x in 0 until mapSize.width) {
                val gridOffset = mapGridOffset(x, y)
                if (mapBuildingAt(gridOffset) == house.id) {
                    house.gridOffset = gridOffset
                    house.x = mapGridOffsetToX(gridOffset)
                    house.y = mapGridOffsetToY(gridOffset)
                    buildingTotalsAddCorruptedHouse(0)
                    return
                }
            }
        }
        buildingTotalsAddCorruptedHouse(1)
        house.state = BuildingState.RUBBLE.value
    }
}