# Proposal

## Why

Пятнадцатый модуль конвертации исходного кода игры Julius (C, папка `original/`) на Kotlin. Модуль распределения казны между правительственными зданиями — `original/src/building/government.c` (71 строка, 1 публичная функция `building_government_distribute_treasury`) + `government.h` (1 публичная функция) — владеет портирующей логикой налоговых поступлений сената и форума: каждый игровой такт (`game/tick.c:149`, case 34 — не перенесён) берёт баланс казны города, вычисляет число «единиц» правительственных зданий (сенат ×8, «сенат-1» ×5, форум ×1, «форум-2» ×2 по активным счётчикам) и распределяет казну между работающими зданиями сената/форума с весом по важности, отдавая остаток деления самому важному зданию (поле `tax_income_or_storage` каждого здания). C-потребитель — 1 модуль: `game/tick.c` (не перенесён). В Kotlin файл `building/Government.kt` отсутствует — создаётся новый. Зависимости: 7 сущностей уже есть в Kotlin (реальные порты `buildingGet`/`buildingCountActive` и существующие enum/поля), не хватает 1 функции-заглушки `cityFinanceTreasury` в существующем файле-заглушке `city/Finance.kt` (порт `city/finance.c`).

## What Changes

- Создать `src/main/kotlin/com/bsl90/exp/julius/building/Government.kt` (новый файл): перенести 1 публичную функцию `buildingGovernmentDistributeTreasury` из `original/src/building/government.c`/`.h` в один Kotlin-файл (требование 5 задачи: содержимое `.c` и `.h` — в одном файле), по методологии скилла `convert-c-to-kotlin`.
- C-особенности переноса: цикл `for (int i = 1; i < MAX_BUILDINGS; i++)` → `for (i in 1 until MAX_BUILDINGS)`; `b->state != BUILDING_STATE_IN_USE` → `b.state != BuildingState.IN_USE.value` (прецедент `Building.kt:862`); `b->house_size` (truthy) → `b.houseSize != 0`; `switch (b->type)` → `when (b.type)` с `BuildingType.SENATE`/`SENATE_1_UNUSED`/`FORUM`/`FORUM_2_UNUSED` (прецедент `when (type)` в `Building.kt:762`); `building_count_active(BUILDING_X)` → `buildingCountActive(BuildingType.X)`; порядок ветвей `switch` (по важности: SENATE → SENATE_1_UNUSED → FORUM_2_UNUSED → FORUM) сохранён — от него зависит, какое здание получает остаток.
- Добавить заглушку зависимости (1 функция в 1 файле; **заглушка** до переноса C-модуля `city/finance.c`; один C-модуль — один Kotlin-файл):
  - `city/Finance.kt` (существующий файл-заглушка модуля `city/finance.c`, дополняется на месте) — `cityFinanceTreasury()` (C `city/finance.c:12`: `return city_data.finance.treasury`; пустое тело: возвращается 0 — казна нетронута; последствие: `treasury > 0` ложно → `amount_per_unit = 0`, `remainder = 0` → `tax_income_or_storage` всех работающих правительственных зданий обнуляется — то же поведение C при нетронутой казне).
- Уже есть в Kotlin и используется как есть: `buildingGet` (`building/Building.kt:665` — реальный порт), `MAX_BUILDINGS = 2000` (`building/Building.kt:60`), `buildingCountActive` (`building/Count.kt:297` — реальный порт модуля `building/count.c`); enum `BuildingType` (`SENATE_1_UNUSED = 84`, `SENATE = 85`, `FORUM = 86`, `FORUM_2_UNUSED = 87` — `building/Type.kt`), enum `BuildingState` (`IN_USE = 1` — `building/BuildingState.kt`); поля `Building`: `state` (`Int`), `houseSize`, `numWorkers`, `taxIncomeOrStorage`, `type`.
- Хорошая KDoc-документация каждой функции, класса и переменной.
- Проверка компиляции (`mvn compile`) как единственная проверка корректности — тесты на этом этапе не пишутся.
- Маркер обработки: пустой файл `original/src/building/government.done` рядом с C-исходником. Если маркер уже существует — задача прерывается с сообщением (проверено: сейчас его нет).

## Capabilities

### New Capabilities

- `building-government`: распределение казны между правительственными зданиями — подсчёт «единиц» по активным сенатам/форумам, деление казны на единицу с остатком, обход всех работающих зданий без домов и распределение `tax_income_or_storage` по весам важности (сенат 8, сенат-1 5, форум-2 2, форум 1) с отдачей остатка самому важному зданию.

### Modified Capabilities

<!-- Нет: в openspec/specs/ пока building-animation, building-barracks, building-clone,
     building-construction-building, building-construction-clear, building-construction-routed,
     building-core, building-state-serialization (плюс building-figure в неархивированном change
     convert-building-figure). Пересечений с существующими спеками нет: building-core владеет
     реестром зданий (buildingGet — используется как есть), building-count владеет счётчиками
     (buildingCountActive — используется как есть). Заглушка cityFinanceTreasury добавляется
     в файл существующего C-модуля city/finance.c, чей спека ещё не создавалась. Требование
     ни одной из существующих спеков не меняется. -->

## Impact

- Код: новый `building/Government.kt` в `src/main/kotlin/com/bsl90/exp/julius/building/` (1 функция); расширение `city/Finance.kt` (+1 функция-заглушка).
- Оригинальный код: только новый пустой файл-маркер `original/src/building/government.done` (единственное изменение в `original/`).
- Зависимости: нет новых; сборка Maven (`pom.xml`), Kotlin.
- Вызывающий код: `buildingGovernmentDistributeTreasury` пока никем не вызывается в Kotlin (C-потребитель `game/tick.c:149`, case 34, не перенесён). Поведение при вызове: `cityFinanceTreasury` — заглушка (всегда 0) → `treasury > 0` ложно → `amount_per_unit = 0`, `remainder = 0` → цикл всё равно проходит по всем зданиям и обнуляет `taxIncomeOrStorage` у работающих зданий сената/форума без домов с `numWorkers > 0` (ветки `when` дают `8*0 + 0 = 0` и т.д.) — это поведение C при нетронутой казне (`city_data.finance.treasury = 0`); после переноса `city/finance.c` заработает реальное распределение. `buildingCountActive` — реальный порт → «единицы» считаются по-настоящему, но при нулевой казне результат не влияет на `amount_per_unit`. Это поведение C при нетронутых зависимостях — фиксируется в KDoc.
- Процесс: пятнадцатый модуль конвертации после `animation`, `barracks`, `building_state`, `building`, `clone`, `construction_building`, `construction_clear`, `construction_routed` (архивные changes), `construction_warning` (change `convert-building-construction-warning`), `construction` (change `convert-building-construction`), `count` (change `convert-building-count`), `destruction` (change `convert-building-destruction`), `dock` (change `convert-building-dock`) и `figure` (change `convert-building-figure`).