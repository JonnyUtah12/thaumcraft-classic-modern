package com.jonnyutah12.thaumcraftclassic.render.art;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/**
 * TC-M7-01-r8 (t_c30969c2): pins for the warded-glass glyph plan — the 256-entry
 * connected-texture table transcribed from {@code UtilsFX.connectedTextureRefByID},
 * the per-face 8-bit mask layouts transcribed from
 * {@code BlockCosmeticOpaque#getIcon(IBlockAccess,x,y,z,side)}, and the face rule
 * transcribed from its {@code shouldSideBeRendered}.
 */
class WardedGlassWorldArtTest {

    private static WardedGlassWorldArt.GlassCell glassAt(final int... xyz) {
        final Set<Long> cells = new HashSet<>();
        for (int i = 0; i < xyz.length; i += 3) {
            cells.add(pack(xyz[i], xyz[i + 1], xyz[i + 2]));
        }
        return (x, y, z) -> cells.contains(pack(x, y, z));
    }

    private static long pack(final int x, final int y, final int z) {
        return ((long) x << 40) ^ ((long) (y & 0xFFFFF) << 20) ^ (z & 0xFFFFF);
    }

    @Test
    void theTableIsTheOriginals256Entries() {
        assertEquals(256, WardedGlassWorldArt.CONNECTED_TEXTURE_REF.length);
        for (final int ref : WardedGlassWorldArt.CONNECTED_TEXTURE_REF) {
            assertTrue(ref >= 0 && ref < WardedGlassWorldArt.GLYPH_COUNT,
                    "every table value indexes one of the 47 glyph frames, got " + ref);
        }
        // Spot literals read off the decompiled UtilsFX.connectedTextureRefByID.
        assertEquals(0, WardedGlassWorldArt.CONNECTED_TEXTURE_REF[0]);
        assertEquals(0, WardedGlassWorldArt.CONNECTED_TEXTURE_REF[1]);
        assertEquals(6, WardedGlassWorldArt.CONNECTED_TEXTURE_REF[2]);
        assertEquals(3, WardedGlassWorldArt.CONNECTED_TEXTURE_REF[8]);
        assertEquals(19, WardedGlassWorldArt.CONNECTED_TEXTURE_REF[10]);
        assertEquals(15, WardedGlassWorldArt.CONNECTED_TEXTURE_REF[11]);
        assertEquals(1, WardedGlassWorldArt.CONNECTED_TEXTURE_REF[16]);
        assertEquals(11, WardedGlassWorldArt.CONNECTED_TEXTURE_REF[255]);
    }

    @Test
    void glyphIndexFoldsTheMaskThroughTheTable() {
        assertEquals(0, WardedGlassWorldArt.glyphIndex(0));
        assertEquals(11, WardedGlassWorldArt.glyphIndex(255));
        assertEquals(19, WardedGlassWorldArt.glyphIndex(10));
    }

    @Test
    void anIsolatedBlockDrawsTheFirstFrameOnEveryFace() {
        for (final Direction face : Direction.values()) {
            assertEquals(0, WardedGlassWorldArt.faceMask(face, 0, 64, 0, glassAt()),
                    face + " of an isolated block has no glass neighbours");
            assertEquals(0, WardedGlassWorldArt.glyphIndex(WardedGlassWorldArt.faceMask(face, 0, 64, 0, glassAt())));
        }
    }

    @Test
    void aFullPlaneFillsEveryBit() {
        // The eight in-plane cells of the NORTH face at (0,64,0): x±1 / y±1 at the block's own z.
        final WardedGlassWorldArt.GlassCell plane = glassAt(
                1, 65, 0, 0, 65, 0, -1, 65, 0,
                1, 64, 0, -1, 64, 0,
                1, 63, 0, 0, 63, 0, -1, 63, 0);
        assertEquals(255, WardedGlassWorldArt.faceMask(Direction.NORTH, 0, 64, 0, plane));
        assertEquals(11, WardedGlassWorldArt.glyphIndex(255));
    }

    @Test
    void bitZeroFollowsTheOriginalsPerFaceLegs() {
        // DOWN/UP bit 0: (x-1, y, z-1) — the same-y plane (:92-101); (x+1, y, z-1) is bit 2 (weight 4).
        assertEquals(1, WardedGlassWorldArt.faceMask(Direction.UP, 0, 64, 0, glassAt(-1, 64, -1)));
        assertEquals(4, WardedGlassWorldArt.faceMask(Direction.UP, 0, 64, 0, glassAt(1, 64, -1)));
        // NORTH bit 0: x+1, y+1, same z; SOUTH mirrors — the mirrored x-leg is bit 2 (weight 4) (:103-112).
        assertEquals(1, WardedGlassWorldArt.faceMask(Direction.NORTH, 0, 64, 0, glassAt(1, 65, 0)));
        assertEquals(4, WardedGlassWorldArt.faceMask(Direction.NORTH, 0, 64, 0, glassAt(-1, 65, 0)));
        assertEquals(1, WardedGlassWorldArt.faceMask(Direction.SOUTH, 0, 64, 0, glassAt(-1, 65, 0)));
        // WEST bit 0: z-1, y+1, same x; EAST mirrors — the mirrored z-leg is bit 2 (weight 4) (:114-123).
        assertEquals(1, WardedGlassWorldArt.faceMask(Direction.WEST, 0, 64, 0, glassAt(0, 65, -1)));
        assertEquals(4, WardedGlassWorldArt.faceMask(Direction.WEST, 0, 64, 0, glassAt(0, 65, 1)));
        assertEquals(1, WardedGlassWorldArt.faceMask(Direction.EAST, 0, 64, 0, glassAt(0, 65, 1)));
    }

    @Test
    void bitWeightsMatchTheOriginalsPowersOfTwo() {
        // NORTH bit 6 (weight 64): (x, y-1, z); bit 7 (weight 128): x-1 leg (:103-112).
        assertEquals(64, WardedGlassWorldArt.faceMask(Direction.NORTH, 0, 64, 0, glassAt(0, 63, 0)));
        assertEquals(128, WardedGlassWorldArt.faceMask(Direction.NORTH, 0, 64, 0, glassAt(-1, 63, 0)));
        // DOWN bit 7 (weight 128): (x+1, y, z+1).
        assertEquals(128, WardedGlassWorldArt.faceMask(Direction.DOWN, 0, 64, 0, glassAt(1, 64, 1)));
    }

    @Test
    void facesCullOnlyAgainstIdenticalGlassOrSolidCubes() {
        // The original culls only same block + same meta (:173-180).
        assertFalse(WardedGlassWorldArt.faceVisible(true, true, false));
        assertFalse(WardedGlassWorldArt.faceVisible(true, false, false));
        // Same block, other meta: the original returns true (metas differ).
        assertTrue(WardedGlassWorldArt.faceVisible(false, true, true));
        // Other blocks: the modern default branch — solid full cubes hide the face.
        assertFalse(WardedGlassWorldArt.faceVisible(false, false, true));
        assertTrue(WardedGlassWorldArt.faceVisible(false, false, false));
    }
}
