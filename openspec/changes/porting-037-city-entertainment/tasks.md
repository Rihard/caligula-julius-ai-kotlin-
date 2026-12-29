# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/entertainment.done` — если
  файл существует, прервать работу и сообщить пользователю (модуль уже
  обработан). Верификация: команда выполнена, результат зафиксирован (файла
  нет — продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Entertainment.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация: файл
  прочитан, стратегия для группы 3 выбрана (ожидаемо: заглушка → перезапись,
  D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): глобал `cityData` с подструктурой `entertainment` —
  `city/DataPrivate.kt` (`CityDataEntertainment`, все 12 полей);
  `buildingGet(id)`, `MAX_BUILDINGS`, `BuildingType`, `BuildingState`,
  `EntertainmentData` (`days1`/`days2`) — `building/Building.kt`,
  `building/Type.kt`, `building/BuildingState.kt`. Ожидаемо: все присутствуют
  — заглушки зависимостей не нужны (D2). Верификация: каждая зависимость
  найдена в своём файле-владельце (имя и строка зафиксированы); при отсутствии
  любой — написать заглушку в файле её C-владельца по правилу
  stubs-and-markers.md.

## 3. Конвертация

- [x] 3.1 Перезаписать `src/main/kotlin/com/bsl90/exp/julius/city/Entertainment.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `city/entertainment.c` +
  `city/entertainment.h` в один файл в C-порядке (D1, D3) — KDoc
  файла-заголовка; 10 публичных функций в C-порядке `entertainment.c:6–135`
  (D3): `cityEntertainmentTheaterShows`, `cityEntertainmentAmphitheaterShows`,
  `cityEntertainmentColosseumShows`, `cityEntertainmentHippodromeShows`,
  `cityEntertainmentSetHippodromeHasRace`, `cityEntertainmentHippodromeHasRace`,
  `cityEntertainmentVenueNeedingShows`, `cityEntertainmentCalculateShows`,
  `cityEntertainmentShowMessageColosseum`,
  `cityEntertainmentShowMessageHippodrome`; сигнатуры четырёх существующих
  функций-заглушек сохранены (D5); чтение `b.data.entertainment` —
  `?: EntertainmentData()` с нулевым дефолтом (D2); `switch` → `when` по
  `BuildingType` в C-порядке веток, проверка состояния
  `b.state == BuildingState.IN_USE.value` (D4); веса 1/2/3/100 и коды
  заведений 1–4 — литералы; ветка ипподрома выбора заведения не обновляет
  `worstShows` — переносится дословно (D6); KDoc на русском у каждой функции
  (C-имя, `@param`/`@return`, nullable-ветка union и особённость C — в KDoc
  `calculateShows`). Верификация: файл содержит все 10 функций в C-порядке;
  структура соответствует спеке `porting-037-city-entertainment`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка без
  ошибок (включая `city/Entertainment.kt` и потребителей `city/Culture.kt`,
  `building/Figure.kt`); при ошибках — исправить и повторить до зелёной
  сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/entertainment.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более нигде
  не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.