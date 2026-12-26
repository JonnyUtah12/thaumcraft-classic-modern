package com.jonnyutah12.thaumcraftclassic.render.art;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TC-M7-01-r7b (t_990609a0): the eldritch trio plan pins the originals'
 * arithmetic — the lock's column loop bounds and width oscillation
 * ({@code TileEldritchLockRenderer.java:57-75}), the tablet yaw table
 * ({@code :81-92}), the portal's open-animation scales and frame clock
 * ({@code TileEldritchPortalRenderer.java:27-34, :53-55}), the shell's plane
 * coordinates ({@code TileEldritchNothingRenderer} offsets) and the
 * {@code ModelCube} box ({@code ModelCube.java:14-21}).
 */
class EldritchWorldArtTest {

    @Test
    void cubeColumnLimitMatchesTheOriginalsIntegerDivision() {
        // a < 5 - (count + u*5)/20 — Java truncates toward zero, so the
        // disarmed lock (-1) still draws four cubes per rotation.
        assertEquals(5, EldritchWorldArt.cubeColumnLimit(-1, 0));
        assertEquals(5, EldritchWorldArt.cubeColumnLimit(0, 0));
        assertEquals(4, EldritchWorldArt.cubeColumnLimit(20, 0));
        assertEquals(0, EldritchWorldArt.cubeColumnLimit(100, 0));
        assertEquals(0, EldritchWorldArt.cubeColumnLimit(100, 3));
        // The limit is exclusive: (0 + 3*5)/20 truncates to 0, so the loop
        // runs a = 1..4 — four cubes — even though the limit reads 5.
        assertEquals(5, EldritchWorldArt.cubeColumnLimit(0, 3));
    }

    @Test
    void cubeWidthOscillatesAndLiftsTheEndSteps() {
        // Interior steps ride sin(...)*0.1 (|w| <= 0.1); steps 1 and 4 ride
        // w/2 + 0.2 (0.15..0.25).
        for (float clock = 0.0F; clock < 40.0F; clock += 0.5F) {
            final float mid = EldritchWorldArt.cubeWidth(clock, 2, 1);
            assertTrue(Math.abs(mid) <= 0.1F + 1.0E-5F, "interior step stays in the sine band");
            final float end = EldritchWorldArt.cubeWidth(clock, 1, 0);
            assertTrue(end >= 0.15F - 1.0E-5F && end <= 0.25F + 1.0E-5F,
                    "the first step rides the lifted half-amplitude");
            final float last = EldritchWorldArt.cubeWidth(clock, 4, 3);
            assertTrue(last >= 0.15F - 1.0E-5F && last <= 0.25F + 1.0E-5F,
                    "the last step rides the same lifted band");
        }
    }

    @Test
    void cubeColumnHeightStepsByHalfBlocks() {
        assertEquals(0.75F, EldritchWorldArt.cubeColumnHeight(1), 1.0E-5F);
        assertEquals(2.25F, EldritchWorldArt.cubeColumnHeight(4), 1.0E-5F);
    }

    @Test
    void cubeBoxIsTheModelCubeOnThe64Sheet() {
        // ModelCube(0): addBox(-8,-8,-8,16,16,16) on a 64x64 sheet — the
        // legacyBox unwrap the lane verified against ModelBox.
        final var box = EldritchWorldArt.CUBE_BOX;
        assertEquals(-0.5F, box.from()[0], 1.0E-5F);
        assertEquals(0.5F, box.to()[0], 1.0E-5F);
        assertEquals(0.5F, box.to()[1], 1.0E-5F);
        assertEquals(0.5F, box.to()[2], 1.0E-5F);
        // UP (u+d+w, v)-(u+d+2w, v+d) = (32,0)-(48,16) on 64.
        assertEquals(0.5F, box.uvUp()[0], 1.0E-5F);
        assertEquals(0.75F, box.uvUp()[2], 1.0E-5F);
        assertEquals(0.25F, box.uvUp()[3], 1.0E-5F);
        // DOWN (u+d, v)-(u+d+w, v+d) = (16,0)-(32,16).
        assertEquals(0.25F, box.uvDown()[0], 1.0E-5F);
        assertEquals(0.5F, box.uvDown()[2], 1.0E-5F);
    }

    @Test
    void tabletYawTableMatchesTheOriginalSwitch() {
        assertEquals(180.0F, EldritchWorldArt.tabletYawDegrees(2), 0.0F);
        assertEquals(0.0F, EldritchWorldArt.tabletYawDegrees(3), 0.0F);
        assertEquals(270.0F, EldritchWorldArt.tabletYawDegrees(4), 0.0F);
        assertEquals(90.0F, EldritchWorldArt.tabletYawDegrees(5), 0.0F);
        assertEquals(0.0F, EldritchWorldArt.tabletYawDegrees(0), 0.0F);
        assertEquals(0.0F, EldritchWorldArt.tabletYawDegrees(1), 0.0F);
    }

    @Test
    void tunnelPlaneOnlyForHorizontalFacings() {
        assertFalse(EldritchWorldArt.lockHasTunnelPlane(0));
        assertFalse(EldritchWorldArt.lockHasTunnelPlane(1));
        for (int facing = 2; facing <= 5; facing++) {
            assertTrue(EldritchWorldArt.lockHasTunnelPlane(facing));
        }
    }

    @Test
    void shellPlanesSitOnTheExposedNeighbourBoundary() {
        // The original's offsets: 0.0 for the -axis neighbours (DOWN/NORTH/
        // WEST), 1.0 for the +axis ones (UP/SOUTH/EAST).
        assertEquals(0.0F, EldritchWorldArt.shellPlaneCoordinate(
                net.minecraft.core.Direction.DOWN), 0.0F);
        assertEquals(0.0F, EldritchWorldArt.shellPlaneCoordinate(
                net.minecraft.core.Direction.NORTH), 0.0F);
        assertEquals(0.0F, EldritchWorldArt.shellPlaneCoordinate(
                net.minecraft.core.Direction.WEST), 0.0F);
        assertEquals(1.0F, EldritchWorldArt.shellPlaneCoordinate(
                net.minecraft.core.Direction.UP), 0.0F);
        assertEquals(1.0F, EldritchWorldArt.shellPlaneCoordinate(
                net.minecraft.core.Direction.SOUTH), 0.0F);
        assertEquals(1.0F, EldritchWorldArt.shellPlaneCoordinate(
                net.minecraft.core.Direction.EAST), 0.0F);
    }

    @Test
    void portalScalesRideTheOriginalsIntegerCast() {
        // e = (int) min(5, opencount + f); scale = e/5 — the cast truncates,
        // and a fresh portal (opencount -1) starts inverted.
        assertEquals(-0.2F, EldritchWorldArt.portalScale(-1, 0.0F), 1.0E-5F);
        assertEquals(0.0F, EldritchWorldArt.portalScale(0, 0.0F), 1.0E-5F);
        assertEquals(0.6F, EldritchWorldArt.portalScale(3, 0.5F), 1.0E-5F);
        assertEquals(1.0F, EldritchWorldArt.portalScale(5, 0.0F), 1.0E-5F);
        assertEquals(1.0F, EldritchWorldArt.portalScale(100, 0.0F), 1.0E-5F);
        assertEquals(0.5F, EldritchWorldArt.portalScaleY(15, 0.0F), 1.0E-5F);
        assertEquals(1.0F, EldritchWorldArt.portalScaleY(30, 0.0F), 1.0E-5F);
        assertEquals(1.0F, EldritchWorldArt.portalScaleY(100, 0.0F), 1.0E-5F);
    }

    @Test
    void portalFrameClocksTwentyFramesPerSecond() {
        assertEquals(0, EldritchWorldArt.portalFrame(0L));
        assertEquals(1, EldritchWorldArt.portalFrame(EldritchWorldArt.PORTAL_FRAME_NANOS));
        assertEquals(15, EldritchWorldArt.portalFrame(15L * EldritchWorldArt.PORTAL_FRAME_NANOS));
        assertEquals(0, EldritchWorldArt.portalFrame(16L * EldritchWorldArt.PORTAL_FRAME_NANOS));
        assertEquals(0.25F, EldritchWorldArt.portalFrameU0(4), 1.0E-5F);
        assertEquals(0.0625F, EldritchWorldArt.PORTAL_FRAME_U_STEP, 0.0F);
    }

    @Test
    void sharedConstantsMatchTheOriginalsLiterals() {
        assertEquals(512.0, EldritchWorldArt.INRANGE_DISTANCE_SQ, 0.0);
        assertEquals(50L, EldritchWorldArt.TICK_INTERVAL_MS);
        assertEquals(220, EldritchWorldArt.PORTAL_ALPHA);
        assertEquals(180, EldritchWorldArt.FIELD32_ALPHA);
        assertEquals(128, EldritchWorldArt.FIELD32_TINT);
        assertEquals(0.525F, EldritchWorldArt.TABLET_OFFSET, 0.0F);
        assertEquals(0.285F, EldritchWorldArt.TABLET_Y, 0.0F);
        assertEquals(2.25, EldritchWorldArt.LOCK_RENDER_INFLATE, 0.0);
        assertEquals(-2.0F, EldritchWorldArt.LOCK_PLANE_MIN, 0.0F);
        assertEquals(3.0F, EldritchWorldArt.LOCK_PLANE_MAX, 0.0F);
    }
}
