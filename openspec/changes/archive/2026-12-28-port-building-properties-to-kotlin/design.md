# Design

## Context

См. proposal.md — Why. Аудит Kotlin-реализации (проверен по коду):

**Уже есть — использовать как есть:**
- `building/Type.kt`: enum `BuildingType(val value: Int)` — разреженный
  (112 членов, значения 0..114, максимум `BUILDING_POTTERY_WORKSHOP = 114`);
  существующая сигнатура `buildingPropertiesForType(type: BuildingType)`
  уже принимает его;
- `building/Properties.kt`: `data class BuildingProperties` — уже полный
  порт структуры `building_properties` (4 `var`-поля в C-порядке, нулевые
  дефолты); `buildingPropertiesForType` — **заглушка** (KDoc «**заглушка**»,
  возвращает `BuildingProperties()`);
- потребители: `Building.kt:730` (`buildingCreate` — `b.size = props.size`,
  `b.fireProof = props.fireProof`), `ConstructionBuilding.kt:604` и
  `Construction.kt:1080` (размер фундамента — `.size`);
- `Building.fireProof: Int` (`Building.kt:254`) — поле-приёмник того же
  смысла.

**Состояние порта:**
- `building/Properties.kt` — заглушка (таблица не перенесена) → переписывается;
- `original/src/building/properties.done` — отсутствует → продолжаем.

**Зависимости:**
- Единственная зависимость модуля — `building_type` (`building/type.h`) →
  `BuildingType` (`building/Type.kt`), уже портирован. `properties.c`
  не вызывает функции других модулей → **новых файлов зависимостей и
  заглушек не требуется**.

**Особенности C-модуля:**
- `properties.c` — только static-таблица и геттер: `static building_properties
  properties[140]` с literal-инициализатором из 140 строк `{SZ FIRE GRP OFF}`
  (`properties.c:3–145`); `building_properties_for_type` возвращает
  `&properties[type]` без проверки границ (`properties.c:147–150`);
- таблица **oversized**: 140 записей при `BUILDING_TYPE_MAX = 115`
  (`type.h:129`) и максимуме enum-значения 114 — записи 115..139 нулевые
  (C-особенность, сохраняется как есть);
- `fire_proof` в `properties.h` — `int`, используется как условие
  (`maintenance.c:81–93,170`) и копируется в `building.fire_proof`
  (`building.c:166`, там `unsigned char`, сериализуется как u8 в
  `building_state.c:162`).

## Goals / Non-Goals

**Goals:**
- Точный перенос `properties.c` + `properties.h` в один Kotlin-файл:
  дословная таблица из 140 записей (построчная сверяемость с C-литератором),
  геттер с C-семантикой возврата элемента;
- Компилируемый проект и `.done`-маркер как единственная правка в `original/`.

**Non-Goals:**
- Тесты (критерий — компиляция);
- Сокращение таблицы до `BUILDING_TYPE_MAX` (115) или до реально
  используемых индексов — oversized-размер сохраняется (C-особенность);
- Проверка границ в геттере;
- Порт C-вызывающих `widget/city_building_ghost.c`,
  `widget/map_editor_tool.c`, `game/undo.c`, `widget/city.c` — они получат
  реальные свойства сами, при своих портах.

## Decisions

### D1: `BuildingProperties` — остаётся как есть (перепись только функции)

`data class BuildingProperties` уже совпадает со структурой
`building_properties` (`properties.h:6–11`): 4 `var`-поля в C-порядке,
нулевые дефолты. Переписывается только `buildingPropertiesForType`
(заглушка → полный порт). `fireProof` остаётся `Int`, не `Boolean`:
прецедент `Building.fireProof: Int` (`Building.kt:254`) — поле-приёмник,
куда `buildingCreate` копирует значение; смена типа на `Boolean` потянула
бы правку `Building.kt` (второй файл, нарушение правила «одна таска — один
файл») без выигрыша: C-значение 0/1 переносится как есть
(`type-mapping.md`: «Int везде»). Предупреждение про `copy()` (ловушка для
элемента таблицы) добавляется в KDoc класса при переписи.

### D2: Таблица → файловый `private val properties` (literal arrayOf)

`static building_properties properties[140]` → файловый
`private val properties: Array<BuildingProperties>` из 140 литералов
`BuildingProperties(sz, fire, grp, off)` — дословный перенос C-литератора,
построчная сверяемость (`properties.c:5–144` ↔ строки массива). Видимость
`private` — прямое соответствие C-`static` (форма 3,
`module-conventions.md`): доступ только через геттер. Альтернативы:
(а) `private object PropertiesTable { val items = ... }` — отклонена:
объект оправдан, когда модуль предоставляет *несколько* операций над
состоянием; здесь одна операция-геттер, объект — лишний уровень;
(б) компактное представление (`IntArray` из 560 значений с разворачиванием)
— отклонена: ломает построчную сверку с C-литератором ради экономии 140
строк.

### D3: Геттер — top-level `fun`, возврат элемента таблицы

`building_properties_for_type` → существующая top-level сигнатура
`fun buildingPropertiesForType(type: BuildingType): BuildingProperties =
properties[type.value]` (форма 1 — top-level `fun`, C-функция без
собственного состояния). Возвращается **элемент таблицы**, а не копия:
аналог C `&properties[type]` (ссылка на элемент массива; `type-mapping.md`:
«функции, возвращающие `T*`, обычно возвращают элемент массива»).
Проверка границ не добавляется: C не проверяет; в текущем enum максимум
114 < 140, так что исключение невозможно — расхождение (C-UB vs
`IndexOutOfBoundsException` при индексе ≥ 140) фиксируется в KDoc.
Альтернатива — `copy()` результата: отклонена (отвязка от таблицы, как в
C указатель не отвязан).

### D4: Структура файла — C-порядок

`building/Properties.kt`: KDoc-шапка файла (порт `properties.c` +
`properties.h`) → `data class BuildingProperties` (D1, из `.h`) →
`private val properties` (D2, `properties.c:3–145`) → `fun
buildingPropertiesForType` (D3, `properties.c:147–150`). Порядок совпадает
с каноническим порядком конвенции (типы → static-состояние → публичные
функции). KDoc каждого объявления: C-имя, ссылка на строки C,
`@param`/`@return`; в KDoc таблицы — примечание про oversized-размер
(140 > `BUILDING_TYPE_MAX`).

## Risks / Trade-offs

- [140 литералов таблицы] → объёмный файл, риск опечатки при переносе.
  Принимается: дословность важнее компактности (D2); верификация —
  построчная сверка с `properties.c:5–144` и успешная компиляция.
- [`fireProof: Int`, а не `Boolean`] → флаг C хранится числом.
  Принимается: прецедент `Building.fireProof: Int`; `Boolean` потребовал бы
  правку `Building.kt` — второго файла (D1).
- [Возврат элемента таблицы, а не копии] → вызывающий код теоретически
  может мутировать запись таблицы через результат. Принимается: та же
  семантика, что у C-указателя; текущие потребители только читают;
  предупреждение про `copy()` — в KDoc.
- [Без проверки границ] → при `type.value` ≥ 140 Kotlin выбросит
  `IndexOutOfBoundsException` вместо C-UB. Принимается: в enum максимум
  114; расхождение — в KDoc (D3).
- [Потребители получают реальные `size` вместо нулей] → `buildingCreate` и
  раскладка фундаментов меняют поведение (было 0). Принимается: это цель
  порта; C-вызывающие ведут себя именно так.

## Migration Plan

1. Предварительные проверки: маркер `properties.done` отсутствует (иначе
   стоп); `Properties.kt` — заглушка → стратегия «переписать».
2. Зависимости: проверка, что `BuildingType` портирован и новых заглушек
   не нужно (единственная зависимость — `building/type.h`).
3. `building/Properties.kt` — полный порт (один файл, C-порядок, D1–D4).
4. `mvn compile` до зелёной сборки; маркер
   `original/src/building/properties.done`.
5. После выполнения — архивация change (`openspec archive`).

Откат: вернуть `Properties.kt` к заглушке и удалить маркер (git).

## Open Questions

Нет.