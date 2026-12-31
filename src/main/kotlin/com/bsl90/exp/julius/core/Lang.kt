package com.bsl90.exp.julius.core

/**
 * Языковые сообщения — файл-заглушка модуля `core/lang.c` (+ `core/lang.h`).
 *
 * Один C-модуль — один Kotlin-файл: при переносе `core/lang.c` этот файл
 * дополняется реальными функциями на месте (загрузка языковых файлов,
 * локализация строк и сообщений).
 */

/**
 * Тип языкового сообщения — порт C-enum `lang_message_type`
 * (`core/lang.h:24–33`, 8 плотных членов 0–7).
 *
 * Используется модулем `city/message.c`: `MESSAGE_TYPE_DISASTER` и
 * `MESSAGE_TYPE_INVASION` — ветки областей проблем (`has_problem_area`,
 * `city_message_next_problem_area_grid_offset`).
 */
enum class LangMessageType(val value: Int) {
    /** Обычное сообщение */
    GENERAL(0),

    /** Катастрофа (пожар, обрушение, землетрясение) */
    DISASTER(1),

    /** Имперское сообщение (требования Цезаря) */
    IMPERIAL(2),

    /** Эмиграция */
    EMIGRATION(3),

    /** Обучающее сообщение */
    TUTORIAL(4),

    /** Изменение торговли */
    TRADE_CHANGE(5),

    /** Изменение цен */
    PRICE_CHANGE(6),

    /** Вторжение */
    INVASION(7);

    companion object {
        /** Возвращает тип по его числовому значению или `null`. */
        fun fromValue(value: Int): LangMessageType? = entries.firstOrNull { it.value == value }
    }
}

/**
 * Строка сообщения — минимальный порт C-struct `lang_message_string`
 * (`core/lang.h:47–51`).
 *
 * Port только поля [text] — единственное, которое читает `city/message.c`
 * (`msg->video.text` в `has_video`). Остальные поля C-struct (`x`, `y`)
 * добавляются при переносе `core/lang.c`.
 *
 * @property text Текст в байтах (`uint8_t*` с NULL-проверкой в C → nullable)
 */
data class LangMessageString(var text: ByteArray? = null)

/**
 * Языковое сообщение — минимальный порт C-struct `lang_message`
 * (`core/lang.h:59–73`).
 *
 * Порт только 3 полей, которые читает `city/message.c`: [messageType]
 * (`lang_get_message(text_id)->message_type` в `city_message_post` и
 * `has_problem_area`), [urgent] (`->urgent` в `play_sound`) и
 * [video].text (`->video.text` в `has_video`). Остальные поля C-struct
 * (`type`, `x`, `y`, `width_blocks`, `height_blocks`, `image`, `title`,
 * `subtitle`, `content`) добавляются при переносе `core/lang.c`.
 *
 * @property messageType Тип сообщения
 * @property urgent 1 — срочное сообщение (фанфары `SOUND_EFFECT_FANFARE_URGENT`)
 * @property video Видео-строка сообщения
 */
data class LangMessage(
    var messageType: LangMessageType = LangMessageType.GENERAL,
    var urgent: Int = 0,
    var video: LangMessageString = LangMessageString(),
)

/**
 * Возвращает языковое сообщение по идентификатору (`lang_get_message`) —
 * **заглушка**.
 *
 * Точный перенос: `core/lang.c:191–194` возвращает
 * `&data.message_entries[id]` — указатель на элемент глобального массива
 * загруженных сообщений (`const lang_message *lang_get_message(int id)` из
 * `core/lang.h:98`; вызывается из `has_video`, `play_sound`,
 * `city_message_post` и `city_message_next_problem_area_grid_offset` модуля
 * `city/message.c`).
 *
 * Заглушка: реализация `core/lang.c` ещё не перенесена; возвращает
 * дефолтный [LangMessage] (`messageType = GENERAL`, `urgent = 0`,
 * `video.text = null`) — значение нетронутого C-состояния (нулевая
 * запись массива). Последствия для модуля `city/message.c`: `hasVideo`
 * всегда 0 (звук без видео), urgent-фанфары не выбираются, `problemCount`
 * не выставляется из `cityMessagePost` (GENERAL — ни DISASTER, ни
 * INVASION).
 *
 * @param id Идентификатор сообщения (text id)
 * @return Языковое сообщение (всегда дефолтное — заглушка)
 */
fun langGetMessage(id: Int): LangMessage = LangMessage()

/**
 * Локализованная строка по группе и индексу (`lang_get_string`) — **заглушка**.
 *
 * Точный перенос: `core/lang.c:168–189` обходит
 * `data.text_data[data.text_entries[group].offset]` по загруженным строкам:
 * locale-фикс корейского (`LANGUAGE_KOREAN && group == 28 && index == 46` →
 * `TR_FIX_KOREAN_BUILDING_DOCTORS_CLINIC`), счётчик индекса с пропуском
 * пустых строк и пропуск непечатных байтов (`< ' '`); объявление —
 * `core/lang.h:91`.
 *
 * Заглушка: строки не загружены (`data.text_entries` заполняется
 * `core/lang.c`, не перенесён); возвращается `null` — C-`0`/NULL.
 * Последствие: `cityWarningShow` модуля `city/warning.c` получает
 * `null`-текст и `cityWarningShowCustom` копирует в слот пустой буфер —
 * предупреждения показываются без текста.
 *
 * @param group Группа текста
 * @param index Индекс внутри группы
 * @return Указатель на строку (пока всегда `null` — заглушка)
 */
fun langGetString(group: Int, index: Int): ByteArray? = null