package com.jonnyutah12.thaumcraftclassic.tiles;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Card t_b60333c9 evidence: the stone alchemical furnace's rates, pinned as
 * the original's numbers.
 *
 * <p>Reference: {@code reference/decompiled/thaumcraft/thaumcraft/common/tiles/TileAlchemyFurnace.java}
 * — {@code maxVis = 50} ({@code :29}), the {@code smeltTime} base ({@code :30})
 * and the {@code canSmelt} formula
 * {@code (int)(vs * 10 * (1.0F - 0.125F * bellows))} ({@code :302-323}).
 * The rules live in {@link AlchemyFurnaceLogic}; {@link TileAlchemyFurnace}
 * applies them.</p>
 */
class AlchemyFurnaceLogicTest {

    @Test
    void tenTicksPerVisWithoutBellows() {
        assertEquals(20, AlchemyFurnaceLogic.smeltTimeFor(2, 0),
                "dirt (terra 2) costs (int)(2*10*1.0) = 20 ticks");
        assertEquals(50, AlchemyFurnaceLogic.smeltTimeFor(5, 0));
        assertEquals(500, AlchemyFurnaceLogic.smeltTimeFor(50, 0),
                "a full 50-vis tank's worth of input is the slowest reachable cook");
    }

    @Test
    void everyBellowsCutsTwelveAndAHalfPercent() {
        assertEquals(43, AlchemyFurnaceLogic.smeltTimeFor(5, 1),
                "(int)(5*10*0.875) = (int)43.75 = 43");
        assertEquals(37, AlchemyFurnaceLogic.smeltTimeFor(5, 2),
                "(int)(5*10*0.75) = (int)37.5 = 37");
        assertEquals(31, AlchemyFurnaceLogic.smeltTimeFor(5, 3),
                "(int)(5*10*0.625) = (int)31.25 = 31");
        assertEquals(17, AlchemyFurnaceLogic.smeltTimeFor(2, 1),
                "dirt with one bellows: (int)(2*10*0.875) = (int)17.5 = 17");
    }

    @Test
    void theTankHoldsFiftyVis() {
        assertEquals(50, AlchemyFurnaceLogic.MAX_VIS,
                "TileAlchemyFurnace.java:29 — private int maxVis = 50");
    }

    @Test
    void theColdFurnaceDivisorIsTheOriginalFieldDefault() {
        assertEquals(100, AlchemyFurnaceLogic.BASE_SMELT_TICKS,
                "TileAlchemyFurnace.java:30 — public int smeltTime = 100");
    }
}
