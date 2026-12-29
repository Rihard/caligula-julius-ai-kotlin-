# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/labor.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Labor.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация:
  чтение KDoc файла выполнено, состояние зафиксировано (ожидаемо: заглушка —
  `LaborCategoryData` перенесён полностью, `cityLaborWorkersNeeded` (возврат
  0) и `cityLaborCalculateWorkers` (no-op) — **заглушки**, остальные 14
  публичных функций и 9 static-хелперов отсутствуют → переписывание, D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): глобал `cityData` — `city/DataPrivate.kt:1777`; подструктура
  `labor` (`CityDataLabor`: `wages`, `wagesRome`, `workersAvailable`,
  `workersEmployed`, `workersUnemployed`, `workersNeeded`,
  `unemploymentPercentage`, `unemploymentPercentageForSenate`,
  `categories: Array<LaborCategoryData>`) — `DataPrivate.kt:707–733,1722`;
  подструктура `population` (`percentagePlebs`, `workingAge`) —
  `DataPrivate.kt:656,593,1719`; подструктура `resource` (`mothballed`) —
  `DataPrivate.kt:1235,1749`; `buildingGet`, `MAX_BUILDINGS`, поля `Building`
  (`type`, `state`, `outputResourceId`, `housesCovered`, `laborCategory`,
  `percentageHousesCovered`, `numWorkers`, `prevPartBuildingId`) —
  `building/Building.kt:678,60,92–249`; `BuildingState.IN_USE` —
  `building/BuildingState.kt`; `BuildingType.HIPPODROME/WHEAT_FARM/
  POTTERY_WORKSHOP` — `building/Type.kt:140,344,386`;
  `ModelRegistry.modelGetBuilding` с `ModelBuilding.laborers` —
  `building/Model.kt:369,67`; `Calc.calcPercentage`, `calcBound`,
  `calcAdjustWithPercentage` — `core/Calc.kt:16,134,156`. Ожидаемо: всё
  перечислено присутствует; отсутствуют `randomByteAlt`, `gameTimeYear`,
  `scenarioPropertyStartYear`, `cityPopulationPeopleOfWorkingAge`,
  `cityMessagePostWithMessageDelay` и константы `MESSAGE_CAT_WORKERS_NEEDED`/
  `MESSAGE_WORKERS_NEEDED` — заглушки/константы в тасках 2.2–2.6 (D6).
  Верификация: каждая зависимость найдена в своём файле-владельце (имя и
  строка зафиксированы); поиск по `src/main/kotlin` подтверждает отсутствие
  существующих объявлений у пяти заглушек и двух констант; список `#include`
  `labor.c` сверен с фактическими зависимостями.
- [x] 2.2 Добавить в `core/Random.kt` заглушку `randomByteAlt(): Int` — C
  `random_byte_alt` (`core/random.h:38`; `core/random.c:62–65` — возврат
  `data.random2_7bit`): возвращает 0, KDoc по правилу stubs-and-markers.md —
  слово **заглушка**, C-файл, что делает C, последствия (`randomByteAlt() & 3`
  = 0 — ставка Rome меняется на 1, не 1–4, за вызов); существующая функция
  `randomByte` файла не изменяется (D6). Верификация: функция объявлена в
  `core/Random.kt`; KDoc содержит **заглушку** и последствия; `mvn compile`
  без ошибок.
- [x] 2.3 Добавить в `game/Time.kt` заглушку `gameTimeYear(): Int` — C
  `game_time_year` (`game/time.h:24`; `game/time.c:35–38` — возврат
  `data.year`): возвращает 0, KDoc по правилу stubs-and-markers.md — слово
  **заглушка**, C-файл, что делает C, последствия (0 — условие сообщения
  `gameTimeYear() >= scenarioPropertyStartYear()` в `checkEmployment`
  превращается в `0 >= 0`); существующие функции `gameTimeDay`/`gameTimeMonth`
  файла не изменяются (D6). Верификация: функция объявлена в `game/Time.kt`;
  KDoc содержит **заглушку** и последствия; `mvn compile` без ошибок.
- [x] 2.4 Добавить в `scenario/Property.kt` заглушку
  `scenarioPropertyStartYear(): Int` — C `scenario_property_start_year`
  (`scenario/property.h:48`; `scenario/property.c:106–109` — возврат
  `scenario.start_year`): возвращает 0, KDoc по правилу stubs-and-markers.md
  — слово **заглушка**, C-файл, что делает C, последствия (0 — сообщение о
  нехватке работников публикуется независимо от стартового года сценария);
  существующие функции файла не изменяются (D6). Верификация: функция
  объявлена в `scenario/Property.kt`; KDoc содержит **заглушку** и
  последствия; `mvn compile` без ошибок.
- [x] 2.5 Добавить в `city/Population.kt` заглушку
  `cityPopulationPeopleOfWorkingAge(): Int` — C
  `city_population_people_of_working_age` (`city/population.h:41`;
  `city/population.c:205–211` — сумма децениев 2–4 из `at_age`): возвращает 0,
  KDoc по правилу stubs-and-markers.md — слово **заглушка**, C-файл, что
  делает C, последствия (0 → `workingAge = 0` → `workersAvailable = 0` —
  работники не распределяются до переноса `city/population.c`); существующие
  функции файла не изменяются (D6). Верификация: функция объявлена в
  `city/Population.kt`; KDoc содержит **заглушку** и последствия;
  `mvn compile` без ошибок.
- [x] 2.6 Добавить в `city/Message.kt` 2 константы и заглушку функции — C
  `city_message_post_with_message_delay` (`city/message.h:170`;
  `city/message.c:212–229` — задержка по категории через `data.message_delay`,
  спецслучай fishing/no-working-dock через `message_count` (баг оригинала),
  публикация через `city_message_post`): константы `MESSAGE_CAT_WORKERS_NEEDED
  = 8` (член C-enum `message_category`, `city/message.h:12`) и
  `MESSAGE_WORKERS_NEEDED = 37` (член C-enum `message_type`,
  `city/message.h:65`) — формат «`MESSAGE_X = N` — член C-enum» по прецеденту
  существующих констант файла (D6); заглушка `cityMessagePostWithMessageDelay
  (category: Int, usePopup: Int, messageType: Int, delay: Int)` — пустое тело,
  KDoc по правилу stubs-and-markers.md — слово **заглушка**, C-файл, что
  делает C, последствия (сообщение `MESSAGE_WORKERS_NEEDED` не публикуется);
  существующие функции и константы файла не изменяются (D6). Верификация:
  обе константы объявлены с точными C-значениями (сверка с
  `city/message.h:12,65`); функция объявлена с сигнатурой C-заголовка
  `message.h:170`; KDoc содержит **заглушку** и последствия; `mvn compile`
  без ошибок.

## 3. Конвертация

- [x] 3.1 Переписать `src/main/kotlin/com/bsl90/exp/julius/city/Labor.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `city/labor.c` +
  `city/labor.h` в один файл в C-порядке (D1, D2) — KDoc файла-заголовка;
  `MAX_CATS = 10` (`#define` → `const val`); тип `LaborCategoryData`
  сохраняется как есть, структура сверяется построчно с `labor.h:4–10`
  (5 полей, все `var: Int = 0`), обновляется только KDoc (D7); enum
  `labor_category` → `private enum class LaborCategory(val value: Int)` с
  9 членами без префикса и значениями 0–8 (D3); таблицы
  `CATEGORY_FOR_BUILDING_TYPE` (130 записей, сверка с `labor.c:27–41`) и
  `DEFAULT_PRIORITY` (9 записей, `private data class DefaultPriority`) —
  `private val` (D3); `startBuildingId` — `private var = 1` (D5); 16 публичных
  top-level `fun` + 9 `private fun` static-хелперов в C-порядке
  `labor.c:58–513` (D2): `cityLaborWorkersNeeded` и
  `cityLaborCalculateWorkers` заменяют существующие заглушки под теми же
  именами (их вызывают `building/ConstructionWarning.kt:212` и
  `building/HousePopulation.kt:118`); геттер `cityLaborCategory` возвращает
  ссылку `cityData.labor.categories[category]` — семантика C-указателя
  (D4); C-логика переносится дословно с пометками в KDoc (D8): границы циклов
  по 9 категорий при `MAX_CATS = 10` (`labor.c:211,230,254,488,503`),
  guard-счётчик round-robin (`labor.c:224–251`), redundant-ветви
  сенаторского задержки (`labor.c:269–275`), сообщение при переходе
  `workers_needed` из 0 в >0 (`labor.c:281–285`), ротация водных зданий
  через `startBuildingId` (`labor.c:325–354`), двупроходное распределение
  не-водных зданий с переиспользованием `category_workers_needed`
  (`labor.c:399`) и пропуском военных (`labor.c:415`), четыре ветви сдвига
  приоритета (`labor.c:463–486`), `randomByteAlt() & 3` (`labor.c:104,116`),
  диапазон типа `WHEAT_FARM..POTTERY_WORKSHOP` (`labor.c:134`), ипподром с
  `prevPartBuildingId` (`labor.c:151`); KDoc на русском у каждой функции,
  класса и таблицы (C-имя, `@param`/`@return`, расхождения с C — в KDoc).
  Верификация: файл содержит `MAX_CATS`, `LaborCategoryData`,
  `LaborCategory`, обе таблицы, `startBuildingId`, все 16 публичных функций
  и все 9 хелперов в C-порядке; ни одной пометки **заглушка** в KDoc функций
  модуля; структура соответствует спеке `porting-044-city-labor`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `city/Labor.kt`, 5 файлов-заглушек и потребителей
  `building/ConstructionWarning.kt`, `building/HousePopulation.kt`); при
  ошибках — исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/labor.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.