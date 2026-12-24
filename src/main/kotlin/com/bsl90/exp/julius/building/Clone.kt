package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.figure.FigureType
import com.bsl90.exp.julius.map.TERRAIN_AQUEDUCT
import com.bsl90.exp.julius.map.TERRAIN_BUILDING
import com.bsl90.exp.julius.map.TERRAIN_GARDEN
import com.bsl90.exp.julius.map.TERRAIN_ROAD
import com.bsl90.exp.julius.map.TERRAIN_WALL
import com.bsl90.exp.julius.map.TERRAIN_WATER
import com.bsl90.exp.julius.map.MapSprite
import com.bsl90.exp.julius.map.mapBuildingAt
import com.bsl90.exp.julius.map.mapPropertyIsPlazaOrEarthquake
import com.bsl90.exp.julius.map.mapTerrainGet

/**
 * Клонирование здания — порт `building/clone.c` + `building/clone.h`.
 *
 * Модуль определяет, какой тип здания нужно клонировать (перетащить) по
 * смещению клетки карты: читает рельеф клетки (здание / акведук / стена /
 * сад / дорога с мостом через воду, площадью или обычная) и отображает тип
 * найденного здания в «клонируемый» тип.
 *
 * Странности оригинала, сохранённые при переносе:
 * - проверка дома (`building_is_house`) идёт **до** switch — дом любого
 *   уровня сразу даёт `BUILDING_HOUSE_VACANT_LOT`;
 * - внутренний switch по `subtype.fort_figure_type` **без default**: в C
 *   управление падает на `return BUILDING_NONE` после внутреннего switch
 *   (например `FIGURE_FORT_STANDARD` → `BUILDING_NONE`) — в Kotlin это
 *   `else -> BUILDING_NONE`;
 * - порог моста — magic number `> 6` (`map_sprite_bridge_at`), сохранён
 *   литералом;
 * - `if (building_id)` — проверка на ненулевой идентификатор (0 = нет
 *   здания), а не на состояние.
 *
 * **Заглушки зависимостей:** [mapTerrainGet] и константы `TERRAIN_*`
 * (`map/terrain.c`), [mapBuildingAt] (`map/building.c`),
 * [MapSprite.mapSpriteBridgeAt] (`map/sprite.c`),
 * [mapPropertyIsPlazaOrEarthquake] (`map/property.c`) — до переноса
 * соответствующих C-модулей все возвращают 0, поэтому функция всегда
 * вернёт [BuildingType.NONE].
 */

/**
 * proper тип здания для клонирования (`get_clone_type_from_building`).
 *
 * Статический хелпер (аналог `static` в C): для дома любого уровня возвращает
 * [BuildingType.HOUSE_VACANT_LOT]; резервуар → [BuildingType.DRAGGABLE_RESERVOIR];
 * форт → тип форта по `subtype.fort_figure_type` (подтип вне трёх перечисленных,
 * например `FIGURE_FORT_STANDARD`, → [BuildingType.NONE]); неклонируемые типы
 * (native-строения, горящие руины) → [BuildingType.NONE]; иначе — тип здания
 * как есть.
 *
 * @param b Здание для проверки (аналог `building *b`)
 * @return Значение `building_type` для клонирования или [BuildingType.NONE], если не клонируемо
 */
private fun getCloneTypeFromBuilding(b: Building): BuildingType {
    var cloneType = b.type

    if (buildingIsHouse(cloneType)) {
        return BuildingType.HOUSE_VACANT_LOT
    }

    return when (cloneType) {
        BuildingType.RESERVOIR -> BuildingType.DRAGGABLE_RESERVOIR

        BuildingType.FORT -> when (b.subtypeFortFigureType) {
            FigureType.FORT_LEGIONARY.value -> BuildingType.FORT_LEGIONARIES
            FigureType.FORT_JAVELIN.value -> BuildingType.FORT_JAVELIN
            FigureType.FORT_MOUNTED.value -> BuildingType.FORT_MOUNTED
            // В C внутренний switch без default: управление падает сюда.
            else -> BuildingType.NONE
        }

        BuildingType.NATIVE_CROPS,
        BuildingType.NATIVE_HUT,
        BuildingType.NATIVE_MEETING,
        BuildingType.BURNING_RUIN -> BuildingType.NONE

        else -> cloneType
    }
}

/**
 * Тип здания для клонирования по смещению клетки (`building_clone_type_from_grid_offset`).
 *
 * Ветвится по битам рельефа в порядке проверок C-оригинала: здание клетки →
 * клонируемый тип здания ([getCloneTypeFromBuilding]); акведук →
 * [BuildingType.AQUEDUCT]; стена → [BuildingType.WALL]; сад →
 * [BuildingType.GARDENS]; дорога → мост через воду (`map_sprite_bridge_at > 6`
 * → [BuildingType.SHIP_BRIDGE], иначе [BuildingType.LOW_BRIDGE]), площадь или
 * земля после землетрясения → [BuildingType.PLAZA], иначе обычная дорога
 * [BuildingType.ROAD]. Ни один бит не выставлен → [BuildingType.NONE].
 *
 * @param gridOffset Смещение клетки на сетке карты, из которой клонируется здание
 * @return Тип здания для клонирования
 */
fun buildingCloneTypeFromGridOffset(gridOffset: Int): BuildingType {
    val terrain = mapTerrainGet(gridOffset)

    if (terrain and TERRAIN_BUILDING != 0) {
        val buildingId = mapBuildingAt(gridOffset)
        if (buildingId != 0) {
            val b = buildingMain(buildingGet(buildingId))
            return getCloneTypeFromBuilding(b)
        }
    } else if (terrain and TERRAIN_AQUEDUCT != 0) {
        return BuildingType.AQUEDUCT
    } else if (terrain and TERRAIN_WALL != 0) {
        return BuildingType.WALL
    } else if (terrain and TERRAIN_GARDEN != 0) {
        return BuildingType.GARDENS
    } else if (terrain and TERRAIN_ROAD != 0) {
        if (terrain and TERRAIN_WATER != 0) {
            if (MapSprite.mapSpriteBridgeAt(gridOffset) > 6) {
                return BuildingType.SHIP_BRIDGE
            }
            return BuildingType.LOW_BRIDGE
        } else if (mapPropertyIsPlazaOrEarthquake(gridOffset) != 0) {
            return BuildingType.PLAZA
        }
        return BuildingType.ROAD
    }

    return BuildingType.NONE
}