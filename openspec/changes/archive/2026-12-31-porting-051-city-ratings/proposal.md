# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/ratings.c` (+ `city/ratings.h`) — рейтинги города:
культура, процветание, мир и милость императора. 607 строк C-кода + 45 строк
заголовка: enum `selected_rating` (5 значений), 18 публичных функций и
9 static-хелперов (объяснения рейтингов, поштучный учёт преступников/
бунтовщиков/разрушенных зданий, изменение милости, годовые пересчёты всех
четырёх рейтингов с учётом дани, жалованья, вех и сценарных критериев).
Всё состояние живёт в `city_data.ratings` — подструктура `CityDataRatings`
(22 поля + вложенная `CulturePoints`) уже портирована целиком (change 034).

Kotlin-файл `city/Ratings.kt` **существует, но целиком состоит из заглушек** —
4 функции помечены **заглушка** в KDoc (создан по мере появления
потребителей: `city/emperor.c`, `city/military.c`, `building/destruction.c`).
По правилу задачи 2 — файл **переписывается** полным переносом. Маркера
`original/src/city/ratings.done` нет.

Из зависимостей модуля во Kotlin не хватает 12 сценарных функций:
`scenario_is_open_play` (`scenario/property.h:42`) и 11 функций
`scenario_criteria_*` (`scenario/criteria.h:6–27` — milestone-year и
enabled/goal-пары для population/culture/prosperity/peace/favor). Все
добавляются как заглушки (правило задачи 4): `scenarioIsOpenPlay` — в
существующий `scenario/Property.kt`, 11 criteria-функций — в новый файл
`scenario/Criteria.kt` (прецедент — change 046: новый файл под заглушки
одного C-модуля).

## What Changes

- `src/main/kotlin/com/bsl90/exp/julius/city/Ratings.kt` — **перепись**
  (файл-заглушка → полный перенос) `city/ratings.c` + `city/ratings.h`
  по скиллу `convert-c-to-kotlin`:
  - enum `selected_rating` (`ratings.h:6–12`) → `enum class SelectedRating
    (val value: Int)` + `fromValue` (прецедент — `BuildingState`);
  - 18 публичных top-level `fun` в C-порядке `ratings.c:12–598`
    (`cityRatingCulture`, `cityRatingProsperity`, `cityRatingPeace`,
    `cityRatingFavor`, `cityRatingSelected`, `cityRatingSelect`,
    `cityRatingSelectedExplanation`, `cityRatingsReduceProsperityAfterBailout`,
    `cityRatingsPeaceBuildingDestroyed`, `cityRatingsPeaceRecordCriminal`,
    `cityRatingsPeaceRecordRioter`, `cityRatingsChangeFavor`,
    `cityRatingsResetFavorEmperorChange`, `cityRatingsReduceFavorMissedRequest`,
    `cityRatingsLimitFavor`, `cityRatingsUpdateFavorExplanation`,
    `cityRatingsUpdateExplanations`, `cityRatingsUpdate`);
  - 9 static-хелперов → `private fun` на своих местах в C-порядке
    (`updateCultureExplanation`, `hasMadeMoney`, `updateProsperityExplanation`,
    `updatePeaceExplanation`, `updateCultureRating`, `updateProsperityRating`,
    `calculateMaxProsperity`, `updatePeaceRating`, `updateFavorRating`);
  - C-логика переносится дословно с пометками в KDoc: switch по типу здания в
    `cityRatingsPeaceBuildingDestroyed` (9 исключаемых типов, лимит 12),
    C-quirk `updateCultureExplanation` (академия выставляет `reason = 3`,
    но не обновляет `minPercentage`), C-комментарий «FIXED: 7+8
    interchanged» в `updatePeaceExplanation`, ветка milestone в
    `updateFavorRating` (25/50/75% + 5 сценарных критериев), open-play-ветка
    (`favor = 50`, возврат);
  - KDoc на русском у каждой функции, enum и значения.
- `src/main/kotlin/com/bsl90/exp/julius/scenario/Property.kt` — добавление
  **заглушки** `scenarioIsOpenPlay(): Int` (возвращает 0; C-реализация
  `scenario/property.c:91–94` читает `scenario.is_open_play`).
- `src/main/kotlin/com/bsl90/exp/julius/scenario/Criteria.kt` — **новый
  файл** с 11 **заглушками** (все возвращают 0):
  `scenarioCriteriaPopulationEnabled`/`scenarioCriteriaPopulation`,
  `scenarioCriteriaCultureEnabled`/`scenarioCriteriaCulture`,
  `scenarioCriteriaProsperityEnabled`/`scenarioCriteriaProsperity`,
  `scenarioCriteriaPeaceEnabled`/`scenarioCriteriaPeace`,
  `scenarioCriteriaFavorEnabled`/`scenarioCriteriaFavor`,
  `scenarioCriteriaMilestoneYear(percentage)`.
- Маркер `original/src/city/ratings.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-051-city-ratings`: модуль рейтингов города — геттеры/сеттеры
  четырёх рейтингов (культура, процветание, мир, милость) и выбранного
  рейтинга, объяснения рейтингов (коды причин), учёт преступников/бунтовщиков/
  разрушенных зданий для рейтинга мира, изменение и ограничение милости
  (подарки, долги, проигнорированные запросы), годовые пересчёты всех
  четырёх рейтингов с учётом сценарных критериев и вех.

### Modified Capabilities

Нет — зависимости модуля уже существуют и не меняются: `cityData`/
`CityDataRatings` (`city/DataPrivate.kt:1777,888`, change 034) со всеми 22
полями + `CulturePoints`, `CityDataCulture.religionCoverage` (`:1006`),
`cityCultureCoverageTheater`/`School`/`Library`/`Academy`
(`city/Culture.kt:84,144,152,160`), `CityDataFinance` (`:405,417,441,444`) +
`FinanceOverview.expenses.construction` (`city/Finance.kt:57`),
`CityDataLabor.wagesRome`/`unemploymentPercentage` (`:712,703`),
`CityDataResource.foodTypesEaten` (`:1244`), `CityDataPopulation`
(`:581,647,653`), `CityDataEntertainment.hippodromeShows` (`:1086`),
`CityDataSentiment.lowMoodCause` (`:831`), `CityDataFigure` (`:183,186,189`),
`CityDataEmperor` (`:234,237,246,249`), `buildingGet`/`MAX_BUILDINGS`
(`building/Building.kt:678,60`), `modelGetHouse`/`ModelHouse.prosperity`
(`building/Model.kt:383,123`), enum `BuildingType` (`building/Type.kt`);
существующие заглушки `calcBound`/`calcPercentage`/`calcAdjustWithPercentage`
(`core/Calc.kt:134,16,156`), `gameTimeYear` (`game/Time.kt:66`),
`scenarioPropertyStartYear`/`scenarioIsTutorial1`/`scenarioIsTutorial2`
(`scenario/Property.kt:60,220,238`) — вызываются как есть. Двенадцать
недостающих сценарных функций — вводимые сущности этого change-а, а не правки
требований существующих спек.

## Impact

- **Новый код:** перепись `city/Ratings.kt` (1 enum + 18 публичных функций +
  9 `private`-хелперов).
- **Заглушки зависимостей:** `scenarioIsOpenPlay` в `scenario/Property.kt`
  (добавление в существующий файл) и 11 criteria-заглушек в новом
  `scenario/Criteria.kt`. Обе — возвращают 0; последствие: в
  `updateFavorRating` open-play-ветка не берётся, все 5 сценарных критериев
  «выключены» (bonus всегда 1 при сработавшей вехе), а из-за того что обе
  заглушки (`scenarioCriteriaMilestoneYear` и `gameTimeYear`) возвращают 0,
  ветка milestone срабатывает каждый год (`milestone_pct = 25`) —
  последствие зафиксировано в KDoc.
- **Kotlin-потребители:** 13 существующих вызовов заглушек из 3 файлов —
  `city/Emperor.kt` (`cityRatingsReduceProsperityAfterBailout` ×1,
  `cityRatingsChangeFavor` ×8, `cityRatingsLimitFavor` ×1),
  `city/Military.kt` (`cityRatingsChangeFavor` ×4 в `fightDistantBattle`),
  `building/Destruction.kt:373` (`cityRatingsPeaceBuildingDestroyed`).
  Имена и сигнатуры сохраняются — правок не требуют.
- **Оригинальные исходники:** только маркер `original/src/city/ratings.done`.
- **C-потребители (не портированы):** 14 файлов — `city/emperor.c`,
  `city/military.c`, `building/destruction.c`, `figuretype/crime.c`,
  `scenario/request.c`, `game/tick.c`, `window/advisor/ratings.c`,
  `window/advisor/imperial.c`, `window/advisors.c`, `window/mission_end.c`,
  `window/set_salary.c`, `widget/sidebar/extra.c`,
  `widget/city_without_overlay.c`, `graphics/tooltip.c` — имена функций
  сохраняются, правок не требуют.