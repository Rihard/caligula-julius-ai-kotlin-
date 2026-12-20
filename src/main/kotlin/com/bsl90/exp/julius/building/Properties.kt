package com.bsl90.exp.julius.building

/**
 * Свойства здания — порт структуры `building_properties` из `building/properties.h`.
 *
 * Таблица свойств по типу здания (`building_properties_table`) заполняется
 * модулем `building/properties.c`; здесь перенесена только структура.
 */
data class BuildingProperties(
    /** int size — размер здания в клетках. */
    var size: Int = 0,

    /** int fire_proof — не горит (`true`/`false` в C, `Int` по конвенции). */
    var fireProof: Int = 0,

    /** int image_group — группа изображения. */
    var imageGroup: Int = 0,

    /** int image_offset — смещение изображения. */
    var imageOffset: Int = 0,
)

/**
 * Свойства здания по типу (`building_properties_for_type`) — **заглушка**.
 *
 * Точный перенос: `building/properties.c` ищет тип в таблице
 * `building_properties_table` и возвращает соответствующие `size`,
 * `fire_proof`, `image_group`, `image_offset`.
 *
 * Заглушка: таблица свойств ещё не перенесена, поэтому возвращается
 * [BuildingProperties] со значениями по умолчанию (все поля 0).
 * Вызывающий код ([buildingCreate]) получает `size = 0` для любого типа.
 *
 * @param type Тип здания
 * @return Свойства здания (пока нулевые)
 */
fun buildingPropertiesForType(type: BuildingType): BuildingProperties = BuildingProperties()