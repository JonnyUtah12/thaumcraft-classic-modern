package com.jonnyutah12.thaumcraftclassic.client.render;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.junit.jupiter.api.Test;

/**
 * Proves the node renderer wiring the way the repo proves renderer seams
 * (TC-M5-02-fu, the {@code JarCrystalBlockEntityRenderersTest} pattern): the
 * bus wiring at source level (a game-bus {@code RegisterRenderers} subscriber
 * is silently dead — D-023 rule 6, D-024 bus rule 4), a live registration
 * through the real NeoForge event with a throwaway key (frozen registries in
 * the unit harness), the renderer's reads at source level, and the reference
 * citations the art plan pins — assumption-skipped where the tree has no
 * {@code ../reference} checkout (CI).
 */
class NodeRendererRegistrationTest {

    private static final String SUBSCRIBER =
            "src/main/java/com/jonnyutah12/thaumcraftclassic/client/render/NodeBlockEntityRenderers.java";
    private static final String RENDERER =
            "src/main/java/com/jonnyutah12/thaumcraftclassic/client/render/NodeBlockEntityRenderer.java";
    private static final String RENDER_TYPES =
            "src/main/java/com/jonnyutah12/thaumcraftclassic/client/render/NodeRenderTypes.java";
    private static final String THAUMOMETER_WIRING =
            "src/main/java/com/jonnyutah12/thaumcraftclassic/registration/catalog/CatalogTrinketsLoot.java";

    // ------------------------------------------------- bus wiring (D-024 rule 4)

    @Test
    void nodeSubscriberIsOnTheModBusWithClientDist() throws Exception {
        final String source = readSource(SUBSCRIBER);
        assertTrue(source.contains("bus = EventBusSubscriber.Bus.MOD"),
                "the subscriber must pin the MOD bus — the FML default (game bus) never fires RegisterRenderers");
        assertTrue(source.contains("value = Dist.CLIENT"), "the subscriber must pin Dist.CLIENT");
        assertTrue(source.contains("@SubscribeEvent"), "the handler must be @SubscribeEvent");
        assertTrue(source.contains("EntityRenderersEvent.RegisterRenderers event"),
                "the handler must take RegisterRenderers");
        assertTrue(source.contains("CatalogDevices.TILE_NODE.get()"),
                "the handler must register the node tile's BER against the catalog type");
        assertTrue(source.contains("NodeBlockEntityRenderer::new"),
                "the handler must register the node renderer provider");
    }

    // ------------------------------------------------- live registration

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void providerBuildsTheRendererHeadlessly() throws Exception {
        // Throwaway vanilla key (frozen registries — the JarCrystal/Golem
        // pattern): the provider itself must build without a live client.
        final BlockEntityType<com.jonnyutah12.thaumcraftclassic.tiles.TileNode> key =
                (BlockEntityType) BlockEntityType.BED;
        final EntityRenderersEvent.RegisterRenderers event = new EntityRenderersEvent.RegisterRenderers();
        event.registerBlockEntityRenderer(key, NodeBlockEntityRenderer::new);

        final Map providers = vanillaBerProviders();
        assertTrue(providers.containsKey(key), "the event must land the provider in the vanilla map");
        final Object renderer = ((BlockEntityRendererProvider) providers.get(key))
                .create(new BlockEntityRendererProvider.Context(null, null, null, null, null, null));
        assertTrue(renderer instanceof NodeBlockEntityRenderer,
                "the provider must build NodeBlockEntityRenderer with a null context, got " + renderer);
    }

    @SuppressWarnings("unchecked")
    private static Map<BlockEntityType<?>, BlockEntityRendererProvider<?>> vanillaBerProviders()
            throws Exception {
        final Field field = BlockEntityRenderers.class.getDeclaredField("PROVIDERS");
        field.setAccessible(true);
        return (Map<BlockEntityType<?>, BlockEntityRendererProvider<?>>) field.get(null);
    }

    // ------------------------------------------------- renderer reads

    @Test
    void rendererGatesOnTheSharedRevealRulesAndTileState() throws Exception {
        final String source = readSource(RENDERER);
        assertTrue(source.contains("NodeReveal.revealsViaHelmet"),
                "the helmet branch must come from NodeReveal (view-distance split)");
        assertTrue(source.contains("NodeReveal.isThaumometer"),
                "the thaumometer branch must come from NodeReveal");
        assertTrue(source.contains("tile.renderAspects()"),
                "the strips must read the tile's synced container");
        assertTrue(source.contains("tile.renderNodeType()"),
                "the type strip must read the tile's synced type");
        assertTrue(source.contains("tile.renderModifier()"),
                "the modifier alpha must read the tile's synced modifier");
        assertTrue(source.contains("NodeWorldArt."),
                "every constant must come from the pinned art plan");
        assertTrue(source.contains("nodeStripFaint"),
                "the unrevealed branch must draw the faint fallback (original else branch)");
        assertTrue(source.contains("nodeStripReveal"),
                "the revealed branch must draw the no-depth-test additive type");
    }

    @Test
    void renderTypesBindTheNodeSheetAdditively() throws Exception {
        final String source = readSource(RENDER_TYPES);
        assertTrue(source.contains("NodeWorldArt.NODES_TEXTURE"),
                "both types bind the nodes sheet");
        assertTrue(source.contains("ADDITIVE_TRANSPARENCY"),
                "the original drew every strip with glBlendFunc(770, ...) — additive");
        assertTrue(source.contains("COLOR_WRITE"),
                "the original always ran glDepthMask(false) — no depth write");
        assertTrue(source.contains("NO_DEPTH_TEST"),
                "the reveal branch ran with the depth test disabled (depthIgnore)");
    }

    @Test
    void thaumometerIsRegisteredByTheCatalogWiring() throws Exception {
        final String source = readSource(THAUMOMETER_WIRING);
        assertTrue(source.contains("registerThaumometer(ITEM_THAUMOMETER.get())"),
                "the real thaumometer must be registered as a reveal item when the item registry flushes");
    }

    // ------------------------------------------------- citation pins (CI-skipped)

    @Test
    void referenceCitationsExistAsClaimed() throws Exception {
        final Path ref = referenceTree();
        assumeTrue(ref != null, "no ../reference decompiled tree (CI has none) — citation pins skipped");

        final Path renderer = ref.resolve("thaumcraft/client/renderers/tile/TileNodeRenderer.java");
        assertLineContains(renderer, 47, "int frames = 32");
        assertLineContains(renderer, 58, "alpha *= 1.5F");
        assertLineContains(renderer, 61, "alpha *= 0.66F");
        assertLineContains(renderer, 64, "/ 3.0F) * 0.25F + 0.33F");
        assertLineContains(renderer, 97, "0.2F + scale");
        assertLineContains(renderer, 99, "5000 + 500 * count");
        assertLineContains(renderer, 101, "Math.max(1.0F, aspects.size() / 2.0F)");
        assertLineContains(renderer, 115, "average / 150.0F");
        assertLineContains(renderer, 124, "strip = 6");
        assertLineContains(renderer, 129, "strip = 2");
        assertLineContains(renderer, 133, "strip = 5");
        assertLineContains(renderer, 137, "strip = 4");
        assertLineContains(renderer, 140, "scale *= 0.75F");
        assertLineContains(renderer, 142, "strip = 3");
        assertLineContains(renderer, 165, "1.0F, 0.0F, 1.0F, 0.1F");
        assertLineContains(renderer, 166, "0.5F, 0.1F, frames, 1, i");
        assertLineContains(renderer, 178, "viewDistance = 64.0");
        assertLineContains(renderer, 197, "viewDistance = 48.0");
    }

    private static void assertLineContains(final Path file, final int line1Based, final String token)
            throws Exception {
        final List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        assertTrue(line1Based <= lines.size(), file + " has only " + lines.size() + " lines");
        final String actual = lines.get(line1Based - 1);
        assertTrue(actual.contains(token),
                file.getFileName() + ":" + line1Based + " should contain \"" + token + "\" but reads: "
                        + actual.trim());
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
