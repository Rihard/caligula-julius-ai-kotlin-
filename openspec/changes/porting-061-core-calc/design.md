# Design

## Context

См. proposal.md — Why. Состояние на момент планирования:

- `original/src/core/calc.c` — 228 строк, `calc.h` — 81 строка: 8 публичных
  функций + static `get_delta`. Includes — только `core/calc.h` (→
  `core/direction.h`, enum `direction_type`) и `<stdint.h>`. Модуль чистый:
  арифметика и сравнения, без состояния.
- `src/main/kotlin/com/bsl90/exp/julius/core/Calc.kt` существует (156 строк)
  — **частично заглушен**: `object Calc` с `calcPercentage` (→ 0, KDoc без
  явной пометки, но тело — заглушка); top-level `calcMaximumDistance` (→ 0,
  пометка «ЗАГЛУШКА» в теле), `calcDistanceWithPenalty` (реализован),
  `calcGeneralDirection` (реализован), `calcBound` (→ тождество, **заглушка**),
  `calcAdjustWithPercentage` (→ тождество, **заглушка**). Отсутствуют:
  `getDelta`, `calcMissileShooterDirection`, `calcMissileDirection`.
- `core/Direction.kt` — `DirectionType` перенесён (порт `direction_type` из
  `core/direction.h`), используется `calcGeneralDirection`.
- Kotlin-потребители (~23 файла: `building/*`, `city/*`) зовут
  `Calc.calcPercentage` (член object), `calcMaximumDistance`,
  `calcDistanceWithPenalty`, `calcGeneralDirection`, `calcBound`,
  `calcAdjustWithPercentage` (top-level). C-потребителей ~78 файлов
  (`building/*`, `city/*`, `figure/*`, `figuretype/*`, `window/*`,
  `platform/*`, `map/*`, `empire/*`, `game/*`, `graphics/*`, `input/*`,
  `scenario/*`, `widget/*`) — не портируются.
- `original/src/core/calc.done` отсутствует (`.done` в `core` — только
  `backtrace.done`, `buffer.done`).
- Соглашения — скилл `convert-c-to-kotlin` (`module-conventions.md`: один
  C-модуль — один `.kt`, KDoc на русском, `mvn compile` — вердикт;
  `type-mapping.md`: «`Int` везде»; `stubs-and-markers.md`) и прецеденты
  `porting-031…060`.

## Goals / Non-Goals

**Goals:**

- Семантическая транслитерация всех 9 функций C (8 публичных + static
  `get_delta`): та же логика ветвлений, те же пороги, тот же порядок
  объявлений.
- Сигнатуры и форма объявлений существующих членов сохранены — ~23
  Kotlin-файла-потребителя не меняются.
- Один переписываемый файл `core/Calc.kt`; ноль новых заглушек.
- Маркер `calc.done` + переименование файла задачи.

**Non-Goals:**

- Не портировать C-потребителей (`figure/*`, `window/*` и др.) — только
  модуль.
- Не править KDoc-пометки «Calc — заглушка» в ~23 файлах-потребителях
  (устаревают, но scope change — один файл Kotlin; прецедент
  `porting-060`).
- Не писать тесты — вердикт `mvn compile`.
- Не править C-исходники (кроме маркера `.done`).

## Decisions

### D1. `object Calc` сохраняется для `calcPercentage`; остальные — top-level

`module-conventions.md` называет `object Calc { fun ... }` антипаттерном,
но ~11 Kotlin-файлов зовут `Calc.calcPercentage(...)` как член object.
Прецедент `porting-060` (D2): «сигнатуры существующих методов сохраняются,
потребители не правятся» — правило задачи «каждая таска затрагивает не
более одного файла» не допускает правки ~11 файлов-потребителей в таске
конвертации. Член `Calc.calcPercentage` остаётся членом `object Calc` с
реальным телом; отклонение от конвенции фиксируется в KDoc файла.

- **Альтернатива: перенести `calcPercentage` в top-level `fun`** (по
  конвенции). Отклонена: сломала бы компиляцию ~11 файлов-потребителей
  (`Calc.calcPercentage` → `calcPercentage`) — второй и третий десяток
  файлов change при правиле «одна таска — один файл»; выгода косметическая.
- **Альтернатива: делегат в object** (`object Calc { fun calcPercentage(...)
  = calcPercentage(...) }` + top-level). Отклонена: два имени для одной C-
  функции без выигрыша; член object — единственное объявление.

### D2. `get_delta` → приватная top-level `fun getDelta`

Прямой порт static-функции (`calc.c:18–25`): `private fun getDelta(a: Int,
b: Int): Int` — модуль разности. Единственный вызывающий —
`calcMaximumDistance`. По `module-conventions.md`: static-хелперы —
`private fun` в том же файле.

### D3. `calcMissileDirection` возвращает `Int` (0–15), не enum

C-функция возвращает сырое число (`calc.h:68`: «number between 0 and 15»);
значения 0–15 не покрываются `DirectionType` (там 0–8 + служебные 9–11) и
нигде не сравниваются с enum. Правило «не изобретай API»: тип `Int`,
возвращаемые числа — литералы как в C. Kotlin-потребителей у функции пока
нет (C-потребители `figure/*` не портированы) — это не заглушка: член
повторяет C-функцию (прецедент `porting-060`: «нет точек вызова — не
ошибка»).

### D4. `calcMissileShooterDirection` возвращает `DirectionType`; вырожденная ветка сохранена

Порт `direction_type` (`calc.c:81–140`) с порогами `400`/`-400`. C-quirk:
при `xFrom == xTo && yFrom == yTo` срабатывает `else` ветка `yFrom < yTo`
и возвращается `DIR_0_TOP` (не `DIR_8_NONE`, как у `calcGeneralDirection`).
Правило «заметил баг C — сохрани поведение и опиши в KDoc»: вырожденная
ветка переносится как есть, зафиксирована в KDoc и в спеке.

### D5. Типы — «`Int` везде», без эмуляции переполнения

`int32_t` (`calc_bound`) → `Int` (`type-mapping.md`). C-quirk:
`calcPercentage` умножает `100 * value` до деления — при больших `value`
C переполняется; Kotlin `Int` тоже 32-битный, переполнение не эмулируется
(правило проекта). Расхождение/отсутствие эмуляции — в KDoc.

### D6. Структура файла и порядок объявлений

KDoc файла-заголовка (C-модули `core/calc.c` + `core/calc.h`, C-потребители,
устранение дефекта заглушки, отклонение D1) → `object Calc` с
`calcPercentage` (порядок C-файла: вторая функция) → top-level в порядке
`.c`: `calcAdjustWithPercentage`, `getDelta` (private),
`calcMaximumDistance`, `calcDistanceWithPenalty`, `calcGeneralDirection`,
`calcMissileShooterDirection`, `calcMissileDirection`, `calcBound`. Стиль
KDoc — по образцу текущих KDoc `Calc.kt` (ссылки на строки C, последствия)
и `core/Log.kt`.

## Risks / Trade-offs

- [Устаревший KDoc у потребителей] ~23 файла ссылаются на «Calc — заглушка»
  → приемлемо: пометки описывают состояние на момент их переноса;
  обновление — отдельный docs-проход (прецедент `porting-060`).
- [Смена поведения gameplay-логики] заглушки (0 / тождество) заменяются
  реальными формулами: налоги, рейтинги, распределение рабочих, расстояния
  кандидатов изменят значения → это и есть цель переноса; митигация —
  построчная транслитерация с C (`calc.c` — 228 строк, всё покрывается
  сверкой).
- [`calcPercentage` без пометки «заглушка» в текущем KDoc] формально
  «полная» функция по признаку `stubs-and-markers.md`, но тело `= 0` —
  заглушка; перенос переписывает его в любом случае (правило задачи 2:
  файл с пометками заглушек переписывается целиком).
- [Вырожденная ветка `DIR_0_TOP`] выглядит как баг переноса при сверке с
  `calcGeneralDirection` → митигация: KDoc + сценарий в спеке (D4).
- [Нет точек вызова у missile-функций] `calcMissileShooterDirection`/
  `calcMissileDirection` пока не вызывается ни из одного Kotlin-файла → не
  ошибка: члены повторяют C-функции; компиляция зелёная, маркер ставится
  (заглушка указывала бы на *другой* модуль — правило
  `stubs-and-markers.md`).

## Migration Plan

Порядок тасок (последовательно, каждая сразу помечается `- [x]`):
проверки (маркер `calc.done`, состояние `Calc.kt`, зависимости) →
переписывание `core/Calc.kt` → `mvn compile` → маркер `calc.done` →
переименование задачи в `core_calc_done.md`. Откат: `git checkout`
`Calc.kt` (частично заглушенная версия вернётся), удалить `calc.done`,
вернуть имя файла задачи — других правок нет.