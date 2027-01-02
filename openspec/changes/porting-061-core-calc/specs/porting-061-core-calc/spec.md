# Spec Delta

## Purpose

Модуль calc — чистые вычислительные функции игры Julius: процентные
поправки, расстояния (включая штраф за разницу расстояний до входа), общее
направление, направления стрелка и ракеты по восьми сторонам, зажим значения
в диапазон. Перенос `core/calc.c` (+ `core/calc.h`) в `core/Calc.kt` как
полная реализация вместо частично заглушенного файла.

## ADDED Requirements

### Requirement: Файл модуля `core/Calc.kt` — полный порт

Весь модуль `core/calc.c` + `core/calc.h` SHALL жить в одном Kotlin-файле
`core/Calc.kt`: KDoc файла-заголовка → объявления в порядке `.c`:
`calcAdjustWithPercentage`, `calcPercentage`, приватный `getDelta`,
`calcMaximumDistance`, `calcDistanceWithPenalty`, `calcGeneralDirection`,
`calcMissileShooterDirection`, `calcMissileDirection`, `calcBound`. Файл
существующий — перепишивается (был частично заглушен). Других файлов модуля
не создаётся.

#### Scenario: Состав файла

- **WHEN** прочитан `core/Calc.kt` после переноса
- **THEN** файл содержит KDoc файла-заголовка и все 9 объявлений C-модуля
  (8 публичных функций + static `get_delta` как приватную) в порядке `.c`;
  других объявлений нет; других файлов модуля не создаётся

#### Scenario: Файл без заглушек

- **WHEN** прочитан `core/Calc.kt` после переноса
- **THEN** ни одно объявление не помечено **заглушкой** в KDoc — у всех
  реальное тело (единственная зависимость модуля `DirectionType` уже
  перенесена, новых заглушек change не добавляет)

### Requirement: Процентные функции

`calcAdjustWithPercentage(value, percentage)` SHALL возвращать
`percentage * value / 100` с целочисленным делением (`calc.c:3–6`).
`calcPercentage(value, total)` SHALL возвращать `100 * value / total`, а при
`total == 0` — `0` (`calc.c:8–16`). Перенос не эмулирует переполнение C при
умножении на 100 (правило «`Int` везде», `type-mapping.md`).

#### Scenario: Поправка на процент

- **WHEN** вызван `calcAdjustWithPercentage(200, 25)`
- **THEN** возвращено `50` (`25 * 200 / 100`)

#### Scenario: Процент от нуля

- **WHEN** вызван `calcPercentage(50, 0)`
- **THEN** возвращено `0` (ветка `total == 0`, `calc.c:13–15`)
- **WHEN** вызван `calcPercentage(30, 120)`
- **THEN** возвращено `25` (`100 * 30 / 120`, целочисленное деление)

### Requirement: Расстояния

Приватный `getDelta(a, b)` SHALL возвращать модуль разности (`calc.c:18–25`).
`calcMaximumDistance(x1, y1, x2, y2)` SHALL возвращать `max(dx, dy)` через
`getDelta` (`calc.c:27–36`). `calcDistanceWithPenalty(x1, y1, x2, y2,
distToEntry1, distToEntry2)` SHALL возвращать штраф
`|distToEntry1 − distToEntry2|` (нулевой при `distToEntry1 == -1`) плюс
`calcMaximumDistance` (`calc.c:38–51`).

#### Scenario: Максимальное расстояние

- **WHEN** вызван `calcMaximumDistance(0, 0, 3, 5)`
- **THEN** возвращено `5` (`max(3, 5)`)

#### Scenario: Штраф за вход

- **WHEN** вызван `calcDistanceWithPenalty(0, 0, 3, 5, 10, 4)`
- **THEN** возвращено `11` (штраф `|10 − 4| = 6` + расстояние `5`)
- **WHEN** вызван `calcDistanceWithPenalty(0, 0, 3, 5, -1, 4)`
- **THEN** возвращено `5` (штраф `0` при `distToEntry1 == -1`)

### Requirement: Общее направление

`calcGeneralDirection(xFrom, yFrom, xTo, yTo)` SHALL возвращать член
`DirectionType` по девяти ветвям сравнений координат (`calc.c:53–79`):
восемь направлений света и `DIR_8_NONE` при совпадении координат (начало ==
конец).

#### Scenario: Ветви направления

- **WHEN** вызван `calcGeneralDirection(0, 0, 5, 5)`
- **THEN** возвращено `DIR_3_BOTTOM_RIGHT` (x растёт, y растёт)
- **WHEN** вызван `calcGeneralDirection(5, 5, 5, 5)`
- **THEN** возвращено `DIR_8_NONE` (координаты совпадают)

### Requirement: Направление стрелка

`calcMissileShooterDirection(xFrom, yFrom, xTo, yTo)` SHALL возвращать член
`DirectionType` (`calc.c:81–140`): при `xFrom == xTo` — `DIR_4_BOTTOM`
(`yFrom < yTo`) иначе `DIR_0_TOP`; иначе по знаку dx и проценту
(`calcPercentage` от dx/dy со знаком) с порогами `400`/`-400` выбирается из
трёх направлений (по оси, диагональ, перпендикуляр). Вырожденный случай
`xFrom == xTo && yFrom == yTo` SHALL возвращать `DIR_0_TOP` (ветка `else`
C-кода — поведение сохранено как есть).

#### Scenario: Равные координаты

- **WHEN** вызван `calcMissileShooterDirection(5, 5, 5, 5)`
- **THEN** возвращено `DIR_0_TOP` (C-ветка `else` при `xFrom == xTo`,
  `yFrom < yTo` ложно)

#### Scenario: Порог диагонали

- **WHEN** вызван `calcMissileShooterDirection(0, 0, 10, 1)`
- **THEN** процент `100 * 10 / 1 = 1000 ≥ 400` — возвращено `DIR_2_RIGHT`
  (направление по оси X, `calc.c:123–124`)

### Requirement: Направление ракеты

`calcMissileDirection(xFrom, yFrom, xTo, yTo)` SHALL возвращать `Int` —
номер направления `0..15` (`calc.c:142–217`): при `xFrom == xTo` — `8`
(`yFrom < yTo`) иначе `0`; иначе по проценту (те же dx/dy, что и у стрелка)
с порогами `200`/`500` (и `-200`/`-500`) выбирается из пяти значений на
четверть экрана. Возвращаемый тип — `Int`, не enum: C-функция возвращает
сырое число (`calc.h:68`: «number between 0 and 15»).

#### Scenario: Ракета по оси

- **WHEN** вызван `calcMissileDirection(0, 0, 0, 5)`
- **THEN** возвращено `8` (`xFrom == xTo`, `yFrom < yTo`)

#### Scenario: Пороги ракеты

- **WHEN** вызван `calcMissileDirection(0, 0, 10, 1)`
- **THEN** процент `1000 ≥ 500` — возвращено `4` (направление по оси X,
  `calc.c:192–193`)

### Requirement: Зажим диапазона

`calcBound(value, min, max)` SHALL возвращать `min` при `value < min`, `max`
при `value > max`, иначе `value` — границы включительно (`calc.c:219–228`).
C-типы `int32_t` перенесены как `Int` (правило «`Int` везде»).

#### Scenario: Зажим

- **WHEN** вызван `calcBound(150, 0, 100)`
- **THEN** возвращено `100`
- **WHEN** вызван `calcBound(-5, 0, 100)`
- **THEN** возвращено `0`
- **WHEN** вызван `calcBound(50, 0, 100)`
- **THEN** возвращено `50`

### Requirement: Зависимости модуля

Модуль SHALL зависеть только от уже перенесённых сущностей: includes
`calc.c` — `core/calc.h` (→ `core/direction.h`, тип `direction_type`
перенесён в `core/Direction.kt` как `DirectionType`) и `<stdint.h>` (типы).
Новых заглушек change не добавляет.

#### Scenario: Состав зависимостей

- **WHEN** сверены includes `calc.c`/`calc.h` с фактическими зависимостями
- **THEN** единственная внешняя Kotlin-сущность — `DirectionType`
  (`core/Direction.kt`, существует); поиск по `src/main/kotlin` не даёт
  недостающих сущностей для раздела «Зависимости»

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления: файла-заголовка (каким
C-модулям соответствует, C-потребители) и каждого члена (C-имя, ссылка на
строки `calc.c`/`calc.h`, расхождения — правило «`Int` везде», пороги
направлений, вырожденные ветки).

#### Scenario: KDoc членов модуля

- **WHEN** прочитан KDoc `core/Calc.kt`
- **THEN** первая строка KDoc каждого объявления — суть с C-именем в
  скобках; у файла-заголовка — ссылки на `core/calc.c` и `core/calc.h`;
  у `calcMissileShooterDirection`/`calcMissileDirection` — пороги и
  вырожденная ветка; у `calcPercentage` — ветка `total == 0`

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/core/calc.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках. Если маркер существует до
начала переноса — работа прерывается с сообщением (правило задачи 3 из
`.agents/tasks/core_calc.md`).

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/core/calc.done` существует, размер 0 байт

#### Scenario: Маркер отсутствует до начала

- **WHEN** выполнена предварительная проверка и `original/src/core/calc.done`
  уже существует
- **THEN** работа прервана, о модуле сообщено пользователю (модуль уже
  обработан)

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное новое изменение — файл `calc.done`