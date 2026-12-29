package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.housePopulationCreateEmigrants
import com.bsl90.exp.julius.building.housePopulationCreateImmigrants
import com.bsl90.exp.julius.core.calcAdjustWithPercentage
import com.bsl90.exp.julius.game.tutorialGetPopulationCap

/**
 * Миграция города — модуль `city/migration.c` (+ `city/migration.h`).
 *
 * Годовой миграционный цикл города: статус миграции по настроению города
 * (пороги sentiment 70/60/50/40/30/20 → процент 100/75/50/0/−10/−25/−50,
 * потолок населения через [tutorialGetPopulationCap], «война пугает
 * иммигрантов» — [cityFiguresTotalInvadingEnemies] > 3), партии
 * иммигрантов/эмигрантов с очередями по 4 ([createMigrants]), создание фигур
 * через [housePopulationCreateImmigrants]/[housePopulationCreateEmigrants],
 * одноразовое сообщение об эмиграции ([MESSAGE_EMIGRATION]), причина
 * отсутствия иммиграции (remapping [LowMoodCause] →
 * [NoImmigrationCause]) и геттеры advisor-окон.
 *
 * Один C-модуль — один Kotlin-файл: 7 публичных функций (`city/migration.h`)
 * и 4 static-хелпера (`city/migration.c:10–115`) в C-порядке. Собственных
 * типов, констант и static-состояния у модуля нет — всё состояние живёт в
 * [cityData.migration] ([CityDataMigration], 13 полей), [cityData.sentiment]
 * и [cityData.population].
 *
 * Последствия заглушек зависимостей:
 * - [tutorialGetPopulationCap] — **заглушка** (`game/tutorial.c:95–111`):
 *   возвращает `currentCap` как есть; в tutorial-сценариях 1/2 потолок
 *   населения не понижается до 80/150/520 — миграция идёт до переданного
 *   потолка (200000);
 * - [calcAdjustWithPercentage] — существующая **заглушка** (`core/calc.c`,
 *   change 035): тождество `= value`; размер партии
 *   `calcAdjustWithPercentage(12, percentage)` = 12 вместо
 *   `12 * percentage / 100` до переноса `core/calc.c` (при percentage = 100
 *   совпадает; при 50 — 12 вместо 6; при отрицательных — 12 вместо
 *   −6/−12/−25/−50 процентов).
 */

/**
 * Статус миграции по настроению города (`update_status`, static).
 *
 * Процент миграции по порогам sentiment: > 70 → 100, > 60 → 75, >= 50 → 50,
 * > 40 → 0, > 30 → −10, > 20 → −25, иначе −50 (C-quirk: цепочка
 * `if/else if` со смешанной строгостью — нестрогий только порог 50,
 * `migration.c:12–26`). Затем партии обнуляются, и до расчёта партий — два
 * ранних `return` (C-quirk): потолок населения
 * (`population >= tutorialGetPopulationCap(200000)` → percentage = 0) и
 * война (`cityFiguresTotalInvadingEnemies() > 3` при percentage > 0 →
 * percentage = 0, «war scares immigrants away»).
 *
 * Расчёт партий: при percentage > 0 — иммиграция (при ненулевой
 * `emigrationDuration` только decrement длительности, иначе партия
 * `calcAdjustWithPercentage(12, percentage)` и `immigrationDuration = 2`);
 * при percentage < 0 — эмиграция (при ненулевой `immigrationDuration` только
 * decrement, иначе при населении > 100 партия
 * `calcAdjustWithPercentage(12, -percentage)` и `emigrationDuration = 2`;
 * при населении ≤ 100 партия не начисляется).
 *
 * `migration.c:10–61`.
 */
private fun updateStatus() {
    if (cityData.sentiment.value > 70) {
        cityData.migration.percentage = 100
    } else if (cityData.sentiment.value > 60) {
        cityData.migration.percentage = 75
    } else if (cityData.sentiment.value >= 50) {
        cityData.migration.percentage = 50
    } else if (cityData.sentiment.value > 40) {
        cityData.migration.percentage = 0
    } else if (cityData.sentiment.value > 30) {
        cityData.migration.percentage = -10
    } else if (cityData.sentiment.value > 20) {
        cityData.migration.percentage = -25
    } else {
        cityData.migration.percentage = -50
    }

    cityData.migration.immigrationAmountPerBatch = 0
    cityData.migration.emigrationAmountPerBatch = 0

    val populationCap = tutorialGetPopulationCap(200000)
    if (cityData.population.population >= populationCap) {
        cityData.migration.percentage = 0
        return
    }
    // Война пугает иммигрантов (C-комментарий: war scares immigrants away)
    if (cityFiguresTotalInvadingEnemies() > 3 && cityData.migration.percentage > 0) {
        cityData.migration.percentage = 0
        return
    }
    if (cityData.migration.percentage > 0) {
        // Иммиграция
        if (cityData.migration.emigrationDuration != 0) {
            cityData.migration.emigrationDuration--
        } else {
            cityData.migration.immigrationAmountPerBatch =
                calcAdjustWithPercentage(12, cityData.migration.percentage)
            cityData.migration.immigrationDuration = 2
        }
    } else if (cityData.migration.percentage < 0) {
        // Эмиграция
        if (cityData.migration.immigrationDuration != 0) {
            cityData.migration.immigrationDuration--
        } else if (cityData.population.population > 100) {
            cityData.migration.emigrationAmountPerBatch =
                calcAdjustWithPercentage(12, -cityData.migration.percentage)
            cityData.migration.emigrationDuration = 2
        }
    }
}

/**
 * Создаёт иммигрантов и учитывает день (`create_immigrants`, static).
 *
 * C-quirk: к `newcomers` прибавляется поле `immigratedToday` (накопленное за
 * сегодня), а не локальная сумма `immigrated` (`migration.c:67`) — в пределах
 * одного вызова [createMigrants] значения совпадают (поле обнуляется в начале
 * [createMigrants]), но порт сохраняет поле дословно. При `immigrated == 0`
 * в `refusedImmigrantsToday` идёт запрошенное число `numPeople`, не разность
 * (`migration.c:68–70`).
 *
 * @param numPeople Запрошенное число иммигрантов
 *
 * `migration.c:63–71`.
 */
private fun createImmigrants(numPeople: Int) {
    val immigrated = housePopulationCreateImmigrants(numPeople)
    cityData.migration.immigratedToday += immigrated
    cityData.migration.newcomers += cityData.migration.immigratedToday
    if (immigrated == 0) {
        cityData.migration.refusedImmigrantsToday += numPeople
    }
}

/**
 * Создаёт эмигрантов и учитывает день (`create_emigrants`, static).
 *
 * @param numPeople Запрошенное число эмигрантов
 *
 * `migration.c:73–76`.
 */
private fun createEmigrants(numPeople: Int) {
    cityData.migration.emigratedToday += housePopulationCreateEmigrants(numPeople)
}

/**
 * Создаёт иммигрантов и эмигрантов по партиям и очередям (`create_migrants`,
 * static).
 *
 * Обнуляет дневные счётчики (`immigratedToday`, `emigratedToday`,
 * `refusedImmigrantsToday`), затем для иммиграции и эмиграции — три ветки
 * (C-quirk: логика повторяется дважды, без обобщения): партия >= 4 — создаётся
 * сразу; партия < 4, но сумма с очередью >= 4 — создаётся сумма, очередь
 * обнуляется (для эмиграции плюс одноразовое сообщение: флаг
 * `emigrationMessageShown` выставляется до `cityMessagePost(1,
 * MESSAGE_EMIGRATION, 0, 0)`, `migration.c:104–107`); иначе партия уходит в
 * очередь (`queueSize += batch`). В конце партии обнуляются.
 *
 * `migration.c:78–115`.
 */
private fun createMigrants() {
    cityData.migration.immigratedToday = 0
    cityData.migration.emigratedToday = 0
    cityData.migration.refusedImmigrantsToday = 0

    if (cityData.migration.immigrationAmountPerBatch > 0) {
        if (cityData.migration.immigrationAmountPerBatch >= 4) {
            createImmigrants(cityData.migration.immigrationAmountPerBatch)
        } else if (cityData.migration.immigrationAmountPerBatch
            + cityData.migration.immigrationQueueSize >= 4
        ) {
            createImmigrants(
                cityData.migration.immigrationAmountPerBatch
                    + cityData.migration.immigrationQueueSize
            )
            cityData.migration.immigrationQueueSize = 0
        } else {
            // В очередь на следующий раунд (C-комментарий: queue them for next round)
            cityData.migration.immigrationQueueSize += cityData.migration.immigrationAmountPerBatch
        }
    }
    if (cityData.migration.emigrationAmountPerBatch > 0) {
        if (cityData.migration.emigrationAmountPerBatch >= 4) {
            createEmigrants(cityData.migration.emigrationAmountPerBatch)
        } else if (cityData.migration.emigrationAmountPerBatch
            + cityData.migration.emigrationQueueSize >= 4
        ) {
            createEmigrants(
                cityData.migration.emigrationAmountPerBatch
                    + cityData.migration.emigrationQueueSize
            )
            cityData.migration.emigrationQueueSize = 0
            if (cityData.migration.emigrationMessageShown == 0) {
                cityData.migration.emigrationMessageShown = 1
                cityMessagePost(1, MESSAGE_EMIGRATION, 0, 0)
            }
        } else {
            // В очередь на следующий раунд (C-комментарий: queue them for next round)
            cityData.migration.emigrationQueueSize += cityData.migration.emigrationAmountPerBatch
        }
    }
    cityData.migration.immigrationAmountPerBatch = 0
    cityData.migration.emigrationAmountPerBatch = 0
}

/**
 * Годовое обновление миграции (`city_migration_update`).
 *
 * Последовательный вызов [updateStatus] (статус и партии) и [createMigrants]
 * (создание фигур по партиям и очередям) (`migration.c:117–121`; вызывается
 * из [com.bsl90.exp.julius.building.housePopulationUpdateMigration]).
 *
 * `migration.c:117–121`.
 */
fun cityMigrationUpdate() {
    updateStatus()
    createMigrants()
}

/**
 * Определяет причину отсутствия иммиграции
 * (`city_migration_determine_no_immigration_cause`).
 *
 * Remapping `cityData.sentiment.lowMoodCause` →
 * `cityData.migration.noImmigrationCause` (C-quirk: switch с числовыми
 * значениями 0–5 — поля `city_data` хранят `int32_t`, case-метки через
 * [LowMoodCause].value): NO_FOOD → 2 (`NO_IMMIGRATION_NO_FOOD`), NO_JOBS → 1
 * (`NO_IMMIGRATION_NO_JOBS`), HIGH_TAXES → 3 (`NO_IMMIGRATION_HIGH_TAXES`),
 * LOW_WAGES → 0 (`NO_IMMIGRATION_LOW_WAGES`), MANY_TENTS → 4
 * (`NO_IMMIGRATION_MANY_TENTS`), иначе 5 (`NO_IMMIGRATION_LOW_MOOD`).
 *
 * `migration.c:123–145`.
 */
fun cityMigrationDetermineNoImmigrationCause() {
    cityData.migration.noImmigrationCause = when (cityData.sentiment.lowMoodCause) {
        LowMoodCause.NO_FOOD.value -> 2 // NO_IMMIGRATION_NO_FOOD
        LowMoodCause.NO_JOBS.value -> 1 // NO_IMMIGRATION_NO_JOBS
        LowMoodCause.HIGH_TAXES.value -> 3 // NO_IMMIGRATION_HIGH_TAXES
        LowMoodCause.LOW_WAGES.value -> 0 // NO_IMMIGRATION_LOW_WAGES
        LowMoodCause.MANY_TENTS.value -> 4 // NO_IMMIGRATION_MANY_TENTS
        else -> 5 // NO_IMMIGRATION_LOW_MOOD
    }
}

/**
 * Причина отсутствия иммиграции (`city_migration_no_immigration_cause`).
 *
 * @return Значение `cityData.migration.noImmigrationCause`
 *
 * `migration.c:147–150`.
 */
fun cityMigrationNoImmigrationCause(): Int = cityData.migration.noImmigrationCause

/**
 * Нет ли места для иммигрантов (`city_migration_no_room_for_immigrants`).
 *
 * C-выражение `refused_immigrants_today || room_in_houses <= 0` — `int` 0/1;
 * порт возвращает `Int` (0/1) через `if`, не `Boolean` (C-quirk).
 *
 * @return 1, если сегодня отказывали иммигрантам или в домах нет мест,
 *   иначе 0
 *
 * `migration.c:152–155`.
 */
fun cityMigrationNoRoomForImmigrants(): Int {
    return if (cityData.migration.refusedImmigrantsToday != 0 ||
        cityData.population.roomInHouses <= 0
    ) {
        1
    } else {
        0
    }
}

/**
 * Процент миграции (`city_migration_percentage`).
 *
 * @return Значение `cityData.migration.percentage`
 *
 * `migration.c:157–160`.
 */
fun cityMigrationPercentage(): Int = cityData.migration.percentage

/**
 * Новоприбывшие (`city_migration_newcomers`).
 *
 * @return Значение `cityData.migration.newcomers`
 *
 * `migration.c:162–165`.
 */
fun cityMigrationNewcomers(): Int = cityData.migration.newcomers

/**
 * Сбрасывает новоприбывших (`city_migration_reset_newcomers`).
 *
 * `migration.c:167–170`.
 */
fun cityMigrationResetNewcomers() {
    cityData.migration.newcomers = 0
}