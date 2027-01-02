# Proposal

## Why

Продолжается перенос игры Julius с C на Kotlin модуль за модулем (задача
`.agents/tasks/core_file.md`). Модуль `core/file` — утилиты файлового слоя:
открытие/закрытие файла (делегирование платформенному файловому менеджеру),
операции с расширением (`file_has_extension`, `file_change_extension`,
`file_append_extension`, `file_remove_extension`), проверка существования
(`file_exists` через dir-слой) и удаление файла. Kotlin-файл модуля
`core/FileObj.kt` существует, но **является заглушкой** (KDoc: «Файлы —
файл-заглушка модуля `core/file.c` (+ `core/file.h`)»): `FILE_NAME_MAX`,
`fileOpen`, `fileClose`, `fileExists` — no-op, поэтому `configLoad`/
`configSave` (`core/Config.kt`) всегда работают на дефолтах, а ветка видео в
`hasVideo` (`city/Message.kt`) мертва. Имя `FileObj` — документированное
исключение именования (`module-conventions.md`: «`file.c` → `FileObj`» —
PascalCase-имя `File` конфликтует с `java.io.File`); KDoc `FileObj.kt` сам
обещает перенос: «при переносе `core/file.c` этот файл дополняется реальными
функциями на месте». Маркер `original/src/core/file.done` отсутствует.

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/core/FileObj.kt` — полный
  порт `core/file.c` + `core/file.h` в одном файле: константа `FILE_NAME_MAX`
  и 8 публичных функций в порядке `.c`: `fileOpen`, `fileClose`,
  `fileHasExtension`, `fileChangeExtension`, `fileAppendExtension`,
  `fileRemoveExtension`, `fileExists`, `fileRemove`. Файл — перепись заглушки
  (правило задачи 2 из `.agents/tasks/core_file.md`); сигнатуры существующих
  `fileOpen`/`fileClose`/`fileExists`/`FILE_NAME_MAX` сохраняются (прецедент
  `porting-060`/`porting-061` — потребители не правятся).
- Добавить в `src/main/kotlin/com/bsl90/exp/julius/platform/FileManager.kt`
  заглушки зависимости `platform/file_manager.h`: `platformFileManagerOpenFile`
  (тело: `null`), `platformFileManagerCloseFile` (тело: 0),
  `platformFileManagerRemoveFile` (тело: 0). Файл — домашний для будущего
  полного порта `platform/file_manager.c`, дополняется на месте (прецедент
  `porting-063`, D7). `platformFileManagerCompareFilename` уже есть —
  используется `fileHasExtension` как есть.
- Привести KDoc-ссылки потребителей на состояние заглушки `fileOpen`/
  `fileClose` в соответствие: `core/Config.kt` (3 места: KDoc файла,
  `configLoad`, `configSave` — «заглушки до переноса `core/file.c`») и
  `core/Dir.kt` (KDoc файла — «`fileOpen`/`fileClose` — заглушки»).
  Поведение не меняется (заглушка смещается на уровень
  `platformFileManager*`), правится только текст KDoc.
- По завершении — маркер `original/src/core/file.done` и переименование
  задачи в `.agents/tasks/core_file_done.md`.

## Capabilities

### New Capabilities

- `porting-070-core-file`: модуль file — утилиты файлового слоя игры
  (открытие/закрытие/удаление файла, операции с расширением, проверка
  существования через dir-слой), перенос `core/file.c` (+ `core/file.h`) в
  `core/FileObj.kt`; имя capability по соглашению `porting-NNN-<модуль>`
  (следующий номер после `porting-069-core-encoding`).

### Modified Capabilities

Нет — существующие требования не меняются: `fileOpen`/`fileClose`/
`fileExists`/`FILE_NAME_MAX` сохраняют сигнатуры (потребители `Config.kt`,
`Dir.kt`, `city/Message.kt` не правятся — только KDoc-ссылки), C-исходники не
правятся (кроме файла-маркера).

## Impact

- **Переписываемый файл**: `src/main/kotlin/com/bsl90/exp/julius/core/FileObj.kt`
  — полный порт пары `file.c` (86 строк) + `file.h` (80 строк); имя файла
  сохраняется (исключение именования `file.c` → `FileObj`).
- **Дополняемый файл**: `src/main/kotlin/com/bsl90/exp/julius/platform/FileManager.kt`
  — 3 новые функции-заглушки (`platformFileManagerOpenFile`,
  `platformFileManagerCloseFile`, `platformFileManagerRemoveFile`);
  существующие 5 констант и 3 функции не меняются.
- **Дополняемые файлы (KDoc)**: `core/Config.kt` (3 места) и `core/Dir.kt`
  (1 место) — ссылки на «заглушки `fileOpen`/`fileClose` до переноса
  `core/file.c`» становятся неактуальными.
- **Новый маркер**: `original/src/core/file.done` (пустой) — единственная
  допустимая правка в `original/`.
- **Задача**: `.agents/tasks/core_file.md` →
  `.agents/tasks/core_file_done.md`.
- **Kotlin-потребители** (справочно, не меняются): `core/Config.kt`
  (`fileOpen`/`fileClose` в `configLoad`/`configSave`), `core/Dir.kt`
  (`fileOpen`/`fileClose` в `getCaseCorrectedFile`, `FILE_NAME_MAX`),
  `city/Message.kt` (`fileExists`/`FILE_NAME_MAX` в `hasVideo`) — тот же
  пакет, сигнатуры сохранены.
- **C-потребители** (справочно, 18 файлов: `graphics/screenshot.c`,
  `graphics/video.c`, `platform/julius.c`, `platform/sound_device.c`,
  `platform/file_manager.c`, `core/config.c`, `core/io.c`, `core/dir.c`,
  `core/hotkey_config.c`, `core/smacker.c`, `core/image.c`, `core/lang.c`,
  `window/file_dialog.c`, `window/cck_selection.c`, `editor/editor.c`,
  `city/message.c`, `game/file.c`, `game/file_io.c`) — не портируются в этом
  change.
- **Зависимости**: `core/Dir.kt` (`dirGetFile` — перенесён, porting-063);
  `platform/FileManager.kt` (`platformFileManagerCompareFilename` — заглушка,
  есть; `platformFileManagerOpenFile`/`CloseFile`/`RemoveFile` — заглушки,
  добавляются в этом change; реальная реализация — `platform/file_manager.c`,
  не перенесён); `core/string.h` — неиспользуемый include `file.c` (вызовов
  `string_*` нет), зависимости не создаёт.
- **Тесты**: не пишутся; вердикт — `mvn compile`.