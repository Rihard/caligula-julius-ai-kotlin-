# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Уже есть (использовать как есть):**
- `building/Building.kt`: `buildingGet(id)`, `MAX_BUILDINGS = 2000`, поля
  `Building` (`houseSize`, `houseTaxCoverage`, `housesCovered`, `state`, `type`,
  `data.house: HouseData?`);
- `building/Building.kt` (`HouseData`): все 18 счётчиков услуг (`theater`,
  `amphitheaterActor`, `amphitheaterGladiator`, `colosseumGladiator`,
  `colosseumLion`, `hippodrome`, `school`, `library`, `academy`, `barber`,
  `clinic`, `bathhouse`, `hospital`, `templeCeres`, `templeNeptune`,
  `templeMercury`, `templeMars`, `templeVenus`) и 4 агрегата (`entertainment`,
  `education`, `numGods`, `health`) — все `var Int`;
- `building/BuildingState.kt`: `BuildingState.IN_USE` / `UNUSED`;
- `building/Type.kt`: `BuildingType.TOWER`.

**Отсутствует (нужна заглушка):**
- `city/Culture.kt` — файла нет вообще: `city_culture_coverage_average_entertainment()`
  (`city/culture.h:13`, реализация `city/culture.c:45`) возвращает
  `(coverage.hippodrome + coverage.colosseum + coverage.amphitheater + coverage.theater) / 4`
  из static-структуры `coverage`, которую заполняет `city_culture_update_coverage`.
  В Kotlin-реализации модуль `city/culture.c` не портирован ни частично.

**Особенность C-хелпера:** `static void decay(unsigned char *value)` принимает
указатель на поле и мутирует его на месте. В Kotlin поля `HouseData` — `var Int`
по значению; аналога указателя нет, хелпер нужно выразить иначе (см. D1).

## Goals / Non-Goals

**Goals:**
- Точный перенос семантики `house_service.c` в один Kotlin-файл, сохраняя
  порядок обходов, границы циклов (`1..MAX_BUILDINGS - 1`) и условия пропуска;
- Минимальная заглушка зависимости — один файл на C-модуль, каждая таска правит
  ровно один файл;
- Компилируемый проект и `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реальная реализация `city/Culture.kt` (портируется позже вместе со своим
  C-модулем);
- Перенос остальных функций `city/culture.c` (нужна только одна);
- Изменение существующих Kotlin-файлов (заглушка — новый файл).

## Decisions

### D1: Хелпер `decay` — функция «значение → значение»

C-хелпер мутирует поле через указатель. В Kotlin — приватная функция
`private fun decay(value: Int): Int = if (value > 0) value - 1 else 0`, вызовы
вида `house.theater = decay(house.theater)`. Семантика идентична C (потолок 0,
шаг −1). Альтернатива — `private inline fun decayField(get: () -> Int, set: (Int) -> Unit)`
с лямбдами: ближе к указательной мутации, но добавляет по лямбде на каждый из
18 вызовов без выигрыша в семантике. Отклонена как более многословная.

### D2: `city/Culture.kt` — новый файл-заглушка с одной функцией

Создать `src/main/kotlin/com/bsl90/exp/julius/city/Culture.kt` по правилам
«один C-модуль — один .kt-файл»: KDoc файла-заголовка с пометкой, что это
заглушка модуля `city/culture.c` (+ `city/culture.h`), и одна функция
`cityCultureCoverageAverageEntertainment(): Int = 0`. Возвращаемое значение 0 —
то, что C вернул бы в нетронутом состоянии (static-структура `coverage`
инициализируется нулями до первого `city_culture_update_coverage`). Только то
объявление, которое нужно `HouseService.kt` — остальные функции `culture.c` не
переносить. Последствие: `base_entertainment = 0 / 5 = 0` → `entertainment`
дома считается только от бонусов зрелищ до переноса `city/culture.c`.

### D3: Доступ к `data.house` — `!!`

В C `b->data.house.theater` — union-доступ без проверки. В Kotlin
`BuildingData.house: HouseData?` (nullable). Образец проекта — `HouseEvolution.kt`
(`house.data.house!!.numGods`): в `HouseService.kt` после проверки
`state == IN_USE && houseSize != 0` использовать `b.data.house!!`. Альтернатива
— `?.let { }`: отклонена, так как `houseSize != 0` у жилого дома в `IN_USE`
гарантирует наличие ветки `house` (те же предположения, что в уже перенесённых
`HouseEvolution.kt` и `culture.c`).

### D4: Порядок работ

Сначала проверки (`.done`-маркер, состояние `HouseService.kt`), затем заглушка
(`city/Culture.kt`), затем конвертация (`HouseService.kt`), затем компиляция и
маркер. Таски выполняются последовательно, каждая сразу помечается выполненной
(требование файла задачи).

## Risks / Trade-offs

- [Заглушка `cityCultureCoverageAverageEntertainment() = 0` обнуляет базовое
  развлечение] → принято осознанно: `city/culture.c` не портирован; поведение
  восстановится при переносе модуля. Зафиксировать в KDoc заглушки и в KDoc
  `houseServiceCalculateCultureAggregates`.
- [`decay` через значение вместо указателя] → семантика тождественна (D1);
  риск только в порядке вычисления — в C каждый вызов мутирует поле сразу, в
  Kotlin присваивание тоже выполняется по порядку следования.
- [`housesCovered` — `short` в C, `Int` в Kotlin] → правило проекта «Int
  везде»; условие `<= 1 → 0` переносится дословно, сужение не эмулируется.
- [Цикл `1..MAX_BUILDINGS - 1` (i = 1, слот 0 не обходится)] → перенести
  дословно (`for (i in 1 until MAX_BUILDINGS)`), не «улучшая» границы.

## Open Questions

Нет. Все зависимости сверены по коду: единственная отсутствующая —
`cityCultureCoverageAverageEntertainment` (поиск по `src/main/kotlin` не дал
ни одного совпадения; `city/Culture.kt` отсутствует).