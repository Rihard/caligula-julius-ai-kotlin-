# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `city/sound.c` (+ `city/sound.h`) — счётчики звуковых событий
города: 87 строк C-кода + 28 строк заголовка. Модуль определяет 1 static-хелпер
`update_field` (декремент `int8_t`-счётчика с перезагрузкой при достижении 0 —
порт счётчика звукового канала) и 12 публичных функций: 9 функций через
`update_field` (марш врага/лошади/волка, выстрел стрелы, попадания волка/солдата/
топора/дубинки/копья — с порогами перезагрузки 200/200/12/10/4/8/8/8/8),
`hit_elephant` (инверсия флага 0↔1) и `die_citizen`/`die_soldier` (инкремент с
сбросом на 4 при достижении 4 — чередование двух звуков смерти). Всё состояние
модуля — подструктура `city_data.sound` (`CityDataSound`, change 034: 12 полей
`int8_t`, портирована целиком).

Kotlin-файл `city/Sound.kt` **отсутствует** — файл создаётся с нуля полным
переносом (правило задачи 1 из `.agents/tasks/city_sound.md`). Маркера
`original/src/city/sound.done` нет. Kotlin-потребителей функций модуля пока нет
(в C вызываются из `figure/sound.c` и других непортированных файлов — имена
функций сохраняются, правок не потребуют).

Из зависимостей модуля во Kotlin не хватает **ничего**: единственный include
`city/data_private.h` → `cityData`/`CityDataSound` (`city/DataPrivate.kt:1751,1315`)
— все 12 полей (`marchEnemy`, `marchHorse`, `marchWolf`, `shootArrow`,
`hitSoldier`, `hitSpear`, `hitClub`, `hitElephant`, `hitAxe`, `hitWolf`,
`dieCitizen`, `dieSoldier`) существуют. Заглушки зависимостей не нужны
(правило задачи 4 не сработало).

## What Changes

- `src/main/kotlin/com/bsl90/exp/julius/city/Sound.kt` — **новый файл**
  (полный перенос) `city/sound.c` + `city/sound.h` по скиллу
  `convert-c-to-kotlin`:
  - KDoc файла-заголовка (каким C-модулям соответствует);
  - static-хелпер `update_field` (`sound.c:5–14`) → `private fun` на своём
    месте в C-порядке (первым): декремент счётчика, при `<= 0` — перезагрузка
    значением `maxValue` и возврат 1, иначе 0;
  - 12 публичных top-level `fun` в C-порядке `sound.c:16–87`
    (`citySoundUpdateMarchEnemy`, `citySoundUpdateMarchHorse`,
    `citySoundUpdateMarchWolf`, `citySoundUpdateShootArrow`,
    `citySoundUpdateHitWolf`, `citySoundUpdateHitSoldier`,
    `citySoundUpdateHitAxe`, `citySoundUpdateHitClub`,
    `citySoundUpdateHitSpear`, `citySoundUpdateHitElephant`,
    `citySoundUpdateDieCitizen`, `citySoundUpdateDieSoldier`);
  - C-логика переносится дословно с пометками в KDoc: C-quirk `int8_t`-переполнения
    в `update_field` (счётчик уходит в отрицательную зону до срабатывания
    `<= 0` — в Kotlin `Int` без переполнения, семантика порога сохраняется);
    инверсия `hitElephant` (0↔1); чередование `dieCitizen`/`dieSoldier` (0..3);
  - KDoc на русском у каждой функции и переменной (C-имя, `@return`, пороги
    перезагрузки).
- Маркер `original/src/city/sound.done` — пустой файл-маркер обработки
  (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `porting-054-city-sound`: модуль счётчиков звуковых событий города —
  хелпер `updateField` (декремент с перезагрузкой), 9 звуковых счётчиков через
  `updateField` (марш врага/лошади/волка, выстрел стрелы, попадания волка/
  солдата/топора/дубинки/копья), инверсия флага `hitElephant` и чередование
  счётчиков смерти `dieCitizen`/`dieSoldier`.

### Modified Capabilities

Нет — единственная зависимость модуля уже существует и не меняется:
`cityData`/`CityDataSound` (`city/DataPrivate.kt:1751,1315` — все 12 полей
модуля). Недостающих сущностей нет — заглушки зависимостей не требуются.

## Impact

- **Новый код:** `city/Sound.kt` (1 `private fun`-хелпер + 12 публичных
  top-level `fun`; файл новый, ~120 строк с KDoc).
- **Заглушки/константы зависимостей:** не требуются — `CityDataSound`
  портирован целиком (change 034).
- **Kotlin-потребители:** отсутствуют (в Kotlin функций модуля пока никто не
  вызывает) — правок не требуют.
- **Оригинальные исходники:** только маркер `original/src/city/sound.done`.
- **C-потребители (не портированы):** `figure/sound.c` (`city_sound_update_die_soldier`,
  `city_sound_update_die_citizen`, `city_sound_update_hit_soldier` ×3,
  `city_sound_update_hit_spear` и другие) и, вероятно, другие непортированные
  файлы (`figuretype/*`, `window/*`) — имена функций сохраняются, правок не
  требуют.