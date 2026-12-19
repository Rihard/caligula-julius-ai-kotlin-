package com.bsl90.exp.julius.building

/**
 * Данные дока здания — порт вложенной структуры `building.data.dock`
 * из `building/building.h`.
 *
 * ЗАГЛУШКА: оставлено только поле `numShips`, используемое
 * `buildingAnimationOffset`; остальные поля C-структуры (`queuedDockerId`,
 * `orientation`, `dockerIds`, `tradeShipId`) будут добавлены при переносе
 * модуля dock.
 */
data class DockData(
    /** unsigned char num_ships — число кораблей на доке. */
    val numShips: Int = 0,
)