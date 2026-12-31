# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/migration.c` (170 строк) + `city/migration.h` (18 строк):**
- `migration.h:4–16` — 7 объявлений публичных функций:
  `city_migration_update`, `city_migration_determine_no_immigration_cause`,
  `city_migration_no_immigration_cause`, `city_migration_no_room_for_immigrants`,
  `city_migration_percentage`, `city_migration_newcomers`,
  `city_migration_reset_newcomers`;
- `migration.c:1–7` — `#include`: `city/migration.h`,
  `building/house_population.h`, `city/data_private.h`, `city/figures.h`,
  `city/message.h`, `core/calc.h`, `game/tutorial.h`;
- `migration.c:10–61` — static `update_status`: пороги sentiment
  (`> 70` → 100, `> 60` → 75, `>= 50` → 50, `> 40` → 0, `> 30` → −10,
  `> 20` → −25, иначе −50), обнуление партий, потолок населения
  (`tutorial_get_population_cap(200000)`; `population >= cap` → percentage = 0,
  ранний возврат), война (`city_figures_total_invading_enemies() > 3` и
  percentage > 0 → percentage = 0, ранний возврат), ветвление
  иммиграция/эмиграция с длительностями (2) и порогом населения 100 для
  эмиграции;
- `migration.c:63–71` — static `create_immigrants`:
  `house_population_create_immigrants`, `immigrated_today +=`,
  `newcomers += immigrated_today` (поле, не локальная сумма),
  `refused_immigrants_today += num_people` при `immigrated == 0`;
- `migration.c:73–76` — static `create_emigrants`:
  `emigrated_today += house_population_create_emigrants`;
- `migration.c:78–115` — static `create_migrants`: обнуление дневных
  счётчиков; для иммиграции и эмиграции — ветки «партия >= 4», «партия +
  очередь >= 4» (создать сумму, обнулить очередь; для эмиграции — плюс
  одноразовое сообщение `city_message_post(1, MESSAGE_EMIGRATION, 0, 0)` под
  флагом `emigration_message_shown`), «иначе в очередь»; в конце обнуление
  партий;
- `migration.c:117–121` — `city_migration_update`: `update_status()` +
  `create_migrants()`;
- `migration.c:123–145` — `city_migration_determine_no_immigration_cause`:
  switch по `city_data.sentiment.low_mood_cause` (LOW_MOOD_CAUSE_NO_FOOD → 2,
  NO_JOBS → 1, HIGH_TAXES → 3, LOW_WAGES → 0, MANY_TENTS → 4, default → 5);
- `migration.c:147–170` — геттеры: `no_immigration_cause`,
  `no_room_for_immigrants` (`refused_immigrants_today || room_in_houses <= 0`),
  `percentage`, `newcomers`, `reset_newcomers`.

Собственных типов, констант и static-состояния у модуля нет — всё состояние
в `city_data.migration`.

**Зависимости — что уже есть (проверено поиском по `src/main/kotlin`):**
- `cityData` / `CityDataMigration` — `city/DataPrivate.kt:755` (порт struct
  `city_data_t.migration`, `city/data_private.h:196–210` — все 13 полей,
  включая `percentage`; `sentiment.value` — `:813`, `sentiment.lowMoodCause`
  — `:831`, `population.population` — `:581`, `population.roomInHouses` —
  `:641`; все поля `var: Int = 0`);
- `LowMoodCause` / `NoImmigrationCause` — `city/Constants.kt:88,131` (порты
  enum `low_mood_cause` / `no_immigration_cause` из `city/constants.h:20–36`;
  вне `Constants.kt` пока не используются — поля `city_data` хранят `Int`);
- `cityFiguresTotalInvadingEnemies` — `city/Figures.kt:171` (реальная
  реализация: `imperialSoldiers + enemies`);
- `cityMessagePost` — `city/Message.kt:1255` (реальная реализация, change
  046) и `MESSAGE_EMIGRATION = 111` — `city/Message.kt:848`;
- `housePopulationCreateImmigrants` / `housePopulationCreateEmigrants` —
  `building/HousePopulation.kt:242,294` (реальные реализации);
- `calcAdjustWithPercentage` — `core/Calc.kt:156` (существующая **заглушка**,
  тождество `= value`, change 035: реализация `core/calc.c` не перенесена).

**Зависимость, которой нет (1 заглушка в 1 файле):**
- `tutorial_get_population_cap` (`game/tutorial.h:29`; `game/tutorial.c:95–111`
  — в tutorial-сценарии 1 при несобранных fire/collapse/senate возвращает 80,
  в tutorial-сценарии 2 — 150 (granary) / 520 (pottery), иначе `current_cap`)
  → `game/Tutorial.kt` (существующий файл-заглушка `game/tutorial.c` с 6
  функциями: `tutorialGetBuildButtons`, `tutorialExtraFireRisk`,
  `tutorialExtraDamageRisk`, `tutorialHandleFire`, `tutorialHandleCollapse`,
  `tutorialOnDisease`, `tutorialOnAddToWarehouse`).

**Существующее состояние `city/Migration.kt`:** файл — заглушка (KDoc файла:
«Миграция города — файл-заглушка модуля `city/migration.c` (+
`city/migration.h`)»): одна функция `cityMigrationUpdate` (no-op). Остальные
6 публичных функций и 4 static-хелпера отсутствуют. Маркер
`original/src/city/migration.done` отсутствует.

**Потребители:** Kotlin-потребитель — 1 файл: `building/HousePopulation.kt:15,330`
(`cityMigrationUpdate()` в `housePopulationUpdateMigration`); имя сохраняется,
правкок не требует. C-потребители (не портированы) — 4 файла:
`building/house_population.c:187`, `game/tick.c:73`,
`window/advisor/population.c:358,363,366,369`, `window/advisor/chief.c:71,73,75,79`,
`window/advisors.c:125` — имена функций сохраняются.

## Goals / Non-Goals

**Goals:**
- Точный перенос `city/migration.c` + `city/migration.h` в один файл
  `city/Migration.kt`: 7 публичных функций и 4 static-хелпера — в C-порядке;
- дословное сохранение C-логики и C-quirk'ов (смешанные строгие/нестрогие
  пороги sentiment, ранние `return`, накопление `newcomers` через поле,
  очереди партий по 4, remapping причин) с пометками в KDoc;
- 1 заглушка зависимости в файле-владельце (`game/Tutorial.kt`);
- `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реализация C-потребителей (`building/house_population.c` уже перенесён
  частично; `game/tick.c`, `window/advisor/*`) — не портированы;
- Перенос `game/tutorial.c`, `core/calc.c` — зависимости остаются
  заглушками;
- Правки `building/HousePopulation.kt` — имя `cityMigrationUpdate`
  сохраняется;
- Перевод полей `city_data.migration`/`sentiment` с `Int` на enum'ы
  `NoImmigrationCause`/`LowMoodCause` — поля остаются `Int` (тип C-struct).

## Decisions

### D1: `Migration.kt` — переписываемый файл, имя `cityMigrationUpdate` сохраняется

`city/Migration.kt` существует и помечен заглушкой (правило задачи 2:
«перепиши»). Файл переписывается по скиллу `convert-c-to-kotlin`: KDoc
файла-заголовка → функции в C-порядке. Существующая `cityMigrationUpdate`
заменяется реальной реализацией под тем же именем — её вызывает
`building/HousePopulation.kt:330`, поэтому переименование потребовало бы
правок чужого файла (правило задачи: таска = один файл). Альтернатива —
удалить файл и создать заново: отклонена — лишний diff без выгоды.

### D2: Порядок объявлений — точный C-порядок `migration.c`

KDoc файла-заголовка → 4 `private fun` static-хелпера и 7 публичных `fun` в
C-порядке `migration.c:10–170` (static-хелпер на своём месте в C-порядке —
прецедент D2 change 042/044/045/046): `updateStatus` (private),
`createImmigrants` (private), `createEmigrants` (private),
`createMigrants` (private), `cityMigrationUpdate`,
`cityMigrationDetermineNoImmigrationCause`, `cityMigrationNoImmigrationCause`,
`cityMigrationNoRoomForImmigrants`, `cityMigrationPercentage`,
`cityMigrationNewcomers`, `cityMigrationResetNewcomers`. Констант и типов у
модуля нет — файл начинается с KDoc и сразу переходит к функциям.

### D3: Состояние модуля — только `cityData.migration`, без `private object`

C-модуль не объявляет ни static-полей, ни static-struct: все чтения/записи
идут через глобальный `city_data` (подструктура `migration` —
`city/DataPrivate.kt:755`, `sentiment` — `:811`, `population` — `:579`).
Порт обращается к тем же полям `cityData.migration.*` напрямую;
`private object` не создаётся (правило module-conventions: `private object` —
только для C-`static`-состояния модуля).

### D4: C-quirk'и — дословно с пометками в KDoc

1. **Смешанные строгие/нестрогие пороги sentiment** (`migration.c:12–26`):
   `> 70`, `> 60`, `>= 50` (единственный нестрогий), `> 40`, `> 30`, `> 20` —
   цепочка `if/else if` переносится дословно (не таблица/`when` по границам);
2. **Ранние `return`** (`migration.c:32–41`): потолок населения и война
   обнуляют `percentage` и выходят из `updateStatus` до расчёта партий —
   ранний `return`, как в C;
3. **`newcomers += immigratedToday`** (`migration.c:67`): C добавляет к
   `newcomers` поле `immigrated_today` (накопленное за сегодня), а не локальную
   сумму `immigrated`; в пределах одного вызова `createMigrants` значения
   совпадают (поле обнуляется в начале `createMigrants`), но порт сохраняет
   поле — дословно;
4. **Отказ иммигрантов** (`migration.c:68–70`): `refusedImmigrantsToday +=
   numPeople` (запрошенное число, не разность) только при `immigrated == 0`;
5. **Очереди партий по 4** (`migration.c:84–112`): три ветки (>= 4 /
   batch + queue >= 4 / в очередь) для иммиграции и эмиграции — дословно,
   без обобщения в один хелпер (C-логика повторяется дважды — остаётся
   повторяющейся);
6. **Одноразовое сообщение об эмиграции** (`migration.c:104–107`):
   публикуется только в ветке очереди при `emigrationMessageShown == 0`;
   флаг выставляется до `cityMessagePost(1, MESSAGE_EMIGRATION, 0, 0)`;
7. **Remapping причин** (`migration.c:125–144`): switch по
   `lowMoodCause` пишет в `noImmigrationCause` значения 2/1/3/0/4/5 —
   соответствие имён между enum'ами (`LOW_MOOD_CAUSE_NO_FOOD` →
   `NO_IMMIGRATION_NO_FOOD = 2` и т.д., default → `NO_IMMIGRATION_LOW_MOOD = 5`);
   case-метки — через `LowMoodCause.*.value` (enum'ы — порты C-enum
   `city/constants.h:20–27`; поля `city_data` — `Int`, поэтому присваиваются
   числовые значения с C-именем в KDoc);
8. **`noRoomForImmigrants`** (`migration.c:152–155`): C-выражение
   `refused_immigrants_today || room_in_houses <= 0` — `int` 0/1; порт
   возвращает `Int` (0/1) через `if`, не `Boolean`.

### D5: Заглушка `tutorialGetPopulationCap` — возврат `currentCap`

Правило stubs-and-markers «заглушка возвращает значение нетронутого C-состояния»:
C (`game/tutorial.c:95–111`) понижает потолок только в tutorial-сценариях 1/2
(80/150/520 по флагам `data.tutorial1`/`data.tutorial2`), в остальных
сценариях возвращает `current_cap` как есть. Заглушка возвращает `currentCap`
— «туториал не вмешивается» (прецедент файла: `tutorialExtraFireRisk` → 0,
`tutorialExtraDamageRisk` → 0). Последствие: в tutorial-сценариях 1/2 потолок
не понижается — миграция идёт до переданного потолка (200000). Альтернатива —
перенести ветки tutorial со сценарными потолками: отклонена — потребовала бы
`scenarioIsTutorial1`/`scenarioIsTutorial2` и флаги `data.tutorial1`/
`data.tutorial2` (ещё 2+ заглушки и порт чужого состояния) при бессмысленном
результате вне tutorial-сценариев.

### D6: `calcAdjustWithPercentage` — существующая заглушка, без новой

Зависимость уже объявлена (`core/Calc.kt:156`, тождество `= value`,
документирована в change 035) — правило задачи 4 («если функций ещё нет —
напиши заглушку») не срабатывает: функция есть. Новая заглушка не нужна;
последствие фиксируется в KDoc файла-заголовка `city/Migration.kt`: размер
партии `calcAdjustWithPercentage(12, percentage)` = 12 вместо
`12 * percentage / 100` до переноса `core/calc.c` (при percentage = 100
совпадает; при 50 — 12 вместо 6; при отрицательных — 12 вместо −6/−12/−25/−50
процентов).

### D7: `LowMoodCause`/`NoImmigrationCause` — enum'ы есть, поля остаются `Int`

Enum'ы портированы в `city/Constants.kt` (change 032), но поля
`city_data.sentiment.lowMoodCause` и `city_data.migration.noImmigrationCause`
— `Int` (тип C-struct `int32_t`, `city/data_private.h:206,219`), и вне
`Constants.kt` enum'ы пока не используются. Порт `determineNoImmigrationCause`
использует `LowMoodCause.*.value` в case-метках `when` (читаемость без
магических чисел) и пишет числовые значения 0–5 (тип поля). Альтернатива —
перевести поля на enum'ы: отклонена — правка `city/DataPrivate.kt` (чужой
файл, нарушает правило «таска = один файл») и всех потребителей сейва
(`city/Data.kt:493,985` — `writeI32`/`readI32`).

## Risks / Trade-offs

- [Переписывание `Migration.kt` (D1)] → риск потерять имя
  `cityMigrationUpdate` (потребитель — `building/HousePopulation.kt:330`);
  снимается сохранением имени и проверкой компиляции.
- [Смешанные пороги sentiment (D4.1)] → риск «выровнять» до `>=`/`>` или
  таблицы; переносится дословно, quirk — в KDoc.
- [Очереди партий по 4 (D4.5)] → риск обобщить две повторяющиеся ветки C в
  один хелпер; повторяющиеся ветви C остаются повторяющимися (правило
  module-conventions).
- [Remapping причин (D4.7)] → риск перепутать значения 2/1/3/0/4/5; снимается
  построчной сверкой с `migration.c:125–144` и enum'ами `city/constants.h:20–36`.
- [Заглушка `tutorialGetPopulationCap` → `currentCap` (D5)] → последствие
  принято: в tutorial-сценариях 1/2 потолок не понижается — зафиксировано в
  KDoc заглушки и файла-заголовка модуля.
- [Заглушка `calcAdjustWithPercentage` → тождество (D6)] → последствие
  принято: размер партии без процентной поправки — зафиксировано в KDoc
  файла-заголовка модуля.
- [Откат] → тривиален: `git checkout` `city/Migration.kt` + `game/Tutorial.kt`
  + удаление маркера `original/src/city/migration.done`.

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/migration.done`
   отсутствует; состояние `city/Migration.kt` зафиксировано (заглушка —
   стратегия «переписать», D1).
2. Проверка зависимостей (read-only): существующие — `city/DataPrivate.kt`,
   `city/Constants.kt`, `city/Figures.kt`, `city/Message.kt`,
   `building/HousePopulation.kt`, `core/Calc.kt`; отсутствующая —
   `tutorialGetPopulationCap` (D5). Ожидаемо: всё зафиксировано, список
   `#include` `migration.c` сверен с фактическими зависимостями.
3. Заглушка зависимости (1 таска, 1 файл): `game/Tutorial.kt` —
   `tutorialGetPopulationCap` (D5).
4. `city/Migration.kt`: полный перенос `migration.c` + `migration.h`
   (D1–D4, D6–D7).
5. `mvn compile` до зелёной сборки.
6. Маркер `original/src/city/migration.done`.
7. После выполнения — архивация change (`openspec archive`).

Откат: `git checkout` затронутых файлов + удаление маркера.

## Open Questions

Нет.