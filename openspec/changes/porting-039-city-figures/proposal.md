# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/figures.c` (+ `city/figures.h`) — модуль счётчиков фигур
города: сброс счётчиков с ежемесячным уменьшением длительности нарушения
порядка (`figures.c:5–16`), добавление фигур (животные, атакующие туземцы,
враги, имперские солдаты, бунтовщики, солдаты — `figures.c:18–50`), бунт
гладиаторов (`figures.c:52–55`), шесть геттеров счётчиков
(`figures.c:57–85`), суммарное число вторгшихся врагов и флаг нарушения
порядка (`figures.c:87–95`). 95 строк: 16 публичных функций, static-хелперов
и типов/констант в модуле нет.

Kotlin-файл `city/Figures.kt` **отсутствует** — модуль не переносился ни
целиком, ни заглушкой (проверено по `src/main/kotlin/com/bsl90/exp/julius/
city/`). Маркера `original/src/city/figures.done` нет. Единственная зависимость
модуля — глобал `cityData` с подструктурой `figure` (`CityDataFigure`, все 7
полей) — уже перенесена полностью (change 034, `city/DataPrivate.kt:175–196`).
Заглушки зависимостей не нужны: группа «зависимости» сводится к проверке
наличия.

## What Changes

- `src/main/kotlin/com/bsl90/exp/julius/city/Figures.kt` — **новый файл**:
  полный перенос `city/figures.c` + `city/figures.h` по скиллу
  `convert-c-to-kotlin`:
  - KDoc файла-заголовка (каким C-модулям соответствует);
  - 16 публичных top-level `fun` в C-порядке `figures.c`: сброс
    `cityFiguresReset` (обнуляет 6 счётчиков и **уменьшает** на 1
    `securityBreachDuration`, если она > 0 — поведение C сохраняется дословно),
    шесть добавлений (`cityFiguresAddAnimal`, `cityFiguresAddAttackingNative`
    — выставляет `securityBreachDuration = 10`, `cityFiguresAddEnemy`,
    `cityFiguresAddImperialSoldier`, `cityFiguresAddRioter(isAttacking)` —
    при атакующем выставляет `securityBreachDuration = 10`,
    `cityFiguresAddSoldier`), `cityFiguresSetGladiatorRevolt` (присваивает
    `attackingNatives = 10`, не инкремент), шесть геттеров счётчиков,
    `cityFiguresTotalInvadingEnemies` (имперские солдаты + враги) и
    `cityFiguresHasSecurityBreach` (0/1);
  - KDoc на русском у каждой функции (C-имя, `@param`/`@return`, нетривиальные
    детали — в частности, что `reset` не обнуляет, а уменьшает длительность
    нарушения порядка).
- Маркер `original/src/city/figures.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-039-city-figures`: модуль счётчиков фигур города — сброс счётчиков
  с ежемесячным уменьшением длительности нарушения порядка, добавление фигур
  (животные, атакующие туземцы, враги, имперские солдаты, бунтовщики,
  солдаты), бунт гладиаторов, геттеры счётчиков, суммарное число вторгшихся
  врагов и флаг нарушения порядка.

### Modified Capabilities

Нет. `city/Figures.kt` не существует — существующие 31 спека (модули
`building/*` и `spec-naming`) не покрывают этот модуль; спека `building-figure`
относится к фигурам (статуям) зданий, не к счётчикам `city_data.figure`.
Единственный потребитель зависимостей — `city/DataPrivate.kt` — только
читается (`CityDataFigure` не меняется). C-потребители 16 функций
(`figuretype/*`, `figure/*`, `sound/*`, `window/advisor/*`, `city/victory.c`,
`city/migration.c`) не портированы и Kotlin-кода не вызывают.

## Impact

- **Новые файлы:** `city/Figures.kt` (модуль), `original/src/city/figures.done`
  (маркер).
- **Изменяемые файлы:** нет — зависимостей не хватает, заглушки не пишутся.
- **Зависимости модуля** (проверено по коду): глобал `cityData` —
  `city/DataPrivate.kt:1777`; подструктура `figure` — `CityDataFigure` со
  всеми 7 полями (`animals`, `attackingNatives`, `enemies`,
  `imperialSoldiers`, `rioters`, `soldiers`, `securityBreachDuration`) —
  `city/DataPrivate.kt:175–196` (полный порт, change 034). Единственный
  `#include` модуля — `city/data_private.h`. Отсутствующих зависимостей нет.
- **Вызывающий код:** C-потребители — `figuretype/enemy.c` (добавление врагов
  и имперских солдат, бунт гладиаторов), `figuretype/soldier.c`,
  `figuretype/crime.c` (бунтовщики), `figuretype/animal.c`,
  `figuretype/native.c`, `figuretype/maintenance.c` (флаг нарушения порядка),
  `figure/formation_herd.c`, `figure/formation_legion.c`,
  `figure/formation_enemy.c`, `figure/phrase.c`, `figure/sound.c`,
  `figure/action.c` (сброс), `sound/music.c`, `sound/city.c`,
  `city/victory.c`, `city/migration.c`, `window/advisor/military.c`,
  `window/advisor/chief.c` — ни один не портирован; Kotlin-потребителей пока
  нет.
- **Тесты:** не пишутся; критерий приёмки — успешная компиляция
  (`mvn compile` или эквивалент).
- **Ограничение:** оригинальный C-код не модифицируется, кроме создания
  `.done`-маркера.