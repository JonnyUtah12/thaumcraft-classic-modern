package com.jonnyutah12.thaumcraftclassic.client.render;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.jonnyutah12.thaumcraftclassic.tiles.TileCrystal;
import com.jonnyutah12.thaumcraftclassic.tiles.TileJarFillable;
import com.jonnyutah12.thaumcraftclassic.tiles.TileJarFillableVoid;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.junit.jupiter.api.Test;

/**
 * Proves the slice-4 renderer registrations the way the repo proves them:
 * the bus wiring at source level (a game-bus {@code RegisterRenderers}
 * subscriber is silently dead — D-023 rule 6, D-024 bus rule 4), the live
 * registration through the real NeoForge event into 1.21.1's own provider map
 * (the {@code GolemRendererRegistrationTest} pattern, throwaway keys because
 * the unit harness has frozen registries), the renderers' tile-data reads at
 * source level, and the reference citations the art plans pin — assumption-
 * skipped where the tree has no {@code ../reference} checkout (CI).
 */
class JarCrystalBlockEntityRenderersTest {

    private static final String REGISTRATION =
            "src/main/java/com/jonnyutah12/thaumcraftclassic/client/render/JarCrystalBlockEntityRenderers.java";
    private static final String RENDERERS =
            "src/main/java/com/jonnyutah12/thaumcraftclassic/client/render/JarCrystalWorldRenderers.java";

    // ------------------------------------------------- bus wiring (D-024 rule 4)

    @Test
    void sliceFourSubscriberIsOnTheModBusWithClientDist() throws Exception {
        final String source = readSource(REGISTRATION);
        assertTrue(source.contains("bus = EventBusSubscriber.Bus.MOD"),
                "the subscriber must pin the MOD bus — the FML default (game bus) never fires RegisterRenderers");
        assertTrue(source.contains("value = Dist.CLIENT"), "the subscriber must pin Dist.CLIENT");
        assertTrue(source.contains("@SubscribeEvent"), "the handler must be @SubscribeEvent");
        assertTrue(source.contains("EntityRenderersEvent.RegisterRenderers event"),
                "the handler must take RegisterRenderers");
    }

    @Test
    void everyRegisterRenderersSubscriberInMainIsOnTheModBus() throws Exception {
        final Path mainRoot = repoRoot().resolve("src/main/java");
        final List<String> offenders = new ArrayList<>();
        int subscribers = 0;
        try (Stream<Path> walk = Files.walk(mainRoot)) {
            for (final Path file : walk.filter(p -> p.toString().endsWith(".java")).toList()) {
                final String source = Files.readString(file, StandardCharsets.UTF_8);
                if (source.contains("@SubscribeEvent") && source.contains("EntityRenderersEvent.RegisterRenderers")) {
                    subscribers++;
                    if (!source.contains("bus = EventBusSubscriber.Bus.MOD")) {
                        offenders.add(mainRoot.relativize(file).toString());
                    }
                }
            }
        }
        assertTrue(subscribers >= 2,
                "expected at least the golem seam and the slice-4 seam to subscribe, found " + subscribers);
        assertTrue(offenders.isEmpty(),
                "RegisterRenderers subscribers on the game bus are silently dead (D-023 rule 6): " + offenders);
    }

    // ------------------------------------------------- live registration

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void registrationFillsTheVanillaProviderMapAndBuildsTheRenderers() throws Exception {
        // Throwaway vanilla keys: the unit harness has frozen registries, so a
        // freshly built BlockEntityType cannot resolve an intrusive holder
        // (measured: "Registry is already frozen"), and the catalog's deferred
        // holders cannot resolve either — the GolemRendererRegistrationTest
        // pattern of registering on vanilla static keys with a raw cast.
        final BlockEntityType<TileJarFillable> jar = (BlockEntityType) BlockEntityType.BED;
        final BlockEntityType<TileJarFillableVoid> jarVoid = (BlockEntityType) BlockEntityType.CAMPFIRE;
        final BlockEntityType<TileCrystal> crystal = (BlockEntityType) BlockEntityType.BELL;

        final EntityRenderersEvent.RegisterRenderers event = new EntityRenderersEvent.RegisterRenderers();
        JarCrystalBlockEntityRenderers.register(event, jar, jarVoid, crystal);

        final Map providers = vanillaBerProviders();
        assertTrue(providers.containsKey(jar), "TILE_JAR throwaway key must be registered through the event");
        assertTrue(providers.containsKey(jarVoid), "TILE_JAR_VOID throwaway key must be registered through the event");
        assertTrue(providers.containsKey(crystal), "TILE_CRYSTAL throwaway key must be registered through the event");

        final Object jarRenderer = ((BlockEntityRendererProvider) providers.get(jar)).create(emptyContext());
        final Object jarVoidRenderer = ((BlockEntityRendererProvider) providers.get(jarVoid)).create(emptyContext());
        final Object crystalRenderer = ((BlockEntityRendererProvider) providers.get(crystal)).create(emptyContext());
        assertTrue(jarRenderer instanceof JarCrystalWorldRenderers.JarTer<?>,
                "the jar provider must build JarTer, got " + jarRenderer);
        assertTrue(jarVoidRenderer instanceof JarCrystalWorldRenderers.JarTer<?>,
                "the void-jar provider must build the same JarTer (one renderer for every TileJarFillable, "
                        + "TileJarRenderer.java:47-86), got " + jarVoidRenderer);
        assertTrue(crystalRenderer instanceof JarCrystalWorldRenderers.CrystalTer,
                "the crystal provider must build CrystalTer, got " + crystalRenderer);
    }

    private static BlockEntityRendererProvider.Context emptyContext() {
        return new BlockEntityRendererProvider.Context(null, null, null, null, null, null);
    }

    /** 1.21.1's own provider map, private — the same reflection seam the golem test uses. */
    private static Map<BlockEntityType<?>, BlockEntityRendererProvider<?>> vanillaBerProviders() throws Exception {
        final Field field = BlockEntityRenderers.class.getDeclaredField("PROVIDERS");
        field.setAccessible(true);
        return (Map<BlockEntityType<?>, BlockEntityRendererProvider<?>>) field.get(null);
    }

    // ------------------------------------------------- tile-data reads

    @Test
    void renderersReadTheirVisualStateFromTheTileEveryFrame() throws Exception {
        final String source = readSource(RENDERERS);
        assertTrue(source.contains("JarWorldArt.plan(tile"),
                "the jar renderer must read the plan from the tile, never from constants");
        assertTrue(source.contains("getValue(BlockCrystal.VARIANT)"),
                "the crystal renderer must read the variant from the tile's blockstate");
        assertTrue(source.contains("CrystalWorldArt.shards(variant, tile.getBlockPos())"),
                "the crystal renderer must seed the cluster from the tile's own position");
        assertTrue(source.contains("tile.getOrientation()"),
                "the crystal renderer must place the cluster from the tile's orientation field");
        assertTrue(source.contains("tile.getLevel().getGameTime()"),
                "the crystal shade pulse must clock the level's game time");
    }

    // ------------------------------------------------- citation pins (CI-skipped)

    @Test
    void referenceCitationsExistAsClaimed() throws Exception {
        final Path ref = referenceTree();
        assumeTrue(ref != null, "no ../reference decompiled tree (CI has none) — citation pins skipped");

        final Path jar = ref.resolve("thaumcraft/client/renderers/tile/TileJarRenderer.java");
        assertLineContains(jar, 42, "0.01F");
        assertLineContains(jar, 43, "180.0F");
        assertLineContains(jar, 48, "amount > 0");
        assertLineContains(jar, 65, "hashCode");
        assertLineContains(jar, 67, "-0.4F");
        assertLineContains(jar, 72, "label.png");
        assertLineContains(jar, 75, "0.316F");
        assertLineContains(jar, 80, "0.021");
        assertLineContains(jar, 82, "drawTag");
        assertLineContains(jar, 110, "0.625F");
        assertLineContains(jar, 112, "0.0625");
        assertLineContains(jar, 118, "200");
        assertLineContains(jar, 125, "field_110575_b");

        final Path crystal = ref.resolve("thaumcraft/client/renderers/tile/TileCrystalRenderer.java");
        assertLineContains(crystal, 22, "y + 1.3F");
        assertLineContains(crystal, 25, "y - 0.3F");
        assertLineContains(crystal, 43, "0.925F");
        assertLineContains(crystal, 52, "770, 771");
        assertLineContains(crystal, 56, "0.15F");
        assertLineContains(crystal, 57, "210.0F");
        assertLineContains(crystal, 80, "new Random");
        assertLineContains(crystal, 98, "72 * a");
        assertLineContains(crystal, 99, "15 + rand.nextInt(15)");

        final Path model = ref.resolve("thaumcraft/client/renderers/models/ModelCrystal.java");
        assertLineContains(model, 13, "-16.0F, -16.0F, 0.0F, 16, 16, 16");
        assertLineContains(model, 17, "0.7071F");
        assertLineContains(model, 21, "0.0625F");
    }

    private static void assertLineContains(final Path file, final int line1Based, final String token)
            throws Exception {
        final List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        assertTrue(line1Based <= lines.size(), file + " has only " + lines.size() + " lines");
        final String actual = lines.get(line1Based - 1);
        assertTrue(actual.contains(token),
                file.getFileName() + ":" + line1Based + " should contain \"" + token + "\" but reads: " + actual.trim());
    }

    // ------------------------------------------------- harness

    private static String readSource(final String relative) throws Exception {
        final Path source = repoRoot().resolve(relative);
        assertTrue(Files.isRegularFile(source), "expected the source at " + source);
        return Files.readString(source, StandardCharsets.UTF_8);
    }

    /**
     * The decompiled reference tree's outer package dir, resolved by walking
     * up (worktrees sit one level deeper; {@code .worktrees/reference} is a
     * symlink to the real tree). Null when the checkout has none (CI).
     */
    private static Path referenceTree() {
        for (Path p = repoRoot(); p != null; p = p.getParent()) {
            final Path candidate = p.resolve("reference/decompiled/thaumcraft");
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private static Path repoRoot() {
        final Path csv = Path.of(System.getProperty("tc.contentMappingFile", ""));
        final Path root = csv.getParent() == null ? Path.of(".") : csv.getParent().getParent();
        assertTrue(Files.isDirectory(root), "expected the repo root at " + root);
        return root;
    }
}