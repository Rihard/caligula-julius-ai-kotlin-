# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/building/list.done` — если
  файл существует, прервать работу и сообщить пользователю (модуль уже
  обработан). Верификация: команда выполнена, результат зафиксирован (файла
  нет — продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/building/List.kt`: отсутствует /
  заглушка (KDoc «заглушка») / реализован. Верификация: файл прочитан,
  стратегия для группы 3 выбрана (ожидаемо: заглушка частичного переноса —
  только `buildingListLarge*` + `object BuildingLargeList` → переписать
  целиком, D1).

## 2. Зависимости и заглушки

- [x] 2.1 `core/Buffer.kt` (проверка существующего файла): убедиться, что
  класс `Buffer` содержит методы `writeI16(Int)`, `readI16(): Int`,
  `writeI32(Int)`, `readI32(): Int` (нужны для `buildingListSaveState` /
  `buildingListLoadState`, D3). Ожидаемо: все четыре есть (заглушки до порта
  `core/buffer.c`) → новых заглушек не требуется, файл не меняется. Верификация:
  все четыре метода найдены в файле; при отсутствии любого — добавить его как
  заглушку с пометкой **заглушка** в KDoc (единственная правка файла).

## 3. Конвертация

- [x] 3.1 Переписать `src/main/kotlin/com/bsl90/exp/julius/building/List.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `list.c` + `list.h` в один
  файл в C-порядке (D4) — 14 публичных функций (`buildingListSmallClear`,
  `buildingListSmallAdd`, `buildingListSmallSize`, `buildingListSmallItems`,
  `buildingListLargeClear`, `buildingListLargeAdd`, `buildingListLargeSize`,
  `buildingListLargeItems`, `buildingListBurningClear`, `buildingListBurningAdd`,
  `buildingListBurningSize`, `buildingListBurningItems`,
  `buildingListSaveState`, `buildingListLoadState`), константы `MAX_SMALL = 500`,
  `MAX_LARGE = 2000`, `MAX_BURNING = 500`; три приватных object состояния
  (`BuildingSmallList`, `BuildingLargeList`, `BuildingBurningList` с `total`,
  D2); сигнатуры по D5 (включая сохранение существующих четырёх
  `buildingListLarge*` — их зовёт `HousePopulation.kt`); точный перенос
  политики переполнения (клампы `MAX − 1` у малого и горящего, молчаливый
  сброс у большого, `total++` до записи у горящего, D6); сериализация всех
  ячеек массивов и порядка `total` → `size` (D5); KDoc каждой функции,
  константы и object со ссылками на C-строки; KDoc файла — снять пометку
  «заглушка». Верификация: файл содержит все 14 функций, 3 константы и
  3 object; структура соответствует спеке `building-list`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка без
  ошибок; при ошибках — исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/building/list.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более нигде
  не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.