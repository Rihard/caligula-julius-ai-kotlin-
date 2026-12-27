package com.bsl90.exp.julius.building

/**
 * Хранилище здания — порт `building/storage.c` (+ `building/storage.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции очистки ячейки
 * хранилища, используемые [buildingClearRelatedData].
 */

/**
 * Состояние хранилища «принимает ресурсы» (`BUILDING_STORAGE_STATE_ACCEPTING`
 * из `building/storage.h:16`) — значение по умолчанию (нулевое состояние
 * static-массива `data.storages`).
 */
const val BUILDING_STORAGE_STATE_ACCEPTING = 0

/**
 * Состояние хранилища «не принимает ресурсы» (`BUILDING_STORAGE_STATE_NOT_ACCEPTING`
 * из `building/storage.h:17`) — ресурс отключён (stockpile, mothball).
 */
const val BUILDING_STORAGE_STATE_NOT_ACCEPTING = 1

/**
 * Состояние хранилища «получение ресурса» (`BUILDING_STORAGE_STATE_GETTING`
 * из `building/storage.h:18`) — кладовщик идёт за ресурсом у другого
 * хранилища.
 */
const val BUILDING_STORAGE_STATE_GETTING = 2

/**
 * Удаляет ячейку хранилища (`building_storage_delete`) — **заглушка**.
 *
 * Точный перенос: `building/storage.c` очищает ячейку хранилища с указанным
 * идентификатором (освобождает её для другого здания).
 *
 * Заглушка: реализация `building/storage.c` ещё не перенесена.
 *
 * @param storageId Идентификатор ячейки хранилища
 */
fun buildingStorageDelete(storageId: Int) {
    // Заглушка: building/storage.c очищает ячейку хранилища.
}

/**
 * Создаёт хранилище (`building_storage_create`) — **заглушка**.
 *
 * Точный перенос: `building/storage.c` создаёт хранилище для здания и
 * возвращает его идентификатор (`int building_storage_create(void)` из
 * `building/storage.h:38`; вызывается из
 * [com.bsl90.exp.julius.building.addWarehouse] и
 * [com.bsl90.exp.julius.building.addToMap] в ветке `BUILDING_GRANARY`).
 *
 * Заглушка: реализация `building/storage.c` ещё не перенесена. Последствие:
 * `storageId = 0` у зернохранилища и склада до переноса `building/storage.c`.
 *
 * @return Идентификатор хранилища (пока 0)
 */
fun buildingStorageCreate(): Int = 0

/**
 * Хранилище здания — порт структуры `building_storage`
 * (`building/storage.h:24–27`).
 *
 * В C `building_storage_get` возвращает указатель на элемент static-массива
 * `data.storages` (массив полон с инициализацией — тип не nullable); здесь
 * data class со значениями по умолчанию, соответствующими нетронутому
 * (zero-init) состоянию: [emptyAll] = 0, все состояния ресурсов —
 * [BUILDING_STORAGE_STATE_ACCEPTING].
 *
 * @property emptyAll Флаг «вынести всю еду в другое зернохранилище»
 *     (C `int empty_all`; используется только как условие)
 * @property resourceState Состояния ресурсов хранилища
 *     (`building_storage_state resource_state[RESOURCE_MAX]`; значения —
 *     [BUILDING_STORAGE_STATE_ACCEPTING]/[BUILDING_STORAGE_STATE_NOT_ACCEPTING]/
 *     [BUILDING_STORAGE_STATE_GETTING])
 */
data class BuildingStorage(
    var emptyAll: Int = 0,
    var resourceState: IntArray = IntArray(RESOURCE_MAX),
)

/**
 * Возвращает хранилище здания по идентификатору (`building_storage_get`) —
 * **заглушка**.
 *
 * Точный перенос: `building/storage.c:74` возвращает
 * `&data.storages[storage_id].storage` — указатель на элемент static-массива
 * ячеек хранилищ (`const building_storage *building_storage_get(int
 * storage_id)` из `building/storage.h:58`; вызывается из
 * [com.bsl90.exp.julius.building.buildingGranaryForStoring],
 * [com.bsl90.exp.julius.building.buildingGranaryDetermineWorkerTask] и
 * других функций зернохранилищ).
 *
 * Заглушка: реализация `building/storage.c` ещё не перенесена; возвращается
 * новый [BuildingStorage] со значениями по умолчанию — `emptyAll = 0`, все
 * состояния ресурсов [BUILDING_STORAGE_STATE_ACCEPTING] (нулевое значение —
 * «значение нетронутого состояния» static-массива). Последствие: все
 * зернохранилища/склады видятся принимающими, `empty_all = 0` — getting-ветки
 * `building/granary.c` неактивны до переноса `building/storage.c`.
 *
 * @param storageId Идентификатор ячейки хранилища
 * @return Хранилище (пока всегда значения по умолчанию)
 */
fun buildingStorageGet(storageId: Int): BuildingStorage = BuildingStorage()