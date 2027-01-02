package com.bsl90.exp.julius.core

/**
 * Image group editor — модуль `core/image_group_editor.h` (header-only:
 * `image_group_editor.c` у модуля нет).
 *
 * Идентификаторы групп изображений редактора: anonymous enum **без typedef**
 * (`image_group_editor.h:4–15`) с 10 константами. Значения — индексы групп
 * изображений в общем пространстве `core/image_group.h`; C-потребители
 * передают их в `image_group(...)` как Int-аргументы. C-перечисление — набор
 * именованных int-констант, а не тип (ни одна функция не возвращает его),
 * значения разреженные (22–243) → каждая константа перенесена как top-level
 * `const val`, а не как член `enum class`.
 *
 * C-потребители (10 файлов, справочно — весь код редактора):
 * `window/editor/attributes.c`, `window/editor/empire.c`,
 * `window/editor/requests.c`, `window/editor/demand_changes.c`,
 * `window/editor/price_changes.c`, `editor/tool.c`, `map/natives.c`,
 * `game/file_editor.c`, `widget/sidebar/editor.c`,
 * `widget/map_editor_tool.c`. Kotlin-вызывающих пока нет.
 *
 * Зависимости: нет — includes у `image_group_editor.h` отсутствуют, enum
 * самодостаточен (члены — числовые константы).
 */

/**
 * Группа изображений «сценарий» редактора (`GROUP_EDITOR_SCENARIO_IMAGE` =
 * 22, `image_group_editor.h:5`): окно атрибутов сценария рисует её в
 * `window/editor/attributes.c:107`. Значение совпадает с
 * `GROUP_BUILDING_MARKET` = 22 (`image_group.h:25`) — в контексте редактора
 * это другие изображения того же слота.
 */
const val GROUP_EDITOR_SCENARIO_IMAGE = 22

/**
 * Группа изображений «посевы» (`GROUP_EDITOR_BUILDING_CROPS` = 23,
 * `image_group_editor.h:6`): здание посевов в инструменте редактора
 * (`editor/tool.c:353`), на карте (`map/natives.c:180`,
 * `widget/map_editor_tool.c:72`) и в file_editor (`game/file_editor.c:156`).
 * Значение совпадает с `GROUP_BUILDING_WELL` = 23 (`image_group.h:26`) — в
 * контексте редактора это другие изображения того же слота.
 */
const val GROUP_EDITOR_BUILDING_CROPS = 23

/**
 * Группа изображений «карта империи» (`GROUP_EDITOR_EMPIRE_MAP` = 47,
 * `image_group_editor.h:7`): окно империи редактора рисует её в
 * `window/editor/empire.c:177`. Дубль `GROUP_EMPIRE_MAP` = 47
 * (`image_group.h:51`) — то же значение под именем без префикса
 * `GROUP_EDITOR_`.
 */
const val GROUP_EDITOR_EMPIRE_MAP = 47

/**
 * Группа изображений «боковая панель» (`GROUP_EDITOR_SIDE_PANEL` = 80,
 * `image_group_editor.h:8`): сайдбар редактора (`widget/sidebar/editor.c:136`,
 * `:142`). В `image_group.h` значения 80 нет — пропуск между
 * `GROUP_BUILDING_WHARF` = 79 (`image_group.h:83`) и
 * `GROUP_BUILDING_ENGINEERS_POST` = 81 (`image_group.h:84`).
 */
const val GROUP_EDITOR_SIDE_PANEL = 80

/**
 * Группа изображений «иконки ресурсов» (`GROUP_EDITOR_RESOURCE_ICONS` = 129,
 * `image_group_editor.h:9`): иконки ресурсов в окнах редактора —
 * `window/editor/attributes.c:134`, `window/editor/requests.c:78`,
 * `window/editor/demand_changes.c:76`, `window/editor/price_changes.c:77`.
 * Дубль `GROUP_RESOURCE_ICONS` = 129 (`image_group.h:130`) — то же значение
 * под именем без префикса `GROUP_EDITOR_`.
 */
const val GROUP_EDITOR_RESOURCE_ICONS = 129

/**
 * Группа изображений «панели империи» (`GROUP_EDITOR_EMPIRE_PANELS` = 172,
 * `image_group_editor.h:10`): базовая группа панелей окна империи редактора
 * (`window/editor/empire.c:74`). Дубль `GROUP_EMPIRE_PANELS` = 172
 * (`image_group.h:171`) — то же значение под именем без префикса
 * `GROUP_EDITOR_`.
 */
const val GROUP_EDITOR_EMPIRE_PANELS = 172

/**
 * Группа изображений «ресурсы империи» (`GROUP_EDITOR_EMPIRE_RESOURCES` =
 * 173, `image_group_editor.h:11`): иконки ресурсов в окне империи редактора
 * (`window/editor/empire.c:187`). Дубль `GROUP_EMPIRE_RESOURCES` = 173
 * (`image_group.h:172`) — то же значение под именем без префикса
 * `GROUP_EDITOR_`.
 */
const val GROUP_EDITOR_EMPIRE_RESOURCES = 173

/**
 * Группа изображений «местные здания» (`GROUP_EDITOR_BUILDING_NATIVE` = 183,
 * `image_group_editor.h:12`): местные здания в инструменте редактора
 * (`editor/tool.c:343`, `:348`), на карте (`map/natives.c:156`) и в
 * file_editor (`game/file_editor.c:154`). Дубль `GROUP_BUILDING_NATIVE` =
 * 183 (`image_group.h:177`) — то же значение под именем без префикса
 * `GROUP_EDITOR_`.
 */
const val GROUP_EDITOR_BUILDING_NATIVE = 183

/**
 * Группа изображений «чужой город империи»
 * (`GROUP_EDITOR_EMPIRE_FOREIGN_CITY` = 223, `image_group_editor.h:13`):
 * изображение чужого города в окне империи редактора
 * (`window/editor/empire.c:144`). Дубль `GROUP_EMPIRE_FOREIGN_CITY` = 223
 * (`image_group.h:213`) — то же значение под именем без префикса
 * `GROUP_EDITOR_`.
 */
const val GROUP_EDITOR_EMPIRE_FOREIGN_CITY = 223

/**
 * Группа изображений «количество товара» (`GROUP_EDITOR_TRADE_AMOUNT` = 243,
 * `image_group_editor.h:14`): иконки количества товара в окне империи
 * редактора (`window/editor/empire.c:193`, `:196`, `:199`). Дубль
 * `GROUP_TRADE_AMOUNT` = 243 (`image_group.h:232`) — то же значение под
 * именем без префикса `GROUP_EDITOR_`.
 */
const val GROUP_EDITOR_TRADE_AMOUNT = 243