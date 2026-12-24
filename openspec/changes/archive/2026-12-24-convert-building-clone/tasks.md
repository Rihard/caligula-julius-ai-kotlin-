# Tasks

## 1. Подготовка и анализ

- [x] 1.1 Прочитать скилл `convert-c-to-kotlin` (SKILL.md + references: type-mapping, module-conventions, stubs-and-markers) и C-исходники `original/src/building/clone.c` / `clone.h`; проверить, что маркера `original/src/building/clone.done` ещё нет (если есть — прервать и сообщить); убедиться, что `Clone.kt` в `src/main/kotlin/com/bsl90/exp/julius/building/` отсутствует (создаётся с нуля) (проверка: `ls original/src/building/clone.done` → not found; `ls src/main/kotlin/com/bsl90/exp/julius/building/Clone.kt` → not found)

## 2. Заглушки зависимостей

- [x] 2.1 Расширить `building/Type.kt` (enum `BuildingType`) 13 константами: `NONE(0)`, `ROAD(5)`, `WALL(6)`, `DRAGGABLE_RESERVOIR(7)`, `AQUEDUCT(8)`, `HOUSE_VACANT_LOT(10)`, `PLAZA(38)`, `GARDENS(39)`, `LOW_BRIDGE(82)`, `SHIP_BRIDGE(83)`, `NATIVE_HUT(88)`, `NATIVE_MEETING(89)`, `BURNING_RUIN(99)` — значения сверить с `original/src/building/type.h`, KDoc-комментарий у каждой по образцу существующих констант (проверка: `grep -c` по Type.kt даёт 53 константы; ни одного дубля значения)
- [x] 2.2 Расширить `Building.kt` полем `subtypeFortFigureType: Int = 0` — представление поля union `subtype.fort_figure_type` (читается в ветке `BUILDING_FORT`); KDoc: тип из C-структуры (`short`), пометка union-алиаса со ссылкой на `subtypeHouseLevel` («тот же union») (проверка: поле существует, компилируется, KDoc содержит «union»)
- [x] 2.3 Расширить `map/Terrain.kt`: 6 констант рельефа `const val` — `TERRAIN_WATER(4)`, `TERRAIN_BUILDING(8)`, `TERRAIN_GARDEN(0x20)`, `TERRAIN_ROAD(0x40)`, `TERRAIN_AQUEDUCT(0x100)`, `TERRAIN_WALL(0x4000)` (из `map/terrain.h`) + заглушка `mapTerrainGet(gridOffset: Int): Int = 0` с KDoc: **заглушка**, C-файл `map/terrain.c`, что делает C (возвращает биты рельефа клетки), последствия (все проверки рельефа в clone.c дают false → `BUILDING_NONE`) (проверка: каждая константа и функция имеют KDoc со словом «заглушка» и именем C-файла)
- [x] 2.4 Создать `map/MapBuilding.kt` (package `com.bsl90.exp.julius.map`) — файл-заглушка модуля `map/building.c`: KDoc-заголовок файла + `mapBuildingAt(gridOffset: Int): Int = 0` с KDoc: **заглушка**, C-файл `map/building.c`, что делает C (идентификатор здания в клетке), последствия (ветка `TERRAIN_BUILDING` в clone.c не срабатывает) (проверка: файл существует, сигнатура совпадает с `map/building.h:12`)
- [x] 2.5 Расширить `map/MapSprite.kt` заглушкой `mapSpriteBridgeAt(gridOffset: Int): Int = 0` с KDoc: **заглушка**, C-файл `map/sprite.c`, что делает C (тип моста в клетке), последствия (ветка моста в clone.c вернёт `BUILDING_LOW_BRIDGE`) (проверка: KDoc содержит «заглушка» и имя C-файла)
- [x] 2.6 Создать `map/MapProperty.kt` (package `com.bsl90.exp.julius.map`) — файл-заглушка модуля `map/property.c`: KDoc-заголовок файла + `mapPropertyIsPlazaOrEarthquake(gridOffset: Int): Int = 0` с KDoc: **заглушка**, C-файл `map/property.c`, что делает C (флаг «площадь или земля после землетрясения»), последствия (дорога без воды всегда → `BUILDING_ROAD`) (проверка: файл существует, сигнатура совпадает с `map/property.h:39`)

## 3. Перенос clone

- [x] 3.1 Создать `src/main/kotlin/com/bsl90/exp/julius/building/Clone.kt` (package `com.bsl90.exp.julius.building`): KDoc-заголовок файла (порт `building/clone.c` + `clone.h`) + private `getCloneTypeFromBuilding(b: Building): BuildingType` + public `buildingCloneTypeFromGridOffset(gridOffset: Int): BuildingType` — построчный перенос C-оригинала в порядке C-файла: проверка дома до switch; ветки RESERVOIR/FORT/NATIVE_*/BURNING_RUIN; внутренний switch по `subtypeFortFigureType` с `else -> BUILDING_NONE`; цепочка `if/else if` по битам рельефа; magic number `> 6` для моста; проверка `building_id != 0` (проверка: каждый блок C имеет соответствующий блок Kotlin; странности оригинала задокументированы в KDoc — дом до switch, fort-подтип без default, порог 6)
- [x] 3.2 Проверить KDoc каждой функции и переменной в `Clone.kt` и расширенных заглушках (`Type.kt`, `Building.kt`, `Terrain.kt`, `MapBuilding.kt`, `MapSprite.kt`, `MapProperty.kt`): описание, `@param`, `@return`, C-имя функции в первой строке (проверка: ни одной публичной сущности без KDoc)

## 4. Компиляция и маркер

- [x] 4.1 Собрать проект: `mvn compile` из корня репозитория; исправить ошибки компиляции до кода выхода 0 (проверка: `mvn compile` → BUILD SUCCESS)
- [x] 4.2 Создать пустой файл `original/src/building/clone.done` (проверка: `ls -la original/src/building/clone.done` — файл существует, размер 0); убедиться, что в `original/` больше ничего не изменено (`git status` показывает только новый маркер и Kotlin-файлы)

## Workflow follow-up

- После ревью: `openspec validate convert-building-clone --strict`, затем архивация change (`openspec-archive-change`) — спека `building-clone` уйдёт в `openspec/specs/`.