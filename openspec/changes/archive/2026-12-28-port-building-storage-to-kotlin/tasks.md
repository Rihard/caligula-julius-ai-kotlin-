# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/building/storage.done` — если
  файл существует, прервать работу и сообщить пользователю (модуль уже
  обработан). Верификация: команда выполнена, результат зафиксирован (файла
  нет — продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/building/Storage.kt`: отсутствует /
  заглушка (KDoc «заглушка») / реализован. Верификация: файл прочитан,
  стратегия для группы 3 выбрана (ожидаемо: заглушка — константы состояний и
  `data class BuildingStorage` перенесены из `.h`, но `buildingStorageDelete`/
  `buildingStorageCreate`/`buildingStorageGet` помечены «**заглушка**» →
  переписать, D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить зависимости модуля: `building_get` → `buildingGet`,
  `Building` (`state`, `type`, `storageId`), `MAX_BUILDINGS`
  (`building/Building.kt`); `BUILDING_STATE_UNUSED` → `BuildingState.UNUSED`,
  `RESOURCE_MAX` (`building/BuildingState.kt`); `BUILDING_GRANARY`/
  `BUILDING_WAREHOUSE` → `BuildingType.GRANARY`/`WAREHOUSE`
  (`building/Type.kt`); `RESOURCE_MIN` (`game/Resource.kt`); `buffer` →
  класс `Buffer` с `writeI32`/`readI32`/`writeU8`/`readU8`/`skip`
  (`core/Buffer.kt`); `building_storage_create` — свой же модуль (D2-контекст
  design.md). Ожидание: все зависимости портированы, новых файлов зависимостей
  и заглушек не требуется. Верификация: каждый символ найден в указанном
  файле (`grep`); список зависимостей `storage.c`/`storage.h` сверен с
  импортами — ни одного нового файла не создано.

## 3. Конвертация

- [x] 3.1 Переписать
  `src/main/kotlin/com/bsl90/exp/julius/building/Storage.kt` по скиллу
  `convert-c-to-kotlin`: полный перенос `storage.c` + `storage.h` в один файл
  в C-порядке (D4) — KDoc-шапка файла → константы состояний
  `BUILDING_STORAGE_STATE_ACCEPTING/NOT_ACCEPTING/GETTING` (оставить как
  есть, D1) → `data class BuildingStorage` (оставить как есть: `emptyAll:
  Int`, `resourceState: IntArray`, нулевые дефолты, D1) → `private data class
  DataStorage` (`inUse`, `buildingId`, `storage`) + `private object
  StorageData` с таблицей из 200 ячеек (`MAX_STORAGES = 200`, C
  `storage.c:7–17`, D2) → публичные функции в порядке `.c`:
  `buildingStorageClearAll` (memset всей таблицы), `buildingStorageResetBuildingIds`
  (сброс `buildingId` у ячеек 1..199 + перепривязка зданий `GRANARY`/
  `WAREHOUSE`, ветка corrupt → `buildingStorageCreate()`, C `storage.c:24–46`),
  `buildingStorageCreate` (первый свободный слот 1..199, иначе 0),
  `buildingStorageRestore` (занята → 0, иначе `inUse = 1`, вернуть id),
  `buildingStorageDelete` (`inUse = 0`), `buildingStorageGet` (возврат
  элемента таблицы, не копии, D3), `buildingStorageToggleEmptyAll`
  (`1 − emptyAll`), `buildingStorageCycleResourceState` (цикл
  `ACCEPTING → NOT_ACCEPTING → GETTING → ACCEPTING`),
  `buildingStorageAcceptNone` (`RESOURCE_MIN..RESOURCE_MAX − 1` →
  `NOT_ACCEPTING`), `buildingStorageSaveState`/`buildingStorageLoadState`
  (дословная байтовая раскладка `storage.c:104–132`, методы `Buffer`,
  цикл по всем 200 ячейкам включая слот 0, примечание про дефект
  `Buffer.checkSize` в KDoc, D5) — с KDoc каждого объявления: C-имя, ссылка
  на строки C, `@param`/`@return`, примечание про `IndexOutOfBoundsException`
  в `buildingStorageGet` (D3/D4). Верификация: файл содержит все объявления
  (3 константы, 2 data class, 1 `private object`, 11 публичных функций),
  последовательность `buffer_write_*`/`buffer_skip` в save/load построчно
  сверена с `storage.c:104–132`, структура соответствует спеке
  `building-storage`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок; при ошибках — исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/building/storage.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.