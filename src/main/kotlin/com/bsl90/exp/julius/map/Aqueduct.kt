package com.bsl90.exp.julius.map

/**
 * Акведуки — файл-заглушка модуля `map/aqueduct.c` (+ `map/aqueduct.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `map/aqueduct.c` этот файл
 * дополняется реальными функциями на месте.
 */

/**
 * Удаляет акведук в клетке (`map_aqueduct_remove`) — **заглушка**.
 *
 * Точный перенос: `map/aqueduct.c` очищает элемент акведука в клетке
 * (`aqueduct.items[grid_offset] = 0`) и корректирует соседние элементы
 * (`map/aqueduct.c:24–39`): элемент 5 → 1 (север), 6 → 2 (восток),
 * 5 → 3 (юг), 6 → 4 (запад) — соседние сегменты перестают быть «хвостами».
 *
 * Заглушка: реализация `map/aqueduct.c` ещё не перенесена. Последствие:
 * акведук не удаляется с карты при очистке земли (ветка `TERRAIN_AQUEDUCT`
 * в `clearLandConfirmed`) до переноса `map/aqueduct.c`.
 *
 * @param gridOffset Смещение клетки на сетке карты
 */
fun mapAqueductRemove(gridOffset: Int) {
    // Заглушка: map/aqueduct.c очищает элемент акведука и корректирует соседей.
}

/**
 * Устанавливает элемент акведука в клетке (`map_aqueduct_set`) — **заглушка**.
 *
 * Точный перенос: `map/aqueduct.c` выставляет флаг акведука в клетке
 * (`aqueduct.items[grid_offset] = value`) (`void map_aqueduct_set(int
 * grid_offset, int value)` из `map/aqueduct.h:8`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionPlace] при размещении
 * резервуаров).
 *
 * Заглушка: реализация `map/aqueduct.c` ещё не перенесена. Последствие:
 * флаг акведука не выставляется на клетке резервуара.
 *
 * @param gridOffset Смещение клетки на сетке карты
 * @param value Значение элемента акведука
 */
fun mapAqueductSet(gridOffset: Int, value: Int) {
    // Заглушка: map/aqueduct.c выставляет флаг акведука в клетке.
}