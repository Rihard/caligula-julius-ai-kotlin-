# porting-058-city-warning Specification

## Purpose

Модуль предупреждений города Julius — пул из 5 слотов предупреждений, показ
текста по типу (`warning_type`, 53 значения) или произвольного текста,
проверка наличия, чтение текста по индексу слота и очистка (все / устаревшие
по таймауту 15 с) — перенос `city/warning.c` (+ `city/warning.h`) в
`city/Warning.kt` (дополнение частичного порта) и 3 заглушки зависимостей в
файлах-владельцах.

## Requirements

### Requirement: Файл модуля `city/Warning.kt` — полный порт

Весь модуль `city/warning.c` + `city/warning.h` SHALL жить в одном
Kotlin-файле `city/Warning.kt`: KDoc файла-заголовка → константы модуля →
53 `const val WARNING_*` в C-порядке → `data class Warning` → `private
object WarningData` → `private fun newWarning` → 6 публичных top-level `fun`
в C-порядке `warning.c:21–88`. Существующие 45 констант и сигнатура
`cityWarningShow(type: Int)` SHALL быть сохранены; заглушка `cityWarningShow`
SHALL быть заменена реальной реализацией.

#### Scenario: Состав файла

- **WHEN** прочитан `city/Warning.kt` после переноса
- **THEN** файл содержит KDoc файла-заголовка (каким C-модулям соответствует,
  C-потребители), константы `MAX_WARNINGS`/`MAX_TEXT`/`TIMEOUT_MS`, 53
  `const val WARNING_*`, `data class Warning`, `private object WarningData` и
  7 функций в C-порядке (`newWarning` (private), `cityWarningShow`,
  `cityWarningShowCustom`, `cityHasWarnings`, `cityWarningGet`,
  `cityWarningClearAll`, `cityWarningClearOutdated`); других файлов модуля не
  создаётся

#### Scenario: Файл без заглушек

- **WHEN** прочитан `city/Warning.kt` после переноса
- **THEN** ни одна функция модуля не помечена **заглушкой** в KDoc; все 7
  функций имеют реальные тела (заглушки зависимостей живут в файлах-владельцах,
  не в этом файле)

#### Scenario: Совместимость с потребителями

- **WHEN** выполнен `mvn compile` без правок файлов `building/*`
- **THEN** ~30 вызовов `cityWarningShow(WARNING_*)` в 6 файлах пакета
  `building` компилируются без изменений (сигнатура `cityWarningShow(type:
  Int)` и все используемые константы сохранены)

### Requirement: Типы предупреждений и константы модуля

`warning.h:6–60` (enum `warning_type`, 53 значения с пропусками: 1–4, 11,
13–23, 25–47, 49–52, 55, 56, 58–65) SHALL быть перенесён как 53 top-level
`const val WARNING_*` с C-значениями (разреженный enum — правило
`type-mapping.md`: `const val`, общее количество зафиксировано в KDoc).
Константы `warning.c:9–11` SHALL быть перенесены как `const val MAX_WARNINGS
= 5`, `const val MAX_TEXT = 100`, `const val TIMEOUT_MS = 15000`.

#### Scenario: Полнота значений enum

- **WHEN** прочитаны константы `WARNING_*` в `city/Warning.kt`
- **THEN** присутствуют все 53 значения `warning.h` в C-порядке, включая
  добавленные 8: `WARNING_ORIENTATION = 1`, `WARNING_NOT_AVAILABLE = 13`,
  `WARNING_NOT_AVAILABLE_YET = 14`, `WARNING_LEGION_MORALE_TOO_LOW = 51`,
  `WARNING_EDITOR_NEED_MAP_EDGE = 58`, `WARNING_EDITOR_NEED_OPEN_WATER = 59`,
  `WARNING_EDITOR_CANNOT_PLACE = 60`,
  `WARNING_EDITOR_NO_EARTHQUAKE_SCHEDULED = 61`; KDoc файла фиксирует, что
  C-enum разреженный и содержит 53 значения

#### Scenario: Константы модуля

- **WHEN** прочитаны константы `city/Warning.kt`
- **THEN** `MAX_WARNINGS == 5`, `MAX_TEXT == 100`, `TIMEOUT_MS == 15000`
  (`warning.c:9–11`)

### Requirement: Структура предупреждения и состояние модуля

C-`struct warning` (`warning.c:13–17`) SHALL быть перенесён как `data class
Warning` с полями `inUse` (`Int`, 0), `time` (`Int`, 0) и `text`
(`ByteArray` длиной `MAX_TEXT`, нулевой — C-статическая память нулевая).
C-`static struct warning warnings[MAX_WARNINGS]` (`warning.c:19`) SHALL быть
перенесён как `private object WarningData` с массивом из 5 слотов.

#### Scenario: Состояние в нетронутом виде

- **WHEN** прочитан `WarningData` до вызовов модуля
- **THEN** все 5 слотов: `inUse == 0`, `time == 0`, `text` — `ByteArray(100)`
  из нулей (`warning.c:13–19`)

### Requirement: Поиск свободного слота `newWarning`

Модуль SHALL определить `private fun newWarning(): Warning?` (порт
`warning.c:21–29`): первый слот с `inUse == 0` в порядке индексов 0–4; если
свободных нет — `null` (C-возврат 0).

#### Scenario: Первый свободный слот

- **WHEN** слоты 0 и 1 заняты (`inUse == 1`), слот 2 свободен и вызвана
  `newWarning()`
- **THEN** возвращён слот 2 (`warning.c:23–28`)

#### Scenario: Все слоты заняты

- **WHEN** все 5 слотов заняты и вызвана `newWarning()`
- **THEN** возвращено `null` (`warning.c:29`)

### Requirement: Показ предупреждений `cityWarningShow` и `cityWarningShowCustom`

Модуль SHALL определить 2 функции показа: `cityWarningShow(type: Int)` (порт
`warning.c:31–40`) — выбор текста через `langGetString` (ветка
`WARNING_ORIENTATION` или `type - 2`) и вызов `cityWarningShowCustom(text)`;
`cityWarningShowCustom(text: ByteArray?)` (порт `:42–54`) — ранний возврат
при `settingWarnings() == 0`, поиск слота через `newWarning()`, иначе пометка
слота и копирование текста через `stringCopy`.

#### Scenario: Показ по типу

- **WHEN** `settingWarnings() == 1`, есть свободный слот и вызван
  `cityWarningShow(WARNING_CLEAR_LAND_NEEDED)` (значение 2)
- **THEN** текст получен из `langGetString(19, 0)` (`type - 2`), слот
  помечен `inUse = 1`, `time = timeGetMillis()`, текст скопирован
  (`warning.c:31–54`)

#### Scenario: Показ ориентации

- **WHEN** вызван `cityWarningShow(WARNING_ORIENTATION)` (значение 1)
- **THEN** текст получен из `langGetString(17, cityViewOrientation())` —
  отдельная ветка, иначе `type - 2` дал бы -1 (`warning.c:34–35`)

#### Scenario: Предупреждения выключены настройкой

- **WHEN** `settingWarnings() == 0` и вызван `cityWarningShowCustom(text)`
- **THEN** немедленный возврат, ни один слот не помечен (`warning.c:44–46`)

#### Scenario: Пул переполнен

- **WHEN** все 5 слотов заняты, `settingWarnings() == 1` и вызван
  `cityWarningShowCustom(text)`
- **THEN** `newWarning()` вернул `null` — немедленный возврат, текст
  потеряно (`warning.c:47–50`)

### Requirement: Запрос предупреждений `cityHasWarnings` и `cityWarningGet`

Модуль SHALL определить 2 функции запроса: `cityHasWarnings(): Int` (порт
`warning.c:56–64`) — 1 при первом занятом слоте, иначе 0; `cityWarningGet(id:
Int): ByteArray?` (порт `:66–72`) — буфер текста занятого слота `id`, иначе
`null` (C-возврат 0).

#### Scenario: Наличие предупреждений

- **WHEN** слот 2 занят и вызвана `cityHasWarnings()`
- **THEN** возвращено 1; при всех свободных слотах — 0 (`warning.c:56–64`)

#### Scenario: Чтение текста слота

- **WHEN** слот 1 занят с текстом и вызван `cityWarningGet(1)`
- **THEN** возвращён буфер `text` слота 1; для свободного слота — `null`
  (`warning.c:66–72`)

### Requirement: Очистка предупреждений `cityWarningClearAll` и `cityWarningClearOutdated`

Модуль SHALL определить 2 функции очистки: `cityWarningClearAll()` (порт
`warning.c:74–79`) — `inUse = 0` у всех 5 слотов; `cityWarningClearOutdated()`
(порт `:81–88`) — `inUse = 0` у занятого слота, если
`timeGetMillis() - time > TIMEOUT_MS`.

#### Scenario: Очистка всех

- **WHEN** слоты 0 и 3 заняты и вызван `cityWarningClearAll()`
- **THEN** `inUse == 0` у всех 5 слотов (`warning.c:74–79`)

#### Scenario: Очистка устаревших

- **WHEN** слот 0 занят с `time = t0`, где `timeGetMillis() - t0 > 15000`, а
  слот 1 занят свежим и вызван `cityWarningClearOutdated()`
- **THEN** слот 0 сброшен (`inUse = 0`), слот 1 остался (`warning.c:81–88`)

#### Scenario: Заглушка времени — устаревание не срабатывает

- **WHEN** `timeGetMillis()` всегда возвращает 0 (заглушка `core/Time.kt:26`)
  и вызван `cityWarningClearOutdated()`
- **THEN** `0 - 0 > 15000` ложно для любого слота — ни один не сброшен
  (последствие заглушки зафиксировано в KDoc)

### Requirement: Зависимости модуля

Модуль SHALL опираться только на существующие зависимости:
`cityViewOrientation` (реализация), `timeGetMillis` (заглушка) и 3 функции,
добавляемые заглушками в этом change (полный список с владельцами — в
сценарии).

#### Scenario: Состав зависимостей

- **WHEN** прочитаны владельцы зависимостей модуля
- **THEN** каждая зависимость найдена в своём файле-владельце:
  `cityViewOrientation` — `city/View.kt:472` (реальная реализация);
  `timeGetMillis` — `core/Time.kt:26` (заглушка, всегда 0); единственные
  отсутствующие сущности — `langGetString` (C `core/lang.c:168`),
  `stringCopy` (C `core/string.c:16`), `settingWarnings` (C
  `game/settings.c:312`) — требуют заглушек; единственные includes `warning.c`
  — `warning.h`, `city/view.h`, `core/lang.h`, `core/string.h`, `core/time.h`,
  `game/settings.h` — сверены с фактическими зависимостями

### Requirement: Заглушки зависимостей в файлах-владельцах

SHALL быть добавлены 3 функции-заглушки с KDoc **заглушка** (правило задачи
4; существующее содержимое файлов-владельцев не меняется): `langGetString` в
`core/Lang.kt` (C `core/lang.c:168–189`), `stringCopy` в
`core/StringTools.kt` (C `core/string.c:16–29`), `settingWarnings` в
`game/Settings.kt` (C `game/settings.c:312–315`).

#### Scenario: Заглушка langGetString

- **WHEN** прочитан `core/Lang.kt`
- **THEN** `langGetString(group: Int, index: Int): ByteArray?` присутствует с
  KDoc **заглушка** (C-имя `lang_get_string`, ссылка на `core/lang.c:168–189`
  — обход `text_entries[group]` с locale-фиксом корейского и пропуском
  непечатных; последствие: `null` — строки не загружены, текст предупреждения
  пуст); возвращает `null`

#### Scenario: Заглушка stringCopy

- **WHEN** прочитан `core/StringTools.kt`
- **THEN** `stringCopy` присутствует с KDoc **заглушка** (C-имя
  `string_copy`, ссылка на `core/string.c:16–29` — копирование с ограничением
  `maxlength` и терминатором 0; последствие: текст в слот не копируется, слот
  остаётся с нулевым (пустым) буфером); тело — no-op

#### Scenario: Заглушка settingWarnings

- **WHEN** прочитан `game/Settings.kt`
- **THEN** `settingWarnings(): Int` присутствует с KDoc **заглушка** (C-имя
  `setting_warnings`, ссылка на `game/settings.c:312–315` — флаг
  `data.warnings`; последствие: 0 — `cityWarningShowCustom` всегда делает
  ранний возврат, предупреждения не показываются); возвращает 0

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления: файла-заголовка (каким
C-модулям соответствует, C-потребители), каждой функции (C-имя,
`@param`/`@return`, ссылка на строки `warning.c`), каждой константы
WARNING_* (C-имя и значение из `warning.h`), каждой заглушки (C-имя,
C-реализация, последствие).

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Warning.kt` или 3 новые заглушки
  файлов-владельцев
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  параметрами/результатом — `@param`/`@return`; у заглушек — слово
  **заглушка** и последствие

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/warning.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/warning.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное новое изменение — файл `warning.done`
