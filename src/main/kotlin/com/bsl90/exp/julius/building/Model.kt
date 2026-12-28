package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.core.NOT_LOCALIZED
import com.bsl90.exp.julius.core.ioReadFileIntoBuffer
import com.bsl90.exp.julius.core.logError
import com.bsl90.exp.julius.core.logInfo
import com.bsl90.exp.julius.core.stringLength
import com.bsl90.exp.julius.core.stringToInt

/**
 * Модели зданий и домов — порт `building/model.c` + `building/model.h`.
 *
 * Статистические модели: [ModelBuilding] (стоимость, желательность,
 * работники) и [ModelHouse] (требования и параметры эволюции дома),
 * загрузка из игрового файла `c3_model.txt` ([ModelRegistry.modelLoad] —
 * парсинг байтового буфера с маркерами `ALL BUILDINGS`/`ALL HOUSES`) и
 * реестр доступа ([ModelRegistry.modelGetBuilding],
 * [ModelRegistry.modelGetHouse]).
 *
 * Последствия заглушек зависимостей (D10):
 * - [ioReadFileIntoBuffer] — **заглушка** (всегда 0, «файл не найден») →
 *   [ModelRegistry.modelLoad] всегда завершается на ветке «файл не найден»
 *   и возвращает 0; массивы моделей остаются нулевыми;
 * - [ModelRegistry.modelGetBuilding]/[ModelRegistry.modelGetHouse] → нулевые
 *   модели — наблюдаемое поведение потребителей (`Construction.kt`,
 *   `HouseEvolution.kt`, `HousePopulation.kt` и др.) не меняется;
 * - [logInfo]/[logError] — no-op → диагностика загрузки отсутствует;
 * - реальная загрузка заработает после порта `core/io.c` (и наличия
 *   `c3_model.txt` в игровых данных).
 */

/** Размер временного буфера чтения `c3_model.txt` (`model.c:10`). */
const val TMP_BUFFER_SIZE = 100000

/** Число моделей зданий (`model.c:12`). */
const val NUM_BUILDINGS = 130

/** Число моделей домов (`model.c:13`). */
const val NUM_HOUSES = 20

/**
 * Модель здания — порт структуры `model_building` (`building/model.h:14–21`).
 *
 * Все поля — `var` с нулевым дефолтом (C-статик с нулевой инициализацией;
 * [ModelRegistry.modelLoad] пишет в поля на месте).
 *
 * Внимание: `copy()` у `data class` из массива [ModelRegistry] — ловушка:
 * копия отвязывается от массива.
 */
data class ModelBuilding(
    /** int cost — стоимость структуры или одного тайла структуры (для стен) (`model.h:15`). */
    var cost: Int = 0,

    /** int desirability_value — начальное значение желательности (`model.h:16`). */
    var desirabilityValue: Int = 0,

    /** int desirability_step — шаг желательности (в тайлах) (`model.h:17`). */
    var desirabilityStep: Int = 0,

    /** int desirability_step_size — размер шага желательности (`model.h:18`). */
    var desirabilityStepSize: Int = 0,

    /** int desirability_range — максимальный радиус желательности (`model.h:19`). */
    var desirabilityRange: Int = 0,

    /** int laborers — число работников здания (`model.h:20`). */
    var laborers: Int = 0,
)

/**
 * Модель дома — порт структуры `model_house` (`building/model.h:26–45`).
 *
 * Все поля — `var` с нулевым дефолтом (C-статик с нулевой инициализацией;
 * [ModelRegistry.modelLoad] пишет в поля на месте).
 *
 * Внимание: `copy()` у `data class` из массива [ModelRegistry] — ловушка:
 * копия отвязывается от массива.
 */
data class ModelHouse(
    /** int devolve_desirability — желательность, при которой дом деградирует (`model.h:27`). */
    var devolveDesirability: Int = 0,

    /** int evolve_desirability — желательность, при которой дом эволюционирует (`model.h:28`). */
    var evolveDesirability: Int = 0,

    /** int entertainment — требуемые очки развлечений (`model.h:29`). */
    var entertainment: Int = 0,

    /** int water — требуемая вода: 1 = колодец, 2 = фонтан (`model.h:30`). */
    var water: Int = 0,

    /** int religion — требуемое число богов (`model.h:31`). */
    var religion: Int = 0,

    /** int education — требуемое образование: 1 = школа или библиотека, 2 = школа и библиотека, 3 = школа, библиотека и академия (`model.h:32–33`). */
    var education: Int = 0,

    /** int barber — требуется парикмахерская (boolean) (`model.h:34`). */
    var barber: Int = 0,

    /** int bathhouse — требуется баня (boolean) (`model.h:35`). */
    var bathhouse: Int = 0,

    /** int health — требуемое здоровье: 1 = врач или госпиталь, 2 = врач и госпиталь (`model.h:36`). */
    var health: Int = 0,

    /** int food_types — требуемое число видов еды (`model.h:37`). */
    var foodTypes: Int = 0,

    /** int pottery — требуемая керамика (`model.h:38`). */
    var pottery: Int = 0,

    /** int oil — требуемое масло (`model.h:39`). */
    var oil: Int = 0,

    /** int furniture — требуемая мебель (`model.h:40`). */
    var furniture: Int = 0,

    /** int wine — требуемые сорта вина: 1 = любое вино, 2 = два сорта вина (`model.h:41`). */
    var wine: Int = 0,

    /** int prosperity — вклад в процветание (`model.h:42`). */
    var prosperity: Int = 0,

    /** int max_people — максимум жителей на тайл (средняя инсула и ниже) или на дом (большая инсула и выше) (`model.h:43`). */
    var maxPeople: Int = 0,

    /** int tax_multiplier — множитель ставки налога (`model.h:44`). */
    var taxMultiplier: Int = 0,
)

/**
 * Байтовый маркер «ALL BUILDINGS\0» (`model.c:15`) — начало секции зданий
 * в `c3_model.txt`.
 */
private val ALL_BUILDINGS = "ALL BUILDINGS\u0000".toByteArray()

/**
 * Байтовый маркер «ALL HOUSES\0» (`model.c:16`) — начало секции домов
 * в `c3_model.txt`.
 */
private val ALL_HOUSES = "ALL HOUSES\u0000".toByteArray()

/**
 * Побайтовое сравнение `len` байтов (`strings_equal`, `model.c:21–29`).
 *
 * @param buffer Буфер (стог)
 * @param a Смещение в [buffer] — начало подстроки
 * @param b Игла (маркер)
 * @param len Число байтов для сравнения
 * @return true, если все байты равны
 */
private fun stringsEqual(buffer: ByteArray, a: Int, b: ByteArray, len: Int): Boolean {
    for (i in 0 until len) {
        if (buffer[a + i] != b[i]) {
            return false
        }
    }
    return true
}

/**
 * Поиск байтового маркера в буфере (`index_of_string`, `model.c:31–40`).
 *
 * C-особенность: возвращает **1-based** позицию (0 — не найден), поэтому
 * вызывающий код сдвигает указатель на возвращённое значение: при 0
 * указатель остаётся на месте.
 *
 * @param haystack Буфер (стог)
 * @param needle Игла (маркер)
 * @param haystackLength Число байтов стога для поиска
 * @return 1-based позиция первого вхождения или 0 (не найдено)
 */
private fun indexOfString(haystack: ByteArray, needle: ByteArray, haystackLength: Int): Int {
    val needleLength = stringLength(needle, 0)
    for (i in 0 until haystackLength) {
        if (haystack[i] == needle[0] && stringsEqual(haystack, i, needle, needleLength)) {
            return i + 1
        }
    }
    return 0
}

/**
 * Поиск одного байта в буфере (`index_of`, `model.c:42–50`).
 *
 * C-особенность: возвращает **1-based** позицию (0 — не найден), поэтому
 * вызывающий код сдвигает указатель на возвращённое значение: при 0
 * указатель остаётся на месте.
 *
 * @param haystack Буфер (стог)
 * @param needle Искомый байт (код, как в C — `uint8_t`)
 * @param haystackLength Число байтов стога для поиска
 * @return 1-based позиция первого вхождения или 0 (не найдено)
 */
private fun indexOf(haystack: ByteArray, needle: Int, haystackLength: Int): Int {
    for (i in 0 until haystackLength) {
        if (haystack[i] == needle.toByte()) {
            return i + 1
        }
    }
    return 0
}

/**
 * Пропуск нецифровых байтов (`skip_non_digits`, `model.c:52–65`).
 *
 * Останавливается на цифре или знаке `-`; safeguard 1000 итераций (без
 * исключения, как в C).
 *
 * @param buffer Буфер
 * @param ptr Начальная позиция
 * @return Позиция первого цифрового байта или знака `-`
 */
private fun skipNonDigits(buffer: ByteArray, ptr: Int): Int {
    var safeguard = 0
    var p = ptr
    while (true) {
        safeguard++
        if (safeguard >= 1000) {
            break
        }
        if ((buffer[p] >= '0'.code.toByte() && buffer[p] <= '9'.code.toByte()) || buffer[p] == '-'.code.toByte()) {
            break
        }
        p++
    }
    return p
}

/**
 * Чтение одного значения (`get_value`, `model.c:67–73`).
 *
 * Пропускает нецифровые байты ([skipNonDigits]), читает целое
 * ([stringToInt]), сдвигает позицию на 1 байт вперёд от найденной запятой
 * ([indexOf] — 1-based; при отсутствии запятой позиция не сдвигается —
 * C-особенность `ptr += index_of(...)`).
 *
 * @param buffer Буфер
 * @param ptr Начальная позиция
 * @param endPtr Конечная позиция (для длины хвоста)
 * @return Пара (значение, новая позиция)
 */
private fun getValue(buffer: ByteArray, ptr: Int, endPtr: Int): Pair<Int, Int> {
    var p = skipNonDigits(buffer, ptr)
    val value = stringToInt(buffer, p)
    p += indexOf(buffer, ','.code, endPtr - p)
    return Pair(value, p)
}

/**
 * Реестр моделей зданий и домов — порт `static model_building buildings[]` /
 * `static model_house houses[]` и публичного API `building/model.h:51–65`.
 */
object ModelRegistry {

    /** static model_building buildings[NUM_BUILDINGS] (`model.c:18`). */
    private val buildings = Array(NUM_BUILDINGS) { ModelBuilding() }

    /** static model_house houses[NUM_HOUSES] (`model.c:19`). */
    private val houses = Array(NUM_HOUSES) { ModelHouse() }

    /**
     * Загружает модели из файла `c3_model.txt` (`model_load`,
     * `model.c:75–155`).
     *
     * Точный перенос: буфер `ByteArray(TMP_BUFFER_SIZE)` (нулевой дефолт
     * Kotlin эквивалентен malloc + memset; `free` не нужен) →
     * [ioReadFileIntoBuffer] → подсчёт `{`-скобок после маркера
     * `ALL BUILDINGS` (guard 200, сверка с 150) → цикл 130 зданий (8
     * значений, два пропуска `dummy`) → маркер `ALL HOUSES` → цикл 20 домов
     * (20 значений, три пропуска `dummy`).
     *
     * C-особенности: длина поиска `{` — `filesize` (не остаток буфера,
     * `model.c:96,113,128`); позиция после [indexOfString] — 1-based
     * (указатель встаёт на байт после первого байта маркера).
     *
     * Последствие заглушки [ioReadFileIntoBuffer] (всегда 0): загрузка
     * всегда завершается на ветке «файл не найден» и возвращает 0; массивы
     * остаются нулевыми. Ветка «No memory for model» (`model.c:78–81`) не
     * переносится: `ByteArray` не может не выделиться.
     *
     * @return 1 при успехе, 0 при ошибке
     */
    fun modelLoad(): Int {
        val buffer = ByteArray(TMP_BUFFER_SIZE)
        val filesize = ioReadFileIntoBuffer("c3_model.txt", NOT_LOCALIZED, buffer, TMP_BUFFER_SIZE)
        if (filesize == 0) {
            logError("No c3_model.txt file", null, 0)
            return 0
        }

        var numLines = 0
        var guard = 200
        var braceIndex: Int
        var ptr = indexOfString(buffer, ALL_BUILDINGS, filesize)
        do {
            guard--
            braceIndex = indexOf(buffer, '{'.code, filesize)
            if (braceIndex != 0) {
                ptr += braceIndex
                numLines++
            }
        } while (braceIndex != 0 && guard > 0)

        if (numLines != NUM_BUILDINGS + NUM_HOUSES) {
            logError("Model has incorrect no of lines ", null, numLines + 1)
            return 0
        }

        ptr = indexOfString(buffer, ALL_BUILDINGS, filesize)
        val endPtr = filesize
        for (i in 0 until NUM_BUILDINGS) {
            ptr += indexOf(buffer, '{'.code, filesize)

            ptr = getValue(buffer, ptr, endPtr).also { buildings[i].cost = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).also { buildings[i].desirabilityValue = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).also { buildings[i].desirabilityStep = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).also { buildings[i].desirabilityStepSize = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).also { buildings[i].desirabilityRange = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).also { buildings[i].laborers = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).second
            ptr = getValue(buffer, ptr, endPtr).second
        }

        ptr = indexOfString(buffer, ALL_HOUSES, filesize)

        for (i in 0 until NUM_HOUSES) {
            ptr += indexOf(buffer, '{'.code, filesize)

            ptr = getValue(buffer, ptr, endPtr).also { houses[i].devolveDesirability = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).also { houses[i].evolveDesirability = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).also { houses[i].entertainment = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).also { houses[i].water = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).also { houses[i].religion = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).also { houses[i].education = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).second
            ptr = getValue(buffer, ptr, endPtr).also { houses[i].barber = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).also { houses[i].bathhouse = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).also { houses[i].health = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).also { houses[i].foodTypes = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).also { houses[i].pottery = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).also { houses[i].oil = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).also { houses[i].furniture = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).also { houses[i].wine = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).second
            ptr = getValue(buffer, ptr, endPtr).second
            ptr = getValue(buffer, ptr, endPtr).also { houses[i].prosperity = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).also { houses[i].maxPeople = it.first }.second
            ptr = getValue(buffer, ptr, endPtr).also { houses[i].taxMultiplier = it.first }.second
        }

        logInfo("Model loaded", null, 0)
        return 1
    }

    /**
     * Модель здания по типу (`model_get_building`, `model.c:157–160`).
     *
     * Точный перенос: C возвращает `&buildings[type]` — ссылку на элемент
     * статического массива без проверки границ. Проверка границ не
     * добавляется: при значении вне диапазона Kotlin выбросит
     * `IndexOutOfBoundsException` вместо C-неопределённого поведения
     * (вызывающий код передаёт `type.value` в диапазоне 0..129).
     *
     * @param type Тип здания
     * @return Модель здания (та же ссылка, что и в C, не копия)
     */
    fun modelGetBuilding(type: BuildingType): ModelBuilding = buildings[type.value]

    /**
     * Модель дома по его уровню (`model_get_house`, `model.c:162–165`).
     *
     * Точный перенос: C возвращает `&houses[level]` — ссылку на элемент
     * статического массива без проверки границ. Проверка границ не
     * добавляется: при значении вне диапазона Kotlin выбросит
     * `IndexOutOfBoundsException` вместо C-неопределённого поведения
     * (вызывающий код передаёт уровень 0..19).
     *
     * @param level Уровень дома (`house_level`, 0..19)
     * @return Модель дома (та же ссылка, что и в C, не копия)
     */
    fun modelGetHouse(level: Int): ModelHouse = houses[level]
}