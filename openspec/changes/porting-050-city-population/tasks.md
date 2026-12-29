# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/population.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Population.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация:
  чтение KDoc файла выполнено, состояние зафиксировано (ожидаемо: файл
  существует, все 13 функций помечены **заглушка** — стратегия «переписать»,
  D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): `cityData` — `city/DataPrivate.kt:1777`; подструктура
  `cityData.population` — тип `CityDataPopulation` — `:579` (26 полей);
  используемые модулем поля: `population`, `populationLastYear`, `schoolAge`,
  `academyAge`, `monthly` (`values`/`nextIndex`/`count`), `atAge`, `atLevel`,
  `yearlyUpdateRequested`, `yearlyBirths`, `yearlyDeaths`, `lostRemoval`,
  `lostHomeless`, `lostTroopRequest`, `lastChange`, `totalAllYears`,
  `totalYears`, `averagePerYear`, `highestEver`, `totalCapacity`,
  `roomInHouses`, `peopleInTents`, `peopleInTentsShacks`,
  `peopleInLargeInsulaAndAbove`, `peopleInVillasPalaces`, `lastUsedHouseAdd`,
  `lastUsedHouseRemove`, `graphOrder`; `cityData.health.value` — `:857`;
  `buildingGet` — `building/Building.kt:678`; `MAX_BUILDINGS` — `:60`;
  поля `Building.state`/`houseSize`/`housePopulation`/`subtypeHouseLevel` —
  `:92,107,189,128`; enum `BuildingState` — `building/BuildingState.kt:47`;
  `housePopulationAddToCity`/`housePopulationRemoveFromCity` —
  `building/HousePopulation.kt:133,173`; `calcAdjustWithPercentage` —
  `core/Calc.kt:156` (заглушка — вызывается как есть); `configGet` —
  `core/Config.kt:48` (заглушка — вызывается как есть). Недостающие:
  `randomFromPool` (D6) и `CONFIG_GP_FIX_100_YEAR_GHOSTS` (D7). Список
  `#include` `population.c` (`population.h`, `building/building.h`,
  `building/house_population.h`, `city/data_private.h`, `core/calc.h`,
  `core/config.h`, `core/random.h`) сверен с фактическими зависимостями.
  Верификация: каждая зависимость найдена в своём файле-владельце (имя и
  строка зафиксированы); поиск по `src/main/kotlin` подтверждает отсутствие
  дополнительных внешних обращений у `population.c`.
- [x] 2.2 Добавить в `core/Random.kt` **заглушку** `randomFromPool(index:
  Int): Int` (возвращает 0) рядом с `randomByte`/`randomByteAlt` (D6): KDoc —
  точный перенос (`core/random.c:72–75` — `data.pool[(pool_index + index) %
  MAX_RANDOM]`, `MAX_RANDOM = 100`; `core/random.h:51`), слово **заглушка**,
  последствия (`addToCensus` всегда получает возраст 0/20, `removeFromCensus`
  всегда выбирает возраст 0 — послойная перепись «вырождена» до переноса
  `core/random.c`). Верификация: функция объявлена в `core/Random.kt`,
  KDoc содержит **заглушка** и C-имя; других правок файла нет.
- [x] 2.3 Добавить в `core/Config.kt` константу
  `CONFIG_GP_FIX_100_YEAR_GHOSTS = 1` рядом с существующими UI-константами
  (D7): KDoc — позиция 1 в enum `config_key`
  (`original/src/core/config.h:8`; `CONFIG_GP_FIX_IMMIGRATION_BUG = 0`).
  Верификация: константа объявлена в `core/Config.kt` со значением 1; других
  правок файла нет.

## 3. Конвертация

- [x] 3.1 Переписать `src/main/kotlin/com/bsl90/exp/julius/city/Population.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `city/population.c` +
  `city/population.h` в один файл в C-порядке (D1, D2) — KDoc файла-заголовка
  (каким C-модулям соответствует); 2 таблицы констант как `private val`
  (`BIRTHS_PER_AGE_DECENNIUM` — `intArrayOf`, `DEATHS_PER_HEALTH_PER_AGE_DECENNIUM`
  — `arrayOf(intArrayOf(...))`, значения дословно `population.c:10–26`, D4);
  4 private-константы уровней домов (`HOUSE_LARGE_TENT = 1`,
  `HOUSE_LARGE_SHACK = 3`, `HOUSE_LARGE_INSULA = 10`, `HOUSE_SMALL_VILLA = 12`
  — enum `house_level`, `building/type.h:136–148`, D5); 27 публичных
  top-level `fun` в C-порядке `population.c:28–378` (`cityPopulation`,
  `cityPopulationSchoolAge`, `cityPopulationAcademyAge`,
  `cityPopulationLastUsedHouseAdd`, `cityPopulationSetLastUsedHouseAdd`,
  `cityPopulationLastUsedHouseRemove`, `cityPopulationSetLastUsedHouseRemove`,
  `cityPopulationClearCapacity`, `cityPopulationAddCapacity`,
  `cityPopulationAdd`, `cityPopulationRemove`, `cityPopulationAddHomeless`,
  `cityPopulationRemoveHomeless`, `cityPopulationRemoveHomeRemoved`,
  `cityPopulationRemoveForTroopRequest`, `cityPopulationPeopleOfWorkingAge`,
  `cityPopulationCalculateEducationalAge`, `cityPopulationRecordMonthly`,
  `cityPopulationMonthlyCount`, `cityPopulationAtMonth`, `cityPopulationAtAge`,
  `cityPopulationAtLevel`, `cityPopulationRequestYearlyUpdate`,
  `cityPopulationYearlyUpdate`, `cityPopulationCheckConsistency`,
  `cityPopulationGraphOrder`, `cityPopulationSetGraphOrder`); 10 static-хелперов
  → `private fun` на своих местах в C-порядке (D2, D3):
  `recalculatePopulation`, `addToCensus`, `removeFromCensus`,
  `removeFromCensusInAgeDecennium`, `getPeopleInAgeDecennium`,
  `getPeopleAgedBetween`, `yearlyAdvanceAgesAndCalculateDeaths`,
  `yearlyCalculateBirths`, `yearlyRecalculatePopulation`,
  `calculatePeoplePerHouseType`; состояние — только через `cityData.population`,
  без `private object` (D3); C-логика переносится дословно с пометками в KDoc
  (D8): маска `randomFromPool(index++) and 0x3f` и чередование `odd` в
  `addToCensus`, два прохода `removeFromCensus` (случайный до 63 и
  детерминированный от 10 с заворотом, лимит 100 пустых корзин),
  `removeFromCensusInAgeDecennium` (лимит 10), сдвиг возрастов 99→0 и ветка
  `configGet(CONFIG_GP_FIX_100_YEAR_GHOSTS)` в
  `yearlyAdvanceAgesAndCalculateDeaths` (0 — «ghosts»: `removed`; 1 —
  `deaths`; C-комментарий о призраках сохраняется), `lostTroopRequest +=
  numPeople` по **запрошенному** числу в `cityPopulationRemoveForTroopRequest`,
  постинкремент `values[nextIndex++]` через промежуточную `idx` в
  `cityPopulationRecordMonthly` (заворот `>= 2400 → 0`), смещение
  `count + 2400 - maxMonths` в `cityPopulationAtMonth`, 4 независимых порога
  `houseLevel` в `calculatePeoplePerHouseType` (пропуск состояний
  `BuildingState.*.value`), деление `totalAllYears / totalYears` в
  `yearlyRecalculatePopulation` (C-quirk — деление на ноль при 0 лет, пометка
  в KDoc); `Int` везде, состояния — `b.state == BuildingState.UNUSED.value`
  (D9); KDoc на русском у каждой функции, таблицы и константы (C-имя,
  `@param`/`@return`, расхождения с C — в KDoc). Верификация: файл содержит 2
  таблицы, 4 private-константы уровней домов, все 27 публичных функций и 10
  `private`-хелперов в C-порядке; ни одной пометки **заглушка** в KDoc функций
  модуля; структура соответствует спеке `porting-050-city-population`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `city/Population.kt`, `core/Random.kt`, `core/Config.kt`);
  при ошибках — исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/population.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.