# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/culture.c` (224 строки) + `city/culture.h` (33 строки):**
- static-структура `coverage` (`culture.c:12–23`): 8 полей-покрытий
  (`theater`, `amphitheater`, `colosseum`, `hippodrome`, `hospital`,
  `school`, `academy`, `library`), массив `religion[5]` (по `god_type`),
  поле `oracle`;
- static-хелпер `top(input)` (`culture.c:90–93`) — ограничение сверху 100;
- 17 публичных функций: 10 геттеров покрытия, 3 геттера средних
  (`city_data.culture.*`), `city_culture_update_coverage`,
  `city_culture_calculate`, `city_culture_save_state`,
  `city_culture_load_state`;
- save/load: 12 значений `buffer_write_i32`/`buffer_read_i32`, `hospital`
  пишется и читается дважды (C-комментарий «Yes, hospital is saved twice»);
- `#include`: `building/building.h`, `building/count.h`, `city/constants.h`,
  `city/data_private.h`, `city/entertainment.h`, `city/festival.h`,
  `city/population.h`, `core/calc.h`, `core/buffer.h`.

**Существующий `city/Culture.kt` — заглушка:**
- KDoc: «заглушка модуля `city/culture.c`»; единственное объявление —
  `fun cityCultureCoverageAverageEntertainment(): Int = 0` (строка 33);
- потребитель — `building/HouseService.kt:3` (импорт) и
  `houseServiceCalculateCultureAggregates` (строка 124:
  `cityCultureCoverageAverageEntertainment() / 5`).

**Зависимости — что уже есть (проверено поиском по `src/main/kotlin`):**
- `buildingCountActive(type: BuildingType)` / `buildingCountTotal(type:
  BuildingType)` — `building/Count.kt:297,305`;
- `BuildingType` с членами `THEATER(31)`, `AMPHITHEATER(30)`,
  `COLOSSEUM(33)`, `HIPPODROME(32)`, `ORACLE(98)`, `SMALL_TEMPLE_*`
  (60–64), `LARGE_TEMPLE_*` (65–69), `SCHOOL(51)`, `LIBRARY(53)`,
  `ACADEMY(52)`, `HOSPITAL(47)` — `building/Type.kt`;
- `GodType` (`CERES(0)`…`VENUS(4)`) — `city/Constants.kt` (change 032);
- `calcPercentage(value, total): Int` — `core/Calc.kt:16` (заглушка, 0);
- `Buffer.writeI32`/`readI32` — `core/Buffer.kt:29,40` (заглушки);
- `buildingGet(id)`, `Building` (`state: Int`, `houseSize: Int`,
  `data.house: HouseData?`), `HouseData` (`entertainment`, `education`,
  `health`, `numGods`), `MAX_BUILDINGS = 2000` — `building/Building.kt`;
- `BuildingState.IN_USE(1)` — `building/BuildingState.kt:52`;
- конвенция доступа к дому: `b.data.house!!` (прецедент
  `building/HouseService.kt:46`).

**Зависимости — чего нет (нужны заглушки):**
- `city_data.culture` — подструктура `CityData` отсутствует (там только
  `building`); нужны поля `average_entertainment`, `average_religion`,
  `average_education`, `average_health`, `religion_coverage`
  (`data_private.h:260–266`);
- `city_data.population.population` — подструктура `CityDataPopulation`
  отсутствует; нужен только один C-потребитель в `culture.c:97`
  (`data_private.h:148`);
- `city_population_calculate_educational_age()` (`population.h:43`),
  `city_population_school_age()` (`population.h:5`),
  `city_population_academy_age()` (`population.h:6`) — в `city/Population.kt`
  есть 9 других функций, этих трёх нет;
- `city_entertainment_calculate_shows()` (`entertainment.h:14`) — в
  `city/Entertainment.kt` есть 3 функции-заглушки, этой нет;
- `city_festival_calculate_costs()` (`festival.h:23`) — файла
  `city/Festival.kt` нет вовсе.

## Goals / Non-Goals

**Goals:**
- Точный перенос `city/culture.c` + `city/culture.h` в один файл
  `Culture.kt`: те же 16 функций, то же состояние, та же байтовая раскладка
  save/load (порядок 12 значений, `hospital` дважды);
- минимальные подструктуры `CityData` (`culture`, `population`) и четыре
  функции-заглушки зависимостей с KDoc «заглушка» и последствиями;
- компиляция без правок `building/HouseService.kt` — сигнатура
  `cityCultureCoverageAverageEntertainment(): Int` сохраняется;
- `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реализация зависимостей: `core/calc.c` (`calcPercentage`),
  `core/buffer.c` (`Buffer`), `city/population.c`, `city/entertainment.c`,
  `city/festival.c`, `city/data.c` (`city_data_init`) — остаются заглушками;
- Полный перенос подструктур `city_data_t` (остальные подструктуры —
  `ratings`, `religion`, `entertainment`, … — добавляются при порте
  соответствующих модулей, конвенция `CityDataBuilding`);
- Перевод вызывающего кода `building/HouseService.kt` (его KDoc-пояснение о
  заглушке устареет — правится при порте `city/house_service.c` или
  отдельным рефакторингом; правило «меняй только названные файлы»).

## Decisions

### D1: Состояние `coverage` — `private object`

Несколько связанных static-полей (`static struct { ... } coverage;`) →
`private object` с `var`-полями (module-conventions.md: «несколько
связанных static-полей → private object»; прецедент `BuildingExtraState` в
`building/Building.kt`). Альтернатива — 10 отдельных `private var` в файле:
отклонена — теряется соответствие C-структуре (поле `religion[5]` — массив,
а не скаляр) и построчная сверка с C упрощается при группировке.

### D2: `religion[5]` — `IntArray(5)`, индекс — `GodType.value`

C-массив индексируется членами `god_type` (`GOD_CERES`…`GOD_VENUS` = 0…4).
Kotlin: `val religion = IntArray(5)` внутри `private object`; доступ —
`religion[god.value]`. Цикл save/load `for (i = GOD_CERES; i <= GOD_VENUS;
i++)` → `for (i in GodType.CERES.value..GodType.VENUS.value)` — границы
C-цикла сохранены явно (не `GodType.entries`, чтобы раскладка байтов не
зависела от порядка членов enum).

### D3: `top` — `private fun top(input: Int): Int`

Static-хелпер C → `private fun` в том же файле (module-conventions:
«внутренние хелперы C (static) — private fun»). Позиция — перед публичными
функциями (порядок объявлений: private object → private fun → public).
Тело: `return if (input > 100) 100 else input` — точный перенос
тернарного оператора.

### D4: Save/load — точная байтовая раскладка, `hospital` дважды

Порядок записи (C-порядок `culture.c:193–205`): `theater`, `amphitheater`,
`colosseum`, `hospital`, `hippodrome`, `religion[0..4]`, `oracle`,
`school`, `library`, `academy`, `hospital`. Дублирование `hospital` —
особенность C (вероятно, ошибка оригинала: поле читается повторно после
`academy`), сохранённая по правилу «заметил баг C — сохрани поведение и
опиши в KDoc». Каждый вызов — `buf.writeI32(...)`/`buf.readI32(...)`.
Дефект `Buffer` (заглушка, ничего не пишет/читает) зафиксирован в KDoc:
раскладка заработает при порте `core/buffer.c`.

### D5: `CityData` — две новые минимальные подструктуры

`CityDataCulture` — 5 полей `averageEntertainment`, `averageReligion`,
`averageEducation`, `averageHealth`, `religionCoverage` (все `Int = 0`) —
полный перенос подструктуры `culture` (`data_private.h:260–266`), она
маленькая и целиком нужна модулю. `CityDataPopulation` — минимальный порт:
только поле `population` (`data_private.h:148`), единственный C-потребитель
в `culture.c:97`; остальные поля подструктуры (`school_age`, `academy_age`,
`monthly`, …) добавляются при порте `city/population.c` (конвенция
минимального порта `CityDataBuilding`: «нужна модулю `city/buildings.c`»).
Альтернатива — полный перенос `population` (30+ полей): отклонена —
нарушение правила «не реализуй зависимый модуль заодно» и объём без
потребителей.

### D6: Заглушки зависимостей — три файла, четыре функции

- `city/Population.kt` — три функции-заглушки в C-порядке заголовка:
  `cityPopulationCalculateEducationalAge()` (пустое тело),
  `cityPopulationSchoolAge(): Int = 0`, `cityPopulationAcademyAge(): Int = 0`.
  Последствие: `calcPercentage(75 × школы, 0)` и `calcPercentage(100 ×
  академии, 0)` — при реальном `calc_percentage` возврат 0 при `total == 0`
  (деление на ноль не происходит), покрытие школы/академии = 0 до порта
  `city/population.c`;
- `city/Entertainment.kt` — `cityEntertainmentCalculateShows()` (пустое
  тело): представление не начисляется до порта `city/entertainment.c`;
- `city/Festival.kt` — новый файл-заглушка модуля `city/festival.c` с одной
  функцией `cityFestivalCalculateCosts()` (пустое тело): стоимость
  фестивалей не считается до порта `city/festival.c`.

Каждая заглушка — KDoc по шаблону stubs-and-markers.md: слово **заглушка**,
C-файл реальной реализации, что делает C, последствие. Файл `Festival.kt` —
один на C-модуль (типы `.h` и функции `.c` в одном файле), при порте
`city/festival.c` дополняется на месте (прецедент `city/Entertainment.kt`).

### D7: `Culture.kt` переписывается целиком

Существующий файл — заглушка с одной функцией (KDoc «заглушка модуля»).
Точечное дополнение 15 функциями оставило бы файл в двух стилях;
переписывание целиком даёт единый C-порядок. Единственная ценность старого
KDoc — описание потребителя `HouseService` — воспроизводится смыслом в KDoc
новой `cityCultureCoverageAverageEntertainment` (реальная реализация
заменяет заглушку: теперь возвращает `(hippodrome + colosseum +
amphitheater + theater) / 4` из состояния покрытия). Сигнатура не меняется —
`HouseService.kt` компилируется без правок.

### D8: Порядок объявлений — C-порядок

Файл `Culture.kt`: KDoc файла-заголовка → `private object` состояния
покрытия (D1) → `private fun top` (D3) → 17 публичных функций в порядке
`culture.c`: 10 геттеров покрытия (25–73), 3 геттера средних (75–88),
`cityCultureUpdateCoverage` (95–159), `cityCultureCalculate` (161–188),
`cityCultureSaveState` (190–206), `cityCultureLoadState` (208–224).
Внутри `cityCultureUpdateCoverage` — C-порядок блоков: entertainment →
religion → education → health.

## Risks / Trade-offs

- [`Buffer` — заглушка: `writeI32`/`readI32` ничего не пишут/читают] →
  save/load не персистит данные до порта `core/buffer.c`; байтовая раскладка
  сохранена точно (D4), KDoc фиксирует дефект. Принимается: конвенция
  проекта (все save/load-модули зависят от `Buffer`).
- [`calcPercentage` — заглушка (0)] → всё покрытие = 0 до порта
  `core/calc.c`; состояние покрытия осмысленно только после его порта.
  Принимается: зависимость от `core/calc.h` есть у десятков модулей.
- [`cityPopulationSchoolAge`/`AcademyAge` — заглушки (0)] → `calcPercentage`
  с `total = 0`: при реальном `calc_percentage` возврат 0 при `total == 0`
  (KDoc `core/Calc.kt`), деления на ноль нет. Зафиксировано в KDoc заглушек.
- [KDoc `HouseService.kt` устареет («заглушка всегда 0»)] → правка KDoc
  — при порте `city/house_service.c` или отдельным рефакторингом; правило
  «меняй только названные файлы» (`city_culture.md`, замечание 2).
  Принимается как известный долг.
- [`CityDataPopulation` — минимальный порт (1 поле)] → при порте
  `city/population.c` подструктура дополняется; риск — кто-то добавит поле
  не в том месте. Снимается: KDoc подструктуры ссылается на
  `data_private.h:147–184` и фиксирует минимальность.
- [Переписывание существующего файла (D7)] → откат тривиален: `git
  checkout` старого `Culture.kt` + удаление маркера.

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/culture.done`
   отсутствует; состояние `Culture.kt` зафиксировано (заглушка — стратегия
   «переписать», D7).
2. `city/DataPrivate.kt`: подструктуры `CityDataCulture` и
   `CityDataPopulation` в `CityData` (D5).
3. `city/Population.kt`: три функции-заглушки (D6).
4. `city/Entertainment.kt`: `cityEntertainmentCalculateShows` (D6).
5. `city/Festival.kt`: новый файл-заглушка (D6).
6. `city/Culture.kt`: полный перенос `culture.c` + `culture.h` (D1–D4, D7,
   D8).
7. `mvn compile` до зелёной сборки.
8. Маркер `original/src/city/culture.done`.
9. После выполнения — архивация change (`openspec archive`).

Откат: вернуть четыре файла из git, удалить `Festival.kt` и маркер.

## Open Questions

Нет.