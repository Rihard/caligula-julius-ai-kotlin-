# building-industry Specification

## Purpose

Порт модуля `building/industry.c` (+ `industry.h`) на Kotlin: производство
ферм и мастерских — суточный прирост прогресса производства с благословением
и проклятием, проверка и запуск нового производства с расходом сырья,
благословение/проклятие всех ферм, приём сырья мастерской и подбор ближайшей
доступной мастерской под сырьё по дорожной сети.

## Requirements

### Requirement: Проверки типа здания

Модуль SHALL предоставлять две проверки типа здания по числовому диапазону
C-перечисления `building_type`: `buildingIsFarm(type)` — истинно для
`BUILDING_WHEAT_FARM..BUILDING_PIG_FARM` (100–105), `buildingIsWorkshop(type)`
— истинно для `BUILDING_WINE_WORKSHOP..BUILDING_POTTERY_WORKSHOP` (110–114).
Обе проверки MUST быть доступны остальным модулям (в C — публичные функции
`industry.h`).

#### Scenario: Ферма

- **WHEN** тип здания — `WHEAT_FARM`, `VEGETABLE_FARM`, `FRUIT_FARM`,
  `OLIVE_FARM`, `VINES_FARM` или `PIG_FARM`
- **THEN** `buildingIsFarm` возвращает истину, `buildingIsWorkshop` — ложь

#### Scenario: Мастерская

- **WHEN** тип здания — `WINE_WORKSHOP`, `OIL_WORKSHOP`, `WEAPONS_WORKSHOP`,
  `FURNITURE_WORKSHOP` или `POTTERY_WORKSHOP`
- **THEN** `buildingIsWorkshop` возвращает истину, `buildingIsFarm` — ложь

#### Scenario: Прочий тип

- **WHEN** тип здания вне обоих диапазонов (например, `MARBLE_QUARRY`)
- **THEN** обе проверки возвращают ложь

### Requirement: Суточный прирост производства

`buildingIndustryUpdateProduction()` SHALL обойти все здания с идентификаторами
`1..MAX_BUILDINGS − 1` и для каждого здания в состоянии `IN_USE` с ненулевым
`outputResourceId` сбросить `hasRawMaterials`, начислить суточный прогресс с
учётом проклятия, благословения и типа здания, ограничить его сверху
`maxProgress` и обновить изображение угодий фермы.

#### Scenario: Сброс сырья и фильтры пропуска

- **WHEN** здание в состоянии `IN_USE` с ненулевым `outputResourceId`
- **THEN** `hasRawMaterials` сброшен в 0; здание пропускается без начисления
  прогресса, если `housesCovered <= 0` или `numWorkers <= 0`, либо если оно —
  мастерская (`subtype.workshop_type != 0`) без сырья (`loadsStored == 0`)

#### Scenario: Проклятое здание

- **WHEN** у здания `curseDaysLeft > 0`
- **THEN** `curseDaysLeft` уменьшен на 1; благословение не уменьшается и
  прогресс не начисляется

#### Scenario: Начисление прогресса

- **WHEN** у здания `curseDaysLeft == 0`
- **THEN** `blessingDaysLeft` уменьшен на 1 (если > 0), прогресс увеличен на
  `numWorkers` (для `MARBLE_QUARRY` — `numWorkers / 2`, целочисленное
  деление), плюс ещё `numWorkers` при активном благословении
  (`blessingDaysLeft > 0`) и типе «ферма»

#### Scenario: Ограничение прогресса

- **WHEN** прогресс после начисления превысил `maxProgress` (400 для
  мастерской, 200 иначе)
- **THEN** прогресс приравнен к `maxProgress`

#### Scenario: Изображение угодий фермы

- **WHEN** здание — ферма и прошло начисление прогресса
- **THEN** вызван `mapBuildingTilesAddFarm(b.id, b.x, b.y,
  imageGroup(GROUP_BUILDING_FARM_CROPS) + 5 * (outputResourceId − 1), progress)`

### Requirement: Суточный прирост пшеницы

`buildingIndustryUpdateWheatProduction()` SHALL выйти немедленно, если климат
сценария — `CLIMATE_NORTHERN`; иначе обойти здания `1..MAX_BUILDINGS − 1` и
для каждого пшеничной фермы (`WHEAT_FARM`) в состоянии `IN_USE` с ненулевым
`outputResourceId`, `housesCovered > 0`, `numWorkers > 0` и без проклятия
начислить суточный прогресс с ограничением `MAX_PROGRESS_RAW` (200) и
обновить изображение угодий.

#### Scenario: Северный климат

- **WHEN** `scenarioPropertyClimate()` возвращает `CLIMATE_NORTHERN`
- **THEN** функция выходит без обхода зданий

#### Scenario: Пшеничная ферма без проклятия

- **WHEN** климат не северный, здание — `WHEAT_FARM`, прошло все фильтры и
  `curseDaysLeft == 0`
- **THEN** прогресс увеличен на `numWorkers`, плюс ещё `numWorkers` при
  `blessingDaysLeft > 0`, ограничен сверху 200; изображение угодий обновлено

#### Scenario: Проклятая пшеничная ферма

- **WHEN** та же ферма, но `curseDaysLeft > 0`
- **THEN** функция ничего не меняет (проклятие снимается только
  `buildingBlessFarms` или истечением срока в `buildingIndustryUpdateProduction`)

### Requirement: Проверка произведённого ресурса

`buildingIndustryHasProducedResource(b)` SHALL вернуть 1, если
`data.industry.progress >= maxProgress(b)` (400 для мастерской, 200 иначе),
иначе 0. Функция MUST возвращать `Int` (0/1) — сигнатура, совместимая с
существующим вызовом из `spawnFigureIndustry` (`Figure.kt`).

#### Scenario: Прогресс достигнут

- **WHEN** `progress >= maxProgress(b)`
- **THEN** функция возвращает 1

#### Scenario: Прогресс не достигнут

- **WHEN** `progress < maxProgress(b)`
- **THEN** функция возвращает 0

### Requirement: Запуск нового производства

`buildingIndustryStartNewProduction(b)` SHALL сбросить
`data.industry.progress = 0`; если здание — мастерская
(`subtype.workshop_type != 0`) и `loadsStored > 0`: при `loadsStored > 1`
установить `hasRawMaterials = 1`, затем уменьшить `loadsStored` на 1; если
здание — ферма, обновить изображение угодий.

#### Scenario: Мастерская с одним грузом сырья

- **WHEN** мастерская с `loadsStored == 1`
- **THEN** `hasRawMaterials` не изменён, `loadsStored` стал 0

#### Scenario: Мастерская с несколькими грузами сырья

- **WHEN** мастерская с `loadsStored > 1`
- **THEN** `hasRawMaterials = 1`, `loadsStored` уменьшен на 1

#### Scenario: Ферма

- **WHEN** тип здания — ферма
- **THEN** прогресс сброшен в 0, изображение угодий обновлено (прогресс 0 —
  первое состояние угодий)

### Requirement: Благословение ферм

`buildingBlessFarms()` SHALL обойти все здания `1..MAX_BUILDINGS − 1` и для
каждого в состоянии `IN_USE` с ненулевым `outputResourceId` и типом «ферма»:
установить `progress = MAX_PROGRESS_RAW` (200), `curseDaysLeft = 0`,
`blessingDaysLeft = 16` и обновить изображение угодий.

#### Scenario: Благословение проклятой фермы

- **WHEN** ферма в состоянии `IN_USE` с `curseDaysLeft > 0`
- **THEN** прогресс — 200, проклятие снято (`curseDaysLeft = 0`),
  благословение — 16 дней, изображение угодий обновлено

#### Scenario: Не-ферма

- **WHEN** здание — мастерская, карьер или иное не-ферма
- **THEN** функция его пропускает

### Requirement: Проклятие ферм

`buildingCurseFarms(bigCurse)` SHALL обойти все здания `1..MAX_BUILDINGS − 1`
и для каждого в состоянии `IN_USE` с ненулевым `outputResourceId` и типом
«ферма»: установить `progress = 0`, `blessingDaysLeft = 0`,
`curseDaysLeft = 48` при `bigCurse != 0` иначе 4, и обновить изображение
угодий.

#### Scenario: Большое проклятие

- **WHEN** `bigCurse != 0`
- **THEN** у каждой фермы `progress = 0`, `blessingDaysLeft = 0`,
  `curseDaysLeft = 48`, изображение угодий обновлено

#### Scenario: Малое проклятие

- **WHEN** `bigCurse == 0`
- **THEN** у каждой фермы `curseDaysLeft = 4` (остальные поля — как при
  большом проклятии)

### Requirement: Приём сырья мастерской

`buildingWorkshopAddRawMaterial(b)` SHALL увеличить `loadsStored` на 1, если
`b.id > 0` и тип здания — мастерская. Известный баг оригинала (принимается
любое сырьё без проверки соответствия типу переработки) MUST быть сохранён и
зафиксирован в KDoc.

#### Scenario: Мастерская

- **WHEN** `b.id > 0` и `buildingIsWorkshop(b.type)`
- **THEN** `loadsStored` увеличен на 1

#### Scenario: Не-мастерская или нулевой id

- **WHEN** тип здания — не мастерская или `b.id == 0`
- **THEN** `loadsStored` не изменён

### Requirement: Подбор мастерской под сырьё

`buildingGetWorkshopForRawMaterial(x, y, resource, distanceFromEntry,
roadNetworkId, dst)` SHALL подобрать ближайшую доступную мастерскую,
перерабатывающую данный ресурс: записать точку дорожного доступа выбранной
мастерской в `dst` через `mapPointStoreResult` и вернуть её `id`, либо 0, если
мастерская не найдена.

#### Scenario: Ресурс на складе

- **WHEN** `cityResourceIsStockpiled(resource)` истинно
- **THEN** функция возвращает 0 без обхода зданий

#### Scenario: Ресурс без переработки

- **WHEN** `resourceToWorkshopType(resource)` возвращает `WORKSHOP_NONE`
- **THEN** функция возвращает 0

#### Scenario: Фильтры кандидатов

- **WHEN** обходятся здания `1..MAX_BUILDINGS − 1`
- **THEN** кандидатом считается только здание в состоянии `IN_USE`, тип
  которого — мастерская, с дорожным доступом (`hasRoadAccess != 0` и
  `distanceFromEntry > 0`), с типом переработки
  `subtype.workshop_type == outputType` и той же дорожной сети
  (`roadNetworkId`)

#### Scenario: Расстояние с штрафом загрузки

- **WHEN** вычисляется расстояние до кандидата
- **THEN** `dist = 10 * loadsStored + calcDistanceWithPenalty(b.x, b.y, x, y,
  distanceFromEntry, b.distanceFromEntry)`; побеждает кандидат с минимальным
  `dist` (начальное значение — `INFINITE = 10000`)

#### Scenario: Загрузка увеличивает приоритет

- **WHEN** два кандидата на одинаковом расстоянии, у первого `loadsStored == 1`,
  у второго `loadsStored == 0`
- **THEN** выбран второй (менее загруженный): штраф `10 * loadsStored` больше

#### Scenario: Кандидат найден

- **WHEN** выбран кандидат с минимальным `dist`
- **THEN** в `dst` записаны `roadAccessX` / `roadAccessY` кандидата,
  возвращён его `id`

#### Scenario: Кандидатов нет

- **WHEN** ни одно здание не прошло фильтры
- **THEN** функция возвращает 0, `dst` не изменён

### Requirement: Подбор свободной мастерской под сырьё

`buildingGetWorkshopForRawMaterialWithRoom(x, y, resource, distanceFromEntry,
roadNetworkId, dst)` SHALL работать как подбор мастерской под сырьё, но
кандидатом считается только здание со свободным слотом (`loadsStored < 2`), а
расстояние вычисляется без штрафа загрузки: `calcDistanceWithPenalty` плюс 20
кандидатам с `loadsStored > 0` (предпочтение пустых слотов).

#### Scenario: Свободный слот есть

- **WHEN** кандидат с `loadsStored == 0` прошёл все фильтры
- **THEN** он выбран без штрафа (+20 не начислен)

#### Scenario: Только загруженные кандидаты

- **WHEN** все кандидаты имеют `loadsStored == 1`
- **THEN** выбран кандидат с минимальным `dist + 20`

#### Scenario: Кандидат с двумя грузами

- **WHEN** кандидат имеет `loadsStored == 2`
- **THEN** он пропущен (нет свободного слота)