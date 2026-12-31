package com.bsl90.exp.julius.empire

/**
 * Города империи — порт `empire/city.c` (+ `empire/city.h`).
 *
 * Один C-модуль — один Kotlin-файл: здесь живут функции городов империи,
 * используемые портируемым кодом. Первый файл пакета `empire`.
 */

/**
 * Может ли империя импортировать ресурс (`empire_can_import_resource`) — **заглушка**.
 *
 * Точный перенос: `empire/city.c` проверяет, может ли империя импортировать
 * ресурс [resource] — есть ли торговый путь (`int
 * empire_can_import_resource(int resource)` из `empire/city.h:28`; вызывается
 * из ресурсных проверок мастерских
 * [com.bsl90.exp.julius.building.buildingConstructionWarningCheckAll]).
 *
 * Заглушка: реализация `empire/city.c` ещё не перенесена; возвращается 0 —
 * «импортировать нельзя». Последствие: в ресурсных проверках мастерских
 * срабатывает ветка `WARNING_OPEN_TRADE_TO_IMPORT`.
 *
 * @param resource Тип ресурса (значение enum
 *   [com.bsl90.exp.julius.city.ResourceType])
 * @return 1, если импорт возможен (пока 0)
 */
fun empireCanImportResource(resource: Int): Int = 0

/**
 * Может ли империя экспортировать ресурс (`empire_can_export_resource`) —
 * **заглушка**.
 *
 * Точный перенос: `empire/city.c:64–75` обходит массив `cities[]`: открытый
 * торговый город (`type == EMPIRE_CITY_TRADE`, `is_open`), покупающий ресурс
 * (`buys_resource[resource] == 1`) → 1, иначе 0 (`int
 * empire_can_export_resource(int resource)` из `empire/city.h:32`; вызывается
 * из [com.bsl90.exp.julius.city.cityResourceCycleTradeStatus] и
 * [com.bsl90.exp.julius.city.cityResourceDetermineAvailable] модуля
 * `city/resource.c`).
 *
 * Заглушка: реализация `empire/city.c` ещё не перенесена; возвращается 0 —
 * «экспортировать нельзя» (аналогично соседней заглушке
 * [empireCanImportResource]). Последствие: в
 * [com.bsl90.exp.julius.city.cityResourceCycleTradeStatus] статус
 * `TRADE_STATUS_EXPORT` деградирует до `TRADE_STATUS_NONE` при цикле; в
 * [com.bsl90.exp.julius.city.cityResourceDetermineAvailable]
 * экспортируемые-only ресурсы не попадают в список доступных — до переноса
 * `empire/city.c`.
 *
 * @param resource Тип ресурса (значение enum
 *   [com.bsl90.exp.julius.city.ResourceType])
 * @return 1, если экспорт возможен (пока 0)
 */
fun empireCanExportResource(resource: Int): Int = 0

/**
 * Может ли империя производить ресурс (`empire_can_produce_resource`) — **заглушка**.
 *
 * Точный перенос: `empire/city.c` проверяет, может ли империя производить
 * ресурс [resource] — есть ли город с добычей (`int
 * empire_can_produce_resource(int resource)` из `empire/city.h:34`;
 * вызывается из ресурсных проверок мастерских
 * [com.bsl90.exp.julius.building.buildingConstructionWarningCheckAll]).
 *
 * Заглушка: реализация `empire/city.c` ещё не перенесена; возвращается 0 —
 * «производить нельзя». Последствие: в ресурсных проверках мастерских
 * срабатывает ветка импорта (`empireCanImportResource` → 0 →
 * `WARNING_OPEN_TRADE_TO_IMPORT`).
 *
 * @param resource Тип ресурса (значение enum
 *   [com.bsl90.exp.julius.city.ResourceType])
 * @return 1, если производство возможно (пока 0)
 */
fun empireCanProduceResource(resource: Int): Int = 0

/**
 * Может ли империя производить ресурс потенциально
 * (`empire_can_produce_resource_potentially`) — **заглушка**.
 *
 * Точный перенос: `empire/city.c` проверяет, может ли империя производить
 * ресурс [resource] с учётом потенциальных источников (постройки, торговые
 * пути) (`int empire_can_produce_resource_potentially(int resource)` из
 * `empire/city.h:36`; вызывается из
 * [com.bsl90.exp.julius.building.buildingMenuUpdate] в правиле
 * `disableFinished`).
 *
 * Заглушка: реализация `empire/city.c` ещё не перенесена; возвращается 0 —
 * «производить нельзя» (соседняя [empireCanProduceResource] — та же категория).
 * Последствие: все пять мастерских выключены в меню строительства до переноса
 * `empire/city.c`.
 *
 * @param resource Тип ресурса (значение enum
 *   [com.bsl90.exp.julius.city.ResourceType])
 * @return 1, если производство возможно (пока 0)
 */
fun empireCanProduceResourcePotentially(resource: Int): Int = 0

/**
 * Возвращает идентификатор последнего уязвимого римского города
 * (`empire_city_get_vulnerable_roman`) — **заглушка**.
 *
 * Точный перенос: `empire/city.c:181–193` перебирает массив `cities[]` и
 * возвращает индекс последнего города в использовании с типом
 * `EMPIRE_CITY_VULNERABLE_ROMAN`, иначе 0 (`int
 * empire_city_get_vulnerable_roman(void)` из `empire/city.h:48`; вызывается
 * из [com.bsl90.exp.julius.city.cityMilitaryDetermineDistantBattleCity]).
 *
 * Заглушка: реализация `empire/city.c` ещё не перенесена; массив городов в
 * Kotlin не перенесён, возвращается 0 — «город не выбран» (значение
 * нетронутого C-состояния). Последствие:
 * [com.bsl90.exp.julius.city.cityMilitaryDetermineDistantBattleCity]
 * устанавливает `cityData.distantBattle.city = 0` до переноса
 * `empire/city.c`.
 *
 * @return Идентификатор уязвимого римского города (пока всегда 0)
 */
fun empireCityGetVulnerableRoman(): Int = 0

/**
 * Помечает город уязвимым римским (`empire_city_set_vulnerable`) —
 * **заглушка**.
 *
 * Точный перенос: `empire/city.c:330–333` пишет
 * `cities[city_id].type = EMPIRE_CITY_VULNERABLE_ROMAN` (`void
 * empire_city_set_vulnerable(int city_id)` из `empire/city.h:52`;
 * вызывается из static-хелпера `set_city_vulnerable` модуля
 * `city/military.c` при возврате города в римские после дальней битвы).
 *
 * Заглушка: реализация `empire/city.c` ещё не перенесена; массив городов в
 * Kotlin не перенесён, no-op. Последствие: тип города не меняется — город не
 * становится уязвимым римским до переноса `empire/city.c`.
 *
 * @param cityId Идентификатор города
 */
fun empireCitySetVulnerable(cityId: Int) {
    // Заглушка: empire/city.c пишет type = EMPIRE_CITY_VULNERABLE_ROMAN.
}

/**
 * Помечает город чужим (в дальнем бою) (`empire_city_set_foreign`) —
 * **заглушка**.
 *
 * Точный перенос: `empire/city.c:335–338` пишет
 * `cities[city_id].type = EMPIRE_CITY_DISTANT_FOREIGN` (`void
 * empire_city_set_foreign(int city_id)` из `empire/city.h:54`; вызывается из
 * static-хелпера `set_city_foreign` модуля `city/military.c` при исходе
 * дальней битвы).
 *
 * Заглушка: реализация `empire/city.c` ещё не перенесена; массив городов в
 * Kotlin не перенесён, no-op. Последствие: тип города не меняется — город не
 * становится чужим до переноса `empire/city.c`.
 *
 * @param cityId Идентификатор города
 */
fun empireCitySetForeign(cityId: Int) {
    // Заглушка: empire/city.c пишет type = EMPIRE_CITY_DISTANT_FOREIGN.
}

/**
 * Считает источники вина в городах империи (`empire_city_count_wine_sources`)
 * — **заглушка**.
 *
 * Точный перенос: `empire/city.c:168–179` перебирает массив `cities[]` с
 * индекса 1 и считает города в использовании, открытые и продающие вино
 * (`sells_resource[RESOURCE_WINE]`) (`int
 * empire_city_count_wine_sources(void)` из `empire/city.h:46`; вызывается из
 * [com.bsl90.exp.julius.city.cityTradeUpdate] при
 * `trade_status[RESOURCE_WINE] == TRADE_STATUS_IMPORT`).
 *
 * Заглушка: реализация `empire/city.c` ещё не перенесена; массив городов в
 * Kotlin не перенесён, возвращается 0 — «источников нет». Последствие:
 * источники вина из империи не добавляются к [cityData.resource.wineTypesAvailable]
 * в [com.bsl90.exp.julius.city.cityTradeUpdate] до переноса `empire/city.c`.
 *
 * @return Число открытых городов империи, продающих вино (пока всегда 0)
 */
fun empireCityCountWineSources(): Int = 0

/**
 * Запускает торговца империи (`empire_city_generate_trader`) — **заглушка**.
 *
 * Точный перенос: `empire/city.c:296–321` перебирает города империи с индекса
 * 1: для морского города проверяет работающий док
 * (`city_buildings_has_working_dock`, иначе сообщение
 * `MESSAGE_NO_WORKING_DOCK` с задержкой 384) и речной вход
 * (`scenario_map_has_river_entry`), добавляет морской путь
 * ([com.bsl90.exp.julius.city.cityTradeAddSeaTradeRoute]) или сухопутный
 * ([com.bsl90.exp.julius.city.cityTradeAddLandTradeRoute]) и вызывает
 * `generate_trader` (`void empire_city_generate_trader(void)` из
 * `empire/city.h:58`; вызывается из
 * [com.bsl90.exp.julius.city.cityTradeUpdate]).
 *
 * Заглушка: реализация `empire/city.c` ещё не перенесена; массив городов в
 * Kotlin не перенесён, no-op. Последствие: торговец не запускается, торговые
 * пути не пополняются до переноса `empire/city.c`.
 */
fun empireCityGenerateTrader() {
    // Заглушка: empire/city.c выбирает город, проверяет док/речной вход,
    // добавляет торговый путь и вызывает generate_trader.
}