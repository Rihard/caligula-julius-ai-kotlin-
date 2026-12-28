# building-storage Specification

## Purpose

Порт модуля `building/storage.c` (+ `building/storage.h`) на Kotlin:
реестр ячеек хранилищ зданий — static-таблица из 200 ячеек
(`in_use`, `building_id`, `building_storage`), жизненный цикл ячейки
(создание, восстановление после undo, удаление), чтение и мутация
состояния хранилища (флаг `empty_all`, состояния ресурсов), сброс
привязок к зданиям и побайтовая сериализация таблицы в буфер.

## Requirements

### Requirement: Состояния хранилища

Модуль SHALL определить три состояния хранилища (порт enum
`building_storage_state`, `building/storage.h:15–19`):
`BUILDING_STORAGE_STATE_ACCEPTING = 0` (принимает ресурсы — значение по
умолчанию, нулевое состояние static-таблицы),
`BUILDING_STORAGE_STATE_NOT_ACCEPTING = 1` (ресурс отключён: stockpile,
mothball) и `BUILDING_STORAGE_STATE_GETTING = 2` (кладовщик идёт за
ресурсом у другого хранилища).

#### Scenario: Значения совпадают с C

- **WHEN** перечислены константы состояний
- **THEN** `BUILDING_STORAGE_STATE_ACCEPTING = 0`,
  `BUILDING_STORAGE_STATE_NOT_ACCEPTING = 1`,
  `BUILDING_STORAGE_STATE_GETTING = 2`

### Requirement: Структура хранилища здания

Модуль SHALL содержать структуру хранилища `BuildingStorage` (порт
`building_storage`, `building/storage.h:24–27`) с двумя полями:
`emptyAll` (C `int empty_all` — флаг «вынести всю еду в другое
зернохранилище», используется только как условие) и `resourceState`
(C `building_storage_state resource_state[RESOURCE_MAX]` — массив
состояний ресурсов). Значения по умолчанию соответствуют нетронутому
(нулевому) состоянию static-таблицы: `emptyAll = 0`, все состояния
ресурсов `BUILDING_STORAGE_STATE_ACCEPTING`.

#### Scenario: Полный набор полей

- **WHEN** перечислены поля `BuildingStorage`
- **THEN** присутствуют `emptyAll` (по умолчанию 0) и `resourceState`
  (массив длины `RESOURCE_MAX`, все элементы по умолчанию 0 =
  `ACCEPTING`)

### Requirement: Таблица ячеек хранилищ

Модуль SHALL содержать приватную (C-`static`) таблицу из `MAX_STORAGES =
200` ячеек (`storage.c:7–17`): каждая ячейка — структура `DataStorage`
(C `struct data_storage`: `inUse` — ячейка занята, `buildingId` — id
привязанного здания, 0 если не привязана, `storage` —
`BuildingStorage`). Индекс 0 не используется (C-циклы идут с 1);
состояние недоступно из других файлов — доступ только через функции
модуля.

#### Scenario: Размер и приватность таблицы

- **WHEN** сверена таблица с C-исходником
- **THEN** таблица содержит 200 ячеек (`MAX_STORAGES = 200`), объявлена
  приватно (видна только внутри файла `Storage.kt`)

### Requirement: Очистка всех ячеек

`buildingStorageClearAll()` (порт `building_storage_clear_all`,
`storage.c:19–22`) SHALL обнулить всю таблицу ячеек: все 200 ячеек
возвращаются в состояние `inUse = 0`, `buildingId = 0`,
`storage` = значения по умолчанию (C `memset` по всей таблице).

#### Scenario: Полная очистка

- **WHEN** вызвана после создания и заполнения ячеек
- **THEN** все ячейки: `inUse = 0`, `buildingId = 0`, `emptyAll = 0`,
  все состояния ресурсов `ACCEPTING`

### Requirement: Сброс привязок building_id

`buildingStorageResetBuildingIds()` (порт
`building_storage_reset_building_ids`, `storage.c:24–46`) SHALL сначала
обнулить `buildingId` у всех ячеек с индексами 1..199 (индекс 0 не
трогается), затем пройти по зданиям с id 1..`MAX_BUILDINGS − 1`: пропустить
здания в состоянии `UNUSED`; для зданий типа `GRANARY` или `WAREHOUSE` с
`storageId != 0` — если ячейка `storages[storageId]` уже привязана
(`buildingId != 0`), привязка повреждена (C-комментарий «corrupt») и
зданию назначается новая ячейка (`buildingId = buildingStorageCreate()`);
иначе ячейка привязывается к зданию (`buildingId = i`).

#### Scenario: Нормальная перепривязка

- **WHEN** здание `GRANARY`/`WAREHOUSE` с `storageId != 0`, а ячейка
  `storages[storageId]` имеет `buildingId = 0`
- **THEN** `storages[storageId].buildingId` установлен в id здания

#### Scenario: Повреждённая привязка

- **WHEN** здание `GRANARY`/`WAREHOUSE` с `storageId != 0`, а ячейка
  `storages[storageId]` уже имеет `buildingId != 0`
- **THEN** зданию назначена новая ячейка (`buildingStorageCreate()`),
  существующая привязка ячейки не тронута

#### Scenario: Прочие здания и UNUSED

- **WHEN** здание в состоянии `UNUSED` или тип не `GRANARY`/`WAREHOUSE`
- **THEN** пропущено без изменений

### Requirement: Создание ячейки хранилища

`buildingStorageCreate()` (порт `building_storage_create`,
`storage.c:48–58`) SHALL найти первый свободный слот с индексами 1..199
(`inUse = 0`), очистить его (нулевое состояние), пометить `inUse = 1` и
вернуть индекс слота; если свободных слотов нет — вернуть 0.

#### Scenario: Создание в первый свободный слот

- **WHEN** вызвана при наличии свободного слота `i` (первого по возрастанию)
- **THEN** слот `i` очищен и помечен `inUse = 1`, возвращено `i`

#### Scenario: Таблица полна

- **WHEN** все слоты 1..199 заняты
- **THEN** возвращено 0, ни одна ячейка не изменена

### Requirement: Восстановление ячейки после undo

`buildingStorageRestore(storageId)` (порт `building_storage_restore`,
`storage.c:60–67`) SHALL вернуть 0, если ячейка `storages[storageId]`
уже занята (`inUse = 1`); иначе пометить `inUse = 1` и вернуть
`storageId`.

#### Scenario: Ячейка свободна

- **WHEN** `storages[storageId].inUse = 0`
- **THEN** `inUse = 1`, возвращено `storageId`

#### Scenario: Ячейка уже занята

- **WHEN** `storages[storageId].inUse = 1`
- **THEN** возвращено 0, состояние ячейки не изменено

### Requirement: Удаление ячейки хранилища

`buildingStorageDelete(storageId)` (порт `building_storage_delete`,
`storage.c:69–72`) SHALL пометить ячейку `storages[storageId]`
освобождённой (`inUse = 0`). Остальные поля ячейки (`buildingId`,
`storage`) не обнуляются — C-`memset` при следующем создании.

#### Scenario: Освобождение ячейки

- **WHEN** вызвана для занятой ячейки
- **THEN** `inUse = 0`, остальные поля не тронуты

### Requirement: Получение хранилища по идентификатору

`buildingStorageGet(storageId)` (порт `building_storage_get`,
`storage.c:74–77`) SHALL вернуть состояние хранилища `storage` ячейки
`storages[storageId]` — сам элемент таблицы (тот же объект, аналог C-
указателя `&data.storages[storage_id].storage`), а не копию: мутации
полей возвращённого экземпляра отражаются в таблице. Проверка границ не
добавляется (C-особенность: выход за границу таблицы —
неопределённое поведение; в Kotlin при недопустимом индексе —
`IndexOutOfBoundsException`).

#### Scenario: Чтение состояния

- **WHEN** вызвана для ячейки с заполненным `storage`
- **THEN** возвращён элемент таблицы — реальные `emptyAll` и
  `resourceState` ячейки

#### Scenario: Мутация через результат

- **WHEN** вызывающий код изменил поле возвращённого экземпляра
- **THEN** изменение видно в таблице ячеек (семантика C-указателя)

### Requirement: Переключение флага empty_all

`buildingStorageToggleEmptyAll(storageId)` (порт
`building_storage_toggle_empty_all`, `storage.c:79–82`) SHALL
переключить флаг `emptyAll` ячейки на противоположный (`1 − emptyAll`:
0 → 1, 1 → 0).

#### Scenario: Переключение

- **WHEN** вызвана при `emptyAll = 0` (или 1)
- **THEN** `emptyAll` стал 1 (соответственно 0)

### Requirement: Циклическая смена состояния ресурса

`buildingStorageCycleResourceState(storageId, resourceId)` (порт
`building_storage_cycle_resource_state`, `storage.c:84–95`) SHALL
перевести состояние ресурса `resourceId` хранилища `storageId` по
циклу: `ACCEPTING → NOT_ACCEPTING → GETTING → ACCEPTING` (иное значение —
остаётся без изменения).

#### Scenario: Полный цикл

- **WHEN** вызвана трижды подряд для одного ресурса
- **THEN** состояние прошло `ACCEPTING → NOT_ACCEPTING → GETTING →
  ACCEPTING`

### Requirement: Все ресурсы «не принимать»

`buildingStorageAcceptNone(storageId)` (порт
`building_storage_accept_none`, `storage.c:97–102`) SHALL установить
состояние всех ресурсов хранилища в диапазоне `RESOURCE_MIN..RESOURCE_MAX
− 1` в `BUILDING_STORAGE_STATE_NOT_ACCEPTING`.

#### Scenario: Сброс всех ресурсов

- **WHEN** вызвана для хранилища с произвольными состояниями ресурсов
- **THEN** все элементы `resourceState[RESOURCE_MIN..RESOURCE_MAX − 1]`
  равны `NOT_ACCEPTING`

### Requirement: Сохранение состояния таблицы в буфер

`buildingStorageSaveState(buf)` (порт `building_storage_save_state`,
`storage.c:104–118`) SHALL записать в буфер все 200 ячеек таблицы в
фиксированном порядке, для каждой ячейки: i32 = 0 (неиспользуемое целое),
i32 `buildingId`, u8 `inUse`, u8 `emptyAll`, `RESOURCE_MAX` байтов
состояний ресурсов (`resourceState[0..RESOURCE_MAX − 1]`), затем 6 байтов
0 (неиспользуемые состояния ресурсов).

#### Scenario: Порядок и ширина полей

- **WHEN** вызвано сохранение в буфер
- **THEN** байты записаны в порядке, идентичном последовательности
  `buffer_write_*`-вызовов `storage.c:106–117`, с теми же ширинами
  (i32 = 4 байта, u8 = 1 байт), для всех 200 ячеек

### Requirement: Загрузка состояния таблицы из буфера

`buildingStorageLoadState(buf)` (порт `building_storage_load_state`,
`storage.c:120–132`) SHALL читать 200 ячеек в том же порядке, что и
сохранение: пропустить 4 байта (неиспользуемое целое), прочитать i32
`buildingId`, u8 `inUse`, u8 `emptyAll`, `RESOURCE_MAX` байтов
состояний ресурсов, пропустить 6 байтов (неиспользуемые состояния);
восстановить поля всех ячеек таблицы.

#### Scenario: Симметрия save/load

- **WHEN** таблица сохранена в буфер и загружена из того же буфера
- **THEN** все ячейки восстановлены: `buildingId`, `inUse`, `emptyAll`,
  `resourceState` равны сохранённым

#### Scenario: Пропуск неиспользуемых байтов

- **WHEN** загрузка доходит до позиции неиспользуемого целого (4 байта)
  или неиспользуемых состояний ресурсов (6 байтов)
- **THEN** буфер сдвинут вперёд на соответствующее количество байт без
  чтения в поле