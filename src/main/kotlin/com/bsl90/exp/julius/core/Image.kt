package com.bsl90.exp.julius.core

/**
 * Изображение — порт структуры `image` из `core/image.h`.
 *
 * ЗАГЛУШКА: оставлены только поля, используемые `buildingAnimationOffset`
 * (`animationSpeedId`, `animationCanReverse`, `numAnimationSprites`);
 * полный набор полей C-структуры будет добавлен при переносе модуля image.
 */
data class Image(
    /** int animation_speed_id — идентификатор скорости анимации. */
    val animationSpeedId: Int = 0,

    /** int animation_can_reverse — может ли анимация идти в обратную сторону. */
    val animationCanReverse: Int = 0,

    /** int num_animation_sprites — число кадров анимации. */
    val numAnimationSprites: Int = 0,
)


/**
 * Менеджер изображений — порт `image_get` из `core/image.h`.
 *
 * ЗАГЛУШКА: возвращает изображение с нулевыми параметрами анимации для
 * любого идентификатора; настоящий загрузчик изображений будет добавлен
 * при переносе модуля image.
 */
object ImageManager {

    /** const image *image_get(int id) */
    fun imageGet(id: Int): Image = Image()
}

/**
 * Базовый image id группы (`image_group`) — **заглушка**.
 *
 * Точный перенос: `core/image.c` возвращает базовый image id группы по
 * константе `GROUP_BUILDING_*` (функция `image_group` из `core/image.h:79`).
 *
 * Заглушка: реализация `core/image.c` ещё не перенесена. Последствие: все
 * image id в `building/construction_building.c` равны 0, а арифметика
 * `+1`/`+2`/`+4` по image id бессмысленна до переноса `core/image.c`.
 *
 * @param group Константа группы (`GROUP_BUILDING_*`)
 * @return Базовый image id группы (пока 0)
 */
fun imageGroup(group: Int): Int = 0

/**
 * Максимальное количество корейских символов в шрифтовых таблицах
 * (`IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS`, `core/image.h:11`) — **заглушка**.
 *
 * Точный перенос: C-константа задаёт размер корейских шрифтовых таблиц
 * (`parse_korean_font`, `core/image.c:549`) и таблицы CP-949 ↔ UTF-8
 * (`codepage_to_utf8`, `core/encoding_korean.c:15`); используется во всех
 * трёх функциях модуля `core/encoding_korean`.
 *
 * Заглушка: константа объявлена в `core/image.h`, а модуль `image` ещё не
 * перенесён. Последствие: значение 2350 — точное (C-значение), расхождений
 * нет; пометка нужна, потому что владелец константы — ещё не портированный
 * модуль.
 */
const val IMAGE_FONT_MULTIBYTE_KOREAN_MAX_CHARS = 2350

/**
 * Максимальное количество упрощенно-китайских символов в шрифтовых таблицах
 * (`IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS`, `core/image.h:10`) —
 * **заглушка**.
 *
 * Точный перенос: C-константа задаёт размер упрощенно-китайских шрифтовых
 * таблиц и таблицы GB ↔ UTF-8 (`codepage_to_utf8`,
 * `core/encoding_simp_chinese.c:15`); используется во всех трёх функциях
 * модуля `core/encoding_simp_chinese`.
 *
 * Заглушка: константа объявлена в `core/image.h`, а модуль `image` ещё не
 * перенесён. Последствие: значение 2130 — точное (C-значение), расхождений
 * нет; пометка нужна, потому что владелец константы — ещё не портированный
 * модуль.
 */
const val IMAGE_FONT_MULTIBYTE_SIMP_CHINESE_MAX_CHARS = 2130

/**
 * Максимальное количество традиционно-китайских символов в шрифтовых таблицах
 * (`IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS`, `core/image.h:9`) —
 * **заглушка**.
 *
 * Точный перенос: C-константа задаёт размер традиционно-китайских шрифтовых
 * таблиц и таблицы Big5 ↔ UTF-8 (`codepage_to_utf8`,
 * `core/encoding_trad_chinese.c:15`); используется во всех четырёх функциях
 * модуля `core/encoding_trad_chinese`.
 *
 * Заглушка: константа объявлена в `core/image.h`, а модуль `image` ещё не
 * перенесён. Последствие: значение 2188 — точное (C-значение), расхождений
 * нет; пометка нужна, потому что владелец константы — ещё не портированный
 * модуль.
 */
const val IMAGE_FONT_MULTIBYTE_TRAD_CHINESE_MAX_CHARS = 2188