# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/mission.c` (+ `city/mission.h`) — состояние миссии и
туториала игры: флаг записи начального сейва (`start_saved_game_written`),
флаги показанных туториальных сообщений о пожаре и болезни
(`tutorial_fire_message_shown`/`tutorial_disease_message_shown`) и счётчик
построенного сената (`tutorial_senate_built`). 48 строк C-кода + 14 строк
заголовка (7 публичных функций; собственных типов, констант и static-состояния
у модуля нет — всё состояние живёт в `city_data.mission`, 9 полей, из которых
модуль использует 4). Два «ленивых» геттера (`should_save_start`,
`tutorial_show_disease_message`) возвращают флаг и сразу выставляют его в 1
(одинразовое сообщение).

Kotlin-файл `city/Mission.kt` **отсутствует** — чистый перенос (правило задачи
1: создать новый файл). Единственная зависимость модуля —
`city/data_private.h` → `cityData`/`CityDataMission`
(`city/DataPrivate.kt:1455,1761,1777`): все 4 используемых поля
(`startSavedGameWritten`, `tutorialFireMessageShown`,
`tutorialDiseaseMessageShown`, `tutorialSenateBuilt`) уже существуют —
**заглушки зависимостей не нужны**. Маркера `original/src/city/mission.done`
нет. Kotlin-потребителей нет; C-потребители (не портированы) — 3 файла:
`window/mission_briefing.c`, `game/file.c`, `game/tutorial.c`.

## What Changes

- `src/main/kotlin/com/bsl90/exp/julius/city/Mission.kt` — **новый файл**:
  полный перенос `city/mission.c` + `city/mission.h` по скиллу
  `convert-c-to-kotlin`:
  - 7 публичных top-level `fun` в C-порядке `mission.c:5–48`
    (`cityMissionResetSaveStart`, `cityMissionShouldSaveStart`,
    `cityMissionTutorialSetFireMessageShown`,
    `cityMissionTutorialSetDiseaseMessageShown`,
    `cityMissionTutorialShowDiseaseMessage`, `cityMissionTutorialAddSenate`,
    `cityMissionTutorialHasSenate`);
  - C-логика переносится дословно с пометками в KDoc: ленивая установка флага
    в `cityMissionShouldSaveStart` и `cityMissionTutorialShowDiseaseMessage`
    (вернули 1 — выставили флаг; иначе 0), инкремент счётчика сената без
    клампов, предикат `> 0`;
  - новые предикаты возвращают `Int` 0/1 (правило «`Int` везде», прецедент
    D4.9 change 048 — Kotlin-потребителей нет, исключение `Boolean` не
    применяется);
  - KDoc на русском у каждой функции.
- Заглушки зависимостей — **не нужны**: `cityData`/`CityDataMission`
  (`city/DataPrivate.kt:1455,1761,1777`) существуют целиком (change 034),
  все 4 используемых поля на месте (`:1472,1475,1478,1481`).
- Маркер `original/src/city/mission.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-049-city-mission`: модуль состояния миссии и туториала — флаг
  записи начального сейва с ленивой установкой, геттеры/сеттеры туториальных
  сообщений о пожаре и болезни (ленивый показ сообщения о болезни) и счётчик
  построенного сената.

### Modified Capabilities

Нет — зависимость модуля (`cityData`/`CityDataMission` с полями
`startSavedGameWritten`, `tutorialFireMessageShown`,
`tutorialDiseaseMessageShown`, `tutorialSenateBuilt`) уже существует
(change 034) и не меняется; заглушек зависимостей нет.

## Impact

- **Новый код:** `city/Mission.kt` (новый файл, 7 функций).
- **Заглушки зависимостей:** нет — единственная зависимость
  `cityData.mission` (`city/DataPrivate.kt:1761`, тип `CityDataMission` —
  `:1455`) существует полностью.
- **Kotlin-потребители:** нет (поиск по `src/main/kotlin` — `cityMission*`
  не встречается).
- **Оригинальные исходники:** только маркер `original/src/city/mission.done`.
- **C-потребители (не портированы):** 3 файла —
  `window/mission_briefing.c:180` (`city_mission_reset_save_start`),
  `game/file.c:234,235` (`city_mission_tutorial_set_fire_message_shown(1)`,
  `city_mission_tutorial_set_disease_message_shown(1)`),
  `game/file.c:388` (`city_mission_should_save_start`),
  `game/tutorial.c:48,57,224,226,247,249` (все туториальные функции) — имена
  функций сохраняются, правок не требуют.