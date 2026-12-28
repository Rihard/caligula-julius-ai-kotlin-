# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `building/model.c` (+ `model.h`) — статистическая модель
зданий и домов: две C-структуры (`model_building` — стоимость, желательность,
работники; `model_house` — 17 полей требований и параметров эволюции дома),
загрузка из игрового файла `c3_model.txt` (`model_load` — парсинг байтового
буфера с поиском маркеров `ALL BUILDINGS`/`ALL HOUSES`, проверкой числа
строк 130 + 20 и поочерёдным чтением значений) и реестр доступа
(`model_get_building`/`model_get_house`). Kotlin-файл `building/Model.kt`
**существует, но является заглушкой** (частичные `ModelBuilding`/`ModelHouse`
без полей `desirabilityStep`/`prosperity`/`taxMultiplier` и `ModelRegistry`,
возвращающий экземпляры по умолчанию — KDoc помечен «ЗАГЛУШКА»), маркера
`model.done` в `original/src/building/` нет. Вызывающий код уже есть:
`ModelRegistry.modelGetBuilding`/`modelGetHouse` используются из
`building/Construction.kt`, `building/ConstructionRouted.kt`,
`building/ConstructionWarning.kt`, `building/Granary.kt`,
`building/HouseEvolution.kt`, `building/HousePopulation.kt`,
`building/Figure.kt`, `building/Animation.kt` — все они получают нули.
C-вызывающий `model_load` (`game/game.c:101`) ещё не портирован.

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/building/Model.kt`
  (заглушка → полный порт): `model.c` + `model.h` в одном файле — константы
  `TMP_BUFFER_SIZE = 100000`, `NUM_BUILDINGS = 130`, `NUM_HOUSES = 20`,
  полные `data class ModelBuilding` (6 полей) и `data class ModelHouse`
  (17 полей), байтовые маркеры `ALL_BUILDINGS`/`ALL_HOUSES`, статические
  массивы моделей, 5 приватных static-хелперов парсинга (`stringsEqual`,
  `indexOfString`, `indexOf`, `skipNonDigits`, `getValue`) и 3 публичные
  функции (`modelLoad`, `modelGetBuilding`, `modelGetHouse`) — с
  KDoc-документацией каждого объявления.
- `core/StringTools.kt` (**новый файл**): частичный порт `core/string.c` —
  `stringLength` и `stringToInt` (чистые функции без зависимостей, C-реализация
  тривиальна и не требует порта других модулей).
- `core/Log.kt` (**новый файл**): заглушки `logInfo`/`logError`
  (`core/log.h:15,23`) — no-op до порта `core/log.c`.
- `core/Io.kt` (**новый файл**): заглушка `ioReadFileIntoBuffer`
  (`core/io.h:19`, возвращает 0 — «файл не найден») и константа
  `NOT_LOCALIZED = 0` (`core/dir.h:10`) до порта `core/io.c`.
- Маркер `original/src/building/model.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `building-model`: поведение модуля моделей зданий и домов — статические
  модели (`ModelBuilding` — стоимость, желательность, работники; `ModelHouse` —
  требования и параметры эволюции), загрузка из `c3_model.txt` (поиск
  байтовых маркеров, проверка числа строк 150, поочерёдный парсинг 130 зданий
  и 20 домов с пропуском дублей, C-особенности парсера: 1-based `indexOf`/
  `indexOfString`, safeguard 1000 в `skipNonDigits`, продвижение после запятой)
  и реестр доступа по типу здания / уровню дома без проверки границ.

### Modified Capabilities

Нет. `building-core` (реестр зданий) и потребители `ModelRegistry`
(`building-house-evolution` и др.) только вызывают функции реестра; после
порта они получают те же нулевые модели (загрузка падает на заглушке
`ioReadFileIntoBuffer`) — наблюдаемое поведение вызывающего кода не меняется.
Добавление трёх файлов зависимостей в `core/` — реализационные дополнения.

## Impact

- `src/main/kotlin/com/bsl90/exp/julius/building/Model.kt` — переписывается
  (заглушка → полный порт, один файл).
- `src/main/kotlin/com/bsl90/exp/julius/core/StringTools.kt` — новый файл
  (частичный порт `core/string.c`: две чистые функции).
- `src/main/kotlin/com/bsl90/exp/julius/core/Log.kt` — новый файл (две
  заглушки).
- `src/main/kotlin/com/bsl90/exp/julius/core/Io.kt` — новый файл (заглушка +
  константа `NOT_LOCALIZED`).
- `original/src/building/model.done` — новый пустой маркер.
- Зависимости, используемые как есть: enum `BuildingType`
  (`building/Type.kt`); `house_level` — как `Int` (прецедент:
  `Building.subtypeHouseLevel`, `ModelRegistry.modelGetHouse(level: Int)`).
- Тесты не пишутся — критерий приёмки: успешная компиляция.