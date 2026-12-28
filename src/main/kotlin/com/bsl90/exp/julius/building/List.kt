package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.core.Buffer

/**
 * Временные списки зданий для обработки по тику — полный порт
 * `building/list.c` (+ `building/list.h`).
 *
 * Три независимых списка id зданий: малый (`building_list_small_*`,
 * `building/list.c:25–46`), большой (`building_list_large_*`,
 * `building/list.c:48–71`) и список горящих (`building_list_burning_*`,
 * `building/list.c:73–96`), плюс сериализация состояния всех трёх списков
 * (`building_list_save_state` / `building_list_load_state`,
 * `building/list.c:98–126`).
 *
 * Ключевая особенность модуля — разная политика переполнения у списков:
 * малый и горящий клампят размер на `MAX − 1` (последняя запись
 * перезаписывается следующим добавлением), большой молча отбрасывает
 * добавление при полном массиве.
 */

/** Максимальное число записей малого списка (`MAX_SMALL` из `building/list.c:5`). */
private const val MAX_SMALL = 500

/** Максимальное число записей большого списка (`MAX_LARGE` из `building/list.c:6`). */
private const val MAX_LARGE = 2000

/** Максимальное число записей списка горящих (`MAX_BURNING` из `building/list.c:7`). */
private const val MAX_BURNING = 500

/**
 * Состояние малого списка — порт
 * `struct { int size; int items[MAX_SMALL]; } small` из `building/list.c:10–13`.
 */
private object BuildingSmallList {

    /** int size — текущее число записей в списке. */
    var size: Int = 0

    /** int items[MAX_SMALL] — массив id зданий. */
    val items: IntArray = IntArray(MAX_SMALL)
}

/**
 * Очищает малый список зданий (`building_list_small_clear`).
 *
 * Точный перенос: `building/list.c:25–28` ставит только `size = 0`;
 * массив записей не обнуляется — значимы элементы до размера.
 */
fun buildingListSmallClear() {
    BuildingSmallList.size = 0
}

/**
 * Добавляет здание в малый список (`building_list_small_add`).
 *
 * Точный перенос: `building/list.c:30–36` пишет id в позицию `size` и
 * увеличивает размер, затем если `size >= MAX_SMALL` — клампит размер на
 * `MAX_SMALL − 1` (499). Следующее добавление перезаписывает последнюю
 * запись — «странная» политика C сохранена дословно (D6).
 *
 * @param buildingId Id здания
 */
fun buildingListSmallAdd(buildingId: Int) {
    BuildingSmallList.items[BuildingSmallList.size++] = buildingId
    if (BuildingSmallList.size >= MAX_SMALL) {
        BuildingSmallList.size = MAX_SMALL - 1
    }
}

/**
 * Число зданий в малом списке (`building_list_small_size`).
 *
 * @return Размер списка
 */
fun buildingListSmallSize(): Int = BuildingSmallList.size

/**
 * Записи малого списка (`building_list_small_items`).
 *
 * Точный перенос: `building/list.c:43–46` возвращает указатель на массив
 * записей; значимы элементы `0 until buildingListSmallSize()`.
 *
 * @return Массив id зданий
 */
fun buildingListSmallItems(): IntArray = BuildingSmallList.items

/**
 * Состояние большого списка — порт
 * `struct { int size; int items[MAX_LARGE]; } large` из `building/list.c:14–17`.
 */
private object BuildingLargeList {

    /** int size — текущее число записей в списке. */
    var size: Int = 0

    /** int items[MAX_LARGE] — массив id зданий. */
    val items: IntArray = IntArray(MAX_LARGE)
}

/**
 * Очищает большой список зданий (`building_list_large_clear`).
 *
 * Точный перенос: `building/list.c:48` ставит `data.large.size = 0` и, если
 * [clearEntries] отлично от нуля, обнуляет весь массив записей
 * (`memset(items, 0, MAX_LARGE * sizeof(int))`).
 *
 * @param clearEntries Очищать ли значения записей (ненулевое — да)
 */
fun buildingListLargeClear(clearEntries: Int) {
    BuildingLargeList.size = 0
    if (clearEntries != 0) {
        BuildingLargeList.items.fill(0)
    }
}

/**
 * Добавляет здание в большой список (`building_list_large_add`).
 *
 * Точный перенос: `building/list.c:56` добавляет id, если список не полон
 * (`size < MAX_LARGE`); переполнение молча отбрасывается.
 *
 * @param buildingId Id здания
 */
fun buildingListLargeAdd(buildingId: Int) {
    if (BuildingLargeList.size < MAX_LARGE) {
        BuildingLargeList.items[BuildingLargeList.size++] = buildingId
    }
}

/**
 * Число зданий в большом списке (`building_list_large_size`).
 *
 * @return Размер списка
 */
fun buildingListLargeSize(): Int = BuildingLargeList.size

/**
 * Записи большого списка (`building_list_large_items`).
 *
 * Точный перенос: `building/list.c:68` возвращает указатель на массив записей;
 * значимы элементы `0 until buildingListLargeSize()`.
 *
 * @return Массив id зданий
 */
fun buildingListLargeItems(): IntArray = BuildingLargeList.items

/**
 * Состояние списка горящих зданий — порт
 * `struct { int size; int items[MAX_BURNING]; int total; } burning` из
 * `building/list.c:18–22`.
 */
private object BuildingBurningList {

    /** int size — текущее число записей в списке. */
    var size: Int = 0

    /** int items[MAX_BURNING] — массив id горящих зданий. */
    val items: IntArray = IntArray(MAX_BURNING)

    /** int total — счётчик всех добавлений (не записей в массиве). */
    var total: Int = 0
}

/**
 * Очищает список горящих зданий (`building_list_burning_clear`).
 *
 * Точный перенос: `building/list.c:73–77` обнуляет и `size`, и `total`;
 * массив записей не обнуляется.
 */
fun buildingListBurningClear() {
    BuildingBurningList.size = 0
    BuildingBurningList.total = 0
}

/**
 * Добавляет здание в список горящих (`building_list_burning_add`).
 *
 * Точный перенос: `building/list.c:79–86` увеличивает `total` **до** записи —
 * всегда, даже когда размер уже клампится (`total` — счётчик всех добавлений,
 * а не записей в массиве). Затем как у малого списка: запись в позицию
 * `size` с клампом на `MAX_BURNING − 1` (499) при переполнении.
 *
 * @param buildingId Id здания
 */
fun buildingListBurningAdd(buildingId: Int) {
    BuildingBurningList.total++
    BuildingBurningList.items[BuildingBurningList.size++] = buildingId
    if (BuildingBurningList.size >= MAX_BURNING) {
        BuildingBurningList.size = MAX_BURNING - 1
    }
}

/**
 * Число зданий в списке горящих (`building_list_burning_size`).
 *
 * @return Размер списка
 */
fun buildingListBurningSize(): Int = BuildingBurningList.size

/**
 * Записи списка горящих зданий (`building_list_burning_items`).
 *
 * Точный перенос: `building/list.c:93–96` возвращает указатель на массив
 * записей; значимы элементы `0 until buildingListBurningSize()`.
 *
 * @return Массив id зданий
 */
fun buildingListBurningItems(): IntArray = BuildingBurningList.items

/**
 * Сохраняет состояние всех трёх списков (`building_list_save_state`).
 *
 * Точный перенос: `building/list.c:98–111` пишет **все** ячейки массивов
 * (500 i16 малого, 2000 i16 большого, 500 i16 горящих) независимо от текущих
 * размеров, затем два i32 в буфер [burningTotals] — сначала `total`, потом
 * `size` списка горящих.
 *
 * **Заглушка (частично):** методы [Buffer] — заглушки до порта
 * `core/buffer.c` (запись no-op), поэтому побайтовая совместимость сейва не
 * достигается, пока буфер не реализован.
 *
 * @param small Буфер малого списка
 * @param large Буфер большого списка
 * @param burning Буфер списка горящих
 * @param burningTotals Буфер `total` и `size` списка горящих
 */
fun buildingListSaveState(small: Buffer, large: Buffer, burning: Buffer, burningTotals: Buffer) {
    for (i in 0 until MAX_SMALL) {
        small.writeI16(BuildingSmallList.items[i])
    }
    for (i in 0 until MAX_LARGE) {
        large.writeI16(BuildingLargeList.items[i])
    }
    for (i in 0 until MAX_BURNING) {
        burning.writeI16(BuildingBurningList.items[i])
    }
    burningTotals.writeI32(BuildingBurningList.total)
    burningTotals.writeI32(BuildingBurningList.size)
}

/**
 * Загружает состояние всех трёх списков (`building_list_load_state`).
 *
 * Точный перенос: `building/list.c:113–126` — зеркало
 * [buildingListSaveState]: `MAX_SMALL` значений малого из [small] (i16),
 * `MAX_LARGE` большого из [large] (i16), `MAX_BURNING` горящих из [burning]
 * (i16), затем из [burningTotals] (i32) — сначала `total`, потом `size`
 * списка горящих.
 *
 * **Заглушка (частично):** методы [Buffer] — заглушки до порта
 * `core/buffer.c` (чтение возвращает 0), поэтому при загрузке из
 * буферов-заглушек все массивы заполняются нулями, `total` и `size` равны 0.
 *
 * @param small Буфер малого списка
 * @param large Буфер большого списка
 * @param burning Буфер списка горящих
 * @param burningTotals Буфер `total` и `size` списка горящих
 */
fun buildingListLoadState(small: Buffer, large: Buffer, burning: Buffer, burningTotals: Buffer) {
    for (i in 0 until MAX_SMALL) {
        BuildingSmallList.items[i] = small.readI16()
    }
    for (i in 0 until MAX_LARGE) {
        BuildingLargeList.items[i] = large.readI16()
    }
    for (i in 0 until MAX_BURNING) {
        BuildingBurningList.items[i] = burning.readI16()
    }
    BuildingBurningList.total = burningTotals.readI32()
    BuildingBurningList.size = burningTotals.readI32()
}