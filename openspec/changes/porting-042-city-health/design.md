# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/health.c` (148 строк) + `city/health.h` (14 строк):**
- `health.h:4–12` — 5 объявлений публичных функций;
- `health.c` — 5 публичных функций и 1 static-хелпер: `city_health` (12–15),
  `city_health_change` (17–20), `cause_disease` (22–90), `city_health_update`
  (92–138), `city_health_reset_hospital_workers` (140–143),
  `city_health_add_hospital_workers` (145–148);
- `#include`: `building/building.h`, `building/destruction.h`,
  `city/data_private.h`, `city/message.h`, `core/calc.h`, `core/random.h`,
  `game/tutorial.h`, `scenario/property.h`.

**Зависимости — что уже есть (проверено поиском по `src/main/kotlin`):**
- глобал `cityData` — `city/DataPrivate.kt`; подструктура `health`
  (`CityDataHealth`: `numHospitalWorkers`, `targetValue`, `value`,
  `DataPrivate.kt:849–858`), `religion` (`venusCurseActive`,
  `DataPrivate.kt:1036`), `population` (`population`, `DataPrivate.kt:581`) —
  полный порт, change 034;
- `calcBound` (тождество, `core/Calc.kt:134`), `calcAdjustWithPercentage`
  (тождество, `core/Calc.kt:156`), `calcPercentage` (→ 0, `core/Calc.kt:16`),
  `randomByte` (→ 0, `core/Random.kt:24`) — существующие заглушки, которые
  модуль использует и **не трогает**;
- `cityMessagePost` — `city/Message.kt:499`;
- `scenarioIsTutorial1` (→ 0, `scenario/Property.kt:202`) — существующая
  заглушка (добавлена change 041);
- `buildingGet` — `building/Building.kt:678`; `MAX_BUILDINGS = 2000` —
  `building/Building.kt:60`; `BUILDING_STATE_IN_USE` —
  `building/BuildingState.kt:51`;
- `buildingDestroyByPlague` — `building/Destruction.kt:263`;
- поля здания: `houseSize` (`building/Building.kt:107`), `housePopulation`
  (`building/Building.kt:189`), `subtypeHouseLevel`
  (`building/Building.kt:128`), `houseDaysWithoutFood`
  (`building/Building.kt:285`), `HouseData.clinic`
  (`building/Building.kt:502`; доступ `b.data.house!!.clinic` — прецедент
  `building/HouseEvolution.kt:1048`);
- `BuildingType.HOUSE_LARGE_TENT` — `building/Type.kt`; сравнение с уровнем
  дома — прецедент `building/Destruction.kt:111`
  (`b.subtypeHouseLevel <= BuildingType.HOUSE_LARGE_TENT.value`).

**Зависимости — чего нет:**
- `tutorialOnDisease` (C `tutorial_on_disease`, `game/tutorial.h:45`,
  реализация `game/tutorial.c:197–200` — `data.tutorial3.disease = 1`) —
  используется `health.c:52`; в `game/Tutorial.kt` перенесены только функции
  обучения первого пожара/обрушения и `tutorialOnAddToWarehouse`;
- `scenarioIsTutorial2` (C `scenario_is_tutorial_2`,
  `scenario/property.h:20`, реализация `scenario/property.c:41–44` —
  `!is_custom && campaign_rank == 1`) — используется `health.c:94`; в
  `scenario/Property.kt` есть только `scenarioIsTutorial1`;
- 3 константы `MESSAGE_HEALTH_*` (C-enum `message_type`, `city/message.h:128–130`):
  `MESSAGE_HEALTH_ILLNESS` (102), `MESSAGE_HEALTH_DISEASE` (103),
  `MESSAGE_HEALTH_PESTILENCE` (104) — используются `health.c:44,48,50`; в
  `city/Message.kt` перенесены константы других модулей (до 101 включительно
  — change 041), health-константы отсутствуют.

**Существующее состояние `city/Health.kt`:** файл — заглушка (KDoc: «перенесены
только функции-заглушки, необходимые для `buildingCountUpdate`»):
`cityHealthResetHospitalWorkers`, `cityHealthAddHospitalWorkers` (no-op) и
`cityHealthChange` (no-op, добавлена change 041, таска 2.3). Маркер
`original/src/city/health.done` отсутствует.

**Потребители:** Kotlin-потребители существующих заглушек — `city/Gods.kt`
(4 вызова `cityHealthChange`: 152, 210, 212, 214) и `building/Count.kt`
(`cityHealthResetHospitalWorkers` — 152, `cityHealthAddHospitalWorkers` — 181);
имена функций сохраняются, правок не требуют. C-потребители (не портированы) —
`city/data.c`, `building/count.c`, `city/gods.c` и др.

## Goals / Non-Goals

**Goals:**
- Точный перенос `city/health.c` + `city/health.h` в один файл
  `city/Health.kt`: 5 публичных top-level `fun` + 1 `private fun` в C-порядке;
- 2 заглушки зависимостей (2 файла) и 3 константы `MESSAGE_HEALTH_*` по
  правилу stubs-and-markers.md;
- дословное сохранение C-логики (маска `random_byte() & 0x3f`, принудительная
  эпидемия при порче Венеры, три цикла уничтожения, ветки здорового населения)
  с пометками в KDoc;
- `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реализация `game/tutorial.c`, `scenario/property.c`, `city/message.c`
  целиком — только заглушки/константы;
- Перенос остальных функций `city/Message.kt` (только 3 health-константы);
- Реализация C-потребителей (`city/data.c`, `building/count.c` и др.) — не
  портированы.

## Decisions

### D1: `Health.kt` — переписываемый файл, имена функций сохраняются

`city/Health.kt` существует и помечен заглушкой (правило задачи 2:
«перепиши»). Файл переписывается по скиллу `convert-c-to-kotlin`: KDoc
файла-заголовка → функции в C-порядке. Существующие заглушки `cityHealthChange`,
`cityHealthResetHospitalWorkers` и `cityHealthAddHospitalWorkers` заменяются
реальными реализациями под теми же именами — их вызывают `city/Gods.kt` и
`building/Count.kt`, поэтому переименование потребовало бы правок двух файлов.
Альтернатива — удалить файл и создать заново: отклонена — лишний diff без
выгоды.

### D2: Порядок объявлений — точный C-порядок `health.c`

KDoc файла-заголовка → `cityHealth` → `cityHealthChange` → `causeDisease` →
`cityHealthUpdate` → `cityHealthResetHospitalWorkers` →
`cityHealthAddHospitalWorkers` (порядок `health.c:12–148`; static-хелпер
`cause_disease` — на своём месте в C-порядке: перед `cityHealthUpdate`,
который его вызывает; правило «повторяй порядок C-файла», прецедент D2 change
041).

### D3: Static-хелпер → `private fun`, C-`int` → `Int`

`cause_disease` (`health.c:22`) — static (file-scope) в C, то есть
`private fun causeDisease(totalPeople: Int)` в Kotlin (не публичный API
модуля). Все C-`int`-параметры и счётчики — `Int`. Сравнение уровня дома
переносится дословно по C: `b->subtype.house_level <= HOUSE_LARGE_TENT` —
член enum `house_level` (`type.h:137`, значение 1), то есть
`b.subtypeHouseLevel <= HouseLevel.LARGE_TENT.value` (прецедент использования
`HouseLevel` для `subtypeHouseLevel` — `city/Finance.kt:371`); Kotlin-прецеденты
`building/Destruction.kt:111` и `building/Maintenance.kt:324` используют
`BuildingType.HOUSE_LARGE_TENT.value` (11) — расхождение с C зафиксировано
здесь, в `Health.kt` сравнивается по C (решение пользователя при apply);
доступ к клинике — `b.data.house!!.clinic` (прецедент
`building/HouseEvolution.kt:1048`).

### D4: Заглушки зависимостей — 2 функции в 2 файлах

Отсутствующие зависимости пишутся заглушками по правилу stubs-and-markers.md
(«отсутствие зависимости — норма»; зависимый модуль «заодно» не реализуется).
Каждая заглушка — в файле-владельце C-модуля, KDoc: слово **заглушка**,
C-файл, что делает C, последствия:
- `game/Tutorial.kt`: `tutorialOnDisease()` (C `game/tutorial.c:197–200` —
  `data.tutorial3.disease = 1`). Последствие: флаг болезни обучения 3 не
  выставляется — обучение не реагирует на эпидемию;
- `scenario/Property.kt`: `scenarioIsTutorial2(): Int` (C
  `scenario/property.c:41–44` — `!is_custom && campaign_rank == 1`).
  Последствие: 0 — обновление здоровья не пропускается во втором обучении
  (ветка `health.c:94–98` не срабатывает по tutorial-2).
Альтернатива — реализовать C-модули целиком: отклонена — правило
stubs-and-markers.md запрещает реализовывать зависимый модуль «заодно».
Каждая заглушка — в своём файле (правило «одна таска — один файл»).

### D5: Константы `MESSAGE_HEALTH_*` — в `city/Message.kt`

3 константы принадлежат C-enum `message_type` (`city/message.h:128–130`) —
файл-владелец `city/Message.kt`, где уже принят формат «`MESSAGE_X = N` — член
C-enum `message_type`» (прецедент: 19 констант богов, добавленные change 041).
Значения — точные C-номера (102–104). Альтернатива — константы в
`city/Health.kt`: отклонена — нарушает правило «один C-модуль — один файл» в
обратную сторону (константы message.h не могут жить в Health.kt) и
расхождение с прецедентом Message.kt.

### D6: Дословный перенос C-логики с пометками в KDoc

Места, где C-код нетривиален и легко «улучшается» молча:
1. `cause_disease` (`health.c:24–26`) — ранний выход при `health.value >= 40`:
   эпидемия только при здоровье ниже 40;
2. `cause_disease` (`health.c:27`) — `random_byte() & 0x3f`: маска 63 даёт
   0..63 (не процент); сохраняется дословно;
3. `cause_disease` (`health.c:28–32`) — порча Венеры: `chance_value = 0`
   (эпидемия гарантирована) и сброс флага `venus_curse_active` — одноразовый
   эффект;
4. `cause_disease` (`health.c:33–35`) — условие `chance_value > 40 -
   health.value`: чем ниже здоровье, тем выше шанс эпидемии;
5. `cause_disease` (`health.c:37`) — `calc_adjust_with_percentage(total_people,
   7 + (random_byte() & 3))`: больные — 7–10% населения;
6. `cause_disease` (`health.c:41`) — `city_health_change(10)`: здоровье растёт
   на 10 в момент эпидемии (переносится дословно, семантика описывается в KDoc);
7. `cause_disease` (`health.c:42–51`) — `people_to_kill = sick_people -
   num_hospital_workers`; выбор сообщения: `people_to_kill <= 0` →
   `MESSAGE_HEALTH_ILLNESS`, иначе при `num_hospital_workers > 0` →
   `MESSAGE_HEALTH_DISEASE`, иначе → `MESSAGE_HEALTH_PESTILENCE`;
8. `cause_disease` (`health.c:54–89`) — три последовательных цикла
   уничтожения (без клиники → палатки `house_level <= HOUSE_LARGE_TENT` →
   все), каждый с вычитанием `house_population`, `building_destroy_by_plague`
   и ранним выходом при `people_to_kill <= 0`;
9. `city_health_update` (`health.c:94–98`) — население < 200 или обучение 1/2:
   здоровье фиксируется на 50;
10. `city_health_update` (`health.c:107–121`) — ветки здорового населения:
    палатка + клиника → всё; палатка без клиники → 1/4; выше палатки + клиника
    + еда → всё; выше палатки + клиника без еды → 1/4; выше палатки без
    клиники + еда → 1/4; выше палатки без клиники без еды → 0;
11. `city_health_update` (`health.c:124–135`) — движение `value` к `target`
    на ±2 с перескоком ровно в цель, затем `calc_bound(value, 0, 100)`;
12. `city_health_update` (`health.c:137`) — `cause_disease(total_population)`
    вызывается после движения к цели.
Все переносятся дословно; нетривиальные — пометка в KDoc.

## Risks / Trade-offs

- [`random_byte() & 0x3f` — маска 63 (D6.2)] → риск «починить» до процента или
  `& 0xff`; снимается построчной сверкой с `health.c:27`.
- [Три цикла уничтожения (D6.8)] → риск «слить» в один цикл с условием или
  потерять ранний выход `people_to_kill <= 0`; снимается построчной сверкой с
  `health.c:54–89`.
- [Ветки здорового населения (D6.10)] → риск перепутать деление на 4 и ветку
  «без продовольствия»; снимается построчной сверкой с `health.c:107–121`.
- [`city_health_change(10)` — рост здоровья при эпидемии (D6.6)] → риск
  «починить» до −10; переносится дословно, семантика описывается в KDoc.
- [Заглушка `scenarioIsTutorial2` → 0 (D4)] → обновление здоровья не
  пропускается во втором обучении; принимается: честная заглушка с
  последствиями в KDoc, реализация — при переносе `scenario/property.c`.
- [Переписывание `Health.kt` (D1)] → риск потерять имена трёх существующих
  функций (потребители `city/Gods.kt`, `building/Count.kt`); снимается
  сохранением имён и проверкой компиляции.
- [Откат] → тривиален: `git checkout` 4 Kotlin-файлов + удаление маркера
  `original/src/city/health.done`.

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/health.done`
   отсутствует; состояние `city/Health.kt` зафиксировано (заглушка —
   стратегия «переписать», D1).
2. Проверка зависимостей (read-only): `cityData` с 3 подструктурами,
   `calcBound`, `calcAdjustWithPercentage`, `calcPercentage`, `randomByte`,
   `cityMessagePost`, `scenarioIsTutorial1`, `buildingGet`,
   `buildingDestroyByPlague`, `MAX_BUILDINGS`, `BUILDING_STATE_IN_USE`,
   `BuildingType.HOUSE_LARGE_TENT`, поля здания — присутствуют; отсутствуют
   `tutorialOnDisease`, `scenarioIsTutorial2` и 3 константы `MESSAGE_HEALTH_*`
   (D4–D5).
3. Заглушки: `tutorialOnDisease` в `game/Tutorial.kt`; `scenarioIsTutorial2`
   в `scenario/Property.kt` (D4).
4. Константы: 3 `MESSAGE_HEALTH_*` в `city/Message.kt` (D5).
5. `city/Health.kt`: полный перенос `health.c` + `health.h` (D1–D3, D6).
6. `mvn compile` до зелёной сборки.
7. Маркер `original/src/city/health.done`.
8. После выполнения — архивация change (`openspec archive`).

Откат: `git checkout` Kotlin-файлов + удаление маркера.

## Open Questions

Нет.