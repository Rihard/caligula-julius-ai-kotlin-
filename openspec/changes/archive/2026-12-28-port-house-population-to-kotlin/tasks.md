# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/building/house_population.done` —
  если файл существует, прервать работу и сообщить пользователю (модуль уже
  обработан). Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние `src/main/kotlin/com/bsl90/exp/julius/building/HousePopulation.kt`:
  отсутствует / заглушка (KDoc «заглушка») / реализован. Верификация: файл прочитан,
  стратегия для группы 3 выбрана (отсутствует → создать; заглушка → переписать;
  реализован → проверить полноту по спеке).

## 2. Зависимости и заглушки

- [x] 2.1 `city/Population.kt`: добавить 7 заглушек — `cityPopulationLastUsedHouseAdd()`,
  `cityPopulationSetLastUsedHouseAdd(buildingId)`, `cityPopulationLastUsedHouseRemove()`,
  `cityPopulationSetLastUsedHouseRemove(buildingId)`, `cityPopulationClearCapacity()`,
  `cityPopulationAddCapacity(peopleInHouse, maxPeople)`, `cityPopulationYearlyUpdate()` —
  каждая с KDoc «заглушка», ссылкой на `city/population.h` и описанием настоящего
  поведения. Верификация: файл содержит все 7 функций, пометки заглушки на месте.
- [x] 2.2 `building/List.kt` (новый файл): `buildingListLargeClear(clearEntries)`,
  `buildingListLargeAdd(buildingId)`, `buildingListLargeSize()`,
  `buildingListLargeItems()` — реализация по D3 (рабочий список id) с KDoc-пометкой
  о частичном переносе `building/list.c`. Верификация: файл создан, 4 функции
  документированы.
- [x] 2.3 `city/Labor.kt`: добавить заглушку `cityLaborCalculateWorkers(numPlebs, numPatricians)`
  с KDoc «заглушка» (см. `city/labor.h:28`). Верификация: функция в файле с пометкой.
- [x] 2.4 `city/Message.kt`: добавить `cityMessageMarkPopulationShown(population)`
  (заглушка, `city/message.h:188`) и константы `MESSAGE_POPULATION_500 = 2` …
  `MESSAGE_POPULATION_25000 = 10` (9 констант, каждая с KDoc по образцу
  `MESSAGE_FIRE`). Верификация: функция + 9 констант в файле.
- [x] 2.5 `city/Migration.kt` (новый файл): заглушка `cityMigrationUpdate()`
  (`city/migration.h:4`) с KDoc «заглушка». Верификация: файл создан, функция
  документирована.
- [x] 2.6 `figuretype/Migrant.kt`: добавить заглушки `figureCreateImmigrant(house, numPeople)`
  и `figureCreateEmigrant(house, numPeople)` (`figuretype/migrant.h:7–9`) с KDoc
  «заглушка» рядом с существующим `figureCreateHomeless`. Верификация: обе функции
  в файле с пометками.
- [x] 2.7 `building/Model.kt`: добавить поле `maxPeople: Int = 0` в `ModelHouse`
  с KDoc (`building/model.h`, `max_people`) и пометкой о заглушности в
  `modelGetHouse`. Верификация: поле в data class, существующие вызовы `ModelHouse(...)`
  не сломаны (значение по умолчанию).

## 3. Конвертация

- [x] 3.1 Создать/переписать `src/main/kotlin/com/bsl90/exp/julius/building/HousePopulation.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `house_population.c` + `.h` в один
  файл — 7 публичных функций + приватные `fillBuildingListWithHouses`,
  `calculateWorkingPopulation`; локальные `private const val` уровней домов
  (`HOUSE_SMALL_TENT = 0`, `HOUSE_LARGE_INSULA = 10`, `HOUSE_SMALL_VILLA = 12`, D1);
  KDoc каждой функции/переменной со ссылками на C-строки; дословные границы циклов
  (`MAX_BUILDINGS` в add, `4 * MAX_BUILDINGS` в remove). Верификация: файл содержит
  все 9 функций, структура соответствует спеке `building-house-population`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `./gradlew compileKotlin` (или `./gradlew build`). Верификация:
  сборка без ошибок; при ошибках — исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/building/house_population.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более нигде
  не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.