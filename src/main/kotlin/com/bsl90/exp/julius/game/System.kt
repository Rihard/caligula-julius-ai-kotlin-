package com.bsl90.exp.julius.game

import com.bsl90.exp.julius.input.KeyType

/**
 * Системный слой — заглушка заголовочного модуля `game/system.h`.
 *
 * Файл — домашний для будущего полного порта `game/system.c` (дополняется на
 * месте). Сейчас содержит только одно объявление, нужное модулю
 * `core/hotkey_config.c` ([com.bsl90.exp.julius.core.HotkeyConfig]):
 * [systemKeyboardKeyForSymbol] (`system.h:73`). Остальные объявления
 * `system.h` (курсоры, имена клавиш, модификаторы и др.) — не переносятся
 * (модулю не нужны).
 */

/**
 * Клавиша по символу текущей раскладки клавиатуры
 * (`system_keyboard_key_for_symbol`, `system.h:73`) — **заглушка**.
 *
 * В C (`game/system.c`) функция ищет символ в таблице текущей раскладки
 * клавиатуры и возвращает соответствующую клавишу или `KEY_TYPE_NONE`, если
 * клавиши на раскладке нет. Здесь всегда возвращается [KeyType.NONE] —
 * значение нетронутого C-состояния: таблица раскладки пуста.
 *
 * Последствие: все `setLayoutMapping`-вызовы `initDefaults`
 * (`core/HotkeyConfig.kt`) получают NONE, логируют «No key found on layout
 * for» и падают на `defaultKey` — дефолтные маппинги равны C-дефолтам.
 *
 * @param name Имя символа (например, «P», «[», «-»)
 * @return Клавиша раскладки или [KeyType.NONE] (всегда NONE — заглушка)
 */
fun systemKeyboardKeyForSymbol(name: String): KeyType = KeyType.NONE