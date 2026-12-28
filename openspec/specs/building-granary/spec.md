# building-granary Specification

## Purpose

Зернохранилища (`building/granary.c`): хранение продовольствия по 100-единичных загрузок (`ONE_LOAD`) с общим счётчиком свободного места (`resource_stored[RESOURCE_NONE]`), добавление/снятие ресурсов, задачи кладовщиков, пересчёт запасов «неполучающих» зернохранилищ, подбор зернохранилища для складирования и получения еды, снятие ресурсов для getting-доставки и события богов — благословение и проклятие складов.

## Requirements

### Requirement: Константы и состояние модуля

Модуль SHALL определить константы `GRANARY_TASK_NONE = -1` и `GRANARY_TASK_GETTING = 0` (из `granary.h`), `MAX_GRANARIES = 100`, `ONE_LOAD = 100`, `UNITS_PER_LOAD = 100`, `CURSE_LOADS = 16`, `INFINITE = 10000` (из `granary.c`) и файловое статическое состояние `non_getting_granaries` (C-структура `granary.c:20–27`) — массив id зданий, счётчик и четыре суммарных запаса продуктов; заполняется только `building_granaries_calculate_stocks`.

#### Scenario: Константы совпадают с C

- **WHEN** модуль скомпилирован
- **THEN** `GRANARY_TASK_NONE = -1`, `GRANARY_TASK_GETTING = 0`, `MAX_GRANARIES = 100`, `ONE_LOAD = 100`, `UNITS_PER_LOAD = 100`, `CURSE_LOADS = 16`, `INFINITE = 10000`

#### Scenario: Состояние недоступно из других файлов

- **WHEN** другой Kotlin-файл пакета обращается к `non_getting_granaries`
- **THEN** состояние видно только внутри файла `Granary.kt` (`private object`) — как C-`static`

### Requirement: Количество еды в зернохранилище

Приватный хелпер `get_amount` (`granary.c:29`) SHALL вернуть количество единиц `resource_stored[resource]` здания, если ресурс — еда (`resource_is_food`: пшеница, овощи, фрукты, мясо) и тип здания — `BUILDING_GRANARY`; иначе 0.

#### Scenario: Еда в зернохранилище

- **WHEN** вызван для зернохранилища и ресурса еды
- **THEN** возвращено `data.granary.resource_stored[resource]`

#### Scenario: Не-еда или не зернохранилище

- **WHEN** ресурс не еда (`RESOURCE_NONE`, железо, оружие, …) или тип здания не `BUILDING_GRANARY`
- **THEN** возвращено 0

### Requirement: Добавление ресурса в зернохранилище

`building_granary_add_resource(granary, resource, is_produced)` SHALL вернуть 0 при `granary.id <= 0`, не-еде, типе не `BUILDING_GRANARY` или нулевом свободном месте; при `is_produced` — увеличить счётчик произведённого продовольствия города на `ONE_LOAD`; затем переместить в ресурс: при свободном месте `<= ONE_LOAD` — весь остаток (свободное место обнуляется), иначе — ровно `ONE_LOAD`; вернуть 1.

#### Scenario: Добавление полной загрузки

- **WHEN** свободное место `> ONE_LOAD`
- **THEN** `resource_stored[resource] += ONE_LOAD`, `resource_stored[RESOURCE_NONE] -= ONE_LOAD`, возвращено 1

#### Scenario: Добавление при остатке места меньше загрузки

- **WHEN** `0 < resource_stored[RESOURCE_NONE] <= ONE_LOAD`
- **THEN** весь остаток перемещён в ресурс, `resource_stored[RESOURCE_NONE] = 0`, возвращено 1

#### Scenario: Нет места / не еда / не зернохранилище / нулевой id

- **WHEN** `resource_stored[RESOURCE_NONE] <= 0` или ресурс не еда или тип не `BUILDING_GRANARY` или `granary.id <= 0`
- **THEN** возвращено 0, запасы не тронуты

#### Scenario: Произведённый ресурс

- **WHEN** `is_produced` истинно и все проверки пройдены
- **THEN** `city_resource_add_produced_to_granary(ONE_LOAD)` вызван до перемещения

### Requirement: Снятие ресурса из зернохранилища

`building_granary_remove_resource(granary, resource, amount)` SHALL вернуть 0 при `amount <= 0`; иначе снять `removed = min(resource_stored[resource], amount)`, уменьшить счётчик еды города (`city_resource_remove_from_granary(resource, removed)`), уменьшить `resource_stored[resource]` на `removed`, увеличить `resource_stored[RESOURCE_NONE]` на `removed` и вернуть остаток `amount − removed` (сколько не удалось снять).

#### Scenario: Снятие целиком

- **WHEN** `resource_stored[resource] >= amount > 0`
- **THEN** снято `amount`, возвращено 0, свободное место увеличено на `amount`

#### Scenario: Частичное снятие

- **WHEN** `resource_stored[resource] < amount`
- **THEN** снято всё имеющееся, возвращено `amount − resource_stored[resource]` (остаток — вход для следующего ресурса в цепочке проклятия)

#### Scenario: Нулевое количество

- **WHEN** `amount <= 0`
- **THEN** возвращено 0, запасы не тронуты

### Requirement: Снятие ресурсов для кладовщика getting-доставки

`building_granary_remove_for_getting_deliveryman(src, dst, *resource)` SHALL выбрать среди четырёх продуктов тот, у которого хранилище `dst` в состоянии `GETTING`, а `src` — нет, и который больше всего хранится в `src`; ограничить `max_amount` сверху 800 и свободным местом `dst`; снять его через `building_granary_remove_resource`; записать ресурс в `*resource`; вернуть число загрузок `max_amount / UNITS_PER_LOAD`.

#### Scenario: Выбор продукта

- **WHEN** у нескольких продуктов состояние `GETTING` у `dst`
- **THEN** выбран продукт с наибольшим запасом в `src` (строго больше текущего максимума)

#### Scenario: Лимиты 800 и свободное место

- **WHEN** `max_amount > 800` или `max_amount > dst.resource_stored[RESOURCE_NONE]`
- **THEN** `max_amount` уменьшен до лимита перед снятием

#### Scenario: Нет подходящего продукта

- **WHEN** ни у одного продукта `dst` не в состоянии `GETTING` (или везде `GETTING` и у `src`)
- **THEN** `max_resource = 0`, снято 0, возвращено 0

### Requirement: Задача кладовщика зернохранилища

`building_granary_determine_worker_task(granary)` SHALL вернуть `GRANARY_TASK_NONE`, если процент рабочих (`calc_percentage`) `< 50`; если у хранилища `empty_all` — индекс первого продукта с ненулевым запасом (иначе `GRANARY_TASK_NONE`); если свободного места нет — `GRANARY_TASK_NONE`; если какой-либо продукт в состоянии `GETTING` и его суммарный запас у «неполучающих» зернохранилищ `> ONE_LOAD` — `GRANARY_TASK_GETTING`; иначе `GRANARY_TASK_NONE`.

#### Scenario: Меньше половины рабочих

- **WHEN** процент рабочих `< 50`
- **THEN** `GRANARY_TASK_NONE` (кладовщик не порождается)

#### Scenario: Вынос еды при empty_all

- **WHEN** процент рабочих `>= 50` и хранилище `empty_all`
- **THEN** возвращён индекс первого продукта с ненулевым запасом (кладовщик выносит еду); если запас пуст — `GRANARY_TASK_NONE`

#### Scenario: Зернохранилище полно

- **WHEN** `empty_all` ложно и `resource_stored[RESOURCE_NONE] <= 0`
- **THEN** `GRANARY_TASK_NONE` (принимать нечего)

#### Scenario: Getting-получение

- **WHEN** есть продукт в состоянии `GETTING` и его суммарный запас у «неполучающих» зернохранилищ `> ONE_LOAD`
- **THEN** `GRANARY_TASK_GETTING`

### Requirement: Пересчёт запасов неполучающих зернохранилищ

`building_granaries_calculate_stocks()` SHALL сбросить `non_getting_granaries` и пройти по зданиям `i = 1..MAX_BUILDINGS − 1`: пропустить не-`IN_USE`/не-`GRANARY` и здания без доступа к дороге; для остальных просуммировать запас продуктов, чьё состояние хранилища не `GETTING`, по продуктам — в `total_storage_*`; если сумма `> ONE_LOAD` — записать `i` в `building_ids[num_items]` и увеличить `num_items` только при `num_items < MAX_GRANARIES − 2` (запись — до проверки границы, as-is с C).

#### Scenario: Сброс состояния

- **WHEN** функция вызвана
- **THEN** `num_items = 0`, все `building_ids` обнулены, все четыре суммы обнулены

#### Scenario: Здание без дороги

- **WHEN** `has_road_access` ложно или `distance_from_entry <= 0`
- **THEN** здание пропущено (в суммы и в `building_ids` не попало)

#### Scenario: Запас выше загрузки

- **WHEN** сумма запасов не-`GETTING` продуктов здания `> ONE_LOAD`
- **THEN** id здания записан в `building_ids[num_items]`; `num_items` увеличен только при `num_items < MAX_GRANARIES − 2`

### Requirement: Подбор зернохранилища для складирования

`building_granary_for_storing` SHALL вернуть 0, если Рим поставляет пшеницу, ресурс не еда или ресурс накоплен в запасе (без `force_on_stockpile`); иначе пройти по зданиям `i = 1..MAX_BUILDINGS − 1`: пропустить не-`IN_USE`/не-`GRANARY`, без дороги, с чужой сетью; при рабочих `< 100`% — `*understaffed` + 1, пропуск; при хранилище `NOT_ACCEPTING`/`empty_all` — пропустить; при месте `>= ONE_LOAD` — запомнить здание с минимумом `calc_distance_with_penalty`; записать `dst`, вернуть id минимума.

#### Scenario: Римская пшеница / не еда / stockpile

- **WHEN** `scenario_property_rome_supplies_wheat` истинно, или ресурс не еда, или `city_resource_is_stockpiled(resource)` и `force_on_stockpile` ложно
- **THEN** возвращено 0

#### Scenario: Недоукомплектованное зернохранилище

- **WHEN** кандидат имеет процент рабочих `< 100`
- **THEN** `*understaffed` увеличен на 1, кандидат пропущен

#### Scenario: Выбор ближайшего с местом

- **WHEN** несколько кандидатов в состоянии `IN_USE` с дорогой, своей сетью дорог, 100% рабочих, принимающим хранилищем и свободным местом `>= ONE_LOAD`
- **THEN** выбран кандидат с минимальным `calc_distance_with_penalty`; `dst` — его центр `(x+1, y+1)`; возвращён его id

#### Scenario: Кандидатов нет

- **WHEN** ни один кандидат не подошёл
- **THEN** `min_building_id = 0` → `building_get(0)` → `dst = (1, 1)`, возвращено 0

### Requirement: Подбор getting-зернохранилища для складирования

`building_getting_granary_for_storing(x, y, resource, distance_from_entry, road_network_id, *dst)` SHALL работать как подбор для складирования, но: проверка stockpile без `force_on_stockpile`; недоукомплектованные здания (`< 100`% рабочих) просто пропускаются (без `understaffed`); кандидат должен иметь состояние хранилища продукта ровно `GETTING` (и не `empty_all`); свободное место — строго больше `ONE_LOAD` (`> ONE_LOAD`).

#### Scenario: Только getting-хранилища

- **WHEN** кандидат имеет состояние хранилища продукта не `GETTING` или `empty_all`
- **THEN** кандидат пропущен

#### Scenario: Строгий порог свободного места

- **WHEN** у кандидата `resource_stored[RESOURCE_NONE] == ONE_LOAD`
- **THEN** кандидат пропущен (нужно строго больше `ONE_LOAD`)

### Requirement: Подбор зернохранилища для получения еды

`building_granary_for_getting(src, *dst)` SHALL вернуть 0, если `src` `empty_all`, Рим поставляет пшеницу или ни один продукт `src` не `GETTING`; иначе пройти по `non_getting_granaries.building_ids`: пропустить с чужой `road_network_id`; посчитать `amount_gettable` — запас кандидата по продуктам `GETTING` у `src`, не-`GETTING` у кандидата; при `> 0` — расстояние `calc_distance_with_penalty` (C-баг: `src->x` дважды — as-is), удвоенное при `<= 400`; выбрать минимум; записать `dst`, вернуть id.

#### Scenario: Нет getting-состояний у src

- **WHEN** `src.empty_all` или Рим поставляет пшеницу или ни один продукт `src` не `GETTING`
- **THEN** возвращено 0

#### Scenario: Штраф за малый запас

- **WHEN** у кандидата `amount_gettable <= 400`
- **THEN** расстояние удвоено перед сравнением с текущим минимумом

#### Scenario: Выбор кандидата

- **WHEN** есть кандидаты с `amount_gettable > 0` в своей сети дорог
- **THEN** выбран кандидат с минимальным (возможно, удвоенным) расстоянием; `dst` — его центр; возвращён его id

### Requirement: Благословение зернохранилищ

`building_granary_bless()` SHALL пройти по зданиям `i = 1..MAX_BUILDINGS − 1`, найти в состоянии `IN_USE` типа `BUILDING_GRANARY` здание с минимальной суммой еды (`get_amount` по `RESOURCE_MIN_FOOD..RESOURCE_MAX_FOOD`) и добавить ему через `building_granary_add_resource` (без пометки «произведено») по 6 загрузок каждой еды: пшеница, овощи, фрукты, мясо — в этом порядке.

#### Scenario: Благословление самому пустому

- **WHEN** есть хотя бы одно зернохранилище в состоянии `IN_USE`
- **THEN** 6 × 4 = 24 вызова добавления по 100 единиц — самому пустому зернохранилищу (минимальная сумма еды)

#### Scenario: Зернохранилищ нет

- **WHEN** ни одно здание не прошло проверку
- **THEN** ничего не добавлено

### Requirement: Проклятие складов и зернохранилищ

`building_granary_warehouse_curse(big)` SHALL найти среди зданий `IN_USE` (`i = 1..MAX_BUILDINGS − 1`) с максимумом `total_stored`: склад — сумма `building_warehouse_get_amount` по ресурсам; зернохранилище — сумма еды / `UNITS_PER_LOAD`; прочие — пропуск. Не найден — выход. При `big`: сообщение `MESSAGE_FIRE` без звука, пожар, взрыв, обновление суши. Иначе: склад — `building_warehouse_remove_resource_curse(CURSE_LOADS)`; зернохранилище — цепочка снятия по 4 продуктам с остатком следующему.

#### Scenario: Большой пожар

- **WHEN** `big` истинно и здание с максимумом найдено
- **THEN** сообщение `MESSAGE_FIRE` без звука, здание уничтожено пожаром, звук взрыва, суша маршрутизации обновлена

#### Scenario: Проклятие склада

- **WHEN** `big` ложен и максимум — склад
- **THEN** `building_warehouse_remove_resource_curse(CURSE_LOADS)` (16 загрузок)

#### Scenario: Проклятие зернохранилища — цепочка остатков

- **WHEN** `big` ложен и максимум — зернохранилище
- **THEN** снято до 1600 единиц пшеницы; остаток (`1600 − removed`) передан как запрос овощей, затем остаток — фруктам, затем — мясу

#### Scenario: Кандидатов нет

- **WHEN** ни одно здание `IN_USE` не является складом или зернохранилищем
- **THEN** выход без изменений