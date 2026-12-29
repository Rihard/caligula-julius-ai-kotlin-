# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/population.c` (+ `city/population.h`) — перепись
населения города: послойный возраст `at_age[100]`, помесячная история
населения (кольцевой буфер 2400 значений), годовой цикл (старение возрастов,
смерти по здоровью и рождениям по децениевам), статистика ёмкости домов и
населения по типам домов. 378 строк C-кода + 64 строки заголовка: 27 публичных
функций, 10 static-хелперов и 2 таблицы констант (`BIRTHS_PER_AGE_DECENNIUM`,
`DEATHS_PER_HEALTH_PER_AGE_DECENNIUM`). Всё состояние живёт в
`city_data.population` — подструктура `CityDataPopulation` (26 полей) уже
портирована целиком (change 034).

Kotlin-файл `city/Population.kt` **существует, но целиком состоит из
заглушек** — 13 функций помечены **заглушка** в KDoc (создан по мере
появления потребителей: `building/house_population.c`, `building/figure.c`,
`city/culture.c`, `city/labor.c` и др.). По правилу задачи 2 — файл
**переписывается** полным переносом. Маркера
`original/src/city/population.done` нет.

Из зависимостей модуля во Kotlin не хватает двух сущностей:
`random_from_pool` (`core/random.h:51` — в `core/Random.kt` есть только
`randomByte`/`randomByteAlt`) и константа `CONFIG_GP_FIX_100_YEAR_GHOSTS`
(`core/config.h:8`, позиция 1 в enum `config_key` — в `core/Config.kt` есть
только 3 UI-константы). Обе добавляются как заглушки (правило задачи 4).

## What Changes

- `src/main/kotlin/com/bsl90/exp/julius/city/Population.kt` — **перепись**
  (файл-заглушка → полный перенос) `city/population.c` + `city/population.h`
  по скиллу `convert-c-to-kotlin`:
  - 2 таблицы констант как `private val` в начале файла
    (`BIRTHS_PER_AGE_DECENNIUM` — 10 значений;
    `DEATHS_PER_HEALTH_PER_AGE_DECENNIUM` — 11×10);
  - 27 публичных top-level `fun` в C-порядке `population.c:28–378`
    (`cityPopulation`, `cityPopulationSchoolAge`, `cityPopulationAcademyAge`,
    `cityPopulationLastUsedHouseAdd`, `cityPopulationSetLastUsedHouseAdd`,
    `cityPopulationLastUsedHouseRemove`, `cityPopulationSetLastUsedHouseRemove`,
    `cityPopulationClearCapacity`, `cityPopulationAddCapacity`,
    `cityPopulationAdd`, `cityPopulationRemove`, `cityPopulationAddHomeless`,
    `cityPopulationRemoveHomeless`, `cityPopulationRemoveHomeRemoved`,
    `cityPopulationRemoveForTroopRequest`, `cityPopulationPeopleOfWorkingAge`,
    `cityPopulationCalculateEducationalAge`, `cityPopulationRecordMonthly`,
    `cityPopulationMonthlyCount`, `cityPopulationAtMonth`,
    `cityPopulationAtAge`, `cityPopulationAtLevel`,
    `cityPopulationRequestYearlyUpdate`, `cityPopulationYearlyUpdate`,
    `cityPopulationCheckConsistency`, `cityPopulationGraphOrder`,
    `cityPopulationSetGraphOrder`);
  - 10 static-хелперов → `private fun` на своих местах в C-порядке
    (`recalculatePopulation`, `addToCensus`, `removeFromCensus`,
    `removeFromCensusInAgeDecennium`, `getPeopleInAgeDecennium`,
    `getPeopleAgedBetween`, `yearlyAdvanceAgesAndCalculateDeaths`,
    `yearlyCalculateBirths`, `yearlyRecalculatePopulation`,
    `calculatePeoplePerHouseType`);
  - 4 private-константы уровней домов (`HOUSE_LARGE_TENT = 1`,
    `HOUSE_LARGE_SHACK = 3`, `HOUSE_LARGE_INSULA = 10`,
    `HOUSE_SMALL_VILLA = 12` — enum `house_level`, `building/type.h:136–148`;
    прецедент — private-константы в `building/HousePopulation.kt`);
  - C-логика переносится дословно с пометками в KDoc: маска `& 0x3f` в
    переписи, чередование `odd` в `addToCensus`, два прохода
    `removeFromCensus` (случайный до 63 и детерминированный от 10), ветка
    `CONFIG_GP_FIX_100_YEAR_GHOSTS` в годовых смертях (quirk «ghosts» —
    комментарий C сохраняется), кольцевой буфер 2400;
  - KDoc на русском у каждой функции.
- `src/main/kotlin/com/bsl90/exp/julius/core/Random.kt` — добавление
  **заглушки** `randomFromPool(index): Int` (возвращает 0; C-реализация
  `core/random.c:72–75` читает пул `data.pool[(pool_index + index) %
  MAX_RANDOM]`).
- `src/main/kotlin/com/bsl90/exp/julius/core/Config.kt` — добавление
  константы `CONFIG_GP_FIX_100_YEAR_GHOSTS = 1` (позиция 1 в enum
  `config_key`, `original/src/core/config.h:8`).
- Маркер `original/src/city/population.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-050-city-population`: модуль переписи населения города —
  возрастная перепись `at_age[100]` с добавлением/удалением людей
  (обычным, бездомных, после сноса дома, по запросу войск), помесячная
  история населения, годовой цикл (старение, смерти по здоровью, рождения по
  децениевам), статистика ёмкости и населения по типам домов, проверка
  согласованности переписи.

### Modified Capabilities

Нет — зависимости модуля уже существуют и не меняются:
`cityData`/`CityDataPopulation` (`city/DataPrivate.kt:579,1777`, change 034)
со всеми 26 полями, `CityDataHealth.value` (`:857`), `buildingGet`/
`MAX_BUILDINGS` (`building/Building.kt:678,60`), enum `BuildingState`
(`building/BuildingState.kt:47`), `housePopulationAddToCity`/
`housePopulationRemoveFromCity` (`building/HousePopulation.kt:133,173`),
`calcAdjustWithPercentage` (`core/Calc.kt:156` — заглушка, вызывается как
есть), `configGet` (`core/Config.kt:48` — заглушка, вызывается как есть).
Две недостающие сущности — `randomFromPool` (заглушка) и
`CONFIG_GP_FIX_100_YEAR_GHOSTS` (константа) — вводимые сущности этого
change-а, а не правки требований существующих спек.

## Impact

- **Новый код:** перепись `city/Population.kt` (27 публичных функций +
  10 `private`-хелперов + 2 таблицы + 4 private-константы уровней домов).
- **Заглушки зависимостей:** `randomFromPool` в `core/Random.kt` (новая
  функция-заглушка, возвращает 0) и константа `CONFIG_GP_FIX_100_YEAR_GHOSTS`
  в `core/Config.kt` (значение 1). Обе — добавления в существующие файлы.
- **Kotlin-потребители:** 13 существующих заглушек вызываются из 8 файлов —
  `building/HousePopulation.kt` (last-used-house ×4, capacity ×2,
  yearly-update, `cityPopulation`), `building/Building.kt:890` и
  `building/Destruction.kt:109` (`cityPopulationRemoveHomeRemoved`),
  `building/Figure.kt:147,1389`, `building/Maintenance.kt:473`,
  `building/ConstructionWarning.kt:579` (`cityPopulation`),
  `city/Culture.kt:289,293,303` (educational-age, school-age, academy-age),
  `city/Labor.kt:318` (people-of-working-age); плюс KDoc-ссылки в
  `city/Resource.kt:70` и `scenario/Property.kt:72`. Имена и сигнатуры
  сохраняются — правок не требуют.
- **Оригинальные исходники:** только маркер `original/src/city/population.done`.
- **C-потребители (не портированы):** 12 файлов — `city/culture.c:147,150,154`,
  `city/labor.c:128`, `city/sentiment.c:168`, `building/building.c:232`,
  `building/construction_warning.c:279`, `building/destruction.c:27`,
  `building/figure.c:41,938`, `building/house_population.c:16,24,42,49,72,85,189,192`,
  `building/maintenance.c:311`, `window/mission_end.c:93`, `game/tick.c:63,98`,
  `game/tutorial.c:230,237,244` — имена функций сохраняются, правок не требуют.