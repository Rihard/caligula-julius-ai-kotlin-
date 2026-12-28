# building-house-evolution Specification

## Purpose

Эволюция домов (`building/house_evolution.c`): суточная обработка всех жилых зданий — слияние одинаковых домов, проверка желательности и требуемых товаров/услуг по модели уровня дома, переходы между 20 уровнями (палатка → роскошный дворец) с задержкой деградации, расширение medium-уровней (insula/villa/palace), потребление керамики/мебели/масла/вина по дням 0 и 7; определение текста эволюции для UI и поиск здания с худшим вкладом в желательность.

## Requirements

### Requirement: Константы и состояние модуля

Модуль SHALL определить enum `evolve_status` (`EVOLVE = 1`, `NONE = 0`, `DEVOLVE = -1` — из `house_evolution.c:16–20`) и static-массив колбэков `evolve_callback` из 20 функций эволюции уровней (`house_evolution.c:498–504`), индексируемый как `type − BUILDING_HOUSE_VACANT_LOT`.

#### Scenario: Значения enum совпадают с C

- **WHEN** модуль скомпилирован
- **THEN** `EVOLVE = 1`, `NONE = 0`, `DEVOLVE = -1`

#### Scenario: Массив колбэков покрывает все уровни

- **WHEN** массив `evolve_callback` проиндексирован по `type − BUILDING_HOUSE_VACANT_LOT` для любого жилого типа `BUILDING_HOUSE_VACANT_LOT..BUILDING_HOUSE_LUXURY_PALACE`
- **THEN** возвращена функция эволюции соответствующего уровня (20 элементов, порядок — как в C: small/large tent, small/large shack, small/large hovel, small/large casa, small/medium/large/grand insula, small/medium/large/grand villa, small/medium/large palace, luxury palace)

### Requirement: Проверка желательности эволюции

Приватный хелпер `check_evolve_desirability(house)` (`house_evolution.c:22`) SHALL сравнить `house.desirability` с порогами модели уровня (`devolve_desirability` / `evolve_desirability`, но `1000` при `level >= HOUSE_LUXURY_PALACE`), записать статус в `data.house.evolve_text_id` (as-is: `DEVOLVE = -1` в `unsigned char` — C-комментарий `// BUG?`) и вернуть `EVOLVE`/`NONE`/`DEVOLVE`.

#### Scenario: Желательность ниже порога деградации

- **WHEN** `house.desirability <= model.devolve_desirability`
- **THEN** возвращено `DEVOLVE`, `evolve_text_id = -1`

#### Scenario: Желательность выше порога эволюции

- **WHEN** `house.desirability >= evolve_des` (и выше порога деградации)
- **THEN** возвращено `EVOLVE`, `evolve_text_id = 1`

#### Scenario: Промежуточная желательность

- **WHEN** `devolve_desirability < desirability < evolve_des`
- **THEN** возвращено `NONE`, `evolve_text_id = 0`

#### Scenario: Роскошный дворец

- **WHEN** `level >= HOUSE_LUXURY_PALACE`
- **THEN** порог эволюции — `1000` (фактически недостижим; дворец деградирует только по товарам/услугам)

### Requirement: Проверка требуемых товаров и услуг

Приватный хелпер `has_required_goods_and_services(house, for_upgrade, demands)` (`house_evolution.c:43`) SHALL взять модель уровня `house_level` (+1 при `for_upgrade`) и последовательно проверить воду, развлечения, образование, религию, парикмахерскую, баню, здоровье, типы еды, керамику, масло, мебель и вино; при любом несоответствии — инкремент соответствующего счётчика `demands` и возврат 0; иначе 1.

#### Scenario: Нет воды

- **WHEN** `model.water >= 2` и у дома нет доступа к воде
- **THEN** `demands.missing.fountain` увеличен, возвращено 0

#### Scenario: Водопроводный колодец

- **WHEN** `model.water == 1`, нет водопровода и нет колодца
- **THEN** `demands.missing.well` увеличен, возвращено 0

#### Scenario: Недостаточно развлечений или образования

- **WHEN** развлечения/образование дома ниже требуемых моделью
- **THEN** увеличен `missing.entertainment`/`missing.more_entertainment` или `missing.education`/`missing.more_education` (по наличию ненулевого текущего значения), возвращено 0

#### Scenario: Недостаточно религии

- **WHEN** `data.house.num_gods < model.religion`
- **THEN** увеличен `missing.religion`/`second_religion`/`third_religion` (по значению `model.religion`), возвращено 0

#### Scenario: Недостаточно типов еды

- **WHEN** число продуктов в инвентаре `INVENTORY_MIN_FOOD..INVENTORY_MAX_FOOD − 1` меньше `model.food_types`
- **THEN** `demands.missing.food` увеличен, возвращено 0

#### Scenario: Недостаточно товаров

- **WHEN** керамика/масло/мебель ниже требуемых моделью, или `model.wine > 0` и вина нет, или `model.wine > 1` и `city_resource_multiple_wine_available()` ложно
- **THEN** возвращено 0 (для второго сорта вина — дополнительно `missing.second_wine`)

#### Scenario: Все требования выполнены

- **WHEN** все проверки пройдены
- **THEN** возвращено 1, счётчики `requiring.*` заполнены (школа, библиотека, парикмахерская, баня, клиника, религия)

### Requirement: Проверка требований эволюции

Приватный хелпер `check_requirements(house, demands)` (`house_evolution.c:168`) SHALL вычислить статус через `check_evolve_desirability`; если товары/услуги текущего уровня не покрываются (`has_required_goods_and_services(house, 0, demands)` — 0) → `DEVOLVE`; иначе если статус `EVOLVE` → статус равен результату проверки товаров/услуг уровня+1.

#### Scenario: Товары текущего уровня не покрываются

- **WHEN** `has_required_goods_and_services(house, 0, demands)` возвращает 0
- **THEN** возвращено `DEVOLVE` (независимо от желательности)

#### Scenario: Эволюция с проверкой следующего уровня

- **WHEN** товары текущего уровня покрываются и статус — `EVOLVE`
- **THEN** возвращён результат проверки товаров/услуг уровня+1

### Requirement: Задержка деградации

Приватный хелпер `has_devolve_delay(house, status)` (`house_evolution.c:179`) SHALL при статусе `DEVOLVE` и `data.house.devolve_delay < 2` увеличить `devolve_delay` на 1 и вернуть 1 (деградация отложена); иначе сбросить `devolve_delay` в 0 и вернуть 0.

#### Scenario: Первые два тика деградации

- **WHEN** статус `DEVOLVE` и `devolve_delay < 2`
- **THEN** `devolve_delay` увеличен на 1, возвращено 1 (деградация отложена)

#### Scenario: Третьий тик деградации

- **WHEN** статус `DEVOLVE` и `devolve_delay == 2`
- **THEN** `devolve_delay` сброшен в 0, возвращено 0 (деградация разрешена)

#### Scenario: Не деградация

- **WHEN** статус не `DEVOLVE`
- **THEN** `devolve_delay` сброшен в 0, возвращено 0

### Requirement: Эволюция уровней палатка — дом

Функции эволюции `evolve_small_tent` … `evolve_large_casa` (`house_evolution.c:190–300`) SHALL слить дом (`building_house_merge`), проверить требования с задержкой деградации и перевести дом на соседний уровень цепочки вверх (`EVOLVE`) или вниз (`DEVOLVE`).

#### Scenario: Малая палатка с жителями эволюционирует

- **WHEN** `house_population > 0` и статус `EVOLVE`
- **THEN** дом слит, тип изменён на `BUILDING_HOUSE_LARGE_TENT` (без задержки деградации)

#### Scenario: Пустая палатка

- **WHEN** `house_population == 0` у малой палатки
- **THEN** слияние и проверка требований не выполняются, возвращено 0

#### Scenario: Деградация с задержкой

- **WHEN** статус `DEVOLVE` и `devolve_delay < 2`
- **THEN** деградация отложена (только инкремент задержки)

#### Scenario: Деградация без задержки

- **WHEN** статус `DEVOLVE` и `devolve_delay >= 2`
- **THEN** дом переведён на уровень ниже по цепочке (large tent → small tent, small shack → large tent, …, large casa → small casa)

### Requirement: Эволюция уровней insula

Функции эволюции `evolve_small_insula` … `evolve_grand_insula` (`house_evolution.c:302–361`) SHALL работать по образцу цепочки палатка — дом, с расширением medium-уровня и разбиением large-уровня при деградации.

#### Scenario: Medium-insula расширяется

- **WHEN** статус `EVOLVE` и `building_house_can_expand(house, 4)` истинно
- **THEN** undo отключено, `house_is_merged = 0` (асимметрия C — только здесь), расширение до large insula, сады обновлены, возвращено 1

#### Scenario: Medium-insula без места

- **WHEN** статус `EVOLVE` и `building_house_can_expand(house, 4)` ложно
- **THEN** расширение не выполнено, возвращено 0

#### Scenario: Деградация large-insula

- **WHEN** статус `DEVOLVE` у `evolve_large_insula` (без слияния)
- **THEN** `building_house_devolve_from_large_insula` (разбиение дома на части)

#### Scenario: Переходы цепочки

- **WHEN** статусы `EVOLVE`/`DEVOLVE` у `evolve_small_insula` и `evolve_grand_insula`
- **THEN** small: medium insula / large casa; grand: small villa / large insula

### Requirement: Эволюция уровней villa

Функции эволюции `evolve_small_villa` … `evolve_grand_villa` (`house_evolution.c:363–419`) SHALL работать по образцу insula с расширением medium-уровня (`can_expand(9)`) и разбиением large-уровня при деградации.

#### Scenario: Medium-villa расширяется

- **WHEN** статус `EVOLVE` и `building_house_can_expand(house, 9)` истинно
- **THEN** undo отключено, расширение до large villa, сады обновлены, возвращено 1

#### Scenario: Деградация large-villa

- **WHEN** статус `DEVOLVE` у `evolve_large_villa`
- **THEN** `building_house_devolve_from_large_villa` (разбиение дома на части)

#### Scenario: Переходы цепочки

- **WHEN** статусы `EVOLVE`/`DEVOLVE` у `evolve_small_villa` и `evolve_grand_villa`
- **THEN** small: medium villa / grand insula; grand: small palace / large villa

### Requirement: Эволюция уровней palace

Функции эволюции `evolve_small_palace` … `evolve_luxury_palace` (`house_evolution.c:421–476`) SHALL работать по образцу villa с расширением medium-уровня (`can_expand(16)`); роскошный дворец деградирует только по желательности и товарам текущего уровня.

#### Scenario: Medium-palace расширяется

- **WHEN** статус `EVOLVE` и `building_house_can_expand(house, 16)` истинно
- **THEN** undo отключено, расширение до large palace, сады обновлены, возвращено 1

#### Scenario: Роскошный дворец деградирует

- **WHEN** у роскошного дворца товары/услуги не покрываются и `devolve_delay >= 2`
- **THEN** дом переведён в `BUILDING_HOUSE_LARGE_PALACE` (без слияния и без проверки уровня+1)

#### Scenario: Переходы цепочки

- **WHEN** статусы `EVOLVE`/`DEVOLVE` у `evolve_small_palace` и `evolve_large_palace`
- **THEN** small: medium palace / grand villa; large: luxury palace / `building_house_devolve_from_large_palace`

### Requirement: Потребление ресурсов дома

Приватные хелперы `consume_resource(b, inventory, amount)` и `consume_resources(b)` (`house_evolution.c:478–496`) SHALL при `amount > 0` снять из инвентаря дома `min(amount, inventory[inventory])` (при остатке меньше — обнулить); `consume_resources` снимает по модели текущего уровня: керамику, мебель, масло, вино — в этом порядке.

#### Scenario: Потребление с остатком

- **WHEN** `amount > inventory[inventory]`
- **THEN** инвентарь обнулён (отрицательных значений нет)

#### Scenario: Нулевое потребление

- **WHEN** `amount <= 0`
- **THEN** инвентарь не тронут

### Requirement: Суточная обработка домов

`building_house_process_evolve_and_consume_goods()` (`house_evolution.c:506`) SHALL сбросить городские требования, пройти по зданиям `i = 1..MAX_BUILDINGS − 1` и для каждого жилого в состоянии `IN_USE` — проверить повреждённость, выполнить колбэк эволюции своего уровня и (по дням 0 и 7) потребить ресурсы; при расширении хоть одного дома — обновить сушу маршрутизации.

#### Scenario: Обход всех жилых зданий

- **WHEN** функция вызвана
- **THEN** требования сброшены (`city_houses_reset_demands`), каждый дом `IN_USE` и жилой обработан колбэком своего уровня (`evolve_callback[type − BUILDING_HOUSE_VACANT_LOT]`) с побитовым накоплением результата в `has_expanded`

#### Scenario: Потребление по дням 0 и 7

- **WHEN** `game_time_day()` равен 0 или 7
- **THEN** ресурсы дома потреблены; в остальные дни — нет

#### Scenario: Дом расширился

- **WHEN** хотя бы один колбэк вернул 1 (расширение medium-уровня)
- **THEN** `map_routing_update_land()` вызван

#### Scenario: Нежилое здание

- **WHEN** здание не в состоянии `IN_USE` или `building_is_house(type)` ложно
- **THEN** здание пропущено

### Requirement: Текст эволюции дома

`building_house_determine_evolve_text(house, worst_desirability_building)` (`house_evolution.c:526`) SHALL определить текст для UI в `data.house.evolve_text_id`: сначала секция деградации (причина — почему дом скоро деградирует), затем секция эволюции (модель уровня+1 — чего не хватает дому для эволюции).

#### Scenario: Причина деградации — желательность

- **WHEN** `house.desirability <= model.devolve_desirability`
- **THEN** `evolve_text_id = 0`

#### Scenario: Id текстов секции деградации

- **WHEN** желательность достаточна, но не хватает товара/услуги текущего уровня
- **THEN** `evolve_text_id` определён по порядку проверок: вода → 1/2; развлечения → 3–8 (пороги 10/25/50/80); типы еды → 9/10/11; образование → 14/15/16/17; баня → 18; керамика → 19; религия → 20/21/22; парикмахерская → 23; здоровье → 24/25/26; масло → 27; мебель → 28; вино → 29; второй сорт вина → 65; максимальный уровень → 60

#### Scenario: Причина эволюции — нехватка развлечений следующего уровня

- **WHEN** все проверки деградации пройдены, желательность достаточна, но развлечений уровня+1 не хватает
- **THEN** `evolve_text_id` — 33–38 по порогу требуемых развлечений

#### Scenario: Id текстов секции эволюции

- **WHEN** желательность достаточна, но не хватает товара/услуги уровня+1
- **THEN** `evolve_text_id` определён по порядку проверок: желательность → 62 (при `worst_desirability_building`) или 30; вода → 31/32; развлечения → 33–38; типы еды → 39/40/41 (`foodtypes_available` — переиспользованное значение из секции деградации, as-is); образование → 44/45/46/47; баня → 48; керамика → 49; религия → 50/51/52; парикмахерская → 53; здоровье → 54/55/56; масло → 57; мебель → 58; вино → 59; второй сорт вина → 66

#### Scenario: Дом хочет эволюционировать, но нет места

- **WHEN** все проверки пройдены и `no_space_to_expand == 1`
- **THEN** `evolve_text_id = 64`

#### Scenario: Дом эволюционирует

- **WHEN** все проверки пройдены и `no_space_to_expand != 1`
- **THEN** `evolve_text_id = 61`

### Requirement: Здание с худшим вкладом в желательность

`building_house_determine_worst_desirability_building(house)` (`house_evolution.c:813`) SHALL пройти по области вокруг дома (`map_grid_get_area(house.x, house.y, 1, 6, ...)`) и вернуть id здания с минимальной (наиболее негативной) желательностью среди прошедших фильтрацию кандидатов, либо 0.

#### Scenario: Негативная желательность в радиусе

- **WHEN** здание с `desirability_value < 0` в радиусе 6 клеток и `dist <= desirability_range`
- **THEN** его желательность увеличена на `desirability_step_size × (dist − 1)` (цикл `while (--dist > 1)`, пред-декремент as-is); при значении ниже текущего минимума — запомнено

#### Scenario: Фильтрация кандидатов

- **WHEN** кандидат имеет `building_id <= 0`, не-`IN_USE`, тождественный дому, `house_size == 0` или `type < house.type`
- **THEN** кандидат пропущен

#### Scenario: Кандидатов нет

- **WHEN** ни одно здание в области не прошло проверку
- **THEN** возвращено 0