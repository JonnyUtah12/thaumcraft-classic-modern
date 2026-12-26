package com.jonnyutah12.thaumcraftclassic.client.render;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * TC-M7-01-r7 (t_b53c8766): the three deferred machine renderers (centrifuge,
 * essentia crystallizer, arcane bellows) are wired where NeoForge 21.1 will
 * actually call them. The registration event cannot be observed on a
 * dedicated server (the game-test harness never fires {@code
 * EntityRenderersEvent.RegisterRenderers} — the split {@code
 * FocalManipulatorBlockEntityRenderersTest} records), so the wiring is
 * asserted at the source level: the MOD-bus + Dist.CLIENT attributes (D-023
 * rule 6 / D-024 bus rule 3), the three tile-type registrations, and the
 * per-renderer client seams (the tick-driving render hook, the spin/orientation
 * transforms, the crystallizer vent spawn).
 */
class MachineBlockEntityRenderersTest {

    private static Path repoRoot() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null && !Files.isDirectory(p.resolve("src/main/java"))) {
            p = p.getParent();
        }
        return p;
    }

    private static Path main(String... parts) {
        final StringBuilder sb = new StringBuilder("src/main/java/com/jonnyutah12/thaumcraftclassic/client/render/");
        for (final String part : parts) {
            sb.append(part);
        }
        return repoRoot().resolve(sb.toString());
    }

    @Test
    void subscriberAndRenderersExist() {
        assertTrue(Files.isRegularFile(main("MachineBlockEntityRenderers.java")),
                "the machine BER subscriber must ship: " + main("MachineBlockEntityRenderers.java"));
        for (final String name : new String[] {"CentrifugeBlockEntityRenderer.java",
                "CrystalizerBlockEntityRenderer.java", "BellowsBlockEntityRenderer.java"}) {
            assertTrue(Files.isRegularFile(main(name)), "the renderer must ship: " + name);
        }
    }

    @Test
    void subscriberDeclaresModBusClientDistAndAllThreeTiles() throws IOException {
        final String source = Files.readString(main("MachineBlockEntityRenderers.java"), StandardCharsets.UTF_8);
        assertTrue(source.contains("bus = EventBusSubscriber.Bus.MOD"),
                "RegisterRenderers is a mod-bus event; the game-bus default never fires (D-023 rule 6)");
        assertTrue(source.contains("value = Dist.CLIENT"),
                "the renderers are client classes; CLIENT-dist keeps the dedicated/game-test server from loading them");
        assertTrue(source.contains("TILE_CENTRIFUGE"), "the centrifuge tile type must be registered");
        assertTrue(source.contains("TILE_CRYSTALIZER"), "the crystallizer tile type must be registered");
        assertTrue(source.contains("TILE_BELLOWS"), "the bellows tile type must be registered");
        assertTrue(source.contains("EntityRenderersEvent.RegisterRenderers"),
                "the registration event is the nested EntityRenderersEvent.RegisterRenderers in 21.1");
        assertTrue(source.contains("@SubscribeEvent"), "21.1 needs @SubscribeEvent on the handler");
    }

    @Test
    void centrifugeRendererDrivesTheSpinState() throws IOException {
        assumeTrue(Files.isRegularFile(main("CentrifugeBlockEntityRenderer.java")), "renderer missing");
        final String source = Files.readString(main("CentrifugeBlockEntityRenderer.java"), StandardCharsets.UTF_8);
        assertTrue(source.contains("tile.clientTick()"),
                "the render hook must drive the tile's spin ramp (no client BE ticker in 1.21.1)");
        assertTrue(source.contains("Axis.YP.rotationDegrees(tile.rotation)"),
                "the spinny bit rotates by the tile's rotation about Y (TileCentrifugeRenderer.java:21)");
        assertTrue(source.contains("STATIC_BOXES") && source.contains("SPIN_BOXES"),
                "the housing/spinny-bit split of ModelCentrifuge must be replayed");
    }

    @Test
    void crystalizerRendererDrawsCrystalsAndVents() throws IOException {
        assumeTrue(Files.isRegularFile(main("CrystalizerBlockEntityRenderer.java")), "renderer missing");
        final String source = Files.readString(main("CrystalizerBlockEntityRenderer.java"), StandardCharsets.UTF_8);
        assertTrue(source.contains("tile.clientTick()"), "the render hook must drive spin/tint/vent state");
        assertTrue(source.contains("orientationRotation"), "the facing transform must ride the plan");
        assertTrue(source.contains("CRYSTAL_TRIANGLES"), "the four crystals must be drawn from the baked shell");
        assertTrue(source.contains("glow("), "the glow pulse rides the vertex colour (art-class translation)");
        assertTrue(source.contains("TcFxPlans.vent"), "the vent burst rides the FXVent port plan");
        assertTrue(source.contains("ventGeometry"), "the vent geometry comes from the pinned plan");
    }

    @Test
    void bellowsRendererReplaysTheInflationStack() throws IOException {
        assumeTrue(Files.isRegularFile(main("BellowsBlockEntityRenderer.java")), "renderer missing");
        final String source = Files.readString(main("BellowsBlockEntityRenderer.java"), StandardCharsets.UTF_8);
        assertTrue(source.contains("tile.clientTick()"), "the render hook must drive the inflation ramp");
        assertTrue(source.contains("orientationTransform"), "the orientation transform must ride the plan");
        assertTrue(source.contains("bagYScale") && source.contains("plankSpan"),
                "the bag squeeze and plank spread formulas must come from the plan");
        assertTrue(source.contains("BAG_RENDER_PIVOT"), "the renderer's bag pivot override must ship");
    }
}
