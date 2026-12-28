# Design

## Context

См. proposal.md — Why. Аудит Kotlin-реализации (проверен по коду):

**Уже есть — использовать как есть:**
- `building/Type.kt` — **заглушка** (KDoc файла: «ЗАГЛУШКА: перечислены
  только константы, используемые портируемым кодом; полный набор
  (BUILDING_TYPE_MAX = 115 значений) будет добавлен по мере переноса
  модулей»): enum `BuildingType(val value: Int)` с ~113 записями
  (значения совпадают с C), `companion object` с `fromValue`, top-level
  `const val BUILDING_TYPE_MAX = 115`. Пропущена одна C-константа —
  алиас `BUILDING_HOUSE_SMALL_TENT = 10` (`type.h:23`);
- `building/BuildingState.kt` — enum `BuildingState(val value: Int)`
  (`UNUSED(0)..DELETED_BY_PLAYER(6)`) — порт enum состояний из
  `type.h:158–166`, перенесён туда по правилу «один C-модуль — один
  `.kt`-файл» (зафиксировано в KDoc файла, строки 9–13);
- потребители `BuildingType`: `Building.kt`, `Count.kt`, `Maintenance.kt`,
  `Destruction.kt`, `House.kt`, `HousePopulation.kt`, `HouseEvolution.kt`,
  `Industry.kt`, `BuildingState.kt` и др. — используют существующие
  записи; значения не меняются;
- уровни домов в потребителях — приватные `const val`:
  `House.kt:65` (`HOUSE_LARGE_INSULA = 10`), `HousePopulation.kt:68,75`
  (`HOUSE_LARGE_INSULA = 10`, `HOUSE_SMALL_VILLA = 12`),
  `HouseEvolution.kt:46` (`HOUSE_LUXURY_PALACE_LEVEL = 19`); в KDoc
  `HouseEvolution.kt:42–44` зафиксировано: «enum `house_level` в Kotlin не
  перенесён — `Building.subtypeHouseLevel` хранит уровень как `Int`».

**Состояние порта:**
- `building/Type.kt` — заглушка → переписывается;
- `original/src/building/type.done` — отсутствует → продолжаем;
- `original/src/building/type.c` — не существует: модуль header-only
  (в `original/src/building/` есть только `type.h`).

**Зависимости:**
- `type.h` не содержит `#include` и не объявляет функций — модуль
  самодостаточен. **Новых файлов зависимостей и заглушек не требуется.**
- Единственная связь: enum состояний из `type.h` уже живёт в
  `BuildingState.kt` — не дублируется (D3).

**Особенности C-модуля:**
- enum `building_type`: 115 значений 0..114 + helper `BUILDING_TYPE_MAX =
  115`; пропуски в нумерации (нет 1) — разреженное перечисление, перено
  целиком;
- C-алиас: `BUILDING_HOUSE_VACANT_LOT = 10` и `BUILDING_HOUSE_SMALL_TENT
  = 10` — одно значение, два имени (`type.h:22–23`);
- enum `house_level`: 20 значений 0..19 (`HOUSE_SMALL_TENT..HOUSE_LUXURY_
  PALACE`);
- enum состояний (`BUILDING_STATE_*`, 0..6) — анонимный, объявлен в
  `type.h`, но портирован в `BuildingState.kt`.

## Goals / Non-Goals

**Goals:**
- Точный перенос `type.h` в один Kotlin-файл: полный `BuildingType`
  (включая алиас), новый `HouseLevel`, `BUILDING_TYPE_MAX`, KDoc на русском
  у каждого объявления;
- Компилируемый проект и `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Перенос enum состояний из `BuildingState.kt` в `Type.kt` — правило
  «один C-модуль — один `.kt`-файл» уже применено при порте
  `building_state` (D3);
- Замена приватных `const val` уровней домов в `House.kt`/
  `HousePopulation.kt`/`HouseEvolution.kt` на `HouseLevel` — файлы других
  модулей (правило «одна таска — один файл»); чистка — при их портах/ревью;
- Порт C-потребителей `type.h` (`building.c`, `count.c` и т.д.) — они уже
  портированы или получат `HouseLevel` сами.

## Decisions

### D1: `Type.kt` — заглушка → переписывается, записи `BuildingType` сохраняются

KDoc файла прямо помечен «ЗАГЛУШКА» → стратегия «переписать» (правило 2
задачи). Существующие записи enum `BuildingType` уже сверены с C
(значения совпадают) — переносятся как есть в C-порядке объявления;
добавляется только пропущенная запись `HOUSE_SMALL_TENT(10)` на своё место
в C-порядке (после `HOUSE_VACANT_LOT(10)`, `type.h:22–23`). `fromValue`
и `BUILDING_TYPE_MAX = 115` остаются с текущей реализацией. Альтернатива —
переписать enum с нуля по C-файлу: отклонена (лишний риск расхождения в
~113 записях; сверка «есть → сохранить + дополнить» дешевле и
безопаснее).

### D2: Алиас `HOUSE_SMALL_TENT = 10` — вторая запись с тем же значением

`type-mapping.md`: «Алиасы в C (`HOUSE_VACANT_LOT = HOUSE_SMALL_TENT =
10`) переносятся отдельными константами. Kotlin разрешает несколько записей
с одинаковым `value`». `HOUSE_SMALL_TENT(10)` — отдельная запись enum
после `HOUSE_VACANT_LOT(10)`. `fromValue(10)` возвращает первую запись в
порядке объявления (`HOUSE_VACANT_LOT`) — поведение `entries.find`; C-
потребители по имени используют либо то, либо другое, значение одно.
Альтернатива — не переносить алиас (как сейчас в заглушке): отклонена —
правило «переноси всё» для разреженных перечислений и полнота набора
(цель порта заглушки).

### D3: Enum состояний здания остаётся в `BuildingState.kt`

Enum `BUILDING_STATE_*` объявлен в `type.h:158–166`, но уже портирован как
`BuildingState` в `BuildingState.kt` — туда его перенесли при порте
`building_state` по правилу «один C-модуль — один `.kt`-файл» (KDoc
`BuildingState.kt:9–13`, `building_state.done` существует). Дублирование в
`Type.kt` или перенос обратно в `Type.kt` нарушили бы это правило и
затронули бы второй файл (`BuildingState.kt`). В KDoc-шапке `Type.kt` —
ссылка-указание: «enum состояний здания — `BuildingState` в
`BuildingState.kt`». Альтернатива — перенести в `Type.kt` как «родной»
файл объявления: отклонена (правило уже применено и задокументировано;
перенос — правка чужого файла).

### D4: `house_level` → `enum class HouseLevel(val value: Int)`

Форма из `type-mapping.md` (`enum` → `enum class X(val value: Int)` +
`fromValue`): 20 записей `SMALL_TENT(0)..LUXURY_PALACE(19)` — префикс
`HOUSE_` опущен (имя enum уже несёт контекст, как `BUILDING_` опущен в
`BuildingType`), значения совпадают с C. `fromValue` возвращает `T?`
(C-потребители сравнивают уровни числом через `Building.subtypeHouseLevel:
Int` — enum вводится как полный порт типа, а не как замена `Int`-представления
в `Building`). Приватные `const val` в `House.kt`/`HousePopulation.kt`/
`HouseEvolution.kt` не трогаются (Non-Goals): дублирование констант
временно, расхождение значений невозможно (одинаковые числа), чистка —
при портах этих модулей. Альтернатива — top-level `const val HOUSE_*`:
отклонена (C-перечисление → `enum class` по конвенции скилла; `const val`
не даёт `fromValue` и типизации).

### D5: Порядок объявлений в файле — канонический

`module-conventions.md`: KDoc-шапка файла → enum `BuildingType` (с
`companion object.fromValue`) → enum `HouseLevel` (с `companion object.
fromValue`) → `const val BUILDING_TYPE_MAX`. Порядок соответствует
порядку объявлений в `type.h` (`building_type` → `house_level` →
helper-константа в конце `building_type` → состояния — ссылка в KDoc).
Функций нет — модуль header-only, это фиксируется в KDoc-шапке.

## Risks / Trade-offs

- [Полный набор из 115 значений может разойтись с C] → опечатка в значении
  ломает числовые сравнения типов. Принимается: верификация — построчная
  сверка каждой записи с `type.h:12–130` при переписывании (D1: существующие
  записи сверены и сохранены, добавляется одна) и успешная компиляция.
- [`fromValue(10)` возвращает не «тот» алиас] → вызывающий код, ожидающий
  `HOUSE_SMALL_TENT`, получит `HOUSE_VACANT_LOT`. Принимается: значения
  идентичны (10), C-потребители используют имя или значение — разницы нет;
  поведение задокументировано в KDoc (D2).
- [Временное дублирование уровней домов] → приватные `const val` в
  `House.kt`/`HousePopulation.kt`/`HouseEvolution.kt` сосуществуют с
  `HouseLevel`. Принимается: значения совпадают, компиляция не страдает;
  чистка — при портах/ревью этих модулей (Non-Goals, правило «одна таска —
  один файл»).
- [Устаревшая фраза «enum `house_level` в Kotlin не перенесён» в KDoc
  `HouseEvolution.kt`] → неточность в чужом файле. Принимается: то же
  правило «одна таска — один файл»; правка — при порте `HouseEvolution`
  или отдельном ревью KDoc.

## Migration Plan

1. Предварительные проверки: маркер `type.done` отсутствует (иначе стоп);
   `Type.kt` — заглушка → стратегия «переписать».
2. Зависимости: у `type.h` нет `#include`/функций — зафиксировать, что
   новых заглушек не нужно; `BuildingState` уже портирован (D3).
3. `building/Type.kt` — полный порт (один файл, канонический порядок,
   D1–D5): существующие записи `BuildingType` + `HOUSE_SMALL_TENT(10)`,
   новый `HouseLevel`, `BUILDING_TYPE_MAX`, KDoc-шапка.
4. `mvn compile` до зелёной сборки; маркер
   `original/src/building/type.done`.
5. После выполнения — архивация change (`openspec archive`).

Откат: вернуть `Type.kt` к заглушке и удалить маркер (git).

## Open Questions

Нет.