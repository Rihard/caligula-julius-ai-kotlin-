# building-core Specification

## Purpose
Определяет поведение центрального модуля зданий (`building/building.c`): реестр всех зданий и служебные счётчики, получение здания по идентификатору и обход частей составного здания, создание здания с инициализацией полей по типу, удаление с очисткой связанных данных, поштучное обновление состояний зданий с пересчётами карты, расчёт желательности, предикаты типов, highest-id, счётчики повреждённых домов, полная очистка реестра и сохранение/загрузка состояния реестра.

## Requirements

### Requirement: Реестр зданий и служебные счётчики

Модуль SHALL хранить реестр из `MAX_BUILDINGS` (2000) зданий и служебную структуру счётчиков (`highest_id_in_use`, `highest_id_ever`, `created_sequence`, `incorrect_houses`, `unfixable_houses`). Функция получения по id SHALL возвращать здание реестра по индексу `id` без проверок границ. Функции обхода частей составного здания (`building_main`, `building_next`) SHALL работать по цепочкам `prev_part_building_id` / `next_part_building_id`.

#### Scenario: Получение по id

- **WHEN** вызывается `buildingGet(id)`
- **THEN** возвращается элемент реестра с индексом `id` (без проверки границ и состояния)

#### Scenario: Обход цепочки частей

- **WHEN** вызывается `buildingMain(b)` и у `b.prevPartBuildingId <= 0`
- **THEN** возвращается `b`

#### Scenario: Исчерпание guard'ов цепочки

- **WHEN** цепочка `prevPartBuildingId` не замыкается на 0 менее чем за 9 шагов
- **THEN** возвращается здание реестра с индексом 0

#### Scenario: Следующая часть

- **WHEN** вызывается `buildingNext(b)`
- **THEN** возвращается элемент реестра с индексом `b.nextPartBuildingId`

### Requirement: Создание здания

Функция создания SHALL найти первый свободный слот (индекс от 1: состояние `UNUSED` и слот не занят в undo-реестре) и инициализировать здание: очистка union-данных, `state = CREATED`, `faction_id = 1`, `unknown_value` из city-модуля, `type`, `size` из свойств типа, `created_sequence` из счётчика с инкрементом, `sentiment.house_happiness = 50`, `distance_from_entry = 0`. При отсутствии свободного слота SHALL показываться warning `WARNING_DATA_LIMIT_REACHED` и возвращаться здание с индексом 0.

#### Scenario: Свободный слот найден

- **WHEN** существует слот `i >= 1` с состоянием `UNUSED` и без записи в undo-реестре
- **THEN** здание инициализируется в этом слоте и возвращается

#### Scenario: Лимит зданий

- **WHEN** свободного слота нет
- **THEN** показывается warning `WARNING_DATA_LIMIT_REACHED` и возвращается здание с индексом 0

#### Scenario: Размер дома по типу

- **WHEN** тип здания попадает в диапазон домов
- **THEN** `house_size` равен 1 (SMALL_TENT..MEDIUM_INSULA), 2 (LARGE_INSULA..MEDIUM_VILLA), 3 (LARGE_VILLA..MEDIUM_PALACE) или 4 (LARGE_PALACE..LUXURY_PALACE); иначе 0

#### Scenario: Уровень дома

- **WHEN** тип здания — дом (`buildingIsHouse`)
- **THEN** `subtype.house_level = type - BUILDING_HOUSE_VACANT_LOT`; иначе 0

#### Scenario: Выходной ресурс и тип мастерской

- **WHEN** тип здания — ферма или мастерская из списка switch
- **THEN** выставляется соответствующий `output_resource_id`, а для пяти мастерских — также `subtype.workshop_type`; иначе `output_resource_id = RESOURCE_NONE`

#### Scenario: Зернхранилище

- **WHEN** тип здания — `BUILDING_GRANARY`
- **THEN** `data.granary.resource_stored[RESOURCE_NONE] = 2400`

#### Scenario: Позиционирование и случайные задержки

- **WHEN** здание инициализируется
- **THEN** вычисляются `grid_offset` из `(x, y)`, `house_figure_generation_delay = map_random_get(grid_offset) & 0x7f`, `figure_roam_direction = house_figure_generation_delay & 6`, `fire_proof` из свойств типа, `is_adjacent_to_water` из тайлов

### Requirement: Удаление здания и очистка связанных данных

Функция удаления SHALL сначала очистить связанные данные, затем обнулить всю структуру здания, сохранив `id`. Очистка связанных данных SHALL удалять: хранилище (при `storage_id != 0`), сенат (тип `SENATE`), док (тип `DOCK`), казарму (тип `BARRACKS`, с передачей здания), распределительный центр (тип `DISTRIBUTION_CENTER_UNUSED`), легион форта (тип `FORT`), ипподром (тип `HIPPODROME`). Все проверки независимы (не else-if).

#### Scenario: Полное обнуление с сохранением id

- **WHEN** вызывается удаление здания
- **THEN** связанные данные очищены, структура обнулена, `id` восстановлено

#### Scenario: Здание с хранилищем

- **WHEN** `storage_id != 0`
- **THEN** вызывается удаление хранилища и `storage_id` обнуляется

#### Scenario: Специальные типы

- **WHEN** тип здания — SENATE / DOCK / BARRACKS / DISTRIBUTION_CENTER_UNUSED / FORT / HIPPODROME
- **THEN** вызывается соответствующая функция удаления из city/figure-модуля

### Requirement: Поштучное обновление состояний зданий

Функция обновления состояний SHALL пройти слоты с индекса 1: здание в состоянии `CREATED` переводится в `IN_USE`; затем для зданий, не находящихся в `IN_USE` либо без `house_size`, обрабатываются состояния удаления. Флаги пересчётов (`wall`, `road`, `aqueduct`, `land`) SHALL собираться в цикле и отработать после него.

#### Scenario: Promotion CREATED

- **WHEN** состояние здания — `CREATED`
- **THEN** состояние становится `IN_USE`

#### Scenario: Удаление UNDO / DELETED_BY_PLAYER

- **WHEN** состояние — `UNDO` или `DELETED_BY_PLAYER`
- **THEN** для TOWER/GATEHOUSE выставляются флаги wall+road, для RESERVOIR — aqueduct, для GRANARY — road; вызывается удаление тайлов здания; выставляется флаг land; здание удаляется

#### Scenario: Удаление RUBBLE

- **WHEN** состояние — `RUBBLE` и `house_size != 0`
- **THEN** вызывается удаление дома из населения по `house_population`; здание удаляется

#### Scenario: Удаление DELETED_BY_GAME

- **WHEN** состояние — `DELETED_BY_GAME`
- **THEN** здание удаляется

#### Scenario: Отработка флагов пересчётов

- **WHEN** цикл завершён и выставлен хотя бы один флаг
- **THEN** вызываются соответствующие пересчёты карты: стены, акведуки (аргумент 0), суша, дороги

### Requirement: Обновление желательности зданий

Функция SHALL пройти все слоты с индекса 1, пропуская здания не в состоянии `IN_USE`, и вычислить `desirability`: максимум желательности тайлов по `(x, y, size)`, плюс 10 при соседстве с водой, плюс бонус высоты местности (0 → +0, 1 → +10, 2 → +12, 3 → +14, 4 → +16, прочее → +18).

#### Scenario: Здание не в IN_USE

- **WHEN** состояние здания — не `IN_USE`
- **THEN** желательность не пересчитывается

#### Scenario: Бонусы суммы

- **WHEN** здание в `IN_USE`
- **THEN** `desirability = map_desirability_get_max(x, y, size) + (10 если у воды) + бонус высоты`

### Requirement: Предикаты типов здания

Функция `building_is_house` SHALL возвращать истину для типа в диапазоне `BUILDING_HOUSE_VACANT_LOT..BUILDING_HOUSE_LUXURY_PALACE` (10..29). Функция `building_is_fort` SHALL возвращать истину только для трёх типов: `FORT_LEGIONARIES`, `FORT_JAVELIN`, `FORT_MOUNTED`.

#### Scenario: Дом в диапазоне

- **WHEN** тип здания в диапазоне 10..29
- **THEN** `buildingIsHouse` возвращает true; иначе false

#### Scenario: Форт

- **WHEN** тип здания — один из трёх фортов
- **THEN** `buildingIsFort` возвращает true; иначе false

### Requirement: Highest id и счётчики повреждённых домов

Функция `building_get_highest_id` SHALL возвращать `highest_id_in_use`. Функция `building_update_highest_id` SHALL сбросить `highest_id_in_use` в 0, пройти слоты с индекса 1, найти максимальный индекс здания не в состоянии `UNUSED`, и обновить `highest_id_ever`, если новый highest больше. Функция `building_totals_add_corrupted_house` SHALL увеличить `incorrect_houses` и, при истинном аргументе `unfixable`, — `unfixable_houses`.

#### Scenario: Пересчёт highest id

- **WHEN** вызывается `buildingUpdateHighestId()`
- **THEN** `highest_id_in_use` — максимальный индекс занятного слота (0, если все свободны); `highest_id_ever` обновляется только при превышении

#### Scenario: Повреждённый дом

- **WHEN** вызывается `buildingTotalsAddCorruptedHouse(unfixable)`
- **THEN** `incorrect_houses` увеличен на 1; `unfixable_houses` — только при `unfixable != 0`

### Requirement: Полная очистка реестра

Функция `building_clear_all` SHALL обнулить все `MAX_BUILDINGS` слотов, присвоив каждому его индекс (`id = i`, включая слот 0), и сбросить все пять счётчиков `extra` в 0.

#### Scenario: Очистка с восстановлением id

- **WHEN** вызывается `buildingClearAll()`
- **THEN** каждый слот `i` обнулён с `id = i`; все счётчики `extra` равны 0

### Requirement: Сохранение и загрузка состояния реестра

Функция сохранения SHALL последовательно сериализовать все `MAX_BUILDINGS` зданий через `buildingStateSaveToBuffer`, затем записать `highest_id_in_use`, `highest_id_ever` (+ пропуск 4 байт — странность оригинала), `created_sequence`, `incorrect_houses`, `unfixable_houses`. Функция загрузки SHALL зеркально прочитать все здания через `buildingStateLoadFromBuffer` с восстановлением `id = i` и те же счётчики.

#### Scenario: Порядок записи счётчиков

- **WHEN** вызывается сохранение состояния реестра
- **THEN** после 2000 зданий записаны: highest_id, highest_id_ever + skip 4 байта, sequence, incorrect_houses, unfixable_houses

#### Scenario: Загрузка с восстановлением id

- **WHEN** вызывается загрузка состояния реестра
- **THEN** каждое здание прочитано из буфера и его `id` принудительно равен индексу слота; счётчики `extra` восстановлены из буфера

### Requirement: Единственный Kotlin-файл и документация

Весь модуль (`building.c` + `building.h`) SHALL жить в одном файле `src/main/kotlin/com/bsl90/exp/julius/building/Building.kt`: модульное состояние (реестр, счётчики), все функции — top-level `fun` с camelCase-именами с префиксом модуля, константы — `const val`. Каждая функция, класс и переменная SHALL иметь KDoc на русском с именем C-функции; странности оригинала SHALL быть задокументированы в KDoc.

#### Scenario: Состав файла

- **WHEN** модуль перенесён
- **THEN** `Building.kt` содержит реестр, счётчики и все 16 функций; содержимое не раздроблено по другим файлам (кроме новых файлов-заглушек зависимостей)

#### Scenario: Документация

- **WHEN** проверен `Building.kt` и созданные заглушки
- **THEN** ни одной публичной сущности без KDoc; каждая заглушка помечена словом «заглушка» с указанием C-файла

### Requirement: Компиляция как критерий приёмки

Единственной проверкой корректности SHALL быть успешная компиляция проекта (`mvn compile`); тесты на этом этапе не пишутся.

#### Scenario: Успешная компиляция

- **WHEN** выполнен `mvn compile` из корня репозитория
- **THEN** BUILD SUCCESS (код выхода 0)

### Requirement: Маркер обработанного файла

По завершении всех этапов SHALL существовать пустой файл `original/src/building/building.done` рядом с C-исходником; кроме маркера и Kotlin-файлов, оригинальный код на C SHALL быть нетронут.

#### Scenario: Маркер создан

- **WHEN** модуль перенесён успешно
- **THEN** `original/src/building/building.done` существует и имеет размер 0; `git status` в `original/` показывает только маркер