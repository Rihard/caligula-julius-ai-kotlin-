package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.city.cityResourceIsStockpiled
import com.bsl90.exp.julius.core.GROUP_BUILDING_FARM_CROPS
import com.bsl90.exp.julius.core.calcDistanceWithPenalty
import com.bsl90.exp.julius.core.imageGroup
import com.bsl90.exp.julius.game.WORKSHOP_NONE
import com.bsl90.exp.julius.game.resourceToWorkshopType
import com.bsl90.exp.julius.map.MapPoint
import com.bsl90.exp.julius.map.mapBuildingTilesAddFarm
import com.bsl90.exp.julius.map.mapPointStoreResult
import com.bsl90.exp.julius.scenario.CLIMATE_NORTHERN
import com.bsl90.exp.julius.scenario.scenarioPropertyClimate

/**
 * Производство ферм и мастерских — полный порт `building/industry.c`
 * (+ `building/industry.h`).
 *
 * Суточный прирост прогресса производства с благословением и проклятием,
 * проверка и запуск нового производства с расходом сырья, благословение /
 * проклятие всех ферм, приём сырья мастерской и подбор ближайшей доступной
 * мастерской под сырьё по дорожной сети.
 *
 * `subtype.workshop_type` (поле union `subtype`, `building/building.h:25`)
 * читается через [Building.subtypeHouseLevel] — union represent-ится
 * отдельными полями, и `buildingCreate` пишет тип переработки мастерской
 * именно туда (см. KDoc файла [Building]).
 *
 * Доступ к `b->data.industry` — через `!!` (образец `data.house!!` в
 * `House.kt`): вызовы идут по зданиям с `outputResourceId != 0` / после
 * проверок состояния, ветка `industry` гарантированно заполнена, как и в C.
 */

/**
 * Максимальный прогресс производства сырья — фермы (`MAX_PROGRESS_RAW` из
 * `building/industry.c:11`). Файловая константа C (`#define` в `.c`, не в
 * `.h`) — `private` по прецеденту `INFINITE` в `building/Barracks.kt`.
 */
private const val MAX_PROGRESS_RAW = 200

/**
 * Максимальный прогресс производства мастерской (`MAX_PROGRESS_WORKSHOP` из
 * `building/industry.c:12`). Файловая константа C — `private`, как
 * [MAX_PROGRESS_RAW].
 */
private const val MAX_PROGRESS_WORKSHOP = 400

/**
 * Начальное значение минимального расстояния при подборе мастерской
 * (`INFINITE` из `building/industry.c:13`). Файловая константа C — `private`
 * (иначе конфликт имён с `private const val INFINITE` в `Barracks.kt` /
 * `Granary.kt`).
 */
private const val INFINITE = 10000

/**
 * Проверяет, является ли здание фермой (`building_is_farm`).
 *
 * Точный перенос `building/industry.c:15–18`: диапазон
 * `BUILDING_WHEAT_FARM..BUILDING_PIG_FARM` (100–105).
 *
 * @param type Тип здания
 * @return `true`, если тип — ферма (пшеничная, овощная, фруктовый сад,
 *   оливковая, виноградник или свинарник)
 */
fun buildingIsFarm(type: BuildingType): Boolean =
    type.value >= BuildingType.WHEAT_FARM.value && type.value <= BuildingType.PIG_FARM.value

/**
 * Проверяет, является ли здание мастерской (`building_is_workshop`).
 *
 * Точный перенос `building/industry.c:20–23`: диапазон
 * `BUILDING_WINE_WORKSHOP..BUILDING_POTTERY_WORKSHOP` (110–114).
 *
 * @param type Тип здания
 * @return `true`, если тип — мастерская (вино, масло, оружие, мебель или
 *   керамика)
 */
fun buildingIsWorkshop(type: BuildingType): Boolean =
    type.value >= BuildingType.WINE_WORKSHOP.value && type.value <= BuildingType.POTTERY_WORKSHOP.value

/**
 * Максимальный прогресс производства здания (`max_progress`).
 *
 * Точный перенос `building/industry.c:25–28`: 400 для мастерской
 * (`subtype.workshop_type != 0`, читается через [Building.subtypeHouseLevel]),
 * 200 иначе.
 *
 * @param b Здание
 * @return Максимальный прогресс производства
 */
private fun maxProgress(b: Building): Int =
    if (b.subtypeHouseLevel != 0) MAX_PROGRESS_WORKSHOP else MAX_PROGRESS_RAW

/**
 * Обновляет изображение угодий фермы (`update_farm_image`).
 *
 * Точный перенос `building/industry.c:30–35`: культура определяется
 * `output_resource_id` (`image_group(GROUP_BUILDING_FARM_CROPS) + 5 *
 * (output_resource_id - 1)`), состояние угодий — текущим прогрессом.
 *
 * @param b Ферма
 */
private fun updateFarmImage(b: Building) {
    mapBuildingTilesAddFarm(
        b.id, b.x, b.y,
        imageGroup(GROUP_BUILDING_FARM_CROPS) + 5 * (b.outputResourceId - 1),
        b.data.industry!!.progress,
    )
}

/**
 * Суточный прирост производства всех ферм и мастерских
 * (`building_industry_update_production`).
 *
 * Точный перенос `building/industry.c:37–74`: обход реестра зданий
 * `1..MAX_BUILDINGS − 1`; для каждого здания в состоянии `IN_USE` с ненулевым
 * `outputResourceId` сбрасывается `hasRawMaterials`, затем начисляется
 * суточный прогресс с учётом проклятия (снимается по одному дню в сутки),
 * благословения (двойной прирост у ферм) и типа здания (карьер по мрамору —
 * половина рабочих), прогресс ограничивается сверху [maxProgress], у ферм
 * обновляется изображение угодий.
 *
 * Единственное отступление (D8): C-локальная `int max` переименована в
 * `maxProgressValue` — имя `max` перекрывало бы stdlib-имя функции и путалось
 * с private-хелпером [maxProgress].
 */
fun buildingIndustryUpdateProduction() {
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.outputResourceId == 0) {
            continue
        }
        b.data.industry!!.hasRawMaterials = 0
        if (b.housesCovered <= 0 || b.numWorkers <= 0) {
            continue
        }
        if (b.subtypeHouseLevel != 0 && b.loadsStored == 0) {
            continue
        }
        if (b.data.industry!!.curseDaysLeft != 0) {
            b.data.industry!!.curseDaysLeft--
        } else {
            if (b.data.industry!!.blessingDaysLeft != 0) {
                b.data.industry!!.blessingDaysLeft--
            }
            if (b.type == BuildingType.MARBLE_QUARRY) {
                b.data.industry!!.progress += b.numWorkers / 2
            } else {
                b.data.industry!!.progress += b.numWorkers
            }
            if (b.data.industry!!.blessingDaysLeft != 0 && buildingIsFarm(b.type)) {
                b.data.industry!!.progress += b.numWorkers
            }
            val maxProgressValue = maxProgress(b)
            if (b.data.industry!!.progress > maxProgressValue) {
                b.data.industry!!.progress = maxProgressValue
            }
            if (buildingIsFarm(b.type)) {
                updateFarmImage(b)
            }
        }
    }
}

/**
 * Суточный прирост производства пшеницы (`building_industry_update_wheat_production`).
 *
 * Точный перенос `building/industry.c:76–100`: при северном климате
 * ([scenarioPropertyClimate] == [CLIMATE_NORTHERN]) выходит немедленно; иначе
 * обходит реестр зданий `1..MAX_BUILDINGS − 1` и для каждой пшеничной фермы
 * (`WHEAT_FARM`) в состоянии `IN_USE` с ненулевым `outputResourceId`,
 * `housesCovered > 0`, `numWorkers > 0` и без проклятия начисляет суточный
 * прогресс (с благословением — двойной), ограничивает его сверху
 * [MAX_PROGRESS_RAW] и обновляет изображение угодий. Проклятая ферма
 * пропускается: проклятие снимается только [buildingBlessFarms] или истечением
 * срока в [buildingIndustryUpdateProduction].
 *
 * Последствие заглушки [scenarioPropertyClimate] (всегда [CLIMATE_CENTRAL]):
 * ветка северного климата мертва — пшеница растёт везде.
 */
fun buildingIndustryUpdateWheatProduction() {
    if (scenarioPropertyClimate() == CLIMATE_NORTHERN) {
        return
    }
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.outputResourceId == 0) {
            continue
        }
        if (b.housesCovered <= 0 || b.numWorkers <= 0) {
            continue
        }
        if (b.type == BuildingType.WHEAT_FARM && b.data.industry!!.curseDaysLeft == 0) {
            b.data.industry!!.progress += b.numWorkers
            if (b.data.industry!!.blessingDaysLeft != 0) {
                b.data.industry!!.progress += b.numWorkers
            }
            if (b.data.industry!!.progress > MAX_PROGRESS_RAW) {
                b.data.industry!!.progress = MAX_PROGRESS_RAW
            }
            updateFarmImage(b)
        }
    }
}

/**
 * Проверяет, произвёл ли здание ресурс (`building_industry_has_produced_resource`).
 *
 * Точный перенос `building/industry.c:102–105`: прогресс >= [maxProgress]
 * (`int building_industry_has_produced_resource(building *b)` из
 * `building/industry.h:13`; вызывается из
 * [com.bsl90.exp.julius.building.spawnFigureIndustry]).
 *
 * @param b Здание промышленного типа
 * @return 1, если ресурс произведён, иначе 0 (сигнатура 0/1 как в C)
 */
fun buildingIndustryHasProducedResource(b: Building): Int =
    if (b.data.industry!!.progress >= maxProgress(b)) 1 else 0

/**
 * Запускает новое производство (`building_industry_start_new_production`).
 *
 * Точный перенос `building/industry.c:107–121`: сбрасывает прогресс; у
 * мастерской (`subtype.workshop_type != 0`) при наличии сырья
 * (`loadsStored > 0`) выставляет `hasRawMaterials = 1` (если грузов больше
 * одного) и уменьшает `loadsStored` на 1; у фермы обновляет изображение
 * угодий (`void building_industry_start_new_production(building *b)` из
 * `building/industry.h:14`; вызывается из
 * [com.bsl90.exp.julius.building.spawnFigureIndustry]).
 *
 * @param b Здание промышленного типа
 */
fun buildingIndustryStartNewProduction(b: Building) {
    b.data.industry!!.progress = 0
    if (b.subtypeHouseLevel != 0) {
        if (b.loadsStored != 0) {
            if (b.loadsStored > 1) {
                b.data.industry!!.hasRawMaterials = 1
            }
            b.loadsStored--
        }
    }
    if (buildingIsFarm(b.type)) {
        updateFarmImage(b)
    }
}

/**
 * Благословляет все фермы (`building_bless_farms`).
 *
 * Точный перенос `building/industry.c:123–134`: обход реестра зданий
 * `1..MAX_BUILDINGS − 1`; для каждого фермы (`buildingIsFarm`) в состоянии
 * `IN_USE` с ненулевым `outputResourceId` — прогресс [MAX_PROGRESS_RAW],
 * проклятие снято, благословение 16 дней, изображение угодий обновлено.
 */
fun buildingBlessFarms() {
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.IN_USE.value && b.outputResourceId != 0 && buildingIsFarm(b.type)) {
            b.data.industry!!.progress = MAX_PROGRESS_RAW
            b.data.industry!!.curseDaysLeft = 0
            b.data.industry!!.blessingDaysLeft = 16
            updateFarmImage(b)
        }
    }
}

/**
 * Проклинает все фермы (`building_curse_farms`).
 *
 * Точный перенос `building/industry.c:136–147`: обход реестра зданий
 * `1..MAX_BUILDINGS − 1`; для каждого фермы (`buildingIsFarm`) в состоянии
 * `IN_USE` с ненулевым `outputResourceId` — прогресс 0, благословение снято,
 * проклятие 48 дней при `bigCurse != 0` иначе 4, изображение угодий обновлено.
 *
 * @param bigCurse Большое проклятие (C `int big_curse`, проверка `!= 0`)
 */
fun buildingCurseFarms(bigCurse: Int) {
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.IN_USE.value && b.outputResourceId != 0 && buildingIsFarm(b.type)) {
            b.data.industry!!.progress = 0
            b.data.industry!!.blessingDaysLeft = 0
            b.data.industry!!.curseDaysLeft = if (bigCurse != 0) 48 else 4
            updateFarmImage(b)
        }
    }
}

/**
 * Принимает сырьё мастерской (`building_workshop_add_raw_material`).
 *
 * Точный перенос `building/industry.c:149–154`: при `b.id > 0` и типе
 * мастерская увеличивает `loadsStored` на 1.
 *
 * Известный баг оригинала (сохранён, комментарий `// BUG: any raw material
 * accepted` в C): любое сырьё принимается без проверки соответствия типу
 * переработки — мастерская не проверяет, что груз соответствует её
 * `subtype.workshop_type`.
 *
 * @param b Здание (мастерская или нет)
 */
fun buildingWorkshopAddRawMaterial(b: Building) {
    if (b.id > 0 && buildingIsWorkshop(b.type)) {
        b.loadsStored++ // BUG: any raw material accepted
    }
}

/**
 * Подбирает ближайшую свободную мастерскую под сырьё (`building_get_workshop_for_raw_material_with_room`).
 *
 * Точный перенос `building/industry.c:156–192`: если ресурс на складе
 * ([cityResourceIsStockpiled] — заглушка, всегда `false`) или не перерабатывается
 * ([resourceToWorkshopType] == [WORKSHOP_NONE]) — возвращает 0; иначе обходит
 * реестр зданий `1..MAX_BUILDINGS − 1` и среди кандидатов (мастерская в
 * состоянии `IN_USE` с дорожным доступом, типом переработки
 * `subtype.workshop_type == outputType`, той же дорожной сетью и свободным
 * слотом `loadsStored < 2`) выбирает с минимальным расстоянием
 * [calcDistanceWithPenalty] плюс 20 кандидатам с `loadsStored > 0`
 * (предпочтение пустых слотов). Точка дорожного доступа выбранной мастерской
 * записывается в [dst] через [mapPointStoreResult].
 *
 * @param x Координата X точки назначения
 * @param y Координата Y точки назначения
 * @param resource Тип сырья
 * @param distanceFromEntry Расстояние точки назначения до входа
 * @param roadNetworkId Идентификатор дорожной сети
 * @param dst Точка для записи координат дорожного доступа (C-указатель
 *   `map_point *dst`)
 * @return Идентификатор выбранной мастерской или 0, если не найдено
 */
fun buildingGetWorkshopForRawMaterialWithRoom(
    x: Int,
    y: Int,
    resource: Int,
    distanceFromEntry: Int,
    roadNetworkId: Int,
    dst: MapPoint,
): Int {
    if (cityResourceIsStockpiled(resource)) {
        return 0
    }
    val outputType = resourceToWorkshopType(resource)
    if (outputType == WORKSHOP_NONE) {
        return 0
    }
    var minDist = INFINITE
    var minBuilding: Building? = null
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || !buildingIsWorkshop(b.type)) {
            continue
        }
        if (b.hasRoadAccess == 0 || b.distanceFromEntry <= 0) {
            continue
        }
        if (b.subtypeHouseLevel == outputType && b.roadNetworkId == roadNetworkId && b.loadsStored < 2) {
            var dist = calcDistanceWithPenalty(b.x, b.y, x, y, distanceFromEntry, b.distanceFromEntry)
            if (b.loadsStored > 0) {
                dist += 20
            }
            if (dist < minDist) {
                minDist = dist
                minBuilding = b
            }
        }
    }
    if (minBuilding != null) {
        mapPointStoreResult(minBuilding.roadAccessX, minBuilding.roadAccessY, dst)
        return minBuilding.id
    }
    return 0
}

/**
 * Подбирает ближайшую мастерскую под сырьё (`building_get_workshop_for_raw_material`).
 *
 * Точный перенос `building/industry.c:194–228`: работает как
 * [buildingGetWorkshopForRawMaterialWithRoom], но без фильтра свободного слота
 * и с расстоянием `10 * loadsStored + calcDistanceWithPenalty(...)` — штраф
 * загрузки вместо предпочтения пустых слотов. Точка дорожного доступа
 * выбранной мастерской записывается в [dst] через [mapPointStoreResult].
 *
 * @param x Координата X точки назначения
 * @param y Координата Y точки назначения
 * @param resource Тип сырья
 * @param distanceFromEntry Расстояние точки назначения до входа
 * @param roadNetworkId Идентификатор дорожной сети
 * @param dst Точка для записи координат дорожного доступа (C-указатель
 *   `map_point *dst`)
 * @return Идентификатор выбранной мастерской или 0, если не найдено
 */
fun buildingGetWorkshopForRawMaterial(
    x: Int,
    y: Int,
    resource: Int,
    distanceFromEntry: Int,
    roadNetworkId: Int,
    dst: MapPoint,
): Int {
    if (cityResourceIsStockpiled(resource)) {
        return 0
    }
    val outputType = resourceToWorkshopType(resource)
    if (outputType == WORKSHOP_NONE) {
        return 0
    }
    var minDist = INFINITE
    var minBuilding: Building? = null
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || !buildingIsWorkshop(b.type)) {
            continue
        }
        if (b.hasRoadAccess == 0 || b.distanceFromEntry <= 0) {
            continue
        }
        if (b.subtypeHouseLevel == outputType && b.roadNetworkId == roadNetworkId) {
            val dist = 10 * b.loadsStored +
                calcDistanceWithPenalty(b.x, b.y, x, y, distanceFromEntry, b.distanceFromEntry)
            if (dist < minDist) {
                minDist = dist
                minBuilding = b
            }
        }
    }
    if (minBuilding != null) {
        mapPointStoreResult(minBuilding.roadAccessX, minBuilding.roadAccessY, dst)
        return minBuilding.id
    }
    return 0
}