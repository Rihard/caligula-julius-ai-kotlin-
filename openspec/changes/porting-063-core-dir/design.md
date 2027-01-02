# Design

## Context

См. proposal.md — Why. Состояние на момент планирования:

- `original/src/core/dir.c` — 173 строки, `dir.h` — 44 строки: 3 публичные
  функции (`dir_find_files_with_extension`, `dir_find_all_subdirectories`,
  `dir_get_file`) + 9 static-хелперов (`allocate_listing_files`,
  `clear_dir_listing`, `expand_dir_listing`, `compare_lower`,
  `add_to_listing`, `compare_case`, `correct_case`, `move_left`,
  `get_case_corrected_file`), static-структура `data` (`listing`,
  `max_files`, `cased_filename`), `#define BASE_MAX_FILES 100`. Includes —
  `core/config.h` (`config_get_string`), `core/file.h` (`file_open`,
  `file_close`, `FILE_NAME_MAX`), `core/string.h` (**неиспользуемый** —
  вызовов `string_*` в `dir.c` нет), `platform/file_manager.h`
  (`platform_file_manager_list_directory_contents`,
  `platform_file_manager_should_case_correct_file`,
  `platform_file_manager_compare_filename` + enum `TYPE_*`/`LIST_*`),
  `<stdlib.h>`, `<string.h>`.
- `src/main/kotlin/com/bsl90/exp/julius/core/Dir.kt` — **отсутствует**
  (новый порт).
- `core/Io.kt` — `NOT_LOCALIZED = 0` и `MAY_BE_LOCALIZED = 1` (временное
  размещение: KDoc «домашний `core/Dir.kt` в проекте нет»);
  `MUST_BE_LOCALIZED` не перенесён нигде. Потребители: `city/Message.kt`
  (`MAY_BE_LOCALIZED`), `building/Model.kt` (`NOT_LOCALIZED`).
- `core/FileObj.kt` — `fileOpen`/`fileClose` (заглушки porting-062) и
  `FILE_NAME_MAX = 300` — есть.
- `core/Config.kt` — `configGetString(key: Int): String` и
  `CONFIG_STRING_UI_LANGUAGE_DIR = 0` (porting-062) — есть.
- Пакет `com.bsl90.exp.julius.platform` — **отсутствует** (в Kotlin нет
  ни одного platform-файла); `platform/file_manager.c` не перенесён.
- Kotlin-вызывающих dir-функции пока нет; C-потребителей 10 файлов
  (см. proposal).
- `original/src/core/dir.done` отсутствует (`.done` в `core` — только
  `backtrace.done`, `buffer.done`, `calc.done`, `config.done`).
- Соглашения — скилл `convert-c-to-kotlin` (`module-conventions.md`: один
  C-модуль — один `.kt`, static-состояние → `private object`, порядок
  объявлений, KDoc на русском, `mvn compile` — вердикт; `type-mapping.md`:
  «`Int` везде», `const char*` во внутренней логике → `String`,
  `NULL`-проверка → nullable, указатель на функцию → функциональный тип;
  `stubs-and-markers.md`: порядок заглушки зависимости — «выпиши только те
  объявления, которые нужны твоему модулю», тело заглушки — значение
  нетронутого C-состояния) и прецеденты `porting-031…062`.

## Goals / Non-Goals

**Goals:**

- Семантическая транслитерация всех 12 функций C (3 публичные + 9 static) и
  всего static-состояния: тот же порядок объявления, та же логика
  перечисления/коррекции регистра, те же границы усечения строк.
- Члены enum `dir.h` переезжают в домашний `core/Dir.kt` без правок
  потребителей (`city/Message.kt`, `building/Model.kt` — тот же пакет).
- Минимальные заглушки `platform/file_manager.h` — только объявления, нужные
  `dir.c`, без реализации `platform/file_manager.c` «заодно».
- Маркер `dir.done` + переименование файла задачи.

**Non-Goals:**

- Не портировать C-потребителей (`graphics/video.c`, `window/*`, `sound/*`,
  `game/file_io.c`, `core/file.c`, `core/io.c`) — только модуль.
- Не реализовывать `platform/file_manager.c` — только заглушки.
- Не писать тесты — вердикт `mvn compile`.
- Не править C-исходники (кроме маркера `.done`).
- Не править KDoc `FileObj.kt`/`Io.kt` сверх переезда констант: KDoc-ссылка
  `[MAY_BE_LOCALIZED]` в `FileObj.kt` разрешается в том же пакете и после
  переезда.

## Decisions

### D1. `dir_listing` → `data class DirListing(files: MutableList<String>, numFiles: Int)`

C-поле `char **files` — массив буферов `FILE_NAME_MAX` байт; `num_files` —
число занятых ячеек. `type-mapping.md`: «`const char*` во внутренней логике
(имена, коды) → `String`» — имена файлов в Kotlin — `String`. Перенос:
`data class DirListing(var files: MutableList<String>, var numFiles: Int)`;
очистка буфера (`files[i][0] = 0`) → замена элемента на `""`; усечение
`strncpy(..., FILE_NAME_MAX)` + NUL на `[FILE_NAME_MAX - 1]` →
`take(FILE_NAME_MAX - 1)` (299 символов).

- **Альтернатива: `Array<String>` фиксированной ёмкости** — ближе к C
  (`char*[]` с `max_files`). Отклонена: ёмкость и так живёт в `DirState.
  maxFiles` (D3), а `MutableList` даёт ту же семантику ячеек без ручного
  управления индексами при расширении.
- **Альтернатива: `List<String>` (immutable)** — отклонён: C мутирует
  listing на месте (`clear_dir_listing`, `add_to_listing`).

### D2. Static-структура `data` → `private object DirState`

Три связанных static-поля C (`listing`, `max_files`, `cased_filename`) — по
`module-conventions.md` («несколько связанных static-полей → `private
object`»): `private object DirState` с `listing: DirListing`, `maxFiles: Int
= 0`, `casedFilename: String? = null`. Ключевое соответствие: C-указатель
`cased_filename` — это *указатель в статический буфер*, куда `compare_case`
пишет `strcpy` при совпадении; в Kotlin — `var`-строка, которую
`compareCase` **переприсваивает** (in-place запись → присваивание значения).
`getCaseCorrectedFile` читает скорректированное имя из `DirState.
casedFilename` после успешного `correctCase` (D6).

### D3. malloc/realloc-расширение → сохранение формы с `MutableList`

C-логика: `clear_dir_listing` при `max_files <= 0` выделяет
`BASE_MAX_FILES` ячеек, иначе обнуляет строки; `expand_dir_listing` удваивает
`max_files` и `realloc`-ает массив; `add_to_listing` расширяет при
`num_files >= max_files`. Перенос формы: `allocateListingFiles(min, max)`
добавляет в `files` пустые строки для ячеек `[min, max)`, `expandDirListing`
удваивает `maxFiles` и добирает ячейки, `clearDirListing` сбрасывает
`numFiles` и очищает/выделяет. Границы циклов и порядок — как в C
(`for (i in min until max)`).

- **Альтернатива: чистый `MutableList` без `maxFiles`** — `add` сам растёт.
  Отклонена: правило «транслитерация, не улучшение» + построчная сверка с
  C-формой (удвоение, `min/max`-границы) остаётся очевидной.

### D4. Callback `int (*)(const char *)` → `(String) -> Int`

`platform_file_manager_list_directory_contents` принимает callback на имя
файла; `type-mapping.md`: «указатель на функцию → функциональный тип».
Имена файлов — UTF-8 `char*` во внутренней логике → `String`.
`addToListing`/`compareCase` — private top-level `fun` в `Dir.kt`, передаются
ссылкой (`::addToListing`, `::compareCase`). Сигнатура заглушки:
`platformFileManagerListDirectoryContents(dir: String?, type: Int,
extension: String?, callback: (String) -> Int): Int` — `dir`/`extension`
nullable (C передаёт `0`/`NULL` для базового каталога и «без фильтра»).

### D5. `qsort` + `compare_lower` → `sortWith` с компаратором на `platformFileManagerCompareFilename`

C-форма сохранена: `files.sortWith { a, b -> platformFileManagerCompareFilename(a, b) }`
(порт `qsort(data.listing.files, num_files, sizeof(char*), compare_lower)`).
Заглушка `compareFilename` возвращает 0 → сортировка no-op (стабильный
порядок добавления) — последствие зафиксировано в KDoc заглушки.

- **Альтернатива: `sortBy`/`sortedBy` со стандартным компаратором** —
  отклонён: C-компаратор делегирует платформе (регистронезависимое
  сравнение), а не `String.compareTo`.

### D6. Статический буфер `corrected_filename[2 * FILE_NAME_MAX]` → `String` + пересборка пути

Самая нетривиальная часть — `get_case_corrected_file` (`dir.c:107–156`):
C строит путь в статическом буфере и мутирует его на месте через
`cased_filename`-указатель. Перенос:

- Буфер → локальная `String` `corrected`: при `dir != null` —
  `dir.take(2 * FILE_NAME_MAX - 1)` + `'/'` на позиции `dirLen - 1` +
  `filepath.take(2 * FILE_NAME_MAX - dirLen - 1)`; при `dir == null` —
  `filepath` (локальный `dir` становится `"."`, `dirLen = 0`).
- Проверка существования: `fileOpen(corrected, "rb")` — открылся →
  `fileClose` + возврат пути (C-ветка `if (fp)`).
- Коррекция регистра: `correctCase(dir, filename, type)` —
  `DirState.casedFilename = filename` +
  `platformFileManagerListDirectoryContents(dir, type, null, ::compareCase)
  == LIST_MATCH`. `compareCase(filename)` — при
  `platformFileManagerCompareFilename(filename, casedFilename) == 0`
  переприсваивает `DirState.casedFilename = filename` (порт `strcpy`) и
  возвращает `LIST_MATCH`, иначе `LIST_NO_MATCH`.
- Ветка со слэшем: `slash = indexOf('/', dirLen)`, иначе `indexOf('\\',
  dirLen)`; каталог — часть до слэша, хвост — после; ведущий `'\\'` у хвоста
  отбрасывается (порт `move_left` — сдвиг влево на 1 символ); сначала
  `correctCase(dir, relDir, TYPE_DIR)`, затем
  `correctCase(dirPart + "/" + casedFilename, path, TYPE_FILE)`; возврат —
  склейка `каталог + "/" + файл` из `DirState.casedFilename` после каждого
  успешного вызова. Ветка без слэша: `correctCase(dir, filepath, TYPE_FILE)`
  → возврат `dirPart + "/" + casedFilename` (при `dir == null` — только
  `casedFilename`, префикса нет: `dirLen = 0`).
- Иначе — null (C `return 0`).

Расхождение зафиксировать в KDoc: C мутирует буфер на месте (указатель),
Kotlin пересобирает путь из частей — результат тот же, механизм другой.

- **Альтернатива: `StringBuilder` как буфер с мутациями по индексам** —
  ближе к байтовой модели C. Отклонён: `compareCase` получает имя как
  `String` (callback-контракт), а не ссылку на позицию буфера; in-place
  запись всё равно превращается в переприсваивание `casedFilename` (D2),
  так что буфер как мутабельная сущность не нужен.

### D7. Заглушки `platform/FileManager.kt` — тела и состав

Новый файл `src/main/kotlin/com/bsl90/exp/julius/platform/FileManager.kt`
(пакет `com.bsl90.exp.julius.platform`) — по `stubs-and-markers.md` только
объявления, нужные `dir.c`: константы `TYPE_DIR = 1`, `TYPE_FILE = 2`,
`LIST_CONTINUE = 1`, `LIST_MATCH = 2`, `LIST_NO_MATCH = 1` (C-enum
`file_manager.h:7–19`; `LIST_NO_MATCH` и `LIST_CONTINUE` — одно значение,
как в C) и 3 функции:

- `platformFileManagerListDirectoryContents(...): Int` → `LIST_NO_MATCH` —
  «ничего не найдено» (значение C для пустого/неперечисленного каталога;
  callback не вызывается). В C (`platform/file_manager.c:105–176`) открывает
  каталог (`opendir`/readdir или file cache), фильтрует по типу/расширению,
  зовёт callback на каждое совпадение.
- `platformFileManagerShouldCaseCorrectFile(): Int` → `0` — «коррекция
  регистра выключена». В C это платформенная константа: 0 на Windows/
  Android, 1 иначе (`file_manager.c:179–185`). Выбран 0 как значение
  нетронутого состояния (платформенный слой не перенесён); при 1 результат
  для `dirGetFile` тот же (null), просто длиннее путь через
  `LIST_NO_MATCH`-заглушку.
- `platformFileManagerCompareFilename(a: String, b: String): Int` → `0` —
  «имена равны» (значение нетронутого состояния). В C — регистронезависимое
  сравнение (`strcasecmp`, `file_manager.c:188–194`). Последствие: сортировка
  listing — no-op (D5).

- **Альтернатива: `compareFilename` с реальной логикой**
  (`a.compareTo(b, ignoreCase = true)`) — отклонён: правило «не реализуй
  чужие модули заодно»; пометка **заглушка** честнее.
- **Альтернатива: полный перенос `file_manager.h`** (7 функций + оба enum
  целиком) — отклонён: `stubs-and-markers.md` — «выпиши только те объявления,
  которые нужны твоему модулю»; файл — домашний для будущего полного порта
  `platform/file_manager.c` и дополнится на месте (прецедент `FileObj.kt`).

### D8. Члены enum `dir.h` → `const val` в `Dir.kt`, переезд из `Io.kt`

`NOT_LOCALIZED`/`MAY_BE_LOCALIZED` уже объявлены в `core/Io.kt` — повторное
объявление в `core/Dir.kt` дало бы конфликт переопределения (тот же пакет).
Домашний файл по `module-conventions.md` — `Dir.kt` (член enum `dir.h`);
KDoc `Io.kt` самanticипирует переезд («домашний `core/Dir.kt` в проекте
нет»). Решение: `Dir.kt` объявляет все три члена (`NOT_LOCALIZED = 0`,
`MAY_BE_LOCALIZED = 1`, `MUST_BE_LOCALIZED = 2` — третий добавляется, в C
используется `dir.c:166` и `core/lang.c:162–163`); из `Io.kt` два члена
удаляются, KDoc `ioReadFileIntoBuffer`/`fileExists`-ссылок не требует
правок (KDoc-ссылка `[MAY_BE_LOCALIZED]` в `FileObj.kt` разрешается в том же
пакете). Потребители (`city/Message.kt`, `building/Model.kt`) не меняются —
импорт `com.bsl90.exp.julius.core.*` разрешается в `Dir.kt`.

- **Альтернатива: оставить в `Io.kt`, `Dir.kt` не дублирует** — отклонена:
  правило задачи 5 (содержимое `.h` — в одном файле с `.c`) + KDoc `Io.kt`
  прямо обещает переезд.
- **Альтернатива: `enum class Localizable(val value: Int)`** — отклонён:
  прецедент `Io.kt` — `const val` для anonymous-enum; C-код сравнивает
  `localizable` числом (`!= NOT_LOCALIZED`, `== MUST_BE_LOCALIZED`).

### D9. `dirGetFile` → `String?`; структура файла и порядок объявлений

C-возврат `const char *` с `NULL` = «не найден» → `String?` (`type-mapping`:
NULL-проверка → nullable). Проверка `*custom_dir` (непустая строка) →
`customDir.isNotEmpty()`.

Порядок объявлений `Dir.kt` (по `module-conventions.md`): KDoc файла-заголовка
(C-модули `core/dir.c` + `core/dir.h`, C-потребители — 10 файлов) →
константы (`BASE_MAX_FILES`, `NOT_LOCALIZED`, `MAY_BE_LOCALIZED`,
`MUST_BE_LOCALIZED`) → `data class DirListing` → `private object DirState` →
private-хелперы в порядке `.c` (`allocateListingFiles`, `clearDirListing`,
`expandDirListing`, `compareLower`, `addToListing`, `compareCase`,
`correctCase`, `moveLeft`, `getCaseCorrectedFile`) → публичные функции в
порядке `.c` (`dirFindFilesWithExtension`, `dirFindAllSubdirectories`,
`dirGetFile`). Стиль KDoc — по образцу `core/Config.kt`/`core/FileObj.kt`
(ссылки на строки C, последствия).

## Risks / Trade-offs

- [`dirGetFile` всегда null до переноса `core/file.c` + platform-слоя]
  `fileOpen` — заглушка (null), `platformFileManagerListDirectoryContents` —
  заглушка (`LIST_NO_MATCH`): разрешение файла всегда завершается «не
  найден» → приемлемо и честно: это состояние «нет файлового слоя»;
  consequence зафиксирован в KDoc заглушек и спеке; потребители
  (`fileExists`, `ioReadFileIntoBuffer`) уже сами заглушки — деградации не
  добавляется.
- [Listing не сортируется] `platformFileManagerCompareFilename` → 0:
  `sortWith` no-op, порядок — порядок добавления → приемлемо: последствие
  заглушки платформенного слоя, зафиксировано в KDoc; реальная сортировка —
  при переносе `platform/file_manager.c`.
- [`shouldCaseCorrectFile` = 0 vs 1] На Linux C возвращает 1 → выбран 0
  (D7): результат для `dirGetFile` идентичен (null в обоих случаях),
  различается только длина пути через заглушки → расхождение зафиксировано в
  KDoc заглушки.
- [Пересборка пути вместо in-place буфера] D6 — самая трудоёмкая для
  построчной сверки часть (`dir.c:107–156`): указательная арифметика
  (`&corrected[dir_len]`, `slash + 1`, `move_left`) превращается в
  `substring`/`drop` → митигация: построчная сверка с C, расхождение — в
  KDoc `getCaseCorrectedFile`.
- [Промежуточная нерабочая компиляция при переезде констант] Таска удаления
  констант из `Io.kt` выполняется до создания `Dir.kt` (до этого момента
  `city/Message.kt`/`building/Model.kt` без констант) → приемлемо: вердикт —
  `mvn compile` в финальной таске; обе правки — соседние таски одного
  прогона.
- [Общий статический listing] `dirFindFilesWithExtension`/
  `dirFindAllSubdirectories` возвращают один объект — потребитель,
  удерживающий listing после второго вызова, видит данные второго вызова →
  поведение C, сохранено; зафиксировано в KDoc.

## Migration Plan

Порядок тасок (последовательно, каждая сразу помечается `- [x]`):
проверки (маркер `dir.done`, состояние `Dir.kt`, зависимости) → заглушки
`platform/FileManager.kt` → переезд констант из `core/Io.kt` → создание
`core/Dir.kt` → `mvn compile` → маркер `dir.done` → переименование задачи в
`core_dir_done.md`. Откат: `git checkout` `Io.kt`, удалить `Dir.kt` и
`platform/FileManager.kt`, удалить `dir.done`, вернуть имя файла задачи —
других правок нет.