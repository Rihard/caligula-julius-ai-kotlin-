# porting-057-city-view Specification

## Purpose

Модуль вида города Julius — камера (позиция тайла + пиксельный оффсет),
ориентация с таблицей `view → grid_offset`, viewport с учётом сайдбара,
перевод пикселей в тайлы и обходы тайлов — перенос `city/view.c` (+
`city/view.h`) в существующий файл `city/View.kt` (переписывание
заглушки) и 5 зависимостей в 3 существующих + 2 новых файлах-владельцах.

## Requirements

### Requirement: Файл модуля `city/View.kt` — полный порт

Весь модуль `city/view.c` + `city/view.h` SHALL жить в одном Kotlin-файле
`city/View.kt` (переписывание существующего файла-заглушки): KDoc
файла-заголовка → константы → типы → `private object` для C-`static`
состояния → 34 публичных top-level `fun` и 10 `private fun`-хелперов в
C-порядке `view.c:42–738`. Существующие 2 функции-заглушки SHALL быть
заменены реальными реализациями под теми же именами и сигнатурами.

#### Scenario: Состав файла

- **WHEN** прочитан `city/View.kt` после переноса
- **THEN** файл содержит KDoc файла-заголовка (каким C-модулям
  соответствует, C-потребители), 6 констант (`VIEW_X_MAX`, `VIEW_Y_MAX`,
  `TILE_WIDTH_PIXELS`, `TILE_HEIGHT_PIXELS`, `HALF_TILE_WIDTH_PIXELS`,
  `HALF_TILE_HEIGHT_PIXELS`), типы (`ViewTile`, `PixelOffset`,
  result-классы), `private object` состояния, таблицу
  `viewToGridOffsetLookup`, 2 массива направлений и 44 функции в C-порядке
  (`checkCameraBoundaries`, `resetLookup`, `calculateLookup`,
  `adjustCameraPositionForPixels`, `cityViewInit`, …,
  `cityViewForeachMinimapTile`); других файлов модуля не создаётся

#### Scenario: Файл без заглушек

- **WHEN** прочитан `city/View.kt` после переноса
- **THEN** ни одна функция модуля не помечена **заглушкой** в KDoc; все 44
  функций имеют реальные тела (заглушки зависимостей живут в файлах-
  владельцах, не в этом файле)

#### Scenario: Совместимость с Kotlin-потребителями

- **WHEN** скомпилирован проект после переноса
- **THEN** `cityViewOrientation(): Int` и `cityViewGoToGridOffset(gridOffset:
  Int)` объявлены с теми же сигнатурами, что и у заглушек —
  `building/ConstructionBuilding.kt`, `building/Construction.kt` и
  `building/Maintenance.kt` компилируются без правок

### Requirement: Константы и типы из `view.h`

`VIEW_X_MAX`, `VIEW_Y_MAX` (`view.h:7–8`) и `TILE_WIDTH_PIXELS`,
`TILE_HEIGHT_PIXELS`, `HALF_TILE_WIDTH_PIXELS`, `HALF_TILE_HEIGHT_PIXELS`
(`view.c:9–12`) SHALL быть перенесены как `const val` с C-именами.
`view_tile`/`pixel_offset` (`view.h:10–13`) SHALL быть перенесены как
`data class ViewTile` и `data class PixelOffset` (`var x`, `var y`, 0).
`map_callback` (`view.h:15`) SHALL быть перенесён как функциональный тип
`(Int, Int, Int) -> Unit`. Функции с выходными параметрами SHALL
возвращать result-классы (прецедент — `GridSizeResult`).

#### Scenario: Константы

- **WHEN** прочитаны константы `city/View.kt`
- **THEN** `VIEW_X_MAX == 165`, `VIEW_Y_MAX == 325`,
  `TILE_WIDTH_PIXELS == 60`, `TILE_HEIGHT_PIXELS == 30`,
  `HALF_TILE_WIDTH_PIXELS == 30`, `HALF_TILE_HEIGHT_PIXELS == 15`

#### Scenario: Выходные параметры — result-классы

- **WHEN** прочитаны сигнатуры функций с выходными параметрами C
- **THEN** `cityViewGetCamera`, `cityViewGetPixelOffset`,
  `cityViewGetCameraInPixels`, `cityViewGetCameraAbsolute`,
  `cityViewGetSelectedTilePixels`, `cityViewGetViewport`,
  `cityViewGetViewportSizeTiles`, `cityViewGridOffsetToXYView` возвращают
  соответствующие `data class` результата; `cityViewPixelsToViewTile`
  возвращает result-класс с признаком попадания и тайлом (прецедент —
  `CanPlaceOnTerrainResult`)

### Requirement: Состояние модуля

C-`static struct data` (`view.c:17–38`) SHALL быть перенесён как
`private object` с полями `screenWidth`, `screenHeight`, `sidebarCollapsed`,
`orientation` (все `Int`, 0) и вложенными состояниями камеры (`tile:
ViewTile`, `pixel: PixelOffset`), viewport (6 полей) и выбранного тайла
(`xPixels`, `yPixels`).

#### Scenario: Состояние после создания

- **WHEN** прочитано состояние `city/View.kt` до вызова `cityViewInit()`
- **THEN** `screenWidth == 0`, `screenHeight == 0`, `sidebarCollapsed == 0`,
  `orientation == 0`, камера и выбранный тайл — нулевые, viewport — нулевой

### Requirement: Таблица соответствия и массивы направлений

C-`static int view_to_grid_offset_lookup[VIEW_X_MAX][VIEW_Y_MAX]`
(`view.c:40`) SHALL быть перенесён как приватная таблица `VIEW_X_MAX ×
VIEW_Y_MAX` с нулевой инициализацией (C-статическая память). Массивы
`X_DIRECTION_FOR_ORIENTATION = {1, 1, -1, -1}` и
`Y_DIRECTION_FOR_ORIENTATION = {1, -1, -1, 1}` (`view.c:14–15`) SHALL быть
перенесены как приватные `IntArray` с C-именами.

#### Scenario: Начальные значения таблицы и массивов

- **WHEN** прочитано состояние `city/View.kt` до вызова `cityViewInit()`
- **THEN** все ячейки `viewToGridOffsetLookup` равны 0 (C-статическая
  память); `X_DIRECTION_FOR_ORIENTATION == [1, 1, -1, -1]`,
  `Y_DIRECTION_FOR_ORIENTATION == [1, -1, -1, 1]`

### Requirement: Границы камеры и таблица соответствия

Модуль SHALL определить 4 приватных хелпера: `checkCameraBoundaries()`
(`view.c:42–63` — клампинг `camera.tile` по границам вида с учётом
`viewport.widthTiles`/`heightTiles`, маскировка `y &= ~1`),
`resetLookup()` (`:65–72` — все ячейки таблицы в -1), `calculateLookup()`
(`:74–135` — пересчёт таблицы по ориентации: `map_image_at < 6` → -1, иначе
grid_offset) и `adjustCameraPositionForPixels()` (`:137–155` — нормализация
пиксельного оффсета переносом в `camera.tile`).

#### Scenario: Клампинг камеры у левой границы

- **WHEN** `camera.tile.x < x_min - 1`, где
  `x_min = (VIEW_X_MAX - mapGridWidth()) / 2`, и вызвана
  `checkCameraBoundaries()`
- **THEN** `camera.tile.x == x_min - 1`, `camera.pixel.x == 0`
  (`view.c:46–49`)

#### Scenario: Нечётный y маскируется

- **WHEN** `camera.tile.y` нечётно и вызвана `checkCameraBoundaries()`
- **THEN** `camera.tile.y` уменьшено до ближайшего чётного (`y &= ~1`,
  `view.c:62`)

#### Scenario: Пересчёт таблицы при ориентации TOP

- **WHEN** `orientation == DIR_0_TOP` и вызвана `calculateLookup()`
- **THEN** таблица сброшена в -1 и заполнена: для каждой клетки сетки
  `GRID_SIZE × GRID_SIZE` — `viewToGridOffsetLookup[x_view/2][y_view]` =
  grid_offset при `mapImageAt(grid_offset) >= 6`, иначе -1; старт
  `x_view = VIEW_X_MAX - 1`, `y_view = 1`, шаги +1/+1 (`view.c:83–134`)

#### Scenario: Нормализация отрицательного оффсета

- **WHEN** `camera.pixel.x == -10` и вызвана
  `adjustCameraPositionForPixels()`
- **THEN** `camera.tile.x` уменьшен на 1, `camera.pixel.x == 50`
  (`-10 + TILE_WIDTH_PIXELS`, `view.c:139–142`)

### Requirement: Инициализация и ориентация

Модуль SHALL определить `cityViewInit()` (`view.c:157–162` —
`calculateLookup()`, `checkCameraBoundaries()`, `widgetMinimapInvalidate()`),
`cityViewOrientation(): Int` (`:164–167` — возврат `orientation`) и
`cityViewResetOrientation()` (`:169–173` — `orientation = 0` +
`calculateLookup()`).

#### Scenario: Инициализация вида

- **WHEN** вызвана `cityViewInit()`
- **THEN** таблица пересчитана, камера зажата в границах, вызван
  `widgetMinimapInvalidate()` (`view.c:157–162`)

#### Scenario: Сброс ориентации

- **WHEN** `orientation == DIR_4_BOTTOM` и вызваны
  `cityViewResetOrientation()`, затем `cityViewOrientation()`
- **THEN** `cityViewOrientation()` вернул 0 (`DIR_0_TOP`), таблица
  пересчитана для ориентации TOP (`view.c:169–173`)

### Requirement: Геттеры камеры

Модуль SHALL определить 4 геттера: `cityViewGetCamera()` (тайл камеры,
`view.c:175–179`), `cityViewGetPixelOffset()` (пиксельный оффсет,
`:181–185`), `cityViewGetCameraInPixels()` (`x = tile.x *
TILE_WIDTH_PIXELS + pixel.x`, `y = tile.y * HALF_TILE_HEIGHT_PIXELS +
pixel.y`, `:187–191` — асимметрия x/y сохраняется дословно) и
`cityViewGetCameraAbsolute()` (центр viewport + поворот через
`adjustForOrientation`, `:216–227`).

#### Scenario: Камера в пикселях

- **WHEN** `camera.tile = (10, 20)`, `camera.pixel = (5, 7)` и вызван
  `cityViewGetCameraInPixels()`
- **THEN** возвращено `x == 605` (`10 * 60 + 5`), `y == 307` (`20 * 15 + 7`)
  (`view.c:189–190`)

#### Scenario: Абсолютная камера при повороте RIGHT

- **WHEN** `orientation == DIR_2_RIGHT` и вызван
  `cityViewGetCameraAbsolute()`
- **THEN** центр камеры повёрнут через `adjustForOrientation` с
  `to_rotate = (DIR_8_NONE - orientation) % DIR_8_NONE`, результат скорректирован
  на оффсеты половины viewport (`view.c:216–227`)

### Requirement: Сеттеры камеры и прокрутка

Модуль SHALL определить 4 функции: `cityViewSetCamera(x, y)` (запись тайла +
`checkCameraBoundaries()`, `view.c:229–234`), `cityViewSetCameraAbsolute(xAbs,
yAbs)` (обратный поворот центра, `:236–245`),
`cityViewSetCameraFromPixelPosition(x, y)` (клиппинг отрицательных координат
в 0, `tile = pixel / размер`, `pixel = pixel % размер`, `:247–257`) и
`cityViewScroll(x, y)` (прибавление к оффсету + нормализация + клампинг,
`:259–265`).

#### Scenario: Установка камеры с клампингом

- **WHEN** вызван `cityViewSetCamera(-100, -100)` при нулевом viewport
- **THEN** `camera.tile` зажат `checkCameraBoundaries()` по нижней границе
  (`view.c:229–234`)

#### Scenario: Прокрутка с переносом в тайл

- **WHEN** `camera.pixel = (55, 25)` и вызван `cityViewScroll(10, 10)`
- **THEN** `camera.pixel.x == 5`, `camera.tile.x` увеличен на 1 (перенос
  `55 + 10 = 65 >= TILE_WIDTH_PIXELS`), `camera.pixel.y == 5`,
  `camera.tile.y` увеличен на 2 (перенос `25 + 10 = 35 >=
  TILE_HEIGHT_PIXELS`, шаг `y += 2`) (`view.c:137–155,259–265`)

### Requirement: Преобразование тайл ↔ вид

Модуль SHALL определить 6 функций: `cityViewGridOffsetToXYView(gridOffset)`
(линейный поиск по таблице, 0/0 если не найден, `view.c:267–279`),
`cityViewGetSelectedTilePixels()` (`:281–285`),
`cityViewPixelsToViewTile(xPixels, yPixels)` (проверка viewport → 0;
ромбовая арифметика → тайл, `:287–323`),
`cityViewSetSelectedViewTile(tile)` (пиксели выбранного тайла, `:325–335`),
`cityViewTileToGridOffset(tile)` (значение таблицы, < 0 → 0, `:337–341`) и
`cityViewGoToGridOffset(gridOffset)` (центрирование камеры на тайле,
`:343–351`).

#### Scenario: Пиксель вне viewport

- **WHEN** `xPixels` вне `[viewport.x, viewport.x + widthPixels)` и вызван
  `cityViewPixelsToViewTile(xPixels, yPixels)`
- **THEN** возвращён результат с признаком попадания 0 (`view.c:289–294`)

#### Scenario: Тайл вне таблицы

- **WHEN** `viewToGridOffsetLookup[tile.x][tile.y] == -1` и вызван
  `cityViewTileToGridOffset(tile)`
- **THEN** возвращено 0 (`view.c:337–341`)

#### Scenario: Переход к смещению

- **WHEN** вызван `cityViewGoToGridOffset(gridOffset)` при найденном
  `(x, y)` тайла
- **THEN** `camera.tile.x = x - viewport.widthTiles / 2`,
  `camera.tile.y = y - viewport.heightTiles / 2` (чётное), камера зажата
  границами (`view.c:343–351`)

### Requirement: Повороты вида

Модуль SHALL определить приватный хелпер `getCenterGridOffset()`
(`view.c:353–358` — значение таблицы в центре viewport) и 2 функции:
`cityViewRotateLeft()` (`orientation += 2`, переполнение > 6 → `DIR_0_TOP`,
пересчёт таблицы, перецентрирование на прежний grid_offset, `:360–376`) и
`cityViewRotateRight()` (`orientation -= 2`, < 0 → `DIR_6_LEFT`, остальное
зеркально, `:378–394`).

#### Scenario: Поворот влево с сохранением центра

- **WHEN** `orientation == DIR_0_TOP`, центр viewport имеет
  `gridOffset >= 0` и вызван `cityViewRotateLeft()`
- **THEN** `orientation == DIR_2_RIGHT`, таблица пересчитана, камера
  центрирована на том же grid_offset (`view.c:360–376`)

#### Scenario: Поворот вправо с края

- **WHEN** `orientation == DIR_0_TOP` и вызван `cityViewRotateRight()`
- **THEN** `orientation == DIR_6_LEFT` (переполнение вниз, `view.c:378–394`)

### Requirement: Viewport и сайдбар

Модуль SHALL определить 3 приватных хелпера: `setViewport` (`view.c:396–404`
— `widthPixels = width - 2`, размеры тайлов в пикселях),
`setViewportWithSidebar` (`screenWidth - 160`, `:406–409`),
`setViewportWithoutSidebar` (`screenWidth - 40`, `:411–414`) — и 6 публичных
функций: `cityViewSetViewport` (`:416–426`), `cityViewGetViewport`
(`:428–434`), `cityViewGetViewportSizeTiles` (`:436–440`),
`cityViewIsSidebarCollapsed` (`:442–445`), `cityViewStartSidebarToggle`
(`:447–451`), `cityViewToggleSidebar` (`:453–463`).

#### Scenario: Viewport с сайдбаром

- **WHEN** `sidebarCollapsed == 0`, `screenWidth == 640`, `screenHeight ==
  480` и вызван `cityViewSetViewport(640, 480)`
- **THEN** `viewport.widthPixels == 478` (`640 - 160 - 2`),
  `viewport.widthTiles == 8` (`480 / 60`), `viewport.heightTiles == 30`
  (`(480 - TOP_MENU_HEIGHT) / 15`) (`view.c:396–426`)

#### Scenario: Переключение сайдбара

- **WHEN** `sidebarCollapsed == 0` и вызван `cityViewToggleSidebar()`
- **THEN** `sidebarCollapsed == 1`, viewport пересчитан без сайдбара
  (`screenWidth - 40`), камера зажата границами (`view.c:453–463`)

### Requirement: Сохранение и загрузка состояния

Модуль SHALL определить 4 функции сериализации: `cityViewSaveState(orientation,
camera)` (`buffer.writeI32` ориентации + тайла камеры, `view.c:465–471`),
`cityViewLoadState(orientation, camera)` (чтение ориентации +
`cityViewLoadScenarioState` + валидация `0..6` с округлением до чётного,
`:473–484`), `cityViewSaveScenarioState(camera)` (тайл камеры, `:486–490`) и
`cityViewLoadScenarioState(camera)` (чтение тайла, `:492–496`). Параметры —
`Buffer` (C `buffer *`).

#### Scenario: Загрузка нечётной ориентации

- **WHEN** буфер orientation содержит 3 и вызван `cityViewLoadState(orientation,
  camera)`
- **THEN** `orientation == 2` (`2 * (3 / 2)` — округление до чётного,
  `view.c:478–483`)

#### Scenario: Загрузка ориентации вне диапазона

- **WHEN** буфер orientation содержит 7 и вызван `cityViewLoadState(orientation,
  camera)`
- **THEN** `orientation == 0` (ветка `else`, `view.c:481–483`)

### Requirement: Обходы тайлов

Модуль SHALL определить 5 публичных функций обхода и 1 приватный хелпер:
`cityViewForeachMapTile` (все тайлы диапазона, в том числе -1,
`view.c:498–525`), `cityViewForeachValidMapTile` (только `grid_offset >= 0`,
`:527–556`), `cityViewForeachValidMapTileRow` (до 3 nullable-колбэков,
`:558–628`), `cityViewForeachTileInRange` (кольцевой алгоритм, `:637–711`),
`cityViewForeachMinimapTile` (обход миникарты, `:713–738`);
`doValidCallback` (`:630–635` — `grid_offset >= 0 && map_image_at >= 6`).

#### Scenario: Обход с невалидным тайлом

- **WHEN** в диапазоне обхода есть тайл с `viewToGridOffsetLookup == -1` и
  вызваны `cityViewForeachMapTile` и `cityViewForeachValidMapTile` с
  счётчиком вызовов
- **THEN** `cityViewForeachMapTile` вызвал колбэк и для него (grid_offset
  -1), `cityViewForeachValidMapTile` — пропустил (`view.c:512–519,541–550`)

#### Scenario: Обход ряда с двумя колбэками

- **WHEN** вызван `cityViewForeachValidMapTileRow(callback1, null,
  callback3)` и для валидного тайла срабатывают оба колбэка
- **THEN** `callback1` и `callback3` вызваны с одинаковыми
  `(x_graphic, y_graphic, grid_offset)`, `callback2` — нет (`view.c:558–628`)

#### Scenario: Обход в радиусе

- **WHEN** вызван `cityViewForeachTileInRange(gridOffset, 0, 1, callback)`
- **THEN** колбэк вызван для центрального тайла и для тайлов ближайшего
  кольца с `grid_offset >= 0` и `mapImageAt >= 6` (`doValidCallback`,
  `view.c:630–711`)

### Requirement: Зависимости модуля

Модуль SHALL опираться только на существующие зависимости: `GRID_SIZE` и
`mapGridDelta` (`map/Grid.kt`), `DirectionType` (значения `DIR_0_TOP`…
`DIR_8_NONE` — `core/Direction.kt`; ориентация хранится как `Int`),
`Buffer.writeI32`/`readI32` (`core/Buffer.kt`) и 5 сущностей, добавляемых
тасками 2.2–2.5 (полный список с владельцами — в сценарии).

#### Scenario: Состав зависимостей

- **WHEN** прочитаны владельцы зависимостей модуля
- **THEN** каждая зависимость найдена в своём файле-владельце: `GRID_SIZE` —
  `map/Grid.kt:22`; `mapGridDelta` — `map/Grid.kt:159`; `DirectionType` —
  `core/Direction.kt:9–34`; `Buffer` — `core/Buffer.kt:9` (`writeI32` `:29`,
  `readI32` `:40`); `mapGridWidth`/`mapGridHeight`/`mapGridAddDelta` —
  `map/Grid.kt` (таска 2.2); `mapImageAt` — `map/MapImage.kt` (таска 2.3);
  `widgetMinimapInvalidate` — `widget/Minimap.kt` (таска 2.4);
  `TOP_MENU_HEIGHT` — `graphics/Menu.kt` (таска 2.5); единственные includes
  `view.c` — `view.h`, `core/direction.h`, `graphics/menu.h`, `map/grid.h`,
  `map/image.h`, `widget/minimap.h` — сверены с фактическими зависимостями

### Requirement: Зависимости в `map/Grid.kt`

`map/Grid.kt` SHALL содержать 3 новые функции: `mapGridWidth(): Int` и
`mapGridHeight(): Int` — **заглушки** (C `map/grid.c:98–101,103–106` —
возврат `map_data.width`/`map_data.height`; `map_data` не перенесён;
заглушки возвращают 0 — прецедент `mapGridSize`), и `mapGridAddDelta(gridOffset,
x, y): Int` — полный перенос (C `map/grid.c:72–81` — чистая арифметика:
выход за `GRID_SIZE` → -1, иначе `gridOffset + mapGridDelta(x, y)`).

#### Scenario: Заглушки размеров карты

- **WHEN** прочитан `map/Grid.kt`
- **THEN** `mapGridWidth()` и `mapGridHeight()` присутствуют с KDoc
  **заглушка** (C-имя, ссылка на `map/grid.c:98–106`, последствие:
  `checkCameraBoundaries` считает границы для карты 0×0); каждая возвращает 0

#### Scenario: Полный перенос mapGridAddDelta

- **WHEN** вызван `mapGridAddDelta(gridOffset, x, y)` с
  `raw_x + x` или `raw_y + y` вне `[0, GRID_SIZE)`
- **THEN** возвращено -1; иначе `gridOffset + mapGridDelta(x, y)`
  (`map/grid.c:72–81`); KDoc функции не содержит слова **заглушка**

### Requirement: Зависимость в `map/MapImage.kt`

`map/MapImage.kt` SHALL содержать функцию `mapImageAt(gridOffset): Int` —
**заглушку** (C `map/image.c` — `images.items[grid_offset]`; статическая
память нулевая; заглушка возвращает 0).

#### Scenario: Заглушка изображения клетки

- **WHEN** прочитан `map/MapImage.kt`
- **THEN** `mapImageAt` присутствует с KDoc **заглушка** (C-имя, ссылка на
  `map/image.c`, последствие: `calculateLookup` считает все клетки
  невалидными (`0 < 6`) — таблица полностью из -1, `doValidCallback` не
  срабатывает); возвращает 0

### Requirement: Зависимости в `widget/Minimap.kt` и `graphics/Menu.kt`

SHALL быть созданы 2 новых файла-владельца: `widget/Minimap.kt` — KDoc
файла-заголовка (файл-заглушка модуля `widget/minimap.c`) +
`widgetMinimapInvalidate()` — **заглушка** (C `widget/minimap.c:60–63` —
`data.refresh_requested = 1`; no-op); `graphics/Menu.kt` — KDoc
файла-заголовка + `const val TOP_MENU_HEIGHT = 24` (C `graphics/menu.h:6` —
перенос константы, не заглушка).

#### Scenario: Заглушка инвалидации миникарты

- **WHEN** прочитан `widget/Minimap.kt`
- **THEN** `widgetMinimapInvalidate` присутствует с KDoc **заглушка**
  (C-имя, ссылка на `widget/minimap.c:60`, последствие: миникарта не
  инвалидируется при инициализации вида); no-op

#### Scenario: Константа высоты верхнего меню

- **WHEN** прочитан `graphics/Menu.kt`
- **THEN** `TOP_MENU_HEIGHT == 24` с KDoc (C-имя, ссылка на
  `graphics/menu.h:6`); используется `setViewportWithSidebar`/
  `setViewportWithoutSidebar` модуля

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления: файла-заголовка (каким
C-модулям соответствует, C-потребители), каждой функции (C-имя,
`@param`/`@return`, ссылка на строки `view.c`), каждого типа и константы,
каждой заглушки (C-имя, C-реализация, последствие). C-особенности,
сохранённые дословно (асимметрия `getCameraInPixels`/
`setCameraFromPixelPosition`, три блока `foreachValidMapTileRow`,
клампинг `y_min - 2`/`y_min - 1`), SHALL быть пометки в KDoc.

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/View.kt` или новые сущности
  файлов-владельцев
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами/результатом — `@param`/`@return`; у заглушек — слово
  **заглушка** и последствие

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/view.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/view.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное новое изменение — файл `view.done`
