# Proposal

## Why

Начинается конвертация исходного кода игры Julius (C, папка `original/`) на Kotlin. Первый модуль — анимации зданий: `original/src/building/animation.c` + `animation.h` (130 строк) должны жить в Kotlin-пакете `com.bsl90.exp.julius.building` как единый файл `Animation.kt`. Это задаёт шаблон процесса для всех последующих модулей конвертации.

## What Changes

- Перенести `building_animation_offset` из `original/src/building/animation.c`/`.h` в `src/main/kotlin/com/bsl90/exp/julius/building/Animation.kt` (содержимое `.c` и `.h` — в одном Kotlin-файле), по методологии скилла `convert-c-to-kotlin`.
- Если `Animation.kt` уже существует и помечен в KDoc как заглушка — переписать его полной реализацией; если не помечен — сверить с C-оригиналом, что всё реализовано (текущее состояние: файл уже содержит полную реализацию — требуется верификация, а не переписывание).
- Для ещё не портированных зависимостей (`Building`, `BuildingType`, `ModelRegistry`, `BuildingIndustry`, `Calc`, `ImageManager`, `GameAnimation`, `MapSprite` и их поля) — при необходимости создать/дополнить заглушки с явной пометкой «заглушка» в KDoc.
- Хорошая KDoc-документация каждой функции, класса и переменной.
- Проверка компиляции (`mvn compile`) как единственная проверка корректности — тесты на этом этапе не пишутся.
- Маркер обработки: пустой файл `original/src/building/animation.done` рядом с C-исходником.

## Capabilities

### New Capabilities

- `building-animation`: поведение вычисления кадра анимации здания — правила «замораживания» анимации по типу здания и состоянию (рабочие, вода, грузы, корабли), продвижение кадра по таймеру игры, специальные случаи (виноделия, обратные анимации, док/карьер/гладиаторская школа).

### Modified Capabilities

<!-- Нет: в openspec/specs/ пока ни одной спеки (openspec list --specs пуст). -->

## Impact

- Код: `src/main/kotlin/com/bsl90/exp/julius/building/Animation.kt` (существующий — верификация/дополнение), возможно заглушки в `building/`, `core/`, `game/`, `map/`, `figure/`.
- Оригинальный код: только новый пустой файл-маркер `original/src/building/animation.done` (единственное изменение в `original/`).
- Зависимости: нет новых; сборка Maven (`pom.xml`), Kotlin.
- Процесс: становится эталонным примером пайплайна конвертации модулей (скиллы `convert-c-to-kotlin`, `port-code-from-photos`).