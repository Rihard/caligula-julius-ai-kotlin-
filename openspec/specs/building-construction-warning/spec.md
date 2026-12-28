# building-construction-warning Specification

## Purpose

Предупреждения размещения здания — набор «мягких» проверок при постройке (дорога, вода, работники, рынок, казармы, оружие, стена, доступность ресурсов для мастерских, продовольствие, резервуар), из которых показывается не более одного предупреждения на проверку: первое сработавшее предупреждение блокирует остальные проверки через файловый флаг `hasWarning`.

## Requirements

### Requirement: Сброс предупреждений

Публичная функция `buildingConstructionWarningReset()` SHALL сбросить флаг показанного предупреждения (`hasWarning = 0`), чтобы следующий цикл проверок снова мог показать предупреждение. Вызывается из кода размещения (`building/construction.c:565`) перед серией проверок.

#### Scenario: Сброс

- **WHEN** `buildingConstructionWarningReset()` вызвана после показа предупреждения
- **THEN** `hasWarning` равен 0 и следующая проверка может показать предупреждение

### Requirement: Показ предупреждения и флаг

Хелпер `show(warning)` SHALL всегда вызывать `cityWarningShow(warning)` и устанавливать `hasWarning = 1`. Флаг `hasWarning` — единственная защита от повторного показа: каждая проверка-хелпер выполняется только при `hasWarning == 0`, поэтому первое сработавшее предупреждение блокирует последующие проверки; исключение — проверки доступности ресурсов мастерских, которые показывают основное предупреждение и одно уточняющее (совет) подряд.

#### Scenario: Показ первого предупреждения

- **WHEN** проверка-хелпер при `hasWarning == 0` выполняет условие и вызывает `show(warning)`
- **THEN** `cityWarningShow(warning)` вызвана и `hasWarning` равен 1

#### Scenario: Последующие проверки заблокированы

- **WHEN** `hasWarning == 1` и начинается следующая проверка-хелпер
- **THEN** проверка немедленно завершается без вызова `cityWarningShow`

### Requirement: Проверка всех предупреждений

Публичная функция `buildingConstructionWarningCheckAll(type, x, y, size)` SHALL выполнить 17 проверок в порядке C-оригинала (`construction_warning.c:251–274`). Порядок значим: при заблокированном флаге выполняется первая сработавшая проверка.

#### Scenario: Порядок проверок

- **WHEN** `buildingConstructionWarningCheckAll(type, x, y, size)` вызвана
- **THEN** проверки выполняются строго в порядке `checkFoodStocks`, `checkWorkers`, `checkMarket`, `checkActorAccess`, `checkGladiatorAccess`, `checkLionAccess`, `checkCharioteerAccess`, `checkBarracks`, `checkWeaponsAccess`, `checkWall`, `checkWater`, `checkIronAccess`, `checkVinesAccess`, `checkOlivesAccess`, `checkTimberAccess`, `checkClayAccess`, `checkRoadAccess`
- **AND** каждая проверка выполняется только при `hasWarning == 0`

### Requirement: Доступ к дороге

Хелпер `checkRoadAccess(type, x, y, size)` SHALL пропустить типы без требования дороги (`SMALL_STATUE`, `MEDIUM_STATUE`, `LARGE_STATUE`, `FOUNTAIN`, `WELL`, `RESERVOIR`, `GATEHOUSE`, `TRIUMPHAL_ARCH`, `HOUSE_VACANT_LOT`, `FORT`, `FORT_LEGIONARIES`, `FORT_JAVELIN`, `FORT_MOUNTED`), иначе проверить доступ дороги (`mapHasRoadAccess(x, y, size, 0)`, для `HIPPODROME` — `mapHasRoadAccessHippodrome(x, y, 0)`) и показать `WARNING_ROAD_ACCESS_NEEDED`, если дороги нет.

#### Scenario: Тип из списка исключений

- **WHEN** тип входит в список (статуи, фонтан, колодец, резервуар, ворота, триумфальная арка, пустой участок, форты)
- **THEN** проверка завершается без показа предупреждения

#### Scenario: Дорога доступна

- **WHEN** тип не из списка исключений и `mapHasRoadAccess(x, y, size, 0)` != 0 (или `mapHasRoadAccessHippodrome` != 0 для `HIPPODROME`)
- **THEN** предупреждение не показывается

#### Scenario: Дорога недоступна

- **WHEN** тип не из списка исключений и доступ дороги не найден
- **THEN** `show(WARNING_ROAD_ACCESS_NEEDED)`

### Requirement: Вода для фонтана и терм

Хелпер `checkWater(type, x, y)` SHALL проверить доступ воды для `FOUNTAIN` и `BATHHOUSE`: для фонтана — бит `TERRAIN_RESERVOIR_RANGE` в собственной клетке (`mapGridOffset(x, y)`); для терм дополнительно — три соседние клетки `(1, 0)`, `(0, 1)`, `(1, 1)` (`mapGridOffset + mapGridDelta(dx, dy)`). Если воды нет — `show(WARNING_WATER_PIPE_ACCESS_NEEDED)`.

#### Scenario: Фонтан без воды

- **WHEN** тип `FOUNTAIN` и в клетке `(x, y)` нет `TERRAIN_RESERVOIR_RANGE`
- **THEN** `show(WARNING_WATER_PIPE_ACCESS_NEEDED)`

#### Scenario: Термы у воды

- **WHEN** тип `BATHHOUSE`, в собственной клетке воды нет, но есть хотя бы в одной из трёх соседних клеток
- **THEN** предупреждение не показывается

#### Scenario: Термы без воды

- **WHEN** тип `BATHHOUSE` и воды нет ни в собственной клетке, ни в трёх соседних
- **THEN** `show(WARNING_WATER_PIPE_ACCESS_NEEDED)`

### Requirement: Работники

Хелпер `checkWorkers(type)` SHALL показать `WARNING_WORKERS_NEEDED`, если тип не `WELL` и не форт (`buildingIsFort`), у модели здания `laborers > 0` и нужных работников `cityLaborWorkersNeeded() >= 10`.

#### Scenario: Не хватает работников

- **WHEN** тип не `WELL` и не форт, `modelGetBuilding(type).laborers > 0` и `cityLaborWorkersNeeded() >= 10`
- **THEN** `show(WARNING_WORKERS_NEEDED)`

#### Scenario: Работники не нужны или здание не требует работников

- **WHEN** тип `WELL`, форт, `laborers == 0` или `cityLaborWorkersNeeded() < 10`
- **THEN** предупреждение не показывается

### Requirement: Рынок для зернохранилища

Хелпер `checkMarket(type)` SHALL показать `WARNING_BUILD_MARKET`, если тип `GRANARY` и активных рынков нет (`buildingCountActive(MARKET) <= 0`).

#### Scenario: Зернохранилище без рынка

- **WHEN** тип `GRANARY` и `buildingCountActive(MARKET) <= 0`
- **THEN** `show(WARNING_BUILD_MARKET)`

### Requirement: Казармы для форта

Хелпер `checkBarracks(type)` SHALL показать `WARNING_BUILD_BARRACKS`, если тип — форт (`buildingIsFort`) и активных казарм нет (`buildingCountActive(BARRACKS) <= 0`).

#### Scenario: Форт без казарм

- **WHEN** `buildingIsFort(type)` и `buildingCountActive(BARRACKS) <= 0`
- **THEN** `show(WARNING_BUILD_BARRACKS)`

### Requirement: Оружие для казарм

Хелпер `checkWeaponsAccess(type)` SHALL показать `WARNING_WEAPONS_NEEDED`, если тип `BARRACKS` и оружия в городе нет (`cityResourceCount(WEAPONS) <= 0`).

#### Scenario: Казармы без оружия

- **WHEN** тип `BARRACKS` и `cityResourceCount(WEAPONS) <= 0`
- **THEN** `show(WARNING_WEAPONS_NEEDED)`

### Requirement: Стена для башни

Хелпер `checkWall(type, x, y, size)` SHALL показать `WARNING_SENTRIES_NEED_WALL`, если тип `TOWER` и клетка не примыкает к стене (`mapTerrainIsAdjacentToWall(x, y, size) == 0`).

#### Scenario: Башня вдали от стены

- **WHEN** тип `TOWER` и `mapTerrainIsAdjacentToWall(x, y, size) == 0`
- **THEN** `show(WARNING_SENTRIES_NEED_WALL)`

### Requirement: Доступ развлекательных зданий

Четыре хелпера SHALL показать предупреждение о необходимости вспомогательного здания, если у развлекательного здания нет активного поставщика контента (`buildingCountActive` <= 0).

#### Scenario: Театр без колонии актёров

- **WHEN** тип `THEATER` и `buildingCountActive(ACTOR_COLONY) <= 0`
- **THEN** `show(WARNING_BUILD_ACTOR_COLONY)`

#### Scenario: Амфитеатр без школы гладиаторов

- **WHEN** тип `AMPHITHEATER` и `buildingCountActive(GLADIATOR_SCHOOL) <= 0`
- **THEN** `show(WARNING_BUILD_GLADIATOR_SCHOOL)`

#### Scenario: Колизей без дома львов

- **WHEN** тип `COLOSSEUM` и `buildingCountActive(LION_HOUSE) <= 0`
- **THEN** `show(WARNING_BUILD_LION_HOUSE)`

#### Scenario: Ипподром без колесничного мастера

- **WHEN** тип `HIPPODROME` и `buildingCountActive(CHARIOT_MAKER) <= 0`
- **THEN** `show(WARNING_BUILD_CHARIOT_MAKER)`

### Requirement: Доступ ресурсов мастерских

Пять хелперов SHALL проверить доступность сырья для мастерской: если у мастерской соответствующий тип и активных добывающих зданий ресурса нет (`buildingCountIndustryActive(resource) <= 0`) и сырьё с продуктом в городе отсутствуют (`cityResourceCount` обоих `<= 0`) — показать основное предупреждение, затем одно уточняющее (совет) по доступности импорта или производства.

#### Scenario: Пары «мастерская — ресурс — предупреждения»

- **WHEN** проверка доступности ресурса вызвана для типа мастерской
- **THEN** используются пары: `WEAPONS_WORKSHOP`/`IRON`/`WARNING_IRON_NEEDED`/`WARNING_BUILD_IRON_MINE`; `WINE_WORKSHOP`/`VINES`/`WARNING_VINES_NEEDED`/`WARNING_BUILD_VINES_FARM`; `OIL_WORKSHOP`/`OLIVES`/`WARNING_OLIVES_NEEDED`/`WARNING_BUILD_OLIVE_FARM`; `FURNITURE_WORKSHOP`/`TIMBER`/`WARNING_TIMBER_NEEDED`/`WARNING_BUILD_TIMBER_YARD`; `POTTERY_WORKSHOP`/`CLAY`/`WARNING_CLAY_NEEDED`/`WARNING_BUILD_CLAY_PIT`

#### Scenario: Кузница без железа, империя может производить

- **WHEN** тип `WEAPONS_WORKSHOP`, `buildingCountIndustryActive(IRON) <= 0`, оружие и железо в городе отсутствуют и `empireCanProduceResource(IRON)` != 0
- **THEN** `show(WARNING_IRON_NEEDED)` и `show(WARNING_BUILD_IRON_MINE)`

#### Scenario: Мастерская без сырья, импорт невозможен

- **WHEN** сырьё и продукт отсутствуют, добывающих зданий нет, `empireCanProduceResource` == 0 и `empireCanImportResource` == 0
- **THEN** основное предупреждение и `show(WARNING_OPEN_TRADE_TO_IMPORT)`

#### Scenario: Мастерская без сырья, торговля не настроена на импорт

- **WHEN** сырьё и продукт отсутствуют, добывающих зданий нет, производство невозможно, импорт возможен и `cityResourceTradeStatus(resource) != TRADE_STATUS_IMPORT`
- **THEN** основное предупреждение и `show(WARNING_TRADE_IMPORT_RESOURCE)`

#### Scenario: Сырьё в городе

- **WHEN** сырьё или продукт в городе есть (`cityResourceCount` > 0 хотя бы у одного)
- **THEN** предупреждение не показывается

### Requirement: Продовольствие для пустого участка

Публичная функция `buildingConstructionWarningCheckFoodStocks(type)` SHALL показать `WARNING_MORE_FOOD_NEEDED`, если тип `HOUSE_VACANT_LOT`, население города `cityPopulation() >= 200`, Рим не поставляет пшеницу (`scenarioPropertyRomeSuppliesWheat() == 0`) и доля произведённого продовольствия `cityResourceFoodPercentageProduced() <= 95`.

#### Scenario: Большой город без продовольствия

- **WHEN** тип `HOUSE_VACANT_LOT`, `cityPopulation() >= 200`, Рим не поставляет пшеницу и `cityResourceFoodPercentageProduced() <= 95`
- **THEN** `show(WARNING_MORE_FOOD_NEEDED)`

#### Scenario: Малый город или поставки Рима

- **WHEN** `cityPopulation() < 200` или `scenarioPropertyRomeSuppliesWheat() != 0`
- **THEN** предупреждение не показывается

### Requirement: Резервуар

Публичная функция `buildingConstructionWarningCheckReservoir(type)` SHALL показать `WARNING_CONNECT_TO_RESERVOIR`, если тип `RESERVOIR` и активные резервуары уже есть (`buildingCountActive(RESERVOIR)` != 0), иначе `WARNING_PLACE_RESERVOIR_NEXT_TO_WATER`. Вызывается из кода размещения (`building/construction.c:665`), не входит в `checkAll`.

#### Scenario: Резервуар подключается к существующему

- **WHEN** тип `RESERVOIR` и `buildingCountActive(RESERVOIR)` != 0
- **THEN** `show(WARNING_CONNECT_TO_RESERVOIR)`

#### Scenario: Резервуар рядом с водой

- **WHEN** тип `RESERVOIR` и активных резервуаров нет
- **THEN** `show(WARNING_PLACE_RESERVOIR_NEXT_TO_WATER)`

### Requirement: Один Kotlin-файл и документация

Содержимое `construction_warning.c` и `construction_warning.h` SHALL быть перенесено в один Kotlin-файл `src/main/kotlin/com/bsl90/exp/julius/building/ConstructionWarning.kt` (пакет `com.bsl90.exp.julius.building`): 4 публичные функции и 17 статических хелперов в порядке C-оригинала (хелперы — `private`), файловый `private var hasWarning`, хорошая KDoc-документация каждой функции и переменной.

#### Scenario: Структура файла

- **WHEN** файл переписан
- **THEN** порядок объявлений повторяет C-файл: `hasWarning`, `buildingConstructionWarningReset`, `show`, `checkRoadAccess`, `checkWater`, `checkWorkers`, `checkMarket`, `checkBarracks`, `checkWeaponsAccess`, `checkWall`, `checkActorAccess`, `checkGladiatorAccess`, `checkLionAccess`, `checkCharioteerAccess`, `checkIronAccess`, `checkVinesAccess`, `checkOlivesAccess`, `checkTimberAccess`, `checkClayAccess`, `buildingConstructionWarningCheckAll`, `buildingConstructionWarningCheckFoodStocks`, `buildingConstructionWarningCheckReservoir`
- **AND** каждая функция и переменная имеет KDoc; `private` у хелперов и `hasWarning`

### Requirement: Компиляция как критерий приёмки

Конвертация SHALL считаться завершённой, когда `mvn compile` завершается с кодом 0. Тесты на данном этапе не пишутся.

#### Scenario: Успешная компиляция

- **WHEN** `mvn compile` выполнен в корне проекта
- **THEN** exit code 0, `ConstructionWarning.kt` и все расширенные/новые файлы-заглушки скомпилированы без ошибок

### Requirement: Маркер обработанного файла

После успешной конвертации SHALL быть создан пустой файл-маркер `original/src/building/construction_warning.done` рядом с C-исходником. Оригинальный C-код MAY оставаться неизменённым, кроме добавления маркера. Если маркер уже существует до начала работы, задача SHALL прерваться с сообщением.

#### Scenario: Маркер создан

- **WHEN** конвертация завершена и компиляция успешна
- **THEN** `original/src/building/construction_warning.done` существует и пуст

#### Scenario: Маркер уже существует

- **WHEN** перед началом работы `original/src/building/construction_warning.done` уже существует
- **THEN** задача прерывается с сообщением, файлы не изменяются