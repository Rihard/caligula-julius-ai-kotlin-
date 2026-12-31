# porting-054-city-sound Specification

## Purpose

Модуль счётчиков звуковых событий города Julius — хелпер `updateField`
(декремент `int8_t`-счётчика с перезагрузкой при достижении нуля), 9 звуковых
счётчиков через `updateField` (марш врага/лошади/волка, выстрел стрелы,
попадания волка/солдата/топора/дубинки/копья), инверсия флага `hitElephant`
и чередование счётчиков смерти `dieCitizen`/`dieSoldier` — порт модуля
`city/sound.c` (+ `city/sound.h`) на Kotlin.

## Requirements

### Requirement: Файл модуля `city/Sound.kt`

Весь модуль `city/sound.c` + `city/sound.h` SHALL жить в одном Kotlin-файле
`city/Sound.kt` (новый файл): KDoc файла-заголовка → static-хелпер
`updateField` — `private fun` первым (C-порядок `sound.c:5–14`) → 12 публичных
top-level `fun` в C-порядке `sound.c:16–87`. Состояние модуля — только через
`cityData.sound` (`CityDataSound`).

#### Scenario: Состав файла

- **WHEN** прочитан `city/Sound.kt`
- **THEN** файл содержит KDoc файла-заголовка, 1 `private fun`-хелпер
  `updateField` (первым, до публичных функций) и 12 публичных функций в
  C-порядке (`citySoundUpdateMarchEnemy`, `citySoundUpdateMarchHorse`,
  `citySoundUpdateMarchWolf`, `citySoundUpdateShootArrow`,
  `citySoundUpdateHitWolf`, `citySoundUpdateHitSoldier`,
  `citySoundUpdateHitAxe`, `citySoundUpdateHitClub`,
  `citySoundUpdateHitSpear`, `citySoundUpdateHitElephant`,
  `citySoundUpdateDieCitizen`, `citySoundUpdateDieSoldier`); других файлов
  модуля не создаётся; содержимое `.c` и `.h` — в одном файле

#### Scenario: Файл без заглушек

- **WHEN** прочитан `city/Sound.kt` после переноса
- **THEN** ни одна функция модуля не помечена **заглушкой** в KDoc; все 12
  публичных функций и хелпер имеют реальные тела

### Requirement: Хелпер `updateField` — декремент с перезагрузкой

Модуль SHALL определить private-хелпер `updateField(field, maxValue)` (порт
`sound.c:5–14`): декремент счётчика на 1; если результат `<= 0` — перезагрузка
счётчика значением `maxValue` и возврат 1 (счётчик «сработал»); иначе возврат 0.
Хелпер мутирует счётчик по ссылке (в Kotlin — через поле `cityData.sound.*`,
передаваемое хелперу как лямбда-доступ или эквивалент, сохраняющий мутацию
исходного поля).

#### Scenario: Счётчик не достиг нуля

- **WHEN** счётчик равен 5 и вызван `updateField` с `maxValue = 200`
- **THEN** счётчик уменьшен до 4, возвращено 0 (`sound.c:6–13`)

#### Scenario: Счётчик достиг нуля

- **WHEN** счётчик равен 1 и вызван `updateField` с `maxValue = 200`
- **THEN** счётчик перезагружен в 200, возвращено 1 (`sound.c:7–11`)

#### Scenario: Нулевой счётчик

- **WHEN** счётчик равен 0 и вызван `updateField` с `maxValue = 12`
- **THEN** счётчик перезагружен в 12, возвращено 1 (C-quirk: в C `0 − 1 = −1`
  как `int8_t`, `−1 <= 0` — перезагрузка; в Kotlin `Int` без переполнения,
  семантика порога `<= 0` сохранена) (`sound.c:6–11`)

### Requirement: Звуковые счётчики через `updateField`

Модуль SHALL определить 9 публичных функций, каждая — вызов `updateField` по
своему полю `cityData.sound` со своим порогом перезагрузки:
`citySoundUpdateMarchEnemy()` (`marchEnemy`, 200 — порт `:16–19`),
`citySoundUpdateMarchHorse()` (`marchHorse`, 200 — `:21–24`),
`citySoundUpdateMarchWolf()` (`marchWolf`, 12 — `:26–29`),
`citySoundUpdateShootArrow()` (`shootArrow`, 10 — `:31–34`),
`citySoundUpdateHitWolf()` (`hitWolf`, 4 — `:36–39`),
`citySoundUpdateHitSoldier()` (`hitSoldier`, 8 — `:41–44`),
`citySoundUpdateHitAxe()` (`hitAxe`, 8 — `:46–49`),
`citySoundUpdateHitClub()` (`hitClub`, 8 — `:51–54`),
`citySoundUpdateHitSpear()` (`hitSpear`, 8 — `:56–59`).

#### Scenario: Периодичность марша врага

- **WHEN** `marchEnemy = 200` и функция `citySoundUpdateMarchEnemy()` вызвана
  201 раз подряд
- **THEN** возвращено 1 на 201-м вызове (после 200 декрементов счётчик
  достиг 0 и перезагрузился), остальные вызовы вернули 0 (`sound.c:16–19`)

#### Scenario: Порог попадания волка

- **WHEN** `hitWolf = 4` и функция `citySoundUpdateHitWolf()` вызвана 4 раза
  подряд
- **THEN** на 4-м вызове счётчик перезагружен в 4 и возвращено 1; остальные —
  0 (`sound.c:36–39`)

### Requirement: Инверсия флага `hitElephant`

Модуль SHALL определить `citySoundUpdateHitElephant()` (порт `sound.c:61–69`):
если `cityData.sound.hitElephant == 1` — установить 0, иначе — установить 1;
возвратить новое значение (чередование двух звуков удара слона).

#### Scenario: Чередование удара слона

- **WHEN** `hitElephant = 0` и функция вызвана дважды подряд
- **THEN** первый вызов установил 1 и вернул 1; второй установил 0 и вернул 0
  (`sound.c:63–68`)

### Requirement: Чередование счётчиков смерти

Модуль SHALL определить `citySoundUpdateDieCitizen()` (порт `sound.c:71–78`) и
`citySoundUpdateDieSoldier()` (`:80–87`): инкремент счётчика
(`dieCitizen`/`dieSoldier`); если значение `>= 4` — сброс в 0; возврат
итогового значения (чередование 0..3 — два звука смерти жителя/солдата).

#### Scenario: Цикл счётчика смерти жителя

- **WHEN** `dieCitizen = 3` и функция `citySoundUpdateDieCitizen()` вызвана
  дважды подряд
- **THEN** первый вызов: инкремент до 4 → сброс в 0, возвращено 0; второй
  вызов: `dieCitizen = 1`, возвращено 1 (`sound.c:73–77`)

#### Scenario: Цикл счётчика смерти солдата

- **WHEN** `dieSoldier = 0` и функция `citySoundUpdateDieSoldier()` вызвана
  5 раз подряд
- **THEN** возвращена последовательность 1, 2, 3, 0, 1 (сброс на 4-м значении,
  `sound.c:82–86`)

### Requirement: Зависимости модуля

Модуль SHALL опираться на существующие зависимости: `cityData` и подструктура
`cityData.sound` типа `CityDataSound` (`city/DataPrivate.kt:1751,1315` — все
12 полей: `marchEnemy`, `marchHorse`, `marchWolf`, `shootArrow`, `hitSoldier`,
`hitSpear`, `hitClub`, `hitElephant`, `hitAxe`, `hitWolf`, `dieCitizen`,
`dieSoldier`). Новых сущностей зависимостей нет — заглушки не требуются.

#### Scenario: Состав зависимостей

- **WHEN** прочитаны владельцы зависимостей модуля
- **THEN** `cityData` — `city/DataPrivate.kt:1751`; `CityDataSound` —
  `:1315` (все 12 полей); единственный `#include` `sound.c` —
  `city/data_private.h` — соответствует; других внешних обращений у модуля нет

### Requirement: Документация модуля

KDoc SHALL быть на русском у каждого объявления модуля: файла-заголовка
(каким C-модулям соответствует), каждой функции (C-имя, `@return`, пороги
перезагрузки, C-quirk `int8_t`-переполнения в `updateField`, чередование
`hitElephant` и счётчиков смерти).

#### Scenario: KDoc функций

- **WHEN** прочитана любая функция `city/Sound.kt`
- **THEN** первая строка KDoc — суть с C-именем в скобках; у функций с
  результатом — `@return`; расхождения с C (если допущены) записаны

### Requirement: Маркер готовности `.done`

По завершении переноса SHALL быть создан пустой файл
`original/src/city/sound.done` — маркер обработки модуля; единственная
допустимая правка в оригинальных исходниках.

#### Scenario: Маркер создан

- **WHEN** все задачи переноса выполнены и сборка зелёная
- **THEN** `original/src/city/sound.done` существует, размер 0 байт

#### Scenario: Оригинальные исходники не изменены

- **WHEN** выполнен `git status original/`
- **THEN** единственное изменение — новый файл `sound.done`
