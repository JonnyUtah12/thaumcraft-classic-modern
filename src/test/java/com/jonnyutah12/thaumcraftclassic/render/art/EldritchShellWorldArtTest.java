package com.jonnyutah12.thaumcraftclassic.render.art;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TC-M7-01-r9 (t_4b74e109): the eldritch shell plan pins the originals'
 * literals — the obelisk bob formula, the cap/obelisk rotations, the eye
 * transform and threshold, the crab-vent facing table, the plane offsets and
 * the baked OBJ geometry — so a drift from {@code TileEldritchCapRenderer.java}
 * / {@code TileEldritchObeliskRenderer.java} /
 * {@code TileEldritchCrabSpawnerRenderer.java} reddens a unit arm, not a
 * playtest. The expectations are the ORIGINAL's literals, never the port's
 * constants (the tautology rule from the gate skill).
 */
class EldritchShellWorldArtTest {

    // ------------------------------------------------------------- obelisk bob

    @Test
    void obeliskBobIsTheOriginalsSineFormula() {
        // TileEldritchObeliskRenderer.java:45-47:
        //   bob = MathHelper.sin(count / 10.0F) * 0.1F + 0.1F
        // The port rides Mth.sin (the platform's table sine); the tolerance
        // covers the table's approximation error (~1e-4) while a drift in the
        // divisor (10), the amplitude (0.1) or the lift (0.1) moves the value
        // by 1e-2 or more and reddens this arm.
        for (final float clock : new float[] {0.0F, 1.0F, 5.0F, 15.7F, 33.3F, 100.0F, 1234.5F}) {
            final float expected = (float) Math.sin(clock / 10.0F) * 0.1F + 0.1F;
            assertEquals(expected, EldritchShellWorldArt.obeliskBob(clock), 1.0E-4F,
                    "bob at clock " + clock + " must be sin(clock/10)*0.1+0.1");
        }
        assertEquals(0.1F, EldritchShellWorldArt.obeliskBob(0.0F), 1.0E-6F,
                "sin(0) = 0 leaves the 0.1 lift");
        // The formula's range is [0, 0.2] — never negative (the column never
        // sinks below y+1).
        for (int t = 0; t < 630; t++) {
            final float bob = EldritchShellWorldArt.obeliskBob(t / 10.0F * (float) Math.PI);
            assertTrue(bob >= -1.0E-6F && bob <= 0.2F + 1.0E-6F, "bob out of [0, 0.2]: " + bob);
        }
    }

    @Test
    void obeliskColumnConstantsMatchTheOriginalsLiterals() {
        assertEquals(1.0F, EldritchShellWorldArt.OBELISK_COLUMN_BASE_Y,
                "planes ride y + 1.0 + bob (ObeliskRenderer.java:50)");
        assertEquals(3.0F, EldritchShellWorldArt.OBELISK_PLANE_HEIGHT,
                "every drawPlane* gets height 3 (:50-53)");
        assertEquals(4.0F, EldritchShellWorldArt.OBELISK_TOP_CAP_Y,
                "the top cap rides y + 4.0 + bob (:95)");
        assertEquals(0.01F, EldritchShellWorldArt.OBELISK_PLANE_NEG_OFFSET,
                "drawPlaneZNeg/XNeg use offset 0.01F");
        assertEquals(0.99F, EldritchShellWorldArt.OBELISK_PLANE_POS_OFFSET,
                "drawPlaneZPos/XPos use offset 0.99F");
        assertEquals(4, EldritchShellWorldArt.OBELISK_SIDES,
                "four sides, four planes (:50-53, :79)");
        assertEquals(5, EldritchShellWorldArt.OBELISK_LIGHT_SAMPLE_Y,
                "the lightmap unit is set from y + 5 (:65)");
        assertEquals(5.0, EldritchShellWorldArt.OBELISK_RENDER_HEIGHT,
                "the render box spans y..y+5 (TileEldritchObelisk.java:24-28)");
        assertEquals(128, EldritchShellWorldArt.OBELISK_FIELD32_TINT,
                "the else-branch quad is grey 0.5 (:189 setColor(0.5F, ...))");
        assertEquals(255, EldritchShellWorldArt.OBELISK_FIELD32_ALPHA,
                "the else-branch alpha is 1.0 — NOT the lock's 180");
    }

    // ------------------------------------------------------------- cap shell

    @Test
    void capRotationsMatchTheOriginalsGlRotatedCalls() {
        // TileEldritchCapRenderer.java:52 glRotated(90, -1, 0, 0) == -90 about +X.
        assertEquals(-90.0F, EldritchShellWorldArt.CAP_TILT_DEGREES,
                "the standalone cap tilts glRotated(90, -1, 0, 0)");
        // TileEldritchObeliskRenderer.java:90 glRotated(90, 1, 0, 0) == +90 about +X.
        assertEquals(90.0F, EldritchShellWorldArt.OBELISK_LOWER_CAP_TILT_DEGREES,
                "the obelisk's lower cap tilts glRotated(90, 1, 0, 0)");
    }

    @Test
    void eyeTransformMatchesTheOriginalLoop() {
        // TileEldritchCapRenderer.java:67-70.
        assertEquals(0.46F, EldritchShellWorldArt.EYE_OFFSET_X, 1.0E-6F, "glTranslatef(0.46F, ...)");
        assertEquals(0.2F, EldritchShellWorldArt.EYE_OFFSET_Y, 1.0E-6F, "glTranslatef(..., 0.2F, ...)");
        assertEquals(90.0F, EldritchShellWorldArt.EYE_YAW_STEP_DEGREES, "glRotated(a * 90, 0, 1, 0)");
        assertEquals(90.0F, EldritchShellWorldArt.EYE_SPIN_DEGREES, "glRotated(90.0, 0, 1, 0)");
        assertEquals(-18.0F, EldritchShellWorldArt.EYE_TILT_DEGREES, "glRotated(18.0, -1, 0, 0)");
    }

    @Test
    void eyeThresholdIsStrictlyPositive() {
        // TileEldritchCapRenderer.java:55 gates on getEyes() > 0 and :65 loops
        // exactly getEyes() times.
        assertEquals(0, EldritchShellWorldArt.eyeDrawCount(0), "zero eyes draw nothing");
        assertEquals(0, EldritchShellWorldArt.eyeDrawCount(-1), "a negative count draws nothing");
        assertEquals(1, EldritchShellWorldArt.eyeDrawCount(1));
        assertEquals(4, EldritchShellWorldArt.eyeDrawCount(4), "the altar tops out at four eyes");
    }

    // ------------------------------------------------------------ crab vent

    @Test
    void crabVentFacingTableMatchesTheOriginal() {
        // TileEldritchCrabSpawnerRenderer.java:32-47 (ForgeDirection ordinals
        // == 1.21.1 Direction ordinals).
        assertArrayEquals(new float[] {1.0F, 0.0F, 0.0F, 90.0F},
                EldritchShellWorldArt.crabVentRotationDegrees(0), "DOWN: +90 about X");
        assertArrayEquals(new float[] {1.0F, 0.0F, 0.0F, -90.0F},
                EldritchShellWorldArt.crabVentRotationDegrees(1), "UP: -90 about X");
        assertArrayEquals(new float[] {0.0F, 1.0F, 0.0F, 180.0F},
                EldritchShellWorldArt.crabVentRotationDegrees(2), "NORTH: 180 about Y");
        assertArrayEquals(new float[] {0.0F, 0.0F, 0.0F, 0.0F},
                EldritchShellWorldArt.crabVentRotationDegrees(3), "SOUTH: no rotation (model default)");
        assertArrayEquals(new float[] {0.0F, 1.0F, 0.0F, -90.0F},
                EldritchShellWorldArt.crabVentRotationDegrees(4), "WEST: -90 about Y");
        assertArrayEquals(new float[] {0.0F, 1.0F, 0.0F, 90.0F},
                EldritchShellWorldArt.crabVentRotationDegrees(5), "EAST: +90 about Y");
        assertArrayEquals(new float[] {0.0F, 0.0F, 0.0F, 0.0F},
                EldritchShellWorldArt.crabVentRotationDegrees(99), "an unknown facing draws unrotated");
    }

    private static void assertArrayEquals(final float[] expected, final float[] actual, final String why) {
        assertEquals(expected.length, actual.length, why);
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], actual[i], 1.0E-6F, why + " (component " + i + ")");
        }
    }

    // -------------------------------------------------------------- geometry

    @Test
    void bakedArraysAreWholeTrianglesWithTheOriginalsCounts() {
        assertEquals(0, EldritchShellWorldArt.CAP_TRIANGLES.length % EldritchShellWorldArt.FLOATS_PER_TRIANGLE);
        assertEquals(0, EldritchShellWorldArt.CRAB_VENT_TRIANGLES.length % EldritchShellWorldArt.FLOATS_PER_TRIANGLE);
        // obelisk_cap.obj "Cap": 20 faces; crabvent.obj "Vent": 320 faces.
        assertEquals(20, EldritchShellWorldArt.CAP_TRIANGLES.length / EldritchShellWorldArt.FLOATS_PER_TRIANGLE);
        assertEquals(320, EldritchShellWorldArt.CRAB_VENT_TRIANGLES.length / EldritchShellWorldArt.FLOATS_PER_TRIANGLE);
    }

    @Test
    void capShellSpansTheObjExtents() {
        // obelisk_cap.obj: the Cap group spans x/y -0.5..0.5 and z 0..0.8
        // (the base square at z=0, the tip seam at z=0.8).
        final float[] tris = EldritchShellWorldArt.CAP_TRIANGLES;
        float minZ = Float.MAX_VALUE;
        float maxZ = -Float.MAX_VALUE;
        for (int at = 0; at < tris.length; at += EldritchShellWorldArt.FLOATS_PER_TRIANGLE) {
            for (int v = 0; v < 3; v++) {
                final float x = tris[at + v * 5], y = tris[at + v * 5 + 1], z = tris[at + v * 5 + 2];
                assertTrue(x >= -0.5F - 1.0E-4F && x <= 0.5F + 1.0E-4F, "cap x out of [-0.5, 0.5]: " + x);
                assertTrue(y >= -0.5F - 1.0E-4F && y <= 0.5F + 1.0E-4F, "cap y out of [-0.5, 0.5]: " + y);
                assertTrue(z >= -1.0E-4F && z <= 0.8F + 1.0E-4F, "cap z out of [0, 0.8]: " + z);
                minZ = Math.min(minZ, z);
                maxZ = Math.max(maxZ, z);
            }
        }
        assertEquals(0.0F, minZ, 1.0E-4F, "the base square sits at z = 0");
        assertEquals(0.8F, maxZ, 1.0E-4F, "the tip seam sits at z = 0.8");
    }

    @Test
    void capFirstTriangleIsTheObjBaseSquare() {
        // obelisk_cap.obj face 1: f 1/1 2/2 3/3 — v1 (-0.5,-0.5,0) vt1 (0,0.5),
        // v2 (-0.5,0.5,0) vt2 (0,0), v3 (0.5,0.5,0) vt3 (0.5,0).
        final float[] t = EldritchShellWorldArt.CAP_TRIANGLES;
        assertEquals(-0.5F, t[0], 1.0E-4F);
        assertEquals(-0.5F, t[1], 1.0E-4F);
        assertEquals(0.0F, t[2], 1.0E-4F);
        assertEquals(0.0F, t[3], 1.0E-4F);
        assertEquals(0.5F, t[4], 1.0E-4F);
        assertEquals(-0.5F, t[5], 1.0E-4F);
        assertEquals(0.5F, t[6], 1.0E-4F);
        assertEquals(0.0F, t[7], 1.0E-4F);
        assertEquals(0.0F, t[8], 1.0E-4F);
        assertEquals(0.0F, t[9], 1.0E-4F);
        assertEquals(0.5F, t[10], 1.0E-4F);
        assertEquals(0.5F, t[11], 1.0E-4F);
        assertEquals(0.0F, t[12], 1.0E-4F);
        assertEquals(0.5F, t[13], 1.0E-4F);
        assertEquals(0.0F, t[14], 1.0E-4F);
    }

    @Test
    void ventShellStaysInsideTheModelEnvelope() {
        // crabvent.obj spans the cell (-0.5..0.5 per axis) with the vent lip
        // standing proud of the +Z face up to z = 0.7295 — the renderer
        // centres it at 0.5,0.5,0.5, so the shell may bulge out of the cell.
        final float[] tris = EldritchShellWorldArt.CRAB_VENT_TRIANGLES;
        for (int at = 0; at < tris.length; at += EldritchShellWorldArt.FLOATS_PER_TRIANGLE) {
            for (int v = 0; v < 3; v++) {
                for (int c = 0; c < 3; c++) {
                    final float f = tris[at + v * 5 + c];
                    assertTrue(f >= -0.5F - 1.0E-4F && f <= 0.75F,
                            "vent model space must stay in -0.5..0.75, got " + f);
                }
            }
        }
    }

    // -------------------------------------------------------------- textures

    @Test
    void texturePathsAreTheOriginalsBindings() {
        assertEquals("thaumcraft:textures/models/obelisk_cap.png",
                EldritchShellWorldArt.CAP_TEXTURE.toString());
        assertEquals("thaumcraft:textures/models/obelisk_cap_altar.png",
                EldritchShellWorldArt.CAP_ALTAR_TEXTURE.toString());
        assertEquals("thaumcraft:textures/models/obelisk_cap_2.png",
                EldritchShellWorldArt.CAP_OUTER_TEXTURE.toString());
        assertEquals("thaumcraft:textures/models/obelisk_side.png",
                EldritchShellWorldArt.SIDE_TEXTURE.toString());
        assertEquals("thaumcraft:textures/models/obelisk_side_2.png",
                EldritchShellWorldArt.SIDE_OUTER_TEXTURE.toString());
        assertEquals("thaumcraft:textures/models/crabvent.png",
                EldritchShellWorldArt.CRAB_VENT_TEXTURE.toString());
    }
}
