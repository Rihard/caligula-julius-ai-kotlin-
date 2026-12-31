package com.bsl90.exp.julius.scenario

/**
 * Свойства сценария — порт `scenario/property.c` (+ `scenario/property.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут свойства сценария,
 * используемые портируемым кодом. Первый файл пакета `scenario`.
 */

/**
 * Климат — умеренный (`CLIMATE_CENTRAL` из `scenario/property.h:7`):
 * значение по умолчанию (нулевая инициализация `scenario.climate`).
 */
const val CLIMATE_CENTRAL = 0

/**
 * Климат — северный (`CLIMATE_NORTHERN` из `scenario/property.h:8`).
 */
const val CLIMATE_NORTHERN = 1

/**
 * Климат — пустыня (`CLIMATE_DESERT` из `scenario/property.h:9`).
 */
const val CLIMATE_DESERT = 2

/**
 * Климат сценария (`scenario_property_climate`) — **заглушка**.
 *
 * Точный перенос: `scenario/property.c:101` возвращает `scenario.climate`
 * (`scenario_climate scenario_property_climate(void)` из
 * `scenario/property.h:46`; enum `scenario_climate` — `scenario/property.h:7–9`).
 *
 * Заглушка: сценарные данные (`scenario/data.h`) ещё не портированы;
 * возвращается [CLIMATE_CENTRAL] — значение `scenario.climate` в нетронутом
 * static-сценарии (нулевая инициализация). Последствие: ветка северного
 * климата в
 * [com.bsl90.exp.julius.building.buildingIndustryUpdateWheatProduction]
 * мертва — пшеница растёт везде.
 *
 * @return Климат сценария (пока всегда [CLIMATE_CENTRAL])
 */
fun scenarioPropertyClimate(): Int = CLIMATE_CENTRAL

/**
 * Стартовый год сценария (`scenario_property_start_year`) — **заглушка**.
 *
 * Точный перенос: `scenario/property.c:106–109` возвращает
 * `scenario.start_year` — стартовый год сценария
 * (`int scenario_property_start_year(void)` из `scenario/property.h:48`;
 * используется `city/labor.c` — условие публикации сообщения
 * `MESSAGE_WORKERS_NEEDED` в `check_employment`).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация, заполняется
 * `scenario/scenario.c` (не перенесён); возвращается 0 — значение
 * `scenario.start_year` в нетронутом сценарии. Последствие: сообщение о
 * нехватке работников публикуется независимо от стартового года сценария.
 *
 * @return Стартовый год сценария (пока 0)
 */
fun scenarioPropertyStartYear(): Int = 0

/**
 * Поставляет ли Рим пшеницу (`scenario_property_rome_supplies_wheat`) — **заглушка**.
 *
 * Точный перенос: `scenario/property.c` возвращает свойство сценария —
 * поставляет ли Рим пшеницу (`int scenario_property_rome_supplies_wheat(void)`
 * из `scenario/property.h:50`; вызывается из
 * [com.bsl90.exp.julius.building.buildingConstructionWarningCheckFoodStocks]).
 *
 * Заглушка: реализация `scenario/property.c` ещё не перенесена; возвращается 0
 * — «Рим не поставляет пшеницу». Последствие: ветка `checkFoodStocks`
 * недостижима из-за [com.bsl90.exp.julius.city.cityPopulation] → 0.
 *
 * @return 1, если Рим поставляет пшеницу (пока 0)
 */
fun scenarioPropertyRomeSuppliesWheat(): Int = 0

/**
 * Стартовые средства сценария (`scenario_initial_funds`) — **заглушка**.
 *
 * Точный перенос: `scenario/property.c:136–139` возвращает
 * `scenario.initial_funds` — стартовую казну сценария
 * (`int scenario_initial_funds(void)` из `scenario/property.h:60`;
 * вызывается из `city_data_init_scenario`, `city/data.c:43`).
 *
 * Заглушка: реализация `scenario/property.c` ещё не перенесена; сценарные
 * данные (`scenario/data.h`) не портированы; возвращается 0 — значение
 * `scenario.initial_funds` в нетронутом static-сценарии (нулевая
 * инициализация). Последствие: до порта модуля
 * [com.bsl90.exp.julius.city.cityDataInitScenario] кладёт в казну 0.
 *
 * @return Стартовые средства сценария (пока 0)
 */
fun scenarioInitialFunds(): Int = 0

/**
 * Является ли сценарий пользовательским (`scenario_is_custom`) — **заглушка**.
 *
 * Точный перенос: `scenario/property.c:6–9` возвращает
 * `scenario.settings.is_custom` (`int scenario_is_custom(void)` из
 * `scenario/property.h:12`; вызывается из
 * [com.bsl90.exp.julius.city.cityEmperorInitScenario] для ветки кастомного
 * сценария).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация, заполняется
 * `scenario/scenario.c` (не перенесён); возвращается 0 — «не кастомный».
 * Последствие: ветка кастомного сценария в `cityEmperorInitScenario` мертва.
 *
 * @return 1, если сценарий пользовательский (пока 0)
 */
fun scenarioIsCustom(): Int = 0

/**
 * Стартовая милость императора сценария (`scenario_starting_favor`) —
 * **заглушка**.
 *
 * Точный перенос: `scenario/property.c:51–54` возвращает
 * `scenario.settings.starting_favor` (`int scenario_starting_favor(void)` из
 * `scenario/property.h:23`; вызывается из
 * [com.bsl90.exp.julius.city.cityEmperorInitScenario]).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация, заполняется
 * `scenario/scenario.c` (не перенесён); возвращается 0 — значение
 * `scenario.settings.starting_favor` в нетронутом сценарии. Последствие:
 * милость стартует с 0.
 *
 * @return Стартовая милость (пока 0)
 */
fun scenarioStartingFavor(): Int = 0

/**
 * Стартовые личные сбережения сценария (`scenario_starting_personal_savings`)
 * — **заглушка**.
 *
 * Точный перенос: `scenario/property.c:56–59` возвращает
 * `scenario.settings.starting_personal_savings` (`int
 * scenario_starting_personal_savings(void)` из `scenario/property.h:24`;
 * вызывается из [com.bsl90.exp.julius.city.cityEmperorInitScenario]).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация, заполняется
 * `scenario/scenario.c` (не перенесён); возвращается 0 — значение
 * `scenario.settings.starting_personal_savings` в нетронутом сценарии.
 * Последствие: сбережения стартуют с 0.
 *
 * @return Стартовые личные сбережения (пока 0)
 */
fun scenarioStartingPersonalSavings(): Int = 0

/**
 * Ранг игрока в пользовательском сценарии (`scenario_property_player_rank`) —
 * **заглушка**.
 *
 * Точный перенос: `scenario/property.c:121–124` возвращает
 * `scenario.player_rank` (`int scenario_property_player_rank(void)` из
 * `scenario/property.h:54`; вызывается из
 * [com.bsl90.exp.julius.city.cityEmperorInitScenario] в ветке кастомного
 * сценария).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация, заполняется
 * `scenario/scenario.c` (не перенесён); возвращается 0 — значение
 * `scenario.player_rank` в нетронутом сценарии. Последствие: кастомная ветка
 * ставит ранг 0 (мертва, пока [scenarioIsCustom] == 0).
 *
 * @return Ранг игрока сценария (пока 0)
 */
fun scenarioPropertyPlayerRank(): Int = 0

/**
 * Спасательный заём сценария (`scenario_rescue_loan`) — **заглушка**.
 *
 * Точный перенос: `scenario/property.c:141–144` возвращает
 * `scenario.rescue_loan` (`int scenario_rescue_loan(void)` из
 * `scenario/property.h:62`; вызывается из
 * [com.bsl90.exp.julius.city.cityEmperorUpdate] — в ветке первого спасательного
 * займа при долге города).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация, заполняется
 * `scenario/scenario.c` (не перенесён); возвращается 0 — значение
 * `scenario.rescue_loan` в нетронутом сценарии. Последствие: спасательный
 * заём равен 0.
 *
 * @return Сумма спасательного займа сценария (пока 0)
 */
fun scenarioRescueLoan(): Int = 0

/**
 * Ранг кампании сценария (`scenario_campaign_rank`) — **заглушка**.
 *
 * Точный перенос: `scenario/property.c:16–19` возвращает
 * `scenario.settings.campaign_rank` (`int scenario_campaign_rank(void)` из
 * `scenario/property.h:15`; вызывается из `city/gods.c:219` — большая порча
 * не срабатывает в ранних сценариях при ранге < 4).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация, заполняется
 * `scenario/scenario.c` (не перенесён); возвращается 0 — значение
 * `scenario.settings.campaign_rank` в нетронутом сценарии. Последствие:
 * ранг 0 < 4 — большая порча богов не срабатывает в ранних сценариях
 * (ветка `gods.c:219–223` сбрасывает `small_curse_done` и выходит).
 *
 * @return Ранг кампании сценария (пока 0)
 */
fun scenarioCampaignRank(): Int = 0

/**
 * Признак первого обучения (`scenario_is_tutorial_1`) — **заглушка**.
 *
 * Точный перенос: `scenario/property.c:36–39` возвращает
 * `!scenario.settings.is_custom && scenario.settings.campaign_rank == 0`
 * (`int scenario_is_tutorial_1(void)` из `scenario/property.h:19`;
 * вызывается из `city/gods.c:161` — в обучении настроение бога не опускается
 * ниже 50).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация, заполняется
 * `scenario/scenario.c` (не перенесён); возвращается 0 — «первое обучение не
 * запущено». Последствие: пол настроения бога 50 в обучении не применяется —
 * настроение может опускаться ниже 50 с первого дня.
 *
 * @return 1, если запущено первое обучение (пока всегда 0)
 */
fun scenarioIsTutorial1(): Int = 0

/**
 * Признак второго обучения (`scenario_is_tutorial_2`) — **заглушка**.
 *
 * Точный перенос: `scenario/property.c:41–44` возвращает
 * `!scenario.settings.is_custom && scenario.settings.campaign_rank == 1`
 * (`int scenario_is_tutorial_2(void)` из `scenario/property.h:20`;
 * вызывается из `city/health.c:94` — во втором обучении здоровье города
 * фиксируется на 50).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация, заполняется
 * `scenario/scenario.c` (не перенесён); возвращается 0 — «второе обучение не
 * запущено». Последствие: 0 — обновление здоровья не пропускается во втором
 * обучении (ветка `health.c:94–98` не срабатывает по tutorial-2).
 *
 * @return 1, если запущено второе обучение (пока всегда 0)
 */
fun scenarioIsTutorial2(): Int = 0

/**
 * Признак открытой игры (`scenario_is_open_play`) — **заглушка**.
 *
 * Точный перенос: `scenario/property.c:91–94` возвращает
 * `scenario.is_open_play` (`int scenario_is_open_play(void)` из
 * `scenario/property.h:42`; вызывается из `city/ratings.c:499` — в
 * [com.bsl90.exp.julius.city.updateFavorRating]: в открытой игре милость
 * фиксируется на 50 и ранний возврат).
 *
 * Заглушка: глобал `scenario` — нулевая инициализация, заполняется
 * `scenario/scenario.c` (не перенесён); возвращается 0 — «открытая игра не
 * запущена». Последствие: open-play-ветка
 * [com.bsl90.exp.julius.city.updateFavorRating] не берётся — милость
 * пересчитывается всегда штатным сценарием до переноса `scenario/property.c`.
 *
 * @return 1, если запущена открытая игра (пока всегда 0)
 */
fun scenarioIsOpenPlay(): Int = 0