# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`) (правило замечания 4 из `.agents/tasks/core_file.md`). Каждая таска
затрагивает не более одного файла (правило замечания 2). Тесты не пишутся —
критерий приёмки: успешная компиляция. `file.c` — 86 строк (< 500), поэтому
конвертация — одна таска 3.1 (правило задачи 3 из `.agents/tasks/core_file.md`
о дроблении не сработало). Категории — по правилу задачи 1 из
`.agents/tasks/core_file.md`.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/core/file.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан;
  правило задачи 3 из `.agents/tasks/core_file.md`). Верификация: команда
  выполнена, результат зафиксирован (файла нет — продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/core/FileObj.kt`: отсутствует /
  заглушка (KDoc «ЗАГЛУШКА»/«**заглушка**»/«файл-заглушка») / реализован
  (правила задач 2–3 из `.agents/tasks/core_file.md`). Верификация: чтение
  файла выполнено, состояние зафиксировано (ожидаемо: файл **существует,
  заглушка** — KDoc «Файлы — файл-заглушка модуля `core/file.c` (+
  `core/file.h`)», объявления `FILE_NAME_MAX`, `fileOpen`, `fileClose`,
  `fileExists`; стратегия «перепись заглушки», D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): includes `file.c:1–6` — `core/file.h` (→ `core/dir.h` →
  `dir_get_file` → `core/Dir.kt`), `core/string.h` (ожидаемо неиспользуемый
  include — вызовов `string_*` в `file.c` нет), `platform/file_manager.h`
  (`platform_file_manager_open_file`, `platform_file_manager_close_file`,
  `platform_file_manager_compare_filename`, `platform_file_manager_remove_file`
  → пакет `platform`), `<stdio.h>`/`<stdlib.h>` (типы → средства Kotlin,
  D2–D6); includes `file.h` — `core/dir.h`, `<stdint.h>`, `<stdio.h>`,
  `<stdlib.h>`. Недостающие (ожидаемо: `platformFileManagerOpenFile`,
  `platformFileManagerCloseFile`, `platformFileManagerRemoveFile` — в
  `platform/FileManager.kt` есть только `platformFileManagerListDirectoryContents`,
  `platformFileManagerShouldCaseCorrectFile`,
  `platformFileManagerCompareFilename` + константы `TYPE_*`/`LIST_*`) —
  заглушки добавляются таской 2.2 (правило задачи 4 из
  `.agents/tasks/core_file.md`; `stubs-and-markers.md`, порядок «если
  зависимость нужна, а её нет»). Верификация: includes сверены с фактическими
  зависимостями; `dirGetFile` найдена в `core/Dir.kt`;
  `platformFileManagerCompareFilename` — в `platform/FileManager.kt`; поиск по
  `src/main/kotlin` подтверждает отсутствие `platformFileManagerOpenFile`/
  `CloseFile`/`RemoveFile` (ожидаемо: ничего не найдено).
- [x] 2.2 Дополнить `src/main/kotlin/com/bsl90/exp/julius/platform/FileManager.kt`
  тремя заглушками `platform/file_manager.h` (D3; файл — домашний для
  будущего полного порта `platform/file_manager.c`, дополняется на месте):
  `platformFileManagerOpenFile(filename: String, mode: String):
  RandomAccessFile?` (порт `file_manager.h:67`, тело: `null`),
  `platformFileManagerCloseFile(stream: RandomAccessFile?): Int` (порт
  `file_manager.h:75`, тело: 0), `platformFileManagerRemoveFile(filename:
  String): Int` (порт `file_manager.h:82`, тело: 0). KDoc каждой: **заглушка**
  в первой строке, C-имя, что реально делает C (`file_manager.c:230/253/269/288`
  — платформенно-зависимый `fopen`-вариант; `:312` — `fclose`;
  `:243/262/275/302` — `remove`/`_wremove`/`android_remove_file`), последствие
  для вызывающего кода (`fileOpen` всегда null → `configLoad` на дефолтах и
  `getCaseCorrectedFile` всегда null; `fileClose` — 0; `fileRemove` всегда 0).
  Существующие 5 констант и 3 функции не меняются. Единственный файл таски —
  `FileManager.kt`. Верификация: файл содержит 3 новые функции с сигнатурами,
  совпадающими с C-заголовками `file_manager.h:67–82` до последнего параметра;
  пометка **заглушка** у всех трёх; тела `null`/0/0.

## 3. Конвертация

- [x] 3.1 Переписать `src/main/kotlin/com/bsl90/exp/julius/core/FileObj.kt`
  (D1–D7): KDoc файла-заголовка (C-модули `core/file.c` + `core/file.h`;
  исключение именования `FileObj` — `module-conventions.md`; C-потребители —
  18 файлов, справочно; контракт расширений из `file.h:10–17`: расширение
  начинается с первой точки, параметры — 3 символа без ведущей точки) →
  константа `FILE_NAME_MAX = 300` (`file.h:19`) → публичные функции в порядке
  `.c`: `fileOpen(filename: String, mode: String): RandomAccessFile?`
  (`file.c:9–12`, D2: делегирование `platformFileManagerOpenFile`),
  `fileClose(stream: RandomAccessFile?): Int` (`file.c:14–17`, D2),
  `fileHasExtension(filename: String, extension: String?): Int`
  (`file.c:19–33`, D4: `isNullOrEmpty()` → 1, `indexOf('.')`, ветка без точки
  — `takeLast(1)`, сравнение через `platformFileManagerCompareFilename`),
  `fileChangeExtension(filename: String, newExtension: String): String`
  (`file.c:35–48`, D5: `substring(0, dotIndex) + newExtension.take(3)`, точки
  нет — без изменений), `fileAppendExtension(filename: String, extension:
  String): String` (`file.c:50–63`, D5: `filename + "." + extension.take(3)`),
  `fileRemoveExtension(filename: String): String` (`file.c:65–76`, D5:
  `substring(0, dotIndex)`, точки нет — без изменений), `fileExists(filename:
  ByteArray, localizable: Int): Int` (`file.c:78–81`, D6: конвертация буфера
  в `String` до первого NUL, `dirGetFile(name, localizable) != null`),
  `fileRemove(filename: String): Int` (`file.c:83–86`, D2: делегирование
  `platformFileManagerRemoveFile`). Импорт `com.bsl90.exp.julius.platform.*`
  для трёх `platformFileManager*`-вызовов (другой пакет); `dirGetFile` — тот
  же пакет `core`, импорт не нужен. KDoc каждого объявления: суть с C-именем
  в скобках, ссылка на строки C, расхождения (in-place буфер → возвращаемое
  значение, расширение из 3 символов, параметр `ByteArray`, `RandomAccessFile?`
  вместо `FILE *`) — по D2, D4–D6. Стиль KDoc — по образцу текущих KDoc
  `FileObj.kt` и `core/Dir.kt`. Единственный файл таски — `FileObj.kt`.
  Верификация: файл содержит KDoc файла-заголовка, `FILE_NAME_MAX` и все 8
  публичных функций с реальными телами (без пометки **заглушка**); сигнатуры
  `fileOpen`/`fileClose`/`fileExists`/`FILE_NAME_MAX` совпадают с заглушкой
  (проверка — таска 4.1).
- [x] 3.2 Привести KDoc `src/main/kotlin/com/bsl90/exp/julius/core/Config.kt`
  в соответствие с переносом (D8; только текст KDoc, поведение не меняется) —
  3 места: KDoc файла-заголовка (строка 24: «`fileOpen`/`fileClose` —
  заглушки до переноса `core/file.c`»), KDoc `configLoad` (строка 367:
  «Последствие заглушки `[fileOpen]`: до переноса `core/file.c` файл всегда
  «не найден»»), KDoc `configSave` (строка 409: аналогично) — новая
  формулировка: `fileOpen`/`fileClose` делегируют `platformFileManagerOpenFile`/
  `platformFileManagerCloseFile` — заглушкам до переноса
  `platform/file_manager.c`; последствие то же (загрузка на дефолтах,
  сохранение логирует ошибку). Единственный файл таски — `Config.kt`.
  Верификация: в KDoc `Config.kt` не осталось формулировки «до переноса
  `core/file.c`»; ссылки описывают делегирование заглушкам
  `platformFileManager*`.
- [x] 3.3 Привести KDoc `src/main/kotlin/com/bsl90/exp/julius/core/Dir.kt` в
  соответствие с переносом (D8; только текст KDoc) — 1 место: KDoc
  файла-заголовка (строки 31–32: «`core/FileObj.kt` (`fileOpen`/`fileClose` —
  заглушки, `FILE_NAME_MAX`) — перенесены») — «заглушки» → фактическое
  состояние (реализованы, делегируют заглушкам `platformFileManager*`).
  Единственный файл таски — `Dir.kt`. Верификация: KDoc файла-заголовка
  `Dir.kt` описывает фактическое состояние `fileOpen`/`fileClose`.

## 4. Финальные проверки и маркер

- [x] 4.1 Проверить компиляцию: `mvn compile` из корня проекта — зелёная
  сборка (правило задачи 6 из `.agents/tasks/core_file.md`; заодно
  подтверждает, что потребители `Config.kt`/`Dir.kt`/`city/Message.kt` не
  сломаны — сигнатуры сохранены). Верификация: команда выполнена, BUILD
  SUCCESS.
- [x] 4.2 Создать пустой маркер `original/src/core/file.done`
  (правило задачи 8; единственная правка в `original/`). Верификация:
  `git status original/` показывает единственное новое изменение —
  `file.done`, размер 0 байт.
- [x] 4.3 Переименовать `.agents/tasks/core_file.md` в
  `.agents/tasks/core_file_done.md` (правило задачи 8). Верификация:
  файл `core_file_done.md` существует, `core_file.md` — нет.

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.