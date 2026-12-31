# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/migration.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Migration.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация:
  чтение KDoc файла выполнено, состояние зафиксировано (ожидаемо: заглушка —
  KDoc файла «Миграция города — файл-заглушка модуля `city/migration.c` (+
  `city/migration.h`)», единственная функция `cityMigrationUpdate` (no-op);
  остальные 6 публичных функций и 4 static-хелпера отсутствуют →
  переписывание, D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): `cityData`/`CityDataMigration` (13 полей, включая `percentage`)
  — `city/DataPrivate.kt:755` (`sentiment.value` — `:813`,
  `sentiment.lowMoodCause` — `:831`, `population.population` — `:581`,
  `population.roomInHouses` — `:641`); `LowMoodCause`/`NoImmigrationCause` —
  `city/Constants.kt:88,131`; `cityFiguresTotalInvadingEnemies` —
  `city/Figures.kt:171` (реальная реализация); `cityMessagePost` —
  `city/Message.kt:1255` и `MESSAGE_EMIGRATION = 111` — `city/Message.kt:848`
  (реальные реализации); `housePopulationCreateImmigrants`/
  `housePopulationCreateEmigrants` — `building/HousePopulation.kt:242,294`
  (реальные реализации); `calcAdjustWithPercentage` — `core/Calc.kt:156`
  (существующая заглушка, тождество, change 035 — новая заглушка не нужна,
  D6). Ожидаемо: всё перечислено присутствует; отсутствует
  `tutorialGetPopulationCap` — заглушка в таске 2.2 (D5). Верификация: каждая
  зависимость найдена в своём файле-владельце (имя и строка зафиксированы);
  поиск по `src/main/kotlin` подтверждает отсутствие существующего объявления
  `tutorialGetPopulationCap`; список `#include` `migration.c`
  (`city/migration.h`, `building/house_population.h`, `city/data_private.h`,
  `city/figures.h`, `city/message.h`, `core/calc.h`, `game/tutorial.h`) сверен
  с фактическими зависимостями.
- [x] 2.2 Добавить в `game/Tutorial.kt` заглушку
  `tutorialGetPopulationCap(currentCap: Int): Int` — C
  `tutorial_get_population_cap` (`game/tutorial.h:29`; `game/tutorial.c:95–111`
  — в tutorial-сценарии 1 при несобранных fire/collapse/senate возвращает 80,
  в tutorial-сценарии 2 — 150 (granary) / 520 (pottery), иначе `current_cap`):
  возвращает `currentCap` как есть («туториал не вмешивается», прецедент
  `tutorialExtraFireRisk` → 0), KDoc по правилу stubs-and-markers.md — слово
  **заглушка**, C-файл, что делает C, последствия (в tutorial-сценариях 1/2
  потолок населения не понижается до 80/150/520 — миграция идёт до переданного
  потолка); существующие объявления файла не изменяются. Верификация: функция
  объявлена с сигнатурой C-заголовка `tutorial.h:29`; KDoc содержит
  **заглушку** и последствия; `mvn compile` без ошибок.

## 3. Конвертация

- [x] 3.1 Переписать `src/main/kotlin/com/bsl90/exp/julius/city/Migration.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `city/migration.c` +
  `city/migration.h` в один файл в C-порядке (D1, D2) — KDoc файла-заголовка
  (включая последствия заглушек зависимостей: `tutorialGetPopulationCap` →
  `currentCap`, `calcAdjustWithPercentage` → тождество, D5/D6); 4 `private fun`
  static-хелпера + 7 публичных top-level `fun` в C-порядке `migration.c:10–170`
  (`updateStatus`, `createImmigrants`, `createEmigrants`, `createMigrants`,
  `cityMigrationUpdate`, `cityMigrationDetermineNoImmigrationCause`,
  `cityMigrationNoImmigrationCause`, `cityMigrationNoRoomForImmigrants`,
  `cityMigrationPercentage`, `cityMigrationNewcomers`,
  `cityMigrationResetNewcomers`); существующая `cityMigrationUpdate`
  заменяется реальной реализацией под тем же именем (её вызывает
  `building/HousePopulation.kt:330`); состояние — только через
  `cityData.migration`/`cityData.sentiment`/`cityData.population`, без
  `private object` (D3); C-логика переносится дословно с пометками в KDoc
  (D4): смешанные строгие/нестрогие пороги sentiment (`> 70`, `> 60`,
  `>= 50`, `> 40`, `> 30`, `> 20`), ранние `return` при потолке населения и
  войне, `newcomers += immigratedToday` (поле, не локальная сумма),
  `refusedImmigrantsToday += numPeople` при `immigrated == 0`, очереди партий
  по 4 (три ветки для иммиграции и эмиграции — без обобщения), одноразовое
  сообщение `cityMessagePost(1, MESSAGE_EMIGRATION, 0, 0)` под флагом
  `emigrationMessageShown`, remapping причин через `LowMoodCause.*.value` с
  числовыми значениями 0–5 (D7), `cityMigrationNoRoomForImmigrants` — `Int`
  0/1; KDoc на русском у каждой функции (C-имя, `@param`/`@return`,
  расхождения с C — в KDoc). Верификация: файл содержит все 11 функций в
  C-порядке; ни одной пометки **заглушка** в KDoc функций модуля; структура
  соответствует спеке `porting-047-city-migration`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `city/Migration.kt` и `game/Tutorial.kt`); при ошибках
  — исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/migration.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.