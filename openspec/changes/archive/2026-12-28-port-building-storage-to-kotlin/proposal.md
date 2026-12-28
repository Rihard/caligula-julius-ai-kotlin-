# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `building/storage.c` (+ `storage.h`) — реестр ячеек
хранилищ зданий (`MAX_STORAGES = 200`): static-таблица `data.storages` из
структур `data_storage` (`in_use`, `building_id`, `building_storage`),
создание/восстановление/удаление ячеек, чтение и мутация состояния
хранилища (флаг `empty_all`, циклические состояния ресурсов
`ACCEPTING`/`NOT_ACCEPTING`/`GETTING`, «не принимать ничего»), сброс
привязок к зданиям и побайтовая сериализация состояния. Kotlin-файл
`building/Storage.kt` **существует, но является заглушкой**: enum-константы
состояний и `data class BuildingStorage` перенесены из `.h`, но все четыре
функции (`buildingStorageDelete`, `buildingStorageCreate`,
`buildingStorageGet`) помечены в KDoc «**заглушка**» — таблица ячеек и
остальные семь функций модуля не перенесены. Маркера `storage.done` в
`original/src/building/` нет. Потребители уже есть: `Building.kt`
(`buildingDelete` — `buildingStorageDelete`), `ConstructionBuilding.kt`
(`b.storageId = buildingStorageCreate()` — сейчас всегда 0), `Granary.kt`
(семь вызовов `buildingStorageGet` — сейчас всегда дефолтное состояние
«принимают всё»). C-вызывающие `window/building/distribution.c`,
`game/file.c`, `game/file_io.c`, `game/undo.c`, `game/file_editor.c` ещё не
портированы.

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/building/Storage.kt`
  (заглушка → полный порт): `storage.c` + `storage.h` в одном файле —
  enum-константы состояний и `data class BuildingStorage` (остаются как
  есть), приватная структура ячейки `DataStorage` (`inUse`, `buildingId`,
  `storage`) и приватная таблица `storages` из 200 элементов (C-static),
  девять функций модуля в C-порядке: `buildingStorageClearAll`,
  `buildingStorageResetBuildingIds`, `buildingStorageCreate`,
  `buildingStorageRestore`, `buildingStorageDelete`, `buildingStorageGet`,
  `buildingStorageToggleEmptyAll`, `buildingStorageCycleResourceState`,
  `buildingStorageAcceptNone`, `buildingStorageSaveState`,
  `buildingStorageLoadState` — с KDoc-документацией каждого объявления.
- Маркер `original/src/building/storage.done` — пустой файл-маркер
  обработки (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `building-storage`: поведение модуля ячеек хранилищ зданий — static-
  таблица из 200 ячеек (`in_use`, `building_id`, `building_storage`),
  жизненный цикл ячейки (создание в первый свободный слот, восстановление
  после undo-разрушения, удаление), доступ к состоянию хранилища
  (`buildingStorageGet` — элемент таблицы, аналог C-указателя), мутации
  состояния (переключение `empty_all`, циклическая смена состояния
  ресурса, «не принимать ничего»), сброс привязок building_id к зданиям
  и побайтовая сериализация/десериализация всей таблицы в буфер.

### Modified Capabilities

Нет. Потребители (`building-core` — `buildingDelete` вызывает
`buildingStorageDelete`; `building-construction-building` —
`buildingStorageCreate`; `building-granary` — `buildingStorageGet`) только
вызывают функции модуля; после порта они получают реальные ячейки вместо
заглушек — это и есть цель порта, требования их спеков не меняются.

## Impact

- `src/main/kotlin/com/bsl90/exp/julius/building/Storage.kt` —
  переписывается (заглушка → полный порт, один файл).
- `original/src/building/storage.done` — новый пустой маркер.
- Зависимости, используемые как есть: `buildingGet`, `Building`
  (`state`, `type`, `storageId`), `MAX_BUILDINGS` (`building/Building.kt`),
  `BuildingState.UNUSED` (`building/BuildingState.kt`), `BuildingType`
  (`GRANARY`, `WAREHOUSE`; `building/Type.kt`), `RESOURCE_MAX`
  (`building/BuildingState.kt`), `RESOURCE_MIN` (`game/Resource.kt`),
  класс `Buffer` (`core/Buffer.kt` — `writeI32`/`readI32`/`writeU8`/
  `readU8`/`skip`). Новых файлов зависимостей и заглушек не требуется —
  все зависимости портированы.
- Наблюдаемое поведение потребителей меняется: `buildingStorageCreate`
  возвращает реальный id ячейки (было 0), `buildingStorageGet` — реальное
  состояние хранилища (было дефолтное «принимают всё»), `buildingDelete`
  освобождает ячейку.
- Тесты не пишутся — критерий приёмки: успешная компиляция.