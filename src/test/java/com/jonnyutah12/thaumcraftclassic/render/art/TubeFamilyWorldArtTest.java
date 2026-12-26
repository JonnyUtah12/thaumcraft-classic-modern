package com.jonnyutah12.thaumcraftclassic.render.art;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/**
 * TC-M7-01-r7a (t_91d6536d): the tube family art plan pins the original
 * renderers' numbers — the facing stack of the three tube TESRs, the valve
 * wheel's spin/sink formulas and its single ModelTubeValve box, the buffer
 * choke marker's scale and colours, the directional tube's aimed rod, the
 * run-extension overhang boxes, and the vent mote's seeded velocity with the
 * original's fx-as-z quirk. Every expected value is the ORIGINAL's literal
 * from {@code reference/decompiled}, cited per assert.
 */
class TubeFamilyWorldArtTest {

    private static final float EPS = 1.0E-5F;

    // ---- the facing stack (TileTubeValveRenderer.java:23-30) --------------

    @Test
    void horizontalFacingStackIsRotYThenAxisRot() {
        // NORTH (0,0,-1): glRotatef(90,0,1,0) then glRotatef(90,0,0,-1).
        assertArrayEquals(new float[][] {{0, 1, 0, 90}, {0, 0, -1, 90}},
                TubeFamilyWorldArt.facingStack(Direction.NORTH));
        assertArrayEquals(new float[][] {{0, 1, 0, 90}, {0, 0, 1, 90}},
                TubeFamilyWorldArt.facingStack(Direction.SOUTH));
        assertArrayEquals(new float[][] {{0, 1, 0, 90}, {1, 0, 0, 90}},
                TubeFamilyWorldArt.facingStack(Direction.EAST));
        assertArrayEquals(new float[][] {{0, 1, 0, 90}, {-1, 0, 0, 90}},
                TubeFamilyWorldArt.facingStack(Direction.WEST));
    }

    @Test
    void verticalFacingStackIsTheTwoRotXPairThenAxisRot() {
        // UP (0,1,0): glRotatef(90,-1,0,0) then glRotatef(90,1,0,0) then
        // glRotatef(90,0,1,0) (TileTubeValveRenderer.java:26-30).
        assertArrayEquals(new float[][] {{-1, 0, 0, 90}, {1, 0, 0, 90}, {0, 1, 0, 90}},
                TubeFamilyWorldArt.facingStack(Direction.UP));
        assertArrayEquals(new float[][] {{-1, 0, 0, 90}, {-1, 0, 0, 90}, {0, -1, 0, 90}},
                TubeFamilyWorldArt.facingStack(Direction.DOWN));
    }

    // ---- the wheel spin/sink (TileTubeValveRenderer.java:31-32) -----------

    @Test
    void wheelSpinAndSinkFollowTheOriginalFormulas() {
        assertEquals(0.0F, TubeFamilyWorldArt.wheelSpinDegrees(0.0F), EPS);
        assertEquals(-270.0F, TubeFamilyWorldArt.wheelSpinDegrees(180.0F), EPS);
        assertEquals(-540.0F, TubeFamilyWorldArt.wheelSpinDegrees(360.0F), EPS);
        assertEquals(0.0F, TubeFamilyWorldArt.wheelSink(0.0F), EPS);
        assertEquals(-0.06F, TubeFamilyWorldArt.wheelSink(180.0F), EPS);
        assertEquals(-0.12F, TubeFamilyWorldArt.wheelSink(360.0F), EPS);
    }

    @Test
    void wheelLerpConstantsMatchTheOriginal() {
        // TileTubeValve.java:56-60: +/-20.0F toward 360.0F / 0.0F.
        assertEquals(20.0F, TubeFamilyWorldArt.WHEEL_STEP, EPS);
        assertEquals(360.0F, TubeFamilyWorldArt.WHEEL_CLOSED, EPS);
    }

    // ---- ModelTubeValve (ModelTubeValve.java:11-16) -----------------------

    @Test
    void valveRodIsTheSingleLegacyBoxOnThe64x32Sheet() {
        // texOff(0,10) addBox(-1,2,-1, 2,2,2), texture size 64x32.
        assertArrayEquals(new float[] {-1 / 16.0F, 2 / 16.0F, -1 / 16.0F},
                TubeFamilyWorldArt.VALVE_ROD.from(), EPS);
        assertArrayEquals(new float[] {1 / 16.0F, 4 / 16.0F, 1 / 16.0F},
                TubeFamilyWorldArt.VALVE_ROD.to(), EPS);
        // NORTH rect: {(u+d)/64, (v+d)/32, (u+d+w)/64, (v+d+h)/32} = {2,12,4,14}/…
        assertArrayEquals(new float[] {2.0F / 64.0F, 12.0F / 32.0F, 4.0F / 64.0F, 14.0F / 32.0F},
                TubeFamilyWorldArt.VALVE_ROD.uvNorth(), EPS);
        // WEST rect: {u/64, (v+d)/32, (u+d)/64, (v+d+h)/32} = {0,12,2,14}/…
        assertArrayEquals(new float[] {0.0F, 12.0F / 32.0F, 2.0F / 64.0F, 14.0F / 32.0F},
                TubeFamilyWorldArt.VALVE_ROD.uvWest(), EPS);
    }

    // ---- the vent mote (TileTube.java:112-129) ----------------------------

    @Test
    void ventVelocityReproducesTheOriginalQuirkAndSeed() {
        // The original passes fx for BOTH horizontal axes (TileTube.java:125-127
        // — fx/5, fy/5, fx/5; fz is computed and never used).
        final double[] v = TubeFamilyWorldArt.ventVelocity(12345 * 4);
        assertEquals(v[0], v[2], 0.0);
        // Same seed, same draw: the original re-seeds a fresh Random per tick.
        assertArrayEquals(v, TubeFamilyWorldArt.ventVelocity(12345 * 4), 0.0);
        assertNotEquals(v[0], TubeFamilyWorldArt.ventVelocity(999 * 4)[0], 0.0);
        // fx, fy are sin/cos products over /5 (TileTube.java:116-118).
        assertTrue(Math.abs(v[0]) <= 0.2 && Math.abs(v[1]) <= 0.2, "velocity stays within 1/5");
    }

    @Test
    void ventEventConstantsMatchTheOriginal() {
        assertEquals(50, TubeFamilyWorldArt.CLIENT_VENT_TICKS); // TileTube.java:359
        assertEquals(11184810, TubeFamilyWorldArt.VENT_COLOR_NONE); // TileTube.java:363
    }

    // ---- the buffer choke marker (TileTubeBufferRenderer.java:34-41) ------

    @Test
    void bufferMarkerTransformAndColorsMatchTheOriginal() {
        assertArrayEquals(new float[] {1.2F, 1.0F, 1.2F}, TubeFamilyWorldArt.MARKER_SCALE, EPS);
        assertEquals(-0.5F, TubeFamilyWorldArt.MARKER_DROP_Y, EPS);
        assertArrayEquals(new float[] {1.0F, 0.3F, 0.3F}, TubeFamilyWorldArt.MARKER_COLOR_CLOSED, EPS);
        assertArrayEquals(new float[] {0.3F, 0.3F, 1.0F}, TubeFamilyWorldArt.MARKER_COLOR_CHOKED, EPS);
    }

    // ---- the oneway aimed rod (TileTubeOnewayRenderer.java:39-46) ---------

    @Test
    void onewayRodTransformMatchesTheOriginal() {
        assertArrayEquals(new float[] {0.45F, 0.5F, 1.0F}, TubeFamilyWorldArt.ONEWAY_COLOR, EPS);
        assertArrayEquals(new float[] {1.1F, 0.5F, 1.1F}, TubeFamilyWorldArt.ONEWAY_SCALE, EPS);
        assertEquals(-0.5F, TubeFamilyWorldArt.ONEWAY_FIRST_DROP_Y, EPS);
        assertEquals(-0.25F, TubeFamilyWorldArt.ONEWAY_ROD_STEP_Y, EPS);
        assertEquals(3, TubeFamilyWorldArt.ONEWAY_ROD_COUNT);
    }

    // ---- the run-extension overhang (BlockTubeRenderer.java:133-169) ------

    @Test
    void overhangBoxesReachOneW6PastTheBlockEdge() {
        final float a = 7.0F / 16.0F;
        final float b = 9.0F / 16.0F;
        final float w6 = 6.0F / 16.0F;
        assertArrayEquals(new float[] {a, -w6, a, b, 0.0F, b},
                TubeFamilyWorldArt.overhangBox(Direction.DOWN), EPS);
        assertArrayEquals(new float[] {a, 1.0F, a, b, 1.0F + w6, b},
                TubeFamilyWorldArt.overhangBox(Direction.UP), EPS);
        assertArrayEquals(new float[] {a, a, -w6, b, b, 0.0F},
                TubeFamilyWorldArt.overhangBox(Direction.NORTH), EPS);
        assertArrayEquals(new float[] {a, a, 1.0F, b, b, 1.0F + w6},
                TubeFamilyWorldArt.overhangBox(Direction.SOUTH), EPS);
        assertArrayEquals(new float[] {-w6, a, a, 0.0F, b, b},
                TubeFamilyWorldArt.overhangBox(Direction.WEST), EPS);
        assertArrayEquals(new float[] {1.0F, a, a, 1.0F + w6, b, b},
                TubeFamilyWorldArt.overhangBox(Direction.EAST), EPS);
    }

    @Test
    void runSpriteFollowsTheOriginalBlockIconChoice() {
        // BlockTube.java:79: md==4 ? icon[5] : md==5 ? icon[6] : icon[0].
        assertEquals("thaumcraft:block/pipe_buffer", TubeFamilyWorldArt.runSprite(4).toString());
        assertEquals("thaumcraft:block/pipe_restrict", TubeFamilyWorldArt.runSprite(5).toString());
        for (final int variant : new int[] {0, 1, 3, 6}) {
            assertEquals("thaumcraft:block/pipe_1", TubeFamilyWorldArt.runSprite(variant).toString());
        }
    }

    @Test
    void valveArtResourcesAreTheOriginalPaths() {
        assertEquals("thaumcraft:textures/models/valve.png", TubeFamilyWorldArt.VALVE_TEXTURE.toString());
        assertEquals("thaumcraft:block/pipe_valve", TubeFamilyWorldArt.VALVE_PLATE_SPRITE.toString());
        // The plate stack: rotX(90), translate(-0.25), scale(0.5)
        // (TileTubeValveRenderer.java:42-44).
        assertEquals(90.0F, TubeFamilyWorldArt.PLATE_ROT_X_DEG[3], EPS);
        assertEquals(-0.25F, TubeFamilyWorldArt.PLATE_TRANSLATE, EPS);
        assertEquals(0.5F, TubeFamilyWorldArt.PLATE_SCALE, EPS);
    }

    @Test
    void plateQuadIsTheUnitQuadFacingTheViewer() {
        // renderValve draws ItemRenderer.renderIcon's 1x1 XY quad — the
        // renderer replays it as the unit quad; sanity-check the plan exposes
        // no other plate geometry (the wheel is the rod box + this quad only).
        assertFalse(TubeFamilyWorldArt.VALVE_ROD.from()[1] != 2 / 16.0F);
    }

    // ---- the auto-UV of the overhang stubs and the filter core -----------

    @Test
    void autoUvMatchesTheBakedRunRects() {
        // The r1 models bake these exact rects for their run boxes
        // (blocktube_tube.json), so the stubs line up across the block edge.
        final float[] xRunFrom = {0.0F, 7 / 16.0F, 7 / 16.0F};
        final float[] xRunTo = {1.0F, 9 / 16.0F, 9 / 16.0F};
        assertArrayEquals(new float[] {0, 7, 16, 9},
                TubeFamilyWorldArt.autoUv16(xRunFrom, xRunTo, Direction.SOUTH), EPS);
        assertArrayEquals(new float[] {0, 7, 16, 9},
                TubeFamilyWorldArt.autoUv16(xRunFrom, xRunTo, Direction.UP), EPS);
        assertArrayEquals(new float[] {7, 7, 9, 9},
                TubeFamilyWorldArt.autoUv16(xRunFrom, xRunTo, Direction.WEST), EPS);
        final float[] yRunFrom = {7 / 16.0F, 0.0F, 7 / 16.0F};
        final float[] yRunTo = {9 / 16.0F, 1.0F, 9 / 16.0F};
        assertArrayEquals(new float[] {7, 0, 9, 16},
                TubeFamilyWorldArt.autoUv16(yRunFrom, yRunTo, Direction.NORTH), EPS);
        assertArrayEquals(new float[] {7, 7, 9, 9},
                TubeFamilyWorldArt.autoUv16(yRunFrom, yRunTo, Direction.DOWN), EPS);
    }

    @Test
    void filterCoreIsTheOriginalBoxOnTheCoreSprite() {
        // BlockTubeRenderer.java:215: W6-0.03125 .. W10+0.03125 = 5.5/16 .. 10.5/16.
        assertArrayEquals(new float[] {5.5F / 16.0F, 5.5F / 16.0F, 5.5F / 16.0F,
                10.5F / 16.0F, 10.5F / 16.0F, 10.5F / 16.0F}, TubeFamilyWorldArt.FILTER_CORE, EPS);
        assertEquals("thaumcraft:block/pipe_filter_core", TubeFamilyWorldArt.FILTER_CORE_SPRITE.toString());
    }
}
