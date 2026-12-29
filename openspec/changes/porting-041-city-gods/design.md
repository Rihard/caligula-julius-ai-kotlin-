# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/gods.c` (404 строки) + `city/gods.h` (29 строк):**
- `gods.h:4` — `#define MAX_GODS 5`; `gods.h:6–27` — 11 объявлений
  публичных функций;
- `gods.c` — 11 публичных функций и 4 static-хелпера: сброс
  (`gods.c:23–43`), `perform_blessing` (45–69), `perform_small_curse`
  (71–102), `perform_large_curse` (104–150), `update_god_moods` (152–248),
  `city_gods_calculate_moods` (250–339), `city_gods_calculate_least_happy`
  (341–364), геттеры (366–404);
- константа `TIE 10` (`gods.c:21`) — sentinel ничьих при поиске бога с
  наибольшим/наименьшим числом храмов;
- `#include`: `building/count.h`, `building/granary.h`,
  `building/industry.h`, `city/culture.h`, `city/data_private.h`,
  `city/health.h`, `city/message.h`, `city/sentiment.h`, `city/trade.h`,
  `core/calc.h`, `core/random.h`, `figure/formation_legion.h`,
  `figuretype/water.h`, `game/settings.h`, `game/time.h`,
  `scenario/property.h`, `scenario/invasion.h`.

**Зависимости — что уже есть (проверено поиском по `src/main/kotlin`):**
- глобал `cityData` — `city/DataPrivate.kt`; подструктура `religion`
  (`CityDataReligion`: `gods[5]` — `GodStatus` с 9 полями,
  `leastHappyGod`, `angryMessageDelay`, `venusCurseActive`,
  `neptuneDoubleTradeActive`, `neptuneSankShips`, `marsSpiritPower`,
  `DataPrivate.kt:1010–1046`), `trade` (`CityDataTrade.numSeaRoutes`,
  `DataPrivate.kt:1367`), `health` (`CityDataHealth.value`,
  `DataPrivate.kt:849`), `population` (`CityDataPopulation.population`,
  `DataPrivate.kt:581`) — полный порт, change 034;
- `GodType` (enum `god_type`, `city/constants.h:45–51`) —
  `city/Constants.kt:193`;
- `buildingCountTotal` — `building/Count.kt:305`; константы храмов
  `BuildingType.SMALL_TEMPLE_*`/`LARGE_TEMPLE_*` (60–69) —
  `building/Type.kt:223–251`;
- `buildingGranaryBless` — `building/Granary.kt:784`;
  `buildingGranaryWarehouseCurse` — `building/Granary.kt:840`;
- `buildingBlessFarms` — `building/Industry.kt:257`;
  `buildingCurseFarms` — `building/Industry.kt:279`;
- `cityCultureCoverageReligion(god: GodType)` — `city/Culture.kt:136`;
- `cityMessagePost` — `city/Message.kt:324`;
- `citySentimentChangeHappiness` — `city/Sentiment.kt:49`;
- `calcBound` (тождество, `core/Calc.kt:134`), `randomByte` (→ 0,
  `core/Random.kt:24`), `gameTimeDay` (→ 0, `game/Time.kt:30`),
  `scenarioIsCustom` (→ 0, `scenario/Property.kt:93`) — существующие
  заглушки, которые модуль использует и **не трогает**.

**Зависимости — чего нет:**
- `citySentimentSetMaxHappiness` (C `city_sentiment_set_max_happiness`,
  `city/sentiment.h:10`, реализация `city/sentiment.c:40–52` — зажим
  `house_happiness` всех домов до `max`) — используется `gods.c:96,136`;
- `citySentimentUpdate` (C `city_sentiment_update`, `city/sentiment.h:20`,
  реализация `city/sentiment.c:166+` — пересчёт настроения всех домов) —
  используется `gods.c:99,146`;
- `cityHealthChange` (C `city_health_change`, `city/health.h:6`,
  реализация `city/health.c:17–20` — `calc_bound(health + amount, 0, 100)`)
  — используется `gods.c:98,139,141,143`;
- `formationLegionCurse` (C `formation_legion_curse`,
  `figure/formation_legion.h:29`, реализация
  `figure/formation_legion.c:269+` — порча самой сильной легионной
  формации) — используется `gods.c:127`;
- `scenarioCampaignRank` (C `scenario_campaign_rank`,
  `scenario/property.h:15`, реализация `scenario/property.c:16–19`) —
  используется `gods.c:219`;
- `scenarioIsTutorial1` (C `scenario_is_tutorial_1`,
  `scenario/property.h:19`, реализация `scenario/property.c:36–39`) —
  используется `gods.c:161`;
- `scenarioInvasionStartFromMars` (C `scenario_invasion_start_from_mars`,
  `scenario/invasion.h:15`, реализация `scenario/invasion.c:398+` — запуск
  вторжения варваров по миссии кампании) — используется `gods.c:88,129`;
- `figureSinkAllShips` (C `figure_sink_all_ships`, `figuretype/water.h:14`,
  реализация `figuretype/water.c:303+` — потопление всех живых кораблей) —
  используется `gods.c:80,117`; файла `figuretype/Water.kt` нет;
- `cityTradeStartSeaTradeProblems` (C `city_trade_start_sea_trade_problems`,
  `city/trade.h:13`, реализация `city/trade.c:56–59` — запись
  `sea_trade_problem_duration`) — используется `gods.c:119`; файла
  `city/Trade.kt` нет;
- `settingGodsEnabled` (C `setting_gods_enabled`, `game/settings.h:66`,
  реализация `game/settings.c:332–335` — `data.gods_enabled`) —
  используется `gods.c:205`; файла `game/Settings.kt` нет;
- 19 констант `MESSAGE_*` (C-enum `message_type`, `city/message.h`):
  `MESSAGE_WRATH_OF_CERES` (41), `MESSAGE_WRATH_OF_NEPTUNE_NO_SEA_TRADE`
  (42), `MESSAGE_WRATH_OF_MERCURY` (43), `MESSAGE_WRATH_OF_MARS_NO_MILITARY`
  (44), `MESSAGE_WRATH_OF_VENUS` (45), `MESSAGE_GODS_UNHAPPY` (55),
  `MESSAGE_WRATH_OF_NEPTUNE` (81), `MESSAGE_WRATH_OF_MARS` (82),
  `MESSAGE_CERES_IS_UPSET` (91) … `MESSAGE_VENUS_IS_UPSET` (95),
  `MESSAGE_BLESSING_FROM_CERES` (96) … `MESSAGE_BLESSING_FROM_VENUS` (100),
  `MESSAGE_GODS_WRATHFUL` (101) — используются `gods.c` (19 мест); в
  `city/Message.kt` перенесены только константы других модулей.

**Существующее состояние `city/Gods.kt`:** файл — заглушка (KDoc:
«файл-заглушка модуля `city/gods.c` (+ `city/gods.h`)»): `MAX_GODS = 5` и
`cityGodsReset` (no-op). Маркер `original/src/city/gods.done` отсутствует.

**Потребители:** C-потребители (не портированы) — `city/data.c`
(`city_gods_reset`), `city/festival.c`, `city/message.c`,
`window/advisor/religion.c` и др. Kotlin-потребителей `cityGodsReset`/
`MAX_GODS` нет (вызовы появятся при порте C-потребителей) — имена функций
сохраняются, правок не требуют.

## Goals / Non-Goals

**Goals:**
- Точный перенос `city/gods.c` + `city/gods.h` в один файл
  `city/Gods.kt`: 11 публичных top-level `fun` + 4 `private fun` в
  C-порядке; `MAX_GODS` сохраняется;
- 10 заглушек зависимостей (8 файлов) и 19 констант `MESSAGE_*` по правилу
  stubs-and-markers.md;
- дословное сохранение C-логики (маска `random_byte() & 7`, sentinel `TIE`,
  ранние выходы blessing/curse, пороги гневных ударов) с пометками в KDoc;
- `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реализация `city/sentiment.c`, `city/health.c`, `city/trade.c`,
  `figure/formation_legion.c`, `figuretype/water.c`, `game/settings.c`,
  `scenario/property.c`, `scenario/invasion.c` целиком — только заглушки;
- Перенос остальных функций `city/Message.kt` (только 19 констант богов);
- Реализация C-потребителей (`city/data.c`, `city/festival.c` и др.) — не
  портированы.

## Decisions

### D1: `Gods.kt` — переписываемый файл, `MAX_GODS` сохраняется

`city/Gods.kt` существует и помечен заглушкой (правило задачи 2:
«перепиши»). Файл переписывается по скиллу `convert-c-to-kotlin`: KDoc
файла-заголовка → `MAX_GODS` → функции в C-порядке. `MAX_GODS = 5` уже
перенесён (`gods.h:4`) — сохраняется как есть (публичный `const val`,
потребители сериализации `city/data.c` используют его как границу циклов).
Существующая заглушка `cityGodsReset` заменяется реальной реализацией под
тем же именем. Альтернатива — удалить файл и создать заново: отклонена —
лишний diff без выгоды, `MAX_GODS` в любом случае остаётся.

### D2: Порядок объявлений — точный C-порядок `gods.c`

KDoc файла-заголовка → `MAX_GODS` → `cityGodsReset` →
`cityGodsResetNeptuneBlessing` → `performBlessing` → `performSmallCurse` →
`performLargeCurse` → `updateGodMoods` → `cityGodsCalculateMoods` →
`cityGodsCalculateLeastHappy` → `cityGodHappiness` → `cityGodWrathBolts` →
`cityGodMonthsSinceFestival` → `cityGodLeastHappy` →
`cityGodSpiritOfMarsPower` → `cityGodSpiritOfMarsMarkUsed` →
`cityGodNeptuneCreateShipwreckFlotsam` (порядок `gods.c:23–404`;
static-хелперы — на своих местах в C-порядке: `performBlessing`/
`performSmallCurse`/`performLargeCurse` перед `updateGodMoods`, который их
вызывает; правило «повторяй порядок C-файла», прецедент D2 change 040).

### D3: Static-хелперы → `private fun`, `TIE` → `private const val`, `god_type` → `GodType`

4 static-функции `gods.c` (`perform_blessing`, `perform_small_curse`,
`perform_large_curse`, `update_god_moods`) — file-scope в C, то есть
`private fun` в Kotlin (не публичный API модуля). `#define TIE 10`
(`gods.c:21`) — `private const val TIE = 10` в файле модуля. C-enum
`god_type` уже перенесён как `GodType` (`city/Constants.kt:193`) — нового
типа нет: private-хелперы принимают `GodType` (согласуется с
`cityCultureCoverageReligion(god: GodType)`), а `switch (i)` в
`cityGodsCalculateMoods` (подсчёт храмов, `gods.c:263–284`) переносится
как `when` по `GodType.X.value` в цикле `for (i in 0 until MAX_GODS)` —
прецедент обхода богов в `city/Culture.kt:380,410`.

### D4: Заглушки зависимостей — 10 функций в 8 файлах

Отсутствующие зависимости пишутся заглушками по правилу stubs-and-markers.md
(«отсутствие зависимости — норма»; зависимый модуль «заодно» не
реализуется). Каждая заглушка — в файле-владельце C-модуля, KDoc: слово
**заглушка**, C-файл, что делает C, последствия:
- `city/Sentiment.kt`: `citySentimentSetMaxHappiness(max: Int)` (C
  `city/sentiment.c:40–52` — зажим настроения домов до `max`).
  Последствие: порча Венеры не опускает потолок настроения домов —
  `citySentimentChangeHappiness(-5/-10)` не на что действовать;
  `citySentimentUpdate()` (C `city/sentiment.c:166+` — пересчёт настроения
  всех домов). Последствие: настроение домов не пересчитывается после
  порчи Венеры;
- `city/Health.kt`: `cityHealthChange(amount: Int)` (C `city/health.c:17–20`
  — `calc_bound(health + amount, 0, 100)`). Последствие: здоровье города не
  падает от порчи Венеры;
- `figure/FormationLegion.kt`: `formationLegionCurse(): Int` (C
  `figure/formation_legion.c:269+` — порча самой сильной легионной
  формации, возвращает 1 при найденной). Последствие: большая порча Марса
  всегда видит «нет военных» (`MESSAGE_WRATH_OF_MARS_NO_MILITARY`);
- `scenario/Property.kt`: `scenarioCampaignRank(): Int` (C
  `scenario/property.c:16–19`). Последствие: ранг 0 < 4 — большая порча не
  срабатывает в ранних сценариях (ветка `gods.c:219–223`);
  `scenarioIsTutorial1(): Int` (C `scenario/property.c:36–39`).
  Последствие: пол настроения бога 50 в обучении не применяется;
- `scenario/Invasion.kt`: `scenarioInvasionStartFromMars(): Int` (C
  `scenario/invasion.c:398+` — запуск вторжения по миссии кампании).
  Последствие: малая/большая порча Марса всегда «нет военных»;
- `figuretype/Water.kt` (новый файл): `figureSinkAllShips()` (C
  `figuretype/water.c:303+` — потопление всех живых кораблей).
  Последствие: корабли Нептуна не тонут;
- `city/Trade.kt` (новый файл): `cityTradeStartSeaTradeProblems(duration:
  Int)` (C `city/trade.c:56–59` — запись `sea_trade_problem_duration`).
  Последствие: морская торговля не получает проблем после порчи Нептуна;
- `game/Settings.kt` (новый файл): `settingGodsEnabled(): Int` (C
  `game/settings.c:332–335` — `data.gods_enabled`). Последствие: 0 —
  месячная обработка blessing/curse прерывается на `gods.c:205–207`
  (настроения и гневные удары при этом копятся).
Альтернатива — реализовать C-модули целиком: отклонена — правило
stubs-and-markers.md запрещает реализовывать зависимый модуль «заодно».
Каждая заглушка — в своём файле (правило «одна таска — один файл»).

### D5: Константы `MESSAGE_*` — в `city/Message.kt`

19 констант принадлежат C-enum `message_type` (`city/message.h`) — файл-
владелец `city/Message.kt`, где уже принят формат «`MESSAGE_X = N` — член
C-enum `message_type`» (прецедент: `MESSAGE_ROAD_TO_ROME_BLOCKED = 80` и
другие, добавленные предыдущими change-ами). Значения — точные C-номера
(41–45, 55, 81–82, 91–101). Альтернатива — константы в `city/Gods.kt`:
отклонена — нарушает правило «один C-модуль — один файл» в обратную
сторону (константы message.h не могут жить в gods.kt) и расхождение с
прецедентом Message.kt.

### D6: Дословный перенос C-логики с пометками в KDoc

Места, где C-код нетривиален и легко «улучшается» молча:
1. `update_god_moods` (`gods.c:174`) — `random_byte() & 7`: маска 7 даёт
   0..7, а богов 5 — `godId` может быть >= `MAX_GODS` (ветки
   `gods.c:200–204,208`); сохраняется дословно, не `mod MAX_GODS`;
2. `update_god_moods` (`gods.c:188–190`) — зажим `wrath_bolts` сверху 50
   после инкремента;
3. `update_god_moods` (`gods.c:213–229`) — порядок blessing → small curse
   → large curse в `else if`-цепочке (один бог — одно событие в месяц);
   малая порча даёт `happiness += 12`, большая — `+= 30`; большая порча
   при `scenario_campaign_rank() < 4 && !scenario_is_custom()` сбрасывает
   `small_curse_done` и выходит **без** обнуления `wrath_bolts`;
4. `perform_large_curse` (`gods.c:112–120`) — единственная ветка с ранним
   `return 0` (Нептун без морских путей); `return 1` в конце;
5. `city_gods_calculate_moods` (`gods.c:258–297`) — sentinel `TIE = 10`
   для ничьих max/min бога; `max_god < 4` / `min_god < 4` (Венера, индекс
   4, никогда не получает бонус/штраф — «BUG poor Venus» в комментарии C
   `gods.c:307` — сохраняется поведение, баг описывается в KDoc);
6. `city_gods_calculate_moods` (`gods.c:300–304`) — штраф фестиваля
   `min(months_since_festival, 40)`, `target_happiness += 12 - penalty`;
7. `city_gods_calculate_least_happy` (`gods.c:341–364`) — двухступенчатый
   поиск: сначала максимальный `wrath_bolts` (приоритет), иначе минимум
   настроения < 40; результат — 1-based индекс в `least_happy_god`;
8. `city_god_neptune_create_shipwreck_flotsam` (`gods.c:396–404`) —
   одноразовый флаг: читает и обнуляет `neptune_sank_ships`;
9. `city_gods_calculate_moods` (`gods.c:319–331`) — пороги минимального
   настроения по населению (50/40/30/20/10/0 при 100/200/300/400/500);
   `calc_bound` — существующая заглушка-тождество (поведение C
   восстанавливается при порте `core/calc.c`).
Все переносятся дословно; нетривиальные — пометка в KDoc («заметил баг C —
сохрани поведение и опиши его в KDoc»).

## Risks / Trade-offs

- [`random_byte() & 7` — маска 7 при 5 богах (D6.1)] → риск «починить» до
  `mod MAX_GODS` или `& (MAX_GODS - 1)`; снимается построчной сверкой с
  `gods.c:174–208`.
- [`TIE`-логика ничьих (D6.5)] → риск перепутать сброс `max_god`/`min_god`
  при равенстве (`num_temples == max_temples` → `max_god = TIE`); снимается
  построчной сверкой с `gods.c:285–296`.
- [Порядок blessing/curse в `else if`-цепочке (D6.3)] → риск «разделить» на
  независимые `if` (бог получит и благословение, и порчу в один месяц);
  снимается построчной сверкой с `gods.c:210–229`.
- [Заглушка `settingGodsEnabled` → 0 (D4)] → месячная обработка
  blessing/curse прерывается; принимается: честная заглушка с последствиями
  в KDoc, реализация — при переносе `game/settings.c`.
- [Заглушка `scenarioIsTutorial1` → 0 (D4)] → пол настроения 50 в обучении
  не применяется; принимается — тот же прецедент, что остальные заглушки
  scenario-модуля.
- [Переписывание `Gods.kt` (D1)] → риск потерять `MAX_GODS` или имя
  `cityGodsReset`; снимается сохранением обоих и проверкой компиляции.
- [Откат] → тривиален: `git checkout` 9 Kotlin-файлов + удаление маркера
  `original/src/city/gods.done` + удаление 3 новых файлов-заглушек
  (`figuretype/Water.kt`, `city/Trade.kt`, `game/Settings.kt`).

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/gods.done`
   отсутствует; состояние `city/Gods.kt` зафиксировано (заглушка —
   стратегия «переписать», D1).
2. Проверка зависимостей (read-only): `cityData` с 4 подструктурами,
   `GodType`, `buildingCountTotal`, константы храмов `BuildingType`,
   `buildingGranaryBless`, `buildingGranaryWarehouseCurse`,
   `buildingBlessFarms`, `buildingCurseFarms`, `cityCultureCoverageReligion`,
   `cityMessagePost`, `citySentimentChangeHappiness`, `calcBound`,
   `randomByte`, `gameTimeDay`, `scenarioIsCustom` — присутствуют;
   отсутствуют 10 функций и 19 констант `MESSAGE_*` (D4–D5).
3. Заглушки: `citySentimentSetMaxHappiness` + `citySentimentUpdate` в
   `city/Sentiment.kt`; `cityHealthChange` в `city/Health.kt`;
   `formationLegionCurse` в `figure/FormationLegion.kt`;
   `scenarioCampaignRank` + `scenarioIsTutorial1` в `scenario/Property.kt`;
   `scenarioInvasionStartFromMars` в `scenario/Invasion.kt`;
   `figureSinkAllShips` в новом `figuretype/Water.kt`;
   `cityTradeStartSeaTradeProblems` в новом `city/Trade.kt`;
   `settingGodsEnabled` в новом `game/Settings.kt` (D4).
4. Константы: 19 `MESSAGE_*` в `city/Message.kt` (D5).
5. `city/Gods.kt`: полный перенос `gods.c` + `gods.h` (D1–D3, D6).
6. `mvn compile` до зелёной сборки.
7. Маркер `original/src/city/gods.done`.
8. После выполнения — архивация change (`openspec archive`).

Откат: `git checkout` Kotlin-файлов + удаление маркера и 3 новых файлов.

## Open Questions

Нет.