# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция. `sound.c` — 87 строк (< 500), поэтому
конвертация — одна таска 3.1 (прецедент — changes 050, 052, 053; правило
задачи 3 из `.agents/tasks/city_sound.md` о дроблении не сработало).

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/sound.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Sound.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация:
  чтение KDoc файла выполнено, состояние зафиксировано (ожидаемо: файл
  отсутствует — стратегия «создать с нуля», D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): `cityData` — `city/DataPrivate.kt:1751`; подструктура
  `cityData.sound` — тип `CityDataSound` — `:1315` (поля модуля: `marchEnemy`,
  `marchHorse`, `marchWolf`, `shootArrow`, `hitSoldier`, `hitSpear`,
  `hitClub`, `hitElephant`, `hitAxe`, `hitWolf`, `dieCitizen`, `dieSoldier` —
  все 12). Единственный `#include` `sound.c` — `city/data_private.h` — сверен
  с фактическими зависимостями. Недостающие: ожидаемо нет (D4-заглушки не
  требуются); если поиск по `src/main/kotlin` обнаружит обращение к
  отсутствующей сущности — добавить заглушку в файл-владелец с KDoc «заглушка»
  (правило задачи 4). Верификация: каждая зависимость найдена в своём
  файле-владельце (имя и строка зафиксированы); поиск по `src/main/kotlin`
  подтверждает отсутствие дополнительных внешних обращений у `sound.c`.

## 3. Конвертация

- [x] 3.1 Создать `src/main/kotlin/com/bsl90/exp/julius/city/Sound.kt` по
  скиллу `convert-c-to-kotlin`: полный перенос `city/sound.c` +
  `city/sound.h` в один файл в C-порядке (D1, D2) — KDoc файла-заголовка
  (каким C-модулям соответствует); `private fun updateField` первым
  (`sound.c:5–14`) — декремент счётчика, при `<= 0` — перезагрузка `maxValue`
  и возврат 1, иначе 0; мутация поля `cityData.sound.X` через лямбда-пары
  или эквивалент (D4); 12 публичных top-level `fun` в C-порядке
  `sound.c:16–87` (`citySoundUpdateMarchEnemy` — `marchEnemy`, 200;
  `citySoundUpdateMarchHorse` — `marchHorse`, 200; `citySoundUpdateMarchWolf`
  — `marchWolf`, 12; `citySoundUpdateShootArrow` — `shootArrow`, 10;
  `citySoundUpdateHitWolf` — `hitWolf`, 4; `citySoundUpdateHitSoldier` —
  `hitSoldier`, 8; `citySoundUpdateHitAxe` — `hitAxe`, 8;
  `citySoundUpdateHitClub` — `hitClub`, 8; `citySoundUpdateHitSpear` —
  `hitSpear`, 8; `citySoundUpdateHitElephant` — инверсия 0↔1, `:61–69`;
  `citySoundUpdateDieCitizen`/`citySoundUpdateDieSoldier` — инкремент,
  `>= 4` → 0, `:71–87`); состояние — только через `cityData.sound` (D3);
  C-логика переносится дословно с пометками в KDoc (D5, D6): C-quirk
  `int8_t`-переполнения в `updateField` (в Kotlin `Int` без переполнения,
  порог `<= 0` сохранён), дословная инверсия `hitElephant`, дословное
  чередование счётчиков смерти; KDoc на русском у каждой функции (C-имя,
  `@return`, порог перезагрузки со ссылкой на строку `sound.c`).
  Верификация: файл содержит хелпер и все 12 публичных функций в C-порядке;
  ни одной пометки **заглушка** в KDoc; структура соответствует спеке
  `porting-054-city-sound`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка
  без ошибок (включая `city/Sound.kt`); при ошибках — исправить и повторить
  до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/sound.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более
  нигде не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.