# porting-049-city-mission Specification

## Purpose

Модуль состояния миссии и туториала Julius: флаг записи начального сейва с
ленивой установкой, геттеры и сеттеры туториальных сообщений о пожаре и
болезни (ленивый одноразовый показ сообщения о болезни) и счётчик
построенного сената — порт модуля `city/mission.c` (+ `city/mission.h`) на
Kotlin.

## Requirements

### Requirement: Файл модуля `city/Mission.kt`

Весь модуль `city/mission.c` + `city/mission.h` SHALL жить в одном
Kotlin-файле `city/Mission.kt` (новый файл): KDoc файла-заголовка → 7
публичных top-level `fun` в C-порядке `mission.c:5–48`. Собственных типов,
констант и static-состояния у модуля нет — всё состояние идёт через
`cityData.mission`.

#### Scenario: Состав файла

- **WHEN** прочитан `city/Mission.kt`
- **THEN** файл содержит 7 публичных функций в C-порядке
  `mission.c:5–48` (`cityMissionResetSaveStart`,
  `cityMissionShouldSaveStart`, `cityMissionTutorialSetFireMessageShown`,
  `cityMissionTutorialSetDiseaseMessageShown`,
  `cityMissionTutorialShowDiseaseMessage`, `cityMissionTutorialAddSenate`,
  `cityMissionTutorialHasSenate`); других файлов модуля не создаётся;
  содержимое `.c` и `.h` — в одном файле

#### Scenario: Файл новый, без заглушек

- **WHEN** прочитан `city/Mission.kt` после переноса
- **THEN** ни одна функция модуля не помечена **заглушкой** в KDoc; все 7
  функций имеют реальные тела

### Requirement: Флаг записи начального сейва

Модуль SHALL определить `cityMissionResetSaveStart()` (порт `mission.c:5–8`
— сброс флага) и `cityMissionShouldSaveStart()` (порт `mission.c:10–18` —
ленивая установка: флаг 0 → выставить 1 и вернуть 1, иначе 0).

#### Scenario: Сброс флага

- **WHEN** вызван `cityMissionResetSaveStart()` при
  `cityData.mission.startSavedGameWritten != 0`
- **THEN** `cityData.mission.startSavedGameWritten = 0` (`mission.c:5–8`)

#### Scenario: Ленивая установка флага сейва

- **WHEN** вызван `cityMissionShouldSaveStart()` при
  `startSavedGameWritten == 0`, затем повторно
- **THEN** первый вызов вернул 1 и выставил флаг в 1; второй вызов вернул 0
  (`mission.c:10–18`)

### Requirement: Туториальные сообщения о пожаре и болезни

Модуль SHALL определить `cityMissionTutorialSetFireMessageShown(shown)` (порт
`mission.c:20–23`), `cityMissionTutorialSetDiseaseMessageShown(shown)` (порт
`mission.c:25–28`) и `cityMissionTutorialShowDiseaseMessage()` (порт
`mission.c:30–38` — ленивая установка: флаг 0 → выставить 1 и вернуть 1,
иначе 0).

#### Scenario: Сеттеры сообщений

- **WHEN** вызваны `cityMissionTutorialSetFireMessageShown(1)` и
  `cityMissionTutorialSetDiseaseMessageShown(0)`
- **THEN** `cityData.mission.tutorialFireMessageShown = 1` и
  `tutorialDiseaseMessageShown = 0` — параметр записан в поле дословно, без
  нормализации (`mission.c:20–28`)

#### Scenario: Ленивый показ сообщения о болезни

- **WHEN** вызван `cityMissionTutorialShowDiseaseMessage()` при
  `tutorialDiseaseMessageShown == 0`, затем повторно
- **THEN** первый вызов вернул 1 и выставил флаг в 1; второй вызов вернул 0
  (`mission.c:30–38`)

### Requirement: Счётчик построенного сената

Модуль SHALL определить `cityMissionTutorialAddSenate()` (порт `mission.c:40–43`
— инкремент счётчика) и `cityMissionTutorialHasSenate()` (порт `mission.c:45–48`
— `tutorialSenateBuilt > 0` как `Int` 0/1).

#### Scenario: Инкремент и проверка

- **WHEN** вызван `cityMissionTutorialAddSenate()` один раз при
  `cityData.mission.tutorialSenateBuilt == 0`, затем вызван
  `cityMissionTutorialHasSenate()`
- **THEN** счётчик равен 1; геттер вернул 1; после сброса счётчика в 0 геттер
  вернёт 0 (`mission.c:40–48`)

### Requirement: Зависимости модуля

Модуль SHALL опираться на существующую зависимость `cityData`/`CityDataMission`
(`city/DataPrivate.kt:1455,1761,1777`) с полями `startSavedGameWritten`,
`tutorialFireMessageShown`, `tutorialDiseaseMessageShown`,
`tutorialSenateBuilt` (`city/DataPrivate.kt:1472,1475,1478,1481`).
Заглушки зависимостей не требуются — новых файлов-заглушек нет.

#### Scenario: Состав зависимостей

- **WHEN** прочитан файл-владелец зависимостей модуля
- **THEN** `cityData` — `city/DataPrivate.kt:1777`; подструктура
  `cityData.mission` — `:1761`, тип `CityDataMission` — `:1455` (9 полей);
  все 4 используемых модулем поля существуют: `startSavedGameWritten`
  (`:1472`), `tutorialFireMessageShown` (`:1475`),
  `tutorialDiseaseMessageShown` (`:1478`), `tutorialSenateBuilt` (`:1481`);
  список `#include` `mission.c` (`mission.h`, `city/data_private.h`) сверен с
  фактическими зависимостями

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления модуля: файла-заголовка
(каким C-модулям соответствует) и каждой функции (C-имя, `@param`/`@return`,
нетривиальные детали — в частности ленивая установка флага в
`cityMissionShouldSaveStart`/`cityMissionTutorialShowDiseaseMessage` и
отсутствие клампов у счётчика сената).

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Mission.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами или результатом — `@param`/`@return`; расхождения с C (если
  допущены) записаны

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/mission.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/mission.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `mission.done`
