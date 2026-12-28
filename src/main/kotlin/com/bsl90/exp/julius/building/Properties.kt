package com.bsl90.exp.julius.building

/**
 * Свойства здания — порт структуры `building_properties` из
 * `building/properties.h:6–11`.
 *
 * Таблица свойств по типу здания (`properties`) заполнена литералом в
 * `building/properties.c:3–145`; доступ — через [buildingPropertiesForType].
 *
 * Ловушка: [copy] у экземпляра, лежащего в таблице `properties`, отвязывает
 * копию от записи таблицы — мутируйте поля самого элемента, а не заменяйте
 * его копией.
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
 * Таблица свойств зданий по типу (`properties`, `building/properties.c:3–145`)
 * — дословный перенос C-литератора: 140 записей `{SZ FIRE GRP OFF}`.
 *
 * C-особенность: таблица больше максимума типов — 140 записей при
 * `BUILDING_TYPE_MAX = 115` (`building/type.h:129`) и максимальном значении
 * enum [BuildingType] 114; записи с индексами 115..139 — нулевые.
 *
 * C-`static` → файловый `private val`: доступ только через
 * [buildingPropertiesForType].
 */
private val properties: Array<BuildingProperties> = arrayOf(
    // SZ FIRE GRP OFF
    BuildingProperties(0, 0, 0, 0),
    BuildingProperties(0, 0, 0, 0),
    BuildingProperties(0, 0, 0, 0),
    BuildingProperties(0, 0, 0, 0),
    BuildingProperties(0, 0, 0, 0),
    BuildingProperties(1, 0, 112, 0),
    BuildingProperties(1, 0, 24, 26),
    BuildingProperties(1, 0, 0, 0),
    BuildingProperties(1, 0, 19, 2),
    BuildingProperties(0, 0, 0, 0),
    BuildingProperties(1, 0, 0, 0),
    BuildingProperties(1, 0, 0, 0),
    BuildingProperties(1, 0, 0, 0),
    BuildingProperties(1, 0, 0, 0),
    BuildingProperties(1, 0, 0, 0),
    BuildingProperties(1, 0, 0, 0),
    BuildingProperties(1, 0, 0, 0),
    BuildingProperties(1, 0, 0, 0),
    BuildingProperties(1, 0, 0, 0),
    BuildingProperties(1, 0, 0, 0),
    BuildingProperties(2, 0, 0, 0),
    BuildingProperties(2, 0, 0, 0),
    BuildingProperties(2, 0, 0, 0),
    BuildingProperties(2, 0, 0, 0),
    BuildingProperties(3, 0, 0, 0),
    BuildingProperties(3, 0, 0, 0),
    BuildingProperties(3, 0, 0, 0),
    BuildingProperties(3, 0, 0, 0),
    BuildingProperties(4, 0, 0, 0),
    BuildingProperties(4, 0, 0, 0),
    BuildingProperties(3, 0, 45, 0),
    BuildingProperties(2, 0, 46, 0),
    BuildingProperties(5, 0, 213, 0),
    BuildingProperties(5, 0, 48, 0),
    BuildingProperties(3, 0, 49, 0),
    BuildingProperties(3, 0, 50, 0),
    BuildingProperties(3, 0, 51, 0),
    BuildingProperties(3, 0, 52, 0),
    BuildingProperties(1, 1, 58, 0),
    BuildingProperties(1, 1, 59, 0),
    BuildingProperties(3, 1, 66, 0),
    BuildingProperties(1, 1, 61, 0),
    BuildingProperties(2, 1, 61, 1),
    BuildingProperties(3, 1, 61, 2),
    BuildingProperties(3, 1, 66, 0),
    BuildingProperties(3, 1, 66, 0),
    BuildingProperties(1, 0, 68, 0),
    BuildingProperties(3, 0, 70, 0),
    BuildingProperties(2, 0, 185, 0),
    BuildingProperties(1, 0, 67, 0),
    BuildingProperties(3, 0, 66, 0),
    BuildingProperties(2, 0, 41, 0),
    BuildingProperties(3, 0, 43, 0),
    BuildingProperties(2, 0, 42, 0),
    BuildingProperties(4, 1, 66, 1),
    BuildingProperties(1, 0, 64, 0),
    BuildingProperties(3, 1, 205, 0),
    BuildingProperties(3, 1, 66, 0),
    BuildingProperties(2, 1, 17, 1),
    BuildingProperties(2, 1, 17, 0),
    BuildingProperties(2, 0, 71, 0),
    BuildingProperties(2, 0, 72, 0),
    BuildingProperties(2, 0, 73, 0),
    BuildingProperties(2, 0, 74, 0),
    BuildingProperties(2, 0, 75, 0),
    BuildingProperties(3, 0, 71, 1),
    BuildingProperties(3, 0, 72, 1),
    BuildingProperties(3, 0, 73, 1),
    BuildingProperties(3, 0, 74, 1),
    BuildingProperties(3, 0, 75, 1),
    BuildingProperties(2, 0, 22, 0),
    BuildingProperties(3, 0, 99, 0),
    BuildingProperties(1, 1, 82, 0),
    BuildingProperties(1, 1, 82, 0),
    BuildingProperties(2, 0, 77, 0),
    BuildingProperties(3, 0, 78, 0),
    BuildingProperties(2, 0, 79, 0),
    BuildingProperties(3, 0, 85, 0),
    BuildingProperties(4, 0, 86, 0),
    BuildingProperties(5, 0, 87, 0),
    BuildingProperties(2, 1, 184, 0),
    BuildingProperties(1, 1, 81, 0),
    BuildingProperties(1, 1, 0, 0),
    BuildingProperties(1, 1, 0, 0),
    BuildingProperties(0, 0, 0, 0),
    BuildingProperties(5, 0, 62, 0),
    BuildingProperties(2, 0, 63, 0),
    BuildingProperties(0, 0, 0, 0),
    BuildingProperties(1, 1, 183, 0),
    BuildingProperties(2, 1, 183, 2),
    BuildingProperties(3, 1, 25, 0),
    BuildingProperties(1, 1, 54, 0),
    BuildingProperties(1, 1, 23, 0),
    BuildingProperties(1, 1, 100, 0),
    BuildingProperties(3, 0, 201, 0),
    BuildingProperties(3, 0, 166, 0),
    BuildingProperties(0, 0, 0, 0),
    BuildingProperties(0, 0, 0, 0),
    BuildingProperties(2, 0, 76, 0),
    BuildingProperties(1, 1, 0, 0),
    BuildingProperties(3, 0, 37, 0),
    BuildingProperties(3, 0, 37, 0),
    BuildingProperties(3, 0, 37, 0),
    BuildingProperties(3, 0, 37, 0),
    BuildingProperties(3, 0, 37, 0),
    BuildingProperties(3, 0, 37, 0),
    BuildingProperties(2, 0, 38, 0),
    BuildingProperties(2, 0, 39, 0),
    BuildingProperties(2, 0, 65, 0),
    BuildingProperties(2, 0, 40, 0),
    BuildingProperties(2, 0, 44, 0),
    BuildingProperties(2, 0, 122, 0),
    BuildingProperties(2, 0, 123, 0),
    BuildingProperties(2, 0, 124, 0),
    BuildingProperties(2, 0, 125, 0),
    BuildingProperties(0, 0, 0, 0),
    BuildingProperties(1, 1, 0, 0),
    BuildingProperties(1, 1, 0, 0),
    BuildingProperties(1, 1, 0, 0),
    BuildingProperties(1, 1, 0, 0),
    BuildingProperties(1, 1, 0, 0),
    BuildingProperties(1, 1, 0, 0),
    BuildingProperties(1, 1, 0, 0),
    BuildingProperties(1, 1, 0, 0),
    BuildingProperties(1, 1, 0, 0),
    BuildingProperties(1, 1, 0, 0),
    BuildingProperties(1, 1, 0, 0),
    BuildingProperties(1, 1, 0, 0),
    BuildingProperties(1, 1, 0, 0),
    BuildingProperties(2, 1, 216, 0),
    BuildingProperties(1, 1, 0, 0),
    BuildingProperties(1, 1, 0, 0),
    BuildingProperties(1, 1, 0, 0),
    BuildingProperties(1, 1, 0, 0),
    BuildingProperties(0, 0, 0, 0),
    BuildingProperties(0, 0, 0, 0),
    BuildingProperties(0, 0, 0, 0),
    BuildingProperties(0, 0, 0, 0),
    BuildingProperties(0, 0, 0, 0),
    BuildingProperties(0, 0, 0, 0),
)

/**
 * Свойства здания по типу (`building_properties_for_type`,
 * `building/properties.c:147–150`).
 *
 * Возвращает элемент таблицы [properties] по числовому значению типа —
 * аналог C `&properties[type]` (указатель на элемент массива, а не копию).
 *
 * Проверка границ отсутствует, как в C: при `type.value` в диапазоне
 * 0..139 запись всегда есть (максимум enum [BuildingType] — 114); при
 * индексе ≥ 140 Kotlin выбросит [IndexOutOfBoundsException] вместо
 * C-неопределённого поведения.
 *
 * @param type Тип здания
 * @return Свойства здания из таблицы [properties]
 */
fun buildingPropertiesForType(type: BuildingType): BuildingProperties = properties[type.value]
