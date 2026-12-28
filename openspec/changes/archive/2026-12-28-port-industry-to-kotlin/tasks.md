# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/building/industry.done` — если
  файл существует, прервать работу и сообщить пользователю (модуль уже
  обработан). Верификация: команда выполнена, результат зафиксирован (файла
  нет — продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/building/Industry.kt`: отсутствует /
  заглушка (KDoc «заглушка») / реализован. Верификация: файл прочитан,
  стратегия для группы 3 выбрана (ожидаемо: заглушка — `object Industry` с
  `buildingIsWorkshop` + две no-op top-level функции → переписать целиком,
  D4).

## 2. Зависимости и заглушки

- [x] 2.1 `scenario/Property.kt` (существующий файл): добавить константы
  `CLIMATE_CENTRAL = 0`, `CLIMATE_NORTHERN = 1`, `CLIMATE_DESERT = 2`
  (`scenario/types.h:7–9`) и заглушку `fun scenarioPropertyClimate(): Int`
  (`scenario/property.c:101`, объявление `scenario/property.h:46`) — KDoc с
  пометкой **заглушка**, ссылкой на C-функцию (читает `scenario.climate`,
  сценарные данные не портированы) и последствием (ветка северного климата в
  `buildingIndustryUpdateWheatProduction` мертва — пшеница растёт везде).
  Тело-заглушка: `CLIMATE_CENTRAL` (D1). Верификация: файл содержит три
  константы и `scenarioPropertyClimate` с пометкой заглушки, других изменений
  в файле нет.
- [x] 2.2 `game/Resource.kt` (существующий файл): добавить публичные
  константы `WORKSHOP_NONE = 0`, `WORKSHOP_OLIVES_TO_OIL = 1`,
  `WORKSHOP_VINES_TO_WINE = 2`, `WORKSHOP_IRON_TO_WEAPONS = 3`,
  `WORKSHOP_TIMBER_TO_FURNITURE = 4`, `WORKSHOP_CLAY_TO_POTTERY = 5` (enum
  `workshop_type`, `game/resource.h:55–62`) и функцию
  `fun resourceToWorkshopType(resource: Int): Int` (`game/resource.c:27–43`,
  объявление `game/resource.h:75`) — полный перенос чистого switch по
  прецеденту `resourceIsFood` (D2); KDoc файла дополнить упоминанием новых
  объявлений. Верификация: файл содержит шесть констант и
  `resourceToWorkshopType` с KDoc (без пометки заглушки — функция перенесена
  полностью), других изменений в файле нет.

## 3. Конвертация

- [x] 3.1 Переписать `src/main/kotlin/com/bsl90/exp/julius/building/Industry.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `industry.c` + `industry.h`
  в один файл в C-порядке (D6) — 11 публичных функций (`buildingIsFarm`,
  `buildingIsWorkshop`, `buildingIndustryUpdateProduction`,
  `buildingIndustryUpdateWheatProduction`, `buildingIndustryHasProducedResource`,
  `buildingIndustryStartNewProduction`, `buildingBlessFarms`,
  `buildingCurseFarms`, `buildingWorkshopAddRawMaterial`,
  `buildingGetWorkshopForRawMaterialWithRoom`,
  `buildingGetWorkshopForRawMaterial`), 2 приватных хелпера (`maxProgress`,
  `updateFarmImage`), константы `MAX_PROGRESS_RAW = 200`,
  `MAX_PROGRESS_WORKSHOP = 400`, `INFINITE = 10000`; top-level-формы (D4),
  чтение `subtype.workshop_type` через `subtypeHouseLevel` (D3), доступ к
  `data.industry!!` (D5), сигнатуры 0/1 и `MapPoint` (D7), C-циклы
  `for (i in 1 until MAX_BUILDINGS)` (D8); KDoc каждой функции и константы со
  ссылками на C-строки; C-баг `buildingWorkshopAddRawMaterial` сохранён и
  зафиксирован в KDoc. Верификация: файл содержит все 16 объявлений,
  структура соответствует спеке `building-industry`.
- [x] 3.2 `building/Animation.kt` (существующий файл): заменить вызов
  `Industry.buildingIsWorkshop(b.type)` на `buildingIsWorkshop(b.type)`
  (строка 73, D4 — `object Industry` расформирован). Верификация: в файле нет
  ссылок на `Industry.`; других изменений нет.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка без
  ошибок; при ошибках — исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/building/industry.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более нигде
  не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.