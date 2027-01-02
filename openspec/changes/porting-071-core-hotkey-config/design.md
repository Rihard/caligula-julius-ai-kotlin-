# Design

## Context

См. proposal.md — Why. Состояние на момент планирования:

- `original/src/core/hotkey_config.c` — 299 строк, `hotkey_config.h` — 116
  строк: enum `hotkey_action` (63 действия + `HOTKEY_MAX_ITEMS` = 63,
  `hotkey_config.h:6–71`), struct `hotkey_mapping` (`:73–77`), 6 публичных
  функций (`hotkey_for_action`, `hotkey_default_for_action`,
  `hotkey_config_clear`, `hotkey_config_add_mapping`, `hotkey_config_load`,
  `hotkey_config_save`) и 6 static-хелперов (`set_mapping`,
  `set_layout_mapping`, `init_defaults`, `load_defaults`, `add_mapping`,
  `load_file`). Static-состояние — одна структура `data`
  (`hotkey_config.c:83–87`: `default_mappings[63][2]`, `mappings[126]`,
  `num_mappings`). Includes: `hotkey_config.h` (→ `input/keys.h`),
  `core/file.h` (`file_open`, `file_close`), `core/log.h` (`log_info`,
  `log_error`), `game/system.h` (`system_keyboard_key_for_symbol`),
  `input/hotkey.h` (`hotkey_install_mapping`), `<stdio.h>`, `<string.h>`.
  Константы: `MAX_LINE` = 100 (`:11`), `MAX_MAPPINGS` = `HOTKEY_MAX_ITEMS * 2`
  = 126 (`:12`), `INI_FILENAME` = «julius-hotkeys.ini» (`:14`), `ini_keys[63]`
  (`:17–81`, порядок совпадает с enum действий).
- `src/main/kotlin/com/bsl90/exp/julius/core/HotkeyConfig.kt` — **отсутствует**
  (новый файл; Kotlin-потребителей у модуля нет).
- `core/FileObj.kt` — `fileOpen(filename, mode): RandomAccessFile?` /
  `fileClose(stream): Int` (porting-070; `fileOpen` делегирует
  `platformFileManagerOpenFile` — заглушка, всегда null).
- `core/Log.kt` — `logInfo(msg, paramStr, paramInt)` / `logError(msg,
  paramStr, paramInt)` — есть.
- `input/keys.h` — `key_type` (92 члена, плотный 0–91: `KEY_TYPE_NONE` = 0 …
  `KEY_TYPE_NON_US` = 90, `KEY_TYPE_MAX_ITEMS` = 91), `key_modifier_type`
  (5 членов, битовые значения 0/1/2/4/8), `key_combination_name`,
  `key_combination_from_name` (выходные параметры `key_type *`,
  `key_modifier_type *`), `key_combination_display_name`. Пакет `input/` в
  Kotlin **отсутствует** (ни одного `.kt`).
- `input/hotkey.h` — `hotkeys`-struct (18 полей-флагов) + 8 функций; модулю
  нужна только `hotkey_install_mapping(hotkey_mapping *mappings, int
  num_mappings)` (`hotkey.h:30`). Заголовок включает `core/hotkey_config.h`
  ради типов `hotkey_mapping`/`hotkey_action` — в Kotlin заглушка
  импортирует `HotkeyMapping` из пакета `core`.
- `game/system.h:73` — `system_keyboard_key_for_symbol(const char *name)`
  («Corresponding key, or KEY_TYPE_NONE if the key does not exist on the
  layout»). `game/System.kt` в Kotlin **отсутствует** (в пакете `game` —
  Animation, Difficulty, Resource, Settings, Time, Tutorial, Undo).
- `original/src/core/hotkey_config.done` отсутствует (`.done` в `core` —
  backtrace, buffer, calc, config, dir, direction, encoding*, file).
- C-потребители модуля (справочно): `game/game.c` (`hotkey_config_load` в
  `game_init`), `window/hotkey_config.c` (`hotkey_for_action`,
  `hotkey_default_for_action`, `hotkey_config_clear`,
  `hotkey_config_add_mapping`, `hotkey_config_save`), `window/hotkey_editor.c`
  / `.h` (include), `input/hotkey.h` (include ради типов).
- Соглашения — скилл `convert-c-to-kotlin` (`module-conventions.md`: один
  C-модуль — один `.kt`, порядок объявлений, KDoc на русском, `mvn compile` —
  вердикт; `type-mapping.md`: «`Int` везде», `const char*` во внутренней
  логике → `String`, `T*` выходной параметр → возвращаемое значение, при
  нескольких выходах — `data class` результата, `FILE*` → потоковый тип JDK,
  плотный enum → `enum class` с `value` + `fromValue`; `stubs-and-markers.md`:
  «выпиши только те объявления, которые нужны твоему модулю», тело заглушки —
  значение нетронутого C-состояния) и прецеденты `porting-031…070`.

## Goals / Non-Goals

**Goals:**

- Семантическая транслитерация всех 12 функций C (6 публичных + 6 static):
  тот же порядок объявления, та же логика «первый свободный слот» в
  `set_mapping`, тот же порядок обхода в `hotkey_for_action`, те же границы
  (`MAX_MAPPINGS`, `index` 0..1, `action` 0..`HOTKEY_MAX_ITEMS`-1), та же
  миграция ключей в `load_file`.
- Минимальные заглушки трёх зависимостей — только объявления, нужные модулю:
  `input/Keys.kt` (2 enum + 2 функции; `key_combination_display_name` не
  переносится), `input/Hotkey.kt` (1 функция из 8), `game/System.kt` (1
  функция).
- Файлы-заглушки — домашние для будущих полных портов `input/keys.c`,
  `input/hotkey.c`, `game/system.c` (дополняются на месте, прецедент
  `porting-063`, D7 того change).
- Маркер `hotkey_config.done` + переименование файла задачи.

**Non-Goals:**

- Не портировать C-потребителей (`game/game.c`, `window/hotkey_config.c`,
  `window/hotkey_editor.c`) — только модуль.
- Не реализовывать `input/keys.c`, `input/hotkey.c`, `game/system.c`,
  `platform/file_manager.c` — только заглушки.
- Не переносить `hotkeys`-struct и остальные объявления `input/hotkey.h`
  (`hotkey_state`, `hotkey_key_pressed` и др.) — модулю не нужны.
- Не писать тесты — вердикт `mvn compile`.
- Не править C-исходники (кроме маркера `.done`).
- Не править KDoc существующих файлов: Kotlin-потребителей у модуля нет,
  `FileObj.kt`/`Log.kt` не меняются (используются как есть).

## Decisions

### D1. Домашний файл — `core/HotkeyConfig.kt`, новый файл

`hotkey_config.c` в PascalCase даёт `HotkeyConfig` — конфликта со
стандартными именами Kotlin нет (в отличие от `file.c` → `FileObj` и
`string.c` → `StringTools`), исключение именования не нужно. Файл новый:
`HotkeyConfig.kt` в `core/` отсутствует, переписывать нечего (правило задач
2–3 из `.agents/tasks/core_hotkey_config.md` — случай «файла нет»).

### D2. Типы из `.h`: `HotkeyAction` и `HotkeyMapping`

`hotkey_action` — плотный enum 0–63 (63 действия + `MAX_ITEMS`): переносится
полным `enum class HotkeyAction(val value: Int)` с 64 членами
(`UPPER_SNAKE_CASE` как в C: `ARROW_UP` = 0 … `BUILD_CLONE` = 62,
`MAX_ITEMS` = 63) + `fromValue` (`type-mapping.md`: «числа обязательно
сохраняются»; разреженных пропусков нет — правило «переноси всё» выполнимо).
`MAX_ITEMS` остаётся членом enum (C использует его как границу диапазона —
`type-mapping.md`: «границы диапазона — отдельный `const val` или последний
член перечисления, если C его так и использует»; здесь — член).

`hotkey_mapping` → `data class HotkeyMapping` с тремя `var`-полями в порядке
C: `key: KeyType`, `modifiers: KeyModifierType`, `action: HotkeyAction`.
Значения по умолчанию — результат `memset(data, 0, ...)`: `KeyType.NONE`,
`KeyModifierType.NONE`, `HotkeyAction.ARROW_UP` (значение 0). C проверяет
«пустоту» маппинга по истинности `mapping->key` (`KEY_TYPE_NONE` = 0) — в
Kotlin: `mapping.key == KeyType.NONE` (зафиксировать в KDoc).

- **Альтернатива: `action: Int`** — отклонён: C-поле типизировано
  `hotkey_action`, enum даёт проверку границ в `hotkeyDefaultForAction`
  естественно; `Int` потребовал бы ручной проверки диапазона.

### D3. Static-состояние → `private object HotkeyConfigData`

C-`static struct { ... } data` — несколько связанных static-полей →
`private object` (`module-conventions.md`: «несколько связанных `static`-полей
→ `private object`»). Члены: `defaultMappings: Array<Array<HotkeyMapping>>`
(63 × 2, инициализация пустыми `HotkeyMapping()`), `mappings:
Array<HotkeyMapping>` (126), `numMappings: Int = 0`. C-присваивание
`data.mappings[n] = *mapping` (копия структуры) → в Kotlin присваивается
копия: `data.mappings[n] = mapping.copy()` — `data class` в массиве мутируется
только через присваивание элемента; `copy()` как API — ловушка (записать в
KDoc объекта). `initDefaults` обнуляет `defaultMappings` через
`memset`-эквивалент: пересоздание массива пустыми маппингами.

### D4. `key_combination_from_name` — выходной параметр → `data class KeyCombination`

C (`keys.h:114`): `int key_combination_from_name(const char *name, key_type
*key, key_modifier_type *modifiers)` — два выходных параметра →
`type-mapping.md`: «`T*` выходной параметр → возвращаемое значение; если
выходных несколько — `data class` результата». Заглушка `input/Keys.kt`
объявляет `data class KeyCombination(val key: KeyType, val modifiers:
KeyModifierType)` и `keyCombinationFromName(name: String): KeyCombination?`
(тело: null — значение нетронутой таблицы C: разбор не удался). Вызывающий
`addMapping` в `HotkeyConfig.kt`: `val combo = keyCombinationFromName(value)
?: return` → `HotkeyMapping(combo.key, combo.modifiers, action)`.

- **Альтернатива: два отдельных nullable-возврата или `out`-параметры** —
  отклонены: `type-mapping.md` прямо отображает несколько выходных параметров
  в `data class` результата; `vararg out` в Kotlin-стиле проекта не
  используется.

### D5. `loadFile`/`saveFile` — `RandomAccessFile?` и построчное чтение

C `load_file` (`:239–274`): `file_open(INI_FILENAME, "rt")` → `FILE *`;
цикл `fgets(line_buffer, MAX_LINE, fp)`; срезка хвостовых `\n`/`\r`;
`strchr(line, '=')`; `*equals = 0` (разделение на месте); сравнение с
`ini_keys`; миграция «build_clear_land»/«build_vacant_house». Kotlin:
`fileOpen(INI_FILENAME, "rt")` → `RandomAccessFile?` (null — ранний выход);
чтение — `bufferedReader().readLine()` в цикле (C-ограничение `MAX_LINE` =
100 байт на строку — расхождение: Kotlin читает строку любой длины;
зафиксировать в KDoc — `MAX_LINE` остаётся константой модуля, но в порту не
играет роли); разделение — `line.indexOf('=')` + `substring` (C мутирует
буфер на месте — Kotlin-`String` неизменяем, значение — `substring(0, eq)` /
`substring(eq + 1)`). `save_file` (`:286–299`): `fprintf(fp, "%s=%s\n", ...)`
→ интерполяция «"${iniKeys[action]}=${keyCombinationName(key, modifiers)}\n»
(`type-mapping.md`: «printf-форматирование → интерполяция Kotlin»).
`fileClose` — в обоих функциях. Порядок: `hotkeyConfigSave` сначала вызывает
`hotkeyInstallMapping`, затем пишет файл — как в C.

### D6. Заглушки зависимостей — три файла, минимальный состав

`stubs-and-markers.md`: «выпиши только те объявления, которые нужны твоему
модулю»; тело — значение нетронутого C-состояния:

- **`input/Keys.kt`** (новый пакет `input`): `KeyType` — полный плотный enum
  0–91 (модуль использует ~40 членов: буквы, цифры, F1–F12, стрелки, KP_*,
  `[`/`]`, `-`/`=`, Space, Enter, Home/End/PageUp/PageDown; enum плотный —
  дробление на `const val` не даёт выигрыша, а `KeyType` нужен и будущим
  портам `input/keys.c`, `input/keyboard.c`); `KeyModifierType` — 5 членов с
  битовыми значениями (C использует `KEY_MOD_NONE`/`CTRL`/`ALT`; битовая
  природа — для будущего `|`-комбинирования); `keyCombinationName(key,
  modifiers): String` — тело `""` (пустое имя — значение нетронутой таблицы
  C; последствие: сохранённый INI содержит пустые значения);
  `keyCombinationFromName(name): KeyCombination?` — тело null (D4).
  `key_combination_display_name` — не переносится.
- **`input/Hotkey.kt`**: `hotkeyInstallMapping(mappings: Array<HotkeyMapping>,
  numMappings: Int)` — тело: no-op (C перестраивает таблицу «клавиша →
  действие»; последствие: нажатия клавиш не разбираются hotkey-слоем до
  переноса `input/hotkey.c`). Параметр `Array<HotkeyMapping>` — C-массив +
  длина → `Array<T>` (`type-mapping.md`); длина передаётся отдельно, как в C
  (модуль вызывает с `data.mappings` и `data.numMappings` — массив может быть
  длиннее `numMappings`). Импорт `com.bsl90.exp.julius.core.HotkeyMapping` —
  C-include `core/hotkey_config.h` в `hotkey.h` ради тех же типов.
- **`game/System.kt`**: `systemKeyboardKeyForSymbol(name: String): KeyType` —
  тело `KeyType.NONE` (C ищет символ в таблице текущей раскладки; нетронутое
  состояние — таблица пуста → NONE; последствие: все `setLayoutMapping`
  `initDefaults` падают на `defaultKey` с логом). Импорт
  `com.bsl90.exp.julius.input.KeyType`.

Файлы-заглушки — домашние для будущих полных портов (прецедент `porting-063`,
D7: «дополняется на месте»).

- **Альтернатива: заглушки внутри `HotkeyConfig.kt`** — отклонена: правило
  одного C-модуля на файл; `keys.h`/`hotkey.h`/`system.h` — отдельные C-модули
  со своими `.done`-маркерами в очереди.

### D7. Структура файла и порядок объявлений

Порядок `HotkeyConfig.kt` (по `module-conventions.md`): KDoc файла-заголовка
(C-модули `core/hotkey_config.c` + `core/hotkey_config.h`; C-потребители —
4 файла, справочно) → константы `MAX_LINE`, `MAX_MAPPINGS`, `INI_FILENAME`,
`INI_KEYS` → типы `HotkeyAction`, `HotkeyMapping` → `private object
HotkeyConfigData` → private-хелперы в порядке `.c`: `setMapping` (`:89–101`),
`setLayoutMapping` (`:103–112`), `initDefaults` (`:114–181`), `loadDefaults`
(`:218–228`), `addMapping` (`:230–237`), `loadFile` (`:239–274`) → публичные
функции в порядке `.c`: `hotkeyForAction` (`:183–195`),
`hotkeyDefaultForAction` (`:197–203`), `hotkeyConfigClear` (`:205–208`),
`hotkeyConfigAddMapping` (`:210–216`), `hotkeyConfigLoad` (`:276–284`),
`hotkeyConfigSave` (`:286–299`). Private-хелперы группируются перед публичными
(конвенция: «private fun хелперы → публичные функции в порядке .c»), внутри
групп — порядок C.

### D8. Nullable-возвраты вместо C-нулей

`hotkey_for_action` возвращает `const hotkey_mapping *` (0 = не найден) →
`HotkeyMapping?` (null = не найден). `hotkey_default_for_action` — тот же
приём: null только при невалидном входе (`index` вне 0..1 или `action` вне
0..62), иначе маппинг (возможно пустой — `key == NONE`; C возвращает указатель
на ячейку массива, не проверяя её заполненность). `hotkeyForAction` возвращает
**ссылку на элемент массива** (C) — Kotlin возвращает сам объект `data class`;
мутируется ли вызывающим кодом маппинг на месте — вопрос будущего
`window/hotkey_config.c` (C-потребитель мутирует `data.mappings[action][index]`
своей копии через `*hotkey_default_for_action(...)` — присваивание, не
мутация полей; разрыва нет). Зафиксировать в KDoc обеих функций.

## Risks / Trade-offs

- [`hotkeyConfigLoad` всегда заканчивается дефолтами] `fileOpen` — заглушка
  (всегда null, porting-070): `loadFile` выходит на открытии → `numMappings
  == 0` → `loadDefaults()` → приемлемо: то же состояние «нет платформенного
  файлового слоя», что и в C без файла `julius-hotkeys.ini`; зафиксировано в
  KDoc; реальная загрузка — при переносе `platform/file_manager.c`.
- [Все layout-маппинги равны C-дефолтам] `systemKeyboardKeyForSymbol` —
  заглушка (всегда NONE): `setLayoutMapping` логирует и берёт `defaultKey` →
  приемлемо: значение нетронутой таблицы раскладки; поведение совпадает с C на
  раскладке без символов; реальная раскладка — при переносе `game/system.c`.
- [Строки INI не разбираются] `keyCombinationFromName` — заглушка (всегда
  null): даже при реальном файле `addMapping` не добавит ни одного маппинга →
  приемлемо: последствие заглушки `input/keys.c`; зафиксировано в KDoc.
- [Сохранённый INI с пустыми значениями] `keyCombinationName` — заглушка
  (всегда `""`): строки «arrow_up=\n» → приемлемо: то же состояние; при
  переносе `input/keys.c` формат не меняется (разделитель '=' и порядок
  полей зафиксированы спекой).
- [Hotkeys не устанавливаются] `hotkeyInstallMapping` — no-op: нажатия
  клавиш не разбираются → приемлемо: состояние «нет hotkey-слоя»; модуль
  компилируется и работает на дефолтах до переноса `input/hotkey.c`.
- [`MAX_LINE` не ограничивает длину строки] D5: C-буфер 100 байт обрезает
  длинную строку, Kotlin `readLine()` читает полностью → приемлемо: расхождение
  в сторону «не хуже»; зафиксировано в KDoc `loadFile`.
- [Копия вместо ссылки в `hotkeyForAction`] D8: C-потребители получают
  указатель на элемент массива и мутируют его на месте; Kotlin-возврат —
  объект `data class` (по ссылке, но `copy()` отвязывает) → приемлемо:
  единственный C-потребитель (`window/hotkey_config.c`) присваивает маппинг
  целиком, не мутирует поля; зафиксировано в KDoc.

## Migration Plan

Порядок тасок (последовательно, каждая сразу помечается `- [x]`):
проверки (маркер `hotkey_config.done`, состояние `HotkeyConfig.kt`,
зависимости) → заглушка `input/Keys.kt` → заглушка `input/Hotkey.kt` →
заглушка `game/System.kt` → создание `core/HotkeyConfig.kt` → `mvn compile` →
маркер `hotkey_config.done` → переименование задачи в
`core_hotkey_config_done.md`. Откат: удалить `HotkeyConfig.kt`, `Keys.kt`,
`Hotkey.kt`, `System.kt`, `hotkey_config.done`, вернуть имя файла задачи —
других правок нет (существующие файлы не меняются).