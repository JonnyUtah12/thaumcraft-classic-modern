package com.jonnyutah12.thaumcraftclassic.client.render;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * TC-M7-01-r7c (t_2868091e): the essentia reservoir renderer is wired where
 * NeoForge 21.1 will actually call it. The registration event cannot be
 * observed on a dedicated server (the game-test harness never fires
 * {@code EntityRenderersEvent.RegisterRenderers} — the
 * {@code MachineBlockEntityRenderersTest} records), so the wiring is asserted
 * at the source level: the MOD-bus + Dist.CLIENT attributes (D-023 rule 6 /
 * D-024 bus rule 3), the reservoir tile-type registration, and the renderer's
 * client seams (the 50ms-gated clientTick driving the creak and the tint
 * lerp, the shell's facing rotation, the liquid's atlas-sprite binding).
 */
class ReservoirRenderersTest {

    private static Path repoRoot() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null && !Files.isDirectory(p.resolve("src/main/java"))) {
            p = p.getParent();
        }
        return p;
    }

    private static Path main(String... parts) {
        Path p = repoRoot().resolve("src/main/java/com/jonnyutah12/thaumcraftclassic");
        for (final String part : parts) {
            p = p.resolve(part);
        }
        return p;
    }

    @Test
    void rendererAndPlanExist() {
        assertTrue(Files.isRegularFile(main("client", "render", "ReservoirBlockEntityRenderer.java")),
                "the reservoir BER must ship");
        assertTrue(Files.isRegularFile(main("render", "art", "ReservoirWorldArt.java")),
                "the reservoir plan must ship");
    }

    @Test
    void subscriberRegistersTheReservoirTile() throws IOException {
        final String source = Files.readString(
                main("client", "render", "MachineBlockEntityRenderers.java"), StandardCharsets.UTF_8);
        assertTrue(source.contains("bus = EventBusSubscriber.Bus.MOD"),
                "RegisterRenderers is a mod-bus event; the game-bus default never fires (D-023 rule 6)");
        assertTrue(source.contains("value = Dist.CLIENT"),
                "the renderers are client classes; CLIENT-dist keeps the dedicated/game-test server from loading them");
        assertTrue(source.contains("TILE_RESERVOIR.get(),\n                ReservoirBlockEntityRenderer::new"),
                "the reservoir tile type must be registered on the BER event");
    }

    @Test
    void rendererDrivesTheClientTickAndDrawsTheShell() throws IOException {
        assumeTrue(Files.isRegularFile(main("client", "render", "ReservoirBlockEntityRenderer.java")),
                "renderer missing");
        final String source = Files.readString(
                main("client", "render", "ReservoirBlockEntityRenderer.java"), StandardCharsets.UTF_8);
        assertTrue(source.contains("tile.clientTick()"),
                "the render hook must drive the creak + tint lerp (no client BE ticker in 1.21.1)");
        assertTrue(source.contains("TICK_INTERVAL_MS = 50L"),
                "the original's client branch ran once per game tick — the lane's 20 Hz gate");
        assertTrue(source.contains("entityCutout(ReservoirWorldArt.SHELL_TEXTURE)"),
                "the shell binds the direct-path reservoir.png sheet through an entity render type");
        assertTrue(source.contains("orientationRotation") && source.contains("AXIS_SHIFT"),
                "the shell replays the original's facing rotation and half-block back step");
    }

    @Test
    void rendererDrawsTheFillLiquid() throws IOException {
        assumeTrue(Files.isRegularFile(main("client", "render", "ReservoirBlockEntityRenderer.java")),
                "renderer missing");
        final String source = Files.readString(
                main("client", "render", "ReservoirBlockEntityRenderer.java"), StandardCharsets.UTF_8);
        assertTrue(source.contains("tile.displayAspect != null && tile.essentia.visSize() != 0"),
                "the liquid gate is the original's (:47)");
        assertTrue(source.contains("TextureAtlas.LOCATION_BLOCKS") && source.contains("LIQUID_SPRITE"),
                "the liquid rides the block atlas — the original bound locationBlocksTexture (:64)");
        assertTrue(source.contains("liquidLight()") && source.contains("liquidTop("),
                "the brightness-200 light and the fill-height top ride the plan");
        assertTrue(source.contains("ReservoirRenderTypes.liquid()"),
                "the additive no-depth-test type carries the liquid");
    }

    @Test
    void liquidRenderTypeMatchesTheOriginalsGlState() throws IOException {
        assumeTrue(Files.isRegularFile(main("client", "render", "ReservoirRenderTypes.java")),
                "render types missing");
        final String source = Files.readString(
                main("client", "render", "ReservoirRenderTypes.java"), StandardCharsets.UTF_8);
        assertTrue(source.contains("ADDITIVE_TRANSPARENCY"),
                "glBlendFunc(770, 771) is SRC_ALPHA, ONE — 1.21.1's additive state");
        assertTrue(source.contains("NO_DEPTH_TEST"),
                "the original disabled GL_DEPTH_TEST for the liquid (:53)");
        assertTrue(source.contains("TextureAtlas.LOCATION_BLOCKS"),
                "the sheet is the block atlas, where animatedglow's ticker runs");
        assertTrue(source.contains("LIGHTMAP"),
                "the brightness-200 override rides the lightmap");
    }

    @Test
    void blockModelShipsTheOriginalsAlphaPass() throws IOException {
        // The original block returned getRenderBlockPass 1 (:55-57) — the box
        // texture carries fully transparent pixels. The NeoForge model hint is
        // the port-side pass, the answer blockcosmeticopaque_v2 ships.
        final Path model = repoRoot().resolve(
                "src/main/resources/assets/thaumcraft/models/block/blockessentiareservoir.json");
        assertTrue(Files.isRegularFile(model), "the r1 block model must ship");
        assertTrue(Files.readString(model, StandardCharsets.UTF_8).contains("\"render_type\": \"translucent\""),
                "the alpha-pass rides the render_type hint (the warded-glass precedent)");
    }

    @Test
    void tileAndBlockDeferralPhrasesAreClosed() throws IOException {
        final String tile = Files.readString(main("tiles", "TileEssentiaReservoir.java"), StandardCharsets.UTF_8);
        assertFalse(tile.contains("stress particles"),
                "measured: the client branch draws no particles — the stress cue is the creak + tint lerp");
        assertFalse(tile.contains("lands with the renderer card (TC-M7-01)"),
                "the clientTick driver landed — the deferral phrase must be gone");
        final String block = Files.readString(main("blocks", "BlockEssentiaReservoir.java"), StandardCharsets.UTF_8);
        assertFalse(block.contains("Out of scope with cards"),
                "the tile art and the alpha pass landed — the block's deferral phrase must be gone");
    }
}
