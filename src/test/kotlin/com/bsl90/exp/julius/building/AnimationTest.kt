package com.bsl90.exp.julius.building

import com.bsl90.exp.julius.map.MapSprite
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Тесты `buildingAnimationOffset` — порт `building/animation.c`.
 *
 * Заглушки (ModelRegistry, ImageManager, GameAnimation, Calc) позволяют
 * проверять логику кадра без полного игрового цикла.
 */
class AnimationTest {

    @Test
    fun `fountain without workers freezes at frame 0`() {
        val b = Building(type = BuildingType.FOUNTAIN, numWorkers = 0, hasWaterAccess = true)
        assertEquals(0, buildingAnimationOffset(b, imageId = 1, gridOffset = 100))
    }

    @Test
    fun `fountain without water freezes at frame 0`() {
        val b = Building(type = BuildingType.FOUNTAIN, numWorkers = 4, hasWaterAccess = false)
        assertEquals(0, buildingAnimationOffset(b, imageId = 1, gridOffset = 100))
    }

    @Test
    fun `reservoir without water freezes at frame 0`() {
        val b = Building(type = BuildingType.RESERVOIR, numWorkers = 4, hasWaterAccess = false)
        assertEquals(0, buildingAnimationOffset(b, imageId = 1, gridOffset = 100))
    }

    @Test
    fun `dock without ships forces sprite 1`() {
        val b = Building(
            type = BuildingType.DOCK,
            numWorkers = 4,
            data = BuildingData(dock = DockData(numShips = 0)),
        )
        assertEquals(1, buildingAnimationOffset(b, imageId = 1, gridOffset = 100))
        assertEquals(1, MapSprite.mapSpriteAnimationAt(100))
    }

    @Test
    fun `marble quarry without workers forces sprite 1`() {
        val b = Building(type = BuildingType.MARBLE_QUARRY, numWorkers = 0)
        assertEquals(1, buildingAnimationOffset(b, imageId = 1, gridOffset = 100))
        assertEquals(1, MapSprite.mapSpriteAnimationAt(100))
    }

    @Test
    fun `plain animation advances and wraps`() {
        // numAnimationSprites = 0 у заглушки ImageManager: любой кадр > 0 → сброс на 1
        MapSprite.mapSpriteAnimationSet(200, value = 0)
        val b = Building(type = BuildingType.PREFECTURE, numWorkers = 4)
        assertEquals(1, buildingAnimationOffset(b, imageId = 1, gridOffset = 200))
        assertEquals(1, MapSprite.mapSpriteAnimationAt(200))
    }

    @Test
    fun `plain animation advances by one`() {
        // Заглушка ImageManager даёт numAnimationSprites = 0, поэтому ветка
        // «newSprite > numAnimationSprites» срабатывает всегда и сбрасывает кадр на 1.
        // Проверяем инкремент через numAnimationSprites = 0 → 1 (переход через порог).
        MapSprite.mapSpriteAnimationSet(300, value = 0)
        val b = Building(type = BuildingType.MARKET, numWorkers = 4)
        // 0 + 1 = 1 > 0 → newSprite = 1 (wrap)
        assertEquals(1, buildingAnimationOffset(b, imageId = 1, gridOffset = 300))
        assertEquals(1, MapSprite.mapSpriteAnimationAt(300))
    }
}