# Proposal

## Why

Продолжается перенос игры Julius с C на Kotlin модуль за модулем (задача
`.agents/tasks/core_hotkey_config.md`). Модуль `core/hotkey_config` —
конфигурация горячих клавиш: enum действий `hotkey_action` (63 действия +
`HOTKEY_MAX_ITEMS`), структура `hotkey_mapping` (клавиша + модификаторы +
действие), статическое состояние (дефолтные маппинги × 2 на действие +
загруженные маппинги), загрузка/сохранение INI-файла `julius-hotkeys.ini`
(с миграцией переименованных ключей `build_clear_land` ↔
`build_vacant_house`) и установка маппингов через `hotkey_install_mapping`.
Kotlin-файл `core/HotkeyConfig.kt` **отсутствует** (в `core/` нет
`HotkeyConfig.kt`, маркер `original/src/core/hotkey_config.done` отсутствует)
— это новый файл, не перепись заглушки. Kotlin-потребителей у модуля пока нет
(C-потребители — `game/game.c`, `window/hotkey_config.c`,
`window/hotkey_editor.c` — не портированы). Зависимости модуля перенесены
частично: `core/file.h` → `core/FileObj.kt` (porting-070) и `core/log.h` →
`core/Log.kt` есть; `input/keys.h` (типы `key_type`/`key_modifier_type`,
`key_combination_from_name`, `key_combination_name`), `input/hotkey.h`
(`hotkey_install_mapping`) и `game/system.h`
(`system_keyboard_key_for_symbol`) — **не перенесены** (пакетов `input/` и
`game/System.kt` в Kotlin нет) → нужны заглушки.

## What Changes

- Создать `src/main/kotlin/com/bsl90/exp/julius/core/HotkeyConfig.kt` —
  полный порт `core/hotkey_config.c` (299 строк) + `core/hotkey_config.h`
  (116 строк) в одном файле: enum `HotkeyAction` (64 члена, включая
  `MAX_ITEMS`), `data class HotkeyMapping`, константы `MAX_LINE`/
  `MAX_MAPPINGS`/`INI_FILENAME`/`INI_KEYS`, `private object` статического
  состояния `data`, 6 private-хелперов (`setMapping`, `setLayoutMapping`,
  `initDefaults`, `loadDefaults`, `addMapping`, `loadFile`) и 6 публичных
  функций в порядке `.c`: `hotkeyForAction`, `hotkeyDefaultForAction`,
  `hotkeyConfigClear`, `hotkeyConfigAddMapping`, `hotkeyConfigLoad`,
  `hotkeyConfigSave`.
- Добавить `src/main/kotlin/com/bsl90/exp/julius/input/Keys.kt` — заглушка
  зависимости `input/keys.h` (новый пакет `input`): enum `KeyType` (92
  члена, плотный 0–91, включая `MAX_ITEMS`), enum `KeyModifierType` (5
  членов, битовые значения 0/1/2/4/8), `keyCombinationName` (тело: `""`) и
  `keyCombinationFromName` (выходные параметры → возвращаемый результат;
  тело: null). Файл — домашний для будущего полного порта `input/keys.c`,
  дополняется на месте (прецедент `porting-063`, D7; `stubs-and-markers.md`:
  «выпиши только те объявления, которые нужны твоему модулю» —
  `key_combination_display_name` не нужна).
- Добавить `src/main/kotlin/com/bsl90/exp/julius/input/Hotkey.kt` — заглушка
  зависимости `input/hotkey.h`: `hotkeyInstallMapping(mappings,
  numMappings)` (тело: no-op). Только одно объявление, нужное модулю;
  `hotkeys`-struct и остальные 7 функций `hotkey.h` — не переносятся.
  Файл — домашний для будущего полного порта `input/hotkey.c`.
- Добавить `src/main/kotlin/com/bsl90/exp/julius/game/System.kt` — заглушка
  зависимости `game/system.h`: `systemKeyboardKeyForSymbol(name)` (тело:
  `KeyType.NONE` — значение нетронутого C-состояния: таблица раскладки пуста).
  Последствие: все `setLayoutMapping`-вызовы `initDefaults` падают на
  `default_key` с логом «No key found on layout for». Файл — домашний для
  будущего полного порта `game/system.c`.
- По завершении — маркер `original/src/core/hotkey_config.done` и
  переименование задачи в `.agents/tasks/core_hotkey_config_done.md`.

## Capabilities

### New Capabilities

- `porting-071-core-hotkey-config`: модуль hotkey_config — конфигурация
  горячих клавиш игры (enum действий, маппинги клавиша+модификаторы,
  дефолтные раскладки, загрузка/сохранение `julius-hotkeys.ini` с миграцией
  ключей, установка маппингов), перенос `core/hotkey_config.c` (+
  `core/hotkey_config.h`) в `core/HotkeyConfig.kt`; заглушки зависимостей
  `input/keys.h`, `input/hotkey.h`, `game/system.h` в `input/Keys.kt`,
  `input/Hotkey.kt`, `game/System.kt`; имя capability по соглашению
  `porting-NNN-<модуль>` (следующий номер после `porting-070-core-file`).

### Modified Capabilities

Нет — существующие требования не меняются: `FileObj.kt` (`fileOpen`/
`fileClose` используются как есть), `Log.kt` (`logInfo`/`logError` — как
есть), C-исходники не правятся (кроме файла-маркера); Kotlin-потребителей у
модуля пока нет.

## Impact

- **Новый файл модуля**: `src/main/kotlin/com/bsl90/exp/julius/core/HotkeyConfig.kt`
  — полный порт пары `hotkey_config.c` (299 строк) + `hotkey_config.h`
  (116 строк); имя — C-имя в CamelCase, исключений именования нет.
- **Новые файлы-заглушки** (3 файла, 3 новых пакета/файла):
  `input/Keys.kt` (2 enum + 2 функции-заглушки), `input/Hotkey.kt` (1
  функция-заглушка), `game/System.kt` (1 функция-заглушка). Пакет `input/`
  создаётся с нуля; `game/System.kt` — новый файл в существующем пакете
  `game` (там уже 7 файлов, `System.kt` среди них нет).
- **Новый маркер**: `original/src/core/hotkey_config.done` (пустой) —
  единственная допустимая правка в `original/`.
- **Задача**: `.agents/tasks/core_hotkey_config.md` →
  `.agents/tasks/core_hotkey_config_done.md`.
- **Kotlin-зависимости** (используются как есть, не меняются):
  `core/FileObj.kt` (`fileOpen`/`fileClose` в `loadFile`/`saveFile`;
  `fileOpen` пока всегда null — заглушка платформенного менеджера,
  porting-070), `core/Log.kt` (`logInfo` в `setLayoutMapping`, `logError` в
  `saveFile`).
- **C-потребители** (справочно, 4 файла: `game/game.c` — `hotkey_config_load`
  в `game_init`; `window/hotkey_config.c` — `hotkey_for_action`,
  `hotkey_default_for_action`, `hotkey_config_clear`,
  `hotkey_config_add_mapping`, `hotkey_config_save`; `window/hotkey_editor.c`
  и `window/hotkey_editor.h` — include; `input/hotkey.h` — include
  `core/hotkey_config.h` ради типов) — не портируются в этом change.
- **Поведение при заглушках зависимостей**: `fileOpen` → null → `loadFile`
  сразу выходит → `num_mappings == 0` → `loadDefaults()` устанавливает
  дефолтные маппинги → `hotkeyInstallMapping` — no-op; `saveFile` → `fileOpen`
  null → `logError` «Unable to write hotkey configuration file». Модуль
  компилируется и работает на дефолтах до переноса `platform/file_manager.c`,
  `input/keys.c`, `input/hotkey.c`, `game/system.c`.
- **Тесты**: не пишутся; вердикт — `mvn compile`.