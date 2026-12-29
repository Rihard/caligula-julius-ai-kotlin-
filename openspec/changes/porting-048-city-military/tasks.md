# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/military.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Military.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация:
  чтение KDoc файла выполнено, состояние зафиксировано (ожидаемо: заглушка —
  KDoc файла «Городские военные — порт `city/military.h`. ЗАГЛУШКА:
  реализованы только функции, используемые портируемым кодом», единственная
  функция `cityMilitaryHasLegionaryLegions(): Boolean = false`; остальные 24
  публичных функции и 6 static-хелперов отсутствуют → переписывание, D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): `cityData`/`CityDataMilitary`/`CityDataDistantBattle` —
  `city/DataPrivate.kt:309,343,1707,1710,1777`; `cityData.map.exitPoint`
  (`gridOffset`) — `city/Map.kt:48,88–92`; `formationGet`/`MAX_FORMATIONS` —
  `figure/Formation.kt:45,6` (существующая заглушка `formationGet`);
  `cityMessagePost` — `city/Message.kt:1255` и константы
  `MESSAGE_DISTANT_BATTLE_LOST_NO_TROOPS = 84` — `:686`,
  `..._LOST_TOO_LATE = 85` — `:692`, `..._LOST_TOO_WEAK = 86` — `:698`,
  `..._WON = 87` — `:704`, `MESSAGE_TROOPS_RETURN_FAILED = 88` — `:710`,
  `MESSAGE_TROOPS_RETURN_VICTORIOUS = 89` — `:716`,
  `MESSAGE_DISTANT_BATTLE_CITY_RETAKEN = 90` — `:722` (реальные реализации);
  `cityRatingsChangeFavor` — `city/Ratings.kt:69` (реальная реализация);
  `Calc.calcPercentage` — `core/Calc.kt:16` (существующая заглушка,
  возвращает 0 — новая заглушка не нужна, D9);
  `cityBuildingsEarnTriumphalArch` — `city/Buildings.kt:300` (реальная
  реализация); `buildingMenuUpdate` — `building/Menu.kt:692` (реальная
  реализация). Ожидаемо: всё перечислено присутствует; отсутствуют
  `empireCityGetVulnerableRoman`/`empireCitySetVulnerable`/
  `empireCitySetForeign`, `scenarioDistantBattleRomanTravelMonths`/
  `scenarioDistantBattleEnemyTravelMonths`,
  `formationLegionsKillInDistantBattle`/
  `formationLegionsReturnFromDistantBattle` и поля `numFigures`/
  `empireService` структуры `Formation` — заглушки в тасках 2.2–2.5 (D5–D8).
  Верификация: каждая зависимость найдена в своём файле-владельце (имя и
  строка зафиксированы); поиск по `src/main/kotlin` подтверждает отсутствие
  существующих объявлений шести функций и двух полей; список `#include`
  `military.c` (`city/military.h`, `building/menu.h`, `city/buildings.h`,
  `city/data_private.h`, `city/message.h`, `city/ratings.h`, `core/calc.h`,
  `empire/city.h`, `figure/formation.h`, `figure/formation_legion.h`,
  `scenario/distant_battle.h`) сверен с фактическими зависимостями.
- [x] 2.2 Добавить в `empire/City.kt` заглушки `empireCityGetVulnerableRoman(): Int`
  и `empireCitySetVulnerable(cityId: Int)`/`empireCitySetForeign(cityId: Int)`
  — C `empire_city_get_vulnerable_roman`/`empire_city_set_vulnerable`/
  `empire_city_set_foreign` (`empire/city.h:48,52,54`; `empire/city.c:181–193`
  — поиск последнего города типа `EMPIRE_CITY_VULNERABLE_ROMAN` в `cities[]`,
  0 если нет; `:330–333` — `type = EMPIRE_CITY_VULNERABLE_ROMAN`;
  `:335–338` — `type = EMPIRE_CITY_DISTANT_FOREIGN`): геттер возвращает 0
  («город не выбран», нетронутое состояние), сеттеры — no-op (массив городов
  в Kotlin не перенесён), KDoc по правилу stubs-and-markers.md — слово
  **заглушка**, C-файл, что делает C, последствия (тип города не меняется;
  `determineDistantBattleCity` получает 0); существующие объявления файла
  (3 функции) не изменяются. Верификация: функции объявлены с сигнатурами
  C-заголовка `empire/city.h:48,52,54`; KDoc каждой содержит **заглушку** и
  последствия; `mvn compile` без ошибок.
- [x] 2.3 Создать `scenario/DistantBattle.kt` — файл-заглушка модуля
  `scenario/distant_battle.c` (+ `scenario/distant_battle.h`) с двумя
  функциями: `scenarioDistantBattleRomanTravelMonths(): Int` и
  `scenarioDistantBattleEnemyTravelMonths(): Int` (`scenario/distant_battle.h:5,6`;
  `scenario/distant_battle.c:17–25` — геттеры полей
  `scenario.empire.distant_battle_*_travel_months`): обе возвращают 0
  (значение нетронутого состояния структуры `scenario`, не перенесённой в
  Kotlin), KDoc по правилу stubs-and-markers.md — слово **заглушка**, C-файл,
  что делает C, последствия (`dispatchToDistantBattle` получает
  `romanMonthsToTravelForth = 0` → битва всегда по ветке LOST_NO_TROOPS;
  `updateTimeTraveled` — `enemyMonthsTraveled = 1`). Верификация: файл
  создан в пакете `com.bsl90.exp.julius.scenario`; функции объявлены с
  сигнатурами C-заголовка `scenario/distant_battle.h:5,6`; KDoc содержит
  **заглушку** и последствия; `mvn compile` без ошибок.
- [x] 2.4 Добавить в `figure/FormationLegion.kt` заглушки
  `formationLegionsKillInDistantBattle(killPercentage: Int)` и
  `formationLegionsReturnFromDistantBattle()` — C
  `formation_legions_kill_in_distant_battle`/`formation_legions_return_from_distant_battle`
  (`figure/formation_legion.h:25,27`; `figure/formation_legion.c:235–243` —
  убитки солдат легионов с флагом `in_distant_battle` по проценту через
  static `kill_soldiers`; `:259–267` — возврат солдат: сброс
  `in_distant_battle` и action state 88): обе — no-op, KDoc по правилу
  stubs-and-markers.md — слово **заглушка**, C-файл, что делает C,
  последствия (потери в дальней битве не начисляются; солдаты не
  возвращаются); существующие объявления файла (4 функции) не изменяются.
  Верификация: функции объявлены с сигнатурами C-заголовка
  `figure/formation_legion.h:25,27`; KDoc каждой содержит **заглушку** и
  последствия; `mvn compile` без ошибок.
- [x] 2.5 Добавить в `figure/Formation.kt` в конец структуры `Formation`
  поля `numFigures` (C `int num_figures`, `figure/formation.h:73`) и
  `empireService` (C `int empire_service`, `figure/formation.h:102`) типа
  `var: Int = 0` с KDoc в стиле существующих полей (C-имя, строка
  `formation.h`, смысл); пометка **заглушка** структуры сохраняется (набор
  полей частичный); существующие поля не изменяются (D8). Верификация: оба
  поля объявлены с дефолтом 0 и KDoc; `mvn compile` без ошибок.

## 3. Конвертация

- [x] 3.1 Переписать `src/main/kotlin/com/bsl90/exp/julius/city/Military.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `city/military.c` +
  `city/military.h` в один файл в C-порядке (D1, D2) — KDoc файла-заголовка
  (включая последствия заглушек зависимостей: `Calc.calcPercentage` → 0,
  `scenarioDistantBattleRomanTravelMonths`/`...EnemyTravelMonths` → 0,
  `empireCityGetVulnerableRoman` → 0, `empireCitySetVulnerable`/
  `empireCitySetForeign` → no-op, `formationLegionsKillInDistantBattle`/
  `formationLegionsReturnFromDistantBattle` → no-op, D5–D7/D9); 6 `private fun`
  static-хелперов + 25 публичных top-level `fun` в C-порядке
  `military.c:14–305` (`cityMilitaryClearLegionaryLegions`,
  `cityMilitaryAddLegionaryLegion`, `cityMilitaryHasLegionaryLegions`,
  `cityMilitaryTotalLegions`, `cityMilitaryTotalSoldiers`,
  `cityMilitaryEmpireServiceLegions`, `cityMilitaryClearEmpireServiceLegions`,
  `cityMilitaryUpdateTotals`, `cityMilitaryIsNativeAttackActive`,
  `cityMilitaryStartNativeAttack`, `cityMilitaryDecreaseNativeAttackDuration`,
  `cityMilitaryDetermineDistantBattleCity`, `cityMilitaryDistantBattleCity`,
  `cityMilitaryDistantBattleCityIsRoman`,
  `cityMilitaryDistantBattleEnemyStrength`, `cityMilitaryDispatchToDistantBattle`,
  `cityMilitaryDistantBattleRomanArmyIsTraveling`,
  `cityMilitaryDistantBattleRomanArmyIsTravelingForth`,
  `cityMilitaryDistantBattleRomanArmyIsTravelingBack`,
  `cityMilitaryDistantBattleEnemyMonthsTraveled`,
  `cityMilitaryDistantBattleRomanMonthsTraveled`,
  `cityMilitaryHasDistantBattle`, `cityMilitaryMonthsUntilDistantBattle`,
  `cityMilitaryInitDistantBattle`, `updateTimeTraveled` (private),
  `setCityVulnerable` (private), `setCityForeign` (private),
  `playerHasWon` (private), `fightDistantBattle` (private),
  `updateAftermath` (private), `cityMilitaryProcessDistantBattle`);
  существующая `cityMilitaryHasLegionaryLegions` заменяется реальной
  реализацией под тем же именем и сигнатурой `Boolean` (её вызывают
  `building/Warehouse.kt:869` и `building/Barracks.kt:89`); состояние —
  только через `cityData.military`/`cityData.distantBattle`, без
  `private object` (D3); C-логика переносится дословно с пометками в KDoc
  (D4): проверка `distantBattleCityIsRoman` по `cityForeignMonthsLeft <= 0`
  (не по полю `city`), проход `updateTotals` с индекса 1 до
  `MAX_FORMATIONS - 1`, вызов `formationLegionsKillInDistantBattle(pctLoss)`
  внутри `playerHasWon` при каждом исходе, лестница `pctLoss`
  (< 10 → 70, < 25 → 50, < 50 → 25, < 75 → 15, < 100 → 10, < 150 → 5,
  иначе 0), 4 ветки `fightDistantBattle` с общим сбросом
  `monthsUntilBattle`/`enemyMonthsTraveled`/`romanMonthsToTravelForth` в
  конце, unconditional `cityForeignMonthsLeft = 24` в `setCityForeign`,
  преддекремент `--monthsUntilBattle` в `processDistantBattle`,
  синхронизация `romanMonthsTraveled` в `updateAftermath`; новые предикаты
  возвращают `Int` 0/1 (D4.9); KDoc на русском у каждой функции (C-имя,
  `@param`/`@return`, расхождения с C — в KDoc). Верификация: файл содержит
  все 31 функцию в C-порядке; ни одной пометки **заглушка** в KDoc функций
  модуля; структура соответствует спеке `porting-048-city-military`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `city/Military.kt`, `empire/City.kt`,
  `scenario/DistantBattle.kt`, `figure/FormationLegion.kt`,
  `figure/Formation.kt`); при ошибках — исправить и повторить до зелёной
  сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/military.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.