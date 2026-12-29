# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/data_private.c` (+ `city/data_private.h`) — приватные
данные города: единственное определение extern-глобала
`struct city_data_t city_data;` (`data_private.c:3`) и полное описание
структуры `city_data_t` (`data_private.h:25–426`) — 24 подструктуры
(`building`, `figure`, `houses`, `emperor`, `finance`, `population`, …) и
typedef `god_status` (`data_private.h:13–23`). Это хранилище состояния всех
модулей `city`: его подструктуры заполняют и читают портируемые и будущие
модули.

Kotlin-файл `city/DataPrivate.kt` существует, но является **заглушкой**: KDoc
прямо помечает «заглушка», перенесены только три подструктуры —
`CityDataBuilding` (нужна модулю `city/buildings.c`, change 031),
`CityDataPopulation` (минимальный порт, одно поле — нужен `city/culture.c`,
change 033) и `CityDataCulture` (нужна `city/culture.c`, change 033).
Остальные ~21 подструктура `city_data_t` отсутствуют. Маркера
`original/src/city/data_private.done` нет — модуль не обработан.

Вторая причина: у полного порта три незакрытые зависимости — типы
`emperor_gift` (`city/emperor.h:10–13`; файла `city/Emperor.kt` нет вовсе),
`finance_overview` (`city/finance.h:46–65`) и `labor_category_data`
(`city/labor.h:4–10`) отсутствуют в Kotlin-реализации, а нужны подструктурам
`emperor`, `finance` и `labor` соответственно. По правилу скилла
`convert-c-to-kotlin` для них нужны заглушки — иначе `DataPrivate.kt` не
скомпилируется.

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/city/DataPrivate.kt`
  (сейчас заглушка): полный перенос `city/data_private.c` +
  `city/data_private.h` в один файл по скиллу `convert-c-to-kotlin`:
  - `GodStatus` — порт typedef `god_status` (`data_private.h:13–23`, 9
    полей);
  - 24 подструктуры `CityData` в C-порядке: `building` (существующий порт,
    26 полей), `figure` (7 полей), `houses` (тип `HouseDemands` — существует),
    `emperor` (подструктуры `gifts[3]`, `invasion`), `military` (5),
    `distant_battle` (11), `finance` (16, включая два `FinanceOverview`),
    `taxes` (подструктуры `yearly`, `monthly`), `population` (**полный** порт:
    28 полей, включая `monthly.values[2400]`, `at_age[100]`, `at_level[20]`),
    `labor` (подструктура `categories[10]`), `migration` (13), `sentiment`
    (9), `health` (3), `ratings` (подструктура `culture_points`), `culture`
    (существующий порт, 5 полей), `religion` (`gods[5]` по `GodStatus`),
    `entertainment` (12), `festival` (подструктуры `planned`, `selected`),
    `resource` (массивы `RESOURCE_MAX`/`RESOURCE_MAX_FOOD`, подструктура
    `granaries`), `sound` (12), `trade` (8), `map` (4 `MapTile` +
    `largest_road_networks[10]`), `mission` (9), `unused` (полный перенос
    unknown-блоба, включая `other_player[18068]`);
  - глобальная переменная `cityData` — порт `struct city_data_t city_data;`
    (`data_private.c:3`), top-level `val`.
- `src/main/kotlin/com/bsl90/exp/julius/city/Emperor.kt` — **новый**
  файл-заглушка модуля `city/emperor.c` (+ `city/emperor.h`): тип
  `EmperorGift` (`id`, `cost` — `emperor.h:10–13`); функции модуля добавятся
  при его порте.
- `src/main/kotlin/com/bsl90/exp/julius/city/Finance.kt` — добавить тип
  `FinanceOverview` (вложенные `income`/`expenses`, `netInOut`, `balance` —
  `finance.h:46–65`) к существующим функциям-заглушкам.
- `src/main/kotlin/com/bsl90/exp/julius/city/Labor.kt` — добавить тип
  `LaborCategoryData` (5 полей — `labor.h:4–10`) к существующим
  функциям-заглушкам.
- Маркер `original/src/city/data_private.done` — пустой файл-маркер
  обработки (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-034-city-data-private`: приватные данные города — extern-глобал
  `city_data` и полная структура `city_data_t` (typedef `god_status` + 24
  подструктуры в C-порядке) с нулевыми дефолтами полей (memset-0) и типами-
  заглушками зависимостей (`EmperorGift`, `FinanceOverview`,
  `LaborCategoryData`).

### Modified Capabilities

Нет. `city/DataPrivate.kt` не покрыт существующей спекой (31 спека — модули
`building/*` и `spec-naming`; файл создан как зависимость change
`porting-031-city-buildings` и отдельной спеки не имеет). Kotlin-потребители
глобала — `city/Buildings.kt` (`cityData.building.*`) и `city/Culture.kt`
(`cityData.culture.*`, `cityData.population.population`): имена подструктур
и полей сохраняются, правок не требуют. Заглушки зависимостей
(`Emperor.kt`, `Finance.kt`, `Labor.kt`) добавляются в существующие
файлы-заглушки и не меняют их требований.

## Impact

- **Изменяемые файлы:** `city/DataPrivate.kt` (переписывается с заглушки),
  `city/Finance.kt` (+1 тип), `city/Labor.kt` (+1 тип).
- **Новые файлы:** `city/Emperor.kt` (файл-заглушка),
  `original/src/city/data_private.done` (маркер).
- **Зависимости модуля** (проверено по коду): `MapPoint`/`MapTile`
  (`map/Point.kt`), `HouseDemands` (`city/Houses.kt`), `RESOURCE_MAX = 16`
  (`building/BuildingState.kt`), `RESOURCE_MAX_FOOD = 7` (`game/Resource.kt`)
  — всё существует; отсутствуют только три типа-заглушки, перечисленные в
  «What Changes».
- **Вызывающий код:** `city/Buildings.kt` и `city/Culture.kt` — поля
  `building`, `population`, `culture` и их существующие поля сохраняются
  (подструктура `population` расширяется до полного порта, поле `population`
  остаётся); правок не требуют. C-потребители `city_data` (`city/data.c`,
  `city/gods.c`, `window/*` и др.) ещё не портированы.
- **Тесты:** не пишутся; критерий приёмки — успешная компиляция
  (`mvn compile` или эквивалент).
- **Ограничение:** оригинальный C-код не модифицируется, кроме создания
  `.done`-маркера.