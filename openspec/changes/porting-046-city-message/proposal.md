# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/message.c` (+ `city/message.h`) — система сообщений
города: журнал на 1000 сообщений (`MAX_MESSAGES`), очередь на 20
(`MAX_QUEUE`), публикация с всплывающим окном / очередью / звуком
(`city_message_post`, `show_message_popup`, `play_sound`), задержки по
категориям (`message_delay`, `message_count` — с багом оригинала для
fishing/no-working-dock), сортировка и компактизация журнала
(`city_message_sort_and_compact`), области проблем (катастрофы/вторжения —
`city_message_next_problem_area_grid_offset`), позиция скролла и
сериализация (`city_message_save_state`/`load_state`). 579 строк C-кода +
214 строк заголовка (3 enum: `message_category` — 9 членов,
`message_advisor` — 8 членов, `city_message_type` — 116 членов; struct
`city_message` — 7 полей; 28 публичных функций + 6 static-хелперов).

Kotlin-файл `city/Message.kt` **существует, но является заглушкой** (KDoc
файла: «Сообщения города — файл-заглушка модуля `city/message.c` (+
`city/message.h`)»): перенесены 53 константы (`MESSAGE_CAT_*`,
`MESSAGE_*`) и 6 функций-заглушек (`cityMessagePost`,
`cityMessageDisableSoundForNextMessage`, `cityMessageMarkPopulationShown`,
`cityMessageApplySoundInterval`, `cityMessagePostWithPopupDelay`,
`cityMessagePostWithMessageDelay` — все no-op / возврат 1). Остальные 22
публичных функции и 6 static-хелперов отсутствуют. Маркера
`original/src/city/message.done` нет. По правилу задачи 2 (KDoc — заглушка)
файл **переписывается** реальной реализацией.

## What Changes

- `src/main/kotlin/com/bsl90/exp/julius/city/Message.kt` — **переписываемый
  файл** (сейчас заглушка): полный перенос `city/message.c` + `city/message.h`
  по скиллу `convert-c-to-kotlin`:
  - 133 константы: 9 `MESSAGE_CAT_*` (enum `message_category`), 8
    `MESSAGE_ADVISOR_*` (enum `message_advisor`), 116 `MESSAGE_*` (enum
    `city_message_type`, значения 2–121 с пропусками 51, 83, 113, 120) —
    `const val` (разреженные enum'ы + совместимость потребителей, D5);
  - `data class CityMessage` (порт struct `city_message`: `sequence`,
    `messageType`, `year`, `month`, `param1`, `param2`, `isRead`);
  - `private object MessageData` (порт static-struct `data`: `messages`,
    `queue`, `consecutiveMessageDelay`, `nextMessageSequence`,
    `totalMessages`, `currentMessageId`, `populationShown`, `messageCount`,
    `messageDelay`, `lastSoundTime`, `problemCount`, `problemIndex`,
    `problemLastClickTime`, `scrollPosition`) + `private var shouldPlaySound`
    (static-скаляр);
  - 28 публичных top-level `fun` + 6 `private fun` static-хелперов
    (`newMessageId`, `hasVideo`, `enqueueMessage`, `playSound`,
    `showMessagePopup`, `hasProblemArea`) в C-порядке;
  - C-quirk'и дословно с пометками в KDoc: циклы по 999 (не 1000) с ранним
    `return` в `cityMessageProcessQueue`/`cityMessageNextProblemAreaGridOffset`,
    баг задержек fishing/no-working-dock через `messageCount`, массив
    `lastSoundTime` размером 4 при категориях до 11, возврат
    `cityMessageSetCurrent`, `cityMessageGetTextId` (+199/+99),
    пузырьковая сортировка, раскладка сейва 16 байт на сообщение;
  - KDoc на русском у каждой функции, класса и константы.
- Заглушки зависимостей — **8 заглушек в 8 файлах** (4 новых файла + 4
  существующих): `encodingToUtf8` (`core/Encoding.kt`, новый), `fileExists` +
  `FILE_NAME_MAX` (`core/FileObj.kt`, новый), `MAY_BE_LOCALIZED`
  (`core/Io.kt`), `langGetMessage` + `LangMessageType`/`LangMessageString`/
  `LangMessage` (`core/Lang.kt`, новый), `formationGridOffsetForInvasion`
  (`figure/Formation.kt`), `windowIs` + `WINDOW_CITY` (`graphics/Window.kt`),
  `windowMessageDialogShowCityMessage` (`window/MessageDialog.kt`, новый),
  `SOUND_EFFECT_FANFARE`/`SOUND_EFFECT_FANFARE_URGENT` (`sound/Effect.kt`).
  Существующие без заглушек: `timeGetMillis` (`core/Time.kt`),
  `gameTimeYear`/`gameTimeMonth` (`game/Time.kt`), `soundEffectPlay`
  (`sound/Effect.kt`), `windowInvalidate` (`graphics/Window.kt`), `Buffer`
  (`core/Buffer.kt`).
- Маркер `original/src/city/message.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-046-city-message`: модуль сообщений города — журнал на 1000
  сообщений с очередью на 20, публикация (всплывающее окно / очередь / звук),
  задержки по категориям (с багом оригинала для fishing/no-working-dock),
  сортировка и компактизация, advisor-маппинг, области проблем
  (катастрофы/вторжения), пороги населения, скролл, сериализация.

### Modified Capabilities

Нет — зависимости модуля (`timeGetMillis`, `gameTimeYear`/`gameTimeMonth`,
`soundEffectPlay`, `windowInvalidate`, `Buffer`) уже существуют и не меняются;
новые заглушки зависимостей описаны внутри спеки модуля (прецедент change
044: зависимости описаны внутри спеки модуля).

## Impact

- **Переписываемый код:** `city/Message.kt` (заглушка → полный перенос).
- **Заглушки зависимостей (8 файлов):**
  - `core/Encoding.kt` (новый) — `encodingToUtf8` (`core/encoding.h:63`);
  - `core/FileObj.kt` (новый) — `FILE_NAME_MAX = 300` (`core/file.h:19`),
    `fileExists` (`core/file.h:71`);
  - `core/Io.kt` — константа `MAY_BE_LOCALIZED = 1` (`core/dir.h:11`, рядом
    с существующей `NOT_LOCALIZED`);
  - `core/Lang.kt` (новый) — `LangMessageType` (8 членов, `core/lang.h:24–33`),
    `LangMessageString`, `LangMessage` (минимальный порт), `langGetMessage`
    (`core/lang.h:98`);
  - `figure/Formation.kt` — `formationGridOffsetForInvasion`
    (`figure/formation.h:148`);
  - `graphics/Window.kt` — `WINDOW_CITY = 17` (`graphics/window.h:28`),
    `windowIs` (`graphics/window.h:107`);
  - `window/MessageDialog.kt` (новый) — `windowMessageDialogShowCityMessage`
    (`window/message_dialog.h:33–34`);
  - `sound/Effect.kt` — `SOUND_EFFECT_FANFARE = 6`,
    `SOUND_EFFECT_FANFARE_URGENT = 7` (`sound/effect.h:10–11`).
- **Последствие заглушек для модуля:** `windowIs` → 0 — сообщение с
  `usePopup = 1` всегда уходит в очередь (всплывающее окно показывается только
  из `cityMessageProcessQueue`, который вызывают оконные модули — не
  портированы); `langGetMessage` → дефолтный `LangMessage` (`messageType =
  GENERAL`, `urgent = 0`, `video.text = null`) — `hasVideo` всегда 0 (звук
  без видео), `urgent`-фанфары не выбираются, `problemCount` не выставляется
  из `cityMessagePost`; `timeGetMillis` → 0 — звуковой интервал категорий и
  3-секундное окно кликов по области проблем работают по нулевым меткам.
  Зафиксировано в KDoc модуля.
- **Kotlin-потребители существующих заглушек (не требуют правок):**
  `building/Granary.kt:868–869`, `building/Destruction.kt:327`,
  `building/HousePopulation.kt:336–361`, `building/Maintenance.kt:258–280,490`,
  `building/Figure.kt:802,865`, `city/Emperor.kt` (11 вызовов),
  `city/Festival.kt:192–194`, `city/Gods.kt` (24 вызова),
  `city/Health.kt:96–102`, `city/Labor.kt:527` — имена 6 функций и 53
  констант сохраняются. Семантика меняется с «no-op» на реальную: сообщения
  публикуются в журнал, флаги порогов населения запоминаются, звуковые
  интервалы категорий настраиваются.
- **Оригинальные исходники:** только маркер `original/src/city/message.done`.
- **C-потребители (не портированы):** 38 файлов — `building/destruction.c`,
  `building/figure.c`, `building/granary.c`, `building/house_population.c`,
  `building/maintenance.c`, `city/emperor.c`, `city/festival.c`,
  `city/gods.c`, `city/health.c`, `city/labor.c`, `city/migration.c`,
  `city/military.c`, `city/sentiment.c`, `city/victory.c`, `empire/city.c`,
  `figure/formation_enemy.c`, `figuretype/crime.c`, `figuretype/trader.c`,
  `figuretype/water.c`, `game/file.c`, `game/file_editor.c`, `game/file_io.c`,
  `game/tick.c`, `game/tutorial.c`, `scenario/demand_change.c`,
  `scenario/distant_battle.c`, `scenario/earthquake.c`,
  `scenario/emperor_change.c`, `scenario/empire.c`,
  `scenario/gladiator_revolt.c`, `scenario/invasion.c`,
  `scenario/price_change.c`, `scenario/random_event.c`, `scenario/request.c`,
  `widget/sidebar/city.c`, `window/city.c`, `window/message_dialog.c`,
  `window/message_list.c` — имена функций сохраняются, правок не требуют.