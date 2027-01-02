# Spec Delta

## Purpose

Модуль file — утилиты файлового слоя Julius: открытие/закрытие/удаление
файла (делегирование платформенному файловому менеджеру), операции с
расширением файла, проверка существования через dir-слой. Перенос
`core/file.c` (+ `core/file.h`) в `core/FileObj.kt` как перепись заглушки;
заглушки зависимости `platform/file_manager.h` в `platform/FileManager.kt`.

## ADDED Requirements

### Requirement: Файл модуля `core/FileObj.kt` — полный порт

Весь модуль `core/file.c` + `core/file.h` SHALL жить в одном Kotlin-файле
`core/FileObj.kt`: KDoc файла-заголовка → константа `FILE_NAME_MAX` → 8
публичных функций в порядке `.c`: `fileOpen`, `fileClose`, `fileHasExtension`,
`fileChangeExtension`, `fileAppendExtension`, `fileRemoveExtension`,
`fileExists`, `fileRemove`. Файл — перепись заглушки; сигнатуры существующих
`fileOpen`/`fileClose`/`fileExists`/`FILE_NAME_MAX` сохраняются.

#### Scenario: Состав файла

- **WHEN** прочитан `core/FileObj.kt` после переноса
- **THEN** файл содержит KDoc файла-заголовка, константу `FILE_NAME_MAX =
  300` и все 8 публичных функций в порядке `.c`; других файлов модуля не
  создаётся

#### Scenario: Файл без заглушек

- **WHEN** прочитан `core/FileObj.kt` после переноса
- **THEN** ни одно объявление модуля не помечено **заглушкой** в KDoc — у
  всех реальное тело (единственная незавершённая зависимость —
  `platformFileManager*`, живёт в `platform/FileManager.kt`, а не в файле
  модуля)

#### Scenario: Сигнатуры сохранены

- **WHEN** прочитан `core/FileObj.kt` после переноса
- **THEN** сигнатуры `fileOpen(String, String): RandomAccessFile?`,
  `fileClose(RandomAccessFile?): Int`, `fileExists(ByteArray, Int): Int` и
  `FILE_NAME_MAX = 300` совпадают с заглушкой — потребители (`Config.kt`,
  `Dir.kt`, `city/Message.kt`) компилируются без правок

### Requirement: Делегирование платформенному файловому менеджеру

`fileOpen(filename, mode)` SHALL делегировать в
`platformFileManagerOpenFile(filename, mode)` (`file.c:9–12`); `fileClose(stream)`
SHALL делегировать в `platformFileManagerCloseFile(stream)` (`file.c:14–17`);
`fileRemove(filename)` SHALL делегировать в `platformFileManagerRemoveFile(filename)`
(`file.c:83–86`).

#### Scenario: Открытие при заглушке платформенного менеджера

- **WHEN** вызван `fileOpen("julius.ini", "rt")` и
  `platformFileManagerOpenFile` — заглушка (всегда null)
- **THEN** возвращено null — «файл не найден» (значение нетронутого C-состояния:
  `fopen` не открыл файл)

#### Scenario: Закрытие файла

- **WHEN** вызван `fileClose(stream)` и `platformFileManagerCloseFile` —
  заглушка
- **THEN** возвращено 0 (значение нетронутого C-состояния: `fclose` успешного
  закрытия)

#### Scenario: Удаление файла

- **WHEN** вызван `fileRemove("julius.ini")` и `platformFileManagerRemoveFile`
  — заглушка
- **THEN** возвращено 0 — «удаление не удалось» (значение нетронутого C-состояния:
  файла нет)

### Requirement: Проверка расширения файла

`fileHasExtension(filename, extension)` SHALL возвращать 1, если расширение
null или пустое; иначе SHALL найти в имени файла первую точку и сравнить часть
после неё с расширением через `platformFileManagerCompareFilename` (результат
0 → 1); если точки нет — SHALL сравнить последний символ (`file.c:19–33`).

#### Scenario: Пустое расширение

- **WHEN** вызван `fileHasExtension("file.txt", "")` или с `extension == null`
- **THEN** возвращено 1 (ветка C `!extension || !*extension`)

#### Scenario: Расширение есть

- **WHEN** вызван `fileHasExtension("file.txt", "txt")` и
  `platformFileManagerCompareFilename` — заглушка (всегда 0)
- **THEN** возвращено 1 (часть после точки «txt» сравнена с расширением)

#### Scenario: Точки нет

- **WHEN** вызван `fileHasExtension("file", "txt")`
- **THEN** с расширением сравнён последний символ имени («e») — ветка C
  `filename--`; при заглушке компаратора возвращено 1

### Requirement: Изменение расширения файла

Три функции SHALL возвращать изменённую строку (C мутирует `char`-буфер на
месте с `void`-возвратом; Kotlin-`String` неизменяема):
`fileChangeExtension` заменяет расширение после первой точки на первые 3
символа нового расширения (точки нет — без изменений); `fileAppendExtension`
дописывает «.» + первые 3 символа расширения; `fileRemoveExtension` обрезает
строку на первой точке (точки нет — без изменений) (`file.c:35–76`).

#### Scenario: Замена расширения

- **WHEN** вызван `fileChangeExtension("file.txt", "md")`
- **THEN** возвращено «file.md» (C пишет `e[0..2]` + NUL — расширение
  ожидается из 3 символов, `file.h:16`)

#### Scenario: Точки нет — замена без изменений

- **WHEN** вызван `fileChangeExtension("file", "md")`
- **THEN** возвращено «file» (ветка C `if (c == '.')` не выполнена)

#### Scenario: Добавление расширения

- **WHEN** вызван `fileAppendExtension("file", "txt")`
- **THEN** возвращено «file.txt» (C дописывает '.' + `e[0..2]` + NUL в конец)

#### Scenario: Удаление расширения

- **WHEN** вызван `fileRemoveExtension("file.txt")`
- **THEN** возвращено «file» (C пишет NUL на позиции точки); при
  `fileRemoveExtension("file")` — «file» без изменений

### Requirement: Существование файла

`fileExists(filename, localizable)` SHALL возвращать 1, если
`dirGetFile(filename, localizable)` отличен от null (`file.c:78–81`).
Параметр — `ByteArray` (буфер строки — зафиксированное решение заглушки:
«порт следует вызывающему коду», единственный вызов `hasVideo` передаёт буфер
`video_file[FILE_NAME_MAX]`); порт SHALL конвертировать буфер в `String` до
первого NUL.

#### Scenario: Файл не найден — состояние заглушек

- **WHEN** вызван `fileExists(videoFile, MAY_BE_LOCALIZED)` и `dirGetFile`
  возвращает null (dir-слой пуст — заглушки платформенного менеджера)
- **THEN** возвращено 0 (значение нетронутого C-состояния: dir-слой пуст)

#### Scenario: Конвертация буфера

- **WHEN** вызван `fileExists` с буфером, содержащим NUL-терминированную
  строку
- **THEN** `dirGetFile` вызвана со `String`, отрезанной до первого NUL

### Requirement: Зависимости модуля

Модуль SHALL зависеть от: `core/Dir.kt` (`dirGetFile` — перенесён,
porting-063) и `platform/FileManager.kt` (`platformFileManagerCompareFilename`
— **заглушка**, есть; `platformFileManagerOpenFile`/`CloseFile`/`RemoveFile` —
**заглушки**, добавляются в этом change; реальная реализация —
`platform/file_manager.c`, не перенесён). `core/string.h` — неиспользуемый
include `file.c` (вызовов `string_*` нет), зависимости не создаёт.

#### Scenario: Состав зависимостей

- **WHEN** сверены includes `file.c` (`core/file.h`, `core/string.h`,
  `platform/file_manager.h`, `<stdio.h>`, `<stdlib.h>`) с фактическими
  зависимостями
- **THEN** `dirGetFile` найдена в `core/Dir.kt`;
  `platformFileManagerCompareFilename` — в `platform/FileManager.kt`;
  `platformFileManagerOpenFile`/`CloseFile`/`RemoveFile` добавлены заглушками
  с сигнатурами, совпадающими с `platform/file_manager.h:67–82`;
  `core/string.h` не даёт зависимостей (в `file.c` нет вызовов `string_*`)

### Requirement: Заглушки `platform/FileManager.kt`

`platform/FileManager.kt` SHALL быть дополнен 3 заглушками
`platform/file_manager.h` (файл — домашний для будущего полного порта
`platform/file_manager.c`, дополняется на месте):
`platformFileManagerOpenFile(filename: String, mode: String): RandomAccessFile?`
(тело: null), `platformFileManagerCloseFile(stream: RandomAccessFile?): Int`
(тело: 0), `platformFileManagerRemoveFile(filename: String): Int` (тело: 0).
KDoc каждой: **заглушка**, C-имя, что реально делает C, последствие.

#### Scenario: Состав файла

- **WHEN** прочитан `platform/FileManager.kt` после переноса
- **THEN** файл содержит существующие 5 констант и 3 функции (не меняются) и
  3 новые функции с сигнатурами, совпадающими с `platform/file_manager.h:67–82`

#### Scenario: Тела заглушек

- **WHEN** прочитаны тела новых функций
- **THEN** null / 0 / 0 — значения нетронутого C-состояния (`fopen` не открыл
  файл, `fclose` нечего закрывать, `remove` несуществующего файла); у каждой —
  пометка **заглушка** со ссылкой на `platform/file_manager.c`

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления: файла-заголовка (каким
C-модулям соответствует, исключение именования `FileObj`, C-потребители) и
каждого члена (C-имя, ссылка на строки `file.c`/`file.h`, расхождения —
in-place буфер → возвращаемое значение, расширение из 3 символов, параметр
`ByteArray`). KDoc-ссылки потребителей SHALL быть актуальны: `core/Config.kt`
(3 места) и `core/Dir.kt` (1 место).

#### Scenario: KDoc членов модуля

- **WHEN** прочитан KDoc `core/FileObj.kt`
- **THEN** первая строка KDoc каждого объявления — суть с C-именем в
  скобках; у файла-заголовка — ссылки на `core/file.c` и `core/file.h` и
  исключение именования `FileObj`; у функций расширения — расхождение
  in-place буфер → возвращаемое значение

#### Scenario: KDoc потребителей актуален

- **WHEN** прочитаны KDoc `core/Config.kt` и `core/Dir.kt`
- **THEN** ссылки на `fileOpen`/`fileClose` описывают фактическое состояние
  (делегирование заглушкам `platformFileManager*`) — формулировки «до
  переноса `core/file.c`» больше нет

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/core/file.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках. Если маркер существует до
начала переноса — работа прерывается с сообщением (правило задачи 3 из
`.agents/tasks/core_file.md`).

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/core/file.done` существует, размер 0 байт

#### Scenario: Маркер отсутствует до начала

- **WHEN** выполнена предварительная проверка и `original/src/core/file.done`
  уже существует
- **THEN** работа прервана, о модуле сообщено пользователю (модуль уже
  обработан)

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное новое изменение — файл `file.done`