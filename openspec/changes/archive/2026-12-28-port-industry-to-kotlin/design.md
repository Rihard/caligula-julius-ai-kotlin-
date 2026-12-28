# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Уже есть (использовать как есть):**
- `building/Building.kt`: `buildingGet(id)`, `MAX_BUILDINGS = 2000`, поля
  `Building` (`id`, `state`, `x`, `y`, `type`, `subtypeHouseLevel`,
  `roadNetworkId`, `housesCovered`, `roadAccessX`, `roadAccessY`,
  `loadsStored`, `numWorkers`, `outputResourceId`, `hasRoadAccess`,
  `distanceFromEntry`) и `IndustryData` (`progress`, `blessingDaysLeft`,
  `curseDaysLeft`, `hasRawMaterials`, …) — `data.industry: IndustryData?`;
- `building/BuildingState.kt`: `BuildingState.IN_USE`;
- `building/Type.kt`: `BuildingType.WHEAT_FARM(100)` … `PIG_FARM(105)`,
  `WINE_WORKSHOP(110)` … `POTTERY_WORKSHOP(114)`, `MARBLE_QUARRY(106)`;
- `map/BuildingTiles.kt`: `mapBuildingTilesAddFarm(buildingId, x, y,
  cropImageId, progress)`;
- `core/Image.kt`: `imageGroup(group)`, `GROUP_BUILDING_FARM_CROPS = 100`;
- `city/Resource.kt`: `cityResourceIsStockpiled(resource): Boolean` (заглушка,
  всегда `false`);
- `core/Calc.kt`: `calcDistanceWithPenalty(x1, y1, x2, y2, distToEntry1,
  distToEntry2): Int`;
- `map/Point.kt`: `mapPointStoreResult(x, y, point: MapPoint)` (заглушка,
  пишет координаты в точку);
- `building/Figure.kt`: `spawnFigureIndustry` зовёт
  `buildingIndustryHasProducedResource(b) != 0` и
  `buildingIndustryStartNewProduction(b)` — сигнатуры существующих заглушек.

**Отсутствует (нужны заглушки/дополнения):**
- `scenarioPropertyClimate()` — `scenario/property.c:101` (`scenario/
  property.h:46`): возвращает `scenario.climate`. В `scenario/Property.kt`
  есть только `scenarioPropertyRomeSuppliesWheat` (заглушка). Константы
  `CLIMATE_CENTRAL = 0` / `CLIMATE_NORTHERN = 1` / `CLIMATE_DESERT = 2`
  (`scenario/types.h:7–9`) не перенесены;
- `resourceToWorkshopType(resource)` — `game/resource.c:27` (`game/resource.h:75`):
  чистый switch `resource_type → workshop_type`. В `game/Resource.kt` есть
  только константы границ ресурсов и `resourceIsFood`. Публичные константы
  `WORKSHOP_NONE..WORKSHOP_CLAY_TO_POTTERY` (`game/resource.h:55–62`) не
  перенесены (в `Building.kt` есть **приватные** дубликаты пяти из них).

**Существующий `Industry.kt` — заглушка:** `object Industry` с одной
`buildingIsWorkshop` (перенесена при порте `building/animation.c`, вызывается
из `Animation.kt:73`) + две top-level no-op функции
(`buildingIndustryHasProducedResource` → 0, `buildingIndustryStartNewProduction`
→ no-op). Файл переписывается целиком; `object Industry` — артефакт заглушки
(см. D4).

**Особенности C-модуля:**
- 3 константы: `MAX_PROGRESS_RAW = 200`, `MAX_PROGRESS_WORKSHOP = 400`,
  `INFINITE = 10000`;
- 2 static-хелпера: `max_progress` (по `subtype.workshop_type`),
  `update_farm_image` (изображение угодий по `output_resource_id`);
- 11 публичных функций; обходы реестра зданий `for (i = 1; i < MAX_BUILDINGS; i++)`;
- `building_workshop_add_raw_material` — известный баг оригинала («BUG: any
  raw material accepted», комментарий в C);
- `subtype.workshop_type` — поле union `subtype` (`building/building.h:25`);
  в Kotlin union represent-ится отдельными полями, и `buildingCreate` уже
  пишет тип переработки мастерской в `subtypeHouseLevel`
  (`Building.kt:773–791`), а `BuildingState.kt:222` сериализует именно его
  («какое поле union используем — неважно»).

## Goals / Non-Goals

**Goals:**
- Точный перенос семантики `industry.c` в один Kotlin-файл: тот же порядок
  функций (C-порядок, public и private вперемешку), те же границы циклов, те
  же условия пропуска и побочные эффекты;
- Минимальные дополнения двух существующих файлов зависимостей
  (`scenario/Property.kt`, `game/Resource.kt`) — по одному C-модулю на файл;
- Одна правка вызывающего кода (`Animation.kt`) — смена формы вызова
  `buildingIsWorkshop`;
- Компилируемый проект и `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реальная реализация `scenarioPropertyClimate` (появится с портом
  `scenario/data.h` / сценарных данных);
- Перенос остальных функций `scenario/property.c` и `game/resource.c`;
- Публичизация/удаление приватных `WORKSHOP_*`-констант в `Building.kt`
  (они остаются приватными, дублирование значений — как в прецеденте D4
  порта `house`);
- Исправление C-бага `building_workshop_add_raw_material` (сохраняется,
  фиксируется в KDoc);
- Портирование C-вызывающих модулей (`game/tick.c`, `city/gods.c`,
  `figuretype/cartpusher.c`, `city/resource.c`) — Kotlin-вызывающих кода для
  новых функций пока нет.

## Decisions

### D1: `scenarioPropertyClimate` — заглушка в `scenario/Property.kt`

Функция добавляется в существующий `scenario/Property.kt` (модуль
`scenario/property.c` уже частично портирован туда — `scenarioPropertyRomeSuppliesWheat`),
а не в новый файл. Тело-заглушка: `CLIMATE_CENTRAL` (0) — значение
`scenario.climate` в нетронутом static-сценарии (нулевая инициализация).
Константы `CLIMATE_CENTRAL = 0`, `CLIMATE_NORTHERN = 1`, `CLIMATE_DESERT = 2`
переносятся туда же как `const val` (тип `scenario_climate` — enum из
`scenario/types.h`; в C функция возвращает enum, но `Int`-представление
достаточно — сравнение с `CLIMATE_NORTHERN`). KDoc: пометка **заглушка**,
ссылка на `scenario/property.c:101` и последствие (ветка северного климата в
`buildingIndustryUpdateWheatProduction` мертва — пшеница растёт везде).
Альтернатива — enum class `ScenarioClimate`: отклонена, в C-модуле
используется только одно значение; enum появится при порте `scenario/types.h`
целиком.

### D2: `resourceToWorkshopType` — полный перенос чистой функции в `game/Resource.kt`

Чистый switch без зависимостей (`game/resource.c:27–43`) → переносится
**полностью**, не заглушкой, по прецеденту `resourceIsFood` в том же файле
(«чистая функция из незавершённого C-модуля»). Туда же переносятся публичные
константы `WORKSHOP_NONE = 0`, `WORKSHOP_OLIVES_TO_OIL = 1`,
`WORKSHOP_VINES_TO_WINE = 2`, `WORKSHOP_IRON_TO_WEAPONS = 3`,
`WORKSHOP_TIMBER_TO_FURNITURE = 4`, `WORKSHOP_CLAY_TO_POTTERY = 5` (enum
`workshop_type`, `game/resource.h:55–62`) как `const val`. Приватные
`WORKSHOP_*`-константы в `Building.kt` не трогаются (приватные — конфликта
имён нет; публичизация — отдельное изменение, см. Non-Goals). KDoc файла
`game/Resource.kt` дополняется упоминанием новых объявлений.

### D3: `subtype.workshop_type` — чтение через `subtypeHouseLevel`

В Kotlin union `subtype` represent-ится отдельными полями; `buildingCreate`
уже пишет тип переработки мастерской в `subtypeHouseLevel`
(`Building.kt:773–791`), и `BuildingState.kt:222/393` сериализует именно его
(«какое поле union используем — неважно»). `Industry.kt` читает
`b.subtypeHouseLevel` как `subtype.workshop_type` с пометкой в KDoc.
Альтернатива — новое поле `subtypeWorkshopType` в `Building.kt`: отклонена —
`buildingCreate` писал бы значение в два поля (рассинхронизация), либо
переносил бы запись (правка сериализуемого union-представления и модуля
`building` с маркером `.done`) ради косметики имени.

### D4: Top-level функции; `object Industry` расформировывается

Соглашение скилла: top-level `fun` — форма по умолчанию, `object` — только
для модулей с однородным состоянием (у `industry` его нет). Все 11 публичных
функций — top-level с префиксом модуля; `maxProgress` и `updateFarmImage` —
`private fun`. Единственный вызывающий `object Industry` — `Animation.kt:73`
(`Industry.buildingIsWorkshop(b.type)`) → правится на `buildingIsWorkshop(b.type)`
отдельной таской (один файл). Сигнатуры `buildingIndustryHasProducedResource(b:
Building): Int` и `buildingIndustryStartNewProduction(b: Building)` сохраняются
— `Figure.kt` не меняется. Альтернатива — оставить `object Industry` ради
`Animation.kt`: отклонена (антипаттерн по конвенции + рассогласованная форма
API модуля).

### D5: Доступ к `data.industry` — `!!`

В C `b->data.industry.progress` — union-доступ без проверки. В Kotlin
`BuildingData.industry: IndustryData?` (nullable). Образец проекта —
`House.kt` (`data.house!!`): в `Industry.kt` использовать `b.data.industry!!`
(вызовы идут по зданиям с `outputResourceId != 0` / после проверок состояния —
ветка `industry` гарантированно заполнена, как и в C).

### D6: Порядок объявлений — C-порядок

Файл `Industry.kt` строится в порядке C-источника: KDoc файла → константы
(`MAX_PROGRESS_RAW`, `MAX_PROGRESS_WORKSHOP`, `INFINITE`) → `buildingIsFarm`
→ `buildingIsWorkshop` → `maxProgress` (private) → `updateFarmImage` (private)
→ `buildingIndustryUpdateProduction` → `buildingIndustryUpdateWheatProduction`
→ `buildingIndustryHasProducedResource` → `buildingIndustryStartNewProduction`
→ `buildingBlessFarms` → `buildingCurseFarms` → `buildingWorkshopAddRawMaterial`
→ `buildingGetWorkshopForRawMaterialWithRoom` →
`buildingGetWorkshopForRawMaterial`.

### D7: Целочисленные返回值 и параметры

- `buildingIndustryHasProducedResource(b: Building): Int` — 0/1 как в C
  (вызывающий код `Figure.kt` сравнивает с `!= 0`);
- `buildingIsFarm` / `buildingIsWorkshop` — `Boolean` (чистые предикаты,
  как `resourceIsFood`);
- `buildingCurseFarms(bigCurse: Int)` — `Int` (C `int big_curse`, проверка
  `!= 0`);
- `buildingGetWorkshopForRawMaterial[WithRoom](x: Int, y: Int, resource: Int,
  distanceFromEntry: Int, roadNetworkId: Int, dst: MapPoint): Int` — C-указатель
  `map_point *dst` → `MapPoint` (мутируемый параметр, как в
  `buildingDockGetQueueDestination`); возвращает id мастерской или 0.

### D8: Циклы и локальные переменные — C-вид

`for (i in 1 until MAX_BUILDINGS)` — C-`for (i = 1; i < MAX_BUILDINGS; i++)`;
локальные `b`, `dist`, `minDist`, `minBuilding`, `outputType` — с сохранением
C-имён. Единственное отступление: C-локальная `int max` в
`buildingIndustryUpdateProduction` → `maxProgressValue` (имя `max` как
локальная переменная перекрывало бы stdlib-имя функции и путалось с
private-хелпером `maxProgress`); расхождение фиксируется в KDoc.

## Risks / Trade-offs

- [`scenarioPropertyClimate` — заглушка `CLIMATE_CENTRAL`] → ветка северного
  климата в `buildingIndustryUpdateWheatProduction` мертва: пшеница растёт
  даже в северном климате. Принимается: та же категория ограничения, что у
  других заглушек; реальная реализация появится с портом сценарных данных.
  Зафиксировать в KDoc заглушки.
- [`cityResourceIsStockpiled` — заглушка `false`] → проверка «ресурс на
  складе» в обоих `buildingGetWorkshopForRawMaterial*` всегда ложна: сырьё
  ищёт мастерскую даже при наличии на складе. Принимается (заглушка уже
  существует, не вводится этим изменением).
- [`mapPointStoreResult` — заглушка] → пишет координаты в `dst`, static-кэш
  `last` не обновляется; для `industry.c` важен только `dst`. Принимается.
- [C-баг `buildingWorkshopAddRawMaterial`] → любое сырьё принимается
  мастерской без проверки типа. Сохраняется (правило скилла «баг C — сохрани
  поведение и опиши в KDoc»).
- [Дублирование `WORKSHOP_*`-констант (`Building.kt` private и
  `game/Resource.kt` public)] → риск расхождения при будущем рефакторинге.
  Принимается (прецедент D4 порта `house`); при публичизации дубликаты
  удаляются отдельным изменением.
- [Правка `Animation.kt` (модуль с маркером `animation.done`)] → формально
  трогает портированный модуль, но только форму вызова (D4); поведение
  `buildingAnimationOffset` не меняется. Принимается как неизбежное
  следствие расформирования `object Industry`.

## Migration Plan

1. Предварительные проверки: маркер `industry.done` отсутствует; `Industry.kt`
   — заглушка → стратегия «переписать».
2. `scenarioPropertyClimate` + `CLIMATE_*` в `scenario/Property.kt` (один файл).
3. `resourceToWorkshopType` + `WORKSHOP_*` в `game/Resource.kt` (один файл).
4. Переписанный `Industry.kt` (один файл).
5. Правка вызова в `Animation.kt` (один файл).
6. `mvn compile` до зелёной сборки; маркер `original/src/building/industry.done`.
7. После выполнения — архивация change (`openspec archive`).

Откат: вернуть `Industry.kt` из git (заглушка), удалить `scenarioPropertyClimate`
из `Property.kt`, `resourceToWorkshopType`/`WORKSHOP_*` из `Resource.kt`,
вернуть `Industry.buildingIsWorkshop` в `Animation.kt`, удалить маркер.

## Open Questions

Нет.