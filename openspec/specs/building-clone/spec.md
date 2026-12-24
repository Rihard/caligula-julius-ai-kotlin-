# building-clone Specification

## Purpose
Определяет поведение определения типа здания для клонирования по смещению клетки карты (`building/clone.c`): ветвление по рельефу клетки (здание / акведук / стена / сад / дорога с мостом через воду, площадью или обычной) и отображение типа найденного здания в клонируемый тип (дом → пустой участок, форт → тип форта по подтипу, резервуар → перетаскиваемый резервуар, неклонируемые типы → `BUILDING_NONE`).

## Requirements

### Requirement: Определение клонируемого типа по смещению клетки

Публичная функция SHALL возвращать тип здания для клонирования по смещению клетки, ветвясь по битам рельефа в порядке проверок C-оригинала: здание клетки → клонируемый тип здания (см. отдельное требование); акведук → `BUILDING_AQUEDUCT`; стена → `BUILDING_WALL`; сад → `BUILDING_GARDENS`; дорога → мост через воду, площадь или обычная дорога (см. сценарии). Ни один бит не выставлен → `BUILDING_NONE`.

#### Scenario: Клетка с зданием

- **WHEN** у рельефа клетки выставлен бит `TERRAIN_BUILDING` и `map_building_at` возвращает ненулевой идентификатор
- **THEN** возвращается клонируемый тип здания клетки (`building_main(building_get(id))` → отображение типа)

#### Scenario: Клетка с зданием, но пустой идентификатор

- **WHEN** выставлен бит `TERRAIN_BUILDING`, но `map_building_at` возвращает 0
- **THEN** функция не входит в отображение типа и возвращает `BUILDING_NONE`

#### Scenario: Инфраструктурные биты

- **WHEN** бит здания не выставлен и выставлен поочерёдно `TERRAIN_AQUEDUCT`, `TERRAIN_WALL` или `TERRAIN_GARDEN`
- **THEN** возвращаются соответственно `BUILDING_AQUEDUCT`, `BUILDING_WALL`, `BUILDING_GARDENS` (порядок проверок — как в цепочке `else if` C-оригинала)

#### Scenario: Мост через воду

- **WHEN** выставлены биты `TERRAIN_ROAD` и `TERRAIN_WATER`
- **THEN** при `map_sprite_bridge_at > 6` возвращается `BUILDING_SHIP_BRIDGE`, иначе `BUILDING_LOW_BRIDGE`

#### Scenario: Дорога без воды

- **WHEN** выставлен бит `TERRAIN_ROAD` без `TERRAIN_WATER`
- **THEN** при `map_property_is_plaza_or_earthquake` возвращается `BUILDING_PLAZA`, иначе `BUILDING_ROAD`

#### Scenario: Пустая клетка

- **WHEN** ни один из проверенных битов рельефа не выставлен
- **THEN** возвращается `BUILDING_NONE`

### Requirement: Отображение типа здания в клонируемый тип

Статический хелпер отображения SHALL возвращать клонируемый тип по зданию в порядке проверок C-оригинала: дом → `BUILDING_HOUSE_VACANT_LOT`; резервуар → `BUILDING_DRAGGABLE_RESERVOIR`; форт → тип форта по `subtype.fort_figure_type`; неклонируемые типы (native-строения, горящие руины) → `BUILDING_NONE`; иначе — тип здания как есть (см. сценарии).

#### Scenario: Дом

- **WHEN** тип здания попадает в диапазон домов
- **THEN** хелпер возвращает `BUILDING_HOUSE_VACANT_LOT` (проверка дома — до switch, как в C)

#### Scenario: Форт по подтипу

- **WHEN** тип здания — `BUILDING_FORT`
- **THEN** возвращается тип по `subtype.fort_figure_type`: `FIGURE_FORT_LEGIONARY` → `BUILDING_FORT_LEGIONARIES`, `FIGURE_FORT_JAVELIN` → `BUILDING_FORT_JAVELIN`, `FIGURE_FORT_MOUNTED` → `BUILDING_FORT_MOUNTED`; подтип вне трёх перечисленных (например `FIGURE_FORT_STANDARD`) → `BUILDING_NONE`

#### Scenario: Неклонируемые типы

- **WHEN** тип здания — `NATIVE_CROPS`, `NATIVE_HUT`, `NATIVE_MEETING` или `BURNING_RUIN`
- **THEN** хелпер возвращает `BUILDING_NONE`

#### Scenario: Обычный тип

- **WHEN** тип здания не попал ни в одну из предыдущих веток
- **THEN** хелпер возвращает тип здания как есть (например `BUILDING_FARM` → `BUILDING_FARM`)

### Requirement: Единственный Kotlin-файл и документация

Содержимое `clone.c` и `clone.h` SHALL быть перенесены в один Kotlin-файл `Clone.kt` в пакете `com.bsl90.exp.julius.building` (публичная функция и статический хелпер — в порядке C-файла). Каждая функция, класс и переменная SHALL иметь KDoc-документацию. Незавершённые зависимости MAY быть заглушками, но каждая заглушка SHALL быть явно помечена в KDoc (слово «заглушка», имя C-файла реальной реализации, последствия).

#### Scenario: Структура файла

- **WHEN** конвертация завершена
- **THEN** существует единственный Kotlin-файл `Clone.kt` в пакете `com.bsl90.exp.julius.building`, содержащий обе функции (публичную и private-хелпер), и все публичные сущности задокументированы в KDoc

#### Scenario: Заглушка зависимости помечена

- **WHEN** clone.c обращается к функции или константе, которых ещё нет в Kotlin-реализации (`mapTerrainGet`, `mapBuildingAt`, `mapSpriteBridgeAt`, `mapPropertyIsPlazaOrEarthquake`, константы `BuildingType`, поле `subtypeFortFigureType`)
- **THEN** для них создана/дополнена заглушка с явной пометкой «заглушка» в KDoc и указанием C-файла реальной реализации

### Requirement: Компиляция как критерий приёмки

Результат конвертации SHALL компилироваться (`mvn compile` без ошибок). Тесты на данном этапе не пишутся.

#### Scenario: Успешная компиляция

- **WHEN** выполнена сборка проекта Maven
- **THEN** `mvn compile` завершается с кодом 0

### Requirement: Маркер обработанного файла

После успешного выполнения всех этапов в `original/src/building/` SHALL лежать пустой файл `clone.done` — маркер того, что модуль обработан. Оригинальный C-код кроме маркера MAY не изменяться. Если маркер уже существует до начала работы — задача SHALL быть прервана с сообщением.

#### Scenario: Маркер создан

- **WHEN** все этапы конвертации и компиляции выполнены успешно
- **THEN** существует пустой файл `original/src/building/clone.done`

#### Scenario: Маркер уже существует

- **WHEN** перед началом конвертации `original/src/building/clone.done` уже существует
- **THEN** конвертация прерывается и сообщается об этом (файл уже обработан ранее)