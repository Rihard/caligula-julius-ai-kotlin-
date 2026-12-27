# Tasks

Выполнять последовательно; каждую выполненную таску сразу помечать `- [x]`. Каждая таска затрагивает не более одного файла. Категории: 1 — предварительные проверки; 2 — зависимости (заглушки); 3 — конвертация; 4 — финальные проверки и маркер.

## 1. Предварительные проверки

- [x] 1.1 Прочитать скилл `convert-c-to-kotlin` (SKILL.md + references: type-mapping, module-conventions, stubs-and-markers) и C-исходники `original/src/building/government.c` / `government.h`; проверить, что маркера `original/src/building/government.done` ещё нет (если есть — прервать и сообщить); убедиться, что `src/main/kotlin/com/bsl90/exp/julius/building/Government.kt` отсутствует (файл создаётся новый) (проверка: `ls original/src/building/government.done` → not found; `ls src/main/kotlin/com/bsl90/exp/julius/building/Government.kt` → not found)

## 2. Зависимости: заглушки

- [x] 2.1 Расширить `city/Finance.kt` заглушкой `cityFinanceTreasury(): Int` (C `city/finance.c:12`: `return city_data.finance.treasury;`; пустое тело: возвращается 0 — казна нетронута; последствие: `treasury > 0` ложно → `amountPerUnit = 0`, `remainder = 0` → `taxIncomeOrStorage` всех работающих правительственных зданий без домов обнуляется — то же поведение C при нетронутой казне) — с KDoc: **заглушка**, C-файл, что делает C, последствия (проверка: KDoc содержит «заглушка» и имя C-файла; сигнатура совпадает с `city/finance.h:4`; компилируется)

## 3. Конвертация: перенос распределения казны

- [x] 3.1 Создать `src/main/kotlin/com/bsl90/exp/julius/building/Government.kt` (package `com.bsl90.exp.julius.building`): KDoc-заголовок файла (порт `building/government.c` + `building/government.h`) + `buildingGovernmentDistributeTreasury()` (C `government.c:7–71`, публичная). Ключевые C-особенности: `units = 5 × buildingCountActive(SENATE_1_UNUSED) + 1 × buildingCountActive(FORUM) + 8 × buildingCountActive(SENATE) + 2 × buildingCountActive(FORUM_2_UNUSED)`; `treasury = cityFinanceTreasury()`; при `treasury > 0 && units > 0` → `amountPerUnit = treasury / units`, `remainder = treasury − units × amountPerUnit`, иначе 0/0; цикл `for (i in 1 until MAX_BUILDINGS)`: пропуск `b.state != BuildingState.IN_USE.value || b.houseSize != 0`; сброс `b.taxIncomeOrStorage = 0`; пропуск `b.numWorkers <= 0`; `when (b.type)` в порядке важности: `SENATE` → `8 × amountPerUnit + remainder`, `remainder = 0`; `SENATE_1_UNUSED` → при `remainder != 0 && buildingCountActive(SENATE) == 0` → `5 × amountPerUnit + remainder`, `remainder = 0`, иначе `5 × amountPerUnit`; `FORUM_2_UNUSED` → при `remainder != 0 && buildingCountActive(SENATE) == 0 && buildingCountActive(SENATE_1_UNUSED) == 0` → `2 × amountPerUnit + remainder`, `remainder = 0`, иначе `2 × amountPerUnit`; `FORUM` → при `remainder != 0 && buildingCountActive(SENATE) == 0 && buildingCountActive(SENATE_1_UNUSED) == 0 && buildingCountActive(FORUM_2_UNUSED) == 0` → `amountPerUnit + remainder`, `remainder = 0`, иначе `amountPerUnit` (проверка: каждый блок C имеет соответствующий блок Kotlin; порядок объявлений совпадает с C-файлом; сигнатура совпадает с `government.h:4`; веса 5/1/8/2 и множители 8/5/2/1 совпадают с C)
- [x] 3.2 Проверить KDoc каждой функции и переменной в созданном `Government.kt` и расширенном `Finance.kt`: описание, `@param`/`@return`, C-имя функции в первой строке; у заглушки — «заглушка» + C-файл + последствия; у `buildingGovernmentDistributeTreasury` — последствие заглушки `cityFinanceTreasury` (проверка: ни одной публичной сущности без KDoc)

## 4. Финальные проверки и маркер

- [x] 4.1 Собрать проект: `mvn compile` из корня репозитория; исправить ошибки компиляции до кода выхода 0 (проверка: `mvn compile` → BUILD SUCCESS)
- [x] 4.2 Создать пустой файл `original/src/building/government.done` (проверка: `ls -la original/src/building/government.done` — файл существует, размер 0); убедиться, что в `original/` больше ничего не изменено (`git status` показывает только новый маркер и Kotlin-файлы)

## Workflow follow-up

- После ревью: `openspec validate convert-building-government --strict`, затем архивация change (`openspec-archive-change`) — спека `building-government` уйдёт в `openspec/specs/`.