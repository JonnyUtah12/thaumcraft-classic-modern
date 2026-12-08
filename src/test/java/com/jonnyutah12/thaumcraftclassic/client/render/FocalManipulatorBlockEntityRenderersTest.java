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
 * TC-M7-04-m3-d FX card (t_672932c2): the focal manipulator's
 * {@code BlockEntityRenderer} is wired where NeoForge 21.1 will actually call
 * it, and carries both client seams the original's tile had. The registration
 * event cannot be observed on a dedicated server (the game-test harness never
 * fires {@code EntityRenderersEvent.RegisterRenderers} — the same split
 * {@code MirrorBlockEntityRenderersTest} records), so the wiring is asserted
 * at the source level: the MOD-bus + Dist.CLIENT attributes (D-023 rule 6 /
 * D-024 bus rule 3), the tile-type registration, the culling-box override and
 * the stream-driving render hook.
 */
class FocalManipulatorBlockEntityRenderersTest {

    private static Path subscriber() {
        return findRepoRoot().resolve("src/main/java/com/jonnyutah12/thaumcraftclassic/client/render/"
                + "FocalManipulatorBlockEntityRenderers.java");
    }

    private static Path renderer() {
        return findRepoRoot().resolve("src/main/java/com/jonnyutah12/thaumcraftclassic/client/render/"
                + "FocalManipulatorBlockEntityRenderer.java");
    }

    @Test
    void focalTerSubscriberAndRendererExist() {
        assertTrue(Files.isRegularFile(subscriber()),
                "the focal manipulator TER subscriber file must ship (BD-156's FX half): " + subscriber());
        assertTrue(Files.isRegularFile(renderer()),
                "the focal manipulator TER itself must ship: " + renderer());
    }

    @Test
    void subscriberDeclaresModBusAndClientDist() throws IOException {
        assumeTrue(Files.isRegularFile(subscriber()), "subscriber missing");
        final String source = Files.readString(subscriber(), StandardCharsets.UTF_8);
        assertTrue(source.contains("bus = EventBusSubscriber.Bus.MOD"),
                "EntityRenderersEvent.RegisterRenderers is a mod-bus event in NeoForge 21.1 and the "
                        + "subscriber must say so; FML's default is the game bus, where it never fires "
                        + "(the OreBlockColors defect, D-023 rule 6)");
        assertTrue(source.contains("value = Dist.CLIENT") || source.contains("value=Dist.CLIENT"),
                "the renderer is a client class; the subscriber must be CLIENT-dist so the dedicated "
                        + "server and the game-test server never load it (D-024 bus rule 3)");
        assertTrue(source.contains("EntityRenderersEvent.RegisterRenderers"),
                "the registration event is the nested EntityRenderersEvent.RegisterRenderers in 21.1");
        assertTrue(source.contains("@SubscribeEvent"), "21.1 needs @SubscribeEvent on the handler");
    }

    @Test
    void theFocalManipulatorTileTypeIsRegistered() throws IOException {
        assumeTrue(Files.isRegularFile(subscriber()), "subscriber missing");
        final String source = Files.readString(subscriber(), StandardCharsets.UTF_8);
        assertTrue(source.contains("TILE_FOCAL_MANIPULATOR.get()"),
                "the renderer must be registered against CatalogFurniture.TILE_FOCAL_MANIPULATOR — "
                        + "the tile type the original's TileFocalManipulatorRenderer served");
    }

    @Test
    void rendererCarriesTheCullingBoxAndTheStreamHook() throws IOException {
        assumeTrue(Files.isRegularFile(renderer()), "renderer missing");
        final String source = Files.readString(renderer(), StandardCharsets.UTF_8);
        assertTrue(source.contains("getRenderBoundingBox"),
                "the original's getRenderBoundingBox (TileFocalManipulator.java:52-57) rides the "
                        + "renderer's IBlockEntityRendererExtension override in 1.21.1");
        assertTrue(source.contains("TileFocalManipulator.focalRenderBoundingBox"),
                "the box computation must delegate to the tile's pure static so the unit and game "
                        + "arms pin it without a client");
        assertTrue(source.contains("tile.clientTick()"),
                "the original's per-tick client particle stream (TileFocalManipulator.java:107-129) "
                        + "rides the renderer's per-frame hook — 1.21.1's client has no block-entity "
                        + "ticker (BD-159)");
        // Only the CODE counts: the javadoc names the original's model pass to
        // scope it out, so strip comments before the negative check (the shape
        // MirrorBlockEntityRenderersTest records for annotation lines).
        final String code = source.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
        assertFalse(code.contains("ModelArcaneWorkbench"),
                "the original renderer's table model + spinning focus are out of this card's scope "
                        + "(BD-156's row names them); no model pass may sneak into the code");
    }

    static Path findRepoRoot() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null && !Files.isDirectory(dir.resolve("src/main/java"))) {
            dir = dir.getParent();
        }
        assumeTrue(dir != null, "no repo root found from the test working dir");
        return dir;
    }
}