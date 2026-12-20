# building-barracks Specification

## Purpose
Определяет поведение казарм (`building/barracks.c`): выборку казармы для доставки оружия, добавление оружия в казарму, создание солдата для легиона с маршрутизацией в военную академию или форт, создание наблюдателя для башни, управление счётчиком запросов наблюдателей и сохранение/загрузку этого счётчика.

## Requirements

### Requirement: Выборка казармы для доставки оружия

Функция выбора казармы под оружие SHALL проверять условия по порядку и возвращать идентификатор казармы только при выполнении всех: тип ресурса — `RESOURCE_WEAPONS`; оружие не накоплено в запасе города; существует хотя бы одна активная казарма; у казармы загружено менее 5 единиц оружия; есть легионы с легионерами; есть доступ по дороге и совпадает сеть дорог. При провале любого условия возвращается 0.

#### Scenario: Ресурс не оружие

- **WHEN** `resource != RESOURCE_WEAPONS`
- **THEN** функция возвращает 0

#### Scenario: Оружие уже в запасе города

- **WHEN** `resource == RESOURCE_WEAPONS` и `cityResourceIsStockpiled(RESOURCE_WEAPONS)` возвращает true
- **THEN** функция возвращает 0

#### Scenario: Нет активной казармы

- **WHEN** оружие не в запасе, но `buildingCountActive(BUILDING_BARRACKS) <= 0`
- **THEN** функция возвращает 0

#### Scenario: Казарма перегружена оружием

- **WHEN** активная казарма есть, но `b->loads_stored >= 5`
- **THEN** функция возвращает 0

#### Scenario: Нет легионов с легионерами

- **WHEN** казарма не перегружена, но `cityMilitaryHasLegionaryLegions()` возвращает false
- **THEN** функция возвращает 0

#### Scenario: Нет доступа по дороге или не та сеть дорог

- **WHEN** легионы есть, но `mapHasRoadAccess` возвращает false или `b->road_network_id != road_network_id`
- **THEN** функция возвращает 0

#### Scenario: Все условия выполнены

- **WHEN** все предыдущие условия пройдены и дорога доступна в той же сети
- **THEN** функция возвращает `b->id`, а в `dst` записана клетка дороги

### Requirement: Добавление оружия в казарму

Функция добавления оружия SHALL увеличивать `loads_stored` казармы только если `barracks->id > 0` (защита от зарезервированной ячейки «недопустимое здание»).

#### Scenario: Казарма с положительным id

- **WHEN** `barracks->id > 0`
- **THEN** `barracks->loads_stored` увеличивается на 1

#### Scenario: Казарма с нулевым id

- **WHEN** `barracks->id == 0`
- **THEN** `barracks->loads_stored` не изменяется

### Requirement: Поиск ближайшего легиона, нуждающегося в солдатах

Статическая функция поиска SHALL пройтись по всем формациям с индекса 1 до `MAX_FORMATIONS` и выбрать ту, что: используется, является легионом, не в далёком бою, имеет потребность в рекрутах, и если тип рекрута — `LEGIONARY`, то в казарме есть оружие. Приоритет: более высокий тип рекрута; при равных типах — меньшее расстояние.

#### Scenario: Формация не используется

- **WHEN** `m->in_use == 0`
- **THEN** формация пропускается

#### Scenario: Формация не легион

- **WHEN** `m->is_legion == 0`
- **THEN** формация пропускается

#### Scenario: Легион в далёком бою

- **WHEN** `m->in_distant_battle != 0`
- **THEN** формация пропускается

#### Scenario: Легион без потребности в рекрутах

- **WHEN** `m->legion_recruit_type == LEGION_RECRUIT_NONE`
- **THEN** формация пропускается

#### Scenario: Нужен легионер, но в казарме нет оружия

- **WHEN** `m->legion_recruit_type == LEGION_RECRUIT_LEGIONARY` и `barracks->loads_stored <= 0`
- **THEN** формация пропускается

#### Scenario: Приоритет по типу рекрута

- **WHEN** две формации подходят, но у одной `legion_recruit_type` выше
- **THEN** выбирается формация с более высоким типом рекрута

#### Scenario: Приоритет по расстоянию при равных типах

- **WHEN** две формации подходят с одинаковым `legion_recruit_type`, но у одной расстояние меньше
- **THEN** выбирается ближайшая

### Requirement: Поиск ближайшей укомплектованной военной академии

Статическая функция поиска SHALL пройтись по всем зданиям с индекса 1 до `MAX_BUILDINGS` и выбрать ближайшую работающую (`BUILDING_STATE_IN_USE`) академию (`BUILDING_MILITARY_ACADEMY`), у которой рабочих не меньше, чем требует модель (`num_workers >= model_get_building(BUILDING_MILITARY_ACADEMY)->laborers`). При равных расстояниях остаётся уже найденная (строгое `<`).

#### Scenario: Академия не работает

- **WHEN** `b->state != BUILDING_STATE_IN_USE`
- **THEN** здание пропускается

#### Scenario: Академия недоукомплектована

- **WHEN** `b->num_workers < model_get_building(BUILDING_MILITARY_ACADEMY)->laborers`
- **THEN** здание пропускается

#### Scenario: Ближайшая укомплектованная академия

- **WHEN** несколько академий подходят, но у одной расстояние меньше
- **THEN** выбирается ближайшая

### Requirement: Создание солдата для легиона

Функция создания солдата SHALL: найти ближайший легион, нуждающийся в солдатах; если найден — создать фигуру, привязать к формации, и если тип фигурки — `FIGURE_FORT_LEGIONARY`, уменьшить `loads_stored` казармы (не уходя в минус). Затем направить солдата в ближайшую укомплектованную академию (если дорога доступна) или в форт. `formation_calculate_figures()` вызывается всегда. Возвращает 1 если солдат зачислен, иначе 0.

#### Scenario: Легион не найден

- **WHEN** `get_closest_legion_needing_soldiers` возвращает 0
- **THEN** вызывается `formation_calculate_figures()`, функция возвращает 0

#### Scenario: Солдат создан, академия с дорогой доступна

- **WHEN** легион найден и ближайшая академия имеет доступ по дороге
- **THEN** фигура создана, `action_state = FIGURE_ACTION_85_SOLDIER_GOING_TO_MILITARY_ACADEMY`, цель — клетка дороги, `destination_grid_offset` вычислен

#### Scenario: Солдат создан, академия без дороги

- **WHEN** легион найден, академия есть, но `map_has_road_access` возвращает false
- **THEN** `action_state = FIGURE_ACTION_81_SOLDIER_GOING_TO_FORT`

#### Scenario: Солдат создан, академии нет

- **WHEN** легион найден, но `get_closest_military_academy` возвращает 0
- **THEN** `action_state = FIGURE_ACTION_81_SOLDIER_GOING_TO_FORT`

#### Scenario: Легионер списывает оружие

- **WHEN** тип фигурки формации — `FIGURE_FORT_LEGIONARY` и `barracks->loads_stored > 0`
- **THEN** `barracks->loads_stored` уменьшается на 1 (не уходит в минус)

### Requirement: Создание наблюдателя для башни

Функция создания наблюдателя SHALL работать только при активном запросе (`tower_sentry_request > 0`). Пройтись по зданиям с индекса 1 до `MAX_BUILDINGS` и найти первую башню, которая: работает, имеет рабочих, свободна, в той же сети дорог, что и казарма. Если башня найдена — создать фигуру, установить действие направления к башне; если дорога доступна — цель — клетка дороги, иначе фигура помечается мёртвой. Башня закрепляется за фигурой в любом случае.

#### Scenario: Запрос не активен

- **WHEN** `tower_sentry_request <= 0`
- **THEN** функция возвращает 0

#### Scenario: Подходящая башня не найдена

- **WHEN** запрос активен, но ни одно здание не подходит под условия
- **THEN** функция возвращает 0

#### Scenario: Башня найдена, дорога доступна

- **WHEN** башня найдена и `map_has_road_access` возвращает true
- **THEN** фигура создана, цель — клетка дороги, башня закреплена за фигурой, функция возвращает 1

#### Scenario: Башня найдена, дороги нет

- **WHEN** башня найдена, но `map_has_road_access` возвращает false
- **THEN** фигура создана и помечена мёртвой (`FIGURE_STATE_DEAD`), башня всё равно закреплена за фигурой, функция возвращает 1

### Requirement: Управление счётчиком запросов наблюдателей

Счётчик `tower_sentry_request` — файловая статическая переменная. Запрос (`building_barracks_request_tower_sentry`) SHALL выставлять его в 2 (не увеличивает). Убывание (`building_barracks_decay_tower_sentry_request`) SHALL уменьшать на 1, только если значение больше 0. Чтение (`building_barracks_has_tower_sentry_request`) SHALL возвращать текущее значение (не булево).

#### Scenario: Запрос выставлен

- **WHEN** вызывается `building_barracks_request_tower_sentry()`
- **THEN** `tower_sentry_request` становится равным 2

#### Scenario: Убывание при положительном значении

- **WHEN** `tower_sentry_request > 0` и вызывается `building_barracks_decay_tower_sentry_request()`
- **THEN** значение уменьшается на 1

#### Scenario: Убывание при нулевом значении

- **WHEN** `tower_sentry_request == 0` и вызывается `building_barracks_decay_tower_sentry_request()`
- **THEN** значение остаётся 0

#### Scenario: Чтение возвращает число

- **WHEN** вызывается `building_barracks_has_tower_sentry_request()`
- **THEN** возвращается текущее значение счётчика (не 0/1)

### Requirement: Сохранение и загрузка состояния

Функции сохранения/загрузки SHALL записывать и читать `tower_sentry_request` через буфер (`buffer_write_i32` / `buffer_read_i32`).

#### Scenario: Сохранение

- **WHEN** вызывается `building_barracks_save_state(buf)`
- **THEN** в буфер записано текущее значение `tower_sentry_request`

#### Scenario: Загрузка

- **WHEN** вызывается `building_barracks_load_state(buf)`
- **THEN** `tower_sentry_request` устанавливается из буфера

### Requirement: Единственный Kotlin-файл и документация

Содержимое `barracks.c` и `barracks.h` SHALL быть перенесены в один Kotlin-файл `src/main/kotlin/com/bsl90/exp/julius/building/Barracks.kt` (package `com.bsl90.exp.julius.building`). Каждая функция, класс и переменная SHALL иметь KDoc-документацию. Незавершённые зависимости MAY быть заглушками, но каждая заглушка SHALL быть явно помечена в KDoc.

#### Scenario: Структура файла

- **WHEN** конвертация завершена
- **THEN** существует единственный `Barracks.kt` в пакете `com.bsl90.exp.julius.building`, содержащий всю логику казарм, и все публичные сущности задокументированы в KDoc

#### Scenario: Заглушка зависимости помечена

- **WHEN** функция обращается к классу или функции, которых ещё нет в Kotlin-реализации
- **THEN** для них создан файл-заглушка с явной пометкой «заглушка» в KDoc

### Requirement: Компиляция как критерий приёмки

Результат конвертации SHALL компилироваться (`mvn compile` без ошибок). Тесты на данном этапе не пишутся.

#### Scenario: Успешная компиляция

- **WHEN** выполнена сборка проекта Maven
- **THEN** `mvn compile` завершается с кодом 0

### Requirement: Маркер обработанного файла

После успешного выполнения всех этапов в `original/src/building/` SHALL лежать пустой файл `barracks.done` — маркер того, что модуль обработан. Оригинальный C-код кроме маркера MAY не изменяться.

#### Scenario: Маркер создан

- **WHEN** все этапы конвертации и компиляции выполнены успешно
- **THEN** существует пустой файл `original/src/building/barracks.done`