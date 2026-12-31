# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/sentiment.c` (+ `city/sentiment.h`) — настроение города:
303 строки C-кода + 22 строки заголовка: статическая таблица
`SENTIMENT_PER_TAX_RATE[26]` (вклад настроения по проценту налога), 10
публичных функций и 3 static-хелпера. Функции покрывают три группы:
(1) геттеры/сеттеры состояния настроения (`city_data.sentiment` — подструктура
`CityDataSentiment` портирована целиком в change 034: значение, предыдущее
значение, задержка сообщения, флаг палаток, безработица, ставки, причина
низкого настроения, протестующие, преступники); (2) изменение настроения домов
(`city_sentiment_change_happiness`, `city_sentiment_set_max_happiness` —
фестивали и порча Венеры); (3) суточный пересчёт настроения
(`city_sentiment_update` — вклады налогов, жалованья, занятости, еды и
палаток по каждому дому, среднее настроение города, сообщение о низком
настроении и определение причины `low_mood_cause`).

Kotlin-файл `city/Sentiment.kt` **существует, но целиком состоит из заглушек**
— 4 функции помечены **заглушка** в KDoc (`citySentimentResetProtestersCriminals`,
`citySentimentChangeHappiness`, `citySentimentSetMaxHappiness`,
`citySentimentUpdate`; создан по мере появления потребителей:
`building/maintenance.c`, `city/festival.c`, `city/gods.c`). По правилу задачи
2 — файл **переписывается** полным переносом. Маркера
`original/src/city/sentiment.done` нет.

Из зависимостей модуля во Kotlin не хватает 2 сущностей:
`difficulty_sentiment` (`game/difficulty.h` — базовое настроение по сложности
в `city_sentiment_update`; в `game/Difficulty.kt` портирована только
`difficultyAdjustMoney`) и константа `CONFIG_GP_FIX_IMMIGRATION_BUG`
(`core/config.h` — ключ настройки «фикс иммиграции» в ветке малых городов
`city_sentiment_update`; в `core/Config.kt` присутствует только в KDoc-комменте,
сама константа не объявлена). Обе добавляются как заглушки/константа (правило
задачи 4): `difficultySentiment` — в существующий `game/Difficulty.kt` (рядом
с `difficultyAdjustMoney`), `CONFIG_GP_FIX_IMMIGRATION_BUG` — в существующий
`core/Config.kt` (рядом с `CONFIG_GP_FIX_100_YEAR_GHOSTS`, первый элемент
того же C-enum). `#include "game/tutorial.h"` в `sentiment.c` — неиспользуемый
(в C-коде модуля вызовов tutorial нет).

## What Changes

- `src/main/kotlin/com/bsl90/exp/julius/city/Sentiment.kt` — **перепись**
  (файл-заглушка → полный перенос) `city/sentiment.c` + `city/sentiment.h`
  по скиллу `convert-c-to-kotlin`:
  - статическая таблица `SENTIMENT_PER_TAX_RATE[26]` (`sentiment.c:14–18`) →
    private top-level `val` (26 значений вклада настроения по проценту налога,
    от +3 при 0% до −6 при 25%);
  - 10 публичных top-level `fun` в C-порядке `sentiment.c:20–303`
    (`citySentiment`, `citySentimentLowMoodCause`,
    `citySentimentChangeHappiness`, `citySentimentSetMaxHappiness`,
    `citySentimentResetProtestersCriminals`, `citySentimentAddProtester`,
    `citySentimentAddCriminal`, `citySentimentProtesters`,
    `citySentimentCriminals`, `citySentimentUpdate`);
  - 3 static-хелпера → `private fun` на своём месте в C-порядке
    (`getSentimentPenaltyForTentDwellers` — `sentiment.c:79–126`,
    `getSentimentContributionWages` — `:128–148`,
    `getSentimentContributionEmployment` — `:150–164`);
  - C-логика переносится дословно с пометками в KDoc: чередование штрафа за
    палатки через `include_tents` (первый вызов — 0), три ветки штрафа по
    классу жилья (виллы/палатки/большинство), вклад жалованья по разнице со
    ставками Рима, вклад занятости по порогам безработицы (25/17/10/4),
    ветка малого города (< 300 — «жалоб нет», < 200 — +10, фикс иммиграции
    `CONFIG_GP_FIX_IMMIGRATION_BUG`), пустые дома (`10 + default_sentiment`),
    счётчики еды/палаток и их средние, итоговое среднее настроение города
    (60 при отсутствии домов), сообщение о низком настроении (пороги 48/40/35,
    задержка 3), определение `low_mood_cause` по худшему вкладу;
  - KDoc на русском у каждой функции, таблицы и переменных.
- `src/main/kotlin/com/bsl90/exp/julius/core/Config.kt` — добавление
  **константы** `CONFIG_GP_FIX_IMMIGRATION_BUG = 0` (порт первого элемента
  enum `config_key`, `core/config.h:7`; значение 0 — позиция в enum).
- `src/main/kotlin/com/bsl90/exp/julius/game/Difficulty.kt` — добавление
  **заглушки** `difficultySentiment(): Int` (возвращает 50 — настроение
  сложности по умолчанию `DIFFICULTY_HARD`; C-реализация
  `game/difficulty.c:24–27` читает таблицу `data[setting_difficulty()].sentiment`).
- Маркер `original/src/city/sentiment.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-053-city-sentiment`: модуль настроения города — геттеры/сеттеры
  состояния настроения (значение, причина низкого настроения, протестующие,
  преступники), изменение и потолок настроения домов (фестивали, порча
  Венеры), суточный пересчёт настроения (вклады налогов, жалованья, занятости,
  еды и палаток по каждому дому, среднее настроение города, сообщение о
  низком настроении с задержкой, определение причины низкого настроения).

### Modified Capabilities

Нет — зависимости модуля уже существуют и не меняются: `cityData`/
`CityDataSentiment` (`city/DataPrivate.kt:1728,811` — все 9 полей: `value`,
`previousValue`, `messageDelay`, `includeTents`, `unemployment`, `wages`,
`lowMoodCause`, `protesters`, `criminals`), `CityDataPopulation`
(`population`, `peopleInTents`, `peopleInVillasPalaces`,
`peopleInLargeInsulaAndAbove`), `CityDataLabor` (`wages`, `wagesRome`,
`unemploymentPercentage`), `CityDataFinance.taxPercentage`,
`buildingGet`/`MAX_BUILDINGS` (`building/Building.kt:678`, пакет `building`),
поля `Building.state`/`houseSize`/`housePopulation`/`houseDaysWithoutFood`/
`sentimentHouseHappiness` (union-алиас `sentiment.house_happiness`)/
`subtypeHouseLevel` (union-алиас `subtype.house_level`)/`data.house.numFoods`
(`building/Building.kt`), `BuildingState.IN_USE` (`building/BuildingState.kt`),
`Model.modelGetHouse`/`ModelHouse.foodTypes` (`building/Model.kt:383,108`),
`cityMessagePost`/`MESSAGE_PEOPLE_DISGRUNTLED`/`MESSAGE_PEOPLE_UNHAPPY`/
`MESSAGE_PEOPLE_ANGRY` (`city/Message.kt:1255,465,471,477`),
`cityPopulationCheckConsistency` (`city/Population.kt:630`), enum
`LowMoodCause` (`city/Constants.kt:88`), `calcBound` (`core/Calc.kt:134`),
`Calc.calcPercentage` (`core/Calc.kt:16`), `configGet` (`core/Config.kt:56`)
— вызываются как есть. Две недостающие сущности — вводимые сущности этого
change-а, а не правки требований существующих спек.

## Impact

- **Новый код:** перепись `city/Sentiment.kt` (private-таблица
  `SENTIMENT_PER_TAX_RATE` + 10 публичных функций + 3 `private`-хелпера;
  4 существующие функции-заглушки заменены реальными телами, 6 функций
  новые).
- **Заглушки/константа зависимостей:** `CONFIG_GP_FIX_IMMIGRATION_BUG = 0` в
  `core/Config.kt` и `difficultySentiment()` в `game/Difficulty.kt` (возврат
  50). Последствие: базовое настроение всех домов = 50 (сложность HARD) до
  переноса `game/difficulty.c`; ветка фикса иммиграции (pop 200–300,
  `default_sentiment < 50`) при заглушке `configGet` → 0 недостижима.
  Дополнительно существующие заглушки `calcBound` (тождество) и
  `Calc.calcPercentage` (0) «вырождают» ограничение настроения 0..100 и
  процент палаток — принятое ограничение porting-change-ов.
- **Kotlin-потребители:** существующие вызовы заглушек из 3 файлов —
  `city/Festival.kt` (`citySentimentChangeHappiness` ×6), `city/Gods.kt`
  (`citySentimentChangeHappiness` ×3, `citySentimentSetMaxHappiness` ×2,
  `citySentimentUpdate` ×1), `building/Maintenance.kt`
  (`citySentimentResetProtestersCriminals` ×1). Имена и сигнатуры
  сохраняются — правок не требуют.
- **Оригинальные исходники:** только маркер `original/src/city/sentiment.done`.
- **C-потребители (не портированы):** 8 файлов — `game/tick.c`
  (`city_sentiment_update`), `figuretype/crime.c` (`add_criminal` ×2,
  `change_happiness`, `add_protester`, `city_sentiment`), `figure/phrase.c`
  (`low_mood_cause`), `window/advisor/chief.c` (`criminals` ×2,
  `protesters`, `city_sentiment`), `window/message_dialog.c`
  (`low_mood_cause`), `building/maintenance.c`
  (`reset_protesters_criminals`), `city/festival.c` (`change_happiness` ×6),
  `city/gods.c` (`change_happiness` ×3, `set_max_happiness` ×2,
  `city_sentiment_update` ×2) — имена функций сохраняются, правок не требуют.