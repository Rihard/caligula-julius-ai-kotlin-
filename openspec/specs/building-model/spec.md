# building-model Specification

## Purpose

Порт модуля `building/model.c` (+ `building/model.h`) на Kotlin: статистическая
модель зданий и домов — две структуры (`model_building`, `model_house`),
загрузка из игрового файла `c3_model.txt` (байтовый парсинг с маркерами
`ALL BUILDINGS`/`ALL HOUSES`, проверкой числа строк и поочерёдным чтением
значений) и реестр доступа к моделям по типу здания и уровню дома.

## Requirements

### Requirement: Модель здания

Модуль SHALL содержать модель здания `ModelBuilding` (порт `model_building`,
`building/model.h:14–21`) с шестью целочисленными полями в C-порядке:
`cost` (стоимость структуры или одного тайла), `desirabilityValue` (начальное
значение желательности), `desirabilityStep` (шаг желательности в тайлах),
`desirabilityStepSize` (размер шага), `desirabilityRange` (максимальный радиус
желательности), `laborers` (число работников). Значения по умолчанию — 0
(C-статик с нулевой инициализацией).

#### Scenario: Полный набор полей

- **WHEN** перечислены поля `ModelBuilding`
- **THEN** присутствуют все шесть полей в порядке `model.h:15–20`, каждое
  по умолчанию 0

### Requirement: Модель дома

Модуль SHALL содержать модель дома `ModelHouse` (порт `model_house`,
`building/model.h:26–45`) с семнадцатью целочисленными полями в C-порядке:
`devolveDesirability`, `evolveDesirability`, `entertainment`, `water`,
`religion`, `education`, `barber`, `bathhouse`, `health`, `foodTypes`,
`pottery`, `oil`, `furniture`, `wine`, `prosperity`, `maxPeople`,
`taxMultiplier`. Значения по умолчанию — 0.

#### Scenario: Полный набор полей

- **WHEN** перечислены поля `ModelHouse`
- **THEN** присутствуют все семнадцать полей в порядке `model.h:27–44`, каждое
  по умолчанию 0 (включая `prosperity` и `taxMultiplier`, отсутствовавшие в
  заглушке)

### Requirement: Загрузка моделей

`modelLoad()` SHALL прочитать файл `c3_model.txt` в буфер размером
`TMP_BUFFER_SIZE` (100000) через `ioReadFileIntoBuffer`, проверить число
строк и поочерёдно заполнить 130 моделей зданий и 20 моделей домов, вернув 1
при успехе и 0 при ошибке.

#### Scenario: Успешная загрузка

- **WHEN** `ioReadFileIntoBuffer` вернул размер файла, а после байтового
  маркера `ALL BUILDINGS` в нём 150 открывающих фигурных скобок (guard 200)
- **THEN** маркер `ALL BUILDINGS` найден заново, поочерёдно прочитаны восемь
  значений для каждого из 130 зданий, затем маркер `ALL HOUSES` и двадцать
  значений для каждого из 20 домов, возвращено 1

#### Scenario: Файл не найден

- **WHEN** `ioReadFileIntoBuffer` вернул 0 (заглушка `core/Io.kt` — всегда 0)
- **THEN** зафиксирована ошибка «No c3_model.txt file» (`logError`),
  возвращено 0, массивы моделей остаются нулевыми

#### Scenario: Неверное число строк

- **WHEN** число открывающих фигурных скобок после маркера `ALL BUILDINGS`
  не равно 150
- **THEN** зафиксирована ошибка «Model has incorrect no of lines», возвращено
  0

#### Scenario: Пропуск значений

- **WHEN** разобрана запись здания или дома
- **THEN** значения читаются в том же порядке, что и в C (`model.c:115–123`,
  `model.c:130–149`), а пропущенные C-переменные `dummy` не записывают ни в
  одно поле модели

### Requirement: Поиск байтового маркера

`indexOfString(haystack, needle, length)` SHALL вернуть позицию первого
вхождения маркера `needle` (длина — `stringLength`) в `haystack`, увеличенную
на 1 (1-based; 0 — не найден). `indexOf(haystack, needle, length)` SHALL
верить то же для одного байта.

#### Scenario: Маркер найден

- **WHEN** в буфере есть последовательность байтов `ALL BUILDINGS`
- **THEN** возвращена позиция её первого байта + 1

#### Scenario: Маркер не найден

- **WHEN** последовательность отсутствует в первых `length` байтах
- **THEN** возвращено 0 (вызывающий код сдвигает указатель на 0 — остаётся на
  месте, C-особенность)

### Requirement: Парсинг числового значения

`getValue(buffer, ptr, endPtr)` SHALL пропустить нецифровые байты
(`skipNonDigits`, safeguard 1000 итераций), прочитать целое (`stringToInt`),
сдвинуть позицию на 1 байт вперёд от найденной запятой (`indexOf` — 1-based;
при отсутствии запятой позиция не сдвигается) и вернуть пару
(значение, новая позиция).

#### Scenario: Значение с запятой

- **WHEN** после числа идёт байт `,`
- **THEN** возвращено число и позиция сразу за запятой

#### Scenario: Значение без запятой

- **WHEN** запятая в хвосте буфера не найдена
- **THEN** `indexOf` вернул 0, позиция не сдвинулась (C-особенность
  `ptr += index_of(...)`)

#### Scenario: Safeguard skipNonDigits

- **WHEN** нецифровых байтов подряд больше 1000
- **THEN** обход прерван по safeguard (без исключения, как в C)

### Requirement: Модель здания по типу

`modelGetBuilding(type)` SHALL вернуть модель здания из статического массива
`buildings[130]` по числовому значению типа (`building_type`), без проверки
границ (C-особенность: выход за границы — неопределённое поведение).

#### Scenario: Чтение модели

- **WHEN** вызвана для типа `type` с значением 0..129
- **THEN** возвращена `buildings[type.value]` — та же ссылка, что и в C
  (`&buildings[type]`), а не копия

### Requirement: Модель дома по уровню

`modelGetHouse(level)` SHALL вернуть модель дома из статического массива
`houses[20]` по уровню (`house_level`, 0..19), без проверки границ.

#### Scenario: Чтение модели

- **WHEN** вызвана для уровня `level` в диапазоне 0..19
- **THEN** возвращена `houses[level]` (аналог C `&houses[level]`)

### Requirement: Зависимости ядра

Модуль SHALL использовать три зависимости ядра: `ioReadFileIntoBuffer`
(`core/io.h:19`) — **заглушка**, возвращающая 0 («файл не найден»);
`logInfo`/`logError` (`core/log.h:15,23`) — **заглушки**, no-op;
`stringLength`/`stringToInt` (`core/string.h:32,46`) — чистые функции без
зависимостей, перенесённые полностью (`core/StringTools.kt`).

#### Scenario: Загрузка до порта core/io.c

- **WHEN** вызвана `modelLoad()` при заглушке `ioReadFileIntoBuffer`
- **THEN** возвращено 0, массивы моделей не изменены (нулевые), вызван
  `logError` (no-op)

#### Scenario: Парсинг после порта core/io.c

- **WHEN** `ioReadFileIntoBuffer` вернёт реальный размер файла
- **THEN** парсинг корректен: `stringLength` считает байты до терминатора 0,
  `stringToInt` разбирает целое со знаком `-` и максимум 8 цифр (иначе 0)