package com.jonnyutah12.thaumcraftclassic.render.art;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jonnyutah12.thaumcraftclassic.render.art.TotemStagesWorldArt.SideSprite;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/**
 * TC-M7-01-r8 (t_c30969c2): pins for the obsidian-totem stage plan — the
 * {@code BlockCosmeticSolid.getIcon(IBlockAccess,x,y,z,side)} md 0/8 branch
 * (reference {@code BlockCosmeticSolid.java:104-115}): shaded above, the
 * position-hashed stage sprite below, plain base alone. Expected values are the
 * original's literals hand-computed from its own formula, never a re-run of it.
 */
class TotemStagesWorldArtTest {

    private static final int NORTH = Direction.NORTH.get3DDataValue(); // 2
    private static final int SOUTH = Direction.SOUTH.get3DDataValue(); // 3
    private static final int WEST = Direction.WEST.get3DDataValue();   // 4
    private static final int EAST = Direction.EAST.get3DDataValue();   // 5

    @Test
    void aboveTakesPriorityAndALonePieceDrawsTheBase() {
        // The original tests the above cell first: shaded even when a piece sits below too.
        assertEquals(SideSprite.SHADED, TotemStagesWorldArt.sideSprite(true, true, NORTH, 0, 64, 0));
        assertEquals(SideSprite.SHADED, TotemStagesWorldArt.sideSprite(true, false, EAST, -7, 3, 11));
        assertEquals(SideSprite.BASE, TotemStagesWorldArt.sideSprite(false, false, NORTH, 0, 64, 0));
    }

    @Test
    void stagePickIsTheOriginalsPositionHash() {
        // abs((side + x%4 + z%4 + y%4) % 4) — literals computed by hand from the original.
        // side 2, origin: (2+0+0+0)%4 = 2 -> third stage sprite.
        assertEquals(SideSprite.STAGE_3, TotemStagesWorldArt.sideSprite(false, true, NORTH, 0, 0, 0));
        // side 5 at (1,1,1): (5+1+1+1)%4 = 0 -> first stage sprite.
        assertEquals(SideSprite.STAGE_1, TotemStagesWorldArt.sideSprite(false, true, EAST, 1, 1, 1));
        // side 2 at x=-1: (2-1)%4 = 1 -> second stage sprite.
        assertEquals(SideSprite.STAGE_2, TotemStagesWorldArt.sideSprite(false, true, NORTH, -1, 0, 0));
        // side 2 at x=-3: (2-3)%4 = -1, Math.abs -> 1 -> second stage sprite (Java % keeps sign).
        assertEquals(SideSprite.STAGE_2, TotemStagesWorldArt.sideSprite(false, true, NORTH, -3, 0, 0));
        // side 4 at y=-1: (4+0+0-1)%4 = 3 -> fourth stage sprite.
        assertEquals(SideSprite.STAGE_4, TotemStagesWorldArt.sideSprite(false, true, WEST, 0, -1, 0));
        // side 3 at (2,3,7): (3+2+3+3)%4 = 3 -> fourth stage sprite.
        assertEquals(SideSprite.STAGE_4, TotemStagesWorldArt.sideSprite(false, true, SOUTH, 2, 3, 7));
    }

    @Test
    void theStageIndexStaysInRangeForEverySideAndCoordinate() {
        for (int side = NORTH; side <= EAST; side++) {
            for (int x = -10; x <= 10; x++) {
                for (int y = -10; y <= 10; y++) {
                    final int idx = TotemStagesWorldArt.stageIndex(side, x, y, x + y);
                    assertTrue(idx >= 0 && idx <= 3, "stage index out of the 4-sprite range: " + idx);
                }
            }
        }
    }
}
