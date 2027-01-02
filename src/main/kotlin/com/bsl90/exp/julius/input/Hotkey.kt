package com.bsl90.exp.julius.input

import com.bsl90.exp.julius.core.HotkeyMapping

/**
 * Горячие клавиши — заглушка заголовочного модуля `input/hotkey.h`.
 *
 * Файл — домашний для будущего полного порта `input/hotkey.c` (дополняется на
 * месте). Сейчас содержит только одно объявление, нужное модулю
 * `core/hotkey_config.c` ([com.bsl90.exp.julius.core.HotkeyConfig]):
 * [hotkeyInstallMapping] (`hotkey.h:30`). Остальные объявления `hotkey.h` —
 * struct `hotkeys` (18 полей-флагов) и 7 функций (`hotkey_state`,
 * `hotkey_reset_state`, `hotkey_key_pressed`, `hotkey_key_released`,
 * `hotkey_set_value_for_action`, `hotkey_handle_escape`,
 * `hotkey_handle_global_keys`) — **не переносятся** (модулю не нужны).
 *
 * C-include `core/hotkey_config.h` в `hotkey.h` ради типов `hotkey_mapping`/
 * `hotkey_action` → импорт [HotkeyMapping] из пакета `core`.
 */

/**
 * Устанавливает таблицу маппингов горячих клавиш (`hotkey_install_mapping`,
 * `hotkey.h:30`) — **заглушка**.
 *
 * В C (`input/hotkey.c`) функция перестраивает таблицу «клавиша → действие»
 * по переданным маппингам, чтобы нажатия клавиш разбирались hotkey-слоем.
 * Здесь — no-op: значение нетронутого C-состояния (таблица пуста).
 *
 * Последствие: нажатия клавиш не разбираются hotkey-слоем до переноса
 * `input/hotkey.c` — вызовы [hotkeyConfigLoad]/[hotkeyConfigSave]
 * (`core/HotkeyConfig.kt`) проходят, но горячие клавиши не активируются.
 *
 * @param mappings Маппинги (C-массив + длина → `Array<T>`; массив может быть
 *   длиннее [numMappings])
 * @param numMappings Число валидных маппингов в [mappings]
 */
fun hotkeyInstallMapping(mappings: Array<HotkeyMapping>, numMappings: Int) {
    // Заглушка: input/hotkey.c перестраивает таблицу «клавиша → действие»
    // по маппингам.
}