# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/building/maintenance.done` — если
  файл существует, прервать работу и сообщить пользователю (модуль уже
  обработан). Верификация: команда выполнена, результат зафиксирован (файла
  нет — продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/building/Maintenance.kt`: отсутствует /
  заглушка (KDoc «заглушка») / реализован. Верификация: файл прочитан,
  стратегия для группы 3 выбрана (ожидаемо: файл отсутствует → создать с
  нуля, D8).

## 2. Зависимости и заглушки

- [x] 2.1 `city/Message.kt` (существующий файл): добавить константы
  `MESSAGE_CAT_FIRE = 1`, `MESSAGE_CAT_COLLAPSE = 2`,
  `MESSAGE_COLLAPSED_BUILDING = 13`, `MESSAGE_ROAD_TO_ROME_OBSTRUCTED = 116`
  (`city/message.h:8–9,40–41,141`) и функции-заглушки
  `fun cityMessageApplySoundInterval(category: Int)` (`city/message.h:164`)
  и `fun cityMessagePostWithPopupDelay(category: Int, messageType: Int,
  param1: Int, param2: Int)` (`city/message.h:168`, C-параметр `short
  param2` → `Int`, D6) — KDoc с пометкой **заглушка**, ссылкой на
  `city/message.c` и последствием (сообщение о пожаре/обрушении не
  публикуется, звуковой интервал не настраивается). Верификация: файл
  содержит 4 константы и 2 функции с пометкой заглушки, других изменений
  в файле нет.
- [x] 2.2 `city/Warning.kt` (существующий файл): добавить константы
  `WARNING_CITY_BOXED_IN = 63`, `WARNING_CITY_BOXED_IN_PEOPLE_WILL_PERISH
  = 64` (`city/warning.h:57–58`) рядом с существующими `WARNING_*`.
  Верификация: файл содержит обе константы, других изменений нет.
- [x] 2.3 `city/Map.kt` (**новый файл**): `fun cityMapEntryPoint(): MapTile`
  и `fun cityMapExitPoint(): MapTile` (`city/map.c:6–13`, объявление
  `city/map.h:6–7`) — KDoc файла: часть `city/map.c`, **заглушка** (D4):
  в C возвращает указатель на тайл входа/выхода из `city_data.map`;
  заглушка возвращает `MapTile(0, 0, 0)` — значение нетронутого
  `city_data.map`; последствие: вход/выход в (0, 0). Верификация: файл
  существует, содержит обе функции с пометкой заглушки.
- [x] 2.4 `city/Sentiment.kt` (**новый файл**):
  `fun citySentimentResetProtestersCriminals()` (`city/sentiment.c:53–57`,
  объявление `city/sentiment.h:12`) — KDoc: часть `city/sentiment.c`,
  **заглушка**: в C обнуляет счётчики протестующих/преступников
  `city_data.sentiment`; no-op; последствие: счётчики не сбрасываются
  перед суточной проверой пожара/обрушения. Верификация: файл существует,
  функция с пометкой заглушки.
- [x] 2.5 `game/Tutorial.kt` (**новый файл**): `fun tutorialExtraFireRisk():
  Int`, `fun tutorialExtraDamageRisk(): Int`, `fun tutorialHandleFire(): Int`,
  `fun tutorialHandleCollapse(): Int` (`game/tutorial.c:152–187`, объявление
  `game/tutorial.h`) — все возвращают 0; KDoc каждой: часть
  `game/tutorial.c`, **заглушка** (D5): в C читает `data.tutorial1`
  (обучение первого пожара/обрушения); заглушка бессостоятельна —
  «туториал не вмешивается»; расхождение с нетронутым состоянием C
  (`extraFireRisk = 1`, `handleFire/Collapse = 1` при первом вызове)
  зафиксировано. Верификация: файл существует, 4 функции с пометкой
  заглушки.
- [x] 2.6 `city/Buildings.kt` (существующий файл): добавить
  `fun cityBuildingsGetTradeCenter(): Int` (заглушка 0 — «торгового
  центра нет») и `fun cityBuildingsSetTradeCenter(buildingId: Int)` (no-op)
  (`city/buildings.h:19–20`) — KDoc с пометкой **заглушка**, ссылкой на
  `city/buildings.c` и последствием (торговый центр не запоминается;
  `checkRomeAccess` каждый раз назначает текущий склад центром).
  Верификация: файл содержит обе функции, других изменений нет.
- [x] 2.7 `city/View.kt` (существующий файл): добавить
  `fun cityViewGoToGridOffset(gridOffset: Int)` (no-op, `city/view.h:45`) —
  KDoc с пометкой **заглушка**, ссылкой на `city/view.c` и последствием
  (камера не переводится на проблемную точку «города в ловушке»).
  Верификация: файл содержит функцию, других изменений нет.
- [x] 2.8 `map/Routing.kt` (существующий файл): добавить
  `fun mapRoutingCalculateDistances(x: Int, y: Int)` (no-op,
  `map/routing.h:13`) и `fun mapRoutingDeleteFirstWallOrAqueduct(x: Int,
  y: Int)` (no-op, `map/routing.h:19`) — KDoc с пометкой **заглушка**,
  ссылкой на `map/routing.c` и последствием (расстояния не пересчитываются,
  стены/акведуки не удаляются). Верификация: файл содержит обе функции,
  других изменений нет.
- [x] 2.9 `map/RoadAccess.kt` (существующий файл): добавить 4 функции
  (`map/road_access.h:14–18`, реализация `map/road_access.c:104,136,146,213`):
  `fun mapClosestRoadWithinRadius(x: Int, y: Int, size: Int, radius: Int,
  road: MapPoint): Int`, `fun mapClosestReachableRoadWithinRadius(x: Int,
  y: Int, size: Int, radius: Int, road: MapPoint): Int`,
  `fun mapRoadToLargestNetwork(x: Int, y: Int, size: Int, road: MapPoint):
  Int`, `fun mapRoadToLargestNetworkHippodrome(x: Int, y: Int, road:
  MapPoint): Int` — C-выходные `int *x_road, *y_road` → мутируемый
  `MapPoint` (D2); все возвращают 0 («дорога не найдена») — KDoc с пометкой
  **заглушка**, ссылкой на `map/road_access.c` и последствием (все дома в
  `checkRomeAccess` проходят ветку «дороги нет» → выселение и `UNDO` через
  5 тиков). Верификация: файл содержит 4 функции с пометкой заглушки,
  других изменений нет.
- [x] 2.10 `map/RoadNetwork.kt` (**новый файл**):
  `fun mapRoadNetworkGet(gridOffset: Int): Int` (`map/road_network.h:6`) —
  KDoc файла: часть `map/road_network.c`, **заглушка**: в C возвращает id
  дорожной сети клетки из реестра сетей; заглушка 0 — «сеть не найдена»;
  последствие: `roadNetworkId` зданий всегда 0. Верификация: файл
  существует, функция с пометкой заглушки.
- [x] 2.11 `map/Tiles.kt` (существующий файл): добавить
  `fun mapTilesUpdateAllEmptyLand()` (`map/tiles.h:23`) и
  `fun mapTilesUpdateAllMeadow()` (`map/tiles.h:26`) — no-op; KDoc с пометкой
  **заглушка**, ссылкой на `map/tiles.c` и последствием (голая земля и луг
  не перерисовываются после удаления стен/акведуков). Верификация: файл
  содержит обе функции, других изменений нет.

## 3. Конвертация

- [x] 3.1 Создать
  `src/main/kotlin/com/bsl90/exp/julius/building/Maintenance.kt` по скиллу
  `convert-c-to-kotlin`: полный перенос `maintenance.c` + `maintenance.h`
  в один файл в C-порядке (D8) — `private var fireSpreadDirection = 0`
  (D3), 5 публичных функций (`buildingMaintenanceUpdateFireDirection`,
  `buildingMaintenanceUpdateBurningRuins`,
  `buildingMaintenanceGetClosestBurningRuin`,
  `buildingMaintenanceCheckFireCollapse`,
  `buildingMaintenanceCheckRomeAccess`), 2 приватных хелпера
  (`collapseBuilding`, `fireBuilding`), data class
  `BuildingMaintenanceClosestBurningRuinResult(buildingId, distance)` (D1),
  обход списка горящих `0 until buildingListBurningSize()` (D9), house
  level через `subtypeHouseLevel` и `BuildingType.HOUSE_*.value` (D7),
  C-циклы `for (i in 1 until MAX_BUILDINGS)` / `for (i in 1..
  buildingGetHighestId())`; KDoc каждой функции и переменной со ссылками на
  C-строки. Верификация: файл содержит все 8 объявлений + data class,
  структура соответствует спеке `building-maintenance`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка без
  ошибок; при ошибках — исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/building/maintenance.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более нигде
  не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.