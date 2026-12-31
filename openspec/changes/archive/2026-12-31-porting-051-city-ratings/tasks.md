# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция. `ratings.c` — 607 строк (> 500),
поэтому конвертация разбита на отдельные таски: enum и каждая функция
(правило задачи 3 из `.agents/tasks/city_ratings.md`).

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/ratings.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Ratings.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация:
  чтение KDoc файла выполнено, состояние зафиксировано (ожидаемо: файл
  существует, все 4 функции помечены **заглушка** — стратегия «переписать»,
  D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): `cityData` — `city/DataPrivate.kt:1777`; подструктура
  `cityData.ratings` — тип `CityDataRatings` — `:888` (22 поля +
  `CulturePoints`); используемые модулем поля: `culture`, `prosperity`,
  `peace`, `favor`, `culturePoints` (`theater`/`religion`/`school`/`library`/
  `academy`), `prosperityTreasuryLastYear`, `prosperityMax`,
  `peaceDestroyedBuildings`, `peaceYearsOfPeace`, `peaceNumCriminals`,
  `peaceNumRioters`, `peaceRiotCause`, `favorSalaryPenalty`,
  `favorMilestonePenalty`, `favorIgnoredRequestPenalty`, `favorLastYear`,
  `favorChange`, `selected`, `cultureExplanation`, `prosperityExplanation`,
  `peaceExplanation`, `favorExplanation`; `cityData.culture.religionCoverage`
  — `:1006`; `cityCultureCoverageTheater`/`School`/`Library`/`Academy` —
  `city/Culture.kt:84,144,152,160`; `cityData.finance` — `:1713` (`treasury`
  `:405`, `lastYear` `:417` + `FinanceOverview.expenses.construction` —
  `city/Finance.kt:57`, `tributeNotPaidLastYear` `:441`,
  `tributeNotPaidTotalYears` `:444`, `wageRatePaidLastYear` `:401`);
  `cityData.labor` — `:1722` (`wagesRome` `:712`, `unemploymentPercentage`
  `:703`); `cityData.resource.foodTypesEaten` — `:1244`;
  `cityData.population` — `:1719` (`population` `:581`,
  `peopleInTentsShacks` `:647`, `peopleInVillasPalaces` `:653`);
  `cityData.entertainment.hippodromeShows` — `:1086`;
  `cityData.sentiment.lowMoodCause` — `:831`; `cityData.figure` — `:1698`
  (`enemies` `:183`, `imperialSoldiers` `:186`, `rioters` `:189`);
  `cityData.emperor` — `:1704` (`monthsSinceGift` `:234`,
  `giftOverdosePenalty` `:237`, `playerRank` `:246`, `salaryRank` `:249`);
  `buildingGet`/`MAX_BUILDINGS` — `building/Building.kt:678,60`; поля
  `Building.state`/`houseSize`/`subtypeHouseLevel` — `:92,107,128`;
  `modelGetHouse`/`ModelHouse.prosperity` — `building/Model.kt:383,123`;
  enum `BuildingType` — `building/Type.kt` (9 исключаемых типов:
  `HOUSE_SMALL_TENT` `:74`, `HOUSE_LARGE_TENT` `:77`, `FORT_GROUND` `:206`,
  `PREFECTURE` `:209`, `FORT` `:215`, `GATEHOUSE` `:218`, `TOWER` `:221`,
  `ENGINEERS_POST` `:287`, `WELL` `:320`); заглушки `calcBound`/
  `calcPercentage`/`calcAdjustWithPercentage` — `core/Calc.kt:134,16,156`,
  `gameTimeYear` — `game/Time.kt:66`, `scenarioPropertyStartYear`/
  `scenarioIsTutorial1`/`scenarioIsTutorial2` — `scenario/Property.kt:60,220,
  238` (вызываются как есть). Недостающие: `scenarioIsOpenPlay` (D5) и 11
  `scenarioCriteria*` (D6). Список `#include` `ratings.c` (`ratings.h`,
  `building/building.h`, `building/model.h`, `city/culture.h`,
  `city/data_private.h`, `core/calc.h`, `game/time.h`, `scenario/criteria.h`,
  `scenario/property.h`) сверен с фактическими зависимостями. Верификация:
  каждая зависимость найдена в своём файле-владельце (имя и строка
  зафиксированы); поиск по `src/main/kotlin` подтверждает отсутствие
  дополнительных внешних обращений у `ratings.c`.
- [x] 2.2 Добавить в `scenario/Property.kt` **заглушку**
  `scenarioIsOpenPlay(): Int` (возвращает 0) рядом с `scenarioIsTutorial1`/
  `scenarioIsTutorial2` (D5): KDoc — точный перенос (`scenario/property.c:
  91–94` — `return scenario.is_open_play`; `scenario/property.h:42`), слово
  **заглушка**, последствие (open-play-ветка `updateFavorRating` не берётся
  — всегда штатный сценарий до переноса `scenario/property.c`). Верификация:
  функция объявлена в `scenario/Property.kt`, KDoc содержит **заглушка** и
  C-имя; других правок файла нет.
- [x] 2.3 Создать `scenario/Criteria.kt` (новый файл) с 11 **заглушками**
  (все возвращают 0; D6): `scenarioCriteriaPopulationEnabled()`,
  `scenarioCriteriaPopulation()`, `scenarioCriteriaCultureEnabled()`,
  `scenarioCriteriaCulture()`, `scenarioCriteriaProsperityEnabled()`,
  `scenarioCriteriaProsperity()`, `scenarioCriteriaPeaceEnabled()`,
  `scenarioCriteriaPeace()`, `scenarioCriteriaFavorEnabled()`,
  `scenarioCriteriaFavor()`, `scenarioCriteriaMilestoneYear(percentage: Int)`
  — в C-порядке `scenario/criteria.h:6–27`. KDoc каждой: C-имя, владелец
  (`scenario/criteria.h`, реализация `scenario/criteria.c`), слово
  **заглушка**, последствие; KDoc файла-заголовка — общее последствие:
  `scenarioCriteriaMilestoneYear(25) == 0 == gameTimeYear()` → ветка
  milestone в `updateFavorRating` срабатывает ежегодно, все 5 `*Enabled()` =
  0 → `bonus = 1` → `favor += 5` ежегодно до переноса `scenario/criteria.c`.
  Верификация: файл создан, 11 функций объявлены, KDoc содержит
  **заглушка**; других файлов таски нет.

## 3. Конвертация

Таски 3.1–3.28 переписывают `src/main/kotlin/com/bsl90/exp/julius/city/
Ratings.kt` по скиллу `convert-c-to-kotlin` (D1, D2): таска 3.1 создаёт файл
(KDoc-заголовок + enum), таски 3.2–3.28 добавляют по одной функции в C-порядке
`ratings.c:12–607` (D7 — дословная C-логика с пометками в KDoc; D8 — `Int`
везде; состояние — только через `cityData.ratings`, D3). KDoc на русском у
каждой функции (C-имя, `@param`/`@return`, расхождения с C — в KDoc).

- [x] 3.1 Создать файл: KDoc-заголовка (каким C-модулям соответствует —
  `city/ratings.c` + `city/ratings.h`) и enum `SelectedRating(val value: Int)`
  + `fromValue` — порт `selected_rating` (`ratings.h:6–12`): `NONE(0)`,
  `CULTURE(1)`, `PROSPERITY(2)`, `PEACE(3)`, `FAVOR(4)` (D4; прецедент —
  `BuildingState`). Верификация: файл создан, enum содержит 5 значений с
  KDoc; других объявлений нет.
- [x] 3.2 `cityRatingCulture()` — порт `ratings.c:12–15` (чтение
  `cityData.ratings.culture`). Верификация: функция добавлена после enum,
  KDoc с C-именем.
- [x] 3.3 `cityRatingProsperity()` — порт `ratings.c:17–20`. Верификация:
  функция добавлена в C-порядке, KDoc с C-именем.
- [x] 3.4 `cityRatingPeace()` — порт `ratings.c:22–25`. Верификация: функция
  добавлена в C-порядке, KDoc с C-именем.
- [x] 3.5 `cityRatingFavor()` — порт `ratings.c:27–30`. Верификация: функция
  добавлена в C-порядке, KDoc с C-именем.
- [x] 3.6 `cityRatingSelected(): SelectedRating` — порт `ratings.c:32–35`
  (`SelectedRating.fromValue(cityData.ratings.selected)`, D4). Верификация:
  функция добавлена в C-порядке, KDoc с C-именем.
- [x] 3.7 `cityRatingSelect(rating: SelectedRating)` — порт `ratings.c:37–40`
  (запись `selected = rating.value`, D4). Верификация: функция добавлена в
  C-порядке, KDoc с C-именем и `@param`.
- [x] 3.8 `cityRatingSelectedExplanation(): Int` — порт `ratings.c:42–56`
  (switch по выбранному рейтингу: `cultureExplanation`/`prosperityExplanation`/
  `peaceExplanation`/`favorExplanation`, по умолчанию 0). Верификация:
  функция добавлена в C-порядке, KDoc с C-именем и `@return`.
- [x] 3.9 `cityRatingsReduceProsperityAfterBailout()` — порт `ratings.c:58–65`
  (`prosperity -= 3` с ограничением снизу 0, `prosperityExplanation = 8`).
  Верификация: функция добавлена в C-порядке, KDoc с C-именем.
- [x] 3.10 `cityRatingsPeaceBuildingDestroyed(type: BuildingType)` — порт
  `ratings.c:67–87` (switch по 9 исключаемым типам — `when`; остальные —
  `peaceDestroyedBuildings++` с лимитом 12, D7.1). Верификация: функция
  добавлена в C-порядке, KDoc с C-именем и `@param`; все 9 типов в
  исключающих ветках.
- [x] 3.11 `cityRatingsPeaceRecordCriminal()` — порт `ratings.c:89–92`
  (`peaceNumCriminals++`). Верификация: функция добавлена в C-порядке, KDoc
  с C-именем.
- [x] 3.12 `cityRatingsPeaceRecordRioter()` — порт `ratings.c:94–98`
  (`peaceNumRioters++`, `peaceRiotCause = cityData.sentiment.lowMoodCause`).
  Верификация: функция добавлена в C-порядке, KDoc с C-именем.
- [x] 3.13 `cityRatingsChangeFavor(amount: Int)` — порт `ratings.c:100–103`
  (`favor = calcBound(favor + amount, 0, 100)`). Верификация: функция
  добавлена в C-порядке, KDoc с C-именем и `@param`.
- [x] 3.14 `cityRatingsResetFavorEmperorChange()` — порт `ratings.c:105–108`
  (`favor = 50`). Верификация: функция добавлена в C-порядке, KDoc с C-именем.
- [x] 3.15 `cityRatingsReduceFavorMissedRequest(penalty: Int)` — порт
  `ratings.c:110–114` (`cityRatingsChangeFavor(-penalty)` +
  `favorIgnoredRequestPenalty = penalty`). Верификация: функция добавлена в
  C-порядке, KDoc с C-именем и `@param`.
- [x] 3.16 `cityRatingsLimitFavor(maxFavor: Int)` — порт `ratings.c:116–121`
  (ограничение `favor` сверху). Верификация: функция добавлена в C-порядке,
  KDoc с C-именем и `@param`.
- [x] 3.17 `private fun updateCultureExplanation()` — порт `ratings.c:123–151`
  (минимальное покрытие → `cultureExplanation`; C-quirk: академия выставляет
  `reason = 3`, но не обновляет `minPercentage` — дословно, пометка в KDoc,
  D7.2). Верификация: функция добавлена в C-порядке (между
  `cityRatingsLimitFavor` и `cityRatingsUpdateFavorExplanation`), KDoc с
  C-именем и пометкой quirk.
- [x] 3.18 `private fun hasMadeMoney(): Boolean` — порт `ratings.c:153–157`
  (`lastYear.expenses.construction + treasury > prosperityTreasuryLastYear`).
  Верификация: функция добавлена в C-порядке, KDoc с C-именем и `@return`.
- [x] 3.19 `private fun updateProsperityExplanation()` — порт `ratings.c:159–226`
  (накопление `change`: безработица ±1, прибыль +5/убыток −1, еда +1,
  зарплата ±1, `%` шалашей > 30 → −1, `%` вилл > 10 → +1, дань −1, иподром
  +1; `avgWage = wageRatePaidLastYear / 12`; выбор `reason` 0–9 в C-порядке
  ветвей, D7.3). Верификация: функция добавлена в C-порядке, KDoc с C-именем;
  порядок ветвей `reason` совпадает с C.
- [x] 3.20 `private fun updatePeaceExplanation()` — порт `ratings.c:228–253`
  (имперские солдаты → 8, враги → 7, бунтовщики → 6, иначе пороги мира
  10/30/60/90/100 → 0–5; C-комментарий «FIXED: 7+8 interchanged» — в KDoc,
  D7.4). Верификация: функция добавлена в C-порядке, KDoc с C-именем и
  пометкой комментария.
- [x] 3.21 `cityRatingsUpdateFavorExplanation()` — порт `ratings.c:255–296`
  (`salaryDelta` при `playerRank != 0` → штраф `salaryDelta + 1`, иначе
  `salaryDelta`; 13 веток кода объяснения в C-порядке). Верификация: функция
  добавлена в C-порядке, KDoc с C-именем.
- [x] 3.22 `cityRatingsUpdateExplanations()` — порт `ratings.c:298–304`
  (последовательный вызов `updateCultureExplanation`,
  `updateProsperityExplanation`, `updatePeaceExplanation`,
  `cityRatingsUpdateFavorExplanation`). Верификация: функция добавлена в
  C-порядке, KDoc с C-именем.
- [x] 3.23 `private fun updateCultureRating()` — порт `ratings.c:306–396`
  (сброс `culture`/`cultureExplanation`, ранний выход при `population <= 0`,
  пять блоков покрытия с порогами `>= 100` / `> 85` / `> 70` / `> 50` /
  `> 30` / else — очки в `culturePoints` (театр 25/18/12/8/3, религия
  30/22/14/9/3, школа 15/10/6/4/1, академия 10/7/4/2/1, библиотека
  20/14/8/4/2), сумма в `culture` + `calcBound(0, 100)` +
  `updateCultureExplanation()`, D7.6). Верификация: функция добавлена в
  C-порядке, KDoc с C-именем; все 5 блоков с порогами.
- [x] 3.24 `private fun updateProsperityRating()` — порт `ratings.c:398–447`
  (тот же набор `change`, что и в 3.19, + сохранение
  `prosperityTreasuryLastYear = treasury`, ограничение `prosperityMax` и
  `calcBound(0, 100)`, вызов `updateProsperityExplanation()`). Верификация:
  функция добавлена в C-порядке, KDoc с C-именем.
- [x] 3.25 `private fun calculateMaxProsperity()` — порт `ratings.c:449–465`
  (цикл `1 until MAX_BUILDINGS`, занятые дома `state != 0 && houseSize != 0`
  — средний `modelGetHouse(subtypeHouseLevel).prosperity`; 0 при отсутствии
  домов, D7.7). Верификация: функция добавлена в C-порядке, KDoc с C-именем.
- [x] 3.26 `private fun updatePeaceRating()` — порт `ratings.c:467–495`
  (+2 при `peaceYearsOfPeace < 2`, иначе +5; −1 преступник, −5 бунтовщики,
  −разрушения; сброс `peaceYearsOfPeace` при бунтовщиках/разрушениях, иначе
  +1; обнуление счётчиков; `calcBound(0, 100)`;
  `updatePeaceExplanation()`). Верификация: функция добавлена в C-порядке,
  KDoc с C-именем.
- [x] 3.27 `private fun updateFavorRating(isYearlyUpdate: Int)` — порт
  `ratings.c:497–596` (open-play-ветка — ранний `return`; `monthsSinceGift++`
  с сбросом `giftOverdosePenalty` при ≥ 12; годовая ветка: сброс трёх
  штрафов, −2 (кроме `scenarioIsTutorial1`/`2`), штраф дани −3/−5/−8 по
  ступеням `<= 1`/`<= 2`/иначе, жалованье по `salaryDelta`, milestone
  (`scenarioCriteriaMilestoneYear(25/50/75) == gameTimeYear()` + 5 критериев
  через `calcAdjustWithPercentage`: бонус +5 или −2 и
  `favorMilestonePenalty = 2`), `favorChange` 0/1/2 и сохранение
  `favorLastYear`; в конце `calcBound(0, 100)` +
  `cityRatingsUpdateFavorExplanation()`, D7.8). Верификация: функция
  добавлена в C-порядке, KDoc с C-именем и `@param`; последствие заглушек
  (D6) зафиксировано в KDoc.
- [x] 3.28 `cityRatingsUpdate(isYearlyUpdate: Int)` — порт `ratings.c:598–607`
  (`updateCultureRating()` → `updateFavorRating(isYearlyUpdate)` →
  `calculateMaxProsperity()` → при годовом: `updateProsperityRating()` +
  `updatePeaceRating()`, D7.9). Верификация: функция добавлена в конец файла;
  файл содержит все 18 публичных функций и 9 `private`-хелперов в C-порядке;
  ни одной пометки **заглушка** в KDoc функций модуля; структура соответствует
  спеке `porting-051-city-ratings`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `city/Ratings.kt`, `scenario/Property.kt`,
  `scenario/Criteria.kt`); при ошибках — исправить и повторить до зелёной
  сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/ratings.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.