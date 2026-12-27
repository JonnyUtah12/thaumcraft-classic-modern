package com.jonnyutah12.thaumcraftclassic.client.render;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * TC-M7-01-r7e (t_11f1443a): the hanging banner's renderer, the 16-colour
 * creative listing and the placement wiring are asserted at the source level
 * (the {@code MachineBlockEntityRenderersTest} pattern — the registration
 * event and the creative-tab build are not observable on a dedicated server).
 */
class BannerRenderersTest {

    private static Path repoRoot() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null && !Files.isDirectory(p.resolve("src/main/java"))) {
            p = p.getParent();
        }
        return p;
    }

    private static String read(String... parts) throws IOException {
        final StringBuilder sb = new StringBuilder("src/main/java/com/jonnyutah12/thaumcraftclassic/");
        for (final String part : parts) {
            sb.append(part).append('/');
        }
        final Path path = repoRoot().resolve(sb.substring(0, sb.length() - 1));
        assumeTrue(Files.isRegularFile(path), "source not present: " + path);
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    @Test
    void bannerBerIsRegistered() throws IOException {
        final String subscriber = read("client", "render", "MachineBlockEntityRenderers.java");
        assertTrue(subscriber.contains("TILE_BANNER"),
                "the banner BER must be registered on the machine subscriber");
        assertTrue(subscriber.contains("BannerBlockEntityRenderer::new"),
                "the registration must name the banner renderer");
    }

    @Test
    void rendererReplaysOriginalDraw() throws IOException {
        final String renderer = read("client", "render", "BannerBlockEntityRenderer.java");
        assertTrue(renderer.contains("drawsCultist"), "the cultist/blank sheet choice must ship");
        assertTrue(renderer.contains("DeviceTints.COLOURS"), "the Utils.colors tint must ship");
        assertTrue(renderer.contains("swayRadians"), "the position-seeded sway must ship");
        assertTrue(renderer.contains("getDayTime() % 24000L"),
                "the sway clock is the day time (the original's getWorldTime), not raw game time");
        assertTrue(renderer.contains("entityTranslucent(tile.getAspect().getImage())"),
                "the emblem draws the aspect's tag image (drawTag's bindTexture)");
        assertTrue(renderer.contains("EMBLEM_SCALE"), "the 0.0375 emblem scale must ship");
    }

    @Test
    void sixteenColoursRideTheBlockItemTab() throws IOException {
        final String item = read("blocks", "BlockWoodenDeviceItem.java");
        assertTrue(item.contains("BANNER_TAB_COLOURS"),
                "the original's 16-colour getSubBlocks loop must ship");
        assertTrue(item.contains("ExtraTabStacks"), "the extra-stack tab seam must ship");
        assertTrue(item.contains("BANNER_COLOR.get(), colour"),
                "each extra stack carries the banner_color component (the original's NBT color byte)");
        assertTrue(item.contains("VARIANT_BANNER"), "the extra stacks are meta-8 stacks");
        final String tabs = read("registration", "ModCreativeTabs.java");
        assertTrue(tabs.contains("ExtraTabStacks"), "the tab builder must output the extra stacks");
    }

    @Test
    void placementWiringShips() throws IOException {
        final String item = read("blocks", "BlockWoodenDeviceItem.java");
        // BlockWoodenDeviceItem.java:97-116 — wall vs pole from the clicked face.
        assertTrue(item.contains("wallFacingFor"), "the wall facing map must ship");
        assertTrue(item.contains("poleFacingFor"), "the pole yaw law must ship");
        assertTrue(item.contains("setWall"), "the wall flag must be set at placement");
        assertTrue(item.contains("sendBlockUpdated"),
                "the tile must push its state (the original's both-sides item use twin)");
    }

    @Test
    void tileSyncsItsFields() throws IOException {
        final String tile = read("tiles", "TileBanner.java");
        assertTrue(tile.contains("getUpdateTag"), "the chunk-load sync must ship");
        assertTrue(tile.contains("getUpdatePacket"), "the placement/interaction push must ship");
    }
}
