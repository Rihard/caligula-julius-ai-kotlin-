# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/message.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Message.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация:
  чтение KDoc файла выполнено, состояние зафиксировано (ожидаемо: заглушка —
  KDoc файла «файл-заглушка модуля `city/message.c` (+ `city/message.h`)»,
  53 константы `MESSAGE_CAT_*`/`MESSAGE_*` и 6 функций-заглушек
  `cityMessagePost`, `cityMessageDisableSoundForNextMessage`,
  `cityMessageMarkPopulationShown`, `cityMessageApplySoundInterval`,
  `cityMessagePostWithPopupDelay`, `cityMessagePostWithMessageDelay`;
  остальные 22 публичных функции и 6 static-хелперов отсутствуют →
  переписывание, D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): `timeGetMillis` — `core/Time.kt:26` (существующая заглушка,
  возврат 0); `gameTimeMonth`/`gameTimeYear` — `game/Time.kt:48,66`
  (существующие заглушки, возврат 0); `soundEffectPlay` —
  `sound/Effect.kt:36` (существующая заглушка, no-op); `windowInvalidate` —
  `graphics/Window.kt:22` (существующая заглушка, no-op); `Buffer`
  (`writeI32`/`writeI16`/`writeU8`/`readI32`/`readI16`/`readU8`/`skip`) —
  `core/Buffer.kt:29,101,56,40,181,136,221` (существующая заглушка).
  Ожидаемо: всё перечислено присутствует; отсутствуют `encodingToUtf8`,
  `fileExists` + `FILE_NAME_MAX`, `MAY_BE_LOCALIZED`, `langGetMessage` +
  типы, `formationGridOffsetForInvasion`, `windowIs` + `WINDOW_CITY`,
  `windowMessageDialogShowCityMessage`, `SOUND_EFFECT_FANFARE`/
  `SOUND_EFFECT_FANFARE_URGENT` — заглушки в тасках 2.2–2.9 (D7).
  Верификация: каждая зависимость найдена в своём файле-владельце (имя и
  строка зафиксированы); поиск по `src/main/kotlin` подтверждает отсутствие
  существующих объявлений у восьми заглушек; список `#include` `message.c`
  (`city/message.h`, `core/encoding.h`, `core/file.h`, `core/lang.h`,
  `core/string.h`, `core/time.h`, `figure/formation.h`, `game/time.h`,
  `graphics/window.h`, `sound/effect.h`, `window/message_dialog.h`) сверен с
  фактическими зависимостями (`core/string.h` — функции не вызываются).
- [x] 2.2 Создать `core/Encoding.kt` (новый файл) с заглушкой
  `encodingToUtf8(input: ByteArray?, output: ByteArray, outputLength: Int,
  decompose: Int)` — C `encoding_to_utf8` (`core/encoding.h:63`;
  `core/encoding.c:919–934` — при отсутствии таблицы кодировок пишет
  `*output = 0`): пишет нулевой байт в `output[0]`, KDoc по правилу
  stubs-and-markers.md — слово **заглушка**, C-файл, что делает C,
  последствия (`hasVideo` модуля всегда получает пустую строку → ветка видео
  мертва); KDoc файла — какому C-модулю соответствует (`core/encoding.c`).
  Верификация: файл создан, функция объявлена с сигнатурой C-заголовка
  `encoding.h:63`; KDoc содержит **заглушку** и последствия; `mvn compile`
  без ошибок.
- [x] 2.3 Создать `core/FileObj.kt` (новый файл) с константой
  `FILE_NAME_MAX = 300` (`core/file.h:19`, `#define` → `const val`) и
  заглушкой `fileExists(filename: ByteArray, localizable: Int): Int` — C
  `file_exists` (`core/file.h:71`; `core/file.c:78–81` —
  `NULL != dir_get_file(filename, localizable)`): возвращает 0, KDoc по
  правилу stubs-and-markers.md — слово **заглушка**, C-файл, что делает C,
  последствия (ветка видео в `hasVideo` мертва); KDoc файла — какому C-модулю
  соответствует (`core/file.c`; имя `FileObj` — правило исключений
  именования, D8); расхождение с `ioReadFileIntoBuffer(filepath: String)`
  (`core/Io.kt:28`) зафиксировано в KDoc. Верификация: файл создан,
  константа и функция объявлены с точными C-значениями/сигнатурой
  (`file.h:19,71`); KDoc содержит **заглушку** и последствия; `mvn compile`
  без ошибок.
- [x] 2.4 Добавить в `core/Io.kt` константу `MAY_BE_LOCALIZED = 1` рядом с
  существующей `NOT_LOCALIZED` (`core/Io.kt:10`) — член анонимного C-enum
  (`core/dir.h:9–13`): формат «`MAY_BE_LOCALIZED = N` — член C-enum
  `core/dir.h`» по прецеденту `NOT_LOCALIZED`; существующие объявления файла
  не изменяются. Верификация: константа объявлена с точным C-значением
  (сверка с `core/dir.h:11`); KDoc содержит ссылку на C-enum; `mvn compile`
  без ошибок.
- [x] 2.5 Создать `core/Lang.kt` (новый файл) с `enum class
  LangMessageType(val value: Int)` (8 плотных членов 0–7, `core/lang.h:24–33`
  + `fromValue`), `data class LangMessageString(var text: ByteArray? = null)`
  (порт `lang_message_string`; `text` — `uint8_t*` с NULL-проверкой →
  nullable), `data class LangMessage(var messageType: LangMessageType =
  LangMessageType.GENERAL, var urgent: Int = 0, var video:
  LangMessageString = LangMessageString())` — минимальный порт (только 3
  поля, которые читает `message.c`; остальные поля C-struct — в KDoc как
  добавляемые при переносе `core/lang.c`) и заглушкой `langGetMessage(id:
  Int): LangMessage` — C `lang_get_message` (`core/lang.h:98`;
  `core/lang.c:191–194` — `&data.message_entries[id]`): возвращает
  `LangMessage()` (дефолтный), KDoc по правилу stubs-and-markers.md — слово
  **заглушка**, C-файл, что делает C, последствия (`hasVideo` всегда 0,
  urgent-фанфары не выбираются, `problemCount` не выставляется из
  `cityMessagePost`); KDoc файла — какому C-модулю соответствует
  (`core/lang.c`). Верификация: файл создан, все 4 объявления присутствуют;
  KDoc содержит **заглушку** и последствия; `mvn compile` без ошибок.
- [x] 2.6 Добавить в `figure/Formation.kt` заглушку
  `formationGridOffsetForInvasion(invasionSequence: Int): Int` — C
  `formation_grid_offset_for_invasion` (`figure/formation.h:148`;
  `figure/formation.c:171–183` — поиск формации по `invasion_sequence`,
  возврат `mapGridOffset(xHome, yHome)`): возвращает 0, KDoc по правилу
  stubs-and-markers.md — слово **заглушка**, C-файл, что делает C,
  последствия (`hasProblemArea` для INVASION всегда проверяет «следующий
  месяц»; offset вторжения в `cityMessageNextProblemAreaGridOffset` — 0);
  существующие объявления файла не изменяются. Верификация: функция
  объявлена с сигнатурой C-заголовка `formation.h:148`; KDoc содержит
  **заглушку** и последствия; `mvn compile` без ошибок.
- [x] 2.7 Добавить в `graphics/Window.kt` константу `WINDOW_CITY = 17`
  (18-й член C-enum `window_id`, `graphics/window.h:28`; полный enum не
  портируется — только нужное значение, формат «член C-enum» по прецеденту
  `SOUND_EFFECT_EXPLOSION` в том же пакете) и заглушку `windowIs(id: Int):
  Int` — C `window_is` (`graphics/window.h:107`; `graphics/window.c:68–71` —
  `data.current_window->id == id`): возвращает 0, KDoc по правилу
  stubs-and-markers.md — слово **заглушка**, C-файл, что делает C,
  последствия (сообщение с `usePopup = 1` всегда уходит в очередь);
  существующая `windowInvalidate` файла не изменяется. Верификация:
  константа объявлена с точным C-значением (сверка с `window.h:28`);
  функция объявлена с сигнатурой `window.h:107`; KDoc содержит **заглушку**
  и последствия; `mvn compile` без ошибок.
- [x] 2.8 Создать `window/MessageDialog.kt` (новый файл) с заглушкой
  `windowMessageDialogShowCityMessage(textId: Int, year: Int, month: Int,
  param1: Int, param2: Int, messageAdvisor: Int, usePopup: Int)` — C
  `window_message_dialog_show_city_message` (`window/message_dialog.h:33–34`;
  `window/message_dialog.c:647–652` — `set_city_message` +
  `window_message_dialog_show`): пустое тело, KDoc по правилу
  stubs-and-markers.md — слово **заглушка**, C-файл, что делает C,
  последствия (всплывающее окно сообщения не показывается); KDoc файла —
  какому C-модулю соответствует (`window/message_dialog.c`; имя по
  прецеденту `window/PopupDialog.kt` — первый файл пакета `window`).
  Верификация: файл создан, функция объявлена с сигнатурой C-заголовка
  `message_dialog.h:33–34`; KDoc содержит **заглушку** и последствия;
  `mvn compile` без ошибок.
- [x] 2.9 Добавить в `sound/Effect.kt` константы `SOUND_EFFECT_FANFARE = 6`
  и `SOUND_EFFECT_FANFARE_URGENT = 7` (члены C-enum `sound_effect`,
  `sound/effect.h:10–11`; формат «`SOUND_EFFECT_X = N` — член C-enum» по
  прецеденту существующей `SOUND_EFFECT_EXPLOSION`); существующие объявления
  файла не изменяются. Верификация: обе константы объявлены с точными
  C-значениями (сверка с `sound/effect.h:10–11`); KDoc содержит ссылку на
  C-enum; `mvn compile` без ошибок.

## 3. Конвертация

- [x] 3.1 Переписать `src/main/kotlin/com/bsl90/exp/julius/city/Message.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `city/message.c` +
  `city/message.h` в один файл в C-порядке (D1, D2) — KDoc файла-заголовка
  (включая последствия заглушек зависимостей, D7); `MAX_MESSAGES = 1000`,
  `MAX_QUEUE = 20`, `MAX_MESSAGE_CATEGORIES = 20` (`#define` → `const val`);
  133 константы — 9 `MESSAGE_CAT_*` (`message.h:7–15`), 8 `MESSAGE_ADVISOR_*`
  (`message.h:19–26`), 116 `MESSAGE_*` (`message.h:30–145`, значения 2–121 с
  пропусками 51, 83, 113, 120) — `const val` (D5); `data class CityMessage`
  (порт struct `city_message`, `message.h:148–156` — 7 полей `var: Int = 0`
  в C-порядке; предупреждение о `copy()` в KDoc); `private object
  MessageData` (порт static-struct `data`, `message.c:18–50` — 14 полей,
  включая вложенный holder `populationShown` и `lastSoundTime` размером 4) +
  `private var shouldPlaySound = 1` (D3); 28 публичных top-level `fun` + 6
  `private fun` static-хелперов (`newMessageId`, `hasVideo`,
  `enqueueMessage`, `playSound`, `showMessagePopup`, `hasProblemArea`) в
  C-порядке `message.c:54–579`; существующие 6 функций-заглушек заменяются
  реальными реализациями под теми же именами (их вызывают 10
  Kotlin-потребителей: `building/Granary.kt`, `building/Destruction.kt`,
  `building/HousePopulation.kt`, `building/Maintenance.kt`,
  `building/Figure.kt`, `city/Emperor.kt`, `city/Festival.kt`, `city/Gods.kt`,
  `city/Health.kt`, `city/Labor.kt`); `cityMessageGet` возвращает тот же
  `var`-объект `MessageData.messages[messageId]` — семантика C-указателя
  (D4); C-логика переносится дословно с пометками в KDoc (D6): циклы по 999 с
  ранним `return` в `cityMessageProcessQueue`/
  `cityMessageNextProblemAreaGridOffset` (`message.c:249–257,453,472`), баг
  задержек fishing/no-working-dock через `messageCount` (`message.c:214–222`),
  `lastSoundTime` размером 4 при категориях до 11 (`message.c:43`), возврат
  `cityMessageSetCurrent` (`message.c:399–402`), `cityMessageGetTextId`
  (+199/+99, `message.c:292–299`), пузырьковая сортировка
  (`message.c:263–290`), `queue[20]` — литерал (`message.c:21`), раскладка
  сейва 16 байт на сообщение с пометкой о дефекте `Buffer`
  (`message.c:511–579`); KDoc на русском у каждой функции, класса и
  константы (C-имя, `@param`/`@return`, расхождения с C — в KDoc).
  Верификация: файл содержит 133 константы, `CityMessage`, `MessageData`,
  `shouldPlaySound`, все 28 публичных функций и все 6 хелперов в C-порядке;
  ни одной пометки **заглушка** в KDoc функций модуля; структура
  соответствует спеке `porting-046-city-message`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `city/Message.kt`, 8 файлов-заглушек и 10
  Kotlin-потребителей); при ошибках — исправить и повторить до зелёной
  сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/message.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.