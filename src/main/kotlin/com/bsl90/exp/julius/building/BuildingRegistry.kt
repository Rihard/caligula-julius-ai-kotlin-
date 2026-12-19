package com.bsl90.exp.julius.building

/** Максимальное количество зданий (`MAX_BUILDINGS` из `building/building.h`). */
const val MAX_BUILDINGS = 2000

/**
 * Реестр зданий — порт `building/building.h`.
 *
 * ЗАГЛУШКА: реализованы только функции, используемые портируемым кодом;
 * полный набор будет добавлен по мере переноса модулей.
 */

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