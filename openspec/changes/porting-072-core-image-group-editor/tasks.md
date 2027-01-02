# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция. `image_group_editor.h` — 17 строк
(< 500), header-only модуль (один enum, ни одной функции), поэтому
конвертация — одна таска 3.1 (правило задачи 3 из
`.agents/tasks/core_image_group_editor.md` о дроблении не сработало).
Категории — по правилу задачи 1 из `.agents/tasks/core_image_group_editor.md`.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/core/image_group_editor.done` —
  если файл существует, прервать работу и сообщить пользователю (модуль уже
  обработан; правило задачи 3 из `.agents/tasks/core_image_group_editor.md`).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/core/ImageGroupEditor.kt`: отсутствует
  / заглушка (KDoc «ЗАГЛУШКА»/«**заглушка**»/«файл-заглушка») / реализован
  (правила задач 2–3 из `.agents/tasks/core_image_group_editor.md`).
  Верификация: чтение файла выполнено, состояние зафиксировано (ожидаемо:
  файл отсутствует — стратегия «новый файл», D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): includes `core/image_group_editor.h` — ожидаемо **нет**
  (единственное содержимое: include-guard + anonymous enum без typedef,
  `image_group_editor.h:4–15`); enum самодостаточен — члены числовые, ссылок
  на внешние типы нет (D4). Заглушки не нужны — таска создания заглушек не
  требуется. Верификация: includes сверены с фактическим содержимым
  `image_group_editor.h` (ожидаемо: includes нет); поиск по `src/main/kotlin`
  подтверждает, что ни одна константа `GROUP_EDITOR_*` ещё не объявлена
  (единственное будущее объявление — `core/ImageGroupEditor.kt`).

## 3. Конвертация

- [x] 3.1 Создать
  `src/main/kotlin/com/bsl90/exp/julius/core/ImageGroupEditor.kt` (D1–D3,
  D5): KDoc файла-заголовка (C-модуль `core/image_group_editor.h`,
  header-only, `image_group_editor.c` нет; идентификаторы групп изображений
  редактора; C-потребители — 10 файлов, справочно; стиль — по образцу KDoc
  файла-заголовка `core/Dir.kt`) → 10 top-level `const val` в порядке C
  (`image_group_editor.h:5–14`): `GROUP_EDITOR_SCENARIO_IMAGE` = 22,
  `GROUP_EDITOR_BUILDING_CROPS` = 23, `GROUP_EDITOR_EMPIRE_MAP` = 47,
  `GROUP_EDITOR_SIDE_PANEL` = 80, `GROUP_EDITOR_RESOURCE_ICONS` = 129,
  `GROUP_EDITOR_EMPIRE_PANELS` = 172, `GROUP_EDITOR_EMPIRE_RESOURCES` = 173,
  `GROUP_EDITOR_BUILDING_NATIVE` = 183, `GROUP_EDITOR_EMPIRE_FOREIGN_CITY` =
  223, `GROUP_EDITOR_TRADE_AMOUNT` = 243 — имена UPPER_SNAKE_CASE как в C,
  значения Int; KDoc каждой константы: суть с C-именем и значением, ссылка на
  строки `image_group_editor.h`; у констант с дублем в `image_group.h` —
  пометка о совпадении значения (7 точных дублей: 47, 129, 172, 173, 183,
  223, 243; 22/23 — совпадение по значению с `GROUP_BUILDING_MARKET`/
  `GROUP_BUILDING_WELL`; 80 — пропуск в `image_group.h`). Форма — `const val`,
  не `enum class` (D2). Единственный файл таски — `ImageGroupEditor.kt`.
  Верификация: все 10 членов сверены с `image_group_editor.h:5–14`
  (имя/значение/порядок); KDoc файла-заголовка и всех 10 констант на месте;
  пометки **заглушка** нет.

## 4. Финальные проверки и маркер

- [x] 4.1 Проверить компиляцию: `mvn compile` из корня проекта — зелёная
  сборка (правило задачи 6 из `.agents/tasks/core_image_group_editor.md`;
  заодно подтверждает, что константы не конфликтуют с объявлениями пакета
  `core`). Верификация: команда выполнена, BUILD SUCCESS.
- [x] 4.2 Создать пустой маркер `original/src/core/image_group_editor.done`
  (правило задачи 8; единственная правка в `original/`). Верификация:
  `git status original/` показывает единственное новое изменение —
  `image_group_editor.done`, размер 0 байт.
- [x] 4.3 Переименовать `.agents/tasks/core_image_group_editor.md` в
  `.agents/tasks/core_image_group_editor_done.md` (правило задачи 8).
  Верификация: файл `core_image_group_editor_done.md` существует,
  `core_image_group_editor.md` — нет.

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.