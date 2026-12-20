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