# Design

## Context

См. proposal.md — Why. Аудит Kotlin-реализации (проверен по коду):

**Уже есть — реальная реализация (использовать как есть):**
- `building/Type.kt`: enum `BuildingType(val value: Int)` — все типы зданий,
  которые читает `menu.c`, КРОМЕ трёх: `BUILDING_MENU_FARMS = 2`,
  `BUILDING_MENU_RAW_MATERIALS = 3`, `BUILDING_MENU_WORKSHOPS = 4`
  (`building/type.h:14–16`) — в Kotlin отсутствуют;
- `city/Resource.kt`: enum `ResourceType(val value: Int)` — все значения
  `RESOURCE_*` (`game/resource.h:13–30`), используемые `disable_resources`
  (WHEAT, VEGETABLES, FRUIT, MEAT, OLIVES, VINES, CLAY, TIMBER, IRON, MARBLE,
  POTTERY, FURNITURE, OIL, WINE, WEAPONS) — перенесены полностью;
- `building/Building.kt`, `building/BuildingState.kt` — реестр зданий
  (меню напрямую не читает, только через зависимости).

**Уже есть — заглушки (вызывать как есть):**
`empireCanProduceResource` (`empire/City.kt:47`, 0),
`configGet` (`core/Config.kt:41`, 0).

**Отсутствует (нужны дополнения):**
- `building/type.h:14–16`: `MENU_FARMS(2)`, `MENU_RAW_MATERIALS(3)`,
  `MENU_WORKSHOPS(4)` — в enum `BuildingType` (`building/Type.kt`);
- `core/config.h:18`: `CONFIG_UI_ALLOW_CYCLING_TEMPLES` — 12-й элемент enum
  `config_key`, значение 11 — в `core/Config.kt` (там же живут
  `CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE = 10` и
  `CONFIG_UI_SHOW_CONSTRUCTION_SIZE = 13`);
- `city/buildings.h:26`: `city_buildings_triumphal_arch_available()` — в
  `city/Buildings.kt` (там же `cityBuildingsBuildTriumphalArch`);
- `empire/city.h:36`: `empire_can_produce_resource_potentially(resource)` — в
  `empire/City.kt` (там же `empireCanProduceResource`);
- `game/tutorial.h:12–21,27`: enum `tutorial_build_buttons`
  (`TUT_BUILD_NORMAL = 0` … `TUT2_BUILD_AFTER_450 = 7`) и
  `tutorial_get_build_buttons()` — в `game/Tutorial.kt` (там же другие
  tutorial-заглушки);
- `scenario/building.h:4`: `scenario_building_allowed(building_type)` —
  домашнего файла `scenario/Building.kt` в Kotlin нет (в `scenario/` только
  `Property.kt` и `ScenarioMap.kt`) → новый файл-заглушка.

**Состояние порта:**
- `building/Menu.kt` — заглушка: единственная функция
  `buildingMenuUpdate()` пустая с KDoc «заглушка» → переписывается полным
  портом;
- `original/src/building/menu.done` — отсутствует → продолжаем;
- `building/ConstructionBuilding.kt:542` — уже вызывает `buildingMenuUpdate()`
  в ветке `TRIUMPHAL_ARCH` (вызывающий код портирован); остальные C-вызывающие
  модули (`window/build_menu.c`, `game/file.c`, `game/tutorial.c`,
  `city/military.c`, `window/city.c`, `window/empire.c`) не портированы.

**Особенности C-модуля:**
- статическая таблица `MENU_BUILDING_TYPE[BUILD_MENU_MAX][BUILD_MENU_ITEM_MAX]`
  (18×30, `menu.c:11–40`) — типы зданий с терминатором 0 в конце каждой
  строки; `BUILD_MENU_ITEM_MAX = 30` — `#define` в `menu.c:9`;
- два file-static состояния: `menu_enabled[18][30]` (нулевая инициализация) и
  `changed = 1` (`menu.c:41–43`);
- enum `build_menu_group` (18 значений, `menu.h:6–26`) — номера подменю;
- 8 публичных функций + 15 static-хелперов; хелперы `enable_*`/`disable_*`
  пишут в слот через указатель `int *enabled`;
- C-особенности: `building_menu_next_index` останавливается на первом слоте с
  типом ≤ 0 и возвращает 0 (терминатор «обрывает» обход, даже если дальше
  есть включённые слоты); `building_menu_for_type` возвращает −1 (sentinel
  для enum); `enable_cycling_temples_if_allowed` пишет в слот 0 вложенного
  подменю (15/16) при каждом совпадении; `building_menu_update` пересчитывает
  подменю 0–11 «с нуля» (сначала 0), а 12–17 — «с единицы»; `changed` —
  read-and-clear в `building_menu_has_changed`.

## Goals / Non-Goals

**Goals:**
- Точный перенос семантики `menu.c` в один Kotlin-файл: тот же порядок
  объявлений (C-порядок), та же таблица 18×30, те же границы циклов, те же
  условия, побочные эффекты (запись `menuEnabled`, `changed`) и возвращаемые
  значения, включая C-особенности (терминатор в `nextIndex`, −1 в
  `forType`, read-and-clear `hasChanged`);
- Шесть дополнений зависимостей (три значения enum, одна константа, три
  заглушки, один новый файл-заглушка) — по одному на домашний C-модуль;
- Компилируемый проект и `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реальные реализации заглушек зависимостей (появятся при портах
  `city/buildings.c`, `empire/city.c`, `game/tutorial.c`,
  `scenario/building.c`, `core/config.c`);
- Портирование C-вызывающих модулей (`window/build_menu.c` и др. — UI-слой
  меню пока никем не рисуется);
- Портирование `BUILDING_MENU_*`-констант в `building/Type.kt` сверх трёх
  недостающих (96/97 уже есть);
- Исправление C-особенностей — сохраняются как есть, фиксируются в KDoc.

## Decisions

### D1: enum `build_menu_group` → Kotlin enum `BuildMenuGroup`

`menu.h:6–26` — 18 именованных значений с явными номерами 0–17. Прецедент —
`BuildingType`/`ResourceType`: `enum class BuildMenuGroup(val value: Int)` с
KDoc-ссылкой на C-константу каждого значения. Внутренние таблицы и функции
(`countItems`, `nextIndex`, `type`, `forType`) работают с `Int`-индексами
подменю (правило «Int везде»): C сам передаёт enum как int. Публичный
`buildingMenuForType` возвращает `Int` (номер подменю или −1) — C-возврат
`build_menu_group` с sentinel −1 не выражается enum-типом. Альтернатива —
возврат enum с `null` при ненайденном: отклонена (C-контракт — именно −1, и
вызывающий код `window/build_menu.c:101` сравнивает результат в switch).

### D2: Таблица и состояние → `Array<IntArray>` 18×30, top-level private

`MENU_BUILDING_TYPE` — `private val MENU_BUILDING_TYPE: Array<IntArray>`
(18 строк по 30 `Int`, терминаторы 0 дописываются явно — C-инициализация
частичными списками дополняет нулями). `menu_enabled` — `private val
menuEnabled: Array<IntArray>` (18×30 нулей — C-статик с нулевой
инициализацией). `changed` — `private var changed = 1` (C-статик
`menu.c:43`). Альтернатива — `Array(18) { IntArray(30) }` с дописыванием
строк: отклонена как менее наглядная (таблица копируется дословно).

### D3: Указатель `int *enabled` → `IntArray` + индекс слота

Хелперы `enable_house`/`enable_if_allowed`/… пишут в слот через
`*enabled = 1`. Kotlin-эквивалент — передача строки и индекса:
`private fun enableIfAllowed(enabled: IntArray, item: Int, menuBuildingType:
Int, type: Int)` с записью `enabled[item] = 1`. Вызов из `buildingMenuUpdate`
— `enableIfAllowed(menuEnabled[sub], item, buildingType, ...)`. Альтернатива
— одноэлементный `IntArray(1)`-holder на слот: отклонена (лишняя аллокация в
двойном цикле 18×30). Типы параметров — `Int` (значения `BuildingType`/
`ResourceType` из таблицы; правило «Int везде», как в C).

### D4: `building_type`/`resource` параметры → `Int`

C-функции принимают enum-типы, но таблица хранит int-значения, и
`buildingMenuType` возвращает их обратно. Все параметры и возвращаемые типы —
`Int` (прецедент: `empireCanProduceResource(resource: Int)`,
`cityResourceCount(resource: Int)`). Связь с enum фиксируется в KDoc.

### D5: `tutorial_build_buttons` → enum `TutorialBuildButtons` + заглушка

`game/tutorial.h:12–21` — enum с явными значениями 0–7. Домашний файл —
`game/Tutorial.kt` (там же `tutorialExtraFireRisk` и другие заглушки):
`enum class TutorialBuildButtons(val value: Int)` со всеми семью значениями +
`TUT_BUILD_NORMAL(0)`, и заглушка `fun tutorialGetBuildButtons(): Int =
TUT_BUILD_NORMAL.value` с KDoc «заглушка». Возврат — `Int` (D4). Последствие:
всегда обычный режим `enableNormal` до порта `game/tutorial.c`. Альтернатива
— enum-возврат: отклонена (D4, единообразие с C-контрактом int).

### D6: `scenario_building_allowed` → новый файл `scenario/Building.kt`, заглушка 1

Домашний C-файл `scenario/building.h` → новый Kotlin-файл
`scenario/Building.kt` (прецедент именования: `scenario/Property.kt` ←
`scenario/property.h`). Заглушка `fun scenarioBuildingAllowed(buildingType:
Int): Int = 1` — «разрешено»: C-дефолт сценария заполняет
`allowed_buildings[i] = 1` (`scenario/editor.c:50`), т.е. в нетронутом
сценарии разрешено всё. Последствие: все сценарно-разрешённые типы меню
включаются (кроме ресурсных отключений). Альтернатива — 0: отклонена (выключила
бы всё меню кроме домов/расчистки — расходилось бы с дефолтным сценарием C).

### D7: `city_buildings_triumphal_arch_available` → заглушка 0 в `city/Buildings.kt`

C-реализация читает `city_data.building.triumphal_arches_available >
triumphal_arches_placed` (`city/buildings.c:112–115`). Заглушка возвращает 0 —
«арок нет» (конвенция «заглушка = нейтральный ноль», как
`cityBuildingsHasSenate`). Последствие: пункт `TRIUMPHAL_ARCH` в меню выключен
до порта `city/buildings.c`. Размещение — рядом с
`cityBuildingsBuildTriumphalArch` (`city/Buildings.kt:215`).

### D8: `empire_can_produce_resource_potentially` → заглушка 0 в `empire/City.kt`

Соседняя функция `empire_can_produce_resource` уже портирована как заглушка
(`empire/City.kt:47`, 0). Новая `empireCanProduceResourcePotentially(resource:
Int): Int = 0` — рядом, с KDoc «заглушка» и ссылкой на `empire/city.h:36`.
Последствие: все пять мастерских выключены в меню (как и фермы сырья — через
`empireCanProduceResource = 0`).

### D9: `CONFIG_UI_ALLOW_CYCLING_TEMPLES = 11` в `core/Config.kt`

12-й элемент enum `config_key` (`core/config.h:6–25`): 0-based позиция 11.
`const val` top-level рядом с `CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE = 10`
(позиция 10) — KDoc со ссылкой на строку C и позицией в enum (прецедент D9
порта market). `configGet` уже существует (заглушка 0) → первый слот
вложенных подменю храмов (15/16, слот 0) всегда выключен до порта
`core/config.c`.

### D10: Структура файла — C-порядок

`building/Menu.kt`: KDoc-шапка файла → `enum class BuildMenuGroup` (D1, из
`menu.h`) → `const val BUILD_MENU_ITEM_MAX = 30` (`menu.c:9`) →
`private val MENU_BUILDING_TYPE` (D2) → `private val menuEnabled` (D2) →
`private var changed` (D2) → функции в порядке `menu.c`:
`buildingMenuEnableAll` → `enableHouse` → `enableClear` →
`enableCyclingTemplesIfAllowed` → `enableIfAllowed` → `disableRaw` →
`disableFinished` → `enableNormal` → `enableTutorial1Start` →
`enableTutorial1AfterFire` → `enableTutorial1AfterCollapse` →
`enableTutorial2Start` → `enableTutorial2UpTo250` → `enableTutorial2UpTo450` →
`enableTutorial2After450` → `disableResources` → `buildingMenuUpdate` →
`buildingMenuCountItems` → `buildingMenuNextIndex` → `buildingMenuType` →
`buildingMenuForType` → `buildingMenuIsEnabled` → `buildingMenuHasChanged`.
KDoc каждого объявления: имя C-функции, ссылка на строку C-исходника,
`@param`/`@return`, последствия заглушек зависимостей.

### D11: Заглушки зависимостей вызываются как есть

Новых заглушек внутри `Menu.kt` не нужно — все шесть дополнений (D5–D9 + три
значения enum) живут в своих домашних файлах. Последствия (зафиксировать в
KDoc `Menu.kt`):
- `tutorialGetBuildButtons = TUT_BUILD_NORMAL` → всегда ветка `enableNormal`;
- `scenarioBuildingAllowed = 1` → все типы из списков включаются;
- `cityBuildingsTriumphalArchAvailable = 0` → `TRIUMPHAL_ARCH` выключен;
- `empireCanProduceResource = 0` → все десять ферм сырья выключены;
- `empireCanProduceResourcePotentially = 0` → все пять мастерских выключены;
- `configGet(CONFIG_UI_ALLOW_CYCLING_TEMPLES) = 0` → слот 0 подменю 15/16
  (первый малый/большой храм) выключен.

## Risks / Trade-offs

- [`scenarioBuildingAllowed` — заглушка 1] → сценарные ограничения меню не
  действуют: разрешено всё. Принимается: воспроизводит дефолтный сценарий C
  (`scenario/editor.c:50`); реальное поведение вернётся с портом
  `scenario/building.c`. Зафиксировать в KDoc.
- [`empireCanProduceResource`/`Potentially` — заглушки 0] → фермы и мастерские
  выключены в меню всегда. Принимается: та же категория, что в
  `port-building-market` (`cityResourceIsStockpiled`); вернётся с портами
  `empire/city.c`.
- [`cityBuildingsTriumphalArchAvailable` — заглушка 0] → пункт триумфальной
  арки выключен, хотя `ConstructionBuilding.kt:542` уже вызывает
  `buildingMenuUpdate` после её постройки. Принимается; вернётся с портом
  `city/buildings.c`.
- [`tutorialGetBuildButtons` — заглушка `TUT_BUILD_NORMAL`] → tutorial-наборы
  недостижимы. Принимается; вернётся с портом `game/tutorial.c`.
- [`configGet` — заглушка 0] → циклические храмы выключены (слот 0 подменю
  15/16). Принимается; вернётся с портом `core/config.c`.
- [Три новых значения `BuildingType`] → enum расширяется в середине
  (значения 2–4 между `NONE(0)` и `ROAD(5)`); Kotlin-enum не требует
  непрерывности, порядок слот — по возрастанию value. Принимается: C-таблица
  и `enableNormal` ссылаются на эти типы напрямую.
- [`changed` — top-level mutable state] → глобальное состояние файла, как в C
  (`menu.c:43`). Принимается: точный перенос; альтернатива (объект-носитель)
  отклонена — в проекте нет precedent-обёрток для file-static.

## Migration Plan

1. Предварительные проверки: маркер `menu.done` отсутствует (иначе стоп);
   `Menu.kt` — заглушка → стратегия «переписать».
2. Дополнения зависимостей (по одному файлу на таску): `building/Type.kt`
   (три значения enum), `core/Config.kt` (константа), `city/Buildings.kt`
   (заглушка), `empire/City.kt` (заглушка), `game/Tutorial.kt` (enum +
   заглушка), `scenario/Building.kt` (новый файл-заглушка).
3. `building/Menu.kt` — полный порт (один файл, C-порядок, D10).
4. `mvn compile` до зелёной сборки; маркер
   `original/src/building/menu.done`.
5. После выполнения — архивация change (`openspec archive`).

Откат: вернуть `Menu.kt` к заглушке, убрать дополнения из `Type.kt`,
`Config.kt`, `Buildings.kt`, `City.kt`, `Tutorial.kt`, удалить
`scenario/Building.kt` и маркер (git).

## Open Questions

Нет.