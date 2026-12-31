# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/health.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Health.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация:
  чтение KDoc файла выполнено, состояние зафиксировано (ожидаемо: заглушка —
  `cityHealthResetHospitalWorkers`, `cityHealthAddHospitalWorkers`,
  `cityHealthChange` (no-op) → переписывание, D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): глобал `cityData` — `city/DataPrivate.kt`; подструктуры `health`
  (`CityDataHealth`: `numHospitalWorkers`, `targetValue`, `value`), `religion`
  (`venusCurseActive`), `population` (`population`) — `city/DataPrivate.kt`;
  `calcBound`, `calcAdjustWithPercentage`, `calcPercentage` — `core/Calc.kt`;
  `randomByte` — `core/Random.kt`; `cityMessagePost` — `city/Message.kt`;
  `scenarioIsTutorial1` — `scenario/Property.kt`; `buildingGet`,
  `MAX_BUILDINGS`, `HouseData.clinic`, `subtypeHouseLevel`,
  `houseDaysWithoutFood` — `building/Building.kt`; `buildingDestroyByPlague`
  — `building/Destruction.kt`; `BUILDING_STATE_IN_USE` —
  `building/BuildingState.kt`; `BuildingType.HOUSE_LARGE_TENT` —
  `building/Type.kt`. Ожидаемо: всё перечислено присутствует; отсутствуют
  `tutorialOnDisease`, `scenarioIsTutorial2` и 3 константы `MESSAGE_HEALTH_*`
  — заглушки/константы в тасках 2.2–2.4 (D4–D5). Верификация: каждая
  зависимость найдена в своём файле-владельце (имя и строка зафиксированы);
  поиск по `src/main/kotlin` подтверждает отсутствие существующих объявлений у
  двух заглушек и трёх констант.
- [x] 2.2 Добавить в `city/Message.kt` 3 константы `MESSAGE_HEALTH_*` — члены
  C-enum `message_type` (`city/message.h:128–130`): `MESSAGE_HEALTH_ILLNESS`
  (102), `MESSAGE_HEALTH_DISEASE` (103), `MESSAGE_HEALTH_PESTILENCE` (104) —
  формат «`MESSAGE_X = N` — член C-enum `message_type`» по прецеденту
  существующих констант файла (D5); существующие функции и константы файла не
  изменяются. Верификация: все 3 константы объявлены в `city/Message.kt` с
  точными C-значениями (сверка с `city/message.h:128–130`); `mvn compile` без
  ошибок.
- [x] 2.3 Добавить в `game/Tutorial.kt` заглушку `tutorialOnDisease()` — C
  `tutorial_on_disease` (`game/tutorial.c:197–200`): no-op, KDoc по правилу
  stubs-and-markers.md — слово **заглушка**, C-файл, что делает C (выставляет
  `data.tutorial3.disease = 1`), последствия (флаг болезни обучения 3 не
  выставляется — обучение не реагирует на эпидемию); существующие функции
  файла не изменяются (D4). Верификация: функция объявлена в
  `game/Tutorial.kt`; KDoc содержит **заглушку** и последствия; `mvn compile`
  без ошибок.
- [x] 2.4 Добавить в `scenario/Property.kt` заглушку `scenarioIsTutorial2():
  Int` — C `scenario_is_tutorial_2` (`scenario/property.c:41–44`): возвращает
  0, KDoc по правилу stubs-and-markers.md — слово **заглушка**, C-файл, что
  делает C (`!is_custom && campaign_rank == 1`), последствия (0 — обновление
  здоровья не пропускается во втором обучении, ветка `health.c:94–98` не
  срабатывает по tutorial-2); существующие функции файла не изменяются (D4).
  Верификация: функция объявлена в `scenario/Property.kt`; KDoc содержит
  **заглушку** и последствия; `mvn compile` без ошибок.

## 3. Конвертация

- [x] 3.1 Переписать `src/main/kotlin/com/bsl90/exp/julius/city/Health.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `city/health.c` +
  `city/health.h` в один файл в C-порядке (D1, D2) — KDoc файла-заголовка;
  5 публичных top-level `fun` в C-порядке `health.c:12–148` (D2):
  `cityHealth`, `cityHealthChange`, `cityHealthUpdate`,
  `cityHealthResetHospitalWorkers`, `cityHealthAddHospitalWorkers` (существующие
  заглушки `cityHealthChange`, `cityHealthResetHospitalWorkers`,
  `cityHealthAddHospitalWorkers` заменяются реальными реализациями под теми же
  именами, D1); static-хелпер `cause_disease` → `private fun causeDisease` на
  своём месте в C-порядке между `cityHealthChange` и `cityHealthUpdate` (D3);
  C-`int`-параметры — `Int` (D3); сравнение уровня дома —
  `b.subtypeHouseLevel <= HouseLevel.LARGE_TENT.value` (дословно по C:
  `house_level <= HOUSE_LARGE_TENT` = 1; решение пользователя при apply,
  прецеденты `Destruction.kt:111`/`Maintenance.kt:324` с `BuildingType` —
  расхождение с C, фиксируется в KDoc), клиника — `b.data.house!!.clinic` (D3); C-логика переносится дословно с пометками в
  KDoc (D6): ранний выход при `health.value >= 40`, маска `randomByte() and
  0x3f`, принудительная эпидемия при `venusCurseActive` со сбросом флага,
  условие `chanceValue > 40 - health.value`, больные 7–10%
  (`calcAdjustWithPercentage`), `cityHealthChange(10)` при эпидемии, выбор
  сообщения ILLNESS/DISEASE/PESTILENCE, три цикла уничтожения (без клиники →
  палатки → все) с ранним выходом, фиксация здоровья 50 при населении < 200 и
  обучении 1/2, ветки здорового населения (клиника/палатка/продовольствие),
  движение к цели на ±2 с перескоком и зажимом `calcBound`; KDoc на русском у
  каждой функции (C-имя, `@param`/`@return`, расхождения с C — в KDoc).
  Верификация: файл содержит все 5 публичных функций и `private`-хелпер
  `causeDisease` в C-порядке; ни одной пометки **заглушка** в KDoc функций
  модуля; структура соответствует спеке `porting-042-city-health`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `city/Health.kt`, `city/Message.kt`,
  `game/Tutorial.kt`, `scenario/Property.kt`); при ошибках — исправить и
  повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/health.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.