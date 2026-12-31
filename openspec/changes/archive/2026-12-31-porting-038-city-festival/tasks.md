# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/festival.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Festival.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация: файл
  прочитан, стратегия для группы 3 выбрана (ожидаемо: заглушка → перезапись,
  D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): глобал `cityData` с подструктурой `festival` —
  `city/DataPrivate.kt` (`CityDataFestival`, вложенные `Planned`/`Selected`,
  все поля); `GodStatus.monthsSinceFestival` — `city/DataPrivate.kt`;
  `CityDataPopulation.population` и `CityDataResource.storedInWarehouses` —
  `city/DataPrivate.kt`; `FESTIVAL_NONE`/`SMALL`/`LARGE`/`GRAND` —
  `city/Constants.kt`; `cityMessagePost` — `city/Message.kt`;
  `buildingWarehousesRemoveResource` — `building/Warehouse.kt`;
  `RESOURCE_WINE` — `city/Resource.kt`. Ожидаемо: все присутствуют; отсутствуют
  `cityFinanceProcessSundry`, `citySentimentChangeHappiness` и
  `MESSAGE_*_FESTIVAL` — заглушки в тасках 2.2–2.4 (D4). Верификация: каждая
  зависимость найдена в своём файле-владельце (имя и строка зафиксированы);
  три отсутствующие подтверждены поиском по `src/main/kotlin`.
- [x] 2.2 `city/Message.kt`: добавить 3 константы (D4) —
  `MESSAGE_SMALL_FESTIVAL = 38`, `MESSAGE_LARGE_FESTIVAL = 39`,
  `MESSAGE_GRAND_FESTIVAL = 40` — порт `city/message.h:66–68`; top-level
  `const val` в C-написании, после последней существующей константы
  (`MESSAGE_CAESAR_RESPECT_3`) и перед первой функцией файла; KDoc каждой —
  C-имя и строки `message.h`. Верификация: три константы объявлены;
  существующие константы и функции файла не изменены.
- [x] 2.3 `city/Finance.kt`: добавить функцию
  `cityFinanceProcessSundry(cost: Int)` (`city/finance.h:28`) после
  существующих функций (D4) — заглушка (no-op): KDoc — слово **заглушка**,
  C-файл `city/finance.c`, что делает C (`treasury -= cost; this_year.expenses.
  sundries += cost` — `finance.c:83–87`), последствие (стоимость фестиваля не
  списывается из казны, `sundries` не накапливается). Верификация: функция
  объявлена; существующие функции файла не изменены.
- [x] 2.4 `city/Sentiment.kt`: добавить функцию
  `citySentimentChangeHappiness(amount: Int)` (`city/sentiment.h:8`) после
  существующей функции (D4) — заглушка (no-op): KDoc — слово **заглушка**,
  C-файл `city/sentiment.c`, что делает C (обход зданий `1..MAX_BUILDINGS − 1`,
  у жилых в состоянии `IN_USE` — `house_happiness = calc_bound(house_happiness
  + amount, 0, 100)` — `sentiment.c:30–38`), последствие (настроение домов не
  меняется после фестиваля). Верификация: функция объявлена; существующая
  функция файла не изменена.

## 3. Конвертация

- [x] 3.1 Перезаписать `src/main/kotlin/com/bsl90/exp/julius/city/Festival.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `city/festival.c` +
  `city/festival.h` в один файл в C-порядке (D1, D2) — KDoc файла-заголовка;
  14 публичных функций в C-порядке `festival.c:10–150` (D2):
  `cityFestivalIsPlanned`, `cityFestivalMonthsSinceLast`,
  `cityFestivalSmallCost`, `cityFestivalLargeCost`, `cityFestivalGrandCost`,
  `cityFestivalGrandWine`, `cityFestivalOutOfWine`, `cityFestivalSelectedGod`,
  `cityFestivalSelectGod`, `cityFestivalSelectedSize`, `cityFestivalSelectSize`
  (возвращает 0/1 как C-`int`, D5), `cityFestivalSchedule`,
  `cityFestivalUpdate`, `cityFestivalCalculateCosts`; `private fun throwParty`
  — порт static-хелпера `throw_party` на своём месте между `schedule` и
  `update` (D2); `switch` по `planned.size` → `when` по `FESTIVAL_*` без
  `else`, ветвление `schedule` — `if / else if / else` дословно (D3);
  индексация `gods[planned.god]` — дословно с пометкой в KDoc (D6);
  сигнатура существующей функции-заглушки `cityFestivalCalculateCosts`
  сохранена (D5); KDoc на русском у каждой функции (C-имя, `@param`/`@return`,
  расхождения с C — в KDoc). Верификация: файл содержит все 14 публичных
  функций и `throwParty` в C-порядке; структура соответствует спеке
  `porting-038-city-festival`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка без
  ошибок (включая `city/Festival.kt`, `city/Message.kt`, `city/Finance.kt`,
  `city/Sentiment.kt` и потребителя `city/Culture.kt`); при ошибках —
  исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/festival.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более нигде
  не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.