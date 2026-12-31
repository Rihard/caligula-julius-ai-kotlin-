# porting-046-city-message Specification

## Purpose

Модуль сообщений города Julius: журнал на 1000 сообщений с очередью на 20,
публикация (всплывающее окно / очередь / звук), задержки по категориям
(с багом оригинала для fishing/no-working-dock), сортировка и компактизация,
advisor-маппинг, области проблем (катастрофы/вторжения), пороги населения,
скролл и сериализация — порт модуля `city/message.c` (+ `city/message.h`)
на Kotlin.

## Requirements

### Requirement: Файл модуля `city/Message.kt`

Весь модуль `city/message.c` + `city/message.h` SHALL жить в одном
Kotlin-файле `city/Message.kt`: KDoc файла-заголовка → константы → типы →
`private object` статического состояния → функции в C-порядке (28 публичных
top-level `fun` и 6 `private fun` static-хелперов). Существующий
заглушка-файл переписывается; имена 6 существующих функций и 53 констант
сохраняются.

#### Scenario: Состав файла

- **WHEN** прочитан `city/Message.kt`
- **THEN** файл содержит 133 константы, `CityMessage`, `MessageData`,
  `shouldPlaySound`, 28 публичных функций и 6 static-хелперов
  (`newMessageId`, `hasVideo`, `enqueueMessage`, `playSound`,
  `showMessagePopup`, `hasProblemArea`) в C-порядке `message.c:54–579`;
  других файлов модуля не создаётся

#### Scenario: Заглушки заменены реализациями

- **WHEN** прочитан `city/Message.kt` после переноса
- **THEN** ни одна функция модуля не помечена **заглушкой** в KDoc;
  существующие `cityMessagePost`, `cityMessageDisableSoundForNextMessage`,
  `cityMessageMarkPopulationShown`, `cityMessageApplySoundInterval`,
  `cityMessagePostWithPopupDelay`, `cityMessagePostWithMessageDelay` имеют
  те же имена и реальные тела; остальные 22 публичных функции и 6 хелперов
  добавлены

### Requirement: Типы и константы модуля

Модуль SHALL определить: `data class CityMessage` (порт struct
`city_message`, `message.h:148–156` — поля `sequence`, `messageType`,
`year`, `month`, `param1`, `param2`, `isRead`, все `var: Int = 0`, порядок
как в C); 133 константы `const val` — 9 `MESSAGE_CAT_*` (значения
0–4, 8–11), 8 `MESSAGE_ADVISOR_*` (0–7), 116 `MESSAGE_*` (значения 2–121,
пропуски 51, 83, 113, 120); `MAX_MESSAGES = 1000`, `MAX_QUEUE = 20`,
`MAX_MESSAGE_CATEGORIES = 20` (порт `#define`, `message.c:14–16`).

#### Scenario: Поля CityMessage

- **WHEN** прочитан `CityMessage`
- **THEN** 7 полей `var: Int = 0` в C-порядке `sequence`, `messageType`,
  `year`, `month`, `param1`, `param2`, `isRead` (`message.h:149–155`)

#### Scenario: Состав констант

- **WHEN** прочитаны константы модуля
- **THEN** 9 `MESSAGE_CAT_*` со значениями C-enum `message_category`
  (`message.h:7–15`), 8 `MESSAGE_ADVISOR_*` (`message.h:19–26`), 116
  `MESSAGE_*` со значениями C-enum `city_message_type` (`message.h:30–145`);
  каждое значение сверено с C-заголовком

### Requirement: Статическое состояние модуля

Модуль SHALL определить `private object MessageData` — порт static-struct
`data` (`message.c:18–50`): 14 полей C-struct (журнал сообщений, очередь,
счётчики, задержки категорий, флаги порогов населения, состояние областей
проблем, скролл) и `private var shouldPlaySound = 1` (static-скаляр
`message.c:52`).

#### Scenario: Состав MessageData

- **WHEN** прочитан `MessageData`
- **THEN** присутствуют все 14 полей C-struct `data`:
  `messages: Array<CityMessage>` (1000), `queue: IntArray` (20),
  `consecutiveMessageDelay`, `nextMessageSequence`, `totalMessages`,
  `currentMessageId`, `populationShown` (9 флагов порогов 500–25000),
  `messageCount: IntArray` (20), `messageDelay: IntArray` (20),
  `lastSoundTime: IntArray` (4 = `MESSAGE_CAT_RIOT_COLLAPSE + 1`),
  `problemCount`, `problemIndex`, `problemLastClickTime`, `scrollPosition` —
  с теми же начальными значениями (нулевые; `shouldPlaySound` — вне объекта,
  `= 1`)

#### Scenario: Видимость состояния

- **WHEN** прочитаны объявления `MessageData` и `shouldPlaySound`
- **THEN** оба `private` (C-`static`): доступ к состоянию только через API
  модуля

### Requirement: Инициализация сценария

Модуль SHALL определить `cityMessageInitScenario()` — порт
`message.c:54–88`: полный сброс состояния модуля (журнал, очередь, счётчики,
задержки категорий, флаги населения, `lastSoundTime`) и вызов
`cityMessageInitProblemAreas()`; `cityMessageInitProblemAreas()` — порт
`message.c:90–95`: сброс состояния областей проблем.

#### Scenario: Полный сброс

- **WHEN** вызван `cityMessageInitScenario()` после публикации сообщений
- **THEN** все `messageType` обнулены, очередь пуста, счётчики и задержки
  нулевые, флаги населения сброшены, `lastSoundTime` обнулён, состояние
  областей проблем сброшено (`message.c:54–88`)

#### Scenario: Инициализация областей проблем

- **WHEN** вызван `cityMessageInitProblemAreas()`
- **THEN** `problemCount = 0`, `problemIndex = 0`,
  `problemLastClickTime = timeGetMillis()` (`message.c:90–95`)

### Requirement: Публикация сообщений

Модуль SHALL определить `cityMessagePost(usePopup, messageType, param1,
param2)` — порт `message.c:166–199`: запись сообщения в журнал (id через
`newMessageId`, −1 → возврат) с ветвлением popup / очередь / звук;
`cityMessagePostWithPopupDelay(category, messageType, param1, param2)`
(`message.c:201–210`) и `cityMessagePostWithMessageDelay(category, usePopup,
messageType, delay)` (`message.c:212–229`) — публикация с задержкой по
категории (баг оригинала для FISHING_BLOCKED/NO_WORKING_DOCK).

#### Scenario: Публикация в журнал

- **WHEN** вызван `cityMessagePost(0, messageType, param1, param2)` при
  свободном id и `shouldPlaySound = 1`
- **THEN** сообщение записано в первый свободный слот с `sequence =
  nextMessageSequence++`, `totalMessages` увеличен, `currentMessageId` — id
  сообщения, воспроизведён звук (`message.c:166–199`)

#### Scenario: Журнал полон

- **WHEN** все 1000 слотов заняты (`newMessageId` возвращает −1)
- **THEN** `cityMessagePost` возвращает без изменений (`message.c:97–105,168–170`)

#### Scenario: Ветвление popup / очередь / звук

- **WHEN** `cityMessagePost` вызвана с `usePopup = 1` и `windowIs(WINDOW_CITY)`
  ненулевой
- **THEN** показ `showMessagePopup`; с `usePopup = 1` вне города —
  `enqueueMessage(sequence)`; с `usePopup = 0` и `shouldPlaySound = 1` —
  `playSound(textId)`; после любой ветви `shouldPlaySound = 1`
  (`message.c:190–198`)

#### Scenario: Задержка всплывающего окна

- **WHEN** вызван `cityMessagePostWithPopupDelay(category, ...)` при
  `messageDelay[category] <= 0`
- **THEN** `usePopup = 1`, `messageDelay[category] = 12`, публикация через
  `cityMessagePost`, `messageCount[category]++`; при ненулевой задержке —
  публикация без popup (`message.c:201–210`)

#### Scenario: Задержка по категории с багом оригинала

- **WHEN** вызван `cityMessagePostWithMessageDelay(category, usePopup,
  messageType, delay)` для категории FISHING_BLOCKED или NO_WORKING_DOCK
- **THEN** при `messageCount[category] > 0` — ручной отсчёт (−1, без
  публикации), иначе `messageCount[category] = delay` и публикация; для
  прочих категорий — ветка `messageDelay[category] <= 0` → установка задержки
  и публикация (`message.c:212–229`, баг — в KDoc)

### Requirement: Очередь, всплывающее окно и звук

Модуль SHALL определить `cityMessageProcessQueue()` — порт
`message.c:231–261` (decrement `consecutiveMessageDelay`, поиск сообщения по
sequence, показ через `showMessagePopup`); static-хелперы `showMessagePopup`,
`enqueueMessage`, `playSound`, `hasVideo` (`message.c:107–149`); публичные
`cityMessageDisableSoundForNextMessage()` и
`cityMessageApplySoundInterval(category)` (`message.c:151–164` — звуковой
интервал категории 15000 мс).

#### Scenario: Обработка очереди

- **WHEN** вызван `cityMessageProcessQueue()` при `consecutiveMessageDelay
  = 0` и ненулевом слоте очереди
- **THEN** sequence взят из первого ненулевого слота (слот обнулён),
  сообщение найдено по sequence и показано через `showMessagePopup`; при
  `consecutiveMessageDelay > 0` — только decrement и возврат
  (`message.c:231–261`)

#### Scenario: C-quirk поиска по sequence

- **WHEN** поиск сообщения по sequence наткнулся на пустой слот
  (`messageType = 0`) до совпадения
- **THEN** поиск прерван ранним `return` (не продолжен по остальным слотам);
  граница цикла — 999, не `MAX_MESSAGES` (`message.c:248–257`)

#### Scenario: Всплывающее окно

- **WHEN** вызван `showMessagePopup(messageId)`
- **THEN** `consecutiveMessageDelay = 5`, `isRead = 1`, при отсутствии
  видео — `playSound(textId)`, затем `windowMessageDialogShowCityMessage` с
  годом, месяцем, параметрами и advisor сообщения (`message.c:137–149`)

#### Scenario: Выбор звука

- **WHEN** вызван `playSound(textId)`
- **THEN** при `urgent == 1` lang-сообщения — SOUND_EFFECT_FANFARE_URGENT,
  иначе SOUND_EFFECT_FANFARE (`message.c:128–135`)

#### Scenario: Звуковой интервал категории

- **WHEN** вызван `cityMessageApplySoundInterval(category)` и с последнего
  звука категории прошло ≤ 15000 мс
- **THEN** `cityMessageDisableSoundForNextMessage()` (звук следующего
  сообщения отключён); иначе `lastSoundTime[category]` — текущее время
  (`message.c:156–164`)

### Requirement: Сортировка и компактизация журнала

Модуль SHALL определить `cityMessageSortAndCompact()` — порт
`message.c:263–290`: пузырьковая сортировка `MAX_MESSAGES × (MAX_MESSAGES −
1)` итераций — сообщения упорядочиваются по убыванию `sequence`, пустые
слоты (`messageType = 0`) опускаются вниз; пересчёт `totalMessages` по
числу занятых слотов.

#### Scenario: Сортировка по убыванию sequence

- **WHEN** вызвана `cityMessageSortAndCompact()` при перемешанных занятых
  слотах
- **THEN** занятые сообщения отсортированы по убыванию `sequence`, пустые
  слоты — в конце массива (`message.c:265–283`)

#### Scenario: Пересчёт totalMessages

- **WHEN** сортировка завершена
- **THEN** `totalMessages` равен числу слотов с ненулевым `messageType`
  (`message.c:284–289`)

### Requirement: Text id и advisor сообщения

Модуль SHALL определить `cityMessageGetTextId(messageType)` — порт
`message.c:292–299` (`> 50` → +199, иначе +99) и `cityMessageGetAdvisor
(messageType)` — порт `message.c:301–346`: switch по 27 типам сообщений —
группы MILITARY (7), IMPERIAL (9), LABOR (4), POPULATION (2), HEALTH (3),
RELIGION (2), иначе NONE.

#### Scenario: Text id

- **WHEN** вызван `cityMessageGetTextId(messageType)`
- **THEN** при `messageType > 50` возврат `messageType + 199`, иначе
  `messageType + 99` (`message.c:292–299`)

#### Scenario: Advisor по типу

- **WHEN** вызван `cityMessageGetAdvisor(messageType)` для типа из каждой
  группы
- **THEN** возврат соответствующего `MESSAGE_ADVISOR_*` (MILITARY/IMPERIAL/
  LABOR/POPULATION/HEALTH/RELIGION); для типа вне switch —
  MESSAGE_ADVISOR_NONE (`message.c:301–346`)

### Requirement: Счётчики категорий, задержки и пороги населения

Модуль SHALL определить `cityMessageResetCategoryCount(category)`,
`cityMessageIncreaseCategoryCount(category)`,
`cityMessageGetCategoryCount(category)` (порт `message.c:348–361` — работа с
`messageCount[category]`), `cityMessageDecreaseDelays()` (порт
`message.c:363–370`) и `cityMessageMarkPopulationShown(population)` (порт
`message.c:372–392` — switch по 9 порогам 500–25000).

#### Scenario: Счётчик категории

- **WHEN** вызваны reset/increase/get для категории
- **THEN** `messageCount[category]` обнулён / увеличен / прочитан
  (`message.c:348–361`)

#### Scenario: Уменьшение задержек

- **WHEN** вызван `cityMessageDecreaseDelays()`
- **THEN** каждый `messageDelay[i] > 0` уменьшен на 1; нулевые не уходят в
  отрицательные (`message.c:363–370`)

#### Scenario: Порог населения

- **WHEN** вызван `cityMessageMarkPopulationShown(population)` для порога
  500–25000 впервые
- **THEN** флаг выставлен, возврат 1; повторно — возврат 0 без изменения;
  для значения вне списка — возврат 0 (`message.c:372–392`)

### Requirement: Геттеры, сеттеры и скролл

Модуль SHALL определить: `cityMessageGet(messageId)` — порт
`message.c:394–397` (C-указатель → тот же `var`-объект);
`cityMessageSetCurrent(messageId)` (`message.c:399–402` — возврат
присвоенного значения); `cityMessageMarkRead(messageId)`;
`cityMessageDelete(messageId)` (обнуление + сортировка); `cityMessageCount()`;
`cityMessageClearScroll()`, `cityMessageScrollPosition()`,
`cityMessageSetScrollPosition(scrollPosition)` (`message.c:404–418,496–509`).

#### Scenario: Ссылочная семантика cityMessageGet

- **WHEN** вызван `cityMessageGet(messageId)` и результат мутирован
- **THEN** мутации видны через `MessageData.messages[messageId]` (тот же
  экземпляр `CityMessage`) (`message.c:394–397`)

#### Scenario: Удаление с компактизацией

- **WHEN** вызван `cityMessageDelete(messageId)`
- **THEN** `messageType` слота обнулён и журнал отсортирован/компактизирован
  (`message.c:409–413`)

#### Scenario: Скролл

- **WHEN** вызваны set/clear/position скролла
- **THEN** `scrollPosition` записан / обнулён / прочитан (`message.c:496–509`)

### Requirement: Области проблем

Модуль SHALL определить `cityMessageProblemAreaCount()` (порт
`message.c:420–423`), static-хелпер `hasProblemArea(msg, langMsgType)` (порт
`message.c:425–441` — DISASTER → 1; INVASION → проверка формации или
«следующий месяц») и `cityMessageNextProblemAreaGridOffset()` (порт
`message.c:443–494` — окно кликов 3000 мс, подсчёт проблемных сообщений,
ротация `problemIndex`, возврат grid offset).

#### Scenario: Подсчёт областей проблем

- **WHEN** вызван `cityMessageNextProblemAreaGridOffset()` при наличии
  проблемных сообщений не старше года
- **THEN** `problemCount` пересчитан по сообщениям с lang-типом DISASTER или
  INVASION (`message.c:451–462`)

#### Scenario: Ротация и возврат offset

- **WHEN** `problemCount > 0`
- **THEN** возврат grid offset выбранного проблемного сообщения (ротация
  `problemIndex` при каждом вызове в пределах 3-секундного окна кликов);
  при `problemCount = 0` — сброс индекса и возврат 0 (`message.c:463–493`)

#### Scenario: Вторжение без обновлённых формаций

- **WHEN** `hasProblemArea` для INVASION и `formationGridOffsetForInvasion
  (param1)` = 0
- **THEN** возврат 1, если сообщение из предыдущего месяца и текущий месяц —
  следующий (вторжение всегда начинается в конце месяца) (`message.c:430–439`)

### Requirement: Состояние сохранения

Модуль SHALL определить `cityMessageSaveState(messages, extra, counts,
delays, population)` — порт `message.c:511–544` (16 байт на сообщение,
3 × i32 в `extra`, по 20 × i32 в `counts`/`delays`, 10 байт в `population`)
и `cityMessageLoadState(...)` — порт `message.c:546–579` (зеркальное
чтение); в KDoc — пометка о дефекте `Buffer` (многострочный обмен не
заработает до переноса `core/buffer.c`).

#### Scenario: Раскладка сохранения

- **WHEN** вызван `cityMessageSaveState(...)`
- **THEN** порядок и размеры записей совпадают с C: 16 байт на сообщение,
  3 × i32 в extra, 20 × i32 в counts и delays, 10 байт в population
  (`message.c:511–544`)

#### Scenario: Зеркальная загрузка

- **WHEN** вызван `cityMessageLoadState(...)`
- **THEN** те же поля прочитаны в том же порядке, `bufferSkip(2)` на
  сообщение и `bufferSkip(1)` в начале population (`message.c:546–579`)

### Requirement: Зависимости модуля

Модуль SHALL опираться на существующие зависимости (`timeGetMillis`,
`gameTimeYear`/`gameTimeMonth`, `soundEffectPlay`, `windowInvalidate`,
`Buffer`) и восемь отсутствующих зависимостей SHALL добавить заглушками в
файлы-владельцы: `encodingToUtf8`, `fileExists` + `FILE_NAME_MAX`,
`MAY_BE_LOCALIZED`, `langGetMessage` + типы,
`formationGridOffsetForInvasion`, `windowIs` + `WINDOW_CITY`,
`windowMessageDialogShowCityMessage`, `SOUND_EFFECT_FANFARE`/
`SOUND_EFFECT_FANFARE_URGENT`.

#### Scenario: Состав существующих зависимостей

- **WHEN** прочитаны файлы-владельцы существующих зависимостей
- **THEN** `timeGetMillis` — `core/Time.kt:26`; `gameTimeMonth`/`gameTimeYear`
  — `game/Time.kt:48,66`; `soundEffectPlay` — `sound/Effect.kt:36`;
  `windowInvalidate` — `graphics/Window.kt:22`; `Buffer` (writeI32/writeI16/
  writeU8/readI32/readI16/readU8/skip) — `core/Buffer.kt`

#### Scenario: Заглушки зависимостей

- **WHEN** прочитаны файлы-владельцы восьми заглушек
- **THEN** `encodingToUtf8` объявлена в `core/Encoding.kt`, `fileExists` +
  `FILE_NAME_MAX` — в `core/FileObj.kt`, `MAY_BE_LOCALIZED` — в `core/Io.kt`
  (рядом с `NOT_LOCALIZED`), `langGetMessage` + типы — в `core/Lang.kt`,
  `formationGridOffsetForInvasion` — в `figure/Formation.kt`, `windowIs` +
  `WINDOW_CITY` — в `graphics/Window.kt`, `windowMessageDialogShowCityMessage`
  — в `window/MessageDialog.kt`, `SOUND_EFFECT_FANFARE`/`SOUND_EFFECT_FANFARE_
  URGENT` — в `sound/Effect.kt`; каждая с KDoc (**заглушка**, C-файл, что
  делает C, последствия); ни один внешний файл модуля не изменяется

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления модуля: файла-заголовка
(каким C-модулям соответствует), констант, `CityMessage`, `MessageData`,
`shouldPlaySound` и каждой функции (C-имя, `@param`/`@return`, нетривиальные
детали — в частности C-quirk'и: циклы по 999 с ранним `return`, баг
задержек fishing/no-working-dock, размер `lastSoundTime` = 4 при категориях
до 11, возврат `cityMessageSetCurrent`, раскладка сейва).

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Message.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами или результатом — `@param`/`@return`; расхождения с C (если
  допущены) записаны

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/message.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/message.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `message.done`
