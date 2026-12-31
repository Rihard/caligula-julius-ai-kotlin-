# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/ratings.c` (607 строк) + `city/ratings.h` (45 строк):**
- `ratings.h:6–12` — enum `selected_rating` (`SELECTED_RATING_NONE = 0`,
  `CULTURE = 1`, `PROSPERITY = 2`, `PEACE = 3`, `FAVOR = 4`);
- `ratings.h:14–43` — 18 объявлений публичных функций (порядок заголовка
  совпадает с `.c`);
- `ratings.c:1–10` — `#include`: `ratings.h`, `building/building.h`,
  `building/model.h`, `city/culture.h`, `city/data_private.h`,
  `core/calc.h`, `game/time.h`, `scenario/criteria.h`,
  `scenario/property.h`;
- `ratings.c:12–56` — 7 простых геттеров/сеттеров (`city_rating_culture`,
  `prosperity`, `peace`, `favor`, `selected`, `select`,
  `selected_explanation` — switch по выбранному рейтингу);
- `ratings.c:58–65` — `city_ratings_reduce_prosperity_after_bailout`:
  `prosperity -= 3` (не ниже 0), `prosperity_explanation = 8`;
- `ratings.c:67–87` — `city_ratings_peace_building_destroyed`: switch по
  `building_type` — 9 исключаемых типов (палатки ×2, префектура, инженерный
  пост, колодец, форт, parade ground, ворота, башня); остальные —
  `peace_destroyed_buildings++` с лимитом 12;
- `ratings.c:89–98` — `city_ratings_peace_record_criminal`/`record_rioter`
  (риот additionally пишет `peace_riot_cause = sentiment.low_mood_cause`);
- `ratings.c:100–121` — 4 функции милости: `change_favor`
  (`calc_bound(favor + amount, 0, 100)`), `reset_favor_emperor_change`
  (`favor = 50`), `reduce_favor_missed_request` (−penalty + штраф),
  `limit_favor` (потолок);
- `ratings.c:123–151` — `update_culture_explanation` (static): минимальное
  покрытие среди религии/театра/библиотеки/школы/академии → `reason`
  (4/5/2/1/3); **C-quirk**: ветка академии (`:146–149`) выставляет
  `reason = 3`, но НЕ обновляет `min_percentage`;
- `ratings.c:153–157` — `has_made_money` (static):
  `last_year.expenses.construction + treasury > prosperity_treasury_last_year`;
- `ratings.c:159–226` — `update_prosperity_explanation` (static): накопление
  `change` (безработица ±1, прибыль +5/убыток −1, еда +1, зарплата ±1,
  `%` шалашей > 30 → −1, `%` вилл > 10 → +1, дань −1, иподром +1) и выбор
  кода причины 0–9 (0 — старт года при `prosperity <= 0`; 8 — reserved для
  займа);
- `ratings.c:228–253` — `update_peace_explanation` (static): имперские
  солдаты → 8 (**C-комментарий «FIXED: 7+8 interchanged»**), враги → 7,
  бунтовщики → 6, иначе пороги мира 10/30/60/90/100 → 0–5;
- `ratings.c:255–296` — `city_ratings_update_favor_explanation`: штраф
  жалованья (`salary_delta` при `player_rank != 0` → +1 к штрафу) и 13 веток
  кода объяснения (1–13, по умолчанию 0);
- `ratings.c:298–304` — `city_ratings_update_explanations`: последовательный
  вызов четырёх обновлений;
- `ratings.c:306–396` — `update_culture_rating` (static): сброс, ранний выход
  при `population <= 0`, пять блоков покрытия (театр 25/18/12/8/3, религия
  30/22/14/9/3, школа 15/10/6/4/1, академия 10/7/4/2/1, библиотека
  20/14/8/4/2 — пороги 100/85/70/50/30), сумма в `culture` +
  `calc_bound(0, 100)` + `update_culture_explanation()`;
- `ratings.c:398–447` — `update_prosperity_rating` (static): тот же набор
  `change`, что и в объяснении, + сохранение `prosperity_treasury_last_year =
  treasury`, ограничение `prosperity_max` и `calc_bound(0, 100)`, вызов
  `update_prosperity_explanation()`;
- `ratings.c:449–465` — `calculate_max_prosperity` (static): цикл
  `1..MAX_BUILDINGS - 1`, занятые дома (`state && house_size`) — средний
  `model_get_house(subtype.house_level)->prosperity`; 0 при отсутствии домов;
- `ratings.c:467–495` — `update_peace_rating` (static): +2/+5 за годы мира,
  −1 преступник, −5 бунтовщики, −разрушения; сброс `peace_years_of_peace`
  при бунтовщиках/разрушениях, иначе +1; обнуление счётчиков;
  `calc_bound(0, 100)`; `update_peace_explanation()`;
- `ratings.c:497–596` — `update_favor_rating` (static): open-play-ветка
  (`favor = 50`, возврат); `months_since_gift++` (≥ 12 → сброс
  `gift_overdose_penalty`); при годовом обновлении: сброс трёх штрафов, −2
  (кроме tutorial 1/2), штраф дани −3/−5/−8 (по `tribute_not_paid_total_years`
  ≤ 1/≤ 2/иначе), жалованье (`salary_delta > 0` → −delta и штраф; `< 0` →
  +1), milestone (25/50/75 через `scenario_criteria_milestone_year` + 5
  критериев `*_enabled`/`*()` с `calc_adjust_with_percentage`: бонус +5 или
  −2 и `favor_milestone_penalty = 2`), `favor_change` (0/1/2) и сохранение
  `favor_last_year`; в конце `calc_bound(0, 100)` +
  `city_ratings_update_favor_explanation()`;
- `ratings.c:598–607` — `city_ratings_update`: culture → favor →
  max-prosperity → (годовое: prosperity → peace).

Собственных static-полей и типов у модуля нет — всё состояние в
`city_data.ratings` (подструктура `city_data_t.ratings`,
`city/data_private.h:229–259`; 22 поля + `CulturePoints` в Kotlin-порте).

**Зависимости — что уже есть (проверено поиском по `src/main/kotlin`):**
- `cityData` — `city/DataPrivate.kt:1777` (публичный top-level `val`);
  подструктура `cityData.ratings` — тип `CityDataRatings` — `:888` (22 поля +
  вложенная `CulturePoints`, полный перенос change 034): `culture`,
  `prosperity`, `peace`, `favor`, `culturePoints` (`theater`/`religion`/
  `school`/`library`/`academy`), `prosperityTreasuryLastYear`,
  `prosperityMax`, `peaceDestroyedBuildings`, `peaceYearsOfPeace`,
  `peaceNumCriminals`, `peaceNumRioters`, `peaceRiotCause`,
  `favorSalaryPenalty`, `favorMilestonePenalty`, `favorIgnoredRequestPenalty`,
  `favorLastYear`, `favorChange`, `selected` (Int), `cultureExplanation`,
  `prosperityExplanation`, `peaceExplanation`, `favorExplanation` — все поля,
  используемые модулем, на месте;
- `cityData.culture.religionCoverage` — `CityDataCulture` — `:1006`;
  `cityCultureCoverageTheater`/`School`/`Library`/`Academy` —
  `city/Culture.kt:84,144,152,160`;
- `cityData.finance` — `:1713`: `treasury` (`:405`), `lastYear:
  FinanceOverview` (`:417`) с `expenses.construction` (`city/Finance.kt:57`),
  `tributeNotPaidLastYear` (`:441`), `tributeNotPaidTotalYears` (`:444`),
  `wageRatePaidLastYear` (`:401`);
- `cityData.labor` — `:1722`: `wagesRome` (`:712`), `unemploymentPercentage`
  (`:703`); `cityData.resource.foodTypesEaten` — `:1244`;
  `cityData.population` — `:1719`: `population` (`:581`),
  `peopleInTentsShacks` (`:647`), `peopleInVillasPalaces` (`:653`);
  `cityData.entertainment.hippodromeShows` — `:1086`;
  `cityData.sentiment.lowMoodCause` — `:831`;
  `cityData.figure` — `:1698`: `enemies` (`:183`), `imperialSoldiers`
  (`:186`), `rioters` (`:189`);
  `cityData.emperor` — `:1704`: `monthsSinceGift` (`:234`),
  `giftOverdosePenalty` (`:237`), `playerRank` (`:246`), `salaryRank`
  (`:249`);
- `buildingGet(id)` — `building/Building.kt:678`; `MAX_BUILDINGS = 2000` —
  `:60`; поля `Building`: `state` (Int), `houseSize`, `subtypeHouseLevel` —
  `:92,107,128`;
- `modelGetHouse(level)` — `building/Model.kt:383`; `ModelHouse.prosperity`
  — `:123`;
- enum `BuildingType` — `building/Type.kt`: `HOUSE_SMALL_TENT(10)` (`:74`),
  `HOUSE_LARGE_TENT(11)` (`:77`), `FORT_GROUND(54)` (`:206`), `PREFECTURE`
  (`:209`), `FORT(57)` (`:215`), `GATEHOUSE(58)` (`:218`), `TOWER(59)`
  (`:221`), `ENGINEERS_POST(81)` (`:287`), `WELL(92)` (`:320`) — все 9
  исключаемых типов на месте;
- существующие заглушки (вызываются как есть): `calcBound` — `core/Calc.kt:134`
  (возвращает `value`), `calcPercentage` — `:16` (возвращает 0),
  `calcAdjustWithPercentage` — `:156` (возвращает `value`), `gameTimeYear` —
  `game/Time.kt:66` (0), `scenarioPropertyStartYear` — `scenario/Property.kt:60`
  (0), `scenarioIsTutorial1`/`scenarioIsTutorial2` — `:220,238` (0).

**Зависимости, которых нет:**
- `scenario_is_open_play()` — `scenario/property.h:42`, реализация
  `scenario/property.c:91–94` (`return scenario.is_open_play`); в
  `scenario/Property.kt` отсутствует → нужна **заглушка** (возврат 0);
- 11 функций `scenario_criteria_*` — `scenario/criteria.h:6–27`:
  `population_enabled`/`population`, `culture_enabled`/`culture`,
  `prosperity_enabled`/`prosperity`, `peace_enabled`/`peace`,
  `favor_enabled`/`favor`, `milestone_year(percentage)` (реализация
  `scenario/criteria.c:77–85` — switch 25/50/75 → `start_year +
  milestoneNN_year`); в Kotlin отсутствуют → нужен **новый файл**
  `scenario/Criteria.kt` с 11 заглушками (прецедент — change 046: новый файл
  `core/Lang.kt`/`window/MessageDialog.kt` под заглушки одного C-модуля;
  change 041: `city/Trade.kt`, `game/Settings.kt`).

**Существующее состояние `city/Ratings.kt`:** файл существует, 90 строк,
**4 функции — все заглушки** (KDoc «**заглушка**» у каждой):
`cityRatingsPeaceBuildingDestroyed`, `cityRatingsReduceProsperityAfterBailout`,
`cityRatingsChangeFavor`, `cityRatingsLimitFavor` — порядок объявлений не
C-порядок (исторически: по мере появления потребителей). Правило задачи 2:
файл **переписывается**. Маркер `original/src/city/ratings.done` отсутствует.

**Потребители:** Kotlin-потребители существующих заглушек — 3 файла, 15
вызовов: `city/Emperor.kt` (`cityRatingsReduceProsperityAfterBailout` ×1 —
`:149`, `cityRatingsChangeFavor` ×8 — `:154,168,236,395,397,399,404,406`,
`cityRatingsLimitFavor` ×1 — `:183`), `city/Military.kt`
(`cityRatingsChangeFavor` ×4 в `fightDistantBattle` — `:419,423,428,434`),
`building/Destruction.kt:373` (`cityRatingsPeaceBuildingDestroyed`). Имена и
сигнатуры сохраняются — правок не требуют. C-потребители (не портированы) —
14 файлов (см. proposal — Impact).

## Goals / Non-Goals

**Goals:**
- Точный перенос `city/ratings.c` + `city/ratings.h` в один файл
  `city/Ratings.kt` (перепись заглушки): enum `SelectedRating`, 18 публичных
  функций и 9 static-хелперов — в C-порядке;
- дословное сохранение C-логики (C-quirk академии в объяснении культуры,
  комментарий «FIXED: 7+8 interchanged», лимит 12 разрушений, ветка milestone
  с 5 критериями, open-play-ветка) с пометками в KDoc;
- 12 недостающих сценарных заглушек: `scenarioIsOpenPlay`
  (`scenario/Property.kt`) и 11 `scenarioCriteria*` (новый
  `scenario/Criteria.kt`);
- `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реализация `scenario/property.c` (частично) и `scenario/criteria.c` — не
  портированы; `scenarioIsOpenPlay` и 11 criteria-заглушек остаются
  заглушками (последствия — в KDoc);
- Реализация `core/calc.c` и `game/time.c` — не портированы; `calcBound`/
  `calcPercentage`/`calcAdjustWithPercentage`/`gameTimeYear` остаются
  заглушками (последствия — в KDoc модуля);
- Реализация C-потребителей (`game/tick.c`, `window/advisor/ratings.c` и
  др.) — не портированы;
- Правки Kotlin-потребителей существующих заглушек — имена и сигнатуры
  сохраняются.

## Decisions

### D1: `Ratings.kt` — перепись файла-заглушки

`city/Ratings.kt` существует, но все 4 функции помечены **заглушка** в KDoc
(правило задачи 2: «если у kotlin-файла в KDoc написано что это заглушка —
перепиши его»). Файл заменяется целиком: KDoc файла-заголовка → enum →
функции в C-порядке. Альтернатива — дописать недостающие 14 публичных
функций и 9 хелперов к существующим 4: отклонена — C-порядок должен
соблюдаться по всему файлу, а существующий порядок объявлений (исторический,
по потребителям) C-порядку не соответствует; перепись чище и соответствует
скиллу `convert-c-to-kotlin` (один C-модуль — один `.kt`-файл).

### D2: Порядок объявлений — точный C-порядок `ratings.c`

KDoc файла-заголовка → enum `SelectedRating` → объявления в C-порядке
`ratings.c:12–607`: публичные функции и static-хелперы перемешаны в C-порядке
— `updateCultureExplanation`/`hasMadeMoney`/`updateProsperityExplanation`/
`updatePeaceExplanation` между `cityRatingsLimitFavor` и
`cityRatingsUpdateFavorExplanation`, `updateCultureRating`/
`updateProsperityRating`/`calculateMaxProsperity`/`updatePeaceRating`/
`updateFavorRating` между `cityRatingsUpdateExplanations` и
`cityRatingsUpdate`. Порядок `.h` совпадает с порядком публичных функций
`.c` — расхождений нет. Static-хелперы — `private fun` (прецедент — change
050: `recalculatePopulation` и др. в `Population.kt`).

### D3: Состояние модуля — только `cityData.ratings`, без `private object`

C-модуль не объявляет ни static-полей, ни static-struct: все чтения/записи
идут через глобальный `city_data.ratings` (подструктура —
`city/DataPrivate.kt:888`). Порт обращается к тем же полям
`cityData.ratings.*` напрямую; `private object` не создаётся (правило
module-conventions: `private object` — только для C-`static`-состояния
модуля). Единственная static-сущность модуля — enum из `.h` (D4).

### D4: Enum `SelectedRating(val value: Int)` + `fromValue`

`selected_rating` (`ratings.h:6–12`) → `enum class SelectedRating(val value:
Int)` с `NONE(0)`, `CULTURE(1)`, `PROSPERITY(2)`, `PEACE(3)`, `FAVOR(4)` и
`fromValue(value)` (правило скилла: `enum` → `enum class X(val value: Int)` +
`fromValue`; прецедент — `BuildingState` в `building/BuildingState.kt:47`).
Поле `CityDataRatings.selected` — `Int` (порт `data_private.h`):
`cityRatingSelected()` возвращает `SelectedRating.fromValue(selected)`,
`cityRatingSelect(rating)` пишет `selected = rating.value`; switch в
`cityRatingSelectedExplanation` — по `rating.value` (или `when` по enum после
`fromValue`). Kotlin-потребителей `cityRatingSelected`/`cityRatingSelect`
пока нет (UI не портирован) — сигнатуры свободны.

### D5: `scenarioIsOpenPlay` — заглушка в `scenario/Property.kt`

`scenario_is_open_play()` — `scenario/property.h:42` (владелец —
`scenario/property.c`, который в Kotlin портирован частично как
`scenario/Property.kt`: там же `scenarioIsTutorial1/2`,
`scenarioPropertyStartYear`). → `fun scenarioIsOpenPlay(): Int = 0` рядом с
`scenarioIsTutorial1`/`scenarioIsTutorial2` (прецедент — change 041:
`scenarioCampaignRank` в `scenario/Property.kt`). KDoc: точный перенос
(`scenario/property.c:91–94` — `scenario.is_open_play`), слово **заглушка**,
последствие: open-play-ветка `updateFavorRating` не берётся (всегда штатный
сценарий).

### D6: 11 `scenarioCriteria*` — новый файл `scenario/Criteria.kt`

Функции объявлены в `scenario/criteria.h:6–27` (владелец —
`scenario/criteria.c`); в Kotlin файла нет → новый `scenario/Criteria.kt` с
11 заглушками (возврат 0): `scenarioCriteriaPopulationEnabled()`,
`scenarioCriteriaPopulation()`, `scenarioCriteriaCultureEnabled()`,
`scenarioCriteriaCulture()`, `scenarioCriteriaProsperityEnabled()`,
`scenarioCriteriaProsperity()`, `scenarioCriteriaPeaceEnabled()`,
`scenarioCriteriaPeace()`, `scenarioCriteriaFavorEnabled()`,
`scenarioCriteriaFavor()`, `scenarioCriteriaMilestoneYear(percentage: Int)`.
Правило «один C-модуль — один `.kt`-файл» (прецедент — change 046:
`core/Lang.kt`, `window/MessageDialog.kt`; change 041: `city/Trade.kt`,
`game/Settings.kt`). KDoc каждой: C-имя, владелец (`criteria.h`/`criteria.c`),
**заглушка**, последствие. Ключевое последствие (в KDoc файла-заголовка и
модуля): `scenarioCriteriaMilestoneYear(25) == 0 == gameTimeYear()` — ветка
milestone в `updateFavorRating` срабатывает каждый год; все 5
`*Enabled()` = 0 → `bonus = 1` → `favor += 5` ежегодно до переноса
`scenario/criteria.c`.

### D7: C-логика — дословно с пометками в KDoc

1. **`cityRatingsPeaceBuildingDestroyed`** (`ratings.c:67–87`): switch по
   `BuildingType` — 9 исключаемых типов (`HOUSE_SMALL_TENT`,
   `HOUSE_LARGE_TENT`, `PREFECTURE`, `ENGINEERS_POST`, `WELL`, `FORT`,
   `FORT_GROUND`, `GATEHOUSE`, `TOWER`) — `when` с тривиальными ветками;
   `coerceAtMost(12)` для счётчика;
2. **`updateCultureExplanation`** (`:123–151`): C-quirk — ветка академии
   (`:146–149`) проверяет `pctAcademy < minPercentage`, но НЕ присваивает
   `minPercentage` (в отличие от остальных четырёх) — переносится дословно,
   пометка в KDoc;
3. **`updateProsperityExplanation`** (`:159–226`): порядок накопления
   `change` (безработица → прибыль → еда → зарплата → имущество → дань →
   иподром) и порядок ветвей выбора `reason` (0–9) сохраняются дословно;
   `avgWage = wageRatePaidLastYear / 12` — C-деление;
4. **`updatePeaceExplanation`** (`:228–253`): C-комментарий «FIXED: 7+8
   interchanged» сохраняется в KDoc (имперские солдаты → 8, враги → 7);
5. **`cityRatingsUpdateFavorExplanation`** (`:255–296`): `salaryDelta` при
   `playerRank != 0` → штраф `salaryDelta + 1`, иначе `salaryDelta`; 13
   веток кода объяснения — в том же порядке;
6. **`updateCultureRating`** (`:306–396`): пять блоков — пороги
   `>= 100` / `> 85` / `> 70` / `> 50` / `> 30` / else (строгое `>` после
   `>=` — C-порядок границ сохраняется);
7. **`calculateMaxProsperity`** (`:449–465`): цикл `1 until MAX_BUILDINGS`
   (C `i = 1; i < MAX_BUILDINGS`), условие `b.state != 0 && b.houseSize != 0`
   (C `b->state && b->house_size`), среднее `points / houses` — C-деление;
8. **`updateFavorRating`** (`:497–596`): open-play-ветка — ранний `return`;
   `monthsSinceGift++` до годовой ветки; штраф дани — три ступени
   `<= 1` / `<= 2` / иначе (−3/−5/−8); milestone — `when` по
   `scenarioCriteriaMilestoneYear(25/50/75) == gameTimeYear()`, 5 критериев
   через `calcAdjustWithPercentage` (заглушка — тождество); `favorChange` —
   сравнение с `favorLastYear` до его сохранения;
9. **`cityRatingsUpdate`** (`:598–607`): порядок вызовов — culture → favor →
   max-prosperity → (годовое: prosperity → peace).

### D8: `Int` везде

Все C `int` → `Int` (правило «`Int` везде», type-mapping): параметры,
возвраты, счётчики. `isYearlyUpdate: Int` (C `int is_yearly_update`) —
сравнение `!= 0` по месту вызова; Kotlin-потребители вызывают те же
сигнатуры, что и заглушки (`cityRatingsChangeFavor(amount: Int)` и др.) —
правок чужих файлов не требуется. Исключение 1 — enum `SelectedRating` (D4):
`cityRatingSelected()`/`cityRatingSelect()` работают с ним, поле `selected` —
`Int` через `value`. Исключение 2 — `hasMadeMoney(): Boolean` (C `static int
has_made_money` — условие «деньги заработаны»): private-хелпер без
Kotlin-потребителей, прецедент — `cityMilitaryHasLegionaryLegions(): Boolean`
в `city/Military.kt:70` (change 048).

### D9: Маркер `original/src/city/ratings.done`

Создаётся пустой файл после зелёной компиляции (правило задачи 8) —
единственная правка в оригинальных исходниках (правило «что не нужно делать»
2). Предварительная проверка (правило 3): если маркер уже существует —
прервать работу и сообщить (проверяется в таске 1.1 до начала работ).

## Risks / Trade-offs

- [Дословность логики (D7)] → риск «причесать» C-quirk академии, пороги
  `>= 100`/`> 85` или порядок ветвей `reason` до «красивого» Kotlin;
  переносится дословно (те же границы, тот же порядок ветвей), quirk — в
  KDoc.
- [Заглушка `scenarioCriteriaMilestoneYear` + `gameTimeYear` (D6)] → обе
  возвращают 0 → ветка milestone срабатывает ежегодно (`favor += 5`);
  последствие зафиксировано в KDoc модуля и `Criteria.kt` (прецедент —
  change 050: вырожденная послойная перепись).
- [Заглушка `calcPercentage` (возвращает 0)] → `pctTents`/`pctVillas` всегда
  0 → ветки имущества в процветании не срабатывают до переноса `core/calc.c`;
  последствие — в KDoc модуля (прецедент — change 035).
- [Enum `SelectedRating` vs `Int`-поле (D4)] → риск рассинхрона
  `fromValue`/`value`; единственные точки — `cityRatingSelected`/
  `cityRatingSelect`/`cityRatingSelectedExplanation`, потребителей пока нет.
- [Откат] → тривиален: `git checkout` переписанного `city/Ratings.kt` +
  удаление маркера `original/src/city/ratings.done` + удаление
  `scenarioIsOpenPlay` из `scenario/Property.kt` и файла
  `scenario/Criteria.kt`.

## Migration Plan

1. Предварительные проверки: маркер `original/src/city/ratings.done`
   отсутствует; состояние `city/Ratings.kt` зафиксировано (4 функции-
   заглушки — стратегия «переписать», D1).
2. Проверка зависимостей (read-only): `cityData`/`CityDataRatings` —
   `city/DataPrivate.kt:1777,888`; `religionCoverage` — `:1006`;
   `cityCultureCoverage*` — `city/Culture.kt:84,144,152,160`;
   `CityDataFinance`/`FinanceOverview` — `:405,417,441,444` +
   `city/Finance.kt:57`; `CityDataLabor` — `:712,703`; `foodTypesEaten` —
   `:1244`; `CityDataPopulation` — `:581,647,653`; `hippodromeShows` —
   `:1086`; `lowMoodCause` — `:831`; `CityDataFigure` — `:183,186,189`;
   `CityDataEmperor` — `:234,237,246,249`; `buildingGet`/`MAX_BUILDINGS` —
   `building/Building.kt:678,60`; `modelGetHouse`/`ModelHouse.prosperity` —
   `building/Model.kt:383,123`; `BuildingType` — `building/Type.kt`;
   заглушки `core/Calc.kt:134,16,156`, `game/Time.kt:66`,
   `scenario/Property.kt:60,220,238`. Недостающие: `scenarioIsOpenPlay` (D5)
   и 11 `scenarioCriteria*` (D6). Список `#include` `ratings.c` (7
   заголовков) сверен с фактическими зависимостями.
3. `scenario/Property.kt`: заглушка `scenarioIsOpenPlay()` (D5).
4. `scenario/Criteria.kt`: новый файл, 11 заглушек (D6).
5. `city/Ratings.kt`: полная перепись `ratings.c` + `ratings.h` (D1–D8) —
   по таскам: enum → функции в C-порядке (правило «> 500 строк» — отдельные
   таски на каждую функцию).
6. `mvn compile` до зелёной сборки.
7. Маркер `original/src/city/ratings.done` (D9).
8. После выполнения — архивация change (`openspec archive`).

Откат: `git checkout city/Ratings.kt` + удаление маркера
`original/src/city/ratings.done` + удаление `scenarioIsOpenPlay`/
`scenario/Criteria.kt`.

## Open Questions

Нет.