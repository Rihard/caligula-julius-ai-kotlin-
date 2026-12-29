# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/emperor.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Emperor.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация: файл
  прочитан, стратегия для группы 3 выбрана (ожидаемо: заглушка → перезапись,
  D1).

## 2. Зависимости и заглушки

- [x] 2.1 `city/Message.kt`: добавить 9 констант (D5) — `MESSAGE_CITY_IN_DEBT
  = 16`, `MESSAGE_CITY_IN_DEBT_AGAIN = 17`, `MESSAGE_CITY_STILL_IN_DEBT = 18`,
  `MESSAGE_CAESAR_WRATH = 19`, `MESSAGE_CAESAR_ARMY_CONTINUE = 20`,
  `MESSAGE_CAESAR_ARMY_RETREAT = 21`, `MESSAGE_CAESAR_RESPECT_1 = 106`,
  `MESSAGE_CAESAR_RESPECT_2 = 107`, `MESSAGE_CAESAR_RESPECT_3 = 108` — порт
  `city/message.h:44–49,132–134`; top-level `const val` в C-написании, после
  существующей константы `MESSAGE_POPULATION_25000` и перед первой функцией
  файла; KDoc каждой — C-имя и строки `message.h`. Верификация: девять
  констант объявлены; существующие константы и функции файла не изменены.
- [x] 2.2 `city/Finance.kt`: добавить функции `cityFinanceProcessDonation(
  amount: Int)` (`city/finance.h:26`) и `cityFinanceCalculateTotals()`
  (`city/finance.h:36`) после существующих функций (D6) — заглушки (no-op,
  D7): KDoc — слово **заглушка**, C-файл `city/finance.c`, что делает C
  (`treasury += amount` и `this_year.income.donated += amount` —
  `finance.c:77–81`; пересчёт итогов доходов/расходов, `net_in_out`,
  `balance` и обнуление `tribute` — `finance.c:105–129`), последствие
  (пожертвования не попадают в казну; итоги не пересчитываются). Верификация:
  обе функции объявлены; существующие функции файла не изменены.
- [x] 2.3 `city/Ratings.kt`: добавить функции
  `cityRatingsReduceProsperityAfterBailout()` (`city/ratings.h:23`),
  `cityRatingsChangeFavor(amount: Int)` (`city/ratings.h:31`),
  `cityRatingsLimitFavor(maxFavor: Int)` (`city/ratings.h:37`) после
  `cityRatingsPeaceBuildingDestroyed` (D6) — заглушки (no-op, D7): KDoc —
  слово **заглушка**, C-файл `city/ratings.c`, что делает C (`prosperity -= 3`
  с нижним ограничением 0 и `prosperity_explanation = 8` — `ratings.c:58–65`;
  `favor = calc_bound(favor + amount, 0, 100)` — `ratings.c:100–103`;
  ограничение `favor` сверху — `ratings.c:116–121`), последствие (процветание
  не снижается после займа; милость не меняется; потолок милости не
  применяется). Верификация: три функции объявлены; существующая функция
  файла не изменена.
- [x] 2.4 `core/Calc.kt`: добавить функцию `calcBound(value: Int, min: Int,
  max: Int): Int` (`core/calc.h:79`) после существующих функций (D6) —
  заглушка (возвращает `value`, D7): KDoc — слово **заглушка**, C-файл
  `core/calc.c`, что делает C (зажимает `value` в диапазон `[min, max]` —
  `calc.c:219–228`), последствие (`cityEmperorSetDonationAmount` не ограничивает
  сумму сбережениями). Верификация: функция объявлена; существующие функции
  файла не изменены.
- [x] 2.5 `figure/Formation.kt`: добавить функции `formationCaesarPause()`
  (`figure/formation.h:150`) и `formationCaesarRetreat()`
  (`figure/formation.h:152`) после существующих функций (D6) — заглушки
  (no-op, D7): KDoc — слово **заглушка**, C-файл `figure/formation.c`, что
  делает C (выставляет `wait_ticks = 20` / `months_low_morale = 1` формациям
  `FIGURE_ENEMY_CAESAR_LEGIONARY` — `formation.c:186–193,195–202`), последствие
  (легионы Цезаря не паузируют и не отступают). Верификация: две функции
  объявлены; существующие функции файла не изменены.
- [x] 2.6 `scenario/Property.kt`: добавить функции `scenarioIsCustom()`
  (`scenario/property.h:12`), `scenarioStartingFavor()` (`property.h:23`),
  `scenarioStartingPersonalSavings()` (`property.h:24`),
  `scenarioPropertyPlayerRank()` (`property.h:54`), `scenarioRescueLoan()`
  (`property.h:62`) после `scenarioInitialFunds` (D6) — заглушки (возвращают
  0, D7): KDoc — слово **заглушка**, C-файл `scenario/property.c`, что делает
  C (возвращает `scenario.settings.is_custom` / `starting_favor` /
  `starting_personal_savings` / `scenario.player_rank` / `scenario.rescue_loan`
  — `property.c:6–9,51–54,56–59,121–124,141–144`; глобал `scenario` —
  нулевая инициализация, заполняется `scenario/scenario.c`, не перенесён),
  последствие (ветка кастомного сценария мертва; милость и сбережения стартуют
  с 0; спасательный заём 0). Верификация: пять функций объявлены;
  существующие функции файла не изменены.
- [x] 2.7 Создать `scenario/Invasion.kt` — новый файл-заглушка модуля
  `scenario/invasion.c` (+ `scenario/invasion.h`, D6): KDoc файла-заголовка
  (какому C-модулю соответствует, что перенесена только
  `scenarioInvasionStartFromCaesar`, нужная `city/emperor.c`) +
  `fun scenarioInvasionStartFromCaesar(size: Int): Int` (`scenario/invasion.h:17`)
  — заглушка (возвращает 0, D7): KDoc — слово **заглушка**, C-файл
  `scenario/invasion.c`, что делает C (`start_invasion(ENEMY_11_CAESAR, size,
  0, FORMATION_ATTACK_BEST_BUILDINGS, 24)` и `MESSAGE_CAESAR_ARMY_ATTACK` при
  успехе — `invasion.c:415–423`), последствие (вторжение Цезаря не стартует —
  обратный отсчёт обнуляется, но состояние волны не выставляется). Верификация:
  файл существует, содержит ровно одно объявление; KDoc содержит «заглушка»
  и ссылку на C-файл.

## 3. Конвертация

- [x] 3.1 Перезаписать `src/main/kotlin/com/bsl90/exp/julius/city/Emperor.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `city/emperor.c` +
  `city/emperor.h` в один файл в C-порядке (D1, D4, D8) — KDoc файла-заголовка;
  константы `GIFT_MODEST`/`GIFT_GENEROUS`/`GIFT_LAVISH` (`emperor.h:4–8`) и
  `SALARY_FOR_RANK` (`emperor.c:14` — top-level `val` на `IntArray`, D2); тип
  `EmperorGift` (`emperor.h:10–13`); 22 публичные функции + `private fun
  updateDebtState` / `private fun processCaesarInvasion` в C-порядке (D4);
  `cityEmperorGetGift` возвращает элемент массива `gifts[size]`, не копию (D3);
  стража `soldiersKilled != 0 && soldiersKilled >= size` (D8); KDoc на русском
  у каждой функции (C-имя, `@param`/`@return`, отсутствие проверки границ —
  D8). Верификация: файл содержит все 24 функции в C-порядке; структура
  соответствует спеке `porting-036-city-emperor`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `city/Emperor.kt`, `city/Message.kt`, `city/Finance.kt`,
  `city/Ratings.kt`, `core/Calc.kt`, `figure/Formation.kt`,
  `scenario/Property.kt`, `scenario/Invasion.kt`); при ошибках — исправить и
  повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/emperor.done`. Верификация:
  файл существует, размер 0 байт; оригинальный C-код более нигде не изменён
  (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.