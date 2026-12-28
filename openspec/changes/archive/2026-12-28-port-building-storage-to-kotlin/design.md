# Design

## Context

См. proposal.md — Why. Аудит Kotlin-реализации (проверен по коду):

**Уже есть — использовать как есть:**
- `building/Storage.kt` — **заглушка** (все три функции помечены в KDoc
  «**заглушка**»): enum-константы `BUILDING_STORAGE_STATE_ACCEPTING/
  NOT_ACCEPTING/GETTING` (0/1/2) и `data class BuildingStorage`
  (`emptyAll: Int = 0`, `resourceState: IntArray = IntArray(RESOURCE_MAX)`)
  уже перенесены из `storage.h` и совпадают со структурой;
  `buildingStorageDelete`, `buildingStorageCreate` (всегда 0),
  `buildingStorageGet` (всегда `BuildingStorage()`) — заглушки;
- `building/Building.kt`: `buildingGet(id)` (строка 665), `MAX_BUILDINGS =
  2000` (строка 60), `Building.storageId: Int` (строка 287),
  `Building.state`, `Building.type`; потребитель `buildingDelete` →
  `buildingStorageDelete(b.storageId)` (строка 822);
- `building/BuildingState.kt`: `enum BuildingState(val value: Int)` с
  `UNUSED(0)`; `RESOURCE_MAX = 16`;
- `building/Type.kt`: `enum BuildingType(val value: Int)` с `GRANARY(71)`,
  `WAREHOUSE(72)`;
- `game/Resource.kt`: `RESOURCE_MIN = 1`;
- `core/Buffer.kt`: класс `Buffer` с членами `writeI32`, `readI32`,
  `writeU8`, `readU8`, `skip(count)` — полный набор для save/load уже
  портирован;
- потребители: `ConstructionBuilding.kt:327,463` (`b.storageId =
  buildingStorageCreate()`), `Granary.kt` (семь вызовов
  `buildingStorageGet`).

**Состояние порта:**
- `building/Storage.kt` — заглушка → переписывается;
- `original/src/building/storage.done` — отсутствует → продолжаем.

**Зависимости:**
- `storage.c` включает `building/building.h` (вызывает `building_get`) и
  `core/buffer.h` (save/load) — обе зависимости портированы;
  `storage.h` включает `core/buffer.h` и `game/resource.h`
  (`RESOURCE_MIN`/`RESOURCE_MAX`) — портированы. **Новых файлов зависимостей
  и заглушек не требуется.**

**Особенности C-модуля:**
- static-состояние: `struct data_storage { int in_use; int building_id;
  building_storage storage; }` и `static struct { struct data_storage
  storages[200]; } data` (`storage.c:9–17`); `MAX_STORAGES = 200`
  (`storage.c:7`);
- все C-циклы по таблице идут с индекса 1 (слот 0 — sentinel, не
  используется), кроме save/load (0..199);
- `building_storage_get` возвращает `const building_storage *` — указатель
  на элемент static-массива; C-потребители (`granary.c`) мутируют
  состояние через него;
- save/load: на каждую ячейку — неиспользуемый i32 (пишется 0 /
  пропускается), `building_id` (i32), `in_use` (u8), `empty_all` (u8),
  `RESOURCE_MAX` состояний ресурсов (u8), 6 неиспользуемых байтов;
- `building_storage_accept_none` идёт по `RESOURCE_MIN..RESOURCE_MAX − 1`,
  а save/load — по `0..RESOURCE_MAX − 1` (C-особенность, сохраняется);
- известный дефект `Buffer.checkSize` (`type-mapping.md`): модуль пишет в
  буфер больше одного значения — отметить в KDoc.

## Goals / Non-Goals

**Goals:**
- Точный перенос `storage.c` + `storage.h` в один Kotlin-файл: static-
  таблица из 200 ячеек, 11 публичных функций в C-порядке, побайтовая
  совместимость save/load с C-раскладкой;
- Компилируемый проект и `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Порт C-вызывающих `window/building/distribution.c`, `game/file.c`,
  `game/file_io.c`, `game/undo.c`, `game/file_editor.c` — они получат
  реальные ячейки сами, при своих портах;
- Исправление дефекта `Buffer.checkSize` (отдельная задача — `core/buffer.c`);
- Обновление KDoc-«Последствие заглушки» в `Granary.kt`/`Building.kt` —
  это файлы других модулей (правило «одна таска — один файл»); чистка
  KDoc-ссылок на заглушки — при их портах/ревью.

## Decisions

### D1: `BuildingStorage` и константы состояний — остаются как есть

`data class BuildingStorage` (`emptyAll: Int`, `resourceState: IntArray`)
и три константы `BUILDING_STORAGE_STATE_*` уже совпадают с
`building/storage.h:15–27`: 2 поля в C-порядке, нулевые дефолты =
нулевое состояние static-таблицы. Переписываются только функции-заглушки
и добавляется static-таблица ячеек. `emptyAll` остаётся `Int`, не
`Boolean`: C-значение 0/1 переносится как есть (`type-mapping.md`:
«Int везде»), а `toggle_empty_all` вычисляет `1 − empty_all` арифметически.

### D2: Static-таблица → `private data class DataStorage` + `private object StorageData`

C `static struct { struct data_storage storages[200]; } data` →
приватный holder-класс ячейки `DataStorage` (C `struct data_storage`:
`inUse: Int`, `buildingId: Int`, `storage: BuildingStorage`) и
`private object StorageData { val storages: Array<DataStorage> }` из 200
элементов — форма 3 конвенции (`module-conventions.md`: несколько
связанных static-полей → `private object`; прецеденты — `BuildingList`,
`BuildingExtraState` в `Building.kt`). Видимость `private` — прямое
соответствие C-`static`: доступ только через функции модуля. Альтернатива
— три отдельных `private var`-массива (`inUse`, `buildingId`,
`resourceState`) — отклонена: ломает сверку с C-структурой `data_storage`
и усложняет `memset`-операции (clear/create).

### D3: `buildingStorageGet` — возврат элемента таблицы, а не копии

Аналог C `&data.storages[storage_id].storage` (указатель на элемент
static-массива; `type-mapping.md`: «функции, возвращающие `T*`, обычно
возвращают элемент массива»). `BuildingStorage` — mutable `data class`,
поэтому возврат элемента сохраняет и мутационную семантику C-потребителей
(`granary.c` мутирует `resource_state` через указатель). Текущая
заглушка возвращает новый экземпляр — после порта это исправление
поведения (цель порта). Проверка границ не добавляется (C не проверяет);
расхождение (C-UB vs `IndexOutOfBoundsException`) фиксируется в KDoc.
Альтернатива — `copy()` результата: отклонена (отвязка от таблицы, как
если бы C возвращал значение структуры).

### D4: Функции — top-level `fun`, порядок C-файла

Все 11 функций — форма 1 (top-level `fun`, C-функции без собственного
состояния; состояние — в `StorageData`, D2). Имена — camelCase с
сохранением префикса модуля: `building_storage_clear_all` →
`buildingStorageClearAll` и т.д. Порядок объявлений в файле — канонический
(`module-conventions.md`): KDoc-шапка → константы состояний (из `.h`) →
`data class BuildingStorage` (из `.h`) → `private data class DataStorage`
+ `private object StorageData` (C `storage.c:9–17`) → публичные функции в
порядке `.c`: `buildingStorageClearAll`, `buildingStorageResetBuildingIds`,
`buildingStorageCreate`, `buildingStorageRestore`, `buildingStorageDelete`,
`buildingStorageGet`, `buildingStorageToggleEmptyAll`,
`buildingStorageCycleResourceState`, `buildingStorageAcceptNone`,
`buildingStorageSaveState`, `buildingStorageLoadState`.

### D5: Save/load — методы `Buffer`, раскладка байт дословно

Параметр `buffer *buf` → `buf: Buffer` (`type-mapping.md`: «Если в C
функция принимает `struct buffer *`, в Kotlin параметр — `buffer: Buffer`»).
Вызовы — методы класса: `buffer_write_i32(buf, v)` → `buf.writeI32(v)`,
`buffer_skip(buf, n)` → `buf.skip(n)`. Раскладка на ячейку переносится
дословно (`storage.c:106–117` ↔ `storage.c:122–131`): `writeI32(0)` /
`skip(4)` (неиспользуемое целое), `buildingId` (i32), `inUse` (u8),
`emptyAll` (u8), `RESOURCE_MAX` u8 состояний ресурсов, `writeU8(0)` ×6 /
`skip(6)` (неиспользуемые состояния). Цикл — по всем 200 ячейкам, включая
слот 0 (C-особенность: save/load не пропускают sentinel). Известный
дефект `Buffer.checkSize` (мультзапись) — примечание в KDoc
(`type-mapping.md`).

## Risks / Trade-offs

- [Расхождение байтов save/load с C] → повреждение совместимости сохранений.
  Принимается: верификация — построчная сверка последовательности
  `buffer_write_*`/`buffer_skip` с `storage.c:104–132` и успешная
  компиляция; тесты сериализации — вне объёма (критерий — компиляция).
- [`buildingStorageGet` возвращает элемент таблицы, а не копию] →
  вызывающий код может мутировать ячейку через результат. Принимается: та
  же семантика, что у C-указателя (D3); текущие потребители `Granary.kt`
  читают состояние.
- [`inUse`/`buildingId` как `Int`, а не `Boolean`] → флаги C хранятся
  числами. Принимается: `type-mapping.md` («Int везде»); `inUse`
  сериализуется как u8 (`(uint8_t) in_use`), `Boolean` потребовал бы
  приведений в save/load.
- [Изменение поведения потребителей] → `buildingStorageCreate` возвращает
  реальный id (было 0), `buildingStorageGet` — реальное состояние (было
  дефолтное). Принимается: это цель порта; C-потребители ведут себя
  именно так.
- [Устаревшие KDoc-ссылки на заглушки в `Granary.kt`/`Building.kt`] →
  «Последствие заглушки» в KDoc потребителей станет неточной.
  Принимается: правило «одна таска — один файл»; чистка — при портах
  этих модулей (Non-Goals).

## Migration Plan

1. Предварительные проверки: маркер `storage.done` отсутствует (иначе
   стоп); `Storage.kt` — заглушка → стратегия «переписать».
2. Зависимости: проверка, что `buildingGet`/`Building`/`MAX_BUILDINGS`/
   `BuildingState.UNUSED`/`BuildingType`/`RESOURCE_MIN`/`RESOURCE_MAX`/
   `Buffer` портированы и новых заглушек не нужно.
3. `building/Storage.kt` — полный порт (один файл, C-порядок, D1–D5).
4. `mvn compile` до зелёной сборки; маркер
   `original/src/building/storage.done`.
5. После выполнения — архивация change (`openspec archive`).

Откат: вернуть `Storage.kt` к заглушке и удалить маркер (git).

## Open Questions

Нет.