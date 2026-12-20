package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.core.Buffer

/**
 * Состояние здания — порт модуля `building/building_state.c`
 * (+ `building_state.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут побайтовая
 * сериализация/десериализация структуры `building` в буфер
 * (сохранение/загрузка игры) и enum `building_state` из `building/type.h`,
 * который исторически лежал в отдельном файле и перенесён сюда по правилу
 * «один C-модуль — один `.kt`-файл».
 *
 * Странности оригинала, сохранённые при переносе:
 * - `subtype.house_level` и `sentiment.house_happiness` — запись/чтение через
 *   union-алиас («which union field we use does not matter» — комментарий в C);
 *   в Kotlin represent-ятся отдельными полями [Building.subtypeHouseLevel] и
 *   [Building.sentimentHouseHappiness];
 * - market-ветка: leading i16-нуль и 3×i16-нулей после demand-полей
 *   (padding/резерв формата сохранения);
 * - granary-ветка: два i32-нуля в хвосте;
 * - industry: `has_fish` читается/пишется после 12 нулевых байт,
 *   `blessing_days_left` — после 14;
 * - entertainment-fallback: 26 нулевых байт в начале и 12 в хвосте;
 * - [isIndustryType] проверяет `output_resource_id` как «не ноль», а не
 *   конкретный ресурс.
 *
 * **Заглушка зависимости:** методы [Buffer] (`writeU8`/`writeU16`/`writeI8`/
 * `writeI16`/`readU8`/`readU16`/`readI8`/`readI16`/`skip`) — заглушки до
 * переноса `core/buffer.c`: write — no-op, read — 0, skip — no-op. Поэтому
 * побайтовая совместимость сейва станет проверяемой только после переноса
 * буфера; сейчас проверяется компиляция и структура переноса.
 */

/** Максимальное число видов еды в инвентаре (`INVENTORY_MAX` из `game/resource.h`). */
const val INVENTORY_MAX = 8

/** Максимальное число ресурсов (`RESOURCE_MAX` из `game/resource.h`). */
const val RESOURCE_MAX = 16

/**
 * Состояние здания — порт enum `building_state` из `building/type.h`.
 *
 * Числовые значения совпадают с C-перечислением.
 */
enum class BuildingState(val value: Int) {
    /** BUILDING_STATE_UNUSED = 0 */
    UNUSED(0),

    /** BUILDING_STATE_IN_USE = 1 */
    IN_USE(1),

    /** BUILDING_STATE_UNDO = 2 */
    UNDO(2),

    /** BUILDING_STATE_CREATED = 3 */
    CREATED(3),

    /** BUILDING_STATE_RUBBLE = 4 */
    RUBBLE(4),

    /** BUILDING_STATE_DELETED_BY_GAME = 5 */
    DELETED_BY_GAME(5),

    /** BUILDING_STATE_DELETED_BY_PLAYER = 6 */
    DELETED_BY_PLAYER(6),
}

/**
 * Проверка промышленного типа здания (`is_industry_type`).
 *
 * Точный перенос: `output_resource_id` отличен от нуля, либо тип —
 * `BUILDING_NATIVE_CROPS`, `BUILDING_SHIPYARD` или `BUILDING_WHARF`.
 *
 * @param b Здание
 * @return `true`, если здание промышленного типа
 */
private fun isIndustryType(b: Building): Boolean =
    b.outputResourceId != 0 || b.type == BuildingType.NATIVE_CROPS
        || b.type == BuildingType.SHIPYARD || b.type == BuildingType.WHARF

/**
 * Запись type-данных union-части здания (`write_type_data`).
 *
 * Ветвление по типу в порядке C-оригинала: house → market → granary → dock →
 * industry → entertainment (fallback). Ветви зеркальны [readTypeData].
 *
 * @param buf Буфер
 * @param b Здание
 */
private fun writeTypeData(buf: Buffer, b: Building) {
    if (buildingIsHouse(b.type)) {
        val house = b.data.house ?: HouseData()
        for (i in 0 until INVENTORY_MAX) {
            buf.writeI16(house.inventory[i])
        }
        buf.writeU8(house.theater)
        buf.writeU8(house.amphitheaterActor)
        buf.writeU8(house.amphitheaterGladiator)
        buf.writeU8(house.colosseumGladiator)
        buf.writeU8(house.colosseumLion)
        buf.writeU8(house.hippodrome)
        buf.writeU8(house.school)
        buf.writeU8(house.library)
        buf.writeU8(house.academy)
        buf.writeU8(house.barber)
        buf.writeU8(house.clinic)
        buf.writeU8(house.bathhouse)
        buf.writeU8(house.hospital)
        buf.writeU8(house.templeCeres)
        buf.writeU8(house.templeNeptune)
        buf.writeU8(house.templeMercury)
        buf.writeU8(house.templeMars)
        buf.writeU8(house.templeVenus)
        buf.writeU8(house.noSpaceToExpand)
        buf.writeU8(house.numFoods)
        buf.writeU8(house.entertainment)
        buf.writeU8(house.education)
        buf.writeU8(house.health)
        buf.writeU8(house.numGods)
        buf.writeU8(house.devolveDelay)
        buf.writeU8(house.evolveTextId)
    } else if (b.type == BuildingType.MARKET) {
        val market = b.data.market ?: MarketData()
        buf.writeI16(0)
        for (i in 0 until INVENTORY_MAX) {
            buf.writeI16(market.inventory[i])
        }
        buf.writeI16(market.potteryDemand)
        buf.writeI16(market.furnitureDemand)
        buf.writeI16(market.oilDemand)
        buf.writeI16(market.wineDemand)
        for (i in 0 until 3) {
            buf.writeI16(0)
        }
        buf.writeU8(market.fetchInventoryId)
        for (i in 0 until 9) {
            buf.writeU8(0)
        }
    } else if (b.type == BuildingType.GRANARY) {
        val granary = b.data.granary ?: GranaryData()
        buf.writeI16(0)
        for (i in 0 until RESOURCE_MAX) {
            buf.writeI16(granary.resourceStored[i])
        }
        buf.writeI32(0)
        buf.writeI32(0)
    } else if (b.type == BuildingType.DOCK) {
        val dock = b.data.dock ?: DockData()
        buf.writeI16(dock.queuedDockerId)
        for (i in 0 until 25) {
            buf.writeU8(0)
        }
        buf.writeU8(dock.numShips)
        buf.writeU8(0)
        buf.writeU8(0)
        buf.writeI8(dock.orientation)
        buf.writeU8(0)
        buf.writeU8(0)
        buf.writeU8(0)
        for (i in 0 until 3) {
            buf.writeI16(dock.dockerIds[i])
        }
        buf.writeI16(dock.tradeShipId)
    } else if (isIndustryType(b)) {
        val industry = b.data.industry ?: IndustryData()
        buf.writeI16(industry.progress)
        for (i in 0 until 12) {
            buf.writeU8(0)
        }
        buf.writeU8(industry.hasFish)
        for (i in 0 until 14) {
            buf.writeU8(0)
        }
        buf.writeU8(industry.blessingDaysLeft)
        buf.writeU8(industry.orientation)
        buf.writeU8(industry.hasRawMaterials)
        buf.writeU8(0)
        buf.writeU8(industry.curseDaysLeft)
        for (i in 0 until 6) {
            buf.writeU8(0)
        }
        buf.writeI16(industry.fishingBoatId)
    } else {
        val entertainment = b.data.entertainment ?: EntertainmentData()
        for (i in 0 until 26) {
            buf.writeU8(0)
        }
        buf.writeU8(entertainment.numShows)
        buf.writeU8(entertainment.days1)
        buf.writeU8(entertainment.days2)
        buf.writeU8(entertainment.play)
        for (i in 0 until 12) {
            buf.writeU8(0)
        }
    }
}

/**
 * Сохранение состояния здания в буфер (`building_state_save_to_buffer`).
 *
 * Точный перенос: фиксированный порядок полей common-части с теми же ширинами
 * (u8/i8 = 1 байт, u16/i16 = 2 байта, i32 = 4 байта), нулевые padding-байты
 * на местах выравнивания и type-данные между `formation_id` и
 * `tax_income_or_storage` ([writeTypeData]).
 *
 * @param buf Буфер
 * @param b Здание
 */
fun buildingStateSaveToBuffer(buf: Buffer, b: Building) {
    buf.writeU8(b.state)
    buf.writeU8(b.factionId)
    buf.writeU8(b.unknownValue)
    buf.writeU8(b.size)
    buf.writeU8(b.houseIsMerged)
    buf.writeU8(b.houseSize)
    buf.writeU8(b.x)
    buf.writeU8(b.y)
    buf.writeI16(b.gridOffset)
    buf.writeI16(b.type.value)
    buf.writeI16(b.subtypeHouseLevel) // какое поле union используем — неважно
    buf.writeU8(b.roadNetworkId)
    buf.writeU8(0)
    buf.writeU16(b.createdSequence)
    buf.writeI16(b.housesCovered)
    buf.writeI16(b.percentageHousesCovered)
    buf.writeI16(b.housePopulation)
    buf.writeI16(b.housePopulationRoom)
    buf.writeI16(b.distanceFromEntry)
    buf.writeI16(b.houseHighestPopulation)
    buf.writeI16(b.houseUnreachableTicks)
    buf.writeU8(b.roadAccessX)
    buf.writeU8(b.roadAccessY)
    buf.writeI16(b.figureId)
    buf.writeI16(b.figureId2)
    buf.writeI16(b.immigrantFigureId)
    buf.writeI16(b.figureId4)
    buf.writeU8(b.figureSpawnDelay)
    buf.writeU8(0)
    buf.writeU8(b.figureRoamDirection)
    buf.writeU8(if (b.hasWaterAccess) 1 else 0)
    buf.writeU8(0)
    buf.writeU8(0)
    buf.writeI16(b.prevPartBuildingId)
    buf.writeI16(b.nextPartBuildingId)
    buf.writeI16(b.loadsStored)
    buf.writeU8(0)
    buf.writeU8(b.hasWellAccess)
    buf.writeI16(b.numWorkers)
    buf.writeU8(b.laborCategory)
    buf.writeU8(b.outputResourceId)
    buf.writeU8(b.hasRoadAccess)
    buf.writeU8(b.houseCriminalActive)
    buf.writeI16(b.damageRisk)
    buf.writeI16(b.fireRisk)
    buf.writeI16(b.fireDuration)
    buf.writeU8(b.fireProof)
    buf.writeU8(b.houseFigureGenerationDelay)
    buf.writeU8(b.houseTaxCoverage)
    buf.writeU8(0)
    buf.writeI16(b.formationId)
    writeTypeData(buf, b)
    buf.writeI32(b.taxIncomeOrStorage)
    buf.writeU8(b.houseDaysWithoutFood)
    buf.writeU8(b.ruinHasPlague)
    buf.writeI8(b.desirability)
    buf.writeU8(b.isDeleted)
    buf.writeU8(b.isAdjacentToWater)
    buf.writeU8(b.storageId)
    buf.writeI8(b.sentimentHouseHappiness) // какое поле union используем — неважно
    buf.writeU8(b.showOnProblemOverlay)
}

/**
 * Чтение type-данных union-части здания (`read_type_data`).
 *
 * Зеркальный перенос [writeTypeData]: на месте нулей и padding-байтов
 * выполняется `skip` соответствующего объёма.
 *
 * @param buf Буфер
 * @param b Здание
 */
private fun readTypeData(buf: Buffer, b: Building) {
    if (buildingIsHouse(b.type)) {
        val house = b.data.house ?: HouseData().also { b.data = b.data.copy(house = it) }
        for (i in 0 until INVENTORY_MAX) {
            house.inventory[i] = buf.readI16()
        }
        house.theater = buf.readU8()
        house.amphitheaterActor = buf.readU8()
        house.amphitheaterGladiator = buf.readU8()
        house.colosseumGladiator = buf.readU8()
        house.colosseumLion = buf.readU8()
        house.hippodrome = buf.readU8()
        house.school = buf.readU8()
        house.library = buf.readU8()
        house.academy = buf.readU8()
        house.barber = buf.readU8()
        house.clinic = buf.readU8()
        house.bathhouse = buf.readU8()
        house.hospital = buf.readU8()
        house.templeCeres = buf.readU8()
        house.templeNeptune = buf.readU8()
        house.templeMercury = buf.readU8()
        house.templeMars = buf.readU8()
        house.templeVenus = buf.readU8()
        house.noSpaceToExpand = buf.readU8()
        house.numFoods = buf.readU8()
        house.entertainment = buf.readU8()
        house.education = buf.readU8()
        house.health = buf.readU8()
        house.numGods = buf.readU8()
        house.devolveDelay = buf.readU8()
        house.evolveTextId = buf.readU8()
    } else if (b.type == BuildingType.MARKET) {
        val market = b.data.market ?: MarketData().also { b.data = b.data.copy(market = it) }
        buf.skip(2)
        for (i in 0 until INVENTORY_MAX) {
            market.inventory[i] = buf.readI16()
        }
        market.potteryDemand = buf.readI16()
        market.furnitureDemand = buf.readI16()
        market.oilDemand = buf.readI16()
        market.wineDemand = buf.readI16()
        buf.skip(6)
        market.fetchInventoryId = buf.readU8()
        buf.skip(9)
    } else if (b.type == BuildingType.GRANARY) {
        val granary = b.data.granary ?: GranaryData().also { b.data = b.data.copy(granary = it) }
        buf.skip(2)
        for (i in 0 until RESOURCE_MAX) {
            granary.resourceStored[i] = buf.readI16()
        }
        buf.skip(8)
    } else if (b.type == BuildingType.DOCK) {
        val dock = b.data.dock ?: DockData().also { b.data = b.data.copy(dock = it) }
        dock.queuedDockerId = buf.readI16()
        buf.skip(25)
        dock.numShips = buf.readU8()
        buf.skip(2)
        dock.orientation = buf.readI8()
        buf.skip(3)
        for (i in 0 until 3) {
            dock.dockerIds[i] = buf.readI16()
        }
        dock.tradeShipId = buf.readI16()
    } else if (isIndustryType(b)) {
        val industry = b.data.industry ?: IndustryData().also { b.data = b.data.copy(industry = it) }
        industry.progress = buf.readI16()
        buf.skip(12)
        industry.hasFish = buf.readU8()
        buf.skip(14)
        industry.blessingDaysLeft = buf.readU8()
        industry.orientation = buf.readU8()
        industry.hasRawMaterials = buf.readU8()
        buf.skip(1)
        industry.curseDaysLeft = buf.readU8()
        buf.skip(6)
        industry.fishingBoatId = buf.readI16()
    } else {
        val entertainment = b.data.entertainment
            ?: EntertainmentData().also { b.data = b.data.copy(entertainment = it) }
        buf.skip(26)
        entertainment.numShows = buf.readU8()
        entertainment.days1 = buf.readU8()
        entertainment.days2 = buf.readU8()
        entertainment.play = buf.readU8()
        buf.skip(12)
    }
}

/**
 * Загрузка состояния здания из буфера (`building_state_load_from_buffer`).
 *
 * Зеркальный перенос [buildingStateSaveToBuffer]: поля читаются в том же
 * порядке, на месте padding-байтов выполняется `skip` без присваивания полю.
 *
 * @param buf Буфер
 * @param b Здание
 */
fun buildingStateLoadFromBuffer(buf: Buffer, b: Building) {
    b.state = buf.readU8()
    b.factionId = buf.readU8()
    b.unknownValue = buf.readU8()
    b.size = buf.readU8()
    b.houseIsMerged = buf.readU8()
    b.houseSize = buf.readU8()
    b.x = buf.readU8()
    b.y = buf.readU8()
    b.gridOffset = buf.readI16()
    b.type = BuildingType.fromValue(buf.readI16()) ?: b.type
    b.subtypeHouseLevel = buf.readI16() // какое поле union используем — неважно
    b.roadNetworkId = buf.readU8()
    buf.skip(1)
    b.createdSequence = buf.readU16()
    b.housesCovered = buf.readI16()
    b.percentageHousesCovered = buf.readI16()
    b.housePopulation = buf.readI16()
    b.housePopulationRoom = buf.readI16()
    b.distanceFromEntry = buf.readI16()
    b.houseHighestPopulation = buf.readI16()
    b.houseUnreachableTicks = buf.readI16()
    b.roadAccessX = buf.readU8()
    b.roadAccessY = buf.readU8()
    b.figureId = buf.readI16()
    b.figureId2 = buf.readI16()
    b.immigrantFigureId = buf.readI16()
    b.figureId4 = buf.readI16()
    b.figureSpawnDelay = buf.readU8()
    buf.skip(1)
    b.figureRoamDirection = buf.readU8()
    b.hasWaterAccess = buf.readU8() != 0
    buf.skip(1)
    buf.skip(1)
    b.prevPartBuildingId = buf.readI16()
    b.nextPartBuildingId = buf.readI16()
    b.loadsStored = buf.readI16()
    buf.skip(1)
    b.hasWellAccess = buf.readU8()
    b.numWorkers = buf.readI16()
    b.laborCategory = buf.readU8()
    b.outputResourceId = buf.readU8()
    b.hasRoadAccess = buf.readU8()
    b.houseCriminalActive = buf.readU8()
    b.damageRisk = buf.readI16()
    b.fireRisk = buf.readI16()
    b.fireDuration = buf.readI16()
    b.fireProof = buf.readU8()
    b.houseFigureGenerationDelay = buf.readU8()
    b.houseTaxCoverage = buf.readU8()
    buf.skip(1)
    b.formationId = buf.readI16()
    readTypeData(buf, b)
    b.taxIncomeOrStorage = buf.readI32()
    b.houseDaysWithoutFood = buf.readU8()
    b.ruinHasPlague = buf.readU8()
    b.desirability = buf.readI8()
    b.isDeleted = buf.readU8()
    b.isAdjacentToWater = buf.readU8()
    b.storageId = buf.readU8()
    b.sentimentHouseHappiness = buf.readI8() // какое поле union используем — неважно
    b.showOnProblemOverlay = buf.readU8()
}