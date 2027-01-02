# Spec Delta

## Purpose

Модуль dir — dir-слой Julius: поиск файлов по расширению, поиск
подкаталогов и разрешение файла с учётом регистра и локализации
(`dir_get_file`) — точка входа файлового слоя. Перенос `core/dir.c` (+
`core/dir.h`) в `core/Dir.kt` как новый файл; заглушки зависимости
`platform/file_manager.h` в `platform/FileManager.kt`.

## ADDED Requirements

### Requirement: Файл модуля `core/Dir.kt` — полный порт

Весь модуль `core/dir.c` + `core/dir.h` SHALL жить в одном Kotlin-файле
`core/Dir.kt`: KDoc файла-заголовка → константы → `data class DirListing` →
`private object DirState` → private-хелперы → публичные функции в порядке
`.c`: `dirFindFilesWithExtension`, `dirFindAllSubdirectories`, `dirGetFile`.
Файл новый — создаётся (Kotlin-реализации модуля не было). Других файлов
модуля не создаётся.

#### Scenario: Состав файла

- **WHEN** прочитан `core/Dir.kt` после переноса
- **THEN** файл содержит KDoc файла-заголовка, константы `BASE_MAX_FILES` и
  `NOT_LOCALIZED`/`MAY_BE_LOCALIZED`/`MUST_BE_LOCALIZED`, `data class
  DirListing`, `private object DirState`, все private-хелперы и все 3
  публичные функции в порядке `.c`; других файлов модуля не создаётся

#### Scenario: Файл без заглушек

- **WHEN** прочитан `core/Dir.kt` после переноса
- **THEN** ни одно объявление модуля не помечено **заглушкой** в KDoc — у
  всех реальное тело (единственная незавершённая зависимость —
  `platformFileManager*`, живёт в `platform/FileManager.kt`, а не в файле
  модуля)

### Requirement: Константы и типы `dir.h`

Члены anonymous-enum `core/dir.h:9–13` SHALL быть перенесены как `const val`
с C-именами (`NOT_LOCALIZED`, `MAY_BE_LOCALIZED`, `MUST_BE_LOCALIZED`);
`BASE_MAX_FILES = 100` (`dir.c:11`) — как `const val`; `dir_listing`
(`dir.h:18–21`) — как `data class DirListing` с полями `files` и `numFiles`.

#### Scenario: Полный набор констант

- **WHEN** прочитаны константы `core/Dir.kt` после переноса
- **THEN** присутствуют `NOT_LOCALIZED = 0`, `MAY_BE_LOCALIZED = 1`,
  `MUST_BE_LOCALIZED = 2`, `BASE_MAX_FILES = 100`

#### Scenario: Константы переехали из `Io.kt`

- **WHEN** прочитан `core/Io.kt` после переноса
- **THEN** `NOT_LOCALIZED`/`MAY_BE_LOCALIZED` больше не объявлены в `Io.kt`
  (ссылки в KDoc ведут на `Dir.kt`); `city/Message.kt` и `building/Model.kt`
  компилируются без правок — константы из того же пакета

### Requirement: Поиск файлов по расширению

`dirFindFilesWithExtension(extension)` SHALL очистить listing, перечислить
содержимое базового каталога через
`platformFileManagerListDirectoryContents` (тип `TYPE_FILE`, фильтр по
расширению, callback `addToListing`), отсортировать найденные имена
компаратором `compareLower` (порт `qsort` + `compare_lower`) и вернуть
listing (`dir.c:67–73`). Возвращаемый listing — статический `DirState.listing`
: последующий вызов любого из двух методов перечисления перезаписывает его.

#### Scenario: Поиск при заглушке file manager

- **WHEN** вызван `dirFindFilesWithExtension("txt")` и
  `platformFileManagerListDirectoryContents` — заглушка (всегда
  `LIST_NO_MATCH`, callback не вызывается)
- **THEN** возвращён listing с `numFiles = 0` (пустой — значение нетронутого
  C-состояния: каталог не перечислен)

#### Scenario: Общий статический listing

- **WHEN** вызван `dirFindFilesWithExtension("txt")`, затем
  `dirFindAllSubdirectories()`
- **THEN** обе функции возвращают один и тот же объект listing
  (`DirState.listing`); после второго вызова его содержимое — результат
  второго вызова

### Requirement: Поиск подкаталогов

`dirFindAllSubdirectories()` SHALL очистить listing, перечислить
содержимое базового каталога через
`platformFileManagerListDirectoryContents` (тип `TYPE_DIR`, без фильтра по
расширению, callback `addToListing`), отсортировать и вернуть listing
(`dir.c:75–81`).

#### Scenario: Поиск подкаталогов при заглушке

- **WHEN** вызван `dirFindAllSubdirectories()` и
  `platformFileManagerListDirectoryContents` — заглушка
- **THEN** возвращён listing с `numFiles = 0`; callback `addToListing` не
  вызывался

### Requirement: Разрешение файла с учётом регистра и локализации

`dirGetFile(filepath, localizable)` SHALL возвращать case-чувствительное и
локализованное имя файла или null (`dir.c:158–173`): при
`localizable != NOT_LOCALIZED` и непустом пользовательском каталоге
(`configGetString(CONFIG_STRING_UI_LANGUAGE_DIR)`) — искать через
`getCaseCorrectedFile(customDir, filepath)`; при `MUST_BE_LOCALIZED` и
ненахождении — null; иначе — `getCaseCorrectedFile(null, filepath)`.

#### Scenario: Файл не найден — состояние заглушек

- **WHEN** вызван `dirGetFile("text.txt", MAY_BE_LOCALIZED)` и
  `configGetString(CONFIG_STRING_UI_LANGUAGE_DIR)` возвращает пустую строку
  (дефолт — `configLoad` no-op), `fileOpen` — заглушка (всегда null),
  `platformFileManagerShouldCaseCorrectFile` — заглушка
- **THEN** возвращено null (файл не найден — значение нетронутого C-состояния:
  dir-слой пуст)

#### Scenario: `NOT_LOCALIZED` пропускает пользовательский каталог

- **WHEN** вызван `dirGetFile(filepath, NOT_LOCALIZED)` при непустом
  пользовательском каталоге
- **THEN** `getCaseCorrectedFile` вызвана один раз с `dir == null` (ветка
  `localizable != NOT_LOCALIZED` пропущена)

#### Scenario: `MUST_BE_LOCALIZED` без пользовательского каталога

- **WHEN** вызван `dirGetFile(filepath, MUST_BE_LOCALIZED)`, пользовательский
  каталог пуст
- **THEN** выполнен fall-through к `getCaseCorrectedFile(null, filepath)`
  (проверка `MUST_BE_LOCALIZED` срабатывает только при непустом каталоге)

### Requirement: Коррекция регистра пути файла

`getCaseCorrectedFile(dir, filepath)` SHALL собрать путь `dir/filepath`
(при `dir == null` — `filepath`), проверить его через `fileOpen(path, "rb")`
(открылся — вернуть путь), иначе при
`platformFileManagerShouldCaseCorrectFile() != 0` — скорректировать регистр
через `correctCase` (перечисление каталога + сравнение имён) и вернуть
скорректированный путь либо null.

#### Scenario: Коррекция регистра по составному пути

- **WHEN** `getCaseCorrectedFile` вызвана с `dir` и `filepath` с '/' или '\\'
  внутри, `fileOpen` вернул null, коррекция регистра включена
- **THEN** сначала корректируется регистр каталога (часть до первого слэша,
  `TYPE_DIR`), затем файла (часть после слэша, `TYPE_FILE`); при ведущем
  '\\' у хвостовой части он отбрасывается (порт `move_left`); возвращён
  склеенный путь с восстановленным '/'

### Requirement: Зависимости модуля

Модуль SHALL зависеть от: `core/Config.kt` (`configGetString`,
`CONFIG_STRING_UI_LANGUAGE_DIR` — перенесены), `core/FileObj.kt` (`fileOpen`/
`fileClose` — **заглушки**, `FILE_NAME_MAX` — перенесены) и
`platform/FileManager.kt` (3 функции + константы `TYPE_*`/`LIST_*` —
**заглушки**, добавляются в этом change: реальная реализация —
`platform/file_manager.c`, не перенесён). `core/string.h` — неиспользуемый
include `dir.c`, зависимости не создаёт.

#### Scenario: Состав зависимостей

- **WHEN** сверены includes `dir.c` (`core/dir.h`, `core/config.h`,
  `core/file.h`, `core/string.h`, `platform/file_manager.h`, `<stdlib.h>`,
  `<string.h>`) с фактическими зависимостями
- **THEN** `configGetString`/`CONFIG_STRING_UI_LANGUAGE_DIR` найдены в
  `core/Config.kt`; `fileOpen`/`fileClose`/`FILE_NAME_MAX` — в
  `core/FileObj.kt`; `platformFileManager*` и константы `TYPE_*`/`LIST_*`
  добавлены заглушками в `platform/FileManager.kt` с сигнатурами,
  совпадающими с `platform/file_manager.h:35–50`; `core/string.h` не даёт
  зависимостей (в `dir.c` нет вызовов `string_*`)

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления: файла-заголовка (каким
C-модулям соответствует, C-потребители) и каждого члена (C-имя, ссылка на
строки `dir.c`/`dir.h`, расхождения — статический буфер
`corrected_filename`, in-place `strcpy` в `cased_filename`, общий статический
listing).

#### Scenario: KDoc членов модуля

- **WHEN** прочитан KDoc `core/Dir.kt`
- **THEN** первая строка KDoc каждого объявления — суть с C-именем в
  скобках; у файла-заголовка — ссылки на `core/dir.c` и `core/dir.h`; у
  `dirFindFilesWithExtension`/`dirFindAllSubdirectories` — что listing
  статический и перезаписывается следующим вызовом; у `dirGetFile` —
  поведение при пустом пользовательском каталоге и `MUST_BE_LOCALIZED`

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/core/dir.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках. Если маркер существует до
начала переноса — работа прерывается с сообщением (правило задачи 3 из
`.agents/tasks/core_dir.md`).

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/core/dir.done` существует, размер 0 байт

#### Scenario: Маркер отсутствует до начала

- **WHEN** выполнена предварительная проверка и `original/src/core/dir.done`
  уже существует
- **THEN** работа прервана, о модуле сообщено пользователю (модуль уже
  обработан)

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное новое изменение — файл `dir.done`