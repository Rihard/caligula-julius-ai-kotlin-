# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/data.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Data.kt`: отсутствует / заглушка
  (KDoc «заглушка») / частичный порт / реализован. Верификация: файл
  прочитан, стратегия для группы 3 выбрана (ожидаемо: файл отсутствует →
  новый файл, полный перенос, D1).

## 2. Зависимости и заглушки

- [x] 2.1 Создать `city/Gods.kt` — новый файл-заглушка модуля `city/gods.c`
  (+ `city/gods.h`, D5): KDoc файла-заголовка (какому C-модулю соответствует,
  что перенесены только `MAX_GODS` и `cityGodsReset`, нужные `city/data.c`) +
  `const val MAX_GODS = 5` (`city/gods.h:3`) + `fun cityGodsReset()`
  (`city/gods.h:6`) — no-op заглушка (D6): KDoc — слово **заглушка**, C-файл
  `city/gods.c`, что делает C (сбрасывает настроение всех 5 богов в 50,
  флаги `wrathBolts`/`blessingDone`/`smallCurseDone`/`unused1..3` и
  `monthsSinceFestival` в 0, `angryMessageDelay` в 0 — `gods.c:23–38`),
  последствие (до порта модуля `cityDataInit` не выставляет богам настроение
  50). Верификация: файл существует, содержит ровно два объявления
  (`MAX_GODS`, `cityGodsReset`); KDoc содержит «заглушка» и ссылку на C-файл.
- [x] 2.2 Создать `game/Difficulty.kt` — новый файл-заглушка модуля
  `game/difficulty.c` (+ `game/difficulty.h`, D5): KDoc файла-заголовка +
  `fun difficultyAdjustMoney(money: Int): Int` (`game/difficulty.h:8`) —
  заглушка, возвращает `money` как есть (D6): KDoc — слово **заглушка**,
  C-файл `game/difficulty.c`, что делает C (умножает на процент сложности
  300/200/150/100/75 через `calc_adjust_with_percentage` — `difficulty.c:29–32`),
  последствие (до порта модуля казна без поправки на сложность). Верификация:
  файл существует, содержит ровно одно объявление; KDoc содержит «заглушка»
  и ссылку на C-файл.
- [x] 2.3 `scenario/Property.kt`: добавить функцию `scenarioInitialFunds():
  Int` (D5) — заглушка, возвращает 0 (D6): KDoc — слово **заглушка**, C-файл
  `scenario/property.c`, что делает C (возвращает `scenario.initialFunds` —
  `property.c:136–139`), последствие (до порта модуля
  `cityDataInitScenario` кладёт в казну 0); функция ставится после
  существующих функций файла. Верификация: функция объявлена; существующие
  функции файла не изменены.
- [x] 2.4 `core/Buffer.kt`: добавить методы `fun writeRaw(values: IntArray,
  size: Int)` (после `writeI16`) и `fun readRaw(values: IntArray, size: Int):
  Int` (после `readI16`, перед `skip`) (D4) — заглушки (no-op / 0): KDoc —
  слово **заглушка**, C-функции `buffer_write_raw`/`buffer_read_raw`
  (`core/buffer.h:90,141`), что делает C (копирует `size` байт из/в
  `void*`), последствие (no-op до переноса `core/buffer.c`; будущая
  реализация пишет `size` байт — по одному на элемент `IntArray`). Верификация:
  оба метода объявлены; существующие методы файла не изменены.
- [x] 2.5 `city/Emperor.kt`: добавить константы `const val GIFT_MODEST = 0`,
  `const val GIFT_GENEROUS = 1`, `const val GIFT_LAVISH = 2` (D3) — порт
  анонимного enum `city/emperor.h:4–8`; константы ставятся перед типом
  `EmperorGift` (порядок объявлений: константы → типы); KDoc каждой — C-имя,
  строки `emperor.h:4–8`, использование как индекса `cityData.emperor.gifts`
  (`gifts[3]`). Верификация: три константы объявлены; тип `EmperorGift` не
  изменён.

## 3. Конвертация

- [x] 3.1 Создать `src/main/kotlin/com/bsl90/exp/julius/city/Data.kt` по
  скиллу `convert-c-to-kotlin`: полный перенос `city/data.c` + `city/data.h`
  в один файл в C-порядке (D1, D8) — KDoc файла-заголовка; `cityDataInit()`
  (переприсваивание 24 подструктур дефолтными конструкторами — аналог
  memset-0, D2; дефолты полей C, включая `FestivalSize.SMALL.value` — D7;
  `cityGodsReset()` в конце); `cityDataInitScenario()`;
  `cityDataInitCampaignMission()`; `private fun saveMainData(main: Buffer)`
  (построчный перенос `data.c:52–527`); `private fun loadMainData(main:
  Buffer)` (`data.c:529–1004`); `private fun saveEntryExit(...)` /
  `private fun loadEntryExit(...)` (`data.c:1006–1026`); `cityDataSaveState(...)`
  / `cityDataLoadState(...)` (шесть буферов, `data.c:1028–1054`). Методы
  буфера — `writeI8`/`writeI16`/`writeI32`/`writeU8`/`writeRaw` и парные им
  `readI8`/`readI16`/`readI32`/`readU8`/`readRaw`; границы циклов точные
  (`2400`, `100`, `20`, `18`, `RESOURCE_MAX`, `RESOURCE_MAX_FOOD`, `6`,
  `272`, `10`, `1400`, `8`, `4`, `2`, `MAX_GODS`, `3`, `5`, `11`, `232`);
  KDoc на русском у каждой функции (C-имя, `@param`/`@return`, дефект буфера
  — D9). Верификация: файл содержит все 9 функций в C-порядке; структура
  соответствует спеке `porting-035-city-data`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `city/Gods.kt`, `game/Difficulty.kt`, дополнения
  `Property.kt`/`Buffer.kt`/`Emperor.kt` и `city/Data.kt`); при ошибках —
  исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/data.done`. Верификация:
  файл существует, размер 0 байт; оригинальный C-код более нигде не изменён
  (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.