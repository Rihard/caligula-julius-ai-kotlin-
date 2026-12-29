package com.bsl90.exp.julius.city

/**
 * Счётчики фигур города — полный перенос модуля `city/figures.c`
 * (+ `city/figures.h`).
 *
 * Сброс счётчиков с ежемесячным уменьшением длительности нарушения порядка,
 * добавление фигур (животные, атакующие туземцы, враги, имперские солдаты,
 * бунтовщики, солдаты), бунт гладиаторов, геттеры счётчиков, суммарное число
 * вторгшихся врагов и флаг нарушения порядка.
 *
 * Типов и констант в модуле нет: единственное состояние — подструктура
 * `figure` глобала [cityData] ([CityDataFigure], `city/DataPrivate.kt`).
 */

/**
 * Сбрасывает счётчики фигур города (`city_figures_reset`).
 *
 * Обнуляет шесть счётчиков (`enemies`, `rioters`, `attacking_natives`,
 * `animals`, `imperial_soldiers`, `soldiers`). Длительность нарушения
 * порядка `security_breach_duration` НЕ обнуляется, а при значении > 0
 * уменьшается на 1 — поведение C переносится дословно (`figures.c:13–15`).
 */
fun cityFiguresReset() {
    cityData.figure.enemies = 0
    cityData.figure.rioters = 0
    cityData.figure.attackingNatives = 0
    cityData.figure.animals = 0
    cityData.figure.imperialSoldiers = 0
    cityData.figure.soldiers = 0
    if (cityData.figure.securityBreachDuration > 0) {
        cityData.figure.securityBreachDuration--
    }
}

/**
 * Добавляет животное (`city_figures_add_animal`).
 *
 * Увеличивает `city_data.figure.animals` на 1.
 */
fun cityFiguresAddAnimal() {
    cityData.figure.animals++
}

/**
 * Добавляет атакующего туземца (`city_figures_add_attacking_native`).
 *
 * Сначала выставляет длительность нарушения порядка в 10, затем увеличивает
 * счётчик — порядок операций C сохраняется (`figures.c:25–26`).
 */
fun cityFiguresAddAttackingNative() {
    cityData.figure.securityBreachDuration = 10
    cityData.figure.attackingNatives++
}

/**
 * Добавляет врага (`city_figures_add_enemy`).
 *
 * Увеличивает `city_data.figure.enemies` на 1.
 */
fun cityFiguresAddEnemy() {
    cityData.figure.enemies++
}

/**
 * Добавляет имперского солдата (`city_figures_add_imperial_soldier`).
 *
 * Увеличивает `city_data.figure.imperial_soldiers` на 1.
 */
fun cityFiguresAddImperialSoldier() {
    cityData.figure.imperialSoldiers++
}

/**
 * Добавляет бунтовщика (`city_figures_add_rioter`).
 *
 * Увеличивает счётчик бунтовщиков; при атакующем бунтовщике выставляет
 * длительность нарушения порядка в 10 (`figures.c:42–44`).
 *
 * @param isAttacking C `int is_attacking` — флаг атаки: ненулевой —
 *   бунтовщик атакует (нарушение порядка)
 */
fun cityFiguresAddRioter(isAttacking: Int) {
    cityData.figure.rioters++
    if (isAttacking != 0) {
        cityData.figure.securityBreachDuration = 10
    }
}

/**
 * Добавляет солдата (`city_figures_add_soldier`).
 *
 * Увеличивает `city_data.figure.soldiers` на 1.
 */
fun cityFiguresAddSoldier() {
    cityData.figure.soldiers++
}

/**
 * Устраивает бунт гладиаторов (`city_figures_set_gladiator_revolt`).
 *
 * Присваивает `city_data.figure.attacking_natives` значение 10 —
 * присваивание, не инкремент: поведение C переносится дословно
 * (`figures.c:54`).
 */
fun cityFiguresSetGladiatorRevolt() {
    cityData.figure.attackingNatives = 10
}

/**
 * Возвращает число животных (`city_figures_animals`).
 *
 * @return `city_data.figure.animals`
 */
fun cityFiguresAnimals(): Int {
    return cityData.figure.animals
}

/**
 * Возвращает число атакующих туземцев (`city_figures_attacking_natives`).
 *
 * @return `city_data.figure.attacking_natives`
 */
fun cityFiguresAttackingNatives(): Int {
    return cityData.figure.attackingNatives
}

/**
 * Возвращает число имперских солдат (`city_figures_imperial_soldiers`).
 *
 * @return `city_data.figure.imperial_soldiers`
 */
fun cityFiguresImperialSoldiers(): Int {
    return cityData.figure.imperialSoldiers
}

/**
 * Возвращает число врагов (`city_figures_enemies`).
 *
 * @return `city_data.figure.enemies`
 */
fun cityFiguresEnemies(): Int {
    return cityData.figure.enemies
}

/**
 * Возвращает число бунтовщиков (`city_figures_rioters`).
 *
 * @return `city_data.figure.rioters`
 */
fun cityFiguresRioters(): Int {
    return cityData.figure.rioters
}

/**
 * Возвращает число солдат (`city_figures_soldiers`).
 *
 * @return `city_data.figure.soldiers`
 */
fun cityFiguresSoldiers(): Int {
    return cityData.figure.soldiers
}

/**
 * Возвращает суммарное число вторгшихся врагов
 * (`city_figures_total_invading_enemies`).
 *
 * @return сумма `city_data.figure.imperial_soldiers` и
 *   `city_data.figure.enemies`
 */
fun cityFiguresTotalInvadingEnemies(): Int {
    return cityData.figure.imperialSoldiers + cityData.figure.enemies
}

/**
 * Проверяет нарушение порядка (`city_figures_has_security_breach`).
 *
 * @return 1, если `city_data.figure.security_breach_duration` > 0, иначе 0
 */
fun cityFiguresHasSecurityBreach(): Int {
    return if (cityData.figure.securityBreachDuration > 0) 1 else 0
}