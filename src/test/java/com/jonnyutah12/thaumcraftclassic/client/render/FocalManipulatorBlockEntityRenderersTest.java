package com.jonnyutah12.thaumcraftclassic.client.render;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * TC-M7-04-m3-d FX card (t_672932c2) + the device renderer model pass
 * (t_5de4f4f3): the focal manipulator's {@code BlockEntityRenderer} is wired
 * where NeoForge 21.1 will actually call it, and carries the client seams the
 * original's tile + renderer had. The registration event cannot be observed on
 * a dedicated server (the game-test harness never fires {@code
 * EntityRenderersEvent.RegisterRenderers} — the same split {@code
 * MirrorBlockEntityRenderersTest} records), so the wiring is asserted at the
 * source level: the MOD-bus + Dist.CLIENT attributes (D-023 rule 6 / D-024 bus
 * rule 3), the tile-type registration, the culling-box override, the
 * stream-driving render hook and — landed by t_5de4f4f3, the draw the FX card
 * scoped out — the model pass (the table over the original's wandtable
 * binding + the spinning slot-0 focus).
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
    void rendererCarriesTheCullingBoxTheStreamHookAndTheModelPass() throws IOException {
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
        // The model pass landed with t_5de4f4f3 (the FX card scoped it out, this
        // card is the row's "remaining draw"): the table rides the art plan's
        // baked boxes over the original's wandtable binding, and the slot-0
        // focus rides ItemRenderer.renderStatic with the original's spin + bob.
        final String code = source.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
        assertTrue(code.contains("FocalManipulatorWorldArt.TABLE_BOXES"),
                "the original's table model (TileFocalManipulatorRenderer.java:26-31) rides the "
                        + "art plan's baked element-model boxes (models/item/tilearcaneworkbench.json)");
        assertTrue(code.contains("FocalManipulatorWorldArt.WANDTABLE_TEXTURE"),
                "the table binds the original's own textures/models/wandtable.png (:26) — not the "
                        + "workbench's worktable");
        assertTrue(code.contains("RenderType.entityCutout"),
                "the direct-path sheet binds through the entity-family render type (the jar label + "
                        + "crystal shard mechanism), opaque and culled like the original's no-blend draw");
        assertTrue(code.contains("renderStatic") && code.contains("ItemDisplayContext.FIXED"),
                "the spinning focus (:32-49) rides ItemRenderer.renderStatic in the FIXED context — "
                        + "the port's world-space item route (RenderGolemBase's precedent)");
        assertTrue(code.contains("instanceof ItemFocus"),
                "the focus pass keeps the original's own slot-0 gate (:32, instanceof ItemFocusBasic)");
        assertTrue(code.contains("focusSpinDegrees") && code.contains("focusHoverHeight"),
                "the spin (ticks % 360, :34) and the bob (sin(ticks/14)*0.2+0.2, :36) ride the art "
                        + "plan's pure statics — FocalManipulatorWorldArtTest pins the literals");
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