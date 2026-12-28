# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Существующий `building/List.kt` — заглушка частичного переноса:** KDoc
файла прямо помечен «Заглушка (частичный перенос)»: перенесены только
`buildingListLargeClear` / `buildingListLargeAdd` / `buildingListLargeSize` /
`buildingListLargeItems` и приватный `object BuildingLargeList`
(`size` + `items: IntArray(2000)`). Не перенесены: малый список, список
горящих и сериализация. Файл переписывается целиком; `object
BuildingLargeList` сохраняется как есть (паттерн состояния уже принят в файле).

**Зависимости (проверены):**
- `core/Buffer.kt`: класс `Buffer` с методами `writeI16` / `readI16` /
  `writeI32` / `readI32` — все четыре уже существуют (заглушки до порта
  `core/buffer.c`: запись no-op, чтение возвращает 0). Новых заглушек
  изменение не требует.
- Вызывающий код: `building/HousePopulation.kt` зовёт
  `buildingListLargeClear(0)` / `buildingListLargeAdd(i)` /
  `buildingListLargeSize()` / `buildingListLargeItems()` — сигнатуры
  существующих функций сохраняются, правок не требует.

**Особенности C-модуля (`building/list.c`, 126 строк):**
- 3 константы: `MAX_SMALL = 500`, `MAX_LARGE = 2000`, `MAX_BURNING = 500`;
- одно static-состояние — структура `data` с тремя вложенными структурами:
  `small { size; items[500] }`, `large { size; items[2000] }`,
  `burning { size; items[500]; total }`;
- 14 публичных функций: по 4 на список (clear/add/size/items) +
  `building_list_save_state` / `building_list_load_state`;
- **разная политика переполнения** (ключевая особенность модуля):
  - `small_add`: пишет `items[size++]`, затем если `size >= MAX_SMALL` —
    `size = MAX_SMALL − 1` (последняя запись перезаписывается следующим
    добавлением);
  - `large_add`: пишет только если `size < MAX_LARGE` (переполнение молча
    отбрасывается);
  - `burning_add`: `total++` **всегда** (до записи), затем как у малого —
    запись с клампом размера;
- `large_clear(clear_entries)`: `size = 0` всегда, `memset` массива — только
  при ненулевом аргументе;
- `save_state`: пишет **все** ячейки массивов (500 + 2000 + 500 i16) и два
  i32 (`total`, затем `size`) — независимо от текущих размеров;
  `load_state` — зеркально;
- C-вызывающие модули малого и горящего списков (`game/tick.c` и др.) ещё не
  портированы — Kotlin-вызывающих кода для новых функций пока нет.

## Goals / Non-Goals

**Goals:**
- Точный перенос семантики `list.c` в один Kotlin-файл: тот же порядок
  функций (C-порядок), те же границы и клампы при переполнении, тот же
  порядок и ширина полей сериализации;
- Сохранение сигнатур четырёх `buildingListLarge*`-функций (совместимость с
  `HousePopulation.kt` без правок);
- Компилируемый проект и `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реальная реализация методов `Buffer` (появится с портом `core/buffer.c`);
- Исправление «странной» политики переполнения малого и горящего списков
  (клампы `MAX − 1` сохраняются как в C, фиксируются в KDoc);
- Портирование C-вызывающих модулей (`game/tick.c` и др.);
- Разделение состояния на несколько файлов (правило задачи: один файл).

## Decisions

### D1: `List.kt` переписывается целиком

KDoc существующего файла помечен «Заглушка (частичный перенос)» → стратегия
«переписать» (правило 2 задачи `.agents/tasks/buildinng_list.md`). Перенос
большого списка в новом файле выполняется заново в полном C-порядке (не
«дописывается» вокруг существующего кода) — файл строится от констант до
`buildingListLoadState` по порядку C-источника.

### D2: Состояние — три приватных object по образцу `BuildingLargeList`

C-структура `data` с тремя вложенными структурами represent-ится тремя
приватными object: `BuildingSmallList` (`size`, `items: IntArray(MAX_SMALL)`),
`BuildingLargeList` (без изменений — уже есть в файле), `BuildingBurningList`
(`size`, `items: IntArray(MAX_BURNING)`, `total`). Альтернатива — один
`object BuildingListData` с вложенными object: отклонена — существующий
паттерн в файле плоский (`BuildingLargeList`), вложенность добавила бы
префиксацию без выигрыша. Альтернатива — `IntArray`-поля в одном object:
отклонена (три списка с независимыми размерами читаются лучше раздельно).

### D3: Зависимость от `Buffer` — без новых заглушек

`building_list_save_state` / `building_list_load_state` используют
`buffer_write_i16` / `buffer_read_i16` / `buffer_write_i32` /
`buffer_read_i32` — все четыре метода уже есть в `core/Buffer.kt` (заглушки).
Группа «зависимости и заглушки» в тасках — проверочная: убедиться, что
методы существуют и подписи совпадают; новых файлов и правок нет. Методы
вызываются как методы `Buffer` (`small.writeI16(...)`), по образцу
`BuildingState.kt`.

### D4: Top-level функции, C-порядок объявлений

Соглашение скилла `convert-c-to-kotlin`: top-level `fun` с префиксом модуля.
Порядок файла: KDoc файла → константы `MAX_SMALL` / `MAX_LARGE` /
`MAX_BURNING` → `BuildingSmallList` → `buildingListSmallClear` →
`buildingListSmallAdd` → `buildingListSmallSize` → `buildingListSmallItems`
→ `BuildingLargeList` → `buildingListLargeClear` → `buildingListLargeAdd` →
`buildingListLargeSize` → `buildingListLargeItems` → `BuildingBurningList` →
`buildingListBurningClear` → `buildingListBurningAdd` →
`buildingListBurningSize` → `buildingListBurningItems` →
`buildingListSaveState` → `buildingListLoadState`.

### D5: Сигнатуры

- `buildingListSmallAdd(buildingId: Int)` / `buildingListLargeAdd(buildingId:
  Int)` / `buildingListBurningAdd(buildingId: Int)` — C `int building_id`;
- `buildingListLargeClear(clearEntries: Int)` — C `int clear_entries`,
  проверка `!= 0` (сигнатура существующая — сохраняется);
- `buildingListSmallSize()` / `buildingListLargeSize()` /
  `buildingListBurningSize()`: `Int`;
- `buildingListSmallItems()` / `buildingListLargeItems()` /
  `buildingListBurningItems()`: `IntArray` — C `const int *` → `IntArray`
  (образец — существующий `buildingListLargeItems`; значимы элементы
  `0 until size`);
- `buildingListSaveState(small: Buffer, large: Buffer, burning: Buffer,
  burningTotals: Buffer)` / `buildingListLoadState(...)` — C `buffer *` →
  `Buffer` (мутируемые параметры).

### D6: Политика переполнения — точный перенос C-клампов

Кламп `size = MAX − 1` после записи в малом и горящем списках сохраняется
дословно (включая то, что следующая запись перезаписывает последнюю позицию)
— правило скилла «баг/особенность C сохрани и опиши в KDoc». В KDoc
`buildingListBurningAdd` фиксируется, что `total` увеличивается при каждом
вызове, даже когда размер уже клампится (счётчик всех добавлений, а не
записей в массиве).

## Risks / Trade-offs

- [`Buffer` — заглушка] → `buildingListSaveState` / `buildingListLoadState`
  фактически no-op (запись ничего не пишет, чтение возвращает 0) до порта
  `core/buffer.c`. Принимается: та же категория ограничения, что у других
  сериализуемых модулей (`BuildingState.kt`); побайтовая совместимость сейва
  не достигается до порта буфера. Зафиксировать в KDoc функций.
- [Кламп `MAX − 1` в малом/горящем списках выглядит как баг] → сохраняется
  дословно (D6); риск — будущий «фикс» без сверки с C. Митигация: KDoc со
  ссылкой на строки C-источника.
- [`total` в горящем списке растёт без ограничения] → C-поведение
  (`total++` до записи, без клампа); сохраняется дословно, KDoc фиксирует.
- [Переписывание `List.kt` целиком] → риск потерять совместимость с
  `HousePopulation.kt`. Митигация: сигнатуры четырёх `buildingListLarge*`
  зафиксированы в D5 и в таске 3.1; проверка компиляцией в таске 4.1.

## Migration Plan

1. Предварительные проверки: маркер `original/src/building/list.done`
   отсутствует (иначе — стоп с сообщением); `List.kt` — заглушка частичного
   переноса → стратегия «переписать».
2. Проверка зависимостей: `core/Buffer.kt` содержит `writeI16` / `readI16` /
   `writeI32` / `readI32` (ожидаемо: да, заглушки) → новых заглушек нет.
3. Переписанный `List.kt` (один файл, D1–D6).
4. `mvn compile` до зелёной сборки; маркер `original/src/building/list.done`.
5. После выполнения — архивация change (`openspec archive`).

Откат: вернуть `List.kt` из git (заглушка частичного переноса), удалить
маркер `original/src/building/list.done`.

## Open Questions

Нет.