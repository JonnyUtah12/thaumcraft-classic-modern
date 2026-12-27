package com.jonnyutah12.thaumcraftclassic.render.art;

import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * TC-M7-01-r7 (t_b53c8766): the machine world-art plans are pure data/math,
 * so the unit arms pin the geometry and animation math without a client —
 * the legacy box unwrap, the centrifuge/bellows transcription, the
 * crystallizer orientation table and glow, and the vent geometry.
 */
class MachineWorldArtTest {

    private static final float EPS = 1.0E-4F;

    // ---- the legacy ModelBox unwrap (LegacyBoxArt) --------------------------

    @Test
    void legacyBoxUnwrapMatchesTheVanillaQuadList() {
        // A 16x16x16 box at texOff (0,0) on a 64x64 sheet: every face rect is
        // 16x16 and the six rects tile the strip u 0..64, v 0..32 exactly as
        // the 1.7.10 ModelBox constructor lays them out.
        final var box = LegacyBoxArt.legacyBox(0, 0, 0, 0, 0, 16, 16, 16, 64, 64);
        assertArrayEquals(new float[] {0.25F, 0.0F, 0.5F, 0.25F}, box.uvDown(), EPS);   // (d,v)-(d+w,v+d)
        assertArrayEquals(new float[] {0.5F, 0.0F, 0.75F, 0.25F}, box.uvUp(), EPS);     // (d+w,v)-(d+2w,v+d)
        assertArrayEquals(new float[] {0.25F, 0.25F, 0.5F, 0.5F}, box.uvNorth(), EPS);  // (d,v+d)-(d+w,v+d+h)
        assertArrayEquals(new float[] {0.75F, 0.25F, 1.0F, 0.5F}, box.uvSouth(), EPS);  // (d+w+d,v+d)-(2d+2w,v+d+h)
        assertArrayEquals(new float[] {0.0F, 0.25F, 0.25F, 0.5F}, box.uvWest(), EPS);   // (u,v+d)-(u+d,v+d+h)
        assertArrayEquals(new float[] {0.5F, 0.25F, 0.75F, 0.5F}, box.uvEast(), EPS);   // (d+w,v+d)-(d+w+d,v+d+h)
    }

    @Test
    void legacyBoxExtentsArePixelOverSixteen() {
        final var box = LegacyBoxArt.legacyBox(0, 0, -4, -8, -4, 8, 4, 8, 64, 32);
        assertArrayEquals(new float[] {-0.25F, -0.5F, -0.25F}, box.from(), EPS);
        assertArrayEquals(new float[] {0.25F, -0.25F, 0.25F}, box.to(), EPS);
    }

    // ---- the centrifuge -------------------------------------------------------

    @Test
    void centrifugeSplitsStaticAndSpinBoxes() {
        assertEquals(2, CentrifugeWorldArt.STATIC_BOXES.length);
        assertEquals(4, CentrifugeWorldArt.SPIN_BOXES.length);
        // The housing halves mirror about the block centre (Top y -8..-4 px,
        // Bottom y 4..8 px — ModelCentrifuge.java:34-44).
        assertArrayEquals(new float[] {-0.25F, -0.5F, -0.25F}, CentrifugeWorldArt.TOP.from(), EPS);
        assertArrayEquals(new float[] {-0.25F, 0.25F, -0.25F}, CentrifugeWorldArt.BOTTOM.from(), EPS);
        // The core is the 3x8x3 centre post (ModelCentrifuge.java:30-33).
        assertArrayEquals(new float[] {-1.5F / 16.0F, -0.25F, -1.5F / 16.0F}, CentrifugeWorldArt.CORE.from(), EPS);
    }

    // ---- the bellows ----------------------------------------------------------

    @Test
    void bellowsOrientationTransformMatchesTheOriginalStack() {
        // TileBellowsRenderer.java:20-34 — DOWN translate(0,1,-1)+rotX(90),
        // NORTH rotY(180), SOUTH identity, WEST rotY(270), EAST rotY(90).
        assertArrayEquals(new double[] {0, 1, -1, 1, 0, 0, 90},
                BellowsWorldArt.orientationTransform(Direction.DOWN), EPS);
        assertArrayEquals(new double[] {0, 1, 1, 1, 0, 0, 270},
                BellowsWorldArt.orientationTransform(Direction.UP), EPS);
        assertArrayEquals(new double[] {0, 0, 0, 0, 1, 0, 180},
                BellowsWorldArt.orientationTransform(Direction.NORTH), EPS);
        assertArrayEquals(new double[] {0, 0, 0, 0, 0, 0, 0},
                BellowsWorldArt.orientationTransform(Direction.SOUTH), EPS);
        assertArrayEquals(new double[] {0, 0, 0, 0, 1, 0, 270},
                BellowsWorldArt.orientationTransform(Direction.WEST), EPS);
        assertArrayEquals(new double[] {0, 0, 0, 0, 1, 0, 90},
                BellowsWorldArt.orientationTransform(Direction.EAST), EPS);
    }

    @Test
    void bellowsScaleFormulasAreVerbatim() {
        // tscale = 0.125 + inflation * 0.875 (:44); bag y = (inflation+0.1)/2 (:55).
        assertEquals(1.0F, BellowsWorldArt.plankSpan(1.0F), EPS);
        assertEquals(0.125F, BellowsWorldArt.plankSpan(0.0F), EPS);
        assertEquals(0.55F, BellowsWorldArt.bagYScale(1.0F), EPS);
        assertEquals(0.225F, BellowsWorldArt.bagYScale(0.35F), EPS);
    }

    @Test
    void bellowsPlankPivotsAreTheModelConstructor() {
        // ModelBellows.java:17-43: BottomPlank (0,22,0), MiddlePlank (0,16,0),
        // TopPlank (0,8,0), Nozzle (0,16,6); the renderer overrides the bag.
        assertArrayEquals(new float[] {0, 22, 0}, BellowsWorldArt.BOTTOM_PLANK.rotationPoint(), EPS);
        assertArrayEquals(new float[] {0, 16, 0}, BellowsWorldArt.MIDDLE_PLANK.rotationPoint(), EPS);
        assertArrayEquals(new float[] {0, 8, 0}, BellowsWorldArt.TOP_PLANK.rotationPoint(), EPS);
        assertArrayEquals(new float[] {0, 16, 6}, BellowsWorldArt.NOZZLE.rotationPoint(), EPS);
        assertArrayEquals(new float[] {0, 0.5F, 0}, BellowsWorldArt.BAG_RENDER_PIVOT, EPS);
    }

    // ---- the crystallizer -------------------------------------------------------

    @Test
    void crystalizerOrientationRotationMatchesTheOriginal() {
        // TileEssentiaCrystalizerRenderer.java:59-75: NORTH (ordinal 2) is the
        // identity (the `orientation != 2` fall-through), SOUTH rotates 180.
        assertArrayEquals(new double[] {0, 0, 0, 0},
                CrystalizerWorldArt.orientationRotation(Direction.NORTH), EPS);
        assertArrayEquals(new double[] {0, 1, 0, 180},
                CrystalizerWorldArt.orientationRotation(Direction.SOUTH), EPS);
        assertArrayEquals(new double[] {1, 0, 0, -90},
                CrystalizerWorldArt.orientationRotation(Direction.DOWN), EPS);
        assertArrayEquals(new double[] {1, 0, 0, 90},
                CrystalizerWorldArt.orientationRotation(Direction.UP), EPS);
        assertArrayEquals(new double[] {0, 1, 0, 90},
                CrystalizerWorldArt.orientationRotation(Direction.WEST), EPS);
        assertArrayEquals(new double[] {0, 1, 0, -90},
                CrystalizerWorldArt.orientationRotation(Direction.EAST), EPS);
    }

    @Test
    void crystalizerGlowIsTheOriginalPulse() {
        // sin((ticks + q*10)/2) * 0.05 + 0.95 (:47) — base 0.95, ±0.05.
        assertEquals(0.95F, CrystalizerWorldArt.glow(0.0F, 0), EPS);
        assertEquals(1.0F, CrystalizerWorldArt.glow((float) (Math.PI), 0), 1.0E-3F);
        assertEquals(0.9F, CrystalizerWorldArt.glow((float) -Math.PI, 0), 1.0E-3F);
    }

    @Test
    void crystalizerVentGeometryThrowsOppositeTheFacing() {
        // facing DOWN → the mote leaves UP: centre + jitter + opposite/2.1,
        // velocity opposite/4 + jitter (TileEssentiaCrystalizer.java:280-299).
        final double[] g = CrystalizerWorldArt.ventGeometry(10.5, 20.5, 30.5, Direction.DOWN,
                0.05, 0.05, 0.05, 0.02, 0.02, 0.02);
        assertEquals(10.55, g[0], 1.0E-9);
        assertEquals(20.5 + 1.0 / 2.1 + 0.05, g[1], 1.0E-9);
        assertEquals(30.55, g[2], 1.0E-9);
        assertEquals(0.02, g[3], 1.0E-9);
        assertEquals(0.25 + 0.02, g[4], 1.0E-9);
        assertEquals(0.02, g[5], 1.0E-9);
    }

    @Test
    void crystalizerTriangleArraysAreWholeTriangles() {
        assertEquals(0, CrystalizerWorldArt.HOUSING_TRIANGLES.length % CrystalizerWorldArt.FLOATS_PER_TRIANGLE);
        assertEquals(0, CrystalizerWorldArt.CRYSTAL_TRIANGLES.length % CrystalizerWorldArt.FLOATS_PER_TRIANGLE);
        // The javadoc's census: 398 housing tris, 16 crystal tris.
        assertEquals(398, CrystalizerWorldArt.HOUSING_TRIANGLES.length / CrystalizerWorldArt.FLOATS_PER_TRIANGLE);
        assertEquals(16, CrystalizerWorldArt.CRYSTAL_TRIANGLES.length / CrystalizerWorldArt.FLOATS_PER_TRIANGLE);
    }
}
