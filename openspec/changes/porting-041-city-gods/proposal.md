# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/gods.c` (+ `city/gods.h`) — религиозный модуль города:
сброс богов (`gods.c:23–43`), благословения и порчи пяти богов — малая,
большая и благословение (`gods.c:45–150`), ежемесячное обновление настроений
богов с гневными ударами, благословениями, порчами и гневными сообщениями
(`gods.c:152–248`), расчёт целевого настроения богов по покрытию религии,
числу храмов, штрафам за месяцы без фестиваля и населению (`gods.c:250–339`),
поиск наименьшего счастливого бога (`gods.c:341–364`) и геттеры состояния
богов (`gods.c:366–404`). 404 строки: 11 публичных функций, 4 static-хелпера,
константа `TIE` и `MAX_GODS` из заголовка.

Kotlin-файл `city/Gods.kt` **существует, но является заглушкой** (KDoc:
«файл-заглушка модуля `city/gods.c` (+ `city/gods.h`)»): перенесены только
`MAX_GODS` и `cityGodsReset` (no-op). Маркера `original/src/city/gods.done`
нет. По правилу задачи 2 (KDoc — заглушка) файл **переписывается** реальной
реализацией.

## What Changes

- `src/main/kotlin/com/bsl90/exp/julius/city/Gods.kt` — **переписываемый
  файл** (сейчас заглушка): полный перенос `city/gods.c` + `city/gods.h`
  по скиллу `convert-c-to-kotlin`:
  - `MAX_GODS = 5` сохраняется как есть (уже перенесён);
  - 11 публичных top-level `fun` в C-порядке `gods.c` (существующая
    заглушка `cityGodsReset` заменяется реальной реализацией под тем же
    именем, 10 добавляются новыми);
  - 4 static-хелпера → `private fun` в C-порядке (`performBlessing`,
    `performSmallCurse`, `performLargeCurse`, `updateGodMoods`);
  - `#define TIE 10` (`gods.c:21`) → `private const val TIE = 10`;
  - KDoc на русском у каждой функции (C-имя, `@param`/`@return`, нетривиальные
    детали — в частности, пороги гневных ударов, порядок blessing/curse и
    «баг Венеры» из комментария C).
- `src/main/kotlin/com/bsl90/exp/julius/city/Message.kt` — 19 констант
  `MESSAGE_*` (C-enum `message_type`, `city/message.h`): благословения
  (96–100), «испортились» (91–95), гнев (41–45, 81–82, 101) и
  `MESSAGE_GODS_UNHAPPY` (55) — используются `gods.c` (19 мест), в файле
  отсутствуют.
- `src/main/kotlin/com/bsl90/exp/julius/city/Sentiment.kt` — **заглушки**
  `citySentimentSetMaxHappiness` (C `city_sentiment_set_max_happiness`,
  `city/sentiment.h:10`) и `citySentimentUpdate` (C `city_sentiment_update`,
  `city/sentiment.h:20`) — используются `gods.c` (3 места).
- `src/main/kotlin/com/bsl90/exp/julius/city/Health.kt` — **заглушка**
  `cityHealthChange` (C `city_health_change`, `city/health.h:6`) —
  используется `gods.c` (4 места).
- `src/main/kotlin/com/bsl90/exp/julius/figure/FormationLegion.kt` —
  **заглушка** `formationLegionCurse` (C `formation_legion_curse`,
  `figure/formation_legion.h:29`) — используется `gods.c` (1 место).
- `src/main/kotlin/com/bsl90/exp/julius/scenario/Property.kt` — **заглушки**
  `scenarioCampaignRank` (C `scenario_campaign_rank`,
  `scenario/property.h:15`) и `scenarioIsTutorial1` (C
  `scenario_is_tutorial_1`, `scenario/property.h:19`) — используются
  `gods.c` (3 места).
- `src/main/kotlin/com/bsl90/exp/julius/scenario/Invasion.kt` — **заглушка**
  `scenarioInvasionStartFromMars` (C `scenario_invasion_start_from_mars`,
  `scenario/invasion.h:15`) — используется `gods.c` (2 места).
- `src/main/kotlin/com/bsl90/exp/julius/figuretype/Water.kt` — **новый файл**
  с **заглушкой** `figureSinkAllShips` (C `figure_sink_all_ships`,
  `figuretype/water.h:14`) — используется `gods.c` (2 места).
- `src/main/kotlin/com/bsl90/exp/julius/city/Trade.kt` — **новый файл** с
  **заглушкой** `cityTradeStartSeaTradeProblems` (C
  `city_trade_start_sea_trade_problems`, `city/trade.h:13`) — используется
  `gods.c` (1 место).
- `src/main/kotlin/com/bsl90/exp/julius/game/Settings.kt` — **новый файл** с
  **заглушкой** `settingGodsEnabled` (C `setting_gods_enabled`,
  `game/settings.h:66`) — используется `gods.c` (1 место).
- Маркер `original/src/city/gods.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-041-city-gods`: религиозный модуль города — сброс богов,
  благословения и порчи пяти богов, ежемесячное обновление настроений с
  гневными ударами и сообщениями, расчёт целевого настроения по покрытию
  религии и храмам, поиск наименьшего счастливого бога и геттеры состояния
  богов.

### Modified Capabilities

Нет — `city/message.h`-константы и заглушки зависимостей не меняют
требований существующих спек (прецедент change 040: зависимости описаны
внутри спеки модуля).

## Impact

- **Переписываемый код:** `city/Gods.kt` (заглушка → полный перенос).
- **Дополняемый код:** `city/Message.kt` (19 констант), `city/Sentiment.kt`
  (2 заглушки), `city/Health.kt` (1 заглушка), `figure/FormationLegion.kt`
  (1 заглушка), `scenario/Property.kt` (2 заглушки), `scenario/Invasion.kt`
  (1 заглушка) — существующие функции файлов не изменяются.
- **Новые файлы-заглушки:** `figuretype/Water.kt`, `city/Trade.kt`,
  `game/Settings.kt` (по одному файлу-заглушке на C-модуль).
- **Зависимости, которые уже есть (не трогаются):** `cityData` с
  подструктурами `religion` (`CityDataReligion`), `trade`
  (`numSeaRoutes`), `health` (`value`), `population` (`population`) —
  `city/DataPrivate.kt`; `GodType` — `city/Constants.kt`;
  `buildingCountTotal` — `building/Count.kt`; `buildingGranaryBless`,
  `buildingGranaryWarehouseCurse` — `building/Granary.kt`;
  `buildingBlessFarms`, `buildingCurseFarms` — `building/Industry.kt`;
  `cityCultureCoverageReligion` — `city/Culture.kt`; `cityMessagePost` —
  `city/Message.kt`; `citySentimentChangeHappiness` — `city/Sentiment.kt`;
  `calcBound` — `core/Calc.kt`; `randomByte` — `core/Random.kt`;
  `gameTimeDay` — `game/Time.kt`; `scenarioIsCustom` —
  `scenario/Property.kt`; константы храмов `BuildingType` —
  `building/Type.kt`.
- **Оригинальные исходники:** только маркер `original/src/city/gods.done`.
- **C-потребители (не портированы):** `city/data.c`, `city/festival.c`,
  `city/message.c`, `window/advisor/religion.c` и др. — вызывают
  `city_gods_*`; имена функций сохраняются, правок не требуют.