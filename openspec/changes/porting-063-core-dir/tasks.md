# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция. `dir.c` — 173 строки (< 500), поэтому
конвертация — одна таска 3.1 (правило задачи 3 из `.agents/tasks/core_dir.md`
о дроблении не сработало). Категории — по правилу задачи 1 из
`.agents/tasks/core_dir.md`.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/core/dir.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан;
  правило задачи 3 из `.agents/tasks/core_dir.md`). Верификация: команда
  выполнена, результат зафиксирован (файла нет — продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/core/Dir.kt`: отсутствует / заглушка
  (KDoc «ЗАГЛУШКА»/«**заглушка**»/«файл-заглушка») / реализован (правила
  задач 2–3 из `.agents/tasks/core_dir.md`). Верификация: чтение файла
  выполнено, состояние зафиксировано (ожидаемо: файл отсутствует — стратегия
  «новый файл», D9).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): includes `dir.c` — `core/config.h` (`config_get_string` →
  `core/Config.kt`), `core/file.h` (`file_open`, `file_close`, `FILE_NAME_MAX`
  → `core/FileObj.kt`), `core/string.h` (ожидаемо неиспользуемый include —
  вызовов `string_*` в `dir.c` нет), `platform/file_manager.h`
  (`platform_file_manager_list_directory_contents`,
  `platform_file_manager_should_case_correct_file`,
  `platform_file_manager_compare_filename` + enum `TYPE_*`/`LIST_*` →
  пакет `platform`), `<stdlib.h>`/`<string.h>` (типы, строки, `qsort`,
  `malloc`/`realloc` → средства Kotlin, D3–D6). Недостающие (ожидаемо:
  `platformFileManager*` — пакета `platform` в Kotlin нет) — заглушки
  добавляются таской 2.2 (правило задачи 4 из `.agents/tasks/core_dir.md`;
  `stubs-and-markers.md`, порядок «если зависимость нужна, а её нет»).
  Верификация: includes сверены с фактическими зависимостями;
  `configGetString`/`CONFIG_STRING_UI_LANGUAGE_DIR` найдены в `core/Config.kt`;
  `fileOpen`/`fileClose`/`FILE_NAME_MAX` — в `core/FileObj.kt`; поиск по
  `src/main/kotlin` подтверждает отсутствие `platformFileManager*` и
  `LIST_*`/`TYPE_*` (ожидаемо: ничего не найдено).
- [x] 2.2 Создать
  `src/main/kotlin/com/bsl90/exp/julius/platform/FileManager.kt` — заглушки
  `platform/file_manager.h` (D7): KDoc файла-заголовка (файл-заглушка модуля
  `platform/file_manager.c`, новый пакет) → константы `TYPE_DIR = 1`,
  `TYPE_FILE = 2`, `LIST_CONTINUE = 1`, `LIST_MATCH = 2`,
  `LIST_NO_MATCH = 1` (`file_manager.h:7–19`; `LIST_NO_MATCH` и
  `LIST_CONTINUE` — одно значение, как в C) → 3 функции:
  `platformFileManagerListDirectoryContents(dir: String?, type: Int,
  extension: String?, callback: (String) -> Int): Int` (порт
  `file_manager.h:35–36`, тело: `LIST_NO_MATCH`),
  `platformFileManagerShouldCaseCorrectFile(): Int` (порт
  `file_manager.h:42`, тело: 0 — D7), `platformFileManagerCompareFilename(a:
  String, b: String): Int` (порт `file_manager.h:50`, тело: 0). KDoc каждой:
  **заглушка** в первой строке, C-имя, что реально делает C
  (`file_manager.c:105–176`, `:179–185`, `:188–194`), последствие для
  вызывающего кода (`dirFindFiles*` получают пустой listing, сортировка —
  no-op, `dirGetFile` всегда null). Единственный файл таски — новый
  `FileManager.kt`. Верификация: файл содержит 5 констант и 3 функции с
  сигнатурами, совпадающими с C-заголовками до последнего параметра; пометка
  **заглушка** у всех трёх функций.
- [x] 2.3 Удалить из `src/main/kotlin/com/bsl90/exp/julius/core/Io.kt`
  объявления `NOT_LOCALIZED` и `MAY_BE_LOCALIZED` (переезд в домашний
  `core/Dir.kt`, D8); KDoc `ioReadFileIntoBuffer` — обновить ссылку
  «домашний `core/Dir.kt` в проекте нет» на фактическое размещение
  (константы в `core/Dir.kt`). Единственный файл таски — `Io.kt`.
  Верификация: в `Io.kt` не осталось `const val NOT_LOCALIZED`/
  `const val MAY_BE_LOCALIZED`; `ioReadFileIntoBuffer` на месте. Примечание:
  до таски 3.1 проект не компилируется (`city/Message.kt`, `building/Model.kt`
  временно без констант) — вердикт компиляции выносится таской 4.1.

## 3. Конвертация

- [x] 3.1 Создать `src/main/kotlin/com/bsl90/exp/julius/core/Dir.kt`
  (D1–D9): KDoc файла-заголовка (C-модули `core/dir.c` + `core/dir.h`;
  C-потребители — 10 файлов, справочно) → константы: `BASE_MAX_FILES = 100`
  (`dir.c:11`), `NOT_LOCALIZED = 0`, `MAY_BE_LOCALIZED = 1`,
  `MUST_BE_LOCALIZED = 2` (`dir.h:9–13`) → `data class DirListing(var files:
  MutableList<String>, var numFiles: Int)` (порт `dir_listing`, `dir.h:18–21`,
  D1) → `private object DirState` (порт static `data`, `dir.c:13–17`:
  `listing`, `maxFiles = 0`, `casedFilename: String? = null`, D2) →
  private-хелперы в порядке `.c`: `allocateListingFiles(min, max)`
  (`dir.c:19–25`, D3), `clearDirListing()` (`dir.c:27–39`),
  `expandDirListing()` (`dir.c:41–48`, удвоение `maxFiles`),
  `compareLower(a, b)` (`dir.c:50–54`, компаратор на
  `platformFileManagerCompareFilename`), `addToListing(filename)`
  (`dir.c:56–65`, усечение `take(FILE_NAME_MAX - 1)`, возврат `LIST_CONTINUE`),
  `compareCase(filename)` (`dir.c:83–90`, переприсваивание
  `DirState.casedFilename` — порт `strcpy`, D2/D6), `correctCase(dir,
  filename, type)` (`dir.c:92–96`), `moveLeft(str)` (`dir.c:98–105`, сдвиг
  влево на 1 символ), `getCaseCorrectedFile(dir, filepath)` (`dir.c:107–156`,
  D6: сборка пути, `fileOpen(corrected, "rb")`, коррекция регистра через
  `correctCase`, пересборка пути из `DirState.casedFilename`) → публичные
  функции в порядке `.c`: `dirFindFilesWithExtension(extension)`
  (`dir.c:67–73`), `dirFindAllSubdirectories()` (`dir.c:75–81`),
  `dirGetFile(filepath, localizable): String?` (`dir.c:158–173`, D9:
  `configGetString(CONFIG_STRING_UI_LANGUAGE_DIR)`, `isNotEmpty()`,
  `MUST_BE_LOCALIZED`). KDoc каждого объявления: суть с C-именем в скобках,
  ссылка на строки C, расхождения (пересборка пути вместо in-place буфера,
  общий статический listing, усечения строк) — по D5–D6. Стиль KDoc — по
  образцу текущих KDoc `core/Config.kt` и `core/FileObj.kt`. Верификация:
  файл содержит KDoc файла-заголовка, все константы `dir.h` +
  `BASE_MAX_FILES`, `DirListing`, `DirState`, все 9 private-хелперов и все 3
  публичные функции с реальными телами (без пометки **заглушка**);
  `NOT_LOCALIZED`/`MAY_BE_LOCALIZED`/`MUST_BE_LOCALIZED` объявлены здесь
  (проверка — таска 4.1).

## 4. Финальные проверки и маркер

- [x] 4.1 Проверить компиляцию: `mvn compile` из корня проекта — зелёная
  сборка (правило задачи 6 из `.agents/tasks/core_dir.md`; заодно
  подтверждает, что переезд констант не сломал `city/Message.kt` и
  `building/Model.kt`). Верификация: команда выполнена, BUILD SUCCESS.
- [x] 4.2 Создать пустой маркер `original/src/core/dir.done`
  (правило задачи 8; единственная правка в `original/`). Верификация:
  `git status original/` показывает единственное новое изменение —
  `dir.done`, размер 0 байт.
- [x] 4.3 Переименовать `.agents/tasks/core_dir.md` в
  `.agents/tasks/core_dir_done.md` (правило задачи 8). Верификация:
  файл `core_dir_done.md` существует, `core_dir.md` — нет.

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.