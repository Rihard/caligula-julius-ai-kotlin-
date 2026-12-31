# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция. `view.c` — 738 строк (> 500), поэтому
конвертация разбита на отдельные таски: файл (константы, типы, состояние) и
каждая функция (правило задачи 3 из `.agents/tasks/city_view.md`; прецедент —
change 051: 607 строк → 28 тасок).

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/view.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/View.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация:
  чтение KDoc файла выполнено, состояние зафиксировано (ожидаемо: файл
  существует, обе функции — `cityViewOrientation` и `cityViewGoToGridOffset`
  — помечены **заглушка** → стратегия «переписать», D1, правило задачи 2).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): `GRID_SIZE` — `map/Grid.kt:22`; `mapGridDelta` —
  `map/Grid.kt:159`; `DirectionType` (`DIR_0_TOP(0)`, `DIR_2_RIGHT(2)`,
  `DIR_4_BOTTOM(4)`, `DIR_6_LEFT(6)`, `DIR_8_NONE(8)`) —
  `core/Direction.kt:9–34`; `Buffer` — `core/Buffer.kt:9` (`writeI32` `:29`,
  `readI32` `:40` — заглушки до переноса `core/buffer.c`). Единственные
  includes `view.c` — `view.h`, `core/direction.h`, `graphics/menu.h`,
  `map/grid.h`, `map/image.h`, `widget/minimap.h` — сверены с фактическими
  зависимостями. Недостающие (ожидаемо 5): `mapGridWidth` (C `map/grid.c:98–101`),
  `mapGridHeight` (`:103–106`), `mapGridAddDelta` (`:72–81`) — в `map/Grid.kt`
  есть 9 других функций, этих трёх нет; `mapImageAt` (C `map/image.c`) — в
  `map/MapImage.kt` только `mapImageSet`; `widgetMinimapInvalidate` (C
  `widget/minimap.c:60–63`) — каталога `widget/` нет; `TOP_MENU_HEIGHT` (C
  `graphics/menu.h:6`) — в `graphics/` только `Window.kt`. Если поиск по
  `src/main/kotlin` подтвердит отсутствие, заглушки/перенос добавляются
  тасками 2.2–2.5 (правило задачи 4, D6). Верификация: каждая зависимость
  найдена в своём файле-владельце (имя и строка зафиксированы); поиск по
  `src/main/kotlin` подтверждает список недостающих сущностей.
- [x] 2.2 Добавить в `src/main/kotlin/com/bsl90/exp/julius/map/Grid.kt` 3
  функции (D6; существующие 9 функций файла не меняются):
  `mapGridWidth(): Int` — KDoc **заглушка** (C-имя `map_grid_width`, C
  `map/grid.c:98–101` — `return map_data.width`; `map_data` не перенесён;
  последствие: `checkCameraBoundaries` модуля вида считает границы для карты
  0×0); тело — возврат 0. `mapGridHeight(): Int` — KDoc **заглушка** (C-имя
  `map_grid_height`, C `:103–106` — `return map_data.height`; последствие
  то же); тело — возврат 0. `mapGridAddDelta(gridOffset: Int, x: Int, y: Int):
  Int` — полный перенос (C `:72–81` — чистая арифметика: `raw_x = gridOffset %
  GRID_SIZE`, `raw_y = gridOffset / GRID_SIZE`; выход `raw_x + x` или
  `raw_y + y` за `[0, GRID_SIZE)` → -1, иначе `gridOffset + mapGridDelta(x,
  y)`); KDoc без слова **заглушка** (прецедент — `mapGridDelta`/
  `mapGridDirectionDelta` в том же файле). Стиль KDoc — по образцу
  существующих функций файла. Верификация: все 3 функции присутствуют
  (2 × **заглушка** с C-именем и последствием; `mapGridAddDelta` — полный
  перенос); других правок файла нет; файл компилируется (проверка — таска
  4.1).
- [x] 2.3 Добавить в `src/main/kotlin/com/bsl90/exp/julius/map/MapImage.kt`
  **заглушку** `mapImageAt(gridOffset: Int): Int` (D6; существующая
  `mapImageSet` не меняется): KDoc **заглушка** (C-имя `map_image_at`, C
  `map/image.c` — `return images.items[grid_offset]`; статическая память
  нулевая; последствие: `calculateLookup` модуля вида считает все клетки
  невалидными (`0 < 6`) — таблица `viewToGridOffsetLookup` полностью из -1,
  `doValidCallback` не срабатывает — до переноса `map/image.c`); тело —
  возврат 0. Верификация: функция присутствует с KDoc **заглушка** (C-имя,
  ссылка на C-реализацию, последствие); других правок файла нет; файл
  компилируется (проверка — таска 4.1).
- [x] 2.4 Создать `src/main/kotlin/com/bsl90/exp/julius/widget/Minimap.kt` —
  файл-владелец заглушки C-модуля `widget/minimap.c` (D6): KDoc
  файла-заголовка (файл-заглушка модуля) + `widgetMinimapInvalidate()` —
  KDoc **заглушка** (C-имя `widget_minimap_invalidate`, C
  `widget/minimap.c:60–63` — `data.refresh_requested = 1`; последствие:
  миникарта не инвалидируется при `cityViewInit`); тело — no-op. Верификация:
  файл создан, функция присутствует с KDoc **заглушка**; файл компилируется
  (проверка — таска 4.1).
- [x] 2.5 Создать `src/main/kotlin/com/bsl90/exp/julius/graphics/Menu.kt` —
  файл-владелец константы C-модуля `graphics/menu.c` (D6): KDoc
  файла-заголовка + `const val TOP_MENU_HEIGHT = 24` — KDoc (C-имя
  `TOP_MENU_HEIGHT`, C `graphics/menu.h:6` — высота верхнего меню в пикселях;
  используется `setViewportWithSidebar`/`setViewportWithoutSidebar` модуля
  вида; перенос константы, не заглушка — значение известно). Верификация:
  файл создан, константа присутствует со значением 24; файл компилируется
  (проверка — таска 4.1).

## 3. Конвертация

Таски 3.1–3.45 переписывают `src/main/kotlin/com/bsl90/exp/julius/city/
View.kt` по скиллу `convert-c-to-kotlin` (D1, D2): таска 3.1 создаёт файл
(KDoc-заголовок + константы + типы + состояние), таски 3.2–3.45 добавляют по
одной функции в C-порядке `view.c:42–738` (D8 — дословная C-логика с пометками
в KDoc; D5 — ориентация `Int`; D3 — состояние через `ViewModuleData`). KDoc на
русском у каждой функции (C-имя, `@param`/`@return`, ссылка на строки
`view.c`). Существующие 2 функции-заглушки (`cityViewOrientation` — таска
3.7, `cityViewGoToGridOffset` — таска 3.23) заменяются реальными реализациями
под теми же именами и сигнатурами (D1).

- [x] 3.1 Переписать файл: KDoc файла-заголовка (каким C-модулям
  соответствует — `city/view.c` + `city/view.h`; C-потребители: 55 файлов,
  Kotlin-потребители: `building/ConstructionBuilding.kt`,
  `building/Construction.kt`, `building/Maintenance.kt`) + константы
  `VIEW_X_MAX = 165`, `VIEW_Y_MAX = 325` (`view.h:7–8`), `TILE_WIDTH_PIXELS
  = 60`, `TILE_HEIGHT_PIXELS = 30`, `HALF_TILE_WIDTH_PIXELS = 30`,
  `HALF_TILE_HEIGHT_PIXELS = 15` (`view.c:9–12`) + типы (D4): `data class
  ViewTile(var x: Int = 0, var y: Int = 0)` и `data class PixelOffset(var x:
  Int = 0, var y: Int = 0)` (один C-struct, два typedef, `view.h:10–13`), 8
  result-классов выходных параметров (`CityViewGetCameraResult`,
  `CityViewGetPixelOffsetResult`, `CityViewGetCameraInPixelsResult`,
  `CityViewGetCameraAbsoluteResult`, `CityViewGetSelectedTilePixelsResult`,
  `CityViewGetViewportResult`, `CityViewGetViewportSizeTilesResult`,
  `CityViewGridOffsetToXYViewResult`) + `CityViewPixelsToViewTileResult(hit,
  tile)` + `private object ViewModuleData` (C-`static struct data`,
  `view.c:17–38`, D3: `screenWidth`, `screenHeight`, `sidebarCollapsed`,
  `orientation` — `Int` 0; вложенные `camera` (`tile: ViewTile`, `pixel:
  PixelOffset`), `viewport` (`x`, `y`, `widthPixels`, `heightPixels`,
  `widthTiles`, `heightTiles`), `selectedTile` (`xPixels`, `yPixels`)) +
  `private val viewToGridOffsetLookup = Array(VIEW_X_MAX) { IntArray(VIEW_Y_MAX)
  }` (C-`static` таблица, `view.c:40`, нулевая инициализация) + `private val
  X_DIRECTION_FOR_ORIENTATION = intArrayOf(1, 1, -1, -1)` и `Y_... =
  intArrayOf(1, -1, -1, 1)` (`view.c:14–15`). Существующие 2 функции-заглушки
  удалены (будут добавлены в тасках 3.7 и 3.23). Верификация: файл содержит
  KDoc-заголовок, 6 констант, 2 типа тайлов/оффсета, 9 result-классов,
  `ViewModuleData`, таблицу и 2 массива направлений; ни одной функции;
  структура соответствует спеке `porting-057-city-view`.
- [x] 3.2 `private fun checkCameraBoundaries()` — порт `view.c:42–63`
  (клампинг `camera.tile` по границам вида: `x_min = (VIEW_X_MAX -
  mapGridWidth()) / 2`, `y_min = (VIEW_Y_MAX - 2 * mapGridHeight()) / 2`;
  нижняя граница y — условие `< y_min - 2`, присваивание `y_min - 1`
  (асимметрия — пометка в KDoc); маскировка `y &= ~1`). Верификация: функция
  присутствует, KDoc с C-именем и ссылкой на строки.
- [x] 3.3 `private fun resetLookup()` — порт `view.c:65–72` (все ячейки
  `viewToGridOffsetLookup` в -1). Верификация: функция присутствует, KDoc
  с C-именем.
- [x] 3.4 `private fun calculateLookup()` — порт `view.c:74–135` (вызов
  `resetLookup`; `when` по `orientation`: `DIR_0_TOP`/`DIR_2_RIGHT`/
  `DIR_4_BOTTOM`/`DIR_6_LEFT` — стартовые точки и шаги x/y; в ветке
  `DIR_6_LEFT` `x_view_start = VIEW_Y_MAX` — Y-константа в X-старте,
  дословно + пометка в KDoc; цикл `GRID_SIZE × GRID_SIZE`:
  `mapImageAt(gridOffset) < 6` → -1, иначе grid_offset; запись в
  `viewToGridOffsetLookup[x_view / 2][y_view]`). Верификация: функция
  присутствует, 4 ветки ориентации, KDoc с C-именем и пометкой про
  `DIR_6_LEFT`.
- [x] 3.5 `private fun adjustCameraPositionForPixels()` — порт
  `view.c:137–155` (4 цикла нормализации: `pixel.x < 0` → `tile.x--`,
  `pixel.x += TILE_WIDTH_PIXELS`; `pixel.y < 0` → `tile.y -= 2`,
  `pixel.y += TILE_HEIGHT_PIXELS`; и симметрично для `>=`). Верификация:
  функция присутствует, KDoc с C-именем.
- [x] 3.6 `cityViewInit()` — порт `view.c:157–162` (`calculateLookup()`,
  `checkCameraBoundaries()`, `widgetMinimapInvalidate()`). Верификация:
  функция присутствует, KDoc с C-именем.
- [x] 3.7 `cityViewOrientation(): Int` — порт `view.c:164–167` (возврат
  `ViewModuleData.orientation`); замена существующей заглушки, сигнатура
  совпадает (D1). Верификация: функция присутствует с KDoc (C-имя,
  @return — направление `DIR_0_TOP`/`DIR_2_RIGHT`/`DIR_4_BOTTOM`/
  `DIR_6_LEFT`); пометки **заглушка** нет.
- [x] 3.8 `cityViewResetOrientation()` — порт `view.c:169–173`
  (`orientation = 0` + `calculateLookup()`). Верификация: функция
  присутствует, KDoc с C-именем.
- [x] 3.9 `cityViewGetCamera(): CityViewGetCameraResult` — порт
  `view.c:175–179` (выходные `*x`, `*y` → result-класс, D4). Верификация:
  функция присутствует, KDoc с C-именем и `@return`.
- [x] 3.10 `cityViewGetPixelOffset(): CityViewGetPixelOffsetResult` — порт
  `view.c:181–185`. Верификация: функция присутствует, KDoc с C-именем.
- [x] 3.11 `cityViewGetCameraInPixels(): CityViewGetCameraInPixelsResult` —
  порт `view.c:187–191` (`x = tile.x * TILE_WIDTH_PIXELS + pixel.x`;
  `y = tile.y * HALF_TILE_HEIGHT_PIXELS + pixel.y` — асимметрия x/y
  дословно + пометка в KDoc). Верификация: функция присутствует, KDoc
  с C-именем и пометкой про асимметрию.
- [x] 3.12 `private fun adjustForOrientation(x: Int, y: Int, orientation:
  Int): Pair<Int, Int>` — порт `view.c:193–214` (4 ветки: `DIR_0_TOP` —
  без изменений; `DIR_2_RIGHT` — `(y / 2, (VIEW_X_MAX - x) * 2)`;
  `DIR_4_BOTTOM` — `(VIEW_X_MAX - x, VIEW_Y_MAX - y)`; `DIR_6_LEFT` —
  `((VIEW_Y_MAX - y) / 2, x * 2)`; C-выходные `*x_out`, `*y_out` → `Pair`,
  D4). Верификация: функция присутствует, 4 ветки, KDoc с C-именем.
- [x] 3.13 `cityViewGetCameraAbsolute(): CityViewGetCameraAbsoluteResult` —
  порт `view.c:216–227` (центр viewport + `to_rotate = (DIR_8_NONE -
  orientation) % DIR_8_NONE` + `adjustForOrientation` + коррекция на
  оффсеты). Верификация: функция присутствует, KDoc с C-именем.
- [x] 3.14 `cityViewSetCamera(x: Int, y: Int)` — порт `view.c:229–234`
  (запись `camera.tile` + `checkCameraBoundaries()`). Верификация: функция
  присутствует, KDoc с C-именем и `@param`.
- [x] 3.15 `cityViewSetCameraAbsolute(xAbs: Int, yAbs: Int)` — порт
  `view.c:236–245` (обратный поворот центра через `adjustForOrientation` +
  `cityViewSetCamera`). Верификация: функция присутствует, KDoc с C-именем.
- [x] 3.16 `cityViewSetCameraFromPixelPosition(x: Int, y: Int)` — порт
  `view.c:247–257` (клиппинг отрицательных в 0; `tile.x = x /
  TILE_WIDTH_PIXELS`, `tile.y = y / HALF_TILE_HEIGHT_PIXELS`; `pixel.x = x %
  TILE_WIDTH_PIXELS`, `pixel.y = y % TILE_HEIGHT_PIXELS` — смешение
  делителей дословно + пометка в KDoc; `checkCameraBoundaries()`).
  Верификация: функция присутствует, KDoc с C-именем и пометкой.
- [x] 3.17 `cityViewScroll(x: Int, y: Int)` — порт `view.c:259–265`
  (прибавление к `camera.pixel` + `adjustCameraPositionForPixels()` +
  `checkCameraBoundaries()`). Верификация: функция присутствует, KDoc
  с C-именем.
- [x] 3.18 `cityViewGridOffsetToXYView(gridOffset: Int):
  CityViewGridOffsetToXYViewResult` — порт `view.c:267–279` (линейный поиск
  по таблице `VIEW_Y_MAX × VIEW_X_MAX`; не найден → (0, 0)). Верификация:
  функция присутствует, KDoc с C-именем и пометкой про линейный поиск.
- [x] 3.19 `cityViewGetSelectedTilePixels():
  CityViewGetSelectedTilePixelsResult` — порт `view.c:281–285`. Верификация:
  функция присутствует, KDoc с C-именем.
- [x] 3.20 `cityViewPixelsToViewTile(xPixels: Int, yPixels: Int):
  CityViewPixelsToViewTileResult` — порт `view.c:287–323` (проверка
  viewport → hit 0; ромбовая арифметика: `odd`, `x_is_odd`, `y_is_odd`,
  `x_mod`, `y_mod`, `x_view_offset`, `y_view_offset`; ветки `odd`/`else`
  дословно; `tile = camera.tile + offset`; hit 1). Верификация: функция
  присутствует, обе ветки, KDoc с C-именем.
- [x] 3.21 `cityViewSetSelectedViewTile(tile: ViewTile)` — порт
  `view.c:325–335` (пиксели выбранного тайла; поправка `x_pixels -=
  HALF_TILE_WIDTH_PIXELS` при нечётном `y_view_offset`). Верификация:
  функция присутствует, KDoc с C-именем.
- [x] 3.22 `cityViewTileToGridOffset(tile: ViewTile): Int` — порт
  `view.c:337–341` (значение таблицы; < 0 → 0). Верификация: функция
  присутствует, KDoc с C-именем.
- [x] 3.23 `cityViewGoToGridOffset(gridOffset: Int)` — порт `view.c:343–351`
  (`cityViewGridOffsetToXYView` → центрирование камеры, `y &= ~1`,
  `checkCameraBoundaries()`); замена существующей заглушки, сигнатура
  совпадает (D1). Верификация: функция присутствует, KDoc с C-именем;
  пометки **заглушка** нет.
- [x] 3.24 `private fun getCenterGridOffset(): Int` — порт `view.c:353–358`
  (значение таблицы в центре viewport). Верификация: функция присутствует,
  KDoc с C-именем.
- [x] 3.25 `cityViewRotateLeft()` — порт `view.c:360–376` (запомнить центр;
  `orientation += 2`, `> 6` → `DIR_0_TOP`; `calculateLookup()`; при
  `centerGridOffset >= 0` — перецентрирование камеры;
  `checkCameraBoundaries()`). Верификация: функция присутствует, KDoc
  с C-именем.
- [x] 3.26 `cityViewRotateRight()` — порт `view.c:378–394` (зеркально:
  `orientation -= 2`, `< 0` → `DIR_6_LEFT`). Верификация: функция
  присутствует, KDoc с C-именем.
- [x] 3.27 `private fun setViewport(xOffset: Int, yOffset: Int, width: Int,
  height: Int)` — порт `view.c:396–404` (`widthPixels = width - 2`;
  `heightPixels = height`; `widthTiles = width / TILE_WIDTH_PIXELS`;
  `heightTiles = height / HALF_TILE_HEIGHT_PIXELS`). Верификация: функция
  присутствует, KDoc с C-именем.
- [x] 3.28 `private fun setViewportWithSidebar()` — порт `view.c:406–409`
  (`setViewport(0, TOP_MENU_HEIGHT, screenWidth - 160, screenHeight -
  TOP_MENU_HEIGHT)`). Верификация: функция присутствует, KDoc с C-именем.
- [x] 3.29 `private fun setViewportWithoutSidebar()` — порт `view.c:411–414`
  (`screenWidth - 40`). Верификация: функция присутствует, KDoc с C-именем.
- [x] 3.30 `cityViewSetViewport(screenWidth: Int, screenHeight: Int)` —
  порт `view.c:416–426` (запись размеров экрана; viewport с сайдбаром или
  без; `checkCameraBoundaries()`). Верификация: функция присутствует, KDoc
  с C-именем.
- [x] 3.31 `cityViewGetViewport(): CityViewGetViewportResult` — порт
  `view.c:428–434` (4 выходных параметра → result-класс). Верификация:
  функция присутствует, KDoc с C-именем.
- [x] 3.32 `cityViewGetViewportSizeTiles():
  CityViewGetViewportSizeTilesResult` — порт `view.c:436–440`. Верификация:
  функция присутствует, KDoc с C-именем.
- [x] 3.33 `cityViewIsSidebarCollapsed(): Int` — порт `view.c:442–445`.
  Верификация: функция присутствует, KDoc с C-именем.
- [x] 3.34 `cityViewStartSidebarToggle()` — порт `view.c:447–451`
  (`setViewportWithoutSidebar()` + `checkCameraBoundaries()`). Верификация:
  функция присутствует, KDoc с C-именем.
- [x] 3.35 `cityViewToggleSidebar()` — порт `view.c:453–463` (переключение
  флага + viewport с сайдбаром/без + `checkCameraBoundaries()`).
  Верификация: функция присутствует, KDoc с C-именем.
- [x] 3.36 `cityViewSaveState(orientation: Buffer, camera: Buffer)` — порт
  `view.c:465–471` (`orientation.writeI32(orientation)`; `camera.writeI32`
  тайла x и y; пометка в KDoc: раскладка 1 × i32 + 2 × i32, `Buffer` —
  заглушка до переноса `core/buffer.c`). Верификация: функция присутствует,
  KDoc с C-именем и пометкой про раскладку.
- [x] 3.37 `cityViewLoadState(orientation: Buffer, camera: Buffer)` — порт
  `view.c:473–484` (чтение ориентации; `cityViewLoadScenarioState(camera)`;
  валидация `0..6` → `2 * (orientation / 2)`, иначе 0). Верификация:
  функция присутствует, KDoc с C-именем.
- [x] 3.38 `cityViewSaveScenarioState(camera: Buffer)` — порт
  `view.c:486–490` (2 × `writeI32` тайла камеры). Верификация: функция
  присутствует, KDoc с C-именем.
- [x] 3.39 `cityViewLoadScenarioState(camera: Buffer)` — порт
  `view.c:492–496` (2 × `readI32` в тайл камеры). Верификация: функция
  присутствует, KDoc с C-именем.
- [x] 3.40 `cityViewForeachMapTile(callback: (Int, Int, Int) -> Unit)` —
  порт `view.c:498–525` (строки `viewport.heightTiles + 21`; чётные/нечётные
  строки со сдвигом `x_graphic`; колбэк для каждого тайла в диапазоне, в том
  числе grid_offset -1). Верификация: функция присутствует, KDoc с C-именем
  и `@param`.
- [x] 3.41 `cityViewForeachValidMapTile(callback: (Int, Int, Int) -> Unit)`
  — порт `view.c:527–556` (то же + условие `grid_offset >= 0`). Верификация:
  функция присутствует, KDoc с C-именем.
- [x] 3.42 `cityViewForeachValidMapTileRow(callback1: ((Int, Int, Int) ->
  Unit)?, callback2: ((Int, Int, Int) -> Unit)?, callback3: ((Int, Int,
  Unit)?)` — порт `view.c:558–628` (три дословных блока без свёртки;
  nullable-проверка каждого колбэка; валидные тайлы). Верификация: функция
  присутствует, 3 блока, KDoc с C-именем и пометкой про дословность.
- [x] 3.43 `private fun doValidCallback(viewX: Int, viewY: Int, gridOffset:
  Int, callback: (Int, Int, Int) -> Unit)` — порт `view.c:630–635`
  (`gridOffset >= 0 && mapImageAt(gridOffset) >= 6` → вызов колбэка).
  Верификация: функция присутствует, KDoc с C-именем.
- [x] 3.44 `cityViewForeachTileInRange(gridOffset: Int, size: Int, radius:
  Int, callback: (Int, Int, Int) -> Unit)` — порт `view.c:637–711`
  (пиксельная позиция тайла; `orientation_x`/`orientation_y` из массивов
  направлений; `pixel_rotation = orientation_x * orientation_y`;
  `rotation_delta = pixel_rotation == -1 ? (2 - size) : 1`; `mapGridAddDelta`
  для смещений; кольцевой алгоритм `ring` с 4 углами и
  `tile = 1 until ring * 2 + size + 2`; ветка `size == 0` — центральный
  тайл). Верификация: функция присутствует, KDoc с C-именем и пометкой про
  `pixel_rotation`.
- [x] 3.45 `cityViewForeachMinimapTile(xOffset: Int, yOffset: Int,
  absoluteX: Int, absoluteY: Int, widthTiles: Int, heightTiles: Int,
  callback: (Int, Int, Int) -> Unit)` — порт `view.c:713–738` (строки
  `y_rel = -4 until heightTiles + 4`; чередование `odd` для `x_view`;
  проверка границ `x_abs`/`y_abs`; колбэк с
  `viewToGridOffsetLookup[x_abs][y_abs]`). Верификация: функция
  присутствует, KDoc с C-именем; файл содержит все 44 функции в C-порядке,
  ни одной пометки **заглушка** в KDoc функций модуля; структура
  соответствует спеке `porting-057-city-view`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `city/View.kt`, `map/Grid.kt`, `map/MapImage.kt`,
  `widget/Minimap.kt`, `graphics/Menu.kt`); при ошибках — исправить и
  повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/view.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.