package com.jonnyutah12.thaumcraftclassic.client.render;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * BD-58 slice 4 (t_9a611ffb): the mirror {@code BlockEntityRenderer} is wired
 * where NeoForge 21.1 will actually call it. D-024's bus rule applies to every
 * TER in the slice.
 *
 * <h2>Why the wiring is asserted at the source level</h2>
 * {@code EntityRenderersEvent.RegisterRenderers} fires on the <b>mod</b> bus in
 * a real client ({@code net.neoforged.neoforge.client.event.
 * EntityRenderersEvent$RegisterRenderers}, javap-verified on 21.1.259 — the
 * card body's "RegisterRenderersEvent.RegisterRenderers" names a class absent
 * from the jar). The game-test harness is a dedicated server and the unit
 * harness has no client, so neither can observe the event — the same split
 * {@code DeviceTintRegistrationTest} records for colour handlers. What is
 * checked: the subscriber file, the {@code bus = EventBusSubscriber.Bus.MOD}
 * attribute (FML's default is the game bus, where the event never fires — the
 * defect that made {@code OreBlockColors} silently dead, D-023 rule 6), {@code
 * value = Dist.CLIENT} (the renderer is a client class; loading it on the
 * gametest server is the classloading hazard {@code ModClientScreens} records),
 * and that both mirror tile types are registered.
 *
 * <p>The last test extends D-023's source-text probe shape to
 * {@code EntityRenderersEvent.RegisterRenderers}: a game-bus registration is
 * silently dead, so <b>no</b> subscriber in the port may omit the bus.</p>
 */
class MirrorBlockEntityRenderersTest {

    /** The subscriber source, resolved from the repo root (a cwd-relative path reads nothing under Gradle). */
    private static Path subscriber() {
        return findRepoRoot().resolve("src/main/java/com/jonnyutah12/thaumcraftclassic/client/render/"
                + "MirrorBlockEntityRenderers.java");
    }

    // ---------------------------------------------------------------- wiring

    @Test
    void mirrorTerSubscriberExists() {
        assertTrue(Files.isRegularFile(subscriber()),
                "the mirror TER subscriber file must ship (D-024 scene 5: the mirror pane + portal are a TER): "
                        + subscriber());
    }

    @Test
    void mirrorTerSubscriberDeclaresModBusAndClientDist() throws IOException {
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
                "the registration event is the nested EntityRenderersEvent.RegisterRenderers in 21.1 "
                        + "(the card body's top-level RegisterRenderersEvent is a phantom class)");
        assertTrue(source.contains("@SubscribeEvent"), "21.1 needs @SubscribeEvent on the handler");
    }

    @Test
    void bothMirrorTileTypesAreRegistered() throws IOException {
        assumeTrue(Files.isRegularFile(subscriber()), "subscriber missing");
        final String source = Files.readString(subscriber(), StandardCharsets.UTF_8);
        // One renderer for both tile classes, as in the original
        // (ClientProxy.java:496-498): the plain mirror and the essentia mirror.
        for (final String tile : List.of("TILE_MIRROR", "TILE_MIRROR_ESSENTIA")) {
            assertTrue(source.contains(tile + ".get()"),
                    tile + " carries the mirror pane + portal scene and must be registered");
        }
        assertFalse(source.contains("TILE_SPA"),
                "D-024 scene 6 routes the spa to placed fluid blocks (no TER) — the spa must not be "
                        + "registered here; this overrides the unmerged salvage's spa-TER idea");
        assertFalse(source.contains("TILE_JAR") || source.contains("TILE_CRYSTAL"),
                "the jar + crystal TERs are the sibling card t_cf6613be's scope, not this card's");
    }

    /**
     * D-024 bus rule 4: extend D-023's source-text probe shape to
     * {@code EntityRenderersEvent.RegisterRenderers}. A subscriber missing
     * {@code bus = Bus.MOD} sits on FML's default (game) bus where the event
     * never fires, so its renderers are silently never registered — the same
     * defect that made {@code OreBlockColors} draw untinted. Scan every
     * subscriber in the port; none may rely on the default.
     */
    @Test
    void everyRegisterRenderersSubscriberDeclaresTheModBus() throws IOException {
        final Path root = findRepoRoot().resolve("src/main/java/com/jonnyutah12/thaumcraftclassic");
        final Set<Path> sources;
        try (var walk = Files.walk(root)) {
            sources = new LinkedHashSet<>(walk.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".java")).toList());
        }
        int subscribers = 0;
        final StringBuilder offenders = new StringBuilder();
        for (final Path source : sources) {
            final String text = Files.readString(source, StandardCharsets.UTF_8);
            if (!text.contains("EntityRenderersEvent.RegisterRenderers")) {
                continue;
            }
            subscribers++;
            // Only the ANNOTATION line counts: a javadoc mention of the event is
            // not a subscription (the shape DeviceTintRegistrationTest records).
            final String annotation = Arrays.stream(text.split("\n"))
                    .map(String::strip)
                    .filter(line -> line.startsWith("@EventBusSubscriber"))
                    .findFirst()
                    .orElse("");
            assertTrue(!annotation.isEmpty(),
                    source + " subscribes EntityRenderersEvent.RegisterRenderers with no "
                            + "@EventBusSubscriber annotation line at all");
            if (!annotation.contains("bus = EventBusSubscriber.Bus.MOD")) {
                offenders.append("\n").append(source.getFileName())
                        .append(" [").append(annotation.trim()).append(']');
            }
        }
        assertTrue(subscribers >= 1,
                "expected at least the mirror TER subscriber; found " + subscribers
                        + " — this probe can never fail if the scan matches nothing");
        assertEquals("", offenders.toString(),
                "EntityRenderersEvent.RegisterRenderers subscribers on the default (game) bus never "
                        + "fire, so their renderers are silently never registered:" + offenders);
    }

    // ---------------------------------------------------------------- plumbing

    static Path findRepoRoot() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null && !Files.isDirectory(dir.resolve("src/main/java"))) {
            dir = dir.getParent();
        }
        assumeTrue(dir != null, "no repo root found from the test working dir");
        return dir;
    }
}