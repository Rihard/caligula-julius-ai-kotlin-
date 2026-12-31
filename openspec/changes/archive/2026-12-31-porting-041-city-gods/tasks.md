# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/gods.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Gods.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация:
  чтение KDoc файла выполнено, состояние зафиксировано (ожидаемо: заглушка —
  `MAX_GODS` + `cityGodsReset` (no-op) → переписывание, D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): глобал `cityData` — `city/DataPrivate.kt`; подструктуры
  `religion` (`CityDataReligion`: `gods` — `GodStatus` с 9 полями,
  `leastHappyGod`, `angryMessageDelay`, `venusCurseActive`,
  `neptuneDoubleTradeActive`, `neptuneSankShips`, `marsSpiritPower`),
  `trade` (`numSeaRoutes`), `health` (`value`), `population`
  (`population`) — `city/DataPrivate.kt`; `GodType` — `city/Constants.kt`;
  `buildingCountTotal` — `building/Count.kt`; константы храмов
  `BuildingType.SMALL_TEMPLE_*`/`LARGE_TEMPLE_*` — `building/Type.kt`;
  `buildingGranaryBless`, `buildingGranaryWarehouseCurse` —
  `building/Granary.kt`; `buildingBlessFarms`, `buildingCurseFarms` —
  `building/Industry.kt`; `cityCultureCoverageReligion` — `city/Culture.kt`;
  `cityMessagePost`, `citySentimentChangeHappiness` — `city/Message.kt`,
  `city/Sentiment.kt`; `calcBound` — `core/Calc.kt`; `randomByte` —
  `core/Random.kt`; `gameTimeDay` — `game/Time.kt`; `scenarioIsCustom` —
  `scenario/Property.kt`. Ожидаемо: всё перечислено присутствует; отсутствуют
  `citySentimentSetMaxHappiness`, `citySentimentUpdate`, `cityHealthChange`,
  `formationLegionCurse`, `scenarioCampaignRank`, `scenarioIsTutorial1`,
  `scenarioInvasionStartFromMars`, `figureSinkAllShips`,
  `cityTradeStartSeaTradeProblems`, `settingGodsEnabled` и 19 констант
  `MESSAGE_*` — заглушки/константы в тасках 2.2–2.10 (D4–D5). Верификация:
  каждая зависимость найдена в своём файле-владельце (имя и строка
  зафиксированы); поиск по `src/main/kotlin` подтверждает отсутствие
  существующих объявлений у десяти заглушек и 19 констант.
- [x] 2.2 Добавить в `city/Sentiment.kt` заглушки `citySentimentSetMaxHappiness(max)`
  и `citySentimentUpdate()` — C `city_sentiment_set_max_happiness` /
  `city_sentiment_update` (`city/sentiment.c:40–52,166+`): no-op, KDoc по
  правилу stubs-and-markers.md — слово **заглушка**, C-файл, что делает C
  (зажим `house_happiness` всех домов до `max` / пересчёт настроения всех
  домов), последствия (порча Венеры не опускает потолок настроения домов и не
  пересчитывает настроение после порчи); существующие функции файла не
  изменяются (D4). Верификация: обе функции объявлены в `city/Sentiment.kt`;
  KDoc каждой содержит **заглушку** и последствия; `mvn compile` без ошибок.
- [x] 2.3 Добавить в `city/Health.kt` заглушку `cityHealthChange(amount)` —
  C `city_health_change` (`city/health.c:17–20`): no-op, KDoc по правилу
  stubs-and-markers.md — слово **заглушка**, C-файл, что делает C
  (`calc_bound(health + amount, 0, 100)`), последствия (здоровье города не
  падает от порчи Венеры); существующие функции файла не изменяются (D4).
  Верификация: функция объявлена в `city/Health.kt`; KDoc содержит
  **заглушку** и последствия; `mvn compile` без ошибок.
- [x] 2.4 Добавить в `figure/FormationLegion.kt` заглушку
  `formationLegionCurse(): Int` — C `formation_legion_curse`
  (`figure/formation_legion.c:269+`): возвращает 0, KDoc по правилу
  stubs-and-markers.md — слово **заглушка**, C-файл, что делает C (порча
  самой сильной легионной формации, 1 при найденной), последствия (большая
  порча Марса всегда видит «нет военных» —
  `MESSAGE_WRATH_OF_MARS_NO_MILITARY`); существующие функции файла не
  изменяются (D4). Верификация: функция объявлена в
  `figure/FormationLegion.kt`; KDoc содержит **заглушку** и последствия;
  `mvn compile` без ошибок.
- [x] 2.5 Добавить в `scenario/Property.kt` заглушки `scenarioCampaignRank()`
  и `scenarioIsTutorial1()` — C `scenario_campaign_rank` /
  `scenario_is_tutorial_1` (`scenario/property.c:16–19,36–39`): обе
  возвращают 0, KDoc по правилу stubs-and-markers.md — слово **заглушка**,
  C-файл, что делает C (ранг кампании / признак первого обучения),
  последствия (ранг 0 < 4 — большая порча не срабатывает в ранних
  сценариях; пол настроения бога 50 в обучении не применяется);
  существующие функции файла не изменяются (D4). Верификация: обе функции
  объявлены в `scenario/Property.kt`; KDoc каждой содержит **заглушку** и
  последствия; `mvn compile` без ошибок.
- [x] 2.6 Добавить в `scenario/Invasion.kt` заглушку
  `scenarioInvasionStartFromMars(): Int` — C
  `scenario_invasion_start_from_mars` (`scenario/invasion.c:398+`):
  возвращает 0, KDoc по правилу stubs-and-markers.md — слово **заглушка**,
  C-файл, что делает C (запуск вторжения варваров по миссии кампании Марса),
  последствия (малая/большая порча Марса всегда «нет военных»);
  существующие функции файла не изменяются (D4). Верификация: функция
  объявлена в `scenario/Invasion.kt`; KDoc содержит **заглушку** и
  последствия; `mvn compile` без ошибок.
- [x] 2.7 Создать `figuretype/Water.kt` с **заглушкой** `figureSinkAllShips()`
  — C `figure_sink_all_ships` (`figuretype/water.c:303+`): no-op, KDoc
  файла-заголовка (файл-заглушка модуля `figuretype/water.c`) и KDoc
  функции по правилу stubs-and-markers.md — слово **заглушка**, C-файл, что
  делает C (потопление всех живых кораблей: торговые, рыболовные, военные),
  последствия (корабли Нептуна не тонут при порче); существующих функций в
  файле нет (D4). Верификация: файл существует в пакете `figuretype`;
  KDoc содержит **заглушку** и последствия; `mvn compile` без ошибок.
- [x] 2.8 Создать `city/Trade.kt` с **заглушкой**
  `cityTradeStartSeaTradeProblems(duration)` — C
  `city_trade_start_sea_trade_problems` (`city/trade.c:56–59`): no-op, KDoc
  файла-заголовка (файл-заглушка модуля `city/trade.c`) и KDoc функции по
  правилу stubs-and-markers.md — слово **заглушка**, C-файл, что делает C
  (запись `sea_trade_problem_duration`), последствия (морская торговля не
  получает проблем после большой порчи Нептуна); существующих функций в
  файле нет (D4). Верификация: файл существует в пакете `city`; KDoc
  содержит **заглушку** и последствия; `mvn compile` без ошибок.
- [x] 2.9 Создать `game/Settings.kt` с **заглушкой** `settingGodsEnabled():
  Int` — C `setting_gods_enabled` (`game/settings.c:332–335`): возвращает 0,
  KDoc файла-заголовка (файл-заглушка модуля `game/settings.c`) и KDoc
  функции по правилу stubs-and-markers.md — слово **заглушка**, C-файл, что
  делает C (`data.gods_enabled`), последствия (0 — месячная обработка
  blessing/curse прерывается на `gods.c:205–207`, настроения и гневные
  удары копятся); существующих функций в файле нет (D4). Верификация: файл
  существует в пакете `game`; KDoc содержит **заглушку** и последствия;
  `mvn compile` без ошибок.
- [x] 2.10 Добавить в `city/Message.kt` 19 констант `MESSAGE_*` — члены
  C-enum `message_type` (`city/message.h`): `MESSAGE_WRATH_OF_CERES` (41),
  `MESSAGE_WRATH_OF_NEPTUNE_NO_SEA_TRADE` (42), `MESSAGE_WRATH_OF_MERCURY`
  (43), `MESSAGE_WRATH_OF_MARS_NO_MILITARY` (44), `MESSAGE_WRATH_OF_VENUS`
  (45), `MESSAGE_GODS_UNHAPPY` (55), `MESSAGE_WRATH_OF_NEPTUNE` (81),
  `MESSAGE_WRATH_OF_MARS` (82), `MESSAGE_CERES_IS_UPSET` (91),
  `MESSAGE_NEPTUNE_IS_UPSET` (92), `MESSAGE_MERCURY_IS_UPSET` (93),
  `MESSAGE_MARS_IS_UPSET` (94), `MESSAGE_VENUS_IS_UPSET` (95),
  `MESSAGE_BLESSING_FROM_CERES` (96), `MESSAGE_BLESSING_FROM_NEPTUNE` (97),
  `MESSAGE_BLESSING_FROM_MERCURY` (98), `MESSAGE_BLESSING_FROM_MARS` (99),
  `MESSAGE_BLESSING_FROM_VENUS` (100), `MESSAGE_GODS_WRATHFUL` (101) —
  формат «`MESSAGE_X = N` — член C-enum `message_type`» по прецеденту
  существующих констант файла (D5); существующие функции и константы файла
  не изменяются. Верификация: все 19 констант объявлены в `city/Message.kt`
  с точными C-значениями (сверка с `city/message.h:41–45,55,81–82,91–101`);
  `mvn compile` без ошибок.

## 3. Конвертация

- [x] 3.1 Переписать `src/main/kotlin/com/bsl90/exp/julius/city/Gods.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `city/gods.c` +
  `city/gods.h` в один файл в C-порядке (D1, D2) — KDoc файла-заголовка;
  `MAX_GODS = 5` сохраняется как есть (D1); `private const val TIE = 10`
  (D3); 11 публичных top-level `fun` в C-порядке `gods.c:23–404` (D2):
  `cityGodsReset`, `cityGodsResetNeptuneBlessing`,
  `cityGodsCalculateMoods`, `cityGodsCalculateLeastHappy`,
  `cityGodHappiness`, `cityGodWrathBolts`, `cityGodMonthsSinceFestival`,
  `cityGodLeastHappy`, `cityGodSpiritOfMarsPower`,
  `cityGodSpiritOfMarsMarkUsed`, `cityGodNeptuneCreateShipwreckFlotsam`;
  4 static-хелпера → `private fun` на своих местах в C-порядке (D3):
  `performBlessing`, `performSmallCurse`, `performLargeCurse`,
  `updateGodMoods`; C-`int`-параметры — `Int`, `god_type` — `GodType`
  (D3); C-логика переносится дословно с пометками в KDoc (D6): маска
  `randomByte() and 7` (не `mod MAX_GODS`), зажим `wrathBolts` сверху 50,
  `else if`-порядок blessing → small curse → large curse (`happiness += 12`
  / `+= 30`), ранний `return 0` Нептуна без морских путей, sentinel `TIE`
  в ничьих храмов, `maxGod < 4` / `minGod < 4` («баг Венеры» — поведение
  сохраняется, баг описывается в KDoc), штраф фестиваля
  `min(monthsSinceFestival, 40)`, двухступенчатый поиск наименьшего
  счастливого бога (1-based `leastHappyGod`), одноразовый флаг
  `neptuneSankShips`, пороги минимального настроения по населению; KDoc на
  русском у каждой функции (C-имя, `@param`/`@return`, расхождения с C — в
  KDoc). Верификация: файл содержит `MAX_GODS`, все 11 публичных функций и
  4 `private`-хелпера в C-порядке; ни одной пометки **заглушка** в KDoc
  функций модуля; структура соответствует спеке `porting-041-city-gods`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `city/Gods.kt`, `city/Message.kt`, `city/Sentiment.kt`,
  `city/Health.kt`, `figure/FormationLegion.kt`, `scenario/Property.kt`,
  `scenario/Invasion.kt`, `figuretype/Water.kt`, `city/Trade.kt`,
  `game/Settings.kt`); при ошибках — исправить и повторить до зелёной
  сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/gods.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.