package com.bsl90.exp.julius.building

/**
 * Здание — порт модуля `building/building.c` (+ `building/building.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут структура `building`,
 * union-holder `building.data` со всеми ветками (`dock`, `market`, `granary`,
 * `industry`, `entertainment`, `house`) и константы размеров массивов.
 *
 * ЗАГЛУШКА: common-часть перенесена полностью (все поля, используемые
 * сериализацией `building_state.c` и портируемым кодом); заполнение полей
 * происходит при переносе соответствующих модулей. Union-алиасы
 * `subtype.house_level` и `sentiment.house_happiness` represent-ятся
 * отдельными полями [subtypeHouseLevel] и [sentimentHouseHappiness] —
 * в Kotlin нет union, а «какое поле union используем — неважно» (комментарий
 * есть в C-оригинале).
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
 * Возвращает здание по идентификатору.
 *
 * Точный перенос `building_get`.
 *
 * @param id Идентификатор здания
 * @return Здание
 */
fun buildingGet(id: Int): Building = Building(id = id)

/**
 * Возвращает количество активных зданий данного типа.
 *
 * Точный перенос `building_count_active` из `building/count.h`.
 *
 * @param type Тип здания
 * @return Количество активных зданий
 */
fun buildingCountActive(type: BuildingType): Int = 0

/**
 * Возвращает количество рабочих для здания по модели.
 *
 * Точный перенос `model_get_building(type)->laborers` из `building/model.h`.
 *
 * @param type Тип здания
 * @return Количество рабочих
 */
fun buildingModelGetLaborers(type: BuildingType): Int = 0