# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/map.c` (+ `city/map.h`) — карта города: 4 геттера тайлов
входа/выхода и флагов (`city_data.map.entry_point` / `exit_point` /
`entry_flag` / `exit_flag`, возвращают указатели на тайлы глобала)
(`map.c:6–24`), static-хелпер `set_tile` (запись `x`/`y`/`grid_offset` в тайл
через `map_grid_offset`, возврат смещения) (`map.c:26–33`), 4 сеттера тех же
тайлов (`map.c:35–53`), функция индекса дорожной сети в топ-10
`city_map_road_network_index` (возврат `11` — не `10` — если сеть не входит в
10 крупнейших, C-quirk, задокументирован в `map.h:27–31`) (`map.c:55–63`),
очистка `city_map_clear_largest_road_networks` (`map.c:65–71`) и вставка сети
в топ-10 со сдвигом вниз `city_map_add_to_largest_road_networks`
(`map.c:73–87`). 87 строк C-кода.

Kotlin-файл `city/Map.kt` **существует, но является заглушкой** (KDoc файла:
«Карта города (вход/выход, флаги, крупнейшие дорожные сети) — часть
`city/map.c` (+ `city/map.h`)»): перенесены только `cityMapEntryPoint` и
`cityMapExitPoint` — обе **заглушки** (возврат `MapTile(0, 0, 0)`); остальные
9 публичных функций и 1 static-хелпер отсутствуют. Маркера
`original/src/city/map.done` нет. По правилу задачи 2 (KDoc — заглушка) файл
**переписывается** реальной реализацией.

## What Changes

- `src/main/kotlin/com/bsl90/exp/julius/city/Map.kt` — **переписываемый
  файл** (сейчас заглушка): полный перенос `city/map.c` + `city/map.h`
  по скиллу `convert-c-to-kotlin`:
  - 4 геттера (`cityMapEntryPoint`, `cityMapExitPoint`, `cityMapEntryFlag`,
    `cityMapExitFlag`) возвращают те же объекты `MapTile` из `cityData.map`
    (семантика C-указателя — мутации видны через глобал);
  - `setTile` — `private fun` static-хелпер (запись в тайл на месте +
    `mapGridOffset`);
  - 4 сеттера (`cityMapSetEntryPoint`, `cityMapSetExitPoint` — `Unit`;
    `cityMapSetEntryFlag`, `cityMapSetExitFlag` — возврат grid offset);
  - 3 функции дорожных сетей (`cityMapRoadNetworkIndex` с C-quirk возврата
    `11`, `cityMapClearLargestRoadNetworks`,
    `cityMapAddToLargestRoadNetworks` — вставка со сдвигом);
  - KDoc на русском у каждой функции (C-имя, `@param`/`@return`, C-quirk'и —
    в частности возврат `11` и «не вставил, если не больше всех»).
- Заглушки зависимостей — **не нужны**: все зависимости уже существуют
  (глобал `cityData` с подструктурой `map`, тип `MapTile`, `mapGridOffset` —
  существующая заглушка). Раздел «Зависимости и заглушки» — только
  read-only проверка.
- Маркер `original/src/city/map.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-045-city-map`: модуль карты города — тайлы входа/выхода и их
  флаги (геттеры с ссылочной семантикой C-указателя, сеттеры через
  `map_grid_offset`), индекс дорожной сети в 10 крупнейших (sentinel `11`),
  очистка и вставка крупнейшей дорожной сети со сдвигом.

### Modified Capabilities

Нет — зависимости модуля (`cityData.map`, `MapTile`, `mapGridOffset`) уже
существуют и не меняются; правок существующих спек не требует (прецедент
change 044: зависимости описаны внутри спеки модуля).

## Impact

- **Переписываемый код:** `city/Map.kt` (заглушка → полный перенос).
- **Заглушки зависимостей:** нет — все зависимости существуют:
  `cityData.map` (`CityDataMap` с `entryPoint`/`exitPoint`/`entryFlag`/
  `exitFlag`/`largestRoadNetworks: Array<RoadNetwork>` —
  `city/DataPrivate.kt:1408–1438`, поле `map` — `1758`, глобал `cityData` —
  `1777`); `MapTile` (`map/Point.kt:20`); `mapGridOffset`
  (`map/Grid.kt:111` — существующая заглушка, возврат 0).
- **Последствие существующей заглушки `mapGridOffset`:** сеттеры записывают
  `gridOffset = 0` (значение нетронутой сетки) до переноса `map/grid.c`;
  геттеры при этом отдают настоящие `x`/`y`. Зафиксировано в KDoc модуля.
- **Kotlin-потребители существующих заглушек (не требуют правок):**
  `building/Maintenance.kt:387,470` (`cityMapEntryPoint`/`cityMapExitPoint`
  в расчёте расстояний от входа и проверке выхода) — имена функций
  сохраняются. Семантика меняется с «всегда (0, 0)» на реальную: координаты
  входа/выхода видны после `cityMapSetEntryPoint`/`cityMapSetExitPoint`
  (вызовут их потребители `game/file.c` — не портированы).
- **Оригинальные исходники:** только маркер `original/src/city/map.done`.
- **C-потребители (не портированы):** `empire/city.c`,
  `window/building_info.c`, `figuretype/soldier.c`, `figuretype/migrant.c`,
  `figuretype/trader.c`, `map/tiles.c`, `building/maintenance.c`,
  `map/road_network.c`, `game/file.c`, `map/road_access.c` — имена функций
  сохраняются, правок не требуют.