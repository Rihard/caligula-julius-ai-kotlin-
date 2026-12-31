# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/mission.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Mission.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация:
  чтение KDoc файла выполнено, состояние зафиксировано (ожидаемо: файл
  отсутствует — создание нового, D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): `cityData` — `city/DataPrivate.kt:1777`; подструктура
  `cityData.mission` — `:1761`, тип `CityDataMission` — `:1455` (9 полей);
  используемые модулем поля: `startSavedGameWritten` — `:1472`,
  `tutorialFireMessageShown` — `:1475`, `tutorialDiseaseMessageShown` —
  `:1478`, `tutorialSenateBuilt` — `:1481`. Ожидаемо: всё перечислено
  присутствует; заглушки зависимостей не нужны (D6) — правило задачи 4 не
  срабатывает. Список `#include` `mission.c` (`mission.h`,
  `city/data_private.h`) сверен с фактическими зависимостями. Верификация:
  каждая зависимость найдена в своём файле-владельце (имя и строка
  зафиксированы); поиск по `src/main/kotlin` подтверждает отсутствие
  дополнительных внешних обращений у `mission.c`.

## 3. Конвертация

- [x] 3.1 Создать `src/main/kotlin/com/bsl90/exp/julius/city/Mission.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `city/mission.c` +
  `city/mission.h` в один файл в C-порядке (D1, D2) — KDoc файла-заголовка
  (каким C-модулям соответствует); 7 публичных top-level `fun` в C-порядке
  `mission.c:5–48` (`cityMissionResetSaveStart`,
  `cityMissionShouldSaveStart`, `cityMissionTutorialSetFireMessageShown`,
  `cityMissionTutorialSetDiseaseMessageShown`,
  `cityMissionTutorialShowDiseaseMessage`, `cityMissionTutorialAddSenate`,
  `cityMissionTutorialHasSenate`); состояние — только через
  `cityData.mission`, без `private object` (D3); C-логика переносится
  дословно с пометками в KDoc (D4): ленивая установка флага
  `startSavedGameWritten == 0` → `1` и возврат 1 (иначе 0) в
  `cityMissionShouldSaveStart`, аналогично `tutorialDiseaseMessageShown` в
  `cityMissionTutorialShowDiseaseMessage`, сеттеры пишут параметр `shown`
  дословно (без нормализации 0/1), `tutorialSenateBuilt++` без клампов,
  предикат `> 0`; новые предикаты возвращают `Int` 0/1 (D5); KDoc на русском
  у каждой функции (C-имя, `@param`/`@return`, расхождения с C — в KDoc).
  Верификация: файл содержит все 7 функций в C-порядке; ни одной пометки
  **заглушка** в KDoc функций модуля; структура соответствует спеке
  `porting-049-city-mission`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `city/Mission.kt`); при ошибках — исправить и повторить
  до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/mission.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.