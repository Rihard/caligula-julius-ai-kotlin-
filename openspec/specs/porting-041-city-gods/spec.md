# porting-041-city-gods Specification

## Purpose

Религиозный модуль города Julius: сброс богов, благословения и порчи пяти
богов (Церера, Нептун, Меркурий, Марс, Венера), ежемесячное обновление
настроений с гневными ударами и гневными сообщениями, расчёт целевого
настроения по покрытию религии, храмам и населению, поиск наименьшего
счастливого бога и геттеры состояния богов — порт модуля `city/gods.c`
(+ `city/gods.h`) на Kotlin.

## Requirements

### Requirement: Файл модуля `city/Gods.kt`

Весь модуль `city/gods.c` + `city/gods.h` SHALL жить в одном Kotlin-файле
`city/Gods.kt`: KDoc файла-заголовка → `MAX_GODS` → 11 публичных функций и
4 `private`-хелпера в C-порядке `gods.c`. Существующая заглушка файла
переписывается; `MAX_GODS` сохраняется как есть.

#### Scenario: Состав файла

- **WHEN** прочитан `city/Gods.kt`
- **THEN** файл содержит `MAX_GODS`, все 11 публичных функций модуля
  (`cityGodsReset`, `cityGodsResetNeptuneBlessing`,
  `cityGodsCalculateMoods`, `cityGodsCalculateLeastHappy`,
  `cityGodHappiness`, `cityGodWrathBolts`, `cityGodMonthsSinceFestival`,
  `cityGodLeastHappy`, `cityGodSpiritOfMarsPower`,
  `cityGodSpiritOfMarsMarkUsed`, `cityGodNeptuneCreateShipwreckFlotsam`)
  и 4 `private`-хелпера (`performBlessing`, `performSmallCurse`,
  `performLargeCurse`, `updateGodMoods`) в C-порядке `gods.c`; других
  файлов модуля не создаётся

#### Scenario: Заглушка заменена реализацией

- **WHEN** прочитан `city/Gods.kt` после переноса
- **THEN** ни одна функция модуля не помечена **заглушкой** в KDoc;
  существующая `cityGodsReset` имеет то же имя и реальное тело

### Requirement: Сброс богов

Модуль SHALL определить `cityGodsReset()` и `cityGodsResetNeptuneBlessing()`
— порты `gods.c:23–43`: сброс всех полей пяти богов и задержки гневного
сообщения, а также сброс флага двойной торговли Нептуна.

#### Scenario: Полный сброс

- **WHEN** вызван `cityGodsReset()`
- **THEN** у каждого из `MAX_GODS` богов `targetHappiness` и `happiness`
  равны 50, `wrathBolts`, `blessingDone`, `smallCurseDone`, `unused1..3` и
  `monthsSinceFestival` равны 0; `religion.angryMessageDelay` равен 0
  (`gods.c:23–38`)

#### Scenario: Сброс благословения Нептуна

- **WHEN** вызван `cityGodsResetNeptuneBlessing()`
- **THEN** `religion.neptuneDoubleTradeActive` равен 0 (`gods.c:40–43`)

### Requirement: Благословение богов

Модуль SHALL определить `private fun performBlessing(god)` — порт
`gods.c:45–69`: сообщение о благословении и эффект бога — благословение
ферм (Церера), флаг двойной торговли (Нептун), благословение амбаров
(Меркурий), дух Марса силой 10 (Марс), +25 настроения (Венера).

#### Scenario: Эффекты благословения

- **WHEN** вызван `performBlessing(god)` для каждого бога
- **THEN** posted сообщение `MESSAGE_BLESSING_FROM_<бог>` и выполнен
  эффект: `buildingBlessFarms()` (CERES), `neptuneDoubleTradeActive = 1`
  (NEPTUNE), `buildingGranaryBless()` (MERCURY), `marsSpiritPower = 10`
  (MARS), `citySentimentChangeHappiness(25)` (VENUS) (`gods.c:45–69`)

### Requirement: Малая порча богов

Модуль SHALL определить `private fun performSmallCurse(god)` — порт
`gods.c:71–102`: сообщение и малая порча бога — порча ферм (Церера),
потопление кораблей (Нептун), порча складов (Меркурий), вторжение с Марса
или сообщение «нет военных» (Марс), потолок настроения 50, −5 настроения и
−10 здоровья (Венера).

#### Scenario: Эффекты малой порчи

- **WHEN** вызван `performSmallCurse(god)` для каждого бога
- **THEN** posted сообщение `MESSAGE_<бог>_IS_UPSET` и выполнена малая
  порча: `buildingCurseFarms(0)` (CERES), `figureSinkAllShips()` +
  `neptuneSankShips = 1` (NEPTUNE), `buildingGranaryWarehouseCurse(0)`
  (MERCURY), `scenarioInvasionStartFromMars()` с сообщением
  `MESSAGE_MARS_IS_UPSET` или `MESSAGE_WRATH_OF_MARS_NO_MILITARY` (MARS),
  `citySentimentSetMaxHappiness(50)` + `citySentimentChangeHappiness(-5)` +
  `cityHealthChange(-10)` + `citySentimentUpdate()` (VENUS) (`gods.c:71–102`)

### Requirement: Большая порча богов

Модуль SHALL определить `private fun performLargeCurse(god): Int` — порт
`gods.c:104–150`: сообщение и большая порча бога; возвращает 0 только при
нептунской порче без морских путей, иначе 1.

#### Scenario: Эффекты большой порчи

- **WHEN** вызван `performLargeCurse(god)` для каждого бога
- **THEN** posted сообщение `MESSAGE_WRATH_OF_<бог>` и выполнена большая
  порча: `buildingCurseFarms(1)` (CERES), `figureSinkAllShips()` +
  `neptuneSankShips = 1` + `cityTradeStartSeaTradeProblems(80)` (NEPTUNE),
  `buildingGranaryWarehouseCurse(1)` (MERCURY), `formationLegionCurse()` с
  вторжением или сообщением «нет военных» (MARS), `citySentimentSetMaxHappiness(40)`
  + `citySentimentChangeHappiness(-10)` + здоровье −50/−40/−20 по порогам
  `health.value` 80/60 + `venusCurseActive = 1` + `citySentimentUpdate()`
  (VENUS); возвращено 1 (`gods.c:104–150`)

#### Scenario: Нептун без морских путей

- **WHEN** вызван `performLargeCurse(NEPTUNE)` при
  `cityData.trade.numSeaRoutes <= 0`
- **THEN** posted `MESSAGE_WRATH_OF_NEPTUNE_NO_SEA_TRADE`, возвращено 0;
  корабли не тонут, `seaTradeProblemDuration` не изменяется (`gods.c:112–115`)

### Requirement: Ежемесячное обновление настроений `updateGodMoods`

Модуль SHALL определить `private fun updateGodMoods()` — порт
`gods.c:152–248`: движение настроения бога к целевому на ±1, накопление
гневных ударов по настроению, а раз в месяц (при `gameTimeDay() == 0`) —
благословение при настроении 100, малая порча при `wrathBolts >= 20`,
большая порча при `wrathBolts >= 50` (после 3 месяцев с фестиваля) и
гневные сообщения при минимальном настроении < 30.

#### Scenario: Движение настроения и сброс флагов

- **WHEN** выполнена `updateGodMoods()`
- **THEN** у каждого бога `happiness` увеличено на 1 при
  `happiness < targetHappiness`, уменьшено на 1 при `happiness >
  targetHappiness`; при `scenarioIsTutorial1()` настроение не ниже 50; при
  `happiness > 50` сброшен `smallCurseDone`, при `happiness < 50` сброшен
  `blessingDone` (`gods.c:154–172`)

#### Scenario: Накопление гневных ударов

- **WHEN** выполнена `updateGodMoods()` и выбран бог
  `randomByte() & 7 < MAX_GODS`
- **THEN** при `happiness >= 50` его `wrathBolts` обнулён; иначе при
  `happiness < 40` увеличен на 1 (`happiness >= 20`), 2 (`happiness >= 10`)
  или 5 (иначе), с зажимом сверху 50 (`gods.c:174–191`)

#### Scenario: Месячная обработка

- **WHEN** выполнена `updateGodMoods()` при `gameTimeDay() == 0`
- **THEN** `monthsSinceFestival` увеличен у всех богов; при
  `godId >= MAX_GODS` он заменён на `cityGodsCalculateLeastHappy() - 1`
  (если функция вернула 1); при `settingGodsEnabled() == 0` обработка
  прервана (`gods.c:192–207`)

#### Scenario: Благословение и порчи месяца

- **WHEN** выполнена месячная обработка при `settingGodsEnabled() != 0` и
  выбран бог `godId < MAX_GODS`
- **THEN** при `happiness >= 100` и `!blessingDone` — `blessingDone = 1` и
  `performBlessing`; иначе при `wrathBolts >= 20`, `!smallCurseDone` и
  `monthsSinceFestival > 3` — `smallCurseDone = 1`, `wrathBolts = 0`,
  `happiness += 12` и `performSmallCurse`; иначе при `wrathBolts >= 50` и
  `monthsSinceFestival > 3` — при `scenarioCampaignRank() < 4` и
  `!scenarioIsCustom()` сброс `smallCurseDone` и выход, иначе `wrathBolts =
  0`, `happiness += 30` и `performLargeCurse` (при возврате 0 — выход)
  (`gods.c:208–230`)

#### Scenario: Гневные сообщения

- **WHEN** выполнена месячная обработка до конца
- **THEN** найдено минимальное настроение; при `angryMessageDelay > 0` оно
  уменьшено на 1; иначе при минимуме < 30 — `angryMessageDelay = 20` и
  сообщение `MESSAGE_GODS_WRATHFUL` (минимум < 10) или
  `MESSAGE_GODS_UNHAPPY` (`gods.c:232–247`)

### Requirement: Расчёт целевого настроения `cityGodsCalculateMoods`

Модуль SHALL определить `cityGodsCalculateMoods(updateMoods)` — порт
`gods.c:250–339`: целевое настроение каждого бога = покрытие религии +
штраф за месяцы без фестиваля (макс. 40) + бонус/штраф бога с наибольшим и
наименьшим числом храмов, зажатое в `[minHappiness, 100]` по населению; при
`updateMoods != 0` вызывается `updateGodMoods()`.

#### Scenario: Покрытие религии и штраф фестиваля

- **WHEN** вызван `cityGodsCalculateMoods(0)`
- **THEN** `targetHappiness` каждого бога равен `cityCultureCoverageReligion(god)`
  плюс `12 - min(monthsSinceFestival, 40)` (`gods.c:253–255,299–305`)

#### Scenario: Бонус и штраф храмов

- **WHEN** выполнено подсчёта храмов по богам (малый + большой храм)
- **THEN** бог с наибольшим числом храмов (при индексе < 4) получает
  `targetHappiness = 100` при значении >= 50, иначе `+= 50`; бог с
  наименьшим числом храмов (при индексе < 4) получает `-= 25`; ничьи
  фиксируются константой `TIE` (`gods.c:257–297,307–317`)

#### Scenario: Зажим по населению

- **WHEN** рассчитан нижний порог настроения по населению
- **THEN** `minHappiness` равен 50/40/30/20/10/0 по порогам населению
  100/200/300/400/500; `targetHappiness` каждого бога зажат
  `calcBound(target, minHappiness, 100)`; при `updateMoods != 0` вызвана
  `updateGodMoods()` (`gods.c:318–338`)

### Requirement: Поиск наименьшего счастливого бога

Модуль SHALL определить `cityGodsCalculateLeastHappy(): Int` — порт
`gods.c:341–364`: бог с максимальным `wrathBolts` (приоритет) или
наименьшим настроением < 40; записывает результат (1-based) в
`religion.leastHappyGod` и возвращает 1 при найденном боге.

#### Scenario: Приоритет гневных ударов

- **WHEN** вызвана `cityGodsCalculateLeastHappy()` и у какого-то бога
  `wrathBolts > 0`
- **THEN** `leastHappyGod` равен 1-based индексу бога с максимальным
  `wrathBolts`, возвращено 1 (`gods.c:343–354`)

#### Scenario: Fallback на настроение

- **WHEN** вызвана `cityGodsCalculateLeastHappy()` при всех `wrathBolts == 0`
- **THEN** `leastHappyGod` равен 1-based индексу бога с минимальным
  настроением < 40 (иначе 0), возвращено `maxGod > 0` (`gods.c:355–363`)

### Requirement: Геттеры состояния богов

Модуль SHALL определить семь геттеров — порты `gods.c:366–404`:
`cityGodHappiness(godId)`, `cityGodWrathBolts(godId)`,
`cityGodMonthsSinceFestival(godId)`, `cityGodLeastHappy()`
(`leastHappyGod - 1`), `cityGodSpiritOfMarsPower()`,
`cityGodSpiritOfMarsMarkUsed()` (обнуляет `marsSpiritPower`) и
`cityGodNeptuneCreateShipwreckFlotsam()` (одноразовый флаг
`neptuneSankShips`).

#### Scenario: Простые геттеры

- **WHEN** вызваны `cityGodHappiness(godId)`, `cityGodWrathBolts(godId)`,
  `cityGodMonthsSinceFestival(godId)` или `cityGodLeastHappy()`
- **THEN** возвращены соответствующие поля `religion.gods[godId]` /
  `religion.leastHappyGod - 1`; поля не изменяются (`gods.c:366–384`)

#### Scenario: Дух Марса

- **WHEN** вызван `cityGodSpiritOfMarsPower()`, затем
  `cityGodSpiritOfMarsMarkUsed()`
- **THEN** первый возвращает `religion.marsSpiritPower`, второй обнуляет
  его (`gods.c:386–394`)

#### Scenario: Обломки кораблекрушений Нептуна

- **WHEN** вызван `cityGodNeptuneCreateShipwreckFlotsam()` при
  `neptuneSankShips != 0`, затем повторно
- **THEN** первый вызов возвращает 1 и обнуляет `neptuneSankShips`,
  повторный — 0 (`gods.c:396–404`)

### Requirement: Зависимости модуля

Модуль SHALL опираться на перенесённые зависимости: глобал `cityData` с
подструктурами `religion`, `trade`, `health`, `population`, тип `GodType`,
функции храмов/амбаров/ферм, `cityCultureCoverageReligion`, `cityMessagePost`,
`citySentimentChangeHappiness`, `calcBound`, `randomByte`, `gameTimeDay`,
`scenarioIsCustom` и константы храмов `BuildingType`. Отсутствующие
функции-зависимости и 19 констант `MESSAGE_*` SHALL быть добавлены как
**заглушки**/константы по правилу stubs-and-markers.md.

#### Scenario: Состав зависимостей

- **WHEN** прочитаны файлы-владельцы зависимостей
- **THEN** `city/DataPrivate.kt` содержит `cityData` со всеми
  подструктурами модуля (`religion` — `CityDataReligion`, `trade` —
  `numSeaRoutes`, `health` — `value`, `population` — `population`);
  `city/Constants.kt` — `GodType`; `building/Count.kt`,
  `building/Granary.kt`, `building/Industry.kt`, `city/Culture.kt`,
  `city/Message.kt`, `city/Sentiment.kt`, `core/Calc.kt`, `core/Random.kt`,
  `game/Time.kt`, `scenario/Property.kt`, `building/Type.kt` — свои
  функции и константы модуля; ни один владелец не изменяется (кроме
  добавлений из следующего сценария)

#### Scenario: Заглушки зависимостей

- **WHEN** прочитаны `city/Sentiment.kt`, `city/Health.kt`,
  `figure/FormationLegion.kt`, `scenario/Property.kt`,
  `scenario/Invasion.kt`, `figuretype/Water.kt`, `city/Trade.kt`,
  `game/Settings.kt` и `city/Message.kt` после переноса
- **THEN** `city/Sentiment.kt` содержит `citySentimentSetMaxHappiness` и
  `citySentimentUpdate`; `city/Health.kt` — `cityHealthChange`;
  `figure/FormationLegion.kt` — `formationLegionCurse`;
  `scenario/Property.kt` — `scenarioCampaignRank` и `scenarioIsTutorial1`;
  `scenario/Invasion.kt` — `scenarioInvasionStartFromMars`;
  `figuretype/Water.kt` — `figureSinkAllShips`; `city/Trade.kt` —
  `cityTradeStartSeaTradeProblems`; `game/Settings.kt` —
  `settingGodsEnabled`; каждая с KDoc (слово **заглушка**, C-файл, что
  делает C, последствия); `city/Message.kt` содержит 19 констант
  `MESSAGE_*` с точными C-значениями; существующие функции всех файлов не
  изменены

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления модуля: файла-заголовка
(каким C-модулям соответствует) и каждой функции (C-имя, `@param`/`@return`,
нетривиальные детали — в частности, пороги гневных ударов, порядок
blessing/curse месяца и «баг Венеры» из комментария C).

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Gods.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами — `@param`/`@return`; расхождения с C (если допущены)
  записаны

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/gods.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/gods.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `gods.done`
