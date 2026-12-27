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

/**
 * Задача кладовщика не определена (`WAREHOUSE_TASK_NONE` из
 * `building/warehouse.h:14`) — складу не нужен кладовщик.
 *
 * Полный enum задач (`WAREHOUSE_TASK_GETTING = 0`, `WAREHOUSE_TASK_DELIVERING = 1`)
 * не добавлен полностью: `building/figure.c` использует только
 * `WAREHOUSE_TASK_NONE` и `WAREHOUSE_TASK_GETTING`.
 */
const val WAREHOUSE_TASK_NONE = -1

/**
 * Задача кладовщика «получить ресурс» (`WAREHOUSE_TASK_GETTING` из
 * `building/warehouse.h:15`) — кладовщик идёт за ресурсом.
 */
const val WAREHOUSE_TASK_GETTING = 0

/**
 * Результат определения задачи кладовщика склада
 * (`building_warehouse_determine_worker_task`).
 *
 * В C функция возвращает `int` (задачу), а ресурс пишет через выходной
 * параметр `int *resource`; здесь оба выхода объединены в data class
 * (прецедент [com.bsl90.exp.julius.map.WaterOrientationResult]).
 *
 * @property task Задача кладовщика ([WAREHOUSE_TASK_NONE]/[WAREHOUSE_TASK_GETTING])
 * @property resource Идентификатор ресурса (значение enum `ResourceType`)
 */
data class WarehouseWorkerTaskResult(
    val task: Int,
    val resource: Int,
)

/**
 * Определяет задачу кладовщика склада
 * (`building_warehouse_determine_worker_task`) — **заглушка**.
 *
 * Точный перенос: `building/warehouse.c:423` вычисляет процент рабочих
 * (`calc_percentage`); при `< 50` возвращает [WAREHOUSE_TASK_NONE]; иначе
 * перебирает ресурсы склада (`RESOURCE_MIN..RESOURCE_MAX`) на
 * `BUILDING_STORAGE_STATE_GETTING` (пропуская stockpile), считает
 * `room`/`loads_stored` по 8 частям склада и возвращает
 * [WAREHOUSE_TASK_GETTING] с ресурсом через выходной параметр `int *resource`
 * (`int building_warehouse_determine_worker_task(building *warehouse, int
 * *resource)` из `building/warehouse.h:45`; вызывается из
 * [com.bsl90.exp.julius.building.spawnFigureWarehouse]).
 *
 * Заглушка: реализация `building/warehouse.c` ещё не перенесена; возвращается
 * [WarehouseWorkerTaskResult] с [WAREHOUSE_TASK_NONE] — задача не определена.
 * Последствие: кладовщик склада не порождается до переноса `building/warehouse.c`.
 *
 * @param warehouse Здание склада
 * @return Задача кладовщика и ресурс (пока [WAREHOUSE_TASK_NONE], 0)
 */
fun buildingWarehouseDetermineWorkerTask(warehouse: Building): WarehouseWorkerTaskResult =
    WarehouseWorkerTaskResult(WAREHOUSE_TASK_NONE, 0)

/**
 * Количество единиц ресурса на складе (`building_warehouse_get_amount`) —
 * **заглушка**.
 *
 * Точный перенос: `building/warehouse.c:43` проходит по 8 частям склада
 * (`building_next`) и суммирует `loads_stored` частей, у которых
 * `subtype.warehouse_resource_id == resource` (`int
 * building_warehouse_get_amount(building *warehouse, int resource)` из
 * `building/warehouse.h:21`; вызывается из
 * [com.bsl90.exp.julius.building.buildingGranaryWarehouseCurse] для расчёта
 * `total_stored` склада).
 *
 * Заглушка: реализация `building/warehouse.c` ещё не перенесена;
 * возвращается 0. Последствие: в `buildingGranaryWarehouseCurse` склад
 * всегда «пустой» (`total_stored = 0`) — проклятие выбирает зернохранилище
 * с максимумом еды.
 *
 * @param warehouse Здание склада
 * @param resource Тип ресурса (значение enum `ResourceType`)
 * @return Количество загрузок ресурса (пока 0)
 */
fun buildingWarehouseGetAmount(warehouse: Building, resource: Int): Int = 0

/**
 * Снимает ресурс со склада при проклятии
 * (`building_warehouse_remove_resource_curse`) — **заглушка**.
 *
 * Точный перенос: `building/warehouse.c:134` проходит по 8 частям склада
 * (`building_next`) и снимает `loads_stored` с вызовом
 * `city_resource_remove_from_warehouse` (`void
 * building_warehouse_remove_resource_curse(building *warehouse, int amount)`
 * из `building/warehouse.h:27`; вызывается из
 * [com.bsl90.exp.julius.building.buildingGranaryWarehouseCurse] при
 * `big == 0`).
 *
 * Заглушка: реализация `building/warehouse.c` ещё не перенесена; no-op.
 * Последствие: проклятие не снимает ресурсы со склада.
 *
 * @param warehouse Здание склада
 * @param amount Количество единиц ресурса (в C — `CURSE_LOADS = 16`)
 */
fun buildingWarehouseRemoveResourceCurse(warehouse: Building, amount: Int) {
    // Заглушка: building/warehouse.c снимает loads_stored по частям склада.
}