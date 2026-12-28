# Proposal

## Why

Одиннадцатый модуль конвертации исходного кода игры Julius (C, папка `original/`) на Kotlin. Модуль подсчёта зданий — `original/src/building/count.c` (397 строк) + `count.h` (7 публичных функций) — владеет файловыми счётчиками зданий по типам и добывающих зданий по ресурсам: функция `building_count_update` проходит по всем зданиям города, пересчитывает счётчики с особой обработкой (развлекательные площадки, казармы, госпиталь, вода, индустрия, причалы/доки), чистит immigrant-фигуры, считает шоу развлечений и ограничивает ипподром; геттеры отдают счётчики; `save_state`/`load_state` сериализуют их в 6 буферов (industry, culture1–3, military, support) — вызываются из `game/file_io.c` (ещё не портирован). Счётчики — источник данных для проверок уникальности (казармы, ипподром, сенат) и предупреждений о сырье (`building/construction_building.c`, `building/construction_warning.c` — портированы и уже вызывают заглушки). В Kotlin файл `building/Count.kt` уже есть, но это **заглушка** (2 функции — `buildingCountTotal`, `buildingCountIndustryActive` — с KDoc «реализация `building/count.c` ещё не перенесена») — случай требования 2 задачи: переписать. Плюс в `building/Building.kt:1072` живёт третья заглушка модуля — `buildingCountActive` (C-владелец — `count.c`) — её место в `Count.kt`. Значит, задача — небольшой перенос с заглушками зависимостей в 3 файлах (4 функции + 1 поле + 3 члена enum/константы).

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/building/Count.kt` (сейчас заглушка): перенести 7 публичных функций (`buildingCountUpdate`, `buildingCountActive`, `buildingCountTotal`, `buildingCountIndustryActive`, `buildingCountIndustryTotal`, `buildingCountSaveState`, `buildingCountLoadState`) и 4 статических хелпера (`clearCounters`, `increaseCount`, `increaseIndustryCount`, `limitHippodrome`) из `original/src/building/count.c`/`.h` в один Kotlin-файл (содержимое `.c` и `.h` — в одном файле), по методологии скилла `convert-c-to-kotlin`. Файл существует как заглушка → переписывается целиком (требование 2 задачи).
- Типы и состояние: C `struct record` → `private data class CountRecord` (`active`, `total`); C `static struct { ... } data` → `private object CountData` с двумя массивами: `buildings` (`BUILDING_TYPE_MAX` = 115 записей) и `industry` (`RESOURCE_MAX` = 16 записей); `buildingCountActive` переезжает из `Building.kt` (заглушка) в `Count.kt` (реализация) — C-владелец модуля `count.c`, правило «один C-модуль — один Kotlin-файл».
- Добавить члены enum/константы: `building/Type.kt` — `SENATE_1_UNUSED(84)`, `FORUM_2_UNUSED(87)` (из `original/src/building/type.h:97,100` — ветки default-обработки `building_count_update`) и `BUILDING_TYPE_MAX(115)` (`type.h:129` — размер массива счётчиков). Значения сверены с C.
- Расширить `figure/Figure.kt`: поле `destinationBuildingId` у data class `Figure` (C `short destination_building_id` из `figure/figure.h:78`; нужно для проверки immigrant-фигур в `buildingCountUpdate`; KDoc класса уже обещает добавление полей по мере переноса).
- Добавить заглушки зависимостей (6 функций в 2 файлах; все — **заглушки** до переноса соответствующих C-модулей; один C-модуль — один Kotlin-файл):
  - `city/Buildings.kt` — `cityBuildingsSetBarracks(buildingId)`, `cityBuildingsResetDockWharfCounters()`, `cityBuildingsAddWorkingWharf(needsFishingBoat)`, `cityBuildingsAddWorkingDock(buildingId)` (C `city/buildings.c`, сигнатуры `city/buildings.h:13,33–35`);
  - `city/Health.kt` (новый файл) — `cityHealthResetHospitalWorkers()`, `cityHealthAddHospitalWorkers(amount)` (C `city/health.c`, сигнатуры `city/health.h:9,11`).
- Убрать заглушку `buildingCountActive` из `building/Building.kt` (переезжает реализацией в `Count.kt`; вызывающий код — `ConstructionWarning.kt` — не меняется: тот же пакет, та же сигнатура).
- Уже есть в Kotlin и используется как есть: `buildingGet` (`Building.kt:652`, реальный порт), `figureGet` (`Figure.kt:67`, существующая заглушка), `Buffer.writeI32/readI32` (`core/Buffer.kt:29/40`), enum `BuildingType` (все типы, кроме двух новых), enum `ResourceType` (все 15 ресурсов), `RESOURCE_MAX(16)` (`BuildingState.kt:40`), `MAX_BUILDINGS` (`Building.kt:60`), `BuildingState.IN_USE`, `FIGURE_STATE_ALIVE` (`figure/Actions.kt`); поля `Building`: `state`, `houseSize`, `type`, `numWorkers`, `hasWaterAccess`, `immigrantFigureId`, `data.industry.fishingBoatId`, `data.entertainment.days1/days2/numShows`.
- Хорошая KDoc-документация каждой функции, класса и переменной.
- Проверка компиляции (`mvn compile`) как единственная проверка корректности — тесты на этом этапе не пишутся.
- Маркер обработки: пустой файл `original/src/building/count.done` рядом с C-исходником. Если маркер уже существует — задача прерывается с сообщением (проверено: сейчас его нет).

## Capabilities

### New Capabilities

- `building-count`: подсчёт зданий — файловые счётчики зданий по типам и добывающих зданий по ресурсам; пересчёт по городу (`buildingCountUpdate`) с особой обработкой типов (развлекательные площадки, казармы, госпиталь, вода, индустрия, причалы/доки), очистка immigrant-фигур, подсчёт шоу, ограничение ипподрома; геттеры счётчиков; сериализация/десериализация в 6 буферов (industry, culture1–3, military, support).

### Modified Capabilities

<!-- Нет: в openspec/specs/ пока building-animation, building-barracks, building-clone,
     building-construction-building, building-construction-clear, building-construction-routed,
     building-core, building-state-serialization. Единственные упоминания buildingCount* —
     в сценариях building-barracks (buildingCountActive(BARRACKS)) и building-construction-building
     (buildingCountTotal(BARRACKS)) как у зависимостей; сигнатуры и места вызова не меняются
     (buildingCountActive переезжает из Building.kt в Count.kt с той же сигнатурой,
     buildingCountTotal/buildingCountIndustryActive сохраняют сигнатуры заглушек),
     меняется только их реализация. Требование ни одной из спеков не меняется. -->

## Impact

- Код: переписанный `building/Count.kt` в `src/main/kotlin/com/bsl90/exp/julius/building/`; расширение `building/Type.kt` (+2 члена enum, +1 константа), `figure/Figure.kt` (+1 поле), `city/Buildings.kt` (+4 функции); удаление заглушки `buildingCountActive` из `building/Building.kt`; новый файл-заглушка `city/Health.kt` (первый файл модуля `city/health.c`).
- Оригинальный код: только новый пустой файл-маркер `original/src/building/count.done` (единственное изменение в `original/`).
- Зависимости: нет новых; сборка Maven (`pom.xml`), Kotlin.
- Вызывающий код: `building/ConstructionBuilding.kt:705` и `building/Construction.kt:1077` (`buildingCountTotal`), `building/ConstructionWarning.kt` (`buildingCountActive` ×6, `buildingCountIndustryActive` ×5) — сигнатуры сохраняются, вызывающий код не меняется; поведение меняется с «всегда 0» на реальные счётчики после `buildingCountUpdate`. `buildingCountSaveState`/`buildingCountLoadState` пока никем не вызываются (C-потребитель `game/file_io.c` не портирован).
- Процесс: одиннадцатый модуль конвертации после `animation`, `barracks`, `building_state`, `building`, `clone`, `construction_building`, `construction_clear`, `construction_routed` (архивные changes), `construction_warning` (change `convert-building-construction-warning`) и `construction` (change `convert-building-construction`, готов к архивации).