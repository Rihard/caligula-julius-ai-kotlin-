# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Уже есть (использовать как есть):**
- `building/Building.kt`: `buildingGet(id)`, `MAX_BUILDINGS = 2000`, все нужные поля
  `Building` (`houseSize`, `housePopulation`, `housePopulationRoom`, `houseIsMerged`,
  `houseHighestPopulation`, `distanceFromEntry`, `immigrantFigureId`,
  `subtypeHouseLevel: Int`);
- `building/BuildingState.kt`: `BuildingState.IN_USE` / `UNDO`;
- `building/Type.kt`: `BuildingType` с уровнями домов (`HOUSE_LARGE_INSULA(20)`,
  `HOUSE_SMALL_VILLA(22)` и т.д.);
- `building/Model.kt`: `ModelRegistry.modelGetHouse(level)` (заглушка, возвращает
  `ModelHouse`);
- `city/Message.kt`: `cityMessagePost(usePopup, messageType, param1, param2)`;
- `city/Population.kt`: `cityPopulation()` (заглушка), `cityPopulationRemoveHomeRemoved`;
- `figure/Figure.kt` + `figure/Actions.kt`: `figureGet(id)`, `FIGURE_STATE_ALIVE = 1`;
- `figuretype/Migrant.kt`: `figureCreateHomeless(x, y, numPeople)` (заглушка).

**Отсутствует (нужны заглушки):**
- `city/Population.kt`: 7 функций last-used-house / capacity / yearly-update;
- `building/List.kt` — файла нет вообще: `buildingListLargeClear/Add/Size/Items`;
- `city/Labor.kt`: есть только `cityLaborWorkersNeeded`, нет `cityLaborCalculateWorkers`;
- `city/Message.kt`: нет `cityMessageMarkPopulationShown` и констант `MESSAGE_POPULATION_*`;
- `city/Migration.kt` — файла нет: `cityMigrationUpdate`;
- `figuretype/Migrant.kt`: нет `figureCreateImmigrant`, `figureCreateEmigrant`;
- `building/Model.kt`: у `ModelHouse` нет поля `maxPeople` (KDoc файла уже обещает
  добавить `prosperity`, `max_people`, `tax_multiplier` при переносе модуля model).

**Уровни домов:** в C `house_population.c` сравнивает `b->subtype.house_level` с
enum `house_level` (`HOUSE_SMALL_TENT = 0`, `HOUSE_LARGE_INSULA = 10`,
`HOUSE_SMALL_VILLA = 12` из `building/type.h:136–148`) — это НЕ `building_type`.
В Kotlin `subtypeHouseLevel` хранится как `Int`; отдельного enum уровней нет
(аналогично `HouseEvolution.kt` с `private const val HOUSE_LUXURY_PALACE_LEVEL = 19`).

## Goals / Non-Goals

**Goals:**
- Точный перенос семантики `house_population.c` в один Kotlin-файл, сохраняя
  порядок обходов, границы циклов (`MAX_BUILDINGS` vs `4 * MAX_BUILDINGS`) и
  побочные эффекты;
- Минимальные заглушки зависимостей — по одному файлу на C-модуль, каждая таска
  правит ровно один файл;
- Компилируемый проект и `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реальные реализации заглушек (портируются позже вместе со своими C-модулями);
- Перенос `building/model.c` (только поле `maxPeople` в структуре данных);
- Изменение существующих Kotlin-файлов сверх добавления заглушек/полей.

## Decisions

### D1: Уровни домов — локальные private-константы Int

`HOUSE_SMALL_TENT = 0`, `HOUSE_LARGE_INSULA = 10`, `HOUSE_SMALL_VILLA = 12`
объявить `private const val` в `HousePopulation.kt` с KDoc-ссылкой на
`building/type.h:136–148`. Альтернатива — общий enum `HouseLevel`: отклонена,
т.к. `subtypeHouseLevel` уже `Int` везде (`HouseEvolution.kt`, `Destruction.kt`),
а введение enum потребовало бы правок чужих файлов (нарушение «одна таска — один файл»).

### D2: `maxPeople` в `ModelHouse` — новое поле со значением по умолчанию 0

Добавить `val maxPeople: Int = 0` в data class `ModelHouse` (`building/Model.kt`)
с KDoc (`building/model.h`, поле `max_people`). Значение по умолчанию сохраняет
совместимость с существующими вызовами `ModelHouse(...)` в `HouseEvolution.kt`.
Последствие заглушки: `modelGetHouse` возвращает `maxPeople = 0` → `maxPop = 0`
→ дома «заполнены»; это согласуется с уже существующей заглушностью `modelGetHouse`.
Альтернатива — отдельный реестр: отклонена (дублировала бы `ModelRegistry`).

### D3: `building/List.kt` — заглушка с реальным поведением списка

C-реализация `building/list.c` — простой массив id с курсором. Заглушка может
хранить список реально (массив id + size), потому что `housePopulationCreateImmigrants`,
`housePopulationCreateEmigrants`, `housePopulationEvictOvercrowded` читают список,
который заполняет `housePopulationUpdateRoom` — без рабочего списка весь модуль
деградирует в no-op. Но по правилу проекта «заглушка = пометка в KDoc»: решение —
реализация механики списка (clear/add/size/items) с KDoc «заглушка: перенесена
частично, `building/list.c` не портирован» либо честный no-op. **Выбор: честная
реализация списка** (4 простые функции, семантика тривиальна и полностью видна в
`building/list.h`), с пометкой в KDoc файла-заголовка. Это не противоречит правилу:
правило требует явно обозначать заглушки, а не запрещает реализовывать тривиальный
контейнер. Альтернатива — no-op заглушки: отклонена (список всегда пуст → все
циклы по домам мертвы, компиляция «зелёная», но модуль полностью невидим).

### D4: `figureCreateImmigrant` / `figureCreateEmigrant` — сигнатуры

В C: `figure_create_immigrant(building *b, int num_people)` и
`figure_create_emigrant(building *b, int num_people)` (`figuretype/migrant.h`).
В Kotlin — `figureCreateImmigrant(b: Building, numPeople: Int)` и аналогично,
в `figuretype/Migrant.kt` рядом с существующим `figureCreateHomeless`.

### D5: Константы сообщений

`MESSAGE_POPULATION_500 = 2` … `MESSAGE_POPULATION_25000 = 10` — `const val` в
`city/Message.kt` по образцу существующих `MESSAGE_FIRE = 12`,
`MESSAGE_ROAD_TO_ROME_BLOCKED = 80` (каждая со своим KDoc-комментарием).

### D6: Порядок работ

Сначала проверки (`.done`-маркер, состояние `HousePopulation.kt`), затем заглушки
(по одному файлу на таску), затем конвертация, затем компиляция и маркер.
Таски выполняются последовательно, каждая сразу помечается выполненной
(требование файла задачи).

## Risks / Trade-offs

- [Заглушка `modelGetHouse.maxPeople = 0` делает все дома «заполненными»] →
  принято осознанно: `modelGetHouse` уже заглушка, используется в `HouseEvolution.kt`;
  поведение восстановится при переносе `building/model.c`. Зафиксировать в KDoc.
- [`cityPopulation()` возвращает 0 → сообщения о населении никогда не срабатывают] →
  принято: `cityPopulation` уже существующая заглушка; зафиксировать в KDoc
  `housePopulationUpdateMigration`.
- [D3: реализация списка вместо no-op отклоняется ревьюером] → обе ветки описаны;
  при отклонении меняется только тело 4 функций в `building/List.kt`.
- [Цикл `add_to_city` при `MAX_BUILDINGS` итерациях и wrap id] → перенести дословно,
  не «улучшая» границы циклов (частая ошибка портов — см. KDoc существующих файлов).
- [`subtypeHouseLevel` — union-алиас] → в C `b->subtype.house_level`; в Kotlin
  отдельное поле `subtypeHouseLevel`, читается напрямую; при записи уровня дома
  используется `buildingSetType`-логика (не трогаем).

## Open Questions

Нет. Сигнатуры уточнены по `figuretype/migrant.h:7–9`:
`figure_create_immigrant(building *house, int num_people)` и
`figure_create_emigrant(building *house, int num_people)` →
`figureCreateImmigrant(house: Building, numPeople: Int)` и аналогично.