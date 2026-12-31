# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/military.c` (305 строк) + `city/military.h` (39 строк):**
- `military.h:4–37` — 25 объявлений публичных функций (порядок заголовка
  слегка расходится с `.c`: в `.h` `init_distant_battle` объявлена до
  `has_distant_battle`/`months_until_distant_battle`, в `.c` — после);
- `military.c:1–11` — `#include`: `city/military.h`, `building/menu.h`,
  `city/buildings.h`, `city/data_private.h`, `city/message.h`,
  `city/ratings.h`, `core/calc.h`, `empire/city.h`, `figure/formation.h`,
  `figure/formation_legion.h`, `scenario/distant_battle.h`;
- `military.c:14–47` — счётчики легионов легионеров (clear/add/has) и
  геттеры/сброс итогов (`total_legions`, `total_soldiers`,
  `empire_service_legions`);
- `military.c:49–64` — `update_totals`: обнуление трёх счётчиков, проход
  `for (i = 1; i < MAX_FORMATIONS; i++)` по `formation_get(i)`; при
  `in_use && is_legion` — `total_legions++`, `total_soldiers +=
  num_figures`; дополнительно при `empire_service && num_figures > 0` —
  `empire_service_legions++`;
- `military.c:66–81` — атака туземцев: `is_native_attack_active`
  (`native_attack_duration > 0`), `start_native_attack` (duration = 2),
  `decrease_native_attack_duration` (декремент под защитой от 0);
- `military.c:83–157` — публичная часть дальней битвы: выбор города
  (`empire_city_get_vulnerable_roman`), геттеры города/силы, `dispatch`
  (`roman_months_to_travel_forth = scenario_distant_battle_roman_travel_months()`),
  геттеры движения и пройденных месяцев, `has_distant_battle` (любая из 4
  партий), `months_until_distant_battle`, `init_distant_battle`
  (traveled = 1/1, months_until_battle = 24, `total_count++`, счётчики в
  пути обнулены);
- `military.c:159–188` — static `update_time_traveled`: путь врага по
  `scenario_distant_battle_enemy_travel_months()`; путь римлян под флагом
  отправки — вычитание 2 или 1 в зависимости от сравнения остатков, клампы
  `[1, roman_travel_months]`;
- `military.c:190–203` — static `set_city_vulnerable` (под защитой
  `city != 0`) и `set_city_foreign` (`empire_city_set_foreign` под защитой,
  `city_foreign_months_left = 24` **безусловно**);
- `military.c:205–235` — static `player_has_won`: при
  `roman_strength < enemy_strength` — 0/потери 100%; иначе
  `calc_percentage(roman_strength - enemy_strength, roman_strength)` и
  лестница `pct_loss` (< 10 → 70, < 25 → 50, < 50 → 25, < 75 → 15,
  < 100 → 10, < 150 → 5, иначе 0); в конце **всегда**
  `formation_legions_kill_in_distant_battle(pct_loss)`;
- `military.c:237–266` — static `fight_distant_battle`: 4 ветки (нет войск →
  LOST_NO_TROOPS/favor −50; > 2 → LOST_TOO_LATE/favor −25/travel_back;
  `!player_has_won()` → LOST_TOO_WEAK/favor −10/traveled = 0 без возврата;
  иначе → WON/favor +25/триумфальная арка/`building_menu_update`/
  `won_count++`/`city_foreign_months_left = 0`/travel_back); в конце общий
  сброс `months_until_battle = 0`, `enemy_months_traveled = 0`,
  `roman_months_to_travel_forth = 0`;
- `military.c:268–291` — static `update_aftermath`: обратный отсчёт
  `roman_months_to_travel_back` с синхронизацией `roman_months_traveled`; по
  достижении 0 — сообщение TROOPS_RETURN_FAILED/VICTORIOUS (параметр
  `city_data.map.exit_point.grid_offset`) +
  `formation_legions_return_from_distant_battle()`; иначе отсчёт
  `city_foreign_months_left` с сообщением CITY_RETAKEN +
  `set_city_vulnerable()`;
- `military.c:293–305` — `process_distant_battle`: преддекремент
  `--months_until_battle`; результат > 0 → `update_time_traveled()`, иначе →
  `fight_distant_battle()`; при входе <= 0 → `update_aftermath()`.

Собственных типов, констант и static-состояния у модуля нет — всё состояние
в `city_data.military` и `city_data.distant_battle`.

**Зависимости — что уже есть (проверено поиском по `src/main/kotlin`):**
- `cityData` — `city/DataPrivate.kt:1777`; `CityDataMilitary` — `:309`
  (5 полей: `totalLegions`, `totalSoldiers`, `empireServiceLegions`,
  `legionaryLegions`, `nativeAttackDuration`; поле `cityData.military` —
  `:1707`); `CityDataDistantBattle` — `:343` (11 полей; поле
  `cityData.distantBattle` — `:1710`); `cityData.map.exitPoint` —
  `city/Map.kt:48` (поле `gridOffset` — `city/Map.kt:88–92`);
- `formationGet` — `figure/Formation.kt:45` (существующая заглушка,
  возвращает `Formation(id)`); `MAX_FORMATIONS = 50` — `figure/Formation.kt:6`;
- `cityMessagePost` — `city/Message.kt:1255` (реальная реализация, change
  046) и константы `MESSAGE_DISTANT_BATTLE_LOST_NO_TROOPS = 84` — `:686`,
  `..._LOST_TOO_LATE = 85` — `:692`, `..._LOST_TOO_WEAK = 86` — `:698`,
  `..._WON = 87` — `:704`, `MESSAGE_TROOPS_RETURN_FAILED = 88` — `:710`,
  `MESSAGE_TROOPS_RETURN_VICTORIOUS = 89` — `:716`,
  `MESSAGE_DISTANT_BATTLE_CITY_RETAKEN = 90` — `:722`;
- `cityRatingsChangeFavor` — `city/Ratings.kt:69` (реальная реализация);
- `Calc.calcPercentage` — `core/Calc.kt:16` (существующая **заглушка**,
  возвращает 0; реализация `core/calc.c` не перенесена);
- `cityBuildingsEarnTriumphalArch` — `city/Buildings.kt:300` (реальная
  реализация, change 031);
- `buildingMenuUpdate` — `building/Menu.kt:692` (реальная реализация).

**Зависимости, которых нет (заглушки, 1 файл = 1 C-модуль):**
- `empire_city_get_vulnerable_roman` / `empire_city_set_vulnerable` /
  `empire_city_set_foreign` (`empire/city.h:48,52,54`; `empire/city.c:181–193`
  — поиск последнего города типа `EMPIRE_CITY_VULNERABLE_ROMAN` в `cities[]`,
  0 если нет; `:330–333` — `type = EMPIRE_CITY_VULNERABLE_ROMAN`;
  `:335–338` — `type = EMPIRE_CITY_DISTANT_FOREIGN`) → `empire/City.kt`
  (существующий файл-заглушка `empire/city.c` с 3 функциями:
  `empireCanImportResource`, `empireCanProduceResource`,
  `empireCanProduceResourcePotentially`);
- `scenario_distant_battle_roman_travel_months` /
  `scenario_distant_battle_enemy_travel_months` (`scenario/distant_battle.h:5,6`;
  `scenario/distant_battle.c:17–25` — геттеры полей
  `scenario.empire.distant_battle_*_travel_months`) → **новый файл**
  `scenario/DistantBattle.kt` (в пакете `scenario/` пока нет файла этого
  модуля: есть `Building.kt`, `Invasion.kt`, `Property.kt`, `ScenarioMap.kt`);
- `formation_legions_kill_in_distant_battle` /
  `formation_legions_return_from_distant_battle` (`figure/formation_legion.h:25,27`;
  `figure/formation_legion.c:235–243` — убитки солдат легионов с флагом
  `in_distant_battle` по проценту; `:259–267` — возврат солдат: сброс
  `in_distant_battle` и action state 88) → `figure/FormationLegion.kt`
  (существующий файл с 4 функциями: `formationLegionDeleteForFort`,
  `formationLegionCreateForFort`, `formationLegionUpdateRecruitStatus`,
  `formationLegionCurse`);
- поля `num_figures` (`figure/formation.h:73`) и `empire_service`
  (`figure/formation.h:102`) структуры `formation` → `figure/Formation.kt`
  (структура `Formation` — существующая заглушка с 7 полями; KDoc структуры:
  «оставлены только поля, используемые портируемым кодом; полный набор полей
  C-структуры будет добавлен по мере переноса модулей»).

**Существующее состояние `city/Military.kt`:** файл — заглушка (KDoc файла:
«Городские военные — порт `city/military.h`. ЗАГЛУШКА: реализованы только
функции, используемые портируемым кодом»): одна функция
`cityMilitaryHasLegionaryLegions(): Boolean = false`. Остальные 24 публичных
функции и 6 static-хелперов отсутствуют. Маркер
`original/src/city/military.done` отсутствует.

**Потребители:** Kotlin-потребители — 2 файла: `building/Warehouse.kt:6,869`
и `building/Barracks.kt:5,89` (`cityMilitaryHasLegionaryLegions()` в
булевых контекстах `&&`); имя и сигнатура сохраняются, правок не требуют.
C-потребители (не портированы) — 17 файлов: `input/cursor.c:370`,
`figuretype/native.c:53`, `figure/formation_legion.c:201`,
`figure/formation.c:218,226,535`, `window/advisor/military.c:74–96`,
`window/advisor/chief.c:135,137`, `window/advisor/imperial.c:107–249`,
`window/military_menu.c:92`, `window/city.c:182–383`,
`window/building/military.c:438`, `window/empire.c:239–368`,
`building/warehouse.c:465`, `building/barracks.c:31`, `map/natives.c:200,220`,
`game/file.c:179,239`, `widget/city.c:209`, `scenario/distant_battle.c:47,50,55`
— имена функций сохраняются.

## Goals / Non-Goals

**Goals:**
- Точный перенос `city/military.c` + `city/military.h` в один файл
  `city/Military.kt`: 25 публичных функций и 6 static-хелперов — в C-порядке;
- дословное сохранение C-логики и C-quirk'ов (проверка «римского» города по
  `cityForeignMonthsLeft`, вызов убиток внутри `playerHasWon`, лестница
  потерь, 4 ветки `fightDistantBattle` с общим сбросом, unconditional
  `cityForeignMonthsLeft = 24`, преддекремент в `processDistantBattle`) с
  пометками в KDoc;
- 4 заглушки зависимостей в файлах-владельцах (`empire/City.kt`,
  `scenario/DistantBattle.kt`, `figure/FormationLegion.kt`,
  `figure/Formation.kt`);
- `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реализация C-потребителей (`scenario/distant_battle.c`,
  `window/advisor/*`, `window/empire.c` и др.) — не портированы;
- Перенос `empire/city.c`, `scenario/distant_battle.c`,
  `figure/formation_legion.c`, `core/calc.c` — зависимости остаются
  заглушками;
- Полный перенос структуры `Formation` (добавляются только 2 нужных поля);
- Правки `building/Warehouse.kt` / `building/Barracks.kt` — имя и сигнатура
  `cityMilitaryHasLegionaryLegions` сохраняются.

## Decisions

### D1: `Military.kt` — переписываемый файл, имя и сигнатура `cityMilitaryHasLegionaryLegions` сохраняются

`city/Military.kt` существует и помечен заглушкой (правило задачи 2:
«перепиши»). Файл переписывается по скиллу `convert-c-to-kotlin`: KDoc
файла-заголовка → функции в C-порядке. Существующая
`cityMilitaryHasLegionaryLegions(): Boolean` заменяется реальной реализацией
под тем же именем и сигнатурой — её вызывают `building/Warehouse.kt:869` и
`building/Barracks.kt:89` в булевых контекстах, поэтому смена типа на `Int`
потребовала бы правок двух чужих файлов (правило задачи: таска = один файл).
Прецедент Boolean-предикатов: `buildingIsHouse`/`buildingIsFort`
(`building/Building.kt:950,962` — C `int`-предикаты, портированные в
`Boolean`). Альтернатива — удалить файл и создать заново: отклонена — лишний
diff без выгоды.

### D2: Порядок объявлений — точный C-порядок `military.c`

KDoc файла-заголовка → 25 публичных `fun` и 6 `private fun` static-хелперов
в C-порядке `military.c:14–305` (static-хелпер на своём месте в C-порядке —
прецедент D2 change 042/044/045/046/047): `cityMilitaryClearLegionaryLegions`,
`cityMilitaryAddLegionaryLegion`, `cityMilitaryHasLegionaryLegions`,
`cityMilitaryTotalLegions`, `cityMilitaryTotalSoldiers`,
`cityMilitaryEmpireServiceLegions`, `cityMilitaryClearEmpireServiceLegions`,
`cityMilitaryUpdateTotals`, `cityMilitaryIsNativeAttackActive`,
`cityMilitaryStartNativeAttack`, `cityMilitaryDecreaseNativeAttackDuration`,
`cityMilitaryDetermineDistantBattleCity`, `cityMilitaryDistantBattleCity`,
`cityMilitaryDistantBattleCityIsRoman`,
`cityMilitaryDistantBattleEnemyStrength`, `cityMilitaryDispatchToDistantBattle`,
`cityMilitaryDistantBattleRomanArmyIsTraveling`,
`...TravelingForth`, `...TravelingBack`,
`cityMilitaryDistantBattleEnemyMonthsTraveled`,
`cityMilitaryDistantBattleRomanMonthsTraveled`, `cityMilitaryHasDistantBattle`,
`cityMilitaryMonthsUntilDistantBattle`, `cityMilitaryInitDistantBattle`,
`updateTimeTraveled` (private), `setCityVulnerable` (private),
`setCityForeign` (private), `playerHasWon` (private), `fightDistantBattle`
(private), `updateAftermath` (private), `cityMilitaryProcessDistantBattle`.
Порядок `.h` не используется как ориентир: в `.c` `has_distant_battle` и
`months_until_distant_battle` стоят до `init_distant_battle` — порт следует
`.c`. Констант и типов у модуля нет — файл начинается с KDoc и сразу
переходит к функциям.

### D3: Состояние модуля — только `cityData.military`/`cityData.distantBattle`, без `private object`

C-модуль не объявляет ни static-полей, ни static-struct: все чтения/записи
идут через глобальный `city_data` (подструктуры `military` —
`city/DataPrivate.kt:1707` и `distantBattle` — `:1710`). Порт обращается к
тем же полям `cityData.military.*`/`cityData.distantBattle.*` напрямую;
`private object` не создаётся (правило module-conventions: `private object` —
только для C-`static`-состояния модуля).

### D4: C-quirk'и — дословно с пометками в KDoc

1. **`distantBattleCityIsRoman` смотрит не на город** (`military.c:93–96`):
   проверка `city_foreign_months_left <= 0`, а не поля `city` — дословно,
   quirk в KDoc;
2. **`updateTotals` с индекса 1** (`military.c:54`): `for (i = 1;
   i < MAX_FORMATIONS; i++)` — формат 0 пропускается; граница дословно;
3. **Убитки внутри `playerHasWon`** (`military.c:233`):
   `formation_legions_kill_in_distant_battle(pct_loss)` вызывается при каждом
   исходе — и при победе (потери по лестнице), и при поражении (100%) —
   вызов остаётся внутри `playerHasWon`, не выносится в `fightDistantBattle`;
4. **Лестница `pct_loss`** (`military.c:217–231`): цепочка `if/else if`
   (< 10 → 70, < 25 → 50, < 50 → 25, < 75 → 15, < 100 → 10, < 150 → 5,
   иначе 0) переносится дословно, не таблицей;
5. **4 ветки `fightDistantBattle` + общий сброс** (`military.c:237–266`):
   порядок ветвей (нет войск / > 2 / `!playerHasWon()` / победа) и общий
   сброс `months_until_battle = 0`, `enemy_months_traveled = 0`,
   `roman_months_to_travel_forth = 0` в конце — дословно;
6. **`setCityForeign` пишет 24 безусловно** (`military.c:197–203`): защита
   `city != 0` охватывает только `empire_city_set_foreign`;
   `city_foreign_months_left = 24` пишется всегда — дословно;
7. **Преддекремент в `processDistantBattle`** (`military.c:296`):
   `--months_until_battle` до проверки; результат > 0 → движение, иначе
   битва — дословно;
8. **Синхронизация `romanMonthsTraveled` в `updateAftermath`**
   (`military.c:272`): `roman_months_traveled = roman_months_to_travel_back`
   на каждом шаге отсчёта — дословно;
9. **`Int` 0/1 для новых предикатов**: `isNativeAttackActive`,
   `distantBattleCityIsRoman`, `distantBattleRomanArmyIsTraveling`
   (`...Forth`/`...Back`), `hasDistantBattle` — C `int` 0/1, порт возвращает
   `Int` через `if`/сравнение (правило «`Int` везде», прецедент D4.8 change
   047); исключение — `hasLegionaryLegions` (D1: существующая сигнатура
   `Boolean`).

### D5: Заглушки `empire/City.kt` — 0 и no-op

Правило stubs-and-markers «заглушка возвращает значение нетронутого C-состояния»:
- `empireCityGetVulnerableRoman()` → 0: C (`empire/city.c:181–193`) ищет
  последний город типа `EMPIRE_CITY_VULNERABLE_ROMAN` в `cities[]`; в
  нетронутом состоянии (массив городов не заполнен портируемым кодом) C
  вернул бы 0. Последствие: `determineDistantBattleCity` устанавливает
  `cityData.distantBattle.city = 0`;
- `empireCitySetVulnerable(cityId)` / `empireCitySetForeign(cityId)` → no-op:
  C пишет `type` в `cities[city_id]`; массива городов в Kotlin пока нет.
  Последствие: тип города не меняется (в `updateAftermath` город не
  становится уязвимым/чужим). Альтернатива — завести `cities[]`/`EmpireCity`
  в файле: отклонена — перенос чужого состояния (`empire/city.c` не перенесён,
  правило «не реализовывай зависимый модуль заодно»).

### D6: Заглушки `scenario/DistantBattle.kt` — новый файл, возврат 0

Файл-заглушка создаётся по правилу stubs-and-markers (один C-модуль — один
`.kt`-файл): `scenario/distant_battle.h` + функции-заглушки из
`scenario/distant_battle.c:17–25`. Обе функции возвращают 0 — значение
нетронутого состояния `scenario.empire.distant_battle_*_travel_months`
(структура `scenario` в Kotlin не перенесена; в C заполняется
`scenario_distant_battle_set_*_travel_months` из `empire_object_init_*`).
Последствия: `dispatchToDistantBattle` устанавливает
`romanMonthsToTravelForth = 0` → `fightDistantBattle` всегда идёт в ветку
LOST_NO_TROOPS; в `updateTimeTraveled` `enemyMonthsTraveled = 1` (ветка
`< enemyTravelMonths` недостижима). Альтернатива — перенести геттеры вместе
со структурой `scenario`: отклонена — потребовала бы порт `scenario/data.h`
(чужой модуль).

### D7: Заглушки `figure/FormationLegion.kt` — no-op

- `formationLegionsKillInDistantBattle(killPercentage)` → no-op: C
  (`figure/formation_legion.c:235–243`) убивает солдат легионов с флагом
  `in_distant_battle` через static `kill_soldiers`. Последствие: потери в
  дальней битве не начисляются;
- `formationLegionsReturnFromDistantBattle()` → no-op: C (`:259–267`)
  сбрасывает `in_distant_battle` и переводит живых солдат в action state
  88. Последствие: солдаты визуально не возвращаются из дальнего боя.
  Существующие 4 объявления файла не изменяются.

### D8: Поля `numFigures`/`empireService` — добавление в существующую структуру `Formation`

`updateTotals` читает `m->num_figures` и `m->empire_service`
(`military.c:58–60`), а существующая структура `Formation`
(`figure/Formation.kt:14–33`) содержит только 7 полей. KDoc структуры
прямо предусматривает добавление полей по мере переноса модулей. Поля
добавляются в конец структуры (`numFigures`, затем `empireService` —
относительный C-порядок сохраняется: `num_figures` — `formation.h:73`,
`empire_service` — `:102`), тип `var: Int = 0` (memset-дефолт), KDoc в стиле
существующих полей. Пометка **заглушка** структуры сохраняется (набор полей
всё ещё частичный). Альтернатива — геттеры-аксессоры поверх `formationGet`:
отклонена — C читает поля структуры напрямую, аксессоры исказили бы транслит
`m->num_figures` → `m.numFigures`.

### D9: `Calc.calcPercentage` — существующая заглушка, без новой

Зависимость уже объявлена (`core/Calc.kt:16`, возвращает 0) — правило
задачи 4 («если функций ещё нет — напиши заглушку») не срабатывает:
функция есть. Новая заглушка не нужна; последствие фиксируется в KDoc
файла-заголовка `city/Military.kt`: при победе `pctAdvantage = 0` →
`pctLoss = 70` (ветка `< 10`) вместо реальной лестницы 70/50/25/15/10/5/0
до переноса `core/calc.c`.

## Risks / Trade-offs

- [Переписывание `Military.kt` (D1)] → риск потерять имя и сигнатуру
  `cityMilitaryHasLegionaryLegions` (потребители — `building/Warehouse.kt:869`,
  `building/Barracks.kt:89`); снимается сохранением имени/сигнатуры и
  проверкой компиляции.
- [C-quirk'и (D4)] → риск «выровнять» `distantBattleCityIsRoman` до проверки
  поля `city`, вынести убитки из `playerHasWon`, сделать `setCityForeign`
  условным или убрать преддекремент; переносится дословно, quirk'и — в KDoc.
- [Лестница `pct_loss` (D4.4)] → риск перепутать границы 10/25/50/75/100/150
  и значения 70/50/25/15/10/5/0; снимается построчной сверкой с
  `military.c:217–231`.
- [4 ветки `fightDistantBattle` (D4.5)] → риск перепутать порядок ветвей и
  пропустить общий сброс; снимается построчной сверкой с `military.c:237–266`.
- [Заглушки зависимостей (D5–D7)] → последствия приняты: дальняя битва до
  переноса `empire/city.c`, `scenario/distant_battle.c`,
  `figure/formation_legion.c` и `core/calc.c` идёт по ветке LOST_NO_TROOPS
  без убиток и возврата; зафиксировано в KDoc заглушек и файла-заголовка
  модуля.
- [Откат] → тривиален: `git checkout` `city/Military.kt`, `empire/City.kt`,
  `figure/FormationLegion.kt`, `figure/Formation.kt` + удаление
  `scenario/DistantBattle.kt` + удаление маркера
  `original/src/city/military.done`.

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/military.done`
   отсутствует; состояние `city/Military.kt` зафиксировано (заглушка —
   стратегия «переписать», D1).
2. Проверка зависимостей (read-only): существующие — `city/DataPrivate.kt`,
   `city/Map.kt`, `figure/Formation.kt`, `city/Message.kt`, `city/Ratings.kt`,
   `core/Calc.kt`, `city/Buildings.kt`, `building/Menu.kt`; отсутствующие —
   `empire/City.kt` (3 функции), `scenario/DistantBattle.kt` (новый, 2
   функции), `figure/FormationLegion.kt` (2 функции), `figure/Formation.kt`
   (2 поля). Ожидаемо: всё зафиксировано, список `#include` `military.c`
   (11 заголовков) сверен с фактическими зависимостями.
3. Заглушки зависимостей (4 таски, по 1 файлу): `empire/City.kt` (D5),
   `scenario/DistantBattle.kt` (D6), `figure/FormationLegion.kt` (D7),
   `figure/Formation.kt` (D8).
4. `city/Military.kt`: полный перенос `military.c` + `military.h`
   (D1–D4, D9).
5. `mvn compile` до зелёной сборки.
6. Маркер `original/src/city/military.done`.
7. После выполнения — архивация change (`openspec archive`).

Откат: `git checkout` затронутых файлов + удаление нового файла
`scenario/DistantBattle.kt` + удаление маркера.

## Open Questions

Нет.