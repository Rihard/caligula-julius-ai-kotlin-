# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция. `warning.c` — 88 строк (< 500),
поэтому конвертация — одна таска 3.1 (прецедент — changes 050, 052–056;
правило задачи 3 из `.agents/tasks/city_warning.md` о дроблении не сработало).

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/warning.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан;
  правило задачи 9 из `.agents/tasks/city_warning.md`). Верификация: команда
  выполнена, результат зафиксирован (файла нет — продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Warning.kt`: отсутствует /
  заглушка (KDoc файла-заголовка «заглушка») / частичный порт / реализован.
  Верификация: чтение KDoc файла выполнено, состояние зафиксировано (ожидаемо:
  частичный порт — 45 `const val WARNING_*` + 1 функция-заглушка
  `cityWarningShow`; стратегия «дополнение на месте», D1, правило задачи 3).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): `cityViewOrientation` — `city/View.kt:472` (реальная
  реализация); `timeGetMillis` — `core/Time.kt:26` (заглушка, всегда 0).
  Единственные includes `warning.c` — `warning.h`, `city/view.h`, `core/lang.h`,
  `core/string.h`, `core/time.h`, `game/settings.h` — сверены с фактическими
  зависимостями. Недостающие (ожидаемо 3): `langGetString` (C
  `core/lang.c:168–189`, объявление `core/lang.h:91`), `stringCopy` (C
  `core/string.c:16–29`, объявление `core/string.h:25`), `settingWarnings` (C
  `game/settings.c:312–315`, объявление `game/settings.h:60`) — если поиск по
  `src/main/kotlin` подтвердит отсутствие, заглушки добавляются тасками
  2.2–2.4 (правило задачи 4). Верификация: каждая зависимость найдена в своём
  файле-владельце (имя и строка зафиксированы); поиск по `src/main/kotlin`
  подтверждает список недостающих сущностей.
- [x] 2.2 Добавить заглушку `langGetString` в
  `src/main/kotlin/com/bsl90/exp/julius/core/Lang.kt` (D6; существующее
  содержимое файла не меняется): `langGetString(group: Int, index: Int):
  ByteArray? = null` — KDoc **заглушка** (C-имя `lang_get_string`, C
  `core/lang.c:168–189` — обход `data.text_entries[group].offset` по
  загруженным строкам с locale-фиксом корейского (`group == 28 && index == 46`)
  и пропуском непечатных байтов; последствие: `null` — строки не загружены,
  `cityWarningShow` получает пустой текст); тело — возврат `null`. Стиль KDoc
  — по образцу существующей заглушки `langGetMessage` файла. Верификация:
  функция присутствует с KDoc **заглушка** (C-имя, ссылка на строки C-реализации,
  последствие); файл компилируется (проверка — таска 4.1).
- [x] 2.3 Добавить заглушку `stringCopy` в
  `src/main/kotlin/com/bsl90/exp/julius/core/StringTools.kt` (D6;
  существующее содержимое файла не меняется): `stringCopy(src: ByteArray,
  srcOffset: Int, dst: ByteArray, dstOffset: Int, maxlength: Int)` — KDoc
  **заглушка** (C-имя `string_copy`, C `core/string.c:16–29` — копирование
  байтов до терминатора 0 или `maxlength` байт, терминатор 0 в конец;
  последствие: текст в слот предупреждения не копируется, слот остаётся с
  нулевым (пустым) буфером); тело — no-op. Сигнатура — пары (`ByteArray`,
  `offset`) по конвенции указателей файла. Верификация: функция присутствует
  с KDoc **заглушка**; файл компилируется (проверка — таска 4.1).
- [x] 2.4 Добавить заглушку `settingWarnings` в
  `src/main/kotlin/com/bsl90/exp/julius/game/Settings.kt` (D6; существующее
  содержимое файла не меняется): `settingWarnings(): Int = 0` — KDoc
  **заглушка** (C-имя `setting_warnings`, C `game/settings.c:312–315` — флаг
  `data.warnings`; последствие: 0 — `cityWarningShowCustom` всегда делает
  ранний возврат, предупреждения не показываются); тело — возврат 0. Стиль
  KDoc — по образцу существующей заглушки `settingGodsEnabled` файла.
  Верификация: функция присутствует с KDoc **заглушка**; файл компилируется
  (проверка — таска 4.1).

## 3. Конвертация

- [x] 3.1 Дополнить `src/main/kotlin/com/bsl90/exp/julius/city/Warning.kt` до
  полного порта по скиллу `convert-c-to-kotlin`: полный перенос
  `city/warning.c` + `city/warning.h` в C-порядке (D1, D2) — KDoc
  файла-заголовка (каким C-модулям соответствует, C-потребители); константы
  `MAX_WARNINGS = 5`, `MAX_TEXT = 100`, `TIMEOUT_MS = 15000` (`warning.c:9–11`);
  53 `const val WARNING_*` в порядке `warning.h:7–59` (существующие 45
  сохранены с KDoc, добавлены 8: `WARNING_ORIENTATION = 1`,
  `WARNING_NOT_AVAILABLE = 13`, `WARNING_NOT_AVAILABLE_YET = 14`,
  `WARNING_LEGION_MORALE_TOO_LOW = 51`, `WARNING_EDITOR_NEED_MAP_EDGE = 58`,
  `WARNING_EDITOR_NEED_OPEN_WATER = 59`, `WARNING_EDITOR_CANNOT_PLACE = 60`,
  `WARNING_EDITOR_NO_EARTHQUAKE_SCHEDULED = 61`; в KDoc — что enum
  разреженный, 53 значения, D3); `data class Warning` (`inUse`, `time`,
  `text: ByteArray(MAX_TEXT)` — C-`struct warning`, `warning.c:13–17`, D4);
  `private object WarningData` с массивом из 5 слотов (C-`static`,
  `warning.c:19`, D4); `private fun newWarning(): Warning?` (`warning.c:21–29`
  — первый свободный слот или `null`); 6 публичных top-level `fun` в порядке
  `warning.c:31–88`: `cityWarningShow(type: Int)` (`:31–40` — ветка
  `WARNING_ORIENTATION` → `langGetString(17, cityViewOrientation())`, иначе
  `langGetString(19, type - 2)`, затем `cityWarningShowCustom`; заглушка
  заменяется реализацией); `cityWarningShowCustom(text: ByteArray?)`
  (`:42–54` — ранний возврат при `settingWarnings() == 0`, `newWarning()` или
  возврат, `inUse = 1`, `time = timeGetMillis()`, `stringCopy` в буфер
  `MAX_TEXT`); `cityHasWarnings(): Int` (`:56–64`); `cityWarningGet(id: Int):
  ByteArray?` (`:66–72` — текст занятого слота или `null`, D5);
  `cityWarningClearAll()` (`:74–79`); `cityWarningClearOutdated()` (`:81–88`
  — сброс при `timeGetMillis() - time > TIMEOUT_MS`; в KDoc — последствие
  заглушки времени); KDoc на русском у каждой функции (C-имя,
  `@param`/`@return`, ссылка на строки `warning.c`). Верификация: файл
  содержит все константы, тип, состояние и 7 функций в C-порядке; ни одной
  пометки **заглушка** в KDoc функций модуля; структура соответствует спеке
  `porting-058-city-warning`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `city/Warning.kt`, `core/Lang.kt`,
  `core/StringTools.kt`, `game/Settings.kt` и ~30 вызовов `cityWarningShow`
  в `building/*` без правок); при ошибках — исправить и повторить до зелёной
  сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/warning.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.