package com.jonnyutah12.thaumcraftclassic.client.render;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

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
}
