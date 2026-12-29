# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/figures.c` (95 строк) + `city/figures.h` (24 строки):**
- `figures.h:4–23` — 16 объявлений публичных функций; типов, enum и
  констант в заголовке нет;
- `figures.c` — 16 публичных функций, static-хелперов нет: сброс `reset`
  (5–16), шесть добавлений (18–50), бунт гладиаторов `set_gladiator_revolt`
  (52–55), шесть геттеров (57–85), `total_invading_enemies` (87–90) и
  `has_security_breach` (92–95);
- `#include` единственный: `city/data_private.h` (глобал `city_data`).

**Зависимости — что уже есть (проверено поиском по `src/main/kotlin`):**
- глобал `cityData` — `city/DataPrivate.kt:1777`; подструктура `figure` —
  `CityDataFigure` со всеми 7 полей модуля (`animals`, `attackingNatives`,
  `enemies`, `imperialSoldiers`, `rioters`, `soldiers`,
  `securityBreachDuration`, все `var`, дефолты 0) — `city/DataPrivate.kt:
  175–196` (полный порт, change 034).

**Зависимости — чего нет:** ничего. Единственная зависимость перенесена
полностью — заглушки не пишутся; группа «зависимости» в тасках сводится к
проверке наличия (read-only).

**Существующее состояние `city/Figures.kt`:** файл отсутствует (в
`src/main/kotlin/com/bsl90/exp/julius/city/` нет `Figures.kt`; поиск
`cityFigures|city_figures` по `src/main/kotlin` — 0 совпадений). Маркер
`original/src/city/figures.done` отсутствует.

**Потребители:** Kotlin-потребителей нет. C-потребители (не портированы) —
`figuretype/enemy.c`, `figuretype/soldier.c`, `figuretype/crime.c`,
`figuretype/animal.c`, `figuretype/native.c`, `figuretype/maintenance.c`,
`figure/formation_herd.c`, `figure/formation_legion.c`,
`figure/formation_enemy.c`, `figure/phrase.c`, `figure/sound.c`,
`figure/action.c`, `sound/music.c`, `sound/city.c`, `city/victory.c`,
`city/migration.c`, `window/advisor/military.c`, `window/advisor/chief.c`.

## Goals / Non-Goals

**Goals:**
- Точный перенос `city/figures.c` + `city/figures.h` в один файл
  `city/Figures.kt`: 16 публичных top-level `fun` в C-порядке;
- дословное сохранение трёх особенностей C-логики (D5) с пометкой в KDoc;
- `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реализация C-потребителей (`figuretype/*`, `figure/*`, `sound/*`,
  `window/advisor/*`, `city/victory.c`, `city/migration.c`) — не портированы;
- Исправление «странностей» C (`reset` не обнуляет `securityBreachDuration`,
  `set_gladiator_revolt` присваивает 10) — правило «заметил баг C — сохрани
  поведение и опиши его в KDoc».

## Decisions

### D1: `Figures.kt` — новый файл

`city/Figures.kt` отсутствует (правило задачи 1: перенести; правила 2–3 про
существующий файл не срабатывают). Файл пишется заново по скиллу
`convert-c-to-kotlin`: KDoc файла-заголовка → функции в C-порядке.
Альтернатива — не было: ни заглушки, ни частичного порта в репозитории нет.

### D2: Порядок объявлений — точный C-порядок `figures.c`

KDoc файла-заголовка → `cityFiguresReset` → `cityFiguresAddAnimal` →
`cityFiguresAddAttackingNative` → `cityFiguresAddEnemy` →
`cityFiguresAddImperialSoldier` → `cityFiguresAddRioter` →
`cityFiguresAddSoldier` → `cityFiguresSetGladiatorRevolt` →
`cityFiguresAnimals` → `cityFiguresAttackingNatives` →
`cityFiguresImperialSoldiers` → `cityFiguresEnemies` → `cityFiguresRioters`
→ `cityFiguresSoldiers` → `cityFiguresTotalInvadingEnemies` →
`cityFiguresHasSecurityBreach` (порядок `figures.c:5–95`; правило
«повторяй порядок C-файла, это упрощает построчную сверку», прецедент D2
change 038). Static-хелперов нет — `private`-объявлений в файле не будет.

### D3: Параметр `is_attacking` — `Int`, не `Boolean`

C-сигнатура `city_figures_add_rioter(int is_attacking)` (`figures.h:10`) →
`cityFiguresAddRioter(isAttacking: Int)` с проверкой `if (isAttacking != 0)`
(правило «`Int` везде»: C-`int`-параметры остаются `Int`, не сужаются до
`Boolean`; прецедент D5 change 038 — `cityFestivalSelectSize` возвращает
0/1 как C-`int`). Альтернатива — `isAttacking: Boolean`: отклонена — сужение
типа меняет сигнатуру относительно C и потребовалась бы при переносе
`figuretype/crime.c:201` (`city_figures_add_rioter(!f->targeted_by_figure_id)`
— C-`int`-логика) лишнее преобразование.

### D4: Заглушки не нужны — группа зависимостей только проверяется

Единственный `#include` модуля — `city/data_private.h`; глобал `cityData` с
`CityDataFigure` (все 7 полей) перенесён полностью (change 034). Поиск
`cityFigures|city_figures` по `src/main/kotlin` — 0 совпадений: ни одной
отсутствующей зависимости. По правилу stubs-and-markers.md («отсутствие
зависимости — норма») таска группы 2 — read-only проверка: каждая зависимость
найдена в файле-владельце; если проверка вскроет пробел — заглушка пишется
по правилу (KDoc **заглушка** + C-файл + последствия), но ожидаемо не нужна.

### D5: Дословный перенос трёх особенностей C-логики

Три места, где C-код нетривиален и легко «улучшается» молча:
1. `city_figures_reset` (`figures.c:13–15`) — `security_breach_duration`
   не обнуляется, а **уменьшается на 1** при значении > 0 (счётчики обнуляются,
   длительность тикается вниз — вызывается из `figure/action.c:113`);
2. `city_figures_set_gladiator_revolt` (`figures.c:54`) —
   `attacking_natives = 10` — **присваивание**, не инкремент;
3. `city_figures_add_attacking_native` (`figures.c:25–26`) — сначала
   `security_breach_duration = 10`, потом инкремент счётчика.
Все три переносятся дословно; каждая — пометка в KDoc функции («не обнуляет,
а уменьшает», «присваивание, не инкремент») по правилу «заметил баг C —
сохрани поведение и опиши его в KDoc».

## Risks / Trade-offs

- [`reset` — уменьшение вместо обнуления длительности (D5)] → риск «починить»
  в 0 при переносе; снимается построчной сверкой с `figures.c:13–15` и KDoc.
- [`set_gladiator_revolt` — присваивание 10 (D5)] → риск перепутать с
  инкрементом (соседние функции — адды); снимается построчной сверкой.
- [`isAttacking: Int` (D3)] → вызывающий код обязан передавать 0/1, а не
  `Boolean`; принимается: единообразие с C и правилом «`Int` везде».
- [Откат] → тривиален: удаление `city/Figures.kt` + маркера
  `original/src/city/figures.done` (единственные два новых файла).

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/figures.done`
   отсутствует; состояние `city/Figures.kt` зафиксировано (отсутствует —
   стратегия «новый файл», D1).
2. Проверка зависимостей (read-only): `cityData` (`DataPrivate.kt:1777`) и
   `CityDataFigure` со всеми 7 полями (`DataPrivate.kt:175–196`) —
   присутствуют; отсутствующих зависимостей нет (D4).
3. `city/Figures.kt`: полный перенос `figures.c` + `figures.h` (D1–D5).
4. `mvn compile` до зелёной сборки.
5. Маркер `original/src/city/figures.done`.
6. После выполнения — архивация change (`openspec archive`).

Откат: удалить `city/Figures.kt` и маркер.

## Open Questions

Нет.