# Tasks

## 1. Подготовка и анализ

- [x] 1.1 Прочитать скилл `convert-c-to-kotlin` (SKILL.md + references: type-mapping, module-conventions, stubs-and-markers) и C-исходники `original/src/building/animation.c` / `animation.h`; убедиться, что `Animation.kt` существует и не помечен как заглушка (проверка: KDoc файла не содержит пометки «заглушка»)

## 2. Верификация существующей реализации

- [x] 2.1 Построчно сверить `buildingAnimationOffset` в `src/main/kotlin/com/bsl90/exp/julius/building/Animation.kt` с `building_animation_offset` в C: блоки заморозок (фонтан, резервуар, мастерская, префектура/пост инженеров/рынок, склад, док, карьеры, гладиаторская школа/диапазон театр..фабрика колесниц, амбар), таймер `gameAnimationShouldAdvance`, лестница виноделии, reverse-ветка, обычный цикл; расхождения исправить в Kotlin-файле (проверка: каждый блок C имеет соответствующий блок Kotlin, странности оригинала задокументированы в KDoc)
- [x] 2.2 Проверить покрытие зависимостей: `Building`/`BuildingType` (включая `data.dock.numShips`, `data.industry.progress`, `loadsStored`, `hasWaterAccess`, `numWorkers`), `BuildingIndustry.buildingIsWorkshop`, `ModelRegistry.modelGetBuilding().laborers`, `Calc.calcPercentage`, `ImageManager.imageGet` (`animationSpeedId`, `animationCanReverse`, `numAnimationSprites`), `GameAnimation.gameAnimationShouldAdvance`, `MapSprite.mapSpriteAnimationAt/Set`; для отсутствующих создать/дополнить заглушки с явной пометкой «заглушка» в KDoc (проверка: все импорты `Animation.kt` резолвятся, каждая заглушка помечена в KDoc)

## 3. Документация и компиляция

- [x] 3.1 Проверить KDoc каждой функции, класса и переменной в `Animation.kt` и созданных заглушках: описание, `@param`, `@return` (проверка: ни одной публичной сущности без KDoc)
- [x] 3.2 Собрать проект: `mvn compile` из корня репозитория; исправить ошибки компиляции до кода выхода 0 (проверка: `mvn compile` → BUILD SUCCESS)

## 4. Маркер обработки

- [x] 4.1 Создать пустой файл `original/src/building/animation.done` (проверка: `ls -la original/src/building/animation.done` — файл существует, размер 0); убедиться, что в `original/` больше ничего не изменено (`git status` показывает только новый маркер и Kotlin-файлы)

## Workflow follow-up

- После ревью: `openspec validate convert-building-animation --strict`, затем архивация change (`openspec-archive-change`) — спека `building-animation` уйдёт в `openspec/specs/`.