# Design

## Context

См. proposal.md — Why. Аудит Kotlin-реализации (проверен по коду):

**Уже есть — реальная реализация (использовать как есть):**
- `building/Building.kt`: `buildingGet(id)` (реестр `BuildingList.items`),
  `MAX_BUILDINGS = 2000`, data class `Building` со всеми полями, которые
  читает market (`id`, `type`, `state`, `x`, `y`, `size`, `hasRoadAccess`,
  `distanceFromEntry`, `roadNetworkId`); `BuildingData` (nullable-ветки
  union) с `MarketData` (`inventory`, `potteryDemand`, `furnitureDemand`,
  `oilDemand`, `wineDemand`, `fetchInventoryId` — все поля уже перенесены по
  сериализации `building_state.c`) и `GranaryData.resourceStored`;
- `building/Type.kt`: `MARKET(70)`, `GRANARY(71)`, `WAREHOUSE(72)`;
- `building/BuildingState.kt`: `IN_USE(1)`, `INVENTORY_MAX = 8`;
- `game/Resource.kt`: `INVENTORY_WINE(4)`, `INVENTORY_OIL(5)`,
  `INVENTORY_FURNITURE(6)`, `INVENTORY_POTTERY(7)`, `INVENTORY_MIN_FOOD(0)`,
  `INVENTORY_MAX_FOOD(4)`;
- `city/Resource.kt`: enum `ResourceType` (`WHEAT(1)`, `VEGETABLES(2)`,
  `FRUIT(3)`, `MEAT(6)`, `WINE(7)`, `OIL(8)`, `FURNITURE(14)`, `POTTERY(15)`).

**Уже есть — заглушки (вызывать как есть):**
`cityResourceIsStockpiled` (`city/Resource.kt:18`, `false`),
`buildingWarehouseGetAmount` (`building/Warehouse.kt:109`, 0),
`calcMaximumDistance` (`core/Calc.kt:26`, 0),
`scenarioPropertyRomeSuppliesWheat` (`scenario/Property.kt:58`, 0).

**Отсутствует (нужны дополнения):**
- `game/resource.h:39–42,50–51`: `INVENTORY_WHEAT = 0`,
  `INVENTORY_VEGETABLES = 1`, `INVENTORY_FRUIT = 2`, `INVENTORY_MEAT = 3`,
  `INVENTORY_MIN_GOOD = 4`, `INVENTORY_MAX_GOOD = 8` — в Kotlin нет ни одной
  из шести; домашний файл — `game/Resource.kt` (там же живут остальные
  `INVENTORY_*`).

**Состояние порта:**
- `building/Market.kt` — заглушка: единственная функция
  `buildingMarketGetStorageDestination(market): Int = 0` с KDoc «заглушка»
  → переписывается полным портом;
- `original/src/building/market.done` — отсутствует → продолжаем;
- `building/Figure.kt:955` (`spawnFigureMarket`) — уже вызывает
  `buildingMarketGetStorageDestination(b)` и читает
  `(b.data.market ?: MarketData()).fetchInventoryId` (строка 962) —
  вызывающий код портирован.

**Особенности C-модуля:**
- 1 приватная структура `struct resource_data { building_id, distance,
  num_buildings }` (market.c:9–13) — аккумулятор ближайшего здания-
  поставщика; используется как массив `resources[INVENTORY_MAX]` и как
  мутируемый параметр `struct resource_data *data` двух static-хелперов;
- 2 static-хелпера: `update_food_resource`, `update_good_resource`;
- 3 публичные функции; обход реестра `1..MAX_BUILDINGS − 1`;
- C-особенности: ветка вина в блоке «наименьший запас < 50» не обновляет
  `min_stock` (market.c:204–207); резервный блок порогов еды —
  последовательные `if` без `else`, последний подошедший побеждает
  (market.c:209–227); строгое `distance <` (при равенстве побеждает первое
  в порядке реестра); сентинел расстояния 40; `unsigned char
  fetch_inventory_id`; сброс спроса выполняется до проверки `can_go`.

## Goals / Non-Goals

**Goals:**
- Точный перенос семантики `market.c` в один Kotlin-файл: тот же порядок
  объявлений (C-порядок, public и private вперемешку), те же границы циклов,
  те же условия пропуска, побочные эффекты (декремент спроса, запись
  `fetchInventoryId`) и возвращаемые значения, включая C-особенности;
- Одно дополнение `game/Resource.kt` (шесть констант) — новых файлов-
  заглушек не требуется;
- Компилируемый проект и `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реальные реализации заглушек зависимостей (появятся при портах
  `core/calc.c`, `building/warehouse.c`, `city/resource.c`,
  `scenario/property.c`);
- Портирование C-вызывающих модулей (`buildingMarketGetMaxFoodStock` /
  `buildingMarketGetMaxGoodsStock` пока никем не вызываются);
- Исправление C-особенностей (вино без обновления минимума, «последний
  побеждает» в резервном блоке) — сохраняются как есть, фиксируются в KDoc;
- Публичный хелпер `granaryData` из `building/Granary.kt` — в `Market.kt`
  используется локальное null-safe чтение (D4).

## Decisions

### D1: `struct resource_data` — приватный data class `ResourceData` с `var`

Три C-поля присваиваются (`data->num_buildings++`, `data->distance =`,
`data->building_id =`) → все поля `var` (правило «struct → data class»).
Значения по умолчанию: `buildingId = 0`, `numBuildings = 0`,
`distance = 40` — C-цикл инициализации (market.c:68–72) явно ставит
`distance = 40`, это не `memset`-ноль; дефолт воспроизводит его (правило
«осмысленный дефолт с объяснением в KDoc»). Класс `private` — C-структура
file-local. Альтернатива — три параллельных `IntArray`: отклонена (менее
выразительно, в проекте не используется для структур-аккумуляторов).

### D2: Мутируемый параметр `struct resource_data *data` — объект-параметр

`update_food_resource` / `update_good_resource` пишут в структуру через
указатель. Kotlin-объекты — ссылки, мутация видна вызывающему:
`private fun updateFoodResource(data: ResourceData, resource: Int, b:
Building, distance: Int)` (type-mapping: «`struct*` на элемент массива → тот
же var-объект, мутируется на месте»). `const building *b` → `b: Building`
(только чтение). Альтернатива — возвращать новый `ResourceData`: отклонена
(C мутирует на месте, копия отвязала бы элемент массива).

### D3: `market->data.market` — приватный хелпер `marketData(b)`

C-union `building.data` в Kotlin — nullable-поле `BuildingData.market`.
Все три публичные функции обращаются к `data.market`. Прецедент —
`granaryData` (`building/Granary.kt:173`) и запись
`building/BuildingState.kt:317`:
`private fun marketData(b: Building): MarketData = b.data.market ?:
MarketData().also { b.data = b.data.copy(market = it) }`. Альтернатива —
`!!`: отклонена (NPE при пустой ветке union); `(b.data.market ?:
MarketData())` без записи в `b.data` (прецедент `Figure.kt:962`) — отклонён
для функций-писателей: мутации `fetchInventoryId`/demand должны сохраняться
в здании, а не в временной копии.

### D4: `b->data.granary.resource_stored[resource]` — null-safe чтение

В `updateFoodResource` кандидат — `GRANARY`, но `granaryData` из
`Granary.kt` — `private` (file-local). Локальный хелпер не заводится:
inline-чтение `b.data.granary?.resourceStored?.get(resource) ?: 0` с
проверкой `!= 0`. Ловушка фиксируется в KDoc: `b.data.granary?.
resourceStored?.get(resource) != 0` дало бы `true` при `granary == null`
(`null != 0`), поэтому именно `?: 0` до сравнения.

### D5: `struct resource_data resources[INVENTORY_MAX]` — `Array<ResourceData>`

Стектовый C-массив из 8 структур с инициализацией в цикле →
`val resources = Array(INVENTORY_MAX) { ResourceData() }` — factory-
конструктор воспроизводит C-инициализацию (дефолт `distance = 40` из D1).
Индексация — по константам `INVENTORY_*` (как в C).

### D6: C-циклы → Kotlin-диапазоны

`for (i in 1 until MAX_BUILDINGS)` (реестр), `for (i in INVENTORY_MIN_FOOD
until INVENTORY_MAX_FOOD)` (еда), `for (i in INVENTORY_MIN_GOOD until
INVENTORY_MAX_GOOD)` (товары), `for (i in 0 until INVENTORY_MAX)` (все
слоты) — верхняя граница исключается, как в C.

### D7: C-особенности сохраняются как есть

- Ветка вина в блоке «наименьший запас < 50» не обновляет `minStock`
  (market.c:204–207) — переносится дословно, фиксируется в KDoc;
- Резервный блок порогов (пшеница < 600, овощи/фрукты/мясо < 400) —
  последовательные `if` без `else`, последний подошедший вид побеждает
  (market.c:209–227) — переносится дословно, фиксируется в KDoc;
- Строгое `distance < data.distance` — при равенстве расстояний побеждает
  первое здание в порядке реестра;
- Сброс спроса (декремент четырёх demand) выполняется до проверки `can_go`
  и до всех приоритетов — порядок сохраняется;
- `fetch_inventory_id` (`unsigned char`) → `Int` (правило «Int везде»);
- guard `market.id > 0 && market.type == MARKET` в обеих max-stock
  функциях сохраняется (в C — `market->id > 0`).

### D8: Структура файла — C-порядок

`building/Market.kt`: KDoc-шапка файла → `private data class ResourceData`
(D1) → `private fun marketData` (D3) → `buildingMarketGetMaxFoodStock` →
`buildingMarketGetMaxGoodsStock` → `private fun updateFoodResource` →
`private fun updateGoodResource` → `buildingMarketGetStorageDestination` —
порядок объявлений `market.c` (структура первой, затем функции вперемешку
public/private); Kotlin-хелпер `marketData` — рядом с `ResourceData` до
первого использования. KDoc каждой функции: имя C-функции, ссылка на строку
C-исходника, `@param`/`@return`.

### D9: Шесть констант — в `game/Resource.kt`

`INVENTORY_WHEAT = 0`, `INVENTORY_VEGETABLES = 1`, `INVENTORY_FRUIT = 2`,
`INVENTORY_MEAT = 3`, `INVENTORY_MIN_GOOD = 4`, `INVENTORY_MAX_GOOD = 8` —
`const val` top-level в домашнем файле модуля `game/resource.h` (правило
«константа, общая для многих модулей → const val в файле домашнего модуля»;
там же уже живут `INVENTORY_WINE`…`INVENTORY_MAX_FOOD`). Размещение — рядом
с существующими `INVENTORY_*` (еда перед `INVENTORY_WINE`, goods-границы
после `INVENTORY_MAX_FOOD`), KDoc со ссылкой на строки C. Альтернатива —
константы в `building/Market.kt`: отклонена (дом `INVENTORY_*` —
`game/resource.h`, и `INVENTORY_MAX = 8` уже вынесен в
`building/BuildingState.kt` по сериализационной необходимости).

### D10: Заглушки зависимостей вызываются как есть

Новых заглушек не нужно — все четыре зависимости существуют:
`cityResourceIsStockpiled` (`false`), `buildingWarehouseGetAmount` (0),
`calcMaximumDistance` (0), `scenarioPropertyRomeSuppliesWheat` (0).
Последствия (зафиксировать в KDoc `Market.kt`):
- `calcMaximumDistance = 0` → все кандидаты на расстоянии 0: первый
  прошедший фильтр в порядке реестра выигрывает (`0 < 40` — да, далее
  `0 < 0` — нет); выбор по близости вырождается в порядок реестра;
- `scenarioPropertyRomeSuppliesWheat = 0` → зернохранилища не пропускаются
  («Рим не снабжает пшеницей»);
- `buildingWarehouseGetAmount = 0` → товары складов никогда не накапливаются
  (`> 0` — всегда false); кандидаты — только еда зернохранилищ;
- `cityResourceIsStockpiled = false` → проверка складского остатка всегда
  «не складской» (но с `buildingWarehouseGetAmount = 0` не достигает
  влияния).

## Risks / Trade-offs

- [`calcMaximumDistance` — заглушка 0] → выбор склада назначения вырождается
  в первое здание-кандидат в порядке реестра; ветка «ближайший» мертва.
  Принимается: та же категория, что в `port-building-maintenance` (там
  `GetClosestBurningRuin`); реальное поведение вернётся с портом
  `core/calc.c`. Зафиксировать в KDoc.
- [`buildingWarehouseGetAmount` — заглушка 0] → товары (вино/масло/
  керамика/мебель) никогда не становятся причиной довоза; работают только
  приоритеты еды. Принимается; вернётся с портом `building/warehouse.c`.
- [`cityResourceIsStockpiled` — заглушка `false`] → складские остатки
  учитываются как нескладские. Принимается (скрыто за предыдущей заглушкой).
- [`scenarioPropertyRomeSuppliesWheat` — заглушка 0] → зернохранилища
  учитываются всегда, даже когда Рим снабжает пшеницей. Принимается;
  вернётся с портом `scenario/property.c`.
- [`MarketData` — nullable-ветка union] → ленивое создание в `marketData`
  (D3) добавляет запись в `b.data` при первом обращении; в C union всегда
  «присутствует». Принимается: прецедент `granaryData` /
  `BuildingState.kt:317`.
- [`ResourceData` с дефолтом `distance = 40`] → вне C-цикла инициализации
  дефолт отличается от `memset`-нуля. Принимается: воспроизводит C-инициализацию
  (D1), зафиксировано в KDoc класса.
- [C-особенности (вино без минимума, «последний побеждает»)] → выглядит как
  дефект порта. Принимается: точная транслитерация — цель этапа; фиксируется
  в KDoc (D7).

## Migration Plan

1. Предварительные проверки: маркер `market.done` отсутствует (иначе стоп);
   `Market.kt` — заглушка → стратегия «переписать».
2. `game/Resource.kt` — шесть констант `INVENTORY_*` (единственное
   дополнение зависимостей).
3. `building/Market.kt` — полный порт (один файл, C-порядок).
4. `mvn compile` до зелёной сборки; маркер
   `original/src/building/market.done`.
5. После выполнения — архивация change (`openspec archive`).

Откат: вернуть `Market.kt` к заглушке и убрать шесть констант из
`game/Resource.kt` (git), удалить маркер.

## Open Questions

Нет.