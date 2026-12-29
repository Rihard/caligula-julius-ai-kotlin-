# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/data_private.done` — если
  файл существует, прервать работу и сообщить пользователю (модуль уже
  обработан). Верификация: команда выполнена, результат зафиксирован (файла
  нет — продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/DataPrivate.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация:
  файл прочитан, стратегия для группы 3 выбрана (ожидаемо: заглушка — KDoc
  «заглушка C-модуля `city/data_private.c`», три подструктуры
  `CityDataBuilding`/`CityDataPopulation`/`CityDataCulture` → переписать
  целиком, D1).

## 2. Зависимости и заглушки

- [x] 2.1 Создать `city/Emperor.kt` — новый файл-заглушка модуля
  `city/emperor.c` (+ `city/emperor.h`, D5): KDoc файла-заголовка (какому
  C-модулю соответствует, что перенесён только тип, нужный `data_private.h`)
  + `data class EmperorGift(id: Int = 0, cost: Int = 0)` — порт
  `emperor_gift` (`city/emperor.h:10–13`); KDoc типа — по шаблону
  stubs-and-markers: слово **заглушка**, C-файл `city/emperor.c`, что делает
  C, последствие (нулевые дефолты полей до порта модуля). Верификация: файл
  существует, содержит ровно одно публичное объявление типа; KDoc содержит
  «заглушка» и ссылку на C-файл.
- [x] 2.2 `city/Finance.kt`: добавить тип `FinanceOverview` (D5) — порт
  `finance_overview` (`city/finance.h:46–65`): вложенные `data class Income`
  (4 поля: `taxes`, `exports`, `donated`, `total`) и `data class Expenses`
  (8 полей: `imports`, `wages`, `construction`, `interest`, `salary`,
  `sundries`, `tribute`, `total`), поля `netInOut`, `balance`; все `Int = 0`,
  C-порядок полей; тип ставится перед функциями (порядок объявлений: типы →
  функции); KDoc — **заглушка**, C-файл `city/finance.c`, последствие.
  Верификация: тип объявлен с вложенными структурами; существующие функции
  файла не изменены.
- [x] 2.3 `city/Labor.kt`: добавить тип `LaborCategoryData` (D5) — порт
  `labor_category_data` (`city/labor.h:4–10`): 5 полей `workersNeeded`,
  `workersAllocated`, `buildings`, `priority`, `totalHousesCovered` (все
  `Int = 0`, C-порядок); тип ставится перед функциями; KDoc — **заглушка**,
  C-файл `city/labor.c`, последствие. Верификация: тип объявлен;
  существующие функции файла не изменены.

## 3. Конвертация

- [x] 3.1 Переписать `src/main/kotlin/com/bsl90/exp/julius/city/DataPrivate.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `city/data_private.c` +
  `city/data_private.h` в один файл в C-порядке (D1, D9) — KDoc
  файла-заголовка; `data class GodStatus` (9 полей `Int = 0`, D3); 24 класса
  подструктур в C-порядке `city_data_t` (D2): `CityDataBuilding` (26 полей —
  переносится из заглушки без изменений имён), `CityDataFigure` (7),
  `houses` — существующий `HouseDemands`, `CityDataEmperor` (11 полей +
  `gifts: Array<EmperorGift>(3)` + вложенная `Invasion` (7 полей)),
  `CityDataMilitary` (5), `CityDataDistantBattle` (11), `CityDataFinance`
  (16 полей, включая два `FinanceOverview`), `CityDataTaxes` (7 + вложенные
  `Yearly`/`Monthly` по 4), `CityDataPopulation` (полный порт, 28 полей:
  `monthly` → вложенная структура с `values: IntArray(2400)`, `atAge:
  IntArray(100)`, `atLevel: IntArray(20)`, D6), `CityDataLabor` (8 +
  `categories: Array<LaborCategoryData>(10)`), `CityDataMigration` (13),
  `CityDataSentiment` (9), `CityDataHealth` (3), `CityDataRatings` (21 +
  вложенная `CulturePoints` (5)), `CityDataCulture` (5 полей — переносится
  без изменений), `CityDataReligion` (`gods: Array<GodStatus>(5)` + 6),
  `CityDataEntertainment` (12), `CityDataFestival` (9 + вложенные `Planned`
  (3)/`Selected` (2)), `CityDataResource` (массивы `IntArray(RESOURCE_MAX)`/
  `IntArray(RESOURCE_MAX_FOOD)` + вложенная `Granaries` (4) +
  `lastUsedWarehouse`), `CityDataSound` (12), `CityDataTrade` (8),
  `CityDataMap` (4 `MapTile` + `largestRoadNetworks: Array<RoadNetwork>(10)`
  с вложенной структурой `id`/`size`), `CityDataMission` (9), `CityDataUnused`
  (полный перенос блоба, 37 полей, `otherPlayer: IntArray(18068)`, D7);
  `data class CityData` — 24 поля в C-порядке (D9); top-level
  `val cityData = CityData()` (D8). Массивы — `IntArray(N)`/`Array<T>(N) {
  T() }` с точными размерами C (D4); KDoc на русском у каждого объявления
  (C-имя, строки `data_private.h`, `@property` у полей); ловушка `copy()` —
  в KDoc классов с массивами структур; расхождения с C — в KDoc. Верификация:
  файл содержит `GodStatus` + 24 класса подструктур + `CityData` + `cityData`;
  структура соответствует спеке `porting-034-city-data-private`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `city/Buildings.kt` с `cityData.building.*` и
  `city/Culture.kt` с `cityData.culture.*`/`cityData.population.population`);
  при ошибках — исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/data_private.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.