package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.city.HouseDemands
import com.bsl90.exp.julius.city.cityHousesDemands
import com.bsl90.exp.julius.city.cityHousesResetDemands
import com.bsl90.exp.julius.city.cityResourceMultipleWineAvailable
import com.bsl90.exp.julius.core.calcMaximumDistance
import com.bsl90.exp.julius.game.INVENTORY_FURNITURE
import com.bsl90.exp.julius.game.INVENTORY_MAX_FOOD
import com.bsl90.exp.julius.game.INVENTORY_MIN_FOOD
import com.bsl90.exp.julius.game.INVENTORY_OIL
import com.bsl90.exp.julius.game.INVENTORY_POTTERY
import com.bsl90.exp.julius.game.INVENTORY_WINE
import com.bsl90.exp.julius.game.gameTimeDay
import com.bsl90.exp.julius.game.gameUndoDisable
import com.bsl90.exp.julius.map.mapBuildingAt
import com.bsl90.exp.julius.map.mapGridGetArea
import com.bsl90.exp.julius.map.mapGridOffset
import com.bsl90.exp.julius.map.mapRoutingUpdateLand
import com.bsl90.exp.julius.map.mapTilesUpdateAllGardens

/**
 * Эволюция домов — порт `building/house_evolution.c` + `building/house_evolution.h`.
 *
 * Модуль владеет логикой эволюции/деградации домов: суточная обработка всех
 * жилых зданий ([buildingHouseProcessEvolveAndConsumeGoods] — C-потребитель
 * `game/tick.c:154` case 39, не перенесён), определение текста эволюции для UI
 * ([buildingHouseDetermineEvolveText] — C-потребитель
 * `window/building_info.c:241`, не перенесён) и поиск здания с худшим вкладом
 * в желательность ([buildingHouseDetermineWorstDesirabilityBuilding] —
 * `window/building_info.c:240`, не перенесён).
 *
 * Все 3 публичные функции пока никем не вызваны в Kotlin (C-потребители не
 * перенесены).
 */

/**
 * Максимальный уровень дома (`HOUSE_LUXURY_PALACE` из enum `house_level`,
 * `building/type.h:155`) — 19 = `BUILDING_HOUSE_LUXURY_PALACE` (29) −
 * `BUILDING_HOUSE_VACANT_LOT` (10).
 *
 * В C сравнение `level >= HOUSE_LUXURY_PALACE` использует enum `house_level`
 * (0..19), а не `building_type`; enum `house_level` в Kotlin не перенесён —
 * [Building.subtypeHouseLevel] хранит уровень как `Int`.
 */
private const val HOUSE_LUXURY_PALACE_LEVEL = 19

/**
 * Статус эволюции дома — порт enum `evolve_status` из
 * `building/house_evolution.c:16–20`.
 *
 * C-enum локальный для `.c` (не из заголовка); значения сохранены:
 * `EVOLVE = 1`, `NONE = 0`, `DEVOLVE = -1`. Прецедент — enum [BuildingState]
 * с `value`.
 */
enum class EvolveStatus(val value: Int) {
    /** EVOLVE = 1 — дом эволюционирует */
    EVOLVE(1),

    /** NONE = 0 — статус не определён */
    NONE(0),

    /** DEVOLVE = -1 — дом деградирует */
    DEVOLVE(-1);

    companion object {
        /** Возвращает статус по его числовому значению или `null`. */
        fun fromValue(value: Int): EvolveStatus? = entries.firstOrNull { it.value == value }
    }
}

/**
 * Проверяет желательность эволюции дома (`check_evolve_desirability`).
 *
 * Точный перенос `house_evolution.c:22–41`: берёт модель уровня
 * [Building.subtypeHouseLevel]; `evolveDes = model.evolveDesirability`, но
 * `1000` при `level >= HOUSE_LUXURY_PALACE` (порог фактически недостижим —
 * дворец деградирует только по товарам/услугам). `desirability <=
 * devolveDesirability` → `DEVOLVE`; `>= evolveDes` → `EVOLVE`; иначе `NONE`.
 * Побочный эффект: запись `evolveTextId = status.value`.
 *
 * C-баг as-is (`house_evolution.c:39`, комментарий `// BUG?`): `DEVOLVE = -1`
 * пишется в `unsigned char evolve_text_id`; в Kotlin поле — `Int`, `-1`
 * записывается буквально.
 *
 * @param house Дом
 * @return Статус эволюции по желательности
 */
private fun checkEvolveDesirability(house: Building): EvolveStatus {
    val level = house.subtypeHouseLevel
    val model = ModelRegistry.modelGetHouse(level)
    var evolveDes = model.evolveDesirability
    if (level >= HOUSE_LUXURY_PALACE_LEVEL) {
        evolveDes = 1000
    }
    val currentDes = house.desirability
    val status: EvolveStatus
    if (currentDes <= model.devolveDesirability) {
        status = EvolveStatus.DEVOLVE
    } else if (currentDes >= evolveDes) {
        status = EvolveStatus.EVOLVE
    } else {
        status = EvolveStatus.NONE
    }
    // BUG? (C: house_evolution.c:39) — DEVOLVE = -1 в unsigned char
    // evolve_text_id; в Kotlin поле Int, -1 записывается буквально (as-is).
    house.data.house!!.evolveTextId = status.value
    return status
}

/**
 * Проверяет требуемые товары и услуги дома (`has_required_goods_and_services`).
 *
 * Точный перенос `house_evolution.c:43–166`: берёт модель уровня
 * [Building.subtypeHouseLevel] (+1 при [forUpgrade]); последовательно
 * проверяет воду, развлечения, образование, религию, парикмахерскую, баню,
 * здоровье, типы еды, керамику, масло, мебель и вино; при любом несоответствии
 * — инкремент соответствующего счётчика [HouseDemands] и ранний возврат
 * `false`.
 *
 * @param house Дом
 * @param forUpgrade Проверять уровень +1 (эволюция) вместо текущего
 * @param demands Городские требования (счётчики нехватки/требований)
 * @return `true`, если все требования выполнены
 */
private fun hasRequiredGoodsAndServices(
    house: Building,
    forUpgrade: Boolean,
    demands: HouseDemands,
): Boolean {
    var level = house.subtypeHouseLevel
    if (forUpgrade) {
        level++
    }
    val model = ModelRegistry.modelGetHouse(level)
    // water
    val water = model.water
    if (!house.hasWaterAccess) {
        if (water >= 2) {
            demands.missing.fountain++
            return false
        }
        if (water == 1 && house.hasWellAccess == 0) {
            demands.missing.well++
            return false
        }
    }
    // entertainment
    val entertainment = model.entertainment
    if (house.data.house!!.entertainment < entertainment) {
        if (house.data.house!!.entertainment != 0) {
            demands.missing.moreEntertainment++
        } else {
            demands.missing.entertainment++
        }
        return false
    }
    // education
    val education = model.education
    if (house.data.house!!.education < education) {
        if (house.data.house!!.education != 0) {
            demands.missing.moreEducation++
        } else {
            demands.missing.education++
        }
        return false
    }
    if (education == 2) {
        demands.requiring.school++
        demands.requiring.library++
    } else if (education == 1) {
        demands.requiring.school++
    }
    // religion
    val religion = model.religion
    if (house.data.house!!.numGods < religion) {
        if (religion == 1) {
            demands.missing.religion++
            return false
        } else if (religion == 2) {
            demands.missing.secondReligion++
            return false
        } else if (religion == 3) {
            demands.missing.thirdReligion++
            return false
        }
    } else if (religion > 0) {
        demands.requiring.religion++
    }
    // barber
    val barber = model.barber
    if (house.data.house!!.barber < barber) {
        demands.missing.barber++
        return false
    }
    if (barber == 1) {
        demands.requiring.barber++
    }
    // bathhouse
    val bathhouse = model.bathhouse
    if (house.data.house!!.bathhouse < bathhouse) {
        demands.missing.bathhouse++
        return false
    }
    if (bathhouse == 1) {
        demands.requiring.bathhouse++
    }
    // health
    val health = model.health
    if (house.data.house!!.health < health) {
        if (health < 2) {
            demands.missing.clinic++
        } else {
            demands.missing.hospital++
        }
        return false
    }
    if (health >= 1) {
        demands.requiring.clinic++
    }
    // food types
    val foodtypesRequired = model.foodTypes
    var foodtypesAvailable = 0
    for (i in INVENTORY_MIN_FOOD until INVENTORY_MAX_FOOD) {
        if (house.data.house!!.inventory[i] != 0) {
            foodtypesAvailable++
        }
    }
    if (foodtypesAvailable < foodtypesRequired) {
        demands.missing.food++
        return false
    }
    // goods
    if (house.data.house!!.inventory[INVENTORY_POTTERY] < model.pottery) {
        return false
    }
    if (house.data.house!!.inventory[INVENTORY_OIL] < model.oil) {
        return false
    }
    if (house.data.house!!.inventory[INVENTORY_FURNITURE] < model.furniture) {
        return false
    }
    val wine = model.wine
    if (wine != 0 && house.data.house!!.inventory[INVENTORY_WINE] <= 0) {
        return false
    }
    if (wine > 1 && cityResourceMultipleWineAvailable() == 0) {
        demands.missing.secondWine++
        return false
    }
    return true
}

/**
 * Проверяет требования эволюции дома (`check_requirements`).
 *
 * Точный перенос `house_evolution.c:168–177`: статус через
 * [checkEvolveDesirability]; если товары/услуги текущего уровня не
 * покрываются ([hasRequiredGoodsAndServices] с `forUpgrade = false`) →
 * `DEVOLVE`; иначе если статус `EVOLVE` → статус равен результату проверки
 * товаров/услуг уровня+1 (`true` → `EVOLVE`, `false` → `NONE`).
 *
 * @param house Дом
 * @param demands Городские требования (счётчики нехватки/требований)
 * @return Статус эволюции с учётом товаров и услуг
 */
private fun checkRequirements(house: Building, demands: HouseDemands): EvolveStatus {
    var status = checkEvolveDesirability(house)
    if (!hasRequiredGoodsAndServices(house, false, demands)) {
        status = EvolveStatus.DEVOLVE
    } else if (status == EvolveStatus.EVOLVE) {
        status = if (hasRequiredGoodsAndServices(house, true, demands)) {
            EvolveStatus.EVOLVE
        } else {
            EvolveStatus.NONE
        }
    }
    return status
}

/**
 * Проверяет задержку деградации дома (`has_devolve_delay`).
 *
 * Точный перенос `house_evolution.c:179–188`: при статусе `DEVOLVE` и
 * `devolveDelay < 2` увеличивает `devolveDelay` на 1 и возвращает `true`
 * (деградация отложена); иначе сбрасывает `devolveDelay` в 0 и возвращает
 * `false`.
 *
 * @param house Дом
 * @param status Статус эволюции
 * @return `true`, если деградация отложена задержкой
 */
private fun hasDevolveDelay(house: Building, status: EvolveStatus): Boolean {
    if (status == EvolveStatus.DEVOLVE && house.data.house!!.devolveDelay < 2) {
        house.data.house!!.devolveDelay++
        return true
    } else {
        house.data.house!!.devolveDelay = 0
        return false
    }
}

/**
 * Эволюция малой палатки (`evolve_small_tent`).
 *
 * Точный перенос `house_evolution.c:190–200`: при `housePopulation > 0` —
 * слияние + [checkRequirements]; при `EVOLVE` — переход в
 * [BuildingType.HOUSE_LARGE_TENT]. Единственная функция цепочки без проверки
 * задержки деградации (as-is).
 *
 * @param house Дом
 * @param demands Городские требования
 * @return 0 (флаг расширения — только у medium-уровней)
 */
private fun evolveSmallTent(house: Building, demands: HouseDemands): Int {
    if (house.housePopulation > 0) {
        buildingHouseMerge(house)
        val status = checkRequirements(house, demands)
        if (status == EvolveStatus.EVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_LARGE_TENT)
        }
    }
    return 0
}

/**
 * Эволюция большой палатки (`evolve_large_tent`).
 *
 * Точный перенос `house_evolution.c:202–216`: при `housePopulation > 0` —
 * слияние + [checkRequirements] + задержка деградации; `EVOLVE` →
 * [BuildingType.HOUSE_SMALL_SHACK], `DEVOLVE` → `BUILDING_HOUSE_SMALL_TENT`
 * (C-алиас = 10 = [BuildingType.HOUSE_VACANT_LOT], `building/type.h:23`).
 *
 * @param house Дом
 * @param demands Городские требования
 * @return 0 (флаг расширения — только у medium-уровней)
 */
private fun evolveLargeTent(house: Building, demands: HouseDemands): Int {
    if (house.housePopulation > 0) {
        buildingHouseMerge(house)
        val status = checkRequirements(house, demands)
        if (!hasDevolveDelay(house, status)) {
            if (status == EvolveStatus.EVOLVE) {
                buildingHouseChangeTo(house, BuildingType.HOUSE_SMALL_SHACK)
            } else if (status == EvolveStatus.DEVOLVE) {
                // C: BUILDING_HOUSE_SMALL_TENT — алиас = 10 = HOUSE_VACANT_LOT
                buildingHouseChangeTo(house, BuildingType.HOUSE_VACANT_LOT)
            }
        }
    }
    return 0
}

/**
 * Эволюция малого шалаша (`evolve_small_shack`).
 *
 * Точный перенос `house_evolution.c:218–230`: слияние + [checkRequirements] +
 * задержка деградации; `EVOLVE` → [BuildingType.HOUSE_LARGE_SHACK],
 * `DEVOLVE` → [BuildingType.HOUSE_LARGE_TENT].
 *
 * @param house Дом
 * @param demands Городские требования
 * @return 0 (флаг расширения — только у medium-уровней)
 */
private fun evolveSmallShack(house: Building, demands: HouseDemands): Int {
    buildingHouseMerge(house)
    val status = checkRequirements(house, demands)
    if (!hasDevolveDelay(house, status)) {
        if (status == EvolveStatus.EVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_LARGE_SHACK)
        } else if (status == EvolveStatus.DEVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_LARGE_TENT)
        }
    }
    return 0
}

/**
 * Эволюция большого шалаша (`evolve_large_shack`).
 *
 * Точный перенос `house_evolution.c:232–244`: слияние + [checkRequirements] +
 * задержка деградации; `EVOLVE` → [BuildingType.HOUSE_SMALL_HOVEL],
 * `DEVOLVE` → [BuildingType.HOUSE_SMALL_SHACK].
 *
 * @param house Дом
 * @param demands Городские требования
 * @return 0 (флаг расширения — только у medium-уровней)
 */
private fun evolveLargeShack(house: Building, demands: HouseDemands): Int {
    buildingHouseMerge(house)
    val status = checkRequirements(house, demands)
    if (!hasDevolveDelay(house, status)) {
        if (status == EvolveStatus.EVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_SMALL_HOVEL)
        } else if (status == EvolveStatus.DEVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_SMALL_SHACK)
        }
    }
    return 0
}

/**
 * Эволюция малого хевела (`evolve_small_hovel`).
 *
 * Точный перенос `house_evolution.c:246–258`: слияние + [checkRequirements] +
 * задержка деградации; `EVOLVE` → [BuildingType.HOUSE_LARGE_HOVEL],
 * `DEVOLVE` → [BuildingType.HOUSE_LARGE_SHACK].
 *
 * @param house Дом
 * @param demands Городские требования
 * @return 0 (флаг расширения — только у medium-уровней)
 */
private fun evolveSmallHovel(house: Building, demands: HouseDemands): Int {
    buildingHouseMerge(house)
    val status = checkRequirements(house, demands)
    if (!hasDevolveDelay(house, status)) {
        if (status == EvolveStatus.EVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_LARGE_HOVEL)
        } else if (status == EvolveStatus.DEVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_LARGE_SHACK)
        }
    }
    return 0
}

/**
 * Эволюция большого хевела (`evolve_large_hovel`).
 *
 * Точный перенос `house_evolution.c:260–272`: слияние + [checkRequirements] +
 * задержка деградации; `EVOLVE` → [BuildingType.HOUSE_SMALL_CASA],
 * `DEVOLVE` → [BuildingType.HOUSE_SMALL_HOVEL].
 *
 * @param house Дом
 * @param demands Городские требования
 * @return 0 (флаг расширения — только у medium-уровней)
 */
private fun evolveLargeHovel(house: Building, demands: HouseDemands): Int {
    buildingHouseMerge(house)
    val status = checkRequirements(house, demands)
    if (!hasDevolveDelay(house, status)) {
        if (status == EvolveStatus.EVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_SMALL_CASA)
        } else if (status == EvolveStatus.DEVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_SMALL_HOVEL)
        }
    }
    return 0
}

/**
 * Эволюция малой касy (`evolve_small_casa`).
 *
 * Точный перенос `house_evolution.c:274–286`: слияние + [checkRequirements] +
 * задержка деградации; `EVOLVE` → [BuildingType.HOUSE_LARGE_CASA],
 * `DEVOLVE` → [BuildingType.HOUSE_LARGE_HOVEL].
 *
 * @param house Дом
 * @param demands Городские требования
 * @return 0 (флаг расширения — только у medium-уровней)
 */
private fun evolveSmallCasa(house: Building, demands: HouseDemands): Int {
    buildingHouseMerge(house)
    val status = checkRequirements(house, demands)
    if (!hasDevolveDelay(house, status)) {
        if (status == EvolveStatus.EVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_LARGE_CASA)
        } else if (status == EvolveStatus.DEVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_LARGE_HOVEL)
        }
    }
    return 0
}

/**
 * Эволюция большой касy (`evolve_large_casa`).
 *
 * Точный перенос `house_evolution.c:288–300`: слияние + [checkRequirements] +
 * задержка деградации; `EVOLVE` → [BuildingType.HOUSE_SMALL_INSULA],
 * `DEVOLVE` → [BuildingType.HOUSE_SMALL_CASA].
 *
 * @param house Дом
 * @param demands Городские требования
 * @return 0 (флаг расширения — только у medium-уровней)
 */
private fun evolveLargeCasa(house: Building, demands: HouseDemands): Int {
    buildingHouseMerge(house)
    val status = checkRequirements(house, demands)
    if (!hasDevolveDelay(house, status)) {
        if (status == EvolveStatus.EVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_SMALL_INSULA)
        } else if (status == EvolveStatus.DEVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_SMALL_CASA)
        }
    }
    return 0
}

/**
 * Эволюция малой insula (`evolve_small_insula`).
 *
 * Точный перенос `house_evolution.c:302–314`: слияние + [checkRequirements] +
 * задержка деградации; `EVOLVE` → [BuildingType.HOUSE_MEDIUM_INSULA],
 * `DEVOLVE` → [BuildingType.HOUSE_LARGE_CASA].
 *
 * @param house Дом
 * @param demands Городские требования
 * @return 0 (флаг расширения — только у medium-уровней)
 */
private fun evolveSmallInsula(house: Building, demands: HouseDemands): Int {
    buildingHouseMerge(house)
    val status = checkRequirements(house, demands)
    if (!hasDevolveDelay(house, status)) {
        if (status == EvolveStatus.EVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_MEDIUM_INSULA)
        } else if (status == EvolveStatus.DEVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_LARGE_CASA)
        }
    }
    return 0
}

/**
 * Эволюция medium-insula (`evolve_medium_insula`).
 *
 * Точный перенос `house_evolution.c:316–334`: слияние + [checkRequirements] +
 * задержка деградации; при `EVOLVE` — [buildingHouseCanExpand] с 4 тайлами:
 * при успехе `gameUndoDisable()` + `houseIsMerged = 0` +
 * [buildingHouseExpandToLargeInsula] + [mapTilesUpdateAllGardens] и возврат 1
 * (расширение); при `DEVOLVE` — [BuildingType.HOUSE_SMALL_INSULA].
 *
 * Асимметрия C (as-is): сброс `houseIsMerged = 0` есть только здесь —
 * medium-villa и medium-palace его не сбрасывают.
 *
 * @param house Дом
 * @param demands Городские требования
 * @return 1 при расширении до large-insula, иначе 0
 */
private fun evolveMediumInsula(house: Building, demands: HouseDemands): Int {
    buildingHouseMerge(house)
    val status = checkRequirements(house, demands)
    if (!hasDevolveDelay(house, status)) {
        if (status == EvolveStatus.EVOLVE) {
            if (buildingHouseCanExpand(house, 4) != 0) {
                gameUndoDisable()
                house.houseIsMerged = 0
                buildingHouseExpandToLargeInsula(house)
                mapTilesUpdateAllGardens()
                return 1
            }
        } else if (status == EvolveStatus.DEVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_SMALL_INSULA)
        }
    }
    return 0
}

/**
 * Эволюция large-insula (`evolve_large_insula`).
 *
 * Точный перенос `house_evolution.c:336–348`: без слияния —
 * [checkRequirements] + задержка деградации; `EVOLVE` →
 * [BuildingType.HOUSE_GRAND_INSULA]; `DEVOLVE` — `gameUndoDisable()` +
 * [buildingHouseDevolveFromLargeInsula] (разбиение дома на части).
 *
 * @param house Дом
 * @param demands Городские требования
 * @return 0 (флаг расширения — только у medium-уровней)
 */
private fun evolveLargeInsula(house: Building, demands: HouseDemands): Int {
    val status = checkRequirements(house, demands)
    if (!hasDevolveDelay(house, status)) {
        if (status == EvolveStatus.EVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_GRAND_INSULA)
        } else if (status == EvolveStatus.DEVOLVE) {
            gameUndoDisable()
            buildingHouseDevolveFromLargeInsula(house)
        }
    }
    return 0
}

/**
 * Эволюция grand-insula (`evolve_grand_insula`).
 *
 * Точный перенос `house_evolution.c:350–361`: без слияния —
 * [checkRequirements] + задержка деградации; `EVOLVE` →
 * [BuildingType.HOUSE_SMALL_VILLA], `DEVOLVE` →
 * [BuildingType.HOUSE_LARGE_INSULA].
 *
 * @param house Дом
 * @param demands Городские требования
 * @return 0 (флаг расширения — только у medium-уровней)
 */
private fun evolveGrandInsula(house: Building, demands: HouseDemands): Int {
    val status = checkRequirements(house, demands)
    if (!hasDevolveDelay(house, status)) {
        if (status == EvolveStatus.EVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_SMALL_VILLA)
        } else if (status == EvolveStatus.DEVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_LARGE_INSULA)
        }
    }
    return 0
}

/**
 * Эволюция малой villa (`evolve_small_villa`).
 *
 * Точный перенос `house_evolution.c:363–374`: без слияния —
 * [checkRequirements] + задержка деградации; `EVOLVE` →
 * [BuildingType.HOUSE_MEDIUM_VILLA], `DEVOLVE` →
 * [BuildingType.HOUSE_GRAND_INSULA].
 *
 * @param house Дом
 * @param demands Городские требования
 * @return 0 (флаг расширения — только у medium-уровней)
 */
private fun evolveSmallVilla(house: Building, demands: HouseDemands): Int {
    val status = checkRequirements(house, demands)
    if (!hasDevolveDelay(house, status)) {
        if (status == EvolveStatus.EVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_MEDIUM_VILLA)
        } else if (status == EvolveStatus.DEVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_GRAND_INSULA)
        }
    }
    return 0
}

/**
 * Эволюция medium-villa (`evolve_medium_villa`).
 *
 * Точный перенос `house_evolution.c:376–392`: без слияния —
 * [checkRequirements] + задержка деградации; при `EVOLVE` —
 * [buildingHouseCanExpand] с 9 тайлами: при успехе `gameUndoDisable()` +
 * [buildingHouseExpandToLargeVilla] + [mapTilesUpdateAllGardens] и возврат 1
 * (расширение); при `DEVOLVE` → [BuildingType.HOUSE_SMALL_VILLA].
 *
 * @param house Дом
 * @param demands Городские требования
 * @return 1 при расширении до large-villa, иначе 0
 */
private fun evolveMediumVilla(house: Building, demands: HouseDemands): Int {
    val status = checkRequirements(house, demands)
    if (!hasDevolveDelay(house, status)) {
        if (status == EvolveStatus.EVOLVE) {
            if (buildingHouseCanExpand(house, 9) != 0) {
                gameUndoDisable()
                buildingHouseExpandToLargeVilla(house)
                mapTilesUpdateAllGardens()
                return 1
            }
        } else if (status == EvolveStatus.DEVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_SMALL_VILLA)
        }
    }
    return 0
}

/**
 * Эволюция large-villa (`evolve_large_villa`).
 *
 * Точный перенос `house_evolution.c:394–406`: [checkRequirements] + задержка
 * деградации; `EVOLVE` → [BuildingType.HOUSE_GRAND_VILLA]; `DEVOLVE` —
 * `gameUndoDisable()` + [buildingHouseDevolveFromLargeVilla] (разбиение дома
 * на части).
 *
 * @param house Дом
 * @param demands Городские требования
 * @return 0 (флаг расширения — только у medium-уровней)
 */
private fun evolveLargeVilla(house: Building, demands: HouseDemands): Int {
    val status = checkRequirements(house, demands)
    if (!hasDevolveDelay(house, status)) {
        if (status == EvolveStatus.EVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_GRAND_VILLA)
        } else if (status == EvolveStatus.DEVOLVE) {
            gameUndoDisable()
            buildingHouseDevolveFromLargeVilla(house)
        }
    }
    return 0
}

/**
 * Эволюция grand-villa (`evolve_grand_villa`).
 *
 * Точный перенос `house_evolution.c:408–419`: [checkRequirements] + задержка
 * деградации; `EVOLVE` → [BuildingType.HOUSE_SMALL_PALACE], `DEVOLVE` →
 * [BuildingType.HOUSE_LARGE_VILLA].
 *
 * @param house Дом
 * @param demands Городские требования
 * @return 0 (флаг расширения — только у medium-уровней)
 */
private fun evolveGrandVilla(house: Building, demands: HouseDemands): Int {
    val status = checkRequirements(house, demands)
    if (!hasDevolveDelay(house, status)) {
        if (status == EvolveStatus.EVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_SMALL_PALACE)
        } else if (status == EvolveStatus.DEVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_LARGE_VILLA)
        }
    }
    return 0
}

/**
 * Эволюция малой palace (`evolve_small_palace`).
 *
 * Точный перенос `house_evolution.c:421–432`: [checkRequirements] + задержка
 * деградации; `EVOLVE` → [BuildingType.HOUSE_MEDIUM_PALACE], `DEVOLVE` →
 * [BuildingType.HOUSE_GRAND_VILLA].
 *
 * @param house Дом
 * @param demands Городские требования
 * @return 0 (флаг расширения — только у medium-уровней)
 */
private fun evolveSmallPalace(house: Building, demands: HouseDemands): Int {
    val status = checkRequirements(house, demands)
    if (!hasDevolveDelay(house, status)) {
        if (status == EvolveStatus.EVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_MEDIUM_PALACE)
        } else if (status == EvolveStatus.DEVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_GRAND_VILLA)
        }
    }
    return 0
}

/**
 * Эволюция medium-palace (`evolve_medium_palace`).
 *
 * Точный перенос `house_evolution.c:434–450`: [checkRequirements] + задержка
 * деградации; при `EVOLVE` — [buildingHouseCanExpand] с 16 тайлами: при успехе
 * `gameUndoDisable()` + [buildingHouseExpandToLargePalace] +
 * [mapTilesUpdateAllGardens] и возврат 1 (расширение); при `DEVOLVE` →
 * [BuildingType.HOUSE_SMALL_PALACE].
 *
 * @param house Дом
 * @param demands Городские требования
 * @return 1 при расширении до large-palace, иначе 0
 */
private fun evolveMediumPalace(house: Building, demands: HouseDemands): Int {
    val status = checkRequirements(house, demands)
    if (!hasDevolveDelay(house, status)) {
        if (status == EvolveStatus.EVOLVE) {
            if (buildingHouseCanExpand(house, 16) != 0) {
                gameUndoDisable()
                buildingHouseExpandToLargePalace(house)
                mapTilesUpdateAllGardens()
                return 1
            }
        } else if (status == EvolveStatus.DEVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_SMALL_PALACE)
        }
    }
    return 0
}

/**
 * Эволюция large-palace (`evolve_large_palace`).
 *
 * Точный перенос `house_evolution.c:452–464`: [checkRequirements] + задержка
 * деградации; `EVOLVE` → [BuildingType.HOUSE_LUXURY_PALACE]; `DEVOLVE` —
 * `gameUndoDisable()` + [buildingHouseDevolveFromLargePalace] (разбиение дома
 * на части).
 *
 * @param house Дом
 * @param demands Городские требования
 * @return 0 (флаг расширения — только у medium-уровней)
 */
private fun evolveLargePalace(house: Building, demands: HouseDemands): Int {
    val status = checkRequirements(house, demands)
    if (!hasDevolveDelay(house, status)) {
        if (status == EvolveStatus.EVOLVE) {
            buildingHouseChangeTo(house, BuildingType.HOUSE_LUXURY_PALACE)
        } else if (status == EvolveStatus.DEVOLVE) {
            gameUndoDisable()
            buildingHouseDevolveFromLargePalace(house)
        }
    }
    return 0
}

/**
 * Эволюция роскошного дворца (`evolve_luxury_palace`).
 *
 * Точный перенос `house_evolution.c:466–476`: [checkEvolveDesirability] +
 * [hasRequiredGoodsAndServices] напрямую (не [checkRequirements] — уровень+1
 * не проверяется); при `DEVOLVE` без задержки деградации — переход в
 * [BuildingType.HOUSE_LARGE_PALACE].
 *
 * @param house Дом
 * @param demands Городские требования
 * @return 0 (флаг расширения — только у medium-уровней)
 */
private fun evolveLuxuryPalace(house: Building, demands: HouseDemands): Int {
    var status = checkEvolveDesirability(house)
    if (!hasRequiredGoodsAndServices(house, false, demands)) {
        status = EvolveStatus.DEVOLVE
    }
    if (!hasDevolveDelay(house, status) && status == EvolveStatus.DEVOLVE) {
        buildingHouseChangeTo(house, BuildingType.HOUSE_LARGE_PALACE)
    }
    return 0
}

/**
 * Снимает ресурс из инвентаря дома (`consume_resource`).
 *
 * Точный перенос `house_evolution.c:478–487`: при `amount > 0` снимает
 * `min(amount, inventory[inventory])` — при остатке меньше снимает всё
 * (обнуление, отрицательных значений нет).
 *
 * @param b Дом
 * @param inventory Индекс слота инвентаря
 * @param amount Количество снимаемого ресурса
 */
private fun consumeResource(b: Building, inventory: Int, amount: Int) {
    if (amount > 0) {
        if (amount > b.data.house!!.inventory[inventory]) {
            b.data.house!!.inventory[inventory] = 0
        } else {
            b.data.house!!.inventory[inventory] -= amount
        }
    }
}

/**
 * Потребляет ресурсы дома по модели его уровня (`consume_resources`).
 *
 * Точный перенос `house_evolution.c:489–496`: берёт модель уровня
 * [Building.subtypeHouseLevel] и снимает [consumeResource] в порядке:
 * керамика, мебель, масло, вино.
 *
 * @param b Дом
 */
private fun consumeResources(b: Building) {
    val model = ModelRegistry.modelGetHouse(b.subtypeHouseLevel)
    consumeResource(b, INVENTORY_POTTERY, model.pottery)
    consumeResource(b, INVENTORY_FURNITURE, model.furniture)
    consumeResource(b, INVENTORY_OIL, model.oil)
    consumeResource(b, INVENTORY_WINE, model.wine)
}

/**
 * Массив колбэков эволюции уровней дома (`evolve_callback`) — порт
 * `static int (*evolve_callback[])(building *, house_demands *)` из
 * `house_evolution.c:498–504`.
 *
 * 20 ссылок на функции эволюции в порядке уровней; индексация:
 * `type − BUILDING_HOUSE_VACANT_LOT`. Возврат — флаг расширения (0/1).
 */
private val evolveCallback: Array<(Building, HouseDemands) -> Int> = arrayOf(
    ::evolveSmallTent, ::evolveLargeTent, ::evolveSmallShack, ::evolveLargeShack,
    ::evolveSmallHovel, ::evolveLargeHovel, ::evolveSmallCasa, ::evolveLargeCasa,
    ::evolveSmallInsula, ::evolveMediumInsula, ::evolveLargeInsula, ::evolveGrandInsula,
    ::evolveSmallVilla, ::evolveMediumVilla, ::evolveLargeVilla, ::evolveGrandVilla,
    ::evolveSmallPalace, ::evolveMediumPalace, ::evolveLargePalace, ::evolveLuxuryPalace
)

/**
 * Суточная обработка домов: эволюция/деградация и потребление ресурсов (`building_house_process_evolve_and_consume_goods`).
 *
 * Точный перенос `house_evolution.c:506–524`: сброс городских требований
 * ([cityHousesResetDemands]); [cityHousesDemands]; обход зданий
 * `i = 1 until MAX_BUILDINGS`; для каждого жилого в состоянии `IN_USE` —
 * [buildingHouseCheckForCorruption], колбэк эволюции своего уровня
 * ([evolveCallback] по `type − BUILDING_HOUSE_VACANT_LOT`) с побитовым
 * накоплением результата в `hasExpanded`; по дням 0 и 7 — [consumeResources];
 * при расширении хоть одного дома — [mapRoutingUpdateLand].
 *
 * C-потребитель: `game/tick.c:154` case 39 (не перенесён) — в Kotlin функция
 * пока никем не вызывается.
 *
 * Последствия заглушек зависимостей: [ModelRegistry.modelGetHouse] — все
 * требования 0 → [hasRequiredGoodsAndServices] всегда проходит (вода:
 * `water = 0` — обе проверки пропускаются); [checkEvolveDesirability]:
 * `devolve_des = 0`, `evolve_des = 0` — желательность 0 → `DEVOLVE`, иначе
 * `EVOLVE`; [buildingHouseCanExpand] → 0 → medium-уровни не расширяются;
 * [buildingHouseChangeTo]/[buildingHouseMerge]/expand/devolve — no-op →
 * уровень дома фактически не меняется; [gameTimeDay] → 0 → потребление
 * ресурсов каждый тик вместо дней 0 и 7.
 */
fun buildingHouseProcessEvolveAndConsumeGoods() {
    cityHousesResetDemands()
    val demands = cityHousesDemands()
    var hasExpanded = 0
    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.IN_USE.value && buildingIsHouse(b.type)) {
            buildingHouseCheckForCorruption(b)
            hasExpanded = hasExpanded or evolveCallback[b.type.value - BuildingType.HOUSE_VACANT_LOT.value](b, demands)
            if (gameTimeDay() == 0 || gameTimeDay() == 7) {
                consumeResources(b)
            }
        }
    }
    if (hasExpanded != 0) {
        mapRoutingUpdateLand()
    }
}

/**
 * Определяет текст эволюции дома для UI (`building_house_determine_evolve_text`).
 *
 * Точный перенос `house_evolution.c:526–811`: результат пишется в
 * `data.house.evolveTextId`. Сначала секция деградации («этот дом скоро
 * деградирует, потому что...»): желательность → 0, вода → 1/2, развлечения →
 * 3–8 (пороги 10/25/50/80), типы еды → 9/10/11, образование → 14/15/16/17,
 * баня → 18, керамика → 19, религия → 20/21/22, парикмахерская → 23, здоровье
 * → 24/25/26, масло → 27, мебель → 28, вино → 29, второй сорт вина → 65,
 * максимальный уровень → 60. Затем секция эволюции («этот дом эволюционирует,
 * если...» — модель уровня+1, пред-инкремент `++level` as-is): желательность →
 * 62 (при [worstDesirabilityBuilding]) или 30, вода → 31/32, развлечения →
 * 33–38, типы еды → 39/40/41, образование → 44/45/46/47, баня → 48, керамика
 * → 49, религия → 50/51/52, парикмахерская → 53, здоровье → 54/55/56, масло
 * → 57, мебель → 58, вино → 59, второй сорт вина → 66, иначе 61; при
 * `noSpaceToExpand == 1` → 64.
 *
 * C-особенности as-is: `foodtypesAvailable` вычисляется один раз в секции
 * деградации и переиспользуется в секции эволюции (уровень+1 не пересчитывает
 * доступные типы еды); C-баг [checkEvolveDesirability] (`house_evolution.c:39`
 * — `evolve_text_id = -1` в `unsigned char`) срабатывает на каждом доме,
 * вызывающем [checkEvolveDesirability], но не здесь (функция пишет `evolveTextId`
 * сама).
 *
 * C-потребители: `window/building_info.c:241` (не перенесён) — вход всегда
 * жилой дом.
 *
 * @param house Дом
 * @param worstDesirabilityBuilding Id здания с худшим вкладом в желательность
 *   (0 — нет)
 */
fun buildingHouseDetermineEvolveText(house: Building, worstDesirabilityBuilding: Int) {
    var level = house.subtypeHouseLevel

    // this house will devolve soon because...

    var model = ModelRegistry.modelGetHouse(level)
    // desirability
    if (house.desirability <= model.devolveDesirability) {
        house.data.house!!.evolveTextId = 0
        return
    }
    // water
    var water = model.water
    if (water == 1 && !house.hasWaterAccess && house.hasWellAccess == 0) {
        house.data.house!!.evolveTextId = 1
        return
    }
    if (water == 2 && !house.hasWaterAccess) {
        house.data.house!!.evolveTextId = 2
        return
    }
    // entertainment
    var entertainment = model.entertainment
    if (house.data.house!!.entertainment < entertainment) {
        if (house.data.house!!.entertainment == 0) {
            house.data.house!!.evolveTextId = 3
        } else if (entertainment < 10) {
            house.data.house!!.evolveTextId = 4
        } else if (entertainment < 25) {
            house.data.house!!.evolveTextId = 5
        } else if (entertainment < 50) {
            house.data.house!!.evolveTextId = 6
        } else if (entertainment < 80) {
            house.data.house!!.evolveTextId = 7
        } else {
            house.data.house!!.evolveTextId = 8
        }
        return
    }
    // food types
    var foodtypesRequired = model.foodTypes
    var foodtypesAvailable = 0
    for (i in INVENTORY_MIN_FOOD until INVENTORY_MAX_FOOD) {
        if (house.data.house!!.inventory[i] != 0) {
            foodtypesAvailable++
        }
    }
    if (foodtypesAvailable < foodtypesRequired) {
        if (foodtypesRequired == 1) {
            house.data.house!!.evolveTextId = 9
            return
        } else if (foodtypesRequired == 2) {
            house.data.house!!.evolveTextId = 10
            return
        } else if (foodtypesRequired == 3) {
            house.data.house!!.evolveTextId = 11
            return
        }
    }
    // education
    var education = model.education
    if (house.data.house!!.education < education) {
        if (education == 1) {
            house.data.house!!.evolveTextId = 14
            return
        } else if (education == 2) {
            if (house.data.house!!.school != 0) {
                house.data.house!!.evolveTextId = 15
                return
            } else if (house.data.house!!.library != 0) {
                house.data.house!!.evolveTextId = 16
                return
            }
        } else if (education == 3) {
            house.data.house!!.evolveTextId = 17
            return
        }
    }
    // bathhouse
    if (house.data.house!!.bathhouse < model.bathhouse) {
        house.data.house!!.evolveTextId = 18
        return
    }
    // pottery
    if (house.data.house!!.inventory[INVENTORY_POTTERY] < model.pottery) {
        house.data.house!!.evolveTextId = 19
        return
    }
    // religion
    var religion = model.religion
    if (house.data.house!!.numGods < religion) {
        if (religion == 1) {
            house.data.house!!.evolveTextId = 20
            return
        } else if (religion == 2) {
            house.data.house!!.evolveTextId = 21
            return
        } else if (religion == 3) {
            house.data.house!!.evolveTextId = 22
            return
        }
    }
    // barber
    if (house.data.house!!.barber < model.barber) {
        house.data.house!!.evolveTextId = 23
        return
    }
    // health
    var health = model.health
    if (house.data.house!!.health < health) {
        if (health == 1) {
            house.data.house!!.evolveTextId = 24
        } else if (house.data.house!!.clinic != 0) {
            house.data.house!!.evolveTextId = 25
        } else {
            house.data.house!!.evolveTextId = 26
        }
        return
    }
    // oil
    if (house.data.house!!.inventory[INVENTORY_OIL] < model.oil) {
        house.data.house!!.evolveTextId = 27
        return
    }
    // furniture
    if (house.data.house!!.inventory[INVENTORY_FURNITURE] < model.furniture) {
        house.data.house!!.evolveTextId = 28
        return
    }
    // wine
    var wine = model.wine
    if (house.data.house!!.inventory[INVENTORY_WINE] < wine) {
        house.data.house!!.evolveTextId = 29
        return
    }
    if (wine > 1 && cityResourceMultipleWineAvailable() == 0) {
        house.data.house!!.evolveTextId = 65
        return
    }
    if (level >= HOUSE_LUXURY_PALACE_LEVEL) { // max level!
        house.data.house!!.evolveTextId = 60
        return
    }

    // this house will evolve if ...

    // desirability
    if (house.desirability < model.evolveDesirability) {
        if (worstDesirabilityBuilding != 0) {
            house.data.house!!.evolveTextId = 62
        } else {
            house.data.house!!.evolveTextId = 30
        }
        return
    }
    level++
    model = ModelRegistry.modelGetHouse(level)
    // water
    water = model.water
    if (water == 1 && !house.hasWaterAccess && house.hasWellAccess == 0) {
        house.data.house!!.evolveTextId = 31
        return
    }
    if (water == 2 && !house.hasWaterAccess) {
        house.data.house!!.evolveTextId = 32
        return
    }
    // entertainment
    entertainment = model.entertainment
    if (house.data.house!!.entertainment < entertainment) {
        if (house.data.house!!.entertainment == 0) {
            house.data.house!!.evolveTextId = 33
        } else if (entertainment < 10) {
            house.data.house!!.evolveTextId = 34
        } else if (entertainment < 25) {
            house.data.house!!.evolveTextId = 35
        } else if (entertainment < 50) {
            house.data.house!!.evolveTextId = 36
        } else if (entertainment < 80) {
            house.data.house!!.evolveTextId = 37
        } else {
            house.data.house!!.evolveTextId = 38
        }
        return
    }
    // food types
    foodtypesRequired = model.foodTypes
    if (foodtypesAvailable < foodtypesRequired) {
        if (foodtypesRequired == 1) {
            house.data.house!!.evolveTextId = 39
            return
        } else if (foodtypesRequired == 2) {
            house.data.house!!.evolveTextId = 40
            return
        } else if (foodtypesRequired == 3) {
            house.data.house!!.evolveTextId = 41
            return
        }
    }
    // education
    education = model.education
    if (house.data.house!!.education < education) {
        if (education == 1) {
            house.data.house!!.evolveTextId = 44
            return
        } else if (education == 2) {
            if (house.data.house!!.school != 0) {
                house.data.house!!.evolveTextId = 45
                return
            } else if (house.data.house!!.library != 0) {
                house.data.house!!.evolveTextId = 46
                return
            }
        } else if (education == 3) {
            house.data.house!!.evolveTextId = 47
            return
        }
    }
    // bathhouse
    if (house.data.house!!.bathhouse < model.bathhouse) {
        house.data.house!!.evolveTextId = 48
        return
    }
    // pottery
    if (house.data.house!!.inventory[INVENTORY_POTTERY] < model.pottery) {
        house.data.house!!.evolveTextId = 49
        return
    }
    // religion
    religion = model.religion
    if (house.data.house!!.numGods < religion) {
        if (religion == 1) {
            house.data.house!!.evolveTextId = 50
            return
        } else if (religion == 2) {
            house.data.house!!.evolveTextId = 51
            return
        } else if (religion == 3) {
            house.data.house!!.evolveTextId = 52
            return
        }
    }
    // barber
    if (house.data.house!!.barber < model.barber) {
        house.data.house!!.evolveTextId = 53
        return
    }
    // health
    health = model.health
    if (house.data.house!!.health < health) {
        if (health == 1) {
            house.data.house!!.evolveTextId = 54
        } else if (house.data.house!!.clinic != 0) {
            house.data.house!!.evolveTextId = 55
        } else {
            house.data.house!!.evolveTextId = 56
        }
        return
    }
    // oil
    if (house.data.house!!.inventory[INVENTORY_OIL] < model.oil) {
        house.data.house!!.evolveTextId = 57
        return
    }
    // furniture
    if (house.data.house!!.inventory[INVENTORY_FURNITURE] < model.furniture) {
        house.data.house!!.evolveTextId = 58
        return
    }
    // wine
    wine = model.wine
    if (house.data.house!!.inventory[INVENTORY_WINE] < wine) {
        house.data.house!!.evolveTextId = 59
        return
    }
    if (wine > 1 && cityResourceMultipleWineAvailable() == 0) {
        house.data.house!!.evolveTextId = 66
        return
    }
    // house is evolving
    house.data.house!!.evolveTextId = 61
    if (house.data.house!!.noSpaceToExpand == 1) {
        // house would like to evolve but can't
        house.data.house!!.evolveTextId = 64
    }
}

/**
 * Определяет здание с худшим вкладом в желательность (`building_house_determine_worst_desirability_building`).
 *
 * Точный перенос `house_evolution.c:813–851`: область вокруг дома
 * ([mapGridGetArea] с `size = 1`, `radius = 6`); обход клеток; пропуск
 * кандидатов с `buildingId <= 0`, не-`IN_USE`, тождественных дому,
 * `houseSize == 0` или `type < house.type`; у оставшихся с
 * `desirabilityValue < 0` — упрощённый расчёт: [calcMaximumDistance] до дома,
 * при `dist <= desirabilityRange` цикл `while (--dist > 1) des +=
 * desirabilityStepSize` (пред-декремент as-is); минимум по
 * `lowestDesirability`; возврат id или 0.
 *
 * C-потребитель: `window/building_info.c:240` (не перенесён) — вход всегда
 * жилой дом.
 *
 * Последствия заглушек зависимостей: [mapBuildingAt] → 0 — все здания на пути
 * имеют `buildingId = 0` → пропуск (`<= 0`), возвращается 0;
 * [calcMaximumDistance] → 0 — `dist = 0 <= range` → цикл `while (--dist > 1)`
 * не выполняется (0 − 1 = −1, не > 1) → `des` без прибавлений;
 * [ModelRegistry.modelGetBuilding] → 0 — `des = 0`, ветка `des < 0` недостижима.
 *
 * @param house Дом
 * @return Id здания с худшим вкладом в желательность или 0 (пока всегда 0)
 */
fun buildingHouseDetermineWorstDesirabilityBuilding(house: Building): Int {
    var lowestDesirability = 0
    var lowestBuildingId = 0
    val area = mapGridGetArea(house.x, house.y, 1, 6)

    for (y in area.yMin..area.yMax) {
        for (x in area.xMin..area.xMax) {
            val buildingId = mapBuildingAt(mapGridOffset(x, y))
            if (buildingId <= 0) {
                continue
            }
            val b = buildingGet(buildingId)
            if (b.state != BuildingState.IN_USE.value || buildingId == house.id) {
                continue
            }
            if (b.houseSize == 0 || b.type.value < house.type.value) {
                var des = ModelRegistry.modelGetBuilding(b.type).desirabilityValue
                if (des < 0) {
                    // simplified desirability calculation
                    val stepSize = ModelRegistry.modelGetBuilding(b.type).desirabilityStepSize
                    val range = ModelRegistry.modelGetBuilding(b.type).desirabilityRange
                    var dist = calcMaximumDistance(x, y, house.x, house.y)
                    if (dist <= range) {
                        // C: while (--dist > 1) des += step_size; — пред-декремент as-is
                        while (true) {
                            dist--
                            if (dist > 1) {
                                des += stepSize
                            } else {
                                break
                            }
                        }
                        if (des < lowestDesirability) {
                            lowestDesirability = des
                            lowestBuildingId = buildingId
                        }
                    }
                }
            }
        }
    }
    return lowestBuildingId
}