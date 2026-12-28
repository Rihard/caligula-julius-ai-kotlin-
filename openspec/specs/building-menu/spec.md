# building-menu Specification

## Purpose

Порт модуля `building/menu.c` (+ `building/menu.h`) на Kotlin: логика меню
строительства — статическая таблица пунктов меню (18 подменю × 30 слотов),
пересчёт включённости пунктов при обновлении (tutorial-режимы, сценарные
ограничения, доступность ресурсов, настройка циклических храмов) и запросы
меню (количество и следующий включённый пункт, тип пункта, подменю и
включённость по типу, одноразовый флаг изменения).

## Requirements

### Requirement: Таблица пунктов меню

Модуль SHALL содержать статическую таблицу `MENU_BUILDING_TYPE` размером
`BUILD_MENU_MAX` (18) × `BUILD_MENU_ITEM_MAX` (30): в каждой строке — типы
зданий подменю в C-порядке с терминатором 0 в конце. Строки 0–11 — главные
подменю, строки 12–17 — вложенные (фермы, сырьё, мастерские, малые храмы,
большие храмы, форты).

#### Scenario: Состав таблицы

- **WHEN** прочитана строка таблицы `MENU_BUILDING_TYPE` для любого подменю
- **THEN** типы зданий идут в том же порядке, что и в C-таблице
  (`menu.c:11–40`), после последнего типа стоит терминатор 0, остальные слоты
  строки — 0

#### Scenario: Пустые главные подменю

- **WHEN** прочитаны строки 0–11 таблицы
- **THEN** каждая содержит один тип здания (или подменю-заголовок, например
  `MENU_SMALL_TEMPLES`/`MENU_LARGE_TEMPLES`/`MENU_FARMS`/`MENU_RAW_MATERIALS`/
  `MENU_WORKSHOPS`) с терминатором сразу за ним

### Requirement: Включение всех пунктов

`buildingMenuEnableAll()` SHALL установить включённость всех слотов всех
подменю в 1 (используется при загрузке/создании игры до первого обновления).

#### Scenario: После enableAll

- **WHEN** вызвана `buildingMenuEnableAll()`
- **THEN** каждый слот `menuEnabled[sub][item]` (все `sub` 0..17, все `item`
  0..29) равен 1

### Requirement: Пересчёт меню при обновлении

`buildingMenuUpdate()` SHALL пересчитать включённость каждого слота: для
подменю 0–11 слот сначала выставляется в 0, для 12–17 — в 1; затем по режиму
кнопок обучения (`tutorialGetBuildButtons`) вызывается соответствующий набор
правил; затем для каждого слота применяются ресурсные отключения
(`disableResources`); в конце флаг `changed` SHALL быть установлен в 1.

#### Scenario: Обычный режим

- **WHEN** `tutorialGetBuildButtons()` возвращает `TUT_BUILD_NORMAL`
- **THEN** для каждого слота применены правила `enableNormal` (дом/расчистка
  и сценарно-разрешённые типы), затем ресурсные отключения

#### Scenario: Tutorial-режим

- **WHEN** `tutorialGetBuildButtons()` возвращает одно из значений
  `TUT1_BUILD_START`…`TUT2_BUILD_AFTER_450`
- **THEN** для каждого слота применён соответствующий набор tutorial-правил,
  затем ресурсные отключения

#### Scenario: Флаг изменения

- **WHEN** `buildingMenuUpdate()` завершилась
- **THEN** `buildingMenuHasChanged()` вернёт 1 при первом вызове после
  обновления

### Requirement: Правила обычного режима

`enableNormal` SHALL включать слот, если тип слота — диапазон домов
(`HOUSE_VACANT_LOT`…`HOUSE_LUXURY_PALACE`) или `CLEAR_LAND`, либо тип слота
совпадает с одним из сценарно-разрешённых типов из фиксированного списка C
(`menu.c:98–161`) и `scenarioBuildingAllowed(type) != 0`.

#### Scenario: Дом и расчистка

- **WHEN** тип слота — дом в диапазоне `HOUSE_VACANT_LOT`…
  `HOUSE_LUXURY_PALACE` или `CLEAR_LAND`
- **THEN** слот включён (независимо от сценария)

#### Scenario: Сценарно-разрешённый тип

- **WHEN** тип слота совпадает с типом из списка `enableNormal` и
  `scenarioBuildingAllowed(type) != 0`
- **THEN** слот включён

#### Scenario: Циклические храмы

- **WHEN** тип слота — `MENU_SMALL_TEMPLES` или `MENU_LARGE_TEMPLES` и
  `scenarioBuildingAllowed(type) != 0`
- **THEN** включён слот, а первый слот вложенного подменю (15 или 16)
  установлен в значение `configGet(CONFIG_UI_ALLOW_CYCLING_TEMPLES)`

#### Scenario: Триумфальная арка

- **WHEN** тип слота — `TRIUMPHAL_ARCH` и
  `cityBuildingsTriumphalArchAvailable() != 0`
- **THEN** слот включён

### Requirement: Tutorial-наборы правил

Каждый tutorial-набор SHALL включать слот по типу: только дома, расчистка и
фиксированный набор типов, разрешённый сценарием (`scenarioBuildingAllowed(type)
!= 0`); наборы наследуют друг друга цепочкой вызовов.

#### Scenario: TUT1_BUILD_START

- **WHEN** режим — `TUT1_BUILD_START` и тип слота — `WELL` (разрешён
  сценарием)
- **THEN** слот включён; для типа вне набора (например, `SENATE`) — слот
  остаётся выключенным

#### Scenario: Состав наборов

- **WHEN** перечислены типы каждого набора
- **THEN** `TUT1_BUILD_START` — дома, расчистка, колодец, дорога;
  `TUT1_BUILD_AFTER_FIRE` — плюс префектура и рынок;
  `TUT1_BUILD_AFTER_COLLAPSE` — плюс инженерный пост и сенат;
  `TUT2_BUILD_START` — плюс инженерный пост, сенат, рынок, зернохранилище,
  фермы, малые храмы; `TUT2_BUILD_UP_TO_250` — плюс резервуар, акведук,
  фонтан; `TUT2_BUILD_UP_TO_450` — плюс сады, колонию актёров, театр, бани,
  школу; `TUT2_BUILD_AFTER_450` — плюс сырьё, мастерские, склад, форум,
  амфитеатр, школу гладиаторов

#### Scenario: Наследование наборов

- **WHEN** режим — `TUT2_BUILD_AFTER_450`
- **THEN** включены все типы набора `TUT2_BUILD_START` → `UP_TO_250` →
  `UP_TO_450` → `AFTER_450` (наборы наследуют друг друга цепочкой вызовов)

### Requirement: Ресурсные отключения

`disableResources` SHALL выключать слот после основных правил, если тип слота
— ферма сырья и соответствующий ресурс недоступен для производства империей
(`empireCanProduceResource(resource) == 0`), либо тип слота — мастерская и её
готовая продукция недоступна потенциально
(`empireCanProduceResourcePotentially(resource) == 0`).

#### Scenario: Недоступное сырьё

- **WHEN** тип слота — `WHEAT_FARM` и
  `empireCanProduceResource(RESOURCE_WHEAT) == 0`
- **THEN** слот выключен (даже если основное правило его включило)

#### Scenario: Недоступная готовая продукция

- **WHEN** тип слота — `POTTERY_WORKSHOP` и
  `empireCanProduceResourcePotentially(RESOURCE_POTTERY) == 0`
- **THEN** слот выключен

### Requirement: Количество пунктов подменю

`buildingMenuCountItems(submenu)` SHALL вернуть число слотов подменю
`submenu`, у которых включённость равна 1 и тип больше 0.

#### Scenario: Подсчёт включённых

- **WHEN** вызвана для подменю с `k` включёнными непустыми слотами
- **THEN** возвращено `k`

### Requirement: Следующий включённый пункт

`buildingMenuNextIndex(submenu, currentIndex)` SHALL начать с
`currentIndex + 1` и вернуть первый индекс с включённостью 1; при встрече слота
с типом ≤ 0 (терминатор) SHALL вернуть 0; если терминатор не встречен и
включённых нет — вернуть 0.

#### Scenario: Следующий включённый

- **WHEN** в подменю слот `i > currentIndex` включён и всем слотам между
  `currentIndex + 1` и `i − 1` типы > 0
- **THEN** возвращено `i`

#### Scenario: Упор в терминатор

- **WHEN** между `currentIndex + 1` и первым включённым слотом встречается
  слот с типом ≤ 0
- **THEN** возвращено 0 (обход остановлен на терминаторе)

### Requirement: Тип пункта меню

`buildingMenuType(submenu, item)` SHALL вернуть тип здания из таблицы
`MENU_BUILDING_TYPE` для заданных подменю и слота.

#### Scenario: Чтение типа

- **WHEN** вызвана для пары `(submenu, item)`
- **THEN** возвращено `MENU_BUILDING_TYPE[submenu][item]` (0 для пустого
  слота)

### Requirement: Подменю по типу

`buildingMenuForType(type)` SHALL вернуть номер первого подменю, содержащего
тип `type` (обход строк до терминатора), и −1, если тип не найден.

#### Scenario: Тип найден

- **WHEN** тип присутствует в таблице (например, `WELL` в подменю 3)
- **THEN** возвращено наименьшее число подменю с этим типом

#### Scenario: Тип не найден

- **WHEN** тип отсутствует во всех строках таблицы до терминаторов
- **THEN** возвращено −1

### Requirement: Включённость по типу

`buildingMenuIsEnabled(type)` SHALL вернуть включённость слота с типом `type`
(первое совпадение в обходе строк до терминатора) и 0, если тип не найден.

#### Scenario: Тип включён

- **WHEN** тип найден в таблице и его слот включён
- **THEN** возвращено 1

#### Scenario: Тип не найден или выключен

- **WHEN** тип отсутствует в таблице или его слот выключен
- **THEN** возвращено 0

### Requirement: Одноразовый флаг изменения

`buildingMenuHasChanged()` SHALL вернуть 1 и сбросить флаг в 0, если флаг
изменения установлен (после `buildingMenuUpdate`), иначе 0.

#### Scenario: Чтение с сбросом

- **WHEN** после `buildingMenuUpdate()` вызвана `buildingMenuHasChanged()`
  дважды подряд
- **THEN** первый вызов вернул 1, второй — 0

#### Scenario: Начальное состояние

- **WHEN** `buildingMenuHasChanged()` вызвана до первого обновления (C-статик
  `changed = 1`)
- **THEN** возвращено 1