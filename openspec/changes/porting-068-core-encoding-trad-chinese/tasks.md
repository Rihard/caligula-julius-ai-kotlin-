# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция. `encoding_trad_chinese.c` — 2344 строки
(> 500), поэтому конвертация дробится на таски по сущностям (правило задачи 3
из `.agents/tasks/core_encoding_trad_chinese.md`): структура → большая
таблица → статическая переменная → структура и таблица image → компараторы →
каждая функция. Категории — по правилу задачи 1 из
`.agents/tasks/core_encoding_trad_chinese.md`.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/core/encoding_trad_chinese.done`
  — если файл существует, прервать работу и сообщить пользователю (модуль уже
  обработан; правило задачи 3 из
  `.agents/tasks/core_encoding_trad_chinese.md`).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/core/EncodingTradChinese.kt`:
  отсутствует / заглушка (KDoc «ЗАГЛУШКА»/«**заглушка**»/«файл-заглушка») /
  реализован (правила задач 2–3 из
  `.agents/tasks/core_encoding_trad_chinese.md`).
  Верификация: чтение файла выполнено, состояние зафиксировано (ожидаемо:
  файл **отсутствует** — стратегия «полный перенос с нуля», D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): includes `encoding_trad_chinese.c:1–8` — `core/encoding.h` →
  `encoding_get_utf8_character_bytes` (используется в
  `encoding_trad_chinese.c:2329`); `core/log.h` → `log_error`
  (`encoding_trad_chinese.c:2264`); `core/image.h` → константа
  `IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS` (`image.h:9` = 2188,
  используется в размере таблицы `encoding_trad_chinese.c:15` и во всех
  четырёх функциях). Поиск по `src/main/kotlin`:
  `encodingGetUtf8CharacterBytes` есть (`core/Encoding.kt:58`, заглушка);
  `logError` есть (`core/Log.kt:40`);
  `IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS` — **отсутствует** → нужна
  константа-заглушка в `core/Image.kt` (D7).
  Верификация: includes сверены с фактическими вызовами в
  `encoding_trad_chinese.c`; поиск по `src/main/kotlin` подтверждает:
  `encodingGetUtf8CharacterBytes` и `logError` найдены,
  `IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS` не найден.
- [x] 2.2 Добавить константу
  `IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS` в
  `src/main/kotlin/com/bsl90/exp/julius/core/Image.kt` (D7): top-level
  `const val IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS = 2188` (C-имя как
  есть — `#define` → `const val` с C-именем, `type-mapping.md`; стиль C-имён в
  `Image.kt` уже принят для `GROUP_BUILDING_*`,
  `IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS` и
  `IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS`); KDoc: **заглушка**, ссылка на
  `core/image.h:9`, что реально делает C (размер традиционно-китайских
  шрифтовых таблиц и таблицы `codepage_to_utf8`), последствие (значение 2188
  точное, расхождений нет; пометка нужна, потому что модуль `image` ещё не
  перенесён). Единственный файл таски — `Image.kt`. Верификация: константа
  добавлена с KDoc-пометкой **заглушка**; существующие объявления `Image.kt`
  не изменены.

## 3. Конвертация

- [x] 3.1 Создать `src/main/kotlin/com/bsl90/exp/julius/core/EncodingTradChinese.kt`
  — заголовок файла и структура (D1, D3–D4): KDoc файла-заголовка (C-модуль
  `core/encoding_trad_chinese.c` + `core/encoding_trad_chinese.h`;
  C-потребители — `core/encoding.c`, `graphics/font.c`, справочно); структура
  `data class ChineseEntry(val internal: Int, val utf8: IntArray)`
  (`encoding_trad_chinese.c:10–13`, D3–D4; KDoc класса — C-имя структуры,
  примечание про `IntArray` и `equals` по ссылке). Единственный файл таски —
  `EncodingTradChinese.kt`. Верификация: файл создан; структура на месте с
  KDoc.
- [x] 3.2 Перенести таблицу `codepage_to_utf8` скриптом (D2): одноразовый
  скрипт (вне репозитория, `/tmp/opencode`) читает
  `encoding_trad_chinese.c:16–2203` и генерирует Kotlin-литерал
  `private val codepageToUtf8: Array<ChineseEntry>` (2188 записей
  `ChineseEntry(0x8080, intArrayOf(0xef, 0xbc, 0x81))`, порядок C-таблицы);
  вставить в `EncodingTradChinese.kt` после структуры; KDoc — C-имя таблицы,
  количество записей, что сортировка по `internal` (для `compareInternal`/
  bsearch) и по UTF-8 (в `init`) выполняется на оригинале/копиях. Проверка:
  количество записей = 2188; выборочная сверка первых/последних/3–5 случайных
  записей с C-таблицей. Единственный файл таски — `EncodingTradChinese.kt`.
  Верификация: записей 2188; выборочная сверка совпала.
- [x] 3.3 Перенести статическую переменную
  (`encoding_trad_chinese.c:2206`): `private var utf8ToCodepage:
  Array<ChineseEntry>? = null` (D6) — с KDoc (C-имя, назначение: обратная
  таблица, заполняется в `encodingTradChineseInit`). Единственный файл таски —
  `EncodingTradChinese.kt`. Верификация: объявление на месте с KDoc.
- [x] 3.4 Перенести структуру `image_entry` и таблицу `image_entries`
  (`encoding_trad_chinese.c:2208–2236`, D8): `data class ImageEntry(val
  imageId: Int, val codepage: Int)` (C-имя структуры в KDoc) и
  `private val imageEntries: Array<ImageEntry>` — 22 записи (21 пара +
  терминатор `{0, 0}`) в порядке C-таблицы, перенос вручную (таблица маленькая,
  скрипт не нужен); KDoc таблицы — C-имя, количество записей, примечание из
  C-комментария (только символы, используемые в языковых файлах), роль
  терминатора. Единственный файл таски — `EncodingTradChinese.kt`.
  Верификация: структура и таблица на месте; записей 22; выборочная сверка
  первых/последних записей с C-таблицей.
- [x] 3.5 Перенести компараторы (`encoding_trad_chinese.c:2238–2256`):
  `private fun compareUtf8` (посимвольное сравнение всех 3 байт UTF-8 **с
  пропуском нулевых байтов** — `va[i] == vb[i] || va[i] == 0 || vb[i] == 0` →
  continue; D5, отличие от `encoding_simp_chinese`) и `private fun
  compareInternal` (по `internal`). Единственный файл таски —
  `EncodingTradChinese.kt`. Верификация: оба компаратора на месте; KDoc
  `compareUtf8` фиксирует пропуск нулей.
- [x] 3.6 Перенести `encoding_trad_chinese_init`
  (`encoding_trad_chinese.c:2258–2273`): `fun encodingTradChineseInit()` —
  guard `if (utf8ToCodepage == null)`, копия `codepageToUtf8` →
  `utf8ToCodepage`, сортировка по `compareUtf8`; KDoc — расхождение: C-ветка
  `malloc`-ошибки с `logError` не воспроизводима (D6). Единственный файл
  таски — `EncodingTradChinese.kt`. Верификация: функция на месте; KDoc на
  русском.
- [x] 3.7 Перенести `encoding_trad_chinese_to_utf8`
  (`encoding_trad_chinese.c:2275–2300`): `fun encodingTradChineseToUtf8(input:
  ByteArray, output: ByteArray, outputLength: Int)` (построчный перенос: ASCII
  < 0x80, иначе двухбайтовый ключ `input[1] << 8 | input[0]` — младший байт
  первым; bsearch по `compareInternal`; длина UTF-8-последовательности
  **переменная** — `entry->utf8[2] ? 3 : 2`, D9; запись до нуля, если влезает;
  `input += 2`). Единственный файл таски — `EncodingTradChinese.kt`.
  Верификация: функция на месте; сигнатура сверена с
  `encoding_trad_chinese.h:8`; KDoc фиксирует переменную длину.
- [x] 3.8 Перенести `encoding_trad_chinese_from_utf8`
  (`encoding_trad_chinese.c:2302–2334`): `fun encodingTradChineseFromUtf8(input:
  ByteArray, output: ByteArray, outputLength: Int)` (построчный перенос:
  `null`-проверка `utf8ToCodepage` → пустая строка; bsearch по `compareUtf8`;
  2 байта внутреннего кода (`internal & 0xff` первым, затем `(internal >> 8) &
  0xff`); вход сдвигается на `entry->utf8[2] ? 3 : 2` — переменная длина, D9;
  `?` + `encodingGetUtf8CharacterBytes` при промахе). Единственный файл таски
  — `EncodingTradChinese.kt`. Верификация: функция на месте; сигнатура сверена
  с `encoding_trad_chinese.h:10`; KDoc фиксирует переменную длину.
- [x] 3.9 Перенести `encoding_trad_chinese_big5_to_image_id`
  (`encoding_trad_chinese.c:2336–2344`): `fun encodingTradChineseBig5ToImageId(big5:
  Int): Int` — линейный поиск по `imageEntries` до терминатора (`imageId ==
  0`); при совпадении `codepage` — `imageId`, иначе `-1` (D8). Единственный
  файл таски — `EncodingTradChinese.kt`. Верификация: функция на месте;
  сигнатура сверена с `encoding_trad_chinese.h:12`; KDoc на русском.

## 4. Финальные проверки и маркер

- [x] 4.1 Проверить компиляцию: `mvn compile` из корня проекта — зелёная
  сборка (правило задачи 6 из
  `.agents/tasks/core_encoding_trad_chinese.md`; заодно подтверждает, что
  `Image.kt` с добавленной константой не сломан).
  Верификация: команда выполнена, BUILD SUCCESS.
- [x] 4.2 Создать пустой маркер `original/src/core/encoding_trad_chinese.done`
  (правило задачи 8; единственная правка в `original/`). Верификация:
  `git status original/` показывает единственное новое изменение —
  `encoding_trad_chinese.done`, размер 0 байт.
- [x] 4.3 Переименовать `.agents/tasks/core_encoding_trad_chinese.md` в
  `.agents/tasks/core_encoding_trad_chinese_done.md` (правило задачи 8).
  Верификация: файл `core_encoding_trad_chinese_done.md` существует,
  `core_encoding_trad_chinese.md` — нет.

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.