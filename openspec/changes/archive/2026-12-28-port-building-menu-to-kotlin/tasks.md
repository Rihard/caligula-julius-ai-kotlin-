# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/building/menu.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/building/Menu.kt`: отсутствует /
  заглушка (KDoc «заглушка») / реализован. Верификация: файл прочитан,
  стратегия для группы 3 выбрана (ожидаемо: заглушка → переписать, D10).

## 2. Зависимости и заглушки

- [x] 2.1 `building/Type.kt` (существующий файл): добавить в enum
  `BuildingType` три значения `MENU_FARMS(2)`, `MENU_RAW_MATERIALS(3)`,
  `MENU_WORKSHOPS(4)` (`building/type.h:14–16`) по возрастанию value — между
  `NONE(0)` и `ROAD(5)`; KDoc каждого со ссылкой на C-константу и назначением
  (пункт-заголовок подменю «фермы»/«сырьё»/«мастерские», D11). Верификация:
  файл содержит все три значения, других изменений в файле нет.
- [x] 2.2 `core/Config.kt` (существующий файл): добавить константу
  `CONFIG_UI_ALLOW_CYCLING_TEMPLES = 11` (`core/config.h:18`, 12-й элемент
  enum `config_key`) рядом с `CONFIG_UI_VISUAL_FEEDBACK_ON_DELETE = 10`; KDoc
  со ссылкой на строку C и позицией в enum (D9). Верификация: файл содержит
  константу, других изменений нет.
- [x] 2.3 `city/Buildings.kt` (существующий файл): добавить заглушку
  `cityBuildingsTriumphalArchAvailable(): Int = 0` рядом с
  `cityBuildingsBuildTriumphalArch` (`city/buildings.c:112–115` — сравнение
  `triumphal_arches_available > triumphal_arches_placed`); KDoc «заглушка» со
  ссылкой на `city/buildings.h:26` и последствием (пункт `TRIUMPHAL_ARCH`
  выключен в меню, D7/D11). Верификация: файл содержит функцию, других
  изменений нет.
- [x] 2.4 `empire/City.kt` (существующий файл): добавить заглушку
  `empireCanProduceResourcePotentially(resource: Int): Int = 0` рядом с
  `empireCanProduceResource` (`empire/city.h:36`); KDoc «заглушка» со ссылкой
  на строку C и последствием (все пять мастерских выключены в меню, D8/D11).
  Верификация: файл содержит функцию, других изменений нет.
- [x] 2.5 `game/Tutorial.kt` (существующий файл): добавить enum
  `TutorialBuildButtons(val value: Int)` со всеми семью значениями
  `TUT_BUILD_NORMAL(0)`, `TUT1_BUILD_START(1)`, `TUT1_BUILD_AFTER_FIRE(2)`,
  `TUT1_BUILD_AFTER_COLLAPSE(3)`, `TUT2_BUILD_START(4)`,
  `TUT2_BUILD_UP_TO_250(5)`, `TUT2_BUILD_UP_TO_450(6)`,
  `TUT2_BUILD_AFTER_450(7)` (`game/tutorial.h:12–21`) и заглушку
  `tutorialGetBuildButtons(): Int = TUT_BUILD_NORMAL.value`
  (`game/tutorial.h:27`); KDoc каждого значения и функции со ссылкой на C и
  последствием (всегда обычный режим меню, D5/D11). Верификация: файл содержит
  enum и функцию, других изменений нет.
- [x] 2.6 `scenario/Building.kt` (**новый файл**): создать заглушку
  `scenarioBuildingAllowed(buildingType: Int): Int = 1` (порт
  `scenario/building.h:4`; C-дефолт сценария — всё разрешено,
  `scenario/editor.c:50`); KDoc-шапка файла и функции «заглушка» со ссылкой на
  C и последствием (сценарные ограничения меню не действуют, D6/D11).
  Верификация: файл существует в пакете `com.bsl90.exp.julius.scenario`,
  других файлов не затронут.

## 3. Конвертация

- [x] 3.1 Переписать
  `src/main/kotlin/com/bsl90/exp/julius/building/Menu.kt` по скиллу
  `convert-c-to-kotlin`: полный перенос `menu.c` + `menu.h` в один файл в
  C-порядке (D10) — `enum class BuildMenuGroup` с 18 значениями (D1),
  `const val BUILD_MENU_ITEM_MAX = 30`, `private val MENU_BUILDING_TYPE`
  (18×30, терминаторы 0, дословный C-порядок строк `menu.c:11–40`, D2),
  `private val menuEnabled` (18×30 нулей) и `private var changed = 1` (D2);
  8 публичных функций (`buildingMenuEnableAll`, `buildingMenuUpdate`,
  `buildingMenuCountItems`, `buildingMenuNextIndex`, `buildingMenuType`,
  `buildingMenuForType`, `buildingMenuIsEnabled`, `buildingMenuHasChanged`) и
  15 приватных хелперов (`enableHouse`, `enableClear`,
  `enableCyclingTemplesIfAllowed`, `enableIfAllowed`, `disableRaw`,
  `disableFinished`, `enableNormal`, `enableTutorial1Start`,
  `enableTutorial1AfterFire`, `enableTutorial1AfterCollapse`,
  `enableTutorial2Start`, `enableTutorial2UpTo250`, `enableTutorial2UpTo450`,
  `enableTutorial2After450`, `disableResources`) с сохранением C-особенностей:
  указатель `int *enabled` → `IntArray` + индекс слота (D3), `Int`-параметры
  вместо enum (D4), остановка `nextIndex` на терминаторе, −1 в `forType`,
  read-and-clear `hasChanged`, пересчёт подменю 0–11 с нуля и 12–17 с единицы,
  запись слота 0 подменю 15/16 по настройке циклических храмов; KDoc каждой
  функции и переменной со ссылками на C-строки и последствиями заглушек
  зависимостей (D11). Верификация: файл содержит все 23 объявления + enum +
  таблицу, структура соответствует спеке `building-menu`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка без
  ошибок; при ошибках — исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/building/menu.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более нигде
  не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.