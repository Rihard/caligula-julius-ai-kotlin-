# Design

## Context

См. proposal.md — Why. Текущее состояние Kotlin-реализации (проверено по коду):

**Источник — `city/sound.c` (87 строк) + `city/sound.h` (28 строк):**
- `sound.h:4–26` — 12 объявлений публичных функций (порядок заголовка точно
  совпадает с `.c`);
- `sound.c:3` — единственный `#include "city/data_private.h"`;
- `sound.c:5–14` — static-хелпер `update_field(int8_t *field, int max_value)`:
  декремент `*field`; при `<= 0` — `*field = max_value`, возврат 1; иначе 0;
- `sound.c:16–59` — 9 функций-обёрток над `update_field` по полям
  `city_data.sound`: `march_enemy` (200), `march_horse` (200), `march_wolf`
  (12), `shoot_arrow` (10), `hit_wolf` (4), `hit_soldier` (8), `hit_axe` (8),
  `hit_club` (8), `hit_spear` (8);
- `sound.c:61–69` — `hit_elephant`: инверсия флага 0↔1, возврат нового
  значения;
- `sound.c:71–87` — `die_citizen`/`die_soldier`: инкремент, при `>= 4` — сброс
  в 0, возврат значения (чередование 0..3).

**Kotlin-состояние — `city/Sound.kt`:** файл **отсутствует** (проверено:
`ls src/main/kotlin/com/bsl90/exp/julius/city/ | grep -i sound` — пусто).
Kotlin-потребителей `citySoundUpdate*` нет (grep по `src/main/kotlin` —
пусто). Маркер `original/src/city/sound.done` отсутствует.

**Зависимости (проверены по коду):**
- `cityData` — `city/DataPrivate.kt:1751`; подструктура `cityData.sound` —
  тип `CityDataSound` — `:1315` (все 12 полей модуля: `marchEnemy`,
  `marchHorse`, `marchWolf`, `shootArrow`, `hitSoldier`, `hitSpear`,
  `hitClub`, `hitElephant`, `hitAxe`, `hitWolf`, `dieCitizen`, `dieSoldier`;
  C — `int8_t`, Kotlin — `Int`, соглашение проекта);
- других зависимостей нет: единственный include `sound.c` —
  `city/data_private.h`.

## Goals / Non-Goals

**Goals:**
- Полный дословный перенос `city/sound.c` + `city/sound.h` в один новый
  Kotlin-файл `city/Sound.kt`;
- Сохранение C-семантики хелпера `update_field` (порог `<= 0`, перезагрузка,
  возврат 1/0) и всех 12 публичных функций с порогами перезагрузки;
- Маркер `original/src/city/sound.done`.

**Non-Goals:**
- Тесты (критерий приёмки — успешная компиляция);
- Перенос C-потребителей (`figure/sound.c` и другие) — имена функций
  сохраняются;
- Правки `CityDataSound`/`DataPrivate.kt` (подструктура портирована целиком
  в change 034);
- Другие правки оригинальных исходников кроме маркера.

## Decisions

### D1: `Sound.kt` — новый файл, полный перенос

Файл отсутствует → правило задачи 1 из `.agents/tasks/city_sound.md`:
перенести `sound.c` + `sound.h` в `city/Sound.kt` по скиллу
`convert-c-to-kotlin`. Правила 2–3 (перепись заглушки / проверка
реализации) не сработали.

### D2: Порядок объявлений — точный C-порядок `sound.c`

KDoc файла-заголовка → `private fun updateField` первым (`sound.c:5–14`,
C-порядок: static-хелпер объявлен до публичных функций) → 12 публичных
top-level `fun` в порядке `sound.c:16–87` (`citySoundUpdateMarchEnemy`,
`citySoundUpdateMarchHorse`, `citySoundUpdateMarchWolf`,
`citySoundUpdateShootArrow`, `citySoundUpdateHitWolf`,
`citySoundUpdateHitSoldier`, `citySoundUpdateHitAxe`, `citySoundUpdateHitClub`,
`citySoundUpdateHitSpear`, `citySoundUpdateHitElephant`,
`citySoundUpdateDieCitizen`, `citySoundUpdateDieSoldier`). Прецедент —
changes 050–053.

### D3: Состояние модуля — только `cityData.sound`

Всё персистентное состояние — в `cityData.sound` (`CityDataSound`, change
034). Новых private-переменных состояния нет. Поля сериализуются C-парсером
(`city/Data.kt:575–588,1067–1075`) — правок не требуют.

### D4: Хелпер `updateField` — `private fun` с мутацией поля

C-хелпер принимает `int8_t *field` (указатель на поле структуры). В Kotlin
варианты: (а) передать само значение и вернуть пару «новое значение + флаг» —
требовал бы присваивания в каждой из 9 функций; (б) передать мутатор/селектор
поля. Выбран вариант (б) по образцу C: `private fun updateField(field: () ->
Int, setField: (Int) -> Unit, maxValue: Int)` либо эквивалент через
`KMutableProperty`/лямбда-пары — вызовы в публичных функциях дословно
повторяют C-структуру `return update_field(&city_data.sound.X, N)`.
Альтернатива (а) отклонена: нарушила бы единообразие вызовов и дословность
переноса. Точная форма — на усмотрение исполнителя при переносе (главное —
мутация исходного поля `cityData.sound.X` и семантика порога).

### D5: C-quirk `int8_t`-переполнения — `Int` без переполнения

В C поле — `int8_t`: декремент нуля даёт −1 (без переполнения, −1 в диапазоне),
условие `<= 0` срабатывает. В Kotlin поле — `Int` (соглашение проекта,
`CityDataSound`): декремент нуля даёт −1, `<= 0` — та же ветка. Переполнение
`int8_t` (−128 → 127) недостижимо: счётчики декрементируются до `<= 0` и
перезагружаются, отрицательной зоны ниже −1 не достигают. Переносится дословно
(`field - 1`, проверка `<= 0`), пометка в KDoc.

### D6: `hitElephant` и `dieCitizen`/`dieSoldier` — дословно

Инверсия `hitElephant` (`if == 1 → 0 else 1`) и чередование
`dieCitizen`/`dieSoldier` (инкремент, `>= 4` → 0) переносятся дословно без
рефакторинга в тернарные операторы/модуло — C-структура сохраняется, пометки
в KDoc.

### D7: Маркер `original/src/city/sound.done`

Создаётся пустым после зелёной компиляции — единственная правка в `original/`
(правило задачи 8). Проверка «маркера нет» — таска 1.1.

## Risks / Trade-offs

- [Форма хелпера `updateField` (D4) — лямбды вместо указателя] → единственное
  место отклонения от дословности C; мутация поля и семантика порога
  проверяются ревью файла при верификации таски 2.1.
- [Файл новый, но C-потребителей в Kotlin нет] → компиляция проверяет только
  сам файл; риск минимален (12 независимых функций над одним полем-структурой).
- [Пороги перезагрузки (200/200/12/10/4/8/8/8/8) легко перепутать] → каждый
  порог зафиксирован в KDoc функции с ссылкой на строку `sound.c`; проверка —
  ревью при верификации таски 2.1.

## Migration Plan

1. Таски 1.1–1.2 — проверки маркера и состояния файла (read-only).
2. Таска 2.1 — проверка зависимостей (`cityData`/`CityDataSound`); заглушки не
   требуются (D4-зависимостей нет).
3. Таска 3.1 — создание `city/Sound.kt` (87 строк < 500 — одна таска, правило
   задачи 3 из `.agents/tasks/city_sound.md` о дроблении не сработало;
   прецедент — changes 050, 052, 053).
4. Таски 4.1–4.2 — компиляция и маркер.

Откат: удаление нового `city/Sound.kt` и маркера — файл самодостаточен,
потребителей нет.