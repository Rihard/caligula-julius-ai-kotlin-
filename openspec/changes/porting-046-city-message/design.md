# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/message.c` (579 строк) + `city/message.h` (214 строк):**
- `message.h:6–16` — enum `message_category` (9 членов: 0–4, 8–11);
- `message.h:18–27` — enum `message_advisor` (8 членов: 0–7);
- `message.h:29–146` — enum `city_message_type` (116 членов: значения
  2–121, пропуски 51, 83, 113, 120);
- `message.h:148–156` — struct `city_message` (7 полей `int`: `sequence`,
  `message_type`, `year`, `month`, `param1`, `param2`, `is_read`);
- `message.h:158–212` — 28 объявлений публичных функций;
- `message.c:1–12` — `#include`: `city/message.h`, `core/encoding.h`,
  `core/file.h`, `core/lang.h`, `core/string.h`, `core/time.h`,
  `figure/formation.h`, `game/time.h`, `graphics/window.h`,
  `sound/effect.h`, `window/message_dialog.h` (`core/string.h` — включён,
  но функции не вызываются);
- `message.c:14–16` — `#define MAX_MESSAGES 1000`, `MAX_QUEUE 20`,
  `MAX_MESSAGE_CATEGORIES 20`;
- `message.c:18–50` — static-struct `data`: `messages[1000]`, `queue[20]`
  (литерал 20, не `MAX_QUEUE`), `consecutive_message_delay`,
  `next_message_sequence`, `total_messages`, `current_message_id`, вложенная
  struct `population_shown` (9 полей `pop500`–`pop25000`),
  `message_count[20]`, `message_delay[20]`,
  `last_sound_time[MESSAGE_CAT_RIOT_COLLAPSE+1]` (= 4), `problem_count`,
  `problem_index`, `problem_last_click_time`, `scroll_position`;
- `message.c:52` — `static int should_play_sound = 1`;
- `message.c:54–95` — `city_message_init_scenario` (полный сброс + вызов
  `city_message_init_problem_areas`), `city_message_init_problem_areas`;
- `message.c:97–149` — static-хелперы: `new_message_id` (первый слот с
  `message_type = 0`, иначе −1), `has_video` (`video.text` null → 0; иначе
  `encoding_to_utf8` в буфер `FILE_NAME_MAX` + `file_exists(...,
  MAY_BE_LOCALIZED)`), `enqueue_message` (первый пустой слот очереди),
  `play_sound` (`urgent == 1` → FANFARE_URGENT, иначе FANFARE),
  `show_message_popup` (`consecutive_message_delay = 5`, `is_read = 1`,
  звук без видео, `window_message_dialog_show_city_message(text_id, year,
  month, param1, param2, advisor, 1)`);
- `message.c:151–164` — `city_message_disable_sound_for_next_message`,
  `city_message_apply_sound_interval` (окно 15000 мс);
- `message.c:166–229` — публикация: `city_message_post` (id → −1 → возврат;
  `total_messages++`; `current_message_id = id`; `sequence =
  next_message_sequence++`; DISASTER/INVASION → `problem_count = 1` +
  `window_invalidate`; ветвление popup/очередь/звук; сброс
  `should_play_sound = 1`), `city_message_post_with_popup_delay` (задержка
  12, `message_count[category]++`), `city_message_post_with_message_delay`
  (баг оригинала: FISHING_BLOCKED/NO_WORKING_DOCK — ручной отсчёт через
  `message_count`, остальные — через `message_delay`);
- `message.c:231–290` — `city_message_process_queue` (decrement
  `consecutive_message_delay`; поиск по sequence циклом `i < 999` с ранним
  `return` на пустом слоте), `city_message_sort_and_compact` (пузырьковая
  сортировка по убыванию `sequence`, пустые слоты вниз; пересчёт
  `total_messages`);
- `message.c:292–346` — `city_message_get_text_id` (`> 50` → +199, иначе
  +99), `city_message_get_advisor` (switch: 7 MILITARY, 9 IMPERIAL, 4 LABOR,
  2 POPULATION, 3 HEALTH, 2 RELIGION, default NONE);
- `message.c:348–392` — счётчики категорий (reset/increase/get),
  `city_message_decrease_delays`, `city_message_mark_population_shown`
  (switch по 9 порогам → поле флага; default → 0);
- `message.c:394–423` — `city_message_get` (`const city_message *` —
  указатель на элемент массива), `city_message_set_current` (возврат
  присвоенного значения), `city_message_mark_read`, `city_message_delete`
  (обнуление + сортировка), `city_message_count`,
  `city_message_problem_area_count`;
- `message.c:425–494` — static-хелпер `has_problem_area` (DISASTER → 1;
  INVASION → `formation_grid_offset_for_invasion(param1)`, иначе проверка
  «следующий месяц»), `city_message_next_problem_area_grid_offset` (окно
  кликов 3000 мс; два цикла `i < 999`; ротация `problem_index`; offset =
  `param2` или grid offset формации для INVASION);
- `message.c:496–509` — скролл (clear/position/set);
- `message.c:511–579` — `city_message_save_state`/`city_message_load_state`
  (5 буферов: `messages` — 16 байт на сообщение: i32+i16+i16+i16+i16+u8+u8+
  i16-выравнивание; `extra` — 3 × i32; `counts`/`delays` — по 20 × i32;
  `population` — u8 0 + 9 × u8).

**Зависимости — что уже есть (проверено поиском по `src/main/kotlin`):**
- `timeGetMillis` — `core/Time.kt:26` (существующая заглушка, возврат 0);
- `gameTimeMonth`/`gameTimeYear` — `game/Time.kt:48,66` (существующие
  заглушки, возврат 0);
- `soundEffectPlay` — `sound/Effect.kt:36` (существующая заглушка, no-op);
- `windowInvalidate` — `graphics/Window.kt:22` (существующая заглушка,
  no-op);
- `Buffer` (`writeI32`, `writeI16`, `writeU8`, `readI32`, `readI16`,
  `readU8`, `skip`) — `core/Buffer.kt:29,101,56,40,181,136,221` (существующая
  заглушка; известный дефект `checkSize` — многострочный обмен не заработает
  до переноса `core/buffer.c`, пометка в KDoc обязательна).

**Зависимостей, которых нет (8 заглушек в 8 файлах):**
- `encoding_to_utf8` (`core/encoding.h:63`; `core/encoding.c:919–934` — при
  отсутствии таблицы кодировок ветка `*output = 0`) → новый `core/Encoding.kt`;
- `file_exists` + `FILE_NAME_MAX` (`core/file.h:71,19`; `core/file.c:78–81`
  — `NULL != dir_get_file(filename, localizable)`) → новый `core/FileObj.kt`
  (имя по правилу module-conventions: `file.c` → `FileObj`, `File` занят
  `java.io.File`);
- `MAY_BE_LOCALIZED` (`core/dir.h:11`) → `core/Io.kt` (рядом с существующей
  `NOT_LOCALIZED` — прецедент: dir.h-константы живут у io-заглушки);
- `lang_get_message` + типы (`core/lang.h:98`; `core/lang.c:191–194` —
  `&data.message_entries[id]`; struct `lang_message` — 12 полей,
  `lang_message_string` — `text`/`x`/`y`; enum `lang_message_type` — 8
  плотных членов 0–7) → новый `core/Lang.kt`;
- `formation_grid_offset_for_invasion` (`figure/formation.h:148`;
  `figure/formation.c:171–183` — поиск формации по `invasion_sequence`,
  возврат `map_grid_offset(x_home, y_home)`) → `figure/Formation.kt`;
- `window_is` + `WINDOW_CITY` (`graphics/window.h:107,28`;
  `graphics/window.c:68–71` — `data.current_window->id == id`; `WINDOW_CITY`
  = 17 — 18-й член enum `window_id`) → `graphics/Window.kt`;
- `window_message_dialog_show_city_message` (`window/message_dialog.h:33–34`;
  `window/message_dialog.c:647–652` — `set_city_message` +
  `window_message_dialog_show`) → новый `window/MessageDialog.kt`;
- `SOUND_EFFECT_FANFARE = 6`, `SOUND_EFFECT_FANFARE_URGENT = 7`
  (`sound/effect.h:10–11`) → `sound/Effect.kt`.

**Существующее состояние `city/Message.kt`:** файл — заглушка (KDoc файла:
«Сообщения города — файл-заглушка модуля `city/message.c` (+
`city/message.h`)»): 53 константы (`MESSAGE_CAT_FIRE`, `MESSAGE_CAT_COLLAPSE`,
`MESSAGE_CAT_WORKERS_NEEDED`, `MESSAGE_FIRE`, `MESSAGE_POPULATION_*` и др.) и
6 функций-заглушек — `cityMessagePost` (no-op),
`cityMessageDisableSoundForNextMessage` (no-op),
`cityMessageMarkPopulationShown` (возврат 1),
`cityMessageApplySoundInterval` (no-op), `cityMessagePostWithPopupDelay`
(no-op), `cityMessagePostWithMessageDelay` (no-op). Остальные 22 публичных
функции и 6 static-хелперов отсутствуют. Маркер
`original/src/city/message.done` отсутствует.

**Потребители:** Kotlin-потребители существующих заглушек — 10 файлов:
`building/Granary.kt:868–869`, `building/Destruction.kt:327`,
`building/HousePopulation.kt:336–361`, `building/Maintenance.kt:258–280,490`,
`building/Figure.kt:802,865`, `city/Emperor.kt` (11 вызовов),
`city/Festival.kt:192–194`, `city/Gods.kt` (24 вызова), `city/Health.kt:96–102`,
`city/Labor.kt:527`; имена функций и констант сохраняются, правок не требуют.
C-потребители (не портированы) — 38 файлов (перечень в proposal.md).

## Goals / Non-Goals

**Goals:**
- Точный перенос `city/message.c` + `city/message.h` в один файл
  `city/Message.kt`: 133 константы, `CityMessage`, `MessageData`,
  `shouldPlaySound`, 28 публичных функций и 6 static-хелперов — в C-порядке;
- дословное сохранение C-логики и C-quirk'ов (циклы по 999 с ранним
  `return`, баг задержек fishing/no-working-dock, `lastSoundTime` размером 4,
  возврат `cityMessageSetCurrent`, раскладка сейва) с пометками в KDoc;
- 8 заглушек зависимостей в файлах-владельцах (правило «один C-модуль — один
  `.kt`-файл»);
- `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реализация C-потребителей (38 файлов `building/`, `city/`, `empire/`,
  `figuretype/`, `game/`, `scenario/`, `widget/`, `window/`) — не
  портированы;
- Перенос `core/lang.c`, `core/encoding.c`, `core/file.c`, `core/buffer.c`,
  `graphics/window.c`, `window/message_dialog.c`, `sound/effect.c`,
  `figure/formation.c` — зависимости остаются заглушками;
- Правки 10 Kotlin-потребителей — имена функций и констант сохраняются;
- Полный enum `window_id` и полный struct `lang_message` — минимальные
  порты по нужным объявлениям.

## Decisions

### D1: `Message.kt` — переписываемый файл, имена сохраняются

`city/Message.kt` существует и помечен заглушкой (правило задачи 2:
«перепиши»). Файл переписывается по скиллу `convert-c-to-kotlin`: KDoc
файла-заголовка → константы → типы → статическое состояние → функции в
C-порядке. Существующие 6 функций-заглушек заменяются реальными реализациями
под теми же именами — их вызывают 10 Kotlin-потребителей
(`Granary.kt`, `Destruction.kt`, `HousePopulation.kt`, `Maintenance.kt`,
`Figure.kt`, `Emperor.kt`, `Festival.kt`, `Gods.kt`, `Health.kt`,
`Labor.kt`), поэтому переименование потребовало бы правок чужих файлов.
Существующие 53 константы сохраняют имена и значения; к ним добавляются
оставшиеся 80 (итого 133). Альтернатива — удалить файл и создать заново:
отклонена — лишний diff без выгоды.

### D2: Порядок объявлений — точный C-порядок `message.c`

KDoc файла-заголовка → константы (`MAX_MESSAGES`, `MAX_QUEUE`,
`MAX_MESSAGE_CATEGORIES`, затем 133 `MESSAGE_*`/`MESSAGE_CAT_*`/
`MESSAGE_ADVISOR_*`) → `data class CityMessage` → `private object
MessageData` → `private var shouldPlaySound` → функции в C-порядке
`message.c:54–579` (static-хелпер на своём месте в C-порядке — прецедент D2
change 042/044/045): `cityMessageInitScenario`, `cityMessageInitProblemAreas`,
`newMessageId` (private), `hasVideo` (private), `enqueueMessage` (private),
`playSound` (private), `showMessagePopup` (private),
`cityMessageDisableSoundForNextMessage`, `cityMessageApplySoundInterval`,
`cityMessagePost`, `cityMessagePostWithPopupDelay`,
`cityMessagePostWithMessageDelay`, `cityMessageProcessQueue`,
`cityMessageSortAndCompact`, `cityMessageGetTextId`, `cityMessageGetAdvisor`,
`cityMessageResetCategoryCount`, `cityMessageIncreaseCategoryCount`,
`cityMessageGetCategoryCount`, `cityMessageDecreaseDelays`,
`cityMessageMarkPopulationShown`, `cityMessageGet`, `cityMessageSetCurrent`,
`cityMessageMarkRead`, `cityMessageDelete`, `cityMessageCount`,
`cityMessageProblemAreaCount`, `hasProblemArea` (private),
`cityMessageNextProblemAreaGridOffset`, `cityMessageClearScroll`,
`cityMessageScrollPosition`, `cityMessageSetScrollPosition`,
`cityMessageSaveState`, `cityMessageLoadState`.

### D3: Статическое состояние — `private object MessageData` + `private var`

C-`static struct { ... } data` (`message.c:18–50`) — несколько связанных
static-полей → `private object MessageData` (прецедент: `ConstructionData`
в `building/Construction.kt:254`, `StorageData` в `building/Storage.kt:94`):
`messages: Array<CityMessage>` (1000 элементов), `queue: IntArray(20)` (C —
литерал `queue[20]`, не `MAX_QUEUE`; значение то же),
`consecutiveMessageDelay`, `nextMessageSequence`, `totalMessages`,
`currentMessageId`, `populationShown` (вложенный holder — 9 `var: Int`
флагов `pop500`–`pop25000`, порт C-struct `population_shown`),
`messageCount: IntArray(20)`, `messageDelay: IntArray(20)`,
`lastSoundTime: IntArray(MESSAGE_CAT_RIOT_COLLAPSE + 1)` (= 4 — размер как
в C, не 20; см. D6.4), `problemCount`, `problemIndex`,
`problemLastClickTime`, `scrollPosition`. Одиночный static-скаляр
`should_play_sound` (`message.c:52`) — файловый `private var
shouldPlaySound = 1` (правило module-conventions: «один static-скаляр →
файловый private var»).

### D4: `CityMessage` и ссылочная семантика `cityMessageGet`

Struct `city_message` (`message.h:148–156`) → `data class CityMessage` с 7
полями `var: Int = 0` в C-порядке (`sequence`, `messageType`, `year`,
`month`, `param1`, `param2`, `isRead`). `city_message_get` (`message.c:394–397`)
возвращает `const city_message *` — указатель на элемент глобального массива
→ тот же `var`-объект `data class` (type-mapping: «`struct*` на элемент
глобального массива — тот же `var`-объект»): `cityMessageGet(messageId)`
возвращает `MessageData.messages[messageId]` без копии; мутации результата
видны через массив. Тот же паттерн — `hasProblemArea(msg: CityMessage, ...)`:
C-указатель на элемент → ссылка на объект. Предупреждение о `copy()` (ловушка
для `data class` в глобальном массиве) — в KDoc класса.

### D5: Три enum из `message.h` → `const val`, параметры — `Int`

`message_category` (9 членов), `message_advisor` (8 членов) и
`city_message_type` (116 разреженных членов) переносятся как top-level
`const val` (133 константы), а сигнатуры функций модуля принимают `Int` для
`category`/`messageType`/`advisor`. Обоснование:
1. **Совместимость потребителей:** `Maintenance.kt:258,278` вызывает
   `cityMessageApplySoundInterval(MESSAGE_CAT_COLLAPSE)` и
   `cityMessagePostWithPopupDelay(MESSAGE_CAT_COLLAPSE, ...)`,
   `Labor.kt:527` — `cityMessagePostWithMessageDelay(MESSAGE_CAT_WORKERS_NEEDED,
   0, MESSAGE_WORKERS_NEEDED, 6)`, остальные 8 потребителей —
   `cityMessagePost(1, MESSAGE_X, 0, 0)`. Члены `enum class` не существуют
   как top-level имена — при enum-параметре правки потребовались бы в 10
   чужих файлах (правило задачи: таска = один файл);
2. **C-структура:** поле `message_type` struct `city_message` — `int`, не
   `city_message_type`; `city_message_post` принимает `int message_type`;
3. **Разреженность:** `city_message_type` — 116 членов с пропусками
   (51, 83, 113, 120) — правило type-mapping «разреженные перечисления →
   `const val`»;
4. **Прецедент файла:** существующие 53 константы уже `const val` в формате
   «`MESSAGE_X = N` — член C-enum» (добавлены changes 031–044 под
   потребителей).
Альтернатива — `enum class MessageCategory`/`MessageAdvisor`/`CityMessageType`
+ правки 10 потребителей: отклонена — нарушает правило «таска затрагивает
один файл» и прецедент 044/045 («потребители не требуют правок»).
`LangMessageType` (зависимость, `core/Lang.kt`) — наоборот, `enum class` с
`value` + `fromValue`: плотный enum (8 членов 0–7), свой файл-заглушка,
потребителей у него нет.

### D6: C-quirk'и — дословно с пометками в KDoc

1. **Циклы по 999 с ранним `return`** (`message.c:249–257`, `453`, `472`):
   `cityMessageProcessQueue` и `cityMessageNextProblemAreaGridOffset`
   проходят `i < 999` (не `MAX_MESSAGES`), и в `processQueue` пустой слот
   (`messageType = 0`) прерывает поиск ранним `return` (не `break`) —
   сообщение за пустым слотом не находится; переносится дословно, quirk'и —
   в KDoc;
2. **Баг задержек fishing/no-working-dock** (`message.c:214–222`): категории
   `MESSAGE_CAT_FISHING_BLOCKED`/`MESSAGE_CAT_NO_WORKING_DOCK` хранят задержку
   в `message_count` с ручным отсчётом (при `> 0` — decrement без
   публикации), остальные категории — в `message_delay`; комментарий C-
   исходника («bug in the original game») сохраняется в KDoc;
3. **`cityMessageSetCurrent` возвращает присвоенное значение**
   (`message.c:399–402` — `return data.current_message_id = message_id`):
   Kotlin-порт возвращает `messageId` после записи;
4. **`lastSoundTime` размером 4 при категориях до 11** (`message.c:43`):
   массив `last_sound_time[MESSAGE_CAT_RIOT_COLLAPSE+1]` = 4 элемента, а
   `city_message_apply_sound_interval` индексирует его по `category` (до 11)
   — в C при категориях > 3 это выход за границы (UB); фактически вызывают
   только категории FIRE (1) и COLLAPSE (2) из `building/maintenance.c`.
   Порт сохраняет размер 4 (`IntArray(MESSAGE_CAT_RIOT_COLLAPSE + 1)`);
   отличие: Kotlin-`IntArray` бросит исключение вместо UB — quirk и
   последствие фиксируются в KDoc;
5. **`cityMessageGetTextId`** (`message.c:292–299`): `> 50` → +199, иначе
   +99 — дословно;
6. **Пузырьковая сортировка** (`message.c:263–290`): вложенные циклы
   `MAX_MESSAGES × (MAX_MESSAGES − 1)`, сравнение по убыванию `sequence`,
   пустые слоты опускаются; «оптимизация» до `sortedWith` не делается —
   границы и порядок C сохраняются;
7. **`queue[20]` — литерал** (`message.c:21`): C объявляет массив литералом
   20, не `MAX_QUEUE` (значение то же) — `IntArray(MAX_QUEUE)` с пометкой в
   KDoc;
8. **Раскладка сейва** (`message.c:511–579`): 16 байт на сообщение
   (i32+i16+i16+i16+i16+u8+u8+i16-выравнивание), 3 × i32 в `extra`, по
   20 × i32 в `counts`/`delays`, 10 байт в `population` (u8 0 + 9 флагов);
   `bufferSkip(2)`/`bufferSkip(1)` при загрузке; в KDoc — пометка о дефекте
   `Buffer` (`checkSize` затеняет свойство `size` — многострочный обмен не
   заработает до переноса `core/buffer.c`; правило type-mapping/stubs).

### D7: Заглушки зависимостей — 8 заглушек в 8 файлах

Правило stubs-and-markers «порядок, если зависимость нужна, а её нет»:
открыть C-заголовок, выписать только нужные объявления, заглушка возвращает
значение нетронутого C-состояния. Файлы:
1. `core/Encoding.kt` (новый) — `encodingToUtf8(input: ByteArray?, output:
   ByteArray, outputLength: Int, decompose: Int)`: C (`core/encoding.c:919–934`)
   при отсутствии таблицы кодировок пишет `*output = 0` (пустая строка);
   заглушка пишет нулевой байт в `output[0]`. `input` — `const uint8_t*`
   (NULL-проверка у вызывающего — `hasVideo`), `output` — буфер-запись →
   `ByteArray` (type-mapping);
2. `core/FileObj.kt` (новый) — `FILE_NAME_MAX = 300` (`core/file.h:19`) и
   `fileExists(filename: ByteArray, localizable: Int): Int` (C:
   `NULL != dir_get_file(...)`; заглушка — 0). Параметр — `ByteArray`, не
   `String`: единственный вызов передаёт буфер `video_file[FILE_NAME_MAX]`
   (результат `encodingToUtf8`) — «буфер строки → ByteArray»
   (type-mapping); расхождение с `ioReadFileIntoBuffer(filepath: String)`
   (`core/Io.kt:28`) зафиксировано в KDoc;
3. `core/Io.kt` — константа `MAY_BE_LOCALIZED = 1` (`core/dir.h:11`) рядом с
   существующей `NOT_LOCALIZED` (прецедент файла: dir.h-константы живут у
   io-заглушки, домашнего `core/Dir.kt` нет);
4. `core/Lang.kt` (новый) — `enum class LangMessageType(val value: Int)`
   (8 плотных членов + `fromValue`), `data class LangMessageString(var text:
   ByteArray? = null)` (порт `lang_message_string`; `text` — `uint8_t*` с
   NULL-проверкой → nullable), `data class LangMessage(var messageType:
   LangMessageType = LangMessageType.GENERAL, var urgent: Int = 0, var
   video: LangMessageString = LangMessageString())` — **минимальный порт**:
   только 3 поля, которые читает `message.c` (`message_type`, `urgent`,
   `video.text`); остальные поля C-struct (`type`, `x`, `y`,
   `width_blocks`, `height_blocks`, `image`, `title`, `subtitle`, `content`)
   — в KDoc как добавляемые при переносе `core/lang.c`; `langGetMessage(id):
   LangMessage` — C возвращает `&data.message_entries[id]`, заглушка —
   дефолтный `LangMessage()`;
5. `figure/Formation.kt` — `formationGridOffsetForInvasion(invasionSequence:
   Int): Int` (C: `figure/formation.c:171–183` — поиск формации по
   `invasion_sequence`, возврат `mapGridOffset(xHome, yHome)`; заглушка — 0);
6. `graphics/Window.kt` — `WINDOW_CITY = 17` (18-й член enum `window_id`,
   `graphics/window.h:28`; полный enum не портируется — только нужное
   значение, формат «член C-enum» по прецеденту `SOUND_EFFECT_EXPLOSION` в
   том же пакете) и `windowIs(id: Int): Int` (C:
   `data.current_window->id == id`; заглушка — 0);
7. `window/MessageDialog.kt` (новый) — `windowMessageDialogShowCityMessage
   (textId: Int, year: Int, month: Int, param1: Int, param2: Int,
   messageAdvisor: Int, usePopup: Int)` (C: `message_dialog.c:647–652` —
   `set_city_message` + `window_message_dialog_show`; заглушка — пустое
   тело);
8. `sound/Effect.kt` — `SOUND_EFFECT_FANFARE = 6`,
   `SOUND_EFFECT_FANFARE_URGENT = 7` (члены C-enum `sound_effect`,
   `sound/effect.h:10–11`).

**Последствия заглушек для модуля (в KDoc файла-заголовка):** `windowIs` → 0
— сообщение с `usePopup = 1` всегда уходит в очередь (показ — только из
`cityMessageProcessQueue`, который вызывают оконные модули — не
портированы); `langGetMessage` → дефолтный `LangMessage` (`messageType =
GENERAL`, `urgent = 0`, `video.text = null`) — `hasVideo` всегда 0 (звук без
видео), urgent-фанфары не выбираются, `problemCount` не выставляется из
`cityMessagePost`; `timeGetMillis` → 0 — звуковой интервал категорий и
3-секундное окно кликов работают по нулевым меткам; `fileExists` → 0 и
`encodingToUtf8` → пустая строка — ветка видео мертва; `Buffer` — заглушка
(раскладка сейва пишется, но не сохраняется до переноса `core/buffer.c`).

### D8: Имя `core/FileObj.kt` — правило исключений именования

`file.c` в PascalCase даёт `File` — конфликт с `java.io.File` и
`kotlin.io.File`. Правило module-conventions: «подбери свободное имя с
суффиксом и запиши в KDoc файла, какому C-модулю он соответствует: `file.c`
→ `FileObj`» — имя взято прямо из примера правила. Альтернатива — положить
`fileExists` в существующий `core/Io.kt`: отклонена — `io.c` и `file.c` —
разные C-модули (правило «один C-модуль — один `.kt`-файл»).

## Risks / Trade-offs

- [Переписывание `Message.kt` (D1)] → риск потерять имена 6 существующих
  функций или 53 констант (потребители — 10 файлов); снимается сохранением
  имён и проверкой компиляции.
- [Enum-параметры вместо `Int` (D5)] → риск «улучшить» до `enum class` и
  сломать 10 потребителей; снимается правилом D5 и построчной сверкой
  сигнатур с `message.h`.
- [Циклы по 999 с ранним `return` (D6.1)] → риск «починить» до `MAX_MESSAGES`
  и `break`; переносится дословно, quirk'и — в KDoc.
- [Баг fishing/no-working-dock (D6.2)] → риск «починить» задержку через
  `message_delay`; переносится дословно, баг — в KDoc.
- [Ссылочная семантика `cityMessageGet` (D4)] → риск вернуть копию
  `CityMessage(...)`; снимается построчной сверкой с `message.c:394–397`.
- [Раскладка сейва (D6.8)] → риск перепутать порядок/размеры полей;
  снимается построчной сверкой с `message.c:513–578` и пометкой о дефекте
  `Buffer` в KDoc.
- [Заглушки зависимостей → нулевые значения (D7)] → последствие принято:
  popup всегда через очередь, `hasVideo` = 0, `problemCount` не выставляется
  из `cityMessagePost`, звуковые интервалы по нулевым меткам — зафиксировано
  в KDoc файла-заголовка.
- [Откат] → тривиален: `git checkout` `city/Message.kt` + 8 файлов
  зависимостей + удаление маркера `original/src/city/message.done`.

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/message.done`
   отсутствует; состояние `city/Message.kt` зафиксировано (заглушка —
   стратегия «переписать», D1).
2. Проверка зависимостей (read-only): существующие — `core/Time.kt`,
   `game/Time.kt`, `sound/Effect.kt`, `graphics/Window.kt`, `core/Buffer.kt`;
   отсутствующие — 8 заглушек (D7). Ожидаемо: всё зафиксировано, список
   `#include` `message.c` сверен с фактическими зависимостями.
3. Заглушки зависимостей (8 тасок, по одной на файл): `core/Encoding.kt`,
   `core/FileObj.kt`, `core/Io.kt`, `core/Lang.kt`, `figure/Formation.kt`,
   `graphics/Window.kt`, `window/MessageDialog.kt`, `sound/Effect.kt`.
4. `city/Message.kt`: полный перенос `message.c` + `message.h` (D1–D6).
5. `mvn compile` до зелёной сборки.
6. Маркер `original/src/city/message.done`.
7. После выполнения — архивация change (`openspec archive`).

Откат: `git checkout` затронутых файлов + удаление маркера.

## Open Questions

Нет.