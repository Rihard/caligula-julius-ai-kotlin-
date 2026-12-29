# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/constants.h` — header-only модуль городских констант:
шесть enum-типов, разделяемых портируемым и портируемым кодом —
`advisor_type` (13 советников), `low_mood_cause` (6 причин плохого настроения),
`no_immigration_cause` (6 причин отсутствия иммиграции), `festival_size`
(4 размера фестиваля), `god_type` (5 богов) и `resource_trade_status`
(3 статуса торговли). C-потребителей 25 файлов: `city/ratings.c`,
`city/sentiment.c`, `city/migration.c`, `city/culture.c`, `city/gods.c`,
`city/resource.c`, `city/festival.c`, `city/data.c`, `window/advisors.c`,
`window/advisor/*`, `window/message_dialog.c`, `window/resource_settings.c`,
`figure/phrase.c`, `empire/empire.c` и др.

Kotlin-файл `city/Constants.kt` существует, но перенесён **частично**: из
шести enum — один член одного enum (`const val TRADE_STATUS_IMPORT = 1`);
остальные 36 членов и пять enum-типов отсутствуют. KDoc файла не содержит
слова «заглушка», но явно фиксирует неполноту («остальные члены enum … будут
добавлены при переносе соответствующих модулей»). Единственный Kotlin-
потребитель — `building/ConstructionWarning.kt` (импортирует
`TRADE_STATUS_IMPORT` и сравнивает с ним результат заглушки
`cityResourceTradeStatus`). Маркера `constants.done` в `original/src/city/`
нет.

Вторая причина: enum-типы — фундамент для будущих портов `city/resource.c`
(прототип `resource_trade_status city_resource_trade_status(resource_type)` —
`city/resource.h:31`), `city/migration.c`, `city/sentiment.c`,
`city/culture.c`/`city/gods.c` и `window/advisors.c`: их C-прототипы уже
ссылаются на эти типы, и при порте этих модулей Kotlin-сигнатуры должны
принимать enum-типы, а не «магические» Int.

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/city/Constants.kt`
  (сейчас частичный порт): полный перенос `city/constants.h` в один файл —
  шесть `enum class` с `value` и `fromValue` по конвенции скилла
  `convert-c-to-kotlin`:
  - `AdvisorType` (`advisor_type`, 13 членов: `NONE`…`CHIEF`),
  - `LowMoodCause` (`low_mood_cause`, 6 членов: `NONE`…`MANY_TENTS`),
  - `NoImmigrationCause` (`no_immigration_cause`, 6 членов: `LOW_WAGES`…
    `LOW_MOOD`),
  - `FestivalSize` (`festival_size`, 4 члена: `NONE`…`GRAND`),
  - `GodType` (`god_type`, 5 членов: `CERES`…`VENUS`),
  - `ResourceTradeStatus` (`resource_trade_status`, 3 члена: `NONE`,
    `IMPORT`, `EXPORT`);
  всего 37 членов, C-числовые значения сохраняются, имена членов — C-имена
  без префикса типа (прецедент `ResourceType` в `city/Resource.kt`), C-имя
  каждого члена фиксируется в KDoc.
- Сохранить top-level `const val TRADE_STATUS_IMPORT = 1` как совместимый
  алиас (единственный Kotlin-потребитель `building/ConstructionWarning.kt`
  не меняется — правило «меняй только названные файлы»).
- Маркер `original/src/city/constants.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-032-city-constants`: городские константы — шесть enum-типов
  (`advisor_type`, `low_mood_cause`, `no_immigration_cause`,
  `festival_size`, `god_type`, `resource_trade_status`) с сохранением C-
  числовых значений, обратным преобразованием `fromValue` и совместимым
  алиасом `TRADE_STATUS_IMPORT`.

### Modified Capabilities

Нет. `city/Constants.kt` не покрыт существующей спекой (31 спека — модули
`building/*` и `spec-naming`; активный change `porting-031-city-buildings`
покрывает `city/Buildings.kt` и `city/DataPrivate.kt`). Вызывающий код
`building/ConstructionWarning.kt` не меняется: алиас
`const val TRADE_STATUS_IMPORT = 1` сохраняется.

## Impact

- **Изменяемые файлы:** `src/main/kotlin/com/bsl90/exp/julius/city/Constants.kt`
  (переписывается с частичного порта).
- **Новые файлы:** `original/src/city/constants.done` (маркер).
- **Зависимости:** нет — `city/constants.h` header-only: ни `#include`, ни
  функций, ни static-переменных; заглушки зависимостей не нужны.
- **Вызывающий код:** `building/ConstructionWarning.kt` — импортирует
  `TRADE_STATUS_IMPORT` (5 сравнений с результатом `cityResourceTradeStatus`);
  правок не требует благодаря сохраняемому алиасу. C-потребители остальных
  членов (`city/ratings.c`, `city/sentiment.c`, `city/migration.c`,
  `city/culture.c`, `city/gods.c`, `city/resource.c`, `city/festival.c`,
  `city/data.c`, `window/advisors.c`, `window/advisor/*`,
  `window/message_dialog.c`, `window/resource_settings.c`, `figure/phrase.c`,
  `empire/empire.c`) ещё не портированы — Kotlin-вызывающего кода для них
  пока нет.
- **Тесты:** не пишутся; критерий приёмки — успешная компиляция (`mvn compile`
  или эквивалент).
- **Ограничение:** оригинальный C-код не модифицируется, кроме создания
  `.done`-маркера.