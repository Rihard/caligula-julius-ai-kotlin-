# Tasks

Таски выполняются строго последовательно; каждая сразу помечается выполненной
(`- [x]`). Каждая таска затрагивает не более одного файла. Тесты не пишутся —
критерий приёмки: успешная компиляция.

## 1. Предварительные проверки

- [x] 1.1 Проверить маркер: `ls original/src/city/figures.done` — если файл
  существует, прервать работу и сообщить пользователю (модуль уже обработан).
  Верификация: команда выполнена, результат зафиксирован (файла нет —
  продолжаем; есть — стоп).
- [x] 1.2 Определить состояние
  `src/main/kotlin/com/bsl90/exp/julius/city/Figures.kt`: отсутствует /
  заглушка (KDoc «заглушка») / частичный порт / реализован. Верификация:
  поиск по `src/main/kotlin` выполнен, состояние зафиксировано (ожидаемо:
  файл отсутствует → новый файл, D1).

## 2. Зависимости и заглушки

- [x] 2.1 Проверить наличие зависимостей модуля (только чтение, файлы не
  меняются): глобал `cityData` — `city/DataPrivate.kt`; подструктура `figure`
  — `CityDataFigure` со всеми 7 полями (`animals`, `attackingNatives`,
  `enemies`, `imperialSoldiers`, `rioters`, `soldiers`,
  `securityBreachDuration`) — `city/DataPrivate.kt`. Ожидаемо: все
  присутствуют, отсутствующих зависимостей нет — заглушки не пишутся (D4);
  если проверка вскроет пробел — заглушка по правилу stubs-and-markers.md
  (KDoc **заглушка** + C-файл + последствия). Верификация: каждая зависимость
  найдена в своём файле-владельце (имя и строка зафиксированы); поиск
  `cityFigures|city_figures` по `src/main/kotlin` подтверждает отсутствие
  существующих объявлений модуля.

## 3. Конвертация

- [x] 3.1 Создать `src/main/kotlin/com/bsl90/exp/julius/city/Figures.kt`
  по скиллу `convert-c-to-kotlin`: полный перенос `city/figures.c` +
  `city/figures.h` в один файл в C-порядке (D1, D2) — KDoc файла-заголовка;
  16 публичных top-level `fun` в C-порядке `figures.c:5–95` (D2):
  `cityFiguresReset`, `cityFiguresAddAnimal`, `cityFiguresAddAttackingNative`,
  `cityFiguresAddEnemy`, `cityFiguresAddImperialSoldier`,
  `cityFiguresAddRioter`, `cityFiguresAddSoldier`,
  `cityFiguresSetGladiatorRevolt`, `cityFiguresAnimals`,
  `cityFiguresAttackingNatives`, `cityFiguresImperialSoldiers`,
  `cityFiguresEnemies`, `cityFiguresRioters`, `cityFiguresSoldiers`,
  `cityFiguresTotalInvadingEnemies`, `cityFiguresHasSecurityBreach`;
  параметр `isAttacking: Int` — C-`int`, проверка `!= 0` (D3); три
  особенности C-логики переносятся дословно с пометкой в KDoc (D5):
  `reset` уменьшает `securityBreachDuration` на 1 (не обнуляет),
  `setGladiatorRevolt` присваивает `attackingNatives = 10` (не инкремент),
  `addAttackingNative` выставляет `securityBreachDuration = 10` до инкремента;
  `cityFiguresHasSecurityBreach` возвращает 0/1 как C-`int`; KDoc на русском
  у каждой функции (C-имя, `@param`/`@return`, расхождения с C — в KDoc).
  Верификация: файл содержит все 16 публичных функций в C-порядке; структура
  соответствует спеке `porting-039-city-figures`.

## 4. Финальные проверки и маркер

- [x] 4.1 Компиляция: `mvn compile` (или эквивалент). Верификация: сборка без
  ошибок (включая `city/Figures.kt` и `city/DataPrivate.kt`); при ошибках —
  исправить и повторить до зелёной сборки.
- [x] 4.2 Создать пустой маркер `original/src/city/figures.done`.
  Верификация: файл существует, размер 0 байт; оригинальный C-код более нигде
  не изменён (`git status original/`).

## Workflow follow-up

- Заархивировать change после выполнения всех тасок (`openspec archive`).
- Проверить архивный результат.