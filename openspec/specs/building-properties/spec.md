# building-properties Specification

## Purpose

Порт модуля `building/properties.c` (+ `building/properties.h`) на Kotlin:
статическая таблица свойств зданий по типу (`size`, `fire_proof`,
`image_group`, `image_offset`) и доступ к свойствам по типу здания
(`building_properties_for_type`) без проверки границ.

## Requirements

### Requirement: Свойства здания

Модуль SHALL содержать структуру свойств здания `BuildingProperties` (порт
`building_properties`, `building/properties.h:6–11`) с четырьмя
целочисленными полями в C-порядке: `size` (размер здания в клетках),
`fireProof` (не горит), `imageGroup` (группа изображения), `imageOffset`
(смещение изображения). Значения по умолчанию — 0 (C-статик с нулевой
инициализацией).

#### Scenario: Полный набор полей

- **WHEN** перечислены поля `BuildingProperties`
- **THEN** присутствуют все четыре поля в порядке `properties.h:7–10`,
  каждое по умолчанию 0

### Requirement: Таблица свойств

Модуль SHALL содержать таблицу `properties` из 140 записей
(`properties.c:3–145`) — по одной на индекс типа здания, с literal-
инициализатором, дословно повторяющим C-строки `{SZ FIRE GRP OFF}`
(включая нулевые записи-заполнители и «хвост» из 25 нулевых записей после
индекса 114). Таблица SHALL быть приватной (C-`static`): доступ к ней
только через `buildingPropertiesForType`.

#### Scenario: Дословный перенос

- **WHEN** сверена таблица `properties` с C-литератором `properties.c:5–144`
- **THEN** каждая из 140 записей содержит те же четыре значения в том же
  порядке (`size`, `fireProof`, `imageGroup`, `imageOffset`)

#### Scenario: Таблица больше максимума типов

- **WHEN** сопоставлены размер таблицы (140) и `BUILDING_TYPE_MAX` (115)
- **THEN** таблица сохранена в исходном размере 140 (C-особенность:
  oversized-таблица), записи с индексами 115..139 — нулевые

### Requirement: Свойства здания по типу

`buildingPropertiesForType(type)` SHALL вернуть свойства здания из таблицы
`properties` по числовому значению типа (`type.value`), без проверки границ
(C-особенность: `&properties[type]` — выход за границу таблицы —
неопределённое поведение; в Kotlin при индексе ≥ 140 —
`IndexOutOfBoundsException`). Возвращаемый экземпляр — элемент таблицы
(тот же объект, что и в C — указатель на элемент массива), а не копия.

#### Scenario: Чтение свойств

- **WHEN** вызвана для типа `type` с `type.value` в диапазоне 0..139
- **THEN** возвращён `properties[type.value]` — реальные значения таблицы
  (например, `ROAD` (5) → `size = 1`, `imageGroup = 112`), а не экземпляр
  по умолчанию

#### Scenario: Нулевые типы

- **WHEN** вызвана для типа с нулевой записью в таблице (например,
  `BUILDING_NONE`, индекс 0)
- **THEN** возвращён `BuildingProperties` со всеми полями 0 — та же запись,
  что и в C

#### Scenario: Индекс вне таблицы

- **WHEN** вызвана для типа с `type.value` ≥ 140 (в текущем enum таких нет:
  максимум 114)
- **THEN** `IndexOutOfBoundsException` вместо C-неопределённого поведения —
  расхождение зафиксировано в KDoc