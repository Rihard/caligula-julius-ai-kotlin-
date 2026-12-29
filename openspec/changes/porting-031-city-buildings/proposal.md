# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/buildings.c` (+ `buildings.h`) — реестр уникальных
городских зданий: регистрация/снятие сената, казарм, распределительного
центра, ипподрома, дока, торговый центр, счётчики триумфальных арок,
работающих причалов и доков, флаг работающего миссионерского поста и центр
туземного собрания. Kotlin-файл `city/Buildings.kt` существует, но целиком
состоит из заглушек: перенесены 27 из 32 функций модуля (все — no-op или
возврат 0), 5 функций отсутствуют вовсе (`cityBuildingsEarnTriumphalArch`,
`cityBuildingsWorkingWharfs`, `cityBuildingsShipyardBoatsRequested`,
`cityBuildingsMainNativeMeetingCenter`,
`cityBuildingsSetMainNativeMeetingCenter`). Заглушки уже зовёт портированный
код модуля `building` (`Building.kt`, `ConstructionBuilding.kt`,
`Construction.kt`, `Count.kt`, `Dock.kt`, `Barracks.kt`, `Warehouse.kt`,
`Menu.kt`, `Figure.kt`, `Maintenance.kt`) — регистрация уникальных зданий,
подбор дока и счётчики причалов не работают. Маркера `buildings.done` в
`original/src/city/` нет.

Вторая причина: `buildings.c` — **первый модуль, читающий и пишущий
`city_data`** (глобальная структура `city_data_t` из
`city/data_private.h`, определение — `city/data_private.c`). Подсекция
`city_data.building` — единственное состояние, которое нужно модулю; в
Kotlin `city_data` отсутствует, поэтому нужен файл-заглушка владельца.

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/city/Buildings.kt`
  (сейчас заглушка): полный порт `buildings.c` + `buildings.h` в одном файле
  — все 32 публичные функции (`cityBuildingsHasSenate`,
  `cityBuildingsAddSenate`, `cityBuildingsRemoveSenate`,
  `cityBuildingsAddBarracks`, `cityBuildingsRemoveBarracks`,
  `cityBuildingsGetBarracks`, `cityBuildingsSetBarracks`,
  `cityBuildingsHasDistributionCenter`,
  `cityBuildingsAddDistributionCenter`,
  `cityBuildingsRemoveDistributionCenter`, `cityBuildingsGetTradeCenter`,
  `cityBuildingsSetTradeCenter`, `cityBuildingsHasHippodrome`,
  `cityBuildingsAddHippodrome`, `cityBuildingsRemoveHippodrome`,
  `cityBuildingsTriumphalArchAvailable`, `cityBuildingsEarnTriumphalArch`,
  `cityBuildingsBuildTriumphalArch`, `cityBuildingsAddDock`,
  `cityBuildingsRemoveDock`, `cityBuildingsResetDockWharfCounters`,
  `cityBuildingsAddWorkingWharf`, `cityBuildingsAddWorkingDock`,
  `cityBuildingsWorkingWharfs`, `cityBuildingsShipyardBoatsRequested`,
  `cityBuildingsHasWorkingDock`, `cityBuildingsGetWorkingDock`,
  `cityBuildingsMainNativeMeetingCenter`,
  `cityBuildingsSetMainNativeMeetingCenter`,
  `cityBuildingsIsMissionPostOperational`,
  `cityBuildingsSetMissionPostOperational`, `cityBuildingsUnknownValue`) —
  с KDoc-документацией каждой функции. Сигнатуры 27 существующих заглушек
  сохраняются (вызывающий код `building/*` не меняется); 5 функций добавляются
  новыми.
- Новый файл-заглушка `src/main/kotlin/com/bsl90/exp/julius/city/DataPrivate.kt`
  (C-модуль `city/data_private.c` — определение глобальной `city_data`):
  `data class CityDataBuilding` (подсекция `building` из
  `city/data_private.h:26–53`, 26 полей) и минимальный `data class CityData`
  (только поле `building` — остальные подструктуры `city_data_t` добавятся при
  порте соответствующих модулей) + глобальный экземпляр `cityData`. Явная
  пометка **заглушка** в KDoc: реальная инициализация — `city/data.c`
  (`city_data_init`), не перенесён.
- Маркер `original/src/city/buildings.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-031-city-buildings`: поведение модуля городских зданий —
  регистрация и снятие уникальных зданий (сенат, казармы, распределительный
  центр, ипподром, док) с координатами и grid offset, идентификаторы казарм и
  торгового центра, счётчик доступных/построенных триумфальных арок, счётчики
  работающих причалов и доков (с массивом id доков), флаг работающего
  миссионерского поста, координаты центра туземного собрания и значение
  `unknown_value` — всё поверх состояния `city_data.building`.

### Modified Capabilities

Нет. `city/Buildings.kt` не покрыт существующей спекой (все 30 спек — модули
`building/*` и `spec-naming`). Вызывающий код `building/*` не меняется:
сигнатуры 27 существующих заглушек сохраняются, 5 новых функций пока не
вызываются из Kotlin.

## Impact

- **Новые файлы:** `src/main/kotlin/com/bsl90/exp/julius/city/DataPrivate.kt`
  (заглушка `city/data_private.c`), `original/src/city/buildings.done`.
- **Изменяемые файлы:** `src/main/kotlin/com/bsl90/exp/julius/city/Buildings.kt`
  (переписывается с заглушки).
- **Зависимости, уже доступные:** `Building` (`id`, `x`, `y`, `gridOffset` —
  `building/Building.kt`); `MapPoint` (`x`, `y` — `map/Point.kt`, для поля
  `main_native_meeting`).
- **Зависимость-заглушка:** `city_data.building` — создаётся в
  `city/DataPrivate.kt` (единственная зависимость модуля; других вызовов
  функций из `buildings.c`/`buildings.h` нет — модуль сам по себе лист
  зависимостей).
- **Вызывающий код:** `building/Building.kt`, `building/ConstructionBuilding.kt`,
  `building/Construction.kt`, `building/Count.kt`, `building/Dock.kt`,
  `building/Barracks.kt`, `building/Warehouse.kt`, `building/Menu.kt`,
  `building/Figure.kt`, `building/Maintenance.kt` — зовут 27 существующих
  функций-заглушек; сигнатуры сохраняются, правок не требуют. C-вызывающие
  модули 5 новых функций (`city/military.c`, `window/resource_settings.c`,
  `window/building/industry.c`, `figure/formation_enemy.c`, `map/natives.c`)
  ещё не портированы — Kotlin-вызывающих кода для них пока нет.
- **Тесты:** не пишутся; критерий приёмки — успешная компиляция (`mvn compile`
  или эквивалент).
- **Ограничение:** оригинальный C-код не модифицируется, кроме создания
  `.done`-маркера.