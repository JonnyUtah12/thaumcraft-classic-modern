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
 * TC-M7-01-r7b (t_990609a0): the eldritch trio renderers (lock, nothing,
 * portal) are wired where NeoForge 21.1 will actually call them. The
 * registration event cannot be observed on a dedicated server (the game-test
 * harness never fires {@code EntityRenderersEvent.RegisterRenderers} — the
 * {@code MachineBlockEntityRenderersTest} records), so the wiring is asserted
 * at the source level: the MOD-bus + Dist.CLIENT attributes (D-023 rule 6 /
 * D-024 bus rule 3), the three tile-type registrations, and the per-renderer
 * client seams (the tick-driving render hooks, the direct-path sheet
 * bindings, the shell's neighbour gate, the portal billboard clock). The
 * lock's static model must ship the {@code deco_3} other-side sprite — the
 * facing-side {@code deco_2} is the renderer's quad.
 */
class EldritchTrioRenderersTest {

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
    void subscriberAndRenderersExist() {
        assertTrue(Files.isRegularFile(main("client", "render", "EldritchBlockEntityRenderers.java")),
                "the eldritch BER subscriber must ship");
        for (final String name : new String[] {"EldritchLockBlockEntityRenderer.java",
                "EldritchNothingBlockEntityRenderer.java", "EldritchPortalBlockEntityRenderer.java",
                "EldritchRenderTypes.java"}) {
            assertTrue(Files.isRegularFile(main("client", "render", name)),
                    "the renderer must ship: " + name);
        }
        assertTrue(Files.isRegularFile(main("render", "art", "EldritchWorldArt.java")),
                "the trio plan must ship");
    }

    @Test
    void subscriberDeclaresModBusClientDistAndAllThreeTiles() throws IOException {
        final String source = Files.readString(
                main("client", "render", "EldritchBlockEntityRenderers.java"), StandardCharsets.UTF_8);
        assertTrue(source.contains("bus = EventBusSubscriber.Bus.MOD"),
                "RegisterRenderers is a mod-bus event; the game-bus default never fires (D-023 rule 6)");
        assertTrue(source.contains("value = Dist.CLIENT"),
                "the renderers are client classes; CLIENT-dist keeps the dedicated/game-test server from loading them");
        assertTrue(source.contains("TILE_ELDRITCH_LOCK"), "the lock tile type must be registered");
        assertTrue(source.contains("TILE_ELDRITCH_NOTHING"), "the nothing tile type must be registered");
        assertTrue(source.contains("TILE_ELDRITCH_PORTAL"), "the portal tile type must be registered");
        assertTrue(source.contains("EntityRenderersEvent.RegisterRenderers"),
                "the registration event is the nested EntityRenderersEvent.RegisterRenderers in 21.1");
        assertTrue(source.contains("@SubscribeEvent"), "21.1 needs @SubscribeEvent on the handler");
    }

    @Test
    void lockRendererDrivesTheFuseAndDrawsColumnTabletAndIcon() throws IOException {
        assumeTrue(Files.isRegularFile(main("client", "render", "EldritchLockBlockEntityRenderer.java")),
                "renderer missing");
        final String source = Files.readString(
                main("client", "render", "EldritchLockBlockEntityRenderer.java"), StandardCharsets.UTF_8);
        assertTrue(source.contains("tile.clientTick()"),
                "the render hook must drive the client fuse copy (no client BE ticker in 1.21.1)");
        assertTrue(source.contains("CUBE_TEXTURE") && source.contains("entityCutout"),
                "the tunnel cubes bind the direct-path eldritch_cube sheet through an entity render type");
        assertTrue(source.contains("cubeColumnLimit") && source.contains("cubeWidth"),
                "the column depth and width oscillation ride the plan");
        assertTrue(source.contains("ItemDisplayContext.FIXED") && source.contains("OBJECT_TABLET"),
                "the armed tablet rides the world-item route with the original's meta-2 stack");
        assertTrue(source.contains("DECO_2_SPRITE"),
                "the facing-side deco_2 quad rides the block atlas (the original's getIconForFace answer)");
        assertTrue(source.contains("LOCK_RENDER_INFLATE"),
                "the render box is the original's -2.25..+3.25 (the 5x5 window + column)");
        assertTrue(source.contains("TUNNEL_TEXTURE") && source.contains("particleFieldAdditive"),
                "the tunnel window draws both published sheets");
        assertTrue(source.contains("PARTICLE_FIELD32_TEXTURE") && source.contains("INRANGE_DISTANCE_SQ"),
                "beyond the 512 inrange gate the window collapses to the grey particlefield32 stand-in");
    }

    @Test
    void nothingRendererDrawsTheShellOnExposedFaces() throws IOException {
        assumeTrue(Files.isRegularFile(main("client", "render", "EldritchNothingBlockEntityRenderer.java")),
                "renderer missing");
        final String source = Files.readString(
                main("client", "render", "EldritchNothingBlockEntityRenderer.java"), StandardCharsets.UTF_8);
        assertTrue(source.contains("isSolidRender"),
                "the per-face gate is the original's !isOpaqueCube on the neighbour");
        assertTrue(source.contains("TUNNEL_TEXTURE") && source.contains("particleFieldAdditive"),
                "each exposed face draws the tunnel sheet under the additive particlefield sheet");
        assertTrue(source.contains("PARTICLE_FIELD32_TEXTURE") && source.contains("INRANGE_DISTANCE_SQ"),
                "beyond the 512-block inrange gate the face collapses to the particlefield32 stand-in");
        assertTrue(source.contains("FULL_BRIGHT"),
                "the planes are full-bright (the original drew them with lighting off)");
    }

    @Test
    void portalRendererDrivesTheOpenCounterAndDrawsTheBillboard() throws IOException {
        assumeTrue(Files.isRegularFile(main("client", "render", "EldritchPortalBlockEntityRenderer.java")),
                "renderer missing");
        final String source = Files.readString(
                main("client", "render", "EldritchPortalBlockEntityRenderer.java"), StandardCharsets.UTF_8);
        assertTrue(source.contains("tile.clientTick()"),
                "the render hook must drive the client open counter (no client BE ticker in 1.21.1)");
        assertTrue(source.contains("portalScale") && source.contains("portalScaleY"),
                "the open animation rides the plan's min(5,..)/5 and min(30,..)/30");
        assertTrue(source.contains("portalFrame") && source.contains("PORTAL_FRAME_U_STEP"),
                "the 16-frame strip cycles off the nanoTime clock");
        assertTrue(source.contains("camera.rotation()"),
                "the billboard rides the camera quaternion (the RenderCultistPortal precedent)");
        assertTrue(source.contains("PORTAL_ALPHA"), "the plane keeps the original's alpha 220");
    }

    @Test
    void renderTypesDeclareTheAdditiveAndNoDepthWriteStates() throws IOException {
        assumeTrue(Files.isRegularFile(main("client", "render", "EldritchRenderTypes.java")),
                "render types missing");
        final String source = Files.readString(
                main("client", "render", "EldritchRenderTypes.java"), StandardCharsets.UTF_8);
        assertTrue(source.contains("ADDITIVE_TRANSPARENCY"),
                "the particlefield pass blends additively like the original's glBlendFunc(1,1)");
        assertTrue(source.contains("beaconBeam"),
                "the portal plane rides the no-depth-write alpha type (the RenderCultistPortal precedent)");
        assertTrue(source.contains("PORTAL_TEXTURE"), "the portal type binds the direct-path strip");
    }

    @Test
    void lockStaticModelShipsTheOtherSideSprite() throws IOException {
        final String model = Files.readString(
                repoRoot().resolve("src/main/resources/assets/thaumcraft/models/block/blockeldritch_lock.json"),
                StandardCharsets.UTF_8);
        assertTrue(model.contains("deco_3"),
                "the static lock cube ships deco_3 — the original's answer for every non-facing side");
        assertFalse(model.contains("deco_2"),
                "deco_2 belongs to the renderer's facing-side quad, not the static model");
    }

    @Test
    void tilesCarryTheClientBranchesTheRenderersDrive() throws IOException {
        final String lock = Files.readString(
                main("tiles", "TileEldritchLock.java"), StandardCharsets.UTF_8);
        assertTrue(lock.contains("public void clientTick()") && lock.contains("count++"),
                "the lock tile must carry the original's client fuse branch");
        final String portal = Files.readString(
                main("tiles", "TileEldritchPortal.java"), StandardCharsets.UTF_8);
        assertTrue(portal.contains("public void clientTick()") && portal.contains("opencount++"),
                "the portal tile must carry the original's client open-counter branch");
    }

    @Test
    void trioSheetsArePublishedOverlayRows() throws IOException {
        final String csv = Files.readString(
                repoRoot().resolve("docs/asset-mapping.csv"), StandardCharsets.UTF_8);
        for (final String sheet : new String[] {"textures/misc/tunnel.png",
                "textures/misc/particlefield.png", "textures/misc/particlefield32.png",
                "textures/models/eldritch_cube.png", "textures/misc/eldritch_portal.png"}) {
            assertTrue(csv.contains(sheet),
                    "the direct-path sheet must be a published asset-mapping row: " + sheet);
        }
    }
}
