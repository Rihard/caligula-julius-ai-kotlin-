# porting-039-city-figures Specification

## Purpose

Модуль счётчиков фигур города Julius: сброс счётчиков с ежемесячным
уменьшением длительности нарушения порядка, добавление фигур (животные,
атакующие туземцы, враги, имперские солдаты, бунтовщики, солдаты), бунт
гладиаторов, геттеры счётчиков, суммарное число вторгшихся врагов и флаг
нарушения порядка — порт модуля `city/figures.c` (+ `city/figures.h`) на
Kotlin.

## Requirements

### Requirement: Файл модуля `city/Figures.kt`

Весь модуль `city/figures.c` + `city/figures.h` SHALL жить в одном
Kotlin-файле `city/Figures.kt`: KDoc файла-заголовка → 16 публичных функций
в C-порядке `figures.c`. C-функции — top-level `fun` с camelCase-именем и
префиксом модуля `cityFigures`. Типов, enum и констант в модуле нет
(единственное состояние — подструктура `figure` глобала `cityData` в
`city/DataPrivate.kt`); static-хелперов нет.

#### Scenario: Состав файла

- **WHEN** прочитан `city/Figures.kt`
- **THEN** файл содержит все 16 публичных функций модуля в C-порядке
  `figures.c` (`reset`, `addAnimal`, `addAttackingNative`, `addEnemy`,
  `addImperialSoldier`, `addRioter`, `addSoldier`, `setGladiatorRevolt`,
  `animals`, `attackingNatives`, `imperialSoldiers`, `enemies`, `rioters`,
  `soldiers`, `totalInvadingEnemies`, `hasSecurityBreach`); других файлов
  модуля не создаётся

### Requirement: Сброс `cityFiguresReset`

Модуль SHALL определить `cityFiguresReset()` — порт `city_figures_reset`
(`figures.c:5–16`): обнуляет шесть счётчиков (`enemies`, `rioters`,
`attackingNatives`, `animals`, `imperialSoldiers`, `soldiers`) и, если
`securityBreachDuration` > 0, уменьшает её на 1. Длительность нарушения
порядка НЕ обнуляется — поведение C переносится дословно.

#### Scenario: Сброс счётчиков

- **WHEN** вызван `cityFiguresReset()`
- **THEN** `cityData.figure.enemies`, `rioters`, `attackingNatives`,
  `animals`, `imperialSoldiers` и `soldiers` равны 0 (`figures.c:7–12`)

#### Scenario: Длительность нарушения порядка

- **WHEN** вызван `cityFiguresReset()` при `securityBreachDuration` > 0
- **THEN** `securityBreachDuration` уменьшена на 1, не обнулена
  (`figures.c:13–15`)

#### Scenario: Нулевая длительность нарушения порядка

- **WHEN** вызван `cityFiguresReset()` при `securityBreachDuration` <= 0
- **THEN** `securityBreachDuration` не изменяется (`figures.c:13`)

### Requirement: Добавление фигур

Модуль SHALL определить шесть функций добавления — порты `figures.c:18–50`:
`cityFiguresAddAnimal()`, `cityFiguresAddAttackingNative()`,
`cityFiguresAddEnemy()`, `cityFiguresAddImperialSoldier()`,
`cityFiguresAddRioter(isAttacking)` и `cityFiguresAddSoldier()` — каждая
увеличивает соответствующий счётчик `cityData.figure` на 1; атакующие
туземцы и атакующий бунтовщик дополнительно выставляют
`securityBreachDuration = 10`.

#### Scenario: Добавление простой фигуры

- **WHEN** вызвана `cityFiguresAddAnimal()`, `cityFiguresAddEnemy()`,
  `cityFiguresAddImperialSoldier()` или `cityFiguresAddSoldier()`
- **THEN** соответствующий счётчик `cityData.figure` увеличен на 1;
  `securityBreachDuration` не изменяется (`figures.c:18–21,29–32,34–37,47–50`)

#### Scenario: Атакующие туземцы

- **WHEN** вызван `cityFiguresAddAttackingNative()`
- **THEN** `securityBreachDuration` равен 10; `attackingNatives` увеличен на 1
  (`figures.c:23–27`)

#### Scenario: Бунтовщик без атаки

- **WHEN** вызван `cityFiguresAddRioter(isAttacking)` при `isAttacking` == 0
- **THEN** `rioters` увеличен на 1; `securityBreachDuration` не изменяется
  (`figures.c:39–42`)

#### Scenario: Атакующий бунтовщик

- **WHEN** вызван `cityFiguresAddRioter(isAttacking)` при ненулевом
  `isAttacking`
- **THEN** `rioters` увеличен на 1 и `securityBreachDuration` равен 10
  (`figures.c:40–44`)

### Requirement: Бунт гладиаторов `cityFiguresSetGladiatorRevolt`

Модуль SHALL определить `cityFiguresSetGladiatorRevolt()` — порт
`city_figures_set_gladiator_revolt` (`figures.c:52–55`): присваивает
`cityData.figure.attackingNatives` значение 10 (присваивание, не инкремент —
поведение C переносится дословно).

#### Scenario: Установка бунта

- **WHEN** вызван `cityFiguresSetGladiatorRevolt()` при любом значении
  `attackingNatives`
- **THEN** `attackingNatives` равен 10; остальные счётчики не изменяются
  (`figures.c:54`)

### Requirement: Геттеры счётчиков фигур

Модуль SHALL определить шесть геттеров — порты `figures.c:57–85`:
`cityFiguresAnimals()`, `cityFiguresAttackingNatives()`,
`cityFiguresImperialSoldiers()`, `cityFiguresEnemies()`,
`cityFiguresRioters()` и `cityFiguresSoldiers()` — каждый возвращает
соответствующее поле `cityData.figure` без побочных эффектов.

#### Scenario: Геттеры полей

- **WHEN** вызван любой из шести геттеров
- **THEN** возвращено значение поля `cityData.figure` с тем же именем
  (`animals`, `attackingNatives`, `imperialSoldiers`, `enemies`, `rioters`,
  `soldiers`); поле не изменяется

### Requirement: Производные значения `cityFiguresTotalInvadingEnemies` и `cityFiguresHasSecurityBreach`

Модуль SHALL определить `cityFiguresTotalInvadingEnemies()` — порт
`figures.c:87–90`: возвращает сумму `imperialSoldiers` и `enemies`; и
`cityFiguresHasSecurityBreach()` — порт `figures.c:92–95`: возвращает 1, если
`securityBreachDuration` > 0, иначе 0.

#### Scenario: Сумма вторгшихся врагов

- **WHEN** вызван `cityFiguresTotalInvadingEnemies()`
- **THEN** возвращено `cityData.figure.imperialSoldiers + cityData.figure.
  enemies`; поля не изменяются (`figures.c:89`)

#### Scenario: Флаг нарушения порядка

- **WHEN** вызван `cityFiguresHasSecurityBreach()` при `securityBreachDuration`
  > 0
- **THEN** возвращено 1 (`figures.c:94`)

#### Scenario: Нет нарушения порядка

- **WHEN** вызван `cityFiguresHasSecurityBreach()` при `securityBreachDuration`
  <= 0
- **THEN** возвращено 0 (`figures.c:94`)

### Requirement: Зависимости модуля

Модуль SHALL опираться на уже перенесённую зависимость: глобал `cityData` с
подструктурой `figure` — `city/DataPrivate.kt` (`CityDataFigure` со всеми 7
полями). Единственный `#include` модуля — `city/data_private.h`; отсутствующих
зависимостей нет, заглушки не пишутся.

#### Scenario: Состав зависимостей

- **WHEN** прочитан файл-владелец зависимостей
- **THEN** `city/DataPrivate.kt` содержит глобал `cityData` с полем `figure`
  типа `CityDataFigure`, включающим все поля модуля (`animals`,
  `attackingNatives`, `enemies`, `imperialSoldiers`, `rioters`, `soldiers`,
  `securityBreachDuration`); `CityDataFigure` не изменяется

#### Scenario: Компиляция Figures.kt

- **WHEN** проект компилируется после переноса модуля
- **THEN** зависимость разрешается в `city/Figures.kt`; существующие функции
  и классы `city/DataPrivate.kt` не изменены

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления модуля: файла-заголовка
(каким C-модулям соответствует) и каждой функции (C-имя, `@param`/`@return`,
нетривиальные детали — в частности, что `reset` не обнуляет, а уменьшает
`securityBreachDuration` и что `setGladiatorRevolt` присваивает 10, а не
инкрементирует).

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Figures.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами — `@param`/`@return`; расхождения с C (если допущены) записаны

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/figures.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/figures.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `figures.done`
