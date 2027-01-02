# Spec Delta

## Purpose

Модуль backtrace — печать стека вызовов в игровой журнал: C-потребитель
`platform/julius.c:82` (обработчик сигнала `handler`) вызывает
`backtrace_print()`, который снимает до 100 кадров стека и печатает каждый
отдельной записью журнала. Перенос `core/backtrace.c` (+ `core/backtrace.h`)
в `core/Backtrace.kt` как JVM-эквивалент пары `backtrace`/`backtrace_symbols`
из `<execinfo.h>`.

## ADDED Requirements

### Requirement: Файл модуля `core/Backtrace.kt` — полный порт

Весь модуль `core/backtrace.c` + `core/backtrace.h` SHALL жить в одном
Kotlin-файле `core/Backtrace.kt`: KDoc файла-заголовка (каким C-модулям
соответствует, C-потребитель) → одна top-level-функция `backtracePrint()` в
порядке `.c`. Файл новый: `Backtrace.kt` в пакете `core` отсутствует,
`backtrace.done` отсутствует. Других файлов модуля не создаётся.

#### Scenario: Состав файла

- **WHEN** прочитан `core/Backtrace.kt` после переноса
- **THEN** файл содержит KDoc файла-заголовка и одну публичную функцию
  `backtracePrint()`; других объявлений нет (в C-модуле одно объявление —
  `backtrace.h:4`); других файлов модуля не создаётся

#### Scenario: Файл без заглушек

- **WHEN** прочитан `core/Backtrace.kt` после переноса
- **THEN** `backtracePrint` не помечена **заглушкой** в KDoc — у неё есть
  реальное тело (зависимость `logInfo` уже существует, новых заглушек
  change не добавляет)

### Requirement: Печать стека вызовов `backtracePrint`

Модуль SHALL определить `fun backtracePrint()` (порт `backtrace.c:12–22`):
снимок стека вызовов текущего потока — не более 100 кадров — и построчная
печать каждого кадра вызовом `logInfo("", кадр, 0)` в порядке стека.
Условная компиляция C (`#if` GCC + `<execinfo.h>` / `#else` no-op) —
платформенное ограничение glibc; на JVM стек доступен всегда, поэтому порт
безусловен.

#### Scenario: Печать кадров

- **WHEN** вызвана `backtracePrint()` из потока с глубиной стека N ≤ 100
- **THEN** выполнено N вызовов `logInfo("", кадр, 0)` — по одному на кадр, в
  порядке от текущего кадра к более глубоким (`backtrace.c:19–21`); пустая
  строка — `msg`, текст кадра — `paramStr`, 0 — `paramInt`

#### Scenario: Ограничение 100 кадров

- **WHEN** вызвана `backtracePrint()` из потока с глубиной стека > 100
- **THEN** напечатаны только первые 100 кадров (`backtrace.c:13–14,17`)

#### Scenario: Платформенная ветка C

- **WHEN** прочитан KDoc `backtracePrint`
- **THEN** зафиксировано соответствие: C `backtrace`/`backtrace_symbols`
  (`<execinfo.h>`) — JVM-эквивалент снимка стека; ветка `#else` (no-op на
  MinGW/OpenBSD/vita/Switch/Android/Haiku/Emscripten/Cygwin и macOS < 10.5,
  `backtrace.c:5–8,24–26`) на JVM не нужна — стек доступен всегда; формат
  кадра JVM (`class.method(file:line)`) отличается от формата
  `backtrace_symbols` (`module(func+off)[addr]`) — расхождение записано в KDoc

### Requirement: Зависимости модуля

Модуль SHALL опираться только на существующую зависимость: `logInfo`
(`core/Log.kt:24`, заглушка). Единственный include `backtrace.c` —
`core/log.h` (кроме собственного `backtrace.h`); новых заглушек change не
добавляет.

#### Scenario: Состав зависимостей

- **WHEN** прочитаны владельцы зависимостей модуля
- **THEN** `logInfo` найдена в `core/Log.kt:24` (заглушка, no-op); поиск по
  `src/main/kotlin` не даёт других внешних сущностей; includes `backtrace.c`
  — `backtrace.h`, `core/log.h` — сверены с фактическими зависимостями

#### Scenario: Последствие заглушки журнала

- **WHEN** `logInfo` — no-op (реальная реализация `core/log.c` ещё не
  перенесена) и вызвана `backtracePrint()`
- **THEN** кадры стека не пишутся никуда — последствие зафиксировано в KDoc
  файла-заголовка и KDoc функции (правило `stubs-and-markers.md`:
  последствие, а не остановка)

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления: файла-заголовка (каким
C-модулям соответствует, C-потребитель `platform/julius.c:82` — обработчик
сигнала) и функции `backtracePrint` (C-имя `backtrace_print`, ссылка на
строки `backtrace.c`, платформенное соответствие и расхождения).

#### Scenario: KDoc функций

- **WHEN** прочитаны KDoc `core/Backtrace.kt`
- **THEN** первая строка KDoc функции — суть с C-именем в скобках
  (`backtrace_print`); у файла-заголовка — ссылки на `core/backtrace.c` и
  `core/backtrace.h` и C-потребитель; у функции — ссылка на строки C и
  описание JVM-соответствия

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/core/backtrace.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках. Если маркер существует до
начала переноса — работа прерывается с сообщением (правило задачи 3 из
`.agents/tasks/core_backtrace.md`).

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/core/backtrace.done` существует, размер 0 байт

#### Scenario: Маркер отсутствует до начала

- **WHEN** выполнена предварительная проверка и `original/src/core/backtrace.done`
  уже существует
- **THEN** работа прервана, о модуле сообщено пользователю (модуль уже
  обработан)

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное новое изменение — файл `backtrace.done`