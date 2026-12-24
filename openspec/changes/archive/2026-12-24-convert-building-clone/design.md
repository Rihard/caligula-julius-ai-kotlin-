# Design

## Context

Модуль `original/src/building/clone.c` (75 строк) + `clone.h` (1 публичная функция: `building_clone_type_from_grid_offset`) — пятый модуль конвертации C → Kotlin после `animation`, `barracks`, `building_state` (архивные changes) и `building` (change `convert-building-building`, complete). Методология переноса задана скиллом `convert-c-to-kotlin` (`.agents/skills/convert-c-to-kotlin/`): type-mapping, module-conventions, stubs-and-markers. Сборка — Maven (`pom.xml`), Kotlin JVM.

Состояние зависимостей на момент планирования (проверено по коду, не по документации):

- **Уже есть в Kotlin:** `buildingIsHouse` (`Building.kt:903`), `buildingMain` (`Building.kt:643`), `buildingGet` (`Building.kt:631`); `BuildingType.FORT/RESERVOIR/NATIVE_CROPS/FORT_LEGIONARIES/FORT_JAVELIN/FORT_MOUNTED` (`building/Type.kt`); `FigureType.FORT_LEGIONARY(13)/FORT_JAVELIN(11)/FORT_MOUNTED(12)` (`figure/Type.kt`).
- **Нет:** `mapTerrainGet` и константы `TERRAIN_*` (`map/Terrain.kt` содержит только заглушку `mapTerrainIsAdjacentToWater`); `mapBuildingAt` (модуля `map/building.c` в Kotlin нет вообще); `mapSpriteBridgeAt` (`map/MapSprite.kt` есть, но только animation-функции); `mapPropertyIsPlazaOrEarthquake` (модуля `map/property.c` в Kotlin нет); поле union `subtype.fort_figure_type` в `Building.kt` (представлен только алиас `subtypeHouseLevel`); 13 констант `BuildingType` (`NONE`, `ROAD`, `WALL`, `DRAGGABLE_RESERVOIR`, `AQUEDUCT`, `HOUSE_VACANT_LOT`, `PLAZA`, `GARDENS`, `LOW_BRIDGE`, `SHIP_BRIDGE`, `NATIVE_HUT`, `NATIVE_MEETING`, `BURNING_RUIN`).
- **Маркер:** `original/src/building/clone.done` отсутствует — конвертация не прерывается (требование 3 задачи).
- **`Clone.kt`** отсутствует — ни случая «заглушка → переписать», ни «реализация → проверить» (требования 2–3 задачи сводятся к случаю «создать с нуля»).

## Goals / Non-Goals

**Goals:**
- Семантически точный перенос 1 публичной функции и 1 статического хелпера с сохранением порядка ветвей, magic number и возвращаемых значений.
- Заглушки map-зависимостей и недостающие константы/поле — ровно тем объёмом, который требует clone.c.
- Компилируемый проект + маркер `clone.done`.

**Non-Goals:**
- Тесты (достаточно успешной компиляции — явное требование задачи).
- Реализация `map/terrain.c`, `map/building.c`, `map/sprite.c`, `map/property.c` (только методы-заглушки).
- Перенос вызывающего кода размещения здания из меню строительства.
- Изменения C-кода в `original/` (кроме пустого файла-маркера).
- Полное портирование enum `building_type` (только 13 недостающих констант, читаемых clone.c).

## Decisions

1. **Один Kotlin-файл `Clone.kt`.** Конфликта имён нет (файла не существует), `.c` и `.h` → один `Clone.kt` в пакете `com.bsl90.exp.julius.building` (требование 5 задачи): `buildingCloneTypeFromGridOffset` — public top-level fun; `getCloneTypeFromBuilding` — private top-level fun (аналог `static` в C). Порядок объявлений — как в C-файле: сначала private-хелпер, затем публичная функция.
   - Альтернатива: object-неймспейс. Отклонена: конвенция проекта — top-level функции (см. `Animation.kt`, `Barracks.kt`, `BuildingState.kt`).
2. **`BuildingType`: +13 констант в существующий enum `building/Type.kt`.** `NONE(0)`, `ROAD(5)`, `WALL(6)`, `DRAGGABLE_RESERVOIR(7)`, `AQUEDUCT(8)`, `HOUSE_VACANT_LOT(10)`, `PLAZA(38)`, `GARDENS(39)`, `LOW_BRIDGE(82)`, `SHIP_BRIDGE(83)`, `NATIVE_HUT(88)`, `NATIVE_MEETING(89)`, `BURNING_RUIN(99)` — значения сверены с `original/src/building/type.h`; пересечений с существующими 39 константами нет. `HOUSE_VACANT_LOT` нужен как **возвращаемое значение** (ветка домов), в отличие от change `building-state`, где house-диапазон использовался только для числового сравнения.
   - Альтернатива: добавить все ~115 констант enum-а сразу. Отклонена: правило скилла — «выпиши только те объявления, которые нужны твоему модулю»; прецедент building-state добавил 3 константы, а не весь enum.
3. **`subtype.fort_figure_type` → отдельное поле `subtypeFortFigureType` в `Building.kt`.** Конвенция union-алиасов уже принята проектом: `subtypeHouseLevel` (house_level/workshop_type) и `sentimentHouseHappiness` represent-ятся отдельными полями с комментарием в KDoc. Новому полю — default `0`, KDoc со ссылкой на C-union и пометкой, что это тот же union, что и `subtypeHouseLevel`.
   - Альтернатива A: переиспользовать `subtypeHouseLevel` (одно хранилище на union, как в C). Отклонена: имя вводит в заблуждение при чтении clone.c; существующий KDoc привязывает поле к house_level/workshop_type.
   - Альтернатива B: вложенный data-класс `Subtype`. Отклонена: тот же аргумент, что и в building-state — усложнение заглушки допустимо при переносе `building.c`.
4. **Константы рельефа — `const val` в `map/Terrain.kt`, только 6 нужных:** `TERRAIN_WATER(4)`, `TERRAIN_BUILDING(8)`, `TERRAIN_GARDEN(0x20)`, `TERRAIN_ROAD(0x40)`, `TERRAIN_AQUEDUCT(0x100)`, `TERRAIN_WALL(0x4000)` из `map/terrain.h`. В C это анонимный enum битовых флагов с комбинациями; в Kotlin — `const val` UPPER_SNAKE (конвенция: константы — UPPER_SNAKE_CASE).
   - Альтернатива: `enum class` со всеми константами terrain.h. Отклонена: остальные константы и комбинации (`TERRAIN_WALL_OR_GATEHOUSE` и т.п.) принесёт перенос `map/terrain.c` — не реализовывать зависимость заодно.
5. **Заглушки map-зависимостей — по одному файлу на C-модуль (правило stubs-and-markers):**
   - `mapTerrainGet(gridOffset): Int` → **в существующий `map/Terrain.kt`** (файл-владелец модуля `map/terrain.c`); return 0 — «нет выставленных битов рельефа у неочищенной сетки».
   - `mapBuildingAt(gridOffset): Int` → **новый `map/MapBuilding.kt`** (файл-заглушка модуля `map/building.c`); return 0 — «в клетке нет здания».
   - `mapSpriteBridgeAt(gridOffset): Int` → **в существующий `map/MapSprite.kt`** (файл-владелец `map/sprite.c`); return 0 — «моста нет».
   - `mapPropertyIsPlazaOrEarthquake(gridOffset): Int` → **новый `map/MapProperty.kt`** (файл-заглушка модуля `map/property.c`); return 0 — «флаг не выставлен».
   - Каждая заглушка — с KDoc: слово **заглушка**, имя C-файла реальной реализации, что делает C, последствия (см. риск 1).
   - Альтернатива: положить все четыре в `Clone.kt` рядом с потребителем. Отклонена: конвенция — заглушка живёт в файле своего C-модуля, чтобы при переносе модуля заглушка заменялась на месте, а не искалась по потребителям.
6. **Сохранение странностей оригинала** (пометить в KDoc `Clone.kt`):
   - Проверка дома (`building_is_house`) идёт **до** switch — дом любого уровня → `HOUSE_VACANT_LOT`;
   - Внутренний switch по `fort_figure_type` **без default**: в C управление падает на `return BUILDING_NONE` после внутреннего switch (например `FIGURE_FORT_STANDARD` → `NONE`) — в Kotlin `else -> BUILDING_NONE`;
   - Порог моста — magic number `> 6` (`map_sprite_bridge_at`), сохраняется литералом;
   - Порядок цепочки `if/else if` по битам рельефа (building → aqueduct → wall → garden → road) сохраняется; внутри road-ветки: вода → мост, иначе площадь/земля → plaza, иначе road;
   - `if (building_id)` — проверка на ненулевой идентификатор (0 = нет здания), а не на состояние.
7. **Верификация — `mvn compile`.** Единственный критерий приёмки (требование 6 задачи). Тесты отложены до отдельного прохода.

## Risks / Trade-offs

- [Все map-заглушки возвращают 0 → `buildingCloneTypeFromGridOffset` всегда вернёт `BUILDING_NONE`] → принятый trade-off этапа: проверяется только компиляция; реальное поведение появится после переноса `map/terrain.c` и остальных map-модулей. Фиксируется в KDoc каждой заглушки (последствия для вызывающего кода).
- [Два поля (`subtypeHouseLevel`, `subtypeFortFigureType`) represent-ят один C-union — при переносе порождающего кода фортов можно записать не в то поле] → KDoc обоих полей ссылается друг на друга («тот же union, что …»); при переносе `building.c`/fort-модулей конвенцию union-алиасов пересмотреть централизованно.
- [Enum `BuildingType` остаётся частичным (53 из 121)] → clone.c использует только собственные константы; `fromValue` для непокрытых значений вернёт null — это уже поведение существующего enum, не регрессия.
- [Новые файлы `MapBuilding.kt`/`MapProperty.kt` — только заглушки] → допустимо правилом скилла («новые файлы — только заглушки зависимостей и маркер `.done`»); при переносе соответствующих C-модулей файлы дополняются реальными функциями на месте.
- [Маркер `clone.done` поставлен раньше времени] → ставится только после успешного `mvn compile` (последний шаг).

## Workflow follow-up

- После ревью: `openspec validate convert-building-clone --strict`, затем архивация change (`openspec-archive-change`) — спека `building-clone` уйдёт в `openspec/specs/`.