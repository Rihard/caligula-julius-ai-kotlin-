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