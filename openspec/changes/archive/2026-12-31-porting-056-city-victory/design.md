# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/victory.c` (169 строк) + `city/victory.h` (26 строк):**
- `victory.h:4–8` — enum `VICTORY_STATE_LOST = -1`, `VICTORY_STATE_NONE = 0`,
  `VICTORY_STATE_WON = 1`; `:10–24` — 8 объявлений публичных функций;
- `victory.c:1–14` — includes: `victory.h`, `building/construction.h`,
  `city/data_private.h`, `city/figures.h`, `city/finance.h`, `city/message.h`,
  `core/config.h`, `game/time.h`, `scenario/criteria.h`, `scenario/property.h`,
  `sound/music.h`, `window/mission_end.h`, `window/victory_dialog.h`;
- `victory.c:16–19` — `static struct { int state; int force_win; } data`;
- `victory.c:21–35` — `city_victory_reset` / `city_victory_force_win` /
  `city_victory_state`;
- `victory.c:37–104` — `static int determine_victory_state(void)`: 5 критериев
  сценария (culture/prosperity/peace/favor/population), ветки time limit и
  survival (C-баг: время работает только если другие критерии не заданы —
  пометка в C), проверка вторжения (`total_invading_enemies > 2 + soldiers` +
  депопуляция `< highest_ever / 4`; `> 0` + `population <= 0`);
- `victory.c:106–140` — `city_victory_check`: open play → ранний возврат;
  перекрытия `mission.has_won` и `force_win`; показ сообщения/диалога
  увольнения/победы (флаги `fired_message_shown`/`victory_message_shown`);
- `victory.c:142–169` — режим «продолжить править»: `update_months_to_govern`
  (декремент), `continue_governing` (флаги + обнуление жалованья +
  `city_finance_update_salary`), `stop_governing`, `has_won`.

**Kotlin-состояние — `city/Victory.kt`:** файл **отсутствует** (в
`city/` 27 файлов, `Victory.kt` нет). Kotlin-потребителей `cityVictory*` нет
(grep по `src/main/kotlin` пуст).

**Зависимости (проверены по коду):**
- `cityData` — `city/DataPrivate.kt:1777`; `mission` — `CityDataMission`
  (`:1455`; `hasWon` `:1457`, `continueMonthsLeft` `:1460`,
  `continueMonthsChosen` `:1463`, `firedMessageShown` `:1466`,
  `victoryMessageShown` `:1469`); `ratings` — `CityDataRatings` (`:888`;
  `culture` `:890`, `prosperity` `:893`, `peace` `:896`, `favor` `:899`);
  `population` — `CityDataPopulation` (`:579`; `population` `:581`,
  `highestEver` `:635`); `figure` — `CityDataFigure` (`:175`; `soldiers`
  `:192`); `emperor` — `CityDataEmperor` (`:226`; `salaryRank` `:249`,
  `salaryAmount` `:252`);
- `cityFiguresTotalInvadingEnemies` — `city/Figures.kt:171`;
  `cityFinanceUpdateSalary` — `city/Finance.kt:301`; `cityMessagePost` —
  `city/Message.kt:1255`; `MESSAGE_FIRED` — `city/Message.kt:854`;
  `buildingConstructionClearType` — `building/Construction.kt:760`;
  `gameTimeYear` — `game/Time.kt:66`; `scenarioIsOpenPlay` —
  `scenario/Property.kt:257`; 5 пар `scenarioCriteria*Enabled()`/
  `scenarioCriteria*()` — `scenario/Criteria.kt:36–190`;
- **отсутствуют** (7 функций):
  - `scenarioCriteriaTimeLimitEnabled` (C `scenario/criteria.c:57–60`),
    `scenarioCriteriaSurvivalEnabled` (`:67–70`), `scenarioCriteriaMaxYear`
    (`:102–105`) — `scenario/Criteria.kt` содержит 11 других функций-заглушек
    того же C-модуля; KDoc файла прямо говорит, что `time_limit`, `survival`,
    `max_year` «добавятся при переносе модуля целиком»;
  - `soundMusicStop` (C `sound/music.c:121–126`) — `sound/Music.kt` отсутствует
    (в `sound/` только `Effect.kt`);
  - `windowMissionEndShowWon` (C `window/mission_end.c:189–206`),
    `windowMissionEndShowFired` (`:207–210`) — `window/MissionEnd.kt`
    отсутствует (в `window/` только `MessageDialog.kt`, `PopupDialog.kt`);
  - `windowVictoryDialogShow` (C `window/victory_dialog.c:113–123`) —
    `window/VictoryDialog.kt` отсутствует.

**C-потребители** (`city_victory_*`): `window/mission_end.c`, `window/city.c`,
`window/set_salary.c`, `window/victory_dialog.c`, `game/tick.c`, `game/file.c`,
`game/cheats.c`, `game/state.c`, `game/file_editor.c` — не перенесены.

## Goals / Non-Goals

**Goals:**
- Создать `city/Victory.kt` (новый файл): enum + `private object` состояния +
  8 публичных функций и 1 private-хелпер в C-порядке;
- 3 заглушки в существующем `scenario/Criteria.kt`;
- 3 новых файла-владельца заглушек: `sound/Music.kt`, `window/MissionEnd.kt`,
  `window/VictoryDialog.kt` (правило задачи 4);
- Маркер `original/src/city/victory.done`.

**Non-Goals:**
- Тесты (критерий приёмки — успешная компиляция);
- Перенос C-потребителей (`game/tick.c`, `window/*` и другие) — имена функций
  сохраняются;
- Реализация `scenario/criteria.c`, `sound/music.c`, `window/mission_end.c`,
  `window/victory_dialog.c` целиком (только 7 заглушек);
- Правки `DataPrivate.kt` (все подструктуры портированы в change 034);
- Другие правки оригинальных исходников кроме маркера.

## Decisions

### D1: `Victory.kt` — новый файл

Файл отсутствует → правило задачи 1 из `.agents/tasks/city_victory.md`:
перенести `victory.c` + `victory.h` в `city/Victory.kt` по скиллу
`convert-c-to-kotlin`. Правила 2–3 (заглушка/частичный порт) не срабатываются.

### D2: Порядок объявлений — C-порядок `victory.c`

KDoc файла-заголовка → `enum class VictoryState` (типы из `.h` — по правилу
скилла «перенеси типы в тот же файл») → `private object VictoryData` → 8
публичных top-level `fun` в порядке `victory.c:21–169` (`cityVictoryReset`,
`cityVictoryForceWin`, `cityVictoryState`, `cityVictoryCheck`,
`cityVictoryUpdateMonthsToGovern`, `cityVictoryContinueGoverning`,
`cityVictoryStopGoverning`, `cityVictoryHasWon`); `private fun
determineVictoryState` — сразу после `cityVictoryState` (точка C-определения,
`victory.c:37`). Прецедент — changes 050–055.

### D3: Состояние модуля — `private object VictoryData`

C-`static struct { int state; int force_win; } data` (`victory.c:16–19`) —
два связанных static-поля → `private object VictoryData { var state =
VictoryState.NONE; var forceWin = 0 }` (правило скилла: несколько связанных
static-полей → `private object`; прецеденты — `building/Construction.kt:254`
`ConstructionData`, `city/Message.kt:945` `MessageData`). Начальное значение
`state = VictoryState.NONE` — C-статическая память нулевая, `NONE == 0`.
Персистентное состояние модуля в `cityData` не пишется (только читается и
пишется через подструктуры `mission`/`ratings`/`population`/`figure`/`emperor`).

### D4: `cityVictoryState()` возвращает `VictoryState`

C-функция возвращает `int`; в Kotlin — типизированный `VictoryState`
(прецедент — `ConstructionData.type: BuildingType`). Kotlin-потребителей нет,
C-потребители не перенесены — совместимость не нарушается. Альтернатива —
возврат `Int` через `.value`: отклонена (терять типизацию без нужды).

### D5: Дословная C-структура `determineVictoryState` и `cityVictoryCheck`

Обе функции переносятся дословно, включая C-баги с пометками в KDoc:
- `victory.c:73–81` — два последовательных блока `if (!has_criteria)`: второй
  проверяет time limit/survival (C-баг: время работает только если другие
  критерии не заданы);
- `victory.c:100–102` — финальный `if (!has_criteria) state = NONE` перекрывает
  результаты проверок времени и вторжения;
- `victory.c:131–137` — в ветке WON `force_win = 0` сбрасывается только при
  `victory_message_shown` (при первом показе диалога — нет).
Без свёрток/оптимизаций: C-структура сохраняется (прецедент — D6 change 055).

### D6: Заглушки зависимостей — 7 функций в 4 файлах-владельцах

Правило задачи 4 + `stubs-and-markers.md` § «Порядок, если зависимость нужна,
а её нет»: заглушка — в файл-владелец C-модуля зависимости, один файл на C-модуль:
- `scenario/Criteria.kt` (существующий, 11 заглушек того же C-модуля) — +3:
  `scenarioCriteriaTimeLimitEnabled(): Int = 0`, `scenarioCriteriaSurvivalEnabled():
  Int = 0`, `scenarioCriteriaMaxYear(): Int = 0`;
- `sound/Music.kt` (новый) — `soundMusicStop()` no-op;
- `window/MissionEnd.kt` (новый) — `windowMissionEndShowWon()` и
  `windowMissionEndShowFired()` no-op;
- `window/VictoryDialog.kt` (новый) — `windowVictoryDialogShow()` no-op.
Все возвращают/делают то, что C в нетронутом состоянии: 0 — «критерий
выключен»/«год 0»; no-op — окно/музыка не показываются/не останавливаются.
Последствия зафиксированы в KDoc каждой заглушки. Альтернатива — заглушки в
самом `Victory.kt`: отклонена (правило задачи 4 — заглушка в файл-владелец;
прецеденты — changes 052–055).

### D7: Маркер `original/src/city/victory.done`

Создаётся пустым после зелёной компиляции — единственная правка в `original/`
(правило задачи 8). Проверка «маркера нет» — таска 1.1.

## Risks / Trade-offs

- [Все 7 заглушек no-op/0] → `cityVictoryCheck` при `gameTimeYear() >= 0`
  (всегда истина, `game/Time.kt:66` тоже заглушка = 0) входит в ветку
  `max_year`, но оба `*Enabled() == 0` → состояние не меняется; победа/увольнение
  не показываются. Kotlin-потребителей `cityVictoryCheck` пока нет (grep пуст)
  — риск минимален, последствия зафиксированы в KDoc заглушек.
- [`determineVictoryState` содержит C-баги] → перенос дословно (D5), пометки
  в KDoc; «исправление» багов — отдельный change при переносе
  `scenario/criteria.c`.
- [3 новых файла-владельца в `sound/` и `window/`] → при переносе соответствующих
  C-модулей файлы переписываются по правилу задачи 2 (заглушка → полный порт);
  имена функций совпадают с C.

## Migration Plan

1. Таски 1.1–1.2 — проверки маркера и состояния файла (read-only).
2. Таска 2.1 — проверка зависимостей (13 существующих сущностей + поиск
   недостающих 7).
3. Таска 2.2 — 3 заглушки в `scenario/Criteria.kt` (D6; одна таска — один файл).
4. Таска 2.3 — `sound/Music.kt` (1 заглушка).
5. Таска 2.4 — `window/MissionEnd.kt` (2 заглушки).
6. Таска 2.5 — `window/VictoryDialog.kt` (1 заглушка).
7. Таска 3.1 — создание `city/Victory.kt` (169 строк < 500 — одна таска,
   правило задачи 3 из `.agents/tasks/city_victory.md` о дроблении не сработало;
   прецедент — changes 050, 052–055).
8. Таски 4.1–4.2 — компиляция и маркер.

Откат: удаление `city/Victory.kt`, `sound/Music.kt`, `window/MissionEnd.kt`,
`window/VictoryDialog.kt`, 3 заглушек из `scenario/Criteria.kt` (git) и маркера.