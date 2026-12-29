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