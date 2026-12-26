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

    // ---- TC-M7-01-r7a (t_91d6536d): the tube family ----

    @Test
    void tubeFamilyRendererIsRegisteredForAllSixTubeTiles() throws IOException {
        final String source = Files.readString(main("MachineBlockEntityRenderers.java"), StandardCharsets.UTF_8);
        assertTrue(source.contains("TubeFamilyBlockEntityRenderer"),
                "the tube family BER must be registered beside the machine BERs");
        for (final String tile : new String[] {"TILE_TUBE", "TILE_TUBE_VALVE", "TILE_TUBE_FILTER",
                "TILE_TUBE_BUFFER", "TILE_TUBE_RESTRICT", "TILE_TUBE_ONEWAY"}) {
            assertTrue(source.contains("CatalogEssentiaTransport." + tile + ".get()"),
                    "the " + tile + " tile type must be registered");
        }
    }

    @Test
    void tubeRendererDrivesTheClientTickAndDrawsTheWheelFromThePlan() throws IOException {
        assumeTrue(Files.isRegularFile(main("TubeFamilyBlockEntityRenderer.java")), "renderer missing");
        final String source = Files.readString(main("TubeFamilyBlockEntityRenderer.java"), StandardCharsets.UTF_8);
        assertTrue(source.contains("tile.clientTick()"),
                "the render hook must drive the wheel lerp / vent countdown (no client BE ticker in 1.21.1)");
        assertTrue(source.contains("facingStack"), "the facing transform must ride the plan");
        assertTrue(source.contains("wheelSpinDegrees") && source.contains("wheelSink"),
                "the wheel spin/sink formulas must ride the plan");
        assertTrue(source.contains("VALVE_ROD"), "the wheel rod must be the ModelTubeValve box");
        assertTrue(source.contains("BLOCK_ATLAS"),
                "the flat valve plate must draw the block atlas sprite (the original bound the block texture map)");
    }

    @Test
    void valveWheelLerpAndTubeVentCountdownShip() throws IOException {
        final Path tiles = repoRoot().resolve("src/main/java/com/jonnyutah12/thaumcraftclassic/tiles/");
        final String valve = Files.readString(tiles.resolve("TileTubeValve.java"), StandardCharsets.UTF_8);
        assertTrue(valve.contains("rotation += TubeFamilyWorldArt.WHEEL_STEP")
                        && valve.contains("rotation -= TubeFamilyWorldArt.WHEEL_STEP"),
                "the client wheel lerp (TileTubeValve.java:55-61) must ride clientTick");
        assertTrue(valve.contains("public float rotation"),
                "the wheel angle is the original's client field, not persisted");
        final String tube = Files.readString(tiles.resolve("TileTube.java"), StandardCharsets.UTF_8);
        assertTrue(tube.contains("public void clientTick()"),
                "the client vent countdown (TileTube.java:89-92) must ride clientTick");
    }

    @Test
    void valveModelDropsTheWheelStandIn() throws IOException {
        // The BER owns the wheel now (aimed facing + rotation lerp); the r1
        // static wheel element would double-draw it.
        final Path model = repoRoot().resolve(
                "src/main/resources/assets/thaumcraft/models/block/blocktube_valve.json");
        final String json = Files.readString(model, StandardCharsets.UTF_8);
        assertFalse(json.contains("pipe_valve"),
                "blocktube_valve must not bake the wheel sprite — the BER draws the aimed, spinning wheel");
    }

    @Test
    void tubeRendererDrawsBufferMarkersAndOnewayArrowFromThePlan() throws IOException {
        assumeTrue(Files.isRegularFile(main("TubeFamilyBlockEntityRenderer.java")), "renderer missing");
        final String source = Files.readString(main("TubeFamilyBlockEntityRenderer.java"), StandardCharsets.UTF_8);
        assertTrue(source.contains("chokedSides") && source.contains("openSides"),
                "the buffer marker gate (choked + open + connectable) must ride the tile state");
        assertTrue(source.contains("MARKER_COLOR_CLOSED") && source.contains("MARKER_COLOR_CHOKED"),
                "the marker tints (red closed / blue choked) must ride the plan");
        assertTrue(source.contains("MARKER_SCALE") && source.contains("MARKER_DROP_Y"),
                "the marker scale/drop transform must ride the plan");
        assertTrue(source.contains("facingStack(dir.getOpposite())"),
                "the buffer facing transform uses the opposite direction (TileTubeBufferRenderer.java:25-32)");
        assertTrue(source.contains("ONEWAY_COLOR") && source.contains("ONEWAY_SCALE")
                        && source.contains("ONEWAY_ROD_COUNT"),
                "the oneway aimed arrow (three tinted rods) must ride the plan");
        assertTrue(source.contains("facing.getOpposite()"),
                "the oneway arrow draws only when the source side connects (TileTubeOnewayRenderer.java:22-26)");
        assertTrue(source.contains("WeakHashMap"),
                "the client-tick gate is per tile — tubes are dense, the BER instance is shared per type");
    }

    @Test
    void tubeVentMoteAndColourSyncShip() throws IOException {
        assumeTrue(Files.isRegularFile(main("TubeFamilyBlockEntityRenderer.java")), "renderer missing");
        final String renderer = Files.readString(main("TubeFamilyBlockEntityRenderer.java"), StandardCharsets.UTF_8);
        assertTrue(renderer.contains("TcFxPlans.vent"),
                "the vent mote must ride the FXVent port (the crystallizer precedent)");
        assertTrue(renderer.contains("ventVelocity"),
                "the seeded throw direction (Random(hashCode()*4)) must ride the plan");
        assertTrue(renderer.contains("ventColor"),
                "the mote draws in the fizz event's aspect colour");
        final String tube = Files.readString(
                repoRoot().resolve("src/main/java/com/jonnyutah12/thaumcraftclassic/tiles/TileTube.java"),
                StandardCharsets.UTF_8);
        assertTrue(tube.contains("public int ventColor"),
                "the original's ventColor field (TileTube.java:36) must ship");
        assertTrue(tube.contains("getUpdateTag") && tube.contains("CLIENT_VENT_TICKS"),
                "the block-event replacement: the update tag arms the client countdown with the event's 50 ticks");
        assertTrue(tube.contains("sendBlockUpdated"),
                "checkVenting must push the sync the way the original fired the block event");
    }

    @Test
    void tubeRendererDrawsRunOverhangsAndFilterTintFromThePlan() throws IOException {
        assumeTrue(Files.isRegularFile(main("TubeFamilyBlockEntityRenderer.java")), "renderer missing");
        final String renderer = Files.readString(main("TubeFamilyBlockEntityRenderer.java"), StandardCharsets.UTF_8);
        assertTrue(renderer.contains("overhangBox") && renderer.contains("renderExtendedTube"),
                "the run-extension overhang gate (connectable + renderExtendedTube) must ride the plan");
        assertTrue(renderer.contains("runSprite") && renderer.contains("autoUv16"),
                "the overhang stubs draw the variant run sprite with the baked auto-UV");
        assertTrue(renderer.contains("FILTER_CORE") && renderer.contains("aspectFilter"),
                "the filter core box rides the plan and tints with the aspectFilter");
        // The static filter model must not bake the tintable core — the BER
        // draws it (same rule as the valve wheel above).
        final String filterModel = Files.readString(repoRoot().resolve(
                        "src/main/resources/assets/thaumcraft/models/block/blocktube_filter.json"),
                StandardCharsets.UTF_8);
        assertFalse(filterModel.contains("pipe_filter_core"),
                "blocktube_filter must not bake the core sprite — the BER draws the tinted core");
    }
}
