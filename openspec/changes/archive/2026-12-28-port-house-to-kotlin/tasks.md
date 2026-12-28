# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/building/house.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет — продолжаем;
  есть — стоп).
- [x] 1.2 Определить состояние `src/main/kotlin/com/bsl90/exp/julius/building/House.kt`:
  отсутствует / заглушка (KDoc «заглушка») / реализован. Верификация: файл
  прочитан, стратегия для группы 3 выбрана (отсутствует → создать; заглушка →
  переписать; реализован → проверить полноту по спеке `building-house`).

## 2. Зависимости и заглушки

- [x] 2.1 `map/Grid.kt` (существующий файл): добавить data class
  `GridSizeResult(val width: Int, val height: Int)` и заглушку
  `fun mapGridSize(): GridSizeResult = GridSizeResult(0, 0)` (`map/grid.c:92`,
  объявление `map/grid.h:48`) — KDoc с пометкой **заглушка**, ссылкой на C-функцию
  (читает `map_data.width/height`, `map_data` не портирован) и последствием
  (обход карты в `buildingHouseCheckForCorruption` не выполняется). Верификация:
  файл содержит `GridSizeResult` и `mapGridSize` с пометкой заглушки, других
  изменений в файле нет.

## 3. Конвертация

- [x] 3.1 Переписать `src/main/kotlin/com/bsl90/exp/julius/building/House.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `house.c` + `house.h` в один
  файл в C-порядке (D7) — 11 публичных функций (`buildingHouseChangeTo`,
  `buildingHouseChangeToVacantLot`, `buildingHouseMerge`,
  `buildingHouseCanExpand`, `buildingHouseExpandToLargeInsula/Villa/Palace`,
  `buildingHouseDevolveFromLargeInsula/Villa/Palace`,
  `buildingHouseCheckForCorruption`), 8 приватных хелперов (`createVacantLot`,
  `prepareForMerge`, `merge`, `houseImageGroup`, `createHouseTile`, `splitSize2`,
  `splitSize3`, `split`), таблицы `HOUSE_TILE_OFFSETS` / `HOUSE_IMAGE` /
  `EXPAND_DIRECTION_DELTA` (D3), `MergeData` + `mergeData` (D2), приватные
  house_level-константы (D4), доступ к `data.house!!` (D5),
  `subtypeHouseLevel = type.value - HOUSE_VACANT_LOT.value` (D6), `IntArray`
  в `createHouseTile` (D8); KDoc каждой функции, таблицы и переменной со
  ссылками на C-строки. Верификация: файл содержит все 19 объявлений, структура
  соответствует спеке `building-house`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка без
  ошибок; при ошибках — исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/building/house.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более нигде
  не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.