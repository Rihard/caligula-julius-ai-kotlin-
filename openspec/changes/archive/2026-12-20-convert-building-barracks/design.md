# Design

## Context

Модуль `original/src/building/barracks.c` (181 строка) + `barracks.h` (9 публичных функций) — второй модуль конвертации C → Kotlin после `animation`. Kotlin-реализация `src/main/kotlin/com/bsl90/exp/julius/building/Barracks.kt` уже существует (334 строки) и содержит полную реализацию (не заглушку) — это меняет характер задачи с «переписать» на «сверить и верифицировать». Методология переноса задана скиллом `convert-c-to-kotlin` (`.agents/skills/convert-c-to-kotlin/`): type-mapping, module-conventions, stubs-and-markers. Сборка — Maven (`pom.xml`), Kotlin JVM.

Зависимости уже существуют как заглушки: `buildingGet`, `buildingCountActive`, `buildingModelGetLaborers` (BuildingRegistry.kt), `cityBuildingsGetBarracks` (CityBuildings.kt), `cityMilitaryHasLegionaryLegions` (CityMilitary.kt), `cityResourceIsStockpiled` (CityResource.kt), `formationGet`, `formationCalculateFigures`, `figureCreate` (Formation.kt), `mapGridHasRoadAccess`, `mapGridOffset` (MapGrid.kt), `calcMaximumDistance` (Calc.kt), `Buffer` (Buffer.kt), а также перечисления `ResourceType`, `BuildingType`, `BuildingState`, `DirectionType`, `FigureType`, `LegionRecruitType` и константы действий (`FigureActions.kt`).

## Goals / Non-Goals

**Goals:**
- Семантически точный перенос всех 9 публичных функций и 2 статических хелперов (включая сохранённые странности оригинала, задокументированные в KDoc).
- Верификация существующего `Barracks.kt` против C-оригинала построчно.
- Заглушки для недостающих зависимостей с явной пометкой (если какие-то отсутствуют).
- Компилируемый проект + маркер `barracks.done`.

**Non-Goals:**
- Тесты (достаточно успешной компиляции — явное требование задачи).
- Изменения C-кода в `original/` (кроме пустого файла-маркера).
- Рефакторинг соседних Kotlin-файлов (`Building.kt`, `Formation.kt`, `Figure.kt` и т.п.) сверх необходимого для компиляции.
- Перенос вызывающего кода (`cartpusher.c`, `building_info.c`, `building/figure.c`, `file_io.c`).

## Decisions

1. **Сверка вместо переписывания.** `Barracks.kt` не помечен как заглушка → по правилу 3 задачи проверяем, что всё реализовано. Дифф против `barracks.c` по блокам: `building_get_barracks_for_weapon` → `building_barracks_add_weapon` → `get_closest_legion_needing_soldiers` → `get_closest_military_academy` → `building_barracks_create_soldier` → `building_barracks_create_tower_sentry` → счётчик запросов → save/load. Если расхождений нет — файл остаётся, правки только точечные.
   - Альтернатива: переписать с нуля по скиллу. Отклонена: потеря готовой KDoc-документации и риск регрессии без выигрыша.
2. **Один Kotlin-файл.** `.c` и `.h` → один `Barracks.kt` (требование 5 задачи): все функции — top-level fun в package `com.bsl90.exp.julius.building`, константа `INFINITE` — private const val, `towerSentryRequest` — private var (аналог `static int` в C).
   - Альтернатива: object-неймспейс. Отклонена: конвенция проекта — top-level функции (см. существующий код и `Animation.kt`).
3. **Заглушки минимально необходимые.** Все зависимости уже существуют как заглушки (проверено: `buildingGet`, `buildingCountActive`, `buildingModelGetLaborers`, `cityBuildingsGetBarracks`, `cityMilitaryHasLegionaryLegions`, `cityResourceIsStockpiled`, `formationGet`, `formationCalculateFigures`, `figureCreate`, `mapGridHasRoadAccess`, `mapGridOffset`, `calcMaximumDistance`, `Buffer`). Если какая-то отсутствует или не компилируется — создаётся/дополняется заглушка с KDoc-пометкой «Заглушка» и zero-возвратом по конвенции скилла `stubs-and-markers`. Существующие реализации не трогаем.
4. **Сохранение странностей оригинала.** Переносятся как есть, с пометкой в KDoc:
   - `buildingBarracksCreateSoldier` возвращает `1`/`0`, а не идентификатор формации (несмотря на комментарий в `barracks.h`);
   - поиск ближайшего легиона сравнивает типы рекрутов числами и разрывает равенство расстояний только внутри одного типа рекрута;
   - обход формаций и зданий начинается с индекса `1`;
   - башня берётся первая подходящая, а не ближайшая;
   - `buildingBarracksAddWeapon` изменяет `loadsStored` только при `id > 0`;
   - намеренное расхождение: `FigureType.fromValue` с запасным вариантом `FORT_LEGIONARY` (пока `FigureType` неполон).
   - Альтернатива: «починить» логику. Отклонена: принцип конвертации — семантическая точность, а не улучшение.
5. **Верификация — `mvn compile`.** Единственный критерий приёмки (требование 6 задачи). Тесты отложены до отдельного прохода.

## Risks / Trade-offs

- [Существующий `Barracks.kt` написан под другие сигнатуры зависимостей и не компилируется] → чиним вызовы/заглушки, а не саму логику; логика сверяется с C диффом.
- [Заглушки зависимостей «затрут» реальные реализации при последующих конвертациях] → пометка «Заглушка» в KDoc + маркер `.done` фиксируют, что именно проверено.
- [Компиляция не гарантирует семантическую точность] → принятый trade-off этапа; покрывается построчной сверкой с C и KDoc-разбором расхождений.
- [Маркер `barracks.done` поставлен раньше времени] → ставится только после успешного `mvn compile` (последний шаг).

## Workflow follow-up

- После архивации change: маркер `barracks.done` и спека `building-barracks` переходят в `openspec/specs/`.