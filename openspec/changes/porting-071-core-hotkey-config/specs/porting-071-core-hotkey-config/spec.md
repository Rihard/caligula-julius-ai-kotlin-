# Spec Delta

## Purpose

Модуль hotkey_config — конфигурация горячих клавиш Julius: enum действий
`hotkey_action`, маппинги «клавиша + модификаторы + действие», дефолтные
раскладки (до 2 маппингов на действие с учётом текущей раскладки клавиатуры),
загрузка/сохранение INI-файла `julius-hotkeys.ini` с миграцией
переименованных ключей и установка маппингов через `hotkey_install_mapping`.
Перенос `core/hotkey_config.c` (+ `core/hotkey_config.h`) в новый
`core/HotkeyConfig.kt`; заглушки зависимостей `input/keys.h`,
`input/hotkey.h`, `game/system.h` в `input/Keys.kt`, `input/Hotkey.kt`,
`game/System.kt`.

## ADDED Requirements

### Requirement: Файл модуля `core/HotkeyConfig.kt` — полный порт

Весь модуль `core/hotkey_config.c` + `core/hotkey_config.h` SHALL жить в
одном Kotlin-файле `core/HotkeyConfig.kt`: KDoc файла-заголовка → константы →
типы → `private object` статического состояния → private-хелперы → 6 публичных
функций в порядке `.c`: `hotkeyForAction`, `hotkeyDefaultForAction`,
`hotkeyConfigClear`, `hotkeyConfigAddMapping`, `hotkeyConfigLoad`,
`hotkeyConfigSave`.

#### Scenario: Состав файла

- **WHEN** прочитан `core/HotkeyConfig.kt` после переноса
- **THEN** файл содержит KDoc файла-заголовка, 4 константы, оба типа,
  `private object` состояния, все 6 private-хелперов и все 6 публичных
  функций в порядке `.c`; других файлов модуля не создаётся

#### Scenario: Файл без заглушек

- **WHEN** прочитан `core/HotkeyConfig.kt` после переноса
- **THEN** ни одно объявление модуля не помечено **заглушкой** в KDoc — у
  всех реальное тело (незавершённые зависимости — `fileOpen`/`fileClose`,
  `keyCombination*`, `hotkeyInstallMapping`, `systemKeyboardKeyForSymbol` —
  живут в других файлах, а не в файле модуля)

### Requirement: Типы и константы модуля

`hotkey_action` (`hotkey_config.h:6–71`) SHALL быть перенесён как `enum class
HotkeyAction(val value: Int)` с 64 членами (63 действия + `MAX_ITEMS` = 63),
значения сохранены. `hotkey_mapping` (`hotkey_config.h:73–77`) SHALL быть
перенесён как `data class HotkeyMapping` с полями `key`, `modifiers`, `action`
(все `var`, дефолты = `memset` 0). Константы: `MAX_LINE` = 100, `MAX_MAPPINGS`
= 126, `INI_FILENAME`, `INI_KEYS` — 63 строки в порядке enum действий.

#### Scenario: Состав enum действий

- **WHEN** прочитан `HotkeyAction` после переноса
- **THEN** enum содержит 64 члена в порядке C (`ARROW_UP` = 0,
  `ARROW_DOWN` = 1, …, `BUILD_CLONE` = 62, `MAX_ITEMS` = 63) с сохранёнными
  числовыми значениями и `fromValue`

#### Scenario: Порядок INI_KEYS

- **WHEN** сверены `INI_KEYS` с членами `HotkeyAction`
- **THEN** `INI_KEYS[i]` — имя ключа действия `HotkeyAction.entries[i]`
  (например, `INI_KEYS[0]` = «arrow_up» ↔ `ARROW_UP`, `INI_KEYS[11]` =
  «build_clear» ↔ `BUILD_CLEAR_LAND`, `INI_KEYS[62]` = «clone_building» ↔
  `BUILD_CLONE`)

#### Scenario: Пустой маппинг

- **WHEN** создан `HotkeyMapping()` без аргументов
- **THEN** поля равны `KeyType.NONE` / `KeyModifierType.NONE` /
  `HotkeyAction.ARROW_UP` — состояние `memset(data, 0, ...)` C

### Requirement: Статическое состояние модуля

C-структура `static struct { ... } data` (`hotkey_config.c:83–87`) SHALL
быть перенесена как `private object` в том же файле: `defaultMappings` —
массив `HOTKEY_MAX_ITEMS` × 2 маппингов, `mappings` — массив `MAX_MAPPINGS`
маппингов, `numMappings: Int` = 0. Видимость — только файл модуля (C-`static`
недоступен из других translation unit).

#### Scenario: Состав состояния

- **WHEN** прочитан `private object` состояния в `HotkeyConfig.kt`
- **THEN** объект содержит `defaultMappings` (63 × 2), `mappings` (126) и
  `numMappings` (0); объявлений вне файла модуля нет

### Requirement: Дефолтные маппинги

`setMapping(key, modifiers, action)` SHALL записать маппинг в первый свободный
слот `defaultMappings[action][0..1]` (свободен, если `key == NONE`); оба
заняты — вернуть без записи (`hotkey_config.c:89–101`). `setLayoutMapping`
SHALL получить клавишу через `systemKeyboardKeyForSymbol(name)`; результат
`KeyType.NONE` → `logInfo` + `defaultKey` (`:103–112`). `initDefaults()`
SHALL обнулить `defaultMappings` и вызвать `setMapping`/`setLayoutMapping`
для всех пар C (`:114–181`).

#### Scenario: Первый свободный слот

- **WHEN** для одного действия вызван `setMapping` дважды, а затем в третий
  раз
- **THEN** первый вызов занял слот 0, второй — слот 1, третий не записал
  ничего (оба слота заняты — ветка C `if (mapping->key) return`)

#### Scenario: Клавиша есть в раскладке

- **WHEN** вызван `setLayoutMapping("P", KEY_TYPE_P, ...)` и
  `systemKeyboardKeyForSymbol("P")` возвращает клавишу, отличную от NONE
- **THEN** в дефолтный маппинг действия записана клавиша из раскладки, а не
  `defaultKey`

#### Scenario: Клавиши нет в раскладке — состояние заглушки

- **WHEN** вызван `setLayoutMapping` и `systemKeyboardKeyForSymbol` —
  заглушка (всегда `KeyType.NONE`)
- **THEN** залогировано «No key found on layout for» и использован
  `defaultKey` — все layout-маппинги дефолтов равны C-дефолтам

### Requirement: Поиск маппингов по действию

`hotkeyForAction(action, index)` SHALL пройти по загруженным `mappings` и
вернуть `index`-й (считая по совпадениям `action`) маппинг; если такого нет —
null (`hotkey_config.c:183–195`). `hotkeyDefaultForAction(action, index)`
SHALL вернуть null при `index` вне 0..1 или `action` вне 0..`HOTKEY_MAX_ITEMS`-1;
иначе — ссылку на `defaultMappings[action][index]`, которая может быть пустым
маппингом (`key == NONE`) (`:197–203`).

#### Scenario: Второй маппинг действия

- **WHEN** загружены маппинги, у действия `TOGGLE_FULLSCREEN` есть два
  маппинга (F6 и Alt+Enter), и вызван `hotkeyForAction(TOGGLE_FULLSCREEN, 1)`
- **THEN** возвращён второй маппинг действия (Alt+Enter)

#### Scenario: Маппинг не найден

- **WHEN** вызван `hotkeyForAction(action, index)` и у действия меньше
  `index + 1` маппингов
- **THEN** возвращено null (C: `return 0`)

#### Scenario: Границы дефолтного маппинга

- **WHEN** вызван `hotkeyDefaultForAction(action, 2)` или с `action` вне
  диапазона
- **THEN** возвращено null (единственный случай null — невалидный вход);
  при валидном входе возвращён маппинг, возможно пустой (`key == NONE`)

### Requirement: Накопление загруженных маппингов

`hotkeyConfigClear()` SHALL обнулить `numMappings` (`hotkey_config.c:205–208`).
`hotkeyConfigAddMapping(mapping)` SHALL добавить копию маппинга в `mappings`,
если `numMappings < MAX_MAPPINGS`; иначе — пропустить (`:210–216`).
`loadDefaults()` SHALL очистить накопленные маппинги и добавить все
непустые дефолтные (`key != NONE`) в порядке действий, слот 0 затем 1
(`:218–228`).

#### Scenario: Переполнение

- **WHEN** добавлено 127-й маппинг при `numMappings == MAX_MAPPINGS` (126)
- **THEN** маппинг не добавлен, `numMappings` остался 126 (ветка C
  `if (data.num_mappings < MAX_MAPPINGS)`)

#### Scenario: Загрузка дефолтов

- **WHEN** вызван `loadDefaults()` после `initDefaults()`
- **THEN** `mappings` содержит все непустые дефолтные маппинги (не более
  126 — 63 действия × 2 слота = `MAX_MAPPINGS` = 126) в порядке: действие 0
  слот 0, действие 0 слот 1, действие 1 слот 0, …

### Requirement: Загрузка конфигурации

`hotkeyConfigLoad()` SHALL: `initDefaults()` → `loadFile()` → при
`numMappings == 0` `loadDefaults()` → `hotkeyInstallMapping(mappings,
numMappings)` (`hotkey_config.c:276–284`). `loadFile()` SHALL разобрать
`INI_FILENAME` построчно (`fileOpen`, `"rt"`): ключ до '=' сопоставляется с
`INI_KEYS[i]` → `addMapping(i, value)`; неизвестные строки пропускаются;
миграция «build_clear_land» ↔ «build_vacant_house» (`:239–274`).

#### Scenario: Файл отсутствует — состояние заглушки

- **WHEN** вызван `hotkeyConfigLoad()` и `fileOpen` — заглушка платформенного
  менеджера (всегда null)
- **THEN** `loadFile` вышел на открытии, `numMappings == 0` → `loadDefaults()`
  установил дефолтные маппинги → `hotkeyInstallMapping` вызван с дефолтами

#### Scenario: Строка INI с известным ключом

- **WHEN** в файле строка «arrow_up=up» и `keyCombinationFromName("up")`
  успешна
- **THEN** добавлен маппинг `ARROW_UP` с разобранной клавишей и модификаторами

#### Scenario: Строка INI без '=' или с неизвестным ключом

- **WHEN** прочитана строка без `'='` или с ключом, отсутствующим в
  `INI_KEYS` (и не являющимся мигрируемым)
- **THEN** строка пропущена без добавления маппинга

#### Scenario: Миграция переименованных ключей

- **WHEN** в файле строка «build_clear_land=delete»
- **THEN** добавлен маппинг `BUILD_VACANT_HOUSE` (C: «build_clear_land» —
  старое имя, записанное в файл новой версией); симметрично
  «build_vacant_house=build» → `BUILD_CLEAR_LAND`

#### Scenario: Неизвестное значение клавиши

- **WHEN** строка «arrow_up=blah» и `keyCombinationFromName("blah")` —
  заглушка (всегда null)
- **THEN** `addMapping` не добавил маппинг (ветка C `if (key_combination_from_name(...))`)

### Requirement: Сохранение конфигурации

`hotkeyConfigSave()` SHALL: `hotkeyInstallMapping(mappings, numMappings)` →
открыть `INI_FILENAME` (`fileOpen`, режим `"wt"`); при null — `logError`
(«Unable to write hotkey configuration file») и выйти; для каждого маппинга
записать строку «`INI_KEYS[action]` = `keyCombinationName(key, modifiers)`» с
переводом строки; закрыть файл (`hotkey_config.c:286–299`). Установка
маппингов предшествует записи файла — как в C.

#### Scenario: Сохранение при заглушке файлового менеджера

- **WHEN** вызван `hotkeyConfigSave()` и `fileOpen` — заглушка (всегда null)
- **THEN** `hotkeyInstallMapping` вызван, затем залогирована ошибка записи —
  файл не создан (ветка C `if (!fp)`)

#### Scenario: Формат строки INI

- **WHEN** сохранение выполнено и `fileOpen` вернул поток, а
  `keyCombinationName` — заглушка (всегда `""`)
- **THEN** записаны строки вида «arrow_up=\n» — имя ключа из `INI_KEYS` по
  действию маппинга, знак '=' и имя комбинации, по одному на маппинг

### Requirement: Зависимости модуля

Модуль SHALL зависеть от: `core/FileObj.kt` (`fileOpen`/`fileClose` —
перенесены, porting-070), `core/Log.kt` (`logInfo`/`logError` — перенесены),
`input/Keys.kt` (`KeyType`, `KeyModifierType`, `keyCombinationFromName`,
`keyCombinationName` — **заглушки**, этот change), `input/Hotkey.kt`
(`hotkeyInstallMapping` — **заглушка**, этот change), `game/System.kt`
(`systemKeyboardKeyForSymbol` — **заглушка**, этот change).

#### Scenario: Состав зависимостей

- **WHEN** сверены includes `hotkey_config.c:1–9` (`hotkey_config.h`,
  `core/file.h`, `core/log.h`, `game/system.h`, `input/hotkey.h`,
  `<stdio.h>`, `<string.h>`) с фактическими зависимостями
- **THEN** `fileOpen`/`fileClose` найдены в `core/FileObj.kt`;
  `logInfo`/`logError` — в `core/Log.kt`; `KeyType`/`KeyModifierType`/
  `keyCombinationFromName`/`keyCombinationName` — в `input/Keys.kt`;
  `hotkeyInstallMapping` — в `input/Hotkey.kt`;
  `systemKeyboardKeyForSymbol` — в `game/System.kt`

### Requirement: Заглушка `input/Keys.kt`

`input/Keys.kt` SHALL содержать заглушки `input/keys.h` — только объявления,
нужные модулю: `enum class KeyType(val value: Int)` (92 члена,
`keys.h:6–102`), `enum class KeyModifierType(val value: Int)` (5 членов,
`keys.h:104–110`), `keyCombinationName(key, modifiers): String` (тело: `""`)
и `keyCombinationFromName(name): KeyCombination?` (тело: null; выходные
параметры C → `data class KeyCombination`). `key_combination_display_name`
НЕ переносится.

#### Scenario: Состав файла

- **WHEN** прочитан `input/Keys.kt` после переноса
- **THEN** файл содержит 2 enum (92 и 5 членов, значения сохранены),
  `KeyCombination` и 2 функции-заглушки; `keyCombinationDisplayName`
  отсутствует

#### Scenario: Тела заглушек

- **WHEN** прочитаны тела функций
- **THEN** `keyCombinationName` возвращает `""` (пустое имя — значение
  нетронутой таблицы C), `keyCombinationFromName` возвращает null (разбор не
  удался); последствие: все строки INI при загрузке отбрасываются, при
  сохранении пишутся пустые значения

### Requirement: Заглушка `input/Hotkey.kt`

`input/Hotkey.kt` SHALL содержать единственное объявление `input/hotkey.h`,
нужное модулю: `hotkeyInstallMapping(mappings: Array<HotkeyMapping>,
numMappings: Int)` — тело: no-op (`hotkey.h:30`). Остальные объявления
`hotkey.h` (`hotkeys`-struct и 7 функций) НЕ переносятся. KDoc: **заглушка**,
C-имя, что делает C (`input/hotkey.c` — перестраивает таблицу «клавиша →
действие»), последствие (нажатия клавиш не разбираются hotkey-слоем).

#### Scenario: Состав файла

- **WHEN** прочитан `input/Hotkey.kt` после переноса
- **THEN** файл содержит только `hotkeyInstallMapping` с пометкой **заглушка**
  и ссылкой на `input/hotkey.c`

### Requirement: Заглушка `game/System.kt`

`game/System.kt` SHALL содержать единственное объявление `game/system.h`,
нужное модулю: `systemKeyboardKeyForSymbol(name: String): KeyType` — тело:
`KeyType.NONE` (`system.h:73` — «Corresponding key, or KEY_TYPE_NONE if the
key does not exist on the layout»). KDoc: **заглушка**, C-имя, что реально
делает C (`game/system.c` — поиск символа в таблице текущей раскладки
клавиатуры), последствие (все layout-маппинги `initDefaults` падают на
`default_key`).

#### Scenario: Состав файла

- **WHEN** прочитан `game/System.kt` после переноса
- **THEN** файл содержит только `systemKeyboardKeyForSymbol` с пометкой
  **заглушка**, ссылкой на `game/system.c` и последствием для `setLayoutMapping`

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления: файла-заголовка (каким
C-модулям соответствует, C-потребители — справочно) и каждого члена (C-имя,
ссылка на строки `hotkey_config.c`/`hotkey_config.h`, расхождения —
`const hotkey_mapping *` → nullable, выходной параметр
`key_combination_from_name` → возвращаемый результат, `fgets`-цикл →
построчное чтение).

#### Scenario: KDoc членов модуля

- **WHEN** прочитан KDoc `core/HotkeyConfig.kt`
- **THEN** первая строка KDoc каждого объявления — суть с C-именем в
  скобках; у файла-заголовка — ссылки на `core/hotkey_config.c` и
  `core/hotkey_config.h`; у `hotkeyForAction`/`hotkeyDefaultForAction` —
  расхождение «C-указатель (0 = не найден) → nullable»

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/core/hotkey_config.done` — маркер обработки модуля;
единственная допустимая правка в оригинальных исходниках. Если маркер
существует до начала переноса — работа прерывается с сообщением (правило
задачи 3 из `.agents/tasks/core_hotkey_config.md`).

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/core/hotkey_config.done` существует, размер 0 байт

#### Scenario: Маркер отсутствует до начала

- **WHEN** выполнена предварительная проверка и
  `original/src/core/hotkey_config.done` уже существует
- **THEN** работа прервана, о модуле сообщено пользователю (модуль уже
  обработан)

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное новое изменение — файл `hotkey_config.done`