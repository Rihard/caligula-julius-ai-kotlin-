# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/data_private.c` (3 строки) + `city/data_private.h` (428 строк):**
- `data_private.c:3` — единственное определение `struct city_data_t city_data;`
  (extern-глобал, не static);
- typedef `god_status` (`data_private.h:13–23`): 9 полей
  (`happiness`, `target_happiness`, `wrath_bolts`, `blessing_done`,
  `small_curse_done`, `months_since_festival`, `unused1..3`);
- `extern struct city_data_t { ... } city_data;` (`data_private.h:25–426`):
  24 подструктуры в C-порядке — `building` (26–53), `figure` (54–62),
  `houses` (63, тип `house_demands`), `emperor` (64–87), `military` (88–94),
  `distant_battle` (95–107), `finance` (108–125), `taxes` (126–146),
  `population` (147–184), `labor` (185–195), `migration` (196–210),
  `sentiment` (211–223), `health` (224–228), `ratings` (229–259), `culture`
  (260–266), `religion` (267–275), `entertainment` (276–289), `festival`
  (290–309), `resource` (310–336), `sound` (337–350), `trade` (351–360),
  `map` (361–370), `mission` (371–381), `unused` (382–425);
- `#include` заголовка: `city/emperor.h` (`emperor_gift`), `city/finance.h`
  (`finance_overview`), `city/houses.h` (`house_demands`), `city/labor.h`
  (`labor_category_data`), `city/resource.h` (`RESOURCE_MAX`,
  `RESOURCE_MAX_FOOD`), `map/point.h` (`map_point`, `map_tile`).

**Существующий `city/DataPrivate.kt` — заглушка (173 строки):**
- KDoc: «заглушка C-модуля `city/data_private.c`»; перенесены три
  подструктуры: `CityDataBuilding` (26 полей, change 031),
  `CityDataPopulation` (минимальный порт, 1 поле, change 033),
  `CityDataCulture` (5 полей, change 033);
- `CityData` — 3 поля; глобал `val cityData = CityData()`;
- потребители: `city/Buildings.kt` (`cityData.building.*` — senate/barracks/
  distribution/trade center), `city/Culture.kt` (`cityData.culture.*`,
  `cityData.population.population`).

**Зависимости — что уже есть (проверено поиском по `src/main/kotlin`):**
- `MapPoint` (`x`, `y`) и `MapTile` (`x`, `y`, `gridOffset`) — `map/Point.kt`;
- `HouseDemands` (вложенные `Missing`/`Requiring` + 4 счётчика) —
  `city/Houses.kt:23`;
- `RESOURCE_MAX = 16` — `building/BuildingState.kt:40` (порт `game/resource.h`);
- `RESOURCE_MAX_FOOD = 7` — `game/Resource.kt:37`.

**Зависимости — чего нет (нужны заглушки):**
- `emperor_gift` (`city/emperor.h:10–13`: `int id; int cost;`) — файла
  `city/Emperor.kt` нет вовсе;
- `finance_overview` (`city/finance.h:46–65`: вложенные `income` (4 поля) /
  `expenses` (8 полей), `net_in_out`, `balance`) — в `city/Finance.kt` есть
  функции-заглушки, типа нет;
- `labor_category_data` (`city/labor.h:4–10`: `workers_needed`,
  `workers_allocated`, `buildings`, `priority`, `total_houses_covered`) —
  в `city/Labor.kt` есть функции-заглушки, типа нет.

## Goals / Non-Goals

**Goals:**
- Точный перенос `city/data_private.c` + `city/data_private.h` в один файл
  `DataPrivate.kt`: typedef `god_status`, все 24 подструктуры `city_data_t`
  в C-порядке, глобал `cityData`;
- сохранение существующих подструктур (`CityDataBuilding`, `CityDataCulture`)
  и расширение `CityDataPopulation` до полного порта без смены имён полей —
  потребители `Buildings.kt`/`Culture.kt` компилируются без правок;
- три типа-заглушки зависимостей (`EmperorGift`, `FinanceOverview`,
  `LaborCategoryData`) с KDoc «заглушка» и последствиями;
- `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реализация зависимостей: `city/emperor.c`, `city/finance.c`, `city/labor.c`,
  `city/data.c` (`city_data_init`), `core/buffer.c` (save/load `city_data`) —
  остаются неперенесёнными;
- Функции модулей-владельцев заглушек (`city_emperor_*`, `city_finance_*`,
  `city_labor_*`) — из `Emperor.kt` переносится только тип, нужный
  `data_private.h`; функции добавятся при порте соответствующих модулей;
- Перевод C-потребителей `city_data` (`city/data.c`, `city/gods.c`,
  `window/*`) — ещё не портированы.

## Decisions

### D1: `DataPrivate.kt` переписывается целиком

Существующий файл — заглушка с тремя подструктурами (KDoc «заглушка»).
Точечное дополнение 21 подструктурой оставило бы файл в двух состояниях
(частичный C-порядок + хвост); переписывание целиком даёт единый C-порядок
объявлений. Ценность старого файла сохраняется: `CityDataBuilding` (26 полей)
и `CityDataCulture` (5 полей) переносятся в новый файл без изменений имён,
`CityDataPopulation` расширяется до полного порта (D6). Альтернатива —
дописывать подструктуры в существующий файл по мере порта модулей `city`
(текущая конвенция) — отклонена: задача явно требует полного переноса
(`data_private.h` — это и есть модуль).

### D2: Подструктуры — `data class CityData<Name>`, вложенные структуры — вложенные `data class`

Каждая анонимная C-структура `city_data_t` → `data class CityData<Name>`
(`CityDataFigure`, `CityDataEmperor`, …) в том же файле, в C-порядке полей.
Вложенные C-структуры → вложенные `data class`-ы родителя
(`CityDataEmperor.Invasion`, `CityDataTaxes.Yearly`/`Monthly`,
`CityDataRatings.CulturePoints`, `CityDataFestival.Planned`/`Selected`,
`CityDataResource.Granaries`, `CityDataPopulation.Monthly`,
`CityDataMap.RoadNetwork`) — прецедент `HouseDemands.Missing`/`Requiring`
(`city/Houses.kt`). Альтернатива — top-level классы для всех вложенных
структур: отклонена — 12 лишних имён верхнего уровня без C-аналогов-typedef
(в C они анонимны). Исключение — `houses`: тип `house_demands` имеет
typedef и уже перенесён (`HouseDemands`), используется как есть.

### D3: `god_status` — `data class GodStatus`

Единственный typedef в `data_private.h` (не анонимная структура) →
`data class GodStatus` в том же файле (правило одного модуля: типы `.h` —
в файле `.c`-владельца). 9 полей `Int = 0` в C-порядке; `unused1..3`
сохраняют C-имена (`unused1`, `unused2`, `unused3`) — это поля памяти,
а не пометки «не реализовано».

### D4: Массивы — `IntArray(N)` для скаляров, `Array<T>(N) { T() }` для структур

Правило «Int везде» (type-mapping.md): `int8_t`/`int16_t`/`uint8_t` не
эмулируются, поэтому и массивы скаляров — `IntArray` (прецедент:
`working_dock_ids[10]` → `IntArray(10)` в существующем `CityDataBuilding`).
Массивы структур → `Array<T>(N) { T() }`: `gods` — `Array<GodStatus>(5)`,
`gifts` — `Array<EmperorGift>(3)`, `categories` — `Array<LaborCategoryData>(10)`,
`largest_road_networks` — `Array<RoadNetwork>(10)`. Размер `N` — литерал из C
(`2400`, `100`, `20`, `18068`, …) или существующая константа
(`RESOURCE_MAX`, `RESOURCE_MAX_FOOD`). Ловушка `copy()` у структур в массивах
(`data class` в `Array` отвязывается от ячейки при копировании) фиксируется
в KDoc классов-владельцев массивов.

### D5: Заглушки зависимостей — три файла-владельца

По правилу «файл заглушки — тоже один на C-модуль» (stubs-and-markers.md):
- `city/Emperor.kt` — **новый** файл-заглушка модуля `city/emperor.c`:
  KDoc файла-заголовка + `data class EmperorGift(id, cost)`
  (`emperor.h:10–13`). Функции `city_emperor_*` не переносятся — модулю
  `data_private.h` нужен только тип; функции добавятся при порте
  `city/emperor.c`;
- `city/Finance.kt` — существующий файл-заглушка дополняется типом
  `FinanceOverview` (вложенные `Income`/`Expenses`, `netInOut`, `balance` —
  `finance.h:46–65`); тип ставится перед функциями (порядок объявлений:
  типы → функции);
- `city/Labor.kt` — существующий файл-заглушка дополняется типом
  `LaborCategoryData` (5 полей — `labor.h:4–10`) по тому же правилу.

KDoc каждой заглушки: слово **заглушка**, C-файл реальной реализации, что
делает C, последствие (нулевые дефолты полей до порта модуля). Альтернатива —
объявить три типа внутри `DataPrivate.kt`: отклонена — нарушение правила
одного файла на C-модуль (типы принадлежат `emperor.h`/`finance.h`/`labor.h`).

### D6: `CityDataPopulation` — полный порт (28 полей)

Минимальный порт (1 поле, change 033) заменяется полным: `data_private.h`
переносится целиком, поэтому и подструктура — тоже. Поле `population`
сохраняет имя и тип `Int` — потребитель `city/Culture.kt`
(`cityData.population.population`) компилируется без правок. Вложенная
структура `monthly` (`values[2400]`, `next_index`, `count`) →
`CityDataPopulation.Monthly` (D2). Массивы `at_age[100]`/`at_level[20]` →
`IntArray` (D4).

### D7: Подструктура `unused` — полный перенос блоба

`unused` (`data_private.h:382–425`) — unknown-блок памяти (остатки полей
оригинальной структуры сейва). Переносится полностью как `CityDataUnused`:
все 37 полей в C-порядке, имена полей — как в C (`otherPlayer`,
`unknown00a0`, `unused27d0`, …), массивы — `IntArray` (D4):
`other_player[18068]` → `IntArray(18068)` (~72 КБ — единственный такой
глобал, приемлемо). Альтернатива — минимальный порт (только `factionId`) —
отклонена: задача требует полный перенос заголовка, а байтовая совместимость
блоба важна при порте save/load (`city/data.c`).

### D8: Глобал `cityData` — top-level `val`

`struct city_data_t city_data;` — extern-глобал (не static) → публичный
top-level `val cityData = CityData()` (прецедент — существующая заглушка).
`val`, а не `var`: сам глобал в C не переприсваивается, мутируется только
содержимое (поля `var`). Потребители — модули `city` (текущие: `Buildings.kt`,
`Culture.kt`; будущие: все портируемые модули `city`).

### D9: Порядок объявлений в файле

`DataPrivate.kt`: KDoc файла-заголовка → `GodStatus` (D3) → 24 класса
подструктур в C-порядке `city_data_t` (`CityDataBuilding` → `CityDataFigure`
→ … → `CityDataUnused`) → `CityData` (24 поля в C-порядке) → `cityData`
(D8). Поля `CityData` — в C-порядке, а не в текущем порядке заглушки
(`building`, `population`, `culture`): построчная сверка с
`data_private.h:25–426` упрощается.

## Risks / Trade-offs

- [`other_player[18068]` → `IntArray(18068)` ≈ 72 КБ + `unknown_2c20[1400]`
  и другие массивы] → память одного глобала `cityData`; приемлемо для JVM
  (единственный экземпляр). Принимается: полный перенос — требование задачи.
- [`copy()` у `data class`-ов в массивах (`gods`, `gifts`, `categories`,
  `largest_road_networks`)] → копия отвязывается от ячейки массива; KDoc
  классов-владельцев фиксирует ловушку (правило type-mapping.md).
- [`CityDataPopulation` расширяется с 1 до 28 полей] → риск смены имени поля
  `population`; снимается: имя и тип сохранены (D6), потребитель `Culture.kt`
  компилируется без правок — проверяется на шаге компиляции.
- [Переписывание существующего файла (D1)] → откат тривиален: `git checkout`
  старого `DataPrivate.kt` + `Finance.kt`/`Labor.kt` + удаление `Emperor.kt`
  и маркера.
- [Порядок полей `CityData` меняется с 3-полевого на 24-полевой C-порядок
  (D9)] → позиционный конструктор `CityData(a, b, c)` сломался бы у
  потребителей; потребители используют только именованные поля
  (`cityData.building.*`) — правок не требуется.
- [Три типа-заглушки в файлах-владельцах (D5)] → при порте `city/emperor.c`/
  `city/finance.c`/`city/labor.c` типы остаются на месте (файл-заглушка
  дополняется функциями на месте — прецедент `city/Entertainment.kt`).

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/data_private.done`
   отсутствует; состояние `DataPrivate.kt` зафиксировано (заглушка —
   стратегия «переписать», D1).
2. `city/Emperor.kt`: новый файл-заглушка с типом `EmperorGift` (D5).
3. `city/Finance.kt`: тип `FinanceOverview` (D5).
4. `city/Labor.kt`: тип `LaborCategoryData` (D5).
5. `city/DataPrivate.kt`: полный перенос `data_private.c` + `data_private.h`
   (D1–D4, D6–D9).
6. `mvn compile` до зелёной сборки (включая `Buildings.kt`/`Culture.kt`).
7. Маркер `original/src/city/data_private.done`.
8. После выполнения — архивация change (`openspec archive`).

Откат: вернуть три файла из git, удалить `Emperor.kt` и маркер.

## Open Questions

Нет.