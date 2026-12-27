# Design

## Context

Модуль `original/src/building/count.c` (397 строк) + `count.h` (7 публичных функций) — одиннадцатый модуль конвертации C → Kotlin после `animation`, `barracks`, `building_state`, `building`, `clone`, `construction_building`, `construction_clear`, `construction_routed` (архивные changes), `construction_warning` (change `convert-building-construction-warning`) и `construction` (change `convert-building-construction`). Методология переноса задана скиллом `convert-c-to-kotlin` (`.agents/skills/convert-c-to-kotlin/`): type-mapping, module-conventions, stubs-and-markers. Сборка — Maven (`pom.xml`), Kotlin JVM. Мотивация — см. proposal.md.

Состояние зависимостей на момент планирования (проверено по коду, не по документации):

- **Уже есть в Kotlin (реальные порты):** `buildingGet` (`Building.kt:652`), `Buffer.writeI32/readI32` (`core/Buffer.kt:29/40`), `RESOURCE_MAX(16)` (`BuildingState.kt:40`), `MAX_BUILDINGS(2000)` (`Building.kt:60`), `BuildingState.IN_USE`, `FIGURE_STATE_ALIVE` (`figure/Actions.kt`); enum `BuildingType` (все типы модуля, кроме `SENATE_1_UNUSED`/`FORUM_2_UNUSED`), enum `ResourceType` (все 15 ресурсов + `NONE`); поля `Building`: `state`, `houseSize`, `type`, `numWorkers`, `hasWaterAccess`, `immigrantFigureId`, `data.industry.fishingBoatId` (`Building.kt:411`), `data.entertainment` (`EntertainmentData?`: `days1`, `days2`, `numShows` — `Building.kt:415–429`).
- **Уже есть в Kotlin (существующие заглушки, используются как есть):** `figureGet` (`Figure.kt:67` — возвращает новый `Figure()` со `state = 0`); `buildingCountTotal` (`Count.kt:26`) и `buildingCountIndustryActive` (`Count.kt:45`) — заглушки самого модуля, переезжают реализациями в переписанный `Count.kt` с теми же сигнатурами.
- **Нет (6 функций в 2 файлах):** `cityBuildingsSetBarracks` (`city/buildings.h:13`), `cityBuildingsResetDockWharfCounters`/`cityBuildingsAddWorkingWharf`/`cityBuildingsAddWorkingDock` (`city/buildings.h:33–35`), `cityHealthResetHospitalWorkers`/`cityHealthAddHospitalWorkers` (`city/health.h:9,11`).
- **Нет (константы/члены enum):** `SENATE_1_UNUSED(84)`, `FORUM_2_UNUSED(87)` (`building/type.h:97,100`), `BUILDING_TYPE_MAX(115)` (`building/type.h:129`).
- **Нет (типы):** у data class `Figure` (`figure/Figure.kt`) нет поля `destinationBuildingId` (C `short destination_building_id` из `figure/figure.h:78`; KDoc класса уже обещает добавление полей по мере переноса).
- **Маркер:** `original/src/building/count.done` отсутствует — конвертация не прерывается (требование 8 задачи).
- **`Count.kt`** существует как **заглушка** (2 функции — `buildingCountTotal`, `buildingCountIndustryActive` — с KDoc «реализация `building/count.c` ещё не перенесена») — случай требования 2 задачи: переписать целиком. Третья функция модуля — `buildingCountActive` — лежит заглушкой в `Building.kt:1072` (добавлена при переносе `construction_warning` как зависимость). Вызывающий код: `ConstructionBuilding.kt:705` и `Construction.kt:1077` (`buildingCountTotal`), `ConstructionWarning.kt` (`buildingCountActive` ×6, `buildingCountIndustryActive` ×5) — сигнатуры сохраняются, вызывающий код не меняется.

## Goals / Non-Goals

**Goals:**

- Семантически точный перенос 7 публичных функций и 4 статических хелперов с сохранением порядка ветвей switch, порядка вызовов, magic number (`BUILDING_TYPE_MAX` = 115, `RESOURCE_MAX` = 16, лимит ипподрома 1, цикл с `i = 1`) и побочных эффектов оригинала (сброс immigrant-фигур, счётчики шоу, счётчики причалов/доков/госпиталя).
- Заглушки зависимостей (6 функций в 2 файлах) и недостающие члены enum/константы (3) и поле (`Figure.destinationBuildingId`) — ровно тем объёмом, который требует count.c.
- Переезд `buildingCountActive` из `Building.kt` в `Count.kt` (C-владелец — `count.c`).
- Компилируемый проект + маркер `count.done`.

**Non-Goals:**

- Тесты (достаточно успешной компиляции — явное требование задачи).
- Реализация C-модулей-зависимостей (`city/buildings.c`, `city/health.c`, `figure/figure.c`) — только функции-заглушки.
- Перенос `game/file_io.c` (единственный потребитель `save_state`/`load_state`) — публичные API сериализации пока никем не вызываются.
- Изменения C-кода в `original/` (кроме пустого файла-маркера).
- Полное портирование enum `building_type` (добавляются только 2 недостающих значения + константа `BUILDING_TYPE_MAX`).

## Decisions

1. **Один Kotlin-файл `Count.kt` — переписывается целиком.** Файл существует как заглушка (требование 2 задачи). `.c` и `.h` → один `Count.kt` в пакете `com.bsl90.exp.julius.building` (требование 5 задачи): 7 публичных функций — public top-level fun; 4 хелпера (`clearCounters`, `increaseCount`, `increaseIndustryCount`, `limitHippodrome`) — private top-level fun (аналог `static` в C). Порядок объявлений — как в C-файле: типы, состояние, хелперы в порядке C, затем публичные функции в порядке C.
   - Альтернатива: object-неймспейс. Отклонена: конвенция проекта — top-level функции (прецедент `ConstructionBuilding.kt`, `ConstructionWarning.kt`).
2. **C `struct record` → `private data class CountRecord`** (`var active: Int = 0`, `var total: Int = 0` — дефолты = memset-0). C `static struct { ... } data` (два вложенных массива) → `private object CountData` (конвенция module-conventions: «несколько связанных static-полей → private object») с полями `buildings: Array<CountRecord>` (размер `BUILDING_TYPE_MAX`) и `industry: Array<CountRecord>` (размер `RESOURCE_MAX`). C `clear_counters` (memset) → `CountData`-хелпер или сброс массивов в `clearCounters()`.
   - Альтернатива: два плоских `IntArray` для active/total. Отклонена: вложенный struct в C читается как `data.buildings[type].total` — data class сохраняет и структуру, и читаемость.
3. **`BUILDING_TYPE_MAX(115)` → `const val` в `building/Type.kt`.** C-владелец — `building/type.h:129` (enum `building_type`); файл-владелец enum — `Type.kt`. Размер массива счётчиков — это свойство enum, а не модуля count.
   - Альтернатива: `BuildingType.entries.size`. Отклонена: enum неполный (113 членов из 115 значений C); константа 115 фиксирует C-размер явно, как в `BuildingState.kt` (`RESOURCE_MAX`).
4. **`buildingCountActive` переезжает из `Building.kt` в `Count.kt`.** C-владелец функции — `building/count.c` (`building_count_active`); правило «один C-модуль — один Kotlin-файл» (жёсткое правило 3 скилла). Заглушка в `Building.kt:1072` удалена, реализация — в переписанном `Count.kt`. Тот же пакет `com.bsl90.exp.julius.building` — вызывающий код (`ConstructionWarning.kt`) не меняется.
   - Альтернатива: оставить заглушку в `Building.kt` и не дублировать. Отклонена: конфликт объявлений (два `buildingCountActive` в одном пакете) и нарушение правила владельца файла.
   - Порядок тасок: удаление заглушки из `Building.kt` — до переписывания `Count.kt` (промежуточное состояние не компилируется, но компиляция проверяется один раз в конце — как в предыдущих change).
5. **`Figure.destinationBuildingId` — additive-поле в `figure/Figure.kt`.** C `short destination_building_id` (`figure/figure.h:78`) → `var destinationBuildingId: Int = 0` (правило «Int везде», сужение не эмулируется). KDoc класса уже обещает добавление полей по мере переноса. Поле нужно `buildingCountUpdate` для проверки immigrant-фигур.
   - Альтернатива: поле внутри `Count.kt`. Отклонена: C-владелец типа — `figure/figure.h`; файл-владелец — `Figure.kt` (прецедент: поля `x`/`y` добавлены туда же при переносе `construction`).
6. **Заглушки зависимостей — по одному файлу на C-модуль (правило stubs-and-markers), 2 файла:**
   - `city/Buildings.kt` (существующий, дополняется на месте) — 4 функции: `cityBuildingsSetBarracks(buildingId: Int)` (C `city/buildings.c:56`, пишет id казармы в `city_data.building.barracks_building_id`), `cityBuildingsResetDockWharfCounters()` (`buildings.c:137`, обнуляет счётчики работающих причалов/доков), `cityBuildingsAddWorkingWharf(needsFishingBoat: Int)` (`buildings.c:147`, ++счётчик причалов, при флаге ++счётчик запрошенных лодок), `cityBuildingsAddWorkingDock(buildingId: Int)` (`buildings.c:155`, пишет id дока в массив работающих, лимит 10).
   - `city/Health.kt` (новый файл — первый файл модуля `city/health.c`) — 2 функции: `cityHealthResetHospitalWorkers()` (`health.c:140`, обнуляет счётчик работников госпиталя), `cityHealthAddHospitalWorkers(amount: Int)` (`health.c:145`, ++счётчик).
   - Каждая заглушка — с KDoc: слово **заглушка**, имя C-файла реальной реализации, что делает C, последствия (см. риск 1).
   - Альтернатива: положить все заглушки в `Count.kt` рядом с потребителем. Отклонена: конвенция — заглушка живёт в файле своего C-модуля (прецеденты `ConstructionBuilding.kt`, `ConstructionWarning.kt`).
7. **Возвращаемые значения/тела заглушек — «нетронутое состояние города»:**
   - `cityBuildingsSetBarracks(buildingId)` → пустое тело: id казармы города не записывается (потребитель `cityBuildingsGetBarracks` — `city/buildings.c`, не портирован);
   - `cityBuildingsResetDockWharfCounters()` → пустое тело: счётчики не обнуляются (но и не накапливаются — все четыре заглушки инертны);
   - `cityBuildingsAddWorkingWharf(needsFishingBoat)` → пустое тело: счётчик работающих причалов не растёт;
   - `cityBuildingsAddWorkingDock(buildingId)` → пустое тело: счётчик работающих доков не растёт;
   - `cityHealthResetHospitalWorkers()` → пустое тело: счётчик не обнуляется;
   - `cityHealthAddHospitalWorkers(amount)` → пустое тело: работники госпиталя не накапливаются (потребитель `city_health_update` — `city/health.c`, не портирован).
   - Последствия фиксируются в KDoc каждой заглушки. Счётчики самого модуля (`CountData`) при этом работают по-настоящему — заглушки инертны только в части побочных эффектов на `city_data`.
8. **Сериализация — транслитерация побайтово.** `building_count_save_state`/`load_state` — 6 буферов с фиксированной раскладкой (порядок полей — в спеке `building-count`): Kotlin-функции повторяют порядок `writeI32`/`readI32` вызов в вызов, включая асимметрию (храмы: `total` в `culture1`, `active` в `culture3`; оракул: только `total`). Раскладка байтовой совместимости с C-сохранениями — по правилам stubs-and-markers; `Buffer` пока заглушка (реализация при переносе `core/buffer.c`).
9. **Верификация — `mvn compile`.** Единственный критерий приёмки (требование 6 задачи). Тесты отложены до отдельного прохода.

## Risks / Trade-offs

- [Все 6 заглушек инертны → побочные эффекты `buildingCountUpdate` на `city_data` не выполняются] → принятый trade-off этапа: счётчики самого модуля (`CountData`) считаются по-настоящему и уже питают геттеры (`ConstructionWarning.kt`, `ConstructionBuilding.kt`); побочные эффекты (казарма, причалы/доки, госпиталь) заработают после переноса `city/buildings.c` и `city/health.c`. Фиксируется в KDoc каждой заглушки.
- [`buildingCountActive` удаляется из `Building.kt` до переписывания `Count.kt` → промежуточное состояние не компилируется] → компиляция проверяется один раз в конце (таска 4.1), как в предыдущих change; порядок тасок фиксирован: удаление — раньше переписывания.
- [`figureGet` возвращает новый `Figure()` со `state = 0` → immigrant-проверка в `buildingCountUpdate` всегда сбрасывает `immigrantFigureId` (figura «неживая»)] → поведение эквивалентно C без живых фигур; после переноса `figure/figure.c` заглушка заменена на реальный массив. Зафиксировано в KDoc `figureGet` (уже есть).
- [`BuildingType` дополняется на месте (2 значения + константа) — общий enum] → additive-изменение, существующие значения не сдвигаются; `fromValue` уже есть. Риск только компиляционный, снимается `mvn compile`.
- [`Figure` дополняется полем `destinationBuildingId` — общий data class] → additive (var с дефолтом 0); KDoc класса уже обещал добавление полей. Конфликта имён нет (проверено: поля `destinationBuildingId` у `Figure` нет).
- [Переписанный `Count.kt` меняет поведение вызывающего кода (заглушки → реальная логика): `buildingCountTotal(BARRACKS) > 0` в `ConstructionBuilding.kt:705`/`Construction.kt:1077` начнёт срабатывать после первого `buildingCountUpdate`] → до первого вызова `buildingCountUpdate` счётчики нулевые (как и раньше); после — корректная проверка уникальности казарм (это и есть цель модуля). Риск только компиляционный, снимается `mvn compile`.
- [`buildingCountSaveState`/`buildingCountLoadState` пока никем не вызываются → раскладка буферов непроверяема исполняемым кодом] → раскладка транслируется побайтово с C и фиксируется в спеке; проверка — при переносе `game/file_io.c`.
- [Маркер `count.done` поставлен раньше времени] → ставится только после успешного `mvn compile` (последний шаг).

## Workflow follow-up

- После ревью: `openspec validate convert-building-count --strict`, затем архивация change (`openspec-archive-change`) — спека `building-count` уйдёт в `openspec/specs/`.