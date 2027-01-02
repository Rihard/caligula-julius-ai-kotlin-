# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция. `image_group.h` — 245 строк
(< 500), header-only модуль (один enum, ни одной функции), поэтому
конвертация — одна таска 3.1 (правило задачи 3 из
`.agents/tasks/core_image_group.md` о дроблении не сработало); таска 3.2 —
переезд 79 дублей констант из `Image.kt` (D3 design). Категории — по правилу
задачи 1 из `.agents/tasks/core_image_group.md`.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/core/image_group.done` —
  если файл существует, прервать работу и сообщить пользователю (модуль уже
  обработан; правило задачи 8 и замечание 3 из
  `.agents/tasks/core_image_group.md`).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/core/ImageGroup.kt`: отсутствует
  / заглушка (KDoc «ЗАГЛУШКА»/«**заглушка**»/«файл-заглушка») / реализован
  (правила задач 2–3 из `.agents/tasks/core_image_group.md`).
  Верификация: чтение файла выполнено, состояние зафиксировано (ожидаемо:
  файл отсутствует — стратегия «новый файл», D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): includes `core/image_group.h` — ожидаемо **нет** (единственное
  содержимое: include-guard + anonymous enum без typedef,
  `image_group.h:4–243`); enum самодостаточен — члены числовые, ссылок
  на внешние типы нет (D4). Заглушки не нужны — таска создания заглушек не
  требуется. Заодно зафиксировать конфликт переобъявлений (D3): поиск по
  `src/main/kotlin` — ожидаемо 79 `const val GROUP_*` в `core/Image.kt`
  (все с двойниками в `image_group.h` — переезжают таской 3.2) и 10
  `GROUP_EDITOR_*` в `core/ImageGroupEditor.kt` (имена с префиксом
  `GROUP_EDITOR_` — коллизии нет).
  Верификация: includes сверены с фактическим содержимым
  `image_group.h` (ожидаемо: includes нет); поиск по `src/main/kotlin`
  подтверждает ожидаемый набор объявлений `GROUP_*`.

## 3. Конвертация

- [x] 3.1 Создать
  `src/main/kotlin/com/bsl90/exp/julius/core/ImageGroup.kt` (D1–D3, D5):
  KDoc файла-заголовка (C-модуль `core/image_group.h`, header-only,
  `image_group.c` нет; идентификаторы групп изображений игры; 237 членов,
  значения 1–254 с 17 пропусками — 18, 80, 93, 113, 144, 167, 177, 178,
  180, 181, 182, 186, 187, 188, 203, 224, 249; C-потребители — 20 файлов,
  справочно; стиль — по образцу KDoc файла-заголовка
  `core/ImageGroupEditor.kt`) → 237 top-level `const val` в порядке C
  (`image_group.h:5–242`): `GROUP_TERRAIN_BLACK` = 1 …
  `GROUP_SELECT_MISSION_BUTTON` = 254 — имена UPPER_SNAKE_CASE как в C,
  значения Int; KDoc каждой константы: суть с C-именем и значением, ссылка
  на строки `image_group.h` (компактно, без обогащения по C-потребителям —
  non-goal D3 design). Форма — `const val`, не `enum class` (D2).
  Единственный файл таски — `ImageGroup.kt`.
  Верификация: все 237 членов сверены с `image_group.h:5–242`
  (имя/значение/порядок); KDoc файла-заголовка и всех 237 констант на месте;
  пометки **заглушка** нет.
- [x] 3.2 Убрать из `src/main/kotlin/com/bsl90/exp/julius/core/Image.kt`
  блок 79 top-level `const val GROUP_*` (строки 50–291: KDoc-блок
  «Константы групп изображений зданий» + объявления от
  `GROUP_BUILDING_TOWER` = 17 до `GROUP_BUILDING_SENATE_FANCY` = 221) —
  дубли переехали в домашний файл `ImageGroup.kt` (D3). `Image.kt`
  сохраняет `Image`, `ImageManager`, `imageGroup(...)` и три
  `IMAGE_FONT_*` константы без изменений. Единственный файл таски —
  `Image.kt`.
  Верификация: `grep -c '^const val GROUP_' Image.kt` — 0;
  `grep -c '^const val' Image.kt` — 3 (только `IMAGE_FONT_*`);
  `Image`, `ImageManager`, `imageGroup` на месте.

## 4. Финальные проверки и маркер

- [x] 4.1 Проверить компиляцию: `mvn compile` из корня проекта — зелёная
  сборка (правило задачи 6 из `.agents/tasks/core_image_group.md`;
  заодно доказывает, что конфликт переобъявлений с `Image.kt` разрешён (D3,
  D5) и что 7 файлов `building/` компилируются с прежними импортами
  `com.bsl90.exp.julius.core.GROUP_*`). Верификация: команда выполнена,
  BUILD SUCCESS.
- [x] 4.2 Создать пустой маркер `original/src/core/image_group.done`
  (правило задачи 8; единственная правка в `original/`). Верификация:
  `git status original/` показывает единственное новое изменение —
  `image_group.done`, размер 0 байт.
- [x] 4.3 Переименовать `.agents/tasks/core_image_group.md` в
  `.agents/tasks/core_image_group_done.md` (правило задачи 8).
  Верификация: файл `core_image_group_done.md` существует,
  `core_image_group.md` — нет.

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.