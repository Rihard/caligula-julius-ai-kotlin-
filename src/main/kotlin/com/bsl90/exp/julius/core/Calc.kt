package com.bsl90.exp.julius.core

/**
 * Вычислительные функции — порт C-модуля `core/calc.c` + `core/calc.h`.
 *
 * Чистая арифметика и сравнения без состояния: процентные поправки,
 * расстояния (включая штраф за разницу расстояний до входа), общее
 * направление по восьми сторонам, направления стрелка и ракеты, зажим
 * значения в диапазон.
 *
 * C-потребители (~78 файлов в `building/`, `city/`, `figure/`,
 * `figuretype/`, `window/`, `platform/`, `map/`, `empire/`, `game/`,
 * `graphics/`, `input/`, `scenario/`, `widget/`) — справочно, в этом
 * порту не меняются. Kotlin-потребители (~23 файла в `building/` и
 * `city/`) зовут функции с теми же сигнатурами.
 *
 * Отклонение от [`module-conventions.md`]: `calcPercentage` остаётся членом
 * `object Calc` (антипаттерн «object как неймспейс» осознанно сохранён —
 * ~11 Kotlin-файлов зовут `Calc.calcPercentage(...)`; правило «каждая таска
 * затрагивает не более одного файла» не допускает правки потребителей;
 * прецедент `porting-060`, D1). Остальные функции — top-level `fun` в
 * порядке `.c`.
 *
 * Единственная зависимость — [DirectionType] (`core/Direction.kt`, порт
 * `direction_type` из `core/direction.h`).
 */

/**
 * Процентные вычисления — член `object Calc` сохранён ради совместимости
 * вызовов `Calc.calcPercentage(...)` у ~11 Kotlin-потребителей (см. KDoc
 * файла-заголовка).
 */
object Calc {
    /**
     * Вычисляет, какой процент `value` от `total` (`calc_percentage`).
     *
     * Точный перенос `core/calc.c:8–16`: при `total == 0` возвращается 0
     * (защита от деления на ноль — C-quirk: вызывающий код полагается на
     * ноль, а не на ошибку). Умножение `100 * value` до деления перенесено
     * как есть; переполнение `Int` при больших `value` не эмулируется
     * отдельно — правило «`Int` везде» (`type-mapping.md`).
     *
     * @param value Значение
     * @param total Общее количество
     * @return `100 * value / total`; при `total == 0` — 0
     */
    fun calcPercentage(value: Int, total: Int): Int {
        if (total != 0) {
            val valueTimes100 = 100 * value
            return valueTimes100 / total
        } else {
            return 0
        }
    }
}

/**
 * Поправляет значение на процент (`calc_adjust_with_percentage`).
 *
 * Точный перенос `core/calc.c:3–6`: `percentage * value / 100` с
 * целочисленным делением. Используется `city/finance.c` (оценка налогов и
 * месячный сбор, проценты при минусовой казне, дань при прибыли) и
 * портированными потребителями `city/`.
 *
 * @param value Значение
 * @param percentage Процент, пример: 80
 * @return `percentage * value / 100`
 */
fun calcAdjustWithPercentage(value: Int, percentage: Int): Int = percentage * value / 100

/**
 * Модуль разности двух значений (`get_delta`) — порт static-функции
 * `core/calc.c:18–25`.
 *
 * Единственный вызывающий — [calcMaximumDistance]. Приватная, как C-`static`:
 * из других файлов модуля недоступна.
 *
 * @param value1 Первое значение
 * @param value2 Второе значение
 * @return `|value1 − value2|`
 */
private fun getDelta(value1: Int, value2: Int): Int {
    if (value1 <= value2) {
        return value2 - value1
    } else {
        return value1 - value2
    }
}

/**
 * Вычисляет максимальное расстояние между двумя точками (`calc_maximum_distance`).
 *
 * Точный перенос `core/calc.c:27–36`: `max(dx, dy)` через [getDelta] —
 * расстояние по «шахматной» метрике (без диагоналей), как в C.
 *
 * @param x1 Координата X первой точки
 * @param y1 Координата Y первой точки
 * @param x2 Координата X второй точки
 * @param y2 Координата Y второй точки
 * @return `max(dx, dy)`
 */
fun calcMaximumDistance(x1: Int, y1: Int, x2: Int, y2: Int): Int {
    val distanceX = getDelta(x1, x2)
    val distanceY = getDelta(y1, y2)
    if (distanceX >= distanceY) {
        return distanceX
    } else {
        return distanceY
    }
}

/**
 * Вычисляет максимальное расстояние со штрафом за разницу расстояний
 * до входа (`calc_distance_with_penalty`).
 *
 * Точный перенос `core/calc.c:38–51`: штраф `|dist_to_entry1 −
 * dist_to_entry2|` (нулевой при `dist_to_entry1 == -1` — сентинел «нет
 * входа») плюс [calcMaximumDistance].
 *
 * @param x1 Координата X первой точки
 * @param y1 Координата Y первой точки
 * @param x2 Координата X второй точки
 * @param y2 Координата Y второй точки
 * @param distToEntry1 Расстояние до входа первой точки (`-1` — нет входа, штраф 0)
 * @param distToEntry2 Расстояние до входа второй точки
 * @return Штраф + максимальное расстояние по карте
 */
fun calcDistanceWithPenalty(
    x1: Int,
    y1: Int,
    x2: Int,
    y2: Int,
    distToEntry1: Int,
    distToEntry2: Int,
): Int {
    var penalty: Int
    if (distToEntry1 > distToEntry2) {
        penalty = distToEntry1 - distToEntry2
    } else {
        penalty = distToEntry2 - distToEntry1
    }
    if (distToEntry1 == -1) {
        penalty = 0
    }
    return penalty + calcMaximumDistance(x1, y1, x2, y2)
}

/**
 * Вычисляет общее направление от `(xFrom, yFrom)` к `(xTo, yTo)`
 * (`calc_general_direction`).
 *
 * Точный перенос `core/calc.c:53–79`: девять ветвей сравнений координат;
 * [DirectionType.DIR_8_NONE] при совпадении координат (начало == конец) —
 * в отличие от [calcMissileShooterDirection], где та же вырожденная точка
 * даёт `DIR_0_TOP` (C-quirk, см. его KDoc).
 *
 * @param xFrom Координата X начала
 * @param yFrom Координата Y начала
 * @param xTo Координата X конца
 * @param yTo Координата Y конца
 * @return Направление от начала к концу
 */
fun calcGeneralDirection(xFrom: Int, yFrom: Int, xTo: Int, yTo: Int): DirectionType {
    if (xFrom < xTo) {
        if (yFrom > yTo) {
            return DirectionType.DIR_1_TOP_RIGHT
        } else if (yFrom == yTo) {
            return DirectionType.DIR_2_RIGHT
        } else if (yFrom < yTo) {
            return DirectionType.DIR_3_BOTTOM_RIGHT
        }
    } else if (xFrom == xTo) {
        if (yFrom > yTo) {
            return DirectionType.DIR_0_TOP
        } else if (yFrom < yTo) {
            return DirectionType.DIR_4_BOTTOM
        }
    } else if (xFrom > xTo) {
        if (yFrom > yTo) {
            return DirectionType.DIR_7_TOP_LEFT
        } else if (yFrom == yTo) {
            return DirectionType.DIR_6_LEFT
        } else if (yFrom < yTo) {
            return DirectionType.DIR_5_BOTTOM_LEFT
        }
    }
    return DirectionType.DIR_8_NONE
}

/**
 * Вычисляет направление для стрелка ракеты от `(xFrom, yFrom)` к
 * `(xTo, yTo)` (`calc_missile_shooter_direction`).
 *
 * Точный перенос `core/calc.c:81–140`: процент [Calc.calcPercentage] от
 * dx/dy со знаком (dx, dy — модули разностей; при dx == dy процент 100) и
 * пороги `400`/`-400`: на каждой четверти экрана выбирается одно из трёх
 * направлений — по оси, диагональ или перпендикуляр к оси.
 *
 * C-quirk (сохранён как есть): при `xFrom == xTo && yFrom == yTo`
 * срабатывает ветка `else` сравнения `yFrom < yTo` и возвращается
 * [DirectionType.DIR_0_TOP], а не `DIR_8_NONE` (в отличие от
 * [calcGeneralDirection]).
 *
 * @param xFrom Координата X начала
 * @param yFrom Координата Y начала
 * @param xTo Координата X конца
 * @param yTo Координата Y конца
 * @return Направление от начала к концу
 */
fun calcMissileShooterDirection(xFrom: Int, yFrom: Int, xTo: Int, yTo: Int): DirectionType {
    val dx = if (xFrom > xTo) xFrom - xTo else xTo - xFrom
    val dy = if (yFrom > yTo) yFrom - yTo else yTo - yFrom
    val percentage: Int
    if (dx > dy) {
        percentage = Calc.calcPercentage(dx, dy)
    } else if (dx == dy) {
        percentage = 100
    } else {
        percentage = -Calc.calcPercentage(dy, dx)
    }
    if (xFrom == xTo) {
        if (yFrom < yTo) {
            return DirectionType.DIR_4_BOTTOM
        } else {
            return DirectionType.DIR_0_TOP
        }
    } else if (xFrom > xTo) {
        if (yFrom == yTo) {
            return DirectionType.DIR_6_LEFT
        } else if (yFrom > yTo) {
            if (percentage >= 400) {
                return DirectionType.DIR_6_LEFT
            } else if (percentage > -400) {
                return DirectionType.DIR_7_TOP_LEFT
            } else {
                return DirectionType.DIR_0_TOP
            }
        } else {
            if (percentage >= 400) {
                return DirectionType.DIR_6_LEFT
            } else if (percentage > -400) {
                return DirectionType.DIR_5_BOTTOM_LEFT
            } else {
                return DirectionType.DIR_4_BOTTOM
            }
        }
    } else { // xFrom < xTo
        if (yFrom == yTo) {
            return DirectionType.DIR_2_RIGHT
        } else if (yFrom > yTo) {
            if (percentage >= 400) {
                return DirectionType.DIR_2_RIGHT
            } else if (percentage > -400) {
                return DirectionType.DIR_1_TOP_RIGHT
            } else {
                return DirectionType.DIR_0_TOP
            }
        } else {
            if (percentage >= 400) {
                return DirectionType.DIR_2_RIGHT
            } else if (percentage > -400) {
                return DirectionType.DIR_3_BOTTOM_RIGHT
            } else {
                return DirectionType.DIR_4_BOTTOM
            }
        }
    }
}

/**
 * Вычисляет направление ракеты от `(xFrom, yFrom)` к `(xTo, yTo)`
 * (`calc_missile_direction`).
 *
 * Точный перенос `core/calc.c:142–217`: тот же процент dx/dy со знаком,
 * что и у [calcMissileShooterDirection], но пороги `200`/`500` (и
 * `-200`/`-500`) и пять значений на четверть экрана. Возвращаемый тип —
 * `Int`, не enum: C-функция возвращает сырое число 0–15 (`calc.h:68`:
 * «number between 0 and 15»); значения не покрываются [DirectionType]
 * (там 0–8 + служебные 9–11).
 *
 * @param xFrom Координата X начала
 * @param yFrom Координата Y начала
 * @param xTo Координата X конца
 * @param yTo Координата Y конца
 * @return Номер направления, число между 0 и 15
 */
fun calcMissileDirection(xFrom: Int, yFrom: Int, xTo: Int, yTo: Int): Int {
    val dx = if (xFrom > xTo) xFrom - xTo else xTo - xFrom
    val dy = if (yFrom > yTo) yFrom - yTo else yTo - yFrom
    val percentage: Int
    if (dx > dy) {
        percentage = Calc.calcPercentage(dx, dy)
    } else if (dx == dy) {
        percentage = 100
    } else {
        percentage = -Calc.calcPercentage(dy, dx)
    }
    if (xFrom == xTo) {
        if (yFrom < yTo) {
            return 8
        } else {
            return 0
        }
    } else if (xFrom > xTo) {
        if (yFrom == yTo) {
            return 12
        } else if (yFrom > yTo) {
            if (percentage >= 500) {
                return 12
            } else if (percentage >= 200) {
                return 13
            } else if (percentage > -200) {
                return 14
            } else if (percentage > -500) {
                return 15
            } else {
                return 0
            }
        } else {
            if (percentage >= 500) {
                return 12
            } else if (percentage >= 200) {
                return 11
            } else if (percentage > -200) {
                return 10
            } else if (percentage > -500) {
                return 9
            } else {
                return 8
            }
        }
    } else { // xFrom < xTo
        if (yFrom == yTo) {
            return 4
        } else if (yFrom > yTo) {
            if (percentage >= 500) {
                return 4
            } else if (percentage >= 200) {
                return 3
            } else if (percentage > -200) {
                return 2
            } else if (percentage > -500) {
                return 1
            } else {
                return 0
            }
        } else {
            if (percentage >= 500) {
                return 4
            } else if (percentage >= 200) {
                return 5
            } else if (percentage > -200) {
                return 6
            } else if (percentage > -500) {
                return 7
            } else {
                return 8
            }
        }
    }
}

/**
 * Зажимает значение в диапазон `[min, max]` включительно (`calc_bound`).
 *
 * Точный перенос `core/calc.c:219–228`: `min` при `value < min`, `max` при
 * `value > max`, иначе `value`. C-типы `int32_t` перенесены как `Int`
 * (правило «`Int` везде», `type-mapping.md`).
 *
 * @param value Значение
 * @param min Нижняя граница диапазона (включительно)
 * @param max Верхняя граница диапазона (включительно)
 * @return Значение, зажатое в `[min, max]`
 */
fun calcBound(value: Int, min: Int, max: Int): Int {
    if (value < min) {
        return min
    } else if (value > max) {
        return max
    } else {
        return value
    }
}