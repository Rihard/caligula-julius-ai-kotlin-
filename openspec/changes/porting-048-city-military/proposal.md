# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/military.c` (+ `city/military.h`) — городские военные:
счётчики легионов легионеров и легионов имперской службы, пересчёт итогов по
формациям (`update_totals` — проход по `formation_get(i)` с флагами
`in_use`/`is_legion`/`empire_service`), атака туземцев (длительность 2 месяца),
и полный цикл дальней битвы: выбор уязвимого римского города, отправка войска
(`dispatch_to_distant_battle`), движение армий (`update_time_traveled`), сама
битва (`fight_distant_battle` — 4 ветки: нет войск / поздно / слабы / победа,
лестница потерь 70/50/25/15/10/5/0 через `calc_percentage` и
`formation_legions_kill_in_distant_battle`) и последствия
(`update_aftermath` — возврат войск, захват города обратно). 305 строк C-кода +
39 строк заголовка (25 публичных функций + 6 static-хелперов; собственных
типов, констант и static-состояния у модуля нет — всё состояние живёт в
`city_data.military` (5 полей) и `city_data.distant_battle` (11 полей)).

Kotlin-файл `city/Military.kt` **существует, но является заглушкой** (KDoc
файла: «ЗАГЛУШКА: реализованы только функции, используемые портируемым кодом»):
перенесена одна функция `cityMilitaryHasLegionaryLegions` (no-op, `false`;
вызывается из `building/Warehouse.kt:869` и `building/Barracks.kt:89`).
Остальные 24 публичных функции и 6 static-хелперов отсутствуют. Маркера
`original/src/city/military.done` нет. По правилу задачи 2 (KDoc — заглушка)
файл **переписывается** реальной реализацией.

## What Changes

- `src/main/kotlin/com/bsl90/exp/julius/city/Military.kt` — **переписываемый
  файл** (сейчас заглушка): полный перенос `city/military.c` +
  `city/military.h` по скиллу `convert-c-to-kotlin`:
  - 25 публичных top-level `fun` и 6 `private fun` static-хелпера
    (`updateTimeTraveled`, `setCityVulnerable`, `setCityForeign`,
    `playerHasWon`, `fightDistantBattle`, `updateAftermath`) в C-порядке
    `military.c:14–305`;
  - существующая `cityMilitaryHasLegionaryLegions` заменяется реальной
    реализацией под тем же именем и сигнатурой `Boolean` (её вызывают
    `building/Warehouse.kt:869` и `building/Barracks.kt:89`);
  - C-логика переносится дословно с пометками в KDoc: проверка
    `distantBattleCityIsRoman` по полю `cityForeignMonthsLeft` (не по полю
    `city`), проход `updateTotals` с индекса 1, вызов
    `formationLegionsKillInDistantBattle` внутри `playerHasWon` (и при
    победе, и при поражении — 100%), лестница потерь 70/50/25/15/10/5/0,
    4 ветки `fightDistantBattle` с общим сбросом в конце, unconditional
    `cityForeignMonthsLeft = 24` в `setCityForeign`, преддекремент
    `--monthsUntilBattle` в `processDistantBattle`;
  - KDoc на русском у каждой функции.
- Заглушки зависимостей — **1 заглушка в 1 файле** (4 файла):
  - `empire/City.kt` (существующий файл-заглушка `empire/city.c`) —
    `empireCityGetVulnerableRoman`, `empireCitySetVulnerable`,
    `empireCitySetForeign`;
  - `scenario/DistantBattle.kt` — **новый файл** (порт `scenario/distant_battle.h`):
    `scenarioDistantBattleRomanTravelMonths`, `scenarioDistantBattleEnemyTravelMonths`;
  - `figure/FormationLegion.kt` (существующий файл, 4 функции) —
    `formationLegionsKillInDistantBattle`, `formationLegionsReturnFromDistantBattle`;
  - `figure/Formation.kt` — поля `numFigures` и `empireService` структуры
    `Formation` (KDoc структуры: «полный набор полей будет добавляться по
    мере переноса модулей» — `updateTotals` читает оба поля).
  Существующие без заглушек: `cityData`/`CityDataMilitary`/`CityDataDistantBattle`
  (`city/DataPrivate.kt:309,343,1707,1710,1777`), `formationGet`/`MAX_FORMATIONS`
  (`figure/Formation.kt:6,45`), `cityMessagePost` + 7 констант `MESSAGE_*`
  (`city/Message.kt:1255,686–722`), `cityRatingsChangeFavor`
  (`city/Ratings.kt:69`), `Calc.calcPercentage` (`core/Calc.kt:16` —
  существующая заглушка, возвращает 0), `cityBuildingsEarnTriumphalArch`
  (`city/Buildings.kt:300`), `buildingMenuUpdate` (`building/Menu.kt:692`),
  `cityData.map.exitPoint.gridOffset` (`city/Map.kt:48`).
- Маркер `original/src/city/military.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-048-city-military`: модуль городских военных — счётчики легионов
  легионеров и легионов имперской службы, пересчёт итогов по форматам, атака
  туземцев, полный цикл дальней битвы (выбор города, отправка, движение,
  битва с лестницей потерь, последствия и возврат войск).

### Modified Capabilities

Нет — зависимости модуля (`cityData`/`CityDataMilitary`/`CityDataDistantBattle`,
`formationGet`/`MAX_FORMATIONS`, `cityMessagePost` + `MESSAGE_*`,
`cityRatingsChangeFavor`, `Calc.calcPercentage`,
`cityBuildingsEarnTriumphalArch`, `buildingMenuUpdate`,
`cityData.map.exitPoint`) уже существуют и не меняются; новые заглушки
(`empire/City.kt`, `scenario/DistantBattle.kt`, `figure/FormationLegion.kt`,
поля `figure/Formation.kt`) описаны внутри спеки модуля (прецедент changes
044/046/047: зависимости описаны внутри спеки модуля).

## Impact

- **Переписываемый код:** `city/Military.kt` (заглушка → полный перенос).
- **Заглушки зависимостей (4 файла):**
  - `empire/City.kt` — `empireCityGetVulnerableRoman(): Int`
    (`empire/city.h:48`; `empire/city.c:181–193` — поиск последнего города
    типа `EMPIRE_CITY_VULNERABLE_ROMAN`), `empireCitySetVulnerable(cityId)`
    (`empire/city.c:330–333` — `type = EMPIRE_CITY_VULNERABLE_ROMAN`),
    `empireCitySetForeign(cityId)` (`empire/city.c:335–338` —
    `type = EMPIRE_CITY_DISTANT_FOREIGN`); существующие объявления файла
    (3 функции) не изменяются;
  - `scenario/DistantBattle.kt` (новый) —
    `scenarioDistantBattleRomanTravelMonths(): Int` и
    `scenarioDistantBattleEnemyTravelMonths(): Int`
    (`scenario/distant_battle.h:5,6`; `scenario/distant_battle.c:17–25` —
    геттеры полей `scenario.empire.distant_battle_*_travel_months`);
  - `figure/FormationLegion.kt` — `formationLegionsKillInDistantBattle(killPercentage)`
    (`figure/formation_legion.h:25`; `figure/formation_legion.c:235–243` —
    убитки солдат легионов в дальнем бою) и
    `formationLegionsReturnFromDistantBattle()` (`formation_legion.h:27`;
    `formation_legion.c:259–267` — возврат солдат из дальнего боя);
    существующие объявления файла (4 функции) не изменяются;
  - `figure/Formation.kt` — поля `numFigures` (C `int num_figures`,
    `formation.h:73`) и `empireService` (C `int empire_service`,
    `formation.h:102`) структуры `Formation`; существующие поля не изменяются.
- **Последствия заглушек для модуля:**
  - `Calc.calcPercentage` → 0 (существующая заглушка): при победе
    `pctAdvantage = 0` → `pctLoss = 70` (ветка `< 10`) вместо реальной
    лестницы 70/50/25/15/10/5/0;
  - `scenarioDistantBattleRomanTravelMonths` → 0: `dispatchToDistantBattle`
    устанавливает `romanMonthsToTravelForth = 0` → `fightDistantBattle`
    всегда идёт в ветку `MESSAGE_DISTANT_BATTLE_LOST_NO_TROOPS`;
  - `scenarioDistantBattleEnemyTravelMonths` → 0: в `updateTimeTraveled`
    `enemyMonthsTraveled = 1` (ветка `< enemyTravelMonths` недостижима);
  - `empireCityGetVulnerableRoman` → 0: `determineDistantBattleCity`
    устанавливает `cityData.distantBattle.city = 0`;
  - `empireCitySetVulnerable`/`empireCitySetForeign` → no-op: тип города не
    меняется;
  - `formationLegionsKillInDistantBattle`/`formationLegionsReturnFromDistantBattle`
    → no-op: потери и возврат солдат не выполняются;
  - `Formation.numFigures`/`empireService` = 0: `updateTotals` считает
    легионы с 0 солдат.
  Зафиксировано в KDoc модуля.
- **Kotlin-потребители (не требуют правок):** `building/Warehouse.kt:6,869`
  и `building/Barracks.kt:5,89` — `cityMilitaryHasLegionaryLegions()`; имя и
  сигнатура `Boolean` сохраняются, семантика меняется с `false` на реальную
  (наличие легионов легионеров).
- **Оригинальные исходники:** только маркер `original/src/city/military.done`.
- **C-потребители (не портированы):** 17 файлов — `input/cursor.c:370`,
  `figuretype/native.c:53`, `figure/formation_legion.c:201`,
  `figure/formation.c:218,226,535`, `window/advisor/military.c:74–96`,
  `window/advisor/chief.c:135,137`, `window/advisor/imperial.c:107–249`,
  `window/military_menu.c:92`, `window/city.c:182–383`,
  `window/building/military.c:438`, `window/empire.c:239–368`,
  `building/warehouse.c:465`, `building/barracks.c:31`,
  `map/natives.c:200,220`, `game/file.c:179,239`, `widget/city.c:209`,
  `scenario/distant_battle.c:47,50,55` — имена функций сохраняются, правок
  не требуют.