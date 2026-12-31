# porting-048-city-military Specification

## Purpose

Модуль городских военных Julius: счётчики легионов легионеров и легионов
имперской службы, пересчёт итогов по форматам, атака туземцев и полный цикл
дальней битвы (выбор уязвимого города, отправка войска, движение армий,
битва с лестницей потерь, последствия и возврат войск) — порт модуля
`city/military.c` (+ `city/military.h`) на Kotlin.

## Requirements

### Requirement: Файл модуля `city/Military.kt`

Весь модуль `city/military.c` + `city/military.h` SHALL жить в одном
Kotlin-файле `city/Military.kt`: KDoc файла-заголовка → 25 публичных
top-level `fun` и 6 `private fun` static-хелперов в C-порядке
`military.c:14–305`. Существующий заглушка-файл переписывается. Собственных
типов, констант и static-состояния у модуля нет — всё состояние идёт через
`cityData.military` и `cityData.distantBattle`.

#### Scenario: Состав файла

- **WHEN** прочитан `city/Military.kt`
- **THEN** файл содержит 25 публичных функций и 6 static-хелперов
  (`updateTimeTraveled`, `setCityVulnerable`, `setCityForeign`,
  `playerHasWon`, `fightDistantBattle`, `updateAftermath`) в C-порядке
  `military.c:14–305`; других файлов модуля не создаётся

#### Scenario: Заглушка заменена реализацией

- **WHEN** прочитан `city/Military.kt` после переноса
- **THEN** ни одна функция модуля не помечена **заглушкой** в KDoc;
  существующая `cityMilitaryHasLegionaryLegions` имеет то же имя и сигнатуру
  `Boolean` с реальным телом (`cityData.military.legionaryLegions > 0`);
  остальные 24 публичных функции и 6 хелперов добавлены

### Requirement: Легионы легионеров и легионы имперской службы

Модуль SHALL определить счётчики легионов легионеров (clear/add/has —
порт `military.c:14–27`), геттеры и сброс итогов (`totalLegions`,
`totalSoldiers`, `empireServiceLegions` — порт `military.c:29–47`) и
пересчёт итогов по форматам `cityMilitaryUpdateTotals()` (порт
`military.c:49–64`).

#### Scenario: Счётчик легионов легионеров

- **WHEN** вызваны `cityMilitaryClearLegionaryLegions()`, затем
  `cityMilitaryAddLegionaryLegion()` (один раз), затем
  `cityMilitaryHasLegionaryLegions()`
- **THEN** `cityData.military.legionaryLegions` равен 0, затем 1; геттер
  возвращает `true` при значении > 0 и `false` при 0 (`military.c:14–27`)

#### Scenario: Геттеры итогов

- **WHEN** вызваны `cityMilitaryTotalLegions()`,
  `cityMilitaryTotalSoldiers()` и `cityMilitaryEmpireServiceLegions()`
- **THEN** возвращены `cityData.military.totalLegions`,
  `totalSoldiers` и `empireServiceLegions` соответственно;
  `cityMilitaryClearEmpireServiceLegions()` обнуляет
  `empireServiceLegions` (`military.c:29–47`)

#### Scenario: Пересчёт итогов по форматам

- **WHEN** вызван `cityMilitaryUpdateTotals()`
- **THEN** `empireServiceLegions`, `totalSoldiers` и `totalLegions`
  обнулены; затем для каждого формата `i` от 1 до `MAX_FORMATIONS - 1`
  (индекс 0 пропускается) с `inUse != 0` и `isLegion != 0`:
  `totalLegions++`, `totalSoldiers += numFigures`; дополнительно при
  `empireService != 0` и `numFigures > 0` — `empireServiceLegions++`
  (`military.c:49–64`)

### Requirement: Атака туземцев

Модуль SHALL определить `cityMilitaryIsNativeAttackActive()` (порт
`military.c:66–69` — `nativeAttackDuration > 0`),
`cityMilitaryStartNativeAttack()` (порт `military.c:71–74` — длительность
2) и `cityMilitaryDecreaseNativeAttackDuration()` (порт `military.c:76–81` —
декремент под защитой от отрицательных значений).

#### Scenario: Начало и конец атаки

- **WHEN** вызван `cityMilitaryStartNativeAttack()`
- **THEN** `cityData.military.nativeAttackDuration = 2`;
  `cityMilitaryIsNativeAttackActive()` возвращает `true`; каждый вызов
  `cityMilitaryDecreaseNativeAttackDuration()` уменьшает длительность на 1,
  но не ниже 0; после двух декрементов геттер возвращает `false`
  (`military.c:66–81`)

### Requirement: Дальняя битва — город, отправка и состояние

Модуль SHALL определить публичную часть дальней битвы (порт
`military.c:83–157`): выбор уязвимого города, геттеры города/силы/движения/
пройденных месяцев, отправку войска, проверку наличия битвы и инициализацию
(`cityMilitaryInitDistantBattle`).

#### Scenario: Выбор города и инициализация

- **WHEN** вызваны `cityMilitaryDetermineDistantBattleCity()` и затем
  `cityMilitaryInitDistantBattle(50)`
- **THEN** `cityData.distantBattle.city` установлен из
  `empireCityGetVulnerableRoman()`; `enemyMonthsTraveled = 1`,
  `romanMonthsTraveled = 1`, `monthsUntilBattle = 24`, `enemyStrength = 50`,
  `totalCount` увеличен на 1, `romanMonthsToTravelBack = 0` и
  `romanMonthsToTravelForth = 0` (`military.c:83–86,148–157`)

#### Scenario: Отправка войска

- **WHEN** вызван `cityMilitaryDispatchToDistantBattle(30)`
- **THEN** `romanMonthsToTravelForth = scenarioDistantBattleRomanTravelMonths()`
  и `romanStrength = 30` (`military.c:103–107`)

#### Scenario: «Римский» город по срокам врага

- **WHEN** вызван `cityMilitaryDistantBattleCityIsRoman()` при
  `cityForeignMonthsLeft <= 0` и при `cityForeignMonthsLeft > 0`
- **THEN** возвращено `true` и `false` соответственно — проверка идёт по
  полю `cityForeignMonthsLeft`, а не по полю `city` (C-quirk)
  (`military.c:93–96`)

#### Scenario: Наличие дальней битвы

- **WHEN** вызван `cityMilitaryHasDistantBattle()` при ненулевом любом из
  `monthsUntilBattle`, `romanMonthsToTravelBack`, `romanMonthsToTravelForth`,
  `cityForeignMonthsLeft`
- **THEN** возвращено `true`; при всех нулевых — `false` (`military.c:135–141`)

### Requirement: Дальняя битва — движение армий

Модуль SHALL определить static-хелпер `updateTimeTraveled()` — порт
`military.c:159–188`: расчёт `enemyMonthsTraveled` по
`scenarioDistantBattleEnemyTravelMonths()` и пересчёт
`romanMonthsToTravelForth`/`romanMonthsTraveled` под флагом отправки
(`romanMonthsToTravelForth >= 1`) с клампами `>= 1` и `<= romanTravelMonths`.

#### Scenario: Путь врага

- **WHEN** `updateTimeTraveled()` вызван при
  `monthsUntilBattle < enemyTravelMonths`
- **THEN** `enemyMonthsTraveled = enemyTravelMonths - monthsUntilBattle + 1`;
  иначе `enemyMonthsTraveled = 1` (`military.c:163–168`)

#### Scenario: Путь римлян при отправке

- **WHEN** `romanMonthsToTravelForth >= 1`
- **THEN** при `romanTravelMonths - romanMonthsTraveled >
  enemyTravelMonths - enemyMonthsTraveled` — вычитание 2, иначе 1; значение
  не опускается ниже 1; `romanMonthsTraveled` пересчитан как
  `romanTravelMonths - romanMonthsToTravelForth + 1` с клампом в диапазон
  `[1, romanTravelMonths]` (`military.c:169–187`)

### Requirement: Дальняя битва — битва и её исход

Модуль SHALL определить static-хелперы `playerHasWon()` (порт
`military.c:205–235`: сравнение `romanStrength` и `enemyStrength`, лестница
потерь 70/50/25/15/10/5/0 по проценту преимущества через
`Calc.calcPercentage`, вызов `formationLegionsKillInDistantBattle(pctLoss)`)
и `fightDistantBattle()` (порт `military.c:237–266`: 4 ветки — нет войск /
поздно / слабы / победа — с сообщениями, favor, `setCityForeign`/триумфальной
аркой и общим сбросом в конце).

#### Scenario: Поражение — нет войск

- **WHEN** `fightDistantBattle()` вызван при
  `romanMonthsToTravelForth <= 0`
- **THEN** сообщение `MESSAGE_DISTANT_BATTLE_LOST_NO_TROOPS`,
  `cityRatingsChangeFavor(-50)`, `setCityForeign()` (`military.c:239–242`)

#### Scenario: Поражение — поздно

- **WHEN** `romanMonthsToTravelForth > 2`
- **THEN** сообщение `MESSAGE_DISTANT_BATTLE_LOST_TOO_LATE`,
  `cityRatingsChangeFavor(-25)`, `setCityForeign()`,
  `romanMonthsToTravelBack = romanMonthsTraveled` (`military.c:243–247`)

#### Scenario: Победа и поражение по силе

- **WHEN** `romanMonthsToTravelForth` в диапазоне 1–2
- **THEN** при `romanStrength < enemyStrength` — `playerHasWon()` возвращает
  0 (потери 100%), сообщение `MESSAGE_DISTANT_BATTLE_LOST_TOO_WEAK`,
  `cityRatingsChangeFavor(-10)`, `setCityForeign()`, `romanMonthsTraveled = 0`
  (возврата нет); иначе — `playerHasWon()` возвращает 1 (потери по лестнице
  70/50/25/15/10/5/0), сообщение `MESSAGE_DISTANT_BATTLE_WON`,
  `cityRatingsChangeFavor(25)`, `cityBuildingsEarnTriumphalArch()`,
  `buildingMenuUpdate()`, `wonCount++`, `cityForeignMonthsLeft = 0`,
  `romanMonthsToTravelBack = romanMonthsTraveled` (`military.c:205–235,248–262`)

#### Scenario: Общий сброс после битвы

- **WHEN** `fightDistantBattle()` завершил любую ветку
- **THEN** `monthsUntilBattle = 0`, `enemyMonthsTraveled = 0` и
  `romanMonthsToTravelForth = 0` (`military.c:263–265`)

### Requirement: Дальняя битва — последствия и обработка

Модуль SHALL определить static-хелперы `setCityVulnerable()`/`setCityForeign()`
(порт `military.c:190–203`), `updateAftermath()` (порт `military.c:268–291` —
возврат войск и захват города) и `cityMilitaryProcessDistantBattle()` (порт
`military.c:293–305` — преддекремент `monthsUntilBattle`, битва или
последствия).

#### Scenario: Обработка месяца

- **WHEN** вызван `cityMilitaryProcessDistantBattle()` при
  `monthsUntilBattle > 0`
- **THEN** сначала преддекремент `--monthsUntilBattle`; при результате > 0 —
  `updateTimeTraveled()`, иначе — `fightDistantBattle()`; при
  `monthsUntilBattle <= 0` — `updateAftermath()` (`military.c:293–305`)

#### Scenario: Возврат войск

- **WHEN** `updateAftermath()` вызван при
  `romanMonthsToTravelBack > 0`
- **THEN** счётчик уменьшен, `romanMonthsTraveled` синхронизирован; при
  достижении 0 — сообщение `MESSAGE_TROOPS_RETURN_FAILED` (при ненулевом
  `cityForeignMonthsLeft`) или `MESSAGE_TROOPS_RETURN_VICTORIOUS` (иначе) с
  параметром `cityData.map.exitPoint.gridOffset`, `romanMonthsTraveled = 0`,
  `formationLegionsReturnFromDistantBattle()` (`military.c:270–283`)

#### Scenario: Захват города обратно

- **WHEN** `romanMonthsToTravelBack <= 0` и
  `cityForeignMonthsLeft > 0`
- **THEN** счётчик уменьшен; при достижении 0 — сообщение
  `MESSAGE_DISTANT_BATTLE_CITY_RETAKEN` и `setCityVulnerable()`
  (`military.c:284–290`)

### Requirement: Зависимости модуля

Модуль SHALL опираться на существующие зависимости (`cityData`,
`formationGet`/`MAX_FORMATIONS`, `cityMessagePost` + `MESSAGE_*`,
`cityRatingsChangeFavor`, `Calc.calcPercentage`,
`cityBuildingsEarnTriumphalArch`, `buildingMenuUpdate`,
`cityData.map.exitPoint.gridOffset`) и четыре отсутствующие зависимости
SHALL добавить заглушками в файлы-владельцы: `empire/City.kt`,
`scenario/DistantBattle.kt` (новый файл), `figure/FormationLegion.kt` и
`figure/Formation.kt` (поля структуры `Formation`).

#### Scenario: Состав существующих зависимостей

- **WHEN** прочитаны файлы-владельцы существующих зависимостей
- **THEN** `cityData`/`CityDataMilitary`/`CityDataDistantBattle` —
  `city/DataPrivate.kt:309,343,1707,1710,1777`; `formationGet`/
  `MAX_FORMATIONS` — `figure/Formation.kt:6,45`; `cityMessagePost` —
  `city/Message.kt:1255` и константы `MESSAGE_DISTANT_BATTLE_LOST_NO_TROOPS`
  (84), `..._LOST_TOO_LATE` (85), `..._LOST_TOO_WEAK` (86), `..._WON` (87),
  `MESSAGE_TROOPS_RETURN_FAILED` (88), `MESSAGE_TROOPS_RETURN_VICTORIOUS`
  (89), `MESSAGE_DISTANT_BATTLE_CITY_RETAKEN` (90) — `city/Message.kt:686–722`;
  `cityRatingsChangeFavor` — `city/Ratings.kt:69`; `Calc.calcPercentage` —
  `core/Calc.kt:16` (существующая заглушка, возвращает 0);
  `cityBuildingsEarnTriumphalArch` — `city/Buildings.kt:300`;
  `buildingMenuUpdate` — `building/Menu.kt:692`; `cityData.map.exitPoint` —
  `city/Map.kt:48`

#### Scenario: Заглушки `empire/City.kt`

- **WHEN** прочитан `empire/City.kt` после переноса
- **THEN** объявлены `empireCityGetVulnerableRoman(): Int` (возвращает 0),
  `empireCitySetVulnerable(cityId: Int)` и `empireCitySetForeign(cityId: Int)`
  (no-op) с сигнатурами C-заголовка `empire/city.h:48,52,54`; KDoc каждой
  содержит **заглушку**, C-файл (`empire/city.c:181–193,330–333,335–338`),
  что делает C, и последствия; существующие объявления файла (3 функции) не
  изменены

#### Scenario: Заглушки `scenario/DistantBattle.kt`

- **WHEN** прочитан `scenario/DistantBattle.kt` после переноса
- **THEN** файл создан и содержит `scenarioDistantBattleRomanTravelMonths():
  Int` и `scenarioDistantBattleEnemyTravelMonths(): Int` (обе возвращают 0 —
  значение нетронутого состояния `scenario.empire`) с сигнатурами
  `scenario/distant_battle.h:5,6`; KDoc содержит **заглушку**, C-файл
  (`scenario/distant_battle.c:17–25`) и последствия

#### Scenario: Заглушки `figure/FormationLegion.kt`

- **WHEN** прочитан `figure/FormationLegion.kt` после переноса
- **THEN** объявлены `formationLegionsKillInDistantBattle(killPercentage:
  Int)` и `formationLegionsReturnFromDistantBattle()` (обе no-op) с
  сигнатурами `figure/formation_legion.h:25,27`; KDoc каждой содержит
  **заглушку**, C-файл (`figure/formation_legion.c:235–243,259–267`) и
  последствия; существующие объявления файла (4 функции) не изменены

#### Scenario: Поля структуры `Formation`

- **WHEN** прочитан `figure/Formation.kt` после переноса
- **THEN** структура `Formation` содержит поля `numFigures` (C
  `int num_figures`, `formation.h:73`) и `empireService` (C
  `int empire_service`, `formation.h:102`) типа `var: Int = 0` с KDoc в стиле
  существующих полей; существующие поля не изменены

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления модуля: файла-заголовка
(каким C-модулям соответствует, последствия заглушек зависимостей) и каждой
функции (C-имя, `@param`/`@return`, нетривиальные детали — в частности
C-quirk'и: проверка «римского» города по `cityForeignMonthsLeft`, вызов
убиток внутри `playerHasWon`, лестница потерь, unconditional
`cityForeignMonthsLeft = 24`, преддекремент в `processDistantBattle`).

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Military.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами или результатом — `@param`/`@return`; расхождения с C (если
  допущены) записаны

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/military.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/military.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `military.done`
