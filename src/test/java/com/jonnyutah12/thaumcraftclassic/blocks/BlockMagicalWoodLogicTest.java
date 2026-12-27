package com.jonnyutah12.thaumcraftclassic.blocks;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Pins the pure rules of the magical wood family (TC-M5-05c slice A): the
 * original's per-meta light values and the knot's {@code damageDropped}
 * mapping, plus the fire values transcribed from {@code BlockMagicalLog}.
 */
class BlockMagicalWoodLogicTest {

    @Test
    void logLightFollowsOriginalMetas() {
        // Original getLightValue: only the knot meta (2) glows, with 7.
        assertEquals(0, BlockMagicalLog.lightFor(0));
        assertEquals(0, BlockMagicalLog.lightFor(1));
        assertEquals(7, BlockMagicalLog.lightFor(BlockMagicalLog.VARIANT_KNOT));
    }

    @Test
    void knotDropsSilverwood() {
        // Original damageDropped: meta 2 -> 1, everything else itself.
        assertEquals(0, BlockMagicalLog.dropVariantFor(0));
        assertEquals(1, BlockMagicalLog.dropVariantFor(1));
        assertEquals(BlockMagicalLog.VARIANT_SILVERWOOD,
                BlockMagicalLog.dropVariantFor(BlockMagicalLog.VARIANT_KNOT));
    }

    @Test
    void logFireValuesMatchOriginal() {
        assertEquals(5, BlockMagicalLog.FLAMMABILITY);
        assertEquals(5, BlockMagicalLog.FIRE_SPREAD_SPEED);
    }

    @Test
    void leavesLightFollowsOriginalMetas() {
        // Original BlockMagicalLeaves getLightValue: silverwood leaves (meta 1) glow 7.
        assertEquals(0, BlockMagicalLeaves.lightFor(0));
        assertEquals(BlockMagicalLeaves.SILVERWOOD_LIGHT, BlockMagicalLeaves.lightFor(1));
    }
}
