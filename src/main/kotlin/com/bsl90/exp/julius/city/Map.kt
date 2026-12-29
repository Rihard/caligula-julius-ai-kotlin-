package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.map.MapTile
import com.bsl90.exp.julius.map.mapGridOffset

/**
 * Карта города (вход/выход, флаги, крупнейшие дорожные сети) — полный порт
 * `city/map.c` (+ `city/map.h`).
 *
 * Один C-модуль — один Kotlin-файл. Порядок объявлений повторяет C-файл:
 * 4 геттера (`map.c:6–24`) → static-хелпер `setTile` (`map.c:26–33`) →
 * 4 сеттера (`map.c:35–53`) → 3 функции дорожных сетей (`map.c:55–87`).
 *
 * C-геттеры возвращают `const map_tile *` — указатели на поля глобала
 * `city_data.map`; Kotlin-порт возвращает те же объекты [MapTile]
 * (семантика ссылки): мутации результата видны через `cityData.map`.
 *
 * Зависимость [mapGridOffset] (`map/Grid.kt`) — существующая **заглушка**
 * (возврат 0 до переноса `map/grid.c`): сеттеры записывают `gridOffset = 0`
 * (значение нетронутой сетки), `x`/`y` — настоящие;
 * [cityMapSetEntryFlag]/[cityMapSetExitFlag] возвращают 0.
 */

/**
 * Возвращает точку входа в город (`city_map_entry_point`).
 *
 * Точный перенос: `city/map.c:6–9` возвращает `&city_data.map.entry_point` —
 * `const map_tile *`, указатель на поле глобала (`city/map.h:6`; вызывается
 * из [com.bsl90.exp.julius.building.buildingMaintenanceCheckRomeAccess]).
 * Порт возвращает тот же объект (семантика C-указателя): мутации результата
 * видны через `cityData.map`.
 *
 * @return Тайл входа в город (тот же объект, что `cityData.map.entryPoint`)
 */
fun cityMapEntryPoint(): MapTile = cityData.map.entryPoint

/**
 * Возвращает точку выхода из города (`city_map_exit_point`).
 *
 * Точный перенос: `city/map.c:11–14` возвращает `&city_data.map.exit_point` —
 * `const map_tile *`, указатель на поле глобала (`city/map.h:7`; вызывается
 * из [com.bsl90.exp.julius.building.buildingMaintenanceCheckRomeAccess]).
 * Порт возвращает тот же объект (семантика C-указателя): мутации результата
 * видны через `cityData.map`.
 *
 * @return Тайл выхода из города (тот же объект, что `cityData.map.exitPoint`)
 */
fun cityMapExitPoint(): MapTile = cityData.map.exitPoint

/**
 * Возвращает флаг входа в город (`city_map_entry_flag`).
 *
 * Точный перенос: `city/map.c:16–19` возвращает `&city_data.map.entry_flag` —
 * `const map_tile *`, указатель на поле глобала (`city/map.h:9`). Порт
 * возвращает тот же объект (семантика C-указателя): мутации результата видны
 * через `cityData.map`.
 *
 * @return Тайл флага входа (тот же объект, что `cityData.map.entryFlag`)
 */
fun cityMapEntryFlag(): MapTile = cityData.map.entryFlag

/**
 * Возвращает флаг выхода из города (`city_map_exit_flag`).
 *
 * Точный перенос: `city/map.c:21–24` возвращает `&city_data.map.exit_flag` —
 * `const map_tile *`, указатель на поле глобала (`city/map.h:10`). Порт
 * возвращает тот же объект (семантика C-указателя): мутации результата видны
 * через `cityData.map`.
 *
 * @return Тайл флага выхода (тот же объект, что `cityData.map.exitFlag`)
 */
fun cityMapExitFlag(): MapTile = cityData.map.exitFlag

/**
 * Записывает координаты в тайл (`set_tile`) — static-хелпер.
 *
 * Точный перенос: `city/map.c:26–33` — вычисляет `map_grid_offset(x, y)`,
 * записывает `x`, `y` и `grid_offset` в тайл (C-указатель → ссылка, запись
 * на месте) и возвращает grid offset.
 *
 * @param tile Тайл для записи (поле `cityData.map`)
 * @param x Координата X
 * @param y Координата Y
 * @return Grid offset клетки (сейчас 0 — **заглушка** [mapGridOffset] до
 *   переноса `map/grid.c`)
 */
private fun setTile(tile: MapTile, x: Int, y: Int): Int {
    val gridOffset = mapGridOffset(x, y)
    tile.x = x
    tile.y = y
    tile.gridOffset = gridOffset
    return gridOffset
}

/**
 * Устанавлиает точку входа в город (`city_map_set_entry_point`).
 *
 * Точный перенос: `city/map.c:35–38` — вызов [setTile] на поле
 * `cityData.map.entryPoint` (`city/map.h:12`). Вызывается из `game/file.c`
 * (не портирован).
 *
 * @param x Координата X
 * @param y Координата Y
 */
fun cityMapSetEntryPoint(x: Int, y: Int) {
    setTile(cityData.map.entryPoint, x, y)
}

/**
 * Устанавлиает точку выхода из города (`city_map_set_exit_point`).
 *
 * Точный перенос: `city/map.c:40–43` — вызов [setTile] на поле
 * `cityData.map.exitPoint` (`city/map.h:13`). Вызывается из `game/file.c`
 * (не портирован).
 *
 * @param x Координата X
 * @param y Координата Y
 */
fun cityMapSetExitPoint(x: Int, y: Int) {
    setTile(cityData.map.exitPoint, x, y)
}

/**
 * Устанавлиает флаг входа в город (`city_map_set_entry_flag`).
 *
 * Точный перенос: `city/map.c:45–48` — вызов [setTile] на поле
 * `cityData.map.entryFlag`, возврат grid offset (`city/map.h:15–19`).
 *
 * @param x Координата X
 * @param y Координата Y
 * @return Grid offset тайла (сейчас 0 — **заглушка** [mapGridOffset] до
 *   переноса `map/grid.c`)
 */
fun cityMapSetEntryFlag(x: Int, y: Int): Int = setTile(cityData.map.entryFlag, x, y)

/**
 * Устанавлиает флаг выхода из города (`city_map_set_exit_flag`).
 *
 * Точный перенос: `city/map.c:50–53` — вызов [setTile] на поле
 * `cityData.map.exitFlag`, возврат grid offset (`city/map.h:21–25`).
 *
 * @param x Координата X
 * @param y Координата Y
 * @return Grid offset тайла (сейчас 0 — **заглушка** [mapGridOffset] до
 *   переноса `map/grid.c`)
 */
fun cityMapSetExitFlag(x: Int, y: Int): Int = setTile(cityData.map.exitFlag, x, y)

/**
 * Возвращает индекс дорожной сети в 10 крупнейших
 * (`city_map_road_network_index`).
 *
 * Точный перенос: `city/map.c:55–63` — поиск `networkId` среди `id` всех 10
 * записей `cityData.map.largestRoadNetworks`.
 *
 * C-quirk: при отсутствии сети в топ-10 возвращается **11**, а не 10 —
 * sentinel задокументирован в KDoc заголовка `city/map.h:27–31` («index
 * 0-9, or 11 if it's not one of the 10 largest»). Перенесён дословно.
 *
 * @param networkId Идентификатор дорожной сети
 * @return Индекс записи `0..9`; если сети нет в топ-10 — 11 (sentinel)
 */
fun cityMapRoadNetworkIndex(networkId: Int): Int {
    for (n in 0 until 10) {
        if (cityData.map.largestRoadNetworks[n].id == networkId) {
            return n
        }
    }
    return 11
}

/**
 * Очищает список 10 крупнейших дорожных сетей
 * (`city_map_clear_largest_road_networks`).
 *
 * Точный перенос: `city/map.c:65–71` — сброс `id` и `size` всех 10 записей
 * `cityData.map.largestRoadNetworks` в 0 (цикл `i = 0..9`).
 */
fun cityMapClearLargestRoadNetworks() {
    for (i in 0 until 10) {
        cityData.map.largestRoadNetworks[i].id = 0
        cityData.map.largestRoadNetworks[i].size = 0
    }
}

/**
 * Вставляет дорожную сеть в 10 крупнейших со сдвигом
 * (`city_map_add_to_largest_road_networks`).
 *
 * Точный перенос: `city/map.c:73–87` — поиск первого слота `n` (0..9) с
 * `size > largestRoadNetworks[n].size`; сдвиг записей `m = 9..n+1` вниз
 * (копирование `id`/`size` из `m-1` в `m`), запись пары `(networkId, size)`
 * в слот `n`, выход из цикла.
 *
 * Поведение «не вставил, если не больше всех»: если `size` не больше размера
 * ни одной из 10 записей, цикл проходит целиком и вставки нет — сеть не
 * попадает в топ-10, массив не изменён.
 *
 * @param networkId Идентификатор дорожной сети
 * @param size Размер дорожной сети
 */
fun cityMapAddToLargestRoadNetworks(networkId: Int, size: Int) {
    for (n in 0 until 10) {
        if (size > cityData.map.largestRoadNetworks[n].size) {
            // move everyone down
            for (m in 9 downTo n + 1) {
                cityData.map.largestRoadNetworks[m].id = cityData.map.largestRoadNetworks[m - 1].id
                cityData.map.largestRoadNetworks[m].size = cityData.map.largestRoadNetworks[m - 1].size
            }
            cityData.map.largestRoadNetworks[n].id = networkId
            cityData.map.largestRoadNetworks[n].size = size
            break
        }
    }
}