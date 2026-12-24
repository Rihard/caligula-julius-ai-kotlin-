package com.bsl90.exp.julius.building

/**
 * Хранилище здания — порт `building/storage.c` (+ `building/storage.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции очистки ячейки
 * хранилища, используемые [buildingClearRelatedData].
 */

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