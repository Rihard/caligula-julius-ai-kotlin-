# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция. `encoding_korean.c` — 2464 строки
(> 500), поэтому конвертация дробится на таски по сущностям (правило задачи 3
из `.agents/tasks/core_encoding_korean.md`): структура → большая таблица →
статическая переменная → компараторы и функции. Категории — по правилу задачи
1 из `.agents/tasks/core_encoding_korean.md`.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/core/encoding_korean.done` —
  если файл существует, прервать работу и сообщить пользователю (модуль уже
  обработан; правило задачи 3 из `.agents/tasks/core_encoding_korean.md`).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/core/EncodingKorean.kt`: отсутствует
  / заглушка (KDoc «ЗАГЛУШКА»/«**заглушка**»/«файл-заглушка») / реализован
  (правила задач 2–3 из `.agents/tasks/core_encoding_korean.md`).
  Верификация: чтение файла выполнено, состояние зафиксировано (ожидаемо:
  файл **отсутствует** — стратегия «полный перенос с нуля», D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): includes `encoding_korean.c:1–8` — `core/encoding.h` →
  `encoding_get_utf8_character_bytes` (`encoding.h:78`, используется в
  `encoding_korean.c:2459`); `core/log.h` → `log_error`
  (`encoding_korean.c:2395`); `core/image.h` → константа
  `IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS` (`image.h:11` = 2350, используется
  в размере таблицы `encoding_korean.c:15` и во всех трёх функциях).
  Поиск по `src/main/kotlin`: `encodingGetUtf8CharacterBytes` есть
  (`core/Encoding.kt:58`, заглушка); `logError` есть (`core/Log.kt:40`);
  `IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS` — **отсутствует** → нужна
  константа-заглушка в `core/Image.kt` (D7).
  Верификация: includes сверены с фактическими вызовами в
  `encoding_korean.c`; поиск по `src/main/kotlin` подтверждает:
  `encodingGetUtf8CharacterBytes` и `logError` найдены,
  `IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS` не найден.
- [x] 2.2 Добавить константу `IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS` в
  `src/main/kotlin/com/bsl90/exp/julius/core/Image.kt` (D7): top-level
  `const val IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS = 2350` (C-имя как есть —
  `#define` → `const val` с C-именем, `type-mapping.md`; стиль C-имён в
  `Image.kt` уже принят для `GROUP_BUILDING_*`); KDoc: **заглушка**, ссылка
  на `core/image.h:11`, что реально делает C (размер корейских шрифтовых
  таблиц — `core/image.c:549`), последствие (значение 2350 точное,
  расхождений нет; пометка нужна, потому что модуль `image` ещё не перенесён).
  Единственный файл таски — `Image.kt`. Верификация: константа добавлена с
  KDoc-пометкой **заглушка**; существующие объявления `Image.kt` не изменены.

## 3. Конвертация

- [x] 3.1 Создать `src/main/kotlin/com/bsl90/exp/julius/core/EncodingKorean.kt`
  — заголовок файла и структура (D1, D3–D4): KDoc файла-заголовка (C-модуль
  `core/encoding_korean.c` + `core/encoding_korean.h`; C-потребители —
  `core/encoding.c`, справочно); структура `data class KoreanEntry(val cp949:
  Int, val utf8: IntArray)` (`encoding_korean.c:10–13`, D3–D4; KDoc класса —
  C-имя структуры, примечание про `IntArray` и `equals` по ссылке).
  Единственный файл таски — `EncodingKorean.kt`. Верификация: файл создан;
  структура на месте с KDoc.
- [x] 3.2 Перенести таблицу `codepage_to_utf8` скриптом (D2): одноразовый
  скрипт (вне репозитория, `/tmp/opencode`) читает `encoding_korean.c:16–
  2365` и генерирует Kotlin-литерал `private val codepageToUtf8:
  Array<KoreanEntry>` (2350 записей `KoreanEntry(0xb0a1, intArrayOf(0xea,
  0xb0, 0x80))`, порядок C-таблицы); вставить в `EncodingKorean.kt` после
  структуры; KDoc — C-имя таблицы, количество записей, что сортировка по
  `cp949` (для `compareCodepage`/bsearch) и по UTF-8 (в `init`) выполняется
  на оригинале/копиях. Проверка: количество записей = 2350; выборочная сверка
  первых/последних/3–5 случайных записей с C-таблицей. Единственный файл
  таски — `EncodingKorean.kt`. Верификация: записей 2350; выборочная сверка
  совпала.
- [x] 3.3 Перенести статическую переменную (`encoding_korean.c:2368`):
  `private var utf8ToCodepage: Array<KoreanEntry>? = null` (D6) — с KDoc
  (C-имя, назначение: обратная таблица, заполняется в `encodingKoreanInit`).
  Единственный файл таски — `EncodingKorean.kt`. Верификация: объявление на
  месте с KDoc.
- [x] 3.4 Перенести компараторы и публичные функции
  (`encoding_korean.c:2370–2464`): `private fun compareUtf8` (посимвольное
  сравнение всех 3 байт UTF-8, без пропуска нулей — D5), `private fun
  compareCodepage` (по `cp949`); `fun encodingKoreanInit()` (копия
  `codepageToUtf8` → `utf8ToCodepage`, сортировка по `compareUtf8`; KDoc —
  расхождение: C-ветка `malloc`-ошибки с `logError` не воспроизводима, D6);
  `fun encodingKoreanToUtf8(input: ByteArray, output: ByteArray, outputLength:
  Int)` (построчный перенос `2406–2430`: ASCII < 0x80, иначе двухбайтовый
  ключ `input[0] << 8 | input[1]`; bsearch по `compareCodepage`; запись 3 байт
  UTF-8 до нуля; `input += 2`); `fun encodingKoreanFromUtf8(input: ByteArray,
  output: ByteArray, outputLength: Int)` (построчный перенос `2432–2464`:
  `null`-проверка `utf8ToCodepage` → пустая строка; bsearch по `compareUtf8`;
  2 байта CP-949 (`cp949 >> 8` и `cp949 & 0xff`), вход сдвигается на 3; `?` +
  `encodingGetUtf8CharacterBytes` при промахе). Единственный файл таски —
  `EncodingKorean.kt`. Верификация: 2 компаратора и 3 публичные функции на
  месте; сигнатуры сверены с `encoding_korean.h:6–10`; KDoc каждой функции на
  русском.

## 4. Финальные проверки и маркер

- [x] 4.1 Проверить компиляцию: `mvn compile` из корня проекта — зелёная
  сборка (правило задачи 6 из `.agents/tasks/core_encoding_korean.md`;
  заодно подтверждает, что `Image.kt` с добавленной константой не сломан).
  Верификация: команда выполнена, BUILD SUCCESS.
- [x] 4.2 Создать пустой маркер `original/src/core/encoding_korean.done`
  (правило задачи 8; единственная правка в `original/`). Верификация:
  `git status original/` показывает единственное новое изменение —
  `encoding_korean.done`, размер 0 байт.
- [x] 4.3 Переименовать `.agents/tasks/core_encoding_korean.md` в
  `.agents/tasks/core_encoding_korean_done.md` (правило задачи 8).
  Верификация: файл `core_encoding_korean_done.md` существует,
  `core_encoding_korean.md` — нет.

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.