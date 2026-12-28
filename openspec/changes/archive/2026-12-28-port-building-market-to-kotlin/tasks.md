# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/building/market.done` — если
  файл существует, прервать работу и сообщить пользователю (модуль уже
  обработан). Верификация: команда выполнена, результат зафиксирован (файла
  нет — продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/building/Market.kt`: отсутствует /
  заглушка (KDoc «заглушка») / реализован. Верификация: файл прочитан,
  стратегия для группы 3 выбрана (ожидаемо: заглушка → переписать, D8).

## 2. Зависимости и заглушки

- [x] 2.1 `game/Resource.kt` (существующий файл): добавить шесть констант
  `INVENTORY_WHEAT = 0`, `INVENTORY_VEGETABLES = 1`, `INVENTORY_FRUIT = 2`,
  `INVENTORY_MEAT = 3` (`game/resource.h:39–42`) перед существующим
  `INVENTORY_WINE` и `INVENTORY_MIN_GOOD = 4`, `INVENTORY_MAX_GOOD = 8`
  (`game/resource.h:50–51`) после `INVENTORY_MAX_FOOD` — KDoc каждой со
  ссылкой на строку C и назначением слота (D9). Новых файлов-заглушек не
  требуется: `cityResourceIsStockpiled`, `buildingWarehouseGetAmount`,
  `calcMaximumDistance`, `scenarioPropertyRomeSuppliesWheat` уже существуют
  (заглушки, вызываются как есть, D10). Верификация: файл содержит все шесть
  констант, других изменений в файле нет.

## 3. Конвертация

- [x] 3.1 Переписать
  `src/main/kotlin/com/bsl90/exp/julius/building/Market.kt` по скиллу
  `convert-c-to-kotlin`: полный перенос `market.c` + `market.h` в один файл в
  C-порядке (D8) — `private data class ResourceData` с `var`-полями и
  дефолтом `distance = 40` (D1), `private fun marketData(b)` с ленивым
  созданием (D3), `buildingMarketGetMaxFoodStock`,
  `buildingMarketGetMaxGoodsStock`, `private fun updateFoodResource`
  (null-safe чтение `resourceStored` через `?: 0`, D4),
  `private fun updateGoodResource`,
  `buildingMarketGetStorageDestination` с `Array(INVENTORY_MAX) {
  ResourceData() }` (D5), диапазонами (D6) и сохранением C-особенностей:
  вино без обновления `minStock`, резервный блок «последний побеждает»,
  строгое `distance <`, сброс спроса до проверки `can_go` (D7); KDoc каждой
  функции и переменной со ссылками на C-строки и последствиями заглушек
  зависимостей (D10). Верификация: файл содержит все 7 объявлений + data
  class, структура соответствует спеке `building-market`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка без
  ошибок; при ошибках — исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/building/market.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более нигде
  не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.