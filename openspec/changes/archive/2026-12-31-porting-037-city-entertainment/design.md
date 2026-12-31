# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/entertainment.c` (135 строк) + `city/entertainment.h`
(20 строк):**
- `entertainment.h:4–18` — 10 объявлений публичных функций; типов, enum и
  констант в заголовке нет;
- `entertainment.c` — static-хелперов нет, все 10 функций публичные:
  4 геттера представлений (6–24), сеттер/геттер флага гонок (26–34), геттер
  `venue_needing_shows` (36–39), расчёт `calculate_shows` (41–115), два
  одноразовых сообщения (117–135);
- `#include`: `building/building.h` (`building_get`, `MAX_BUILDINGS`,
  `BUILDING_STATE_IN_USE`, `BUILDING_THEATER`/`AMPHITHEATER`/`COLOSSEUM`/
  `HIPPODROME`, `b->data.entertainment`), `city/data_private.h` (глобал
  `city_data`).

**Зависимости — что уже есть (проверено поиском по `src/main/kotlin`):**
- глобал `cityData` и подструктура `entertainment` — `CityDataEntertainment`
  со всеми 12 полями модуля (`theaterShows` … `colosseumMessageShown`, все
  `var`, дефолты 0) — `city/DataPrivate.kt:1066–1102` (полный порт, change
  034);
- `buildingGet(id): Building` — `building/Building.kt:678`;
  `MAX_BUILDINGS = 2000` — `building/Building.kt:60`;
- `Building.state: Int` (`Building.kt:92`), `Building.type: BuildingType`
  (`Building.kt:119`), `Building.data: BuildingData` с nullable-веткой
  `entertainment: EntertainmentData?` (`Building.kt:341–342`);
- `EntertainmentData` с полями `days1`/`days2` (`Building.kt:446–458`);
- `BuildingState.IN_USE` (`building/BuildingState.kt:51`, сравнение по
  `.value` — прецедент `city/Culture.kt:337`);
- `BuildingType.THEATER`/`AMPHITHEATER`/`COLOSSEUM`/`HIPPODROME` —
  `building/Type.kt:133–142`.

**Зависимости — чего нет:** ничего. Все вызовы и поля модуля разрешаются в
существующем коде — заглушки зависимостей не нужны (в отличие от change 036,
где их было 14).

**Существующее состояние `city/Entertainment.kt` (заглушка, 4 функции):**
- `cityEntertainmentHippodromeHasRace()` — возвращает 0;
- `cityEntertainmentCalculateShows()` — no-op;
- `cityEntertainmentShowMessageColosseum()` /
  `cityEntertainmentShowMessageHippodrome()` — возвращают 1, флаг не выставляют;
- KDoc файла: «файл-заглушка модуля `city/entertainment.c`».

**Kotlin-потребители заглушки:** `city/Culture.kt:353`
(`cityEntertainmentCalculateShows` — из `cityCultureCalculate`),
`building/Figure.kt:786` (`cityEntertainmentHippodromeHasRace`),
`Figure.kt:801` (`cityEntertainmentShowMessageHippodrome`),
`Figure.kt:864` (`cityEntertainmentShowMessageColosseum`). Остальные 6
функций потребителей пока не имеют (C-потребители — `window/advisor/
entertainment.c`, `figuretype/animal.c`, `figure/action.c`,
`widget/city_without_overlay.c` — не портированы).

## Goals / Non-Goals

**Goals:**
- Точный перенос `city/entertainment.c` + `city/entertainment.h` в один файл
  `Entertainment.kt`: 10 публичных функций в C-порядке;
- сохранение сигнатур 4 существующих функций-заглушек (потребители
  `Culture.kt` и `Figure.kt` не меняются);
- `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реализация C-потребителей (`window/advisor/entertainment.c`,
  `figuretype/animal.c`, `figure/action.c`, `widget/city_without_overlay.c`) —
  не портированы;
- Заполнение ветки `data.entertainment` у зданий (создание/запись
  `days1`/`days2`) — это делает неперенесённый модуль развлечений здания;
  модуль только читает.

## Decisions

### D1: `Entertainment.kt` — перезапись существующей заглушки

`city/Entertainment.kt` существует, в KDoc файла — «файл-заглушка модуля
`city/entertainment.c`» (правило задачи 2: заглушка → переписать). Новый файл
пишется заново по скиллу `convert-c-to-kotlin`: KDoc файла-заголовка →
функции в C-порядке. Четыре существующие функции сохраняют имена и
сигнатуры (D5), остальные шесть добавляются. Альтернатива — дописать 6
функций к существующему файлу: отклонена — заголовок должен смениться с
«заглушка» на «порт», а порядок объявлений диктуется C-файлом (прецедент D1
change 036).

### D2: Чтение `b->data.entertainment` — nullable-ветка с нулевым дефолтом

В C `b->data` — union, всегда валидная память (нулевая инициализация). В
Kotlin ветки union — nullable-поля (`BuildingData.entertainment:
EntertainmentData?`, `Building.kt:341–342`), у свежепоставленного здания
ветка может быть `null`. Установленный паттерн чтения в портированном коде —
`b.data.entertainment ?: EntertainmentData()` (`building/Figure.kt:650,705,
758,829`; `building/BuildingState.kt:186`): нулевой дефолт эквивалентен
нулевой инициализации union в C (`days1 = days2 = 0` → ветка «без
представлений»). Расхождение (nullable вместо наложения) записывается в KDoc
`calculateShows` — по type-mapping.md («отдельные поля допустимы, если ветви
используются по одной; расхождение записывается в KDoc»). Альтернатива —
`!!`: отклонена — упадёт на здании без созданной ветки (C бы вернул 0);
альтернатива — ленивое создание через `copy()` (прецедент `building/Count.kt:
276`): отклонена — `calculate_shows` только читает, мутация ради чтения не
нужна.

### D3: Порядок объявлений — точный C-порядок `entertainment.c`

KDoc файла-заголовка → `cityEntertainmentTheaterShows` →
`cityEntertainmentAmphitheaterShows` → `cityEntertainmentColosseumShows` →
`cityEntertainmentHippodromeShows` → `cityEntertainmentSetHippodromeHasRace`
→ `cityEntertainmentHippodromeHasRace` → `cityEntertainmentVenueNeedingShows`
→ `cityEntertainmentCalculateShows` → `cityEntertainmentShowMessageColosseum`
→ `cityEntertainmentShowMessageHippodrome` (порядок `entertainment.c:6–135`;
порядок `.h`-объявлений не используется — правило «повторяй порядок C-файла,
это упрощает построчную сверку», прецедент D4 change 036).

### D4: `switch` по типу здания → `when` по `BuildingType`

C-конструкция `switch (b->type)` с ветками `BUILDING_THEATER` /
`BUILDING_AMPHITHEATER` / `BUILDING_COLOSSEUM` / `BUILDING_HIPPODROME`
(`entertainment.c:58–97`) → `when (b.type)` с ветками `BuildingType.THEATER`
/ `AMPHITHEATER` / `COLOSSEUM` / `HIPPODROME` в том же порядке (прецедент —
`building/ConstructionBuilding.kt:416–418`). Проверка состояния —
`b.state == BuildingState.IN_USE.value` с ранним `continue` (прецедент —
`city/Culture.kt:337`). Веса (1/2/3/100) и коды заведений (1–4) — литералы
как в C.

### D5: Сохранение сигнатур существующих функций-заглушек

Четыре функции заглушки (`cityEntertainmentHippodromeHasRace`,
`cityEntertainmentCalculateShows`, `cityEntertainmentShowMessageColosseum`,
`cityEntertainmentShowMessageHippodrome`) переносятся под теми же именами —
их вызывают `city/Culture.kt:353` и `building/Figure.kt:786,801,864`;
переименование сломало бы компиляцию потребителей (правило «меняй только
названные в запросе файлы»). Тела заменяются реальными: геттер флага читает
`cityData.entertainment.hippodromeHasRace` вместо 0; расчёт — полный обход
зданий; сообщения выставляют флаг (в C — `entertainment.c:119–121,129–131`).

### D6: Особённость C в выборе заведения — переносится дословно

В `calculate_shows` (`entertainment.c:99–114`) три первых сравнения
(`theater`/`amphitheater`/`colosseum`) обновляют `worst_shows` при срабатывании,
а четвёртое (`hippodrome`) выставляет `venue_needing_shows = 4`, **не обновляя
`worst_shows`**. На результат не влияет (проверка последняя), но переносится
дословно (правило «семантическая транслитерация»): в Kotlin — те же четыре
последовательных `if` без обновления `worstShows` в последнем. Отмечается в
KDoc `calculateShows`.

## Risks / Trade-offs

- [Расчёт представлений — обход 2000 зданий с `when` и двумя уровнями
  ветвления (`entertainment.c:41–115`)] → риск пропустить ветвь/перепутать
  вес; снимается построчной сверкой с C (правило «проверяй по C построчно»).
- [Nullable-ветка union (D2)] → у здания без созданной ветки `days1`/`days2`
  дают 0 вместо фактических данных; принимается: ветка создаётся модулем
  развлечений здания (не перенесён), нулевой дефолт эквивалентен C-нулевой
  инициализации; записано в KDoc.
- [Перезапись `Entertainment.kt` (D1)] → риск потерять сигнатуры, нужные
  `Culture.kt`/`Figure.kt`; снимается: 4 функции сохраняют имена и сигнатуры
  (D5), проверяется компиляцией.
- [Одноразовые сообщения теперь выставляют флаг] → поведение меняется с
  «всегда 1» (заглушка) на «1 один раз» (C); принимается: это и есть цель
  переноса; потребитель `Figure.kt:801,864` уже ожидает C-семантику.
- [Откат] → тривиален: `git checkout` одного файла (`Entertainment.kt`) +
  удаление маркера.

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/entertainment.done`
   отсутствует; состояние `city/Entertainment.kt` зафиксировано (заглушка —
   стратегия «перезапись», D1).
2. Проверка зависимостей: `cityData.entertainment` (`DataPrivate.kt`),
   `buildingGet`/`MAX_BUILDINGS`/`EntertainmentData` (`Building.kt`),
   `BuildingState.IN_USE` (`BuildingState.kt`), `BuildingType.*` (`Type.kt`) —
   все присутствуют, заглушки не нужны.
3. `city/Entertainment.kt`: полный перенос `entertainment.c` + `entertainment.h`
   (D1–D6).
4. `mvn compile` до зелёной сборки.
5. Маркер `original/src/city/entertainment.done`.
6. После выполнения — архивация change (`openspec archive`).

Откат: вернуть `Entertainment.kt` из git, удалить маркер.

## Open Questions

Нет.