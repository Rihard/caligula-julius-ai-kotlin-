# Proposal

## Why

Продолжается перенос игры Julius с C на Kotlin модуль за модулем (задача
`.agents/tasks/core_backtrace.md`). Модуль `core/backtrace` — единственная
неперенесённая часть диагностики падения: C-потребитель `platform/julius.c:82`
(обработчик сигнала в `handler`) вызывает `backtrace_print()`, который печатает
стек вызовов в игровой журнал. Kotlin-файла `core/Backtrace.kt` нет, маркер
`original/src/core/backtrace.done` тоже.

## What Changes

- Создать `src/main/kotlin/com/bsl90/exp/julius/core/Backtrace.kt` — полный
  порт `core/backtrace.c` + `core/backtrace.h` (одна top-level-функция
  `backtracePrint()`): снимок стека вызовов текущего потока (до 100 кадров)
  построчно логируется через `logInfo` — JVM-эквивалент C-пары
  `backtrace`/`backtrace_symbols` из `<execinfo.h>`.
- Единственная зависимость модуля — `logInfo` (`core/Log.kt`, уже существует
  как заглушка): новых заглушек зависимостей не требуется.
- По завершении — маркер `original/src/core/backtrace.done` и переименование
  задачи в `.agents/tasks/core_backtrace_done.md`.

## Capabilities

### New Capabilities

- `porting-059-core-backtrace`: модуль backtrace — печать стека вызовов в
  игровой журнал (`backtrace_print`), перенос `core/backtrace.c` (+
  `core/backtrace.h`) в `core/Backtrace.kt`; имя capability по соглашению
  `spec-naming` (следующий номер после `porting-058-city-warning`).

### Modified Capabilities

Нет — существующие требования не меняются: `core/Log.kt` используется как
есть (вызов `logInfo` из новой функции), C-исходники не правятся (кроме
файла-маркера).

## Impact

- **Новый файл**: `src/main/kotlin/com/bsl90/exp/julius/core/Backtrace.kt`
  (~30 строк: KDoc файла-заголовка + одна функция).
- **Новый маркер**: `original/src/core/backtrace.done` (пустой) — единственная
  допустимая правка в `original/`.
- **Задача**: `.agents/tasks/core_backtrace.md` →
  `.agents/tasks/core_backtrace_done.md`.
- **Зависимости**: `logInfo` (`core/Log.kt:24`, заглушка — consequence:
  кадры стека уходят в no-op-журнал до переноса `core/log.c`).
- **C-потребитель** (справочно, не портируется в этом change):
  `platform/julius.c:82` — `backtrace_print()` в обработчике сигнала.
- **Тесты**: не пишутся; вердикт — `mvn compile`.