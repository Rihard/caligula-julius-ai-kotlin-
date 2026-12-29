# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Уже есть (использовать как есть):**
- `building/Building.kt`: класс `Building` с полями `id`, `x`, `y`,
  `gridOffset` (порт `grid_offset`, `Building.kt:115–116`) — параметры
  `senate`/`barracks`/`center` функций `add_*`/`remove_*`;
- `map/Point.kt`: `MapPoint` (`var x`, `var y`) — порт `map_point` для поля
  `main_native_meeting`;
- `city/Buildings.kt`: 27 функций-заглушек с готовыми сигнатурами
  (`cityBuildingsHasSenate`, `cityBuildingsAddSenate`, …) — вызывающий код
  `building/*` уже зовёт их (`Building.kt`, `ConstructionBuilding.kt`,
  `Construction.kt`, `Count.kt`, `Dock.kt`, `Barracks.kt`, `Warehouse.kt`,
  `Menu.kt`, `Figure.kt`, `Maintenance.kt`).

**Отсутствует (нужна заглушка):**
- `city_data` — глобальная структура `city_data_t` (определение переменной —
  `city/data_private.c:3`, описание структуры — `city/data_private.h:25–426`,
  инициализация — `city/data.c` `city_data_init`). В Kotlin отсутствует
  полностью: все портированные модули `city/*` — заглушки, `city_data` не
  читали. Модулю `buildings.c` нужна только подструктура `building`
  (`data_private.h:26–53`, 26 полей).

**Существующий `Buildings.kt` — заглушка:** 27 top-level no-op/zero-функций
с KDoc-пометкой «заглушка». Файл переписывается целиком; 5 функций модуля
(`cityBuildingsEarnTriumphalArch`, `cityBuildingsWorkingWharfs`,
`cityBuildingsShipyardBoatsRequested`, `cityBuildingsMainNativeMeetingCenter`,
`cityBuildingsSetMainNativeMeetingCenter`) в заглушке отсутствуют — C-вызывающие
их модули (`city/military.c`, `window/resource_settings.c`,
`window/building/industry.c`, `figure/formation_enemy.c`, `map/natives.c`)
ещё не портированы.

**Особенности C-модуля:**
- 32 публичные функции, ни одной static-переменной и ни одного вызова
  функции из другого модуля — модуль целиком сводится к чтению/записи
  `city_data.building.*`;
- три группы «уникальных зданий» с разным паттерном: сенат и распределительный
  центр — флаг `*_placed` + guard по `*_grid_offset`; казармы — только guard
  по `barracks_grid_offset` (флаг `barracks_placed` пишет внешний код);
  ипподром и док — просто флаг/счётчик;
- C-особенности, сохраняемые как есть:
  - `reset_dock_wharf_counters` обнуляет 8 ячеек `working_dock_ids[10]`
    (цикл `i < 8`), а `add_working_dock` пишет при guard `< 10` и увеличивает
    `working_docks` даже при переполнении;
  - `add_barracks` не выставляет `barracks_placed` (асимметрия с
    `remove_barracks`, который его обнуляет);
  - `add_dock`/`remove_dock` инкрементят/декрементят тот же счётчик
    `working_docks`, что и `add_working_dock`;
  - `triumphal_arch_available` возвращает результат сравнения `>` (0/1);
  - `has_senate`/`has_distribution_center` возвращают `*_placed` как есть
    (int16 → Int).

## Goals / Non-Goals

**Goals:**
- Точный перенос семантики `buildings.c` в один Kotlin-файл: тот же порядок
  функций (C-порядок), те же guard-условия, те же побочные эффекты;
- Минимальная заглушка `city/DataPrivate.kt` — только подструктура `building`
  и глобальный экземпляр `cityData` (по правилу скилла «выпиши только те
  объявления, которые нужны твоему модулю»);
- Сохранение сигнатур 27 существующих заглушек — вызывающий код `building/*`
  не меняется;
- Компилируемый проект и `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Полный перенос `city_data_t` (остальные ~24 подструктуры — `figure`,
  `houses`, `emperor`, `finance`, `population`, … — добавятся при порте
  соответствующих модулей `city/*`);
- Реализация `city_data_init` / save/load (`city/data.c`) — появится с портом
  модуля `data`;
- Портирование C-вызывающих модулей 5 новых функций (`city/military.c`,
  `window/resource_settings.c`, `window/building/industry.c`,
  `figure/formation_enemy.c`, `map/natives.c`);
- Исправление C-особенностей (счётчик 8/10, `barracks_placed`, переполнение
  массива доков) — сохраняются, фиксируются в KDoc.

## Decisions

### D1: `city/DataPrivate.kt` — файл-заглушка владельца `city_data`

`city_data` — глобальная переменная модуля `city/data_private.c`
(определение `struct city_data_t city_data;`), описание структуры — в
`city/data_private.h`. По правилу «один C-модуль — один `.kt`-файл» и
«файл заглушки — тоже один на C-модуль» создаётся `city/DataPrivate.kt`
(CamelCase от `data_private.c`). Содержимое — минимальный набор объявлений,
нужных `buildings.c`:

- `data class CityDataBuilding(...)` — подструктура `building`
  (`data_private.h:26–53`): 26 полей в C-порядке, camelCase, `Int` везде
  (правило «Int везде» — `int16_t`/`int8_t`/`uint8_t` не эмулируются);
  `workingDockIds: IntArray(10)` (C `int16_t working_dock_ids[10]`);
  `mainNativeMeeting: MapPoint` (C `map_point main_native_meeting`, тип уже
  портирован в `map/Point.kt`);
- `data class CityData(var building: CityDataBuilding = CityDataBuilding())`
  — минимальный `city_data_t`: только подструктура `building`. Остальные
  подструктуры добавляются при порте их модулей (частичный порт — прецедент
  `Houses.kt`);
- глобальный экземпляр — top-level `val cityData = CityData()` (C-переменная
  `city_data` — не static, а extern-глобал, поэтому публичный top-level, а не
  `private object`).

KDoc файла и класса — пометка **заглушка**: реальная инициализация
(`city_data_init`, `city/data.c`) и save/load не перенесены; нулевые дефолты
полей = memset-0 в `city_data_init`. Альтернатива — `private object`
с состоянием внутри `Buildings.kt`: отклонена — `city_data` принадлежит
модулю `data_private.c`, а не `buildings.c`; при порте остальных модулей
`city/*` (finance, resource, population, …) им понадобится тот же глобал, и
раскладывать его по файлам-потребителям нельзя.

### D2: `cityBuildingsMainNativeMeetingCenter` — параметр `MapPoint`

C-прототип `void city_buildings_main_native_meeting_center(int *x, int *y)` —
два выходных параметра. Kotlin-форма — мутируемый параметр
`dst: MapPoint` (запись `dst.x`/`dst.y`), по прецеденту
`buildingDockGetQueueDestination(tile: MapPoint)` (`building/Dock.kt:201`) и
`mapPointStoreResult(x, y, point)` (`map/Point.kt:53`). Альтернативы:
возврат нового `MapPoint` (аллокация на вызов, расходется семантика
«пиши в хранилище вызывающего») и `IntArray`-пары (нечитаемый прототип) —
отклонены. Вызывающий C-код (`figure/formation_enemy.c:236`) ещё не
портирован, совместимость сигнатуры не связывает.

### D3: Сигнатуры 27 существующих заглушек сохраняются

Переписанный `Buildings.kt` сохраняет имена и сигнатуры всех 27 функций-
заглушек (проверено по вызовам в `building/*`): `cityBuildingsHasSenate(): Int`
(0/1 как в C), `cityBuildingsAddSenate(senate: Building)`,
`cityBuildingsRemoveSenate(senate: Building)`, `cityBuildingsGetBarracks(): Int`,
`cityBuildingsSetBarracks(buildingId: Int)`, и т.д. — правки вызывающего кода
не требуются. 5 новых функций добавляются в C-порядке среди остальных.
Предикаты (`hasSenate`, `hasDistributionCenter`, `hasHippodrome`,
`hasWorkingDock`, `isMissionPostOperational`, `triumphalArchAvailable`)
возвращают `Int` 0/1 как в C (вызывающий код сравнивает `!= 0` / `== 0`),
не `Boolean` — сохранение формы существующих сигнатур.

### D4: Порядок объявлений — C-порядок

Файл `Buildings.kt` строится в порядке C-источника (`buildings.c:5–208`):
`cityBuildingsHasSenate` → `cityBuildingsAddSenate` →
`cityBuildingsRemoveSenate` → `cityBuildingsAddBarracks` →
`cityBuildingsRemoveBarracks` → `cityBuildingsGetBarracks` →
`cityBuildingsSetBarracks` → `cityBuildingsHasDistributionCenter` →
`cityBuildingsAddDistributionCenter` → `cityBuildingsRemoveDistributionCenter`
→ `cityBuildingsGetTradeCenter` → `cityBuildingsSetTradeCenter` →
`cityBuildingsHasHippodrome` → `cityBuildingsAddHippodrome` →
`cityBuildingsRemoveHippodrome` → `cityBuildingsTriumphalArchAvailable` →
`cityBuildingsBuildTriumphalArch` → `cityBuildingsEarnTriumphalArch` →
`cityBuildingsAddDock` → `cityBuildingsRemoveDock` →
`cityBuildingsResetDockWharfCounters` → `cityBuildingsAddWorkingWharf` →
`cityBuildingsAddWorkingDock` → `cityBuildingsWorkingWharfs` →
`cityBuildingsShipyardBoatsRequested` → `cityBuildingsHasWorkingDock` →
`cityBuildingsGetWorkingDock` → `cityBuildingsMainNativeMeetingCenter` →
`cityBuildingsSetMainNativeMeetingCenter` →
`cityBuildingsIsMissionPostOperational` →
`cityBuildingsSetMissionPostOperational` → `cityBuildingsUnknownValue`.
Top-level `fun` с префиксом модуля (соглашение скилла; `object` модулю не
нужен — собственного состояния у него нет, состояние в `cityData`).

### D5: C-особенности — сохранить и зафиксировать в KDoc

- `resetDockWharfCounters`: цикл `for (i in 0 until 8)` — обнуляет 8 из 10
  ячеек `workingDockIds` (C `for (int i = 0; i < 8; i++)`);
- `addWorkingDock`: guard `workingDocks < 10` для записи в массив, но
  `workingDocks++` вне guard — счётчик растёт и при переполнении;
- `addBarracks`: не выставляет `barracksPlaced` (пишет только id/x/y/
  gridOffset под guard);
- `addDock`/`removeDock`: работают со счётчиком `workingDocks` (общим с
  `addWorkingDock`);
- `triumphalArchAvailable`: `if (triumphalArchesAvailable > triumphalArchesPlaced) 1 else 0`
  (C-сравнение → 0/1);
- `hasSenate`/`hasDistributionCenter`: возвращают `*_placed` как есть
  (в C int16, в Kotlin Int — без нормализации в 0/1).

Правило скилла: «баг C — сохрани поведение и опиши в KDoc».

## Risks / Trade-offs

- [`cityData` — top-level глобал в `DataPrivate.kt`] → при порте
  `city/data.c` файл превращается из заглушки в реализацию (инициализация,
  save/load); форма `val cityData = CityData()` переживёт это без правок
  потребителей. Принимается.
- [`CityData` — частичный порт (только `building`)] → остальные подструктуры
  `city_data_t` (`houses`, `finance`, `population`, …) добавятся при порте
  соответствующих модулей `city/*`; риск — рассинхронизация порядка полей с
  C при добавлении. Принимается (прецедент частичных портов: `Houses.kt`).
- [`workingDockIds: IntArray(10)` при C-особенности сброса 8/10] → ячейки
  8–9 не обнуляются `resetDockWharfCounters` (как в C). Сохраняется намеренно
  (D5); зафиксировать в KDoc, чтобы не «исправили» при рефакторинге.
- [Сигнатуры-предикаты `Int` 0/1 вместо `Boolean`] → неидиоматично для
  Kotlin, но сохраняет совместимость с 10 вызывающими файлами `building/*`
  (сравнения `!= 0` / `== 0`). Принимается (D3).
- [`mainNativeMeetingCenter(dst: MapPoint)` вместо двух `int *`] → отход от
  C-прототипа; обоснован D2, вызывающий код не портирован.

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/buildings.done`
   отсутствует; `Buildings.kt` — заглушка → стратегия «переписать».
2. `city/DataPrivate.kt` — новый файл-заглушка `CityDataBuilding` + `CityData`
   + `cityData` (один файл).
3. Переписанный `city/Buildings.kt` — полный порт 32 функций в C-порядке
   (один файл).
4. `mvn compile` до зелёной сборки; маркер `original/src/city/buildings.done`.
5. После выполнения — архивация change (`openspec archive`).

Откат: вернуть `Buildings.kt` из git (заглушка), удалить `DataPrivate.kt`,
удалить маркер.

## Open Questions

Нет.