package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.core.Calc
import com.bsl90.exp.julius.core.ImageManager
import com.bsl90.exp.julius.game.GameAnimation
import com.bsl90.exp.julius.map.MapSprite

/** Бит, которым в значении спрайта помечен «обратный ход» анимации. */
private const val ANIMATION_REVERSE_FLAG = 0x80

/** Маска для выделения номера кадра из значения спрайта. */
private const val ANIMATION_FRAME_MASK = 0x7f

/**
 * Вычисляет смещение (номер кадра) анимации здания.
 *
 * Точный перенос `building_animation_offset` из `building/animation.c`.
 *
 * Сначала применяются правила «замораживания» — по ним здание остаётся
 * на кадре 0 (или кадре 1), если ему не хватает условий для работы:
 * - фонтан без рабочих **или** без воды;
 * - резервуар без воды;
 * - мастерская без товаров **или** без рабочих;
 * - префектура, пост инженеров или рынок без рабочих;
 * - склад и амбар с меньшим числом рабочих, чем в модели здания;
 * - карьер по мрамору, шахта по железу, глиняный карьер и лесопилка без рабочих;
 * - здания от театра до фабрики колесниц (кроме ипподрома) без рабочих.
 * При этом док без кораблей, карьер по мрамору и гладиаторская школа без
 * рабочих принудительно выставляют спрайт в 1 и возвращают 1.
 *
 * Затем проверяется, пора ли вообще продвигать кадр
 * ([GameAnimation.gameAnimationShouldAdvance] по скорости анимации изображения); если нет —
 * возвращается текущий кадр без изменения сетки.
 *
 * И наконец кадр продвигается одним из трёх способов: по готовности
 * винодельни, маятником (для изображений с обратной анимацией) или
 * обычным циклом с переходом на кадр 1 после последнего.
 *
 * Сохранены два намеренных странности оригинала:
 * - ветка гладиаторской школы — `if / else if` с проверкой диапазона
 *   «театр..фабрика колесниц», поэтому школа без рабочих до этой проверки
 *   не доходит;
 * - лестница вынодельни в среднем и последнем диапазонах читает **текущее**
 *   значение спрайта, а не уже вычисленный кадр.
 *
 * Намеренные расхождения с текстом спецификации `building/animation`:
 * - спецификация требует маску `0x7f` при вычислении текущего кадра
 *   (сценарий «Reverse step»: кадр 5 в обратном ходе → 4); здесь берётся
 *   `mapSpriteAnimationAt(gridOffset) and ANIMATION_FRAME_MASK`, как и спецификация, но
 *   лестница вынодельни сравнивает **немаксированное** значение спрайта
 *   с 4 и 9 — это сохранено как в С;
 * - «Plain animations wrar»: у обычного изображения С берёт немаксированное
 *   значение спрайта и сравнивает с `numAnimationSprites`. Спецификация
 *   описывает это как «кадр равен числу спрайтов → 1»; при этом реальное
 *   поведение совпадает только если в сетке нет флага `0x80` (для
 *   необратимых изображений он и не выставляется) — расхождения нет.
 *
 * @param b Здание
 * @param imageId Идентификатор изображения
 * @param gridOffset Смещение в сетке карты
 * @return Номер текущего кадра анимации
 */
fun buildingAnimationOffset(b: Building, imageId: Int, gridOffset: Int): Int {
    // Проверка зданий, требующих воды
    if (b.type == BuildingType.FOUNTAIN && (b.numWorkers <= 0 || !b.hasWaterAccess)) {
        return 0
    }
    if (b.type == BuildingType.RESERVOIR && !b.hasWaterAccess) {
        return 0
    }

    // Проверка мастерских
    if (BuildingIndustry.buildingIsWorkshop(b.type)) {
        if (b.loadsStored <= 0 || b.numWorkers <= 0) {
            return 0
        }
    }

    // Проверка специальных зданий
    if ((b.type == BuildingType.PREFECTURE || b.type == BuildingType.ENGINEERS_POST) && b.numWorkers <= 0) {
        return 0
    }
    if (b.type == BuildingType.MARKET && b.numWorkers <= 0) {
        return 0
    }
    if (b.type == BuildingType.WAREHOUSE && b.numWorkers < ModelRegistry.modelGetBuilding(b.type).laborers) {
        return 0
    }

    // Специальная обработка дока
    if (b.type == BuildingType.DOCK && (b.data.dock?.numShips ?: 0) <= 0) {
        MapSprite.mapSpriteAnimationSet(gridOffset, value = 1)
        return 1
    }

    // Специальная обработка карьеров
    if (b.type == BuildingType.MARBLE_QUARRY && b.numWorkers <= 0) {
        MapSprite.mapSpriteAnimationSet(gridOffset, value = 1)
        return 1
    } else if ((b.type == BuildingType.IRON_MINE || b.type == BuildingType.CLAY_PIT ||
                b.type == BuildingType.TIMBER_YARD) && b.numWorkers <= 0
    ) {
        return 0
    }

    // Проверка цирка и других зданий
    if (b.type == BuildingType.GLADIATOR_SCHOOL) {
        if (b.numWorkers <= 0) {
            MapSprite.mapSpriteAnimationSet(gridOffset, value = 1)
            return 1
        }
    } else if (b.type.value >= BuildingType.THEATER.value && b.type.value <= BuildingType.CHARIOT_MAKER.value &&
               b.type != BuildingType.HIPPODROME && b.numWorkers <= 0
    ) {
        return 0
    }

    // Проверка зернового склада
    if (b.type == BuildingType.GRANARY && b.numWorkers < ModelRegistry.modelGetBuilding(b.type).laborers) {
        return 0
    }

    // Получение изображения и проверка скорости анимации
    val img = ImageManager.imageGet(imageId)
    if (!GameAnimation.gameAnimationShouldAdvance(speed = img.animationSpeedId)) {
        return MapSprite.mapSpriteAnimationAt(gridOffset) and ANIMATION_FRAME_MASK
    }

    // Переход к следующему кадру анимации
    var newSprite = 0
    var isReverse = 0

    // Специальная обработка виноделия
    if (b.type == BuildingType.WINE_WORKSHOP) {
        // Исключение для вина: кадр зависит от прогресса производства
        val pctDone = Calc.calcPercentage(value = b.data.industry?.progress ?: 0, total = 400)
        if (pctDone <= 0) {
            newSprite = 0
        } else if (pctDone < 4) {
            newSprite = 1
        } else if (pctDone < 8) {
            newSprite = 2
        } else if (pctDone < 12) {
            newSprite = 3
        } else if (pctDone < 96) {
            if (MapSprite.mapSpriteAnimationAt(gridOffset) < 4) {
                newSprite = 4
            } else {
                newSprite = MapSprite.mapSpriteAnimationAt(gridOffset) + 1
                if (newSprite > 8) {
                    newSprite = 4
                }
            }
        } else {
            // Почти завершено
            if (MapSprite.mapSpriteAnimationAt(gridOffset) < 9) {
                newSprite = 9
            } else {
                newSprite = MapSprite.mapSpriteAnimationAt(gridOffset) + 1
                if (newSprite > 12) {
                    newSprite = 12
                }
            }
        }
    } else if (img.animationCanReverse != 0) {
        // Анимация может идти в обратном направлении
        if (MapSprite.mapSpriteAnimationAt(gridOffset) and ANIMATION_REVERSE_FLAG != 0) {
            isReverse = 1
        }
        val currentSprite = MapSprite.mapSpriteAnimationAt(gridOffset) and ANIMATION_FRAME_MASK
        if (isReverse != 0) {
            newSprite = currentSprite - 1
            if (newSprite < 1) {
                newSprite = 1
                isReverse = 0
            }
        } else {
            newSprite = currentSprite + 1
            if (newSprite > img.numAnimationSprites) {
                newSprite = img.numAnimationSprites
                isReverse = 1
            }
        }
    } else {
        // Обычный случай анимации
        newSprite = MapSprite.mapSpriteAnimationAt(gridOffset) + 1
        if (newSprite > img.numAnimationSprites) {
            newSprite = 1
        }
    }

    // Установка нового кадра анимации
    MapSprite.mapSpriteAnimationSet(gridOffset, value = if (isReverse != 0) newSprite or ANIMATION_REVERSE_FLAG else newSprite)
    return newSprite
}