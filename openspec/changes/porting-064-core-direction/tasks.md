# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция. `direction.h` — 28 строк (< 500),
header-only модуль (один enum, ни одной функции), поэтому конвертация — одна
таска 3.1 (правило задачи 3 из `.agents/tasks/core_direction.md` о дроблении
не сработало). Категории — по правилу задачи 1 из
`.agents/tasks/core_direction.md`.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/core/direction.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан;
  правило задачи 3 из `.agents/tasks/core_direction.md`). Верификация: команда
  выполнена, результат зафиксирован (файла нет — продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/core/Direction.kt`: отсутствует /
  заглушка (KDoc «ЗАГЛУШКА»/«**заглушка**»/«файл-заглушка») / реализован
  (правила задач 2–3 из `.agents/tasks/core_direction.md`). Верификация:
  чтение файла выполнено, состояние зафиксировано (ожидаемо: файл существует
  и реализован — KDoc «порт enum `direction_type` из `core/direction.h`»,
  пометки **заглушка** нет — стратегия «верификация существующего», D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): includes `core/direction.h` — ожидаемо **нет** (единственное
  содержимое: include-guard + anonymous-enum `direction_type`,
  `direction.h:12–26`); enum самодостаточен — члены числовые, ссылок на
  внешние типы нет (D4). Заглушки не нужны — таска создания заглушек не
  требуется. Верификация: includes сверены с фактическим содержимым
  `direction.h` (ожидаемо: includes нет); поиск по `src/main/kotlin`
  подтверждает, что `DirectionType` объявлен только в `core/Direction.kt`
  (единственное объявление).

## 3. Конвертация

- [x] 3.1 Верифицировать/завершить
  `src/main/kotlin/com/bsl90/exp/julius/core/Direction.kt` (D1–D3, D5):
  построчная сверка всех 13 членов `enum class DirectionType(val value: Int)`
  с `direction.h:13–25` — имена, значения (0–11, включая дубль 8 у
  `DIR_8_NONE`/`DIR_FIGURE_AT_DESTINATION`), порядок как в C; KDoc класса —
  имя C-перечисления `direction_type`; KDoc каждого члена — C-имя + значение;
  при отсутствии KDoc файла-заголовка — добавить (C-модуль
  `core/direction.h`, header-only, `direction.c` нет; C-потребители — 13
  файлов, справочно; стиль — по образцу KDoc файла-заголовка `core/Dir.kt`).
  Единственный файл таски — `Direction.kt`. Верификация: все 13 членов
  сверены с `direction.h` (имя/значение/порядок); KDoc класса и всех членов
  на месте; KDoc файла-заголовка присутствует; пометки **заглушка** нет.

## 4. Финальные проверки и маркер

- [x] 4.1 Проверить компиляцию: `mvn compile` из корня проекта — зелёная
  сборка (правило задачи 6 из `.agents/tasks/core_direction.md`; заодно
  подтверждает, что потребители `DirectionType` — `core/Calc.kt`,
  `building/Figure.kt`, `city/View.kt` и др. — не сломаны). Верификация:
  команда выполнена, BUILD SUCCESS.
- [x] 4.2 Создать пустой маркер `original/src/core/direction.done`
  (правило задачи 8; единственная правка в `original/`). Верификация:
  `git status original/` показывает единственное новое изменение —
  `direction.done`, размер 0 байт.
- [x] 4.3 Переименовать `.agents/tasks/core_direction.md` в
  `.agents/tasks/core_direction_done.md` (правило задачи 8). Верификация:
  файл `core_direction_done.md` существует, `core_direction.md` — нет.

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.