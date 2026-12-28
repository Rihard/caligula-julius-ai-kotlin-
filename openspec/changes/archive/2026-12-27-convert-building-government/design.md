# Design

## Context

Модуль `original/src/building/government.c` (71 строка, 1 публичная функция `building_government_distribute_treasury`) + `government.h` (1 публичная функция) — пятнадцатый модуль конвертации C → Kotlin после `animation`, `barracks`, `building_state`, `building`, `clone`, `construction_building`, `construction_clear`, `construction_routed` (архивные changes), `construction_warning` (change `convert-building-construction-warning`), `construction` (change `convert-building-construction`), `count` (change `convert-building-count`), `destruction` (change `convert-building-destruction`), `dock` (change `convert-building-dock`) и `figure` (change `convert-building-figure`). Методология переноса задана скиллом `convert-c-to-kotlin` (`.agents/skills/convert-c-to-kotlin/`): type-mapping, module-conventions, stubs-and-markers. Сборка — Maven (`pom.xml`), Kotlin JVM. Мотивация — см. proposal.md.

Состояние зависимостей на момент планирования (проверено по коду, не по документации):

- **Уже есть в Kotlin (реальные порты):** `buildingGet` (`building/Building.kt:665`), `buildingCountActive` (`building/Count.kt:297` — реальный порт модуля `building/count.c`, change `convert-building-count`).
- **Уже есть в Kotlin (константы, enum, поля):** `MAX_BUILDINGS = 2000` (`building/Building.kt:60`); enum `BuildingType` — `SENATE_1_UNUSED = 84` (`building/Type.kt:120`), `SENATE = 85` (`:123`), `FORUM = 86` (`:336`), `FORUM_2_UNUSED = 87` (`:339`); enum `BuildingState` — `IN_USE = 1` (`building/BuildingState.kt:52`); поля `Building`: `state: Int` (`building/Building.kt:92`), `houseSize` (`:107`), `numWorkers` (`:230`), `taxIncomeOrStorage` (`:269`), `type`.
- **Нет (1 функция в 1 файле):** `cityFinanceTreasury` (`city/finance.h:4`, реализация `city/finance.c:12` — `return city_data.finance.treasury;`). Файл-владелец `city/Finance.kt` существует — заглушка модуля `city/finance.c` (уже содержит `cityFinanceOutOfMoney` и `cityFinanceProcessConstruction`), дополняется на месте.
- **Маркер:** `original/src/building/government.done` отсутствует — конвертация не прерывается (требование 8 задачи).
- **`building/Government.kt`** отсутствует — создаётся новый файл (первый файл модуля `building/government.c`). C-потребитель `building_government_distribute_treasury` — `game/tick.c:149` (case 34), не перенесён: в Kotlin функция пока никем не вызывается.

## Goals / Non-Goals

**Goals:**

- Семантически точный перенос 1 публичной функции (`buildingGovernmentDistributeTreasury`) с сохранением границ цикла (`i = 1` до `MAX_BUILDINGS − 1`), порядка ветвей `when` (порядок важности `SENATE` → `SENATE_1_UNUSED` → `FORUM_2_UNUSED` → `FORUM` — от него зависит, какое здание получает остаток), magic number (веса единиц 5/1/8/2; множители распределения 8/5/2/1) и побочных эффектов оригинала (запись `taxIncomeOrStorage` каждого работающего здания без домов).
- Сохранение C-особенностей: сброс `tax_income_or_storage = 0` до проверки `num_workers` (обнуляются все работающие здания без домов, включая здания других типов); условие остатка проверяет активные счётчики (`building_count_active`), а не факт раздачи — guard `remainder &&` предотвращает двойную раздачу; `building_get(0)` не обходится (цикл с 1).
- Заглушка зависимости (1 функция в `city/Finance.kt`) — ровно тем объёмом, который требует government.c.
- Компилируемый проект + маркер `government.done`.

**Non-Goals:**

- Тесты (достаточно успешной компиляции — явное требование задачи).
- Реализация C-модуля-зависимости `city/finance.c` — только функция-заглушка `cityFinanceTreasury` (остальные функции казны — `city_finance_tax_percentage`, `city_finance_change_tax_percentage`, `city_finance_process_*` и т.д. — не переносится и не заглушается: government.c их не использует).
- Перенос C-потребителя модуля (`game/tick.c`) — `buildingGovernmentDistributeTreasury` пока никем не вызывается в Kotlin.
- Изменения C-кода в `original/` (кроме пустого файла-маркера).
- Заполнение `taxIncomeOrStorage` другими модулями (налоги — `city/finance.c`, не перенесён) — модуль government читает казну и пишет `taxIncomeOrStorage`, но не инициализирует остальное состояние.

## Decisions

1. **Один Kotlin-файл `building/Government.kt` — новый файл.** `.c` и `.h` → один `Government.kt` в пакете `com.bsl90.exp.julius.building` (требование 5 задачи): 1 публичная функция `buildingGovernmentDistributeTreasury` — `public fun`. Имя файла — имя C-файла в CamelCase (`government.c` → `Government.kt`). Конфликтов имён нет (в проекте нет типа `Government`).
   - Альтернатива: имя `BuildingGovernment.kt`. Отклонена: правило module-conventions — имя файла = имя C-файла в CamelCase (прецеденты: `building/Count.kt`, `building/Dock.kt`, `building/Figure.kt`).
2. **C-цикл `for (int i = 1; i < MAX_BUILDINGS; i++)` → `for (i in 1 until MAX_BUILDINGS)`.** Прецедент — обход реестра в `building/Building.kt:719/857/907` (`for (i in 1 until MAX_BUILDINGS)`). `building_get(0)` не обходится — слот 0 в C не используется.
3. **`b->state != BUILDING_STATE_IN_USE` → `b.state != BuildingState.IN_USE.value`.** Поле `Building.state` — `Int` (`building/Building.kt:92`), enum `BuildingState` хранит значение в `.value`. Прецедент — точное то же сравнение в `building/Building.kt:862`.
4. **`switch (b->type)` → `when (b.type)` с ветвями `BuildingType.SENATE`/`SENATE_1_UNUSED`/`FORUM_2_UNUSED`/`FORUM`.** Прецедент — `when (type)` по `BuildingType` в `building/Building.kt:762`. Порядок ветвей сохранён с C-файла (комментарий C: «ordered based on importance: most important gets the remainder») — `SENATE` → `SENATE_1_UNUSED` → `FORUM_2_UNUSED` → `FORUM`; `default`-ветви нет (остальные типы остаются с обнулённым `taxIncomeOrStorage`).
5. **`building_count_active(BUILDING_X)` → `buildingCountActive(BuildingType.X)`.** Реальный порт (`building/Count.kt:297`, сигнатура `buildingCountActive(type: BuildingType): Int`) — используется как есть, без заглушки.
6. **Заглушка `cityFinanceTreasury()` — в существующем `city/Finance.kt` (правило stubs-and-markers: заглушка живёт в файле своего C-модуля).** `city/Finance.kt` — существующий файл-заглушка модуля `city/finance.c` (уже содержит `cityFinanceOutOfMoney`/`cityFinanceProcessConstruction` с KDoc-пометками **заглушка**), дополняется на месте: `fun cityFinanceTreasury(): Int = 0`.
   - Тело заглушки — 0 («казна нетронута»): C-реализация возвращает `city_data.finance.treasury` — в нетронутом состоянии (static-структура, zero-init) это 0; прецедент — соседняя заглушка `cityFinanceOutOfMoney` возвращает 0 («деньги есть» — значение нетронутой казны). Последствие: `treasury > 0` ложно → `amountPerUnit = 0`, `remainder = 0` → цикл всё равно обнуляет `taxIncomeOrStorage` всех работающих зданий сената/форума без домов — то же поведение C при нетронутой казне.
   - Альтернатива: вернуть стартовое значение казны (например, 3000). Отклонена: конвенция «нетронутое состояние» — 0; стартовое значение задаёт `city/finance.c` при переносе, а не заглушка.
   - Альтернатива: положить заглушку в `Government.kt` рядом с потребителем. Отклонена: конвенция — заглушка живёт в файле своего C-модуля (прецеденты figure: `RoadAccess.kt`, `Warehouse.kt` и т.д.).
7. **Верификация — `mvn compile`.** Единственный критерий приёмки (требование 6 задачи). Тесты отложены до отдельного прохода.

## Risks / Trade-offs

- [`cityFinanceTreasury` — заглушка (всегда 0) → `amountPerUnit = 0`, `remainder = 0` → налоговые поступления правительственных зданий обнуляются] → это поведение C при нетронутом зависимом модуле `city/finance.c` (при `treasury = 0` C тоже получает `amountPerUnit = 0`, `remainder = 0` и обнуляет `tax_income_or_storage`); после переноса `city/finance.c` заработает реальное распределение. Зафиксировано в KDoc `buildingGovernmentDistributeTreasury` и KDoc заглушки.
- [`buildingCountActive` — реальный порт → «единицы» считаются по-настоящему, но при нулевой казне результат на `amountPerUnit` не влияет] → расхождений нет: при `treasury = 0` ветка `treasury > 0 && units > 0` не проходит независимо от `units`. После переноса `city/finance.c` «единицы» начнут влиять на распределение.
- [Остаток `remainder` раздаётся по активным счётчикам, а не по факту раздачи в цикле: если активных `SENATE` несколько, остаток получит первое встреченное здание `SENATE` (по id), а не последнее] → переносится as-is (C-поведение); guard `remainder &&` предотвращает двойную раздачу. Зафиксировано в KDoc.
- [Дополняемый файл `city/Finance.kt` — общий (файл-заглушка модуля `city/finance.c`)] → additive-изменение (новая функция в конец файла); существующие объявления не меняются. Риск только компиляционный, снимается `mvn compile`.
- [Маркер `government.done` поставлен раньше времени] → ставится только после успешного `mvn compile` (последний шаг).

## Workflow follow-up

- После ревью: `openspec validate convert-building-government --strict`, затем архивация change (`openspec-archive-change`) — спека `building-government` уйдёт в `openspec/specs/`.