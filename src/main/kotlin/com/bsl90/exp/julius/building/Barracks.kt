package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.city.ResourceType
import com.bsl90.exp.julius.city.cityBuildingsGetBarracks
import com.bsl90.exp.julius.city.cityMilitaryHasLegionaryLegions
import com.bsl90.exp.julius.city.cityResourceIsStockpiled
import com.bsl90.exp.julius.core.Buffer
import com.bsl90.exp.julius.core.DirectionType
import com.bsl90.exp.julius.core.calcMaximumDistance
import com.bsl90.exp.julius.figure.FIGURE_ACTION_81_SOLDIER_GOING_TO_FORT
import com.bsl90.exp.julius.figure.FIGURE_ACTION_85_SOLDIER_GOING_TO_MILITARY_ACADEMY
import com.bsl90.exp.julius.figure.FIGURE_ACTION_174_TOWER_SENTRY_GOING_TO_TOWER
import com.bsl90.exp.julius.figure.FIGURE_STATE_DEAD
import com.bsl90.exp.julius.figure.FigureType
import com.bsl90.exp.julius.figure.LegionRecruitType
import com.bsl90.exp.julius.figure.MAX_FORMATIONS
import com.bsl90.exp.julius.figure.formationCalculateFigures
import com.bsl90.exp.julius.figure.formationGet
import com.bsl90.exp.julius.figure.figureCreate
import com.bsl90.exp.julius.map.MapPoint
import com.bsl90.exp.julius.map.mapGridHasRoadAccess
import com.bsl90.exp.julius.map.mapGridOffset

/**
 * Казармы: добор солдат в легионы и наблюдатели в башни.
 *
 * Точный перенос `building/barracks.c`. Порядок проверок, операнды сравнений,
 * побочные эффекты и возвращаемые значения совпадают с C.
 *
 * Счётчик запросов наблюдателей ([towerSentryRequest]) живёт на уровне файла,
 * как `static int tower_sentry_request` в C. Его жизненный цикл:
 * `buildingBarracksRequestTowerSentry()` выставляет его в 2, затем каждый такт
 * `buildingBarracksDecayTowerSentryRequest()` убавляет по единице, а
 * [buildingBarracksCreateTowerSentry] создаёт наблюдателя, пока значение
 * больше нуля. Значение попадает в сохранение через
 * [buildingBarracksSaveState] / [buildingBarracksLoadState].
 *
 * Ветви, зависящие от заглушек (логика перенесена безусловно, заработает
 * после переноса соответствующих модулей):
 * - `mapGridHasRoadAccess` всегда `false` (`map/road_access.c`), поэтому
 *   солдат всегда идёт в форт, а наблюдатель помечается мёртвым;
 * - `figureCreate` возвращает фигуру с `id == 0` (`figure/figure.c`),
 *   поэтому `figureId` башни остаётся свободным;
 * - `buildingCountActive` даёт пустой город (`building/count.c`), поэтому
 *   [buildingGetBarracksForWeapon] выходит на ранней проверке;
 * - `buildingModelGetLaborers` даёт 0 (`building/model.c`), поэтому проверка
 *   укомплектованности академии пропускает любую академию.
 *
 * Сохранены особенности оригинала:
 * - [buildingBarracksCreateSoldier] возвращает `1`/`0`, а не идентификатор
 *   формации, несмотря на комментарий в `barracks.h`;
 * - поиск ближайшего легиона сравнивает типы рекрутов числами и разрывает
 *   равенство расстояний только внутри одного типа рекрута;
 * - обход формаций и зданий начинается с индекса `1`;
 * - башня берётся первая подходящая, а не ближайшая;
 * - [buildingBarracksAddWeapon] изменяет `loadsStored` только при `id > 0`.
 */

/** Максимальное расстояние для поиска ближайшей цели (`INFINITE` из `barracks.c`). */
private const val INFINITE = 10000

/** Счетчик запросов солдат-наблюдателей (`tower_sentry_request` из `barracks.c`). */
private var towerSentryRequest = 0

/**
 * Находит казарму, готовую доставить оружие.
 *
 * Точный перенос `building_get_barracks_for_weapon`. Проверяются по порядку:
 * тип ресурса, накопление оружия в запасе, наличие активной казармы,
 * число загруженного оружия (меньше 5), наличие легиона с легионерами,
 * доступ по дороге и совпадение сети дорог.
 *
 * @param resource Тип ресурса (должен быть `RESOURCE_WEAPONS`)
 * @param roadNetworkId Идентификатор сети дорог
 * @param dst Точка назначения: при успехе в неё записывается клетка дороги
 * @return Идентификатор казармы либо `0`
 */
fun buildingGetBarracksForWeapon(resource: Int, roadNetworkId: Int, dst: MapPoint): Int {
    if (resource != ResourceType.WEAPONS.value) {
        return 0
    }
    if (cityResourceIsStockpiled(ResourceType.WEAPONS.value)) {
        return 0
    }
    if (buildingCountActive(BuildingType.BARRACKS) <= 0) {
        return 0
    }
    val b = buildingGet(cityBuildingsGetBarracks())
    if (b.loadsStored < 5 && cityMilitaryHasLegionaryLegions()) {
        if (mapGridHasRoadAccess(b.x, b.y, b.size, dst) && b.roadNetworkId == roadNetworkId) {
            return b.id
        }
    }
    return 0
}

/**
 * Добавляет оружие в казарму.
 *
 * Точный перенос `building_barracks_add_weapon`: здание с `id == 0`
 * (зарезервированная ячейка «недопустимое здание») не изменяется.
 *
 * @param barracks Здание казармы
 */
fun buildingBarracksAddWeapon(barracks: Building) {
    if (barracks.id > 0) {
        barracks.loadsStored++
    }
}

/**
 * Находит ближайшую легионную формацию, нуждающуюся в солдатах.
 *
 * Точный перенос `get_closest_legion_needing_soldiers` (`static` в C).
 * Пропускаются: неиспользуемые формации и не-легионы; легионы в далёком бою
 * и без потребности в рекрутах; легионы, которым нужен легионер, если в
 * казарме нет оружия. Среди остальных приоритет у того, кому нужен более
 * дорогой рекрут, а при равных типах — у ближайшего по расстоянию.
 *
 * @param barracks Здание казармы
 * @return Идентификатор формации либо `0`
 */
private fun getClosestLegionNeedingSoldiers(barracks: Building): Int {
    var recruitType = LegionRecruitType.NONE.value
    var minFormationId = 0
    var minDistance = INFINITE
    for (i in 1 until MAX_FORMATIONS) {
        val m = formationGet(id = i)
        if (m.inUse == 0 || m.isLegion == 0) {
            continue
        }
        if (m.inDistantBattle != 0 || m.legionRecruitType == LegionRecruitType.NONE.value) {
            continue
        }
        if (m.legionRecruitType == LegionRecruitType.LEGIONARY.value && barracks.loadsStored <= 0) {
            continue
        }
        val fort = buildingGet(m.buildingId)
        val dist = calcMaximumDistance(barracks.x, barracks.y, fort.x, fort.y)
        if (m.legionRecruitType > recruitType ||
            (m.legionRecruitType == recruitType && dist < minDistance)
        ) {
            recruitType = m.legionRecruitType
            minFormationId = m.id
            minDistance = dist
        }
    }
    return minFormationId
}

/**
 * Находит ближайшую укомплектованную военную академию.
 *
 * Точный перенос `get_closest_military_academy` (`static` в C). Берутся только
 * работающие академии, у которых рабочих не меньше, чем требует модель здания;
 * при равных расстояниях остаётся уже найденная (строгое `<`).
 *
 * @param fort Здание форта, от которого считается расстояние
 * @return Идентификатор здания академии либо `0`
 */
private fun getClosestMilitaryAcademy(fort: Building): Int {
    var minBuildingId = 0
    var minDistance = INFINITE
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(id = i)
        if (b.state == BuildingState.IN_USE.value && b.type == BuildingType.MILITARY_ACADEMY &&
            b.numWorkers >= buildingModelGetLaborers(type = BuildingType.MILITARY_ACADEMY)
        ) {
            val dist = calcMaximumDistance(x1 = fort.x, y1 = fort.y, x2 = b.x, y2 = b.y)
            if (dist < minDistance) {
                minDistance = dist
                minBuildingId = i
            }
        }
    }
    return minBuildingId
}

/**
 * Создает солдата в казарме для зачисления в легион.
 *
 * Точный перенос `building_barracks_create_soldier`. Если легион найден,
 * создаётся фигура, она привязывается к формации, а казарма для легионера
 * отдаёт одно оружие (не уходя в минус). Затем солдат направляется в ближайшую
 * укомплектованную академию, а если её нет или к ней нет дороги — сразу в форт.
 * `formationCalculateFigures()` вызывается всегда, после ветки маршрута, как в C.
 *
 * В C возвращаемое значение описано в заголовке как «ID формации», но код
 * возвращает `1`/`0`; перенесён именно код.
 *
 * Намеренное расхождение, вызванное неполным `FigureType`: в C фигуре
 * передаётся число `m->figure_type` как есть, здесь оно прогоняется через
 * `FigureType.fromValue` с запасным вариантом `FORT_LEGIONARY`. Пока в
 * `figure/FigureType.kt` не перенесены остальные типы, чужой тип формации
 * был бы превращён в легионера; вместе с полным перечислением запасной
 * вариант станет недостижим.
 *
 * @param barracks Здание казармы
 * @param x Координата X для создания солдата
 * @param y Координата Y для создания солдата
 * @return `1`, если солдат зачислен в формацию, иначе `0`
 */
fun buildingBarracksCreateSoldier(barracks: Building, x: Int, y: Int): Int {
    val formationId = getClosestLegionNeedingSoldiers(barracks)
    if (formationId > 0) {
        val m = formationGet(formationId)
        val f = figureCreate(
            FigureType.fromValue(m.figureType) ?: FigureType.FORT_LEGIONARY,
            x,
            y,
            DirectionType.DIR_0_TOP
        )
        f.formationId = formationId
        f.formationAtRest = 1
        if (m.figureType == FigureType.FORT_LEGIONARY.value) {
            if (barracks.loadsStored > 0) {
                barracks.loadsStored--
            }
        }
        val academyId = getClosestMilitaryAcademy(buildingGet(m.buildingId))
        if (academyId != 0) {
            val road = MapPoint()
            val academy = buildingGet(academyId)
            if (mapGridHasRoadAccess(academy.x, academy.y, academy.size, road)) {
                f.actionState = FIGURE_ACTION_85_SOLDIER_GOING_TO_MILITARY_ACADEMY
                f.destinationX = road.x
                f.destinationY = road.y
                f.destinationGridOffset = mapGridOffset(f.destinationX, f.destinationY)
            } else {
                f.actionState = FIGURE_ACTION_81_SOLDIER_GOING_TO_FORT
            }
        } else {
            f.actionState = FIGURE_ACTION_81_SOLDIER_GOING_TO_FORT
        }
    }
    formationCalculateFigures()
    return if (formationId > 0) 1 else 0
}

/**
 * Создает солдата-наблюдателя для башни.
 *
 * Точный перенос `building_barracks_create_tower_sentry`. Работает только при
 * активном запросе ([towerSentryRequest] больше нуля). Берётся первая башня
 * с индексом от `1`: работающая, с рабочими, без привязанной фигуры и в той же
 * сети дорог, что и казарма. Башня закрепляется за наблюдателем уже после
 * создания фигуры — как в C; если дороги к башне нет, наблюдатель помечается
 * погибшим, но башня всё равно остаётся занятой.
 *
 * @param barracks Здание казармы
 * @param x Координата X для создания наблюдателя
 * @param y Координата Y для создания наблюдателя
 * @return `1`, если наблюдатель создан, иначе `0`
 */
fun buildingBarracksCreateTowerSentry(barracks: Building, x: Int, y: Int): Int {
    if (towerSentryRequest <= 0) {
        return 0
    }
    var tower: Building? = null
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.IN_USE.value && b.type == BuildingType.TOWER && b.numWorkers > 0 &&
            b.figureId == 0 && b.roadNetworkId == barracks.roadNetworkId
        ) {
            tower = b
            break
        }
    }
    if (tower == null) {
        return 0
    }
    val f = figureCreate(FigureType.TOWER_SENTRY, x, y, DirectionType.DIR_0_TOP)
    f.actionState = FIGURE_ACTION_174_TOWER_SENTRY_GOING_TO_TOWER
    val road = MapPoint()
    if (mapGridHasRoadAccess(tower.x, tower.y, tower.size, road)) {
        f.destinationX = road.x
        f.destinationY = road.y
    } else {
        f.state = FIGURE_STATE_DEAD
    }
    tower.figureId = f.id
    f.buildingId = tower.id
    return 1
}

/**
 * Запрашивает создание солдата-наблюдателя.
 *
 * Точный перенос `building_barracks_request_tower_sentry`: счетчик
 * выставляется в `2`, а не увеличивается.
 */
fun buildingBarracksRequestTowerSentry() {
    towerSentryRequest = 2
}

/**
 * Снижает счетчик запросов наблюдателей на единицу, если он больше нуля.
 *
 * Точный перенос `building_barracks_decay_tower_sentry_request`;
 * отрицательных значений счетчик не принимает.
 */
fun buildingBarracksDecayTowerSentryRequest() {
    if (towerSentryRequest > 0) {
        towerSentryRequest--
    }
}

/**
 * Возвращает текущее значение счетчика запросов наблюдателей.
 *
 * Точный перенос `building_barracks_has_tower_sentry_request`: это именно
 * число, а не признак запроса.
 *
 * @return Текущий счетчик (`0`, когда запроса нет)
 */
fun buildingBarracksHasTowerSentryRequest(): Int = towerSentryRequest

/**
 * Сохраняет счетчик запросов наблюдателей (`building_barracks_save_state`).
 *
 * @param buffer Буфер сохранения
 */
fun buildingBarracksSaveState(buffer: Buffer) {
    buffer.writeI32(value = towerSentryRequest)
}

/**
 * Загружает счетчик запросов наблюдателей (`building_barracks_load_state`).
 *
 * @param buffer Буфер загрузки
 */
fun buildingBarracksLoadState(buffer: Buffer) {
    towerSentryRequest = buffer.readI32()
}