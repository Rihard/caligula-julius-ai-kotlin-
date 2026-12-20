# building-state-serialization Specification

## Purpose
Определяет поведение побайтовой сериализации и десериализации состояния здания в буфер (`building/building_state.c`): фиксированный порядок полей common-части структуры `building`, ветвление union-данных по типу здания (house / market / granary / dock / industry / entertainment), padding-байты и skip-окна при чтении, а также сохранение странностей оригинала (union-алиасы полей).

## Requirements

### Requirement: Сохранение common-части состояния здания

Функция сохранения SHALL записывать в буфер все поля common-части структуры `building` в фиксированном порядке, точно соответствующем последовательности `buffer_write_*`-вызовов `building_state_save_to_buffer`: от `state`/`faction_id`/`unknown_value` до `show_on_problem_overlay`, с теми же ширинами типов (u8/i8 = 1 байт, u16/i16 = 2 байта, i32 = 4 байта), нулевыми padding-байтами на местах выравнивания и type-данными между `formation_id` и `tax_income_or_storage` (см. отдельное требование).

#### Scenario: Порядок и ширина полей

- **WHEN** вызывается сохранение состояния здания в буфер
- **THEN** байты записываются в порядке, идентичном последовательности `buffer_write_*`-вызовов в `building_state_save_to_buffer`, с теми же ширинами (u8 = 1 байт, i16/u16 = 2 байта, i32 = 4 байта)

#### Scenario: Padding-байты

- **WHEN** в порядке полей встречается выравнивающий/зарезервированный байт (после `road_network_id`, после `figure_spawn_delay`, два после `has_water_access`, после `loads_stored`, после `house_tax_coverage`)
- **THEN** в буфер записан нулевой байт (аналог `buffer_write_u8(buf, 0)`)

#### Scenario: Union-алиасы при записи

- **WHEN** записываются `subtype` и `sentiment`
- **THEN** записаны значения полей `house_level` и `house_happiness` соответственно (какое именно поле union используется — неважно, задокументировано в KDoc как в оригинале)

### Requirement: Загрузка common-части состояния здания

Функция загрузки SHALL читать поля в том же порядке, что и сохранение, восстанавливая каждое поле из буфера; на месте padding-байтов SHALL выполняться пропуск (`buffer_skip`) соответствующего количества байт без чтения в поле.

#### Scenario: Симметрия save/load

- **WHEN** состояние здания сохранено в буфер и затем загружено из того же буфера
- **THEN** все common-поля загруженного здания равны сохранённым (при корректной реализации буфера)

#### Scenario: Пропуск padding при загрузке

- **WHEN** загрузка доходит до позиции padding-байта
- **THEN** буфер сдвигается вперёд на размер padding без присваивания какому-либо полю

### Requirement: Ветвление type-данных по типу здания

Запись и чтение type-данных SHALL ветвиться по типу здания в порядке проверок C-оригинала: (1) дом — `building_is_house(type)`; (2) `BUILDING_MARKET`; (3) `BUILDING_GRANARY`; (4) `BUILDING_DOCK`; (5) промышленный тип — `output_resource_id != 0` или тип `BUILDING_NATIVE_CROPS` / `BUILDING_SHIPYARD` / `BUILDING_WHARF`; (6) иначе — entertainment-ветка (fallback). Ветви записи и чтения SHALL быть зеркальными: каждая прочитанная/записанная величина и каждый skip-объём совпадают.

#### Scenario: Дом

- **WHEN** тип здания попадает в диапазон домов (`HOUSE_VACANT_LOT..HOUSE_LUXURY_PALACE`)
- **THEN** записываются/читаются: `inventory[INVENTORY_MAX]` (i16), затем 26 u8-полей house-структуры (`theater` … `evolve_text_id`) в порядке оригинала

#### Scenario: Рынок

- **WHEN** тип здания — `BUILDING_MARKET`
- **THEN** записывается/читается: i16-нуль, `inventory[INVENTORY_MAX]` (i16), 4 demand-поля (i16), 3×i16-нулей, `fetch_inventory_id` (u8), 9×u8-нулей; при чтении нули и padding пропускаются через skip

#### Scenario: Зернохранилище

- **WHEN** тип здания — `BUILDING_GRANARY`
- **THEN** записывается/читается: i16-нуль, `resource_stored[RESOURCE_MAX]` (i16), два i32-нуля; при чтении — skip 2 байта, массив, skip 8 байт

#### Scenario: Док

- **WHEN** тип здания — `BUILDING_DOCK`
- **THEN** записывается/читается: `queued_docker_id` (i16), 25×u8-нулей, `num_ships` (u8), 2×u8-нулей, `orientation` (i8), 3×u8-нулей, `docker_ids[3]` (i16), `trade_ship_id` (i16)

#### Scenario: Промышленный тип

- **WHEN** `output_resource_id != 0` или тип — `BUILDING_NATIVE_CROPS` / `BUILDING_SHIPYARD` / `BUILDING_WHARF`
- **THEN** записывается/читается: `progress` (i16), 12×u8-нулей, `has_fish` (u8), 14×u8-нулей, `blessing_days_left` (u8), `orientation` (u8), `has_raw_materials` (u8), 1×u8-нуль, `curse_days_left` (u8), 6×u8-нулей, `fishing_boat_id` (i16)

#### Scenario: Fallback — entertainment

- **WHEN** тип здания не попал ни в одну из предыдущих веток
- **THEN** записывается/читается: 26×u8-нулей, `num_shows` (u8), `days1` (u8), `days2` (u8), `play` (u8), 12×u8-нулей

### Requirement: Определение промышленного типа

Статический хелпер определения промышленного типа SHALL возвращать истину, если `output_resource_id` отличен от нуля, либо тип здания — `BUILDING_NATIVE_CROPS`, `BUILDING_SHIPYARD` или `BUILDING_WHARF`.

#### Scenario: Есть выходной ресурс

- **WHEN** `b.output_resource_id != 0`
- **THEN** хелпер возвращает true (ветка industry)

#### Scenario: Особые типы без выходного ресурса

- **WHEN** `output_resource_id == 0`, но тип — `NATIVE_CROPS`, `SHIPYARD` или `WHARF`
- **THEN** хелпер возвращает true

#### Scenario: Обычный тип

- **WHEN** `output_resource_id == 0` и тип не из перечисленных
- **THEN** хелпер возвращает false

### Requirement: Единственный Kotlin-файл и документация

Содержимое `building_state.c` и `building_state.h` SHALL быть перенесены в один Kotlin-файл в пакете `com.bsl90.exp.julius.building` (имя файла не должно конфликтовать с существующим enum-файлом `BuildingState.kt` — решение фиксируется в design.md). Каждая функция, класс и переменная SHALL иметь KDoc-документацию. Незавершённые зависимости MAY быть заглушками, но каждая заглушка SHALL быть явно помечена в KDoc (слово «заглушка», имя C-файла реальной реализации, последствия).

#### Scenario: Структура файла

- **WHEN** конвертация завершена
- **THEN** существует единственный Kotlin-файл сериализации в пакете `com.bsl90.exp.julius.building`, содержащий обе публичные функции и все статические хелперы, и все публичные сущности задокументированы в KDoc

#### Scenario: Заглушка зависимости помечена

- **WHEN** сериализация обращается к полю или методу, которых ещё нет в Kotlin-реализации (поля `Building`, ветки `BuildingData`, методы `Buffer`)
- **THEN** для них создана/дополнена заглушка с явной пометкой «заглушка» в KDoc

### Requirement: Компиляция как критерий приёмки

Результат конвертации SHALL компилироваться (`mvn compile` без ошибок). Тесты на данном этапе не пишутся.

#### Scenario: Успешная компиляция

- **WHEN** выполнена сборка проекта Maven
- **THEN** `mvn compile` завершается с кодом 0

### Requirement: Маркер обработанного файла

После успешного выполнения всех этапов в `original/src/building/` SHALL лежать пустой файл `building_state.done` — маркер того, что модуль обработан. Оригинальный C-код кроме маркера MAY не изменяться. Если маркер уже существует до начала работы — задача SHALL быть прервана с сообщением.

#### Scenario: Маркер создан

- **WHEN** все этапы конвертации и компиляции выполнены успешно
- **THEN** существует пустой файл `original/src/building/building_state.done`

#### Scenario: Маркер уже существует

- **WHEN** перед началом конвертации `original/src/building/building_state.done` уже существует
- **THEN** конвертация прерывается и сообщается об этом (файл уже обработан ранее)