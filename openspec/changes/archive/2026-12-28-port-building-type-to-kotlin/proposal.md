# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `building/type.h` — заголовочный модуль с определениями типов
зданий: enum `building_type` (115 значений, 0..114 + helper-константа
`BUILDING_TYPE_MAX = 115`), enum `house_level` (20 уровней домов, 0..19) и
enum состояний здания `BUILDING_STATE_*` (7 значений). соответствующего
`type.c` нет — модуль только объявляет типы. Kotlin-файл
`building/Type.kt` **существует, но является заглушкой**: KDoc файла прямо
помечает его «ЗАГЛУШКА: перечислены только константы, используемые
портируемым кодом; полный набор (BUILDING_TYPE_MAX = 115 значений) будет
добавлен по мере переноса модулей». Фактически enum `BuildingType` содержит
почти все константы, но пропущена C-алиас-константа `BUILDING_HOUSE_SMALL_TENT
= 10` (алиас `BUILDING_HOUSE_VACANT_LOT`), и полностью отсутствует порт enum
`house_level` — уровни домов сейчас живут в потребителях как приватные
`const val` (`House.kt`, `HousePopulation.kt`, `HouseEvolution.kt`; в KDoc
`HouseEvolution.kt` прямо зафиксировано: «enum `house_level` в Kotlin не
перенесён»). Enum состояний здания уже портирован — `BuildingState` в
`BuildingState.kt` (перенесён туда по правилу «один C-модуль — один
`.kt`-файл», задокументировано в KDoc того файла). Маркера `type.done` в
`original/src/building/` нет.

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/building/Type.kt`
  (заглушка → полный порт `type.h`):
  - enum `BuildingType` — полный набор всех 115 значений C-перечисления
    `building_type` в C-порядке, включая недостающий алиас
    `HOUSE_SMALL_TENT(10)` (Kotlin допускает несколько записей с одинаковым
    `value` — правило алиасов из `type-mapping.md`); существующие записи,
    их значения и `fromValue` сохраняются;
  - новый enum `HouseLevel` — полный порт enum `house_level`
    (`type.h:135–156`): 20 уровней домов `SMALL_TENT(0)..LUXURY_PALACE(19)`
    + `fromValue`;
  - top-level `const val BUILDING_TYPE_MAX = 115` — остаётся;
  - enum состояний здания (`BUILDING_STATE_*`) **не дублируется** в `Type.kt`
    — он уже портирован как `BuildingState` в `BuildingState.kt`
    (`building_state`-модуль); в KDoc `Type.kt` — ссылка-указание;
  - KDoc-шапка файла: полный порт `type.h`, примечание про отсутствие
    `type.c`, примечание про алиас `HOUSE_VACANT_LOT = HOUSE_SMALL_TENT = 10`
    и про местоположение enum состояний.
- Маркер `original/src/building/type.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `building-type`: определения типов здания — полный набор констант
  `building_type` (числовые значения совпадают с C, алиасы — отдельные
  записи), уровни домов `house_level` (`HouseLevel`), helper-константа
  `BUILDING_TYPE_MAX`, поиск константы по числовому значению (`fromValue`);
  enum состояний здания — ссылка на уже портированный `BuildingState`.

### Modified Capabilities

Нет. Потребители `BuildingType` (`building-core`, `building-count`,
`building-house-evolution`, `building-state-serialization` и др.) только
используют существующие константы; порт только **добавляет** пропущенную
алиас-константу и новый enum `HouseLevel` — значения существующих записей не
меняются, требования их спеков не меняются. Приватные `const val` уровней
домов в `House.kt`/`HousePopulation.kt`/`HouseEvolution.kt` не удаляются
(правило «одна таска — один файл»; чистка — при портах/ревью этих модулей).

## Impact

- `src/main/kotlin/com/bsl90/exp/julius/building/Type.kt` —
  переписывается (заглушка → полный порт, один файл).
- `original/src/building/type.done` — новый пустой маркер.
- Зависимости: у `type.h` нет `#include` и нет функций — модуль
  самодостаточен, новых файлов зависимостей и заглушек **не требуется**.
  Связанные объявления, используемые как есть: `BuildingState`
  (`building/BuildingState.kt` — enum состояний из `type.h`, уже портирован).
- Наблюдаемое поведение: только добавления — `BuildingType.HOUSE_SMALL_TENT`
  и enum `HouseLevel` становятся доступны; `fromValue(10)` по-прежнему
  возвращает первую запись с значением 10 (`HOUSE_VACANT_LOT` — C-порядок
  объявления). Существующие вызовы не затронуты.
- Тесты не пишутся — критерий приёмки: успешная компиляция.