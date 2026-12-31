package com.bsl90.exp.julius.city

/**
 * Счётчики звуковых событий города — порт `city/sound.c` (+ `city/sound.h`).
 *
 * Модуль владеет счётчиками звуков в подструктуре `city_data.sound`
 * ([CityDataSound]): девять счётчиков через хелпер [updateField] (марш врага,
 * марш лошади, марш волка, выстрел стрелы, попадания волка, солдата, топора,
 * дубинки, копья — [citySoundUpdateMarchEnemy] и др.), инверсия флага удара
 * слона ([citySoundUpdateHitElephant]) и чередование счётчиков смерти жителя
 * и солдата ([citySoundUpdateDieCitizen] / [citySoundUpdateDieSoldier]).
 * Каждая функция возвращает 1 (или новое значение счётчика), когда соответствующий
 * звук должен прозвучать, и 0 в остальных случаях.
 *
 * C-потребители (`figure/sound.c`, `figuretype/enemy.c`,
 * `figure/formation_herd.c`) не перенесены; Kotlin-потребителей пока нет.
 */

/**
 * Декремент звукового счётчика с перезагрузкой (`update_field`, static).
 *
 * Порт `sound.c:5–14`: C-хелпер принимает `int8_t *field` — указатель на поле
 * структуры; в Kotlin поле `cityData.sound.X` передаётся парой лямбд
 * (чтение/запись), мутация видна исходному полю. C-quirk: в C поле — `int8_t`
 * и декремент нуля даёт −1 (условие `<= 0` срабатывает); в Kotlin поле —
 * `Int` без переполнения, семантика порога `<= 0` сохранена (переполнение
 * `int8_t` недостижимо: счётчик декрементируется до `<= 0` и перезагружается).
 *
 * @param read Чтение текущего значения счётчика (`cityData.sound.X`)
 * @param write Запись нового значения счётчика (`cityData.sound.X = it`)
 * @param maxValue Значение перезагрузки счётчика (период звучания в вызовах)
 * @return 1 — счётчик достиг `<= 0` и перезагружен в `maxValue` (звук играет);
 *   0 — счётчик декрементирован, но ещё не достиг нуля
 */
private fun updateField(read: () -> Int, write: (Int) -> Unit, maxValue: Int): Int {
    val decremented = read() - 1
    write(decremented)
    if (decremented <= 0) {
        write(maxValue)
        return 1
    }
    return 0
}

/**
 * Обновление счётчика марша врага (`city_sound_update_march_enemy`).
 *
 * @return 1 — звук марша врага играет (каждые 200 вызовов); 0 — иначе
 */
fun citySoundUpdateMarchEnemy(): Int =
    updateField({ cityData.sound.marchEnemy }, { cityData.sound.marchEnemy = it }, 200)

/**
 * Обновление счётчика марша лошади (`city_sound_update_march_horse`).
 *
 * @return 1 — звук марша лошади играет (каждые 200 вызовов); 0 — иначе
 */
fun citySoundUpdateMarchHorse(): Int =
    updateField({ cityData.sound.marchHorse }, { cityData.sound.marchHorse = it }, 200)

/**
 * Обновление счётчика марша волка (`city_sound_update_march_wolf`).
 *
 * @return 1 — звук марша волка играет (каждые 12 вызовов); 0 — иначе
 */
fun citySoundUpdateMarchWolf(): Int =
    updateField({ cityData.sound.marchWolf }, { cityData.sound.marchWolf = it }, 12)

/**
 * Обновление счётчика выстрела стрелы (`city_sound_update_shoot_arrow`).
 *
 * @return 1 — звук выстрела играет (каждые 10 вызовов); 0 — иначе
 */
fun citySoundUpdateShootArrow(): Int =
    updateField({ cityData.sound.shootArrow }, { cityData.sound.shootArrow = it }, 10)

/**
 * Обновление счётчика попадания волка (`city_sound_update_hit_wolf`).
 *
 * @return 1 — звук попадания играет (каждые 4 вызова); 0 — иначе
 */
fun citySoundUpdateHitWolf(): Int =
    updateField({ cityData.sound.hitWolf }, { cityData.sound.hitWolf = it }, 4)

/**
 * Обновление счётчика попадания солдата (`city_sound_update_hit_soldier`).
 *
 * @return 1 — звук попадания играет (каждые 8 вызовов); 0 — иначе
 */
fun citySoundUpdateHitSoldier(): Int =
    updateField({ cityData.sound.hitSoldier }, { cityData.sound.hitSoldier = it }, 8)

/**
 * Обновление счётчика попадания топора (`city_sound_update_hit_axe`).
 *
 * @return 1 — звук попадания играет (каждые 8 вызовов); 0 — иначе
 */
fun citySoundUpdateHitAxe(): Int =
    updateField({ cityData.sound.hitAxe }, { cityData.sound.hitAxe = it }, 8)

/**
 * Обновление счётчика попадания дубинки (`city_sound_update_hit_club`).
 *
 * @return 1 — звук попадания играет (каждые 8 вызовов); 0 — иначе
 */
fun citySoundUpdateHitClub(): Int =
    updateField({ cityData.sound.hitClub }, { cityData.sound.hitClub = it }, 8)

/**
 * Обновление счётчика попадания копья (`city_sound_update_hit_spear`).
 *
 * @return 1 — звук попадания играет (каждые 8 вызовов); 0 — иначе
 */
fun citySoundUpdateHitSpear(): Int =
    updateField({ cityData.sound.hitSpear }, { cityData.sound.hitSpear = it }, 8)

/**
 * Обновление счётчика удара слона (`city_sound_update_hit_elephant`).
 *
 * Порт `sound.c:61–69`: не счётчик, а инверсия флага 0↔1 — чередование двух
 * звуков удара слона. Дословно C-структура `if (== 1) 0 else 1`.
 *
 * @return Новое значение `cityData.sound.hitElephant` (чередование 0 и 1)
 */
fun citySoundUpdateHitElephant(): Int {
    if (cityData.sound.hitElephant == 1) {
        cityData.sound.hitElephant = 0
    } else {
        cityData.sound.hitElephant = 1
    }
    return cityData.sound.hitElephant
}

/**
 * Обновление счётчика смерти жителя (`city_sound_update_die_citizen`).
 *
 * Порт `sound.c:71–78`: инкремент счётчика; при достижении 4 — сброс в 0
 * (чередование значений 0..3 — два звука смерти жителя).
 *
 * @return Итоговое значение `cityData.sound.dieCitizen` после инкремента
 */
fun citySoundUpdateDieCitizen(): Int {
    cityData.sound.dieCitizen++
    if (cityData.sound.dieCitizen >= 4) {
        cityData.sound.dieCitizen = 0
    }
    return cityData.sound.dieCitizen
}

/**
 * Обновление счётчика смерти солдата (`city_sound_update_die_soldier`).
 *
 * Порт `sound.c:80–87`: инкремент счётчика; при достижении 4 — сброс в 0
 * (чередование значений 0..3 — два звука смерти солдата).
 *
 * @return Итоговое значение `cityData.sound.dieSoldier` после инкремента
 */
fun citySoundUpdateDieSoldier(): Int {
    cityData.sound.dieSoldier++
    if (cityData.sound.dieSoldier >= 4) {
        cityData.sound.dieSoldier = 0
    }
    return cityData.sound.dieSoldier
}