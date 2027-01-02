# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция. `config.c` — 144 строки (< 500),
поэтому конвертация — одна таска 3.1 (правило задачи 3 из
`.agents/tasks/core_config.md` о дроблении не сработало). Категории — по
правилу задачи 1 из `.agents/tasks/core_config.md`.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/core/config.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан;
  правило задачи 3 из `.agents/tasks/core_config.md`). Верификация: команда
  выполнена, результат зафиксирован (файла нет — продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/core/Config.kt`: отсутствует /
  заглушка (KDoc «ЗАГЛУШКА»/«**заглушка**»/«файл-заглушка») / реализован
  (правила задач 2–3 из `.agents/tasks/core_config.md`). Верификация: чтение
  файла выполнено, состояние зафиксировано (ожидаемо: заглушка — стратегия
  «переписывание», D1, D6).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): includes `config.c` — `core/file.h` (`file_open`, `file_close`
  → `core/FileObj.kt`), `core/log.h` (`log_info`, `log_error` → `core/Log.kt`),
  `<stdio.h>`/`<string.h>` (типы и строки → средства Kotlin, D5). Недостающие
  (ожидаемо: `fileOpen`/`fileClose` — в `FileObj.kt` только `fileExists` и
  `FILE_NAME_MAX`) — если поиск по `src/main/kotlin` подтвердит отсутствие,
  заглушки добавляются таской 2.2 (правило задачи 4 из
  `.agents/tasks/core_config.md`; `stubs-and-markers.md`, порядок «если
  зависимость нужна, а её нет»). Верификация: includes сверены с фактическими
  зависимостями; `logInfo`/`logError` найдены в `core/Log.kt`; поиск по
  `src/main/kotlin` подтверждает список недостающих сущностей (ожидаемо:
  `fileOpen`, `fileClose`).
- [x] 2.2 Добавить в `src/main/kotlin/com/bsl90/exp/julius/core/FileObj.kt`
  две заглушки (D3): `fileOpen(filename: String, mode: String):
  RandomAccessFile?` (порт `file_open`, `core/file.h:27` — тело: null,
  «файл не найден» — значение нетронутого C-состояния) и `fileClose(stream:
  RandomAccessFile?): Int` (порт `file_close`, `core/file.h:34` — тело: 0).
  KDoc каждой: **заглушка** в первой строке, C-имя, ссылка на `core/file.c`
  (реальная реализация через `platform_file_manager_*`, не перенесён),
  последствие для вызывающего кода (`configLoad` всегда получает дефолты,
  `configSave` всегда логирует ошибку). Единственный файл таски —
  `FileObj.kt` (существующие члены не трогаются). Верификация: файл содержит
  обе функции с сигнатурами, совпадающими с C-заголовками до последнего
  параметра; пометка **заглушка** у обеих; других правок в файле нет.

## 3. Конвертация

- [x] 3.1 Переписать `src/main/kotlin/com/bsl90/exp/julius/core/Config.kt`
  (D1–D6): KDoc файла-заголовка (C-модули `core/config.c` + `core/config.h`;
  C-потребители — 20 файлов, справочно; устранение дефекта заглушки) →
  константы: `CONFIG_STRING_VALUE_MAX = 64`, все 17 ключей `config_key`
  (`config.h:6–25`, существующие 5 сохраняют имена и значения — D1) +
  `CONFIG_MAX_ENTRIES = 17`, `CONFIG_STRING_UI_LANGUAGE_DIR = 0` +
  `CONFIG_STRING_MAX_ENTRIES = 1` → `private object ConfigState` (D4:
  `values`, `stringValues`, `defaultValues` — 100 для
  `CONFIG_SCREEN_DISPLAY_SCALE`/`CONFIG_SCREEN_CURSOR_SCALE`, иначе 0,
  `defaultStringValues` — пустые строки, `iniKeys`/`iniStringKeys` в порядке
  `config.c:14–36`, `iniFilename`) → private `setDefaults` (`config.c:81–88`,
  C-quirk `strncpy` на 64 байта — в KDoc, D5) → публичные функции в порядке
  `.c`: `configGet` (`config.c:47–50`, сигнатура `configGet(key: Int): Int`
  сохранена — D1), `configSet` (`config.c:52–55`), `configGetString`
  (`config.c:57–60`, всегда не-null), `configSetString` (`config.c:62–69`,
  null → `""`, обрезка `take(63)` — D2), `configGetDefaultValue`
  (`config.c:71–74`), `configGetDefaultStringValue` (`config.c:76–79`),
  `configLoad` (`config.c:90–128`: `setDefaults` → `fileOpen` → `readLine`
  в цикле, `indexOf('=')`, `toIntOrNull() ?: 0`, `logInfo` — D5),
  `configSave` (`config.c:130–144`: `fileOpen` → интерполяция → `fileClose`,
  `logError` при null). KDoc каждого объявления: суть с C-именем в скобках,
  ссылка на строки C, расхождения (`atoi`-семантика, обрезка строк,
  `MAX_LINE`) — по D5. Стиль KDoc — по образцу текущих KDoc `Config.kt` и
  `core/Log.kt`. Верификация: файл содержит KDoc файла-заголовка, все
  константы `config.h` и все 9 объявлений (8 публичных + private
  `setDefaults`) с реальными телами (без пометки **заглушка**); сигнатуры
  существующих членов (`configGet`, 5 констант) не изменились (проверка —
  таска 4.1).

## 4. Финальные проверки и маркер

- [x] 4.1 Проверить компиляцию: `mvn compile` из корня проекта — зелёная
  сборка (правило задачи 6 из `.agents/tasks/core_config.md`; заодно
  подтверждает, что 5 файлов-потребителей и `FileObj.kt` не сломаны).
  Верификация: команда выполнена, BUILD SUCCESS.
- [x] 4.2 Создать пустой маркер `original/src/core/config.done`
  (правило задачи 8; единственная правка в `original/`). Верификация:
  `git status original/` показывает единственное новое изменение —
  `config.done`, размер 0 байт.
- [x] 4.3 Переименовать `.agents/tasks/core_config.md` в
  `.agents/tasks/core_config_done.md` (правило задачи 8). Верификация:
  файл `core_config_done.md` существует, `core_config.md` — нет.

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.