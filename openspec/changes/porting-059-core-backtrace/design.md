# Design

## Context

См. proposal.md — Why. Состояние на момент планирования:

- `original/src/core/backtrace.c` — 26 строк, `backtrace.h` — 6 строк: одно
  объявление `backtrace_print(void)`. Тело условно-компилировано: при GCC
  (кроме MinGW/OpenBSD/vita/Switch/Android/Haiku/Emscripten/Cygwin и
  macOS < 10.5) — `<execinfo.h>`: `backtrace(array, 100)` +
  `backtrace_symbols`, каждый кадр через `log_info("", stack[i], 0)`;
  иначе — пустая функция (`backtrace.c:5–11,24–26`).
- Единственный C-потребитель — `platform/julius.c:82`: `backtrace_print()`
  в обработчике сигнала `handler` (печать стека перед `exit(1)`).
- Единственный include — `core/log.h` → `log_info`. В Kotlin
  `logInfo(msg: String, paramStr: String?, paramInt: Int)` уже есть —
  `core/Log.kt:24`, **заглушка** (no-op; `core/log.c` не перенесён).
- `src/main/kotlin/com/bsl90/exp/julius/core/Backtrace.kt` отсутствует;
  `original/src/core/backtrace.done` отсутствует.
- Соглашения — скилл `convert-c-to-kotlin` (один C-модуль — один `.kt`,
  top-level `fun` с префиксом модуля, KDoc на русском, `mvn compile` —
  вердикт) и прецеденты `porting-031…058`.

## Goals / Non-Goals

**Goals:**

- Семантическая транслитерация `backtrace_print` → `backtracePrint`:
  снимок стека ≤ 100 кадров, построчная печать через `logInfo`.
- Один новый файл `core/Backtrace.kt`; ноль новых заглушек.
- Маркер `backtrace.done` + переименование файла задачи.

**Non-Goals:**

- Не портировать `platform/julius.c` (обработчик сигнала) — только
  функция модуля.
- Не реализовывать `core/log.c` (журнал остаётся no-op-заглушкой).
- Не писать тесты — вердикт `mvn compile`.
- Не править C-исходники (кроме маркера `.done`).

## Decisions

### D1. JVM-эквивалент `<execinfo.h>` — `Thread.currentThread().stackTrace`, а не no-op

C-пара `backtrace`/`backtrace_symbols` снимает адреса и символоizes их в
человекочитаемые строки кадров. На JVM аналог —
`Thread.currentThread().stackTrace` (массив `StackTraceElement`);
`StackTraceElement.toString()` даёт формат `class.method(file:line)` —
прямой аналог строки `backtrace_symbols` (`module(func+off)[addr]`).

- **Альтернатива A: no-op заглушка** (как ветка `#else` C). Отклонена:
  `#else` в C — обход платформ без `execinfo.h`, а не отсутствие
  возможности; на JVM стек доступен всегда, и no-op потерял бы единственное
  поведение модуля. Правило «заглушка вместо остановки»
  (`stubs-and-markers.md`) покрывает отсутствующие *зависимости-модули*,
  а здесь зависимостей-модулей нет.
- **Альтернатива B: `Throwable().stackTrace`**. Отклонена: эквивалентна по
  данным, но `Thread.currentThread().stackTrace` — прямой снимок без
  создания исключения (дешевле и честнее по смыслу: C-вызов тоже не
  «бросает» ничего).
- Ограничение `take(100)` — C-литерал `100` сохранён как литерал (в C нет
  именованной константы; `const val` не вводится — правило «не изобретай»).
- Расхождения, фиксируемые в KDoc: формат кадра JVM vs `backtrace_symbols`;
  C `backtrace()` включает собственный кадр `backtrace_print`, JVM-снимок
  включает кадр вызова `backtracePrint` — поведение эквивалентно (кадр
  текущей функции в обоих случаях первый).

### D2. Имя файла — `Backtrace.kt`, функция — `backtracePrint()`

`backtrace.c` → `Backtrace.kt` по правилу CamelCase; коллизий с типами
Kotlin/JDK нет (суффикс-исключения `StringTools`/`FileObj` не нужны).
`backtrace_print` → `backtracePrint` — camelCase с сохранением префикса
модуля.

### D3. Ноль новых заглушек

Единственная зависимость — `logInfo` (`core/Log.kt:24`), уже существует как
заглушка. Используется как есть; последствие (кадры уходят в no-op-журнал
до переноса `core/log.c`) фиксируется в KDoc. Раздел задач «Зависимости»
сводится к проверке-чтению.

### D4. Структура файла

KDoc файла-заголовка (C-модули, C-потребитель `platform/julius.c:82`,
последствие заглушки журнала) → `backtracePrint()`. Констант, типов,
`private object` нет — модуль stateless.

## Risks / Trade-offs

- [Формат кадра отличается от C] (`class.method(file:line)` vs
  `module(func+off)[addr]`) → приемлемо: оба формата человекочитаемы,
  назначение модуля — диагностика; расхождение записано в KDoc (правило
  «расхождение — в KDoc»).
- [`logInfo` — no-op] кадры стека не попадают никуда до переноса
  `core/log.c` → зафиксировано в KDoc как последствие; не блокирует маркер
  (заглушка указывает на *другой* модуль — правило `stubs-and-markers.md`).
- [Вызов из обработчика сигнала] в C `backtrace_print` вызывается из
  signal handler; на JVM асинхронность обработчика — забота будущего порта
  `platform/julius.c`, не модуля → вне scope, отмечено в KDoc файла.
- [Модуль крошечный] риск over-engineering (object, константы, тесты) →
  одна top-level-функция, литерал 100, тестов нет.

## Migration Plan

Порядок тасок (последовательно, каждая сразу помечается `- [x]`):
проверки (маркер, состояние `Backtrace.kt`, зависимости) → создание
`core/Backtrace.kt` → `mvn compile` → маркер `backtrace.done` →
переименование задачи в `core_backtrace_done.md`. Откат: удалить
`Backtrace.kt` и `backtrace.done`, вернуть имя файла задачи — других
правок нет.