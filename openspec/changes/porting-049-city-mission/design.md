# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/mission.c` (48 строк) + `city/mission.h` (14 строк):**
- `mission.h:4–12` — 7 объявлений публичных функций (порядок заголовка
  совпадает с `.c`);
- `mission.c:1–3` — `#include`: `mission.h`, `city/data_private.h`;
- `mission.c:5–8` — `city_mission_reset_save_start`:
  `city_data.mission.start_saved_game_written = 0`;
- `mission.c:10–18` — `city_mission_should_save_start`: если флаг
  `start_saved_game_written` лжив 0 — выставить 1 и вернуть 1, иначе 0
  (ленивая установка — «начальный сейв записан один раз»);
- `mission.c:20–23` — `city_mission_tutorial_set_fire_message_shown(shown)`:
  запись параметра в `tutorial_fire_message_shown` дословно (без нормализации
  0/1);
- `mission.c:25–28` — `city_mission_tutorial_set_disease_message_shown(shown)`:
  аналогично для `tutorial_disease_message_shown`;
- `mission.c:30–38` — `city_mission_tutorial_show_disease_message`: ленивая
  установка — если `tutorial_disease_message_shown` лжив 0 — выставить 1 и
  вернуть 1, иначе 0 (одноразовый показ туториального сообщения);
- `mission.c:40–43` — `city_mission_tutorial_add_senate`:
  `tutorial_senate_built++` (без клампов);
- `mission.c:45–48` — `city_mission_tutorial_has_senate`:
  `return tutorial_senate_built > 0` (C `int` 0/1).

Собственных типов, констант и static-состояния у модуля нет — всё состояние
в `city_data.mission` (подструктура `city_data_t.mission`,
`city/data_private.h:371–381`, 9 полей; модуль использует 4).

**Зависимости — что уже есть (проверено поиском по `src/main/kotlin`):**
- `cityData` — `city/DataPrivate.kt:1777` (публичный top-level `val`);
  подструктура `cityData.mission` — `:1761`, тип `CityDataMission` — `:1455`
  (9 полей, полный перенос change 034); все 4 используемых модуля поля
  существуют: `startSavedGameWritten` — `:1472`,
  `tutorialFireMessageShown` — `:1475`, `tutorialDiseaseMessageShown` —
  `:1478`, `tutorialSenateBuilt` — `:1481`.

**Зависимости, которых нет:** нет — список `#include` `mission.c`
(`mission.h`, `city/data_private.h`) полностью покрыт существующим кодом.
Заглушки зависимостей не требуются (правило задачи 4 не срабатывает).

**Существующее состояние `city/Mission.kt`:** файл **отсутствует**
(в пакете `city/` есть 25 файлов, `Mission.kt` — нет). Маркер
`original/src/city/mission.done` отсутствует.

**Потребители:** Kotlin-потребителей нет (поиск `cityMission` по
`src/main/kotlin` — пусто). C-потребители (не портированы) — 3 файла:
`window/mission_briefing.c:180` (`city_mission_reset_save_start`),
`game/file.c:234,235` (`city_mission_tutorial_set_fire_message_shown(1)`,
`city_mission_tutorial_set_disease_message_shown(1)`), `game/file.c:388`
(`city_mission_should_save_start`), `game/tutorial.c:48,57,224,226,247,249`
(все туториальные функции) — имена функций сохраняются.

## Goals / Non-Goals

**Goals:**
- Точный перенос `city/mission.c` + `city/mission.h` в один новый файл
  `city/Mission.kt`: 7 публичных функций — в C-порядке;
- дословное сохранение C-логики (ленивая установка флага в двух функциях,
  запись параметра сеттером без нормализации, инкремент счётчика сената без
  клампов) с пометками в KDoc;
- `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реализация C-потребителей (`window/mission_briefing.c`, `game/file.c`,
  `game/tutorial.c`) — не портированы;
- Перенос остальных 5 полей `CityDataMission` (`hasWon`,
  `continueMonthsLeft`, `continueMonthsChosen`, `firedMessageShown`,
  `victoryMessageShown`) — они уже существуют в `DataPrivate.kt`, но модуль
  `city/mission.c` их не использует (потребители — будущие порты
  `game/file.c`/`game/tutorial.c`);
- Заглушки зависимостей — все зависимости существуют.

## Decisions

### D1: `Mission.kt` — новый файл

`city/Mission.kt` отсутствует (правило задачи 1: «перенести код файлов
`original/src/city/mission.c` и `mission.h` на Kotlin»). Файл создаётся по
скиллу `convert-c-to-kotlin`: KDoc файла-заголовка → функции в C-порядке.
Содержимое `.c` и `.h` — в одном файле (правило задачи 5 и
module-conventions: один C-модуль — один `.kt`-файл; `.h` не превращается в
отдельный файл). Альтернатива — `object CityMission`: отклонена — C-модуль
не владеет однородным состоянием (правило module-conventions: `object` —
антипатиптерн «неймспейс», его роль выполняет пакет).

### D2: Порядок объявлений — точный C-порядок `mission.c`

KDoc файла-заголовка → 7 публичных top-level `fun` в C-порядке
`mission.c:5–48`: `cityMissionResetSaveStart`, `cityMissionShouldSaveStart`,
`cityMissionTutorialSetFireMessageShown`,
`cityMissionTutorialSetDiseaseMessageShown`,
`cityMissionTutorialShowDiseaseMessage`, `cityMissionTutorialAddSenate`,
`cityMissionTutorialHasSenate`. Порядок `.h` совпадает с `.c` — расхождений
нет. Static-хелперов, констант и типов у модуля нет — файл начинается с KDoc
и сразу переходит к функциям.

### D3: Состояние модуля — только `cityData.mission`, без `private object`

C-модуль не объявляет ни static-полей, ни static-struct: все чтения/записи
идут через глобальный `city_data.mission` (подструктура —
`city/DataPrivate.kt:1761`). Порт обращается к тем же полям
`cityData.mission.*` напрямую; `private object` не создаётся (правило
module-conventions: `private object` — только для C-`static`-состояния
модуля).

### D4: C-логика — дословно с пометками в KDoc

1. **Ленивая установка флага сейва** (`mission.c:10–18`):
   `if (!start_saved_game_written)` → `if (startSavedGameWritten == 0)` —
   выставить 1 и вернуть 1, иначе 0; дословно, не через `also`/`apply`;
2. **Ленивый показ сообщения о болезни** (`mission.c:30–38`): аналогично —
   `tutorialDiseaseMessageShown == 0` → выставить 1 и вернуть 1, иначе 0;
3. **Сеттеры без нормализации** (`mission.c:20–28`): параметр `shown`
   записывается в поле дословно (C не нормализует до 0/1) — любой `Int`;
4. **Счётчик сената без клампов** (`mission.c:40–43`):
   `tutorialSenateBuilt++` — инкремент без верхней границы (C `int32_t`);
5. **Предикат `> 0`** (`mission.c:45–48`): `tutorialSenateBuilt > 0` как
   `Int` 0/1 (см. D5).

### D5: `Int` 0/1 для предикатов

`cityMissionShouldSaveStart`, `cityMissionTutorialShowDiseaseMessage`,
`cityMissionTutorialHasSenate` — C `int` 0/1, порт возвращает `Int` через
`if`/сравнение (правило «`Int` везде», type-mapping; прецедент D4.9 change
048). Исключение `Boolean` (как `cityMilitaryHasLegionaryLegions` в change
048) не применяется: Kotlin-потребителей у модуля нет, булевых контекстов,
которые потребовали бы правок чужих файлов, не существует.

### D6: Заглушки зависимостей не нужны

Единственная зависимость — `cityData`/`CityDataMission`
(`city/DataPrivate.kt:1455,1761,1777`, change 034) — существует целиком;
все 4 используемых поля на месте (`:1472,1475,1478,1481`). Правило задачи 4
(«если функций ещё нет — напиши заглушку») не срабатывает. Таска проверки
зависимостей — read-only, файлы не меняются.

### D7: Маркер `original/src/city/mission.done`

Создаётся пустой файл после зелёной компиляции (правило задачи 8) —
единственная правка в оригинальных исходниках (правило «что не нужно делать»
2). Предварительная проверка (правило 3): если маркер уже существует —
прервать работу и сообщить (проверяется в таске 1.1 до начала работ).

## Risks / Trade-offs

- [Ленивая установка флага (D4.1–D4.2)] → риск «выровнять» до простого
  геттера или вынести установку в вызывающий код; переносится дословно
  (`if` с присваиванием внутри), quirk — в KDoc.
- [Тип предикатов (D5)] → риск вернуть `Boolean` «для удобства» при
  отсутствии потребителей; правило «`Int` везде» — дословный транслит C.
- [Откат] → тривиален: удаление нового файла `city/Mission.kt` + удаление
  маркера `original/src/city/mission.done`.

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/mission.done`
   отсутствует; состояние `city/Mission.kt` зафиксировано (отсутствует —
   стратегия «создать новый», D1).
2. Проверка зависимостей (read-only): `cityData`/`CityDataMission` —
   `city/DataPrivate.kt:1455,1761,1777`, 4 поля — `:1472,1475,1478,1481`.
   Ожидаемо: всё присутствует, заглушки не нужны (D6); список `#include`
   `mission.c` (2 заголовка) сверен с фактическими зависимостями.
3. `city/Mission.kt`: полный перенос `mission.c` + `mission.h` (D1–D5).
4. `mvn compile` до зелёной сборки.
5. Маркер `original/src/city/mission.done` (D7).
6. После выполнения — архивация change (`openspec archive`).

Откат: удаление `city/Mission.kt` + удаление маркера
`original/src/city/mission.done`.

## Open Questions

Нет.