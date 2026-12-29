# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/entertainment.c` (+ `city/entertainment.h`) — модуль
развлечений города: счётчики представлений четырёх зрелищ (театр, амфитеатр,
колизей, ипподром), суточный расчёт представлений по активным зданиям с
взвешенными счётчиками «без представлений» и выбором заведения, нуждающегося
в зрелищах (`entertainment.c:41–115`), флаг гонок на ипподроме и одноразовые
сообщения «работает колизей/ипподром» (`entertainment.c:26–34,117–135`).
135 строк: 10 публичных функций, static-хелперов и типов нет.

Kotlin-файл `city/Entertainment.kt` существует, но является **заглушкой**
(KDoc: «файл-заглушка модуля `city/entertainment.c`»): перенесены только 4 из
10 функций (`cityEntertainmentHippodromeHasRace`,
`cityEntertainmentCalculateShows`, `cityEntertainmentShowMessageColosseum`,
`cityEntertainmentShowMessageHippodrome`) — добавлены как зависимость для
`city/Culture.kt` и `building/Figure.kt`. Маркера
`original/src/city/entertainment.done` нет. По правилу задачи (KDoc-заглушка →
переписать) файл переносится заново.

Вторая причина: заглушка покрывает только 4 из 10 объявлений `entertainment.h`
— отсутствуют геттеры `city_entertainment_theater_shows` /
`amphitheater_shows` / `colosseum_shows` / `hippodrome_shows` /
`venue_needing_shows` и сеттер `city_entertainment_set_hippodrome_has_race`
(`entertainment.h:4–12`); их используют C-потребители `window/advisor/
entertainment.c` и `figuretype/animal.c` / `figure/action.c`. При этом все
зависимости модуля уже перенесены (глобал `cityData` с подструктурой
`entertainment` — change 034; `buildingGet`, `MAX_BUILDINGS`,
`EntertainmentData` — `building/Building.kt`; `BuildingState.IN_USE` —
`building/BuildingState.kt`; `BuildingType.*` — `building/Type.kt`), поэтому
**заглушки зависимостей не нужны** — перенос чистый.

## What Changes

- `src/main/kotlin/com/bsl90/exp/julius/city/Entertainment.kt` — **перезапись**
  существующей заглушки: полный перенос `city/entertainment.c` +
  `city/entertainment.h` по скиллу `convert-c-to-kotlin`:
  - KDoc файла-заголовка (каким C-модулям соответствует);
  - 10 публичных функций в C-порядке `entertainment.c`: 4 геттера
    представлений (`theaterShows`, `amphitheaterShows`, `colosseumShows`,
    `hippodromeShows`), геттер/сеттер флага гонок (`hippodromeHasRace`),
    геттер `venueNeedingShows`, расчёт `calculateShows` (обнуление 9 счётчиков,
    обход зданий `1..MAX_BUILDINGS − 1` с весами 1/2/3/100 и выбором
    `venueNeedingShows` 1–4), два одноразовых сообщения
    (`showMessageColosseum`, `showMessageHippodrome`);
  - существующие 4 функции-заглушки перезаписываются реальными реализациями
    (имена и потребители сохраняются: `city/Culture.kt`, `building/Figure.kt`).
- Маркер `original/src/city/entertainment.done` — пустой файл-маркер
  обработки (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-037-city-entertainment`: модуль развлечений города — счётчики
  представлений четырёх зрелищ, суточный расчёт представлений по активным
  зданиям (взвешенные счётчики «без представлений», выбор заведения,
  нуждающегося в зрелищах), флаг гонок на ипподроме, одноразовые сообщения
  «работает колизей/ипподром».

### Modified Capabilities

Нет. `city/Entertainment.kt` не покрыт существующей спекой (31 спека — модули
`building/*` и `spec-naming`; файл создан как зависимость для портов
`city/culture.c` и `building/figure.c`). Существующие потребители
(`city/Culture.kt:353`, `building/Figure.kt:786,801,864`) вызывают те же 4
функции с теми же сигнатурами — перезапись их не затрагивает.

## Impact

- **Новые файлы:** `original/src/city/entertainment.done` (маркер).
- **Перезаписываемый файл:** `city/Entertainment.kt` (заглушка → полный порт).
- **Изменяемые файлы:** нет — все зависимости перенесены, заглушки не нужны.
- **Зависимости модуля** (проверено по коду): глобал `cityData` и подструктура
  `entertainment` (все 12 полей) — `city/DataPrivate.kt` (change 034);
  `buildingGet(id)`, `MAX_BUILDINGS`, `BuildingType`, `BuildingState`,
  `EntertainmentData` (`days1`, `days2`) — `building/Building.kt`,
  `building/Type.kt`, `building/BuildingState.kt`. Отсутствующих зависимостей
  нет.
- **Вызывающий код:** C-потребители — `city/culture.c:186`
  (`calculate_shows`), `building/figure.c:496,511,561` (флаг гонок и
  сообщения), `figuretype/animal.c:360,450` и `figure/action.c:114` (сеттер
  флага гонок), `window/advisor/entertainment.c:38–39,101–151` (геттеры
  счётчиков), `widget/city_without_overlay.c:209` (флаг гонок) — портированы
  лишь частично (`city/culture.c`, `building/figure.c`); Kotlin-потребители
  `cityEntertainment*` — `city/Culture.kt:353` и `building/Figure.kt`
  (3 функции-заглушки); остальные 6 функций пока не имеют потребителей.
- **Тесты:** не пишутся; критерий приёмки — успешная компиляция
  (`mvn compile` или эквивалент).
- **Ограничение:** оригинальный C-код не модифицируется, кроме создания
  `.done`-маркера.