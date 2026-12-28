package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.core.Buffer
import com.bsl90.exp.julius.game.RESOURCE_MIN

/**
 * Хранилище здания — порт `building/storage.c` (+ `building/storage.h`).
 *
 * Реестр ячеек хранилищ зданий: static-таблица [StorageData] из
 * `MAX_STORAGES = 200` ячеек (C `struct data_storage`: `in_use`,
 * `building_id`, `building_storage`), жизненный цикл ячейки
 * (создание/восстановление/удаление), чтение и мутация состояния
 * хранилища, сброс привязок к зданиям и побайтовая сериализация таблицы.
 *
 * Один C-модуль — один Kotlin-файл: всё содержимое `.c` и `.h` живёт здесь.
 *
 * **Заглушка зависимости:** методы [Buffer] (`writeI32`/`readI32`/`writeU8`/
 * `readU8`/`skip`) — no-op/0 до переноса `core/buffer.c`; поэтому
 * [buildingStorageSaveState]/[buildingStorageLoadState] пишут и читают
 * правильную раскладку вызовов, но побайтовая совместимость сейва
 * недостижима, пока буфер не реализован (см. `type-mapping.md`).
 */

/**
 * Состояние хранилища «принимает ресурсы» (`BUILDING_STORAGE_STATE_ACCEPTING`
 * из `building/storage.h:16`) — значение по умолчанию (нулевое состояние
 * static-массива [StorageData]).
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
 * Максимальное число ячеек хранилищ (`MAX_STORAGES` из `building/storage.c:7`).
 *
 * Индекс 0 — sentinel: все C-циклы по таблице (кроме save/load) идут с 1.
 */
const val MAX_STORAGES = 200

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
 * Ячейка реестра хранилищ — порт `struct data_storage`
 * (`building/storage.c:9–13`).
 *
 * @property inUse Ячейка занята (C `int in_use`; 0/1, сериализуется как u8)
 * @property buildingId Id привязанного здания (C `int building_id`;
 *     0 — не привязано)
 * @property storage Состояние хранилища (C `building_storage storage`)
 */
private data class DataStorage(
    var inUse: Int = 0,
    var buildingId: Int = 0,
    var storage: BuildingStorage = BuildingStorage(),
)

/**
 * Static-состояние модуля — порт `static struct { struct data_storage
 * storages[MAX_STORAGES]; } data` (`building/storage.c:15–17`).
 *
 * Приватный holder (C-`static`): доступ только через функции модуля.
 */
private object StorageData {
    /** Ячейки реестра хранилищ (C `data.storages`). */
    val storages: Array<DataStorage> = Array(MAX_STORAGES) { DataStorage() }
}

/**
 * Очищает все ячейки хранилищ (`building_storage_clear_all`,
 * `building/storage.c:19–22`).
 *
 * Точный перенос: C `memset(data.storages, 0, MAX_STORAGES * sizeof(...))` —
 * вся таблица возвращается в нулевое состояние: `inUse = 0`, `buildingId = 0`,
 * `storage` — значения по умолчанию. Вызывается из `game/file.c` и
 * `game/file_editor.c` (не портированы).
 */
fun buildingStorageClearAll() {
    for (i in 0 until MAX_STORAGES) {
        StorageData.storages[i].inUse = 0
        StorageData.storages[i].buildingId = 0
        StorageData.storages[i].storage = BuildingStorage()
    }
}

/**
 * Сбрасывает привязки building_id у всех ячеек и перепривязывает здания
 * (`building_storage_reset_building_ids`, `building/storage.c:24–46`).
 *
 * Точный перенос: сначала обнуляет `buildingId` у ячеек 1..199 (слот 0 —
 * sentinel, не трогается); затем проходит по зданиям 1..`MAX_BUILDINGS − 1`:
 * пропускает здания в состоянии `UNUSED`; для зданий типа `GRANARY` или
 * `WAREHOUSE` с `storageId != 0` — если ячейка уже привязана
 * (`buildingId != 0`), привязка повреждена (C-комментарий «corrupt, create
 * new») и зданию назначается новая ячейка ([buildingStorageCreate]); иначе
 * ячейка привязывается к зданию (`buildingId = i`). Вызывается из
 * `game/file.c:356` и `game/undo.c:214` (не портированы).
 */
fun buildingStorageResetBuildingIds() {
    for (i in 1 until MAX_STORAGES) {
        StorageData.storages[i].buildingId = 0
    }

    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state == BuildingState.UNUSED.value) {
            continue
        }
        if (b.type == BuildingType.GRANARY || b.type == BuildingType.WAREHOUSE) {
            if (b.storageId != 0) {
                if (StorageData.storages[b.storageId].buildingId != 0) {
                    // storage is already connected to a building: corrupt, create new
                    b.storageId = buildingStorageCreate()
                } else {
                    StorageData.storages[b.storageId].buildingId = i
                }
            }
        }
    }
}

/**
 * Создаёт ячейку хранилища (`building_storage_create`,
 * `building/storage.c:48–58`).
 *
 * Точный перенос: находит первый свободный слот 1..199 (`inUse = 0`),
 * очищает его (нулевое состояние), помечает `inUse = 1` и возвращает индекс;
 * если свободных слотов нет — возвращает 0. Вызывается из
 * [com.bsl90.exp.julius.building.addWarehouse] и
 * [com.bsl90.exp.julius.building.addToMap] в ветке `BUILDING_GRANARY`
 * (`ConstructionBuilding.kt`).
 *
 * @return Id ячейки хранилища, 0 при создании (таблица полна)
 */
fun buildingStorageCreate(): Int {
    for (i in 1 until MAX_STORAGES) {
        if (StorageData.storages[i].inUse == 0) {
            StorageData.storages[i] = DataStorage()
            StorageData.storages[i].inUse = 1
            return i
        }
    }
    return 0
}

/**
 * Восстанавливает ячейку хранилища после undo-разрушения
 * (`building_storage_restore`, `building/storage.c:60–67`).
 *
 * Точный перенос: если ячейка уже занята (`inUse = 1`) — возвращает 0;
 * иначе помечает `inUse = 1` и возвращает `storageId`. Вызывается из
 * `game/undo.c:213` (не портирован).
 *
 * @param storageId Id ячейки хранилища
 * @return Id ячейки, 0 если ячейка уже занята
 */
fun buildingStorageRestore(storageId: Int): Int {
    if (StorageData.storages[storageId].inUse != 0) {
        return 0
    }
    StorageData.storages[storageId].inUse = 1
    return storageId
}

/**
 * Удаляет ячейку хранилища (`building_storage_delete`,
 * `building/storage.c:69–72`).
 *
 * Точный перенос: помечает ячейку освобождённой (`inUse = 0`). Остальные
 * поля (`buildingId`, `storage`) не обнуляются — C-`memset` выполняется при
 * следующем [buildingStorageCreate]. Вызывается из [buildingDelete]
 * (`Building.kt:822`) при `storageId != 0`.
 *
 * @param storageId Id ячейки хранилища
 */
fun buildingStorageDelete(storageId: Int) {
    StorageData.storages[storageId].inUse = 0
}

/**
 * Возвращает хранилище здания по идентификатору (`building_storage_get`,
 * `building/storage.c:74–77`).
 *
 * Точный перенос: C возвращает `&data.storages[storage_id].storage` —
 * указатель на элемент static-массива ячеек хранилищ; здесь возвращается
 * сам элемент таблицы (тот же объект), а не копия: мутации полей
 * возвращённого экземпляра отражаются в таблице (семантика C-указателя).
 * Проверка границ не добавляется (C не проверяет): при недопустимом
 * индексе — `IndexOutOfBoundsException` (в C — неопределённое поведение).
 * Вызывается из [com.bsl90.exp.julius.building.buildingGranaryForStoring],
 * [com.bsl90.exp.julius.building.buildingGranaryDetermineWorkerTask] и
 * других функций зернохранилищ (`Granary.kt`).
 *
 * @param storageId Id ячейки хранилища
 * @return Хранилище — элемент таблицы [StorageData]
 */
fun buildingStorageGet(storageId: Int): BuildingStorage =
    StorageData.storages[storageId].storage

/**
 * Переключает флаг «вынести всю еду» хранилища
 * (`building_storage_toggle_empty_all`, `building/storage.c:79–82`).
 *
 * Точный перенос: `empty_all = 1 − empty_all` (0 → 1, 1 → 0). Вызывается из
 * `window/building/distribution.c:489,500` (не портирован).
 *
 * @param storageId Id ячейки хранилища
 */
fun buildingStorageToggleEmptyAll(storageId: Int) {
    StorageData.storages[storageId].storage.emptyAll =
        1 - StorageData.storages[storageId].storage.emptyAll
}

/**
 * Циклически меняет состояние ресурса хранилища
 * (`building_storage_cycle_resource_state`, `building/storage.c:84–95`).
 *
 * Точный перенос: `ACCEPTING → NOT_ACCEPTING → GETTING → ACCEPTING`;
 * иное значение остаётся без изменения. Вызывается из
 * `window/building/distribution.c:481` (не портирован).
 *
 * @param storageId Id ячейки хранилища
 * @param resourceId Id ресурса (индекс в `resourceState`)
 */
fun buildingStorageCycleResourceState(storageId: Int, resourceId: Int) {
    var state = StorageData.storages[storageId].storage.resourceState[resourceId]
    if (state == BUILDING_STORAGE_STATE_ACCEPTING) {
        state = BUILDING_STORAGE_STATE_NOT_ACCEPTING
    } else if (state == BUILDING_STORAGE_STATE_NOT_ACCEPTING) {
        state = BUILDING_STORAGE_STATE_GETTING
    } else if (state == BUILDING_STORAGE_STATE_GETTING) {
        state = BUILDING_STORAGE_STATE_ACCEPTING
    }
    StorageData.storages[storageId].storage.resourceState[resourceId] = state
}

/**
 * Устанавливает всем ресурсам хранилища состояние «не принимать»
 * (`building_storage_accept_none`, `building/storage.c:97–102`).
 *
 * Точный перенос: все ресурсы диапазона `RESOURCE_MIN..RESOURCE_MAX − 1`
 * переводятся в `BUILDING_STORAGE_STATE_NOT_ACCEPTING`. Вызывается из
 * `window/building/distribution.c:491,505` (не портирован).
 *
 * @param storageId Id ячейки хранилища
 */
fun buildingStorageAcceptNone(storageId: Int) {
    for (r in RESOURCE_MIN until RESOURCE_MAX) {
        StorageData.storages[storageId].storage.resourceState[r] =
            BUILDING_STORAGE_STATE_NOT_ACCEPTING
    }
}

/**
 * Сохраняет состояние всей таблицы ячеек в буфер
 * (`building_storage_save_state`, `building/storage.c:104–118`).
 *
 * Точный перенос: для каждой из 200 ячеек (включая sentinel-слот 0) пишет
 * в буфер в фиксированном порядке: i32 = 0 (неиспользуемое целое), i32
 * `buildingId`, u8 `inUse`, u8 `emptyAll`, `RESOURCE_MAX` байтов состояний
 * ресурсов (`resourceState[0..RESOURCE_MAX − 1]`), затем 6 байтов 0
 * (неиспользуемые состояния ресурсов). Вызывается из `game/file_io.c:496`
 * (не портирован).
 *
 * **Заглушка зависимости:** методы [Buffer] — no-op до переноса
 * `core/buffer.c`; побайтовая совместимость сейва недостижима, пока буфер
 * не реализован (раскладка вызовов — настоящая).
 *
 * @param buf Буфер для записи
 */
fun buildingStorageSaveState(buf: Buffer) {
    for (i in 0 until MAX_STORAGES) {
        buf.writeI32(0) // unused integer
        buf.writeI32(StorageData.storages[i].buildingId)
        buf.writeU8(StorageData.storages[i].inUse)
        buf.writeU8(StorageData.storages[i].storage.emptyAll)
        for (r in 0 until RESOURCE_MAX) {
            buf.writeU8(StorageData.storages[i].storage.resourceState[r])
        }
        for (r in 0 until 6) {
            buf.writeU8(0) // unused resource states
        }
    }
}

/**
 * Загружает состояние всей таблицы ячеек из буфера
 * (`building_storage_load_state`, `building/storage.c:120–132`).
 *
 * Зеркальный перенос [buildingStorageSaveState]: для каждой из 200 ячеек
 * (включая sentinel-слот 0) читает в том же порядке: пропуск 4 байт
 * (неиспользуемое целое), i32 `buildingId`, u8 `inUse`, u8 `emptyAll`,
 * `RESOURCE_MAX` байтов состояний ресурсов, пропуск 6 байтов
 * (неиспользуемые состояния ресурсов). Вызывается из `game/file_io.c:415`
 * (не портирован).
 *
 * **Заглушка зависимости:** методы [Buffer] — no-op/0 до переноса
 * `core/buffer.c`; загрузка восстановит нулевое состояние, пока буфер не
 * реализован (раскладка вызовов — настоящая).
 *
 * @param buf Буфер для чтения
 */
fun buildingStorageLoadState(buf: Buffer) {
    for (i in 0 until MAX_STORAGES) {
        buf.skip(4) // unused integer
        StorageData.storages[i].buildingId = buf.readI32()
        StorageData.storages[i].inUse = buf.readU8()
        StorageData.storages[i].storage.emptyAll = buf.readU8()
        for (r in 0 until RESOURCE_MAX) {
            StorageData.storages[i].storage.resourceState[r] = buf.readU8()
        }
        buf.skip(6) // unused resource states
    }
}