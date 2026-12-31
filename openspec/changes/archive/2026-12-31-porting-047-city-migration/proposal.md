# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/migration.c` (+ `city/migration.h`) — годовая миграция
города: статус миграции по настроению города (`update_status` — пороги
sentiment 70/60/50/40/30/20 → процент 100/75/50/0/−10/−25/−50, потолок
населения через `tutorial_get_population_cap`, «война пугает иммигрантов» —
`city_figures_total_invading_enemies() > 3`), партии иммигрантов/эмигрантов с
очередями по 4 (`create_migrants`), создание фигур через
`house_population_create_immigrants`/`create_emigrants`, одноразовое сообщение
об эмиграции (`MESSAGE_EMIGRATION`), причина отсутствия иммиграции
(`determine_no_immigration_cause` — remapping `low_mood_cause` →
`no_immigration_cause`) и геттеры для advisor-окон. 170 строк C-кода + 18 строк
заголовка (7 публичных функций + 4 static-хелпера; собственных типов,
констант и static-состояния у модуля нет — всё состояние живёт в
`city_data.migration`, 13 полей).

Kotlin-файл `city/Migration.kt` **существует, но является заглушкой** (KDoc
файла: «Миграция города — файл-заглушка модуля `city/migration.c` (+
`city/migration.h`)»): перенесена одна функция `cityMigrationUpdate` (no-op,
вызывается из `building/HousePopulation.kt:330`). Остальные 6 публичных
функций и 4 static-хелпера отсутствуют. Маркера `original/src/city/migration.done`
нет. По правилу задачи 2 (KDoc — заглушка) файл **переписывается** реальной
реализацией.

## What Changes

- `src/main/kotlin/com/bsl90/exp/julius/city/Migration.kt` — **переписываемый
  файл** (сейчас заглушка): полный перенос `city/migration.c` +
  `city/migration.h` по скиллу `convert-c-to-kotlin`:
  - 7 публичных top-level `fun` (`cityMigrationUpdate`,
    `cityMigrationDetermineNoImmigrationCause`,
    `cityMigrationNoImmigrationCause`,
    `cityMigrationNoRoomForImmigrants`, `cityMigrationPercentage`,
    `cityMigrationNewcomers`, `cityMigrationResetNewcomers`) + 4 `private fun`
    static-хелпера (`updateStatus`, `createImmigrants`, `createEmigrants`,
    `createMigrants`) в C-порядке `migration.c:10–170`;
  - существующая `cityMigrationUpdate` заменяется реальной реализацией под
    тем же именем (её вызывает `building/HousePopulation.kt:330`);
  - C-логика переносится дословно с пометками в KDoc: смешанные строгие/
    нестрогие пороги sentiment (`> 70`, `> 60`, `>= 50`, `> 40`, `> 30`,
    `> 20`), ранние `return` при потолке населения и войне, накопление
    `newcomers += immigratedToday` (поле, не локальная сумма), очередь
    партий по 4 с одноразовым сообщением `MESSAGE_EMIGRATION`, remapping
    причин отсутствия иммиграции;
  - KDoc на русском у каждой функции.
- Заглушка зависимости — **1 заглушка в 1 файле**: `tutorialGetPopulationCap`
  (`game/Tutorial.kt` — существующий файл-заглушка `game/tutorial.c`).
  Существующие без заглушек: `cityData`/`CityDataMigration`
  (`city/DataPrivate.kt:755`), `LowMoodCause`/`NoImmigrationCause`
  (`city/Constants.kt`), `cityFiguresTotalInvadingEnemies`
  (`city/Figures.kt:171`), `cityMessagePost` + `MESSAGE_EMIGRATION`
  (`city/Message.kt:1255,848`), `housePopulationCreateImmigrants`/
  `housePopulationCreateEmigrants` (`building/HousePopulation.kt:242,294`),
  `calcAdjustWithPercentage` (`core/Calc.kt:156` — существующая заглушка,
  тождество, change 035).
- Маркер `original/src/city/migration.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-047-city-migration`: модуль годовой миграции города — статус
  миграции по настроению (пороги sentiment, потолок населения, война), партии
  иммигрантов/эмигрантов с очередями по 4, создание фигур через
  `house_population`, одноразовое сообщение об эмиграции, причина отсутствия
  иммиграции, геттеры advisor-окон.

### Modified Capabilities

Нет — зависимости модуля (`cityData`, `LowMoodCause`/`NoImmigrationCause`,
`cityFiguresTotalInvadingEnemies`, `cityMessagePost` + `MESSAGE_EMIGRATION`,
`housePopulationCreateImmigrants`/`createEmigrants`,
`calcAdjustWithPercentage`) уже существуют и не меняются; новая заглушка
`tutorialGetPopulationCap` описана внутри спеки модуля (прецедент changes
044/046: зависимости описаны внутри спеки модуля).

## Impact

- **Переписываемый код:** `city/Migration.kt` (заглушка → полный перенос).
- **Заглушка зависимости (1 файл):**
  - `game/Tutorial.kt` — `tutorialGetPopulationCap(currentCap: Int): Int`
    (`game/tutorial.h:29`; `game/tutorial.c:95–111` — в tutorial-сценариях
    1/2 возвращает пониженный потолок 80/150/520, иначе `current_cap`);
    существующие объявления файла не изменяются.
- **Последствие заглушки для модуля:** `tutorialGetPopulationCap` →
  `currentCap` как есть — в tutorial-сценариях 1/2 потолок населения не
  понижается до 80/150/520 (миграция идёт до переданного потолка).
  Последствие существующей заглушки `calcAdjustWithPercentage` → `value`:
  размер партии считается без процентной поправки (`calcAdjustWithPercentage
  (12, percentage)` = 12 вместо `12 * percentage / 100`) до переноса
  `core/calc.c`. Зафиксировано в KDoc модуля.
- **Kotlin-потребитель (не требует правок):** `building/HousePopulation.kt:15,330`
  — `cityMigrationUpdate()` в `housePopulationUpdateMigration`; имя функции
  сохраняется, семантика меняется с «no-op» на реальную (годовой миграционный
  цикл начинает обновлять статус и создавать иммигрантов/эмигрантов).
- **Оригинальные исходники:** только маркер `original/src/city/migration.done`.
- **C-потребители (не портированы):** 4 файла —
  `building/house_population.c:187` (`city_migration_update`),
  `game/tick.c:73` (`city_migration_reset_newcomers`),
  `window/advisor/population.c:358,363,366,369` и
  `window/advisor/chief.c:71,73,75,79` (геттеры), `window/advisors.c:125`
  (`city_migration_determine_no_immigration_cause`) — имена функций
  сохраняются, правок не требуют.