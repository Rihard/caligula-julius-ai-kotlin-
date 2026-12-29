# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/map.c` (87 строк) + `city/map.h` (37 строк):**
- `map.h:4` — `#include "map/point.h"` (тип `map_tile`);
- `map.h:6–13` — 6 объявлений геттеров/сеттеров точек и флагов;
- `map.h:15–25` — объявления `city_map_set_entry_flag`/`city_map_set_exit_flag`
  с возвратом grid offset;
- `map.h:27–35` — объявления функций дорожных сетей; KDoc заголовка фиксирует
  C-quirk: «index 0-9, or 11 if it's not one of the 10 largest»;
- `map.c:1–4` — `#include`: `city/map.h` (собственный заголовок),
  `city/data_private.h`, `map/grid.h`;
- `map.c:6–24` — 4 геттера (возврат `&city_data.map.entry_point` /
  `exit_point` / `entry_flag` / `exit_flag` — `const map_tile *`);
- `map.c:26–33` — static-хелпер `set_tile(map_tile *tile, int x, int y)`:
  `grid_offset = map_grid_offset(x, y)`, запись `x`/`y`/`grid_offset` в тайл,
  возврат `grid_offset`;
- `map.c:35–53` — 4 сеттера (вызовы `set_tile` на полях `city_data.map`);
- `map.c:55–63` — `city_map_road_network_index`: поиск `network_id` в
  `largest_road_networks[10]`, возврат `11` при отсутствии;
- `map.c:65–71` — `city_map_clear_largest_road_networks`: сброс `id`/`size`
  всех 10 записей в 0;
- `map.c:73–87` — `city_map_add_to_largest_road_networks`: вставка со
  сдвигом — первый слот `n` с `size > networks[n].size`, сдвиг записей
  `m = 9..n+1` вниз, запись в `n`, `break`; если `size` не больше всех —
  вставки нет.

**Зависимости — что уже есть (проверено поиском по `src/main/kotlin`):**
- глобал `cityData` — `city/DataPrivate.kt:1777`; подструктура `map`
  (`CityDataMap`, `DataPrivate.kt:1408–1438`, поле `map` — `1758`): 4 поля
  `MapTile` (`entryPoint`, `exitPoint`, `entryFlag`, `exitFlag`) +
  `largestRoadNetworks: Array<RoadNetwork>` (10 ячеек, вложенный `data class
  RoadNetwork(id, size)` — `1431–1437`) — полный порт `data_private.h:361–370`,
  change 034;
- тип `MapTile` — `map/Point.kt:20` (порт `map_tile` из `map/point.h:9–13`:
  `x`, `y`, `gridOffset`, все `var: Int = 0`);
- `mapGridOffset(x, y)` — `map/Grid.kt:111` (top-level, **существующая
  заглушка**, возврат 0 — «весь мир нулевых смещений» до переноса
  `map/grid.c`).

**Зависимостей, которых нет:** ни одной — все три зависимости существуют.
Новые заглушки не пишутся; раздел задач «Зависимости и заглушки» — только
read-only проверка (прецедент: change 044, раздел 2, но без тасок-заглушек).

**Существующее состояние `city/Map.kt`:** файл — заглушка (KDoc файла:
«Карта города (вход/выход, флаги, крупнейшие дорожные сети) — часть
`city/map.c` (+ `city/map.h`)»): `cityMapEntryPoint` (возврат
`MapTile(0, 0, 0)`) и `cityMapExitPoint` (возврат `MapTile(0, 0, 0)`)
помечены **заглушкой**. Остальные 9 публичных функций и 1 static-хелпер
отсутствуют. Маркер `original/src/city/map.done` отсутствует.

**Потребители:** Kotlin-потребитель существующих заглушек —
`building/Maintenance.kt:387` (`cityMapEntryPoint` в
`buildingMaintenanceCheckRomeAccess`-расчёте расстояний) и `:470`
(`cityMapExitPoint` в проверке выхода); имена функций сохраняются, правок не
требуют. C-потребители (не портированы) — 10 файлов: `empire/city.c:281`,
`window/building_info.c:195,197`, `figuretype/soldier.c:369`,
`figuretype/migrant.c:17,201,255`, `figuretype/trader.c:319`,
`map/tiles.c:1186,1200,1215,1216`, `building/maintenance.c:225,308`,
`map/road_network.c:78,86`, `game/file.c:165,166`, `map/road_access.c:20,154,190`.

## Goals / Non-Goals

**Goals:**
- Точный перенос `city/map.c` + `city/map.h` в один файл `city/Map.kt`:
  4 геттера, `setTile`, 4 сеттера, 3 функции дорожных сетей — в C-порядке;
- ссылочная семантика C-указателей: геттеры возвращают те же объекты
  `MapTile` из `cityData.map`;
- дословное сохранение C-логики (sentinel `11` в `cityMapRoadNetworkIndex`,
  вставка со сдвигом и «не вставил, если не больше всех» в
  `cityMapAddToLargestRoadNetworks`) с пометками в KDoc;
- `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реализация C-потребителей (10 файлов `empire/`, `window/`, `figuretype/`,
  `map/`, `game/`) — не портированы;
- Перенос `map/grid.c` — `mapGridOffset` остаётся существующей заглушкой;
- Правки `building/Maintenance.kt` — имена функций сохраняются;
- Новые заглушки зависимостей — все зависимости уже есть.

## Decisions

### D1: `Map.kt` — переписываемый файл, имена функций сохраняются

`city/Map.kt` существует и помечен заглушкой (правило задачи 2:
«перепиши»). Файл переписывается по скиллу `convert-c-to-kotlin`: KDoc
файла-заголовка → функции в C-порядке. Существующие `cityMapEntryPoint` и
`cityMapExitPoint` заменяются реальными реализациями под теми же именах — их
вызывает `building/Maintenance.kt:387,470`, поэтому переименование
потребовало бы правок чужого файла. Альтернатива — удалить файл и создать
заново: отклонена — лишний diff без выгоды.

### D2: Порядок объявлений — точный C-порядок `map.c`

KDoc файла-заголовка → 4 геттера `map.c:6–24` → static-хелпер `setTile`
(`map.c:26–33`) → 4 сеттера `map.c:35–53` → 3 функции дорожных сетей
`map.c:55–87` (правило «повторяй порядок C-файла»; static-хелпер на своём
месте в C-порядке — прецедент D2 change 042/044). Тип `MapTile` не
дублируется — живёт в `map/Point.kt` (порт `map/point.h`, импортируется).
KDoc файла переписывается — из него уходят пометки «заглушка» и «дополняется
при переносе».

### D3: Геттеры возвращают ссылку (семантика C-указателя)

4 геттера (`map.c:6–24`) возвращают `const map_tile *` — указатель на поле
глобала `city_data.map`. Kotlin-порт: `cityMapEntryPoint(): MapTile`
возвращает `cityData.map.entryPoint` — тот же `var`-объект `data class`
(type-mapping.md: «`struct*` на элемент глобального массива — тот же
`var`-объект `data class`»; поле глобального `data class` — тот же принцип).
Мутации результата видны через `cityData.map`. Тот же паттерн — параметр
`setTile(tile: MapTile, ...)`: C-указатель на поле → ссылка на объект.
Альтернатива — копия `MapTile(...)`: отклонена — нарушает семантику
C-указателя (C-потребители читают `->grid_offset` через указатель,
`window/building_info.c:195–197`).

### D4: C-quirk'и дорожных сетей — дословно с пометками в KDoc

1. `city_map_road_network_index` (`map.c:55–63`) — возврат `11` при
   отсутствии сети в топ-10 (не `10`): sentinel задокументирован в KDoc
   заголовка `map.h:27–31` («index 0-9, or 11 if it's not one of the 10
   largest»); переносится дословно, quirk — в KDoc;
2. `city_map_add_to_largest_road_networks` (`map.c:73–87`) — вставка со
   сдвигом: первый слот `n` с `size > networks[n].size`, сдвиг `m = 9..n+1`
   (копирование `id`/`size` сверху вниз), запись в `n`, `break`; если `size`
   не больше всех записей — вставки нет (сеть не попадает в топ-10);
   переносится дословно (вложенный цикл `for (m = 9; m > n; m--)`),
   поведение «не вставил» — в KDoc;
3. `city_map_clear_largest_road_networks` (`map.c:65–71`) — сброс `id`/`size`
   всех 10 записей в 0 (цикл `i = 0..9`).

### D5: `mapGridOffset` — существующая заглушка, не новая

`mapGridOffset` (`map/Grid.kt:111`) возвращает 0 — существующее состояние
проекта (заглушка до переноса `map/grid.c`), не зависимость, которую нужно
дописывать в этом change. Последствие для модуля: сеттеры записывают
`gridOffset = 0` (значение нетронутой сетки), `x`/`y` — настоящие;
`cityMapSetEntryFlag`/`cityMapSetExitFlag` возвращают 0. Зафиксировано в
KDoc файла-заголовка и KDoc сеттеров; правило stubs-and-markers.md
«заглушка, а не остановка» — новая заглушка не создаётся, существующая не
трогается.

### D6: Заглушки зависимостей не нужны

Все зависимости модуля существуют (см. Context): `cityData.map`
(`CityDataMap` с 4 полями `MapTile` и `largestRoadNetworks`), `MapTile`,
`mapGridOffset`. Раздел «Зависимости и заглушки» в задачах — одна read-only
таска проверки (фиксация имён и строк владельцев), без тасок-заглушек.
Альтернатива — пропустить раздел: отклонена — правило задачи 1 из
`.agents/tasks/city_map.md` требует явно разделить задачи на категории
(проверки / зависимости / конвертация / финал).

## Risks / Trade-offs

- [Переписывание `Map.kt` (D1)] → риск потерять имена двух существующих
  функций (потребитель `Maintenance.kt`); снимается сохранением имён и
  проверкой компиляции.
- [Копия вместо ссылки в геттерах (D3)] → риск «вернуть `MapTile(x, y,
  offset)`» и потерять мутации через `cityData.map`; снимается построчной
  сверкой с `map.c:6–24`.
- [Sentinel `11` (D4.1)] → риск «починить» до `10`; переносится дословно,
  quirk — в KDoc.
- [Вставка со сдвигом (D4.2)] → риск перепутать направление сдвига
  (`m = 9..n+1`, копирование `m-1` → `m`); снимается построчной сверкой с
  `map.c:78–81`.
- [Заглушка `mapGridOffset` → 0 (D5)] → риск «починить» реальным смещением;
  последствие принято: `gridOffset = 0` до переноса `map/grid.c` —
  зафиксировано в KDoc модуля.
- [Откат] → тривиален: `git checkout` `city/Map.kt` + удаление маркера
  `original/src/city/map.done`.

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/map.done`
   отсутствует; состояние `city/Map.kt` зафиксировано (заглушка — стратегия
   «переписать», D1).
2. Проверка зависимостей (read-only): `cityData.map` (`CityDataMap`,
   `RoadNetwork`) — `DataPrivate.kt`; `MapTile` — `map/Point.kt`;
   `mapGridOffset` — `map/Grid.kt` (существующая заглушка). Ожидаемо: всё
   присутствует, новых заглушек нет (D6).
3. `city/Map.kt`: полный перенос `map.c` + `map.h` (D1–D5).
4. `mvn compile` до зелёной сборки.
5. Маркер `original/src/city/map.done`.
6. После выполнения — архивация change (`openspec archive`).

Откат: `git checkout` `city/Map.kt` + удаление маркера.

## Open Questions

Нет.