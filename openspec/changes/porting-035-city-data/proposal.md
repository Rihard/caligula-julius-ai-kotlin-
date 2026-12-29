# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/data.c` (+ `city/data.h`) — модуль данных города:
инициализация глобала `city_data` (memset-0 + дефолты, `data.c:11–36`),
сценарная и кампанийная инициализация (`data.c:38–50`) и сериализация всей
структуры `city_data_t` в шесть буферов save/load (`data.c:52–1054` — 5
публичных функций + 4 static-хелпера, 1054 строки). Это модуль, замыкающий
приватные данные города (change 034) на буфер: `city_data_save_state` /
`city_data_load_state` построчно переносят все 24 подструктуры `city_data_t`.

Kotlin-файл `city/Data.kt` отсутствует вовсе — модуль не перенесён. Маркера
`original/src/city/data.done` нет.

Вторая причина: у полного порта пять незакрытых зависимостей — `city_gods_reset`
и `MAX_GODS` (`city/gods.h:3,6`; файла `city/Gods.kt` нет вовсе),
`difficulty_adjust_money` (`game/difficulty.h:8`; файла `game/Difficulty.kt`
нет вовсе), `scenario_initial_funds` (`scenario/property.h:60`; в
`scenario/Property.kt` — частичный порт, функции нет), `buffer_write_raw` /
`buffer_read_raw` (`core/buffer.h:90,141`; в `core/Buffer.kt` — заглушка без
raw-методов) и константы размеров подарков `GIFT_MODEST`/`GIFT_GENEROUS`/
`GIFT_LAVISH` (`city/emperor.h:4–8`; в `city/Emperor.kt` — заглушка с типом
`EmperorGift`, констант нет). По правилу скилла `convert-c-to-kotlin` для них
нужны заглушки — иначе `Data.kt` не скомпилируется.

## What Changes

- `src/main/kotlin/com/bsl90/exp/julius/city/Data.kt` — **новый** файл: полный
  перенос `city/data.c` + `city/data.h` по скиллу `convert-c-to-kotlin`:
  - `cityDataInit()` — порт `city_data_init` (`data.c:11–36`): memset-0
    (переприсваивание 24 подструктур дефолтными конструкторами) + дефолты
    полей + `cityGodsReset()`;
  - `cityDataInitScenario()` — порт `city_data_init_scenario` (`data.c:38–45`):
    `difficultyAdjustMoney(scenarioInitialFunds())`;
  - `cityDataInitCampaignMission()` — порт `city_data_init_campaign_mission`
    (`data.c:47–50`);
  - `cityDataSaveState(...)` / `cityDataLoadState(...)` — порты публичных
    сериализаторов (`data.c:1028–1054`): шесть буферов (`main`, `faction`,
    `factionUnknown`, `graphOrder`, `entryExitXy`, `entryExitGridOffset`);
  - `private saveMainData` / `loadMainData` — порты static-хелперов
    построчной сериализации всех полей `city_data` (`data.c:52–1004`);
  - `private saveEntryExit` / `loadEntryExit` — порты static-хелперов
    entry/exit-флагов (`data.c:1006–1026`).
- `src/main/kotlin/com/bsl90/exp/julius/city/Gods.kt` — **новый**
  файл-заглушка модуля `city/gods.c` (+ `city/gods.h`): константа
  `MAX_GODS = 5` (`gods.h:3`) и функция `cityGodsReset()` (`gods.h:6`).
- `src/main/kotlin/com/bsl90/exp/julius/game/Difficulty.kt` — **новый**
  файл-заглушка модуля `game/difficulty.c` (+ `game/difficulty.h`): функция
  `difficultyAdjustMoney(money)` (`difficulty.h:8`).
- `src/main/kotlin/com/bsl90/exp/julius/scenario/Property.kt` — добавить
  функцию-заглушку `scenarioInitialFunds()` (`property.h:60`) к существующим
  функциям-заглушкам.
- `src/main/kotlin/com/bsl90/exp/julius/core/Buffer.kt` — добавить методы-
  заглушки `writeRaw` / `readRaw` (порты `buffer_write_raw` /
  `buffer_read_raw`, `core/buffer.h:90,141`) к существующим методам-заглушкам.
- `src/main/kotlin/com/bsl90/exp/julius/city/Emperor.kt` — добавить константы
  `GIFT_MODEST = 0`, `GIFT_GENEROUS = 1`, `GIFT_LAVISH = 2` (порт анонимного
  enum `city/emperor.h:4–8`) к существующему типу `EmperorGift`.
- Маркер `original/src/city/data.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-035-city-data`: модуль данных города — инициализация глобала
  `cityData` (memset-0 + дефолты + сброс богов), сценарная и кампанийная
  инициализация казны, save/load-сериализация всех 24 подструктур
  `city_data_t` в шесть буферов (публичные функции + static-хелперы),
  опора на заглушки зависимостей (`cityGodsReset`, `difficultyAdjustMoney`,
  `scenarioInitialFunds`, `Buffer.writeRaw`/`readRaw`, `GIFT_*`).

### Modified Capabilities

Нет. `city/Data.kt` не покрыт существующей спекой (31 спека — модули
`building/*` и `spec-naming`; файлы `DataPrivate.kt`, `Constants.kt`,
`Resource.kt` созданы как зависимости предыдущих change-ов и отдельной спеки
не имеют). Файлы-заглушки зависимостей (`Gods.kt`, `Difficulty.kt`,
`Property.kt`, `Buffer.kt`, `Emperor.kt`) только дополняются объявлениями —
требований существующих спек не меняют.

## Impact

- **Новые файлы:** `city/Data.kt` (порт модуля), `city/Gods.kt` (файл-
  заглушка), `game/Difficulty.kt` (файл-заглушка),
  `original/src/city/data.done` (маркер).
- **Изменяемые файлы:** `core/Buffer.kt` (+2 метода-заглушки),
  `city/Emperor.kt` (+3 константы), `scenario/Property.kt` (+1 функция-
  заглушка).
- **Зависимости модуля** (проверено по коду): глобал `cityData` и 24
  подструктуры (`city/DataPrivate.kt`, change 034), `FestivalSize.SMALL` —
  `city/Constants.kt` (порт `FESTIVAL_SMALL`), `RESOURCE_MIN` /
  `RESOURCE_MAX_FOOD` (`game/Resource.kt`), `RESOURCE_MAX`
  (`building/BuildingState.kt`), `Buffer` (`core/Buffer.kt`) — всё
  существует; отсутствуют только пять зависимостей, перечисленных в «Why».
- **Вызывающий код:** C-потребители функций модуля — `game/file.c`,
  `game/file_editor.c`, `game/file_io.c` (save/load) — ещё не портированы;
  Kotlin-потребителей `cityDataInit*` / `cityDataSaveState` /
  `cityDataLoadState` пока нет. Существующие потребители `cityData`
  (`city/Buildings.kt`, `city/Culture.kt`) не затрагиваются.
- **Тесты:** не пишутся; критерий приёмки — успешная компиляция
  (`mvn compile` или эквивалент).
- **Ограничение:** оригинальный C-код не модифицируется, кроме создания
  `.done`-маркера.