package com.jonnyutah12.thaumcraftclassic.client.fx;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * TC-M7-01-r7e (t_11f1443a): the infusion matrix's source-FX packets feed the
 * original's client tick map ({@code TcSourceFx}) instead of a one-shot burst,
 * the XP-drain packet carries the player in the colour slot as the original's
 * does, and the void-jar "FX" deferral is closed as a measured no-op. The
 * client map itself cannot run on a dedicated server, so the wiring is asserted
 * at the source level (the {@code MachineBlockEntityRenderersTest} pattern);
 * the plans the drain replays are proven by {@code FxSenderGameTest}.
 */
class InfusionSourceFxTest {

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
    void payloadHandlerFeedsTheSourceMap() throws IOException {
        final String handlers = read("network", "ClientPayloadHandlers.java");
        assertTrue(handlers.contains("ClientEffectHooks.fxInfusionSource"),
                "the payload handler must route the FX payload");
        final String hooks = read("network", "ClientEffectHooks.java");
        assertTrue(hooks.contains("TcSourceFx.onInfusionSource"),
                "the hook must land/refresh the sourceFX map entry (the original's onMessage)");
        assertFalse(hooks.contains("infusionPlayerTick"),
                "the one-shot burst bypassed the map, the budget and the pedestal branch — it must be gone");
    }

    @Test
    void sourceMapDrainsBothBranches() throws IOException {
        final String fx = read("client", "fx", "TcSourceFx.java");
        assertTrue(fx.contains("infusionPlayerTick"), "the player draw branch must ship");
        assertTrue(fx.contains("infusionPedestalTick"), "the pedestal draw branch must ship");
        assertTrue(fx.contains("instanceof TilePedestal"), "the pedestal budget lift must ship");
        assertTrue(fx.contains("instanceof TileInfusionMatrix"), "the matrix gate must ship");
    }

    @Test
    void xpDrainPacketCarriesThePlayerInColour() throws IOException {
        final String matrix = read("tiles", "TileInfusionMatrix.java");
        // The original: new PacketFXInfusionSource(x, y, z, 0, 0, 0, target.entityId).
        assertTrue(matrix.contains("FXInfusionSourcePayload(worldPosition, BlockPos.ZERO,")
                        && matrix.contains("target.getId()"),
                "the XP-drain packet must send zero offset + the player entity id as colour");
        // The pedestal send site keeps the matrix->pedestal offset (source = pedestal).
        assertTrue(matrix.contains("worldPosition.subtract(ped)"),
                "the pedestal packet must keep the matrix->pedestal offset");
    }

    @Test
    void voidJarDeferralClosedAsMeasuredNoOp() throws IOException {
        final String jar = read("tiles", "TileJarFillableVoid.java");
        assertTrue(jar.contains("Measured correction (TC-M7-01-r7e)"),
                "the void-jar correction must be recorded on the tile");
        assertTrue(jar.contains("zero"),
                "the correction cites the zero onEntityCollision hits in the original tree");
    }
}
