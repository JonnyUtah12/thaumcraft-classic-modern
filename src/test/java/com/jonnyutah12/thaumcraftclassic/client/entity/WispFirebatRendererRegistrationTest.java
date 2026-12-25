package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityFireBat;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityWisp;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The TC-M7-03-s sibling slice (kanban {@code t_155b7018}): the wisp and the
 * firebat renderers — registration and figures.
 *
 * <p>This suite is that contract at the levels the harness can reach, in the
 * boss/elite slice's shape ({@code BossEliteRendererRegistrationTest}, the
 * testing.md rule {@code registration-tests-fire-the-seam-not-a-hand-built-map}):
 * the seams are fired with the real {@link EntityRenderersEvent}s and the
 * pairs are followed into 1.21.1's own provider map
 * ({@code EntityRenderers.PROVIDERS}) and layer map
 * ({@code ClientHooks.layerDefinitions}); the firebat's model layer reaches
 * the layer map and bakes the reference's part tree; and every figure — the
 * wisp's billboard constants (salvaged {@code wt/m7-renderers} port,
 * {@code RenderWisp.java} under {@code reference/}) and the firebat's scales,
 * bob and model poses ({@code RenderFireBat.java}, {@code ModelFireBat.java})
 * — is pinned as data with line citations.</p>
 *
 * <p>Level of proof: wiring + geometry on a plain JVM. Rendered pixels are not
 * provable in CI (dedicated-server harness, D-005).</p>
 */
class WispFirebatRendererRegistrationTest {

    private static final float EPS = 1.0E-4F;
    /** Tolerance for figures the port evaluates through 1.21.1's quantised Mth.sin. */
    private static final float SIN_EPS = 1.0E-3F;

    // ------------------------------------------------- contract level

    @Test
    void theRendererBasesAreTheTwinsOfTheBasesTheReferenceExtends() {
        // RenderWisp.java:17 extends Render -> the plain EntityRenderer twin
        // (the mind spider's RenderCultistPortal precedent: a model-less draw
        // binds no model pipeline at all). RenderFireBat.java:15 extends
        // RenderLiving -> MobRenderer.
        assertEquals(EntityRenderer.class, RenderWisp.class.getSuperclass(),
                "RenderWisp.java:17 extends Render; 1.21.1's twin is EntityRenderer");
        assertEquals(EntityWisp.class, typeArgument(RenderWisp.class),
                "the wisp renderer is parameterized on the port's wisp");
        assertEquals(MobRenderer.class, RenderFireBat.class.getSuperclass(),
                "RenderFireBat.java:15 extends RenderLiving; 1.21.1's twin is MobRenderer");
        assertEquals(EntityFireBat.class, typeArgument(RenderFireBat.class));
        assertEquals(ModelFireBat.class, modelArgument(RenderFireBat.class),
                "the model is the reference's own ModelFireBat (:20), not the platform's BatModel");
    }

    @Test
    void everySliceRendererHasThePublicProviderConstructorTheEventDemands() throws Exception {
        for (final Class<?> renderer : List.of(RenderWisp.class, RenderFireBat.class)) {
            final var ctor = renderer.getConstructor(EntityRendererProvider.Context.class);
            assertTrue(Modifier.isPublic(ctor.getModifiers()),
                    renderer.getSimpleName() + " must expose the (Context) provider ctor");
        }
    }

    // ------------------------------------------------- registry level

    @Test
    @SuppressWarnings("unchecked")
    void firingTheSeamsRoutesBothPairsIntoTheVanillaProviderMapAndBuildsThem() throws Exception {
        final Map<EntityType<?>, EntityRendererProvider<?>> providers = vanillaProviders();
        final EntityRenderersEvent.RegisterRenderers event = new EntityRenderersEvent.RegisterRenderers();

        // The harness's registries are frozen, so vanilla stand-ins ride the
        // seam (the boss/elite suite's shape); the BAT is the firebat's own
        // vanilla lineage, the PARROT stands in for the flying wisp.
        final EntityType<EntityWisp> wisp =
                (EntityType<EntityWisp>) (EntityType<?>) EntityType.PARROT;
        final EntityType<EntityFireBat> firebat =
                (EntityType<EntityFireBat>) (EntityType<?>) EntityType.BAT;

        ModEntityRenderers.registerWisp(event, wisp);
        ModEntityRenderers.registerFireBat(event, firebat);

        final Map<EntityType<?>, Class<?>> expected = Map.of(
                wisp, RenderWisp.class, firebat, RenderFireBat.class);
        for (final Map.Entry<EntityType<?>, Class<?>> entry : expected.entrySet()) {
            assertTrue(providers.containsKey(entry.getKey()),
                    "the registration must land in EntityRenderers' own map: " + entry.getKey());
            assertInstanceOf(entry.getValue(), providers.get(entry.getKey()).create(bareContext()),
                    "the stored provider must build " + entry.getValue().getSimpleName());
        }
    }

    @Test
    void theFirebatLayerReachesTheVanillaLayerMapAndBakesTheReferenceTree() throws Exception {
        final Map<ModelLayerLocation, Supplier<net.minecraft.client.model.geom.builders.LayerDefinition>> layers =
                vanillaLayerDefinitions();
        ModEntityRenderers.registerLayers(new EntityRenderersEvent.RegisterLayerDefinitions());
        assertTrue(layers.containsKey(ModelFireBat.LAYER),
                "the layer must reach 21.1's layer map: " + ModelFireBat.LAYER);
        final ModelPart root = layers.get(ModelFireBat.LAYER).get().bakeRoot();
        assertEquals(Set.of("Head", "Body"), childrenOf(root).keySet(),
                "ModelFireBat.java:86-87 renders exactly these two roots");
        assertEquals(Set.of("RightEar", "LeftEar"), childrenOf(root.getChild("Head")).keySet(),
                "the ears are head children (:24-28)");
        assertEquals(Set.of("Chest", "RightWing", "LeftWing"), childrenOf(root.getChild("Body")).keySet(),
                "the chest strip (:33) and the wings (:49-50) hang off the body");
        assertEquals(Set.of("OuterRightWing"), childrenOf(root.getChild("Body").getChild("RightWing")).keySet(),
                "the outer wings hang off the wings (:51-52)");
        assertEquals(Set.of("OuterLeftWing"), childrenOf(root.getChild("Body").getChild("LeftWing")).keySet());
    }

    @Test
    void theWispRegistersNoModelLayerBecauseItDrawsNoModel() throws Exception {
        // The mind-spider hole, inverted: a billboard renderer must not mint a
        // layer id — RenderWisp.java:17 extends Render and its draw is two
        // raw quads, so registerLayers must carry nothing for the wisp.
        final Map<ModelLayerLocation, Supplier<net.minecraft.client.model.geom.builders.LayerDefinition>> layers =
                vanillaLayerDefinitions();
        ModEntityRenderers.registerLayers(new EntityRenderersEvent.RegisterLayerDefinitions());
        final Set<String> wispLayers = layers.keySet().stream()
                .filter(location -> location.getModel().getPath().contains("wisp"))
                .map(String::valueOf)
                .collect(Collectors.toSet());
        assertEquals(Set.of(), wispLayers, "the wisp billboard bakes no model layer");
    }

    @Test
    void theHandlerCallsBothNewSeamsFromTheClientBus() throws IOException {
        final String wiring = readSource("client/entity/ModEntityRenderers.java");
        assertTrue(wiring.contains("registerWisp(event, CatalogEntities.WISP.get())"),
                "the production handler must pass the live thaumcraft:wisp holder to the seam");
        assertTrue(wiring.contains("registerFireBat(event, CatalogEntities.FIREBAT.get())"),
                "the production handler must pass the live thaumcraft:firebat holder to the seam");
        assertTrue(wiring.contains("event.registerEntityRenderer(wisp, RenderWisp::new)"),
                "the wisp seam pairs the type with RenderWisp::new");
        assertTrue(wiring.contains("event.registerEntityRenderer(firebat, RenderFireBat::new)"),
                "the firebat seam pairs the type with RenderFireBat::new");
        assertTrue(wiring.contains("event.registerLayerDefinition(ModelFireBat.LAYER, ModelFireBat::layer)"),
                "the firebat geometry is registered with the client's model set");
    }

    @Test
    void theSliceClassesDoNotSelfRegisterOntoTheServerSide() throws IOException {
        // Client-only by the Dist.CLIENT subscriber in ModEntityRenderers; a
        // renderer that carried its own bus annotation would load GL classes on
        // runServer / runGameTestServer.
        for (final String file : List.of("client/entity/RenderWisp.java",
                "client/entity/RenderFireBat.java", "client/entity/ModelFireBat.java")) {
            assertTrue(!readSource(file).contains("@EventBusSubscriber"),
                    file + " must not self-register; ModEntityRenderers owns the wiring");
        }
    }

    // ------------------------------------------------- figures as data: wisp

    @Test
    void theWispTexturesAreTheSheetsTheReferenceBinds() {
        // D-004: paths only, never bytes.
        assertEquals("thaumcraft:textures/misc/wisp.png", RenderWisp.WISP_TEXTURE.toString(),
                "RenderWisp.java:47 — UtilsFX.bindTexture(\"textures/misc/wisp.png\")");
        assertEquals("thaumcraft:textures/misc/particles.png", RenderWisp.SHELL_TEXTURE.toString(),
                "RenderWisp.java:76 — ParticleEngine.particleTexture");
        assertEquals(RenderWisp.WISP_TEXTURE, new RenderWisp(bareContext()).getTextureLocation(null),
                "the getter names the sheet the draw binds (the reference returns the player skin — BD-166)");
    }

    @Test
    void theWispBillboardFiguresAreTheReferenceConstants() {
        assertEquals(0.45F, WispRenderLogic.VERTICAL_OFFSET, EPS, "RenderWisp.java:41 — f12 = y + 0.45F");
        assertEquals(1.0F, WispRenderLogic.BODY_SCALE, EPS, "RenderWisp.java:42 — f10 = 1.0F");
        assertEquals(16, WispRenderLogic.FRAME_COUNT, "RenderWisp.java:48-49 — tick % 16 over the 4x4 sheet");
        assertEquals(0.01F, WispRenderLogic.FRAME_INSET, EPS, "RenderWisp.java:50 — size1 - 0.01F");
        assertEquals(5, WispRenderLogic.SHELL_ATLAS_ROW, "RenderWisp.java:82-83 — x2 = 5/16, x3 = 6/16");
        assertEquals(0.4F, WispRenderLogic.SHELL_BASE_SCALE, EPS, "RenderWisp.java:86 — f10 = 0.4F + var11");
        assertEquals(0.1F, WispRenderLogic.SHELL_PULSE_AMPLITUDE, EPS, "RenderWisp.java:85 — sin(...) * 0.1F");
        assertEquals(10.0F, WispRenderLogic.SHELL_PULSE_PERIOD, EPS, "RenderWisp.java:85 — / 10.0F");
        assertEquals(300.0F, WispRenderLogic.HURT_FLASH_DIVISOR, EPS, "RenderWisp.java:60 — / 300.0F flash");
        assertEquals(255.0F, WispRenderLogic.CHANNEL_DIVISOR, EPS, "RenderWisp.java:62 — / 255.0F tint");
    }

    @Test
    void theWispCastsNoShadowAndDrawsNoModelPass() throws Exception {
        // RenderWisp.java:24 — field_76989_e = 0.0F; the reference's Render
        // base has no model pipeline, and the port's EntityRenderer base
        // structurally cannot add one (no layers list exists to add to).
        final RenderWisp wisp = new RenderWisp(bareContext());
        assertEquals(0.0F, shadowRadiusOf(wisp), EPS, "RenderWisp.java:24 — no shadow");
        assertEquals(0.0F, shadowStrengthOf(wisp), EPS, "and no shadow strength either");
        assertEquals(EntityRenderer.class, RenderWisp.class.getSuperclass(),
                "a plain EntityRenderer has no model pass — the reference's two quads are the whole draw");
    }

    @Test
    void theWispPassesAreAdditiveFullBrightQuads() {
        // RenderWisp.java:43-46, 73-77 — GL_BLEND(770,1) + glDepthMask(false);
        // func_78380_c(240) pins the lightmap (BD-166's FULL_BRIGHT twin).
        final RenderType body = WispRenderTypes.Body.TYPE;
        final RenderType shell = WispRenderTypes.Shell.TYPE;
        assertNotNull(body);
        assertNotNull(shell);
        assertEquals(LightTexture.FULL_BRIGHT, WispRenderTypes.LIGHT,
                "the 1.7.10 raw 240 maps to 1.21.1's FULL_BRIGHT (BD-166)");
        assertTrue(WispRenderTypes.billboard("probe", RenderWisp.WISP_TEXTURE) != null,
                "the pass types build from the billboard factory the shards are asserted in the source");
        final String source;
        try {
            source = readSource("client/entity/WispRenderTypes.java");
        } catch (IOException e) {
            throw new AssertionError(e);
        }
        assertTrue(source.contains("ADDITIVE_TRANSPARENCY"), "GL_SRC_ALPHA/GL_ONE is the additive shard");
        assertTrue(source.contains("COLOR_WRITE"), "glDepthMask(false) is a colour-only write mask");
        assertTrue(source.contains("static final class Body") && source.contains("static final class Shell"),
                "each pass lives in its own nested holder, built only on first client use");
    }

    // ------------------------------------------------- figures as data: firebat

    @Test
    void theFirebatFiguresAreTheReferenceConstants() throws Exception {
        assertEquals(0.25F, RenderFireBat.SHADOW_RADIUS, EPS,
                "ClientProxy.java:430 via RenderFireBat.java:20 — RenderLiving(model, 0.25F)");
        assertEquals(0.25F, shadowRadiusOf(new RenderFireBat(bareContext())), EPS,
                "and the built renderer carries it");
        assertEquals(0.35F, RenderFireBat.NORMAL_SCALE, EPS, "RenderFireBat.java:41 — glScalef(0.35F, ...)");
        assertEquals(0.6F, RenderFireBat.BIG_SCALE, EPS, "RenderFireBat.java:43 — glScalef(0.6F, ...)");
        assertEquals(0.3F, RenderFireBat.FLY_BOB_FREQ, EPS, "RenderFireBat.java:49 — sin(par2 * 0.3F)");
        assertEquals(0.1F, RenderFireBat.FLY_BOB_AMP, EPS, "RenderFireBat.java:49 — * 0.1F");
        assertEquals(-0.1F, RenderFireBat.HANG_DROP, EPS, "RenderFireBat.java:51 — translate(0, -0.1F, 0)");
        // The dead swap's data: getBatSize() is the constant 36 (ModelFireBat.java:49-51),
        // so the :24-28 `new ModelBat()` branch is unreachable in the original (BD-167).
        assertEquals(36, ModelFireBat.BAT_SIZE, "ModelFireBat.java:49-51 — getBatSize() == 36");
    }

    @Test
    void theFirebatScaleTableIsTheReferencesBranch() {
        // RenderFireBat.java:40 — !devil && !vampire -> 0.35, else 0.6.
        assertEquals(RenderFireBat.NORMAL_SCALE, RenderFireBat.scaleFor(false, false), EPS);
        assertEquals(RenderFireBat.BIG_SCALE, RenderFireBat.scaleFor(true, false), EPS);
        assertEquals(RenderFireBat.BIG_SCALE, RenderFireBat.scaleFor(false, true), EPS);
        assertEquals(RenderFireBat.BIG_SCALE, RenderFireBat.scaleFor(true, true), EPS);
    }

    @Test
    void theFirebatTexturesAreTheSheetsTheReferenceNames() {
        // D-004: paths only, never bytes. RenderFireBat.java:16-17.
        assertEquals("thaumcraft:textures/models/firebat.png", RenderFireBat.FIREBAT_TEXTURE.toString());
        assertEquals("thaumcraft:textures/models/vampirebat.png",
                RenderFireBat.VAMPIREBAT_TEXTURE.toString());
        assertEquals(RenderFireBat.FIREBAT_TEXTURE, new RenderFireBat(bareContext()).getTextureLocation(null),
                "RenderFireBat.java:108 — a non-vampire takes rl");
    }

    @Test
    void theFirebatFlyBobIsTheReferenceFormula() {
        // RenderFireBat.java:49 — sin(bodyYawDeg * 0.3F) * 0.1F, evaluated on
        // 1.21.1's Mth.sin table (the FX lane's 1e-3 posture for table sines).
        assertEquals(0.0F, RenderFireBat.flyBob(0.0F), SIN_EPS, "sin(0) = 0");
        for (final float yaw : new float[] {15.0F, 90.0F, 137.5F, 270.0F, 359.0F}) {
            assertEquals((float) Math.sin(yaw * 0.3) * 0.1F, RenderFireBat.flyBob(yaw), SIN_EPS,
                    "flyBob at yaw " + yaw);
        }
        float min = Float.MAX_VALUE;
        float max = -Float.MAX_VALUE;
        for (int yaw = 0; yaw <= 360; yaw++) {
            final float bob = RenderFireBat.flyBob(yaw);
            min = Math.min(min, bob);
            max = Math.max(max, bob);
        }
        assertEquals(-0.1F, min, SIN_EPS, "the bob never leaves +/-0.1");
        assertEquals(0.1F, max, SIN_EPS);
    }

    @Test
    void theFirebatModelFiguresAreTheReferenceConstants() {
        // ModelFireBat.java:79 — body tilt PI/4 + sin(age*0.1)*0.15.
        assertEquals((float) (Math.PI / 4), ModelFireBat.FLY_BODY_TILT_BASE, EPS, "ModelFireBat.java:79");
        assertEquals(0.1F, ModelFireBat.FLY_BODY_TILT_FREQ, EPS, "ModelFireBat.java:79 — sin(par4 * 0.1F)");
        assertEquals(0.15F, ModelFireBat.FLY_BODY_TILT_AMP, EPS, "ModelFireBat.java:79 — * 0.15F");
        assertEquals(1.3F, ModelFireBat.FLY_WING_FLAP_FREQ, EPS, "ModelFireBat.java:81 — sin(par4 * 1.3F)");
        assertEquals((float) (Math.PI * 0.25), ModelFireBat.FLY_WING_FLAP_AMP, EPS,
                "ModelFireBat.java:81 — * PI * 0.25F");
        assertEquals(0.5F, ModelFireBat.FLY_OUTER_WING_FACTOR, EPS, "ModelFireBat.java:83-84 — outer = half");
        // :60-63 — the hanging pose's literals.
        assertEquals((float) Math.PI, ModelFireBat.HANG_BODY_TILT, EPS, "ModelFireBat.java:60 — rotX = PI");
        assertEquals((float) (-Math.PI / 20), ModelFireBat.HANG_WING_TILT, EPS, "ModelFireBat.java:62");
        assertEquals((float) (-Math.PI * 2.0 / 5.0), ModelFireBat.HANG_WING_SWEEP, EPS, "ModelFireBat.java:62");
        assertEquals(-1.7278761F, ModelFireBat.HANG_OUTER_WING_SWEEP, EPS, "ModelFireBat.java:63 — literal");
    }

    @Test
    void theFirebatModelFormulasAreTheReferenceExpressions() {
        // The two age-driven expressions, pinned against the reference's own
        // Math.sin reading (the port evaluates on Mth.sin's table — SIN_EPS).
        assertEquals((float) (Math.PI / 4), ModelFireBat.bodyTilt(0.0F), SIN_EPS, "sin(0) = 0 at age 0");
        for (final float age : new float[] {7.0F, 50.0F, 133.0F}) {
            assertEquals((float) (Math.PI / 4) + (float) Math.sin(age * 0.1) * 0.15F,
                    ModelFireBat.bodyTilt(age), SIN_EPS, "bodyTilt at age " + age);
            assertEquals((float) Math.sin(age * 1.3) * (float) (Math.PI * 0.25),
                    ModelFireBat.wingFlap(age), SIN_EPS, "wingFlap at age " + age);
        }
    }

    // ------------------------------------------------- pass-count probes

    @Test
    void noRendererAddsAPassTheReferenceDoesNotHave() throws Exception {
        // RenderFireBat extends RenderLiving with no renderEquippedItems and
        // no second model pass (contrast the crab's overlay, BD-163): exactly
        // zero layers. The wisp is a plain EntityRenderer — no layer list
        // exists at all, and its two quads are the whole reference draw.
        assertEquals(0, layersOf(new RenderFireBat(bareContext())).size(),
                "the firebat's reference draw is one model pass — no held-item, no overlay");
        assertInstanceOf(RenderFireBat.class, new RenderFireBat(bareContext()));
        // The wisp cannot carry a layer: EntityRenderer declares no layers field.
        for (Class<?> owner = RenderWisp.class; owner != null; owner = owner.getSuperclass()) {
            for (final Field field : owner.getDeclaredFields()) {
                assertTrue(!field.getName().equals("layers"),
                        "RenderWisp must own no layer list — the reference draws two quads, nothing else");
            }
        }
    }

    // ------------------------------------------------- harness helpers

    private static EntityRendererProvider.Context bareContext() {
        return new EntityRendererProvider.Context(null, null, null, null, null, null, null);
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

    @SuppressWarnings("unchecked")
    private static List<RenderLayer<?, ?>> layersOf(final EntityRenderer<?> renderer) throws Exception {
        for (Class<?> owner = renderer.getClass(); owner != null; owner = owner.getSuperclass()) {
            try {
                final Field field = owner.getDeclaredField("layers");
                field.setAccessible(true);
                return (List<RenderLayer<?, ?>>) field.get(renderer);
            } catch (NoSuchFieldException ignored) {
                // walk up: LivingEntityRenderer owns the list
            }
        }
        throw new IllegalStateException("LivingEntityRenderer.layers moved: " + renderer.getClass());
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

    @SuppressWarnings("unchecked")
    private static java.util.Map<String, ModelPart> childrenOf(final ModelPart part) throws Exception {
        // 1.21.1 keeps the child map private (the golem test's helper, same reason).
        final Field field = ModelPart.class.getDeclaredField("children");
        field.setAccessible(true);
        return (java.util.Map<String, ModelPart>) field.get(part);
    }

    private static Class<?> typeArgument(final Class<?> renderer) {
        final java.lang.reflect.ParameterizedType type =
                (java.lang.reflect.ParameterizedType) renderer.getGenericSuperclass();
        return (Class<?>) type.getActualTypeArguments()[0];
    }

    private static Class<?> modelArgument(final Class<?> renderer) {
        final java.lang.reflect.ParameterizedType type =
                (java.lang.reflect.ParameterizedType) renderer.getGenericSuperclass();
        final java.lang.reflect.Type model = type.getActualTypeArguments()[1];
        if (model instanceof java.lang.reflect.ParameterizedType) {
            return (Class<?>) ((java.lang.reflect.ParameterizedType) model).getRawType();
        }
        return (Class<?>) model;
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
