package com.jonnyutah12.thaumcraftclassic.render.art;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TC-M7-01-r7c (t_2868091e): the reservoir plan pins the original
 * {@code TileEssentiaReservoirRenderer} — the baked shell geometry (the
 * {@code reservoir.obj} in the reference tree, 236 faces), the facing rotation
 * table ({@code TileEssentiaReservoirRenderer.java:78-95}) and the fill-liquid
 * arithmetic ({@code :46-76}).
 */
class ReservoirWorldArtTest {

    @Test
    void shellIsTheBakedObjTriangleList() {
        // reservoir.obj ships 236 triangular faces (the 3ds Max exporter's
        // output); the generator fans them one-for-one.
        assertEquals(236, ReservoirWorldArt.SHELL_TRIANGLES.length / ReservoirWorldArt.FLOATS_PER_TRIANGLE);
        assertEquals(236 * 15, ReservoirWorldArt.SHELL_TRIANGLES.length);
    }

    @Test
    void shellModelSpaceMatchesTheObjBoundingBox() {
        // The OBJ's own space: x/y inside ±0.5044, z spanning 0..0.9375 — the
        // shell stands on its z=0 base and the axis shift centres it afterwards.
        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE;
        float minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
        float minU = Float.MAX_VALUE, maxU = -Float.MAX_VALUE;
        float minV = Float.MAX_VALUE, maxV = -Float.MAX_VALUE;
        for (int tri = 0; tri < ReservoirWorldArt.SHELL_TRIANGLES.length;
                tri += ReservoirWorldArt.FLOATS_PER_TRIANGLE) {
            for (int vertex = 0; vertex < 3; vertex++) {
                final int at = tri + vertex * 5;
                minX = Math.min(minX, ReservoirWorldArt.SHELL_TRIANGLES[at]);
                maxX = Math.max(maxX, ReservoirWorldArt.SHELL_TRIANGLES[at]);
                minY = Math.min(minY, ReservoirWorldArt.SHELL_TRIANGLES[at + 1]);
                maxY = Math.max(maxY, ReservoirWorldArt.SHELL_TRIANGLES[at + 1]);
                minZ = Math.min(minZ, ReservoirWorldArt.SHELL_TRIANGLES[at + 2]);
                maxZ = Math.max(maxZ, ReservoirWorldArt.SHELL_TRIANGLES[at + 2]);
                minU = Math.min(minU, ReservoirWorldArt.SHELL_TRIANGLES[at + 3]);
                maxU = Math.max(maxU, ReservoirWorldArt.SHELL_TRIANGLES[at + 3]);
                minV = Math.min(minV, ReservoirWorldArt.SHELL_TRIANGLES[at + 4]);
                maxV = Math.max(maxV, ReservoirWorldArt.SHELL_TRIANGLES[at + 4]);
            }
        }
        assertEquals(-0.5044F, minX, 1.0E-4F);
        assertEquals(0.5044F, maxX, 1.0E-4F);
        assertEquals(-0.5044F, minY, 1.0E-4F);
        assertEquals(0.5044F, maxY, 1.0E-4F);
        assertEquals(0.0F, minZ, 1.0E-4F);
        assertEquals(0.9375F, maxZ, 1.0E-4F);
        // The vt ships verbatim and stays inside the sheet.
        assertTrue(minU >= 0.0F && maxU <= 1.0F, "u stays in [0,1]");
        assertTrue(minV >= 0.0F && maxV <= 1.0F, "v stays in [0,1]");
    }

    @Test
    void orientationTableMatchesTranslateFromOrientation() {
        // TileEssentiaReservoirRenderer.java:80-92, ForgeDirection ordinals:
        // DOWN -90 about X, UP +90 about X, NORTH identity, SOUTH 180 about Y,
        // WEST +90 about Y, EAST -90 about Y.
        assertArrayEquals(new double[] {1, 0, 0, -90}, ReservoirWorldArt.orientationRotation(
                net.minecraft.core.Direction.DOWN));
        assertArrayEquals(new double[] {1, 0, 0, 90}, ReservoirWorldArt.orientationRotation(
                net.minecraft.core.Direction.UP));
        assertArrayEquals(new double[] {0, 0, 0, 0}, ReservoirWorldArt.orientationRotation(
                net.minecraft.core.Direction.NORTH));
        assertArrayEquals(new double[] {0, 1, 0, 180}, ReservoirWorldArt.orientationRotation(
                net.minecraft.core.Direction.SOUTH));
        assertArrayEquals(new double[] {0, 1, 0, 90}, ReservoirWorldArt.orientationRotation(
                net.minecraft.core.Direction.WEST));
        assertArrayEquals(new double[] {0, 1, 0, -90}, ReservoirWorldArt.orientationRotation(
                net.minecraft.core.Direction.EAST));
    }

    private static void assertArrayEquals(final double[] expected, final double[] actual) {
        assertEquals(expected.length, actual.length);
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], actual[i], 1.0E-9);
        }
    }

    @Test
    void axisShiftIsTheOriginalsHalfBlockBackStep() {
        assertEquals(-0.5, ReservoirWorldArt.AXIS_SHIFT, 0.0);
    }

    @Test
    void fillLevelAndLiquidTopMatchRenderLiquid() {
        // (float) visSize() / maxAmount, then setRenderBounds(W3, W3, W3, W13,
        // W3 + W10*level, W13) — TileEssentiaReservoirRenderer.java:54-57.
        assertEquals(0.0F, ReservoirWorldArt.fillLevel(0, 256), 0.0F);
        assertEquals(0.25F, ReservoirWorldArt.fillLevel(64, 256), 0.0F);
        assertEquals(1.0F, ReservoirWorldArt.fillLevel(256, 256), 0.0F);
        assertEquals(3.0F / 16.0F, ReservoirWorldArt.liquidTop(0.0F), 1.0E-6F);
        assertEquals(8.0F / 16.0F, ReservoirWorldArt.liquidTop(0.5F), 1.0E-6F);
        assertEquals(13.0F / 16.0F, ReservoirWorldArt.liquidTop(1.0F), 1.0E-6F);
    }

    @Test
    void liquidLightAndAlphaMatchTheTessellatorSetup() {
        // t.setBrightness(200): both 1.7.10 lightmap channels at 200/255 — 11
        // on the port's 0-15 scale, packed sky<<20 | block<<4 (the
        // CrystalWorldArt.lightChannel translation).
        assertEquals(11, ReservoirWorldArt.LIQUID_BRIGHTNESS * 15 / 255);
        assertEquals((11 << 20) | (11 << 4), ReservoirWorldArt.liquidLight());
        // glColor4f(cr, cg, cb, 0.9F) — :60.
        assertEquals(Math.round(0.9F * 255.0F), ReservoirWorldArt.LIQUID_ALPHA);
    }

    @Test
    void liquidSpriteIsTheJarIconFromTheBlockAtlas() {
        // BlockJar.java:59 — iconLiquid resolves to thaumcraft:animatedglow;
        // the original bound the block atlas and drew that icon on all faces.
        assertEquals("thaumcraft:block/animatedglow", ReservoirWorldArt.LIQUID_SPRITE.toString());
    }

    @Test
    void shellSheetIsTheDirectPathModelsSheet() {
        // textures/models/ is scanned by no stock atlas — the direct-path
        // mechanism the crystallizer housing records.
        assertEquals("thaumcraft:textures/models/reservoir.png", ReservoirWorldArt.SHELL_TEXTURE.toString());
    }
}
