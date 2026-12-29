# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/constants.h` (header-only):**
- 6 enum-типов, 37 членов суммарно: `advisor_type` (13), `low_mood_cause`
  (6), `no_immigration_cause` (6), `festival_size` (4), `god_type` (5),
  `resource_trade_status` (3);
- ни одного `#include`, ни одной функции, ни одной static-переменной —
  модуль чистый лист зависимостей, заглушки не нужны;
- `.c`-файла у модуля нет — переносится только заголовок;
- C-потребители (25 файлов) ещё не портированы, кроме
  `building/construction_warning.c` (портирован в `building/ConstructionWarning.kt`).

**Существующий `city/Constants.kt` — частичный порт:**
- единственное объявление: `const val TRADE_STATUS_IMPORT = 1` (строка 20);
- KDoc **не** содержит слова «заглушка», но фиксирует неполноту: «Остальные
  члены enum (`TRADE_STATUS_NONE`, `TRADE_STATUS_EXPORT`, `festival_size`,
  `god_type` и т.д.) будут добавлены при переносе соответствующих модулей»;
- форма члена — top-level `const val`, не enum.

**Вызывающий код:**
- `building/ConstructionWarning.kt` — `import
  com.bsl90.exp.julius.city.TRADE_STATUS_IMPORT` и 5 сравнений
  `cityResourceTradeStatus(...) != TRADE_STATUS_IMPORT` (строки 382, 416,
  450, 484, 518); `cityResourceTradeStatus` — заглушка `city/Resource.kt`,
  возвращает `Int` 0;
- других Kotlin-потребителей членов модуля нет (проверено поиском по
  `src/main/kotlin`).

**Конвенции проекта (проверено по коду):**
- enum → `enum class X(val value: Int)` + `companion object` с
  `fromValue(value: Int): T?` (11 существующих enum-классов, например
  `ResourceType` в `city/Resource.kt:82`, `BuildingState` в
  `building/BuildingState.kt:47`);
- имена членов — C-имена без префикса типа: `RESOURCE_IRON` → `IRON`
  (`city/Resource.kt:111`), C-имя члена фиксируется в KDoc;
- один C-модуль — один `.kt`-файл, имя — CamelCase от C-имени:
  `constants.h` → `Constants.kt` (уже так).

## Goals / Non-Goals

**Goals:**
- Точный перенос шести enum-типов `city/constants.h` в один файл
  `Constants.kt`: те же члены, те же C-значения, тот же порядок (C-порядок
  и C-порядок enum-типов);
- `fromValue` у каждого enum-типа по конвенции проекта;
- компиляция без правок `building/ConstructionWarning.kt` — алиас
  `TRADE_STATUS_IMPORT` сохраняется;
- `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Перевод вызывающего кода `building/ConstructionWarning.kt` на
  `ResourceTradeStatus` (и удаление алиаса) — при порте/рефакторинге
  `city/resource.c` или `building/construction_warning.c`;
- Портирование C-потребителей (`city/resource.c`, `city/migration.c`,
  `city/sentiment.c`, `city/culture.c`, `city/gods.c`, `city/festival.c`,
  `city/ratings.c`, `window/advisors.c`, …);
- Перевод `cityResourceTradeStatus` (`city/Resource.kt`) с `Int` на
  `ResourceTradeStatus` — это будет при порте `city/resource.c`.

## Decisions

### D1: `enum class` с `value`, а не top-level `const val`

Шесть C-enum переносятся как `enum class X(val value: Int)` + `fromValue` —
прямая конвенция скилла `convert-c-to-kotlin` (type-mapping.md: «enum →
enum class с value») и проекта (11 существующих enum-классов). Числовые
значения обязательны: C-код сравнивает enum-члены числом (например,
`city/data_private.h:206,219` хранит `no_immigration_cause`/`low_mood_cause`
как `int32_t`), а портируемые потребители (`city/resource.h:31` —
`resource_trade_status city_resource_trade_status(resource_type)`) примут
enum-тип в сигнатуре.

Альтернатива — 37 top-level `const val` (форма существующего частичного
порта): отклонена — теряется типизация (параметры/возвраты C-функций
станут `Int`), `fromValue` не выражается, расхождение с конвенцией всех
остальных enum-портов проекта.

### D2: Имена членов — C-имена без префикса типа

Члены именуются `NONE`, `LABOR`, …, `IMPORT`, `EXPORT` (без префиксов
`ADVISOR_`, `TRADE_STATUS_`, …) — прецедент `ResourceType`
(`city/Resource.kt:82–119`: `RESOURCE_IRON` → `IRON`), где префикс типа
дублируется именем enum-класса. C-имя члена и значение фиксируются в KDoc
каждого члена. Коллизий имён между enum-классами нет (члены разных
классов: `AdvisorType.NONE` и `LowMoodCause.NONE` — разные скобки).

### D3: Алиас `const val TRADE_STATUS_IMPORT = 1` сохраняется

Единственный Kotlin-потребитель модуля — `building/ConstructionWarning.kt`
(импорт + 5 сравнений с `Int`-результатом заглушки `cityResourceTradeStatus`).
Правила скилла: «меняй только названные в запросе файлы; новые файлы —
только заглушки зависимостей и маркер `.done`» и «каждая таска затрагивает
не более одного файла» (`city_constants.md`, замечание 2). Поэтому
`Constants.kt` сохраняет top-level `const val TRADE_STATUS_IMPORT = 1`
рядом с `ResourceTradeStatus`, с KDoc-пояснением: алиас для портированного
вызывающего кода, удаление — при переводе `ConstructionWarning.kt` на enum.

Альтернативы: (а) обновить `ConstructionWarning.kt` на
`ResourceTradeStatus.IMPORT.value` — второй изменяемый файл, нарушение
правила «только названные файлы»; (б) удалить алиас — сломает импорт и
компиляцию. Обе отклонены.

### D4: Порядок объявлений — C-порядок

Файл `Constants.kt` строится в порядке C-источника (`constants.h:4–57`):
`AdvisorType` → `LowMoodCause` → `NoImmigrationCause` → `FestivalSize` →
`GodType` → `ResourceTradeStatus`, затем алиас `TRADE_STATUS_IMPORT`
(после enum-типов — он не член `resource_trade_status`, а совместимый
top-level). Внутри каждого enum — порядок членов C-источника.

### D5: `Constants.kt` переписывается, а не дополняется

Существующий файл — частичный порт без пометки «заглушка» в KDoc, но с
единственным членом `TRADE_STATUS_IMPORT`, который переносится заново как
член `ResourceTradeStatus.IMPORT` + алиас (D3). Точечное дополнение пятью
enum-типами оставило бы файл в двух стилях (const val + enum) без
необходимости: переписывание целиком дешевле и даёт единый C-порядок.
Единственный риск — потеря чего-то ценного в старом KDoc; старый KDoc
полностью воспроизводится смыслом в новом (ссылки на `constants.h:55`
сохраняются у `ResourceTradeStatus`).

## Risks / Trade-offs

- [`TRADE_STATUS_IMPORT` — top-level `const val` рядом с enum] → два
  имени одного C-члена в проекте; риск рассинхронизации при правках.
  Снимается: KDoc алиаса ссылается на `ResourceTradeStatus.IMPORT`,
  значение одно и то же (1). Удаление алиаса — при порте
  `city/resource.c`/`ConstructionWarning.kt`.
- [`fromValue` возвращает `T?`, а C-код на неизвестное значение не
  реагирует] → вызывающий код оформляет `null` сам (конвенция
  type-mapping.md); исключений не вводится.
- [Переписывание существующего файла (D5)] → откат тривиален: `git
  checkout` старого `Constants.kt` + удаление маркера.
- [`FestivalSize` без Kotlin-потребителей] → enum переносится «впрок» для
  будущего порта `city/festival.c`; риск — мёртвый код до порта.
  Принимается: модуль переносится целиком, выборочный перенос членов
  нарушил бы C-порядок и полноту спеки.

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/constants.done`
   отсутствует; состояние `Constants.kt` зафиксировано (частичный порт —
   стратегия «переписать», D5).
2. Переписанный `city/Constants.kt` — шесть enum-типов в C-порядке +
   `fromValue` + алиас `TRADE_STATUS_IMPORT` (один файл).
3. `mvn compile` до зелёной сборки.
4. Маркер `original/src/city/constants.done`.
5. После выполнения — архивация change (`openspec archive`).

Откат: вернуть `Constants.kt` из git (частичный порт), удалить маркер.

## Open Questions

Нет.