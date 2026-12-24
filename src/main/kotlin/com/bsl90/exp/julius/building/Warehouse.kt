package com.bsl90.exp.julius.building

/**
 * Склады — файл-заглушка модуля `building/warehouse.c` (+ `building/warehouse.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `building/warehouse.c` этот
 * файл дополняется реальными функциями на месте.
 */

/**
 * Снимает ресурс со складов города (`building_warehouses_remove_resource`) —
 * **заглушка**.
 *
 * Точный перенос: `building/warehouse.c` снимает [amount] единиц ресурса
 * [resource] со складов всех складов города и возвращает 1, если ресурс
 * снят полностью (`int building_warehouses_remove_resource(int resource, int
 * amount)` из `building/warehouse.h:44`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionPlace] для мрамора при
 * размещении храмов/оракула).
 *
 * Заглушка: реализация `building/warehouse.c` ещё не перенесена; всегда
 * возвращается 0 — «ресурс не снят». Последствие: мрамор не снимается со
 * складов — храмы/оракул строятся повторно без расхода мрамора до переноса
 * `building/warehouse.c`.
 *
 * @param resource Тип ресурса (значение enum `ResourceType`)
 * @param amount Количество единиц ресурса
 * @return 1, если ресурс снят полностью (пока всегда 0)
 */
fun buildingWarehousesRemoveResource(resource: Int, amount: Int): Int = 0