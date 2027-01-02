# Proposal

## Why

Продолжается перенос игры Julius с C на Kotlin модуль за модулем (задача
`.agents/tasks/core_dir.md`). Модуль `core/dir` — dir-слой: поиск файлов по
расширению (`dir_find_files_with_extension`), поиск подкаталогов
(`dir_find_all_subdirectories`) и разрешение файла с учётом регистра и
локализации (`dir_get_file`) — точка входа файлового слоя, на которую
ссылаются заглушки `fileExists` (`core/FileObj.kt`) и
`ioReadFileIntoBuffer` (`core/Io.kt`). Kotlin-файл `core/Dir.kt` **не
существует** — это новый порт (правило задачи 2 из `.agents/tasks/core_dir.md`
про заглушку не сработало). Член anonymous-enum `core/dir.h`
(`NOT_LOCALIZED`, `MAY_BE_LOCALIZED`) временно живёт в `core/Io.kt` (KDoc:
«домашний `core/Dir.kt` в проекте нет»); `MUST_BE_LOCALIZED` не перенесён
нигде. Из зависимостей перенесены `core/config.h` (`configGetString` +
`CONFIG_STRING_UI_LANGUAGE_DIR` — `core/Config.kt`, porting-062) и
`core/file.h` (`fileOpen`/`fileClose`/`FILE_NAME_MAX` — `core/FileObj.kt`,
заглушки porting-062); `platform/file_manager.h`
(`platform_file_manager_list_directory_contents`,
`platform_file_manager_should_case_correct_file`,
`platform_file_manager_compare_filename` + enum `TYPE_*`/`LIST_*`) **не
перенесён** — пакета `platform` в Kotlin нет; `core/string.h` — неиспользуемый
include. Маркер `original/src/core/dir.done` отсутствует (`.done` в `core` —
только `backtrace.done`, `buffer.done`, `calc.done`, `config.done`).

## What Changes

- Создать `src/main/kotlin/com/bsl90/exp/julius/core/Dir.kt` — полный порт
  `core/dir.c` + `core/dir.h` в одном файле: константы (`BASE_MAX_FILES`,
  `NOT_LOCALIZED`/`MAY_BE_LOCALIZED`/`MUST_BE_LOCALIZED`), `data class
  DirListing` (порт `dir_listing`), `private object DirState` (порт static
  `data`: listing, maxFiles, casedFilename), private-хелперы и 3 публичные
  функции в порядке `.c`.
- Перенести `NOT_LOCALIZED`/`MAY_BE_LOCALIZED` из `core/Io.kt` в `core/Dir.kt`
  (домашний файл по `module-conventions.md`) + добавить отсутствующий
  `MUST_BE_LOCALIZED`; KDoc `Io.kt` — обновить ссылки. Потребители
  (`city/Message.kt`, `building/Model.kt`) не меняются: тот же пакет.
- Добавить `src/main/kotlin/com/bsl90/exp/julius/platform/FileManager.kt` —
  заглушки зависимости `platform/file_manager.h`: константы `TYPE_DIR`/
  `TYPE_FILE`, `LIST_CONTINUE`/`LIST_MATCH`/`LIST_NO_MATCH` и 3 функции
  (`platformFileManagerListDirectoryContents`,
  `platformFileManagerShouldCaseCorrectFile`,
  `platformFileManagerCompareFilename`). Новый пакет `platform`.
- По завершении — маркер `original/src/core/dir.done` и переименование задачи
  в `.agents/tasks/core_dir_done.md`.

## Capabilities

### New Capabilities

- `porting-063-core-dir`: модуль dir — dir-слой игры (поиск файлов по
  расширению, поиск подкаталогов, разрешение файла с учётом регистра и
  локализации), перенос `core/dir.c` (+ `core/dir.h`) в `core/Dir.kt`; имя
  capability по соглашению `porting-NNN-<модуль>` (следующий номер после
  `porting-062-core-config`).

### Modified Capabilities

Нет — существующие требования не меняются: `NOT_LOCALIZED`/`MAY_BE_LOCALIZED`
переезжают из `core/Io.kt` в `core/Dir.kt`, но у io-модуля нет spec-покрытия
(основные спеки — building-* и porting-031…058), потребители зовут константы
из того же пакета; C-исходники не правятся (кроме файла-маркера).

## Impact

- **Новый файл**: `src/main/kotlin/com/bsl90/exp/julius/core/Dir.kt`
  (полный порт пары `dir.c` 173 строки + `dir.h` 44 строки).
- **Новый файл**: `src/main/kotlin/com/bsl90/exp/julius/platform/FileManager.kt`
  — заглушки `platform/file_manager.h` (единственный второй Kotlin-файл,
  который создаётся; новый пакет `com.bsl90.exp.julius.platform`).
- **Дополняемый файл**: `src/main/kotlin/com/bsl90/exp/julius/core/Io.kt` —
  удаление `NOT_LOCALIZED`/`MAY_BE_LOCALIZED` (переезд в `Dir.kt`) + KDoc.
- **Новый маркер**: `original/src/core/dir.done` (пустой) — единственная
  допустимая правка в `original/`.
- **Задача**: `.agents/tasks/core_dir.md` →
  `.agents/tasks/core_dir_done.md`.
- **Kotlin-потребители** (справочно, не меняются): `city/Message.kt`
  (`MAY_BE_LOCALIZED`), `building/Model.kt` (`NOT_LOCALIZED`) — импорт
  `com.bsl90.exp.julius.core.*` разрешается в новый `Dir.kt` (тот же пакет).
  Вызывающих dir-функции в Kotlin пока нет.
- **C-потребители** (справочно, 10 файлов: `graphics/video.c`,
  `window/config.c`, `window/file_dialog.c`, `window/cck_selection.c`,
  `core/file.c`, `core/io.c`, `sound/speech.c`, `sound/system.c`,
  `sound/music.c`, `game/file_io.c`) — не портируются в этом change.
- **Зависимости**: `core/Config.kt` (`configGetString`,
  `CONFIG_STRING_UI_LANGUAGE_DIR`) и `core/FileObj.kt` (`fileOpen`/
  `fileClose`/`FILE_NAME_MAX`) — уже перенесены, не меняются;
  `platform/file_manager.h` — заглушки (реальная реализация —
  `platform/file_manager.c`, не перенесён); `core/string.h` — неиспользуемый
  include `dir.c`, зависимости не создаёт.
- **Тесты**: не пишутся; вердикт — `mvn compile`.