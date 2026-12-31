# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/view.c` (738 строк) + `city/view.h` (82 строки):**
- `view.h:7–8` — `VIEW_X_MAX 165`, `VIEW_Y_MAX 325` (C-пометка «TODO get rid
  of these»); `:10–13` — `typedef struct { int x; int y; } view_tile,
  pixel_offset` (один анонимный struct, два typedef); `:15` — `typedef void
  (map_callback)(int x, int y, int grid_offset)`; `:17–80` — 34 объявления
  публичных функций;
- `view.c:9–12` — `TILE_WIDTH_PIXELS 60`, `TILE_HEIGHT_PIXELS 30`,
  `HALF_TILE_WIDTH_PIXELS 30`, `HALF_TILE_HEIGHT_PIXELS 15`;
- `view.c:14–15` — `X_DIRECTION_FOR_ORIENTATION = {1, 1, -1, -1}`,
  `Y_DIRECTION_FOR_ORIENTATION = {1, -1, -1, 1}`;
- `view.c:17–38` — `static struct { screen_width; screen_height;
  sidebar_collapsed; orientation; camera { tile: view_tile; pixel:
  pixel_offset }; viewport { x; y; width_pixels; height_pixels; width_tiles;
  height_tiles }; selected_tile { x_pixels; y_pixels } } data`;
- `view.c:40` — `static int view_to_grid_offset_lookup[VIEW_X_MAX][VIEW_Y_MAX]`;
- `view.c:42–155` — 4 static-хелпера: `check_camera_boundaries` (клампинг
  камеры), `reset_lookup` (все -1), `calculate_lookup` (пересчёт таблицы по
  ориентации: `map_image_at < 6` → -1), `adjust_camera_position_for_pixels`
  (нормализация оффсета);
- `view.c:157–265` — `city_view_init`, ориентация, геттеры камеры
  (`get_camera`, `get_pixel_offset`, `get_camera_in_pixels`,
  `get_camera_absolute` + static `adjust_for_orientation`), сеттеры
  (`set_camera`, `set_camera_absolute`, `set_camera_from_pixel_position`,
  `scroll`);
- `view.c:267–351` — преобразование тайл ↔ вид: `grid_offset_to_xy_view`
  (линейный поиск 165×325), `get_selected_tile_pixels`,
  `pixels_to_view_tile` (ромбовая арифметика), `set_selected_view_tile`,
  `tile_to_grid_offset`, `go_to_grid_offset`;
- `view.c:353–394` — повороты: static `get_center_grid_offset`,
  `rotate_left`/`rotate_right` (±2 с переполнением, пересчёт таблицы,
  перецентрирование);
- `view.c:396–463` — viewport: static `set_viewport` (`width_pixels = width
  - 2`), `set_viewport_with_sidebar` (`screen_width - 160`),
  `set_viewport_without_sidebar` (`screen_width - 40`); публичные
  `set_viewport`, `get_viewport`, `get_viewport_size_tiles`,
  `is_sidebar_collapsed`, `start_sidebar_toggle`, `toggle_sidebar`;
- `view.c:465–496` — сериализация: `save_state`/`load_state` (ориентация +
  камера; валидация `0..6` с округлением до чётного),
  `save_scenario_state`/`load_scenario_state` (только тайл камеры);
- `view.c:498–738` — обходы: `foreach_map_tile` (все тайлы, в том числе
  -1), `foreach_valid_map_tile` (только `>= 0`),
  `foreach_valid_map_tile_row` (3 nullable-колбэка, три дословных блока),
  static `do_valid_callback` (`>= 0 && map_image_at >= 6`),
  `foreach_tile_in_range` (кольцевой алгоритм с `pixel_rotation`),
  `foreach_minimap_tile`.

**Kotlin-состояние — `city/View.kt`:** файл существует, 45 строк —
**файл-заглушка**: 2 функции, обе с **заглушка** в KDoc —
`cityViewOrientation()` (возврат 0) и `cityViewGoToGridOffset(gridOffset)`
(no-op). Kotlin-потребители: `building/ConstructionBuilding.kt:235,614` и
`building/Construction.kt:1042` (`cityViewOrientation()`),
`building/Maintenance.kt:500` (`cityViewGoToGridOffset`).

**Зависимости (проверены по коду):**
- **существуют**: `GRID_SIZE` — `map/Grid.kt:22`; `mapGridDelta` —
  `map/Grid.kt:159`; `DirectionType` (`DIR_0_TOP(0)`…`DIR_8_NONE(8)`) —
  `core/Direction.kt:9–34`; `Buffer` — `core/Buffer.kt:9` (`writeI32` `:29`,
  `readI32` `:40` — сами заглушки до переноса `core/buffer.c`);
- **отсутствуют**:
  - `mapGridWidth` (C `map/grid.c:98–101` — `return map_data.width`),
    `mapGridHeight` (`:103–106`) — в `map/Grid.kt` есть 9 функций
    (`mapGridGetArea`, `mapGridStartEndToArea`, `mapGridOffset`,
    `mapGridOffsetToX/Y`, `mapGridDelta`, `mapGridDirectionDelta`,
    `mapGridSize`, `mapGridHasRoadAccess`), этих двух нет; `map_data`
    (глобалл `map/data.h`) не перенесён — `mapGridSize` уже заглушка
    `GridSizeResult(0, 0)`;
  - `mapGridAddDelta` (C `map/grid.c:72–81`) — чистая арифметика от
    `GRID_SIZE` и `mapGridDelta`, обоих зависимостей достаточно;
  - `mapImageAt` (C `map/image.c` — `return images.items[grid_offset]`) —
    в `map/MapImage.kt` только `mapImageSet` (заглушка);
  - `widgetMinimapInvalidate` (C `widget/minimap.c:60–63` —
    `data.refresh_requested = 1`) — каталога `widget/` в Kotlin нет;
  - `TOP_MENU_HEIGHT` (C `graphics/menu.h:6` — `#define` = 24) — в
    `graphics/` только `Window.kt` (владелец `graphics/window.c`).

**C-потребители** (`city_view_*`): 55 файлов — `widget/*` (8), `window/*`
(11), `graphics/screen.c`, `graphics/screenshot.c`, `input/scroll.c`,
`game/*` (6), `map/*` (8), `figuretype/*` (3), `city/warning.c`,
`building/construction_building.c`, `building/construction.c`,
`building/maintenance.c` — не перенесены.

## Goals / Non-Goals

**Goals:**
- Переписать `city/View.kt`: константы + типы + `private object` состояния +
  таблица + 34 публичные и 10 private-функций в C-порядке;
- 2 заглушки + 1 полный перенос в `map/Grid.kt`;
- 1 заглушка в `map/MapImage.kt`;
- 2 новых файла-владельца: `widget/Minimap.kt` (заглушка),
  `graphics/Menu.kt` (константа);
- Маркер `original/src/city/view.done`.

**Non-Goals:**
- Тесты (критерий приёмки — успешная компиляция);
- Перенос C-потребителей (`widget/*`, `window/*`, `game/*` и другие) — имена
  функций сохраняются;
- Реализация `map/grid.c`, `map/image.c`, `widget/minimap.c`,
  `graphics/menu.c` целиком (только 5 сущностей зависимостей);
- Правки Kotlin-потребителей (`building/*`) — сигнатуры `cityViewOrientation`
  и `cityViewGoToGridOffset` сохраняются;
- Другие правки оригинальных исходников кроме маркера.

## Decisions

### D1: `View.kt` — переписывание существующего файла-заглушки

Файл существует, обе функции помечены **заглушка** → правило задачи 2 из
`.agents/tasks/city_view.md`: переписать. Правило 3 (проверка
реализованности) не срабатывается. Прецедент — change 046 (`Message.kt`:
6 заглушек → полный порт). Существующие `cityViewOrientation(): Int` и
`cityViewGoToGridOffset(gridOffset: Int)` заменяются реальными реализациями
под теми же именами и сигнатурами — 4 Kotlin-потребителя компилируются без
правок.

### D2: Порядок объявлений — C-порядок `view.c`

KDoc файла-заголовка → константы (`VIEW_X_MAX`, `VIEW_Y_MAX`,
`TILE_*_PIXELS`) → типы (`ViewTile`, `PixelOffset`, result-классы) →
`private object ViewModuleData` → приватные массивы направлений → функции в
порядке `view.c:42–738` (static-хелперы на точках C-определения:
`checkCameraBoundaries` первым, `doValidCallback` перед
`cityViewForeachTileInRange`). Прецедент — changes 050–056 (D2).

### D3: Состояние модуля — `private object ViewModuleData` + отдельная таблица

C-`static struct data` (`view.c:17–38`) — несколько связанных static-полей →
`private object ViewModuleData` с полями `screenWidth`, `screenHeight`,
`sidebarCollapsed`, `orientation` (`Int`, 0) и вложенными `private object`
`camera` (`tile: ViewTile`, `pixel: PixelOffset`), `viewport` (6 полей),
`selectedTile` (`xPixels`, `yPixels`) — вложенные anonymous-структуры C
становятся вложенными объектами (прецедент — `MessageData` с вложенным
holder-ом, change 046). C-`static int view_to_grid_offset_lookup[165][325]`
(`view.c:40`) — отдельное `private val viewToGridOffsetLookup = Array(VIEW_X_MAX)
{ IntArray(VIEW_Y_MAX) }` (нулевая инициализация = C-статическая память;
-1 появляется только после `resetLookup`). Массивы направлений —
`private val X_DIRECTION_FOR_ORIENTATION = intArrayOf(1, 1, -1, -1)` и
аналогично `Y_...` — C-имена сохранены (правило «имя в C-написании»).

### D4: Типы — два data class, result-классы, функциональный тип

`view_tile`/`pixel_offset` — один анонимный struct с двумя typedef
(`view.h:10–13`) → два `data class` (`ViewTile`, `PixelOffset`) с полями
`var x: Int = 0`, `var y: Int = 0` (тип-верность typedef'ам; дублирование
поля — осознанное). Выходные параметры (`int *x, *y`) → result-классы по
прецеденту `GridSizeResult`/`ViewPositionResult`/`CanPlaceOnTerrainResult`:
`CityViewGetCameraResult`, `CityViewGetPixelOffsetResult`,
`CityViewGetCameraInPixelsResult`, `CityViewGetCameraAbsoluteResult`,
`CityViewGetSelectedTilePixelsResult`, `CityViewGetViewportResult`,
`CityViewGetViewportSizeTilesResult`, `CityViewGridOffsetToXYViewResult`;
`cityViewPixelsToViewTile` (возврат `int` + выходной `view_tile *tile`) →
`CityViewPixelsToViewTileResult(hit, tile)` (прецедент —
`CanPlaceOnTerrainResult`). `map_callback` → функциональный тип
`(Int, Int, Int) -> Unit` (type-mapping: указатель на функцию); в
`cityViewForeachValidMapTileRow` три параметра nullable
(`((Int, Int, Int) -> Unit)?`) — C проверяет `if (callback1/2/3)`.

### D5: Ориентация — `Int`, не `DirectionType`

C-логика оперирует `int`: `orientation += 2`, `> 6 → DIR_0_TOP`,
`(DIR_8_NONE - orientation) % DIR_8_NONE`, индекс `orientation / 2` в
массивах направлений. Существующий Kotlin-потребитель уже вызывает
`cityViewOrientation() / 2` (`building/Construction.kt:1042`). Значения
`DIR_0_TOP = 0`, `DIR_2_RIGHT = 2`, `DIR_4_BOTTOM = 4`, `DIR_6_LEFT = 6`,
`DIR_8_NONE = 8` совпадают с `DirectionType` (`core/Direction.kt`) —
ссылки в KDoc, но тип поля — `Int`. Альтернатива — `DirectionType` с
арифметикой через `.value`: отклонена (лишние преобразования без выгоды;
прецедент — `Int`-ориентация в changes 036, 041).

### D6: `mapGridAddDelta` — полный перенос; `mapGridWidth`/`mapGridHeight` — заглушки

Правило задачи 4 + `stubs-and-markers.md` § «Порядок, если зависимость нужна,
а её нет»: заглушка — в файл-владелец C-модуля зависимости:
- `mapGridWidth(): Int = 0`, `mapGridHeight(): Int = 0` — **заглушки** в
  `map/Grid.kt`: C возвращает `map_data.width/height` (`map/grid.c:98–106`),
  `map_data` не перенесён; 0 — то, что C вернул бы при нетронутых нулевых
  `map_data` (прецедент — `mapGridSize` → `GridSizeResult(0, 0)`);
- `mapGridAddDelta(gridOffset, x, y): Int` — **полный перенос** в
  `map/Grid.kt`: чистая арифметика от `GRID_SIZE` и `mapGridDelta` — обе
  зависимости есть; «значение, которое вернул бы C в нетронутом состоянии»
  для неё и есть вычисленное значение (от состояния не зависит); прецедент —
  `mapGridDelta`/`mapGridDirectionDelta` в том же файле — полные переносы
  чистой арифметики в частично перенесённом `Grid.kt`. Альтернатива —
  заглушка (возврат -1): отклонена (семантически бессмысленна — результат
  зависит от аргументов; сломала бы `foreachTileInRange` без нужды).
  Маркер `map/grid.done` не ломается: маркера у `map/` нет, файл уже
  частично перенесён.

### D7: Последствия заглушек зависимостей

- `mapImageAt` = 0 → `calculateLookup` считает все клетки невалидными
  (`0 < 6`) → таблица полностью из -1 до переноса `map/image.c`:
  `gridOffsetToXYView` → (0, 0), `tileToGridOffset` → 0,
  `foreachValidMapTile`/`Row` не срабатывают, `foreachTileInRange` — только
  центральный тайл, `foreachMapTile`/`MinimapTile` зовут колбэки с -1;
- `mapGridWidth`/`mapGridHeight` = 0 → `checkCameraBoundaries` считает
  границы для карты 0×0 (`x_min = 82`, `y_min = 162`);
- `widgetMinimapInvalidate` — no-op → миникарта не инвалидируется при
  `cityViewInit`;
- `TOP_MENU_HEIGHT = 24` — реальное значение (не заглушка);
- `Buffer` — заглушка (известный дефект проекта) → `saveState`/`loadState`
  no-op до переноса `core/buffer.c`; раскладка: orientation — 1 × i32,
  camera — 2 × i32 (пометка в KDoc).
Все последствия фиксируются в KDoc соответствующих заглушек.

### D8: Дословная C-логика с пометками в KDoc

Перенос без свёрток и оптимизаций; C-особенности сохраняются и помечаются:
- `view.c:54–57` — условие `y < y_min - 2`, присваивание `y_min - 1`
  (асимметрия); `:58–61` — верхняя граница со `& ~1` в условии, но без маски
  в присваивании; `:62` — финальная маскировка `y &= ~1`;
- `view.c:110` — `DIR_6_LEFT`: `x_view_start = VIEW_Y_MAX` (Y-константа в
  X-старте; сохраняется дословно);
- `view.c:189–190` — `get_camera_in_pixels`: x через `TILE_WIDTH_PIXELS`, y
  через `HALF_TILE_HEIGHT_PIXELS` (асимметрия);
- `view.c:253,255` — `set_camera_from_pixel_position`: `tile.y` через
  `HALF_TILE_HEIGHT_PIXELS`, `pixel.y` через `TILE_HEIGHT_PIXELS` (смешение
  делителей);
- `view.c:478–483` — валидация ориентации `0..6` с округлением до чётного;
- `view.c:558–628` — `foreach_valid_map_tile_row`: три дословных блока
  (не сворачивать в цикл по списку колбэков);
- `view.c:637–711` — `foreach_tile_in_range`: кольцевой алгоритм,
  `pixel_rotation = orientation_x * orientation_y`,
  `rotation_delta = pixel_rotation == -1 ? (2 - size) : 1`;
- `view.c:267–279` — линейный поиск по 165×325 ячейкам (не HashMap).

### D9: Маркер `original/src/city/view.done`

Создаётся пустым после зелёной компиляции — единственная правка в `original/`
(правило задачи 8). Проверка «маркера нет» — таска 1.1.

## Risks / Trade-offs

- [`mapImageAt` = 0 → таблица из -1] → весь модуль работает в
  вырожденном состоянии до переноса `map/image.c` (см. D7). Kotlin-
  потребители затронуты минимально: `cityViewGoToGridOffset`
  (`building/Maintenance.kt:500`) теперь реально двигает камеру (к (0,0)-
  центру с клампингом) вместо no-op — это корректное поведение порта при
  заглушенной таблице; `cityViewOrientation` возвращает 0 до первого
  поворота (как заглушка). Последствия зафиксированы в KDoc.
- [`mapGridWidth`/`mapGridHeight` = 0] → границы камеры считаются для 0×0
  карты; тот же класс, что у существующей заглушки `mapGridSize`
  (`building/House.kt:897` уже документирует это последствие).
- [44 таски конвертации] → длинная последовательная цепочка; компиляция
  проверяется один раз в таске 4.1 (промежуточные состояния файла не
  компилируются — прецедент changes 046, 051: таски 3.x пишут файл
  по частям).
- [`Buffer` — заглушка] → `saveState`/`loadState` no-op; раскладка
  зафиксирована в KDoc (1 × i32 + 2 × i32), побайтовая совместимость
  достижима при переносе `core/buffer.c`.
- [2 новых файла-владельца в `widget/` и `graphics/`] → при переносе
  `widget/minimap.c` и `graphics/menu.c` файлы дополняются на месте
  (правило задачи 2: заглушка → полный порт).

## Migration Plan

1. Таски 1.1–1.2 — проверки маркера и состояния файла (read-only).
2. Таска 2.1 — проверка зависимостей (4 существующие сущности + поиск
   недостающих 5).
3. Таска 2.2 — `map/Grid.kt`: 2 заглушки + `mapGridAddDelta` (D6; одна
   таска — один файл).
4. Таска 2.3 — `map/MapImage.kt`: 1 заглушка.
5. Таска 2.4 — `widget/Minimap.kt` (новый файл, 1 заглушка).
6. Таска 2.5 — `graphics/Menu.kt` (новый файл, константа).
7. Таски 3.1–3.45 — переписывание `city/View.kt`: 3.1 — файл (KDoc +
   константы + типы + состояние), 3.2–3.45 — по одной функции в C-порядке
   (`view.c` — 738 строк > 500, правило задачи 3 из
   `.agents/tasks/city_view.md` о дроблении сработало; прецедент — change
   051: 607 строк → 28 тасок).
8. Таски 4.1–4.2 — компиляция и маркер.

Откат: `git checkout` `city/View.kt`, `map/Grid.kt`, `map/MapImage.kt`;
удаление `widget/Minimap.kt`, `graphics/Menu.kt` и маркера.