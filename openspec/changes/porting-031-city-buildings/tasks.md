# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/buildings.done` — если
  файл существует, прервать работу и сообщить пользователю (модуль уже
  обработан). Верификация: команда выполнена, результат зафиксирован (файла
  нет — продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Buildings.kt`: отсутствует /
  заглушка (KDoc «заглушка») / реализован. Верификация: файл прочитан,
  стратегия для группы 3 выбрана (ожидаемо: заглушка — 27 top-level no-op/
  zero-функций с пометкой «заглушка», 5 функций модуля отсутствуют →
  переписать целиком, D4).

## 2. Зависимости и заглушки

- [x] 2.1 Создать `src/main/kotlin/com/bsl90/exp/julius/city/DataPrivate.kt`
  (новый файл — заглушка C-модуля `city/data_private.c`, D1):
  `data class CityDataBuilding` — подструктура `building` из
  `city/data_private.h:26–53` (26 полей в C-порядке, camelCase, `Int` везде;
  `workingDockIds: IntArray(10)`; `mainNativeMeeting: MapPoint` с импортом
  `com.bsl90.exp.julius.map.MapPoint`); `data class CityData` с единственным
  полем `building: CityDataBuilding = CityDataBuilding()`; top-level
  `val cityData = CityData()`. KDoc файла и обоих классов — пометка
  **заглушка** (реальная инициализация `city_data_init` — `city/data.c`, не
  перенесена; дефолты полей = memset-0), ссылки на C-строки. Верификация:
  файл содержит три объявления, все 26 полей подструктуры на месте, других
  изменений в проекте нет.

## 3. Конвертация

- [x] 3.1 Переписать `src/main/kotlin/com/bsl90/exp/julius/city/Buildings.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `buildings.c` +
  `buildings.h` в один файл в C-порядке (D4) — все 32 публичные функции
  (`cityBuildingsHasSenate`, `cityBuildingsAddSenate`,
  `cityBuildingsRemoveSenate`, `cityBuildingsAddBarracks`,
  `cityBuildingsRemoveBarracks`, `cityBuildingsGetBarracks`,
  `cityBuildingsSetBarracks`, `cityBuildingsHasDistributionCenter`,
  `cityBuildingsAddDistributionCenter`,
  `cityBuildingsRemoveDistributionCenter`, `cityBuildingsGetTradeCenter`,
  `cityBuildingsSetTradeCenter`, `cityBuildingsHasHippodrome`,
  `cityBuildingsAddHippodrome`, `cityBuildingsRemoveHippodrome`,
  `cityBuildingsTriumphalArchAvailable`, `cityBuildingsBuildTriumphalArch`,
  `cityBuildingsEarnTriumphalArch`, `cityBuildingsAddDock`,
  `cityBuildingsRemoveDock`, `cityBuildingsResetDockWharfCounters`,
  `cityBuildingsAddWorkingWharf`, `cityBuildingsAddWorkingDock`,
  `cityBuildingsWorkingWharfs`, `cityBuildingsShipyardBoatsRequested`,
  `cityBuildingsHasWorkingDock`, `cityBuildingsGetWorkingDock`,
  `cityBuildingsMainNativeMeetingCenter`,
  `cityBuildingsSetMainNativeMeetingCenter`,
  `cityBuildingsIsMissionPostOperational`,
  `cityBuildingsSetMissionPostOperational`, `cityBuildingsUnknownValue`);
  top-level-формы с сохранением сигнатур 27 существующих заглушек (D3),
  состояние через `cityData.building.*` (`DataPrivate.kt`),
  `cityBuildingsMainNativeMeetingCenter(dst: MapPoint)` (D2), C-особенности
  сохранены и зафиксированы в KDoc (D5: сброс 8/10 ячеек, переполнение
  счётчика доков, `barracksPlaced` в `addBarracks`, общий счётчик
  `workingDocks`, сравнение арок, возврат `*_placed` как есть); KDoc каждой
  функции со ссылками на C-строки. Верификация: файл содержит все 32
  объявления, структура соответствует спеке `porting-031-city-buildings`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка без
  ошибок; при ошибках — исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/buildings.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более нигде
  не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.