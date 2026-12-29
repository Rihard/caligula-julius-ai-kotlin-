# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/emperor.c` (333 строки) + `city/emperor.h` (54 строки):**
- `emperor.h:4–8` — анонимный enum `GIFT_MODEST = 0` / `GIFT_GENEROUS = 1` /
  `GIFT_LAVISH = 2`;
- `emperor.h:10–13` — typedef `emperor_gift { int id; int cost; }`;
- `emperor.h:15–52` — 22 публичных функции;
- `emperor.c:14` — `const int SALARY_FOR_RANK[11] = {0, 2, 5, 8, 12, 20, 30,
  40, 60, 80, 100}` (в заголовке не объявлена);
- `emperor.c` — 2 static-хелпера: `update_debt_state` (33–86),
  `process_caesar_invasion` (88–154);
- `#include`: `city/data_private.h` (глобал `city_data`), `city/finance.h`,
  `city/message.h`, `city/ratings.h`, `core/calc.h`, `figure/formation.h`,
  `game/difficulty.h`, `game/time.h`, `scenario/property.h`,
  `scenario/invasion.h`.

**Зависимости — что уже есть (проверено поиском по `src/main/kotlin`):**
- глобал `cityData` и подструктуры `emperor` (11 полей + вложенная `Invasion`
  с 7 полями — все `var`, дефолты 0), `finance.treasury`, `ratings.favor`,
  `figure.imperialSoldiers` — `city/DataPrivate.kt` (полный порт, change 034);
- `cityMessagePost(usePopup, messageType, param1, param2)` —
  `city/Message.kt:203` (заглушка, no-op);
- `gameTimeDay()` — `game/Time.kt:30` (заглушка, возвращает 0);
- `difficultyAdjustMoney(money)` — `game/Difficulty.kt:39` (заглушка,
  возвращает `money`);
- `GIFT_MODEST`/`GIFT_GENEROUS`/`GIFT_LAVISH` и тип `EmperorGift` —
  `city/Emperor.kt` (заглушка, добавлены change 035; потребляются
  `city/Data.kt:95–97` и `city/DataPrivate.kt:228`).

**Зависимости — чего нет (нужны заглушки):**
- `city/finance.h` — `city_finance_process_donation(int)` (`finance.h:26`),
  `city_finance_calculate_totals()` (`finance.h:36`): в `city/Finance.kt`
  (файл-заглушка) есть `FinanceOverview` и 5 других функций, этих двух нет;
- `city/ratings.h` — `city_ratings_reduce_prosperity_after_bailout()`
  (`ratings.h:23`), `city_ratings_change_favor(int)` (`ratings.h:31`),
  `city_ratings_limit_favor(int)` (`ratings.h:37`): в `city/Ratings.kt`
  (файл-заглушка) есть только `cityRatingsPeaceBuildingDestroyed`;
- `core/calc.h` — `calc_bound(int32_t, int32_t, int32_t)` (`calc.h:79`): в
  `core/Calc.kt` (частичный порт) есть `calcPercentage`,
  `calcMaximumDistance`, `calcDistanceWithPenalty`, `calcGeneralDirection`;
- `figure/formation.h` — `formation_caesar_pause()` (`formation.h:150`),
  `formation_caesar_retreat()` (`formation.h:152`): в `figure/Formation.kt`
  (файл-заглушка) есть 6 функций, этих двух нет;
- `scenario/property.h` — `scenario_is_custom()` (`property.h:12`),
  `scenario_starting_favor()` (`property.h:23`),
  `scenario_starting_personal_savings()` (`property.h:24`),
  `scenario_property_player_rank()` (`property.h:54`),
  `scenario_rescue_loan()` (`property.h:62`): в `scenario/Property.kt`
  (частичный порт: 3 константы климата + 3 функции-заглушки) нет ни одной;
- `scenario/invasion.h` — `scenario_invasion_start_from_caesar(int)`
  (`invasion.h:17`): файла `scenario/Invasion.kt` нет вовсе;
- `city/message.h` — константы `MESSAGE_CITY_IN_DEBT = 16`,
  `MESSAGE_CITY_IN_DEBT_AGAIN = 17`, `MESSAGE_CITY_STILL_IN_DEBT = 18`,
  `MESSAGE_CAESAR_WRATH = 19`, `MESSAGE_CAESAR_ARMY_CONTINUE = 20`,
  `MESSAGE_CAESAR_ARMY_RETREAT = 21` (`message.h:44–49`),
  `MESSAGE_CAESAR_RESPECT_1/2/3 = 106/107/108` (`message.h:132–134`): в
  `city/Message.kt` есть 13 других констант `MESSAGE_*`, этих девяти нет.

**C-потребители модуля:** `figure/figure.c`, `window/gift_to_emperor.c`,
`window/advisor/imperial.c`, `window/mission_end.c`, `window/set_salary.c`,
`window/donate_to_city.c`, `game/tick.c`, `game/file.c` — ни один не
портирован (маркеров `.done` нет); Kotlin-потребителей `cityEmperor*` пока нет.

## Goals / Non-Goals

**Goals:**
- Точный перенос `city/emperor.c` + `city/emperor.h` в один файл `Emperor.kt`:
  22 публичные функции + 2 static-хелпера в C-порядке, константы и тип из
  `.h`;
- 14 заглушек зависимостей и 9 констант сообщений (один новый файл-владелец,
  шесть дополнений к существующим) с KDoc «заглушка» и последствиями;
- `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реализация зависимостей: `city/finance.c`, `city/ratings.c`, `core/calc.c`,
  `figure/formation.c`, `scenario/property.c`, `scenario/invasion.c`,
  `city/message.c` — остаются неперенесёнными;
- Остальные объявления C-заголовков зависимостей (остальные ~30 функций
  `finance.h`/`ratings.h`/`property.h`/`invasion.h`, остальные ~100 констант
  `message.h`) — по правилу stubs-and-markers выписываются только нужные
  модулю объявления;
- Перевод C-потребителей (`window/*`, `game/tick.c`, `game/file.c`,
  `figure/figure.c`) — ещё не портированы.

## Decisions

### D1: `Emperor.kt` — перезапись существующей заглушки

`city/Emperor.kt` существует, в KDoc файла — «файл-заглушка модуля
`city/emperor.c`» (правило задачи 2: заглушка → переписать). Новый файл
пишется заново по скиллу `convert-c-to-kotlin`: KDoc файла-заголовка →
константы → тип → функции в C-порядке. Константы `GIFT_*` и тип `EmperorGift`
входят в перенос как объявления `emperor.h` (D4) — потребители `Data.kt` и
`DataPrivate.kt` их не теряют. Альтернатива — дописать функции к существующему
файлу, сохранив его KDoc-заголовок: отклонена — заголовок должен смениться с
«заглушка» на «порт», а порядок объявлений диктуется C-файлом.

### D2: `SALARY_FOR_RANK` — top-level `val` на `IntArray`

C-массив `const int SALARY_FOR_RANK[11]` (`emperor.c:14`) →
`val SALARY_FOR_RANK = intArrayOf(0, 2, 5, 8, 12, 20, 30, 40, 60, 80, 100)`:
`const val` для массива не бывает (только примитивы), имя сохраняется в
C-написании (type-mapping.md: «имя сохраняется, потому что по нему C-код ищется
в проекте»). В C объявление не `static` (внешнее linkage) → public top-level,
хотя используется только внутри модуля. Альтернатива — `private val`:
отклонена — C-видимость внешняя; альтернатива — `IntArray`-поле объекта:
отклонена — module-conventions.md не заводит `object` ради одной таблицы.

### D3: `cityEmperorGetGift` — возврат элемента массива

C-сигнатура `const emperor_gift *city_emperor_get_gift(int size)` возвращает
указатель на элемент `city_data.emperor.gifts[size]` (`emperor.c:187–190`).
По type-mapping.md («`struct*` на элемент глобального массива → тот же
`var`-объект `data class`, мутируется на месте») →
`fun cityEmperorGetGift(size: Int): EmperorGift = cityData.emperor.gifts[size]`
— возвращается сам элемент, не копия. Проверки границ нет (в C её нет).
Альтернатива — копия через `.copy()`: отклонена — C-потребители
(`window/gift_to_emperor.c`) мутируют подарок на месте, копия отвязала бы её
(ловушка `copy()` из type-mapping.md).

### D4: Порядок объявлений в `Emperor.kt` — точный C-порядок `emperor.c`

KDoc файла-заголовка → константы `GIFT_*` (`emperor.h:4–8`) →
`SALARY_FOR_RANK` (`emperor.c:14`) → тип `EmperorGift` (`emperor.h:10–13`) →
`cityEmperorInitScenario` → `private updateDebtState` →
`private processCaesarInvasion` → `cityEmperorUpdate` → … →
`cityEmperorMarkSoldierKilled`. Static-хелперы стоят между публичными
функциями — так же, как в C (`emperor.c:33,88`), а не вынесены в начало файла
(прецедент D8 change 035: общий шаблон module-conventions.md уступает правилу
«повторяй порядок C-файла, это упрощает построчную сверку»). Порядок
`.h`-объявлений не используется: в нём `calculate_gift_costs` стоит перед
`set_gift_size`, а в `.c` — наоборот; следование `.c`-порядку сохраняет
построчную сверку.

### D5: Константы `MESSAGE_*` — порт в `city/Message.kt`

Девять констант из `city/message.h:44–49,132–134` переносятся в файл своего
C-владельца (`city/message.h` → `city/Message.kt`) как top-level
`const val` в C-написании (прецедент — существующие 13 констант `MESSAGE_*`
того же файла). Ставятся после последней существующей константы
(`MESSAGE_POPULATION_25000`) и перед первой функцией файла. Альтернатива —
объявить их внутри `Emperor.kt`: отклонена — нарушение правила одного файла
на C-модуль (константы принадлежат `message.h`, а не `emperor.h`).

### D6: Заглушки зависимостей — один новый файл + шесть дополнений

По правилу «файл заглушки — тоже один на C-модуль» (stubs-and-markers.md):
- `scenario/Invasion.kt` — **новый** файл-заглушка модуля `scenario/invasion.c`:
  `fun scenarioInvasionStartFromCaesar(size: Int): Int` (`invasion.h:17`).
  Остальные объявления `invasion.h` не переносятся — модулю `emperor.c` нужен
  только этот вызов;
- `city/Finance.kt` — существующий файл-заглушка дополняется
  `cityFinanceProcessDonation(amount: Int)` и `cityFinanceCalculateTotals()`
  после существующих функций;
- `city/Ratings.kt` — дополняется тремя функциями после
  `cityRatingsPeaceBuildingDestroyed`;
- `core/Calc.kt` — дополняется `calcBound(value: Int, min: Int, max: Int): Int`
  после существующих функций;
- `figure/Formation.kt` — дополняется `formationCaesarPause()` и
  `formationCaesarRetreat()` после существующих функций;
- `scenario/Property.kt` — дополняется пятью функциями после
  `scenarioInitialFunds()` (по образцу существующих функций-заглушек файла);
- `city/Message.kt` — дополняется девятью константами (D5).

KDoc каждой заглушки: слово **заглушка**, C-файл реальной реализации, что
делает C, последствие. Альтернатива — объявить все зависимости внутри
`Emperor.kt`: отклонена — то же правило одного файла на C-модуль (типы и
функции принадлежат `finance.h`/`ratings.h`/`calc.h`/`formation.h`/
`property.h`/`invasion.h`/`message.h`).

### D7: Возвращаемые значения заглушек

По правилу stubs-and-markers («возвращай значение, которое вернул бы C в
нетронутом состоянии»):
- `cityFinanceProcessDonation(amount)` — no-op: C прибавляет `amount` к
  `treasury` и `this_year.income.donated` (`finance.c:77–81`). Последствие:
  пожертвования (спасательный заём, donate) не попадают в казну;
- `cityFinanceCalculateTotals()` — no-op: C пересчитывает итоги доходов/
  расходов, `net_in_out`, `balance` и обнуляет `tribute` (`finance.c:105–129`).
  Последствие: итоги финансов не пересчитываются;
- `cityRatingsReduceProsperityAfterBailout()` — no-op: C снижает
  `prosperity` на 3 (не ниже 0) и ставит `prosperity_explanation = 8`
  (`ratings.c:58–65`). Последствие: процветание не снижается после займа;
- `cityRatingsChangeFavor(amount)` — no-op: C ставит
  `favor = calc_bound(favor + amount, 0, 100)` (`ratings.c:100–103`).
  Последствие: милость не меняется (подарки, долги, разгром Цезаря);
- `cityRatingsLimitFavor(maxFavor)` — no-op: C ограничивает `favor` сверху
  (`ratings.c:116–121`). Последствие: потолок милости не применяется;
- `calcBound(value, min, max)` — возвращает `value` как есть: C зажимает
  значение в `[min, max]` (`calc.c:219–228`). Последствие:
  `cityEmperorSetDonationAmount` не ограничивает сумму сбережениями.
  Прецедент — `difficultyAdjustMoney` (изменение 035: тождество вместо 0);
- `formationCaesarPause()` / `formationCaesarRetreat()` — no-op: C выставляют
  `wait_ticks = 20` / `months_low_morale = 1` формациям
  `FIGURE_ENEMY_CAESAR_LEGIONARY` (`formation.c:186–193,195–202`).
  Последствие: легионы Цезаря не паузируют и не отступают;
- `scenarioIsCustom()` — 0: C возвращает `scenario.settings.is_custom`
  (`property.c:6–9`); глобал `scenario` — нулевая инициализация, заполняется
  `scenario/scenario.c` (не перенесён). Последствие: ветка кастомного
  сценария в `cityEmperorInitScenario` мертва;
- `scenarioStartingFavor()` — 0: C возвращает `scenario.settings.starting_favor`
  (`property.c:51–54`); нетронутый глобал — 0. Последствие: милость стартует
  с 0;
- `scenarioStartingPersonalSavings()` — 0: C возвращает
  `scenario.settings.starting_personal_savings` (`property.c:56–59`).
  Последствие: сбережения стартуют с 0;
- `scenarioPropertyPlayerRank()` — 0: C возвращает `scenario.player_rank`
  (`property.c:121–124`). Последствие: кастомная ветка ставит ранг 0 (мертва,
  пока `scenarioIsCustom() == 0`);
- `scenarioRescueLoan()` — 0: C возвращает `scenario.rescue_loan`
  (`property.c:141–144`). Последствие: спасательный заём равен 0;
- `scenarioInvasionStartFromCaesar(size)` — 0: C вызывает
  `start_invasion(ENEMY_11_CAESAR, size, 0, FORMATION_ATTACK_BEST_BUILDINGS,
  24)` и возвращает 1 при успехе (`invasion.c:415–423`); 0 — «вторжение не
  началось» (карта/формации не портированы). Последствие: вторжение Цезаря не
  стартует — обратный отсчёт обнуляется, но состояние волны не выставляется.

### D8: Детали переноса — стражи C, границы, ветвления

- `process_caesar_invasion`: стража `soldiers_killed && soldiers_killed >=
  size` (`emperor.c:107–108`) защищает от `size == 0` (`0 >= 0` — истина): в
  Kotlin — `soldiersKilled != 0 && soldiersKilled >= size`;
- `city_emperor_salary_for_rank` и `city_emperor_get_gift` — без проверки
  границ (C-индексация массива): переносится как есть, расхождение (в Kotlin
  вне диапазона — исключение) отмечается в KDoc;
- `city_emperor_send_gift`: цепочка `if/else if` по `gift_overdose_penalty`
  (0–3, при `>= 4` — без бонуса) переносится последовательными `if`-ветками в
  C-порядке; целочисленное деление в `calculate_gift_costs` — как в C
  (`/` у `Int`);
- `update_debt_state`: ранний `return` при `treasury >= 0` сохраняется
  (module-conventions.md: «ранний return, как в C-`if (...) return x;`»);
  инкремент `months_in_debt` под условием `game_time_day() == 0` — как в C
  (при существующей заглушке `gameTimeDay() == 0` всегда истина — апдейт
  вызывается раз в месяц, поведение совпадает);
- `city_emperor_init_scenario`: локальная переменная `salary_rank` и
  ограничение `> 10` переносится дословно, включая двойной вызов
  `scenarioPropertyPlayerRank()` в кастомной ветке (C не кэширует).

## Risks / Trade-offs

- [Машина состояний долга и вторжение — ~120 ветвлений
  (`emperor.c:33–154`)] → риск пропустить/перепутать ветвь; снимается
  построчной сверкой с C (правило «проверяй по C построчно»).
- [Все заглушки — no-op / 0 / тождество (D7)] → спасательный заём 0, милость
  не меняется, вторжение не стартует; принимается до портов `city/finance.c`,
  `city/ratings.c`, `core/calc.c`, `figure/formation.c`, `scenario/*.c` —
  последствия записаны в KDoc каждой заглушки.
- [`gameTimeDay()` — существующая заглушка, всегда 0] → `months_in_debt`
  инкрементится при каждом вызове `updateDebtState` (в C — только первый день
  месяца); принимается: `cityEmperorUpdate` вызывается раз в месяц
  (`game/tick.c`), поведение совпадает — отмечено в D8.
- [Перезапись `Emperor.kt` (D1)] → риск потерять `GIFT_*`/`EmperorGift`
  (потребляются `Data.kt`/`DataPrivate.kt`); снимается: оба объявления входят
  в перенос как часть `emperor.h` (D4), проверяется компиляцией.
- [Дополнения к шести существующим файлам (D6)] → риск задеть существующее
  поведение; снимается: только добавления объявлений, существующие функции/
  константы не меняются — проверяется компиляцией.
- [Откат] → тривиален: `git checkout` семи файлов (`Emperor.kt`, `Message.kt`,
  `Finance.kt`, `Ratings.kt`, `Calc.kt`, `Formation.kt`, `Property.kt`) +
  удаление `Invasion.kt` и маркера.

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/emperor.done`
   отсутствует; состояние `city/Emperor.kt` зафиксировано (заглушка —
   стратегия «перезапись», D1).
2. `city/Message.kt`: добавить 9 констант `MESSAGE_*` (D5).
3. `city/Finance.kt`: добавить `cityFinanceProcessDonation`,
   `cityFinanceCalculateTotals` (D6, D7).
4. `city/Ratings.kt`: добавить `cityRatingsReduceProsperityAfterBailout`,
   `cityRatingsChangeFavor`, `cityRatingsLimitFavor` (D6, D7).
5. `core/Calc.kt`: добавить `calcBound` (D6, D7).
6. `figure/Formation.kt`: добавить `formationCaesarPause`,
   `formationCaesarRetreat` (D6, D7).
7. `scenario/Property.kt`: добавить `scenarioIsCustom`,
   `scenarioStartingFavor`, `scenarioStartingPersonalSavings`,
   `scenarioPropertyPlayerRank`, `scenarioRescueLoan` (D6, D7).
8. `scenario/Invasion.kt`: новый файл-заглушка —
   `scenarioInvasionStartFromCaesar` (D6, D7).
9. `city/Emperor.kt`: полный перенос `emperor.c` + `emperor.h` (D1–D4, D8).
10. `mvn compile` до зелёной сборки.
11. Маркер `original/src/city/emperor.done`.
12. После выполнения — архивация change (`openspec archive`).

Откат: вернуть семь файлов из git, удалить `scenario/Invasion.kt` и маркер.

## Open Questions

Нет.