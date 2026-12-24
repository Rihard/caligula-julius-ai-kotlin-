# Proposal

## Why

Пятый модуль конвертации исходного кода игры Julius (C, папка `original/`) на Kotlin. Модуль клонирования здания — `original/src/building/clone.c` (75 строк) + `clone.h` (1 публичная функция) — определяет, какой тип здания нужно клонировать (перетащить) по смещению клетки карты: он читает рельеф клетки (здание / акведук / стена / сад / дорога с мостом или площадью) и отображает тип найденного здание в «клонируемый» тип (дом → пустой участок, форт → тип форта по подтипу, резервуар → перетаскиваемый резервуар, неклонируемые типы → `BUILDING_NONE`). Это самый «маленький» модуль конвертации по логике, но один из самых «широких» по зависимостям: почти все его вызовы (`map_terrain_get`, `map_building_at`, `map_sprite_bridge_at`, `map_property_is_plaza_or_earthquake`) ещё не портированы — значит, задача в основном про заглушки map-зависимостей и недостающие константы типов.

## What Changes

- Перенести `building_clone_type_from_grid_offset` (публичная) и `get_clone_type_from_building` (статический хелпер) из `original/src/building/clone.c`/`.h` в `src/main/kotlin/com/bsl90/exp/julius/building/Clone.kt` (содержимое `.c` и `.h` — в одном Kotlin-файле), по методологии скилла `convert-c-to-kotlin`. Файла `Clone.kt` ещё нет — создаётся с нуля (случаев «заглушка → переписать» и «реализация → проверить» нет).
- Расширить `building/Type.kt` (enum `BuildingType`) 13 недостающими константами, которые читает/возвращает clone.c: `NONE(0)`, `ROAD(5)`, `WALL(6)`, `DRAGGABLE_RESERVOIR(7)`, `AQUEDUCT(8)`, `HOUSE_VACANT_LOT(10)`, `PLAZA(38)`, `GARDENS(39)`, `LOW_BRIDGE(82)`, `SHIP_BRIDGE(83)`, `NATIVE_HUT(88)`, `NATIVE_MEETING(89)`, `BURNING_RUIN(99)` — значения сверены с `original/src/building/type.h`.
- Расширить `Building.kt` полем `subtypeFortFigureType` — представление поля union `subtype.fort_figure_type` (читается в ветке `BUILDING_FORT` хелпера) по уже принятой конвенции union-алиасов (`subtypeHouseLevel`, `sentimentHouseHappiness`).
- Добавить map-заглушки зависимостей (все — **заглушки** с zero-возвратом до переноса соответствующих C-модулей):
  - `map/Terrain.kt` — константы рельефа (`TERRAIN_BUILDING`, `TERRAIN_WATER`, `TERRAIN_GARDEN`, `TERRAIN_ROAD`, `TERRAIN_AQUEDUCT`, `TERRAIN_WALL` из `map/terrain.h`) и `mapTerrainGet(gridOffset)`;
  - `map/MapBuilding.kt` (новый файл-заглушка модуля `map/building.c`) — `mapBuildingAt(gridOffset)`;
  - `map/MapSprite.kt` — `mapSpriteBridgeAt(gridOffset)`;
  - `map/MapProperty.kt` (новый файл-заглушка модуля `map/property.c`) — `mapPropertyIsPlazaOrEarthquake(gridOffset)`.
- Уже есть в Kotlin и используется как есть: `buildingIsHouse`, `buildingMain`, `buildingGet` (`Building.kt`), `FigureType.FORT_LEGIONARY/JAVELIN/MOUNTED` (`figure/Type.kt`), константы `BuildingType.FORT/RESERVOIR/NATIVE_CROPS/FORT_LEGIONARIES/FORT_JAVELIN/FORT_MOUNTED`.
- Хорошая KDoc-документация каждой функции, класса и переменной.
- Проверка компиляции (`mvn compile`) как единственная проверка корректности — тесты на этом этапе не пишутся.
- Маркер обработки: пустой файл `original/src/building/clone.done` рядом с C-исходником. Если маркер уже существует — задача прерывается с сообщением (проверено: сейчас его нет).

## Capabilities

### New Capabilities

- `building-clone`: определение типа здания для клонирования по смещению клетки карты — ветвление по рельефу (здание / акведук / стена / сад / дорога: мост через воду, площадь или обычная дорога) и отображение типа здания в клонируемый тип (дом → `HOUSE_VACANT_LOT`, форт → тип форта по `subtype.fort_figure_type`, резервуар → `DRAGGABLE_RESERVOIR`, неклонируемые типы → `BUILDING_NONE`, иначе тип как есть).

### Modified Capabilities

<!-- Нет: в openspec/specs/ пока building-animation, building-barracks, building-state-serialization;
     ни одна из них не описывает поведение, которое меняет clone.c. Спека building-core
     (change convert-building-building, не архивирован) описывает модуль building.c —
     clone.c только потребляет его функции, требования не меняются. -->

## Impact

- Код: новый Kotlin-файл `Clone.kt` в `src/main/kotlin/com/bsl90/exp/julius/building/`; расширение `building/Type.kt` (+13 констант), `building/Building.kt` (+1 поле union-алиаса), `map/Terrain.kt` (+константы рельефа, +`mapTerrainGet`), `map/MapSprite.kt` (+`mapSpriteBridgeAt`); новые файлы-заглушки `map/MapBuilding.kt`, `map/MapProperty.kt`.
- Оригинальный код: только новый пустой файл-маркер `original/src/building/clone.done` (единственное изменение в `original/`).
- Зависимости: нет новых; сборка Maven (`pom.xml`), Kotlin.
- Вызывающий C-код (ещё не портирован): модуль размещения здания из меню строительства (`game/build.c` / drag-and-drop) — потребитель `building_clone_type_from_grid_offset`.
- Процесс: пятый модуль конвертации после `animation`, `barracks`, `building_state` (архивные changes) и `building` (change `convert-building-building`, complete, не архивирован).