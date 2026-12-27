package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.city.cityFinanceTreasury

/**
 * Распределение казны между правительственными зданиями — порт модуля
 * `building/government.c` (+ `building/government.h`).
 *
 * Один C-модуль — один Kotlin-файл: содержимое `.c` и `.h` — 1 публичная
 * функция [buildingGovernmentDistributeTreasury].
 */

/**
 * Распределяет казну города между правительственными зданиями
 * (`building_government_distribute_treasury`).
 *
 * Считает число «единиц» правительственных зданий по активным счётчикам
 * (`building_count_active`): `5 × SENATE_1_UNUSED + 1 × FORUM + 8 × SENATE +
 * 2 × FORUM_2_UNUSED`; читает казну ([cityFinanceTreasury]); при `treasury > 0`
 * и `units > 0` делит казну на единицы: `amountPerUnit = treasury / units`,
 * `remainder = treasury − units × amountPerUnit`, иначе 0/0. Затем обходит все
 * здания с `i = 1` до `MAX_BUILDINGS − 1` (слот 0 в C не обходится), пропуская
 * здания не в состоянии `IN_USE` и с домами (`houseSize != 0`), обнуляет
 * `taxIncomeOrStorage` и пропускает здания без рабочих (`numWorkers <= 0`);
 * остальные получают вес по типу в порядке важности (`when` — порядок ветвей
 * сохранён с C-файла: SENATE → SENATE_1_UNUSED → FORUM_2_UNUSED → FORUM):
 * сенат 8, сенат-1 5, форум-2 2, форум 1 × `amountPerUnit`. Остаток
 * `remainder` отдаётся самому важному зданию, для которого он разрешён;
 * условие проверяет активные счётчики (`buildingCountActive`), а не факт
 * раздачи в цикле — guard `remainder != 0` предотвращает двойную раздачу.
 *
 * Побочный эффект: `taxIncomeOrStorage` обнуляется у всех работающих зданий
 * без домов с `numWorkers > 0`, включая здания других типов (сброс происходит
 * до `when` по типу).
 *
 * Последствие заглушки [cityFinanceTreasury] (всегда 0): `treasury > 0` ложно
 * → `amountPerUnit = 0`, `remainder = 0` → цикл всё равно проходит по всем
 * зданиям и обнуляет `taxIncomeOrStorage` работающих правительственных зданий
 * без домов — то же поведение C при нетронутой казне; после переноса
 * `city/finance.c` заработает реальное распределение.
 */
fun buildingGovernmentDistributeTreasury() {
    val units =
        5 * buildingCountActive(BuildingType.SENATE_1_UNUSED) +
            1 * buildingCountActive(BuildingType.FORUM) +
            8 * buildingCountActive(BuildingType.SENATE) +
            2 * buildingCountActive(BuildingType.FORUM_2_UNUSED)
    var amountPerUnit: Int
    var remainder: Int
    val treasury = cityFinanceTreasury()
    if (treasury > 0 && units > 0) {
        amountPerUnit = treasury / units
        remainder = treasury - units * amountPerUnit
    } else {
        amountPerUnit = 0
        remainder = 0
    }

    for (i in 1 until MAX_BUILDINGS) {
        val b = buildingGet(i)
        if (b.state != BuildingState.IN_USE.value || b.houseSize != 0) {
            continue
        }
        b.taxIncomeOrStorage = 0
        if (b.numWorkers <= 0) {
            continue
        }
        when (b.type) {
            // ordered based on importance: most important gets the remainder
            BuildingType.SENATE -> {
                b.taxIncomeOrStorage = 8 * amountPerUnit + remainder
                remainder = 0
            }

            BuildingType.SENATE_1_UNUSED -> {
                if (remainder != 0 && buildingCountActive(BuildingType.SENATE) == 0) {
                    b.taxIncomeOrStorage = 5 * amountPerUnit + remainder
                    remainder = 0
                } else {
                    b.taxIncomeOrStorage = 5 * amountPerUnit
                }
            }

            BuildingType.FORUM_2_UNUSED -> {
                if (
                    remainder != 0 &&
                    buildingCountActive(BuildingType.SENATE) == 0 &&
                    buildingCountActive(BuildingType.SENATE_1_UNUSED) == 0
                ) {
                    b.taxIncomeOrStorage = 2 * amountPerUnit + remainder
                    remainder = 0
                } else {
                    b.taxIncomeOrStorage = 2 * amountPerUnit
                }
            }

            BuildingType.FORUM -> {
                if (
                    remainder != 0 &&
                    buildingCountActive(BuildingType.SENATE) == 0 &&
                    buildingCountActive(BuildingType.SENATE_1_UNUSED) == 0 &&
                    buildingCountActive(BuildingType.FORUM_2_UNUSED) == 0
                ) {
                    b.taxIncomeOrStorage = amountPerUnit + remainder
                    remainder = 0
                } else {
                    b.taxIncomeOrStorage = amountPerUnit
                }
            }

            // В C-`switch` нет ветки default: остальные типы остаются с
            // обнулённым taxIncomeOrStorage.
            else -> {}
        }
    }
}