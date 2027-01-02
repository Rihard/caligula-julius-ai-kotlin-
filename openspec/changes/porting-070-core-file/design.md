# Design

## Context

См. proposal.md — Why. Состояние на момент планирования:

- `original/src/core/file.c` — 86 строк, `file.h` — 80 строк: 8 публичных
  функций (`file_open`, `file_close`, `file_has_extension`,
  `file_change_extension`, `file_append_extension`, `file_remove_extension`,
  `file_exists`, `file_remove`), `#define FILE_NAME_MAX 300` (`file.h:19`).
  Static-состояния и типов нет. Includes — `core/file.h` (→ `core/dir.h`),
  `core/string.h` (**неиспользуемый** — вызовов `string_*` в `file.c` нет),
  `platform/file_manager.h` (`platform_file_manager_open_file`,
  `platform_file_manager_close_file`, `platform_file_manager_compare_filename`,
  `platform_file_manager_remove_file`), `<stdio.h>`, `<stdlib.h>`. KDoc
  `file.h:10–17` фиксирует контракт расширений: расширение начинается с
  первой точки, двойные расширения не поддерживаются, параметры расширений —
  3 символа без ведущей точки.
- `src/main/kotlin/com/bsl90/exp/julius/core/FileObj.kt` — **заглушка**
  (KDoc: «Файлы — файл-заглушка модуля `core/file.c` (+ `core/file.h`)»):
  `FILE_NAME_MAX = 300`, `fileOpen(filename, mode): RandomAccessFile? = null`,
  `fileClose(stream): Int = 0`, `fileExists(filename: ByteArray, localizable:
  Int): Int = 0`. Имя `FileObj` — документированное исключение именования
  (`module-conventions.md`: «`file.c` → `FileObj`» — PascalCase-имя `File`
  конфликтует с `java.io.File`/`kotlin.io.File`); KDoc файла обещает: «при
  переносе `core/file.c` этот файл дополняется реальными функциями на месте».
- `core/Dir.kt` — `dirGetFile(filepath: String, localizable: Int): String?`
  (porting-063) — есть.
- `platform/FileManager.kt` — 5 констант (`TYPE_*`/`LIST_*`) и 3 функции
  (`platformFileManagerListDirectoryContents`,
  `platformFileManagerShouldCaseCorrectFile`,
  `platformFileManagerCompareFilename` — все **заглушки**, porting-063);
  `platformFileManagerOpenFile`/`CloseFile`/`RemoveFile` — **отсутствуют**.
  Файл — домашний для будущего полного порта `platform/file_manager.c`
  (прецедент `porting-063`, D7: «дополнится на месте»).
- Kotlin-потребители: `core/Config.kt` (`fileOpen`/`fileClose` в
  `configLoad`/`configSave`), `core/Dir.kt` (`fileOpen`/`fileClose` в
  `getCaseCorrectedFile`, `FILE_NAME_MAX`), `city/Message.kt` (`fileExists`/
  `FILE_NAME_MAX` в `hasVideo`). C-потребителей 18 файлов (см. proposal).
- `original/src/core/file.done` отсутствует (`.done` в `core` — только
  `backtrace.done`, `buffer.done`, `calc.done`, `config.done`, `dir.done`,
  `direction.done`, `encoding*.done`).
- Соглашения — скилл `convert-c-to-kotlin` (`module-conventions.md`: один
  C-модуль — один `.kt`, исключение именования `file.c` → `FileObj`, порядок
  объявлений, KDoc на русском, `mvn compile` — вердикт; `type-mapping.md`:
  «`Int` везде», `const char*` во внутренней логике → `String`, буфер строки
  → `ByteArray`, `T*` выходной параметр → возвращаемое значение, `FILE*` →
  потоковый тип JDK; `stubs-and-markers.md`: порядок заглушки зависимости —
  «выпиши только те объявления, которые нужны твоему модулю», тело заглушки —
  значение нетронутого C-состояния) и прецеденты `porting-031…069`.

## Goals / Non-Goals

**Goals:**

- Семантическая транслитерация всех 8 функций C: тот же порядок объявления,
  та же логика поиска точки/расширения, те же границы (расширение из 3
  символов, `filename--` у `file_has_extension`).
- Сигнатуры существующих `fileOpen`/`fileClose`/`fileExists`/`FILE_NAME_MAX`
  сохраняются — потребители (`Config.kt`, `Dir.kt`, `city/Message.kt`) не
  правятся (прецедент `porting-060`/`porting-061`).
- Минимальные заглушки `platform/file_manager.h` — только 3 объявления, нужные
  `file.c`, без реализации `platform/file_manager.c` «заодно».
- KDoc-ссылки потребителей на состояние заглушки `fileOpen`/`fileClose`
  приводятся в соответствие (Config.kt — 3 места, Dir.kt — 1 место).
- Маркер `file.done` + переименование файла задачи.

**Non-Goals:**

- Не портировать C-потребителей (`graphics/*`, `platform/*`, `window/*`,
  `editor/editor.c`, `game/*`, `core/io.c`, `core/lang.c` и др.) — только
  модуль.
- Не реализовывать `platform/file_manager.c` — только заглушки.
- Не писать тесты — вердикт `mvn compile`.
- Не править C-исходники (кроме маркера `.done`).
- Не переименовывать `FileObj.kt` в `File.kt` — исключение именования
  документировано в `module-conventions.md` и в KDoc самого файла.
- Не править KDoc `city/Message.kt`: «`fileExists` → 0 (`core/FileObj.kt`)»
  остаётся правдивым после переноса (заглушка смещается на уровень
  `platformFileManager*`, поведение то же).

## Decisions

### D1. Домашний файл — `FileObj.kt`, перепись на месте

`file.c` в PascalCase даёт `File`, который конфликтует с `java.io.File`/
`kotlin.io.File` — исключение именования задокументировано в
`module-conventions.md` («`file.c` → `FileObj`») и в KDoc `FileObj.kt`
(«при переносе `core/file.c` этот файл дополняется реальными функциями на
месте»). Правило задачи 2 из `.agents/tasks/core_file.md`: файл существует и
KDoc говорит, что это заглушка → **переписать**. Решение: переписать
`FileObj.kt` на месте (имя файла не меняется); сигнатуры существующих
объявлений сохраняются (D2, D6), потребители не правятся.

- **Альтернатива: переименовать в `File.kt`** — отклонена: исключение
  именования документировано в двух местах (conventions + KDoc файла);
  `File.kt` ввело бы конфликт имён с `java.io.File` в файле, где живёт
  `RandomAccessFile`; правило задачи 4 из `.agents/tasks/core_file.md` —
  «одноимённый файл в CamelCase» — `FileObj` и есть устоявшееся имя модуля.
- **Альтернатива: новый файл `File.kt` + удаление `FileObj.kt`** — отклонена:
  потребители импортируют `fileOpen`/`fileClose`/`fileExists`/`FILE_NAME_MAX`
  по имени (тот же пакет), но KDoc-ссылки `[fileOpen]` и маркер «домашний
  файл» привязаны к `FileObj.kt`; перепись на месте — минимальное изменение.

### D2. `fileOpen`/`fileClose`/`fileRemove` — делегирование платформенным заглушкам

Три функции — однострочные делегаты C (`file.c:9–17`, `:83–86`):

- `fileOpen(filename: String, mode: String): RandomAccessFile? =
  platformFileManagerOpenFile(filename, mode)` — тип `RandomAccessFile?`
  сохраняется (решение заглушки: «`RandomAccessFile` — единственный тип JDK с
  обоими режимами»; C-`FILE *` → потоковый тип JDK, `type-mapping.md`).
- `fileClose(stream: RandomAccessFile?): Int =
  platformFileManagerCloseFile(stream)`.
- `fileRemove(filename: String): Int = platformFileManagerRemoveFile(filename)`.

Поведение не меняется: `platformFileManagerOpenFile` — заглушка (null),
поэтому `configLoad`/`configSave` и `getCaseCorrectedFile` продолжают вести
себя как до переноса; цепочка заглушки просто смещается на уровень
`platform/FileManager.kt`. Расхождение зафиксировать в KDoc: C-делегат
возвращает `FILE *` платформы, Kotlin — `RandomAccessFile?`.

- **Альтернатива: `fileOpen` с реальной реализацией через `java.io.File`** —
  отклонена: правило «транслитерация, не улучшение» + «не реализуй чужие
  модули заодно» (`stubs-and-markers.md`): C-делегат делегирует
  `platform_file_manager_open_file`, а не `fopen` напрямую; реальная
  реализация — при переносе `platform/file_manager.c`.

### D3. Заглушки `platform/FileManager.kt` — состав и тела

Файл дополняется 3 функциями (по `stubs-and-markers.md` — только объявления,
нужные `file.c`; сигнатуры — `platform/file_manager.h:67–82`):

- `platformFileManagerOpenFile(filename: String, mode: String):
  RandomAccessFile?` → `null` — «файл не найден» (значение нетронутого
  C-состояния: `fopen` не открыл файл). В C платформенно-зависима
  (`file_manager.c:230` Windows `_wfopen` + wchar-конверсия, `:253` Android
  `fdopen`, `:269` Emscripten `fopen` + file cache, `:288` Linux `fopen` +
  опциональный file cache).
- `platformFileManagerCloseFile(stream: RandomAccessFile?): Int` → `0` —
  «закрыт успешно» (C `fclose` возвращает 0 при успехе, `file_manager.c:312`;
  значение нетронутого состояния: закрывать нечего).
- `platformFileManagerRemoveFile(filename: String): Int` → `0` — «удаление не
  удалось» (C возвращает `remove(filename) == 0` → 1 при успехе; нетронутое
  состояние: файла нет → 0; `file_manager.c:243/262/275/302`).

KDoc каждой: **заглушка** в первой строке, C-имя, что реально делает C,
последствие для вызывающего кода (`fileOpen` всегда null → `configLoad` на
дефолтах, `getCaseCorrectedFile` всегда null; `fileRemove` всегда 0).
`platformFileManagerCompareFilename` **не дублируется** — уже есть,
`fileHasExtension` зовёт её как есть (D4).

- **Альтернатива: `platformFileManagerOpenFile` с реальной реализацией** —
  отклонена: то же правило «не реализуй чужие модули заодно»; файл — домашний
  для будущего полного порта `platform/file_manager.c` и дополнится на месте.

### D4. `fileHasExtension` — `String?`, transliteration do-while через `indexOf`

C (`file.c:19–33`): пустое/null-расширение → 1; иначе do-while-скан до первой
точки или NUL; точка найдена — сравнить часть после точки; не найдена —
`filename--` (указатель на последний символ) и сравнить. Перенос:

```kotlin
fun fileHasExtension(filename: String, extension: String?): Int {
    if (extension.isNullOrEmpty()) return 1
    val dotIndex = filename.indexOf('.')
    val part = if (dotIndex >= 0) filename.substring(dotIndex + 1)
               else filename.takeLast(1)
    return if (platformFileManagerCompareFilename(part, extension) == 0) 1 else 0
}
```

`indexOf('.')` — точный аналог do-while-скана (первое вхождение, стоп на
конце строки; прецедент `porting-063`, D6: `indexOf('/', dirLen)`). Ветка
`filename--` → `takeLast(1)` (последний символ; для пустого имени — `""`, как
в C: NUL на позиции 0). Параметр `extension: String?` — C-проверка
`!extension` (NULL-проверка → nullable, `type-mapping.md`).

Последствие заглушки компаратора: `platformFileManagerCompareFilename` всегда
0 → функция возвращает 1 для любого непустого расширения — зафиксировать в
KDoc.

- **Альтернатива: буквальный do-while с индексом** — отклонён: Kotlin-`String`
  не NUL-терминирован, цикл потребовал бы сентинел; `indexOf` сохраняет
  семантику (первая точка) и форму сверки.

### D5. `fileChangeExtension`/`fileAppendExtension`/`fileRemoveExtension` — возвращаемое значение вместо in-place

C мутирует `char`-буфер на месте (`void`-возврат, `file.c:35–76`);
Kotlin-`String` неизменяема. `type-mapping.md`: «`T*` — выходной параметр →
возвращаемое значение». Перенос — три функции, возвращающие изменённую
строку:

- `fileChangeExtension(filename: String, newExtension: String): String` —
  первая точка: `filename.substring(0, dotIndex) + newExtension.take(3)`;
  точки нет — `filename` без изменений (ветка C `if (c == '.')`). C пишет
  ровно 4 байта (`e[0]`, `e[1]`, `e[2]`, NUL) — расширение ожидается из 3
  символов (`file.h:16`); `take(3)` воспроизводит и 3-символьное, и
  короткое (`"md"` → `e[2] = '\0'`), и длинное (`"abcd"` → `"abc"`) расширение.
- `fileAppendExtension(filename: String, extension: String): String` —
  `filename + "." + extension.take(3)` (C дописывает '.' + `e[0..2]` + NUL в
  конец буфера).
- `fileRemoveExtension(filename: String): String` — первая точка:
  `filename.substring(0, dotIndex)` (C пишет NUL на позиции точки); точки нет
  — без изменений. C-параметр `uint8_t *filename` — NUL-терминированная
  строка (скан по '.'), не байтовый буфер → `String` (`type-mapping.md`:
  «`const char*` во внутренней логике → `String`»).

Расхождение зафиксировать в KDoc каждой: C мутирует буфер на месте
(`void`), Kotlin возвращает новую строку — вызывающий код присваивает
`filename = fileChangeExtension(filename, ...)`. Kotlin-потребителей у этих
трёх функций пока нет (C-потребители — `core/image.c`,
`window/file_dialog.c`, `window/cck_selection.c`, `game/file.c` — не
портированы), разрыва нет.

- **Альтернатива: параметр `StringBuilder` (in-place)** — отклонён: в проекте
  нет прецедента `StringBuilder` в API модулей; `type-mapping.md` прямо
  отображает выходной параметр в возвращаемое значение; C-потребители,
  которые будут портированы позже, примут форму с возвратом.

### D6. `fileExists` — параметр `ByteArray` сохраняется, конвертация до первого NUL

C (`file.c:78–81`): `NULL != dir_get_file(filename, localizable)`. Заглушка
уже задокументировала отклонение от C-типа: «Параметр — `ByteArray`, не
`String`: единственный вызов передаёт буфер `video_file[FILE_NAME_MAX]`
(результат `encodingToUtf8`) — порт следует вызывающему коду». Решение:
сохранить `ByteArray` (правило задачи 2 — перепись заглушки с сохранением
сигнатур; `city/Message.kt` не правится):

```kotlin
fun fileExists(filename: ByteArray, localizable: Int): Int {
    var len = 0
    while (len < filename.size && filename[len] != 0.toByte()) len++
    val name = String(filename, 0, len, Charsets.UTF_8)
    return if (dirGetFile(name, localizable) != null) 1 else 0
}
```

Конвертация: буфер — NUL-терминированная UTF-8 строка (признак конца строки —
`0.toByte()`, `type-mapping.md`); `dirGetFile` принимает `String` →
конвертация до первого NUL. Поведение: `dirGetFile` всегда null (заглушки
платформенного слоя) → `fileExists` всегда 0 — значение нетронутого C-состояния
(dir-слой пуст); ветка видео в `hasVideo` (`city/Message.kt`) остаётся мёртвой
до переноса `platform/file_manager.c` — зафиксировать в KDoc.

- **Альтернатива: параметр `String` + правка вызова в `city/Message.kt`** —
  отклонена: overturn-ит задокументированное решение заглушки («порт следует
  вызывающему коду»); потребовал бы правки второго файла без производственной
  необходимости (прецедент `porting-060`: «сигнатуры существующих методов не
  изменились — 10 потребителей не правятся»).

### D7. Структура файла и порядок объявлений

Порядок `FileObj.kt` (по `module-conventions.md`): KDoc файла-заголовка (C-модули
`core/file.c` + `core/file.h`; исключение именования `FileObj`; C-потребители —
18 файлов, справочно; контракт расширений из `file.h:10–17`) → константа
`FILE_NAME_MAX = 300` (`file.h:19`) → публичные функции в порядке `.c`:
`fileOpen` (`file.c:9–12`), `fileClose` (`:14–17`), `fileHasExtension`
(`:19–33`), `fileChangeExtension` (`:35–48`), `fileAppendExtension` (`:50–63`),
`fileRemoveExtension` (`:65–76`), `fileExists` (`:78–81`), `fileRemove`
(`:83–86`). Static-состояния, private-хелперов и типов нет. Стиль KDoc — по
образцу текущих KDoc `FileObj.kt`/`Dir.kt` (ссылки на строки C, последствия).

### D8. KDoc-ссылки потребителей — Config.kt и Dir.kt

После переноса формулировки «`fileOpen`/`fileClose` — заглушки до переноса
`core/file.c`» становятся неактуальными (модуль перенесён; заглушка сместилась
на уровень `platformFileManager*`). Правки (только текст KDoc, поведение не
меняется):

- `core/Config.kt` — 3 места: KDoc файла-заголовка (строка 24: «`fileOpen`/
  `fileClose` — заглушки до переноса `core/file.c`»), KDoc `configLoad`
  (строка 367: «Последствие заглушки `[fileOpen]`: до переноса `core/file.c`
  файл всегда «не найден»»), KDoc `configSave` (строка 409: аналогично) —
  новая формулировка: делегирование `platformFileManagerOpenFile`/`CloseFile`
  — заглушкам до переноса `platform/file_manager.c`; последствие то же
  (загрузка на дефолтах, сохранение логирует ошибку).
- `core/Dir.kt` — 1 место: KDoc файла-заголовка (строки 31–32: «`core/FileObj.kt`
  (`fileOpen`/`fileClose` — заглушки, `FILE_NAME_MAX`) — перенесены») —
  «заглушки» → фактическое состояние (реализованы, делегируют заглушкам
  `platformFileManager*`).
- `city/Message.kt` — **не правится**: «`fileExists` → 0 (`core/FileObj.kt`)»
  остаётся правдивым (поведение то же).

- **Альтернатива: не трогать KDoc потребителей** — отклонена: KDoc-культура
  проекта сверяет ссылки с фактическим состоянием (прецедент `porting-063`,
  таска 2.3 — правка KDoc `Io.kt` при переезде констант; `porting-069`,
  таска 3.32 — правка потребителя при изменении API модуля); устаревшая
  отсылка «до переноса `core/file.c`» в файле, который этот перенос и
  завершает, была бы заметна при ревью.

## Risks / Trade-offs

- [`fileOpen` всё ещё возвращает null] `platformFileManagerOpenFile` —
  заглушка (D3): `configLoad`/`configSave` и `getCaseCorrectedFile` ведут себя
  как до переноса → приемлемо и честно: это состояние «нет платформенного
  файлового слоя»; последствие зафиксировано в KDoc заглушки и спеке;
  реальная реализация — при переносе `platform/file_manager.c`.
- [`fileExists` всё ещё возвращает 0] `dirGetFile` → null (заглушки) → ветка
  видео в `hasVideo` (`city/Message.kt`) мертва → приемлемо: то же состояние
  «нет платформенного слоя»; зафиксировано в KDoc.
- [`fileHasExtension` всегда 1 при непустом расширении]
  `platformFileManagerCompareFilename` — заглушка (всегда 0) → сравнение
  «part» с расширением всегда «равно» → приемлемо: последствие заглушки
  платформенного слоя, зафиксировано в KDoc; реальная сортировка/сравнение —
  при переносе `platform/file_manager.c`.
- [Возврат строки вместо in-place мутации] D5 — расхождение с C-формой
  (`void` + буфер): Kotlin-потребителей у трёх функций расширения пока нет →
  разрыва нет; будущие C-потребители (`game/file.c`, `window/file_dialog.c`)
  при переносе примут форму с возвратом; расхождение — в KDoc каждой функции.
- [Конвертация `ByteArray` в `fileExists`] Буфер `FILE_NAME_MAX` байт с
  хвостовыми нулями; конвертация до первого NUL; если NUL нет — весь буфер как
  строка → приемлемо: C-буфер всегда NUL-терминирован (`encodingToUtf8`
  завершает нулём); расхождение зафиксировано в KDoc.
- [Промежуточное состояние KDoc] Правки KDoc `Config.kt`/`Dir.kt` (D8)
  выполняются после переписи `FileObj.kt` → до их выполнения ссылки
  «до переноса `core/file.c`» устарели → приемлемо: вердикт — `mvn compile` в
  финальной таске; KDoc-правки — соседние таски одного прогона.

## Migration Plan

Порядок тасок (последовательно, каждая сразу помечается `- [x]`):
проверки (маркер `file.done`, состояние `FileObj.kt`, зависимости) →
заглушки `platform/FileManager.kt` → перепись `core/FileObj.kt` → KDoc
`Config.kt` → KDoc `Dir.kt` → `mvn compile` → маркер `file.done` →
переименование задачи в `core_file_done.md`. Откат: `git checkout`
`FileObj.kt`/`Config.kt`/`Dir.kt`/`FileManager.kt`, удалить `file.done`,
вернуть имя файла задачи — других правок нет.