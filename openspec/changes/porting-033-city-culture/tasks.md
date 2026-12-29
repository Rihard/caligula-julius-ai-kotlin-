# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/culture.done` — если
  файл существует, прервать работу и сообщить пользователю (модуль уже
  обработан). Верификация: команда выполнена, результат зафиксирован (файла
  нет — продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Culture.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация:
  файл прочитан, стратегия для группы 3 выбрана (ожидаемо: заглушка —
  KDoc «заглушка модуля `city/culture.c`», единственное объявление
  `cityCultureCoverageAverageEntertainment(): Int = 0` → переписать
  целиком, D7).

## 2. Зависимости и заглушки

- [x] 2.1 `city/DataPrivate.kt`: добавить в `CityData` две подструктуры
  (D5) — `CityDataCulture` (5 полей `Int = 0`: `averageEntertainment`,
  `averageReligion`, `averageEducation`, `averageHealth`,
  `religionCoverage` — полный перенос `data_private.h:260–266`) и
  `CityDataPopulation` (минимальный порт: поле `population: Int = 0` —
  `data_private.h:148`); KDoc каждой подструктуры и поля — на русском, со
  ссылкой на C-строки и пометкой минимальности у `CityDataPopulation`.
  Верификация: `cityData.culture.averageEducation` и
  `cityData.population.population` разрешаются; других публичных изменений
  файла нет.
- [x] 2.2 `city/Population.kt`: добавить три функции-заглушки (D6) —
  `cityPopulationCalculateEducationalAge()` (пустое тело),
  `cityPopulationSchoolAge(): Int = 0`, `cityPopulationAcademyAge(): Int = 0`
  (`city/population.h:43,5,6`); KDoc каждой — по шаблону stubs-and-markers:
  слово **заглушка**, C-файл `city/population.c`, что делает C, последствие
  (покрытие школы/академии = 0 до порта модуля). Верификация: три функции
  объявлены в C-порядке заголовка; существующие 9 функций не изменены.
- [x] 2.3 `city/Entertainment.kt`: добавить функцию-заглушку
  `cityEntertainmentCalculateShows()` (пустое тело, `city/entertainment.h:14`,
  D6); KDoc — **заглушка**, C-файл `city/entertainment.c`, последствие
  (представления не начисляются до порта модуля). Верификация: функция
  объявлена; существующие 3 функции не изменены.
- [x] 2.4 Создать `city/Festival.kt` — новый файл-заглушка модуля
  `city/festival.c` (D6): KDoc файла-заголовка + функция
  `cityFestivalCalculateCosts()` (пустое тело, `city/festival.h:23`); KDoc
  функции — **заглушка**, C-файл `city/festival.c`, последствие (стоимость
  фестивалей не считается до порта модуля). Верификация: файл существует,
  содержит ровно одно публичное объявление.

## 3. Конвертация

- [x] 3.1 Переписать `src/main/kotlin/com/bsl90/exp/julius/city/Culture.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `city/culture.c` +
  `city/culture.h` в один файл в C-порядке (D8) — KDoc файла-заголовка;
  `private object` состояния покрытия (D1: 8 полей `Int = 0`,
  `religion = IntArray(5)`, `oracle = 0`); `private fun top(input: Int): Int`
  (D3); 17 публичных функций в порядке `culture.c`: 10 геттеров покрытия
  (`cityCultureCoverageTheater`…`cityCultureCoverageHospital`,
  `cityCultureCoverageReligion(god: GodType)` — `religion[god.value]`,
  `cityCultureCoverageAverageEntertainment` — `(hippodrome + colosseum +
  amphitheater + theater) / 4`), 3 геттера средних (`cityData.culture.*`),
  `cityCultureUpdateCoverage` (блоки entertainment → religion → education →
  health, C-порядок; `buildingCountActive`/`buildingCountTotal` с
  `BuildingType`; `cityData.population.population`), `cityCultureCalculate`
  (обход `for (i in 1 until MAX_BUILDINGS)`, `b.state ==
  BuildingState.IN_USE.value && b.houseSize != 0`, `b.data.house!!`,
  деление на `numHouses`, в конце `cityEntertainmentCalculateShows()` +
  `cityFestivalCalculateCosts()`), `cityCultureSaveState(buf: Buffer)` /
  `cityCultureLoadState(buf: Buffer)` (D4: точная раскладка 12 значений,
  `hospital` дважды, цикл религий `GodType.CERES.value..GodType.VENUS.value`);
  KDoc на русском у каждого объявления (C-имя, строки `culture.c`/
  `culture.h`, `@param`/`@return`); расхождения с C — в KDoc. Верификация:
  файл содержит ровно 17 публичных функций + `private object` + `top`;
  структура соответствует спеке `porting-033-city-culture`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `building/HouseService.kt` с импортом
  `cityCultureCoverageAverageEntertainment`); при ошибках — исправить и
  повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/culture.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.