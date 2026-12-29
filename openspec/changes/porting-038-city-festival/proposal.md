# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/festival.c` (+ `city/festival.h`) — модуль фестивалей
города: планирование фестиваля (бог, размер, стоимость), месячный счётчик
обратного отсчёта и проведение праздника с эффектом настроения домов
(`festival.c:69–135`), расчёт стоимости фестивалей и вина от населения
(`festival.c:137–150`) и геттеры/сеттеры выбранного фестиваля
(`festival.c:10–67`). 150 строк: 14 публичных функций + 1 static-хелпер
`throw_party`.

Kotlin-файл `city/Festival.kt` существует, но является **заглушкой** (KDoc:
«файл-заглушка модуля `city/festival.c`»): перенесена только 1 из 14 функций
(`cityFestivalCalculateCosts`, no-op) — добавлена как зависимость для
`city/Culture.kt:354`. Маркера `original/src/city/festival.done` нет. По
правилу задачи (KDoc-заглушка → переписать) файл переносится заново.

Вторая причина: заглушка покрывает только 1 из 14 объявлений `festival.h` —
отсутствуют 13 функций (геттеры стоимости/вина/выбора, сеттеры бога и
размера, планирование `schedule`, месячный `update`); их используют C-
потребители `game/tick.c:99` (месячный update), `window/hold_festival.c`
(окно выбора фестиваля) и `window/advisor/entertainment.c` (советник). При
этом большинство зависимостей уже перенесены (глобал `cityData` с
подструктурой `festival` — change 034; `FESTIVAL_*` — change 032;
`cityMessagePost` — `city/Message.kt`; `buildingWarehousesRemoveResource` —
`building/Warehouse.kt`), но трёх зависимостей не хватает:
`city_finance_process_sundry` (`city/finance.h:28`),
`city_sentiment_change_happiness` (`city/sentiment.h:8`) и три константы
`MESSAGE_*_FESTIVAL` (`city/message.h:66–68`) — для них пишутся заглушки.

## What Changes

- `src/main/kotlin/com/bsl90/exp/julius/city/Message.kt` — добавить 3
  константы: `MESSAGE_SMALL_FESTIVAL = 38`, `MESSAGE_LARGE_FESTIVAL = 39`,
  `MESSAGE_GRAND_FESTIVAL = 40` (порт `city/message.h:66–68`).
- `src/main/kotlin/com/bsl90/exp/julius/city/Finance.kt` — добавить функцию
  `cityFinanceProcessSundry(cost: Int)` (`city/finance.h:28`) — заглушка
  (no-op): KDoc **заглушка** со ссылкой на `city/finance.c:83–87`.
- `src/main/kotlin/com/bsl90/exp/julius/city/Sentiment.kt` — добавить
  функцию `citySentimentChangeHappiness(amount: Int)` (`city/sentiment.h:8`)
  — заглушка (no-op): KDoc **заглушка** со ссылкой на `city/sentiment.c:30–38`.
- `src/main/kotlin/com/bsl90/exp/julius/city/Festival.kt` — **перезапись**
  существующей заглушки: полный перенос `city/festival.c` + `city/festival.h`
  по скиллу `convert-c-to-kotlin`:
  - KDoc файла-заголовка (каким C-модулям соответствует);
  - 14 публичных функций в C-порядке `festival.c`: 7 геттеров
    (`isPlanned`, `monthsSinceLast`, `smallCost`, `largeCost`, `grandCost`,
    `grandWine`, `outOfWine`), пара выбора бога (`selectedGod`,
    `selectGod`), пара выбора размера (`selectedSize`, `selectSize` — с
    проверкой вина), планирование `schedule` (списание стоимости и вина),
    месячный `update` (обратный отсчёт, эффекты, сообщение), расчёт
    `calculateCosts` (формулы от населения, проверка вина, понижение
    размера);
  - `private fun throwParty` — порт static-хелпера `throw_party`
    (`festival.c:92–118`): эффекты первого/второго фестиваля, настроение
    домов, сброс `monthsSinceFestival` бога, сообщение, сброс planned;
  - существующая функция-заглушка `cityFestivalCalculateCosts` перезаписывается
    реальной реализацией (имя и сигнатура сохраняются: потребитель
    `city/Culture.kt:354`).
- Маркер `original/src/city/festival.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-038-city-festival`: модуль фестивалей города — стоимость
  фестивалей и вина от населения, выбор бога и размера, планирование с
  списанием стоимости и вина, месячный обратный отсчёт и проведение
  праздника (эффекты настроения домов, сообщение), геттеры/сеттеры выбранного
  фестиваля.

### Modified Capabilities

Нет. `city/Festival.kt` не покрыт существующей спекой (31 спека — модули
`building/*` и `spec-naming`; файл создан как зависимость для порта
`city/culture.c`). Существующий потребитель `city/Culture.kt:354` вызывает
`cityFestivalCalculateCosts` с той же сигнатурой — перезапись его не
затрагивает. Заглушки зависимостей (`Finance.kt`, `Sentiment.kt`,
`Message.kt`) только добавляют объявления — существующие функции и константы
этих файлов не меняются.

## Impact

- **Новые файлы:** `original/src/city/festival.done` (маркер).
- **Перезаписываемый файл:** `city/Festival.kt` (заглушка → полный порт).
- **Изменяемые файлы:** `city/Message.kt` (+3 константы), `city/Finance.kt`
  (+1 функция-заглушка), `city/Sentiment.kt` (+1 функция-заглушка).
- **Зависимости модуля** (проверено по коду): глобал `cityData`
  (`city/DataPrivate.kt:1777`) и подструктура `festival` — `CityDataFestival`
  со всеми полями (`planned`/`selected`, `smallCost`…`secondFestivalEffectMonths`)
  — `city/DataPrivate.kt:1120–1183` (change 034); `GodStatus.monthsSinceFestival`
  — `DataPrivate.kt:72`; `CityDataPopulation.population` — `DataPrivate.kt:581`;
  `CityDataResource.storedInWarehouses` — `DataPrivate.kt:1217`;
  `FESTIVAL_NONE`/`SMALL`/`LARGE`/`GRAND` — `city/Constants.kt:163–172`
  (change 032); `cityMessagePost(usePopup, messageType, param1, param2)` —
  `city/Message.kt:294`; `buildingWarehousesRemoveResource(resource, amount)`
  — `building/Warehouse.kt:600`; `RESOURCE_WINE` — `city/Resource.kt:104`.
  Отсутствуют: `cityFinanceProcessSundry`, `citySentimentChangeHappiness`,
  `MESSAGE_SMALL/LARGE/GRAND_FESTIVAL` — заглушки в тасках 2.2–2.4.
- **Вызывающий код:** C-потребители — `game/tick.c:99` (`city_festival_update`),
  `city/culture.c:187` (`city_festival_calculate_costs`),
  `window/hold_festival.c:52–150` (геттеры стоимости, выбор бога/размера,
  `schedule`), `window/advisor/entertainment.c:47–180` (`months_since_last`,
  `is_planned`) — портированы лишь частично (`city/culture.c`); Kotlin-
  потребитель `cityFestival*` — `city/Culture.kt:354` (1 функция-заглушка);
  остальные 13 функций пока не имеют потребителей.
- **Тесты:** не пишутся; критерий приёмки — успешная компиляция
  (`mvn compile` или эквивалент).
- **Ограничение:** оригинальный C-код не модифицируется, кроме создания
  `.done`-маркера.