package com.bsl90.exp.julius.figuretype

/**
 * Ракеты и взрывы — файл-заглушка модуля `figuretype/missile.c`
 * (+ `figuretype/missile.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `figuretype/missile.c` этот
 * файл дополняется реальными функциями на месте (создание ракет и стрел,
 * облако взрыва, действия фигур).
 */

/**
 * Создаёт облако взрыва (`figure_create_explosion_cloud`) — **заглушка**.
 *
 * Точный перенос: `figuretype/missile.c:31` создаёт 16 фигур `FIGURE_EXPLOSION`
 * в клетке `(x + tile_offset, y + tile_offset)` с разлётом по таблице
 * `CLOUD_DIRECTION`, смещением по `CLOUD_TILE_OFFSETS`/`CLOUD_CC_OFFSETS` для
 * размера [size], скоростью из `CLOUD_SPEED`, и воспроизводит звук взрыва
 * (`void figure_create_explosion_cloud(int x, int y, int size)` из
 * `figuretype/missile.h:6`; вызывается из
 * [com.bsl90.exp.julius.building.buildingDestroyByCollapse]).
 *
 * Заглушка: реализация `figuretype/missile.c` ещё не перенесена.
 * Последствие: облако взрыва не создаётся — визуальный эффект разрушения
 * здания отсутствует.
 *
 * @param x Координата X клетки взрыва
 * @param y Координата Y клетки взрыва
 * @param size Размер взрыва (индекс таблиц смещений)
 */
fun figureCreateExplosionCloud(x: Int, y: Int, size: Int) {
    // Заглушка: figuretype/missile.c создаёт облако взрыва.
}