package com.bsl90.exp.julius.game

/**
 * Обучение (туториал) — часть `game/tutorial.c` (+ `game/tutorial.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `game/tutorial.c` этот файл
 * дополняется реальными функциями на месте. Сейчас перенесены только функции
 * обучения первого пожара/обрушения — **заглушки** (D5): в C читают
 * `data.tutorial1` (обучение первого пожара/обрушения, `game/tutorial.c:152–187`,
 * объявление `game/tutorial.h:35–41`); заглушки бессостоятельны —
 * «туториал не вмешивается».
 */

/**
 * Режимы кнопок строительства обучения (`tutorial_build_buttons`) — порт
 * enum из `game/tutorial.h:12–21`.
 *
 * Определяют, какой набор правил включает меню строительства: обычный режим
 * или ограниченный набор этапа обучения (первый пожар/обрушение,
 * население 250/450).
 */
enum class TutorialBuildButtons(val value: Int) {
    /** TUT_BUILD_NORMAL = 0 — обычный режим меню */
    TUT_BUILD_NORMAL(0),

    /** TUT1_BUILD_START(1) — обучение первого пожара: начало */
    TUT1_BUILD_START(1),

    /** TUT1_BUILD_AFTER_FIRE(2) — обучение первого пожара: после пожара */
    TUT1_BUILD_AFTER_FIRE(2),

    /** TUT1_BUILD_AFTER_COLLAPSE(3) — обучение первого обрушения: после обрушения */
    TUT1_BUILD_AFTER_COLLAPSE(3),

    /** TUT2_BUILD_START(4) — обучение второго этапа: начало */
    TUT2_BUILD_START(4),

    /** TUT2_BUILD_UP_TO_250(5) — обучение второго этапа: до населения 250 */
    TUT2_BUILD_UP_TO_250(5),

    /** TUT2_BUILD_UP_TO_450(6) — обучение второго этапа: до населения 450 */
    TUT2_BUILD_UP_TO_450(6),

    /** TUT2_BUILD_AFTER_450(7) — обучение второго этапа: после 450 */
    TUT2_BUILD_AFTER_450(7);

    companion object {
        /**
         * Возвращает режим по числовому значению или `null`.
         *
         * @param value Числовое значение режима
         * @return Режим или `null`, если не найден
         */
        fun fromValue(value: Int): TutorialBuildButtons? = entries.find { it.value == value }
    }
}

/**
 * Режим кнопок строительства обучения (`tutorial_get_build_buttons`) —
 * **заглушка**.
 *
 * Точный перенос: `game/tutorial.c` возвращает текущий режим обучения —
 * какой набор правил меню строительства активен (`tutorial_build_buttons
 * tutorial_get_build_buttons(void)` из `game/tutorial.h:27`; вызывается из
 * [com.bsl90.exp.julius.building.buildingMenuUpdate]).
 *
 * Заглушка: реализация `game/tutorial.c` ещё не перенесена; всегда
 * возвращается [TutorialBuildButtons.TUT_BUILD_NORMAL] — «обычный режим».
 * Последствие: tutorial-наборы правил меню недостижимы, всегда применяется
 * [com.bsl90.exp.julius.building.enableNormal] до переноса `game/tutorial.c`.
 *
 * @return Режим кнопок обучения (пока всегда `TUT_BUILD_NORMAL`)
 */
fun tutorialGetBuildButtons(): Int = TutorialBuildButtons.TUT_BUILD_NORMAL.value

/**
 * Потолок населения с учётом обучения (`tutorial_get_population_cap`) —
 * **заглушка**.
 *
 * Точный перенос: `game/tutorial.c:95–111` понижает потолок только в
 * tutorial-сценариях: в сценарии 1 при несобранных fire/collapse/senate
 * возвращает 80, в сценарии 2 — 150 (не построен granary) / 520 (не
 * произведено гончарное дело); в остальных сценариях возвращает
 * `current_cap` как есть (`int tutorial_get_population_cap(int current_cap)`
 * из `game/tutorial.h:29`; вызывается из
 * [com.bsl90.exp.julius.city.cityMigrationUpdate] — `update_status`).
 *
 * Заглушка: реализация `game/tutorial.c` ещё не перенесена; всегда
 * возвращается `currentCap` — «туториал не вмешивается» (прецедент файла:
 * [tutorialExtraFireRisk] → 0). Последствие: в tutorial-сценариях 1/2 потолок
 * населения не понижается до 80/150/520 — миграция идёт до переданного
 * потолка (200000) до переноса `game/tutorial.c`.
 *
 * @param currentCap Текущий потолок населения
 * @return Потолок населения (пока без tutorial-поправки — `currentCap`)
 */
fun tutorialGetPopulationCap(currentCap: Int): Int = currentCap

/**
 * Надбавка к риску пожара от обучения (`tutorial_extra_fire_risk`) —
 * **заглушка**.
 *
 * Точный перенос: `game/tutorial.c:152–155` возвращает `!data.tutorial1.fire`
 * — 1, пока обучение первого пожара не сработало (`int
 * tutorial_extra_fire_risk(void)` из `game/tutorial.h:35`; вызывается из
 * [com.bsl90.exp.julius.building.buildingMaintenanceCheckFireCollapse]).
 *
 * Заглушка: реализация `game/tutorial.c` ещё не перенесена; всегда возвращается
 * 0 — «туториал не вмешивается» (бессостоятельная заглушка, D5). Расхождение с
 * нетронутым состоянием C: в нетронутом C при первом вызове возвращалась 1
 * (`extraFireRisk = 1` — надбавка +5 к риску пожара до срабатывания обучения).
 *
 * @return Надбавка к риску пожара (пока 0)
 */
fun tutorialExtraFireRisk(): Int = 0

/**
 * Надбавка к риску обрушения от обучения (`tutorial_extra_damage_risk`) —
 * **заглушка**.
 *
 * Точный перенос: `game/tutorial.c:157–160` возвращает
 * `data.tutorial1.fire && !data.tutorial1.collapse` — 1, пока сработало
 * обучение первого пожара, но ещё не сработало обучение обрушения
 * (`int tutorial_extra_damage_risk(void)` из `game/tutorial.h:37`;
 * вызывается из
 * [com.bsl90.exp.julius.building.buildingMaintenanceCheckFireCollapse]).
 *
 * Заглушка: реализация `game/tutorial.c` ещё не перенесена; всегда
 * возвращается 0 — «туториал не вмешивается» (бессостоятельная заглушка, D5).
 * В нетронутом состоянии C значение совпадает (0 до срабатывания обучения).
 *
 * @return Надбавка к риску обрушения (пока 0)
 */
fun tutorialExtraDamageRisk(): Int = 0

/**
 * Обрабатывает первый пожар (обучение) (`tutorial_handle_fire`) — **заглушка**.
 *
 * Точный перенос: `game/tutorial.c:169–178` при `data.tutorial1.fire == 0`
 * выставляет флаг, обновляет меню зданий, публикует сообщение
 * `MESSAGE_TUTORIAL_FIRE` и возвращает 1 (туториал показал сообщение вместо
 * обычного); иначе возвращает 0 (`int tutorial_handle_fire(void)` из
 * `game/tutorial.h:39`; вызывается из
 * [com.bsl90.exp.julius.building.fireBuilding]).
 *
 * Заглушка: реализация `game/tutorial.c` ещё не перенесена; всегда
 * возвращается 0 — «туториал не вмешивается» (бессостоятельная заглушка, D5):
 * вызывающий код публикует обычное сообщение `MESSAGE_FIRE`. Расхождение с
 * нетронутым состоянием C: в нетронутом C при первом вызове возвращалась 1
 * (`handleFire = 1` — первое сообщение о пожаре заменялось tutorial-сообщением).
 *
 * @return 1, если туториал показал сообщение (пока 0)
 */
fun tutorialHandleFire(): Int = 0

/**
 * Обрабатывает первое обрушение (обучение) (`tutorial_handle_collapse`) —
 * **заглушка**.
 *
 * Точный перенос: `game/tutorial.c:180–189` при `data.tutorial1.collapse == 0`
 * выставляет флаг, обновляет меню зданий, публикует сообщение
 * `MESSAGE_TUTORIAL_COLLAPSE` и возвращает 1 (туториал показал сообщение
 * вместо обычного); иначе возвращает 0 (`int tutorial_handle_collapse(void)`
 * из `game/tutorial.h:41`; вызывается из
 * [com.bsl90.exp.julius.building.collapseBuilding]).
 *
 * Заглушка: реализация `game/tutorial.c` ещё не перенесена; всегда
 * возвращается 0 — «туториал не вмешивается» (бессостоятельная заглушка, D5):
 * вызывающий код публикует обычное сообщение `MESSAGE_COLLAPSED_BUILDING`.
 * Расхождение с нетронутым состоянием C: в нетронутом C при первом вызове
 * возвращалась 1 (`handleCollapse = 1` — первое сообщение об обрушении
 * заменялось tutorial-сообщением).
 *
 * @return 1, если туториал показал сообщение (пока 0)
 */
fun tutorialHandleCollapse(): Int = 0

/**
 * Реакция обучения на эпидемию (`tutorial_on_disease`) — **заглушка**.
 *
 * Точный перенос: `game/tutorial.c:197–200` выставляет флаг болезни обучения
 * 3: `data.tutorial3.disease = 1;` (`void tutorial_on_disease(void)` из
 * `game/tutorial.h:45`; вызывается из `cause_disease` в `city/health.c:52`
 * после сообщения эпидемии).
 *
 * Заглушка: реализация `game/tutorial.c` ещё не перенесена; no-op.
 * Последствие: флаг болезни обучения 3 не выставляется — обучение не реагирует
 * на эпидемию до переноса `game/tutorial.c`.
 */
fun tutorialOnDisease() {
    // Заглушка: game/tutorial.c выставляет data.tutorial3.disease = 1.
}

/**
 * Реакция обучения на заполненное зернохранилище
 * (`tutorial_on_filled_granary`) — **заглушка**.
 *
 * Точный перенос: `game/tutorial.c:202–208` — при
 * `!data.tutorial2.granary_built` выставляет флаг `granary_built`, обновляет
 * меню зданий (`building_menu_update()`) и публикует сообщение
 * `MESSAGE_TUTORIAL_WATER` (`void tutorial_on_filled_granary(void)` из
 * `game/tutorial.h`; вызывается из static-хелпера `calculate_available_food`
 * модуля `city/resource.c` при `amount_stored > 400`).
 *
 * Заглушка: реализация `game/tutorial.c` ещё не перенесена; no-op.
 * Последствие: уведомление tutorial о заполненном зернохранилище (> 400 еды)
 * не показывается — до переноса `game/tutorial.c`.
 */
fun tutorialOnFilledGranary() {
    // Заглушка: game/tutorial.c выставляет granary_built, обновляет меню
    // зданий и публикует MESSAGE_TUTORIAL_WATER.
}

/**
 * Реакция обучения на добавление ресурса на склад
 * (`tutorial_on_add_to_warehouse`) — **заглушка**.
 *
 * Точный перенос: `game/tutorial.c:211–219` — туториал гончарного дела: при
 * `!data.tutorial2.pottery_made && city_resource_count(RESOURCE_POTTERY) >= 1`
 * выставляет флаг `pottery_made`, пишет `pottery_made_year =
 * game_time_year()`, обновляет меню зданий и публикует сообщение
 * `MESSAGE_TUTORIAL_TRADE` (`void tutorial_on_add_to_warehouse(void)` из
 * `game/tutorial.h:49`; вызывается из
 * [com.bsl90.exp.julius.building.buildingWarehouseAddResource]).
 *
 * Заглушка: реализация `game/tutorial.c` ещё не перенесена; no-op.
 * Последствие: tutorial-сообщение о торговле (гончарное дело) не показывается
 * до переноса `game/tutorial.c`.
 */
fun tutorialOnAddToWarehouse() {
    // Заглушка: game/tutorial.c выставляет pottery_made и публикует
    // MESSAGE_TUTORIAL_TRADE.
}