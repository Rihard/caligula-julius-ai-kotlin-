# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция. `encoding_japanese.c` — 7496 строк
(> 500), поэтому конвертация дробится на таски по сущностям (правило задачи 3
из `.agents/tasks/core_encoding_japanese.md`): константы и структуры → большая
таблица → таблицы image-id и статические переменные → компараторы и функции.
Категории — по правилу задачи 1 из `.agents/tasks/core_encoding_japanese.md`.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/core/encoding_japanese.done` —
  если файл существует, прервать работу и сообщить пользователю (модуль уже
  обработан; правило задачи 3 из `.agents/tasks/core_encoding_japanese.md`).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/core/EncodingJapanese.kt`: отсутствует
  / заглушка (KDoc «ЗАГЛУШКА»/«**заглушка**»/«файл-заглушка») / реализован
  (правила задач 2–3 из `.agents/tasks/core_encoding_japanese.md`).
  Верификация: чтение файла выполнено, состояние зафиксировано (ожидаемо:
  файл **отсутствует** — стратегия «полный перенос с нуля», D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): includes `encoding_japanese.c:1–8` — `core/encoding.h` →
  `encoding_get_utf8_character_bytes` (`encoding.h:78`, используется в
  `encoding_japanese.c:7443`); `core/log.h` → `log_error`
  (`encoding_japanese.c:7371`); `core/image.h` — unused include (D8).
  Поиск по `src/main/kotlin`: `logError` есть (`core/Log.kt:40`);
  `encodingGetUtf8CharacterBytes` — **отсутствует** → нужна заглушка (D7).
  Верификация: includes сверены с фактическими вызовами в
  `encoding_japanese.c`; поиск по `src/main/kotlin` подтверждает: `logError`
  найден, `encodingGetUtf8CharacterBytes` не найден.
- [x] 2.2 Добавить заглушку `encodingGetUtf8CharacterBytes` в
  `src/main/kotlin/com/bsl90/exp/julius/core/Encoding.kt` (D7): top-level
  `fun encodingGetUtf8CharacterBytes(input: Int): Int` (сигнатура по
  `encoding.h:78`); тело — возвращает 1 (значение C в нетронутом состоянии для
  ASCII; последствие — неизвестный многобайтовый символ сдвинет вход на 1 байт
  вместо 2–4); KDoc: **заглушка**, ссылка на `core/encoding.c:1022–1036`, что
  реально делает C (по старшим битам байта: 1/2/3/4 байта, иначе 1),
  последствия для `encodingJapaneseFromUtf8`. Существующая `encodingToUtf8` не
  трогается. Единственный файл таски — `Encoding.kt`. Верификация: функция
  добавлена с KDoc-пометкой **заглушка**; `encodingToUtf8` без изменений.

## 3. Конвертация

- [x] 3.1 Создать `src/main/kotlin/com/bsl90/exp/julius/core/EncodingJapanese.kt`
  — заголовок файла и константы (D1, D4): KDoc файла-заголовка (C-модуль
  `core/encoding_japanese.c` + `core/encoding_japanese.h`; C-потребители —
  `core/encoding.c`, `graphics/font.c`, справочно; `core/image.h` — unused
  include, не переносится, D8); top-level `const val HALF_WIDTH_START = 0`,
  `NUM_HALF_WIDTH = 63`, `FULL_WIDTH_START = NUM_HALF_WIDTH`
  (`encoding_japanese.c:10–12`); структуры `data class JapaneseEntry(val
  cp932: Int, val utf8: IntArray)` и `data class JapaneseImageEntry(val cp932:
  Int, val imageId: Int)` (`encoding_japanese.c:14–22`, D3–D4; KDoc класса —
  C-имя структуры, примечание про `IntArray` и `equals` по ссылке). Единственный
  файл таски — `EncodingJapanese.kt`. Верификация: файл создан; 3 константы и
  2 структуры на месте с KDoc.
- [x] 3.2 Перенести таблицу `codepage_to_utf8` скриптом (D2): одноразовый
  скрипт (вне репозитория, `/tmp/opencode`) читает `encoding_japanese.c:25–
  7277` и генерирует Kotlin-литерал `private val codepageToUtf8:
  Array<JapaneseEntry>` (7253 записи `JapaneseEntry(0x8140, intArrayOf(0xe3,
  0x80, 0x80))`, порядок C-таблицы); вставить в `EncodingJapanese.kt` после
  структур; KDoc — C-имя таблицы, количество записей, что сортировка по `cp932`
  (для `compareCodepage`/bsearch) и по UTF-8 (в `init`) выполняется на
  копиях/оригинале. Проверка: количество записей = 7253; выборочная сверка
  первых/последних/3–5 случайных записей с C-таблицей. Единственный файл
  таски — `EncodingJapanese.kt`. Верификация: записей 7253; выборочная сверка
  совпала.
- [x] 3.3 Перенести таблицы image-id и статические переменные
  (`encoding_japanese.c:7280–7344`): `private var utf8ToCodepage:
  Array<JapaneseEntry>? = null` (D6); `private val numEntries = 7253` (C
  `num_entries` — `sizeof`-выражение); `private val imageIdBlockIndexes:
  IntArray` (128 элементов, `7284–7289`); `private val imageIdPunctuation81:
  IntArray` (96 элементов, `7291–7299`); `private val imageEntries:
  Array<JapaneseImageEntry>` (43 записи, `7301–7344`) — с KDoc (C-имя,
  назначение). Единственный файл таски — `EncodingJapanese.kt`. Верификация:
  все 5 объявлений на месте; размеры 128/96/43 сверены с C.
- [x] 3.4 Перенести компараторы и публичные функции
  (`encoding_japanese.c:7346–7496`): `private fun compareUtf8` (нулевые байты
  пропускаются, D5), `private fun compareCodepage`, `private fun
  compareImage`; `fun encodingJapaneseInit()` (копия `codepageToUtf8` →
  `utf8ToCodepage`, сортировка по `compareUtf8`; KDoc — расхождение: C-ветка
  `malloc`-ошибки с `logError` не воспроизводима, D6); `fun
  encodingJapaneseToUtf8(input: ByteArray, output: ByteArray, outputLength:
  Int)` (построчный перенос `7381–7406`: ASCII < 0x80, катаканы 0xa0–0xdf —
  однобайтовый ключ, иначе двухбайтовый; bsearch по `compareCodepage`; запись
  до 3 байт до нуля; `input += isKata ? 1 : 2`); `fun
  encodingJapaneseFromUtf8(input: ByteArray, output: ByteArray, outputLength:
  Int)` (построчный перенос `7408–7448`: `null`-проверка `utf8ToCodepage` →
  пустая строка; bsearch по `compareUtf8`; 1–2 байта выхода по `cp932 & 0xff`;
  сдвиг входа по `utf8[2]`; `?` + `encodingGetUtf8CharacterBytes` при
  промахе); `fun encodingJapaneseSjisToImageId(first: Int, second: Int): Int`
  (построчный перенос `7470–7496` + KDoc-блок `7457–7469` — описание Shift-JIS
  и маппинга). Единственный файл таски — `EncodingJapanese.kt`. Верификация:
  3 компаратора и 4 публичные функции на месте; сигнатуры сверены с
  `encoding_japanese.h:6–12`; KDoc каждой функции на русском.

## 4. Финальные проверки и маркер

- [x] 4.1 Проверить компиляцию: `mvn compile` из корня проекта — зелёная
  сборка (правило задачи 6 из `.agents/tasks/core_encoding_japanese.md`;
  заодно подтверждает, что `Encoding.kt` с добавленной заглушкой не сломан).
  Верификация: команда выполнена, BUILD SUCCESS.
- [x] 4.2 Создать пустой маркер `original/src/core/encoding_japanese.done`
  (правило задачи 8; единственная правка в `original/`). Верификация:
  `git status original/` показывает единственное новое изменение —
  `encoding_japanese.done`, размер 0 байт.
- [x] 4.3 Переименовать `.agents/tasks/core_encoding_japanese.md` в
  `.agents/tasks/core_encoding_japanese_done.md` (правило задачи 8).
  Верификация: файл `core_encoding_japanese_done.md` существует,
  `core_encoding_japanese.md` — нет.

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.