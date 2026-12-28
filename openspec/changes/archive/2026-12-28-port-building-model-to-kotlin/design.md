# Design

## Context

См. proposal.md — Why. Аудит Kotlin-реализации (проверен по коду):

**Уже есть — использовать как есть:**
- `building/Type.kt`: enum `BuildingType(val value: Int)` — все типы зданий;
  `model_get_building` принимает `building_type`, в Kotlin-сигнатуре
  `ModelRegistry.modelGetBuilding(type: BuildingType)` уже так и объявлен;
- `house_level` (`building/type.h:136–156`, 20 значений 0..19) — в Kotlin
  нигде не заведён как enum: уровни дома живут как `Int`
  (`Building.subtypeHouseLevel: Int`, `ModelRegistry.modelGetHouse(level:
  Int)`) — правило «Int везде»;
- потребители `ModelRegistry` (восемь файлов пакета `building/`) — вызывают
  `modelGetBuilding`/`modelGetHouse` как есть; после порта получают те же
  нулевые модели (см. D10).

**Состояние порта:**
- `building/Model.kt` — заглушка: частичные `ModelBuilding` (5 полей из 6,
  без `desirabilityStep`) и `ModelHouse` (15 полей из 17, без `prosperity`/
  `taxMultiplier`), `ModelRegistry` возвращает экземпляры по умолчанию;
  KDoc помечен «ЗАГЛУШКА» → переписывается полным портом;
- `original/src/building/model.done` — отсутствует → продолжаем.

**Отсутствует (нужны новые файлы зависимостей):**
- `core/io.h:19`: `io_read_file_into_buffer(filepath, localizable, buffer,
  max_size)` — в `core/` нет `Io.kt` → новый файл-заглушка;
- `core/log.h:15,23`: `log_info`/`log_error` — нет `Log.kt` → новый
  файл-заглушка;
- `core/string.h:32,46`: `string_length`/`string_to_int` — нет
  `StringTools.kt` → новый файл (имя — исключение из правила CamelCase:
  `String` конфликтует со стандартным типом, `module-conventions.md`);
- `core/dir.h:10`: `NOT_LOCALIZED = 0` — константа параметра `localizable`
  у `io_read_file_into_buffer`; домашнего `core/Dir.kt` нет.

**Особенности C-модуля:**
- `model.c` — парсинг текстового `c3_model.txt` через сырые указатели:
  `const uint8_t *ptr` продвигается по буферу; `get_value(ptr, end_ptr,
  &value)` — выходной параметр `int *value` + возврат нового указателя;
- C-особенности парсера: `index_of`/`index_of_string` возвращают **1-based**
  позицию (0 — не найден), поэтому `ptr += index_of(ptr, ',', ...)` сдвигает
  указатель на 1 байт вперёд от запятой, а при её отсутствии — не сдвигается;
  `skip_non_digits` имеет safeguard 1000 итераций; `model_load` считает
  `{`-скобки с guard 200 и сверяет с 150; два пропускаемых значения у зданий
  (7-е, 8-е) и три у домов (7-е, 16-е, 17-е) пишутся в `dummy`;
- `model_get_building`/`model_get_house` — возврат `&array[i]` без проверки
  границ;
- `model_load` вызывается из `game/game.c:101` (не портирован) — в Kotlin
  вызывающих пока нет.

## Goals / Non-Goals

**Goals:**
- Точный перенос семантики `model.c` в один Kotlin-файл: тот же порядок
  объявлений (C-порядок), те же границы циклов и safeguard'ов, те же C-
  особенности (1-based `indexOf`, пропуск `dummy`, отсутствие проверки
  границ), побочные эффекты (запись в массивы моделей) и возвращаемые
  значения;
- Три файла зависимостей ядра (`core/StringTools.kt`, `core/Log.kt`,
  `core/Io.kt`) — по одному на домашний C-модуль;
- Компилируемый проект и `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Реальные реализации заглушек `core/io.c` и `core/log.c` (появятся при
  портах `core/io.c`, `core/log.c`);
- Полный порт `core/string.c` (только две чистые функции — D6);
- Портирование `game/game.c` (вызывающий `model_load`);
- Проверка границ в `modelGetBuilding`/`modelGetHouse` (C-особенность
  сохраняется).

## Decisions

### D1: Структуры → `data class` с `var`-полями (перепись заглушки)

`model_building`/`model_house` → существующие `ModelBuilding`/`ModelHouse`
переписываются полностью: `ModelBuilding` получает шестое поле
`desirabilityStep`, `ModelHouse` — `prosperity` и `taxMultiplier`. Все поля —
`var` с нулевым дефолтом (C-статик с нулевой инициализацией; `model_load`
пишет в поля — `type-mapping.md`: «все поля var, если C их присваивает»).
Порядок полей — как в C (`model.h:15–20`, `model.h:27–44`). В KDoc классов —
предупреждение про `copy()` (ловушка для элемента глобального массива).
Альтернатива — оставить `val` и заменять экземпляры через `copy()`:
отклонена (C мутирует массив на месте, `model_get_*` возвращает ссылку).

### D2: Статические массивы + API → `object ModelRegistry`

`static model_building buildings[130]` и `static model_house houses[20]` →
приватные массивы внутри существующего `object ModelRegistry`
(`private val buildings = Array(NUM_BUILDINGS) { ModelBuilding() }`,
аналогично `houses`), рядом — `modelLoad`, `modelGetBuilding`,
`modelGetHouse`. Признаки формы `object` выполнены: модуль владеет таблицами
и предоставляет операции над ними (`module-conventions.md`, форма 2);
публичный API `ModelRegistry.modelGetBuilding` уже существует — вызывающий
код не меняется. `modelLoad` — член объекта (пишет в приватные массивы).
Альтернатива — top-level `private val` массивы + top-level `fun modelLoad()`
+ тонкий объект-геттеры: отклонена (состояние и API разъезжаются по двум
местам объявления; конвенция советует `private object` для static-массивов).

### D3: Указатели → `ByteArray` + Int-индекс; `getValue` → `Pair`

Буфер `uint8_t *buffer` (malloc + memset) → `ByteArray(TMP_BUFFER_SIZE)`
(нулевой дефолт Kotlin эквивалентен memset; `free` не нужен). Указатель
`const uint8_t *ptr` → `Int`-индекс. `get_value(ptr, end_ptr, &value)` —
выходной параметр + возврат указателя → `private fun getValue(buffer:
ByteArray, ptr: Int, endPtr: Int): Pair<Int, Int>` (first — значение,
second — новая позиция); пропущенные `dummy` — `.second` без чтения
`.first`. Хелперы: `stringsEqual(buffer, a, b, len)`, `indexOfString(buffer,
needle, length)`, `indexOf(buffer, needle: Int, length)`, `skipNonDigits(
buffer, ptr)` — все возвращают Int-позиции (1-based, как в C). Альтернатива
— private data class результата: отклонена (пара из двух Int не требует
именованного типа).

### D4: `building_type` → `BuildingType`, `house_level` → `Int`

`modelGetBuilding(type: BuildingType)` — существующая сигнатура сохраняется,
индексация `buildings[type.value]`. `modelGetHouse(level: Int)` — существующая
сигнатура (прецедент: `Building.subtypeHouseLevel: Int`; enum `house_level`
в проекте не заведён). Проверка границ не добавляется: C возвращает
`&buildings[type]` без проверки; в Kotlin выход за границы даст
`IndexOutOfBoundsException` вместо неопределённого поведения — расхождение
фиксируется в KDoc.

### D5: `core/Io.kt` — заглушка `ioReadFileIntoBuffer` + `NOT_LOCALIZED`

Новый файл `core/Io.kt`: `fun ioReadFileIntoBuffer(filepath: String,
localizable: Int, buffer: ByteArray, maxSize: Int): Int = 0` — **заглушка**
(`core/io.c` не портирован; C читает файл целиком через dir/file-слой).
Значение 0 — «файл не найден»: C-вызывающий `model_load` при filesize == 0
логирует ошибку и возвращает 0 — вызывающий код ведёт себя осмысленно.
Рядом — `const val NOT_LOCALIZED = 0` (`core/dir.h:10`): домашний `core/Dir.kt`
в проекте нет, константа — часть сигнатурного API io-слоя (параметр
`localizable`); ссылка на C-строку — в KDoc. Альтернатива — отдельный файл
`core/Dir.kt` ради одной константы: отклонена (избыточный файл-заглушка).

### D6: `core/StringTools.kt` — частичный порт (чистые функции)

Новый файл `core/StringTools.kt` (имя — исключение: `String` конфликтует):
`stringLength(str: ByteArray, offset: Int): Int` (длина до терминатора 0) и
`stringToInt(str: ByteArray, offset: Int): Int` (знак `-`, максимум 8 цифр,
иначе 0 — `core/string.c:31–39,53–78`); `offset` — C-семантика указателя
`const uint8_t *str` (позиция начала строки в буфере; `get_value` вызывает
`string_to_int` с середины буфера). Обе — **полные реализации, не заглушки**:
чистые функции без зависимостей; значение, которое вернул бы C в нетронутом
состоянии, — фактический результат (`stubs-and-markers.md`, п. 3). Заглушка
с нулём молча сломала бы парсинг после порта `core/io.c` (`indexOfString`
соотнесёт маркер по первому байту, все значения — 0). KDoc файла: частичный
порт `core/string.c`, остальные функции — при порте модуля. Альтернатива —
нулевые заглушки (прецедент `calcPercentage` в `core/Calc.kt`): отклонена —
`calcPercentage` нейтрален при нулевом тотале, а здесь ноль искажает данные.

### D7: `core/Log.kt` — заглушки `logInfo`/`logError`

Новый файл `core/Log.kt`: `fun logInfo(msg: String, paramStr: String?,
paramInt: Int)` и `fun logError(...)` — no-op **заглушки** (`core/log.c` не
портирован; C пишет в журнал). `paramStr: String?` — в C `const char *`,
вызывается с `0` (NULL). Последствие: сообщения «No c3_model.txt file» и
«Model loaded» не пишутся. Альтернатива — `println`: отклонена (C-журнал —
не консоль; реальная реализация — при порте `core/log.c`).

### D8: Структура файла — C-порядок

`building/Model.kt`: KDoc-шапка файла → константы `TMP_BUFFER_SIZE = 100000`,
`NUM_BUILDINGS = 130`, `NUM_HOUSES = 20` (`model.c:10–13`) → `data class
ModelBuilding` → `data class ModelHouse` (D1) → `private val ALL_BUILDINGS`/
`ALL_HOUSES` (байтовые маркеры, `model.c:15–16`) → приватные хелперы
`stringsEqual` → `indexOfString` → `indexOf` → `skipNonDigits` → `getValue`
(D3) → `object ModelRegistry` (массивы, `modelLoad`, `modelGetBuilding`,
`modelGetHouse` — D2). Отступление от канонического порядка конвенции
(object до хелперов) — в пользу C-порядка: массивы → хелперы → `model_load`
→ геттеры. KDoc каждого объявления: имя C-функции, ссылка на строку C,
`@param`/`@return`, последствия заглушек зависимостей.

### D9: Парсинг `model_load` — дословный C-порядок

`modelLoad()`: `ByteArray(TMP_BUFFER_SIZE)` → `ioReadFileIntoBuffer(
"c3_model.txt", NOT_LOCALIZED, buffer, TMP_BUFFER_SIZE)` → при 0: `logError`
+ 0 → подсчёт `{` после маркера `ALL BUILDINGS` (guard 200) → при расхождении
с 150: `logError` + 0 → цикл 130 зданий (8 `getValue`, два `.second`-пропуска)
→ маркер `ALL HOUSES` → цикл 20 домов (20 `getValue`, три пропуска) →
`logInfo("Model loaded")` → 1. Границы циклов и safeguard'ов — как в C
(`model.c:90–150`).

### D10: Заглушки зависимостей вызываются как есть

Последствия (зафиксировать в KDoc `Model.kt`):
- `ioReadFileIntoBuffer = 0` → `modelLoad` всегда завершается на ветке
  «файл не найден» и возвращает 0; массивы остаются нулевыми;
- `ModelRegistry.modelGetBuilding`/`modelGetHouse` → нулевые модели —
  наблюдаемое поведение потребителей (`Construction.kt`, `HouseEvolution.kt`,
  `HousePopulation.kt` и др.) не меняется относительно текущей заглушки;
- `logInfo`/`logError` — no-op → диагностика загрузки отсутствует;
- реальная загрузка заработает после порта `core/io.c` (и наличия
  `c3_model.txt` в игровых данных).

## Risks / Trade-offs

- [`ioReadFileIntoBuffer` — заглушка 0] → `modelLoad` всегда возвращает 0,
  реестр отдаёт нулевые модели. Принимается: то же поведение, что у текущей
  заглушки `Model.kt`; вернётся с портом `core/io.c`. Зафиксировать в KDoc.
- [`stringLength`/`stringToInt` — полные реализации, а не заглушки] →
  отступление от правила «заглушка вместо остановки». Принимается: чистые
  функции без зависимостей (D6); нулевая заглушка молча исказила бы парсинг
  после порта `core/io.c`.
- [`modelGetBuilding`/`modelGetHouse` без проверки границ] → при значении
  вне диапазона Kotlin выбросит `IndexOutOfBoundsException` вместо C-UB.
  Принимается: C-контракт сохраняется, расхождение — в KDoc (вызывающий код
  передаёт `type.value`/`subtypeHouseLevel` в диапазоне).
- [`getValue` возвращает `Pair`] → читаемость ниже именованного типа.
  Принимается: пара (значение, позиция) — локальная деталь приватного
  хелпера.
- [`object ModelRegistry` с мутабельным состоянием] → глобальное состояние
  файла, как в C (`model.c:18–19`). Принимается: точный перенос; объект уже
  существует.
- [`data class` в массиве + `copy()`] → копия отвязывается от массива.
  Принимается: предупреждение в KDoc классов (`type-mapping.md`).

## Migration Plan

1. Предварительные проверки: маркер `model.done` отсутствует (иначе стоп);
   `Model.kt` — заглушка → стратегия «переписать».
2. Файлы зависимостей (по одному файлу на таску): `core/StringTools.kt`
   (две чистые функции), `core/Log.kt` (две заглушки), `core/Io.kt`
   (заглушка + `NOT_LOCALIZED`).
3. `building/Model.kt` — полный порт (один файл, C-порядок, D8/D9).
4. `mvn compile` до зелёной сборки; маркер
   `original/src/building/model.done`.
5. После выполнения — архивация change (`openspec archive`).

Откат: вернуть `Model.kt` к заглушке, удалить `core/StringTools.kt`,
`core/Log.kt`, `core/Io.kt` и маркер (git).

## Open Questions

Нет.