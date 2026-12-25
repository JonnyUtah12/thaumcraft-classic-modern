package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.EntityFallingTaint;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintSpore;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintSporeSwarmer;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintSwarm;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintacle;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintacleSmall;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityThaumicSlime;
import com.jonnyutah12.thaumcraftclassic.entities.monster.boss.EntityTaintacleGiant;
import net.minecraft.client.model.SlimeModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MobRenderer;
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
 * The TC-M7-03-s batch-2 slice (kanban {@code t_4b450720}): the blocky taint
 * renderers — registration and figures. The shape is batch 1's
 * ({@code TaintAnimalRendererRegistrationTest}, itself the boss/elite shape):
 * the seams are fired with the real {@link EntityRenderersEvent}s and the
 * pairs are followed into 1.21.1's own provider map
 * ({@code EntityRenderers.PROVIDERS}); every figure — shadow radii, texture
 * paths, the taintacle chain and taper, the spore and swarmer scale laws, the
 * thaumic slime scale law — is pinned as data with reference line citations.
 * Rendered pixels are not provable in CI (dedicated-server harness, D-005).
 *
 * <p>The eight ids: {@code fallingtaint}, {@code taintacle},
 * {@code taintacletiny}, {@code taintaclegiant}, {@code taintspore},
 * {@code taintswarmer}, {@code taintswarm} and {@code thaumslime} — the
 * remainder of the taint gap set after batch 1.</p>
 */
class TaintFxRendererRegistrationTest {

    private static final float EPS = 1.0E-4F;
    /** Tolerance for figures the port evaluates through 1.21.1's quantised Mth.sin. */
    private static final float SIN_EPS = 1.0E-3F;

    // ------------------------------------------------- contract level

    @Test
    void theTaintaclesShareOneMobRendererOverTheChainModel() {
        // RenderTaintacle.java:18-20 — RenderLiving(new ModelTaintacle(length),
        // shadow); one class, three constructions (ClientProxy.java:437-439),
        // so one MobRenderer over ModelTaintacle binds all three types (the
        // tiny and the giant extend EntityTaintacle).
        assertEquals(MobRenderer.class, RenderTaintacle.class.getSuperclass());
        assertEquals(EntityTaintacle.class, typeArgument(RenderTaintacle.class));
        assertEquals(ModelTaintacle.class, modelArgument(RenderTaintacle.class),
                "the reference's own ModelTaintacle, ported whole");
        assertTrue(EntityTaintacleSmall.class.getSuperclass() == EntityTaintacle.class
                        && EntityTaintacleGiant.class.getSuperclass() == EntityTaintacle.class,
                "the tiny and the giant are EntityTaintacle, so one renderer binds all three");
    }

    @Test
    void everyBatch2RendererHasThePublicProviderConstructorTheEventDemands() throws Exception {
        // The taintacle ctor carries the reference's (shadow, length) pair;
        // the rest take the bare Context.
        final var taintacle = RenderTaintacle.class.getConstructor(
                EntityRendererProvider.Context.class, float.class, int.class);
        assertTrue(Modifier.isPublic(taintacle.getModifiers()),
                "RenderTaintacle must expose the (Context, float, int) ctor the seam calls");
        for (final Class<?> renderer : List.of(RenderTaintSpore.class, RenderTaintSporeSwarmer.class,
                RenderTaintSwarm.class, RenderFallingTaint.class, RenderThaumicSlime.class)) {
            final var ctor = renderer.getConstructor(EntityRendererProvider.Context.class);
            assertTrue(Modifier.isPublic(ctor.getModifiers()),
                    renderer.getSimpleName() + " must expose the (Context) provider ctor");
        }
    }

    @Test
    void theSporePairAreMobRenderersOverThePortedModels() {
        // RenderTaintSpore.java:18-20 and RenderTaintSporeSwarmer.java:15-17 —
        // RenderLiving(new ModelTaintSpore(), 0.25F) and the swarmer twin.
        assertEquals(MobRenderer.class, RenderTaintSpore.class.getSuperclass());
        assertEquals(EntityTaintSpore.class, typeArgument(RenderTaintSpore.class));
        assertEquals(ModelTaintSpore.class, modelArgument(RenderTaintSpore.class));
        assertEquals(MobRenderer.class, RenderTaintSporeSwarmer.class.getSuperclass());
        assertEquals(EntityTaintSporeSwarmer.class, typeArgument(RenderTaintSporeSwarmer.class));
        assertEquals(ModelTaintSporeSwarmer.class, modelArgument(RenderTaintSporeSwarmer.class));
    }

    @Test
    void theSwarmIsAnEmptyPlainRendererAndTheFallingTaintIsAPlainBlockRenderer() {
        // RenderTaintSwarm.java:13-21 — RenderLiving(null, 0.0F) with empty
        // doRender: the 1.21.1 twin is a plain EntityRenderer, not a
        // MobRenderer (there is no model). RenderFallingTaint.java:18 — a
        // plain Render over a block draw, the twin of the platform's own
        // FallingBlockRenderer shape.
        assertEquals(EntityRenderer.class, RenderTaintSwarm.class.getSuperclass());
        assertEquals(EntityTaintSwarm.class, typeArgument(RenderTaintSwarm.class));
        assertEquals(EntityRenderer.class, RenderFallingTaint.class.getSuperclass());
        assertEquals(EntityFallingTaint.class, typeArgument(RenderFallingTaint.class));
    }

    @Test
    void theThaumicSlimeIsAMobRendererOverThePlatformSlimeModelTwins() throws Exception {
        // ClientProxy.java:435 — new RenderThaumicSlime(new ModelSlime(16),
        // new ModelSlime(0), 0.25F): the 1.7.10 ModelSlime pair is the
        // platform's SlimeModel inner/outer geometry (createInnerBodyLayer /
        // createOuterBodyLayer), so the renderer rides SlimeModel and carries
        // exactly one layer — the outer pass.
        assertEquals(MobRenderer.class, RenderThaumicSlime.class.getSuperclass());
        assertEquals(EntityThaumicSlime.class, typeArgument(RenderThaumicSlime.class));
        assertEquals(SlimeModel.class, modelArgument(RenderThaumicSlime.class),
                "ModelSlime(16) twins to the platform's SlimeModel inner tree");
        assertEquals(1, layersOf(new RenderThaumicSlime(bareContext())).size(),
                "the ModelSlime(0) pass model is the one outer layer");
    }

    // ------------------------------------------------- registry level

    @Test
    @SuppressWarnings("unchecked")
    void firingTheTaintacleSeamRoutesAllThreePairsIntoTheVanillaProviderMapAndBuildsThem()
            throws Exception {
        final Map<EntityType<?>, EntityRendererProvider<?>> providers = vanillaProviders();
        final EntityRenderersEvent.RegisterRenderers event =
                new EntityRenderersEvent.RegisterRenderers();
        // The harness's registries are frozen, so vanilla stand-ins ride the
        // seam (the batch-1 shape); the taintacles have no vanilla lineage,
        // so the stand-in is an identity key only — the provider never reads it.
        final EntityType<EntityTaintacle> taintacle =
                (EntityType<EntityTaintacle>) (EntityType<?>) EntityType.COW;
        final EntityType<EntityTaintacleSmall> tiny =
                (EntityType<EntityTaintacleSmall>) (EntityType<?>) EntityType.PIG;
        final EntityType<EntityTaintacleGiant> giant =
                (EntityType<EntityTaintacleGiant>) (EntityType<?>) EntityType.SHEEP;

        ModEntityRenderers.registerTaintacles(event, taintacle, tiny, giant);

        final Map<EntityType<?>, Class<?>> expected = Map.of(
                taintacle, RenderTaintacle.class,
                tiny, RenderTaintacle.class,
                giant, RenderTaintacle.class);
        for (final Map.Entry<EntityType<?>, Class<?>> entry : expected.entrySet()) {
            assertTrue(providers.containsKey(entry.getKey()),
                    "the registration must land in EntityRenderers' own map: " + entry.getKey());
            assertInstanceOf(entry.getValue(), providers.get(entry.getKey()).create(bareContext()),
                    "the stored provider must build " + entry.getValue().getSimpleName());
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void firingTheSporeSwarmFallingAndSlimeSeamsRoutesEveryPairIntoTheVanillaProviderMap()
            throws Exception {
        final Map<EntityType<?>, EntityRendererProvider<?>> providers = vanillaProviders();
        final EntityRenderersEvent.RegisterRenderers event =
                new EntityRenderersEvent.RegisterRenderers();
        final EntityType<EntityTaintSpore> spore =
                (EntityType<EntityTaintSpore>) (EntityType<?>) EntityType.COW;
        final EntityType<EntityTaintSporeSwarmer> swarmer =
                (EntityType<EntityTaintSporeSwarmer>) (EntityType<?>) EntityType.PIG;
        final EntityType<EntityTaintSwarm> swarm =
                (EntityType<EntityTaintSwarm>) (EntityType<?>) EntityType.BAT;
        final EntityType<EntityFallingTaint> falling =
                (EntityType<EntityFallingTaint>) (EntityType<?>) EntityType.FALLING_BLOCK;
        final EntityType<EntityThaumicSlime> slime =
                (EntityType<EntityThaumicSlime>) (EntityType<?>) EntityType.SLIME;

        ModEntityRenderers.registerTaintSpores(event, spore, swarmer);
        ModEntityRenderers.registerTaintSwarm(event, swarm);
        ModEntityRenderers.registerFallingTaint(event, falling);
        ModEntityRenderers.registerThaumicSlime(event, slime);

        final Map<EntityType<?>, Class<?>> expected = Map.of(
                spore, RenderTaintSpore.class,
                swarmer, RenderTaintSporeSwarmer.class,
                swarm, RenderTaintSwarm.class,
                falling, RenderFallingTaint.class,
                slime, RenderThaumicSlime.class);
        for (final Map.Entry<EntityType<?>, Class<?>> entry : expected.entrySet()) {
            assertTrue(providers.containsKey(entry.getKey()),
                    "the registration must land in EntityRenderers' own map: " + entry.getKey());
            assertInstanceOf(entry.getValue(), providers.get(entry.getKey()).create(bareContext()),
                    "the stored provider must build " + entry.getValue().getSimpleName());
        }
    }

    @Test
    void theHandlerCallsEveryBatch2SeamWithTheLiveHolders() throws IOException {
        final String wiring = readSource("client/entity/ModEntityRenderers.java");
        assertTrue(wiring.contains("registerTaintacles(event, CatalogTaintMobs.TAINTACLE.get(),"),
                "the production handler must pass the live thaumcraft:taintacle holder");
        assertTrue(wiring.contains("CatalogTaintMobs.TAINTACLE_TINY.get(), CatalogTaintMobs.TAINTACLE_GIANT.get())"),
                "the production handler must pass the live tiny and giant holders");
        assertTrue(wiring.contains("event.registerEntityRenderer(taintacle, context -> new RenderTaintacle(context, 0.6F, 10))"),
                "ClientProxy.java:437 — the normal taintacle takes (0.6F, 10)");
        assertTrue(wiring.contains("event.registerEntityRenderer(tiny, context -> new RenderTaintacle(context, 0.2F, 6))"),
                "ClientProxy.java:438 — the tiny taintacle takes (0.2F, 6)");
        assertTrue(wiring.contains("event.registerEntityRenderer(giantTaintacle, context -> new RenderTaintacle(context, 1.0F, 14))"),
                "ClientProxy.java:439 — the giant taintacle takes (1.0F, 14)");
        assertTrue(wiring.contains("registerTaintSpores(event, CatalogTaintMobs.TAINT_SPORE.get(),"),
                "the production handler must pass the live thaumcraft:taintspore holder");
        assertTrue(wiring.contains("CatalogTaintMobs.TAINT_SWARMER.get())"),
                "the production handler must pass the live thaumcraft:taintswarmer holder");
        assertTrue(wiring.contains("event.registerEntityRenderer(spore, RenderTaintSpore::new)"),
                "the seam pairs the spore type with RenderTaintSpore::new");
        assertTrue(wiring.contains("event.registerEntityRenderer(swarmer, RenderTaintSporeSwarmer::new)"),
                "the seam pairs the swarmer type with RenderTaintSporeSwarmer::new");
        assertTrue(wiring.contains("registerTaintSwarm(event, CatalogTaintMobs.TAINT_SWARM.get())"),
                "the production handler must pass the live thaumcraft:taintswarm holder");
        assertTrue(wiring.contains("event.registerEntityRenderer(swarm, RenderTaintSwarm::new)"),
                "the seam pairs the swarm type with RenderTaintSwarm::new");
        assertTrue(wiring.contains("registerFallingTaint(event, CatalogTaintMobs.FALLING_TAINT.get())"),
                "the production handler must pass the live thaumcraft:fallingtaint holder");
        assertTrue(wiring.contains("event.registerEntityRenderer(fallingtaint, RenderFallingTaint::new)"),
                "the seam pairs the falling taint type with RenderFallingTaint::new");
        assertTrue(wiring.contains("registerThaumicSlime(event, CatalogTaintMobs.THAUMIC_SLIME.get())"),
                "the production handler must pass the live thaumcraft:thaumslime holder");
        assertTrue(wiring.contains("event.registerEntityRenderer(thaumslime, RenderThaumicSlime::new)"),
                "the seam pairs the thaumic slime type with RenderThaumicSlime::new");
    }

    @Test
    void theBatch2ClassesDoNotSelfRegisterOntoTheServerSide() throws IOException {
        for (final String file : List.of("client/entity/RenderTaintacle.java",
                "client/entity/ModelTaintacle.java", "client/entity/RenderTaintSpore.java",
                "client/entity/ModelTaintSpore.java", "client/entity/RenderTaintSporeSwarmer.java",
                "client/entity/ModelTaintSporeSwarmer.java", "client/entity/RenderTaintSwarm.java",
                "client/entity/RenderFallingTaint.java", "client/entity/RenderThaumicSlime.java")) {
            assertTrue(!readSource(file).contains("@EventBusSubscriber"),
                    file + " must not self-register; ModEntityRenderers owns the wiring");
        }
    }

    @Test
    void theBatch2LayersReachTheClientLayerMapAndTheSlimeRegistersNone() throws Exception {
        // The five mod-owned geometries join registerLayers; the thaumic
        // slime self-bakes the platform's SlimeModel trees, so no mod layer
        // may name it (the mind-spider hole: a mod registering vanilla's
        // layer id would collide).
        final Map<ModelLayerLocation, Supplier<net.minecraft.client.model.geom.builders.LayerDefinition>>
                layers = vanillaLayerDefinitions();
        ModEntityRenderers.registerLayers(new EntityRenderersEvent.RegisterLayerDefinitions());
        for (final ModelLayerLocation location : List.of(ModelTaintacle.LAYER,
                ModelTaintacle.TINY_LAYER, ModelTaintacle.GIANT_LAYER,
                ModelTaintSpore.LAYER, ModelTaintSporeSwarmer.LAYER)) {
            assertTrue(layers.containsKey(location),
                    "the geometry must reach 21.1's layer map: " + location);
        }
        final Set<String> slimeLayers = layers.keySet().stream()
                .filter(location -> location.getModel().getPath().contains("thaumic_slime"))
                .map(String::valueOf)
                .collect(Collectors.toSet());
        assertEquals(Set.of(), slimeLayers, "the thaumic slime bakes no mod-owned model layer");
    }

    // ------------------------------------------------- figures as data: taintacle

    @Test
    void theTaintacleTexturesShadowsAndGiantScaleAreTheReferenceFigures() throws Exception {
        // D-004: paths only, never bytes.
        assertEquals("thaumcraft:textures/models/taintacle.png",
                RenderTaintacle.TAINTACLE_TEXTURE.toString(), "RenderTaintacle.java:16");
        assertEquals(RenderTaintacle.TAINTACLE_TEXTURE,
                new RenderTaintacle(bareContext(), 0.6F, 10).getTextureLocation(null));
        // ClientProxy.java:437 (0.6F), :438 (0.2F), :439 (1.0F).
        assertEquals(0.6F, shadowRadiusOf(new RenderTaintacle(bareContext(), 0.6F, 10)), EPS,
                "ClientProxy.java:437");
        assertEquals(0.2F, shadowRadiusOf(new RenderTaintacle(bareContext(), 0.2F, 6)), EPS,
                "ClientProxy.java:438");
        assertEquals(1.0F, shadowRadiusOf(new RenderTaintacle(bareContext(), 1.0F, 14)), EPS,
                "ClientProxy.java:439");
        assertEquals(1.33F, RenderTaintacle.GIANT_SCALE, EPS,
                "RenderTaintacle.java:29 — glScalef(1.33F, 1.33F, 1.33F)");
        assertEquals(net.minecraft.client.renderer.LightTexture.FULL_BRIGHT,
                RenderTaintacle.LEAVES_LIGHT,
                "ModelRendererTaintacle.java:40 — 15728880, the full-bright leaf lightmap");
    }

    @Test
    void theTaintacleCarriesExactlyTheGlowPass() throws Exception {
        // The one layer is the orb-and-head full-bright pass — the twin of the
        // reference's childless-part lightmap arm (ModelRendererTaintacle
        // .java:39-44), not a second model the reference lacks.
        assertEquals(1, layersOf(new RenderTaintacle(bareContext(), 0.6F, 10)).size());
    }

    @Test
    void theTaintacleChainIsTheReferenceTreeAtEveryLength() throws Exception {
        // ModelTaintacle.java:21-46 — tentacle -> segment_0 -> ... ->
        // segment_{length-2} -> {orb, head}; the poses are the reference's
        // rotation points (12 at the root, -8 at every child).
        for (final int length : List.of(ModelTaintacle.LENGTH, ModelTaintacle.TINY_LENGTH,
                ModelTaintacle.GIANT_LENGTH)) {
            final ModelPart root = ModelTaintacle.layer(length).bakeRoot();
            final ModelPart tentacle = root.getChild("tentacle");
            assertEquals(12.0F, tentacle.y, EPS, ":25 — rotationPointY = 12");
            ModelPart parent = tentacle;
            for (int k = 0; k < length - 1; k++) {
                parent = parent.getChild("segment_" + k);
                assertEquals(-8.0F, parent.y, EPS, ":31 — rotationPointY = -8");
            }
            final Set<String> leaves = childrenOf(parent).keySet();
            assertEquals(Set.of("orb", "head"), leaves,
                    "length " + length + ": the last segment carries the orb and the head");
            assertEquals(length - 1, countSegments(root), "length " + length + ": segment count");
        }
        assertEquals(10, ModelTaintacle.LENGTH, "ClientProxy.java:437");
        assertEquals(6, ModelTaintacle.TINY_LENGTH, "ClientProxy.java:438");
        assertEquals(14, ModelTaintacle.GIANT_LENGTH, "ClientProxy.java:439");
    }

    @Test
    void theTaperAndTheGlowSplitAreTheReferenceFigures() throws Exception {
        // ModelRendererTaintacle.java:50 — every child renders under
        // glScalef(0.88F): the port sets xScale/yScale/zScale on every
        // segment, the orb and the head — applyTaper runs on the tree the
        // constructor is handed, exactly as RenderTaintacle bakes one layer
        // and passes it in. The main tree hides the leaves; the glow tree
        // keeps their cubes and drops the chain's.
        final ModelPart mainRoot = ModelTaintacle.layer(10).bakeRoot();
        final ModelTaintacle main = new ModelTaintacle(mainRoot, 10);
        final ModelPart segment = mainRoot.getChild("tentacle").getChild("segment_0");
        assertEquals(0.88F, segment.xScale, EPS, "ModelRendererTaintacle.java:50 — the taper");
        assertEquals(0.88F, segment.yScale, EPS);
        assertEquals(0.88F, segment.zScale, EPS);
        main.hideGlowParts();
        // hideGlowParts ran on `main`'s own tree; prove the flag exists and
        // the glow tree keeps the leaf cubes while the chain carries none.
        final ModelPart glowRoot = ModelTaintacle.glowLayer(10).bakeRoot();
        final ModelPart glowSegment = glowRoot.getChild("tentacle").getChild("segment_0");
        assertEquals(0, cubeCount(glowSegment), "the glow tree's chain parts carry no cubes");
        assertEquals(0, cubeCount(glowRoot.getChild("tentacle")), "not even the root draws");
        final ModelPart glowParent = lastSegment(glowRoot, 10);
        assertEquals(1, cubeCount(glowParent.getChild("orb")), "the orb keeps its cube");
        assertEquals(1, cubeCount(glowParent.getChild("head")), "the head keeps its cube");
        final ModelPart mainParent = lastSegment(mainRoot, 10);
        assertEquals(1, cubeCount(mainParent.getChild("orb")));
        assertEquals(1, cubeCount(mainParent.getChild("head")));
    }

    @Test
    void theTaintacleSwayIsTheReferenceLaw() {
        // ModelTaintacle.java:62-70, pinned at hand-worked samples. mod is
        // the constant 0.0125 (the model scale 0.0625 times 0.2).
        assertEquals(0.0125F, ModelTaintacle.MOD, EPS, ":62 — mod = 0.0625 * 0.2");
        final float[] calm = ModelTaintacle.swayAngles(1.0F, false, 0, 0, 20.0F, 3);
        assertEquals(0.06774326F, calm[0], SIN_EPS, "0.15*0.9875*sin(20*0.1*0.9875 - 1.5)");
        assertEquals(0.10101215F, calm[1], SIN_EPS, "0.1/0.9875*sin(20*0.15 - 1.5)");
        final float[] agitated = ModelTaintacle.swayAngles(1.0F, true, 5, 0, 20.0F, 0);
        assertEquals(-0.04243623F, agitated[0], SIN_EPS, "agi: fs = 3.0, fi = 1.0125 (hurt rides +mod)");
        assertEquals(0.01393778F, agitated[1], SIN_EPS);
        final float[] zero = ModelTaintacle.swayAngles(1.0F, false, 0, 0, 0.0F, 0);
        assertEquals(0.0F, zero[0], EPS, "sin(0) = 0");
        assertEquals(0.0F, zero[1], EPS);
    }

    @Test
    void theTaintacleGrowthIsTheReferenceLaw() {
        // ModelTaintacle.java:78-85, pinned at hand-worked samples.
        assertEquals(3.6F, ModelTaintacle.growthLift(3.0F, 0), EPS, "0.6 + 3.0 at birth");
        assertEquals(2.1F, ModelTaintacle.growthLift(3.0F, 15), EPS, "0.6 + (30-15)/30*3");
        assertEquals(0.6F, ModelTaintacle.growthLift(3.0F, 30), EPS, "the window closes at 30");
        assertEquals(7.2F, ModelTaintacle.growthLift(6.0F, 0), EPS, "the giant: 1.2 + 6.0");
        assertEquals(1.7F, ModelTaintacle.growthLift(1.0F, 5), EPS, "the tiny: 1.2 + (10-5)/10*1");
        assertEquals(1.2F, ModelTaintacle.growthLift(1.0F, 10), EPS, "the tiny settles at 1.2");
    }

    // ------------------------------------------------- figures as data: spore pair

    @Test
    void theSporeTexturesShadowsAndFlipAreTheReferenceFigures() throws Exception {
        // D-004: paths only, never bytes.
        assertEquals("thaumcraft:textures/models/taint_spore.png",
                RenderTaintSpore.SPORE_TEXTURE.toString(), "RenderTaintSpore.java:16");
        assertEquals("thaumcraft:textures/models/taint_spore.png",
                RenderTaintSporeSwarmer.SWARMER_TEXTURE.toString(), "RenderTaintSporeSwarmer.java:13");
        assertEquals(RenderTaintSpore.SPORE_TEXTURE,
                new RenderTaintSpore(bareContext()).getTextureLocation(null));
        assertEquals(RenderTaintSporeSwarmer.SWARMER_TEXTURE,
                new RenderTaintSporeSwarmer(bareContext()).getTextureLocation(null));
        assertEquals(0.25F, RenderTaintSpore.SHADOW_RADIUS, EPS, "RenderTaintSpore.java:19");
        assertEquals(0.25F, shadowRadiusOf(new RenderTaintSpore(bareContext())), EPS);
        assertEquals(0.25F, RenderTaintSporeSwarmer.SHADOW_RADIUS, EPS, "RenderTaintSporeSwarmer.java:16");
        assertEquals(0.25F, shadowRadiusOf(new RenderTaintSporeSwarmer(bareContext())), EPS);
        // getDeathMaxRotation returns 0 for both (:41-43, :19-21) — 1.21.1's
        // default is 180, so the override must read 0.
        assertEquals(0.0F, new RenderTaintSpore(bareContext()).getFlipDegrees(null), EPS,
                "RenderTaintSpore.java:41-43 — no death tip");
        assertEquals(0.0F, new RenderTaintSporeSwarmer(bareContext()).getFlipDegrees(null), EPS,
                "RenderTaintSporeSwarmer.java:19-21 — no death tip");
        assertEquals(0, layersOf(new RenderTaintSpore(bareContext())).size());
        assertEquals(0, layersOf(new RenderTaintSporeSwarmer(bareContext())).size());
    }

    @Test
    void theSporeScaleIsTheReferenceLaw() {
        // RenderTaintSpore.java:30-39, pinned at hand-worked samples.
        final float[] grown = RenderTaintSpore.sporeScale(1.0F, 1, 0.5F, 20);
        assertEquals(-0.14493737F, grown[0], SIN_EPS, "-0.12 - 0.025*sin(1.5)");
        assertEquals(-0.09506263F, grown[1], SIN_EPS, "-0.12 + 0.025*sin(1.5)");
        assertEquals(-0.14493737F, grown[2], SIN_EPS);
        final float[] ramping = RenderTaintSpore.sporeScale(0.5F, 1, 0.5F, 0);
        assertEquals(-0.0612F, ramping[0], EPS, "f1 = 0.5 + 0.02*0.5 = 0.51; -0.12*0.51");
        assertEquals(-0.0612F, ramping[1], EPS, "pulse(0) = 0");
        final float[] shrinking = RenderTaintSpore.sporeScale(2.0F, 1, 0.0F, 20);
        assertEquals(-0.26493737F, shrinking[0], SIN_EPS, "no ramp above the real size");
        assertEquals(-0.21506263F, shrinking[1], SIN_EPS);
    }

    @Test
    void theSporeSwayIsTheReferenceLaw() {
        // ModelTaintSpore.java:33-39 — intensity 0.02, 0.04 while hurt.
        assertEquals(0.02F, ModelTaintSpore.swayIntensity(0), EPS, ":33");
        assertEquals(0.04F, ModelTaintSpore.swayIntensity(5), EPS, ":35");
        assertEquals(24.0F, ModelTaintSpore.CUBE_Y, EPS, ":19 — rotationPointY = 24");
    }

    @Test
    void theSwarmerShellScaleIsTheReferenceLaw() {
        // ModelTaintSporeSwarmer.java:34-38, pinned at hand-worked samples.
        final float[] pulsed = ModelTaintSporeSwarmer.shellScale(1.0F, 20);
        assertEquals(-0.09493737F, pulsed[0], SIN_EPS, "-0.07 - 0.025*sin(1.5)");
        assertEquals(-0.04506263F, pulsed[1], SIN_EPS, "-0.07 + 0.025*sin(1.5)");
        assertEquals(-0.09493737F, pulsed[2], SIN_EPS);
        final float[] still = ModelTaintSporeSwarmer.shellScale(2.0F, 0);
        assertEquals(-0.14F, still[0], EPS, "pulse(0) = 0; -0.07*2");
        assertEquals(1.6F, ModelTaintSporeSwarmer.SHELL_LIFT, EPS, ":37 — glTranslatef(0, 1.6F, 0)");
        assertEquals(net.minecraft.client.renderer.LightTexture.FULL_BRIGHT,
                ModelTaintSporeSwarmer.SHELL_LIGHT, ":40-43 — 15728880 on the shell");
    }

    @Test
    void theSwarmerTreeIsTheReferenceTree() throws Exception {
        // ModelTaintSporeSwarmer.java:19-24 — shell at (0,0,0), core at
        // (0,16,0), both 16x16x16.
        final ModelPart root = ModelTaintSporeSwarmer.layer().bakeRoot();
        assertEquals(Set.of("cube", "cube2"), childrenOf(root).keySet());
        assertEquals(0.0F, root.getChild("cube").y, EPS, ":21 — rotationPoint (0,0,0)");
        assertEquals(16.0F, root.getChild("cube2").y, EPS, ":24 — rotationPoint (0,16,0)");
        assertEquals(1, cubeCount(root.getChild("cube")));
        assertEquals(1, cubeCount(root.getChild("cube2")));
    }

    // ------------------------------------------------- figures as data: swarm, falling, slime

    @Test
    void theSwarmIsTheEmptyRendererTheReferenceIs() throws Exception {
        // RenderTaintSwarm.java:13-25 — shadow 0.0F, empty draw, and the
        // never-bound steve getter (data only, D-004).
        assertEquals(0.0F, RenderTaintSwarm.SHADOW_RADIUS, EPS, "RenderTaintSwarm.java:14");
        assertEquals(0.0F, shadowRadiusOf(new RenderTaintSwarm(bareContext())), EPS);
        assertEquals("minecraft:textures/entity/steve.png",
                RenderTaintSwarm.TEXTURE_NEVER_BOUND.toString(),
                "RenderTaintSwarm.java:24 — AbstractClientPlayer.locationStevePng, never bound");
        assertEquals(RenderTaintSwarm.TEXTURE_NEVER_BOUND,
                new RenderTaintSwarm(bareContext()).getTextureLocation(null));
        assertEquals(0, layersOf(new RenderTaintSwarm(bareContext())).size());
    }

    @Test
    void theFallingTaintIsTheAirborneBlockRendererTheReferenceIs() throws Exception {
        // RenderFallingTaint.java:22 — shadow 0.5F; the draw binds the block
        // atlas (:33), not the steve getter of :58 that never binds.
        assertEquals(0.5F, RenderFallingTaint.SHADOW_RADIUS, EPS, "RenderFallingTaint.java:22");
        assertEquals(0.5F, shadowRadiusOf(new RenderFallingTaint(bareContext())), EPS);
        assertEquals(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS,
                new RenderFallingTaint(bareContext()).getTextureLocation(null),
                "the block draw binds the block atlas — the platform twin's own getter");
        assertEquals(0, layersOf(new RenderFallingTaint(bareContext())).size());
        final String src = readSource("client/entity/RenderFallingTaint.java");
        assertTrue(src.contains("state != level.getBlockState(cell)"),
                "RenderFallingTaint.java:27-30 — the airborne-only guard");
    }

    @Test
    void theThaumicSlimeTextureShadowAndOuterGateAreTheReferenceFigures() throws Exception {
        // D-004: paths only, never bytes.
        assertEquals("thaumcraft:textures/models/tslime.png",
                RenderThaumicSlime.SLIME_TEXTURE.toString(), "RenderThaumicSlime.java:16");
        assertEquals(RenderThaumicSlime.SLIME_TEXTURE,
                new RenderThaumicSlime(bareContext()).getTextureLocation(null));
        assertEquals(0.25F, RenderThaumicSlime.SHADOW_RADIUS, EPS, "ClientProxy.java:435");
        assertEquals(0.25F, shadowRadiusOf(new RenderThaumicSlime(bareContext())), EPS);
        final String src = readSource("client/entity/RenderThaumicSlime.java");
        assertTrue(src.contains("if (entity.isInvisible())"),
                "RenderThaumicSlime.java:28-29 — func_82150_aj skips the outer pass");
    }

    @Test
    void theThaumicSlimeScaleIsTheReferenceLaw() {
        // RenderThaumicSlime.java:46-51, pinned at hand-worked samples.
        final float[] rest = RenderThaumicSlime.slimeScale(4, 0.0F, 0.0F, 0.0F);
        assertEquals(2.1F, rest[0], EPS, "sqrt(4)=2, f3=1, +0.1");
        assertEquals(2.1F, rest[1], EPS);
        final float[] squished = RenderThaumicSlime.slimeScale(1, 0.5F, 0.5F, 0.5F);
        assertEquals(0.81428571F, squished[0], EPS, "f2 = 0.5/1.25 = 0.4; f3 = 1/1.4");
        assertEquals(1.5F, squished[1], EPS, "1/f3 + 0.1 = 1.4 + 0.1");
        assertEquals(3.1F, RenderThaumicSlime.slimeScale(9, 0.0F, 0.0F, 0.0F)[0], EPS,
                "sqrt(9) = 3 — the sqrt size law, not vanilla's linear one");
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
    private static List<net.minecraft.client.renderer.entity.layers.RenderLayer<?, ?>> layersOf(
            final EntityRenderer<?> renderer) throws Exception {
        for (Class<?> owner = renderer.getClass(); owner != null; owner = owner.getSuperclass()) {
            try {
                final Field field = owner.getDeclaredField("layers");
                field.setAccessible(true);
                return (List<net.minecraft.client.renderer.entity.layers.RenderLayer<?, ?>>)
                        field.get(renderer);
            } catch (NoSuchFieldException ignored) {
                // walk up: LivingEntityRenderer owns the list
            }
        }
        if (!(renderer instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer)) {
            // A plain EntityRenderer carries no layer list at all — zero
            // layers is the shipped shape (the swarm and the falling taint
            // are the reference's plain renderers), not a moved field.
            return List.of();
        }
        throw new IllegalStateException("LivingEntityRenderer.layers moved: " + renderer.getClass());
    }

    private static float shadowRadiusOf(final EntityRenderer<?> renderer) throws Exception {
        final Field field = EntityRenderer.class.getDeclaredField("shadowRadius");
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

    private static int cubeCount(final ModelPart part) throws Exception {
        final Field field = ModelPart.class.getDeclaredField("cubes");
        field.setAccessible(true);
        return ((List<ModelPart.Cube>) field.get(part)).size();
    }

    private static int countSegments(final ModelPart root) throws Exception {
        ModelPart parent = root.getChild("tentacle");
        int count = 0;
        while (true) {
            ModelPart next = null;
            for (final String name : childrenOf(parent).keySet()) {
                if (name.startsWith("segment_")) {
                    next = parent.getChild(name);
                }
            }
            if (next == null) {
                return count;
            }
            count++;
            parent = next;
        }
    }

    private static ModelPart lastSegment(final ModelPart root, final int length) {
        ModelPart parent = root.getChild("tentacle");
        for (int k = 0; k < length - 1; k++) {
            parent = parent.getChild("segment_" + k);
        }
        return parent;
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
