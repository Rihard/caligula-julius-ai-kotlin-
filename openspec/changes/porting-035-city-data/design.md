# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/data.c` (1054 строки) + `city/data.h` (18 строк):**
- `data.h:6–16` — 5 публичных функций: `city_data_init`,
  `city_data_init_scenario`, `city_data_init_campaign_mission`,
  `city_data_save_state`, `city_data_load_state` (последние две — по шесть
  параметров `buffer *`);
- `data.c` — 4 static-хелпера: `save_main_data` (52–527), `load_main_data`
  (529–1004) — посрочная сериализация всех полей `city_data_t`;
  `save_entry_exit` (1006–1015), `load_entry_exit` (1017–1026);
- `#include`: `city/constants.h` (`FESTIVAL_SMALL`), `city/data_private.h`
  (глобал `city_data`), `city/gods.h` (`city_gods_reset`, `MAX_GODS`),
  `game/difficulty.h` (`difficulty_adjust_money`), `scenario/property.h`
  (`scenario_initial_funds`), `core/buffer.h` (через `data.h`), `<string.h>`
  (`memset`);
- константы в теле: `RESOURCE_MIN` (`game/resource.h:32`), `RESOURCE_MAX`,
  `RESOURCE_MAX_FOOD`, `MAX_GODS` (`city/gods.h:3`), `FESTIVAL_SMALL`
  (`city/constants.h:41`), `GIFT_MODEST`/`GIFT_GENEROUS`/`GIFT_LAVISH`
  (анонимный enum `city/emperor.h:4–8`).

**Зависимости — что уже есть (проверено поиском по `src/main/kotlin`):**
- глобал `cityData` и 24 подструктуры (`CityData*`, все поля `var`, дефолты
  0) — `city/DataPrivate.kt` (полный порт, change 034);
- `FestivalSize.SMALL` — `city/Constants.kt:167` (порт `FESTIVAL_SMALL = 1`);
- `RESOURCE_MIN = 1`, `RESOURCE_MAX_FOOD = 7` — `game/Resource.kt:22,34`;
- `RESOURCE_MAX = 16` — `building/BuildingState.kt:40`;
- `Buffer` с `writeI8/I16/I32`, `writeU8/U16`, `readI8/I16/I32`, `readU8/
  U16`, `skip` — `core/Buffer.kt` (файл-заглушка, все методы no-op).

**Зависимости — чего нет (нужны заглушки):**
- `city/gods.h` — `city_gods_reset()` (`gods.h:6`) и `MAX_GODS` (`gods.h:3`):
  файла `city/Gods.kt` нет вовсе (в C-заголовке 12 объявлений, модулю `data.c`
  нужно два);
- `game/difficulty.h` — `difficulty_adjust_money(int)` (`difficulty.h:8`):
  файла `game/Difficulty.kt` нет вовсе (в C-заголовке 5 функций, нужно одну);
- `scenario/property.h` — `scenario_initial_funds()` (`property.h:60`):
  `scenario/Property.kt` существует (частичный порт: 3 константы климата +
  2 функции-заглушки), функции нет;
- `core/buffer.h` — `buffer_write_raw` (`buffer.h:90`) / `buffer_read_raw`
  (`buffer.h:141`): в `core/Buffer.kt` raw-методов нет;
- `city/emperor.h` — `GIFT_MODEST`/`GIFT_GENEROUS`/`GIFT_LAVISH`
  (`emperor.h:4–8`): в `city/Emperor.kt` есть только тип `EmperorGift`.

**C-потребители модуля:** `game/file.c`, `game/file_editor.c`,
`game/file_io.c` (save/load) — не портированы; Kotlin-потребителей функций
модуля пока нет.

## Goals / Non-Goals

**Goals:**
- Точный перенос `city/data.c` + `city/data.h` в один файл `Data.kt`: 5
  публичных функций + 4 static-хелпера, посрочная сериализация всех полей
  `city_data_t` в C-порядке;
- пять заглушек зависимостей (два новых файла-владельца, три дополнения к
  существующим) с KDoc «заглушка» и последствиями;
- `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реализация зависимостей: `city/gods.c`, `game/difficulty.c`,
  `scenario/property.c`, `core/buffer.c` — остаются неперенесёнными;
- Остальные объявления C-заголовков зависимостей (`city_gods_calculate_moods`
  и остальные 10 функций `gods.h`, остальные 4 функции `difficulty.h`,
  остальные ~25 функций `property.h`) — по правилу stubs-and-markers
  выписываются только нужные модулю объявления;
- Перевод C-потребителей (`game/file*.c`) — ещё не портированы.

## Decisions

### D1: `Data.kt` — новый файл, полный перенос

`city/Data.kt` отсутствует (модуль не перенесён, маркера нет) — создаётся
новый файл по скиллу `convert-c-to-kotlin`: KDoc файла-заголовка → функции в
C-порядке `data.c`. Альтернативы не рассматриваются: состояние файла
(отсутствует) однозначно определяет стратегию.

### D2: memset-0 в `cityDataInit` — переприсваивание 24 подструктур

C-функция начинается с `memset(&city_data, 0, sizeof(struct city_data_t))`
(`data.c:13`), но `cityData` — top-level `val` (D8 change 034), сам глобал не
переприсваивается. Все поля 24 подструктур `CityData` — `var` с дефолтами 0
(изменение 034), поэтому `cityData.building = CityDataBuilding()` и т.д.
даёт побайтовый аналог memset-0 для каждой подструктуры. Тело `cityDataInit`:
24 переприсваивания → дефолты полей C → `cityGodsReset()`. Альтернатива —
обнуление ~200 полей по отдельности: отклонена — дублирует дефолты
конструкторов и ломается при добавлении полей. Альтернатива — `var cityData`:
отклонена — смена контракта глобала (D8 change 034) ради одной функции.

### D3: `GIFT_*` — top-level `const val` в `city/Emperor.kt`

Анонимный enum `city/emperor.h:4–8` (без typedef-имени) → три константы
`const val GIFT_MODEST = 0`, `GIFT_GENEROUS = 1`, `GIFT_LAVISH = 2`
(UPPER_SNAKE_CASE, C-написание — type-mapping.md: «числовая константа модуля
→ `const val`»; прецедент — `TRADE_STATUS_IMPORT` в `city/Constants.kt:262`).
Используются как индексы `cityData.emperor.gifts[GIFT_MODEST]`
(`data.c:31–33,409–414`). Альтернатива — `enum class GiftSize`: отклонена —
имя класса пришлось бы выдумать (в C у enum нет тега), а потребителям
(`data.c`) нужны только числовые индексы.

### D4: `Buffer.writeRaw` / `readRaw` — сигнатура на `IntArray`

C-сигнатуры: `void buffer_write_raw(buffer*, const void *value, int size)` /
`int buffer_read_raw(buffer*, void *value, int max_size)` (`buffer.h:90,141`).
Единственный вызов в модуле — `other_player` (`int8_t[18068]` →
`IntArray(18068)` в Kotlin) с размером, равным размеру массива в байтах
(`data.c:54,531`). `void*` переосмысляется по вызывающему коду
(type-mapping.md): `fun writeRaw(values: IntArray, size: Int)` — записывает
`size` значений (по одному байту на значение при реальной реализации);
`fun readRaw(values: IntArray, size: Int): Int` — читает до `size` значений,
возвращает количество (C-возврат). Оба — методы-заглушки в существующем
`core/Buffer.kt` (no-op / 0, как все методы файла). Альтернатива —
ByteArray-сигнатура: отклонена — поле `otherPlayer` уже `IntArray` (правило
«Int везде», change 034), вызывающий код делал бы потерную конвертацию.
Альтернатива — цикл на месте вызова: отклонена — raw-семантика принадлежит
Buffer, в C это один вызов.

### D5: Заглушки зависимостей — два новых файла + три дополнения

По правилу «файл заглушки — тоже один на C-модуль» (stubs-and-markers.md):
- `city/Gods.kt` — **новый** файл-заглушка модуля `city/gods.c`:
  `const val MAX_GODS = 5` (`gods.h:3`) + `fun cityGodsReset()` (`gods.h:6`).
  Остальные 10 объявлений `gods.h` не переносятся — модулю `data.c` нужен
  только `city_gods_reset`;
- `game/Difficulty.kt` — **новый** файл-заглушка модуля `game/difficulty.c`:
  `fun difficultyAdjustMoney(money: Int): Int` (`difficulty.h:8`). Остальные
  4 функции `difficulty.h` — при порте модуля;
- `scenario/Property.kt` — существующий частичный порт дополняется
  `fun scenarioInitialFunds(): Int` (`property.h:60`) по образцу
  существующих функций-заглушек файла;
- `core/Buffer.kt` — существующий файл-заглушка дополняется методами
  `writeRaw`/`readRaw` (D4): `writeRaw` — после методов записи (после
  `writeI16`), `readRaw` — после методов чтения (после `readI16`), оба перед
  `skip` (в C `buffer.h:90,141` — запись/чтение raw-данных, `skip` —
  `buffer.h:148`);
- `city/Emperor.kt` — существующий файл-заглушка дополняется константами
  `GIFT_*` (D3) перед типом `EmperorGift` (порядок объявлений: константы →
  типы).

KDoc каждой заглушки: слово **заглушка**, C-файл реальной реализации, что
делает C, последствие. Альтернатива — объявить пять зависимостей внутри
`Data.kt`: отклонена — нарушение правила одного файла на C-модуль (типы и
функции принадлежат `gods.h`/`difficulty.h`/`property.h`/`buffer.h`/
`emperor.h`).

### D6: Возвращаемые значения заглушек

По правилу stubs-and-markers («возвращай значение, которое вернул бы C в
нетронутом состоянии»):
- `cityGodsReset()` — no-op: C сбрасывает настроение всех 5 богов в 50 и
  `angryMessageDelay` в 0 (`gods.c:23–38`). Последствие: `cityDataInit()` не
  сбрасывает богов до порта `city/gods.c` (поле `religion.gods` обнуляется
  memset-0 самого `cityDataInit`, но не инициализируется значением 50);
- `difficultyAdjustMoney(money)` — возвращает `money` как есть: C умножает на
  процент сложности (`calc_adjust_with_percentage`: 300/200/150/100/75,
  `difficulty.c:29–32`). Последствие: казна без поправки на сложность;
- `scenarioInitialFunds()` — возвращает 0: C возвращает
  `scenario.initialFunds` (`property.c:136–139`); в нетронутом static-
  сценарии поле равно 0 (нулевая инициализация). Последствие:
  `cityDataInitScenario()` кладёт в казну 0;
- `writeRaw`/`readRaw` — no-op / 0: как все методы `Buffer` до переноса
  `core/buffer.c`.

### D7: `FESTIVAL_SMALL` → `FestivalSize.SMALL.value`

`city_data.festival.selected.size = FESTIVAL_SMALL` (`data.c:30`) — поле
`size` подструктуры `festival.selected` имеет тип `Int` (`DataPrivate.kt`).
Присваивается `FestivalSize.SMALL.value` — существующий enum
`city/Constants.kt:167` (полный порт `festival_size`). Альтернатива —
литерал `1`: отклонён — C-имя константы должно сохраняться (правило
именования type-mapping.md).

### D8: Порядок объявлений в `Data.kt` — точный C-порядок `data.c`

KDoc файла-заголовка → `cityDataInit` → `cityDataInitScenario` →
`cityDataInitCampaignMission` → `private saveMainData` → `private
loadMainData` → `private saveEntryExit` → `private loadEntryExit` →
`cityDataSaveState` → `cityDataLoadState`. Static-хелперы стоят между
публичными функциями — так же, как в C (`data.c:52–1026`), а не вынесены в
начало файла (общий шаблон module-conventions.md уступает правилу «повторяй
порядок C-файла, это упрощает построчную сверку»).

### D9: Дефект буфера — отметка в KDoc сериализаторов

`core/Buffer.kt` — заглушка (все методы no-op), а после переноса
`core/buffer.c` в нём проявится дефект `checkSize` (type-mapping.md:
затенение свойства `size`, многострочный обмен не работает). `saveMainData`
пишет в буфер сотни значений — по правилу type-mapping.md это отмечается в
KDoc: побайтовая совместимость сейва и многострочный обмен заработают при
переносе `core/buffer.c`.

## Risks / Trade-offs

- [Модуль на 1054 строки, ~950 из них — посрочная сериализация] → риск
  пропустить/задвоить строку при переносе; снимается построчной сверкой с
  `data.c:52–1004` (правило «проверяй по C построчно») и одинаковой
  последовательностью вызовов в save/load.
- [`Buffer` — no-op заглушка (D4, D9)] → `cityDataSaveState`/`cityDataLoadState`
  пока ничего не сериализуют; принимается: байтовая совместимость — при
  переносе `core/buffer.c`, зафиксировано в KDoc.
- [`cityGodsReset()` — no-op (D6)] → `cityDataInit()` не выставляет богам
  настроение 50; принимается до порта `city/gods.c` — последствие записано в
  KDoc заглушки.
- [`difficultyAdjustMoney` — тождество (D6)] → казна без поправки на
  сложность; принимается до порта `game/difficulty.c`.
- [Сигнатура `writeRaw(IntArray, Int)` (D4)] → будущий перенос `core/buffer.c`
  обязан писать `size` байт (по одному на элемент); зафиксировано в KDoc
  метода.
- [Дополнения к трём существующим файлам (D5)] → риск задеть существующее
  поведение; снимается: только добавления объявлений, существующие функции/
  методы не меняются — проверяется компиляцией.
- [Откат] → тривиален: `git checkout` трёх дополняемых файлов + удаление
  `Data.kt`, `Gods.kt`, `Difficulty.kt` и маркера.

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/data.done` отсутствует;
   состояние `city/Data.kt` зафиксировано (отсутствует — стратегия «новый
   файл», D1).
2. `city/Gods.kt`: новый файл-заглушка — `MAX_GODS` + `cityGodsReset()` (D5,
   D6).
3. `game/Difficulty.kt`: новый файл-заглушка — `difficultyAdjustMoney()`
   (D5, D6).
4. `scenario/Property.kt`: добавить `scenarioInitialFunds()` (D5, D6).
5. `core/Buffer.kt`: добавить `writeRaw`/`readRaw` (D4, D6).
6. `city/Emperor.kt`: добавить константы `GIFT_*` (D3, D5).
7. `city/Data.kt`: полный перенос `data.c` + `data.h` (D1, D2, D7–D9).
8. `mvn compile` до зелёной сборки.
9. Маркер `original/src/city/data.done`.
10. После выполнения — архивация change (`openspec archive`).

Откат: вернуть три файла из git, удалить `Data.kt`, `Gods.kt`,
`Difficulty.kt` и маркер.

## Open Questions

Нет.