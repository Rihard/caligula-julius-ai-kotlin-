# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/sentiment.c` (303 строки) + `city/sentiment.h` (22 строки):**
- `sentiment.h:4–20` — 10 объявлений публичных функций (порядок заголовка
  почти совпадает с `.c`; в `.c` `reset_protesters_criminals` стоит после
  `set_max_happiness`, а `add_protester`/`add_criminal` — отдельными
  объявлениями);
- `sentiment.c:3–12` — `#include`: `sentiment.h`, `building/building.h`,
  `building/model.h`, `city/constants.h`, `city/data_private.h`,
  `city/message.h`, `city/population.h`, `core/calc.h`, `core/config.h`,
  `game/difficulty.h`, `game/tutorial.h` (последний — **неиспользуемый**:
  вызовов tutorial в модуле нет);
- `sentiment.c:14–18` — static-таблица `SENTIMENT_PER_TAX_RATE[26]` — вклад
  настроения по проценту налога (индекс — `tax_percentage`);
- `sentiment.c:20–28` — 2 простых геттера (`city_sentiment`,
  `city_sentiment_low_mood_cause`) — прямые чтения `city_data.sentiment`;
- `sentiment.c:30–51` — изменение настроения домов: `change_happiness`
  (обход зданий `1..MAX_BUILDINGS − 1`, жилые `IN_USE` с `house_size` —
  `calc_bound(house_happiness + amount, 0, 100)`) и `set_max_happiness`
  (зажим сверху до `max`, затем `calc_bound`);
- `sentiment.c:53–77` — счётчики протестующих/преступников: `reset` (обнуление
  обоих), `add_protester`/`add_criminal` (инкремент), `protesters`/
  `criminals` (чтение);
- `sentiment.c:79–126` — `get_sentiment_penalty_for_tent_dwellers` (static):
  чередование через `include_tents` (первый вызов — 0 со сбросом флага);
  `pct_tents = calc_percentage(people_in_tents, population)`; три ветки класса
  жилья — `people_in_villas_palaces > 0` (пороги 57/40/26/10 → 0/−3/−4/−5/−6),
  `people_in_large_insula_and_above > 0` (57/40/26/10 → 0/−2/−3/−4/−5), иначе
  (40/26/10 → 0/−1/−2/−3);
- `sentiment.c:128–148` — `get_sentiment_contribution_wages` (static): запись
  `sentiment.wages = labor.wages`; вклад по `wage_diff = wages − wages_rome`:
  `< 0` → `wage_diff / 2` (при нуле — −1), `> 7` → 4, `> 4` → 3, `> 1` → 2,
  `> 0` → 1, иначе 0;
- `sentiment.c:150–164` — `get_sentiment_contribution_employment` (static):
  запись `sentiment.unemployment = labor.unemployment_percentage`; вклад по
  порогам: `> 25` → −3, `> 17` → −2, `> 10` → −1, `> 4` → 0, иначе 1;
- `sentiment.c:166–303` — `city_sentiment_update`: вызов
  `city_population_check_consistency`; вклады налогов (таблица), жалованья,
  занятости, штрафа палаток; `default_sentiment = difficulty_sentiment()`;
  первый проход по зданиям — пропуск нежилых; пустые дома
  (`house_population = 0`) → `10 + default_sentiment`; малый город
  (`population < 300`) → обнуление вкладов налогов/жалованья/занятости
  (**C-quirk: мутация внешних переменных внутри цикла**),
  `house_happiness = default_sentiment` (+10 при `population < 200`, либо
  `+50 − default_sentiment` при `default_sentiment < 50` и
  `config_get(CONFIG_GP_FIX_IMMIGRATION_BUG)`); иначе — `houses_calculated++`,
  еда: палатки (`food_types = 0`) → сброс `house_days_without_food` + вклад
  палаток; шалаш+ → `houses_needing_food++`, `num_foods ≥ 2` → +2, `≥ 1` → +1
  (со сбросом дней), иначе рост `house_days_without_food` до 3 и вклад
  `−days`; сумма вкладов + `calc_bound(0, 100)`; средние по еде
  (`total_food / houses_needing_food`) и палаткам (`total_tents /
  houses_calculated`); второй проход — сумма/среднее настроения заселённых
  домов (60 при отсутствии); `message_delay--`; сообщение при
  `value < 48 && value < previous_value` и `message_delay <= 0` (задержка 3;
  пороги < 35 → `MESSAGE_PEOPLE_ANGRY`, < 40 → `MESSAGE_PEOPLE_UNHAPPY`,
  иначе `MESSAGE_PEOPLE_DISGRUNTLED`); `low_mood_cause` по худшему вкладу
  (последовательно: еда → занятость → налоги → жалованье → палатки;
  **C-quirk: ветка палаток не обновляет `worst_sentiment`**); перенос
  `value` → `previous_value`.

**Kotlin-состояние — `city/Sentiment.kt` (существующий файл-заглушка, 93 строки):**
- 4 функции помечены **заглушка** в KDoc: `citySentimentResetProtestersCriminals`,
  `citySentimentChangeHappiness`, `citySentimentSetMaxHappiness`,
  `citySentimentUpdate` (создан по мере появления потребителей:
  `building/Maintenance.kt`, `city/Festival.kt`, `city/Gods.kt`);
- 6 функций модуля отсутствуют: `citySentiment`, `citySentimentLowMoodCause`,
  `citySentimentAddProtester`, `citySentimentAddCriminal`,
  `citySentimentProtesters`, `citySentimentCriminals` + 3 static-хелпера +
  таблица.

**Зависимости (проверены по коду):**
- `cityData` — `city/DataPrivate.kt:1728`; `CityDataSentiment` — `:811`
  (все 9 полей модуля: `value`, `previousValue`, `messageDelay`,
  `includeTents`, `unemployment`, `wages`, `lowMoodCause`, `protesters`,
  `criminals`); `CityDataPopulation` (`population`, `peopleInTents`,
  `peopleInVillasPalaces`, `peopleInLargeInsulaAndAbove`); `CityDataLabor`
  (`wages`, `wagesRome`, `unemploymentPercentage`); `CityDataFinance.taxPercentage`
  (`:408`);
- `buildingGet` — `building/Building.kt:678`; `MAX_BUILDINGS` — пакет
  `building` (прецедент импорта — `city/Entertainment.kt:6`); поля `Building`:
  `state` (Int), `houseSize`, `housePopulation`, `houseDaysWithoutFood`,
  `sentimentHouseHappiness` (union-алиас `sentiment.house_happiness`),
  `subtypeHouseLevel` (union-алиас `subtype.house_level`), `data.house.numFoods`;
- `BuildingState.IN_USE` — `building/BuildingState.kt` (сравнение
  `b.state == BuildingState.IN_USE.value` — прецедент `building/Building.kt:875`);
- `Model.modelGetHouse`/`ModelHouse.foodTypes` — `building/Model.kt:383,108`;
- `cityMessagePost`/`MESSAGE_PEOPLE_DISGRUNTLED`/`MESSAGE_PEOPLE_UNHAPPY`/
  `MESSAGE_PEOPLE_ANGRY` — `city/Message.kt:1255,465,471,477`;
- `cityPopulationCheckConsistency` — `city/Population.kt:630`;
- enum `LowMoodCause` (`NONE`/`NO_FOOD`/`NO_JOBS`/`HIGH_TAXES`/`LOW_WAGES`/
  `MANY_TENTS`) — `city/Constants.kt:88` (использование `.value` — прецедент
  `city/Migration.kt:237–241`);
- `calcBound` — `core/Calc.kt:134` (заглушка — тождество);
  `Calc.calcPercentage` — `core/Calc.kt:16` (заглушка — 0);
  `configGet` — `core/Config.kt:56` (заглушка — 0);
- `CONFIG_GP_FIX_IMMIGRATION_BUG` — **отсутствует** (в `core/Config.kt` только
  KDoc-упоминание; D6);
- `difficultySentiment` — **отсутствует** (в `game/Difficulty.kt` только
  `difficultyAdjustMoney`; D7).

## Goals / Non-Goals

**Goals:**
- Полный дословный перенос `city/sentiment.c` + `city/sentiment.h` в один
  Kotlin-файл `city/Sentiment.kt` (перепись заглушки);
- Сохранение имён и сигнатур существующих 4 функций-заглушек (потребители
  из `city/Festival.kt`, `city/Gods.kt`, `building/Maintenance.kt` не правятся);
- Две недостающие сущности зависимостей (`CONFIG_GP_FIX_IMMIGRATION_BUG`,
  `difficultySentiment`) с KDoc-последствиями;
- Маркер `original/src/city/sentiment.done`.

**Non-Goals:**
- Тесты (критерий приёмки — успешная компиляция);
- Перенос `game/difficulty.c` и `core/config.c` (только константа/заглушка);
- Правки C-потребителей и Kotlin-потребителей (имена сохраняются);
- Другие правки оригинальных исходников кроме маркера.

## Decisions

### D1: `Sentiment.kt` — перепись файла-заглушки

Файл существует, все 4 функции помечены **заглушка** в KDoc → правило задачи
2: переписать целиком. Альтернатива «дописать рядом» отклонена: 6 из 10
публичных функций и все 3 хелпера с таблицей в файле отсутствуют, а 4
присутствуют только как заглушки — это полный перенос, а не дополнение.

### D2: Порядок объявлений — точный C-порядок `sentiment.c`

KDoc файла-заголовка → private-таблица `SENTIMENT_PER_TAX_RATE` → 10 публичных
`fun` в порядке `sentiment.c:20–77` (`citySentiment`,
`citySentimentLowMoodCause`, `citySentimentChangeHappiness`,
`citySentimentSetMaxHappiness`, `citySentimentResetProtestersCriminals`,
`citySentimentAddProtester`, `citySentimentAddCriminal`,
`citySentimentProtesters`, `citySentimentCriminals`) → 3 `private fun`-хелпера
на своих местах (`getSentimentPenaltyForTentDwellers` `:79–126`,
`getSentimentContributionWages` `:128–148`,
`getSentimentContributionEmployment` `:150–164`) → `citySentimentUpdate`
`:166–303`. Прецедент — changes 050–052.

### D3: Состояние модуля — только `cityData.sentiment`

Всё персистентное состояние — в `cityData.sentiment` (`CityDataSentiment`,
change 034). Новых private-переменных состояния нет; единственная private-
сущность — таблица `SENTIMENT_PER_TAX_RATE` (порт `static const int[26]`).
Чтение `city_data.population`/`city_data.labor`/`city_data.finance` в
хелперах и пересчёте — как в C (модуль не владеет этими полями).

### D4: Таблица — `private val SENTIMENT_PER_TAX_RATE = intArrayOf(...)`

Порт `sentiment.c:14–18`: 26 элементов, SCREAMING_SNAKE-имя (прецедент —
`BIRTHS_PER_AGE_DECENNIUM` в `city/Population.kt:43`, `X_TILES` в
`building/Destruction.kt:69`). `intArrayOf` (C — `static const int[26]`).
Индексация — `cityData.finance.taxPercentage` (0..25; в C выход за границу не
проверяется — дословно без валидации).

### D5: `lowMoodCause` — `Int`-поле, присваивается через `LowMoodCause.X.value`

Поле `CityDataSentiment.lowMoodCause` — `Int` (порт C `int32_t`), а enum
`LowMoodCause` уже портирован (`city/Constants.kt:88`). Присвоение в
`citySentimentUpdate` — `LowMoodCause.NO_FOOD.value` и т.д. (прецедент —
`city/Migration.kt:237–241` читает те же значения). Геттер
`citySentimentLowMoodCause()` возвращает `Int` (дословно C). Альтернатива —
хранить enum в поле отклонена: потребовала бы правки `CityDataSentiment` и
C-парсера.

### D6: `CONFIG_GP_FIX_IMMIGRATION_BUG` — константа в `core/Config.kt`

Порт первого элемента enum `config_key` (`core/config.h:7`, значение 0 —
позиция). Добавляется в существующий `core/Config.kt` рядом с
`CONFIG_GP_FIX_100_YEAR_GHOSTS` (сосед по C-enum; KDoc-шаблон — тот же файл).
`configGet` остаётся заглушкой (возврат 0) — перенос `core/config.c` не в
этом change-е. Альтернатива — объявить константу в `city/Sentiment.kt`
отклонена: владелец C-константы — `core/config.h`, и `core/Config.kt` уже
декларирует 4 константы того же enum.

### D7: `difficultySentiment` — заглушка в `game/Difficulty.kt`

`game/difficulty.h` (реализация `game/difficulty.c:24–27` —
`data[setting_difficulty()].sentiment`; таблица `data[]` — 80/70/60/50/40 для
пяти сложностей). Добавляется в существующий `game/Difficulty.kt` рядом с
`difficultyAdjustMoney` (тот же C-заголовок). Возвращает 50 — настроение
сложности по умолчанию `DIFFICULTY_HARD` (`game/settings.c:60`, прецедент
обоснования — KDoc `difficultyAdjustMoney`). Последствие: базовое настроение
всех домов 50 до переноса `game/difficulty.c`.

### D8: C-логика — дословно с пометками в KDoc

- ветка малого города (`population < 300`) обнуляет внешние переменные
  `sentiment_contribution_employment`/`_taxes`/`_wages` **внутри цикла** —
  переносится дословно (C-quirk: влияет на последующие итерации и на итоговый
  расчёт `low_mood_cause`);
- `get_sentiment_contribution_wages`: `wage_diff = −1` → `−1 / 2 = 0` в C,
  затем `!contribution` → −1 (C-quirk — дословно);
- ветка `low_mood_cause` для палаток: `if (tents < worst)` **без** обновления
  `worst_sentiment` (C-quirk — дословно, пометка в KDoc);
- чередование `include_tents`: первый вызов хелпера за обновление — 0;
- `b->data.house.num_foods` — `b.data.house.numFoods` (поле `HouseData`);
- `model_get_house(b->subtype.house_level)->food_types` —
  `Model.modelGetHouse(b.subtypeHouseLevel).foodTypes` (union-алиас);
- `city_message_post(0, MESSAGE_PEOPLE_*, 0, 0)` — те же аргументы;
- деление средних — целочисленное (`/ housesNeedingFood`, `/ housesCalculated`)
  при защите от нуля, как в C.

### D9: `Int` везде

Соглашение проекта: `Int` для всех C-целочисленных типов; состояние зданий —
`b.state == BuildingState.IN_USE.value` (прецедент — `building/Building.kt:875`,
change 050); `includeTents` — `Int` (C `int8_t`, поле `CityDataSentiment` —
`Int`).

### D10: Маркер `original/src/city/sentiment.done`

Создаётся пустым после зелёной компиляции — единственная правка в `original/`
(правило задачи 8). Проверка «маркера нет» — таска 1.1.

## Risks / Trade-offs

- [Заглушка `difficultySentiment` → 50] → базовое настроение домов и ветка
  `default_sentiment < 50` (фикс иммиграции) «вырождены» до переноса
  `game/difficulty.c`; последствие детерминировано и зафиксировано в KDoc.
- [Заглушки `calcBound` (тождество) и `Calc.calcPercentage` (0)] → ограничение
  настроения 0..100 не действует, `pctTents` всегда 0 → штраф палаток всегда
  худшая ветка порога — принятое ограничение всех porting-change-ов,
  фиксируется в KDoc.
- [C-quirk «обнуление вкладов внутри цикла» легко потерять при переносе] →
  дословный перенос с пометкой в KDoc (D8); проверка — ревью файла при
  верификации таски 3.1.
- [Перепись `Sentiment.kt` ломает потребителей] → имена и сигнатуры 4
  существующих функций сохраняются; компиляция проверяет 3 файла-потребителя
  (`city/Festival.kt`, `city/Gods.kt`, `building/Maintenance.kt`).
- [Константа `CONFIG_GP_FIX_IMMIGRATION_BUG` добавляется в `core/Config.kt`] →
  файл-заглушка `core/config.c` дополняется константой на месте (прецедент —
  4 существующие константы того же enum); при порте `core/config.c` файл
  дополняется функциями, константы остаются.

## Migration Plan

1. Таски 1.1–1.2 — проверки маркера и состояния файла (read-only).
2. Таски 2.1–2.3 — проверка зависимостей, константа `core/Config.kt`,
   заглушка `game/Difficulty.kt`.
3. Таска 3.1 — перепись `city/Sentiment.kt` (303 строки < 500 — одна таска,
   правило задачи 3 из `.agents/tasks/city_sentiment.md` о дроблении не
   сработало; прецедент — changes 050, 052).
4. Таски 4.1–4.2 — компиляция и маркер.

Откат: удаление `city/Sentiment.kt`-переписи не требуется — перепись
самодостаточна; при провале компиляции правки локальны (3 файла + маркер).