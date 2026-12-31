# porting-056-city-victory Specification

## Purpose

Модуль условий победы города Julius — состояние победы/поражения
(`VictoryState`), проверка критериев сценария (культура, процветание, мир,
милость, население, лимит времени, выживание), проверка вторжения и
депопуляции, показ сообщений и диалогов победы/увольнения, режим «продолжить
править» — перенос `city/victory.c` (+ `city/victory.h`) в новый файл
`city/Victory.kt` и 7 заглушек зависимостей в 4 файлах-владельцах.

## Requirements

### Requirement: Файл модуля `city/Victory.kt` — полный порт

Весь модуль `city/victory.c` + `city/victory.h` SHALL жить в одном Kotlin-файле
`city/Victory.kt` (новый файл): KDoc файла-заголовка → `enum class
VictoryState` → `private object` для C-`static` состояния → 8 публичных
top-level `fun` и 1 `private fun`-хелпер в C-порядке `victory.c:21–169`.
Состояние модуля — только через `cityData` (подструктуры `mission`, `ratings`,
`population`, `figure`, `emperor`) и файловый `private object`.

#### Scenario: Состав файла

- **WHEN** прочитан `city/Victory.kt` после переноса
- **THEN** файл содержит KDoc файла-заголовка (каким C-модулям соответствует,
  C-потребители), `enum class VictoryState`, `private object` состояния и 9
  функций в C-порядке (`cityVictoryReset`, `cityVictoryForceWin`,
  `cityVictoryState`, `determineVictoryState` (private), `cityVictoryCheck`,
  `cityVictoryUpdateMonthsToGovern`, `cityVictoryContinueGoverning`,
  `cityVictoryStopGoverning`, `cityVictoryHasWon`); других файлов модуля не
  создаётся

#### Scenario: Файл без заглушек

- **WHEN** прочитан `city/Victory.kt` после переноса
- **THEN** ни одна функция модуля не помечена **заглушкой** в KDoc; все 9
  функций имеют реальные тела (заглушки зависимостей живут в файлах-владельцах,
  не в этом файле)

### Requirement: Enum состояний победы и состояние модуля

`victory.h:4–8` SHALL быть перенесён как `enum class VictoryState(val value:
Int)` со значениями `LOST(-1)`, `NONE(0)`, `WON(1)` (+ `fromValue` по
соглашению проекта). C-`static struct { int state; int force_win; } data`
(`victory.c:16–19`) SHALL быть перенесён как `private object` с полями
`state` (тип `VictoryState`, начальное значение `NONE` — C-статическая память
нулевая, `NONE == 0`) и `forceWin` (`Int`, 0).

#### Scenario: Значения enum

- **WHEN** прочитан `enum class VictoryState` в `city/Victory.kt`
- **THEN** `LOST.value == -1`, `NONE.value == 0`, `WON.value == 1`
  (`victory.h:4–8`)

#### Scenario: Состояние после reset

- **WHEN** `forceWin` равен 1, `state` равен `WON` и вызван
  `cityVictoryReset()`
- **THEN** `state == VictoryState.NONE`, `forceWin == 0` (`victory.c:21–25`)

### Requirement: Сброс, принудительная победа и геттер состояния

Модуль SHALL определить 3 функции доступа к состоянию: `cityVictoryReset()`
(`state = NONE`, `forceWin = 0`, `victory.c:21–25`), `cityVictoryForceWin()`
(`forceWin = 1`, `:27–30`) и `cityVictoryState()` (возврат `state`, `:32–35`).

#### Scenario: Принудительная победа до проверки

- **WHEN** вызван `cityVictoryForceWin()`, затем `cityVictoryCheck()` при
  `scenarioIsOpenPlay() == 0`, критериях нет и `mission.hasWon == 0`
- **THEN** итоговое `state == WON` (перекрытие `forceWin` в `cityVictoryCheck`,
  `victory.c:116–118`)

### Requirement: Определение состояния победы `determineVictoryState`

Модуль SHALL определить `private fun determineVictoryState(): VictoryState`
(порт `victory.c:37–104`, дословная C-структура включая ветки-баги с пометками
в KDoc): 5 критериев сценария (культура, процветание, мир, милость, население)
с флагом `hasCriteria`; ветки time limit/survival по `gameTimeYear()` и
`maxYear`; проверки вторжения и депопуляции; финальный `!hasCriteria → NONE`.

#### Scenario: Критерий культуры не достигнут

- **WHEN** `scenarioCriteriaCultureEnabled() == 1`,
  `ratings.culture < scenarioCriteriaCulture()`, остальные критерии выключены
  и вызвана `determineVictoryState()`
- **THEN** возвращено `NONE` (`victory.c:42–47,100–102`)

#### Scenario: Лимит времени истёк

- **WHEN** все 5 критериев выключены, `scenarioCriteriaTimeLimitEnabled() == 1`,
  `gameTimeYear() >= scenarioCriteriaMaxYear()` и вызвана
  `determineVictoryState()`
- **THEN** возвращено `LOST` (`victory.c:73–88`)

#### Scenario: Выживание пережито

- **WHEN** все 5 критериев выключены, time limit выключен,
  `scenarioCriteriaSurvivalEnabled() == 1`, `gameTimeYear() >=
  scenarioCriteriaMaxYear()` и вызвана `determineVictoryState()`
- **THEN** возвращено `WON` (`victory.c:82–88`)

#### Scenario: Депопуляция при вторжении

- **WHEN** `cityFiguresTotalInvadingEnemies() == 5`, `soldiers == 1`,
  `population == 100`, `highestEver == 1000` и вызвана `determineVictoryState()`
  (критерий населения включён и достигнут)
- **THEN** возвращено `LOST` (`5 > 2 + 1` и `100 < 1000 / 4`, `victory.c:90–94`)

#### Scenario: Критериев нет — состояние NONE

- **WHEN** все 5 критериев выключены, time limit и survival выключены,
  вторжения нет и вызвана `determineVictoryState()`
- **THEN** возвращено `NONE` (ветки `!hasCriteria`, `victory.c:73–75,100–102`)

### Requirement: Ежедневная проверка победы `cityVictoryCheck`

Модуль SHALL определить `cityVictoryCheck()` (порт `victory.c:106–140`):
ранний возврат при `scenarioIsOpenPlay()`; перекрытия `mission.hasWon` и
`forceWin`; при `state != NONE` — `buildingConstructionClearType()` и показ
сообщения/диалога увольнения (`LOST`) или победы (`WON`) через флаги
`firedMessageShown`/`victoryMessageShown` (дословно C, включая сброс
`forceWin` только в ветке показанного сообщения).

#### Scenario: Открытая игра

- **WHEN** `scenarioIsOpenPlay() == 1` и вызван `cityVictoryCheck()`
- **THEN** немедленный возврат, `state` не меняется (`victory.c:108–110`)

#### Scenario: Победа с показом диалога впервые

- **WHEN** `state == WON`, `mission.victoryMessageShown == 0`,
  `victoryMessageShown == 0` и вызван `cityVictoryCheck()`
- **THEN** `buildingConstructionClearType()`, `soundMusicStop()`,
  `victoryMessageShown = 1`, вызван `windowVictoryDialogShow()`; `forceWin`
  не сброшен (`victory.c:129–138`)

#### Scenario: Увольнение с сообщением впервые

- **WHEN** `state == LOST`, `mission.firedMessageShown == 0`,
  `firedMessageShown == 0`, `forceWin == 1` и вызван `cityVictoryCheck()`
- **THEN** `firedMessageShown = 1`, вызван `cityMessagePost(1, MESSAGE_FIRED,
  0, 0)`, `forceWin = 0` (`victory.c:121–128`)

#### Scenario: Продолжение правления истекло

- **WHEN** `mission.hasWon == 1`, `continueMonthsLeft == 0`, критерии дают
  `NONE` и вызван `cityVictoryCheck()`
- **THEN** `state == WON` (перекрытие `hasWon`, `victory.c:113–115`)

### Requirement: Режим «продолжить править»

Модуль SHALL определить 4 функции режима правления:
`cityVictoryUpdateMonthsToGovern()` (декремент `continueMonthsLeft` при
`mission.hasWon`, `victory.c:142–147`), `cityVictoryContinueGoverning(months)`
(флаги + обнуление жалованья + `cityFinanceUpdateSalary()`, `:149–157`),
`cityVictoryStopGoverning()` (сброс флагов, `:159–164`) и `cityVictoryHasWon()`
(возврат `mission.hasWon`, `:166–169`).

#### Scenario: Продолжение правления на 12 месяцев

- **WHEN** `hasWon == 0`, `continueMonthsLeft == 0` и вызван
  `cityVictoryContinueGoverning(12)`
- **THEN** `hasWon == 1`, `continueMonthsLeft == 12`, `continueMonthsChosen ==
  12`, `salaryRank == 0`, `salaryAmount == 0`, вызван
  `cityFinanceUpdateSalary()` (`victory.c:149–157`)

#### Scenario: Остановка правления

- **WHEN** `hasWon == 1`, `continueMonthsLeft == 5`, `continueMonthsChosen == 12`
  и вызваны `cityVictoryStopGoverning()`, затем `cityVictoryHasWon()`
- **THEN** `hasWon == 0`, `continueMonthsLeft == 0`, `continueMonthsChosen ==
  0`; `cityVictoryHasWon()` вернул 0 (`victory.c:159–169`)

### Requirement: Зависимости модуля

Модуль SHALL опираться только на существующие зависимости: 5 подструктур
`cityData` (`mission`, `ratings`, `population`, `figure`, `emperor`) и
функции/константы модулей `city`, `building`, `game`, `scenario` (полный
список с владельцами — в сценарии).

#### Scenario: Состав зависимостей

- **WHEN** прочитаны владельцы зависимостей модуля
- **THEN** каждая зависимость найдена в своём файле-владельце: `cityData` —
  `city/DataPrivate.kt:1777` (`mission` `:1455`, `ratings` `:888`,
  `population` `:579`, `figure` `:175`, `emperor` `:226`);
  `cityFiguresTotalInvadingEnemies` — `city/Figures.kt:171`;
  `cityFinanceUpdateSalary` — `city/Finance.kt:301`; `cityMessagePost` —
  `city/Message.kt:1255`; `MESSAGE_FIRED` — `city/Message.kt:854`;
  `buildingConstructionClearType` — `building/Construction.kt:760`;
  `gameTimeYear` — `game/Time.kt:66`; `scenarioIsOpenPlay` —
  `scenario/Property.kt:257`; 5 пар `scenarioCriteria*Enabled()`/
  `scenarioCriteria*()` — `scenario/Criteria.kt:36–190`; единственные
  отсутствующие сущности — `scenarioCriteriaTimeLimitEnabled`,
  `scenarioCriteriaSurvivalEnabled`, `scenarioCriteriaMaxYear`,
  `soundMusicStop`, `windowMissionEndShowWon`, `windowMissionEndShowFired`,
  `windowVictoryDialogShow` (требуют заглушек)

### Requirement: Заглушки зависимостей в `scenario/Criteria.kt`

`scenario/Criteria.kt` SHALL содержать 3 новые функции-заглушки с KDoc
**заглушка** (правило задачи 4; существующие 11 функций файла не меняются):
`scenarioCriteriaTimeLimitEnabled()` — C `scenario/criteria.c:57–60`
(флаг `win_criteria.time_limit.enabled`; заглушка возвращает 0),
`scenarioCriteriaSurvivalEnabled()` — C `:67–70` (флаг
`win_criteria.survival_time.enabled`; заглушка возвращает 0),
`scenarioCriteriaMaxYear()` — C `:102–105` (глобал `max_game_year`; заглушка
возвращает 0).

#### Scenario: Заглушки критериев времени

- **WHEN** прочитан `scenario/Criteria.kt`
- **THEN** все 3 функции присутствуют с KDoc **заглушка** (C-имя, ссылка на
  строки `scenario/criteria.c`, последствие: ветка time limit/survival в
  `determineVictoryState` не срабатывает — `gameTimeYear() >= 0` всегда истина,
  но оба `*Enabled()` = 0, поэтому состояние не меняется); каждая возвращает 0

### Requirement: Заглушки зависимостей в файлах-владельцах `sound/` и `window/`

SHALL быть созданы 3 новых файла-владельца с 4 функциями-заглушками (KDoc
**заглушка**, правило задачи 4): `sound/Music.kt` — `soundMusicStop()` (C
`sound/music.c:121–126`); `window/MissionEnd.kt` — `windowMissionEndShowWon()`
(C `window/mission_end.c:189–206`) и `windowMissionEndShowFired()` (C `:207–210`);
`window/VictoryDialog.kt` — `windowVictoryDialogShow()` (C
`window/victory_dialog.c:113–123`). Все — no-op.

#### Scenario: Заглушка остановки музыки

- **WHEN** прочитан `sound/Music.kt`
- **THEN** `soundMusicStop` присутствует с KDoc **заглушка** (C-имя, ссылка на
  `sound/music.c:121`, последствие: музыка не останавливается при победе);
  no-op

#### Scenario: Заглушки окон mission end и victory dialog

- **WHEN** прочитаны `window/MissionEnd.kt` и `window/VictoryDialog.kt`
- **THEN** `windowMissionEndShowWon`, `windowMissionEndShowFired` и
  `windowVictoryDialogShow` присутствуют с KDoc **заглушка** (C-имя, ссылка на
  строки C-реализации, последствие: intermezzo/видео победы и окно победы не
  показываются); каждая — no-op

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления: файла-заголовка (каким
C-модулям соответствует, C-потребители), каждой функции (C-имя,
`@param`/`@return`, ссылка на строки `victory.c`), каждой заглушки (C-имя,
C-реализация, последствие).

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Victory.kt` или новые заглушки
  4 файлов-владельцев
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами/результатом — `@param`/`@return`; у заглушек — слово
  **заглушка** и последствие

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/victory.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/victory.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное новое изменение — файл `victory.done`
