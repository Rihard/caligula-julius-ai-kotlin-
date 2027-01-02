# Proposal

## Why

Продолжается перенос игры Julius с C на Kotlin модуль за модулем (задача
`.agents/tasks/core_calc.md`). Модуль `core/calc` — чистые вычислительные
функции: проценты, расстояния, направления, зажим диапазона. Kotlin-файл
`core/Calc.kt` существует, но **является частично заглушенным** (правило
задачи 2: в KDoc есть пометки «ЗАГЛУШКА»/«**заглушка**»): из 8 публичных C-
функций реализованы только 2 (`calcDistanceWithPenalty`,
`calcGeneralDirection`); `calcPercentage` (→ 0), `calcMaximumDistance` (→ 0),
`calcBound` (→ тождество), `calcAdjustWithPercentage` (→ тождество) —
заглушки; `calcMissileShooterDirection` и `calcMissileDirection` и static-
хелпер `getDelta` вообще отсутствуют. Заглушки деградируют gameplay-логику
во многих портированных модулях: расчёт рабочих у зданий
(`building/warehouse`, `building/granary`, `building/figure`), налоги и
проценты казны (`city/finance`), рейтинги и настроение (`city/ratings`,
`city/sentiment`), здоровье (`city/health`), миграция (`city/migration`),
поиск кандидатов (`building/barracks`, `building/market`,
`building/maintenance`, `building/house_evolution`, `building/construction`).
Маркер `original/src/core/calc.done` отсутствует.

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/core/Calc.kt` — полный
  порт `core/calc.c` + `core/calc.h` в одном файле: 8 публичных функций +
  приватный `getDelta` (порт static `get_delta`), в порядке `.c`:
  `calcAdjustWithPercentage`, `calcPercentage`, `getDelta` (private),
  `calcMaximumDistance`, `calcDistanceWithPenalty`, `calcGeneralDirection`,
  `calcMissileShooterDirection`, `calcMissileDirection`, `calcBound`.
- Добавить отсутствующие сущности: `calcMissileShooterDirection` (порт
  `direction_type`-направления для стрелка), `calcMissileDirection` (порт
  числа 0–15 для ракеты), `getDelta` (private).
- Сохранить существующие сигнатуры и форму объявлений: `Calc.calcPercentage`
  остаётся членом `object Calc` (потребители зовут его как есть — ~11
  Kotlin-файлов), остальные — top-level `fun` (прецедент `porting-060`:
  сигнатуры сохраняются, потребители не правятся).
- Зависимости модуля — `core/direction.h` (`DirectionType` — уже перенесён
  в `core/Direction.kt`) и `<stdint.h>` (типы): внешних Kotlin-зависимостей
  нет, новых заглушек не требуется.
- По завершении — маркер `original/src/core/calc.done` и переименование
  задачи в `.agents/tasks/core_calc_done.md`.

## Capabilities

### New Capabilities

- `porting-061-core-calc`: модуль calc — чистые вычислительные функции
  (проценты, расстояния с штрафом, общее направление, направления стрелка
  и ракеты, зажим диапазона), перенос `core/calc.c` (+ `core/calc.h`) в
  `core/Calc.kt`; имя capability по соглашению
  `porting-NNN-<модуль>` (следующий номер после `porting-060-core-buffer`).

### Modified Capabilities

Нет — существующие требования не меняются: ~20 Kotlin-файлов-потребителей
(`building/*`, `city/*`) зовут функции с теми же сигнатурами (реализации
становятся реальными), C-исходники не правятся (кроме файла-маркера).

## Impact

- **Переписываемый файл**: `src/main/kotlin/com/bsl90/exp/julius/core/Calc.kt`
  (частично заглушенный, 156 строк → полный порт ~310 строк C-пары;
  единственный файл Kotlin, который меняется).
- **Новый маркер**: `original/src/core/calc.done` (пустой) — единственная
  допустимая правка в `original/`.
- **Задача**: `.agents/tasks/core_calc.md` →
  `.agents/tasks/core_calc_done.md`.
- **Kotlin-потребители** (справочно, не меняются): `building/Animation.kt`,
  `building/Barracks.kt`, `building/Construction.kt`,
  `building/ConstructionRouted.kt`, `building/Figure.kt`,
  `building/Granary.kt`, `building/HouseEvolution.kt`, `building/Industry.kt`,
  `building/Maintenance.kt`, `building/Market.kt`, `building/Warehouse.kt`,
  `city/Culture.kt`, `city/Emperor.kt`, `city/Finance.kt`,
  `city/Gods.kt`, `city/Health.kt`, `city/Labor.kt`, `city/Migration.kt`,
  `city/Military.kt`, `city/Population.kt`, `city/Ratings.kt`,
  `city/Resource.kt`, `city/Sentiment.kt` — после переноса их проценты,
  расстояния и зажимы диапазона становятся реально работающими (дефект
  «Calc — заглушка», зафиксированный в их KDoc, устраняется).
- **C-потребители** (справочно, ~78 файлов: `building/*`, `city/*`,
  `figure/*`, `figuretype/*`, `window/*`, `platform/*` и др.) — не
  портируются в этом change.
- **Зависимость**: `core/Direction.kt` (`DirectionType`) — уже перенесён,
  используется `calcGeneralDirection`/`calcMissileShooterDirection`; не
  меняется.
- **Тесты**: не пишутся; вердикт — `mvn compile`.