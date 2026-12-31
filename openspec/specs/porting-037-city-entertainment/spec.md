# porting-037-city-entertainment Specification

## Purpose

Модуль развлечений города Julius: счётчики представлений четырёх зрелищ
(театр, амфитеатр, колизей, ипподром), суточный расчёт представлений по
активным зданиям с взвешенными счётчиками «без представлений» и выбором
заведения, нуждающегося в зрелищах, флаг гонок на ипподроме и одноразовые
сообщения «работает колизей/ипподром» — порт модуля `city/entertainment.c`
(+ `city/entertainment.h`) на Kotlin.

## Requirements

### Requirement: Файл модуля `city/Entertainment.kt`

Весь модуль `city/entertainment.c` + `city/entertainment.h` SHALL жить в одном
Kotlin-файле `city/Entertainment.kt`: KDoc файла-заголовка → 10 функций в
C-порядке `entertainment.c`. C-функции — top-level `fun` с camelCase-именем и
префиксом модуля `cityEntertainment`. Типов, констант и static-хелперов в
модуле нет.

#### Scenario: Состав файла

- **WHEN** прочитан `city/Entertainment.kt`
- **THEN** файл содержит все 10 функций модуля в C-порядке `entertainment.c`
  (`theaterShows`, `amphitheaterShows`, `colosseumShows`,
  `hippodromeShows`, `setHippodromeHasRace`, `hippodromeHasRace`,
  `venueNeedingShows`, `calculateShows`, `showMessageColosseum`,
  `showMessageHippodrome`); других файлов модуля не создаётся

#### Scenario: Потребители заглушки сохранены

- **WHEN** проект компилируется после перезаписи
- **THEN** функции `cityEntertainmentCalculateShows`,
  `cityEntertainmentHippodromeHasRace`, `cityEntertainmentShowMessageColosseum`
  и `cityEntertainmentShowMessageHippodrome` объявлены с теми же именами и
  сигнатурами, что и в заглушке (их вызывают `city/Culture.kt` и
  `building/Figure.kt`)

### Requirement: Счётчики представлений

Модуль SHALL определить пять геттеров — порты `entertainment.c:6–39`:
`cityEntertainmentTheaterShows()`, `cityEntertainmentAmphitheaterShows()`,
`cityEntertainmentColosseumShows()`, `cityEntertainmentHippodromeShows()` и
`cityEntertainmentVenueNeedingShows()` — каждый возвращает соответствующее
поле `cityData.entertainment` без побочных эффектов.

#### Scenario: Геттеры счётчиков

- **WHEN** вызван любой из пяти геттеров
- **THEN** возвращено значение поля `cityData.entertainment` с тем же именем
  (`theaterShows`, `amphitheaterShows`, `colosseumShows`,
  `hippodromeShows`, `venueNeedingShows`); поле не изменяется

### Requirement: Флаг гонок на ипподроме

Модуль SHALL определить пару функций — порты `entertainment.c:26–34`:
`cityEntertainmentSetHippodromeHasRace(hasRace)` (устанавливает
`hippodromeHasRace`) и `cityEntertainmentHippodromeHasRace()` (возвращает
флаг).

#### Scenario: Установка флага

- **WHEN** вызван `cityEntertainmentSetHippodromeHasRace(hasRace)`
- **THEN** `cityData.entertainment.hippodromeHasRace` равен `hasRace`
  (`entertainment.c:26–29`)

#### Scenario: Чтение флага

- **WHEN** вызван `cityEntertainmentHippodromeHasRace()`
- **THEN** возвращено `cityData.entertainment.hippodromeHasRace` без побочных
  эффектов (`entertainment.c:31–34`)

### Requirement: Суточный расчёт представлений `cityEntertainmentCalculateShows`

Модуль SHALL определить `cityEntertainmentCalculateShows()` — порт
`city_entertainment_calculate_shows` (`entertainment.c:41–115`): обнуляет 9
счётчиков `cityData.entertainment`, обходит здания `1..MAX_BUILDINGS − 1` и
начисляет представления по `days1`/`days2` зданий в состоянии `IN_USE`; в
конце выбирает заведение, нуждающееся в зрелищах (`venueNeedingShows` = 1–4),
по максимальному взвешенному счётчику.

#### Scenario: Обнуление счётчиков

- **WHEN** вызван `cityEntertainmentCalculateShows()`
- **THEN** обнулены `theaterShows`, `theaterNoShowsWeighted`,
  `amphitheaterShows`, `amphitheaterNoShowsWeighted`, `colosseumShows`,
  `colosseumNoShowsWeighted`, `hippodromeShows`,
  `hippodromeNoShowsWeighted` и `venueNeedingShows` (`entertainment.c:43–51`)

#### Scenario: Театр

- **WHEN** обход достиг здания в состоянии `IN_USE` типа `THEATER`
- **THEN** при `days1 != 0` — `theaterShows++`; иначе
  `theaterNoShowsWeighted++` (вес 1 — `entertainment.c:59–65`)

#### Scenario: Амфитеатр

- **WHEN** обход достиг здания в состоянии `IN_USE` типа `AMPHITHEATER`
- **THEN** по каждому из `days1` и `days2`: при ненулевом значении —
  `amphitheaterShows++`; иначе `amphitheaterNoShowsWeighted += 2` (вес 2 —
  `entertainment.c:66–77`)

#### Scenario: Колизей

- **WHEN** обход достиг здания в состоянии `IN_USE` типа `COLOSSEUM`
- **THEN** по каждому из `days1` и `days2`: при ненулевом значении —
  `colosseumShows++`; иначе `colosseumNoShowsWeighted += 3` (вес 3 —
  `entertainment.c:78–89`)

#### Scenario: Ипподром

- **WHEN** обход достиг здания в состоянии `IN_USE` типа `HIPPODROME`
- **THEN** при `days1 != 0` — `hippodromeShows++`; иначе
  `hippodromeNoShowsWeighted += 100` (вес 100 — `entertainment.c:90–96`)

#### Scenario: Прочие здания

- **WHEN** обход достиг здания не в состоянии `IN_USE` либо типа, отличного от
  четырёх зрелищ
- **THEN** счётчики не изменяются (`entertainment.c:54–57,58–97`)

#### Scenario: Выбор заведения, нуждающегося в зрелищах

- **WHEN** обход завершён
- **THEN** `venueNeedingShows` равен коду заведения с максимальным
  взвешенным счётчиком: 1 — театр, 2 — амфитеатр, 3 — колизей, 4 — ипподром
  (последовательные сравнения с `worstShows`, `entertainment.c:99–114`);
  ветка ипподрома выставляет код 4, не обновляя `worstShows` (особенность C —
  сохранена дословно)

### Requirement: Одноразовые сообщения о зрелищах

Модуль SHALL определить `cityEntertainmentShowMessageColosseum()` и
`cityEntertainmentShowMessageHippodrome()` — порты `entertainment.c:117–135`:
каждая проверяет свой флаг (`colosseumMessageShown` /
`hippodromeMessageShown`): если флаг не выставлен — выставляет его и
возвращает 1, иначе возвращает 0.

#### Scenario: Первый вызов

- **WHEN** вызвана функция при ненулевом флаге сообщения
- **THEN** флаг выставлен в 1, возвращено 1 (`entertainment.c:119–121,129–131`)

#### Scenario: Повторный вызов

- **WHEN** вызвана функция при выставленном флаге сообщения
- **THEN** флаг не изменяется, возвращено 0 (`entertainment.c:122–124,132–134`)

### Requirement: Зависимости модуля

Модуль SHALL опираться только на уже перенесённые зависимости: глобал
`cityData` с подструктурой `entertainment` (12 полей) — `city/DataPrivate.kt`;
`buildingGet(id)`, `MAX_BUILDINGS`, `BuildingType`, `BuildingState` и
`EntertainmentData` (`days1`, `days2`) — `building/Building.kt`,
`building/Type.kt`, `building/BuildingState.kt`. Заглушки зависимостей не
создаются.

#### Scenario: Состав зависимостей

- **WHEN** прочитаны файлы-владельцы зависимостей
- **THEN** `city/DataPrivate.kt` содержит `CityDataEntertainment` со всеми
  12 полями модуля; `building/Building.kt` — `buildingGet`, `MAX_BUILDINGS` и
  `EntertainmentData` с полями `days1`/`days2`; `building/BuildingState.kt` —
  `BuildingState.IN_USE`; `building/Type.kt` — `BuildingType.THEATER`,
  `AMPHITHEATER`, `COLOSSEUM`, `HIPPODROME`

#### Scenario: Компиляция Entertainment.kt

- **WHEN** проект компилируется после переноса модуля
- **THEN** все зависимости разрешаются в `city/Entertainment.kt` без правок
  других файлов Kotlin

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления модуля: файла-заголовка
(каким C-модулям соответствует) и каждой функции (C-имя, `@param`/`@return`,
нетривиальные детали — в частности, что чтение `data.entertainment` у здания
использует nullable-ветку union с нулевым дефолтом, и что ветка ипподрома
выбора заведения не обновляет `worstShows`).

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Entertainment.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами — `@param`/`@return`; расхождения с C (если допущены) записаны

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/entertainment.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/entertainment.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `entertainment.done`
