# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`) (правило замечания 4 из `.agents/tasks/core_hotkey_config.md`). Каждая
таска затрагивает не более одного файла (правило замечания 2). Тесты не
пишутся — критерий приёмки: успешная компиляция. `hotkey_config.c` — 299 строк
(< 500), поэтому конвертация — одна таска 3.1 (правило замечания 3 о дроблении
не сработало). Категории — по правилу замечания 1 из
`.agents/tasks/core_hotkey_config.md`.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/core/hotkey_config.done` — если
  файл существует, прервать работу и сообщить пользователю (модуль уже
  обработан; правило задачи 3 из `.agents/tasks/core_hotkey_config.md`).
  Верификация: команда выполнена, результат зафиксирован (ожидаемо: файла нет
  — продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/core/HotkeyConfig.kt`: отсутствует /
  заглушка (KDoc «ЗАГЛУШКА»/«**заглушка**»/«файл-заглушка») / реализован
  (правила задач 2–3 из `.agents/tasks/core_hotkey_config.md`). Верификация:
  чтение файла выполнено, состояние зафиксировано (ожидаемо: файл **отсутствует**
  — стратегия «новый файл», D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): includes `hotkey_config.c:1–9` — `hotkey_config.h` (→
  `input/keys.h`: `key_type`, `key_modifier_type`, `key_combination_from_name`,
  `key_combination_name`), `core/file.h` (`file_open`, `file_close` →
  `core/FileObj.kt`), `core/log.h` (`log_info`, `log_error` → `core/Log.kt`),
  `game/system.h` (`system_keyboard_key_for_symbol`), `input/hotkey.h`
  (`hotkey_install_mapping`), `<stdio.h>`/`<string.h>` (средства Kotlin, D5).
  Недостающие (ожидаемо: пакет `input/` отсутствует целиком — `KeyType`,
  `KeyModifierType`, `keyCombinationFromName`, `keyCombinationName`,
  `hotkeyInstallMapping`; `game/System.kt` отсутствует —
  `systemKeyboardKeyForSymbol`) — заглушки добавляются тасками 2.2–2.4
  (правило задачи 4 из `.agents/tasks/core_hotkey_config.md`;
  `stubs-and-markers.md`, порядок «если зависимость нужна, а её нет»).
  Верификация: includes сверены с фактическими зависимостями; `fileOpen`/
  `fileClose` найдены в `core/FileObj.kt`; `logInfo`/`logError` — в
  `core/Log.kt`; поиск по `src/main/kotlin` подтверждает отсутствие
  `input/`-пакета и `game/System.kt` (ожидаемо: ничего не найдено).
- [x] 2.2 Создать `src/main/kotlin/com/bsl90/exp/julius/input/Keys.kt` —
  заглушка `input/keys.h` (D4, D6; файл — домашний для будущего полного порта
  `input/keys.c`, дополняется на месте): `enum class KeyType(val value: Int)` —
  92 члена плотного диапазона (`NONE` = 0 … `NON_US` = 90, `MAX_ITEMS` = 91;
  `keys.h:6–102`, члены `UPPER_SNAKE_CASE` как в C) + `fromValue`;
  `enum class KeyModifierType(val value: Int)` — 5 членов с битовыми значениями
  (`NONE` = 0, `SHIFT` = 1, `CTRL` = 2, `ALT` = 4, `GUI` = 8; `keys.h:104–110`)
  + `fromValue`; `data class KeyCombination(val key: KeyType, val modifiers:
  KeyModifierType)` — результат выходных параметров C (`keys.h:114`);
  `keyCombinationName(key, modifiers): String` (порт `keys.h:112`, тело: `""`
  — значение нетронутой таблицы C) и `keyCombinationFromName(name: String):
  KeyCombination?` (порт `keys.h:114`, тело: null). `key_combination_display_name`
  НЕ переносится (модулю не нужна). KDoc каждой функции: **заглушка** в первой
  строке, C-имя, что реально делает C (`input/keys.c` — таблицы имён клавиш и
  разбора строки), последствие (`keyCombinationName` → `""`: сохранённый INI
  содержит пустые значения; `keyCombinationFromName` → null: строки INI не
  разбираются, `addMapping` ничего не добавляет). Единственный файл таски —
  `Keys.kt`. Верификация: файл содержит 2 enum (92 и 5 членов, значения
  сохранены), `KeyCombination` и 2 функции с пометкой **заглушка**; тела `""`
  и null; `keyCombinationDisplayName` отсутствует.
- [x] 2.3 Создать `src/main/kotlin/com/bsl90/exp/julius/input/Hotkey.kt` —
  заглушка `input/hotkey.h` (D6; файл — домашний для будущего полного порта
  `input/hotkey.c`): `hotkeyInstallMapping(mappings: Array<HotkeyMapping>,
  numMappings: Int)` (порт `hotkey.h:30`, тело: no-op). Только одно объявление,
  нужное модулю; `hotkeys`-struct и остальные 7 функций `hotkey.h` не
  переносятся. Импорт `com.bsl90.exp.julius.core.HotkeyMapping` (C-include
  `core/hotkey_config.h` в `hotkey.h` ради тех же типов). KDoc: **заглушка** в
  первой строке, C-имя, что реально делает C (`input/hotkey.c` — перестраивает
  таблицу «клавиша → действие» по маппингам), последствие (нажатия клавиш не
  разбираются hotkey-слоем до переноса `input/hotkey.c`). Единственный файл
  таски — `Hotkey.kt`. Верификация: файл содержит только `hotkeyInstallMapping`
  с пометкой **заглушка** и ссылкой на `input/hotkey.c`; сигнатура совпадает с
  C-заголовком `hotkey.h:30`.
- [x] 2.4 Создать `src/main/kotlin/com/bsl90/exp/julius/game/System.kt` —
  заглушка `game/system.h` (D6; файл — домашний для будущего полного порта
  `game/system.c`): `systemKeyboardKeyForSymbol(name: String): KeyType` (порт
  `system.h:73`, тело: `KeyType.NONE` — значение нетронутого C-состояния:
  таблица раскладки пуста). Импорт `com.bsl90.exp.julius.input.KeyType`. KDoc:
  **заглушка** в первой строке, C-имя, что реально делает C (`game/system.c` —
  поиск символа в таблице текущей раскладки клавиатуры), последствие (все
  `setLayoutMapping`-вызовы `initDefaults` падают на `defaultKey` с логом «No
  key found on layout for»). Единственный файл таски — `System.kt`.
  Верификация: файл содержит только `systemKeyboardKeyForSymbol` с пометкой
  **заглушка**, ссылкой на `game/system.c` и последствием для
  `setLayoutMapping`.

## 3. Конвертация

- [x] 3.1 Создать `src/main/kotlin/com/bsl90/exp/julius/core/HotkeyConfig.kt`
  (D1–D8): KDoc файла-заголовка (C-модули `core/hotkey_config.c` +
  `core/hotkey_config.h`; C-потребители — 4 файла, справочно) → константы
  `MAX_LINE = 100` (`hotkey_config.c:11`), `MAX_MAPPINGS = HOTKEY_MAX_ITEMS *
  2` = 126 (`:12`), `INI_FILENAME = "julius-hotkeys.ini"` (`:14`), `INI_KEYS`
  — массив 63 строк (`:17–81`, порядок = порядок enum действий) → типы
  `HotkeyAction` (64 члена, `value` + `fromValue`, D2) и `HotkeyMapping`
  (`data class`, три `var`-поля, дефолты `memset` 0, D2) → `private object
  HotkeyConfigData` (`defaultMappings` 63 × 2, `mappings` 126, `numMappings`
  = 0, D3) → private-хелперы в порядке `.c`: `setMapping` (`:89–101`, первый
  свободный слот, оба заняты — return), `setLayoutMapping` (`:103–112`,
  `systemKeyboardKeyForSymbol` → NONE → `logInfo` + `defaultKey`),
  `initDefaults` (`:114–181`, обнуление `defaultMappings` + все ~60 пар
  `setMapping`/`setLayoutMapping` C в том же порядке), `loadDefaults`
  (`:218–228`, clear + все непустые дефолтные, слот 0 затем 1), `addMapping`
  (`:230–237`, `keyCombinationFromName` → null → return), `loadFile` (`:239–274`,
  `fileOpen` null → return, `readLine`-цикл, срезка `\n`/`\r`, `indexOf('=')`,
  `substring`-разделение, поиск по `INI_KEYS`, миграция «build_clear_land» →
  `BUILD_VACANT_HOUSE` / «build_vacant_house» → `BUILD_CLEAR_LAND`, `fileClose`;
  D5: `MAX_LINE` не ограничивает длину строки — в KDoc) → публичные функции в
  порядке `.c`: `hotkeyForAction` (`:183–195`, обход с подсчётом совпадений,
  `HotkeyMapping?`), `hotkeyDefaultForAction` (`:197–203`, границы `index`
  0..1 и `action` 0..62 → null, иначе маппинг — возможно пустой, D8),
  `hotkeyConfigClear` (`:205–208`), `hotkeyConfigAddMapping` (`:210–216`,
  `numMappings < MAX_MAPPINGS`, присваивание `mapping.copy()`),
  `hotkeyConfigLoad` (`:276–284`, `initDefaults` → `loadFile` → при
  `numMappings == 0` `loadDefaults` → `hotkeyInstallMapping`),
  `hotkeyConfigSave` (`:286–299`, `hotkeyInstallMapping` → `fileOpen` null →
  `logError` → иначе строки «`${INI_KEYS[action]}=${keyCombinationName(...)}`
  \n» → `fileClose`). Импорт `com.bsl90.exp.julius.input.*` (`KeyType`,
  `KeyModifierType`, `keyCombinationFromName`, `keyCombinationName`,
  `hotkeyInstallMapping`) — другой пакет; `fileOpen`/`fileClose`/`logInfo`/
  `logError` — тот же пакет `core`, импорт не нужен. KDoc каждого объявления:
  суть с C-именем в скобках, ссылка на строки C, расхождения (C-указатель →
  nullable, выходной параметр → `KeyCombination`, `fgets`-буфер → `readLine`,
  in-place разделение → `substring`) — по D2, D4, D5, D8. Стиль KDoc — по
  образцу `core/FileObj.kt`/`core/Dir.kt`. Единственный файл таски —
  `HotkeyConfig.kt`. Верификация: файл содержит KDoc файла-заголовка, 4
  константы, оба типа, `private object`, все 6 private-хелперов и все 6
  публичных функций с реальными телами (без пометки **заглушка**); порядок
  объявлений — D7; `INI_KEYS` сверен с членами `HotkeyAction` попарно.

## 4. Финальные проверки и маркер

- [x] 4.1 Проверить компиляцию: `mvn compile` из корня проекта — зелёная
  сборка (правило задачи 6 из `.agents/tasks/core_hotkey_config.md`; заодно
  подтверждает, что заглушки `Keys.kt`/`Hotkey.kt`/`System.kt` согласованы с
  модулем). Верификация: команда выполнена, BUILD SUCCESS.
- [x] 4.2 Создать пустой маркер `original/src/core/hotkey_config.done`
  (правило задачи 8; единственная правка в `original/`). Верификация:
  `git status original/` показывает единственное новое изменение —
  `hotkey_config.done`, размер 0 байт.
- [x] 4.3 Переименовать `.agents/tasks/core_hotkey_config.md` в
  `.agents/tasks/core_hotkey_config_done.md` (правило задачи 8). Верификация:
  файл `core_hotkey_config_done.md` существует, `core_hotkey_config.md` — нет.

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.