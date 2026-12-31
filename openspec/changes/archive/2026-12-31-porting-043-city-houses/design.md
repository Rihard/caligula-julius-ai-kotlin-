# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/houses.c` (86 строк) + `city/houses.h` (42 строки):**
- `houses.h:4–34` — typedef-структура `house_demands`: вложенная структура
  `missing` (15 полей: `well`, `fountain`, `entertainment`,
  `more_entertainment`, `education`, `more_education`, `religion`,
  `second_religion`, `third_religion`, `barber`, `bathhouse`, `clinic`,
  `hospital`, `food`, `second_wine`), вложенная структура `requiring` (6
  полей: `school`, `library`, `barber`, `bathhouse`, `clinic`, `religion`) и
  4 верхних `int` (`health`, `religion`, `education`, `entertainment`);
- `houses.h:36–40` — 3 объявления публичных функций;
- `houses.c` — 3 публичные функции, static-хелперов нет:
  `city_houses_reset_demands` (5–29), `city_houses_demands` (31–34),
  `city_houses_calculate_culture_demands` (36–86);
- `#include`: `city/houses.h` (собственный заголовок),
  `city/data_private.h`.

**Зависимости — что уже есть (проверено поиском по `src/main/kotlin`):**
- глобал `cityData` — `city/DataPrivate.kt`; подструктура `houses`
  (`var houses: HouseDemands = HouseDemands()`, `DataPrivate.kt:1700–1701`) —
  полный порт, change 034;
- тип `HouseDemands` (с вложенными `Missing`/`Requiring`) — в переносимом
  файле `city/Houses.kt` (добавлен при частичном порте `HouseEvolution.kt`);
  `DataPrivate.kt` ссылается на него в типе поля `houses`.

**Зависимостей, которых нет, — нет:** `houses.c` не вызывает ни одной
функции других модулей (только поле `city_data.houses`). Заглушки не нужны.

**Существующее состояние `city/Houses.kt`:** файл — частичный порт (KDoc:
«Частичный порт: перенесены только объявления, используемые
`building/house_evolution.c`»): `HouseDemands` перенесён полностью (сверено
построчно с `houses.h:4–34` — все 15 + 6 + 4 полей на месте), но
`cityHousesResetDemands` (no-op) и `cityHousesDemands` (возврат нового
экземпляра) помечены **заглушкой**; `cityHousesCalculateCultureDemands`
отсутствует. Маркер `original/src/city/houses.done` отсутствует.

**Потребители:** Kotlin-потребитель существующих заглушек —
`building/HouseEvolution.kt` (`cityHousesResetDemands` — 887,
`cityHousesDemands` — 888, в `buildingHouseProcessEvolveAndConsumeGoods`;
результат геттера мутируется колбэками эволюции через
`has_required_goods_and_services`); имена функций сохраняются, правок не
требуют. C-потребители (не портированы) — `window/advisors.c:127`
(`city_houses_calculate_culture_demands`) и `window/advisor/{chief:169,
religion:15, education:16, health:16, entertainment:33}.c`
(`city_houses_demands`).

## Goals / Non-Goals

**Goals:**
- Точный перенос `city/houses.c` + `city/houses.h` в один файл
  `city/Houses.kt`: тип `HouseDemands` + 3 публичных top-level `fun` в
  C-порядке;
- дословное сохранение C-логики (NB-комментарий про `second_wine`,
  цепочки максимумов с C-quirk'ами, трёхветвевое сравнение образования) с
  пометками в KDoc;
- `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реализация C-потребителей (`window/advisors.c`, `window/advisor/*.c`) —
  не портированы;
- Перенос `city/data_private.h` целиком — подструктура `houses` уже есть;
- Правки `building/HouseEvolution.kt` — имена функций сохраняются.

## Decisions

### D1: `Houses.kt` — переписываемый файл, имена функций сохраняются

`city/Houses.kt` существует и помечен частичным портом со **заглушками**
(правило задачи 2: «перепиши»). Файл переписывается по скиллу
`convert-c-to-kotlin`: KDoc файла-заголовка → тип → функции в C-порядке.
Существующие `cityHousesResetDemands` и `cityHousesDemands` заменяются
реальными реализациями под теми же именами — их вызывает
`building/HouseEvolution.kt:887–888`, поэтому переименование потребовало бы
правок чужого файла. Альтернатива — удалить файл и создать заново: отклонена
— лишний diff без выгоды.

### D2: Порядок объявлений — точный C-порядок

KDoc файла-заголовка → `HouseDemands` (тип из `.h`, с вложенными `Missing`
и `Requiring`) → `cityHousesResetDemands` → `cityHousesDemands` →
`cityHousesCalculateCultureDemands` (порядок `houses.c:5–86`; правило
«повторяй порядок C-файла», прецедент D2 change 042). Тип `HouseDemands`
сохраняется как есть (D6); KDoc файла и функций переписываются — из KDoc
уходят пометки «не перенесён» и «заглушка».

### D3: Геттер возвращает ссылку `cityData.houses` (семантика C-указателя)

`city_houses_demands` (`houses.c:31–34`) возвращает `&city_data.houses` —
указатель на статическую структуру. Kotlin-порт: `cityHousesDemands():
HouseDemands` возвращает `cityData.houses` — ссылку на тот же экземпляр
(поле `houses` у `cityData` — `var` объекта, копия не создаётся). Существующая
заглушка возвращала новый экземпляр — мутации не переживали вызов.
Последствие для `building/HouseEvolution.kt`: `val demands =
cityHousesDemands()` и мутации колбэков эволюции теперь накапливаются в
`cityData.houses` — ровно семантика C (`house_evolution.c:509` пишет через
указатель, советники читают ту же структуру позже). Альтернатива — оставить
возврат копии: отклонена — нарушает семантику C-указателя и KDoc-правило
«замечен баг C — сохрани поведение».

### D4: Заглушки зависимостей не нужны

Единственная зависимость модуля — поле `city_data.houses` (глобал `cityData`,
`city/DataPrivate.kt:1700–1701`) — уже перенесена (change 034). `houses.c`
инcludит только собственный заголовок и `city/data_private.h`; ни одной
функции других модулей не вызывает. Таска проверки зависимостей фиксирует
это read-only; файлы-владельцы не меняются. Альтернатива — таска-заглушка
«на всякий случай»: отклонена — правило stubs-and-markers.md покрывает
отсутствующие зависимости, здесь отсутствующих нет.

### D5: Дословный перенос C-логики с пометками в KDoc

Места, где C-код нетривиален и легко «улучшается» молча:
1. `city_houses_reset_demands` (`houses.c:7–21`) — обнуляются все
   `missing.*` **кроме** `second_wine` (C-комментарий «NB: second_wine
   purposely not cleared»); переносится дословно, NB — в KDoc;
2. `city_houses_reset_demands` (`houses.c:23–28`) — обнуляются все
   `requiring.*`; верхние счётчики культуры (`health`, `religion`,
   `education`, `entertainment`) **не сбрасываются**;
3. `city_houses_calculate_culture_demands` (`houses.c:39–55`) — цепочка
   здоровья: `health` = номер первого поля цепочки
   `bathhouse → barber → clinic → hospital`, строго превышающего `max`;
   `max` обновляется после первых трёх, но **не** после `hospital`
   (`houses.c:53–55` — C-quirk, сохраняется дословно);
4. `city_houses_calculate_culture_demands` (`houses.c:57–64`) — образование:
   трёхветвевое сравнение `more_education` и `education` (1 — школы/
   академии, 2 — библиотеки, 3 — «нужно больше образования» при равенстве и
   хотя бы одном ненулевом);
5. `city_houses_calculate_culture_demands` (`houses.c:66–71`) —
   развлечения: двухветвевое сравнение `entertainment` и
   `more_entertainment` (1 или 2);
6. `city_houses_calculate_culture_demands` (`houses.c:73–85`) — цепочка
   религии: `max` сбрасывается в 0 (`houses.c:74` — переменная переиспользуется
   между секциями health и religion); `religion` = номер первого поля цепочки
   `religion → second_religion → third_religion`, строго превышающего `max`;
   `max` обновляется после первых двух, но **не** после `third_religion`
   (`houses.c:83–85` — C-quirk, сохраняется дословно).
Все переносятся дословно; нетривиальные — пометка в KDoc.

### D6: Тип `HouseDemands` сохраняется как есть

`HouseDemands` (с вложенными `Missing`/`Requiring`) — уже полный порт
`houses.h:4–34` (сверено построчно: 15 + 6 + 4 полей, все `var`, все `Int`
со значением 0). При переписывании файл тип сохраняется без изменений
структуры; обновляется только KDoc (ссылки на «не перенесённые» функции
заменяются на актуальные). Альтернатива — переписать тип заново: отклонена
— идентичный результат при большем diff и риске опечатки в 25 полях.

## Risks / Trade-offs

- [Переписывание `Houses.kt` (D1)] → риск потерять имена двух существующих
  функций (потребитель `building/HouseEvolution.kt`); снимается сохранением
  имён и проверкой компиляции.
- [Смена семантики геттера (D3)] → риск «вернуть обратно» новый экземпляр
  или, наоборот, потерять мутации; снимается построчной сверкой с
  `houses.c:31–34` и KDoc о ссылочной семантике.
- [C-quirk'ы цепочек максимумов (D5.3, D5.6)] → риск «починить» отсутствие
  обновления `max` после `hospital`/`third_religion`; переносится дословно,
 quirk — в KDoc.
- [NB-комментарий про `second_wine` (D5.1)] → риск обнулить `secondWine`
  «для полноты»; снимается построчной сверкой с `houses.c:7–21`.
- [Переиспользование `max` между секциями (D5.6)] → риск отдельной
  переменной без сброса; снимается построчной сверкой с `houses.c:40,74`.
- [Откат] → тривиален: `git checkout` файла `city/Houses.kt` + удаление
  маркера `original/src/city/houses.done`.

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/houses.done`
   отсутствует; состояние `city/Houses.kt` зафиксировано (частичный порт со
   заглушками — стратегия «переписать», D1).
2. Проверка зависимостей (read-only): `cityData` с подструктурой
   `houses: HouseDemands` — присутствует (`DataPrivate.kt:1700–1701`);
   заглушки не нужны (D4).
3. `city/Houses.kt`: полный перенос `houses.c` + `houses.h` (D1–D3, D5–D6).
4. `mvn compile` до зелёной сборки.
5. Маркер `original/src/city/houses.done`.
6. После выполнения — архивация change (`openspec archive`).

Откат: `git checkout` `city/Houses.kt` + удаление маркера.

## Open Questions

Нет.