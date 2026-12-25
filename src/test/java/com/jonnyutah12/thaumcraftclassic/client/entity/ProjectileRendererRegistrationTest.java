package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.blocks.BlockCustomOreItem;
import com.jonnyutah12.thaumcraftclassic.entities.EntityItemGrate;
import com.jonnyutah12.thaumcraftclassic.entities.projectile.EntityDart;
import com.jonnyutah12.thaumcraftclassic.entities.projectile.EntityEldritchOrb;
import com.jonnyutah12.thaumcraftclassic.entities.projectile.EntityGolemOrb;
import com.jonnyutah12.thaumcraftclassic.entities.projectile.EntityPechBlast;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The TC-M7-03-s batch-3 slice (kanban {@code t_863fc1a5}): the projectile /
 * utility-orb renderers — {@code golemorb}, {@code dart}, {@code pechblast},
 * {@code eldrithchorb} and the platform-twin {@code specialitemgrate} —
 * registration and figures.
 *
 * <p>This suite is that contract at the levels the harness can reach, in the
 * boss/elite slice's shape ({@code BossEliteRendererRegistrationTest}, the
 * testing.md rule {@code registration-tests-fire-the-seam-not-a-hand-built-map}):
 * the seams are fired with the real {@link EntityRenderersEvent}s and the
 * pairs are followed into 1.21.1's own provider map
 * ({@code EntityRenderers.PROVIDERS}); every figure — the pech blast's empty
 * draw and 0.1F shadow ({@code RenderPechBlast.java}), the electric orb's
 * sprite column/row, bob, alpha and light ({@code RenderElectricOrb.java}),
 * the eldritch orb's twelve-triangle law and sprite UV ({@code
 * RenderEldritchOrb.java}), the dart's platform arrow twin ({@code
 * RenderDart.java}) — is pinned as data with line citations into {@code
 * reference/decompiled/thaumcraft/thaumcraft/client/renderers/entity/} and
 * the reference's registration block {@code client/ClientProxy.java:410,
 * :420, :421, :425, :432}.</p>
 *
 * <p>Level of proof: wiring + figures on a plain JVM. Rendered pixels are not
 * provable in CI (dedicated-server harness, D-005).</p>
 */
class ProjectileRendererRegistrationTest {

    private static final float EPS = 1.0E-4F;
    /** Tolerance for figures the port evaluates through 1.21.1's quantised Mth.sin. */
    private static final float SIN_EPS = 1.0E-3F;

    // ------------------------------------------------- contract level

    @Test
    void theRendererBasesAreTheTwinsOfTheBasesTheReferenceExtends() {
        // All four reference classes extend the raw Render base — no model
        // pipeline anywhere in this family — whose 1.21.1 twin is the plain
        // EntityRenderer (the RenderTaintSwarm/RenderWisp precedent).
        assertEquals(EntityRenderer.class, RenderPechBlast.class.getSuperclass(),
                "RenderPechBlast.java:9 extends Render; 1.21.1's twin is EntityRenderer");
        assertEquals(EntityPechBlast.class, typeArgument(RenderPechBlast.class));
        assertEquals(EntityRenderer.class, RenderElectricOrb.class.getSuperclass(),
                "RenderElectricOrb.java:15 extends Render; 1.21.1's twin is EntityRenderer");
        assertEquals(EntityGolemOrb.class, typeArgument(RenderElectricOrb.class));
        assertEquals(EntityRenderer.class, RenderEldritchOrb.class.getSuperclass(),
                "RenderEldritchOrb.java:15 extends Render; 1.21.1's twin is EntityRenderer");
        assertEquals(EntityEldritchOrb.class, typeArgument(RenderEldritchOrb.class));
        // The reference's RenderDart is a verbatim copy of 1.7.10's vanilla
        // RenderArrow (same texture :15, UVs :26-32, scale :33, tint :41), so
        // the port binds the platform ArrowRenderer twin instead of re-copying
        // the stale geometry (BD-170).
        assertEquals(ArrowRenderer.class, RenderDart.class.getSuperclass(),
                "RenderDart.java is a copy of vanilla's arrow renderer; the port rides the platform twin");
        assertEquals(EntityRenderer.class, ArrowRenderer.class.getSuperclass());
        assertEquals(EntityDart.class, typeArgument(RenderDart.class));
    }

    @Test
    void everySliceRendererHasThePublicProviderConstructorTheEventDemands() throws Exception {
        for (final Class<?> renderer : List.of(RenderPechBlast.class, RenderElectricOrb.class,
                RenderDart.class, RenderEldritchOrb.class, ItemEntityRenderer.class)) {
            final var ctor = renderer.getConstructor(Context.class);
            assertTrue(Modifier.isPublic(ctor.getModifiers()),
                    renderer.getSimpleName() + " must expose the (Context) provider ctor");
        }
    }

    // ------------------------------------------------- registry level

    @Test
    @SuppressWarnings("unchecked")
    void firingTheSeamsRoutesEveryPairIntoTheVanillaProviderMapAndBuildsThem() throws Exception {
        final Map<EntityType<?>, EntityRendererProvider<?>> providers = vanillaProviders();
        final EntityRenderersEvent.RegisterRenderers event = new EntityRenderersEvent.RegisterRenderers();

        // The harness's registries are frozen, so vanilla stand-ins ride the
        // seam (the boss/elite suite's shape) — each from the ported type's
        // own vanilla lineage, and all DISTINCT (Map.of rejects duplicates).
        final EntityType<EntityGolemOrb> golemorb =
                (EntityType<EntityGolemOrb>) (EntityType<?>) EntityType.SNOWBALL;
        final EntityType<EntityDart> dart =
                (EntityType<EntityDart>) (EntityType<?>) EntityType.ARROW;
        final EntityType<EntityPechBlast> pechblast =
                (EntityType<EntityPechBlast>) (EntityType<?>) EntityType.POTION;
        final EntityType<EntityEldritchOrb> eldrithchorb =
                (EntityType<EntityEldritchOrb>) (EntityType<?>) EntityType.EGG;
        final EntityType<EntityItemGrate> grate =
                (EntityType<EntityItemGrate>) (EntityType<?>) EntityType.ITEM;

        ModEntityRenderers.registerProjectiles(event, golemorb, dart, pechblast, eldrithchorb);
        ModEntityRenderers.registerItemGrate(event, grate);

        final Map<EntityType<?>, Class<?>> expected = Map.of(
                golemorb, RenderElectricOrb.class,
                dart, RenderDart.class,
                pechblast, RenderPechBlast.class,
                eldrithchorb, RenderEldritchOrb.class,
                grate, ItemEntityRenderer.class);
        for (final Map.Entry<EntityType<?>, Class<?>> entry : expected.entrySet()) {
            assertTrue(providers.containsKey(entry.getKey()),
                    "the registration must land in EntityRenderers' own map: " + entry.getKey());
            assertInstanceOf(entry.getValue(), providers.get(entry.getKey()).create(bareContext()),
                    "the stored provider must build " + entry.getValue().getSimpleName());
        }
    }

    @Test
    void theProjectilesRegisterNoModelLayerBecauseNoneDrawsAModel() throws Exception {
        // Every reference class in this family extends the raw Render base and
        // tessellates quads/triangles — no model, so no layer id may appear.
        final Map<ModelLayerLocation, Supplier<net.minecraft.client.model.geom.builders.LayerDefinition>> layers =
                vanillaLayerDefinitions();
        ModEntityRenderers.registerLayers(new EntityRenderersEvent.RegisterLayerDefinitions());
        final Set<String> familyLayers = layers.keySet().stream()
                .filter(location -> {
                    final String path = location.getModel().getPath();
                    return path.contains("orb") || path.contains("dart")
                            || path.contains("blast") || path.contains("grate");
                })
                .map(String::valueOf)
                .collect(Collectors.toSet());
        assertEquals(Set.of(), familyLayers, "the projectile family bakes no model layer");
    }

    @Test
    void theHandlerCallsBothNewSeamsFromTheClientBus() throws IOException {
        final String wiring = readSource("client/entity/ModEntityRenderers.java");
        assertTrue(wiring.contains("registerProjectiles(event, CatalogGolems.GOLEM_ORB.get(), CatalogGolems.DART.get(),"),
                "the production handler must pass the live golem-orb and dart holders to the seam");
        assertTrue(wiring.contains("CatalogPech.PECH_BLAST.get(), CatalogEldritchCrab.ELDRITCH_ORB.get());"),
                "the production handler must pass the live pech-blast and eldritch-orb holders to the seam");
        assertTrue(wiring.contains("registerItemGrate(event, CatalogFurniture.ENTITY_ITEM_GRATE.get())"),
                "the production handler must pass the live item-grate holder to the seam");
        assertTrue(wiring.contains("event.registerEntityRenderer(golemorb, RenderElectricOrb::new)"),
                "ClientProxy.java:421 twin");
        assertTrue(wiring.contains("event.registerEntityRenderer(dart, RenderDart::new)"),
                "ClientProxy.java:432 twin");
        assertTrue(wiring.contains("event.registerEntityRenderer(pechblast, RenderPechBlast::new)"),
                "ClientProxy.java:425 twin");
        assertTrue(wiring.contains("event.registerEntityRenderer(eldrithchorb, RenderEldritchOrb::new)"),
                "ClientProxy.java:420 twin");
        assertTrue(wiring.contains("event.registerEntityRenderer(grate, ItemEntityRenderer::new)"),
                "ClientProxy.java:410 twin — the platform item renderer, declared, not subclassed");
    }

    @Test
    void theSliceClassesDoNotSelfRegisterOntoTheServerSide() throws IOException {
        // Client-only by the Dist.CLIENT subscriber in ModEntityRenderers; a
        // renderer that carried its own bus annotation would load GL classes on
        // runServer / runGameTestServer.
        for (final String file : List.of("client/entity/RenderPechBlast.java",
                "client/entity/RenderElectricOrb.java", "client/entity/RenderDart.java",
                "client/entity/RenderEldritchOrb.java", "client/entity/ProjectileRenderTypes.java")) {
            assertTrue(!readSource(file).contains("@EventBusSubscriber"),
                    file + " must not self-register; ModEntityRenderers owns the wiring");
        }
    }

    // ------------------------------------------------- figures as data: pech blast

    @Test
    void thePechblastIsTheEmptyDrawTheReferenceShips() throws Exception {
        // RenderPechBlast.java:14-15 — renderEntityAt is EMPTY (the blast is
        // particles); :11 — field_76989_e = 0.1F; :21-23 — the getter returns
        // the 1.7.10 default skin, which the empty draw never binds (D-004:
        // path pinned as data, never bound).
        assertEquals(0.1F, RenderPechBlast.SHADOW_RADIUS, EPS, "RenderPechBlast.java:11");
        assertEquals(0.1F, shadowRadiusOf(new RenderPechBlast(bareContext())), EPS,
                "and the built renderer carries it");
        assertEquals("minecraft:textures/entity/steve.png",
                RenderPechBlast.TEXTURE_NEVER_BOUND.toString(), "RenderPechBlast.java:22 — data only");
        assertEquals(RenderPechBlast.TEXTURE_NEVER_BOUND,
                new RenderPechBlast(bareContext()).getTextureLocation(null));
        assertEquals(EntityRenderer.class, RenderPechBlast.class.getSuperclass(),
                "a plain EntityRenderer with an empty render — the whole reference draw");
    }

    // ------------------------------------------------- figures as data: electric orb

    @Test
    void theElectricOrbBillboardFiguresAreTheReferenceConstants() {
        assertEquals(0.0F, RenderElectricOrb.SHADOW_RADIUS, EPS, "RenderElectricOrb.java:19 — no shadow");
        assertEquals("thaumcraft:textures/misc/particles.png", RenderElectricOrb.PARTICLE_TEXTURE.toString(),
                "RenderElectricOrb.java:28 — ParticleEngine.particleTexture, the bound sheet");
        assertEquals(6, RenderElectricOrb.SPRITE_CYCLE, "RenderElectricOrb.java:29 — tick % 6");
        assertEquals(0.125F, RenderElectricOrb.SPRITE_CELL, EPS, "RenderElectricOrb.java:30, :36 — one cell");
        assertEquals(0.875F, RenderElectricOrb.ROW_PLAIN, EPS, "RenderElectricOrb.java:33 — plain row");
        assertEquals(0.75F, RenderElectricOrb.ROW_RED, EPS, "RenderElectricOrb.java:34 — red row");
        assertEquals(0.8F, RenderElectricOrb.ALPHA, EPS, "RenderElectricOrb.java:40 — glColor4f(1,1,1,0.8F)");
        assertEquals(0.5F, RenderElectricOrb.QUAD_HALF, EPS, "RenderElectricOrb.java:38-39 — f7 = f8 = 0.5F");
        assertEquals(RenderElectricOrb.PARTICLE_TEXTURE,
                new RenderElectricOrb(bareContext()).getTextureLocation(null),
                "the getter names the bound sheet, not the reference's dead player skin (:62-64) — BD-170");
    }

    @Test
    void theElectricOrbSpriteColumnAndRowTrackTheReferenceFormulas() {
        // :29 — f2 = (1 + tick % 6) / 8; :32-34 — the red flag picks row 0.75.
        for (final int tick : new int[] {0, 1, 5, 6, 7, 13, 100}) {
            assertEquals((1 + tick % 6) / 8.0F, RenderElectricOrb.columnStart(tick), EPS,
                    "column start at tick " + tick);
        }
        assertEquals(0.875F, RenderElectricOrb.rowStart(false), EPS, "the plain orb's row (:33)");
        assertEquals(0.75F, RenderElectricOrb.rowStart(true), EPS, "the red orb's row (:34)");
    }

    @Test
    void theElectricOrbBobIsTheReferenceFormula() {
        // :43 — bob = sin(tick / 5) * 0.2 + 0.2; the scale is 1 + bob (:44).
        assertEquals(0.2F, RenderElectricOrb.bob(0), SIN_EPS, "sin(0) = 0 at tick 0");
        for (final int tick : new int[] {3, 17, 40, 95}) {
            assertEquals((float) Math.sin(tick / 5.0) * 0.2F + 0.2F, RenderElectricOrb.bob(tick), SIN_EPS,
                    "bob at tick " + tick);
        }
        float min = Float.MAX_VALUE;
        float max = -Float.MAX_VALUE;
        for (int tick = 0; tick <= 320; tick++) {
            final float bob = RenderElectricOrb.bob(tick);
            min = Math.min(min, bob);
            max = Math.max(max, bob);
        }
        assertEquals(0.0F, min, SIN_EPS, "the bob spans [0, 0.4]");
        assertEquals(0.4F, max, SIN_EPS);
    }

    @Test
    void theElectricOrbLightIsTheReferencesRaw220() {
        // :46 — func_78380_c(220): raw 220 = 0xDC = block 12, sky 13; the
        // port packs it the 1.21.1 way (the wisp lane's 240 -> FULL_BRIGHT
        // precedent, BD-166's arithmetic).
        assertEquals(220, RenderElectricOrb.LIGHT_RAW, "RenderElectricOrb.java:46");
        assertEquals(LightTexture.pack(12, 13), RenderElectricOrb.packedLight(),
                "raw 220 = block 12 | sky 13, repacked for 1.21.1");
    }

    // ------------------------------------------------- figures as data: dart

    @Test
    void theDartRidesThePlatformArrowRendererWithTheMovedArrowSheet() throws Exception {
        // RenderDart.java:15 bound textures/entity/arrow.png (the 1.7.10
        // vanilla home); 1.21.1 moved the sheet to textures/entity/
        // projectiles/arrow.png — the platform twin's own path (BD-170).
        assertEquals("minecraft:textures/entity/projectiles/arrow.png",
                RenderDart.ARROW_TEXTURE.toString(), "the moved twin of RenderDart.java:15");
        assertEquals(RenderDart.ARROW_TEXTURE, new RenderDart(bareContext()).getTextureLocation(null),
                "RenderDart.java:79-81 — the single texture");
        // The reference sets no shadow and inherits 1.7.10 Render's 0.5F
        // default; the platform twin rides 1.21.1 EntityRenderer's own default
        // (EntityRenderer.java:31 — the field starts at 0, and vanilla arrows
        // cast no shadow). The twin's own figure, part of BD-170.
        assertEquals(0.0F, shadowRadiusOf(new RenderDart(bareContext())), EPS,
                "1.21.1's EntityRenderer default shadow — the platform twin's own figure");
    }

    // ------------------------------------------------- figures as data: eldritch orb

    @Test
    void theEldritchOrbTriangleFiguresAreTheReferenceConstants() {
        assertEquals(0.0F, RenderEldritchOrb.SHADOW_RADIUS, EPS, "RenderEldritchOrb.java:19 — no shadow");
        assertEquals(12, RenderEldritchOrb.TRIANGLE_COUNT, "RenderEldritchOrb.java:41 — twelve triangles");
        assertEquals(80.0F, RenderEldritchOrb.SPIN_DIVISOR, EPS, "RenderEldritchOrb.java:27 — tick / 80");
        assertEquals(30.0F, RenderEldritchOrb.SIZE_DIVISOR, EPS, "RenderEldritchOrb.java:51-52");
        assertEquals(10, RenderEldritchOrb.SIZE_AGE_CLAMP, "RenderEldritchOrb.java:51-52 — min(tick, 10)");
        assertEquals(20.0F, RenderEldritchOrb.FA_SPAN, EPS, "RenderEldritchOrb.java:49 — rand * 20 + 5");
        assertEquals(5.0F, RenderEldritchOrb.FA_BASE, EPS, "RenderEldritchOrb.java:49");
        assertEquals(2.0F, RenderEldritchOrb.F4_SPAN, EPS, "RenderEldritchOrb.java:50 — rand * 2 + 1");
        assertEquals(1.0F, RenderEldritchOrb.F4_BASE, EPS, "RenderEldritchOrb.java:50");
        assertEquals(15650047, RenderEldritchOrb.TRIANGLE_COLOR,
                "RenderEldritchOrb.java:55 — BlockCustomOreItem.colors[5]");
        assertEquals(BlockCustomOreItem.COLORS[5], RenderEldritchOrb.TRIANGLE_COLOR,
                "the port's own verbatim colors table");
        assertEquals(187L, RenderEldritchOrb.DEAD_SEED,
                "RenderEldritchOrb.java:24 — the dead field seed; the draw seeds from the entity id (:30)");
        assertEquals("thaumcraft:textures/misc/particles.png",
                RenderEldritchOrb.PARTICLE_TEXTURE.toString(), "RenderEldritchOrb.java:77 — the bound sheet");
        assertEquals(RenderEldritchOrb.PARTICLE_TEXTURE,
                new RenderEldritchOrb(bareContext()).getTextureLocation(null),
                "the getter names the bound sheet, not the reference's dead player skin (:105-107) — BD-170");
    }

    @Test
    void theEldritchOrbBillboardUvIsTheReferenceFormula() {
        // :78-81 — u = (tick % 13) / 16 .. + 0.0624375, v = 0.1875 .. + 0.0624375.
        assertEquals(13, RenderEldritchOrb.SPRITE_CYCLE, "RenderEldritchOrb.java:78 — tick % 13");
        assertEquals(0.0624375F, RenderEldritchOrb.SPRITE_CELL, EPS, "RenderEldritchOrb.java:79, :81");
        assertEquals(0.1875F, RenderEldritchOrb.ROW, EPS, "RenderEldritchOrb.java:80");
        assertEquals(0.5F, RenderEldritchOrb.QUAD_HALF, EPS, "RenderEldritchOrb.java:83-84 — f7 = f8 = 0.5F");
        for (final int tick : new int[] {0, 1, 12, 13, 14, 97}) {
            assertEquals((tick % 13) / 16.0F, RenderEldritchOrb.billboardUStart(tick), EPS,
                    "billboard column start at tick " + tick);
        }
    }

    @Test
    void theEldritchOrbSizeDivisorKeepsTheReferenceFloatArithmetic() {
        // :51-52 — the divisor is 30 / (min(tick, 10) / 10); at tick 0 that is
        // a float division by zero, i.e. +inf, and the triangle collapses to
        // nothing — the reference's own behaviour, kept, not "fixed".
        assertEquals(Float.POSITIVE_INFINITY, RenderEldritchOrb.sizeDivisor(0),
                "tick 0 divides by zero exactly as the reference does");
        assertEquals(60.0F, RenderEldritchOrb.sizeDivisor(5), EPS, "30 / 0.5 at tick 5");
        assertEquals(30.0F, RenderEldritchOrb.sizeDivisor(10), EPS, "30 / 1.0 at tick 10");
        assertEquals(30.0F, RenderEldritchOrb.sizeDivisor(20), EPS, "the clamp holds past tick 10");
    }

    // ------------------------------------------------- figures as data: item grate

    @Test
    void theItemGrateRidesThePlatformItemEntityRenderer() throws Exception {
        // ClientProxy.java:410 binds the PLATFORM RenderItem — not a TC class —
        // so the honest twin is the platform's ItemEntityRenderer, declared as
        // such (no TC subclass minted). Its shadow pair is the 1.7.10 item
        // renderer's own 0.15F / 0.75F (ItemEntityRenderer.java:32-33; the
        // reference's RenderSpecialItem.java:27-28 copy carries the same pair).
        assertEquals("net.minecraft.client.renderer.entity", ItemEntityRenderer.class.getPackageName(),
                "the grate's renderer is the platform's own class");
        assertTrue(EntityRenderer.class.isAssignableFrom(ItemEntityRenderer.class));
        final ItemEntityRenderer grate = new ItemEntityRenderer(bareContext());
        assertEquals(0.15F, shadowRadiusOf(grate), EPS, "ItemEntityRenderer.java:32 — 0.15F");
        assertEquals(0.75F, shadowStrengthOf(grate), EPS, "ItemEntityRenderer.java:33 — 0.75F");
    }

    // ------------------------------------------------- the no-pass probe

    @Test
    void noRendererAddsAPassTheReferenceDoesNotHave() throws Exception {
        // Every reference class in this family extends the raw Render base and
        // draws its quads/triangles directly — no model, no layers list, no
        // second pass beyond the two the eldritch orb itself has. A plain
        // EntityRenderer structurally cannot carry layers; pin that none of
        // the five binders grew one.
        for (final EntityRenderer<?> renderer : List.of(
                new RenderPechBlast(bareContext()), new RenderElectricOrb(bareContext()),
                new RenderDart(bareContext()), new RenderEldritchOrb(bareContext()),
                new ItemEntityRenderer(bareContext()))) {
            for (Class<?> owner = renderer.getClass(); owner != null; owner = owner.getSuperclass()) {
                for (final Field field : owner.getDeclaredFields()) {
                    assertTrue(!field.getName().equals("layers"),
                            renderer.getClass().getSimpleName()
                                    + " must own no layer list — the reference draws raw, nothing else");
                }
            }
        }
    }

    // ------------------------------------------------- harness helpers

    private static Context bareContext() {
        return new Context(null, null, null, null, null, null, null);
    }

    @SuppressWarnings("unchecked")
    private static Map<EntityType<?>, EntityRendererProvider<?>> vanillaProviders() throws Exception {
        final Field field = EntityRenderers.class.getDeclaredField("PROVIDERS");
        field.setAccessible(true);
        return (Map<EntityType<?>, EntityRendererProvider<?>>) field.get(null);
    }

    @SuppressWarnings("unchecked")
    private static Map<ModelLayerLocation, Supplier<net.minecraft.client.model.geom.builders.LayerDefinition>>
            vanillaLayerDefinitions() throws Exception {
        final Field field = net.neoforged.neoforge.client.ClientHooks.class
                .getDeclaredField("layerDefinitions");
        field.setAccessible(true);
        return (Map<ModelLayerLocation, Supplier<net.minecraft.client.model.geom.builders.LayerDefinition>>)
                field.get(null);
    }

    private static float shadowRadiusOf(final EntityRenderer<?> renderer) throws Exception {
        final Field field = EntityRenderer.class.getDeclaredField("shadowRadius");
        field.setAccessible(true);
        return field.getFloat(renderer);
    }

    private static float shadowStrengthOf(final EntityRenderer<?> renderer) throws Exception {
        final Field field = EntityRenderer.class.getDeclaredField("shadowStrength");
        field.setAccessible(true);
        return field.getFloat(renderer);
    }

    private static Class<?> typeArgument(final Class<?> renderer) {
        final java.lang.reflect.ParameterizedType type =
                (java.lang.reflect.ParameterizedType) renderer.getGenericSuperclass();
        return (Class<?>) type.getActualTypeArguments()[0];
    }

    /** A source file under this worktree's {@code src/main/java}. */
    private static String readSource(final String relativeToSourceRoot) throws IOException {
        final Path csv = Path.of(System.getProperty("tc.contentMappingFile", ""));
        assertTrue(Files.isRegularFile(csv), "content-mapping.csv not wired - run tests through ./gradlew test");
        final Path repoRoot = csv.getParent().getParent();
        final Path source = repoRoot.resolve(
                "src/main/java/com/jonnyutah12/thaumcraftclassic/" + relativeToSourceRoot);
        assertTrue(Files.isRegularFile(source), "expected the source at " + source);
        return Files.readString(source, StandardCharsets.UTF_8);
    }
}
