# porting-043-city-houses Specification

## Purpose

Модуль требований городских домов Julius: структура `house_demands` со
счётчиками нехватки товаров/услуг и требуемых зданий, сброс требований,
геттер статической структуры и расчёт счётчиков культуры (здоровье, религия,
образование, развлечения) из счётчиков нехватки — порт модуля `city/houses.c`
(+ `city/houses.h`) на Kotlin.

## Requirements

### Requirement: Файл модуля `city/Houses.kt`

Весь модуль `city/health.c` + `city/health.h` SHALL жить в одном Kotlin-файле
`city/Houses.kt`: KDoc файла-заголовка → тип `HouseDemands` → 3 публичные
функции в C-порядке `houses.c`. Существующий частичный порт файла
переписывается; имена двух существующих функций сохраняются.

#### Scenario: Состав файла

- **WHEN** прочитан `city/Houses.kt`
- **THEN** файл содержит тип `HouseDemands` (с вложенными `Missing` и
  `Requiring`) и все 3 публичные функции модуля в C-порядке `houses.c`
  (`cityHousesResetDemands` → `cityHousesDemands` →
  `cityHousesCalculateCultureDemands`); других файлов модуля не создаётся

#### Scenario: Заглушки заменены реализациями

- **WHEN** прочитан `city/Houses.kt` после переноса
- **THEN** ни одна функция модуля не помечена **заглушкой** в KDoc;
  существующие `cityHousesResetDemands` и `cityHousesDemands` имеют те же
  имена и реальные тела; `cityHousesCalculateCultureDemands` добавлена

### Requirement: Тип `HouseDemands`

Модуль SHALL определить `HouseDemands` — порт typedef-структуры `house_demands`
(`houses.h:4–34`): вложенные `Missing` (15 счётчиков нехватки) и `Requiring`
(6 счётчиков требуемых зданий) плюс 4 верхних счётчика культуры (`health`,
`religion`, `education`, `entertainment`). Все поля — `var` со значением по
умолчанию 0.

#### Scenario: Состав полей

- **WHEN** прочитан `HouseDemands` в `city/Houses.kt`
- **THEN** `Missing` содержит ровно 15 полей C-структуры `missing`
  (`well`, `fountain`, `entertainment`, `moreEntertainment`, `education`,
  `moreEducation`, `religion`, `secondReligion`, `thirdReligion`, `barber`,
  `bathhouse`, `clinic`, `hospital`, `food`, `secondWine`); `Requiring` —
  ровно 6 полей C-структуры `requiring` (`school`, `library`, `barber`,
  `bathhouse`, `clinic`, `religion`); верхний уровень — `health`, `religion`,
  `education`, `entertainment`; все поля — `var` с начальным значением 0

### Requirement: Сброс требований `cityHousesResetDemands`

Модуль SHALL определить `cityHousesResetDemands()` — порт `houses.c:5–29`:
обнуление всех полей `cityData.houses.missing.*` кроме `secondWine` (NB-
комментарий C: «second_wine purposely not cleared») и всех полей
`cityData.houses.requiring.*`. Верхние счётчики культуры не сбрасываются.

#### Scenario: Обнуление missing и requiring

- **WHEN** вызвана `cityHousesResetDemands()`
- **THEN** все 15 полей `cityData.houses.missing` обнулены, кроме
  `secondWine` (сохраняет прежнее значение); все 6 полей
  `cityData.houses.requiring` обнулены; поля `health`, `religion`,
  `education`, `entertainment` не изменяются (`houses.c:5–29`)

### Requirement: Геттер `cityHousesDemands`

Модуль SHALL определить `cityHousesDemands(): HouseDemands` — порт
`houses.c:31–34`: возврат ссылки на статическую структуру `cityData.houses`
(C-функция возвращает указатель `&city_data.houses`), а не нового экземпляра.

#### Scenario: Ссылочная семантика

- **WHEN** вызвана `cityHousesDemands()` и результат мутирован
- **THEN** мутации видны через `cityData.houses` (тот же экземпляр);
  повторный вызов возвращает тот же экземпляр (`houses.c:31–34`)

### Requirement: Расчёт счётчиков культуры `cityHousesCalculateCultureDemands`

Модуль SHALL определить `cityHousesCalculateCultureDemands()` — порт
`houses.c:36–86`: расчёт 4 верхних счётчиков `cityData.houses` из
`missing.*` — цепочка максимумов для здоровья (1–4) и религии (1–3),
сравнение `moreEducation`/`education` для образования (1–3) и
`entertainment`/`moreEntertainment` для развлечений (1–2).

#### Scenario: Здоровье

- **WHEN** вызвана `cityHousesCalculateCultureDemands()`
- **THEN** `health` равен 0 при нулевых `missing.bathhouse`, `barber`,
  `clinic`, `hospital`; иначе — номер первого поля цепочки
  `bathhouse → barber → clinic → hospital`, строго превышающего текущий
  максимум (1–4); `max` обновляется после `bathhouse`, `barber`, `clinic`,
  но **не** после `hospital` (C-quirk `houses.c:53–55`, сохраняется дословно)
  (`houses.c:38–55`)

#### Scenario: Образование

- **WHEN** рассчитывается `education`
- **THEN** 1 при `moreEducation > education` (школы/академии), иначе 2 при
  `moreEducation < education` (библиотеки), иначе 3 при
  `moreEducation != 0 || education != 0` (нужно больше образования), иначе 0
  (`houses.c:56–64`)

#### Scenario: Развлечения

- **WHEN** рассчитывается `entertainment`
- **THEN** 1 при `entertainment > moreEntertainment`, иначе 2 при
  `moreEntertainment != 0`, иначе 0 (`houses.c:65–71`)

#### Scenario: Религия

- **WHEN** рассчитывается `religion`
- **THEN** `max` сброшен в 0; `religion` равен 0 при нулевых
  `missing.religion`, `secondReligion`, `thirdReligion`; иначе — номер
  первого поля цепочки `religion → secondReligion → thirdReligion`, строго
  превышающего текущий максимум (1–3); `max` обновляется после `religion` и
  `secondReligion`, но **не** после `thirdReligion` (C-quirk `houses.c:83–85`,
  сохраняется дословно) (`houses.c:72–85`)

### Requirement: Зависимости модуля

Модуль SHALL опираться на единственную перенесённую зависимость: глобал
`cityData` с подструктурой `houses: HouseDemands` (`city/DataPrivate.kt`).
Заглушки зависимостей не требуются: `houses.c` инcludит только `houses.h`
(собственный заголовок) и `city/data_private.h`.

#### Scenario: Состав зависимостей

- **WHEN** прочитаны файлы-владельцы зависимостей
- **THEN** `city/DataPrivate.kt` содержит `cityData` с подструктурой
  `houses: HouseDemands` (`DataPrivate.kt:1700–1701`); тип `HouseDemands`
  объявлен в переносимом файле `city/Houses.kt`; ни один внешний файл не
  изменяется (заглушки не добавляются)

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления модуля: файла-заголовка
(каким C-модулям соответствует) и каждой функции (C-имя, `@param`/`@return`,
нетривиальные детали — в частности, NB-комментарий C про `secondWine`,
ссылочная семантика геттера и C-quirk'и цепочек максимумов).

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Houses.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами или результатом — `@param`/`@return`; расхождения с C (если
  допущены) записаны

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/houses.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/houses.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `houses.done`
