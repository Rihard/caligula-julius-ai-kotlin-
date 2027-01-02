# Design

## Context

См. proposal.md — Why. Состояние на момент планирования:

- `original/src/core/direction.h` — 28 строк, **header-only** (`direction.c`
  у модуля нет): include-guard + anonymous-enum `direction_type`
  (`direction.h:12–26`) с 13 членами: 8 компасных направлений
  (`DIR_0_TOP` = 0 … `DIR_7_TOP_LEFT` = 7), `DIR_8_NONE` = 8,
  `DIR_FIGURE_AT_DESTINATION` = 8 (дубль значения), `DIR_FIGURE_REROUTE` = 9,
  `DIR_FIGURE_LOST` = 10, `DIR_FIGURE_ATTACK` = 11. Includes — **нет**.
- `src/main/kotlin/com/bsl90/exp/julius/core/Direction.kt` — **существует и
  реализован** (создан в коммите `8060138b` при конвертации building-
  модулей): `enum class DirectionType(val value: Int)` со всеми 13 членами,
  KDoc класса («порт enum `direction_type` из `core/direction.h`») и KDoc
  каждого члена (`/** DIR_0_TOP = 0 */` и т.д.). Пометки **заглушка** нет.
  KDoc файла-заголовка **нет** (файл начинается с `package` + KDoc enum).
- Kotlin-потребители `DirectionType` уже есть: `core/Calc.kt`
  (`calcGeneralDirection`, `calcMissileShooterDirection` — возвращают
  `DirectionType`), `building/Figure.kt`, `building/ConstructionRouted.kt`,
  `building/ConstructionBuilding.kt`, `building/Barracks.kt`,
  `figure/Formation.kt`, `city/View.kt` и др. Часть потребителей сравнивает
  через `.value` (`DirectionType.DIR_0_TOP.value`), часть использует члены
  напрямую.
- `original/src/core/direction.done` отсутствует (`.done` в `core` — только
  `backtrace.done`, `buffer.done`, `calc.done`, `config.done`, `dir.done`).
- Соглашения — скилл `convert-c-to-kotlin` (`module-conventions.md`: один
  C-модуль — один `.kt`; порядок объявлений — пункт 1: KDoc файла-заголовка;
  члены перечислений — `UPPER_SNAKE_CASE` как в C; KDoc на русском;
  `mvn compile` — вердикт; `type-mapping.md`: enum → `enum class`;
  `stubs-and-markers.md`: порядок заглушки зависимости) и прецеденты
  `porting-031…063`.

## Goals / Non-Goals

**Goals:**

- Верифицировать, что `core/Direction.kt` — полный порт `direction.h`: все
  13 членов с верными C-значениями (включая дубль 8), порядок как в C.
- Привести файл к конвенции: KDoc файла-заголовка (при отсутствии —
  добавить).
- Маркер `direction.done` + переименование файла задачи.

**Non-Goals:**

- Не портировать C-потребителей (`input/scroll.c`, `figure/figure.h`,
  `city/view.c`, `map/*`, `core/calc.h`, `game/orientation.c`,
  `widget/*`) — только модуль.
- Не писать тесты — вердикт `mvn compile`.
- Не править C-исходники (кроме маркера `.done`).
- Не менять форму `enum class DirectionType(val value: Int)` — потребители
  уже зависят от неё (D2).

## Decisions

### D1. Стратегия: верификация существующего файла, а не новый порт

Правило задачи 3 из `.agents/tasks/core_direction.md`: файл существует и в
KDoc нет пометки **заглушка** → «проверь что все реализовано». Ожидаемый
итог: построчная сверка 13 членов с `direction.h:12–26` (имена, значения,
порядок) + KDoc файла-заголовка (D3). Таска конвертации 3.1 — верификация с
минимальной правкой (только KDoc файла-заголовка, если его нет), а не
пересоздание файла.

- **Альтернатива: переписать файл с нуля** (правило задачи 2 для заглушек) —
  отклонено: пометки **заглушка** в KDoc нет, файл — полный порт; пересоздание
  ничего не улучшает, а риск сломать 7+ потребителей и потеряеть историю —
  реален.

### D2. Форма `enum class DirectionType(val value: Int)` сохраняется

C anonymous-enum `typedef enum { ... } direction_type` → Kotlin `enum class`
свойством `value: Int` (C-число). Потребители уже используют обе формы
доступа: члены напрямую (`DirectionType.DIR_0_TOP` в `Calc.kt`, `Figure.kt`)
и через `.value` для Int-сравнений (`ConstructionBuilding.kt`, `View.kt`).
Дубль значения 8 (`DIR_8_NONE` / `DIR_FIGURE_AT_DESTINATION`) — два разных
члена enum с одинаковым `value`: в C это две разные константы одного
перечисления, в Kotlin — два разных entry; `when` по enum различает их,
сравнение через `.value` — нет (как в C).

- **Альтернатива: `const val` для каждого члена** (прецедент anonymous-enum
  в `Io.kt`/`Dir.kt` — `NOT_LOCALIZED` и т.п.) — отклонено: там enum
  использовался как набор числовых флагов; здесь `direction_type` — тип
  (C-функции возвращают его как значение, `Calc.kt` — `DirectionType`), и
  существующая форма уже укоренена в потребителях. Правило «транслитерация,
  не улучшение» + правило задачи 3 (проверка, а не переделка).

### D3. KDoc файла-заголовка — добавить при отсутствии

`module-conventions.md`, порядок объявлений, пункт 1: KDoc файла-заголовка
(что это за модуль, какие `.h`/`.c` он заменяет). Текущий `Direction.kt` его
не имеет. Таска 3.1 добавляет: C-модуль `core/direction.h` (header-only,
`direction.c` нет), C-потребители — 13 файлов (справочно). Единственная
возможная правка тела файла в этом change.

- **Альтернатива: оставить как есть** — отклонено: конвенция + правило
  задачи 7 (хорошая документация); KDoc файла-заголовка — точка входа для
  будущих потребителей модуля.

### D4. Зависимостей нет — заглушки не создаются

`direction.h` не содержит includes; enum самодостаточен (члены — числовые
константы, ссылок на внешние типы нет). Категория 2 задач сводится к одной
read-only проверке (таска 2.1); таска создания заглушек не нужна.

### D5. Верификация состава — построчная сверка с `direction.h`

Порядок проверки (таска 3.1): 13 членов построчно против `direction.h:13–25`
(имя, значение, порядок); KDoc класса — имя C-перечисления `direction_type`;
KDoc каждого члена — C-имя + значение; KDoc файла-заголовка (D3). Финальный
вердикт — `mvn compile` (таска 4.1): подтверждает, что потребители
(`Calc.kt`, `Figure.kt`, `View.kt` и др.) не сломаны.

## Risks / Trade-offs

- [Таска конвертации может оказаться no-op] Если файл уже полный и KDoc
  файла-заголовка добавлен — правок тела нет → приемлемо: задача 3 —
  верификация (правило задачи 3 из `.agents/tasks/core_direction.md`);
  маркер пишется после зелёной компиляции, а не после «большого» диффа.
- [Дубль значения 8] Два entry с одинаковым `value` — `when` по enum
  различает `DIR_8_NONE` и `DIR_FIGURE_AT_DESTINATION`, а сравнение
  `.value == 8` — нет → поведение C сохранено (в C это тоже две константы с
  одним значением); зафиксировано в KDoc члена.
- [Потребители зависят от формы enum] Любая перестройка (например, `const
  val`) сломала бы 7+ файлов → митигация: D2 — форма сохраняется как есть;
  вердикт — `mvn compile`.
- [KDoc файла-заголовка — единственная правка] Единственный риск
  регрессии — опечатка в KDoc (компиляции не мешает) → приемлемо: KDoc не
  влияет на поведение; стиль — по образцу KDoc файла-заголовка
  `core/Dir.kt`/`core/Config.kt`.

## Migration Plan

Порядок тасок (последовательно, каждая сразу помечается `- [x]`): проверки
(маркер `direction.done`, состояние `Direction.kt`, зависимости) →
верификация/завершение `core/Direction.kt` → `mvn compile` → маркер
`direction.done` → переименование задачи в `core_direction_done.md`. Откат:
`git checkout` `Direction.kt`, удалить `direction.done`, вернуть имя файла
задачи — других правок нет.