# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `building/menu.c` (+ `menu.h`) — логика меню строительства:
таблица `MENU_BUILDING_TYPE` (18 подменю × 30 слотов), состояние включённости
каждого пункта (`menu_enabled`), пересчёт доступности пунктов при каждом
обновлении (`building_menu_update` — с учётом tutorial-режима, сценарных
ограничений `scenario_building_allowed`, доступности ресурсов империи и
настройки циклических храмов) и запросы меню: количество пунктов
(`building_menu_count_items`), следующий включённый пункт
(`building_menu_next_index`), тип пункта (`building_menu_type`), подменю типа
(`building_menu_for_type`), включённость типа (`building_menu_is_enabled`) и
флаг изменения (`building_menu_has_changed`). Kotlin-файл `building/Menu.kt`
**существует, но является заглушкой** (единственная функция
`buildingMenuUpdate` пустая — KDoc помечен «заглушка»), маркера `menu.done` в
`original/src/building/` нет. Вызывающий код уже есть:
`buildingMenuUpdate` вызывается из `building/ConstructionBuilding.kt:542`
(ветка `TRIUMPHAL_ARCH`); остальные C-вызывающие модули (`window/build_menu.c`,
`game/file.c`, `game/tutorial.c`, `city/military.c`, `window/city.c`,
`window/empire.c`) ещё не портированы.

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/building/Menu.kt`
  (заглушка → полный порт): `menu.c` + `menu.h` в одном файле — enum
  `BuildMenuGroup` (18 групп из `menu.h`), константа `BUILD_MENU_ITEM_MAX = 30`,
  таблица `MENU_BUILDING_TYPE` (18×30), состояние `menuEnabled` (18×30) и флаг
  `changed`, 8 публичных функций (`buildingMenuEnableAll`,
  `buildingMenuUpdate`, `buildingMenuCountItems`, `buildingMenuNextIndex`,
  `buildingMenuType`, `buildingMenuForType`, `buildingMenuIsEnabled`,
  `buildingMenuHasChanged`) и 12 приватных static-хелперов
  (`enableHouse`, `enableClear`, `enableCyclingTemplesIfAllowed`,
  `enableIfAllowed`, `disableRaw`, `disableFinished`, `enableNormal`,
  `enableTutorial1Start`, `enableTutorial1AfterFire`,
  `enableTutorial1AfterCollapse`, `enableTutorial2Start`,
  `enableTutorial2UpTo250`, `enableTutorial2UpTo450`,
  `enableTutorial2After450`, `disableResources`) — с KDoc-документацией каждого
  объявления.
- `building/Type.kt` (существующий файл): добавить три недостающих значения
  enum `BuildingType` — `MENU_FARMS(2)`, `MENU_RAW_MATERIALS(3)`,
  `MENU_WORKSHOPS(4)` (`building/type.h:14–16`) — они используются таблицей
  `MENU_BUILDING_TYPE` и `enableNormal`.
- `core/Config.kt` (существующий файл): добавить константу
  `CONFIG_UI_ALLOW_CYCLING_TEMPLES = 11` (`core/config.h:18`).
- `city/Buildings.kt` (существующий файл): добавить заглушку
  `cityBuildingsTriumphalArchAvailable()` (`city/buildings.h:26`).
- `empire/City.kt` (существующий файл): добавить заглушку
  `empireCanProduceResourcePotentially(resource)` (`empire/city.h:36`).
- `game/Tutorial.kt` (существующий файл): добавить enum `TutorialBuildButtons`
  (`game/tutorial.h:12–21`) и заглушку `tutorialGetBuildButtons()`
  (`game/tutorial.h:27`).
- `scenario/Building.kt` (**новый файл**): заглушка
  `scenarioBuildingAllowed(buildingType)` (`scenario/building.h:4`).
- Маркер `original/src/building/menu.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `building-menu`: поведение модуля меню строительства — статическая таблица
  пунктов меню (18 подменю × 30 слотов, C-порядок и терминаторы), пересчёт
  включённости пунктов при `buildingMenuUpdate` (подменю 0–11 всегда
  пересчитываются с нуля; tutorial-режимы TUT1/TUT2 открывают ограниченные
  наборы; обычный режим — дом/расчистка/сценарно-разрешённые типы;
  циклические храмы по настройке; отключение ферм и мастерских при
  недоступности сырья/готовой продукции), запросы меню (количество включённых
  пунктов, следующий включённый пункт с остановкой на терминаторе, тип пункта,
  подменю по типу, включённость по типу) и одноразовый флаг изменения
  (`buildingMenuHasChanged` сбрасывает флаг при чтении).

### Modified Capabilities

Нет. `building-core` (реестр зданий) и `building-construction-building`
(вызывающий код `buildingMenuUpdate` в ветке `TRIUMPHAL_ARCH`) только
вызывают функции меню. Добавление трёх значений в enum `BuildingType` и
константы/заглушки зависимостей — реализационные дополнения, не меняющие
требований существующих спеков.

## Impact

- `src/main/kotlin/com/bsl90/exp/julius/building/Menu.kt` — переписывается
  (заглушка → полный порт, один файл).
- `src/main/kotlin/com/bsl90/exp/julius/building/Type.kt` — три новых значения
  enum `BuildingType` (`MENU_FARMS`, `MENU_RAW_MATERIALS`, `MENU_WORKSHOPS`).
- `src/main/kotlin/com/bsl90/exp/julius/core/Config.kt` — одна константа.
- `src/main/kotlin/com/bsl90/exp/julius/city/Buildings.kt` — одна заглушка.
- `src/main/kotlin/com/bsl90/exp/julius/empire/City.kt` — одна заглушка.
- `src/main/kotlin/com/bsl90/exp/julius/game/Tutorial.kt` — enum + заглушка.
- `src/main/kotlin/com/bsl90/exp/julius/scenario/Building.kt` — новый файл
  (заглушка).
- `original/src/building/menu.done` — новый пустой маркер.
- Зависимости, используемые как есть: `empireCanProduceResource`
  (`empire/City.kt:47`, заглушка), `configGet` (`core/Config.kt:41`,
  заглушка), enum `ResourceType` (`city/Resource.kt`, все значения
  `RESOURCE_*` уже перенесены), enum `BuildingType` (`building/Type.kt`).
- Тесты не пишутся — критерий приёмки: успешная компиляция.