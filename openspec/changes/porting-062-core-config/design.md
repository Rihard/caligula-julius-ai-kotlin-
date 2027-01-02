# Design

## Context

См. proposal.md — Why. Состояние на момент планирования:

- `original/src/core/config.c` — 144 строки, `config.h` — 84 строки: 8
  публичных функций + static `set_defaults`, static-состояние (таблицы
  `ini_keys`/`ini_string_keys`, массивы `values`/`string_values`/
  `default_values`/`default_string_values`), `#define
  CONFIG_STRING_VALUE_MAX 64`, два enum (`config_key` — 17 ключей,
  `config_string_key` — 1 ключ). Includes — `core/file.h` (`file_open`,
  `file_close`), `core/log.h` (`log_info`, `log_error`), `<stdio.h>`,
  `<string.h>`.
- `src/main/kotlin/com/bsl90/exp/julius/core/Config.kt` существует (63
  строки) — **заглушка** (KDoc файла: «файл-заглушка модуля
  `core/config.c`»): 5 констант-ключей из 17 и `configGet` (→ 0).
  Отсутствуют: остальные 12 ключей, `CONFIG_MAX_ENTRIES`,
  `CONFIG_STRING_VALUE_MAX`, строковые ключи, 7 функций, `set_defaults`.
- `core/FileObj.kt` (дом `core/file.c`) — только `fileExists` (заглушка) и
  `FILE_NAME_MAX`: `file_open`/`file_close` **отсутствуют** — нужны
  `config.c`.
- `core/Log.kt` — `logInfo(msg, paramStr, paramInt)` и `logError` —
  перенесены (заглушки `core/log.h`), сигнатуры совпадают с вызовами
  `config.c:111,119,120,134`.
- Kotlin-потребители (5 файлов: `city/Sentiment`, `city/Population`,
  `building/Menu`, `building/Construction`, `building/ConstructionClear`)
  зовут `configGet(key: Int)` и импортируют `const val CONFIG_*`. C-
  потребителей 20 файлов (см. proposal).
- `original/src/core/config.done` отсутствует (`.done` в `core` — только
  `backtrace.done`, `buffer.done`, `calc.done`).
- Соглашения — скилл `convert-c-to-kotlin` (`module-conventions.md`: один
  C-модуль — один `.kt`, static-состояние → `private object`, KDoc на
  русском, `mvn compile` — вердикт; `type-mapping.md`: «`Int` везде»,
  `FILE*` → потоковый тип JDK, `atoi`-семантика; `stubs-and-markers.md`:
  порядок заглушки зависимости) и прецеденты `porting-031…061`.

## Goals / Non-Goals

**Goals:**

- Семантическая транслитерация всех 9 функций C (8 публичных + static
  `set_defaults`) и всего статического состояния: те же таблицы ключей, тот
  же порядок объявления, та же логика парсинга.
- Сигнатуры и форма объявлений существующих членов сохранены — 5
  Kotlin-файлов-потребителей не меняются.
- Две заглушки `fileOpen`/`fileClose` в `core/FileObj.kt` — минимальная
  зависимость, без реализации `core/file.c` «заодно».
- Маркер `config.done` + переименование файла задачи.

**Non-Goals:**

- Не портировать C-потребителей (`window/config.c`, `widget/*` и др.) —
  только модуль.
- Не править KDoc-пометки «Config — заглушка» в 5 файлах-потребителях
  (устаревают, но scope change — два файла Kotlin; прецедент `porting-060`).
- Не писать тесты — вердикт `mvn compile`.
- Не править C-исходники (кроме маркера `.done`).

## Decisions

### D1. API — `const val` + `configGet(key: Int)`, не `enum class`

`type-mapping.md` предлагает `enum` → `enum class` с `value`, но у модуля
уже устоявшийся Int-API: 5 файлов-потребителей импортируют `const val
CONFIG_*` и зовут `configGet(key: Int)`. Правило задачи «каждая таска
затрагивает не более одного файла» + прецедент `porting-060`/`porting-061`
(«сигнатуры существующих членов сохраняются, потребители не правятся»)
не допускают правку 5 потребителей в таске конвертации. Полный порт
`config.h`: все 17 ключей + `CONFIG_MAX_ENTRIES`, строковый ключ +
`CONFIG_STRING_MAX_ENTRIES`, `CONFIG_STRING_VALUE_MAX` — как `const val`
с C-именами (значения 0–16 — позиции в C-enum, сохраняются).

- **Альтернатива: `enum class ConfigKey(val value: Int)`** — типобезопаснее
  и ближе к C. Отклонена: сломала бы компиляцию 5 файлов-потребителей
  (импорты + типы аргументов) — 5 дополнительных тасок при правиле «одна
  таска — один файл»; выгода косметическая до момента переноса
  `window/config.c` (единственного реального редактора настроек).
- **Альтернатива: enum + overload `configGet(key: ConfigKey)`** — отклонён:
  два пути для одной C-функции без выигрыша; добавится при переносе
  `window/config.c`, если там понадобится типизация.

### D2. Строковые значения — `String`, не `ByteArray`

C-хранилище `char string_values[N][64]` — буфер строки, но содержимое —
текст (путь к каталогу языка в `julius.ini`), C работает с ним как со
строкой (`strncpy`, сравнение с ключами). `type-mapping.md`: «`const char*`
во внутренней логике (имена, коды) → `String`». Перенос:
`private val stringValues = Array(CONFIG_STRING_MAX_ENTRIES) { "" }`;
`configGetString` возвращает `String` (всегда не-null — контракт
`config.h:49`); `configSetString(key, value: String?)` — null → `""`
(C-ветка `!value`), иначе обрезка `take(CONFIG_STRING_VALUE_MAX - 1)` = 63
символа (семантика `strncpy` с `CONFIG_STRING_VALUE_MAX - 1`).

- **Альтернатива: `ByteArray` фиксированной длины 64** — байтовая точность
  C. Отклонена: потребители и будущий `window/config.c` работают с путём
  каталога как со строкой; ручное управление NUL-терминацией не даёт
  наблюдаемого выигрыша (значение нигде не сериализуется байт-в-байт).

### D3. `FILE*` → `java.io.RandomAccessFile?`; заглушки `fileOpen`/`fileClose` в `FileObj.kt`

`type-mapping.md`: «работу с `FILE*` через C-образный API используй
`File`/`InputStream`/`OutputStream`». `file_open(filename, mode)`
(`file.h:27`) возвращает `FILE*` — потоковый дескриптор с чтением и
записью; единственный тип JDK, покрывающий оба режима (`"rt"`/`"wt"`) —
`RandomAccessFile`. Сигнатуры заглушек: `fileOpen(filename: String, mode:
String): RandomAccessFile?` и `fileClose(stream: RandomAccessFile?): Int` —
совпадают с C-заголовками до последнего параметра (`stubs-and-markers.md`,
п. 5). Тело заглушки: `fileOpen` → null («файл не найден» — значение C в
нетронутом состоянии: `julius.ini` отсутствует), `fileClose` → 0.
Реальная реализация — `core/file.c` (через `platform_file_manager_*`),
не перенесён; пометки **заглушки** со ссылкой на C-файл.

- **Альтернатива: `BufferedReader`/`BufferedWriter`** — точнее под
  построчное чтение. Отклонена: один C-вызов `file_open` с mode-строкой
  покрывает и чтение, и запись; два типа не выражают это одной сигнатурой.
- **Альтернатива: `java.io.File`** — отклонён: это путь, не поток;
  `config.c` читает/пишет строки.

### D4. Static-состояние → `private object ConfigState`

Шесть связанных static-полей C (`values`, `string_values`,
`default_values`, `default_string_values`, `ini_keys`, `ini_string_keys`) +
`INI_FILENAME` — по `module-conventions.md` («несколько связанных
static-полей → `private object`»): `private object ConfigState` с
`values: IntArray`, `stringValues: Array<String>`, `defaultValues:
IntArray`, `defaultStringValues: Array<String>`, `iniKeys: List<String>`,
`iniStringKeys: List<String>`, `iniFilename = "julius.ini"`. Таблицы
ключей — `listOf(...)` в порядке `config.c:14–36` (порядок значим:
парсинг и сохранение идут по индексу). `defaultValues` — `IntArray(17) {
if (it == CONFIG_SCREEN_DISPLAY_SCALE || it == CONFIG_SCREEN_CURSOR_SCALE)
100 else 0 }` (C designated initializers `config.c:41–44`);
`defaultStringValues` — массив пустых строк (C-статика без инициализатора).

### D5. stdio → средства Kotlin; расхождения зафиксированы

- `fgets` + `MAX_LINE = 100` → `readLine()` в цикле. Расхождение: C
  обрезает строку длиннее 99 символов, Kotlin читает целиком — в KDoc
  `configLoad` (практически: строки INI короче).
- `atoi(&equals[1])` → `toIntOrNull() ?: 0` (C-`atoi`: ведущие пробелы,
  нечисловой хвост отбрасывается, мусор → 0; `toIntOrNull` строже —
  «150abc» даст 0 вместо 150; расхождение в KDoc, поведение совпадает для
  всех реальных значений INI).
- `strchr(line, '=')` → `indexOf('=')` + `substring`; `strcmp` по ключам →
  `==` (C-циклы `config.c:108–124` сохраняют форму `for` с `break`).
- `fprintf(fp, "%s=%d\n", ...)` → интерполяция (`type-mapping.md`:
  printf-форматирование → интерполяция).
- C-quirk `set_defaults` (`config.c:86–87`): `strncpy` копирует
  `CONFIG_STRING_VALUE_MAX` (64) байт вместо 63 — безвредно (дефолты
  пустые); переносится как присваивание дефолта, quirk — в KDoc.

### D6. Структура файла и порядок объявлений

KDoc файла-заголовка (C-модули `core/config.c` + `core/config.h`,
C-потребители, устранение дефекта заглушки) → константы (`CONFIG_STRING_
VALUE_MAX`, 17 ключей + `CONFIG_MAX_ENTRIES`, строковые ключи +
`CONFIG_STRING_MAX_ENTRIES`) → `private object ConfigState` → private
`setDefaults` → публичные функции в порядке `.c`: `configGet`,
`configSet`, `configGetString`, `configSetString`, `configGetDefaultValue`,
`configGetDefaultStringValue`, `configLoad`, `configSave`. Стиль KDoc — по
образцу текущих KDoc `Config.kt`/`core/Log.kt` (ссылки на строки C,
последствия).

## Risks / Trade-offs

- [`configLoad`/`configSave` фактически no-op до переноса `core/file.c`]
  `fileOpen` — заглушка (всегда null): загрузка всегда даёт дефолты,
  сохранение всегда логирует ошибку → приемлемо и честно: это и есть
  состояние «нет файлового слоя»; consequence зафиксирован в KDoc заглушек
  и спеке; ветки `configGet(...) != 0` у потребителей останутся
  недостижимы до переноса `file.c` + `window/config.c` (редактор настроек)
  — модуль при этом полный (заглушка указывает на *другой* модуль —
  правило `stubs-and-markers.md`).
- [Устаревший KDoc у потребителей] 5 файлов ссылаются на «Config —
  заглушка» → приемлемо: пометки описывают состояние на момент их переноса;
  обновление — отдельный docs-проход (прецедент `porting-060`).
- [`toIntOrNull` строже `atoi`] «150abc» → 0 вместо 150 → приемлемо:
  реальные значения INI — целые числа; расхождение в KDoc (D5).
- [Обрезка строк 63 символа] C-буфер 64 байта с NUL → Kotlin `take(63)`
  символов, а не байтов → расхождение в кодировках (UTF-8 multi-byte);
  единственное строковое значение — путь к каталогу языка (ASCII);
  зафиксировано в KDoc.
- [Смена поведения gameplay-логики] ветки `configGet != 0` у 5
  потребителей становятся достижимыми после `configSet` → это цель
  переноса; митигация — построчная транслитерация с C (`config.c` — 144
  строки, всё покрывается сверкой).

## Migration Plan

Порядок тасок (последовательно, каждая сразу помечается `- [x]`):
проверки (маркер `config.done`, состояние `Config.kt`, зависимости) →
заглушки `fileOpen`/`fileClose` в `core/FileObj.kt` → переписывание
`core/Config.kt` → `mvn compile` → маркер `config.done` → переименование
задачи в `core_config_done.md`. Откат: `git checkout` `Config.kt` и
`FileObj.kt` (заглушечные версии вернутся), удалить `config.done`, вернуть
имя файла задачи — других правок нет.