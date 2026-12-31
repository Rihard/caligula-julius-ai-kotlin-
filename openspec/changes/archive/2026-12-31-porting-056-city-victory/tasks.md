# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция. `victory.c` — 169 строк (< 500),
поэтому конвертация — одна таска 3.1 (прецедент — changes 050, 052–055;
правило задачи 3 из `.agents/tasks/city_victory.md` о дроблении не сработало).

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/victory.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Victory.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация:
  чтение KDoc файла выполнено, состояние зафиксировано (ожидаемо: файл
  отсутствует — стратегия «новый файл», D1, правило задачи 1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): `cityData` — `city/DataPrivate.kt:1777`; `cityData.mission` —
  тип `CityDataMission` — `:1455` (поля модуля: `hasWon` `:1457`,
  `continueMonthsLeft` `:1460`, `continueMonthsChosen` `:1463`,
  `firedMessageShown` `:1466`, `victoryMessageShown` `:1469` — все 5);
  `cityData.ratings` — `CityDataRatings` `:888` (`culture` `:890`,
  `prosperity` `:893`, `peace` `:896`, `favor` `:899`); `cityData.population`
  — `CityDataPopulation` `:579` (`population` `:581`, `highestEver` `:635`);
  `cityData.figure.soldiers` — `CityDataFigure` `:175,192`;
  `cityData.emperor.salaryRank`/`salaryAmount` — `CityDataEmperor` `:226,249,252`;
  `cityFiguresTotalInvadingEnemies` — `city/Figures.kt:171`;
  `cityFinanceUpdateSalary` — `city/Finance.kt:301`; `cityMessagePost` —
  `city/Message.kt:1255`; `MESSAGE_FIRED` — `city/Message.kt:854`;
  `buildingConstructionClearType` — `building/Construction.kt:760`;
  `gameTimeYear` — `game/Time.kt:66`; `scenarioIsOpenPlay` —
  `scenario/Property.kt:257`; 5 пар `scenarioCriteria*Enabled()`/
  `scenarioCriteria*()` — `scenario/Criteria.kt:36–190`. Единственные includes
  `victory.c` — `victory.h`, `building/construction.h`, `city/data_private.h`,
  `city/figures.h`, `city/finance.h`, `city/message.h`, `core/config.h`,
  `game/time.h`, `scenario/criteria.h`, `scenario/property.h`, `sound/music.h`,
  `window/mission_end.h`, `window/victory_dialog.h` — сверены с фактическими
  зависимостями. Недостающие (ожидаемо 7): `scenarioCriteriaTimeLimitEnabled`
  (C `scenario/criteria.c:57`), `scenarioCriteriaSurvivalEnabled` (`:67`),
  `scenarioCriteriaMaxYear` (`:102`), `soundMusicStop` (C `sound/music.c:121`),
  `windowMissionEndShowWon` (C `window/mission_end.c:189`),
  `windowMissionEndShowFired` (`:207`), `windowVictoryDialogShow` (C
  `window/victory_dialog.c:113`) — если поиск по `src/main/kotlin` подтвердит
  отсутствие, заглушки добавляются тасками 2.2–2.5 (правило задачи 4).
  Верификация: каждая зависимость найдена в своём файле-владельце (имя и
  строка зафиксированы); поиск по `src/main/kotlin` подтверждает список
  недостающих сущностей.
- [x] 2.2 Добавить 3 заглушки в `src/main/kotlin/com/bsl90/exp/julius/scenario/Criteria.kt`
  (D6; существующие 11 заглушек файла не меняются):
  `scenarioCriteriaTimeLimitEnabled(): Int` — KDoc **заглушка** (C-имя
  `scenario_criteria_time_limit_enabled`, C `scenario/criteria.c:57–60` — флаг
  `win_criteria.time_limit.enabled`; последствие: ветка time limit в
  `determineVictoryState` не срабатывает); тело — возврат 0.
  `scenarioCriteriaSurvivalEnabled(): Int` — KDoc **заглушка** (C-имя
  `scenario_criteria_survival_enabled`, C `:67–70` — флаг
  `win_criteria.survival_time.enabled`; последствие: ветка survival не
  срабатывает); тело — возврат 0. `scenarioCriteriaMaxYear(): Int` — KDoc
  **заглушка** (C-имя `scenario_criteria_max_year`, C `:102–105` — глобал
  `max_game_year`; последствие: `gameTimeYear() >= 0` всегда истина, но оба
  `*Enabled() == 0` — состояние не меняется); тело — возврат 0. Стиль KDoc —
  по образцу существующих заглушек файла. Верификация: все 3 функции
  присутствуют с KDoc **заглушка** (C-имя, ссылка на строки C-реализации,
  последствие); файл компилируется (проверка — таска 4.1).
- [x] 2.3 Создать `src/main/kotlin/com/bsl90/exp/julius/sound/Music.kt` —
  файл-владелец заглушки C-модуля `sound/music.c` (D6): KDoc файла-заголовка
  (файл-заглушка модуля) + `soundMusicStop()` — KDoc **заглушка** (C-имя
  `sound_music_stop`, C `sound/music.c:121–126` — остановка музыки через
  `sound_device_stop_music` и сброс `current_track`/`next_check`; последствие:
  музыка не останавливается при победе); тело — no-op. Верификация: функция
  присутствует с KDoc **заглушка**; файл компилируется (проверка — таска 4.1).
- [x] 2.4 Создать `src/main/kotlin/com/bsl90/exp/julius/window/MissionEnd.kt` —
  файл-владелец заглушек C-модуля `window/mission_end.c` (D6): KDoc
  файла-заголовка (файл-заглушка модуля) + 2 функции:
  `windowMissionEndShowWon()` — KDoc **заглушка** (C-имя
  `window_mission_end_show_won`, C `window/mission_end.c:189–206` — intermezzo
  победы + видео (`win_game.smk`/`victory_balcony.smk`/`victory_senate.smk`);
  последствие: экран победы не показывается); no-op.
  `windowMissionEndShowFired()` — KDoc **заглушка** (C-имя
  `window_mission_end_show_fired`, C `:207–210` — intermezzo увольнения;
  последствие: экран увольнения не показывается); no-op. Верификация: обе
  функции присутствуют с KDoc **заглушка**; файл компилируется (проверка —
  таска 4.1).
- [x] 2.5 Создать `src/main/kotlin/com/bsl90/exp/julius/window/VictoryDialog.kt` —
  файл-владелец заглушки C-модуля `window/victory_dialog.c` (D6): KDoc
  файла-заголовка (файл-заглушка модуля) + `windowVictoryDialogShow()` —
  KDoc **заглушка** (C-имя `window_victory_dialog_show`, C
  `window/victory_dialog.c:113–123` — показ окна `WINDOW_VICTORY_DIALOG`;
  последствие: диалог победы не показывается); тело — no-op. Верификация:
  функция присутствует с KDoc **заглушка**; файл компилируется (проверка —
  таска 4.1).

## 3. Конвертация

- [x] 3.1 Создать `src/main/kotlin/com/bsl90/exp/julius/city/Victory.kt` по
  скиллу `convert-c-to-kotlin`: полный перенос `city/victory.c` +
  `city/victory.h` в один файл в C-порядке (D1, D2) — KDoc файла-заголовка
  (каким C-модулям соответствует, C-потребители); `enum class VictoryState(val
  value: Int)` со значениями `LOST(-1)`, `NONE(0)`, `WON(1)` + `fromValue`
  (`victory.h:4–8`); `private object VictoryData { var state =
  VictoryState.NONE; var forceWin = 0 }` (C-`static struct`, `victory.c:16–19`,
  D3); 8 публичных top-level `fun` в порядке `victory.c:21–169`:
  `cityVictoryReset` (`:21–25` — сброс `state`/`forceWin`);
  `cityVictoryForceWin` (`:27–30`); `cityVictoryState` (`:32–35` — возврат
  `VictoryData.state`, D4); `private fun determineVictoryState(): VictoryState`
  (`:37–104` — дословная C-структура с C-багами и пометками в KDoc, D5: 5
  критериев, ветки time limit/survival, вторжение/депопуляция, финальный
  `!hasCriteria`); `cityVictoryCheck` (`:106–140` — open play, перекрытия
  `hasWon`/`forceWin`, показ сообщения/диалога, дословно C включая сброс
  `forceWin` только в ветке показанного сообщения, D5);
  `cityVictoryUpdateMonthsToGovern` (`:142–147`); `cityVictoryContinueGoverning(months)`
  (`:149–157` — флаги + обнуление жалованья + `cityFinanceUpdateSalary()`);
  `cityVictoryStopGoverning` (`:159–164`); `cityVictoryHasWon` (`:166–169`);
  состояние — только через `cityData` и `VictoryData` (D3); KDoc на русском у
  каждой функции (C-имя, `@param`/`@return`, ссылка на строки `victory.c`).
  Верификация: файл содержит enum, `private object` и все 9 функций в
  C-порядке; ни одной пометки **заглушка** в KDoc; структура соответствует
  спеке `porting-056-city-victory`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `city/Victory.kt`, `scenario/Criteria.kt`,
  `sound/Music.kt`, `window/MissionEnd.kt`, `window/VictoryDialog.kt`); при
  ошибках — исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/victory.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.