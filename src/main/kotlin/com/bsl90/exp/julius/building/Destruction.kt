package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.city.MESSAGE_ROAD_TO_ROME_BLOCKED
import com.bsl90.exp.julius.city.cityMessagePost
import com.bsl90.exp.julius.city.cityPopulationRemoveHomeRemoved
import com.bsl90.exp.julius.city.cityRatingsPeaceBuildingDestroyed
import com.bsl90.exp.julius.core.GROUP_TERRAIN_RUBBLE_GENERAL
import com.bsl90.exp.julius.core.GROUP_TERRAIN_RUBBLE_TENT
import com.bsl90.exp.julius.core.imageGroup
import com.bsl90.exp.julius.figuretype.figureCreateExplosionCloud
import com.bsl90.exp.julius.figuretype.figureKillTowerSentriesAt
import com.bsl90.exp.julius.figuretype.figureTowerSentryReroute
import com.bsl90.exp.julius.game.gameUndoDisable
import com.bsl90.exp.julius.map.TERRAIN_BUILDING
import com.bsl90.exp.julius.map.TERRAIN_WALL
import com.bsl90.exp.julius.map.TERRAIN_WATER
import com.bsl90.exp.julius.map.mapBuildingAt
import com.bsl90.exp.julius.map.mapBuildingDamageIncrease
import com.bsl90.exp.julius.map.mapBuildingTilesAdd
import com.bsl90.exp.julius.map.mapBuildingTilesRemove
import com.bsl90.exp.julius.map.mapBuildingTilesSetRubble
import com.bsl90.exp.julius.map.mapGridOffset
import com.bsl90.exp.julius.map.mapGridOffsetToX
import com.bsl90.exp.julius.map.mapGridOffsetToY
import com.bsl90.exp.julius.map.mapRandomGet
import com.bsl90.exp.julius.map.mapRoutingUpdateLand
import com.bsl90.exp.julius.map.mapRoutingUpdateWalls
import com.bsl90.exp.julius.map.mapRoutingUpdateWater
import com.bsl90.exp.julius.map.mapTerrainIs
import com.bsl90.exp.julius.map.mapTilesUpdateAreaWalls
import com.bsl90.exp.julius.map.mapTilesUpdateRegionAqueducts
import com.bsl90.exp.julius.sound.SOUND_EFFECT_EXPLOSION
import com.bsl90.exp.julius.sound.soundEffectPlay

/**
 * Разрушение зданий — порт `building/destruction.c` (+ `building/destruction.h`).
 *
 * Один C-модуль — один Kotlin-файл: уничтожение здания обвалом
 * ([buildingDestroyByCollapse]), пожаром ([buildingDestroyByFire]), чумой
 * ([buildingDestroyByPlague]) и бунтовщиками ([buildingDestroyByRioter]);
 * превращение здания в горящую руину ([destroyOnFire]); уничтожение связанных
 * частей составного здания ([destroyLinkedParts]); разрушение первого здания
 * типа ([buildingDestroyFirstOfType]) и последнего размещённого здания
 * ([buildingDestroyLastPlaced]); эскалация урона врагом
 * ([buildingDestroyIncreaseEnemyDamage]) и разрушение здания врагом
 * ([buildingDestroyByEnemy]).
 *
 * Публичный API пока никем не вызывается в Kotlin: C-потребители — 8 ещё не
 * портированных модулей (`figuretype/crime.c`, `figure/movement.c`,
 * `city/health.c`, `building/granary.c`, `building/maintenance.c`,
 * `scenario/random_event.c`, `scenario/earthquake.c`, `scenario/invasion.c`).
 *
 * Зависимости-заглушки: [mapBuildingTilesSetRubble], [mapBuildingDamageIncrease],
 * [mapBuildingAt], [cityMessagePost], [cityRatingsPeaceBuildingDestroyed],
 * [figureCreateExplosionCloud], [figureKillTowerSentriesAt],
 * [figureTowerSentryReroute], [soundEffectPlay], [imageGroup], [mapRandomGet] —
 * тайлы карты, сообщение, рейтинг мира, облако взрыва, часовые и звук заработают
 * после переноса соответствующих C-модулей; состояние самого модуля (реестр
 * зданий, поля [Building]) меняется по-настоящему.
 */

/**
 * Смещения тайлов X многоклеточных зданий (`x_tiles` из `destruction.c:67–69`).
 *
 * 36 пар смещений `(x, y)` для зданий размером до 6×6; элемент 0 — основной
 * тайл здания, цикл руин идёт с 1. В C — `static const int[]` внутри
 * `destroy_on_fire`; здесь private top-level (время жизни модуля, как в C).
 */
private val X_TILES = intArrayOf(
    0, 1, 1, 0, 2, 2, 2, 1, 0, 3, 3, 3, 3, 2, 1, 0, 4, 4, 4, 4, 4, 3, 2, 1, 0, 5, 5, 5, 5, 5, 5, 4, 3, 2, 1, 0
)

/**
 * Смещения тайлов Y многоклеточных зданий (`y_tiles` из `destruction.c:70–72`).
 *
 * Пары к [X_TILES]; см. KDoc [X_TILES].
 */
private val Y_TILES = intArrayOf(
    0, 0, 1, 1, 0, 1, 2, 2, 2, 0, 1, 2, 3, 3, 3, 3, 0, 1, 2, 3, 4, 4, 4, 4, 4, 0, 1, 2, 3, 4, 5, 5, 5, 5, 5, 5
)

/**
 * Превращает здание в горящую руину (`destroy_on_fire`) — C `static`, private.
 *
 * Отключает undo, обнуляет риски (`fireRisk`/`damageRisk`), снимает население
 * дома (жители становятся бездомными), запоминает флаг палатки, сбрасывает
 * `housePopulation`/`houseSize`/`outputResourceId`/`distanceFromEntry` и
 * связанные данные. Затем снимает тайлы здания и ветвится по рельефу клетки:
 * вода — `state = DELETED_BY_GAME` (здание просто удалено); иначе здание
 * становится горящей руиной 1×1 (`BURNING_RUIN`, `fireProof = 1`,
 * `fireDuration = (houseFigureGenerationDelay & 7) + 1`, `ruinHasPlague =
 * plagued`, сброшенные `figureId4`/`taxIncomeOrStorage`/`data`) с одним тайлом
 * руины. Для многоклеточных зданий (2×2–5×5) создаёт отдельные здания-руины на
 * каждый оставшийся тайл (водные клетки пропускаются). Для приписных зданий
 * (`DOCK`/`WHARF`/`SHIPYARD`) обновляет водный маршрут.
 *
 * Расхождения с C: `memset(&b->data, 0, 42)` → `b.data = BuildingData()`
 * (data class с nullable-ветками union, по умолчанию все `null`);
 * `subtype.house_level` → [Building.subtypeHouseLevel] (union-алиас).
 *
 * @param b Уничтожаемое здание
 * @param plagued Флаг чумы (1) — руина получает `ruinHasPlague = 1`
 */
private fun destroyOnFire(b: Building, plagued: Int) {
    gameUndoDisable()
    b.fireRisk = 0
    b.damageRisk = 0
    if (b.houseSize != 0 && b.housePopulation != 0) {
        cityPopulationRemoveHomeRemoved(b.housePopulation)
    }
    val wasTent = b.houseSize != 0 && b.subtypeHouseLevel <= BuildingType.HOUSE_LARGE_TENT.value
    b.housePopulation = 0
    b.houseSize = 0
    b.outputResourceId = 0
    b.distanceFromEntry = 0
    buildingClearRelatedData(b)

    var watersideBuilding = false
    if (b.type == BuildingType.DOCK || b.type == BuildingType.WHARF || b.type == BuildingType.SHIPYARD) {
        watersideBuilding = true
    }
    val numTiles = if (b.size >= 2 && b.size <= 5) b.size * b.size else 0
    mapBuildingTilesRemove(b.id, b.x, b.y)
    if (mapTerrainIs(b.gridOffset, TERRAIN_WATER) != 0) {
        b.state = BuildingState.DELETED_BY_GAME.value
    } else {
        b.type = BuildingType.BURNING_RUIN
        b.figureId4 = 0
        b.taxIncomeOrStorage = 0
        b.fireDuration = (b.houseFigureGenerationDelay and 7) + 1
        b.fireProof = 1
        b.size = 1
        b.ruinHasPlague = plagued
        b.data = BuildingData()
        val imageId = if (wasTent) {
            imageGroup(GROUP_TERRAIN_RUBBLE_TENT)
        } else {
            val random = mapRandomGet(b.gridOffset) and 3
            imageGroup(GROUP_TERRAIN_RUBBLE_GENERAL) + 9 * random
        }
        mapBuildingTilesAdd(b.id, b.x, b.y, 1, imageId, TERRAIN_BUILDING)
    }
    for (tile in 1 until numTiles) {
        val x = X_TILES[tile] + b.x
        val y = Y_TILES[tile] + b.y
        if (mapTerrainIs(mapGridOffset(x, y), TERRAIN_WATER) != 0) {
            continue
        }
        val ruin = buildingCreate(BuildingType.BURNING_RUIN, x, y)
        val imageId = if (wasTent) {
            imageGroup(GROUP_TERRAIN_RUBBLE_TENT)
        } else {
            val random = mapRandomGet(ruin.gridOffset) and 3
            imageGroup(GROUP_TERRAIN_RUBBLE_GENERAL) + 9 * random
        }
        mapBuildingTilesAdd(ruin.id, ruin.x, ruin.y, 1, imageId, TERRAIN_BUILDING)
        ruin.fireDuration = (ruin.houseFigureGenerationDelay and 7) + 1
        ruin.figureId4 = 0
        ruin.fireProof = 1
        ruin.ruinHasPlague = plagued
    }
    if (watersideBuilding) {
        mapRoutingUpdateWater()
    }
}

/**
 * Уничтожает связанные части составного здания (`destroy_linked_parts`) —
 * C `static`, private.
 *
 * Три прохода: цепочка назад (до 9 шагов, пока `prevPartBuildingId > 0`,
 * переход через [buildingGet]), цепочка вперёд (до 9 шагов через
 * [buildingNext], пока `id > 0`) — каждая часть уничтожается через
 * [destroyOnFire] при `onFire`, иначе получает тайлы руины и `state = RUBBLE`;
 * затем unlink всех частей основной цепочки от [buildingMain] (до 9 шагов):
 * `nextPartBuildingId`/`prevPartBuildingId` = 0 — защита таблицы зданий от
 * повреждения.
 *
 * @param b Здание, чьи части уничтожаются
 * @param onFire Режим огня (1) — части через [destroyOnFire]; режим обломков
 *   (0) — тайлы руины + `state = RUBBLE`
 */
private fun destroyLinkedParts(b: Building, onFire: Int) {
    var part = b
    for (i in 0 until 9) {
        if (part.prevPartBuildingId <= 0) {
            break
        }
        val partId = part.prevPartBuildingId
        part = buildingGet(partId)
        if (onFire != 0) {
            destroyOnFire(part, 0)
        } else {
            mapBuildingTilesSetRubble(partId, part.x, part.y, part.size)
            part.state = BuildingState.RUBBLE.value
        }
    }

    part = b
    for (i in 0 until 9) {
        part = buildingNext(part)
        if (part.id <= 0) {
            break
        }
        if (onFire != 0) {
            destroyOnFire(part, 0)
        } else {
            mapBuildingTilesSetRubble(part.id, part.x, part.y, part.size)
            part.state = BuildingState.RUBBLE.value
        }
    }

    // Unlink the buildings to prevent corrupting the building table
    part = buildingMain(b)
    for (i in 0 until 9) {
        if (part.id <= 0) {
            break
        }
        val nextPart = buildingNext(part)
        part.nextPartBuildingId = 0
        part.prevPartBuildingId = 0
        part = nextPart
    }
}

/**
 * Разрушает здание обвалом (`building_destroy_by_collapse`).
 *
 * Помечает здание обломками (`state = RUBBLE`), перекрывает его тайлы руиной,
 * создаёт облако взрыва и уничтожает связанные части в режиме обломков.
 *
 * @param b Разрушаемое здание
 */
fun buildingDestroyByCollapse(b: Building) {
    b.state = BuildingState.RUBBLE.value
    mapBuildingTilesSetRubble(b.id, b.x, b.y, b.size)
    figureCreateExplosionCloud(b.x, b.y, b.size)
    destroyLinkedParts(b, 0)
}

/**
 * Разрушает здание пожаром (`building_destroy_by_fire`).
 *
 * Превращает здание в горящую руину ([destroyOnFire] с `plagued = 0`) и
 * уничтожает связанные части в режиме огня ([destroyLinkedParts] с `onFire = 1`).
 *
 * @param b Разрушаемое здание
 */
fun buildingDestroyByFire(b: Building) {
    destroyOnFire(b, 0)
    destroyLinkedParts(b, 1)
}

/**
 * Разрушает здание чумой (`building_destroy_by_plague`).
 *
 * Превращает здание в горящую руину с флагом чумы ([destroyOnFire] с
 * `plagued = 1`). Связанные части НЕ уничтожаются — [destroyLinkedParts] не
 * вызывается (как в C).
 *
 * @param b Разрушаемое здание
 */
fun buildingDestroyByPlague(b: Building) {
    destroyOnFire(b, 1)
}

/**
 * Разрушает здание бунтовщиками (`building_destroy_by_rioter`).
 *
 * Превращает здание в горящую руину без флага чумы ([destroyOnFire] с
 * `plagued = 0`). Связанные части НЕ уничтожаются (как в C).
 *
 * @param b Разрушаемое здание
 */
fun buildingDestroyByRioter(b: Building) {
    destroyOnFire(b, 0)
}

/**
 * Разрушает первое здание заданного типа (`building_destroy_first_of_type`).
 *
 * Проходит по зданиям `1 until MAX_BUILDINGS` и находит первое в состоянии
 * `IN_USE` типа [type]; запоминает `gridOffset`, отключает undo, переводит
 * здание в `RUBBLE`, перекрывает тайлы руиной, воспроизводит звук взрыва и
 * обновляет наземный маршрут.
 *
 * @param type Тип искаемого здания
 * @return `gridOffset` уничтоженного здания или 0, если здание не найдено
 */
fun buildingDestroyFirstOfType(type: BuildingType): Int {
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.IN_USE.value && b.type == type) {
            val gridOffset = b.gridOffset
            gameUndoDisable()
            b.state = BuildingState.RUBBLE.value
            mapBuildingTilesSetRubble(i, b.x, b.y, b.size)
            soundEffectPlay(SOUND_EFFECT_EXPLOSION)
            mapRoutingUpdateLand()
            return gridOffset
        }
    }
    return 0
}

/**
 * Разрушает последнее размещённое здание (`building_destroy_last_placed`).
 *
 * Находит здание с максимальным `createdSequence` среди зданий в состоянии
 * `CREATED` или `IN_USE`; если найдено — публикует сообщение
 * «дорога в Рим заблокирована» с его `gridOffset`, отключает undo, уничтожает
 * здание обвалом ([buildingDestroyByCollapse]) и обновляет наземный маршрут.
 */
fun buildingDestroyLastPlaced() {
    var highestSequence = 0
    var lastBuilding: Building? = null
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.CREATED.value || b.state == BuildingState.IN_USE.value) {
            if (b.createdSequence > highestSequence) {
                highestSequence = b.createdSequence
                lastBuilding = b
            }
        }
    }
    if (lastBuilding != null) {
        cityMessagePost(1, MESSAGE_ROAD_TO_ROME_BLOCKED, 0, lastBuilding.gridOffset)
        gameUndoDisable()
        buildingDestroyByCollapse(lastBuilding)
        mapRoutingUpdateLand()
    }
}

/**
 * Увеличивает урон врагом и разрушает здание при превышении порога
 * (`building_destroy_increase_enemy_damage`).
 *
 * Увеличивает счётчик урона клетки ([mapBuildingDamageIncrease]) и, если
 * результат строго больше [maxDamage], вызывает [buildingDestroyByEnemy] для
 * клетки [gridOffset].
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @param maxDamage Максимальный урон до разрушения
 */
fun buildingDestroyIncreaseEnemyDamage(gridOffset: Int, maxDamage: Int) {
    if (mapBuildingDamageIncrease(gridOffset) > maxDamage) {
        buildingDestroyByEnemy(mapGridOffsetToX(gridOffset), mapGridOffsetToY(gridOffset), gridOffset)
    }
}

/**
 * Разрушает здание врагом (`building_destroy_by_enemy`).
 *
 * Если в клетке [gridOffset] есть здание (`mapBuildingAt(gridOffset) > 0`) в
 * состоянии `IN_USE` — снижает рейтинг мира и уничтожает здание обвалом;
 * иначе если рельеф — стена (`TERRAIN_WALL`) — убивает часовых башни, и в обоих
 * случаях «без здания» перекрывает тайл руиной. Затем всегда выполняет
 * постобработку: часовые стен, стены, акведуки, наземный и стенной маршруты.
 *
 * Примечание: [mapBuildingAt] — заглушка (всегда 0), поэтому ветка «здание»
 * недостижима до переноса `map/building.c` — враг всегда идёт по ветке
 * «стена/руина тайла».
 *
 * @param x Координата X клетки
 * @param y Координата Y клетки
 * @param gridOffset Смещение клетки на сетке карты
 */
fun buildingDestroyByEnemy(x: Int, y: Int, gridOffset: Int) {
    val buildingId = mapBuildingAt(gridOffset)
    if (buildingId > 0) {
        val b = buildingGet(buildingId)
        if (b.state == BuildingState.IN_USE.value) {
            cityRatingsPeaceBuildingDestroyed(b.type)
            buildingDestroyByCollapse(b)
        }
    } else {
        if (mapTerrainIs(gridOffset, TERRAIN_WALL) != 0) {
            figureKillTowerSentriesAt(x, y)
        }
        mapBuildingTilesSetRubble(0, x, y, 1)
    }
    figureTowerSentryReroute()
    mapTilesUpdateAreaWalls(x, y, 3)
    mapTilesUpdateRegionAqueducts(x - 3, y - 3, x + 3, y + 3)
    mapRoutingUpdateLand()
    mapRoutingUpdateWalls()
}