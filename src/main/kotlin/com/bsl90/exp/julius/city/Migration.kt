package com.bsl90.exp.julius.city

/**
 * Миграция города — файл-заглушка модуля `city/migration.c`
 * (+ `city/migration.h`). Первый файл пакета `city`, отвечающий за миграцию.
 *
 * Один C-модуль — один Kotlin-файл: при переносе `city/migration.c` этот файл
 * дополняется реальными функциями на месте.
 */

/**
 * Годовое обновление миграции (`city_migration_update`) — **заглушка**.
 *
 * Точный перенос: `city/migration.c:117` вызывает `update_status()` (определяет
 * статус миграции по настроению города) и `create_migrants()` (создаёт
 * иммигрантов и эмигрантов) (`void city_migration_update(void)` из
 * `city/migration.h:4`; вызывается из
 * [com.bsl90.exp.julius.building.housePopulationUpdateMigration]).
 *
 * Заглушка: реализация `city/migration.c` ещё не перенесена; no-op.
 * Последствие: годовой миграционный цикл не обновляет статус миграции и не
 * создаёт иммигрантов/эмигрантов.
 */
fun cityMigrationUpdate() {
    // Заглушка: city/migration.c вызывает update_status() и create_migrants().
}