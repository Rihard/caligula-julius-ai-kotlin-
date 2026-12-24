package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.city.TRADE_STATUS_IMPORT
import com.bsl90.exp.julius.city.ResourceType
import com.bsl90.exp.julius.city.WARNING_BUILD_ACTOR_COLONY
import com.bsl90.exp.julius.city.WARNING_BUILD_BARRACKS
import com.bsl90.exp.julius.city.WARNING_BUILD_CHARIOT_MAKER
import com.bsl90.exp.julius.city.WARNING_BUILD_CLAY_PIT
import com.bsl90.exp.julius.city.WARNING_BUILD_GLADIATOR_SCHOOL
import com.bsl90.exp.julius.city.WARNING_BUILD_IRON_MINE
import com.bsl90.exp.julius.city.WARNING_BUILD_LION_HOUSE
import com.bsl90.exp.julius.city.WARNING_BUILD_MARKET
import com.bsl90.exp.julius.city.WARNING_BUILD_OLIVE_FARM
import com.bsl90.exp.julius.city.WARNING_BUILD_TIMBER_YARD
import com.bsl90.exp.julius.city.WARNING_BUILD_VINES_FARM
import com.bsl90.exp.julius.city.WARNING_CLAY_NEEDED
import com.bsl90.exp.julius.city.WARNING_CONNECT_TO_RESERVOIR
import com.bsl90.exp.julius.city.WARNING_IRON_NEEDED
import com.bsl90.exp.julius.city.WARNING_MORE_FOOD_NEEDED
import com.bsl90.exp.julius.city.WARNING_OLIVES_NEEDED
import com.bsl90.exp.julius.city.WARNING_OPEN_TRADE_TO_IMPORT
import com.bsl90.exp.julius.city.WARNING_PLACE_RESERVOIR_NEXT_TO_WATER
import com.bsl90.exp.julius.city.WARNING_ROAD_ACCESS_NEEDED
import com.bsl90.exp.julius.city.WARNING_SENTRIES_NEED_WALL
import com.bsl90.exp.julius.city.WARNING_TIMBER_NEEDED
import com.bsl90.exp.julius.city.WARNING_TRADE_IMPORT_RESOURCE
import com.bsl90.exp.julius.city.WARNING_VINES_NEEDED
import com.bsl90.exp.julius.city.WARNING_WATER_PIPE_ACCESS_NEEDED
import com.bsl90.exp.julius.city.WARNING_WEAPONS_NEEDED
import com.bsl90.exp.julius.city.WARNING_WORKERS_NEEDED
import com.bsl90.exp.julius.city.cityLaborWorkersNeeded
import com.bsl90.exp.julius.city.cityPopulation
import com.bsl90.exp.julius.city.cityResourceCount
import com.bsl90.exp.julius.city.cityResourceFoodPercentageProduced
import com.bsl90.exp.julius.city.cityResourceTradeStatus
import com.bsl90.exp.julius.city.cityWarningShow
import com.bsl90.exp.julius.empire.empireCanImportResource
import com.bsl90.exp.julius.empire.empireCanProduceResource
import com.bsl90.exp.julius.map.TERRAIN_RESERVOIR_RANGE
import com.bsl90.exp.julius.map.mapGridDelta
import com.bsl90.exp.julius.map.mapGridOffset
import com.bsl90.exp.julius.map.mapHasRoadAccess
import com.bsl90.exp.julius.map.mapHasRoadAccessHippodrome
import com.bsl90.exp.julius.map.mapTerrainIs
import com.bsl90.exp.julius.map.mapTerrainIsAdjacentToWall
import com.bsl90.exp.julius.scenario.scenarioPropertyRomeSuppliesWheat

/**
 * Предупреждения размещения здания — порт `building/construction_warning.c`
 * (+ `building/construction_warning.h`).
 *
 * Один C-модуль — один Kotlin-файл: «мягкие» подсказки игроку при размещении
 * здания (дорога, вода, работники, рынок, казармы, оружие, стена, ресурсы для
 * мастерских, продовольствие, резервуар). В отличие от жёстких проверок
 * `building/construction_building.c`, предупреждения не блокируют размещение,
 * а только показываются через [cityWarningShow].
 *
 * Файловое состояние `static int has_warning` (C: `construction_warning.c:18`)
 * → файловый [hasWarning]: показывается не более одного предупреждения за
 * серию проверок — первое сработавшее «съедает» остальные. Гейт `hasWarning == 0`
 * стоит на входе проверок, как в C; **расхождение с обобщением**: в C-оригинале
 * [checkRoadAccess] и пять ресурсных проверок мастерских (`checkIronAccess` и
 * аналогичные) гейта на входе **не имеют** — они выполняются всегда (сохранено
 * как в C, см. KDoc соответствующих функций).
 *
 * Вызывается из [buildingConstructionPlaceBuilding] (`check_all` —
 * `construction_building.c:605`) и из кода размещения `building/construction.c`
 * (`reset`, `check_food_stocks`, `check_reservoir` — модуль ещё не портирован).
 */

/**
 * Флаг показанного предупреждения (C: `static int has_warning = 0`,
 * `construction_warning.c:18`).
 *
 * Живёт на уровне файла (как translation unit в C); сбрасывается только
 * [buildingConstructionWarningReset].
 */
private var hasWarning = 0

/**
 * Сбрасывает флаг показанного предупреждения
 * (`building_construction_warning_reset`).
 *
 * Точный перенос `construction_warning.c:20–23`: `has_warning = 0` —
 * следующий цикл проверок снова может показать предупреждение. Вызывается из
 * кода размещения (`building/construction.c:565`) перед серией проверок.
 */
fun buildingConstructionWarningReset() {
    hasWarning = 0
}

/**
 * Показывает предупреждение и поднимает флаг
 * (C: `static void show(warning_type warning)`, `construction_warning.c:25–29`).
 *
 * Гейта `hasWarning` **не проверяет** — защита от повторного показа стоит на
 * входе каждой проверки-хелпера. Поэтому ресурсные проверки мастерских
 * показывают два предупреждения подряд (основное + совет), а не одно.
 *
 * @param warning Тип предупреждения (константа `WARNING_*` из `city/Warning.kt`)
 */
private fun show(warning: Int) {
    cityWarningShow(warning)
    hasWarning = 1
}

/**
 * Проверяет доступ к дороге (`check_road_access`, `construction_warning.c:31–61`).
 *
 * Точный перенос: 13 типов без требования дороги — ранний `return`; иначе
 * поиск дороги [mapHasRoadAccess] (для `HIPPODROME` —
 * [mapHasRoadAccessHippodrome]); если дороги нет —
 * [WARNING_ROAD_ACCESS_NEEDED].
 *
 * Странности оригинала:
 * - ветка `WAREHOUSE` повторяет **тот же самый вызов**
 *   [mapHasRoadAccess], что и первая ветка — мёртвый код (если первый вызов
 *   вернул 0, второй идентичный тоже вернёт 0); сохранена как есть;
 * - в C-оригинале у проверки **нет гейта** `hasWarning == 0` (в отличие от
 *   остальных проверок) — выполняется всегда; сохранено как в C.
 *
 * @param type Тип здания
 * @param x Координата X
 * @param y Координата Y
 * @param size Размер здания в клетках
 */
private fun checkRoadAccess(type: BuildingType, x: Int, y: Int, size: Int) {
    when (type) {
        BuildingType.SMALL_STATUE,
        BuildingType.MEDIUM_STATUE,
        BuildingType.LARGE_STATUE,
        BuildingType.FOUNTAIN,
        BuildingType.WELL,
        BuildingType.RESERVOIR,
        BuildingType.GATEHOUSE,
        BuildingType.TRIUMPHAL_ARCH,
        BuildingType.HOUSE_VACANT_LOT,
        BuildingType.FORT,
        BuildingType.FORT_LEGIONARIES,
        BuildingType.FORT_JAVELIN,
        BuildingType.FORT_MOUNTED -> return

        else -> {}
    }

    var hasRoad = 0
    if (mapHasRoadAccess(x, y, size, null) != 0) {
        hasRoad = 1
    } else if (type == BuildingType.WAREHOUSE && mapHasRoadAccess(x, y, size, null) != 0) {
        // Мёртвый код оригинала: тот же вызов, что и в первой ветке.
        hasRoad = 1
    } else if (type == BuildingType.HIPPODROME && mapHasRoadAccessHippodrome(x, y, null) != 0) {
        hasRoad = 1
    }
    if (hasRoad == 0) {
        show(WARNING_ROAD_ACCESS_NEEDED)
    }
}

/**
 * Проверяет доступ воды для фонтана и терм (`check_water`,
 * `construction_warning.c:63–83`).
 *
 * Точный перенос: для `FOUNTAIN` и `BATHHOUSE` — бит [TERRAIN_RESERVOIR_RANGE]
 * в собственной клетке ([mapGridOffset] + [mapTerrainIs]); для терм
 * дополнительно — три соседние клетки `(1, 0)`, `(0, 1)`, `(1, 1)`
 * (`mapGridOffset + mapGridDelta(dx, dy)`). Если воды нет —
 * [WARNING_WATER_PIPE_ACCESS_NEEDED].
 *
 * Странность оригинала: термы проверяют только **три** соседние клетки, а не
 * все восемь; сохранено как в C.
 *
 * @param type Тип здания
 * @param x Координата X
 * @param y Координата Y
 */
private fun checkWater(type: BuildingType, x: Int, y: Int) {
    if (hasWarning == 0) {
        if (type == BuildingType.FOUNTAIN || type == BuildingType.BATHHOUSE) {
            val gridOffset = mapGridOffset(x, y)
            var hasWater = 0
            if (mapTerrainIs(gridOffset, TERRAIN_RESERVOIR_RANGE) != 0) {
                hasWater = 1
            } else if (type == BuildingType.BATHHOUSE) {
                if (mapTerrainIs(gridOffset + mapGridDelta(1, 0), TERRAIN_RESERVOIR_RANGE) != 0 ||
                    mapTerrainIs(gridOffset + mapGridDelta(0, 1), TERRAIN_RESERVOIR_RANGE) != 0 ||
                    mapTerrainIs(gridOffset + mapGridDelta(1, 1), TERRAIN_RESERVOIR_RANGE) != 0) {
                    hasWater = 1
                }
            }
            if (hasWater == 0) {
                show(WARNING_WATER_PIPE_ACCESS_NEEDED)
            }
        }
    }
}

/**
 * Проверяет нехватку работников (`check_workers`, `construction_warning.c:85–92`).
 *
 * Точный перенос: если тип не `WELL` и не форт ([buildingIsFort]), у модели
 * здания [ModelRegistry.modelGetBuilding] `laborers > 0` и нужных работников
 * [cityLaborWorkersNeeded] `>= 10` — [WARNING_WORKERS_NEEDED].
 *
 * Ветка мертва до переноса `building/model.c`: [ModelRegistry.modelGetBuilding]
 * — заглушка с `laborers = 0`, а [cityLaborWorkersNeeded] → 0.
 *
 * @param type Тип здания
 */
private fun checkWorkers(type: BuildingType) {
    if (hasWarning == 0 && type != BuildingType.WELL && !buildingIsFort(type)) {
        if (ModelRegistry.modelGetBuilding(type).laborers > 0 && cityLaborWorkersNeeded() >= 10) {
            show(WARNING_WORKERS_NEEDED)
        }
    }
}

/**
 * Проверяет рынок для зернохранилища (`check_market`, `construction_warning.c:94–101`).
 *
 * Точный перенос: если тип `GRANARY` и активных рынков нет
 * ([buildingCountActive] `<= 0`) — [WARNING_BUILD_MARKET].
 *
 * @param type Тип здания
 */
private fun checkMarket(type: BuildingType) {
    if (hasWarning == 0 && type == BuildingType.GRANARY) {
        if (buildingCountActive(BuildingType.MARKET) <= 0) {
            show(WARNING_BUILD_MARKET)
        }
    }
}

/**
 * Проверяет казармы для форта (`check_barracks`, `construction_warning.c:103–110`).
 *
 * Точный перенос: если тип — форт ([buildingIsFort]) и активных казарм нет
 * ([buildingCountActive] `<= 0`) — [WARNING_BUILD_BARRACKS].
 *
 * @param type Тип здания
 */
private fun checkBarracks(type: BuildingType) {
    if (hasWarning == 0) {
        if (buildingIsFort(type) && buildingCountActive(BuildingType.BARRACKS) <= 0) {
            show(WARNING_BUILD_BARRACKS)
        }
    }
}

/**
 * Проверяет оружие для казарм (`check_weapons_access`, `construction_warning.c:112–119`).
 *
 * Точный перенос: если тип `BARRACKS` и оружия в городе нет
 * ([cityResourceCount] `<= 0`) — [WARNING_WEAPONS_NEEDED].
 *
 * @param type Тип здания
 */
private fun checkWeaponsAccess(type: BuildingType) {
    if (hasWarning == 0 && type == BuildingType.BARRACKS) {
        if (cityResourceCount(ResourceType.WEAPONS.value) <= 0) {
            show(WARNING_WEAPONS_NEEDED)
        }
    }
}

/**
 * Проверяет стену для башни (`check_wall`, `construction_warning.c:121–128`).
 *
 * Точный перенос: если тип `TOWER` и клетка не примыкает к стене
 * ([mapTerrainIsAdjacentToWall] `== 0`) — [WARNING_SENTRIES_NEED_WALL].
 *
 * @param type Тип здания
 * @param x Координата X
 * @param y Координата Y
 * @param size Размер здания в клетках
 */
private fun checkWall(type: BuildingType, x: Int, y: Int, size: Int) {
    if (hasWarning == 0 && type == BuildingType.TOWER) {
        if (mapTerrainIsAdjacentToWall(x, y, size) == 0) {
            show(WARNING_SENTRIES_NEED_WALL)
        }
    }
}

/**
 * Проверяет колонию актёров для театра (`check_actor_access`,
 * `construction_warning.c:130–137`).
 *
 * Точный перенос: если тип `THEATER` и активной колонии актёров нет
 * ([buildingCountActive] `<= 0`) — [WARNING_BUILD_ACTOR_COLONY].
 *
 * @param type Тип здания
 */
private fun checkActorAccess(type: BuildingType) {
    if (hasWarning == 0 && type == BuildingType.THEATER) {
        if (buildingCountActive(BuildingType.ACTOR_COLONY) <= 0) {
            show(WARNING_BUILD_ACTOR_COLONY)
        }
    }
}

/**
 * Проверяет школу гладиаторов для амфитеатра (`check_gladiator_access`,
 * `construction_warning.c:139–146`).
 *
 * Точный перенос: если тип `AMPHITHEATER` и активной школы гладиаторов нет
 * ([buildingCountActive] `<= 0`) — [WARNING_BUILD_GLADIATOR_SCHOOL].
 *
 * @param type Тип здания
 */
private fun checkGladiatorAccess(type: BuildingType) {
    if (hasWarning == 0 && type == BuildingType.AMPHITHEATER) {
        if (buildingCountActive(BuildingType.GLADIATOR_SCHOOL) <= 0) {
            show(WARNING_BUILD_GLADIATOR_SCHOOL)
        }
    }
}

/**
 * Проверяет дом львов для колизея (`check_lion_access`,
 * `construction_warning.c:148–155`).
 *
 * Точный перенос: если тип `COLOSSEUM` и активного дома львов нет
 * ([buildingCountActive] `<= 0`) — [WARNING_BUILD_LION_HOUSE].
 *
 * @param type Тип здания
 */
private fun checkLionAccess(type: BuildingType) {
    if (hasWarning == 0 && type == BuildingType.COLOSSEUM) {
        if (buildingCountActive(BuildingType.LION_HOUSE) <= 0) {
            show(WARNING_BUILD_LION_HOUSE)
        }
    }
}

/**
 * Проверяет мастерскую колесниц для ипподрома (`check_charioteer_access`,
 * `construction_warning.c:157–164`).
 *
 * Точный перенос: если тип `HIPPODROME` и активной мастерской колесниц нет
 * ([buildingCountActive] `<= 0`) — [WARNING_BUILD_CHARIOT_MAKER].
 *
 * @param type Тип здания
 */
private fun checkCharioteerAccess(type: BuildingType) {
    if (hasWarning == 0 && type == BuildingType.HIPPODROME) {
        if (buildingCountActive(BuildingType.CHARIOT_MAKER) <= 0) {
            show(WARNING_BUILD_CHARIOT_MAKER)
        }
    }
}

/**
 * Проверяет доступ железа для кузницы (`check_iron_access`,
 * `construction_warning.c:166–181`).
 *
 * Точный перенос: если тип `WEAPONS_WORKSHOP` и активных добывающих зданий
 * железа нет ([buildingCountIndustryActive] `<= 0`) и оружие с железом в городе
 * отсутствуют ([cityResourceCount] обоих `<= 0`) — основное предупреждение
 * [WARNING_IRON_NEEDED], затем одно уточняющее (совет): империя может
 * производить → [WARNING_BUILD_IRON_MINE]; иначе импорт невозможен →
 * [WARNING_OPEN_TRADE_TO_IMPORT]; иначе торговля не настроена на импорт →
 * [WARNING_TRADE_IMPORT_RESOURCE].
 *
 * Странности оригинала:
 * - [show] вызывается **дважды подряд** (основное + совет) — [show] не
 *   проверяет [hasWarning];
 * - в C-оригинале у проверки **нет гейта** `hasWarning == 0` — выполняется
 *   всегда; сохранено как в C.
 *
 * @param type Тип здания
 */
private fun checkIronAccess(type: BuildingType) {
    if (type == BuildingType.WEAPONS_WORKSHOP &&
        buildingCountIndustryActive(ResourceType.IRON.value) <= 0) {
        if (cityResourceCount(ResourceType.WEAPONS.value) <= 0 && cityResourceCount(ResourceType.IRON.value) <= 0) {
            show(WARNING_IRON_NEEDED)
            if (empireCanProduceResource(ResourceType.IRON.value) != 0) {
                show(WARNING_BUILD_IRON_MINE)
            } else if (empireCanImportResource(ResourceType.IRON.value) == 0) {
                show(WARNING_OPEN_TRADE_TO_IMPORT)
            } else if (cityResourceTradeStatus(ResourceType.IRON.value) != TRADE_STATUS_IMPORT) {
                show(WARNING_TRADE_IMPORT_RESOURCE)
            }
        }
    }
}

/**
 * Проверяет доступ винограда для винной мастерской (`check_vines_access`,
 * `construction_warning.c:183–198`).
 *
 * Точный перенос: если тип `WINE_WORKSHOP` и активных добывающих зданий
 * винограда нет ([buildingCountIndustryActive] `<= 0`) и вино с виноградом в
 * городе отсутствуют ([cityResourceCount] обоих `<= 0`) — основное
 * предупреждение [WARNING_VINES_NEEDED], затем одно уточняющее (совет):
 * империя может производить → [WARNING_BUILD_VINES_FARM]; иначе импорт
 * невозможен → [WARNING_OPEN_TRADE_TO_IMPORT]; иначе торговля не настроена на
 * импорт → [WARNING_TRADE_IMPORT_RESOURCE].
 *
 * Странности оригинала: [show] вызывается **дважды подряд**; гейта
 * `hasWarning == 0` в C-оригинале **нет** — сохранено как в C (см.
 * [checkIronAccess]).
 *
 * @param type Тип здания
 */
private fun checkVinesAccess(type: BuildingType) {
    if (type == BuildingType.WINE_WORKSHOP &&
        buildingCountIndustryActive(ResourceType.VINES.value) <= 0) {
        if (cityResourceCount(ResourceType.WINE.value) <= 0 && cityResourceCount(ResourceType.VINES.value) <= 0) {
            show(WARNING_VINES_NEEDED)
            if (empireCanProduceResource(ResourceType.VINES.value) != 0) {
                show(WARNING_BUILD_VINES_FARM)
            } else if (empireCanImportResource(ResourceType.VINES.value) == 0) {
                show(WARNING_OPEN_TRADE_TO_IMPORT)
            } else if (cityResourceTradeStatus(ResourceType.VINES.value) != TRADE_STATUS_IMPORT) {
                show(WARNING_TRADE_IMPORT_RESOURCE)
            }
        }
    }
}

/**
 * Проверяет доступ оливок для маслодельни (`check_olives_access`,
 * `construction_warning.c:200–215`).
 *
 * Точный перенос: если тип `OIL_WORKSHOP` и активных добывающих зданий оливок
 * нет ([buildingCountIndustryActive] `<= 0`) и масло с оливками в городе
 * отсутствуют ([cityResourceCount] обоих `<= 0`) — основное предупреждение
 * [WARNING_OLIVES_NEEDED], затем одно уточняющее (совет): империя может
 * производить → [WARNING_BUILD_OLIVE_FARM]; иначе импорт невозможен →
 * [WARNING_OPEN_TRADE_TO_IMPORT]; иначе торговля не настроена на импорт →
 * [WARNING_TRADE_IMPORT_RESOURCE].
 *
 * Странности оригинала: [show] вызывается **дважды подряд**; гейта
 * `hasWarning == 0` в C-оригинале **нет** — сохранено как в C (см.
 * [checkIronAccess]).
 *
 * @param type Тип здания
 */
private fun checkOlivesAccess(type: BuildingType) {
    if (type == BuildingType.OIL_WORKSHOP &&
        buildingCountIndustryActive(ResourceType.OLIVES.value) <= 0) {
        if (cityResourceCount(ResourceType.OIL.value) <= 0 && cityResourceCount(ResourceType.OLIVES.value) <= 0) {
            show(WARNING_OLIVES_NEEDED)
            if (empireCanProduceResource(ResourceType.OLIVES.value) != 0) {
                show(WARNING_BUILD_OLIVE_FARM)
            } else if (empireCanImportResource(ResourceType.OLIVES.value) == 0) {
                show(WARNING_OPEN_TRADE_TO_IMPORT)
            } else if (cityResourceTradeStatus(ResourceType.OLIVES.value) != TRADE_STATUS_IMPORT) {
                show(WARNING_TRADE_IMPORT_RESOURCE)
            }
        }
    }
}

/**
 * Проверяет доступ древесины для мебельной мастерской (`check_timber_access`,
 * `construction_warning.c:217–232`).
 *
 * Точный перенос: если тип `FURNITURE_WORKSHOP` и активных добывающих зданий
 * древесины нет ([buildingCountIndustryActive] `<= 0`) и мебель с древесиной в
 * городе отсутствуют ([cityResourceCount] обоих `<= 0`) — основное
 * предупреждение [WARNING_TIMBER_NEEDED], затем одно уточняющее (совет):
 * империя может производить → [WARNING_BUILD_TIMBER_YARD]; иначе импорт
 * невозможен → [WARNING_OPEN_TRADE_TO_IMPORT]; иначе торговля не настроена на
 * импорт → [WARNING_TRADE_IMPORT_RESOURCE].
 *
 * Странности оригинала: [show] вызывается **дважды подряд**; гейта
 * `hasWarning == 0` в C-оригинале **нет** — сохранено как в C (см.
 * [checkIronAccess]).
 *
 * @param type Тип здания
 */
private fun checkTimberAccess(type: BuildingType) {
    if (type == BuildingType.FURNITURE_WORKSHOP &&
        buildingCountIndustryActive(ResourceType.TIMBER.value) <= 0) {
        if (cityResourceCount(ResourceType.FURNITURE.value) <= 0 && cityResourceCount(ResourceType.TIMBER.value) <= 0) {
            show(WARNING_TIMBER_NEEDED)
            if (empireCanProduceResource(ResourceType.TIMBER.value) != 0) {
                show(WARNING_BUILD_TIMBER_YARD)
            } else if (empireCanImportResource(ResourceType.TIMBER.value) == 0) {
                show(WARNING_OPEN_TRADE_TO_IMPORT)
            } else if (cityResourceTradeStatus(ResourceType.TIMBER.value) != TRADE_STATUS_IMPORT) {
                show(WARNING_TRADE_IMPORT_RESOURCE)
            }
        }
    }
}

/**
 * Проверяет доступ глины для гончарной мастерской (`check_clay_access`,
 * `construction_warning.c:234–249`).
 *
 * Точный перенос: если тип `POTTERY_WORKSHOP` и активных добывающих зданий
 * глины нет ([buildingCountIndustryActive] `<= 0`) и керамика с глиной в городе
 * отсутствуют ([cityResourceCount] обоих `<= 0`) — основное предупреждение
 * [WARNING_CLAY_NEEDED], затем одно уточняющее (совет): империя может
 * производить → [WARNING_BUILD_CLAY_PIT]; иначе импорт невозможен →
 * [WARNING_OPEN_TRADE_TO_IMPORT]; иначе торговля не настроена на импорт →
 * [WARNING_TRADE_IMPORT_RESOURCE].
 *
 * Странности оригинала: [show] вызывается **дважды подряд**; гейта
 * `hasWarning == 0` в C-оригинале **нет** — сохранено как в C (см.
 * [checkIronAccess]).
 *
 * @param type Тип здания
 */
private fun checkClayAccess(type: BuildingType) {
    if (type == BuildingType.POTTERY_WORKSHOP &&
        buildingCountIndustryActive(ResourceType.CLAY.value) <= 0) {
        if (cityResourceCount(ResourceType.POTTERY.value) <= 0 && cityResourceCount(ResourceType.CLAY.value) <= 0) {
            show(WARNING_CLAY_NEEDED)
            if (empireCanProduceResource(ResourceType.CLAY.value) != 0) {
                show(WARNING_BUILD_CLAY_PIT)
            } else if (empireCanImportResource(ResourceType.CLAY.value) == 0) {
                show(WARNING_OPEN_TRADE_TO_IMPORT)
            } else if (cityResourceTradeStatus(ResourceType.CLAY.value) != TRADE_STATUS_IMPORT) {
                show(WARNING_TRADE_IMPORT_RESOURCE)
            }
        }
    }
}

/**
 * Проверяет все предупреждения размещения
 * (`building_construction_warning_check_all`, `construction_warning.c:251–274`).
 *
 * Точный перенос: 17 проверок в порядке C-оригинала. Порядок значим: при
 * заблокированном флаге [hasWarning] выполняется первая сработавшая проверка.
 *
 * @param type Тип здания
 * @param x Координата X
 * @param y Координата Y
 * @param size Размер здания в клетках
 */
fun buildingConstructionWarningCheckAll(type: BuildingType, x: Int, y: Int, size: Int) {
    buildingConstructionWarningCheckFoodStocks(type)
    checkWorkers(type)
    checkMarket(type)
    checkActorAccess(type)
    checkGladiatorAccess(type)
    checkLionAccess(type)
    checkCharioteerAccess(type)

    checkBarracks(type)
    checkWeaponsAccess(type)

    checkWall(type, x, y, size)
    checkWater(type, x, y)

    checkIronAccess(type)
    checkVinesAccess(type)
    checkOlivesAccess(type)
    checkTimberAccess(type)
    checkClayAccess(type)

    checkRoadAccess(type, x, y, size)
}

/**
 * Проверяет продовольствие для пустого участка
 * (`building_construction_warning_check_food_stocks`,
 * `construction_warning.c:276–285`).
 *
 * Точный перенос: если тип `HOUSE_VACANT_LOT`, население города
 * ([cityPopulation] `>= 200`), Рим не поставляет пшеницу
 * ([scenarioPropertyRomeSuppliesWheat] `== 0`) и доля произведённого
 * продовольствия ([cityResourceFoodPercentageProduced] `<= 95`) —
 * [WARNING_MORE_FOOD_NEEDED].
 *
 * Вызывается из [buildingConstructionWarningCheckAll] первым и из кода
 * размещения (`building/construction.c:112`).
 *
 * @param type Тип здания
 */
fun buildingConstructionWarningCheckFoodStocks(type: BuildingType) {
    if (hasWarning == 0 && type == BuildingType.HOUSE_VACANT_LOT) {
        if (cityPopulation() >= 200 && scenarioPropertyRomeSuppliesWheat() == 0) {
            if (cityResourceFoodPercentageProduced() <= 95) {
                show(WARNING_MORE_FOOD_NEEDED)
            }
        }
    }
}

/**
 * Проверяет резервуар (`building_construction_warning_check_reservoir`,
 * `construction_warning.c:287–296`).
 *
 * Точный перенос: если тип `RESERVOIR` и активные резервуары уже есть
 * ([buildingCountActive] `!= 0`) — [WARNING_CONNECT_TO_RESERVOIR], иначе —
 * [WARNING_PLACE_RESERVOIR_NEXT_TO_WATER].
 *
 * Странность оригинала: логика инвертирована относительно названий
 * предупреждений («подключай к существующему», иначе «ставь рядом с водой»);
 * сохранено как в C. Вызывается из кода размещения
 * (`building/construction.c:665`), не входит в [buildingConstructionWarningCheckAll].
 *
 * @param type Тип здания
 */
fun buildingConstructionWarningCheckReservoir(type: BuildingType) {
    if (hasWarning == 0 && type == BuildingType.RESERVOIR) {
        if (buildingCountActive(BuildingType.RESERVOIR) != 0) {
            show(WARNING_CONNECT_TO_RESERVOIR)
        } else {
            show(WARNING_PLACE_RESERVOIR_NEXT_TO_WATER)
        }
    }
}