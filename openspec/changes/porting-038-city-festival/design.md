# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/festival.c` (150 строк) + `city/festival.h` (25 строк):**
- `festival.h:4–23` — 14 объявлений публичных функций; типов, enum и
  констант в заголовке нет;
- `festival.c` — 14 публичных функций + 1 static-хелпер: 7 геттеров
  (10–43), пара выбора бога (45–53), пара выбора размера (55–67),
  планирование `schedule` (69–90), static `throw_party` (92–118), месячный
  `update` (120–135), расчёт `calculate_costs` (137–150);
- `#include`: `building/warehouse.h` (`building_warehouses_remove_resource`),
  `city/constants.h` (`FESTIVAL_*`), `city/data_private.h` (глобал
  `city_data`), `city/finance.h` (`city_finance_process_sundry`),
  `city/message.h` (`city_message_post`, `MESSAGE_*_FESTIVAL`),
  `city/sentiment.h` (`city_sentiment_change_happiness`).

**Зависимости — что уже есть (проверено поиском по `src/main/kotlin`):**
- глобал `cityData` — `city/DataPrivate.kt:1777`; подструктура `festival` —
  `CityDataFestival` со всеми полями модуля (`planned`/`selected` — вложенные
  `Planned`/`Selected`, `smallCost`…`secondFestivalEffectMonths`, все `var`,
  дефолты 0) — `city/DataPrivate.kt:1120–1183` (полный порт, change 034);
- `GodStatus.monthsSinceFestival` — `city/DataPrivate.kt:72` (`gods[5]` —
  `CityDataReligion`, `DataPrivate.kt:1027`);
- `CityDataPopulation.population` — `city/DataPrivate.kt:581`;
- `CityDataResource.storedInWarehouses: IntArray` — `city/DataPrivate.kt:1217`;
- `FESTIVAL_NONE = 0` / `FESTIVAL_SMALL = 1` / `FESTIVAL_LARGE = 2` /
  `FESTIVAL_GRAND = 3` — `city/Constants.kt:163–172` (change 032);
- `cityMessagePost(usePopup: Int, messageType: Int, param1: Int, param2: Int)`
  — `city/Message.kt:294` (заглушка, сигнатура совпадает с C);
- `buildingWarehousesRemoveResource(resource: Int, amount: Int): Int` —
  `building/Warehouse.kt:600` (полный порт);
- `RESOURCE_WINE = 7` — `city/Resource.kt:104`.

**Зависимости — чего нет (проверено поиском по `src/main/kotlin`):**
- `cityFinanceProcessSundry(cost)` — объявлена в `city/finance.h:28`,
  реализована в `finance.c:83–87` (`treasury -= cost; this_year.expenses.
  sundries += cost`); в `city/Finance.kt` (файл-заглушка, 7 функций)
  отсутствует;
- `citySentimentChangeHappiness(amount)` — объявлена в `city/sentiment.h:8`,
  реализована в `sentiment.c:30–38` (обход зданий `1..MAX_BUILDINGS − 1`,
  `house_happiness = calc_bound(..., 0, 100)` у жилых в состоянии `IN_USE`);
  в `city/Sentiment.kt` (файл-заглушка, 1 функция) отсутствует;
- `MESSAGE_SMALL_FESTIVAL = 38` / `MESSAGE_LARGE_FESTIVAL = 39` /
  `MESSAGE_GRAND_FESTIVAL = 40` — `city/message.h:66–68`; в `city/Message.kt`
  26 констант, этих трёх нет.

**Существующее состояние `city/Festival.kt` (заглушка, 1 функция):**
- `cityFestivalCalculateCosts()` — no-op;
- KDoc файла: «файл-заглушка модуля `city/festival.c` (+ `city/festival.h`)».

**Kotlin-потребитель заглушки:** `city/Culture.kt:354`
(`cityFestivalCalculateCosts` — из `cityCultureCalculate`). Остальные 13
функций потребителей пока не имеют (C-потребители — `game/tick.c:99`,
`window/hold_festival.c`, `window/advisor/entertainment.c` — не портированы).

## Goals / Non-Goals

**Goals:**
- Точный перенос `city/festival.c` + `city/festival.h` в один файл
  `Festival.kt`: 14 публичных функций + `private fun throwParty` в C-порядке;
- сохранение сигнатуры существующей функции-заглушки `cityFestivalCalculateCosts`
  (потребитель `Culture.kt` не меняется);
- заглушки трёх отсутствующих зависимостей по правилу stubs-and-markers.md;
- `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реализация C-потребителей (`game/tick.c`, `window/hold_festival.c`,
  `window/advisor/entertainment.c`) — не портированы;
- Реализация `city/finance.c` и `city/sentiment.c` «заодно» — только заглушки
  (правило stubs-and-markers.md: «никогда не реализуй зависимый модуль
  заодно»).

## Decisions

### D1: `Festival.kt` — перезапись существующей заглушки

`city/Festival.kt` существует, в KDoc файла — «файл-заглушка модуля
`city/festival.c`» (правило задачи 2: заглушка → переписать). Новый файл
пишется заново по скиллу `convert-c-to-kotlin`: KDoc файла-заголовка →
функции в C-порядке. Существующая `cityFestivalCalculateCosts` сохраняет имя
и сигнатуру (D5), остальные 13 функций и `throwParty` добавляются.
Альтернатива — дописать функции к существующему файлу: отклонена — заголовок
должен смениться с «заглушка» на «порт», а порядок объявлений диктуется
C-файлом (прецедент D1 change 037).

### D2: Порядок объявлений — точный C-порядок `festival.c`

KDoc файла-заголовка → `cityFestivalIsPlanned` → `cityFestivalMonthsSinceLast`
→ `cityFestivalSmallCost` → `cityFestivalLargeCost` → `cityFestivalGrandCost`
→ `cityFestivalGrandWine` → `cityFestivalOutOfWine` → `cityFestivalSelectedGod`
→ `cityFestivalSelectGod` → `cityFestivalSelectedSize` →
`cityFestivalSelectSize` → `cityFestivalSchedule` → `private fun throwParty`
→ `cityFestivalUpdate` → `cityFestivalCalculateCosts` (порядок
`festival.c:10–150`; static-хелпер `throw_party` остаётся на своём месте
между `schedule` и `update`, а не выносится в конец — правило «повторяй
порядок C-файла, это упрощает построчную сверку», прецедент D3 change 037).

### D3: `switch` по размеру фестиваля → `when` по `Int`-константам

C-конструкция `switch (city_data.festival.planned.size)` с ветками
`FESTIVAL_SMALL` / `FESTIVAL_LARGE` / `FESTIVAL_GRAND` без `default`
(`festival.c:96–107,111–115`) → `when (cityData.festival.planned.size)` с
ветками `FESTIVAL_SMALL` / `FESTIVAL_LARGE` / `FESTIVAL_GRAND` в том же
порядке. `FESTIVAL_*` — `const val Int` (`Constants.kt`), поэтому `when`
сравнивает константы напрямую; `else` не добавляется (в C `default` нет —
при неизвестном размере тело ветчи не выполняется). В `schedule` (69–90)
C-ветвление `if / else if / else` переносится как есть: `else` — это
`FESTIVAL_GRAND` (дословно, без проверки).

### D4: Заглушки трёх отсутствующих зависимостей

По правилу stubs-and-markers.md («отсутствие зависимости — норма»):
- `city/Finance.kt` — `fun cityFinanceProcessSundry(cost: Int)` после
  существующих функций (прецедент D6 change 036): no-op; KDoc — **заглушка**,
  C-файл `city/finance.c:83–87` (`treasury -= cost; this_year.expenses.
  sundries += cost`), последствие (стоимость фестиваля не списывается из
  казны, `sundries` не накапливается);
- `city/Sentiment.kt` — `fun citySentimentChangeHappiness(amount: Int)` после
  существующей функции: no-op; KDoc — **заглушка**, C-файл
  `city/sentiment.c:30–38` (обход зданий, `calc_bound(house_happiness +
  amount, 0, 100)`), последствие (настроение домов не меняется после
  фестиваля);
- `city/Message.kt` — три top-level `const val` после последней существующей
  константы (`MESSAGE_CAESAR_RESPECT_3`) и перед первой функцией файла
  (прецедент таски 2.1 change 036): `MESSAGE_SMALL_FESTIVAL = 38`,
  `MESSAGE_LARGE_FESTIVAL = 39`, `MESSAGE_GRAND_FESTIVAL = 40`; KDoc каждой —
  C-имя и строки `message.h:66–68`.

Альтернатива — реализовать зависимости частично: отклонена — `finance.c` и
`sentiment.c` не перенесены (маркеров `.done` нет), реализация «заодно»
сломала бы маркеры готовности.

### D5: Сохранение сигнатуры `cityFestivalCalculateCosts` и C-типов

Функция-заглушка `cityFestivalCalculateCosts()` переносится под тем же именем
— её вызывает `city/Culture.kt:354`; переименование сломало бы компиляцию
потребителя (правило «меняй только названные в запросе файлы»). Тело
заменяется реальным. Все C-функции возвращают/принимают `Int` (правило
«`Int` везде»): `cityFestivalSelectSize(size): Int` возвращает 0/1 как C-`int`
(не `Boolean`), `cityFestivalIsPlanned()` / `cityFestivalOutOfWine()` — 0/1.

### D6: Индексация `gods[planned.god]` — дословный перенос

В `throw_party` (`festival.c:110`) — `city_data.religion.gods[
city_data.festival.planned.god].months_since_festival = 0` без проверки
границ. В Kotlin `gods` — `Array<GodStatus>` из 5 элементов
(`DataPrivate.kt:1027`); идентификаторы богов 0–4 выставляет UI
(`window/hold_festival.c:122`). Переносится дословно как
`cityData.religion.gods[cityData.festival.planned.god].monthsSinceFestival = 0`
(при мусорном `god` Kotlin бросит исключение вместо неопределённого поведения
C — расхождение записывается в KDoc `throwParty`, по type-mapping.md).

## Risks / Trade-offs

- [`throwParty` — три блока `switch` по размеру с разными константами
  (`festival.c:96–115`)] → риск пропустить ветвь/перепутать 7/9/12 и 2/3/5;
  снимается построчной сверкой с C (правило «проверяй по C построчно»).
- [Перезапись `Festival.kt` (D1)] → риск потерять сигнатуру, нужную
  `Culture.kt:354`; снимается: `cityFestivalCalculateCosts` сохраняет имя и
  сигнатуру (D5), проверяется компиляцией.
- [Заглушка `cityFinanceProcessSundry` — no-op] → `schedule` вычитает стоимость
  «в пустоту»: казна не уменьшается до переноса `city/finance.c`; принимается:
  это и есть назначение заглушки (последствие записано в KDoc).
- [Заглушка `citySentimentChangeHappiness` — no-op] → эффекты фестиваля не
  доходят до домов; принимается: то же самое (C-владелец `city/sentiment.c`
  не перенесён).
- [Индексация `gods[planned.god]` (D6)] → при невалидном `god` исключение
  вместо UB C; принимается: `god` выставляет UI из диапазона 0–4; записано в
  KDoc.
- [Откат] → тривиален: `git checkout` четырёх файлов (`Festival.kt`,
  `Message.kt`, `Finance.kt`, `Sentiment.kt`) + удаление маркера.

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/festival.done`
   отсутствует; состояние `city/Festival.kt` зафиксировано (заглушка —
   стратегия «перезапись», D1).
2. Проверка зависимостей: `cityData.festival` / `GodStatus` / `population` /
   `storedInWarehouses` (`DataPrivate.kt`), `FESTIVAL_*` (`Constants.kt`),
   `cityMessagePost` (`Message.kt`), `buildingWarehousesRemoveResource`
   (`Warehouse.kt`), `RESOURCE_WINE` (`Resource.kt`) — присутствуют;
   `cityFinanceProcessSundry`, `citySentimentChangeHappiness` и
   `MESSAGE_*_FESTIVAL` — отсутствуют (D4).
3. Заглушки: `Message.kt` (+3 константы), `Finance.kt` (+1 функция),
   `Sentiment.kt` (+1 функция) — по одному файлу на таску.
4. `city/Festival.kt`: полный перенос `festival.c` + `festival.h` (D1–D6).
5. `mvn compile` до зелёной сборки.
6. Маркер `original/src/city/festival.done`.
7. После выполнения — архивация change (`openspec archive`).

Откат: вернуть четыре файла из git, удалить маркер.

## Open Questions

Нет.