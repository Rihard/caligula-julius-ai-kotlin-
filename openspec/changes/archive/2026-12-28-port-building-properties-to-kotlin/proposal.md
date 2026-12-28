# Proposal

## Why

Продолжается конвертация исходного кода игры Julius (C, папка `original/`) на
Kotlin. Модуль `building/properties.c` (+ `properties.h`) — статическая
таблица свойств зданий: структура `building_properties` (4 целочисленных
поля: `size`, `fire_proof`, `image_group`, `image_offset`), таблица
`properties[140]` с literal-инициализатором (140 строк `{SZ FIRE GRP OFF}`)
и геттер `building_properties_for_type` — возврат `&properties[type]` без
проверки границ. Kotlin-файл `building/Properties.kt` **существует, но
является заглушкой**: `data class BuildingProperties` уже перенесён (4 поля
совпадают со структурой), но `buildingPropertiesForType` помечена в KDoc
«**заглушка**» и всегда возвращает экземпляр по умолчанию (все поля 0) —
таблица не перенесена. Маркера `properties.done` в `original/src/building/`
нет. Вызывающий код уже есть: `Building.kt` (`buildingCreate` — `b.size =
props.size`), `ConstructionBuilding.kt` и `Construction.kt` (размер
фундаментов) — все они получают `size = 0` для любого типа. C-вызывающие
`widget/city_building_ghost.c`, `widget/map_editor_tool.c`, `game/undo.c`,
`widget/city.c` ещё не портированы.

## What Changes

- Переписать `src/main/kotlin/com/bsl90/exp/julius/building/Properties.kt`
  (заглушка → полный порт): `properties.c` + `properties.h` в одном файле —
  `data class BuildingProperties` (оставляется как есть, 4 `var`-поля),
  файловый `private val properties` — таблица из 140 записей, перенесённая
  дословно из C-литератора (`properties.c:3–145`), и публичная функция
  `buildingPropertiesForType(type)` — возврат элемента таблицы по
  `type.value` (аналог C `&properties[type]`) — с KDoc-документацией каждого
  объявления.
- Маркер `original/src/building/properties.done` — пустой файл-маркер
  обработки (единственное изменение в оригинальных исходниках).

## Capabilities

### New Capabilities
- `building-properties`: поведение модуля свойств зданий — статическая
  таблица `properties[140]` (размер в клетках, огнестойкость, группа и
  смещение изображения по типу здания) и доступ к свойствам по типу
  (`buildingPropertiesForType`) без проверки границ (C-особенность:
  таблица больше `BUILDING_TYPE_MAX`, выход за границу таблицы —
  неопределённое поведение).

### Modified Capabilities

Нет. Потребители `buildingPropertiesForType` (`building-core` —
`buildingCreate`, `building-construction-building` — размер фундамента)
только вызывают геттер; после порта они получают реальные размеры вместо
нулей — это и есть цель порта, требования их спеков не меняются.

## Impact

- `src/main/kotlin/com/bsl90/exp/julius/building/Properties.kt` —
  переписывается (заглушка → полный порт, один файл).
- `original/src/building/properties.done` — новый пустой маркер.
- Зависимости, используемые как есть: enum `BuildingType`
  (`building/Type.kt`, `type.value` для индексации). Новых файлов
  зависимостей и заглушек не требуется — модуль не обращается к другим
  C-модулям.
- Наблюдаемое поведение потребителей меняется: `buildingCreate` получает
  реальный `size` (было 0), размер фундаментов в
  `ConstructionBuilding.kt`/`Construction.kt` — реальный.
- Тесты не пишутся — критерий приёмки: успешная компиляция.