# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/culture.c` (+ `city/culture.h`) — «культурный» модуль
города: static-структура `coverage` (покрытие развлечений, религии,
образования и здоровья зданиями), 17 публичных функций — геттеры покрытия,
средние показатели города (`city_data.culture.*`), пересчёт покрытия
(`city_culture_update_coverage`), расчёт средних значений по домам
(`city_culture_calculate`) и сериализация coverage в буфер (save/load, с
фирменной особенностью: `hospital` пишется дважды).

Kotlin-файл `city/Culture.kt` существует, но является **заглушкой**: KDoc
прямо помечает «заглушка модуля `city/culture.c`», перенесена одна функция —
`cityCultureCoverageAverageEntertainment()` (всегда 0), которую использует
портированный `building/HouseService.kt`
(`houseServiceCalculateCultureAggregates`). Остальные 15 функций модуля не
перенесены. Маркера `original/src/city/culture.done` нет — модуль не
обработан.

Вторая причина: у модуля четыре незакрытые зависимости — подструктуры
`city_data.culture` и `city_data.population.population` отсутствуют в
`city/DataPrivate.kt` (там только `building`), функции
`city_population_calculate_educational_age`/`city_population_school_age`/
`city_population_academy_age` отсутствуют в `city/Population.kt`,
`city_entertainment_calculate_shows` отсутствует в `city/Entertainment.kt`,
а файл `city/Festival.kt` (модуль `city/festival.c`) не существует вовсе.
По правилу скилла `convert-c-to-kotlin` для них нужны заглушки — иначе
`Culture.kt` не скомпилируется.

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/city/Culture.kt`
  (сейчас заглушка): полный перенос `city/culture.c` + `city/culture.h` в
  один файл по скиллу `convert-c-to-kotlin`:
  - private-состояние `coverage` — порт static-структуры
    `coverage` (`culture.c:12–23`): 8 полей-покрытий, массив
    `religion[5]` (по `GodType`), поле `oracle`;
  - private-функция `top(input)` — ограничение значения сверху 100
    (`culture.c:90–93`);
  - 17 публичных top-level `fun` в C-порядке: 10 геттеров покрытия
    (`cityCultureCoverageTheater`…`cityCultureCoverageHospital`,
    `cityCultureCoverageReligion(god: GodType)`), 3 геттера средних
    (`cityCultureAverageEducation`/`Entertainment`/`Health` — читают
    `cityData.culture.*`), `cityCultureUpdateCoverage`,
    `cityCultureCalculate`, `cityCultureSaveState(buf: Buffer)`,
    `cityCultureLoadState(buf: Buffer)`;
  - байтовая раскладка save/load сохраняется точно (порядок полей,
    `hospital` дважды — комментарий C «Yes, hospital is saved twice»).
- `src/main/kotlin/com/bsl90/exp/julius/city/DataPrivate.kt` — добавить две
  подструктуры в `CityData` (минимальный порт, конвенция
  `CityDataBuilding`): `CityDataCulture` (5 полей:
  `averageEntertainment`, `averageReligion`, `averageEducation`,
  `averageHealth`, `religionCoverage` — `data_private.h:260–266`) и
  `CityDataPopulation` (минимум: `population` — `data_private.h:148`, нужен
  `city_data.population.population` из `culture.c:97`).
- `src/main/kotlin/com/bsl90/exp/julius/city/Population.kt` — три функции-
  заглушки: `cityPopulationCalculateEducationalAge()`,
  `cityPopulationSchoolAge()`, `cityPopulationAcademyAge()`
  (`city/population.h:5,6,43`).
- `src/main/kotlin/com/bsl90/exp/julius/city/Entertainment.kt` — функция-
  заглушка `cityEntertainmentCalculateShows()`
  (`city/entertainment.h:14`).
- Новый файл `src/main/kotlin/com/bsl90/exp/julius/city/Festival.kt` —
  файл-заглушка модуля `city/festival.c` с одной функцией
  `cityFestivalCalculateCosts()` (`city/festival.h:23`).
- Маркер `original/src/city/culture.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-033-city-culture`: культурные показатели города — покрытие
  развлечений/религии/образования/здоровья зданиями (static-структура
  `coverage`), средние показатели города, пересчёт покрытия, расчёт средних
  по домам и сериализация coverage в буфер (save/load).

### Modified Capabilities

Нет. `city/Culture.kt` не покрыт существующей спекой (31 спека — модули
`building/*` и `spec-naming`; активный change `porting-032-city-constants`
покрывает `city/Constants.kt`). Единственный Kotlin-потребитель модуля —
`building/HouseService.kt` (импорт `cityCultureCoverageAverageEntertainment`):
сигнатура функции не меняется, правок не требует. Заглушки зависимостей
(`DataPrivate.kt`, `Population.kt`, `Entertainment.kt`, `Festival.kt`)
добавляются в существующие файлы-заглушки и не меняют их требований.

## Impact

- **Изменяемые файлы:** `city/Culture.kt` (переписывается с заглушки),
  `city/DataPrivate.kt` (+2 подструктуры в `CityData`), `city/Population.kt`
  (+3 функции-заглушки), `city/Entertainment.kt` (+1 функция-заглушка).
- **Новые файлы:** `city/Festival.kt` (файл-заглушка),
  `original/src/city/culture.done` (маркер).
- **Зависимости модуля** (проверено по коду): `buildingCountActive`/
  `buildingCountTotal` (`building/Count.kt`), `BuildingType` с членами
  `THEATER`/`AMPHITHEATER`/`COLOSSEUM`/`HIPPODROME`/`ORACLE`/
  `SMALL_TEMPLE_*`/`LARGE_TEMPLE_*`/`SCHOOL`/`LIBRARY`/`ACADEMY`/
  `HOSPITAL` (`building/Type.kt`), `GodType` (`city/Constants.kt`, change
  032), `calcPercentage` (`core/Calc.kt`), `Buffer.writeI32`/`readI32`
  (`core/Buffer.kt`), `buildingGet`/`Building`/`HouseData`/`MAX_BUILDINGS`
  (`building/Building.kt`), `BuildingState.IN_USE`
  (`building/BuildingState.kt`) — всё существует; отсутствуют только
  перечисленные в «What Changes» подструктуры и функции.
- **Вызывающий код:** `building/HouseService.kt` — импорт
  `cityCultureCoverageAverageEntertainment` разрешается в новую реализацию
  (сигнатура та же); правок не требует. C-потребители модуля
  (`city/data.c`, `city/gods.c`, `window/culture_dialog.c` и др.) ещё не
  портированы.
- **Тесты:** не пишутся; критерий приёмки — успешная компиляция
  (`mvn compile` или эквивалент).
- **Ограничение:** оригинальный C-код не модифицируется, кроме создания
  `.done`-маркера.