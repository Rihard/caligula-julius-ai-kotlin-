# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/health.c` (+ `city/health.h`) — здоровье города:
геттер здоровья (`health.c:12–15`), изменение здоровья с зажимом 0..100
(`health.c:17–20`), эпидемия — шанс болезни по низкому здоровью, принудительная
порча при активной порче Венеры, расчёт числа больных и трёхпроходное
уничтожение жителей без клиник / в палатках / всех подряд (`health.c:22–90`),
ежедневное обновление здоровья — расчёт целевого значения по здоровому
населению, движение к цели на ±2 и вызов эпидемии (`health.c:92–138`), сброс и
накопление счётчика работников госпиталя (`health.c:140–148`). 148 строк:
5 публичных функций и 1 static-хелпер.

Kotlin-файл `city/Health.kt` **существует, но является заглушкой** (KDoc:
«перенесены только функции-заглушки, необходимые для
`buildingCountUpdate`»): перенесены `cityHealthResetHospitalWorkers`,
`cityHealthAddHospitalWorkers` (no-op) и `cityHealthChange` (no-op, добавлена
change 041). Маркера `original/src/city/health.done` нет. По правилу задачи 2
(KDoc — заглушка) файл **переписывается** реальной реализацией.

## What Changes

- `src/main/kotlin/com/bsl90/exp/julius/city/Health.kt` — **переписываемый
  файл** (сейчас заглушка): полный перенос `city/health.c` + `city/health.h`
  по скиллу `convert-c-to-kotlin`:
  - 5 публичных top-level `fun` в C-порядке `health.c` (существующие заглушки
    `cityHealthChange`, `cityHealthResetHospitalWorkers`,
    `cityHealthAddHospitalWorkers` заменяются реальными реализациями под теми
    же именами, `cityHealth` и `cityHealthUpdate` добавляются новыми);
  - static-хелпер `cause_disease` → `private fun causeDisease` на своём месте
    в C-порядке (между `cityHealthChange` и `cityHealthUpdate`);
  - KDoc на русском у каждой функции (C-имя, `@param`/`@return`, нетривиальные
    детали — в частности, маска `random_byte() & 0x3f`, принудительная эпидемия
    при порче Венеры, три цикла уничтожения и ветки здорового населения).
- `src/main/kotlin/com/bsl90/exp/julius/city/Message.kt` — 3 константы
  `MESSAGE_HEALTH_ILLNESS` (102), `MESSAGE_HEALTH_DISEASE` (103),
  `MESSAGE_HEALTH_PESTILENCE` (104) (C-enum `message_type`, `city/message.h:128–130`):
  используются `cause_disease` (3 места), в файле отсутствуют.
- `src/main/kotlin/com/bsl90/exp/julius/game/Tutorial.kt` — **заглушка**
  `tutorialOnDisease` (C `tutorial_on_disease`, `game/tutorial.h:45`,
  реализация `game/tutorial.c:197–200` — `data.tutorial3.disease = 1`) —
  используется `cause_disease` (1 место).
- `src/main/kotlin/com/bsl90/exp/julius/scenario/Property.kt` — **заглушка**
  `scenarioIsTutorial2` (C `scenario_is_tutorial_2`, `scenario/property.h:20`,
  реализация `scenario/property.c:41–44` — `!is_custom && campaign_rank == 1`)
  — используется `city_health_update` (1 место).
- Маркер `original/src/city/health.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-042-city-health`: модуль здоровья города — геттер и изменение
  здоровья, эпидемия (шанс болезни, порча Венеры, уничтожение жителей),
  ежедневное обновление здоровья по здоровому населению и счётчик работников
  госпиталя.

### Modified Capabilities

Нет — константы `MESSAGE_HEALTH_*` и заглушки зависимостей не меняют требований
существующих спек (прецедент change 041: зависимости описаны внутри спеки
модуля).

## Impact

- **Переписываемый код:** `city/Health.kt` (заглушка → полный перенос).
- **Дополняемый код:** `city/Message.kt` (3 константы), `game/Tutorial.kt`
  (1 заглушка), `scenario/Property.kt` (1 заглушка) — существующие функции
  файлов не изменяются.
- **Зависимости, которые уже есть (не трогаются):** `cityData` с подструктурами
  `health` (`CityDataHealth`: `value`, `targetValue`, `numHospitalWorkers`),
  `religion` (`venusCurseActive`), `population` (`population`) —
  `city/DataPrivate.kt`; `calcBound`, `calcAdjustWithPercentage`,
  `calcPercentage` — `core/Calc.kt`; `randomByte` — `core/Random.kt`;
  `cityMessagePost` — `city/Message.kt`; `scenarioIsTutorial1` —
  `scenario/Property.kt`; `buildingGet`, `MAX_BUILDINGS`, `HouseData.clinic`,
  `subtypeHouseLevel`, `houseDaysWithoutFood` — `building/Building.kt`;
  `buildingDestroyByPlague` — `building/Destruction.kt`;
  `BUILDING_STATE_IN_USE` — `building/BuildingState.kt`;
  `BuildingType.HOUSE_LARGE_TENT` — `building/Type.kt`.
- **Kotlin-потребители существующих заглушек (не требуют правок):**
  `city/Gods.kt` (4 вызова `cityHealthChange`), `building/Count.kt`
  (`cityHealthResetHospitalWorkers`, `cityHealthAddHospitalWorkers`) — имена
  функций сохраняются.
- **Оригинальные исходники:** только маркер `original/src/city/health.done`.
- **C-потребители (не портированы):** `city/data.c`, `building/count.c`,
  `city/gods.c` и др. — вызывают `city_health_*`; имена функций сохраняются,
  правок не требуют.