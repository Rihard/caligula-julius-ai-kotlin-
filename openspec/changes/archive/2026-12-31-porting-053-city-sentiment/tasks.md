# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция. `sentiment.c` — 303 строки (< 500),
поэтому конвертация — одна таска 3.1 (прецедент — changes 050, 052; правило
задачи 3 из `.agents/tasks/city_sentiment.md` о дроблении не сработало).

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/sentiment.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Sentiment.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация:
  чтение KDoc файла выполнено, состояние зафиксировано (ожидаемо: файл
  существует, 4 функции помечены **заглушка** — стратегия «переписать», D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): `cityData` — `city/DataPrivate.kt:1728`; подструктура
  `cityData.sentiment` — тип `CityDataSentiment` — `:811` (поля модуля:
  `value`, `previousValue`, `messageDelay`, `includeTents`, `unemployment`,
  `wages`, `lowMoodCause`, `protesters`, `criminals`); `CityDataPopulation`
  (`population`, `peopleInTents`, `peopleInVillasPalaces`,
  `peopleInLargeInsulaAndAbove`); `CityDataLabor` (`wages`, `wagesRome`,
  `unemploymentPercentage`); `CityDataFinance.taxPercentage` — `:408`;
  `buildingGet` — `building/Building.kt:678`; `MAX_BUILDINGS` — пакет
  `building` (прецедент импорта — `city/Entertainment.kt:6`); поля `Building`:
  `state`/`houseSize`/`housePopulation`/`houseDaysWithoutFood`/
  `sentimentHouseHappiness` (union-алиас `sentiment.house_happiness`)/
  `subtypeHouseLevel` (union-алиас `subtype.house_level`)/`data.house.numFoods`;
  `BuildingState.IN_USE` — `building/BuildingState.kt`; `Model.modelGetHouse`/
  `ModelHouse.foodTypes` — `building/Model.kt:383,108`; `cityMessagePost`/
  `MESSAGE_PEOPLE_DISGRUNTLED`/`MESSAGE_PEOPLE_UNHAPPY`/`MESSAGE_PEOPLE_ANGRY`
  — `city/Message.kt:1255,465,471,477`; `cityPopulationCheckConsistency` —
  `city/Population.kt:630`; enum `LowMoodCause` — `city/Constants.kt:88`;
  `calcBound` — `core/Calc.kt:134` (заглушка); `Calc.calcPercentage` —
  `core/Calc.kt:16` (заглушка); `configGet` — `core/Config.kt:56` (заглушка).
  Недостающие: `CONFIG_GP_FIX_IMMIGRATION_BUG` (D6) и `difficultySentiment`
  (D7). Список `#include` `sentiment.c` (11 заголовков: `sentiment.h`,
  `building/building.h`, `building/model.h`, `city/constants.h`,
  `city/data_private.h`, `city/message.h`, `city/population.h`, `core/calc.h`,
  `core/config.h`, `game/difficulty.h`, `game/tutorial.h`) сверен с фактическими
  зависимостями (`game/tutorial.h` — неиспользуемый). Верификация: каждая
  зависимость найдена в своём файле-владельце (имя и строка зафиксированы);
  поиск по `src/main/kotlin` подтверждает отсутствие дополнительных внешних
  обращений у `sentiment.c`.
- [x] 2.2 Добавить в `core/Config.kt` **константу**
  `CONFIG_GP_FIX_IMMIGRATION_BUG = 0` рядом с `CONFIG_GP_FIX_100_YEAR_GHOSTS`
  (D6): KDoc — позиция в enum `config_key` (`original/src/core/config.h:7` —
  1-й элемент, значение 0), KDoc-шаблон — как у соседней константы.
  Верификация: константа объявлена в `core/Config.kt`, KDoc содержит C-имя и
  ссылку на `core/config.h:7`; других правок файла нет.
- [x] 2.3 Добавить в `game/Difficulty.kt` **заглушку** `difficultySentiment():
  Int` (возвращает 50) рядом с `difficultyAdjustMoney` (D7): KDoc — точный
  перенос (`game/difficulty.c:24–27` — `data[setting_difficulty()].sentiment`,
  таблица 80/70/60/50/40; `game/difficulty.h`), слово **заглушка**, обоснование
  50 (сложность по умолчанию `DIFFICULTY_HARD`, `game/settings.c:60`),
  последствие (базовое настроение всех домов 50 — до переноса
  `game/difficulty.c`). Верификация: функция объявлена в `game/Difficulty.kt`,
  KDoc содержит **заглушка** и C-имя; других правок файла нет.

## 3. Конвертация

- [x] 3.1 Переписать `src/main/kotlin/com/bsl90/exp/julius/city/Sentiment.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `city/sentiment.c` +
  `city/sentiment.h` в один файл в C-порядке (D1, D2) — KDoc файла-заголовка
  (каким C-модулям соответствует); private-таблица `SENTIMENT_PER_TAX_RATE =
  intArrayOf(...)` — 26 элементов, порт `sentiment.c:14–18` (D4); 9 публичных
  top-level `fun` в C-порядке `sentiment.c:20–77` (`citySentiment`,
  `citySentimentLowMoodCause`, `citySentimentChangeHappiness`,
  `citySentimentSetMaxHappiness`, `citySentimentResetProtestersCriminals`,
  `citySentimentAddProtester`, `citySentimentAddCriminal`,
  `citySentimentProtesters`, `citySentimentCriminals`); 3 static-хелпера →
  `private fun` на своих местах в C-порядке (`getSentimentPenaltyForTentDwellers`
  `:79–126`, `getSentimentContributionWages` `:128–148`,
  `getSentimentContributionEmployment` `:150–164`); `citySentimentUpdate`
  `:166–303` — вызов `cityPopulationCheckConsistency()`, вклады налогов
  (таблица по `taxPercentage`)/жалованья/занятости/палаток,
  `defaultSentiment = difficultySentiment()`, первый проход по зданиям
  `1 until MAX_BUILDINGS` (пустые дома — `10 + defaultSentiment`; малый город
  < 300 — обнуление вкладов **внутри цикла** (C-quirk, D8), +10 при < 200,
  фикс иммиграции при `defaultSentiment < 50` и
  `configGet(CONFIG_GP_FIX_IMMIGRATION_BUG)`; иначе — еда: палатки/шалаш+,
  `numFoods`, `houseDaysWithoutFood` до 3, сумма вкладов + `calcBound(0, 100)`),
  средние по еде и палаткам, второй проход — среднее настроение (60 без домов),
  `messageDelay--`, сообщение при `value < 48 && value < previousValue`
  (пороги 35/40, задержка 3), `lowMoodCause` по худшему вкладу через
  `LowMoodCause.X.value` (C-quirk: ветка палаток без обновления
  `worstSentiment`, D5/D8), перенос `value` → `previousValue`; состояние —
  только через `cityData.sentiment` (D3); `b.state == BuildingState.IN_USE.value`
  (D9); `Model.modelGetHouse(b.subtypeHouseLevel).foodTypes`; `cityMessagePost(0,
  MESSAGE_PEOPLE_*, 0, 0)`; C-логика переносится дословно с пометками в KDoc
  (D8): чередование `includeTents`, C-quirk `wageDiff = −1` → −1, C-quirk
  малого города, C-quirk палаток в `lowMoodCause`; KDoc на русском у каждой
  функции и таблицы (C-имя, `@param`/`@return`, расхождения с C — в KDoc).
  Верификация: файл содержит таблицу, все 10 публичных функций и 3 `private
  fun`-хелпера в C-порядке; ни одной пометки **заглушка** в KDoc функций
  модуля; структура соответствует спеке `porting-053-city-sentiment`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `city/Sentiment.kt`, `core/Config.kt`,
  `game/Difficulty.kt` и 3 файла-потребителя `citySentiment*` —
  `city/Festival.kt`, `city/Gods.kt`, `building/Maintenance.kt`); при ошибках —
  исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/sentiment.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.