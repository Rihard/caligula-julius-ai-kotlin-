# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция. `backtrace.c` — 26 строк (< 500),
поэтому конвертация — одна таска 3.1 (правило задачи 3 из
`.agents/tasks/core_backtrace.md` о дроблении не сработало). Категории —
по правилу задачи 1 из `.agents/tasks/core_backtrace.md`.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/core/backtrace.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан;
  правило задачи 3 из `.agents/tasks/core_backtrace.md`). Верификация: команда
  выполнена, результат зафиксирован (файла нет — продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/core/Backtrace.kt`: отсутствует /
  заглушка (KDoc файла-заголовка «заглушка») / реализован (правила задач 2–3
  из `.agents/tasks/core_backtrace.md`). Верификация: чтение каталога `core`
  выполнено, состояние зафиксировано (ожидаемо: файл отсутствует — стратегия
  «создание нового», D2).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): includes `backtrace.c` — `backtrace.h`, `core/log.h`;
  единственный вызов — `log_info("", stack[i], 0)` (`backtrace.c:20`).
  `logInfo(msg: String, paramStr: String?, paramInt: Int)` —
  `core/Log.kt:24` (заглушка, no-op) — используется как есть. Недостающие
  (ожидаемо: нет) — если поиск по `src/main/kotlin` подтвердит отсутствие,
  заглушки добавляются отдельными тасками этого раздела (правило задачи 4 из
  `.agents/tasks/core_backtrace.md`). Верификация: зависимость найдена в
  файле-владельце (имя и строка зафиксированы); поиск по `src/main/kotlin`
  подтверждает список недостающих сущностей (ожидаемо пуст).

## 3. Конвертация

- [x] 3.1 Создать `src/main/kotlin/com/bsl90/exp/julius/core/Backtrace.kt`
  (D1, D2, D4): KDoc файла-заголовка (C-модули `core/backtrace.c` +
  `core/backtrace.h`; C-потребитель `platform/julius.c:82` — обработчик
  сигнала; последствие заглушки `logInfo`: кадры стека не пишутся никуда до
  переноса `core/log.c`) → `fun backtracePrint()`: KDoc (C-имя
  `backtrace_print`, строки `backtrace.c:12–22`; JVM-соответствие
  `Thread.currentThread().stackTrace` вместо `backtrace`/`backtrace_symbols`
  из `<execinfo.h>`; ветка `#else` C (`backtrace.c:5–11,24–26`) на JVM не
  нужна; расхождения — формат кадра и кадр текущего кадра — по D1) → тело:
  `Thread.currentThread().stackTrace.take(100)` и построчный
  `logInfo("", элемент.toString(), 0)` в порядке стека. Литерал 100 — как в
  C, без именованной константы (D1). Стиль KDoc — по образцу `core/Log.kt`.
  Верификация: файл содержит KDoc файла-заголовка и одну функцию
  `backtracePrint` с реальным телом (без пометки **заглушка**); файл
  компилируется (проверка — таска 4.1).

## 4. Финальные проверки и маркер

- [x] 4.1 Проверить компиляцию: `mvn compile` из корня проекта — зелёная
  сборка (правило задачи 6 из `.agents/tasks/core_backtrace.md`). Верификация:
  команда выполнена, BUILD SUCCESS.
- [x] 4.2 Создать пустой маркер `original/src/core/backtrace.done`
  (правило задачи 8; единственная правка в `original/`). Верификация:
  `git status original/` показывает единственное новое изменение —
  `backtrace.done`, размер 0 байт.
- [x] 4.3 Переименовать `.agents/tasks/core_backtrace.md` в
  `.agents/tasks/core_backtrace_done.md` (правило задачи 8). Верификация:
  файл `core_backtrace_done.md` существует, `core_backtrace.md` — нет.

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.