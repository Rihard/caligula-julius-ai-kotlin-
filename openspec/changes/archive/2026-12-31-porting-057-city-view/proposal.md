# Proposal: porting-057-city-view

## Why

Модуль `city/view.c` (+ `city/view.h`) — вид города: камера (позиция тайла +
пиксельный оффсет), ориентация (4 поворота с таблицей `view → grid_offset`),
viewport с учётом сайдбара, выбор тайла по пикселям, переходы камеры
(`go_to_grid_offset`, повороты с сохранением центра) и обходы тайлов
(`foreach_map_tile`, `foreach_valid_map_tile`, `foreach_tile_in_range`,
`foreach_minimap_tile`) — фундамент для виджетов карты, миникарты и ввода.

Kotlin-состояние: `city/View.kt` **существует, но является заглушкой** — обе
функции (`cityViewOrientation`, `cityViewGoToGridOffset`) помечены **заглушка**
в KDoc (правило задачи 2 из `.agents/tasks/city_view.md`: переписать).
Kotlin-потребители: `building/ConstructionBuilding.kt:235,614` и
`building/Construction.kt:1042` (`cityViewOrientation`),
`building/Maintenance.kt:500` (`cityViewGoToGridOffset`). C-потребителей
(`city_view_*`) — 55 файлов, почти все не перенесены.

Зависимости модуля (проверены по коду):

- **существуют**: `GRID_SIZE` — `map/Grid.kt:22`; `mapGridDelta` —
  `map/Grid.kt:159`; `DirectionType` (значения `DIR_0_TOP`…`DIR_8_NONE`) —
  `core/Direction.kt:9–34`; `Buffer.writeI32`/`readI32` — `core/Buffer.kt:29,40`
  (сами — заглушки до переноса `core/buffer.c`);
- **отсутствуют** (5 сущностей в 4 файлах-владельцах):
  - `mapGridWidth` (C `map/grid.c:98–101`), `mapGridHeight` (`:103–106`) —
    в `map/Grid.kt` есть 9 других функций, этих двух нет (нужен `map_data`,
    не перенесён) → 2 заглушки в существующий файл;
  - `mapGridAddDelta` (C `map/grid.c:72–81`) — чистой арифметике
    (`GRID_SIZE` + `mapGridDelta`) ничего не требует → полный перенос в
    `map/Grid.kt` (прецедент — `mapGridDelta`/`mapGridDirectionDelta` в том
    же файле);
  - `mapImageAt` (C `map/image.c`) — в `map/MapImage.kt` есть только
    `mapImageSet` → 1 заглушка в существующий файл;
  - `widgetMinimapInvalidate` (C `widget/minimap.c:60–63`) — `widget/Minimap.kt`
    нет (каталога `widget/` нет вовсе) → новый файл-владелец, 1 заглушка;
  - `TOP_MENU_HEIGHT` (C `graphics/menu.h:6`, `#define` = 24) —
    `graphics/Menu.kt` нет (в `graphics/` только `Window.kt`) → новый
    файл-владелец, константа (не заглушка — значение известно).

## What Changes

- **Переписать `city/View.kt`** (существующий файл-заглушка): KDoc
  файла-заголовка + константы (`VIEW_X_MAX`, `VIEW_Y_MAX`, `TILE_*_PIXELS`) +
  типы (`ViewTile`, `PixelOffset`, result-классы выходных параметров) +
  `private object` для C-`static` состояния + таблица
  `view_to_grid_offset_lookup` + 34 публичных top-level `fun` и 10
  `private fun`-хелперов в C-порядке `view.c:42–738`. Обе существующие
  функции-заглушки заменяются реальными реализациями под теми же именами
  (их вызывают 4 Kotlin-потребителя).
- **Добавить в `map/Grid.kt`**: 2 заглушки (`mapGridWidth`, `mapGridHeight` —
  возврат 0) + полный перенос `mapGridAddDelta` (правило задачи 4).
- **Добавить в `map/MapImage.kt`**: заглушку `mapImageAt` (возврат 0).
- **Создать 2 файла-владельца зависимостей**: `widget/Minimap.kt` (1 заглушка
  `widgetMinimapInvalidate`), `graphics/Menu.kt` (константа
  `TOP_MENU_HEIGHT = 24`).
- **Маркер `original/src/city/view.done`** — пустой файл после зелёной
  компиляции.

## Capabilities

### New Capabilities

- `porting-057-city-view`: перенос модуля `city/view.c` + `city/view.h` в
  `city/View.kt` (камера, ориентация, viewport, обходы тайлов) и 5 зависимостей
  в 3 существующих + 2 новых файлах-владельцах.

### Modified Capabilities

Нет — capability новый (прецедент — changes 031–056, по одному capability на
порт).

## Impact

- Affected specs: `porting-057-city-view` (новый capability).
- Affected code:
  - `src/main/kotlin/com/bsl90/exp/julius/city/View.kt` — переписан (2
    заглушки → полный порт: 44 функции, типы, состояние);
  - `src/main/kotlin/com/bsl90/exp/julius/map/Grid.kt` — +2 заглушки + 1
    функция (`mapGridAddDelta`);
  - `src/main/kotlin/com/bsl90/exp/julius/map/MapImage.kt` — +1 заглушка;
  - `src/main/kotlin/com/bsl90/exp/julius/widget/Minimap.kt` — новый файл,
    1 заглушка;
  - `src/main/kotlin/com/bsl90/exp/julius/graphics/Menu.kt` — новый файл,
    константа `TOP_MENU_HEIGHT`;
  - `original/src/city/view.done` — новый маркер.
- Kotlin-потребители (`cityViewOrientation`, `cityViewGoToGridOffset`):
  `building/ConstructionBuilding.kt`, `building/Construction.kt`,
  `building/Maintenance.kt` — сигнатуры сохраняются, правок не требуют.
- C-потребители (`city_view_*`): `widget/*` (8 файлов), `window/*` (11),
  `graphics/screen.c`, `graphics/screenshot.c`, `input/scroll.c`, `game/*`
  (6), `map/*` (8), `figuretype/*` (3), `city/warning.c`,
  `building/construction*.c`, `building/maintenance.c` — не перенесены.