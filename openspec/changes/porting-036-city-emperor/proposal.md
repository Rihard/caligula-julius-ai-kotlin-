# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/emperor.c` (+ `city/emperor.h`) — модуль императора:
подарки императору трёх размеров (стоимость от личных сбережений, штраф за
«передозировку» подарками — `emperor.c:197–263`), машина состояний долга города
(спасательный заём, состояния 0–4 по 12 месяцев — `emperor.c:33–86`), вторжение
Цезаря (предупреждения, волны 32/64/96/144 солдат, отступление —
`emperor.c:88–154`), жалованье по рангу (`SALARY_FOR_RANK[11]`,
`emperor.c:14`) и личные сбережения с пожертвованиями в казну. 333 строки:
22 публичные функции + 2 static-хелпера.

Kotlin-файл `city/Emperor.kt` существует, но является **заглушкой** (KDoc:
«файл-заглушка модуля `city/emperor.c`»): перенесены только константы
`GIFT_MODEST`/`GIFT_GENEROUS`/`GIFT_LAVISH` и тип `EmperorGift` — добавлены в
change 035 как зависимость `Data.kt`. Маркера `original/src/city/emperor.done`
нет. По правилу задачи (KDoc-заглушка → переписать) файл переносится заново.

Вторая причина: у полного порта 14 незакрытых зависимостей и 9 констант
сообщений — `city_finance_process_donation` / `city_finance_calculate_totals`
(`city/finance.h:26,36`; в `city/Finance.kt` — заглушка без этих функций),
`city_ratings_reduce_prosperity_after_bailout` / `city_ratings_change_favor` /
`city_ratings_limit_favor` (`city/ratings.h:23,31,37`; в `city/Ratings.kt` —
заглушка без них), `calc_bound` (`core/calc.h:79`; в `core/Calc.kt` нет),
`formation_caesar_pause` / `formation_caesar_retreat` (`figure/formation.h:150,152`;
в `figure/Formation.kt` нет), `scenario_is_custom` / `scenario_starting_favor` /
`scenario_starting_personal_savings` / `scenario_property_player_rank` /
`scenario_rescue_loan` (`scenario/property.h:12,23,24,54,62`; в
`scenario/Property.kt` нет), `scenario_invasion_start_from_caesar`
(`scenario/invasion.h:17`; файла `scenario/Invasion.kt` нет вовсе) и девять
констант `MESSAGE_CITY_IN_DEBT`…`MESSAGE_CAESAR_RESPECT_3`
(`city/message.h:44–49,132–134`; в `city/Message.kt` нет). По правилу скилла
`convert-c-to-kotlin` для них нужны заглушки — иначе `Emperor.kt` не
скомпилируется.

## What Changes

- `src/main/kotlin/com/bsl90/exp/julius/city/Emperor.kt` — **перезапись**
  существующей заглушки: полный перенос `city/emperor.c` + `city/emperor.h` по
  скиллу `convert-c-to-kotlin`:
  - константы `GIFT_MODEST`/`GIFT_GENEROUS`/`GIFT_LAVISH` (порт анонимного
    enum `emperor.h:4–8` — сохраняются как есть) и `SALARY_FOR_RANK`
    (`emperor.c:14`);
  - тип `EmperorGift` (порт typedef `emperor_gift`, `emperor.h:10–13` —
    сохраняется как есть);
  - 22 публичные функции + 2 static-хелпера (`updateDebtState`,
    `processCaesarInvasion` — `private fun`) в C-порядке `emperor.c`.
- `src/main/kotlin/com/bsl90/exp/julius/city/Message.kt` — добавить 9
  констант `MESSAGE_CITY_IN_DEBT = 16`, `MESSAGE_CITY_IN_DEBT_AGAIN = 17`,
  `MESSAGE_CITY_STILL_IN_DEBT = 18`, `MESSAGE_CAESAR_WRATH = 19`,
  `MESSAGE_CAESAR_ARMY_CONTINUE = 20`, `MESSAGE_CAESAR_ARMY_RETREAT = 21`,
  `MESSAGE_CAESAR_RESPECT_1 = 106`, `MESSAGE_CAESAR_RESPECT_2 = 107`,
  `MESSAGE_CAESAR_RESPECT_3 = 108` (порт `city/message.h:44–49,132–134`).
- `src/main/kotlin/com/bsl90/exp/julius/city/Finance.kt` — добавить функции-
  заглушки `cityFinanceProcessDonation(amount)` (`finance.h:26`) и
  `cityFinanceCalculateTotals()` (`finance.h:36`) к существующим
  функциям-заглушкам.
- `src/main/kotlin/com/bsl90/exp/julius/city/Ratings.kt` — добавить функции-
  заглушки `cityRatingsReduceProsperityAfterBailout()` (`ratings.h:23`),
  `cityRatingsChangeFavor(amount)` (`ratings.h:31`),
  `cityRatingsLimitFavor(maxFavor)` (`ratings.h:37`).
- `src/main/kotlin/com/bsl90/exp/julius/core/Calc.kt` — добавить функцию-
  заглушку `calcBound(value, min, max)` (`calc.h:79`).
- `src/main/kotlin/com/bsl90/exp/julius/figure/Formation.kt` — добавить
  функции-заглушки `formationCaesarPause()` (`formation.h:150`) и
  `formationCaesarRetreat()` (`formation.h:152`).
- `src/main/kotlin/com/bsl90/exp/julius/scenario/Property.kt` — добавить
  функции-заглушки `scenarioIsCustom()` (`property.h:12`),
  `scenarioStartingFavor()` (`property.h:23`),
  `scenarioStartingPersonalSavings()` (`property.h:24`),
  `scenarioPropertyPlayerRank()` (`property.h:54`),
  `scenarioRescueLoan()` (`property.h:62`).
- `src/main/kotlin/com/bsl90/exp/julius/scenario/Invasion.kt` — **новый**
  файл-заглушка модуля `scenario/invasion.c` (+ `scenario/invasion.h`):
  функция `scenarioInvasionStartFromCaesar(size)` (`invasion.h:17`).
- Маркер `original/src/city/emperor.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-036-city-emperor`: модуль императора — сценарная инициализация
  (милость, сбережения, ранг, жалованье), месячный апдейт (машина состояний
  долга с спасательным займом + вторжение Цезаря с волнами и отступлением),
  подарки (стоимость, выбор, отправка, штраф за передозировку), жалованье по
  рангу, личные сбережения и пожертвования в казну, опора на заглушки
  зависимостей (`cityFinance*`, `cityRatings*`, `calcBound`,
  `formationCaesar*`, `scenario*`, `MESSAGE_*`).

### Modified Capabilities

Нет. `city/Emperor.kt` не покрыт существующей спекой (31 спека — модули
`building/*` и `spec-naming`; файл создан как зависимость change 035).
Файлы-заглушки зависимостей (`Message.kt`, `Finance.kt`, `Ratings.kt`,
`Calc.kt`, `Formation.kt`, `Property.kt`) только дополняются объявлениями —
требований существующих спек не меняют.

## Impact

- **Новые файлы:** `scenario/Invasion.kt` (файл-заглушка),
  `original/src/city/emperor.done` (маркер).
- **Перезаписываемый файл:** `city/Emperor.kt` (заглушка → полный порт).
- **Изменяемые файлы:** `city/Message.kt` (+9 констант), `city/Finance.kt`
  (+2 функции-заглушки), `city/Ratings.kt` (+3 функции-заглушки),
  `core/Calc.kt` (+1 функция-заглушка), `figure/Formation.kt` (+2 функции-
  заглушки), `scenario/Property.kt` (+5 функций-заглушек).
- **Зависимости модуля** (проверено по коду): глобал `cityData` и подструктуры
  `emperor` (все 11 полей + вложенная `Invasion`), `finance.treasury`,
  `ratings.favor`, `figure.imperialSoldiers` — `city/DataPrivate.kt` (change
  034); `cityMessagePost` — `city/Message.kt:203`; `gameTimeDay` —
  `game/Time.kt:30` (заглушка); `difficultyAdjustMoney` — `game/Difficulty.kt:39`
  (заглушка); `GIFT_*` и `EmperorGift` — `city/Emperor.kt` (переносятся в
  рамках перезаписи). Отсутствуют 14 зависимостей и 9 констант,
  перечисленных в «Why».
- **Вызывающий код:** C-потребители функций модуля — `figure/figure.c`,
  `window/gift_to_emperor.c`, `window/advisor/imperial.c`,
  `window/mission_end.c`, `window/set_salary.c`, `window/donate_to_city.c`,
  `game/tick.c`, `game/file.c` — ещё не портированы; Kotlin-потребителей
  `cityEmperor*` пока нет. Существующие потребители `Emperor.kt`
  (`city/Data.kt` — константы `GIFT_*`, `city/DataPrivate.kt` — тип
  `EmperorGift`) не затрагиваются: перезапись их сохраняет.
- **Тесты:** не пишутся; критерий приёмки — успешная компиляция
  (`mvn compile` или эквивалент).
- **Ограничение:** оригинальный C-код не модифицируется, кроме создания
  `.done`-маркера.