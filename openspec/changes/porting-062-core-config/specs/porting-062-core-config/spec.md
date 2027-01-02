# Spec Delta

## Purpose

Модуль config — хранилище игровых настроек Julius: integer-ключи
(геймплей-фиксы, масштабы экрана, UI-флаги), строковый ключ (каталог языка),
значения по умолчанию и загрузка/сохранение INI-файла `julius.ini`. Перенос
`core/config.c` (+ `core/config.h`) в `core/Config.kt` как полная реализация
вместо заглушки.

## ADDED Requirements

### Requirement: Файл модуля `core/Config.kt` — полный порт

Весь модуль `core/config.c` + `core/config.h` SHALL жить в одном Kotlin-файле
`core/Config.kt`: KDoc файла-заголовка → константы → приватное состояние
static-переменных → private `setDefaults` → публичные функции в порядке
`.c`: `configGet`, `configSet`, `configGetString`, `configSetString`,
`configGetDefaultValue`, `configGetDefaultStringValue`, `configLoad`,
`configSave`. Файл существующий — перепишивается (был заглушкой). Других
файлов модуля не создаётся.

#### Scenario: Состав файла

- **WHEN** прочитан `core/Config.kt` после переноса
- **THEN** файл содержит KDoc файла-заголовка, все константы `config.h`
  (`CONFIG_STRING_VALUE_MAX`, 17 ключей `config_key` + `CONFIG_MAX_ENTRIES`,
  `CONFIG_STRING_UI_LANGUAGE_DIR` + `CONFIG_STRING_MAX_ENTRIES`),
  приватное состояние и все 9 объявлений (8 публичных + static `set_defaults`
  как private) в порядке `.c`; других файлов модуля не создаётся

#### Scenario: Файл без заглушек

- **WHEN** прочитан `core/Config.kt` после переноса
- **THEN** ни одно объявление модуля не помечено **заглушкой** в KDoc — у
  всех реальное тело (единственная незавершённая зависимость — `fileOpen`/
  `fileClose`, живёт в `core/FileObj.kt`, а не в файле модуля)

### Requirement: Ключи и константы конфигурации

Константы SHALL быть перенесены как `const val` с C-именами:
`CONFIG_STRING_VALUE_MAX = 64` (`config.h:4`), все 17 ключей `config_key`
(`config.h:6–25`, значения 0–16 в порядке объявления) + `CONFIG_MAX_ENTRIES
= 17`, `CONFIG_STRING_UI_LANGUAGE_DIR = 0` + `CONFIG_STRING_MAX_ENTRIES = 1`
(`config.h:27–30`). Существующие 5 констант-ключей сохраняют имена и
значения — потребители импортируют их как есть.

#### Scenario: Полный набор ключей

- **WHEN** прочитаны константы `core/Config.kt` после переноса
- **THEN** присутствуют все 17 ключей `config_key` со значениями 0–16 по
  порядку объявления в `config.h`, `CONFIG_MAX_ENTRIES = 17`,
  `CONFIG_STRING_UI_LANGUAGE_DIR = 0`, `CONFIG_STRING_MAX_ENTRIES = 1`,
  `CONFIG_STRING_VALUE_MAX = 64`

#### Scenario: Существующие константы не сломаны

- **WHEN** сверены константы до и после переноса
- **THEN** `CONFIG_GP_FIX_IMMIGRATION_BUG = 0`, `CONFIG_GP_FIX_100_YEAR_GHOSTS
  = 1`, `CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE = 10`,
  `CONFIG_UI_ALLOW_CYCLING_TEMPLES = 11`, `CONFIG_UI_SHOW_CONSTRUCTION_SIZE
  = 13` — имена и значения не изменились (5 файлов-потребителей компилируются
  без правок)

### Requirement: Целочисленные значения настроек

`configGet(key)` SHALL возвращать integer-значение настройки по ключу из
хранилища (`config.c:47–50`). `configSet(key, value)` SHALL записывать
значение (`config.c:52–55`). Сигнатура `configGet(key: Int): Int`
сохраняется — потребители зовут её как есть.

#### Scenario: Чтение и запись

- **WHEN** вызван `configSet(CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE, 1)`, затем
  `configGet(CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE)`
- **THEN** возвращено `1`

#### Scenario: Значение до записи

- **WHEN** вызван `configGet(key)` для ключа, ни разу установленного через
  `configSet` и не загруженного из файла
- **THEN** возвращено `0` (C-статика `values` не инициализирована — нули)

### Requirement: Строковые значения настроек

`configGetString(key)` SHALL возвращать строковое значение — всегда
не-null, возможно пустая строка (`config.c:57–60`). `configSetString(key,
value)` SHALL записывать значение с обрезкой до `CONFIG_STRING_VALUE_MAX - 1
= 63` символов (`strncpy`, `config.c:62–69`); при `value == null` — пустая
строка.

#### Scenario: Запись и чтение строки

- **WHEN** вызван `configSetString(CONFIG_STRING_UI_LANGUAGE_DIR, "ru")`,
  затем `configGetString(CONFIG_STRING_UI_LANGUAGE_DIR)`
- **THEN** возвращено `"ru"`

#### Scenario: Null и обрезка

- **WHEN** вызван `configSetString(CONFIG_STRING_UI_LANGUAGE_DIR, null)`,
  затем `configGetString(CONFIG_STRING_UI_LANGUAGE_DIR)`
- **THEN** возвращена пустая строка (ветка `!value` в `config.c:64–65`)
- **WHEN** вызван `configSetString` со строкой длиннее 63 символов
- **THEN** сохранены первые 63 символа (обрезка `strncpy` до
  `CONFIG_STRING_VALUE_MAX - 1`)

### Requirement: Значения по умолчанию

`configGetDefaultValue(key)` SHALL возвращать дефолт integer-настройки
(`config.c:71–74`); `configGetDefaultStringValue(key)` — дефолт строковой
(`config.c:76–79`). Дефолты (`config.c:41–45`): `CONFIG_SCREEN_DISPLAY_SCALE
= 100`, `CONFIG_SCREEN_CURSOR_SCALE = 100`, остальные integer-ключи — `0`;
все строковые дефолты — пустые строки (C-статика без инициализатора).
Private `setDefaults()` SHALL копировать дефолты в активное хранилище
(`config.c:81–88`).

#### Scenario: Дефолты масштабов

- **WHEN** вызван `configGetDefaultValue(CONFIG_SCREEN_DISPLAY_SCALE)`
- **THEN** возвращено `100`
- **WHEN** вызван `configGetDefaultValue(CONFIG_GP_FIX_IMMIGRATION_BUG)`
- **THEN** возвращено `0`
- **WHEN** вызван `configGetDefaultStringValue(CONFIG_STRING_UI_LANGUAGE_DIR)`
- **THEN** возвращена пустая строка

### Requirement: Загрузка конфигурации из файла

`configLoad()` SHALL сначала применить дефолты (`setDefaults`), затем
открыть `julius.ini` через `fileOpen` и прочитать построчно (`config.c:90–
128`): строка без `=` пропускается; integer-ключ — значение с
`atoi`-семантикой и логом `logInfo`; строковый ключ — значение с обрезкой и
логами. Если файл не открылся — только дефолты, без ошибки.

#### Scenario: Файл отсутствует

- **WHEN** вызван `configLoad()` и `fileOpen("julius.ini", "rt")` вернул
  null (заглушка — всегда null до переноса `core/file.c`)
- **THEN** хранилище содержит только дефолты (`setDefaults` применены),
  ранний возврат без ошибки

#### Scenario: Разбор строки ключ=значение

- **WHEN** в файле строка `screen_display_scale=150`
- **THEN** `configGet(CONFIG_SCREEN_DISPLAY_SCALE)` возвращает `150`,
  записан `logInfo("Config key", "screen_display_scale", 150)`

#### Scenario: Нечисловое значение

- **WHEN** в файле строка `screen_display_scale=abc`
- **THEN** `configGet(CONFIG_SCREEN_DISPLAY_SCALE)` возвращает `0`
  (C-`atoi` от «abc» → 0)

### Requirement: Сохранение конфигурации в файл

`configSave()` SHALL открыть `julius.ini` через `fileOpen` в режиме записи и
записать все integer-ключи (`ini_keys[i]=values[i]`) и все строковые ключи
(`ini_string_keys[i]=string_values[i]`), по строке на ключ, затем закрыть
файл (`config.c:130–144`). Если файл не открылся — `logError` и возврат.

#### Scenario: Запись всех ключей

- **WHEN** вызван `configSave()` и файл открыт
- **THEN** записаны 17 строк integer-ключей и 1 строка строкового ключа в
  порядке `ini_keys`, затем `ini_string_keys`; формат `ключ=значение\n`

#### Scenario: Файл не открылся

- **WHEN** вызван `configSave()` и `fileOpen("julius.ini", "wt")` вернул null
- **THEN** записан `logError("Unable to write configuration file",
  "julius.ini", 0)`, ранний возврат

### Requirement: Зависимости модуля

Модуль SHALL зависеть от: `core/Log.kt` (`logInfo`/`logError` — перенесены)
и `core/FileObj.kt` (`fileOpen`/`fileClose` — **заглушки**, добавляются в
этом change: реальная реализация — `core/file.c`, не перенесён; `fileOpen`
возвращает null — «файл не найден», значение нетронутого C-состояния).
Прочее — стандартные средства Kotlin (`type-mapping.md`: `FILE*` →
потоковый тип JDK, `atoi` → парсинг с дефолтом 0).

#### Scenario: Состав зависимостей

- **WHEN** сверены includes `config.c` (`core/file.h`, `core/log.h`,
  `<stdio.h>`, `<string.h>`) с фактическими зависимостями
- **THEN** `logInfo`/`logError` найдены в `core/Log.kt`; `fileOpen`/
  `fileClose` добавлены заглушками в `core/FileObj.kt` с сигнатурами,
  совпадающими с `core/file.h:27,34`; stdio-функции заменены средствами
  Kotlin

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления: файла-заголовка (каким
C-модулям соответствует, C-потребители) и каждого члена (C-имя, ссылка на
строки `config.c`/`config.h`, расхождения — `atoi`-семантика, обрезка строк,
сохранение сигнатур `configGet`/`CONFIG_*`).

#### Scenario: KDoc членов модуля

- **WHEN** прочитан KDoc `core/Config.kt`
- **THEN** первая строка KDoc каждого объявления — суть с C-именем в
  скобках; у файла-заголовка — ссылки на `core/config.c` и `core/config.h`;
  у `configSetString` — обрезка до 63 символов и null-ветка; у `configLoad`
  — поведение при отсутствии файла

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/core/config.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках. Если маркер существует до
начала переноса — работа прерывается с сообщением (правило задачи 3 из
`.agents/tasks/core_config.md`).

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/core/config.done` существует, размер 0 байт

#### Scenario: Маркер отсутствует до начала

- **WHEN** выполнена предварительная проверка и `original/src/core/config.done`
  уже существует
- **THEN** работа прервана, о модуле сообщено пользователю (модуль уже
  обработан)

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное новое изменение — файл `config.done`