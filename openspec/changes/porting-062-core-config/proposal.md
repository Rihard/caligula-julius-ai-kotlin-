# Proposal

## Why

Продолжается перенос игры Julius с C на Kotlin модуль за модулем (задача
`.agents/tasks/core_config.md`). Модуль `core/config` — хранилище игровых
настроек (`julius.ini`): integer-ключи (геймплей-фиксы, масштабы экрана,
UI-флаги), строковый ключ (каталог языка), загрузка/сохранение INI-файла.
Kotlin-файл `core/Config.kt` существует, но **является заглушкой** (правило
задачи 2: в KDoc файла — «файл-заглушка модуля `core/config.c`»): из 8
публичных C-функций перенесена только `config_get` (→ всегда 0);
`config_set`, `config_get_string`, `config_set_string`,
`config_get_default_value`, `config_get_default_string_value`,
`config_load`, `config_save` и static `set_defaults` отсутствуют; из
`config.h` портированы 5 констант-ключей из 17. Заглушка деградирует
gameplay-логику в 5 портированных файлах-потребителях: фикс иммиграции
(`city/Sentiment`), фикс призраков 100 лет (`city/Population`), циклические
храмы (`building/Menu`), размер строительства (`building/Construction`),
визуальная обратная связь удаления (`building/ConstructionClear`) — все
ветки `configGet(...) != 0` недостижимы. Маркер
`original/src/core/config.done` отсутствует.

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/core/Config.kt` — полный
  порт `core/config.c` + `core/config.h` в одном файле: константы
  (`CONFIG_STRING_VALUE_MAX`, все 17 ключей `config_key` +
  `CONFIG_MAX_ENTRIES`, ключ `config_string_key` +
  `CONFIG_STRING_MAX_ENTRIES`), приватное состояние модуля (таблицы
  `ini_keys`/`ini_string_keys`, массивы значений и дефолтов), 8 публичных
  функций + private `setDefaults` в порядке `.c`.
- Сохранить существующие сигнатуры и форму объявлений: `configGet(key: Int)`
  и `const val CONFIG_*` остаются как есть (5 Kotlin-файлов-потребителей
  зовут их как есть — прецедент `porting-060`/`porting-061`: сигнатуры
  существующих членов сохраняются, потребители не правятся).
- Добавить заглушки зависимости `core/file.h`: `fileOpen`/`fileClose`
  (порт `file_open`/`file_close`) в существующий `core/FileObj.kt` — там
  сейчас только `fileExists`/`FILE_NAME_MAX`. `core/log.h`
  (`logInfo`/`logError`) уже перенесён в `core/Log.kt`.
- По завершении — маркер `original/src/core/config.done` и переименование
  задачи в `.agents/tasks/core_config_done.md`.

## Capabilities

### New Capabilities

- `porting-062-core-config`: модуль config — хранилище настроек игры
  (integer- и string-ключи, дефолты, загрузка/сохранение `julius.ini`),
  перенос `core/config.c` (+ `core/config.h`) в `core/Config.kt`; имя
  capability по соглашению `porting-NNN-<модуль>` (следующий номер после
  `porting-061-core-calc`).

### Modified Capabilities

Нет — существующие требования не меняются: 5 Kotlin-файлов-потребителей
(`city/Sentiment`, `city/Population`, `building/Menu`,
`building/Construction`, `building/ConstructionClear`) зовут `configGet`
и константы `CONFIG_*` с теми же сигнатурами (реализация становится
реальной), C-исходники не правятся (кроме файла-маркера).

## Impact

- **Переписываемый файл**: `src/main/kotlin/com/bsl90/exp/julius/core/Config.kt`
  (заглушка, 63 строки → полный порт ~144 строки C-пары).
- **Дополняемый файл**: `src/main/kotlin/com/bsl90/exp/julius/core/FileObj.kt`
  — две новые заглушки `fileOpen`/`fileClose` (единственный второй Kotlin-
  файл, который меняется).
- **Новый маркер**: `original/src/core/config.done` (пустой) — единственная
  допустимая правка в `original/`.
- **Задача**: `.agents/tasks/core_config.md` →
  `.agents/tasks/core_config_done.md`.
- **Kotlin-потребители** (справочно, не меняются): `city/Sentiment.kt`,
  `city/Population.kt`, `building/Menu.kt`, `building/Construction.kt`,
  `building/ConstructionClear.kt` — после переноса их ветки
  `configGet(...) != 0` становятся достижимыми (дефект «Config — заглушка»,
  зафиксированный в их KDoc, устраняется).
- **C-потребители** (справочно, 20 файлов: `input/scroll.c`,
  `city/population.c`, `city/sentiment.c`, `platform/julius.c`,
  `platform/switch/switch.c`, `window/config.c`, `window/city.c`,
  `window/logo.c`, `window/hotkey_config.c`, `building/construction.c`,
  `building/construction_clear.c`, `building/menu.c`, `core/dir.c`,
  `core/hotkey_config.c`, `game/game.c`, `widget/*` (5 файлов)) — не
  портируются в этом change.
- **Зависимости**: `core/Log.kt` (`logInfo`/`logError`) — уже перенесены,
  не меняются; `core/FileObj.kt` — дополняется заглушками `fileOpen`/
  `fileClose` (реальная реализация — `core/file.c`, не перенесён).
- **Тесты**: не пишутся; вердикт — `mvn compile`.