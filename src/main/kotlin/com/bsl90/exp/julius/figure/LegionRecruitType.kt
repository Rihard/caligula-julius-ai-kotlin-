package com.bsl90.exp.julius.figure

/**
 * Тип рекрута легиона — порт enum из `figure/formation.h`.
 *
 * Числовые значения совпадают с C-перечислением.
 */
enum class LegionRecruitType(val value: Int) {
    /** LEGION_RECRUIT_NONE = 0 */
    NONE(0),

    /** LEGION_RECRUIT_MOUNTED = 1 */
    MOUNTED(1),

    /** LEGION_RECRUIT_JAVELIN = 2 */
    JAVELIN(2),

    /** LEGION_RECRUIT_LEGIONARY = 3 */
    LEGIONARY(3),
}