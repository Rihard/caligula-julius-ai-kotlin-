package com.bsl90.exp.julius.building

/**
 * Здание — порт структуры `building` из `building/building.h`.
 *
 * ЗАГЛУШКА: оставлены только поля, используемые портируемым кодом;
 * полный набор полей C-структуры будет добавлен по мере переноса модулей.
 */
data class Building(
    /** int id — идентификатор здания. */
    var id: Int = 0,

    /** unsigned char state — состояние здания (BuildingState). */
    var state: Int = 0,

    /** unsigned char size — размер здания. */
    var size: Int = 0,

    /** unsigned char x — координата X. */
    var x: Int = 0,

    /** unsigned char y — координата Y. */
    var y: Int = 0,

    /** building_type — тип здания. */
    var type: BuildingType = BuildingType.THEATER,

    /** unsigned char road_network_id — идентификатор сети дорог. */
    var roadNetworkId: Int = 0,

    /** short figure_id — идентификатор фигуры. */
    var figureId: Int = 0,

    /** short loads_stored — сколько товаров загружено в мастерской. */
    var loadsStored: Int = 0,

    /** short num_workers — число рабочих. */
    var numWorkers: Int = 0,

    /** unsigned char has_water_access — доступ к воде (фонтан/резервуар). */
    var hasWaterAccess: Boolean = false,

    /** union data — специфичные для типа данные. */
    var data: BuildingData = BuildingData(),
)