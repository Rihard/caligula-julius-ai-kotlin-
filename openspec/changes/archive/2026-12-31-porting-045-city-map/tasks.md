# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/map.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Map.kt`: отсутствует / заглушка
  (KDoc «заглушка») / частичный порт / реализован. Верификация: чтение KDoc
  файла выполнено, состояние зафиксировано (ожидаемо: заглушка —
  `cityMapEntryPoint` и `cityMapExitPoint` помечены **заглушкой** (возврат
  `MapTile(0, 0, 0)`), остальные 9 публичных функций и 1 static-хелпер
  отсутствуют → переписывание, D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): глобал `cityData` — `city/DataPrivate.kt:1777`; подструктура
  `map` (`CityDataMap`: `entryPoint`, `exitPoint`, `entryFlag`, `exitFlag`,
  `largestRoadNetworks: Array<RoadNetwork>`) — `DataPrivate.kt:1408–1438`,
  поле `map` — `1758`; вложенный тип `RoadNetwork` (`id`, `size`) —
  `DataPrivate.kt:1431–1437`; тип `MapTile` (`x`, `y`, `gridOffset`) —
  `map/Point.kt:20`; `mapGridOffset` — `map/Grid.kt:111` (существующая
  заглушка, возврат 0 — не создаётся заново, D5). Ожидаемо: всё перечислено
  присутствует; отсутствующих зависимостей нет — новые заглушки не пишутся
  (D6). Верификация: каждая зависимость найдена в своём файле-владельце (имя
  и строка зафиксированы); список `#include` `map.c` (`city/data_private.h`,
  `map/grid.h`, `map/point.h` через `map.h`) сверен с фактическими
  зависимостями.

## 3. Конвертация

- [x] 3.1 Переписать `src/main/kotlin/com/bsl90/exp/julius/city/Map.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `city/map.c` +
  `city/map.h` в один файл в C-порядке (D1, D2) — KDoc файла-заголовка
  (включая последствие заглушки `mapGridOffset`, D5); 4 геттера
  `cityMapEntryPoint`/`cityMapExitPoint`/`cityMapEntryFlag`/`cityMapExitFlag`
  возвращают те же объекты `MapTile` из `cityData.map` — семантика C-указателя
  (D3); `private fun setTile(tile: MapTile, x: Int, y: Int): Int` —
  static-хелпер `map.c:26–33` (запись на месте + `mapGridOffset`, возврат
  offset); 4 сеттера (`cityMapSetEntryPoint`/`cityMapSetExitPoint` — `Unit`;
  `cityMapSetEntryFlag`/`cityMapSetExitFlag` — возврат offset);
  `cityMapRoadNetworkIndex` с C-quirk возврата 11 (D4.1);
  `cityMapClearLargestRoadNetworks` (сброс 10 записей);
  `cityMapAddToLargestRoadNetworks` — вставка со сдвигом `m = 9..n+1` и
  поведением «не вставил, если не больше всех» (D4.2); существующие
  `cityMapEntryPoint` и `cityMapExitPoint` заменяют заглушки под теми же
  именами (их вызывает `building/Maintenance.kt:387,470`); C-логика
  переносится дословно с пометками в KDoc (D4): KDoc на русском у каждой
  функции (C-имя, `@param`/`@return`, sentinel 11, «не вставил»).
  Верификация: файл содержит все 11 публичных функций и `setTile` в C-порядке
  `map.c:6–87`; ни одной пометки **заглушка** в KDoc функций модуля;
  структура соответствует спеке `porting-045-city-map`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `city/Map.kt` и потребителя
  `building/Maintenance.kt`); при ошибках — исправить и повторить до зелёной
  сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/map.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.