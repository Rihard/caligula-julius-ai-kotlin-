# Proposal: porting-056-city-victory

## Why

Модуль `city/victory.c` (+ `city/victory.h`) — условия победы/поражения города:
состояние победы (`VICTORY_STATE_LOST/NONE/WON`), проверка критериев сценария
(культура, процветание, мир, милость, население, лимит времени, выживание),
проверка вторжения и численности населения, показ сообщений/диалогов победы и
увольнения, режим «продолжить править» (continue governing).

Kotlin-состояние: `city/Victory.kt` **отсутствует** — новый файл (правило задачи
1 из `.agents/tasks/city_victory.md`; правила 2–3 про заглушку/частичный порт не
срабатываются). Kotlin-потребителей `city_victory_*` нет (grep по
`src/main/kotlin` пуст); C-потребители не перенесены.

Зависимости модуля (проверены по коду):

- `cityData` — `city/DataPrivate.kt:1777`; подструктуры: `mission`
  (`CityDataMission`, `:1455` — `hasWon`, `continueMonthsLeft`,
  `continueMonthsChosen`, `firedMessageShown`, `victoryMessageShown`),
  `ratings` (`CityDataRatings`, `:888` — `culture`, `prosperity`, `peace`,
  `favor`), `population` (`CityDataPopulation`, `:579` — `population`,
  `highestEver`), `figure` (`CityDataFigure`, `:175` — `soldiers`), `emperor`
  (`CityDataEmperor`, `:226` — `salaryRank`, `salaryAmount`);
- `cityFiguresTotalInvadingEnemies` — `city/Figures.kt:171`;
  `cityFinanceUpdateSalary` — `city/Finance.kt:301`; `cityMessagePost` —
  `city/Message.kt:1255`; `MESSAGE_FIRED` — `city/Message.kt:854`;
  `buildingConstructionClearType` — `building/Construction.kt:760`;
  `gameTimeYear` — `game/Time.kt:66`; `scenarioIsOpenPlay` —
  `scenario/Property.kt:257`; 5 пар `scenarioCriteria*Enabled()`/`scenarioCriteria*()`
  — `scenario/Criteria.kt:36–190`;
- **отсутствуют** (7 функций в 4 файлах-владельцах):
  - `scenarioCriteriaTimeLimitEnabled` (C `scenario/criteria.c:57`),
    `scenarioCriteriaSurvivalEnabled` (`:67`), `scenarioCriteriaMaxYear`
    (`:102`) — в `scenario/Criteria.kt` есть 11 других функций, этих трёх нет
    (KDoc файла прямо обещает их добавление) → 3 заглушки в существующий файл;
  - `soundMusicStop` (C `sound/music.c:121`) — `sound/Music.kt` нет
    (в `sound/` только `Effect.kt`) → новый файл-владелец, 1 заглушка;
  - `windowMissionEndShowWon` (C `window/mission_end.c:189`),
    `windowMissionEndShowFired` (`:207`) — `window/MissionEnd.kt` нет → новый
    файл-владелец, 2 заглушки;
  - `windowVictoryDialogShow` (C `window/victory_dialog.c:113`) —
    `window/VictoryDialog.kt` нет → новый файл-владелец, 1 заглушка.

## What Changes

- **Создать `city/Victory.kt`** (новый файл): KDoc файла-заголовка + `enum
  class VictoryState` (из `victory.h:4–8`) + `private object` для C-`static`
  состояния + 8 публичных top-level `fun` и 1 `private fun`-хелпер в C-порядке
  `victory.c:21–169`.
- **Добавить 3 заглушки в `scenario/Criteria.kt`**: `scenarioCriteriaTimeLimitEnabled`,
  `scenarioCriteriaSurvivalEnabled`, `scenarioCriteriaMaxYear` — KDoc **заглушка**
  (правило задачи 4).
- **Создать 3 файла-владельца заглушек**: `sound/Music.kt` (1 заглушка),
  `window/MissionEnd.kt` (2 заглушки), `window/VictoryDialog.kt` (1 заглушка).
- **Маркер `original/src/city/victory.done`** — пустой файл после зелёной
  компиляции.

## Capabilities

### New Capabilities

- `porting-056-city-victory`: перенос модуля `city/victory.c` + `city/victory.h`
  в `city/Victory.kt` (условия победы/поражения, continue governing) и 7
  заглушек зависимостей в 4 файлах-владельцах.

### Modified Capabilities

Нет — capability новый (прецедент — changes 031–055, по одному capability на
порт).

## Impact

- Affected specs: `porting-056-city-victory` (новый capability).
- Affected code:
  - `src/main/kotlin/com/bsl90/exp/julius/city/Victory.kt` — новый файл;
  - `src/main/kotlin/com/bsl90/exp/julius/scenario/Criteria.kt` — +3 заглушки;
  - `src/main/kotlin/com/bsl90/exp/julius/sound/Music.kt` — новый файл, 1 заглушка;
  - `src/main/kotlin/com/bsl90/exp/julius/window/MissionEnd.kt` — новый файл, 2 заглушки;
  - `src/main/kotlin/com/bsl90/exp/julius/window/VictoryDialog.kt` — новый файл, 1 заглушка;
  - `original/src/city/victory.done` — новый маркер.
- C-потребители (`city_victory_*`): `window/mission_end.c`, `window/city.c`,
  `window/set_salary.c`, `window/victory_dialog.c`, `game/tick.c`, `game/file.c`,
  `game/cheats.c`, `game/state.c`, `game/file_editor.c` — не перенесены;
  Kotlin-потребителей нет.