# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/houses.c` (+ `city/houses.h`) — требования городских
домов: typedef-структура `house_demands` с вложенными счётчиками `missing`
(15 полей нехватки товаров/услуг) и `requiring` (6 полей требуемых зданий)
плюс 4 счётчика культуры (`health`, `religion`, `education`,
`entertainment`) (`houses.h:4–34`), сброс требований — обнуление всех
`missing.*` кроме `second_wine` и всех `requiring.*` (`houses.c:5–29`),
геттер — возврат указателя на статическую структуру `city_data.houses`
(`houses.c:31–34`), расчёт счётчиков культуры из `missing.*` — цепочки
максимумов для здоровья и религии и сравнения для образования и развлечений
(`houses.c:36–86`). 86 строк: 3 публичные функции, static-хелперов нет.

Kotlin-файл `city/Houses.kt` **существует, но является частичным портом**
(KDoc: «Частичный порт: перенесены только объявления, используемые
`building/house_evolution.c`»): структура `HouseDemands` (с вложенными
`Missing`/`Requiring`) перенесена полностью, но `cityHousesResetDemands` и
`cityHousesDemands` — **заглушки** (no-op и возврат нового экземпляра),
`cityHousesCalculateCultureDemands` отсутствует. Маркера
`original/src/city/houses.done` нет. По правилу задачи 2 (KDoc — заглушка)
файл **переписывается** реальной реализацией.

## What Changes

- `src/main/kotlin/com/bsl90/exp/julius/city/Houses.kt` — **переписываемый
  файл** (сейчас частичный порт): полный перенос `city/houses.c` +
  `city/houses.h` по скиллу `convert-c-to-kotlin`:
  - `HouseDemands` (с вложенными `Missing`/`Requiring`) — сохраняется как
    есть (уже полный порт `houses.h`, сверяется построчно при переписывании);
  - 3 публичных top-level `fun` в C-порядке `houses.c`:
    `cityHousesResetDemands`, `cityHousesDemands`,
    `cityHousesCalculateCultureDemands` (первые две заменяют существующие
    заглушки под теми же именами — их вызывает `building/HouseEvolution.kt`;
    третья добавляется новой);
  - KDoc на русском у каждой функции (C-имя, `@param`/`@return`, нетривиальные
    детали — в частности, NB-комментарий C про `second_wine`, ссылочная
    семантика геттера и цепочки максимумов с C-quirk'ами).
- Маркер `original/src/city/houses.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

Заглушки зависимостей **не нужны**: единственная зависимость модуля —
`city_data.houses` (глобал `cityData`, подструктура `houses: HouseDemands`) —
уже перенесена (`city/DataPrivate.kt:1700–1701`, change 034); `houses.c`
инcludит только `houses.h` и `city/data_private.h`.

## Capabilities

### New Capabilities
- `porting-043-city-houses`: модуль требований городских домов — структура
  `house_demands`, сброс требований, геттер статической структуры и расчёт
  счётчиков культуры (здоровье, религия, образование, развлечения) из
  счётчиков нехватки.

### Modified Capabilities

Нет — зависимость `cityData.houses` уже существует и не меняется; правок
существующих спек не требует (прецедент change 042: зависимости описаны
внутри спеки модуля).

## Impact

- **Переписываемый код:** `city/Houses.kt` (частичный порт → полный перенос).
- **Зависимости, которые уже есть (не трогаются):** глобал `cityData` с
  подструктурой `houses: HouseDemands` — `city/DataPrivate.kt:1700–1701`;
  сам тип `HouseDemands` — в переносимом файле `city/Houses.kt`.
- **Kotlin-потребители существующих заглушек (не требуют правок):**
  `building/HouseEvolution.kt` (`cityHousesResetDemands` — 887,
  `cityHousesDemands` — 888, в `buildingHouseProcessEvolveAndConsumeGoods`) —
  имена функций сохраняются. Семантика геттера меняется с «новый экземпляр»
  на ссылку `cityData.houses` (семантика C-указателя): мутации
  `has_required_goods_and_services` накапливаются в `cityData.houses`, как в C.
- **Оригинальные исходники:** только маркер `original/src/city/houses.done`.
- **C-потребители (не портированы):** `window/advisors.c:127`
  (`city_houses_calculate_culture_demands`), `window/advisor/chief.c:169`,
  `window/advisor/religion.c:15`, `window/advisor/education.c:16`,
  `window/advisor/health.c:16`, `window/advisor/entertainment.c:33`
  (`city_houses_demands`) — имена функций сохраняются, правок не требуют.