package com.jonnyutah12.thaumcraftclassic.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jonnyutah12.thaumcraftclassic.render.art.EtherealBloomWorldArt;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * TC-M7-01-r7d (t_8e43612a): the bloom plan pins the original
 * {@code TileEtherealBloomRenderer} growth arithmetic ({@code :26-57}), the
 * strip UV window and the brightness packing; the source probes pin the BER
 * registration and the three GL states of
 * {@link EtherealBloomRenderTypes}.
 */
class EtherealBloomRenderersTest {

    private static Path repoRoot() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null && !Files.isDirectory(p.resolve("src/main/java"))) {
            p = p.getParent();
        }
        return p;
    }

    private static String source(final String relative) throws Exception {
        return Files.readString(repoRoot()
                .resolve("src/main/java/com/jonnyutah12/thaumcraftclassic").resolve(relative));
    }

    @Test
    void growthScalesPinTheOriginalClamps() {
        // rc1 = growthCounter + partialTick clamped to 100; rc2 to 50; rc3 =
        // clamp(rc1-33); rc4 = clamp(rc1-66). scale1 = rc1/100, scale2 =
        // rc2/60 + 1/6, scale3 = rc3/33, scale4 = rc4/33*0.7.
        float[] s = EtherealBloomWorldArt.scales(0, 0.0F);
        assertEquals(0.0F, s[0], 1.0E-6F);
        assertEquals(0.1666666F, s[1], 1.0E-6F);
        assertEquals(0.0F, s[2], 1.0E-6F);
        assertEquals(0.0F, s[3], 1.0E-6F);
        s = EtherealBloomWorldArt.scales(33, 0.0F);
        assertEquals(0.33F, s[0], 1.0E-6F);
        assertEquals(33.0F / 60.0F + 0.1666666F, s[1], 1.0E-6F);
        assertEquals(0.0F, s[2], 1.0E-6F); // rc3 just enters at rc1 > 33
        s = EtherealBloomWorldArt.scales(100, 0.0F);
        assertEquals(1.0F, s[0], 1.0E-6F);
        assertEquals(1.0F, s[1], 1.0E-6F); // 50/60 + 1/6
        assertEquals(1.0F, s[2], 1.0E-6F);
        assertEquals(0.7F, s[3], 1.0E-6F);
        // The counter keeps ticking past 100 — the clamps hold the art full.
        s = EtherealBloomWorldArt.scales(5000, 0.5F);
        assertEquals(1.0F, s[0], 1.0E-6F);
        assertEquals(0.7F, s[3], 1.0E-6F);
        // partialTick rides rc1 (the original's growthCounter + par8).
        s = EtherealBloomWorldArt.scales(50, 0.5F);
        assertEquals(0.505F, s[0], 1.0E-6F);
    }

    @Test
    void stripUvWindowIsFrameColumnRowSix() {
        assertEquals(0.0F, EtherealBloomWorldArt.stripU0(0), 1.0E-6F);
        assertEquals(1.0F / 32.0F, EtherealBloomWorldArt.stripU1(0), 1.0E-6F);
        assertEquals(31.0F / 32.0F, EtherealBloomWorldArt.stripU0(31), 1.0E-6F);
        assertEquals(1.0F, EtherealBloomWorldArt.stripU1(31), 1.0E-6F);
        assertEquals(6.0F / 32.0F, EtherealBloomWorldArt.stripV0(), 1.0E-6F);
        assertEquals(7.0F / 32.0F, EtherealBloomWorldArt.stripV1(), 1.0E-6F);
    }

    @Test
    void lightsPinTheOriginalBrightnesses() {
        // Strip/capacitor 220 -> 12/12; foliage 200 -> 11/11.
        assertEquals((12 << 20) | (12 << 4), EtherealBloomWorldArt.stripLight());
        assertEquals((11 << 20) | (11 << 4), EtherealBloomWorldArt.foliageLight());
    }

    @Test
    void capacitorBoxIsTheCentredUnitCubeOfModelCube() {
        final var box = EtherealBloomBlockEntityRenderer.CAPACITOR_BOX;
        assertEquals(-0.5F, box.from()[0], 1.0E-6F);
        assertEquals(-0.5F, box.from()[1], 1.0E-6F);
        assertEquals(-0.5F, box.from()[2], 1.0E-6F);
        assertEquals(0.5F, box.to()[0], 1.0E-6F);
        assertEquals(0.5F, box.to()[1], 1.0E-6F);
        assertEquals(0.5F, box.to()[2], 1.0E-6F);
    }

    @Test
    void bloomBerIsRegisteredOnTheMachineSubscriber() throws Exception {
        final String reg = source("client/render/MachineBlockEntityRenderers.java");
        assertTrue(reg.contains("CatalogTaint.BLOOM.get()")
                        && reg.contains("EtherealBloomBlockEntityRenderer::new"),
                "the bloom BER must ride the MOD-bus Dist.CLIENT machine subscriber");
    }

    @Test
    void berReadsTheTileCountersAndReproducesTheMatrixStacks() throws Exception {
        final String ber = source("client/render/EtherealBloomBlockEntityRenderer.java");
        assertTrue(ber.contains("tile.getGrowthCounter()") && ber.contains("tile.getCounter()"),
                "the art is driven by the tile counters");
        // The original's translate/scale table (:69-116).
        assertTrue(ber.contains("0.5F - scale4 / 8.0F, scale1 - scale4 / 6.0F, 0.5F - scale4 / 8.0F"),
                "capacitor translate must match :75");
        assertTrue(ber.contains("scale(scale4 / 4.0F, scale4 / 3.0F, scale4 / 4.0F)"),
                "capacitor scale must match :76");
        assertTrue(ber.contains("pose.translate(0.5F, 0.25F, 0.5F)")
                        && ber.contains("pose.scale(scale3, scale1, scale3)"),
                "first leaf ring must match :81-86");
        assertTrue(ber.contains("pose.translate(0.5F, 0.6F, 0.5F)")
                        && ber.contains("pose.scale(scale4, scale1 * 0.7F, scale4)"),
                "second leaf ring must match :94-100");
        assertTrue(ber.contains("(1.0F - scale1) / 2.0F")
                        && ber.contains("pose.scale(scale2, scale1, scale2)"),
                "stalk raise/scale must match :113-114");
        // The renderQuadCenteredFromIcon UV table with SRG names resolved:
        // (-.5,.5)->(uMax,vMax) — the mirrored icon the rotX(180) flips back.
        assertTrue(ber.contains("vertex(consumer, matrix, -0.5F, 0.5F, uMax, vMax, light)"),
                "centeredQuad must keep the original's mirrored UV table");
    }

    @Test
    void renderTypesSplitTheOriginalGlStates() throws Exception {
        final String types = source("client/render/EtherealBloomRenderTypes.java");
        // Strip: additive + no depth test (glBlendFunc(770,1) + glDisable(2884)).
        assertTrue(types.contains("ADDITIVE_TRANSPARENCY") && types.contains("NO_DEPTH_TEST"),
                "the strip must be additive without depth test");
        // Foliage: plain SRC_ALPHA,ONE_MINUS (blend 771) with culling on.
        assertTrue(types.contains("TRANSLUCENT_TRANSPARENCY") && types.contains("RenderStateShard.CULL"),
                "the foliage quads must blend normally with culling on");
        // Direct sheets: nodes.png and crystalcapacitor.png (published rows).
        assertTrue(types.contains("textures/misc/nodes.png")
                        && types.contains("textures/models/crystalcapacitor.png"),
                "the direct sheets must be the original's paths");
        assertTrue(types.contains("block/purifier_leaves") && types.contains("block/purifier_stalk"),
                "the atlas sprites must be the published purifier icons");
    }

    @Test
    void tileAndBlockJavadocsCloseTheDeferredArt() throws Exception {
        final String tile = source("tiles/TileEtherealBloom.java");
        assertTrue(tile.contains("EtherealBloomBlockEntityRenderer"),
                "the tile javadoc must record that the growth art landed");
        final String plant = source("blocks/BlockCustomPlant.java");
        assertTrue(plant.contains("EtherealBloomBlockEntityRenderer"),
                "the block javadoc must close the BD-62 tile-driven-art deferral");
    }
}
