package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.city.ResourceType
import com.bsl90.exp.julius.city.WARNING_DATA_LIMIT_REACHED
import com.bsl90.exp.julius.city.cityBuildingsRemoveBarracks
import com.bsl90.exp.julius.city.cityBuildingsRemoveDistributionCenter
import com.bsl90.exp.julius.city.cityBuildingsRemoveDock
import com.bsl90.exp.julius.city.cityBuildingsRemoveHippodrome
import com.bsl90.exp.julius.city.cityBuildingsRemoveSenate
import com.bsl90.exp.julius.city.cityBuildingsUnknownValue
import com.bsl90.exp.julius.city.cityPopulationRemoveHomeRemoved
import com.bsl90.exp.julius.city.cityWarningShow
import com.bsl90.exp.julius.core.Buffer
import com.bsl90.exp.julius.figure.formationLegionDeleteForFort
import com.bsl90.exp.julius.game.gameUndoContainsBuilding
import com.bsl90.exp.julius.map.mapBuildingTilesRemove
import com.bsl90.exp.julius.map.mapDesirabilityGetMax
import com.bsl90.exp.julius.map.mapElevationAt
import com.bsl90.exp.julius.map.mapGridOffset
import com.bsl90.exp.julius.map.mapRandomGet
import com.bsl90.exp.julius.map.mapRoutingUpdateLand
import com.bsl90.exp.julius.map.mapTerrainIsAdjacentToWater
import com.bsl90.exp.julius.map.mapTilesUpdateAllAqueducts
import com.bsl90.exp.julius.map.mapTilesUpdateAllRoads
import com.bsl90.exp.julius.map.mapTilesUpdateAllWalls

/**
 * Здания — порт модуля `building/building.c` (+ `building/building.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут структура `building`
 * (union-holder [BuildingData] со всеми ветками), модульное состояние
 * (реестр [BuildingList] и счётчики [BuildingExtraState]) и все функции
 * модуля.
 *
 * Странности оригинала, сохранённые при переносе:
 * - [buildingCreate] не присваивает `id` — полагается на то, что `id`
 *   проставлен [buildingClearAll] или [buildingLoadState];
 * - [buildingMain] — guard ровно 9 итераций, fallback — здание реестра
 *   с индексом 0;
 * - [buildingSaveState]/[buildingLoadState] — `skip(4)` сразу после
 *   `highest_id_ever` (итого 8 байт на поле);
 * - [buildingUpdateState] — promotion CREATED → IN_USE до ветки удаления;
 * - [buildingClearRelatedData] — семь независимых `if` (не else-if);
 * - [buildingUpdateDesirability] — elevation-ветвление с default +18;
 * - [buildingClearAll] — обнуляет слоты от 0 (включая нулевой), остальные
 *   обходы — от 1.
 *
 * Union-алиасы `subtype.house_level` и `sentiment.house_happiness` represent-ятся
 * отдельными полями [Building.subtypeHouseLevel] и [Building.sentimentHouseHappiness] —
 * в Kotlin нет union, а «какое поле union используем — неважно» (комментарий
 * есть в C-оригинале).
 *
 * **Заглушки зависимостей:** [buildingPropertiesForType], [buildingStorageDelete],
 * city-модуль (`cityBuildings*`, [cityPopulationRemoveHomeRemoved], [cityWarningShow]),
 * [formationLegionDeleteForFort], [gameUndoContainsBuilding] и map-модуль (`map*`) —
 * до переноса соответствующих C-модулей.
 */

/** Максимальное число зданий в реестре (`MAX_BUILDINGS` из `building/building.c`). */
const val MAX_BUILDINGS = 2000

/** Тип мастерской «виноград → вино» (`WORKSHOP_VINES_TO_WINE` из `game/resource.h`). */
private const val WORKSHOP_VINES_TO_WINE = 2

/** Тип мастерской «оливки → масло» (`WORKSHOP_OLIVES_TO_OIL` из `game/resource.h`). */
private const val WORKSHOP_OLIVES_TO_OIL = 1

/** Тип мастерской «железо → оружие» (`WORKSHOP_IRON_TO_WEAPONS` из `game/resource.h`). */
private const val WORKSHOP_IRON_TO_WEAPONS = 3

/** Тип мастерской «лес → мебель» (`WORKSHOP_TIMBER_TO_FURNITURE` из `game/resource.h`). */
private const val WORKSHOP_TIMBER_TO_FURNITURE = 4

/** Тип мастерской «глина → керамика» (`WORKSHOP_CLAY_TO_POTTERY` из `game/resource.h`). */
private const val WORKSHOP_CLAY_TO_POTTERY = 5

/** Тип мастерской «нет переработки» (`WORKSHOP_NONE` из `game/resource.h`). */
private const val WORKSHOP_NONE = 0

/**
 * Здание — порт структуры `building` из `building/building.h`.
 *
 * Union-алиасы `subtype.house_level` и `sentiment.house_happiness` represent-ятся
 * отдельными полями [subtypeHouseLevel] и [sentimentHouseHappiness] — см. KDoc файла.
 */

data class Building(
    /** int id — идентификатор здания. */
    var id: Int = 0,

    /** unsigned char state — состояние здания (BuildingState). */
    var state: Int = 0,

    /** unsigned char faction_id — идентификатор фракции. */
    var factionId: Int = 0,

    /** unsigned char unknown_value — неизвестное значение. */
    var unknownValue: Int = 0,

    /** unsigned char size — размер здания. */
    var size: Int = 0,

    /** unsigned char house_is_merged — дом слит с соседним. */
    var houseIsMerged: Int = 0,

    /** unsigned char house_size — размер дома. */
    var houseSize: Int = 0,

    /** unsigned char x — координата X. */
    var x: Int = 0,

    /** unsigned char y — координата Y. */
    var y: Int = 0,

    /** short grid_offset — смещение на сетке карты. */
    var gridOffset: Int = 0,

    /** building_type — тип здания. */
    var type: BuildingType = BuildingType.THEATER,

    /**
     * short subtype.house_level — уровень дома (union-алиас `subtype`).
     *
     * В C это поле union `subtype`; какое именно поле union используется —
     * неважно (комментарий в `building_state.c`). Отдельное поле вместо
     * holder-класса — см. KDoc файла.
     */
    var subtypeHouseLevel: Int = 0,

    /**
     * short subtype.fort_figure_type — тип фигуры форта (union-алиас `subtype`).
     *
     * В C это поле того же union `subtype`, что и [subtypeHouseLevel]
     * («тот же union»): читается в ветке `BUILDING_FORT` функции
     * [getCloneTypeFromBuilding] (`building/clone.c`). Отдельное поле
     * вместо holder-класса — см. KDoc файла.
     */
    var subtypeFortFigureType: Int = 0,

    /**
     * short subtype.orientation — ориентация здания (union-алиас `subtype`).
     *
     * В C это поле того же union `subtype`, что и [subtypeHouseLevel] и
     * [subtypeFortFigureType]: используется в `building/construction_building.c`
     * для дока (`subtype.orientation = orientation_absolute`) и для дока/
     * причала (`subtype.orientation = orientation_relative`). Отдельное поле
     * вместо holder-класса — см. KDoc файла.
     */
    var subtypeOrientation: Int = 0,

    /**
     * short subtype.native_meeting_center_id — идентификатор центра собраний
     * туземцев (union-алиас `subtype`).
     *
     * В C это поле того же union `subtype`, что и [subtypeHouseLevel],
     * [subtypeFortFigureType] и [subtypeOrientation]: читается в
     * `building/figure.c` ([com.bsl90.exp.julius.building.spawnFigureNativeHut])
     * для проверки наличия центра собраний туземцев. Отдельное поле вместо
     * holder-класса — см. KDoc файла.
     */
    var subtypeNativeMeetingCenterId: Int = 0,

    /**
     * short subtype.warehouse_resource_id — ресурс, хранимый в части склада
     * (union-алиас `subtype`).
     *
     * В C это поле того же union `subtype`, что и [subtypeHouseLevel],
     * [subtypeFortFigureType], [subtypeOrientation] и
     * [subtypeNativeMeetingCenterId] (`building/building.h:24`): читается и
     * пишется модулем складов `building/warehouse.c` для частей склада
     * (`subtype.warehouse_resource_id`; 0 — `RESOURCE_NONE`, часть пуста).
     * Отдельное поле вместо holder-класса — см. KDoc файла.
     */
    var subtypeWarehouseResourceId: Int = 0,

    /** unsigned char road_network_id — идентификатор сети дорог. */
    var roadNetworkId: Int = 0,

    /** unsigned short created_sequence — последовательность создания. */
    var createdSequence: Int = 0,

    /** short houses_covered — сколько домов покрыто. */
    var housesCovered: Int = 0,

    /** short percentage_houses_covered — процент покрытых домов. */
    var percentageHousesCovered: Int = 0,

    /** short house_population — население дома. */
    var housePopulation: Int = 0,

    /** short house_population_room — вместимость дома. */
    var housePopulationRoom: Int = 0,

    /** short distance_from_entry — расстояние от входа. */
    var distanceFromEntry: Int = 0,

    /** short house_highest_population — максимальное население дома. */
    var houseHighestPopulation: Int = 0,

    /** short house_unreachable_ticks — тики недостижимости дома. */
    var houseUnreachableTicks: Int = 0,

    /** unsigned char road_access_x — X доступа к дороге. */
    var roadAccessX: Int = 0,

    /** unsigned char road_access_y — Y доступа к дороге. */
    var roadAccessY: Int = 0,

    /** short figure_id — идентификатор фигуры. */
    var figureId: Int = 0,

    /** short figure_id2 — идентификатор фигуры 2 (labor seeker or market buyer). */
    var figureId2: Int = 0,

    /** short immigrant_figure_id — идентификатор фигуры иммигранта. */
    var immigrantFigureId: Int = 0,

    /** short figure_id4 — идентификатор фигуры 4 (tower ballista or burning ruin prefect). */
    var figureId4: Int = 0,

    /** unsigned char figure_spawn_delay — задержка спавна фигуры. */
    var figureSpawnDelay: Int = 0,

    /** unsigned char figure_roam_direction — направление блуждания фигуры. */
    var figureRoamDirection: Int = 0,

    /** unsigned char has_water_access — доступ к воде (фонтан/резервуар). */
    var hasWaterAccess: Boolean = false,

    /** short prev_part_building_id — идентификатор предыдущей части здания. */
    var prevPartBuildingId: Int = 0,

    /** short next_part_building_id — идентификатор следующей части здания. */
    var nextPartBuildingId: Int = 0,

    /** short loads_stored — сколько товаров загружено в мастерской. */
    var loadsStored: Int = 0,

    /** unsigned char has_well_access — доступ к колодцу. */
    var hasWellAccess: Int = 0,

    /** short num_workers — число рабочих. */
    var numWorkers: Int = 0,

    /** unsigned char labor_category — категория рабочих. */
    var laborCategory: Int = 0,

    /** unsigned char output_resource_id — идентификатор выходного ресурса. */
    var outputResourceId: Int = 0,

    /** unsigned char has_road_access — доступ к дороге. */
    var hasRoadAccess: Int = 0,

    /** unsigned char house_criminal_active — активный преступник в доме. */
    var houseCriminalActive: Int = 0,

    /** short damage_risk — риск повреждения. */
    var damageRisk: Int = 0,

    /** short fire_risk — риск пожара. */
    var fireRisk: Int = 0,

    /** short fire_duration — длительность пожара. */
    var fireDuration: Int = 0,

    /** unsigned char fire_proof — не горит и не обрушивается. */
    var fireProof: Int = 0,

    /** unsigned char house_figure_generation_delay — задержка генерации фигуры дома. */
    var houseFigureGenerationDelay: Int = 0,

    /** unsigned char house_tax_coverage — покрытие налогом дома. */
    var houseTaxCoverage: Int = 0,

    /** short formation_id — идентификатор формации. */
    var formationId: Int = 0,

    /** union data — специфичные для типа данные. */
    var data: BuildingData = BuildingData(),

    /** int tax_income_or_storage — налоговый доход или хранилище. */
    var taxIncomeOrStorage: Int = 0,

    /** unsigned char house_days_without_food — дней дома без еды. */
    var houseDaysWithoutFood: Int = 0,

    /** unsigned char ruin_has_plague — чума в руинах. */
    var ruinHasPlague: Int = 0,

    /** signed char desirability — желательность. */
    var desirability: Int = 0,

    /** unsigned char is_deleted — удалено. */
    var isDeleted: Int = 0,

    /** unsigned char is_adjacent_to_water — примыкание к воде. */
    var isAdjacentToWater: Int = 0,

    /** unsigned char storage_id — идентификатор хранилища. */
    var storageId: Int = 0,

    /**
     * signed char sentiment.house_happiness — настроение дома (union-алиас `sentiment`).
     *
     * В C это поле union `sentiment`; какое именно поле union используется —
     * неважно (комментарий в `building_state.c`). Отдельное поле вместо
     * holder-класса — см. KDoc файла.
     */
    var sentimentHouseHappiness: Int = 0,

    /** unsigned char show_on_problem_overlay — показывать на оверлее проблем. */
    var showOnProblemOverlay: Int = 0,
)

/**
 * Разunion-данные здания — порт анонимного union `building.data`
 * из `building/building.h`.
 *
 * ЗАГЛУШКА: в Kotlin вместо union используются nullable-поля; заполнено
 * то, что нужно `buildingAnimationOffset` (`dock`, `industry`) и
 * сериализации `building_state.c` (все ветки: `house`, `market`, `granary`,
 * `dock`, `industry`, `entertainment`). Остальные поля веток будут
 * дополняться при переносе соответствующих модулей.
 */
data class BuildingData(
    /** Ветка union `dock` — данные дока. */
    val dock: DockData? = null,

    /** Ветка union `industry` — данные промышленного здания. */
    val industry: IndustryData? = null,

    /** Ветка union `house` — данные дома. */
    val house: HouseData? = null,

    /** Ветка union `market` — данные рынка. */
    val market: MarketData? = null,

    /** Ветка union `granary` — данные зернохранилища. */
    val granary: GranaryData? = null,

    /** Ветка union `entertainment` — данные развлечений. */
    val entertainment: EntertainmentData? = null,
)

/**
 * Данные дока — порт вложенной структуры `building.data.dock`
 * из `building/building.h`.
 *
 * ЗАГЛУШКА: поля перенесены по сериализации `building_state.c` и
 * `buildingAnimationOffset`; заполнение происходит при переносе модуля dock.
 */
data class DockData(
    /** unsigned char num_ships — число кораблей на доке. */
    var numShips: Int = 0,

    /** short queued_docker_id — идентификатор поставщика в очереди. */
    var queuedDockerId: Int = 0,

    /** signed char orientation — ориентация дока. */
    var orientation: Int = 0,

    /** short docker_ids[3] — идентификаторы докеров. */
    val dockerIds: IntArray = IntArray(3),

    /** short trade_ship_id — идентификатор торгового корабля. */
    var tradeShipId: Int = 0,
)

/**
 * Данные рынка — порт вложенной структуры `building.data.market`
 * из `building/building.h`.
 *
 * ЗАГЛУШКА: поля перенесены по сериализации `building_state.c`; заполнение
 * происходит при переносе модуля market.
 */
data class MarketData(
    /** short inventory[INVENTORY_MAX] — инвентарь рынка. */
    val inventory: IntArray = IntArray(INVENTORY_MAX),

    /** short pottery_demand — спрос на керамику. */
    var potteryDemand: Int = 0,

    /** short furniture_demand — спрос на мебель. */
    var furnitureDemand: Int = 0,

    /** short oil_demand — спрос на масло. */
    var oilDemand: Int = 0,

    /** short wine_demand — спрос на вино. */
    var wineDemand: Int = 0,

    /** unsigned char fetch_inventory_id — идентификатор fetching-инвентаря. */
    var fetchInventoryId: Int = 0,
)

/**
 * Данные зернохранилища — порт вложенной структуры `building.data.granary`
 * из `building/building.h`.
 *
 * ЗАГЛУШКА: поле перенесено по сериализации `building_state.c`; заполнение
 * происходит при переносе модуля granary.
 */
data class GranaryData(
    /** short resource_stored[RESOURCE_MAX] — хранимые ресурсы. */
    val resourceStored: IntArray = IntArray(RESOURCE_MAX),
)

/**
 * Данные промышленного здания — порт вложенной структуры `building.data.industry`
 * из `building/building.h`.
 *
 * ЗАГЛУШКА: поля перенесены по сериализации `building_state.c` и
 * `buildingAnimationOffset` (ветка виноделия); заполнение происходит при
 * переносе модуля industry.
 */
data class IndustryData(
    /** short progress — прогресс производства. */
    var progress: Int = 0,

    /** unsigned char blessing_days_left — дней благословения осталось. */
    var blessingDaysLeft: Int = 0,

    /** unsigned char curse_days_left — дней проклятия осталось. */
    var curseDaysLeft: Int = 0,

    /** unsigned char has_raw_materials — наличие сырья. */
    var hasRawMaterials: Int = 0,

    /** unsigned char has_fish — наличие рыбы. */
    var hasFish: Int = 0,

    /** unsigned char orientation — ориентация. */
    var orientation: Int = 0,

    /** short fishing_boat_id — идентификатор рыболовного судна. */
    var fishingBoatId: Int = 0,
)

/**
 * Данные развлечений — порт вложенной структуры `building.data.entertainment`
 * из `building/building.h`.
 *
 * ЗАГЛУШКА: поля перенесены по сериализации `building_state.c` (fallback-ветка);
 * заполнение происходит при переносе соответствующего модуля.
 */
data class EntertainmentData(
    /** unsigned char num_shows — число представлений. */
    var numShows: Int = 0,

    /** unsigned char days1 — день 1. */
    var days1: Int = 0,

    /** unsigned char days2 — день 2. */
    var days2: Int = 0,

    /** unsigned char play — представление. */
    var play: Int = 0,
)

/**
 * Данные дома — порт вложенной структуры `building.data.house`
 * из `building/building.h`.
 *
 * ЗАГЛУШКА: поля перенесены по сериализации `building_state.c`; заполнение
 * происходит при переносе модуля house.
 */
data class HouseData(
    /** short inventory[INVENTORY_MAX] — инвентарь дома. */
    val inventory: IntArray = IntArray(INVENTORY_MAX),

    /** unsigned char theater — театр. */
    var theater: Int = 0,

    /** unsigned char amphitheater_actor — амфитеатр (актёр). */
    var amphitheaterActor: Int = 0,

    /** unsigned char amphitheater_gladiator — амфитеатр (гладиатор). */
    var amphitheaterGladiator: Int = 0,

    /** unsigned char colosseum_gladiator — колизей (гладиатор). */
    var colosseumGladiator: Int = 0,

    /** unsigned char colosseum_lion — колизей (лев). */
    var colosseumLion: Int = 0,

    /** unsigned char hippodrome — ипподром. */
    var hippodrome: Int = 0,

    /** unsigned char school — школа. */
    var school: Int = 0,

    /** unsigned char library — библиотека. */
    var library: Int = 0,

    /** unsigned char academy — академия. */
    var academy: Int = 0,

    /** unsigned char barber — парикмахерская. */
    var barber: Int = 0,

    /** unsigned char clinic — клиника. */
    var clinic: Int = 0,

    /** unsigned char bathhouse — баня. */
    var bathhouse: Int = 0,

    /** unsigned char hospital — госпиталь. */
    var hospital: Int = 0,

    /** unsigned char temple_ceres — храм Цереры. */
    var templeCeres: Int = 0,

    /** unsigned char temple_neptune — храм Нептуна. */
    var templeNeptune: Int = 0,

    /** unsigned char temple_mercury — храм Меркурия. */
    var templeMercury: Int = 0,

    /** unsigned char temple_mars — храм Марса. */
    var templeMars: Int = 0,

    /** unsigned char temple_venus — храм Венеры. */
    var templeVenus: Int = 0,

    /** unsigned char no_space_to_expand — нет места для расширения. */
    var noSpaceToExpand: Int = 0,

    /** unsigned char num_foods — число видов еды. */
    var numFoods: Int = 0,

    /** unsigned char entertainment — развлечения. */
    var entertainment: Int = 0,

    /** unsigned char education — образование. */
    var education: Int = 0,

    /** unsigned char health — здоровье. */
    var health: Int = 0,

    /** unsigned char num_gods — число богов. */
    var numGods: Int = 0,

    /** unsigned char devolve_delay — задержка деградации. */
    var devolveDelay: Int = 0,

    /** unsigned char evolve_text_id — текст эволюции. */
    var evolveTextId: Int = 0,
)
/**
 * Реестр всех зданий — порт `static building all_buildings[MAX_BUILDINGS]`.
 *
 * Массив мутабельных [Building]; [buildingGet] возвращает `items[id]`
 * (аналог указателя `&all_buildings[id]`). Инициализация — значения по
 * умолчанию [Building] (аналог C-static zero-инициализации; отклонение:
 * `type` равен дефолту data class `THEATER`, а не 0). `id` присваивается
 * только в [buildingClearAll] и [buildingLoadState].
 */
private object BuildingList {
    /** Ячейки реестра зданий. */
    val items: Array<Building> = Array(MAX_BUILDINGS) { Building() }
}

/**
 * Служебные счётчики — порт `static struct { ... } extra` из `building/building.c`.
 */
private object BuildingExtraState {
    /** int highest_id_in_use — максимальный занятый слот. */
    var highestIdInUse: Int = 0

    /** int highest_id_ever — максимальный занятый слот за всю игру. */
    var highestIdEver: Int = 0

    /** int created_sequence — счётчик созданий зданий. */
    var createdSequence: Int = 0

    /** int incorrect_houses — счётчик повреждённых домов. */
    var incorrectHouses: Int = 0

    /** int unfixable_houses — счётчик нечинимых домов. */
    var unfixableHouses: Int = 0
}

/**
 * Сбрасывает все поля здания к дефолтам (`resetBuilding`).
 *
 * Аналог `memset(b, 0, sizeof(building))` из C: все поля получают значения
 * по умолчанию data class [Building]. Отклонение от строгого нуля: `type`
 * сбрасывается к дефолту `THEATER` (дефолт data class), а не к `0`
 * (`BUILDING_NONE`) — в enum [BuildingType] нет константы со значением 0.
 *
 * @param b Здание
 */
private fun resetBuilding(b: Building) {
    b.id = 0
    b.state = 0
    b.factionId = 0
    b.unknownValue = 0
    b.size = 0
    b.houseIsMerged = 0
    b.houseSize = 0
    b.x = 0
    b.y = 0
    b.gridOffset = 0
    b.type = BuildingType.THEATER
    b.subtypeHouseLevel = 0
    b.subtypeNativeMeetingCenterId = 0
    b.roadNetworkId = 0
    b.createdSequence = 0
    b.housesCovered = 0
    b.percentageHousesCovered = 0
    b.housePopulation = 0
    b.housePopulationRoom = 0
    b.distanceFromEntry = 0
    b.houseHighestPopulation = 0
    b.houseUnreachableTicks = 0
    b.roadAccessX = 0
    b.roadAccessY = 0
    b.figureId = 0
    b.figureId2 = 0
    b.immigrantFigureId = 0
    b.figureId4 = 0
    b.figureSpawnDelay = 0
    b.figureRoamDirection = 0
    b.hasWaterAccess = false
    b.prevPartBuildingId = 0
    b.nextPartBuildingId = 0
    b.loadsStored = 0
    b.hasWellAccess = 0
    b.numWorkers = 0
    b.laborCategory = 0
    b.outputResourceId = 0
    b.hasRoadAccess = 0
    b.houseCriminalActive = 0
    b.damageRisk = 0
    b.fireRisk = 0
    b.fireDuration = 0
    b.fireProof = 0
    b.houseFigureGenerationDelay = 0
    b.houseTaxCoverage = 0
    b.formationId = 0
    b.data = BuildingData()
    b.taxIncomeOrStorage = 0
    b.houseDaysWithoutFood = 0
    b.ruinHasPlague = 0
    b.desirability = 0
    b.isDeleted = 0
    b.isAdjacentToWater = 0
    b.storageId = 0
    b.sentimentHouseHappiness = 0
    b.showOnProblemOverlay = 0
}

/**
 * Удаляет здание (`building_delete`, private).
 *
 * Точный перенос: `building_clear_related_data(b)` + `memset` + восстановление
 * `id` (оригинал сохраняет `id` после memset).
 *
 * @param b Здание
 */
private fun buildingDelete(b: Building) {
    buildingClearRelatedData(b)
    val id = b.id
    resetBuilding(b)
    b.id = id
}

/**
 * Возвращает здание по идентификатору (`building_get`).
 *
 * Точный перенос: `building_get` возвращает `&all_buildings[id]` — указатель
 * на ячейку реестра. Реестр хранит мутабельные ссылки, поэтому возвращается
 * сам элемент [BuildingList.items] (аналог указателя).
 *
 * @param id Идентификатор здания
 * @return Здание из реестра
 */
fun buildingGet(id: Int): Building = BuildingList.items[id]

/**
 * Возвращает главное здание составного (`building_main`).
 *
 * Точный перенос: идёт по цепочке `prev_part_building_id` не более 9 шагов;
 * если у текущего здания `prev_part_building_id <= 0` — оно главное.
 * Если цепочка не замыкается за 9 шагов — возвращается `&all_buildings[0]`.
 *
 * @param b Здание
 * @return Главное здание составного
 */
fun buildingMain(b: Building): Building {
    var current = b
    for (guard in 0 until 9) {
        if (current.prevPartBuildingId <= 0) {
            return current
        }
        current = BuildingList.items[current.prevPartBuildingId]
    }
    return BuildingList.items[0]
}

/**
 * Возвращает следующее здание составного (`building_next`).
 *
 * Точный перенос: `&all_buildings[b->next_part_building_id]`.
 *
 * @param b Здание
 * @return Следующее здание составного
 */
fun buildingNext(b: Building): Building = BuildingList.items[b.nextPartBuildingId]

/**
 * Создаёт здание (`building_create`).
 *
 * Точный перенос: ищет первый свободный слот (состояние `UNUSED` и отсутствие
 * в истории undo) с индекса 1; при переполнении показывает предупреждение
 * [WARNING_DATA_LIMIT_REACHED] и возвращает `&all_buildings[0]`.
 *
 * Странности оригинала, сохранённые при переносе:
 * - `id` не присваивается — полагается на то, что `id` проставлен
 *   [buildingClearAll] или [buildingLoadState];
 * - `subtype.house_level` и `subtype.workshop_type` — одно поле union
 *   ([Building.subtypeHouseLevel]): сначала пишется уровень дома, затем
 *   для мастерских — тип переработки.
 *
 * @param type Тип создаваемого здания
 * @param x Координата X
 * @param y Координата Y
 * @return Созданное здание (или `&all_buildings[0]` при переполнении)
 */
fun buildingCreate(type: BuildingType, x: Int, y: Int): Building {
    var b: Building? = null
    for (i in 1 until MAX_BUILDINGS) {
        if (BuildingList.items[i].state == BuildingState.UNUSED.value && !gameUndoContainsBuilding(i)) {
            b = BuildingList.items[i]
            break
        }
    }
    if (b == null) {
        cityWarningShow(WARNING_DATA_LIMIT_REACHED)
        return BuildingList.items[0]
    }

    val props = buildingPropertiesForType(type)
    b.data = BuildingData()
    b.state = BuildingState.CREATED.value
    b.factionId = 1
    b.unknownValue = cityBuildingsUnknownValue()
    b.type = type
    b.size = props.size
    b.createdSequence = BuildingExtraState.createdSequence++
    b.sentimentHouseHappiness = 50
    b.distanceFromEntry = 0

    // House size: SMALL_TENT(10)..LUXURY_PALACE(29) — числовые диапазоны,
    // house-константы в enum BuildingType не добавлены (см. buildingIsHouse).
    b.houseSize = 0
    if (type.value in 10..19) { // BUILDING_HOUSE_SMALL_TENT(10)..BUILDING_HOUSE_MEDIUM_INSULA(19)
        b.houseSize = 1
    } else if (type.value in 20..23) { // BUILDING_HOUSE_LARGE_INSULA(20)..BUILDING_HOUSE_MEDIUM_VILLA(23)
        b.houseSize = 2
    } else if (type.value in 24..27) { // BUILDING_HOUSE_LARGE_VILLA(24)..BUILDING_HOUSE_MEDIUM_PALACE(27)
        b.houseSize = 3
    } else if (type.value in 28..29) { // BUILDING_HOUSE_LARGE_PALACE(28)..BUILDING_HOUSE_LUXURY_PALACE(29)
        b.houseSize = 4
    }

    // subtype.house_level — уровень дома (union-алиас `subtype`).
    if (buildingIsHouse(type)) {
        b.subtypeHouseLevel = type.value - 10 // BUILDING_HOUSE_VACANT_LOT = 10
    } else {
        b.subtypeHouseLevel = 0
    }

    // output_resource_id + subtype.workshop_type (то же поле union).
    when (type) {
        BuildingType.WHEAT_FARM -> b.outputResourceId = ResourceType.WHEAT.value
        BuildingType.VEGETABLE_FARM -> b.outputResourceId = ResourceType.VEGETABLES.value
        BuildingType.FRUIT_FARM -> b.outputResourceId = ResourceType.FRUIT.value
        BuildingType.OLIVE_FARM -> b.outputResourceId = ResourceType.OLIVES.value
        BuildingType.VINES_FARM -> b.outputResourceId = ResourceType.VINES.value
        BuildingType.PIG_FARM -> b.outputResourceId = ResourceType.MEAT.value
        BuildingType.MARBLE_QUARRY -> b.outputResourceId = ResourceType.MARBLE.value
        BuildingType.IRON_MINE -> b.outputResourceId = ResourceType.IRON.value
        BuildingType.TIMBER_YARD -> b.outputResourceId = ResourceType.TIMBER.value
        BuildingType.CLAY_PIT -> b.outputResourceId = ResourceType.CLAY.value
        BuildingType.WINE_WORKSHOP -> {
            b.outputResourceId = ResourceType.WINE.value
            b.subtypeHouseLevel = WORKSHOP_VINES_TO_WINE
        }
        BuildingType.OIL_WORKSHOP -> {
            b.outputResourceId = ResourceType.OIL.value
            b.subtypeHouseLevel = WORKSHOP_OLIVES_TO_OIL
        }
        BuildingType.WEAPONS_WORKSHOP -> {
            b.outputResourceId = ResourceType.WEAPONS.value
            b.subtypeHouseLevel = WORKSHOP_IRON_TO_WEAPONS
        }
        BuildingType.FURNITURE_WORKSHOP -> {
            b.outputResourceId = ResourceType.FURNITURE.value
            b.subtypeHouseLevel = WORKSHOP_TIMBER_TO_FURNITURE
        }
        BuildingType.POTTERY_WORKSHOP -> {
            b.outputResourceId = ResourceType.POTTERY.value
            b.subtypeHouseLevel = WORKSHOP_CLAY_TO_POTTERY
        }
        else -> b.outputResourceId = ResourceType.NONE.value
    }

    if (type == BuildingType.GRANARY) {
        val granary = GranaryData()
        granary.resourceStored[ResourceType.NONE.value] = 2400
        b.data = b.data.copy(granary = granary)
    }

    b.x = x
    b.y = y
    b.gridOffset = mapGridOffset(x, y)
    b.houseFigureGenerationDelay = mapRandomGet(b.gridOffset) and 0x7f
    b.figureRoamDirection = b.houseFigureGenerationDelay and 6
    b.fireProof = props.fireProof
    b.isAdjacentToWater = mapTerrainIsAdjacentToWater(x, y, b.size)
    return b
}

/**
 * Очищает связанные данные здания (`building_clear_related_data`).
 *
 * Точный перенос: семь независимых `if` (не else-if) — оригинал пишет
 * именно так.
 *
 * @param b Здание
 */
fun buildingClearRelatedData(b: Building) {
    if (b.storageId != 0) {
        buildingStorageDelete(b.storageId)
        b.storageId = 0
    }
    if (b.type == BuildingType.SENATE) {
        cityBuildingsRemoveSenate(b)
    }
    if (b.type == BuildingType.DOCK) {
        cityBuildingsRemoveDock()
    }
    if (b.type == BuildingType.BARRACKS) {
        cityBuildingsRemoveBarracks(b)
    }
    if (b.type == BuildingType.DISTRIBUTION_CENTER_UNUSED) {
        cityBuildingsRemoveDistributionCenter(b)
    }
    if (b.type == BuildingType.FORT) {
        formationLegionDeleteForFort(b)
    }
    if (b.type == BuildingType.HIPPODROME) {
        cityBuildingsRemoveHippodrome()
    }
}

/**
 * Обновляет состояние всех зданий (`building_update_state`).
 *
 * Точный перенос: обход слотов с 1; promotion CREATED → IN_USE до ветки
 * удаления; флаги пересчёта стен/акведуков/дорог/рельефа собираются в цикле
 * и применяются после.
 */
fun buildingUpdateState() {
    var landRecalc = 0
    var wallRecalc = 0
    var roadRecalc = 0
    var aqueductRecalc = 0
    for (i in 1 until MAX_BUILDINGS) {
        val b = BuildingList.items[i]
        if (b.state == BuildingState.CREATED.value) {
            b.state = BuildingState.IN_USE.value
        }
        if (b.state != BuildingState.IN_USE.value || b.houseSize == 0) {
            if (b.state == BuildingState.UNDO.value || b.state == BuildingState.DELETED_BY_PLAYER.value) {
                if (b.type == BuildingType.TOWER || b.type == BuildingType.GATEHOUSE) {
                    wallRecalc = 1
                    roadRecalc = 1
                } else if (b.type == BuildingType.RESERVOIR) {
                    aqueductRecalc = 1
                } else if (b.type == BuildingType.GRANARY) {
                    roadRecalc = 1
                }
                mapBuildingTilesRemove(i, b.x, b.y)
                landRecalc = 1
                buildingDelete(b)
            } else if (b.state == BuildingState.RUBBLE.value) {
                if (b.houseSize != 0) {
                    cityPopulationRemoveHomeRemoved(b.housePopulation)
                }
                buildingDelete(b)
            } else if (b.state == BuildingState.DELETED_BY_GAME.value) {
                buildingDelete(b)
            }
        }
    }
    if (wallRecalc != 0) {
        mapTilesUpdateAllWalls()
    }
    if (aqueductRecalc != 0) {
        mapTilesUpdateAllAqueducts(0)
    }
    if (landRecalc != 0) {
        mapRoutingUpdateLand()
    }
    if (roadRecalc != 0) {
        mapTilesUpdateAllRoads()
    }
}

/**
 * Обновляет привлекательность всех зданий (`building_update_desirability`).
 *
 * Точный перенос: обход слотов с 1; только здания в состоянии `IN_USE`;
 * привлекательность = `map_desirability_get_max` + 10 за примыкание к воде
 * + бонус за высоту карты (elevation-ветвление с default +18).
 */
fun buildingUpdateDesirability() {
    for (i in 1 until MAX_BUILDINGS) {
        val b = BuildingList.items[i]
        if (b.state != BuildingState.IN_USE.value) {
            continue
        }
        b.desirability = mapDesirabilityGetMax(b.x, b.y, b.size)
        if (b.isAdjacentToWater != 0) {
            b.desirability += 10
        }
        when (mapElevationAt(b.gridOffset)) {
            0 -> {}
            1 -> b.desirability += 10
            2 -> b.desirability += 12
            3 -> b.desirability += 14
            4 -> b.desirability += 16
            else -> b.desirability += 18
        }
    }
}

/**
 * Проверка, является ли тип здания домом (`building_is_house`).
 *
 * Точный перенос: `type >= BUILDING_HOUSE_VACANT_LOT && type <= BUILDING_HOUSE_LUXURY_PALACE`
 * (диапазон 10..29). House-константы диапазона в enum [BuildingType] не добавлены —
 * сравнение по числовому `value` достаточно, как в C.
 *
 * @param type Тип здания
 * @return `true`, если тип попадает в диапазон домов
 */
fun buildingIsHouse(type: BuildingType): Boolean =
    type.value in 10..29

/**
 * Проверка, является ли тип здания фортом (`building_is_fort`).
 *
 * Точный перенос: `type == BUILDING_FORT_LEGIONARIES || type == BUILDING_FORT_JAVELIN
 * || type == BUILDING_FORT_MOUNTED`.
 *
 * @param type Тип здания
 * @return `true`, если тип — один из фортов
 */
fun buildingIsFort(type: BuildingType): Boolean =
    type == BuildingType.FORT_LEGIONARIES || type == BuildingType.FORT_JAVELIN || type == BuildingType.FORT_MOUNTED

/**
 * Возвращает максимальный занятый слот (`building_get_highest_id`).
 *
 * Точный перенос: `extra.highest_id_in_use`.
 *
 * @return Максимальный занятый слот
 */
fun buildingGetHighestId(): Int = BuildingExtraState.highestIdInUse

/**
 * Пересчитывает максимальный занятый слот (`building_update_highest_id`).
 *
 * Точный перенос: обход слотов с 1; `highest_id_in_use` — последний слот
 * не в состоянии `UNUSED`; `highest_id_ever` — максимум из текущего и
 * прежнего значения.
 */
fun buildingUpdateHighestId() {
    BuildingExtraState.highestIdInUse = 0
    for (i in 1 until MAX_BUILDINGS) {
        if (BuildingList.items[i].state != BuildingState.UNUSED.value) {
            BuildingExtraState.highestIdInUse = i
        }
    }
    if (BuildingExtraState.highestIdInUse > BuildingExtraState.highestIdEver) {
        BuildingExtraState.highestIdEver = BuildingExtraState.highestIdInUse
    }
}

/**
 * Добавляет повреждённый дом в totals (`building_totals_add_corrupted_house`).
 *
 * Точный перенос: `extra.incorrect_houses++`; при `unfixable != 0` также
 * `extra.unfixable_houses++`.
 *
 * @param unfixable Дом нечиним (`true`/`false` в C, `Int` по конвенции)
 */
fun buildingTotalsAddCorruptedHouse(unfixable: Int) {
    BuildingExtraState.incorrectHouses++
    if (unfixable != 0) {
        BuildingExtraState.unfixableHouses++
    }
}

/**
 * Обнуляет все здания и счётчики (`building_clear_all`).
 *
 * Точный перенос: обнуление слотов от 0 (включая нулевой) с присвоением
 * `id = i`; остальные обходы модуля — от 1.
 */
fun buildingClearAll() {
    for (i in 0 until MAX_BUILDINGS) {
        resetBuilding(BuildingList.items[i])
        BuildingList.items[i].id = i
    }
    BuildingExtraState.highestIdInUse = 0
    BuildingExtraState.highestIdEver = 0
    BuildingExtraState.createdSequence = 0
    BuildingExtraState.incorrectHouses = 0
    BuildingExtraState.unfixableHouses = 0
}

/**
 * Сохраняет состояние зданий в буфер (`building_save_state`).
 *
 * Точный перенос: сериализация всех слотов от 0, затем счётчики; `skip(4)`
 * сразу после `highest_id_ever` (итого 8 байт на поле).
 *
 * @param buf Буфер зданий
 * @param highestId Буфер `highest_id_in_use`
 * @param highestIdEver Буфер `highest_id_ever`
 * @param sequence Буфер `created_sequence`
 * @param corruptHouses Буфер повреждённых домов
 */
fun buildingSaveState(
    buf: Buffer,
    highestId: Buffer,
    highestIdEver: Buffer,
    sequence: Buffer,
    corruptHouses: Buffer,
) {
    for (i in 0 until MAX_BUILDINGS) {
        buildingStateSaveToBuffer(buf, BuildingList.items[i])
    }
    highestId.writeI32(BuildingExtraState.highestIdInUse)
    highestIdEver.writeI32(BuildingExtraState.highestIdEver)
    highestIdEver.skip(4)
    sequence.writeI32(BuildingExtraState.createdSequence)
    corruptHouses.writeI32(BuildingExtraState.incorrectHouses)
    corruptHouses.writeI32(BuildingExtraState.unfixableHouses)
}

/**
 * Загружает состояние зданий из буфера (`building_load_state`).
 *
 * Точный перенос: зеркало [buildingSaveState]; после загрузки каждого слота
 * присваивается `id = i`.
 *
 * @param buf Буфер зданий
 * @param highestId Буфер `highest_id_in_use`
 * @param highestIdEver Буфер `highest_id_ever`
 * @param sequence Буфер `created_sequence`
 * @param corruptHouses Буфер повреждённых домов
 */
fun buildingLoadState(
    buf: Buffer,
    highestId: Buffer,
    highestIdEver: Buffer,
    sequence: Buffer,
    corruptHouses: Buffer,
) {
    for (i in 0 until MAX_BUILDINGS) {
        buildingStateLoadFromBuffer(buf, BuildingList.items[i])
        BuildingList.items[i].id = i
    }
    BuildingExtraState.highestIdInUse = highestId.readI32()
    BuildingExtraState.highestIdEver = highestIdEver.readI32()
    highestIdEver.skip(4)
    BuildingExtraState.createdSequence = sequence.readI32()
    BuildingExtraState.incorrectHouses = corruptHouses.readI32()
    BuildingExtraState.unfixableHouses = corruptHouses.readI32()
}

/**
 * Возвращает количество рабочих для здания по модели
 * (`building_model_get_laborers`) — **заглушка**.
 *
 * Точный перенос: `building/model.c` возвращает `model_get_building(type)->laborers`.
 *
 * Заглушка: реализация `building/model.c` ещё не перенесена.
 *
 * @param type Тип здания
 * @return Количество рабочих (пока 0)
 */
fun buildingModelGetLaborers(type: BuildingType): Int = 0
